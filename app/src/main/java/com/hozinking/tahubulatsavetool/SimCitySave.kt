package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.GZIPOutputStream
import java.util.zip.Inflater

/**
 * Save SimCity BuildIt (com.ea.game.simcitymobile_row) — file
 * *.pb di folder files game. Format: TIDAK ada
 * enkripsi — file = satu member gzip berisi protobuf mentah
 * plus segel integritas 20 byte. CRC32 + ISIZE member gzip
 * diverifikasi saat parse (fail-closed).
 *
 * Segelnya didukung penuh (lihat SimCitySeal):
 * HMAC-SHA1 berkunci turunan appdata.i3d. Untuk file utama
 * 0.pb segel adalah 20 byte TERAKHIR payload (di dalam
 * member), dihitung atas payload sisanya; untuk file.pb
 * lain segel ditempel SESUDAH member, dihitung atas byte
 * member persis tersimpan. Game memverifikasi segel saat
 * memuat. Sejak v1.27.0 build MENGHITUNG ULANG segel
 * internal 0.pb dari payload rakitan — wajib ada kunci
 * (dari appdata.i3d folder yang sama); tanpa kunci build
 * DITOLAK (fail-closed), karena file tanpa segel baru
 * pasti gagal autentikasi game.
 *
 * Yang didukung editor: file utama 0.pb — payload multi-
 * dokumen: header opak 8 byte, varint ID pemain, lalu dokumen
 * berbingkai [1 byte tipe][varint panjang][pesan protobuf],
 * ditutup trailer 20 byte di dalam payload:
 * - Tipe 15: profil LiveOps/penawaran (+ cermin statistik).
 * - Tipe 13: Player + City — nama pemain (f11), XP (f3),
 *  level (f4), kebahagiaan % (f12), populasi (f13),
 *  kapasitas populasi (f14). Semua terbukti cocok persis
 *  dengan tangkapan layar game user.
 * - Tipe 12: state permainan — KEPALANYA ADALAH DOMPET:
 *  f3 = Simoleons, f4 = SimCash, f5 = mata uang ketiga
 *  (0 di save user; kemungkinan kunci emas, belum
 *  terverifikasi). Terbukti di dua save asli:
 *  25.352/24 lalu 28.439/20 — persis angka di layar game.
 *
 * File.pb lain (64/65/67/71/73.pb) adalah cache/log
 * (metadata login, log analitik, cache key-value, cache teks)
 * — tidak didukung editor dan ditolak fail-closed.
 *
 * build merakit ulang payload dari byte asli: tiga
 * varint dompet di dokumen tipe 12 dan field info kota di
 * dokumen tipe 13 (nama, XP, level, kebahagiaan, populasi,
 * kapasitas) ditulis ulang (panjang bingkai dihitung
 * ulang), payload lalu di-gzip ulang dan trailer luar
 * ditempel kembali apa adanya. Tanpa edit, payload hasil
 * rakit byte-identik dengan aslinya.
 *
 * Sejak v1.16.0 editor juga mendukung INVENTARIS (storage):
 * field 11 dokumen tipe 12 adalah peta {djb2(id) -> jumlah}
 * yang menyatukan item produksi dan bangunan belum dipasang
 * (terbukti dari diff dua save asli: stok bergerak dua
 * arah, bangunan di peta tidak ada di daftar ini). Entri
 * ditulis ulang sebagai satu run utuh saat build — tanpa
 * edit hasilnya byte-identik (terverifikasi).
 *
 * Sejak v1.15.1 SEMUA entri bisa diedit (permintaan user).
 * Nilai info kota pada dasarnya turunan — game menghitung
 * populasi dari bangunan, kebahagiaan dari layanan, level
 * dari XP — jadi edit di sana bisa dihitung ulang/ditimpa
 * game; dompet adalah edit yang terbukti menempel di file.
 * Catatan: SimCity game online — saldo juga tercatat di
 * server EA, jadi hasil edit bisa ditimpa sinkronisasi
 * server; itu di luar kendali format file.
 *
 * Statistik yang sama tersimpan sebagai salinan cermin
 * di beberapa tempat : Simoleons doc12.f3
 * <-> doc15.f28; SimCash doc12.f4 <-> doc15.f27; populasi
 * doc13.f13 <-> doc13.f38[0].f2 <-> doc15.f25 <-> tracker
 * Population1..6 di doc12.f9; kebahagiaan doc13.f12 <->
 * doc13.f38[0].f1 <-> doc15.f70; kapasitas doc13.f14 <->
 * doc13.f38[0].f3; level doc13.f4 <-> doc15.f9. XP dan
 * inventaris terbukti TIDAK punya cermin.
 *
 * FILOSOFI PARSE/BUILD sejak v1.28.1 — TAHAN PERUBAHAN
 * POLA: parse hanya memvalidasi STRUKTUR (member gzip +
 * CRC, bingkai dokumen, protobuf terurai penuh, field
 * inti dompet/kota ada) dan mengumpulkan SEMUA span
 * kandidat cermin berdasarkan path doc/field, lengkap
 * dengan nilainya saat parse — TANPA syarat kesamaan
 * nilai. build menulis nilai baru ke span utama plus
 * HANYA span cermin yang nilainya saat parse sama dengan
 * nilai utama lama; span yang nilainya beda dibiarkan
 * utuh, dan bila tidak ada cermin yang cocok pun file
 * tetap disimpan (span utama saja). Fail-closed hanya
 * untuk kerusakan nyata: gzip/bingkai rusak, protobuf
 * tidak terurai sampai akhir, field inti hilang.
 *
 * Pelajarannya mahal: v1.26.1 mewajibkan semua salinan
 * sama dengan nilai utama dan v1.27.1 melonggarkannya
 * untuk tracker saja (wajib >= 1 tracker cocok) — dua
 * kali file sah user ditolak karena pola save bergeser
 * seiring kota tumbuh. Di save level 19 (populasi
 * 117383) tracker Population1/2/3 bernilai
 * 11264/46903/88213 (catatan tier/milestone); di save
 * level 23 (populasi 195138) Population4/5/6 malah
 * bernilai 999999, jadi TIDAK ADA satu pun tracker yang
 * sama dengan populasi. Nilai cermin yang beda adalah
 * catatan lain yang dirawat game sendiri — membiarkannya
 * utuh itu aman, menolak file karenanya memaksa user
 * menunggu update aplikasi setiap pola bergeser.
 * Satu pengecualian terdokumentasi: tag segmentasi
 * turunan level di doc15.f33 (string berawalan
 * UnderLevel dan OverLevel) TIDAK ditulis ulang —
 * statusnya INDIKASI dan cara game menurunkannya tidak
 * terbukti; mengarangnya lebih berisiko daripada
 * membiarkannya.
 */
object SimCitySave {

    // Jenis statistik untuk span cermin (lihat MirrorSpan).
    const val STAT_SIMOLEONS = 0
    const val STAT_SIMCASH = 1
    const val STAT_POPULATION = 2
    const val STAT_HAPPINESS = 3
    const val STAT_CAPACITY = 4
    const val STAT_LEVEL = 5
    // v1.37.0: Kunci Platinum (utama doc12 f70, cermin doc15 f48)
    // dan Poin Vu (utama doc12 f26, cermin doc15 f29) — pasangan
    // sumber+cermin terbukti dari gerak lintas save asli
    // (f26/f29 bergerak +1 persis di sesi
    // bermain Vu user dan turun tepat saat menara diperbaiki).
    const val STAT_PLATINUM = 6
    const val STAT_VU_POINTS = 7
    // Penanda span cermin Tiket Emas (doc15 f93) — ditangani
    // terpisah karena nilai utamanya hidup di inventaris f11.
    const val STAT_GOLDEN_TICKET = 8

    /** Nilai kapasitas gudang maksimal fitur v1.35.0 (kedua gudang). */
    const val STORAGE_CAPACITY_MAX = 999999L

    /** Hash tipe jalan tertinggi: djb2('road7') — tier Road7, resmi terbuka di level akun 37. */
    const val ROAD7_HASH = 273445218L

    /** Rentang hash jalan biasa yang bisa dinaikkan ke Road7: Road1 (273445212).. Road6 (273445217). */
    const val ROAD_TIER_OLD_MIN = 273445212L
    const val ROAD_TIER_OLD_MAX = 273445217L

    /** Hash segmen pintu masuk dunia luar (Highway1) — tidak pernah diubah fitur jalan. */
    const val HIGHWAY_HASH = 16051015L

    /** Nilai f3 record kerusakan monster yang di-set tombol Pas Vu Maksimal (percobaan, INDIKASI). */
    const val VU_PASS_DAMAGE_MAX = 9999L

    /** Hash inventaris Tiket Emas (djb2 'GoldenTicket', terbukti di save asli). */
    const val GOLDEN_TICKET_HASH = 1921710018L

    /** Poin Vu yang di-set tombol Menara Vu Maksimal (perintah Kas 2 Des 09:56 WIB). */
    const val VU_POINTS_MAX = 9999L

    /** Poin Pas Wali Kota yang di-set tombol Buka Pas Wali Kota (prototipe riset: 99.999). */
    const val MAYOR_PASS_POINTS_OPEN = 99999L

    /** Nilai kartu perang bernama yang di-set fitur perang v1.37.0 (angka paket spesifikasi). */
    const val WAR_CARD_VALUE = 5L

    /** Lima kartu perang bernama doc12 f96.5. */
    val WAR_CARD_NAMES: List<String> = listOf(
        "WarDisaster7", // magnet (Magnetism)
        "WarDisaster28", // anaconda
        "WarDisaster29", // horn
        "WarDisaster26", // duck (RubberDuckies)
        "WarDisaster30", // SB (ShieldBuster)
    )

    /**
     * 11 item Vu.
     */
    val VU_ITEM_HASHES: List<Long> = listOf(
        471968558L, // RubberDuck
        1560176023L, // Binoculars
        3047857666L, // Plunger
        2090081903L, // Ammo
        253271711L, // Anvil
        860715237L, // FireHydrant
        3377978391L, // Gasoline
        2754224665L, // MegaPhone
        352219700L, // Pliers
        2332140058L, // Propeller
        2687486542L, // RubberBoots
    )

    /**
     * Bangunan langka tombol v1.37.0 (di-set tepat 99 di f11):
     * 37 bangunan kurasi building_storage_work/curated_final.json
     * + U44_Nouveau_Vuppelin + S14_3_Maxis_Vs_Vu_Set +
     * Sunny_Isles_Vulcano_Casino_L3 (permintaan Kas) + 5 bangunan
     * eksklusif Pas Wali Kota musim 75 dari definisi hadiah
     * doc12 f135 save asli. Semua hash = djb2(nama), terverifikasi
     * di gerbang ke definisi game.
     */
    val RARE_BUILDING_HASHES: List<Long> = listOf(
        69272571L, 2704190386L, 2469508317L, 3629284257L, 2946587816L,
        4279703804L, 53972136L, 21495196L, 1163495494L, 4163453931L,
        2587742462L, 891389804L, 3441747852L, 2205000649L, 761715179L,
        2426199622L, 4206125679L, 4256046484L, 1432494525L, 2754410444L,
        3583864312L, 601625106L, 207097599L, 537112411L, 3438504168L,
        3843034314L, 3993664912L, 2230600740L, 1414008796L, 277077801L,
        2225642268L, 518609087L, 47626276L, 3801252371L, 2991466520L,
        3481406436L, 2403884552L,
        2108045910L, // U44_Nouveau_Vuppelin
        347828141L, // S14_3_Maxis_Vs_Vu_Set
        4293107762L, // Sunny_Isles_Vulcano_Casino_L3
        1602843087L, // U83_Festival_Jemaa_Square (Pas 75)
        304227169L, // U83_Festival_Pontocho_Alley (Pas 75)
        1656293088L, // U83_Festival_Lantern_Stream (Pas 75)
        2485178571L, // U83_Festival_Governors_Palace (Pas 75)
        3393741835L, // U83_Festival_Dev_Deepawali (Pas 75)
    )

    /** Hash bentuk Menara Vu maksimal: djb2('Vu_Tower_L18') — teratestasi di kota cache level 99. */
    val VU_TOWER_MAX_HASH: Long get() = djb2("Vu_Tower_L18")

    /** Hash bentuk reruntuhan Menara Vu: djb2('Vu_Tower_WIP1'). */
    val VU_TOWER_WIP1_HASH: Long get() = djb2("Vu_Tower_WIP1")

    /**
     * ID konten (f10.1) pendamping Menara Vu L18 = 1937970709 —
     * teratestasi berpasangan dengan bentuk L18 di kota cache
     * yang sama.
     */
    const val VU_TOWER_MAX_CONTENT = 1937970709L

    /** Hash tier Gudang Material maksimal: djb2('Material_Storage_L97') — kapasitas turunan 596. */
    val MATERIAL_STORAGE_MAX_HASH: Long get() = djb2("Material_Storage_L97")

    /** Hash tier Gudang Omega maksimal: djb2('Future_Storage_L47') — kapasitas turunan 245. */
    val FUTURE_STORAGE_MAX_HASH: Long get() = djb2("Future_Storage_L47")

    /** Semua hash tier Gudang Omega. */
    fun futureStorageHashes(): Set<Long> {
        val out = HashSet<Long>()
        for (n in 1..47) out.add(djb2("Future_Storage_L$n"))
        return out
    }

    /**
     * 10 item Omega.
     * Stoknya entri f11 biasa; game menampilkan subtotal
     * keluarga Omega sebagai isi Gudang OMEGA (terbukti
     * cocok persis dengan HUD save asli: 2001).
     */
    val OMEGA_ITEM_HASHES: List<Long> = listOf(
        2754325601L, // 4DPrinter
        1940876015L, // Holoprojector
        2987912913L, // Hoverboard
        1430745728L, // Robopet
        3633827890L, // Telepod
        638948574L, // AntigravityBoots
        2447352329L, // SolarPanels
        3613916039L, // JetPack
        3817611112L, // CryofusionChamber
        3489785304L, // UltrawaveOven
    )

    /** Semua hash tier Gudang Material yang dikenal: L1..L97 + varian A (definisi game). */
    fun materialStorageHashes(): Set<Long> {
        val out = HashSet<Long>()
        for (n in 1..97) {
            out.add(djb2("Material_Storage_L$n"))
            out.add(djb2("Material_Storage_L${n}A"))
        }
        return out
    }

    /** Semua hash bentuk Menara Vu: reruntuhan WIP1, bentuk dasar, L2..L18. */
    fun vuTowerHashes(): Set<Long> {
        val out = HashSet<Long>()
        out.add(djb2("Vu_Tower"))
        out.add(djb2("Vu_Tower_WIP1"))
        for (n in 2..18) out.add(djb2("Vu_Tower_L$n"))
        return out
    }

    /**
     * Universe area ekspansi kota: id 1..132. Dipakai fitur Buka Semua Area.
     */
    val ALL_AREA_IDS: List<Long> = (1L..132L).toList()

    /** Hash item katalog pemilih (626 id) — sumber suntik semua item v1.35.0. */
    fun catalogItemHashes(): List<Long> = KNOWN_IDS.keys.toList()

    /** True bila daftar area terbuka sudah himpunan lengkap 1..132. */
    fun areasComplete(areas: List<Long>): Boolean =
        areas.size == ALL_AREA_IDS.size && areas.toSet() == ALL_AREA_IDS.toSet()

    /**
     * Satu span kandidat cermin statistik: rentang byte
     * nilai varint di pesan dokumen pemiliknya, NILAI-nya
     * saat parse, dan jenis statistiknya. Parse mengumpulkan
     * semua kandidat murni berdasarkan struktur (path
     * doc/field), tanpa syarat kesamaan nilai; build
     * menulis ulang hanya kandidat yang nilainya sama
     * dengan nilai utama lama — kandidat lain dibiarkan
     * utuh karena nilainya adalah catatan lain (mis.
     * tier/milestone) yang dirawat game sendiri.
     * (Filosofi v1.28.1, lihat komentar parse.)
     */
    class MirrorSpan(
        val span: Pair<Int, Int>,
        val value: Long,
        val kind: Int,
    )

    /**
     * Satu record penghitung bernama doc12 f101
     * {f2 saldo, f3 batas atas (0 = tanpa batas), f4 id}
     * — bahan editor token musiman generik (v1.38.0).
     * [span] adalah rentang byte nilai f2 di pesan
     * dompet. Record lahir per musim (f101 tidak ada di
     * save lama user), jadi daftar ini yang membuat
     * token musim depan bisa diedit tanpa rilis baru.
     */
    class NamedCounter(
        val id: String,
        val span: Pair<Int, Int>,
        val value: Long,
        val cap: Long,
    )

    class Doc(
        /** Payload ter-gunzip apa adanya (bahan rakit ulang). */
        val payload: ByteArray,
        /** Byte sesudah member gzip (20 byte di file asli); ditempel kembali apa adanya. */
        val outerTrailer: ByteArray,
        /** Offset awal bingkai dokumen pertama di payload (sesudah header + varint ID pemain). */
        val docsStart: Int,
        val playerId: Long,
        /** Dokumen dalam urutan file: (tipe, byte pesan protobuf). */
        val docs: List<Pair<Int, ByteArray>>,
        /** Indeks dokumen dompet (tipe 12) di [docs]. */
        val walletDocIndex: Int,
        /** Rentang byte nilai varint f3 (Simoleons) di pesan dompet: [mulai, akhir). */
        val simoleonsSpan: Pair<Int, Int>,
        /** Rentang byte nilai varint f4 (SimCash) di pesan dompet. */
        val simCashSpan: Pair<Int, Int>,
        /** Rentang byte nilai varint f5 (mata uang ketiga) di pesan dompet. */
        val goldenKeysSpan: Pair<Int, Int>,
        /** Isi inventaris (doc12 f11) urut file: (hash djb2 id, jumlah). */
        val inventory: List<Pair<Long, Long>>,
        /** Rentang run field 11 utuh di pesan dompet: [awal tag entri pertama, akhir entri terakhir). */
        val inventorySpan: Pair<Int, Int>,
        /** Indeks dokumen Player + City (tipe 13) di [docs]. */
        val cityDocIndex: Int,
        /** Rentang KODE nilai f11 (nama) di pesan kota: dari varint panjang sampai akhir isi. */
        val nameSpan: Pair<Int, Int>,
        /** Rentang byte nilai varint f3 (XP) di pesan kota. */
        val xpSpan: Pair<Int, Int>,
        /** Rentang byte nilai varint f4 (level) di pesan kota. */
        val levelSpan: Pair<Int, Int>,
        /** Rentang byte nilai varint f12 (kebahagiaan %) di pesan kota. */
        val happinessSpan: Pair<Int, Int>,
        /** Rentang byte nilai varint f13 (populasi) di pesan kota. */
        val populationSpan: Pair<Int, Int>,
        /** Rentang byte nilai varint f14 (kapasitas populasi) di pesan kota. */
        val capacitySpan: Pair<Int, Int>,
        /**
         * Rentang byte nilai varint f22 (kapasitas Gudang
         * Kota) di pesan dompet; null bila field-nya tidak
         * hadir. Terbukti satu-satunya angka kapasitas
         * gudang di save (STORAGE_CAPACITY_EDIT +
         * verifikasi lanjutan 2 Des 2026: tidak ada field
         * penentu/cermin — basis definisi InventorySettings
         * 30, kenaikan kelipatan +5, tanpa penghitung
         * upgrade tersimpan).
         */
        val cityStorageSpan: Pair<Int, Int>?,
        /** Rentang byte nilai varint f225 (kapasitas Gudang Material) di pesan dompet; null bila tidak hadir. */
        val materialStorageSpan: Pair<Int, Int>?,
        /** Nilai kapasitas Gudang Kota saat parse (0 bila field tidak hadir). */
        val cityStorage: Long,
        /** Nilai kapasitas Gudang Material saat parse (0 bila field tidak hadir). */
        val materialStorage: Long,
        /**
         * Rentang byte nilai varint f70 (Kunci Platinum) di
         * pesan dompet; null bila field-nya tidak hadir.
         * Cerminnya doc15 f48 dikumpulkan sebagai kandidat
         * STAT_PLATINUM di [mirrorDocMirrors].
         */
        val platinumSpan: Pair<Int, Int>?,
        /** Nilai Kunci Platinum saat parse (0 bila tidak hadir). */
        val platinum: Long,
        /**
         * Rentang byte nilai varint f26 (Poin Vu) di pesan
         * dompet; null bila tidak hadir. Cerminnya doc15
         * f29 = kandidat STAT_VU_POINTS.
         */
        val vuPointsSpan: Pair<Int, Int>?,
        /** Nilai Poin Vu saat parse (0 bila tidak hadir). */
        val vuPoints: Long,
        /**
         * Rentang byte nilai f2 penghitung bernama
         * 'LightTokens' (Token Cahaya) di record doc12
         * f101; null bila record-nya tidak ada (di luar
         * musim). Span dalam koordinat pesan dompet.
         */
        val lightTokensSpan: Pair<Int, Int>?,
        /** Nilai Token Cahaya saat parse (0 bila record tidak ada). */
        val lightTokens: Long,
        /**
         * Rentang byte nilai f2 penghitung Pas Wali Kota
         * di doc12 f101: record f101 yang id-nya BUKAN
         * 'LightTokens'/'GoldenTicket' (id-nya id instans
         * per musim — dicari saat parse, tidak di-hardcode;
         * di save asli id-nya '406273200'). Null bila
         * tidak ada record lain.
         */
        val mayorPassSpan: Pair<Int, Int>?,
        /** Nilai Poin Pas Wali Kota saat parse (0 bila tidak ada). */
        val mayorPassPoints: Long,
        /**
         * Semua record penghitung bernama doc12 f101
         * yang terurai saat parse (termasuk 'LightTokens'
         * dan record Pas Wali Kota), urut file — bahan
         * editor token musiman generik (v1.38.0).
         */
        val namedCounters: List<NamedCounter>,
        /**
         * Rentang byte nilai varint f76 (Neo Simoleons)
         * di pesan dompet; null bila field-nya tidak
         * hadir. Bukti FEATURE_AUDIT §2.1: 0 di semua
         * save sebelum ekonomi Omega user aktif, lalu
         * 13.000 tepat di save pertama Omega — kandidat
         * terkuat saldo Neo Simoleons (dompet resmi
         * menurut tabel WalletSettings definisi). Tanpa
         * cermin (tidak ditemukan salinan di doc13/15).
         */
        val neoSimoleonsSpan: Pair<Int, Int>?,
        /** Nilai Neo Simoleons saat parse (0 bila tidak hadir). */
        val neoSimoleons: Long,
        /**
         * Indeks dokumen tipe 15 yang memuat f58 (nama
         * kota); -1 bila tidak ada dokumen tipe 15
         * ber-f58. Nama kota juga hidup di file cache
         * 64.pb (f59) — di luar file ini, tidak disentuh.
         */
        val cityNameDocIndex: Int,
        /**
         * Rentang KODE nilai f58 (nama kota) di dokumen
         * tipe 15 itu: dari varint panjang sampai akhir
         * isi (pola nameSpan kota). Null bila tidak ada.
         */
        val cityNameSpan: Pair<Int, Int>?,
        /** Nama kota saat parse ("" bila tidak ditemukan). */
        val cityName: String,
        /**
         * Rentang KODE nilai f39 (bio pemain) di pesan
         * kota: dari varint panjang sampai akhir isi.
         * Null bila field-nya tidak hadir (field hadir
         * tapi kosong di save lama user).
         */
        val bioSpan: Pair<Int, Int>?,
        /** Bio pemain saat parse ("" bila tidak ada). */
        val bio: String,
        /**
         * Hash bentuk (f4) entitas Gudang Omega pertama
         * di kota saat parse; null bila bangunannya
         * tidak ada. Dipakai keadaan terkunci tombol
         * Gudang Omega Maksimal.
         */
        val futureStorageHash: Long?,
        /**
         * Kandidat cermin Tiket Emas per dokumen tipe 15:
         * span f93 + nilainya saat parse. Nilai utama
         * Tiket Emas hidup di inventaris f11 (hash
         * [GOLDEN_TICKET_HASH]); build menulis cermin
         * hanya bila jumlah f11 berubah DAN nilai cermin
         * saat parse sama dengan jumlah f11 lama.
         */
        val ticketMirrors: Map<Int, List<MirrorSpan>>,
        /**
         * Hash bentuk (f4) entitas Gudang Material pertama
         * di kota saat parse; null bila bangunannya tidak
         * ada. Dipakai keadaan terkunci tombol Gudang
         * Material Maksimal.
         */
        val materialTierHash: Long?,
        /**
         * Hash bentuk (f4) entitas Menara Vu pertama di
         * kota saat parse (termasuk reruntuhan WIP1); null
         * bila menara tidak ada.
         */
        val vuTowerHash: Long?,
        /**
         * Daftar id area ekspansi yang sudah terbuka
         * (doc13 f10 -> grup f11), urut file. Kosong bila
         * grup area tidak ditemukan.
         */
        val openAreas: List<Long>,
        /** True bila grup area f11 ditemukan dan terurai bersih saat parse. */
        val hasAreaGroup: Boolean,
        /**
         * Span kandidat cermin di dokumen dompet: tracker
         * Population1..6 di f9 (jenis selalu populasi),
         * apa pun nilainya saat parse.
         */
        val walletMirrors: List<MirrorSpan>,
        /**
         * Span kandidat cermin di dokumen kota: statistik
         * region f38[0] (kebahagiaan/populasi/kapasitas)
         * yang hadir sebagai varint.
         */
        val cityMirrors: List<MirrorSpan>,
        /**
         * Span kandidat cermin per dokumen tipe 15:
         * indeks dokumen -> span f28/f27/f25/f70/f9 yang
         * hadir sebagai varint di dokumen itu.
         */
        val mirrorDocMirrors: Map<Int, List<MirrorSpan>>,
        val simoleons: Long,
        val simCash: Long,
        val goldenKeys: Long,
        val playerName: String,
        val xp: Long,
        val level: Long,
        val happiness: Long,
        val population: Long,
        val capacity: Long,
        /**
         * Poin Kontes Wali Kota (v1.40.0): nilai salinan
         * CoM saat parse — prioritas doc12 f69.3, lalu
         * doc12 f81, lalu doc13 f17 (ketiganya selalu
         * sama di save asli; 4250 cocok dengan baris
         * papan peringkat user di layar game).
         */
        val comPoints: Long = 0,
        /** Span varint doc12 f81 (salinan CoM teratas dompet); null bila tidak hadir. */
        val comWalletSpan: Pair<Int, Int>? = null,
        /** Span varint doc13 f17 (salinan CoM teratas kota); null bila tidak hadir. */
        val comCitySpan: Pair<Int, Int>? = null,
        /** True bila minimal satu salinan CoM ditemukan saat parse (entri dibuat). */
        val hasComCopies: Boolean = false,
        /** Poin perang kumulatif doc12 f96.46 saat parse (satu-satunya field perang yang ditulis entri). */
        val warPoints: Long = 0,
        /** True bila state perang doc12 f96 hadir di file ini. */
        val hasWarState: Boolean = false,
        /** Peringkat perang doc12 f96.45 saat parse — DIPELIHARA GAME dari poin, tidak pernah ditulis. */
        val warRank: Long = 0,
        /** Ambang kumulatif peringkat berikutnya doc12 f96.47 saat parse — DIPELIHARA GAME, tidak ditulis. */
        val warNextThreshold: Long = 0,
        /** Energi perang kini doc12 f96.49.7; null bila tidak ada sesi perang aktif. */
        val warEnergy: Long? = null,
        /** Energi perang maksimum doc12 f96.49.8; null bila tidak ada sesi perang aktif. */
        val warEnergyMax: Long? = null,
        /** True bila sesi perang aktif (doc12 f96.49) ditemukan saat parse. */
        val hasWarSession: Boolean = false,
        /** True bila record kerusakan monster doc12 f96.52 ditemukan (dasar hipotesis Pas Vu). */
        val hasVuPassRecords: Boolean = false,
        /** Jumlah segmen jalan biasa (Road1..Road6) di grup kota f10 + region f40 yang bisa dinaikkan ke Road7. */
        val roadUpgradeable: Int = 0,
    )

    /**
     * Satu field protobuf top-level: nomor, wire type, rentang
     * byte NILAI (vStart..vEnd), encStart = awal kode nilai
     * (untuk wire type 2: posisi varint panjang; untuk tipe
     * lain sama dengan vStart), dan tagStart = posisi tag
     * field (awal encoding field utuh).
     */
    private class Field(
        val num: Int,
        val wt: Int,
        val vStart: Int,
        val vEnd: Int,
        val encStart: Int,
        val tagStart: Int,
    )

    /** Baca varint protobuf di [start]; (nilai, posisi sesudahnya) atau null. */
    internal fun readVarint(d: ByteArray, start: Int): Pair<Long, Int>? {
        var v = 0L
        var shift = 0
        var i = start
        while (shift <= 63) {
            if (i >= d.size) return null
            val b = d[i].toInt() and 0xFF
            i++
            v = v or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) return v to i
            shift += 7
        }
        return null
    }

    /** Tulis varint protobuf (nilai >= 0). */
    internal fun writeVarint(v: Long): ByteArray {
        var x = v
        val out = ByteArrayOutputStream()
        while (true) {
            val b = (x and 0x7F).toInt()
            x = x ushr 7
            if (x == 0L) {
                out.write(b)
                return out.toByteArray()
            }
            out.write(b or 0x80)
        }
    }

    /** Lewati isi grup proto2 (wire type 3) mulai [start]; posisi sesudah end-group atau null. */
    internal fun skipGroup(d: ByteArray, start: Int): Int? {
        var i = start
        var depth = 1
        while (depth > 0) {
            if (i >= d.size) return null
            val (tag, j) = readVarint(d, i) ?: return null
            val num = (tag ushr 3).toInt()
            val wt = (tag and 7).toInt()
            if (num <= 0) return null
            i = when (wt) {
                0 -> {
                    val (_, k) = readVarint(d, j) ?: return null
                    k
                }
                1 -> {
                    if (j + 8 > d.size) return null
                    j + 8
                }
                5 -> {
                    if (j + 4 > d.size) return null
                    j + 4
                }
                2 -> {
                    val (len, m) = readVarint(d, j) ?: return null
                    if (len < 0 || m + len > d.size) return null
                    (m + len).toInt()
                }
                3 -> {
                    depth++
                    j
                }
                4 -> {
                    depth--
                    j
                }
                else -> return null
            }
        }
        return i
    }

    /**
     * Pindai field di DALAM satu grup proto2 mulai [start]
     * (posisi tepat sesudah tag pembuka grup): berhenti di
     * tag penutup grup (wire type 4). Mengembalikan daftar
     * field (posisi absolut di [d]) + posisi sesudah tag
     * penutup, atau null bila tidak terurai bersih.
     */
    private fun scanGroupInner(d: ByteArray, start: Int): Pair<List<Field>, Int>? {
        val out = ArrayList<Field>()
        var i = start
        while (true) {
            if (i >= d.size) return null
            val (tag, j) = readVarint(d, i) ?: return null
            val num = (tag ushr 3).toInt()
            val wt = (tag and 7).toInt()
            if (num <= 0) return null
            if (wt == 4) return out to j
            when (wt) {
                0 -> {
                    val (_, k) = readVarint(d, j) ?: return null
                    out.add(Field(num, wt, j, k, j, i))
                    i = k
                }
                1 -> {
                    if (j + 8 > d.size) return null
                    out.add(Field(num, wt, j, j + 8, j, i))
                    i = j + 8
                }
                5 -> {
                    if (j + 4 > d.size) return null
                    out.add(Field(num, wt, j, j + 4, j, i))
                    i = j + 4
                }
                2 -> {
                    val (len, m) = readVarint(d, j) ?: return null
                    if (len < 0 || m + len > d.size) return null
                    val e = (m + len).toInt()
                    out.add(Field(num, wt, m, e, j, i))
                    i = e
                }
                3 -> {
                    val e = skipGroup(d, j) ?: return null
                    out.add(Field(num, wt, j, e, j, i))
                    i = e
                }
                else -> return null
            }
        }
    }

    /**
     * Hasil navigasi grup area: span grup f11 utuh di
     * pesan kota, span awalan panjang f10 (grup kota
     * adalah field LEN — panjangnya WAJIB ditulis ulang
     * bila isi f10 berubah ukuran), span isi f10, dan
     * id area terurai.
     */
    private class AreaNav(
        val groupSpan: Pair<Int, Int>,
        val lengthSpan: Pair<Int, Int>,
        val contentSpan: Pair<Int, Int>,
        val ids: List<Long>,
    )

    /**
     * Temukan grup area ekspansi di pesan kota (doc13):
     * field 10 (LEN, grup kota) -> field 11 (grup proto2)
     * -> entri-entri grup field 1 berisi {f1 varint id}.
     * Null bila struktur tidak persis begitu / tidak
     * bersih — pemanggil memperlakukannya sebagai "fitur
     * area tidak tersedia untuk file ini", bukan menolak
     * file (filosofi v1.28.1).
     */
    private fun findAreaGroup(cityMsg: ByteArray): AreaNav? {
        val top = scanTop(cityMsg) ?: return null
        val f10 = top.firstOrNull { it.num == 10 && it.wt == 2 } ?: return null
        val content = cityMsg.copyOfRange(f10.vStart, f10.vEnd)
        val children = scanTop(content) ?: return null
        val f11 = children.firstOrNull { it.num == 11 && it.wt == 3 } ?: return null
        val (entries, innerEnd) = scanGroupInner(content, f11.vStart) ?: return null
        if (innerEnd != f11.vEnd) return null
        val ids = ArrayList<Long>()
        for (e in entries) {
            if (e.num != 1 || e.wt != 3) continue
            val (efields, eEnd) = scanGroupInner(content, e.vStart) ?: return null
            if (eEnd != e.vEnd) return null
            val fv = efields.firstOrNull { it.num == 1 && it.wt == 0 } ?: return null
            val v = readVarint(content, fv.vStart)?.first ?: return null
            ids.add(v)
        }
        return AreaNav(
            groupSpan = (f10.vStart + f11.tagStart) to (f10.vStart + f11.vEnd),
            lengthSpan = f10.encStart to f10.vStart,
            contentSpan = f10.vStart to f10.vEnd,
            ids = ids,
        )
    }

    /** Encoding grup f11 lengkap berisi [ids] (entri grup {f1=id}, pola byte game). */
    private fun encodeAreaGroup(ids: List<Long>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(writeVarint((11L shl 3) or 3))
        for (id in ids) {
            out.write(0x0B) // grup field 1 (SGROUP)
            out.write(0x08) // varint field 1
            out.write(writeVarint(id))
            out.write(0x0C) // EGROUP
        }
        out.write(writeVarint((11L shl 3) or 4))
        return out.toByteArray()
    }

    /**
     * Ganti grup area di pesan kota rakitan dengan
     * himpunan lengkap 1..132. Grup dicari ULANG secara
     * struktural di pesan hasil splice (bukan memakai
     * offset parse), jadi aman digabung dengan
     * replacement tata letak yang menulis ulang pesan
     * yang sama. Grup tidak ditemukan -> pengecualian
     * (fail-closed; simpan ditolak).
     */
    private fun spliceOpenAreas(cityMsg: ByteArray): ByteArray {
        val nav = findAreaGroup(cityMsg)
            ?: throw IllegalStateException(
                "Grup area ekspansi (doc13 f10/f11) tidak ditemukan — buka semua area dibatalkan"
            )
        val newGroup = encodeAreaGroup(ALL_AREA_IDS)
        // Grup kota f10 adalah field LEN: awalan
        // panjangnya harus ditulis ulang sesuai ukuran
        // isi baru, kalau tidak pesan rusak (panjang
        // basi lebih pendek dari isi sebenarnya).
        val oldGroupLen = nav.groupSpan.second - nav.groupSpan.first
        val oldContentLen = nav.contentSpan.second - nav.contentSpan.first
        val newContentLen = oldContentLen - oldGroupLen + newGroup.size
        return splice(
            cityMsg,
            listOf(
                nav.lengthSpan to writeVarint(newContentLen.toLong()),
                nav.groupSpan to newGroup,
            ),
        )
    }

    /** Navigasi grup kota doc13 f10: span awalan panjang + span isinya. */
    private class CityGroupNav(
        val lengthSpan: Pair<Int, Int>,
        val contentSpan: Pair<Int, Int>,
    )

    private fun findCityGroup(cityMsg: ByteArray): CityGroupNav? {
        val top = scanTop(cityMsg) ?: return null
        val f10 = top.firstOrNull { it.num == 10 && it.wt == 2 } ?: return null
        return CityGroupNav(f10.encStart to f10.vStart, f10.vStart to f10.vEnd)
    }

    /**
     * Terapkan replacement di dalam ISI grup kota f10
     * (koordinat isi), menulis ulang awalan panjang f10
     * sesuai ukuran isi baru. Fail-closed bila grup tidak
     * ditemukan / isi tidak bersih.
     */
    private fun spliceCityGroup(
        cityMsg: ByteArray,
        contentReps: List<Pair<Pair<Int, Int>, ByteArray>>,
    ): ByteArray {
        val nav = findCityGroup(cityMsg)
            ?: throw IllegalStateException("Grup kota (doc13 f10) tidak ditemukan")
        val content = cityMsg.copyOfRange(nav.contentSpan.first, nav.contentSpan.second)
        val newContent = splice(content, contentReps)
        return splice(
            cityMsg,
            listOf(
                nav.lengthSpan to writeVarint(newContent.size.toLong()),
                nav.contentSpan to newContent,
            ),
        )
    }

    /** Geser semua span field sebesar [by] (untuk field hasil pindai irisan). */
    private fun shiftFields(fields: List<Field>, by: Int): List<Field> =
        fields.map {
            Field(it.num, it.wt, it.vStart + by, it.vEnd + by, it.encStart + by, it.tagStart + by)
        }

    /**
     * Field-field satu wadah bersarang, dalam koordinat
     * [container]: grup proto2 (wire type 3 — bentuk yang
     * dipakai entitas kota, record f101, dan f137 di save
     * asli) dipindai di tempat dengan scanGroupInner;
     * field LEN (wire type 2) dipindai dari irisannya
     * lalu digeser. Null bila tidak terurai bersih.
     */
    private fun scanContainerFields(container: ByteArray, field: Field): List<Field>? {
        return when (field.wt) {
            3 -> scanGroupInner(container, field.vStart)?.first
            2 -> {
                val slice = container.copyOfRange(field.vStart, field.vEnd)
                scanTop(slice)?.let { shiftFields(it, field.vStart) }
            }
            else -> null
        }
    }

    /**
     * Tulis ulang ID pemain di wilayah [regionStart,
     * regionEnd) dari [msg] yang field-fieldnya
     * [fields] (koordinat [msg]): varint bernilai
     * [oldId] diganti [newId]; pesan bersarang (LEN)
     * dan grup proto2 ditelusur rekursif, dan panjang
     * field LEN leluhur di jalur perubahan DIHITUNG
     * ULANG — wajib, karena varint ID baru bisa
     * berbeda panjang dari ID lama (splice datar
     * dengan span parse akan merusak awalan panjang
     * itu). Field yang tidak berubah disalin apa
     * adanya, jadi wilayah tanpa posisi ID kembali
     * byte-identik. Mengembalikan (byte baru, berubah?).
     */
    private fun rewriteIdRegion(
        msg: ByteArray,
        fields: List<Field>,
        regionStart: Int,
        regionEnd: Int,
        oldId: Long,
        newId: Long,
    ): Pair<ByteArray, Boolean> {
        var changed = false
        val out = ByteArrayOutputStream()
        var pos = regionStart
        for (f in fields) {
            out.write(msg, pos, f.tagStart - pos)
            when (f.wt) {
                0 -> {
                    val v = readVarint(msg, f.vStart)
                    if (v != null && v.first == oldId) {
                        out.write(msg, f.tagStart, f.vStart - f.tagStart)
                        out.write(writeVarint(newId))
                        changed = true
                    } else {
                        out.write(msg, f.tagStart, f.vEnd - f.tagStart)
                    }
                }
                2 -> {
                    val content = msg.copyOfRange(f.vStart, f.vEnd)
                    val sub = scanTop(content)
                    if (sub == null) {
                        out.write(msg, f.tagStart, f.vEnd - f.tagStart)
                    } else {
                        val (nb, ch) = rewriteIdRegion(
                            content, sub, 0, content.size, oldId, newId,
                        )
                        if (!ch) {
                            out.write(msg, f.tagStart, f.vEnd - f.tagStart)
                        } else {
                            out.write(msg, f.tagStart, f.encStart - f.tagStart)
                            out.write(writeVarint(nb.size.toLong()))
                            out.write(nb)
                            changed = true
                        }
                    }
                }
                3 -> {
                    val inner = scanContainerFields(msg, f)
                    if (inner == null) {
                        out.write(msg, f.tagStart, f.vEnd - f.tagStart)
                    } else {
                        val contentEnd = inner.lastOrNull()?.vEnd ?: f.vStart
                        val (nb, ch) = rewriteIdRegion(
                            msg, inner, f.vStart, contentEnd, oldId, newId,
                        )
                        if (!ch) {
                            out.write(msg, f.tagStart, f.vEnd - f.tagStart)
                        } else {
                            out.write(msg, f.tagStart, f.vStart - f.tagStart)
                            out.write(nb)
                            out.write(msg, contentEnd, f.vEnd - contentEnd)
                            changed = true
                        }
                    }
                }
                else -> out.write(msg, f.tagStart, f.vEnd - f.tagStart)
            }
            pos = f.vEnd
        }
        out.write(msg, pos, regionEnd - pos)
        return out.toByteArray() to changed
    }

    /**
     * Tulis ulang SEMUA posisi struktural [oldId] di
     * satu pesan dokumen menjadi [newId] (lihat
     * [rewriteIdRegion]). Bukti posisi dari save asli
     * user (kas-save5/8/10): varint ID di dalam
     * dokumen hanya di doc12 — f1/f3 record listing
     * pasar f15/f16/f17 (id penjual/pemilik papan
     * pasar) dan record anggota/klub di pesan klub
     * f90 — dan jumlah posisi struktural + framing
     * persis sama dengan jumlah kemunculan byte
     * varint mentah ID di payload (23/23 di
     * save8+save10, 17/17 di save5). Pesan tanpa
     * posisi ID dikembalikan apa adanya.
     */
    private fun rewritePlayerId(
        msg: ByteArray,
        oldId: Long,
        newId: Long,
    ): ByteArray {
        if (oldId == newId) return msg
        val top = scanTop(msg) ?: return msg
        val (nb, ch) = rewriteIdRegion(msg, top, 0, msg.size, oldId, newId)
        return if (ch) nb else msg
    }

    /** Hasil pencarian entitas: hash bentuk + field f4 + field f10 (semua span koordinat isi f10). */
    private class EntityHit(
        val hash: Long,
        val typeField: Field,
        val contentField: Field?,
    )

    /**
     * Cari entitas kota (anak f12 grup f10 — grup proto2
     * di save asli) yang hash bentuknya (f4) ada di
     * [hashes]. Null bila tidak ada yang cocok; struktur
     * grup kota yang tidak bersih = pengecualian
     * (fail-closed).
     */
    private fun findEntity(
        cityMsg: ByteArray,
        hashes: Set<Long>,
    ): EntityHit? {
        val nav = findCityGroup(cityMsg)
            ?: throw IllegalStateException("Grup kota (doc13 f10) tidak ditemukan")
        val content = cityMsg.copyOfRange(nav.contentSpan.first, nav.contentSpan.second)
        val children = scanTop(content)
            ?: throw IllegalStateException("Isi grup kota tidak terurai bersih")
        for (e in children) {
            if (e.num != 12) continue
            val ef = scanContainerFields(content, e) ?: continue
            val f4 = ef.firstOrNull { it.num == 4 && it.wt == 0 } ?: continue
            val h = readVarint(content, f4.vStart)?.first ?: continue
            if (h in hashes) {
                return EntityHit(h, f4, ef.firstOrNull { it.num == 10 })
            }
        }
        return null
    }

    /**
     * Gudang Material maksimal (v1.37.0): naikkan tier
     * entitas Gudang Material ke L97 dengan mengganti f4
     * entitasnya. TERBUKTI tidak ada field pendamping
     * tier: f10.1 entitas ini konstan 2946759482 di semua
     * tier teratestasi (L1A/L4/L4A/L10/L12 lintas kota
     * cache) — beda dengan Menara Vu. Kapasitas turunan
     * (doc12 f225) SENGAJA tidak disentuh: game
     * menghitungnya ulang dari tier (audit kapasitas
     * 2 Des 2026 — menulis f225 terbukti percuma).
     * Sudah L97 -> pesan dikembalikan apa adanya.
     * Entitas tidak ditemukan -> pengecualian.
     */
    private fun spliceMaterialStorageMax(cityMsg: ByteArray): ByteArray {
        val hit = findEntity(cityMsg, materialStorageHashes())
            ?: throw IllegalStateException(
                "Bangunan Gudang Material tidak ditemukan di kota ini — tier tidak bisa dinaikkan"
            )
        if (hit.hash == MATERIAL_STORAGE_MAX_HASH) return cityMsg
        val rep = (hit.typeField.vStart to hit.typeField.vEnd)
        return spliceCityGroup(cityMsg, listOf(rep to writeVarint(MATERIAL_STORAGE_MAX_HASH)))
    }

    /**
     * Gudang Omega maksimal (v1.38.0): naikkan tier
     * entitas Future_Storage ke L47 dengan mengganti
     * f4 entitasnya — pola Gudang Material L97 yang
     * sama. f10.1 entitas ini konstan per keluarga
     * (1773106136 di save asli di L2; kota cache
     * L2 lain sama) — TIDAK diubah. Kapasitas turunan
     * (doc12 f77) SENGAJA tidak disentuh: bukti
     *  menunjukkan f77 keluaran yang
     * ditulis game dari tier (10 sebelum bangunan ada,
     * 20 di L2) — menulisnya berisiko mengulangi
     * kesalahan f225 Gudang Material. Kapasitas hasil
     * L47 = 245 (basis 10 + 5/tier, cocok dengan
     * lembar spesifikasi user). Sudah L47 -> pesan
     * dikembalikan apa adanya. Entitas tidak
     * ditemukan -> pengecualian.
     */
    private fun spliceOmegaStorageMax(cityMsg: ByteArray): ByteArray {
        val hit = findEntity(cityMsg, futureStorageHashes())
            ?: throw IllegalStateException(
                "Bangunan Gudang Omega (Future Storage) tidak ditemukan di kota ini — " +
                    "tier tidak bisa dinaikkan"
            )
        if (hit.hash == FUTURE_STORAGE_MAX_HASH) return cityMsg
        val rep = (hit.typeField.vStart to hit.typeField.vEnd)
        return spliceCityGroup(cityMsg, listOf(rep to writeVarint(FUTURE_STORAGE_MAX_HASH)))
    }

    /**
     * Menara Vu maksimal (v1.37.0): entitas Vu -> bentuk
     * Vu_Tower_L18 + ID konten pendamping f10.1 =
     * 1937970709 (pasangan teratestasi di kota cache
     * level 99). Sudah L18 -> apa adanya. Reruntuhan
     * (WIP1) ditolak: menara harus diperbaiki dulu di
     * game. Entitas tidak ditemukan -> pengecualian.
     */
    private fun spliceVuTowerMax(cityMsg: ByteArray): ByteArray {
        val hit = findEntity(cityMsg, vuTowerHashes())
            ?: throw IllegalStateException(
                "Menara Vu tidak ditemukan di kota ini — tidak bisa dimaksimalkan"
            )
        if (hit.hash == VU_TOWER_MAX_HASH) return cityMsg
        if (hit.hash == VU_TOWER_WIP1_HASH) {
            throw IllegalStateException(
                "Menara Vu masih reruntuhan (belum diperbaiki di game) — " +
                    "maksimalkan sesudah menara berdiri"
            )
        }
        val f10 = hit.contentField
            ?: throw IllegalStateException("Entitas Menara Vu tidak punya field konten (f10)")
        val nav = findCityGroup(cityMsg)
            ?: throw IllegalStateException("Grup kota (doc13 f10) tidak ditemukan")
        val content = cityMsg.copyOfRange(nav.contentSpan.first, nav.contentSpan.second)
        val inner = scanContainerFields(content, f10)
            ?: throw IllegalStateException("Field konten Menara Vu tidak terurai bersih")
        val c1 = inner.firstOrNull { it.num == 1 && it.wt == 0 }
            ?: throw IllegalStateException("ID konten (f10.1) Menara Vu tidak ditemukan")
        return spliceCityGroup(
            cityMsg,
            listOf(
                (hit.typeField.vStart to hit.typeField.vEnd) to
                    writeVarint(VU_TOWER_MAX_HASH),
                (c1.vStart to c1.vEnd) to
                    writeVarint(VU_TOWER_MAX_CONTENT),
            ),
        )
    }

    /** Encoding satu entri kartu perang {f1 nama, f2 nilai} sebagai field LEN nomor [fieldNum]. */
    private fun encodeWarCardEntry(name: String, value: Long, fieldNum: Int): ByteArray {
        val nb = name.toByteArray(Charsets.UTF_8)
        val inner = ByteArrayOutputStream()
        inner.write(writeVarint((1L shl 3) or 2))
        inner.write(writeVarint(nb.size.toLong()))
        inner.write(nb)
        inner.write(writeVarint((2L shl 3) or 0))
        inner.write(writeVarint(value))
        val ib = inner.toByteArray()
        val out = ByteArrayOutputStream()
        out.write(writeVarint((fieldNum.toLong() shl 3) or 2))
        out.write(writeVarint(ib.size.toLong()))
        out.write(ib)
        return out.toByteArray()
    }

    /** Nilai daun tag segmentasi doc15 f33 yang dicari tombol percobaan v1.52.0. */
    private val FRAUD_TAG_UTF8: ByteArray = "FraudUser".toByteArray(Charsets.UTF_8)

    /** Nilai pengganti daun tag segmentasi doc15 f33 (tombol percobaan v1.52.0). */
    private val NONFRAUD_TAG_UTF8: ByteArray = "NonFraudUser".toByteArray(Charsets.UTF_8)

    /**
     * Hitung daun tag segmentasi bernilai [value] di
     * SATU pesan dokumen tipe 15: field top-level
     * nomor 33 wire 2 yang isinya persis [value].
     * Yang dihitung DAUN f33 — bukan kemunculan
     * string mentah, karena "NonFraudUser"
     * mengandung "FraudUser" sebagai substring.
     * -1 bila pesan tidak terurai bersih.
     */
    private fun tagLeafCount(msg: ByteArray, value: ByteArray): Int {
        val top = scanTop(msg) ?: return -1
        return top.count {
            it.num == 33 && it.wt == 2 &&
                it.vEnd - it.vStart == value.size &&
                msg.copyOfRange(it.vStart, it.vEnd).contentEquals(value)
        }
    }

    /**
     * Tulis ulang tag segmentasi (v1.52.0, PERCOBAAN
     * — perintah Kas 2 Des 19:03 WIB): daun doc15
     * f33 bernilai persis "FraudUser" diganti
     * "NonFraudUser" di pesan [msg]. Fail-closed:
     * daun FraudUser di pesan ini harus tepat satu —
     * selain itu pengecualian dan tidak ada byte
     * yang berubah. Bekerja struktural di pesan
     * FINAL (sesudah semua splice lain) jadi tidak
     * ada span parse yang batal; panjang field dan
     * dokumen dihitung ulang oleh framing build.
     */
    private fun spliceFraudTag(msg: ByteArray): ByteArray {
        val top = scanTop(msg)
            ?: throw IllegalStateException(
                "Pesan doc15 tidak terurai bersih — penulisan ulang tag dibatalkan"
            )
        val fraud = top.filter {
            it.num == 33 && it.wt == 2 &&
                it.vEnd - it.vStart == FRAUD_TAG_UTF8.size &&
                msg.copyOfRange(it.vStart, it.vEnd).contentEquals(FRAUD_TAG_UTF8)
        }
        if (fraud.size != 1) {
            throw IllegalStateException(
                "Daun tag FraudUser (doc15 f33) ditemukan ${fraud.size} " +
                    "— penulisan ulang tag dibatalkan"
            )
        }
        val f = fraud[0]
        val enc = ByteArrayOutputStream()
        enc.write(writeVarint(NONFRAUD_TAG_UTF8.size.toLong()))
        enc.write(NONFRAUD_TAG_UTF8)
        return splice(msg, listOf((f.encStart to f.vEnd) to enc.toByteArray()))
    }

    /**
     * True bila [doc] memuat tepat satu daun tag
     * "FraudUser" (doc15 f33) dan belum ada daun
     * "NonFraudUser" — syarat tombol percobaan
     * penulisan ulang tag v1.52.0 bisa ditahan.
     * Pemeriksaan di pesan parse (belum displice);
     * build memeriksa ulang di pesan final dan
     * menolak simpan bila syaratnya tidak terpenuhi
     * di sana (fail-closed).
     */
    fun hasFraudTag(doc: Doc): Boolean {
        var fraud = 0
        var nonFraud = 0
        for ((type, msg) in doc.docs) {
            if (type != 15) continue
            val f = tagLeafCount(msg, FRAUD_TAG_UTF8)
            val n = tagLeafCount(msg, NONFRAUD_TAG_UTF8)
            if (f < 0 || n < 0) return false
            fraud += f
            nonFraud += n
        }
        return fraud == 1 && nonFraud == 0
    }

    /**
     * Kartu perang maksimal (v1.37.0): lima kartu bernama
     * di doc12 f96.5 di-set ke [WAR_CARD_VALUE] — yang
     * sudah ada diganti nilainya, yang belum ada
     * ditambahkan sebagai entri baru di akhir isi f96
     * (pola encoding game). Field lain f96 (termasuk
     * slot f96.4) tidak disentuh. f96 yang sama sekali
     * tidak ada -> field baru ditempel di akhir pesan
     * dompet berisi slot aktif {WarDisaster1, 1} + lima
     * kartu (bentuk yang teramati di save asli).
     * Struktur f96 yang tidak bersih -> pengecualian.
     */
    private fun spliceWarCards(walletMsg: ByteArray): ByteArray {
        val top = scanTop(walletMsg)
            ?: throw IllegalStateException("Pesan dompet tidak terurai bersih — kartu perang dibatalkan")
        val f96 = top.firstOrNull { it.num == 96 && it.wt == 2 }
        if (f96 == null) {
            val content = ByteArrayOutputStream()
            content.write(encodeWarCardEntry("WarDisaster1", 1L, fieldNum = 4))
            for (name in WAR_CARD_NAMES) {
                content.write(encodeWarCardEntry(name, WAR_CARD_VALUE, fieldNum = 5))
            }
            val cb = content.toByteArray()
            val fieldBytes = ByteArrayOutputStream()
            fieldBytes.write(writeVarint((96L shl 3) or 2))
            fieldBytes.write(writeVarint(cb.size.toLong()))
            fieldBytes.write(cb)
            return walletMsg + fieldBytes.toByteArray()
        }
        val content = walletMsg.copyOfRange(f96.vStart, f96.vEnd)
        val children = scanTop(content)
            ?: throw IllegalStateException("Isi f96 tidak terurai bersih — kartu perang dibatalkan")
        val reps = ArrayList<Pair<Pair<Int, Int>, ByteArray>>()
        val found = HashSet<String>()
        for (e in children) {
            if (e.num != 5 || e.wt != 2) continue
            val ec = content.copyOfRange(e.vStart, e.vEnd)
            val ef = scanTop(ec) ?: continue
            val nameF = ef.firstOrNull { it.num == 1 && it.wt == 2 } ?: continue
            if (ef.none { it.num == 2 && it.wt == 0 }) continue
            val nm = try {
                String(ec, nameF.vStart, nameF.vEnd - nameF.vStart, Charsets.UTF_8)
            } catch (ex: Exception) {
                continue
            }
            if (nm !in WAR_CARD_NAMES) continue
            found.add(nm)
            reps.add((e.tagStart to e.vEnd) to encodeWarCardEntry(nm, WAR_CARD_VALUE, fieldNum = 5))
        }
        val spliced = if (reps.isEmpty()) content else splice(content, reps)
        val missing = WAR_CARD_NAMES.filter { it !in found }
        val finalContent = if (missing.isEmpty()) {
            spliced
        } else {
            val appended = ByteArrayOutputStream()
            appended.write(spliced)
            for (nm in missing) {
                appended.write(encodeWarCardEntry(nm, WAR_CARD_VALUE, fieldNum = 5))
            }
            appended.toByteArray()
        }
        return splice(
            walletMsg,
            listOf(
                (f96.encStart to f96.vStart) to writeVarint(finalContent.size.toLong()),
                (f96.vStart to f96.vEnd) to finalContent,
            ),
        )
    }

    /**
     * Kandidat premium Pas Wali Kota (v1.37.0): doc12
     * f137.f7 = 2 (tafsir 1 = Regular, 2 = Premium dari
     * string biner SeasonPassRegular/SeasonPassPremium —
     * INDIKASI, tanpa save pembanding berpremium; status
     * premium adalah transaksi server dan bisa ditimpa
     * sinkronisasi). Terapkan-bila-ada: f137/f7 yang
     * tidak ditemukan membuat langkah ini diam-diam
     * dilewati (fitur percobaan tidak boleh menggagalkan
     * simpan); nilai selain itu diganti 2.
     */
    private fun spliceMayorPassPremium(walletMsg: ByteArray): ByteArray {
        val top = scanTop(walletMsg) ?: return walletMsg
        val f137 = top.firstOrNull { it.num == 137 } ?: return walletMsg
        val inner = scanContainerFields(walletMsg, f137) ?: return walletMsg
        val f7 = inner.firstOrNull { it.num == 7 && it.wt == 0 } ?: return walletMsg
        return splice(walletMsg, listOf((f7.vStart to f7.vEnd) to writeVarint(2L)))
    }

    /**
     * Replacement untuk mengganti ISI satu field wadah
     * dengan [newContent]: field LEN (wire 2) ditulis
     * ulang awalan panjangnya; grup proto2 (wire 3)
     * ditulis ulang tag pembuka + isi + tag penutupnya.
     * Span + byte hasil siap untuk splice di pesan
     * pemilik field.
     */
    private fun encodeContainerField(
        msg: ByteArray, field: Field, newContent: ByteArray,
    ): Pair<Pair<Int, Int>, ByteArray> {
        return when (field.wt) {
            2 -> (field.encStart to field.vEnd) to
                (writeVarint(newContent.size.toLong()) + newContent)
            3 -> (field.tagStart to field.vEnd) to
                (msg.copyOfRange(field.tagStart, field.vStart) + newContent +
                    writeVarint((field.num.toLong() shl 3) or 4))
            else -> throw IllegalStateException(
                "Field ${field.num} bukan wadah (wire ${field.wt})"
            )
        }
    }

    /**
     * Poin Kontes Wali Kota (v1.40.0): tulis salinan
     * doc12 f69.3 — f3 di dalam pesan kontes f69 (LEN),
     * jadi awalan panjang f69 dihitung ulang (pola
     * spliceWarCards). Dua salinan lain (f81 dompet +
     * f17 kota) ditulis lewat span datar di build.
     * f69 tidak ada -> pesan apa adanya (salinan lain
     * tetap ditulis build).
     */
    private fun spliceComPoints(walletMsg: ByteArray, value: Long): ByteArray {
        val top = scanTop(walletMsg)
            ?: throw IllegalStateException(
                "Pesan dompet tidak terurai bersih — poin Kontes Wali Kota dibatalkan"
            )
        val f69 = top.firstOrNull { it.num == 69 && it.wt == 2 } ?: return walletMsg
        val content = walletMsg.copyOfRange(f69.vStart, f69.vEnd)
        val children = scanTop(content)
            ?: throw IllegalStateException("Isi pesan kontes (doc12 f69) tidak terurai bersih")
        val f3 = children.firstOrNull { it.num == 3 && it.wt == 0 }
            ?: throw IllegalStateException("Field poin kontes (doc12 f69.3) tidak ditemukan")
        val newContent = splice(content, listOf((f3.vStart to f3.vEnd) to writeVarint(value)))
        return splice(
            walletMsg,
            listOf(
                (f69.encStart to f69.vStart) to writeVarint(newContent.size.toLong()),
                (f69.vStart to f69.vEnd) to newContent,
            ),
        )
    }

    /**
     * Edit state perang doc12 f96 (v1.40.0) dalam SATU
     * lintasan struktural — semua edit bersarang di
     * dalam f96 (LEN) wajib lewat sini: splice datar
     * dengan span parse akan merusak awalan panjang
     * leluhur begitu panjang varint berubah (pelajaran
     * warpass_work: rebuild raw bottom-up). Tiap tahap
     * memindai ULANG isi f96 hasil tahap sebelumnya.
     *
     * - [warPoints] non-null: doc12 f96.46 (poin
     *  kumulatif) diganti. Peringkat f45 + ambang f47
     *  SENGAJA tidak disentuh — game memeliharanya
     *  dari poin (terbukti bergerak persis saat poin
     *  melewati ambang di save asli).
     * - [energyFull]: sesi perang f49 — f7 (energi
     *  kini) di-set sama dengan f8 (energi maks).
     *  f49 tidak ada -> pengecualian (UI sudah
     *  menjelaskan lebih dulu; ini fail-closed).
     * - [vuPassMax]: f3 (kerusakan) SEMUA record
     *  monster f52 di-set [VU_PASS_DAMAGE_MAX] —
     *  hipotesis INDIKASI progres Pas Vu diturunkan
     *  game dari kerusakan monster vs ambang bintang
     *  record-nya.
     */
    private fun spliceWarState(
        walletMsg: ByteArray,
        warPoints: Long?,
        energyFull: Boolean,
        vuPassMax: Boolean,
    ): ByteArray {
        val top = scanTop(walletMsg)
            ?: throw IllegalStateException(
                "Pesan dompet tidak terurai bersih — edit perang dibatalkan"
            )
        val f96 = top.firstOrNull { it.num == 96 && it.wt == 2 }
            ?: throw IllegalStateException("State perang (doc12 f96) tidak ditemukan di file ini")
        var content = walletMsg.copyOfRange(f96.vStart, f96.vEnd)
        if (warPoints != null) {
            val children = scanTop(content)
                ?: throw IllegalStateException("Isi f96 tidak terurai bersih — poin perang dibatalkan")
            val f46 = children.firstOrNull { it.num == 46 && it.wt == 0 }
                ?: throw IllegalStateException("Field poin perang (doc12 f96.46) tidak ditemukan")
            content = splice(content, listOf((f46.vStart to f46.vEnd) to writeVarint(warPoints)))
        }
        if (energyFull) {
            val children = scanTop(content)
                ?: throw IllegalStateException("Isi f96 tidak terurai bersih — energi perang dibatalkan")
            val f49 = children.firstOrNull { it.num == 49 && (it.wt == 2 || it.wt == 3) }
                ?: throw IllegalStateException(
                    "Tidak ada sesi perang aktif (doc12 f96.49) di file ini — " +
                        "energi perang hanya ada saat perang klub berjalan"
                )
            val inner = scanContainerFields(content, f49)
                ?: throw IllegalStateException("Isi sesi perang (f96.49) tidak terurai bersih")
            val f7 = inner.firstOrNull { it.num == 7 && it.wt == 0 }
                ?: throw IllegalStateException("Field energi perang (f96.49.7) tidak ditemukan")
            val f8 = inner.firstOrNull { it.num == 8 && it.wt == 0 }
                ?: throw IllegalStateException("Field energi perang maksimum (f96.49.8) tidak ditemukan")
            val maxV = readVarint(content, f8.vStart)?.first
                ?: throw IllegalStateException("Nilai energi perang maksimum tidak terbaca")
            val innerBytes = content.copyOfRange(f49.vStart, f49.vEnd)
            val newInner = splice(
                innerBytes,
                listOf(
                    (f7.vStart - f49.vStart to f7.vEnd - f49.vStart) to writeVarint(maxV)
                ),
            )
            content = splice(content, listOf(encodeContainerField(content, f49, newInner)))
        }
        if (vuPassMax) {
            val children = scanTop(content)
                ?: throw IllegalStateException("Isi f96 tidak terurai bersih — Pas Vu dibatalkan")
            val recs = children.filter { it.num == 52 && (it.wt == 2 || it.wt == 3) }
            if (recs.isEmpty()) {
                throw IllegalStateException(
                    "Tidak ada record kerusakan monster (doc12 f96.52) di file ini — " +
                        "Pas Vu belum punya progres lokal yang bisa diatur"
                )
            }
            val reps = ArrayList<Pair<Pair<Int, Int>, ByteArray>>()
            for (rec in recs) {
                val inner = scanContainerFields(content, rec)
                    ?: throw IllegalStateException("Record f96.52 tidak terurai bersih")
                val f3 = inner.firstOrNull { it.num == 3 && it.wt == 0 }
                    ?: throw IllegalStateException("Field kerusakan monster (f96.52.3) tidak ditemukan")
                val recBytes = content.copyOfRange(rec.vStart, rec.vEnd)
                val newRec = splice(
                    recBytes,
                    listOf(
                        (f3.vStart - rec.vStart to f3.vEnd - rec.vStart) to
                            writeVarint(VU_PASS_DAMAGE_MAX)
                    ),
                )
                reps.add(encodeContainerField(content, rec, newRec))
            }
            content = splice(content, reps)
        }
        return splice(
            walletMsg,
            listOf(
                (f96.encStart to f96.vStart) to writeVarint(content.size.toLong()),
                (f96.vStart to f96.vEnd) to content,
            ),
        )
    }

    /**
     * Naikkan segmen jalan biasa di ISI satu grup kota
     * (isi f10 Ibu Kota atau isi f40 Region — format
     * isinya identik): grup jalan = anak f10 isi, segmen
     * = anak f1 grup jalan, tipe = f1 segmen. Hanya
     * keluarga Road1..Road6 ([ROAD_TIER_OLD_MIN]..
     * [ROAD_TIER_OLD_MAX]) yang diganti [ROAD7_HASH];
     * keluarga lain (pintu masuk Highway1, boardwalk,
     * jalan region 2871969856, dst.) tidak disentuh.
     * Mengembalikan (isi baru, jumlah segmen berubah).
     * Dipakai parse (menghitung) + build (menulis).
     */
    private fun upgradeRoadsInGroupContent(
        content: ByteArray,
    ): Pair<ByteArray, Int> {
        val children = scanTop(content) ?: return content to 0
        val roads = children.firstOrNull { it.num == 10 && (it.wt == 2 || it.wt == 3) }
            ?: return content to 0
        val segs = scanContainerFields(content, roads) ?: return content to 0
        val reps = ArrayList<Pair<Pair<Int, Int>, ByteArray>>()
        var count = 0
        for (seg in segs) {
            if (seg.num != 1) continue
            val sf = scanContainerFields(content, seg) ?: continue
            val f1 = sf.firstOrNull { it.num == 1 && it.wt == 0 } ?: continue
            val v = readVarint(content, f1.vStart)?.first ?: continue
            if (v in ROAD_TIER_OLD_MIN..ROAD_TIER_OLD_MAX) {
                reps.add((f1.vStart to f1.vEnd) to writeVarint(ROAD7_HASH))
                count++
            }
        }
        if (reps.isEmpty()) return content to 0
        return splice(content, reps) to count
    }

    /**
     * Semua Jalan Maksimal (v1.40.0): segmen jalan
     * biasa di grup kota f10 DAN dokumen region f40
     * (bila ada) dinaikkan ke Road7. Grup dicari ulang
     * struktural di pesan hasil splice (pola
     * spliceOpenAreas), jadi aman digabung replacement
     * tata letak / tier bangunan di pesan yang sama.
     */
    private fun spliceAllRoadsMax(cityMsg: ByteArray): ByteArray {
        var msg = cityMsg
        val nav = findCityGroup(msg)
            ?: throw IllegalStateException("Grup kota (doc13 f10) tidak ditemukan")
        val content = msg.copyOfRange(nav.contentSpan.first, nav.contentSpan.second)
        val (newContent, _) = upgradeRoadsInGroupContent(content)
        if (!newContent.contentEquals(content)) {
            msg = spliceCityGroup(msg, listOf((0 to content.size) to newContent))
        }
        val top = scanTop(msg) ?: return msg
        val rg = top.firstOrNull { it.num == 40 && (it.wt == 2 || it.wt == 3) }
            ?: return msg
        val rc = msg.copyOfRange(rg.vStart, rg.vEnd)
        val (newRc, _) = upgradeRoadsInGroupContent(rc)
        if (!newRc.contentEquals(rc)) {
            msg = splice(msg, listOf(encodeContainerField(msg, rg, newRc)))
        }
        return msg
    }

    /**
     * Pindai field top-level satu pesan protobuf (grup proto2
     * didukung). Null bila ada byte yang tidak terurai persis
     * sampai akhir — pesan harus bersih 100%.
     */
    private fun scanTop(d: ByteArray): List<Field>? {
        val out = ArrayList<Field>()
        var i = 0
        while (i < d.size) {
            val (tag, j) = readVarint(d, i) ?: return null
            val num = (tag ushr 3).toInt()
            val wt = (tag and 7).toInt()
            if (num <= 0) return null
            when (wt) {
                0 -> {
                    val (_, k) = readVarint(d, j) ?: return null
                    out.add(Field(num, wt, j, k, j, i))
                    i = k
                }
                1 -> {
                    if (j + 8 > d.size) return null
                    out.add(Field(num, wt, j, j + 8, j, i))
                    i = j + 8
                }
                5 -> {
                    if (j + 4 > d.size) return null
                    out.add(Field(num, wt, j, j + 4, j, i))
                    i = j + 4
                }
                2 -> {
                    val (len, m) = readVarint(d, j) ?: return null
                    if (len < 0 || m + len > d.size) return null
                    val e = (m + len).toInt()
                    out.add(Field(num, wt, m, e, j, i))
                    i = e
                }
                3 -> {
                    val e = skipGroup(d, j) ?: return null
                    out.add(Field(num, wt, j, e, j, i))
                    i = e
                }
                else -> return null
            }
        }
        return out
    }

    private fun varintValue(d: ByteArray, f: Field): Long? {
        if (f.wt != 0) return null
        return readVarint(d, f.vStart)?.first
    }

    private fun readU32LE(b: ByteArray, off: Int): Long =
        (b[off].toInt() and 0xFF).toLong() or
            ((b[off + 1].toInt() and 0xFF).toLong() shl 8) or
            ((b[off + 2].toInt() and 0xFF).toLong() shl 16) or
            ((b[off + 3].toInt() and 0xFF).toLong() shl 24)

    /**
     * Pisahkan member gzip dari trailer luarnya. Header gzip
     * diurai manual dan deflate dibaca dengan Inflater mentah
     * supaya posisi akhir member diketahui persis; CRC32 +
     * ISIZE member diverifikasi (fail-closed).
     * Mengembalikan (payload, trailer luar) atau null.
     */
    internal fun splitGzip(bytes: ByteArray): Pair<ByteArray, ByteArray>? {
        if (bytes.size < 18) return null
        if ((bytes[0].toInt() and 0xFF) != 0x1F || (bytes[1].toInt() and 0xFF) != 0x8B) return null
        if (bytes[2].toInt() != 8) return null // metode deflate
        val flg = bytes[3].toInt() and 0xFF
        var i = 10
        if (flg and 4 != 0) { // FEXTRA
            if (i + 2 > bytes.size) return null
            val xlen = (bytes[i].toInt() and 0xFF) or ((bytes[i + 1].toInt() and 0xFF) shl 8)
            i += 2 + xlen
        }
        if (flg and 8 != 0) { // FNAME (string \0-terminated)
            while (i < bytes.size && bytes[i].toInt() != 0) i++
            i++
        }
        if (flg and 16 != 0) { // FCOMMENT
            while (i < bytes.size && bytes[i].toInt() != 0) i++
            i++
        }
        if (flg and 2 != 0) i += 2 // FHCRC
        if (i > bytes.size) return null
        val inflater = Inflater(true)
        inflater.setInput(bytes, i, bytes.size - i)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        try {
            while (!inflater.finished()) {
                val n = inflater.inflate(buf)
                if (n == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) return null
                } else {
                    out.write(buf, 0, n)
                }
            }
        } catch (e: Exception) {
            return null
        }
        val consumed = inflater.totalIn
        inflater.end()
        val crcOff = i + consumed
        if (crcOff + 8 > bytes.size) return null
        val payload = out.toByteArray()
        val crc = CRC32()
        crc.update(payload)
        if (crc.value != readU32LE(bytes, crcOff)) return null
        if (readU32LE(bytes, crcOff + 4) != (payload.size.toLong() and 0xFFFFFFFFL)) return null
        val trailer = bytes.copyOfRange(crcOff + 8, bytes.size)
        return payload to trailer
    }

    /** Gzip satu member standar (header ditulis GZIPOutputStream). */
    internal fun gzip(payload: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(payload) }
        return baos.toByteArray()
    }

    /**
     * Parse + validasi file save utama SimCity (0.pb).
     * Mengembalikan null bila bukan file itu / strukturnya
     * tidak persis cocok (fail-closed).
     */
    fun parse(bytes: ByteArray): Doc? {
        val (payload, outerTrailer) = splitGzip(bytes) ?: return null
        if (payload.size < 8 + 1 + 20) return null
        val (playerId, afterId) = readVarint(payload, 8) ?: return null
        if (playerId <= 0) return null
        val docsEnd = payload.size - 20
        val docs = ArrayList<Pair<Int, ByteArray>>()
        var i = afterId
        while (i < docsEnd) {
            val type = payload[i].toInt() and 0xFF
            val (len, j) = readVarint(payload, i + 1) ?: return null
            if (len < 0 || j + len > docsEnd) return null
            val e = (j + len).toInt()
            val msg = payload.copyOfRange(j, e)
            if (scanTop(msg) == null) return null // tiap pesan harus bersih 100%
            docs.add(type to msg)
            i = e
        }
        if (i != docsEnd || docs.size < 2) return null

        // Dompet: dokumen tipe 12 yang kepalanya persis berpola
        // f1 varint, f2 bytes, f3/f4/f5 varint (Simoleons,
        // SimCash, mata uang ketiga). Wajib tepat satu.
        var walletIdx = -1
        var spans: List<Pair<Int, Int>>? = null
        var walletValues: List<Long>? = null
        var invList: List<Pair<Long, Long>>? = null
        var invSpan: Pair<Int, Int>? = null
        var walletFieldList: List<Field>? = null
        var walletMsgRef: ByteArray? = null
        for ((idx, pair) in docs.withIndex()) {
            if (pair.first != 12) continue
            val msg = pair.second
            val f = scanTop(msg) ?: continue
            if (f.size < 5) continue
            if (f[0].num != 1 || f[0].wt != 0) continue
            if (f[1].num != 2 || f[1].wt != 2) continue
            if (f[2].num != 3 || f[2].wt != 0) continue
            if (f[3].num != 4 || f[3].wt != 0) continue
            if (f[4].num != 5 || f[4].wt != 0) continue
            if (walletIdx >= 0) return null // ambigu — fail-closed
            // Inventaris: semua field 11 (LEN) di dokumen ini.
            // Tiap entri wajib tepat {f1 varint hash, f2 varint
            // jumlah} (entri peta protobuf) — di luar itu file
            // ditolak supaya rakit ulang tidak membuang data.
            val inv = ArrayList<Pair<Long, Long>>()
            var firstInv: Field? = null
            var lastInv: Field? = null
            var firstInvIdx = -1
            var lastInvIdx = -1
            for ((fi, field) in f.withIndex()) {
                if (field.num != 11) continue
                if (field.wt != 2) return null
                val entryBytes = msg.copyOfRange(field.vStart, field.vEnd)
                val ef = scanTop(entryBytes) ?: return null
                if (ef.size != 2) return null
                if (ef[0].num != 1 || ef[0].wt != 0) return null
                if (ef[1].num != 2 || ef[1].wt != 0) return null
                val hash = varintValue(entryBytes, ef[0]) ?: return null
                val count = varintValue(entryBytes, ef[1]) ?: return null
                inv.add(hash to count)
                if (firstInv == null) {
                    firstInv = field
                    firstInvIdx = fi
                }
                lastInv = field
                lastInvIdx = fi
            }
            // Run f11 wajib menempel (terbukti di save asli):
            // field di antara entri pertama dan terakhir harus
            // f11 semua, supaya penggantian satu rentang tidak
            // menelan field lain.
            if (firstInvIdx >= 0) {
                for (fi in firstInvIdx..lastInvIdx) {
                    if (f[fi].num != 11) return null
                }
            }
            walletIdx = idx
            walletFieldList = f
            walletMsgRef = msg
            spans = listOf(
                f[2].vStart to f[2].vEnd,
                f[3].vStart to f[3].vEnd,
                f[4].vStart to f[4].vEnd,
            )
            walletValues = listOf(
                varintValue(msg, f[2]) ?: return null,
                varintValue(msg, f[3]) ?: return null,
                varintValue(msg, f[4]) ?: return null,
            )
            invList = inv
            invSpan = if (firstInv != null && lastInv != null) {
                // Wajib dari TAG entri pertama: run pengganti
                // memuat tag tiap entri. (v1.16.0 keliru memakai
                // encStart — posisi varint panjang — sehingga
                // tersisa satu tag yatim dan parse ulang gagal;
                // diperbaiki v1.16.1.)
                firstInv.tagStart to lastInv.vEnd
            } else {
                msg.size to msg.size // belum ada inventaris — sisip di akhir pesan
            }
        }
        if (walletIdx < 0) return null
        val wSpans = spans ?: return null
        val wVals = walletValues ?: return null
        val wInv = invList ?: return null
        val wInvSpan = invSpan ?: return null

        // Info kota: dokumen tipe 13 yang field utamanya lengkap
        // (f3 XP, f4 level, f11 nama string, f12 kebahagiaan,
        // f13 populasi, f14 kapasitas — terbukti ada di save
        // asli user). Wajib tepat satu yang cocok.
        var cityIdx = -1
        var cityFields: Map<Int, Field>? = null
        var cityMsg: ByteArray? = null
        var cityFieldList: List<Field>? = null
        for ((idx, pair) in docs.withIndex()) {
            if (pair.first != 13) continue
            val f = scanTop(pair.second) ?: continue
            val byNum = HashMap<Int, Field>()
            for (field in f) if (field.num !in byNum) byNum[field.num] = field
            fun isVar(num: Int) = byNum[num]?.wt == 0
            if (!isVar(3) || !isVar(4) || byNum[11]?.wt != 2 ||
                !isVar(12) || !isVar(13) || !isVar(14)
            ) {
                continue
            }
            if (cityIdx >= 0) return null // ambigu — fail-closed
            cityIdx = idx
            cityFields = byNum
            cityMsg = pair.second
            cityFieldList = f
        }
        val cFields = cityFields ?: return null
        val cMsg = cityMsg ?: return null
        fun cityVar(num: Int): Long {
            val f = cFields[num] ?: return 0L
            return varintValue(cMsg, f) ?: 0L
        }
        fun varSpan(num: Int): Pair<Int, Int> {
            val f = cFields.getValue(num)
            return f.vStart to f.vEnd
        }
        val nameField = cFields.getValue(11)
        val playerName = try {
            String(cMsg, nameField.vStart, nameField.vEnd - nameField.vStart, Charsets.UTF_8)
        } catch (e: Exception) {
            return null
        }

        // ===== Span kandidat cermin statistik (v1.28.1) =====
        // FILOSOFI BARU — tahan perubahan pola: parse TIDAK
        // memvalidasi nilai cermin sama sekali. Semua span
        // kandidat dikumpulkan murni berdasarkan struktur
        // (path doc/field), lengkap dengan nilainya saat
        // parse; keputusan menulis ulang diambil di build
        // (hanya cermin yang nilainya sama dengan nilai
        // utama lama yang ditulis). Sejarahnya: v1.26.1
        // mewajibkan semua cermin cocok dan v1.27.1
        // melonggarkan tracker saja (wajib >= 1 cocok) —
        // dua-duanya menolak file sah user begitu pola save
        // bergeser (level 19: Population1..3 menyimpan
        // angka tier/milestone; level 23: Population4..6
        // bernilai 999999, nol tracker cocok). Cermin yang
        // hilang/rusak pun tidak menolak file: byte-nya
        // tidak disentuh, jadi mempertahankannya aman.
        val wFields = walletFieldList ?: return null
        val wMsg = walletMsgRef ?: return null
        val cFieldList = cityFieldList ?: return null

        // Kapasitas gudang (v1.35.0): doc12 f22 (Gudang
        // Kota) + f225 (Gudang Material) — varint teratas
        // dompet, masing-masing terbukti muncul tepat satu
        // kali di semua save asli yang diaudit, tanpa
        // cermin dan tanpa field penentu (lihat
        // STORAGE_CAPACITY_EDIT.md + CAPACITY_VERDICT.md).
        // Field yang hilang tidak menolak file (filosofi
        // v1.28.1): span-nya null dan fitur kapasitas
        // dinonaktifkan untuk file itu.
        val csField = wFields.firstOrNull { it.num == 22 && it.wt == 0 }
        val msField = wFields.firstOrNull { it.num == 225 && it.wt == 0 }
        val csSpan = csField?.let { it.vStart to it.vEnd }
        val msSpan = msField?.let { it.vStart to it.vEnd }
        val csValue = csField?.let { varintValue(wMsg, it) } ?: 0L
        val msValue = msField?.let { varintValue(wMsg, it) } ?: 0L

        // Kunci Platinum + Poin Vu (v1.37.0): varint
        // teratas dompet f70 / f26, masing-masing tepat
        // satu kali di save asli; field yang hilang tidak
        // menolak file (span null, entri tidak dibuat).
        val ptField = wFields.firstOrNull { it.num == 70 && it.wt == 0 }
        val ptSpan = ptField?.let { it.vStart to it.vEnd }
        val ptValue = ptField?.let { varintValue(wMsg, it) } ?: 0L
        val vuField = wFields.firstOrNull { it.num == 26 && it.wt == 0 }
        val vuSpan = vuField?.let { it.vStart to it.vEnd }
        val vuValue = vuField?.let { varintValue(wMsg, it) } ?: 0L

        // Neo Simoleons (v1.38.0): varint teratas dompet
        // f76 — pola yang sama dengan f70/f26 (tepat satu
        // kali di save asli; hilang tidak menolak file).
        val neoField = wFields.firstOrNull { it.num == 76 && it.wt == 0 }
        val neoSpan = neoField?.let { it.vStart to it.vEnd }
        val neoValue = neoField?.let { varintValue(wMsg, it) } ?: 0L

        // Poin Kontes Wali Kota (v1.40.0): skor CoM
        // tersimpan di TIGA salinan yang selalu sama di
        // save asli — doc12 f69.3 (di dalam pesan
        // kontes f69), doc12 f81 (varint teratas dompet),
        // doc13 f17 (varint teratas kota) — 4250 di
        // save8/10/11, cocok persis dengan baris papan
        // peringkat user di layar (warpass_work). Nilai
        // utama = f69.3 bila terurai, lalu f81, lalu f17.
        // Salinan yang hilang tidak menolak file: entri
        // hanya dibuat bila minimal satu salinan ada.
        val com81Field = wFields.firstOrNull { it.num == 81 && it.wt == 0 }
        val com81Span = com81Field?.let { it.vStart to it.vEnd }
        val com81Value = com81Field?.let { varintValue(wMsg, it) }
        var com69Value: Long? = null
        val com69Field = wFields.firstOrNull { it.num == 69 && it.wt == 2 }
        if (com69Field != null) {
            val c69 = wMsg.copyOfRange(com69Field.vStart, com69Field.vEnd)
            val f3 = scanTop(c69)?.firstOrNull { it.num == 3 && it.wt == 0 }
            if (f3 != null) com69Value = varintValue(c69, f3)
        }
        val com17Field = cFields[17]?.takeIf { it.wt == 0 }
        val com17Span = com17Field?.let { it.vStart to it.vEnd }
        val com17Value = com17Field?.let { varintValue(cMsg, it) }
        val comPointsValue = com69Value ?: com81Value ?: com17Value ?: 0L
        val hasComCopies = com69Value != null || com81Field != null || com17Field != null

        // State perang doc12 f96 (v1.40.0): f45
        // peringkat + f47 ambang berikutnya DIPELIHARA
        // GAME dari poin kumulatif f46 (terbukti
        // bergerak persis saat poin melewati ambang di
        // save asli) — parse hanya membaca untuk
        // ditampilkan; build menulis f46 SAJA. Sesi
        // perang aktif f49 {f7 energi kini, f8 energi
        // maks}; record kerusakan monster f52 = dasar
        // hipotesis Pas Vu (INDIKASI). Struktur yang
        // tidak bersih = fitur perang tidak tersedia
        // untuk file ini, bukan menolak file.
        var warPointsValue = 0L
        var warRankValue = 0L
        var warNextValue = 0L
        var warEnergyValue: Long? = null
        var warEnergyMaxValue: Long? = null
        var hasWarSessionValue = false
        var hasVuRecordsValue = false
        val warField = wFields.firstOrNull { it.num == 96 && it.wt == 2 }
        val hasWarStateValue = warField != null
        if (warField != null) {
            val ch96 = scanContainerFields(wMsg, warField)
            if (ch96 != null) {
                warRankValue = ch96.firstOrNull { it.num == 45 && it.wt == 0 }
                    ?.let { readVarint(wMsg, it.vStart)?.first } ?: 0L
                warPointsValue = ch96.firstOrNull { it.num == 46 && it.wt == 0 }
                    ?.let { readVarint(wMsg, it.vStart)?.first } ?: 0L
                warNextValue = ch96.firstOrNull { it.num == 47 && it.wt == 0 }
                    ?.let { readVarint(wMsg, it.vStart)?.first } ?: 0L
                val f49 = ch96.firstOrNull { it.num == 49 }
                if (f49 != null) {
                    val ch49 = scanContainerFields(wMsg, f49)
                    if (ch49 != null) {
                        hasWarSessionValue = true
                        warEnergyValue = ch49.firstOrNull { it.num == 7 && it.wt == 0 }
                            ?.let { readVarint(wMsg, it.vStart)?.first }
                        warEnergyMaxValue = ch49.firstOrNull { it.num == 8 && it.wt == 0 }
                            ?.let { readVarint(wMsg, it.vStart)?.first }
                    }
                }
                hasVuRecordsValue = ch96.any { it.num == 52 }
            }
        }

        // Penghitung bernama doc12 f101 (v1.37.0): record
        // {f2 saldo, f3 batas/0, f4 id string}. 'LightTokens'
        // = Token Cahaya; record lain pertama (bukan
        // 'GoldenTicket' — itu item f11) = Poin Pas Wali
        // Kota musim berjalan (id instans per musim, di
        // save asli '406273200'). Record yang tidak
        // terurai dilewati, tidak menolak file.
        var ltSpan: Pair<Int, Int>? = null
        var ltValue = 0L
        var mpSpan: Pair<Int, Int>? = null
        var mpValue = 0L
        // Daftar lengkap record f101 (v1.38.0) untuk
        // editor token generik — dikumpulkan dalam loop
        // yang sama dengan ekstraksi khusus di bawah.
        val namedCounters = ArrayList<NamedCounter>()
        for (field in wFields) {
            if (field.num != 101) continue
            // Record f101 adalah grup proto2 di save asli
            // (scanContainerFields menangani grup + LEN).
            val rf = scanContainerFields(wMsg, field) ?: continue
            val idF = rf.firstOrNull { it.num == 4 && it.wt == 2 } ?: continue
            val balF = rf.firstOrNull { it.num == 2 && it.wt == 0 } ?: continue
            val recId = try {
                String(wMsg, idF.vStart, idF.vEnd - idF.vStart, Charsets.UTF_8)
            } catch (e: Exception) {
                continue
            }
            val bal = readVarint(wMsg, balF.vStart)?.first ?: continue
            val span = balF.vStart to balF.vEnd
            val capF = rf.firstOrNull { it.num == 3 && it.wt == 0 }
            val cap = capF?.let { readVarint(wMsg, it.vStart)?.first } ?: 0L
            namedCounters.add(NamedCounter(recId, span, bal, cap))
            when {
                recId == "LightTokens" -> if (ltSpan == null) {
                    ltSpan = span
                    ltValue = bal
                }
                recId == "GoldenTicket" -> {
                    // Bukan penghitung f101 — Tiket Emas adalah item f11 + cermin f93.
                }
                mpSpan == null -> {
                    mpSpan = span
                    mpValue = bal
                }
            }
        }

        // Bentuk bangunan khusus (v1.37.0): pindai entitas
        // grup kota doc13 f10/f12 — hash f4 entitas Gudang
        // Material & Menara Vu pertama yang ditemukan
        // (untuk keadaan terkunci tombol). Struktur yang
        // tidak bersih = tidak ada temuan, bukan menolak.
        var matHash: Long? = null
        var vuHash: Long? = null
        var futureHash: Long? = null
        val cityGroupField = cFieldList.firstOrNull { it.num == 10 && it.wt == 2 }
        if (cityGroupField != null) {
            val groupContent = cMsg.copyOfRange(cityGroupField.vStart, cityGroupField.vEnd)
            val groupChildren = scanTop(groupContent)
            if (groupChildren != null) {
                val matSet = materialStorageHashes()
                val vuSet = vuTowerHashes()
                val futureSet = futureStorageHashes()
                for (e in groupChildren) {
                    if (e.num != 12) continue
                    // Entitas adalah grup proto2 di save asli.
                    val ef = scanContainerFields(groupContent, e) ?: continue
                    val f4 = ef.firstOrNull { it.num == 4 && it.wt == 0 } ?: continue
                    val h = readVarint(groupContent, f4.vStart)?.first ?: continue
                    if (matHash == null && h in matSet) matHash = h
                    if (vuHash == null && h in vuSet) vuHash = h
                    if (futureHash == null && h in futureSet) futureHash = h
                    if (matHash != null && vuHash != null && futureHash != null) break
                }
            }
        }

        // Nama kota (v1.38.0): string f58 di dokumen
        // tipe 15 pertama yang memuatnya (di save asli
        // user 'Palembang', cocok dengan layar game).
        // Tidak ditemukan -> entri tidak dibuat.
        var cnDocIndex = -1
        var cnSpan: Pair<Int, Int>? = null
        var cnValue = ""
        for ((idx, pair) in docs.withIndex()) {
            if (pair.first != 15) continue
            val f = scanTop(pair.second) ?: continue
            val f58 = f.firstOrNull { it.num == 58 && it.wt == 2 } ?: continue
            cnDocIndex = idx
            cnSpan = f58.encStart to f58.vEnd
            cnValue = try {
                String(pair.second, f58.vStart, f58.vEnd - f58.vStart, Charsets.UTF_8)
            } catch (e: Exception) {
                ""
            }
            break
        }

        // Bio pemain (v1.38.0): string f39 di pesan kota
        // (di save asli 'hozinking.my.id'; field
        // hadir tapi kosong di save lamanya). Tidak
        // hadir -> entri tidak dibuat.
        val bioField = cFields[39]
        val bioSpan = if (bioField != null && bioField.wt == 2) {
            bioField.encStart to bioField.vEnd
        } else {
            null
        }
        val bioValue = if (bioField != null && bioField.wt == 2) {
            try {
                String(cMsg, bioField.vStart, bioField.vEnd - bioField.vStart, Charsets.UTF_8)
            } catch (e: Exception) {
                ""
            }
        } else {
            ""
        }

        // Area ekspansi terbuka (v1.35.0): grup f11 di
        // dalam grup kota f10 pesan doc13 (lihat
        //  — universe terbukti 1..132).
        // Grup yang tidak ditemukan/tidak bersih tidak
        // menolak file: hasAreaGroup=false dan fitur
        // buka-area dinonaktifkan untuk file itu.
        val areaNav = findAreaGroup(cMsg)

        // Segmen jalan yang bisa dinaikkan ke Road7
        // (v1.40.0): hitung keluarga Road1..Road6 di isi
        // grup kota f10 + isi dokumen region f40 (bila
        // ada) memakai fungsi tulis yang sama dengan
        // build (upgradeRoadsInGroupContent) — angka ini
        // hanya untuk label/dialog tombol Semua Jalan
        // Maksimal; struktur tak bersih = 0.
        var roadUpgradeableCount = 0
        if (cityGroupField != null) {
            val gc = cMsg.copyOfRange(cityGroupField.vStart, cityGroupField.vEnd)
            roadUpgradeableCount += upgradeRoadsInGroupContent(gc).second
            val rgField = cFieldList.firstOrNull { it.num == 40 && it.wt == 2 }
            if (rgField != null) {
                val rc = cMsg.copyOfRange(rgField.vStart, rgField.vEnd)
                roadUpgradeableCount += upgradeRoadsInGroupContent(rc).second
            }
        }

        // Kandidat region: statistik di doc13.f38[0] —
        // {f1 kebahagiaan, f2 populasi, f3 kapasitas}.
        // Kumpulkan field yang hadir sebagai varint; f38
        // yang hilang atau tidak terurai hanya berarti
        // tidak ada kandidat dari sana.
        val cityMirrors = ArrayList<MirrorSpan>()
        val regionField = cFieldList.firstOrNull { it.num == 38 && it.wt == 2 }
        if (regionField != null) {
            val regionContent = cMsg.copyOfRange(regionField.vStart, regionField.vEnd)
            val regionFields = scanTop(regionContent)
            if (regionFields != null) {
                val regionKinds = mapOf(
                    1 to STAT_HAPPINESS, 2 to STAT_POPULATION, 3 to STAT_CAPACITY,
                )
                val seenRegion = HashSet<Int>()
                for (field in regionFields) {
                    val kind = regionKinds[field.num] ?: continue
                    if (field.num in seenRegion) continue
                    if (field.wt != 0) continue
                    val value = varintValue(regionContent, field) ?: continue
                    seenRegion.add(field.num)
                    cityMirrors.add(
                        MirrorSpan(
                            (regionField.vStart + field.vStart) to
                                (regionField.vStart + field.vEnd),
                            value, kind,
                        )
                    )
                }
            }
        }

        // Kandidat tracker: Population1..6 di doc12.f9 —
        // nilai statistiknya di f3 tiap tracker. SEMUA
        // tracker bernama itu dikumpulkan apa pun nilainya
        // (termasuk angka tier/milestone 11264/46903/88213
        // dan 999999 di save user); build yang menyaring
        // mana yang ditulis ulang. Tracker yang sub-pesannya
        // tidak terurai dilewati, bukan menolak file.
        val walletMirrors = ArrayList<MirrorSpan>()
        for (field in wFields) {
            if (field.num != 9 || field.wt != 2) continue
            val content = wMsg.copyOfRange(field.vStart, field.vEnd)
            val tf = scanTop(content) ?: continue
            val tByNum = HashMap<Int, Field>()
            for (tfField in tf) if (tfField.num !in tByNum) tByNum[tfField.num] = tfField
            val nameF = tByNum[1] ?: continue
            if (nameF.wt != 2) continue
            val tName = try {
                String(content, nameF.vStart, nameF.vEnd - nameF.vStart, Charsets.UTF_8)
            } catch (e: Exception) {
                continue
            }
            if (tName !in POPULATION_TRACKERS) continue
            val valueF = tByNum[3] ?: continue
            if (valueF.wt != 0) continue
            val tValue = varintValue(content, valueF) ?: continue
            walletMirrors.add(
                MirrorSpan(
                    (field.vStart + valueF.vStart) to (field.vStart + valueF.vEnd),
                    tValue, STAT_POPULATION,
                )
            )
        }

        // Kandidat dokumen tipe 15 (profil LiveOps): f28
        // Simoleons, f27 SimCash, f25 populasi, f70
        // kebahagiaan, f9 level. Kumpulkan dari SETIAP
        // dokumen tipe 15, field mana pun yang hadir
        // sebagai varint — tanpa syarat jumlah dokumen,
        // kelengkapan field, atau kesamaan nilai.
        val mirrorKinds15 = mapOf(
            9 to STAT_LEVEL, 25 to STAT_POPULATION, 27 to STAT_SIMCASH,
            28 to STAT_SIMOLEONS, 70 to STAT_HAPPINESS,
            // v1.37.0: cermin Kunci Platinum (f48) + Poin Vu (f29).
            48 to STAT_PLATINUM, 29 to STAT_VU_POINTS,
        )
        val mirrorDocMirrors = HashMap<Int, List<MirrorSpan>>()
        // Kandidat cermin Tiket Emas (doc15 f93) — peta
        // terpisah karena nilai utamanya di inventaris.
        val ticketMirrors = HashMap<Int, List<MirrorSpan>>()
        for ((idx, pair) in docs.withIndex()) {
            if (pair.first != 15) continue
            val msg = pair.second
            val f = scanTop(msg) ?: continue
            val list = ArrayList<MirrorSpan>()
            val seen15 = HashSet<Int>()
            for (field in f) {
                val kind = mirrorKinds15[field.num] ?: continue
                if (field.num in seen15) continue
                if (field.wt != 0) continue
                val value = varintValue(msg, field) ?: continue
                seen15.add(field.num)
                list.add(MirrorSpan(field.vStart to field.vEnd, value, kind))
            }
            if (list.isNotEmpty()) mirrorDocMirrors[idx] = list
            val tList = ArrayList<MirrorSpan>()
            for (field in f) {
                if (field.num != 93 || field.wt != 0) continue
                val value = varintValue(msg, field) ?: continue
                tList.add(MirrorSpan(field.vStart to field.vEnd, value, STAT_GOLDEN_TICKET))
            }
            if (tList.isNotEmpty()) ticketMirrors[idx] = tList
        }

        return Doc(
            payload = payload,
            outerTrailer = outerTrailer,
            docsStart = afterId,
            playerId = playerId,
            docs = docs,
            walletDocIndex = walletIdx,
            simoleonsSpan = wSpans[0],
            simCashSpan = wSpans[1],
            goldenKeysSpan = wSpans[2],
            inventory = wInv,
            inventorySpan = wInvSpan,
            cityDocIndex = cityIdx,
            nameSpan = nameField.encStart to nameField.vEnd,
            xpSpan = varSpan(3),
            levelSpan = varSpan(4),
            happinessSpan = varSpan(12),
            populationSpan = varSpan(13),
            capacitySpan = varSpan(14),
            cityStorageSpan = csSpan,
            materialStorageSpan = msSpan,
            cityStorage = csValue,
            materialStorage = msValue,
            platinumSpan = ptSpan,
            platinum = ptValue,
            vuPointsSpan = vuSpan,
            vuPoints = vuValue,
            lightTokensSpan = ltSpan,
            lightTokens = ltValue,
            mayorPassSpan = mpSpan,
            mayorPassPoints = mpValue,
            namedCounters = namedCounters,
            neoSimoleonsSpan = neoSpan,
            neoSimoleons = neoValue,
            cityNameDocIndex = cnDocIndex,
            cityNameSpan = cnSpan,
            cityName = cnValue,
            bioSpan = bioSpan,
            bio = bioValue,
            futureStorageHash = futureHash,
            ticketMirrors = ticketMirrors,
            materialTierHash = matHash,
            vuTowerHash = vuHash,
            openAreas = areaNav?.ids ?: emptyList(),
            hasAreaGroup = areaNav != null,
            walletMirrors = walletMirrors,
            cityMirrors = cityMirrors,
            mirrorDocMirrors = mirrorDocMirrors,
            simoleons = wVals[0],
            simCash = wVals[1],
            goldenKeys = wVals[2],
            playerName = playerName,
            xp = cityVar(3),
            level = cityVar(4),
            happiness = cityVar(12),
            population = cityVar(13),
            capacity = cityVar(14),
            comPoints = comPointsValue,
            comWalletSpan = com81Span,
            comCitySpan = com17Span,
            hasComCopies = hasComCopies,
            warPoints = warPointsValue,
            hasWarState = hasWarStateValue,
            warRank = warRankValue,
            warNextThreshold = warNextValue,
            warEnergy = warEnergyValue,
            warEnergyMax = warEnergyMaxValue,
            hasWarSession = hasWarSessionValue,
            hasVuPassRecords = hasVuRecordsValue,
            roadUpgradeable = roadUpgradeableCount,
        )
    }

    fun isSimCityFile(bytes: ByteArray): Boolean = parse(bytes) != null

    /** Nama tracker statistik populasi di doc12.f9. Semua
     * tracker bernama ini adalah kandidat cermin populasi;
     * mana yang benar-benar mencerminkan populasi diputuskan
     * dari nilainya saat parse di build — yang beda nilai
     * adalah catatan lain (tier/milestone) dan tidak
     * disentuh (v1.28.1). */
    private val POPULATION_TRACKERS = listOf(
        "Population1", "Population2", "Population3",
        "Population4", "Population5", "Population6",
    )

    /**
     * Hash ID inventaris: djb2 klasik (h = 5381; h = h*33 + b,
     * 32-bit) atas string id huruf kecil — skema yang sama
     * dipakai game untuk kunci peta f11 (dan sensus f25).
     * Terverifikasi: "metal" -> 267176888, "nails" -> 268207452.
     */
    fun djb2(id: String): Long {
        var h = 5381L
        for (b in id.lowercase().toByteArray(Charsets.US_ASCII)) {
            h = (h * 33 + (b.toInt() and 0xFF)) and 0xFFFFFFFFL
        }
        return h
    }

    /** ID string untuk hash inventaris yang dikenal; null bila belum teridentifikasi. */
    fun knownId(hash: Long): String? = KNOWN_IDS[hash]

    /**
     * Peta hash -> id string hasil audit data game v1.84.1
     * (626 id, hash terverifikasi cocok — tingkat A: hash ada
     * di save asli pada posisi id; tingkat B: definisi/
     * referensi item di data game; lihat
     * ITEM_CATALOG_AUDIT.md). Isi peta sama persis dengan
     * katalog pemilih SimCityItems (555 id awal + 59 id kelas
     * AMAN audit item langka + 12 item ekspansi/gudang/pantai/
     * gunung dari tabel resmi). Dipakai menamai entri
     * inventaris; hash di luar peta ini tampil sebagai angka.
     */
    private val KNOWN_IDS: Map<Long, String> = mapOf(
        552611L to "Landscape_WildWest_Rocks",
        12777566L to "Droppable_Parks",
        13285930L to "Droppable_Power",
        18650927L to "Big_City_Hall",
        19878764L to "Boardwalk_Waterpark",
        21080992L to "Droppable_Water",
        21495196L to "Monument_Arc_de_Triomphe",
        21994134L to "NSClassCard",
        26243455L to "Hammer",
        43959869L to "Wind_Power_Plant_L1",
        43959873L to "Wind_Power_Plant_L5",
        47626276L to "Mountain_Rushmore",
        49899925L to "AdBillboard",
        53972136L to "Monument_Tower_of_Pisa",
        58778652L to "BackToSchool_Uni_Park_Cafeteria",
        69272571L to "Monument_Statue_of_Liberty",
        71121177L to "APEX_Heliport",
        105664760L to "BuildingMaterialShop_L1",
        105664761L to "BuildingMaterialShop_L2",
        107556157L to "Landscape_Forest_Spruce_Forest_Small",
        107684920L to "MP_Bowling_Club",
        108385717L to "Backpack",
        112710515L to "Droppable_Health",
        130975190L to "Casino_Camp_LuckySpade",
        134836917L to "OmegaLabFactory",
        139346164L to "Water_Tower_L1",
        139346166L to "Water_Tower_L3",
        144394935L to "Textiles",
        153804537L to "Education_HQ",
        157244062L to "Mountain_Cafe",
        157576222L to "Mountain_Lift",
        157827808L to "Mountain_Sign",
        175875598L to "Sewage_Treatment_Plant_L1",
        182280403L to "Small_Sewage_Plant_L1",
        182280404L to "Small_Sewage_Plant_L2",
        182280407L to "Small_Sewage_Plant_L5",
        203311611L to "Luxury_Beach_Sailing_Club",
        206141169L to "Mountain_Vineyard",
        206800155L to "Scifi_Casino_Tower_L1",
        207097599L to "MP02_Museum",
        220272830L to "Mountain_Bobsled_Track",
        222012102L to "ExpansionTokenMountain",
        234829448L to "High_School_L1",
        254483049L to "Bolts",
        259065734L to "APEX_Balloon_Park",
        260292831L to "Glass",
        260508453L to "Grass",
        261606785L to "Hotel",
        265268177L to "Droppable_Beach01",
        265268178L to "Droppable_Beach02",
        265268179L to "Droppable_Beach03",
        267176888L to "Metal",
        268207452L to "Nails",
        270579361L to "Paint",
        271162441L to "DonutShop",
        274276185L to "Seeds",
        277077801L to "Sumo_Hall",
        279127706L to "wheel",
        287398143L to "Fusion_Power_Plant_L1",
        291034576L to "Boardwalk_Beach_Lifeguard_Tower",
        295398699L to "S5_3_Beach_Sailing_Boat_Pier",
        300574244L to "Beach_Theatre",
        314212659L to "U43_NYC_GW_Bridge",
        345830574L to "GreenFactory",
        350041419L to "Monument_Giralda",
        351941774L to "Planks",
        359437193L to "AirShip_Hanger",
        363479116L to "Monument_CinquantenaireArch",
        363909911L to "SportShop",
        366333194L to "Worship_Mosque",
        368520031L to "MassTransitHQ_UnderConstruction",
        381249066L to "Mountain_WildWest_Mine",
        388741896L to "Fire_Station_L1",
        388741903L to "Fire_Station_L8",
        393735239L to "Worship_Newage",
        414799494L to "SouthernPacificCard",
        421807020L to "Landscape_WildWest_ChariotCamp",
        424671600L to "Merchant_Shop_WIP1",
        428329242L to "Landscape_Bridge_European",
        438407953L to "Lion_Dance",
        443490604L to "U67_Monaco_Casino_L11",
        443490605L to "U67_Monaco_Casino_L12",
        443490606L to "U67_Monaco_Casino_L13",
        443490607L to "U67_Monaco_Casino_L14",
        443490608L to "U67_Monaco_Casino_L15",
        445208333L to "Residential_Base_Future",
        445479806L to "Landscape_CityWall_Medieval_Gate",
        446054541L to "Landscape_CityWall_Medieval_Wall",
        448264947L to "Residential_Base",
        464006328L to "Luxury_Beach_Boat_House",
        465115894L to "Shovel",
        471968558L to "RubberDuck",
        475491240L to "U59_Space_Moonscape_Big",
        482467976L to "FastWeddings",
        489221826L to "U58_SP_Stellar_Obs",
        492706918L to "Twine_Ball",
        501653713L to "AdBillboardSecond",
        505963531L to "MP_Italian_Restaurant",
        515263002L to "U65_CH_Dusable_Bridge",
        518609087L to "Landscape_Stonehenge",
        519360860L to "Oasis_Casino_L1",
        527492590L to "LondonImports1",
        527492592L to "LondonImports3",
        528807486L to "Dumpling_Market_Street",
        537112411L to "MP02_Villa",
        539569644L to "Recycle_Center",
        543978041L to "Droppable_Sewage",
        562571616L to "Residential_Base_Florence",
        582544155L to "Mountain_Petra_Ruins",
        583140736L to "Small_Fire_Station_L1",
        583140740L to "Small_Fire_Station_L5",
        584360812L to "DopplerTower",
        594285442L to "Large_Fire_Station_L10",
        595884598L to "Landscape_CityWall_Chinese_Gate",
        596459333L to "Landscape_CityWall_Chinese_Wall",
        601625106L to "U58_SP_Sat_C_Center",
        607141114L to "Sport_Mountain_Biking",
        610955598L to "BackToSchool_Uni_Park_Football_Field",
        612373322L to "ConstructionMaterialsFactory",
        619296954L to "Park_Plaza_1",
        619296955L to "Park_Plaza_2",
        619296956L to "Park_Plaza_3",
        626176382L to "Landscape_CityWall_Medieval_Tower_Square",
        628204727L to "Worship_Temple",
        631816472L to "Tourism_Center",
        667465812L to "Ship_Terminal",
        670564972L to "MP_Record_Store",
        680556997L to "Airport_WIP0",
        680556999L to "Airport_WIP2",
        690586532L to "Movies_Cinema",
        693251512L to "MassProductionFactory",
        704761493L to "Landscape_Big_Riverside_Restaurant",
        712780976L to "Modern_Art",
        734824390L to "Airport",
        734850349L to "NanotechFactory",
        736168197L to "Token_Turtle",
        745632329L to "Droppable_Mountain01",
        745632330L to "Droppable_Mountain02",
        745632331L to "Droppable_Mountain03",
        748950963L to "ConductorHat",
        751144117L to "Small_Wind_Power_Plant_L1",
        751144119L to "Small_Wind_Power_Plant_L3",
        761715179L to "Monument_Future_OmegaTower",
        764118735L to "Boardwalk_Beach_Volleyball_Court",
        813308529L to "Boardwalk_Statue",
        824472135L to "Mountain_Stone_Face_Waterfall",
        831775094L to "Arctic_Hotel",
        836909204L to "Snow_Globe",
        839756894L to "Hockey_Stadium",
        850245029L to "Hospital_L1",
        886231854L to "mimicshop",
        891389804L to "Monument_Sydney_Opera_House",
        894179683L to "Plumbob_Park",
        896635826L to "Organic_Food_Market",
        902374528L to "Competition_Tower",
        914769152L to "Mountain_Tower",
        916458293L to "Landscape_Highline_European",
        924802029L to "Elegant_Casino_Tower_L1",
        925375395L to "Maxis_Manor",
        945525020L to "Royal_Garden",
        953030492L to "CrudeOil",
        960415804L to "BuildingMaterialShop",
        967331231L to "Landscape_Bridge_University_HalfCovered",
        973779621L to "MP02_Waterfall",
        982418464L to "Glacier_Climbing",
        1010574017L to "Beach_Delta",
        1028570315L to "Hero_HQ",
        1029914302L to "Beach_Torii",
        1047022577L to "S5_1_Beach_Paradise_Island",
        1051839001L to "U42LTE_Juice_Farm",
        1057886574L to "Shuttle_Bus_Depot_L1",
        1080258539L to "Scifi_Casino_L1",
        1085959474L to "MP_Post_Office",
        1092421520L to "Landscape_Camp",
        1092744876L to "Landscape_Lake",
        1095995974L to "AdTechFactory",
        1100779520L to "U54_5_Vanity_Platinum_Skyscraper",
        1106695477L to "Boardwalk_Hotel_Resort",
        1144653927L to "MP02_Fountain",
        1148880551L to "NeoSim_Bank_L1",
        1148880552L to "NeoSim_Bank_L2",
        1149140292L to "Nursery_School",
        1155556851L to "Clinic_L1",
        1155556858L to "Clinic_L8",
        1156002580L to "Ship_Terminal_WIP1",
        1163495494L to "Monument_Empire_State_Building",
        1167198283L to "Harbor_Marketplace",
        1180238012L to "Nuclear_Power_Plant_L8",
        1194588220L to "Future_Casino",
        1200548980L to "snowboard",
        1206566498L to "Droppable_Government",
        1211627510L to "U63_Trains_Iron_Bridge",
        1248926735L to "Movies_Outdoor_Theater",
        1250769522L to "Hoverboard_Rental_L1",
        1250769523L to "Hoverboard_Rental_L2",
        1250769524L to "Hoverboard_Rental_L3",
        1250769525L to "Hoverboard_Rental_L4",
        1250769526L to "Hoverboard_Rental_L5",
        1250769527L to "Hoverboard_Rental_L6",
        1250769528L to "Hoverboard_Rental_L7",
        1250769529L to "Hoverboard_Rental_L8",
        1250769530L to "Hoverboard_Rental_L9",
        1290873382L to "Windsor_Castle",
        1306928805L to "Movies_Awards_Theater",
        1321420829L to "SpringAwakening_WaterMill",
        1333485593L to "Balloon_Park",
        1334269703L to "Boardwalk_Beach_Relaxing",
        1336721299L to "Residential_L2_Asia",
        1349768007L to "Isle_Of_Wight_The_Needles",
        1349962107L to "NFL_Stadium",
        1350015626L to "MP_Seaplane_Dock",
        1357885702L to "Small_Organic_Food_Stall",
        1364033785L to "Giant_Sandcastle",
        1365487904L to "Longship_Museum_L1",
        1365487905L to "Longship_Museum_L2",
        1365487906L to "Longship_Museum_L3",
        1365487907L to "Longship_Museum_L4",
        1365487908L to "Longship_Museum_L5",
        1365487909L to "Longship_Museum_L6",
        1365487910L to "Longship_Museum_L7",
        1365487911L to "Longship_Museum_L8",
        1370992939L to "Landscape_Bridge_Cobblestone",
        1373299444L to "Pier_Shopping_Area",
        1375210733L to "SuperChiefCard",
        1375856692L to "Residential_L3_Asia",
        1391679201L to "dozerblade",
        1411074401L to "Expo_Center",
        1414008796L to "Oslo_OperaHouse",
        1414044702L to "Golf_Course_02",
        1416055094L to "Library_L1",
        1421954182L to "U41_Japan_FoodAlley",
        1423125682L to "War_Delivery",
        1430745728L to "Robopet",
        1432494525L to "U83_Festival_Amsterdam_Canal",
        1444038310L to "DoorsShop",
        1447364585L to "U63_Brutalist_Torres_Blancas_L1",
        1447364586L to "U63_Brutalist_Torres_Blancas_L2",
        1447364587L to "U63_Brutalist_Torres_Blancas_L3",
        1447364588L to "U63_Brutalist_Torres_Blancas_L4",
        1447364589L to "U63_Brutalist_Torres_Blancas_L5",
        1447364590L to "U63_Brutalist_Torres_Blancas_L6",
        1467693470L to "Sport_Paragliding",
        1500570218L to "MP_Roller_Skating_Lounge",
        1502294909L to "Landscape_Lake_Big",
        1502934459L to "Lagoon_Retreat",
        1505075029L to "Small_Gas_Refill",
        1505705718L to "E5SeriesShinkansenCard",
        1508927486L to "Sewage_Treatment_Plant_L10",
        1521944178L to "Nazca_Bird",
        1522778645L to "Residential_L1",
        1522778646L to "Residential_L2",
        1522778647L to "Residential_L3",
        1522778648L to "Residential_L4",
        1522778649L to "Residential_L5",
        1522778650L to "Residential_L6",
        1532060468L to "Seashore_Sauna_Resort",
        1534432269L to "Overalls",
        1553334434L to "ReusableBag",
        1560176023L to "Binoculars",
        1566999288L to "U65_WOD_Eco_ACult_L1",
        1566999289L to "U65_WOD_Eco_ACult_L2",
        1566999290L to "U65_WOD_Eco_ACult_L3",
        1566999291L to "U65_WOD_Eco_ACult_L4",
        1566999292L to "U65_WOD_Eco_ACult_L5",
        1566999293L to "U65_WOD_Eco_ACult_L6",
        1570439054L to "Chemicals",
        1575951748L to "Water_Pumping_Station_L1",
        1575951752L to "Water_Pumping_Station_L5",
        1576358688L to "Residential_Base_Greek",
        1579400415L to "Maxis_HQ",
        1581365320L to "Residential_Base_Kyoto",
        1581693834L to "Residential_Base_Latin",
        1588189061L to "Landscape_Forest_Spruce_Forest",
        1598945637L to "Mahjong_Hall_L1",
        1598945638L to "Mahjong_Hall_L2",
        1598945639L to "Mahjong_Hall_L3",
        1598945640L to "Mahjong_Hall_L4",
        1598945641L to "Mahjong_Hall_L5",
        1598945644L to "Mahjong_Hall_L8",
        1605630109L to "Landscape_Bridge_University",
        1612699702L to "Sport_Beach_Volleyball_Stadium_L1",
        1612699703L to "Sport_Beach_Volleyball_Stadium_L2",
        1612699704L to "Sport_Beach_Volleyball_Stadium_L3",
        1618544967L to "VintageLantern",
        1647433881L to "Residential_Base_Medieval",
        1660604759L to "U59_Space_Moonscape",
        1685276410L to "Luxury_Beach_Guest_House",
        1696366774L to "S5_4_Beach_Royal_Resort",
        1722686144L to "Competition_Tower_WIP1",
        1730432937L to "S5_6_Beach_Luxury_Cruise_Ship",
        1736540863L to "U54_5_Vanity_Key_Skyscraper",
        1743673030L to "Clan_House",
        1743863887L to "U63_Easter_Carrot_House_L1",
        1743863888L to "U63_Easter_Carrot_House_L2",
        1743863889L to "U63_Easter_Carrot_House_L3",
        1743863891L to "U63_Easter_Carrot_House_L5",
        1743863892L to "U63_Easter_Carrot_House_L6",
        1768742839L to "Token_Factory_12x",
        1785034572L to "Trade_Depot_L1",
        1785034573L to "Trade_Depot_L2",
        1799705683L to "Boardwalk_Pirate_Ship",
        1807545838L to "SugarSpices",
        1808158748L to "Landscape_Small_Riverside_Restaurant",
        1813887575L to "Token_Cheetah",
        1829835246L to "Great_Stadium",
        1831855182L to "Landscape_CityWall_Medieval_Tower",
        1840115986L to "Large_Fire_Station_L1",
        1845899276L to "Mountain_Waterfall_Castle",
        1853415023L to "Mountain_Observatory",
        1855633078L to "Lantern_Festival",
        1875680775L to "SpringAwakening_Sheepfarm",
        1876019625L to "Sport_Canoe_Slalom",
        1883643952L to "Luxury_Tourism_Center",
        1889305514L to "Schonbrunn_Palace",
        1893805226L to "Luxury_Beach_Guardian_of_Sailors",
        1903148850L to "Landscape_Bridge_Cable",
        1903354601L to "T_Railway_HQ",
        1917814244L to "Landscape_Bridge_Omega",
        1920513178L to "Residential_L4_Nouveau",
        1921710018L to "GoldenTicket",
        1922809432L to "Landscape_Bridge_Steel",
        1923087953L to "Secret_Research_Lab_L10",
        1925954004L to "ExpansionTokenCity",
        1927353974L to "U83_Festival_Hoi_An_Waterfront_L1",
        1936070297L to "MP_Bookstore",
        1940876015L to "Holoprojector",
        1941374121L to "Seaside_Soiree",
        1950092739L to "Green_SnowLeopard",
        1962202416L to "Boardwalk_Luxury_Boat_Marina",
        1964866773L to "War_Submarine_WIP2",
        1987396064L to "Vu_Tower",
        2013586058L to "Valentine2018_BeachWedding",
        2014870693L to "Residential_L4_Christmas",
        2019791904L to "Vu_Tower_WIP1",
        2026792156L to "Boardwalk_Rollercoaster",
        2030134544L to "Hidden_Lagoon",
        2030607321L to "FarmersMarket",
        2039678676L to "Torii_Shrine",
        2040088750L to "Contest_UltimateReward",
        2057715442L to "Soccer_Star_Statue",
        2061628404L to "MP_Trailer_Camp",
        2087261488L to "Merchant_Shop",
        2090104941L to "bars",
        2090156119L to "Corn",
        2090257423L to "Fish",
        2090479054L to "lock",
        2090724376L to "Silk",
        2090874750L to "Wood",
        2135864390L to "Street_Food_Market",
        2148657221L to "Material_Storage_L1A",
        2153546792L to "MP_Barber_Shop",
        2159532466L to "AsianImports3",
        2168669799L to "U43_AO_Rotating_Tower",
        2180368167L to "exhaust",
        2185850243L to "Heating_Plant",
        2190878524L to "Hilltop_Hotel",
        2193029753L to "Landscape_ForestAspen",
        2197177160L to "OilPlant",
        2205000649L to "Monument_Maxis_Man_Statue",
        2225642268L to "Dutch_Windmill",
        2230600740L to "Ferris_Wheel",
        2256886282L to "Luxury_Beach_Beach_Home",
        2269313142L to "Mountain_Cottage_01",
        2269313143L to "Mountain_Cottage_02",
        2269313144L to "Mountain_Cottage_03",
        2277669732L to "Material_Storage_L1",
        2277669735L to "Material_Storage_L4",
        2277669737L to "Material_Storage_L6",
        2277917915L to "MP_Telephone_Company",
        2289096178L to "Cursed_Swamp",
        2312824723L to "APEX_Bus_Depot_L1",
        2319531031L to "Boardwalk_Lighthouse",
        2321242883L to "MP_Car_Dealer",
        2323988583L to "Vegetables",
        2330638266L to "MotorOil",
        2335883881L to "Landscape_CityWall_Eastern_Gate",
        2336458616L to "Landscape_CityWall_Eastern_Wall",
        2353345730L to "Sea_Lions",
        2360994324L to "War_Submarine",
        2362601308L to "MP_Flower_Store",
        2370509916L to "Green_GorillaHabitat",
        2373276688L to "Gnome_Statue",
        2377802501L to "Gambling_House_L1",
        2382752564L to "Mountain_Climbing_Camp",
        2394519589L to "Park_Football",
        2403884552L to "Beach_Lighthouse_of_SimCity",
        2404368262L to "Street_Food_Joint",
        2418086928L to "Chinese_Theatre_Show",
        2425877687L to "Luxury_Beach_Breakwater",
        2426199622L to "Monument_CologneCathedral",
        2428789677L to "Landscape_WildWest_Prairie",
        2443086839L to "U58_SP_High_G_Cent",
        2460673348L to "Residential_L3_Greek",
        2469508317L to "Monument_Big_Ben",
        2472909329L to "SpringAwakening_OldFarm",
        2492094394L to "U53_Vanity_Golden_Skyscraper",
        2495582751L to "Burgers",
        2500246022L to "Landscape_CityWall_Chinese_Tower",
        2503599875L to "Park_Formal_1",
        2503599876L to "Park_Formal_2",
        2503599877L to "Park_Formal_3",
        2530526088L to "U73_CostaR_Coffee_Farm_L11",
        2530526089L to "U73_CostaR_Coffee_Farm_L12",
        2535471731L to "Future_Academy",
        2556490198L to "Green_PandaHabitat",
        2560667502L to "Mountain_Train_Station",
        2565413161L to "Truck_Terminal",
        2587742462L to "Monument_TokyoTower",
        2589412668L to "U71_Christmas_Airport_L11",
        2589412669L to "U71_Christmas_Airport_L12",
        2601155477L to "Mountain_Skywalk",
        2609856018L to "Fish_Market",
        2611822813L to "Boardwalk_Beach_Beach_Surfing",
        2616189533L to "U57_5_Saltwater_Treatment_Plant_L1",
        2616897317L to "MP_Jazz_Club",
        2622863190L to "Park_Fountain",
        2624011774L to "Gambling_HQ",
        2638346726L to "lifesaver",
        2642079796L to "Landscape_Crop_Circle",
        2683786015L to "Landscape_WildWest_AbandonedStation",
        2691894755L to "FurnitureShop",
        2698597635L to "snorkel",
        2704190386L to "Monument_Eiffel_Tower",
        2705528251L to "Efficient_Fire_Station_L8",
        2707030879L to "SpringAwakening_DeerForest",
        2726346157L to "PizzaShop",
        2736257445L to "Transportation_HQ",
        2739725130L to "Tourist_Info",
        2746942732L to "Solar_Power_Plant_L1",
        2754410444L to "U58_SP_Space_HQ",
        2770706056L to "Sport_Volleyball_Stadium",
        2790395760L to "S5_5_Beach_Luxury_Mall",
        2790959630L to "U43_AO_Vertical_Farm",
        2797788642L to "MP_Motel",
        2814171383L to "RecycledFabric",
        2823987747L to "ClothingMall",
        2826612271L to "Island_Party",
        2834343899L to "Entertainment_HQ",
        2834846382L to "Landscape_CityWall_Medieval_Gate_Square",
        2835380769L to "Culture_HQ",
        2839167304L to "OutsideCity_DummyStation",
        2842282418L to "APEX_AirShip_Hangar",
        2845338009L to "Beach_Waterfall",
        2846288494L to "SimNightClub",
        2852293306L to "Dragon_Dance",
        2874026929L to "Baseball_Stadium",
        2877562223L to "Luxury_Beach_Luxury_Yacht_Pier",
        2879935399L to "Garbage_Incinerator_L1",
        2893774466L to "Family_Sled_Track",
        2897951038L to "Police_Station_L1",
        2897951045L to "Police_Station_L8",
        2898084479L to "Fishery",
        2906479848L to "Sport_Rowing_Stadium",
        2908991178L to "Pickaxe",
        2914370883L to "MP_Milkshake_Lounge",
        2915552895L to "Parliament_Park",
        2917674849L to "Sleek_Casino_Tower_L1",
        2925078336L to "Minerals",
        2926240931L to "Landscape_Bridge_Covered",
        2941006575L to "T_Small_Train_Station",
        2941539809L to "War_Delivery_WIP",
        2944822487L to "MassTransitHQ",
        2946587816L to "Monument_Himeji_Castle",
        2950780801L to "HighTechFactory",
        2957863869L to "Snowboard_Cross",
        2991466520L to "Nazca_Llama",
        2997635818L to "Coal_Power_Plant_L1",
        3004188091L to "U53_Vanity_Emerald_Skyscraper",
        3024333205L to "Plastic",
        3027289190L to "Swimming_Stadium",
        3044873932L to "Park_Pool",
        3047060422L to "Token_Factory_2x",
        3047060488L to "Token_Factory_4x",
        3047857666L to "Plunger",
        3067198585L to "Droppable_Education",
        3071566191L to "Trade_Depot_L3A",
        3095324785L to "ManufacturingFactory",
        3107537389L to "Sport_BMX_Competition",
        3117493463L to "Green_WhaleTower",
        3118900978L to "BUREAUOFRESTAURATIONS",
        3124372769L to "Modern_Art_2",
        3127034910L to "Casino_Camp_LuckyDice",
        3129330061L to "Trade_HQ",
        3149822489L to "BritishRailClass43Card",
        3166438505L to "MP_Junkyard",
        3166966273L to "T_Large_Train_Station",
        3251952691L to "Bus_Depot_London",
        3272638823L to "Beach_Sports_Rental",
        3276674029L to "Sunglasses",
        3282264771L to "U58_SP_Ast_T_Center",
        3294280187L to "Small_Heating_Plant",
        3315177589L to "Residential_Base_Nouveau",
        3324095164L to "MP_Back_Alley_Basketball",
        3324566369L to "Gas_Station",
        3325042543L to "CHOCOLATEFACTORY",
        3332074339L to "U58_SP_Launch",
        3336406385L to "Park_Nature_1",
        3336406387L to "Park_Nature_3",
        3343503182L to "Plum_Blossom_Park",
        3359283967L to "Garbage_Dump_L1",
        3359283971L to "Garbage_Dump_L5",
        3389088168L to "Green_CoralReef",
        3396918868L to "Police_Precinct_L1",
        3400587478L to "MP06_Second_Hand_Shop",
        3425589006L to "ExpansionTokenBeach",
        3437444481L to "U47_Trains_Strasbourg_Station",
        3438504168L to "MP_Romantic_Mountain",
        3441747852L to "Monument_Globe_Theatre",
        3442603204L to "ParisImports2",
        3442603205L to "ParisImports3",
        3443455043L to "War_Submarine_WIP",
        3451588043L to "Boardwalk_Pier",
        3453739636L to "Mayors_Mansion",
        3457670978L to "Landscape_Big_Wheel_Riverboat",
        3481406436L to "Dino_Statue",
        3500994781L to "Landscape_CityWall_Medieval_Wall_Square",
        3506162230L to "Old_Palace_Park",
        3517630858L to "Casino_City_Sign",
        3520239885L to "Large_Heating_Plant",
        3534746944L to "Coconut",
        3546627867L to "compass",
        3553682807L to "Small_Garbage_Dump_L1",
        3553682811L to "Small_Garbage_Dump_L5",
        3577719629L to "Monster",
        3583864312L to "U58_SP_MC_Center",
        3598434877L to "MP_Bank",
        3604291001L to "ToolShop_L1",
        3608413146L to "woolcap",
        3629284257L to "Monument_Brandenburg_Gate",
        3636740140L to "Heliport",
        3662151706L to "Small_Street_Food_Stall",
        3667951653L to "FarmShop",
        3670652721L to "Landscape_ForestAspen_Small",
        3685093373L to "Landscape_FI_Birch_Small",
        3710779812L to "Landscape_Bridge_University_Covered",
        3721570589L to "SpringAwakening_RabbitMeadow",
        3735546155L to "Mountain_Castle",
        3737615478L to "MP_Motorcycle_Bar",
        3743728204L to "Tennis_Stadium",
        3752141317L to "Residential_L4_Greek",
        3754017288L to "Landscape_WildWest_Desert",
        3754156453L to "SpringAwakening_BearCave",
        3757147949L to "Residential_L4_Kyoto",
        3757476463L to "Residential_L4_Latin",
        3769139277L to "Landscape_Fancy_Riverboat",
        3774401731L to "Droppable_Fire",
        3777536768L to "Boardwalk_Aquarium",
        3779764622L to "shipwheel",
        3801252371L to "Movies_Drive_In_Theater",
        3809563617L to "Future_Hyperloop",
        3812428001L to "MireoPlusBCard",
        3819312813L to "Future_Park",
        3843034314L to "Nutcracker_Ballet_Hall",
        3879424592L to "Green_DolphingBoat",
        3889304606L to "City_Hall",
        3890645452L to "Landscape_Hot_Spring",
        3909073911L to "Pet_Park_L1",
        3909073912L to "Pet_Park_L2",
        3909073913L to "Pet_Park_L3",
        3909073914L to "Pet_Park_L4",
        3921146840L to "Deluxe_Organic_Food_Market",
        3929922341L to "Pebble_Cliffs",
        3931884964L to "Landscape_Lake_Small",
        3931938077L to "U53_Vanity_Abandoned_Skyscraper",
        3973502515L to "SpringAwakening_HorseFarm",
        3980458376L to "Landscape_Camp_Small",
        3984220814L to "RailToken",
        3984432235L to "Large_Gas_Station",
        3993664912L to "BackToSchool_Uni_Park_Plaza",
        3997830426L to "MeasuringTape",
        3999487046L to "Boardwalk_Merry_Go_Round",
        3999775401L to "U43_LTO_Alpha_Taxi",
        4012121163L to "U47_Railroads_Amsterdam_Central_Station",
        4016798591L to "AppliancesShop",
        4032826814L to "GG1Card",
        4042414317L to "Sport_Soccer_Stadium_L1",
        4042414318L to "Sport_Soccer_Stadium_L2",
        4042414319L to "Sport_Soccer_Stadium_L3",
        4048612181L to "S5_2_Beach_Luxury_Beach_Hotel",
        4056100601L to "Entertainment_Boardwalk",
        4058996145L to "Sleek_Casino_L1",
        4085647513L to "Landscape_CityWall_Eastern_Tower",
        4106404611L to "Bricks",
        4106454051L to "CoconutGrove",
        4107789469L to "ToolShop",
        4110393945L to "ControlNet_ControlNetTower_Small_L1",
        4117126624L to "MP_Laundry",
        4120269776L to "BackToSchool_Uni_Park_Rowing_Venue",
        4125525486L to "camera",
        4130269057L to "Cement",
        4133400063L to "Chairs",
        4136166264L to "MP_Petrol_Station",
        4141877485L to "Coffee",
        4144890294L to "Small_Police_Station_L1",
        4144890298L to "Small_Police_Station_L5",
        4157419222L to "Sea_Fireflies",
        4163453931L to "Monument_Washington_Monument",
        4172704706L to "Residential_L1_Greek",
        4177295340L to "Token_Llama",
        4178039852L to "Residential_L1_Latin",
        4181317218L to "Donuts",
        4192908772L to "Drone_DroneDepot_Small_L1",
        4196845920L to "Community_College_L1",
        4201971450L to "MulberryGrove",
        4206125677L to "U69_Halloween_Ghost_Portal_L24",
        4206125678L to "U69_Halloween_Ghost_Portal_L25",
        4206125679L to "U69_Halloween_Ghost_Portal_L26",
        4220719421L to "Elegant_Casino_L1",
        4228789867L to "Small_Clinic_L1",
        4228789871L to "Small_Clinic_L5",
        4244033717L to "Mountain_Palace",
        4247496902L to "Clan_House_WIP1",
        4256046480L to "U69_Oktoberfest_Theresienwiese_Square_L11",
        4256046481L to "U69_Oktoberfest_Theresienwiese_Square_L12",
        4256046482L to "U69_Oktoberfest_Theresienwiese_Square_L13",
        4256046483L to "U69_Oktoberfest_Theresienwiese_Square_L14",
        4256046484L to "U69_Oktoberfest_Theresienwiese_Square_L15",
        4261717485L to "Worship_Church",
        4279587883L to "Grade_School_L1",
        4279703804L to "Monument_WillisTower",
        4282848859L to "Sewage_Plant_L1",
        4282848866L to "Sewage_Plant_L8",
        4289538800L to "Future_Storage_L1",
        4289538801L to "Future_Storage_L2",
        4291476384L to "Landscape_WildWest_Oasis",
        4292929069L to "Droppable_Crime",
    )

    /** Sambung pesan dengan mengganti rentang-rentang byte (harus terurut, tidak tumpang tindih). */
    internal fun splice(msg: ByteArray, replacements: List<Pair<Pair<Int, Int>, ByteArray>>): ByteArray {
        val sorted = replacements.sortedBy { it.first.first }
        val out = ByteArrayOutputStream()
        var pos = 0
        for ((span, bytes) in sorted) {
            require(span.first >= pos) { "Rentang tumpang tindih" }
            out.write(msg, pos, span.first - pos)
            out.write(bytes)
            pos = span.second
        }
        out.write(msg, pos, msg.size - pos)
        return out.toByteArray()
    }

    /**
     * Rakit ulang file.pb dari [doc] dengan nilai baru: tiga
     * varint dompet + run inventaris f11 (dokumen tipe 12),
     * field info kota (dokumen tipe 13), DAN salinan cermin
     * statistik dalam rakit yang sama. Sejak v1.28.1 cermin
     * disaring berdasarkan NILAI SAAT PARSE: untuk tiap
     * statistik, hanya span kandidat yang nilainya sama
     * dengan nilai utama lama (doc.*) yang ditulis ulang
     * dengan nilai baru; kandidat yang nilainya beda
     * dibiarkan utuh (catatan tier/milestone dsb. milik
     * game), dan bila tidak ada satu pun kandidat yang
     * cocok, nilai tetap disimpan ke span utama saja —
     * build tidak pernah gagal gara-gara pola cermin.
     * Dokumen lain, header, dan ID pemain dipertahankan.
     *
     * Trailer internal 20 byte TIDAK lagi disalin dari file
     * asli: sejak v1.27.0 ia dihitung ulang sebagai segel
     * HMAC-SHA1 atas payload rakitan (lihat SimCitySeal) —
     * [sealKey] wajib ada; null -> IllegalStateException
     * (fail-closed: file tidak pernah ditulis tanpa segel
     * baru). Tanpa edit, isi payload (selain segel yang
     * nilainya sama) byte-identik dengan aslinya.
     *
     * [cityExtraReplacements] (v1.32.0, editor tata letak
     * kota): replacement span tambahan di dalam pesan kota
     * yang disambung bersama span statistik di atas —
     * SimCityLayout mengisinya dengan grup kota f10 hasil
     * refresh (f1/f2/f3 entitas berpindah). Rentangnya
     * tidak tumpang tindih dengan span statistik mana pun
     * (bidang statistik adalah field top-level doc13 di
     * luar grup f10), dan splice menolak tumpang tindih
     * secara fail-closed bila asumsi itu dilanggar.
     *
     * Paket v1.35.0: [injectAllItems] men-set seluruh
     * katalog item (KNOWN_IDS, 626 — himpunan yang sama
     * persis dengan katalog pemilih SimCityItems) ke
     * tepat 999 di run inventaris hasil rakit;
     * [openAllAreas] mengganti grup area f11 di pesan
     * kota HASIL splice dengan himpunan lengkap 1..132
     * (grup dicari ulang struktural — lihat
     * spliceOpenAreas).
     *
     * Paket v1.37.0: [platinum] (doc12 f70 + cermin
     * doc15 f48) dan [vuPoints] (doc12 f26 + cermin
     * doc15 f29) ditulis seperti statistik bercermin
     * lain; Tiket Emas adalah nilai inventaris hash
     * [GOLDEN_TICKET_HASH] dengan cermin doc15 f93;
     * [lightTokens] + [mayorPassPoints] menulis f2
     * record penghitung bernama doc12 f101;
     * [cityStorageCapacity] menulis HANYA doc12 f22
     * (f225 terbukti turunan — tidak ditulis lagi);
     * [rareBuildings99] men-set daftar bangunan langka
     * ke tepat 99; [materialStorageMax] menaikkan tier
     * entitas Gudang Material ke L97; [vuTowerMax]
     * menaikkan Menara Vu ke L18 (+ konten f10.1, Poin
     * Vu dipaksa [VU_POINTS_MAX]) dan [vuItems999]
     * men-set 11 item Vu ke tepat 999;
     * [warCardsMax] men-set lima kartu perang bernama
     * doc12 f96.5 ke 5; [mayorPassOpen] memaksa poin
     * pas [MAYOR_PASS_POINTS_OPEN] + kandidat premium
     * doc12 f137.f7 = 2.
     *
     * Paket v1.38.0: [neoSimoleons] menulis doc12 f76
     * (tanpa cermin); [cityName] menulis string doc15
     * f58 dan [bio] string doc13 f39 (pola nama pemain);
     * [counterEdits] menulis record f101 generik per id
     * (record Token Cahaya + Pas Wali Kota dilewati —
     * jalurnya sendiri); [omegaItems999] men-set 10
     * item Omega ke tepat 999; [omegaStorageMax]
     * menaikkan tier entitas Future_Storage ke L47
     * (kapasitas turunan 245; doc12 f77 TIDAK ditulis).
     * [playerId] (item 9) menulis ulang ID pemain
     * secara konsisten di SEMUA posisi strukturalnya:
     * varint framing sesudah header 8 byte + tulis
     * ulang rekursif [rewritePlayerId] di pesan final
     * tiap dokumen (panjang LEN leluhur dihitung
     * ulang); nilai sama dengan parse = byte-identik
     * (jalur lama).
     *
     * Paket v1.40.0: [comPoints] menulis KETIGA salinan
     * skor Kontes Wali Kota sekaligus (doc12 f69.3
     * struktural + doc12 f81 + doc13 f17 span datar);
     * [warPoints] menulis doc12 f96.46 SAJA (peringkat
     * f45 + ambang f47 dipelihara game); [warEnergyFull]
     * menyamakan energi sesi perang f96.49.7 ke
     * maksimumnya f49.8; [vuPassMax] menetapkan f3
     * semua record kerusakan monster f96.52 ke 9999
     * (percobaan INDIKASI Pas Vu — premium Pas Vu
     * tidak punya kandidat lokal dan TIDAK dibuat);
     * [allRoadsMax] menaikkan semua segmen jalan biasa
     * (Road1..Road6) di grup kota f10 + region f40 ke
     * Road7 (keluarga tol/pintu masuk tidak diubah).
     *
     * Paket v1.52.0: [fraudTagRewrite] (PERCOBAAN —
     * perintah Kas 2 Des 19:03 WIB) menulis ulang
     * daun tag segmentasi doc15 f33 "FraudUser" ->
     * "NonFraudUser" di pesan FINAL dokumen tipe 15
     * (struktural, paling akhir sesudah tulis ulang
     * ID akun; lihat spliceFraudTag). Tag itu cache
     * klasifikasi yang DIBERIKAN SERVER — edit ini
     * kosmetik lokal pada berkas dan kemungkinan
     * besar ditimpa server saat sinkron; BUKAN
     * penghapus flag. Fail-closed: daun FraudUser
     * harus tepat satu dan NonFraudUser nol di
     * seluruh dokumen tipe 15, selain itu simpan
     * ditolak.
     */
    fun build(
        doc: Doc,
        simoleons: Long,
        simCash: Long,
        goldenKeys: Long,
        playerName: String,
        xp: Long,
        level: Long,
        happiness: Long,
        population: Long,
        capacity: Long,
        inventory: List<Pair<Long, Long>>,
        sealKey: ByteArray?,
        cityExtraReplacements: List<Pair<Pair<Int, Int>, ByteArray>> = emptyList(),
        injectAllItems: Boolean = false,
        cityStorageCapacity: Long? = null,
        openAllAreas: Boolean = false,
        platinum: Long = doc.platinum,
        vuPoints: Long = doc.vuPoints,
        lightTokens: Long = doc.lightTokens,
        mayorPassPoints: Long = doc.mayorPassPoints,
        rareBuildings99: Boolean = false,
        materialStorageMax: Boolean = false,
        vuTowerMax: Boolean = false,
        vuItems999: Boolean = false,
        warCardsMax: Boolean = false,
        mayorPassOpen: Boolean = false,
        neoSimoleons: Long = doc.neoSimoleons,
        cityName: String = doc.cityName,
        bio: String = doc.bio,
        counterEdits: Map<String, Long> = emptyMap(),
        omegaItems999: Boolean = false,
        omegaStorageMax: Boolean = false,
        playerId: Long = doc.playerId,
        comPoints: Long = doc.comPoints,
        warPoints: Long = doc.warPoints,
        warEnergyFull: Boolean = false,
        vuPassMax: Boolean = false,
        allRoadsMax: Boolean = false,
        fraudTagRewrite: Boolean = false,
        lenientRanges: Boolean = false,
    ): ByteArray {
        require(simoleons >= 0) { "Simoleons tidak boleh negatif" }
        require(simCash >= 0) { "SimCash tidak boleh negatif" }
        require(goldenKeys >= 0) { "Field dompet ketiga tidak boleh negatif" }
        require(xp >= 0) { "XP tidak boleh negatif" }
        require(level >= 0) { "Level tidak boleh negatif" }
        require(happiness >= 0) { "Kebahagiaan tidak boleh negatif" }
        require(population >= 0) { "Populasi tidak boleh negatif" }
        require(capacity >= 0) { "Kapasitas tidak boleh negatif" }
        require(platinum >= 0) { "Kunci Platinum tidak boleh negatif" }
        require(vuPoints >= 0) { "Poin Vu tidak boleh negatif" }
        require(lightTokens >= 0) { "Token Cahaya tidak boleh negatif" }
        require(mayorPassPoints >= 0) { "Poin Pas Wali Kota tidak boleh negatif" }
        require(neoSimoleons >= 0) { "Neo Simoleons tidak boleh negatif" }
        // Batas panjang wajar entri teks v1.38.0 (game
        // menyaring teks profil saat sinkronisasi —
        // nilai di luar batas wajar ditolak di sini
        // supaya tidak tersimpan setengah-setengah).
        // push96 (edit manual bebas global): keempat
        // aturan ini adalah aturan NILAI (string JSON /
        // varint tetap bisa ditulis), jadi mode longgar
        // melewatinya sesudah pengguna menyetujui dialog
        // peringatan. Batas >= 0 di atas TETAP selalu
        // berlaku: penulis varint protobuf di sini tak
        // bertanda — negatif memang tidak terwakili
        // secara format (struktural, bukan nilai).
        if (!lenientRanges) {
            require(cityName.isNotEmpty()) { "Nama kota tidak boleh kosong" }
            require(cityName.length <= 40) { "Nama kota terlalu panjang (maks 40 karakter)" }
            require(bio.length <= 200) { "Bio terlalu panjang (maks 200 karakter)" }
            require(playerId > 0) { "ID akun SimCity harus lebih dari 0" }
        }
        for ((cid, cv) in counterEdits) {
            require(cv >= 0) { "Nilai penghitung $cid tidak boleh negatif" }
        }
        require(comPoints >= 0) { "Poin Kontes Wali Kota tidak boleh negatif" }
        require(warPoints >= 0) { "Poin Perang tidak boleh negatif" }
        // Nilai efektif paket v1.37.0: tombol Menara Vu
        // Maksimal memaksa Poin Vu 9999 dan tombol Buka
        // Pas Wali Kota memaksa poin pas 99.999, apa pun
        // nilai entri yang sedang tertahan.
        val finalVuPoints = if (vuTowerMax) VU_POINTS_MAX else vuPoints
        val finalMayorPass = if (mayorPassOpen) MAYOR_PASS_POINTS_OPEN else mayorPassPoints
        // Jumlah Tiket Emas lama (untuk kebijakan cermin
        // f93 + pengecualian suntik di bawah).
        val oldGoldenTickets = doc.inventory
            .firstOrNull { it.first == GOLDEN_TICKET_HASH }?.second ?: 0L
        // Rakit inventaris final: urutan file dipertahankan,
        // kunci baru menyusul di akhir. Suntik semua item
        // (v1.35.0, aturan Kas 2 Des 08:47 WIB): SEMUA item
        // katalog di-set TEPAT 999 — yang sudah ada di
        // atas/di bawah 999 pun menjadi 999 (bukan
        // ditambah); item di luar katalog tidak disentuh.
        // Pengecualian v1.37.0: Tiket Emas punya entri
        // sendiri — nilai yang lolos dari pemanggil BEDA
        // dari nilai parse berarti user/templat memang
        // mengeditnya, dan nilai itu menang atas suntikan;
        // tidak diedit -> ikut 999 seperti item lain.
        // Bangunan langka (v1.37.0) di-set tepat 99 SESUDAH
        // suntikan (menang atas 999); item Vu tombol
        // Menara Vu Maksimal di-set tepat 999 paling akhir.
        val mergedInv = LinkedHashMap<Long, Long>()
        for ((h, c) in inventory) mergedInv[h] = c
        if (injectAllItems) {
            val passedTickets = mergedInv[GOLDEN_TICKET_HASH]
            for (h in KNOWN_IDS.keys) mergedInv[h] = 999L
            if (passedTickets != null && passedTickets != oldGoldenTickets) {
                mergedInv[GOLDEN_TICKET_HASH] = passedTickets
            }
        }
        if (rareBuildings99) {
            for (h in RARE_BUILDING_HASHES) mergedInv[h] = 99L
        }
        // Item Vu terpisah dari menaranya: tombol Menara
        // Vu Maksimal menahan keduanya, templat "Sesuai
        // Spesifikasi" menahan menaranya saja (item Vu
        // urusan templat Perang Klub).
        if (vuItems999) {
            for (h in VU_ITEM_HASHES) mergedInv[h] = 999L
        }
        // Item Omega (v1.38.0): 10 item keluarga Omega
        // di-set tepat 999 — bagian tombol Gudang Omega
        // Maksimal dan templat Sultan Penuh.
        if (omegaItems999) {
            for (h in OMEGA_ITEM_HASHES) mergedInv[h] = 999L
        }
        val finalInventory = mergedInv.entries.map { it.key to it.value }
        // Run inventaris: tiap entri = tag f11 (0x5A) + panjang +
        // pesan {0x08 hash, 0x10 jumlah} — kanonik protobuf,
        // byte-identik dengan tulisan game untuk isi yang sama.
        val invRun = ByteArrayOutputStream()
        for ((hash, count) in finalInventory) {
            require(hash in 0..0xFFFFFFFFL) { "Hash item tidak valid: $hash" }
            require(count >= 0) { "Jumlah item tidak boleh negatif" }
            val e = ByteArrayOutputStream()
            e.write(0x08)
            e.write(writeVarint(hash))
            e.write(0x10)
            e.write(writeVarint(count))
            val eb = e.toByteArray()
            invRun.write(writeVarint((11L shl 3) or 2))
            invRun.write(writeVarint(eb.size.toLong()))
            invRun.write(eb)
        }
        val walletReps = ArrayList<Pair<Pair<Int, Int>, ByteArray>>()
        walletReps.add(doc.simoleonsSpan to writeVarint(simoleons))
        walletReps.add(doc.simCashSpan to writeVarint(simCash))
        walletReps.add(doc.goldenKeysSpan to writeVarint(goldenKeys))
        walletReps.add(doc.inventorySpan to invRun.toByteArray())
        // Kapasitas Gudang Kota (v1.37.0): HANYA doc12
        // f22 yang ditulis — angka tersimpan murni,
        // terbukti menempel di game. Field f225 (Gudang
        // Material) TIDAK lagi ditulis sejak v1.37.0:
        // audit kapasitas membuktikan f225 keluaran
        // turunan tier bangunan yang ditulis ulang game
        // tiap simpan (menulisnya percuma); jalur Material
        // sekarang menaikkan tier entitasnya (lihat
        // spliceMaterialStorageMax). Span f22 yang hilang
        // = fail-closed.
        val csc = cityStorageCapacity
        if (csc != null) {
            require(csc >= 0) { "Kapasitas Gudang Kota tidak boleh negatif" }
            val csSpan = doc.cityStorageSpan
                ?: throw IllegalStateException(
                    "Field kapasitas Gudang Kota (doc12 f22) tidak ditemukan di file ini"
                )
            walletReps.add(csSpan to writeVarint(csc))
        }
        // Kunci Platinum (f70) + Poin Vu (f26): span utama
        // di dompet; cermin doc15 ditangani bersama cermin
        // statistik lain di bawah. Nilai berubah tapi span
        // hilang = fail-closed.
        val ptSpan = doc.platinumSpan
        if (ptSpan != null) {
            walletReps.add(ptSpan to writeVarint(platinum))
        } else if (platinum != doc.platinum) {
            throw IllegalStateException(
                "Field Kunci Platinum (doc12 f70) tidak ditemukan di file ini"
            )
        }
        val vpSpan = doc.vuPointsSpan
        if (vpSpan != null) {
            walletReps.add(vpSpan to writeVarint(finalVuPoints))
        } else if (finalVuPoints != doc.vuPoints) {
            throw IllegalStateException(
                "Field Poin Vu (doc12 f26) tidak ditemukan di file ini"
            )
        }
        // Penghitung bernama f101 (Token Cahaya + Poin
        // Pas Wali Kota): nilai f2 record-nya. Record yang
        // tidak ada saat parse tidak bisa diciptakan di
        // sini (id Pas per musim urusan game).
        val ltSpan = doc.lightTokensSpan
        if (ltSpan != null) {
            walletReps.add(ltSpan to writeVarint(lightTokens))
        } else if (lightTokens != doc.lightTokens) {
            throw IllegalStateException(
                "Penghitung Token Cahaya (doc12 f101) tidak ditemukan di file ini"
            )
        }
        val mpSpan = doc.mayorPassSpan
        if (mpSpan != null) {
            walletReps.add(mpSpan to writeVarint(finalMayorPass))
        } else if (finalMayorPass != doc.mayorPassPoints) {
            throw IllegalStateException(
                "Penghitung Poin Pas Wali Kota (doc12 f101) tidak ditemukan di file ini"
            )
        }
        // Neo Simoleons (f76): span utama di dompet,
        // tanpa cermin. Nilai berubah tapi span hilang
        // = fail-closed (pola Platinum).
        val neoSpan = doc.neoSimoleonsSpan
        if (neoSpan != null) {
            walletReps.add(neoSpan to writeVarint(neoSimoleons))
        } else if (neoSimoleons != doc.neoSimoleons) {
            throw IllegalStateException(
                "Field Neo Simoleons (doc12 f76) tidak ditemukan di file ini"
            )
        }
        // Salinan CoM dompet (f81, v1.40.0): span datar
        // teratas dompet — pola Platinum. Salinan f69.3
        // ditulis struktural (spliceComPoints) dan
        // salinan kota f17 bersama span kota, karena
        // ketiganya harus selalu sama. Span hilang =
        // salinan itu tidak ada di file ini dan tidak
        // ditulis (entri CoM hanya dibuat bila minimal
        // satu salinan ditemukan saat parse).
        val comSpan = doc.comWalletSpan
        if (comSpan != null) {
            walletReps.add(comSpan to writeVarint(comPoints))
        }
        // Editor token generik (v1.38.0): edit per id
        // record f101. Record yang diatur entri khusus
        // (Token Cahaya + Poin Pas) DILEWATI di sini —
        // jalurnya sendiri di atas yang menulis, supaya
        // tidak ada dua penulis untuk span yang sama.
        // Id yang tidak dikenal = fail-closed.
        if (counterEdits.isNotEmpty()) {
            val byId = doc.namedCounters.associateBy { it.id }
            for ((cid, cv) in counterEdits) {
                val rec = byId[cid]
                    ?: throw IllegalStateException(
                        "Penghitung f101 '$cid' tidak ditemukan di file ini"
                    )
                if (rec.span == doc.lightTokensSpan || rec.span == doc.mayorPassSpan) {
                    continue
                }
                walletReps.add(rec.span to writeVarint(cv))
            }
        }
        walletReps.addAll(
            doc.walletMirrors
                .filter { it.value == doc.population }
                .map { it.span to writeVarint(population) }
        )
        val walletMsg = splice(
            doc.docs[doc.walletDocIndex].second,
            walletReps,
        )
        // Paket dompet v1.37.0 yang bekerja struktural di
        // pesan HASIL splice (offset parse tidak dipakai
        // lagi): kandidat premium Pas (f137.f7) + kartu
        // perang bernama (f96.5).
        var walletMsgFinal = walletMsg
        if (mayorPassOpen) walletMsgFinal = spliceMayorPassPremium(walletMsgFinal)
        if (warCardsMax) walletMsgFinal = spliceWarCards(walletMsgFinal)
        // Paket perang + CoM v1.40.0 (struktural, di
        // pesan hasil splice — offset parse tidak
        // dipakai lagi): salinan CoM di dalam pesan
        // kontes f69, lalu SATU lintasan state perang
        // f96 untuk poin kumulatif / energi penuh /
        // Pas Vu percobaan yang sedang ditahan.
        if (comPoints != doc.comPoints) {
            walletMsgFinal = spliceComPoints(walletMsgFinal, comPoints)
        }
        if (warPoints != doc.warPoints || warEnergyFull || vuPassMax) {
            walletMsgFinal = spliceWarState(
                walletMsgFinal,
                if (warPoints != doc.warPoints) warPoints else null,
                warEnergyFull,
                vuPassMax,
            )
        }
        // Bio pemain (v1.38.0): replacement string f39
        // (pola nama pemain — span menutup varint
        // panjang + isi). Nilai tidak berubah tetap
        // ditulis ulang dengan encoding kanonik yang
        // sama (byte-identik untuk nilai yang sama).
        val bioReps: List<Pair<Pair<Int, Int>, ByteArray>> = run {
            val bs = doc.bioSpan
            if (bs != null) {
                val bb = bio.toByteArray(Charsets.UTF_8)
                val enc = ByteArrayOutputStream()
                enc.write(writeVarint(bb.size.toLong()))
                enc.write(bb)
                listOf(bs to enc.toByteArray())
            } else if (bio != doc.bio) {
                throw IllegalStateException(
                    "Field bio pemain (doc13 f39) tidak ditemukan di file ini"
                )
            } else {
                emptyList()
            }
        }
        val nameBytes = playerName.toByteArray(Charsets.UTF_8)
        val nameEncoded = ByteArrayOutputStream()
        nameEncoded.write(writeVarint(nameBytes.size.toLong()))
        nameEncoded.write(nameBytes)
        val cityMsgSpliced = splice(
            doc.docs[doc.cityDocIndex].second,
            listOf(
                doc.xpSpan to writeVarint(xp),
                doc.levelSpan to writeVarint(level),
                doc.nameSpan to nameEncoded.toByteArray(),
                doc.happinessSpan to writeVarint(happiness),
                doc.populationSpan to writeVarint(population),
                doc.capacitySpan to writeVarint(capacity),
            ) + bioReps + doc.cityMirrors.mapNotNull { m ->
                when (m.kind) {
                    STAT_HAPPINESS ->
                        if (m.value == doc.happiness) m.span to writeVarint(happiness) else null
                    STAT_POPULATION ->
                        if (m.value == doc.population) m.span to writeVarint(population) else null
                    STAT_CAPACITY ->
                        if (m.value == doc.capacity) m.span to writeVarint(capacity) else null
                    else -> null
                }
            } + listOfNotNull(
                // Salinan CoM kota (doc13 f17, v1.40.0):
                // ditulis bersama span kota supaya ketiga
                // salinan selalu sama (lihat f81 + f69.3).
                doc.comCitySpan?.let { it to writeVarint(comPoints) }
            ) + cityExtraReplacements,
        )
        // Buka semua area (v1.35.0): grup area dicari
        // ulang di pesan HASIL splice di atas, jadi tetap
        // benar walau replacement tata letak menulis
        // ulang pesan kota yang sama (grup f11 hasil
        // tata letak memuat area lama apa adanya, lalu
        // diganti di sini — impor tata letak sendiri
        // tidak pernah menulis area).
        var cityMsgFinal = if (openAllAreas) {
            spliceOpenAreas(cityMsgSpliced)
        } else {
            cityMsgSpliced
        }
        // Tier bangunan v1.37.0: entitas dicari ulang
        // struktural di pesan hasil splice (aman digabung
        // dengan replacement tata letak + buka area).
        if (materialStorageMax) cityMsgFinal = spliceMaterialStorageMax(cityMsgFinal)
        if (vuTowerMax) cityMsgFinal = spliceVuTowerMax(cityMsgFinal)
        if (omegaStorageMax) cityMsgFinal = spliceOmegaStorageMax(cityMsgFinal)
        // Semua Jalan Maksimal (v1.40.0): grup kota +
        // region dicari ulang struktural di pesan hasil
        // splice (lihat spliceAllRoadsMax).
        if (allRoadsMax) cityMsgFinal = spliceAllRoadsMax(cityMsgFinal)

        // Dokumen yang ditulis ulang: dompet, kota, dan tiap
        // dokumen tipe 15 yang punya kandidat cermin cocok.
        // Replacement per dokumen tipe 15 dikumpulkan dulu
        // (cermin statistik + cermin Tiket Emas) lalu
        // disambung SEKALI — menyambung dua kali dengan
        // koordinat parse yang sama akan menggeser span.
        val replaced = HashMap<Int, ByteArray>()
        replaced[doc.walletDocIndex] = walletMsgFinal
        replaced[doc.cityDocIndex] = cityMsgFinal
        val docReps = HashMap<Int, MutableList<Pair<Pair<Int, Int>, ByteArray>>>()
        for ((idx, mirrors) in doc.mirrorDocMirrors) {
            val reps = mirrors.mapNotNull { m ->
                when (m.kind) {
                    STAT_SIMOLEONS ->
                        if (m.value == doc.simoleons) m.span to writeVarint(simoleons) else null
                    STAT_SIMCASH ->
                        if (m.value == doc.simCash) m.span to writeVarint(simCash) else null
                    STAT_POPULATION ->
                        if (m.value == doc.population) m.span to writeVarint(population) else null
                    STAT_HAPPINESS ->
                        if (m.value == doc.happiness) m.span to writeVarint(happiness) else null
                    STAT_LEVEL ->
                        if (m.value == doc.level) m.span to writeVarint(level) else null
                    STAT_PLATINUM ->
                        if (m.value == doc.platinum) m.span to writeVarint(platinum) else null
                    STAT_VU_POINTS ->
                        if (m.value == doc.vuPoints) m.span to writeVarint(finalVuPoints) else null
                    else -> null
                }
            }
            if (reps.isNotEmpty()) {
                docReps.getOrPut(idx) { ArrayList() }.addAll(reps)
            }
        }
        // Cermin Tiket Emas (doc15 f93): hanya bila jumlah
        // f11 final berubah dari jumlah parse DAN nilai
        // cermin saat parse sama dengan jumlah lama
        // (kebijakan cermin v1.26.1/v1.28.1).
        val newGoldenTickets = finalInventory
            .firstOrNull { it.first == GOLDEN_TICKET_HASH }?.second ?: 0L
        if (newGoldenTickets != oldGoldenTickets) {
            for ((idx, spans) in doc.ticketMirrors) {
                val reps = spans
                    .filter { it.value == oldGoldenTickets }
                    .map { it.span to writeVarint(newGoldenTickets) }
                if (reps.isNotEmpty()) {
                    docReps.getOrPut(idx) { ArrayList() }.addAll(reps)
                }
            }
        }
        // Nama kota (v1.38.0): replacement string f58
        // digabung ke docReps dokumen tipe 15 pemiliknya
        // supaya tersambung SEKALI bersama cermin
        // statistik dokumen yang sama (koordinat parse
        // yang sama — menyambung dua kali akan menggeser
        // span). Nilai tidak berubah tidak ditulis.
        if (cityName != doc.cityName) {
            val cnSpan = doc.cityNameSpan
            val cnIdx = doc.cityNameDocIndex
            if (cnSpan == null || cnIdx < 0) {
                throw IllegalStateException(
                    "Field nama kota (doc15 f58) tidak ditemukan di file ini"
                )
            }
            val cb = cityName.toByteArray(Charsets.UTF_8)
            val cEnc = ByteArrayOutputStream()
            cEnc.write(writeVarint(cb.size.toLong()))
            cEnc.write(cb)
            docReps.getOrPut(cnIdx) { ArrayList() }
                .add(cnSpan to cEnc.toByteArray())
        }
        for ((idx, reps) in docReps) {
            if (reps.isNotEmpty()) {
                replaced[idx] = splice(doc.docs[idx].second, reps)
            }
        }
        // ID akun (item 9): tulis ulang rekursif di
        // pesan FINAL tiap dokumen — semua posisi
        // struktural ID lama diganti ID baru dan
        // panjang field LEN leluhur di jalurnya
        // dihitung ulang (varint ID baru bisa berbeda
        // panjang). Berjalan paling akhir supaya
        // bekerja di atas hasil semua splice lain;
        // dokumen tanpa posisi ID kembali byte-identik.
        if (playerId != doc.playerId) {
            for ((idx, pair) in doc.docs.withIndex()) {
                val cur = replaced[idx] ?: pair.second
                val rw = rewritePlayerId(cur, doc.playerId, playerId)
                if (!rw.contentEquals(cur)) replaced[idx] = rw
            }
        }
        // Tag segmentasi (v1.52.0, PERCOBAAN): tulis
        // ulang daun doc15 f33 di pesan FINAL dokumen
        // tipe 15 — paling akhir, sesudah semua splice
        // + tulis ulang ID, supaya tidak ada koordinat
        // parse/splice yang bergeser karenanya. Syarat
        // diperiksa di pesan final (bukan parse):
        // tepat satu daun FraudUser dan nol daun
        // NonFraudUser di seluruh dokumen tipe 15.
        if (fraudTagRewrite) {
            var fraudTotal = 0
            var nonFraudTotal = 0
            for ((idx, pair) in doc.docs.withIndex()) {
                if (pair.first != 15) continue
                val cur = replaced[idx] ?: pair.second
                val f = tagLeafCount(cur, FRAUD_TAG_UTF8)
                val n = tagLeafCount(cur, NONFRAUD_TAG_UTF8)
                if (f < 0 || n < 0) {
                    throw IllegalStateException(
                        "Pesan doc15 tidak terurai bersih — penulisan ulang tag dibatalkan"
                    )
                }
                fraudTotal += f
                nonFraudTotal += n
            }
            if (fraudTotal != 1 || nonFraudTotal != 0) {
                throw IllegalStateException(
                    "Tag FraudUser (doc15 f33) tidak ditemukan tepat satu daun " +
                        "(FraudUser=$fraudTotal, NonFraudUser=$nonFraudTotal) — " +
                        "penulisan ulang tag dibatalkan"
                )
            }
            for ((idx, pair) in doc.docs.withIndex()) {
                if (pair.first != 15) continue
                val cur = replaced[idx] ?: pair.second
                if (tagLeafCount(cur, FRAUD_TAG_UTF8) == 1) {
                    replaced[idx] = spliceFraudTag(cur)
                }
            }
        }

        val out = ByteArrayOutputStream()
        if (playerId == doc.playerId) {
            out.write(doc.payload, 0, doc.docsStart) // header opak + varint ID pemain apa adanya
        } else {
            // ID akun diedit (item 9): header opak 8 byte
            // tetap, varint framing ID pemain diganti ID
            // baru. Pemeriksaan identitas impor tata
            // letak membaca framing ini, jadi ikut ID baru.
            out.write(doc.payload, 0, 8)
            out.write(writeVarint(playerId))
        }
        for ((idx, pair) in doc.docs.withIndex()) {
            val m = replaced[idx] ?: pair.second
            out.write(pair.first)
            out.write(writeVarint(m.size.toLong()))
            out.write(m)
        }
        // Segel internal: HMAC-SHA1 atas payload rakitan
        // (tanpa 20 byte terakhir) — menggantikan trailer
        // lama yang disalin apa adanya sebelum v1.27.0.
        val key = sealKey
            ?: throw IllegalStateException(SimCitySeal.KEY_MISSING_MESSAGE)
        val body = out.toByteArray()
        val newPayload = body + SimCitySeal.hmacSha1(key, body)
        val gz = gzip(newPayload)
        val file = ByteArrayOutputStream()
        file.write(gz)
        file.write(doc.outerTrailer)
        return file.toByteArray()
    }
}
