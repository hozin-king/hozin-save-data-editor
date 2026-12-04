package com.hozinking.tahubulatsavetool

import java.security.MessageDigest

/**
 * Save Pou (me.pou.app) — SharedPreferences
 * `me.pou.app_preferences.xml`. Murni, tanpa Android
 * (bisa di-unit-test di JVM). Metode (Pou 1.4.139):
 *
 * - TIDAK ADA enkripsi: key `state` = state game utuh
 * sebagai string JSON plaintext; `version` (int, = 4),
 * `revision` (int), `session` = cookie sesi server,
 * `nickname`, plus key pengaturan lain.
 * - Integritas saja: key `check` = MD5 hex (huruf kecil)
 * dari "p@v_" + version + state + session. Untuk
 * version < 3 key-nya bernama `stateCheck` dan yang
 * ditempel string literal "null" (bukan session).
 * Game menolak state bila checksum tidak cocok.
 * - Edit yang aman: edit `state`, lalu `check` dihitung
 * ulang di sini saat rebuild — HANYA bila state memang
 * diedit; edit key lain tidak menyentuh check.
 *
 * Parser XML sendiri (tidak memakai [Toe3Prefs]) karena
 * file SharedPreferences Android memakai entitas XML
 * (&amp; &lt; dsb.) yang ditolak parser Toe3, dan rebuild
 * Pou harus menulis nilai apa adanya (bukan URL-encode).
 * Struktur tetap fail-closed seperti Toe3: header persis,
 * <map>, satu entri per baris, tanpa <set>, tanpa nama
 * duplikat. Baris mentah asli dipertahankan untuk entri
 * yang tidak diedit (byte-identik).
 */
object PouSave {

    /** Satu entri: tag + nama + nilai ter-decode entitas. */
    data class Entry(
        val tag: String,
        val name: String,
        /** Nilai editor: string = teks ter-decode entitas; tag lain = teks atribut value. */
        val value: String,
        val indent: String,
        val rawLine: String,
    )

    data class Document(
        val header: String,
        val entries: List<Entry>,
        val footer: String,
    )

    private val SELF_CLOSE = Regex("""^(\s*)<(int|float|long|boolean) name="([^"]*)" value="([^"]*)" />$""")
    private val PAIR = Regex("""^(\s*)<string name="([^"]*)">(.*)</string>$""")

    /** Parse teks file -> Document, atau null bila bukan struktur SharedPreferences yang dikenal. */
    fun parse(text: String): Document? {
        if (!text.startsWith("<?xml")) return null
        val lines = text.split('\n')
        if (lines.size < 4) return null
        if (!lines[0].startsWith("<?xml")) return null
        if (lines[1].trim() != "<map>") return null
        val lastIdx = if (lines.last().isEmpty()) lines.size - 2 else lines.size - 1
        if (lastIdx < 2 || lines[lastIdx].trim() != "</map>") return null
        val header = lines[0] + "\n" + lines[1] + "\n"
        val footer = "</map>" + if (lines.last().isEmpty()) "\n" else ""
        val entries = ArrayList<Entry>()
        val seen = HashSet<String>()
        for (i in 2..lastIdx - 1) {
            val line = lines[i]
            if (line.isBlank()) return null
            if (line.contains("<set")) return null
            val self = SELF_CLOSE.matchEntire(line)
            if (self != null) {
                val name = xmlUnescape(self.groupValues[3])
                if (!seen.add(name)) return null
                entries.add(
                    Entry(
                        self.groupValues[2], name, xmlUnescape(self.groupValues[4]),
                        self.groupValues[1], line,
                    )
                )
                continue
            }
            val pair = PAIR.matchEntire(line) ?: return null
            val name = xmlUnescape(pair.groupValues[2])
            if (!seen.add(name)) return null
            entries.add(
                Entry("string", name, xmlUnescape(pair.groupValues[3]), pair.groupValues[1], line)
            )
        }
        if (entries.isEmpty()) return null
        return Document(header, entries, footer)
    }

    /** True bila dokumen ini save Pou: ada string `state` + `check`/`stateCheck` + int `version`. */
    fun isPou(doc: Document): Boolean {
        val state = doc.entries.any { it.tag == "string" && it.name == "state" }
        val check = doc.entries.any {
            it.tag == "string" && (it.name == "check" || it.name == "stateCheck")
        }
        val version = doc.entries.any { it.tag == "int" && it.name == "version" }
        return state && check && version
    }

    /** Nama key checksum menurut versi (version < 3 -> stateCheck). */
    fun checkKeyName(doc: Document): String {
        val version = doc.entries.firstOrNull { it.name == "version" }?.value?.trim()?.toIntOrNull() ?: 4
        return if (version < 3) "stateCheck" else "check"
    }

    /** Key yang dikunci: checksum (otomatis), sesi server, versi/revisi (ikut checksum). */
    fun isReadOnly(entry: Entry): Boolean {
        return entry.name == "check" || entry.name == "stateCheck" ||
            entry.name == "session" || entry.name == "version" || entry.name == "revision"
    }

    fun noteFor(entry: Entry): String? {
        return when (entry.name) {
            "state" -> "State game Pou (JSON plaintext). Checksum MD5 dihitung ulang otomatis saat simpan."
            "check", "stateCheck" -> "Checksum MD5 state — dihitung ulang otomatis, tidak bisa diedit."
            "session" -> "Cookie sesi server — tidak bisa diedit."
            "version", "revision" -> "Ikut menentukan checksum — tidak bisa diedit."
            else -> null
        }
    }

    /** Validasi teks edit: string bebas; tag angka harus angka JSON valid. */
    fun isValidEditedValue(entry: Entry, text: String): Boolean {
        return if (entry.tag == "string") true else SaveEntry.isValidJsonValue(text)
    }

    /** MD5 hex huruf kecil dari rumus checksum Pou. */
    fun computeCheck(version: Int, state: String, session: String?): String {
        val tail = if (version < 3) "null" else (session ?: "")
        val input = "p@v_" + version + state + tail
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder()
        for (b in digest) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    /** Rakit ulang tanpa edit — byte-identik dengan sumber (baris mentah). */
    fun buildRaw(doc: Document): String {
        val sb = StringBuilder()
        sb.append(doc.header)
        for (e in doc.entries) {
            sb.append(e.rawLine)
            sb.append('\n')
        }
        sb.append(doc.footer)
        return sb.toString()
    }

    /**
 * Rakit ulang dari teks editor per indeks ([edited] null =
 * tidak diedit). Bila `state` diedit, nilai `check` /
 * `stateCheck` dihitung ulang dari state baru (memakai
 * version + session dokumen); selain itu check dibiarkan.
 */
    fun build(doc: Document, edited: List<String?>): String? {
        if (edited.size != doc.entries.size) return null
        val values = doc.entries.mapIndexed { i, e -> edited[i] ?: e.value }.toMutableList()
        val stateIdx = doc.entries.indexOfFirst { it.tag == "string" && it.name == "state" }
        if (stateIdx >= 0 && edited[stateIdx] != null) {
            val version = doc.entries.firstOrNull { it.name == "version" }
                ?.value?.trim()?.toIntOrNull() ?: 4
            val session = doc.entries.firstOrNull { it.name == "session" }?.value
            val checkName = checkKeyName(doc)
            val checkIdx = doc.entries.indexOfFirst { it.tag == "string" && it.name == checkName }
            if (checkIdx >= 0) {
                values[checkIdx] = computeCheck(version, values[stateIdx], session)
            }
        }
        val sb = StringBuilder()
        sb.append(doc.header)
        for ((i, e) in doc.entries.withIndex()) {
            if (edited[i] == null && values[i] == e.value) {
                sb.append(e.rawLine)
            } else {
                sb.append(editedLine(e, values[i]))
            }
            sb.append('\n')
        }
        sb.append(doc.footer)
        return sb.toString()
    }

    private fun editedLine(e: Entry, value: String): String {
        return if (e.tag == "string") {
            "${e.indent}<string name=\"${xmlEscapeAttr(e.name)}\">${xmlEscapeText(value)}</string>"
        } else {
            "${e.indent}<${e.tag} name=\"${xmlEscapeAttr(e.name)}\" value=\"${xmlEscapeAttr(value)}\" />"
        }
    }

    /** Escape teks elemen XML (& < >). */
    fun xmlEscapeText(s: String): String {
        val sb = StringBuilder()
        for (c in s) {
            when (c) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Escape nilai atribut XML (& < > " '). */
    fun xmlEscapeAttr(s: String): String {
        val sb = StringBuilder()
        for (c in s) {
            when (c) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Decode entitas XML bernama + numerik (&#NN; / &#xNN). */
    fun xmlUnescape(s: String): String {
        if (!s.contains('&')) return s
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '&') {
                val semi = s.indexOf(';', i)
                if (semi > i && semi - i <= 10) {
                    val ent = s.substring(i + 1, semi)
                    val decoded: String? = when (ent) {
                        "amp" -> "&"
                        "lt" -> "<"
                        "gt" -> ">"
                        "quot" -> "\""
                        "apos" -> "'"
                        else -> {
                            try {
                                when {
                                    ent.startsWith("#x") || ent.startsWith("#X") ->
                                        String(Character.toChars(ent.substring(2).toInt(16)))
                                    ent.startsWith("#") ->
                                        String(Character.toChars(ent.substring(1).toInt()))
                                    else -> null
                                }
                            } catch (e: Exception) {
                                null
                            }
                        }
                    }
                    if (decoded != null) {
                        sb.append(decoded)
                        i = semi + 1
                        continue
                    }
                }
            }
            sb.append(c)
            i++
        }
        return sb.toString()
    }
}
