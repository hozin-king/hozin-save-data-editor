package com.hozinking.tahubulatsavetool

import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * File save OTR 2 — Offroad Simulator
 * (com.dogbytegames.otrnext): config.dat (save utama)
 * dan config.datB (snapshot cadangan) di folder files
 * game. Format didukung penuh: TIDAK ada enkripsi.
 *
 * Wadah:
 *  [0:4] magic "2CFG" (loader game juga menerima
 *  "XCFG")
 *  [4:8] u32le counter simpan (+1 tiap game
 *  menyimpan; dipertahankan apa adanya)
 *  [8:-32] entri bertipe, masing-masing:
 *  [type 4B][u32 total_size][nama
 *  NUL-terminated][value]
 *  total_size mencakup header 8 byte.
 *  FLOT = float LE 4 byte; INTR = int LE
 *  4 byte; STRG = string NUL-terminated;
 *  BLOB = [u32 payload_size][payload].
 *  [-32:] segel MD5: 32 karakter hex ASCII
 *  lowercase dari
 *  MD5(nama config-set + body + salt)
 *  body = seluruh isi file sebelum segel.
 *  (Nama config-set dan salt adalah konstanta
 *  format; kedua nilainya sejak v1.50.0 hanya ada
 *  di vault Rust — tidak ditulis di sini.)
 *
 * Entri BLOB bernama "UserData" memuat data
 * permainan: header 4 word u32 (word0 = versi
 * format, 74 di file user; loader menerima 31..74)
 * lalu aliran seksi [tag 4B][u32 size][data].
 *
 * PUTARAN 2 (v1.30.0): SEMUA 36 tag seksi kini
 * terdekode sampai level field (parser
 * terstruktur mengonsumsi PERSIS ukuran
 * seksi pada kedua file asli — 154/154 kemunculan)
 * dan tampil sebagai entri terstruktur yang BISA
 * DIEDIT, berkelompok per seksi — tidak ada lagi
 * seksi "terkunci"/hex mentah untuk tag yang
 * dikenal. Semantik pembacaan yang menentukan layout:
 * readData(n) memajukan kursor
 * align4(n); readInt32 di ujung chunk mengembalikan
 * 0 tanpa maju (menjelaskan item tuning implisit
 * ECST). Yang memang blob bitstream (set aktor +
 * grid RLE MAPS, daftar tuning, data dekal VHCS,
 * data spawn) tampil sebagai entri heks yang bisa
 * diedit — panjang BOLEH berubah karena formatnya
 * [i32 panjang][data]; blob panjang-tetap (data
 * COLL, ekor ITEM) heks dengan panjang wajib sama.
 * Versi data (header word0) dan word header lain
 * kini entri yang bisa diedit (dengan label
 * peringatan), begitu juga SEED (dengan peringatan
 * risiko RNG). Field yang arti persisnya belum
 * terkorroborasi berlabel jujur INDIKASI.
 *
 * Kunci field warisan v1.28.0 dipertahankan untuk
 * field yang sudah ada (otr/curr/<i>, otr/vehc/<id>,
 * otr/vhcs/<slot>/<part>, otr/achi/<i>, otr/stat/<idx>,
 * otr/play/<i>, otr/sett/<i>, otr/pwup/<i>,
 * otr/task/...); field baru memakai kunci sistematis
 * otr/<tag>/<nama field> (kemunculan ke-n untuk tag
 * berulang: otr/char#1/...; VHCS memakai nomor slot).
 *
 * Parse FAIL-CLOSED: magic wajib, framing entri
 * wajib pas sampai akhir body, segel MD5 WAJIB
 * cocok, aliran seksi UserData wajib pas sampai
 * akhir payload — selain itu ditolak (null) supaya
 * file lain tidak pernah salah terbuka sebagai save
 * OTR 2. Seksi bertag dikenal yang layout-nya tidak
 * cocok persis (atau tag tak dikenal) dipertahankan
 * VERBATIM sebagai entri hex hanya-lihat — tidak ada
 * byte yang hilang atau bergeser.
 *
 * build merakit ulang UserData dari model field
 * (seksi yang tidak terurai disalin verbatim) +
 * entri wadah, menghitung segel MD5 baru, dan
 * memverifikasi hasil dengan parse ulang — tanpa
 * edit hasilnya byte-identik dengan file asli
 * (termasuk segelnya). Ukuran file BOLEH berubah
 * (nama MULT, blob, string wadah) karena semua
 * panjang ditulis ulang dari model.
 *
 * Di file, semua nilai mata uang disimpan POLOS
 * (pasangan anti-cheat "screwed pair" hanya ada di
 * memori dan dibangun ulang loader dari nilai file),
 * jadi edit nilai polos di file adalah level yang
 * benar.
 */
object OtrSave {

    /** Jenis nilai sebuah field editor. */
    enum class Kind { INT, UINT, FLOAT, STRG, RAW, LONG, ULONG, DOUBLE, HEX }

    /**
     * Satu field yang ditampilkan ke editor.
     *
     * Lokasi patch: tepat satu dari [containerEntry]
     * (indeks entri wadah), [secIndex]+[udIndex]
     * (indeks seksi + indeks field di model UserData),
     * atau [headerWord] (indeks word header UserData)
     * yang terisi untuk field yang bisa diedit;
     * semuanya -1 untuk field hanya-lihat.
     */
    class Field(
        val key: String,
        val kind: Kind,
        /** Teks nilai persis seperti tampil di editor. */
        val editorText: String,
        val readOnly: Boolean,
        val note: String?,
        val containerEntry: Int = -1,
        val secIndex: Int = -1,
        val udIndex: Int = -1,
        val headerWord: Int = -1,
    )

    /** Satu entri wadah (FLOT/INTR/STRG/BLOB/lain). */
    class CEntry(
        val type: String,
        val name: String,
        /** Byte value mentah sesudah nama (verbatim). */
        val rawValue: ByteArray,
    )

    /** Jenis nilai field model UserData. */
    enum class FKind { I32, U32, I64, U64, F32, F64, BLOB, STR, RAW }

    /**
     * Satu field model UserData. value: Int (I32),
     * Long (U32 = nilai tak bertanda 0..2^32-1; I64;
     * U64 = bit mentah 64-bit), Float (F32), Double
     * (F64), ByteArray (BLOB/RAW), String (STR).
     */
    class UdField(
        val name: String,
        val kind: FKind,
        var value: Any,
    )

    /**
     * Satu seksi UserData. [fields] null berarti
     * seksi tidak terurai terstruktur — [rawData]
     * dipertahankan verbatim. [variant] hanya untuk
     * TIME: 1 = layout record terpaket (versi <= 67).
     */
    class UdSection(
        val tagRaw: ByteArray,
        val tagKey: String,
        val fields: MutableList<UdField>?,
        val variant: Int,
        val rawData: ByteArray,
    )

    /** Model UserData: 4 word header + daftar seksi. */
    class UdModel(
        val words: LongArray,
        val sections: MutableList<UdSection>,
    )

    /** Dokumen hasil parse config.dat / config.datB. */
    class Doc(
        val magic: String,
        /** Counter simpan u32 (dipertahankan apa adanya). */
        val counter: Long,
        val entries: List<CEntry>,
        /** Indeks entri BLOB "UserData" (-1 bila tidak ada). */
        val userDataIndex: Int,
        /** Payload UserData asli (null bila tidak ada). */
        val userData: ByteArray?,
        /** Semua field editor (wadah + UserData). */
        val fields: List<Field>,
        /** Model terstruktur UserData (null bila tidak ada). */
        val userDataModel: UdModel?,
    )

    private val MAGICS = setOf("2CFG", "XCFG")
    private const val SEAL_LEN = 32

    // Nama config-set + salt segel (dulu konstanta di
    // sini) sejak v1.50.0 hanya ada di vault Rust —
    // lihat sealHex di bawah.

    private const val ACHI_GROUP_HASH = 0xA6E8640DL

    /**
     * Nama slot saldo CURR (v1.42.0) — indeks langsung
     * enum eCurrencyType game, TERBUKTI dari layar Shop
     * Kas 2 Des 2026 : slot 0
     * Coins = 7.500 dan slot 6 Platinum = 10 cocok
     * persis dengan save; pemetaan saingan ("11 enum
     * valid pertama") gugur oleh Microchip (slot 7 = 0
     * di layar). Slot 9 Respect Point = INDIKASI (nama
     * dari enum; tidak tampil di bar Shop). Slot 1/8/10
     * SENGAJA tanpa nama — slot enum tak terpakai,
     * belum teridentifikasi (ikon dollar layar pun
     * belum terpetakan ke slot mana pun).
     */
    val CURR_SLOT_NAMES: Map<Int, String> = mapOf(
        0 to "Coins",
        2 to "Iron (Material)",
        3 to "Plastic (Material)",
        4 to "Gold (Material)",
        5 to "Copper (Material)",
        6 to "Platinum",
        7 to "Microchip (Material)",
        9 to "Respect Point (indikasi)",
    )

    /**
     * Slot CURR yang diisi tombol "Semua Mata Uang &
     * Material Maksimal" (v1.42.0). Slot 9 TIDAK ikut
     * (masih indikasi) dan slot tak dikenal (1/8/10)
     * tidak disentuh.
     */
    val CURR_MAX_SLOTS: List<Int> = listOf(0, 2, 3, 4, 5, 6, 7)

    /** Nilai yang ditahan tombol maksimal CURR (v1.42.0). */
    const val CURR_MAX_VALUE: Long = 999999L

    /**
     * Pola f2 kendaraan paling terprogres di save asli
     * (v1.42.0): 93 pada 8 dari 40 record VEHC di kedua
     * sampel Kas. Arti f2 = bitmask progres/upgrade
     * (INDIKASI — belum terbukti berarti "dimiliki";
     * kendaraan aktif Kas sendiri ber-f2 10). Dipakai
     * tombol percobaan "Buka Semua Kendaraan" hanya
     * untuk record yang f2-nya masih 0.
     */
    const val VEHC_TRIAL_PATTERN: Long = 93L

    /** File ini save OTR 2 yang sah? (deteksi konten ketat). */
    fun isOtrFile(bytes: ByteArray): Boolean = parse(bytes) != null

    /**
     * Segel MD5 (hex lowercase) atas body file —
     * dihitung di vault Rust (VaultNative.otrSeal)
     * sejak v1.50.0; nama config-set + salt segel
     * tidak lagi ada di Kotlin.
     */
    fun sealHex(body: ByteArray): String = VaultNative.otrSeal(body)

    // ------------------------------------------------------------------
    // Pembaca seksi yang ketat: overrun = SectionFail (seksi jadi
    // verbatim), mencerminkan konsumsi byte persis loader.
    // ------------------------------------------------------------------

    private class SectionFail : Exception()

    private class Reader(val d: ByteArray) {
        var p = 0

        fun left(): Int = d.size - p

        private fun need(n: Int) {
            if (n < 0 || p + n > d.size) throw SectionFail()
        }

        fun i32(): Int {
            need(4)
            val v = i32le(d, p)
            p += 4
            return v
        }

        /** u32 sebagai Long tak bertanda. */
        fun u32(): Long = i32().toLong() and 0xFFFFFFFFL

        fun i64(): Long {
            need(8)
            var v = 0L
            for (i in 0..7) {
                v = v or ((d[p + i].toLong() and 0xFF) shl (8 * i))
            }
            p += 8
            return v
        }

        /** u64 sebagai bit mentah Long. */
        fun u64(): Long = i64()

        fun f32(): Float = Float.fromBits(i32())

        fun f64(): Double = Double.fromBits(i64())

        /** readData(n) loader: data + padding nol ke align4. */
        fun data(n: Int): ByteArray {
            need(n)
            val v = d.copyOfRange(p, p + n)
            p += (n + 3) and -4
            if (p > d.size) throw SectionFail()
            return v
        }

        /** Baca mentah persis n byte (tanpa padding). */
        fun raw(n: Int): ByteArray {
            need(n)
            val v = d.copyOfRange(p, p + n)
            p += n
            return v
        }
    }

    /** Field blob [i32 panjang][data][pad align4]. */
    private fun blobField(r: Reader, name: String, kind: FKind = FKind.BLOB): UdField {
        val ln = r.i32()
        if (ln < 0) throw SectionFail()
        return UdField(name, kind, r.data(ln))
    }

    /**
     * Daftar sTuningItem: [i32 count] lalu per item
     * blob bitstream. Item melewati byte tersimpan
     * bersifat implisit (loader membaca 0 di ujung
     * chunk) — hanya item tersimpan yang jadi field,
     * count dipertahankan sebagai field sendiri.
     */
    private fun tuningFields(r: Reader, prefix: String): MutableList<UdField> {
        val cnt = r.i32()
        val out = mutableListOf(UdField("${prefix}_count", FKind.I32, cnt))
        for (i in 0 until cnt) {
            if (r.left() < 4) break
            out.add(blobField(r, "$prefix[$i]"))
        }
        return out
    }

    /** Baca satu skalar model dari reader. */
    private fun readScalar(r: Reader, kind: FKind): Any = when (kind) {
        FKind.I32 -> r.i32()
        FKind.U32 -> r.u32()
        FKind.I64 -> r.i64()
        FKind.U64 -> r.u64()
        FKind.F32 -> r.f32()
        FKind.F64 -> r.f64()
        else -> throw SectionFail()
    }

    /** Tambahkan [count][record x kinds] bernama listName ke out. */
    private fun recordList(
        out: MutableList<UdField>,
        r: Reader,
        listName: String,
        kinds: List<FKind>,
    ) {
        val n = r.i32()
        out.add(UdField("${listName}_count", FKind.I32, n))
        for (i in 0 until n) {
            for ((j, kd) in kinds.withIndex()) {
                out.add(UdField("$listName[$i].f$j", kd, readScalar(r, kd)))
            }
        }
    }

    // ------------------------------------------------------------------
    // Parser per seksi (transliterasi model Python terbukti —
    // otr2_editor.py PART 3; gerbang versi sama dengan loader).
    // ------------------------------------------------------------------

    private fun secRoam(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(
            UdField("map_id", FKind.I32, r.i32()),
            UdField("field_1", FKind.F32, r.f32()),
            UdField("field_2", FKind.I32, r.i32()),
            UdField("field_3", FKind.I32, r.i32()),
        )
        val n = r.i32()
        f.add(UdField("doubles_count", FKind.I32, n))
        for (i in 0 until n) {
            f.add(UdField("doubles[$i]", FKind.F64, r.f64()))
        }
        f.add(UdField("tail_0", FKind.I32, r.i32()))
        f.add(UdField("tail_1", FKind.I32, r.i32()))
        return f
    }

    private fun secMaps(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(
            UdField("map_id", FKind.I32, r.i32()),
            UdField("flag_1", FKind.I32, r.i32()),
            blobField(r, "actor_set"),
        )
        val n = r.i32()
        f.add(UdField("spawn_count", FKind.I32, n))
        for (i in 0 until n) {
            f.add(UdField("spawn[$i].id", FKind.I32, r.i32()))
            f.add(blobField(r, "spawn[$i].data"))
        }
        f.add(UdField("width", FKind.I32, r.i32()))
        f.add(UdField("height", FKind.I32, r.i32()))
        f.add(blobField(r, "grid_rle"))
        f.add(UdField("tail_f1", FKind.I32, r.i32()))
        if (v >= 57) {
            f.add(UdField("tail_f2", FKind.I32, r.i32()))
        }
        val rc = r.i32()
        f.add(UdField("record_count", FKind.I32, rc))
        val names = listOf("f00", "f0c", "f10", "f14", "f18", "f1c", "f04", "f08", "f20")
        for (i in 0 until rc) {
            for (nm in names) {
                f.add(UdField("record[$i].$nm", FKind.I32, r.i32()))
            }
        }
        return f
    }

    private fun secChal(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf<UdField>()
        val n = r.i32()
        f.add(UdField("count", FKind.I32, n))
        val kinds = listOf(FKind.I32, FKind.I32, FKind.I32, FKind.F32, FKind.I32, FKind.I32)
        for (i in 0 until n) {
            for ((j, kd) in kinds.withIndex()) {
                f.add(UdField("record[$i].f$j", kd, readScalar(r, kd)))
            }
        }
        return f
    }

    private fun secVehc(r: Reader, v: Long): MutableList<UdField> =
        mutableListOf(
            UdField("vehicle_id", FKind.I32, r.i32()),
            UdField("flags", FKind.I32, r.i32()),
        )

    private fun secVhcs(r: Reader, v: Long): MutableList<UdField> {
        val parts = r.i32()
        val subv = r.i32()
        val f = mutableListOf(
            UdField("parts_count", FKind.I32, parts),
            UdField("subversion", FKind.I32, subv),
            UdField("field_4", FKind.I32, r.i32()),
            UdField("cfg_id", FKind.I32, r.i32()),
        )
        for (i in 0 until parts) {
            f.add(UdField("part[$i]", FKind.I32, r.i32()))
        }
        for (nm in listOf("paint_a0", "paint_a1", "paint_a2")) {
            f.add(UdField(nm, FKind.I32, r.i32()))
        }
        if (subv >= 4) {
            f.add(UdField("paint_a3", FKind.I32, r.i32()))
        }
        f.add(UdField("paint_b0", FKind.I32, r.i32()))
        f.add(UdField("paint_b1", FKind.I32, r.i32()))
        for (i in 0 until 6) {
            f.add(UdField("paint_f[$i]", FKind.F32, r.f32()))
        }
        recordList(f, r, "list_a", listOf(FKind.I32, FKind.I32, FKind.U32, FKind.I32))
        recordList(f, r, "list_b", listOf(FKind.I32, FKind.U32, FKind.I32))
        recordList(f, r, "list_c", listOf(FKind.U32, FKind.I32))
        f.add(UdField("field_e8", FKind.I32, r.i32()))
        f.addAll(tuningFields(r, "tuning"))
        f.add(UdField("byte_flag", FKind.U32, r.u32()))
        val bn = r.u32()
        f.add(UdField("byte_list_count", FKind.U32, bn))
        for (i in 0 until bn.toInt()) {
            f.add(UdField("byte_list[$i]", FKind.U32, r.u32()))
        }
        f.add(UdField("field_f64", FKind.F64, r.f64()))
        f.add(UdField("field_i32", FKind.I32, r.i32()))
        for (i in 0 until 7) {
            f.add(UdField("param_f[$i]", FKind.F32, r.f32()))
        }
        f.add(UdField("bitfield", FKind.U32, r.u32()))
        for (i in 0 until parts) {
            f.add(UdField("material[$i]", FKind.U32, r.u32()))
        }
        var masks = if (subv != 0) 1 else 0
        if (subv >= 4) masks = 4
        for (g in 0 until masks) {
            for (i in 0 until 4) {
                f.add(UdField("mask${g + 1}[$i]", FKind.U64, r.u64()))
            }
        }
        val dc = r.i32()
        f.add(UdField("decal_count", FKind.I32, dc))
        if (dc >= 1) {
            f.add(blobField(r, "decal_data"))
        }
        return f
    }

    private fun secFavo(r: Reader, v: Long): MutableList<UdField> {
        val n = r.i32()
        val f = mutableListOf(UdField("count", FKind.I32, n))
        for (i in 0 until n) {
            f.add(UdField("id[$i]", FKind.I32, r.i32()))
        }
        return f
    }

    private fun secChar(r: Reader, v: Long): MutableList<UdField> {
        val n = r.i32()
        val f = mutableListOf(
            UdField("count", FKind.I32, n),
            UdField("field_0", FKind.I32, r.i32()),
        )
        for (i in 0 until n) {
            f.add(UdField("pair[$i].a", FKind.I32, r.i32()))
            f.add(UdField("pair[$i].b", FKind.I32, r.i32()))
        }
        return f
    }

    private fun secPwup(r: Reader, v: Long): MutableList<UdField> {
        val n = r.i32()
        val f = mutableListOf(UdField("count", FKind.I32, n))
        for (i in 0 until n) {
            f.add(UdField("value[$i]", FKind.I32, r.i32()))
        }
        return f
    }

    private fun secCurr(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(
            UdField("field_a", FKind.I32, r.i32()),
            UdField("field_b", FKind.I32, r.i32()),
        )
        val n = r.i32()
        f.add(UdField("count", FKind.I32, n))
        for (i in 0 until n) {
            f.add(UdField("balance[$i]", FKind.I32, r.i32()))
        }
        f.add(UdField("tail", FKind.I32, r.i32()))
        return f
    }

    private fun secVipc(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(
            UdField("field_0_i64", FKind.I64, r.i64()),
            UdField("field_1_u64", FKind.U64, r.u64()),
            UdField("field_2", FKind.I32, r.i32()),
        )
        if (v >= 47) {
            f.add(UdField("field_3_i64", FKind.I64, r.i64()))
            f.add(UdField("field_4_u64", FKind.U64, r.u64()))
            f.add(UdField("field_5", FKind.I32, r.i32()))
        }
        return f
    }

    private fun secInvy(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(blobField(r, "data"))
        val n = r.u32()
        f.add(UdField("count", FKind.U32, n))
        for (i in 0 until n.toInt()) {
            f.add(UdField("item[$i]", FKind.U32, r.u32()))
        }
        return f
    }

    private fun secCard(r: Reader, v: Long): MutableList<UdField> {
        val n = r.i32()
        val f = mutableListOf(UdField("count", FKind.I32, n))
        for (i in 0 until n) {
            for (j in 0 until 3) {
                f.add(UdField("record[$i].f$j", FKind.I32, r.i32()))
            }
        }
        f.add(UdField("tail_0", FKind.I32, r.i32()))
        f.add(UdField("timestamp", FKind.U64, r.u64()))
        f.add(UdField("field_f32", FKind.F32, r.f32()))
        f.add(UdField("tail_1", FKind.I32, r.i32()))
        return f
    }

    private fun secXads(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(
            UdField("flag_0", FKind.I32, r.i32()),
            UdField("flag_1", FKind.I32, r.i32()),
            UdField("field_2", FKind.U32, r.u32()),
        )
        if (v >= 53) {
            f.add(UdField("field_3", FKind.I32, r.i32()))
        }
        if (v >= 60) {
            f.add(UdField("field_4", FKind.I32, r.i32()))
        }
        return f
    }

    private fun secCtrl(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf<UdField>()
        var i = 0
        while (true) {
            val idx = r.i32()
            if (idx == -1) {
                f.add(UdField("terminator", FKind.I32, idx))
                break
            }
            f.add(UdField("record[$i].index", FKind.I32, idx))
            f.add(UdField("record[$i].sub", FKind.I32, r.i32()))
            f.add(UdField("record[$i].a", FKind.F32, r.f32()))
            f.add(UdField("record[$i].b", FKind.F32, r.f32()))
            i++
        }
        f.add(UdField("tail_f32", FKind.F32, r.f32()))
        f.add(UdField("tail_0", FKind.I32, r.i32()))
        f.add(UdField("tail_bool", FKind.I32, r.i32()))
        f.add(UdField("tail_1", FKind.I32, r.i32()))
        if (v >= 62) {
            f.add(UdField("tail_f32_2", FKind.F32, r.f32()))
            f.add(UdField("tail_f32_3", FKind.F32, r.f32()))
        }
        return f
    }

    private fun secSess(r: Reader, v: Long): MutableList<UdField> =
        mutableListOf(UdField("timestamp", FKind.U64, r.u64()))

    private fun secPlay(r: Reader, v: Long): MutableList<UdField> =
        mutableListOf(
            UdField("word_0", FKind.I32, r.i32()),
            UdField("word_1", FKind.I32, r.i32()),
        )

    private fun secSett(r: Reader, v: Long): MutableList<UdField> =
        mutableListOf(
            UdField("word_0", FKind.I32, r.i32()),
            UdField("word_1", FKind.I32, r.i32()),
            UdField("word_2", FKind.I32, r.i32()),
        )

    private fun secSta0(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf<UdField>()
        var i = 0
        while (true) {
            val idx = r.i32()
            if (idx == -1) {
                f.add(UdField("terminator", FKind.I32, idx))
                break
            }
            f.add(UdField("pair[$i].index", FKind.I32, idx))
            f.add(UdField("pair[$i].value", FKind.U32, r.u32()))
            i++
        }
        return f
    }

    private fun secAchi(r: Reader, v: Long): MutableList<UdField> {
        val n = r.i32()
        val f = mutableListOf(UdField("count", FKind.I32, n))
        for (i in 0 until n) {
            f.add(UdField("record[$i].group_hash", FKind.U32, r.u32()))
            f.add(UdField("record[$i].hash", FKind.U32, r.u32()))
            f.add(UdField("record[$i].state", FKind.I32, r.i32()))
        }
        return f
    }

    private fun secGui(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(
            UdField("field_0", FKind.I32, r.i32()),
            UdField("field_1", FKind.I32, r.i32()),
            UdField("field_2", FKind.F32, r.f32()),
            UdField("field_3", FKind.I32, r.i32()),
        )
        if (v >= 49) {
            f.add(UdField("field_4", FKind.U32, r.u32()))
        }
        if (v >= 52) {
            f.add(UdField("field_5", FKind.U32, r.u32()))
        }
        return f
    }

    private fun secItem(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(UdField("field_0", FKind.I32, r.i32()))
        f.addAll(tuningFields(r, "tuning"))
        f.add(UdField("field_1", FKind.I32, r.i32()))
        val n = r.i32()
        f.add(UdField("count", FKind.I32, n))
        for (i in 0 until n) {
            f.add(UdField("record[$i].key", FKind.U32, r.u32()))
            f.add(UdField("record[$i].value", FKind.I32, r.i32()))
        }
        if (r.left() > 0) {
            // 4 byte ekor tidak dibaca loader v74 — verbatim.
            f.add(UdField("trailing", FKind.RAW, r.raw(r.left())))
        }
        return f
    }

    private fun secTask(r: Reader, v: Long): MutableList<UdField> {
        val n = r.i32()
        val f = mutableListOf(UdField("count", FKind.I32, n))
        for (i in 0 until n) {
            f.add(UdField("task[$i].id", FKind.I32, r.i32()))
            val pc = r.i32()
            f.add(UdField("task[$i].progress_count", FKind.I32, pc))
            for (j in 0 until pc) {
                f.add(UdField("task[$i].progress[$j]", FKind.F32, r.f32()))
            }
            f.add(UdField("task[$i].i64", FKind.I64, r.i64()))
            f.add(UdField("task[$i].flags", FKind.I32, r.i32()))
            f.add(UdField("task[$i].field_2c", FKind.I32, r.i32()))
            f.add(UdField("task[$i].field_30", FKind.I32, r.i32()))
        }
        f.add(UdField("current_task_id", FKind.I32, r.i32()))
        for (nm in listOf("vec_a", "vec_b")) {
            val m = r.i32()
            f.add(UdField("${nm}_count", FKind.I32, m))
            for (i in 0 until m) {
                f.add(UdField("$nm[$i]", FKind.I32, r.i32()))
            }
        }
        f.add(UdField("tail", FKind.I32, r.i32()))
        return f
    }

    private fun secTime(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf<UdField>()
        for (i in 0 until 3) {
            f.add(UdField("timestamp_$i", FKind.I64, r.i64()))
        }
        val n = r.i32()
        f.add(UdField("count", FKind.I32, n))
        for (i in 0 until n) {
            if (v > 67) {
                f.add(UdField("timer[$i].flag", FKind.I32, r.i32()))
                f.add(UdField("timer[$i].id", FKind.I32, r.i32()))
            } else {
                // Layout terpaket versi <= 67: satu u32
                // (flag di byte teratas, id di 24 bit bawah).
                val packed = r.u32()
                f.add(UdField("timer[$i].flag", FKind.I32, ((packed ushr 24) and 0xFF).toInt()))
                f.add(UdField("timer[$i].id", FKind.I32, (packed and 0xFFFFFFL).toInt()))
            }
            f.add(UdField("timer[$i].expiry", FKind.I64, r.i64()))
        }
        return f
    }

    private fun secMult(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(
            UdField("field_0", FKind.I32, r.i32()),
            UdField("field_1", FKind.F32, r.f32()),
            UdField("field_2", FKind.U32, r.u32()),
            UdField("field_3_u16", FKind.U32, r.u32()),
        )
        for (i in 0 until 4) {
            f.add(UdField("bool_$i", FKind.I32, r.i32()))
        }
        if (v >= 61) {
            f.add(UdField("bool_4", FKind.I32, r.i32()))
        }
        if (v >= 73) {
            f.add(UdField("bool_5", FKind.I32, r.i32()))
        }
        f.add(blobField(r, "player_name", FKind.STR))
        if (v >= 45) {
            f.add(UdField("bool_6", FKind.I32, r.i32()))
            val n = r.u32()
            f.add(UdField("id_count", FKind.U32, n))
            for (i in 0 until n.toInt()) {
                f.add(UdField("id[$i]", FKind.U64, r.u64()))
            }
        }
        if (v != 45L) {
            f.add(UdField("tail_u64", FKind.U64, r.u64()))
        }
        if (v >= 59) {
            f.add(UdField("tail_u32", FKind.U32, r.u32()))
        }
        return f
    }

    private fun secSoff(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(UdField("field_0", FKind.I32, r.i32()))
        val n = r.u32()
        f.add(UdField("count", FKind.U32, n))
        for (i in 0 until n.toInt()) {
            f.add(UdField("record[$i].f0", FKind.I32, r.i32()))
            f.add(UdField("record[$i].f1", FKind.U32, r.u32()))
            f.add(UdField("record[$i].f2", FKind.I64, r.i64()))
        }
        return f
    }

    private fun secSeve(r: Reader, v: Long): MutableList<UdField> {
        val n = r.u32()
        val f = mutableListOf(UdField("count", FKind.U32, n))
        val kinds = listOf(
            FKind.I32, FKind.I32, FKind.U32, FKind.U32, FKind.I64,
            FKind.I64, FKind.I32, FKind.I32, FKind.U32,
        )
        for (i in 0 until n.toInt()) {
            for ((j, kd) in kinds.withIndex()) {
                f.add(UdField("record[$i].f$j", kd, readScalar(r, kd)))
            }
        }
        return f
    }

    private fun secSeas(r: Reader, v: Long): MutableList<UdField> {
        val n = r.u32()
        val f = mutableListOf(UdField("count", FKind.U32, n))
        val head = listOf(FKind.I32, FKind.I32, FKind.I32, FKind.I32, FKind.F32)
        for (i in 0 until n.toInt()) {
            for ((j, kd) in head.withIndex()) {
                f.add(UdField("record[$i].f$j", kd, readScalar(r, kd)))
            }
            val n1 = r.u32()
            f.add(UdField("record[$i].id_count", FKind.U32, n1))
            for (j in 0 until n1.toInt()) {
                f.add(UdField("record[$i].id[$j]", FKind.U64, r.u64()))
            }
            val n2 = r.u32()
            f.add(UdField("record[$i].sub_count", FKind.U32, n2))
            val sub = listOf(FKind.I32, FKind.I32, FKind.F32, FKind.F32)
            for (j in 0 until n2.toInt()) {
                for ((k, kd) in sub.withIndex()) {
                    f.add(UdField("record[$i].sub[$j].f$k", kd, readScalar(r, kd)))
                }
            }
        }
        return f
    }

    private fun secDust(r: Reader, v: Long): MutableList<UdField> {
        val n = r.u32()
        val f = mutableListOf(UdField("count", FKind.U32, n))
        for (i in 0 until n.toInt()) {
            for (j in 0 until 4) {
                f.add(UdField("record[$i].f$j", FKind.I32, r.i32()))
            }
        }
        return f
    }

    private fun secEcst(r: Reader, v: Long): MutableList<UdField> {
        val n = r.u32()
        val f = mutableListOf(UdField("count", FKind.U32, n))
        for (i in 0 until n.toInt()) {
            f.add(UdField("item[$i].flag", FKind.I32, r.i32()))
        }
        f.addAll(tuningFields(r, "tuning"))
        return f
    }

    private fun secShop(r: Reader, v: Long): MutableList<UdField> {
        val n = r.i32()
        val f = mutableListOf(UdField("count", FKind.I32, n))
        for (i in 0 until n) {
            for (j in 0 until 3) {
                f.add(UdField("record[$i].f$j", FKind.I32, r.i32()))
            }
        }
        return f
    }

    private fun secSeed(r: Reader, v: Long): MutableList<UdField> {
        val n = r.u32()
        val f = mutableListOf(UdField("count", FKind.U32, n))
        for (i in 0 until n.toInt()) {
            f.add(UdField("value[$i]", FKind.U64, r.u64()))
        }
        return f
    }

    private fun secColl(r: Reader, v: Long): MutableList<UdField> {
        val n = r.i32()
        // Data dibaca readData: panjang align4(count), tetap.
        return mutableListOf(
            UdField("count", FKind.I32, n),
            UdField("data", FKind.RAW, r.raw((n + 3) and -4)),
        )
    }

    private fun secInst(r: Reader, v: Long): MutableList<UdField> {
        val f = mutableListOf(
            UdField("timestamp", FKind.U64, r.u64()),
            UdField("field_1", FKind.U32, r.u32()),
        )
        if (r.left() >= 1) {
            for (i in 2..5) {
                f.add(UdField("field_$i", FKind.U32, r.u32()))
            }
        }
        return f
    }

    private val SECTION_PARSERS: Map<String, (Reader, Long) -> MutableList<UdField>> =
        mapOf(
            "ROAM" to ::secRoam, "MAPS" to ::secMaps, "CHAL" to ::secChal,
            "VEHC" to ::secVehc, "VHCS" to ::secVhcs, "FAVO" to ::secFavo,
            "CHAR" to ::secChar, "PWUP" to ::secPwup, "CURR" to ::secCurr,
            "VIPC" to ::secVipc, "INVY" to ::secInvy, "CARD" to ::secCard,
            "XADS" to ::secXads, "CTRL" to ::secCtrl,
            "UNIT" to { r: Reader, _: Long ->
                mutableListOf(UdField("value", FKind.I32, r.i32()))
            },
            "WHAT" to { r: Reader, _: Long ->
                mutableListOf(UdField("value", FKind.I32, r.i32()))
            },
            "TUTO" to { r: Reader, _: Long ->
                mutableListOf(UdField("value", FKind.I32, r.i32()))
            },
            "SESS" to ::secSess, "PLAY" to ::secPlay, "SETT" to ::secSett,
            "STA0" to ::secSta0, "ACHI" to ::secAchi, "GUI" to ::secGui,
            "ITEM" to ::secItem, "TASK" to ::secTask, "TIME" to ::secTime,
            "MULT" to ::secMult, "SOFF" to ::secSoff, "SEVE" to ::secSeve,
            "SEAS" to ::secSeas, "DUST" to ::secDust, "ECST" to ::secEcst,
            "SHOP" to ::secShop, "SEED" to ::secSeed, "COLL" to ::secColl,
            "INST" to ::secInst,
        )

    /**
     * Urai satu seksi secara terstruktur. Mengembalikan
     * (fields, variant) atau null bila tag tak dikenal
     * atau parser tidak mengonsumsi data PERSIS sampai
     * akhir (pemanggil mempertahankan seksi verbatim).
     */
    private fun parseSectionFields(
        tagKey: String,
        data: ByteArray,
        version: Long,
    ): Pair<MutableList<UdField>, Int>? {
        val parser = SECTION_PARSERS[tagKey] ?: return null
        val r = Reader(data)
        val fields = try {
            parser(r, version)
        } catch (e: SectionFail) {
            return null
        }
        if (r.p != data.size) return null
        for (fd in fields) {
            if (fd.kind == FKind.STR) {
                val b = fd.value as ByteArray
                if (!SaveEntry.isValidUtf8(b)) return null
                fd.value = String(b, Charsets.UTF_8)
            }
        }
        val variant = if (tagKey == "TIME" && version <= 67) 1 else 0
        return fields to variant
    }

    /** Serialisasi field model kembali ke byte seksi. */
    private fun buildSectionData(sec: UdSection): ByteArray {
        val fields = sec.fields ?: return sec.rawData
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < fields.size) {
            val fd = fields[i]
            if (sec.tagKey == "TIME" && sec.variant == 1 &&
                fd.name.endsWith(".flag")
            ) {
                // Layout terpaket <= 67: flag+id dalam satu u32.
                val idf = fields[i + 1]
                val packed = ((fd.value as Int and 0xFF) shl 24) or
                    (idf.value as Int and 0xFFFFFF)
                writeI32leTo(out, packed)
                i += 2
                continue
            }
            when (fd.kind) {
                FKind.I32 -> writeI32leTo(out, fd.value as Int)
                FKind.U32 -> writeI32leTo(out, (fd.value as Long).toInt())
                FKind.I64, FKind.U64 -> writeI64leTo(out, fd.value as Long)
                FKind.F32 -> writeI32leTo(out, (fd.value as Float).toBits())
                FKind.F64 -> writeI64leTo(out, (fd.value as Double).toBits())
                FKind.BLOB, FKind.STR -> {
                    val b = if (fd.kind == FKind.STR) {
                        (fd.value as String).toByteArray(Charsets.UTF_8)
                    } else {
                        fd.value as ByteArray
                    }
                    writeI32leTo(out, b.size)
                    out.write(b)
                    repeat((-b.size).mod(4)) { out.write(0) }
                }
                FKind.RAW -> out.write(fd.value as ByteArray)
            }
            i++
        }
        return out.toByteArray()
    }

    /** Serialisasi seluruh payload UserData dari model. */
    private fun buildUserData(model: UdModel): ByteArray {
        val out = ByteArrayOutputStream()
        for (w in model.words) {
            writeI32leTo(out, w.toInt())
        }
        for (sec in model.sections) {
            val data = buildSectionData(sec)
            out.write(sec.tagRaw)
            writeI32leTo(out, data.size)
            out.write(data)
        }
        return out.toByteArray()
    }

    // ------------------------------------------------------------------
    // Parse wadah + UserData
    // ------------------------------------------------------------------

    /**
     * Parse + validasi ketat config.dat. Mengembalikan
     * null bila magic salah, file terlalu pendek,
     * framing entri tidak pas, segel MD5 tidak cocok,
     * atau aliran seksi UserData tidak pas
     * (fail-closed).
     */
    fun parse(bytes: ByteArray): Doc? {
        if (bytes.size < 8 + SEAL_LEN) return null
        val magic = String(bytes, 0, 4, Charsets.US_ASCII)
        if (magic !in MAGICS) return null
        val bodyEnd = bytes.size - SEAL_LEN
        val trailer = String(bytes, bodyEnd, SEAL_LEN, Charsets.US_ASCII)
        if (!trailer.all { it in '0'..'9' || it in 'a'..'f' }) return null
        if (sealHex(bytes.copyOfRange(0, bodyEnd)) != trailer) return null
        val counter = u32le(bytes, 4)

        val entries = ArrayList<CEntry>()
        var off = 8
        while (off < bodyEnd) {
            if (off + 8 > bodyEnd) return null
            val type = String(bytes, off, 4, Charsets.US_ASCII)
            val total = u32le(bytes, off + 4)
            if (total < 9 || off + total > bodyEnd) return null
            var nul = -1
            for (i in off + 8 until (off + total).toInt()) {
                if (bytes[i] == 0.toByte()) {
                    nul = i
                    break
                }
            }
            if (nul < 0) return null
            val nameBytes = bytes.copyOfRange(off + 8, nul)
            if (!SaveEntry.isValidUtf8(nameBytes)) return null
            val name = String(nameBytes, Charsets.UTF_8)
            val rawValue = bytes.copyOfRange(nul + 1, (off + total).toInt())
            when (type) {
                "FLOT", "INTR" -> if (rawValue.size != 4) return null
                "STRG" -> {
                    if (rawValue.isEmpty() || rawValue[rawValue.size - 1] != 0.toByte()) {
                        return null
                    }
                    val firstNul = rawValue.indexOf(0)
                    if (!SaveEntry.isValidUtf8(rawValue.copyOfRange(0, firstNul))) {
                        return null
                    }
                }
                "BLOB" -> {
                    if (rawValue.size < 4) return null
                    if (u32le(rawValue, 0) != (rawValue.size - 4).toLong()) return null
                }
            }
            entries.add(CEntry(type, name, rawValue))
            off += total.toInt()
        }
        if (off != bodyEnd) return null

        val fields = ArrayList<Field>()
        fields.add(
            Field(
                "otrCounter", Kind.UINT, counter.toString(), readOnly = true,
                note = "Counter simpan OTR 2 — naik 1 tiap game menyimpan, dipertahankan apa adanya",
            )
        )
        fields.add(
            Field(
                "otrSeal", Kind.STRG,
                JSONObject.quote("cocok — segel MD5 sesuai isi file"),
                readOnly = true,
                note = "Status verifikasi segel integritas MD5 (dihitung ulang otomatis setiap simpan)",
            )
        )
        var userDataIndex = -1
        var userData: ByteArray? = null
        for ((i, e) in entries.withIndex()) {
            when (e.type) {
                "FLOT" -> fields.add(
                    Field(
                        "otr/${e.name}", Kind.FLOAT,
                        Float.fromBits(i32le(e.rawValue, 0)).toString(),
                        readOnly = false,
                        note = "Pengaturan OTR 2 (FLOT) — ${e.name}",
                        containerEntry = i,
                    )
                )
                "INTR" -> fields.add(
                    Field(
                        "otr/${e.name}", Kind.INT,
                        i32le(e.rawValue, 0).toString(),
                        readOnly = false,
                        note = "Pengaturan OTR 2 (INTR) — ${e.name}",
                        containerEntry = i,
                    )
                )
                "STRG" -> {
                    val end = e.rawValue.indexOf(0)
                    val value = String(e.rawValue, 0, end, Charsets.UTF_8)
                    fields.add(
                        Field(
                            "otr/${e.name}", Kind.STRG, JSONObject.quote(value),
                            readOnly = false,
                            note = "Pengaturan OTR 2 (STRG) — ${e.name}",
                            containerEntry = i,
                        )
                    )
                }
                "BLOB" -> {
                    if (e.name == "UserData" && userDataIndex < 0) {
                        userDataIndex = i
                        userData = e.rawValue.copyOfRange(4, e.rawValue.size)
                    } else {
                        fields.add(rawField("otr/raw/blob/${e.name}", e.rawValue))
                    }
                }
                else -> fields.add(rawField("otr/raw/entry/${e.name}", e.rawValue))
            }
        }
        var userDataModel: UdModel? = null
        val blob = userData
        if (blob != null) {
            userDataModel = parseUserData(blob, fields) ?: return null
        }
        // Grup "Mata Uang & Material" (v1.42.0): entri
        // saldo CURR diangkat ke atas daftar entri
        // (tepat sesudah info wadah otrCounter/otrSeal,
        // urut slot) supaya mata uang + material
        // langsung ketemu tanpa menggulir seluruh
        // UserData. Murni urutan tampil — build
        // mencari field dari kunci, jadi hasil rakit
        // tidak berubah (round-trip tetap byte-identik).
        val head = fields.filter { it.key == "otrCounter" || it.key == "otrSeal" }
        val curr = fields.filter { it.key.startsWith("otr/curr/") }
            .sortedBy { it.key.removePrefix("otr/curr/").toIntOrNull() ?: Int.MAX_VALUE }
        val rest = fields.filter {
            it.key != "otrCounter" && it.key != "otrSeal" &&
                !it.key.startsWith("otr/curr/")
        }
        return Doc(
            magic, counter, entries, userDataIndex, userData,
            head + curr + rest, userDataModel,
        )
    }

    /**
     * Urai payload UserData menjadi model: header
     * 16 byte (4 word) + seksi [tag][u32 size][data]
     * yang wajib mengonsumsi payload PERSIS sampai
     * akhir. Menambah field editor untuk word header
     * dan setiap field seksi ke [fields]. Seksi yang
     * tidak terurai terstruktur (tag tak dikenal /
     * layout tidak pas) dipertahankan verbatim dan
     * tampil sebagai entri hex hanya-lihat.
     * Mengembalikan null bila framing seksi rusak.
     */
    private fun parseUserData(blob: ByteArray, fields: ArrayList<Field>): UdModel? {
        if (blob.size < 16) return null
        val words = LongArray(4) { u32le(blob, it * 4) }
        val version = words[0]
        val sections = ArrayList<UdSection>()
        var off = 16
        while (off < blob.size) {
            if (off + 8 > blob.size) return null
            val tagRaw = blob.copyOfRange(off, off + 4)
            val size = u32le(blob, off + 4)
            if (size > (blob.size - off - 8).toLong()) return null
            val data = blob.copyOfRange(off + 8, off + 8 + size.toInt())
            val tagKey = String(tagRaw, Charsets.US_ASCII).trimEnd('\u0000')
            val parsed = parseSectionFields(tagKey, data, version)
            if (parsed == null) {
                sections.add(UdSection(tagRaw, tagKey, null, 0, data))
            } else {
                sections.add(UdSection(tagRaw, tagKey, parsed.first, parsed.second, data))
            }
            off += 8 + size.toInt()
        }
        if (off != blob.size) return null
        val model = UdModel(words, sections)

        fields.add(
            Field(
                "otrUserDataVersion", Kind.UINT, version.toString(),
                readOnly = false,
                note = "Versi format UserData OTR 2 (loader game menerima 31..74). " +
                    "PERINGATAN: menaikkan versi tanpa menaikkan struktur bisa membuat " +
                    "loader membaca field yang tidak ada; menurunkan bisa memotong field berversi",
                headerWord = 0,
            )
        )
        for (w in 1..3) {
            fields.add(
                Field(
                    "otr/userdata/word$w", Kind.UINT, words[w].toString(),
                    readOnly = false,
                    note = "Word header UserData #$w OTR 2 — dipertahankan dari file " +
                        "(word1 divalidasi loader <= 7; arti persis belum pasti/INDIKASI)",
                    headerWord = w,
                )
            )
        }
        val tagCounts = HashMap<String, Int>()
        for ((si, sec) in sections.withIndex()) {
            val occ = tagCounts.getOrDefault(sec.tagKey, 0)
            tagCounts[sec.tagKey] = occ + 1
            val secFields = sec.fields
            if (secFields == null) {
                val suffix = if (occ > 0) "#$occ" else ""
                fields.add(rawField("otr/raw/${sec.tagKey}$suffix", sec.rawData))
            } else {
                for ((fi, fd) in secFields.withIndex()) {
                    val (key, uiKind, ro) = uiKeyFor(sec, occ, fd)
                    fields.add(
                        Field(
                            key, uiKind, editorTextFor(fd, uiKind),
                            readOnly = ro,
                            note = noteFor(sec, occ, fd),
                            secIndex = si, udIndex = fi,
                        )
                    )
                }
            }
        }
        return model
    }

    /** Jenis UI untuk jenis model. */
    private fun uiKindOf(kind: FKind): Kind = when (kind) {
        FKind.I32 -> Kind.INT
        FKind.U32 -> Kind.UINT
        FKind.I64 -> Kind.LONG
        FKind.U64 -> Kind.ULONG
        FKind.F32 -> Kind.FLOAT
        FKind.F64 -> Kind.DOUBLE
        FKind.BLOB, FKind.RAW -> Kind.HEX
        FKind.STR -> Kind.STRG
    }

    /** Indeks di dalam nama field berpola "xxx[<i>]...". */
    private fun nameIndex(name: String): String =
        name.substringAfter('[').substringBefore(']')

    /** Lowercase ASCII murni (bebas locale). */
    private fun asciiLower(s: String): String {
        val sb = StringBuilder(s.length)
        for (c in s) {
            sb.append(if (c in 'A'..'Z') c + 32 else c)
        }
        return sb.toString()
    }

    /**
     * Kunci + jenis UI + status hanya-lihat untuk satu
     * field model. Kunci warisan v1.28.0 dipertahankan
     * untuk field yang sudah ada; sisanya sistematis
     * otr/<tag>/<field> (VHCS memakai nomor slot).
     */
    private fun uiKeyFor(
        sec: UdSection,
        occ: Int,
        fd: UdField,
    ): Triple<String, Kind, Boolean> {
        val tag = sec.tagKey
        val uiKind = uiKindOf(fd.kind)
        var ro = fd.name == "terminator"
        val name = fd.name
        val secFields = sec.fields!!
        if (tag == "VHCS") {
            val prefix = "otr/vhcs/$occ"
            return when {
                name == "cfg_id" -> Triple("$prefix/cfg", uiKind, true)
                name.startsWith("part[") ->
                    Triple("$prefix/${nameIndex(name)}", uiKind, ro)
                else -> Triple("$prefix/$name", uiKind, ro)
            }
        }
        if (tag == "VEHC") {
            val vid = secFields.first { it.name == "vehicle_id" }.value as Int
            if (name == "flags") return Triple("otr/vehc/$vid", uiKind, ro)
            if (name == "vehicle_id") return Triple("otr/vehc/$vid/id", uiKind, ro)
        }
        if (occ == 0) {
            when {
                tag == "CURR" && name.startsWith("balance[") ->
                    return Triple("otr/curr/${nameIndex(name)}", uiKind, ro)
                tag == "ACHI" && name.endsWith(".state") ->
                    return Triple("otr/achi/${nameIndex(name)}", uiKind, ro)
                tag == "ACHI" && name.endsWith(".group_hash") ->
                    return Triple("otr/achi/${nameIndex(name)}/group", uiKind, ro)
                tag == "ACHI" && name.endsWith(".hash") ->
                    return Triple("otr/achi/${nameIndex(name)}/hash", uiKind, ro)
                tag == "STA0" && name.endsWith(".value") -> {
                    val i = nameIndex(name).toInt()
                    val idx = secFields[i * 2].value as Int
                    return Triple("otr/stat/$idx", uiKind, ro)
                }
                tag == "PLAY" && name == "word_0" ->
                    return Triple("otr/play/0", Kind.UINT, ro)
                tag == "PLAY" && name == "word_1" ->
                    return Triple("otr/play/1", uiKind, ro)
                tag == "SETT" && name.startsWith("word_") ->
                    return Triple("otr/sett/${name.substring(5)}", uiKind, ro)
                tag == "PWUP" && name.startsWith("value[") ->
                    return Triple("otr/pwup/${nameIndex(name)}", uiKind, ro)
                tag == "TASK" && name == "current_task_id" ->
                    return Triple("otr/task/current", uiKind, ro)
                tag == "TASK" && name.endsWith(".id") ->
                    return Triple("otr/task/${nameIndex(name)}/id", uiKind, true)
                tag == "TASK" && name.endsWith(".flags") ->
                    return Triple("otr/task/${nameIndex(name)}/flags", uiKind, ro)
            }
        }
        val prefix = "otr/" + asciiLower(tag) + if (occ > 0) "#$occ" else ""
        return Triple("$prefix/$name", uiKind, ro)
    }

    /** Teks editor untuk nilai field model. */
    private fun editorTextFor(fd: UdField, uiKind: Kind): String = when (uiKind) {
        Kind.INT -> (fd.value as Int).toString()
        Kind.UINT -> when (fd.kind) {
            FKind.U32 -> (fd.value as Long).toString()
            else -> ((fd.value as Int).toLong() and 0xFFFFFFFFL).toString()
        }
        Kind.LONG -> (fd.value as Long).toString()
        Kind.ULONG -> java.lang.Long.toUnsignedString(fd.value as Long)
        Kind.FLOAT -> (fd.value as Float).toString()
        Kind.DOUBLE -> (fd.value as Double).toString()
        Kind.HEX -> bytesToHex(fd.value as ByteArray)
        Kind.STRG -> JSONObject.quote(fd.value as String)
        Kind.RAW -> JSONObject.quote(bytesToHex(fd.value as ByteArray))
    }

    /** Label jenis model untuk catatan. */
    private fun kindLabel(kind: FKind): String = when (kind) {
        FKind.I32 -> "i32"
        FKind.U32 -> "u32"
        FKind.I64 -> "i64"
        FKind.U64 -> "u64"
        FKind.F32 -> "f32"
        FKind.F64 -> "f64"
        FKind.BLOB -> "blob"
        FKind.STR -> "teks"
        FKind.RAW -> "mentah"
    }

    /**
     * Catatan Bahasa Indonesia yang jujur per field:
     * arti TERBUKTI diberi labelnya; sisanya struktural
     * + INDIKASI (tidak mengarang arti).
     */
    private fun noteFor(sec: UdSection, occ: Int, fd: UdField): String {
        val tag = sec.tagKey
        val name = fd.name
        if (fd.kind == FKind.BLOB) {
            return "Seksi $tag OTR 2 — blob bitstream game ($name); panjang byte " +
                "BOLEH berubah (format [i32 panjang][data]). Salah isi bisa " +
                "membuat seksi ini ditolak loader game"
        }
        if (fd.kind == FKind.RAW) {
            return "Seksi $tag OTR 2 — data heks panjang TETAP ($name); panjang " +
                "byte harus sama persis dengan aslinya"
        }
        if (fd.kind == FKind.STR) {
            return "Nama multiplayer OTR 2 (terbukti) — teks bebas, panjang boleh berubah"
        }
        if (tag == "SEED") {
            return "SEED OTR 2 — state RNG game (PCG32), $name. Mengubahnya bisa " +
                "mengacaukan acakan game; tetap bisa diedit"
        }
        if (name == "terminator") {
            return "Seksi $tag OTR 2 — penanda akhir seksi (-1), dipertahankan apa adanya"
        }
        if (name == "count" || name.endsWith("_count")) {
            return "Seksi $tag OTR 2 — $name (jumlah record). Mengubah jumlah " +
                "tanpa menambah/mengurangi record bisa membuat seksi tidak terbaca game"
        }
        when (tag) {
            "CURR" -> if (name.startsWith("balance[")) {
                val i = nameIndex(name).toInt()
                val nm = CURR_SLOT_NAMES[i]
                return when {
                    nm != null && i == 9 ->
                        "Saldo mata uang OTR 2 — Respect Point " +
                            "(INDIKASI: nama dari enum eCurrencyType; tidak " +
                            "tampil di bar Shop, belum terverifikasi layar)"
                    nm != null ->
                        "Saldo mata uang OTR 2 — $nm " +
                            "(terbukti: indeks langsung enum eCurrencyType, " +
                            "cocok dengan layar Shop)"
                    else ->
                        "Saldo mata uang OTR 2 — Currency $i " +
                            "(belum teridentifikasi: slot enum tak terpakai; " +
                            "jangan ditebak artinya)"
                }
            }
            "VEHC" -> {
                val vid = sec.fields!!.first { it.name == "vehicle_id" }.value as Int
                return if (name == "vehicle_id") {
                    "Kendaraan OTR 2 — id kendaraan (kunci tabel kendaraan game)"
                } else {
                    "Kendaraan OTR 2 id $vid — field f2 " +
                        "(pola bitmask progres/upgrade, arti persis INDIKASI)"
                }
            }
            "VHCS" -> when {
                name == "cfg_id" ->
                    return "Slot kendaraan aktif OTR 2 #$occ — id konfigurasi kendaraan (kunci tabel config game)"
                name.startsWith("part[") ->
                    return "Slot kendaraan aktif OTR 2 #$occ — part[${nameIndex(name)}] (-1 = kosong/stok)"
                name.startsWith("material[") ->
                    return "Slot kendaraan OTR 2 #$occ — indeks material part[${nameIndex(name)}] (sejajar level part)"
                name.startsWith("paint_f[") || name.startsWith("param_f[") ->
                    return "Slot kendaraan OTR 2 #$occ — parameter f32 $name (INDIKASI: warna/efek cat atau fisik kendaraan)"
                name.startsWith("mask") ->
                    return "Slot kendaraan OTR 2 #$occ — bitset 256-bit $name (INDIKASI: dekal/layer)"
                name == "field_f64" ->
                    return "Slot kendaraan OTR 2 #$occ — nilai f64 (INDIKASI: jarak tempuh/waktu pakai)"
                name == "subversion" ->
                    return "Slot kendaraan OTR 2 #$occ — subversion slot. PERINGATAN: " +
                        "mengubahnya mengubah cara loader membaca ekor cat/material seksi ini"
            }
            "ACHI" -> if (name.endsWith(".state")) {
                val i = nameIndex(name).toInt()
                val fields = sec.fields!!
                val group = fields[1 + i * 3].value as Long
                val hash = fields[2 + i * 3].value as Long
                val groupNote = if (group == ACHI_GROUP_HASH) {
                    "grup standar"
                } else {
                    "grup 0x%08x".format(group)
                }
                return "Pencapaian OTR 2 record $i — state " +
                    "(hash 0x%08x, %s; label state 0/1/2 INDIKASI)".format(hash, groupNote)
            }
            "STA0" -> {
                if (name.endsWith(".value")) {
                    val i = nameIndex(name).toInt()
                    val idx = sec.fields!![i * 2].value as Int
                    return "Statistik OTR 2 — stat indeks $idx (tabel statistik global game)"
                }
                if (name.endsWith(".index")) {
                    return "Statistik OTR 2 — indeks stat pasangan ke-${nameIndex(name)}"
                }
            }
            "PLAY" -> return if (name == "word_0") {
                "PLAY OTR 2 — nilai utama (disimpan game sebagai double; arti persis INDIKASI)"
            } else {
                "PLAY OTR 2 — flag bool (versi format >= 69)"
            }
            "SETT" -> return "SETT OTR 2 — word ${name.substring(5)} (struktur terbukti, label arti belum terpetakan)"
            "PWUP" -> return "PWUP OTR 2 — nilai power-up ${nameIndex(name)} (arti persis INDIKASI)"
            "TASK" -> when {
                name == "current_task_id" ->
                    return "Tugas OTR 2 — id tugas saat ini"
                name.endsWith(".id") ->
                    return "Tugas OTR 2 #${nameIndex(name)} — id tugas (kunci tabel tugas game)"
                name.endsWith(".flags") ->
                    return "Tugas OTR 2 #${nameIndex(name)} — flags mentah " +
                        "(3 bool terpisah di bit 0..2; penanda misi selesai belum terbukti)"
            }
            "MAPS" -> when (name) {
                "width" -> return "Peta OTR 2 — lebar peta (sel)"
                "height" -> return "Peta OTR 2 — tinggi peta (sel)"
            }
            "TIME" -> if (name.endsWith(".expiry")) {
                return "Timer OTR 2 — waktu berakhir timer (unix, detik)"
            }
            "SESS", "INST", "CARD" -> if (name == "timestamp") {
                return "Seksi $tag OTR 2 — cap waktu (unix, detik)"
            }
            "MULT" -> if (name == "field_3_u16") {
                return "MULT OTR 2 — field u32 yang disimpan game sebagai u16 (INDIKASI)"
            }
            "CHAR" -> if (name.startsWith("pair[")) {
                return "CHAR OTR 2 — pasangan kustomisasi karakter ${name.removePrefix("pair")} " +
                    "(INDIKASI kuat: a = kategori/slot penampilan, b = id pilihan, -1 = bawaan)"
            }
            "ITEM" -> if (name == "field_0" || name == "field_1") {
                return "ITEM OTR 2 — $name (di-clamp loader ke rentang 10..50 / >= 10)"
            }
        }
        return "Seksi $tag OTR 2 — field $name (${kindLabel(fd.kind)}); struktur " +
            "terbukti dari loader game, arti persis belum pasti (INDIKASI)"
    }

    /** Field hex hanya-lihat untuk data yang belum terpetakan. */
    private fun rawField(key: String, bytes: ByteArray): Field =
        Field(
            key, Kind.RAW, JSONObject.quote(bytesToHex(bytes)),
            readOnly = true,
            note = "Data mentah OTR 2 (dipertahankan apa adanya) — $key",
        )

    // ------------------------------------------------------------------
    // Rakit ulang
    // ------------------------------------------------------------------

    /** Salinan dalam model (byte array disalin juga). */
    private fun copyModel(m: UdModel): UdModel {
        val sections = m.sections.map { sec ->
            UdSection(
                sec.tagRaw, sec.tagKey,
                sec.fields?.map { fd ->
                    UdField(
                        fd.name, fd.kind,
                        when (val v = fd.value) {
                            is ByteArray -> v.copyOf()
                            else -> v
                        },
                    )
                }?.toMutableList(),
                sec.variant, sec.rawData,
            )
        }.toMutableList()
        return UdModel(m.words.copyOf(), sections)
    }

    /**
     * Rakit ulang file dari dokumen + nilai editor
     * (peta kunci field -> teks logis; untuk STRG
     * teksnya string polos, bukan JSON ber-kutip —
     * pemanggil membuka kutipnya). Nilai field yang
     * tidak ada di peta memakai nilai asli dokumen.
     * Hasil diverifikasi dengan parse ulang; kegagalan
     * apa pun melempar IllegalStateException.
     */
    fun build(doc: Doc, values: Map<String, String>): ByteArray {
        val byKey = doc.fields.associateBy { it.key }
        // 1) Salinan model UserData untuk dipatch.
        val model = doc.userDataModel?.let { copyModel(it) }
        // 2) Siapkan rawValue tiap entri wadah.
        val rawValues = doc.entries.map { it.rawValue.copyOf() }.toMutableList()
        for ((key, text) in values) {
            val f = byKey[key] ?: continue
            if (f.readOnly) continue
            when {
                f.headerWord >= 0 -> {
                    val m = model
                        ?: throw IllegalStateException("Field $key tanpa UserData")
                    val v = text.trim().toLongOrNull()
                        ?: throw IllegalStateException("Nilai $key bukan angka: $text")
                    if (v < 0 || v > 0xFFFFFFFFL) {
                        throw IllegalStateException("Nilai $key di luar rentang u32: $text")
                    }
                    m.words[f.headerWord] = v
                }
                f.secIndex >= 0 -> {
                    val m = model
                        ?: throw IllegalStateException("Field $key tanpa UserData")
                    val fd = m.sections[f.secIndex].fields!![f.udIndex]
                    applyValue(fd, f.kind, text)
                }
                f.containerEntry >= 0 -> {
                    val e = doc.entries[f.containerEntry]
                    rawValues[f.containerEntry] = when (f.kind) {
                        Kind.FLOAT -> {
                            val v = text.trim().toFloatOrNull()
                                ?: throw IllegalStateException("Nilai $key bukan float: $text")
                            val out = ByteArray(4)
                            writeI32le(out, 0, v.toBits())
                            out
                        }
                        Kind.INT -> {
                            val v = text.trim().toIntOrNull()
                                ?: throw IllegalStateException("Nilai $key bukan angka: $text")
                            val out = ByteArray(4)
                            writeI32le(out, 0, v)
                            out
                        }
                        Kind.STRG -> {
                            if (text.indexOf('\u0000') >= 0) {
                                throw IllegalStateException("Nilai $key mengandung NUL")
                            }
                            text.toByteArray(Charsets.UTF_8) + byteArrayOf(0)
                        }
                        else -> throw IllegalStateException("Field $key tidak bisa diedit")
                    }
                    // BLOB UserData tidak pernah field wadah
                    // yang bisa diedit; entri lain tidak
                    // berubah ukuran selain STRG (ditangani
                    // serializer di bawah).
                    check(e.type == "FLOT" || e.type == "INTR" || e.type == "STRG")
                }
            }
        }
        if (model != null && doc.userDataIndex >= 0) {
            val blob = buildUserData(model)
            val out = ByteArray(4 + blob.size)
            writeU32le(out, 0, blob.size.toLong())
            System.arraycopy(blob, 0, out, 4, blob.size)
            rawValues[doc.userDataIndex] = out
        }
        // 3) Serialisasi wadah (identik pola penulis game).
        val body = ArrayList<ByteArray>()
        body.add(doc.magic.toByteArray(Charsets.US_ASCII))
        val counterBytes = ByteArray(4)
        writeU32le(counterBytes, 0, doc.counter)
        body.add(counterBytes)
        var bodySize = 8
        for ((i, e) in doc.entries.withIndex()) {
            val nameBytes = e.name.toByteArray(Charsets.UTF_8)
            val raw = rawValues[i]
            val total = 8 + nameBytes.size + 1 + raw.size
            val head = ByteArray(8 + nameBytes.size + 1)
            System.arraycopy(e.type.toByteArray(Charsets.US_ASCII), 0, head, 0, 4)
            writeU32le(head, 4, total.toLong())
            System.arraycopy(nameBytes, 0, head, 8, nameBytes.size)
            body.add(head)
            body.add(raw)
            bodySize += total
        }
        val bodyBytes = ByteArray(bodySize)
        var p = 0
        for (part in body) {
            System.arraycopy(part, 0, bodyBytes, p, part.size)
            p += part.size
        }
        val result = bodyBytes + sealHex(bodyBytes).toByteArray(Charsets.US_ASCII)
        // 4) Verifikasi: parse ulang wajib lolos
        // (termasuk segel MD5 yang baru).
        if (parse(result) == null) {
            throw IllegalStateException("OtrSave build gagal verifikasi parse ulang")
        }
        return result
    }

    /**
     * Terapkan teks editor ke satu field model,
     * divalidasi per jenis (rentang angka, hex genap,
     * panjang tetap untuk RAW). Melempar
     * IllegalStateException untuk nilai tidak sah.
     */
    private fun applyValue(fd: UdField, uiKind: Kind, text: String) {
        val t = text.trim()
        fun bad(what: String): Nothing =
            throw IllegalStateException("Nilai ${fd.name} $what: $text")
        when (fd.kind) {
            FKind.I32 -> fd.value = if (uiKind == Kind.UINT) {
                // Field i32 yang tampil sebagai u32 (warisan
                // PLAY word_0): terima 0..2^32-1, simpan bitnya.
                val v = t.toLongOrNull() ?: bad("bukan angka")
                if (v < 0 || v > 0xFFFFFFFFL) bad("di luar rentang u32")
                v.toInt()
            } else {
                t.toIntOrNull() ?: bad("bukan angka")
            }
            FKind.U32 -> fd.value = if (uiKind == Kind.INT) {
                (t.toIntOrNull() ?: bad("bukan angka")).toLong() and 0xFFFFFFFFL
            } else {
                val v = t.toLongOrNull() ?: bad("bukan angka")
                if (v < 0 || v > 0xFFFFFFFFL) bad("di luar rentang u32")
                v
            }
            FKind.I64 -> fd.value = t.toLongOrNull() ?: bad("bukan angka")
            FKind.U64 -> fd.value =
                t.toULongOrNull()?.toLong() ?: bad("bukan angka u64")
            FKind.F32 -> fd.value = t.toFloatOrNull() ?: bad("bukan float")
            FKind.F64 -> fd.value = t.toDoubleOrNull() ?: bad("bukan float")
            FKind.BLOB -> fd.value = hexToBytes(fd, t)
            FKind.RAW -> {
                val b = hexToBytes(fd, t)
                if (b.size != (fd.value as ByteArray).size) {
                    bad("panjang byte berubah (wajib tetap ${(fd.value as ByteArray).size})")
                }
                fd.value = b
            }
            FKind.STR -> {
                if (t.indexOf('\u0000') >= 0) bad("mengandung NUL")
                fd.value = t
            }
        }
    }

    /** Parse hex (huruf kecil/besar) menjadi byte; genap + charset wajib. */
    private fun hexToBytes(fd: UdField, t: String): ByteArray {
        if (t.length % 2 != 0) {
            throw IllegalStateException("Nilai ${fd.name} hex ganjil: $t")
        }
        val out = ByteArray(t.length / 2)
        for (i in out.indices) {
            val hi = Character.digit(t[i * 2], 16)
            val lo = Character.digit(t[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) {
                throw IllegalStateException("Nilai ${fd.name} bukan hex: $t")
            }
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    /** Baca i32 little-endian (bertanda). */
    private fun i32le(bytes: ByteArray, off: Int): Int =
        (bytes[off].toInt() and 0xFF) or
            ((bytes[off + 1].toInt() and 0xFF) shl 8) or
            ((bytes[off + 2].toInt() and 0xFF) shl 16) or
            ((bytes[off + 3].toInt() and 0xFF) shl 24)

    /** Baca u32 little-endian sebagai Long tak bertanda. */
    private fun u32le(bytes: ByteArray, off: Int): Long = i32le(bytes, off).toLong() and 0xFFFFFFFFL

    /** Tulis i32 little-endian. */
    private fun writeI32le(out: ByteArray, off: Int, value: Int) {
        out[off] = (value and 0xFF).toByte()
        out[off + 1] = ((value shr 8) and 0xFF).toByte()
        out[off + 2] = ((value shr 16) and 0xFF).toByte()
        out[off + 3] = ((value shr 24) and 0xFF).toByte()
    }

    /** Tulis u32 little-endian dari Long tak bertanda. */
    private fun writeU32le(out: ByteArray, off: Int, value: Long) {
        writeI32le(out, off, value.toInt())
    }

    /** Tulis i32 little-endian ke stream. */
    private fun writeI32leTo(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
        out.write((value shr 16) and 0xFF)
        out.write((value shr 24) and 0xFF)
    }

    /** Tulis i64 little-endian ke stream. */
    private fun writeI64leTo(out: ByteArrayOutputStream, value: Long) {
        for (i in 0..7) {
            out.write(((value shr (8 * i)) and 0xFF).toInt())
        }
    }

    /** Hex huruf kecil tanpa pemisah (gaya entri hex lain). */
    fun bytesToHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(HEX_DIGITS[v shr 4])
            sb.append(HEX_DIGITS[v and 0xF])
        }
        return sb.toString()
    }

    private const val HEX_DIGITS = "0123456789abcdef"
}
