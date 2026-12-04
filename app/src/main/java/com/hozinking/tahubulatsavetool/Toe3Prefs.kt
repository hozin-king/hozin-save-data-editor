package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream

/**
 * PlayerPrefs XML Truckers of Europe 3 (Wanda Software, v0.9.52) —
 * file `com.WandaSoftware.TruckersofEurope3.v2.playerprefs.xml`.
 * Murni, tanpa Android (bisa di-unit-test di JVM).
 *
 * Format (Android SharedPreferences XML, ditulis game apa adanya):
 * ```
 * <?xml version='1.0' encoding='utf-8' standalone='yes' ?>
 * <map>
 *  <float name="asd200231" value="1.0" />
 *  <string name="dx101111">%7B%22Brand%22%3A%22Scania%22%2C...%7D</string>
 *  <int name="IkKS202d031" value="333" />
 * </map>
 * ```
 * - Nilai `<string>` di-URL-encode gaya Android `Uri.encode` (yang
 *  tidak di-encode: huruf/angka + `-_.!~*'`); nilai lain apa adanya.
 *  Encode ini terverifikasi round-trip 76/76 string dari save asli.
 * - Rebuild memakai baris mentah asli untuk entri yang tidak diedit,
 *  jadi file yang tidak diedit byte-identik.
 * - TIDAK ADA entitas XML (`&amp;` dsb.) di file asli; parser tidak
 *  meng-decode entitas — nama/nilai yang mengandung `&` mentah
 *  ditolak (fail-closed) supaya rebuild tidak pernah merusak file.
 * - Tag `<set>` (string-set, multi-baris) tidak didukung — file yang
 *  mengandungnya ditolak (fail-closed).
 */
object Toe3Prefs {

    /** Satu entri: tag + nama + nilai mentah persis seperti di file. */
    data class Entry(
        val tag: String,
        val name: String,
        /** Teks nilai mentah (string: masih URL-encoded; int/float/long/boolean: teks atribut). */
        val rawValue: String,
        /** Indentasi baris asli (biasanya 4 spasi) — dipakai saat rakit ulang entri yang diedit. */
        val indent: String,
        /** Baris XML asli lengkap (tanpa newline) — dipakai apa adanya bila entri tidak diedit. */
        val rawLine: String,
    ) {
        /** Nilai untuk editor: string di-URL-decode, sisanya apa adanya. */
        val value: String get() = if (tag == "string") urlDecode(rawValue) else rawValue
    }

    /** Dokumen utuh: header + entri + footer, dipertahankan verbatim. */
    data class Document(
        /** Teks sebelum entri pertama (deklarasi XML + `<map>`, termasuk newline). */
        val header: String,
        val entries: List<Entry>,
        /** Teks sesudah entri terakhir (`</map>` + newline akhir bila ada). */
        val footer: String,
    )

    /** Kunci ter-obfuscate yang berhasil di-decode (nama + nilai, mentah). */
    data class Obfuscated(val nameBytes: ByteArray, val valueBytes: ByteArray)

    private val SELF_CLOSE = Regex("""^(\s*)<(int|float|long|boolean) name="([^"]*)" value="([^"]*)" />$""")
    private val PAIR = Regex("""^(\s*)<string name="([^"]*)">(.*)</string>$""")

    /** 16 byte pertama hasil decode nama kunci ter-obfuscate (sama di semua kunci). */
    private val OBFUSCATED_NAME_PREFIX = "8]R0Gwy,=4!wfR02".toByteArray(Charsets.US_ASCII)

    /** True bila teks adalah PlayerPrefs XML (struktur `<map>` + minimal satu entri bertipe). */
    fun isToe3(text: String): Boolean = parse(text) != null

    /**
     * Parse teks file -> Document, atau null bila format tidak dikenali
     * (fail-closed: nama duplikat, baris tak dikenal, entitas XML,
     * tag `<set>`, atau struktur header/footer tidak persis).
     */
    fun parse(text: String): Document? {
        // Guard murah: file biner (DES/AES/RC4) langsung ditolak tanpa split.
        if (!text.startsWith("<?xml")) return null
        if (text.contains('&')) return null
        val lines = text.split('\n')
        if (lines.size < 4) return null
        if (!lines[0].startsWith("<?xml")) return null
        if (lines[1].trim() != "<map>") return null
        // Baris terakhir kosong (newline akhir) atau langsung `</map>`.
        val lastIdx = if (lines.last().isEmpty()) lines.size - 2 else lines.size - 1
        if (lastIdx < 2 || lines[lastIdx].trim() != "</map>") return null
        val header = lines[0] + "\n" + lines[1] + "\n"
        val footer = "</map>" + if (lines.last().isEmpty()) "\n" else ""
        val entries = ArrayList<Entry>()
        val seen = HashSet<String>()
        for (i in 2..lastIdx - 1) {
            val line = lines[i]
            if (line.isBlank()) return null
            // `<string>` hanya bentuk pasangan; int/float/long/boolean
            // hanya self-closing — bentuk lain ditolak (fail-closed).
            val self = SELF_CLOSE.matchEntire(line)
            if (self != null) {
                val name = self.groupValues[3]
                if (!seen.add(name)) return null
                entries.add(Entry(self.groupValues[2], name, self.groupValues[4], self.groupValues[1], line))
                continue
            }
            val pair = PAIR.matchEntire(line) ?: return null
            val name = pair.groupValues[2]
            if (!seen.add(name)) return null
            entries.add(Entry("string", name, pair.groupValues[3], pair.groupValues[1], line))
        }
        if (entries.isEmpty()) return null
        return Document(header, entries, footer)
    }

    /** Rakit ulang dokumen dari nilai editor (decoded untuk string). */
    fun build(doc: Document, values: List<String>): String? {
        if (values.size != doc.entries.size) return null
        val sb = StringBuilder()
        sb.append(doc.header)
        for ((i, e) in doc.entries.withIndex()) {
            sb.append(entryLine(e, values[i]))
            sb.append('\n')
        }
        sb.append(doc.footer)
        return sb.toString()
    }

    /** Rakit ulang tanpa edit (nilai asli) — harus byte-identik dengan file sumber. */
    fun build(doc: Document): String {
        val sb = StringBuilder()
        sb.append(doc.header)
        for (e in doc.entries) {
            sb.append(e.rawLine)
            sb.append('\n')
        }
        sb.append(doc.footer)
        return sb.toString()
    }

    /** Satu baris XML untuk entri dengan nilai editor [value] (decoded untuk string). */
    fun entryLine(e: Entry, value: String): String {
        return if (e.tag == "string") {
            "${e.indent}<string name=\"${e.name}\">${urlEncode(value)}</string>"
        } else {
            "${e.indent}<${e.tag} name=\"${e.name}\" value=\"$value\" />"
        }
    }

    /** Percent-decode UTF-8 gaya URL (tanda `%` yang bukan `%XX` valid dibiarkan apa adanya). */
    fun urlDecode(s: String): String {
        if (!s.contains('%')) return s
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '%' && i + 2 < s.length) {
                val h1 = s[i + 1].digitToIntOrNull(16)
                val h2 = s[i + 2].digitToIntOrNull(16)
                if (h1 != null && h2 != null) {
                    out.write((h1 shl 4) or h2)
                    i += 3
                    continue
                }
            }
            val cp = s.codePointAt(i)
            out.write(String(Character.toChars(cp)).toByteArray(Charsets.UTF_8))
            i += Character.charCount(cp)
        }
        return String(out.toByteArray(), Charsets.UTF_8)
    }

    /**
     * Percent-encode gaya Android `Uri.encode`: yang tidak di-encode
     * hanya huruf/angka + `-_.!~*'`; sisanya `%XX` (hex besar) dari
     * byte UTF-8. Terverifikasi round-trip 76/76 string save asli.
     */
    fun urlEncode(s: String): String {
        val hex = "0123456789ABCDEF"
        val sb = StringBuilder()
        for (b in s.toByteArray(Charsets.UTF_8)) {
            val c = b.toInt() and 0xFF
            val ch = c.toChar()
            if (ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' ||
                ch == '-' || ch == '_' || ch == '.' || ch == '!' ||
                ch == '~' || ch == '*' || ch == '\'' || ch == '(' || ch == ')'
            ) {
                sb.append(ch)
            } else {
                sb.append('%').append(hex[c shr 4]).append(hex[c and 0xF])
            }
        }
        return sb.toString()
    }

    /**
     * Decode kunci ter-obfuscate (nama + nilai Base64 setelah
     * URL-decode). Berhasil hanya bila nama ter-decode 32 byte dan
     * 16 byte pertamanya sama dengan semua kunci lain
     * (`8]R0Gwy,=4!wfR02`) — bila tidak, null (bukan kunci obfuscate
     * yang dikenal; arti tetap tidak diketahui, jangan ditebak).
     */
    fun decodeObfuscated(entry: Entry): Obfuscated? {
        val nameBytes = base64Decode(urlDecode(entry.name)) ?: return null
        if (nameBytes.size != 32) return null
        if (!nameBytes.copyOfRange(0, 16).contentEquals(OBFUSCATED_NAME_PREFIX)) return null
        val valueBytes = base64Decode(urlDecode(entry.rawValue)) ?: return null
        return Obfuscated(nameBytes, valueBytes)
    }

    /** True bila kunci ini kunci ter-obfuscate (lihat [decodeObfuscated]). */
    fun isObfuscated(entry: Entry): Boolean = decodeObfuscated(entry) != null

    /**
     * True bila kunci ini TIDAK BOLEH diedit: kunci multiplayer/sesi
     * (`MultiPlayer-*`, `MP_*`, `mpChat*`, `unity.*`) saja. Kunci
     * ter-obfuscate sejak v1.8.1 BISA diedit sebagai nilai mentah
     * (perintah user 27 Nov 2026 — arti tetap tidak diketahui, jangan
     * ditebak). Flag `tampered`/signer bersarang di dalam
     * `MultiPlayer-RecentPlays` (terkunci sebagai `MultiPlayer-*`).
     */
    fun isReadOnly(entry: Entry): Boolean {
        val n = entry.name
        return n.startsWith("MultiPlayer-") || n.startsWith("MP_") ||
            n.startsWith("mpChat") || n.startsWith("unity.")
    }

    /** Catatan untuk detail view: kunci ter-obfuscate / terkunci (null bila bisa diedit biasa). */
    fun noteFor(entry: Entry): String? {
        val obf = decodeObfuscated(entry)
        if (obf != null) {
            return "Kunci ter-obfuscate (Base64, nama ${obf.nameBytes.size} byte, " +
                "16 byte pertama '8]R0Gwy,=4!wfR02'; nilai ${obf.valueBytes.size} byte). " +
                "Arti belum diketahui — bisa diedit sebagai nilai mentah."
        }
        if (isReadOnly(entry)) {
            return "Kunci multiplayer/sesi — tidak bisa diedit (profil disinkron ke server)."
        }
        return null
    }

    /**
     * True bila [text] boleh jadi nilai editor untuk entri [entry]:
     * string PlayerPrefs boleh teks apa saja (nilai Base64 kunci
     * obfuscate dsb. — di-encode ulang saat rebuild), sedangkan
     * int/float/long/boolean harus nilai JSON yang valid.
     */
    fun isValidEditedValue(entry: Entry, text: String): Boolean {
        return if (entry.tag == "string") true else SaveEntry.isValidJsonValue(text)
    }

    /** Decode Base64 standar + URL-safe (tanpa spasi), atau null bila bukan Base64 valid. */
    fun base64Decode(text: String): ByteArray? {
        val s = text.trim()
        if (s.isEmpty() || s.length % 4 != 0) return null
        val out = ByteArray(s.length / 4 * 3)
        var o = 0
        var i = 0
        while (i < s.length) {
            var acc = 0
            var pad = 0
            for (j in 0 until 4) {
                val c = s[i + j]
                // Setelah '=' di quantum ini, hanya '=' yang boleh ikut.
                if (pad > 0 && c != '=') return null
                val v = when (c) {
                    in 'A'..'Z' -> c - 'A'
                    in 'a'..'z' -> c - 'a' + 26
                    in '0'..'9' -> c - '0' + 52
                    '+', '-' -> 62
                    '/', '_' -> 63
                    '=' -> {
                        if (j < 2) return null
                        pad++
                        0
                    }
                    else -> return null
                }
                acc = (acc shl 6) or v
            }
            if (pad > 0 && i + 4 < s.length) return null
            out[o++] = ((acc shr 16) and 0xFF).toByte()
            if (pad < 2) out[o++] = ((acc shr 8) and 0xFF).toByte()
            if (pad < 1) out[o++] = (acc and 0xFF).toByte()
            i += 4
        }
        return out.copyOf(o)
    }
}
