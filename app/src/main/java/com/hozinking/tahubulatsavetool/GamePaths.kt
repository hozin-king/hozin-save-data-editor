package com.hozinking.tahubulatsavetool

/**
 * Katalog game yang lokasi save-nya diketahui pasti, untuk
 * fitur "Pilih Game (Root)": user mengetuk nama game, aplikasi
 * langsung membaca file/folder save-nya lewat root (su) —
 * tanpa menyalin file manual lewat file manager.
 *
 * Path diberikan user (1 Des 2026); game lain menyusul
 * begitu path-nya diberikan — cukup tambah satu entri di
 * GAMES. Semua entri kini mode folder (isFolder selalu
 * true): user memilih file save/slot sendiri di dalamnya.
 *
 * Saringan tampilan folder tingkat pertama (permintaan
 * user): yang ditampilkan HANYA yang berhubungan dengan
 * save data game itu —
 * - file: akhiran di [saveSuffixes] (huruf kecil), nama
 *  persis di [extraNames], atau cocok pola nama utuh
 *  [Game.filePattern] (v1.26.0, untuk pola bernomor
 *  seperti simpanan_<n>.json Warung Life);
 * - folder: cocok [dirPattern] (null = tidak ada folder
 *  yang ditampilkan di tingkat pertama).
 * Di dalam subfolder yang dipilih, semua isi ditampilkan
 * (mis. file slot Hybrid Animals tanpa ekstensi).
 *
 * [pkg] = nama paket game: ikon + versi game diambil dari
 * APK terpasang lewat PackageManager untuk daftar Pilih
 * Game (tidak perlu root).
 */
object GamePaths {

    data class Game(
        val name: String,
        val path: String,
        val isFolder: Boolean,
        val note: String,
        val pkg: String,
        val saveSuffixes: List<String> = emptyList(),
        val extraNames: Set<String> = emptySet(),
        val dirPattern: Regex? = null,
        val filePattern: Regex? = null,
    ) {

        /** File ini lolos saringan tingkat pertama? */
        fun acceptsFile(fileName: String): Boolean {
            val lower = fileName.lowercase()
            return saveSuffixes.any { lower.endsWith(it) } || fileName in extraNames ||
                (filePattern?.matches(lower) ?: false)
        }

        /** Folder ini lolos saringan tingkat pertama? */
        fun acceptsDir(dirName: String): Boolean {
            val p = dirPattern ?: return false
            return p.matches(dirName)
        }
    }

    val GAMES: List<Game> = listOf(
        Game(
            "SimCity BuildIt",
            "/storage/emulated/0/Android/data/com.ea.game.simcitymobile_row/files",
            isFolder = true,
            note = "Pilih file .pb (0.pb / 0.pb.x = save utama) atau appdata.i3d (token instal, hanya lihat)",
            pkg = "com.ea.game.simcitymobile_row",
            saveSuffixes = listOf(".pb"),
            // 0.pb.x (v1.25.2): game kadang menyisihkan save
            // utama dengan nama ini — formatnya PERSIS 0.pb
            // (terbukti parse + rebuild byte-identik pada
            // file asli user), jadi nama persis ini ikut
            // ditampilkan. Nama persis (bukan akhiran ".x")
            // supaya file.x lain (mis. 64.pb.x) TIDAK ikut
            // tampil/terbuka sebagai save utama; perutean
            // editornya sendiri berbasis konten
            // (SimCitySave.isSimCityFile), bukan nama.
            // appdata.i3d (v1.26.2): token per-instal 204
            // byte (Adler-32 + payload mentah) — formatnya
            // sudah didukung, kini ikut ditampilkan
            // untuk dibuka HANYA-LIHAT (I3dSave; perutean
            // editornya juga berbasis konten ketat:
            // ukuran + Adler-32 + magic).
            extraNames = setOf("ids", "0.pb.x", "appdata.i3d"),
        ),
        Game(
            "Hybrid Animals",
            "/storage/emulated/0/Android/data/com.abstractsoft.hybridanimals/files",
            isFolder = true,
            note = "Pilih folder slot (Slot_0, dst.) lalu file di dalamnya",
            pkg = "com.abstractsoft.hybridanimals",
            dirPattern = Regex("^(Slot_.*|General)$"),
        ),
        Game(
            "Criminal Case",
            "/data/user/0/com.prettysimple.criminalcaseandroid/files",
            isFolder = true,
            note = "Pilih hh.json / game_state.json / best_scores.json — blank.png diambil otomatis dari folder yang sama",
            pkg = "com.prettysimple.criminalcaseandroid",
            saveSuffixes = listOf(".json"),
        ),
        Game(
            "Citampi Stories",
            "/storage/emulated/0/Android/data/com.ikanasinproduction.cintadicitampi/files",
            isFolder = true,
            note = "Pilih file .sav di folder files game",
            pkg = "com.ikanasinproduction.cintadicitampi",
            saveSuffixes = listOf(".sav"),
        ),
        Game(
            "PC Simulator",
            "/storage/emulated/0/Android/data/com.Yiming.PC/files/saves",
            isFolder = true,
            note = "Pilih file .pc mana pun (nama scene bebas, bisa banyak slot)",
            pkg = "com.Yiming.PC",
            saveSuffixes = listOf(".pc"),
        ),
        Game(
            "Tahu Bulat",
            "/data/user/0/com.owngames.tahubulat/files",
            isFolder = true,
            note = "Data privat aplikasi — pilih file .owndata di dalamnya",
            pkg = "com.owngames.tahubulat",
            saveSuffixes = listOf(".owndata", ".own"),
        ),
        Game(
            "Food Truck Tahu Bulat",
            "/data/user/0/com.owngames.merge.food.truck.tahu.bulat.foodtruck/files",
            isFolder = true,
            note = "Pilih Datadata (save utama) atau Configdata",
            pkg = "com.owngames.merge.food.truck.tahu.bulat.foodtruck",
            extraNames = setOf("Datadata", "Configdata"),
        ),
        Game(
            "Pocong Outbreak",
            "/data/user/0/com.owngames.pocongoutbreak/files",
            isFolder = true,
            note = "Pilih save_data_rilis.owndata (format .owndata seperti Tahu Bulat)",
            pkg = "com.owngames.pocongoutbreak",
            saveSuffixes = listOf(".owndata", ".own"),
        ),
        Game(
            "Sniper 3D",
            "/data/user/0/com.fungames.sniper3d/files",
            isFolder = true,
            note = "Pilih savegame.bin (format FSD1, sudah didukung)",
            pkg = "com.fungames.sniper3d",
            saveSuffixes = listOf(".bin"),
        ),
        Game(
            "Pou",
            "/data/user/0/me.pou.app/shared_prefs",
            isFolder = true,
            note = "Pilih me.pou.app_preferences.xml (save tersimpan di SharedPreferences)",
            pkg = "me.pou.app",
            saveSuffixes = listOf(".xml"),
        ),
        Game(
            "Epic Conquest 2",
            "/storage/emulated/0/Android/data/com.GacoGames.EC2/files/offline-saves",
            isFolder = true,
            note = "Pilih berkas jurnal save (nama <SHA-256>.json — jurnal profil offline, sumber muat game; berkas .json.bak cadangan game tidak ditampilkan)",
            pkg = "com.GacoGames.EC2",
            // v1.45.1 (perbaikan katalog v1.45.0): entri
            // ini sebelumnya menunjuk folder shared_prefs
            // (PlayerPrefs) — lapis yang TERBUKTI hanya
            // snapshot keluaran yang ditulis ulang game
            // dari jurnalnya, jadi
            // memilih save dari sana hanya mengundang
            // edit yang hilang. Sumber muat game v3.2.1
            // yang sebenarnya adalah jurnal profil
            // offline di folder ini (§12): nama berkas
            // utama = SHA-256 hex AccountId + ".json".
            // Pola nama utuh berjangkar $ — berkas
            // pendamping ".json.bak" (penulisan
            // sebelumnya) TIDAK ikut tampil, dan
            // subfolder legacy-recovery/ tidak
            // ditawarkan (dirPattern null): jurnal benih
            // di dalamnya bukan save yang diedit.
            // Dukungan parse PlayerPrefs TIDAK berubah —
            // file prefs tetap bisa dibuka manual lewat
            // "Buka File Save"; yang diganti hanya
            // penunjuk katalog ini.
            filePattern = Regex("^[0-9a-f]{64}\\.json$"),
        ),
        Game(
            "GTA San Andreas",
            "/storage/emulated/0/Android_unprotected/data/com.rockstargames.gtasa/files",
            isFolder = true,
            note = "Mode Android unprotected — pilih slot GTASAsf*.b",
            pkg = "com.rockstargames.gtasa",
            saveSuffixes = listOf(".b"),
        ),
        Game(
            "Happy Mall Story",
            "/data/user/0/com.happylabs.happymall2/files",
            isFolder = true,
            note = "Pilih save.dat (save utama, bisa diedit per seksi) atau acct.bin (hanya lihat)",
            pkg = "com.happylabs.happymall2",
            extraNames = setOf("save.dat", "acct.bin"),
        ),
        Game(
            "Dragon Mania Legends",
            "/data/user/0/com.gameloft.android.AMAZ.GloftDRLAS/no_backup/dml_local",
            isFolder = true,
            note = "Pilih state_k3.bin (profil pemain) atau state_k4.bin (data sesi)",
            pkg = "com.gameloft.android.AMAZ.GloftDRLAS",
            extraNames = setOf("state_k3.bin", "state_k4.bin"),
        ),
        Game(
            "Warung Life Simulator",
            "/data/user/0/com.neopawstudio.warunglife/files",
            isFolder = true,
            note = "Pilih simpanan_1.json / simpanan_2.json / simpanan_<nomor>.json (save slot, JSON polos)",
            pkg = "com.neopawstudio.warunglife",
            // v1.26.0: HANYA file slot yang ditawarkan —
            // pola nama utuh simpanan_<angka>.json. File
            // lain di folder yang sama TIDAK cocok pola
            // ini jadi tidak ikut tampil: akun.json (sesi
            // login — jangan diedit), cadangan_sebelum_
            // cloud.txt (amplop cloud), *.bak (termasuk
            // simpanan_1.json.bak — jangkar $ menolaknya),
            // papan_cache.json, pengaturan.cfg, dll.
            filePattern = Regex("^simpanan_\\d+\\.json$"),
        ),
        Game(
            "OTR 2 – Offroad Simulator",
            "/data/user/0/com.dogbytegames.otrnext",
            isFolder = true,
            note = "Pilih filesconfig.dat (save utama) atau filesconfig.datB (cadangan) — nama file memang menyatu seperti itu dari game-nya, duduk di root folder paket; kontainer 2CFG, segel MD5 otomatis",
            pkg = "com.dogbytegames.otrnext",
            // v1.28.2 (perbaikan v1.28.0): di HP Kas
            // (bukti screenshot MT Manager 2 Des 2026)
            // save game ini adalah DUA FILE bernama
            // persis filesconfig.dat + filesconfig.datB
            // di ROOT paket — BUKAN config.dat di dalam
            // folder files/. Game rupanya menulis path
            // tanpa pemisah sehingga namanya menyatu.
            // Format persis sama, segel MD5 diverifikasi
            // dari isi. Nama persis supaya file/folder
            // lain di root paket tidak ikut tampil.
            extraNames = setOf("filesconfig.dat", "filesconfig.datB"),
        ),
        Game(
            "Homescapes",
            "/data/user/0/com.playrix.homescapes",
            isFolder = true,
            note = "Pilih SaveGame.db (save utama) — SaveGame.db.bak / SaveGame.db.buf adalah snapshot pendamping bergulir; edit yang sama otomatis disinkronkan ke keduanya saat menyimpan. File lain di folder yang sama kini juga bisa dibuka: file tracking (mtracking/ctracking/cmtracking.bin, log JSON) dan file PLXE (GameEvents.json / GlobalVars.xml / StoreProducts.json, data konfigurasi game) — keduanya file tunggal tanpa pendamping",
            pkg = "com.playrix.homescapes",
            // v1.31.0: save duduk langsung di root folder
            // data paket (inventaris dari dump
            // user), BUKAN di subfolder files/. Nama persis
            // bertiga: ketiganya save yang sama dalam tiga
            // snapshot bergulir dan terbuka dengan editor
            // yang sama (deteksi nama + validasi decode).
            // SaveGame.db.lock (0 byte) TIDAK ikut tampil.
            // v1.33.0: daftar diperluas dengan file
            // tracking (3 nama.bin — log analitik/sinkron
            // JSON + gzip) dan file PLXE (3 nama — kontainer
            // PLXE keyId 1); deteksi tetap nama persis +
            // validasi parse penuh per format di
            // HomescapesFiles, jadi file lain di folder
            // yang sama (FriendsCache.json, SettingsVars
            //.xml, cds_mount_meta.txt.lock) tetap tidak
            // ikut tampil.
            extraNames = setOf(
                "SaveGame.db", "SaveGame.db.bak", "SaveGame.db.buf",
                "mtracking.bin", "ctracking.bin", "cmtracking.bin",
                "GameEvents.json", "GlobalVars.xml", "StoreProducts.json",
            ),
        ),
        Game(
            "Hill Climb Racing 2",
            "/data/user/0/com.fingersoft.hcr2/files",
            isFolder = true,
            note = "Pilih gamestatus.bin (save utama) — wadah AES-256-CBC + protobuf, sudah didukung: koin/gem (nilai tampil), nama, level part, inventaris part tuning, editor generik. Berkas lain di folder yang sama (FSACCOUNTID, json_cache, datastore) BUKAN save dan tidak ditampilkan",
            pkg = "com.fingersoft.hcr2",
            // v1.41.0: save duduk di subfolder files/
            // folder data paket (inventaris
            //  §3 dari dump user). Nama
            // persis tunggal: gamestatus.bin adalah
            // satu-satunya berkas save; kredensial
            // FSACCOUNTID di folder yang sama adalah
            // zona jangan-sentuh (bukan data save) dan
            // file cache/datastore bukan save — semua
            // sengaja TIDAK ditampilkan. Deteksi tetap
            // nama persis + validasi dekripsi penuh di
            // Hcr2Save (magic header + AES + protobuf).
            extraNames = setOf("gamestatus.bin"),
        ),
        Game(
            "Subway Surfers",
            "/storage/emulated/0/Android/data/com.kiloo.subwaysurf/files/profile",
            isFolder = true,
            note = "Pilih SATU berkas model profil (wallet.json = dompet, characters_inventory.json = karakter, boards_inventory.json = board, user_stats.json = highscore, upgrades.json = powerup, profile_portrait.json / profile_frame.json / profile_background.json = kosmetik profil, achievements.json = lencana) — folder profil di penyimpanan eksternal, tanpa root; tiap berkas bisa diedit sendiri-sendiri",
            pkg = "com.kiloo.subwaysurf",
            // Game katalog ke-19: profil BUKAN satu
            // berkas melainkan folder profile/ berisi
            // satu berkas per model (pembungkus JSON +
            // AES-256-CBC IV nol; format TERBUKTI di
            // perangkat user,
            // §9). Hanya 9 berkas model yang didukung
            // editor yang ditampilkan (nama persis);
            // berkas identitas / sinkronisasi di folder
            // yang sama (identity.json, cloud_sync.json,
            // data_consent.json, profile_flag.json)
            // adalah zona jangan-sentuh dan model lain
            // belum didukung — semuanya sengaja TIDAK
            // ditampilkan. Deteksi tetap nama persis +
            // validasi dekripsi penuh + penanda struktur
            // di SubwaySave.parse.
            extraNames = setOf(
                "wallet.json", "characters_inventory.json",
                "boards_inventory.json", "user_stats.json",
                "upgrades.json", "profile_portrait.json",
                "profile_frame.json", "profile_background.json",
                "achievements.json",
            ),
        ),
        Game(
            "Bus Company Manager",
            "/storage/emulated/0/Android/data/com.idbsstudio.busmanager/files",
            isFolder = true,
            note = "Pilih busco_save.json (atau cadangannya busco_save_v11_backup.json) — save JSON polos di penyimpanan eksternal, tanpa root; isinya cash (Rp), reputasi, level garasi, dan progres perusahaan",
            pkg = "com.idbsstudio.busmanager",
            // Game katalog ke-20: save JsonUtility
            // (model BusCoSave Version=4) TANPA enkripsi
            // dan TANPA segel, di folder eksternal game
            // (: Load game
            // membaca JSON polos dan tidak memanggil cek
            // ledger). Deteksi nama persis + parse ketat
            // struktur di BusCoSave.parse (fail-closed).
            extraNames = setOf("busco_save.json", "busco_save_v11_backup.json"),
        ),
        Game(
            "Cooking Fever",
            "/storage/emulated/0/Android/data/com.nordcurrent.canteenhd/files/Saves",
            isFolder = true,
            note = "Pilih berkas save (0.save/1.save = utama, locs0/locs1.save = progres lokasi, gardens0/gardens1.save = kebun, tutorials0/tutorials1.save = tutorial) — folder Saves di penyimpanan eksternal, tanpa root; tiap berkas berpasangan slot dan pasangan selalu disinkronkan identik saat menyimpan",
            pkg = "com.nordcurrent.canteenhd",
            // Game katalog ke-21: save Gear/CSaveModule
            // (codec Gear, segel ganda
            // pemuat game + 8/8 berkas asli,
            //  §8 + FLAG_AUDIT §4).
            // Nama persis 4 pasang berkas: hanya kedelapan
            // nama ini yang merupakan berkas save; deteksi
            // dilanjutkan verifikasi ketat ketiga cek muat
            // game di CookingSave.parse (fail-closed), jadi
            // berkas.save asing yang segelnya tidak cocok
            // tidak terbuka sebagai Cooking Fever. Editor
            // HANYA-LIHAT untuk sekarang: field progres/
            // bintang/skor/mata uang belum terbukti dari
            // save contoh (lihat CookingSave).
            extraNames = setOf(
                "0.save", "1.save",
                "locs0.save", "locs1.save",
                "gardens0.save", "gardens1.save",
                "tutorials0.save", "tutorials1.save",
            ),
        ),
        Game(
            "Orang Susah Simulator",
            "/storage/emulated/0/Android/data/com.RioGames.OrangSusahSimulatorIndonesia/files",
            isFolder = true,
            note = "Pilih berkas save .dat (orang-susah-life-v1.dat = utama; semua slot .dat di folder ini bisa diedit) atau berkas pendamping (death-history-v1.json = riwayat kematian, cash-aid-pending.json = kwitansi bantuan) — folder eksternal game, tanpa root",
            pkg = "com.RioGames.OrangSusahSimulatorIndonesia",
            // Game katalog ke-22 (push91): save Unity
            // LifeSaveStore — magic "OSS2" + GZIP + JSON
            // profil BOM UTF-8 (format 3), life = string
            // JSON RentalGameState (
            //, dikoreksi dari save
            // asli Kas: lapisan berkas terbukti gzip,
            // path EKSTERNAL terkonfirmasi Kas — bukan
            // /data/data). Multi-slot sesuai perintah
            // Kas: pola.dat menangkap semua slot; parse
            // ketat OrangSusahSave (magic + format +
            // validasi semantik game) membuat berkas
            //.dat asing gagal-aman, bukan terbuka paksa.
            extraNames = setOf(
                "orang-susah-life-v1.dat", "orang-susah-life-v1.json",
                "death-history-v1.json", "cash-aid-pending.json",
            ),
            filePattern = Regex("^.+\\.dat$"),
        ),
        Game(
            "Plants vs. Zombies 2",
            "/storage/emulated/0/Android/data/com.ea.game.pvz2_row/files/No_Backup",
            isFolder = true,
            note = "Pilih berkas save (pp.dat / snapshot1.dat / snapshot2.dat = profil + tanaman + powerup; local_profiles = progres level per dunia; global_save_data = kontainer unlock) atau masuk subfolder CDN.<versi> untuk data game (PlantLevels / PlantMastery / PlantProperties memakai panel khusus; berkas .rton lain di folder yang sama memakai panel pohon generik) — folder eksternal game, tanpa root",
            pkg = "com.ea.game.pvz2_row",
            // Game katalog ke-23 (push92): save RTON
            // mentah + trailer "DONE" (
            //, terbukti dari save asli
            // Kas — paket perangkat ROW
            // com.ea.game.pvz2_row): trio profil
            // PlayerInfo (tanaman/powerup), data
            // lokal WorldData (level per dunia),
            // data global kontainer unlock
            // (hanya-lihat); draper_/loot = telemetri
            // penawaran + jadwal loot (hanya-lihat,
            // ditangkap pola nama di bawah).
            // global_save_data.hash ikut ditampilkan
            // supaya terlihat, tetapi SENGAJA tidak
            // dibuka sebagai PvZ 2 (deteksi nama
            // Pvz2Save tidak mengenalnya — cakupan
            // hash itu tidak terbukti).
            extraNames = setOf(
                "pp.dat", "snapshot1.dat", "snapshot2.dat",
                "local_profiles", "global_save_data",
                "global_save_data.hash",
                // Editor CDN (push95): tiga berkas data
                // game di subfolder CDN.<versi> — nama
                // persis supaya berkas.rton lain (level
                // dsb.) tidak ikut tertawar sebagai
                // editor CDN; peruteannya sendiri
                // berbasis nama persis + parse ketat
                // Pvz2Cdn.
                "PlantLevels.rton", "PlantMastery.rton",
                "PlantProperties.rton",
            ),
            // Subfolder data CDN (CDN.13.6 dsb.) boleh
            // dimasuki dari tingkat pertama pemilih
            // (push95); di dalamnya semua berkas tampil,
            // tiga nama di atas yang terbuka sebagai
            // editor CDN.
            dirPattern = Regex("^CDN\\..*"),
            filePattern = Regex("^(draper_\\d+|loot\\d+)$"),
        ),
        Game(
            "PUBG Mobile — Lihat & Ekstrak",
            "/storage/emulated/0/Android/data/com.tencent.ig/files/UE4Game/ShadowTrackerExtra/ShadowTrackerExtra/Saved/Paks",
            isFolder = true,
            note = "Penampil baca-saja: buka berkas .pak PUBG Mobile (termasuk pak di dalam OBB), lihat daftar isinya, ekstrak berkas yang dipilih ke folder Pak TOOL — berkas asli tidak diubah",
            pkg = "com.tencent.ig",
            saveSuffixes = listOf(".pak"),
            // Game katalog ke-24 (push99): ini BUKAN save
            // editor — PUBG Mobile tidak punya save lokal
            // yang diedit di sini. Entri ini adalah penampil
            // baca-saja kontainer.pak UE4 (termasuk pak
            // yang tertanam di dalam berkas OBB): user
            // melihat daftar isi pak dan mengekstrak berkas
            // pilihan ke folder Pak TOOL; berkas pak/OBB
            // asli TIDAK pernah ditulis. Karena itu
            // showGamePicker mengalihkan entri ini ke
            // showPubgPakList (bukan penjelajah folder
            // biasa), dan pengenalan berkasnya berbasis
            // MAGIC HEADER pak di parser Rust — bukan nama
            // berkas: berkas.pak yang headernya tidak
            // dikenal ditolak parser, bukan dibuka paksa.
        ),
        Game(
            "BUSSID — Lihat & Ekstrak Mod",
            "/storage/emulated/0/BUSSID",
            isFolder = true,
            note = "Penampil baca-saja: buka berkas .bussidmod (mod kendaraan & peta), lihat info header, data lapangan, tekstur, dan mesh-nya, ekstrak tekstur (PNG/KTX) dan mesh (OBJ) ke folder Bussid TOOL — berkas asli tidak diubah",
            pkg = "com.maleo.bussimulatorid",
            saveSuffixes = listOf(".bussidmod"),
            // Game katalog ke-25 (push103): sama seperti
            // PUBG di atas, ini BUKAN editor save — ini
            // penampil baca-saja berkas mod.bussidmod
            // (rantai stream NRBF BinaryFormatter, format
            // round-trip byte-identik
            // di gerbang push102). Karena itu
            // showGamePicker mengalihkan entri ini ke
            // showBussidModList (bukan penjelajah folder
            // biasa), dan pengenalan berkasnya berbasis
            // ISI: kepala NRBF + akar stream 1 wajib
            // "ModFile+Header" (BussidModFile
            //.parseHeaders), bukan nama berkas.
            // Jalur katalog menunjuk folder bersama game
            // ("/storage/emulated/0/BUSSID" — terbukti
            // dari string di dalam game sendiri, termasuk
            // konsep folder mods-nya); penampil juga
            // memindai folder data game + Unduhan, dan
            // berkas.bussidmod dari mana pun bisa dibuka
            // lewat tombol BUKA FILE SAVE.
            // filePattern ikut menerima akhiran.bak:
            // cadangan satu generasi hasil edit Tahap 2
            // (kebijakan simpan Kas 4 Des 14:16 WIB)
            // tampil sebagai entri terpisah dan bisa
            // dibuka baca-saja seperti mod biasa.
            filePattern = Regex("^.+\\.bussidmod(\\.bak)?$"),
        ),
    )

    // ===== Pemetaan berkas terbuka -> game yang sama =====
    // Fitur "Berkas Lain (Game Ini)" + daftar berkas yang
    // tampil lagi sesudah simpan (push82, perintah Kas
    // 3 Des 14:34 WIB): logika murni string supaya bisa
    // diuji harness JVM tanpa Android.

    /** Direktori induk dari [path] berkas ("" bila tak ada). */
    fun parentDir(path: String): String =
        path.trimEnd('/').substringBeforeLast('/', "")

    /**
     * Game katalog yang foldernya memuat [path] — [path]
     * boleh folder game itu sendiri, berkas langsung di
     * dalamnya, atau berkas di subfoldernya (mis. berkas
     * slot Hybrid Animals di dalam Slot_0). Bila lebih
     * dari satu folder game cocok (bersarang), yang
     * terpanjang menang. Null bila path bukan dari folder
     * game katalog mana pun.
     */
    fun gameForPath(path: String): Game? {
        val p = path.trimEnd('/')
        return GAMES
            .filter { g ->
                val gp = g.path.trimEnd('/')
                p == gp || p.startsWith("$gp/")
            }
            .maxByOrNull { it.path.trimEnd('/').length }
    }

    /**
     * Hitung berkas LAIN (selain [currentName]) yang akan
     * tampil pada daftar folder game: di tingkat pertama
     * ([rootLevel]) berlaku saringan yang sama dengan
     * penjelajah folder game (acceptsFile); di dalam
     * subfolder semua berkas tampil. Dipakai untuk
     * memutuskan apakah daftar berkas game yang sama layak
     * ditampilkan lagi sesudah simpan — game satu-berkas
     * menghasilkan 0 sehingga perilaku lama tidak berubah.
     * [entries] = pasangan (nama, isDir) isi folder.
     */
    fun countSiblingFiles(
        game: Game,
        rootLevel: Boolean,
        entries: List<Pair<String, Boolean>>,
        currentName: String,
    ): Int = entries.count { (name, isDir) ->
        !isDir && name != currentName && (!rootLevel || game.acceptsFile(name))
    }

    /**
     * Ingatan posisi scroll daftar per kunci, hidup
     * selama sesi proses: dialog daftar yang dibuka lagi
     * kembali ke posisi terakhirnya (indeks item teratas
     * + offset piksel), BUKAN mulai dari atas lagi
     * (syarat Kas 3 Des 14:34 WIB untuk daftar berkas
     * game; diterapkan ke semua dialog daftar aplikasi).
     * Posisi dijepit ke jumlah item saat dipulihkan
     * supaya daftar yang menyusut tidak melempar indeks;
     * offset hanya berlaku bila indeksnya tidak berubah.
     */
    object ScrollMemory {
        private val states = HashMap<String, Pair<Int, Int>>()

        fun save(key: String, firstVisible: Int, offsetPx: Int) {
            if (key.isEmpty() || firstVisible < 0) return
            states[key] = firstVisible to offsetPx
        }

        /** (indeks, offsetPx) tersimpan untuk [key], dijepit ke [itemCount]; null bila belum ada. */
        fun restore(key: String, itemCount: Int): Pair<Int, Int>? {
            val s = states[key] ?: return null
            if (itemCount <= 0) return null
            val pos = minOf(s.first, itemCount - 1)
            return pos to if (pos == s.first) s.second else 0
        }

        fun clear() = states.clear()
    }

    /** Pola nama folder data CDN PvZ 2 (CDN.13.6 dsb.). */
    val CDN_DIR_REGEX: Regex = Regex("^CDN\\..*")

    /**
     * True bila [path] (jalur berkas lengkap, gaya "/"
     * atau id dokumen SAF "primary:...") berada di
     * dalam folder bernama CDN.<versi> — syarat konteks
     * untuk membuka berkas.rton generik PvZ 2 (push96):
     * nama.rton saja tidak cukup, berkasnya wajib dari
     * folder CDN game.
     */
    fun isInCdnDir(path: String): Boolean {
        if (path.isBlank()) return false
        return path.split('/', ':').any { seg ->
            CDN_DIR_REGEX.matches(seg)
        }
    }
}
