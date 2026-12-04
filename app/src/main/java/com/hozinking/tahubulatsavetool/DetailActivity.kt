package com.hozinking.tahubulatsavetool

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class DetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_INDEX = "index"

        /** Jeda debounce pencarian di detail (v1.23.0). */
        private const val SEARCH_DEBOUNCE_MS = 200L
    }

    private var index: Int = -1

    private lateinit var recyclerView: RecyclerView
    private lateinit var layoutManager: LinearLayoutManager
    private lateinit var searchBox: EditText
    private lateinit var searchCount: TextView
    private lateinit var draftStore: DraftStore
    private var draftKey: String? = null
    private var initialRebuilt: String = ""
    private var watcherAttached: Boolean = false
    private val draftHandler = Handler(Looper.getMainLooper())
    private val draftRunnable = Runnable { flushDraft() }
    private var searchMatches: List<SearchHit> = emptyList()
    private var searchIndex: Int = -1

    /** Tree nilai yang sedang diedit + model baris ratakannya. */
    private var root: LabeledEditor.Node? = null
    private var model: EditorRows.Model? = null
    private var visibleRows: List<EditorRows.Row> = emptyList()
    private var editorAdapter: EditorAdapter? = null

    // Debounce pencarian di detail (optimasi v1.23.0): dulu
    // tiap ketukan di kotak cari langsung memindai semua baris.
    private val searchHandler = Handler(Looper.getMainLooper())
    private var pendingSearchJump = false
    private val searchRunnable = Runnable { updateSearch(jump = pendingSearchJump) }

    // Penjagaan urutan tulis draf latar (optimasi v1.23.0):
    // snapshot draf yang lebih baru membatalkan penulisan
    // snapshot lama yang belum selesai diproses.
    private val draftLock = Any()
    private var draftSeq = 0

    /**
     * Reaksi bersama untuk ketikan di field daun mana pun
     * (dipanggil watcher per baris dari adapter): jadwalkan
     * autosave draf + hitung ulang pencarian (debounce).
     * Nilai daun sendiri sudah ditulis watcher ke MODEL
     * (node.rawText) sebelum fungsi ini dipanggil — view
     * bukan lagi sumber nilai (perubahan push94).
     */
    private fun onLeafEdited() {
        draftHandler.removeCallbacks(draftRunnable)
        draftHandler.postDelayed(draftRunnable, 1000)
        pendingSearchJump = false
        searchHandler.removeCallbacks(searchRunnable)
        searchHandler.postDelayed(searchRunnable, SEARCH_DEBOUNCE_MS)
    }

    private val searchWatcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            // Debounce 200 ms (v1.23.0): ketukan beruntun di
            // kotak cari tidak lagi memindai ulang semua baris
            // satu per satu; hanya teks terakhir yang diproses.
            pendingSearchJump = true
            searchHandler.removeCallbacks(searchRunnable)
            searchHandler.postDelayed(searchRunnable, SEARCH_DEBOUNCE_MS)
        }
    }

    // View bersama + navigasi antar entri (geser ‹ ›).
    private lateinit var nameView: TextView
    private lateinit var labelView: TextView
    private lateinit var statusView: TextView
    private lateinit var btnSave: Button
    private lateinit var btnPrevEntry: Button
    private lateinit var btnNextEntry: Button
    private lateinit var entryPosition: TextView
    private var currentEditable: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        nameView = findViewById(R.id.entryName)
        labelView = findViewById(R.id.entryLabel)
        statusView = findViewById(R.id.entryStatus)
        // push94 (perintah Kas 3 Des 19:54 WIB): ScrollView +
        // LinearLayout editor diganti RecyclerView saat
        // runtime (layout XML tidak diubah — RecyclerView
        // mewarisi posisi + LayoutParams + id yang sama).
        // Hanya baris yang tampil di layar yang dibuat dan
        // didaur ulang; state edit hidup di model EditorRows.
        recyclerView = UiStyle.replaceWithRecyclerView(
            findViewById(R.id.detailScroll),
        )
        layoutManager = recyclerView.layoutManager as LinearLayoutManager
        searchBox = findViewById(R.id.searchBox)
        searchCount = findViewById(R.id.searchCount)
        btnSave = findViewById(R.id.btnSaveEntry)
        btnPrevEntry = findViewById(R.id.btnPrevEntry)
        btnNextEntry = findViewById(R.id.btnNextEntry)
        entryPosition = findViewById(R.id.entryPosition)
        draftStore = DraftStore(File(filesDir, "drafts"))

        // Cari di dalam detail (label + nilai field).
        searchBox.addTextChangedListener(searchWatcher)
        findViewById<Button>(R.id.btnSearchPrev).setOnClickListener { stepSearch(-1) }
        findViewById<Button>(R.id.btnSearchNext).setOnClickListener { stepSearch(1) }

        // Geser antar entri tanpa kembali ke daftar.
        btnPrevEntry.setOnClickListener { navigate(-1) }
        btnNextEntry.setOnClickListener { navigate(1) }

        btnSave.setOnClickListener {
            val file = SaveStore.file ?: return@setOnClickListener
            val entry = file.entries.getOrNull(index) ?: return@setOnClickListener
            val text = collectEdits(showError = true) ?: return@setOnClickListener
            applyEdit(file, entry, text)
        }

        // Gaya tombol bersama: sudut agak membulat di seluruh
        // layar (push94, perintah Kas 3 Des 19:58 WIB).
        UiStyle.applyRoundedButtons(
            findViewById<ViewGroup>(android.R.id.content),
        )

        loadEntry(intent.getIntExtra(EXTRA_INDEX, -1))
    }

    /**
     * Muat satu entri ke editor (dipakai onCreate + navigasi).
     * Mereset seluruh state per entri: tree, baris, pencarian,
     * watcher, dan draf entri itu.
     */
    private fun loadEntry(newIndex: Int) {
        val file = SaveStore.file
        val entry = file?.entries?.getOrNull(newIndex)
        if (file == null || entry == null) {
            toast("Entri tidak ditemukan")
            finish()
            return
        }
        index = newIndex
        watcherAttached = false
        draftHandler.removeCallbacks(draftRunnable)
        searchHandler.removeCallbacks(searchRunnable)
        // Batalkan penulisan draf latar entri sebelumnya.
        synchronized(draftLock) { draftSeq++ }
        draftKey = null
        searchMatches = emptyList()
        searchIndex = -1
        searchBox.removeTextChangedListener(searchWatcher)
        searchBox.setText("")
        searchBox.addTextChangedListener(searchWatcher)
        searchCount.text = ""

        nameView.text = entry.displayName
        val label = KeyLabels.labelFor(entry.key)
        if (label != null) {
            labelView.text = label
            labelView.visibility = View.VISIBLE
        } else {
            labelView.visibility = View.GONE
        }
        // Detail view = EDITOR BERLABEL: satu baris per field (label
        // arti + nilai yang bisa diedit). BUKAN preview read-only dan
        // BUKAN editor JSON mentah lagi.
        //
        // Detail-view readable preview DILARANG permanen (perintah user
        // 27 Nov 2026) — jangan pernah ditambah lagi, dalam bentuk apa
        // pun: blok JSON berlabel read-only di bawah editor, daftar
        // arti field, maupun tampilan terjemahan label lainnya. Editor
        // berlabel ini adalah PENGGANTINYA, bukan preview yang balik
        // lagi: tiap baris mengedit nilai asli dan simpan memetakan
        // balik ke key obfuscate aslinya.
        root = LabeledEditor.parse(entry.key, entry.editedText ?: entry.rawValue)
        initialRebuilt = root?.let { LabeledEditor.rebuild(it) } ?: ""
        val editable = entry.status != EntryStatus.FAILED && !entry.readOnly
        currentEditable = editable
        buildEditor(editable)
        val statusText = when {
            entry.status == EntryStatus.FAILED -> "GAGAL decrypt — tidak bisa ditampilkan/diubah."
            entry.readOnly -> entry.note ?: "Entri ini dikunci — tidak bisa diedit."
            // Catatan decode kunci ter-obfuscate (kini bisa diedit
            // sebagai nilai mentah) — tampilkan infonya seperti dulu.
            entry.note != null -> entry.note
            file.isToe3 -> "Entri PlayerPrefs (Truckers of Europe 3). Edit nilai per field di bawah, lalu simpan — file XML ditulis ulang saat Simpan di daftar."
            file.isGame2048 -> "Entri SharedPreferences (2048). Status game: 0=main, 1=menang, 2=endless, 3=menang endless, -1=kalah. Edit nilai per field di bawah, lalu simpan — file XML ditulis ulang saat Simpan di daftar."
            file.isEc2 -> "Entri PlayerPrefs (Epic Conquest 2) — nama + nilai ter-obfuscate, sudah di-decrypt. Edit nilai per field, lalu simpan — file di-encrypt ulang (trailer dipertahankan) saat Simpan di daftar."
            file.isPou -> "Entri SharedPreferences (Pou). State game = entri 'state' (JSON plaintext). Edit lalu simpan — checksum MD5 dihitung ulang otomatis saat Simpan di daftar."
            file.isJsonObject -> "Entri JSON. Edit nilai per field di bawah (label = arti field), lalu simpan — aplikasi akan encrypt lagi saat Simpan di daftar."
            else -> "Isi file teks. Edit apa adanya, lalu simpan."
        }
        statusView.text = statusText
        btnSave.isEnabled = editable
        updateNav()
        recyclerView.scrollToPosition(0)

        // Draf autosave: hanya bila entri bisa diedit dan ada file asli
        // yang jadi identitas draf (nama file + byte aslinya). Draf
        // menyimpan teks JSON hasil rakitan editor (compact).
        val origBytes = SaveStore.originalBytes
        if (editable && origBytes != null) {
            draftKey = DraftStore.keyFor(SaveStore.documentName, origBytes, entry.key)
            val draft = draftKey?.let { draftStore.load(it) }
            if (draft != null && draft != initialRebuilt) {
                showDraftDialog(draft)
            } else {
                if (draft != null) draftKey?.let { draftStore.clear(it) }
                attachEditorWatcher()
            }
        }
    }

    /** Perbarui label + tombol geser entri sesuai posisi saat ini. */
    private fun updateNav() {
        val total = SaveStore.file?.entries?.size ?: 0
        entryPosition.text = if (total > 0 && index >= 0) "Entri ${index + 1} dari $total" else ""
        val hasPrev = index > 0
        btnPrevEntry.isEnabled = hasPrev
        btnPrevEntry.alpha = if (hasPrev) 1f else 0.45f
        val hasNext = index >= 0 && index < total - 1
        btnNextEntry.isEnabled = hasNext
        btnNextEntry.alpha = if (hasNext) 1f else 0.45f
    }

    /**
     * Geser ke entri sebelum/berikutnya. Editan entri saat ini
     * diterapkan ke memori dulu (perilaku tombol Simpan, tanpa
     * menutup layar) supaya tidak hilang; draf entri lama
     * dibersihkan karena editannya sudah masuk ke entri.
     */
    private fun navigate(dir: Int) {
        val file = SaveStore.file ?: return
        val target = index + dir
        if (target !in file.entries.indices) return
        val entry = file.entries.getOrNull(index) ?: return
        if (currentEditable) {
            val text = collectEdits(showError = true) ?: return
            if (!applyEditInternal(file, entry, text)) return
            draftKey?.let { draftStore.clear(it) }
            draftHandler.removeCallbacks(draftRunnable)
        }
        loadEntry(target)
    }

    /** Bangun ulang model baris + adapter dari tree saat ini. */
    private fun buildEditor(editable: Boolean) {
        val node = root
        model = node?.let { EditorRows.Model(it) }
        visibleRows = model?.visibleRows() ?: emptyList()
        val adapter = EditorAdapter(editable)
        editorAdapter = adapter
        recyclerView.adapter = adapter
    }

    /** Segarkan daftar baris tampil sesudah buka/tutup grup. */
    private fun refreshVisibleRows() {
        visibleRows = model?.visibleRows() ?: emptyList()
        editorAdapter?.notifyDataSetChanged()
    }

    /**
     * Baca semua nilai daun dari MODEL ke tree + rakit ulang jadi
     * teks JSON compact. Null bila ada nilai tidak valid (dan
     * showError true menampilkan pesan). Daun teks biasa tidak
     * divalidasi. Nilai dibaca dari node (state edit di model),
     * bukan dari view — baris di luar layar tetap ikut.
     */
    private fun collectEdits(showError: Boolean): String? {
        val node = root ?: return null
        val m = model ?: return null
        for (row in m.allLeaves()) {
            val leaf = row.leaf
            if (!leaf.plainText && !SaveEntry.isValidJsonValue(leaf.rawText)) {
                if (showError) toast("Nilai tidak valid: ${leaf.label}")
                return null
            }
        }
        return LabeledEditor.rebuild(node)
    }

    /**
     * Aktifkan watcher editor (autosave draf + update cari).
     * Watcher terpasang per baris oleh adapter saat bind —
     * fungsi ini hanya membalik saklarnya lalu menyegarkan
     * baris tampil supaya watcher ikut terpasang.
     */
    private fun attachEditorWatcher() {
        if (watcherAttached) return
        watcherAttached = true
        editorAdapter?.notifyDataSetChanged()
    }

    override fun onPause() {
        super.onPause()
        // Tulis draf yang masih tertunda (mis. aplikasi ditutup sebelum
        // debounce 1 detik jalan) — draf tetap ada walau HP lalu mati.
        // Jalur ini tetap SINKRON (v1.23.0): proses bisa mati
        // sesudah onPause, jadi tidak boleh mengandalkan thread
        // latar seperti flushDraft biasa.
        if (watcherAttached) {
            draftHandler.removeCallbacks(draftRunnable)
            flushDraftSync()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        draftHandler.removeCallbacks(draftRunnable)
        searchHandler.removeCallbacks(searchRunnable)
    }

    /** Tulis draf bila teks berubah dari isi awal; hapus bila kembali sama. */
    private fun flushDraftSync() {
        val key = draftKey ?: return
        val text = collectEdits(showError = false) ?: return
        if (text == initialRebuilt) {
            draftStore.clear(key)
        } else {
            draftStore.save(key, text)
        }
    }

    /**
     * Varian latar untuk autosave berkala (v1.23.0). Nilai daun
     * kini hidup di model, jadi snapshot-nya tinggal membaca
     * node (tidak perlu memanen EditText satu per satu);
     * validasi + rebuild + tulis berkas dikerjakan thread
     * latar. Snapshot yang lebih baru membatalkan penulisan
     * snapshot lama (draftSeq).
     */
    private fun flushDraft() {
        val key = draftKey ?: return
        val node = root ?: return
        val m = model ?: return
        val snapshot = m.allLeaves().map { it.leaf to it.leaf.rawText }
        val initial = initialRebuilt
        val seq = synchronized(draftLock) { ++draftSeq }
        Thread {
            var valid = true
            for ((leaf, text) in snapshot) {
                if (!leaf.plainText && !SaveEntry.isValidJsonValue(text)) {
                    valid = false
                    break
                }
                leaf.rawText = text
            }
            if (valid) {
                val text = LabeledEditor.rebuild(node)
                synchronized(draftLock) {
                    if (seq == draftSeq) {
                        if (text == initial) draftStore.clear(key)
                        else draftStore.save(key, text)
                    }
                }
            }
        }.start()
    }

    private fun showDraftDialog(draft: String) {
        val dialog = AlertDialog.Builder(this)
            .setTitle("Ada draf editan yang belum disimpan")
            .setMessage("Editan terakhir di entri ini sempat tersimpan sebagai draf (mis. aplikasi tertutup mendadak). Pulihkan draf, atau buang dan pakai isi file?")
            .setPositiveButton("Pulihkan") { _, _ ->
                val entry = SaveStore.file?.entries?.getOrNull(index)
                if (entry != null) {
                    root = LabeledEditor.parse(entry.key, draft)
                    buildEditor(entry.status != EntryStatus.FAILED && !entry.readOnly)
                }
                attachEditorWatcher()
            }
            .setNegativeButton("Buang") { _, _ ->
                draftKey?.let { draftStore.clear(it) }
                attachEditorWatcher()
            }
            .setOnDismissListener { attachEditorWatcher() }
            .create()
        RichDialog.lock(dialog)
        dialog.show()
        // Gaya tombol aksi bersama (push101).
        try {
            UiStyle.styleDialogButtons(dialog)
        } catch (e: Exception) {
            // Gaya tombol gagal tidak fatal.
        }
    }

    /** Hitung ulang match cari; lompat ke match pertama bila query berubah. */
    private fun updateSearch(jump: Boolean) {
        val query = searchBox.text.toString()
        val m = model
        val hits = ArrayList<SearchHit>()
        if (query.isNotEmpty() && m != null) {
            // Baris cari = SEMUA baris model (daun + header grup)
            // dalam urutan tampil penuh: cari menjangkau field
            // bersarang sampai ke dalam, termasuk yang sedang
            // tersembunyi di grup tertutup.
            val all = m.allRows()
            val rows = all.map { row ->
                DetailSearch.Row(row.label, row.searchValue)
            }
            for (h in DetailSearch.findHits(rows, query)) {
                hits.add(
                    SearchHit(
                        all[h.row], h.inLabel,
                        h.range.first, h.range.last + 1,
                    ),
                )
            }
        }
        searchMatches = hits
        if (hits.isEmpty()) {
            searchIndex = -1
            searchCount.text = if (query.isEmpty()) "" else "0 dari 0"
        } else {
            if (jump) searchIndex = 0
            if (searchIndex < 0 || searchIndex >= hits.size) searchIndex = 0
            searchCount.text = "${searchIndex + 1} dari ${hits.size}"
        }
        // Warnai ulang lewat bind adapter (span dihitung dari
        // teks model saat baris digambar).
        editorAdapter?.notifyDataSetChanged()
        if (jump && hits.isNotEmpty()) jumpToMatch(searchIndex)
    }

    private fun stepSearch(dir: Int) {
        if (searchMatches.isEmpty()) return
        searchIndex = if (dir > 0) TextSearch.next(searchIndex, searchMatches.size)
        else TextSearch.prev(searchIndex, searchMatches.size)
        searchCount.text = "${searchIndex + 1} dari ${searchMatches.size}"
        editorAdapter?.notifyDataSetChanged()
        jumpToMatch(searchIndex)
    }

    /**
     * Terapkan span sorotan cari ke teks label/nilai satu baris
     * saat bind: semua match di baris itu diwarnai; match aktif
     * beda warna + teks gelap. [text] = teks asli baris;
     * [inLabel] memilih match label (true) atau nilai (false).
     */
    private fun highlighted(
        row: EditorRows.Row,
        text: String,
        inLabel: Boolean,
    ): CharSequence {
        val rowHits = searchMatches.withIndex().filter {
            it.value.row === row && it.value.inLabel == inLabel
        }
        if (rowHits.isEmpty()) return text
        val sb = SpannableStringBuilder(text)
        for ((i, h) in rowHits) {
            val active = i == searchIndex
            sb.setSpan(
                BackgroundColorSpan(
                    getColor(
                        if (active) R.color.match_active_bg
                        else R.color.match_bg,
                    ),
                ),
                h.start, h.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            if (active) {
                sb.setSpan(
                    ForegroundColorSpan(getColor(R.color.match_active_fg)),
                    h.start, h.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        }
        return sb
    }

    /**
     * TELEPORT ke match aktif (perintah Kas 3 Des 19:54 WIB):
     * buka semua grup leluhurnya, lalu gulir RecyclerView
     * sampai baris match berada di TENGAH layar dan tersorot
     * (sorotan dipasang saat bind lewat [highlighted]).
     */
    private fun jumpToMatch(i: Int) {
        val h = searchMatches.getOrNull(i) ?: return
        val m = model ?: return
        if (m.expandAncestorsOf(h.row)) refreshVisibleRows()
        val pos = m.visibleIndexOf(h.row)
        if (pos < 0) return
        recyclerView.post {
            // Taruh baris di tengah: offset = setengah tinggi
            // viewport (baris ditarik ke titik itu dari atas).
            val offset = recyclerView.height / 2 - dp(20)
            layoutManager.scrollToPositionWithOffset(pos, offset)
        }
    }

    private fun applyEdit(file: SaveFile, entry: SaveEntry, text: String) {
        if (applyEditInternal(file, entry, text)) {
            toast("Perubahan disimpan di memori — ketuk Simpan di daftar untuk menulis ke file.")
            finish()
        }
    }

    /**
     * Terapkan teks hasil editor ke entri di memori (validasi per
     * format). Dipakai tombol Simpan dan navigasi antar entri.
     * False bila teks ditolak (pesan sudah ditampilkan).
     */
    private fun applyEditInternal(file: SaveFile, entry: SaveEntry, text: String): Boolean {
        try {
            if (file.isEc2) {
                // EC2: nilai string boleh teks apa saja (di-encrypt
                // ulang saat rebuild, trailer dipertahankan); angka
                // harus nilai JSON yang valid.
                val item = file.ec2Doc?.items?.getOrNull(index)
                if (item != null && !Ec2Save.isValidEditedValue(item, text)) {
                    toast("Teks bukan JSON yang valid — perbaiki dulu")
                    return false
                }
                entry.rawValue = if (item?.tag == "string") text else text.trim()
            } else if (file.isPou) {
                // Pou: nilai string bebas (state JSON / nickname);
                // angka harus valid. Checksum dihitung ulang saat
                // rebuild di MainActivity.
                val pouEntry = file.pouDoc?.entries?.getOrNull(index)
                if (pouEntry != null && !PouSave.isValidEditedValue(pouEntry, text)) {
                    toast("Teks bukan JSON yang valid — perbaiki dulu")
                    return false
                }
                entry.rawValue = if (pouEntry?.tag == "string") text else text.trim()
            } else if (file.isToe3) {
                // PlayerPrefs: nilai string boleh teks apa saja (nilai
                // Base64 kunci obfuscate dsb. — di-encode ulang saat
                // rebuild); angka/boolean harus nilai JSON yang valid.
                // Tanpa cabang ini, edit string biasa ditolak "bukan
                // JSON yang valid" (bug laten v1.8.0 — unlock kunci
                // obfuscate jadi palsu).
                val toe3Entry = file.toe3Doc?.entries?.getOrNull(index)
                if (toe3Entry != null && !Toe3Prefs.isValidEditedValue(toe3Entry, text)) {
                    toast("Teks bukan JSON yang valid — perbaiki dulu")
                    return false
                }
                entry.rawValue = if (toe3Entry?.tag == "string") text else text.trim()
            } else if (file.isJsonObject) {
                // Validasi: harus satu nilai JSON utuh.
                if (!SaveEntry.isValidJsonValue(text)) {
                    toast("Teks bukan JSON yang valid — perbaiki dulu")
                    return false
                }
                // Teks sudah compact dari LabeledEditor.rebuild — simpan
                // apa adanya (trim) supaya urutan key + format angka
                // field yang tidak diedit tetap sama persis. JANGAN
                // lewat JSONObject.toString: itu bisa mengacak urutan
                // key dan mengubah penulisan angka (mis. 1e-6).
                entry.rawValue = text.trim()
            } else {
                entry.rawValue = text
            }
            entry.editedText = text
            return true
        } catch (e: Exception) {
            toast("Gagal menerapkan perubahan: ${e.message}")
            return false
        }
    }

    private fun toast(msg: String) = GlassToast.show(this, msg)

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics,
        ).toInt()

    // ================= Adapter baris editor (RecyclerView) =================

    /**
     * Adapter baris editor: menggambar [visibleRows] dari
     * model. Tiga tipe baris: daun biasa (label + EditText),
     * daun teks biasa (satu EditText multi-baris penuh), dan
     * header grup (label + tombol ▾/▸). Ketikan menulis ke
     * node daun di model lewat watcher per-holder; sebelum
     * bind ulang, watcher dilepas dulu supaya teks baris
     * daur ulang tidak menulis ke daun yang salah. Indentasi
     * baris = 16dp per kedalaman (meniru padding childBox
     * builder lama) + padding vertikal 4dp.
     */
    private inner class EditorAdapter(
        private val editable: Boolean,
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        // Konstanta tipe baris sebagai properti biasa:
        // kelas inner TIDAK boleh memuat companion object
        // atau kelas bersarang (error "class is not allowed
        // here" — ketahuan diferensial LV push94).
        private val typeLeaf = 0
        private val typeGroup = 1
        private val typePlain = 2

        override fun getItemCount(): Int = visibleRows.size

        override fun getItemViewType(position: Int): Int {
            val row = visibleRows[position]
            return when {
                row is EditorRows.GroupRow -> typeGroup
                row is EditorRows.LeafRow && row.leaf.plainText -> typePlain
                else -> typeLeaf
            }
        }

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ): RecyclerView.ViewHolder {
            return when (viewType) {
                typeGroup -> GroupHolder(buildGroupView())
                typePlain -> LeafHolder(buildPlainView(), plain = true)
                else -> LeafHolder(buildLeafView(), plain = false)
            }
        }

        override fun onBindViewHolder(
            holder: RecyclerView.ViewHolder,
            position: Int,
        ) {
            val row = visibleRows[position]
            when {
                holder is GroupHolder && row is EditorRows.GroupRow -> {
                    applyIndent(holder.itemView, row.depth)
                    holder.label.text =
                        highlighted(row, row.label, inLabel = true)
                    holder.toggle.text = if (row.expanded) "▾" else "▸"
                    holder.toggle.setOnClickListener {
                        row.expanded = !row.expanded
                        refreshVisibleRows()
                    }
                }
                holder is LeafHolder && row is EditorRows.LeafRow -> {
                    applyIndent(holder.itemView, row.depth)
                    val leaf = row.leaf
                    holder.boundLeaf = leaf
                    holder.label?.text =
                        highlighted(row, leaf.label, inLabel = true)
                    val edit = holder.edit
                    edit.removeTextChangedListener(holder.watcher)
                    edit.setText(
                        highlighted(row, leaf.rawText, inLabel = false),
                    )
                    edit.isEnabled = editable
                    if (watcherAttached) {
                        edit.addTextChangedListener(holder.watcher)
                    }
                }
            }
        }

        /** Baris daun: label (kiri) + nilai edit (kanan), seimbang. */
        private fun buildLeafView(): View {
            val rowLayout = LinearLayout(this@DetailActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.WRAP_CONTENT,
                )
            }
            val labelView = TextView(this@DetailActivity).apply {
                setTextColor(getColor(R.color.text))
                textSize = 13f
            }
            val edit = EditText(this@DetailActivity).apply {
                isEnabled = editable
                setTextColor(getColor(R.color.text))
                setBackgroundColor(getColor(R.color.surface))
                setPadding(dp(8), dp(6), dp(8), dp(6))
                textSize = 13f
                typeface = android.graphics.Typeface.MONOSPACE
                inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                    android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            }
            rowLayout.addView(labelView, LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f,
            ))
            rowLayout.addView(edit, LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f,
            ))
            rowLayout.tag = LeafParts(labelView, edit)
            return rowLayout
        }

        /** Baris daun teks biasa: satu editor multi-baris penuh. */
        private fun buildPlainView(): View {
            val edit = EditText(this@DetailActivity).apply {
                isEnabled = editable
                setTextColor(getColor(R.color.text))
                setBackgroundColor(getColor(R.color.surface))
                setPadding(dp(10), dp(10), dp(10), dp(10))
                textSize = 13f
                typeface = android.graphics.Typeface.MONOSPACE
                gravity = android.view.Gravity.TOP or
                    android.view.Gravity.START
                inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                    android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                minLines = 8
                layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.WRAP_CONTENT,
                )
            }
            return edit
        }

        /** Baris header grup: label tebal redup + tombol ▾/▸. */
        private fun buildGroupView(): View {
            val group = LinearLayout(this@DetailActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.WRAP_CONTENT,
                )
            }
            val header = LinearLayout(this@DetailActivity).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            val labelView = TextView(this@DetailActivity).apply {
                setTextColor(getColor(R.color.text_dim))
                textSize = 13f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            val toggle = Button(this@DetailActivity).apply {
                minWidth = dp(40)
                setPadding(0, 0, 0, 0)
            }
            UiStyle.roundButton(toggle)
            header.addView(labelView, LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f,
            ))
            header.addView(toggle)
            group.addView(header)
            group.tag = GroupParts(labelView, toggle)
            return group
        }

        /** Indentasi per kedalaman (padding childBox lama). */
        private fun applyIndent(view: View, depth: Int) {
            view.setPadding(dp(16) * depth, dp(4), 0, dp(4))
        }

        private inner class LeafHolder(
            view: View,
            plain: Boolean,
        ) : RecyclerView.ViewHolder(view) {
            val label: TextView?
            val edit: EditText
            var boundLeaf: LabeledEditor.Leaf? = null

            /** Watcher milik holder ini: menulis ketikan ke
             * daun yang SEDANG terikat, lalu reaksi bersama. */
            val watcher = object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?, start: Int, count: Int, after: Int,
                ) {}
                override fun onTextChanged(
                    s: CharSequence?, start: Int, before: Int, count: Int,
                ) {}
                override fun afterTextChanged(s: Editable?) {
                    val leaf = boundLeaf ?: return
                    leaf.rawText = s?.toString().orEmpty()
                    onLeafEdited()
                }
            }

            init {
                if (plain) {
                    label = null
                    edit = view as EditText
                } else {
                    val parts = view.tag as LeafParts
                    label = parts.label
                    edit = parts.edit
                }
            }
        }

        private inner class GroupHolder(
            view: View,
        ) : RecyclerView.ViewHolder(view) {
            val label: TextView
            val toggle: Button

            init {
                val parts = view.tag as GroupParts
                label = parts.label
                toggle = parts.toggle
            }
        }

    }

    /** Bagian view baris daun (dibawa lewat View.tag). */
    private data class LeafParts(val label: TextView, val edit: EditText)

    /** Bagian view baris grup (dibawa lewat View.tag). */
    private data class GroupParts(val label: TextView, val toggle: Button)
}

/** Satu hasil cari di layar detail (baris model + posisi match). */
private data class SearchHit(
    val row: EditorRows.Row,
    val inLabel: Boolean,
    val start: Int,
    val end: Int,
)
