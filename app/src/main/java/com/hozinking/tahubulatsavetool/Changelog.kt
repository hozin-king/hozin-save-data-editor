package com.hozinking.tahubulatsavetool

/**
 * Parser changelog.txt (salinan RELEASE_NOTES.md) menjadi
 * daftar per versi: layar Changelog menampilkan judul tiap
 * versi sebagai daftar, dan isi log-nya dibuka saat versi
 * diketuk (permintaan user — jangan tampilkan semua teks
 * mentah sekaligus). Murni, bisa di-unit-test di JVM.
 *
 * Satu seksi dimulai dari baris "# Hozin Tahu Bulat Save
 * Tool vX.Y.Z"; blok penutup versi awal ("Save Data Editor
 * v1.0.0 - v1.2.0", tanpa '#') diperlakukan sebagai seksi
 * sendiri juga.
 */
object Changelog {

    /** Satu versi: judul pendek untuk daftar + isi log lengkap. */
    data class Section(val title: String, val body: String)

    private val VERSION_IN_TITLE = Regex("""v\d+\.\d+\.\d+""")
    private val LEGACY_START = Regex("""^Save Data Editor v\d""")

    fun parseSections(text: String): List<Section> {
        val sections = ArrayList<Section>()
        var title: String? = null
        val body = StringBuilder()
        fun flush() {
            val t = title ?: return
            sections.add(Section(t, body.toString().trim()))
            body.setLength(0)
        }
        for (line in text.split('\n')) {
            val isHeader = line.startsWith("# ") || LEGACY_START.containsMatchIn(line)
            if (isHeader) {
                flush()
                val raw = line.removePrefix("# ").trim()
                val v = VERSION_IN_TITLE.find(raw)?.value
                title = when {
                    raw.contains(" - ") && LEGACY_START.containsMatchIn(line) ->
                        raw.removePrefix("Save Data Editor ").trim()
                    v != null -> v
                    else -> raw
                }
                if (LEGACY_START.containsMatchIn(line)) {
                    body.append(line).append('\n')
                }
            } else {
                if (title == null) {
                    // Teks sebelum seksi pertama (tidak ada di
                    // file kita) — jadikan seksi tanpa judul versi.
                    title = "Changelog"
                }
                body.append(line).append('\n')
            }
        }
        flush()
        return sections
    }
}
