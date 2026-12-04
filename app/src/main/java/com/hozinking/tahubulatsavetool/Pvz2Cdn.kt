package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream

/**
 * Codec RTON dialek CDN Plants vs. Zombies 2 untuk berkas data game di folder
 * CDN.<versi> dalam No_Backup: PlantLevels.rton,
 * PlantMastery.rton, PlantProperties.rton.
 *
 * Dialek ini BERBEDA dari dialek save pp.dat
 * ([Pvz2Save]) pada titik-titik yang terbukti dari
 * berkas asli Kas (round-trip byte-identik pada
 * PlantLevels/PlantMastery/PlantProperties + egypt1
 * dan 93/94 sampel berkas CDN acak):
 *  - akar = badan objek TANPA token 0x85; objek
 *  diakhiri 0xFF (atau 0x84 0x00 — bentuk tiap objek
 *  dipertahankan apa adanya);
 *  - larik = 0x86 0xFD <varint jumlah> <isi> 0xFE;
 *  - string TIDAK dikanonikkan: simpul yang semula
 *  literal 0x90 tetap literal, yang semula referensi
 *  0x91 tetap referensi (indeks dipertahankan);
 *  - token 0x83 RTID (varint subtipe + dua string
 *  berformat <len,len,bytes>), 0x08 int8 bertanda,
 *  0x10 int16 bertanda, 0x40 int64, 0x23 float32-nol
 *  satu byte, 0x01 token nilai mandiri, 0x84 = bool
 *  bila byte berikut 0/1, selain itu token mandiri.
 *  - angka mempertahankan token aslinya; nilai edit
 *  yang tak lagi muat naik tangga token yang dipakai
 *  game sendiri: 0x0A -> 0x12 -> 0x26.
 *
 * Push97 : codec ini kini mendukung
 * SELURUH tabel 40 token RTON, selaras [Pvz2Save]:
 *  - DIPERBAIKI: 0x28 uint32 varint (bukan 1 byte —
 *  bug laten §15.3a) dan 0x25 int32 varint POLOS
 *  (bukan int16 2 byte seperti entri lama yang
 *  salah; §15.3b/c). 0x20/0x26 dikembalikan ke
 *  bertanda/tak-bertanda sesuai tabel (int32/
 *  uint32); byte mentah nilai tidak berubah.
 *  - DIBUANG: token hantu 0x02/0x19/0x2A dari
 *  himpunan token-nol (tidak ada di tabel §15 —
 *  membacanya sebagai token sah bisa salah-parse
 *  berkas masa depan).
 *  - DITAMBAH: token-nol 0x09/0x0B/0x13/0x41/0x47,
 *  0x43 float64-nol, varint 0x44/0x45/0x48, uint64
 *  tetap 0x46, string 0x81 (tanpa tabel) dan 0x82
 *  (dua panjang), dan jaring pengaman RawNode
 *  §15.4 untuk token di luar tabel (payload
 *  verbatim; diterima hanya bila tepat satu lebar
 *  kandidat membuat sisa berkas ter-parse utuh).
 *
 * Tanpa edit, [build] mengembalikan byte asli persis.
 * Edit hanya mengganti simpul skalar yang jelas
 * teridentifikasi (lihat [SaveFile.parsePvz2Cdn]);
 * simpul lain dipertahankan bit demi bit. Hasil rakit
 * diverifikasi parse-ulang + baca-balik tiap nilai edit
 * di dalam [build] (fail-closed).
 */
object Pvz2Cdn {

    enum class Kind { PLANT_LEVELS, PLANT_MASTERY, PLANT_PROPERTIES, GENERIC }

    /** Jenis berkas CDN yang didukung editor, dari nama persisnya. */
    fun kindForName(fileName: String): Kind? = when (fileName) {
        "PlantLevels.rton" -> Kind.PLANT_LEVELS
        "PlantMastery.rton" -> Kind.PLANT_MASTERY
        "PlantProperties.rton" -> Kind.PLANT_PROPERTIES
        else -> null
    }

    /** Deteksi murah: nama dikenal + magic RTON + versi 1. */
    fun isCdnFile(fileName: String, bytes: ByteArray): Boolean {
        if (kindForName(fileName) == null) return false
        return hasCdnMagic(bytes)
    }

    /** Magic RTON + versi 1 + cukup panjang untuk trailer DONE. */
    fun hasCdnMagic(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        return bytes[0] == 'R'.code.toByte() && bytes[1] == 'T'.code.toByte() &&
            bytes[2] == 'O'.code.toByte() && bytes[3] == 'N'.code.toByte() &&
            bytes[4] == 1.toByte() && bytes[5] == 0.toByte() &&
            bytes[6] == 0.toByte() && bytes[7] == 0.toByte()
    }

    /**
     * Berkas.rton GENERIK (push96): nama.rton apa pun
     * selain tiga berkas panel khusus, magic cocok, dan
     * parse ketat berhasil (EOF persis + referensi
     * string sah). Syarat folder CDN.* dinilai
     * pemanggil (konteks jalur), bukan di sini.
     */
    fun isGenericCdnFile(fileName: String, bytes: ByteArray): Boolean {
        if (kindForName(fileName) != null) return false
        if (!fileName.lowercase().endsWith(".rton")) return false
        if (!hasCdnMagic(bytes)) return false
        return parse(fileName, bytes) != null
    }

    // ================= Model simpul =================

    sealed class N {
        /** Objek: pasangan (kunci, nilai) + bentuk terminator asli. */
        class Obj(val pairs: MutableList<Pair<N, N>>, val termFF: Boolean) : N()

        /** Larik: [markers] = memakai bingkai 0xFD...0xFE. */
        class Arr(val items: MutableList<N>, val markers: Boolean) : N()

        /** String literal 0x90 (terdaftar ke tabel string). */
        class StrLit(val value: String) : N()

        /** Referensi string 0x91 ke indeks tabel (var sejak push97: penyisipan tabel Paket Tempur menggeser indeks). */
        class StrRef(var index: Int) : N()

        /** Angka bulat dengan token aslinya. */
        class Num(val token: Int, val value: Long) : N()

        /** Token varian-nol (nilai 0, token dipertahankan). */
        class Zero(val token: Int) : N()

        class F32(val bits: Int) : N()

        /** Token 0x23: float32 0.0 satu byte. */
        object F32Zero : N()

        class F64(val bits: Long) : N()

        /** Token 0x43: float64 0.0 satu byte (push97, §15 — INDIKASI tangga). */
        object F64Zero : N()

        /** String 0x81: varint panjang + byte, TIDAK masuk tabel string (push97, §15). */
        class StrRaw(val value: String) : N()

        /** String 0x82: varint jumlah karakter + varint jumlah byte + byte (push97, §15). */
        class Str82(val charCount: Long, val value: String) : N()

        /**
         * Node mentah jaring pengaman (push97, §15.4):
         * token di luar tabel 40 token; token + payload
         * disimpan verbatim dan ditulis kembali
         * byte-identik. Buram: tidak bisa diedit.
         */
        class Raw(val token: Int, val payload: ByteArray) : N()

        class Bool(val value: Boolean) : N()

        /** Token 0x84 mandiri (bukan bool): dipertahankan apa adanya. */
        object Raw84 : N()

        /** Token 0x01 mandiri (semantik true): dipertahankan apa adanya. */
        object Raw01 : N()

        class Rtid(val subtype: Long, val s1: String, val s2: String) : N()

        class Bin(val bytes: ByteArray) : N()
    }

    class Doc internal constructor(
        val fileName: String,
        val kind: Kind,
        val root: N.Obj,
        // Tabel string berkas. Mutable sejak push97:
        // operasi Paket Tempur yang MENAMBAH pasangan
        // berkunci string baru (StartingSun di berkas
        // level yang belum punya field itu) menyisipkan
        // string ke tabel pada posisi encounter-nya dan
        // menggeser indeks StrRef sesudahnya — lihat
        // addIntPair.
        val table: MutableList<String>,
        val original: ByteArray,
    )

    // ================= Parser =================

    /**
     * Token integer lebar tetap: token -> (lebar byte,
     * bertanda). Sesuai tabel §15 push97: 0x20 int32
     * bertanda, 0x26 uint32 tak bertanda, 0x46 uint64
     * tetap ditambah. 0x25 dan 0x28 TIDAK lagi di sini
     * — keduanya varint (lihat [VARINT_TOKENS]).
     */
    private val INTW: Map<Int, Pair<Int, Boolean>> = mapOf(
        0x08 to (1 to true), 0x0A to (1 to false),
        0x10 to (2 to true), 0x12 to (2 to false),
        0x20 to (4 to true), 0x26 to (4 to false),
        0x40 to (8 to true), 0x46 to (8 to false),
    )

    /** Token varint polos (dialek berkas, §15.3b): int32 0x24/0x25, uint32 0x28, int64 0x44/0x45, uint64 0x48. */
    private val VARINT_TOKENS: Set<Int> = setOf(0x24, 0x25, 0x28, 0x44, 0x45, 0x48)

    /**
     * Token varian-nol tabel §15 (tanpa payload):
     * 0x00 bool false, 0x09 int8, 0x0B uint8, 0x11
     * int16, 0x13 uint16, 0x21 int32, 0x27 uint32,
     * 0x41 int64, 0x47 uint64. Token hantu 0x02/0x19/
     * 0x2A codec lama DIBUANG push97 (§15.3c); 0x43
     * kini simpul [N.F64Zero] tersendiri.
     */
    private val ZERO_TOKENS: Set<Int> =
        setOf(0x00, 0x09, 0x0B, 0x11, 0x13, 0x21, 0x27, 0x41, 0x47)

    /** Token asing untuk pencarian RawNode (§15.4); bukan kegagalan akhir. */
    private class UnknownTok(val offset: Int, val token: Int) :
        Exception("CDN RTON: token tak dikenal 0x${token.toString(16)} di 0x${offset.toString(16)}")

    private class Parser(
        val data: ByteArray,
        val rawDecisions: Map<Int, Int> = emptyMap(),
    ) {
        var pos = 0
        val table = ArrayList<String>()

        fun u8(): Int {
            if (pos >= data.size) throw IllegalStateException("CDN RTON: habis di 0x${pos.toString(16)}")
            return data[pos++].toInt() and 0xFF
        }

        fun take(n: Int): ByteArray {
            if (n < 0 || pos + n > data.size) throw IllegalStateException("CDN RTON: potongan liar")
            val out = data.copyOfRange(pos, pos + n)
            pos += n
            return out
        }

        fun varint(): Long {
            var r = 0L
            var s = 0
            while (true) {
                val b = u8()
                r = r or ((b and 0x7F).toLong() shl s)
                if (b and 0x80 == 0) return r
                s += 7
                if (s > 63) throw IllegalStateException("CDN RTON: varint kepanjangan")
            }
        }

        fun rtidString(): String {
            val n1 = varint()
            val n2 = varint()
            if (n1 != n2 || n1 > 1_000_000) throw IllegalStateException("CDN RTON: panjang RTID tak cocok")
            return String(take(n1.toInt()), Charsets.UTF_8)
        }

        /**
         * Konsumsi payload token asing menurut kandidat
         * lebar [cand] (§15.4): 0/1/2/3/4 = tetap
         * 0/1/2/4/8 byte, 5 = varint, 6 = bentuk string
         * (varint panjang + byte). Byte payload persis.
         */
        private fun rawPayload(cand: Int): ByteArray {
            val start = pos
            when (cand) {
                0 -> Unit
                1 -> take(1)
                2 -> take(2)
                3 -> take(4)
                4 -> take(8)
                5 -> varint()
                6 -> {
                    val n = varint()
                    if (n > 10_000_000) throw IllegalStateException("CDN RTON: string RawNode liar")
                    take(n.toInt())
                }
                else -> throw IllegalStateException("CDN RTON: kandidat RawNode tidak sah")
            }
            return data.copyOfRange(start, pos)
        }

        fun value(): N {
            val tOffset = pos
            val t = u8()
            return when {
                t == 0x85 -> objBody()
                t == 0x86 -> {
                    if (pos < data.size && data[pos] == 0xFD.toByte()) {
                        pos++
                        val n = varint()
                        if (n > 1_000_000) throw IllegalStateException("CDN RTON: larik liar")
                        val items = ArrayList<N>()
                        repeat(n.toInt()) { items.add(value()) }
                        if (u8() != 0xFE) throw IllegalStateException("CDN RTON: larik tanpa 0xFE")
                        N.Arr(items, true)
                    } else {
                        val n = varint()
                        if (n > 1_000_000) throw IllegalStateException("CDN RTON: larik liar")
                        val items = ArrayList<N>()
                        repeat(n.toInt()) { items.add(value()) }
                        N.Arr(items, false)
                    }
                }
                t == 0x90 -> {
                    val n = varint()
                    if (n > 10_000_000) throw IllegalStateException("CDN RTON: string liar")
                    val s = String(take(n.toInt()), Charsets.UTF_8)
                    table.add(s)
                    N.StrLit(s)
                }
                t == 0x91 -> N.StrRef(varint().toInt())
                t == 0x81 -> {
                    val n = varint()
                    if (n > 10_000_000) throw IllegalStateException("CDN RTON: string liar")
                    N.StrRaw(String(take(n.toInt()), Charsets.UTF_8))
                }
                t == 0x82 -> {
                    val chars = varint()
                    val n = varint()
                    if (n > 10_000_000) throw IllegalStateException("CDN RTON: string liar")
                    N.Str82(chars, String(take(n.toInt()), Charsets.UTF_8))
                }
                t == 0x01 -> N.Raw01
                t == 0x84 -> {
                    val nb = if (pos < data.size) data[pos].toInt() and 0xFF else -1
                    if (nb == 0 || nb == 1) {
                        pos++
                        N.Bool(nb != 0)
                    } else {
                        N.Raw84
                    }
                }
                t == 0x83 -> {
                    val sub = varint()
                    val s1 = rtidString()
                    val s2 = rtidString()
                    N.Rtid(sub, s1, s2)
                }
                t == 0x87 -> {
                    val n = varint()
                    if (n > 10_000_000) throw IllegalStateException("CDN RTON: blob liar")
                    N.Bin(take(n.toInt()))
                }
                t == 0x23 -> N.F32Zero
                t == 0x43 -> N.F64Zero
                t == 0x22 -> N.F32(
                    ByteBufferLE.leInt(take(4))
                )
                t == 0x42 -> N.F64(ByteBufferLE.leLong(take(8)))
                t in ZERO_TOKENS && t !in INTW.keys -> N.Zero(t)
                t in VARINT_TOKENS -> N.Num(t, varint())
                INTW.containsKey(t) -> {
                    val (w, signed) = INTW.getValue(t)
                    val b = take(w)
                    var v = 0L
                    for (i in w - 1 downTo 0) v = (v shl 8) or (b[i].toInt() and 0xFF).toLong()
                    if (signed && w < 8 && (v and (1L shl (8 * w - 1))) != 0L) {
                        v -= (1L shl (8 * w))
                    }
                    if (signed && w == 8 && v < 0) {
                        // sudah bertanda dari pergeseran 64-bit
                    }
                    N.Num(t, v)
                }
                else -> {
                    // Jaring pengaman RawNode (§15.4):
                    // lebar payload diputuskan pencarian
                    // di parse; tanpa keputusan, lempar
                    // UnknownTok supaya dicoba kandidat.
                    val cand = rawDecisions[tOffset]
                        ?: throw UnknownTok(tOffset, t)
                    N.Raw(t, rawPayload(cand))
                }
            }
        }

        fun objBody(): N.Obj {
            val pairs = ArrayList<Pair<N, N>>()
            while (true) {
                if (pos >= data.size) throw IllegalStateException("CDN RTON: objek tak berujung")
                val t = data[pos].toInt() and 0xFF
                if (t == 0xFF) {
                    pos++
                    return N.Obj(pairs, true)
                }
                if (t == 0x84 && pos + 1 < data.size && data[pos + 1] == 0.toByte()) {
                    pos += 2
                    return N.Obj(pairs, false)
                }
                val k = value()
                // push96 (sensus folder CDN Kas: 70 berkas
                // level joust/rift/dark/quest memakai
                // simpul RTID sebagai KUNCI objek — sah
                // secara struktur; penulis menulis kunci
                // RTID kembali apa adanya (writeNode),
                // jadi diterima di sini. Kunci tetap wajib
                // string atau RTID, bukan simpul lain.
                // push97: string 0x81 (StrRaw) juga sah
                // sebagai kunci (teksnya terurai strOf),
                // dan kunci RawNode diterima apa adanya
                // (§15.4 butir 3: kunci buram, nilainya
                // tetap terurai normal).
                if (k !is N.StrLit && k !is N.StrRef && k !is N.Rtid &&
                    k !is N.StrRaw && k !is N.Raw
                ) {
                    throw IllegalStateException("CDN RTON: kunci objek bukan string/RTID")
                }
                val v = value()
                pairs.add(k to v)
            }
        }
    }

    /** Pembacaan little-endian kecil (tanpa java.nio di jalur uji JVM murni). */
    private object ByteBufferLE {
        fun leInt(b: ByteArray): Int {
            var v = 0
            for (i in 3 downTo 0) v = (v shl 8) or (b[i].toInt() and 0xFF)
            return v
        }

        fun leLong(b: ByteArray): Long {
            var v = 0L
            for (i in 7 downTo 0) v = (v shl 8) or (b[i].toInt() and 0xFF).toLong()
            return v
        }
    }

    /**
     * Parse ketat berkas CDN; null bila nama/magic/
     * versi/struktur tak cocok.
     *
     * Jaring pengaman RawNode (push97, §15.4): token di
     * luar tabel 40 token memicu pencarian lebar
     * payload kandidat per offset (0/1/2/4/8 byte,
     * varint, bentuk string); pencarian berjalan
     * menaik menurut jumlah simpul mentah dan diterima
     * hanya bila TEPAT SATU rangkaian keputusan pada
     * jumlah minimum membuat seluruh berkas ter-parse
     * EOF-persis sampai DONE dengan semua referensi
     * string di dalam tabel. Nol atau ambigu -> null
     * (fail-closed seperti sebelumnya).
     */
    fun parse(fileName: String, bytes: ByteArray): Doc? {
        for (maxRaw in 0..8) {
            var solutions = 0
            var found: Doc? = null
            var foundBytes: ByteArray? = null
            var attempts = 0
            fun attempt(decisions: Map<Int, Int>): Boolean {
                if (attempts > 400) return true
                attempts++
                val doc = try {
                    parseAttempt(fileName, bytes, decisions)
                } catch (e: UnknownTok) {
                    if (decisions.size >= maxRaw) return false
                    for (cand in 0..6) {
                        if (attempt(decisions + (e.offset to cand))) return true
                    }
                    return false
                }
                if (doc != null) {
                    // Solusi dihitung dari HASIL serialisasi,
                    // bukan label kandidat: lebar-tetap 2 dan
                    // varint atas payload yang sama adalah
                    // satu solusi, bukan ambiguitas.
                    val ser = serialize(doc)
                    if (found == null) {
                        found = doc
                        foundBytes = ser
                        solutions = 1
                    } else if (!ser.contentEquals(foundBytes!!)) {
                        solutions = 2
                        return true
                    }
                }
                return false
            }
            attempt(emptyMap())
            if (solutions == 1) return found
            if (solutions >= 2) return null
        }
        return null
    }

    /** Satu percobaan parse dengan keputusan RawNode tetap; [UnknownTok] diteruskan. */
    private fun parseAttempt(
        fileName: String,
        bytes: ByteArray,
        rawDecisions: Map<Int, Int>,
    ): Doc? {
        val kind = kindForName(fileName) ?: run {
            // push96: berkas.rton generik (folder CDN) —
            // gerbang codec sama persis, hanya panelnya
            // pohon generik.
            if (!fileName.lowercase().endsWith(".rton")) return null
            if (!hasCdnMagic(bytes)) return null
            Kind.GENERIC
        }
        if (kind != Kind.GENERIC && !isCdnFile(fileName, bytes)) return null
        if (kind == Kind.GENERIC && !hasCdnMagic(bytes)) return null
        return try {
            val p = Parser(bytes, rawDecisions)
            p.pos = 8
            val root = p.objBody()
            if (p.pos + 4 != bytes.size) return null
            if (String(bytes, p.pos, 4, Charsets.US_ASCII) != "DONE") return null
            // Referensi string wajib di dalam tabel.
            if (!checkRefs(root, p.table.size)) return null
            Doc(fileName, kind, root, p.table, bytes)
        } catch (e: UnknownTok) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun checkRefs(n: N, tableSize: Int): Boolean = when (n) {
        is N.StrRef -> n.index in 0 until tableSize
        is N.Obj -> n.pairs.all { (k, v) -> checkRefs(k, tableSize) && checkRefs(v, tableSize) }
        is N.Arr -> n.items.all { checkRefs(it, tableSize) }
        else -> true
    }

    // ================= Penulis =================

    private fun encVarint(out: ByteArrayOutputStream, v: Long) {
        var x = v
        while (true) {
            val b = (x and 0x7F).toInt()
            x = x ushr 7
            if (x != 0L) {
                out.write(b or 0x80)
            } else {
                out.write(b)
                return
            }
        }
    }

    private fun numFits(token: Int, v: Long): Boolean {
        if (token in VARINT_TOKENS) return v >= 0
        val (w, signed) = INTW[token] ?: return false
        return if (signed) {
            val min = -(1L shl (8 * w - 1))
            val max = (1L shl (8 * w - 1)) - 1
            v in min..max
        } else {
            v >= 0 && (w == 8 || v < (1L shl (8 * w)))
        }
    }

    private fun encNum(out: ByteArrayOutputStream, node: N.Num) {
        var token = node.token
        val v = node.value
        if (!numFits(token, v)) {
            token = when {
                v in 0..0xFF -> 0x0A
                v in 0..0xFFFF -> 0x12
                v in -(1L shl 31)..((1L shl 31) - 1) -> 0x26
                else -> 0x24
            }
        }
        out.write(token)
        if (token in VARINT_TOKENS) {
            encVarint(out, v)
            return
        }
        val (w, _) = INTW.getValue(token)
        for (i in 0 until w) out.write(((v shr (8 * i)) and 0xFF).toInt())
    }

    private fun writeNode(out: ByteArrayOutputStream, n: N) {
        when (n) {
            is N.Obj -> {
                out.write(0x85)
                writeBody(out, n)
            }
            is N.Arr -> {
                out.write(0x86)
                if (n.markers) {
                    out.write(0xFD)
                    encVarint(out, n.items.size.toLong())
                    for (it in n.items) writeNode(out, it)
                    out.write(0xFE)
                } else {
                    encVarint(out, n.items.size.toLong())
                    for (it in n.items) writeNode(out, it)
                }
            }
            is N.StrLit -> {
                val b = n.value.toByteArray(Charsets.UTF_8)
                out.write(0x90)
                encVarint(out, b.size.toLong())
                out.write(b)
            }
            is N.StrRef -> {
                out.write(0x91)
                encVarint(out, n.index.toLong())
            }
            is N.StrRaw -> {
                val b = n.value.toByteArray(Charsets.UTF_8)
                out.write(0x81)
                encVarint(out, b.size.toLong())
                out.write(b)
            }
            is N.Str82 -> {
                val b = n.value.toByteArray(Charsets.UTF_8)
                out.write(0x82)
                encVarint(out, n.charCount)
                encVarint(out, b.size.toLong())
                out.write(b)
            }
            is N.Raw -> {
                out.write(n.token)
                out.write(n.payload)
            }
            is N.Bool -> out.write(if (n.value) byteArrayOf(0x84.toByte(), 1) else byteArrayOf(0x84.toByte(), 0))
            N.Raw84 -> out.write(0x84)
            N.Raw01 -> out.write(0x01)
            is N.Rtid -> {
                out.write(0x83)
                encVarint(out, n.subtype)
                for (s in listOf(n.s1, n.s2)) {
                    val b = s.toByteArray(Charsets.UTF_8)
                    encVarint(out, b.size.toLong())
                    encVarint(out, b.size.toLong())
                    out.write(b)
                }
            }
            is N.Bin -> {
                out.write(0x87)
                encVarint(out, n.bytes.size.toLong())
                out.write(n.bytes)
            }
            N.F32Zero -> out.write(0x23)
            is N.F32 -> {
                out.write(0x22)
                for (i in 0 until 4) out.write((n.bits shr (8 * i)) and 0xFF)
            }
            N.F64Zero -> out.write(0x43)
            is N.F64 -> {
                out.write(0x42)
                for (i in 0 until 8) out.write(((n.bits shr (8 * i)) and 0xFF).toInt())
            }
            is N.Zero -> out.write(n.token)
            is N.Num -> encNum(out, n)
        }
    }

    private fun writeBody(out: ByteArrayOutputStream, obj: N.Obj) {
        for ((k, v) in obj.pairs) {
            writeNode(out, k)
            writeNode(out, v)
        }
        if (obj.termFF) out.write(0xFF) else out.write(byteArrayOf(0x84.toByte(), 0))
    }

    /** Rakit ulang dokumen tanpa edit apa pun (dipakai gerbang byte-identik). */
    fun serialize(doc: Doc): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf('R'.code.toByte(), 'T'.code.toByte(), 'O'.code.toByte(), 'N'.code.toByte(), 1, 0, 0, 0))
        writeBody(out, doc.root)
        out.write("DONE".toByteArray(Charsets.US_ASCII))
        return out.toByteArray()
    }

    // ================= Akses struktur =================

    /** Teks simpul string (literal / referensi terurai / 0x81 / 0x82). */
    fun strOf(doc: Doc, n: N?): String? = when (n) {
        is N.StrLit -> n.value
        is N.StrRef -> doc.table.getOrNull(n.index)
        is N.StrRaw -> n.value
        is N.Str82 -> n.value
        else -> null
    }

    /** Nilai pasangan [key] pertama di objek (kunci dibandingkan sebagai teks). */
    fun get(doc: Doc, obj: N.Obj, key: String): N? {
        for ((k, v) in obj.pairs) if (strOf(doc, k) == key) return v
        return null
    }

    /** Indeks pasangan [key] di objek; -1 bila absen. */
    fun indexOf(doc: Doc, obj: N.Obj, key: String): Int {
        for (i in obj.pairs.indices) if (strOf(doc, obj.pairs[i].first) == key) return i
        return -1
    }

    /** Larik "objects" akar. */
    fun objects(doc: Doc): List<N.Obj> {
        val arr = get(doc, doc.root, "objects") as? N.Arr ?: return emptyList()
        return arr.items.filterIsInstance<N.Obj>()
    }

    /** Alias pertama objek katalog (elemen pertama larik "aliases"). */
    fun aliasOf(doc: Doc, obj: N.Obj): String? {
        val arr = get(doc, obj, "aliases") as? N.Arr ?: return null
        return arr.items.firstOrNull()?.let { strOf(doc, it) }
    }

    /**
     * Alias kanonik editor untuk objek ini: di
     * PlantProperties alias berkas berbentuk
     * "<Nama>Default" (mis. "SunflowerDefault",
     * "TwinSunflowerDefault") — dibuang sufiks
     * "Default"-nya lalu dihurufkecilkan supaya cocok
     * dengan alias PlantLevels + katalog [Pvz2Plants]
     * ("sunflower", "twinsunflower"). Di berkas lain
     * alias dipakai apa adanya.
     */
    fun editorAliasOf(doc: Doc, obj: N.Obj): String? {
        val raw = aliasOf(doc, obj) ?: return null
        if (doc.kind != Kind.PLANT_PROPERTIES) return raw
        val stripped = if (raw.endsWith("Default")) {
            raw.dropLast("Default".length)
        } else {
            raw
        }
        return stripped.lowercase()
    }

    /** Objek "objdata" satu entri katalog. */
    fun objdataOf(doc: Doc, obj: N.Obj): N.Obj? = get(doc, obj, "objdata") as? N.Obj

    /** Angka simpul (Num / Zero); null untuk jenis lain. */
    fun numOf(n: N?): Long? = when (n) {
        is N.Num -> n.value
        is N.Zero -> 0L
        else -> null
    }

    /** Nilai float simpul (F32/F32Zero/Num bulat); null untuk jenis lain. */
    fun floatOf(n: N?): Float? = when (n) {
        is N.F32 -> Float.fromBits(n.bits)
        N.F32Zero -> 0f
        is N.Num -> n.value.toFloat()
        is N.Zero -> 0f
        else -> null
    }

    /** True bila simpul bisa diedit sebagai angka bulat. */
    fun isIntNode(n: N?): Boolean = n is N.Num || n is N.Zero

    /** True bila simpul bisa diedit sebagai float (F32/F32Zero/Num/Zero). */
    fun isFloatNode(n: N?): Boolean =
        n is N.F32 || n === N.F32Zero || n is N.Num || n is N.Zero

    // ================= Edit =================

    /**
     * Ganti simpul pada pasangan [key] di [obj] dengan
     * angka bulat [v], mempertahankan token asli bila
     * muat (penulis menaikkannya bila tidak). False bila
     * kunci absen / simpul bukan angka.
     */
    private fun setInt(doc: Doc, obj: N.Obj, key: String, v: Long): Boolean {
        val i = indexOf(doc, obj, key)
        if (i < 0) return false
        val old = obj.pairs[i].second
        val node: N = when (old) {
            is N.Num -> N.Num(old.token, v)
            is N.Zero -> if (v == 0L) old else N.Num(0x0A, v)
            else -> return false
        }
        obj.pairs[i] = obj.pairs[i].first to node
        return true
    }

    /**
     * Ganti simpul [key] yang berkeluarga float64 dengan
     * [v] (lebar tetap 8 byte, di tempat). Dipakai operasi
     * Paket Tempur untuk field yang di berkas asli
     * tersimpan sebagai F64 (StartingCooldown pada 19
     * tanaman) — keluarga itu di luar jangkauan
     * [setFloat]/[floatOf] yang memang dipertahankan
     * sempit untuk jalur edit entri lama.
     */
    private fun setF64(doc: Doc, obj: N.Obj, key: String, v: Double): Boolean {
        val i = indexOf(doc, obj, key)
        if (i < 0) return false
        val node: N = when (obj.pairs[i].second) {
            is N.F64 -> N.F64(v.toBits())
            N.F64Zero -> if (v == 0.0) N.F64Zero else N.F64(v.toBits())
            else -> return false
        }
        obj.pairs[i] = obj.pairs[i].first to node
        return true
    }

    /** Seperti [setInt] untuk elemen larik pada [index]. */
    private fun setIntAt(arr: N.Arr, index: Int, v: Long): Boolean {
        if (index !in arr.items.indices) return false
        val old = arr.items[index]
        arr.items[index] = when (old) {
            is N.Num -> N.Num(old.token, v)
            is N.Zero -> if (v == 0L) old else N.Num(0x0A, v)
            else -> return false
        }
        return true
    }

    /**
     * Ganti simpul [key] dengan float [v]: simpul float
     * tetap keluarga float (0.0 mempertahankan bentuk
     * 0x23 bila aslinya begitu); simpul bulat hanya
     * menerima nilai bulat persis (token dipertahankan).
     */
    private fun setFloat(doc: Doc, obj: N.Obj, key: String, v: Float): Boolean {
        val i = indexOf(doc, obj, key)
        if (i < 0) return false
        val old = obj.pairs[i].second
        val node: N = when (old) {
            N.F32Zero -> if (v == 0f) old else N.F32(v.toBits())
            is N.F32 -> if (v == 0f) N.F32Zero else N.F32(v.toBits())
            is N.Num -> {
                if (v != v.toLong().toFloat()) return false
                N.Num(old.token, v.toLong())
            }
            is N.Zero -> if (v == 0f) old else N.F32(v.toBits())
            else -> return false
        }
        obj.pairs[i] = obj.pairs[i].first to node
        return true
    }

    /**
     * Edit manual entri = BEBAS (aturan Kas 3 Des
     * 21:52 WIB, diperluas 4 Des 00:19 WIB ke semua
     * game): editor menulis apa yang diketik pengguna;
     * yang dijaga hanya integritas struktur — nilai
     * wajib muat di tangga token format (int32) dan
     * lolos verifikasi parse-ulang + baca-balik di
     * [build]. Bukan gerbang rentang logika game.
     */
    private fun parseLongEdit(text: String): Long? {
        val v = text.trim().toLongOrNull() ?: return null
        if (v < -(1L shl 31) || v > (1L shl 31) - 1) return null
        return v
    }

    /** Seperti [parseLongEdit] untuk float: hingga (NaN/tak-hingga tak bisa dibaca-balik). */
    private fun parseFloatEdit(text: String): Float? {
        val v = text.trim().toFloatOrNull() ?: return null
        if (v.isNaN() || v.isInfinite()) return null
        return v
    }

    private fun plantLevelsObj(doc: Doc, alias: String): N.Obj? =
        objects(doc).firstOrNull { aliasOf(doc, it) == alias }

    private fun propsObj(doc: Doc, alias: String): N.Obj? =
        objects(doc).firstOrNull { editorAliasOf(doc, it) == alias }

    /**
     * Terapkan edit entri "pvzc/..." ke dokumen lalu
     * rakit + verifikasi parse-ulang dan baca-balik
     * setiap nilai. Null = ada edit tak sah (simpan
     * dibatalkan fail-closed). Tanpa edit: byte asli.
     */
    fun build(doc: Doc, edits: Map<String, String>): ByteArray? =
        build(doc, edits, emptyList())

    /**
     * Seperti [build] ditambah operasi Paket Tempur
     * tertahan (push97): operasi diterapkan ke pohon
     * lebih dulu (mutasi nilai di tempat; penambahan
     * pasangan/simpul hanya di ujung larik/objek
     * supaya jalur indeks edit generik tidak bergeser),
     * lalu edit entri, lalu rakit + verifikasi
     * parse-ulang: baca-balik tiap edit DAN pemeriksaan
     * ulang tiap operasi pada dokumen hasil parse.
     */
    fun build(
        doc: Doc,
        edits: Map<String, String>,
        ops: List<BattleOp>,
    ): ByteArray? {
        if (doc.kind == Kind.GENERIC) return null
        if (edits.isEmpty() && ops.isEmpty()) return doc.original
        for (op in ops) {
            if (!applyBattleOp(doc, op)) return null
        }
        val applied = ArrayList<Pair<String, String>>()
        for ((key, raw) in edits) {
            val parts = key.split('/')
            if (parts.size < 3 || parts[0] != "pvzc") return null
            val ok = when (doc.kind) {
                Kind.GENERIC -> false
                Kind.PLANT_LEVELS -> applyLevelsEdit(doc, parts, raw)
                Kind.PLANT_MASTERY -> applyMasteryEdit(doc, parts, raw)
                Kind.PLANT_PROPERTIES -> applyPropsEdit(doc, parts, raw)
            }
            if (!ok) return null
            applied.add(key to raw)
        }
        val built = serialize(doc)
        // Verifikasi diri: parse ulang + baca-balik.
        val re = parse(doc.fileName, built) ?: return null
        for ((key, raw) in applied) {
            if (!verifyEdit(re, key, raw)) return null
        }
        for (op in ops) {
            if (!verifyBattleOp(re, op)) return null
        }
        return built
    }

    private fun applyLevelsEdit(doc: Doc, parts: List<String>, raw: String): Boolean {
        if (parts[1] != "levels" || parts.size < 4) return false
        val obj = plantLevelsObj(doc, parts[2]) ?: return false
        val data = objdataOf(doc, obj) ?: return false
        return when {
            parts.size == 4 && parts[3] == "cap" ->
                parseLongEdit(raw)?.let { setInt(doc, data, "LevelCap", it) } ?: false
            parts.size == 4 && parts[3] == "spc" ->
                parseLongEdit(raw)?.let { setInt(doc, data, "SeedPacketCost", it) } ?: false
            parts.size == 5 && parts[3] == "xp" -> {
                val idx = parts[4].toIntOrNull() ?: return false
                val arr = get(doc, data, "LevelXP") as? N.Arr ?: return false
                parseLongEdit(raw)?.let { setIntAt(arr, idx, it) } ?: false
            }
            else -> false
        }
    }

    private fun applyMasteryEdit(doc: Doc, parts: List<String>, raw: String): Boolean {
        if (parts[1] != "mastery") return false
        val obj = objects(doc).firstOrNull() ?: return false
        val data = objdataOf(doc, obj) ?: return false
        return when {
            parts.size == 3 && parts[2] == "cap" ->
                parseLongEdit(raw)?.let { setInt(doc, data, "LevelCap", it) } ?: false
            parts.size == 4 && parts[2] == "xp" -> {
                val idx = parts[3].toIntOrNull() ?: return false
                val arr = get(doc, data, "LevelXP") as? N.Arr ?: return false
                parseLongEdit(raw)?.let { setIntAt(arr, idx, it) } ?: false
            }
            parts.size == 4 && parts[2] == "coins" -> {
                val idx = parts[3].toIntOrNull() ?: return false
                val arr = get(doc, data, "LevelCoins") as? N.Arr ?: return false
                parseLongEdit(raw)?.let { setIntAt(arr, idx, it) } ?: false
            }
            else -> false
        }
    }

    private fun applyPropsEdit(doc: Doc, parts: List<String>, raw: String): Boolean {
        if (parts[1] != "props" || parts.size != 4) return false
        val obj = propsObj(doc, parts[2]) ?: return false
        val data = objdataOf(doc, obj) ?: return false
        return when (parts[3]) {
            "cost" -> parseLongEdit(raw)?.let { setInt(doc, data, "Cost", it) } ?: false
            "hp" -> parseFloatEdit(raw)?.let { setFloat(doc, data, "Hitpoints", it) } ?: false
            "cd" -> parseFloatEdit(raw)?.let { setFloat(doc, data, "PacketCooldown", it) } ?: false
            "scd" -> parseFloatEdit(raw)?.let { setFloat(doc, data, "StartingCooldown", it) } ?: false
            else -> false
        }
    }

    /** Baca-balik satu edit pada dokumen hasil parse-ulang. */
    private fun verifyEdit(doc: Doc, key: String, raw: String): Boolean {
        val parts = key.split('/')
        val wantLong = raw.trim().toLongOrNull()
        val wantFloat = raw.trim().toFloatOrNull()
        fun intEq(n: N?): Boolean = wantLong != null && numOf(n) == wantLong
        fun floatEq(n: N?): Boolean {
            val f = floatOf(n) ?: return false
            return wantFloat != null && f == wantFloat
        }
        return when (doc.kind) {
            Kind.GENERIC -> false
            Kind.PLANT_LEVELS -> {
                val obj = plantLevelsObj(doc, parts[2]) ?: return false
                val data = objdataOf(doc, obj) ?: return false
                when {
                    parts.size == 4 && parts[3] == "cap" -> intEq(get(doc, data, "LevelCap"))
                    parts.size == 4 && parts[3] == "spc" -> intEq(get(doc, data, "SeedPacketCost"))
                    parts.size == 5 && parts[3] == "xp" -> {
                        val arr = get(doc, data, "LevelXP") as? N.Arr ?: return false
                        intEq(arr.items.getOrNull(parts[4].toIntOrNull() ?: -1))
                    }
                    else -> false
                }
            }
            Kind.PLANT_MASTERY -> {
                val obj = objects(doc).firstOrNull() ?: return false
                val data = objdataOf(doc, obj) ?: return false
                when {
                    parts.size == 3 && parts[2] == "cap" -> intEq(get(doc, data, "LevelCap"))
                    parts.size == 4 && parts[2] == "xp" -> {
                        val arr = get(doc, data, "LevelXP") as? N.Arr ?: return false
                        intEq(arr.items.getOrNull(parts[3].toIntOrNull() ?: -1))
                    }
                    parts.size == 4 && parts[2] == "coins" -> {
                        val arr = get(doc, data, "LevelCoins") as? N.Arr ?: return false
                        intEq(arr.items.getOrNull(parts[3].toIntOrNull() ?: -1))
                    }
                    else -> false
                }
            }
            Kind.PLANT_PROPERTIES -> {
                val obj = propsObj(doc, parts[2]) ?: return false
                val data = objdataOf(doc, obj) ?: return false
                when (parts[3]) {
                    "cost" -> intEq(get(doc, data, "Cost"))
                    "hp" -> floatEq(get(doc, data, "Hitpoints"))
                    "cd" -> floatEq(get(doc, data, "PacketCooldown"))
                    "scd" -> floatEq(get(doc, data, "StartingCooldown"))
                    else -> false
                }
            }
        }
    }

    // ================= Paket Tempur =================

    /**
     * Operasi tombol 1× klik Paket Tempur : semua bekerja LEWAT BERKAS data CDN pada
     * kelas codec yang sama (bukan jalur baru), tunduk
     * rezim CDN yang ada (cadangan otomatis aplikasi +
     * dialog PushKey + konfirmasi simpan khusus).
     * Nilai tombol = nilai sah logika game; yang tidak
     * teratestasi di data vanila dinyatakan PERCOBAAN di
     * dialog konfirmasi UI ([PropsPacketCooldownZero] dan
     * [BattleOp.LevelAddMowers]).
     */
    sealed class BattleOp {
        /** (a) Hitpoints semua tanaman -> 9999 (TERBUKTI tanpa cap, §16.4). */
        object PropsHitpoints9999 : BattleOp()

        /**
         * (b) Damage skalar -> 9999: HANYA aksi yang
         * memang membawa field Actions[].Damage skalar
         * (+ SplashDamage pendamping). Aksi proyektil
         * murni TIDAK disentuh — damage-nya hidup di
         * sheet ProjectileTypes dalam RSB, bukan CDN
         * (§16.1 rumah 2).
         */
        object PropsDamage9999 : BattleOp()

        /** (c1) StartingCooldown semua tanaman -> 0 (teratestasi sah, §16.3). */
        object PropsStartingCooldown0 : BattleOp()

        /**
         * (c2) PacketCooldown -> 0 ("Isi Ulang → 0 (Tanpa
         * Tunggu)"). PERCOBAAN: 0 tidak pernah dipakai game
         * pada tanaman asli (minimum vanila teratestasi 5.0,
         * §16.3) dan penerimaan game belum teruji — status
         * itu dinyatakan di dialog konfirmasi UI, bukan di
         * label tombol. Keputusan Kas 4 Des 08:01 WIB:
         * tombol tunggal langsung ke 0; tombol 5.0 "aman"
         * yang semula terpisah digabungkan ke operasi ini.
         */
        object PropsPacketCooldownZero : BattleOp()

        /** (d) Cost semua tanaman -> 0 (§16.2). */
        object PropsCost0 : BattleOp()

        /** (e1) MaxSunCurrency PropertySheets 9900 -> 99999 (pasangan wajib StartingSun, §16.2). */
        object SheetsMaxSun : BattleOp()

        /** (f1) Cooldown mower PropertySheets -> 0: mower kembali seketika menurut data (§16.5b). */
        object SheetsMowerInstant : BattleOp()

        /** (e2) StartingSun berkas level yang sedang dibuka -> 9999 (§16.2). */
        object LevelStartingSun9999 : BattleOp()

        /**
         * (f2) PERCOBAAN: tambah RTID modul mower
         * ([moduleName] di sheet LevelModules) ke
         * LevelDefinition.Modules berkas level yang
         * sedang dibuka (§16.5a — penerimaan game
         * INDIKASI, perlu uji perangkat).
         */
        data class LevelAddMowers(val moduleName: String) : BattleOp()
    }

    /** Nilai tombol Paket Tempur. */
    const val BATTLE_HP: Float = 9999f
    const val BATTLE_DAMAGE: Long = 9999L
    const val BATTLE_MAX_SUN: Long = 99999L
    const val BATTLE_STARTING_SUN: Long = 9999L

    /** Rencana tombol Damage untuk dialog konfirmasi: yang disetel vs yang dilewati persis. */
    data class DamagePlan(
        val damageActions: Int,
        val splashActions: Int,
        val projectileSkipped: Int,
    )

    /** Objek katalog PlantProperties yang tampil di panel (objclass berakhiran "Props"). */
    private fun propsObjects(doc: Doc): List<N.Obj> =
        objects(doc).filter { obj ->
            strOf(doc, get(doc, obj, "objclass"))?.endsWith("Props") == true
        }

    /** objdata papan PropertySheets (yang memuat MaxSunCurrency / cooldown mower); null bila bukan berkas itu. */
    private fun boardPropsData(doc: Doc): N.Obj? {
        for (obj in objects(doc)) {
            val data = objdataOf(doc, obj) ?: continue
            if (get(doc, data, "MaxSunCurrency") != null ||
                get(doc, data, "DynamicDifficultyMowerCooldown") != null
            ) {
                return data
            }
        }
        return null
    }

    /** Objek LevelDefinition berkas level (GENERIK); null bila berkas ini bukan definisi level. */
    private fun levelDefinition(doc: Doc): N.Obj? =
        objects(doc).firstOrNull {
            strOf(doc, get(doc, it, "objclass")) == "LevelDefinition"
        }

    /** objdata LevelDefinition; null bila bukan berkas level. */
    private fun levelDefinitionData(doc: Doc): N.Obj? =
        levelDefinition(doc)?.let { objdataOf(doc, it) }

    /** True bila dokumen adalah berkas definisi level (punya objek LevelDefinition). */
    fun isLevelDoc(doc: Doc): Boolean = levelDefinition(doc) != null

    /** True bila dokumen adalah PropertySheets.rton (panel sun bank + mower). */
    fun isPropertySheets(doc: Doc): Boolean =
        doc.fileName == "PropertySheets.rton" && boardPropsData(doc) != null

    /** Larik Modules LevelDefinition; null bila bukan berkas level / tak ada. */
    private fun levelModules(doc: Doc): N.Arr? {
        val data = levelDefinitionData(doc) ?: return null
        return get(doc, data, "Modules") as? N.Arr
    }

    /** True bila level ini sudah punya modul mower (*Mowers di LevelModules). */
    fun mowerModulePresent(doc: Doc): Boolean {
        val mods = levelModules(doc) ?: return false
        return mods.items.any {
            it is N.Rtid && it.s2.endsWith("Mowers")
        }
    }

    /**
     * Nama modul mower untuk berkas level ini: dunia
     * yang teratestasi §16.5 (egypt/beach/pirate ->
     * <Dunia>Mowers); dunia lain memakai bentuk
     * generik FrontLawnMowers (teratestasi di 335
     * level). Null bila bukan berkas level atau mower
     * sudah ada.
     */
    fun mowerModuleNameFor(doc: Doc): String? {
        if (levelDefinition(doc) == null) return null
        if (mowerModulePresent(doc)) return null
        val prefix = doc.fileName.substringBefore('.')
            .takeWhile { it.isLetter() }.lowercase()
        return when (prefix) {
            "egypt" -> "EgyptMowers"
            "beach" -> "BeachMowers"
            "pirate" -> "PirateMowers"
            else -> "FrontLawnMowers"
        }
    }

    /** Hitung sasaran tombol Damage (untuk dialog; tanpa mengubah dokumen). */
    fun damagePlan(doc: Doc): DamagePlan {
        var damage = 0
        var splash = 0
        var skipped = 0
        for (obj in propsObjects(doc)) {
            val data = objdataOf(doc, obj) ?: continue
            val actions = get(doc, data, "Actions") as? N.Arr ?: continue
            for (item in actions.items) {
                val action = item as? N.Obj ?: continue
                val dmg = get(doc, action, "Damage")
                if (isIntNode(dmg) || isFloatNode(dmg)) {
                    damage++
                } else if (get(doc, action, "Projectile") is N.Rtid) {
                    skipped++
                }
                val spl = get(doc, action, "SplashDamage")
                if (isIntNode(spl) || isFloatNode(spl)) splash++
            }
        }
        return DamagePlan(damage, splash, skipped)
    }

    /** True bila operasi berlaku untuk dokumen ini (targetnya ada). */
    fun battleApplicable(doc: Doc, op: BattleOp): Boolean = when (op) {
        BattleOp.PropsHitpoints9999 ->
            doc.kind == Kind.PLANT_PROPERTIES &&
                propsObjects(doc).any {
                    isFloatNode(get(doc, objdataOf(doc, it) ?: return@any false, "Hitpoints"))
                }
        BattleOp.PropsDamage9999 ->
            doc.kind == Kind.PLANT_PROPERTIES &&
                damagePlan(doc).damageActions > 0
        BattleOp.PropsStartingCooldown0 ->
            doc.kind == Kind.PLANT_PROPERTIES &&
                propsObjects(doc).any {
                    val n = get(doc, objdataOf(doc, it) ?: return@any false, "StartingCooldown")
                    isFloatNode(n) || n is N.F64 || n === N.F64Zero
                }
        BattleOp.PropsPacketCooldownZero ->
            doc.kind == Kind.PLANT_PROPERTIES &&
                propsObjects(doc).any {
                    isFloatNode(get(doc, objdataOf(doc, it) ?: return@any false, "PacketCooldown"))
                }
        BattleOp.PropsCost0 ->
            doc.kind == Kind.PLANT_PROPERTIES &&
                propsObjects(doc).any {
                    isIntNode(get(doc, objdataOf(doc, it) ?: return@any false, "Cost"))
                }
        BattleOp.SheetsMaxSun ->
            isPropertySheets(doc) &&
                isIntNode(get(doc, boardPropsData(doc)!!, "MaxSunCurrency"))
        BattleOp.SheetsMowerInstant -> {
            val data = boardPropsData(doc)
            data != null &&
                (get(doc, data, "DynamicDifficultyMowerCooldown") is N.Arr ||
                    get(doc, data, "DangerRoomMowerCooldown") != null)
        }
        BattleOp.LevelStartingSun9999 -> levelDefinitionData(doc) != null
        is BattleOp.LevelAddMowers ->
            levelDefinitionData(doc) != null && !mowerModulePresent(doc)
    }

    /** Bentuk-nol simpul angka (untuk cooldown mower); null untuk jenis lain. */
    private fun zeroNode(n: N): N? = when (n) {
        is N.Num -> N.Num(n.token, 0)
        is N.Zero -> n
        is N.F32 -> N.F32Zero
        N.F32Zero -> n
        is N.F64 -> N.F64(0L)
        N.F64Zero -> n
        else -> null
    }

    /** True bila simpul angka bernilai 0 (Num/Zero/float-nol/float 0.0). */
    private fun isZeroNode(n: N?): Boolean = when (n) {
        is N.Num -> n.value == 0L
        is N.Zero -> true
        is N.F32 -> Float.fromBits(n.bits) == 0f
        N.F32Zero -> true
        is N.F64 -> Double.fromBits(n.bits) == 0.0
        N.F64Zero -> true
        else -> false
    }

    /**
     * Jumlah simpul StrLit dalam urutan TULIS dokumen
     * sampai tepat sesudah subtree [target] selesai —
     * posisi sisip tabel untuk literal kunci baru yang
     * ditambahkan di akhir [target] (lihat [addIntPair]).
     */
    private fun strLitCountBeforeEndOf(doc: Doc, target: N.Obj): Int {
        var count = 0
        var result = -1
        fun walk(n: N) {
            when (n) {
                is N.StrLit -> count++
                is N.Obj -> {
                    for ((k, v) in n.pairs) {
                        walk(k)
                        walk(v)
                    }
                    if (n === target) result = count
                }
                is N.Arr -> for (it in n.items) walk(it)
                else -> Unit
            }
        }
        walk(doc.root)
        return result
    }

    /** Geser +1 semua StrRef berindeks >= [fromIndex] (sesudah penyisipan tabel). */
    private fun shiftStrRefs(n: N, fromIndex: Int) {
        when (n) {
            is N.StrRef -> if (n.index >= fromIndex) n.index++
            is N.Obj -> for ((k, v) in n.pairs) {
                shiftStrRefs(k, fromIndex)
                shiftStrRefs(v, fromIndex)
            }
            is N.Arr -> for (it in n.items) shiftStrRefs(it, fromIndex)
            else -> Unit
        }
    }

    /**
     * Tambah pasangan kunci-string BARU bernilai angka
     * bulat di AKHIR objek [obj] (untuk field yang
     * belum ada, mis. StartingSun di 768/812 berkas
     * level). Kunci menjadi StrRef bila stringnya
     * sudah ada di tabel; selain itu literal baru
     * DISISIPKAN ke tabel pada posisi encounter-nya
     * dan semua StrRef sesudah posisi itu digeser +1
     * — tanpa ini, literal sisipan menggeser makna
     * referensi string lain di berkas (korupsi
     * senyap). Nilai ditulis dengan tangga token
     * 0x0A/0x12/0x26 seperti penulis game.
     */
    private fun addIntPair(doc: Doc, obj: N.Obj, key: String, v: Long): Boolean {
        if (indexOf(doc, obj, key) >= 0) return false
        val existing = doc.table.indexOf(key)
        val keyNode: N = if (existing >= 0) {
            N.StrRef(existing)
        } else {
            val q = strLitCountBeforeEndOf(doc, obj)
            if (q < 0) return false
            doc.table.add(q, key)
            shiftStrRefs(doc.root, q)
            N.StrLit(key)
        }
        val token = when {
            v in 0..0xFF -> 0x0A
            v in 0..0xFFFF -> 0x12
            else -> 0x26
        }
        obj.pairs.add(keyNode to N.Num(token, v))
        return true
    }

    /**
     * Terapkan satu operasi Paket Tempur ke pohon
     * dokumen (mutasi di tempat / tambahan di ujung).
     * False = operasi tidak berlaku / struktur tak
     * cocok (build dibatalkan fail-closed).
     */
    fun applyBattleOp(doc: Doc, op: BattleOp): Boolean {
        return when (op) {
            BattleOp.PropsHitpoints9999 -> {
                if (doc.kind != Kind.PLANT_PROPERTIES) return false
                var count = 0
                for (obj in propsObjects(doc)) {
                    val data = objdataOf(doc, obj) ?: continue
                    if (!isFloatNode(get(doc, data, "Hitpoints"))) continue
                    if (!setFloat(doc, data, "Hitpoints", BATTLE_HP)) return false
                    count++
                }
                count > 0
            }
            BattleOp.PropsDamage9999 -> {
                if (doc.kind != Kind.PLANT_PROPERTIES) return false
                var count = 0
                for (obj in propsObjects(doc)) {
                    val data = objdataOf(doc, obj) ?: continue
                    val actions = get(doc, data, "Actions") as? N.Arr
                        ?: continue
                    for (item in actions.items) {
                        val action = item as? N.Obj ?: continue
                        for (field in listOf("Damage", "SplashDamage")) {
                            val node = get(doc, action, field) ?: continue
                            // Node float murni (F32/F32Zero/
                            // Zero) ditulis sebagai float
                            // 9999.0; node bulat (Num) sebagai
                            // bulat 9999 — keluarga token
                            // asli dipertahankan.
                            val ok = when (node) {
                                is N.F32, N.F32Zero, is N.Zero ->
                                    setFloat(doc, action, field, BATTLE_HP)
                                is N.Num ->
                                    setInt(doc, action, field, BATTLE_DAMAGE)
                                else -> continue
                            }
                            if (!ok) return false
                            if (field == "Damage") count++
                        }
                    }
                }
                count > 0
            }
            BattleOp.PropsStartingCooldown0 -> {
                if (doc.kind != Kind.PLANT_PROPERTIES) return false
                var count = 0
                for (obj in propsObjects(doc)) {
                    val data = objdataOf(doc, obj) ?: continue
                    val node = get(doc, data, "StartingCooldown") ?: continue
                    // StartingCooldown tersimpan campuran:
                    // F32/bulat lewat setFloat, F64 (19
                    // tanaman) lewat setF64 — keduanya
                    // berakhir tepat 0 (§16.3: untuk
                    // SEMUA tanaman).
                    val ok = when {
                        isFloatNode(node) ->
                            setFloat(doc, data, "StartingCooldown", 0f)
                        node is N.F64 || node === N.F64Zero ->
                            setF64(doc, data, "StartingCooldown", 0.0)
                        else -> continue
                    }
                    if (!ok) return false
                    count++
                }
                count > 0
            }
            BattleOp.PropsPacketCooldownZero -> {
                if (doc.kind != Kind.PLANT_PROPERTIES) return false
                val target = 0f
                var count = 0
                for (obj in propsObjects(doc)) {
                    val data = objdataOf(doc, obj) ?: continue
                    if (!isFloatNode(get(doc, data, "PacketCooldown"))) continue
                    if (!setFloat(doc, data, "PacketCooldown", target)) return false
                    count++
                }
                count > 0
            }
            BattleOp.PropsCost0 -> {
                if (doc.kind != Kind.PLANT_PROPERTIES) return false
                var count = 0
                for (obj in propsObjects(doc)) {
                    val data = objdataOf(doc, obj) ?: continue
                    if (!isIntNode(get(doc, data, "Cost"))) continue
                    if (!setInt(doc, data, "Cost", 0)) return false
                    count++
                }
                count > 0
            }
            BattleOp.SheetsMaxSun -> {
                val data = boardPropsData(doc) ?: return false
                if (!isIntNode(get(doc, data, "MaxSunCurrency"))) return false
                setInt(doc, data, "MaxSunCurrency", BATTLE_MAX_SUN)
            }
            BattleOp.SheetsMowerInstant -> {
                val data = boardPropsData(doc) ?: return false
                var touched = false
                val arr = get(doc, data, "DynamicDifficultyMowerCooldown") as? N.Arr
                if (arr != null) {
                    for (i in arr.items.indices) {
                        arr.items[i] = zeroNode(arr.items[i]) ?: return false
                    }
                    touched = true
                }
                val idx = indexOf(doc, data, "DangerRoomMowerCooldown")
                if (idx >= 0) {
                    val zeroed = zeroNode(data.pairs[idx].second) ?: return false
                    data.pairs[idx] = data.pairs[idx].first to zeroed
                    touched = true
                }
                touched
            }
            BattleOp.LevelStartingSun9999 -> {
                val data = levelDefinitionData(doc) ?: return false
                val cur = get(doc, data, "StartingSun")
                if (cur != null) {
                    if (!isIntNode(cur)) return false
                    setInt(doc, data, "StartingSun", BATTLE_STARTING_SUN)
                } else {
                    addIntPair(doc, data, "StartingSun", BATTLE_STARTING_SUN)
                }
            }
            is BattleOp.LevelAddMowers -> {
                val mods = levelModules(doc) ?: return false
                if (mowerModulePresent(doc)) return false
                mods.items.add(N.Rtid(3L, "LevelModules", op.moduleName))
                true
            }
        }
    }

    /** Pemeriksaan ulang satu operasi pada dokumen hasil parse-ulang (verifikasi build). */
    fun verifyBattleOp(doc: Doc, op: BattleOp): Boolean {
        return when (op) {
            BattleOp.PropsHitpoints9999 -> {
                var seen = false
                for (obj in propsObjects(doc)) {
                    val data = objdataOf(doc, obj) ?: continue
                    val hp = get(doc, data, "Hitpoints") ?: continue
                    if (!isFloatNode(hp)) continue
                    seen = true
                    if (floatOf(hp) != BATTLE_HP) return false
                }
                seen
            }
            BattleOp.PropsDamage9999 -> {
                var seen = false
                for (obj in propsObjects(doc)) {
                    val data = objdataOf(doc, obj) ?: continue
                    val actions = get(doc, data, "Actions") as? N.Arr
                        ?: continue
                    for (item in actions.items) {
                        val action = item as? N.Obj ?: continue
                        for (field in listOf("Damage", "SplashDamage")) {
                            val node = get(doc, action, field) ?: continue
                            if (!isIntNode(node) && !isFloatNode(node)) continue
                            if (field == "Damage") seen = true
                            val ok = numOf(node) == BATTLE_DAMAGE ||
                                floatOf(node) == BATTLE_HP
                            if (!ok) return false
                        }
                    }
                }
                seen
            }
            BattleOp.PropsStartingCooldown0 ->
                verifyAllPropsFloat(doc, "StartingCooldown", 0f) &&
                    verifyPropsF64Zero(doc, "StartingCooldown")
            BattleOp.PropsPacketCooldownZero ->
                verifyAllPropsFloat(doc, "PacketCooldown", 0f)
            BattleOp.PropsCost0 -> {
                var seen = false
                for (obj in propsObjects(doc)) {
                    val data = objdataOf(doc, obj) ?: continue
                    val cost = get(doc, data, "Cost") ?: continue
                    if (!isIntNode(cost)) continue
                    seen = true
                    if (numOf(cost) != 0L) return false
                }
                seen
            }
            BattleOp.SheetsMaxSun -> {
                val data = boardPropsData(doc) ?: return false
                numOf(get(doc, data, "MaxSunCurrency")) == BATTLE_MAX_SUN
            }
            BattleOp.SheetsMowerInstant -> {
                val data = boardPropsData(doc) ?: return false
                var seen = false
                val arr = get(doc, data, "DynamicDifficultyMowerCooldown") as? N.Arr
                if (arr != null) {
                    seen = true
                    if (!arr.items.all { isZeroNode(it) }) return false
                }
                val danger = get(doc, data, "DangerRoomMowerCooldown")
                if (danger != null) {
                    seen = true
                    if (!isZeroNode(danger)) return false
                }
                seen
            }
            BattleOp.LevelStartingSun9999 -> {
                val data = levelDefinitionData(doc) ?: return false
                numOf(get(doc, data, "StartingSun")) == BATTLE_STARTING_SUN
            }
            is BattleOp.LevelAddMowers -> {
                val mods = levelModules(doc) ?: return false
                mods.items.any {
                    it is N.Rtid && it.s1 == "LevelModules" &&
                        it.s2 == op.moduleName
                }
            }
        }
    }

    /** Semua field float [key] di objek-objek Props bernilai [want] (dan minimal satu ada). */
    /**
     * Pasangan [verifyAllPropsFloat] untuk simpul
     * berkeluarga float64 yang berada di luar jangkauan
     * [floatOf]: semua simpul F64 pada [key] di objek
     * Props wajib tepat +0.0 (bit nol); F64Zero lolos
     * menurut definisi. True juga bila tak ada simpul
     * F64 sama sekali.
     */
    private fun verifyPropsF64Zero(doc: Doc, key: String): Boolean {
        for (obj in propsObjects(doc)) {
            val data = objdataOf(doc, obj) ?: continue
            val node = get(doc, data, key) ?: continue
            if (node is N.F64 && node.bits != 0L) return false
        }
        return true
    }

    private fun verifyAllPropsFloat(doc: Doc, key: String, want: Float): Boolean {
        var seen = false
        for (obj in propsObjects(doc)) {
            val data = objdataOf(doc, obj) ?: continue
            val node = get(doc, data, key) ?: continue
            if (!isFloatNode(node)) continue
            seen = true
            if (floatOf(node) != want) return false
        }
        return seen
    }

    // ================= Panel generik (push96) =================

    /** Jenis daun skalar pada panel generik. */
    enum class ScalarKind { INT, FLOAT32, FLOAT64, BOOL, TEXT }

    /**
     * Satu daun skalar pohon RTON untuk panel generik:
     * [path] = jalur indeks anak dari akar (objek:
     * indeks pasangan — menunjuk simpul NILAI-nya;
     * larik: indeks elemen). [note] = jalur terbaca
     * manusia. Daun TEXT hanya-lihat: string disimpan
     * sebagai literal/referensi tabel — menulis ulang
     * string bisa menggeser indeks tabel berkas, jadi
     * tidak ditawarkan untuk diedit. Simpul RTID/blob/
     * token mentah tidak menjadi entri sama sekali.
     */
    class GenericLeaf(
        val path: List<Int>,
        val text: String,
        val note: String,
        val editable: Boolean,
        val kind: ScalarKind,
    )

    private fun fmtF32Text(v: Float): String =
        if (v == v.toInt().toFloat() && v.isFinite()) {
            v.toInt().toString()
        } else {
            v.toString()
        }

    /** Semua daun skalar dokumen (untuk panel generik). */
    fun genericLeaves(doc: Doc): List<GenericLeaf> {
        val out = ArrayList<GenericLeaf>()
        fun walk(node: N, path: List<Int>, readable: String) {
            when (node) {
                is N.Obj -> {
                    for (i in node.pairs.indices) {
                        val keyText = strOf(doc, node.pairs[i].first)
                            ?: "#$i"
                        walk(
                            node.pairs[i].second, path + i,
                            "$readable → $keyText",
                        )
                    }
                }
                is N.Arr -> {
                    for (i in node.items.indices) {
                        walk(node.items[i], path + i, "$readable[$i]")
                    }
                }
                is N.Num -> out += GenericLeaf(
                    path, node.value.toString(),
                    "Angka bulat di $readable — bisa diedit " +
                        "(tangga token format int32).",
                    true, ScalarKind.INT,
                )
                is N.Zero -> out += GenericLeaf(
                    path, "0",
                    "Angka bulat (0) di $readable — bisa diedit " +
                        "(tangga token format int32).",
                    true, ScalarKind.INT,
                )
                is N.F32 -> out += GenericLeaf(
                    path, fmtF32Text(Float.fromBits(node.bits)),
                    "Angka desimal (float32) di $readable — bisa diedit.",
                    true, ScalarKind.FLOAT32,
                )
                N.F32Zero -> out += GenericLeaf(
                    path, "0",
                    "Angka desimal (float32, 0) di $readable — bisa diedit.",
                    true, ScalarKind.FLOAT32,
                )
                is N.F64 -> out += GenericLeaf(
                    path, Double.fromBits(node.bits).toString(),
                    "Angka desimal (float64) di $readable — bisa diedit.",
                    true, ScalarKind.FLOAT64,
                )
                N.F64Zero -> out += GenericLeaf(
                    path, "0",
                    "Angka desimal (float64, 0) di $readable — bisa diedit.",
                    true, ScalarKind.FLOAT64,
                )
                is N.StrRaw -> out += GenericLeaf(
                    path, org.json.JSONObject.quote(node.value),
                    "Teks (string 0x81, tanpa tabel) di $readable — hanya-lihat.",
                    false, ScalarKind.TEXT,
                )
                is N.Str82 -> out += GenericLeaf(
                    path, org.json.JSONObject.quote(node.value),
                    "Teks (string 0x82) di $readable — hanya-lihat.",
                    false, ScalarKind.TEXT,
                )
                is N.Raw -> out += GenericLeaf(
                    path,
                    "token 0x${node.token.toString(16).uppercase()} — " +
                        "${node.payload.size} byte payload mentah",
                    "TOKEN MENTAH di $readable — token RTON di luar tabel " +
                        "yang dikenal editor (jaring pengaman RawNode, " +
                        "): disimpan dan ditulis kembali " +
                        "persis byte demi byte, tetapi nilainya buram — " +
                        "HANYA-LIHAT, tidak bisa diedit.",
                    false, ScalarKind.TEXT,
                )
                is N.Bool -> out += GenericLeaf(
                    path, if (node.value) "true" else "false",
                    "Nilai true/false di $readable — bisa diedit " +
                        "(isi persis true atau false).",
                    true, ScalarKind.BOOL,
                )
                is N.StrLit -> out += GenericLeaf(
                    path, org.json.JSONObject.quote(node.value),
                    "Teks di $readable — hanya-lihat (string RTON " +
                        "memakai tabel indeks berkas).",
                    false, ScalarKind.TEXT,
                )
                is N.StrRef -> out += GenericLeaf(
                    path,
                    org.json.JSONObject.quote(
                        doc.table.getOrNull(node.index) ?: "",
                    ),
                    "Teks (referensi tabel) di $readable — hanya-lihat.",
                    false, ScalarKind.TEXT,
                )
                else -> Unit
            }
        }
        walk(doc.root, emptyList(), "akar")
        return out
    }

    /** Simpul pada jalur indeks dari akar; null bila jalur tak sah. */
    private fun nodeAtPath(root: N, path: List<Int>): N? {
        var cur: N = root
        for (idx in path) {
            cur = when (cur) {
                is N.Obj -> cur.pairs.getOrNull(idx)?.second ?: return null
                is N.Arr -> cur.items.getOrNull(idx) ?: return null
                else -> return null
            }
        }
        return cur
    }

    /** Ganti simpul daun pada jalur indeks; false bila jalur tak sah. */
    private fun replaceAtPath(root: N, path: List<Int>, node: N): Boolean {
        if (path.isEmpty()) return false
        var cur: N = root
        for (i in 0 until path.size - 1) {
            cur = when (cur) {
                is N.Obj -> cur.pairs.getOrNull(path[i])?.second
                    ?: return false
                is N.Arr -> cur.items.getOrNull(path[i]) ?: return false
                else -> return false
            }
        }
        val last = path.last()
        return when (cur) {
            is N.Obj -> {
                if (last !in cur.pairs.indices) return false
                cur.pairs[last] = cur.pairs[last].first to node
                true
            }
            is N.Arr -> {
                if (last !in cur.items.indices) return false
                cur.items[last] = node
                true
            }
            else -> false
        }
    }

    /** Simpul pengganti untuk satu edit generik; null = edit tak sah. */
    private fun genericReplacement(old: N, raw: String): N? {
        val text = raw.trim()
        return when (old) {
            is N.Num -> parseLongEdit(text)?.let { N.Num(old.token, it) }
            is N.Zero -> parseLongEdit(text)?.let {
                if (it == 0L) old else N.Num(0x0A, it)
            }
            is N.F32 -> parseFloatEdit(text)?.let {
                if (it == 0f) N.F32Zero else N.F32(it.toBits())
            }
            N.F32Zero -> parseFloatEdit(text)?.let {
                if (it == 0f) old else N.F32(it.toBits())
            }
            is N.F64 -> {
                val v = text.toDoubleOrNull() ?: return null
                if (v.isNaN() || v.isInfinite()) return null
                N.F64(v.toBits())
            }
            N.F64Zero -> {
                val v = text.toDoubleOrNull() ?: return null
                if (v.isNaN() || v.isInfinite()) return null
                if (v == 0.0) old else N.F64(v.toBits())
            }
            is N.Bool -> when (text) {
                "true" -> N.Bool(true)
                "false" -> N.Bool(false)
                else -> null
            }
            else -> null
        }
    }

    /** Baca-balik satu edit generik pada dokumen hasil parse-ulang. */
    private fun verifyGenericEdit(doc: Doc, path: List<Int>, raw: String): Boolean {
        val node = nodeAtPath(doc.root, path) ?: return false
        val text = raw.trim()
        return when (node) {
            is N.Num, is N.Zero -> numOf(node) == text.toLongOrNull()
            is N.F32 -> Float.fromBits(node.bits) == text.toFloatOrNull()
            N.F32Zero -> text.toFloatOrNull() == 0f
            is N.F64 -> Double.fromBits(node.bits) == text.toDoubleOrNull()
            N.F64Zero -> text.toDoubleOrNull() == 0.0
            is N.Bool -> node.value.toString() == text
            else -> false
        }
    }

    /**
     * Terapkan edit panel generik: kunci peta = jalur
     * indeks digabung "/" (tanpa awalan "pvzcg/").
     * Aturan edit manual bebas berlaku (Kas 4 Des
     * 00:19 WIB): yang dijaga hanya tangga token
     * format (int32 / float hingga) — bukan rentang
     * logika game. Hasil diverifikasi parse-ulang +
     * baca-balik tiap nilai (fail-closed). Tanpa edit:
     * byte asli persis.
     */
    fun buildGeneric(doc: Doc, edits: Map<String, String>): ByteArray? =
        buildGeneric(doc, edits, emptyList())

    /**
     * Seperti [buildGeneric] ditambah operasi Paket
     * Tempur untuk berkas generik (push97): tombol
     * PropertySheets (sun bank + mower) dan tombol
     * berkas level (StartingSun + modul mower).
     * Operasi diterapkan SEBELUM edit jalur: operasi
     * hanya mengganti nilai di tempat atau menambah
     * di UJUNG larik/objek, jadi jalur indeks edit
     * yang dihitung dari pohon asli tetap sah.
     */
    fun buildGeneric(
        doc: Doc,
        edits: Map<String, String>,
        ops: List<BattleOp>,
    ): ByteArray? {
        if (doc.kind != Kind.GENERIC) return null
        if (edits.isEmpty() && ops.isEmpty()) return doc.original
        for (op in ops) {
            if (!applyBattleOp(doc, op)) return null
        }
        val applied = ArrayList<Pair<List<Int>, String>>()
        for ((key, raw) in edits) {
            val path = key.split('/').map { it.toIntOrNull() ?: return null }
            if (path.isEmpty()) return null
            val old = nodeAtPath(doc.root, path) ?: return null
            val node = genericReplacement(old, raw) ?: return null
            if (!replaceAtPath(doc.root, path, node)) return null
            applied.add(path to raw)
        }
        val built = serialize(doc)
        val re = parse(doc.fileName, built) ?: return null
        for ((path, raw) in applied) {
            if (!verifyGenericEdit(re, path, raw)) return null
        }
        for (op in ops) {
            if (!verifyBattleOp(re, op)) return null
        }
        return built
    }
}
