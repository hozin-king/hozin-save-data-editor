package com.hozinking.tahubulatsavetool

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/** Status decrypt per entri, ditampilkan di daftar. */
enum class EntryStatus { OK, PLAIN, FAILED }

/**
 * Satu pelanggaran NILAI murni pada edit manual
 * (push96 — edit manual bebas global, perintah Kas
 * 4 Des 00:19 WIB): nilai yang diketik pengguna sah
 * secara struktur/format (berkas tetap bisa ditulis
 * dan dibaca balik) tetapi di luar rentang/aturan
 * logika game. Dipakai dialog peringatan keras saat
 * simpan; pengguna yang memutuskan Tetap Simpan/Batal.
 * Bukan parameter build: persetujuan dicatat di
 * [SaveFile.freeEditApproved].
 */
data class ManualEditIssue(
    /** Kunci entri editor (mis. "pvz2/curr/c"). */
    val key: String,
    /** Nama ramah entri untuk dialog. */
    val label: String,
    /** Nilai yang diketik pengguna (teks tampilan). */
    val value: String,
    /** Aturan/rentang yang dilanggar, bahasa manusia. */
    val rule: String,
)

/** Satu entri top-level JSON (mode objek) atau isi file utuh (mode teks). */
class SaveEntry(
    val key: String,
    /** Teks nilai JSON mentah (apa adanya dari file, tanpa spasi tambahan). */
    var rawValue: String,
    var status: EntryStatus,
    /** Teks yang sedang diedit (null = belum diedit). */
    var editedText: String? = null,
    /** True bila entri ini dikunci (mis. kunci multiplayer/sesi ToE3) — tampil saja, tidak bisa diedit. */
    val readOnly: Boolean = false,
    /** Alasan penguncian / catatan untuk detail view (null bila tidak ada). */
    val note: String? = null,
) {
    val isDirty: Boolean get() = editedText != null
    val displayName: String get() = key

    /** Cuplikan isi untuk daftar (satu baris). */
    fun snippet(): String {
        // Optimasi v1.23.0: dulu whitespace dirapikan atas
        // SELURUH rawValue (dengan Regex baru tiap panggilan)
        // baru dipotong 120 — untuk nilai raksasa (mis. ikon
        // base64 puluhan KB) tiap baris daftar yang ter-bind
        // memindai + menyalin string utuh. Kini potong dulu
        // sebatas yang mungkin tampil, baru rapikan.
        val head = if (rawValue.length > SNIPPET_HEAD)
            rawValue.substring(0, SNIPPET_HEAD) else rawValue
        return head.replace(WS_RUN, " ").take(120)
    }

    /** Teks untuk editor: objek/array di-pretty-print, primitif apa adanya. */
    fun displayText(): String {
        val t = rawValue.trim()
        return try {
            when {
                t.startsWith("{") -> JSONObject(t).toString(2)
                t.startsWith("[") -> JSONArray(t).toString(2)
                else -> t
            }
        } catch (e: Exception) {
            t
        }
    }

    companion object {
        /** Batas awal string yang diproses [snippet] (cukup untuk 120 char tampil). */
        private const val SNIPPET_HEAD = 512

        /** Pola whitespace untuk [snippet] — dibuat sekali, dipakai ulang. */
        private val WS_RUN = Regex("\\s+")

        /** Cek string bytes adalah UTF-8 valid (String biasa tidak throw). */
        fun isValidUtf8(bytes: ByteArray): Boolean {
            return try {
                Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                true
            } catch (e: CharacterCodingException) {
                false
            }
        }

        /**
         * Teks adalah satu nilai JSON utuh (objek/array/primitif), tanpa sisa.
         * JSONTokener.nextValue saja terlalu longgar (menerima `{a: }` dan
         * kata tanpa kutip), jadi objek/array di-parse ketat dengan
         * JSONObject/JSONArray, dan primitif harus berupa angka/boolean/
         * null/string ber-kutip.
         */
        fun isValidJsonValue(text: String): Boolean {
            val t = text.trim()
            if (t.isEmpty()) return false
            return try {
                when {
                    t.startsWith("{") -> {
                        JSONObject(t)
                        scanValueEnd(t, 0) == t.length
                    }
                    t.startsWith("[") -> {
                        JSONArray(t)
                        scanValueEnd(t, 0) == t.length
                    }
                    else -> {
                        val v = JSONTokener(t).nextValue()
                        val end = scanValueEnd(t, 0)
                        end > 0 && t.substring(end).isBlank() &&
                            (v is Number || v is Boolean || v == JSONObject.NULL ||
                                t.startsWith("\""))
                    }
                }
            } catch (e: Exception) {
                false
            }
        }

        /** Posisi tepat setelah satu nilai JSON yang dimulai di [start]. */
        fun scanValueEnd(s: String, start: Int): Int {
            var i = start
            while (i < s.length && s[i].isWhitespace()) i++
            if (i >= s.length) return i
            return when (s[i]) {
                '{', '[' -> {
                    val open = s[i]
                    val close = if (open == '{') '}' else ']'
                    var depth = 0
                    var inStr = false
                    var esc = false
                    while (i < s.length) {
                        val c = s[i]
                        if (inStr) {
                            if (esc) esc = false else if (c == '\\') esc = true else if (c == '"') inStr = false
                        } else {
                            when (c) {
                                '"' -> inStr = true
                                '{', '[' -> depth++
                                '}', ']' -> {
                                    depth--
                                    if (depth == 0) return i + 1
                                }
                            }
                        }
                        i++
                    }
                    i
                }
                '"' -> {
                    i++
                    var esc = false
                    while (i < s.length) {
                        val c = s[i]
                        if (esc) esc = false else if (c == '\\') esc = true else if (c == '"') return i + 1
                        i++
                    }
                    i
                }
                else -> {
                    while (i < s.length && !s[i].isWhitespace() && s[i] != ',' && s[i] != '}' && s[i] != ']') i++
                    i
                }
            }
        }
    }
}

/** Isi file save yang sedang dibuka (disimpan di memori selama aplikasi jalan). */
class SaveFile(
    val fileName: String,
    /** Nama key.own yang dipakai (mis. walaidwjss2.own untuk.owndata). */
    val keyName: String,
    val entries: List<SaveEntry>,
    /** True bila plaintext adalah objek JSON (entri = key top-level). */
    val isJsonObject: Boolean,
    /** True bila ini file Citampi (.sav): plaintext = array {key,value}. */
    val isCitampi: Boolean = false,
    /** True bila ini file Sniper 3D (.bin FSD1): dokumen {"Version":..,"root":{...}}. */
    val isSniper: Boolean = false,
    /** Field Version dokumen Sniper (dipakai saat rakit ulang). */
    val sniperVersion: Int = 0,
    /** True bila ini file Pocong Outbreak (.owndata beta/rilis): key mentah, arti field belum dipetakan. */
    val isPocong: Boolean = false,
    /** Dokumen PlayerPrefs Truckers of Europe 3 (null bila bukan file itu) — dipakai saat rakit ulang. */
    val toe3Doc: Toe3Prefs.Document? = null,
    /** Dokumen SharedPreferences XML 2048 view<N>.xml (null bila bukan file itu) — dipakai saat rakit ulang. */
    val game2048Doc: Toe3Prefs.Document? = null,
    /** True bila ini file Servis Jaya (teks SJE1:): plaintext = objek JSON save. */
    val isServisJaya: Boolean = false,
    /** True bila ini file PC Simulator (.pc): plaintext = dua dokumen JSON dipisah newline. */
    val isPcSimulator: Boolean = false,
    /** Indeks entri pertama dokumen content PC Simulator (entri sebelumnya = gameData). */
    val pcContentStart: Int = 0,
    /** Dokumen biner GTA SA mobile (.b) (null bila bukan file itu) — dipakai saat rakit ulang. */
    val gtaSaDoc: GtaSaSave.Doc? = null,
    /** Dokumen biner Hybrid Animals (null bila bukan file itu) — dipakai saat rakit ulang. */
    val hybridDoc: HybridAnimalsSave.Doc? = null,
    /** Operasi terstruktur tertahan Hybrid Animals (pola subwayOps) — diterapkan saat rakit ulang. */
    val hybridOps: List<HybridAnimalsSave.Op> = emptyList(),
    /** Dokumen Criminal Case (null bila bukan file itu) — akar objek/array untuk rakit ulang. */
    val criminalCaseDoc: CriminalCaseCrypto.Doc? = null,
    /** Dokumen biner SimCity BuildIt (0.pb) (null bila bukan file itu) — dipakai saat rakit ulang. */
    val simCityDoc: SimCitySave.Doc? = null,
    /** Dokumen protobuf generik SimCity (file.pb selain 0.pb) — dipakai saat rakit ulang. */
    val simCityPbDoc: SimCityPb.Doc? = null,
    /** True bila ini file "ids" SimCity (teks ASCII pola id pemain). */
    val isSimCityIds: Boolean = false,
    /** Dokumen EC2 (PlayerPrefs XML ter-obfuscate) — null bila bukan file EC2. */
    val ec2Doc: Ec2Save.Doc? = null,
    /** Dokumen Pou (SharedPreferences XML + checksum MD5) — null bila bukan file Pou. */
    val pouDoc: PouSave.Document? = null,
    /** Dokumen Happy Mall Story (save.dat) — null bila bukan file itu. */
    val happyMallDoc: HappyMallSave.Doc? = null,
    /** Isi acct.bin Happy Mall Story (struct mentah 296 byte) — null bila bukan file itu. */
    val happyMallAcct: ByteArray? = null,
    /** Dokumen Dragon Mania Legends (state_k3.bin / state_k4.bin) — null bila bukan file itu. */
    val dmlDoc: DmlSave.Doc? = null,
    /** True bila JSON DML bukan objek top-level (satu entri utuh "dmlJson"). */
    val dmlSingleEntry: Boolean = false,
    /** Dokumen Warung Life Simulator (simpanan_<n>.json, segmen mentah) — null bila bukan file itu. */
    val warungDoc: WarungLifeSave.Doc? = null,
    /** Dokumen Bus Company Manager (busco_save.json, JSON polos) — null bila bukan file itu. */
    val buscoDoc: BusCoSave.Doc? = null,
    /** Dokumen appdata.i3d SimCity BuildIt (Adler-32 + payload) — null bila bukan file itu. */
    val i3dDoc: I3dSave.Doc? = null,
    /** Dokumen OTR 2 (config.dat, segel MD5) — null bila bukan file itu. */
    val otrDoc: OtrSave.Doc? = null,
    /** Dokumen Homescapes (SaveGame.db, JSON + XOR keystream) — null bila bukan file itu. */
    val homescapesDoc: HomescapesSave.Doc? = null,
    /** Dokumen tracking Homescapes (mtracking/ctracking/cmtracking.bin, JSON + gzip) — null bila bukan file itu. */
    val homescapesTrackingDoc: HomescapesFiles.TrackingDoc? = null,
    /** Dokumen PLXE Homescapes (GameEvents.json / GlobalVars.xml / StoreProducts.json) — null bila bukan file itu. */
    val homescapesPlxeDoc: HomescapesFiles.PlxeDoc? = null,
    /**
     * Perpindahan tata letak kota SimCity yang tertahan
     * (v1.32.0, Editor Tata Letak Kota): id instans ->
     * anchor (x, y) tujuan. Diterapkan SimCityLayout saat
     * rakit ulang. Moves editor manual divalidasi ulang
     * penuh di sana (gagal = simpan ditolak); moves hasil
     * IMPOR berkas diterapkan apa adanya bila
     * [simCityLayoutMovesUnvalidated] true (v1.36.0).
     * Kosong = tidak ada perpindahan.
     */
    val simCityLayoutMoves: Map<Long, Pair<Int, Int>> = emptyMap(),
    /**
     * Suntik semua item SimCity tertahan (v1.35.0):
     * saat rakit ulang, seluruh item katalog (626)
     * di-set tepat 999 di inventaris doc12 f11 oleh
     * SimCitySave.build — item di luar katalog tidak
     * disentuh.
     */
    val simCityInjectAllItems: Boolean = false,
    /**
     * Buka semua area ekspansi SimCity tertahan
     * (v1.35.0): grup area doc13 f10/f11 diganti
     * himpunan lengkap 1..132 saat rakit ulang oleh
     * SimCitySave.build. Parameter terakhir
     * konstruktor.
     */
    val simCityOpenAllAreas: Boolean = false,
    /**
     * Penanda asal moves tata letak (v1.36.0): true =
     * [simCityLayoutMoves] yang sedang tertahan berasal
     * dari IMPOR berkas tata letak, sehingga
     * SimCityLayout.planReplacements menerapkannya TANPA
     * validasi posisi (perintah Kas 2 Des 09:05 WIB —
     * validasi impor menolak 48 dari 54 langkah pemulihan
     * kotanya). false = moves dari editor manual, tetap
     * tervalidasi penuh.
     */
    val simCityLayoutMovesUnvalidated: Boolean = false,
    /**
     * Kapasitas Gudang Kota SimCity tertahan (v1.37.0,
     * menggantikan penanda gabungan v1.35.0): nilai yang
     * ditulis ke doc12 f22 saat rakit ulang; null = tidak
     * ada aksi tertahan. Gudang Material tidak lagi lewat
     * angka (f225 terbukti turunan) — lihat
     * [simCityMaterialStorageMax].
     */
    val simCityCityStorageCapacity: Long? = null,
    /**
     * Bangunan langka SimCity tertahan (v1.37.0): daftar
     * bangunan langka (kurasi + tambahan + eksklusif Pas
     * musim 75) di-set tepat 99 di inventaris saat rakit
     * ulang oleh SimCitySave.build.
     */
    val simCityRareBuildings: Boolean = false,
    /**
     * Gudang Material maksimal SimCity tertahan
     * (v1.37.0): entitas Gudang Material dinaikkan ke
     * tier L97 (kapasitas turunan 596) saat rakit ulang.
     */
    val simCityMaterialStorageMax: Boolean = false,
    /**
     * Menara Vu maksimal SimCity tertahan (v1.37.0):
     * entitas Vu ke bentuk L18 + konten pendamping, 11
     * item Vu tepat 999, Poin Vu dipaksa 9999 saat rakit
     * ulang oleh SimCitySave.build.
     */
    val simCityVuTowerMax: Boolean = false,
    /**
     * Kartu perang maksimal SimCity tertahan (v1.37.0):
     * lima kartu perang bernama doc12 f96.5 di-set ke
     * nilai 5 saat rakit ulang.
     */
    val simCityWarCardsMax: Boolean = false,
    /**
     * Buka Pas Wali Kota SimCity tertahan (v1.37.0):
     * poin pas dipaksa 99.999 + kandidat premium doc12
     * f137.f7 = 2 saat rakit ulang.
     */
    val simCityMayorPassOpen: Boolean = false,
    /**
     * Item Vu 999 SimCity tertahan (v1.37.0): 11 item
     * Vu di-set tepat 999 saat rakit ulang. Terpisah
     * dari [simCityVuTowerMax] karena templat "Sesuai
     * Spesifikasi" memaksimalkan menara TANPA item Vu.
     */
    val simCityVuItems999: Boolean = false,
    /**
     * Perpindahan tata letak REGION SimCity yang
     * tertahan (v1.38.0): pasangan [simCityLayoutMoves]
     * untuk dokumen kota kedua doc13 f40 (Region
     * Limestone Cliffs). Mesinnya sama persis
     * (SimCityLayout dengan target region); identitas
     * pemainnya sama. Kosong = tidak ada perpindahan
     * region.
     */
    val simCityRegionLayoutMoves: Map<Long, Pair<Int, Int>> = emptyMap(),
    /**
     * Penanda asal moves region (v1.38.0): true =
     * moves region berasal dari IMPOR berkas (diterapkan
     * tanpa validasi posisi, pola v1.36.0).
     */
    val simCityRegionLayoutMovesUnvalidated: Boolean = false,
    /**
     * Gudang Omega maksimal SimCity tertahan
     * (v1.38.0): entitas Future_Storage dinaikkan ke
     * tier L47 (kapasitas turunan 245) saat rakit
     * ulang. Hanya ditahan bila bangunannya ada —
     * jalur tanpa bangunan menahan itemnya saja.
     */
    val simCityOmegaStorageMax: Boolean = false,
    /**
     * Item Omega 999 SimCity tertahan (v1.38.0): 10
     * item Omega di-set tepat 999 saat rakit ulang
     * (tombol Gudang Omega Maksimal + templat Sultan
     * Penuh).
     */
    val simCityOmegaItems999: Boolean = false,
    /**
     * Energi Perang Penuh SimCity tertahan (v1.40.0):
     * energi sesi perang doc12 f96.49.7 di-set sama
     * dengan maksimumnya f49.8 saat rakit ulang.
     */
    val simCityWarEnergyFull: Boolean = false,
    /**
     * Pas Vu Maksimal (Percobaan) SimCity tertahan
     * (v1.40.0): f3 semua record kerusakan monster
     * doc12 f96.52 di-set 9999 saat rakit ulang —
     * hipotesis INDIKASI progres Pas Vu.
     */
    val simCityVuPassMax: Boolean = false,
    /**
     * Semua Jalan Maksimal SimCity tertahan (v1.40.0):
     * segmen jalan biasa (Road1..Road6) di grup kota
     * f10 + region f40 dinaikkan ke Road7 saat rakit
     * ulang; keluarga tol/pintu masuk tidak diubah.
     */
    val simCityAllRoadsMax: Boolean = false,
    /**
     * Tag FraudUser → NonFraudUser (Percobaan)
     * SimCity tertahan (v1.52.0): daun tag segmentasi
     * doc15 f33 ditulis ulang saat rakit ulang —
     * kosmetik lokal pada cache klasifikasi server,
     * BUKAN penghapus flag (lihat SimCitySave.build).
     */
    val simCityTagRewrite: Boolean = false,
    /**
     * Perpindahan segmen jalan Ibu Kota tertahan
     * (v1.40.0, format tata letak v2): indeks segmen ->
     * koordinat ujung baru. Kosong = tidak ada segmen
     * berpindah. Pasangan region-nya
     * [simCityRegionRoadMoves].
     */
    val simCityRoadMoves: Map<Int, SimCityLayout.RoadMove> = emptyMap(),
    /** Perpindahan segmen jalan REGION tertahan (v1.40.0) — pasangan [simCityRoadMoves] untuk doc13 f40. */
    val simCityRegionRoadMoves: Map<Int, SimCityLayout.RoadMove> = emptyMap(),
    /**
     * Bangunan tambahan Ibu Kota tertahan (v1.40.0):
     * entitas baru diklon dari donor sejenis saat rakit
     * ulang, id instans mengikuti penghitung f13.
     */
    val simCityLayoutAdds: List<SimCityLayout.LayoutAdd> = emptyList(),
    /** Bangunan tambahan REGION tertahan (v1.40.0) — pasangan [simCityLayoutAdds] untuk doc13 f40. */
    val simCityRegionLayoutAdds: List<SimCityLayout.LayoutAdd> = emptyList(),
    /**
     * Dokumen Hill Climb Racing 2 (gamestatus.bin,
     * wadah AES-256-CBC + protobuf) — null bila bukan
     * file itu (v1.41.0, game katalog ke-18).
     */
    val hcr2Doc: Hcr2Save.Doc? = null,
    /**
     * Dokumen jurnal profil offline EC2 (berkas
     * offline-saves, JSON + checksum SHA-256) — null
     * bila bukan file itu (v1.45.0).
     */
    val ec2JournalDoc: Ec2Journal.Doc? = null,
    /**
     * Dokumen model profil Subway Surfers (satu berkas
     * model di folder profile/, pembungkus JSON +
     * AES-256-CBC IV nol) — null bila bukan file itu
     * (game katalog ke-19).
     */
    val subwayDoc: SubwaySave.Doc? = null,
    /**
     * Operasi Subway tertahan dari tombol wadah aksi
     * (buka-semua / pilih aktif / pasang lencana):
     * diterapkan SubwaySave.build saat rakit ulang.
     * Parameter TERAKHIR konstruktor. Kosong = tidak
     * ada operasi tertahan.
     */
    val subwayOps: List<SubwaySave.Op> = emptyList(),
    /**
     * Dokumen Cooking Fever (berkas folder Saves
     * eksternal, codec Gear/CSaveModule: XOR masker +
     * segel ganda gear_hash) — null bila bukan file
     * itu (game katalog ke-21). Satu field TERBUKTI
     * bisa diedit: Level Akun pada berkas MAIN (lihat
     * CookingSave); sisanya hanya-lihat.
     */
    val cookingDoc: CookingSave.Doc? = null,
    /**
     * Dokumen Orang Susah Simulator (berkas folder
     * eksternal game, magic OSS2 + gzip + JSON profil;
     * game katalog ke-22, push91) — null bila bukan
     * file itu. Lihat [OrangSusahSave].
     */
    val orangSusahDoc: OrangSusahSave.Doc? = null,
    /**
     * Operasi Orang Susah tertahan dari tombol aksi
     * (nol-kan utang, pinjol lunas, bersihkan polisi,
     * Batu Bacan, tambah item) — diterapkan oleh
     * [OrangSusahSave.build] sesudah edit entri.
     * Parameter TERAKHIR konstruktor. Kosong = tidak
     * ada operasi tertahan.
     */
    val orangSusahOps: List<OrangSusahSave.Op> = emptyList(),
    /**
     * Dokumen save Plants vs. Zombies 2 terurai
     * (pohon RTON + byte asli; folder eksternal
     * No_Backup, magic RTON + trailer DONE; game
     * katalog ke-23, push92) — null bila bukan file
     * itu. Lihat [Pvz2Save].
     */
    val pvz2Doc: Pvz2Save.Doc? = null,
    /**
     * Operasi PvZ 2 tertahan dari tombol aksi
     * (selesaikan dunia, level tanaman massal,
     * powerup massal) — diterapkan oleh
     * [Pvz2Save.build] sesudah edit entri. Kosong =
     * tidak ada operasi tertahan.
     */
    val pvz2Ops: List<Pvz2Save.Op> = emptyList(),
    /**
     * Dokumen data CDN Plants vs. Zombies 2 terurai
     * (PlantLevels/PlantMastery/PlantProperties.rton
     * dari folder CDN.<versi> di No_Backup; dialek RTON
     * CDN — lihat [Pvz2Cdn]) — null bila bukan file
     * itu. Parameter TERAKHIR konstruktor (push95).
     */
    val pvz2CdnDoc: Pvz2Cdn.Doc? = null,
    /**
     * Operasi Paket Tempur CDN tertahan dari tombol
     * aksi — diterapkan oleh
     * [Pvz2Cdn.build]/[Pvz2Cdn.buildGeneric] bersama
     * edit entri. Kosong = tidak ada operasi tertahan.
     * Parameter terakhir konstruktor sejak push97;
     * semua situs salin MainActivity wajib membawanya
     * (audit rantai push97).
     */
    val pvz2CdnOps: List<Pvz2Cdn.BattleOp> = emptyList(),
) {
    /** True bila ini file PlayerPrefs XML Truckers of Europe 3. */
    val isToe3: Boolean get() = toe3Doc != null

    /** True bila ini file SharedPreferences XML 2048 (view<N>.xml). */
    val isGame2048: Boolean get() = game2048Doc != null

    /** True bila ini file GTA San Andreas mobile (.b). */
    val isGtaSa: Boolean get() = gtaSaDoc != null

    /** True bila ini file Hybrid Animals (SingleFile biner). */
    val isHybridAnimals: Boolean get() = hybridDoc != null

    /** True bila ini file Criminal Case (base64 AES-256-CBC, kunci blank.png). */
    val isCriminalCase: Boolean get() = criminalCaseDoc != null

    /** True bila ini file save utama SimCity BuildIt (0.pb, gzip+protobuf). */
    val isSimCity: Boolean get() = simCityDoc != null

    /** True bila ini file.pb SimCity BuildIt selain 0.pb (protobuf generik). */
    val isSimCityPb: Boolean get() = simCityPbDoc != null

    /** True bila ini file save Epic Conquest 2 (PlayerPrefs XML ter-obfuscate). */
    val isEc2: Boolean get() = ec2Doc != null

    /** True bila ini file jurnal profil offline EC2 (offline-saves). */
    val isEc2Journal: Boolean get() = ec2JournalDoc != null

    /** True bila ini file save Pou (SharedPreferences me.pou.app_preferences.xml). */
    val isPou: Boolean get() = pouDoc != null

    /** True bila ini file save.dat Happy Mall Story (XOR + zlib + SHA-256). */
    val isHappyMall: Boolean get() = happyMallDoc != null

    /** True bila ini file acct.bin Happy Mall Story (struct mentah, hanya lihat). */
    val isHappyMallAcct: Boolean get() = happyMallAcct != null

    /** True bila ini file state_k3.bin / state_k4.bin Dragon Mania Legends. */
    val isDml: Boolean get() = dmlDoc != null

    /** True bila ini file simpanan_<n>.json Warung Life Simulator (JSON polos). */
    val isWarungLife: Boolean get() = warungDoc != null
    val isBusCo: Boolean get() = buscoDoc != null

    /** True bila ini file appdata.i3d SimCity BuildIt (token instal, hanya lihat). */
    val isI3d: Boolean get() = i3dDoc != null

    /** True bila ini file config.dat / config.datB OTR 2 (kontainer 2CFG + segel MD5). */
    val isOtr: Boolean get() = otrDoc != null

    /** True bila ini file SaveGame.db Homescapes (JSON DataStore + NUL, XOR keystream 731 byte). */
    val isHomescapes: Boolean get() = homescapesDoc != null

    /** True bila ini file tracking Homescapes (mtracking/ctracking/cmtracking.bin, JSON + gzip). */
    val isHomescapesTracking: Boolean get() = homescapesTrackingDoc != null

    /** True bila ini file PLXE Homescapes (GameEvents.json / GlobalVars.xml / StoreProducts.json). */
    val isHomescapesPlxe: Boolean get() = homescapesPlxeDoc != null

    /** True bila ini file gamestatus.bin Hill Climb Racing 2 (wadah AES + protobuf). */
    val isHcr2: Boolean get() = hcr2Doc != null

    /** True bila ini berkas model profil Subway Surfers (pembungkus JSON + AES-256-CBC). */
    val isSubway: Boolean get() = subwayDoc != null

    /** True bila ini berkas folder Saves Cooking Fever (codec Gear, segel ganda gear_hash). */
    val isCooking: Boolean get() = cookingDoc != null

    /** True bila ini berkas Orang Susah Simulator (OSS2+gzip / riwayat / kwitansi). */
    val isOrangSusah: Boolean get() = orangSusahDoc != null

    /**
     * Persetujuan edit manual bebas Orang Susah (push94,
     * aturan Kas 3 Des 21:52 WIB): disetel MainActivity pada
     * instance yang sedang dibuka SESUDAH Kas menyetujui
     * dialog peringatan keras untuk edit di luar rentang.
     * True = [toPlainBytes] membangun Orang Susah dengan
     * rentang longgar (struktural tetap fail-closed).
     * Bukan parameter konstruktor: salinan berkas (pola
     * with*Ops) kembali ke false — arah aman.
     */
    var orangSusahFreeEdit: Boolean = false

    /**
     * Persetujuan edit manual bebas GLOBAL (push96,
     * perluasan perintah Kas 4 Des 00:19 WIB ke SEMUA
     * game): disetel MainActivity sesudah pengguna
     * menyetujui dialog peringatan keras atas daftar
     * [manualEditIssues]. True = cabang build Cooking
     * Fever / BusCo / PvZ 2 / SimCity di [toPlainBytes]
     * berjalan mode longgar (rentang nilai dilewati;
     * integritas struktural/format tetap fail-closed).
     * Orang Susah mempertahankan bendera khususnya
     * ([orangSusahFreeEdit], push94) — pola sama.
     * Bukan parameter konstruktor: salinan kembali ke
     * false — arah aman.
     */
    var freeEditApproved: Boolean = false

    /**
     * Daftar pelanggaran NILAI murni dari edit manual
     * yang sedang tertahan (belum disimpan), lintas
     * game yang cabangnya punya validasi rentang nilai:
     * Cooking Fever (level akun), BusCo (nama
     * perusahaan), PvZ 2 (mata uang/level/paket/
     * mastery/power-up + gerbang mastery), SimCity
     * (nama kota/bio/ID akun). Orang Susah punya
     * pemindai sendiri (OrangSusahSave.rangeViolations)
     * dan tidak digandakan di sini. Kosong = tidak ada
     * yang perlu diperingatkan.
     */
    fun manualEditIssues(): List<ManualEditIssue> {
        val out = ArrayList<ManualEditIssue>()
        if (isCooking) {
            val e = entries.firstOrNull { it.key == "cooking/levelAkun" }
            if (e != null && e.isDirty) {
                val text = (e.editedText ?: e.rawValue).trim()
                val v = text.toIntOrNull()
                if (v != null &&
                    (v < CookingSave.ACCOUNT_LEVEL_MIN ||
                        v > CookingSave.ACCOUNT_LEVEL_MAX)
                ) {
                    out += ManualEditIssue(
                        e.key, "Level Akun", text,
                        "wajarnya ${CookingSave.ACCOUNT_LEVEL_MIN}–" +
                            "${CookingSave.ACCOUNT_LEVEL_MAX}",
                    )
                }
            }
        }
        if (isBusCo) {
            val edits = LinkedHashMap<String, String>()
            for (e in entries) {
                if (e.isDirty && e.key.startsWith("busco/")) {
                    edits[e.key.removePrefix("busco/")] =
                        e.editedText ?: e.rawValue
                }
            }
            out += BusCoSave.manualEditIssues(edits)
        }
        val pvz2 = pvz2Doc
        if (pvz2 != null) {
            val edits = LinkedHashMap<String, String>()
            for (e in entries) {
                if (e.isDirty && e.key.startsWith("pvz2/")) {
                    edits[e.key] = e.editedText ?: e.rawValue
                }
            }
            if (edits.isNotEmpty()) {
                out += Pvz2Save.manualEditIssues(pvz2, edits)
            }
        }
        val sc = simCityDoc
        if (sc != null) {
            fun strOf(key: String): String? {
                val e = entries.firstOrNull { it.key == key }
                    ?: return null
                if (!e.isDirty) return null
                val text = (e.editedText ?: e.rawValue).trim()
                return try {
                    JSONTokener(text).nextValue() as? String
                } catch (ex: Exception) {
                    null
                }
            }
            val cityName = strOf("scCityName")
            if (cityName != null &&
                (cityName.isEmpty() || cityName.length > 40)
            ) {
                out += ManualEditIssue(
                    "scCityName", "Nama kota SimCity", cityName,
                    "wajarnya 1–40 karakter",
                )
            }
            val bio = strOf("scBio")
            if (bio != null && bio.length > 200) {
                out += ManualEditIssue(
                    "scBio", "Bio pemain SimCity",
                    if (bio.length > 60) bio.substring(0, 60) + "…" else bio,
                    "wajarnya maks 200 karakter",
                )
            }
            val idEntry = entries.firstOrNull { it.key == "scPlayerId" }
            if (idEntry != null && idEntry.isDirty) {
                val text = (idEntry.editedText ?: idEntry.rawValue).trim()
                val v = text.toLongOrNull()
                if (v != null && v <= 0) {
                    out += ManualEditIssue(
                        "scPlayerId", "ID Akun SimCity", text,
                        "ID akun wajarnya lebih dari 0",
                    )
                }
            }
        }
        return out
    }

    /** True bila ini berkas save Plants vs. Zombies 2 (RTON mentah + trailer DONE). */
    val isPvz2: Boolean get() = pvz2Doc != null

    /** True bila ini berkas data CDN Plants vs. Zombies 2 (push95). */
    val isPvz2Cdn: Boolean get() = pvz2CdnDoc != null

    fun decryptSummary(): String {
        val ok = entries.count { it.status == EntryStatus.OK }
        val fail = entries.count { it.status == EntryStatus.FAILED }
        return if (isJsonObject) {
            "Total ${entries.size} entri — decrypt OK: $ok, gagal: $fail"
        } else {
            "File teks (${entries.size} entri) — decrypt OK"
        }
    }

    /** Rakit ulang plaintext dari entri (byte-identik bila tidak ada edit). */
    fun toPlainBytes(): ByteArray {
        val toe3 = toe3Doc
        if (toe3 != null) {
            // Nilai editor = teks ter-decode (string) / teks angka
            // (int/float); build meng-encode ulang string dan memakai
            // baris mentah asli untuk entri yang tidak diedit.
            val values = entries.map { it.editedText ?: it.rawValue }
            return Toe3Prefs.build(toe3, values)?.toByteArray(Charsets.UTF_8)
                ?: throw IllegalStateException("Toe3 rebuild gagal")
        }
        val g2048 = game2048Doc
        if (g2048 != null) {
            // 2048: hanya entri int/long/boolean (tanpa string) — nilai
            // editor dipakai apa adanya; baris mentah asli untuk entri
            // yang tidak diedit (byte-identik).
            val values = entries.map { it.editedText ?: it.rawValue }
            return Toe3Prefs.build(g2048, values)?.toByteArray(Charsets.UTF_8)
                ?: throw IllegalStateException("2048 rebuild gagal")
        }
        val ec2 = ec2Doc
        if (ec2 != null) {
            // EC2: entri tidak diedit memakai baris mentah asli;
            // yang diedit di-encrypt ulang (trailer dipertahankan).
            val edited = entries.map { it.editedText }
            return Ec2Save.build(ec2, edited)?.toByteArray(Charsets.UTF_8)
                ?: throw IllegalStateException("EC2 rebuild gagal")
        }
        val ec2j = ec2JournalDoc
        if (ec2j != null) {
            // Jurnal offline EC2: hanya entri bundel yang bisa
            // berubah (ditahan tombol aksi jurnal); build
            // membedah teks asli — bundel Latest diganti,
            // Fingerprint diregenerasi, checksum dihitung
            // ulang; byte lain dipertahankan persis.
            val editedBundle = entries
                .firstOrNull { it.key == Ec2Journal.ENTRY_BUNDLE }?.editedText
            return Ec2Journal.build(ec2j, editedBundle)?.toByteArray(Charsets.UTF_8)
                ?: throw IllegalStateException("EC2 journal rebuild gagal")
        }
        val pou = pouDoc
        if (pou != null) {
            // Pou: nilai apa adanya (escape XML); checksum MD5
            // dihitung ulang di dalam build bila state diedit.
            val edited = entries.map { it.editedText }
            return PouSave.build(pou, edited)?.toByteArray(Charsets.UTF_8)
                ?: throw IllegalStateException("Pou rebuild gagal")
        }
        val cc = criminalCaseDoc
        if (cc != null) {
            // Criminal Case: nilai editor = teks JSON per entri
            // menurut urutan dokumen (field objek / elemen
            // array); buildPlain merakit ulang dokumennya —
            // byte-identik bila tidak ada edit.
            val keys = entries.map { it.key }
            val values = entries.map { it.editedText ?: it.rawValue }
            return CriminalCaseCrypto.buildPlain(cc, keys, values)
        }
        val sc = simCityDoc
        if (sc != null) {
            // SimCity BuildIt: nilai editor = teks angka dompet
            // (dokumen tipe 12) + info kota (dokumen tipe 13;
            // nama sebagai string JSON ber-kutip); build
            // merakit ulang file.pb utuh (payload + gzip +
            // trailer) dari byte asli — payload tanpa edit
            // byte-identik. Sejak v1.27.0 segel HMAC-SHA1
            // dihitung ulang di dalam build memakai
            // SaveStore.simCitySealKey; kunci null -> build
            // melempar IllegalStateException (simpan ditolak).
            fun longEntry(key: String): Long {
                val e = entries.firstOrNull { it.key == key }
                    ?: throw IllegalStateException("Entri $key hilang")
                val text = (e.editedText ?: e.rawValue).trim()
                return text.toLongOrNull()
                    ?: throw IllegalStateException("Nilai $key bukan angka: $text")
            }
            // Varian toleran untuk entri opsional (v1.37.0:
            // penghitung musiman f101 dsb.) — entri yang
            // tidak dibuat saat parse memakai nilai parse
            // dokumen sebagai cadangan.
            fun longEntryOr(key: String, fallback: Long): Long {
                val e = entries.firstOrNull { it.key == key } ?: return fallback
                val text = (e.editedText ?: e.rawValue).trim()
                return text.toLongOrNull()
                    ?: throw IllegalStateException("Nilai $key bukan angka: $text")
            }
            fun stringEntry(key: String): String {
                val e = entries.firstOrNull { it.key == key }
                    ?: throw IllegalStateException("Entri $key hilang")
                val text = (e.editedText ?: e.rawValue).trim()
                return try {
                    JSONTokener(text).nextValue() as String
                } catch (ex: Exception) {
                    throw IllegalStateException("Nilai $key bukan string JSON ber-kutip: $text")
                }
            }
            // Varian toleran untuk entri string opsional
            // (v1.38.0: nama kota + bio — entrinya hanya
            // dibuat bila field sumbernya ada di file).
            fun stringEntryOr(key: String, fallback: String): String {
                val e = entries.firstOrNull { it.key == key } ?: return fallback
                val text = (e.editedText ?: e.rawValue).trim()
                return try {
                    JSONTokener(text).nextValue() as String
                } catch (ex: Exception) {
                    throw IllegalStateException("Nilai $key bukan string JSON ber-kutip: $text")
                }
            }
            // Edit penghitung f101 generik (v1.38.0):
            // entri "scCounter/<id>" -> nilai baru per id
            // record. Record Token Cahaya + Poin Pas
            // tidak punya entri scCounter (entri khusus
            // masing-masing), jadi tidak ada tumpang
            // tindih penulis.
            val counterEdits = LinkedHashMap<String, Long>()
            for (e in entries) {
                if (!e.key.startsWith("scCounter/")) continue
                counterEdits[e.key.substring("scCounter/".length)] = longEntry(e.key)
            }
            val inv = ArrayList<Pair<Long, Long>>()
            val hadTickets = sc.inventory.any {
                it.first == SimCitySave.GOLDEN_TICKET_HASH
            }
            for (e in entries) {
                // Tiket Emas (v1.37.0): entri khusus
                // scGoldenTickets menyumbang nilai inventaris
                // hash GoldenTicket di posisi daftarnya
                // (parse menaruhnya persis di posisi entri
                // f11 aslinya). Entri perawan (tidak diedit)
                // pada file yang memang tidak punya tiket
                // tidak menyumbang apa pun — rakit ulang
                // tanpa edit harus byte-identik.
                if (e.key == "scGoldenTickets") {
                    if (e.isDirty || hadTickets) {
                        inv.add(SimCitySave.GOLDEN_TICKET_HASH to longEntry(e.key))
                    }
                    continue
                }
                if (!e.key.startsWith("scItem/")) continue
                val idPart = e.key.substring("scItem/".length)
                val hash = if (idPart.startsWith("#")) {
                    idPart.substring(1).toLongOrNull()
                        ?: throw IllegalStateException("Hash entri ${e.key} tidak valid")
                } else {
                    SimCitySave.djb2(idPart)
                }
                inv.add(hash to longEntry(e.key))
            }
            // Tata letak kota (v1.32.0): perpindahan tertahan
            // diubah menjadi replacement grup kota doc13 oleh
            // SimCityLayout. Moves editor manual divalidasi
            // ulang penuh (fail-closed: validasi gagal ->
            // pengecualian -> simpan ditolak, file tidak
            // ditulis); moves hasil impor berkas diterapkan
            // apa adanya sejak v1.36.0
            // (simCityLayoutMovesUnvalidated).
            // Region (v1.38.0): moves dokumen kota kedua
            // doc13 f40 dihitung dengan mesin yang sama
            // dan digabung ke daftar replacement yang
            // sama — span simpul f10 dan f40 tidak
            // tumpang tindih (dua field top-level doc13
            // yang berbeda), dan splice di SimCitySave
            // mengurutkannya.
            val layoutReplacements = ArrayList<Pair<Pair<Int, Int>, ByteArray>>()
            if (simCityLayoutMoves.isNotEmpty() || simCityRoadMoves.isNotEmpty() ||
                simCityLayoutAdds.isNotEmpty()
            ) {
                layoutReplacements.addAll(
                    SimCityLayout.planReplacements(
                        sc, simCityLayoutMoves, simCityLayoutMovesUnvalidated,
                        roadMoves = simCityRoadMoves,
                        adds = simCityLayoutAdds,
                    )
                )
            }
            if (simCityRegionLayoutMoves.isNotEmpty() ||
                simCityRegionRoadMoves.isNotEmpty() || simCityRegionLayoutAdds.isNotEmpty()
            ) {
                layoutReplacements.addAll(
                    SimCityLayout.planReplacements(
                        sc, simCityRegionLayoutMoves,
                        simCityRegionLayoutMovesUnvalidated,
                        region = true,
                        roadMoves = simCityRegionRoadMoves,
                        adds = simCityRegionLayoutAdds,
                    )
                )
            }
            return SimCitySave.build(
                sc,
                longEntry("scSimoleons"), longEntry("scSimCash"),
                longEntry("scGoldenKeys"),
                stringEntry("scPlayerName"),
                longEntry("scXp"), longEntry("scLevel"),
                longEntry("scHappiness"), longEntry("scPopulation"),
                longEntry("scCapacity"),
                inv,
                SaveStore.simCitySealKey,
                layoutReplacements,
                injectAllItems = simCityInjectAllItems,
                cityStorageCapacity = simCityCityStorageCapacity,
                openAllAreas = simCityOpenAllAreas,
                platinum = longEntryOr("scPlatinumKeys", sc.platinum),
                vuPoints = longEntryOr("scVuPoints", sc.vuPoints),
                lightTokens = longEntryOr("scLightTokens", sc.lightTokens),
                mayorPassPoints = longEntryOr("scMayorPassPoints", sc.mayorPassPoints),
                rareBuildings99 = simCityRareBuildings,
                materialStorageMax = simCityMaterialStorageMax,
                vuTowerMax = simCityVuTowerMax,
                vuItems999 = simCityVuItems999,
                warCardsMax = simCityWarCardsMax,
                mayorPassOpen = simCityMayorPassOpen,
                neoSimoleons = longEntryOr("scNeoSimoleons", sc.neoSimoleons),
                cityName = stringEntryOr("scCityName", sc.cityName),
                bio = stringEntryOr("scBio", sc.bio),
                counterEdits = counterEdits,
                omegaItems999 = simCityOmegaItems999,
                omegaStorageMax = simCityOmegaStorageMax,
                playerId = longEntryOr("scPlayerId", sc.playerId),
                comPoints = longEntryOr("scComPoints", sc.comPoints),
                warPoints = longEntryOr("scWarPoints", sc.warPoints),
                warEnergyFull = simCityWarEnergyFull,
                vuPassMax = simCityVuPassMax,
                allRoadsMax = simCityAllRoadsMax,
                fraudTagRewrite = simCityTagRewrite,
                lenientRanges = freeEditApproved,
            )
        }
        val hm = happyMallDoc
        if (hm != null) {
            // Happy Mall Story v3 dengan peta field audit
            // (v1.25.0): field teredit di-patch ke salinan
            // payload asli oleh buildWithFieldEdits — byte
            // lain (blok unknown, rekaman bersarang)
            // dipertahankan verbatim, jadi tanpa edit hasil
            // byte-identik. Nilai STRZ di editor adalah string
            // JSON ber-kutip; di sini di-unquote menjadi nilai
            // logis sebelum di-patch.
            val hmFields = if (hm.version == 3) {
                HappyMallSave.parseFields(hm)
            } else {
                null
            }
            if (hmFields != null) {
                val byKey = hmFields.associateBy { "hm/" + it.path }
                val edits = LinkedHashMap<String, String>()
                for (e in entries) {
                    if (!e.isDirty) continue
                    val f = byKey[e.key] ?: continue
                    var text = (e.editedText ?: e.rawValue).trim()
                    if (f.kind == HappyMallSave.FieldKind.STRZ) {
                        text = try {
                            JSONTokener(text).nextValue() as String
                        } catch (ex: Exception) {
                            throw IllegalStateException(
                                "Nilai ${e.key} bukan string JSON ber-kutip"
                            )
                        }
                    }
                    edits[f.path] = text
                }
                return HappyMallSave.buildWithFieldEdits(hm, edits)
            }
            // Mode lama (v2 / struktur tak dikenal): nilai
            // editor = string JSON ber-kutip berisi hex per
            // seksi (v2: satu blob payload utuh); build
            // merakit ulang save.dat (header + zlib level 1 +
            // XOR, SHA-256 baru) — byte-identik bila tidak ada
            // edit.
            fun sectionBytes(key: String): ByteArray {
                val e = entries.firstOrNull { it.key == key }
                    ?: throw IllegalStateException("Entri $key hilang")
                val text = (e.editedText ?: e.rawValue).trim()
                val hex = try {
                    JSONTokener(text).nextValue() as String
                } catch (ex: Exception) {
                    throw IllegalStateException("Nilai $key bukan string JSON ber-kutip")
                }
                return HappyMallSave.hexToBytes(hex)
                    ?: throw IllegalStateException("Nilai $key bukan hex valid")
            }
            val sections = if (hm.version == 3) {
                HappyMallSave.SECTION_NAMES.map { sectionBytes("hmSection/$it") }
            } else {
                listOf(sectionBytes("hmPayload"))
            }
            return HappyMallSave.build(hm, sections)
        }
        val hmAcct = happyMallAcct
        if (hmAcct != null) {
            // acct.bin: hanya-lihat — isi dikembalikan apa adanya.
            return hmAcct
        }
        val dml = dmlDoc
        if (dml != null) {
            // Dragon Mania Legends: rakit ulang teks JSON dari
            // entri (nilai tak-diedit dipertahankan apa adanya),
            // lalu pack ulang sesuai jenis file (k3/k4).
            val jsonText = if (dmlSingleEntry) {
                val e = entries.firstOrNull { it.key == "dmlJson" }
                    ?: throw IllegalStateException("Entri dmlJson hilang")
                (e.editedText ?: e.rawValue).trim()
            } else {
                val sb = StringBuilder()
                sb.append('{')
                for ((i, e) in entries.withIndex()) {
                    if (i > 0) sb.append(',')
                    sb.append(JSONObject.quote(e.key))
                    sb.append(':')
                    sb.append(e.editedText ?: e.rawValue)
                }
                sb.append('}')
                sb.toString()
            }
            return DmlSave.build(dml, jsonText)
        }
        val warung = warungDoc
        if (warung != null) {
            // Warung Life Simulator: nilai editor = teks JSON
            // per entri; build merakit ulang dari segmen
            // mentah dokumen (indent tab dan tanpa newline
            // akhir dipertahankan verbatim) — byte-identik
            // bila tidak ada edit.
            val values = entries.map { it.editedText ?: it.rawValue }
            return WarungLifeSave.build(warung, values).toByteArray(Charsets.UTF_8)
        }
        val busco = buscoDoc
        if (busco != null) {
            // Bus Company Manager: JSON polos — build
            // mengganti token field bernama secara bedah
            // atas teks asli (tanpa edit = byte-identik);
            // ledger dan field lain tidak disentuh (Load
            // game tidak mengeceknya; lihat BusCoSave).
            // Nilai tidak valid -> build null -> teks asli
            // dipertahankan (fail-closed di lapisan ini:
            // editor sudah memvalidasi, jadi ini jaring
            // pengaman terakhir).
            val edits = HashMap<String, String>()
            for (e in entries) {
                val edited = e.editedText ?: continue
                val suffix = e.key.removePrefix("busco/")
                if (e.key.startsWith("busco/") && suffix in BusCoSave.EDITABLE_KEYS) {
                    edits[suffix] = edited
                }
            }
            val built = BusCoSave.build(busco, edits, freeEditApproved)
            return (built ?: busco.text).toByteArray(Charsets.UTF_8)
        }
        val i3d = i3dDoc
        if (i3d != null) {
            // appdata.i3d SimCity: hanya-lihat — payload
            // dipertahankan verbatim; header Adler-32
            // ditulis ulang dari payload oleh build
            // (hasilnya byte-identik dengan file asli).
            return I3dSave.build(i3d)
        }
        val otr = otrDoc
        if (otr != null) {
            // OTR 2: nilai editor per kunci field
            // ("otr/...") diteruskan ke build; nilai
            // STRG di editor adalah string JSON ber-kutip
            // — dibuka menjadi string polos di sini.
            // build merakit ulang wadah, menghitung
            // segel MD5 baru, dan memverifikasi parse
            // ulang — byte-identik bila tidak ada edit.
            val byKey = otr.fields.associateBy { it.key }
            val values = HashMap<String, String>()
            for (e in entries) {
                val f = byKey[e.key] ?: continue
                var text = (e.editedText ?: e.rawValue).trim()
                if (f.kind == OtrSave.Kind.STRG && !f.readOnly) {
                    text = try {
                        JSONTokener(text).nextValue() as String
                    } catch (ex: Exception) {
                        throw IllegalStateException(
                            "Nilai ${e.key} bukan string JSON ber-kutip"
                        )
                    }
                }
                values[e.key] = text
            }
            return OtrSave.build(otr, values)
        }
        val hs = homescapesDoc
        if (hs != null) {
            // Homescapes: nilai editor = teks token JSON
            // per entri ("hs/<path>", string tetap
            // ber-kutip JSON); build menerapkan edit
            // ke pohon token-preserving, memverifikasi
            // decode ulang + baca-balik nilai, lalu
            // encode (JSON kompak + NUL, XOR keystream)
            // — byte-identik bila tidak ada edit.
            // Sinkron file pendamping.bak/.buf terjadi
            // di MainActivity sesudah tulis utama.
            val edits = HomescapesSave.collectEdits(entries)
            return HomescapesSave.build(hs, edits)
        }
        val hst = homescapesTrackingDoc
        if (hst != null) {
            // Tracking Homescapes: nilai editor = teks
            // token JSON per entri ("hst/<path>", string
            // tetap ber-kutip JSON); build menerapkan
            // edit ke pohon token-preserving lalu
            // meng-gzip ulang (header 5 byte + slack
            // asli dipertahankan, panjang total sama)
            // dan memverifikasi parse ulang — tanpa
            // edit passthrough byte-identik. TIDAK ada
            // sinkron pendamping (file tracking tunggal).
            val edits = HomescapesFiles.collectTrackingEdits(entries)
            return HomescapesFiles.buildTracking(hst, edits)
        }
        val hsp = homescapesPlxeDoc
        if (hsp != null) {
            // PLXE Homescapes: nilai editor per entri
            // "hsp/..." — untuk isi JSON teks token JSON
            // (string ber-kutip), untuk GlobalVars.xml
            // teks nilai atribut apa adanya; build
            // mengenkripsi ulang (zlib blok tersimpan +
            // XOR blok kunci nama file) dan
            // memverifikasi decrypt-balik — tanpa edit
            // passthrough byte-identik. TIDAK ada
            // sinkron pendamping (file PLXE tunggal).
            val edits = HomescapesFiles.collectPlxeEdits(entries)
            return HomescapesFiles.buildPlxe(hsp, edits)
        }
        val hcr2 = hcr2Doc
        if (hcr2 != null) {
            // Hill Climb Racing 2: nilai editor per
            // entri "hcr2/<jalur>" / bernama — varint
            // sebagai desimal (entri dompet = NILAI
            // TAMPIL, ditulis tampil + 1 oleh
            // collectEdits), string ber-kutip JSON;
            // build merakit ulang protobuf bottom-up
            // lalu mengenkripsi wadah (header asli +
            // offset IV yang sama) dan memverifikasi
            // dekripsi ulang + baca-balik nilai —
            // byte-identik bila tidak ada edit. Zona
            // larangan (kandidat segel f352/f420/
            // f400-407/f514) tidak pernah menjadi
            // entri dan ditolak berlapis di build.
            val edits = Hcr2Save.collectEdits(entries, hcr2.fields)
            return Hcr2Save.build(hcr2, edits)
        }
        val subway = subwayDoc
        if (subway != null) {
            // Subway Surfers: nilai editor per entri
            // angka ("subway/<path>") + operasi tertahan
            // wadah aksi (buka-semua / pilih aktif /
            // pasang lencana); build menerapkan
            // keduanya ke salinan pohon token-preserving,
            // mengenkripsi ulang (AES-256-CBC, IV nol,
            // versi pembungkus sama) dan memverifikasi
            // parse ulang + baca-balik — byte-identik
            // bila tidak ada edit dan tidak ada operasi.
            val edits = SubwaySave.collectEdits(entries, subway.fields)
            return SubwaySave.build(subway, edits, subwayOps)
        }
        val cooking = cookingDoc
        if (cooking != null) {
            // Cooking Fever: satu-satunya entri yang
            // bisa diedit = "cooking/levelAkun" (Level
            // Akun TERBUKTI, push88); sisanya info
            // hanya-lihat. Edit diterapkan ke salinan
            // data terdekode, lalu build me-reseal
            // persis seperti game (masker + word0
            // dihitung ulang) — tanpa edit hasilnya
            // byte-identik dengan berkas asal menurut
            // konstruksi. Nilai di luar rentang 1..100
            // ditolak fail-closed (lempar, simpan gagal).
            var doc = cooking
            val lvlEntry = entries.firstOrNull { it.key == "cooking/levelAkun" }
            if (lvlEntry != null && lvlEntry.isDirty) {
                val text = (lvlEntry.editedText ?: lvlEntry.rawValue).trim()
                val level = text.toIntOrNull()
                    ?: throw IllegalStateException(
                        "Level Akun Cooking Fever harus angka bulat (isi: \"$text\")"
                    )
                doc = CookingSave.withAccountLevel(doc, level, freeEditApproved)
                    ?: throw IllegalStateException(
                        "Level Akun Cooking Fever harus antara " +
                            "${CookingSave.ACCOUNT_LEVEL_MIN} dan " +
                            "${CookingSave.ACCOUNT_LEVEL_MAX} (isi: $level)"
                    )
            }
            return CookingSave.build(doc)
        }
        val orangSusah = orangSusahDoc
        if (orangSusah != null) {
            // Orang Susah Simulator: edit entri "os/..."
            // diterapkan sebagai bedah token dua tingkat
            // (life -> profil) oleh OrangSusahSave.build
            // bersama operasi tertahan. Aturan edit manual
            // bebas (push94, Kas 3 Des 21:52 WIB): tanpa
            // persetujuan, build ketat persis Validate game
            // — edit di luar rentang sah ditolak fail-closed;
            // sesudah Kas menyetujui peringatan keras
            // (orangSusahFreeEdit), rentang dilewati dan
            // hanya integritas struktural yang fail-closed.
            // Pesan gagal menyebut entri pertama yang gagal
            // + rentang sahnya (describeFirstIssue). Tanpa
            // edit/op byte asli diteruskan apa adanya.
            val edits = LinkedHashMap<String, String>()
            for (e in entries) {
                if (!e.key.startsWith("os/") || !e.isDirty) continue
                edits[e.key] = (e.editedText ?: e.rawValue).trim()
            }
            return OrangSusahSave.build(
                orangSusah, edits, orangSusahOps,
                lenientRanges = orangSusahFreeEdit,
            ) ?: throw IllegalStateException(
                OrangSusahSave.describeFirstIssue(
                    edits, lenientRanges = orangSusahFreeEdit,
                )?.let {
                    "Edit Orang Susah Simulator tidak lolos: $it — simpan dibatalkan"
                }
                    ?: "Edit Orang Susah Simulator tidak lolos validasi game — simpan dibatalkan"
            )
        }
        val pvz2 = pvz2Doc
        if (pvz2 != null) {
            // Plants vs. Zombies 2: edit entri "pvz2/..."
            // (level tanaman / jumlah powerup) + operasi
            // tertahan (selesaikan dunia, level massal,
            // powerup massal) diterapkan Pvz2Save.build
            // atas pohon RTON; hasil diverifikasi
            // parse-ulang di dalam build — pelanggaran
            // rentang/struktur ditolak fail-closed
            // (lempar, simpan dibatalkan). Tanpa edit/op
            // byte asli diteruskan apa adanya.
            val edits = HashMap<String, String>()
            for (e in entries) {
                if (!e.key.startsWith("pvz2/") || !e.isDirty) continue
                edits[e.key] = (e.editedText ?: e.rawValue).trim()
            }
            return Pvz2Save.build(pvz2, edits, pvz2Ops, freeEditApproved)
                ?: throw IllegalStateException(
                    "Edit Plants vs. Zombies 2 tidak lolos validasi editor — simpan dibatalkan"
                )
        }
        val pvzc = pvz2CdnDoc
        if (pvzc != null) {
            // Data CDN Plants vs. Zombies 2 (push95):
            // edit entri "pvzc/..." (kurva level/mastery
            // + statistik dasar tanaman) diterapkan
            // Pvz2Cdn.build atas pohon RTON dialek CDN;
            // hasil diverifikasi parse-ulang + baca-balik
            // di dalam build — pelanggaran struktur
            // ditolak fail-closed (lempar, simpan
            // dibatalkan). Tanpa edit byte asli
            // diteruskan apa adanya.
            val edits = HashMap<String, String>()
            for (e in entries) {
                if (!e.key.startsWith("pvzc/") || !e.isDirty) continue
                edits[e.key] = (e.editedText ?: e.rawValue).trim()
            }
            if (pvzc.kind == Pvz2Cdn.Kind.GENERIC) {
                // push96: berkas.rton generik di folder
                // CDN — edit entri "pvzcg/<jalur indeks>"
                // diterapkan Pvz2Cdn.buildGeneric (nilai
                // skalar saja; verifikasi parse-ulang +
                // baca-balik di dalam build).
                // push97: operasi Paket Tempur tertahan
                // untuk berkas generik (PropertySheets +
                // berkas level) ikut diterapkan di sana.
                val gEdits = HashMap<String, String>()
                for (e in entries) {
                    if (!e.key.startsWith("pvzcg/") || !e.isDirty) continue
                    gEdits[e.key.removePrefix("pvzcg/")] =
                        (e.editedText ?: e.rawValue).trim()
                }
                return Pvz2Cdn.buildGeneric(pvzc, gEdits, pvz2CdnOps)
                    ?: throw IllegalStateException(
                        "Edit data CDN Plants vs. Zombies 2 tidak lolos validasi editor — simpan dibatalkan"
                    )
            }
            return Pvz2Cdn.build(pvzc, edits, pvz2CdnOps)
                ?: throw IllegalStateException(
                    "Edit data CDN Plants vs. Zombies 2 tidak lolos validasi editor — simpan dibatalkan"
                )
        }
        val pb = simCityPbDoc
        if (pb != null) {
            // SimCity.pb generik: kumpulkan daun yang diedit
            // (kunci "pb/<jalur>"); string disimpan ber-kutip
            // JSON di entri, dibuka lagi di sini.
            val edits = HashMap<String, String>()
            for (e in entries) {
                if (!e.key.startsWith("pb/") || !e.isDirty) continue
                val path = e.key.substring("pb/".length)
                val leaf = pb.leaves.firstOrNull { it.path == path } ?: continue
                val edited = e.editedText ?: continue
                edits[path] = if (leaf.kind == SimCityPb.KIND_STRING) {
                    try {
                        JSONTokener(edited.trim()).nextValue() as String
                    } catch (ex: Exception) {
                        throw IllegalStateException("Nilai ${e.key} bukan string JSON ber-kutip")
                    }
                } else {
                    edited.trim()
                }
            }
            return SimCityPb.build(pb, edits, SaveStore.simCitySealKey)
        }
        if (isSimCityIds) {
            // File ids SimCity: satu entri teks utuh ber-kutip JSON.
            val e = entries.firstOrNull { it.key == "scIdsText" }
                ?: throw IllegalStateException("Entri scIdsText hilang")
            val text = (e.editedText ?: e.rawValue).trim()
            val value = try {
                JSONTokener(text).nextValue() as String
            } catch (ex: Exception) {
                throw IllegalStateException("Nilai scIdsText bukan string JSON ber-kutip")
            }
            return value.toByteArray(Charsets.US_ASCII)
        }
        val hybrid = hybridDoc
        if (hybrid != null) {
            // Hybrid Animals: nilai editor = teks per entri menurut
            // urutan traversal dokumen (per segmen: shorts, strings,
            // longs); build menulis ulang serialisasi Packet —
            // byte-identik bila tidak ada edit.
            val values = entries.map { it.editedText ?: it.rawValue }
            return HybridAnimalsSave.build(hybrid, values, hybridOps)
        }
        val gta = gtaSaDoc
        if (gta != null) {
            // GTA SA mobile: nilai editor = teks angka per field
            // Block 15; build menambal salinan byte asli dan
            // memperbaiki checksum — byte lain tidak berubah.
            fun intEntry(key: String): Int {
                val e = entries.firstOrNull { it.key == key }
                    ?: throw IllegalStateException("Entri $key hilang")
                val text = (e.editedText ?: e.rawValue).trim()
                return text.toIntOrNull()
                    ?: throw IllegalStateException("Nilai $key bukan angka: $text")
            }
            return GtaSaSave.build(
                gta,
                intEntry("gtaMoney"), intEntry("gtaInfiniteRun"),
                intEntry("gtaFastReload"), intEntry("gtaFireproof"),
                intEntry("gtaMaxArmor"),
            )
        }
        if (isSniper) {
            // Dokumen {"Version":V,"root":{...}} — entri = field root,
            // rawValue adalah teks JSON node apa adanya, dipertahankan
            // supaya entri tak-diedit byte-identik.
            val sb = StringBuilder()
            sb.append("{\"Version\":")
            sb.append(sniperVersion)
            sb.append(",\"root\":{")
            for ((i, e) in entries.withIndex()) {
                if (i > 0) sb.append(',')
                sb.append(JSONObject.quote(e.key))
                sb.append(':')
                sb.append(e.rawValue)
            }
            sb.append("}}")
            return sb.toString().toByteArray(Charsets.UTF_8)
        }
        if (isCitampi) {
            // Array [{"key":...,"value":...}] — rawValue adalah teks JSON
            // nilai (string ber-kutip / null / dsb.), dipertahankan apa
            // adanya supaya entri tak-diedit byte-identik.
            val sb = StringBuilder()
            sb.append('[')
            for ((i, e) in entries.withIndex()) {
                if (i > 0) sb.append(',')
                sb.append("{\"key\":")
                sb.append(JSONObject.quote(e.key))
                sb.append(",\"value\":")
                sb.append(e.rawValue)
                sb.append('}')
            }
            sb.append(']')
            return sb.toString().toByteArray(Charsets.UTF_8)
        }
        if (isPcSimulator) {
            // Dua dokumen JSON dipisah newline: gameData lalu content.
            // rawValue dipertahankan apa adanya supaya entri tak-diedit
            // byte-identik (format angka float ikut aslinya).
            fun buildObject(part: List<SaveEntry>): String {
                val sb = StringBuilder()
                sb.append('{')
                for ((i, e) in part.withIndex()) {
                    if (i > 0) sb.append(',')
                    sb.append(JSONObject.quote(e.key))
                    sb.append(':')
                    sb.append(e.rawValue)
                }
                sb.append('}')
                return sb.toString()
            }
            val game = buildObject(entries.subList(0, pcContentStart))
            val content = buildObject(entries.subList(pcContentStart, entries.size))
            return (game + "\n" + content).toByteArray(Charsets.UTF_8)
        }
        return if (!isJsonObject) {
            entries.single().rawValue.toByteArray(Charsets.UTF_8)
        } else {
            val sb = StringBuilder()
            sb.append('{')
            for ((i, e) in entries.withIndex()) {
                if (i > 0) sb.append(',')
                sb.append(JSONObject.quote(e.key))
                sb.append(':')
                sb.append(e.rawValue)
            }
            sb.append('}')
            sb.toString().toByteArray(Charsets.UTF_8)
        }
    }

    companion object {
        /**
         * Decrypt + parse file save -> SaveFile.
         * Sejak v1.50.0 decrypt berjalan di vault Rust
         * menurut nama file (parameter keyStr lama hilang
         * — kunci tidak pernah lagi berada di Kotlin).
         */
        fun parse(fileName: String, cipherBytes: ByteArray, keyName: String): SaveFile? {
            val plain = TahuCrypto.decryptForFile(fileName, cipherBytes) ?: return null
            if (!SaveEntry.isValidUtf8(plain)) return null
            val text = String(plain, Charsets.UTF_8)
            val top = splitTopLevel(text)
            if (top == null) {
                // Bukan objek JSON (mis. isi slot.own) — satu entri teks utuh.
                return SaveFile(
                    fileName, keyName,
                    listOf(SaveEntry(fileName, text, EntryStatus.PLAIN)),
                    isJsonObject = false,
                    isPocong = keyName.startsWith("pocong:"),
                )
            }
            val entries = top.map { (k, v) -> SaveEntry(k, v, EntryStatus.OK) }
            return SaveFile(fileName, keyName, entries, isJsonObject = true, isPocong = keyName.startsWith("pocong:"))
        }

        /**
         * Decrypt + parse file save Citampi (.sav) -> SaveFile.
         * Plaintext adalah array JSON berisi objek {"key":..., "value":
         *...}; tiap entri = satu elemen, rawValue = teks JSON nilai
         * (string ber-kutip atau null). Elemen yang tidak persis punya
         * dua field key+value ditolak (fail-closed) supaya rebuild tidak
         * pernah membuang field yang tidak dikenal.
         */
        fun parseCitampi(fileName: String, dec: CitampiCrypto.Decrypted): SaveFile? {
            if (!SaveEntry.isValidUtf8(dec.plain)) return null
            val text = String(dec.plain, Charsets.UTF_8)
            val elements = splitTopLevelArray(text) ?: return null
            val entries = ArrayList<SaveEntry>()
            for (element in elements) {
                val fields = splitTopLevel(element) ?: return null
                if (fields.size != 2) return null
                val byName = fields.toMap()
                val keyRaw = byName["key"] ?: return null
                val valueRaw = byName["value"] ?: return null
                val key = try {
                    JSONTokener(keyRaw).nextValue() as String
                } catch (e: Exception) {
                    return null
                }
                entries.add(SaveEntry(key, valueRaw, EntryStatus.OK))
            }
            return SaveFile(fileName, "citampi:.sav", entries, isJsonObject = true, isCitampi = true)
        }

        /**
         * Parse file PlayerPrefs XML Truckers of Europe 3 -> SaveFile.
         * rawValue entri = nilai ter-decode (string JSON bisa dibuka
         * LabeledEditor seperti biasa); rebuild meng-encode ulang.
         * Kunci multiplayer/sesi dikunci (read-only); kunci
         * ter-obfuscate bisa diedit sebagai nilai mentah (v1.8.1).
         */
        fun parseToe3(fileName: String, doc: Toe3Prefs.Document): SaveFile {
            val entries = doc.entries.map { e ->
                SaveEntry(
                    e.name, e.value, EntryStatus.OK,
                    readOnly = Toe3Prefs.isReadOnly(e),
                    note = Toe3Prefs.noteFor(e),
                )
            }
            return SaveFile(
                fileName, "toe3:playerprefs", entries, isJsonObject = true,
                toe3Doc = doc,
            )
        }

        /**
         * Parse file SharedPreferences XML 2048 (view<N>.xml) -> SaveFile.
         * Semua kunci bisa diedit (2048 tidak punya kunci sesi/
         * multiplayer); arti tiap kunci sesuai peta di
         * Game2048Prefs. Kunci sel papan ("<x> <y>", "undo<x> <y>")
         * tidak ada di peta label statis; labelnya dari pola di
         * KeyLabels.labelFor.
         */
        fun parseGame2048(fileName: String, doc: Toe3Prefs.Document): SaveFile {
            val entries = doc.entries.map { e ->
                SaveEntry(e.name, e.value, EntryStatus.OK)
            }
            return SaveFile(
                fileName, "game2048:view", entries, isJsonObject = true,
                game2048Doc = doc,
            )
        }

        /**
         * Parse file PlayerPrefs XML Epic Conquest 2 -> SaveFile.
         * Nama + nilai ter-obfuscate di-decrypt (Ec2Save); konten
         * biner dan yang gagal decrypt menjadi entri hanya-baca.
         * Sejak v1.44.0 entri kunci terstruktur (EC2_PROFILE_NEW,
         * EC2_CLOUD_ALL_DATA, EC2_HERO_NEW, EC2_INVENTORY_*) juga
         * ditahan editnya oleh tombol aksi EC2 lewat Ec2Data —
         * tetap sebagai editedText entri yang sama, jadi jalur
         * build di bawah tidak berubah.
         */
        fun parseEc2(fileName: String, doc: Ec2Save.Doc): SaveFile {
            val entries = doc.items.map { item ->
                val e = doc.prefs.entries[item.index]
                SaveEntry(
                    item.plainName, Ec2Save.editorValue(item, e),
                    if (item.failed) EntryStatus.FAILED else EntryStatus.OK,
                    readOnly = item.failed || item.binary,
                    note = Ec2Save.noteFor(item),
                )
            }
            return SaveFile(
                fileName, "ec2:playerprefs", entries, isJsonObject = true,
                ec2Doc = doc,
            )
        }

        /**
         * Parse file jurnal profil offline Epic Conquest 2
         * (offline-saves) -> SaveFile. Entri: satu info
         * hanya-lihat (akun, versi, saldo Latest) + satu
         * entri bundel state Latest yang ditahan editnya
         * oleh tombol aksi jurnal lewat Ec2Journal
         * (v1.45.0) — build merakit ulang amplop dari teks
         * asli (Ec2Journal.build). Jurnal yang tidak lolos
         * verifikasi mandiri Ec2Journal (verified = false)
         * tetap terbuka, tapi MainActivity menolak editnya.
         */
        fun parseEc2Journal(fileName: String, doc: Ec2Journal.Doc): SaveFile {
            val entries = ArrayList<SaveEntry>()
            entries += SaveEntry(
                Ec2Journal.ENTRY_INFO, doc.infoText(), EntryStatus.OK,
                readOnly = true,
                note = if (doc.verified) {
                    "Jurnal offline-saves EC2 — sumber muat game " +
                        "v3.2.1 (PlayerPrefs hanya snapshot). " +
                        "Checksum + Fingerprint terverifikasi."
                } else {
                    "Jurnal dikenali, tapi verifikasi mandiri " +
                        "gagal pada data ini — mode hanya-lihat, " +
                        "tombol edit jurnal dinonaktifkan."
                },
            )
            if (doc.bundleText.isNotEmpty()) {
                entries += SaveEntry(
                    Ec2Journal.ENTRY_BUNDLE, doc.bundleText,
                    EntryStatus.OK,
                    note = "Bundel state Latest (userData, " +
                        "heroesData, inventaris). Edit lewat " +
                        "tombol aksi jurnal EC2; checksum + " +
                        "Fingerprint dihitung ulang saat simpan.",
                )
            }
            return SaveFile(
                fileName, "ec2:journal", entries, isJsonObject = true,
                ec2JournalDoc = doc,
            )
        }

        /**
         * Parse file SharedPreferences Pou -> SaveFile. State
         * JSON plaintext; checksum + sesi + versi dikunci —
         * checksum dihitung ulang otomatis saat simpan.
         */
        fun parsePou(fileName: String, doc: PouSave.Document): SaveFile {
            val entries = doc.entries.map { e ->
                SaveEntry(
                    e.name, e.value, EntryStatus.OK,
                    readOnly = PouSave.isReadOnly(e),
                    note = PouSave.noteFor(e),
                )
            }
            return SaveFile(
                fileName, "pou:preferences", entries, isJsonObject = true,
                pouDoc = doc,
            )
        }

        /**
         * Decrypt + parse file save Sniper 3D (.bin FSD1) -> SaveFile.
         * Dokumen adalah {"Version": int, "root": {...}}; tiap entri =
         * satu field root, rawValue = teks JSON node-nya
         * ({"$type":..., "value":...}). Field selain Version+root
         * ditolak (fail-closed) supaya rebuild tidak membuang data.
         */
        fun parseSniper(fileName: String, dec: SniperCrypto.Decrypted): SaveFile? {
            if (!SaveEntry.isValidUtf8(dec.doc)) return null
            val text = String(dec.doc, Charsets.UTF_8)
            val fields = splitTopLevel(text) ?: return null
            if (fields.size != 2) return null
            val byName = fields.toMap()
            val versionRaw = byName["Version"] ?: return null
            val rootRaw = byName["root"] ?: return null
            val version = try {
                JSONTokener(versionRaw).nextValue() as Number
            } catch (e: Exception) {
                return null
            }.toInt()
            val rootFields = splitTopLevel(rootRaw) ?: return null
            val entries = rootFields.map { (k, v) -> SaveEntry(k, v, EntryStatus.OK) }
            return SaveFile(
                fileName, "sniper:.bin", entries, isJsonObject = true,
                isSniper = true, sniperVersion = version,
            )
        }

        /**
         * Decrypt + parse file save Servis Jaya (teks SJE1:) -> SaveFile.
         * Plaintext adalah objek JSON save Godot; tiap entri = satu
         * field top-level, rawValue = teks JSON nilai apa adanya
         * (dipertahankan supaya rakit ulang byte-identik, seperti
         * parse Sniper). Plaintext yang bukan objek ditolak
         * (fail-closed).
         */
        fun parseServisJaya(fileName: String, dec: ServisJayaCrypto.Decrypted): SaveFile? {
            if (!SaveEntry.isValidUtf8(dec.plain)) return null
            val text = String(dec.plain, Charsets.UTF_8)
            val top = splitTopLevel(text) ?: return null
            val entries = top.map { (k, v) -> SaveEntry(k, v, EntryStatus.OK) }
            return SaveFile(
                fileName, "servisjaya:sje1", entries, isJsonObject = true,
                isServisJaya = true,
            )
        }

        /**
         * Decrypt + parse file save PC Simulator (.pc) -> SaveFile.
         * Plaintext dua dokumen JSON dipisah newline: gameData
         * (12 field) lalu content (playerData, itemData, scene).
         * Entri digabung satu daftar (gameData dulu) dan
         * pcContentStart menandai batasnya untuk rakit ulang.
         * Dokumen yang bukan objek / tidak persis dua bagian
         * ditolak (fail-closed).
         */
        fun parsePcSimulator(fileName: String, dec: PcSimulatorCrypto.Decrypted): SaveFile? {
            if (!SaveEntry.isValidUtf8(dec.plain)) return null
            val text = String(dec.plain, Charsets.UTF_8)
            val nl = text.indexOf('\n')
            if (nl < 0) return null
            val gameFields = splitTopLevel(text.substring(0, nl)) ?: return null
            val contentFields = splitTopLevel(text.substring(nl + 1)) ?: return null
            val entries = ArrayList<SaveEntry>()
            for ((k, v) in gameFields) entries.add(SaveEntry(k, v, EntryStatus.OK))
            for ((k, v) in contentFields) entries.add(SaveEntry(k, v, EntryStatus.OK))
            return SaveFile(
                fileName, "pcsimulator:.pc", entries, isJsonObject = true,
                isPcSimulator = true, pcContentStart = gameFields.size,
            )
        }

        /**
         * Parse file save GTA San Andreas mobile (.b) -> SaveFile.
         * Format biner (bukan JSON): entri = info nama/misi
         * (read-only) + field Block 15 yang bisa diedit. Byte
         * asli disimpan di Doc untuk rakit ulang (tambal field
         * + perbaiki checksum).
         */
        fun parseGtaSa(fileName: String, doc: GtaSaSave.Doc): SaveFile {
            val entries = listOf(
                SaveEntry(
                    "gtaSaveName", JSONObject.quote(doc.saveName), EntryStatus.OK,
                    readOnly = true,
                    note = "Nama dari misi terakhir — ditulis ulang oleh game setiap kali menyimpan",
                ),
                SaveEntry(
                    "gtaLastMission", JSONObject.quote(doc.lastMission), EntryStatus.OK,
                    readOnly = true, note = "Kunci GXT misi terakhir (Block 16)",
                ),
                SaveEntry("gtaMoney", doc.money.toString(), EntryStatus.OK),
                SaveEntry("gtaInfiniteRun", doc.infiniteRun.toString(), EntryStatus.OK),
                SaveEntry("gtaFastReload", doc.fastReload.toString(), EntryStatus.OK),
                SaveEntry("gtaFireproof", doc.fireproof.toString(), EntryStatus.OK),
                SaveEntry("gtaMaxArmor", doc.maxArmor.toString(), EntryStatus.OK),
            )
            return SaveFile(
                fileName, "gtasa:.b", entries, isJsonObject = true,
                gtaSaDoc = doc,
            )
        }

        /**
         * Parse file save Hybrid Animals -> SaveFile.
         * Format biner SingleFile/Packet (bukan JSON, tanpa
         * enkripsi): entri diratakan menurut urutan traversal
         * dokumen — per segmen: entri short, lalu string, lalu
         * long. Kunci entri = "hybrid/<segmen>/<kunci>" supaya
         * unik antar segmen; tipe + segmen dicatat di note.
         * Dokumen disimpan untuk rakit ulang (urutan dan tipe
         * dipertahankan; tanpa edit byte-identik).
         */
        fun parseHybrid(fileName: String, doc: HybridAnimalsSave.Doc): SaveFile {
            val entries = ArrayList<SaveEntry>()
            for (seg in doc.segments) {
                for ((k, v) in seg.shorts) {
                    entries.add(
                        SaveEntry(
                            "hybrid/${seg.name}/$k", v.toString(), EntryStatus.OK,
                            readOnly = HybridAnimalsSave.isLockedKey(k),
                            note = hybridNote(k, HybridAnimalsSave.Kind.SHORT),
                        )
                    )
                }
                for ((k, v) in seg.strings) {
                    entries.add(
                        SaveEntry(
                            "hybrid/${seg.name}/$k", v, EntryStatus.OK,
                            readOnly = HybridAnimalsSave.isLockedKey(k),
                            note = hybridNote(k, HybridAnimalsSave.Kind.STRING),
                        )
                    )
                }
                for ((k, v) in seg.longs) {
                    entries.add(
                        SaveEntry(
                            "hybrid/${seg.name}/$k", v.toString(), EntryStatus.OK,
                            readOnly = HybridAnimalsSave.isLockedKey(k),
                            note = hybridNote(k, HybridAnimalsSave.Kind.LONG),
                        )
                    )
                }
            }
            return SaveFile(
                fileName, "hybridanimals:slotfile", entries, isJsonObject = true,
                hybridDoc = doc,
            )
        }

        /**
         * Catatan terbimbing per kunci Hybrid Animals (delta
         * editor — APP_DELTA): kunci terkunci disebut alasannya,
         * GEMS disebut batas int16-nya, level pemain disebut
         * jujur sebagai jalur HP tidak langsung (HP pemain
         * TIDAK disimpan; game menurunkannya dari level).
         * Kunci lain jatuh ke catatan generik per tipe.
         */
        private fun hybridNote(
            key: String,
            kind: HybridAnimalsSave.Kind,
        ): String {
            val typeNote = when (kind) {
                HybridAnimalsSave.Kind.SHORT -> "tipe short (int16)"
                HybridAnimalsSave.Kind.STRING -> "tipe string (teks)"
                HybridAnimalsSave.Kind.LONG -> "tipe long (int32)"
            }
            return when {
                HybridAnimalsSave.isIteratorKey(key) ->
                    "Hybrid Animals — TERKUNCI: penghitung id unik. " +
                        "Mengubahnya merusak save (tabrakan id permanen); hanya-lihat."
                key == "PLAYER_ALIVE" ->
                    "Hybrid Animals — TERKUNCI: penanda hidup/mati pemain; hanya-lihat."
                key == "GEMS" ->
                    "Hybrid Animals — GEMS: mata uang toko (berkas General/general_). " +
                        "SHORT int16 — nilai sah 0..32767; di atas itu game membaca negatif. " +
                        "Atur lewat tombol Atur Gems."
                key == "new_playerLevel" ->
                    "Hybrid Animals — Level pemain. HP maks pemain TIDAK disimpan di save; " +
                        "game menurunkannya dari level ini, jadi menaikkan level adalah " +
                        "satu-satunya jalur 'nyawa' dari save."
                key == "parent0" || key == "parent1" ->
                    "Hybrid Animals — Wujud pemain (induk ${if (key == "parent0") "1" else "2"}). " +
                        "Ganti lewat tombol Ganti Wujud Pemain (katalog 127 spesies)."
                key == "creatureName" ->
                    "Hybrid Animals — Nama wujud pemain (teks bebas)."
                key == "n_morphed_creatures" ->
                    "Hybrid Animals — Penghitung morf. Jangan diubah sembarangan " +
                        "(game memeliharanya sendiri)."
                key.startsWith("perk_slot_") ->
                    "Hybrid Animals — Perk terpasang di slot ${key.removePrefix("perk_slot_")}. " +
                        "Atur lewat tombol Pasang Perk ke Slot."
                key.startsWith("perk_") ->
                    "Hybrid Animals — Level perk ${key.removePrefix("perk_")}."
                else -> "Hybrid Animals — $typeNote"
            }
        }

        /**
         * Decrypt + parse file save Criminal Case -> SaveFile.
         * Plaintext adalah dokumen JSON: objek (entri = field
         * top-level, seperti Servis Jaya) atau array (entri =
         * elemen, kunci tampilan "criminalcase/<indeks>").
         * Plaintext yang bukan objek/array ditolak (fail-closed).
         * Material kunci blank.png disimpan terpisah di
         * SaveStore.criminalCase oleh pemanggil.
         */
        fun parseCriminalCase(fileName: String, dec: CriminalCaseCrypto.Decrypted): SaveFile? {
            if (!SaveEntry.isValidUtf8(dec.plain)) return null
            val text = String(dec.plain, Charsets.UTF_8)
            val trimmed = text.trim()
            return if (trimmed.startsWith("{")) {
                val top = splitTopLevel(trimmed) ?: return null
                val entries = top.map { (k, v) -> SaveEntry(k, v, EntryStatus.OK) }
                SaveFile(
                    fileName, "criminalcase:blank.png", entries, isJsonObject = true,
                    criminalCaseDoc = CriminalCaseCrypto.Doc(isArray = false),
                )
            } else if (trimmed.startsWith("[")) {
                val elements = splitTopLevelArray(trimmed) ?: return null
                val entries = elements.mapIndexed { i, raw ->
                    SaveEntry(
                        "criminalcase/$i", raw, EntryStatus.OK,
                        note = "Criminal Case — elemen array indeks $i",
                    )
                }
                SaveFile(
                    fileName, "criminalcase:blank.png", entries, isJsonObject = true,
                    criminalCaseDoc = CriminalCaseCrypto.Doc(isArray = true),
                )
            } else {
                null
            }
        }

        /**
         * Parse file save utama SimCity BuildIt (0.pb) -> SaveFile.
         * Format gzip+protobuf multi-dokumen (tanpa enkripsi):
         * entri = dompet dari dokumen tipe 12 (Simoleons,
         * SimCash, field dompet ketiga) + info pemain/kota
         * dari dokumen tipe 13 (nama, level, XP, kebahagiaan,
         * populasi, kapasitas). SEMUA entri bisa diedit sejak
         * v1.15.1 (permintaan user) — catatan entri info kota
         * mengingatkan bahwa nilainya turunan dan bisa
         * dihitung ulang game. Sejak v1.16.0 ditambah entri
         * inventaris/storage (doc12 f11, kunci "scItem/...").
         * Dokumen disimpan untuk rakit ulang (tanpa edit,
         * payload byte-identik).
         */
        fun parseSimCity(fileName: String, doc: SimCitySave.Doc): SaveFile {
            val entries = listOf(
                SaveEntry(
                    "scPlayerName", JSONObject.quote(doc.playerName), EntryStatus.OK,
                    note = "Nama pemain (dokumen Player + City) — edit sebagai teks ber-kutip",
                ),
                SaveEntry(
                    "scLevel", doc.level.toString(), EntryStatus.OK,
                    note = "Level pemain — normalnya naik dari XP, game bisa menghitung ulang",
                ),
                SaveEntry(
                    "scXp", doc.xp.toString(), EntryStatus.OK,
                    note = "XP pada level yang sedang berjalan",
                ),
                SaveEntry(
                    "scHappiness", doc.happiness.toString(), EntryStatus.OK,
                    note = "Kebahagiaan kota (%) — dihitung game dari layanan kota, edit bisa ditimpa",
                ),
                SaveEntry(
                    "scPopulation", doc.population.toString(), EntryStatus.OK,
                    note = "Populasi kota — dihitung game dari bangunan tempat tinggal, edit bisa ditimpa",
                ),
                SaveEntry(
                    "scCapacity", doc.capacity.toString(), EntryStatus.OK,
                    note = "Kapasitas populasi maksimum saat ini",
                ),
                SaveEntry(
                    "scSimoleons", doc.simoleons.toString(), EntryStatus.OK,
                    note = "Dompet (dokumen state permainan) — saldo Simoleons",
                ),
                SaveEntry(
                    "scSimCash", doc.simCash.toString(), EntryStatus.OK,
                    note = "Dompet (dokumen state permainan) — saldo SimCash",
                ),
                SaveEntry(
                    "scGoldenKeys", doc.goldenKeys.toString(), EntryStatus.OK,
                    note = "Field dompet ketiga — kemungkinan kunci emas, belum terverifikasi",
                ),
            )
            val all = ArrayList<SaveEntry>(entries)
            // Entri mata uang/penghitung v1.37.0 — dibuat
            // hanya bila struktur sumbernya ada di file
            // (filosofi tahan pola: field musiman yang
            // hilang tidak menolak file, entrinya saja
            // yang tidak tampil).
            if (doc.platinumSpan != null) {
                all.add(
                    SaveEntry(
                        "scPlatinumKeys", doc.platinum.toString(), EntryStatus.OK,
                        note = "Kunci Platinum — dokumen state permainan f70 + cermin profil f48; " +
                            "saldo terbukti cocok dengan panel game di save asli",
                    )
                )
            }
            if (doc.vuPointsSpan != null) {
                all.add(
                    SaveEntry(
                        "scVuPoints", doc.vuPoints.toString(), EntryStatus.OK,
                        note = "Poin Vu — dokumen state permainan f26 + cermin profil f29; " +
                            "saldo poin untuk naik level Menara Vu (di-set 9999 oleh tombol Menara Vu Maksimal)",
                    )
                )
            }
            if (doc.lightTokensSpan != null) {
                all.add(
                    SaveEntry(
                        "scLightTokens", doc.lightTokens.toString(), EntryStatus.OK,
                        note = "Token Cahaya — penghitung bernama 'LightTokens' (doc12 f101) musim berjalan",
                    )
                )
            }
            if (doc.mayorPassSpan != null) {
                all.add(
                    SaveEntry(
                        "scMayorPassPoints", doc.mayorPassPoints.toString(), EntryStatus.OK,
                        note = "Poin Pas Wali Kota — penghitung doc12 f101 musim berjalan " +
                            "(id penghitung dicari saat parse; bukan 'LightTokens')",
                    )
                )
            }
            // Entri v1.38.0 — pola yang sama (hanya bila
            // struktur sumbernya ada di file).
            // ID Akun (item 9): selalu ada (framing wajib
            // ada agar parse lolos). Mengeditnya menulis
            // ulang ID di framing + semua posisi
            // strukturalnya di dokumen — BERISIKO: save
            // bisa tidak dikenali akun/server; aplikasi
            // memperingatkan saat Simpan File.
            all.add(
                SaveEntry(
                    "scPlayerId", doc.playerId.toString(), EntryStatus.OK,
                    note = "ID akun pemain (framing 0.pb + posisi struktural di dokumen) — " +
                        "mengubah ID BERISIKO: save bisa tidak dikenali akun/server, " +
                        "ditolak, atau ditimpa; risiko ditanggung pengguna",
                )
            )
            if (doc.neoSimoleonsSpan != null) {
                all.add(
                    SaveEntry(
                        "scNeoSimoleons", doc.neoSimoleons.toString(), EntryStatus.OK,
                        note = "Neo Simoleons — dokumen state permainan f76, tanpa cermin; " +
                            "saldo muncul di save tepat saat ekonomi Omega aktif " +
                            "(kandidat terkuat audit fitur — cocokkan dengan panel NeoBank)",
                    )
                )
            }
            if (doc.cityNameSpan != null) {
                all.add(
                    SaveEntry(
                        "scCityName", JSONObject.quote(doc.cityName), EntryStatus.OK,
                        note = "Nama kota (profil f58) — edit sebagai teks ber-kutip; " +
                            "salinan di file cache 64.pb tidak ikut berubah",
                    )
                )
            }
            if (doc.bioSpan != null) {
                all.add(
                    SaveEntry(
                        "scBio", JSONObject.quote(doc.bio), EntryStatus.OK,
                        note = "Bio pemain (dokumen Player + City f39) — edit sebagai teks ber-kutip",
                    )
                )
            }
            // Entri v1.40.0 — pola yang sama (hanya bila
            // struktur sumbernya ada di file).
            if (doc.hasComCopies) {
                all.add(
                    SaveEntry(
                        "scComPoints", doc.comPoints.toString(), EntryStatus.OK,
                        note = "Poin Kontes Wali Kota (CoM) — tersimpan di 3 salinan lokal " +
                            "yang selalu sama (doc12 f69.3 + f81, doc13 f17) dan ketiganya " +
                            "ditulis sekaligus. RISIKO: papan peringkat CoM berasal dari " +
                            "server — belum terbukti skor yang tampil dibaca dari salinan " +
                            "lokal ini; server bisa menimpa/menolak",
                    )
                )
            }
            if (doc.hasWarState) {
                all.add(
                    SaveEntry(
                        "scWarPoints", doc.warPoints.toString(), EntryStatus.OK,
                        note = "Poin Perang kumulatif (doc12 f96.46) — hanya field ini yang " +
                            "ditulis. Peringkat (f45, sekarang ${doc.warRank}) dan ambang " +
                            "berikutnya (f47, sekarang ${doc.warNextThreshold}) DIPELIHARA " +
                            "GAME dari poin ini, tidak ditulis. RISIKO: perang klub " +
                            "disinkronkan ke server; server bisa menimpa nilai ini",
                    )
                )
            }
            // Penghitung f101 generik (v1.38.0): record
            // selain dua yang berentri khusus (Token
            // Cahaya + Poin Pas) menjadi entri
            // "scCounter/<id>" — token musim depan yang
            // lahir sebagai record baru langsung bisa
            // diedit tanpa rilis aplikasi baru.
            for (counter in doc.namedCounters) {
                if (counter.span == doc.lightTokensSpan) continue
                if (counter.span == doc.mayorPassSpan) continue
                all.add(
                    SaveEntry(
                        "scCounter/${counter.id}", counter.value.toString(), EntryStatus.OK,
                        note = "Penghitung bernama doc12 f101 '${counter.id}'" +
                            (if (counter.cap > 0) " — batas atas ${counter.cap}" else "") +
                            " (token musiman generik)",
                    )
                )
            }
            // Inventaris/storage (doc12 f11): satu entri per
            // item — kunci "scItem/<id>" untuk id yang dikenal
            // (jumlah bisa diedit bebas; 0 = kosong, entri
            // dipertahankan seperti perilaku game) dan
            // "scItem/#<hash>" untuk hash yang belum
            // teridentifikasi. Pengecualian v1.37.0: hash
            // GoldenTicket tampil sebagai entri khusus
            // scGoldenTickets (punya cermin doc15 f93),
            // ditaruh persis di posisi entri f11 aslinya.
            var ticketsSeen = false
            for ((hash, count) in doc.inventory) {
                if (hash == SimCitySave.GOLDEN_TICKET_HASH) {
                    ticketsSeen = true
                    all.add(
                        SaveEntry(
                            "scGoldenTickets", count.toString(), EntryStatus.OK,
                            note = "Tiket Emas — stok item 'GoldenTicket' di storage + cermin " +
                                "profil f93; keduanya ditulis bersama",
                        )
                    )
                    continue
                }
                val id = SimCitySave.knownId(hash)
                if (id != null) {
                    all.add(
                        SaveEntry(
                            "scItem/$id", count.toString(), EntryStatus.OK,
                            note = "Stok storage SimCity — item/bangunan '$id'",
                        )
                    )
                } else {
                    all.add(
                        SaveEntry(
                            "scItem/#$hash", count.toString(), EntryStatus.OK,
                            note = "Stok storage SimCity — ID $hash belum teridentifikasi",
                        )
                    )
                }
            }
            if (!ticketsSeen) {
                // File belum punya Tiket Emas: entri tetap
                // ditawarkan (nilai 0) supaya bisa di-set;
                // selama tidak diedit ia tidak menulis
                // apa pun (lihat jalur rakit di atas).
                all.add(
                    SaveEntry(
                        "scGoldenTickets", "0", EntryStatus.OK,
                        note = "Tiket Emas — stok item 'GoldenTicket' di storage + cermin " +
                            "profil f93; keduanya ditulis bersama",
                    )
                )
            }
            return SaveFile(
                fileName, "simcity:0.pb", all, isJsonObject = true,
                simCityDoc = doc,
            )
        }

        /**
         * File.pb SimCity SELAIN 0.pb (64/65/67/71/73.pb):
         * daun protobuf generik dari SimCityPb menjadi entri
         * "pb/<jalur>" — varint sebagai angka polos, string
         * sebagai teks JSON ber-kutip, biner/fixed/grup
         * sebagai entri hanya-lihat.
         */
        fun parseSimCityPb(fileName: String, doc: SimCityPb.Doc): SaveFile {
            val entries = doc.leaves.map { leaf ->
                when (leaf.kind) {
                    SimCityPb.KIND_VARINT -> SaveEntry(
                        "pb/${leaf.path}", leaf.text, EntryStatus.OK,
                        note = "Field protobuf SimCity (angka) — ${leaf.path}",
                    )
                    SimCityPb.KIND_STRING -> SaveEntry(
                        "pb/${leaf.path}", JSONObject.quote(leaf.text), EntryStatus.OK,
                        note = "Field protobuf SimCity (teks) — ${leaf.path}",
                    )
                    else -> SaveEntry(
                        "pb/${leaf.path}", leaf.text, EntryStatus.OK,
                        readOnly = true,
                        note = "Data biner SimCity — hanya lihat (${leaf.path})",
                    )
                }
            }
            return SaveFile(
                fileName, "simcity:pb", entries, isJsonObject = true,
                simCityPbDoc = doc,
            )
        }

        /**
         * File "ids" SimCity: teks ASCII pola id pemain,
         * diedit sebagai satu entri teks utuh ber-kutip JSON.
         */
        fun parseSimCityIds(fileName: String, text: String): SaveFile {
            val entry = SaveEntry(
                "scIdsText", JSONObject.quote(text), EntryStatus.OK,
                note = "Isi file ids SimCity (id pemain dkk.) — teks utuh",
            )
            return SaveFile(
                fileName, "simcity:ids", listOf(entry), isJsonObject = true,
                isSimCityIds = true,
            )
        }

        /**
         * File save.dat Happy Mall Story: entri header
         * (versi, xor_key, status SHA-256, field_a — semua
         * hanya-lihat) + field bernama per seksi dari peta
         * audit (v1.25.0; kunci "hm/<path field>", label
         * tampil = kunci itu sendiri, tanpa label KeyLabels).
         * Field struktural + blok unknown tampil hanya-lihat;
         * blok mentah tampil sebagai entri hex "data mentah
         * (dipertahankan)". Bila peta field tidak cocok
         * persis dengan struktur file (parseFields null),
         * jatuh ke mode lama: 7 seksi sebagai entri hex
         * (v2: satu entri payload utuh, tanpa offset seksi).
         */
        fun parseHappyMall(fileName: String, doc: HappyMallSave.Doc): SaveFile {
            val entries = ArrayList<SaveEntry>()
            entries.add(
                SaveEntry(
                    "hmVersion", doc.version.toString(), EntryStatus.OK,
                    readOnly = true,
                    note = "Versi format save.dat Happy Mall Story",
                )
            )
            entries.add(
                SaveEntry(
                    "hmXorKey",
                    JSONObject.quote("0x%08x".format(doc.xorKey)),
                    EntryStatus.OK,
                    readOnly = true,
                    note = "Kunci XOR tersimpan di header file itu sendiri (game membacanya dari file — bukan kunci rahasia)",
                )
            )
            entries.add(
                SaveEntry(
                    "hmSha256",
                    JSONObject.quote("cocok — SHA-256 payload sesuai header"),
                    EntryStatus.OK,
                    readOnly = true,
                    note = "Status verifikasi SHA-256 payload (dihitung ulang setiap simpan)",
                )
            )
            if (doc.version == 3) {
                entries.add(
                    SaveEntry(
                        "hmFieldA", doc.fieldA.toString(), EntryStatus.OK,
                        readOnly = true,
                        note = "field_a header — dipertahankan apa adanya saat simpan",
                    )
                )
                val fields = HappyMallSave.parseFields(doc)
                if (fields != null) {
                    for (f in fields) {
                        val rawValue = when (f.kind) {
                            HappyMallSave.FieldKind.RAW ->
                                JSONObject.quote(
                                    HappyMallSave.bytesToHex(f.value as ByteArray)
                                )
                            HappyMallSave.FieldKind.STRZ ->
                                JSONObject.quote(f.value as String)
                            HappyMallSave.FieldKind.F32 ->
                                (f.value as Float).toString()
                            else -> (f.value as Long).toString()
                        }
                        val note = if (f.kind == HappyMallSave.FieldKind.RAW) {
                            "Data mentah (dipertahankan apa adanya) — ${f.note}"
                        } else {
                            f.note
                        }
                        entries.add(
                            SaveEntry(
                                "hm/" + f.path, rawValue, EntryStatus.OK,
                                readOnly = !f.editable,
                                note = note,
                            )
                        )
                    }
                } else {
                    for ((i, name) in HappyMallSave.SECTION_NAMES.withIndex()) {
                        val sec = doc.sectionBytes(i)
                        entries.add(
                            SaveEntry(
                                "hmSection/$name",
                                JSONObject.quote(HappyMallSave.bytesToHex(sec)),
                                EntryStatus.OK,
                                note = "Seksi $name — hex, ${sec.size} byte (offset blob ${doc.sectionOffsets!![i]}); ubah panjang boleh, offset dihitung ulang",
                            )
                        )
                    }
                }
            } else {
                entries.add(
                    SaveEntry(
                        "hmPayload",
                        JSONObject.quote(HappyMallSave.bytesToHex(doc.payload)),
                        EntryStatus.OK,
                        note = "Payload utuh versi 2 (tanpa offset seksi) — hex, ${doc.payload.size} byte",
                    )
                )
            }
            return SaveFile(
                fileName, "happymall:save.dat", entries, isJsonObject = true,
                happyMallDoc = doc,
            )
        }

        /**
         * File acct.bin Happy Mall Story: struct CAccountData
         * mentah 296 byte tanpa enkripsi — satu entri hex
         * hanya-lihat.
         */
        fun parseHappyMallAcct(fileName: String, bytes: ByteArray): SaveFile {
            val entry = SaveEntry(
                "hmAcctData",
                JSONObject.quote(HappyMallSave.bytesToHex(bytes)),
                EntryStatus.OK,
                readOnly = true,
                note = "acct.bin Happy Mall Story — struct CAccountData mentah ${bytes.size} byte, tanpa enkripsi (hanya lihat)",
            )
            return SaveFile(
                fileName, "happymall:acct.bin", listOf(entry),
                isJsonObject = true, happyMallAcct = bytes,
            )
        }

        /**
         * File state_k3.bin / state_k4.bin Dragon Mania
         * Legends: JSON hasil inflate diurai per key
         * top-level (alur editor JSON seperti PC Simulator);
         * JSON non-objek menjadi satu entri utuh.
         */
        fun parseDml(fileName: String, doc: DmlSave.Doc): SaveFile {
            val keyName = "dml:state_k${doc.kind}.bin"
            val top = splitTopLevel(doc.jsonText)
            return if (top != null) {
                val entries = top.map { (k, v) -> SaveEntry(k, v, EntryStatus.OK) }
                SaveFile(
                    fileName, keyName, entries, isJsonObject = true,
                    dmlDoc = doc,
                )
            } else {
                SaveFile(
                    fileName, keyName,
                    listOf(
                        SaveEntry(
                            "dmlJson", doc.jsonText, EntryStatus.OK,
                            note = "Dokumen JSON DML utuh (bukan objek top-level)",
                        )
                    ),
                    isJsonObject = true, dmlDoc = doc,
                    dmlSingleEntry = true,
                )
            }
        }

        /**
         * File busco_save.json Bus Company Manager: JSON
         * polos (JsonUtility, model Version=4) — entri =
         * field bernama terkurasi (cash, reputasi, level
         * garasi, nama perusahaan, menit waktu game,
         * modal awal) + info hanya-lihat (hari berjalan,
         * jumlah bus/staf). Dokumen mentah disimpan di
         * buscoDoc untuk rakit ulang bedah-token.
         */
        fun parseBusCo(fileName: String, text: String): SaveFile? {
            val doc = BusCoSave.parse(text) ?: return null
            val entries = ArrayList<SaveEntry>()
            for (key in BusCoSave.EDITABLE_KEYS) {
                entries.add(
                    SaveEntry(
                        "busco/$key",
                        BusCoSave.displayValue(doc, key),
                        EntryStatus.OK,
                    )
                )
            }
            val minute = doc.tokens["minute"]?.toFloatOrNull() ?: 0f
            val day = (minute / 1440f).toInt() + 1
            entries.add(
                SaveEntry(
                    "busco/info/hari", day.toString(), EntryStatus.PLAIN,
                    readOnly = true,
                    note = "Hari berjalan diturunkan dari menit waktu game (minute / 1440 + 1) — hanya-lihat.",
                )
            )
            entries.add(
                SaveEntry(
                    "busco/info/armada", "${doc.busCount} bus, ${doc.staffCount} staf",
                    EntryStatus.PLAIN, readOnly = true,
                    note = "Ringkasan isi save — hanya-lihat.",
                )
            )
            return SaveFile(
                fileName, "busco:save", entries, isJsonObject = true,
                buscoDoc = doc,
            )
        }

        /**
         * File folder Saves Cooking Fever (0.save /
         * locs0.save / gardens0.save / tutorials0.save
         * + pasangan slotnya): codec Gear — segel
         * ganda inti segel. Parse menerapkan ketiga cek muat
         * game (fail-closed di CookingSave). Entri
         * info hanya-lihat, KECUALI "cooking/levelAkun"
         * pada berkas MAIN: Level Akun TERBUKTI dari
         * tiga save asli (kata u32 offset 272960
         * data terdekode = 1 -> 2 -> 3, dua nilai cocok
         * screenshot game) — bisa diedit rentang 1..100
         * dengan peringatan kuat (tersinkron server).
         * Bintang/skor/mata uang TIDAK ditemukan
         * wadahnya di berkas lokal mana pun (lihat
         * CookingSave) — tidak ada
         * entri untuk itu. Dokumen disimpan untuk
         * rakit ulang byte-identik (reseal persis
         * seperti game); pasangan slot disinkronkan
         * identik saat simpan (MainActivity).
         */
        fun parseCooking(fileName: String, bytes: ByteArray): SaveFile? {
            val doc = CookingSave.parse(fileName, bytes) ?: return null
            val entries = ArrayList<SaveEntry>()
            entries.add(
                SaveEntry(
                    "cooking/jenis",
                    JSONObject.quote(CookingSave.kindLabel(doc.kind)),
                    EntryStatus.OK,
                    readOnly = true,
                    note = "Jenis berkas Cooking Fever menurut nama berkasnya — hanya-lihat.",
                )
            )
            entries.add(
                SaveEntry(
                    "cooking/ukuran", bytes.size.toString(), EntryStatus.OK,
                    readOnly = true,
                    note = "Ukuran berkas (byte) — hanya-lihat.",
                )
            )
            entries.add(
                SaveEntry(
                    "cooking/segel",
                    JSONObject.quote(
                        "cocok — ketiga cek muat game lolos (kata panjang, word0, masker = hash isi)"
                    ),
                    EntryStatus.OK,
                    readOnly = true,
                    note = "Segel Gear diverifikasi persis seperti pemuat game (CLoadTask): berkas yang segelnya tidak cocok ditolak di sini dan akan ditolak game juga.",
                )
            )
            if (doc.kind == CookingSave.Kind.LOCS || doc.kind == CookingSave.Kind.MAIN) {
                val start = if (doc.kind == CookingSave.Kind.LOCS) 0
                    else CookingSave.MAIN_BLOCK_OFFSET
                val blocks = CookingSave.countLocationBlocks(doc.data, start)
                entries.add(
                    SaveEntry(
                        "cooking/blok", blocks.toString(), EntryStatus.OK,
                        readOnly = true,
                        note = "Blok lokasi 6.424 byte yang cocok pola terbukti (kata pertama + jangkar 86400) di berkas ini — pengukuran atas berkas, hanya-lihat.",
                    )
                )
            }
            val pair = CookingSave.pairName(fileName)
            if (pair != null) {
                entries.add(
                    SaveEntry(
                        "cooking/pasangan",
                        JSONObject.quote(pair),
                        EntryStatus.OK,
                        readOnly = true,
                        note = "Berkas pasangan slot: game menyimpan dua salinan identik dan jatuh ke pasangan bila satu slot ditolak. Menyimpan berkas ini menulis byte yang sama ke pasangannya.",
                    )
                )
            }
            if (doc.kind == CookingSave.Kind.MAIN) {
                val level = CookingSave.accountLevel(doc)
                if (level != null) {
                    entries.add(
                        SaveEntry(
                            "cooking/levelAkun", level.toString(), EntryStatus.OK,
                            readOnly = false,
                            note = "LEVEL AKUN — satu-satunya field Cooking Fever yang TERBUKTI bisa diedit (nilainya cocok di tiga save asli dan screenshot game). PERINGATAN KUAT: level akun TERSINKRON ke server — lompatan level yang besar dalam satu langkah adalah pola yang terbukti menandai akun di game Playrix (akun bisa dibatasi atau di-rollback server). Naikkan SEDIKIT DEMI SEDIKIT saja, dan backup berkas 0.save/1.save asli dulu. Rentang yang diterima editor: 1–100; di luar itu simpan ditolak.",
                        )
                    )
                }
            }
            entries.add(
                SaveEntry(
                    "cooking/status",
                    JSONObject.quote(
                        if (doc.kind == CookingSave.Kind.MAIN)
                            "satu field terbukti bisa diedit: Level Akun — progres/bintang/skor/mata uang tidak ada wadahnya di berkas lokal"
                        else
                            "hanya-lihat — field progres/bintang/skor/mata uang tidak ada wadahnya di berkas lokal"
                    ),
                    EntryStatus.OK,
                    readOnly = true,
                    note = "Semua blok lokasi pada save contoh masih keadaan awal yang identik dan saldo (Coins/Gems) tidak ada di berkas lokal mana pun — hanya di server — jadi tidak ada tombol edit untuk field-field itu. Menekan Simpan menulis ulang byte hasil rakitan (segel dihitung ulang seperti game) ke berkas ini dan pasangannya.",
                )
            )
            return SaveFile(
                fileName, "cooking:gear", entries, isJsonObject = true,
                cookingDoc = doc,
            )
        }

        /**
         * Berkas Orang Susah Simulator (game ke-22,
         * push91): profil.dat (magic OSS2 + gzip + JSON
         * BOM, format 3; semua slot.dat di folder game
         * bisa diedit — multi-slot perintah Kas), profil
         * legacy.json, death-history-v1.json (hanya-lihat)
         * dan cash-aid-pending.json (jumlah PERCOBAAN).
         * Parse ketat [OrangSusahSave] (magic + format +
         * validasi semantik game) — berkas asing yang
         * bentuknya tidak cocok ditolak (fail-closed).
         * Nilai entri angka/bool = token JSON mentah;
         * nama panggilan = string ter-decode.
         */
        fun parseOrangSusah(fileName: String, bytes: ByteArray): SaveFile? {
            val lower = fileName.lowercase()
            val doc = when {
                lower == OrangSusahSave.HISTORY_NAME ->
                    OrangSusahSave.parseDeathHistory(bytes)
                lower == OrangSusahSave.CASH_AID_NAME ->
                    OrangSusahSave.parseCashAid(bytes)
                lower.endsWith(".dat") ||
                    lower == OrangSusahSave.LEGACY_NAME ->
                    // Parse longgar-rentang: berkas hasil
                    // edit manual bebas (push94) harus bisa
                    // dibuka kembali oleh editor sendiri;
                    // struktur tetap fail-closed di parser.
                    OrangSusahSave.parseProfile(
                        bytes, lenientRanges = true,
                    )
                else -> return null
            } ?: return null
            val entries = ArrayList<SaveEntry>()
            fun info(key: String, value: String, note: String) {
                entries.add(
                    SaveEntry(
                        key, JSONObject.quote(value), EntryStatus.OK,
                        readOnly = true, note = note,
                    )
                )
            }
            fun raw(
                key: String, value: String?, note: String,
                readOnly: Boolean = false,
            ) {
                if (value == null) return
                entries.add(
                    SaveEntry(
                        key, value, EntryStatus.OK,
                        readOnly = readOnly, note = note,
                    )
                )
            }
            raw(
                "os/info/ukuran", bytes.size.toString(),
                "Ukuran berkas (byte) — hanya-lihat.",
                readOnly = true,
            )
            when (doc.kind) {
                OrangSusahSave.Kind.PROFILE -> {
                    info(
                        "os/info/jenis",
                        if (doc.magic < 0) {
                            "Profil JSON legacy Orang Susah (format 3)"
                        } else if (doc.gzipped) {
                            "Profil OSS" + doc.magic +
                                " (magic + gzip + JSON, format 3)"
                        } else {
                            "Profil OSS" + doc.magic +
                                " (magic + JSON polos, format 3)"
                        },
                        "Save utama Orang Susah Simulator: profil JsonUtility format 3; isinya (life) adalah string JSON RentalGameState. Tanpa edit, berkas diteruskan byte-identik.",
                    )
                    val owner = OrangSusahSave.profileString(doc, "owner")
                    if (!owner.isNullOrEmpty()) {
                        info(
                            "os/info/pemilik", owner,
                            "Id pemilik save (akun Play Games) — penjaga cloud menolak save pemilik lain; hanya-lihat.",
                        )
                    }
                    val history = OrangSusahSave.historySummaries(doc)
                    info(
                        "os/info/riwayat",
                        history.size.toString() + " entri kematian",
                        if (history.isEmpty()) {
                            "Belum ada kematian tercatat di profil ini — hanya-lihat."
                        } else {
                            history.joinToString(" | ") + " — hanya-lihat."
                        },
                    )
                    info(
                        "os/info/showroom",
                        OrangSusahSave.showroomSummary(doc),
                        "Ringkasan kredit motor showroom dari save — semantik kombinasi field-nya belum terbukti, jadi hanya-lihat (tidak diedit).",
                    )
                    raw(
                        "os/info/gameSeconds",
                        OrangSusahSave.lifeToken(doc, "gameSeconds"),
                        "Detik waktu game berjalan — konteks masa aktif Batu Bacan (expiry dibandingkan ke nilai ini); hanya-lihat.",
                        readOnly = true,
                    )
                    raw(
                        "os/money", OrangSusahSave.lifeToken(doc, "money"),
                        "Saldo tunggal (Rp). Semua pemasukan halal/haram masuk ke saldo ini; tidak ada saldo terpisah.",
                    )
                    raw(
                        "os/halalIncome",
                        OrangSusahSave.lifeToken(doc, "halalIncome"),
                        "Penghitung kumulatif penghasilan halal — bukan saldo; mengubahnya tidak mengubah uang.",
                    )
                    raw(
                        "os/haramIncome",
                        OrangSusahSave.lifeToken(doc, "haramIncome"),
                        "Penghitung kumulatif penghasilan haram — bukan saldo; mengubahnya tidak mengubah uang.",
                    )
                    raw(
                        "os/theftIncome",
                        OrangSusahSave.lifeToken(doc, "theftIncome"),
                        "Penghitung kumulatif hasil copetan (Rp).",
                    )
                    val nick = OrangSusahSave.lifeString(doc, "nickname")
                    if (nick != null) {
                        entries.add(
                            SaveEntry(
                                "os/nickname", nick, EntryStatus.OK,
                                readOnly = false,
                                note = "Nama panggilan pemain di save ini.",
                            )
                        )
                    }
                    for ((key, path) in listOf(
                        "os/vitals/hp" to "hp",
                        "os/vitals/energy" to "energy",
                        "os/vitals/hunger" to "hunger",
                        "os/vitals/hydration" to "hydration",
                        "os/vitals/stamina" to "stamina",
                    )) {
                        raw(
                            key,
                            OrangSusahSave.lifeToken(doc, "vitals", path),
                            "Statistik vital — rentang sah game: HP 0–150, lainnya 0–100; di luar itu save ditolak game dan editor.",
                        )
                    }
                    raw(
                        "os/debt", OrangSusahSave.lifeToken(doc, "debt"),
                        "Utang kontrakan berjalan (Rp).",
                    )
                    raw(
                        "os/requiredPayment",
                        OrangSusahSave.lifeToken(doc, "requiredPayment"),
                        "Jumlah tagihan kontrakan yang harus dibayar (Rp).",
                    )
                    raw(
                        "os/phase", OrangSusahSave.lifeToken(doc, "phase"),
                        "PERCOBAAN: fase kontrakan (0=Tagihan Pertama, 1=Masa Tenggang, 2=Menunggu Bayar, 3=Lunas s.d. Tagihan Berikut, 4=Di usir, 5=Kontrakan Aman, 6=Aman Jatuh Tempo, 7=Belum Sewa). Jadwal Ratna membaca kombinasi fase + deadline — mengubah fase saja bisa tidak konsisten dengan jadwal; jalur aman menagih adalah mengedit utang/tagihannya.",
                    )
                    for ((key, acct, label) in listOf(
                        Triple("os/utang/warteg", "warteg", "Warteg"),
                        Triple("os/utang/padang", "padang", "Warteg Padang"),
                        Triple("os/utang/residentialWarteg", "residentialWarteg", "Warteg Perumahan"),
                        Triple("os/utang/highwayWarteg", "highwayWarteg", "Warteg Jalan Raya"),
                        Triple("os/utang/ngojekWarteg", "ngojekWarteg", "Warteg Ngojek"),
                        Triple("os/utang/workshop", "workshop", "Bengkel"),
                    )) {
                        raw(
                            key,
                            OrangSusahSave.lifeToken(doc, acct, "debt"),
                            "Utang $label (Rp) — 0 = lunas.",
                        )
                    }
                    raw(
                        "os/utang/kelontong",
                        OrangSusahSave.lifeToken(doc, "kelontong", "debt"),
                        "Utang Warung Kelontong (Rp) — batas sah game 0–50.000; di atas itu save ditolak game.",
                    )
                    raw(
                        "os/utang/fuelCredit",
                        OrangSusahSave.lifeToken(doc, "fuelCredit", "debt"),
                        "Utang SPBU/bahan bakar (Rp) — batas sah game 0–50.000; di atas itu save ditolak game.",
                    )
                    raw(
                        "os/utang/phoneDebt",
                        OrangSusahSave.lifeToken(doc, "phoneDebt"),
                        "Utang HP (Rp) — 0 = lunas.",
                    )
                    raw(
                        "os/pinjol/stage",
                        OrangSusahSave.lifeToken(doc, "pinjol", "stage"),
                        "Tahap Pinjol (0=Baru, 1=Selfie Topi, 2=Ulang Selfie, 3=Foto Identitas, 4=Menunggu, 5=Disetujui, 6=Aktif, 7=Lunas). Mengubah tahap mentah = PERCOBAAN (mesin status membaca timestamp pengajuan); untuk melunasi pakai tombol Pinjol Lunas.",
                    )
                    raw(
                        "os/pinjol/installmentsPaid",
                        OrangSusahSave.lifeToken(doc, "pinjol", "installmentsPaid"),
                        "Angsuran Pinjol yang sudah dibayar (0–4; angsuran Rp 600.000 x 4).",
                    )
                    raw(
                        "os/pinjol/feeDays",
                        OrangSusahSave.lifeToken(doc, "pinjol", "feeDays"),
                        "Jumlah hari biaya harian Pinjol (Rp 50.000/hari) yang sudah berjalan.",
                    )
                    raw(
                        "os/phoneCredit/total",
                        OrangSusahSave.lifeToken(doc, "phoneCredit", "total"),
                        "Total kredit HP (Rp) — cicilan berjalan; tombol Nol-kan Utang SENGAJA tidak menyentuh cicilan ini.",
                    )
                    raw(
                        "os/phoneCredit/paidInstallments",
                        OrangSusahSave.lifeToken(doc, "phoneCredit", "paidInstallments"),
                        "Cicilan kredit HP yang sudah dibayar.",
                    )
                    raw(
                        "os/batuBacanExpiresAt",
                        OrangSusahSave.lifeToken(doc, "batuBacanExpiresAt"),
                        "PERCOBAAN: Batu Bacan (pengganda penghasilan haram) aktif sampai detik game ini. Tombol Batu Bacan +24 Jam mengisinya gameSeconds + 86.400 dan menambahkan itemnya bila belum ada.",
                    )
                    raw(
                        "os/duelWins",
                        OrangSusahSave.lifeToken(doc, "pedestrianDuelWins"),
                        "Kemenangan duel pejalan kaki — 10 atau lebih membuka gelar Jagoan Wilayah (konstanta game).",
                    )
                    raw(
                        "os/titleCreditLocations",
                        OrangSusahSave.lifeToken(doc, "titleCreditLocations"),
                        "Bitmask lokasi yang sudah memberi kredit gelar duel.",
                    )
                    raw(
                        "os/polisi/caughtPickpocket",
                        OrangSusahSave.lifeToken(doc, "caughtPickpocket"),
                        "PERCOBAAN: true = sedang tercatat tertangkap copet. Membersihkan status polisi yang konsisten memakai tombol Bersihkan Status Polisi (membersihkan semua field polisi sekaligus, meniru save yang tidak pernah tertangkap).",
                    )
                    raw(
                        "os/pendingAmount",
                        OrangSusahSave.profileToken(doc, "pendingAmount"),
                        "PERCOBAAN: jumlah kwitansi bantuan tunai yang tertunda (Rp) — klaimnya divalidasi alur iklan di runtime, bukan di save.",
                    )
                    raw(
                        "os/pref/effects",
                        OrangSusahSave.profileToken(doc, "preferences", "effects"),
                        "Volume efek suara (0–1).",
                    )
                    raw(
                        "os/pref/music",
                        OrangSusahSave.profileToken(doc, "preferences", "music"),
                        "Volume musik (0–1).",
                    )
                    for ((key, field, label) in listOf(
                        Triple("os/pref/hideFight", "hideFight", "Sembunyikan adegan duel"),
                        Triple("os/pref/hidePocongFight", "hidePocongFight", "Sembunyikan adegan duel pocong"),
                        Triple("os/pref/hidePakOgahTutorial", "hidePakOgahTutorial", "Sembunyikan tutorial Pak Ogah"),
                    )) {
                        raw(
                            key,
                            OrangSusahSave.profileToken(doc, "preferences", field),
                            "$label (true/false).",
                        )
                    }
                    for (item in OrangSusahSave.itemInfos(doc)) {
                        entries.add(
                            SaveEntry(
                                "os/item/" + item.id,
                                item.quantity.toString(),
                                EntryStatus.OK,
                                readOnly = false,
                                note = "Item dimiliki: " + item.name +
                                    " (" + item.category + ")" +
                                    (if (item.equipped) " — sedang dipakai" else "") +
                                    ". Ubah kuantitasnya (0 = tumpukan dikosongkan, entri tetap ada). Nama/kategori item tidak diubah editor.",
                            )
                        )
                    }
                    val sticks = OrangSusahSave.stickCounts(doc)
                    for ((i, count) in sticks.withIndex()) {
                        entries.add(
                            SaveEntry(
                                "os/rokok/$i", count.toString(),
                                EntryStatus.OK,
                                readOnly = false,
                                note = "Batang rokok produk ke-${i + 1} di inventaris rokok.",
                            )
                        )
                    }
                }
                OrangSusahSave.Kind.DEATH_HISTORY -> {
                    info(
                        "os/info/jenis",
                        "Riwayat kematian Orang Susah (death-history-v1.json)",
                        "Berkas riwayat kematian lintas-run — hanya-lihat di editor ini (mengedit riwayat tidak mengubah progres run berjalan).",
                    )
                    val history = OrangSusahSave.historySummaries(doc)
                    info(
                        "os/info/riwayat",
                        history.size.toString() + " entri kematian",
                        if (history.isEmpty()) {
                            "Belum ada kematian tercatat — hanya-lihat."
                        } else {
                            history.joinToString(" | ") + " — hanya-lihat."
                        },
                    )
                }
                OrangSusahSave.Kind.CASH_AID -> {
                    info(
                        "os/info/jenis",
                        "Kwitansi bantuan tertunda Orang Susah (cash-aid-pending.json)",
                        "Kwitansi bantuan tunai yang menunggu klaim — jumlahnya PERCOBAAN (klaim divalidasi alur iklan di runtime).",
                    )
                    val pid = OrangSusahSave.profileString(doc, "id")
                    if (!pid.isNullOrEmpty()) {
                        info(
                            "os/info/id", pid,
                            "Id kwitansi bantuan — hanya-lihat.",
                        )
                    }
                    raw(
                        "os/pendingAmount",
                        OrangSusahSave.profileToken(doc, "amount"),
                        "PERCOBAAN: jumlah bantuan tertunda (Rp) di kwitansi ini.",
                    )
                }
            }
            return SaveFile(
                fileName, "orangsusah:oss2", entries, isJsonObject = true,
                orangSusahDoc = doc,
            )
        }

        /**
         * Berkas ini kandidat save PvZ 2? (nama berkas
         * profil dikenal + magic RTON; parse ketatnya
         * di [parsePvz2]).
         */
        fun isPvz2File(fileName: String, bytes: ByteArray): Boolean =
            Pvz2Save.isPvz2File(fileName, bytes)

        /**
         * File save Plants vs. Zombies 2 (RTON mentah +
         * trailer "DONE"; game katalog ke-23, push92):
         * pp.dat/snapshot1.dat/snapshot2.dat =
         * PlayerInfo (tanaman dimiliki + powerup yang
         * bisa diedit), local_profiles =
         * PlayerInfoLocalSaveData (progres dunia —
         * penyelesaian level lewat tombol tertahan),
         * global_save_data = GlobalSaveData (kontainer
         * unlock — hanya-lihat, himpunan id sahnya
         * tidak terbukti), draper_<id>/loot<id> =
         * telemetri/jadwal loot (hanya-lihat). Lihat
         * [Pvz2Save] untuk peta field + batas editor.
         */
        fun parsePvz2(fileName: String, bytes: ByteArray): SaveFile? {
            val doc = Pvz2Save.parse(fileName, bytes) ?: return null
            val entries = ArrayList<SaveEntry>()
            fun info(key: String, value: String, note: String) {
                entries.add(
                    SaveEntry(
                        key, JSONObject.quote(value), EntryStatus.OK,
                        readOnly = true, note = note,
                    )
                )
            }
            fun raw(
                key: String, value: String?, note: String,
                readOnly: Boolean = false,
            ) {
                if (value == null) return
                entries.add(
                    SaveEntry(
                        key, value, EntryStatus.OK,
                        readOnly = readOnly, note = note,
                    )
                )
            }
            raw(
                "pvz2/info/ukuran", bytes.size.toString(),
                "Ukuran berkas (byte) — hanya-lihat.",
                readOnly = true,
            )
            val data = doc.objdata()
            when (doc.kind) {
                Pvz2Save.Kind.PLAYER_INFO -> {
                    info(
                        "pvz2/info/jenis",
                        "Profil pemain Plants vs. Zombies 2 (PlayerInfo, RTON)",
                        "Satu dari trio profil (pp.dat + snapshot1.dat + snapshot2.dat): ketiganya ditulis IDENTIK saat kamu menyimpan berkas mana pun dari trio ini — meniru keadaan konsisten game (pada save asli, pp.dat dan snapshot2.dat byte-identik).",
                    )
                    val nama = data?.let { Pvz2Save.strOf(Pvz2Save.get(it, "n")) }
                    if (!nama.isNullOrEmpty()) {
                        info(
                            "pvz2/info/nama", nama,
                            "Nama profil di dalam game — hanya-lihat.",
                        )
                    }
                    val uid = doc.mainObject()?.let { Pvz2Save.strOf(Pvz2Save.get(it, "uid")) }
                    if (!uid.isNullOrEmpty()) {
                        info(
                            "pvz2/info/uid", uid,
                            "Id profil (string 0x81, tidak masuk tabel string RTON) — hanya-lihat.",
                        )
                    }
                    val lmp = data?.let { Pvz2Save.strOf(Pvz2Save.get(it, "l")) }
                    if (!lmp.isNullOrEmpty()) {
                        info(
                            "pvz2/info/petaTerakhir", lmp,
                            "Level terakhir dimainkan menurut profil ini (kunci minifikasi 'l') — hanya-lihat.",
                        )
                    }
                    // Mata uang blok profil (TERBUKTI,
                    // ): entri edit per
                    // mata uang. Field tc/s/zs/tp tetap
                    // INDIKASI — tidak dibangun.
                    if (data != null) {
                        for ((field, label) in Pvz2Save.CURRENCY_FIELDS) {
                            val v = Pvz2Save.numOf(Pvz2Save.get(data, field))
                            if (v != null) {
                                raw(
                                    "pvz2/curr/$field", v.toString(),
                                    "Mata uang $label di blok profil pp.dat (TERBUKTI, bedah §10: posisi + urutan blok cocok dengan panduan pp.dat dan 'c' terbukti bergerak sebagai koin). " +
                                        "Rentang edit 0–999999999 (fail-closed). Edit ditulis identik ke pp.dat + snapshot1.dat + snapshot2.dat.",
                                )
                            }
                        }
                    }
                    for (plant in Pvz2Save.plants(doc)) {
                        val stored = plant.level
                        if (stored != null) {
                            // plis.l BASIS-0 (TERBUKTI
                            // §10.4): entri menampilkan
                            // level TAMPIL = tersimpan + 1
                            // (perbaikan off-by-one
                            // push93; push92 menampilkan
                            // nilai mentah basis-0).
                            raw(
                                "pvz2/plant/${plant.id}", (stored + 1).toString(),
                                "Level tanaman id ${plant.id} (id internal urutan Almanak; 12 tanaman save asli terpetakan persis ke set tutorial + Mesir). " +
                                    "Yang tampil di sini LEVEL TAMPIL 1–20; tersimpan di berkas basis-0 (Lv.1 tersimpan 0). " +
                                    "Batas level asli per tanaman 10/15/20 menurut katalog game — melewati batas tanaman yang bersangkutan belum teruji. " +
                                    "Mengedit entri ini hanya bisa lewat toggle Mode Edit Level di grup PLANTS VS. ZOMBIES 2.",
                            )
                        } else {
                            info(
                                "pvz2/plant/${plant.id}", "?",
                                "Level tanaman id ${plant.id}. Nilai level tersimpan bukan angka terbukti — hanya-lihat.",
                            )
                        }
                        if (plant.x != null) {
                            raw(
                                "pvz2/seed/${plant.id}", plant.x.toString(),
                                "Paket biji tanaman id ${plant.id} (plis.x, TERBUKTI §10.5). " +
                                    "Rentang edit 0–99999 (fail-closed). Total kebutuhan Lv.1 ke Lv.20 = 5.788 paket menurut kurva LevelXP katalog.",
                            )
                        }
                        if (plant.m != null && stored != null) {
                            if (stored >= (Pvz2Save.PLANT_LEVEL_EDIT_MAX - 1).toLong()) {
                                raw(
                                    "pvz2/mastery/${plant.id}", plant.m.toString(),
                                    "Mastery tanaman id ${plant.id} (plis.m, dari 1; 0 = belum ada; TERBUKTI §10.5). " +
                                        "Tanaman ini sudah level tampil maksimum sehingga mastery boleh disetel. Rentang edit 0–200 (fail-closed).",
                                )
                            } else {
                                raw(
                                    "pvz2/mastery/${plant.id}", plant.m.toString(),
                                    "Mastery tanaman id ${plant.id} TERKUNCI: mastery hanya boleh disetel bila tanaman sudah level tampil maksimum (Lv.20); tanaman ini baru Lv.${stored + 1}. " +
                                        "Naikkan dulu levelnya lewat Mode Edit Level — build menolak mastery untuk tanaman belum level maks (fail-closed).",
                                    readOnly = true,
                                )
                            }
                        }
                    }
                    for (power in Pvz2Save.powerups(doc)) {
                        val note = "Jumlah powerup ${power.name} (wadah pr.i; semantik jumlah TERBUKTI sejak bedah §10.7 — id unlock grup fitur cocok persis dengan powerup yang dimiliki). Rentang edit 0–999999."
                        if (power.count != null) {
                            raw("pvz2/power/${power.name}", power.count.toString(), note)
                        } else {
                            info(
                                "pvz2/power/${power.name}", "?",
                                "$note Nilai tersimpan bukan angka terbukti — hanya-lihat.",
                            )
                        }
                    }
                    info(
                        "pvz2/info/kontainerGlobal",
                        "Kontainer unlock ada di berkas global_save_data",
                        "m_unlockedPlants / m_unlockedGameFeatures / m_unlockedMapGates tinggal di berkas global_save_data di folder yang sama — buka berkas itu untuk melihat isinya (hanya-lihat: himpunan id sahnya tidak terbukti, jadi editor tidak menambah apa pun ke sana).",
                    )
                }
                Pvz2Save.Kind.LOCAL_PROFILES -> {
                    info(
                        "pvz2/info/jenis",
                        "Data lokal pemain Plants vs. Zombies 2 (PlayerInfoLocalSaveData, RTON)",
                        "Progres level per dunia tinggal di berkas ini (WorldData). Penyelesaian level dilakukan lewat tombol di grup DUNIA & LEVEL (digergang toggle Mode Edit Level); sesudah berkas ini disimpan, cermin dunia di trio pp.dat/snapshot ikut disinkronkan editor.",
                    )
                    val idx = data?.let { Pvz2Save.numOf(Pvz2Save.get(it, "ProfileIndex")) }
                    if (idx != null) {
                        info(
                            "pvz2/info/indeksProfil", idx.toString(),
                            "Indeks profil — angka yang sama menjadi akhiran nama berkas draper_/loot di folder ini. Hanya-lihat.",
                        )
                    }
                    val last = data?.let { Pvz2Save.strOf(Pvz2Save.get(it, "LastLevelPlayed")) }
                    if (!last.isNullOrEmpty()) {
                        info(
                            "pvz2/info/levelTerakhir", last,
                            "Level terakhir dimainkan — hanya-lihat.",
                        )
                    }
                    val obtained = data?.let { d ->
                        (Pvz2Save.get(d, "LastPlantObtained") as? Pvz2Save.N.Arr)
                            ?.items?.mapNotNull { Pvz2Save.strOf(it) }
                            ?.firstOrNull { it.isNotEmpty() }
                    }
                    if (!obtained.isNullOrEmpty()) {
                        info(
                            "pvz2/info/tanamanTerakhir", obtained,
                            "Tanaman terakhir diperoleh (nama internal game) — hanya-lihat.",
                        )
                    }
                    val progress = Pvz2Save.worldProgress(doc)
                    for (world in Pvz2Save.WORLDS) {
                        val done = progress[world.id]
                            ?.count { it in 1..world.levels } ?: 0
                        info(
                            "pvz2/info/world/${world.id}",
                            "$done/${world.levels} level selesai — ${world.name}",
                            "Progres WorldData dunia ${world.name} (WorldID ${world.id}). " +
                                if (world.id <= 2) {
                                    "Pemetaan WorldID terbukti dari save asli. Selesaikan lewat tombol dunia di grup DUNIA & LEVEL (toggle Mode Edit Level)."
                                } else {
                                    "Pemetaan WorldID ${world.id} ke dunia ini mengikuti urutan perjalanan kanonik PvZ 2 (INDIKASI). Selesaikan lewat tombol dunia di grup DUNIA & LEVEL (toggle Mode Edit Level)."
                                },
                        )
                    }
                }
                Pvz2Save.Kind.GLOBAL -> {
                    info(
                        "pvz2/info/jenis",
                        "Data global Plants vs. Zombies 2 (GlobalSaveData, RTON)",
                        "Kontainer unlock resmi game — pada save asli isinya kosong/terbatas (lihat entri di bawah). Berkas pendamping global_save_data.hash TIDAK disentuh editor: cakupan hash itu tidak terbukti sesudah pengujian menyeluruh dan tidak ada rujukan padanya di biner game.",
                    )
                    val (plantsG, featuresG, gatesG) = Pvz2Save.globalUnlocks(doc)
                    info(
                        "pvz2/info/tanamanGlobal",
                        if (plantsG.isEmpty()) "kosong (0)" else plantsG.joinToString(", "),
                        "m_unlockedPlants di berkas global — kosong pada save asli padahal tanaman dimiliki: tanaman yang benar-benar dimiliki hidup di plis pp.dat. Hanya-lihat (himpunan id sah tidak terbukti).",
                    )
                    info(
                        "pvz2/info/fitur",
                        if (featuresG.isEmpty()) "kosong (0)" else featuresG.joinToString(", "),
                        "m_unlockedGameFeatures — id fitur yang terbuka. Identitas tiap id tidak diketahui (hanya 83 yang teramati di save asli), jadi hanya-lihat.",
                    )
                    info(
                        "pvz2/info/gerbang",
                        if (gatesG.isEmpty()) "kosong (0)" else gatesG.joinToString(", "),
                        "m_unlockedMapGates — kosong padahal dunia egypt sudah dimainkan: gerbang BUKAN mekanisme buka dunia normal (dunia terbuka lewat WorldData local_profiles). Hanya-lihat.",
                    )
                    info(
                        "pvz2/info/pembelian",
                        Pvz2Save.purchasedCount(doc).toString() + " transaksi",
                        "m_purchasedNonconsumableTransactions — pembelian non-consumable berpola receipt server; tidak ada bentuk entri lokal yang terbukti untuk ditambah. Hanya-lihat.",
                    )
                }
                Pvz2Save.Kind.DRAPER -> {
                    info(
                        "pvz2/info/jenis",
                        "Data penawaran/iklan Plants vs. Zombies 2 (DraperSaveData, RTON)",
                        "Berkas telemetri penawaran dalam game (stempel waktu + bendera) — teridentifikasi dari save asli, bukan data progres. Hanya-lihat; editor tidak mengubahnya.",
                    )
                }
                Pvz2Save.Kind.LOOT -> {
                    info(
                        "pvz2/info/jenis",
                        "Jadwal loot Plants vs. Zombies 2 (LootSaveData, RTON)",
                        "Berkas jadwal drop loot (pengatur waktu float64) — teridentifikasi dari save asli, bukan dompet/progres. Hanya-lihat; editor tidak mengubahnya.",
                    )
                }
            }
            return SaveFile(
                fileName, "pvz2:rton", entries, isJsonObject = true,
                pvz2Doc = doc,
            )
        }

        /**
         * Berkas ini kandidat data CDN PvZ 2? (nama
         * persis PlantLevels/PlantMastery/
         * PlantProperties.rton + magic RTON versi 1;
         * parse ketatnya di [parsePvz2Cdn]).
         */
        fun isPvz2CdnFile(fileName: String, bytes: ByteArray): Boolean =
            Pvz2Cdn.isCdnFile(fileName, bytes)

        /**
         * Deteksi berkas.rton GENERIK PvZ 2 (push96):
         * nama.rton apa pun selain tiga berkas panel
         * khusus, magic RTON dialek CDN cocok, dan parse
         * ketat berhasil. Pemanggil (MainActivity) wajib
         * MENAMBAH syarat petunjuk folder CDN.* — nama
         * saja tidak cukup (berkas.rton di luar folder
         * CDN tetap ditolak seperti sebelumnya).
         */
        fun isPvz2CdnGenericFile(fileName: String, bytes: ByteArray): Boolean =
            Pvz2Cdn.isGenericCdnFile(fileName, bytes)

        /**
         * File data CDN Plants vs. Zombies 2 :
         * PlantLevels.rton = kurva LevelXP/LevelCoins +
         * SeedPacketCost + LevelCap per tanaman;
         * PlantMastery.rton = kurva biaya mastery
         * global; PlantProperties.rton = statistik dasar
         * per tanaman (Cost/Hitpoints/PacketCooldown/
         * StartingCooldown — hanya field skalar yang
         * teridentifikasi jelas; Damage BUKAN skalar di
         * sini — ia tier string + RTID proyektil, jadi
         * tidak dibangun). Entri ditampilkan per tanaman
         * sebagai "Nama (id N)" dari katalog
         * [Pvz2Plants] + alias CDN berkas itu sendiri.
         */
        fun parsePvz2Cdn(fileName: String, bytes: ByteArray): SaveFile? {
            val doc = Pvz2Cdn.parse(fileName, bytes) ?: return null
            val entries = ArrayList<SaveEntry>()
            fun info(key: String, value: String, note: String) {
                entries.add(
                    SaveEntry(
                        key, JSONObject.quote(value), EntryStatus.OK,
                        readOnly = true, note = note,
                    )
                )
            }
            fun raw(
                key: String, value: String?, note: String,
                readOnly: Boolean = false,
            ) {
                if (value == null) return
                entries.add(
                    SaveEntry(
                        key, value, EntryStatus.OK,
                        readOnly = readOnly, note = note,
                    )
                )
            }
            raw(
                "pvzc/info/ukuran", bytes.size.toString(),
                "Ukuran berkas (byte) — hanya-lihat.",
                readOnly = true,
            )
            when (doc.kind) {
                Pvz2Cdn.Kind.PLANT_LEVELS -> {
                    info(
                        "pvzc/info/jenis",
                        "Data level tanaman Plants vs. Zombies 2 (PlantLevels, CDN)",
                        "Kurva biaya naik level + ambang buka per tanaman dari berkas data game. " +
                            "Editan di sini mengubah DATA GAME (bukan save): berlaku untuk semua profil, " +
                            "dan tertimpa bila server menurunkan versi CDN baru (PushKey).",
                    )
                    for (obj in Pvz2Cdn.objects(doc)) {
                        val alias = Pvz2Cdn.aliasOf(doc, obj) ?: continue
                        val data = Pvz2Cdn.objdataOf(doc, obj) ?: continue
                        val id = Pvz2Plants.idOfAlias(alias)
                        val name = Pvz2Plants.nameOfAlias(alias)
                        val label = if (name != null && id != null) {
                            "$name (id $id)"
                        } else {
                            alias
                        }
                        info(
                            "pvzc/levels/$alias/info", label,
                            "Tanaman $label — alias CDN \"$alias\". Entri di bawahnya: batas level, " +
                                "paket biji untuk buka, dan paket naik level per langkah.",
                        )
                        val cap = Pvz2Cdn.get(doc, data, "LevelCap")
                        if (Pvz2Cdn.isIntNode(cap)) {
                            raw(
                                "pvzc/levels/$alias/cap",
                                Pvz2Cdn.numOf(cap).toString(),
                                "Batas level tanaman ini di data game (LevelCap).",
                            )
                        }
                        val spc = Pvz2Cdn.get(doc, data, "SeedPacketCost")
                        if (Pvz2Cdn.isIntNode(spc)) {
                            raw(
                                "pvzc/levels/$alias/spc",
                                Pvz2Cdn.numOf(spc).toString(),
                                "Paket biji yang dibutuhkan untuk MEMBUKA tanaman ini (SeedPacketCost).",
                            )
                        }
                        val xp = Pvz2Cdn.get(doc, data, "LevelXP") as? Pvz2Cdn.N.Arr
                        if (xp != null) {
                            for (i in xp.items.indices) {
                                val v = Pvz2Cdn.numOf(xp.items[i]) ?: continue
                                raw(
                                    "pvzc/levels/$alias/xp/$i", v.toString(),
                                    "Paket biji untuk naik dari Lv.${i + 1} ke Lv.${i + 2}.",
                                )
                            }
                        }
                    }
                }
                Pvz2Cdn.Kind.PLANT_MASTERY -> {
                    info(
                        "pvzc/info/jenis",
                        "Data mastery tanaman Plants vs. Zombies 2 (PlantMastery, CDN)",
                        "Kurva biaya mastery global: naik ke mastery M(k) memakai paket LevelXP[k-1] + koin LevelCoins[k-1]. " +
                            "Editan mengubah DATA GAME dan tertimpa bila server menurunkan versi CDN baru (PushKey).",
                    )
                    val obj = Pvz2Cdn.objects(doc).firstOrNull()
                    val data = obj?.let { Pvz2Cdn.objdataOf(doc, it) }
                    if (data != null) {
                        val cap = Pvz2Cdn.get(doc, data, "LevelCap")
                        if (Pvz2Cdn.isIntNode(cap)) {
                            raw(
                                "pvzc/mastery/cap",
                                Pvz2Cdn.numOf(cap).toString(),
                                "Batas mastery global (LevelCap PlantMastery).",
                            )
                        }
                        val xp = Pvz2Cdn.get(doc, data, "LevelXP") as? Pvz2Cdn.N.Arr
                        if (xp != null) {
                            for (i in xp.items.indices) {
                                val v = Pvz2Cdn.numOf(xp.items[i]) ?: continue
                                raw(
                                    "pvzc/mastery/xp/$i", v.toString(),
                                    "Paket biji untuk naik ke mastery M${i + 1}.",
                                )
                            }
                        }
                        val coins = Pvz2Cdn.get(doc, data, "LevelCoins") as? Pvz2Cdn.N.Arr
                        if (coins != null) {
                            for (i in coins.items.indices) {
                                val v = Pvz2Cdn.numOf(coins.items[i]) ?: continue
                                raw(
                                    "pvzc/mastery/coins/$i", v.toString(),
                                    "Koin untuk naik ke mastery M${i + 1}.",
                                )
                            }
                        }
                    }
                }
                Pvz2Cdn.Kind.PLANT_PROPERTIES -> {
                    info(
                        "pvzc/info/jenis",
                        "Statistik dasar tanaman Plants vs. Zombies 2 (PlantProperties, CDN)",
                        "Statistik dasar per tanaman dari berkas data game. Hanya field skalar yang teridentifikasi jelas " +
                            "yang bisa diedit (Biaya Matahari, Toughness/HP, Isi Ulang). Damage: sebagian aksi memang " +
                            "membawa field Damage skalar (melee/khusus/ledakan) — itu disetel massal lewat grup PAKET TEMPUR " +
                            "di panel atas; damage penembak proyektil murni hidup di data dasar game (RSB), bukan berkas ini. " +
                            "Editan tertimpa versi CDN baru (PushKey).",
                    )
                    for (obj in Pvz2Cdn.objects(doc)) {
                        val cls = Pvz2Cdn.strOf(doc, Pvz2Cdn.get(doc, obj, "objclass"))
                            ?: continue
                        if (!cls.endsWith("Props")) continue
                        val alias = Pvz2Cdn.editorAliasOf(doc, obj) ?: continue
                        val data = Pvz2Cdn.objdataOf(doc, obj) ?: continue
                        val id = Pvz2Plants.idOfAlias(alias)
                        val name = Pvz2Plants.nameOfAlias(alias)
                        val label = if (name != null && id != null) {
                            "$name (id $id)"
                        } else {
                            alias
                        }
                        info(
                            "pvzc/props/$alias/info", label,
                            "Tanaman $label — alias CDN \"$alias\", kelas $cls. Statistik dasar di bawahnya " +
                                "adalah nilai basis Lv.1 sebelum bonus level/mastery.",
                        )
                        val cost = Pvz2Cdn.get(doc, data, "Cost")
                        if (Pvz2Cdn.isIntNode(cost)) {
                            raw(
                                "pvzc/props/$alias/cost",
                                Pvz2Cdn.numOf(cost).toString(),
                                "Biaya matahari menanam (Cost).",
                            )
                        }
                        val hp = Pvz2Cdn.get(doc, data, "Hitpoints")
                        if (Pvz2Cdn.isFloatNode(hp)) {
                            raw(
                                "pvzc/props/$alias/hp",
                                Pvz2Cdn.floatOf(hp).toString(),
                                "Toughness/HP dasar (Hitpoints).",
                            )
                        }
                        val cd = Pvz2Cdn.get(doc, data, "PacketCooldown")
                        if (Pvz2Cdn.isFloatNode(cd)) {
                            raw(
                                "pvzc/props/$alias/cd",
                                Pvz2Cdn.floatOf(cd).toString(),
                                "Waktu isi ulang paket biji dalam detik (PacketCooldown).",
                            )
                        }
                        val scd = Pvz2Cdn.get(doc, data, "StartingCooldown")
                        if (Pvz2Cdn.isFloatNode(scd)) {
                            raw(
                                "pvzc/props/$alias/scd",
                                Pvz2Cdn.floatOf(scd).toString(),
                                "Isi ulang awal saat level mulai dalam detik (StartingCooldown).",
                            )
                        }
                    }
                }
                Pvz2Cdn.Kind.GENERIC -> {
                    info(
                        "pvzc/info/jenis",
                        "Data CDN Plants vs. Zombies 2 (generik): ${doc.fileName}",
                        "Berkas .rton generik dari folder CDN — pohon RTON ditampilkan " +
                            "apa adanya. Nilai angka bulat, angka desimal, dan true/false " +
                            "bisa diedit manual (bebas, dijaga tangga token format saja); " +
                            "teks hanya-lihat. Catatan tiap entri menunjukkan jalur " +
                            "strukturnya di dalam berkas. Editan mengubah DATA GAME dan " +
                            "tertimpa bila server menurunkan versi CDN baru (PushKey).",
                    )
                    for (leaf in Pvz2Cdn.genericLeaves(doc)) {
                        raw(
                            "pvzcg/" + leaf.path.joinToString("/"),
                            leaf.text,
                            leaf.note,
                            readOnly = !leaf.editable,
                        )
                    }
                }
            }
            return SaveFile(
                fileName, "pvz2cdn:rton", entries, isJsonObject = true,
                pvz2CdnDoc = doc,
            )
        }

        /**
         * File simpanan_<n>.json Warung Life Simulator:
         * JSON polos diurai per key top-level (alur editor
         * JSON seperti PC Simulator/DML); segmen mentah
         * dokumen disimpan di warungDoc untuk rakit ulang
         * byte-identik. Struktur yang tidak bisa
         * dipertahankan utuh ditolak (fail-closed, dari
         * WarungLifeSave.parse).
         */
        fun parseWarungLife(fileName: String, text: String): SaveFile? {
            val parsed = WarungLifeSave.parse(text) ?: return null
            val entries = parsed.second.map { (k, v) -> SaveEntry(k, v, EntryStatus.OK) }
            return SaveFile(
                fileName, "warunglife:simpanan", entries, isJsonObject = true,
                warungDoc = parsed.first,
            )
        }

        /**
         * File appdata.i3d SimCity BuildIt: token
         * per-instal (Adler-32 + payload mentah 200
         * byte, tanpa enkripsi) — entri = status
         * checksum, ukuran payload, status magic, dan
         * payload sebagai hex; SEMUA hanya-lihat karena
         * payload bukan data progres dan tidak layak
         * diedit. Dokumen disimpan untuk rakit ulang
         * byte-identik.
         */
        fun parseI3d(fileName: String, doc: I3dSave.Doc): SaveFile {
            val entries = listOf(
                SaveEntry(
                    "i3dChecksum",
                    JSONObject.quote(
                        "cocok — Adler-32 payload sesuai header (0x%08x)"
                            .format(doc.storedAdler)
                    ),
                    EntryStatus.OK,
                    readOnly = true,
                    note = "Checksum integritas appdata.i3d (dihitung ulang otomatis dari payload saat simpan)",
                ),
                SaveEntry(
                    "i3dPayloadSize", doc.payload.size.toString(), EntryStatus.OK,
                    readOnly = true,
                    note = "Ukuran payload appdata.i3d (byte, di luar header 4 byte)",
                ),
                SaveEntry(
                    "i3dMagic",
                    JSONObject.quote("cocok — fc 2a 3a c9 di offset payload 0x40"),
                    EntryStatus.OK,
                    readOnly = true,
                    note = "Magic penanda payload appdata.i3d yang diperiksa game setiap load",
                ),
                SaveEntry(
                    "i3dPayload",
                    JSONObject.quote(I3dSave.bytesToHex(doc.payload)),
                    EntryStatus.OK,
                    readOnly = true,
                    note = "Payload appdata.i3d — token acak per-instal (${doc.payload.size} byte), bukan data progres (hanya lihat)",
                ),
            )
            return SaveFile(
                fileName, "simcity:appdata.i3d", entries, isJsonObject = true,
                i3dDoc = doc,
            )
        }

        /**
         * File config.dat / config.datB OTR 2 —
         * Offroad Simulator: kontainer biner "2CFG"
         * (entri FLOT/INTR/STRG/BLOB) + segel
         * integritas MD5, TANPA enkripsi. Entri =
         * info wadah (counter + status segel,
         * hanya-lihat), entri pengaturan bernama
         * (MusicVolume, FxVolume, AutoDetail,
         * LevelOfDetail, GfxDetailOverride), lalu
         * field UserData (kunci dinamis "otr/..." —
         * tanpa label KeyLabels). Sejak v1.30.0
         * SEMUA 36 tag seksi UserData terdekode
         * sampai level field dan bisa diedit
         * (grup per seksi; blob bitstream sebagai
         * heks tervalidasi yang panjangnya boleh
         * berubah; versi data UserData terbuka
         * sebagai entri angka berlabel peringatan)
         * — tidak ada lagi seksi hex terkunci
         * untuk tag yang dikenal; seksi tak
         * dikenal/tidak pas layout tetap tampil
         * hanya-lihat verbatim. Dokumen disimpan
         * untuk rakit ulang (segel MD5 dihitung
         * ulang; tanpa edit byte-identik). Sejak
         * v1.42.0 entri saldo CURR bernama terbukti
         * (Coins/Platinum/material; slot 9 indikasi,
         * slot 1/8/10 generik) dan tampil berkelompok
         * di atas daftar sebagai grup "Mata Uang &
         * Material" (urutan diatur OtrSave.parse);
         * tombol paket OTR 2 di MainActivity menahan
         * edit saldo/kendaraan lewat entri yang sama.
         */
        fun parseOtr(fileName: String, doc: OtrSave.Doc): SaveFile {
            val entries = doc.fields.map { f ->
                SaveEntry(
                    f.key, f.editorText, EntryStatus.OK,
                    readOnly = f.readOnly,
                    note = f.note,
                )
            }
            return SaveFile(
                fileName, "otr2:config.dat", entries, isJsonObject = true,
                otrDoc = doc,
            )
        }

        /**
         * File SaveGame.db Homescapes (juga snapshot
         * pendamping.bak/.buf): JSON DataStore + satu
         * byte NUL, ter-XOR keystream berulang 731 byte
         * — TANPA segel tambahan; validasi decode ketat
         * di HomescapesSave.parse (satu NUL + JSON valid
         * + store dikenal) adalah gerbang deteksinya.
         * Entri = field per store: leaf skalar per kunci
         * store datar (koin, nyawa, nyawa tak terbatas
         * sampai, tiket ekspedisi, nama — lihat catatan
         * bernama di HomescapesSave) + sub-pohon JSON
         * untuk nilai objek/array dan store non-objek.
         * Dokumen disimpan untuk rakit ulang
         * token-preserving (tanpa edit byte-identik).
         */
        fun parseHomescapes(fileName: String, doc: HomescapesSave.Doc): SaveFile {
            val entries = doc.fields.map { f ->
                SaveEntry(
                    f.key, f.editorText, EntryStatus.OK,
                    readOnly = f.readOnly,
                    note = f.note,
                )
            }
            return SaveFile(
                fileName, "homescapes:SaveGame.db", entries, isJsonObject = true,
                homescapesDoc = doc,
            )
        }

        /**
         * File tracking Homescapes (mtracking.bin /
         * ctracking.bin / cmtracking.bin): [0x01] +
         * member gzip -> JSON log analitik/sinkron,
         * sisa file adalah slack; validasi ketat di
         * HomescapesFiles.parseTracking (gzip + CRC +
         * JSON objek). Entri = field per kunci tingkat
         * atas (awalan "hst/") seperti dokumen JSON
         * lain. Dokumen disimpan untuk rakit ulang
         * (tanpa edit byte-identik; dengan edit
         * panjang total + slack dipertahankan).
         */
        fun parseHomescapesTracking(fileName: String, doc: HomescapesFiles.TrackingDoc): SaveFile {
            val entries = doc.fields.map { f ->
                SaveEntry(
                    f.key, f.editorText, EntryStatus.OK,
                    readOnly = f.readOnly,
                    note = f.note,
                )
            }
            return SaveFile(
                fileName, "homescapes:tracking", entries, isJsonObject = true,
                homescapesTrackingDoc = doc,
            )
        }

        /**
         * File PLXE Homescapes (GameEvents.json /
         * GlobalVars.xml / StoreProducts.json):
         * kontainer PLXE keyId 1 — payload zlib ter-XOR
         * blok kunci KDF nama file; validasi ketat di
         * HomescapesFiles.parsePlxe. Entri isi JSON =
         * field per kunci tingkat atas (awalan "hsp/");
         * entri GlobalVars.xml = per elemen <value>
         * (nama -> nilai atribut). Dokumen disimpan
         * untuk rakit ulang (tanpa edit byte-identik;
         * dengan edit dienkripsi ulang blok tersimpan
         * + diverifikasi decrypt-balik).
         */
        fun parseHomescapesPlxe(fileName: String, doc: HomescapesFiles.PlxeDoc): SaveFile {
            val entries = doc.fields.map { f ->
                SaveEntry(
                    f.key, f.editorText, EntryStatus.OK,
                    readOnly = f.readOnly,
                    note = f.note,
                )
            }
            return SaveFile(
                fileName, "homescapes:plxe", entries,
                isJsonObject = doc.kind == HomescapesFiles.PlxeKind.JSON,
                homescapesPlxeDoc = doc,
            )
        }

        /**
         * File gamestatus.bin Hill Climb Racing 2:
         * wadah header 136 byte + AES-256-CBC/PKCS#7
         * atas protobuf gamestatus (kunci BIN_KEY, IV
         * irisan header — offset ditemukan + divalidasi
         * ketat di Hcr2Save.parse). Entri = field
         * bernama dipin di atas (Koin/Gem sebagai NILAI
         * TAMPIL — tersimpan tampil + 1; Nama; Negara;
         * UUID + FSID identitas berisiko), level part
         * per kendaraan, jumlah inventaris part
         * tuning, lalu editor generik skalar top-level.
         * Zona larangan kandidat segel (f352, f420,
         * f400–f407, f514) TIDAK menjadi entri sama
         * sekali. Dokumen disimpan untuk rakit ulang
         * (tanpa edit byte-identik).
         */
        fun parseHcr2(fileName: String, doc: Hcr2Save.Doc): SaveFile {
            val entries = doc.fields.map { f ->
                SaveEntry(
                    f.key, f.editorText, EntryStatus.OK,
                    readOnly = f.readOnly,
                    note = f.note,
                )
            }
            return SaveFile(
                fileName, "hcr2:gamestatus.bin", entries, isJsonObject = true,
                hcr2Doc = doc,
            )
        }

        /**
         * Berkas model profil Subway Surfers (satu
         * berkas dari folder profile/ penyimpanan
         * eksternal): pembungkus JSON {"version":N,
         * "data":base64} atas AES-256-CBC (IV 16 byte
         * nol) + JSON model token-preserving — validasi
         * ketat di SubwaySave.parse (nama persis +
         * pembungkus + dekripsi + penanda struktur
         * model). Entri = field per model (dompet /
         * highscore / level powerup bisa diedit;
         * inventaris + kosmetik + lencana lewat tombol
         * wadah aksi). Dokumen disimpan untuk rakit
         * ulang (tanpa edit byte-identik).
         */
        fun parseSubway(fileName: String, doc: SubwaySave.Doc): SaveFile {
            val entries = doc.fields.map { f ->
                SaveEntry(
                    f.key, f.editorText, EntryStatus.OK,
                    readOnly = f.readOnly,
                    note = f.note,
                )
            }
            return SaveFile(
                fileName, "subway:${doc.model.name.lowercase()}", entries,
                isJsonObject = true,
                subwayDoc = doc,
            )
        }

        /**
         * Pecah array JSON top-level jadi daftar teks elemen mentah.
         * Mengembalikan null bila teks bukan array JSON.
         */
        fun splitTopLevelArray(text: String): List<String>? {
            val s = text.trim()
            if (!s.startsWith("[") || !s.endsWith("]")) return null
            val out = ArrayList<String>()
            var i = 1 // setelah '['
            val n = s.length
            while (i < n - 1) {
                while (i < n && (s[i].isWhitespace() || s[i] == ',')) i++
                if (i >= n - 1) break
                val end = SaveEntry.scanValueEnd(s, i)
                if (end <= i) return null
                out.add(s.substring(i, end))
                i = end
            }
            return out
        }

        /**
         * Pecah objek JSON top-level jadi daftar (key, teks nilai mentah).
         * Mengembalikan null bila teks bukan objek JSON. Teks nilai
         * dipertahankan apa adanya (termasuk format angka/float) supaya
         * simpan ulang byte-identik untuk entri yang tidak diedit.
         */
        fun splitTopLevel(text: String): List<Pair<String, String>>? {
            val s = text.trim()
            if (!s.startsWith("{") || !s.endsWith("}")) return null
            val out = ArrayList<Pair<String, String>>()
            var i = 1 // setelah '{'
            val n = s.length
            while (i < n - 1) {
                while (i < n && (s[i].isWhitespace() || s[i] == ',')) i++
                if (i >= n - 1) break
                if (s[i] != '"') return null
                val keyEnd = SaveEntry.scanValueEnd(s, i)
                val keyRaw = s.substring(i, keyEnd)
                val key = try {
                    JSONTokener(keyRaw).nextValue() as String
                } catch (e: Exception) {
                    return null
                }
                i = keyEnd
                while (i < n && s[i].isWhitespace()) i++
                if (i >= n || s[i] != ':') return null
                i++
                while (i < n && s[i].isWhitespace()) i++
                val valStart = i
                val valEnd = SaveEntry.scanValueEnd(s, i)
                if (valEnd <= valStart) return null
                out.add(key to s.substring(valStart, valEnd))
                i = valEnd
            }
            return out
        }
    }
}

/** Penampung file yang sedang dibuka (satu file dalam satu waktu). */
object SaveStore {
    var file: SaveFile? = null
    var originalBytes: ByteArray? = null
    var documentName: String = ""
    /**
     * Warisan pra-v1.50.0: dulu memegang string kunci
     * DES file Tahu yang sedang dibuka. Sejak v1.50.0
     * kunci tidak pernah keluar dari vault Rust, jadi
     * field ini selalu "" — dipertahankan hanya supaya
     * situs reset lama tetap kompilasi; jangan diisi.
     */
    var keyStr: String = ""
    /** Key/IV/seed asli file Citampi yang sedang dibuka (null bila bukan.sav). */
    var citampi: CitampiCrypto.Decrypted? = null
    /** Guid + dokumen + version file Sniper yang sedang dibuka (null bila bukan.bin FSD1). */
    var sniper: SniperCrypto.Decrypted? = null
    /** Material kunci blank.png file Criminal Case yang sedang dibuka (null bila bukan file itu). */
    var criminalCase: CriminalCaseCrypto.KeyMaterial? = null
    /**
     * Kunci segel HMAC-SHA1 SimCity (64 byte, turunan
     * appdata.i3d folder yang sama dengan file yang sedang
     * dibuka) — diturunkan sekali saat file SimCity dibuka
     * (lihat MainActivity.deriveSimCitySealKey). Null bila
     * appdata.i3d tidak ditemukan/rusak: file tetap bisa
     * dibuka, tetapi menyimpan DITOLAK (fail-closed).
     */
    var simCitySealKey: ByteArray? = null
    /** Path absolut file yang dibuka via Pilih Game (root); simpan menulis kembali ke sini lewat su. Null bila dibuka lewat pemilih file. */
    var rootPath: String? = null
}
