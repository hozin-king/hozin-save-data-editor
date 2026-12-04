package com.hozinking.tahubulatsavetool

import org.json.JSONTokener

/**
 * Warung Life Simulator (com.neopawstudio.warunglife,
 * game v1.2): save slot "simpanan_<n>.json" di folder
 * files game — JSON POLOS pretty-print indent TAB, 151
 * kunci level atas bernama bahasa Indonesia, TANPA
 * enkripsi dan TANPA checksum, tanpa newline di akhir
 * file (terbukti dari file asli user 1 Des 2026; tool
 * referensi : rebuild simpanan_1.json
 * + simpanan_2.json byte-identik dengan serialisasi
 * json.dumps(indent='\t') tanpa newline akhir).
 *
 * Karena file-nya pretty-print, rakit ulang TIDAK boleh
 * memakai gabungan JSON kompak generik — parse di sini
 * mempertahankan segmen teks mentah di sekitar tiap
 * entri (indentasi, "key", ':', spasi — semua verbatim)
 * sehingga simpan tanpa edit byte-identik, dan edit
 * hanya mengganti teks nilai entri yang diubah
 * (pola preservasi yang sama seperti Toe3Prefs/EC2).
 *
 * File LAIN di folder yang sama sengaja TIDAK didukung
 * di sini: akun.json adalah sesi login Supabase (bukan
 * save, berbahaya diedit), cadangan_sebelum_cloud.txt
 * format amplop base64+gzip (di luar scope), *.bak
 * salinan cadangan, papan_cache.json cache papan.
 */
object WarungLifeSave {

    /**
     * Dokumen hasil parse: potongan teks mentah file di
     * sekitar tiap entri, untuk rakit ulang verbatim.
     */
    class Doc(
        /** Segmen mentah per entri: dari tepat sesudah '{'
         *  atau ',' entri sebelumnya sampai akhir teks
         *  nilai entri itu (indentasi + "key" + ':' +
         *  spasi + nilai, semua apa adanya). */
        val segments: List<String>,
        /** Offset awal teks nilai di dalam segmennya. */
        val valueOffsets: List<Int>,
        /** Teks persis di antara akhir nilai satu entri
         *  dan awal segmen entri berikutnya (normalnya ","). */
        val separators: List<String>,
        /** Teks sesudah nilai terakhir sampai akhir file
         *  (normalnya "\n}"). */
        val tail: String,
    )

    private val NAME_PATTERN = Regex("^simpanan_\\d+\\.json$")

    /**
     * Nama file ini pola save slot Warung Life?
     * (simpanan_1.json, simpanan_2.json, dst. — pola yang
     * sama dengan saringan folder di GamePaths.)
     */
    fun isWarungLifeFile(fileName: String): Boolean =
        NAME_PATTERN.matches(fileName.lowercase())

    /**
     * Parse ketat teks simpanan -> (Doc, daftar
     * (key, teks nilai mentah)) menurut urutan dokumen.
     * Mengembalikan null bila teks bukan objek JSON yang
     * strukturnya bisa dipertahankan utuh (fail-closed:
     * lebih baik ditolak daripada simpan ulang membuang
     * atau menggeser byte yang tidak dikenal).
     */
    fun parse(text: String): Pair<Doc, List<Pair<String, String>>>? {
        if (text.isEmpty() || text[0] != '{') return null
        val n = text.length
        val segments = ArrayList<String>()
        val valueOffsets = ArrayList<Int>()
        val separators = ArrayList<String>()
        val pairs = ArrayList<Pair<String, String>>()
        var i = 1 // tepat sesudah '{'
        while (true) {
            val segStart = i
            var j = i
            while (j < n && text[j].isWhitespace()) j++
            if (j >= n) return null
            if (text[j] == '}') {
                // Hanya sah untuk objek kosong: belum ada
                // entri dan sisa teks persis ekor file.
                if (segments.isNotEmpty()) return null
                val tail = text.substring(segStart)
                if (tail.trim() != "}") return null
                return Doc(segments, valueOffsets, separators, tail) to pairs
            }
            if (text[j] != '"') return null
            val keyEnd = SaveEntry.scanValueEnd(text, j)
            if (keyEnd <= j) return null
            val key = try {
                JSONTokener(text.substring(j, keyEnd)).nextValue() as String
            } catch (e: Exception) {
                return null
            }
            var k = keyEnd
            while (k < n && text[k].isWhitespace()) k++
            if (k >= n || text[k] != ':') return null
            k++
            while (k < n && text[k].isWhitespace()) k++
            val valStart = k
            val valEnd = SaveEntry.scanValueEnd(text, valStart)
            if (valEnd <= valStart) return null
            val valueText = text.substring(valStart, valEnd)
            if (!SaveEntry.isValidJsonValue(valueText)) return null
            segments.add(text.substring(segStart, valEnd))
            valueOffsets.add(valStart - segStart)
            pairs.add(key to valueText)
            // Sesudah nilai hanya boleh ',' (entri berikut)
            // atau '}' (akhir objek).
            var m = valEnd
            while (m < n && text[m].isWhitespace()) m++
            if (m >= n) return null
            when (text[m]) {
                ',' -> {
                    separators.add(text.substring(valEnd, m + 1))
                    i = m + 1
                }
                '}' -> {
                    val tail = text.substring(valEnd)
                    if (tail.trim() != "}") return null
                    return Doc(segments, valueOffsets, separators, tail) to pairs
                }
                else -> return null
            }
        }
    }

    /**
     * Rakit ulang teks file dari [doc] + teks nilai per
     * entri (urutan sama dengan hasil parse). Entri yang
     * tidak diedit menghasilkan segmen verbatim, jadi
     * hasil tanpa edit byte-identik dengan file asli.
     */
    fun build(doc: Doc, values: List<String>): String {
        require(values.size == doc.segments.size) {
            "Jumlah nilai (${values.size}) != jumlah entri dokumen (${doc.segments.size})"
        }
        val sb = StringBuilder()
        sb.append('{')
        for ((idx, seg) in doc.segments.withIndex()) {
            sb.append(seg, 0, doc.valueOffsets[idx])
            sb.append(values[idx])
            if (idx < doc.separators.size) sb.append(doc.separators[idx])
        }
        sb.append(doc.tail)
        return sb.toString()
    }
}
