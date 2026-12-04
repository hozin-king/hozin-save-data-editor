package com.hozinking.tahubulatsavetool

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.util.TypedValue
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.app.ProgressDialog
import android.os.Build
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import java.net.HttpURLConnection
import java.net.URL
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var fileLabel: TextView
    private lateinit var statusLabel: TextView
    private lateinit var entryList: RecyclerView
    private lateinit var searchBox: EditText
    private lateinit var pcRow: View
    /** Tombol "+ Tambah PC Tambang" PC Simulator (v1.46.0) — dibuat terprogram. */
    private var pcMiningBtn: Button? = null

    /** Tombol "Tata Ulang Area Tambang" PC Simulator (v1.47.0) — dibuat terprogram. */
    private var pcRearrangeBtn: Button? = null

    /** Tombol "Rapikan Area Gaming" PC Simulator (v1.49.0) — dibuat terprogram. */
    private var pcTidyBtn: Button? = null

    /** Tombol "Perbaiki Semua Komponen Rusak" PC Simulator (v1.53.0) — dibuat terprogram. */
    private var pcRepairBtn: Button? = null

    /** Tombol "Tata Warnet Lantai Bawah" PC Simulator (v1.53.0) — dibuat terprogram. */
    private var pcWarnetBtn: Button? = null
    /** Wadah grup lipat aksi PC Simulator (push91) — dibuat terprogram. */
    private var pcActionsContainer: LinearLayout? = null
    private lateinit var scRow: View
    private var documentUri: Uri? = null
    private lateinit var btnDecrypt: Button
    private lateinit var btnSaveMain: Button
    /** Tombol Editor Tata Letak Kota SimCity (v1.32.0) — dibuat terprogram. */
    private var layoutBtn: Button? = null
    /** Tombol Suntik Semua Item SimCity (v1.35.0) — dibuat terprogram. */
    private var injectItemsBtn: Button? = null
    /** Tombol Kapasitas Gudang Kota SimCity (v1.35.0; dipisah v1.37.0) — dibuat terprogram. */
    private var storageCapacityBtn: Button? = null
    /** Tombol Bangunan Langka (99) SimCity (v1.37.0) — dibuat terprogram. */
    private var rareBuildingsBtn: Button? = null
    /** Tombol Gudang Material Maksimal SimCity (v1.37.0) — dibuat terprogram. */
    private var materialStorageBtn: Button? = null
    /** Tombol Menara Vu Maksimal SimCity (v1.37.0) — dibuat terprogram. */
    private var vuTowerBtn: Button? = null
    /** Tombol Kartu Perang (5) SimCity (v1.37.0) — dibuat terprogram. */
    private var warCardsBtn: Button? = null
    /** Tombol Buka Pas Wali Kota SimCity (v1.37.0) — dibuat terprogram. */
    private var mayorPassBtn: Button? = null
    /** Tombol Templat SimCity (v1.37.0) — dibuat terprogram. */
    private var templateBtn: Button? = null
    /** Tombol Gudang Omega Maksimal SimCity (v1.38.0) — dibuat terprogram. */
    private var omegaStorageBtn: Button? = null
    /** Tombol Editor Token Musiman generik SimCity (v1.38.0) — dibuat terprogram. */
    private var counterEditorBtn: Button? = null
    /** Tombol Energi Perang Penuh SimCity (v1.40.0) — dibuat terprogram. */
    private var warEnergyBtn: Button? = null
    /** Tombol Pas Vu Maksimal (Percobaan) SimCity (v1.40.0) — dibuat terprogram. */
    private var vuPassBtn: Button? = null
    /** Tombol Tag FraudUser → NonFraudUser (Percobaan) SimCity (v1.52.0) — dibuat terprogram. */
    private var scTagBtn: Button? = null
    /** Tombol Semua Jalan Maksimal SimCity (v1.40.0) — dibuat terprogram. */
    private var roadsMaxBtn: Button? = null
    /** Tombol Cadangan Kota SimCity (cadangkan/pulihkan, v1.40.0) — dibuat terprogram. */
    private var cityBackupBtn: Button? = null
    /** Tombol Buka Semua Area Ekspansi SimCity (v1.35.0) — dibuat terprogram. */
    private var openAreasBtn: Button? = null
    /** Wadah vertikal tombol aksi SimCity berjudul "SIMCITY" (v1.36.0) — dibuat terprogram. */
    private var scActionsContainer: LinearLayout? = null
    /** Wadah vertikal tombol aksi OTR 2 berjudul "OTR 2" (v1.42.0) — dibuat terprogram. */
    private var otrActionsContainer: LinearLayout? = null
    /** Tombol Semua Mata Uang & Material Maksimal OTR 2 (v1.42.0) — dibuat terprogram. */
    private var otrCurrMaxBtn: Button? = null
    /** Wadah + tombol aksi Bus Company Manager (game ke-20) — dibuat terprogram. */
    private var buscoActionsContainer: LinearLayout? = null
    private var busCoCashMaxBtn: Button? = null
    private var busCoRepMaxBtn: Button? = null
    /** Wadah aksi Cooking Fever (game ke-21, grup lipat) — dibuat terprogram. */
    private var cookingActionsContainer: LinearLayout? = null
    /** Sub-grup tombol instan Level Akun Cooking Fever (push90, di dalam grup Cooking) — dibuat terprogram. */
    private var cookingLevelGroup: LinearLayout? = null
    /** Wadah aksi Orang Susah Simulator (game ke-22, grup lipat per kategori, push91) — dibuat terprogram. */
    private var orangSusahActionsContainer: LinearLayout? = null
    /** Wadah aksi Plants vs. Zombies 2 (game ke-23, grup lipat per kategori, push92) — dibuat terprogram. */
    private var pvz2ActionsContainer: LinearLayout? = null
    /** Grup DUNIA & LEVEL PvZ 2 (hanya local_profiles) — dibuat terprogram. */
    private var pvz2WorldGroup: LinearLayout? = null
    /** Grup TANAMAN PvZ 2 (hanya pp.dat/snapshot) — dibuat terprogram. */
    private var pvz2PlantGroup: LinearLayout? = null
    /** Grup MATA UANG PvZ 2 (hanya pp.dat/snapshot, push93) — dibuat terprogram. */
    private var pvz2CurrencyGroup: LinearLayout? = null
    /** Grup POWERUP PvZ 2 (hanya pp.dat/snapshot) — dibuat terprogram. */
    private var pvz2PowerGroup: LinearLayout? = null
    /** Grup BUKA TANAMAN — PERCOBAAN PvZ 2 (hanya pp.dat/snapshot, push93) — dibuat terprogram. */
    private var pvz2UnlockGroup: LinearLayout? = null
    /** Grup FITUR & GERBANG PvZ 2 (hanya global_save_data) — dibuat terprogram. */
    private var pvz2FeatureGroup: LinearLayout? = null
    /** Wadah aksi editor CDN PvZ 2 (hanya berkas PlantLevels/PlantMastery/PlantProperties.rton, push95) — dibuat terprogram. */
    private var pvz2CdnActionsContainer: LinearLayout? = null
    /** Dialog peringatan PushKey CDN sudah tampil sesi ini (perintah tugas push95: sekali per sesi saat berkas CDN pertama dibuka). */
    private var pvz2CdnWarned = false
    /** Grup PAKET TEMPUR di wadah CDN — tampil mengikuti jenis berkas CDN yang terbuka. */
    private var pvz2BattleGroup: LinearLayout? = null
    /** Tombol Paket Tempur khusus PlantProperties (grup di dalam wadah CDN). */
    private var pvz2BattleHpBtn: Button? = null
    private var pvz2BattleDamageBtn: Button? = null
    private var pvz2BattleStartCdBtn: Button? = null
    private var pvz2BattlePacketCdBtn: Button? = null
    private var pvz2BattleCostBtn: Button? = null
    /** Tombol Paket Tempur khusus PropertySheets.rton (sun bank + mesin rumput). */
    private var pvz2BattleMaxSunBtn: Button? = null
    private var pvz2BattleMowerBtn: Button? = null
    /** Tombol Paket Tempur khusus berkas level (sun awal + modul mower PERCOBAAN). */
    private var pvz2BattleLevelSunBtn: Button? = null
    private var pvz2BattleAddMowerBtn: Button? = null
    /** Keadaan toggle "Mode Edit Level" PvZ 2 (perintah Kas 3 Des 20:15 WIB: edit level digerbang toggle tersendiri; mati setiap berkas dibuka). */
    private var pvz2LevelMode = false
    /** Semua tombol level PvZ 2 yang digerbang toggle (per dunia + semua dunia + tanaman massal). */
    private val pvz2LevelButtons = ArrayList<Button>()
    /** Kedua CheckBox toggle Mode Edit Level (grup DUNIA & LEVEL + grup TANAMAN) agar tetap seirama. */
    private val pvz2LevelToggles = ArrayList<CheckBox>()
    /** Baris-baris grid tombol dunia + tombol semua dunia di grup DUNIA & LEVEL: DISEMBUNYIKAN (GONE) selama Mode Edit Level mati, tampil lagi saat menyala (perintah Kas 3 Des 22:17 WIB — bukan sekadar abu-abu). */
    private val pvz2WorldLevelViews = ArrayList<View>()
    /** Tombol "Berkas Lain (Game Ini)" (push82) — dibuat terprogram. */
    private var siblingFilesBtn: Button? = null
    /** Tombol "EDIT SEMUA" global (push98) — dibuat terprogram; membuka dialog formulir gabungan [EditAll] untuk berkas apa pun yang terbuka. */
    private var editAllBtn: Button? = null
    /** Tombol Platinum Maksimal OTR 2 (v1.42.0) — dibuat terprogram. */
    private var otrPlatinumMaxBtn: Button? = null
    /** Tombol Buka Semua Kendaraan (Percobaan) OTR 2 (v1.42.0) — dibuat terprogram. */
    private var otrVehiclesBtn: Button? = null
    /** Wadah vertikal tombol aksi EC2 berjudul "EC2 — EPIC CONQUEST 2" (v1.44.0) — dibuat terprogram. */
    private var ec2ActionsContainer: LinearLayout? = null
    /** Tombol Emas & Ruby EC2 (v1.44.0) — dibuat terprogram. */
    private var ec2WalletBtn: Button? = null
    /** Tombol Stat Hero EC2 (v1.44.0) — dibuat terprogram. */
    private var ec2HeroBtn: Button? = null
    /** Tombol Tambah Item EC2 (v1.44.0) — dibuat terprogram. */
    private var ec2AddItemBtn: Button? = null
    /** Katalog item EC2 dari aset ec2_items.txt (dimuat sekali, v1.44.0). */
    private var ec2Catalog: List<Ec2Data.ItemDef>? = null
    // Wadah aksi jurnal offline EC2 (v1.45.0): tampil saat file
    // jurnal offline-saves dibuka; tiga tombolnya menahan edit
    // bundel Latest lewat Ec2Journal.
    private var ec2JournalActionsContainer: LinearLayout? = null
    private var ec2JournalWalletBtn: Button? = null
    private var ec2JournalHeroBtn: Button? = null
    private var ec2JournalAddItemBtn: Button? = null
    // Wadah aksi Subway Surfers (game katalog ke-19):
    // kontainer terprogram sejajar wadah EC2 jurnal —
    // tombolnya kontekstual menurut model berkas yang
    // dibuka (buka-semua + pilih aktif untuk model
    // inventaris/kosmetik, pasang lencana untuk
    // achievements; model angka murni tidak berwadah).
    private var subwayActionsContainer: LinearLayout? = null
    private var subwayUnlockBtn: Button? = null
    private var subwaySelectBtn: Button? = null
    private var subwayBadgeBtn: Button? = null
    // Wadah aksi Hybrid Animals (delta editor): kontainer
    // terprogram sejajar wadah Subway — tombolnya
    // kontekstual menurut berkas slot yang dibuka
    // (Atur Gems untuk General/general_, Atur Level +
    // Ganti Wujud untuk general, Tambah Companion untuk
    // berkas folder slot, Pasang Perk ke Slot untuk perks,
    // Tambah Bangunan (Percobaan) untuk ClumpedChunks).
    private var hybridActionsContainer: LinearLayout? = null
    private var hybridGemsBtn: Button? = null
    private var hybridLevelBtn: Button? = null
    private var hybridParentBtn: Button? = null
    private var hybridCompanionBtn: Button? = null
    private var hybridPerkSlotBtn: Button? = null
    private var hybridBuildingBtn: Button? = null
    /** JSON tata letak yang menunggu ditulis ke dokumen pilihan user (ekspor). */
    private var pendingLayoutExportJson: String? = null
    private var adapter: EntryAdapter? = null
    private var query: String = ""

    // Anti lag untuk daftar entri besar (ribuan entri, mis.
    // SimCity 67.pb): sejak push94 daftar memakai
    // RecyclerView — hanya baris yang tampil di layar yang
    // dibuat/didaur ulang, jadi seluruh hasil filter bisa
    // diserahkan ke adapter sekaligus (skema jendela
    // PAGE_SIZE lama tidak diperlukan lagi); filter tetap
    // dihitung ulang hanya setelah jeda mengetik (debounce),
    // bukan per ketukan di thread utama.
    private var filteredEntries: List<Pair<Int, SaveEntry>> = emptyList()
    private val searchHandler = Handler(Looper.getMainLooper())
    private val searchRunnable = Runnable { refreshList() }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 250L

        /**
         * Extra Intent boolean: minta cek update manual
         * (dipakai aksi "Cek Update" di ChangelogActivity
         * yang kembali ke MainActivity, push84).
         */
        const val EXTRA_CHECK_UPDATE = "com.hozinking.tahubulatsavetool.CHECK_UPDATE"
    }

    private val openFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) openSave(uri)
    }

    /**
     * Impor tata letak kota SimCity: baca JSON
     * `simcity-layout`, turunkan moves-nya terhadap save
     * yang sedang terbuka, lalu tahan sebagai moves di
     * SaveFile — penulisan ke save tetap lewat tombol
     * Simpan File (jalur build + segel yang sama).
     * v1.34.0: impor TOLERAN (SimCityLayout.importLayoutJson)
     * — selisih himpunan entitas tidak lagi menolak berkas;
     * sesudahnya user menerima dialog ringkasan hasil
     * (berapa dipindah / dilewati / dibiarkan), atau dialog
     * gagal bila tidak ada satu pun bangunan yang bisa
     * dipindah dari berkas itu.
     * v1.36.0: impor TANPA validasi posisi (perintah Kas) —
     * moves ditahan dengan penanda unvalidated supaya
     * Simpan File menerapkannya persis isi berkas juga.
     */
    private val importLayoutJson = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        val file = SaveStore.file
        if (file == null || !file.isSimCity) {
            toast("Buka file SimCity (0.pb) dulu")
            return@registerForActivityResult
        }
        if (!ensureLayoutData()) {
            toast("Data tata letak kota gagal dimuat")
            return@registerForActivityResult
        }
        val doc = file.simCityDoc ?: return@registerForActivityResult
        try {
            val text = contentResolver.openInputStream(uri)?.use {
                String(it.readBytes(), Charsets.UTF_8)
            } ?: run {
                toast("Tidak bisa membaca berkas JSON")
                return@registerForActivityResult
            }
            // Target berkas (v1.38.0): penanda "target"
            // di JSON menentukan moves ditahan ke peta
            // Ibu Kota atau Region; berkas lama tanpa
            // penanda = Ibu Kota. importLayoutJson
            // memverifikasi penandanya sendiri juga.
            val targetRegion = try {
                org.json.JSONObject(text).optString("target") == "region"
            } catch (e: Exception) {
                false
            }
            val baseMoves = if (targetRegion) {
                file.simCityRegionLayoutMoves
            } else {
                file.simCityLayoutMoves
            }
            // Fondasi jalan (v1.40.0): road moves editor
            // yang sudah tertahan untuk target yang sama
            // (hanya berkas v2 yang mengubah jalan;
            // berkas v1 mempertahankannya apa adanya).
            val baseRoadMoves = if (targetRegion) {
                file.simCityRegionRoadMoves
            } else {
                file.simCityRoadMoves
            }
            val res = SimCityLayout.importLayoutJson(
                doc, text, baseMoves, targetRegion, baseRoadMoves
            )
            if (res.movedCount == 0 && res.roadMovedCount == 0) {
                showLayoutImportResult(res, staged = false)
                return@registerForActivityResult
            }
            SaveStore.file = withLayoutMoves(
                file, res.moves, unvalidated = true, region = res.region,
                roadMoves = res.roadMoves
            )
            refreshList()
            showLayoutImportResult(res, staged = true)
        } catch (e: Exception) {
            toast("Impor ditolak: ${e.message}")
        }
    }

    /**
     * Ekspor tata letak kota (v1.32.0): dokumen dibuat lewat
     * ACTION_CREATE_DOCUMENT (SAF); isi JSON disiapkan dulu
     * di pendingLayoutExportJson oleh startLayoutExport.
     */
    private val createLayoutDoc = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val json = pendingLayoutExportJson
        pendingLayoutExportJson = null
        val uri = result.data?.data
        if (result.resultCode == RESULT_OK && uri != null && json != null) {
            try {
                contentResolver.openOutputStream(uri)?.use {
                    it.write(json.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("stream keluaran tidak tersedia")
                toast(
                    "Tata letak diekspor (JSON simcity-layout) — bisa ditata " +
                        "ulang di PC lalu diimpor kembali"
                )
            } catch (e: Exception) {
                toast("Ekspor gagal: ${e.message}")
            }
        }
    }

    // File Criminal Case menunggu kunci: byte + nama + uri file
    // save yang sudah dibaca, dilanjutkan setelah user memilih
    // blank.png dari folder yang sama.
    private var pendingCcBytes: ByteArray? = null
    private var pendingCcName: String = ""
    private var pendingCcUri: Uri? = null

    private val openKeyFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val bytes = pendingCcBytes
        val name = pendingCcName
        val saveUri = pendingCcUri
        pendingCcBytes = null
        pendingCcUri = null
        if (uri == null || bytes == null || saveUri == null) return@registerForActivityResult
        try {
            val keyBytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: run { toast("Tidak bisa membaca blank.png"); return@registerForActivityResult }
            val km = CriminalCaseCrypto.parseKeyFile(keyBytes)
                ?: run { toast("blank.png tidak valid — bukan file kunci Criminal Case"); return@registerForActivityResult }
            val dec = CriminalCaseCrypto.decrypt(bytes, km)
                ?: run { toast("Decrypt gagal — blank.png ini bukan pasangan file save-nya"); return@registerForActivityResult }
            // Berhasil: simpan blank.png ini supaya file Criminal
            // Case berikutnya dari perangkat yang sama langsung
            // terbuka tanpa diminta lagi.
            CriminalCaseCrypto.saveKeyFile(this, keyBytes)
            openCriminalCaseFile(dec, bytes, name, saveUri)
        } catch (e: Exception) {
            toast("Gagal membuka file: ${e.message}")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        fileLabel = findViewById(R.id.fileLabel)
        statusLabel = findViewById(R.id.statusLabel)
        // push94 (perintah Kas 3 Des 19:54 WIB): ListView
        // daftar entri diganti RecyclerView saat runtime
        // (layout XML tidak diubah — RecyclerView mewarisi
        // posisi + LayoutParams + id yang sama). Konsekuensi
        // yang disadari: thumb fast-scroll bawaan ListView
        // tidak punya padanan bawaan di RecyclerView;
        // scrollbar vertikal standar tetap tampil.
        entryList = UiStyle.replaceWithRecyclerView(
            findViewById(R.id.entryList),
        )
        searchBox = findViewById(R.id.searchBox)

        // push108: credit aplikasi ditampilkan dari
        // vault (satu-satunya sumber teksnya) di footer
        // layar utama. Credit adalah payload publik —
        // tampil juga saat vault terkunci. Pemeriksaan
        // integritas credit (VaultNative.creditCheck)
        // baru bermakna SESUDAH brain terbuka, jadi
        // tidak dihitung di sini: sejak model runtime
        // vault mengunci dirinya sendiri (semua fungsi
        // berkunci gagal tertutup selagi brain belum
        // dibuka), dan alur aktivasi/pembukaannya
        // adalah wilayah paket aplikasi.
        findViewById<TextView>(R.id.creditLabel).text =
            try {
                VaultNative.creditText()
            } catch (t: Throwable) {
                null
            } ?: ""

        findViewById<Button>(R.id.btnOpen).setOnClickListener {
            openFile.launch(arrayOf("*/*"))
        }
        btnDecrypt = findViewById(R.id.btnDecryptAll)
        btnDecrypt.setOnClickListener { decryptAll() }
        btnSaveMain = findViewById(R.id.btnSave)
        btnSaveMain.setOnClickListener { saveFile() }
        findViewById<Button>(R.id.btnPickGame).setOnClickListener { showGamePicker() }
        // Tombol "Berkas Lain (Game Ini)" (push82,
        // perintah Kas 3 Des 14:34 WIB): dibuat terprogram
        // dan disisipkan tepat sesudah baris tombol yang
        // memuat Pilih Game di induk yang sama — layout
        // XML tidak diubah, pola yang sama dengan tombol
        // PC Simulator terprogram. Tampil hanya selama
        // berkas yang terbuka berasal dari folder game
        // katalog (dibuka lewat Pilih Game / root);
        // tampil/sembunyi mengikuti refreshList. Kliknya
        // membuka lagi daftar berkas folder game yang
        // sama (showSiblingFiles) supaya user bisa lanjut
        // mengedit berkas lain game itu tanpa mengulang
        // Pilih Game dari awal.
        val pickRow = findViewById<Button>(R.id.btnPickGame).parent as? View
        val pickParent = pickRow?.parent as? ViewGroup
        if (pickRow != null && pickParent != null) {
            val sibBtn = Button(this)
            sibBtn.text = "Berkas Lain (Game Ini)"
            sibBtn.layoutParams = ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
            try {
                sibBtn.background =
                    btnSaveMain.background?.constantState?.newDrawable(resources)?.mutate()
            } catch (e: Exception) {
                // Gaya bawaan tombol dipakai bila latar tidak bisa disalin.
            }
            sibBtn.setTextColor(btnSaveMain.currentTextColor)
            sibBtn.minimumHeight = 0
            sibBtn.minHeight = 0
            sibBtn.setPadding(dp(8), dp(8), dp(8), dp(8))
            sibBtn.visibility = View.GONE
            sibBtn.setOnClickListener { showSiblingFiles() }
            pickParent.addView(sibBtn, pickParent.indexOfChild(pickRow) + 1)
            siblingFilesBtn = sibBtn
            // Tombol "EDIT SEMUA" global (push98,
            // perintah Kas 4 Des 09:02–09:03 WIB):
            // dibuat terprogram persis pola tombol
            // Berkas Lain di atas, disisipkan tepat
            // sesudahnya di induk yang sama. Membuka
            // SATU dialog formulir gabungan berisi
            // seluruh kolom nilai yang bisa diedit dari
            // berkas yang sedang terbuka (lihat
            // EditAll) — untuk SEMUA game, termasuk
            // yang tidak punya wadah aksi sendiri.
            // Tombol yang sama juga ada di tiap wadah
            // aksi game (di bawah); tampil/sembunyi
            // tombol global ini mengikuti refreshList
            // (tampil selama ada berkas terbuka).
            val eaBtn = Button(this)
            eaBtn.text = "EDIT SEMUA"
            eaBtn.layoutParams = ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
            try {
                eaBtn.background =
                    btnSaveMain.background?.constantState?.newDrawable(resources)?.mutate()
            } catch (e: Exception) {
                // Gaya bawaan tombol dipakai bila latar tidak bisa disalin.
            }
            eaBtn.setTextColor(btnSaveMain.currentTextColor)
            eaBtn.minimumHeight = 0
            eaBtn.minHeight = 0
            eaBtn.setPadding(dp(8), dp(8), dp(8), dp(8))
            eaBtn.visibility = View.GONE
            eaBtn.setOnClickListener { showEditAllDialog() }
            pickParent.addView(eaBtn, pickParent.indexOfChild(sibBtn) + 1)
            editAllBtn = eaBtn
        }
        findViewById<Button>(R.id.btnChangelog).setOnClickListener {
            startActivity(Intent(this, ChangelogActivity::class.java))
        }
        findViewById<Button>(R.id.btnCheckUpdate).setOnClickListener { checkUpdate(manual = true) }
        pcRow = findViewById(R.id.btnPcRow)
        findViewById<Button>(R.id.btnAddItem).setOnClickListener { showPcItemPicker() }
        findViewById<Button>(R.id.btnBuildPc).setOnClickListener { confirmBuildPc() }
        // Grup aksi PC Simulator (push91, perintah Kas
        // 3 Des 20:22 WIB dari screenshot v1.65.0):
        // ketujuh tombol PC Simulator — dulu blok hijau
        // lebar-penuh bertumpuk memenuhi layar (2 tombol
        // XML di btnPcRow + 5 tombol terprogram v1.46.0–
        // v1.53.0) — kini masuk SATU grup lipat ber-header
        // "PC SIMULATOR" (keadaan awal TERTUTUP supaya
        // layar tenang) dengan grid ringkas 2 kolom pola
        // BusCo/SimCity di dalamnya. Pasangan
        // label→handler TIDAK berubah: kedua tombol XML
        // hanya DIPINDAH dari btnPcRow ke sel grid
        // (listener yang terpasang di atas tidak
        // tersentuh) dan kelima tombol terprogram dibuat
        // sebagai sel grid dengan handler yang sama
        // persis; label dipadatkan tanpa mengubah makna.
        // btnPcRow yang kosong tidak ditampilkan lagi;
        // tampil/sembunyi grup mengikuti refreshList.
        val pcParent = pcRow.parent as? ViewGroup
        if (pcParent != null) {
            val pcContainer = LinearLayout(this)
            pcContainer.orientation = LinearLayout.VERTICAL
            pcContainer.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            pcContainer.visibility = View.GONE
            pcParent.addView(pcContainer, pcParent.indexOfChild(pcRow) + 1)
            pcActionsContainer = pcContainer
            val pcBody = LinearLayout(this)
            pcBody.orientation = LinearLayout.VERTICAL
            pcBody.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            pcBody.visibility = View.GONE
            val pcHeader = TextView(this)
            pcHeader.text = "▸ PC SIMULATOR"
            pcHeader.textSize = 12f
            pcHeader.setTextColor(fileLabel.currentTextColor)
            pcHeader.setPadding(0, dp(4), 0, dp(4))
            pcHeader.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            pcHeader.setOnClickListener {
                val open = pcBody.visibility != View.VISIBLE
                pcBody.visibility = if (open) View.VISIBLE else View.GONE
                pcHeader.text = (if (open) "▾ " else "▸ ") + "PC SIMULATOR"
            }
            pcContainer.addView(pcHeader)
            pcContainer.addView(pcBody)
            // Penolong grid lokal (pola buscoGridRow/
            // buscoGridBtn): baris 2 kolom + tombol
            // kompak 13sp bergaya tombol PC rakitan.
            fun pcGridRow(topM: Int): LinearLayout {
                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                row.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                }
                pcBody.addView(row)
                return row
            }
            fun pcGridBtn(text: String, leftGap: Boolean, onClick:() -> Unit): Button {
                val b = Button(this)
                b.text = text
                b.layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f).apply {
                    if (leftGap) leftMargin = dp(6)
                }
                try {
                    b.background =
                        findViewById<Button>(R.id.btnBuildPc).background
                            ?.constantState?.newDrawable(resources)?.mutate()
                } catch (e: Exception) {
                    // Gaya bawaan tombol dipakai bila latar tidak bisa disalin.
                }
                b.setTextColor(findViewById<Button>(R.id.btnBuildPc).currentTextColor)
                b.minimumHeight = 0
                b.minHeight = 0
                b.textSize = 13f
                b.setPadding(dp(8), dp(5), dp(8), dp(5))
                b.setOnClickListener { onClick() }
                return b
            }
            fun pcGridCell(btn: Button, leftGap: Boolean) {
                btn.layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f).apply {
                    if (leftGap) leftMargin = dp(6)
                }
                btn.minimumHeight = 0
                btn.minHeight = 0
                btn.textSize = 13f
                btn.setPadding(dp(8), dp(5), dp(8), dp(5))
            }
            // Baris 1: dua tombol XML dipindah ke grid —
            // listener TIDAK berubah, hanya induk +
            // label padat + gaya sel grid.
            val btnAddItemPc = findViewById<Button>(R.id.btnAddItem)
            val btnBuildPcPc = findViewById<Button>(R.id.btnBuildPc)
            (btnAddItemPc.parent as? ViewGroup)?.removeView(btnAddItemPc)
            (btnBuildPcPc.parent as? ViewGroup)?.removeView(btnBuildPcPc)
            btnAddItemPc.text = "Tambah Item PC"
            btnBuildPcPc.text = "PC Rakitan Utuh"
            pcGridCell(btnAddItemPc, leftGap = false)
            pcGridCell(btnBuildPcPc, leftGap = true)
            val pcRow1 = pcGridRow(0)
            pcRow1.addView(btnAddItemPc)
            pcRow1.addView(btnBuildPcPc)
            pcRow.visibility = View.GONE
            // Baris 2: Tambah PC Tambang (v1.46.0) +
            // Tata Ulang Area Tambang (v1.47.0).
            val pcRow2 = pcGridRow(dp(6))
            val miningBtn = pcGridBtn("Tambah PC Tambang", leftGap = false) {
                confirmBuildMining()
            }
            pcRow2.addView(miningBtn)
            pcMiningBtn = miningBtn
            val rearrangeBtn = pcGridBtn("Tata Ulang Tambang", leftGap = true) {
                confirmRearrangeMining()
            }
            pcRow2.addView(rearrangeBtn)
            pcRearrangeBtn = rearrangeBtn
            // Baris 3: Rapikan Area Gaming (v1.49.0) +
            // Perbaiki Semua Komponen Rusak (v1.53.0).
            val pcRow3 = pcGridRow(dp(6))
            val tidyBtn = pcGridBtn("Rapikan Gaming", leftGap = false) {
                confirmTidyGaming()
            }
            pcRow3.addView(tidyBtn)
            pcTidyBtn = tidyBtn
            val repairBtn = pcGridBtn("Perbaiki Komponen Rusak", leftGap = true) {
                confirmRepairDamaged()
            }
            pcRow3.addView(repairBtn)
            pcRepairBtn = repairBtn
            // Baris 4: Tata Warnet Lantai Bawah (v1.53.0).
            val pcRow4 = pcGridRow(dp(6))
            val warnetBtn = pcGridBtn("Tata Warnet Bawah", leftGap = false) {
                confirmBuildWarnet()
            }
            pcRow4.addView(warnetBtn)
            pcWarnetBtn = warnetBtn
            val pcSpacer = View(this)
            pcSpacer.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f).apply {
                leftMargin = dp(6)
            }
            pcRow4.addView(pcSpacer)
            // Baris 5 (push98): EDIT SEMUA — formulir
            // gabungan seluruh kolom nilai berkas ini
            // (lihat EditAll). Handler bersama semua
            // tombol EDIT SEMUA di aplikasi.
            val pcRow5 = pcGridRow(dp(6))
            val pcEditAllBtn = pcGridBtn("EDIT SEMUA", leftGap = false) {
                showEditAllDialog()
            }
            pcRow5.addView(pcEditAllBtn)
            val pcSpacer5 = View(this)
            pcSpacer5.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f).apply {
                leftMargin = dp(6)
            }
            pcRow5.addView(pcSpacer5)
        }
        scRow = findViewById(R.id.btnScRow)
        findViewById<Button>(R.id.btnAddScItem).setOnClickListener { showScItemPicker() }
        // Wadah aksi SimCity (v1.32.0; diperbaiki v1.33.1;
        // dirapikan v1.36.0; diperluas v1.37.0; ditata
        // bergrup v1.52.0): tombol-tombol SimCity tinggal
        // di SATU kontainer vertikal terprogram yang
        // disisipkan TEPAT DI BAWAH baris SimCity
        // (btnScRow) di kontainer vertikal induknya,
        // berjudul kecil "SIMCITY", berisi grid 2 kolom
        // berbobot sama dalam grup berlabel (v1.52.0,
        // permintaan Kas 2 Des 20:48 WIB): "ITEM &
        // GUDANG", "KOTA" (plus tombol Buka Semua Area
        // lebar penuh di tengahnya), "PERANG & PAS",
        // dan "PERCOBAAN" (tombol tag segmentasi
        // berwarna pembeda, lebar penuh). Tombol Tambah
        // Item (btnAddScItem dari XML) dipindah dari
        // btnScRow ke sel grid pertama; handler-nya
        // tidak berubah.
        // Grup bisa dilipat (v1.54.0): header grup
        // adalah baris yang bisa ditekan (penanda
        // ▸/▾) yang menukar visibilitas badan grup —
        // janji ke Kas 2 Des 21:45 WIB sesudah grup
        // berlabel v1.52.0 ternyata membuat layar
        // tetap penuh. Keadaan awal: grup pertama
        // terbuka, tiga grup lain tertutup.
        // Pelajaran bug v1.32.0 tetap dijaga: setiap tombol
        // menerima LayoutParams BARU yang sesuai induk
        // barunya (lebar 0dp + weight 1 di baris grid,
        // MATCH_PARENT untuk judul dan tombol lebar penuh,
        // dan wadahnya sendiri MATCH_PARENT di induk utama)
        // — params salinan dari induk lama pernah membuat
        // tombol ber-width 0dp dan tak terlihat (v1.33.1).
        // Tampil/sembunyi mengikuti scRow lewat refreshList
        // — layout XML tidak diubah.
        val scBtn = findViewById<Button>(R.id.btnAddScItem)
        val rootParent = scRow.parent as? ViewGroup
        if (rootParent != null) {
            val density = resources.displayMetrics.density
            fun dp(v: Int): Int = (v * density).toInt()
            fun copyScStyle(b: Button) {
                try {
                    b.background =
                        scBtn.background?.constantState?.newDrawable(resources)?.mutate()
                } catch (e: Exception) {
                    // Gaya bawaan tombol dipakai bila latar tidak bisa disalin.
                }
                b.setTextColor(scBtn.currentTextColor)
            }
            val container = LinearLayout(this)
            container.orientation = LinearLayout.VERTICAL
            container.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            container.visibility = View.GONE
            rootParent.addView(container, rootParent.indexOfChild(scRow) + 1)
            scActionsContainer = container
            val scTitle = TextView(this)
            scTitle.text = "SIMCITY"
            scTitle.textSize = 12f
            scTitle.setTextColor(fileLabel.currentTextColor)
            scTitle.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            container.addView(scTitle)
            // Tombol EDIT SEMUA (push98): lebar penuh
            // tepat di bawah judul — formulir gabungan
            // seluruh kolom nilai berkas ini (lihat
            // EditAll). Selalu tampil selama wadahnya
            // tampil (wadah digerbang refreshList
            // mengikuti file SimCity), jadi tidak ikut
            // pola GONE per tombol gridBtn di bawah.
            val scEditAllBtn = Button(this)
            scEditAllBtn.text = "EDIT SEMUA"
            scEditAllBtn.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            copyScStyle(scEditAllBtn)
            scEditAllBtn.minimumHeight = 0
            scEditAllBtn.minHeight = 0
            scEditAllBtn.setPadding(dp(8), dp(5), dp(8), dp(5))
            scEditAllBtn.setOnClickListener { showEditAllDialog() }
            container.addView(scEditAllBtn)
            fun gridRow(parent: ViewGroup, topM: Int): LinearLayout {
                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                row.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                }
                parent.addView(row)
                return row
            }
            fun gridBtn(text: String, leftGap: Boolean, onClick:() -> Unit): Button {
                val b = Button(this)
                b.text = text
                b.layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f).apply {
                    if (leftGap) leftMargin = dp(6)
                }
                copyScStyle(b)
                // Kompak: tanpa tinggi minimum bawaan
                // tombol dan padding vertikal ramping
                // (v1.54.0: 8dp -> 5dp, ±60%).
                b.minimumHeight = 0
                b.minHeight = 0
                b.setPadding(dp(8), dp(5), dp(8), dp(5))
                b.visibility = View.GONE
                b.setOnClickListener { onClick() }
                return b
            }
            // Penataan grup v1.52.0 (permintaan Kas
            // 2 Des 20:48 WIB): tombol-tombol yang sama
            // dikelompokkan berlabel — logika/handler
            // tiap tombol TIDAK berubah, hanya susunan.
            // Grup bisa dilipat (v1.54.0): fungsi ini
            // membuat header grup (baris teks berpenanda
            // ▸/▾ yang bisa ditekan) + badan grup
            // (LinearLayout pembungkus semua anggota
            // grup) dan mengembalikan badannya. Menekan
            // header menukar visibilitas badan
            // (GONE/VISIBLE) + penandanya. refreshList
            // hanya menyentuh visibilitas per tombol di
            // dalam badan dan visibilitas wadah luar,
            // jadi keadaan lipat tidak ditimpa refresh;
            // keadaan redup/nonaktif tombol maksimal
            // tetap persis seperti sebelumnya. Keadaan
            // lipat hanya di memori tampilan.
            fun groupHeader(text: String, topM: Int, expanded: Boolean): LinearLayout {
                val body = LinearLayout(this)
                body.orientation = LinearLayout.VERTICAL
                body.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT)
                body.visibility = if (expanded) View.VISIBLE else View.GONE
                val t = TextView(this)
                t.text = (if (expanded) "▾ " else "▸ ") + text
                t.textSize = 11f
                t.setTextColor(fileLabel.currentTextColor)
                t.alpha = 0.65f
                t.setPadding(0, dp(4), 0, dp(4))
                t.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                    bottomMargin = dp(4)
                }
                t.setOnClickListener {
                    val open = body.visibility != View.VISIBLE
                    body.visibility = if (open) View.VISIBLE else View.GONE
                    t.text = (if (open) "▾ " else "▸ ") + text
                }
                container.addView(t)
                container.addView(body)
                return body
            }
            // GRUP "ITEM & GUDANG": Tambah Item, Suntik
            // Item 999, Kapasitas Gudang Kota, Gudang
            // Material Maksimal, Gudang Omega Maksimal.
            val bodyItem = groupHeader("ITEM & GUDANG", 0, true)
            val row1 = gridRow(bodyItem, 0)
            // Sel pertama grid: tombol Tambah Item dari XML
            // dipindah ke sini dari btnScRow (params lama
            // dibuang, diganti params baris grid).
            (scBtn.parent as? ViewGroup)?.removeView(scBtn)
            scBtn.text = "Tambah Item"
            scBtn.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f)
            scBtn.minimumHeight = 0
            scBtn.minHeight = 0
            scBtn.setPadding(dp(8), dp(5), dp(8), dp(5))
            row1.addView(scBtn)
            val bInject = gridBtn("Suntik Item 999", leftGap = true) { stageInjectAllItems() }
            row1.addView(bInject)
            injectItemsBtn = bInject
            val row2 = gridRow(bodyItem, dp(6))
            val bCap = gridBtn("Kapasitas Gudang Kota", leftGap = false) { stageCityStorageCapacity() }
            row2.addView(bCap)
            storageCapacityBtn = bCap
            val bMat = gridBtn("Gudang Material Maksimal", leftGap = true) { stageMaterialStorageMax() }
            row2.addView(bMat)
            materialStorageBtn = bMat
            val row3 = gridRow(bodyItem, dp(6))
            val bOmega = gridBtn("Gudang Omega Maksimal", leftGap = false) { stageOmegaStorageMax() }
            row3.addView(bOmega)
            omegaStorageBtn = bOmega
            // GRUP "KOTA": Bangunan Langka, Semua Jalan
            // Maksimal, Semua Area (lebar penuh),
            // Cadangan Kota, Editor Tata Letak.
            val bodyKota = groupHeader("KOTA", dp(12), false)
            val row4 = gridRow(bodyKota, 0)
            val bRare = gridBtn("Bangunan Langka (99)", leftGap = false) { stageRareBuildings() }
            row4.addView(bRare)
            rareBuildingsBtn = bRare
            val bRoads = gridBtn("Semua Jalan Maksimal", leftGap = true) { stageAllRoadsMax() }
            row4.addView(bRoads)
            roadsMaxBtn = bRoads
            // Tombol area tetap SATU baris lebar penuh;
            // teks dan keadaan terkuncinya ("SEMUA AREA
            // SUDAH TERBUKA") diatur refreshList seperti
            // sebelumnya.
            val bAreas = Button(this)
            bAreas.text = "BUKA SEMUA AREA EKSPANSI"
            bAreas.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            }
            copyScStyle(bAreas)
            // Ramping seperti tombol grup lain (v1.54.0).
            bAreas.minimumHeight = 0
            bAreas.minHeight = 0
            bAreas.setPadding(dp(8), dp(5), dp(8), dp(5))
            bAreas.visibility = View.GONE
            bAreas.setOnClickListener { stageOpenAllAreas() }
            bodyKota.addView(bAreas)
            openAreasBtn = bAreas
            val row5 = gridRow(bodyKota, dp(6))
            val bBackup = gridBtn("Cadangan Kota", leftGap = false) { showCityBackupDialog() }
            row5.addView(bBackup)
            cityBackupBtn = bBackup
            val btn = gridBtn("Editor Tata Letak", leftGap = true) { showCityLayoutEditor() }
            row5.addView(btn)
            layoutBtn = btn
            // GRUP "PERANG & PAS": Kartu Perang, Energi
            // Perang Penuh, Menara Vu Maksimal, Pas Vu
            // Maksimal, Buka Pas Wali Kota, Token
            // Musiman, Templat. (Menara Vu tidak disebut
            // Kas di daftar grupnya; ditaruh di sini
            // bersama keluarga Vu — Pas Vu.)
            val bodyWar = groupHeader("PERANG & PAS", dp(12), false)
            val row6 = gridRow(bodyWar, 0)
            val bWar = gridBtn("Kartu Perang (5)", leftGap = false) { stageWarCards() }
            row6.addView(bWar)
            warCardsBtn = bWar
            val bWarEnergy = gridBtn("Energi Perang Penuh", leftGap = true) { stageWarEnergyFull() }
            row6.addView(bWarEnergy)
            warEnergyBtn = bWarEnergy
            val row7 = gridRow(bodyWar, dp(6))
            val bVu = gridBtn("Menara Vu Maksimal", leftGap = false) { stageVuTowerMax() }
            row7.addView(bVu)
            vuTowerBtn = bVu
            val bVuPass = gridBtn("Pas Vu Maksimal (Percobaan)", leftGap = true) { stageVuPassMax() }
            row7.addView(bVuPass)
            vuPassBtn = bVuPass
            val row8 = gridRow(bodyWar, dp(6))
            val bPass = gridBtn("Buka Pas Wali Kota", leftGap = false) { stageMayorPassOpen() }
            row8.addView(bPass)
            mayorPassBtn = bPass
            val bCounter = gridBtn("Token Musiman", leftGap = true) { showCounterEditor() }
            row8.addView(bCounter)
            counterEditorBtn = bCounter
            val row9 = gridRow(bodyWar, dp(6))
            val bTpl = gridBtn("Templat", leftGap = false) { showTemplateChooser() }
            row9.addView(bTpl)
            templateBtn = bTpl
            // GRUP "PERCOBAAN" (v1.52.0): tombol tag
            // segmentasi — warna pembeda merah tua +
            // teks putih supaya tidak tertukar tombol
            // biasa; lebar penuh di bawah semua grup.
            val bodyTrial = groupHeader("PERCOBAAN", dp(12), false)
            val bTag = Button(this)
            bTag.text = "Tag FraudUser → NonFraudUser (Percobaan)"
            bTag.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            bTag.background = GradientDrawable().apply {
                setColor(Color.rgb(142, 36, 36))
                setCornerRadius(dp(6).toFloat())
            }
            bTag.setTextColor(Color.WHITE)
            bTag.minimumHeight = 0
            bTag.minHeight = 0
            bTag.setPadding(dp(8), dp(6), dp(8), dp(6))
            bTag.visibility = View.GONE
            bTag.setOnClickListener { stageTagRewrite() }
            bodyTrial.addView(bTag)
            scTagBtn = bTag
            // Wadah aksi OTR 2 (v1.42.0): kontainer
            // terprogram sejajar wadah SimCity, disisipkan
            // tepat sesudahnya di induk yang sama —
            // judul kecil "OTR 2" + tiga tombol lebar
            // penuh (paket mata uang/material, Platinum,
            // kendaraan percobaan). Params BARU per
            // tampilan (pelajaran v1.33.1). Tampil/
            // sembunyi + keadaan terkunci diatur
            // refreshList mengikuti file OTR 2.
            val otrContainer = LinearLayout(this)
            otrContainer.orientation = LinearLayout.VERTICAL
            otrContainer.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            otrContainer.visibility = View.GONE
            rootParent.addView(otrContainer, rootParent.indexOfChild(container) + 1)
            otrActionsContainer = otrContainer
            val otrTitle = TextView(this)
            otrTitle.text = "OTR 2"
            otrTitle.textSize = 12f
            otrTitle.setTextColor(fileLabel.currentTextColor)
            otrTitle.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            otrContainer.addView(otrTitle)
            fun otrBtn(text: String, topM: Int, onClick:() -> Unit): Button {
                val b = Button(this)
                b.text = text
                b.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                }
                copyScStyle(b)
                b.minimumHeight = 0
                b.minHeight = 0
                b.setPadding(dp(8), dp(8), dp(8), dp(8))
                b.visibility = View.GONE
                b.setOnClickListener { onClick() }
                otrContainer.addView(b)
                return b
            }
            otrCurrMaxBtn = otrBtn("Semua Mata Uang & Material Maksimal", 0) {
                stageOtrCurrenciesMax()
            }
            otrPlatinumMaxBtn = otrBtn("Platinum Maksimal", dp(6)) {
                stageOtrPlatinumMax()
            }
            otrVehiclesBtn = otrBtn("Buka Semua Kendaraan (Percobaan)", dp(6)) {
                stageOtrVehiclesTrial()
            }
            // Tombol EDIT SEMUA (push98): formulir
            // gabungan seluruh kolom nilai berkas ini
            // (lihat EditAll). otrBtn memulai tombolnya
            // GONE untuk saklar per tombol refreshList;
            // tombol ini tidak disaklar per tombol —
            // wadahnya sendiri yang digerbang file OTR,
            // jadi langsung ditampilkan.
            otrBtn("EDIT SEMUA", dp(6)) {
                showEditAllDialog()
            }.visibility = View.VISIBLE
            // Wadah aksi Bus Company Manager (game
            // ke-20): sejajar wadah OTR 2. Susunan awal
            // (v1.61.0/v1.62.0): judul kecil + delapan
            // tombol lebar penuh bertumpuk — Kas protes
            // 3 Des 16:52 WIB tombolnya balok raksasa
            // tidak tertata ("lagi lagi gak di tata
            // rapih tombol nya", keluhan berulang pola
            // SimCity dulu). push86 (v1.63.0): ditata
            // ulang MENGIKUTI POLA GRUP SIMCITY — grup
            // bisa dilipat berheader "BUS COMPANY
            // MANAGER" (penanda ▸/▾, ditekan buka/
            // tutup) berisi GRID KOMPAK 2 kolom tombol
            // ramping. Keadaan awal TERBUKA: wadah ini
            // hanya tampil saat file BusCo sedang
            // dibuka, jadi grupnya memang grup game
            // aktif. HANYA tata letak: kedelapan
            // handler/dialog persis v1.62.0, tidak ada
            // logika yang berubah. Tampil/sembunyi
            // wadah diatur refreshList mengikuti file
            // BusCo; keadaan lipat hanya di memori
            // tampilan (seperti grup SimCity).
            val buscoContainer = LinearLayout(this)
            buscoContainer.orientation = LinearLayout.VERTICAL
            buscoContainer.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            buscoContainer.visibility = View.GONE
            rootParent.addView(buscoContainer, rootParent.indexOfChild(container) + 1)
            buscoActionsContainer = buscoContainer
            // Penolong grid: salinan pola gridRow/
            // gridBtn/groupHeader SimCity di atas,
            // disesuaikan ke wadah ini. Beda dari
            // gridBtn SimCity: tombol BusCo TIDAK
            // mulai GONE (tidak ada saklar per tombol
            // di refreshList — wadahnya yang disaklar)
            // dan tidak menyalin gaya scBtn (tombol
            // BusCo selalu bergaya bawaan).
            fun buscoGridRow(parent: ViewGroup, topM: Int): LinearLayout {
                val row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                row.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                }
                parent.addView(row)
                return row
            }
            fun buscoGridBtn(text: String, leftGap: Boolean, onClick:() -> Unit): Button {
                val b = Button(this)
                b.text = text
                b.layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f).apply {
                    if (leftGap) leftMargin = dp(6)
                }
                // Kompak seperti tombol grup SimCity:
                // tanpa tinggi minimum bawaan tombol,
                // padding vertikal ramping, teks
                // sedikit lebih kecil dari tombol
                // utama aplikasi.
                b.minimumHeight = 0
                b.minHeight = 0
                b.textSize = 13f
                b.setPadding(dp(8), dp(5), dp(8), dp(5))
                b.setOnClickListener { onClick() }
                return b
            }
            fun buscoGroupHeader(text: String, topM: Int, expanded: Boolean): LinearLayout {
                val body = LinearLayout(this)
                body.orientation = LinearLayout.VERTICAL
                body.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT)
                body.visibility = if (expanded) View.VISIBLE else View.GONE
                val t = TextView(this)
                t.text = (if (expanded) "▾ " else "▸ ") + text
                t.textSize = 11f
                t.setTextColor(fileLabel.currentTextColor)
                t.alpha = 0.65f
                t.setPadding(0, dp(4), 0, dp(4))
                t.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                    bottomMargin = dp(4)
                }
                t.setOnClickListener {
                    val open = body.visibility != View.VISIBLE
                    body.visibility = if (open) View.VISIBLE else View.GONE
                    t.text = (if (open) "▾ " else "▸ ") + text
                }
                buscoContainer.addView(t)
                buscoContainer.addView(body)
                return body
            }
            val buscoBody = buscoGroupHeader("BUS COMPANY MANAGER", 0, true)
            // Baris EDIT SEMUA (push98): formulir
            // gabungan seluruh kolom nilai berkas ini
            // (lihat EditAll) + sel kosong penyeimbang
            // grid 2 kolom.
            val bcRow0 = buscoGridRow(buscoBody, 0)
            bcRow0.addView(buscoGridBtn("EDIT SEMUA", leftGap = false) {
                showEditAllDialog()
            })
            val bcSpacer0 = View(this)
            bcSpacer0.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f).apply {
                leftMargin = dp(6)
            }
            bcRow0.addView(bcSpacer0)
            val bcRow1 = buscoGridRow(buscoBody, dp(6))
            val bcCash = buscoGridBtn("Cash Maksimal", leftGap = false) {
                stageBusCoCashMax()
            }
            bcRow1.addView(bcCash)
            busCoCashMaxBtn = bcCash
            val bcRep = buscoGridBtn("Reputasi Maksimal", leftGap = true) {
                stageBusCoReputationMax()
            }
            bcRow1.addView(bcRep)
            busCoRepMaxBtn = bcRep
            // Aksi struktural BusCo (push79): tambah bus/
            // cabang, upgrade maksimal, servis, auto-set —
            // semantik game asli (BusCoOps), diterapkan ke
            // dokumen kerja lalu file diikat ulang; tertulis
            // ke disk saat Simpan File.
            val bcRow2 = buscoGridRow(buscoBody, dp(6))
            bcRow2.addView(buscoGridBtn("Tambah Bus", leftGap = false) {
                showBusCoAddBusPicker()
            })
            bcRow2.addView(buscoGridBtn("Tambah Cabang", leftGap = true) {
                showBusCoAddBranchPicker()
            })
            val bcRow3 = buscoGridRow(buscoBody, dp(6))
            bcRow3.addView(buscoGridBtn("Upgrade Semua Maksimal", leftGap = false) {
                confirmBusCoUpgradeAll()
            })
            bcRow3.addView(buscoGridBtn("Servis Semua Bus", leftGap = true) {
                applyBusCoOps("service_all")
            })
            val bcRow4 = buscoGridRow(buscoBody, dp(6))
            bcRow4.addView(buscoGridBtn("Auto-Set Semua Bus", leftGap = false) {
                applyBusCoOps("auto_set_all")
            })
            bcRow4.addView(buscoGridBtn("Lengkapi Semua Pool", leftGap = true) {
                showBusCoFillPicker()
            })
            // Wadah aksi Cooking Fever (game ke-21):
            // sejajar wadah BusCo — judul kecil
            // "COOKING FEVER" + dua sub-grup bisa
            // dilipat pola SimCity (v1.54.0): "STATUS
            // & PERINGATAN" (satu tombol kompak, bukan
            // balok lebar penuh) dan "LEVEL AKUN —
            // TOMBOL INSTAN" (push90, grid ringkas
            // pola BusCo). Level Akun adalah
            // SATU-SATUNYA field game ini yang terbukti
            // bisa diedit (lihat CookingSave); field
            // progres/bintang/skor/mata uang tidak ada
            // wadahnya di berkas lokal — tidak ada
            // tombol untuk itu. Tampil/sembunyi diatur
            // refreshList mengikuti file Cooking;
            // sub-grup Level Akun hanya tampil untuk
            // berkas MAIN (mengikuti entri
            // cooking/levelAkun).
            val cookingContainer = LinearLayout(this)
            cookingContainer.orientation = LinearLayout.VERTICAL
            cookingContainer.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            cookingContainer.visibility = View.GONE
            rootParent.addView(cookingContainer, rootParent.indexOfChild(buscoContainer) + 1)
            cookingActionsContainer = cookingContainer
            val cookingTitle = TextView(this)
            cookingTitle.text = "COOKING FEVER"
            cookingTitle.textSize = 12f
            cookingTitle.setTextColor(fileLabel.currentTextColor)
            cookingTitle.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            cookingContainer.addView(cookingTitle)
            // Baris EDIT SEMUA (push98): formulir
            // gabungan seluruh kolom nilai berkas ini
            // (lihat EditAll) + sel kosong penyeimbang
            // grid 2 kolom (pola buscoGridRow di atas).
            val ckEditAllRow = buscoGridRow(cookingContainer, 0)
            ckEditAllRow.addView(buscoGridBtn("EDIT SEMUA", leftGap = false) {
                showEditAllDialog()
            })
            val ckEditAllSpacer = View(this)
            ckEditAllSpacer.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f).apply {
                leftMargin = dp(6)
            }
            ckEditAllRow.addView(ckEditAllSpacer)
            val cookingBody = LinearLayout(this)
            cookingBody.orientation = LinearLayout.VERTICAL
            cookingBody.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            cookingBody.visibility = View.VISIBLE
            val cookingHeader = TextView(this)
            cookingHeader.text = "▾ STATUS & PERINGATAN"
            cookingHeader.textSize = 11f
            cookingHeader.setTextColor(fileLabel.currentTextColor)
            cookingHeader.alpha = 0.65f
            cookingHeader.setPadding(0, dp(4), 0, dp(4))
            cookingHeader.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(4)
            }
            cookingHeader.setOnClickListener {
                val open = cookingBody.visibility != View.VISIBLE
                cookingBody.visibility = if (open) View.VISIBLE else View.GONE
                cookingHeader.text =
                    (if (open) "▾ " else "▸ ") + "STATUS & PERINGATAN"
            }
            cookingContainer.addView(cookingHeader)
            cookingContainer.addView(cookingBody)
            val cookingWarnBtn = Button(this)
            cookingWarnBtn.text = "Peringatan & Batas Editor"
            cookingWarnBtn.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            cookingWarnBtn.minimumHeight = 0
            cookingWarnBtn.minHeight = 0
            cookingWarnBtn.setPadding(dp(8), dp(5), dp(8), dp(5))
            cookingWarnBtn.setOnClickListener { showCookingWarning() }
            cookingBody.addView(cookingWarnBtn)
            // Sub-grup tombol instan Level Akun
            // (push90): pola grup lipat yang sama
            // seperti STATUS & PERINGATAN di atas,
            // berisi grid ringkas 2 kolom pola BusCo
            // (buscoGridRow/buscoGridBtn — fungsi
            // lokal yang sama). Kelima tombol hanya
            // MENAHAN nilai entri cooking/levelAkun
            // (stageCookingLevelPreset /
            // stageCookingLevelPlusOne); tertulis
            // saat Simpan File lewat jalur entri
            // biasa — dialog peringatan kuat saat
            // simpan dan sinkron pasangan slot tetap
            // berlaku. Bungkus grup disimpan ke
            // cookingLevelGroup; refreshList hanya
            // menampilkannya untuk berkas MAIN.
            val cookingLevelWrap = LinearLayout(this)
            cookingLevelWrap.orientation = LinearLayout.VERTICAL
            cookingLevelWrap.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            cookingContainer.addView(cookingLevelWrap)
            cookingLevelGroup = cookingLevelWrap
            val cookingLevelBody = LinearLayout(this)
            cookingLevelBody.orientation = LinearLayout.VERTICAL
            cookingLevelBody.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            cookingLevelBody.visibility = View.VISIBLE
            val cookingLevelHeader = TextView(this)
            cookingLevelHeader.text = "▾ LEVEL AKUN — TOMBOL INSTAN"
            cookingLevelHeader.textSize = 11f
            cookingLevelHeader.setTextColor(fileLabel.currentTextColor)
            cookingLevelHeader.alpha = 0.65f
            cookingLevelHeader.setPadding(0, dp(4), 0, dp(4))
            cookingLevelHeader.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
                bottomMargin = dp(4)
            }
            cookingLevelHeader.setOnClickListener {
                val open = cookingLevelBody.visibility != View.VISIBLE
                cookingLevelBody.visibility = if (open) View.VISIBLE else View.GONE
                cookingLevelHeader.text =
                    (if (open) "▾ " else "▸ ") + "LEVEL AKUN — TOMBOL INSTAN"
            }
            cookingLevelWrap.addView(cookingLevelHeader)
            cookingLevelWrap.addView(cookingLevelBody)
            val ckRow1 = buscoGridRow(cookingLevelBody, 0)
            ckRow1.addView(buscoGridBtn("Level +1", leftGap = false) {
                stageCookingLevelPlusOne()
            })
            ckRow1.addView(buscoGridBtn("Level 10", leftGap = true) {
                stageCookingLevelPreset(10)
            })
            val ckRow2 = buscoGridRow(cookingLevelBody, dp(6))
            ckRow2.addView(buscoGridBtn("Level 25", leftGap = false) {
                stageCookingLevelPreset(25)
            })
            ckRow2.addView(buscoGridBtn("Level 50", leftGap = true) {
                stageCookingLevelPreset(50)
            })
            val ckRow3 = buscoGridRow(cookingLevelBody, dp(6))
            ckRow3.addView(buscoGridBtn("Level 100 (Maks)", leftGap = false) {
                stageCookingLevelPreset(100)
            })
            val ckSpacer = View(this)
            ckSpacer.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f).apply {
                leftMargin = dp(6)
            }
            ckRow3.addView(ckSpacer)
            // Wadah aksi Orang Susah Simulator (game
            // ke-22, push91): sejajar wadah Cooking,
            // disisipkan tepat sesudahnya — judul kecil
            // "ORANG SUSAH SIMULATOR" + grup lipat per
            // kategori (pola grup Cooking di atas) dengan
            // grid ringkas 2 kolom pola BusCo
            // (buscoGridRow/buscoGridBtn). Grup pertama
            // terbuka, sisanya tertutup supaya layar
            // ringkas. Tombol menahan operasi
            // (stageOrangSusahOp) atau nilai entri
            // (stageOrangSusahEntry) — tertulis saat
            // Simpan File lewat OrangSusahSave.build.
            // Tampil/sembunyi diatur refreshList: hanya
            // untuk berkas profil (kind PROFILE);
            // death-history/cash-aid tidak berwadah.
            val osContainer = LinearLayout(this)
            osContainer.orientation = LinearLayout.VERTICAL
            osContainer.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            osContainer.visibility = View.GONE
            rootParent.addView(osContainer, rootParent.indexOfChild(cookingContainer) + 1)
            orangSusahActionsContainer = osContainer
            val osTitle = TextView(this)
            osTitle.text = "ORANG SUSAH SIMULATOR"
            osTitle.textSize = 12f
            osTitle.setTextColor(fileLabel.currentTextColor)
            osTitle.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            osContainer.addView(osTitle)
            // Penolong grup lipat lokal (pola header
            // Cooking): header bisa ditekan, badan
            // berisi grid tombol kategori itu.
            fun osGroup(title: String, expanded: Boolean): LinearLayout {
                val body = LinearLayout(this)
                body.orientation = LinearLayout.VERTICAL
                body.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT)
                body.visibility = if (expanded) View.VISIBLE else View.GONE
                val header = TextView(this)
                header.text = (if (expanded) "▾ " else "▸ ") + title
                header.textSize = 11f
                header.setTextColor(fileLabel.currentTextColor)
                header.alpha = 0.65f
                header.setPadding(0, dp(4), 0, dp(4))
                header.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(4)
                }
                header.setOnClickListener {
                    val open = body.visibility != View.VISIBLE
                    body.visibility = if (open) View.VISIBLE else View.GONE
                    header.text = (if (open) "▾ " else "▸ ") + title
                }
                osContainer.addView(header)
                osContainer.addView(body)
                return body
            }
            val osMoneyBody = osGroup("UANG & PENGHASILAN", true)
            val osRow1 = buscoGridRow(osMoneyBody, 0)
            osRow1.addView(buscoGridBtn("Uang Maksimal", leftGap = false) {
                stageOrangSusahEntry("os/money", "999999999")
            })
            osRow1.addView(buscoGridBtn("Vital Penuh", leftGap = true) {
                stageOrangSusahVitalsFull()
            })
            // Tombol Edit Info Player (push94, perintah
            // Kas 3 Des 21:06 + 21:31 WIB): satu tombol
            // khusus panel info pemain — HP, Energi,
            // Nutrisi, Dehidrasi, Stamina satu-satu +
            // Total halal + Total haram + total curian,
            // tiap stat menampilkan rentang sahnya di
            // dialog. Nilai ditahan sebagai edit entri
            // (tertulis saat Simpan File).
            val osRowInfo = buscoGridRow(osMoneyBody, dp(6))
            osRowInfo.addView(buscoGridBtn("Edit Info Player", leftGap = false) {
                showOrangSusahInfoPlayerDialog()
            })
            // Tombol EDIT SEMUA (push98, perintah Kas
            // 4 Des 09:02–09:03 WIB — berawal dari panel
            // game ini): formulir gabungan SELURUH kolom
            // nilai berkas ini dalam satu dialog, bukan
            // per grup seperti Edit Info Player (lihat
            // EditAll). Sel kedua penyeimbang grid.
            val osRowEditAll = buscoGridRow(osMoneyBody, dp(6))
            osRowEditAll.addView(buscoGridBtn("EDIT SEMUA", leftGap = false) {
                showEditAllDialog()
            })
            val osEditAllSpacer = View(this)
            osEditAllSpacer.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f).apply {
                leftMargin = dp(6)
            }
            osRowEditAll.addView(osEditAllSpacer)
            val osDebtBody = osGroup("UTANG", false)
            val osRow2 = buscoGridRow(osDebtBody, 0)
            osRow2.addView(buscoGridBtn("Nol-kan Semua Utang", leftGap = false) {
                stageOrangSusahOp(OrangSusahSave.Op.ZeroDebts)
            })
            osRow2.addView(buscoGridBtn("Pinjol Lunas", leftGap = true) {
                stageOrangSusahOp(OrangSusahSave.Op.PinjolSettled)
            })
            val osItemBody = osGroup("ITEM", false)
            val osRow3 = buscoGridRow(osItemBody, 0)
            osRow3.addView(buscoGridBtn("Tambah Item", leftGap = false) {
                showOrangSusahAddItemPicker()
            })
            osRow3.addView(buscoGridBtn("Batu Bacan +24 Jam (Percobaan)", leftGap = true) {
                stageOrangSusahOp(OrangSusahSave.Op.ExtendBacan)
            })
            val osPoliceBody = osGroup("STATUS POLISI", false)
            val osRow4 = buscoGridRow(osPoliceBody, 0)
            osRow4.addView(buscoGridBtn("Bersihkan Status Polisi (Percobaan)", leftGap = false) {
                stageOrangSusahOp(OrangSusahSave.Op.ClearPolice)
            })
            osRow4.addView(buscoGridBtn("Jagoan Wilayah (Duel 10+)", leftGap = true) {
                stageOrangSusahDuelChampion()
            })
            val osOtherBody = osGroup("LAINNYA", false)
            val osWarnBtn = Button(this)
            osWarnBtn.text = "Peringatan & Batas Editor"
            osWarnBtn.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            osWarnBtn.minimumHeight = 0
            osWarnBtn.minHeight = 0
            osWarnBtn.setPadding(dp(8), dp(5), dp(8), dp(5))
            osWarnBtn.setOnClickListener { showOrangSusahWarning() }
            osOtherBody.addView(osWarnBtn)
            // Wadah aksi Plants vs. Zombies 2 (game
            // ke-23, push92): sejajar wadah Orang Susah,
            // disisipkan tepat sesudahnya — judul kecil
            // "PLANTS VS. ZOMBIES 2" + grup lipat per
            // kategori (pola grup Orang Susah) dengan
            // grid ringkas 2 kolom pola BusCo. Perintah
            // Kas 3 Des 20:15 WIB: edit level WAJIB
            // lewat tombol/toggle tersendiri — grup
            // DUNIA & LEVEL dan grup TANAMAN sama-sama
            // memuat toggle "Mode Edit Level" (dua
            // CheckBox yang diselaraskan
            // refreshPvz2LevelGate); selama MATI semua
            // tombol level nonaktif/abu-abu dan entri
            // level tanaman terkunci. Tampil/sembunyi
            // per grup diatur refreshList mengikuti
            // jenis berkas: pp/snapshot -> TANAMAN +
            // POWERUP; local_profiles -> DUNIA & LEVEL;
            // global_save_data -> FITUR & GERBANG;
            // draper/loot -> tanpa wadah.
            val pvz2Container = LinearLayout(this)
            pvz2Container.orientation = LinearLayout.VERTICAL
            pvz2Container.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            pvz2Container.visibility = View.GONE
            rootParent.addView(pvz2Container, rootParent.indexOfChild(osContainer) + 1)
            pvz2ActionsContainer = pvz2Container
            val pvz2Title = TextView(this)
            pvz2Title.text = "PLANTS VS. ZOMBIES 2"
            pvz2Title.textSize = 12f
            pvz2Title.setTextColor(fileLabel.currentTextColor)
            pvz2Title.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            pvz2Container.addView(pvz2Title)
            // Tombol EDIT SEMUA (push98): formulir
            // gabungan seluruh kolom nilai berkas ini
            // (lihat EditAll) — ditambahkan di sini,
            // sebelum grup-grup di bawah, supaya selalu
            // tepat di bawah judul. pvz2WideBtn baru
            // terdefinisi di bawah; tombol ini dibangun
            // manual dengan gaya yang sama.
            val pvz2EditAllBtn = Button(this)
            pvz2EditAllBtn.text = "EDIT SEMUA"
            pvz2EditAllBtn.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            pvz2EditAllBtn.minimumHeight = 0
            pvz2EditAllBtn.minHeight = 0
            pvz2EditAllBtn.setPadding(dp(8), dp(5), dp(8), dp(5))
            pvz2EditAllBtn.setOnClickListener { showEditAllDialog() }
            pvz2Container.addView(pvz2EditAllBtn)
            // Penolong grup lipat lokal (pola osGroup,
            // dibungkus satu wadah per grup supaya
            // refreshList bisa menyembunyikan header +
            // badan sekaligus per jenis berkas).
            // Mengembalikan (wadah grup, badan grup).
            fun pvz2Group(title: String, expanded: Boolean): Pair<LinearLayout, LinearLayout> {
                val wrap = LinearLayout(this)
                wrap.orientation = LinearLayout.VERTICAL
                wrap.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT)
                val body = LinearLayout(this)
                body.orientation = LinearLayout.VERTICAL
                body.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT)
                body.visibility = if (expanded) View.VISIBLE else View.GONE
                val header = TextView(this)
                header.text = (if (expanded) "▾ " else "▸ ") + title
                header.textSize = 11f
                header.setTextColor(fileLabel.currentTextColor)
                header.alpha = 0.65f
                header.setPadding(0, dp(4), 0, dp(4))
                header.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(4)
                }
                header.setOnClickListener {
                    val open = body.visibility != View.VISIBLE
                    body.visibility = if (open) View.VISIBLE else View.GONE
                    header.text = (if (open) "▾ " else "▸ ") + title
                }
                wrap.addView(header)
                wrap.addView(body)
                pvz2Container.addView(wrap)
                return wrap to body
            }
            fun pvz2Note(text: String): TextView {
                val t = TextView(this)
                t.text = text
                t.textSize = 11f
                t.setTextColor(fileLabel.currentTextColor)
                t.alpha = 0.65f
                t.setPadding(0, dp(2), 0, dp(6))
                t.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT)
                return t
            }
            fun pvz2WideBtn(text: String, onClick:() -> Unit): Button {
                val b = Button(this)
                b.text = text
                b.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT)
                b.minimumHeight = 0
                b.minHeight = 0
                b.setPadding(dp(8), dp(5), dp(8), dp(5))
                b.setOnClickListener { onClick() }
                return b
            }
            // Toggle Mode Edit Level (perintah Kas):
            // satu keadaan pvz2LevelMode, dua CheckBox
            // (grup DUNIA & LEVEL + grup TANAMAN) yang
            // diselaraskan refreshPvz2LevelGate.
            fun pvz2LevelToggle(): CheckBox {
                val ck = CheckBox(this)
                ck.text = "Mode Edit Level"
                ck.textSize = 12f
                ck.setTextColor(fileLabel.currentTextColor)
                ck.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(4)
                }
                ck.setOnCheckedChangeListener { _, checked ->
                    pvz2LevelMode = checked
                    refreshPvz2LevelGate()
                    toast(
                        if (checked) {
                            "Mode Edit Level AKTIF — tombol level + entri level tanaman terbuka"
                        } else {
                            "Mode Edit Level mati — tombol level terkunci lagi"
                        }
                    )
                }
                pvz2LevelToggles.add(ck)
                return ck
            }
            // --- Grup DUNIA & LEVEL (local_profiles) ---
            val pvz2WorldParts = pvz2Group("DUNIA & LEVEL", true)
            pvz2WorldGroup = pvz2WorldParts.first
            val pvz2WorldBody = pvz2WorldParts.second
            pvz2WorldBody.addView(pvz2LevelToggle())
            pvz2WorldBody.addView(
                pvz2Note(
                    "Toggle di atas menggerbang SEMUA tombol level (perintah Kas: edit level lewat tombol/toggle tersendiri). " +
                        "Tombol menahan penyelesaian level; tertulis saat Simpan File, lalu cermin dunia di trio pp.dat/snapshot ikut disinkronkan. " +
                        "Jumlah level per dunia dari katalog data game; pemetaan dunia 3–12 mengikuti urutan perjalanan kanonik (indikasi)."
                )
            )
            val pvz2WorldChunks = Pvz2Save.WORLDS.chunked(2)
            for ((rowIdx, chunk) in pvz2WorldChunks.withIndex()) {
                val row = buscoGridRow(pvz2WorldBody, if (rowIdx == 0) 0 else dp(6))
                for ((colIdx, world) in chunk.withIndex()) {
                    val b = buscoGridBtn("Selesaikan: ${world.name}", leftGap = colIdx == 1) {
                        stagePvz2Op(Pvz2Save.Op.CompleteWorld(world.id))
                    }
                    pvz2LevelButtons.add(b)
                    row.addView(b)
                }
                if (chunk.size == 1) {
                    val spacer = View(this)
                    spacer.layoutParams = LinearLayout.LayoutParams(0, 1, 1f).apply {
                        leftMargin = dp(6)
                    }
                    row.addView(spacer)
                }
                pvz2WorldLevelViews.add(row)
            }
            val pvz2AllWorldsBtn = pvz2WideBtn("Selesaikan Semua Level — Semua Dunia") {
                stagePvz2Op(Pvz2Save.Op.CompleteAllWorlds)
            }
            (pvz2AllWorldsBtn.layoutParams as LinearLayout.LayoutParams).topMargin = dp(6)
            pvz2LevelButtons.add(pvz2AllWorldsBtn)
            pvz2WorldBody.addView(pvz2AllWorldsBtn)
            pvz2WorldLevelViews.add(pvz2AllWorldsBtn)
            // --- Grup TANAMAN (pp.dat / snapshot) ---
            val pvz2PlantParts = pvz2Group("TANAMAN", true)
            pvz2PlantGroup = pvz2PlantParts.first
            val pvz2PlantBody = pvz2PlantParts.second
            pvz2PlantBody.addView(pvz2LevelToggle())
            val pvz2PlantMaxBtn = pvz2WideBtn("Semua Tanaman → Level ${Pvz2Save.PLANT_LEVEL_BULK}") {
                stagePvz2Op(Pvz2Save.Op.PlantLevelsMax)
            }
            pvz2LevelButtons.add(pvz2PlantMaxBtn)
            pvz2PlantBody.addView(pvz2PlantMaxBtn)
            val pvz2PacketsBtn = pvz2WideBtn("Semua Tanaman → Paket Cukup Level Maks") {
                stagePvz2Op(Pvz2Save.Op.PacketsToMaxAll)
            }
            pvz2PlantBody.addView(pvz2PacketsBtn)
            val pvz2MasteryBtn = pvz2WideBtn("Mastery ${Pvz2Save.MASTERY_MAX} — Hanya Tanaman Level Maks") {
                stagePvz2Op(Pvz2Save.Op.MasteryMaxEligible)
            }
            pvz2PlantBody.addView(pvz2MasteryBtn)
            // MAX SEMUA TANAMAN (push95, §11.6): level
            // cap per tanaman + mastery 200 dalam satu
            // build; digerbang Mode Edit Level seperti
            // tombol level lain (masuk pvz2LevelButtons)
            // dan didahului dialog konfirmasi berisi
            // jumlah tanaman + total biaya sah yang
            // dilewati (dihitung dari kurva katalog).
            val pvz2AllMaxBtn = pvz2WideBtn("MAX Semua Tanaman — Level Cap + Mastery ${Pvz2Save.MASTERY_MAX}") {
                confirmPvz2AllPlantsMax()
            }
            pvz2LevelButtons.add(pvz2AllMaxBtn)
            pvz2PlantBody.addView(pvz2AllMaxBtn)
            pvz2PlantBody.addView(
                pvz2Note(
                    "Level per tanaman diedit lewat entri pvz2/plant/<id> di daftar bawah — terkunci selama Mode Edit Level mati. " +
                        "Yang tampil level tampil 1–20 (tersimpan basis-0). " +
                        "Batas level asli per tanaman 10/15/20 menurut katalog game; tombol massal memakai ${Pvz2Save.PLANT_LEVEL_BULK} (batas terendah, aman untuk semua). " +
                        "Paket biji per tanaman diedit lewat entri pvz2/seed/<id>; tombol paket mengisi kekurangan sampai level maks menurut kurva LevelXP katalog (total 5.788 dari Lv.1). " +
                        "Mastery (entri pvz2/mastery/<id>) hanya bisa disetel untuk tanaman yang sudah level maks — selain itu build menolaknya. " +
                        "MAX Semua Tanaman (push95) menaikkan tiap tanaman dimiliki ke batas level ASLINYA masing-masing (10/15/20 dari katalog CDN) + mastery ${Pvz2Save.MASTERY_MAX} dalam satu penulisan; paket biji (x) tidak diubah."
                )
            )
            // --- Grup MATA UANG (pp.dat / snapshot, push93) ---
            val pvz2CurrencyParts = pvz2Group("MATA UANG", false)
            pvz2CurrencyGroup = pvz2CurrencyParts.first
            val pvz2CurrencyBody = pvz2CurrencyParts.second
            val pvz2CurrencyMaxBtn = pvz2WideBtn("Semua Mata Uang → 999.999.999") {
                stagePvz2Op(Pvz2Save.Op.CurrenciesMax)
            }
            pvz2CurrencyBody.addView(pvz2CurrencyMaxBtn)
            pvz2CurrencyBody.addView(
                pvz2Note(
                    "Koin, Permata, Gauntlet, Mint, Bahan Bakar Penny, dan Perk tinggal di blok profil pp.dat (TERBUKTI dari bedah mendalam). " +
                        "Nilai per mata uang diedit lewat entri pvz2/curr/<field> di daftar bawah (rentang 0–999.999.999). " +
                        "Field lain berawalan serupa (tc/s/zs/tp) belum terbukti namanya sehingga sengaja tidak diedit."
                )
            )
            // --- Grup POWERUP (pp.dat / snapshot) ---
            val pvz2PowerParts = pvz2Group("POWERUP", false)
            pvz2PowerGroup = pvz2PowerParts.first
            val pvz2PowerBody = pvz2PowerParts.second
            val pvz2PowerMaxBtn = pvz2WideBtn("Semua Powerup → ${Pvz2Save.POWERUP_BULK}") {
                stagePvz2Op(Pvz2Save.Op.PowerupsMax)
            }
            pvz2PowerBody.addView(pvz2PowerMaxBtn)
            pvz2PowerBody.addView(
                pvz2Note(
                    "Jumlah per powerup juga bisa diedit lewat entri pvz2/power/<nama> di daftar bawah. " +
                        "Semantik jumlahnya TERBUKTI dari bedah mendalam (id unlock grup fitur cocok persis dengan powerup yang dimiliki)."
                )
            )
            // --- Grup BUKA TANAMAN — PERCOBAAN (pp.dat / snapshot, push93) ---
            val pvz2UnlockParts = pvz2Group("BUKA TANAMAN — PERCOBAAN", false)
            pvz2UnlockGroup = pvz2UnlockParts.first
            val pvz2UnlockBody = pvz2UnlockParts.second
            val pvz2UnlockBtn = pvz2WideBtn("Buka Semua Tanaman (Percobaan)") {
                confirmPvz2UnlockAll()
            }
            pvz2UnlockBody.addView(pvz2UnlockBtn)
            pvz2UnlockBody.addView(
                pvz2Note(
                    "PERCOBAAN v2 (push95): menambahkan semua tanaman sah (id internal 1–229, kecuali id beta/sub-objek) ke daftar plis profil ini DAN menaikkan paket bijinya (x) ke ambang buka tanaman itu (SeedPacketCost / LevelXP pertama katalog). " +
                        "Versi 1 (entri plis saja) terbukti GAGAL di perangkat — penghitung koleksi tidak bergerak; v2 mengikuti hipotesis ambang paket dari otopsi pasca-edit, tetap belum teruji dan bisa ditolak/ditimpa server."
                )
            )
            // --- Grup FITUR & GERBANG (global_save_data) ---
            val pvz2FeatureParts = pvz2Group("FITUR & GERBANG", false)
            pvz2FeatureGroup = pvz2FeatureParts.first
            val pvz2FeatureBody = pvz2FeatureParts.second
            pvz2FeatureBody.addView(
                pvz2Note(
                    "Kontainer unlock di berkas ini HANYA-LIHAT: isinya tampil sebagai entri info di daftar bawah, dan editor tidak menulis apa pun ke berkas ini. " +
                        "Kepemilikan tanaman yang aktif ternyata ditentukan daftar plis di pp.dat (grup BUKA TANAMAN di berkas itu), bukan larik di sini; " +
                        "dunia terbuka lewat WorldData (grup DUNIA & LEVEL di berkas local_profiles), bukan lewat gerbang."
                )
            )
            // --- Grup LAINNYA ---
            val pvz2OtherParts = pvz2Group("LAINNYA", false)
            pvz2OtherParts.second.addView(
                pvz2WideBtn("Peringatan & Batas Editor") { showPvz2Warning() }
            )
            // Keadaan awal gerbang: Mode Edit Level
            // mati -> semua tombol level nonaktif.
            refreshPvz2LevelGate()
            // Wadah aksi editor CDN PvZ 2 (push95):
            // sejajar wadah PvZ 2, disisipkan tepat
            // sesudahnya — tampil hanya saat berkas
            // PlantLevels/PlantMastery/PlantProperties
            //.rton terbuka (diatur refreshList). Semua
            // edit CDN lewat entri di daftar bawah;
            // wadah ini hanya memuat penjelasan + tombol
            // peringatan PushKey.
            val pvz2CdnContainer = LinearLayout(this)
            pvz2CdnContainer.orientation = LinearLayout.VERTICAL
            pvz2CdnContainer.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            pvz2CdnContainer.visibility = View.GONE
            rootParent.addView(pvz2CdnContainer, rootParent.indexOfChild(pvz2Container) + 1)
            pvz2CdnActionsContainer = pvz2CdnContainer
            val pvz2CdnTitle = TextView(this)
            pvz2CdnTitle.text = "PLANTS VS. ZOMBIES 2 — DATA CDN"
            pvz2CdnTitle.textSize = 12f
            pvz2CdnTitle.setTextColor(fileLabel.currentTextColor)
            pvz2CdnTitle.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            pvz2CdnContainer.addView(pvz2CdnTitle)
            pvz2CdnContainer.addView(
                pvz2Note(
                    "Berkas ini DATA GAME (bukan save): kurva level/mastery + statistik dasar tanaman dari folder CDN game. " +
                        "Edit lewat entri per tanaman di daftar bawah (nama tampil + id internal + alias CDN). " +
                        "Berkas asli otomatis dicadangkan aplikasi sebelum penulisan pertama. " +
                        "PERINGATAN PushKey: editan TERTIMPA TOTAL bila server menurunkan versi CDN baru — terapkan ulang sesudahnya bila perlu."
                )
            )
            pvz2CdnContainer.addView(
                pvz2WideBtn("Peringatan PushKey & Batas Editor CDN") { showPvz2CdnWarning() }
            )
            // Tombol EDIT SEMUA (push98): formulir
            // gabungan seluruh kolom nilai berkas CDN
            // ini (lihat EditAll) — pola yang sama
            // seperti edit entri CDN, tertulis lewat
            // rezim simpan CDN yang sama.
            pvz2CdnContainer.addView(
                pvz2WideBtn("EDIT SEMUA") { showEditAllDialog() }
            )
            // --- Grup PAKET TEMPUR : tombol massal 1× klik atas data CDN.
            // Isi grup mengikuti berkas yang terbuka
            // (diatur refreshList): tombol PlantProperties
            // hanya untuk PlantProperties.rton, tombol
            // sun bank + mower hanya untuk
            // PropertySheets.rton, tombol sun awal +
            // tambah mower hanya untuk berkas level.
            // Semua operasi ditahan sebagai pvz2CdnOps
            // dan diterapkan Pvz2Cdn.build/buildGeneric
            // saat simpan (rezim CDN yang sama: backup
            // otomatis + konfirmasi PushKey).
            val pvz2BattleWrap = LinearLayout(this)
            pvz2BattleWrap.orientation = LinearLayout.VERTICAL
            pvz2BattleWrap.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            val pvz2BattleBody = LinearLayout(this)
            pvz2BattleBody.orientation = LinearLayout.VERTICAL
            pvz2BattleBody.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            pvz2BattleBody.visibility = View.GONE
            val pvz2BattleHeader = TextView(this)
            pvz2BattleHeader.text = "▸ PAKET TEMPUR"
            pvz2BattleHeader.textSize = 11f
            pvz2BattleHeader.setTextColor(fileLabel.currentTextColor)
            pvz2BattleHeader.alpha = 0.65f
            pvz2BattleHeader.setPadding(0, dp(4), 0, dp(4))
            pvz2BattleHeader.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(4)
            }
            pvz2BattleHeader.setOnClickListener {
                val open = pvz2BattleBody.visibility != View.VISIBLE
                pvz2BattleBody.visibility = if (open) View.VISIBLE else View.GONE
                pvz2BattleHeader.text = (if (open) "▾ " else "▸ ") + "PAKET TEMPUR"
            }
            pvz2BattleWrap.addView(pvz2BattleHeader)
            pvz2BattleWrap.addView(pvz2BattleBody)
            pvz2CdnContainer.addView(pvz2BattleWrap)
            pvz2BattleGroup = pvz2BattleWrap
            fun pvz2BattleBtn(text: String, onClick:() -> Unit): Button {
                val b = pvz2WideBtn(text, onClick)
                b.visibility = View.GONE
                pvz2BattleBody.addView(b)
                return b
            }
            pvz2BattleBody.addView(
                pvz2Note(
                    "Tombol massal dari bedah data game (§16): nilai tombol mengikuti logika game; " +
                        "yang belum pernah dipakai game ditandai PERCOBAAN. Damage penembak proyektil murni " +
                        "(Peashooter, Melon-pult, dll.) TIDAK termasuk — datanya di berkas dasar game (RSB), bukan CDN."
                )
            )
            pvz2BattleHpBtn = pvz2BattleBtn("HP Semua Tanaman → 9999") {
                stagePvz2CdnOp(Pvz2Cdn.BattleOp.PropsHitpoints9999)
            }
            pvz2BattleDamageBtn = pvz2BattleBtn("Damage Skalar Semua Aksi → 9999") {
                confirmPvz2BattleDamage()
            }
            pvz2BattleStartCdBtn = pvz2BattleBtn("Cooldown Awal Semua Tanaman → 0") {
                stagePvz2CdnOp(Pvz2Cdn.BattleOp.PropsStartingCooldown0)
            }
            pvz2BattlePacketCdBtn = pvz2BattleBtn("Isi Ulang → 0 (Tanpa Tunggu)") {
                confirmPvz2BattlePacketCdZero()
            }
            pvz2BattleCostBtn = pvz2BattleBtn("Biaya Matahari Semua Tanaman → 0") {
                stagePvz2CdnOp(Pvz2Cdn.BattleOp.PropsCost0)
            }
            pvz2BattleMaxSunBtn = pvz2BattleBtn("Bank Matahari Maksimum → 99999") {
                stagePvz2CdnOp(Pvz2Cdn.BattleOp.SheetsMaxSun)
            }
            pvz2BattleMowerBtn = pvz2BattleBtn("Mesin Rumput Kembali Seketika") {
                stagePvz2CdnOp(Pvz2Cdn.BattleOp.SheetsMowerInstant)
            }
            pvz2BattleLevelSunBtn = pvz2BattleBtn("Sun Awal Level Ini → 9999") {
                stagePvz2CdnOp(Pvz2Cdn.BattleOp.LevelStartingSun9999)
            }
            pvz2BattleAddMowerBtn = pvz2BattleBtn("Tambah Mesin Rumput ke Level Ini (PERCOBAAN)") {
                confirmPvz2BattleAddMowers()
            }
            // Wadah aksi EC2 (v1.44.0): sejajar wadah OTR 2,
            // disisipkan tepat sesudahnya — judul kecil
            // "EC2 — EPIC CONQUEST 2" + tiga tombol lebar
            // penuh (Emas & Ruby, Stat Hero, Tambah Item;
            // semuanya editor terstruktur di atas lapis
            // PlayerPrefs terbukti, Ec2Data). Tampil/
            // sembunyi diatur refreshList mengikuti file EC2.
            val ec2Container = LinearLayout(this)
            ec2Container.orientation = LinearLayout.VERTICAL
            ec2Container.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            ec2Container.visibility = View.GONE
            rootParent.addView(ec2Container, rootParent.indexOfChild(otrContainer) + 1)
            ec2ActionsContainer = ec2Container
            val ec2Title = TextView(this)
            ec2Title.text = "EC2 — EPIC CONQUEST 2"
            ec2Title.textSize = 12f
            ec2Title.setTextColor(fileLabel.currentTextColor)
            ec2Title.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            ec2Container.addView(ec2Title)
            fun ec2Btn(text: String, topM: Int, onClick:() -> Unit): Button {
                val b = Button(this)
                b.text = text
                b.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                }
                copyScStyle(b)
                b.minimumHeight = 0
                b.minHeight = 0
                b.setPadding(dp(8), dp(8), dp(8), dp(8))
                b.visibility = View.GONE
                b.setOnClickListener { onClick() }
                ec2Container.addView(b)
                return b
            }
            ec2WalletBtn = ec2Btn("Emas & Ruby (Percobaan)", 0) {
                stageEc2Wallet()
            }
            ec2HeroBtn = ec2Btn("Stat Hero (Percobaan)", dp(6)) {
                stageEc2HeroStats()
            }
            ec2AddItemBtn = ec2Btn("+ Tambah Item (Percobaan)", dp(6)) {
                showEc2AddItem()
            }
            // Tombol EDIT SEMUA (push98): formulir
            // gabungan seluruh kolom nilai berkas ini
            // (lihat EditAll). ec2Btn memulai tombolnya
            // GONE untuk saklar per tombol refreshList;
            // tombol ini digerbang wadahnya saja, jadi
            // langsung ditampilkan.
            ec2Btn("EDIT SEMUA", dp(6)) {
                showEditAllDialog()
            }.visibility = View.VISIBLE
            // Wadah aksi jurnal offline EC2 (v1.45.0): sejajar
            // wadah EC2, disisipkan tepat sesudahnya — judul
            // "EC2 — BERKAS OFFLINE (offline-saves)" + tiga
            // tombol yang sama, tapi beroperasi pada bundel
            // Latest jurnal. Tampil/sembunyi diatur
            // refreshList mengikuti file jurnal.
            val ec2jContainer = LinearLayout(this)
            ec2jContainer.orientation = LinearLayout.VERTICAL
            ec2jContainer.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            ec2jContainer.visibility = View.GONE
            rootParent.addView(ec2jContainer, rootParent.indexOfChild(ec2Container) + 1)
            ec2JournalActionsContainer = ec2jContainer
            val ec2jTitle = TextView(this)
            ec2jTitle.text = "EC2 — BERKAS OFFLINE (offline-saves)"
            ec2jTitle.textSize = 12f
            ec2jTitle.setTextColor(fileLabel.currentTextColor)
            ec2jTitle.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            ec2jContainer.addView(ec2jTitle)
            fun ec2jBtn(text: String, topM: Int, onClick:() -> Unit): Button {
                val b = Button(this)
                b.text = text
                b.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                }
                copyScStyle(b)
                b.minimumHeight = 0
                b.minHeight = 0
                b.setPadding(dp(8), dp(8), dp(8), dp(8))
                b.visibility = View.GONE
                b.setOnClickListener { onClick() }
                ec2jContainer.addView(b)
                return b
            }
            ec2JournalWalletBtn = ec2jBtn("Emas & Ruby (Percobaan)", 0) {
                stageEc2JournalWallet()
            }
            ec2JournalHeroBtn = ec2jBtn("Stat Hero (Percobaan)", dp(6)) {
                stageEc2JournalHeroStats()
            }
            ec2JournalAddItemBtn = ec2jBtn("+ Tambah Item (Percobaan)", dp(6)) {
                showEc2JournalAddItem()
            }
            // Tombol EDIT SEMUA (push98): formulir
            // gabungan kolom nilai berkas jurnal ini
            // (lihat EditAll) — entri bundel jurnal
            // adalah satu kolom teks besar, jadi
            // formulirnya mengikuti ketersediaan kolom
            // dari EditAll apa adanya. Langsung
            // ditampilkan (digerbang wadahnya).
            ec2jBtn("EDIT SEMUA", dp(6)) {
                showEditAllDialog()
            }.visibility = View.VISIBLE
            // Wadah aksi Subway Surfers (game katalog
            // ke-19): sejajar wadah jurnal EC2, disisipkan
            // tepat sesudahnya — judul "SUBWAY SURFERS" +
            // tiga tombol lebar penuh yang KONTEKSTUAL
            // menurut model berkas yang sedang dibuka
            // (diatur refreshList): Buka Semua <…> + Pilih
            // <…> Aktif untuk model inventaris (karakter /
            // board) dan kosmetik (potret / frame /
            // background), Pasang Lencana untuk model
            // achievements. Model angka murni (wallet /
            // user_stats / upgrades) tidak memakai wadah
            // ini — editnya langsung di entri. Params BARU
            // per tampilan (pelajaran v1.33.1).
            val subwayContainer = LinearLayout(this)
            subwayContainer.orientation = LinearLayout.VERTICAL
            subwayContainer.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            subwayContainer.visibility = View.GONE
            rootParent.addView(subwayContainer, rootParent.indexOfChild(ec2jContainer) + 1)
            subwayActionsContainer = subwayContainer
            val subwayTitle = TextView(this)
            subwayTitle.text = "SUBWAY SURFERS"
            subwayTitle.textSize = 12f
            subwayTitle.setTextColor(fileLabel.currentTextColor)
            subwayTitle.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            subwayContainer.addView(subwayTitle)
            fun subwayBtn(text: String, topM: Int, onClick:() -> Unit): Button {
                val b = Button(this)
                b.text = text
                b.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                }
                copyScStyle(b)
                b.minimumHeight = 0
                b.minHeight = 0
                b.setPadding(dp(8), dp(8), dp(8), dp(8))
                b.visibility = View.GONE
                b.setOnClickListener { onClick() }
                subwayContainer.addView(b)
                return b
            }
            subwayUnlockBtn = subwayBtn("Buka Semua", 0) {
                stageSubwayUnlockAll()
            }
            subwaySelectBtn = subwayBtn("Pilih Aktif", dp(6)) {
                showSubwaySelectPicker()
            }
            subwayBadgeBtn = subwayBtn("Pasang Lencana", 0) {
                showSubwayBadgePicker()
            }
            // Tombol EDIT SEMUA (push98): formulir
            // gabungan seluruh kolom nilai berkas ini
            // (lihat EditAll). Langsung ditampilkan
            // (digerbang wadahnya, bukan per tombol).
            subwayBtn("EDIT SEMUA", dp(6)) {
                showEditAllDialog()
            }.visibility = View.VISIBLE
            // Wadah aksi Hybrid Animals (delta editor):
            // sejajar wadah Subway, disisipkan tepat
            // sesudahnya — judul "HYBRID ANIMALS" + enam
            // tombol lebar penuh KONTEKSTUAL menurut berkas
            // yang dibuka (diatur refreshList). Aksi
            // terbimbing menahan Op terstruktur di
            // SaveFile.hybridOps (pola Subway) dan ditulis
            // saat Simpan File; khusus Tambah Companion dari
            // berkas slot lain menulis berkas pendamping
            // active_companions langsung (dengan backup).
            val hybridContainer = LinearLayout(this)
            hybridContainer.orientation = LinearLayout.VERTICAL
            hybridContainer.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT)
            hybridContainer.visibility = View.GONE
            rootParent.addView(hybridContainer, rootParent.indexOfChild(subwayContainer) + 1)
            hybridActionsContainer = hybridContainer
            val hybridTitle = TextView(this)
            hybridTitle.text = "HYBRID ANIMALS"
            hybridTitle.textSize = 12f
            hybridTitle.setTextColor(fileLabel.currentTextColor)
            hybridTitle.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            hybridContainer.addView(hybridTitle)
            fun hybridBtn(text: String, topM: Int, onClick:() -> Unit): Button {
                val b = Button(this)
                b.text = text
                b.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = topM
                }
                copyScStyle(b)
                b.minimumHeight = 0
                b.minHeight = 0
                b.setPadding(dp(8), dp(8), dp(8), dp(8))
                b.visibility = View.GONE
                b.setOnClickListener { onClick() }
                hybridContainer.addView(b)
                return b
            }
            hybridGemsBtn = hybridBtn("Atur Gems", 0) {
                stageHybridGems()
            }
            hybridLevelBtn = hybridBtn("Atur Level Pemain", 0) {
                stageHybridLevel()
            }
            hybridParentBtn = hybridBtn("Ganti Wujud Pemain (Parent)", dp(6)) {
                showHybridParentPicker()
            }
            hybridCompanionBtn = hybridBtn("+ Tambah Companion", 0) {
                showHybridCompanionFlow()
            }
            hybridPerkSlotBtn = hybridBtn("Pasang Perk ke Slot", 0) {
                showHybridPerkSlotPicker()
            }
            hybridBuildingBtn = hybridBtn("+ Tambah Bangunan (Percobaan)", 0) {
                showHybridBuildingFlow()
            }
            // Tombol EDIT SEMUA (push98): formulir
            // gabungan seluruh kolom nilai berkas ini
            // (lihat EditAll). Langsung ditampilkan
            // (digerbang wadahnya, bukan per tombol).
            hybridBtn("EDIT SEMUA", dp(6)) {
                showEditAllDialog()
            }.visibility = View.VISIBLE
        }

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString().orEmpty()
                searchHandler.removeCallbacks(searchRunnable)
                searchHandler.postDelayed(searchRunnable, SEARCH_DEBOUNCE_MS)
            }
        })

        maybeOfferStorageAccess()
        refreshList()
        // Gaya tombol bersama (push94, perintah Kas
        // 3 Des 19:58 WIB): sudut agak membulat untuk
        // SEMUA tombol di layar ini — diterapkan sekali
        // di akhir onCreate, sesudah seluruh wadah aksi
        // terprogram dibangun di atas.
        UiStyle.applyRoundedButtons(
            findViewById<ViewGroup>(android.R.id.content))
        resumeLastFolder()
        // push96: bersihkan berkas update basi (termasuk
        // APK yang baru saja selesai dipasang dari
        // unduhan sesi sebelumnya) pada tiap start
        // dingin MainActivity.
        cleanupStaleUpdateFiles()
        if (intent.getBooleanExtra(EXTRA_CHECK_UPDATE, false)) {
            // Datang dari aksi "Cek Update" layar
            // Changelog: cek manual menggantikan cek
            // senyap proses ini.
            updateCheckedThisProcess = true
            checkUpdate(manual = true)
        } else if (!updateCheckedThisProcess) {
            updateCheckedThisProcess = true
            checkUpdate(manual = false)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_CHECK_UPDATE, false)) {
            updateCheckedThisProcess = true
            checkUpdate(manual = true)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshList()
    }

    private fun openSave(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: Exception) {
            // Izin persist gagal (mis. provider tidak mendukung) — tetap coba baca.
        }
        // Baca byte di thread latar (v1.23.0): dulu readBytes
        // berjalan di UI thread — membuka file besar membuat
        // layar membeku sebelum parse dimulai. Parse tetap di
        // UI thread lewat openSaveBytes (perilaku sama).
        Thread {
            try {
                val name = queryDisplayName(uri) ?: "save.owndata"
                // Rute pak dari pemilih (push101-EXT, perintah
                // Kas 4 Des 13:33 WIB): berkas.pak UE yang
                // dipilih lewat BUKA FILE SAVE dibuka di
                // penampil PUBG, BUKAN ditolak sebagai file
                // tidak dikenal. cobaRutePakDariPemilih
                // mengembalikan true hanya bila berkas
                // terbukti pak (validasi isi) dan sudah
                // ditangani — selain itu alur lama di bawah
                // berjalan PERSIS seperti sebelumnya untuk
                // semua format lain.
                if (!cobaRuteBussidDariPemilih(uri, name) &&
                    !cobaRutePakDariPemilih(uri, name)
                ) {
                    val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    runOnUiThread {
                        if (bytes == null) {
                            toast("Tidak bisa membaca file")
                            return@runOnUiThread
                        }
                        SaveStore.rootPath = null
                        openSaveBytes(bytes, name, uri)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { toast("Gagal membuka file: ${e.message}") }
            }
        }.start()
    }

    /**
     * Turunkan kunci segel SimCity dari appdata.i3d di
     * folder yang sama dengan file yang sedang dibuka
     * (v1.27.0, lihat SimCitySeal): jalur root membaca
     * saudara file lewat su (pola yang sama dengan
     * blank.png Criminal Case); jalur dokumen mencoba URI
     * saudara se-folder — hanya berhasil bila provider
     * memberi akses ke folder induk, jadi kegagalannya
     * ditelan dan kunci tetap null. Mengembalikan null
     * bila appdata.i3d tidak ditemukan / tidak sah.
     */
    private fun deriveSimCitySealKey(uri: Uri?): ByteArray? {
        val rp = SaveStore.rootPath
        if (uri == null && rp != null) {
            val parent = File(rp).parent
            if (parent != null) {
                val keyBytes = RootHelper.readBytes("$parent/appdata.i3d")
                val key = keyBytes?.let { SimCitySeal.deriveKey(it) }
                if (key != null) return key
            }
        }
        if (uri != null) {
            try {
                val sib = siblingDocumentUri(uri, "appdata.i3d")
                if (sib != null) {
                    val keyBytes = contentResolver.openInputStream(sib)?.use { it.readBytes() }
                    val key = keyBytes?.let { SimCitySeal.deriveKey(it) }
                    if (key != null) return key
                }
            } catch (e: Exception) {
                // Folder induk tidak bisa diakses — kunci tetap null.
            }
        }
        return null
    }

    /** URI dokumen saudara (nama lain di folder induk yang sama), atau null. */
    private fun siblingDocumentUri(uri: Uri, childName: String): Uri? {
        if (!DocumentsContract.isDocumentUri(this, uri)) return null
        val docId = DocumentsContract.getDocumentId(uri)
        val slash = docId.lastIndexOf('/')
        if (slash < 0) return null
        val siblingId = docId.substring(0, slash + 1) + childName
        return DocumentsContract.buildDocumentUri(uri.authority, siblingId)
    }

    /**
     * Dispatch buka-file bersama untuk pemilih file (uri !=
     * null) dan Pilih Game root (uri == null, SaveStore
     *.rootPath terisi): format dikenali dari isi byte, lalu
     * SaveStore + UI diisi. Simpan menulis kembali ke uri,
     * atau ke rootPath bila uri null.
     */
    /**
     * Teks toast "file tidak dikenal" (daftar format yang
     * didukung). Sejak push77 isi teksnya TIDAK lagi literal
     * di berkas ini: ia hidup di tabel vault "help_texts"
     * (kunci "unknown_file_toast", placeholder {name}) dan
     * diambil lewat VaultNative.vaultTableGet — daftar
     * format + nama berkas save tidak lagi terpampang
     * sebagai satu string utuh di DEX. Tampilan toast
     * byte-identik dengan teks lama.
     */
    private fun unknownFileToast(name: String): String {
        val template = VaultNative.vaultTableGet("help_texts", "unknown_file_toast")
        return template?.replace("{name}", name) ?: "File tidak dikenal: \"$name\""
    }

    /**
     * Petunjuk konteks folder CDN.* untuk berkas yang
     * sedang dibuka (push96): jalur root aktif
     * (SaveStore.rootPath — diisi openRootFile sebelum
     * openSaveBytes) atau id dokumen SAF harus memuat
     * segmen folder CDN.<versi>. Dipakai sebagai syarat
     * tambahan membuka berkas.rton generik PvZ 2.
     */
    private fun cdnFolderHint(uri: Uri?): Boolean {
        val rp = SaveStore.rootPath
        if (rp != null && GamePaths.isInCdnDir(rp)) return true
        if (uri != null) {
            try {
                if (DocumentsContract.isDocumentUri(this, uri)) {
                    val docId = DocumentsContract.getDocumentId(uri)
                    if (GamePaths.isInCdnDir(docId)) return true
                }
            } catch (e: Exception) {
                // Id dokumen tak terbaca -> tanpa petunjuk.
            }
        }
        return false
    }

    /**
     * Isi SaveStore + UI untuk berkas data CDN PvZ 2
     * yang berhasil dibuka (panel khusus, panel generik
     * folder CDN, atau panel generik routing isi) —
     * badan bersama tiga cabang buka CDN di
     * openSaveBytes (push96).
     */
    private fun openPvz2CdnSave(
        file: SaveFile,
        bytes: ByteArray,
        name: String,
        uri: Uri?,
        label: String,
    ) {
        SaveStore.file = file
        SaveStore.originalBytes = bytes
        SaveStore.documentName = name
        SaveStore.keyStr = ""
        SaveStore.citampi = null
        SaveStore.sniper = null
        documentUri = uri
        fileLabel.text = "File: $name (${bytes.size} byte) — $label"
        statusLabel.text = file.decryptSummary()
        refreshList()
        if (!pvz2CdnWarned) showPvz2CdnWarning()
        toast("Dibuka: ${file.entries.size} entri")
    }

    private fun openSaveBytes(bytes: ByteArray, name: String, uri: Uri?) {
        try {
            // Sniper 3D (.bin FSD1): deteksi dari magic di isi file,
            // bukan nama — kunci dihitung dari Guid pemain, jadi minta
            // Guid dulu (atau pakai yang tersimpan untuk file ini).
            if (SniperCrypto.isSniperFile(bytes)) {
                openSniper(bytes, name, uri)
                return
            }
            // Servis Jaya: deteksi dari ISI file (teks berawalan
            // magic formatnya di vault), bukan nama — kunci global
            // game (tidak terikat perangkat), HMAC diverifikasi
            // saat decrypt.
            if (ServisJayaCrypto.isServisJayaFile(bytes)) {
                val dec = ServisJayaCrypto.decrypt(bytes)
                val file = dec?.let { SaveFile.parseServisJaya(name, it) }
                if (file == null) {
                    toast("Decrypt gagal — file rusak, HMAC tidak cocok, atau bukan save Servis Jaya")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Servis Jaya"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // PC Simulator (.pc): deteksi dari ISI file (teks UTF-8
            // yang setelah XOR 129 menjadi dua dokumen JSON gameData
            // + content), bukan nama — kunci global game (tidak
            // terikat perangkat), tanpa HMAC.
            if (PcSimulatorCrypto.isPcSimulatorFile(bytes)) {
                val dec = PcSimulatorCrypto.decrypt(bytes)
                val file = dec?.let { SaveFile.parsePcSimulator(name, it) }
                if (file == null) {
                    toast("Decrypt gagal — file rusak atau bukan save PC Simulator")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — PC Simulator (.pc)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // GTA San Andreas mobile (.b): format biner — dikenali
            // dari magic "BLOCK" + checksum ujung file yang cocok +
            // signature Block 15 (validasi penuh di GtaSaSave).
            if (GtaSaSave.isGtaSaFile(bytes)) {
                val doc = GtaSaSave.parse(bytes)
                val file = doc?.let { SaveFile.parseGtaSa(name, it) }
                if (file == null) {
                    toast("File GTA SA tidak valid — checksum/signature tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — GTA San Andreas (mobile .b)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Hybrid Animals (file slot tanpa ekstensi): format
            // biner SingleFile/Packet — TANPA enkripsi, dikenali
            // dari ISI file (byte versi 3 + parse ketat yang harus
            // menghabiskan seluruh byte persis), bukan nama.
            if (HybridAnimalsSave.isHybridFile(bytes)) {
                val doc = HybridAnimalsSave.parse(bytes)
                val file = doc?.let { SaveFile.parseHybrid(name, it) }
                if (file == null) {
                    toast("File Hybrid Animals tidak valid — struktur Packet tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Hybrid Animals (SingleFile biner)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Criminal Case (file *.json berisi teks base64):
            // ciphertext AES-256-CBC; kuncinya TIDAK ada di file —
            // material kunci (salt/IV/password) disimpan game di
            // blank.png pada folder yang sama. blank.png tidak
            // pernah berubah per perangkat, jadi coba dulu kunci
            // tersimpan dari pemakaian sebelumnya (v1.14.1);
            // hanya bila belum ada / tidak cocok, minta user
            // memilih blank.png-nya (dilanjutkan di openKeyFile).
            if (CriminalCaseCrypto.isCriminalCaseFile(bytes, name)) {
                val cached = CriminalCaseCrypto.loadKeyMaterial(this)
                val dec = cached?.let { CriminalCaseCrypto.decrypt(bytes, it) }
                if (dec != null) {
                    openCriminalCaseFile(dec, bytes, name, uri)
                    return
                }
                // Dibuka via root (Pilih Game): blank.png berada di
                // folder yang sama dengan file save — ambil langsung
                // lewat su, tanpa pemilih file. Root sudah diizinkan
                // (file ini sendiri terbaca), jadi panggilan ini cepat.
                val rp = SaveStore.rootPath
                if (uri == null && rp != null) {
                    val keyBytes = RootHelper.readBytes(File(rp).parent + "/blank.png")
                    val km = keyBytes?.let { CriminalCaseCrypto.parseKeyFile(it) }
                    val decRoot = km?.let { CriminalCaseCrypto.decrypt(bytes, it) }
                    if (decRoot != null && keyBytes != null) {
                        CriminalCaseCrypto.saveKeyFile(this, keyBytes)
                        openCriminalCaseFile(decRoot, bytes, name, uri)
                        return
                    }
                }
                pendingCcBytes = bytes
                pendingCcName = name
                pendingCcUri = uri
                toast("File Criminal Case terenkripsi — pilih file blank.png dari folder yang sama dengan file ini (cukup sekali, berikutnya otomatis)")
                openKeyFile.launch(arrayOf("*/*"))
                return
            }
            // SimCity BuildIt (0.pb): gzip berisi protobuf multi-
            // dokumen, TANPA enkripsi — dikenali dari magic gzip
            // + parse bingkai dokumen yang ketat (fail-closed di
            // SimCitySave, termasuk verifikasi CRC member gzip).
            if (SimCitySave.isSimCityFile(bytes)) {
                val doc = SimCitySave.parse(bytes)
                val file = doc?.let { SaveFile.parseSimCity(name, it) }
                if (file == null) {
                    toast("File SimCity tidak valid — struktur dokumen tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                SaveStore.simCitySealKey = deriveSimCitySealKey(uri)
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — SimCity BuildIt (0.pb)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // SimCity BuildIt file.pb LAIN (64/65/67/71/73.pb):
            // bungkus sama (gzip + protobuf + trailer 20 byte),
            // isi pesan protobuf biasa — editor generik
            // SimCityPb mengurai semua field jadi entri.
            if (SimCityPb.isPbFile(bytes)) {
                val doc = SimCityPb.parse(bytes)
                val file = doc?.let { SaveFile.parseSimCityPb(name, it) }
                if (file == null) {
                    toast("File.pb SimCity tidak valid — struktur protobuf tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                SaveStore.simCitySealKey = deriveSimCitySealKey(uri)
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — SimCity BuildIt (file.pb)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // SimCity BuildIt file "ids": teks ASCII pola id
            // pemain — satu entri teks utuh.
            if (SimCityIds.isIdsFile(bytes)) {
                val file = SaveFile.parseSimCityIds(name, String(bytes, Charsets.US_ASCII))
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — SimCity BuildIt (ids)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // SimCity BuildIt appdata.i3d: token per-instal
            // 204 byte (header Adler-32 + payload mentah,
            // TANPA enkripsi — format didukung
            // 2026) — dikenali dari ISI secara ketat: ukuran
            // tepat 204 byte + Adler-32 payload cocok +
            // magic fc 2a 3a c9 di payload (fail-closed di
            // I3dSave). Hanya-lihat: payload bukan progres.
            if (I3dSave.isI3dFile(bytes)) {
                val doc = I3dSave.parse(bytes)
                val file = doc?.let { SaveFile.parseI3d(name, it) }
                if (file == null) {
                    toast("File appdata.i3d tidak valid — ukuran / checksum Adler-32 / magic tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                // File ini SENDIRI adalah sumber kunci segel
                // SimCity instal ini (v1.27.0).
                SaveStore.simCitySealKey = SimCitySeal.deriveKey(bytes)
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — SimCity BuildIt (appdata.i3d, token instal — hanya lihat)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // 2048 (SharedPreferences XML view<N>.xml): plaintext,
            // tanpa decrypt — dikenali dari NAMA file (isinya sama
            // persis dengan PlayerPrefs XML ToE3, jadi nama yang
            // membedakan), bukan dari isi. Harus dicek SEBELUM cabang
            // ToE3 di bawah, kalau tidak file 2048 kebuka sebagai ToE3.
            if (Game2048Prefs.isGame2048File(name)) {
                val doc2048 = Toe3Prefs.parse(String(bytes, Charsets.UTF_8))
                if (doc2048 != null) {
                    val file = SaveFile.parseGame2048(name, doc2048)
                    SaveStore.file = file
                    SaveStore.originalBytes = bytes
                    SaveStore.documentName = name
                    SaveStore.keyStr = ""
                    SaveStore.citampi = null
                    SaveStore.sniper = null
                    documentUri = uri
                    val size = Game2048Prefs.boardSize(name)
                    fileLabel.text = "File: $name (${bytes.size} byte) — 2048 (SharedPreferences XML, papan ${size}x$size)"
                    statusLabel.text = file.decryptSummary()
                    refreshList()
                    toast("Dibuka: ${file.entries.size} entri")
                    return
                }
            }
            // Pou (SharedPreferences XML): plaintext + checksum MD5 —
            // dikenali dari isi (key state + check + version). Harus
            // dicek SEBELUM ToE3: file Pou yang lolos parser ToE3 akan
            // kehilangan perhitungan ulang checksum-nya di sini.
            val pouDoc = PouSave.parse(String(bytes, Charsets.UTF_8))
            if (pouDoc != null && PouSave.isPou(pouDoc)) {
                val file = SaveFile.parsePou(name, pouDoc)
                    SaveStore.file = file
                    SaveStore.originalBytes = bytes
                    SaveStore.documentName = name
                    SaveStore.keyStr = ""
                    SaveStore.citampi = null
                    SaveStore.sniper = null
                    documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Pou (SharedPreferences XML, checksum MD5 otomatis)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Truckers of Europe 3 (PlayerPrefs XML): plaintext, tanpa
            // decrypt — dikenali dari isi file (struktur <map>), bukan
            // nama (nama file bisa berubah saat export).
            val toe3Doc = Toe3Prefs.parse(String(bytes, Charsets.UTF_8))
            if (toe3Doc != null) {
                // Epic Conquest 2: struktur PlayerPrefs XML yang sama,
                // tapi nama + nilai ter-obfuscate — dikenali dari nama
                // string yang diawali w4fC.
                val ec2Doc = Ec2Save.parse(toe3Doc)
                if (ec2Doc != null) {
                    val file = SaveFile.parseEc2(name, ec2Doc)
                    SaveStore.file = file
                    SaveStore.originalBytes = bytes
                    SaveStore.documentName = name
                    SaveStore.keyStr = ""
                    SaveStore.citampi = null
                    SaveStore.sniper = null
                    documentUri = uri
                    fileLabel.text = "File: $name (${bytes.size} byte) — Epic Conquest 2 (PlayerPrefs XML ter-obfuscate)"
                    statusLabel.text = file.decryptSummary()
                    refreshList()
                    toast("Dibuka: ${file.entries.size} entri")
                    return
                }
                val file = SaveFile.parseToe3(name, toe3Doc)
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Truckers of Europe 3 (PlayerPrefs XML)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Jurnal profil offline Epic Conquest 2 (berkas di
            // folder offline-saves): JSON polos {"Json":...,
            // "Checksum":...} — dikenali dari isi; parse ketat
            // Ec2Journal mewajibkan checksum SHA-256 cocok, jadi
            // tidak mungkin salah tembak file lain. Inilah
            // SUMBER MUAT game v3.2.1 (v1.45.0).
            val ec2JournalDoc = Ec2Journal.parse(String(bytes, Charsets.UTF_8))
            if (ec2JournalDoc != null) {
                val file = SaveFile.parseEc2Journal(name, ec2JournalDoc)
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Epic Conquest 2 (jurnal offline-saves, sumber muat game)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Happy Mall Story (save.dat): XOR kata 32-bit +
            // zlib + SHA-256 — dikenali dari isi (parse ketat:
            // SHA-256 payload wajib cocok dengan header, jadi
            // tidak mungkin salah tembak file lain).
            if (HappyMallSave.isHappyMallFile(bytes)) {
                val doc = HappyMallSave.parse(bytes)
                val file = doc?.let { SaveFile.parseHappyMall(name, it) }
                if (file == null) {
                    toast("File save.dat Happy Mall Story tidak valid — SHA-256 / struktur tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Happy Mall Story (save.dat, XOR + zlib + SHA-256)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Happy Mall Story (acct.bin): struct mentah 296
            // byte tanpa enkripsi — dikenali dari nama file +
            // ukuran tepat (file ini tidak punya magic).
            if (name == "acct.bin" && HappyMallSave.isAcctFile(bytes)) {
                val file = SaveFile.parseHappyMallAcct(name, bytes)
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Happy Mall Story (acct.bin, tanpa enkripsi — hanya lihat)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Dragon Mania Legends (state_k3.bin /
            // state_k4.bin): header kecil + zlib JSON —
            // dikenali dari isi (magic byte + JSON valid
            // hasil inflate).
            if (DmlSave.isDmlFile(bytes)) {
                val doc = DmlSave.parse(bytes)
                val file = doc?.let { SaveFile.parseDml(name, it) }
                if (file == null) {
                    toast("File DML tidak valid — struktur state_k3/k4 tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Dragon Mania Legends (state_k${doc.kind}.bin, zlib JSON)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Homescapes (SaveGame.db / SaveGame.db.bak /
            // SaveGame.db.buf): JSON DataStore + satu byte
            // NUL ter-XOR keystream berulang 731 byte —
            // dikenali dari NAMA file persis + validasi
            // decode ketat (tepat satu NUL di ujung + JSON
            // valid + store dikenal wajib ada), jadi tidak
            // mungkin salah tembak file lain. Snapshot
            //.bak/.buf adalah pendamping bergulir dari
            // save yang sama dan terbuka dengan cara sama.
            if (HomescapesSave.isHomescapesFile(name, bytes)) {
                val doc = HomescapesSave.parse(bytes)
                val file = doc?.let { SaveFile.parseHomescapes(name, it) }
                if (file == null) {
                    toast("File Homescapes tidak valid — decode XOR / JSON tidak cocok (keystream instalasi lain?)")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Homescapes (SaveGame.db, JSON + XOR keystream)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Homescapes — file tracking (mtracking.bin /
            // ctracking.bin / cmtracking.bin): [0x01] +
            // member gzip -> JSON log analitik/sinkron —
            // dikenali dari NAMA file persis + sniff
            // header (0x01 + magic gzip di offset 5) +
            // parse penuh (CRC gzip + JSON objek valid).
            // File tunggal tanpa pendamping; edit hasil
            // rakit ulang mempertahankan header + slack +
            // panjang total file.
            if (HomescapesFiles.isTrackingFile(name, bytes)) {
                val doc = HomescapesFiles.parseTracking(name, bytes)
                val file = doc?.let { SaveFile.parseHomescapesTracking(name, it) }
                if (file == null) {
                    toast("File tracking Homescapes tidak valid — gzip / JSON tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Homescapes (tracking, JSON + gzip)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Homescapes — file PLXE (GameEvents.json /
            // GlobalVars.xml / StoreProducts.json):
            // kontainer PLXE keyId 1, payload zlib
            // ter-XOR blok kunci KDF dari NAMA file —
            // dikenali dari nama persis + magic 'PLXE' +
            // parse penuh (deskriptor + un-XOR + inflate
            // + isi JSON/XML valid). File tunggal tanpa
            // pendamping.
            if (HomescapesFiles.isPlxeFile(name, bytes)) {
                val doc = HomescapesFiles.parsePlxe(name, bytes)
                val file = doc?.let { SaveFile.parseHomescapesPlxe(name, it) }
                if (file == null) {
                    toast("File PLXE Homescapes tidak valid — kontainer / kunci nama file tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Homescapes (PLXE, ${if (doc.kind == HomescapesFiles.PlxeKind.XML) "XML" else "JSON"} + XOR keyId 1)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Hill Climb Racing 2 (gamestatus.bin):
            // wadah header 136 byte + AES-256-CBC/PKCS#7
            // atas protobuf gamestatus — dikenali dari
            // NAMA file persis + validasi dekripsi ketat
            // (magic header + padding + magic protobuf
            // 0a 24 + pindai protobuf penuh di
            // Hcr2Save.parse), jadi tidak mungkin salah
            // tembak file lain. File tunggal tanpa
            // pendamping; zona larangan kandidat segel
            // (f352/f420/f400-407/f514) tidak menjadi
            // entri sama sekali.
            if (Hcr2Save.isHcr2File(name, bytes)) {
                val doc = Hcr2Save.parse(bytes)
                val file = doc?.let { SaveFile.parseHcr2(name, it) }
                if (file == null) {
                    toast("File Hill Climb Racing 2 tidak valid — dekripsi wadah / protobuf tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Hill Climb Racing 2 (gamestatus.bin, AES-256-CBC + protobuf)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Subway Surfers (berkas model profil —
            // wallet.json / characters_inventory.json /
            // boards_inventory.json / user_stats.json /
            // upgrades.json / profile_portrait.json /
            // profile_frame.json / profile_background.json /
            // achievements.json): pembungkus JSON
            // {"version":N,"data":base64} atas
            // AES-256-CBC (IV 16 byte nol) + JSON model —
            // dikenali dari NAMA file persis (hanya 9
            // model yang didukung) + validasi penuh di
            // SubwaySave.parse (pembungkus ketat +
            // dekripsi + penanda struktur model), jadi
            // tidak mungkin salah tembak file lain.
            // Berkas identitas/sinkronisasi folder yang
            // sama (identity.json, cloud_sync.json,
            // data_consent.json, profile_flag.json)
            // TIDAK ada di peta model — tidak akan pernah
            // terbuka sebagai Subway.
            if (SubwaySave.isSubwayFile(name, bytes)) {
                val doc = SubwaySave.parse(name, bytes)
                val file = doc?.let { SaveFile.parseSubway(name, it) }
                if (file == null) {
                    toast("File Subway Surfers tidak valid — pembungkus / dekripsi AES / struktur model tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Subway Surfers (${SubwaySave.modelLabel(doc.model)}, AES-256-CBC + JSON)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Warung Life Simulator (simpanan_<n>.json): JSON
            // polos pretty-print indent tab, TANPA enkripsi —
            // dikenali dari NAMA file (pola simpanan_<angka>.json)
            // + parse segmen ketat (fail-closed). File lain di
            // folder yang sama TIDAK cocok pola nama ini:
            // akun.json (sesi login), cadangan_sebelum_cloud.txt
            // (amplop cloud), *.bak, cache — tidak ikut terbuka.
            if (WarungLifeSave.isWarungLifeFile(name) && SaveEntry.isValidUtf8(bytes)) {
                val file = SaveFile.parseWarungLife(name, String(bytes, Charsets.UTF_8))
                if (file == null) {
                    toast("File Warung Life Simulator tidak valid — struktur JSON tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Warung Life Simulator (simpanan JSON, tanpa enkripsi)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Bus Company Manager (busco_save.json /
            // busco_save_v11_backup.json): JSON polos
            // JsonUtility TANPA enkripsi — dikenali dari
            // NAMA file persis + parse ketat struktur
            // BusCoSave (Version=4 + field bernama,
            // fail-closed).
            if (BusCoSave.isBusCoFile(name) && SaveEntry.isValidUtf8(bytes)) {
                val file = SaveFile.parseBusCo(name, String(bytes, Charsets.UTF_8))
                if (file == null) {
                    toast("File Bus Company Manager tidak valid — struktur JSON tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Bus Company Manager (busco_save JSON, tanpa enkripsi)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Cooking Fever (0.save / 1.save / locs /
            // gardens / tutorials + pasangan slotnya):
            // berkas folder Saves eksternal, codec Gear
            // (XOR masker + segel ganda gear_hash) —
            // dikenali dari NAMA file persis + verifikasi
            // ketat ISI: ketiga cek muat game wajib
            // lolos di CookingSave.parse (fail-closed),
            // jadi berkas.save lain yang segelnya tidak
            // cocok tidak terbuka sebagai Cooking Fever.
            // Satu field TERBUKTI bisa diedit: Level
            // Akun pada berkas MAIN (lihat CookingSave);
            // sisanya hanya-lihat. Dialog peringatan
            // kuat tampil setiap berkas Cooking dibuka.
            if (CookingSave.isCookingFile(name)) {
                val file = SaveFile.parseCooking(name, bytes)
                if (file == null) {
                    toast("File Cooking Fever tidak valid — segel Gear (panjang / word0 / masker) tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Cooking Fever (${CookingSave.kindLabel(CookingSave.kindOf(name))}, codec Gear — hanya lihat)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                showCookingWarning()
                return
            }
            // Orang Susah Simulator (semua slot.dat +
            // berkas pendamping di folder eksternal
            // game): magic "OSS2" + GZIP + JSON profil
            // BOM UTF-8 (format 3) — dikenali dari nama
            // pendamping persis ATAU magic OSS1/OSS2
            // pada berkas.dat (multi-slot), dilanjutkan
            // parse ketat OrangSusahSave (format +
            // validasi semantik game, fail-closed), jadi
            // berkas.dat asing (mis. save.dat Happy
            // Mall) tidak terbuka sebagai game ini.
            if (OrangSusahSave.isOrangSusahFile(name, bytes)) {
                val file = SaveFile.parseOrangSusah(name, bytes)
                if (file == null) {
                    toast("File Orang Susah Simulator tidak valid — magic/format/struktur tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Orang Susah Simulator (OSS2 + gzip + JSON, tanpa enkripsi)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Data CDN Plants vs. Zombies 2 (push95;
            // subfolder CDN.<versi> di No_Backup):
            // PlantLevels/PlantMastery/PlantProperties
            //.rton — RTON dialek CDN (penanda larik
            // 0xFD/0xFE, akhir objek 0xFF, RTID 0x83),
            // dikenali dari nama persis + magic RTON,
            // dilanjutkan parse ketat Pvz2Cdn
            // (fail-closed). Dialog peringatan PushKey
            // tampil saat berkas CDN PERTAMA dibuka
            // per sesi.
            if (SaveFile.isPvz2CdnFile(name, bytes)) {
                val file = SaveFile.parsePvz2Cdn(name, bytes)
                if (file == null) {
                    toast("File data CDN Plants vs. Zombies 2 tidak valid — magic/versi/struktur tidak cocok")
                    return
                }
                openPvz2CdnSave(
                    file, bytes, name, uri,
                    "Plants vs. Zombies 2 (data CDN, RTON dialek CDN)")
                return
            }
            // Berkas.rton GENERIK PvZ 2 (push96,
            // kejadian perangkat Kas 4 Des 06:05 WIB —
            // chaosdimension.rton ditolak "File tidak
            // dikenal"): SEMUA berkas.rton di dalam
            // folder CDN.<versi> kini bisa dibuka dengan
            // panel pohon generik codec CDN (tiga berkas
            // dikenal di atas tetap memakai panel
            // khusus). Syarat konteks folder WAJIB:
            // jalur root aktif atau id dokumen SAF harus
            // memuat segmen CDN.<versi> — berkas.rton di
            // luar folder CDN tetap ditolak seperti
            // sebelumnya. Gerbang codec tidak berubah:
            // parse ketat EOF-persis (fail-closed).
            if (SaveFile.isPvz2CdnGenericFile(name, bytes) &&
                cdnFolderHint(uri)
            ) {
                val file = SaveFile.parsePvz2Cdn(name, bytes)
                if (file == null) {
                    toast("File data CDN Plants vs. Zombies 2 tidak valid — magic/versi/struktur tidak cocok")
                    return
                }
                openPvz2CdnSave(
                    file, bytes, name, uri,
                    "Plants vs. Zombies 2 (data CDN generik, RTON dialek CDN)")
                return
            }
            // Plants vs. Zombies 2 (folder eksternal
            // No_Backup, tanpa root): RTON mentah +
            // trailer "DONE", tanpa enkripsi — dikenali
            // dari nama berkas profil + magic RTON,
            // dilanjutkan parse ketat Pvz2Save (versi +
            // objclass + struktur per jenis,
            // fail-closed). Dialog peringatan WAJIB
            // tampil saat membuka (ko-otoritas server
            // game ini, pola dialog buka Cooking).
            if (SaveFile.isPvz2File(name, bytes)) {
                val file = SaveFile.parsePvz2(name, bytes)
                if (file == null) {
                    toast("File Plants vs. Zombies 2 tidak valid — magic/versi/objclass/struktur tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                pvz2LevelMode = false
                fileLabel.text = "File: $name (${bytes.size} byte) — Plants vs. Zombies 2 (RTON, tanpa enkripsi)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                showPvz2Warning()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Routing berdasarkan ISI — penyelamat
            //.rton (push96 tambahan, kejadian perangkat
            // Kas 4 Des 06:26 WIB): berkas.rton yang
            // TIDAK diklaim cabang mana pun di atas —
            // bukan tiga berkas CDN khusus, petunjuk
            // folder CDN tidak tersedia (mis. dibuka
            // lewat pemilih biasa dari salinan di folder
            // lain), bukan nama profil — tetap dicoba ke
            // codec CDN generik. Gerbangnya murni ISI:
            // parse ketat EOF-persis dialek CDN
            // (isPvz2CdnGenericFile menjalankan parse
            // penuh). Lolos -> terbuka sebagai Pvz2Cdn
            // generik; codec menolak juga -> berkas
            // jatuh ke rantai "tidak dikenal" di bawah,
            // persis seperti sebelumnya.
            if (name.lowercase().endsWith(".rton") &&
                SaveFile.isPvz2CdnGenericFile(name, bytes)
            ) {
                val file = SaveFile.parsePvz2Cdn(name, bytes)
                if (file != null) {
                    openPvz2CdnSave(
                        file, bytes, name, uri,
                        "Plants vs. Zombies 2 (data CDN generik — routing isi, RTON dialek CDN)")
                    return
                }
            }
            // OTR 2 — Offroad Simulator (config.dat /
            // config.datB): kontainer biner "2CFG" +
            // segel integritas MD5, TANPA enkripsi —
            // dikenali dari ISI secara ketat: magic +
            // framing entri pas + segel MD5 wajib
            // cocok (fail-closed di OtrSave), jadi
            // tidak mungkin salah tembak file lain.
            if (OtrSave.isOtrFile(bytes)) {
                val doc = OtrSave.parse(bytes)
                val file = doc?.let { SaveFile.parseOtr(name, it) }
                if (file == null) {
                    toast("File OTR 2 tidak valid — segel MD5 / struktur tidak cocok")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = null
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — OTR 2 – Offroad Simulator (config.dat, segel MD5)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            // Citampi (.sav): key/IV acak per file, tersimpan di file —
            // decrypt pakai CitampiCrypto, simpan ulang pakai key/IV asli.
            if (CitampiCrypto.isCitampiFile(name)) {
                val dec = CitampiCrypto.decrypt(bytes)
                val file = dec?.let { SaveFile.parseCitampi(name, it) }
                if (file == null) {
                    toast("Decrypt gagal — file.sav rusak atau bukan save Citampi")
                    return
                }
                SaveStore.file = file
                SaveStore.originalBytes = bytes
                SaveStore.documentName = name
                SaveStore.keyStr = ""
                SaveStore.citampi = dec
                SaveStore.sniper = null
                documentUri = uri
                fileLabel.text = "File: $name (${bytes.size} byte) — Citampi (.sav)"
                statusLabel.text = file.decryptSummary()
                refreshList()
                toast("Dibuka: ${file.entries.size} entri")
                return
            }
            SaveStore.citampi = null
            SaveStore.sniper = null
            SaveStore.criminalCase = null
            val keyName = TahuCrypto.keyNameForFile(name)
            if (keyName == null) {
                // push101-EXT (generalisasi 14:12 WIB):
                // seluruh deteksi save di atas sudah
                // berjalan dan menolak berkas ini; sebelum
                // dinding tidak-dikenal, beri rute
                // pratinjau umum kesempatannya. Bila rute
                // juga menolak, pesan lama tampil persis
                // seperti sebelumnya.
                if (!cobaRutePratinjauPemilih(bytes, name)) {
                    toast(unknownFileToast(name))
                }
                return
            }
            // Sejak v1.50.0 tidak ada lagi keyStr: kunci
            // file Tahu tidak pernah keluar dari vault
            // Rust — parse mendekripsi menurut nama file.
            val file = SaveFile.parse(name, bytes, keyName)
            if (file == null) {
                toast("Decrypt gagal — key tidak cocok atau file rusak")
                return
            }
            SaveStore.file = file
            SaveStore.originalBytes = bytes
            SaveStore.documentName = name
            SaveStore.keyStr = ""
            documentUri = uri
            fileLabel.text = "File: $name (${bytes.size} byte) — key: $keyName"
            statusLabel.text = file.decryptSummary()
            refreshList()
            toast("Dibuka: ${file.entries.size} entri")
        } catch (e: Exception) {
            toast("Gagal membuka file: ${e.message}")
        }
    }

    /** Alur buka file Sniper 3D: pakai Guid tersimpan bila ada, bila tidak (atau salah) tanya ke user. */
    private fun openSniper(bytes: ByteArray, name: String, uri: Uri?) {
        val hash = SniperCrypto.fileHash(bytes)
        val stored = SniperCrypto.loadGuid(this, hash)
        if (stored != null) {
            val dec = SniperCrypto.decrypt(bytes, stored)
            if (dec != null) {
                openSniperFile(dec, bytes, name, uri)
                return
            }
            toast("Guid tersimpan tidak cocok dengan file ini — masukkan Guid yang benar")
        }
        askSniperGuid(bytes, name, uri, hash)
    }

    /** Dialog minta Guid pemain (32 hex, boleh pakai '-'). */
    private fun askSniperGuid(bytes: ByteArray, name: String, uri: Uri?, hash: String) {
        val input = EditText(this)
        input.hint = "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
        AlertDialog.Builder(this)
            .setTitle("Guid pemain Sniper 3D")
            .setMessage("File save Sniper 3D dienkripsi dengan userId pemain (Guid) — lihat di profil/akun game. Masukkan 32 karakter hex (boleh pakai tanda -).")
            .setView(input)
            .setPositiveButton("Buka") { _, _ ->
                val guid = SniperCrypto.normalizeGuid(input.text.toString())
                if (guid == null) {
                    toast("Format Guid salah — harus 32 karakter hex")
                    return@setPositiveButton
                }
                val dec = SniperCrypto.decrypt(bytes, guid)
                if (dec == null) {
                    toast("Guid salah atau file bukan dari akun ini")
                    return@setPositiveButton
                }
                SniperCrypto.saveGuid(this, hash, guid)
                openSniperFile(dec, bytes, name, uri)
            }
            .setNegativeButton("Batal", null)
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /** File Sniper berhasil di-decrypt — isi SaveStore + UI seperti game lain. */
    private fun openSniperFile(dec: SniperCrypto.Decrypted, bytes: ByteArray, name: String, uri: Uri?) {
        val file = SaveFile.parseSniper(name, dec)
        if (file == null) {
            toast("Decrypt berhasil tapi isi file tidak bisa di-parse")
            return
        }
        SaveStore.file = file
        SaveStore.originalBytes = bytes
        SaveStore.documentName = name
        SaveStore.keyStr = ""
        SaveStore.citampi = null
        SaveStore.sniper = dec
        documentUri = uri
        fileLabel.text = "File: $name (${bytes.size} byte) — Sniper 3D (.bin)"
        statusLabel.text = file.decryptSummary()
        refreshList()
        toast("Dibuka: ${file.entries.size} entri")
    }

    /** File Criminal Case berhasil di-decrypt — isi SaveStore + UI seperti game lain. */
    private fun openCriminalCaseFile(dec: CriminalCaseCrypto.Decrypted, bytes: ByteArray, name: String, uri: Uri?) {
        val file = SaveFile.parseCriminalCase(name, dec)
        if (file == null) {
            toast("Decrypt berhasil tapi isi file tidak bisa di-parse")
            return
        }
        SaveStore.file = file
        SaveStore.originalBytes = bytes
        SaveStore.documentName = name
        SaveStore.keyStr = ""
        SaveStore.citampi = null
        SaveStore.sniper = null
        SaveStore.criminalCase = dec.keyMaterial
        documentUri = uri
        fileLabel.text = "File: $name (${bytes.size} byte) — Criminal Case (AES-256-CBC, kunci blank.png)"
        statusLabel.text = file.decryptSummary()
        refreshList()
        toast("Dibuka: ${file.entries.size} entri")
    }


    // ===== Pilih Game (Root) =====
    // Daftar game di GamePaths; ketuk nama game -> telusuri
    // folder save-nya (disaring: hanya file/folder yang
    // berhubungan dengan save data game itu) -> file dibaca
    // langsung lewat root (RootHelper/su), dan Simpan menulis
    // kembali ke sana. Semua panggilan su berjalan di thread
    // latar karena panggilan pertama bisa memicu dialog izin
    // root. Dialog TIDAK tertutup oleh sentuhan di luar
    // (permintaan user) — tutup lewat tombol Batal/pilihan.

    /**
     * Satu baris dialog daftar (ikon aplikasi / glif + judul + keterangan).
     * [header] (push100): baris judul seksi — dirender tebal
     * tanpa ikon/glif dan tidak bisa diketuk; dipakai pemilih
     * pak PUBG untuk memisahkan grup sumber (Saved/Paks vs
     * OBB). Default false = perilaku semua dialog lama utuh.
     */
    private data class DialogRow(
        val title: String,
        val sub: String,
        val icon: android.graphics.drawable.Drawable? = null,
        val glyph: String? = null,
        val header: Boolean = false,
    )

    private inner class DialogAdapter(private val rows: List<DialogRow>) : BaseAdapter() {
        // Indeks baris asli yang sedang tampil (push91:
        // saringan pencarian pemilih game). Default =
        // semua baris berurutan, jadi dialog tanpa
        // pencarian berperilaku persis seperti sebelumnya;
        // baris asli tetap bisa diubah pemanggil (ikon web)
        // lewat indeks katalognya.
        private var visible: List<Int> = rows.indices.toList()

        /** Indeks baris asli untuk posisi tampil [position]. */
        fun originalIndex(position: Int): Int = visible[position]

        /** Terapkan saringan: daftar indeks baris asli yang cocok. */
        fun setFilter(indices: List<Int>) {
            visible = indices
            notifyDataSetChanged()
        }

        override fun getCount(): Int = visible.size
        override fun getItem(position: Int): Any = rows[visible[position]]
        override fun getItemId(position: Int): Long = visible[position].toLong()

        // Baris header (push100) tidak bisa diketuk dan tidak
        // berkeadaan tertekan; baris biasa selalu aktif.
        override fun isEnabled(position: Int): Boolean =
            !rows[visible[position]].header

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(parent.context)
                .inflate(R.layout.row_dialog, parent, false)
            val row = rows[visible[position]]
            val iconView = view.findViewById<ImageView>(R.id.rowIcon)
            val glyphView = view.findViewById<TextView>(R.id.rowGlyph)
            val titleView = view.findViewById<TextView>(R.id.rowTitle)
            if (row.header) {
                // Judul seksi (push100): tanpa ikon/glif, judul
                // tebal sedikit lebih besar. Semua atribut yang
                // diubah di sini WAJIB dipulihkan di cabang baris
                // biasa karena view didaur ulang antarjenis.
                iconView.visibility = View.GONE
                glyphView.visibility = View.GONE
                titleView.text = row.title
                titleView.typeface = Typeface.DEFAULT_BOLD
                titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                val subViewH = view.findViewById<TextView>(R.id.rowSub)
                subViewH.text = row.sub
                subViewH.visibility = View.GONE
                return view
            }
            titleView.typeface = Typeface.DEFAULT
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            if (row.icon != null) {
                iconView.setImageDrawable(row.icon)
                iconView.visibility = View.VISIBLE
                glyphView.visibility = View.GONE
            } else {
                iconView.visibility = View.GONE
                glyphView.visibility = View.VISIBLE
                glyphView.text = row.glyph ?: "•"
            }
            view.findViewById<TextView>(R.id.rowTitle).text = row.title
            val subView = view.findViewById<TextView>(R.id.rowSub)
            subView.text = row.sub
            subView.visibility = if (row.sub.isEmpty()) View.GONE else View.VISIBLE
            return view
        }
    }

    /**
     * Dialog daftar aplikasi: judul + subjudul + baris berikon, tidak bisa ditutup sentuhan luar.
     * [scrollKey] (push82): kunci ingatan posisi scroll daftar ini —
     * posisi terakhir (indeks teratas + offset) disimpan saat dialog
     * ditutup dan dipulihkan saat daftar yang sama tampil lagi,
     * BUKAN mulai dari atas (syarat Kas untuk daftar berkas game,
     * diterapkan ke semua dialog daftar). Null = tanpa ingatan.
     */
    private fun showListDialog(
        title: String,
        sub: String,
        rows: List<DialogRow>,
        scrollKey: String? = null,
        searchKeys: List<String>? = null,
        onAdapter: ((DialogAdapter) -> Unit)? = null,
        // (push106, Feature A — perintah Kas 4 Des
        // 15:59 WIB) Bila true, memilih baris TIDAK
        // menutup dialog daftar ini: dialog yang dibuka
        // onPick tampil DI ATASnya, dan daftar ini muncul
        // lagi persis seperti semula (posisi gulir +
        // pengelompokan utuh, tanpa pindai ulang) begitu
        // dialog di atasnya ditutup. Bawaan false =
        // perilaku lama persis untuk semua pemanggil lain.
        tetapTerbukaSaatPilih: Boolean = false,
        onPick: (Int) -> Unit,
    ) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_list, null)
        view.findViewById<TextView>(R.id.dlgTitle).text = title
        val subView = view.findViewById<TextView>(R.id.dlgSub)
        subView.text = sub
        subView.visibility = if (sub.isEmpty()) View.GONE else View.VISIBLE
        val list = view.findViewById<ListView>(R.id.dlgList)
        val adapter = DialogAdapter(rows)
        list.adapter = adapter
        // Scrollbar cepat yang bisa ditarik (push82): thumb
        // fast-scroll bawaan ListView bisa diseret untuk
        // melompat jauh di daftar panjang.
        list.isFastScrollEnabled = true
        if (searchKeys != null) {
            // Kotak pencarian (push91, perintah Kas 3 Des
            // 19:47 WIB — katalog game makin banyak): disisipkan
            // tepat di atas daftar di dalam layout dialog yang
            // sama; mengetik menyaring baris secara langsung
            // lewat DialogAdapter.setFilter, klik tetap
            // melaporkan indeks baris ASLI. Mengosongkan kotak
            // mengembalikan daftar penuh; saringan kosong
            // menampilkan teks "Tidak ada game yang cocok".
            val parent = list.parent as? ViewGroup
            if (parent != null) {
                val listIndex = parent.indexOfChild(list)
                val searchBox = EditText(this).apply {
                    hint = "Cari game (nama / paket)…"
                    setSingleLine()
                }
                parent.addView(searchBox, listIndex)
                (searchBox.layoutParams as? ViewGroup.MarginLayoutParams)
                    ?.setMargins(0, dp(8), 0, 0)
                val emptyLabel = TextView(this).apply {
                    text = "Tidak ada game yang cocok"
                    gravity = Gravity.CENTER
                    visibility = View.GONE
                    setPadding(dp(16), dp(24), dp(16), dp(24))
                }
                parent.addView(emptyLabel, listIndex + 1)
                searchBox.addTextChangedListener(object : TextWatcher {
                    override fun afterTextChanged(s: Editable?) {
                        val q = s?.toString()?.trim()
                            ?.lowercase().orEmpty()
                        val match = if (q.isEmpty()) {
                            rows.indices.toList()
                        } else {
                            rows.indices.filter { idx ->
                                searchKeys[idx].lowercase().contains(q)
                            }
                        }
                        adapter.setFilter(match)
                        emptyLabel.visibility =
                            if (match.isEmpty()) View.VISIBLE
                            else View.GONE
                    }

                    override fun beforeTextChanged(
                        s: CharSequence?, a: Int, b: Int, c: Int,
                    ) {
                    }

                    override fun onTextChanged(
                        s: CharSequence?, a: Int, b: Int, c: Int,
                    ) {
                    }
                })
            }
        }
        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .setNegativeButton("Batal", null)
            .create()
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        if (scrollKey != null) {
            // Simpan posisi saat dialog ditutup dengan cara
            // apa pun (pilihan dibuat / Batal) — dismiss
            // dipanggil di kedua jalur.
            dialog.setOnDismissListener {
                val top = list.getChildAt(0)?.top ?: 0
                GamePaths.ScrollMemory.save(
                    scrollKey, list.firstVisiblePosition, top - list.paddingTop,
                )
            }
        }
        list.setOnItemClickListener { _, _, position, _ ->
            // Baris header (push100) bukan pilihan: jangan
            // tutup dialog dan jangan panggil onPick. (Adapter
            // juga menandainya tidak aktif lewat isEnabled;
            // penjaga ini lapis kedua.)
            if ((adapter.getItem(position) as? DialogRow)?.header == true) {
                return@setOnItemClickListener
            }
            // (push106, Feature A) Daftar yang diminta
            // tetap hidup tidak ditutup di sini — ia
            // menunggu di bawah dialog berikutnya. Gulir
            // tidak perlu disimpan/dipulihkan untuk jalur
            // ini karena ListView-nya tidak pernah musnah;
            // ingatan gulir tetap disimpan saat dialog
            // akhirnya ditutup lewat Batal, seperti biasa.
            if (!tetapTerbukaSaatPilih) {
                dialog.dismiss()
            }
            // Posisi tampil -> indeks baris asli (identitas
            // bila tanpa saringan pencarian, push91).
            onPick(adapter.originalIndex(position))
        }
        dialog.show()
        // Gaya tombol aksi bersama (push101) untuk dialog
        // daftar — menutup jalur pembangun bersama ini.
        try {
            UiStyle.styleDialogButtons(dialog)
        } catch (e: Exception) {
            // Gaya tombol gagal tidak fatal.
        }
        if (scrollKey != null) {
            val saved = GamePaths.ScrollMemory.restore(scrollKey, rows.size)
            if (saved != null) {
                list.post { list.setSelectionFromTop(saved.first, saved.second) }
            }
        }
        // Pemanggil yang perlu memperbarui baris sesudah dialog
        // tampil (ikon web push83) menerima adapter di sini;
        // pemanggil lama tidak berubah (parameter opsional).
        if (onAdapter != null) onAdapter(adapter)
    }

    /**
     * Tampilkan dialog daftar bawaan (setItems) dengan
     * scrollbar cepat yang bisa ditarik (push82) — untuk
     * pemilih berdaftar panjang yang tidak lewat
     * showListDialog (pemilih Subway, item PC Simulator,
     * penghitung token, tipe bangunan, dst.).
     */
    private fun AlertDialog.Builder.showFastScroll(): AlertDialog {
        val dialog = show()
        try {
            dialog.listView?.isFastScrollEnabled = true
        } catch (e: Exception) {
            // Daftar dialog tidak tersedia — abaikan.
        }
        // Gaya tombol aksi bersama (push101).
        try {
            UiStyle.styleDialogButtons(dialog)
        } catch (e: Exception) {
            // Gaya tombol gagal tidak fatal.
        }
        return dialog
    }

    private fun showGamePicker() {
        Thread {
            val rootOk = RootHelper.isRootAvailable()
            // Deteksi terpasang dihitung di thread latar: probe
            // root adalah proses su (lambat), tidak boleh di UI
            // thread.
            //
            // PackageManager TIDAK cukup sendirian (perbaikan
            // push80): aplikasi ini targetSdk 34 dan Android 11+
            // menyaring visibilitas paket — getApplicationIcon /
            // getPackageInfo melempar NameNotFoundException untuk
            // paket yang sebenarnya TERPASANG tapi tidak masuk
            // himpunan visibilitas otomatis perangkat ini, bila
            // paketnya tidak dideklarasikan di <queries> manifest.
            // Terbukti di HP user pada v1.61.0: Bus Company
            // Manager terpasang + save-nya ada, tapi barisnya
            // tampil "Tidak terpasang" + ikon generik, sementara
            // game lain yang kebetulan terlihat PackageManager
            // tampil normal — padahal kode deteksinya satu jalur
            // seragam untuk semua game. Manifest kini
            // mendeklarasikan semua paket katalog di <queries>;
            // sebagai lapis kedua, game yang tetap tidak terlihat
            // PackageManager diputuskan dari tanah-kebenaran
            // fitur ini sendiri: folder save katalognya ada atau
            // tidak menurut root (dialog ini memang hanya jalan
            // bila root tersedia).
            val pmInfo = HashMap<String, Pair<android.graphics.drawable.Drawable?, String?>>()
            val hasSaveFolder = HashMap<String, Boolean>()
            // Baris (indeks katalog + paket) yang ikonnya belum
            // didapat dari PackageManager maupun cache disk —
            // diambil dari web sesudah dialog tampil (push83).
            val webFetch = ArrayList<Pair<Int, String>>()
            if (rootOk) {
                for ((index, game) in GamePaths.GAMES.withIndex()) {
                    var icon: android.graphics.drawable.Drawable? = null
                    var version: String? = null
                    try {
                        icon = packageManager.getApplicationIcon(game.pkg)
                        @Suppress("DEPRECATION")
                        version = packageManager.getPackageInfo(game.pkg, 0).versionName
                    } catch (e: Exception) {
                        // Tidak terlihat PackageManager — belum
                        // tentu tidak terpasang; probe root yang
                        // memutuskan di bawah.
                    }
                    // Lapis 2 (push83): cache disk ikon web dari
                    // sesi sebelumnya — lokal + seketika, tanpa
                    // jaringan, dan tidak pernah diambil ulang
                    // selama cache sehat. Cache rusak (tidak
                    // ter-decode) dihapus dan dianggap tidak ada.
                    if (icon == null) icon = cachedGameIcon(game.pkg)
                    pmInfo[game.pkg] = icon to version
                    if (icon == null && version == null) {
                        hasSaveFolder[game.pkg] = RootHelper.exists(game.path)
                    }
                    if (icon == null) webFetch.add(index to game.pkg)
                }
            }
            runOnUiThread {
                if (!rootOk) {
                    toast("Root tidak tersedia — fitur ini butuh akses root (Magisk / KernelSU Next / SuperSU)")
                    return@runOnUiThread
                }
                // Ikon + versi diambil dari APK game yang terpasang
                // (PackageManager — tidak perlu root); ikon yang
                // masih kosong sesudah lapis cache diisi belakangan
                // oleh lapis web (push83), jadi daftar barisnya
                // harus bisa diubah sesudah dialog tampil.
                val rows = GamePaths.GAMES.map { game ->
                    val info = pmInfo[game.pkg]
                    val icon = info?.first
                    val version = info?.second
                    val sub = when {
                        version != null -> "Terpasang • versi $version • ${game.note}"
                        icon != null -> game.note
                        hasSaveFolder[game.pkg] == true ->
                            "Terpasang • versi tidak terbaca • ${game.note}"
                        else -> "Tidak terpasang • ${game.note}"
                    }
                    DialogRow(game.name, sub, icon, if (icon == null) "🎮" else null)
                }.toMutableList()
                showListDialog(
                    "Pilih Game (Root)",
                    "Save dibuka langsung dari folder data game — tanpa salin file",
                    rows,
                    scrollKey = "picker:game",
                    // Pencarian pemilih game (push91): kata
                    // kunci per baris = nama game + nama
                    // paketnya, sejajar indeks katalog.
                    searchKeys = GamePaths.GAMES.map {
                        it.name + " " + it.pkg
                    },
                    onPick = { which ->
                        val game = GamePaths.GAMES[which]
                        // PUBG Mobile (push99): entri katalog
                        // ini penampil pak baca-saja, BUKAN
                        // penjelajah folder save — alihkan ke
                        // daftar pak khusus (Saved/Paks + pak
                        // di dalam OBB).
                        if (game.pkg == "com.tencent.ig") {
                            showPubgPakList()
                        } else if (game.pkg == BussidViewer.PKG) {
                            // BUSSID (push103): entri katalog
                            // ini penampil mod baca-saja, BUKAN
                            // penjelajah folder save — alihkan
                            // ke daftar mod khusus (pola entri
                            // PUBG di atas).
                            showBussidModList()
                        } else {
                            browseRootFolder(game, game.path, rootLevel = true)
                        }
                    },
                    onAdapter = { adapter ->
                        // Lapis 3 (push83): ikon web untuk baris
                        // yang masih berglif — diambil di thread
                        // latar SESUDAH dialog tampil (UI tidak
                        // menunggu jaringan), disimpan ke cache
                        // disk, lalu barisnya diperbarui di tempat.
                        // Gagal total (offline / sumber menolak)
                        // = glif tetap, tanpa pesan kesalahan.
                        if (webFetch.isNotEmpty()) {
                            Thread {
                                for ((index, pkg) in webFetch) {
                                    val fetched = fetchWebGameIcon(pkg) ?: continue
                                    runOnUiThread {
                                        if (index < rows.size && rows[index].icon == null) {
                                            rows[index] = rows[index].copy(icon = fetched)
                                            adapter.notifyDataSetChanged()
                                        }
                                    }
                                }
                            }.start()
                        }
                    },
                )
            }
        }.start()
    }

    // --- Ikon game dari web (push83) ------------------------------------
    //
    // Lapis cadangan ikon dialog Pilih Game, di atas PackageManager
    // (push80) dan probe root: bila ikon game tidak didapat dari
    // perangkat (game tidak terpasang / tidak terlihat
    // PackageManager), ikonnya diambil OTOMATIS dari halaman Google
    // Play paket itu — ide user 3 Des 14:44 WIB (ia menyebut
    // APKPure / APKMirror; uji sumber dari VM membuktikan keduanya
    // menolak akses non-browser — HTTP 403 Cloudflare untuk kelima
    // paket uji, halaman aplikasi langsung pun sama — sedangkan
    // Google Play lolos 5/5 paket uji dengan ikon PNG 512px.
    // Urutan per paket: (1) PackageManager,
    // (2) cache disk di cacheDir/game_icons (unduhan sesi
    // sebelumnya; tidak pernah diambil ulang selama cache sehat),
    // (3) web — async, sesudah dialog tampil. Gagal total = glif
    // 🎮 seperti sebelumnya, tanpa pesan kesalahan.
    //
    // Privasi: aplikasi hanya menghubungi play.google.com +
    // play-lh.googleusercontent.com saat dialog Pilih Game dibuka
    // DAN ikon paket belum ada di cache; yang terkirim hanya nama
    // paket di URL (sama seperti membuka halaman Play paket itu di
    // browser) + alamat IP perangkat ke Google. Tidak ada data
    // save / data pribadi yang ikut terkirim.

    /** Berkas cache ikon web satu paket (isi = byte gambar apa adanya). */
    private fun gameIconCacheFile(pkg: String): File =
        File(File(cacheDir, "game_icons"), "$pkg.png")

    /** Ikon dari cache disk; null bila belum ada / rusak (rusak -> dihapus). */
    private fun cachedGameIcon(pkg: String): android.graphics.drawable.Drawable? {
        val f = gameIconCacheFile(pkg)
        if (!f.isFile || f.length() == 0L) return null
        val bmp = try {
            android.graphics.BitmapFactory.decodeFile(f.absolutePath)
        } catch (e: Exception) {
            null
        }
        if (bmp == null) {
            try { f.delete() } catch (e: Exception) { /* abaikan */ }
            return null
        }
        return android.graphics.drawable.BitmapDrawable(resources, bmp)
    }

    /**
     * Ambil ikon paket dari web (Google Play) di thread latar:
     * halaman details -> URL ikon (parsePlayIconUrl) -> unduh ikon
     * -> validasi decode -> tulis cache -> kembalikan Drawable.
     * Null pada kegagalan apa pun (offline, HTTP != 200, gambar
     * tidak ter-decode) — pemanggil membiarkan glif apa adanya.
     */
    private fun fetchWebGameIcon(pkg: String): android.graphics.drawable.Drawable? {
        val page = httpGetBytes(
            "https://play.google.com/store/apps/details?id=$pkg&hl=en_US&gl=US",
        ) ?: return null
        val iconUrl = parsePlayIconUrl(String(page, Charsets.UTF_8)) ?: return null
        val bytes = httpGetBytes(iconUrl) ?: return null
        val bmp = try {
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (e: Exception) {
            null
        } ?: return null
        try {
            val f = gameIconCacheFile(pkg)
            f.parentFile?.mkdirs()
            val tmp = File(f.parentFile, "$pkg.tmp")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(f)) {
                // Rename gagal (jarang): tulis langsung; kegagalan
                // cache tidak membatalkan ikon yang sudah didapat.
                try { f.writeBytes(bytes) } catch (e: Exception) { /* abaikan */ }
                try { tmp.delete() } catch (e: Exception) { /* abaikan */ }
            }
        } catch (e: Exception) {
            // Cache gagal tidak fatal — ikon tetap tampil sesi ini.
        }
        return android.graphics.drawable.BitmapDrawable(resources, bmp)
    }

    /** GET byte mentah; null bila HTTP != 200 / pengecualian apa pun. */
    private fun httpGetBytes(url: String): ByteArray? {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 6000
            conn.readTimeout = 6000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36",
            )
            if (conn.responseCode != 200) null
            else conn.inputStream.use { it.readBytes() }
        } catch (e: Exception) {
            null
        } finally {
            try { conn?.disconnect() } catch (e: Exception) { /* abaikan */ }
        }
    }

    /**
     * Ekstrak URL ikon dari HTML halaman Google Play: utama
     * og:image; cadangan <img itemprop="image"> (src / srcset).
     * URL yang ber-sufiks ukuran dinormalkan ke varian PNG 192px
     * (=s192 — terbukti dari uji sumber: 192x192 ±45 KB vs
     * 512x512 ±250-450 KB; cukup tajam untuk ikon daftar); URL
     * tanpa sufiks dibiarkan apa adanya. Murni string — diuji
     * harness gerbang terhadap sampel HTML Play asli.
     */
    private fun parsePlayIconUrl(html: String): String? {
        var raw = Regex("""property="og:image"\s+content="([^"]+)"""").find(html)?.groupValues?.get(1)
        if (raw == null) {
            raw = Regex("""content="([^"]+)"\s+property="og:image"""").find(html)?.groupValues?.get(1)
        }
        if (raw == null) {
            val img = Regex("""<img[^>]*itemprop="image"[^>]*>""").find(html)?.value
            if (img != null) {
                raw = Regex("""src="(https://play-lh\.googleusercontent\.com/[^"]+)"""").find(img)?.groupValues?.get(1)
                    ?: Regex("""srcset="(https://play-lh\.googleusercontent\.com/[^"\s,]+)""").find(img)?.groupValues?.get(1)
            }
        }
        if (raw == null || !raw.startsWith("https://play-lh.googleusercontent.com/")) return raw
        val base = Regex("""=[sw]\d+.*$""").replace(raw, "")
        return if (base != raw) "$base=s192" else raw
    }

    /**
     * Jelajahi folder save satu game lewat root. Di tingkat
     * pertama isi disaring per game (GamePaths.acceptsFile /
     * acceptsDir) supaya yang tampil hanya yang berhubungan
     * dengan save data; di dalam subfolder semua ditampilkan.
     */
    private fun browseRootFolder(
        game: GamePaths.Game, dirPath: String, rootLevel: Boolean,
        quiet: Boolean = false,
        onlyIfSiblings: Boolean = false,
        currentPath: String? = null,
    ) {
        Thread {
            val raw = RootHelper.listDir(dirPath)
            val exists = if (raw == null) RootHelper.exists(dirPath) else true
            // Diagnostik dihitung di thread latar (proses su
            // lambat): dialog kegagalan berisi hasil probe
            // tiap strategi root, bukan toast saja (v1.22.0).
            val diag = if (raw == null && !quiet) RootHelper.probe(dirPath) else null
            runOnUiThread {
                if (raw == null) {
                    if (!exists) clearFolderResume()
                    // Mode senyap (resume saat aplikasi dibuka):
                    // folder basi cukup dibersihkan, jangan
                    // menyambut user dengan dialog error.
                    if (!quiet) {
                        showRootFailureDialog(
                            if (!exists) "Folder ${game.name} tidak ditemukan"
                            else "Folder ${game.name} tidak bisa dibaca",
                            dirPath,
                            diag,
                            if (!exists && rootLevel) {
                                "Game mungkin belum terpasang atau belum pernah dimainkan.\n\n"
                            } else {
                                ""
                            },
                            installPkg = if (!exists && rootLevel) game.pkg else null,
                        )
                    }
                    return@runOnUiThread
                }
                saveFolderResume(game.name, dirPath)
                val entries = raw
                    .filter { e ->
                        !rootLevel || if (e.isDir) game.acceptsDir(e.name) else game.acceptsFile(e.name)
                    }
                    .sortedWith(compareBy({ !it.isDir }, { it.name.lowercase() }))
                if (onlyIfSiblings) {
                    // Sesudah simpan (push82): daftar hanya
                    // ditampilkan lagi bila di folder ini
                    // masih ada berkas LAIN game yang sama
                    // selain yang baru disimpan — game
                    // satu-berkas mempertahankan perilaku
                    // lama (tanpa dialog susulan).
                    val curName = currentPath?.let { File(it).name } ?: ""
                    val siblings = GamePaths.countSiblingFiles(
                        game, rootLevel,
                        entries.map { it.name to it.isDir }, curName,
                    )
                    if (siblings == 0) return@runOnUiThread
                }
                val rows = ArrayList<DialogRow>()
                val actions = ArrayList<() -> Unit>()
                if (!rootLevel) {
                    val parent = File(dirPath).parent ?: game.path
                    rows.add(DialogRow("Kembali", parent, null, "⬅"))
                    actions.add { browseRootFolder(game, parent, parent == game.path) }
                }
                for (e in entries) {
                    val child = dirPath.trimEnd('/') + "/" + e.name
                    if (e.isDir) {
                        rows.add(DialogRow(e.name, "Folder slot/save", null, "📁"))
                        actions.add { browseRootFolder(game, child, rootLevel = false) }
                    } else {
                        rows.add(DialogRow(e.name, "File save", null, "📄"))
                        actions.add { openRootFile(child) }
                    }
                }
                if (entries.isEmpty() && rootLevel) {
                    toast("Tidak ada file save yang cocok di folder ${game.name}")
                    return@runOnUiThread
                }
                showListDialog(game.name, dirPath, rows, scrollKey = "browse:$dirPath") { which -> actions[which]() }
            }
        }.start()
    }

    /**
     * Dialog diagnostik kegagalan akses root: menampilkan
     * hasil RootHelper.probe (hasil tiap strategi root,
     * id + konteks SELinux, ls folder tujuan) supaya
     * penyebab kegagalan terlihat utuh dalam satu tangkapan
     * layar — menggantikan toast singkat (v1.22.0).
     *
     * v1.64.0: dialog ini tampil lewat RichDialog (teks
     * diagnostik panjang bisa di-scroll). Bila installPkg
     * terisi (kasus folder game katalog tidak ditemukan di
     * level akar — game mungkin belum terpasang), dialog
     * menambah tombol netral "Pasang dari Play Store" yang
     * membuka halaman Play Store paket itu; nama paket
     * selalu dari entri katalog GamePaths game yang sedang
     * dibuka, tidak pernah ditulis tangan per game
     * (perintah Kas 3 Des 18:58 WIB).
     */
    private fun showRootFailureDialog(
        title: String, path: String, diag: String?, prefix: String,
        installPkg: String? = null,
    ) {
        RichDialog.show(
            activity = this,
            title = title,
            message = prefix + "Path: " + RootHelper.normalize(path) + "\n\n" +
                (diag ?: "(diagnostik tidak tersedia)"),
            positiveLabel = "Tutup",
            neutralLabel = if (installPkg != null) "Pasang dari Play Store" else null,
            onNeutral = installPkg?.let { pkg ->
                { openPlayStorePage(pkg) }
            },
        )
    }

    /**
     * Buka halaman Play Store satu game (v1.64.0): intent
     * market:// lebih dulu; bila tidak ada aplikasi yang
     * menanganinya, jatuh ke URL https Play Store; bila itu
     * pun gagal, cukup toast. pkg = nama paket dari katalog
     * GamePaths.
     */
    private fun openPlayStorePage(pkg: String) {
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
            )
        } catch (e: Exception) {
            try {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(
                            "https://play.google.com/store/apps/details?id=$pkg"
                        ),
                    )
                )
            } catch (e2: Exception) {
                toast("Tidak bisa membuka Play Store")
            }
        }
    }

    /** Baca satu file save lewat root lalu buka seperti biasa. */
    private fun openRootFile(path: String) {
        // PUBG Mobile (push99): berkas.pak dari folder game
        // PUBG TIDAK boleh lewat jalur baca biasa — pak bisa
        // 805 MB dan readBytes akan memuatnya utuh ke RAM.
        // Alihkan ke penampil pak (baca per entri lewat Rust).
        if (path.lowercase().endsWith(".pak") &&
            GamePaths.gameForPath(path)?.pkg == "com.tencent.ig"
        ) {
            showPubgViewerUntukBerkas(path)
            return
        }
        // BUSSID (push103): berkas.bussidmod dari
        // penjelajah folder root dibuka di penampil mod
        // (FileSource baca per kebutuhan), BUKAN dimuat
        // utuh ke RAM lewat jalur baca biasa — pola
        // pengalihan PUBG di atas. Validasi isi terjadi
        // di dalam bukaPenampilBussid (uraian penuh).
        if (BussidViewer.adalahNamaMod(File(path).name)) {
            bukaPenampilBussid(File(path), "Folder game")
            return
        }
        Thread {
            val bytes = RootHelper.readBytes(path)
            val exists = if (bytes == null) RootHelper.exists(path) else true
            val diag = if (bytes == null) RootHelper.probe(path) else null
            runOnUiThread {
                if (bytes == null) {
                    showRootFailureDialog(
                        if (!exists) "File tidak ditemukan" else "File tidak bisa dibaca",
                        path,
                        diag,
                        "",
                    )
                    return@runOnUiThread
                }
                SaveStore.rootPath = path
                openSaveBytes(bytes, File(path).name, null)
            }
        }.start()
    }

    /**
     * Sesudah simpan berhasil (push82, perintah Kas
     * 3 Des 14:34 WIB): bila berkas yang baru disimpan
     * berasal dari folder game katalog dan di folder itu
     * masih ada berkas lain game yang sama, tampilkan
     * lagi daftar berkas folder itu — user bisa langsung
     * lanjut mengedit berkas berikutnya (contoh Kas:
     * selesai satu berkas model Subway Surfers, lanjut
     * berkas model lainnya tanpa mengulang Pilih Game
     * dari awal; posisi scroll daftar ikut dipulihkan
     * oleh ingatan scroll showListDialog). Game
     * satu-berkas dan berkas dari pemilih file: tidak
     * ada dialog susulan (perilaku lama). Daftarnya
     * penjelajah folder yang sama persis — tidak ada
     * jalur parse kedua; berkas yang dipilih tetap
     * dibuka lewat openRootFile seperti biasa.
     */
    private fun maybeShowSiblingFiles() {
        val rp = SaveStore.rootPath ?: return
        val game = GamePaths.gameForPath(rp) ?: return
        val dir = GamePaths.parentDir(rp)
        if (dir.isEmpty()) return
        browseRootFolder(
            game, dir, rootLevel = dir == game.path.trimEnd('/'),
            onlyIfSiblings = true, currentPath = rp,
        )
    }

    /**
     * Tombol "Berkas Lain (Game Ini)": buka lagi daftar
     * berkas folder game yang sama dengan berkas yang
     * sedang terbuka (alur penjelajah folder yang ada;
     * ditampilkan selalu atas permintaan eksplisit user,
     * tanpa syarat berkas lain).
     */
    private fun showSiblingFiles() {
        val rp = SaveStore.rootPath ?: run {
            toast("Berkas ini tidak dibuka dari folder game (Pilih Game)")
            return
        }
        val game = GamePaths.gameForPath(rp) ?: run {
            toast("Folder game berkas ini tidak ada di katalog")
            return
        }
        val dir = GamePaths.parentDir(rp)
        if (dir.isEmpty()) return
        browseRootFolder(game, dir, rootLevel = dir == game.path.trimEnd('/'))
    }

    // ===== Penampil PUBG Mobile: Lihat & Ekstrak (push99) =====
    //
    // Penampil BACA-SAJA kontainer.pak UE4 PUBG Mobile:
    // daftar isi pak dibaca parser Rust (VaultNative.pubg*)
    // lewat path/fd read-only, entri pilihan diekstrak ke
    // folder "/storage/emulated/0/Pak TOOL". TIDAK ada
    // jalur tulis ke berkas pak/OBB sumber di blok ini:
    // sumber hanya dibuka read-only, semua tulisan menuju
    // folder tujuan ekstrak atau cacheDir aplikasi.

    /**
     * Satu sumber pak yang bisa dibuka penampil.
     * [bukaHandle] membuka handle Rust (0 = gagal) dan
     * dipanggil di thread latar; objek pendukung yang
     * harus tetap hidup selama handle terbuka (PFD)
     * disimpan di [pegangan] dan ditutup sesudah handle.
     * [tidakBisa] != null = sumber diketahui tidak bisa
     * dibuka (mis. entri OBB terkompresi) dengan alasannya.
     */
    private class SumberPak(
        val namaTampil: String,
        val ukuran: Long,
        val mtime: Long,
        val idCache: String,
        val asal: String,
        val tidakBisa: String?,
        val bukaHandle: () -> Long,
    ) {
        val pegangan: MutableList<Any> = ArrayList()

        /**
         * Alasan kegagalan buka terakhir yang diketahui
         * jalur cadangan (push100) — mis. salinan root
         * ditolak karena melewati batas ukuran. Diutamakan
         * daripada pesan umum saat kegagalan dilaporkan.
         */
        var gagalBuka: String? = null

        /**
         * Pelapor tahap buka (push101): dipanggil dari
         * thread latar pembuka dengan label tahap yang
         * sedang berjalan (dipakai popup "Membuka" untuk
         * menampilkan tahap salin root). Diatur oleh
         * showPubgViewer selama pembukaan berjalan dan
         * dibersihkan sesudahnya; null = tanpa pendengar.
         */
        var laporTahap: ((String) -> Unit)? = null

        /**
         * Kelas sumber pak (push101-EXT, catatan desain
         * Kas 4 Des 14:29 WIB + koreksi 14:31 WIB):
         * deteksi LOKASI berkas menentukan jalur akses
         * untuk kelasnya — baca langsung, fd SAF, salinan
         * cadangan root, atau baca rentang berjendela.
         * Kebijakan akses per pintu masuk: rute pemilih
         * berkas terikat batas platform (hibah SAF); rute
         * katalog memakai metode root yang memang tersedia
         * di perangkat (salinan cadangan root, baca
         * rentang dd) tanpa dibatasi ke batas platform.
         * Pemetaan ini satu-satunya tempat deteksi
         * tinggal; paket penjelajah folder berikutnya
         * memakai kelas yang sama.
         */
        enum class Kelas {
            /** Berkas lepas di jalur yang bisa dibaca proses: baca fd langsung. */
            BERKAS_LEPAS,

            /** Pilihan pengguna lewat pemilih berkas: fd SAF, cadangan salinan cache. */
            PEMILIH_BERKAS,

            /** Android/data (Saved/Paks): pindai root; buka langsung, cadangan salinan root. */
            ANDROID_DATA,

            /** Pak di dalam berkas OBB: baca rentang berjendela (ofset+panjang), tanpa menyalin OBB. */
            ANDROID_OBB,
        }

        /** Kelas sumber sumber ini, diturunkan dari asal + idCache-nya. */
        val kelas: Kelas
            get() = when {
                asal == "Saved/Paks" -> Kelas.ANDROID_DATA
                asal == "Pemilih berkas" -> Kelas.PEMILIH_BERKAS
                asal.startsWith("di dalam ") -> Kelas.ANDROID_OBB
                asal == "Berkas .pak" &&
                    idCache.contains("/pubg_picked/") ->
                    Kelas.PEMILIH_BERKAS
                else -> Kelas.BERKAS_LEPAS
            }
    }

    /** Pak yang sudah pernah dibuka sesi ini (untuk README Pak TOOL). */
    private val pubgPakDiketahui = ArrayList<Pair<String, Int>>()

    /** README Pak TOOL ditulis sekali per sesi, sesudah ekstraksi pertama. */
    private var pubgReadmeDitulis = false

    /** Tutup handle Rust + lepaskan pegangan sumbernya. */
    private fun tutupSumberPubg(sumber: SumberPak, handle: Long) {
        if (handle != 0L) {
            try { VaultNative.pubgClose(handle) } catch (e: Exception) { /* abaikan */ }
        }
        for (g in sumber.pegangan) {
            try {
                (g as? android.os.ParcelFileDescriptor)?.close()
            } catch (e: Exception) {
                // Abaikan — handle sudah ditutup lebih dulu.
            }
        }
        sumber.pegangan.clear()
    }

    /**
     * Sumber pak dari berkas lepas: buka read-only lewat
     * ParcelFileDescriptor lalu serahkan fd-nya ke Rust.
     * PFD disimpan sebagai pegangan supaya fd tetap sah
     * selama handle hidup. Bila fd tidak bisa dibuka oleh
     * proses aplikasi (pak di Android/data aplikasi lain —
     * kejadian perangkat push100), buka dialihkan ke
     * salinan cadangan root (bukaPakLewatRoot); bila fd
     * terbuka tetapi Rust menolaknya (format tidak cocok),
     * kegagalan dilaporkan apa adanya tanpa cadangan.
     */
    private fun sumberPakBerkas(
        path: String,
        asal: String,
        namaTampilLepas: String? = null,
    ): SumberPak {
        val f = File(path)
        val langsung = try {
            val st = if (f.isFile) f.length() to (f.lastModified() / 1000) else null
            st
        } catch (e: Exception) {
            null
        }
        val st = langsung ?: RootHelper.stat(path)
        val sumberRef = arrayOfNulls<SumberPak>(1)
        val sumber = SumberPak(
            namaTampil = namaTampilLepas ?: f.name,
            ukuran = st?.first ?: 0L,
            mtime = st?.second ?: 0L,
            idCache = path,
            asal = asal,
            tidakBisa = null,
            bukaHandle = {
                var pfd: android.os.ParcelFileDescriptor? = null
                var fdTerbuka = false
                try {
                    pfd = android.os.ParcelFileDescriptor.open(
                        File(path),
                        android.os.ParcelFileDescriptor.MODE_READ_ONLY,
                    )
                    fdTerbuka = true
                    val ukuran = sumberRef[0]?.ukuran ?: 0L
                    val h = VaultNative.pubgOpenFd(pfd.fd, 0L, ukuran)
                    if (h == 0L) {
                        try { pfd.close() } catch (e: Exception) { /* abaikan */ }
                        0L
                    } else {
                        sumberRef[0]?.pegangan?.add(pfd)
                        h
                    }
                } catch (e: Exception) {
                    try { pfd?.close() } catch (e2: Exception) { /* abaikan */ }
                    // Bedakan DUA kegagalan (push100): fd SUDAH
                    // terbuka tetapi Rust menolak = format
                    // tidak cocok → gagal apa adanya, cadangan
                    // root tidak ada gunanya. fd TIDAK BISA
                    // dibuka proses aplikasi (kasus Android/
                    // data aplikasi lain) → jalur cadangan
                    // salinan root.
                    if (fdTerbuka) 0L
                    else bukaPakLewatRoot(sumberRef[0], path)
                }
            },
        )
        sumberRef[0] = sumber
        return sumber
    }

    /**
     * Folder salinan cadangan root di cache aplikasi
     * (push100). Isinya berkas.pak salinan untuk sumber
     * lepas yang proses aplikasi tidak bisa buka langsung;
     * kunci namanya ukuran+mtime (PubgPak.copyFileName).
     * cacheDir dibersihkan Android bila penyimpanan
     * menipis, dan sapuan di showPubgPakList membuang
     * salinan yang tidak lagi terdaftar hasil pindai.
     */
    private fun folderSalinanRoot(): File = File(cacheDir, "pubg_rootcopy")

    /**
     * Pastikan salinan lokal [sumber] (berkas lepas di
     * [path]) tersedia lewat jalur cadangan root; null
     * bila cadangan tidak bisa dipakai (alasan dicatat di
     * sumber.gagalBuka). Keputusan murni di
     * PubgPak.keputusanCadangan: tanpa root → gagal;
     * ukuran melewati BATAS_SALIN_ROOT → ditolak; selain
     * itu salin per rentang 4 MiB lewat RootHelper
     *.readRange ke berkas.tmp lalu ganti nama atomik —
     * salinan hanya dianggap sah bila ukurannya PERSIS
     * ukuran sumber. Salinan yang sudah ada dan cocok
     * dipakai ulang (buka berikutnya instan). Berjalan di
     * thread latar (proses su + salin bisa lama).
     */
    private fun pastikanSalinanRoot(sumber: SumberPak, path: String): File? {
        val ukuran = sumber.ukuran
        when (PubgPak.keputusanCadangan(RootHelper.isRootAvailable(), ukuran)) {
            PubgPak.KeputusanCadangan.TANPA_ROOT -> {
                sumber.gagalBuka = "Berkas tidak bisa dibuka langsung oleh " +
                    "proses aplikasi, dan root tidak tersedia untuk jalur " +
                    "cadangan."
                return null
            }
            PubgPak.KeputusanCadangan.TERLALU_BESAR -> {
                sumber.gagalBuka = "Berkas tidak bisa dibuka langsung oleh " +
                    "proses aplikasi. Jalur cadangan root dibatasi " +
                    PubgPak.formatSize(PubgPak.BATAS_SALIN_ROOT) +
                    " per berkas; berkas ini " +
                    PubgPak.formatSize(ukuran) + "."
                return null
            }
            PubgPak.KeputusanCadangan.SALIN_ROOT -> Unit
        }
        val folder = folderSalinanRoot()
        val salinan = File(
            folder,
            PubgPak.copyFileName(sumber.idCache, ukuran, sumber.mtime),
        )
        synchronized(sumber) {
            if (salinan.isFile && salinan.length() == ukuran) return salinan
            // Penyalinan adalah tahap terlama jalur
            // cadangan (push101): laporkan tahapnya ke
            // popup pembuka bila ada pendengar.
            sumber.laporTahap?.invoke("Menyalin pak lewat root…")
            val tmp = File(folder, salinan.name + ".tmp")
            try {
                folder.mkdirs()
                tmp.delete()
                val ok = java.io.FileOutputStream(tmp).use { out ->
                    PubgPak.salinRentang(
                        ukuran,
                        PubgPak.UKURAN_RENTANG_ROOT,
                        { off, len -> RootHelper.readRange(path, off, len) },
                        { data -> out.write(data) },
                    )
                }
                if (!ok || tmp.length() != ukuran) {
                    tmp.delete()
                    sumber.gagalBuka = "Penyalinan berkas lewat root gagal " +
                        "atau tidak lengkap — pak tidak dibuka (fail-closed)."
                    return null
                }
                if (!tmp.renameTo(salinan)) {
                    tmp.delete()
                    sumber.gagalBuka = "Salinan berkas di cache aplikasi " +
                        "tidak bisa disiapkan."
                    return null
                }
            } catch (e: Exception) {
                try { tmp.delete() } catch (e2: Exception) { /* abaikan */ }
                sumber.gagalBuka = "Penyalinan berkas lewat root gagal: " +
                    (e.message ?: "penyebab tidak diketahui")
                return null
            }
        }
        return salinan
    }

    /**
     * Buka handle Rust untuk pak lepas [path] lewat
     * salinan cadangan root (push100): pastikan salinannya
     * ada, lalu buka salinan itu dengan jalur fd yang sama
     * persis dengan buka langsung. PFD salinan disimpan
     * sebagai pegangan sumber seperti jalur langsung.
     */
    private fun bukaPakLewatRoot(sumber: SumberPak?, path: String): Long {
        if (sumber == null) return 0L
        val salinan = pastikanSalinanRoot(sumber, path) ?: return 0L
        var pfd: android.os.ParcelFileDescriptor? = null
        return try {
            pfd = android.os.ParcelFileDescriptor.open(
                salinan,
                android.os.ParcelFileDescriptor.MODE_READ_ONLY,
            )
            val h = VaultNative.pubgOpenFd(pfd.fd, 0L, sumber.ukuran)
            if (h == 0L) {
                try { pfd.close() } catch (e: Exception) { /* abaikan */ }
                sumber.gagalBuka = VaultNative.pubgLastError()
                    ?: "Salinan berkas ditolak oleh pembaca pak."
                0L
            } else {
                sumber.pegangan.add(pfd)
                h
            }
        } catch (e: Exception) {
            try { pfd?.close() } catch (e2: Exception) { /* abaikan */ }
            0L
        }
    }

    /** Penampil untuk satu berkas.pak lepas (jalur openRootFile). */
    private fun showPubgViewerUntukBerkas(path: String) {
        showPubgViewer(sumberPakBerkas(path, "Berkas .pak"))
    }

    /** Folder salinan cache untuk pak dari pemilih berkas
     * (push101-EXT). Terpisah dari folderSalinanRoot:
     * sapuan yatim di showPubgPakList tidak menyentuhnya.
     * Salinan dinamai deterministik lewat
     * PubgPak.copyFileName (uri + ukuran + mtime), jadi
     * memilih berkas yang sama memakai ulang salinannya. */
    private fun folderSalinanUri(): File = File(cacheDir, "pubg_picked")

    /** Ukuran dokumen dari metadata provider (kolom SIZE), null bila tak tersedia. */
    private fun queryUkuranDokumen(uri: Uri): Long? {
        return try {
            contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.SIZE),
                null, null, null,
            )?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Mtime dokumen (detik) dari kolom LAST_MODIFIED provider; 0 bila tak tersedia. */
    private fun queryMtimeDokumen(uri: Uri): Long {
        return try {
            contentResolver.query(
                uri,
                arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED),
                null, null, null,
            )?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) / 1000 else 0L
            } ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    /**
     * Sumber pak dari Uri pemilih berkas (push101-EXT):
     * bukaHandle membuka fd dokumen lewat ContentResolver
     * lalu menyerahkannya ke Rust — pola yang sama persis
     * dengan sumberPakBerkas, termasuk pembedaan
     * kegagalannya: fd terbuka tetapi Rust menolak =
     * gagal apa adanya; fd TIDAK bisa dibuka (provider
     * berubah/menolak) = jalur cadangan salinan cache
     * (bukaPakUriLewatSalinan). PFD disimpan sebagai
     * pegangan selama handle hidup.
     */
    private fun sumberPakUri(
        uri: Uri,
        nama: String,
        ukuran: Long,
        mtime: Long,
    ): SumberPak {
        val sumberRef = arrayOfNulls<SumberPak>(1)
        val sumber = SumberPak(
            namaTampil = nama,
            ukuran = ukuran,
            mtime = mtime,
            idCache = uri.toString(),
            asal = "Pemilih berkas",
            tidakBisa = null,
            bukaHandle = {
                var pfd: android.os.ParcelFileDescriptor? = null
                var fdTerbuka = false
                try {
                    val pfdBuka = contentResolver.openFileDescriptor(uri, "r")
                    if (pfdBuka == null) {
                        // Provider mengembalikan null (bukan fd) —
                        // sama dengan "fd tidak bisa dibuka": jalur
                        // cadangan salinan cache, bukan gagal jujur.
                        bukaPakUriLewatSalinan(sumberRef[0], uri)
                    } else {
                        pfd = pfdBuka
                        fdTerbuka = true
                        val h = VaultNative.pubgOpenFd(pfdBuka.fd, 0L, ukuran)
                        if (h == 0L) {
                            try { pfdBuka.close() } catch (e: Exception) { /* abaikan */ }
                            0L
                        } else {
                            sumberRef[0]?.pegangan?.add(pfdBuka)
                            h
                        }
                    }
                } catch (e: Exception) {
                    try { pfd?.close() } catch (e2: Exception) { /* abaikan */ }
                    if (fdTerbuka) 0L
                    else bukaPakUriLewatSalinan(sumberRef[0], uri)
                }
            },
        )
        sumberRef[0] = sumber
        return sumber
    }

    /**
     * Pastikan salinan lokal di cache aplikasi untuk pak
     * dari [uri]; null bila gagal (penyebab diteruskan ke
     * [catatGagal]). Tanpa root — izin baca SAF sudah
     * cukup. Aturan fail-closed yang sama dengan jalur
     * salinan root: ukuran melewati BATAS_SALIN_ROOT
     * ditolak; salinan ditulis ke.tmp lalu diganti nama
     * atomik dan hanya sah bila ukurannya PERSIS (bila
     * ukuran sumber diketahui); salinan cocok yang sudah
     * ada dipakai ulang. [lapor] menerima (byte tersalin,
     * total) per potongan 1 MiB untuk popup kemajuan.
     * Berjalan di thread latar.
     */
    private fun pastikanSalinanUri(
        uri: Uri,
        idKunci: String,
        ukuran: Long,
        mtime: Long,
        catatGagal: (String) -> Unit,
        lapor: ((Long, Long) -> Unit)? = null,
    ): File? {
        if (ukuran > PubgPak.BATAS_SALIN_ROOT) {
            catatGagal(
                "Berkas tidak bisa dibuka langsung oleh proses aplikasi. " +
                    "Jalur salinan cache dibatasi " +
                    PubgPak.formatSize(PubgPak.BATAS_SALIN_ROOT) +
                    " per berkas; berkas ini " +
                    PubgPak.formatSize(ukuran) + ".",
            )
            return null
        }
        val folder = folderSalinanUri()
        val salinan = File(folder, PubgPak.copyFileName(idKunci, ukuran, mtime))
        synchronized(gembokSalinUri) {
            if (salinan.isFile &&
                (ukuran <= 0 || salinan.length() == ukuran)
            ) {
                return salinan
            }
            val tmp = File(folder, salinan.name + ".tmp")
            try {
                folder.mkdirs()
                tmp.delete()
                val masuk = contentResolver.openInputStream(uri)
                if (masuk == null) {
                    catatGagal("Aliran baca berkas tidak tersedia dari provider.")
                    return null
                }
                var tersalin = 0L
                var batal = false
                masuk.use { input ->
                    java.io.FileOutputStream(tmp).use { out ->
                        val buf = ByteArray(1024 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            tersalin += n
                            if (tersalin > PubgPak.BATAS_SALIN_ROOT) {
                                batal = true
                                break
                            }
                            lapor?.invoke(tersalin, ukuran)
                        }
                    }
                }
                if (batal) {
                    tmp.delete()
                    catatGagal(
                        "Berkas melewati batas salinan cache " +
                            PubgPak.formatSize(PubgPak.BATAS_SALIN_ROOT) +
                            " per berkas.",
                    )
                    return null
                }
                if (ukuran > 0 && tmp.length() != ukuran) {
                    tmp.delete()
                    catatGagal(
                        "Penyalinan berkas tidak lengkap — pak tidak dibuka " +
                            "(fail-closed).",
                    )
                    return null
                }
                if (!tmp.renameTo(salinan)) {
                    tmp.delete()
                    catatGagal("Salinan berkas di cache aplikasi tidak bisa disiapkan.")
                    return null
                }
            } catch (e: Exception) {
                try { tmp.delete() } catch (e2: Exception) { /* abaikan */ }
                catatGagal(
                    "Penyalinan berkas gagal: " +
                        (e.message ?: "penyebab tidak diketahui"),
                )
                return null
            }
        }
        return salinan
    }

    /** Kunci sinkronisasi penyalinan Uri (satu salinan pada satu waktu). */
    private val gembokSalinUri = Any()

    /**
     * Buka handle Rust untuk pak pemilih lewat salinan
     * cache (cermin bukaPakLewatRoot): pastikan salinannya
     * ada, lalu buka salinan itu dengan jalur fd yang sama
     * seperti buka langsung.
     */
    private fun bukaPakUriLewatSalinan(sumber: SumberPak?, uri: Uri): Long {
        if (sumber == null) return 0L
        sumber.laporTahap?.invoke("Menyalin pak ke cache…")
        val salinan = pastikanSalinanUri(
            uri, sumber.idCache, sumber.ukuran, sumber.mtime,
            catatGagal = { sumber.gagalBuka = it },
        ) ?: return 0L
        var pfd: android.os.ParcelFileDescriptor? = null
        return try {
            pfd = android.os.ParcelFileDescriptor.open(
                salinan,
                android.os.ParcelFileDescriptor.MODE_READ_ONLY,
            )
            val h = VaultNative.pubgOpenFd(pfd.fd, 0L, sumber.ukuran)
            if (h == 0L) {
                try { pfd.close() } catch (e: Exception) { /* abaikan */ }
                sumber.gagalBuka = VaultNative.pubgLastError()
                    ?: "Salinan berkas ditolak oleh pembaca pak."
                0L
            } else {
                sumber.pegangan.add(pfd)
                h
            }
        } catch (e: Exception) {
            try { pfd?.close() } catch (e2: Exception) { /* abaikan */ }
            0L
        }
    }

    /**
     * Coba arahkan berkas pilihan BUKA FILE SAVE ke
     * penampil PUBG (push101-EXT). Mengembalikan true
     * bila berkas SUDAH ditangani di sini (penampil
     * dibuka, atau dialog galat jujur ditampilkan);
     * false = bukan pak — pemanggil melanjutkan alur
     * buka lama yang tidak berubah.
     *
     * Keputusan mengutamakan ISI di atas ekstensi: bila
     * fd dokumen bisa dibuka, 45 byte ekor berkas dibaca
     * dan diperiksa dengan PubgPak.footerMagicOk — magic
     * yang sama yang dipercaya penampil (terbukti pada
     * sampel pak nyata: footer = 45 byte terakhir, magic
     * di offset 1). Isi terbaca dan magic meleset =
     * BUKAN pak, alur lama berjalan apa pun ekstensinya
     * (termasuk.pak palsu). Ekstensi.pak hanya menjadi
     * penentu bila isi tidak bisa diperiksa (provider
     * tanpa fd): berkas disalin ke cache di bawah popup
     * memuat, lalu footer salinannya yang diperiksa.
     * Berjalan di thread latar (dipanggil dari openSave).
     */
    private fun cobaRutePakDariPemilih(uri: Uri, nama: String): Boolean {
        val ekstensiPak = nama.lowercase().endsWith(".pak")
        var pfd: android.os.ParcelFileDescriptor? = null
        try {
            pfd = contentResolver.openFileDescriptor(uri, "r")
        } catch (e: Exception) {
            pfd = null
        }
        if (pfd != null) {
            var ukuran = -1L
            var ekor: ByteArray? = null
            try {
                ukuran = android.system.Os.fstat(pfd.fileDescriptor).st_size
                if (ukuran >= 45) {
                    android.system.Os.lseek(
                        pfd.fileDescriptor, ukuran - 45,
                        android.system.OsConstants.SEEK_SET,
                    )
                    val buf = ByteArray(45)
                    var terbaca = 0
                    while (terbaca < 45) {
                        val n = android.system.Os.read(
                            pfd.fileDescriptor, buf, terbaca, 45 - terbaca,
                        )
                        if (n <= 0) break
                        terbaca += n
                    }
                    if (terbaca == 45) ekor = buf
                }
            } catch (e: Exception) {
                // Ekor tak terbaca — keputusan di bawah
                // berdasarkan ukuran/ekstensi.
            }
            try { pfd.close() } catch (e: Exception) { /* abaikan */ }
            if (ekor != null) {
                if (!PubgPak.footerMagicOk(ekor)) return false
                val mtime = queryMtimeDokumen(uri)
                val sumber = sumberPakUri(uri, nama, ukuran, mtime)
                runOnUiThread { showPubgViewer(sumber) }
                return true
            }
            // Ukuran diketahui tetapi ekor gagal dibaca:
            // jangan menebak — alur lama.
            if (ukuran >= 0) return false
            // Ukuran tak diketahui: hanya ekstensi.pak
            // yang lanjut ke jalur salinan.
            if (!ekstensiPak) return false
            return ruteSalinanUriPemilih(uri, nama, -1L)
        }
        // Provider tidak memberi fd: tanpa ekstensi.pak
        // tidak ada dasar mencoba — alur lama.
        if (!ekstensiPak) return false
        val ukuran = queryUkuranDokumen(uri) ?: -1L
        return ruteSalinanUriPemilih(uri, nama, ukuran)
    }

    /**
     * Jalur salinan untuk pak pemilih yang fd-nya tidak
     * tersedia (push101-EXT): salin aliran Uri ke cache
     * di bawah popup memuat bergaya sama dengan popup
     * buka pak/pindai (bilah nyata dari byte tersalin
     * bila ukuran diketahui), periksa footer salinannya,
     * lalu buka penampil dari salinan itu. Ukuran
     * melewati batas salinan → dialog galat jujur (BUKAN
     * dinding "file tidak dikenal"). Footer salinan
     * meleset → salinan dibuang dan false dikembalikan
     * (alur lama berjalan seperti sebelumnya).
     * Berjalan di thread latar.
     */
    private fun ruteSalinanUriPemilih(
        uri: Uri,
        nama: String,
        ukuran: Long,
    ): Boolean {
        if (ukuran > PubgPak.BATAS_SALIN_ROOT) {
            val pesan = "Berkas tidak bisa dibuka langsung oleh proses " +
                "aplikasi. Jalur salinan cache dibatasi " +
                PubgPak.formatSize(PubgPak.BATAS_SALIN_ROOT) +
                " per berkas; berkas ini " +
                PubgPak.formatSize(ukuran) + "."
            runOnUiThread {
                RichDialog.show(
                    activity = this,
                    title = nama,
                    message = pesan,
                    positiveLabel = "Tutup",
                )
            }
            return true
        }
        // Popup menyalin: dibangun di thread UI, penyalinan
        // berjalan di thread latar ini (pemanggil).
        var dialogSalin: AlertDialog? = null
        var barSalin: android.widget.ProgressBar? = null
        var tvHitungSalin: TextView? = null
        val siap = java.util.concurrent.CountDownLatch(1)
        runOnUiThread {
            val isi = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(16), dp(20), dp(8))
            }
            val bar = android.widget.ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal,
            ).apply {
                isIndeterminate = ukuran <= 0
            }
            if (ukuran > 0) bar.max = 100
            isi.addView(bar)
            val tvTahap = TextView(this).apply {
                text = "Menyalin pak ke cache…"
            }
            isi.addView(tvTahap)
            val tvHitung = TextView(this).apply { text = "" }
            isi.addView(tvHitung)
            val dialog = AlertDialog.Builder(this)
                .setTitle("Membuka — $nama")
                .setView(isi)
                .create()
            RichDialog.lock(dialog)
            dialogSalin = dialog
            barSalin = bar
            tvHitungSalin = tvHitung
            dialog.show()
            siap.countDown()
        }
        try {
            siap.await(10, java.util.concurrent.TimeUnit.SECONDS)
        } catch (e: Exception) {
            // Popup gagal tampil — penyalinan tetap jalan.
        }
        // Penutup popup salin yang dijaga (push101-EXT,
        // perlindungan popup): tidak pernah dismiss
        // ganda atau dismiss sesudah aktivitas selesai.
        fun tutupPopupSalin() {
            val d = dialogSalin ?: return
            if (!isFinishing && d.isShowing) d.dismiss()
        }
        var pesanGagal: String? = null
        val mtime = queryMtimeDokumen(uri)
        val salinan = pastikanSalinanUri(
            uri, uri.toString(), ukuran, mtime,
            catatGagal = { pesanGagal = it },
            lapor = { tersalin, total ->
                runOnUiThread {
                    if (total > 0) {
                        val persen = (tersalin * 100 / total).toInt()
                        barSalin?.progress = persen
                        tvHitungSalin?.text =
                            "${PubgPak.formatSize(tersalin)} dari " +
                            "${PubgPak.formatSize(total)} ($persen%)"
                    } else {
                        tvHitungSalin?.text =
                            PubgPak.formatSize(tersalin) + " tersalin"
                    }
                }
            },
        )
        if (salinan == null) {
            val pesan = pesanGagal ?: "Penyalinan berkas gagal."
            runOnUiThread {
                tutupPopupSalin()
                RichDialog.show(
                    activity = this,
                    title = nama,
                    message = pesan,
                    positiveLabel = "Tutup",
                )
            }
            return true
        }
        // Periksa footer SALINAN (keputusan isi, bukan
        // ekstensi): meleset = bukan pak — buang salinan
        // dan kembalikan false supaya alur lama berjalan.
        val ekorSalinan = try {
            java.io.RandomAccessFile(salinan, "r").use { raf ->
                if (raf.length() >= 45) {
                    val buf = ByteArray(45)
                    raf.seek(raf.length() - 45)
                    raf.readFully(buf)
                    buf
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
        if (ekorSalinan == null || !PubgPak.footerMagicOk(ekorSalinan)) {
            try { salinan.delete() } catch (e: Exception) { /* abaikan */ }
            runOnUiThread { tutupPopupSalin() }
            return false
        }
        val sumber = sumberPakBerkas(
            salinan.absolutePath, "Berkas .pak", nama,
        )
        runOnUiThread {
            tutupPopupSalin()
            showPubgViewer(sumber)
        }
        return true
    }

    // Penjaga satu-satuan penampil PUBG (push101-EXT,
    // laporan Kas 4 Des 14:00 WIB): pratinjau dan
    // ekstraksi tidak pernah bertumpuk — ketuk berulang
    // pada baris entri / tombol ekstrak diabaikan selama
    // satu proses sejenis masih berjalan. Keduanya
    // dilepas di pendengar dismiss dialog terkait.
    private var pratinjauPubgAktif = false
    private var ekstrakPubgAktif = false

    /**
     * Rute pratinjau umum untuk berkas pilihan yang
     * BUKAN save (push101-EXT, generalisasi perintah Kas
     * 4 Des 14:12 WIB — "pun juga untuk yg buka dari
     * tombol buka file save, dan semuanya"): dipanggil
     * dari titik jatuh openSaveBytes SESUDAH seluruh
     * deteksi format save berjalan (save selalu
     * didahulukan — fungsi ini hanya menerima berkas
     * yang sudah ditolak semua parser save dan gerbang
     * nama-kunci). Berkas yang mesin pratinjau penampil
     * bisa tampilkan dirutekan ke pratinjauEntriPubg yang
     * SAMA persis dengan pratinjau di dalam penampil
     * (lewat jahitan berkasSiap; berkas pilihan ditulis
     * sekali ke cache pubg_picked — byte-nya memang
     * sudah utuh di ingatan dari alur baca lama, jadi
     * tanpa popup salin dan tanpa ekstrak pak):
     * gambar lepas (GAMBAR), audio (SUARA —.bnk/.wem
     * jatuh ke catatan info nama di dalam
     * pratinjauEntriPubg, audio baku ke pemutar), Lua,
     * dan Teks & Config. LAINNYA hanya dirutekan bila
     * isinya tampak teks (tampaknyaBiner false). Yang
     * TIDAK dirutekan (tetap pesan tidak-dikenal lama):
     * model 3D / data UE lepas dan LAINNYA biner —
     * pratinjau penampil untuk keduanya hanya catatan
     * yang mengandaikan berkas diekstrak dari pak, tidak
     * jujur untuk berkas lepas. Satu titik keputusan,
     * digerakkan tabel kategori PubgPak yang sama dengan
     * penampil.
     */
    private fun cobaRutePratinjauPemilih(
        bytes: ByteArray,
        name: String,
    ): Boolean {
        val kategori = PubgPak.categoryOf(name)
        val bisaPratinjau = when (kategori) {
            PubgCategory.GAMBAR, PubgCategory.SUARA,
            PubgCategory.LUA, PubgCategory.TEKS -> true
            PubgCategory.LAINNYA ->
                !PubgPak.tampaknyaBiner(name, bytes)
            else -> false
        }
        if (!bisaPratinjau) return false
        if (bytes.size.toLong() > PubgPak.BATAS_SALIN_ROOT) {
            return false
        }
        val rel = PubgPak.destRelativePath(name) ?: return false
        val tujuan = File(folderSalinanUri(), rel)
        try {
            tujuan.parentFile?.mkdirs()
            tujuan.writeBytes(bytes)
        } catch (e: Exception) {
            return false
        }
        val entry = PakEntryInfo(
            0, name, bytes.size.toLong(), bytes.size.toLong(),
            0, 0, 0L, false,
        )
        val sumber = SumberPak(
            name, bytes.size.toLong(), 0L,
            "pemilih:" + name, "Pemilih berkas", null,
        ) { 0L }
        runOnUiThread {
            pratinjauEntriPubg(
                sumber, entry, { 0L }, berkasSiap = tujuan,
            )
        }
        return true
    }

    /**
     * Daftar semua pak yang bisa dibuka: (i) berkas.pak
     * lepas di folder Saved/Paks katalog, (ii) pak di
     * dalam berkas OBB di folder obb paket. Pemindaian
     * (proses su + baca indeks OBB) berjalan di thread
     * latar; ketukan baris membuka showPubgViewer.
     * Selama pemindaian tampil popup memuat (push101-EXT)
     * — lihat di bawah.
     */
    private fun showPubgPakList() {
        val game = GamePaths.GAMES.firstOrNull { it.pkg == "com.tencent.ig" }
        if (game == null) {
            toast("Entri katalog PUBG Mobile tidak ditemukan")
            return
        }
        // Popup memuat fase pindai (push101-EXT, perintah
        // Kas 4 Des 13:41 WIB): perlakuan yang sama dengan
        // popup buka pak di showPubgViewer — toast
        // "Memindai berkas pak PUBG Mobile…" yang lama
        // DIGANTI popup ini (toast tidak dipertahankan:
        // fungsinya sama dan popup lebih jelas). Konstruksi
        // + gaya sama persis dengan dialogMuat: bilah tak
        // tentu + label tahap; tampil SEBELUM thread
        // pindai dimulai; tahap dilaporkan per sumber dari
        // thread latar (tanpa persen karangan — pemindaian
        // tidak punya total yang diketahui di depan); popup
        // ditutup di blok penyelesaian pada SEMUA jalan
        // keluar (daftar tampil / kosong / gagal).
        val isiPindai = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        val barPindai = android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal,
        ).apply { isIndeterminate = true }
        isiPindai.addView(barPindai)
        val tvTahapPindai = TextView(this).apply {
            text = "Memindai berkas pak…"
        }
        isiPindai.addView(tvTahapPindai)
        val tvHitungPindai = TextView(this).apply { text = "" }
        isiPindai.addView(tvHitungPindai)
        val dialogPindai = AlertDialog.Builder(this)
            .setTitle("Memindai — PUBG Mobile")
            .setView(isiPindai)
            .create()
        RichDialog.lock(dialogPindai)
        dialogPindai.show()
        Thread {
            val sumberList = ArrayList<SumberPak>()
            var batasFolder = 0
            try {
            // (i) Berkas.pak lepas di Saved/Paks.
            val daftar = RootHelper.listDir(game.path)
            if (daftar != null) {
                for (e in daftar) {
                    if (e.isDir) continue
                    if (!e.name.lowercase().endsWith(".pak")) continue
                    val path = game.path.trimEnd('/') + "/" + e.name
                    sumberList.add(sumberPakBerkas(path, "Saved/Paks"))
                }
            }
            // Batas grup folder (push100): semua sumber yang
            // sudah terkumpul sampai titik ini berasal dari
            // Saved/Paks; sisanya (ditambahkan di bawah) dari
            // OBB. Dipakai daftar untuk mengelompokkan baris.
            batasFolder = sumberList.size
            runOnUiThread { tvTahapPindai.text = "Memindai berkas OBB…" }
            // (ii) Pak di dalam OBB.
            val obbDir = "/storage/emulated/0/Android/obb/com.tencent.ig"
            val daftarObb = RootHelper.listDir(obbDir)
            if (daftarObb != null) {
                for (e in daftarObb) {
                    if (e.isDir) continue
                    if (!e.name.lowercase().endsWith(".obb")) continue
                    val obbPath = "$obbDir/${e.name}"
                    val obbFile = File(obbPath)
                    val paks = try {
                        java.io.RandomAccessFile(obbFile, "r").use { raf ->
                            val indeks = ObbIndex(raf)
                            if (indeks.error != null) emptyList()
                            else indeks.listPaks()
                        }
                    } catch (ex: Exception) {
                        emptyList()
                    }
                    val obbStat = RootHelper.stat(obbPath)
                    for (pak in paks) {
                        if (!pak.name.contains("Content/Paks/")) continue
                        val namaPak = pak.name.substringAfterLast('/')
                        val alasan = if (pak.method != 0) {
                            "Pak ini tersimpan terkompresi di dalam OBB " +
                                "(metode ${pak.method}, bukan STORED) sehingga " +
                                "tidak bisa dibuka langsung — ekstrak OBB-nya " +
                                "dulu di PC bila ingin melihat isinya."
                        } else {
                            null
                        }
                        val offset = pak.dataOffset
                        val ukuranPak = pak.size
                        val sumberRef = arrayOfNulls<SumberPak>(1)
                        val sumber = SumberPak(
                            namaTampil = namaPak,
                            ukuran = ukuranPak,
                            mtime = obbStat?.second ?: 0L,
                            idCache = obbPath + "!" + pak.name,
                            asal = "di dalam ${e.name}",
                            tidakBisa = alasan,
                            bukaHandle = {
                                var pfd: android.os.ParcelFileDescriptor? = null
                                try {
                                    pfd = android.os.ParcelFileDescriptor.open(
                                        obbFile,
                                        android.os.ParcelFileDescriptor.MODE_READ_ONLY,
                                    )
                                    val h = VaultNative.pubgOpenFd(pfd.fd, offset, ukuranPak)
                                    if (h == 0L) {
                                        try { pfd.close() } catch (ex2: Exception) { /* abaikan */ }
                                        0L
                                    } else {
                                        sumberRef[0]?.pegangan?.add(pfd)
                                        h
                                    }
                                } catch (ex: Exception) {
                                    try { pfd?.close() } catch (ex2: Exception) { /* abaikan */ }
                                    0L
                                }
                            },
                        )
                        sumberRef[0] = sumber
                        sumberList.add(sumber)
                    }
                }
            }
            // Sapuan salinan cadangan yatim (push100):
            // buang salinan root di cache yang tidak lagi
            // terdaftar pada hasil pindai ini (pak terhapus/
            // berubah kunci ukuran+mtime, sisa.tmp). Aman:
            // dialog daftar ini modal — tidak ada penampil
            // pak lain yang sedang terbuka saat pindai jalan.
            try {
                val folder = folderSalinanRoot()
                val simpan = HashSet<String>()
                for (i in 0 until batasFolder) {
                    val s = sumberList[i]
                    simpan.add(PubgPak.copyFileName(s.idCache, s.ukuran, s.mtime))
                }
                folder.listFiles()?.forEach { berkas ->
                    if (berkas.name !in simpan) berkas.delete()
                }
            } catch (e: Exception) {
                // Sapuan gagal tidak fatal.
            }
            } catch (e: Exception) {
                // Pindai terputus di tengah (proses root
                // mati, dsb.): hasil parsial/kosong tetap
                // diteruskan ke blok penyelesaian di bawah
                // — popup ditutup dan pesan yang lama yang
                // tampil, sama seperti pindai kosong.
            }
            runOnUiThread {
                // Tutup popup pindai pada SEMUA jalan
                // keluar (daftar tampil / kosong / gagal
                // lewat catch di atas) — dijaga isShowing
                // + isFinishing supaya tidak ada dismiss
                // ganda atau dismiss sesudah aktivitas
                // selesai (push101-EXT, perlindungan popup).
                if (!isFinishing && dialogPindai.isShowing) {
                    dialogPindai.dismiss()
                }
                if (sumberList.isEmpty()) {
                    RichDialog.show(
                        activity = this,
                        title = "Tidak ada berkas pak ditemukan",
                        message = "Folder Saved/Paks dan folder OBB PUBG Mobile " +
                            "tidak memuat berkas .pak yang bisa ditampilkan. " +
                            "Pastikan PUBG Mobile sudah terpasang dan pernah " +
                            "dimainkan sampai unduhan data selesai.",
                        positiveLabel = "Tutup",
                    )
                    return@runOnUiThread
                }
                // Kelompokkan baris per sumber (push100,
                // perintah Kas 4 Des 12:02 WIB): grup
                // Android/data (Saved/Paks) dan grup
                // Android/obb tampil dengan judul seksinya
                // masing-masing, bukan satu daftar campur.
                // Grup kosong tidak mendapat judul. Urutan di
                // dalam grup sama seperti hasil pindai.
                // petaSumber memetakan indeks baris -> indeks
                // sumberList (-1 = baris judul, tidak diketuk).
                val rows = ArrayList<DialogRow>()
                val petaSumber = ArrayList<Int>()
                fun tambahGrup(judul: String, dari: Int, sampai: Int) {
                    if (dari >= sampai) return
                    rows.add(DialogRow(judul, "", null, null, header = true))
                    petaSumber.add(-1)
                    for (i in dari until sampai) {
                        val s = sumberList[i]
                        rows.add(
                            DialogRow(
                                s.namaTampil,
                                PubgPak.formatSize(s.ukuran) + " • " + s.asal +
                                    (if (s.tidakBisa != null) " • tidak bisa dibuka" else ""),
                                null,
                                "📦",
                            ),
                        )
                        petaSumber.add(i)
                    }
                }
                tambahGrup(
                    "Android/data — Saved/Paks (${batasFolder} berkas)",
                    0, batasFolder,
                )
                tambahGrup(
                    "Android/obb — di dalam OBB " +
                        "(${sumberList.size - batasFolder} berkas)",
                    batasFolder, sumberList.size,
                )
                showListDialog(
                    "PUBG Mobile — Lihat & Ekstrak",
                    "Penampil baca-saja — berkas asli tidak diubah",
                    rows,
                    scrollKey = "pubg:paklist",
                    // (push106, Feature A) Daftar pak tetap
                    // tampil di bawah daftar entri: mengetuk
                    // pak membuka penampil DI ATAS daftar
                    // ini; menutup daftar entri kembali ke
                    // daftar pak persis seperti semula,
                    // tanpa pindai ulang.
                    tetapTerbukaSaatPilih = true,
                ) { which ->
                    showPubgViewer(sumberList[petaSumber[which]])
                }
            }
        }.start()
    }

    /**
     * Buka satu sumber pak: pakai cache indeks bila cocok
     * (size + mtime), selain itu buka handle Rust dan baca
     * daftar entri per potongan 500, lalu simpan cache.
     * Handle yang dibuka untuk daftar DITUTUP lagi di
     * sini; handle baru dibuka malas saat ekstrak /
     * pratinjau pertama (lihat tampilkanDaftarEntriPubg).
     * Semua kerja berat di thread latar.
     */
    private fun showPubgViewer(sumber: SumberPak) {
        if (sumber.tidakBisa != null) {
            RichDialog.show(
                activity = this,
                title = sumber.namaTampil,
                message = sumber.tidakBisa,
                positiveLabel = "Tutup",
            )
            return
        }
        // Popup memuat (push101, perintah Kas 4 Des
        // 13:18 WIB — membuka pak besar terasa lambat
        // tanpa umpan balik): konstruksi + gaya yang
        // sama dengan popup progres ekstrak. Tampil
        // SEJAK ketukan; seluruh baca indeks di bawah
        // memang sudah berjalan di thread latar. Bilah
        // tak tentu selama tahap awal; begitu jumlah
        // entri diketahui, bilah menjadi tertentu
        // dengan hitungan NYATA per potongan 500 entri
        // (tidak ada persen karangan sebelum itu).
        val isiMuat = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        val barMuat = android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal,
        ).apply { isIndeterminate = true }
        isiMuat.addView(barMuat)
        val tvTahap = TextView(this).apply { text = "Membuka pak…" }
        isiMuat.addView(tvTahap)
        val tvHitungMuat = TextView(this).apply { text = "" }
        isiMuat.addView(tvHitungMuat)
        val dialogMuat = AlertDialog.Builder(this)
            .setTitle("Membuka — ${sumber.namaTampil}")
            .setView(isiMuat)
            .create()
        RichDialog.lock(dialogMuat)
        dialogMuat.show()
        // Tahap salin root (jalur cadangan push100)
        // dilaporkan lewat kait sumber ke label tahap.
        sumber.laporTahap = { tahap ->
            runOnUiThread { tvTahap.text = tahap }
        }
        Thread {
            var entries: List<PakEntryInfo>? = null
            var versi = 0
            var mount = ""
            var pesanGagal: String? = null
            // 1) Cache indeks lebih dulu.
            val cacheFile = File(
                File(cacheDir, "pubg_index"),
                PubgPak.cacheFileName(sumber.idCache, sumber.ukuran, sumber.mtime),
            )
            try {
                if (cacheFile.isFile) {
                    val data = PubgPak.parseCache(cacheFile.readText())
                    if (data != null && data.pakSize == sumber.ukuran &&
                        data.pakMtime == sumber.mtime
                    ) {
                        entries = data.entries
                        versi = data.version
                        mount = data.mount
                    }
                }
            } catch (e: Exception) {
                // Cache rusak diabaikan — baca dari Rust.
                entries = null
            }
            // 1b) Cache kena tetapi berkasnya pak lepas yang
            // proses aplikasi mungkin tidak bisa buka
            // langsung (push100): siapkan salinan cadangan
            // root SEKARANG di thread latar ini, supaya buka
            // malas nanti (pratinjau/ekstrak, sebagian dari
            // thread UI) tinggal membuka fd salinan lokal —
            // bukan menyalin ratusan MB di thread UI.
            // Kegagalannya tidak menghalangi daftar entri
            // tampil; ia tercatat di sumber.gagalBuka dan
            // muncul saat ekstrak/pratinjau dicoba.
            if (entries != null &&
                (sumber.asal == "Saved/Paks" || sumber.asal == "Berkas .pak")
            ) {
                val bisaLangsung = try {
                    android.os.ParcelFileDescriptor.open(
                        File(sumber.idCache),
                        android.os.ParcelFileDescriptor.MODE_READ_ONLY,
                    ).close()
                    true
                } catch (e: Exception) {
                    false
                }
                if (!bisaLangsung) {
                    pastikanSalinanRoot(sumber, sumber.idCache)
                }
            }
            // 2) Tanpa cache: buka handle Rust dan baca entri.
            if (entries == null) {
                val handle = sumber.bukaHandle()
                if (handle == 0L) {
                    pesanGagal = sumber.gagalBuka
                        ?: VaultNative.pubgLastError()
                        ?: "Berkas tidak bisa dibuka langsung oleh proses aplikasi."
                } else {
                    try {
                        val info = VaultNative.pubgInfo(handle)
                        val infoParts = info?.split('\n') ?: emptyList()
                        versi = infoParts.getOrNull(0)?.trim()?.toIntOrNull() ?: 0
                        mount = infoParts.getOrNull(1) ?: ""
                        val total = VaultNative.pubgEntryCount(handle)
                        runOnUiThread {
                            tvTahap.text = "Membaca indeks… ($total entri)"
                            if (total > 0) {
                                barMuat.isIndeterminate = false
                                barMuat.max = total
                                tvHitungMuat.text = "0/$total entri (0%)"
                            }
                        }
                        val hasil = ArrayList<PakEntryInfo>()
                        var rusak = false
                        var mulai = 0
                        while (mulai < total) {
                            val potongan = VaultNative.pubgEntries(handle, mulai, 500)
                            if (potongan == null) {
                                rusak = true
                                break
                            }
                            for (baris in potongan.split('\n')) {
                                if (baris.isEmpty()) continue
                                val c = baris.split('\t')
                                val idx = c.getOrNull(0)?.toIntOrNull()
                                val size = c.getOrNull(2)?.toLongOrNull()
                                val compSize = c.getOrNull(3)?.toLongOrNull()
                                val compMethod = c.getOrNull(4)?.toIntOrNull()
                                val encFlag = c.getOrNull(5)?.toIntOrNull()
                                val offset = c.getOrNull(6)?.toLongOrNull()
                                if (c.size < 8 || idx == null || size == null ||
                                    compSize == null || compMethod == null ||
                                    encFlag == null || offset == null
                                ) {
                                    rusak = true
                                    break
                                }
                                hasil.add(
                                    PakEntryInfo(
                                        idx = idx,
                                        name = c[1],
                                        size = size,
                                        compSize = compSize,
                                        compMethod = compMethod,
                                        encFlag = encFlag,
                                        offset = offset,
                                        encrypted = c[7] == "1",
                                    )
                                )
                            }
                            if (rusak) break
                            mulai += 500
                            val terbaca = hasil.size
                            runOnUiThread {
                                if (total > 0) {
                                    barMuat.progress = terbaca
                                    tvHitungMuat.text =
                                        "$terbaca/$total entri " +
                                        "(${terbaca * 100 / total}%)"
                                }
                            }
                        }
                        if (rusak) {
                            pesanGagal = "Daftar entri pak rusak / tidak lengkap " +
                                "sehingga penampil berhenti (fail-closed)."
                        } else {
                            entries = hasil
                            try {
                                cacheFile.parentFile?.mkdirs()
                                cacheFile.writeText(
                                    PubgPak.serializeCache(
                                        sumber.ukuran, sumber.mtime,
                                        versi, mount, hasil,
                                    )
                                )
                            } catch (e: Exception) {
                                // Cache gagal ditulis tidak fatal.
                            }
                        }
                    } catch (e: Exception) {
                        pesanGagal = "Gagal membaca pak: ${e.message}"
                    } finally {
                        tutupSumberPubg(sumber, handle)
                    }
                }
            }
            val entriesFinal = entries
            runOnUiThread {
                // Popup memuat selalu ditutup di sini —
                // sukses (daftar entri tampil) maupun
                // gagal (dialog kegagalan tampil) — tidak
                // ada popup yatim.
                sumber.laporTahap = null
                try {
                    if (dialogMuat.isShowing) dialogMuat.dismiss()
                } catch (e: Exception) {
                    // Sudah tertutup — abaikan.
                }
                if (entriesFinal == null) {
                    // Pola dialog kegagalan root: sertakan
                    // diagnostik probe supaya penyebabnya
                    // terlihat dalam satu tangkapan layar.
                    val diag = if (sumber.asal == "Saved/Paks" ||
                        sumber.asal == "Berkas .pak"
                    ) {
                        try { RootHelper.probe(sumber.idCache) } catch (e: Exception) { null }
                    } else {
                        null
                    }
                    showRootFailureDialog(
                        "Pak tidak bisa dibuka",
                        sumber.idCache,
                        (pesanGagal ?: "Penyebab tidak diketahui") +
                            (if (diag != null) "\n\n$diag" else ""),
                        "",
                    )
                    return@runOnUiThread
                }
                synchronized(pubgPakDiketahui) {
                    if (pubgPakDiketahui.none { it.first == sumber.namaTampil }) {
                        pubgPakDiketahui.add(sumber.namaTampil to entriesFinal.size)
                    }
                }
                tampilkanDaftarEntriPubg(
                    sumber, entriesFinal,
                    "Versi pak $versi • mount $mount • ${entriesFinal.size} entri",
                )
            }
        }.start()
    }

    /**
     * Dialog daftar entri pak (kustom, terkunci): kotak
     * pencarian + chip kategori + ListView berjendela
     * (maks 300 baris tampil + baris keterangan) + tombol
     * Ekstrak Hasil Filter / Ekstrak Semua / Tutup. Handle
     * Rust dibuka MALAS di sini (pratinjau / ekstrak
     * pertama) karena daftar bisa datang dari cache
     * indeks tanpa membuka berkas sumber sama sekali.
     */
    private fun tampilkanDaftarEntriPubg(
        sumber: SumberPak,
        entries: List<PakEntryInfo>,
        infoTeks: String,
    ) {
        var handle = 0L
        val gembokHandle = Any()
        fun pastikanHandle(): Long {
            // push101: handle kini dibuka juga dari
            // thread latar pemuat thumbnail — kunci
            // ganda supaya dua pembuka tidak berlomba
            // membuka dua handle (satu bocor).
            if (handle == 0L) {
                synchronized(gembokHandle) {
                    if (handle == 0L) handle = sumber.bukaHandle()
                }
            }
            return handle
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(4))
        }
        val infoView = TextView(this).apply { text = infoTeks }
        root.addView(infoView)
        val searchBox = EditText(this).apply {
            hint = "Cari nama berkas…"
            setSingleLine()
        }
        root.addView(searchBox)
        var kategoriAktif: PubgCategory = PubgCategory.SEMUA
        var modeUrut: PubgSortMode = PubgSortMode.BAWAAN
        var tampil: List<PakEntryInfo> = entries
        // ===== Thumbnail sebaris (push101) =====
        // Entri Gambar yang bisa didekode menampilkan
        // pratinjau kecil LANGSUNG di baris daftarnya
        // (perintah Kas 4 Des 13:05 WIB) tanpa diketuk.
        // Semua kerja berat — ekstrak satu entri lewat
        // mesin pratinjau yang sama + dekode turun
        // sampel — berjalan di kolam 2 thread latar;
        // thread UI hanya memasang bitmap jadi dari
        // cache LRU berbatas 8 MiB. Baris yang didaur
        // ulang dilindungi tag kunci entri: bitmap
        // yang selesai belakangan hanya dipasang bila
        // tag barisnya masih berkunci sama.
        val cacheThumbnail = object :
            android.util.LruCache<String, android.graphics.Bitmap>(
                8 * 1024 * 1024,
            ) {
            override fun sizeOf(
                key: String,
                value: android.graphics.Bitmap,
            ): Int = value.byteCount
        }
        // Kunci entri yang sudah diminta (berhasil,
        // sedang jalan, atau gagal): guliran tidak
        // mengantrekan muatan yang sama berulang kali.
        val thumbnailDiminta =
            java.util.Collections.synchronizedSet(HashSet<String>())
        val kolamThumbnail =
            java.util.concurrent.Executors.newFixedThreadPool(2)
        val thumbnailAktif =
            java.util.concurrent.atomic.AtomicBoolean(true)

        fun kunciThumbnail(e: PakEntryInfo): String = "${e.idx}:${e.size}"

        /** Dekode berkas gambar menjadi thumbnail ≤ 96 px (thread latar). */
        fun dekodeThumbnail(file: File): android.graphics.Bitmap? {
            val opsi = android.graphics.BitmapFactory.Options()
            opsi.inJustDecodeBounds = true
            android.graphics.BitmapFactory.decodeFile(file.absolutePath, opsi)
            if (opsi.outWidth <= 0 || opsi.outHeight <= 0) return null
            var contoh = 1
            while (opsi.outWidth / (contoh * 2) >= 96 &&
                opsi.outHeight / (contoh * 2) >= 96
            ) {
                contoh *= 2
            }
            opsi.inJustDecodeBounds = false
            opsi.inSampleSize = contoh
            val mentah = android.graphics.BitmapFactory
                .decodeFile(file.absolutePath, opsi) ?: return null
            val terbesar = maxOf(mentah.width, mentah.height)
            if (terbesar <= 96) return mentah
            val skala = 96f / terbesar
            val kecil = android.graphics.Bitmap.createScaledBitmap(
                mentah,
                maxOf(1, (mentah.width * skala).toInt()),
                maxOf(1, (mentah.height * skala).toInt()),
                true,
            )
            if (kecil !== mentah) mentah.recycle()
            return kecil
        }

        /**
         * Muat thumbnail [entry] untuk ImageView [ikon]
         * (dipanggil dari getView di thread UI; isinya
         * antre ke kolam latar). Jalur ekstraknya
         * memakai berkas cache pratinjau yang sama
         * dengan ekstrakEntriPubgKeCache — tidak ada
         * kripto baru, dan hasil ekstrak pratinjau
         * penuh dipakai ulang di sini (dan sebaliknya).
         */
        fun muatThumbnail(entry: PakEntryInfo, ikon: ImageView) {
            val kunci = kunciThumbnail(entry)
            // Bentuk cek-null eksplisit (bukan ?.let +
            // return) — setara persis, dan lolos gerbang
            // diferensial LV 1.9 tanpa-classpath.
            val tersimpan = cacheThumbnail.get(kunci)
            if (tersimpan != null) {
                ikon.setImageBitmap(tersimpan)
                return
            }
            if (!thumbnailDiminta.add(kunci)) return
            kolamThumbnail.execute {
                try {
                    if (!thumbnailAktif.get()) return@execute
                    val h = pastikanHandle()
                    if (h == 0L) return@execute
                    val rel = PubgPak.destRelativePath(entry.name)
                        ?: return@execute
                    val dest = File(
                        File(cacheDir, "pubg_preview"),
                        PubgPak.pakStem(sumber.namaTampil) + "/" + rel,
                    )
                    if (!dest.isFile) {
                        try {
                            dest.parentFile?.mkdirs()
                        } catch (e: Exception) { /* Rust melapor */ }
                        val err = VaultNative.pubgExtract(
                            h, entry.idx, dest.absolutePath,
                        )
                        if (err != null || !dest.isFile) return@execute
                    }
                    val bmp = dekodeThumbnail(dest) ?: return@execute
                    cacheThumbnail.put(kunci, bmp)
                    ikon.post {
                        if (ikon.tag == kunci && thumbnailAktif.get()) {
                            ikon.setImageBitmap(bmp)
                        }
                    }
                } catch (e: Exception) {
                    // Gagal-aman: baris mempertahankan ikon umum.
                }
            }
        }

        /** Baris entri baru: slot ikon 44dp + teks simple_list_item_1. */
        fun buatBarisEntri(parent: ViewGroup): LinearLayout {
            val baris = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }
            val ikon = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            baris.addView(ikon)
            val teks = LayoutInflater.from(this).inflate(
                android.R.layout.simple_list_item_1, baris, false,
            ) as TextView
            teks.layoutParams = LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f,
            )
            baris.addView(teks)
            baris.tag = ikon
            return baris
        }

        val entriAdapter = object : BaseAdapter() {
            override fun getCount(): Int = tampil.size
            override fun getItem(position: Int): Any = tampil[position]
            override fun getItemId(position: Int): Long =
                tampil[position].idx.toLong()

            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup,
            ): View {
                val baris = (convertView as? LinearLayout)
                    ?: buatBarisEntri(parent)
                val ikon = baris.tag as ImageView
                val teks = baris.getChildAt(1) as TextView
                val e = tampil[position]
                teks.text = e.name + "\n" + PubgPak.formatSize(e.size)
                if (PubgPak.layakThumbnail(e)) {
                    val kunci = kunciThumbnail(e)
                    ikon.tag = kunci
                    ikon.visibility = View.VISIBLE
                    val siap = cacheThumbnail.get(kunci)
                    if (siap != null) {
                        ikon.setImageBitmap(siap)
                    } else {
                        ikon.setImageResource(
                            android.R.drawable.ic_menu_gallery,
                        )
                        muatThumbnail(e, ikon)
                    }
                } else {
                    // Bukan gambar terdekode: tanpa slot
                    // ikon, teks memenuhi baris seperti
                    // sebelum push101. Tag dibersihkan
                    // supaya bitmap terlambat tidak
                    // menempel di baris yang salah.
                    ikon.tag = null
                    ikon.visibility = View.GONE
                }
                return baris
            }
        }
        val listView = ListView(this).apply {
            adapter = entriAdapter
            isFastScrollEnabled = true
        }
        val statusView = TextView(this).apply {
            setPadding(0, dp(6), 0, 0)
        }
        fun segarkanDaftar() {
            val hasil = PubgPak.filter(
                entries, searchBox.text?.toString().orEmpty(), kategoriAktif,
            )
            // push101: urutan diterapkan pada hasil
            // saringan SEBELUM batas tampil 300, jadi
            // "Terbesar dulu" menampilkan yang terbesar
            // dari hasil saringan di paling atas.
            tampil = PubgPak.urutkan(hasil, modeUrut).take(300)
            entriAdapter.notifyDataSetChanged()
            statusView.text = "Menampilkan ${tampil.size} dari ${hasil.size} hasil " +
                "saringan (${entries.size} entri total)"
        }
        // Penjadwal segarkan satu-satuan (push101-EXT,
        // laporan Kas 4 Des 14:00 WIB): ketukan chip /
        // ketikan pencarian yang beruntun TIDAK lagi
        // menjalankan saring+urut penuh (bisa 100rb+
        // entri) berkali-kali — selama satu penyegaran
        // terjadwal belum berjalan, ketukan berikutnya
        // dilebur ke dalamnya dan keadaan terakhir yang
        // menang. Bendera selalu dilepas di finally,
        // jadi tidak ada jalan buntu.
        var segarkanTerjadwal = false
        fun jadwalkanSegarkan() {
            if (segarkanTerjadwal) return
            segarkanTerjadwal = true
            listView.post {
                try {
                    segarkanDaftar()
                } finally {
                    segarkanTerjadwal = false
                }
            }
        }
        // Baris chip mode urutan (push101, perintah Kas
        // 4 Des 13:05 WIB): Bawaan / Abjad A–Z /
        // Terbesar dulu / Terkecil dulu. Gaya chipnya
        // sama dengan chip kategori di bawahnya.
        val sortRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val sortButtons = ArrayList<Button>()
        fun segarkanSort() {
            for ((i, b) in sortButtons.withIndex()) {
                val m = PubgSortMode.values()[i]
                b.text = (if (m == modeUrut) "● " else "") + m.label
            }
        }
        for (m in PubgSortMode.values()) {
            val b = Button(this).apply {
                text = m.label
                setOnClickListener {
                    if (modeUrut != m) {
                        modeUrut = m
                        segarkanSort()
                        jadwalkanSegarkan()
                        // Urutan baru dibaca dari atas.
                        listView.setSelection(0)
                    }
                }
            }
            sortButtons.add(b)
            sortRow.addView(b)
        }
        val sortScroll = android.widget.HorizontalScrollView(this)
        sortScroll.addView(sortRow)
        root.addView(sortScroll)
        segarkanSort()
        // Baris chip kategori (gulir mendatar).
        val chipRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val chipButtons = ArrayList<Button>()
        fun segarkanChip() {
            for ((i, b) in chipButtons.withIndex()) {
                val kat = PubgCategory.values()[i]
                b.text = (if (kat == kategoriAktif) "● " else "") + kat.label
            }
        }
        for (kat in PubgCategory.values()) {
            val b = Button(this).apply {
                text = kat.label
                setOnClickListener {
                    // push101-EXT: mengetuk chip yang SUDAH
                    // aktif = tanpa kerja sama sekali (dulu
                    // saring+urut penuh jalan lagi dan
                    // aplikasi terasa berat saat chip
                    // diketuk berulang).
                    if (kat == kategoriAktif) {
                        return@setOnClickListener
                    }
                    kategoriAktif = kat
                    segarkanChip()
                    jadwalkanSegarkan()
                }
            }
            chipButtons.add(b)
            chipRow.addView(b)
        }
        val chipScroll = android.widget.HorizontalScrollView(this)
        chipScroll.addView(chipRow)
        root.addView(chipScroll)
        root.addView(
            listView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f,
            ),
        )
        root.addView(statusView)
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = jadwalkanSegarkan()
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        segarkanChip()
        segarkanDaftar()

        val builder = AlertDialog.Builder(this)
            .setTitle(sumber.namaTampil)
            .setView(root)
            .setPositiveButton("Ekstrak Semua", null)
            .setNeutralButton("Ekstrak Hasil Filter", null)
            .setNegativeButton("Tutup", null)
        val dialog = builder.create()
        RichDialog.lock(dialog)
        dialog.setOnDismissListener {
            // push101: matikan pemuat thumbnail lebih
            // dulu — tidak ada dekode/ekstrak baru
            // sesudah dialog hilang.
            thumbnailAktif.set(false)
            kolamThumbnail.shutdownNow()
            if (handle != 0L) {
                val h = handle
                handle = 0L
                Thread { tutupSumberPubg(sumber, h) }.start()
            }
        }
        // Penjaga ketuk baris (push101-EXT): selama satu
        // dialog aksi entri masih terbuka, ketukan baris
        // berikutnya diabaikan — dialog aksi tidak
        // menumpuk. Dilepas saat dialog aksi dismiss.
        var aksiEntriTerbuka = false
        listView.setOnItemClickListener { _, _, position, _ ->
            val entry = tampil.getOrNull(position) ?: return@setOnItemClickListener
            if (aksiEntriTerbuka) return@setOnItemClickListener
            aksiEntriTerbuka = true
            showPubgEntryActions(
                sumber, entry, { pastikanHandle() },
                onEkstrakMulai = { hBaru ->
                    // push101-EXT: dialog daftar TIDAK
                    // ditutup saat ekstraksi mulai — ia
                    // tetap hidup di bawah dialog ekstrak
                    // (komentar panjang di
                    // showPubgEntryActions). Di sini
                    // hanya pemuat thumbnail yang dijeda
                    // selama ekstraksi berjalan.
                    if (hBaru != 0L) {
                        thumbnailAktif.set(false)
                    }
                },
                onEkstrakTutup = { thumbnailAktif.set(true) },
                onAksiSelesai = { aksiEntriTerbuka = false },
            )
        }
        dialog.show()
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
            ?.setOnClickListener {
                val h = pastikanHandle()
                if (h == 0L) {
                    toast("Pak tidak bisa dibuka untuk ekstrak: " +
                        (sumber.gagalBuka ?: VaultNative.pubgLastError()
                            ?: "penyebab tidak diketahui"))
                    return@setOnClickListener
                }
                // push101-EXT: dialog daftar tetap terbuka
                // di bawah dialog ekstrak; handle dipinjam
                // (tidak ditutup ekstraksi); thumbnail
                // dijeda selama ekstraksi dan dilanjutkan
                // saat dialog ekstrak ditutup.
                thumbnailAktif.set(false)
                jalankanEkstrakPubg(
                    sumber, h, entries, PubgPak.pakStem(sumber.namaTampil),
                    tutupHandleDiAkhir = false,
                    onDialogTutup = { thumbnailAktif.set(true) },
                )
            }
        dialog.getButton(android.content.DialogInterface.BUTTON_NEUTRAL)
            ?.setOnClickListener {
                val hasil = PubgPak.filter(
                    entries, searchBox.text?.toString().orEmpty(), kategoriAktif,
                )
                if (hasil.isEmpty()) {
                    toast("Hasil saringan kosong — tidak ada yang diekstrak")
                    return@setOnClickListener
                }
                val h = pastikanHandle()
                if (h == 0L) {
                    toast("Pak tidak bisa dibuka untuk ekstrak: " +
                        (sumber.gagalBuka ?: VaultNative.pubgLastError()
                            ?: "penyebab tidak diketahui"))
                    return@setOnClickListener
                }
                // push101-EXT: sama seperti Ekstrak Semua
                // — dialog daftar tetap terbuka, handle
                // dipinjam, thumbnail dijeda lalu dilanjut.
                thumbnailAktif.set(false)
                jalankanEkstrakPubg(
                    sumber, h, hasil, PubgPak.pakStem(sumber.namaTampil),
                    tutupHandleDiAkhir = false,
                    onDialogTutup = { thumbnailAktif.set(true) },
                )
            }
        try {
            // Gaya tombol aksi bersama (push101):
            // EKSTRAK SEMUA / EKSTRAK HASIL FILTER /
            // TUTUP berisian hijau kontras + teks gelap.
            UiStyle.styleDialogButtons(dialog)
        } catch (e: Exception) {
            // Gaya tombol gagal tidak fatal.
        }
    }

    /**
     * Dialog aksi satu entri: ekstrak berkas ini saja,
     * pratinjau sesuai jenisnya, atau batal.
     * [ambilHandle] membuka handle Rust (thread UI: buka
     * fd cepat; pembacaan isi tetap di thread latar).
     * [onEkstrakMulai] dipanggil tepat sebelum ekstraksi
     * dimulai dengan handle-nya (0 = tidak jadi).
     * [onEkstrakTutup] diteruskan ke dialog ekstrak dan
     * dipanggil saat dialog itu ditutup.
     *
     * push101-EXT (perbaikan runtuhan dialog, perintah
     * Kas 4 Des 13:46 WIB): dialog daftar entri TIDAK
     * lagi ditutup saat ekstraksi mulai. Desain lama
     * menutupnya di awal (pengambilalihan handle), jadi
     * mengetuk Tutup pada dialog ekstrak mendarat di
     * layar utama seolah semua popup ikut tertutup.
     * Sekarang dialog ekstrak menumpuk DI ATAS dialog
     * daftar dan hanya menutup dirinya sendiri; handle
     * tetap milik dialog daftar dan ekstraksi
     * meminjamnya tanpa menutup (tutupHandleDiAkhir =
     * false). Selama dialog ekstrak tampil ia terkunci
     * modal, jadi daftar di bawahnya tidak bisa disentuh
     * — dan tombol Tutup dialog ekstrak sendiri baru
     * aktif sesudah pekerja selesai, jadi tidak ada
     * jendela di mana daftar bisa memakai handle yang
     * sedang dipakai pekerja. Kategori, urutan, teks
     * cari, dan posisi gulir daftar utuh karena dialog
     * yang sama tidak pernah dibongkar. Jalur pratinjau
     * memang tidak pernah menutup daftar — tidak berubah.
     */
    private fun showPubgEntryActions(
        sumber: SumberPak,
        entry: PakEntryInfo,
        ambilHandle: () -> Long,
        onEkstrakMulai: (Long) -> Unit,
        onEkstrakTutup: (() -> Unit)? = null,
        onAksiSelesai: (() -> Unit)? = null,
    ) {
        val pilihan = arrayOf("Ekstrak berkas ini", "Pratinjau", "Batal")
        val builder = AlertDialog.Builder(this)
            .setTitle(entry.name)
            .setItems(pilihan) { d, which ->
                d.dismiss()
                when (which) {
                    0 -> {
                        val h = ambilHandle()
                        if (h == 0L) {
                            toast("Pak tidak bisa dibuka untuk ekstrak: " +
                                (sumber.gagalBuka ?: VaultNative.pubgLastError()
                                    ?: "penyebab tidak diketahui"))
                            onEkstrakMulai(0L)
                        } else {
                            onEkstrakMulai(h)
                            jalankanEkstrakPubg(
                                sumber, h, listOf(entry),
                                PubgPak.pakStem(sumber.namaTampil),
                                tutupHandleDiAkhir = false,
                                onDialogTutup = onEkstrakTutup,
                            )
                        }
                    }
                    1 -> pratinjauEntriPubg(sumber, entry, ambilHandle)
                    else -> Unit
                }
            }
        // push101-EXT: penjaga ketuk baris di pemanggil
        // dilepas lewat dismiss dialog aksi ini (semua
        // jalan keluar — pilih / Batal — melewati dismiss).
        val dlgAksi = RichDialog.showLocked(builder)
        dlgAksi.setOnDismissListener { onAksiSelesai?.invoke() }
    }

    /**
     * Ekstrak satu entri ke berkas cache (untuk pratinjau)
     * di thread latar; [onSiap] dipanggil di UI thread
     * dengan berkas hasil (null + pesan bila gagal).
     * Handle TIDAK ditutup di sini — pemiliknya dialog
     * daftar entri.
     */
    private fun ekstrakEntriPubgKeCache(
        sumber: SumberPak,
        entry: PakEntryInfo,
        ambilHandle: () -> Long,
        onSiap: (File?, String?) -> Unit,
    ) {
        Thread {
            val h = ambilHandle()
            if (h == 0L) {
                runOnUiThread {
                    onSiap(
                        null,
                        "Pak tidak bisa dibuka: " +
                            (sumber.gagalBuka ?: VaultNative.pubgLastError()
                                ?: "penyebab tidak diketahui"),
                    )
                }
                return@Thread
            }
            val rel = PubgPak.destRelativePath(entry.name)
            if (rel == null) {
                runOnUiThread { onSiap(null, "Jalur entri tidak aman") }
                return@Thread
            }
            val dest = File(
                File(cacheDir, "pubg_preview"),
                PubgPak.pakStem(sumber.namaTampil) + "/" + rel,
            )
            try { dest.parentFile?.mkdirs() } catch (e: Exception) { /* lanjut; Rust melapor */ }
            val err = try {
                VaultNative.pubgExtract(h, entry.idx, dest.absolutePath)
            } catch (e: Exception) {
                "Ekstrak gagal: ${e.message}"
            }
            runOnUiThread {
                if (err == null && dest.isFile) onSiap(dest, null)
                else onSiap(null, err ?: "Berkas hasil ekstrak tidak ditemukan")
            }
        }.start()
    }

    /** Pratinjau satu entri sesuai kategorinya (gambar / teks / suara / info saja). */
    private fun pratinjauEntriPubg(
        sumber: SumberPak,
        entry: PakEntryInfo,
        ambilHandle: () -> Long,
        berkasSiap: File? = null,
    ) {
        // Penjaga satu-satuan (push101-EXT, laporan Kas
        // 4 Des 14:00 WIB): pratinjau kedua TIDAK dibuka
        // selama satu pratinjau masih terbuka atau sedang
        // disiapkan — ketuk berulang tidak menumpuk
        // dialog pratinjau. Bendera dilepas oleh
        // jagaPratinjau di dismiss dialog pratinjau, atau
        // langsung di jalan keluar toast kegagalan di
        // bawah.
        if (pratinjauPubgAktif) return
        pratinjauPubgAktif = true
        fun jagaPratinjau(d: AlertDialog) {
            d.setOnDismissListener { pratinjauPubgAktif = false }
        }
        val kategori = PubgPak.categoryOf(entry.name)
        if (kategori == PubgCategory.MODEL3D || kategori == PubgCategory.DATA_UE) {
            jagaPratinjau(
                RichDialog.show(
                    activity = this,
                    title = entry.name,
                    message = "Berkas jenis ini tidak ada pratinjau di aplikasi — " +
                        "ekstrak untuk membuka di PC.",
                    positiveLabel = "Tutup",
                ),
            )
            return
        }
        // Catatan bank Wwise (push101):.bnk selalu
        // berkategori SUARA, tetapi isinya wadah bank
        // yang tidak bisa diputar MediaPlayer — selama
        // ini pratinjaunya selalu berakhir gagal putar.
        // Tampilkan catatan jujurnya langsung, tanpa
        // ekstrak dan tanpa kegagalan.
        if (kategori == PubgCategory.SUARA) {
            val catatanNama = PubgPak.catatanPratinjau(entry.name, null)
            if (catatanNama != null) {
                jagaPratinjau(
                    RichDialog.show(
                        activity = this,
                        title = entry.name,
                        message = catatanNama,
                        positiveLabel = "Tutup",
                    ),
                )
                return
            }
        }
        // Badan tampil pratinjau dipakai bersama jalur
        // ekstrak-ke-cache (penampil) dan jahitan
        // berkasSiap (rute pratinjau umum berkas pilihan,
        // push101-EXT) — satu-satunya salinan logika
        // tampil; jalur berkasSiap tidak pernah menyentuh
        // handle/sumber pak.
        val onSiap: (File?, String?) -> Unit = onSiap@{ file, err ->
            if (file == null) {
                pratinjauPubgAktif = false
                toast("Pratinjau gagal: ${err ?: "penyebab tidak diketahui"}")
                return@onSiap
            }
            when (kategori) {
                PubgCategory.GAMBAR -> {
                    val bmp = try {
                        val opsi = android.graphics.BitmapFactory.Options()
                        opsi.inJustDecodeBounds = true
                        android.graphics.BitmapFactory.decodeFile(file.absolutePath, opsi)
                        var contoh = 1
                        while (opsi.outWidth / contoh > 1024 ||
                            opsi.outHeight / contoh > 1024
                        ) {
                            contoh *= 2
                        }
                        opsi.inJustDecodeBounds = false
                        opsi.inSampleSize = contoh
                        android.graphics.BitmapFactory.decodeFile(file.absolutePath, opsi)
                    } catch (e: Exception) {
                        null
                    }
                    if (bmp == null) {
                        pratinjauPubgAktif = false
                        toast("Gambar tidak bisa ditampilkan (format tidak didukung pratinjau)")
                        return@onSiap
                    }
                    // Pratinjau gambar dengan cubit-zoom
                    // (push101, demo Kas di MT Manager):
                    // matriks pas-tampil sebagai dasar,
                    // cubit memperbesar 1x–8x dari dasar
                    // itu, seret menggeser saat ter-zoom,
                    // ketuk dua kali mengembalikan ke pas.
                    val imageView = ImageView(this).apply {
                        scaleType = ImageView.ScaleType.MATRIX
                        setPadding(dp(8), dp(8), dp(8), dp(8))
                        minimumWidth =
                            (resources.displayMetrics.widthPixels * 0.8f).toInt()
                        minimumHeight = dp(240)
                    }
                    val matriks = android.graphics.Matrix()
                    val matriksPas = android.graphics.Matrix()
                    var skalaKini = 1f
                    fun pasKanvas() {
                        if (imageView.width == 0 || imageView.height == 0) {
                            return
                        }
                        val dw = bmp.width.toFloat()
                        val dh = bmp.height.toFloat()
                        val vw = imageView.width.toFloat()
                        val vh = imageView.height.toFloat()
                        val s = minOf(vw / dw, vh / dh)
                        matriksPas.reset()
                        matriksPas.postScale(s, s)
                        matriksPas.postTranslate(
                            (vw - dw * s) / 2f, (vh - dh * s) / 2f,
                        )
                        matriks.set(matriksPas)
                        skalaKini = 1f
                        imageView.imageMatrix = matriks
                    }
                    fun rapikanGeser() {
                        if (imageView.width == 0) return
                        val r = android.graphics.RectF(
                            0f, 0f,
                            bmp.width.toFloat(), bmp.height.toFloat(),
                        )
                        matriks.mapRect(r)
                        val vw = imageView.width.toFloat()
                        val vh = imageView.height.toFloat()
                        var dx = 0f
                        var dy = 0f
                        if (r.width() <= vw) {
                            dx = (vw - r.width()) / 2f - r.left
                        } else if (r.left > 0) {
                            dx = -r.left
                        } else if (r.right < vw) {
                            dx = vw - r.right
                        }
                        if (r.height() <= vh) {
                            dy = (vh - r.height()) / 2f - r.top
                        } else if (r.top > 0) {
                            dy = -r.top
                        } else if (r.bottom < vh) {
                            dy = vh - r.bottom
                        }
                        if (dx != 0f || dy != 0f) {
                            matriks.postTranslate(dx, dy)
                            imageView.imageMatrix = matriks
                        }
                    }
                    val detektorSkala = android.view.ScaleGestureDetector(
                        this,
                        object :
                            android.view.ScaleGestureDetector
                                .SimpleOnScaleGestureListener() {
                            override fun onScale(
                                detector: android.view.ScaleGestureDetector,
                            ): Boolean {
                                val target = (skalaKini * detector.scaleFactor)
                                    .coerceIn(1f, 8f)
                                val faktor = target / skalaKini
                                if (faktor != 1f) {
                                    matriks.postScale(
                                        faktor, faktor,
                                        detector.focusX, detector.focusY,
                                    )
                                    skalaKini = target
                                    rapikanGeser()
                                    imageView.imageMatrix = matriks
                                }
                                return true
                            }
                        },
                    )
                    val detektorGerak = android.view.GestureDetector(
                        this,
                        object :
                            android.view.GestureDetector
                                .SimpleOnGestureListener() {
                            override fun onScroll(
                                e1: android.view.MotionEvent?,
                                e2: android.view.MotionEvent,
                                distanceX: Float,
                                distanceY: Float,
                            ): Boolean {
                                if (skalaKini > 1f) {
                                    matriks.postTranslate(
                                        -distanceX, -distanceY,
                                    )
                                    rapikanGeser()
                                    imageView.imageMatrix = matriks
                                }
                                return true
                            }

                            override fun onDoubleTap(
                                e: android.view.MotionEvent,
                            ): Boolean {
                                pasKanvas()
                                return true
                            }
                        },
                    )
                    imageView.setOnTouchListener { _, event ->
                        detektorSkala.onTouchEvent(event)
                        detektorGerak.onTouchEvent(event)
                        true
                    }
                    imageView.setImageBitmap(bmp)
                    val d = AlertDialog.Builder(this)
                        .setTitle(entry.name)
                        .setView(imageView)
                        .setPositiveButton("Tutup", null)
                        .create()
                    RichDialog.lock(d)
                    jagaPratinjau(d)
                    d.show()
                    try {
                        UiStyle.styleDialogButtons(d)
                    } catch (e: Exception) {
                        // Gaya tombol gagal tidak fatal.
                    }
                    imageView.post { pasKanvas() }
                }
                PubgCategory.SUARA -> {
                    val player = android.media.MediaPlayer()
                    try {
                        player.setDataSource(file.absolutePath)
                        player.prepare()
                    } catch (e: Exception) {
                        pratinjauPubgAktif = false
                        toast("Audio tidak bisa diputar: ${e.message}")
                        try { player.release() } catch (e2: Exception) { /* abaikan */ }
                        return@onSiap
                    }
                    val isi = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        setPadding(dp(16), dp(16), dp(16), dp(16))
                    }
                    val tombolPutar = Button(this).apply {
                        text = "Putar"
                        setOnClickListener {
                            try {
                                if (player.isPlaying) player.pause()
                                else player.start()
                                text = if (player.isPlaying) "Jeda" else "Putar"
                            } catch (e: Exception) { /* abaikan */ }
                        }
                    }
                    val tombolStop = Button(this).apply {
                        text = "Berhenti"
                        setOnClickListener {
                            try {
                                player.stop()
                                player.prepare()
                                tombolPutar.text = "Putar"
                            } catch (e: Exception) { /* abaikan */ }
                        }
                    }
                    isi.addView(tombolPutar)
                    isi.addView(tombolStop)
                    val d = AlertDialog.Builder(this)
                        .setTitle(entry.name)
                        .setView(isi)
                        .setPositiveButton("Tutup", null)
                        .create()
                    RichDialog.lock(d)
                    d.setOnDismissListener {
                        pratinjauPubgAktif = false
                        try { player.stop() } catch (e: Exception) { /* abaikan */ }
                        try { player.release() } catch (e: Exception) { /* abaikan */ }
                    }
                    d.show()
                    try {
                        UiStyle.styleDialogButtons(d)
                    } catch (e: Exception) {
                        // Gaya tombol gagal tidak fatal.
                    }
                }
                else -> {
                    // Teks & Config / Lua / lainnya: tampilkan
                    // maks 32 KiB pertama sebagai teks.
                    // (push101) Byte mentah dibaca dulu —
                    // klasifikasi kejujuran PubgPak
                    //.catatanPratinjau memutuskan
                    // tampilannya: biner (mis. data ICU
                    //.res) diganti catatan jujur TANPA
                    // tuangan sampah. Pesan galat dan
                    // batas 32 KiB persis seperti
                    // sebelumnya. Teksnya bisa dipilih/
                    // disalin dan dicubit untuk ukuran
                    // huruf (RichDialog, khusus pratinjau
                    // teks ini).
                    // (push106, Feature B) Khusus bytecode
                    // Lua: isinya TIDAK lagi dituang mentah
                    // — tampilanLuaTerbaca mengurai chunk
                    // utuh dan menampilkan isi terbacanya
                    // (nama sumber, fungsi, konstanta
                    // string terdekripsi); kegagalan apa
                    // pun jatuh kembali ke perilaku lama
                    // (catatan + tuangan teks).
                    val mentah: ByteArray? = try {
                        val buf = ByteArray(32 * 1024)
                        val n = file.inputStream().use { it.read(buf) }
                        if (n <= 0) {
                            jagaPratinjau(
                                RichDialog.show(
                                    activity = this,
                                    title = entry.name,
                                    message = "(berkas kosong)",
                                    positiveLabel = "Tutup",
                                ),
                            )
                            null
                        } else {
                            buf.copyOf(n)
                        }
                    } catch (e: Exception) {
                        jagaPratinjau(
                            RichDialog.show(
                                activity = this,
                                title = entry.name,
                                message = "(tidak bisa dibaca sebagai teks: " +
                                    "${e.message})",
                                positiveLabel = "Tutup",
                            ),
                        )
                        null
                    }
                    if (mentah != null) {
                        val catatan = PubgPak.catatanPratinjau(
                            entry.name, mentah,
                        )
                        val teks = String(mentah, Charsets.UTF_8)
                        val pesan = when {
                            catatan == null -> teks
                            PubgPak.adalahBytecodeLua(mentah) ->
                                tampilanLuaTerbaca(file, catatan, teks)
                            else -> catatan
                        }
                        jagaPratinjau(
                            RichDialog.show(
                                activity = this,
                                title = entry.name,
                                message = pesan,
                                positiveLabel = "Tutup",
                                textSelectable = true,
                                pinchZoomText = true,
                            ),
                        )
                    }
                }
            }
        }
        if (berkasSiap != null) {
            // Berkas pilihan dari rute pratinjau umum
            // (push101-EXT): sudah utuh di cache —
            // tampilkan langsung, tanpa ekstrak dan
            // tanpa toast persiapan.
            onSiap(berkasSiap, null)
        } else {
            toast("Menyiapkan pratinjau…")
            ekstrakEntriPubgKeCache(sumber, entry, ambilHandle, onSiap)
        }
    }

    /**
     * Tampilan terbaca bytecode Lua (push106, Feature B —
     * perintah Kas 4 Des 16:01 WIB: "aku mau tetep di
     * aplikasi tuh untuk baca nya"). Chunk dibaca UTUH
     * dari berkas hasil ekstrak (bukan potongan pratinjau
     * 32 KiB — konstanta tersebar di seluruh chunk) lalu
     * diurai [PubgLua] dengan keystream yang diambil dari
     * vault lewat VaultNative.pubgLuaKeystream. Di atas
     * hasil uraian dipasang catatan bytecode yang
     * DIPENDEKKAN. Kegagalan apa pun (keystream tidak
     * tersedia, berkas terlalu besar / tidak terbaca,
     * uraian kosong) jatuh ke perilaku lama persis:
     * [catatan] lama + [teks] tuangan mentah — tidak ada
     * tampilan karangan.
     */
    private fun tampilanLuaTerbaca(
        file: File,
        catatan: String,
        teks: String,
    ): String {
        val cadangan = catatan + "\n\n" + teks
        // Batas baca waras: sampel.lua terbesar yang
        // teramati 94 KB; 16 MiB jauh di atasnya dan
        // tetap aman untuk dibaca + diurai seketika.
        val batasBacaLua = 16 * 1024 * 1024
        val data = try {
            if (file.length() in 1..batasBacaLua.toLong()) {
                file.readBytes()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        } ?: return cadangan
        val ks = try {
            VaultNative.pubgLuaKeystream()
        } catch (e: Exception) {
            null
        } ?: return cadangan
        val hasil = PubgLua.parse(data, ks)
        if (hasil.fungsi.isEmpty()) return cadangan
        val catatanPendek = "Catatan: berkas ini bytecode Lua 5.3 " +
            "yang sudah dikompilasi, bukan teks sumber Lua. " +
            "Di bawah ini isi terbacanya — nama sumber, daftar " +
            "fungsi, dan konstanta string yang sudah didekripsi " +
            "di aplikasi. Isi kode tiap fungsi tetap hanya bisa " +
            "dibaca lewat dekompilasi di PC."
        return catatanPendek + "\n\n" + PubgLua.bangunTampilan(hasil)
    }

    /**
     * Ekstraksi massal entri PUBG ke folder Pak TOOL:
     * dua thread pekerja mengambil indeks dari antrean
     * bersama (AtomicInteger) atas SATU handle Rust;
     * dialog progres terkunci diperbarui penyegar berkala
     * 100 ms dari status bersama (persen, hitungan, nama
     * berjalan, ETA, log bergulir maks 200 baris). Tombol
     * BATALKAN memasang bendera batal — pekerja berhenti
     * sesudah entri yang sedang berjalan. Handle ditutup
     * pekerja terakhir; ringkasan akhir tampil di dialog
     * yang sama dan tombol TUTUP baru aktif di akhir.
     * Berkas sumber hanya DIBACA — tulisan hanya ke
     * folder tujuan / cache.
     */
    /**
     * Uri berbagi FileProvider untuk berkas/folder hasil
     * ekstrak (push101-EXT). Authority mengikuti pola
     * pemakaian FileProvider yang sudah ada (pemasang
     * pembaruan): "$packageName.fileprovider". Null bila
     * berkas di luar akar yang dikonfigurasi provider —
     * pemanggil jatuh ke pesan jujur, tidak pernah crash.
     * Akar eksternal "Pak TOOL/" ditambahkan ke
     * res/xml/file_paths.xml pada push yang sama.
     */
    private fun uriBerbagiEkstrak(file: File): Uri? {
        return try {
            FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * "BUKA DENGAN…" untuk satu berkas hasil ekstrak
     * (push101-EXT, perintah Kas 4 Des 13:43 WIB):
     * ACTION_VIEW lewat pemilih sistem dengan izin baca
     * Uri. MIME ditebak dari ekstensi lewat MimeTypeMap;
     * tak dikenal → MIME generik (bintang-per-bintang)
     * supaya pengelola berkas seperti MT Manager tetap
     * bisa mengklaimnya. Tidak ada aplikasi yang mampu →
     * toast jujur, tidak crash.
     */
    private fun bukaDenganEkstrak(file: File) {
        val uri = uriBerbagiEkstrak(file)
        if (uri == null) {
            toast("Berkas tidak bisa dibagikan ke aplikasi lain: ${file.name}")
            return
        }
        val mime = android.webkit.MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(file.extension.lowercase())
            ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW)
.setDataAndType(uri, mime)
.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (intent.resolveActivity(packageManager) == null) {
            toast("Tidak ada aplikasi yang bisa membuka berkas ini")
            return
        }
        try {
            startActivity(Intent.createChooser(intent, "Buka dengan…"))
        } catch (e: Exception) {
            toast("Tidak ada aplikasi yang bisa membuka berkas ini")
        }
    }

    /**
     * "BUKA FOLDER" hasil ekstrak (push101-EXT): coba
     * ACTION_VIEW pada Uri folder — kandidat pertama
     * bertipe "resource/folder" (klaim lazim pengelola
     * berkas), kandidat kedua tanpa tipe. Bila keduanya
     * tidak ter-resolve / gagal jalan, cadangannya
     * dialog berisi jalur folder penuh + tindakan
     * SALIN LOKASI ke papan klip.
     */
    private fun bukaFolderEkstrak(folder: File) {
        val uri = uriBerbagiEkstrak(folder)
        if (uri != null) {
            val kandidat = listOf(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "resource/folder")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                Intent(Intent.ACTION_VIEW)
                    .setData(uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
            )
            for (intent in kandidat) {
                if (intent.resolveActivity(packageManager) == null) continue
                try {
                    startActivity(intent)
                    return
                } catch (e: Exception) {
                    // Kandidat berikutnya / cadangan dialog.
                }
            }
        }
        RichDialog.show(
            activity = this,
            title = "Lokasi hasil ekstrak",
            message = folder.absolutePath,
            positiveLabel = "SALIN LOKASI",
            onPositive = {
                val cm = getSystemService(
                    android.content.Context.CLIPBOARD_SERVICE,
                ) as android.content.ClipboardManager
                cm.setPrimaryClip(
                    android.content.ClipData.newPlainText(
                        "Lokasi hasil ekstrak", folder.absolutePath,
                    ),
                )
                toast("Lokasi disalin")
            },
            negativeLabel = "Tutup",
        )
    }

    private fun jalankanEkstrakPubg(
        sumber: SumberPak,
        handle: Long,
        entries: List<PakEntryInfo>,
        stemTujuan: String,
        tutupHandleDiAkhir: Boolean = true,
        onDialogTutup: (() -> Unit)? = null,
    ) {
        if (entries.isEmpty()) {
            if (tutupHandleDiAkhir) tutupSumberPubg(sumber, handle)
            toast("Tidak ada entri untuk diekstrak")
            return
        }
        // Penjaga satu-satuan (push101-EXT, laporan Kas
        // 4 Des 14:00 WIB): ekstraksi kedua tidak dimulai
        // selama satu ekstraksi masih berjalan — ketuk
        // ganda pada EKSTRAK / EKSTRAK SEMUA / EKSTRAK
        // HASIL FILTER tidak menumpuk pekerja di berkas
        // tujuan yang sama. Dilepas di dismiss dialog
        // ekstrak (satu-satunya jalan keluarnya).
        if (ekstrakPubgAktif) {
            if (tutupHandleDiAkhir) tutupSumberPubg(sumber, handle)
            toast("Ekstraksi sedang berjalan — tunggu sampai selesai.")
            return
        }
        ekstrakPubgAktif = true
        val total = entries.size
        val akarTujuan = File("/storage/emulated/0/Pak TOOL")
        val antreBerikut = java.util.concurrent.atomic.AtomicInteger(0)
        val hitungSelesai = java.util.concurrent.atomic.AtomicInteger(0)
        val hitungSukses = java.util.concurrent.atomic.AtomicInteger(0)
        val hitungGagal = java.util.concurrent.atomic.AtomicInteger(0)
        val benderaBatal = java.util.concurrent.atomic.AtomicBoolean(false)
        val pekerjaHidup = java.util.concurrent.atomic.AtomicInteger(2)
        val namaBerjalan = java.util.concurrent.atomic.AtomicReference<String>("")
        val logBaris = ArrayList<String>()
        // Berkas yang berhasil diekstrak (untuk tombol
        // tindak-lanjut BUKA DENGAN… / BUKA FOLDER pada
        // keadaan selesai, push101-EXT).
        val berkasSukses = ArrayList<File>()
        val waktuMulai = System.currentTimeMillis()
        val berhentiDiIndeks = java.util.concurrent.atomic.AtomicInteger(-1)

        fun tambahLog(teks: String) {
            synchronized(logBaris) {
                logBaris.add(teks)
                while (logBaris.size > 200) logBaris.removeAt(0)
            }
        }

        // --- View dialog progres ---
        val isi = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        val barProgres = android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal,
        )
        barProgres.max = total
        barProgres.progress = 0
        isi.addView(barProgres)
        val tvPersen = TextView(this).apply { text = "0%" }
        isi.addView(tvPersen)
        val tvHitung = TextView(this).apply { text = "0/$total" }
        isi.addView(tvHitung)
        val tvBerjalan = TextView(this).apply { text = "" }
        isi.addView(tvBerjalan)
        val tvEta = TextView(this).apply { text = "" }
        isi.addView(tvEta)
        val tvLog = TextView(this).apply {
            text = ""
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
        }
        val scrollLog = android.widget.ScrollView(this)
        scrollLog.addView(tvLog)
        isi.addView(
            scrollLog,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(160),
            ),
        )
        val tombolBatal = Button(this).apply {
            text = "BATALKAN"
            setOnClickListener {
                benderaBatal.set(true)
                isEnabled = false
                text = "Membatalkan…"
            }
        }
        isi.addView(tombolBatal)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Mengekstrak — ${sumber.namaTampil}")
            .setView(isi)
            .setPositiveButton("Tutup", null)
            .setNeutralButton("BUKA FOLDER", null)
            .setNegativeButton("BUKA DENGAN…", null)
            .create()
        RichDialog.lock(dialog)
        dialog.setOnDismissListener {
            ekstrakPubgAktif = false
            onDialogTutup?.invoke()
        }
        dialog.show()
        val tombolTutup = dialog.getButton(
            android.content.DialogInterface.BUTTON_POSITIVE,
        )
        tombolTutup?.isEnabled = false
        // Tombol tindak-lanjut (push101-EXT, perintah Kas
        // 4 Des 13:43 WIB): disembunyikan selama ekstraksi
        // berjalan; muncul pada keadaan selesai bila ada
        // berkas yang berhasil (BUKA FOLDER selalu,
        // BUKA DENGAN… hanya bila tepat satu berkas).
        // Listener-nya dipasang langsung pada Button
        // (pola yang sama dengan tombol daftar entri),
        // jadi ketukannya TIDAK menutup dialog ini.
        val tombolBukaFolder = dialog.getButton(
            android.content.DialogInterface.BUTTON_NEUTRAL,
        )
        val tombolBukaDengan = dialog.getButton(
            android.content.DialogInterface.BUTTON_NEGATIVE,
        )
        tombolBukaFolder?.visibility = View.GONE
        tombolBukaDengan?.visibility = View.GONE
        try {
            // Tombol aksi dialog (Tutup) memakai gaya
            // kontras bersama push101; BATALKAN adalah
            // tombol di dalam isi (sudah berisian tema
            // seperti tombol layar utama) — cukup
            // dibulatkan seperti sebelumnya.
            UiStyle.styleDialogButtons(dialog)
            UiStyle.roundButton(tombolBatal)
        } catch (e: Exception) {
            // Gaya tombol gagal tidak fatal.
        }

        // --- Penyegar berkala 100 ms ---
        val handler = Handler(Looper.getMainLooper())
        val penyegar = object : Runnable {
            override fun run() {
                val selesaiCount = hitungSelesai.get()
                barProgres.progress = selesaiCount
                val persen = if (total > 0) selesaiCount * 100 / total else 100
                tvPersen.text = "$persen%"
                tvHitung.text = "$selesaiCount/$total entri " +
                    "(berhasil ${hitungSukses.get()}, gagal ${hitungGagal.get()})"
                tvBerjalan.text = namaBerjalan.get()
                val berlalu = System.currentTimeMillis() - waktuMulai
                if (selesaiCount > 0 && berlalu > 0) {
                    val sisa = total - selesaiCount
                    val etaMs = berlalu * sisa / selesaiCount
                    tvEta.text = if (sisa == 0) "" else
                        "Perkiraan sisa: ±" + (etaMs / 1000) + " detik"
                }
                synchronized(logBaris) { tvLog.text = logBaris.joinToString("\n") }
                scrollLog.post { scrollLog.fullScroll(View.FOCUS_DOWN) }
                if (pekerjaHidup.get() > 0) {
                    handler.postDelayed(this, 100)
                } else {
                    val ringkasan = "Selesai ${hitungSukses.get()} dari $total, " +
                        "gagal ${hitungGagal.get()}" +
                        (if (benderaBatal.get() && berhentiDiIndeks.get() >= 0) {
                            ", dibatalkan pada entri ke-${berhentiDiIndeks.get() + 1}"
                        } else if (benderaBatal.get()) {
                            ", dibatalkan"
                        } else {
                            ""
                        })
                    tvBerjalan.text = ringkasan
                    tvEta.text = ""
                    tambahLog(ringkasan)
                    synchronized(logBaris) { tvLog.text = logBaris.joinToString("\n") }
                    tombolBatal.isEnabled = false
                    tombolTutup?.isEnabled = true
                    // Tombol tindak-lanjut (push101-EXT):
                    // muncul hanya bila ada berkas yang
                    // berhasil diekstrak. BUKA FOLDER
                    // menunjuk folder hasil (untuk satu
                    // entri: folder induk berkasnya; untuk
                    // banyak: folder keluaran pak ini).
                    if (hitungSukses.get() > 0) {
                        val folderHasil = if (
                            berkasSukses.size == 1
                        ) {
                            berkasSukses[0].parentFile
                                ?: File(akarTujuan, stemTujuan)
                        } else {
                            File(akarTujuan, stemTujuan)
                        }
                        tombolBukaFolder?.visibility = View.VISIBLE
                        tombolBukaFolder?.setOnClickListener {
                            bukaFolderEkstrak(folderHasil)
                        }
                        if (berkasSukses.size == 1) {
                            val berkasHasil = berkasSukses[0]
                            tombolBukaDengan?.visibility = View.VISIBLE
                            tombolBukaDengan?.setOnClickListener {
                                bukaDenganEkstrak(berkasHasil)
                            }
                        }
                    }
                }
            }
        }
        handler.postDelayed(penyegar, 100)

        // --- Pekerja ---
        fun prosesSatu(entry: PakEntryInfo) {
            namaBerjalan.set(entry.name)
            val rel = PubgPak.destRelativePath(entry.name)
            if (rel == null) {
                hitungGagal.incrementAndGet()
                tambahLog("GAGAL (jalur tidak aman): ${entry.name}")
                return
            }
            val dest = File(File(akarTujuan, stemTujuan), rel)
            var indukSiap = false
            try {
                indukSiap = dest.parentFile?.mkdirs() ?: false ||
                    (dest.parentFile?.isDirectory == true)
            } catch (e: Exception) {
                indukSiap = false
            }
            if (!indukSiap) {
                val indukPath = dest.parentFile?.absolutePath
                if (indukPath != null) {
                    indukSiap = RootHelper.mkdirs(indukPath)
                }
            }
            var err: String? = try {
                VaultNative.pubgExtract(handle, entry.idx, dest.absolutePath)
            } catch (e: Exception) {
                "Ekstrak gagal: ${e.message}"
            }
            if (err != null) {
                // Jalur cadangan: ekstrak ke cache aplikasi
                // lalu pindahkan lewat root ke tujuan final.
                val destCache = File(
                    File(cacheDir, "pubg_out"),
                    stemTujuan + "/" + rel,
                )
                try { destCache.parentFile?.mkdirs() } catch (e: Exception) { /* lanjut */ }
                val errCache = try {
                    VaultNative.pubgExtract(handle, entry.idx, destCache.absolutePath)
                } catch (e: Exception) {
                    "Ekstrak cadangan gagal: ${e.message}"
                }
                err = if (errCache == null &&
                    RootHelper.moveFile(destCache.absolutePath, dest.absolutePath)
                ) {
                    null
                } else {
                    errCache ?: err
                }
            }
            if (err == null) {
                hitungSukses.incrementAndGet()
                synchronized(berkasSukses) { berkasSukses.add(dest) }
                tambahLog("OK: ${entry.name}")
            } else {
                hitungGagal.incrementAndGet()
                tambahLog("GAGAL: ${entry.name} — $err")
            }
        }
        val pekerja = Runnable {
            while (true) {
                if (benderaBatal.get()) {
                    val idxBerikut = antreBerikut.get()
                    if (idxBerikut < total) {
                        berhentiDiIndeks.compareAndSet(-1, idxBerikut)
                    }
                    break
                }
                val i = antreBerikut.getAndIncrement()
                if (i >= total) break
                try {
                    prosesSatu(entries[i])
                } catch (e: Exception) {
                    hitungGagal.incrementAndGet()
                    tambahLog("GAGAL: ${entries[i].name} — ${e.message}")
                }
                hitungSelesai.incrementAndGet()
            }
            if (pekerjaHidup.decrementAndGet() == 0) {
                // Pekerja terakhir: tulis README Pak TOOL
                // (sekali per sesi, sesudah ekstraksi
                // pertama) lalu tutup handle sumber.
                synchronized(pubgPakDiketahui) {
                    if (!pubgReadmeDitulis) {
                        pubgReadmeDitulis = true
                        val isiReadme = PubgPak.buildReadme(
                            ArrayList(pubgPakDiketahui),
                        )
                        val readmeFile = File(akarTujuan, "README.txt")
                        var tertulis = false
                        try {
                            akarTujuan.mkdirs()
                            readmeFile.writeText(isiReadme)
                            tertulis = true
                        } catch (e: Exception) {
                            tertulis = false
                        }
                        if (!tertulis) {
                            try {
                                RootHelper.writeBytes(
                                    readmeFile.absolutePath,
                                    isiReadme.toByteArray(Charsets.UTF_8),
                                    cacheDir,
                                )
                            } catch (e: Exception) {
                                // README gagal tidak fatal.
                            }
                        }
                    }
                }
                // push101-EXT: handle hanya ditutup di
                // sini bila ekstraksi memilikinya
                // (tutupHandleDiAkhir). Bila dipinjam dari
                // dialog daftar entri, kepemilikan tetap
                // di dialog itu — ia yang menutupnya saat
                // dialog daftar sendiri ditutup.
                if (tutupHandleDiAkhir) {
                    tutupSumberPubg(sumber, handle)
                }
            }
        }
        Thread(pekerja).start()
        Thread(pekerja).start()
    }

    // ===== Penampil BUSSID: Lihat & Ekstrak Mod (push103) =====
    //
    // Penampil BACA-SAJA berkas mod.bussidmod BUSSID
    // (Tahap 1; edit = Tahap 2, belum ada di sini):
    // rantai stream NRBF BinaryFormatter diurai inti
    // murni-Kotlin BussidMod (gerbang push102: uraian
    // byte-exact 7/7 sampel + round-trip byte-identik),
    // tekstur KTX/ETC1 didekode BussidEtc1, mesh diekspor
    // BussidObj. Berkas mod asli TIDAK pernah ditulis —
    // satu-satunya tulisan adalah hasil ekspor (PNG/KTX/
    // OBJ) ke folder Bussid TOOL dan salinan cache di
    // cacheDir aplikasi. Pola tampilan mengikuti penampil
    // PUBG yang sudah terbukti di HP Kas: popup progres
    // terkunci (RichDialog.lock, dismiss dijaga), thread
    // latar untuk semua pekerjaan berat, thumbnail malas
    // berkolam + cache LRU berbatas byte, penjaga ketuk
    // berulang satu-satuan, dan tombol dialog bergaya
    // bersama UiStyle.
    //
    // Titik masuk (paritas persis perintah Kas):
    // (1) entri katalog "BUSSID — Lihat & Ekstrak
    // Mod" di Pilih Game (dialihkan showGamePicker ke
    // showBussidModList, pola entri PUBG); (2) tombol
    // BUKA FILE SAVE — cobaRuteBussidDariPemilih di
    // openSave mengenali berkas dari ISI (kepala NRBF +
    // uraian header ModFile+Header), bukan ekstensi
    // saja, dan deteksi format save tidak berubah
    // urutannya (rute ini hanya mengklaim berkas yang
    // terbukti mod); (3) penjelajah folder root —
    // openRootFile mengalihkan berkas bernama
    //.bussidmod ke bukaPenampilBussid.

    /** Sesi penampil BUSSID yang sedang terbuka. */
    private class SesiBussid(
        val file: File,
        val source: FileSource,
        val parsed: BussidModFile,
        val asal: String,
        /** Nama berkas asal untuk tampilan + nama folder
         *  ekspor (file bisa berupa salinan cache yang
         *  namanya berbeda). */
        val namaTampil: String = file.name,
    ) {
        fun tutup() {
            try { source.close() } catch (e: Exception) { /* abaikan */ }
        }
    }

    private data class KandidatModBussid(
        val path: String,
        val nama: String,
        val ukuran: Long,
        val headers: BussidHeaders?,
        val subLabel: String,
        /** Pesan galat uraian header; null = bisa dibuka. */
        val galat: String?,
        /** Label sumber pindai asal kandidat ini. */
        val sumberLabel: String,
    )

    private var sesiBussid: SesiBussid? = null
    private var bukaBussidSedangBerjalan = false
    private var pratinjauBussidAktif = false
    private var eksporBussidAktif = false

    private fun tutupSesiBussid() {
        sesiBussid?.tutup()
        sesiBussid = null
    }

    // --- Daftar mod (pindai folder sumber) -------------------

    /**
     * Daftar semua berkas.bussidmod yang ditemukan di
     * folder sumber penampil (BussidViewer.SUMBER_PINDAI),
     * dikelompokkan per sumber seperti daftar pak
     * push100. Pemindaian + uraian header-saja
     * (BussidModFile.parseHeaders — stream 1+2 saja,
     * MFModel tidak diurai) berjalan di thread latar di
     * bawah popup pindai terkunci; ketukan baris membuka
     * showBussidViewer lewat bukaPenampilBussid.
     */
    private fun showBussidModList() {
        // Popup pindai terkunci — pola dialogPindai
        // penampil PUBG (push101-EXT): bilah tak tentu +
        // label tahap per sumber, tanpa persen karangan;
        // ditutup di blok penyelesaian pada semua jalan
        // keluar.
        val isiPindai = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        val barPindai = android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal,
        ).apply { isIndeterminate = true }
        isiPindai.addView(barPindai)
        val tvTahapPindai = TextView(this).apply {
            text = "Memindai berkas mod…"
        }
        isiPindai.addView(tvTahapPindai)
        val tvHitungPindai = TextView(this).apply { text = "" }
        isiPindai.addView(tvHitungPindai)
        val dialogPindai = AlertDialog.Builder(this)
            .setTitle("Memindai — Mod BUSSID")
            .setView(isiPindai)
            .create()
        RichDialog.lock(dialogPindai)
        dialogPindai.show()
        Thread {
            val perSumber = ArrayList<Pair<String, List<KandidatModBussid>>>()
            var total = 0
            try {
                for (sumber in BussidViewer.SUMBER_PINDAI) {
                    runOnUiThread {
                        tvTahapPindai.text = "Memindai ${sumber.label}…"
                    }
                    val jalur = ArrayList<String>()
                    if (sumber.lewatRoot) {
                        kumpulkanModLewatRoot(sumber.path, 0, jalur)
                    } else {
                        kumpulkanModLangsung(File(sumber.path), 0, jalur)
                    }
                    jalur.sort()
                    val kandidat = ArrayList<KandidatModBussid>()
                    for (path in jalur) {
                        kandidat.add(kandidatModBussid(path, sumber.label))
                        total++
                        val t = total
                        runOnUiThread {
                            tvHitungPindai.text = "$t berkas ditemukan"
                        }
                    }
                    if (kandidat.isNotEmpty()) {
                        perSumber.add(sumber.label to kandidat)
                    }
                }
            } catch (e: Exception) {
                // Pindai gagal sebagian: tampilkan apa yang
                // sudah terkumpul; daftar kosong ditangani
                // jujur di blok penyelesaian.
            }
            runOnUiThread {
                try {
                    if (!isFinishing && dialogPindai.isShowing) {
                        dialogPindai.dismiss()
                    }
                } catch (e: Exception) { /* abaikan */ }
                if (perSumber.isEmpty()) {
                    RichDialog.show(
                        activity = this,
                        title = "Mod BUSSID",
                        message = "Tidak ada berkas .bussidmod yang ditemukan " +
                            "di folder BUSSID, folder data game, atau folder " +
                            "Unduhan. Berkas mod dari folder lain tetap bisa " +
                            "dibuka lewat tombol BUKA FILE SAVE.",
                        positiveLabel = "Tutup",
                    )
                    return@runOnUiThread
                }
                val rows = ArrayList<DialogRow>()
                val pilihan = ArrayList<KandidatModBussid?>()
                for ((label, daftar) in perSumber) {
                    rows.add(
                        DialogRow(
                            "$label (${daftar.size} berkas)", "",
                            header = true,
                        ),
                    )
                    pilihan.add(null)
                    for (k in daftar) {
                        rows.add(DialogRow(k.nama, k.subLabel))
                        pilihan.add(k)
                    }
                }
                showListDialog(
                    "BUSSID — Lihat & Ekstrak Mod",
                    "Penampil baca-saja — berkas asli tidak diubah; " +
                        "hasil ekstrak ke folder Bussid TOOL",
                    rows,
                    scrollKey = "picker:bussidmod",
                    // (push106, Feature A) Pola yang sama
                    // dengan daftar pak PUBG: daftar mod
                    // tetap hidup di bawah penampil mod;
                    // menutup penampil kembali ke daftar
                    // ini tanpa pindai ulang.
                    tetapTerbukaSaatPilih = true,
                    onPick = { which ->
                        val k = pilihan.getOrNull(which) ?: return@showListDialog
                        if (k.galat != null) {
                            RichDialog.show(
                                activity = this,
                                title = k.nama,
                                message = "Berkas ini tidak terurai sebagai " +
                                    "mod BUSSID yang dikenal: ${k.galat}",
                                positiveLabel = "Tutup",
                            )
                        } else {
                            bukaPenampilBussid(File(k.path), k.sumberLabel)
                        }
                    },
                )
            }
        }.start()
    }

    /** Kumpulkan jalur.bussidmod di bawah [dir] lewat File langsung (rekursif terbatas). */
    private fun kumpulkanModLangsung(
        dir: File,
        kedalaman: Int,
        out: ArrayList<String>,
    ) {
        if (out.size >= BussidViewer.BATAS_KANDIDAT) return
        val daftar = try { dir.listFiles() } catch (e: Exception) { null }
            ?: return
        for (f in daftar) {
            if (out.size >= BussidViewer.BATAS_KANDIDAT) return
            if (f.isDirectory) {
                if (kedalaman < BussidViewer.BATAS_KEDALAMAN_PINDAI) {
                    kumpulkanModLangsung(f, kedalaman + 1, out)
                }
            } else if (BussidViewer.adalahNamaMod(f.name)) {
                out.add(f.absolutePath)
            }
        }
    }

    /** Kumpulkan jalur.bussidmod di bawah [dir] lewat daftar root (rekursif terbatas). */
    private fun kumpulkanModLewatRoot(
        dir: String,
        kedalaman: Int,
        out: ArrayList<String>,
    ) {
        if (out.size >= BussidViewer.BATAS_KANDIDAT) return
        val daftar = RootHelper.listDir(dir) ?: return
        for (e in daftar) {
            if (out.size >= BussidViewer.BATAS_KANDIDAT) return
            val path = dir.trimEnd('/') + "/" + e.name
            if (e.isDir) {
                if (kedalaman < BussidViewer.BATAS_KEDALAMAN_PINDAI) {
                    kumpulkanModLewatRoot(path, kedalaman + 1, out)
                }
            } else if (BussidViewer.adalahNamaMod(e.name)) {
                out.add(path)
            }
        }
    }

    /**
     * Bangun kandidat daftar untuk satu jalur: uraian
     * header-saja bila berkas bisa dibuka langsung;
     * berkas yang hanya terjangkau root tetap didaftar
     * (ukurannya dari stat root) dan dibuka lewat jalur
     * salinan root saat diketuk.
     */
    private fun kandidatModBussid(
        path: String,
        sumberLabel: String,
    ): KandidatModBussid {
        val f = File(path)
        val nama = f.name
        var source: FileSource? = null
        try {
            source = FileSource(f)
            val headers = BussidModFile.parseHeaders(source)
            val ukuran = source.size
            val sub = ArrayList<String>()
            headers.header.title?.takeIf { it.isNotBlank() }?.let { sub.add(it) }
            sub.add(BussidViewer.jenisLabel(headers.header))
            sub.add(PubgPak.formatSize(ukuran))
            return KandidatModBussid(
                path, nama, ukuran, headers, sub.joinToString(" • "), null,
                sumberLabel,
            )
        } catch (e: Exception) {
            // Dua penyebab yang dibedakan jujur: berkas
            // terbuka tetapi headernya BUKAN mod yang
            // dikenal (galat uraian), atau berkas tidak
            // bisa dibuka langsung oleh proses aplikasi
            // (perlu root — tetap didaftar).
            val bisaDibuka = f.isFile && f.canRead()
            if (bisaDibuka) {
                return KandidatModBussid(
                    path, nama, f.length(), null,
                    "Header tidak terurai sebagai mod BUSSID",
                    e.message ?: "penyebab tidak diketahui",
                    sumberLabel,
                )
            }
            val st = RootHelper.stat(path)
            val ukuran = st?.first ?: -1L
            val sub = if (ukuran >= 0) {
                PubgPak.formatSize(ukuran) + " • ketuk untuk membuka"
            } else {
                "Ketuk untuk membuka"
            }
            return KandidatModBussid(path, nama, ukuran, null, sub, null, sumberLabel)
        } finally {
            try { source?.close() } catch (e: Exception) { /* abaikan */ }
        }
    }

    // --- Buka satu mod (uraian penuh) ----------------------

    /**
     * Pastikan salinan lokal berkas mod [path] tersedia
     * lewat jalur cadangan root (pola pastikanSalinanRoot
     * penampil PUBG): keputusan murni
     * PubgPak.keputusanCadangan, salin per rentang lewat
     * RootHelper.readRange ke cacheDir/bussid_rootcopy,
     * salinan hanya sah bila ukurannya persis. Null bila
     * cadangan tidak bisa dipakai. Berjalan di thread
     * latar; tahap dilaporkan lewat [laporTahap].
     */
    private fun pastikanSalinanRootBussid(
        path: String,
        laporTahap: (String) -> Unit,
    ): File? {
        val st = RootHelper.stat(path) ?: return null
        val (ukuran, mtime) = st
        when (PubgPak.keputusanCadangan(RootHelper.isRootAvailable(), ukuran)) {
            PubgPak.KeputusanCadangan.SALIN_ROOT -> Unit
            else -> return null
        }
        val folder = File(cacheDir, "bussid_rootcopy")
        val salinan = File(folder, PubgPak.copyFileName(path, ukuran, mtime))
        if (salinan.isFile && salinan.length() == ukuran) return salinan
        laporTahap("Menyalin berkas mod lewat root…")
        val tmp = File(folder, salinan.name + ".tmp")
        return try {
            folder.mkdirs()
            tmp.delete()
            val ok = java.io.FileOutputStream(tmp).use { out ->
                PubgPak.salinRentang(
                    ukuran,
                    PubgPak.UKURAN_RENTANG_ROOT,
                    { off, len -> RootHelper.readRange(path, off, len) },
                    { data -> out.write(data) },
                )
            }
            if (!ok || tmp.length() != ukuran) {
                tmp.delete()
                null
            } else if (!tmp.renameTo(salinan)) {
                tmp.delete()
                null
            } else {
                salinan
            }
        } catch (e: Exception) {
            try { tmp.delete() } catch (e2: Exception) { /* abaikan */ }
            null
        }
    }

    /**
     * Buka penampil untuk satu berkas mod: popup memuat
     * terkunci sejak ketukan, uraian penuh
     * (BussidModFile.parse) di thread latar. Buka
     * langsung dicoba pertama; bila proses aplikasi
     * tidak bisa membukanya, jalur cadangan salinan root
     * dipakai (pola push100). Sukses → sesi diganti dan
     * hub penampil tampil; gagal → dialog galat jujur.
     */
    private fun bukaPenampilBussid(
        file: File,
        asal: String,
        namaTampil: String = file.name,
    ) {
        if (bukaBussidSedangBerjalan) return
        bukaBussidSedangBerjalan = true
        val isiMuat = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        val barMuat = android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal,
        ).apply { isIndeterminate = true }
        isiMuat.addView(barMuat)
        val tvTahap = TextView(this).apply { text = "Mengurai berkas mod…" }
        isiMuat.addView(tvTahap)
        val dialogMuat = AlertDialog.Builder(this)
            .setTitle("Membuka — ${file.name}")
            .setView(isiMuat)
            .create()
        RichDialog.lock(dialogMuat)
        dialogMuat.show()
        Thread {
            var sesi: SesiBussid? = null
            var pesanGagal: String? = null
            try {
                val src = FileSource(file)
                val parsed = BussidModFile.parse(src)
                sesi = SesiBussid(file, src, parsed, asal, namaTampil)
            } catch (e: Exception) {
                val salinan = pastikanSalinanRootBussid(
                    file.absolutePath,
                ) { tahap -> runOnUiThread { tvTahap.text = tahap } }
                if (salinan != null) {
                    try {
                        val src2 = FileSource(salinan)
                        val parsed2 = BussidModFile.parse(src2)
                        sesi = SesiBussid(
                            salinan, src2, parsed2, "$asal (salinan root)",
                            namaTampil = namaTampil,
                        )
                    } catch (e2: Exception) {
                        pesanGagal = "Berkas tidak terurai sebagai mod " +
                            "BUSS" + "ID yang dikenal: " +
                            (e2.message ?: "penyebab tidak diketahui")
                    }
                }
                if (sesi == null && pesanGagal == null) {
                    pesanGagal = "Berkas tidak bisa dibuka: " +
                        (e.message ?: "penyebab tidak diketahui")
                }
            }
            val sesiFinal = sesi
            val gagalFinal = pesanGagal
            runOnUiThread {
                bukaBussidSedangBerjalan = false
                try {
                    if (!isFinishing && dialogMuat.isShowing) {
                        dialogMuat.dismiss()
                    }
                } catch (e: Exception) { /* abaikan */ }
                if (sesiFinal != null) {
                    tutupSesiBussid()
                    sesiBussid = sesiFinal
                    tampilkanHubBussid(sesiFinal)
                } else {
                    RichDialog.show(
                        activity = this,
                        title = file.name,
                        message = gagalFinal ?: "Berkas tidak bisa dibuka.",
                        positiveLabel = "Tutup",
                    )
                }
            }
        }.start()
    }

    // --- Hub penampil ---------------------------------------

    /**
     * Dialog daftar yang TIDAK menutup saat baris diketuk
     * (pola dialog daftar entri penampil PUBG): dialog
     * induk tetap hidup di bawah dialog anak yang dibuka
     * dari barisnya. Tombol negatif "Tutup" menutupnya.
     */
    private fun showBussidListDialog(
        title: String,
        sub: String,
        rows: List<DialogRow>,
        scrollKey: String? = null,
        onPick: (Int) -> Unit,
    ): AlertDialog {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_list, null)
        view.findViewById<TextView>(R.id.dlgTitle).text = title
        val subView = view.findViewById<TextView>(R.id.dlgSub)
        subView.text = sub
        subView.visibility = if (sub.isEmpty()) View.GONE else View.VISIBLE
        val list = view.findViewById<ListView>(R.id.dlgList)
        val adapter = DialogAdapter(rows)
        list.adapter = adapter
        list.isFastScrollEnabled = true
        val dialog = AlertDialog.Builder(this)
            .setView(view)
            .setNegativeButton("Tutup", null)
            .create()
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        if (scrollKey != null) {
            dialog.setOnDismissListener {
                val top = list.getChildAt(0)?.top ?: 0
                GamePaths.ScrollMemory.save(
                    scrollKey, list.firstVisiblePosition, top - list.paddingTop,
                )
            }
        }
        list.setOnItemClickListener { _, _, position, _ ->
            if ((adapter.getItem(position) as? DialogRow)?.header == true) {
                return@setOnItemClickListener
            }
            onPick(adapter.originalIndex(position))
        }
        dialog.show()
        try {
            UiStyle.styleDialogButtons(dialog)
        } catch (e: Exception) {
            // Gaya tombol gagal tidak fatal.
        }
        if (scrollKey != null) {
            val saved = GamePaths.ScrollMemory.restore(scrollKey, rows.size)
            if (saved != null) {
                list.post { list.setSelectionFromTop(saved.first, saved.second) }
            }
        }
        return dialog
    }

    /**
     * Hub penampil satu mod: baris seksi (Info Header,
     * Data Lapangan, Tekstur, Mesh, Hierarki) + aksi
     * Ekspor Semua OBJ. Menutup hub menutup sesi
     * (FileSource dilepas); dialog anak yang dibuka dari
     * hub tampil di atasnya dan kembali ke hub saat
     * ditutup.
     */
    private fun tampilkanHubBussid(sesi: SesiBussid) {
        val h = sesi.parsed.header
        val fd = sesi.parsed.fieldData
        val model = sesi.parsed.model
        val rows = ArrayList<DialogRow>()
        val aksi = ArrayList<() -> Unit>()
        rows.add(
            DialogRow(
                "Info Header",
                (h.title?.takeIf { it.isNotBlank() } ?: sesi.namaTampil) +
                    " • " + BussidViewer.jenisLabel(h),
            ),
        )
        aksi.add { tampilkanInfoHeaderBussid(sesi) }
        if (fd != null) {
            rows.add(
                DialogRow(
                    "Data Lapangan",
                    "${fd.parts.size} grup part • ${fd.materials.size} grup material",
                ),
            )
            aksi.add { tampilkanDataLapanganBussid(sesi) }
        }
        if (model != null) {
            rows.add(
                DialogRow(
                    "Tekstur",
                    "${model.allTextures.size} tekstur " +
                        "(${model.alphaTextures.size} alpha)",
                ),
            )
            aksi.add { tampilkanTeksturBussid(sesi) }
            rows.add(
                DialogRow(
                    "Mesh",
                    "${model.meshes.size} mesh • " +
                        BussidViewer.fmtAngka(model.totalVertices.toLong()) +
                        " verteks • " +
                        BussidViewer.fmtAngka(model.totalTriangles.toLong()) +
                        " segitiga",
                ),
            )
            aksi.add { tampilkanMeshBussid(sesi) }
            rows.add(
                DialogRow(
                    "Hierarki GameObject",
                    BussidViewer.fmtAngka(model.gameObjectCount.toLong()) + " node",
                ),
            )
            aksi.add { tampilkanHierarkiBussid(sesi) }
            rows.add(
                DialogRow(
                    "Ekspor Semua OBJ",
                    "Satu berkas .obj per mesh ke folder Bussid TOOL",
                ),
            )
            aksi.add { eksporSemuaObjBussid(sesi) }
        }
        val judul = h.title?.takeIf { it.isNotBlank() } ?: sesi.namaTampil
        val sub = sesi.namaTampil + " • " +
            PubgPak.formatSize(sesi.file.length()) + " • dari " + sesi.asal
        val dialog = showBussidListDialog(
            judul, sub, rows,
            onPick = { which -> aksi.getOrNull(which)?.invoke() },
        )
        dialog.setOnDismissListener {
            if (sesiBussid === sesi) tutupSesiBussid()
        }
    }

    /** Layar Info Header: semua angka header + ringkasan hitungan model. */
    private fun tampilkanInfoHeaderBussid(sesi: SesiBussid) {
        val h = sesi.parsed.header
        val sb = StringBuilder()
        sb.append("Berkas: ").append(sesi.namaTampil).append('\n')
        sb.append("Ukuran: ").append(PubgPak.formatSize(sesi.file.length())).append('\n')
        sb.append("Jenis: ").append(BussidViewer.jenisLabel(h)).append('\n')
        sb.append("Judul: ").append(h.title ?: "(tanpa judul)").append('\n')
        sb.append("Deskripsi: ").append(h.description ?: "—").append('\n')
        sb.append("Author: ").append(h.author ?: "—").append('\n')
        sb.append("Versi header: ").append(h.version).append('\n')
        sb.append("Thumbnail di header: ")
            .append(if (h.hasThumbnail) "ada" else "tidak ada").append('\n')
        val vh = sesi.parsed.vehicleHeader
        val mh = sesi.parsed.mapHeader
        if (vh != null) {
            sb.append("Nama kendaraan: ").append(vh.name ?: "—").append('\n')
            sb.append("Versi kendaraan: ").append(vh.version).append('\n')
        }
        if (mh != null) {
            sb.append("Nama peta: ").append(mh.name ?: "—").append('\n')
            sb.append("Id peta: ").append(mh.id).append('\n')
            sb.append("Versi peta: ").append(mh.version).append('\n')
        }
        val fd = sesi.parsed.fieldData
        if (fd != null) {
            sb.append("Grup part: ").append(fd.parts.size).append('\n')
            sb.append("Grup material: ").append(fd.materials.size).append('\n')
        }
        val model = sesi.parsed.model
        if (model != null) {
            sb.append("Tekstur: ").append(model.allTextures.size)
                .append(" (").append(model.alphaTextures.size).append(" alpha)\n")
            sb.append("Material model: ").append(model.materials.size).append('\n')
            sb.append("Mesh: ").append(model.meshes.size).append('\n')
            sb.append("Total verteks: ")
                .append(BussidViewer.fmtAngka(model.totalVertices.toLong())).append('\n')
            sb.append("Total segitiga: ")
                .append(BussidViewer.fmtAngka(model.totalTriangles.toLong())).append('\n')
            sb.append("Node gameObject: ")
                .append(BussidViewer.fmtAngka(model.gameObjectCount.toLong()))
        }
        RichDialog.show(
            activity = this,
            title = "Info Header",
            message = sb.toString(),
            positiveLabel = "Tutup",
            textSelectable = true,
        )
    }

    // --- Data lapangan ---------------------------------------

    /** Daftar grup part + grup material satu mod. */
    private fun tampilkanDataLapanganBussid(sesi: SesiBussid) {
        val fd = sesi.parsed.fieldData ?: return
        val rows = ArrayList<DialogRow>()
        val pilihan = ArrayList<FieldGroup?>()
        rows.add(
            DialogRow("Grup Part (${fd.parts.size})", "", header = true),
        )
        pilihan.add(null)
        for ((nama, grup) in fd.parts) {
            rows.add(DialogRow(nama, BussidViewer.ringkasanGrup(grup)))
            pilihan.add(grup)
        }
        rows.add(
            DialogRow("Grup Material (${fd.materials.size})", "", header = true),
        )
        pilihan.add(null)
        for ((nama, grup) in fd.materials) {
            rows.add(DialogRow(nama, BussidViewer.ringkasanGrup(grup)))
            pilihan.add(grup)
        }
        showBussidListDialog(
            "Data Lapangan",
            sesi.namaTampil,
            rows,
            scrollKey = "bussid:lapangan",
            onPick = { which ->
                val grup = pilihan.getOrNull(which) ?: return@showBussidListDialog
                val nama = rows[which].title
                tampilkanGrupLapanganBussid(sesi, nama, grup)
            },
        )
    }

    /** Isi satu grup field: skalar sebagai baris, array/grup bersarang bisa dibuka. */
    private fun tampilkanGrupLapanganBussid(
        sesi: SesiBussid,
        nama: String,
        grup: FieldGroup,
    ) {
        val entri = BussidViewer.barisGrup(grup)
        if (entri.isEmpty()) {
            RichDialog.show(
                activity = this,
                title = nama,
                message = "Grup ini kosong.",
                positiveLabel = "Tutup",
            )
            return
        }
        val rows = entri.map {
            DialogRow(BussidViewer.judulEntri(it), BussidViewer.subEntri(it))
        }
        showBussidListDialog(
            nama,
            BussidViewer.ringkasanGrup(grup),
            rows,
            onPick = { which ->
                when (val e = entri.getOrNull(which)) {
                    is BussidViewer.EntriLapangan.Skalar ->
                        RichDialog.show(
                            activity = this,
                            title = e.label,
                            message = e.teks,
                            positiveLabel = "Tutup",
                            textSelectable = true,
                        )
                    is BussidViewer.EntriLapangan.Objek ->
                        RichDialog.show(
                            activity = this,
                            title = e.label,
                            message = e.teks,
                            positiveLabel = "Tutup",
                            textSelectable = true,
                        )
                    is BussidViewer.EntriLapangan.Grup ->
                        tampilkanGrupLapanganBussid(sesi, e.label, e.grup)
                    is BussidViewer.EntriLapangan.Vektor ->
                        tampilkanElemenLapanganBussid(
                            e.label,
                            e.nilai.map { BussidViewer.fmtVec4(it) },
                        )
                    is BussidViewer.EntriLapangan.IntArrayRef ->
                        tampilkanIntArrayBussid(sesi, e.label, e.info)
                    null -> Unit
                }
            },
        )
    }

    /** Rincian elemen array (teks per elemen, dibatasi BATAS_RENDER + catatan jujur). */
    private fun tampilkanElemenLapanganBussid(
        label: String,
        elemen: List<String>,
    ) {
        val tampil = elemen.take(BussidViewer.BATAS_RENDER)
        val rows = tampil.mapIndexed { i, teks ->
            DialogRow("[$i]", teks)
        }.toMutableList()
        if (elemen.size > tampil.size) {
            rows.add(
                DialogRow(
                    "… dan " +
                        BussidViewer.fmtAngka((elemen.size - tampil.size).toLong()) +
                        " elemen lainnya",
                    "Tampilan dibatasi ${BussidViewer.BATAS_RENDER} elemen pertama",
                    header = true,
                ),
            )
        }
        showBussidListDialog(
            label,
            "${BussidViewer.fmtAngka(elemen.size.toLong())} elemen",
            rows,
            onPick = { },
        )
    }

    /** Rincian array int: elemen dibaca on-demand dari sumber di thread latar. */
    private fun tampilkanIntArrayBussid(
        sesi: SesiBussid,
        label: String,
        info: PrimArrayInfo,
    ) {
        Thread {
            val nilai = try {
                info.readInts(sesi.source)
            } catch (e: Exception) {
                null
            }
            runOnUiThread {
                if (nilai == null) {
                    toast("Array tidak bisa dibaca dari berkas")
                    return@runOnUiThread
                }
                tampilkanElemenLapanganBussid(
                    label,
                    nilai.map { BussidViewer.fmtAngka(it.toLong()) },
                )
            }
        }.start()
    }

    // --- Tekstur ---------------------------------------------

    /**
     * Adapter grid tekstur: sel = thumbnail ≤96px +
     * nama + subjudul. Decode malas di kolam 2 thread,
     * cache LRU berbatas 8 MiB (kunci = id tekstur +
     * offset data), cek tag sebelum bitmap dipasang —
     * disiplin yang sama dengan thumbnail penampil PUBG
     * push101 (tidak lag, tidak berat, tidak crash).
     * Tekstur bukan KTX/ETC1 menampilkan label jujur,
     * bukan gambar karangan.
     */
    private inner class BussidTextureAdapter(
        private val sesi: SesiBussid,
        private val entries: List<TextureEntry>,
    ) : android.widget.BaseAdapter() {
        private val pool = java.util.concurrent.Executors.newFixedThreadPool(2)
        private val cache = LinkedHashMap<String, android.graphics.Bitmap>()
        private var cacheByte = 0L

        fun matikan() {
            pool.shutdownNow()
            synchronized(cache) {
                for (b in cache.values) {
                    try { b.recycle() } catch (e: Exception) { /* abaikan */ }
                }
                cache.clear()
                cacheByte = 0L
            }
        }

        private fun ambilCache(kunci: String): android.graphics.Bitmap? =
            synchronized(cache) {
                val b = cache.remove(kunci)
                if (b != null) cache[kunci] = b
                b
            }

        private fun simpanCache(kunci: String, bmp: android.graphics.Bitmap) {
            synchronized(cache) {
                val lama = cache.put(kunci, bmp)
                if (lama != null) cacheByte -= lama.byteCount
                cacheByte += bmp.byteCount
                val batas = 8L * 1024 * 1024
                val it = cache.entries.iterator()
                while (cacheByte > batas && it.hasNext()) {
                    val e = it.next()
                    if (e.key == kunci) break
                    cacheByte -= e.value.byteCount
                    try { e.value.recycle() } catch (ex: Exception) { /* abaikan */ }
                    it.remove()
                }
            }
        }

        override fun getCount(): Int = entries.size
        override fun getItem(position: Int): Any = entries[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(
            position: Int,
            convertView: View?,
            parent: ViewGroup?,
        ): View {
            val entry = entries[position]
            val sel = (convertView as? LinearLayout) ?: buatSelTekstur()
            val iv = sel.getChildAt(0) as ImageView
            val tvNama = sel.getChildAt(1) as TextView
            val tvSub = sel.getChildAt(2) as TextView
            tvNama.text = BussidViewer.namaTekstur(entry)
            tvSub.text = BussidViewer.subTekstur(entry)
            val kunci = entry.id.toString() + "@" + entry.data.dataOffset +
                ":" + (if (entry.isAlpha) "a" else "w")
            sel.tag = kunci
            iv.tag = kunci
            val cached = ambilCache(kunci)
            if (cached != null) {
                iv.setImageBitmap(cached)
                return sel
            }
            iv.setImageBitmap(null)
            iv.setBackgroundColor(0x22000000)
            if (entry.ktx?.isEtc1 == true) {
                try {
                    pool.submit {
                    val bmp = try {
                        val hasil = BussidEtc1.decodeThumbnail(
                            sesi.source, entry, 96,
                        )
                        if (hasil == null) {
                            null
                        } else {
                            val (w, h, piksel) = hasil
                            val argb = IntArray(piksel.size) { i ->
                                (0xFF shl 24) or piksel[i]
                            }
                            android.graphics.Bitmap.createBitmap(
                                argb, w, h,
                                android.graphics.Bitmap.Config.ARGB_8888,
                            )
                        }
                    } catch (e: Exception) {
                        null
                    }
                    if (bmp != null) {
                        simpanCache(kunci, bmp)
                        runOnUiThread {
                            if (iv.tag == kunci) iv.setImageBitmap(bmp)
                        }
                    }
                    }
                } catch (e: Exception) {
                    // Kolam sudah dimatikan (dialog ditutup)
                    // — sel cukup membiarkan ikon kosong.
                }
            }
            return sel
        }

        private fun buatSelTekstur(): LinearLayout {
            val sel = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(6), dp(6), dp(6), dp(6))
            }
            val iv = ImageView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(96),
                )
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            sel.addView(iv)
            val tvNama = TextView(this@MainActivity).apply {
                textSize = 12f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            sel.addView(tvNama)
            val tvSub = TextView(this@MainActivity).apply {
                textSize = 10f
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            sel.addView(tvSub)
            return sel
        }
    }

    /** Grid semua tekstur mod (warna + alpha), ketuk → pratinjau besar. */
    private fun tampilkanTeksturBussid(sesi: SesiBussid) {
        val model = sesi.parsed.model ?: return
        val entries = model.allTextures
        if (entries.isEmpty()) {
            RichDialog.show(
                activity = this,
                title = "Tekstur",
                message = "Mod ini tidak membawa tekstur.",
                positiveLabel = "Tutup",
            )
            return
        }
        val wadah = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(4))
        }
        val judul = TextView(this).apply {
            text = "Tekstur (${entries.size})"
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        wadah.addView(judul)
        val sub = TextView(this).apply {
            text = sesi.namaTampil + " — ketuk tekstur untuk pratinjau + ekspor"
            setPadding(0, dp(4), 0, dp(8))
        }
        wadah.addView(sub)
        val grid = android.widget.GridView(this).apply {
            numColumns = 3
            horizontalSpacing = dp(4)
            verticalSpacing = dp(4)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f,
            )
        }
        wadah.addView(grid)
        val adapter = BussidTextureAdapter(sesi, entries)
        grid.adapter = adapter
        val dialog = AlertDialog.Builder(this)
            .setView(wadah)
            .setNegativeButton("Tutup", null)
            .create()
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        grid.setOnItemClickListener { _, _, position, _ ->
            pratinjauTeksturBussid(sesi, entries[position])
        }
        dialog.setOnDismissListener { adapter.matikan() }
        dialog.show()
        try {
            UiStyle.styleDialogButtons(dialog)
        } catch (e: Exception) {
            // Gaya tombol gagal tidak fatal.
        }
    }

    /**
     * Pratinjau besar satu tekstur: dekode penuh di
     * thread latar (popup memuat terkunci), tampil di
     * ImageView MATRIX dengan cubit-zoom 1x–8x + geser +
     * ketuk-dua-kali untuk kembali pas (pola pratinjau
     * gambar PUBG push101). Tombol EKSPOR PNG / EKSPOR
     * KTX menulis hasil ke folder Bussid TOOL. Tekstur
     * bukan KTX/ETC1: catatan jujur + ekspor byte asli.
     */
    private fun pratinjauTeksturBussid(sesi: SesiBussid, entry: TextureEntry) {
        if (pratinjauBussidAktif) return
        val nama = BussidViewer.namaTekstur(entry)
        if (entry.ktx?.isEtc1 != true) {
            val alasan = if (entry.ktx == null) {
                "Tekstur ini bukan berkas KTX, jadi tidak ada pratinjau " +
                    "gambar di aplikasi. Byte aslinya tetap bisa diekspor."
            } else {
                "Tekstur ini KTX dengan format internal bukan ETC1, jadi " +
                    "tidak bisa didekode pratinjau di aplikasi. Byte " +
                    "aslinya tetap bisa diekspor."
            }
            RichDialog.show(
                activity = this,
                title = nama,
                message = alasan + "\n\n" + BussidViewer.subTekstur(entry),
                positiveLabel = "EKSPOR BYTE ASLI",
                onPositive = { eksporTeksturBussid(sesi, entry, png = false) },
                negativeLabel = "Tutup",
            )
            return
        }
        pratinjauBussidAktif = true
        val isiMuat = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        isiMuat.addView(
            android.widget.ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal,
            ).apply { isIndeterminate = true },
        )
        isiMuat.addView(TextView(this).apply { text = "Mendekode tekstur…" })
        val dialogMuat = AlertDialog.Builder(this)
            .setTitle(nama)
            .setView(isiMuat)
            .create()
        RichDialog.lock(dialogMuat)
        dialogMuat.show()
        Thread {
            val bmp = try {
                val piksel = BussidEtc1.decodeTexture(sesi.source, entry)
                val ktx = entry.ktx
                if (piksel == null || ktx == null) {
                    null
                } else {
                    val argb = IntArray(piksel.size) { i ->
                        (0xFF shl 24) or piksel[i]
                    }
                    android.graphics.Bitmap.createBitmap(
                        argb, ktx.pixelWidth, ktx.pixelHeight,
                        android.graphics.Bitmap.Config.ARGB_8888,
                    )
                }
            } catch (e: Exception) {
                null
            }
            runOnUiThread {
                try {
                    if (!isFinishing && dialogMuat.isShowing) dialogMuat.dismiss()
                } catch (e: Exception) { /* abaikan */ }
                if (bmp == null) {
                    pratinjauBussidAktif = false
                    toast("Tekstur tidak bisa didekode")
                    return@runOnUiThread
                }
                val imageView = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.MATRIX
                    setPadding(dp(8), dp(8), dp(8), dp(8))
                    minimumWidth =
                        (resources.displayMetrics.widthPixels * 0.8f).toInt()
                    minimumHeight = dp(240)
                    setImageBitmap(bmp)
                }
                pasangCubitZoomBussid(imageView, bmp)
                val ktxJudul = entry.ktx
                val dialog = AlertDialog.Builder(this)
                    .setTitle(
                        if (ktxJudul != null) {
                            "$nama — ${ktxJudul.pixelWidth}×${ktxJudul.pixelHeight}"
                        } else {
                            nama
                        },
                    )
                    .setView(imageView)
                    .setPositiveButton("EKSPOR PNG") { _, _ ->
                        eksporTeksturBussid(sesi, entry, png = true)
                    }
                    .setNeutralButton("EKSPOR KTX") { _, _ ->
                        eksporTeksturBussid(sesi, entry, png = false)
                    }
                    .setNegativeButton("Tutup", null)
                    .create()
                dialog.setCancelable(false)
                dialog.setCanceledOnTouchOutside(false)
                dialog.setOnDismissListener { pratinjauBussidAktif = false }
                dialog.show()
                try {
                    UiStyle.styleDialogButtons(dialog)
                } catch (e: Exception) {
                    // Gaya tombol gagal tidak fatal.
                }
            }
        }.start()
    }

    /**
     * Cubit-zoom pratinjau gambar (versi ringkas pola
     * PUBG push101): matriks pas-tampil sebagai dasar,
     * cubit 1x–8x terhadap titik fokus, seret menggeser
     * saat ter-zoom (tepi dijepit), ketuk dua kali
     * mengembalikan ke pas.
     */
    private fun pasangCubitZoomBussid(
        imageView: ImageView,
        bmp: android.graphics.Bitmap,
    ) {
        val matriks = android.graphics.Matrix()
        val matriksPas = android.graphics.Matrix()
        var skalaKini = 1f
        var sudahPas = false
        fun pasKanvas() {
            if (imageView.width == 0 || imageView.height == 0) return
            val dw = bmp.width.toFloat()
            val dh = bmp.height.toFloat()
            val vw = imageView.width.toFloat()
            val vh = imageView.height.toFloat()
            val s = minOf(vw / dw, vh / dh)
            matriksPas.reset()
            matriksPas.postScale(s, s)
            matriksPas.postTranslate((vw - dw * s) / 2f, (vh - dh * s) / 2f)
            matriks.set(matriksPas)
            skalaKini = 1f
            sudahPas = true
            imageView.imageMatrix = matriks
        }
        fun rapikanGeser() {
            if (imageView.width == 0) return
            val r = android.graphics.RectF(
                0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(),
            )
            matriks.mapRect(r)
            val vw = imageView.width.toFloat()
            val vh = imageView.height.toFloat()
            var dx = 0f
            var dy = 0f
            if (r.width() <= vw) dx = (vw - r.width()) / 2f - r.left
            else if (r.left > 0) dx = -r.left
            else if (r.right < vw) dx = vw - r.right
            if (r.height() <= vh) dy = (vh - r.height()) / 2f - r.top
            else if (r.top > 0) dy = -r.top
            else if (r.bottom < vh) dy = vh - r.bottom
            if (dx != 0f || dy != 0f) {
                matriks.postTranslate(dx, dy)
                imageView.imageMatrix = matriks
            }
        }
        val detektorSkala = android.view.ScaleGestureDetector(
            this,
            object : android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(
                    detector: android.view.ScaleGestureDetector,
                ): Boolean {
                    if (!sudahPas) pasKanvas()
                    val target = (skalaKini * detector.scaleFactor)
                        .coerceIn(1f, 8f)
                    val faktor = target / skalaKini
                    if (faktor != 1f) {
                        matriks.postScale(
                            faktor, faktor, detector.focusX, detector.focusY,
                        )
                        skalaKini = target
                        rapikanGeser()
                        imageView.imageMatrix = matriks
                    }
                    return true
                }
            },
        )
        val detektorGerak = android.view.GestureDetector(
            this,
            object : android.view.GestureDetector.SimpleOnGestureListener() {
                override fun onScroll(
                    e1: android.view.MotionEvent?,
                    e2: android.view.MotionEvent,
                    distanceX: Float,
                    distanceY: Float,
                ): Boolean {
                    if (skalaKini > 1f) {
                        matriks.postTranslate(-distanceX, -distanceY)
                        rapikanGeser()
                        imageView.imageMatrix = matriks
                    }
                    return true
                }

                override fun onDoubleTap(
                    e: android.view.MotionEvent,
                ): Boolean {
                    pasKanvas()
                    return true
                }
            },
        )
        imageView.setOnTouchListener { v, event ->
            if (!sudahPas) pasKanvas()
            detektorSkala.onTouchEvent(event)
            detektorGerak.onTouchEvent(event)
            v.performClick()
            true
        }
        // Pas awal sesudah ImageView terukur di dialog.
        imageView.post { pasKanvas() }
    }

    /**
     * Ekspor satu tekstur: PNG (hasil dekode ETC1) atau
     * byte asli (KTX) ke Bussid TOOL/<stem>/textures/.
     * Berjalan di thread latar; hasil dilaporkan toast +
     * dialog lokasi dengan BUKA FOLDER (pola ekstrak
     * PUBG). Berkas mod tidak disentuh.
     */
    private fun eksporTeksturBussid(
        sesi: SesiBussid,
        entry: TextureEntry,
        png: Boolean,
    ) {
        Thread {
            var tujuan: File? = null
            var gagal: String? = null
            try {
                val folder = File(
                    BussidViewer.folderKeluaranMod(sesi.namaTampil), "textures",
                )
                folder.mkdirs()
                val dasar = BussidViewer.namaBerkasAman(
                    entry.name, "tekstur_" + entry.id +
                        (if (entry.isAlpha) "_alpha" else ""),
                )
                if (png) {
                    val piksel = BussidEtc1.decodeTexture(sesi.source, entry)
                    val ktx = entry.ktx
                    if (piksel == null || ktx == null) {
                        gagal = "Tekstur tidak bisa didekode untuk PNG."
                    } else {
                        val argb = IntArray(piksel.size) { i ->
                            (0xFF shl 24) or piksel[i]
                        }
                        val bmp = android.graphics.Bitmap.createBitmap(
                            argb, ktx.pixelWidth, ktx.pixelHeight,
                            android.graphics.Bitmap.Config.ARGB_8888,
                        )
                        val f = File(folder, "$dasar.png")
                        java.io.FileOutputStream(f).use { out ->
                            bmp.compress(
                                android.graphics.Bitmap.CompressFormat.PNG,
                                100, out,
                            )
                        }
                        bmp.recycle()
                        tujuan = f
                    }
                } else {
                    val byte = entry.readBytes(sesi.source)
                    val ekst = if (entry.ktx != null) "ktx" else "bin"
                    val f = File(folder, "$dasar.$ekst")
                    f.writeBytes(byte)
                    tujuan = f
                }
            } catch (e: Exception) {
                gagal = e.message ?: "penyebab tidak diketahui"
            }
            val t = tujuan
            val g = gagal
            runOnUiThread {
                if (t != null) {
                    RichDialog.show(
                        activity = this,
                        title = "Ekspor selesai",
                        message = "Tersimpan: ${t.absolutePath}",
                        positiveLabel = "BUKA FOLDER",
                        onPositive = { bukaFolderEkstrak(t.parentFile ?: t) },
                        negativeLabel = "Tutup",
                    )
                } else {
                    toast("Ekspor tekstur gagal: $g")
                }
            }
        }.start()
    }

    // --- Mesh --------------------------------------------------

    /** Daftar mesh satu mod; ketuk baris → rincian + ekspor OBJ. */
    private fun tampilkanMeshBussid(sesi: SesiBussid) {
        val model = sesi.parsed.model ?: return
        if (model.meshes.isEmpty()) {
            RichDialog.show(
                activity = this,
                title = "Mesh",
                message = "Mod ini tidak membawa mesh.",
                positiveLabel = "Tutup",
            )
            return
        }
        val rows = model.meshes.map { m ->
            DialogRow("Mesh ${m.id}", BussidViewer.subMesh(m))
        }
        showBussidListDialog(
            "Mesh (${model.meshes.size})",
            sesi.namaTampil,
            rows,
            scrollKey = "bussid:mesh",
            onPick = { which ->
                val m = model.meshes.getOrNull(which) ?: return@showBussidListDialog
                tampilkanRincianMeshBussid(sesi, m)
            },
        )
    }

    /**
     * Rincian satu mesh: hitungan + kotak batas (dihitung
     * on-demand di thread latar dari array verteks) dan
     * tombol EKSPOR OBJ.
     */
    private fun tampilkanRincianMeshBussid(sesi: SesiBussid, mesh: MeshEntry) {
        Thread {
            val bb = try {
                mesh.boundingBox(sesi.source)
            } catch (e: Exception) {
                null
            }
            runOnUiThread {
                val sb = StringBuilder()
                sb.append(BussidViewer.subMesh(mesh)).append('\n')
                if (bb != null) {
                    sb.append("Kotak batas minimum: ")
                        .append(BussidViewer.fmtVec3(bb.first)).append('\n')
                    sb.append("Kotak batas maksimum: ")
                        .append(BussidViewer.fmtVec3(bb.second))
                } else {
                    sb.append("Kotak batas: tidak tersedia (mesh tanpa verteks)")
                }
                RichDialog.show(
                    activity = this,
                    title = "Mesh ${mesh.id}",
                    message = sb.toString(),
                    positiveLabel = "EKSPOR OBJ",
                    onPositive = { eksporMeshBussid(sesi, mesh) },
                    negativeLabel = "Tutup",
                )
            }
        }.start()
    }

    /** Ekspor satu mesh ke Bussid TOOL/<stem>/meshes/mesh_<id>.obj. */
    private fun eksporMeshBussid(sesi: SesiBussid, mesh: MeshEntry) {
        Thread {
            var tujuan: File? = null
            var gagal: String? = null
            try {
                val folder = File(
                    BussidViewer.folderKeluaranMod(sesi.namaTampil), "meshes",
                )
                folder.mkdirs()
                val f = File(folder, "mesh_${mesh.id}.obj")
                java.io.BufferedWriter(java.io.FileWriter(f)).use { w ->
                    BussidObj.writeMesh(sesi.source, mesh, w)
                }
                tujuan = f
            } catch (e: Exception) {
                gagal = e.message ?: "penyebab tidak diketahui"
            }
            val t = tujuan
            val g = gagal
            runOnUiThread {
                if (t != null) {
                    RichDialog.show(
                        activity = this,
                        title = "Ekspor selesai",
                        message = "Tersimpan: ${t.absolutePath}",
                        positiveLabel = "BUKA FOLDER",
                        onPositive = { bukaFolderEkstrak(t.parentFile ?: t) },
                        negativeLabel = "Tutup",
                    )
                } else {
                    toast("Ekspor OBJ gagal: $g")
                }
            }
        }.start()
    }

    /**
     * Ekspor semua mesh ke OBJ (satu berkas per mesh):
     * popup progres terkunci dengan bilah tertentu dari
     * hitungan mesh NYATA, tombol BATALKAN yang
     * benar-benar menghentikan pekerja di antara mesh,
     * dan TUTUP + BUKA FOLDER yang aktif sesudah selesai
     * — pola dialog ekstrak penampil PUBG. Satu-satuan:
     * ketuk berulang saat ekspor berjalan diabaikan.
     */
    private fun eksporSemuaObjBussid(sesi: SesiBussid) {
        val model = sesi.parsed.model ?: return
        if (eksporBussidAktif) return
        if (model.meshes.isEmpty()) {
            toast("Mod ini tidak membawa mesh")
            return
        }
        eksporBussidAktif = true
        val meshes = model.meshes
        val isi = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(8))
        }
        val bar = android.widget.ProgressBar(
            this, null, android.R.attr.progressBarStyleHorizontal,
        ).apply {
            isIndeterminate = false
            progress = 0
        }
        bar.max = meshes.size
        isi.addView(bar)
        val tvTahap = TextView(this).apply { text = "Mengekspor OBJ…" }
        isi.addView(tvTahap)
        val tvHitung = TextView(this).apply {
            text = "0/${meshes.size} mesh"
        }
        isi.addView(tvHitung)
        val btnBatal = Button(this).apply {
            text = "BATALKAN"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(12) }
        }
        isi.addView(btnBatal)
        val btnTutup = Button(this).apply {
            text = "TUTUP"
            isEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) }
        }
        isi.addView(btnTutup)
        val btnFolder = Button(this).apply {
            text = "BUKA FOLDER"
            isEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) }
        }
        isi.addView(btnFolder)
        val dialog = AlertDialog.Builder(this)
            .setTitle("Ekspor Semua OBJ — ${sesi.namaTampil}")
            .setView(isi)
            .create()
        RichDialog.lock(dialog)
        dialog.setOnDismissListener { eksporBussidAktif = false }
        dialog.show()
        try {
            UiStyle.styleDialogButtons(dialog)
        } catch (e: Exception) {
            // Dialog ini tombolnya di isi, bukan tombol
            // dialog — gaya bersama tidak wajib di sini.
        }
        val benderaBatal = java.util.concurrent.atomic.AtomicBoolean(false)
        btnBatal.setOnClickListener {
            benderaBatal.set(true)
            btnBatal.isEnabled = false
            tvTahap.text = "Membatalkan…"
        }
        var folderHasil: File? = null
        btnTutup.setOnClickListener {
            if (!isFinishing && dialog.isShowing) dialog.dismiss()
        }
        btnFolder.setOnClickListener {
            val f = folderHasil
            if (f != null) bukaFolderEkstrak(f)
        }
        Thread {
            val folder = File(
                BussidViewer.folderKeluaranMod(sesi.namaTampil), "meshes",
            )
            var sukses = 0
            var gagal = 0
            var dibatalkan = false
            try {
                folder.mkdirs()
                for ((i, mesh) in meshes.withIndex()) {
                    if (benderaBatal.get()) {
                        dibatalkan = true
                        break
                    }
                    try {
                        val f = File(folder, "mesh_${mesh.id}.obj")
                        java.io.BufferedWriter(java.io.FileWriter(f)).use { w ->
                            BussidObj.writeMesh(sesi.source, mesh, w)
                        }
                        sukses++
                    } catch (e: Exception) {
                        gagal++
                    }
                    val selesai = i + 1
                    runOnUiThread {
                        bar.progress = selesai
                        tvHitung.text = "$selesai/${meshes.size} mesh"
                    }
                }
            } catch (e: Exception) {
                gagal++
            }
            folderHasil = folder
            val ringkasan = when {
                dibatalkan ->
                    "Ekspor dibatalkan: $sukses dari ${meshes.size} mesh " +
                        "tersimpan di ${folder.absolutePath}"
                gagal > 0 ->
                    "Ekspor selesai: $sukses berhasil, $gagal gagal. " +
                        "Folder: ${folder.absolutePath}"
                else ->
                    "Ekspor selesai: $sukses mesh tersimpan di " +
                        folder.absolutePath
            }
            runOnUiThread {
                tvTahap.text = ringkasan
                btnBatal.isEnabled = false
                btnTutup.isEnabled = true
                btnFolder.isEnabled = true
            }
        }.start()
    }

    // --- Hierarki ----------------------------------------------

    /** Pohon gameObject sebagai teks indentasi (dirender di thread latar). */
    private fun tampilkanHierarkiBussid(sesi: SesiBussid) {
        val model = sesi.parsed.model ?: return
        Thread {
            val (baris, terpotong) = BussidViewer.ratakanHierarki(
                model.gameObjectRoots,
            )
            runOnUiThread {
                val teks = baris.joinToString("\n") +
                    if (terpotong) {
                        "\n… (tampilan dibatasi " +
                            "${BussidViewer.BATAS_RENDER} baris pertama)"
                    } else {
                        ""
                    }
                RichDialog.show(
                    activity = this,
                    title = "Hierarki GameObject",
                    message = teks,
                    positiveLabel = "Tutup",
                    textSelectable = true,
                    pinchZoomText = true,
                )
            }
        }.start()
    }

    // --- Perutean BUKA FILE SAVE --------------------------------

    /**
     * Coba arahkan berkas pilihan BUKA FILE SAVE ke
     * penampil BUSSID (push103). Mengembalikan true bila
     * berkas SUDAH ditangani di sini (penampil dibuka,
     * atau dialog galat jujur ditampilkan); false = bukan
     * mod — pemanggil melanjutkan rute pak lalu alur buka
     * lama yang tidak berubah.
     *
     * Pengenalan dari ISI, bukan ekstensi saja: kepala
     * 17 byte dibaca lewat fd dokumen dan diperiksa
     * dengan BussidViewer.sniffKepalaNrbf (record
     * SerializationHeader NRBF). Kepala cocok → berkas
     * disalin ke cache di bawah popup memuat, lalu
     * divalidasi sesungguhnya dengan
     * BussidModFile.parseHeaders (akar stream 1 wajib
     * ModFile+Header) sebelum penampil dibuka. Nama
     *.bussidmod dengan isi yang tidak lolos validasi
     * menerima pesan jujur "bukan berkas.bussidmod yang
     * dikenal" (bukan dinding tidak-dikenal umum). Kepala
     * bukan NRBF + nama bukan.bussidmod → false seketika,
     * tanpa biaya untuk format lain. Deteksi format save
     * di openSaveBytes tidak berubah urutannya — rute ini
     * berjalan sebelum pembacaan byte alur lama, persis
     * seperti rute pak, dan hanya mengklaim berkas yang
     * terbukti mod.
     * Berjalan di thread latar (dipanggil dari openSave).
     */
    private fun cobaRuteBussidDariPemilih(uri: Uri, nama: String): Boolean {
        val namaMod = BussidViewer.adalahNamaMod(nama)
        var kepala: ByteArray? = null
        var ukuran = -1L
        var pfd: android.os.ParcelFileDescriptor? = null
        try {
            pfd = contentResolver.openFileDescriptor(uri, "r")
            if (pfd != null) {
                ukuran = android.system.Os.fstat(pfd.fileDescriptor).st_size
                val buf = ByteArray(17)
                var terbaca = 0
                while (terbaca < 17) {
                    val n = android.system.Os.read(
                        pfd.fileDescriptor, buf, terbaca, 17 - terbaca,
                    )
                    if (n <= 0) break
                    terbaca += n
                }
                if (terbaca == 17) kepala = buf
            }
        } catch (e: Exception) {
            kepala = null
        } finally {
            try { pfd?.close() } catch (e: Exception) { /* abaikan */ }
        }
        val nrbf = kepala?.let { BussidViewer.sniffKepalaNrbf(it) } == true
        if (!nrbf) {
            if (namaMod && kepala != null) {
                runOnUiThread {
                    RichDialog.show(
                        activity = this,
                        title = nama,
                        message = "Berkas ini bernama .bussidmod tetapi " +
                            "isinya bukan berkas mod BUSS" + "ID yang " +
                            "dikenal (kepala berkas bukan format mod).",
                        positiveLabel = "Tutup",
                    )
                }
                return true
            }
            // Tanpa fd / kepala tak terbaca: hanya nama
            //.bussidmod yang memberi dasar mencoba jalur
            // salinan; selain itu alur lama.
            if (!namaMod) return false
            if (ukuran < 0) ukuran = queryUkuranDokumen(uri) ?: -1L
        }
        return ruteSalinanBussidPemilih(uri, nama, ukuran, namaMod)
    }

    /**
     * Jalur salinan untuk mod dari pemilih (pola
     * ruteSalinanUriPemilih penampil PUBG): salin aliran
     * Uri ke cache di bawah popup memuat terkunci,
     * validasi salinan dengan parseHeaders, lalu buka
     * penampil dari salinan. Validasi gagal + nama bukan
     *.bussidmod → false (alur lama berjalan); validasi
     * gagal + nama.bussidmod → dialog jujur.
     * Berjalan di thread latar.
     */
    private fun ruteSalinanBussidPemilih(
        uri: Uri,
        nama: String,
        ukuran: Long,
        namaMod: Boolean,
    ): Boolean {
        if (ukuran > PubgPak.BATAS_SALIN_ROOT) {
            val pesan = "Berkas tidak bisa dibuka langsung oleh proses " +
                "aplikasi. Jalur salinan cache dibatasi " +
                PubgPak.formatSize(PubgPak.BATAS_SALIN_ROOT) +
                " per berkas; berkas ini " +
                PubgPak.formatSize(ukuran) + "."
            runOnUiThread {
                RichDialog.show(
                    activity = this,
                    title = nama,
                    message = pesan,
                    positiveLabel = "Tutup",
                )
            }
            return true
        }
        var dialogSalin: AlertDialog? = null
        var barSalin: android.widget.ProgressBar? = null
        var tvHitungSalin: TextView? = null
        val siap = java.util.concurrent.CountDownLatch(1)
        runOnUiThread {
            val isi = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(16), dp(20), dp(8))
            }
            val bar = android.widget.ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal,
            ).apply {
                isIndeterminate = ukuran <= 0
            }
            if (ukuran > 0) bar.max = 100
            isi.addView(bar)
            val tvTahap = TextView(this).apply {
                text = "Menyalin berkas mod ke cache…"
            }
            isi.addView(tvTahap)
            val tvHitung = TextView(this).apply { text = "" }
            isi.addView(tvHitung)
            val dialog = AlertDialog.Builder(this)
                .setTitle("Membuka — $nama")
                .setView(isi)
                .create()
            RichDialog.lock(dialog)
            dialogSalin = dialog
            barSalin = bar
            tvHitungSalin = tvHitung
            dialog.show()
            siap.countDown()
        }
        try {
            siap.await(10, java.util.concurrent.TimeUnit.SECONDS)
        } catch (e: Exception) {
            // Popup gagal tampil — penyalinan tetap jalan.
        }
        fun tutupPopupSalin() {
            val d = dialogSalin ?: return
            if (!isFinishing && d.isShowing) d.dismiss()
        }
        var pesanGagal: String? = null
        val mtime = queryMtimeDokumen(uri)
        val salinan = pastikanSalinanUri(
            uri, uri.toString(), ukuran, mtime,
            catatGagal = { pesanGagal = it },
            lapor = { tersalin, total ->
                runOnUiThread {
                    if (total > 0) {
                        val persen = (tersalin * 100 / total).toInt()
                        barSalin?.progress = persen
                        tvHitungSalin?.text =
                            "${PubgPak.formatSize(tersalin)} dari " +
                            "${PubgPak.formatSize(total)} ($persen%)"
                    } else {
                        tvHitungSalin?.text =
                            PubgPak.formatSize(tersalin) + " tersalin"
                    }
                }
            },
        )
        if (salinan == null) {
            val pesan = pesanGagal ?: "Penyalinan berkas gagal."
            runOnUiThread {
                tutupPopupSalin()
                RichDialog.show(
                    activity = this,
                    title = nama,
                    message = pesan,
                    positiveLabel = "Tutup",
                )
            }
            return true
        }
        // Validasi isi salinan (gerbang sesungguhnya):
        // akar stream 1 wajib ModFile+Header.
        var sah = false
        var srcUji: FileSource? = null
        try {
            srcUji = FileSource(salinan)
            BussidModFile.parseHeaders(srcUji)
            sah = true
        } catch (e: Exception) {
            sah = false
        } finally {
            try { srcUji?.close() } catch (e: Exception) { /* abaikan */ }
        }
        if (!sah) {
            try { salinan.delete() } catch (e: Exception) { /* abaikan */ }
            runOnUiThread { tutupPopupSalin() }
            if (namaMod) {
                runOnUiThread {
                    RichDialog.show(
                        activity = this,
                        title = nama,
                        message = "Berkas ini bernama .bussidmod tetapi " +
                            "isinya tidak terurai sebagai mod BUSS" +
                            "ID yang dikenal.",
                        positiveLabel = "Tutup",
                    )
                }
                return true
            }
            return false
        }
        runOnUiThread {
            tutupPopupSalin()
            bukaPenampilBussid(salinan, "Pemilih berkas", nama)
        }
        return true
    }


    // ===== Update dalam aplikasi =====
    // Sumber info update = berkas Gist terenkripsi
    // (UpdateChecker, push84/push85 — menggantikan
    // skema redirect server lama yang tidak pernah
    // aktif). Bila versionCode di sumber lebih besar
    // terpasang, tawarkan unduh APK + pasang langsung
    // dari aplikasi. Cek otomatis senyap sekali per
    // proses; cek manual lewat tombol Cek Update atau
    // aksi "Cek Update" di layar Changelog.

    private var updateCheckedThisProcess = false

    private fun checkUpdate(manual: Boolean) {
        if (manual) toast("Mengecek update...")
        Thread {
            val info = UpdateChecker.fetch()
            // push96: cek pakai-ulang — berkas target yang
            // sudah terunduh dari cek sebelumnya (dan
            // sha256-nya cocok) tidak diunduh ulang.
            // Hash dihitung di thread latar ini, bukan UI.
            var reuseFile: File? = null
            if (info != null) {
                val stored = storedUpdateFor(info)
                val storedList = ArrayList<UpdateFiles.Stored>()
                if (stored != null) storedList.add(stored)
                val reuseName = UpdateFiles.reusableName(info, storedList)
                if (reuseName != null) {
                    reuseFile = File(cacheDir, reuseName)
                }
            }
            runOnUiThread {
                val pInfo = packageManager.getPackageInfo(packageName, 0)
                val currentName = pInfo.versionName ?: "0"
                val currentCode = if (Build.VERSION.SDK_INT >= 28) {
                    pInfo.longVersionCode.toInt()
                } else {
                    @Suppress("DEPRECATION") pInfo.versionCode
                }
                when {
                    info == null -> if (manual) toast("Gagal mengecek update — periksa koneksi internet")
                    info.versionCode > currentCode -> showUpdateDialog(
                        info, reuseFile,
                    )
                    manual -> toast("Sudah versi terbaru (v$currentName)")
                }
            }
        }.start()
    }

    /** Berkas update tersimpan untuk versi [info] + sha256 isinya (null bila tak ada). */
    private fun storedUpdateFor(info: UpdateChecker.Info): UpdateFiles.Stored? {
        val f = File(cacheDir, UpdateFiles.fileNameFor(info.versionCode))
        if (!f.isFile) return null
        val sha = try {
            sha256Hex(f)
        } catch (e: Exception) {
            null
        }
        return UpdateFiles.Stored(f.name, info.versionCode, sha)
    }

    /** sha256 heksadesimal (huruf kecil) isi berkas. */
    private fun sha256Hex(f: File): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Bersihkan berkas update basi di cacheDir (push96):
     * berkas berversi <= versi terpasang + nama lama
     * "update.apk" dihapus — inilah penghapusan otomatis
     * sesudah pemasangan berhasil (pemasangan berjalan
     * di installer sistem di luar proses; pada start
     * berikutnya versionCode terpasang sudah >= berkas
     * unduhan, jadi berkasnya dibersihkan di sini).
     * Berjalan di thread latar; kegagalan diam (berkas
     * akan dicoba lagi start berikutnya).
     */
    private fun cleanupStaleUpdateFiles() {
        Thread {
            try {
                val pInfo = packageManager.getPackageInfo(packageName, 0)
                val currentCode = if (Build.VERSION.SDK_INT >= 28) {
                    pInfo.longVersionCode.toInt()
                } else {
                    @Suppress("DEPRECATION") pInfo.versionCode
                }
                val names = cacheDir.list()?.toList() ?: emptyList()
                for (name in UpdateFiles.cleanupCandidates(names, currentCode)) {
                    try {
                        File(cacheDir, name).delete()
                    } catch (e: Exception) {
                        // Abaikan; dicoba lagi start berikutnya.
                    }
                }
            } catch (e: Exception) {
                // Pembersihan tidak boleh mengganggu start.
            }
        }.start()
    }

    private fun showUpdateDialog(
        info: UpdateChecker.Info,
        reuseFile: File? = null,
    ) {
        val message = StringBuilder("Versi baru tersedia: v${info.versionName}")
        if (info.notes.isNotEmpty()) message.append("\n\n").append(info.notes)
        if (reuseFile != null) {
            message.append(
                "\n\nAPK versi ini SUDAH terunduh di perangkat dan sha256-nya " +
                    "cocok dengan sumber update — tidak perlu mengunduh ulang."
            )
        } else {
            message.append("\n\nUnduh dan pasang sekarang?")
        }
        RichDialog.show(
            activity = this,
            title = "Update Save Data Editor",
            message = message.toString(),
            positiveLabel = if (reuseFile != null) "Pasang" else "Unduh & Pasang",
            onPositive = {
                if (reuseFile != null) {
                    installDownloadedApk(reuseFile)
                } else {
                    downloadAndInstall(info)
                }
            },
            negativeLabel = "Nanti",
        )
    }

    /** Buka installer sistem untuk APK yang sudah ada di cacheDir. */
    private fun installDownloadedApk(apkFile: File) {
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            toast("Izinkan dulu pemasangan dari aplikasi ini, lalu ketuk Update lagi")
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:$packageName"),
                )
            )
            return
        }
        val uri = FileProvider.getUriForFile(
            this, "$packageName.fileprovider", apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_ACTIVITY_NEW_TASK
            )
        startActivity(intent)
    }

    private fun downloadAndInstall(info: UpdateChecker.Info) {
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            toast("Izinkan dulu pemasangan dari aplikasi ini, lalu ketuk Update lagi")
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:$packageName"),
                )
            )
            return
        }
        val progress = ProgressDialog(this)
        progress.setMessage("Mengunduh v${info.versionName}...")
        progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL)
        progress.max = 100
        progress.setCancelable(false)
        progress.show()
        Thread {
            var ok = false
            // push96: nama berkas berversi — unduhan versi
            // lain tidak tertimpa dan bisa dipakai ulang
            // oleh cek berikutnya. Sisa berkas versi yang
            // sama dari unduhan gagal/korup sebelumnya
            // dibuang dulu supaya tidak tercampur.
            val apkFile = File(
                cacheDir, UpdateFiles.fileNameFor(info.versionCode),
            )
            try {
                if (apkFile.exists()) apkFile.delete()
            } catch (e: Exception) {
                // Abaikan; penulisan ulang menimpanya juga.
            }
            try {
                val conn = URL(info.apkUrl).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.instanceFollowRedirects = true
                if (conn.responseCode == 200) {
                    val total = conn.contentLength
                    conn.inputStream.use { input ->
                        apkFile.outputStream().use { output ->
                            val buf = ByteArray(64 * 1024)
                            var done = 0L
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                output.write(buf, 0, n)
                                done += n
                                if (total > 0) {
                                    val pct = (done * 100 / total).toInt()
                                    runOnUiThread { progress.progress = pct }
                                }
                            }
                        }
                    }
                    ok = apkFile.length() > 0
                }
            } catch (e: Exception) {
                ok = false
            }
            // Verifikasi SHA-256 hasil unduhan BILA
            // sumber menyertakan kunci sha256 (opsional)
            // — beda berarti file rusak/tertukar, jangan
            // dipasang. Tanpa kunci, unduhan diterima apa
            // adanya (konsekuensi format).
            var shaMismatch = false
            val expectedSha = info.sha256
            if (ok && expectedSha != null) {
                val digest = java.security.MessageDigest.getInstance("SHA-256")
                apkFile.inputStream().use { input ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        digest.update(buf, 0, n)
                    }
                }
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (actual != expectedSha) {
                    ok = false
                    shaMismatch = true
                }
            }
            runOnUiThread {
                progress.dismiss()
                if (!ok) {
                    toast(
                        if (shaMismatch) {
                            "Unduh update gagal / verifikasi SHA tidak cocok — dibatalkan"
                        } else {
                            "Unduh update gagal — dibatalkan"
                        }
                    )
                    return@runOnUiThread
                }
                installDownloadedApk(apkFile)
            }
        }.start()
    }

    // ===== Resume folder terakhir =====
    // Folder save terakhir yang dijelajahi (game + path)
    // dicatat; saat aplikasi dibuka lagi, penjelajah folder
    // langsung kembali ke folder itu supaya user bisa cepat
    // memilih slot save lain dari game yang sama
    // (permintaan user — BUKAN membuka file terakhirnya).

    private fun saveFolderResume(gameName: String, dirPath: String) {
        getSharedPreferences("resume", MODE_PRIVATE).edit()
            .putString("game", gameName)
            .putString("dir", dirPath)
            .apply()
    }

    private fun clearFolderResume() {
        getSharedPreferences("resume", MODE_PRIVATE).edit().clear().apply()
    }

    private fun resumeLastFolder() {
        if (SaveStore.file != null) return
        val prefs = getSharedPreferences("resume", MODE_PRIVATE)
        val gameName = prefs.getString("game", null) ?: return
        val dir = prefs.getString("dir", null) ?: return
        val game = GamePaths.GAMES.firstOrNull { it.name == gameName }
        if (game == null) {
            clearFolderResume()
            return
        }
        browseRootFolder(game, dir, rootLevel = dir == game.path, quiet = true)
    }

    /** Decrypt semua: parse ulang dari byte asli, lalu tampilkan ringkasan. */
    private fun decryptAll() {
        val bytes = SaveStore.originalBytes
        val file = SaveStore.file
        if (bytes == null || file == null) {
            toast("Buka file dulu")
            return
        }
        // Cek awal di UI thread untuk dua format yang butuh
        // data kunci pendamping (dulu dicek di tengah hitungan).
        if (file.isSniper && SaveStore.sniper == null) {
            toast("Data Sniper hilang — buka ulang file")
            return
        }
        if (file.isCriminalCase && SaveStore.criminalCase == null) {
            toast("Data kunci Criminal Case hilang — buka ulang file")
            return
        }
        // Parse + decrypt ulang berjalan di thread latar
        // (v1.23.0): dulu seluruhnya di UI thread — untuk file
        // besar layar membeku sampai selesai. Hasilnya
        // digabungkan + ditampilkan kembali di UI thread.
        Thread {
            try {
            // Parse ulang dari byte asli supaya status dihitung dari nol.
            // Entri yang sudah diedit dipertahankan apa adanya (tidak ditimpa).
            val freshOrNull = if (file.isSniper) {
                SaveStore.sniper?.let { dec ->
                    SniperCrypto.decrypt(bytes, dec.guid)?.let { SaveFile.parseSniper(file.fileName, it) }
                }
            } else if (file.isCitampi) {
                CitampiCrypto.decrypt(bytes)?.let { SaveFile.parseCitampi(file.fileName, it) }
            } else if (file.isToe3) {
                Toe3Prefs.parse(String(bytes, Charsets.UTF_8))
                    ?.let { SaveFile.parseToe3(file.fileName, it) }
            } else if (file.isGame2048) {
                Toe3Prefs.parse(String(bytes, Charsets.UTF_8))
                    ?.let { SaveFile.parseGame2048(file.fileName, it) }
            } else if (file.isEc2) {
                Toe3Prefs.parse(String(bytes, Charsets.UTF_8))
                    ?.let { Ec2Save.parse(it) }
                    ?.let { SaveFile.parseEc2(file.fileName, it) }
            } else if (file.isEc2Journal) {
                Ec2Journal.parse(String(bytes, Charsets.UTF_8))
                    ?.let { SaveFile.parseEc2Journal(file.fileName, it) }
            } else if (file.isPou) {
                PouSave.parse(String(bytes, Charsets.UTF_8))
                    ?.let { SaveFile.parsePou(file.fileName, it) }
            } else if (file.isServisJaya) {
                ServisJayaCrypto.decrypt(bytes)
                    ?.let { SaveFile.parseServisJaya(file.fileName, it) }
            } else if (file.isPcSimulator) {
                PcSimulatorCrypto.decrypt(bytes)
                    ?.let { SaveFile.parsePcSimulator(file.fileName, it) }
            } else if (file.isGtaSa) {
                GtaSaSave.parse(bytes)
                    ?.let { SaveFile.parseGtaSa(file.fileName, it) }
            } else if (file.isHybridAnimals) {
                HybridAnimalsSave.parse(bytes)
                    ?.let { SaveFile.parseHybrid(file.fileName, it) }
            } else if (file.isCriminalCase) {
                SaveStore.criminalCase?.let { km ->
                    CriminalCaseCrypto.decrypt(bytes, km)
                        ?.let { SaveFile.parseCriminalCase(file.fileName, it) }
                }
            } else if (file.isSimCity) {
                SimCitySave.parse(bytes)
                    ?.let { SaveFile.parseSimCity(file.fileName, it) }
            } else if (file.isSimCityPb) {
                SimCityPb.parse(bytes)
                    ?.let { SaveFile.parseSimCityPb(file.fileName, it) }
            } else if (file.isSimCityIds) {
                SaveFile.parseSimCityIds(file.fileName, String(bytes, Charsets.US_ASCII))
            } else if (file.isHappyMall) {
                HappyMallSave.parse(bytes)
                    ?.let { SaveFile.parseHappyMall(file.fileName, it) }
            } else if (file.isHappyMallAcct) {
                SaveFile.parseHappyMallAcct(file.fileName, bytes)
            } else if (file.isDml) {
                DmlSave.parse(bytes)
                    ?.let { SaveFile.parseDml(file.fileName, it) }
            } else if (file.isHomescapes) {
                HomescapesSave.parse(bytes)
                    ?.let { SaveFile.parseHomescapes(file.fileName, it) }
            } else if (file.isHomescapesTracking) {
                HomescapesFiles.parseTracking(file.fileName, bytes)
                    ?.let { SaveFile.parseHomescapesTracking(file.fileName, it) }
            } else if (file.isHomescapesPlxe) {
                HomescapesFiles.parsePlxe(file.fileName, bytes)
                    ?.let { SaveFile.parseHomescapesPlxe(file.fileName, it) }
            } else if (file.isWarungLife) {
                SaveFile.parseWarungLife(file.fileName, String(bytes, Charsets.UTF_8))
            } else if (file.isBusCo) {
                SaveFile.parseBusCo(file.fileName, String(bytes, Charsets.UTF_8))
            } else if (file.isCooking) {
                SaveFile.parseCooking(file.fileName, bytes)
            } else if (file.isOrangSusah) {
                SaveFile.parseOrangSusah(file.fileName, bytes)
            } else if (file.isPvz2) {
                SaveFile.parsePvz2(file.fileName, bytes)
            } else if (file.isPvz2Cdn) {
                SaveFile.parsePvz2Cdn(file.fileName, bytes)
            } else if (file.isI3d) {
                I3dSave.parse(bytes)
                    ?.let { SaveFile.parseI3d(file.fileName, it) }
            } else if (file.isOtr) {
                OtrSave.parse(bytes)
                    ?.let { SaveFile.parseOtr(file.fileName, it) }
            } else if (file.isHcr2) {
                Hcr2Save.parse(bytes)
                    ?.let { SaveFile.parseHcr2(file.fileName, it) }
            } else if (file.isSubway) {
                SubwaySave.parse(file.fileName, bytes)
                    ?.let { SaveFile.parseSubway(file.fileName, it) }
            } else {
                SaveFile.parse(file.fileName, bytes, file.keyName)
            }
            if (freshOrNull == null) {
                runOnUiThread { toast("Decrypt semua gagal — file asli tidak bisa dibuka lagi") }
                return@Thread
            }
            val fresh = freshOrNull
            val mergedFresh = fresh.entries.mapIndexed { i, freshEntry ->
                val old = file.entries.getOrNull(i)
                if (old != null && old.isDirty) old else freshEntry
            }
            // SimCity: entri item yang BARU ditambahkan lewat
            // pemilih (belum ada di file asli) tidak boleh hilang
            // saat parse ulang — susulkan di akhir daftar.
            val merged = if (file.isSimCity) {
                val freshKeys = fresh.entries.map { it.key }.toHashSet()
                mergedFresh + file.entries.filter {
                    it.key.startsWith("scItem/") && it.key !in freshKeys
                }
            } else {
                mergedFresh
            }
            val mergedFile = SaveFile(
                file.fileName, file.keyName, merged, file.isJsonObject,
                file.isCitampi, file.isSniper, file.sniperVersion, file.isPocong,
                file.toe3Doc, file.game2048Doc, isServisJaya = file.isServisJaya,
                isPcSimulator = file.isPcSimulator, pcContentStart = file.pcContentStart,
                gtaSaDoc = file.gtaSaDoc, hybridDoc = file.hybridDoc,
                hybridOps = file.hybridOps,
                criminalCaseDoc = file.criminalCaseDoc,
                simCityDoc = file.simCityDoc,
                simCityPbDoc = file.simCityPbDoc,
                isSimCityIds = file.isSimCityIds,
                ec2Doc = file.ec2Doc, pouDoc = file.pouDoc,
                ec2JournalDoc = file.ec2JournalDoc,
                warungDoc = file.warungDoc,
                i3dDoc = file.i3dDoc,
                otrDoc = file.otrDoc,
                homescapesDoc = file.homescapesDoc,
                homescapesTrackingDoc = file.homescapesTrackingDoc,
                homescapesPlxeDoc = file.homescapesPlxeDoc,
                hcr2Doc = file.hcr2Doc,
                subwayDoc = file.subwayDoc,
                subwayOps = file.subwayOps,
                buscoDoc = file.buscoDoc,
                cookingDoc = file.cookingDoc,
                orangSusahDoc = file.orangSusahDoc,
                orangSusahOps = file.orangSusahOps,
                pvz2Doc = file.pvz2Doc,
                pvz2Ops = file.pvz2Ops,
                pvz2CdnDoc = file.pvz2CdnDoc,
                pvz2CdnOps = file.pvz2CdnOps,
                simCityLayoutMoves = file.simCityLayoutMoves,
                simCityInjectAllItems = file.simCityInjectAllItems,
                simCityOpenAllAreas = file.simCityOpenAllAreas,
                simCityLayoutMovesUnvalidated = file.simCityLayoutMovesUnvalidated,
                simCityCityStorageCapacity = file.simCityCityStorageCapacity,
                simCityRareBuildings = file.simCityRareBuildings,
                simCityMaterialStorageMax = file.simCityMaterialStorageMax,
                simCityVuTowerMax = file.simCityVuTowerMax,
                simCityWarCardsMax = file.simCityWarCardsMax,
                simCityMayorPassOpen = file.simCityMayorPassOpen,
                simCityVuItems999 = file.simCityVuItems999,
                simCityRegionLayoutMoves = file.simCityRegionLayoutMoves,
                simCityRegionLayoutMovesUnvalidated = file.simCityRegionLayoutMovesUnvalidated,
                simCityOmegaStorageMax = file.simCityOmegaStorageMax,
                simCityOmegaItems999 = file.simCityOmegaItems999,
                simCityWarEnergyFull = file.simCityWarEnergyFull,
                simCityVuPassMax = file.simCityVuPassMax,
                simCityAllRoadsMax = file.simCityAllRoadsMax,
                simCityRoadMoves = file.simCityRoadMoves,
                simCityRegionRoadMoves = file.simCityRegionRoadMoves,
                simCityLayoutAdds = file.simCityLayoutAdds,
                simCityRegionLayoutAdds = file.simCityRegionLayoutAdds,
                happyMallDoc = file.happyMallDoc,
                happyMallAcct = file.happyMallAcct,
                dmlDoc = file.dmlDoc,
                dmlSingleEntry = file.dmlSingleEntry,
            )
            SaveStore.file = mergedFile
            runOnUiThread {
                statusLabel.text = mergedFile.decryptSummary()
                refreshList()
                toast(mergedFile.decryptSummary())
            }
            } catch (e: Exception) {
                runOnUiThread { toast("Decrypt semua gagal: ${e.message}") }
            }
        }.start()
    }

    private fun saveFile() {
        val file = SaveStore.file
        val uri = documentUri
        val rootPath = SaveStore.rootPath
        if (file == null || (uri == null && rootPath == null)) {
            toast("Buka file dulu")
            return
        }
        if (file.entries.none { it.isDirty } && file.simCityLayoutMoves.isEmpty() &&
            file.simCityRegionLayoutMoves.isEmpty() &&
            file.simCityRoadMoves.isEmpty() && file.simCityRegionRoadMoves.isEmpty() &&
            file.simCityLayoutAdds.isEmpty() && file.simCityRegionLayoutAdds.isEmpty() &&
            !file.simCityInjectAllItems && !file.simCityOpenAllAreas &&
            file.simCityCityStorageCapacity == null && !file.simCityRareBuildings &&
            !file.simCityMaterialStorageMax && !file.simCityVuTowerMax &&
            !file.simCityWarCardsMax && !file.simCityMayorPassOpen &&
            !file.simCityVuItems999 && !file.simCityOmegaStorageMax &&
            !file.simCityOmegaItems999 && !file.simCityWarEnergyFull &&
            !file.simCityVuPassMax && !file.simCityAllRoadsMax &&
            !file.simCityTagRewrite && file.subwayOps.isEmpty() &&
            file.pvz2Ops.isEmpty() && file.pvz2CdnOps.isEmpty()
        ) {
            toast("Tidak ada perubahan")
            return
        }
        // Edit manual bebas GLOBAL (push96, perintah Kas
        // 4 Des 00:19 WIB — berlaku SEMUA game): edit
        // manual TIDAK PERNAH diblokir karena nilai.
        // Bila ada pelanggaran rentang NILAI murni
        // (SaveFile.manualEditIssues: Cooking Fever,
        // BusCo, PvZ 2, SimCity), tampilkan SATU dialog
        // peringatan keras yang menyebut entri + nilai +
        // aturan yang dilanggar; pengguna memutuskan.
        // Persetujuan dicatat di file.freeEditApproved
        // lalu alur simpan diulang dari sini (rekursi
        // satu tingkat; cabang-cabang dialog risiko di
        // bawah tetap berjalan sesudahnya). Orang Susah
        // dikecualikan: cabang dialog rentangnya sendiri
        // ada di bawah (push94).
        if (!file.isOrangSusah && !file.freeEditApproved) {
            val issues = file.manualEditIssues()
            if (issues.isNotEmpty()) {
                confirmFreeEditThenSave(file, issues)
                return
            }
        }
        // ID Akun SimCity (v1.38.0 item 9, perintah Kas
        // 2 Des 10:56 WIB): entri ID Akun diedit ->
        // dialog peringatan risiko WAJIB tampil satu
        // kali per aksi simpan, sebelum apa pun ditulis.
        // Kas memutuskan dengan paham risiko; peringatan
        // tetap tampil.
        val idEntry = file.entries.firstOrNull { it.key == "scPlayerId" }
        if ((file.isSimCity || file.isSimCityPb) && idEntry != null && idEntry.isDirty) {
            val oldId = file.simCityDoc?.playerId
            val newId = idEntry.editedText ?: idEntry.rawValue
            RichDialog.show(
                activity = this,
                title = "Ubah ID Akun SimCity?",
                message = "ID akun akan diubah dari $oldId menjadi $newId.\n\n" +
                    "PERINGATAN: mengubah ID bisa membuat save TIDAK " +
                    "dikenali lagi oleh akun/server — save dapat DITOLAK, " +
                    "gagal dimuat, atau DITIMPA data server. Risiko " +
                    "sepenuhnya ditanggung pengguna.\n\n" +
                    "Sangat disarankan membackup file 0.pb asli dulu " +
                    "sebelum melanjutkan.",
                negativeLabel = "Batal",
                positiveLabel = "Tetap Ubah ID",
                onPositive = { confirmTagThenSave(file) },
            )
            return
        }
        // Level HC (v1.39.0): entri "Level HC (level
        // tampil)" diedit -> dialog peringatan WAJIB
        // satu kali per aksi simpan, sebelum apa pun
        // ditulis. Isi peringatan = fakta audit bendera
        // HC (flag_audit_work/FLAG_AUDIT.md): game
        // mencatat perubahan besar di record
        // anti-cheat-nya sendiri dan save diunggah ke
        // server tiap sesi; lompatan level terbukti
        // memicu pembatasan partisipasi di akun Kas.
        // Kas memutuskan dengan paham risiko.
        val hsLevelEntry = file.entries.firstOrNull {
            it.key == HomescapesSave.LEVEL_ENTRY_KEY
        }
        if (file.isHomescapes && hsLevelEntry != null && hsLevelEntry.isDirty) {
            val oldDisp = hsLevelEntry.rawValue
            val newDisp = hsLevelEntry.editedText ?: hsLevelEntry.rawValue
            RichDialog.show(
                activity = this,
                title = "Ubah Level HC?",
                message = "Level HC (level tampil) akan diubah dari $oldDisp " +
                    "menjadi $newDisp. Level selesai + cermin level " +
                    "terakhir + entri riwayat sesi yang lebih tinggi " +
                    "disetel konsisten sekaligus; record anti-cheat " +
                    "game TIDAK disentuh.\n\n" +
                    "PERINGATAN (terbukti dari audit akun ini): game " +
                    "mencatat perubahan besar di record anti-cheat-nya " +
                    "sendiri dan save diunggah ke server setiap sesi. " +
                    "Lompatan level adalah pemicu yang TERBUKTI " +
                    "membuat akun dibatasi partisipasinya — dan " +
                    "mengubah level TIDAK mencabut batasan yang sudah " +
                    "ada. Risiko sepenuhnya ditanggung pengguna.\n\n" +
                    "Sangat disarankan membackup trio SaveGame.db " +
                    "(.db/.bak/.buf) asli dulu sebelum melanjutkan.",
                negativeLabel = "Batal",
                positiveLabel = "Tetap Ubah Level",
                onPositive = { saveFileConfirmed() },
            )
            return
        }
        // Hill Climb Racing 2 (v1.41.0): berkas HCR2
        // yang diedit apa pun -> dialog peringatan
        // WAJIB satu kali per aksi simpan (umum; plus
        // dialog identitas terkuat bila field identitas
        // ikut diedit) sebelum apa pun ditulis. Pola
        // dialog ID Akun / Level HC; Kas memutuskan
        // dengan paham risiko (perintah 2 Des 2026:
        // semua bisa diedit, risiko diterima).
        if (file.isHcr2 && file.entries.any { it.isDirty }) {
            confirmHcr2ThenSave(file)
            return
        }
        // Subway Surfers (game katalog ke-19): berkas
        // model yang diedit (entri kotor ATAU operasi
        // tertahan) -> dialog peringatan WAJIB satu kali
        // per aksi simpan, sebelum apa pun ditulis —
        // isinya fakta sinkronisasi §5/§9 :
        // model disinkronkan ke cloud SYBO dan digabung
        // ModelMerger (edit bisa ditimpa salinan server),
        // dompet dilewati WalletSanitizer saat muat, skor
        // terlihat server, inventaris direkonsiliasi
        // patcher terhadap gamedata (id tak dikenal bisa
        // dibuang). Pola dialog HCR2.
        if (file.isSubway &&
            (file.entries.any { it.isDirty } || file.subwayOps.isNotEmpty())
        ) {
            confirmSubwayThenSave(file)
            return
        }
        // Cooking Fever (game katalog ke-21): entri
        // Level Akun diedit -> dialog peringatan KUAT
        // wajib satu kali per aksi simpan, sebelum apa
        // pun ditulis. Isi peringatan = fakta audit:
        // level akun tersinkron ke server dan lompatan
        // level besar adalah pola yang TERBUKTI
        // menandai akun di game Playrix (akun Kas
        // sendiri di Homescapes). Kas memutuskan dengan
        // paham risiko (perintah 3 Des 2026 17:01 WIB:
        // tetap dibuatkan dengan peringatan).
        // push96: nilai di luar 1..100 TIDAK lagi
        // ditolak di sini — pemindaian edit manual bebas
        // global di awal saveFile sudah menampilkannya
        // di dialog peringatan dan mencatat persetujuan
        // (file.freeEditApproved); yang tetap ditolak di
        // sini hanya isi BUKAN ANGKA (struktural — tidak
        // bisa ditulis ke field u32le) dan, sebagai
        // pertahanan berlapis, nilai di luar rentang
        // yang entah bagaimana lolos tanpa persetujuan.
        if (file.isCooking) {
            val lvlEntry = file.entries.firstOrNull { it.key == "cooking/levelAkun" }
            if (lvlEntry != null && lvlEntry.isDirty) {
                val newText = (lvlEntry.editedText ?: lvlEntry.rawValue).trim()
                val newLevel = newText.toIntOrNull()
                if (newLevel == null) {
                    toast("Level Akun harus angka bulat (isi: \"$newText\")")
                    return
                }
                if (!file.freeEditApproved &&
                    (newLevel < CookingSave.ACCOUNT_LEVEL_MIN ||
                        newLevel > CookingSave.ACCOUNT_LEVEL_MAX)
                ) {
                    toast(
                        "Level Akun harus angka " +
                            "${CookingSave.ACCOUNT_LEVEL_MIN}–${CookingSave.ACCOUNT_LEVEL_MAX}"
                    )
                    return
                }
                RichDialog.show(
                    activity = this,
                    title = "Ubah Level Akun Cooking Fever?",
                    message = "Level Akun akan diubah dari ${lvlEntry.rawValue} menjadi $newLevel.\n\n" +
                        "PERINGATAN KUAT: level akun TERSINKRON ke server Nordcurrent. " +
                        "Lompatan level yang besar dalam satu langkah adalah pola yang " +
                        "TERBUKTI menandai akun di game Playrix — akun bisa dibatasi atau " +
                        "progresnya di-rollback server. Naikkan SEDIKIT DEMI SEDIKIT " +
                        "saja (mis. +1 lalu main normal dulu), jangan langsung jauh.\n\n" +
                        "Sangat disarankan membackup berkas 0.save dan 1.save asli " +
                        "dulu sebelum melanjutkan. Risiko sepenuhnya ditanggung pengguna.",
                    negativeLabel = "Batal",
                    positiveLabel = "Tetap Ubah Level",
                    onPositive = { saveFileConfirmed() },
                )
                return
            }
        }
        // Orang Susah Simulator (game ke-22, push91):
        // berkas yang diedit (entri kotor ATAU operasi
        // tertahan) -> dialog peringatan WAJIB satu
        // kali per aksi simpan, sebelum apa pun
        // ditulis — isinya fakta sinkronisasi
        // §5: snapshot Google Play Games merekonsiliasi
        // revisi per bagian (editor menaikkan revisi
        // bagian yang diubah), tetapi sesi bermain
        // sesudahnya bisa menimpa hasil edit; validasi
        // semantik game menolak save di luar rentang
        // sah. Pola dialog Subway. Kas memutuskan
        // dengan paham risiko (aturan umum 3 Des
        // 19:04 WIB).
        if (file.isOrangSusah &&
            (file.entries.any { it.isDirty } || file.orangSusahOps.isNotEmpty())
        ) {
            // Edit manual bebas (push94, aturan Kas
            // 3 Des 21:52 WIB): edit entri manual yang
            // nilainya di luar rentang sah game TIDAK
            // ditolak — ia memicu peringatan keras
            // tersendiri yang menyebut entri + rentang
            // sahnya, dan Kas yang memutuskan tetap
            // simpan / batal. Pelanggaran dicari di
            // SEMUA nilai entri, bukan hanya edit sesi
            // ini: berkas hasil edit bebas sebelumnya
            // yang dibuka lagi juga harus lewat dialog
            // yang sama, karena build ketat menolak
            // nilai lamanya juga. Tanpa pelanggaran
            // rentang, dialog peringatan baku berjalan.
            val doc = file.orangSusahDoc
            val violations = if (doc != null) {
                OrangSusahSave.rangeViolations(osAllValues(file))
            } else {
                emptyList()
            }
            if (violations.isNotEmpty()) {
                confirmOrangSusahFreeEditThenSave(file, violations)
            } else {
                confirmOrangSusahThenSave(file)
            }
            return
        }
        // Plants vs. Zombies 2 (game ke-23, push92):
        // berkas yang diedit (entri kotor ATAU operasi
        // tertahan) -> dialog peringatan WAJIB satu
        // kali per aksi simpan, sebelum apa pun
        // ditulis — isinya fakta ko-otoritas server
        // dari RE (validasi cloud sesudah muat bisa
        // menimpa / me-rollback edit; trio profil +
        // cermin dunia disinkronkan editor). Kas
        // memutuskan dengan paham risiko (aturan
        // umum 3 Des 19:04 WIB).
        if (file.isPvz2 &&
            (file.entries.any { it.isDirty } || file.pvz2Ops.isNotEmpty())
        ) {
            confirmPvz2ThenSave(file)
            return
        }
        // Data CDN PvZ 2 (push95): berkas data game
        // yang diedit -> dialog peringatan WAJIB satu
        // kali per aksi simpan (isi: cadangan otomatis
        // aplikasi + editan tertimpa PushKey baru +
        // penerimaan game belum teruji di perangkat).
        // push97: operasi Paket Tempur tertahan juga
        // memicu dialog yang sama (bukan hanya entri
        // kotor).
        if (file.isPvz2Cdn &&
            (file.entries.any { it.isDirty } || file.pvz2CdnOps.isNotEmpty())
        ) {
            confirmPvz2CdnThenSave(file)
            return
        }
        confirmTagThenSave(file)
    }

    /**
     * Semua nilai entri Orang Susah saat ini (teks
     * edit bila ada, kalau tidak nilai berkas) —
     * basis pemeriksaan pelanggaran rentang sebelum
     * simpan: mencakup edit manual sesi ini DAN nilai
     * di luar rentang yang sudah ada di berkas dari
     * edit bebas sebelumnya.
     */
    private fun osAllValues(file: SaveFile): Map<String, String> {
        val values = LinkedHashMap<String, String>()
        for (e in file.entries) {
            if (!e.key.startsWith("os/")) continue
            values[e.key] = (e.editedText ?: e.rawValue).trim()
        }
        return values
    }

    /**
     * Peringatan keras edit manual bebas Orang Susah
     * (push94, aturan Kas 3 Des 21:52 WIB): tampil bila
     * ada edit entri manual di luar rentang sah game.
     * Menyebut tiap entri pelanggar + nilai yang diketik
     * + rentang sahnya. "Tetap Simpan" menyetel
     * persetujuan pada instance berkas lalu langsung
     * saveFileConfirmed (dialog baku dilewati — dialog
     * ini memuat peringatan sinkronisasinya juga);
     * "Batal" membatalkan simpan tanpa menulis apa pun.
     */
    private fun confirmOrangSusahFreeEditThenSave(
        file: SaveFile,
        violations: List<OrangSusahSave.EditIssue>,
    ) {
        val lines = violations.joinToString("\n") { issue ->
            val label = KeyLabels.labelFor(issue.key)
            val name = if (label != null) {
                "$label (${issue.key})"
            } else {
                issue.key
            }
            "• $name = ${issue.value} — rentang sah game " +
                (issue.rangeText ?: "-")
        }
        RichDialog.show(
            activity = this,
            title = "Edit Manual di Luar Rentang Game — Tetap Simpan?",
            message = "Nilai pada berkas ${file.fileName} melampaui rentang sah game " +
                "(dari edit manual yang baru kamu ketik, atau sudah ada di berkas dari edit bebas sebelumnya):\n\n" +
                lines + "\n\n" +
                "PERINGATAN KERAS: game MEMVALIDASI save saat muat. Nilai di luar rentang " +
                "bisa membuat save DITOLAK game, progres dianggap rusak, atau nilai itu " +
                "dinormalkan paksa — risiko sepenuhnya ditanggung pengguna. Aturan edit " +
                "manual bebas memang menulis apa yang kamu ketik; tombol 1× klik aplikasi " +
                "tetap selalu mengikuti batas logika game.\n\n" +
                "Save juga DISINKRONKAN game ke snapshot Google Play Games — sesi bermain " +
                "sesudahnya bisa menimpa hasil edit. Tulis file saat game TERTUTUP penuh " +
                "dan backup berkas asli dulu.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Simpan",
            onPositive = {
                file.orangSusahFreeEdit = true
                saveFileConfirmed()
            },
        )
    }

    /**
     * Peringatan keras edit manual bebas GLOBAL
     * (push96, perintah Kas 4 Des 00:19 WIB): tampil
     * bila [SaveFile.manualEditIssues] menemukan
     * pelanggaran rentang NILAI murni pada edit manual
     * (Cooking Fever / BusCo / PvZ 2 / SimCity).
     * Menyebut tiap entri + nilai yang diketik + aturan
     * yang dilanggar. "Tetap Simpan" mencatat
     * persetujuan pada instance berkas lalu mengulang
     * saveFile (cabang dialog risiko khusus game
     * tetap berjalan sesudahnya); "Batal" membatalkan
     * simpan tanpa menulis apa pun. Integritas
     * struktural/format TIDAK pernah dilonggarkan oleh
     * dialog ini — nilai yang tidak bisa ditulis tetap
     * ditolak build seperti biasa.
     */
    private fun confirmFreeEditThenSave(
        file: SaveFile,
        issues: List<ManualEditIssue>,
    ) {
        val lines = issues.joinToString("\n") { issue ->
            "• ${issue.label} (${issue.key}) = ${issue.value} — ${issue.rule}"
        }
        RichDialog.show(
            activity = this,
            title = "Edit Manual di Luar Rentang Wajar — Tetap Simpan?",
            message = "Nilai berikut pada berkas ${file.fileName} melampaui rentang/aturan " +
                "wajar game:\n\n" + lines + "\n\n" +
                "PERINGATAN KERAS: editor menulis nilai PERSIS seperti yang kamu ketik " +
                "(aturan edit manual bebas). Nilai di luar rentang wajar bisa ditolak " +
                "game saat muat, dinormalkan paksa, membuat progres dianggap rusak, " +
                "atau ditimpa salinan server — risiko sepenuhnya ditanggung pengguna. " +
                "Tombol 1× klik aplikasi tetap selalu mengikuti batas logika game.\n\n" +
                "Tulis file saat game TERTUTUP penuh dan backup berkas asli dulu.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Simpan",
            onPositive = {
                file.freeEditApproved = true
                saveFile()
            },
        )
    }

    /**
     * Dialog peringatan Orang Susah Simulator: tampil
     * SATU KALI per aksi simpan berkas yang diedit.
     * Lolos -> langsung saveFileConfirmed (rantai
     * tag SimCity tidak relevan untuk berkas ini).
     */
    private fun confirmOrangSusahThenSave(file: SaveFile) {
        RichDialog.show(
            activity = this,
            title = "Simpan Save Orang Susah yang Diedit?",
            message = "Berkas ${file.fileName} akan ditulis dengan editmu.\n\n" +
                "PERINGATAN (dari audit format game ini):\n" +
                "• Save DISINKRONKAN game ke snapshot Google Play Games — " +
                "rekonsiliasi membandingkan revisi per bagian; editor " +
                "menaikkan revisi bagian yang kamu ubah, tetapi sesi " +
                "bermain sesudahnya tetap bisa menimpa hasil edit.\n" +
                "• Game MEMVALIDASI save saat muat (statistik 0–100, HP " +
                "maks 150, utang kelontong/SPBU maks 50.000, fase 0–7). " +
                "Edit manual lewat entri BEBAS: nilai di luar rentang itu " +
                "memicu peringatan keras terpisah dan tetap ditulis bila " +
                "kamu menyetujuinya; tombol 1× klik selalu mengikuti " +
                "rentang logika game.\n" +
                "• Field PERCOBAAN (fase kontrakan, status polisi, Batu " +
                "Bacan, kwitansi bantuan) field-nya terbukti ada, tetapi " +
                "efek ujung-ke-ujungnya belum terbukti.\n\n" +
                "Tulis file saat game TERTUTUP penuh dan backup berkas " +
                "asli dulu. Risiko sepenuhnya ditanggung pengguna.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Simpan",
            onPositive = { saveFileConfirmed() },
        )
    }

    /**
     * Dialog peringatan Plants vs. Zombies 2: tampil
     * SATU KALI per aksi simpan berkas yang diedit.
     * Lolos -> langsung saveFileConfirmed (rantai
     * tag SimCity tidak relevan untuk berkas ini).
     */
    private fun confirmPvz2ThenSave(file: SaveFile) {
        val kindNote = when (file.pvz2Doc?.kind) {
            Pvz2Save.Kind.PLAYER_INFO ->
                "• Berkas ini anggota TRIO profil: byte hasil edit yang sama akan ditulis juga ke dua berkas trio lain (pp.dat/snapshot1.dat/snapshot2.dat) supaya snapshot lama tidak memulihkan keadaan sebelum edit.\n"
            Pvz2Save.Kind.LOCAL_PROFILES ->
                "• Sesudah berkas ini tersimpan, cermin dunia (wmed) di trio pp.dat/snapshot ikut disinkronkan ke penyelesaian yang sama.\n"
            else -> ""
        }
        RichDialog.show(
            activity = this,
            title = "Simpan Save Plants vs. Zombies 2 yang Diedit?",
            message = "Berkas ${file.fileName} akan ditulis dengan editmu.\n\n" +
                "PERINGATAN (dari audit format game ini):\n" +
                "• Save punya KO-OTORITAS SERVER: progres disinkronkan ke server EA dan divalidasi sesudah dimuat — " +
                "hasil edit bisa DITIMPA atau DI-ROLLBACK salinan server saat game tersambung lagi. Main offline " +
                "menunda sinkron itu, bukan menghapusnya.\n" +
                kindNote +
                "• Operasi PERCOBAAN (buka semua tanaman) berstatus indikasi kuat dan belum teruji di perangkat.\n\n" +
                "Tulis file saat game TERTUTUP penuh dan backup berkas asli dulu. Risiko sepenuhnya ditanggung pengguna.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Simpan",
            onPositive = { saveFileConfirmed() },
        )
    }

    /**
     * Konfirmasi simpan berkas data CDN PvZ 2
     * (push95): pola confirmPvz2ThenSave — isinya
     * fakta RE §12 (cadangan otomatis pola aplikasi,
     * PushKey menimpa editan, penerimaan berkas hasil
     * edit oleh game berstatus indikasi kuat).
     */
    private fun confirmPvz2CdnThenSave(file: SaveFile) {
        RichDialog.show(
            activity = this,
            title = "Simpan Data CDN Plants vs. Zombies 2 yang Diedit?",
            message = "Berkas ${file.fileName} adalah DATA GAME (bukan save) dan akan ditulis dengan editmu.\n\n" +
                "PERINGATAN (dari audit format game ini):\n" +
                "• Berkas asli otomatis dicadangkan aplikasi ke folder backup sebelum ditulis.\n" +
                "• Editan TERTIMPA TOTAL bila server menurunkan versi CDN baru (PushKey): folder CDN.<versi> " +
                "diganti dan editan hilang — terapkan ulang sesudahnya bila masih diperlukan.\n" +
                "• Format berkas terbukti bisa ditulis (round-trip byte-identik), tetapi penerimaan berkas " +
                "hasil edit oleh game berstatus INDIKASI KUAT — belum teruji di perangkat.\n" +
                "• Nilai yang kamu edit berlaku untuk SEMUA profil di perangkat ini.\n\n" +
                "Tulis file saat game TERTUTUP penuh. Risiko sepenuhnya ditanggung pengguna.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Simpan",
            onPositive = { saveFileConfirmed() },
        )
    }

    /**
     * Dialog peringatan PushKey editor CDN PvZ 2
     * (push95): tampil saat berkas CDN pertama dibuka
     * per sesi dan dari tombol peringatan di wadah
     * CDN. Menandai sesi sudah diperingatkan.
     */
    private fun showPvz2CdnWarning() {
        pvz2CdnWarned = true
        RichDialog.show(
            activity = this,
            title = "Plants vs. Zombies 2 — Editor Data CDN",
            message = "Berkas .rton di folder CDN.<versi> dalam No_Backup adalah DATA GAME — bukan save. " +
                "PlantLevels / PlantMastery / PlantProperties memakai panel khusus; berkas .rton LAIN dari " +
                "folder yang sama (mis. chaosdimension) kini bisa dibuka juga dengan panel pohon generik " +
                "(push96): struktur RTON apa adanya, nilai skalar bisa diedit manual, teks hanya-lihat. " +
                "Editor menguraikannya dengan codec RTON dialek CDN yang terbukti round-trip byte-identik " +
                "atas berkas asli.\n\n" +
                "BISA diedit: kurva LevelXP + SeedPacketCost + LevelCap per tanaman (PlantLevels), kurva biaya " +
                "mastery (PlantMastery), dan statistik dasar per tanaman — Biaya Matahari, Toughness/HP, Isi " +
                "Ulang (PlantProperties). Grup PAKET TEMPUR (push97) menambah tombol massal dari bedah §16: " +
                "HP 9999, Damage skalar 9999 (hanya aksi yang memang membawa field Damage — damage penembak " +
                "proyektil murni ada di data dasar RSB, bukan CDN, jadi tidak disentuh), cooldown, biaya 0, " +
                "sun bank + sun awal level, dan cooldown mesin rumput 0. Editor tidak memfabrikasi wadah " +
                "yang tidak ada.\n\n" +
                "PERINGATAN PushKey: game hanya mengganti berkas CDN saat server menurunkan versi baru " +
                "(PushKey) — saat itu SELURUH editanmu tertimpa dan harus diterapkan ulang. Penerimaan berkas " +
                "hasil edit oleh game berstatus indikasi kuat (tanpa hash/tanda tangan per berkas), belum " +
                "teruji di perangkat. Berkas asli dicadangkan aplikasi sebelum penulisan pertama.",
            positiveLabel = "Mengerti",
        )
    }

    /**
     * Dialog peringatan + batas editor PvZ 2: tampil
     * saat berkas dibuka dan dari tombol "Peringatan
     * & Batas Editor" grup LAINNYA. Isinya fakta
     * format + batas jujur editor (yang tidak
     * terbukti tidak dibangun).
     */
    private fun showPvz2Warning() {
        RichDialog.show(
            activity = this,
            title = "Plants vs. Zombies 2 — Peringatan & Batas Editor",
            message = "Save game ini berbentuk RTON mentah (pp.dat, snapshot1.dat, snapshot2.dat, local_profiles, " +
                "global_save_data) di folder eksternal game — tanpa enkripsi, dan editor menguraikannya secara ketat.\n\n" +
                "PERINGATAN: game ini punya KO-OTORITAS SERVER — save disinkronkan ke server EA dan divalidasi " +
                "sesudah dimuat, jadi hasil edit bisa ditimpa atau di-rollback saat game tersambung lagi; main " +
                "offline menunda sinkron itu. Edit hanya saat game TERTUTUP penuh dan backup berkas asli dulu. " +
                "Menyimpan berkas profil menulis byte yang sama ke ketiga berkas trio; menyimpan local_profiles " +
                "yang menyelesaikan dunia ikut menyinkronkan cermin dunia di trio itu. Berkas global_save_data.hash " +
                "tidak disentuh editor (cakupannya tidak terbukti).\n\n" +
                "TERBUKTI bisa diedit: penyelesaian level per dunia (WorldData local_profiles, digerbang toggle " +
                "Mode Edit Level), level tanaman yang dimiliki (basis-0, tampil 1–20), paket biji + mastery " +
                "tanaman (mastery hanya pada level maks), mata uang blok profil pp.dat, dan jumlah powerup.\n\n" +
                "PERCOBAAN (indikasi kuat, belum teruji di perangkat): buka semua tanaman v2 lewat daftar plis + promosi ambang paket (v1 entri-saja terbukti gagal di perangkat).\n\n" +
                "MAX Semua Tanaman (push95): tanaman dimiliki dinaikkan ke batas level aslinya per katalog CDN + mastery 200 dalam satu penulisan. " +
                "Data game (kurva level/mastery + statistik dasar) bisa diedit lewat editor CDN di subfolder CDN.<versi> — lihat peringatan PushKey di sana.\n\n" +
                "TIDAK dibangun: buka fitur/gerbang (dunia terbuka lewat WorldData, bukan gerbang), grup fitur gf " +
                "(dilewati rilis ini), kostum, dan item premium (berpola receipt server). Editor tidak " +
                "memfabrikasi wadah yang tidak ada.",
            positiveLabel = "Mengerti",
        )
    }

    /**
     * Dialog peringatan Subway Surfers: tampil SATU
     * KALI per aksi simpan berkas model yang diedit.
     * Lolos -> rantai simpan biasa (confirmTagThenSave
     * dan seterusnya tidak relevan untuk berkas ini,
     * jadi langsung saveFileConfirmed).
     */
    private fun confirmSubwayThenSave(file: SaveFile) {
        val doc = file.subwayDoc
        RichDialog.show(
            activity = this,
            title = "Simpan Model Subway Surfers yang Diedit?",
            message = "Berkas ${file.fileName} (${if (doc != null) SubwaySave.modelLabel(doc.model) else "model profil"}) " +
                "akan ditulis dengan editmu.\n\n" +
                "PERINGATAN (dari audit format game ini):\n" +
                "• Model profil DISINKRONKAN ke cloud SYBO dan digabung " +
                "ModelMerger — edit bisa DITIMPA salinan server saat " +
                "game tersambung lagi.\n" +
                "• Dompet dilewati WalletSanitizer game saat muat — " +
                "nilai ekstrem bisa dinormalkan game.\n" +
                "• Skor dan jumlah kepemilikan TERLIHAT server lewat " +
                "metadata profil / papan peringkat.\n" +
                "• Inventaris direkonsiliasi patcher game terhadap " +
                "gamedata saat muat — id yang tidak dikenal game bisa " +
                "DIBUANG dari save.\n\n" +
                "Tulis file saat game TERTUTUP penuh supaya tidak " +
                "ditimpa sesi yang sedang berjalan. Risiko sepenuhnya " +
                "ditanggung pengguna.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Simpan",
            onPositive = { saveFileConfirmed() },
        )
    }

    /**
     * Salinan SaveFile dengan operasi Subway tertahan
     * diganti (pola withSimCityActions): semua dokumen
     * + penanda lain disalin apa adanya; hanya
     * subwayOps yang berubah.
     */
    private fun withSubwayOps(
        file: SaveFile,
        ops: List<SubwaySave.Op>,
    ): SaveFile = SaveFile(
        file.fileName, file.keyName, file.entries, file.isJsonObject,
        file.isCitampi, file.isSniper, file.sniperVersion, file.isPocong,
        file.toe3Doc, file.game2048Doc, isServisJaya = file.isServisJaya,
        isPcSimulator = file.isPcSimulator, pcContentStart = file.pcContentStart,
        gtaSaDoc = file.gtaSaDoc, hybridDoc = file.hybridDoc,
        hybridOps = file.hybridOps,
        criminalCaseDoc = file.criminalCaseDoc,
        simCityDoc = file.simCityDoc,
        simCityPbDoc = file.simCityPbDoc,
        isSimCityIds = file.isSimCityIds,
        ec2Doc = file.ec2Doc, pouDoc = file.pouDoc,
        ec2JournalDoc = file.ec2JournalDoc,
        subwayDoc = file.subwayDoc,
        subwayOps = ops,
        buscoDoc = file.buscoDoc,
        warungDoc = file.warungDoc,
        i3dDoc = file.i3dDoc,
        otrDoc = file.otrDoc,
        homescapesDoc = file.homescapesDoc,
        homescapesTrackingDoc = file.homescapesTrackingDoc,
        homescapesPlxeDoc = file.homescapesPlxeDoc,
        hcr2Doc = file.hcr2Doc,
        simCityLayoutMoves = file.simCityLayoutMoves,
        simCityInjectAllItems = file.simCityInjectAllItems,
        simCityOpenAllAreas = file.simCityOpenAllAreas,
        simCityLayoutMovesUnvalidated = file.simCityLayoutMovesUnvalidated,
        simCityCityStorageCapacity = file.simCityCityStorageCapacity,
        simCityRareBuildings = file.simCityRareBuildings,
        simCityMaterialStorageMax = file.simCityMaterialStorageMax,
        simCityVuTowerMax = file.simCityVuTowerMax,
        simCityWarCardsMax = file.simCityWarCardsMax,
        simCityMayorPassOpen = file.simCityMayorPassOpen,
        simCityVuItems999 = file.simCityVuItems999,
        simCityRegionLayoutMoves = file.simCityRegionLayoutMoves,
        simCityRegionLayoutMovesUnvalidated = file.simCityRegionLayoutMovesUnvalidated,
        simCityOmegaStorageMax = file.simCityOmegaStorageMax,
        simCityOmegaItems999 = file.simCityOmegaItems999,
        simCityWarEnergyFull = file.simCityWarEnergyFull,
        simCityVuPassMax = file.simCityVuPassMax,
        simCityAllRoadsMax = file.simCityAllRoadsMax,
        simCityTagRewrite = file.simCityTagRewrite,
        simCityRoadMoves = file.simCityRoadMoves,
        simCityRegionRoadMoves = file.simCityRegionRoadMoves,
        simCityLayoutAdds = file.simCityLayoutAdds,
        simCityRegionLayoutAdds = file.simCityRegionLayoutAdds,
        happyMallDoc = file.happyMallDoc,
        happyMallAcct = file.happyMallAcct,
        dmlDoc = file.dmlDoc,
        dmlSingleEntry = file.dmlSingleEntry,
        cookingDoc = file.cookingDoc,
        orangSusahDoc = file.orangSusahDoc,
        orangSusahOps = file.orangSusahOps,
        pvz2Doc = file.pvz2Doc,
        pvz2Ops = file.pvz2Ops,
        pvz2CdnDoc = file.pvz2CdnDoc,
        pvz2CdnOps = file.pvz2CdnOps,
    )

    /** Tahan satu operasi Subway tambahan lalu segarkan daftar. */
    private fun stageSubwayOp(file: SaveFile, op: SubwaySave.Op, toastText: String) {
        SaveStore.file = withSubwayOps(file, file.subwayOps + op)
        refreshList()
        toast(toastText)
    }

    /**
     * Salinan SaveFile dengan operasi Hybrid Animals
     * tertahan diganti (pola withSubwayOps): semua dokumen
     * + penanda lain disalin apa adanya; hanya hybridOps
     * yang berubah.
     */
    private fun withHybridOps(
        file: SaveFile,
        ops: List<HybridAnimalsSave.Op>,
    ): SaveFile = SaveFile(
        file.fileName, file.keyName, file.entries, file.isJsonObject,
        file.isCitampi, file.isSniper, file.sniperVersion, file.isPocong,
        file.toe3Doc, file.game2048Doc, isServisJaya = file.isServisJaya,
        isPcSimulator = file.isPcSimulator, pcContentStart = file.pcContentStart,
        gtaSaDoc = file.gtaSaDoc, hybridDoc = file.hybridDoc,
        hybridOps = ops,
        criminalCaseDoc = file.criminalCaseDoc,
        simCityDoc = file.simCityDoc,
        simCityPbDoc = file.simCityPbDoc,
        isSimCityIds = file.isSimCityIds,
        ec2Doc = file.ec2Doc, pouDoc = file.pouDoc,
        ec2JournalDoc = file.ec2JournalDoc,
        subwayDoc = file.subwayDoc,
        subwayOps = file.subwayOps,
        buscoDoc = file.buscoDoc,
        warungDoc = file.warungDoc,
        i3dDoc = file.i3dDoc,
        otrDoc = file.otrDoc,
        homescapesDoc = file.homescapesDoc,
        homescapesTrackingDoc = file.homescapesTrackingDoc,
        homescapesPlxeDoc = file.homescapesPlxeDoc,
        hcr2Doc = file.hcr2Doc,
        simCityLayoutMoves = file.simCityLayoutMoves,
        simCityInjectAllItems = file.simCityInjectAllItems,
        simCityOpenAllAreas = file.simCityOpenAllAreas,
        simCityLayoutMovesUnvalidated = file.simCityLayoutMovesUnvalidated,
        simCityCityStorageCapacity = file.simCityCityStorageCapacity,
        simCityRareBuildings = file.simCityRareBuildings,
        simCityMaterialStorageMax = file.simCityMaterialStorageMax,
        simCityVuTowerMax = file.simCityVuTowerMax,
        simCityWarCardsMax = file.simCityWarCardsMax,
        simCityMayorPassOpen = file.simCityMayorPassOpen,
        simCityVuItems999 = file.simCityVuItems999,
        simCityRegionLayoutMoves = file.simCityRegionLayoutMoves,
        simCityRegionLayoutMovesUnvalidated = file.simCityRegionLayoutMovesUnvalidated,
        simCityOmegaStorageMax = file.simCityOmegaStorageMax,
        simCityOmegaItems999 = file.simCityOmegaItems999,
        simCityWarEnergyFull = file.simCityWarEnergyFull,
        simCityVuPassMax = file.simCityVuPassMax,
        simCityAllRoadsMax = file.simCityAllRoadsMax,
        simCityTagRewrite = file.simCityTagRewrite,
        simCityRoadMoves = file.simCityRoadMoves,
        simCityRegionRoadMoves = file.simCityRegionRoadMoves,
        simCityLayoutAdds = file.simCityLayoutAdds,
        simCityRegionLayoutAdds = file.simCityRegionLayoutAdds,
        happyMallDoc = file.happyMallDoc,
        happyMallAcct = file.happyMallAcct,
        dmlDoc = file.dmlDoc,
        dmlSingleEntry = file.dmlSingleEntry,
        cookingDoc = file.cookingDoc,
        orangSusahDoc = file.orangSusahDoc,
        orangSusahOps = file.orangSusahOps,
        pvz2Doc = file.pvz2Doc,
        pvz2Ops = file.pvz2Ops,
        pvz2CdnDoc = file.pvz2CdnDoc,
        pvz2CdnOps = file.pvz2CdnOps,
    )

    /**
     * Tahan operasi Hybrid Animals: operasi set-nilai
     * (SetShort/SetLong/SetString/SetPerkSlot) MENGGANTI
     * operasi tertahan untuk target yang sama; operasi
     * tambah (AddCompanion/AddBuilding) selalu ditumpuk.
     */
    private fun stageHybridOp(
        file: SaveFile,
        op: HybridAnimalsSave.Op,
        toastText: String,
    ) {
        fun sameTarget(a: HybridAnimalsSave.Op): Boolean = when {
            a is HybridAnimalsSave.Op.SetShort && op is HybridAnimalsSave.Op.SetShort ->
                a.segment == op.segment && a.key == op.key
            a is HybridAnimalsSave.Op.SetLong && op is HybridAnimalsSave.Op.SetLong ->
                a.segment == op.segment && a.key == op.key
            a is HybridAnimalsSave.Op.SetString && op is HybridAnimalsSave.Op.SetString ->
                a.segment == op.segment && a.key == op.key
            a is HybridAnimalsSave.Op.SetPerkSlot && op is HybridAnimalsSave.Op.SetPerkSlot ->
                a.slot == op.slot
            else -> false
        }
        val ops = if (
            op is HybridAnimalsSave.Op.SetShort ||
            op is HybridAnimalsSave.Op.SetLong ||
            op is HybridAnimalsSave.Op.SetString ||
            op is HybridAnimalsSave.Op.SetPerkSlot
        ) {
            file.hybridOps.filterNot { sameTarget(it) } + op
        } else {
            file.hybridOps + op
        }
        SaveStore.file = withHybridOps(file, ops)
        refreshList()
        toast(toastText)
    }

    /** Nilai efektif entri Hybrid (op tertahan menang atas dokumen). */
    private fun hybridStagedValue(file: SaveFile, key: String): String? {
        for (op in file.hybridOps.asReversed()) {
            when {
                op is HybridAnimalsSave.Op.SetShort && op.key == key ->
                    return op.value.toString()
                op is HybridAnimalsSave.Op.SetLong && op.key == key ->
                    return op.value.toString()
                op is HybridAnimalsSave.Op.SetString && op.key == key ->
                    return op.value
            }
        }
        return null
    }

    /**
     * Buka Semua <Karakter/Board/Potret/Frame/
     * Background> Subway Surfers: tahan operasi yang
     * menambahkan entri owned untuk semua id DIKENAL
     * yang belum dimiliki (daftar di SubwaySave:
     * id persis profil asli user + nama aset
     * Addressables untuk karakter/board + kandidat
     * berpola untuk potret). Dialog WAJIB menyebut
     * risiko id tak dikenal: inventaris direkonsiliasi
     * patcher game terhadap gamedata saat muat, jadi id
     * yang tidak dikenal game BISA DIBUANG — dan untuk
     * frame, dua kandidatnya adalah entri berjenjang
     * yang status "dimiliki"-nya belum terbukti.
     */
    private fun stageSubwayUnlockAll() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.subwayDoc ?: run {
            toast("File ini bukan berkas model Subway Surfers")
            return
        }
        val kindName = when (doc.model) {
            SubwaySave.Model.CHARACTERS -> "Karakter"
            SubwaySave.Model.BOARDS -> "Board"
            SubwaySave.Model.PORTRAIT -> "Potret"
            SubwaySave.Model.FRAME -> "Frame"
            SubwaySave.Model.BACKGROUND -> "Background"
            else -> {
                toast("Model ini tidak punya tombol buka-semua")
                return
            }
        }
        val stagedUnlock = file.subwayOps.flatMap {
            when (it) {
                is SubwaySave.Op.UnlockCharacters -> it.ids
                is SubwaySave.Op.UnlockBoards -> it.ids
                is SubwaySave.Op.UnlockCosmetics -> it.ids
                else -> emptyList()
            }
        }.toHashSet()
        val candidates = doc.unlockCandidates().filter { it !in stagedUnlock }
        if (candidates.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Tidak ada kandidat baru")
                .setMessage(
                    "Semua id $kindName yang dikenal aplikasi sudah " +
                        "dimiliki berkas ini (atau sudah ditahan untuk " +
                        "ditulis). Untuk $kindName, daftar id yang dikenal " +
                        "berasal dari profil asli + nama aset game — id di " +
                        "luar daftar itu tidak bisa ditambahkan dari sini."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        val extraRisk = when (doc.model) {
            SubwaySave.Model.FRAME ->
                "\n\nKHUSUS FRAME: dua kandidatnya (collection_revamp_frame " +
                    "dan subway_pvp_frame) di berkas asli adalah entri " +
                    "BERJENJANG (leveledEntries), bukan owned biasa — " +
                    "menambahkannya ke owned BELUM TERBUKTI membuka " +
                    "frame-nya di game."
            SubwaySave.Model.PORTRAIT ->
                "\n\nKHUSUS POTRET: sebagian kandidat adalah id BERPOLA " +
                    "(\"<karakter>_portrait\" / \"<karakter>_illustration_" +
                    "portrait\") dari nama karakter yang dikenal — id " +
                    "persis potret terkunci di katalog game belum bisa " +
                    "dibaca (katalognya terenkripsi), jadi sebagian " +
                    "kandidat mungkin tidak dikenal game."
            else -> ""
        }
        RichDialog.show(
            activity = this,
            title = "Buka Semua $kindName?",
            message = "${candidates.size} id $kindName yang dikenal akan " +
                "ditambahkan sebagai dimiliki dan tertulis saat kamu " +
                "menekan Simpan File. Bentuk entri meniru persis " +
                "entri asli berkas ini.\n\n" +
                "PERINGATAN: daftar id ini = id persis dari profil " +
                "asli + nama aset Addressables game. Inventaris " +
                "direkonsiliasi patcher game terhadap gamedata saat " +
                "muat — id yang TIDAK dikenal game bisa DIBUANG dari " +
                "save, dan kepemilikan disinkronkan ke cloud (bisa " +
                "ditimpa / dibandingkan server)." + extraRisk,
            negativeLabel = "Batal",
            positiveLabel = "Tahan Buka Semua",
            onPositive = {
                val op: SubwaySave.Op = when (doc.model) {
                    SubwaySave.Model.CHARACTERS ->
                        SubwaySave.Op.UnlockCharacters(candidates)
                    SubwaySave.Model.BOARDS ->
                        SubwaySave.Op.UnlockBoards(candidates)
                    else -> SubwaySave.Op.UnlockCosmetics(candidates)
                }
                stageSubwayOp(
                    file, op,
                    "Buka semua $kindName ditahan (${candidates.size} id) — tekan Simpan File untuk menulisnya",
                )
            },
        )
    }

    /**
     * Pilih <Karakter/Board/Potret/Frame/Background>
     * Aktif Subway Surfers: daftar pilihan = id yang
     * dimiliki berkas (ditambah yang tertahan dari
     * tombol buka-semua pada sesi ini, ditandai
     * "(tertahan)"). Pilihan ditahan sebagai operasi
     * SetSelected dan tertulis saat Simpan File.
     * Untuk karakter, outfit mengikuti entri owned
     * tujuannya (aturan SubwaySave.build).
     */
    private fun showSubwaySelectPicker() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.subwayDoc ?: run {
            toast("File ini bukan berkas model Subway Surfers")
            return
        }
        val kindName = when (doc.model) {
            SubwaySave.Model.CHARACTERS -> "Karakter"
            SubwaySave.Model.BOARDS -> "Board"
            SubwaySave.Model.PORTRAIT -> "Potret"
            SubwaySave.Model.FRAME -> "Frame"
            SubwaySave.Model.BACKGROUND -> "Background"
            else -> {
                toast("Model ini tidak punya pilihan aktif")
                return
            }
        }
        val stagedUnlock = file.subwayOps.flatMap {
            when (it) {
                is SubwaySave.Op.UnlockCharacters -> it.ids
                is SubwaySave.Op.UnlockBoards -> it.ids
                is SubwaySave.Op.UnlockCosmetics -> it.ids
                else -> emptyList()
            }
        }
        val owned = doc.ownedIds()
        val ids = (owned + stagedUnlock.filter { it !in owned }).distinct()
        if (ids.isEmpty()) {
            toast("Belum ada $kindName yang dimiliki di berkas ini")
            return
        }
        val stagedSelected = file.subwayOps
            .filterIsInstance<SubwaySave.Op.SetSelected>().lastOrNull()?.id
        val current = stagedSelected ?: doc.selectedId()
        val labels = ids.map { id ->
            id +
                (if (id == current) " — aktif saat ini" else "") +
                (if (id !in owned) " (tertahan dari Buka Semua)" else "")
        }
        AlertDialog.Builder(this)
            .setTitle("Pilih $kindName Aktif")
            .setItems(labels.toTypedArray<CharSequence>()) { _, which ->
                val id = ids[which]
                if (id == current) {
                    toast("$id sudah menjadi $kindName aktif")
                    return@setItems
                }
                stageSubwayOp(
                    file, SubwaySave.Op.SetSelected(id),
                    "$kindName aktif ditahan ke $id — tekan Simpan File untuk menulisnya",
                )
            }
            .setNegativeButton("Batal", null)
            .showFastScroll()
    }

    /**
     * Pasang Lencana Subway Surfers (achievements.json):
     * dua langkah — pilih slot equippedProfileBadges
     * (4 slot, isi saat ini ditampilkan), lalu pilih
     * achievement dari daftar achievementEntries berkas
     * ini. Ditahan sebagai operasi EquipBadge; tertulis
     * saat Simpan File. Lencana = pencapaian yang
     * dipasang ke profil.
     */
    private fun showSubwayBadgePicker() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.subwayDoc ?: run {
            toast("File ini bukan berkas model Subway Surfers")
            return
        }
        if (doc.model != SubwaySave.Model.ACHIEVEMENTS) {
            toast("Pasang lencana hanya untuk achievements.json")
            return
        }
        val slots = doc.badgeSlotIds()
        if (slots.isEmpty()) {
            toast("Slot lencana tidak ditemukan di berkas ini")
            return
        }
        val stagedBadges = file.subwayOps
            .filterIsInstance<SubwaySave.Op.EquipBadge>()
            .associate { it.slot to it.id }
        val slotLabels = slots.mapIndexed { i, id ->
            val eff = stagedBadges[i] ?: id
            "Slot ${i + 1} — ${eff?.let { SubwaySave.badgeDisplay(it) } ?: "(kosong)"}" +
                (if (stagedBadges.containsKey(i)) " (tertahan)" else "")
        }
        AlertDialog.Builder(this)
            .setTitle("Pasang Lencana — Pilih Slot")
            .setItems(slotLabels.toTypedArray<CharSequence>()) { _, slot ->
                val achievements = doc.achievementIds()
                if (achievements.isEmpty()) {
                    toast("Tidak ada entri pencapaian di berkas ini")
                    return@setItems
                }
                AlertDialog.Builder(this)
                    .setTitle("Pasang Lencana — Slot ${slot + 1}")
                    .setItems(
                        achievements.map { SubwaySave.badgeDisplay(it) }
                            .toTypedArray<CharSequence>()
                    ) { _, which ->
                        val id = achievements[which]
                        stageSubwayOp(
                            file, SubwaySave.Op.EquipBadge(slot, id),
                            "Lencana ${SubwaySave.badgeDisplay(id)} ditahan di slot ${slot + 1} — tekan Simpan File untuk menulisnya",
                        )
                    }
                    .setNegativeButton("Batal", null)
                    .showFastScroll()
            }
            .setNegativeButton("Batal", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Dialog peringatan HCR2 (v1.41.0), langkah 1:
     * bila ada field IDENTITAS yang diedit (UUID
     * profil f1 / FSID f75 / deviceSignature f69 /
     * perangkat tertanam f116/f117 — daftar dari
     * Hcr2Save.dirtyIdentityNames), tampilkan dialog
     * TERKUAT pola entri ID Akun SimCity: identitas
     * adalah kunci data cloud Fingersoft dan
     * mengubahnya bisa membuat save tak dikenali /
     * profil yatim / ditimpa server. Lolos -> dialog
     * umum HCR2. Tanpa edit identitas -> langsung
     * dialog umum.
     */
    private fun confirmHcr2ThenSave(file: SaveFile) {
        val identity = Hcr2Save.dirtyIdentityNames(file.entries)
        if (identity.isEmpty()) {
            showHcr2GeneralWarningThenSave()
            return
        }
        RichDialog.show(
            activity = this,
            title = "Ubah Identitas HCR2?",
            message = "Kamu mengedit field identitas save Hill Climb Racing 2: " +
                identity.joinToString(", ") + ".\n\n" +
                "PERINGATAN TERKUAT: identitas ini adalah kunci data " +
                "cloud Fingersoft (FSID / GameData). Mengubahnya bisa " +
                "membuat save TIDAK dikenali lagi, profil terlepas dari " +
                "akun cloud (orphan), atau save DITIMPA salinan server. " +
                "FSID di dalam save juga punya berkas pendamping " +
                "FSACCOUNTID yang TIDAK diubah aplikasi — mengubah satu " +
                "tanpa yang lain pasti inkonsisten. Risiko sepenuhnya " +
                "ditanggung pengguna.\n\n" +
                "Sangat disarankan membackup file gamestatus.bin asli " +
                "dulu sebelum melanjutkan.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Ubah Identitas",
            onPositive = { showHcr2GeneralWarningThenSave() },
        )
    }

    // ---------------------------------------------------------------
    // Aksi terbimbing Hybrid Animals (delta editor).
    // ---------------------------------------------------------------

    /**
     * Atur Gems: dialog angka untuk SHORT GEMS di berkas
     * General/general_ (mata uang toko — TERBUKTI dari kode:
     * GetGlobalShort/SetGlobalShort "GEMS"). Batas int16
     * disebut eksplisit; nilai > 32767 DITOLAK fail-closed
     * (game akan membacanya negatif) — tidak ada yang
     * ditahan. Nilai sah ditahan sebagai Op.SetShort.
     */
    private fun stageHybridGems() {
        val file = SaveStore.file
        if (file == null || !file.isHybridAnimals || file.fileName != "general_") {
            toast("Buka berkas general_ (folder General) dulu")
            return
        }
        val doc = file.hybridDoc ?: return
        val current = hybridStagedValue(file, "GEMS")?.toIntOrNull()
            ?: HybridAnimalsSave.getShort(doc, "default", "GEMS")
            ?: file.entries.firstOrNull { it.key == "hybrid/default/GEMS" }
                ?.let { (it.editedText ?: it.rawValue).toIntOrNull() }
            ?: 0
        val input = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(current.toString())
            setSingleLine()
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
            addView(
                TextView(this@MainActivity).apply {
                    text = "GEMS disimpan game sebagai int16 (SHORT): nilai sah " +
                        "0..32767. Nilai di atas 32767 akan dibaca game sebagai " +
                        "angka NEGATIF, jadi ditolak di sini."
                },
            )
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Atur Gems (general_)")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan") { _, _ ->
                val v = input.text.toString().toIntOrNull()
                if (v == null || v < 0) {
                    toast("Jumlah Gems tidak valid — tidak ada yang ditahan")
                } else if (v > 32767) {
                    AlertDialog.Builder(this)
                        .setTitle("Ditolak: melebihi batas int16")
                        .setMessage(
                            "GEMS adalah SHORT int16 — nilai maksimum 32767. " +
                                "Nilai $v akan meluap dan dibaca game sebagai " +
                                "angka negatif. Tidak ada perubahan yang ditahan."
                        )
                        .setPositiveButton("Mengerti", null)
                        .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
                } else {
                    stageHybridOp(
                        file,
                        HybridAnimalsSave.Op.SetShort("default", "GEMS", v),
                        "Gems ditahan: $v — tekan Simpan File untuk menulis",
                    )
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /**
     * Atur Level Pemain: dialog angka untuk LONG
     * new_playerLevel di berkas general slot. Label JUJUR:
     * HP pemain tidak disimpan di save — game menurunkan
     * HP maks dari level (GetHpMaxPlayer), jadi menaikkan
     * level adalah satu-satunya jalur "nyawa" dari save;
     * tidak ada entri HP langsung dan tidak dibuatkan.
     */
    private fun stageHybridLevel() {
        val file = SaveStore.file
        if (file == null || !file.isHybridAnimals || file.fileName != "general") {
            toast("Buka berkas general (folder slot) dulu")
            return
        }
        val doc = file.hybridDoc ?: return
        val current = hybridStagedValue(file, "new_playerLevel")?.toIntOrNull()
            ?: HybridAnimalsSave.getLong(doc, "default", "new_playerLevel")
            ?: 1
        val input = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(current.toString())
            setSingleLine()
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
            addView(
                TextView(this@MainActivity).apply {
                    text = "HP pemain TIDAK disimpan di save — game menurunkan " +
                        "HP maks dari level ini. Menaikkan level menaikkan HP " +
                        "maks secara tidak langsung; tidak ada edit HP langsung."
                },
            )
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Atur Level Pemain (general)")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan") { _, _ ->
                val v = input.text.toString().toIntOrNull()
                if (v == null || v < 1 || v > 999999) {
                    toast("Level tidak valid (sah: 1..999999) — tidak ada yang ditahan")
                } else {
                    stageHybridOp(
                        file,
                        HybridAnimalsSave.Op.SetLong("default", "new_playerLevel", v),
                        "Level pemain ditahan: $v — tekan Simpan File untuk menulis",
                    )
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /** Pemilih spesies bersama (127: Default + Premium berlabel asal). */
    private fun showHybridSpeciesPicker(
        title: String,
        onPick: (String) -> Unit,
    ) {
        val rows = HybridAnimalsSave.ALL_SPECIES.map { sp ->
            DialogRow(
                sp,
                if (sp in HybridAnimalsSave.SPECIES_PREMIUM) {
                    "Premium"
                } else {
                    "Default"
                },
            )
        }
        showListDialog(title, "127 spesies dari katalog game", rows, scrollKey = "picker:hybrid-species") { idx ->
            onPick(HybridAnimalsSave.ALL_SPECIES[idx])
        }
    }

    /**
     * Set nilai entri string Hybrid yang SUDAH ada lewat
     * editedText (jalur edit biasa); bila entri belum ada,
     * tahan sebagai Op.SetString.
     */
    private fun setHybridStringEntry(file: SaveFile, key: String, value: String) {
        val entry = file.entries.firstOrNull { it.key == "hybrid/default/$key" }
        if (entry != null) {
            entry.editedText = value
            refreshList()
            toast("$key ditahan: $value — tekan Simpan File untuk menulis")
        } else {
            stageHybridOp(
                file,
                HybridAnimalsSave.Op.SetString("default", key, value),
                "$key ditahan: $value — tekan Simpan File untuk menulis",
            )
        }
    }

    /**
     * Ganti Wujud Pemain: pilih parent (parent0 / parent1)
     * lalu spesies dari katalog 127. creatureName tetap
     * entri teks bebas biasa.
     */
    private fun showHybridParentPicker() {
        val file = SaveStore.file
        if (file == null || !file.isHybridAnimals || file.fileName != "general") {
            toast("Buka berkas general (folder slot) dulu")
            return
        }
        fun currentOf(key: String): String =
            hybridStagedValue(file, key)
                ?: file.entries.firstOrNull { it.key == "hybrid/default/$key" }
                    ?.let { it.editedText ?: it.rawValue }
                ?: "?"
        val rows = listOf(
            DialogRow("Parent 1 (parent0)", "sekarang: ${currentOf("parent0")}"),
            DialogRow("Parent 2 (parent1)", "sekarang: ${currentOf("parent1")}"),
        )
        showListDialog("Ganti Wujud Pemain", "Pilih induk yang diganti", rows) { idx ->
            val key = if (idx == 0) "parent0" else "parent1"
            showHybridSpeciesPicker("Pilih spesies untuk $key") { sp ->
                setHybridStringEntry(file, key, sp)
            }
        }
    }

    /**
     * Tambah Companion: pilih spesies A + B dari katalog
     * 127, lalu nama + level. Bila berkas yang dibuka
     * adalah active_companions sendiri, operasi DITAHAN
     * (Op.AddCompanion, ditulis saat Simpan File). Bila
     * berkas slot lain yang dibuka, berkas pendamping
     * active_companions di folder yang sama ditulis
     * LANGSUNG sesudah konfirmasi (dengan backup) —
     * resep berkas TERBUKTI dari kode game.
     */
    private fun showHybridCompanionFlow() {
        val file = SaveStore.file
        if (file == null || !file.isHybridAnimals || file.fileName == "general_") {
            toast("Buka berkas Hybrid Animals di folder slot dulu")
            return
        }
        showHybridSpeciesPicker("Companion — pilih spesies A") { spA ->
            showHybridSpeciesPicker("Companion — pilih spesies B") { spB ->
                showHybridCompanionForm(file, spA, spB)
            }
        }
    }

    private fun showHybridCompanionForm(
        file: SaveFile,
        spA: String,
        spB: String,
    ) {
        val nameInput = EditText(this).apply {
            setText("$spA-$spB")
            setSingleLine()
        }
        val levelInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText("1")
            setSingleLine()
        }
        val staged = file.fileName == "active_companions"
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
            addView(
                TextView(this@MainActivity).apply {
                    text = if (staged) {
                        "Companion ditahan di berkas ini dan ditulis saat kamu " +
                            "menekan Simpan File."
                    } else {
                        "Berkas active_companions di folder slot yang sama akan " +
                            "ditulis LANGSUNG (dibuat bila belum ada; berkas lama " +
                            "dibackup lebih dulu). Berkas yang sedang dibuka " +
                            "tidak berubah."
                    }
                },
            )
            addView(
                TextView(this@MainActivity).apply {
                    text = "Nama companion:"
                },
            )
            addView(nameInput)
            addView(
                TextView(this@MainActivity).apply {
                    text = "Level awal:"
                },
            )
            addView(levelInput)
        }
        AlertDialog.Builder(this)
            .setTitle("Companion baru: $spA x $spB")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton(if (staged) "Tahan" else "Tulis Sekarang") { _, _ ->
                val name = nameInput.text.toString().trim()
                    .ifEmpty { "$spA-$spB" }
                val level = levelInput.text.toString().toIntOrNull()
                if (level == null || level < 1) {
                    toast("Level companion tidak valid — dibatalkan")
                } else {
                    val op = HybridAnimalsSave.Op.AddCompanion(spA, spB, name, level)
                    if (staged) {
                        stageHybridOp(
                            file, op,
                            "Companion ditahan: $name ($spA x $spB) — tekan Simpan File",
                        )
                    } else {
                        writeHybridCompanionSibling(op)
                    }
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /** Backup byte berkas pendamping ke folder backup aplikasi. */
    private fun hybridBackupSibling(name: String, bytes: ByteArray) {
        try {
            val dir = File(getExternalFilesDir(null), "backups")
            if (!dir.exists()) dir.mkdirs()
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            File(dir, "$name.$stamp.bak").writeBytes(bytes)
        } catch (e: Exception) {
            // Backup gagal tidak membatalkan penulisan — jalur
            // yang sama seperti sinkron pendamping Homescapes.
        }
    }

    /**
     * Tulis Op.AddCompanion ke berkas pendamping
     * active_companions di folder slot yang sama dengan
     * berkas yang dibuka (root: RootHelper; pemilih berkas:
     * siblingDocumentUri). Fail-closed: berkas pendamping
     * yang ada tapi tidak terparse -> batal; lewat pemilih
     * berkas, berkas yang belum ada tidak bisa dibuat ->
     * batal dengan saran membuka lewat Pilih Game (Root).
     */
    private fun writeHybridCompanionSibling(op: HybridAnimalsSave.Op.AddCompanion) {
        Thread {
            try {
                val rootPath = SaveStore.rootPath
                if (rootPath != null) {
                    val dir = File(rootPath).parent
                        ?: throw IllegalStateException("folder berkas tidak dikenal")
                    val path = "$dir/active_companions"
                    val orig = RootHelper.readBytes(path)
                    val doc = if (orig != null) {
                        HybridAnimalsSave.parse(orig)
                            ?: throw IllegalStateException(
                                "active_companions yang ada tidak bisa dibaca — dibatalkan"
                            )
                    } else {
                        HybridAnimalsSave.Doc(emptyList())
                    }
                    val out = HybridAnimalsSave.serialize(
                        HybridAnimalsSave.applyOps(doc, listOf(op))
                    )
                    if (HybridAnimalsSave.parse(out) == null) {
                        throw IllegalStateException("verifikasi hasil gagal — dibatalkan")
                    }
                    if (orig != null) hybridBackupSibling("active_companions", orig)
                    if (!RootHelper.writeBytes(path, out, cacheDir)) {
                        throw IllegalStateException("tidak bisa menulis via root")
                    }
                } else {
                    val uri = documentUri
                        ?: throw IllegalStateException("lokasi berkas tidak dikenal")
                    val sib = siblingDocumentUri(uri, "active_companions")
                        ?: throw IllegalStateException("lokasi pendamping tidak dikenal")
                    val orig = try {
                        contentResolver.openInputStream(sib)?.use { it.readBytes() }
                    } catch (e: Exception) {
                        null
                    } ?: throw IllegalStateException(
                        "active_companions belum ada dan tidak bisa dibuat lewat " +
                            "pemilih berkas — buka folder slot lewat Pilih Game (Root)"
                    )
                    val doc = HybridAnimalsSave.parse(orig)
                        ?: throw IllegalStateException(
                            "active_companions yang ada tidak bisa dibaca — dibatalkan"
                        )
                    val out = HybridAnimalsSave.serialize(
                        HybridAnimalsSave.applyOps(doc, listOf(op))
                    )
                    if (HybridAnimalsSave.parse(out) == null) {
                        throw IllegalStateException("verifikasi hasil gagal — dibatalkan")
                    }
                    hybridBackupSibling("active_companions", orig)
                    contentResolver.openOutputStream(sib, "wt")?.use { o ->
                        o.write(out)
                    } ?: throw IllegalStateException("tidak bisa menulis berkas pendamping")
                }
                runOnUiThread {
                    toast("Companion ditambahkan ke active_companions: ${op.name}")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    toast("Gagal menambah companion: ${e.message}")
                }
            }
        }.start()
    }

    /**
     * Pasang Perk ke Slot: pilih slot (A/B — hanya dua yang
     * dibaca game), pilih perk dari katalog 33, lalu level
     * perknya. Menahan Op.SetShort (level perk_<id>) +
     * Op.SetPerkSlot sekaligus.
     */
    private fun showHybridPerkSlotPicker() {
        val file = SaveStore.file
        if (file == null || !file.isHybridAnimals || file.fileName != "perks") {
            toast("Buka berkas perks (folder slot) dulu")
            return
        }
        val doc = file.hybridDoc ?: return
        fun occupant(slot: String): String {
            val staged = file.hybridOps.filterIsInstance<HybridAnimalsSave.Op.SetPerkSlot>()
                .lastOrNull { it.slot == slot }?.perkId
            return staged
                ?: HybridAnimalsSave.getString(doc, "default", "perk_slot_$slot")
                ?: "(kosong)"
        }
        val slotRows = HybridAnimalsSave.PERK_SLOTS.map { slot ->
            DialogRow("Slot $slot", "terpasang: ${occupant(slot)}")
        }
        showListDialog("Pasang Perk ke Slot", "Pilih slot perk", slotRows) { sIdx ->
            val slot = HybridAnimalsSave.PERK_SLOTS[sIdx]
            val perkRows = HybridAnimalsSave.PERK_IDS.map { id ->
                val lvl = HybridAnimalsSave.getShort(doc, "default", id)
                DialogRow(id, if (lvl != null) "level saat ini: $lvl" else "belum punya level")
            }
            showListDialog("Pilih perk untuk slot $slot", "33 perk dari katalog game", perkRows, scrollKey = "picker:hybrid-perk") { pIdx ->
                val perkId = HybridAnimalsSave.PERK_IDS[pIdx]
                showHybridPerkLevelForm(file, slot, perkId)
            }
        }
    }

    private fun showHybridPerkLevelForm(file: SaveFile, slot: String, perkId: String) {
        val doc = file.hybridDoc ?: return
        val current = hybridStagedValue(file, perkId)?.toIntOrNull()
            ?: HybridAnimalsSave.getShort(doc, "default", perkId)
            ?: 1
        val input = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(current.toString())
            setSingleLine()
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
            addView(
                TextView(this@MainActivity).apply {
                    text = "Level untuk $perkId (SHORT int16, sah 0..32767):"
                },
            )
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Pasang $perkId ke slot $slot")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan") { _, _ ->
                val v = input.text.toString().toIntOrNull()
                if (v == null || v < 0 || v > 32767) {
                    toast("Level perk tidak valid — tidak ada yang ditahan")
                } else {
                    val withLevel = withHybridOps(
                        file,
                        file.hybridOps.filterNot {
                            it is HybridAnimalsSave.Op.SetShort && it.key == perkId
                        } + HybridAnimalsSave.Op.SetShort("default", perkId, v),
                    )
                    stageHybridOp(
                        withLevel,
                        HybridAnimalsSave.Op.SetPerkSlot(slot, perkId),
                        "$perkId lvl $v terpasang di slot $slot (tertahan) — tekan Simpan File",
                    )
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /**
     * Tambah Bangunan (PERCOBAAN): sisip objek chunk baru
     * (rumah/struktur katalog vendor) ke berkas
     * ClumpedChunks yang dibuka. Resep enkoding TERBUKTI
     * dari objek asli (codec item + _rot + numObjects),
     * tetapi PENAMBAHAN objek baru belum pernah diuji muat
     * di game — dialog konfirmasi terkuat wajib dibaca.
     * shack_id rumah = terbesar di berkas + 1 (lokal);
     * penghitung id di berkas general TIDAK disentuh.
     */
    private fun showHybridBuildingFlow() {
        val file = SaveStore.file
        if (file == null || !file.isHybridAnimals ||
            !file.fileName.startsWith("ClumpedChunks")
        ) {
            toast("Buka berkas ClumpedChunks (folder slot) dulu")
            return
        }
        val doc = file.hybridDoc ?: return
        val chunkSegs = doc.segments.filter { it.name.startsWith("chunk(") }
        if (chunkSegs.isEmpty()) {
            toast("Berkas ini tidak punya segmen chunk")
            return
        }
        val segRows = chunkSegs.map { seg ->
            val objects = seg.shorts.filter { it.first.endsWith("_numObjects") }
                .sumOf { it.second }
            DialogRow(seg.name, "$objects objek")
        }
        showListDialog(
            "Tambah Bangunan (Percobaan)",
            "Pilih segmen chunk tempat bangunan disisipkan",
            segRows,
        ) { sIdx ->
            showHybridBuildingTileForm(file, chunkSegs[sIdx].name)
        }
    }

    private fun showHybridBuildingTileForm(file: SaveFile, segment: String) {
        val doc = file.hybridDoc ?: return
        val seg = HybridAnimalsSave.segmentOrNull(doc, segment) ?: return
        val tiles = seg.shorts.filter { it.first.endsWith("_numObjects") }
            .map { it.first.removeSuffix("_numObjects") to it.second }
        val xInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            hint = "0..9"
            setSingleLine()
        }
        val zInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            hint = "0..9"
            setSingleLine()
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
            addView(
                TextView(this@MainActivity).apply {
                    text = "Ubin tujuan di $segment (kisi chunk 0..9 x 0..9). " +
                        "Ubin terisi saat ini: " +
                        tiles.joinToString(", ") { "${it.first} (${it.second})" }
                            .ifEmpty { "(belum ada)" }
                },
            )
            addView(
                TextView(this@MainActivity).apply { text = "X ubin:" },
            )
            addView(xInput)
            addView(
                TextView(this@MainActivity).apply { text = "Z ubin:" },
            )
            addView(zInput)
        }
        AlertDialog.Builder(this)
            .setTitle("Pilih ubin bangunan")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Lanjut") { _, _ ->
                val x = xInput.text.toString().toIntOrNull()
                val z = zInput.text.toString().toIntOrNull()
                if (x == null || z == null || x !in 0..9 || z !in 0..9) {
                    toast("Koordinat ubin tidak valid (sah: 0..9) — dibatalkan")
                } else {
                    showHybridBuildingPicker(file, segment, x, z)
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    private fun showHybridBuildingPicker(
        file: SaveFile,
        segment: String,
        tileX: Int,
        tileZ: Int,
    ) {
        val houseRows = HybridAnimalsSave.HOUSES.map { (name, price) ->
            DialogRow(name, "Rumah — $price gems di toko")
        }
        val structRows = HybridAnimalsSave.STRUCTURES.map { (name, price) ->
            DialogRow(name, "Struktur kustom — $price gems di toko")
        }
        val rows = houseRows + structRows
        showListDialog(
            "Pilih bangunan / struktur",
            "Katalog vendor game (harga hanya keterangan)",
            rows,
            scrollKey = "picker:hybrid-building",
        ) { idx ->
            val house = idx < houseRows.size
            val itemId = if (house) {
                HybridAnimalsSave.HOUSES[idx].first
            } else {
                HybridAnimalsSave.STRUCTURES[idx - houseRows.size].first
            }
            RichDialog.show(
                activity = this,
                title = "PERCOBAAN — tambah bangunan?",
                message = "Menyisipkan \"$itemId\" sebagai objek chunk baru di " +
                    "$segment ubin $tileX,$tileZ.\n\n" +
                    "Status resep: INDIKASI KUAT. Enkoding objeknya " +
                    "terbukti dari objek asli di save, tetapi penambahan " +
                    "objek BARU belum pernah diuji muat di game — game " +
                    "bisa saja mengabaikan atau menolaknya. Untuk rumah, " +
                    "shack_id diisi nilai terbesar di berkas ini + 1; " +
                    "penghitung id di berkas general TIDAK disentuh. " +
                    "Sangat disarankan membackup berkas chunk ini dulu. " +
                    "Perubahan ditahan dan baru ditulis saat Simpan File.",
                negativeLabel = "Batal",
                positiveLabel = "Tahan (Percobaan)",
                onPositive = {
                    stageHybridOp(
                        file,
                        HybridAnimalsSave.Op.AddBuilding(segment, tileX, tileZ, itemId, house),
                        "Bangunan ditahan: $itemId di $tileX,$tileZ — tekan Simpan File",
                    )
                },
            )
        }
    }

    /**
     * Dialog peringatan HCR2 (v1.41.0), langkah 2
     * (umum): tampil SATU KALI per aksi simpan berkas
     * HCR2 yang diedit — isi = fakta audit flag
     *  : save diunggah ke
     * cloud Fingersoft tiap sinkronisasi, flag akun
     * murni server-side dan tidak terlihat dari
     * berkas, nilai ekstrem bisa terdeteksi dari
     * perbandingan antar-sinkronisasi, dan kandidat
     * segel integritas di dalam save (f352/f420/blok
     * f400-407/f514) TIDAK disentuh aplikasi sama
     * sekali (tidak ditampilkan di editor) sehingga
     * risiko deteksi integritas belum tertutup.
     */
    private fun showHcr2GeneralWarningThenSave() {
        RichDialog.show(
            activity = this,
            title = "Simpan Save HCR2 yang Diedit?",
            message = "Save Hill Climb Racing 2 ini akan ditulis dengan " +
                "editmu.\n\n" +
                "PERINGATAN: save diunggah ke cloud Fingersoft (FSID / " +
                "GameData) dan nama + status tersinkron ke server. " +
                "Flag akun bersifat MURNI server-side — tidak ada " +
                "penanda lokal yang bisa diperiksa dari berkas, dan " +
                "server bisa membandingkan loncatan nilai antar-" +
                "sinkronisasi. Editlah secara wajar dan konsisten " +
                "dengan statistik akun.\n\n" +
                "Kandidat segel integritas di dalam save TIDAK " +
                "disentuh aplikasi (tidak ditampilkan di editor), " +
                "tetapi sifatnya belum teridentifikasi — risiko " +
                "deteksi integritas belum tertutup sepenuhnya.\n\n" +
                "Tulis file saat game TERTUTUP penuh supaya tidak " +
                "ditimpa sesi yang sedang berjalan.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Simpan",
            onPositive = { saveFileConfirmed() },
        )
    }

    /**
     * Gerbang peringatan TERKUAT kedua untuk tombol
     * tag segmentasi (v1.52.0): penulisan ulang tag
     * tertahan -> dialog wajib SATU KALI per aksi
     * simpan, sebelum rantai dialog CoM/Perang dan
     * sebelum apa pun ditulis (pola dialog ID Akun).
     * Isinya pengulangan jujur yang sama seperti di
     * tombolnya: kosmetik lokal, tag diberikan
     * server, kemungkinan ditimpa saat sinkron.
     */
    private fun confirmTagThenSave(file: SaveFile) {
        if (file.isSimCity && file.simCityTagRewrite) {
            RichDialog.show(
                activity = this,
                title = "⚠ Tetap Tulis Ulang Tag FraudUser?",
                message = "Save ini akan ditulis dengan tag segmentasi lokal " +
                    "diubah dari \"FraudUser\" menjadi \"NonFraudUser\".\n\n" +
                    "PERINGATAN TERKUAT (pengulangan terakhir): ini " +
                    "KOSMETIK LOKAL pada berkas cache — tag diberikan " +
                    "server, kemungkinan besar DITIMPA saat sinkron, " +
                    "dokumen hasil edit bisa tidak cocok dengan profil " +
                    "server, dan status FraudUser-mu di server TIDAK " +
                    "berubah. Tombol ini BUKAN penghapus flag.\n\n" +
                    "Tulis file saat game TERTUTUP penuh. Risiko " +
                    "sepenuhnya ditanggung pengguna.",
                negativeLabel = "Batal",
                positiveLabel = "Tetap Tulis",
                onPositive = { confirmComWarThenSave(file) },
            )
            return
        }
        confirmComWarThenSave(file)
    }

    /**
     * Dialog risiko entri Poin Kontes Wali Kota
     * (v1.40.0): entri diedit -> peringatan WAJIB satu
     * kali per aksi simpan (pola dialog ID Akun) —
     * papan peringkat CoM berasal dari server dan
     * belum terbukti skor tampil dibaca dari salinan
     * lokal. Lolos -> lanjut ke pemeriksaan Poin
     * Perang, lalu simpan.
     */
    private fun confirmComWarThenSave(file: SaveFile) {
        val comEntry = file.entries.firstOrNull { it.key == "scComPoints" }
        if (file.isSimCity && comEntry != null && comEntry.isDirty) {
            RichDialog.show(
                activity = this,
                title = "Ubah Poin Kontes Wali Kota?",
                message = "Poin Kontes Wali Kota akan diubah dari ${comEntry.rawValue} " +
                    "menjadi ${comEntry.editedText ?: comEntry.rawValue}. Ketiga " +
                    "salinan lokalnya (doc12 f69.3 + f81 dan doc13 f17) ditulis " +
                    "sekaligus supaya tetap sama.\n\n" +
                    "PERINGATAN: papan peringkat Kontes Wali Kota berasal dari " +
                    "server — belum terbukti skor yang tampil dibaca dari salinan " +
                    "lokal ini. Server bisa menimpa atau menolak nilai ini. " +
                    "Risiko ditanggung pengguna.",
                negativeLabel = "Batal",
                positiveLabel = "Tetap Ubah",
                onPositive = { confirmWarThenSave(file) },
            )
            return
        }
        confirmWarThenSave(file)
    }

    /**
     * Dialog risiko entri Poin Perang (v1.40.0):
     * perang klub disinkronkan ke server — pola
     * peringatan yang sama dengan CoM di atas.
     */
    private fun confirmWarThenSave(file: SaveFile) {
        val warEntry = file.entries.firstOrNull { it.key == "scWarPoints" }
        if (file.isSimCity && warEntry != null && warEntry.isDirty) {
            RichDialog.show(
                activity = this,
                title = "Ubah Poin Perang?",
                message = "Poin perang kumulatif akan diubah dari ${warEntry.rawValue} " +
                    "menjadi ${warEntry.editedText ?: warEntry.rawValue}. Hanya " +
                    "doc12 f96.46 yang ditulis — peringkat dan ambang peringkat " +
                    "berikutnya dipelihara game dari poin ini.\n\n" +
                    "PERINGATAN: Perang Klub disinkronkan ke server; server bisa " +
                    "menimpa nilai ini. Risiko ditanggung pengguna.",
                negativeLabel = "Batal",
                positiveLabel = "Tetap Ubah",
                onPositive = { saveFileConfirmed() },
            )
            return
        }
        saveFileConfirmed()
    }

    /** Isi [saveFile] sesudah pemeriksaan awal (+ dialog ID Akun bila perlu). */
    private fun saveFileConfirmed() {
        val file = SaveStore.file
        val uri = documentUri
        val rootPath = SaveStore.rootPath
        if (file == null || (uri == null && rootPath == null)) {
            toast("Buka file dulu")
            return
        }
        // SimCity (v1.27.0): tanpa kunci segel (appdata.i3d
        // folder yang sama tidak terbaca saat file dibuka),
        // menyimpan DITOLAK sebelum apa pun dirakit — file
        // tanpa segel baru pasti gagal autentikasi game.
        // build juga melempar pesan yang sama sebagai
        // pertahanan berlapis.
        if ((file.isSimCity || file.isSimCityPb) && SaveStore.simCitySealKey == null) {
            toast(SimCitySeal.KEY_MISSING_MESSAGE)
            return
        }
        try {
            val plain = file.toPlainBytes()
            // Encrypt: Sniper pakai Guid pemain; Citampi pakai key/IV/
            // seed asli file; Tahu/Food Truck pakai key slot-nya.
            // Verifikasi di memori dulu sebelum file disentuh. Game
            // lain: encrypt lalu decrypt harus menghasilkan plaintext
            // yang sama persis. Sniper: banding BYTE file hasil
            // encrypt-ulang (lihat SniperCrypto.verifySave) — teks
            // JSON tidak bisa dibandingkan karena Rust (serde_json)
            // dan Kotlin (org.json) memformat angka yang sama secara
            // berbeda (mis. 0.000001 vs 1e-6).
            val cipher: ByteArray = if (file.isSniper) {
                val dec = SaveStore.sniper
                    ?: run { toast("Data Sniper hilang — buka ulang file"); return }
                val c = SniperCrypto.encrypt(plain, dec.guid, dec.version)
                    ?: run { toast("Encrypt gagal"); return }
                if (!SniperCrypto.verifySave(c, dec.guid, dec.version)) {
                    toast("Verifikasi encrypt gagal — file TIDAK ditulis")
                    return
                }
                c
            } else if (file.isCitampi) {
                val dec = SaveStore.citampi
                    ?: run { toast("Data Citampi hilang — buka ulang file"); return }
                CitampiCrypto.encrypt(plain, dec.key, dec.iv, dec.seed)
                    ?: run { toast("Encrypt gagal"); return }
            } else if (file.isToe3) {
                // Plaintext XML — tanpa encrypt; verifikasi round-trip
                // parse+build di memori sebelum file disentuh.
                val text = String(plain, Charsets.UTF_8)
                val parsed = Toe3Prefs.parse(text)
                if (parsed == null || Toe3Prefs.build(parsed) != text) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isGame2048) {
                // Plaintext XML 2048 — tanpa encrypt; verifikasi
                // round-trip parse+build di memori seperti ToE3.
                val text = String(plain, Charsets.UTF_8)
                val parsed = Toe3Prefs.parse(text)
                if (parsed == null || Toe3Prefs.build(parsed) != text) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isEc2) {
                // Plaintext XML EC2 — verifikasi round-trip parse +
                // deteksi obfuscate di memori sebelum file disentuh.
                val text = String(plain, Charsets.UTF_8)
                val parsed = Toe3Prefs.parse(text)
                if (parsed == null || !Ec2Save.isEc2(parsed) || Toe3Prefs.build(parsed) != text) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isEc2Journal) {
                // Jurnal offline EC2 — plaintext JSON; verifikasi
                // parse (checksum SHA-256) + rakit ulang dari Doc
                // hasil parse harus sama persis dengan byte yang
                // akan ditulis, sebelum file disentuh.
                val text = String(plain, Charsets.UTF_8)
                val parsed = Ec2Journal.parse(text)
                val editedBundle = file.entries
                    .firstOrNull { it.key == Ec2Journal.ENTRY_BUNDLE }?.editedText
                if (parsed == null ||
                    Ec2Journal.build(parsed, editedBundle) != text
                ) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isPou) {
                // Plaintext XML Pou — verifikasi round-trip parse di
                // memori sebelum file disentuh.
                val text = String(plain, Charsets.UTF_8)
                val parsed = PouSave.parse(text)
                if (parsed == null || !PouSave.isPou(parsed) || PouSave.buildRaw(parsed) != text) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isServisJaya) {
                val c = ServisJayaCrypto.encrypt(plain)
                    ?: run { toast("Encrypt gagal"); return }
                if (!ServisJayaCrypto.verifySave(c, plain)) {
                    toast("Verifikasi encrypt gagal — file TIDAK ditulis")
                    return
                }
                c
            } else if (file.isPcSimulator) {
                val c = PcSimulatorCrypto.encrypt(plain)
                    ?: run { toast("Encrypt gagal"); return }
                if (!PcSimulatorCrypto.verifySave(c, plain)) {
                    toast("Verifikasi encrypt gagal — file TIDAK ditulis")
                    return
                }
                c
            } else if (file.isGtaSa) {
                // Plaintext biner — tanpa encrypt; verifikasi parse
                // ulang (termasuk checksum) sebelum file disentuh.
                if (GtaSaSave.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isHybridAnimals) {
                // Biner SingleFile — tanpa encrypt; verifikasi parse
                // ulang ketat sebelum file disentuh.
                if (HybridAnimalsSave.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isCriminalCase) {
                val km = SaveStore.criminalCase
                    ?: run { toast("Data kunci Criminal Case hilang — buka ulang file"); return }
                val c = CriminalCaseCrypto.encrypt(plain, km)
                    ?: run { toast("Encrypt gagal"); return }
                if (!CriminalCaseCrypto.verifySave(c, km, plain)) {
                    toast("Verifikasi encrypt gagal — file TIDAK ditulis")
                    return
                }
                c
            } else if (file.isSimCity) {
                // File.pb utuh (gzip+protobuf) — tanpa encrypt;
                // verifikasi parse ulang ketat (termasuk CRC
                // member gzip) DAN segel HMAC-SHA1 hasil rakit
                // ulang (v1.27.0) sebelum file disentuh.
                if (SimCitySave.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                val key = SaveStore.simCitySealKey
                if (key == null || !SimCitySeal.verifyMainSave(plain, key)) {
                    toast("Verifikasi segel gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isSimCityPb) {
                // File.pb generik — verifikasi parse ulang
                // protobuf DAN segel HMAC-SHA1 hasil rakit
                // ulang (v1.27.0) sebelum file disentuh.
                if (SimCityPb.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                val key = SaveStore.simCitySealKey
                if (key == null || !SimCitySeal.verifyPbFile(plain, key)) {
                    toast("Verifikasi segel gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isSimCityIds) {
                // File ids — teks harus tetap berpola id.
                if (!SimCityIds.isIdsFile(plain)) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isHappyMall) {
                // save.dat utuh (header + zlib + XOR) — tanpa
                // encrypt tambahan; verifikasi parse ulang
                // ketat (termasuk SHA-256 payload).
                if (HappyMallSave.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isHappyMallAcct) {
                // acct.bin hanya-lihat: tidak ada edit yang
                // mungkin sampai ke sini, isi apa adanya.
                plain
            } else if (file.isDml) {
                // File DML utuh (header + zlib JSON) —
                // verifikasi parse ulang sebelum ditulis.
                if (DmlSave.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isHomescapes) {
                // File SaveGame.db utuh (JSON + NUL, XOR
                // keystream) — tanpa enkripsi tambahan;
                // verifikasi parse ulang ketat (satu NUL +
                // JSON valid + store dikenal) sebelum file
                // disentuh. Sinkron pendamping.bak/.buf
                // terjadi sesudah tulis utama (lihat
                // syncHomescapesCompanions).
                if (HomescapesSave.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isHomescapesTracking) {
                // File tracking utuh ([0x01] + gzip JSON +
                // slack) — tanpa enkripsi tambahan;
                // verifikasi parse ulang (gzip + CRC +
                // JSON valid) sebelum file disentuh.
                // Tidak ada sinkron pendamping.
                if (HomescapesFiles.parseTracking(file.fileName, plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isHomescapesPlxe) {
                // File PLXE utuh (kontainer + zlib blok
                // tersimpan ter-XOR) — verifikasi parse
                // ulang penuh (decrypt-balik: deskriptor
                // + un-XOR + inflate + isi valid) sebelum
                // file disentuh. Tidak ada sinkron
                // pendamping.
                if (HomescapesFiles.parsePlxe(file.fileName, plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isWarungLife) {
                // JSON polos — tanpa encrypt; verifikasi parse
                // ulang ketat (segmen mentah) sebelum file
                // disentuh.
                if (WarungLifeSave.parse(String(plain, Charsets.UTF_8)) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isBusCo) {
                // JSON polos — tanpa encrypt; verifikasi parse
                // ulang ketat (struktur BusCoSave) sebelum file
                // disentuh.
                if (BusCoSave.parse(String(plain, Charsets.UTF_8)) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isCooking) {
                // Berkas Cooking Fever utuh (codec Gear):
                // toPlainBytes SUDAH berkas final terseal
                // (CookingSave.build menghitung ulang
                // masker + word0 persis seperti game);
                // verifikasi ketiga cek muat game atas
                // hasil rakit ulang sebelum file disentuh.
                if (CookingSave.parse(file.fileName, plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isOrangSusah) {
                // Berkas Orang Susah Simulator utuh
                // (magic OSS2 + gzip + JSON): toPlainBytes
                // SUDAH berkas final; tanpa encrypt;
                // verifikasi parse ulang ketat (magic +
                // format + validasi semantik game) atas
                // hasil rakit ulang sebelum file disentuh.
                if (SaveFile.parseOrangSusah(file.fileName, plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isPvz2) {
                // Berkas Plants vs. Zombies 2 utuh
                // (RTON mentah + trailer DONE):
                // toPlainBytes SUDAH berkas final;
                // tanpa encrypt; verifikasi parse
                // ulang ketat (magic + versi + objclass
                // + struktur per jenis) atas hasil
                // rakit ulang sebelum file disentuh.
                if (SaveFile.parsePvz2(file.fileName, plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isPvz2Cdn) {
                // Berkas data CDN Plants vs. Zombies 2
                // utuh (RTON dialek CDN): toPlainBytes
                // SUDAH berkas final; tanpa encrypt;
                // verifikasi parse ulang ketat (magic +
                // versi + struktur + referensi string)
                // atas hasil rakit ulang sebelum file
                // disentuh (push95).
                if (SaveFile.parsePvz2Cdn(file.fileName, plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isI3d) {
                // appdata.i3d utuh (Adler-32 + payload) —
                // tanpa encrypt; verifikasi parse ulang
                // ketat (ukuran + Adler-32 + magic) sebelum
                // file disentuh. Hanya-lihat: praktis tidak
                // ada edit yang sampai ke sini.
                if (I3dSave.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isOtr) {
                // File config.dat OTR 2 utuh (kontainer
                // 2CFG + segel MD5) — tanpa encrypt;
                // verifikasi parse ulang ketat (magic +
                // framing + segel MD5 hasil rakit ulang)
                // sebelum file disentuh.
                if (OtrSave.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isHcr2) {
                // File gamestatus.bin utuh (header 136
                // byte + AES-256-CBC protobuf) — tanpa
                // enkripsi tambahan; verifikasi parse
                // ulang ketat (magic header + dekripsi
                // wadah + pindai protobuf) sebelum file
                // disentuh. Build sendiri sudah
                // memverifikasi dekripsi ulang +
                // baca-balik nilai di toPlainBytes.
                if (Hcr2Save.parse(plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else if (file.isSubway) {
                // Berkas model Subway: toPlainBytes SUDAH berkas final
                // terbungkus (SubwaySave.build mengenkripsi + verifikasi-diri);
                // verifikasi parse ulang ketat sebelum ditulis.
                if (SubwaySave.parse(file.fileName, plain) == null) {
                    toast("Verifikasi gagal — file TIDAK ditulis")
                    return
                }
                plain
            } else {
                TahuCrypto.encryptForFile(file.fileName, plain)
                    ?: run { toast("Encrypt gagal"); return }
            }
            // Sniper sudah diverifikasi di atas (banding byte file).
            // Servis Jaya sudah diverifikasi di atas (decrypt ulang + HMAC).
            // PC Simulator sudah diverifikasi di atas (decrypt ulang).
            // GTA SA sudah diverifikasi di atas (parse ulang + checksum).
            // ToE3 dan 2048 sudah diverifikasi di atas (round-trip parse+build).
            if (!file.isSniper && !file.isServisJaya && !file.isPcSimulator && !file.isToe3 && !file.isGame2048 && !file.isGtaSa && !file.isHybridAnimals && !file.isCriminalCase && !file.isSimCity && !file.isSimCityPb && !file.isSimCityIds && !file.isEc2 && !file.isEc2Journal && !file.isPou && !file.isHappyMall && !file.isHappyMallAcct && !file.isDml && !file.isHomescapes && !file.isHomescapesTracking && !file.isHomescapesPlxe && !file.isWarungLife && !file.isI3d && !file.isBusCo && !file.isOtr && !file.isHcr2 && !file.isSubway && !file.isCooking && !file.isOrangSusah && !file.isPvz2 && !file.isPvz2Cdn) {
                val check: ByteArray? = if (file.isCitampi) {
                    CitampiCrypto.decrypt(cipher)?.plain
                } else {
                    TahuCrypto.decryptForFile(file.fileName, cipher)
                }
                if (check == null || !check.contentEquals(plain)) {
                    toast("Verifikasi encrypt gagal — file TIDAK ditulis")
                    return
                }
            }
            // Backup file asli dulu ke folder backup aplikasi.
            val orig = SaveStore.originalBytes
            var backupInfo = ""
            if (orig != null) {
                val dir = File(getExternalFilesDir(null), "backups")
                if (!dir.exists()) dir.mkdirs()
                val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                val backup = File(dir, "${SaveStore.documentName}.$stamp.bak")
                backup.writeBytes(orig)
                backupInfo = " Backup: ${backup.absolutePath}"
            }
            if (rootPath != null) {
                // File dibuka via Pilih Game (root): tulis kembali
                // ke path game-nya langsung lewat su.
                if (!RootHelper.writeBytes(rootPath, cipher, cacheDir)) {
                    toast("Tidak bisa menulis file via root — file TIDAK ditulis")
                    return
                }
            } else {
                contentResolver.openOutputStream(uri!!, "wt")?.use { out ->
                    out.write(cipher)
                } ?: run { toast("Tidak bisa menulis file"); return }
            }
            // Homescapes: terapkan edit yang sama ke file
            // pendamping (.bak/.buf) di folder yang sama —
            // tanpa itu game bisa memulihkan keadaan lama
            // dari snapshot cadangan (permintaan user).
            val companionInfo = if (file.isHomescapes) {
                syncHomescapesCompanions(file, uri)
            } else {
                ""
            }
            // Cooking Fever: tulis byte yang sama ke
            // berkas pasangan slotnya (0<->1) — game
            // menyimpan dua salinan identik dan jatuh ke
            // pasangan bila satu slot ditolak, jadi
            // pasangan yang tertinggal bisa memulihkan
            // keadaan lama (pola sinkron pendamping
            // Homescapes).
            val cookingPairInfo = if (file.isCooking) {
                syncCookingPair(uri, cipher)
            } else {
                ""
            }
            // PvZ 2: berkas profil ditulis IDENTIK ke
            // trio pp.dat/snapshot (keadaan konsisten
            // game); local_profiles yang menyelesaikan
            // dunia menyinkronkan cermin wmed trio —
            // pola sinkron pendamping Cooking di atas.
            val pvz2SyncInfo = if (file.isPvz2) {
                when (file.pvz2Doc?.kind) {
                    Pvz2Save.Kind.PLAYER_INFO -> syncPvz2Trio(uri, cipher)
                    Pvz2Save.Kind.LOCAL_PROFILES -> syncPvz2WorldMirror(file, uri)
                    else -> ""
                }
            } else {
                ""
            }
            // Draf entri file ini sudah tersimpan — hapus supaya tidak
            // muncul lagi saat file dibuka ulang.
            if (orig != null) {
                DraftStore(File(filesDir, "drafts")).clearForFile(SaveStore.documentName, orig)
            }
            // Baseline baru = file yang baru tersimpan; parse ulang supaya
            // semua entri mencerminkan isi tersimpan (dan terverifikasi).
            SaveStore.originalBytes = cipher
            val reparsed = if (file.isSniper) {
                val dec = SaveStore.sniper
                    ?.let { SniperCrypto.decrypt(cipher, it.guid) }
                if (dec != null) SaveStore.sniper = dec
                dec?.let { SaveFile.parseSniper(SaveStore.documentName, it) }
            } else if (file.isCitampi) {
                val dec = CitampiCrypto.decrypt(cipher)
                if (dec != null) SaveStore.citampi = dec
                dec?.let { SaveFile.parseCitampi(SaveStore.documentName, it) }
            } else if (file.isToe3) {
                Toe3Prefs.parse(String(cipher, Charsets.UTF_8))
                    ?.let { SaveFile.parseToe3(SaveStore.documentName, it) }
            } else if (file.isGame2048) {
                Toe3Prefs.parse(String(cipher, Charsets.UTF_8))
                    ?.let { SaveFile.parseGame2048(SaveStore.documentName, it) }
            } else if (file.isEc2) {
                Toe3Prefs.parse(String(cipher, Charsets.UTF_8))
                    ?.let { Ec2Save.parse(it) }
                    ?.let { SaveFile.parseEc2(SaveStore.documentName, it) }
            } else if (file.isEc2Journal) {
                Ec2Journal.parse(String(cipher, Charsets.UTF_8))
                    ?.let { SaveFile.parseEc2Journal(SaveStore.documentName, it) }
            } else if (file.isPou) {
                PouSave.parse(String(cipher, Charsets.UTF_8))
                    ?.let { SaveFile.parsePou(SaveStore.documentName, it) }
            } else if (file.isServisJaya) {
                ServisJayaCrypto.decrypt(cipher)
                    ?.let { SaveFile.parseServisJaya(SaveStore.documentName, it) }
            } else if (file.isPcSimulator) {
                PcSimulatorCrypto.decrypt(cipher)
                    ?.let { SaveFile.parsePcSimulator(SaveStore.documentName, it) }
            } else if (file.isGtaSa) {
                GtaSaSave.parse(cipher)
                    ?.let { SaveFile.parseGtaSa(SaveStore.documentName, it) }
            } else if (file.isHybridAnimals) {
                HybridAnimalsSave.parse(cipher)
                    ?.let { SaveFile.parseHybrid(SaveStore.documentName, it) }
            } else if (file.isCriminalCase) {
                val km = SaveStore.criminalCase
                val dec = km?.let { CriminalCaseCrypto.decrypt(cipher, it) }
                dec?.let { SaveFile.parseCriminalCase(SaveStore.documentName, it) }
            } else if (file.isSimCity) {
                SimCitySave.parse(cipher)
                    ?.let { SaveFile.parseSimCity(SaveStore.documentName, it) }
            } else if (file.isSimCityPb) {
                SimCityPb.parse(cipher)
                    ?.let { SaveFile.parseSimCityPb(SaveStore.documentName, it) }
            } else if (file.isSimCityIds) {
                SaveFile.parseSimCityIds(SaveStore.documentName, String(cipher, Charsets.US_ASCII))
            } else if (file.isHappyMall) {
                HappyMallSave.parse(cipher)
                    ?.let { SaveFile.parseHappyMall(SaveStore.documentName, it) }
            } else if (file.isHappyMallAcct) {
                SaveFile.parseHappyMallAcct(SaveStore.documentName, cipher)
            } else if (file.isDml) {
                DmlSave.parse(cipher)
                    ?.let { SaveFile.parseDml(SaveStore.documentName, it) }
            } else if (file.isHomescapes) {
                HomescapesSave.parse(cipher)
                    ?.let { SaveFile.parseHomescapes(SaveStore.documentName, it) }
            } else if (file.isHomescapesTracking) {
                HomescapesFiles.parseTracking(SaveStore.documentName, cipher)
                    ?.let { SaveFile.parseHomescapesTracking(SaveStore.documentName, it) }
            } else if (file.isHomescapesPlxe) {
                HomescapesFiles.parsePlxe(SaveStore.documentName, cipher)
                    ?.let { SaveFile.parseHomescapesPlxe(SaveStore.documentName, it) }
            } else if (file.isWarungLife) {
                SaveFile.parseWarungLife(SaveStore.documentName, String(cipher, Charsets.UTF_8))
            } else if (file.isBusCo) {
                SaveFile.parseBusCo(SaveStore.documentName, String(cipher, Charsets.UTF_8))
            } else if (file.isCooking) {
                SaveFile.parseCooking(SaveStore.documentName, cipher)
            } else if (file.isOrangSusah) {
                SaveFile.parseOrangSusah(SaveStore.documentName, cipher)
            } else if (file.isPvz2) {
                SaveFile.parsePvz2(SaveStore.documentName, cipher)
            } else if (file.isPvz2Cdn) {
                SaveFile.parsePvz2Cdn(SaveStore.documentName, cipher)
            } else if (file.isI3d) {
                I3dSave.parse(cipher)
                    ?.let { SaveFile.parseI3d(SaveStore.documentName, it) }
            } else if (file.isOtr) {
                OtrSave.parse(cipher)
                    ?.let { SaveFile.parseOtr(SaveStore.documentName, it) }
            } else if (file.isHcr2) {
                Hcr2Save.parse(cipher)
                    ?.let { SaveFile.parseHcr2(SaveStore.documentName, it) }
            } else if (file.isSubway) {
                SubwaySave.parse(SaveStore.documentName, cipher)
                    ?.let { SaveFile.parseSubway(SaveStore.documentName, it) }
            } else {
                SaveFile.parse(SaveStore.documentName, cipher, file.keyName)
            }
            if (reparsed != null) SaveStore.file = reparsed
            refreshList()
            toast("Tersimpan.$backupInfo$companionInfo$cookingPairInfo$pvz2SyncInfo")
            // Push82: tawarkan berkas lain game yang sama
            // (daftar folder game tampil lagi bila masih
            // ada berkas lain di folder itu).
            maybeShowSiblingFiles()
        } catch (e: Exception) {
            toast("Gagal menyimpan: ${e.message}")
        }
    }

    /**
     * Sinkron file pendamping Homescapes sesudah file
     * utama tersimpan: SaveGame.db selalu ditemani
     * snapshot bergulir SaveGame.db.bak + SaveGame.db.buf
     * di folder yang sama (keadaan yang sama, selisih
     * hanya stempel waktu sesi — terbukti dari set save
     * user). Edit yang sama diterapkan PER FILE lewat
     * HomescapesSave.buildLenient (path yang tidak ada
     * di snapshot itu dilewati), supaya game tidak
     * memulihkan keadaan lama dari cadangan. Best-effort:
     * pendamping yang tidak ada / tidak terbaca /
     * tidak valid dilewati diam-diam; pendamping yang
     * isinya tidak berubah tidak ditulis ulang.
     * Mengembalikan catatan singkat untuk toast simpan.
     */
    private fun syncHomescapesCompanions(file: SaveFile, uri: Uri?): String {
        val edits = HomescapesSave.collectEdits(file.entries)
        if (edits.isEmpty()) return ""
        val opened = SaveStore.documentName
        val base = opened.removeSuffix(".bak").removeSuffix(".buf")
        val targets = listOf(base, "$base.bak", "$base.buf").filter { it != opened }
        val rootPath = SaveStore.rootPath
        var synced = 0
        for (target in targets) {
            try {
                if (rootPath != null) {
                    val dir = File(rootPath).parent ?: continue
                    val path = "$dir/$target"
                    val orig = RootHelper.readBytes(path) ?: continue
                    val doc = HomescapesSave.parse(orig) ?: continue
                    val out = HomescapesSave.buildLenient(doc, edits)
                    if (!out.contentEquals(orig) &&
                        RootHelper.writeBytes(path, out, cacheDir)
                    ) {
                        synced++
                    }
                } else if (uri != null) {
                    val sib = siblingDocumentUri(uri, target) ?: continue
                    val orig = contentResolver.openInputStream(sib)
                        ?.use { it.readBytes() } ?: continue
                    val doc = HomescapesSave.parse(orig) ?: continue
                    val out = HomescapesSave.buildLenient(doc, edits)
                    if (!out.contentEquals(orig)) {
                        contentResolver.openOutputStream(sib, "wt")?.use { o ->
                            o.write(out)
                        } ?: continue
                        synced++
                    }
                }
            } catch (e: Exception) {
                // Pendamping bermasalah dilewati — file utama
                // sudah tersimpan dan terverifikasi.
            }
        }
        return if (synced > 0) {
            " Sinkron ke $synced file pendamping (.bak/.buf)."
        } else {
            ""
        }
    }

    /**
     * Sinkron berkas pasangan slot Cooking Fever
     * sesudah berkas yang dibuka tersimpan: game
     * menulis dua salinan byte-identik per jenis
     * (0.save<->1.save, locs0<->locs1, dst.) dan
     * pemuatnya jatuh ke pasangan bila satu slot
     * ditolak — pasangan yang tertinggal berarti
     * keadaan lama bisa pulih. Byte yang BARU
     * tersimpan ([cipher]) ditulis persis sama ke
     * pasangan di folder yang sama. Best-effort:
     * pasangan yang tidak ada / tidak terbaca /
     * sudah identik dilewati diam-diam; kegagalan
     * pasangan tidak menggagalkan simpan utama yang
     * sudah terverifikasi. Mengembalikan catatan
     * singkat untuk toast simpan.
     */
    private fun syncCookingPair(uri: Uri?, cipher: ByteArray): String {
        val opened = SaveStore.documentName
        val pair = CookingSave.pairName(opened) ?: return ""
        val rootPath = SaveStore.rootPath
        return try {
            val written: Boolean
            if (rootPath != null) {
                val dir = File(rootPath).parent ?: return ""
                val path = "$dir/$pair"
                val orig = RootHelper.readBytes(path)
                written = if (orig != null && orig.contentEquals(cipher)) {
                    false
                } else {
                    RootHelper.writeBytes(path, cipher, cacheDir)
                }
            } else if (uri != null) {
                val sib = siblingDocumentUri(uri, pair) ?: return ""
                val orig = contentResolver.openInputStream(sib)
                    ?.use { it.readBytes() }
                written = if (orig != null && orig.contentEquals(cipher)) {
                    false
                } else {
                    contentResolver.openOutputStream(sib, "wt")?.use { o ->
                        o.write(cipher)
                    } != null
                }
            } else {
                written = false
            }
            if (written) " Pasangan slot $pair disinkronkan identik." else ""
        } catch (e: Exception) {
            // Pasangan bermasalah dilewati — file utama
            // sudah tersimpan dan terverifikasi.
            ""
        }
    }

    /**
     * Sinkron trio profil PvZ 2 sesudah berkas
     * PlayerInfo tersimpan: game memelihara pp.dat +
     * snapshot1.dat + snapshot2.dat sebagai keadaan
     * yang sama (pada save asli Kas pp.dat
     * byte-identik dengan snapshot2.dat; snapshot
     * yang tertinggal bisa memulihkan keadaan lama),
     * jadi byte yang BARU tersimpan ([cipher])
     * ditulis persis sama ke dua berkas trio lain
     * yang ADA di folder yang sama (yang tidak ada
     * tidak dibuatkan — pola best-effort sinkron
     * pasangan Cooking). Mengembalikan catatan
     * singkat untuk toast simpan.
     */
    private fun syncPvz2Trio(uri: Uri?, cipher: ByteArray): String {
        val opened = SaveStore.documentName
        val targets = listOf("pp.dat", "snapshot1.dat", "snapshot2.dat")
            .filter { it != opened }
        val rootPath = SaveStore.rootPath
        var synced = 0
        for (target in targets) {
            try {
                if (rootPath != null) {
                    val dir = File(rootPath).parent ?: continue
                    val path = "$dir/$target"
                    val orig = RootHelper.readBytes(path) ?: continue
                    if (orig.contentEquals(cipher)) continue
                    if (RootHelper.writeBytes(path, cipher, cacheDir)) synced++
                } else if (uri != null) {
                    val sib = siblingDocumentUri(uri, target) ?: continue
                    val orig = contentResolver.openInputStream(sib)
                        ?.use { it.readBytes() } ?: continue
                    if (orig.contentEquals(cipher)) continue
                    contentResolver.openOutputStream(sib, "wt")?.use { o ->
                        o.write(cipher)
                    } ?: continue
                    synced++
                }
            } catch (e: Exception) {
                // Trio bermasalah dilewati — file utama
                // sudah tersimpan dan terverifikasi.
            }
        }
        return if (synced > 0) {
            " Trio profil disinkronkan identik ke $synced berkas lain."
        } else {
            ""
        }
    }

    /**
     * Sinkron cermin dunia (wmed) PvZ 2 sesudah
     * local_profiles tersimpan: penyelesaian dunia
     * yang baru saja ditulis diterapkan ke wmed di
     * pp.dat + snapshot1.dat + snapshot2.dat folder
     * yang sama, supaya cermin profil konsisten
     * dengan WorldData (game memelihara keduanya;
     * entri cermin non-level dipertahankan oleh
     * [Pvz2Save.applyWorldMirror]). Best-effort:
     * berkas yang tidak ada / tidak terbaca / tidak
     * valid dilewati diam-diam; kegagalannya tidak
     * menggagalkan simpan utama yang sudah
     * terverifikasi. Mengembalikan catatan singkat
     * untuk toast simpan.
     */
    private fun syncPvz2WorldMirror(file: SaveFile, uri: Uri?): String {
        val worlds = Pvz2Save.completedWorldIds(file.pvz2Ops)
        if (worlds.isEmpty()) return ""
        val rootPath = SaveStore.rootPath
        var synced = 0
        for (target in listOf("pp.dat", "snapshot1.dat", "snapshot2.dat")) {
            try {
                if (rootPath != null) {
                    val dir = File(rootPath).parent ?: continue
                    val path = "$dir/$target"
                    val orig = RootHelper.readBytes(path) ?: continue
                    val doc = Pvz2Save.parse(target, orig) ?: continue
                    if (!Pvz2Save.applyWorldMirror(doc, worlds)) continue
                    val out = Pvz2Save.serialize(doc) ?: continue
                    if (out.contentEquals(orig)) continue
                    if (RootHelper.writeBytes(path, out, cacheDir)) synced++
                } else if (uri != null) {
                    val sib = siblingDocumentUri(uri, target) ?: continue
                    val orig = contentResolver.openInputStream(sib)
                        ?.use { it.readBytes() } ?: continue
                    val doc = Pvz2Save.parse(target, orig) ?: continue
                    if (!Pvz2Save.applyWorldMirror(doc, worlds)) continue
                    val out = Pvz2Save.serialize(doc) ?: continue
                    if (out.contentEquals(orig)) continue
                    contentResolver.openOutputStream(sib, "wt")?.use { o ->
                        o.write(out)
                    } ?: continue
                    synced++
                }
            } catch (e: Exception) {
                // Cermin bermasalah dilewati — file
                // utama sudah tersimpan dan
                // terverifikasi.
            }
        }
        return if (synced > 0) {
            " Cermin dunia (wmed) disinkronkan ke $synced berkas profil."
        } else {
            ""
        }
    }

    /** Dialog pilih item PC Simulator untuk ditambahkan ke itemData. */
    private fun showPcItemPicker() {
        val file = SaveStore.file
        if (file == null || !file.isPcSimulator) {
            toast("Buka file PC Simulator dulu")
            return
        }
        val items = PcSimulatorItems.DIRECT_ITEMS.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Tambah item ke save")
            .setItems(items) { _, which ->
                val sid = items[which]
                if (PcSimulatorItems.addItems(file, listOf(sid))) {
                    refreshList()
                    toast("Item ditambahkan: $sid — tekan Simpan File untuk menulis ke file")
                } else {
                    toast("Gagal menambahkan item")
                }
            }
            .setNegativeButton("Batal", null)
            .showFastScroll()
    }

    /** Konfirmasi spawn satu PC rakitan utuh ke itemData. */
    private fun confirmBuildPc() {
        val file = SaveStore.file
        if (file == null || !file.isPcSimulator) {
            toast("Buka file PC Simulator dulu")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Spawn PC rakitan utuh?")
            .setMessage("Menambahkan 11 item yang sudah terakit: Case ATX (Black) + motherboard ATX + CPU i5-8400 + Cooler + RAM 8GB x2 + GTX 1070 + PSU 500W + SSD 512GB + Cover kaca + Case Fan — tiap komponen tepat di posisi slotnya, tanpa kardus. PC ditaruh di samping item terakhirmu.")
            .setPositiveButton("Tambahkan") { _, _ ->
                if (PcSimulatorItems.buildPc(file)) {
                    refreshList()
                    toast("PC rakitan ditambahkan (11 item) — tekan Simpan File untuk menulis ke file")
                } else {
                    toast("Gagal menambahkan PC rakitan")
                }
            }
            .setNegativeButton("Batal", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /** Konfirmasi penuhi pertanian tambang: pasang semua rig + monitor sampai platform penuh. */
    private fun confirmBuildMining() {
        val file = SaveStore.file
        if (file == null || !file.isPcSimulator) {
            toast("Buka file PC Simulator dulu")
            return
        }
        val plan = PcSimulatorItems.miningFillPlan(file)
        if (plan == null) {
            toast("PC tambang hanya untuk save room 3 (rumah dua lantai)")
            return
        }
        if (plan[0] == 0) {
            toast("Area tambang sudah penuh (48 rig)")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Penuhi area tambang?",
            message = "Memasang ${plan[0]} rig tambang utuh sampai platform besar lantai atas PENUH (48 rig: 12 tumpukan x 4 tingkat bertumpuk seperti rak tambang). Tiap rig: frame Miner + motherboard Mini_ITX + CPU i7-14700K + Cooler + RAM 8GB x2 + RTX 3080 Ti x8 + PSU 2kW x2 + SSD 512GB berisi OS dan app EZ Mining — tiap komponen tepat di posisi slotnya. SETIAP rig — termasuk tingkat atas — tersambung ke monitornya sendiri: ${plan[1]} monitor dipasang di ${plan[2]} meja kendali baru (4 monitor per meja); bila slot meja habis, monitor sisanya ditaruh di lantai gang antar-tumpukan. Total ${plan[3]} item baru. Di game: nyalakan PC-nya lalu buka EZ Mining untuk mulai menambang. Hanya untuk save rumah dua lantai (room 3). Bila area atas masih berisi susunan lama yang berantakan, pakai tombol Tata Ulang Area Tambang dulu.",
            positiveLabel = "Penuhi",
            onPositive = {
                if (PcSimulatorItems.buildMiningRig(file)) {
                    refreshList()
                    toast("Area tambang dipenuhi (${plan[3]} item) — tekan Simpan File untuk menulis ke file")
                } else {
                    toast("Gagal memenuhi area tambang — khusus save room 3 (rumah dua lantai)")
                }
            },
            negativeLabel = "Batal",
        )
    }

    /** Konfirmasi tata ulang area tambang: buang isi zona platform atas, pasang pertanian penuh. */
    private fun confirmRearrangeMining() {
        val file = SaveStore.file
        if (file == null || !file.isPcSimulator) {
            toast("Buka file PC Simulator dulu")
            return
        }
        val plan = PcSimulatorItems.miningRearrangePlan(file)
        if (plan == null) {
            toast("Tata ulang area tambang hanya untuk save room 3 (rumah dua lantai)")
            return
        }
        val n = plan[0]
        val orphans = plan[1]
        val orphanMsg = if (orphans > 0) {
            " Selain itu $orphans entri yatim di lantai atas (monitor/SSD sisa yang tidak tersambung ke rig mana pun) ikut dibuang."
        } else {
            ""
        }
        RichDialog.show(
            activity = this,
            title = "Tata ulang area tambang?",
            message = "TINDAKAN INI MEMBUANG $n entri yang sekarang berada di area platform besar lantai atas — termasuk rig dan barang apa pun di sana — lalu memasang pertanian PENUH dari nol: 48 rig tambang + 48 monitor (satu per rig) + 12 meja kendali = 876 item.$orphanMsg Entri di luar area atas tidak disentuh. Perubahan belum tertulis sampai kamu menekan Simpan File.",
            positiveLabel = "Buang & Tata Ulang",
            onPositive = {
                if (PcSimulatorItems.rearrangeMiningArea(file)) {
                    refreshList()
                    toast("$n entri dibuang${if (orphans > 0) " + $orphans yatim" else ""} — area tambang ditata ulang penuh (876 item baru), tekan Simpan File untuk menulis ke file")
                } else {
                    toast("Gagal menata ulang area tambang")
                }
            },
            negativeLabel = "Batal",
        )
    }

    /** Konfirmasi rapikan area gaming: tata PC rakitan di luar zona tambang + pasang komponen lepas. */
    private fun confirmTidyGaming() {
        val file = SaveStore.file
        if (file == null || !file.isPcSimulator) {
            toast("Buka file PC Simulator dulu")
            return
        }
        val plan = PcSimulatorItems.gamingTidyPlan(file)
        if (plan == null) {
            toast("Tidak ada PC rakitan yang bisa dirapikan di luar area tambang")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Rapikan area gaming?",
            message = "Menata ${plan[0]} PC rakitan milikmu di luar area tambang menjadi deretan rapi sejajar di lantai areanya masing-masing (casing + seluruh komponennya bergerak bersama sebagai satu grup; casing miring ikut diluruskan). ${plan[1]} komponen yang terlepas/berhamburan akan DIPASANG OTOMATIS ke slot kosong yang cocok pada PC-PC itu, dan ${plan[2]} barang lepas sisanya ditata rapi di samping deretan. PC di lantai terangkat (mezzanine) TIDAK dipindah — hanya komponennya yang dipasang di tempat, karena deretan di lantai terangkat bertumpu tidak penuh dan jatuh saat game memuat. Item non-PC (perabot, kotak, dsb.) dan area tambang tidak dipindah. Perubahan belum tertulis sampai kamu menekan Simpan File.",
            positiveLabel = "Rapikan",
            onPositive = {
                if (PcSimulatorItems.tidyGamingArea(file)) {
                    refreshList()
                    toast("Area gaming dirapikan (${plan[0]} PC) — tekan Simpan File untuk menulis ke file")
                } else {
                    toast("Gagal merapikan area gaming")
                }
            },
            negativeLabel = "Batal",
        )
    }

    /** Konfirmasi perbaiki semua komponen rusak PC Simulator (v1.53.0). */
    private fun confirmRepairDamaged() {
        val file = SaveStore.file
        if (file == null || !file.isPcSimulator) {
            toast("Buka file PC Simulator dulu")
            return
        }
        val plan = PcSimulatorItems.repairDamagedPlan(file)
        if (plan == null) {
            toast("Gagal membaca isi save PC Simulator")
            return
        }
        if (plan[0] == 0) {
            AlertDialog.Builder(this)
                .setTitle("Tidak ada komponen rusak")
                .setMessage("Semua komponen di save ini sehat — tidak ada yang berstatus damaged dan tidak ada storage yang health-nya di bawah 100. Tidak ada perubahan yang dibuat.")
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        RichDialog.show(
            activity = this,
            title = "Perbaiki semua komponen rusak?",
            message = "Ditemukan ${plan[0]} komponen rusak: ${plan[1]} komponen berstatus damaged dan ${plan[2]} storage dengan health di bawah 100. Di dalam game komponen damaged TIDAK bisa diperbaiki — hanya bisa diganti baru; tombol ini menulis ulang status sehatnya langsung di save (damaged dimatikan, health storage dikembalikan ke 100). Perubahan belum tertulis sampai kamu menekan Simpan File.",
            positiveLabel = "Perbaiki",
            onPositive = {
                val n = PcSimulatorItems.repairAllDamaged(file)
                if (n > 0) {
                    refreshList()
                    toast("$n komponen diperbaiki — tekan Simpan File untuk menulis ke file")
                } else {
                    toast("Gagal memperbaiki komponen")
                }
            },
            negativeLabel = "Batal",
        )
    }

    /** Konfirmasi tata warnet lantai bawah PC Simulator (v1.53.0). */
    private fun confirmBuildWarnet() {
        val file = SaveStore.file
        if (file == null || !file.isPcSimulator) {
            toast("Buka file PC Simulator dulu")
            return
        }
        val plan = PcSimulatorItems.warnetPlan(file)
        if (plan == null) {
            toast("Tata warnet hanya untuk save room 3 (rumah dua lantai)")
            return
        }
        if (plan[1] > 0) {
            AlertDialog.Builder(this)
                .setTitle("Zona warnet terhalang")
                .setMessage("Ada ${plan[1]} barang milikmu yang berada tepat di area tata warnet lantai bawah (zona barat). Tata warnet dibatalkan agar barangmu tidak tertimpa — pindahkan dulu barang itu di dalam game, lalu coba lagi.")
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        if (plan[0] == 1) {
            RichDialog.show(
                activity = this,
                title = "Bangun ulang set warnet?",
                message = "Set warnet lantai bawah SUDAH ada (${plan[2]} entri). Bangun ulang membuang HANYA entri set warnet itu, lalu memasang set baru yang persis sama (243 entri: 9 meja, 18 stasiun). PC gaming strip selatan, PC mezzanine, dan semua barang lain TIDAK disentuh. Perubahan belum tertulis sampai kamu menekan Simpan File.",
                positiveLabel = "Bangun Ulang",
                onPositive = {
                    if (PcSimulatorItems.buildWarnet(file)) {
                        refreshList()
                        toast("Set warnet dibangun ulang (243 entri) — tekan Simpan File untuk menulis ke file")
                    } else {
                        toast("Gagal membangun ulang warnet")
                    }
                },
                negativeLabel = "Batal",
            )
            return
        }
        RichDialog.show(
            activity = this,
            title = "Pasang warnet lantai bawah?",
            message = "Memasang warnet di zona barat lantai bawah: 9 meja x 2 stasiun = 18 PC rakitan lengkap (Case ATX (Black) + motherboard ATX + CPU i5-8400 + Cooler + RAM 8GB x2 + GTX 1070 + PSU 500W + SSD 512GB berisi OS + Cover kaca + Case Fan), tiap stasiun dengan monitor + keyboard di mejanya dan motherboard tersambung ke monitornya — total 243 entri baru. PC gaming strip selatan dan mezzanine TIDAK disentuh. JUJUR: PC tetap harus dinyalakan satu per satu dengan tombol power di game — tidak ada cara membuat PC menyala otomatis dari save; dan mode BTC di EZ Mining juga tidak bisa diprasetel (game memaksa mode tunai setiap aplikasinya dibuka), jadi PC disiapkan siap satu klik saja. Hanya untuk save rumah dua lantai (room 3).",
            positiveLabel = "Pasang Warnet",
            onPositive = {
                if (PcSimulatorItems.buildWarnet(file)) {
                    refreshList()
                    toast("Warnet terpasang (243 entri) — tekan Simpan File untuk menulis ke file")
                } else {
                    toast("Gagal memasang warnet")
                }
            },
            negativeLabel = "Batal",
        )
    }

    /** Baris pemilih item SimCity: kepala kategori (entry null) atau satu item. */
    private class ScPickRow(val category: String?, val entry: SimCityItems.Entry?)

    /**
     * Ikon vektor kecil per kategori item SimCity — digambar
     * langsung di kanvas (bentuk + warna khas per kategori),
     * tanpa berkas gambar tambahan di APK.
     */
    private class ScCategoryIcon(private val category: String) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        override fun draw(canvas: Canvas) {
            val b = bounds
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            val left = b.left.toFloat()
            val top = b.top.toFloat()
            val cx = left + w / 2f
            val cy = top + h / 2f
            paint.color = COLORS[category] ?: 0xFF9E9E9E.toInt()
            val path = Path()
            when (category) {
                "Bahan Mentah Pabrik" ->
                    canvas.drawCircle(cx, cy, w * 0.36f, paint)
                "Bahan Bangunan" -> {
                    path.moveTo(cx, top + h * 0.14f)
                    path.lineTo(left + w * 0.86f, top + h * 0.86f)
                    path.lineTo(left + w * 0.14f, top + h * 0.86f)
                    path.close()
                    canvas.drawPath(path, paint)
                }
                "Barang Produksi Pabrik" ->
                    canvas.drawRect(left + w * 0.18f, top + h * 0.18f,
                        left + w * 0.82f, top + h * 0.82f, paint)
                "Barang Toko" -> {
                    path.moveTo(cx, top + h * 0.10f)
                    path.lineTo(left + w * 0.88f, cy)
                    path.lineTo(cx, top + h * 0.90f)
                    path.lineTo(left + w * 0.12f, cy)
                    path.close()
                    canvas.drawPath(path, paint)
                }
                "Item Ekspansi Area" -> {
                    canvas.drawRect(left + w * 0.40f, top + h * 0.12f,
                        left + w * 0.60f, top + h * 0.88f, paint)
                    canvas.drawRect(left + w * 0.12f, top + h * 0.40f,
                        left + w * 0.88f, top + h * 0.60f, paint)
                }
                "Item Peningkatan Gudang" ->
                    canvas.drawRect(left + w * 0.10f, top + h * 0.28f,
                        left + w * 0.90f, top + h * 0.76f, paint)
                "Item Pantai & Gunung" -> {
                    path.moveTo(left + w * 0.12f, top + h * 0.78f)
                    path.arcTo(left + w * 0.12f, top + h * 0.06f,
                        left + w * 0.88f, top + h * 0.78f, 180f, 180f, false)
                    path.close()
                    canvas.drawPath(path, paint)
                }
                "Item Spesial/Token" -> {
                    val outer = w * 0.40f
                    val inner = w * 0.17f
                    for (i in 0 until 10) {
                        val r = if (i % 2 == 0) outer else inner
                        val a = Math.toRadians(-90.0 + i * 36.0)
                        val x = cx + (r * Math.cos(a)).toFloat()
                        val y = cy + (r * Math.sin(a)).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    canvas.drawPath(path, paint)
                }
                "Bangunan (tersimpan di gudang)" -> {
                    path.moveTo(cx, top + h * 0.08f)
                    path.lineTo(left + w * 0.90f, top + h * 0.48f)
                    path.lineTo(left + w * 0.78f, top + h * 0.48f)
                    path.lineTo(left + w * 0.78f, top + h * 0.90f)
                    path.lineTo(left + w * 0.22f, top + h * 0.90f)
                    path.lineTo(left + w * 0.22f, top + h * 0.48f)
                    path.lineTo(left + w * 0.10f, top + h * 0.48f)
                    path.close()
                    canvas.drawPath(path, paint)
                }
                else -> canvas.drawCircle(cx, cy, w * 0.22f, paint)
            }
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            // Ikon kategori tidak memakai tint — abaikan.
        }

        @Deprecated("Drawable.getOpacity is deprecated")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        companion object {
            private val COLORS = mapOf(
                "Bahan Mentah Pabrik" to 0xFF795548.toInt(),
                "Bahan Bangunan" to 0xFFC62828.toInt(),
                "Barang Produksi Pabrik" to 0xFF1565C0.toInt(),
                "Barang Toko" to 0xFF6A1B9A.toInt(),
                "Item Ekspansi Area" to 0xFF00838F.toInt(),
                "Item Peningkatan Gudang" to 0xFF546E7A.toInt(),
                "Item Pantai & Gunung" to 0xFF0097A7.toInt(),
                "Item Spesial/Token" to 0xFFF9A825.toInt(),
                "Bangunan (tersimpan di gudang)" to 0xFF2E7D32.toInt(),
                "Lainnya/Belum Jelas" to 0xFF9E9E9E.toInt(),
            )
        }
    }

    /**
     * Dialog pilih item SimCity untuk ditambahkan ke storage
     * (doc12 f11). v1.29.0: katalog 626 entri ditampilkan
     * berkelompok per kategori dengan ikon vektor + penjelasan
     * Indonesia, dan ada pencarian yang mencakup nama resmi
     * Indonesia, nama Inggris, dan id internal.
     */
    private fun showScItemPicker() {
        val file = SaveStore.file
        if (file == null || !file.isSimCity) {
            toast("Buka file SimCity dulu")
            return
        }
        val rows = ArrayList<ScPickRow>()
        fun rebuild(query: String) {
            rows.clear()
            val q = query.trim()
            if (q.isEmpty()) {
                for (cat in SimCityItems.CATEGORY_ORDER) {
                    val items = SimCityItems.CATALOG.filter { it.category == cat }
                    if (items.isEmpty()) continue
                    rows.add(ScPickRow("$cat (${items.size})", null))
                    items.forEach { rows.add(ScPickRow(null, it)) }
                }
            } else {
                SimCityItems.CATALOG.filter {
                    it.display.contains(q, ignoreCase = true) ||
                        it.nameEn.contains(q, ignoreCase = true) ||
                        it.id.contains(q, ignoreCase = true) ||
                        it.category.contains(q, ignoreCase = true)
                }.forEach { rows.add(ScPickRow(null, it)) }
            }
        }
        rebuild("")
        fun dp(v: Int): Int = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
        ).toInt()
        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = rows.size
            override fun getItem(pos: Int): Any = rows[pos]
            override fun getItemId(pos: Int): Long = pos.toLong()
            override fun getViewTypeCount(): Int = 2
            override fun getItemViewType(pos: Int): Int =
                if (rows[pos].entry == null) 0 else 1
            override fun areAllItemsEnabled(): Boolean = false
            override fun isEnabled(pos: Int): Boolean = rows[pos].entry != null
            override fun getView(pos: Int, convertView: View?, parent: ViewGroup?): View {
                val row = rows[pos]
                val cat = row.category
                if (cat != null) {
                    val tv = convertView as? TextView ?: TextView(this@MainActivity)
                    tv.text = cat
                    tv.typeface = Typeface.DEFAULT_BOLD
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    tv.setPadding(dp(16), dp(14), dp(16), dp(6))
                    return tv
                }
                val e = row.entry!!
                val container = (convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(10), dp(16), dp(10))
                    val iv = ImageView(this@MainActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply {
                            marginEnd = dp(12)
                        }
                    }
                    val texts = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        val title = TextView(this@MainActivity).apply {
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                        }
                        val desc = TextView(this@MainActivity).apply {
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                            setTextColor(0xFF757575.toInt())
                            maxLines = 2
                        }
                        addView(title)
                        addView(desc)
                    }
                    addView(iv)
                    addView(texts)
                }
                val iv = container.getChildAt(0) as ImageView
                val texts = container.getChildAt(1) as LinearLayout
                iv.setImageDrawable(ScCategoryIcon(e.category))
                (texts.getChildAt(0) as TextView).text =
                    if (e.nameEn.isNotEmpty() && e.nameEn != e.display) {
                        "${e.display} (${e.nameEn})"
                    } else {
                        e.display
                    }
                (texts.getChildAt(1) as TextView).text = e.descId
                return container
            }
        }
        val listView = ListView(this).apply {
            isFastScrollEnabled = true // push82: scrollbar cepat bisa ditarik
            this.adapter = adapter
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(430)
            )
        }
        val searchBox = EditText(this).apply {
            hint = "Cari item (nama Indonesia / Inggris / id)…"
            setSingleLine()
        }
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                rebuild(s?.toString() ?: "")
                adapter.notifyDataSetChanged()
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(searchBox)
            addView(listView)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Tambah item ke storage")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .create()
        // push96: dialog pemilih berisi kotak cari —
        // jangan hilang karena sentuhan luar.
        RichDialog.lock(dialog)
        listView.setOnItemClickListener { _, _, pos, _ ->
            val entry = rows.getOrNull(pos)?.entry
                ?: return@setOnItemClickListener
            val result = SimCityItems.addItem(file, entry.id)
            if (result != null) {
                SaveStore.file = result
                refreshList()
                toast("Item ditambahkan: ${entry.display} — atur jumlahnya lewat entri scItem/${entry.id}, lalu tekan Simpan File")
            } else {
                toast("Gagal menambahkan item")
            }
            dialog.dismiss()
        }
        dialog.show()
        UiStyle.styleDialogButtons(dialog)
    }

    /** Baris daftar editor tata letak: kepala seksi / bangunan / jalan / tambahan / aksi. */
    private class LayoutRow(
        val header: String?,
        val entity: SimCityLayout.Entity?,
        val road: List<Long?>?,
        val roadNo: Int = 0,
        /** Indeks segmen jalan 0-based (v1.40.0); -1 = bukan baris jalan. */
        val roadIdx: Int = -1,
        /** Indeks bangunan tambahan tertahan (v1.40.0); -1 = bukan baris tambahan. */
        val addIdx: Int = -1,
        /** Penanda baris aksi (v1.40.0): "add" = baris Tambah Bangunan. */
        val action: String? = null,
    )

    /** Muat data tata letak kota dari tabel tertanam vault Rust (sekali proses); false = editor/ekspor/impor ditolak. */
    private fun ensureLayoutData(): Boolean {
        if (SimCityLayout.dataLoaded()) return true
        return try {
            val bytes = VaultNative.vaultTableAll("simcity_layout_data") ?: return false
            SimCityLayout.ensureData(bytes)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Salinan SaveFile dengan moves tata letak baru (pola
     * SimCityItems.addItem). [unvalidated] (v1.36.0) hanya
     * true untuk moves hasil IMPOR berkas; editor manual
     * memanggil tanpa argumen itu (moves-nya baru saja
     * lulus validateMoves di stageMoves, jadi penanda
     * kembali false dan jalur simpan memvalidasi ulang
     * seperti biasa).
     */
    private fun withLayoutMoves(
        file: SaveFile,
        moves: Map<Long, Pair<Int, Int>>,
        unvalidated: Boolean = false,
        region: Boolean = false,
        roadMoves: Map<Int, SimCityLayout.RoadMove>? = null,
        adds: List<SimCityLayout.LayoutAdd>? = null,
    ): SaveFile = SaveFile(
        file.fileName, file.keyName, file.entries, file.isJsonObject,
        simCityDoc = file.simCityDoc,
        simCityLayoutMoves = if (region) file.simCityLayoutMoves else moves,
        simCityInjectAllItems = file.simCityInjectAllItems,
        simCityOpenAllAreas = file.simCityOpenAllAreas,
        simCityLayoutMovesUnvalidated =
            if (region) file.simCityLayoutMovesUnvalidated else unvalidated,
        simCityCityStorageCapacity = file.simCityCityStorageCapacity,
        simCityRareBuildings = file.simCityRareBuildings,
        simCityMaterialStorageMax = file.simCityMaterialStorageMax,
        simCityVuTowerMax = file.simCityVuTowerMax,
        simCityWarCardsMax = file.simCityWarCardsMax,
        simCityMayorPassOpen = file.simCityMayorPassOpen,
        simCityVuItems999 = file.simCityVuItems999,
        simCityRegionLayoutMoves = if (region) moves else file.simCityRegionLayoutMoves,
        simCityRegionLayoutMovesUnvalidated =
            if (region) unvalidated else file.simCityRegionLayoutMovesUnvalidated,
        simCityOmegaStorageMax = file.simCityOmegaStorageMax,
        simCityOmegaItems999 = file.simCityOmegaItems999,
        simCityWarEnergyFull = file.simCityWarEnergyFull,
        simCityVuPassMax = file.simCityVuPassMax,
        simCityAllRoadsMax = file.simCityAllRoadsMax,
        // Road moves + tambahan bangunan target yang
        // sama ikut diganti bila pemanggil memberinya
        // (null = pertahankan yang tertahan); target
        // lain selalu dipertahankan.
        simCityRoadMoves =
            if (region) file.simCityRoadMoves else (roadMoves ?: file.simCityRoadMoves),
        simCityRegionRoadMoves =
            if (region) (roadMoves ?: file.simCityRegionRoadMoves)
            else file.simCityRegionRoadMoves,
        simCityLayoutAdds =
            if (region) file.simCityLayoutAdds else (adds ?: file.simCityLayoutAdds),
        simCityRegionLayoutAdds =
            if (region) (adds ?: file.simCityRegionLayoutAdds)
            else file.simCityRegionLayoutAdds,
        hcr2Doc = file.hcr2Doc,
        orangSusahDoc = file.orangSusahDoc,
        orangSusahOps = file.orangSusahOps,
        pvz2Doc = file.pvz2Doc,
        pvz2Ops = file.pvz2Ops,
        pvz2CdnDoc = file.pvz2CdnDoc,
        pvz2CdnOps = file.pvz2CdnOps,
    )

    /** Salinan SaveFile dengan aksi paket SimCity tertahan (pola withLayoutMoves). */
    private fun withSimCityActions(
        file: SaveFile,
        injectAllItems: Boolean = file.simCityInjectAllItems,
        openAllAreas: Boolean = file.simCityOpenAllAreas,
        cityStorageCapacity: Long? = file.simCityCityStorageCapacity,
        rareBuildings: Boolean = file.simCityRareBuildings,
        materialStorageMax: Boolean = file.simCityMaterialStorageMax,
        vuTowerMax: Boolean = file.simCityVuTowerMax,
        warCardsMax: Boolean = file.simCityWarCardsMax,
        mayorPassOpen: Boolean = file.simCityMayorPassOpen,
        vuItems999: Boolean = file.simCityVuItems999,
        omegaStorageMax: Boolean = file.simCityOmegaStorageMax,
        omegaItems999: Boolean = file.simCityOmegaItems999,
        warEnergyFull: Boolean = file.simCityWarEnergyFull,
        vuPassMax: Boolean = file.simCityVuPassMax,
        allRoadsMax: Boolean = file.simCityAllRoadsMax,
        tagRewrite: Boolean = file.simCityTagRewrite,
    ): SaveFile = SaveFile(
        file.fileName, file.keyName, file.entries, file.isJsonObject,
        simCityDoc = file.simCityDoc, simCityLayoutMoves = file.simCityLayoutMoves,
        simCityInjectAllItems = injectAllItems,
        simCityOpenAllAreas = openAllAreas,
        simCityLayoutMovesUnvalidated = file.simCityLayoutMovesUnvalidated,
        simCityCityStorageCapacity = cityStorageCapacity,
        simCityRareBuildings = rareBuildings,
        simCityMaterialStorageMax = materialStorageMax,
        simCityVuTowerMax = vuTowerMax,
        simCityWarCardsMax = warCardsMax,
        simCityMayorPassOpen = mayorPassOpen,
        simCityVuItems999 = vuItems999,
        simCityRegionLayoutMoves = file.simCityRegionLayoutMoves,
        simCityRegionLayoutMovesUnvalidated = file.simCityRegionLayoutMovesUnvalidated,
        simCityOmegaStorageMax = omegaStorageMax,
        simCityOmegaItems999 = omegaItems999,
        simCityWarEnergyFull = warEnergyFull,
        simCityVuPassMax = vuPassMax,
        simCityAllRoadsMax = allRoadsMax,
        simCityTagRewrite = tagRewrite,
        simCityRoadMoves = file.simCityRoadMoves,
        simCityRegionRoadMoves = file.simCityRegionRoadMoves,
        simCityLayoutAdds = file.simCityLayoutAdds,
        simCityRegionLayoutAdds = file.simCityRegionLayoutAdds,
        hcr2Doc = file.hcr2Doc,
        orangSusahDoc = file.orangSusahDoc,
        orangSusahOps = file.orangSusahOps,
        pvz2Doc = file.pvz2Doc,
        pvz2Ops = file.pvz2Ops,
        pvz2CdnDoc = file.pvz2CdnDoc,
        pvz2CdnOps = file.pvz2CdnOps,
    )

    /**
     * Suntik semua item (v1.35.0): tahan aksi yang
     * men-set SELURUH item katalog (626) ke tepat 999
     * saat Simpan File — aturan dosis Kas 2 Des 08:47
     * WIB (yang sudah ada pun menjadi 999, bukan
     * ditambah; item di luar katalog tidak disentuh).
     * Dialog konfirmasi dulu, lalu ringkasan tertahan.
     */
    private fun stageInjectAllItems() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (file.simCityInjectAllItems) {
            toast("Suntik semua item sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        val catalog = SimCitySave.catalogItemHashes()
        val current = doc.inventory.toMap()
        var created = 0
        var changed = 0
        var already = 0
        for (h in catalog) {
            val cur = current[h]
            when {
                cur == null -> created++
                cur != 999L -> changed++
                else -> already++
            }
        }
        if (created + changed == 0) {
            toast("Semua item katalog sudah 999 — tidak ada yang perlu disuntik")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Suntik semua item?")
            .setMessage(
                "Semua ${catalog.size} item katalog akan di-set TEPAT 999: " +
                    "$created item dibuat baru, $changed item yang sudah ada di-set ke 999" +
                    (if (already > 0) ", $already item sudah 999" else "") +
                    ". Item di luar katalog tidak disentuh. " +
                    "Aksi ini baru tertulis sesudah kamu menekan Simpan File."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Suntikan") { _, _ ->
                SaveStore.file = withSimCityActions(file, injectAllItems = true)
                refreshList()
                toast(
                    "Suntikan ditahan: $created item dibuat, $changed item di-set ke 999 — " +
                        "tekan Simpan File untuk menulisnya"
                )
            }
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Kapasitas Gudang Kota (v1.37.0, DIPISAH dari
     * tombol gabungan v1.35.0): tahan nilai 999999
     * untuk doc12 f22 saja. f225 (Gudang Material)
     * tidak lagi ditulis — terbukti keluaran turunan
     * yang ditulis ulang game tiap simpan; jalur
     * Material sekarang tombol tier tersendiri.
     */
    private fun stageCityStorageCapacity() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (doc.cityStorageSpan == null) {
            toast("Field kapasitas Gudang Kota tidak ditemukan di file ini — aksi tidak tersedia")
            return
        }
        if (file.simCityCityStorageCapacity != null) {
            toast("Kapasitas Gudang Kota sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        val max = SimCitySave.STORAGE_CAPACITY_MAX
        RichDialog.show(
            activity = this,
            title = "Kapasitas Gudang Kota maksimal?",
            message = "Kapasitas Gudang Kota ${doc.cityStorage} → $max. Angka ini " +
                "tersimpan langsung di file dan terbukti menempel di game. " +
                "Gudang Material TIDAK ikut tombol ini — kapasitasnya " +
                "ditentukan tier bangunan Gudang Material (tombol " +
                "“Gudang Material Maksimal”). Aksi ini baru tertulis " +
                "sesudah kamu menekan Simpan File.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Kapasitas",
            onPositive = {
                SaveStore.file = withSimCityActions(file, cityStorageCapacity = max)
                refreshList()
                toast("Kapasitas Gudang Kota maksimal ditahan — tekan Simpan File untuk menulisnya")
            },
        )
    }

    /**
     * Bangunan langka (v1.37.0): tahan aksi yang
     * men-set daftar bangunan langka (45: kurasi +
     * tambahan + eksklusif Pas musim 75) ke tepat 99
     * di stok storage saat Simpan File — yang sudah
     * ada di-set ke 99, yang belum ada ditambahkan.
     */
    private fun stageRareBuildings() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (file.simCityRareBuildings) {
            toast("Bangunan langka sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        val current = doc.inventory.toMap()
        var created = 0
        var changed = 0
        var already = 0
        for (h in SimCitySave.RARE_BUILDING_HASHES) {
            val cur = current[h]
            when {
                cur == null -> created++
                cur != 99L -> changed++
                else -> already++
            }
        }
        if (created + changed == 0) {
            toast("Semua bangunan langka sudah 99 — tidak ada yang perlu di-set")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Bangunan langka (99)?",
            message = "${SimCitySave.RARE_BUILDING_HASHES.size} bangunan langka akan di-set TEPAT 99 " +
                "di stok storage: $created ditambahkan baru, $changed yang sudah ada " +
                "di-set ke 99" +
                (if (already > 0) ", $already sudah 99" else "") +
                ". Stok storage adalah mekanisme yang sama dengan item biasa " +
                "(terbukti game menyimpannya). Aksi ini baru tertulis sesudah " +
                "kamu menekan Simpan File.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Bangunan",
            onPositive = {
                SaveStore.file = withSimCityActions(file, rareBuildings = true)
                refreshList()
                toast("Bangunan langka ditahan — tekan Simpan File untuk menulisnya")
            },
        )
    }

    /**
     * Gudang Material maksimal (v1.37.0): tahan aksi
     * menaikkan tier entitas Gudang Material ke L97
     * (kapasitas turunan 596) saat Simpan File.
     * Keadaan khusus dijelaskan lewat dialog, tidak
     * gagal diam-diam: bangunan tidak ditemukan /
     * sudah L97 (tombolnya sendiri terkunci di
     * refreshList untuk kasus sudah maksimal).
     */
    private fun stageMaterialStorageMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        val tierHash = doc.materialTierHash
        if (tierHash == null) {
            AlertDialog.Builder(this)
                .setTitle("Gudang Material tidak ditemukan")
                .setMessage(
                    "Bangunan Gudang Material tidak ada di kota file ini, jadi " +
                        "tier-nya tidak bisa dinaikkan. Bangun dulu Gudang " +
                        "Material di dalam game, simpan, lalu buka lagi file " +
                        "save-nya di sini. Tidak ada yang ditulis."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        if (tierHash == SimCitySave.MATERIAL_STORAGE_MAX_HASH) {
            toast("Gudang Material sudah tier maksimal (L97)")
            return
        }
        if (file.simCityMaterialStorageMax) {
            toast("Gudang Material maksimal sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        val tierName = SimCitySave.knownId(tierHash) ?: "tier saat ini"
        AlertDialog.Builder(this)
            .setTitle("Gudang Material maksimal?")
            .setMessage(
                "Bangunan Gudang Material ($tierName) akan dinaikkan ke tier " +
                    "L97 — kapasitas Gudang Material menjadi 596 (maksimum " +
                    "menurut definisi game). Kapasitasnya turunan dari tier " +
                    "bangunan, jadi yang diubah adalah bangunannya, bukan " +
                    "angka kapasitas. Aksi ini baru tertulis sesudah kamu " +
                    "menekan Simpan File."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Tier") { _, _ ->
                SaveStore.file = withSimCityActions(file, materialStorageMax = true)
                refreshList()
                toast("Gudang Material maksimal ditahan — tekan Simpan File untuk menulisnya")
            }
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Menara Vu maksimal (v1.37.0): tahan aksi
     * menaikkan Menara Vu ke bentuk L18 + konten
     * pendamping, 11 item Vu tepat 999, dan Poin Vu
     * 9999 (perintah Kas) saat Simpan File. Menara
     * tidak ditemukan / masih reruntuhan dijelaskan
     * lewat dialog.
     */
    private fun stageVuTowerMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        val towerHash = doc.vuTowerHash
        if (towerHash == null) {
            AlertDialog.Builder(this)
                .setTitle("Menara Vu tidak ditemukan")
                .setMessage(
                    "Menara Vu tidak ada di kota file ini, jadi tidak bisa " +
                        "dimaksimalkan. Tempatkan/perbaiki dulu Menara Vu di " +
                        "dalam game, simpan, lalu buka lagi file save-nya di " +
                        "sini. Tidak ada yang ditulis."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        if (towerHash == SimCitySave.VU_TOWER_MAX_HASH) {
            toast("Menara Vu sudah maksimal (L18)")
            return
        }
        if (towerHash == SimCitySave.VU_TOWER_WIP1_HASH) {
            AlertDialog.Builder(this)
                .setTitle("Menara Vu masih reruntuhan")
                .setMessage(
                    "Menara Vu di kota ini masih reruntuhan (belum diperbaiki " +
                        "di game), jadi belum bisa dimaksimalkan. Perbaiki " +
                        "dulu menaranya di dalam game, simpan, lalu buka lagi " +
                        "file save-nya di sini. Tidak ada yang ditulis."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        if (file.simCityVuTowerMax) {
            toast("Menara Vu maksimal sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Menara Vu maksimal?")
            .setMessage(
                "Menara Vu akan dinaikkan ke level maksimum (L18, bentuk + " +
                    "ID konten pendampingnya), 11 item Vu di-set tepat 999, " +
                    "dan Poin Vu di-set 9999. Aksi ini baru tertulis sesudah " +
                    "kamu menekan Simpan File."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Menara") { _, _ ->
                SaveStore.file = withSimCityActions(
                    file, vuTowerMax = true, vuItems999 = true
                )
                refreshList()
                toast("Menara Vu maksimal ditahan — tekan Simpan File untuk menulisnya")
            }
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Kartu perang (v1.37.0): tahan aksi men-set lima
     * kartu perang bernama (magnet, anaconda, horn,
     * duck, SB) ke nilai 5 di doc12 f96.5 saat Simpan
     * File. Dialog jujur: state Perang Klub bisa
     * bersifat server-authoritative — hasil akhir
     * ditentukan sinkronisasi game.
     */
    private fun stageWarCards() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (file.simCityWarCardsMax) {
            toast("Kartu perang sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Kartu perang (5)?",
            message = "Lima kartu perang — Magnetism, Anaconda, Horn, Rubber " +
                "Duckies, Shield Buster — akan di-set ke nilai 5 (yang " +
                "belum punya ditambahkan). Booster perang tidak termasuk " +
                "(tempat stoknya belum ditemukan). Catatan: Perang Klub " +
                "berjalan di server — game bisa menimpa nilai ini saat " +
                "sinkronisasi. Aksi ini baru tertulis sesudah kamu " +
                "menekan Simpan File.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Kartu",
            onPositive = {
                SaveStore.file = withSimCityActions(file, warCardsMax = true)
                refreshList()
                toast("Kartu perang ditahan — tekan Simpan File untuk menulisnya")
            },
        )
    }

    /**
     * Energi Perang Penuh (v1.40.0): tahan aksi yang
     * menyamakan energi sesi perang doc12 f96.49.7 ke
     * maksimumnya f49.8 saat Simpan File. Energi hanya
     * ada bila sesi perang klub sedang berjalan (f49
     * ada) — tanpa sesi, dialog penjelasan; energi
     * sudah penuh, tombolnya terkunci di refreshList.
     */
    private fun stageWarEnergyFull() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (file.simCityWarEnergyFull) {
            toast("Energi Perang Penuh sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        if (!doc.hasWarSession) {
            AlertDialog.Builder(this)
                .setTitle("Tidak ada sesi perang aktif")
                .setMessage(
                    "Save ini tidak memuat sesi perang klub yang sedang berjalan " +
                        "(doc12 f96.49 tidak ada), jadi tidak ada energi perang yang " +
                        "bisa diisi. Energi perang muncul di save hanya saat perang " +
                        "klub aktif — buka game, masuk ke perang klub yang berjalan, " +
                        "lalu buka ulang file save-nya di sini."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Isi penuh energi perang?")
            .setMessage(
                "Energi perang sesi ini (${doc.warEnergy ?: "?"} dari maks " +
                    "${doc.warEnergyMax ?: "?"}) akan diisi penuh saat Simpan File. " +
                    "Catatan: Perang Klub berjalan di server — game bisa menimpa " +
                    "nilai ini saat sinkronisasi. Aksi ini baru tertulis sesudah " +
                    "kamu menekan Simpan File."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Isi Penuh") { _, _ ->
                SaveStore.file = withSimCityActions(file, warEnergyFull = true)
                refreshList()
                toast("Energi Perang Penuh ditahan — tekan Simpan File untuk menulisnya")
            }
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /** Nilai angka efektif satu entri: teks edit tertahan menang atas nilai mentah. */
    private fun stagedLong(e: SaveEntry): Long? =
        (e.editedText ?: e.rawValue).trim().toLongOrNull()

    /**
     * Dialog peringatan kuat Cooking Fever (game
     * ke-21): tampil setiap berkas Cooking dibuka dan
     * dari tombol "Peringatan & Batas Editor" di grup
     * Cooking Fever. Isinya batas jujur editor: risiko
     * sinkronisasi cloud/rollback progres (jalur
     * unggah cloud game ini aktif; pipeline rollback
     * terbukti untuk mata uang — FLAG_AUDIT
     *  §5–§6) dan batas editor:
     * Level Akun terbukti bisa diedit (dengan
     * peringatan tersinkron server), sedangkan field
     * progres/bintang/skor/mata uang tidak ada
     * wadahnya di berkas lokal.
     */
    private fun showCookingWarning() {
        RichDialog.show(
            activity = this,
            title = "Cooking Fever — Peringatan",
            message = "Save Cooking Fever tersimpan di folder Saves dan game menyinkronkannya ke cloud Nordcurrent. " +
                "Progres diubah di luar game bisa tertimpa atau di-rollback server saat game tersambung lagi — " +
                "game ini terbukti punya mekanisme rollback dari server (untuk mata uang mekanismenya bernama eksplisit; " +
                "untuk progres rollback-nya belum terbukti, tetapi jalur unggah cloud-nya aktif). " +
                "Edit hanya saat game TERTUTUP.\n\n" +
                "Status editor: satu field TERBUKTI bisa diedit — LEVEL AKUN (entri pada berkas 0.save/1.save; " +
                "nilainya terbukti cocok di tiga save asli dan screenshot game). PERINGATAN: level akun TERSINKRON " +
                "ke server — lompatan level yang besar dalam satu langkah adalah pola yang terbukti menandai akun " +
                "di game Playrix; naikkan SEDIKIT DEMI SEDIKIT saja. Field progres lokasi, bintang level, skor, dan " +
                "mata uang (Coins/Gems) TIDAK ada wadahnya di berkas lokal mana pun — saldo hanya di server — jadi " +
                "tidak ada tombol edit untuk field-field itu. Editor memverifikasi segel berkas (ketiga cek muat " +
                "game) dan, bila kamu menekan Simpan, menulis byte hasil rakitan dengan segel yang dihitung ulang " +
                "seperti game, ke berkas ini DAN berkas pasangan slotnya.\n\n" +
                "Jangan mengedit berkas .save Cooking Fever dengan aplikasi lain tanpa memperbaiki segelnya — " +
                "game menolak berkas yang segelnya tidak cocok.",
            positiveLabel = "Mengerti",
        )
    }

    /**
     * Salinan SaveFile dengan operasi Orang Susah
     * tertahan diganti (pola withSubwayOps): semua
     * dokumen + penanda lain disalin apa adanya; hanya
     * orangSusahOps yang berubah.
     */
    private fun withOrangSusahOps(
        file: SaveFile,
        ops: List<OrangSusahSave.Op>,
    ): SaveFile = SaveFile(
        file.fileName, file.keyName, file.entries, file.isJsonObject,
        file.isCitampi, file.isSniper, file.sniperVersion, file.isPocong,
        file.toe3Doc, file.game2048Doc, isServisJaya = file.isServisJaya,
        isPcSimulator = file.isPcSimulator, pcContentStart = file.pcContentStart,
        gtaSaDoc = file.gtaSaDoc, hybridDoc = file.hybridDoc,
        hybridOps = file.hybridOps,
        criminalCaseDoc = file.criminalCaseDoc,
        simCityDoc = file.simCityDoc,
        simCityPbDoc = file.simCityPbDoc,
        isSimCityIds = file.isSimCityIds,
        ec2Doc = file.ec2Doc, pouDoc = file.pouDoc,
        ec2JournalDoc = file.ec2JournalDoc,
        subwayDoc = file.subwayDoc,
        subwayOps = file.subwayOps,
        buscoDoc = file.buscoDoc,
        warungDoc = file.warungDoc,
        i3dDoc = file.i3dDoc,
        otrDoc = file.otrDoc,
        homescapesDoc = file.homescapesDoc,
        homescapesTrackingDoc = file.homescapesTrackingDoc,
        homescapesPlxeDoc = file.homescapesPlxeDoc,
        hcr2Doc = file.hcr2Doc,
        simCityLayoutMoves = file.simCityLayoutMoves,
        simCityInjectAllItems = file.simCityInjectAllItems,
        simCityOpenAllAreas = file.simCityOpenAllAreas,
        simCityLayoutMovesUnvalidated = file.simCityLayoutMovesUnvalidated,
        simCityCityStorageCapacity = file.simCityCityStorageCapacity,
        simCityRareBuildings = file.simCityRareBuildings,
        simCityMaterialStorageMax = file.simCityMaterialStorageMax,
        simCityVuTowerMax = file.simCityVuTowerMax,
        simCityWarCardsMax = file.simCityWarCardsMax,
        simCityMayorPassOpen = file.simCityMayorPassOpen,
        simCityVuItems999 = file.simCityVuItems999,
        simCityRegionLayoutMoves = file.simCityRegionLayoutMoves,
        simCityRegionLayoutMovesUnvalidated = file.simCityRegionLayoutMovesUnvalidated,
        simCityOmegaStorageMax = file.simCityOmegaStorageMax,
        simCityOmegaItems999 = file.simCityOmegaItems999,
        simCityWarEnergyFull = file.simCityWarEnergyFull,
        simCityVuPassMax = file.simCityVuPassMax,
        simCityAllRoadsMax = file.simCityAllRoadsMax,
        simCityTagRewrite = file.simCityTagRewrite,
        simCityRoadMoves = file.simCityRoadMoves,
        simCityRegionRoadMoves = file.simCityRegionRoadMoves,
        simCityLayoutAdds = file.simCityLayoutAdds,
        simCityRegionLayoutAdds = file.simCityRegionLayoutAdds,
        happyMallDoc = file.happyMallDoc,
        happyMallAcct = file.happyMallAcct,
        dmlDoc = file.dmlDoc,
        dmlSingleEntry = file.dmlSingleEntry,
        cookingDoc = file.cookingDoc,
        orangSusahDoc = file.orangSusahDoc,
        orangSusahOps = ops,
        pvz2Doc = file.pvz2Doc,
        pvz2Ops = file.pvz2Ops,
        pvz2CdnDoc = file.pvz2CdnDoc,
        pvz2CdnOps = file.pvz2CdnOps,
    )

    /**
     * Salinan SaveFile dengan operasi PvZ 2 tertahan
     * diganti (pola withOrangSusahOps): semua dokumen
     * + penanda lain disalin apa adanya; hanya
     * pvz2Ops yang berubah.
     */
    private fun withPvz2Ops(
        file: SaveFile,
        ops: List<Pvz2Save.Op>,
    ): SaveFile = SaveFile(
        file.fileName, file.keyName, file.entries, file.isJsonObject,
        file.isCitampi, file.isSniper, file.sniperVersion, file.isPocong,
        file.toe3Doc, file.game2048Doc, isServisJaya = file.isServisJaya,
        isPcSimulator = file.isPcSimulator, pcContentStart = file.pcContentStart,
        gtaSaDoc = file.gtaSaDoc, hybridDoc = file.hybridDoc,
        hybridOps = file.hybridOps,
        criminalCaseDoc = file.criminalCaseDoc,
        simCityDoc = file.simCityDoc,
        simCityPbDoc = file.simCityPbDoc,
        isSimCityIds = file.isSimCityIds,
        ec2Doc = file.ec2Doc, pouDoc = file.pouDoc,
        ec2JournalDoc = file.ec2JournalDoc,
        subwayDoc = file.subwayDoc,
        subwayOps = file.subwayOps,
        buscoDoc = file.buscoDoc,
        warungDoc = file.warungDoc,
        i3dDoc = file.i3dDoc,
        otrDoc = file.otrDoc,
        homescapesDoc = file.homescapesDoc,
        homescapesTrackingDoc = file.homescapesTrackingDoc,
        homescapesPlxeDoc = file.homescapesPlxeDoc,
        hcr2Doc = file.hcr2Doc,
        simCityLayoutMoves = file.simCityLayoutMoves,
        simCityInjectAllItems = file.simCityInjectAllItems,
        simCityOpenAllAreas = file.simCityOpenAllAreas,
        simCityLayoutMovesUnvalidated = file.simCityLayoutMovesUnvalidated,
        simCityCityStorageCapacity = file.simCityCityStorageCapacity,
        simCityRareBuildings = file.simCityRareBuildings,
        simCityMaterialStorageMax = file.simCityMaterialStorageMax,
        simCityVuTowerMax = file.simCityVuTowerMax,
        simCityWarCardsMax = file.simCityWarCardsMax,
        simCityMayorPassOpen = file.simCityMayorPassOpen,
        simCityVuItems999 = file.simCityVuItems999,
        simCityRegionLayoutMoves = file.simCityRegionLayoutMoves,
        simCityRegionLayoutMovesUnvalidated = file.simCityRegionLayoutMovesUnvalidated,
        simCityOmegaStorageMax = file.simCityOmegaStorageMax,
        simCityOmegaItems999 = file.simCityOmegaItems999,
        simCityWarEnergyFull = file.simCityWarEnergyFull,
        simCityVuPassMax = file.simCityVuPassMax,
        simCityAllRoadsMax = file.simCityAllRoadsMax,
        simCityTagRewrite = file.simCityTagRewrite,
        simCityRoadMoves = file.simCityRoadMoves,
        simCityRegionRoadMoves = file.simCityRegionRoadMoves,
        simCityLayoutAdds = file.simCityLayoutAdds,
        simCityRegionLayoutAdds = file.simCityRegionLayoutAdds,
        happyMallDoc = file.happyMallDoc,
        happyMallAcct = file.happyMallAcct,
        dmlDoc = file.dmlDoc,
        dmlSingleEntry = file.dmlSingleEntry,
        cookingDoc = file.cookingDoc,
        orangSusahDoc = file.orangSusahDoc,
        orangSusahOps = file.orangSusahOps,
        pvz2Doc = file.pvz2Doc,
        pvz2Ops = ops,
        pvz2CdnDoc = file.pvz2CdnDoc,
        pvz2CdnOps = file.pvz2CdnOps,
    )

    /**
     * Salinan SaveFile dengan operasi Paket Tempur CDN tertahan
     * diganti (pola withOrangSusahOps): semua dokumen
     * + penanda lain disalin apa adanya; hanya
     * pvz2CdnOps yang berubah.
     */
    private fun withPvz2CdnOps(
        file: SaveFile,
        ops: List<Pvz2Cdn.BattleOp>,
    ): SaveFile = SaveFile(
        file.fileName, file.keyName, file.entries, file.isJsonObject,
        file.isCitampi, file.isSniper, file.sniperVersion, file.isPocong,
        file.toe3Doc, file.game2048Doc, isServisJaya = file.isServisJaya,
        isPcSimulator = file.isPcSimulator, pcContentStart = file.pcContentStart,
        gtaSaDoc = file.gtaSaDoc, hybridDoc = file.hybridDoc,
        hybridOps = file.hybridOps,
        criminalCaseDoc = file.criminalCaseDoc,
        simCityDoc = file.simCityDoc,
        simCityPbDoc = file.simCityPbDoc,
        isSimCityIds = file.isSimCityIds,
        ec2Doc = file.ec2Doc, pouDoc = file.pouDoc,
        ec2JournalDoc = file.ec2JournalDoc,
        subwayDoc = file.subwayDoc,
        subwayOps = file.subwayOps,
        buscoDoc = file.buscoDoc,
        warungDoc = file.warungDoc,
        i3dDoc = file.i3dDoc,
        otrDoc = file.otrDoc,
        homescapesDoc = file.homescapesDoc,
        homescapesTrackingDoc = file.homescapesTrackingDoc,
        homescapesPlxeDoc = file.homescapesPlxeDoc,
        hcr2Doc = file.hcr2Doc,
        simCityLayoutMoves = file.simCityLayoutMoves,
        simCityInjectAllItems = file.simCityInjectAllItems,
        simCityOpenAllAreas = file.simCityOpenAllAreas,
        simCityLayoutMovesUnvalidated = file.simCityLayoutMovesUnvalidated,
        simCityCityStorageCapacity = file.simCityCityStorageCapacity,
        simCityRareBuildings = file.simCityRareBuildings,
        simCityMaterialStorageMax = file.simCityMaterialStorageMax,
        simCityVuTowerMax = file.simCityVuTowerMax,
        simCityWarCardsMax = file.simCityWarCardsMax,
        simCityMayorPassOpen = file.simCityMayorPassOpen,
        simCityVuItems999 = file.simCityVuItems999,
        simCityRegionLayoutMoves = file.simCityRegionLayoutMoves,
        simCityRegionLayoutMovesUnvalidated = file.simCityRegionLayoutMovesUnvalidated,
        simCityOmegaStorageMax = file.simCityOmegaStorageMax,
        simCityOmegaItems999 = file.simCityOmegaItems999,
        simCityWarEnergyFull = file.simCityWarEnergyFull,
        simCityVuPassMax = file.simCityVuPassMax,
        simCityAllRoadsMax = file.simCityAllRoadsMax,
        simCityTagRewrite = file.simCityTagRewrite,
        simCityRoadMoves = file.simCityRoadMoves,
        simCityRegionRoadMoves = file.simCityRegionRoadMoves,
        simCityLayoutAdds = file.simCityLayoutAdds,
        simCityRegionLayoutAdds = file.simCityRegionLayoutAdds,
        happyMallDoc = file.happyMallDoc,
        happyMallAcct = file.happyMallAcct,
        dmlDoc = file.dmlDoc,
        dmlSingleEntry = file.dmlSingleEntry,
        cookingDoc = file.cookingDoc,
        orangSusahDoc = file.orangSusahDoc,
        orangSusahOps = file.orangSusahOps,
        pvz2Doc = file.pvz2Doc,
        pvz2Ops = file.pvz2Ops,
        pvz2CdnDoc = file.pvz2CdnDoc,
        pvz2CdnOps = ops,
    )

    /** Tahan satu operasi PvZ 2 lalu segarkan daftar. */
    private fun stagePvz2Op(op: Pvz2Save.Op) {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isPvz2) {
            toast("File ini bukan save Plants vs. Zombies 2")
            return
        }
        val kind = file.pvz2Doc?.kind
        val kindOk = when (op) {
            is Pvz2Save.Op.CompleteWorld, Pvz2Save.Op.CompleteAllWorlds ->
                kind == Pvz2Save.Kind.LOCAL_PROFILES
            Pvz2Save.Op.PlantLevelsMax, Pvz2Save.Op.PowerupsMax,
            Pvz2Save.Op.CurrenciesMax, Pvz2Save.Op.PacketsToMaxAll,
            Pvz2Save.Op.MasteryMaxEligible, Pvz2Save.Op.UnlockAllPlants,
            Pvz2Save.Op.AllPlantsMax ->
                kind == Pvz2Save.Kind.PLAYER_INFO
        }
        if (!kindOk) {
            toast("Tombol ini tidak berlaku untuk berkas PvZ 2 yang sedang dibuka")
            return
        }
        // Hanya operasi LEVEL yang digerbang toggle
        // Mode Edit Level (perintah Kas): penyelesaian
        // dunia + level tanaman massal. Mata uang,
        // paket, mastery, powerup, dan buka tanaman
        // bukan operasi level sehingga tidak digerbang.
        val isLevelOp = op is Pvz2Save.Op.CompleteWorld ||
            op is Pvz2Save.Op.CompleteAllWorlds ||
            op is Pvz2Save.Op.PlantLevelsMax ||
            op is Pvz2Save.Op.AllPlantsMax
        if (!pvz2LevelMode && isLevelOp) {
            toast("Aktifkan Mode Edit Level dulu (toggle di grup PLANTS VS. ZOMBIES 2)")
            return
        }
        var ops = file.pvz2Ops
        if (op is Pvz2Save.Op.CompleteAllWorlds) {
            // Menyelesaikan semua dunia menyerap
            // penyelesaian per dunia yang tertahan.
            ops = ops.filter { it !is Pvz2Save.Op.CompleteWorld }
        }
        if (op in ops) {
            toast("Operasi itu sudah tertahan — tekan Simpan File untuk menulisnya")
            return
        }
        SaveStore.file = withPvz2Ops(file, ops + op)
        refreshList()
        toast(
            when (op) {
                is Pvz2Save.Op.CompleteWorld ->
                    "Semua level " +
                        (Pvz2Save.WORLDS.firstOrNull { it.id == op.worldId }?.name
                            ?: "dunia ${op.worldId}") +
                        " ditahan selesai — tekan Simpan File untuk menulisnya"
                Pvz2Save.Op.CompleteAllWorlds ->
                    "Semua level semua dunia ditahan selesai — tekan Simpan File untuk menulisnya"
                Pvz2Save.Op.PlantLevelsMax ->
                    "Semua tanaman ditahan ke level ${Pvz2Save.PLANT_LEVEL_BULK} — tekan Simpan File untuk menulisnya"
                Pvz2Save.Op.PowerupsMax ->
                    "Semua powerup ditahan ke ${Pvz2Save.POWERUP_BULK} — tekan Simpan File untuk menulisnya"
                Pvz2Save.Op.CurrenciesMax ->
                    "Semua mata uang ditahan ke ${Pvz2Save.CURRENCY_MAX} — tekan Simpan File untuk menulisnya"
                Pvz2Save.Op.PacketsToMaxAll ->
                    "Paket biji semua tanaman ditahan cukup sampai level maks — tekan Simpan File untuk menulisnya"
                Pvz2Save.Op.MasteryMaxEligible ->
                    "Mastery ${Pvz2Save.MASTERY_MAX} ditahan untuk tanaman yang sudah level maks — tekan Simpan File untuk menulisnya"
                Pvz2Save.Op.UnlockAllPlants ->
                    "Buka semua tanaman v2 (PERCOBAAN) ditahan — tekan Simpan File untuk menulisnya"
                Pvz2Save.Op.AllPlantsMax ->
                    "MAX semua tanaman (level cap per tanaman + mastery ${Pvz2Save.MASTERY_MAX}) ditahan — tekan Simpan File untuk menulisnya"
            }
        )
    }

    /** Nama tampil operasi Paket Tempur untuk toast/dialog. */
    private fun pvz2BattleOpLabel(op: Pvz2Cdn.BattleOp): String = when (op) {
        Pvz2Cdn.BattleOp.PropsHitpoints9999 ->
            "HP semua tanaman → 9999"
        Pvz2Cdn.BattleOp.PropsDamage9999 ->
            "Damage skalar semua aksi → 9999"
        Pvz2Cdn.BattleOp.PropsStartingCooldown0 ->
            "Cooldown awal semua tanaman → 0"
        Pvz2Cdn.BattleOp.PropsPacketCooldownZero ->
            "Isi ulang semua tanaman → 0 (tanpa tunggu)"
        Pvz2Cdn.BattleOp.PropsCost0 ->
            "Biaya matahari semua tanaman → 0"
        Pvz2Cdn.BattleOp.SheetsMaxSun ->
            "Bank matahari maksimum → 99999"
        Pvz2Cdn.BattleOp.SheetsMowerInstant ->
            "Mesin rumput kembali seketika"
        Pvz2Cdn.BattleOp.LevelStartingSun9999 ->
            "Sun awal level ini → 9999"
        is Pvz2Cdn.BattleOp.LevelAddMowers ->
            "Tambah mesin rumput (${op.moduleName}) ke level ini (PERCOBAAN)"
    }

    /**
     * Tahan satu operasi Paket Tempur CDN lalu
     * segarkan daftar (pola stagePvz2Op): operasi
     * hanya berlaku untuk jenis berkas CDN yang
     * sesuai — dinilai [Pvz2Cdn.battleApplicable] atas
     * dokumen yang sedang dibuka.
     */
    private fun stagePvz2CdnOp(op: Pvz2Cdn.BattleOp) {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.pvz2CdnDoc
        if (!file.isPvz2Cdn || doc == null) {
            toast("File ini bukan data CDN Plants vs. Zombies 2")
            return
        }
        if (!Pvz2Cdn.battleApplicable(doc, op)) {
            toast("Tombol ini tidak berlaku untuk berkas CDN yang sedang dibuka")
            return
        }
        if (op in file.pvz2CdnOps) {
            toast("Operasi itu sudah tertahan — tekan Simpan File untuk menulisnya")
            return
        }
        SaveStore.file = withPvz2CdnOps(file, file.pvz2CdnOps + op)
        refreshList()
        toast(
            "Paket Tempur ditahan: ${pvz2BattleOpLabel(op)} — " +
                "tekan Simpan File untuk menulisnya"
        )
    }

    /**
     * Konfirmasi tombol Damage Paket Tempur (push97,
     * §16.1): dialog menyebut PERSIS berapa aksi yang
     * akan disetel (yang memang membawa field Damage
     * skalar + SplashDamage) dan berapa aksi penembak
     * proyektil murni yang DILEWATI karena damage-nya
     * hidup di data dasar RSB, bukan berkas ini.
     */
    private fun confirmPvz2BattleDamage() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.pvz2CdnDoc
        if (!file.isPvz2Cdn || doc == null ||
            doc.kind != Pvz2Cdn.Kind.PLANT_PROPERTIES
        ) {
            toast("Tombol ini hanya untuk PlantProperties.rton yang sedang dibuka")
            return
        }
        val plan = Pvz2Cdn.damagePlan(doc)
        if (plan.damageActions == 0) {
            toast("Tidak ada aksi ber-damage skalar di berkas ini")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Damage Skalar → 9999?",
            message = "Tombol ini menyetel field Damage skalar ke 9999 pada aksi tanaman " +
                "yang MEMANG membawa field itu di PlantProperties (melee/khusus/ledakan/instan):\n\n" +
                "• ${plan.damageActions} aksi Damage akan disetel ke 9999" +
                (if (plan.splashActions > 0) {
                    "\n• ${plan.splashActions} aksi SplashDamage pendamping ikut disetel ke 9999"
                } else {
                    ""
                }) +
                "\n• ${plan.projectileSkipped} aksi penembak proyektil murni DILEWATI — " +
                "damage mereka hidup di sheet proyektil data dasar game (RSB), bukan di berkas CDN ini, " +
                "jadi editor tidak menyentuhnya.\n\n" +
                "Damage tampil akhir = basis ini × bonus level/mastery tanaman. Operasi ditahan " +
                "dulu; penulisan tetap lewat dialog konfirmasi simpan data CDN (peringatan PushKey).",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Operasi",
            onPositive = {
                stagePvz2CdnOp(Pvz2Cdn.BattleOp.PropsDamage9999)
            },
        )
    }

    /**
     * Konfirmasi tombol "Isi Ulang → 0 (Tanpa Tunggu)"
     * (push97, §16.3; keputusan Kas 4 Des 08:01 WIB —
     * tombol tunggal langsung ke 0, tombol 5.0 "aman"
     * digabungkan): PacketCooldown 0 TIDAK pernah
     * dipakai game pada tanaman asli (minimum vanila
     * teratestasi 5.0) dan penerimaan game belum
     * teruji — status PERCOBAAN dinyatakan di dialog
     * ini, bukan di label tombol.
     */
    private fun confirmPvz2BattlePacketCdZero() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.pvz2CdnDoc
        if (!file.isPvz2Cdn || doc == null ||
            doc.kind != Pvz2Cdn.Kind.PLANT_PROPERTIES
        ) {
            toast("Tombol ini hanya untuk PlantProperties.rton yang sedang dibuka")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Isi Ulang → 0 (Tanpa Tunggu)?",
            message = "PERCOBAAN: PacketCooldown 0 TIDAK pernah dipakai game pada tanaman asli " +
                "(minimum vanila yang teratestasi 5.0 detik). Nilai 0 bisa saja membuat animasi/" +
                "logika isi ulang berperilaku tak terduga atau ditolak game — penerimaan game " +
                "belum teruji di perangkat.\n\n" +
                "Operasi ditahan dulu; penulisan tetap lewat dialog konfirmasi simpan data CDN " +
                "(peringatan PushKey). Berkas asli dicadangkan aplikasi sebelum ditulis.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Tahan (PERCOBAAN)",
            onPositive = {
                stagePvz2CdnOp(Pvz2Cdn.BattleOp.PropsPacketCooldownZero)
            },
        )
    }

    /**
     * Konfirmasi tombol Tambah Mesin Rumput (push97,
     * §16.5a): menambah RTID modul mower ke definisi
     * level adalah operasi data yang codec mampu,
     * tetapi penerimaan game berstatus INDIKASI —
     * dialog menyebut persis RTID yang akan ditambah.
     */
    private fun confirmPvz2BattleAddMowers() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.pvz2CdnDoc
        if (!file.isPvz2Cdn || doc == null) {
            toast("File ini bukan data CDN Plants vs. Zombies 2")
            return
        }
        val moduleName = Pvz2Cdn.mowerModuleNameFor(doc)
        if (moduleName == null) {
            toast(
                if (Pvz2Cdn.mowerModulePresent(doc)) {
                    "Level ini sudah punya mesin rumput"
                } else {
                    "Tombol ini hanya untuk berkas level yang sedang dibuka"
                }
            )
            return
        }
        RichDialog.show(
            activity = this,
            title = "Tambah Mesin Rumput (PERCOBAAN)?",
            message = "PERCOBAAN: berkas level ${file.fileName} tidak punya modul mesin rumput. " +
                "Tombol ini menambahkan rujukan RTID($moduleName@LevelModules) ke daftar modul " +
                "level — isi modulnya sendiri (baris/jenis mower) hidup di data dasar game, dan " +
                "apakah game menerima modul tambahan ini berstatus INDIKASI, belum teruji di perangkat.\n\n" +
                "Operasi ditahan dulu; penulisan tetap lewat dialog konfirmasi simpan data CDN " +
                "(peringatan PushKey). Berkas asli dicadangkan aplikasi sebelum ditulis.",
            negativeLabel = "Batal",
            positiveLabel = "Tetap Tahan (PERCOBAAN)",
            onPositive = {
                stagePvz2CdnOp(Pvz2Cdn.BattleOp.LevelAddMowers(moduleName))
            },
        )
    }

    /**
     * Konfirmasi sebelum menahan operasi MAX SEMUA
     * TANAMAN (push95, §11.6): dialog menyebut jumlah
     * tanaman + total biaya sah yang dilewati (dari
     * [Pvz2Save.allPlantsMaxPlan] atas profil yang
     * sedang dibuka), lalu operasi ditahan lewat
     * [stagePvz2Op] biasa (digerbang Mode Edit Level
     * di sana).
     */
    private fun confirmPvz2AllPlantsMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.pvz2Doc
        if (!file.isPvz2 || doc?.kind != Pvz2Save.Kind.PLAYER_INFO) {
            toast("Tombol ini tidak berlaku untuk berkas PvZ 2 yang sedang dibuka")
            return
        }
        val plan = Pvz2Save.allPlantsMaxPlan(doc)
        if (plan == null || plan.plants == 0) {
            toast("Tidak ada tanaman dengan data katalog yang bisa dimaksimalkan di profil ini")
            return
        }
        val fmt = java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID"))
        fun n(v: Long): String = fmt.format(v)
        RichDialog.show(
            activity = this,
            title = "MAX Semua Tanaman?",
            message = "${plan.plants} tanaman yang kamu miliki akan dinaikkan ke batas level ASLINYA " +
                "masing-masing (10/15/20 menurut katalog data game) + mastery ${Pvz2Save.MASTERY_MAX}, " +
                "ditulis dalam SATU penulisan ke trio pp.dat/snapshot saat kamu menekan Simpan File. " +
                "Paket biji yang sudah terkumpul (x) tidak diubah.\n\n" +
                "Total biaya sah yang dilewati dari keadaan sekarang:\n" +
                "• Paket naik level: ${n(plan.levelPackets)}\n" +
                "• Koin naik level: ${n(plan.levelCoins)}\n" +
                "• Paket mastery: ${n(plan.masteryPackets)}\n" +
                "• Koin mastery: ${n(plan.masteryCoins)}\n" +
                (if (plan.skippedNoData > 0) {
                    "• ${plan.skippedNoData} tanaman dilewati: data katalognya belum terbukti pemetaannya.\n"
                } else {
                    ""
                }) +
                "\nPERINGATAN: save punya KO-OTORITAS SERVER — hasil bisa ditimpa atau di-rollback salinan " +
                "server EA saat sinkron. Backup berkas asli dulu dan lakukan saat game TERTUTUP penuh. " +
                "Risiko sepenuhnya ditanggung pengguna.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Operasi",
            onPositive = { stagePvz2Op(Pvz2Save.Op.AllPlantsMax) },
        )
    }

    /**
     * Konfirmasi PERCOBAAN sebelum menahan operasi
     * buka-semua-tanaman (push93; v2 push95): dialog
     * peringatan server seperti pola operasi percobaan
     * lain, lalu operasi ditahan lewat [stagePvz2Op]
     * biasa.
     */
    private fun confirmPvz2UnlockAll() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isPvz2 || file.pvz2Doc?.kind != Pvz2Save.Kind.PLAYER_INFO) {
            toast("Tombol ini tidak berlaku untuk berkas PvZ 2 yang sedang dibuka")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Buka Semua Tanaman v2 (Percobaan)?",
            message = "Operasi PERCOBAAN v2: semua tanaman sah (id internal 1–229, kecuali id beta/sub-objek) " +
                "ditambahkan ke daftar plis profil ini DAN paket bijinya (x) dinaikkan ke ambang buka tanaman " +
                "itu (SeedPacketCost, atau LevelXP pertama bila tak ada — dari katalog data game), lalu ditulis " +
                "identik ke trio pp.dat/snapshot saat kamu menekan Simpan File.\n\n" +
                "PERINGATAN:\n" +
                "• Versi 1 (entri plis saja, x = 0) TERBUKTI GAGAL di perangkat: penghitung koleksi tidak " +
                "bergerak dan tanaman tetap terkunci. Otopsi pasca-edit membuktikan plis adalah buku besar " +
                "progres, bukan registri kepemilikan — kepemilikan disaksikan server. v2 mengikuti satu-satunya " +
                "hipotesis lokal yang belum teruji (promosi ambang paket: Almanak menampilkan x/ambang pada " +
                "tanaman terkunci); statusnya tetap INDIKASI, belum teruji di perangkat.\n" +
                "• Save punya KO-OTORITAS SERVER: hasil bisa ditimpa atau di-rollback salinan server EA saat sinkron.\n" +
                "• Tanaman yang sudah kamu miliki hanya dinaikkan x-nya bila masih di bawah ambang; level dan mastery tidak berubah.\n\n" +
                "Backup berkas asli dulu dan lakukan saat game TERTUTUP penuh. Risiko sepenuhnya ditanggung pengguna.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Operasi",
            onPositive = { stagePvz2Op(Pvz2Save.Op.UnlockAllPlants) },
        )
    }

    /**
     * Segarkan gerbang Mode Edit Level PvZ 2: kedua
     * toggle diselaraskan ke [pvz2LevelMode] dan
     * semua tombol level aktif/abu-abu mengikutinya
     * (perintah Kas 3 Des 20:15 WIB — edit level
     * hanya lewat toggle ini + tombolnya).
     */
    private fun refreshPvz2LevelGate() {
        for (toggle in pvz2LevelToggles) {
            if (toggle.isChecked != pvz2LevelMode) {
                toggle.isChecked = pvz2LevelMode
            }
        }
        for (btn in pvz2LevelButtons) {
            btn.isEnabled = pvz2LevelMode
            btn.alpha = if (pvz2LevelMode) 1f else 0.45f
        }
        // Grup DUNIA & LEVEL saja: tombol dunia
        // disembunyikan penuh (GONE) selama toggle
        // mati, bukan hanya di-abu-abu-kan (perintah
        // Kas 3 Des 22:17 WIB). Toggle + teks penjelas
        // tetap tampil; grup TANAMAN tidak berubah.
        for (v in pvz2WorldLevelViews) {
            v.visibility = if (pvz2LevelMode) View.VISIBLE else View.GONE
        }
    }

    /** Tahan satu operasi Orang Susah lalu segarkan daftar. */
    private fun stageOrangSusahOp(op: OrangSusahSave.Op) {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isOrangSusah ||
            file.orangSusahDoc?.kind != OrangSusahSave.Kind.PROFILE
        ) {
            toast("File ini bukan save profil Orang Susah Simulator")
            return
        }
        SaveStore.file = withOrangSusahOps(file, file.orangSusahOps + op)
        refreshList()
        toast(
            when (op) {
                OrangSusahSave.Op.ZeroDebts ->
                    "Semua utang ditahan 0 — tekan Simpan File untuk menulisnya"
                OrangSusahSave.Op.PinjolSettled ->
                    "Pinjol ditahan LUNAS — tekan Simpan File untuk menulisnya"
                OrangSusahSave.Op.ClearPolice ->
                    "Status polisi ditahan bersih (PERCOBAAN) — tekan Simpan File untuk menulisnya"
                OrangSusahSave.Op.ExtendBacan ->
                    "Batu Bacan ditahan +24 jam (PERCOBAAN) — tekan Simpan File untuk menulisnya"
                is OrangSusahSave.Op.AddItem ->
                    "Item " + OrangSusahSave.itemDisplayName(op.itemId) +
                        " ditahan +1 — tekan Simpan File untuk menulisnya"
            }
        )
    }

    /** Tahan nilai satu entri Orang Susah (pola preset Cooking). */
    private fun stageOrangSusahEntry(key: String, value: String) {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isOrangSusah) {
            toast("File ini bukan save Orang Susah Simulator")
            return
        }
        val entry = file.entries.firstOrNull { it.key == key } ?: run {
            toast("Entri $key tidak ada di berkas ini")
            return
        }
        if ((entry.editedText ?: entry.rawValue) == value) {
            toast("Nilai entri sudah $value — tidak ada yang ditahan")
            return
        }
        entry.editedText = value
        refreshList()
        toast("Nilai ditahan ke $value — tekan Simpan File untuk menulisnya")
    }

    /** Vital Penuh: HP 150 + energi/lapar/hidrasi/stamina 100. */
    private fun stageOrangSusahVitalsFull() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isOrangSusah) {
            toast("File ini bukan save Orang Susah Simulator")
            return
        }
        var staged = 0
        for ((key, value) in listOf(
            "os/vitals/hp" to "150",
            "os/vitals/energy" to "100",
            "os/vitals/hunger" to "100",
            "os/vitals/hydration" to "100",
            "os/vitals/stamina" to "100",
        )) {
            val entry = file.entries.firstOrNull { it.key == key }
                ?: continue
            if ((entry.editedText ?: entry.rawValue) != value) {
                entry.editedText = value
                staged++
            }
        }
        refreshList()
        toast(
            if (staged > 0) {
                "Vital ditahan penuh — tekan Simpan File untuk menulisnya"
            } else {
                "Vital sudah penuh — tidak ada yang ditahan"
            }
        )
    }

    /** Jagoan Wilayah: kemenangan duel ditahan ke minimal 10
     * (ambang gelar menurut konstanta game). */
    private fun stageOrangSusahDuelChampion() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isOrangSusah) {
            toast("File ini bukan save Orang Susah Simulator")
            return
        }
        val entry = file.entries.firstOrNull { it.key == "os/duelWins" }
            ?: run {
                toast("Entri kemenangan duel tidak ada di berkas ini")
                return
            }
        val current = stagedLong(entry) ?: 0L
        if (current >= 10L) {
            toast("Kemenangan duel sudah $current (≥10 = Jagoan Wilayah) — tidak ada yang ditahan")
            return
        }
        entry.editedText = "10"
        refreshList()
        toast("Kemenangan duel ditahan ke 10 (Jagoan Wilayah) — tekan Simpan File untuk menulisnya")
    }

    /**
     * Dialog Edit Info Player Orang Susah (push94,
     * perintah Kas 3 Des 21:06 + 21:31 WIB): delapan
     * field panel info pemain diedit satu-satu dalam
     * satu dialog — HP, Energi, Nutrisi, Dehidrasi,
     * Stamina + Total halal + Total haram + total
     * curian — tiap field berlabel rentang sah gamenya.
     * Ini alur TOMBOL: nilai wajib angka dalam rentang
     * logika game (di luar itu ditolak dengan pesan yang
     * menyebut field + rentangnya, tidak ada yang
     * ditahan). Nilai yang berubah ditahan sebagai edit
     * entri (pola stageOrangSusahVitalsFull) dan tertulis
     * saat Simpan File.
     */
    private fun showOrangSusahInfoPlayerDialog() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isOrangSusah ||
            file.orangSusahDoc?.kind != OrangSusahSave.Kind.PROFILE
        ) {
            toast("File ini bukan save profil Orang Susah Simulator")
            return
        }
        // (kunci entri, label, rentang tampil, desimal?)
        val fields = listOf(
            listOf("os/vitals/hp", "HP", "0–150", "1"),
            listOf("os/vitals/energy", "Energi", "0–100", "1"),
            listOf("os/vitals/hunger", "Nutrisi", "0–100", "1"),
            listOf("os/vitals/hydration", "Dehidrasi", "0–100", "1"),
            listOf("os/vitals/stamina", "Stamina", "0–100", "1"),
            listOf("os/halalIncome", "Total Halal", "0 atau lebih", "0"),
            listOf("os/haramIncome", "Total Haram", "0 atau lebih", "0"),
            listOf("os/theftIncome", "Total Curian", "0 atau lebih", "0"),
        )
        val edits = ArrayList<EditText>()
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(8), dp(20), 0)
        for ((key, label, range, decimal) in fields) {
            val entry = file.entries.firstOrNull { it.key == key }
            val labelView = TextView(this)
            labelView.text = "$label (rentang sah: $range)"
            labelView.textSize = 12f
            labelView.setTextColor(fileLabel.currentTextColor)
            labelView.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(10) }
            box.addView(labelView)
            val edit = EditText(this)
            edit.setText(entry?.let { it.editedText ?: it.rawValue } ?: "")
            edit.textSize = 14f
            edit.inputType = if (decimal == "1") {
                android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            } else {
                android.text.InputType.TYPE_CLASS_NUMBER
            }
            edit.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            box.addView(edit)
            edits.add(edit)
        }
        val scroll = android.widget.ScrollView(this)
        scroll.addView(box)
        val dialog = AlertDialog.Builder(this)
            .setTitle("Edit Info Player")
            .setView(scroll)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Nilai", null)
            .create()
        // push96 (keluhan Kas 4 Des 00:26 WIB — dialog
        // ini persis yang isinya hilang karena tersentuh
        // area luar): kunci dialog; penutupan hanya
        // lewat tombol Batal / Tahan Nilai.
        RichDialog.lock(dialog)
        dialog.setOnShowListener {
            // Gaya tombol aksi bersama (push101)
            // menggantikan pembulatan per tombol.
            try {
                UiStyle.styleDialogButtons(dialog)
            } catch (e: Exception) {
                // Gaya tombol gagal tidak fatal.
            }
            dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
                .setOnClickListener {
                    // Validasi alur tombol: semua field
                    // wajib angka dalam rentang logika
                    // game; satu saja gagal -> pesan
                    // menyebut field + rentangnya dan
                    // TIDAK ada yang ditahan.
                    val staged = ArrayList<Pair<String, String>>()
                    for ((i, spec) in fields.withIndex()) {
                        val (key, label, range, decimal) = spec
                        val text = edits[i].text.toString().trim()
                        val ok = if (decimal == "1") {
                            val v = text.toDoubleOrNull()
                            val max = if (key == "os/vitals/hp") {
                                150.0
                            } else {
                                100.0
                            }
                            v != null && v.isFinite() &&
                                v >= 0.0 && v <= max
                        } else {
                            val v = text.toLongOrNull()
                            v != null && v >= 0L
                        }
                        if (!ok) {
                            toast("$label harus angka dengan rentang sah $range")
                            return@setOnClickListener
                        }
                        staged.add(key to text)
                    }
                    var changed = 0
                    for ((key, text) in staged) {
                        val entry = file.entries.firstOrNull {
                            it.key == key
                        } ?: continue
                        if ((entry.editedText ?: entry.rawValue) != text) {
                            entry.editedText = text
                            changed++
                        }
                    }
                    dialog.dismiss()
                    refreshList()
                    toast(
                        if (changed > 0) {
                            "$changed nilai Info Player ditahan — tekan Simpan File untuk menulisnya"
                        } else {
                            "Tidak ada nilai Info Player yang berubah"
                        },
                    )
                }
        }
        dialog.show()
    }

    /**
     * Dialog EDIT SEMUA (push98, perintah Kas
     * 4 Des 09:02–09:03 WIB): SATU formulir gabungan
     * berisi SELURUH kolom nilai yang bisa diedit dari
     * berkas yang sedang terbuka — semua game, semua
     * grup — supaya pengguna tidak lagi membuka dialog
     * grup / entri satu per satu (pemicunya: dialog
     * Edit Info Player Orang Susah hanya memuat
     * grupnya sendiri). Definisi kolom dari [EditAll]:
     * daun-daun nilai pohon entri, label + teks yang
     * sama persis dengan editor entri. Aksi khusus
     * (tombol 1× klik, suntik item, operasi massal)
     * tidak masuk formulir ini.
     *
     * Aturan nilai = aturan edit manual tetap Kas:
     * BEBAS. Formulir ini tidak menolak nilai di luar
     * rentang — nilai tertahan apa adanya, lalu
     * peringatan keras [SaveFile.manualEditIssues]
     * ditampilkan sesudah penahanan (dan sekali lagi
     * oleh alur simpan push96) supaya pengguna sadar
     * persis kolom mana yang di luar rentang sah; yang
     * ditolak di sini hanya teks yang BUKAN nilai JSON
     * sah untuk daun JSON (akan merusak format berkas —
     * penolakan yang sama seperti editor entri).
     * SIMPAN tetap langkah terpisah (tombol Simpan
     * File), sama seperti semua jalur tahan lain.
     */
    private fun showEditAllDialog() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        // Gerbang Mode Edit Level PvZ 2 (perintah Kas
        // 3 Des 20:15 WIB): entri level tanaman dikunci
        // selama gerbang mati — formulir mengikuti
        // gerbang yang sama seperti klik entri.
        val gatePlants = file.isPvz2 && !pvz2LevelMode
        val form = EditAll.form(file) { entry ->
            !gatePlants || !entry.key.startsWith("pvz2/plant/")
        }
        if (form.fields.isEmpty()) {
            toast("Berkas ini tidak punya kolom nilai yang bisa diedit")
            return
        }
        // Isian per kolom, diindeks posisi kolom di
        // form.fields. Hanya kolom dari seksi yang
        // sudah dibangun yang punya isian (lihat
        // pembangunan seksi malas di bawah); seksi yang
        // belum pernah dibuka = tidak ada perubahan.
        val edits = HashMap<Int, EditText>()
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20), dp(8), dp(20), 0)
        fun noteView(text: String) {
            val t = TextView(this)
            t.text = text
            t.textSize = 12f
            t.setTextColor(fileLabel.currentTextColor)
            t.alpha = 0.75f
            t.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(10) }
            box.addView(t)
        }
        if (gatePlants) {
            noteView(
                "Kolom level tanaman tidak ditampilkan — " +
                    "aktifkan Mode Edit Level di grup PLANTS VS. ZOMBIES 2 untuk memasukkannya.",
            )
        }
        if (form.skippedLarge > 0) {
            noteView(
                "${form.skippedLarge} kolom berisi teks sangat panjang tidak ditampilkan di sini — " +
                    "edit lewat daftar entri seperti biasa.",
            )
        }
        // Kolom dikelompokkan per seksi (entri asal),
        // urutan mengikuti urutan formulir. Berkas
        // besar (ratusan–ribuan kolom: PlantLevels
        // 2.647 kolom, bundel jurnal EC2 1.362 kolom)
        // TIDAK dibangun seluruhnya di muka — pelajaran
        // lag v1.69.0: ribuan view sekaligus membuat
        // dialog berat dibuka. Di atas ambang 200 kolom
        // seksi mulai TERTUTUP dan isian seksinya baru
        // dibangun saat headernya pertama ditekan
        // (pola grup lipat aplikasi); semua kolom tetap
        // terjangkau dari dialog yang sama. Di bawah
        // ambang, semua seksi langsung terbangun
        // terbuka seperti formulir biasa.
        val lazySections = form.fields.size > 200
        if (lazySections) {
            noteView(
                "Berkas ini punya ${form.fields.size} kolom — tampil per bagian supaya ringan. " +
                    "Ketuk judul bagian untuk membuka isian di dalamnya.",
            )
        }
        val sections = ArrayList<Pair<String, ArrayList<Int>>>()
        for ((i, field) in form.fields.withIndex()) {
            val last = sections.lastOrNull()
            if (last == null || last.first != field.sectionLabel) {
                sections += field.sectionLabel to arrayListOf(i)
            } else {
                last.second += i
            }
        }
        fun buildSectionFields(body: LinearLayout, indices: List<Int>) {
            for (i in indices) {
                val field = form.fields[i]
                val labelView = TextView(this)
                labelView.text = field.label
                labelView.textSize = 12f
                labelView.setTextColor(fileLabel.currentTextColor)
                labelView.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { topMargin = dp(10) }
                body.addView(labelView)
                val edit = EditText(this)
                edit.setText(field.currentText)
                edit.textSize = 14f
                val numeric = !field.plainText &&
                    field.currentText.trim().let {
                        it.isNotEmpty() &&
                            (it[0].isDigit() || it[0] == '-')
                    }
                edit.inputType = if (numeric) {
                    android.text.InputType.TYPE_CLASS_NUMBER or
                        android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL or
                        android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
                } else {
                    android.text.InputType.TYPE_CLASS_TEXT
                }
                edit.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
                body.addView(edit)
                edits[i] = edit
            }
        }
        for ((sectionLabel, indices) in sections) {
            val body = LinearLayout(this)
            body.orientation = LinearLayout.VERTICAL
            body.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            var built = false
            val header = TextView(this)
            header.textSize = 12f
            header.setTextColor(fileLabel.currentTextColor)
            header.alpha = 0.65f
            header.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(14) }
            if (lazySections) {
                body.visibility = View.GONE
                header.text = "▸ $sectionLabel (${indices.size} kolom)"
                header.setOnClickListener {
                    val open = body.visibility != View.VISIBLE
                    if (open && !built) {
                        buildSectionFields(body, indices)
                        built = true
                    }
                    body.visibility = if (open) View.VISIBLE else View.GONE
                    header.text =
                        (if (open) "▾ " else "▸ ") +
                            "$sectionLabel (${indices.size} kolom)"
                }
            } else {
                buildSectionFields(body, indices)
                built = true
                header.text = sectionLabel
            }
            box.addView(header)
            box.addView(body)
        }
        val scroll = android.widget.ScrollView(this)
        scroll.addView(box)
        val dialog = AlertDialog.Builder(this)
            .setTitle("EDIT SEMUA")
            .setView(scroll)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Nilai", null)
            .create()
        // Dikunci seperti dialog isian lain (push96):
        // isian tidak hilang karena tersentuh luar.
        RichDialog.lock(dialog)
        dialog.setOnShowListener {
            // Gaya tombol aksi bersama (push101)
            // menggantikan pembulatan per tombol.
            try {
                UiStyle.styleDialogButtons(dialog)
            } catch (e: Exception) {
                // Gaya tombol gagal tidak fatal.
            }
            dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE)
                .setOnClickListener {
                    // Kumpulkan perubahan; validasi
                    // bentuk saja (daun JSON wajib tetap
                    // nilai JSON sah — kontrak editor
                    // entri). Rentang TIDAK diperiksa:
                    // edit manual bebas.
                    val changes = ArrayList<Pair<EditAll.Field, String>>()
                    for ((i, field) in form.fields.withIndex()) {
                        // Kolom dari seksi malas yang
                        // belum pernah dibuka tidak punya
                        // isian = tidak berubah.
                        val edit = edits[i] ?: continue
                        val text = edit.text.toString()
                        if (text == field.currentText) continue
                        if (!field.plainText &&
                            !SaveEntry.isValidJsonValue(text)
                        ) {
                            toast(
                                "Kolom ${field.label} bukan nilai yang sah — perbaiki dulu",
                            )
                            return@setOnClickListener
                        }
                        changes += field to text
                    }
                    if (changes.isEmpty()) {
                        dialog.dismiss()
                        toast("Tidak ada nilai yang berubah")
                        return@setOnClickListener
                    }
                    val applied = EditAll.apply(file, changes)
                    dialog.dismiss()
                    refreshList()
                    if (applied == 0) {
                        toast("Tidak ada nilai yang berubah")
                        return@setOnClickListener
                    }
                    // Peringatan keras nilai di luar
                    // rentang (aturan edit manual bebas):
                    // nilai SUDAH ditahan — dialog ini
                    // memberi tahu, bukan membatalkan.
                    // Sumbernya pemindai simpan yang sama
                    // (manualEditIssues global + jalur
                    // khusus Orang Susah, yang memang
                    // dikecualikan dari pemindai global
                    // karena dialog simpannya sendiri).
                    val issueLines = ArrayList<String>()
                    for (issue in file.manualEditIssues()) {
                        issueLines +=
                            "• ${issue.label}: ${issue.value} (wajarnya ${issue.rule})"
                    }
                    if (file.isOrangSusah && file.orangSusahDoc != null) {
                        for (v in OrangSusahSave.rangeViolations(osAllValues(file))) {
                            issueLines +=
                                "• ${v.key}: ${v.value} (wajarnya ${v.rangeText})"
                        }
                    }
                    if (issueLines.isNotEmpty()) {
                        val msg = StringBuilder()
                        msg.append(
                            "$applied nilai ditahan. Nilai berikut di luar rentang sah gamenya — " +
                                "tetap tertulis saat kamu menekan Simpan File, dengan risiko save ditolak game:\n",
                        )
                        for (line in issueLines) {
                            msg.append("\n$line")
                        }
                        RichDialog.show(
                            activity = this,
                            title = "Nilai di Luar Rentang Sah",
                            message = msg.toString(),
                            positiveLabel = "Mengerti",
                        )
                    } else {
                        toast(
                            "$applied nilai ditahan — tekan Simpan File untuk menulisnya",
                        )
                    }
                }
        }
        dialog.show()
    }

    /** Pemilih item katalog Orang Susah (110 id terbukti). */
    private fun showOrangSusahAddItemPicker() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isOrangSusah ||
            file.orangSusahDoc?.kind != OrangSusahSave.Kind.PROFILE
        ) {
            toast("File ini bukan save profil Orang Susah Simulator")
            return
        }
        val catalog = OrangSusahSave.ITEM_CATALOG
        val rows = catalog.map { id ->
            DialogRow(
                OrangSusahSave.itemDisplayName(id),
                id + " • " + OrangSusahSave.itemCategory(id),
                null, "🎒",
            )
        }
        showListDialog(
            "Tambah Item",
            "110 item dari katalog game — yang sudah dimiliki bertambah 1 kuantitasnya",
            rows,
            scrollKey = "picker:os-item",
        ) { idx ->
            stageOrangSusahOp(OrangSusahSave.Op.AddItem(catalog[idx]))
        }
    }

    /**
     * Dialog peringatan + batas editor Orang Susah
     * (game ke-22): tampil dari tombol "Peringatan &
     * Batas Editor" di grup LAINNYA. Isinya fakta
     * : save lokal +
     * snapshot Google Play Games (rekonsiliasi revisi
     * per bagian), daftar yang terbukti bisa diedit,
     * daftar PERCOBAAN, dan yang tidak dibangun karena
     * tidak ada wadahnya di game.
     */
    private fun showOrangSusahWarning() {
        RichDialog.show(
            activity = this,
            title = "Orang Susah Simulator — Peringatan",
            message = "Save game ini tersimpan lokal di folder Android/data game DAN disinkronkan game ke snapshot " +
                "Google Play Games. Rekonsiliasi cloud membandingkan revisi per bagian — editor menaikkan revisi " +
                "bagian yang kamu ubah supaya hasil edit diperlakukan sebagai progres terbaru, tetapi snapshot yang " +
                "lebih baru dari sesi bermain sesudahnya tetap bisa menimpa hasil edit. Edit hanya saat game TERTUTUP " +
                "dan buat cadangan berkas .dat asli dulu.\n\n" +
                "TERBUKTI bisa diedit: uang (saldo tunggal), penghitung halal/haram/copet, vital (HP maks 150, " +
                "lainnya maks 100), semua utang warteg/kelontong/SPBU/bengkel/HP + utang kontrakan (kelontong & SPBU " +
                "maks 50.000 — batas validasi game), pinjol lunas, tambah item + kuantitas dari katalog game, batang " +
                "rokok, kemenangan duel (gelar Jagoan Wilayah pada 10+), dan preferensi.\n\n" +
                "EDIT MANUAL BEBAS (aturan Kas): mengedit nilai lewat entri satu-satu tidak dibatasi rentang — " +
                "nilai di luar rentang sah memicu peringatan keras saat simpan (menyebut entri + rentang sahnya) " +
                "dan tetap ditulis bila disetujui, dengan risiko save ditolak game saat muat. Tombol 1× klik " +
                "selalu mengikuti batas logika game. Tombol Edit Info Player mengedit HP, Energi, Nutrisi, " +
                "Dehidrasi, Stamina, Total halal, Total haram, dan total curian satu-satu dengan rentang sahnya. " +
                "Wadah item game ini hanya SATU (inventory.items di life) — bedah save asli membuktikan tidak " +
                "ada wadah item kedua; kitchen.ingredients adalah larik unit angka dapur, bukan wadah item.\n\n" +
                "PERCOBAAN (field-nya ada, efek ujung-ke-ujungnya belum terbukti): fase kontrakan, membersihkan " +
                "status polisi/tertangkap, memperpanjang masa aktif Batu Bacan, dan jumlah kwitansi bantuan. " +
                "Kredit showroom hanya ditampilkan sebagai info — semantik kombinasinya belum terbukti.\n\n" +
                "TIDAK dibangun karena TIDAK ADA wadahnya di game: level wanted/bintang buronan (sistemnya memang " +
                "tidak ada), saldo haram terpisah atau pencucian uang (game memakai satu saldo + penghitung " +
                "kumulatif), dan penghitung jumlah aksi copet (yang ada hanya total rupiah hasil copetan).",
            positiveLabel = "Mengerti",
        )
    }

    /**
     * Tombol instan preset Level Akun Cooking Fever
     * (push90): tahan nilai target ke entri
     * cooking/levelAkun lewat jalur entri yang sama
     * persis seperti edit manual — tertulis saat
     * Simpan File, dengan dialog peringatan kuat
     * saat simpan + sinkron pasangan slot yang tetap
     * berlaku. Fail-closed: belum ada berkas / bukan
     * berkas Cooking / bukan berkas MAIN (entri
     * cooking/levelAkun tidak ada) / target di luar
     * rentang CookingSave (1..100) -> hanya toast,
     * tidak ada yang ditahan.
     */
    private fun stageCookingLevelPreset(target: Int) {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isCooking) {
            toast("File ini bukan save Cooking Fever")
            return
        }
        val entry = file.entries.firstOrNull { it.key == "cooking/levelAkun" } ?: run {
            toast("Level Akun hanya ada di berkas utama Cooking Fever (0.save / 1.save)")
            return
        }
        if (target < CookingSave.ACCOUNT_LEVEL_MIN || target > CookingSave.ACCOUNT_LEVEL_MAX) {
            toast(
                "Level Akun harus angka " +
                    "${CookingSave.ACCOUNT_LEVEL_MIN}–${CookingSave.ACCOUNT_LEVEL_MAX}"
            )
            return
        }
        if (stagedLong(entry) == target.toLong()) {
            toast("Level Akun sudah $target — tidak ada yang ditahan")
            return
        }
        entry.editedText = target.toString()
        refreshList()
        toast("Level Akun ditahan ke $target — tekan Simpan File untuk menulisnya")
    }

    /**
     * Tombol instan "Level +1" Cooking Fever
     * (push90): tahan nilai efektif Level Akun saat
     * ini + 1 ke entri cooking/levelAkun yang sama.
     * Nilai efektif = edit tertahan menang atas nilai
     * berkas (pola stagedLong, sama seperti tombol
     * BusCo). Fail-closed di batas atas: nilai efektif
     * sudah mencapai ACCOUNT_LEVEL_MAX (100) -> tidak
     * ditahan. Penjaga berkas/entri sama seperti
     * stageCookingLevelPreset.
     */
    private fun stageCookingLevelPlusOne() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isCooking) {
            toast("File ini bukan save Cooking Fever")
            return
        }
        val entry = file.entries.firstOrNull { it.key == "cooking/levelAkun" } ?: run {
            toast("Level Akun hanya ada di berkas utama Cooking Fever (0.save / 1.save)")
            return
        }
        val current = stagedLong(entry)?.toInt() ?: run {
            toast("Level Akun tidak terbaca dari berkas ini")
            return
        }
        if (current >= CookingSave.ACCOUNT_LEVEL_MAX) {
            toast("Level Akun sudah maksimal (${CookingSave.ACCOUNT_LEVEL_MAX})")
            return
        }
        val target = current + 1
        entry.editedText = target.toString()
        refreshList()
        toast("Level Akun ditahan ke $target — tekan Simpan File untuk menulisnya")
    }

    /**
     * Cash Maksimal Bus Company Manager (game ke-20):
     * tahan entri busco/cash ke 999.999.999.999 (aman
     * di long) lewat entri editor yang sama seperti
     * edit manual; tertulis saat Simpan File. Ledger
     * SENGAJA tidak disentuh (Load game tidak
     * mengeceknya — lihat BusCoSave).
     */
    private fun stageBusCoCashMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isBusCo) {
            toast("File ini bukan save Bus Company Manager (busco_save.json)")
            return
        }
        val target = file.entries.firstOrNull { it.key == "busco/cash" }
        if (target == null) {
            toast("Entri cash tidak ditemukan di file ini")
            return
        }
        if ((stagedLong(target) ?: 0L) >= BusCoSave.CASH_MAX) {
            toast("Cash sudah maksimal — tidak ada yang ditahan")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Maksimalkan cash?")
            .setMessage(
                "Cash perusahaan akan ditahan ke 999.999.999.999 dan " +
                    "tertulis saat kamu menekan Simpan File."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Maksimal") { _, _ ->
                target.editedText = BusCoSave.CASH_MAX.toString()
                refreshList()
                toast("Cash ditahan maksimal — tekan Simpan File untuk menulisnya")
            }
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Reputasi Maksimal Bus Company Manager: tahan
     * entri busco/reputation ke 5.0 — skala reputasi
     * game terbukti 0..5 ("Reputation {0}/5" di
     * string game; milestone "Reach reputation 4.5").
     */
    private fun stageBusCoReputationMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isBusCo) {
            toast("File ini bukan save Bus Company Manager (busco_save.json)")
            return
        }
        val target = file.entries.firstOrNull { it.key == "busco/reputation" }
        if (target == null) {
            toast("Entri reputasi tidak ditemukan di file ini")
            return
        }
        val current = (target.editedText ?: target.rawValue).toFloatOrNull() ?: 0f
        if (current >= BusCoSave.REPUTATION_MAX) {
            toast("Reputasi sudah maksimal — tidak ada yang ditahan")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Maksimalkan reputasi?")
            .setMessage(
                "Reputasi perusahaan akan ditahan ke 5.0 (skala game 0–5) " +
                    "dan tertulis saat kamu menekan Simpan File."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Maksimal") { _, _ ->
                target.editedText = BusCoSave.REPUTATION_MAX.toString()
                refreshList()
                toast("Reputasi ditahan maksimal — tekan Simpan File untuk menulisnya")
            }
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /** Format Rupiah bertitik untuk label dialog BusCo. */
    private fun busCoRp(v: Long): String =
        "Rp " + v.toString().replace(Regex("(\\d)(?=(\\d{3})+$)"), "\$1.")

    /**
     * Terapkan satu aksi struktural BusCoOps ke dokumen
     * kerja: edit entri yang sedang tertahan DITERAPKAN
     * DULU (toPlainBytes), aksi berjalan atas teks itu,
     * lalu file diikat ulang dari hasil aksi. Berkas di
     * disk TIDAK berubah sampai Simpan File ditekan.
     * Aksi yang ditolak BusCoOps (cash kurang, pool
     * penuh, struktur tak cocok) hanya memunculkan pesan.
     */
    private fun applyBusCoOps(
        action: String,
        model: String? = null,
        pool: String? = null,
        city: String? = null
    ) {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isBusCo) {
            toast("File ini bukan save Bus Company Manager (busco_save.json)")
            return
        }
        val baseText = String(file.toPlainBytes(), Charsets.UTF_8)
        val result = BusCoOps.apply(baseText, action, model, pool, city)
        if (result == null) {
            toast("Aksi ditolak — syarat tidak terpenuhi (cash kurang, pool penuh, atau struktur save tidak cocok)")
            return
        }
        val newFile = SaveFile.parseBusCo(file.fileName, result.text)
        if (newFile == null) {
            toast("Hasil aksi tidak valid — dibatalkan, file tidak berubah")
            return
        }
        SaveStore.file = newFile
        SaveStore.originalBytes = result.text.toByteArray(Charsets.UTF_8)
        fileLabel.text = "File: ${file.fileName} (${SaveStore.originalBytes!!.size} byte) — Bus Company Manager (busco_save JSON, tanpa enkripsi)"
        statusLabel.text = newFile.decryptSummary()
        refreshList()
        toast(result.summary + " — tekan Simpan File untuk menulisnya")
    }

    /** Teks dokumen kerja BusCo saat ini (edit entri tertahan sudah diterapkan). */
    private fun busCoWorkingText(): String? {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return null
        }
        if (!file.isBusCo) {
            toast("File ini bukan save Bus Company Manager (busco_save.json)")
            return null
        }
        return String(file.toPlainBytes(), Charsets.UTF_8)
    }

    /**
     * Tambah Bus BusCo: pilih model dari katalog game
     * (BusCoData — termahal/terbaik jb5dd "Bus 10 Double
     * Decker"), lalu pilih pool tujuan. Semantik BuyNew
     * game: cash dipotong harga katalog, plat/slot/uid
     * mengikuti rumus game (lihat BusCoOps).
     */
    private fun showBusCoAddBusPicker() {
        val text = busCoWorkingText() ?: return
        val summary = BusCoOps.summarize(text) ?: run {
            toast("Struktur save tidak cocok untuk aksi ini")
            return
        }
        val models = BusCoOps.MODELS.sortedByDescending { it.priceNew }
        val labels = models.map { m ->
            m.name + " — " + busCoRp(m.priceNew) + " (" + m.seats + " kursi)" +
                (if (m.id == BusCoOps.BEST_MODEL_ID) " — termahal/terbaik" else "") +
                (if (summary.cash < m.priceNew) " — cash kurang" else "")
        }
        AlertDialog.Builder(this)
            .setTitle("Tambah Bus — Pilih Model")
            .setItems(labels.toTypedArray<CharSequence>()) { _, which ->
                val m = models[which]
                val pools = ArrayList<Pair<String, String>>()
                val homeCount = summary.busCountByPool[""] ?: 0
                val homeCap = summary.capacityByPool[""] ?: 0
                pools.add("" to "Pool Utama (Garasi) — $homeCount/$homeCap bus")
                for (cid in summary.branchIds) {
                    val c = summary.busCountByPool[cid] ?: 0
                    val cap = summary.capacityByPool[cid] ?: 0
                    pools.add(cid to "Pool " + (BusCoOps.CITY_BY_ID[cid]?.name ?: cid) + " — $c/$cap bus")
                }
                AlertDialog.Builder(this)
                    .setTitle("Tambah Bus — Pilih Pool")
                    .setItems(pools.map { it.second }.toTypedArray<CharSequence>()) { _, pw ->
                        applyBusCoOps("add_bus", model = m.id, pool = pools[pw].first)
                    }
                    .setNegativeButton("Batal", null)
                    .show().also { UiStyle.styleDialogButtons(it) }
            }
            .setNegativeButton("Batal", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Tambah Cabang BusCo: pilih kota yang belum jadi
     * cabang (bukan kota asal). Semantik OpenBranch game:
     * cash dipotong biaya buka dari tabel data, cabang
     * mulai level 0, reputasi +0.05.
     */
    private fun showBusCoAddBranchPicker() {
        val text = busCoWorkingText() ?: return
        val summary = BusCoOps.summarize(text) ?: run {
            toast("Struktur save tidak cocok untuk aksi ini")
            return
        }
        val cities = BusCoOps.CITIES.filter {
            it.id != summary.homeBase && it.id !in summary.branchIds
        }
        if (cities.isEmpty()) {
            toast("Semua kota sudah menjadi cabang")
            return
        }
        val labels = cities.map { c ->
            c.name + " — buka " + busCoRp(BusCoOps.branchCost(c.id, 0)) +
                (if (summary.cash < BusCoOps.branchCost(c.id, 0)) " — cash kurang" else "")
        }
        AlertDialog.Builder(this)
            .setTitle("Tambah Cabang — Pilih Kota")
            .setItems(labels.toTypedArray<CharSequence>()) { _, which ->
                applyBusCoOps("open_branch", city = cities[which].id)
            }
            .setNegativeButton("Batal", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Upgrade Semua Maksimal BusCo: garasi ke level 5
     * dan semua cabang ke level 2 sekaligus — obat
     * "capek ngeklik" upgrade di game. Semua-atau-tidak
     * sama sekali: bila cash kurang dari total biaya,
     * aksi ditolak utuh (biaya mengikuti Post game per
     * langkah, jadi ledger/buku tetap persis pola game).
     */
    private fun confirmBusCoUpgradeAll() {
        if (busCoWorkingText() == null) return
        AlertDialog.Builder(this)
            .setTitle("Upgrade semua maksimal?")
            .setMessage(
                "Garasi akan dinaikkan ke level 5 dan semua cabang ke level 2. " +
                    "Cash dipotong sesuai biaya resmi game per langkah. Bila cash " +
                        "kurang dari total biaya, aksi dibatalkan seluruhnya."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Upgrade Semua") { _, _ ->
                applyBusCoOps("upgrade_all")
            }
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Lengkapi Semua Pool BusCo: pilih model, lalu tiap
     * pool diisi bus model itu sampai kapasitas penuh,
     * semua bus dipasangi sopir (rekrut skill 5 bila
     * kurang) dan trayek mengikuti aturan anti-nabrak
     * (1 trayek 1 bus selama masih ada trayek kosong).
     */
    private fun showBusCoFillPicker() {
        if (busCoWorkingText() == null) return
        val models = BusCoOps.MODELS.sortedByDescending { it.priceNew }
        val labels = models.map { m ->
            m.name + " — " + busCoRp(m.priceNew) + " (" + m.seats + " kursi)" +
                (if (m.id == BusCoOps.BEST_MODEL_ID) " — termahal/terbaik" else "")
        }
        AlertDialog.Builder(this)
            .setTitle("Lengkapi Semua Pool — Pilih Model Bus")
            .setItems(labels.toTypedArray<CharSequence>()) { _, which ->
                applyBusCoOps("auto_set_all", model = models[which].id)
            }
            .setNegativeButton("Batal", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Semua Mata Uang & Material Maksimal OTR 2
     * (v1.42.0, perintah Kas 2 Des 12:25 WIB —
     * "dipermudah"): tahan saldo slot CURR terbukti
     * (0 Coins, 2 Iron, 3 Plastic, 4 Gold, 5 Copper,
     * 6 Platinum, 7 Microchip — OtrSave.CURR_MAX_SLOTS)
     * ke 999.999 lewat entri editor yang sama seperti
     * edit manual; tertulis saat Simpan File. Slot 9
     * (Respect Point, masih indikasi) dan slot tak
     * dikenal (1/8/10) SENGAJA tidak disentuh.
     */
    private fun stageOtrCurrenciesMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isOtr) {
            toast("File ini bukan save OTR 2 (config.dat / config.datB)")
            return
        }
        val targets = OtrSave.CURR_MAX_SLOTS.mapNotNull { slot ->
            file.entries.firstOrNull { it.key == "otr/curr/$slot" }
        }
        if (targets.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Seksi CURR tidak ditemukan")
                .setMessage(
                    "File ini tidak memuat seksi saldo (CURR) yang terurai, " +
                        "jadi tidak ada mata uang/material yang bisa " +
                        "dimaksimalkan. Saldo tetap bisa muncul sebagai entri " +
                        "mentah hanya-lihat bila struktur UserData berbeda."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        if (targets.all { (stagedLong(it) ?: 0L) >= OtrSave.CURR_MAX_VALUE }) {
            toast("Semua mata uang & material sudah maksimal — tidak ada yang ditahan")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Maksimalkan semua mata uang & material?")
            .setMessage(
                "Coins, Iron, Plastic, Gold, Copper, Platinum, dan Microchip " +
                    "akan ditahan ke 999.999 dan tertulis saat kamu menekan " +
                    "Simpan File. Respect Point (masih indikasi) dan slot mata " +
                    "uang yang belum teridentifikasi TIDAK ikut diubah."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Maksimal") { _, _ ->
                for (e in targets) e.editedText = OtrSave.CURR_MAX_VALUE.toString()
                refreshList()
                toast("Mata uang & material ditahan maksimal — tekan Simpan File untuk menulisnya")
            }
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Platinum Maksimal OTR 2 (v1.42.0): versi satu
     * slot dari tombol paket di atas — tahan hanya
     * slot 6 (Platinum, terbukti dari layar Shop) ke
     * 999.999. Dialog menyebut Platinum adalah mata
     * uang premium supaya pilihan besar itu sadar.
     */
    private fun stageOtrPlatinumMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isOtr) {
            toast("File ini bukan save OTR 2 (config.dat / config.datB)")
            return
        }
        val entry = file.entries.firstOrNull { it.key == "otr/curr/6" }
        if (entry == null) {
            AlertDialog.Builder(this)
                .setTitle("Seksi CURR tidak ditemukan")
                .setMessage(
                    "File ini tidak memuat seksi saldo (CURR) yang terurai, " +
                        "jadi Platinum tidak bisa dimaksimalkan dari sini."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        if ((stagedLong(entry) ?: 0L) >= OtrSave.CURR_MAX_VALUE) {
            toast("Platinum sudah maksimal — tidak ada yang ditahan")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Maksimalkan Platinum?")
            .setMessage(
                "Platinum (mata uang premium) akan ditahan ke 999.999 dan " +
                    "tertulis saat kamu menekan Simpan File. Mata uang dan " +
                    "material lain tidak berubah."
            )
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Maksimal") { _, _ ->
                entry.editedText = OtrSave.CURR_MAX_VALUE.toString()
                refreshList()
                toast("Platinum ditahan maksimal — tekan Simpan File untuk menulisnya")
            }
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Buka Semua Kendaraan (Percobaan) OTR 2
     * (v1.42.0): tahan field progres f2 semua record
     * VEHC yang masih 0 ke 93 — pola nilai kendaraan
     * paling terprogres di save asli (8 dari 40
     * record; OtrSave.VEHC_TRIAL_PATTERN). JUJUR apa
     * adanya: arti f2 adalah bitmask progres/upgrade
     *  — belum
     * terbukti 93 berarti "dimiliki", kendaraan aktif
     * Kas sendiri ber-f2 10 dan TIDAK diubah di sini,
     * dan penerimaan di dalam game belum teruji.
     * Record yang sudah terprogres (93/10) tidak
     * disentuh; tertulis saat Simpan File.
     */
    private fun stageOtrVehiclesTrial() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isOtr) {
            toast("File ini bukan save OTR 2 (config.dat / config.datB)")
            return
        }
        val vehc = file.entries.filter {
            it.key.startsWith("otr/vehc/") && !it.key.endsWith("/id")
        }
        if (vehc.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Seksi VEHC tidak ditemukan")
                .setMessage(
                    "File ini tidak memuat seksi kendaraan (VEHC) yang " +
                        "terurai, jadi tidak ada kendaraan yang bisa dibuka " +
                        "dari sini."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        val zeros = vehc.filter { (stagedLong(it) ?: -1L) == 0L }
        if (zeros.isEmpty()) {
            toast("Tidak ada kendaraan beralur 0 — semua sudah terprogres")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Buka semua kendaraan? (PERCOBAAN)",
            message = "Field progres (f2) ${zeros.size} kendaraan yang masih 0 " +
                "akan ditahan ke 93 — pola kendaraan paling terprogres " +
                "di save ini. JUJUR: arti f2 adalah bitmask progres " +
                "(INDIKASI) dan belum terbukti berarti \"dimiliki\"; " +
                "kendaraan yang sudah terprogres tidak diubah, dan " +
                "hasilnya di dalam game belum teruji. Risiko " +
                "ditanggung pengguna. Tertulis saat Simpan File.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Buka Kendaraan",
            onPositive = {
                for (e in zeros) e.editedText = OtrSave.VEHC_TRIAL_PATTERN.toString()
                refreshList()
                toast("Kendaraan ditahan terbuka (percobaan) — tekan Simpan File untuk menulisnya")
            },
        )
    }

    // ============ EC2 — Epic Conquest 2 (v1.44.0) ============
    // Editor terstruktur di atas lapis PlayerPrefs yang
    // byte-identik (v3.2.1)
    //. Semua aksi hanya MENAHAN editedText
    // entri kunci manajer + cermin EC2_CLOUD_ALL_DATA lewat
    // Ec2Data; penulisan tetap jalur Ec2Save lama (trailer
    // dipertahankan). Perintah eksplisit Kas 2 Des 13:34
    // WIB: buat apa pun risikonya + cari celahnya — semua
    // fitur berlabel Percobaan dan berdialog.

    /** Teks efektif satu entri EC2: edit tertahan menang atas nilai mentah. */
    private fun ec2Text(e: SaveEntry): String = e.editedText ?: e.rawValue

    private fun ec2Entry(file: SaveFile, key: String): SaveEntry? =
        file.entries.firstOrNull { it.key == key }

    /** Muat katalog item EC2 dari tabel tertanam vault Rust (sekali proses); null = gagal muat. */
    private fun ensureEc2Catalog(): List<Ec2Data.ItemDef>? {
        ec2Catalog?.let { return it }
        return try {
            val tableBytes = VaultNative.vaultTableAll("ec2_items") ?: return null
            val text = String(tableBytes, Charsets.UTF_8)
            val parsed = Ec2Data.parseCatalog(text)
            if (parsed.isEmpty()) null else {
                ec2Catalog = parsed
                parsed
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun ec2MissingDialog(what: String) {
        AlertDialog.Builder(this)
            .setTitle("Data EC2 tidak ditemukan")
            .setMessage(
                "File ini tidak memuat $what, jadi aksi ini tidak bisa " +
                    "dijalankan. Pastikan file yang dibuka adalah " +
                    "com.GacoGames.EC2.v2.playerprefs.xml dari game " +
                    "Epic Conquest 2 v3.2.1."
            )
            .setPositiveButton("OK", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Emas & Ruby EC2 (Percobaan): dialog dua angka; nilai
     * ditulis Ec2Data ke PROFILE + cermin cloud.userData.
     * Bila RUBY berubah, wajib lewat dialog peringatan
     * terkeras dulu (showEc2RubyWarning) — gold saja cukup
     * dialog ini.
     */
    private fun stageEc2Wallet() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isEc2) {
            toast("File ini bukan save EC2 (playerprefs)")
            return
        }
        val profE = ec2Entry(file, Ec2Data.KEY_PROFILE) ?: run {
            ec2MissingDialog("entri profil (EC2_PROFILE_NEW)")
            return
        }
        val cloudE = ec2Entry(file, Ec2Data.KEY_CLOUD) ?: run {
            ec2MissingDialog("entri bundel cloud (EC2_CLOUD_ALL_DATA)")
            return
        }
        val wallet = Ec2Data.wallet(ec2Text(profE)) ?: run {
            ec2MissingDialog("field gold/ruby di profil")
            return
        }
        val (curGold, curRuby) = wallet
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
        }
        val goldLabel = TextView(this).apply { text = "Emas (gold)" }
        val goldInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(curGold.toString())
            setSingleLine()
        }
        val rubyLabel = TextView(this).apply {
            text = "Ruby (PERCOBAAN — ada peringatan tambahan)"
        }
        val rubyInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(curRuby.toString())
            setSingleLine()
        }
        layout.addView(goldLabel)
        layout.addView(goldInput)
        layout.addView(rubyLabel)
        layout.addView(rubyInput)
        AlertDialog.Builder(this)
            .setTitle("Emas & Ruby EC2 (Percobaan)")
            .setMessage(
                "Nilai ditahan dan tertulis saat Simpan File, di profil " +
                    "dan di cermin cloud lokalnya sekaligus. Gold tidak " +
                    "punya pasangan anti-tamper lokal; Ruby BERUBAH " +
                    "memicu peringatan tambahan sesudah ini."
            )
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan") { _, _ ->
                val g = goldInput.text.toString().toLongOrNull()
                val r = rubyInput.text.toString().toLongOrNull()
                if (g == null || r == null || g < 0 || r < 0) {
                    toast("Angka tidak valid — tidak ada yang ditahan")
                } else if (g == curGold && r == curRuby) {
                    toast("Tidak ada perubahan Emas/Ruby")
                } else if (r != curRuby) {
                    showEc2RubyWarning(profE, cloudE, g, r, curRuby)
                } else {
                    applyEc2Wallet(profE, cloudE, g, r)
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /**
     * PERINGATAN TERKERAS Ruby: pristineRuby +
     * pristineLedgerSequence — buku besar ruby terverifikasi
     * — TIDAK ADA di file lokal sama sekali (terbukti 0
     * kemunculan di sampel asli); keduanya hanya catatan
     * server PlayFab. Editor tidak bisa menyamakannya, dan
     * menyuntikkan field-nya ke JSON lokal justru menyimpang
     * dari format game. Ketidakcocokan ruby vs ledger bisa
     * terdeteksi saat sinkron (game punya status sus/bonk
     * di server) — saldo bisa ditimpa atau akun ditandai.
     */
    private fun showEc2RubyWarning(
        profE: SaveEntry, cloudE: SaveEntry,
        gold: Long, ruby: Long, curRuby: Long,
    ) {
        RichDialog.show(
            activity = this,
            title = "⚠ PERINGATAN KERAS — RUBY",
            message = "Ruby akan diubah dari $curRuby menjadi $ruby.\n\n" +
                "Ruby dijaga buku besar server (pristineRuby + " +
                "pristineLedgerSequence) yang TIDAK tersimpan di " +
                "file ini dan TIDAK bisa disamakan dari editor. " +
                "Saat game tersinkron ke PlayFab, ruby hasil edit " +
                "yang tidak cocok dengan catatan server bisa " +
                "DITIMPA, DITOLAK, atau menandai akun (status " +
                "sus/bonk memang ada di game ini).\n\n" +
                "Tidak ada cara lokal untuk membuat edit ini " +
                "terlihat sah. Lanjutkan hanya bila kamu menerima " +
                "risikonya.",
            negativeLabel = "Batal",
            positiveLabel = "Saya Terima Risikonya — Tahan",
            onPositive = { applyEc2Wallet(profE, cloudE, gold, ruby) },
        )
    }

    private fun applyEc2Wallet(
        profE: SaveEntry, cloudE: SaveEntry, gold: Long, ruby: Long,
    ) {
        var profT = ec2Text(profE)
        var cloudT = ec2Text(cloudE)
        val g = Ec2Data.setGold(profT, cloudT, gold) ?: run {
            toast("Gagal menahan Emas — struktur profil tidak dikenal")
            return
        }
        profT = g.first
        cloudT = g.second
        val r = Ec2Data.setRuby(profT, cloudT, ruby) ?: run {
            toast("Gagal menahan Ruby — struktur profil tidak dikenal")
            return
        }
        profE.editedText = r.first
        cloudE.editedText = r.second
        refreshList()
        toast("Emas & Ruby ditahan — tekan Simpan File untuk menulisnya")
    }

    /**
     * Stat Hero EC2 (Percobaan): pilih hero (bila >1), lalu
     * dialog LEVEL/EXP/STR/INT/DEX/AGI/VIT; ditulis Ec2Data
     * ke EC2_HERO_NEW + cermin cloud.heroesData. Damage
     * adalah TURUNAN atribut + equipment (tidak ada field
     * damage tersimpan) — menaikkan STR/INT menaikkan
     * damage; lompatan level/stat jauh dari progres wajar
     * terlihat di sinkron cloud.
     */
    private fun stageEc2HeroStats() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isEc2) {
            toast("File ini bukan save EC2 (playerprefs)")
            return
        }
        val heroE = ec2Entry(file, Ec2Data.KEY_HERO) ?: run {
            ec2MissingDialog("entri hero (EC2_HERO_NEW)")
            return
        }
        val cloudE = ec2Entry(file, Ec2Data.KEY_CLOUD) ?: run {
            ec2MissingDialog("entri bundel cloud (EC2_CLOUD_ALL_DATA)")
            return
        }
        val summaries = Ec2Data.heroSummaries(ec2Text(heroE)) ?: run {
            ec2MissingDialog("daftar heroes di EC2_HERO_NEW")
            return
        }
        if (summaries.size == 1) {
            showEc2HeroForm(heroE, cloudE, 0)
        } else {
            AlertDialog.Builder(this)
                .setTitle("Pilih Hero")
                .setItems(summaries.toTypedArray()) { _, which ->
                    showEc2HeroForm(heroE, cloudE, which)
                }
                .setNegativeButton("Batal", null)
                .show().also { UiStyle.styleDialogButtons(it) }
        }
    }

    private fun showEc2HeroForm(heroE: SaveEntry, cloudE: SaveEntry, index: Int) {
        val cur = Ec2Data.heroStats(ec2Text(heroE), index) ?: run {
            ec2MissingDialog("stat hero ke-${index + 1}")
            return
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
        }
        val inputs = LinkedHashMap<String, EditText>()
        for (f in Ec2Data.HERO_FIELDS) {
            layout.addView(TextView(this).apply { text = f })
            val input = EditText(this).apply {
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText((cur[f] ?: 0L).toString())
                setSingleLine()
            }
            inputs[f] = input
            layout.addView(input)
        }
        val scroll = android.widget.ScrollView(this).apply { addView(layout) }
        AlertDialog.Builder(this)
            .setTitle("Stat Hero ${index + 1} (Percobaan)")
            .setMessage(
                "Damage diturunkan dari atribut ini + equipment yang " +
                    "dipakai (tidak ada field damage tersimpan). Nilai " +
                    "ditahan di data hero + cermin cloud-nya, tertulis " +
                    "saat Simpan File."
            )
            .setView(scroll)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Stat") { _, _ ->
                val stats = LinkedHashMap<String, Long>()
                var valid = true
                for ((f, input) in inputs) {
                    val v = input.text.toString().toLongOrNull()
                    if (v == null || v < 0 || (f == "LEVEL" && v < 1)) {
                        valid = false
                        break
                    }
                    stats[f] = v
                }
                if (!valid) {
                    toast("Ada stat tidak valid — tidak ada yang ditahan")
                } else {
                    val res = Ec2Data.setHeroStats(
                        ec2Text(heroE), ec2Text(cloudE), index, stats,
                    )
                    if (res == null) {
                        toast("Gagal menahan stat — struktur hero tidak dikenal")
                    } else {
                        heroE.editedText = res.first
                        cloudE.editedText = res.second
                        refreshList()
                        toast("Stat hero ditahan — tekan Simpan File untuk menulisnya")
                    }
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    private fun ec2ItemLabel(def: Ec2Data.ItemDef): String =
        "${def.name} — ${def.id} · ${def.category}" +
            if (def.exclusive) " · EKSKLUSIF" else ""

    /**
     * Tambah Item EC2 (Percobaan): pemilih dari katalog
     * 570 id unik hasil ekstrak aset game (ec2_items.txt),
     * bisa dicari. Item eksklusif (kostum event/Abyssal/
     * spooky — ditandai di katalog) wajib lewat dialog
     * percobaan dan dicatat ke eventExclusiveItems juga.
     */
    private fun showEc2AddItem() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isEc2) {
            toast("File ini bukan save EC2 (playerprefs)")
            return
        }
        val catalog = ensureEc2Catalog() ?: run {
            toast("Katalog item EC2 gagal dimuat dari aset aplikasi")
            return
        }
        var shown: List<Ec2Data.ItemDef> = catalog
        val adapter = android.widget.ArrayAdapter(
            this, android.R.layout.simple_list_item_1,
            shown.map { ec2ItemLabel(it) }.toMutableList(),
        )
        val listView = ListView(this).apply {
            isFastScrollEnabled = true // push82: scrollbar cepat bisa ditarik
            this.adapter = adapter
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(430),
            )
        }
        val searchBox = EditText(this).apply {
            hint = "Cari item (nama / id / kategori)…"
            setSingleLine()
        }
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim().orEmpty()
                shown = if (q.isEmpty()) catalog else catalog.filter {
                    it.name.contains(q, ignoreCase = true) ||
                        it.id.contains(q, ignoreCase = true) ||
                        it.category.contains(q, ignoreCase = true)
                }
                adapter.clear()
                adapter.addAll(shown.map { ec2ItemLabel(it) })
                adapter.notifyDataSetChanged()
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(searchBox)
            addView(listView)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Tambah Item EC2 (Percobaan)")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .create()
        // push96: dialog pemilih berisi kotak cari —
        // jangan hilang karena sentuhan luar.
        RichDialog.lock(dialog)
        listView.setOnItemClickListener { _, _, pos, _ ->
            val def = shown.getOrNull(pos) ?: return@setOnItemClickListener
            dialog.dismiss()
            showEc2AddItemQty(file, def)
        }
        dialog.show()
        UiStyle.styleDialogButtons(dialog)
    }

    private fun showEc2AddItemQty(file: SaveFile, def: Ec2Data.ItemDef) {
        val qtyInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText("1")
            setSingleLine()
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
            addView(
                TextView(this@MainActivity).apply {
                    text = if (def.category == "equipments") {
                        "Jumlah = banyaknya instans baru (maks " +
                            "${Ec2Data.MAX_NEW_INSTANCES} per aksi)"
                    } else {
                        "Jumlah = quantity (digabung bila item sudah ada)"
                    }
                },
            )
            addView(qtyInput)
        }
        AlertDialog.Builder(this)
            .setTitle("${def.name} (${def.id})")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Tambah") { _, _ ->
                val qty = qtyInput.text.toString().toIntOrNull()
                if (qty == null || qty <= 0 || qty > 99999) {
                    toast("Jumlah tidak valid — tidak ada yang ditahan")
                } else if (def.exclusive) {
                    showEc2ExclusiveWarning(file, def, qty)
                } else {
                    stageEc2AddItem(file, def, qty)
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /**
     * Dialog percobaan item eksklusif: kepemilikan item
     * event dicek game terhadap eventExclusiveItems, jadi
     * editor menulis daftar itu DAN ItemInstance-nya
     * sekaligus (profil + cermin cloud). Validasi ulang
     * oleh server PlayFab mungkin — label percobaan.
     */
    private fun showEc2ExclusiveWarning(
        file: SaveFile, def: Ec2Data.ItemDef, qty: Int,
    ) {
        RichDialog.show(
            activity = this,
            title = "Item Eksklusif — PERCOBAAN",
            message = "${def.name} (${def.id}) adalah item eksklusif event. " +
                "Id-nya akan dicatat ke eventExclusiveItems DAN " +
                "instans itemnya ditambahkan ke inventaris, di " +
                "profil + cermin cloud lokal sekaligus.\n\n" +
                "Kepemilikan item event bisa divalidasi ulang oleh " +
                "server PlayFab saat sinkron — item bisa hilang " +
                "atau akun ditandai. Risiko ditanggung pengguna.",
            negativeLabel = "Batal",
            positiveLabel = "Saya Terima Risikonya — Tahan",
            onPositive = { stageEc2AddItem(file, def, qty) },
        )
    }

    private fun stageEc2AddItem(file: SaveFile, def: Ec2Data.ItemDef, qty: Int) {
        val prefsKey = Ec2Data.CATEGORY_PREFS[def.category] ?: run {
            toast("Kategori item tidak dikenal: ${def.category}")
            return
        }
        val invE = ec2Entry(file, prefsKey) ?: run {
            ec2MissingDialog("entri inventaris $prefsKey")
            return
        }
        val cloudE = ec2Entry(file, Ec2Data.KEY_CLOUD) ?: run {
            ec2MissingDialog("entri bundel cloud (EC2_CLOUD_ALL_DATA)")
            return
        }
        var cloudT = ec2Text(cloudE)
        if (def.exclusive) {
            val profE = ec2Entry(file, Ec2Data.KEY_PROFILE) ?: run {
                ec2MissingDialog("entri profil (EC2_PROFILE_NEW)")
                return
            }
            val res = Ec2Data.addExclusiveId(ec2Text(profE), cloudT, def.id) ?: run {
                toast("Gagal mencatat item eksklusif — struktur profil tidak dikenal")
                return
            }
            profE.editedText = res.first
            cloudT = res.second
        }
        val res = Ec2Data.addItem(ec2Text(invE), cloudT, def, qty) ?: run {
            toast("Gagal menahan item — struktur inventaris tidak dikenal")
            return
        }
        invE.editedText = res.first
        cloudE.editedText = res.second
        refreshList()
        toast(
            "Item ditahan: ${def.name} x$qty — tekan Simpan File untuk menulisnya",
        )
    }

    // ---------- EC2 jurnal offline (v1.45.0) ----------
    // Tiga aksi yang sama dengan wadah EC2 prefs, tapi di
    // atas bundel Latest JURNAL offline-saves lewat
    // Ec2Journal — lapis yang benar-benar dimuat game
    // v3.2.1. Edit ditahan sebagai
    // editedText entri bundel; Simpan File merakit ulang
    // amplop + Fingerprint + checksum (Ec2Journal.build).
    // Jurnal yang tidak lolos verifikasi mandiri
    // (Doc.verified = false) ditolak di sini (fail-closed).

    private fun ec2JournalMissingDialog(what: String) {
        AlertDialog.Builder(this)
            .setTitle("Data jurnal EC2 tidak ditemukan")
            .setMessage(
                "File ini tidak memuat $what, jadi aksi ini tidak bisa " +
                    "dijalankan. Pastikan file yang dibuka adalah " +
                    "berkas jurnal di folder offline-saves game " +
                    "Epic Conquest 2 v3.2.1 (penyimpanan eksternal: " +
                    "Android/data/com.GacoGames.EC2/files/offline-saves)."
            )
            .setPositiveButton("OK", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Gerbang bersama aksi jurnal: file harus jurnal EC2,
     * Doc wajib terverifikasi, dan entri bundel harus ada.
     * Mengembalikan entri bundel atau null (sudah memberi
     * tahu pengguna alasannya).
     */
    private fun ec2JournalReadyEntry(): SaveEntry? {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return null
        }
        if (!file.isEc2Journal) {
            toast("File ini bukan jurnal offline EC2")
            return null
        }
        val doc = file.ec2JournalDoc
        if (doc == null || !doc.verified) {
            AlertDialog.Builder(this)
                .setTitle("Jurnal tidak terverifikasi")
                .setMessage(
                    "Struktur berkas ini dikenali sebagai jurnal " +
                        "offline EC2, tetapi verifikasi mandiri " +
                        "(checksum, Fingerprint, rakit ulang) gagal " +
                        "pada data ini. Demi keamanan file dibuka " +
                        "hanya-lihat dan edit jurnal dinonaktifkan."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return null
        }
        return ec2Entry(file, Ec2Journal.ENTRY_BUNDLE) ?: run {
            ec2JournalMissingDialog("bundel state Latest (EC2_CLOUD_ALL_DATA)")
            null
        }
    }

    /**
     * Emas & Ruby jurnal EC2 (Percobaan): dialog dua angka;
     * nilai ditulis Ec2Journal ke userData bundel Latest —
     * satu-satunya sumber dompet di lapis berkas. Ruby
     * berubah wajib lewat peringatan terkeras dulu.
     */
    private fun stageEc2JournalWallet() {
        val bundleE = ec2JournalReadyEntry() ?: return
        val wallet = Ec2Journal.wallet(ec2Text(bundleE)) ?: run {
            ec2JournalMissingDialog("field gold/ruby di bundel")
            return
        }
        val (curGold, curRuby) = wallet
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
        }
        val goldLabel = TextView(this).apply { text = "Emas (gold)" }
        val goldInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(curGold.toString())
            setSingleLine()
        }
        val rubyLabel = TextView(this).apply {
            text = "Ruby (PERCOBAAN — ada peringatan tambahan)"
        }
        val rubyInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(curRuby.toString())
            setSingleLine()
        }
        layout.addView(goldLabel)
        layout.addView(goldInput)
        layout.addView(rubyLabel)
        layout.addView(rubyInput)
        AlertDialog.Builder(this)
            .setTitle("Emas & Ruby EC2 — Jurnal Offline (Percobaan)")
            .setMessage(
                "Nilai ditahan dan tertulis saat Simpan File, ke " +
                    "bundel Latest jurnal offline — sumber yang " +
                    "benar-benar dimuat game. Gold tidak punya " +
                    "pasangan anti-tamper lokal; Ruby BERUBAH " +
                    "memicu peringatan tambahan sesudah ini."
            )
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan") { _, _ ->
                val g = goldInput.text.toString().toLongOrNull()
                val r = rubyInput.text.toString().toLongOrNull()
                if (g == null || r == null || g < 0 || r < 0) {
                    toast("Angka tidak valid — tidak ada yang ditahan")
                } else if (g == curGold && r == curRuby) {
                    toast("Tidak ada perubahan Emas/Ruby")
                } else if (r != curRuby) {
                    showEc2JournalRubyWarning(bundleE, g, r, curRuby)
                } else {
                    applyEc2JournalWallet(bundleE, g, r)
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /**
     * PERINGATAN TERKERAS Ruby (jurnal): sama seperti lapis
     * prefs — buku besar pristineRuby + pristineLedgerSequence
     * hanya ada di server PlayFab dan tidak bisa disamakan
     * dari editor; EC2_SUS di jurnal pun tidak disentuh editor.
     */
    private fun showEc2JournalRubyWarning(
        bundleE: SaveEntry, gold: Long, ruby: Long, curRuby: Long,
    ) {
        RichDialog.show(
            activity = this,
            title = "⚠ PERINGATAN KERAS — RUBY",
            message = "Ruby akan diubah dari $curRuby menjadi $ruby.\n\n" +
                "Ruby dijaga buku besar server (pristineRuby + " +
                "pristineLedgerSequence) yang TIDAK tersimpan di " +
                "file ini dan TIDAK bisa disamakan dari editor. " +
                "Saat game tersinkron ke PlayFab, ruby hasil edit " +
                "yang tidak cocok dengan catatan server bisa " +
                "DITIMPA, DITOLAK, atau menandai akun (status " +
                "sus/bonk memang ada di game ini).\n\n" +
                "Tidak ada cara lokal untuk membuat edit ini " +
                "terlihat sah. Lanjutkan hanya bila kamu menerima " +
                "risikonya.",
            negativeLabel = "Batal",
            positiveLabel = "Saya Terima Risikonya — Tahan",
            onPositive = { applyEc2JournalWallet(bundleE, gold, ruby) },
        )
    }

    private fun applyEc2JournalWallet(bundleE: SaveEntry, gold: Long, ruby: Long) {
        var t = ec2Text(bundleE)
        val g = Ec2Journal.setGold(t, gold) ?: run {
            toast("Gagal menahan Emas — struktur bundel tidak dikenal")
            return
        }
        t = g
        val r = Ec2Journal.setRuby(t, ruby) ?: run {
            toast("Gagal menahan Ruby — struktur bundel tidak dikenal")
            return
        }
        bundleE.editedText = r
        refreshList()
        toast("Emas & Ruby ditahan — tekan Simpan File untuk menulisnya")
    }

    /**
     * Stat Hero jurnal EC2 (Percobaan): pilih hero (bila
     * lebih dari satu), lalu dialog LEVEL/EXP/STR/INT/DEX/
     * AGI/VIT di heroesData bundel Latest. Damage adalah
     * TURUNAN atribut + equipment (tidak ada field damage
     * tersimpan).
     */
    private fun stageEc2JournalHeroStats() {
        val bundleE = ec2JournalReadyEntry() ?: return
        val summaries = Ec2Journal.heroSummaries(ec2Text(bundleE)) ?: run {
            ec2JournalMissingDialog("daftar heroes di bundel")
            return
        }
        if (summaries.size == 1) {
            showEc2JournalHeroForm(bundleE, 0)
        } else {
            AlertDialog.Builder(this)
                .setTitle("Pilih Hero")
                .setItems(summaries.toTypedArray()) { _, which ->
                    showEc2JournalHeroForm(bundleE, which)
                }
                .setNegativeButton("Batal", null)
                .show().also { UiStyle.styleDialogButtons(it) }
        }
    }

    private fun showEc2JournalHeroForm(bundleE: SaveEntry, index: Int) {
        val cur = Ec2Journal.heroStats(ec2Text(bundleE), index) ?: run {
            ec2JournalMissingDialog("stat hero ke-${index + 1}")
            return
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
        }
        val inputs = LinkedHashMap<String, EditText>()
        for (f in Ec2Data.HERO_FIELDS) {
            layout.addView(TextView(this).apply { text = f })
            val input = EditText(this).apply {
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText((cur[f] ?: 0L).toString())
                setSingleLine()
            }
            inputs[f] = input
            layout.addView(input)
        }
        val scroll = android.widget.ScrollView(this).apply { addView(layout) }
        AlertDialog.Builder(this)
            .setTitle("Stat Hero ${index + 1} — Jurnal (Percobaan)")
            .setMessage(
                "Damage diturunkan dari atribut ini + equipment yang " +
                    "dipakai (tidak ada field damage tersimpan). Nilai " +
                    "ditahan di bundel jurnal, tertulis saat Simpan File."
            )
            .setView(scroll)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Stat") { _, _ ->
                val stats = LinkedHashMap<String, Long>()
                var valid = true
                for ((f, input) in inputs) {
                    val v = input.text.toString().toLongOrNull()
                    if (v == null || v < 0 || (f == "LEVEL" && v < 1)) {
                        valid = false
                        break
                    }
                    stats[f] = v
                }
                if (!valid) {
                    toast("Ada stat tidak valid — tidak ada yang ditahan")
                } else {
                    val res = Ec2Journal.setHeroStats(ec2Text(bundleE), index, stats)
                    if (res == null) {
                        toast("Gagal menahan stat — struktur hero tidak dikenal")
                    } else {
                        bundleE.editedText = res
                        refreshList()
                        toast("Stat hero ditahan — tekan Simpan File untuk menulisnya")
                    }
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /**
     * Tambah Item jurnal EC2 (Percobaan): pemilih katalog
     * yang sama dengan lapis prefs (ec2_items.txt), tapi
     * instans ditulis ke array kategori di bundel Latest
     * jurnal. Item eksklusif wajib lewat dialog percobaan
     * dan dicatat ke userData.eventExclusiveItems juga.
     */
    private fun showEc2JournalAddItem() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isEc2Journal) {
            toast("File ini bukan jurnal offline EC2")
            return
        }
        ec2JournalReadyEntry() ?: return
        val catalog = ensureEc2Catalog() ?: run {
            toast("Katalog item EC2 gagal dimuat dari aset aplikasi")
            return
        }
        var shown: List<Ec2Data.ItemDef> = catalog
        val adapter = android.widget.ArrayAdapter(
            this, android.R.layout.simple_list_item_1,
            shown.map { ec2ItemLabel(it) }.toMutableList(),
        )
        val listView = ListView(this).apply {
            isFastScrollEnabled = true // push82: scrollbar cepat bisa ditarik
            this.adapter = adapter
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(430),
            )
        }
        val searchBox = EditText(this).apply {
            hint = "Cari item (nama / id / kategori)…"
            setSingleLine()
        }
        searchBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString()?.trim().orEmpty()
                shown = if (q.isEmpty()) catalog else catalog.filter {
                    it.name.contains(q, ignoreCase = true) ||
                        it.id.contains(q, ignoreCase = true) ||
                        it.category.contains(q, ignoreCase = true)
                }
                adapter.clear()
                adapter.addAll(shown.map { ec2ItemLabel(it) })
                adapter.notifyDataSetChanged()
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(searchBox)
            addView(listView)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Tambah Item EC2 — Jurnal (Percobaan)")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .create()
        // push96: dialog pemilih berisi kotak cari —
        // jangan hilang karena sentuhan luar.
        RichDialog.lock(dialog)
        listView.setOnItemClickListener { _, _, pos, _ ->
            val def = shown.getOrNull(pos) ?: return@setOnItemClickListener
            dialog.dismiss()
            showEc2JournalAddItemQty(file, def)
        }
        dialog.show()
        UiStyle.styleDialogButtons(dialog)
    }

    private fun showEc2JournalAddItemQty(file: SaveFile, def: Ec2Data.ItemDef) {
        val qtyInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText("1")
            setSingleLine()
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), 0)
            addView(
                TextView(this@MainActivity).apply {
                    text = if (def.category == "equipments") {
                        "Jumlah = banyaknya instans baru (maks " +
                            "${Ec2Data.MAX_NEW_INSTANCES} per aksi)"
                    } else {
                        "Jumlah = quantity (digabung bila item sudah ada)"
                    }
                },
            )
            addView(qtyInput)
        }
        AlertDialog.Builder(this)
            .setTitle("${def.name} (${def.id})")
            .setView(layout)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tahan Tambah") { _, _ ->
                val qty = qtyInput.text.toString().toIntOrNull()
                if (qty == null || qty <= 0 || qty > 99999) {
                    toast("Jumlah tidak valid — tidak ada yang ditahan")
                } else if (def.exclusive) {
                    showEc2JournalExclusiveWarning(file, def, qty)
                } else {
                    stageEc2JournalAddItem(file, def, qty)
                }
            }
            .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
    }

    /**
     * Dialog percobaan item eksklusif (jurnal): id dicatat
     * ke userData.eventExclusiveItems di bundel DAN
     * instansnya ditambahkan ke inventaris bundel.
     * Validasi ulang oleh server PlayFab mungkin — label
     * percobaan.
     */
    private fun showEc2JournalExclusiveWarning(
        file: SaveFile, def: Ec2Data.ItemDef, qty: Int,
    ) {
        RichDialog.show(
            activity = this,
            title = "Item Eksklusif — PERCOBAAN",
            message = "${def.name} (${def.id}) adalah item eksklusif event. " +
                "Id-nya akan dicatat ke eventExclusiveItems DAN " +
                "instans itemnya ditambahkan ke inventaris, di " +
                "bundel jurnal offline.\n\n" +
                "Kepemilikan item event bisa divalidasi ulang oleh " +
                "server PlayFab saat sinkron — item bisa hilang " +
                "atau akun ditandai. Risiko ditanggung pengguna.",
            negativeLabel = "Batal",
            positiveLabel = "Saya Terima Risikonya — Tahan",
            onPositive = { stageEc2JournalAddItem(file, def, qty) },
        )
    }

    private fun stageEc2JournalAddItem(file: SaveFile, def: Ec2Data.ItemDef, qty: Int) {
        val bundleE = ec2Entry(file, Ec2Journal.ENTRY_BUNDLE) ?: run {
            ec2JournalMissingDialog("bundel state Latest (EC2_CLOUD_ALL_DATA)")
            return
        }
        var t = ec2Text(bundleE)
        if (def.exclusive) {
            val res = Ec2Journal.addExclusiveId(t, def.id) ?: run {
                toast("Gagal mencatat item eksklusif — struktur bundel tidak dikenal")
                return
            }
            t = res
        }
        val res = Ec2Journal.addItem(t, def, qty) ?: run {
            toast("Gagal menahan item — struktur inventaris bundel tidak dikenal")
            return
        }
        bundleE.editedText = res
        refreshList()
        toast(
            "Item ditahan: ${def.name} x$qty — tekan Simpan File untuk menulisnya",
        )
    }

    /**
     * Pas Vu Maksimal (Percobaan) (v1.40.0): tahan
     * aksi yang menetapkan f3 (kerusakan) semua record
     * monster doc12 f96.52 ke 9999 saat Simpan File.
     * Dialog WAJIB jujur: ini hipotesis INDIKASI —
     * progres Pas Vu diduga diturunkan game dari
     * kerusakan monster vs ambang bintang record-nya
     * (1200 di save user); status pas pemain sendiri
     * (f149) hanya registrasi tanpa poin/premium, dan
     * premium Pas Vu TIDAK punya kandidat lokal
     * (transaksi server) — tidak dibuatkan tombol.
     */
    private fun stageVuPassMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (file.simCityVuPassMax) {
            toast("Pas Vu Maksimal sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        if (!doc.hasVuPassRecords) {
            AlertDialog.Builder(this)
                .setTitle("Belum ada progres Pas Vu lokal")
                .setMessage(
                    "Save ini tidak memuat record kerusakan monster (doc12 f96.52) — " +
                        "Pas Vu musim ini belum punya progres lokal yang bisa diatur " +
                        "dari save. Record itu lahir dari sesi perang monster; mainkan " +
                        "dulu perang yang memuat monster, lalu buka ulang save-nya."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        RichDialog.show(
            activity = this,
            title = "Pas Vu Maksimal (Percobaan)?",
            message = "PERCOBAAN — belum terbukti. Progres Pas Vu diduga diturunkan game " +
                "dari kerusakan monster (doc12 f96.52); tombol ini menetapkan " +
                "kerusakan semua record monster ke 9999 saat Simpan File. " +
                "Sesudah menyimpan, buka layar Pas Vu di game dan periksa apakah " +
                "bilah progresnya bergerak — bila tidak berubah, hipotesisnya " +
                "gugur dan nilai ini tidak berpengaruh apa-apa.\n\n" +
                "Premium Pas Vu tidak bisa dibuka dari save (tidak ada kandidat " +
                "lokal — itu transaksi server).",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Percobaan",
            onPositive = {
                SaveStore.file = withSimCityActions(file, vuPassMax = true)
                refreshList()
                toast("Pas Vu Maksimal (percobaan) ditahan — tekan Simpan File untuk menulisnya")
            },
        )
    }

    /**
     * Tag FraudUser → NonFraudUser (Percobaan)
     * (v1.52.0, perintah Kas 2 Des 19:03 WIB): tahan
     * aksi yang menulis ulang daun tag segmentasi
     * doc15 f33 "FraudUser" menjadi "NonFraudUser"
     * saat Simpan File. Tag itu cache klasifikasi
     * yang diberikan SERVER (audit cheat-server
     * 2 Des 2026: akun Kas berstatus FraudUser sejak
     * save6) — tombol ini PERCOBAAN kosmetik lokal,
     * BUKAN penghapus flag: dialog terkuat tampil
     * di sini dan sekali lagi saat Simpan (lihat
     * [confirmTagThenSave]). Fail-closed: tag tidak
     * ditemukan tepat satu daun -> tidak ada yang
     * ditahan, dialog penjelasan tampil.
     */
    private fun stageTagRewrite() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (file.simCityTagRewrite) {
            toast("Tag FraudUser → NonFraudUser sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        if (!SimCitySave.hasFraudTag(doc)) {
            AlertDialog.Builder(this)
                .setTitle("Tag FraudUser tidak ditemukan")
                .setMessage(
                    "Save ini tidak memuat daun tag \"FraudUser\" (doc15 f33) " +
                        "yang bisa ditulis ulang — kemungkinan akun ini belum " +
                        "ditandai FraudUser oleh server, atau tag-nya sudah " +
                        "\"NonFraudUser\". Tidak ada yang ditahan dan tidak " +
                        "ada yang akan ditulis."
                )
                .setPositiveButton("OK", null)
                .show().also { UiStyle.styleDialogButtons(it) }
            return
        }
        RichDialog.show(
            activity = this,
            title = "⚠ PERCOBAAN — Tulis Ulang Tag FraudUser?",
            message = "PERINGATAN TERKUAT — baca sampai habis.\n\n" +
                "Tag \"FraudUser\" di save ini adalah CACHE klasifikasi " +
                "yang DIBERIKAN SERVER SimCity (dari audit 2 Des 2026: " +
                "akunmu berstatus FraudUser di server sejak 1 Des). " +
                "Tombol ini hanya mengganti tulisan tag di berkas lokal " +
                "menjadi \"NonFraudUser\" saat Simpan File.\n\n" +
                "Ini KOSMETIK LOKAL, BUKAN penghapus flag:\n" +
                "• Server kemungkinan besar MENIMPA tag ini lagi saat " +
                "save disinkronkan.\n" +
                "• Dokumen yang diubah bisa TIDAK COCOK dengan profil " +
                "yang disimpan server.\n" +
                "• Status FraudUser di server TIDAK berubah — batasan " +
                "apa pun yang berasal dari status itu TIDAK akan " +
                "terangkat oleh tombol ini.\n\n" +
                "Satu-satunya jalan terbukti membalik status ini adalah " +
                "banding ke CS EA (\"Non-cheater by CS\"). Risiko " +
                "sepenuhnya ditanggung pengguna. Sangat disarankan " +
                "membackup file 0.pb asli dulu (tombol Cadangan Kota).",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Percobaan",
            onPositive = {
                SaveStore.file = withSimCityActions(file, tagRewrite = true)
                refreshList()
                toast("Penulisan ulang tag (percobaan) ditahan — tekan Simpan File untuk menulisnya")
            },
        )
    }

    /**
     * Semua Jalan Maksimal (v1.40.0): tahan aksi yang
     * menaikkan semua segmen jalan biasa (keluarga
     * Road1..Road6) di grup kota f10 + region f40 ke
     * Road7 saat Simpan File; keluarga tol/pintu masuk
     * tidak diubah. Dialog risiko WAJIB: Road7 resmi
     * terbuka di level akun 37.
     */
    private fun stageAllRoadsMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (file.simCityAllRoadsMax) {
            toast("Semua Jalan Maksimal sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        if (doc.roadUpgradeable == 0) {
            toast("Tidak ada segmen jalan biasa yang bisa dinaikkan di kota ini")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Naikkan semua jalan ke Road7?",
            message = "${doc.roadUpgradeable} segmen jalan biasa (Road1–Road6) di Ibu Kota " +
                "dan Region akan dinaikkan ke Road7 (tingkat tertinggi) saat " +
                "Simpan File. Jalan tol dan segmen pintu masuk TIDAK diubah.\n\n" +
                "RISIKO: Road7 resmi terbuka di level akun 37 (level akunmu " +
                "${doc.level}) — game bisa menurunkannya lagi saat memuat kota " +
                "atau sinkron ke server. Risiko ditanggung pengguna.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Naikkan",
            onPositive = {
                SaveStore.file = withSimCityActions(file, allRoadsMax = true)
                refreshList()
                toast("Semua Jalan Maksimal ditahan — tekan Simpan File untuk menulisnya")
            },
        )
    }

    /** Folder cadangan kota sekali sentuh (v1.40.0) di penyimpanan khusus aplikasi. */
    private fun cityBackupDir(): File {
        val dir = File(getExternalFilesDir(null), "cadangan-simcity")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    /**
     * Cadangkan / Pulihkan Kota (v1.40.0): dialog daftar
     * — "Cadangkan kota sekarang" menyimpan salinan
     * 0.pb yang SEDANG berlaku di disk (dibaca ulang
     * dari sumbernya, bukan dari memori editor) +
     * appdata.i3d dari folder yang sama bila terjangkau
     * (kunci segel diturunkan darinya — pasangan harus
     * cocok) ke folder cadangan bertanda waktu; tiap
     * cadangan lama bisa diketuk untuk dipulihkan.
     * Pola akses mengikuti jalur buka/simpan yang ada
     * (root via RootHelper / SAF via URI dokumen +
     * siblingDocumentUri).
     */
    private fun showCityBackupDialog() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (!file.isSimCity) {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        val dir = cityBackupDir()
        val backups = (dir.listFiles { f ->
            f.name.startsWith("kota-") && f.name.endsWith("-0.pb")
        } ?: emptyArray()).sortedByDescending { it.name }
        val labels = ArrayList<CharSequence>()
        labels.add("＋ Cadangkan kota sekarang")
        for (b in backups) {
            val stamp = b.name.removePrefix("kota-").removeSuffix("-0.pb")
            val hasI3d = File(dir, "kota-$stamp-appdata.i3d").exists()
            labels.add(
                "Pulihkan cadangan $stamp (${b.length()} byte" +
                    (if (hasI3d) ", + appdata.i3d" else "") + ")"
            )
        }
        AlertDialog.Builder(this)
            .setTitle("Cadangan Kota SimCity")
            .setItems(labels.toTypedArray()) { _, which ->
                if (which == 0) doCityBackup() else confirmCityRestore(backups[which - 1])
            }
            .setNegativeButton("Batal", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /** Byte 0.pb yang sedang berlaku di disk, dibaca ulang dari sumber buka (root/SAF). */
    private fun readCurrentCityBytes(): ByteArray? {
        val rp = SaveStore.rootPath
        if (rp != null) return RootHelper.readBytes(rp)
        val uri = documentUri ?: return null
        return try {
            contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            null
        }
    }

    /** Byte appdata.i3d dari folder yang sama dengan file kota (root/SAF); null bila tak terjangkau. */
    private fun readSiblingI3dBytes(): ByteArray? {
        val rp = SaveStore.rootPath
        if (rp != null) {
            val parent = File(rp).parent ?: return null
            return RootHelper.readBytes("$parent/appdata.i3d")
        }
        val uri = documentUri ?: return null
        val sib = siblingDocumentUri(uri, "appdata.i3d") ?: return null
        return try {
            contentResolver.openInputStream(sib)?.use { it.readBytes() }
        } catch (e: Exception) {
            null
        }
    }

    /** Tulis salinan kota saat ini ke folder cadangan (thread latar — akses root lambat). */
    private fun doCityBackup() {
        toast("Membuat cadangan kota…")
        Thread {
            val bytes = readCurrentCityBytes()
            val i3d = if (bytes != null) readSiblingI3dBytes() else null
            val msg = if (bytes == null) {
                "Cadangan gagal — file kota saat ini tidak bisa dibaca ulang dari sumbernya"
            } else {
                try {
                    val dir = cityBackupDir()
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                    File(dir, "kota-$stamp-0.pb").writeBytes(bytes)
                    if (i3d != null) {
                        File(dir, "kota-$stamp-appdata.i3d").writeBytes(i3d)
                    }
                    "Kota dicadangkan ($stamp)" +
                        if (i3d != null) {
                            " + appdata.i3d"
                        } else {
                            " — appdata.i3d tidak terjangkau dari folder yang sama, hanya 0.pb"
                        }
                } catch (e: Exception) {
                    "Cadangan gagal: ${e.message}"
                }
            }
            runOnUiThread { toast(msg) }
        }.start()
    }

    /** Konfirmasi pulihkan: file kota saat ini ditimpa cadangan terpilih. */
    private fun confirmCityRestore(backup: File) {
        RichDialog.show(
            activity = this,
            title = "Pulihkan cadangan kota?",
            message = "File 0.pb kota saat ini akan DITIMPA dengan ${backup.name}. " +
                "appdata.i3d pendamping cadangan (bila ada) ikut dipulihkan — " +
                "kunci segel save diturunkan darinya, jadi pasangannya harus " +
                "cocok.\n\nPerubahan tertahan yang belum disimpan akan hilang. " +
                "Lanjutkan?",
            negativeLabel = "Batal",
            positiveLabel = "Pulihkan",
            onPositive = { doCityRestore(backup) },
        )
    }

    /**
     * Pulihkan cadangan: tulis byte cadangan kembali ke
     * tujuan file kota (root/SAF), tulis appdata.i3d
     * pendampingnya bila ada (best-effort — kegagalannya
     * dilaporkan, bukan ditelan), lalu buka ulang file
     * hasil pulih lewat jalur buka biasa (segel
     * diturunkan ulang dari appdata.i3d yang berlaku).
     */
    private fun doCityRestore(backup: File) {
        val rp = SaveStore.rootPath
        val uri = documentUri
        if (rp == null && uri == null) {
            toast("Buka file dulu")
            return
        }
        toast("Memulihkan cadangan kota…")
        Thread {
            var msg = ""
            var restored: ByteArray? = null
            try {
                val bytes = backup.readBytes()
                val ok = if (rp != null) {
                    RootHelper.writeBytes(rp, bytes, cacheDir)
                } else {
                    contentResolver.openOutputStream(uri!!, "wt")?.use { it.write(bytes) }
                    true
                }
                if (!ok) {
                    msg = "Pulihkan gagal — file kota tidak bisa ditulis"
                } else {
                    var i3dMsg = ""
                    val i3dFile = File(
                        backup.parentFile,
                        backup.name.removeSuffix("-0.pb") + "-appdata.i3d",
                    )
                    if (i3dFile.exists()) {
                        val ib = i3dFile.readBytes()
                        val iok = try {
                            if (rp != null) {
                                RootHelper.writeBytes(
                                    File(rp).parent + "/appdata.i3d", ib, cacheDir
                                )
                            } else {
                                val sib = siblingDocumentUri(uri!!, "appdata.i3d")
                                if (sib == null) {
                                    false
                                } else {
                                    contentResolver.openOutputStream(sib, "wt")
                                        ?.use { it.write(ib) }
                                    true
                                }
                            }
                        } catch (e: Exception) {
                            false
                        }
                        i3dMsg = if (iok) {
                            " + appdata.i3d ikut dipulihkan"
                        } else {
                            " — PERINGATAN: appdata.i3d cadangan tidak bisa ditulis; " +
                                "segel save hasil pulih mungkin tidak cocok"
                        }
                    }
                    restored = bytes
                    msg = "Kota dipulihkan dari ${backup.name}$i3dMsg"
                }
            } catch (e: Exception) {
                msg = "Pulihkan gagal: ${e.message}"
            }
            val rb = restored
            runOnUiThread {
                if (rb != null) {
                    openSaveBytes(rb, SaveStore.documentName, if (rp != null) null else uri)
                }
                toast(msg)
            }
        }.start()
    }

    /**
     * Buka Pas Wali Kota (v1.37.0): tahan poin pas
     * 99.999 + kandidat premium f137.f7 = 2 saat
     * Simpan File. Dialog WAJIB jujur: premium
     * berstatus percobaan — pembelian premium adalah
     * transaksi server dan bisa ditimpa sinkronisasi;
     * poin pas sendiri adalah penghitung lokal.
     */
    private fun stageMayorPassOpen() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (doc.mayorPassSpan == null) {
            toast("Penghitung Poin Pas Wali Kota tidak ditemukan di file ini — aksi tidak tersedia")
            return
        }
        if (file.simCityMayorPassOpen) {
            toast("Buka Pas Wali Kota sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Buka Pas Wali Kota?",
            message = "Poin Pas Wali Kota ${doc.mayorPassPoints} → " +
                "${SimCitySave.MAYOR_PASS_POINTS_OPEN}, dan jalur premium " +
                "akan dicoba dibuka. JUJUR: bagian premium ini PERCOBAAN " +
                "— premium aslinya transaksi server, jadi game bisa " +
                "menimpanya saat sinkronisasi dan hadiah premium bisa " +
                "tetap terkunci; poin pas-nya sendiri tersimpan lokal. " +
                "Aksi ini baru tertulis sesudah kamu menekan Simpan File.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Buka Pas",
            onPositive = {
                SaveStore.file = withSimCityActions(file, mayorPassOpen = true)
                refreshList()
                toast("Buka Pas Wali Kota ditahan — tekan Simpan File untuk menulisnya")
            },
        )
    }

    /**
     * Gudang Omega maksimal (v1.38.0): tahan aksi
     * menaikkan tier entitas Future_Storage ke L47
     * (kapasitas turunan 245) + 10 item Omega tepat
     * 999 saat Simpan File — pola Gudang Material
     * L97. Angka kapasitas doc12 f77 TIDAK ditulis
     * (keluaran turunan tier, seperti f225 Material).
     * Bangunan belum ada -> item Omega tetap disuntik
     * dan dialog menjelaskan bangunannya belum ada
     * (permintaan Kas: item jalan terus). Sudah L47
     * -> tombolnya terkunci di refreshList.
     */
    private fun stageOmegaStorageMax() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        val tierHash = doc.futureStorageHash
        if (tierHash == SimCitySave.FUTURE_STORAGE_MAX_HASH) {
            toast("Gudang Omega sudah tier maksimal (L47)")
            return
        }
        if (tierHash == null) {
            if (file.simCityOmegaItems999) {
                toast("Item Omega sudah ditahan — tekan Simpan File untuk menulisnya")
                return
            }
            RichDialog.show(
                activity = this,
                title = "Gudang Omega belum dibangun",
                message = "Bangunan Future Storage (Gudang Omega) belum ada di kota " +
                    "file ini, jadi tier-nya tidak bisa dinaikkan dan " +
                    "kapasitasnya belum bisa dimaksimalkan. TAPI 10 item " +
                    "Omega tetap disuntik tepat 999 sekarang — stoknya " +
                    "tersimpan di storage biasa dan siap dipakai begitu " +
                    "bangunannya berdiri. Bangun dulu Gudang Omega di " +
                    "dalam game bila ingin kapasitas 245-nya juga.",
                negativeLabel = "Batal",
                positiveLabel = "Tahan Item Omega",
                onPositive = {
                    SaveStore.file = withSimCityActions(file, omegaItems999 = true)
                    refreshList()
                    toast("Item Omega 999 ditahan — tekan Simpan File untuk menulisnya")
                },
            )
            return
        }
        if (file.simCityOmegaStorageMax) {
            toast("Gudang Omega maksimal sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        val tierName = SimCitySave.knownId(tierHash) ?: "tier saat ini"
        RichDialog.show(
            activity = this,
            title = "Gudang Omega maksimal?",
            message = "Bangunan Gudang Omega ($tierName) akan dinaikkan ke tier " +
                "L47 — kapasitas Gudang Omega menjadi 245 (maksimum " +
                "menurut definisi game: basis 10 + 5 per tier). " +
                "Kapasitasnya turunan dari tier bangunan, jadi yang " +
                "diubah adalah bangunannya, bukan angka kapasitas. " +
                "10 item Omega juga di-set tepat 999. Aksi ini baru " +
                "tertulis sesudah kamu menekan Simpan File.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Tier + Item",
            onPositive = {
                SaveStore.file = withSimCityActions(
                    file, omegaStorageMax = true, omegaItems999 = true
                )
                refreshList()
                toast("Gudang Omega maksimal ditahan — tekan Simpan File untuk menulisnya")
            },
        )
    }

    /**
     * Editor token musiman generik (v1.38.0): dialog
     * mendaftar SEMUA record penghitung bernama doc12
     * f101 di save yang terbuka (nama + nilai tertahan
     * sekarang + batas atas bila ada) dan mengedit
     * nilainya lewat entri yang sesuai — Token Cahaya
     * dan Poin Pas Wali Kota diarahkan ke entri
     * khususnya masing-masing (bukan dobel), record
     * lain ke entri "scCounter/<id>"-nya. Record baru
     * musim depan otomatis tampil di sini.
     */
    private fun showCounterEditor() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        val counters = doc.namedCounters
        if (counters.isEmpty()) {
            toast("Tidak ada penghitung musiman (doc12 f101) di file ini")
            return
        }
        fun entryKey(c: SimCitySave.NamedCounter): String = when {
            c.span == doc.lightTokensSpan -> "scLightTokens"
            c.span == doc.mayorPassSpan -> "scMayorPassPoints"
            else -> "scCounter/${c.id}"
        }
        fun displayName(c: SimCitySave.NamedCounter): String = when {
            c.span == doc.lightTokensSpan -> "Token Cahaya"
            c.span == doc.mayorPassSpan -> "Poin Pas Wali Kota"
            else -> c.id
        }
        fun stagedValue(c: SimCitySave.NamedCounter): String {
            val e = file.entries.firstOrNull { it.key == entryKey(c) }
            return (e?.editedText ?: e?.rawValue)?.trim() ?: c.value.toString()
        }
        val labels = counters.map { c ->
            displayName(c) + " — " + stagedValue(c) +
                (if (c.cap > 0) " (batas ${c.cap})" else "")
        }
        AlertDialog.Builder(this)
            .setTitle("Token Musiman (penghitung f101)")
            .setItems(labels.toTypedArray<CharSequence>()) { _, which ->
                val c = counters[which]
                val key = entryKey(c)
                val entry = file.entries.firstOrNull { it.key == key }
                if (entry == null) {
                    toast("Entri $key tidak ditemukan")
                    return@setItems
                }
                val box = EditText(this).apply {
                    setText((entry.editedText ?: entry.rawValue).trim())
                    inputType = android.text.InputType.TYPE_CLASS_NUMBER
                    setSingleLine()
                }
                AlertDialog.Builder(this)
                    .setTitle(displayName(c))
                    .setMessage(
                        "Nilai sekarang ${c.value} di file" +
                            (if (c.cap > 0) "; batas atas penghitung ini ${c.cap}" else "") +
                            ". Nilai baru DITAHAN sebagai edit entri — tertulis " +
                            "sesudah kamu menekan Simpan File."
                    )
                    .setView(box)
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Tahan") { _, _ ->
                        val v = box.text.toString().trim().toLongOrNull()
                        if (v == null || v < 0) {
                            toast("Nilai harus angka 0 atau lebih")
                        } else {
                            entry.editedText = v.toString()
                            refreshList()
                            toast("${displayName(c)} ditahan ke $v — tekan Simpan File untuk menulisnya")
                        }
                    }
                    .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
            }
            .setNegativeButton("Tutup", null)
            .showFastScroll()
    }

    /** Satu spesifikasi templat SimCity (v1.37.0): editan entri + aksi paket tertahan. */
    private class ScTemplate(
        val name: String,
        val summary: String,
        /** Nilai entri yang selalu ada (dompet + Tiket Emas). */
        val entryValues: Map<String, Long> = emptyMap(),
        /** Nilai entri opsional — diterapkan hanya bila entrinya memang ada di file. */
        val optionalEntryValues: Map<String, Long> = emptyMap(),
        /** Nilai item storage menurut hash djb2-nya. */
        val itemValues: Map<Long, Long> = emptyMap(),
        val injectAllItems: Boolean = false,
        val rareBuildings: Boolean = false,
        val cityStorageCapacity: Long? = null,
        val materialStorageMax: Boolean = false,
        val vuTowerMax: Boolean = false,
        val vuItems: Boolean = false,
        val warCardsMax: Boolean = false,
        val openAllAreas: Boolean = false,
        /** Item Omega 999 (v1.38.0) — juga tercermin di itemValues Sultan. */
        val omegaItems: Boolean = false,
        /**
         * Gudang Omega L47 (v1.38.0) — diterapkan
         * applyTemplate HANYA bila entitas Future_Storage
         * ada di file (tanpa bangunan, jalur tier akan
         * gagal simpan; itemnya tetap jalan).
         */
        val omegaStorageMax: Boolean = false,
    )

    /**
     * Empat templat SimCity (permintaan Kas 2 Des
     * 09:45 WIB). Templat TIDAK menyentuh level akun
     * dan TIDAK menyentuh f5 secara bernama — "Kunci
     * Emas"/"Dompet ke-3" di Sultan Penuh adalah entri
     * generik yang sudah ada (scGoldenKeys).
     */
    private fun scTemplates(): List<ScTemplate> {
        val warItems999 = mapOf(
            1560176023L to 999L, 3047857666L to 999L, 471968558L to 999L,
            253271711L to 999L, 860715237L to 999L, 3377978391L to 999L,
            2754224665L to 999L, 352219700L to 999L, 2332140058L to 999L,
            226338627L to 999L, 2090081903L to 999L, 2687486542L to 999L,
        )
        val vuItems999 = SimCitySave.VU_ITEM_HASHES.associateWith { 999L }
        val deeds5000 = mapOf(
            2180368167L to 5000L, 279127706L to 5000L, 1391679201L to 5000L,
            2638346726L to 5000L, 3779764622L to 5000L, 2698597635L to 5000L,
            1200548980L to 5000L, 3546627867L to 5000L, 3608413146L to 5000L,
        )
        return listOf(
            ScTemplate(
                name = "Sesuai Spesifikasi",
                summary = "SimCash 50.000, Simoleons 20 jt, Kunci Emas/Platinum/Tiket Emas 5.000, " +
                    "token kecepatan + akta ekspansi 5.000, item perang takaran spesifikasi, " +
                    "kartu perang 5, Maxis Manor 50, Gudang Kota 1.000, Material L97, " +
                    "Menara Vu maksimal, semua area terbuka",
                entryValues = mapOf(
                    "scSimCash" to 50000L,
                    "scSimoleons" to 20000000L,
                    "scGoldenKeys" to 5000L,
                    "scPlatinumKeys" to 5000L,
                    "scGoldenTickets" to 5000L,
                ),
                itemValues = mapOf(
                    736168197L to 5000L, // Token_Turtle
                    4177295340L to 5000L, // Token_Llama
                    1813887575L to 5000L, // Token_Cheetah
                    1560176023L to 100L, // Binoculars
                    860715237L to 200L, // FireHydrant
                    253271711L to 200L, // Anvil
                    226338627L to 25L, // MedKit
                    3377978391L to 125L, // Gasoline
                    352219700L to 75L, // Pliers
                    2332140058L to 100L, // Propeller
                    2754224665L to 100L, // MegaPhone
                    925375395L to 50L, // Maxis_Manor
                ) + deeds5000,
                cityStorageCapacity = 1000L,
                materialStorageMax = true,
                vuTowerMax = true,
                warCardsMax = true,
                openAllAreas = true,
            ),
            ScTemplate(
                name = "Sultan Penuh",
                summary = "Semua mata uang 999.999.999 (termasuk Neo Simoleons), suntik " +
                    "semua item 999, bangunan langka 99, Gudang Kota 999.999, Material " +
                    "L97, Gudang Omega L47 + item Omega 999, Menara Vu maksimal " +
                    "+ item Vu 999, semua area terbuka",
                entryValues = mapOf(
                    "scSimoleons" to 999999999L,
                    "scSimCash" to 999999999L,
                    "scGoldenKeys" to 999999999L,
                    "scPlatinumKeys" to 999999999L,
                    "scGoldenTickets" to 999999999L,
                    "scNeoSimoleons" to 999999999L,
                ),
                optionalEntryValues = mapOf(
                    "scLightTokens" to 999999999L,
                ),
                itemValues = SimCitySave.OMEGA_ITEM_HASHES.associateWith { 999L },
                injectAllItems = true,
                rareBuildings = true,
                cityStorageCapacity = 999999L,
                materialStorageMax = true,
                vuTowerMax = true,
                vuItems = true,
                openAllAreas = true,
                omegaItems = true,
                omegaStorageMax = true,
            ),
            ScTemplate(
                name = "Perang Klub",
                summary = "Lima kartu perang = 5, 12 item perang = 999, 11 item Vu = 999",
                itemValues = warItems999 + vuItems999,
                warCardsMax = true,
            ),
            ScTemplate(
                name = "Pembangun Kota",
                summary = "Bangunan langka 99, Maxis Manor 50, semua area terbuka, " +
                    "Gudang Kota 999.999, Material L97",
                itemValues = mapOf(925375395L to 50L), // Maxis_Manor
                rareBuildings = true,
                cityStorageCapacity = 999999L,
                materialStorageMax = true,
                openAllAreas = true,
            ),
        )
    }

    /** Pemilih templat SimCity: pilih -> ringkasan jujur -> tahan semua editannya. */
    private fun showTemplateChooser() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (file.simCityDoc == null) {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        val templates = scTemplates()
        AlertDialog.Builder(this)
            .setTitle("Templat SimCity")
            .setItems(templates.map { it.name }.toTypedArray<CharSequence>()) { _, which ->
                val tpl = templates[which]
                AlertDialog.Builder(this)
                    .setTitle("Terapkan templat “${tpl.name}”?")
                    .setMessage(
                        tpl.summary + ". Semua editan DITAHAN seperti edit " +
                            "biasa — baru tertulis sesudah kamu menekan Simpan " +
                            "File, dan masih bisa dibatalkan dengan membuka " +
                            "ulang file. Templat tidak menyentuh level akun."
                    )
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Tahan Templat") { _, _ ->
                        applyTemplate(tpl)
                    }
                    .show().also { UiStyle.styleDialogButtons(it) }
            }
            .setNegativeButton("Batal", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Terapkan satu templat: nilai entri ditulis sebagai
     * edit tertahan (editedText) pada salinan entri —
     * entri item yang belum ada dibuat di akhir daftar
     * (pola pemilih item); aksi paket digabung ke flag
     * tertahan yang sudah ada. Entri opsional yang tidak
     * ada di file dilewati (tidak diciptakan).
     */
    private fun applyTemplate(tpl: ScTemplate) {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        if (file.simCityDoc == null) {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        val newEntries = ArrayList(file.entries)
        fun stageEntry(key: String, value: Long, createNote: String?) {
            val idx = newEntries.indexOfFirst { it.key == key }
            if (idx >= 0) {
                newEntries[idx].editedText = value.toString()
            } else if (createNote != null) {
                newEntries.add(
                    SaveEntry(
                        key, value.toString(), EntryStatus.OK,
                        editedText = value.toString(),
                        note = createNote,
                    )
                )
            }
        }
        for ((key, value) in tpl.entryValues) stageEntry(key, value, null)
        for ((key, value) in tpl.optionalEntryValues) {
            if (newEntries.any { it.key == key }) stageEntry(key, value, null)
        }
        for ((hash, value) in tpl.itemValues) {
            val id = SimCitySave.knownId(hash)
            val key = if (id != null) "scItem/$id" else "scItem/#$hash"
            stageEntry(key, value, "Stok storage SimCity — ditetapkan templat “${tpl.name}”")
        }
        val staged = SaveFile(
            file.fileName, file.keyName, newEntries, file.isJsonObject,
            simCityDoc = file.simCityDoc,
            simCityLayoutMoves = file.simCityLayoutMoves,
            simCityInjectAllItems = file.simCityInjectAllItems || tpl.injectAllItems,
            simCityOpenAllAreas = file.simCityOpenAllAreas || tpl.openAllAreas,
            simCityLayoutMovesUnvalidated = file.simCityLayoutMovesUnvalidated,
            simCityCityStorageCapacity =
                tpl.cityStorageCapacity ?: file.simCityCityStorageCapacity,
            simCityRareBuildings = file.simCityRareBuildings || tpl.rareBuildings,
            simCityMaterialStorageMax =
                file.simCityMaterialStorageMax || tpl.materialStorageMax,
            simCityVuTowerMax = file.simCityVuTowerMax || tpl.vuTowerMax,
            simCityWarCardsMax = file.simCityWarCardsMax || tpl.warCardsMax,
            simCityMayorPassOpen = file.simCityMayorPassOpen,
            simCityVuItems999 = file.simCityVuItems999 || tpl.vuItems,
            simCityRegionLayoutMoves = file.simCityRegionLayoutMoves,
            simCityRegionLayoutMovesUnvalidated = file.simCityRegionLayoutMovesUnvalidated,
            // Omega L47 templat hanya ditahan bila
            // bangunannya ADA (tanpa entitas, jalur tier
            // di build akan menolak simpan) — item Omega
            // 999-nya tetap ditahan lewat omegaItems.
            simCityOmegaStorageMax = file.simCityOmegaStorageMax ||
                (tpl.omegaStorageMax && file.simCityDoc?.futureStorageHash != null),
            simCityOmegaItems999 = file.simCityOmegaItems999 || tpl.omegaItems,
            simCityWarEnergyFull = file.simCityWarEnergyFull,
            simCityVuPassMax = file.simCityVuPassMax,
            simCityAllRoadsMax = file.simCityAllRoadsMax,
            simCityRoadMoves = file.simCityRoadMoves,
            simCityRegionRoadMoves = file.simCityRegionRoadMoves,
            simCityLayoutAdds = file.simCityLayoutAdds,
            simCityRegionLayoutAdds = file.simCityRegionLayoutAdds,
            hcr2Doc = file.hcr2Doc,
            orangSusahDoc = file.orangSusahDoc,
            orangSusahOps = file.orangSusahOps,
            pvz2Doc = file.pvz2Doc,
            pvz2Ops = file.pvz2Ops,
            pvz2CdnDoc = file.pvz2CdnDoc,
            pvz2CdnOps = file.pvz2CdnOps,
        )
        SaveStore.file = staged
        refreshList()
        toast("Templat “${tpl.name}” ditahan — tekan Simpan File untuk menulisnya")
    }

    /**
     * Buka semua area ekspansi (v1.35.0): tahan aksi
     * yang mengganti grup area doc13 f10/f11 dengan
     * himpunan lengkap 1..132 saat Simpan File.
     * Aturan Kas: bila daftar area sudah lengkap,
     * tombol NONAKTIF bertuliskan status (lihat
     * refreshList) dan aksi tidak menulis apa pun;
     * impor tata letak tidak pernah menulis area.
     */
    private fun stageOpenAllAreas() {
        val file = SaveStore.file ?: run {
            toast("Buka file dulu")
            return
        }
        val doc = file.simCityDoc ?: run {
            toast("File ini bukan save utama SimCity (0.pb)")
            return
        }
        if (!doc.hasAreaGroup) {
            toast("Grup area ekspansi tidak ditemukan di file ini — aksi tidak tersedia")
            return
        }
        if (SimCitySave.areasComplete(doc.openAreas)) {
            toast("Semua area sudah terbuka — tidak ada yang ditulis")
            return
        }
        if (file.simCityOpenAllAreas) {
            toast("Buka semua area sudah ditahan — tekan Simpan File untuk menulisnya")
            return
        }
        RichDialog.show(
            activity = this,
            title = "Buka semua area ekspansi?",
            message = "Area terbuka sekarang ${doc.openAreas.size} dari " +
                "${SimCitySave.ALL_AREA_IDS.size}. Semua area (id 1–132) akan " +
                "dibuka sekaligus. Tanah yang baru terbuka masih kosong — " +
                "bangunan dan jalan tetap urusan Editor Tata Letak Kota. " +
                "Penerimaan di dalam game belum teruji. Aksi ini baru " +
                "tertulis sesudah kamu menekan Simpan File, dan sesudah " +
                "tertulis tombol ini terkunci sendiri karena daftar area " +
                "sudah lengkap.",
            negativeLabel = "Batal",
            positiveLabel = "Tahan Buka Area",
            onPositive = {
                SaveStore.file = withSimCityActions(file, openAllAreas = true)
                refreshList()
                toast("Buka semua area ditahan — tekan Simpan File untuk menulisnya")
            },
        )
    }

    /** Tampilkan daftar kesalahan validasi tata letak (Bahasa Indonesia). */
    private fun showLayoutErrors(errors: List<String>) {
        AlertDialog.Builder(this)
            .setTitle("Tata letak ditolak")
            .setMessage(
                errors.take(12).joinToString("\n") { "• $it" } +
                    if (errors.size > 12) "\n• … dan ${errors.size - 12} kesalahan lain" else ""
            )
            .setPositiveButton("OK", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /**
     * Ringkasan hasil impor toleran (v1.34.0): berapa
     * bangunan dipindah, berapa dilewati + alasannya
     * diringkas, berapa dibiarkan. [staged] = false berarti
     * impor GAGAL (tidak ada satu pun bangunan dari berkas
     * yang bisa dipindah) — ditampilkan sebagai kesalahan
     * dan tidak ada moves yang ditahan.
     */
    private fun showLayoutImportResult(
        res: SimCityLayout.LayoutImport,
        staged: Boolean,
    ) {
        fun idList(items: List<Pair<Long, String>>, cap: Int): String {
            val head = items.take(cap).joinToString(", ") { "id${it.first} (${it.second})" }
            return if (items.size > cap) {
                "$head, … dan ${items.size - cap} lain"
            } else {
                head
            }
        }
        val lines = ArrayList<String>()
        if (staged) {
            lines.add("• ${res.movedCount} bangunan dipindah sesuai berkas")
            if (res.roadMovedCount > 0) {
                lines.add("• ${res.roadMovedCount} segmen jalan dipindah sesuai berkas (format v2)")
            }
        } else {
            lines.add(
                "• Tidak ada bangunan dari berkas ini yang bisa dipindah — " +
                    "tidak ada perubahan yang ditahan"
            )
        }
        for (s in res.roadSkipped.take(6)) {
            lines.add("• Jalan dilewati — $s")
        }
        if (res.roadSkipped.size > 6) {
            lines.add("• … dan ${res.roadSkipped.size - 6} segmen jalan lain dilewati")
        }
        if (res.missingInSave.isNotEmpty()) {
            lines.add(
                "• ${res.missingInSave.size} bangunan di berkas sudah tidak ada " +
                    "di save — dilewati: ${idList(res.missingInSave, 6)}"
            )
        }
        if (res.typeMismatch.isNotEmpty()) {
            lines.add(
                "• ${res.typeMismatch.size} bangunan tipenya berbeda dengan " +
                    "save — dilewati: ${idList(res.typeMismatch, 6)}"
            )
        }
        if (res.fixedSkipped.isNotEmpty()) {
            lines.add(
                "• ${res.fixedSkipped.size} objek tetap dunia tidak dipindah: " +
                    idList(res.fixedSkipped, 6)
            )
        }
        if (res.leftAloneCount > 0) {
            lines.add(
                "• ${res.leftAloneCount} bangunan di save tidak ada di berkas — " +
                    "dibiarkan di posisi sekarang"
            )
        }
        if (res.baseDroppedCount > 0) {
            lines.add(
                "• ${res.baseDroppedCount} pemindahan lama dari editor " +
                    "dibatalkan (bangunannya sudah tidak ada di save)"
            )
        }
        if (staged) {
            lines.add(
                "Peringatan: impor ini tanpa pemeriksaan tabrakan/jalan — " +
                    "posisi diterapkan persis seperti isi berkas."
            )
            lines.add("Tekan Simpan File untuk menulis hasil ini ke save.")
        }
        AlertDialog.Builder(this)
            .setTitle(if (staged) "Impor tata letak selesai" else "Impor gagal")
            .setMessage(lines.joinToString("\n"))
            .setPositiveButton("OK", null)
            .show().also { UiStyle.styleDialogButtons(it) }
    }

    /** Siapkan JSON ekspor lalu buka pemilih dokumen SAF untuk menyimpannya. */
    private fun startLayoutExport(region: Boolean = false) {
        val file = SaveStore.file
        if (file == null || !file.isSimCity) {
            toast("Buka file SimCity (0.pb) dulu")
            return
        }
        if (!ensureLayoutData()) {
            toast("Data tata letak kota gagal dimuat")
            return
        }
        val doc = file.simCityDoc ?: return
        try {
            val moves = if (region) {
                file.simCityRegionLayoutMoves
            } else {
                file.simCityLayoutMoves
            }
            val roadMoves = if (region) {
                file.simCityRegionRoadMoves
            } else {
                file.simCityRoadMoves
            }
            val adds = if (region) {
                file.simCityRegionLayoutAdds
            } else {
                file.simCityLayoutAdds
            }
            val json = SimCityLayout.exportJson(doc, file.fileName, moves, region, roadMoves, adds)
            pendingLayoutExportJson = json.toString()
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(
                    Intent.EXTRA_TITLE,
                    "tata-letak-${if (region) "region-" else ""}${file.fileName}.json"
                )
            }
            createLayoutDoc.launch(intent)
        } catch (e: Exception) {
            toast("Ekspor gagal: ${e.message}")
        }
    }

    /**
     * Layar Editor Tata Letak Kota SimCity (v1.32.0): daftar
     * bangunan (ketuk = pindah koordinat / tukar posisi),
     * mengikuti model city_layout.py: validasi
     * keadaan final global sebelum moves ditahan di
     * SaveFile; penulisan ke save tetap lewat tombol Simpan
     * File (build + segel ulang yang sama). Tombol Ekspor /
     * Impor JSON memakai format `simcity-layout`; impor
     * bersifat toleran sejak v1.34.0 dan tanpa validasi
     * posisi sejak v1.36.0 (lihat importLayoutJson di
     * SimCityLayout). Validasi di layar editor ini sendiri
     * TIDAK berubah.
     * v1.40.0: segmen jalan bisa dipindah di editor +
     * ekspor/impor format v2 (pintu masuk terkunci;
     * berkas v1 tetap diterima dan tidak mengubah
     * jalan), dan bangunan baru bisa ditambahkan dari
     * katalog kota (klon donor, id dari penghitung
     * f13). Validasi editor menjadi gabungan
     * (validateAll): bangunan + jalan + tambahan dinilai
     * terhadap satu keadaan final.
     */
    /**
     * Pemilih target Editor Tata Letak (v1.38.0): bila
     * save punya dokumen kota region (doc13 f40), user
     * memilih Ibu Kota atau Region dulu; tanpa region
     * langsung Ibu Kota seperti biasa.
     */
    private fun showCityLayoutEditor() {
        val file = SaveStore.file
        if (file == null || !file.isSimCity) {
            toast("Buka file SimCity (0.pb) dulu")
            return
        }
        if (!ensureLayoutData()) {
            toast("Data tata letak kota gagal dimuat")
            return
        }
        val doc = file.simCityDoc ?: return
        if (SimCityLayout.hasRegion(doc)) {
            AlertDialog.Builder(this)
                .setTitle("Pilih kota yang diedit")
                .setItems(
                    arrayOf<CharSequence>("Ibu Kota", "Region (Limestone Cliffs)")
                ) { _, which ->
                    openCityLayoutEditor(region = which == 1)
                }
                .setNegativeButton("Batal", null)
                .show().also { UiStyle.styleDialogButtons(it) }
        } else {
            openCityLayoutEditor(region = false)
        }
    }

    /** Isi editor tata letak untuk satu target kota ([region] = dokumen doc13 f40). */
    private fun openCityLayoutEditor(region: Boolean) {
        val file = SaveStore.file
        if (file == null || !file.isSimCity) {
            toast("Buka file SimCity (0.pb) dulu")
            return
        }
        if (!ensureLayoutData()) {
            toast("Data tata letak kota gagal dimuat")
            return
        }
        val doc = file.simCityDoc ?: return
        val city = SimCityLayout.parseCity(doc, region) ?: run {
            toast("Tata letak kota tidak bisa diurai dari file ini")
            return
        }
        fun dp(v: Int): Int = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
        ).toInt()
        val rows = ArrayList<LayoutRow>()
        var swapSource: SimCityLayout.Entity? = null
        fun currentMoves(): Map<Long, Pair<Int, Int>> {
            val f = SaveStore.file ?: return emptyMap()
            return if (region) f.simCityRegionLayoutMoves else f.simCityLayoutMoves
        }
        fun currentRoadMoves(): Map<Int, SimCityLayout.RoadMove> {
            val f = SaveStore.file ?: return emptyMap()
            return if (region) f.simCityRegionRoadMoves else f.simCityRoadMoves
        }
        fun currentAdds(): List<SimCityLayout.LayoutAdd> {
            val f = SaveStore.file ?: return emptyList()
            return if (region) f.simCityRegionLayoutAdds else f.simCityLayoutAdds
        }
        fun finalPos(e: SimCityLayout.Entity): Pair<Int, Int> =
            currentMoves()[e.iid] ?: (e.x.toInt() to e.y.toInt())
        /** Koordinat ujung final segmen [idx]: ((x1, y1), (x2, y2)) sesudah road moves tertahan. */
        fun finalRoadPos(idx: Int): Pair<Pair<Int, Int>, Pair<Int, Int>> {
            val rm = currentRoadMoves()[idx]
            if (rm != null) return (rm.x1 to rm.y1) to (rm.x2 to rm.y2)
            val s = city.roadSegs[idx]
            return (s[0].toInt() to s[1].toInt()) to (s[2].toInt() to s[3].toInt())
        }
        fun rebuild() {
            rows.clear()
            rows.add(LayoutRow(null, null, null, action = "add"))
            rows.add(
                LayoutRow(
                    "Bangunan (${city.entities.size}) — ketuk untuk memindah / menukar posisi",
                    null, null,
                )
            )
            for (e in city.entities) rows.add(LayoutRow(null, e, null))
            val addsNow = currentAdds()
            if (addsNow.isNotEmpty()) {
                rows.add(
                    LayoutRow(
                        "Bangunan ditambahkan (${addsNow.size}) — ketuk untuk ubah posisi / hapus",
                        null, null,
                    )
                )
                addsNow.indices.forEach { k ->
                    rows.add(LayoutRow(null, null, null, addIdx = k))
                }
            }
            rows.add(
                LayoutRow(
                    "Jalan (${city.roadExport.size}) — ketuk segmen untuk memindah " +
                        "(pintu masuk terkunci)",
                    null, null,
                )
            )
            city.roadExport.forEachIndexed { i, seg ->
                rows.add(LayoutRow(null, null, seg, i + 1, roadIdx = i))
            }
        }
        rebuild()
        /**
         * Tahan keadaan editor gabungan (v1.40.0): moves
         * bangunan + road moves + tambahan divalidasi
         * sebagai SATU keadaan final (validateAll) —
         * jalan yang berpindah ikut menentukan sahnya
         * posisi bangunan dan sebaliknya.
         */
        fun stageLayout(
            moves: Map<Long, Pair<Int, Int>>,
            roadMoves: Map<Int, SimCityLayout.RoadMove>,
            adds: List<SimCityLayout.LayoutAdd>,
        ): Boolean {
            val errors = SimCityLayout.validateAll(doc, moves, roadMoves, adds, region)
            if (errors.isNotEmpty()) {
                showLayoutErrors(errors)
                return false
            }
            val cur = SaveStore.file ?: return false
            SaveStore.file = withLayoutMoves(
                cur, moves, region = region, roadMoves = roadMoves, adds = adds
            )
            return true
        }
        fun stageMoves(moves: Map<Long, Pair<Int, Int>>): Boolean =
            stageLayout(moves, currentRoadMoves(), currentAdds())
        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = rows.size
            override fun getItem(pos: Int): Any = rows[pos]
            override fun getItemId(pos: Int): Long = pos.toLong()
            override fun getViewTypeCount(): Int = 4
            override fun getItemViewType(pos: Int): Int {
                val r = rows[pos]
                return when {
                    r.header != null -> 0
                    r.entity != null -> 1
                    r.road != null -> 2
                    else -> 3
                }
            }
            override fun areAllItemsEnabled(): Boolean = false
            override fun isEnabled(pos: Int): Boolean {
                val r = rows[pos]
                return r.entity != null || r.road != null ||
                    r.action != null || r.addIdx >= 0
            }
            override fun getView(pos: Int, convertView: View?, parent: ViewGroup?): View {
                val row = rows[pos]
                val header = row.header
                if (header != null) {
                    val tv = convertView as? TextView ?: TextView(this@MainActivity)
                    tv.text = header
                    tv.typeface = Typeface.DEFAULT_BOLD
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    tv.setPadding(dp(16), dp(14), dp(16), dp(6))
                    return tv
                }
                if (row.action == "add") {
                    val tv = convertView as? TextView ?: TextView(this@MainActivity)
                    tv.text = "＋ Tambah Bangunan… — pilih tipe dari katalog kota ini"
                    tv.typeface = Typeface.DEFAULT_BOLD
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    tv.setPadding(dp(16), dp(12), dp(16), dp(12))
                    return tv
                }
                if (row.addIdx >= 0) {
                    val tv = convertView as? TextView ?: TextView(this@MainActivity)
                    val add = currentAdds().getOrNull(row.addIdx)
                    tv.text = if (add == null) {
                        "Bangunan tambahan"
                    } else {
                        val donor = city.entities.firstOrNull { it.thash == add.thash }
                        val nm = donor?.displayName ?: "tipe #${add.thash}"
                        "＋ $nm — posisi (${add.x}, ${add.y}) • " +
                            "id baru ${city.nextIid + row.addIdx} • tertahan"
                    }
                    tv.typeface = Typeface.DEFAULT
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    tv.setPadding(dp(16), dp(8), dp(16), dp(8))
                    return tv
                }
                val road = row.road
                if (road != null) {
                    val tv = convertView as? TextView ?: TextView(this@MainActivity)
                    val hash = road.getOrNull(4)
                    val tier = SimCityLayout.roadTierName(hash)
                    val fp = finalRoadPos(row.roadIdx)
                    val staged = currentRoadMoves().containsKey(row.roadIdx)
                    val lock = if (hash == SimCityLayout.HIGHWAY_HASH) " • TERKUNCI" else ""
                    tv.text = "Jalan #${row.roadNo} ($tier): " +
                        "(${fp.first.first}, ${fp.first.second}) → " +
                        "(${fp.second.first}, ${fp.second.second})" +
                        (if (staged) " • tertahan" else "") + lock
                    tv.typeface = Typeface.DEFAULT
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    tv.setTextColor(0xFF757575.toInt())
                    tv.setPadding(dp(16), dp(8), dp(16), dp(8))
                    return tv
                }
                val e = row.entity!!
                val container = (convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(16), dp(10), dp(16), dp(10))
                    val title = TextView(this@MainActivity).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    }
                    val desc = TextView(this@MainActivity).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                        setTextColor(0xFF757575.toInt())
                    }
                    addView(title)
                    addView(desc)
                }
                val fp = finalPos(e)
                val staged = fp.first.toLong() != e.x || fp.second.toLong() != e.y
                (container.getChildAt(0) as TextView).text =
                    e.displayName + if (e.isFixed) " (objek tetap)" else ""
                (container.getChildAt(1) as TextView).text =
                    "id ${e.iid} • posisi (${fp.first}, ${fp.second})" +
                        (if (staged) " • tertahan (save: (${e.x}, ${e.y}))" else "") +
                        (if (swapSource?.iid == e.iid) " • SUMBER TUKAR — ketuk tujuan" else "")
                return container
            }
        }
        fun showMoveDialog(e: SimCityLayout.Entity) {
            val cur = finalPos(e)
            val layout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(8), dp(20), dp(8))
            }
            val info = TextView(this).apply {
                text = "${e.displayName} — id ${e.iid}\n" +
                    "Posisi di save: (${e.x}, ${e.y}) • anchor harus genap dan menempel jalan"
            }
            val xBox = EditText(this).apply {
                setText(cur.first.toString())
                inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
                hint = "X (anchor grid)"
                setSingleLine()
            }
            val yBox = EditText(this).apply {
                setText(cur.second.toString())
                inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
                hint = "Y (anchor grid)"
                setSingleLine()
            }
            layout.addView(info)
            layout.addView(xBox)
            layout.addView(yBox)
            AlertDialog.Builder(this)
                .setTitle("Pindah bangunan")
                .setView(layout)
                .setPositiveButton("Pindah") { _, _ ->
                    val nx = xBox.text.toString().trim().toIntOrNull()
                    val ny = yBox.text.toString().trim().toIntOrNull()
                    if (nx == null || ny == null) {
                        toast("Koordinat harus angka")
                    } else {
                        val moves = currentMoves().toMutableMap()
                        moves[e.iid] = nx to ny
                        if (stageMoves(moves)) {
                            toast(
                                "${e.displayName} → ($nx, $ny) tertahan — " +
                                    "tekan Simpan File di layar utama untuk menulis ke save"
                            )
                            rebuild()
                            adapter.notifyDataSetChanged()
                        }
                    }
                }
                .setNeutralButton("Tukar Posisi…") { _, _ ->
                    swapSource = e
                    toast("Mode tukar: ketuk bangunan tujuan untuk ${e.displayName}")
                    adapter.notifyDataSetChanged()
                }
                .setNegativeButton("Batal", null)
                .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
        }
        fun coordBox(hintText: String, value: Int): EditText = EditText(this).apply {
            setText(value.toString())
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
            hint = hintText
            setSingleLine()
        }
        /**
         * Dialog pindah segmen jalan (v1.40.0): empat
         * koordinat ujung baru; aturan §4c divalidasi
         * stageLayout (ujung ≡ 2 mod 4, lurus, panjang
         * kelipatan 4, tersambung, tanpa tabrakan).
         * Pintu masuk tidak sampai sini (terkunci di
         * pemanggil).
         */
        fun showRoadMoveDialog(idx: Int) {
            val seg = city.roadSegs[idx]
            val cur = finalRoadPos(idx)
            val hash = city.roadExport[idx].getOrNull(4)
            val layout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(8), dp(20), dp(8))
            }
            val info = TextView(this).apply {
                text = "Segmen #${idx + 1} — ${SimCityLayout.roadTierName(hash)}\n" +
                    "Posisi di save: (${seg[0]}, ${seg[1]}) → (${seg[2]}, ${seg[3]})\n" +
                    "Ujung harus di garis jalan (≡ 2 mod 4), segmen lurus, " +
                    "panjang kelipatan 4, dan tiap ujung menempel ujung segmen lain."
            }
            val x1Box = coordBox("X1", cur.first.first)
            val y1Box = coordBox("Y1", cur.first.second)
            val x2Box = coordBox("X2", cur.second.first)
            val y2Box = coordBox("Y2", cur.second.second)
            layout.addView(info)
            layout.addView(x1Box)
            layout.addView(y1Box)
            layout.addView(x2Box)
            layout.addView(y2Box)
            AlertDialog.Builder(this)
                .setTitle("Pindah segmen jalan")
                .setView(layout)
                .setPositiveButton("Pindah") { _, _ ->
                    val nx1 = x1Box.text.toString().trim().toIntOrNull()
                    val ny1 = y1Box.text.toString().trim().toIntOrNull()
                    val nx2 = x2Box.text.toString().trim().toIntOrNull()
                    val ny2 = y2Box.text.toString().trim().toIntOrNull()
                    if (nx1 == null || ny1 == null || nx2 == null || ny2 == null) {
                        toast("Koordinat harus angka")
                    } else {
                        val rms = currentRoadMoves().toMutableMap()
                        if (nx1.toLong() == seg[0] && ny1.toLong() == seg[1] &&
                            nx2.toLong() == seg[2] && ny2.toLong() == seg[3]
                        ) {
                            rms.remove(idx)
                        } else {
                            rms[idx] = SimCityLayout.RoadMove(nx1, ny1, nx2, ny2)
                        }
                        if (stageLayout(currentMoves(), rms, currentAdds())) {
                            toast(
                                "Segmen jalan #${idx + 1} tertahan — tekan Simpan File " +
                                    "di layar utama untuk menulis ke save"
                            )
                            rebuild()
                            adapter.notifyDataSetChanged()
                        }
                    }
                }
                .setNeutralButton("Kembalikan ke Posisi Save") { _, _ ->
                    val rms = currentRoadMoves().toMutableMap()
                    rms.remove(idx)
                    if (stageLayout(currentMoves(), rms, currentAdds())) {
                        rebuild()
                        adapter.notifyDataSetChanged()
                    }
                }
                .setNegativeButton("Batal", null)
                .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
        }
        /** Dialog koordinat untuk bangunan tambahan baru / ubah posisi tambahan tertahan. */
        fun showAddCoordDialog(
            thash: Long, name: String, existingIdx: Int, startX: Int, startY: Int,
        ) {
            val layout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(20), dp(8), dp(20), dp(8))
            }
            val info = TextView(this).apply {
                text = "$name — bangunan BARU diklon dari contoh sejenis di kota ini.\n" +
                    "Anchor harus genap dan menempel jalan; id instans otomatis " +
                    "mengikuti penghitung kota."
            }
            val xBox = coordBox("X (anchor grid)", startX)
            val yBox = coordBox("Y (anchor grid)", startY)
            layout.addView(info)
            layout.addView(xBox)
            layout.addView(yBox)
            AlertDialog.Builder(this)
                .setTitle(if (existingIdx >= 0) "Ubah posisi bangunan tambahan" else "Tambah bangunan")
                .setView(layout)
                .setPositiveButton(if (existingIdx >= 0) "Ubah" else "Tambah") { _, _ ->
                    val nx = xBox.text.toString().trim().toIntOrNull()
                    val ny = yBox.text.toString().trim().toIntOrNull()
                    if (nx == null || ny == null) {
                        toast("Koordinat harus angka")
                    } else {
                        val adds = currentAdds().toMutableList()
                        if (existingIdx >= 0) {
                            adds[existingIdx] = SimCityLayout.LayoutAdd(thash, nx, ny)
                        } else {
                            adds.add(SimCityLayout.LayoutAdd(thash, nx, ny))
                        }
                        if (stageLayout(currentMoves(), currentRoadMoves(), adds)) {
                            toast(
                                "$name ditambahkan tertahan — tekan Simpan File " +
                                    "di layar utama untuk menulis ke save"
                            )
                            rebuild()
                            adapter.notifyDataSetChanged()
                        }
                    }
                }
                .setNegativeButton("Batal", null)
                .create().also { dlg -> RichDialog.lock(dlg); dlg.setOnShowListener { UiStyle.styleDialogButtons(dlg) } }.show()
        }
        /** Pemilih tipe bangunan tambahan dari katalog kota target (donor wajib ada). */
        fun showAddBuildingPicker() {
            val catalog = SimCityLayout.buildingCatalog(doc, region)
            if (catalog.isEmpty()) {
                toast("Tidak ada tipe bangunan yang bisa ditambahkan di kota ini")
                return
            }
            AlertDialog.Builder(this)
                .setTitle("Tambah bangunan — pilih tipe")
                .setItems(catalog.map { it.second }.toTypedArray()) { _, which ->
                    val (thash, name) = catalog[which]
                    // Posisi awal: di anchor donor pertama
                    // tipe itu — user menggesernya di dialog.
                    val donor = city.entities.firstOrNull { it.thash == thash }
                    showAddCoordDialog(
                        thash, name, -1,
                        donor?.x?.toInt() ?: 0, donor?.y?.toInt() ?: 0,
                    )
                }
                .setNegativeButton("Batal", null)
                .showFastScroll()
        }
        /** Dialog kelola satu bangunan tambahan tertahan: ubah posisi / hapus. */
        fun showStagedAddDialog(k: Int) {
            val add = currentAdds().getOrNull(k) ?: return
            val donor = city.entities.firstOrNull { it.thash == add.thash }
            val name = donor?.displayName ?: "tipe #${add.thash}"
            AlertDialog.Builder(this)
                .setTitle("Bangunan tambahan")
                .setMessage(
                    "$name — posisi (${add.x}, ${add.y}), id instans baru " +
                        "${city.nextIid + k}. Bangunan ini belum ada di save; ia " +
                        "baru tertulis saat kamu menekan Simpan File."
                )
                .setPositiveButton("Ubah Posisi…") { _, _ ->
                    showAddCoordDialog(add.thash, name, k, add.x, add.y)
                }
                .setNeutralButton("Hapus Tambahan") { _, _ ->
                    val adds = currentAdds().toMutableList()
                    adds.removeAt(k)
                    if (stageLayout(currentMoves(), currentRoadMoves(), adds)) {
                        toast("Tambahan $name dibatalkan")
                        rebuild()
                        adapter.notifyDataSetChanged()
                    }
                }
                .setNegativeButton("Batal", null)
                .show().also { UiStyle.styleDialogButtons(it) }
        }
        val listView = ListView(this).apply {
            isFastScrollEnabled = true // push82: scrollbar cepat bisa ditarik
            this.adapter = adapter
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(430)
            )
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(
                "Editor Tata Letak " +
                    (if (region) "Region" else "Kota") +
                    " — ${doc.playerName}"
            )
            .setView(listView)
            .setPositiveButton("Tutup", null)
            .setNeutralButton("Ekspor JSON") { _, _ -> startLayoutExport(region) }
            .setNegativeButton("Impor JSON") { _, _ ->
                importLayoutJson.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
.create()
        listView.setOnItemClickListener { _, _, pos, _ ->
            val row = rows.getOrNull(pos) ?: return@setOnItemClickListener
            if (row.action == "add") {
                showAddBuildingPicker()
                return@setOnItemClickListener
            }
            if (row.addIdx >= 0) {
                showStagedAddDialog(row.addIdx)
                return@setOnItemClickListener
            }
            if (row.road != null && row.roadIdx >= 0) {
                if (row.road.getOrNull(4) == SimCityLayout.HIGHWAY_HASH) {
                    AlertDialog.Builder(this)
.setTitle("Segmen pintu masuk terkunci")
.setMessage(
                            "Segmen ini adalah sambungan kota ke dunia luar " +
                                "(Highway1) — memindahnya berisiko memutus kota " +
                                "dari jalan masuknya, jadi segmen ini dikunci " +
                                "dan tidak bisa dipindah."
                        )
.setPositiveButton("OK", null)
.show().also { UiStyle.styleDialogButtons(it) }
                } else {
                    showRoadMoveDialog(row.roadIdx)
                }
                return@setOnItemClickListener
            }
            val e = row.entity
                ?: return@setOnItemClickListener
            val src = swapSource
            if (src != null) {
                if (e.iid == src.iid) {
                    swapSource = null
                    toast("Tukar dibatalkan")
                    adapter.notifyDataSetChanged()
                    return@setOnItemClickListener
                }
                if (e.isFixed) {
                    toast("${e.displayName} adalah objek tetap — tidak bisa ditukar")
                    return@setOnItemClickListener
                }
                val moves = currentMoves().toMutableMap()
                moves[src.iid] = finalPos(e)
                moves[e.iid] = finalPos(src)
                swapSource = null
                if (stageMoves(moves)) {
                    toast(
                        "Posisi ditukar: ${src.displayName} ↔ ${e.displayName} — " +
                            "tekan Simpan File di layar utama untuk menulis ke save"
                    )
                    rebuild()
                    adapter.notifyDataSetChanged()
                }
                return@setOnItemClickListener
            }
            if (e.isFixed) {
                toast("${e.displayName} adalah objek tetap dunia — tidak bisa dipindah")
                return@setOnItemClickListener
            }
            showMoveDialog(e)
        }
        dialog.show()
        UiStyle.styleDialogButtons(dialog)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
        } catch (e: Exception) {
            null
        }
    }

    /** Entri yang tampil setelah filter search (index asli + entri). */
    private fun visibleEntries(): List<Pair<Int, SaveEntry>> {
        val file = SaveStore.file ?: return emptyList()
        val q = query.trim()
        return file.entries.mapIndexed { i, e -> i to e }
            .filter { (_, e) ->
                q.isEmpty() || e.key.contains(q, ignoreCase = true) ||
                    (KeyLabels.labelFor(e.key)?.contains(q, ignoreCase = true) == true)
            }
    }

    /**
     * Klik satu baris daftar entri (dari adapter
     * RecyclerView): buka DetailActivity untuk entri itu,
     * kecuali entri level tanaman PvZ 2 saat Mode Edit
     * Level mati (gerbang toggle push92).
     */
    private fun onEntryClicked(entry: Pair<Int, SaveEntry>) {
        val openFile = SaveStore.file
        if (openFile != null && openFile.isPvz2 && !pvz2LevelMode &&
            entry.second.key.startsWith("pvz2/plant/")
        ) {
            toast("Level tanaman dikunci — aktifkan Mode Edit Level di grup PLANTS VS. ZOMBIES 2 dulu")
            return
        }
        val intent = Intent(this, DetailActivity::class.java)
        intent.putExtra(DetailActivity.EXTRA_INDEX, entry.first)
        startActivity(intent)
    }

    private fun refreshList() {
        if (::btnSaveMain.isInitialized) {
            val hasFile = SaveStore.file != null
            btnSaveMain.isEnabled = hasFile
            btnSaveMain.alpha = if (hasFile) 1f else 0.45f
            btnDecrypt.isEnabled = hasFile
            btnDecrypt.alpha = if (hasFile) 1f else 0.45f
        }
        // Tombol EDIT SEMUA global (push98): tampil
        // selama ada berkas terbuka (dialognya sendiri
        // yang melaporkan bila berkas tidak punya kolom
        // nilai yang bisa diedit).
        editAllBtn?.visibility =
            if (SaveStore.file != null) View.VISIBLE else View.GONE
        if (::pcRow.isInitialized) {
            // push91: btnPcRow dikosongkan (kedua
            // tombolnya pindah ke grup lipat PC
            // SIMULATOR) — baris XML-nya tidak
            // ditampilkan lagi; wadah grupnya yang
            // disaklar mengikuti file PC Simulator.
            pcRow.visibility = View.GONE
            pcActionsContainer?.visibility =
                if (SaveStore.file?.isPcSimulator == true) View.VISIBLE else View.GONE
            pcMiningBtn?.visibility =
                if (SaveStore.file?.isPcSimulator == true) View.VISIBLE else View.GONE
            pcRearrangeBtn?.visibility =
                if (SaveStore.file?.isPcSimulator == true) View.VISIBLE else View.GONE
            pcTidyBtn?.visibility =
                if (SaveStore.file?.isPcSimulator == true) View.VISIBLE else View.GONE
            pcRepairBtn?.visibility =
                if (SaveStore.file?.isPcSimulator == true) View.VISIBLE else View.GONE
            pcWarnetBtn?.visibility =
                if (SaveStore.file?.isPcSimulator == true) View.VISIBLE else View.GONE
        }
        if (::scRow.isInitialized) {
            scRow.visibility =
                if (SaveStore.file?.isSimCity == true) View.VISIBLE else View.GONE
        }
        // Wadah aksi SimCity (v1.36.0) mengikuti tampil/
        // sembunyi yang sama dengan scRow — judul dan
        // tombol Tambah Item di dalamnya tidak punya
        // saklar sendiri, jadi wadahnya yang disaklar di
        // sini; saklar per tombol lainnya tidak berubah.
        scActionsContainer?.visibility =
            if (SaveStore.file?.isSimCity == true) View.VISIBLE else View.GONE
        // Wadah aksi OTR 2 (v1.42.0) mengikuti file
        // OTR 2; keadaan terkunci pola v1.37.0: target
        // sudah maksimal -> tombol NONAKTIF bertuliskan
        // status. Nilai yang dinilai adalah nilai
        // efektif (edit tertahan menang atas mentah).
        otrActionsContainer?.visibility =
            if (SaveStore.file?.isOtr == true) View.VISIBLE else View.GONE
        // Wadah aksi Bus Company Manager mengikuti file BusCo.
        buscoActionsContainer?.visibility =
            if (SaveStore.file?.isBusCo == true) View.VISIBLE else View.GONE
        // Wadah aksi Cooking Fever mengikuti file Cooking.
        cookingActionsContainer?.visibility =
            if (SaveStore.file?.isCooking == true) View.VISIBLE else View.GONE
        // Sub-grup tombol instan Level Akun Cooking
        // Fever (push90): hanya tampil bila entri
        // cooking/levelAkun ada di berkas terbuka —
        // entri itu hanya dibuat untuk berkas MAIN
        // (0.save/1.save, lihat SaveFile.parseCooking),
        // jadi berkas non-MAIN menyembunyikan grup ini
        // persis seperti entrinya yang memang absen.
        cookingLevelGroup?.visibility =
            if (SaveStore.file?.entries?.any { it.key == "cooking/levelAkun" } == true)
                View.VISIBLE else View.GONE
        // Wadah aksi Orang Susah Simulator (push91):
        // hanya untuk berkas profil (kind PROFILE) —
        // death-history (hanya-lihat) dan cash-aid
        // (satu entri) tidak memakai tombol aksi.
        orangSusahActionsContainer?.visibility =
            if (SaveStore.file?.isOrangSusah == true &&
                SaveStore.file?.orangSusahDoc?.kind ==
                OrangSusahSave.Kind.PROFILE
            ) View.VISIBLE else View.GONE
        // Wadah aksi Plants vs. Zombies 2 (push92):
        // tampil untuk profil (pp/snapshot), data
        // lokal (local_profiles), dan data global
        // (global_save_data); grup di dalamnya
        // mengikuti jenis berkas — draper/loot tanpa
        // wadah (hanya-lihat penuh, tanpa tombol).
        val pvz2Kind = SaveStore.file?.pvz2Doc?.kind
        pvz2ActionsContainer?.visibility =
            if (SaveStore.file?.isPvz2 == true &&
                pvz2Kind != Pvz2Save.Kind.DRAPER &&
                pvz2Kind != Pvz2Save.Kind.LOOT
            ) View.VISIBLE else View.GONE
        pvz2WorldGroup?.visibility =
            if (pvz2Kind == Pvz2Save.Kind.LOCAL_PROFILES)
                View.VISIBLE else View.GONE
        pvz2PlantGroup?.visibility =
            if (pvz2Kind == Pvz2Save.Kind.PLAYER_INFO)
                View.VISIBLE else View.GONE
        pvz2CurrencyGroup?.visibility =
            if (pvz2Kind == Pvz2Save.Kind.PLAYER_INFO)
                View.VISIBLE else View.GONE
        pvz2PowerGroup?.visibility =
            if (pvz2Kind == Pvz2Save.Kind.PLAYER_INFO)
                View.VISIBLE else View.GONE
        pvz2UnlockGroup?.visibility =
            if (pvz2Kind == Pvz2Save.Kind.PLAYER_INFO)
                View.VISIBLE else View.GONE
        pvz2FeatureGroup?.visibility =
            if (pvz2Kind == Pvz2Save.Kind.GLOBAL)
                View.VISIBLE else View.GONE
        if (SaveStore.file?.isPvz2 == true) refreshPvz2LevelGate()
        // Wadah aksi editor CDN PvZ 2 (push95): tampil
        // hanya untuk berkas data CDN yang terbuka.
        pvz2CdnActionsContainer?.visibility =
            if (SaveStore.file?.isPvz2Cdn == true) View.VISIBLE else View.GONE
        // Grup PAKET TEMPUR (push97): tombol mengikuti
        // jenis berkas CDN yang terbuka — PlantProperties
        // (tombol tanaman), PropertySheets.rton (sun bank
        // + mower), berkas level (sun awal + mower).
        val battleDoc = SaveStore.file?.pvz2CdnDoc
        val propsVis = if (battleDoc?.kind == Pvz2Cdn.Kind.PLANT_PROPERTIES) {
            View.VISIBLE
        } else {
            View.GONE
        }
        pvz2BattleHpBtn?.visibility = propsVis
        pvz2BattleDamageBtn?.visibility = propsVis
        pvz2BattleStartCdBtn?.visibility = propsVis
        pvz2BattlePacketCdBtn?.visibility = propsVis
        pvz2BattleCostBtn?.visibility = propsVis
        val sheetsVis = if (battleDoc != null && Pvz2Cdn.isPropertySheets(battleDoc)) {
            View.VISIBLE
        } else {
            View.GONE
        }
        pvz2BattleMaxSunBtn?.visibility = sheetsVis
        pvz2BattleMowerBtn?.visibility = sheetsVis
        val levelVis = if (battleDoc != null && Pvz2Cdn.isLevelDoc(battleDoc)) {
            View.VISIBLE
        } else {
            View.GONE
        }
        pvz2BattleLevelSunBtn?.visibility = levelVis
        pvz2BattleAddMowerBtn?.visibility =
            if (battleDoc != null &&
                Pvz2Cdn.mowerModuleNameFor(battleDoc) != null
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }
        pvz2BattleGroup?.visibility =
            if (propsVis == View.VISIBLE || sheetsVis == View.VISIBLE ||
                levelVis == View.VISIBLE
            ) {
                View.VISIBLE
            } else {
                View.GONE
            }
        // Tombol Berkas Lain (Game Ini) (push82): tampil
        // hanya bila ada berkas terbuka yang berasal dari
        // folder game katalog (dibuka lewat Pilih Game /
        // root, foldernya dikenal GamePaths) — berkas
        // dari pemilih file tidak punya folder game yang
        // bisa didaftar, jadi tombol disembunyikan.
        siblingFilesBtn?.visibility =
            if (SaveStore.file != null &&
                SaveStore.rootPath?.let { GamePaths.gameForPath(it) } != null
            ) View.VISIBLE else View.GONE
        // Wadah aksi EC2 (v1.44.0) mengikuti file EC2.
        val ec2Vis = if (SaveStore.file?.isEc2 == true) View.VISIBLE else View.GONE
        ec2ActionsContainer?.visibility = ec2Vis
        ec2WalletBtn?.visibility = ec2Vis
        ec2HeroBtn?.visibility = ec2Vis
        ec2AddItemBtn?.visibility = ec2Vis
        // Wadah aksi jurnal offline EC2 (v1.45.0) mengikuti
        // file jurnal offline-saves.
        val ec2jVis = if (SaveStore.file?.isEc2Journal == true) View.VISIBLE else View.GONE
        ec2JournalActionsContainer?.visibility = ec2jVis
        ec2JournalWalletBtn?.visibility = ec2jVis
        ec2JournalHeroBtn?.visibility = ec2jVis
        ec2JournalAddItemBtn?.visibility = ec2jVis
        // Wadah aksi Subway Surfers (game katalog
        // ke-19): tampil hanya untuk model yang punya
        // tombol — inventaris (karakter/board),
        // kosmetik (potret/frame/background), dan
        // achievements. Model angka murni (wallet /
        // user_stats / upgrades) tidak berwadah.
        // Teks tombol kontekstual menurut model;
        // keadaan terkunci pola v1.37.0: kandidat
        // buka-semua habis (dimiliki + tertahan) ->
        // tombol NONAKTIF bertuliskan status.
        val subwayFile = SaveStore.file
        val subwayDoc = subwayFile?.subwayDoc
        val subwayHasActions = subwayDoc != null && when (subwayDoc.model) {
            SubwaySave.Model.WALLET, SubwaySave.Model.USER_STATS,
            SubwaySave.Model.UPGRADES -> false
            else -> true
        }
        subwayActionsContainer?.visibility =
            if (subwayHasActions) View.VISIBLE else View.GONE
        val unBtn = subwayUnlockBtn
        if (unBtn != null) {
            val invModel = subwayDoc != null && when (subwayDoc.model) {
                SubwaySave.Model.CHARACTERS, SubwaySave.Model.BOARDS,
                SubwaySave.Model.PORTRAIT, SubwaySave.Model.FRAME,
                SubwaySave.Model.BACKGROUND -> true
                else -> false
            }
            unBtn.visibility = if (invModel) View.VISIBLE else View.GONE
            if (invModel && subwayDoc != null) {
                val kindName = when (subwayDoc.model) {
                    SubwaySave.Model.CHARACTERS -> "Karakter"
                    SubwaySave.Model.BOARDS -> "Board"
                    SubwaySave.Model.PORTRAIT -> "Potret"
                    SubwaySave.Model.FRAME -> "Frame"
                    else -> "Background"
                }
                val stagedUnlock = subwayFile.subwayOps
                    .filter {
                        it is SubwaySave.Op.UnlockCharacters ||
                            it is SubwaySave.Op.UnlockBoards ||
                            it is SubwaySave.Op.UnlockCosmetics
                    }
                    .flatMap {
                        when (it) {
                            is SubwaySave.Op.UnlockCharacters -> it.ids
                            is SubwaySave.Op.UnlockBoards -> it.ids
                            is SubwaySave.Op.UnlockCosmetics -> it.ids
                            else -> emptyList()
                        }
                    }
                    .toHashSet()
                val remaining = subwayDoc.unlockCandidates()
                    .filter { it !in stagedUnlock }
                if (remaining.isEmpty()) {
                    unBtn.text = "SEMUA $kindName SUDAH DIMILIKI / DITAHAN".uppercase()
                    unBtn.isEnabled = false
                    unBtn.alpha = 0.45f
                } else {
                    unBtn.text = "Buka Semua $kindName (${remaining.size} baru)"
                    unBtn.isEnabled = true
                    unBtn.alpha = 1f
                }
            }
        }
        val selBtn = subwaySelectBtn
        if (selBtn != null) {
            val invModel = subwayDoc != null && when (subwayDoc.model) {
                SubwaySave.Model.CHARACTERS, SubwaySave.Model.BOARDS,
                SubwaySave.Model.PORTRAIT, SubwaySave.Model.FRAME,
                SubwaySave.Model.BACKGROUND -> true
                else -> false
            }
            selBtn.visibility = if (invModel) View.VISIBLE else View.GONE
            if (invModel && subwayDoc != null) {
                selBtn.text = when (subwayDoc.model) {
                    SubwaySave.Model.CHARACTERS -> "Pilih Karakter Aktif"
                    SubwaySave.Model.BOARDS -> "Pilih Board Aktif"
                    SubwaySave.Model.PORTRAIT -> "Pilih Potret Aktif"
                    SubwaySave.Model.FRAME -> "Pilih Frame Aktif"
                    else -> "Pilih Background Aktif"
                }
            }
        }
        subwayBadgeBtn?.visibility =
            if (subwayDoc?.model == SubwaySave.Model.ACHIEVEMENTS) {
                View.VISIBLE
            } else {
                View.GONE
            }
        // Wadah aksi Hybrid Animals (delta editor):
        // tampil untuk berkas Hybrid apa pun; tombol di
        // dalamnya kontekstual menurut NAMA berkas —
        // Atur Gems hanya untuk general_ (folder General),
        // Atur Level + Ganti Wujud hanya untuk general
        // (folder slot), Tambah Companion untuk semua
        // berkas folder slot (bukan general_), Pasang Perk
        // ke Slot hanya untuk perks, Tambah Bangunan hanya
        // untuk ClumpedChunks. Teks tombol companion
        // menyebut jumlah tertahan bila berkas
        // active_companions sendiri yang dibuka.
        val hybridFile = SaveStore.file
        val hybridVis =
            if (hybridFile?.isHybridAnimals == true) View.VISIBLE else View.GONE
        hybridActionsContainer?.visibility = hybridVis
        val hybridName = hybridFile?.fileName
        fun hybridBtnVis(cond: Boolean): Int =
            if (hybridVis == View.VISIBLE && cond) View.VISIBLE else View.GONE
        hybridGemsBtn?.visibility = hybridBtnVis(hybridName == "general_")
        hybridLevelBtn?.visibility = hybridBtnVis(hybridName == "general")
        hybridParentBtn?.visibility = hybridBtnVis(hybridName == "general")
        hybridCompanionBtn?.visibility = hybridBtnVis(hybridName != "general_")
        hybridPerkSlotBtn?.visibility = hybridBtnVis(hybridName == "perks")
        hybridBuildingBtn?.visibility =
            hybridBtnVis(hybridName?.startsWith("ClumpedChunks") == true)
        val compBtn = hybridCompanionBtn
        if (compBtn != null && hybridName == "active_companions" && hybridFile != null) {
            val stagedCount = hybridFile.hybridOps
                .count { it is HybridAnimalsSave.Op.AddCompanion }
            compBtn.text = if (stagedCount > 0) {
                "+ Tambah Companion (tertahan: $stagedCount)"
            } else {
                "+ Tambah Companion"
            }
        }
        val otrFile = SaveStore.file
        val cmBtn = otrCurrMaxBtn
        if (cmBtn != null) {
            cmBtn.visibility =
                if (otrFile?.isOtr == true) View.VISIBLE else View.GONE
            if (otrFile?.isOtr == true) {
                val vals = OtrSave.CURR_MAX_SLOTS.mapNotNull { slot ->
                    otrFile.entries.firstOrNull { it.key == "otr/curr/$slot" }
                }
                if (vals.isNotEmpty() &&
                    vals.all { (stagedLong(it) ?: 0L) >= OtrSave.CURR_MAX_VALUE }
                ) {
                    cmBtn.text = "SEMUA MATA UANG & MATERIAL SUDAH MAKSIMAL"
                    cmBtn.isEnabled = false
                    cmBtn.alpha = 0.45f
                } else {
                    cmBtn.text = "Semua Mata Uang & Material Maksimal"
                    cmBtn.isEnabled = true
                    cmBtn.alpha = 1f
                }
            }
        }
        val ptBtn = otrPlatinumMaxBtn
        if (ptBtn != null) {
            ptBtn.visibility =
                if (otrFile?.isOtr == true) View.VISIBLE else View.GONE
            if (otrFile?.isOtr == true) {
                val pv = otrFile.entries.firstOrNull { it.key == "otr/curr/6" }
                if (pv != null && (stagedLong(pv) ?: 0L) >= OtrSave.CURR_MAX_VALUE) {
                    ptBtn.text = "PLATINUM SUDAH MAKSIMAL"
                    ptBtn.isEnabled = false
                    ptBtn.alpha = 0.45f
                } else {
                    ptBtn.text = "Platinum Maksimal"
                    ptBtn.isEnabled = true
                    ptBtn.alpha = 1f
                }
            }
        }
        val vhBtn = otrVehiclesBtn
        if (vhBtn != null) {
            vhBtn.visibility =
                if (otrFile?.isOtr == true) View.VISIBLE else View.GONE
            if (otrFile?.isOtr == true) {
                val anyZero = otrFile.entries.any {
                    it.key.startsWith("otr/vehc/") && !it.key.endsWith("/id") &&
                        (stagedLong(it) ?: -1L) == 0L
                }
                if (!anyZero) {
                    vhBtn.text = "SEMUA KENDARAAN SUDAH TERPROGRES"
                    vhBtn.isEnabled = false
                    vhBtn.alpha = 0.45f
                } else {
                    vhBtn.text = "Buka Semua Kendaraan (Percobaan)"
                    vhBtn.isEnabled = true
                    vhBtn.alpha = 1f
                }
            }
        }
        layoutBtn?.visibility =
            if (SaveStore.file?.isSimCity == true) View.VISIBLE else View.GONE
        // Tombol paket SimCity v1.35.0: tampil mengikuti
        // file SimCity seperti tombol tata letak.
        val scFile = SaveStore.file
        val scDoc = scFile?.simCityDoc
        injectItemsBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        storageCapacityBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        rareBuildingsBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        warCardsBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        mayorPassBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        templateBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        // Keadaan terkunci v1.37.0 (pola tombol area):
        // tier/bentuk sudah maksimal -> tombol NONAKTIF
        // bertuliskan status. Bangunan tidak ditemukan
        // -> tombol tetap aktif; kliknya membuka dialog
        // penjelasan (tidak gagal diam-diam).
        val matBtn = materialStorageBtn
        if (matBtn != null) {
            matBtn.visibility =
                if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
            if (scDoc != null &&
                scDoc.materialTierHash == SimCitySave.MATERIAL_STORAGE_MAX_HASH
            ) {
                matBtn.text = "GUDANG MATERIAL SUDAH MAKSIMAL"
                matBtn.isEnabled = false
                matBtn.alpha = 0.45f
            } else {
                matBtn.text = "Gudang Material Maksimal"
                matBtn.isEnabled = true
                matBtn.alpha = 1f
            }
        }
        val vuBtn = vuTowerBtn
        if (vuBtn != null) {
            vuBtn.visibility =
                if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
            if (scDoc != null && scDoc.vuTowerHash == SimCitySave.VU_TOWER_MAX_HASH) {
                vuBtn.text = "MENARA VU SUDAH MAKSIMAL"
                vuBtn.isEnabled = false
                vuBtn.alpha = 0.45f
            } else {
                vuBtn.text = "Menara Vu Maksimal"
                vuBtn.isEnabled = true
                vuBtn.alpha = 1f
            }
        }
        // Keadaan terkunci v1.38.0 (pola yang sama):
        // Gudang Omega sudah L47 -> tombol NONAKTIF
        // bertuliskan status. Bangunan belum ada ->
        // tombol tetap aktif; kliknya menahan item
        // Omega + dialog penjelasan.
        val omBtn = omegaStorageBtn
        if (omBtn != null) {
            omBtn.visibility =
                if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
            if (scDoc != null &&
                scDoc.futureStorageHash == SimCitySave.FUTURE_STORAGE_MAX_HASH
            ) {
                omBtn.text = "GUDANG OMEGA SUDAH MAKSIMAL"
                omBtn.isEnabled = false
                omBtn.alpha = 0.45f
            } else {
                omBtn.text = "Gudang Omega Maksimal"
                omBtn.isEnabled = true
                omBtn.alpha = 1f
            }
        }
        counterEditorBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        // Tombol paket v1.40.0: tampil mengikuti file
        // SimCity. Energi Perang terkunci bila sesi
        // perang ada dan energinya sudah penuh (pola
        // keadaan terkunci v1.37.0); tanpa sesi tombol
        // tetap aktif — kliknya membuka dialog
        // penjelasan. Semua Jalan terkunci bila tidak
        // ada lagi segmen jalan biasa yang bisa
        // dinaikkan.
        val weBtn = warEnergyBtn
        if (weBtn != null) {
            weBtn.visibility =
                if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
            val eNow = scDoc?.warEnergy
            val eMax = scDoc?.warEnergyMax
            if (scDoc?.hasWarSession == true && eNow != null && eMax != null && eNow >= eMax) {
                weBtn.text = "ENERGI PERANG SUDAH PENUH"
                weBtn.isEnabled = false
                weBtn.alpha = 0.45f
            } else {
                weBtn.text = "Energi Perang Penuh"
                weBtn.isEnabled = true
                weBtn.alpha = 1f
            }
        }
        vuPassBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        scTagBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        val rmBtn = roadsMaxBtn
        if (rmBtn != null) {
            rmBtn.visibility =
                if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
            if (scDoc != null && scDoc.roadUpgradeable == 0) {
                rmBtn.text = "SEMUA JALAN SUDAH MAKSIMAL"
                rmBtn.isEnabled = false
                rmBtn.alpha = 0.45f
            } else {
                rmBtn.text = "Semua Jalan Maksimal"
                rmBtn.isEnabled = true
                rmBtn.alpha = 1f
            }
        }
        cityBackupBtn?.visibility =
            if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
        // Aturan Kas (sekali jalan + terkunci): daftar
        // area sudah lengkap -> tombol area NONAKTIF
        // bertuliskan status, dan aksi tidak menulis
        // apa pun (idempotent).
        val areasBtn = openAreasBtn
        if (areasBtn != null) {
            areasBtn.visibility =
                if (scFile?.isSimCity == true) View.VISIBLE else View.GONE
            val docNow = scDoc
            if (docNow != null && SimCitySave.areasComplete(docNow.openAreas)) {
                areasBtn.text = "SEMUA AREA SUDAH TERBUKA"
                areasBtn.isEnabled = false
                areasBtn.alpha = 0.45f
            } else {
                areasBtn.text = "BUKA SEMUA AREA EKSPANSI"
                areasBtn.isEnabled = docNow?.hasAreaGroup == true
                areasBtn.alpha = if (docNow?.hasAreaGroup == true) 1f else 0.45f
            }
        }
        // RecyclerView (push94): seluruh hasil filter
        // diserahkan ke adapter sekaligus — daur ulang
        // baris mengurus performa, tidak ada lagi jendela
        // tampilan yang perlu direset/dibesarkan.
        filteredEntries = visibleEntries()
        if (adapter == null) {
            adapter = EntryAdapter(filteredEntries) { entry ->
                onEntryClicked(entry)
            }
            entryList.adapter = adapter
        } else {
            adapter?.update(filteredEntries)
        }
    }

    /**
     * Samarkan token ID pemain (key `luhfnseifo`) di daftar — mapping
     * save Pocong: "JANGAN tampilkan utuh di UI". Editor detail tetap
     * menampilkan nilai penuh supaya edit + simpan ulang tidak merusak
     * field ini (yang disamarkan hanya cuplikan di daftar).
     */
    private fun maskedSnippet(e: SaveEntry): String {
        if (e.key != "luhfnseifo") return e.snippet()
        val id = e.rawValue.trim().removeSurrounding("\"")
        if (id.length <= 6) return "\"…\""
        return "\"" + id.take(4) + "…" + id.takeLast(2) + "\""
    }

    /**
     * Izin baca/tulis file penyimpanan bersama (permintaan
     * user, v1.22.0): tanpa izin ini aplikasi hanya bisa
     * membuka file lewat pemilih dokumen. Android 11+
     * memakai izin "akses semua file" (diatur dari
     * Pengaturan); Android 10 ke bawah memakai izin runtime
     * klasik. Penolakan TIDAK menghalangi fitur root.
     */
    private fun maybeOfferStorageAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            if (Environment.isExternalStorageManager()) return
            AlertDialog.Builder(this)
                .setTitle("Izin akses file")
                .setMessage(
                    "Izinkan akses semua file supaya aplikasi bisa membaca dan " +
                        "menulis file save langsung dari penyimpanan bersama " +
                        "(mis. folder Android/data). Fitur root tetap jalan tanpa izin ini."
                )
                .setPositiveButton("Buka Pengaturan") { _, _ ->
                    try {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                Uri.parse("package:$packageName"),
                            )
                        )
                    } catch (e: Exception) {
                        try {
                            startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                        } catch (e2: Exception) {
                            toast("Tidak bisa membuka pengaturan izin file")
                        }
                    }
                }
                .setNegativeButton("Nanti", null)
                .show().also { UiStyle.styleDialogButtons(it) }
        } else {
            val needRead = checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) !=
                PackageManager.PERMISSION_GRANTED
            val needWrite = checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
                PackageManager.PERMISSION_GRANTED
            if (needRead || needWrite) {
                requestPermissions(
                    arrayOf(
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    ),
                    1001,
                )
            }
        }
    }

    private fun toast(msg: String) = GlassToast.show(this, msg)

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics,
        ).toInt()

    /**
     * Adapter daftar entri (push94: RecyclerView —
     * sebelumnya BaseAdapter ListView berjendela). Baris
     * memakai layout yang sama (R.layout.row_entry) dan
     * ikatan field yang sama persis; klik baris diteruskan
     * ke [onEntryClicked] pemilik. Hanya baris yang tampil
     * yang dibuat/didaur ulang, jadi daftar ribuan entri
     * tidak lagi membangun semua baris sekaligus.
     */
    private inner class EntryAdapter(
        private var items: List<Pair<Int, SaveEntry>>,
        private val onClick: (Pair<Int, SaveEntry>) -> Unit,
    ) : RecyclerView.Adapter<EntryAdapter.RowHolder>() {

        fun update(newItems: List<Pair<Int, SaveEntry>>) {
            items = newItems
            notifyDataSetChanged()
        }

        /** Item pada posisi (dipakai pemanggil lama). */
        fun getItem(position: Int): Pair<Int, SaveEntry>? =
            items.getOrNull(position)

        override fun getItemCount(): Int = items.size

        override fun getItemId(position: Int): Long =
            items[position].first.toLong()

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int,
        ): RowHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.row_entry, parent, false)
            return RowHolder(
                view,
                view.findViewById(R.id.rowName),
                view.findViewById(R.id.rowLabel),
                view.findViewById(R.id.rowSnippet),
                view.findViewById(R.id.rowStatus),
            )
        }

        override fun onBindViewHolder(holder: RowHolder, position: Int) {
            val e = items[position].second
            holder.name.text = (if (e.isDirty) "* " else "") + e.displayName
            val label = KeyLabels.labelFor(e.key)
            if (label != null) {
                holder.label.text = label
                holder.label.visibility = View.VISIBLE
            } else {
                holder.label.visibility = View.GONE
            }
            holder.snippet.text = maskedSnippet(e)
            val statusText = if (e.readOnly) "terkunci — tidak bisa diedit" else when (e.status) {
                EntryStatus.OK -> "decrypt OK"
                EntryStatus.PLAIN -> "teks (tidak perlu decrypt)"
                EntryStatus.FAILED -> "GAGAL decrypt"
            }
            holder.status.text = statusText
            val color = if (e.readOnly) 0xFF8FA89A.toInt() else when (e.status) {
                EntryStatus.OK -> 0xFF4ADE80.toInt()
                EntryStatus.PLAIN -> 0xFF8FA89A.toInt()
                EntryStatus.FAILED -> 0xFFF87171.toInt()
            }
            holder.status.setTextColor(color)
            holder.itemView.setOnClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    items.getOrNull(pos)?.let { onClick(it) }
                }
            }
        }

        /** Referensi view satu baris entri (ViewHolder). */
        inner class RowHolder(
            view: View,
            val name: TextView,
            val label: TextView,
            val snippet: TextView,
            val status: TextView,
        ) : RecyclerView.ViewHolder(view)
    }
}
