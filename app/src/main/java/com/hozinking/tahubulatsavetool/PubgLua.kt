package com.hozinking.tahubulatsavetool

/**
 * Pembaca bytecode Lua PUBG Mobile (push106, Feature B) —
 * logika murni (kotlin-stdlib saja) supaya bisa diuji JVM
 * tanpa Android, pola yang sama dengan [PubgPak].
 *
 * Formatnya SUDAH TERBUKTI dari bedah berkas (lihat
 * LUA_LIB_CHECK.md; gerbang push106 menyapu 120 sampel:
 * 114/116 bytecode terurai byte-exact, 2 sisanya salinan
 * CharacterBase yang info debug-nya memang sudah
 * dilucuti perkakas komunitas — terurai 99,7%):
 * - Kepala chunk = Lua 5.3 stok (signature \x1bLua,
 *  versi 0x53, ukuran int/size_t/instruksi 4, Integer
 *  dan Number 8, LUAC_INT 0x5678, LUAC_NUM 370.5).
 * - Panjang string gaya 5.4: 1 byte; 0xFF berarti
 *  panjang u32 menyusul; nilai panjang = panjang isi
 *  + 1; isi TIDAK termasuk NUL penutup.
 * - SEMUA isi string (nama sumber, konstanta string,
 *  nama variabel) ter-XOR dengan keystream tetap
 *  32 byte, diindeks dari awal SETIAP string. Byte
 *  keystream TIDAK hidup di sini: ia data game yang
 *  tertanam di vault Rust (rust/data/pubg_lua_data.bin)
 *  dan hanya diterima pemanggil lewat
 *  VaultNative.pubgLuaKeystream.
 * - Tata letak fungsi stok 5.3 (kode, konstanta,
 *  upvalue, proto bersarang), kecuali seksi debug
 *  bergaya 5.4: lineinfo 1 byte per instruksi, lalu
 *  abslineinfo (pasangan int pc/baris), variabel
 *  lokal, nama upvalue.
 * - Nomor opcode memang diremap toolchain game, jadi
 *  modul ini TIDAK menafsirkan instruksi sama sekali:
 *  yang ditampilkan hanya yang terbukti bisa dibaca —
 *  nama sumber, rentang baris fungsi, dan konstanta
 *  (string terdekripsi + angka). Tidak ada karangan:
 *  uraian yang gagal di tengah jalan mengembalikan
 *  hasil sebagian + catatan jujur, tidak pernah crash.
 */
object PubgLua {

    /** Kepala bytecode: \x1b 'L' 'u' 'a' + versi 0x53. */
    private val MAGIC = byteArrayOf(0x1B, 0x4C, 0x75, 0x61, 0x53)

    /** Batas waras supaya berkas rusak tidak membuat
     *  parser mengalokasi / berputar tanpa ujung. */
    private const val MAKS_KEDALAMAN = 100
    private const val MAKS_KODE = 20_000_000
    private const val MAKS_KONSTANTA = 2_000_000
    private const val MAKS_PROTO = 100_000
    private const val MAKS_UPVALUE = 100_000
    private const val MAKS_LINEINFO = 20_000_000
    private const val MAKS_ABSLINE = 1_000_000
    private const val MAKS_LOCVAR = 100_000

    /** Batas tampilan: jumlah baris konstanta string
     *  yang dirinci di tampilan terbaca (sisanya disebut
     *  sebagai hitungan jujur, bukan dibuang diam-diam). */
    private const val MAKS_STRING_TAMPIL = 300

    /** Apakah [data] berkepala bytecode Lua varian ini. */
    fun adalahBytecode(data: ByteArray?): Boolean =
        data != null && data.size >= MAGIC.size &&
            MAGIC.indices.all { data[it] == MAGIC[it] }

    /** Satu fungsi (proto) hasil uraian. */
    class Fungsi(
        val sumber: String?,
        val barisAwal: Int,
        val barisAkhir: Int,
        val stringKonstanta: List<String>,
        val angkaKonstanta: List<String>,
    )

    /** Hasil uraian satu chunk. */
    class Hasil(
        /** Nama sumber chunk utama (terdekripsi), bila ada. */
        val sumberUtama: String?,
        /** Semua fungsi yang berhasil diurai, urutan berkas (utama dulu). */
        val fungsi: List<Fungsi>,
        /** True bila uraian menelan berkas persis sampai byte terakhir. */
        val lengkap: Boolean,
        /** Byte yang berhasil ditelan parser. */
        val terpakai: Int,
        /** Ukuran berkas sebenarnya. */
        val total: Int,
        /** Catatan kegagalan jujur; null bila [lengkap]. */
        val pesan: String?,
    )

    private class GagalParse(val pesan: String) : Exception(pesan)

    /** Pembaca kursor terikat-batas atas [data]. */
    private class Pembaca(val data: ByteArray) {
        var pos = 0
            private set

        fun sisa(): Int = data.size - pos

        fun u8(): Int {
            if (pos >= data.size) throw GagalParse("berkas habis di byte $pos")
            return data[pos++].toInt() and 0xFF
        }

        fun lewati(n: Int) {
            if (n < 0 || n > sisa()) {
                throw GagalParse("berkas habis di byte $pos (lewati $n)")
            }
            pos += n
        }

        fun ambil(n: Int): ByteArray {
            if (n < 0 || n > sisa()) {
                throw GagalParse("berkas habis di byte $pos (ambil $n)")
            }
            val out = data.copyOfRange(pos, pos + n)
            pos += n
            return out
        }

        fun i32(): Int {
            val b = ambil(4)
            return (b[0].toInt() and 0xFF) or
                ((b[1].toInt() and 0xFF) shl 8) or
                ((b[2].toInt() and 0xFF) shl 16) or
                ((b[3].toInt() and 0xFF) shl 24)
        }

        fun u32(): Long = i32().toLong() and 0xFFFFFFFFL

        fun i64(): Long {
            val b = ambil(8)
            var v = 0L
            for (i in 7 downTo 0) {
                v = (v shl 8) or (b[i].toLong() and 0xFF)
            }
            return v
        }

        fun f64(): Double = Double.fromBits(i64())

        /**
         * Baca satu string ter-XOR: panjang 1 byte (0xFF
         * = panjang u32 menyusul), nilai = isi + 1, isi
         * di-XOR keystream dari posisi 0 string ini.
         * Null bila panjang 0 (string absen ala Lua).
         */
        fun string(keystream: ByteArray): String? {
            var ukuran = u8().toLong()
            if (ukuran == 0xFFL) ukuran = u32()
            if (ukuran == 0L) return null
            val n = ukuran - 1
            if (n < 0 || n > sisa()) {
                throw GagalParse("panjang string tidak waras di byte $pos")
            }
            val mentah = ambil(n.toInt())
            val bersih = ByteArray(mentah.size) { i ->
                (mentah[i].toInt() xor
                    keystream[i % keystream.size].toInt()).toByte()
            }
            return String(bersih, Charsets.UTF_8)
        }
    }

    /**
     * Urai chunk [data] dengan [keystream] 32 byte dari
     * vault. Tidak pernah melempar: kegagalan apa pun
     * menjadi [Hasil] sebagian dengan pesan jujur.
     */
    fun parse(data: ByteArray, keystream: ByteArray): Hasil {
        if (keystream.size != 32) {
            return Hasil(
                null, emptyList(), false, 0, data.size,
                "Keystream dari vault tidak tersedia / tidak sah " +
                    "(${keystream.size} byte) — tampilan terbaca tidak bisa dibuat.",
            )
        }
        val r = Pembaca(data)
        val fungsi = ArrayList<Fungsi>()
        var pesan: String? = null
        try {
            // Kepala chunk stok 5.3.
            val sig = r.ambil(4)
            if (!sig.contentEquals(byteArrayOf(0x1B, 0x4C, 0x75, 0x61))) {
                throw GagalParse("signature bukan chunk Lua")
            }
            if (r.u8() != 0x53) throw GagalParse("versi chunk bukan 0x53")
            if (r.u8() != 0) throw GagalParse("format chunk bukan 0")
            val luacData = r.ambil(6)
            if (!luacData.contentEquals(
                    byteArrayOf(0x19, 0x93.toByte(), 0x0D, 0x0A, 0x1A, 0x0A),
                )
            ) {
                throw GagalParse("penanda LUAC_DATA tidak cocok")
            }
            val ukuran = IntArray(5) { r.u8() }
            if (!ukuran.contentEquals(intArrayOf(4, 4, 4, 8, 8))) {
                throw GagalParse(
                    "ukuran tipe chunk di luar yang terbukti: " +
                        ukuran.joinToString("/"),
                )
            }
            if (r.i64() != 0x5678L) throw GagalParse("LUAC_INT tidak cocok")
            if (r.f64() != 370.5) throw GagalParse("LUAC_NUM tidak cocok")
            r.u8() // jumlah upvalue fungsi utama (byte stok sesudah kepala)
            parseFungsi(r, keystream, 0, fungsi)
        } catch (e: GagalParse) {
            pesan = e.pesan
        } catch (e: Exception) {
            pesan = "uraian berhenti: ${e.message}"
        }
        val lengkap = pesan == null && r.pos == data.size
        if (pesan == null && r.pos != data.size) {
            pesan = "uraian berhenti di byte ${r.pos} dari ${data.size}"
        }
        return Hasil(
            sumberUtama = fungsi.firstOrNull()?.sumber,
            fungsi = fungsi,
            lengkap = lengkap,
            terpakai = r.pos,
            total = data.size,
            pesan = if (lengkap) null else pesan,
        )
    }

    private fun parseFungsi(
        r: Pembaca,
        keystream: ByteArray,
        kedalaman: Int,
        out: MutableList<Fungsi>,
    ) {
        if (kedalaman > MAKS_KEDALAMAN) {
            throw GagalParse("proto bersarang terlalu dalam")
        }
        val sumber = r.string(keystream)
        val barisAwal = r.i32()
        val barisAkhir = r.i32()
        r.lewati(3) // numparams, is_vararg, maxstacksize
        val jumlahKode = r.i32()
        if (jumlahKode < 0 || jumlahKode > MAKS_KODE) {
            throw GagalParse("jumlah instruksi tidak waras: $jumlahKode")
        }
        r.lewati(jumlahKode * 4)
        val jumlahK = r.i32()
        if (jumlahK < 0 || jumlahK > MAKS_KONSTANTA) {
            throw GagalParse("jumlah konstanta tidak waras: $jumlahK")
        }
        val strings = ArrayList<String>()
        val angka = ArrayList<String>()
        for (i in 0 until jumlahK) {
            when (val tag = r.u8()) {
                0 -> Unit // nil
                1 -> r.u8() // boolean (tidak dirinci)
                3 -> angka.add(formatAngka(r.f64()))
                19 -> angka.add(r.i64().toString())
                4, 20 -> {
                    val s = r.string(keystream)
                    if (s != null) strings.add(s)
                }
                else -> throw GagalParse("label konstanta tidak dikenal: $tag")
            }
        }
        val jumlahUp = r.i32()
        if (jumlahUp < 0 || jumlahUp > MAKS_UPVALUE) {
            throw GagalParse("jumlah upvalue tidak waras: $jumlahUp")
        }
        r.lewati(jumlahUp * 2)
        val jumlahProto = r.i32()
        if (jumlahProto < 0 || jumlahProto > MAKS_PROTO) {
            throw GagalParse("jumlah proto tidak waras: $jumlahProto")
        }
        // Catatan fungsi ini DITAMBAHKAN sebelum proto
        // anak diurai: konstanta yang sudah terbaca tidak
        // ikut hilang bila uraian anak / debug gagal.
        out.add(Fungsi(sumber, barisAwal, barisAkhir, strings, angka))
        for (i in 0 until jumlahProto) {
            parseFungsi(r, keystream, kedalaman + 1, out)
        }
        // Seksi debug (gaya 5.4). Kegagalan di sini TIDAK
        // membuang konstanta yang sudah terkumpul — ia
        // hanya mengakhiri uraian (berkas semacam
        // CharacterBase memang debug-nya sudah dilucuti).
        try {
            val jumlahBaris = r.i32()
            if (jumlahBaris < 0 || jumlahBaris > MAKS_LINEINFO) {
                throw GagalParse("jumlah lineinfo tidak waras: $jumlahBaris")
            }
            r.lewati(jumlahBaris)
            val jumlahAbs = r.i32()
            if (jumlahAbs < 0 || jumlahAbs > MAKS_ABSLINE) {
                throw GagalParse("jumlah abslineinfo tidak waras: $jumlahAbs")
            }
            r.lewati(jumlahAbs * 8)
            val jumlahLoc = r.i32()
            if (jumlahLoc < 0 || jumlahLoc > MAKS_LOCVAR) {
                throw GagalParse("jumlah variabel lokal tidak waras: $jumlahLoc")
            }
            for (i in 0 until jumlahLoc) {
                r.string(keystream)
                r.lewati(8) // startpc + endpc
            }
            val jumlahNamaUp = r.i32()
            if (jumlahNamaUp < 0 || jumlahNamaUp > MAKS_UPVALUE) {
                throw GagalParse("jumlah nama upvalue tidak waras: $jumlahNamaUp")
            }
            for (i in 0 until jumlahNamaUp) {
                r.string(keystream)
            }
        } catch (e: GagalParse) {
            throw GagalParse("seksi debug: ${e.pesan}")
        }
    }

    /** Format angka konstanta: bilangan bulat tanpa
     *  desimal palsu, pecahan apa adanya. */
    private fun formatAngka(v: Double): String {
        if (v.isFinite() && v == Math.floor(v) &&
            Math.abs(v) < 9.0e15
        ) {
            return v.toLong().toString()
        }
        return v.toString()
    }

    /**
     * Bangun teks tampilan terbaca dari [hasil]: nama
     * sumber, jumlah fungsi, lalu rincian konstanta per
     * fungsi. Fungsi tanpa konstanta string/angka tidak
     * dirinci (disebut hitungannya saja) dan rincian
     * string dibatasi [MAKS_STRING_TAMPIL] baris dengan
     * catatan jujur bila terpotong.
     */
    fun bangunTampilan(hasil: Hasil): String {
        val sb = StringBuilder()
        if (hasil.sumberUtama != null) {
            sb.append("Sumber: ").append(hasil.sumberUtama).append("\n")
        }
        sb.append("Fungsi: ").append(hasil.fungsi.size)
            .append(" (1 utama + ")
            .append(maxOf(0, hasil.fungsi.size - 1))
            .append(" bersarang)\n")
        var tampil = 0
        var totalString = 0
        var terpotong = false
        var tanpaRincian = 0
        hasil.fungsi.forEachIndexed { idx, f ->
            totalString += f.stringKonstanta.size
            if (f.stringKonstanta.isEmpty() && f.angkaKonstanta.isEmpty()) {
                tanpaRincian++
                return@forEachIndexed
            }
            if (terpotong) return@forEachIndexed
            sb.append("\n— Fungsi ").append(idx + 1)
            if (idx == 0) sb.append(" (utama)")
            sb.append(" • baris ")
                .append(f.barisAwal).append("–").append(f.barisAkhir)
                .append(" —\n")
            for (s in f.stringKonstanta) {
                if (tampil >= MAKS_STRING_TAMPIL) {
                    terpotong = true
                    break
                }
                sb.append("  \"").append(s.replace("\n", "\\n"))
                    .append("\"\n")
                tampil++
            }
            if (f.angkaKonstanta.isNotEmpty()) {
                sb.append("  angka: ")
                    .append(f.angkaKonstanta.joinToString(", "))
                    .append("\n")
            }
        }
        if (tanpaRincian > 0) {
            sb.append("\n(").append(tanpaRincian)
                .append(" fungsi tanpa konstanta string/angka tidak dirinci.)\n")
        }
        if (terpotong) {
            sb.append("…dan ").append(totalString - tampil)
                .append(" konstanta string lainnya tidak dirinci di sini ")
                .append("(batas tampilan ").append(MAKS_STRING_TAMPIL)
                .append(") — ekstrak berkasnya untuk daftar lengkap di PC.\n")
        }
        if (!hasil.lengkap) {
            sb.append("\nCatatan: uraian berkas ini tidak tuntas (")
                .append(hasil.pesan ?: "penyebab tidak diketahui")
                .append("; terhenti di byte ").append(hasil.terpakai)
                .append(" dari ").append(hasil.total)
                .append("). Yang tampil di atas hanya yang berhasil ")
                .append("dipulihkan — bukan daftar lengkap berkas ini.\n")
        }
        return sb.toString().trimEnd()
    }
}
