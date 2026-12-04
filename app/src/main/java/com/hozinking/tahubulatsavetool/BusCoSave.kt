package com.hozinking.tahubulatsavetool

/**
 * Bus Company Manager (com.idbsstudio.busmanager) —
 * berkas busco_save.json / busco_save_v11_backup.json.
 *
 * Format: model BusCoSave
 * (Version=4) dibaca/ditulis game lewat JsonUtility —
 * JSON POLOS, tanpa enkripsi, tanpa segel. Load
 * game TIDAK memanggil cek konsistensi ledger, dan
 * save asli sendiri membuktikan field "cash" di
 * entri ledger adalah delta bertanda (bukan saldo
 * berjalan terhadap cash utama) — jadi build di
 * sini SENGAJA tidak menyentuh ledger sama sekali.
 *
 * Penulisan memakai PENGGANTIAN TOKEN BEDAH atas teks
 * asli (pola yang sama dengan jurnal EC2): serialisasi
 * ulang penuh terbukti mengubah digit terakhir float32
 * (serializer Unity menulis 3.4000000953674318, parser
 * umum menulis...316) — dengan bedah token, berkas
 * tanpa edit byte-identik menurut konstruksi, dan edit
 * hanya mengubah token field yang disentuh. Angka
 * float ditulis ulang lewat Float.toString (semantik
 * float32 game: minute/reputation adalah Single).
 */
object BusCoSave {

    /** Nama berkas yang didukung (utama + backup game). */
    val FILE_NAMES: Set<String> = setOf("busco_save.json", "busco_save_v11_backup.json")

    /** Cash maksimal tombol satu sentuh (aman di long). */
    const val CASH_MAX: Long = 999_999_999_999L

    /** Batas panjang nama perusahaan pada mode ketat (aturan wajar editor). */
    const val COMPANY_NAME_MAX: Int = 80

    /** Reputasi maksimal: skala game terbukti 0..5 ("Reputation {0}/5"). */
    const val REPUTATION_MAX: Float = 5.0f

    fun isBusCoFile(name: String): Boolean = name in FILE_NAMES

    /** Dokumen tervalidasi: teks asli + token mentah per field bernama. */
    class Doc(
        val text: String,
        val tokens: Map<String, String>,
        val busCount: Int,
        val staffCount: Int,
    )

    private val LONG_KEYS = listOf("cash", "openingCash")
    private val FLOAT_KEYS = listOf("minute", "reputation")
    private const val INT_KEY = "garageLevel"
    private const val STRING_KEY = "companyName"
    val EDITABLE_KEYS: List<String> =
        listOf("cash", "reputation", "garageLevel", "companyName", "minute", "openingCash")

    /**
     * Parse ketat (fail-closed): objek JSON dengan
     * version == 4 dan semua field bernama hadir dengan
     * tipe token yang benar. Selain itu -> null.
     */
    fun parse(text: String): Doc? {
        val t = text.trim()
        if (!t.startsWith("{") || !t.endsWith("}")) return null
        val tokens = HashMap<String, String>()
        val version = topToken(text, "version") ?: return null
        if (version != "4") return null
        for (k in LONG_KEYS) {
            val tok = topToken(text, k) ?: return null
            if (tok.toLongOrNull() == null) return null
            tokens[k] = tok
        }
        for (k in FLOAT_KEYS) {
            val tok = topToken(text, k) ?: return null
            if (tok.toFloatOrNull() == null) return null
            tokens[k] = tok
        }
        val gi = topToken(text, INT_KEY) ?: return null
        if (gi.toIntOrNull() == null) return null
        tokens[INT_KEY] = gi
        val cn = topToken(text, STRING_KEY) ?: return null
        if (unescapeJsonString(cn) == null) return null
        tokens[STRING_KEY] = cn
        val buses = countArrayElements(text, "buses") ?: return null
        val staff = countArrayElements(text, "staff") ?: return null
        return Doc(text, tokens, buses, staff)
    }

    /**
     * Rakit ulang: terapkan edit (key -> teks nilai
     * tampilan editor) sebagai token baru. Nilai float
     * dinormalkan lewat Float (semantik float32), long/
     * int lewat parse ketat; nilai tidak valid -> null
     * (fail-closed, berkas tidak disentuh). Ledger dan
     * semua field lain dipertahankan verbatim.
     */
    fun build(
        doc: Doc, edits: Map<String, String>,
        lenientRanges: Boolean = false,
    ): String? {
        var out = doc.text
        for ((key, raw) in edits) {
            val token: String = when (key) {
                in LONG_KEYS -> raw.trim().toLongOrNull()?.toString() ?: return null
                in FLOAT_KEYS -> raw.trim().toFloatOrNull()?.toString() ?: return null
                INT_KEY -> raw.trim().toIntOrNull()?.toString() ?: return null
                STRING_KEY -> {
                    val s = raw.trim()
                    // push96: batas 80 karakter adalah
                    // aturan wajar, bukan batas format
                    // (string JSON sah sepanjang apa pun)
                    // — mode longgar menulis apa adanya.
                    if (!lenientRanges && s.length > COMPANY_NAME_MAX) {
                        return null
                    }
                    jsonEscape(s)
                }
                else -> return null
            }
            out = setTopToken(out, key, token) ?: return null
        }
        // Verifikasi diri: hasil harus lolos parse ketat
        // yang sama sebelum boleh ditulis.
        if (parse(out) == null) return null
        return out
    }

    /**
     * Pelanggaran NILAI murni pada edit manual (push96,
     * edit manual bebas global): saat ini hanya batas
     * panjang nama perusahaan. Nilai bukan angka adalah
     * struktural (build menolak), bukan pelanggaran.
     */
    fun manualEditIssues(
        edits: Map<String, String>,
    ): List<ManualEditIssue> {
        val out = ArrayList<ManualEditIssue>()
        val name = edits[STRING_KEY]
        if (name != null && name.trim().length > COMPANY_NAME_MAX) {
            out += ManualEditIssue(
                "busco/$STRING_KEY", "Nama Perusahaan", name.trim(),
                "wajarnya maks $COMPANY_NAME_MAX karakter",
            )
        }
        return out
    }

    /** Nilai tampilan awal entri (float -> bentuk Float.toString). */
    fun displayValue(doc: Doc, key: String): String {
        val tok = doc.tokens[key] ?: return ""
        return when (key) {
            in FLOAT_KEYS -> tok.toFloatOrNull()?.toString() ?: tok
            STRING_KEY -> unescapeJsonString(tok) ?: tok
            else -> tok
        }
    }

    // ---------- Mesin span JSON (port dari gerbang Python) ----------

    /** Token nilai top-level untuk [key], atau null. */
    fun topToken(text: String, key: String): String? {
        val span = topValueSpan(text, key) ?: return null
        return text.substring(span.first, span.second)
    }

    /** Ganti token nilai top-level; null bila key tak ditemukan. */
    fun setTopToken(text: String, key: String, newToken: String): String? {
        val span = topValueSpan(text, key) ?: return null
        return text.substring(0, span.first) + newToken + text.substring(span.second)
    }

    /** Jumlah elemen array top-level [key] (objek/primitif), null bila bukan array. */
    fun countArrayElements(text: String, key: String): Int? {
        val span = topValueSpan(text, key) ?: return null
        val tok = text.substring(span.first, span.second).trim()
        if (!tok.startsWith("[") || !tok.endsWith("]")) return null
        var depth = 0
        var inStr = false
        var esc = false
        var count = 0
        var hasContent = false
        var i = 1
        val end = tok.length - 1
        while (i < end) {
            val c = tok[i]
            if (inStr) {
                if (esc) esc = false
                else if (c == '\\') esc = true
                else if (c == '"') inStr = false
                i++
                continue
            }
            when (c) {
                '"' -> { inStr = true; if (depth == 0) hasContent = true }
                '{', '[' -> { if (depth == 0) hasContent = true; depth++ }
                '}', ']' -> depth--
                ',' -> if (depth == 0) count++
                else -> if (depth == 0 && !c.isWhitespace()) hasContent = true
            }
            i++
        }
        if (!hasContent) return 0
        return count + 1
    }

    /** Span [start, end) token nilai untuk key top-level. */
    private fun topValueSpan(text: String, key: String): Pair<Int, Int>? {
        var depth = 0
        var inStr = false
        var esc = false
        var i = 0
        val n = text.length
        while (i < n) {
            val c = text[i]
            if (inStr) {
                if (esc) esc = false
                else if (c == '\\') esc = true
                else if (c == '"') inStr = false
                i++
                continue
            }
            if (c == '"') {
                // Kandidat string: ekstrak isinya.
                var j = i + 1
                val sb = StringBuilder()
                var closed = false
                while (j < n) {
                    val cj = text[j]
                    if (cj == '\\' && j + 1 < n) {
                        sb.append(cj); sb.append(text[j + 1]); j += 2; continue
                    }
                    if (cj == '"') { closed = true; break }
                    sb.append(cj); j++
                }
                if (!closed) return null
                var k = j + 1
                while (k < n && text[k].isWhitespace()) k++
                if (depth == 1 && k < n && text[k] == ':') {
                    val name = unescapeJsonString("\"" + sb.toString() + "\"")
                    if (name == key) {
                        var v = k + 1
                        while (v < n && text[v].isWhitespace()) v++
                        val vend = scanValueEnd(text, v)
                        if (vend < 0) return null
                        return Pair(v, vend)
                    }
                }
                i = j + 1
                continue
            }
            if (c == '{' || c == '[') depth++
            else if (c == '}' || c == ']') depth--
            i++
        }
        return null
    }

    /** Indeks akhir token nilai JSON yang mulai di [start]. */
    private fun scanValueEnd(text: String, start: Int): Int {
        if (start >= text.length) return -1
        val c = text[start]
        if (c == '"') {
            var j = start + 1
            while (j < text.length) {
                if (text[j] == '\\') { j += 2; continue }
                if (text[j] == '"') return j + 1
                j++
            }
            return -1
        }
        if (c == '{' || c == '[') {
            var depth = 0
            var inStr = false
            var esc = false
            var i = start
            while (i < text.length) {
                val ch = text[i]
                if (inStr) {
                    if (esc) esc = false
                    else if (ch == '\\') esc = true
                    else if (ch == '"') inStr = false
                } else if (ch == '"') inStr = true
                else if (ch == '{' || ch == '[') depth++
                else if (ch == '}' || ch == ']') {
                    depth--
                    if (depth == 0) return i + 1
                }
                i++
            }
            return -1
        }
        var j = start
        while (j < text.length && text[j] !in ",}] \t\r\n") j++
        return j
    }

    /** Escape string menjadi token JSON (UTF-8 mentah selain kontrol). */
    fun jsonEscape(s: String): String {
        val sb = StringBuilder()
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch < ' ') sb.append("\\u%04x".format(ch.code)) else sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    /** Isi string dari token JSON berpetik; null bila bukan token string sah. */
    fun unescapeJsonString(token: String): String? {
        val t = token.trim()
        if (t.length < 2 || t.first() != '"' || t.last() != '"') return null
        val sb = StringBuilder()
        var i = 1
        val end = t.length - 1
        while (i < end) {
            val c = t[i]
            if (c == '"') return null
            if (c == '\\') {
                if (i + 1 >= end) return null
                when (t[i + 1]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (i + 5 >= end) return null
                        val hex = t.substring(i + 2, i + 6)
                        val code = hex.toIntOrNull(16) ?: return null
                        sb.append(code.toChar())
                        i += 4
                    }
                    else -> return null
                }
                i += 2
                continue
            }
            sb.append(c)
            i++
        }
        return sb.toString()
    }
}
