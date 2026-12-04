package com.hozinking.tahubulatsavetool

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.GZIPInputStream

/**
 * Save Orang Susah Simulator (game ke-22, push91) —
 * `orang-susah-life-v1.dat` dan berkas pendampingnya di folder
 * eksternal `Android/data/com.RioGames.OrangSusahSimulatorIndonesia/files`
 * (TANPA root).
 *
 * Format:
 *
 *  berkas = magic 4 byte "OSS2" + GZIP(payload)
 *  payload = BOM UTF-8 + teks JSON Profile (JsonUtility, format=3)
 *  gzip: header 1f 8b 08 00 00000000 00 03 (MTIME=0, XFL=0, OS=3),
 *  deflate zlib level 6 / memLevel 8 / strategi default,
 *  trailer CRC32 + ISIZE — rebuild tanpa-edit BYTE-IDENTIK
 *  terbukti pada save asli Kas (gerbang push91).
 *
 * Profile.life adalah STRING berisi JSON RentalGameState yang
 * ter-escape (JSON-di-dalam-JSON). Pengeditan memakai bedah token
 * dua tingkat (pola [BusCoSave]): token di dalam teks life diubah,
 * lalu teks life di-escape ulang ke token "life" di profil; teks di
 * luar token yang diubah tidak pernah diserialisasi ulang. Tanpa
 * edit, byte asli diteruskan apa adanya.
 *
 * Revisi profil adalah stempel.NET ticks (bukan penghitung kecil —
 * di save asli lifeRevision == progressRevision ==
 * 639318972823168710). Saat life berubah, editor menaikkan
 * lifeRevision DAN progressRevision ke ticks saat ini (meniru
 * kesetaraan yang teramati); preferensi menaikkan
 * preferencesRevision; pendingAmount menaikkan progressRevision.
 * Ini keputusan rekayasa yang didokumentasikan: rekonsiliasi cloud
 * GPGS (HasNewerProgress) membandingkan revisi per bagian.
 *
 * Validasi semantik meniru Validate game :
 * format==3, vitals finite (hp 0..150, lainnya 0..100), utang
 * kelontong/SPBU 0..50.000, phase 0..7, gameSeconds finite >= 0,
 * volume preferensi 0..1. Parse/build gagal-aman (null) di luar itu.
 *
 * EDIT MANUAL BEBAS (push94, aturan Kas 3 Des 21:52 WIB): edit
 * manual lewat entri TIDAK lagi ditolak karena di luar rentang —
 * [build] dengan `lenientRanges = true` (sesudah Kas menyetujui
 * peringatan keras di MainActivity) menulis nilai apa adanya;
 * yang tetap fail-closed HANYA integritas struktural (token harus
 * terurai sebagai angka/bool/string yang sah, semua field wajib
 * tetap ada dan bertipe benar). Tombol 1× klik tetap selalu
 * mengikuti rentang logika game. [rangeViolations]/[checkEdits]
 * dipakai pemanggil untuk menyusun peringatan + pesan gagal yang
 * menyebut entri pertama yang gagal beserta rentang sahnya.
 *
 * Yang SENGAJA tidak dibangun : wanted level, saldo haram terpisah/pencucian,
 * penghitung aksi copet. Showroom hanya ringkasan info (semantik
 * kombinasinya belum terbukti).
 */
object OrangSusahSave {

    enum class Kind { PROFILE, DEATH_HISTORY, CASH_AID }

    const val PROFILE_NAME = "orang-susah-life-v1.dat"
    const val LEGACY_NAME = "orang-susah-life-v1.json"
    const val HISTORY_NAME = "death-history-v1.json"
    const val CASH_AID_NAME = "cash-aid-pending.json"

    /** Nama berkas yang dikenali sebagai save game ini. */
    val FILE_NAMES: Set<String> = setOf(
        PROFILE_NAME, LEGACY_NAME, HISTORY_NAME, CASH_AID_NAME,
    )

    const val BACAN_ID = "owned/batu-bacan"

    /** Aksi khusus di luar edit entri biasa (pola Subway/BusCo). */
    sealed class Op {
        /** Nol-kan semua utang: warteg x5, kelontong, SPBU,
         * bengkel, utang HP (phoneDebt) dan utang kontrakan (debt).
         * Kredit HP (phoneCredit) dan kredit showroom SENGAJA tidak
         * disentuh — itu cicilan berjalan, bukan utang warung. */
        object ZeroDebts : Op()

        /** Pinjol lunas: stage=Paid(7), installmentsPaid=4,
         * feeDays=0 (konstanta game: 4 angsuran x Rp 600.000). */
        object PinjolSettled : Op()

        /** PERCOBAAN: bersihkan status polisi ke keadaan "tidak
         * pernah tertangkap" persis seperti save bersih:
         * caughtPickpocket=false, semua laporan/encounter selesai,
         * jadwal bebas/kembali 0. Encounter berjalan di runtime —
         * ini tebakan terbaik yang didokumentasikan. */
        object ClearPolice : Op()

        /** PERCOBAAN: Batu Bacan aktif 24 jam dari waktu game
         * berjalan (batuBacanExpiresAt = gameSeconds + 86.400);
         * item ditambahkan dulu bila belum dimiliki. */
        object ExtendBacan : Op()

        /** Tambah 1 item dari katalog (kuantitas +1 bila sudah ada). */
        data class AddItem(val itemId: String) : Op()
    }

    /**
     * Dokumen hasil parse. [profileText] = teks JSON tanpa BOM
     * (untuk CASH_AID/DEATH_HISTORY: teks berkasnya sendiri);
     * [lifeText] = teks RentalGameState ter-decode (PROFILE saja).
     * [magic] < 0 berarti berkas JSON mentah tanpa magic (legacy).
     */
    class Doc(
        val kind: Kind,
        val originalBytes: ByteArray,
        val magic: Int,
        val gzipped: Boolean,
        val bom: Boolean,
        val profileText: String,
        val lifeText: String,
    )

    data class ItemInfo(
        val id: String,
        val name: String,
        val category: String,
        val quantity: Int,
        val equipped: Boolean,
    )

    // ================= Katalog item =================

    /**
     * Id item yang terbukti dari tabel literal game (lits.json):
     * 97 kelontong + 4 owned + 6 scrap + 3 stolen = 110 id.
     * Nama/kategori per item hidup di kode runtime GroceryProduct
     * (bukan di save) — untuk item BARU editor memakai nama
     * humanisasi slug dan kategori per awalan: awalan
     * stolen = "Barang Curian" (konstanta game terbukti), scrap =
     * "Barang Bekas", gas = "Tabung Gas", bahan dapur (*-dapur) =
     * "Bahan makanan mentah" (ketiganya literal kategori game),
     * sisanya "Perlengkapan" (kategori item save asli Kas).
     * Untuk item yang SUDAH dimiliki, hanya token kuantitas yang
     * disentuh — nama/kategori asli tidak pernah ditulis ulang.
     */
    val ITEM_CATALOG: List<String> = listOf(
        "kelontong/air-gelas", "kelontong/ale-ale", "kelontong/aqua-1500",
        "kelontong/aqua-600", "kelontong/astor", "kelontong/basreng",
        "kelontong/beng-beng", "kelontong/beras-dapur", "kelontong/better",
        "kelontong/chiki", "kelontong/chitato", "kelontong/chocolatos-drink",
        "kelontong/chocolatos-wafer", "kelontong/choki", "kelontong/coca-cola",
        "kelontong/energen", "kelontong/es-krim", "kelontong/es-lilin",
        "kelontong/es-mambo", "kelontong/fanta", "kelontong/floridina",
        "kelontong/french-fries", "kelontong/frestea", "kelontong/fruit-tea",
        "kelontong/good-day-botol", "kelontong/good-day-sachet", "kelontong/gula-dapur",
        "kelontong/hello-panda", "kelontong/inaco", "kelontong/indocafe",
        "kelontong/indomie-goreng", "kelontong/indomie-soto", "kelontong/japota",
        "kelontong/jasjus", "kelontong/kacang-garuda", "kelontong/kacang-goreng",
        "kelontong/kacang-telur", "kelontong/kapal-api", "kelontong/keripik-warung",
        "kelontong/kerupuk-kemasan", "kelontong/kerupuk-putih", "kelontong/kopi-dapur",
        "kelontong/kopiko-78", "kelontong/kopiko-permen", "kelontong/kusuka",
        "kelontong/le-minerale-600", "kelontong/luwak", "kelontong/makaroni",
        "kelontong/marimas", "kelontong/mi-dapur", "kelontong/mie-gemez",
        "kelontong/mie-kremez", "kelontong/milo-sachet", "kelontong/milo-uht",
        "kelontong/mintz", "kelontong/mizone", "kelontong/mogu",
        "kelontong/momogi", "kelontong/nabati", "kelontong/nextar",
        "kelontong/nutrisari", "kelontong/nyam-nyam", "kelontong/okky",
        "kelontong/oreo-mini", "kelontong/oreo-sedang", "kelontong/permen-kaki",
        "kelontong/pilus", "kelontong/pocari", "kelontong/pop-ice",
        "kelontong/pop-mie-mini", "kelontong/pop-mie-reguler", "kelontong/potabee",
        "kelontong/qtela", "kelontong/relaxa", "kelontong/roma-kelapa",
        "kelontong/roma-malkist", "kelontong/roti-cokelat", "kelontong/roti-manis",
        "kelontong/roti-sobek", "kelontong/sarimi", "kelontong/sedaap",
        "kelontong/silverqueen", "kelontong/skm", "kelontong/slai-olai",
        "kelontong/sprite", "kelontong/sugus", "kelontong/sukro",
        "kelontong/tango", "kelontong/taro", "kelontong/teh-botol",
        "kelontong/teh-dapur", "kelontong/teh-gelas", "kelontong/teh-pucuk",
        "kelontong/torabika", "kelontong/tukar-gas-3kg", "kelontong/ultra",
        "kelontong/yupi", "owned/batu-bacan", "owned/buku-keramat",
        "owned/kelontong/tukar-gas-3kg", "owned/silver-paint", "scrap/aluminium",
        "scrap/cardboard", "scrap/copper", "scrap/iron",
        "scrap/newspaper", "scrap/plastic", "stolen/jewelry",
        "stolen/laptop", "stolen/phone",
    )

    /** Nama tampilan hasil humanisasi slug id (untuk item baru
     * dan label pemilih). */
    fun itemDisplayName(id: String): String {
        val slug = id.substringAfterLast('/')
        return slug.split('-').joinToString(" ") { part ->
            if (part.isEmpty()) part
            else part.substring(0, 1).uppercase() + part.substring(1)
        }
    }

    /** Kategori untuk entri item BARU (lihat catatan katalog). */
    fun itemCategory(id: String): String = when {
        id.startsWith("stolen/") -> "Barang Curian"
        id.startsWith("scrap/") -> "Barang Bekas"
        id == "kelontong/tukar-gas-3kg" ||
            id == "owned/kelontong/tukar-gas-3kg" -> "Tabung Gas"
        id.substringAfterLast('/').endsWith("-dapur") ->
            "Bahan makanan mentah"
        else -> "Perlengkapan"
    }

    // ================= Framing berkas =================

    private val GZIP_HEADER = byteArrayOf(
        0x1f, 0x8b.toByte(), 8, 0, 0, 0, 0, 0, 0, 3,
    )

    /** Gzip persis konstruksi game: header tetap + deflate zlib
     * level 6 (memLevel 8, strategi default) + CRC32/ISIZE. */
    private fun gzipPack(raw: ByteArray): ByteArray {
        val deflater = Deflater(6, true)
        deflater.setInput(raw)
        deflater.finish()
        val out = ByteArrayOutputStream(raw.size + 64)
        out.write(GZIP_HEADER)
        val buf = ByteArray(4096)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        deflater.end()
        val crc = CRC32()
        crc.update(raw)
        out.write(le32(crc.value.toInt()))
        out.write(le32(raw.size))
        return out.toByteArray()
    }

    private fun le32(v: Int): ByteArray = byteArrayOf(
        (v and 0xFF).toByte(), ((v shr 8) and 0xFF).toByte(),
        ((v shr 16) and 0xFF).toByte(), ((v shr 24) and 0xFF).toByte(),
    )

    private fun gunzip(data: ByteArray, offset: Int): ByteArray? = try {
        GZIPInputStream(
            ByteArrayInputStream(data, offset, data.size - offset),
        ).readBytes()
    } catch (e: Exception) {
        null
    }

    private fun magicOf(bytes: ByteArray): Int {
        if (bytes.size < 4) return -1
        if (bytes[0] == 'O'.code.toByte() && bytes[1] == 'S'.code.toByte() &&
            bytes[2] == 'S'.code.toByte()
        ) {
            if (bytes[3] == '2'.code.toByte()) return 2
            if (bytes[3] == '1'.code.toByte()) return 1
        }
        return -1
    }

    private fun encode(doc: Doc, text: String): ByteArray {
        val body = (if (doc.bom) "\uFEFF" else "") + text
        val raw = body.toByteArray(Charsets.UTF_8)
        if (doc.magic < 0) return raw
        val payload = if (doc.gzipped) gzipPack(raw) else raw
        val out = ByteArrayOutputStream(payload.size + 4)
        out.write(byteArrayOf('O'.code.toByte(), 'S'.code.toByte(),
            'S'.code.toByte(), ('0'.code + doc.magic).toByte()))
        out.write(payload)
        return out.toByteArray()
    }

    // ================= Mesin token JSON =================
    // Span = [start, end) atas token NILAI. Semua pencarian memakai
    // pemindai string yang sadar escape sehingga kunci di dalam
    // nilai string tidak pernah tertukar dengan kunci objek.

    private class Span(val start: Int, val end: Int)

    private fun skipWs(t: String, i: Int, end: Int): Int {
        var p = i
        while (p < end && (t[p] == ' ' || t[p] == '\t' ||
                t[p] == '\n' || t[p] == '\r')
        ) p++
        return p
    }

    /** Akhir token string yang mulai di [i] (t[i] == '"'), atau -1. */
    private fun stringEnd(t: String, i: Int, end: Int): Int {
        var p = i + 1
        while (p < end) {
            when (t[p]) {
                '\\' -> p += 2
                '"' -> return p + 1
                else -> p++
            }
        }
        return -1
    }

    /** Decode token string JSON (dengan tanda kutip) ke nilainya. */
    private fun decodeString(t: String, s: Span): String? {
        if (s.end - s.start < 2 || t[s.start] != '"') return null
        val sb = StringBuilder()
        var p = s.start + 1
        val last = s.end - 1
        while (p < last) {
            val c = t[p]
            if (c == '\\' && p + 1 < last + 1) {
                when (t[p + 1]) {
                    '"' -> { sb.append('"'); p += 2 }
                    '\\' -> { sb.append('\\'); p += 2 }
                    '/' -> { sb.append('/'); p += 2 }
                    'n' -> { sb.append('\n'); p += 2 }
                    'r' -> { sb.append('\r'); p += 2 }
                    't' -> { sb.append('\t'); p += 2 }
                    'b' -> { sb.append('\b'); p += 2 }
                    'f' -> { sb.append(''); p += 2 }
                    'u' -> {
                        if (p + 5 >= s.end) return null
                        val hex = t.substring(p + 2, p + 6)
                        val code = hex.toIntOrNull(16) ?: return null
                        sb.append(code.toChar())
                        p += 6
                    }
                    else -> return null
                }
            } else {
                sb.append(c)
                p++
            }
        }
        return sb.toString()
    }

    /** Span token nilai yang mulai di/ sesudah [i]. */
    private fun valueSpan(t: String, i: Int, end: Int): Span? {
        val p = skipWs(t, i, end)
        if (p >= end) return null
        return when (t[p]) {
            '"' -> {
                val e = stringEnd(t, p, end)
                if (e < 0) null else Span(p, e)
            }
            '{', '[' -> {
                val open = t[p]
                val close = if (open == '{') '}' else ']'
                var depth = 0
                var q = p
                while (q < end) {
                    when (t[q]) {
                        '"' -> {
                            val e = stringEnd(t, q, end)
                            if (e < 0) return null
                            q = e
                            continue
                        }
                        open -> depth++
                        close -> {
                            depth--
                            if (depth == 0) return Span(p, q + 1)
                        }
                    }
                    q++
                }
                null
            }
            else -> {
                var q = p
                while (q < end && t[q] != ',' && t[q] != '}' &&
                    t[q] != ']' && t[q] != ' ' && t[q] != '\t' &&
                    t[q] != '\n' && t[q] != '\r'
                ) q++
                if (q == p) null else Span(p, q)
            }
        }
    }

    /** Span nilai kunci [key] di dalam objek yang tokennya [obj]. */
    private fun memberSpan(t: String, obj: Span, key: String): Span? {
        if (obj.end - obj.start < 2 || t[obj.start] != '{') return null
        var p = obj.start + 1
        val limit = obj.end - 1
        while (true) {
            p = skipWs(t, p, limit)
            if (p >= limit) return null
            if (t[p] != '"') return null
            val keyEnd = stringEnd(t, p, obj.end)
            if (keyEnd < 0) return null
            val keySpan = Span(p, keyEnd)
            p = skipWs(t, keyEnd, limit)
            if (p >= limit || t[p] != ':') return null
            val v = valueSpan(t, p + 1, obj.end) ?: return null
            if (decodeString(t, keySpan) == key) return v
            p = skipWs(t, v.end, limit)
            if (p < limit && t[p] == ',') {
                p++
                continue
            }
            return null
        }
    }

    /** Span nilai di ujung jalur kunci [path] dari akar teks. */
    private fun pathSpan(t: String, path: List<String>): Span? {
        val rootEnd = valueSpan(t, 0, t.length) ?: return null
        var cur = rootEnd
        for (key in path) {
            cur = memberSpan(t, cur, key) ?: return null
        }
        return cur
    }

    /** Token mentah di ujung jalur, atau null. */
    private fun tokenAt(t: String, path: List<String>): String? {
        val s = pathSpan(t, path) ?: return null
        return t.substring(s.start, s.end)
    }

    /** Ganti token di ujung jalur dengan [newToken]. */
    private fun setPath(
        t: String, path: List<String>, newToken: String,
    ): String? {
        val s = pathSpan(t, path) ?: return null
        return t.substring(0, s.start) + newToken + t.substring(s.end)
    }

    /** Elemen-elemen array yang tokennya [arr]. */
    private fun arrayElements(t: String, arr: Span): List<Span> {
        if (arr.end - arr.start < 2 || t[arr.start] != '[') return emptyList()
        val out = ArrayList<Span>()
        var p = arr.start + 1
        val limit = arr.end - 1
        while (true) {
            p = skipWs(t, p, limit)
            if (p >= limit) return out
            val v = valueSpan(t, p, arr.end) ?: return out
            out.add(v)
            p = skipWs(t, v.end, limit)
            if (p < limit && t[p] == ',') {
                p++
                continue
            }
            return out
        }
    }

    /** Escape string untuk token JSON (peta standar; teks di luar
     * token yang diubah tidak pernah melewati fungsi ini). */
    private fun jsonEscape(s: String): String {
        val sb = StringBuilder(s.length + 8)
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '' -> sb.append("\\f")
                else -> if (c < ' ') {
                    sb.append("\\u")
                    sb.append(c.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(c)
                }
            }
        }
        return sb.toString()
    }

    private fun quoteJson(s: String): String = "\"" + jsonEscape(s) + "\""

    /**
     * Deteksi berkas game ini untuk rantai buka: nama
     * pendamping persis, atau slot.dat ber-magic
     * OSS1/OSS2 (multi-slot). Parse ketat sesudahnya
     * yang memutuskan valid/tidak (fail-closed).
     */
    fun isOrangSusahFile(name: String, bytes: ByteArray): Boolean {
        val lower = name.lowercase()
        if (lower in FILE_NAMES) return true
        return lower.endsWith(".dat") && magicOf(bytes) >= 0
    }

    // ================= Parse =================

    /** Parse berkas profil (.dat ber-magic, atau JSON mentah untuk
     * nama legacy — pemanggil membedakan lewat nama berkas).
     * [lenientRanges] = true melonggarkan HANYA pemeriksaan
     * rentang nilai game (struktur, tipe, dan keterbacaan
     * angka tetap fail-closed): editor harus bisa MEMBUKA
     * KEMBALI berkas hasil edit manual bebasnya sendiri
     * (mis. stamina 999 yang Kas setujui) — tanpa ini berkas
     * itu terkunci dari editornya sendiri. SaveFile memakai
     * mode longgar ini; gerbang rentang tetap berlaku saat
     * MENULIS (build ketat / dialog peringatan edit bebas). */
    fun parseProfile(bytes: ByteArray, lenientRanges: Boolean = false): Doc? {
        val magic = magicOf(bytes)
        val bom: Boolean
        val gzipped: Boolean
        val text: String
        if (magic >= 0) {
            if (bytes.size < 6) return null
            val isGzip = bytes[4] == 0x1f.toByte() &&
                bytes[5] == 0x8b.toByte()
            val payload = if (isGzip) {
                gunzip(bytes, 4) ?: return null
            } else {
                bytes.copyOfRange(4, bytes.size)
            }
            gzipped = isGzip
            var s = String(payload, Charsets.UTF_8)
            bom = s.startsWith('\uFEFF')
            if (bom) s = s.substring(1)
            text = s
        } else {
            // JSON mentah (legacy.json): hanya diterima bila
            // benar-benar diawali '{' setelah BOM.
            var s = String(bytes, Charsets.UTF_8)
            bom = s.startsWith('\uFEFF')
            if (bom) s = s.substring(1)
            if (!s.trimStart().startsWith("{")) return null
            gzipped = false
            text = s
        }
        val lifeSpan = pathSpan(text, listOf("life")) ?: return null
        val lifeText = decodeString(text, lifeSpan) ?: return null
        if (!validateProfile(text, lifeText, checkRanges = !lenientRanges)) {
            return null
        }
        return Doc(Kind.PROFILE, bytes, magic, gzipped, bom, text, lifeText)
    }

    /** Parse death-history-v1.json (JSON polos {entries:[...]}). */
    fun parseDeathHistory(bytes: ByteArray): Doc? {
        var s = String(bytes, Charsets.UTF_8)
        val bom = s.startsWith('\uFEFF')
        if (bom) s = s.substring(1)
        if (!s.trimStart().startsWith("{")) return null
        val entries = pathSpan(s, listOf("entries")) ?: return null
        if (s[entries.start] != '[') return null
        for (el in arrayElements(s, entries)) {
            if (s[el.start] != '{') return null
        }
        return Doc(Kind.DEATH_HISTORY, bytes, -1, false, bom, s, "")
    }

    /** Parse cash-aid-pending.json (JSON polos {id, amount...}). */
    fun parseCashAid(bytes: ByteArray): Doc? {
        var s = String(bytes, Charsets.UTF_8)
        val bom = s.startsWith('\uFEFF')
        if (bom) s = s.substring(1)
        if (!s.trimStart().startsWith("{")) return null
        if (intAt(s, listOf("amount")) == null) return null
        return Doc(Kind.CASH_AID, bytes, -1, false, bom, s, "")
    }

    // ================= Validasi semantik =================

    private fun numAt(t: String, path: List<String>): Double? {
        val tok = tokenAt(t, path) ?: return null
        val v = tok.toDoubleOrNull() ?: return null
        return if (v.isFinite()) v else null
    }

    private fun intAt(t: String, path: List<String>): Long? {
        val tok = tokenAt(t, path) ?: return null
        return tok.toLongOrNull()
    }

    private fun boolAt(t: String, path: List<String>): Boolean? {
        val tok = tokenAt(t, path) ?: return null
        return when (tok) {
            "true" -> true
            "false" -> false
            else -> null
        }
    }

    private fun isObjectAt(t: String, path: List<String>): Boolean {
        val s = pathSpan(t, path) ?: return false
        return t[s.start] == '{'
    }

    private fun validateLife(life: String, checkRanges: Boolean = true): Boolean {
        if (!life.trimStart().startsWith("{")) return false
        val money = intAt(life, listOf("money")) ?: return false
        if (checkRanges && (money < 0 || money > Int.MAX_VALUE)) return false
        for (k in listOf("halalIncome", "haramIncome", "theftIncome")) {
            val v = intAt(life, listOf(k)) ?: return false
            if (checkRanges && v < 0) return false
        }
        if (!isObjectAt(life, listOf("vitals"))) return false
        val hp = numAt(life, listOf("vitals", "hp")) ?: return false
        if (checkRanges && (hp < 0.0 || hp > 150.0)) return false
        for (k in listOf("energy", "hunger", "hydration", "stamina")) {
            val v = numAt(life, listOf("vitals", k)) ?: return false
            if (checkRanges && (v < 0.0 || v > 100.0)) return false
        }
        for (w in listOf("warteg", "padang", "residentialWarteg",
            "highwayWarteg", "ngojekWarteg")
        ) {
            if (!isObjectAt(life, listOf(w))) return false
            val d = numAt(life, listOf(w, "debt")) ?: return false
            if (checkRanges && d < 0.0) return false
        }
        for (k in listOf("kelontong", "fuelCredit")) {
            if (!isObjectAt(life, listOf(k))) return false
            val d = numAt(life, listOf(k, "debt")) ?: return false
            if (checkRanges && (d < 0.0 || d > 50000.0)) return false
        }
        if (!isObjectAt(life, listOf("workshop"))) return false
        if (intAt(life, listOf("phoneDebt")) == null) return false
        if (!isObjectAt(life, listOf("phoneCredit"))) return false
        if (!isObjectAt(life, listOf("showroom"))) return false
        if (!isObjectAt(life, listOf("pinjol"))) return false
        val phase = intAt(life, listOf("phase")) ?: return false
        if (checkRanges && (phase < 0 || phase > 7)) return false
        val gs = numAt(life, listOf("gameSeconds")) ?: return false
        if (checkRanges && gs < 0.0) return false
        if (intAt(life, listOf("debt")) == null) return false
        if (intAt(life, listOf("requiredPayment")) == null) return false
        if (numAt(life, listOf("batuBacanExpiresAt")) == null) return false
        if (intAt(life, listOf("pedestrianDuelWins")) == null) return false
        if (intAt(life, listOf("titleCreditLocations")) == null) {
            return false
        }
        if (boolAt(life, listOf("caughtPickpocket")) == null) return false
        for (k in listOf("policeEncounterResolved",
            "policeFightReportPending", "policeRentalReportPending",
            "policeSentenceAfterDuel")
        ) {
            if (boolAt(life, listOf(k)) == null) return false
        }
        for (k in listOf("policeReleaseAt", "policeReturnAt",
            "debtCollectorReturnAt")
        ) {
            if (numAt(life, listOf(k)) == null) return false
        }
        if (tokenAt(life, listOf("nickname"))?.startsWith("\"") != true) {
            return false
        }
        // Inventaris: items[] dengan bentuk item terbukti.
        val itemsSpan = pathSpan(life, listOf("inventory", "items"))
            ?: return false
        if (life[itemsSpan.start] != '[') return false
        for (el in arrayElements(life, itemsSpan)) {
            if (life[el.start] != '{') return false
            val idTok = memberSpan(life, el, "id") ?: return false
            if (life[idTok.start] != '"') return false
            if (memberSpan(life, el, "quantity")?.let {
                    life.substring(it.start, it.end).toLongOrNull()
                } == null
            ) return false
            val eq = memberSpan(life, el, "equipped") ?: return false
            val eqTok = life.substring(eq.start, eq.end)
            if (eqTok != "true" && eqTok != "false") return false
        }
        // Rokok: sticks[] semua int.
        val sticksSpan = pathSpan(life, listOf("cigarettes", "sticks"))
            ?: return false
        if (life[sticksSpan.start] != '[') return false
        for (el in arrayElements(life, sticksSpan)) {
            val tok = life.substring(el.start, el.end)
            if (tok.toLongOrNull() == null) return false
        }
        return true
    }

    private fun validateProfile(
        text: String, lifeText: String, checkRanges: Boolean = true,
    ): Boolean {
        if (intAt(text, listOf("format")) != 3L) return false
        if (tokenAt(text, listOf("owner"))?.startsWith("\"") != true) {
            return false
        }
        for (k in listOf("lifeRevision", "progressRevision",
            "historyRevision", "preferencesRevision")
        ) {
            if (intAt(text, listOf(k)) == null) return false
        }
        if (intAt(text, listOf("pendingAmount")) == null) return false
        if (!isObjectAt(text, listOf("preferences"))) return false
        for (k in listOf("effects", "music")) {
            val v = numAt(text, listOf("preferences", k)) ?: return false
            if (checkRanges && (v < 0.0 || v > 1.0)) return false
        }
        val hist = pathSpan(text, listOf("history", "entries"))
            ?: return false
        if (text[hist.start] != '[') return false
        return validateLife(lifeText, checkRanges)
    }

    // ================= Akses baca untuk entri =================

    /** Token mentah di life (untuk nilai entri). */
    fun lifeToken(doc: Doc, vararg path: String): String? =
        tokenAt(doc.lifeText, path.toList())

    /** Token mentah di profil. */
    fun profileToken(doc: Doc, vararg path: String): String? =
        tokenAt(doc.profileText, path.toList())

    /** Nilai string ter-decode di life. */
    fun lifeString(doc: Doc, vararg path: String): String? {
        val s = pathSpan(doc.lifeText, path.toList()) ?: return null
        return decodeString(doc.lifeText, s)
    }

    /** Nilai string ter-decode di profil. */
    fun profileString(doc: Doc, vararg path: String): String? {
        val s = pathSpan(doc.profileText, path.toList()) ?: return null
        return decodeString(doc.profileText, s)
    }

    /** Item yang dimiliki (dari life.inventory.items). */
    fun itemInfos(doc: Doc): List<ItemInfo> {
        val life = doc.lifeText
        val arr = pathSpan(life, listOf("inventory", "items"))
            ?: return emptyList()
        val out = ArrayList<ItemInfo>()
        for (el in arrayElements(life, arr)) {
            val idS = memberSpan(life, el, "id") ?: continue
            val id = decodeString(life, idS) ?: continue
            val nameS = memberSpan(life, el, "name")
            val name = nameS?.let { decodeString(life, it) } ?: ""
            val catS = memberSpan(life, el, "category")
            val cat = catS?.let { decodeString(life, it) } ?: ""
            val qS = memberSpan(life, el, "quantity") ?: continue
            val q = life.substring(qS.start, qS.end).toIntOrNull()
                ?: continue
            val eqS = memberSpan(life, el, "equipped")
            val eq = eqS?.let {
                life.substring(it.start, it.end) == "true"
            } ?: false
            out.add(ItemInfo(id, name, cat, q, eq))
        }
        return out
    }

    /** Jumlah batang per produk rokok (cigarettes.sticks). */
    fun stickCounts(doc: Doc): List<Int> {
        val life = doc.lifeText
        val arr = pathSpan(life, listOf("cigarettes", "sticks"))
            ?: return emptyList()
        return arrayElements(life, arr).map {
            life.substring(it.start, it.end).toIntOrNull() ?: 0
        }
    }

    /** Ringkasan entri riwayat kematian (profil atau berkas
     * death-history): "nama • sebab • saldo". */
    fun historySummaries(doc: Doc): List<String> {
        val text = doc.profileText
        val arr = if (doc.kind == Kind.DEATH_HISTORY) {
            pathSpan(text, listOf("entries"))
        } else {
            pathSpan(text, listOf("history", "entries"))
        } ?: return emptyList()
        val out = ArrayList<String>()
        for (el in arrayElements(text, arr)) {
            fun str(k: String): String {
                val s = memberSpan(text, el, k) ?: return ""
                return decodeString(text, s) ?: ""
            }
            fun num(k: String): String {
                val s = memberSpan(text, el, k) ?: return ""
                return text.substring(s.start, s.end)
            }
            out.add(
                str("nickname") + " • " + str("cause") +
                    " • Rp " + num("balance"),
            )
        }
        return out
    }

    /** Ringkasan showroom (info saja — semantik belum terbukti). */
    fun showroomSummary(doc: Doc): String {
        val life = doc.lifeText
        fun tok(vararg p: String): String =
            tokenAt(life, p.toList()) ?: "-"
        return "Motor kredit: " + tok("showroom", "financedMotor") +
            " • Cicilan dibayar: " + tok("showroom", "paid") +
            " • Per bulan: " + tok("showroom", "monthly") +
            " • Matic/Bebek/Sport/Retro: " +
            tok("showroom", "maticOwned") + "/" +
            tok("showroom", "bebekOwned") + "/" +
            tok("showroom", "sportOwned") + "/" +
            tok("showroom", "retroOwned")
    }

    // ================= Build =================

    private enum class FKind { INT, LONG, DOUBLE, BOOL, STRING }

    private class Field(
        val path: List<String>,
        val kind: FKind,
        val min: Double = 0.0,
        val max: Double = 0.0,
        // True untuk field double life: JsonUtility menulis
        // double bulat sebagai "150.0"; field float profil
        // (preferensi) ditulis "1". Meniru persis gaya game.
        val dotZero: Boolean = false,
    )

    private val INT_MAX_D = Int.MAX_VALUE.toDouble()

    /** Peta kunci entri -> field life (dipakai build; kunci entri
     * didefinisikan di SaveFile.parseOrangSusah). */
    private val LIFE_FIELDS: Map<String, Field> = mapOf(
        "os/money" to Field(listOf("money"), FKind.INT, 0.0, INT_MAX_D),
        "os/halalIncome" to Field(listOf("halalIncome"), FKind.LONG),
        "os/haramIncome" to Field(listOf("haramIncome"), FKind.LONG),
        "os/theftIncome" to Field(listOf("theftIncome"), FKind.LONG),
        "os/nickname" to Field(listOf("nickname"), FKind.STRING),
        "os/vitals/hp" to Field(listOf("vitals", "hp"),
            FKind.DOUBLE, 0.0, 150.0, dotZero = true),
        "os/vitals/energy" to Field(listOf("vitals", "energy"),
            FKind.DOUBLE, 0.0, 100.0, dotZero = true),
        "os/vitals/hunger" to Field(listOf("vitals", "hunger"),
            FKind.DOUBLE, 0.0, 100.0, dotZero = true),
        "os/vitals/hydration" to Field(listOf("vitals", "hydration"),
            FKind.DOUBLE, 0.0, 100.0, dotZero = true),
        "os/vitals/stamina" to Field(listOf("vitals", "stamina"),
            FKind.DOUBLE, 0.0, 100.0, dotZero = true),
        "os/debt" to Field(listOf("debt"), FKind.INT, 0.0, INT_MAX_D),
        "os/requiredPayment" to Field(listOf("requiredPayment"),
            FKind.INT, 0.0, INT_MAX_D),
        "os/phase" to Field(listOf("phase"), FKind.INT, 0.0, 7.0),
        "os/utang/warteg" to Field(listOf("warteg", "debt"),
            FKind.INT, 0.0, INT_MAX_D),
        "os/utang/padang" to Field(listOf("padang", "debt"),
            FKind.INT, 0.0, INT_MAX_D),
        "os/utang/residentialWarteg" to Field(
            listOf("residentialWarteg", "debt"), FKind.INT, 0.0, INT_MAX_D),
        "os/utang/highwayWarteg" to Field(
            listOf("highwayWarteg", "debt"), FKind.INT, 0.0, INT_MAX_D),
        "os/utang/ngojekWarteg" to Field(
            listOf("ngojekWarteg", "debt"), FKind.INT, 0.0, INT_MAX_D),
        "os/utang/kelontong" to Field(listOf("kelontong", "debt"),
            FKind.INT, 0.0, 50000.0),
        "os/utang/fuelCredit" to Field(listOf("fuelCredit", "debt"),
            FKind.INT, 0.0, 50000.0),
        "os/utang/workshop" to Field(listOf("workshop", "debt"),
            FKind.INT, 0.0, INT_MAX_D),
        "os/utang/phoneDebt" to Field(listOf("phoneDebt"),
            FKind.INT, 0.0, INT_MAX_D),
        "os/pinjol/stage" to Field(listOf("pinjol", "stage"),
            FKind.INT, 0.0, 7.0),
        "os/pinjol/installmentsPaid" to Field(
            listOf("pinjol", "installmentsPaid"), FKind.INT, 0.0, 4.0),
        "os/pinjol/feeDays" to Field(listOf("pinjol", "feeDays"),
            FKind.INT, 0.0, INT_MAX_D),
        "os/phoneCredit/total" to Field(listOf("phoneCredit", "total"),
            FKind.INT, 0.0, INT_MAX_D),
        "os/phoneCredit/paidInstallments" to Field(
            listOf("phoneCredit", "paidInstallments"),
            FKind.INT, 0.0, INT_MAX_D),
        "os/batuBacanExpiresAt" to Field(listOf("batuBacanExpiresAt"),
            FKind.DOUBLE, 0.0, 1.0e15, dotZero = true),
        "os/duelWins" to Field(listOf("pedestrianDuelWins"),
            FKind.INT, 0.0, INT_MAX_D),
        "os/titleCreditLocations" to Field(
            listOf("titleCreditLocations"), FKind.INT, 0.0, INT_MAX_D),
        "os/polisi/caughtPickpocket" to Field(
            listOf("caughtPickpocket"), FKind.BOOL),
    )

    private val PREF_FIELDS: Map<String, Field> = mapOf(
        "os/pref/effects" to Field(listOf("preferences", "effects"),
            FKind.DOUBLE, 0.0, 1.0),
        "os/pref/music" to Field(listOf("preferences", "music"),
            FKind.DOUBLE, 0.0, 1.0),
        "os/pref/hideFight" to Field(
            listOf("preferences", "hideFight"), FKind.BOOL),
        "os/pref/hidePocongFight" to Field(
            listOf("preferences", "hidePocongFight"), FKind.BOOL),
        "os/pref/hidePakOgahTutorial" to Field(
            listOf("preferences", "hidePakOgahTutorial"), FKind.BOOL),
    )

    private fun formatDouble(v: Double, dotZero: Boolean = false): String =
        if (v == Math.floor(v) && Math.abs(v) < 9.0e15) {
            if (dotZero) v.toLong().toString() + ".0"
            else v.toLong().toString()
        } else {
            v.toString()
        }

    /**
     * Ubah teks edit mentah menjadi token JSON untuk field [f].
     * [lenientRanges] = true (edit manual bebas yang sudah
     * disetujui Kas lewat dialog peringatan) melewati HANYA
     * pemeriksaan rentang; keteruraian tipe + keberhinggaan
     * tetap wajib (integritas struktural fail-closed).
     */
    private fun typedToken(
        f: Field, raw: String, lenientRanges: Boolean = false,
    ): String? {
        return when (f.kind) {
        FKind.INT -> {
            val v = raw.trim().toLongOrNull() ?: return null
            if (!lenientRanges && (v < f.min || v > f.max)) null
            else v.toString()
        }
        FKind.LONG -> {
            val v = raw.trim().toLongOrNull() ?: return null
            // push96 (perbaikan lubang diagnosis v1.69.0
            // butir a): mode longgar WAJIB menulis negatif
            // juga — dialog edit bebas menyetujuinya, jadi
            // build tidak boleh men-null-kan diam-diam.
            // Mode ketat tetap menolak (rentang game >= 0).
            if (!lenientRanges && v < 0) null else v.toString()
        }
        FKind.DOUBLE -> {
            val v = raw.trim().toDoubleOrNull() ?: return null
            if (!v.isFinite()) null
            else if (!lenientRanges && (v < f.min || v > f.max)) null
            else formatDouble(v, f.dotZero)
        }
        FKind.BOOL -> if (raw == "true" || raw == "false") raw else null
        FKind.STRING -> {
            if (raw.length > 100 || raw.any { it < ' ' }) null
            else quoteJson(raw)
        }
        }
    }

    // ================= Pemeriksaan edit (peringatan + pesan gagal) ====

    /**
     * Satu masalah pada satu edit entri: [rangeText] terisi
     * (mis. "0–100") bila masalahnya murni nilai di luar rentang
     * sah game; null bila masalahnya struktural (tidak terurai,
     * kunci tidak dikenal, dsb.).
     */
    data class EditIssue(
        val key: String,
        val value: String,
        val rangeText: String?,
        val reason: String,
    )

    private fun fmtNum(v: Double): String {
        val s = if (v == Math.floor(v) && Math.abs(v) < 9.0e15) {
            v.toLong().toString()
        } else {
            v.toString()
        }
        // Ribuan bergaya Indonesia: 2147483647 -> 2.147.483.647.
        val neg = s.startsWith("-")
        val body = if (neg) s.substring(1) else s
        val intPart = body.substringBefore('.')
        val fracPart = body.substringAfter('.', "")
        if (intPart.length <= 3 || !intPart.all { it.isDigit() }) return s
        val grouped = intPart.reversed().chunked(3).joinToString(".")
            .reversed()
        return (if (neg) "-" else "") + grouped +
            if (fracPart.isNotEmpty()) ",$fracPart" else ""
    }

    /** Teks rentang sah game untuk kunci entri (null bila field
     * tidak punya rentang angka: bool/string/tak dikenal). */
    fun rangeTextFor(key: String): String? {
        val f = LIFE_FIELDS[key] ?: PREF_FIELDS[key]
        if (f != null) {
            return when (f.kind) {
                FKind.INT, FKind.DOUBLE ->
                    fmtNum(f.min) + "–" + fmtNum(f.max)
                FKind.LONG -> "0 atau lebih"
                else -> null
            }
        }
        return when {
            key == "os/pendingAmount" -> "0–2.147.483.647"
            key.startsWith("os/rokok/") -> "0–2.147.483.647"
            key.startsWith("os/item/") -> "0–2.147.483.647"
            else -> null
        }
    }

    /** Periksa satu edit; null bila lolos pada mode yang diminta. */
    private fun checkOneEdit(
        key: String, raw: String, lenientRanges: Boolean,
    ): EditIssue? {
        fun rangeIssue(): EditIssue = EditIssue(
            key, raw, rangeTextFor(key),
            "di luar rentang sah game",
        )
        fun parseIssue(what: String): EditIssue = EditIssue(
            key, raw, null, what,
        )
        return when {
            key == "os/pendingAmount" -> {
                val v = raw.trim().toLongOrNull()
                    ?: return parseIssue("harus angka bulat")
                if (!lenientRanges && (v < 0 || v > Int.MAX_VALUE)) {
                    rangeIssue()
                } else {
                    null
                }
            }
            key.startsWith("os/pref/") -> {
                val f = PREF_FIELDS[key]
                    ?: return parseIssue("kunci preferensi tidak dikenal")
                if (typedToken(f, raw) != null) null
                else if (typedToken(f, raw, lenientRanges = true) != null
                ) {
                    // push96: lolos hanya mode longgar —
                    // mode ketat = pelanggaran rentang;
                    // mode longgar = bukan masalah sama
                    // sekali (dulu salah label di sini).
                    if (lenientRanges) null else rangeIssue()
                } else {
                    parseIssue("nilai tidak sah untuk field ini")
                }
            }
            key.startsWith("os/rokok/") -> {
                val idx = key.removePrefix("os/rokok/").toIntOrNull()
                    ?: return parseIssue("indeks rokok tidak sah")
                if (idx < 0) return parseIssue("indeks rokok tidak sah")
                val v = raw.trim().toLongOrNull()
                    ?: return parseIssue("harus angka bulat")
                if (!lenientRanges && (v < 0 || v > Int.MAX_VALUE)) {
                    rangeIssue()
                } else {
                    null
                }
            }
            key.startsWith("os/item/") -> {
                val v = raw.trim().toLongOrNull()
                    ?: return parseIssue("harus angka bulat")
                if (!lenientRanges && (v < 0 || v > Int.MAX_VALUE)) {
                    rangeIssue()
                } else {
                    null
                }
            }
            else -> {
                val f = LIFE_FIELDS[key]
                    ?: return parseIssue("kunci entri tidak dikenal")
                if (f.kind == FKind.LONG) {
                    // Penghitung kumulatif: negatif = pelanggaran
                    // rentang ("0 atau lebih"), bukan gagal urai.
                    val v = raw.trim().toLongOrNull()
                        ?: return parseIssue("harus angka bulat")
                    return if (v < 0 && !lenientRanges) rangeIssue() else null
                }
                if (typedToken(f, raw) != null) null
                else if (typedToken(f, raw, lenientRanges = true) != null
                ) {
                    // push96: sama seperti cabang os/pref —
                    // lolos longgar bukan masalah di mode
                    // longgar; pelanggaran rentang di mode
                    // ketat (perbaikan label diagnosis
                    // v1.69.0 butir b).
                    if (lenientRanges) null else rangeIssue()
                } else {
                    parseIssue(
                        when (f.kind) {
                            FKind.INT, FKind.LONG -> "harus angka bulat"
                            FKind.DOUBLE -> "harus angka"
                            FKind.BOOL -> "harus true atau false"
                            FKind.STRING ->
                                "teks tidak sah (maks 100 karakter, tanpa karakter kontrol)"
                        },
                    )
                }
            }
        }
    }

    /**
     * Semua masalah pada [edits] (urutan peta dipertahankan —
     * masalah pertama = entri pertama yang gagal). Mode ketat
     * (default) melaporkan pelanggaran rentang juga; mode
     * longgar hanya melaporkan masalah struktural.
     */
    fun checkEdits(
        edits: Map<String, String>,
        lenientRanges: Boolean = false,
    ): List<EditIssue> {
        val out = ArrayList<EditIssue>()
        for ((key, raw) in edits) {
            val issue = checkOneEdit(key, raw, lenientRanges)
            if (issue != null) out.add(issue)
        }
        return out
    }

    /** Hanya pelanggaran rentang pada [edits] (untuk dialog
     * peringatan keras edit manual bebas). */
    fun rangeViolations(edits: Map<String, String>): List<EditIssue> =
        checkEdits(edits).filter { it.rangeText != null }

    /**
     * Uraian masalah pertama untuk pesan gagal simpan:
     * menyebut entri (label + kunci), nilai yang diketik, dan
     * rentang sahnya bila masalahnya rentang. Null bila tidak
     * ada masalah yang bisa diuraikan di tingkat entri.
     */
    fun describeFirstIssue(
        edits: Map<String, String>,
        lenientRanges: Boolean = false,
    ): String? {
        val issue = checkEdits(edits, lenientRanges).firstOrNull()
            ?: return null
        val label = KeyLabels.labelFor(issue.key)
        val name = if (label != null) "$label (${issue.key})" else issue.key
        return if (issue.rangeText != null) {
            "entri $name = ${issue.value} di luar rentang sah " +
                issue.rangeText
        } else {
            "entri $name = ${issue.value} — ${issue.reason}"
        }
    }

    private fun nowTicks(): Long =
        (System.currentTimeMillis() + 62135596800000L) * 10000L

    /** Naikkan lifeRevision + progressRevision bersama ke ticks
     * saat ini (monoton: tidak pernah mundur). */
    private fun bumpPair(profile: String): String? {
        val oldLife = intAt(profile, listOf("lifeRevision")) ?: return null
        val oldProg = intAt(profile, listOf("progressRevision"))
            ?: return null
        val rev = maxOf(nowTicks(), oldLife + 1, oldProg + 1)
        var out = setPath(profile, listOf("lifeRevision"), rev.toString())
            ?: return null
        out = setPath(out, listOf("progressRevision"), rev.toString())
            ?: return null
        return out
    }

    private fun bumpOne(profile: String, key: String): String? {
        val old = intAt(profile, listOf(key)) ?: return null
        val rev = maxOf(nowTicks(), old + 1)
        return setPath(profile, listOf(key), rev.toString())
    }

    private fun findItemElement(life: String, id: String): Span? {
        val arr = pathSpan(life, listOf("inventory", "items")) ?: return null
        for (el in arrayElements(life, arr)) {
            val idS = memberSpan(life, el, "id") ?: continue
            if (decodeString(life, idS) == id) return el
        }
        return null
    }

    private fun setItemQuantity(
        life: String, id: String, token: String,
    ): String? {
        val el = findItemElement(life, id) ?: return null
        val q = memberSpan(life, el, "quantity") ?: return null
        return life.substring(0, q.start) + token + life.substring(q.end)
    }

    private fun appendItem(life: String, id: String): String? {
        val arr = pathSpan(life, listOf("inventory", "items")) ?: return null
        val entry = "{\"id\":" + quoteJson(id) +
            ",\"name\":" + quoteJson(itemDisplayName(id)) +
            ",\"category\":" + quoteJson(itemCategory(id)) +
            ",\"description\":\"\",\"quantity\":1,\"equipped\":false}"
        val elements = arrayElements(life, arr)
        return if (elements.isEmpty()) {
            life.substring(0, arr.start + 1) + entry +
                life.substring(arr.end - 1)
        } else {
            life.substring(0, arr.end - 1) + "," + entry +
                life.substring(arr.end - 1)
        }
    }

    private fun setStick(life: String, idx: Int, token: String): String? {
        val arr = pathSpan(life, listOf("cigarettes", "sticks"))
            ?: return null
        val elements = arrayElements(life, arr)
        if (idx < 0 || idx >= elements.size) return null
        val el = elements[idx]
        return life.substring(0, el.start) + token + life.substring(el.end)
    }

    private val DEBT_PATHS: List<List<String>> = listOf(
        listOf("warteg", "debt"), listOf("padang", "debt"),
        listOf("residentialWarteg", "debt"),
        listOf("highwayWarteg", "debt"), listOf("ngojekWarteg", "debt"),
        listOf("kelontong", "debt"), listOf("fuelCredit", "debt"),
        listOf("workshop", "debt"), listOf("phoneDebt"), listOf("debt"),
    )

    private fun applyOp(life: String, op: Op): String? {
        return when (op) {
        Op.ZeroDebts -> {
            var out = life
            for (p in DEBT_PATHS) {
                out = setPath(out, p, "0") ?: return null
            }
            out
        }
        Op.PinjolSettled -> {
            var out = setPath(life, listOf("pinjol", "stage"), "7")
                ?: return null
            out = setPath(out, listOf("pinjol", "installmentsPaid"), "4")
                ?: return null
            out = setPath(out, listOf("pinjol", "feeDays"), "0")
                ?: return null
            out
        }
        Op.ClearPolice -> {
            var out = life
            for (k in listOf("caughtPickpocket",
                "policeEncounterResolved", "policeFightReportPending",
                "policeRentalReportPending", "policeSentenceAfterDuel")
            ) {
                out = setPath(out, listOf(k), "false") ?: return null
            }
            for (k in listOf("policeReleaseAt", "policeReturnAt",
                "debtCollectorReturnAt")
            ) {
                out = setPath(out, listOf(k), "0") ?: return null
            }
            out
        }
        Op.ExtendBacan -> {
            val gs = numAt(life, listOf("gameSeconds")) ?: return null
            var out = life
            if (findItemElement(out, BACAN_ID) == null) {
                out = appendItem(out, BACAN_ID) ?: return null
            }
            out = setPath(out, listOf("batuBacanExpiresAt"),
                formatDouble(gs + 86400.0, dotZero = true)) ?: return null
            out
        }
        is Op.AddItem -> {
            if (op.itemId !in ITEM_CATALOG) return null
            val el = findItemElement(life, op.itemId)
            if (el == null) {
                appendItem(life, op.itemId)
            } else {
                val q = memberSpan(life, el, "quantity") ?: return null
                val cur = life.substring(q.start, q.end).toLongOrNull()
                    ?: return null
                if (cur >= Int.MAX_VALUE) return null
                setItemQuantity(life, op.itemId, (cur + 1).toString())
            }
        }
        }
    }

    /**
     * Bangun ulang byte save dari [doc] + edit entri + [ops].
     * Null = ada edit/op tidak sah atau hasil gagal validasi
     * semantik game (gagal-aman; pemanggil membatalkan simpan).
     * Tanpa edit/op: byte asli diteruskan apa adanya.
     *
     * [lenientRanges] (push94, edit manual bebas): pemeriksaan
     * rentang pada edit entri DAN pada validasi hasil akhir
     * dilewati; pemeriksaan struktural (keberadaan field, tipe
     * token, bentuk objek/array) tetap fail-closed. Operasi
     * tombol tidak pernah memakai mode ini.
     */
    fun build(
        doc: Doc,
        edits: Map<String, String>,
        ops: List<Op>,
        lenientRanges: Boolean = false,
    ): ByteArray? {
        if (edits.isEmpty() && ops.isEmpty()) return doc.originalBytes
        return when (doc.kind) {
            Kind.DEATH_HISTORY -> null
            Kind.CASH_AID -> buildCashAid(doc, edits, ops, lenientRanges)
            Kind.PROFILE -> buildProfile(doc, edits, ops, lenientRanges)
        }
    }

    private fun buildCashAid(
        doc: Doc, edits: Map<String, String>, ops: List<Op>,
        lenientRanges: Boolean = false,
    ): ByteArray? {
        if (ops.isNotEmpty()) return null
        var text = doc.profileText
        for ((key, raw) in edits) {
            if (key != "os/pendingAmount") return null
            val tok = raw.trim().toLongOrNull() ?: return null
            if (!lenientRanges && (tok < 0 || tok > Int.MAX_VALUE)) {
                return null
            }
            text = setPath(text, listOf("amount"), tok.toString())
                ?: return null
        }
        if (intAt(text, listOf("amount")) == null) return null
        return encode(doc, text)
    }

    private fun buildProfile(
        doc: Doc, edits: Map<String, String>, ops: List<Op>,
        lenientRanges: Boolean = false,
    ): ByteArray? {
        var life = doc.lifeText
        var profile = doc.profileText
        var lifeTouched = false
        var prefTouched = false
        var pendingTouched = false
        for ((key, raw) in edits) {
            when {
                key == "os/pendingAmount" -> {
                    val tok = raw.trim().toLongOrNull() ?: return null
                    if (!lenientRanges &&
                        (tok < 0 || tok > Int.MAX_VALUE)
                    ) return null
                    profile = setPath(profile, listOf("pendingAmount"),
                        tok.toString()) ?: return null
                    pendingTouched = true
                }
                key.startsWith("os/pref/") -> {
                    val f = PREF_FIELDS[key] ?: return null
                    val tok = typedToken(f, raw, lenientRanges)
                        ?: return null
                    profile = setPath(profile, f.path, tok) ?: return null
                    prefTouched = true
                }
                key.startsWith("os/rokok/") -> {
                    val idx = key.removePrefix("os/rokok/").toIntOrNull()
                        ?: return null
                    val v = raw.trim().toLongOrNull() ?: return null
                    if (!lenientRanges &&
                        (v < 0 || v > Int.MAX_VALUE)
                    ) return null
                    life = setStick(life, idx, v.toString()) ?: return null
                    lifeTouched = true
                }
                key.startsWith("os/item/") -> {
                    val id = key.removePrefix("os/item/")
                    val v = raw.trim().toLongOrNull() ?: return null
                    if (!lenientRanges &&
                        (v < 0 || v > Int.MAX_VALUE)
                    ) return null
                    life = setItemQuantity(life, id, v.toString())
                        ?: return null
                    lifeTouched = true
                }
                else -> {
                    val f = LIFE_FIELDS[key] ?: return null
                    val tok = typedToken(f, raw, lenientRanges)
                        ?: return null
                    life = setPath(life, f.path, tok) ?: return null
                    lifeTouched = true
                }
            }
        }
        for (op in ops) {
            life = applyOp(life, op) ?: return null
            lifeTouched = true
        }
        if (!validateLife(life, checkRanges = !lenientRanges)) return null
        if (lifeTouched) {
            profile = setPath(profile, listOf("life"), quoteJson(life))
                ?: return null
            profile = bumpPair(profile) ?: return null
        }
        if (prefTouched) {
            profile = bumpOne(profile, "preferencesRevision") ?: return null
        }
        if (pendingTouched && !lifeTouched) {
            profile = bumpOne(profile, "progressRevision") ?: return null
        }
        if (!validateProfile(profile, life, checkRanges = !lenientRanges)) {
            return null
        }
        return encode(doc, profile)
    }
}
