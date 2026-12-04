package com.hozinking.tahubulatsavetool

import org.json.JSONObject
import org.json.JSONTokener

/**
 * Tampilan baca-saja JSON entri dengan nama field yang sudah
 * dicocokkan artinya (mode "nama arti").
 *
 * Key diganti format "Label (kode_asli)" bila label diketahui
 * (mis. "Uang di cabang (dqjliddsa)"), atau "kode_asli (Arti belum
 * diketahui)" bila tidak ada label. Rekursif ke objek/array
 * bersarang; urutan key dan teks nilai dipertahankan apa adanya.
 *
 * HANYA TAMPILAN: render ini murni membaca teks — rawValue /
 * editedText tidak diubah, dan Simpan tetap menulis JSON berkode
 * asli (satu lapis enkripsi sesuai format game).
 */
object ReadableNames {

    /** Render JSON jadi teks terbaca, atau null bila bukan objek/array. */
    fun render(rawValue: String): String? {
        val t = rawValue.trim()
        return when {
            t.startsWith("{") || t.startsWith("[") -> renderText(t)
            t.startsWith("\"") -> {
                // Nilai string yang isinya JSON (mis. field Citampi
                // berisi objek/array ter-escape) — render isi JSON-nya.
                val inner = try {
                    JSONTokener(t).nextValue() as String
                } catch (e: Exception) {
                    return null
                }
                val innerTrimmed = inner.trim()
                if (innerTrimmed.startsWith("{") || innerTrimmed.startsWith("[")) {
                    renderText(innerTrimmed)
                } else {
                    null
                }
            }
            else -> null
        }
    }

    private fun renderText(t: String): String? {
        val out = StringBuilder()
        val end = renderValue(t, 0, 0, out) ?: return null
        var i = end
        while (i < t.length && t[i].isWhitespace()) i++
        if (i != t.length) return null
        return out.toString()
    }

    private fun displayKey(key: String): String {
        val label = KeyLabels.labelFor(key)
        return if (label != null) "$label ($key)" else "$key (Arti belum diketahui)"
    }

    /** Render satu nilai JSON mulai [start]; kembalikan indeks akhir, atau null bila gagal. */
    private fun renderValue(s: String, start: Int, indent: Int, out: StringBuilder): Int? {
        var i = start
        while (i < s.length && s[i].isWhitespace()) i++
        if (i >= s.length) return null
        return when (s[i]) {
            '{' -> renderObject(s, i, indent, out)
            '[' -> renderArray(s, i, indent, out)
            else -> {
                val end = SaveEntry.scanValueEnd(s, i)
                if (end <= i) return null
                out.append(s.substring(i, end))
                end
            }
        }
    }

    private fun renderObject(s: String, start: Int, indent: Int, out: StringBuilder): Int? {
        var i = start + 1 // setelah '{'
        while (i < s.length && s[i].isWhitespace()) i++
        if (i < s.length && s[i] == '}') {
            out.append("{}")
            return i + 1
        }
        out.append("{\n")
        var first = true
        while (true) {
            while (i < s.length && s[i].isWhitespace()) i++
            if (i >= s.length) return null
            if (s[i] == '}') {
                if (!first) out.append('\n')
                out.append("  ".repeat(indent)).append('}')
                return i + 1
            }
            if (!first) {
                if (s[i] != ',') return null
                i++
                out.append(",\n")
                while (i < s.length && s[i].isWhitespace()) i++
                if (i >= s.length || s[i] == '}') return null
            }
            if (s[i] != '"') return null
            val keyEnd = SaveEntry.scanValueEnd(s, i)
            val key = try {
                JSONTokener(s.substring(i, keyEnd)).nextValue() as String
            } catch (e: Exception) {
                return null
            }
            i = keyEnd
            while (i < s.length && s[i].isWhitespace()) i++
            if (i >= s.length || s[i] != ':') return null
            i++
            first = false
            out.append("  ".repeat(indent + 1))
            out.append(JSONObject.quote(displayKey(key)))
            out.append(": ")
            val valueEnd = renderValue(s, i, indent + 1, out) ?: return null
            i = valueEnd
        }
    }

    private fun renderArray(s: String, start: Int, indent: Int, out: StringBuilder): Int? {
        var i = start + 1 // setelah '['
        while (i < s.length && s[i].isWhitespace()) i++
        if (i < s.length && s[i] == ']') {
            out.append("[]")
            return i + 1
        }
        out.append("[\n")
        var first = true
        while (true) {
            while (i < s.length && s[i].isWhitespace()) i++
            if (i >= s.length) return null
            if (s[i] == ']') {
                if (!first) out.append('\n')
                out.append("  ".repeat(indent)).append(']')
                return i + 1
            }
            if (!first) {
                if (s[i] != ',') return null
                i++
                out.append(",\n")
                while (i < s.length && s[i].isWhitespace()) i++
                if (i >= s.length || s[i] == ']') return null
            }
            first = false
            out.append("  ".repeat(indent + 1))
            val valueEnd = renderValue(s, i, indent + 1, out) ?: return null
            i = valueEnd
        }
    }
}
