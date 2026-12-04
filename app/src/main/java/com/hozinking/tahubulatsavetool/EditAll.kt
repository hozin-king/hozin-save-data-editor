package com.hozinking.tahubulatsavetool

/**
 * Model formulir EDIT SEMUA (push98, perintah Kas
 * 4 Des 09:02–09:03 WIB): SATU dialog berisi SELURUH
 * kolom nilai yang bisa diedit dari berkas yang sedang
 * terbuka — menggantikan pola membuka dialog grup /
 * entri satu per satu (contoh yang memicu perintah ini:
 * dialog Edit Info Player Orang Susah hanya memuat
 * grupnya sendiri).
 *
 * Definisi kolom TIDAK dikarang di sini: satu kolom =
 * satu DAUN nilai dari pohon [LabeledEditor] milik satu
 * entri yang bisa diedit — persis kolom yang sama yang
 * diedit pengguna lewat editor entri (DetailActivity),
 * dengan label yang sama ([LabeledEditor.Leaf.label])
 * dan teks nilai JSON yang sama. Aksi khusus (tombol
 * 1× klik, suntik item, operasi massal, buka-semua)
 * BUKAN entri nilai, jadi tidak pernah masuk formulir
 * ini.
 *
 * Penahanan memakai mekanisme yang sama persis dengan
 * editor entri: pohon entri dirakit ulang
 * ([LabeledEditor.rebuild]) dan hasilnya ditahan
 * sebagai `editedText` entri; tertulis ke berkas saat
 * Simpan File lewat `SaveFile.toPlainBytes` seperti
 * edit entri biasa. Aturan nilai mengikuti aturan tetap
 * Kas untuk edit manual: BEBAS — kelas ini tidak
 * memeriksa rentang sama sekali; nilai di luar rentang
 * sah ditangkap dialog peringatan keras saat simpan
 * (SaveFile.manualEditIssues, push96) dan/atau dialog
 * sesudah tahan di MainActivity. Yang dijaga di sini
 * hanya bentuk: daun non-teks-biasa wajib tetap nilai
 * JSON yang sah (kontrak editor daun yang sama seperti
 * DetailActivity — teks yang bukan JSON tidak bisa
 * ditulis ke format berkas sama sekali).
 *
 * Kelas ini MURNI (tanpa Android) supaya gerbang JVM
 * bisa membuktikan di atas save asli: (a) tanpa edit,
 * formulir tidak mengubah apa pun; (b) edit lewat
 * formulir menghasilkan byte berkas yang sama persis
 * dengan edit daun yang sama lewat jalur editor entri.
 */
object EditAll {

    /**
 * Batas panjang teks daun yang ditampilkan sebagai
 * kolom isian satu baris. Daun lebih panjang dari ini
 * (mis. blob base64 raksasa) dilewati dari formulir —
 * tetap bisa diedit lewat editor entri biasa — dan
 * dihitung di [Form.skippedLarge] supaya dialog bisa
 * menyebutkannya, bukan menyembunyikannya.
 */
    const val MAX_FIELD_TEXT = 2000

    /** Satu kolom formulir: satu daun nilai satu entri. */
    class Field(
        /** Entri asal kolom ini. */
        val entry: SaveEntry,
        /**
 * Jalur indeks anak dari akar pohon entri ke
 * daun ini (daftar indeks anak per tingkat;
 * kosong bila entri itu sendiri adalah daun).
 * Indeks — bukan kunci — supaya larik (kunci
 * anak kosong) ikut terjangkau persis.
 */
        val path: List<Int>,
        /** Label tampil kolom (label daun LabeledEditor). */
        val label: String,
        /** Label seksi pengelompokan (label entri asal). */
        val sectionLabel: String,
        /** Teks efektif daun saat formulir dibangun. */
        val currentText: String,
        /** True bila daun teks biasa (simpan verbatim). */
        val plainText: Boolean,
    )

    /** Hasil pembangunan formulir satu berkas. */
    class Form(
        val fields: List<Field>,
        /** Daun yang dilewati karena teksnya terlalu panjang. */
        val skippedLarge: Int,
    )

    /**
 * Bangun formulir untuk [file]. [includeEntry]
 * adalah gerbang tambahan pemanggil (mis. gerbang
 * Mode Edit Level PvZ 2 di MainActivity — entri
 * level tanaman tidak ditawarkan selama gerbangnya
 * mati, sama seperti klik entri yang ditolak).
 * Entri hanya-lihat (readOnly) dan entri yang gagal
 * didekripsi (status FAILED) tidak pernah ditawarkan.
 */
    fun form(
        file: SaveFile,
        includeEntry: (SaveEntry) -> Boolean = { true },
    ): Form {
        val out = ArrayList<Field>()
        var skipped = 0
        for (entry in file.entries) {
            if (entry.readOnly) continue
            if (entry.status == EntryStatus.FAILED) continue
            if (!includeEntry(entry)) continue
            val root = LabeledEditor.parse(
                entry.key, entry.editedText ?: entry.rawValue,
            )
            val section = LabeledEditor.displayLabel(entry.key)
            fun walk(node: LabeledEditor.Node, path: List<Int>) {
                when (node) {
                    is LabeledEditor.Leaf -> {
                        if (node.rawText.length > MAX_FIELD_TEXT) {
                            skipped++
                        } else {
                            out += Field(
                                entry = entry,
                                path = path,
                                label = node.label,
                                sectionLabel = section,
                                currentText = node.rawText,
                                plainText = node.plainText,
                            )
                        }
                    }
                    is LabeledEditor.Obj ->
                        node.children.forEachIndexed { i, child ->
                            walk(child, path + i)
                        }
                    is LabeledEditor.Arr ->
                        node.items.forEachIndexed { i, child ->
                            walk(child, path + i)
                        }
                }
            }
            walk(root, emptyList())
        }
        return Form(out, skipped)
    }

    /** Daun pada [path] di pohon [root]; null bila jalur tidak berujung di daun. */
    private fun leafAt(
        root: LabeledEditor.Node,
        path: List<Int>,
    ): LabeledEditor.Leaf? {
        var node = root
        for (idx in path) {
            node = when (node) {
                is LabeledEditor.Obj -> node.children.getOrNull(idx) ?: return null
                is LabeledEditor.Arr -> node.items.getOrNull(idx) ?: return null
                is LabeledEditor.Leaf -> return null
            }
        }
        return node as? LabeledEditor.Leaf
    }

    /**
 * Tahan [changes] (kolom + teks barunya) ke entri-
 * entri asal, mengikuti mekanisme editor entri:
 * pohon entri yang tersentuh dirakit ulang dan
 * hasilnya menjadi `editedText` entri itu. Kolom
 * yang teksnya tidak berubah dari [Field.currentText]
 * tidak dihitung dan tidak menyentuh entrinya.
 * Kolom basi (daunnya sudah berubah sejak formulir
 * dibangun, mis. oleh tombol aksi) dilewati diam-diam
 * demi keamanan — pemanggil membandingkan jumlah
 * yang diminta vs yang diterapkan.
 *
 * Mengembalikan jumlah kolom yang benar-benar
 * ditahan. TIDAK ada pemeriksaan rentang di sini
 * (aturan edit manual bebas); validasi bentuk JSON
 * adalah tugas pemanggil sebelum memanggil ini
 * (lihat MainActivity.showEditAllDialog).
 */
    fun apply(
        file: SaveFile,
        changes: List<Pair<Field, String>>,
    ): Int {
        val byEntry = LinkedHashMap<SaveEntry, MutableList<Pair<Field, String>>>()
        for ((field, text) in changes) {
            if (text == field.currentText) continue
            byEntry.getOrPut(field.entry) { ArrayList() } += field to text
        }
        var applied = 0
        for ((entry, entryChanges) in byEntry) {
            val root = LabeledEditor.parse(
                entry.key, entry.editedText ?: entry.rawValue,
            )
            var touched = 0
            for ((field, text) in entryChanges) {
                val leaf = leafAt(root, field.path) ?: continue
                if (leaf.rawText != field.currentText) continue
                leaf.rawText = text
                touched++
            }
            if (touched == 0) continue
            val rebuilt = LabeledEditor.rebuild(root)
            if (rebuilt != (entry.editedText ?: entry.rawValue)) {
                entry.editedText = rebuilt
                applied += touched
            }
        }
        return applied
    }
}
