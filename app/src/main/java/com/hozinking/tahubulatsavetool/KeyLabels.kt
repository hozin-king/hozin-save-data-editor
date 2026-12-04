package com.hozinking.tahubulatsavetool

/**
 * Label mudah dibaca untuk key JSON save Tahu Bulat.
 *
 * Sumber: pemetaan arti key dari berkas save
 * game yang bersangkutan.
 *
 * SEMUA key dari pemetaan ada di sini (274 entri Tahu Bulat: 248 key
 * dari file save + 22 key dari dokumen yang tidak ada di save ini +
 * 2 nama field dari kode + 2 key lain; + 43 Food Truck v1.2.0;
 * + 375 Citampi v1.3.0 — total 692). Aturan per keyakinan:
 * - "yakin"/"mungkin" dengan arti yang jelas -> deskripsi singkat.
 * - "tebakan" -> deskripsi diawali "Kemungkinan:...".
 * - "tidak diketahui" -> "Arti belum diketahui" (jujur, jangan ngarang).
 * - Key plaintext (namanya sudah menjelaskan artinya, mis. `versi`,
 *  `namaPet`, `tanggal mulai`) -> dibaca apa adanya dari namanya.
 *
 * Nama key yang dipakai ulang di banyak struct dihitung sekali; bila
 * artinya beda menurut konteksnya, labelnya digabung (mis. ifafiawsada).
 */
object KeyLabels {

    /** key top-level / nested -> deskripsi singkat Bahasa Indonesia. */
    val LABELS: Map<String, String> = mapOf(
        // --- §A top-level, yakin ---
        "vaevakmfa" to "Versi game/save",
        "sfiaefg" to "Volume SFX",
        "afjaisfalif" to "Nama pemain/profil",
        "baansndre" to "Bundle aktif",
        "akfakwkdsdd" to "Parameter auto-tap",
        "iafoassdeed" to "Parameter auto-tap",
        "KEY_COOLDOWN_MEME" to "Cooldown meme",
        "KEY_POST_LAST_TIME" to "Waktu terakhir 'post'",
        "KEY_POST_LAST_REALTIME" to "Waktu realtime terakhir 'post'",
        "FIX_KALENDAR" to "Flag perbaikan kalender",
        "KEY_START_SEASON" to "Tanggal mulai musim",
        "KEY_END_SEASON" to "Tanggal akhir musim",
        "KEY_LAST_ID_CALENDAR" to "ID kalender terakhir",
        "KEY_STATE_CALENDAR" to "State kalender hadiah",
        "KEY_STATE_LABEL_REWARD" to "State label reward",
        "gisgaemk" to "Daftar penjual",
        "gegaefa" to "Daftar loker",
        "dcoarhtoaamt" to "Data chat Own Connect",
        "remakdsyds" to "Data rempah (25 slot)",
        "afjiejsde" to "Data peti (3 slot)",
        "isfoakdse" to "Timer rempah",
        "oefkasdokae" to "Timer peti",
        "whtsraieck" to "Daftar paket konten",
        "ahdeivtneah" to "Data event",
        "bpgackgdnro" to "Background promo game",
        // --- §A top-level, mungkin ---
        "fwaldafg" to "Kode bahasa",
        "iajisjasdss" to "Indeks progres (ambang 10 M)",
        "iiafefked2" to "Waktu kejadian terakhir",
        "slclltocaks" to "Realtime terakhir resume",
        "slsaslvtea" to "Waktu terakhir resume",
        "jafekfsd" to "Daftar item (nama, stok)",
        "amlfudwahfnfe" to "Data VIP",
        "clgasgnbat" to "Data cabang lintas-game",
        "fiawookasss" to "Status cabang festival",
        "jmiasntieane" to "Angka promo game",
        "pgereyng" to "State promo game",
        "ptriopmeo" to "State promo game",
        "pgporimnae" to "State promo game",
        "pgidxrnedwr" to "State promo game",
        "pgteinmegry" to "State promo game",
        "pgthdeari" to "State promo game",
        "pglseaotcrs" to "State promo game",
        "pgipaslyng" to "State promo game",
        // --- §B key nama cabang (semua yakin) ---
        "laeiga2fsa" to "Cabang: Jakarta",
        "83jdawdkmd" to "Cabang: Bandung",
        "8q2rjolfqf" to "Cabang: Bali",
        "9qi2qfmkas" to "Cabang: Medan",
        "q92rkmcslc" to "Cabang: Surabaya",
        "174inksadf" to "Cabang: Palembang",
        "7has23qsds" to "Cabang: Korea",
        "cmq932feas" to "Cabang: Jepang",
        "57qwdasgsd" to "Cabang: Belanda",
        "q2rkqdasff" to "Cabang: Dubai",
        "18fildafgs" to "Cabang: Purba",
        "q83ruqmdas" to "Cabang: Majapahit",
        "5awduhkasd" to "Cabang: Tahu Con",
        "a8wfjaliss" to "Cabang: Yogyakarta",
        "31rnkamsaj" to "Cabang: Festival",
        "13jmsrnaka" to "Cabang: 2.0.1.6",
        "41murbsm1a" to "Cabang: Mars",
        "47ln1547" to "Cabang: Atlantis",
        "f73r5y50" to "Cabang: Festival Story",
        "4tlryatns1" to "Cabang: Atlantis Story",
        "4ln1ts47" to "Cabang: default",
        // --- §C field di dalam objek cabang, yakin ---
        "dqjliddsa" to "Uang di cabang",
        "ijadsfafs" to "Uang total sepanjang waktu",
        "akefaloda" to "Timestamp terakhir (ms)",
        "ofwmlfaad" to "Elapsed realtime saat save",
        "pbemsehoiwl" to "Item yang sedang ditampilkan",
        "kdoaltaka" to "Data kolak",
        "ksepathrui" to "Data KsatriaTahu / pet",
        "dfetaats" to "Data festival",
        // --- §C field di dalam objek cabang, mungkin ---
        "knajshfafkajs" to "Tanggal cabang",
        "aksfkfi2a" to "7 ambang/target",
        "ajfaw22sa" to "12 penghitung per item",
        "fawkkawss" to "Data pembeli/penjual",
        "adwkdsafs" to "Profil cabang",
        "khfaksads2" to "Total penghasilan cabang",
        "skseatuamia" to "Flag bitset",
        "lmisvaten" to "Daftar misi/tantangan",
        "tsunlriaoga" to "Daftar tutorial",
        "sboitngai" to "Daftar rating bintang",
        "hleiglehve" to "Daftar skor",
        // --- §D nested, yakin/mungkin (hanya yang artinya punya peran) ---
        "legaegm" to "Level/tingkat",
        "aiefasfs" to "Waktu",
        "ifafiawsada" to "Angka tampilan / resep kolak",
        "q2kdaslflf" to "Nama tampilan",
        "tiwamadf" to "Timestamp",
        "aiwijfak" to "Timestamp",
        "jfauefna" to "Stok",
        "jhauragla" to "Harga jual kolak",
        "kjoulaakl" to "Jumlah kolak terjual",
        "rkoelkaokr" to "Rekor kolak",
        "jtudoaatltala" to "Total penjualan per item",
        "krolesaekp" to "Resep terbaik",
        "devaetnat" to "Data event",
        "uwnfalef" to "ID/indeks penjual",
        "akfeaofeg" to "Status buka/kunci loker",
        "scthaorty" to "Story saat ini",
        "lstarsoty" to "Story terakhir",
        "cldameyala" to "Lama delay story",
        "tdiymaeerl" to "Timer delay story",
        "hictaettinmg" to "Item chatting / cerita",
        "lchaatst" to "Pesan chat",
        "ccabahatng" to "Nama cabang",
        "uahfeysss" to "ID rempah/peti",
        "hadysdess" to "Timer/durasi",
        "uhfaefask" to "Flag",
        // KsatriaTahu / pet (key plaintext, semua yakin)
        "idResep" to "ID resep",
        "stage" to "Stage",
        "namaPet" to "Nama pet",
        "state" to "State",
        "exp" to "EXP",
        "level" to "Level",
        "timerResep" to "Timer resep",
        "timerMakan" to "Timer makan",
        "timerJurus" to "Timer jurus",
        "timerEvolve" to "Timer evolve",
        "delayResep" to "Delay resep",
        "delayMakan" to "Delay makan",
        "delayJurus" to "Delay jurus",
        "delayEvolve" to "Delay evolve",
        "jlhPakaiJurus" to "Jumlah pakai jurus",
        "ctMakanKsatriaTahu" to "Hitungan makan",
        "lastPakaiJurus" to "Terakhir pakai jurus",
        // Data festival (semua yakin)
        "mitobemli" to "Data mobil festival",
        "irteesepm" to "Data resep festival",
        "pirteomom" to "Data promo festival",
        "dsattaetr" to "Tanggal mulai festival",
        "dafetneesd" to "Tanggal akhir festival",
        "pwoaprude" to "Data popup reward festival",
        "ltiaestrtg" to "Daftar target festival",
        "lhiasadtih" to "Daftar hadiah festival",
        "ifeidatsvl" to "ID festival",
        "vsererrvsie" to "Versi festival server",
        "liawdsxtr" to "Indeks reward terakhir",
        // --- "tebakan" — deskripsi diawali "Kemungkinan:..." ---
        "fisjefkasda" to "Kemungkinan: ID/token unik pemain",
        "auwfkassd" to "Kemungkinan: rentang waktu event",
        "FTTB" to "Kemungkinan: ID game lintas-game",
        "KTB" to "Kemungkinan: ID game lintas-game",
        // --- Key plaintext: data event / hadiah (namanya sudah jelas) ---
        "data" to "Data hadiah",
        "target" to "Target",
        "tipe" to "Tipe",
        "normal" to "Hadiah normal",
        "vip" to "Hadiah VIP",
        "idItem" to "ID item",
        "jumlah" to "Jumlah",
        "namaItem" to "Nama item",
        "deskripsi" to "Deskripsi",
        "start_date" to "Tanggal mulai",
        "end_date" to "Tanggal akhir",
        "icon_event" to "Ikon event",
        "id_event" to "ID event",
        "id_iap" to "ID IAP",
        "id_iap_diskon" to "ID IAP diskon",
        "id_leaderboard" to "ID leaderboard",
        "img_banner" to "Gambar banner",
        "is_active" to "Aktif",
        "popup_vip" to "Popup VIP",
        "identifier" to "Identifier",
        "versi" to "Versi",
        // --- Key plaintext: chat Own Connect ---
        "Accel" to "Ruang chat Own Connect",
        "Bapak Investor" to "Ruang chat Own Connect",
        "Own Connect Admin" to "Ruang chat Own Connect",
        "Satpam Elit" to "Ruang chat Own Connect",
        "id" to "ID",
        "isFromUser" to "Dari user",
        "nextTipe" to "Tipe berikutnya",
        "nextId" to "ID berikutnya",
        "strText" to "Teks",
        "isNextFromUser" to "Berikutnya dari user",
        "idFoto" to "ID foto",
        "isDelayStory" to "Delay story",
        "delayStory" to "Delay story",
        "text" to "Teks",
        "sender" to "Pengirim",
        "waktu" to "Waktu",
        "pesan" to "Pesan",
        "notif" to "Notifikasi",
        "curIdxTarget" to "Indeks target saat ini",
        "lastJsonResponse" to "Respons JSON terakhir",
        // --- Key plaintext: misi/tutorial/rating/skor ---
        "main" to "Main",
        "sudahTutorial" to "Sudah tutorial",
        "bintang" to "Bintang",
        "score" to "Skor",
        // --- Food Truck Tahu Bulat (v1.2.0): 39 key top-level file Data ---
        // Nama key di sini plaintext (bukan diacak seperti Tahu Bulat),
        // jadi dibaca apa adanya dari namanya. `exp` dan `level` sudah
        // ada di atas (dipakai kedua game).
        "balonRevenueEnd" to "Akhir pendapatan balon",
        "bonusTile" to "Tile bonus",
        "boosterRewardTakenDay0" to "Hadiah booster hari 0",
        "boosterRewardTakenDay1" to "Hadiah booster hari 1",
        "boosterRewardTakenDay2" to "Hadiah booster hari 2",
        "boxAdsCooldown" to "Cooldown iklan box",
        "buildingInventory" to "Inventaris bangunan",
        "carPriceN" to "Harga mobil",
        "diamond" to "Diamond",
        "doubleRewardEnd" to "Akhir hadiah ganda",
        "exchangeBoostCarStored" to "Mobil boost tukar tersimpan",
        "exchangeBoostLevel" to "Level boost tukar",
        "extraBox" to "Box ekstra",
        "freeAdsCarCooldown" to "Cooldown mobil iklan gratis",
        "gold" to "Emas (uang)",
        "highestMobilLevel" to "Level mobil tertinggi",
        "incomeBoostCarStored" to "Mobil boost pendapatan tersimpan",
        "incomeBoostLevel" to "Level boost pendapatan",
        "lastRealTime" to "Realtime terakhir",
        "lastSaveTime" to "Waktu save terakhir",
        "lifetimeRevenue" to "Pendapatan seumur hidup",
        "maxMobilParkir" to "Maks. mobil terparkir",
        "maxMovingCar" to "Maks. mobil bergerak",
        "mobil" to "Daftar mobil",
        "offlineRevUpgradeLevel" to "Level upgrade pendapatan offline",
        "placedBuilding" to "Bangunan terpasang",
        "playerName" to "Nama pemain",
        "playerProfPic" to "Foto profil pemain",
        "priceBoostCarStored" to "Mobil boost harga tersimpan",
        "priceDiscountLevel" to "Level diskon harga",
        "speedUpgradeLevel" to "Level upgrade kecepatan",
        "spinnerCost" to "Biaya spinner",
        "spinnerLeft" to "Sisa putaran spinner",
        "token" to "Token",
        "tutorial" to "Tutorial",
        "tutorialKota" to "Tutorial kota",
        "unlockedProfPic" to "Foto profil terbuka",
        // --- Food Truck: field nested di dalam objek mobil/bangunan ---
        // `state`, `level`, `id` sudah ada di atas (dipakai kedua game).
        "box" to "Tipe box",
        "placed" to "Terpasang",
        "total" to "Total",
        "coor1" to "Koordinat 1",
        "coor2" to "Koordinat 2",
        "tileIndex" to "Indeks tile",
        // --- "tidak diketahui" — jujur, jangan ngarang ---
        "8aksfklas" to "Arti belum diketahui",
        "a9iawifmkaw" to "Arti belum diketahui",
        "aeyfgaudies" to "Arti belum diketahui",
        "afjiafasdds" to "Arti belum diketahui",
        "afoafkafksd" to "Arti belum diketahui",
        "afuhfuefs" to "Arti belum diketahui",
        "aijdafeae" to "Arti belum diketahui",
        "akfofakgas" to "Arti belum diketahui",
        "alwfaifaksl" to "Arti belum diketahui",
        "anfawfkalsdl" to "Arti belum diketahui",
        "anwlfaliejf" to "Arti belum diketahui",
        "aoueghn" to "Arti belum diketahui",
        "asfalsjfla" to "Arti belum diketahui",
        "aufhaksdle" to "Arti belum diketahui",
        "aufhasas" to "Arti belum diketahui",
        "auhfalsdesss" to "Arti belum diketahui",
        "aushfajfe" to "Arti belum diketahui",
        "awufakfla" to "Arti belum diketahui",
        "a2jricadl" to "Arti belum diketahui",
        "bekafwsfed" to "Arti belum diketahui",
        "bfakfafwf" to "Arti belum diketahui",
        "bfakflaekg" to "Arti belum diketahui",
        "bfeuiksatv" to "Arti belum diketahui",
        "bgaefmlw" to "Arti belum diketahui",
        "cjloackm" to "Arti belum diketahui",
        "ctpuentredro" to "Arti belum diketahui",
        "eufhlaosfe" to "Arti belum diketahui",
        "f3owadssd" to "Arti belum diketahui",
        "faoekfwa" to "Arti belum diketahui",
        "fawfppfea" to "Arti belum diketahui",
        "fgkefeassdf" to "Arti belum diketahui",
        "fkmfagrgh" to "Arti belum diketahui",
        "fotrpens" to "Arti belum diketahui",
        "fpaeoflas" to "Arti belum diketahui",
        "friemfsa" to "Arti belum diketahui",
        "gsekanterasi" to "Arti belum diketahui",
        "hasortgin" to "Arti belum diketahui",
        "henisghsls" to "Arti belum diketahui",
        "hosmnetg" to "Arti belum diketahui",
        "iafjauelsds" to "Arti belum diketahui",
        "iafpesksd" to "Arti belum diketahui",
        "iajffawss" to "Arti belum diketahui",
        "ianfkawls" to "Arti belum diketahui",
        "iaufasdsds" to "Arti belum diketahui",
        "ieflfjeds" to "Arti belum diketahui",
        "iejfaisdsa" to "Arti belum diketahui",
        "iesvveinpt" to "Arti belum diketahui",
        "ifjwuajnsk" to "Arti belum diketahui",
        "igsjgklsfa" to "Arti belum diketahui",
        "iiafefked" to "Arti belum diketahui",
        "ir93asass" to "Arti belum diketahui",
        "isfuisjkda" to "Arti belum diketahui",
        "jafwkmfa" to "Arti belum diketahui",
        "jfheudsads" to "Arti belum diketahui",
        "kaangenkg" to "Arti belum diketahui",
        "kafefma2s" to "Arti belum diketahui",
        "kafnkafa" to "Arti belum diketahui",
        "kamsdasfg" to "Arti belum diketahui",
        "klafawall" to "Arti belum diketahui",
        "leavjenatn" to "Arti belum diketahui",
        "lfawogkaeg" to "Arti belum diketahui",
        "lfpeorveeill" to "Arti belum diketahui",
        "lopintesna" to "Arti belum diketahui",
        "lvaesipvt" to "Arti belum diketahui",
        "mabruskias" to "Arti belum diketahui",
        "nalsjfafee" to "Arti belum diketahui",
        "noaitsfki" to "Arti belum diketahui",
        "oakwfeaef" to "Arti belum diketahui",
        "oalunwitgnoo" to "Arti belum diketahui",
        "oaofkamfas" to "Arti belum diketahui",
        "ooawkfkes" to "Arti belum diketahui",
        "palfajgej" to "Arti belum diketahui",
        "pepfalfeis" to "Arti belum diketahui",
        "ppamleasa" to "Arti belum diketahui",
        "rkaessteipa" to "Arti belum diketahui",
        "sifmefad" to "Arti belum diketahui",
        "suwltwaha" to "Arti belum diketahui",
        "swrhmdnaa" to "Arti belum diketahui",
        "swrhmdnaa26" to "Arti belum diketahui",
        "tjapuemvlnath" to "Arti belum diketahui",
        "tsawliroaun" to "Arti belum diketahui",
        "ttuikmrepar" to "Arti belum diketahui",
        "uawdnsafd" to "Arti belum diketahui",
        "uhfa2asds" to "Arti belum diketahui",
        "ukhifas2atsuds" to "Arti belum diketahui",
        "usltaonrgy" to "Arti belum diketahui",
        "usntlockgo" to "Arti belum diketahui",
        "waafeaggs" to "Arti belum diketahui",
        "wpophtaasu" to "Arti belum diketahui",
        // --- Cinta di Citampi (v1.3.0): 376 key top-level file.sav ---
        // Key dibaca dari namanya (plaintext); yang tidak jelas
        // artinya = "Arti belum diketahui" (jujur, jangan ngarang).
        "ABILITIES_DATA" to "Data kemampuan",
        "ACTIVEGARBAGEPLACES" to "Tempat sampah aktif",
        "ACTIVEPETTREASUREPLACES" to "Tempat harta pet aktif",
        "ADSIAP" to "Arti belum diketahui",
        "AD_MILESTONES_TRACKED" to "Milestone iklan yang dilacak",
        "AKHMAL_INDICATOR" to "Indikator Akmal",
        "ALFAMART_2025_EVENT" to "Event Alfamart 2025",
        "ALFAMART_INVITATION_NPC" to "Undangan NPC Alfamart",
        "ALFAMART_PET_OWNED" to "Pet Alfamart yang dimiliki",
        "ALLOWEDINTOVILLAGEHALL" to "Izin masuk balai desa",
        "ALREADY_RECEIVED_HONEYMOON_TAKEN" to "Sudah menerima bulan madu",
        "APARTMENT_INVENTORY" to "Inventaris apartemen",
        "AVIAP_3" to "Arti belum diketahui",
        "AVIAP_4" to "Arti belum diketahui",
        "AnakYatimIAP" to "Pembelian anak yatim (IAP)",
        "AutoSaveIAP" to "Pembelian autosave (IAP)",
        "BABY_GENDER" to "Jenis kelamin bayi",
        "BABY_NAME" to "Nama bayi",
        "BABY_ROOMREQLEVEL" to "Level syarat kamar bayi",
        "BACKPACK_ITEM" to "Item tas",
        "BACKPACK_ITEM_EXPIRED" to "Item tas kedaluwarsa",
        "BACKPACK_SLOT" to "Slot tas",
        "BANK_MONEY_SAVING" to "Tabungan bank",
        "BASKORO_ARRESTED_EVENT" to "Event Baskoro ditangkap",
        "BATH_COUNT" to "Jumlah mandi",
        "BIGEVENT" to "Event besar",
        "BIKE_HAS_OWNED" to "Sepeda dimiliki",
        "BIKE_TRIAL_STATUS" to "Status trial sepeda",
        "BODY_PHYSIC" to "Fisik tubuh",
        "BODY_PHYSIC_XP" to "XP fisik tubuh",
        "BOOKSTOREEXTRAINVENTORY" to "Inventaris ekstra toko buku",
        "BOOKSTOREEXTRAINVENTORYAMOUNT" to "Jumlah inventaris ekstra toko buku",
        "BRANDON_ARRESTED_EVENT" to "Event Brandon ditangkap",
        "BRIDGE_HAS_FIXED" to "Jembatan sudah diperbaiki",
        "BRING_FAMILY" to "Bawa keluarga",
        "BUFF_SPEED_MULTIPLIER" to "Pengali kecepatan (buff)",
        "BUFF_SPEED_UNTIL" to "Buff kecepatan sampai",
        "BUFF_STAMINA_FROZEN_UNTIL" to "Stamina beku sampai",
        "BUNOEREXTRAINVENTORY" to "Inventaris ekstra Bu Noer",
        "BUNOEREXTRAINVENTORYAMOUNT" to "Jumlah inventaris ekstra Bu Noer",
        "Bundle1IAP" to "Paket bundle 1 (IAP)",
        "Bundle2IAP" to "Paket bundle 2 (IAP)",
        "Bundle3IAP" to "Paket bundle 3 (IAP)",
        "CACHED_MOVEBACK_SCENE" to "Scene kembali yang disimpan",
        "CANDIED_FRUITS_OWNED" to "Buah manisan yang dimiliki",
        "CGDATA" to "Data CG",
        "CHANGINGDAY" to "Ganti hari",
        "CHICKEN_AMMOUNT" to "Jumlah ayam",
        "CHICKEN_HOUSE_COMPLETE" to "Kandang ayam selesai",
        "CHICKEN_LAST_REWARDS_DAY" to "Hari hadiah ayam terakhir",
        "CHICKEN_LAST_REWARDS_WEEK" to "Minggu hadiah ayam terakhir",
        "CHILDDELIVEREDTOSCHOOL" to "Anak sudah diantar ke sekolah",
        "CHILDROOM_COMPLETE" to "Kamar anak selesai",
        "CHILD_ABILITY" to "Kemampuan anak",
        "CHILD_GROWTHLEVEL" to "Level pertumbuhan anak",
        "CHILD_LATE_COMPLAIN_STATUS" to "Status komplain anak terlambat",
        "CHILD_RECEIVED_GIFT_TODAY" to "Anak menerima hadiah hari ini",
        "CHILD_SCHOOL_QUEST_DELIVERY_STATUS" to "Status antar quest sekolah anak",
        "CHILD_SCHOOL_QUEST_LAST_GIVEN" to "Quest sekolah anak terakhir diberikan",
        "CHILD_SCHOOL_SCORE" to "Nilai sekolah anak",
        "CHILD_SCHOOL_STATUS" to "Status sekolah anak",
        "CHILD_SKIPPING_SCHOOL_STATUS" to "Status anak bolos sekolah",
        "CITIZEN_LETTERS_COHORT" to "Kelompok surat warga",
        "CITIZEN_LETTERS_NPC" to "NPC surat warga",
        "CITIZEN_LETTERS_QUEST" to "Quest surat warga",
        "CLAIMABLE_PRIZE" to "Hadiah yang bisa diklaim",
        "CLAIMED_PRIZE" to "Hadiah yang sudah diklaim",
        "COMMGAINTODAY" to "Gain komunikasi hari ini",
        "COMMUNICATION_SKILL" to "Skill komunikasi",
        "COMMUNICATION_SKILL_XP" to "XP skill komunikasi",
        "CONSTRUCTIONGAINTODAY" to "Gain konstruksi hari ini",
        "CONSTRUCTION_SKILL" to "Skill konstruksi",
        "CONSTRUCTION_SKILL_XP" to "XP skill konstruksi",
        "COOKING_LEVEL" to "Level memasak",
        "COUNTDOWN_WEEK_KAKEKSEN" to "Hitung mundur minggu Kakek Sen",
        "COUPON" to "Kupon",
        "COW_AMMOUNT" to "Jumlah sapi",
        "COW_HOUSE_COMPLETE" to "Kandang sapi selesai",
        "COW_LAST_REWARDS_DAY" to "Hari hadiah sapi terakhir",
        "COW_LAST_REWARDS_WEEK" to "Minggu hadiah sapi terakhir",
        "CRAFTINGTOOLDATA" to "Data alat crafting",
        "CRAFTING_PLACE" to "Tempat crafting",
        "CURRENTBIGPETALIAS" to "Alias pet besar saat ini",
        "CURRENTCARPROFILE" to "Profil mobil saat ini",
        "CURRENTCRAFTINGTOOL" to "Alat crafting saat ini",
        "CURRENTFISHROD" to "Pancingan saat ini",
        "CURRENTGARDENTOOL" to "Alat kebun saat ini",
        "CURRENTGLOVE" to "Sarung tangan saat ini",
        "CURRENTSMALLPETALIAS" to "Alias pet kecil saat ini",
        "CURRENTTIME" to "Waktu saat ini",
        "CURRENTVEHICLE" to "Kendaraan saat ini",
        "CURRENTWALKPETALIAS" to "Alias pet jalan saat ini",
        "CURRENTWIVECOSTUME" to "Kostum istri saat ini",
        "CURRENT_BLOODHOUND" to "Bloodhound saat ini",
        "CURRENT_COSTUME" to "Kostum saat ini",
        "CURRENT_GASOLINE" to "Bensin saat ini",
        "CURRENT_OLD_MAN_HINT" to "Petunjuk kakek saat ini",
        "CURRENT_WEEK" to "Minggu saat ini",
        "CloudIAP" to "Pembelian cloud (IAP)",
        "CupboardInstantIAP" to "Pembelian lemari instan (IAP)",
        "DAILY_REWARD_COLLECTION" to "Koleksi hadiah harian",
        "DAILY_REWARD_CYCLE_END" to "Akhir siklus hadiah harian",
        "DAILY_REWARD_CYCLE_REWARDS" to "Hadiah siklus harian",
        "DAILY_REWARD_CYCLE_START" to "Awal siklus hadiah harian",
        "DAY" to "Hari",
        "DONE_BATHDAY" to "Sudah mandi hari ini",
        "DONE_TOILETDAY" to "Sudah ke toilet hari ini",
        "DeviceID" to "ID perangkat",
        "DeviceID_slot" to "Slot ID perangkat",
        "ENERGY" to "Energi",
        "ENGAGED" to "Status tunangan",
        "EVENT_COMPLETED" to "Event selesai",
        "EXPENDITURE" to "Pengeluaran",
        "FARMINGGAINTODAY" to "Gain bertani hari ini",
        "FARMING_SKILL" to "Skill bertani",
        "FARMING_SKILL_XP" to "XP skill bertani",
        "FINANCEGAINTODAY" to "Gain keuangan hari ini",
        "FINANCE_SKILL" to "Skill keuangan",
        "FINANCE_SKILL_XP" to "XP skill keuangan",
        "FIRST_FISHING" to "Memancing pertama",
        "FISHINGRODDATA" to "Data pancingan",
        "FISHPROBTAMBAK" to "Probabilitas ikan tambak",
        "FURNITURE_LEVEL" to "Level furnitur",
        "GAME_END" to "Game berakhir",
        "GARAGE_COMPLETE" to "Garasi selesai",
        "GARDENTOOLDATA" to "Data alat kebun",
        "GENUINE_GAME" to "Game asli",
        "GET_FRIDGE_ACCESS" to "Akses kulkas",
        "GLOVEDATA" to "Data sarung tangan",
        "GOAT_IDUL_ADHA" to "Kambing Idul Adha",
        "GOArea01IAP" to "Area 01 (IAP)",
        "GOArea02IAP" to "Area 02 (IAP)",
        "GOArea03IAP" to "Area 03 (IAP)",
        "GOArea04IAP" to "Area 04 (IAP)",
        "GOArea05IAP" to "Area 05 (IAP)",
        "GOArea06IAP" to "Area 06 (IAP)",
        "GOArkadeIAP" to "Arkade (IAP)",
        "GOBalaiDesaIAP" to "Balai desa (IAP)",
        "GOBengkelIAP" to "Bengkel (IAP)",
        "GOButikIAP" to "Butik (IAP)",
        "GOCinemakIAP" to "Bioskop (IAP)",
        "GODaycareIAP" to "Daycare (IAP)",
        "GODistroIAP" to "Distro (IAP)",
        "GOGerejaIAP" to "Gereja (IAP)",
        "GOGymIAP" to "Gym (IAP)",
        "GOHotelRusakIAP" to "Hotel rusak (IAP)",
        "GOIndomarketIAP" to "Indomarket (IAP)",
        "GOJIAP" to "Arti belum diketahui",
        "GOJoysteakIAP" to "Joysteak (IAP)",
        "GOKantorLurahIAP" to "Kantor lurah (IAP)",
        "GOKeefsiIAP" to "Keefsi (IAP)",
        "GOKelasSDIAP" to "Kelas SD (IAP)",
        "GOKlinikIAP" to "Klinik (IAP)",
        "GOMasjidIAP" to "Masjid (IAP)",
        "GOMekdiIAP" to "Mekdi (IAP)",
        "GOOmegamartIAP" to "Omegamart (IAP)",
        "GOPetshopIAP" to "Petshop (IAP)",
        "GOPombensinIAP" to "Pom bensin (IAP)",
        "GORecycleManIAP" to "Recycle Man (IAP)",
        "GOTokoBangunanIAP" to "Toko bangunan (IAP)",
        "GOTokoBukuIAP" to "Toko buku (IAP)",
        "GOTokoMebelIAP" to "Toko mebel (IAP)",
        "GOTokoSepedaIAP" to "Toko sepeda (IAP)",
        "GOWarnetIAP" to "Warnet (IAP)",
        "GOWarungGanormalIAP" to "Warung Ganormal (IAP)",
        "GOWarungIAP" to "Warung (IAP)",
        "GRADUATION_COMPLETE" to "Wisuda selesai",
        "GameVersion" to "Versi game",
        "HARVEST_FESTIVAL_ACTIVE" to "Festival panen aktif",
        "HARVEST_FESTIVAL_EVENT" to "Event festival panen",
        "HARVEST_FESTIVAL_EVENT_TICK" to "Tick event festival panen",
        "HARVEST_FESTIVAL_REWARD_TICK" to "Tick hadiah festival panen",
        "HARVEST_SHOP_DAILY_BOUND_DAY" to "Batas harian toko panen",
        "HARVEST_SHOP_LIMITS_EVENT_KEY" to "Kunci batas event toko panen",
        "HARVEST_SHOP_PURCHASE_COUNTS" to "Jumlah pembelian toko panen",
        "HAS_CONFORM_EXPIRED_FOOD" to "Sudah konfirmasi makanan kedaluwarsa",
        "HAS_TAKJIL_GIVEN_TODAY" to "Takjil sudah diberikan hari ini",
        "HAVEPRAYED" to "Sudah berdoa",
        "HAVEREWARDEDADTODAY" to "Sudah memberi hadiah iklan hari ini",
        "HAVEREWARDEDADWORKTODAY" to "Sudah memberi hadiah iklan kerja hari ini",
        "HAVE_HORSE01" to "Punya kuda 01",
        "HIGHLAND_BOARD_COMPLETIONS" to "Penyelesaian papan Highland",
        "HIGHLAND_EVENT" to "Event Highland",
        "HIGHLAND_EVENT_TICK" to "Tick event Highland",
        "HIGHLAND_GROVE_DAWN_DATE" to "Tanggal fajar Highland Grove",
        "HIGHLAND_MILESTONE_FLAGS" to "Flag milestone Highland",
        "HONEYMOON_ITEM_QUEST_FINISHED" to "Quest item bulan madu selesai",
        "HUSBAND_REQUEST" to "Permintaan suami",
        "HUSBAND_REQUEST_TODAY" to "Permintaan suami hari ini",
        "HUTRI_SHOP_LIMITS_OCCURRENCE_TICK" to "Tick batas toko HUT RI",
        "HUTRI_SHOP_PURCHASE_COUNTS" to "Jumlah pembelian toko HUT RI",
        "IDUL_ADHA_2025_EVENT" to "Event Idul Adha 2025",
        "INDEPENDENCE_GAMES_PLAY_DATE" to "Tanggal main games kemerdekaan",
        "INTELLIGENCE" to "Kecerdasan",
        "INTELLIGENCE_XP" to "XP kecerdasan",
        "INTERACTIVE_DATE_SCHEDULE" to "Jadwal kencan interaktif",
        "INTGAINTODAY" to "Gain kecerdasan hari ini",
        "INTRO_SECOND_WORK_PHASE" to "Intro fase kerja kedua",
        "INVENTORY_ITEM" to "Item inventaris",
        "INVENTORY_ITEM_EXPIRED" to "Item inventaris kedaluwarsa",
        "IS_FORCEDTOSLEEP" to "Dipaksa tidur",
        "IS_JULIA_BECOME_BACHELOR" to "Julia jadi bachelor",
        "IS_TEH_IMAS_BECOME_BACHELOR" to "Teh Imas jadi bachelor",
        "IS_WAKEUP_SLEEPLESS" to "Bangun tanpa tidur",
        "IS_WAKEUP_TIRED" to "Bangun lelah",
        "InteractiveDateIAP" to "Pembelian kencan interaktif (IAP)",
        "JInstIAP" to "Arti belum diketahui",
        "JOB_EXPERIENCE_DATA" to "Data pengalaman kerja",
        "JULIA_HEARTQUESTSTATUS" to "Status heart quest Julia",
        "JULIA_UNKNOWN_LETTER_STATE" to "Status surat tak dikenal Julia",
        "KAKEKSEN_DEAD_TIME" to "Waktu meninggal Kakek Sen",
        "KOSAN" to "Kosan",
        "LANDLORD_EVENT_FIRSTDAY" to "Hari pertama event pemilik kos",
        "LANDLORD_EVENT_SECONDDAY" to "Hari kedua event pemilik kos",
        "LASTBATH_TIME" to "Waktu mandi terakhir",
        "LASTPRAYTIME" to "Waktu doa terakhir",
        "LAST_KURBAN_REWARD_DATE" to "Tanggal hadiah kurban terakhir",
        "LAST_LOGIN_DAY_TRACKED" to "Hari login terakhir yang dilacak",
        "LAST_LOGIN_REWARD_DATE" to "Tanggal hadiah login terakhir",
        "LAST_PLAYER_GET_CANDIED_FRUITS_DATE" to "Tanggal terakhir dapat buah manisan",
        "LAST_TIME_BIKE_RENTED" to "Terakhir sewa sepeda",
        "LAST_TIME_MINIGAME_LUNAR" to "Terakhir minigame lunar",
        "LAST_TOILET_TIME" to "Waktu toilet terakhir",
        "LAWYER_QUEST_COMPLETE" to "Quest pengacara selesai",
        "LOCAL_APARTMENTS" to "Apartemen lokal",
        "LOGIN_MILESTONES_TRACKED" to "Milestone login yang dilacak",
        "LOGIN_REWARD_DAY" to "Hari hadiah login",
        "LUCK" to "Keberuntungan",
        "LUCK_XP" to "XP keberuntungan",
        "LUKGAINTODAY" to "Gain keberuntungan hari ini",
        "LUNAR_EVENT" to "Event lunar",
        "LimitedStarterBundle" to "Paket starter terbatas",
        "LimitedStarterBundle02" to "Paket starter terbatas 02",
        "MANAGEMENTGAINTODAY" to "Gain manajemen hari ini",
        "MANAGEMENT_SKILL" to "Skill manajemen",
        "MANAGEMENT_SKILL_XP" to "XP skill manajemen",
        "MARRIED" to "Status menikah",
        "MINIGAME_SAVE_CONFIRM_STATE" to "Status konfirmasi save minigame",
        "MINIGAME_SHOOTER_POINT" to "Poin minigame shooter",
        "MONEY" to "Uang",
        "MOTHER_HAS_GIVING_FOOD_TODAY" to "Ibu sudah memberi makanan hari ini",
        "MOVEBACK_CUTSCENE_AFTER_SAVE" to "Cutscene kembali setelah save",
        "MUSIC_STATE" to "Status musik",
        "NPC_DATA" to "Data NPC",
        "ONLINE_APARTMENTS_REFERENCE" to "Referensi apartemen online",
        "OWNED_COSTUME" to "Kostum yang dimiliki",
        "PAKTATANGEXTRAINVENTORY" to "Inventaris ekstra Pak Tatang",
        "PAKTATANGEXTRAINVENTORYAMOUNT" to "Jumlah inventaris ekstra Pak Tatang",
        "PARENT_HOUSE_COMPLETE" to "Rumah orang tua selesai",
        "PARENT_MEAT_DAILY_REWARDS" to "Hadiah daging harian orang tua",
        "PETBAG_ITEM_EXPIRED" to "Item tas pet kedaluwarsa",
        "PETDATALIST" to "Daftar data pet",
        "PETHOUSES" to "Rumah pet",
        "PETUNLOCKED" to "Pet terbuka",
        "PET_BACKPACK_ITEM" to "Item tas pet",
        "PLANT_SLOTS" to "Slot tanaman",
        "PLAYER_ACCUSED_CLEAN" to "Pemain bersih dari tuduhan",
        "PLAYER_GET_CANDIED_FRUITS_BUSINESS" to "Bisnis buah manisan pemain",
        "PLAYER_GET_CANDIED_FRUITS_DAILY" to "Buah manisan harian pemain",
        "PLAYER_HAS_VISIT_PENTHOUSE" to "Pemain sudah mengunjungi penthouse",
        "PLAYER_HINT_FIRST_TIME" to "Petunjuk pertama pemain",
        "PLAYER_LOGS_LIST" to "Daftar log pemain",
        "PLAYER_NAME" to "Nama pemain",
        "PLAYER_SUSPCIOUS_LEVEL" to "Level kecurigaan pemain",
        "PLAY_INDEPENDENCE_GAMES_TODAY" to "Main games kemerdekaan hari ini",
        "PRAYEREFFECTACTIVE" to "Efek doa aktif",
        "PRAYEREFFECTACTIVEREWARDS" to "Hadiah efek doa aktif",
        "PlayGroupingHasPurchasedIap" to "Pembelian grouping (IAP)",
        "QUEST_ABILITYTOY" to "Quest mainan kemampuan",
        "QUEST_BABYROOM" to "Quest kamar bayi",
        "QUEST_BABYROOM_QUESTCOMPLETEDCOUNT" to "Jumlah quest kamar bayi selesai",
        "QUEST_CHILDGROWTH" to "Quest pertumbuhan anak",
        "QUEST_CHILDSCHOOL" to "Quest sekolah anak",
        "QUEST_COMMON" to "Quest umum",
        "QUEST_DAILY" to "Quest harian",
        "QUEST_DAILY_QUESTCOMPLETEDCOUNT" to "Jumlah quest harian selesai",
        "QUEST_GUIDANCE" to "Quest panduan",
        "QUEST_NGIDAM" to "Quest ngidam",
        "QUEST_NGIDAM_QUESTCOMPLETEDCOUNT" to "Jumlah quest ngidam selesai",
        "QUEST_SECONDDATE" to "Quest kencan kedua",
        "RECEIVED_SANTA_GIFT" to "Sudah menerima hadiah Santa",
        "REFRIGATOR_ITEM" to "Item kulkas",
        "REFRIGATOR_ITEM_EXPIRED" to "Item kulkas kedaluwarsa",
        "REFRIGATOR_ITEM_LOCKED" to "Item kulkas terkunci",
        "REFRIGATOR_ITEM_WARUNG" to "Item kulkas warung",
        "REFRIGATOR_ITEM_WARUNG_EXPIRED" to "Item kulkas warung kedaluwarsa",
        "REFRIGATOR_UNIT" to "Unit kulkas",
        "REINDEER_UNLOCKED" to "Rusa terbuka",
        "REMIND_BUY_AUTOSAVE" to "Pengingat beli autosave",
        "RENTAL_SHOP_DAY" to "Hari toko sewa",
        "RENTAL_SHOP_QUEST_STATUS" to "Status quest toko sewa",
        "REVENUE" to "Pendapatan",
        "SAVE_TITLE" to "Judul save",
        "SCHEDULED_FOR_MARRIED" to "Terjadwal menikah",
        "SCHEDULER_FOR_MARRIED_NEXT_WEEK" to "Jadwal menikah minggu depan",
        "SECOND_DATE_QUEST_STATUS" to "Status quest kencan kedua",
        "SOUND_STATE" to "Status suara",
        "STARTER_OFFER_STATE" to "Status penawaran starter",
        "STARTER_OFFER_STATE2" to "Status penawaran starter 2",
        "STARTER_OFFER_TIMEDATA" to "Data waktu penawaran starter",
        "STARTER_OFFER_TIMEDATA2" to "Data waktu penawaran starter 2",
        "STARTER_OFFER_TIMELEFT" to "Sisa waktu penawaran starter",
        "STARTER_OFFER_TIMELEFT2" to "Sisa waktu penawaran starter 2",
        "STORY_JOKOASIH" to "Cerita Jokoasih",
        "STRGAINTODAY" to "Gain kekuatan hari ini",
        "SURPRISEEGGBOUGHT" to "Telur kejutan sudah dibeli",
        "SV_FISHING_DAILY_BAIT_TICK" to "Tick umpan harian memancing",
        "SV_FISHING_PEARLS" to "Mutiara memancing",
        "SV_FISHING_RET_DAY_IDX" to "Indeks hari kembali memancing",
        "SV_FISHING_RET_LAST_DAY" to "Hari terakhir kembali memancing",
        "SV_FISHING_SAVE" to "Save memancing",
        "SV_FISHING_STORY" to "Cerita memancing",
        "SV_FISHING_TITLE" to "Judul memancing",
        "SaveTime" to "Waktu save",
        "TEH_IMAS_GRIEVING_GIFT_OWNED" to "Hadiah duka Teh Imas yang dimiliki",
        "TILTSENSOR_ON" to "Sensor miring aktif",
        "TOILET_COUNT" to "Jumlah ke toilet",
        "TOKEN_CLAIM_STATE" to "Status klaim token",
        "TOMORROW_CHILD_ABILITY" to "Kemampuan anak besok",
        "TOTAL_ADS_WATCHED" to "Total iklan ditonton",
        "TOTAL_LOGIN_DAYS" to "Total hari login",
        "TRIAL_CUPBOARD_INSTANT_STATUS" to "Status trial lemari instan",
        "TRIAL_CUPBOARD_START_DATE" to "Tanggal mulai trial lemari",
        "TRIAL_JUAL_INSTANT_STATUS" to "Status trial jual instan",
        "TRIAL_JUAL_INSTANT_TIME_TRIGGERED" to "Waktu trigger trial jual instan",
        "TUTORIAL_COMPLETED" to "Tutorial selesai",
        "TUTORIAL_DAILY_REWARD" to "Tutorial hadiah harian",
        "TUTORIAL_READ" to "Tutorial dibaca",
        "TUTORIAL_SLEEP" to "Tutorial tidur",
        "UNLISTEDEXTRANPCDAILYQUESTS" to "Quest harian NPC ekstra tak terdaftar",
        "UNLISTEDEXTRANPCQUESTS" to "Quest NPC ekstra tak terdaftar",
        "UNLOCKEDVILLAGEBUILDINGS" to "Bangunan desa terbuka",
        "USENEWDAYCHANGE" to "Pakai pergantian hari baru",
        "USINGVEHICLE" to "Menggunakan kendaraan",
        "USING_COUPON_HISTORY" to "Riwayat pakai kupon",
        "UTILITYBILLISPAID" to "Tagihan utilitas dibayar",
        "UTILITYBILLTOBEPAID" to "Tagihan utilitas harus dibayar",
        "UnipinReady" to "Unipin siap",
        "UnityVersion" to "Versi Unity",
        "WEDANG_RONDE_KEYS" to "Kunci wedang ronde",
        "WEEKLY_DEBT_PAID" to "Hutang mingguan dibayar",
        "WIAP_20" to "Arti belum diketahui",
        "WIAP_21" to "Arti belum diketahui",
        "WIAP_22" to "Arti belum diketahui",
        "WIFEROOM_COMPLETE" to "Kamar istri selesai",
        "WIFEROOM_LEVEL" to "Level kamar istri",
        "WIFEROOM_TYPE" to "Tipe kamar istri",
        "WIFE_BUSINESS_INCOME" to "Pendapatan bisnis istri",
        "WIFE_BUSINESS_ITEMS_HAVE_REWARDS" to "Item bisnis istri ada hadiah",
        "WIFE_BUSINESS_ITEMS_REMAIND_DAY" to "Sisa hari item bisnis istri",
        "WIFE_BUSINESS_ITEMS_WILL_GET" to "Item bisnis istri yang akan didapat",
        "WIFE_BUSINESS_LEAVE_WORK" to "Istri cuti kerja",
        "WIFE_BUSINESS_LEVEL_PASS" to "Level bisnis istri lolos",
        "WIFE_COSTUMES" to "Kostum istri",
        "WIFE_HASBABY" to "Istri punya bayi",
        "WIFE_ID" to "ID istri",
        "WIFE_LATE_COMPLAIN_STATUS" to "Status komplain istri terlambat",
        "WIFE_PREGNANTLEVEL" to "Level kehamilan istri",
        "WIFE_PREGNANTQUESTSEED" to "Seed quest hamil istri",
        "WIFE_SKILL" to "Skill istri",
        "WIFE_SKILL_XP" to "XP skill istri",
        "WIFE_SkillGainToday" to "Gain skill istri hari ini",
        "WIFE_WANTTOHAVEBABY" to "Istri ingin punya bayi",
        "WIFE_WANTTOHAVEBABYALERTTOPLAYERCOUNT" to "Jumlah peringatan istri ingin bayi",
        "couponTransactionStamps" to "Stempel transaksi kupon",
        "dailyRewardCycleEndTicks" to "Tick akhir siklus hadiah harian",
        "dailyRewardCycleRewardsJson" to "JSON hadiah siklus harian",
        "dailyRewardCycleStartTicks" to "Tick awal siklus hadiah harian",
        "dailyRewardRewardsCollectionName" to "Nama koleksi hadiah harian",
        "lastKurbanRewardDate" to "Tanggal hadiah kurban terakhir",
        "lastLoginDayTracked" to "Hari login terakhir yang dilacak",
        "lastLoginRewardDate" to "Tanggal hadiah login terakhir",
        "listBirthDayNPCStatus" to "Daftar status ulang tahun NPC",
        "moveBackSceneAfterSave" to "Scene kembali setelah save",
        "saveTitle" to "Judul save",
        // --- Pocong Outbreak (v1.7.0 + v1.7.1): 48 key top-level, "Yakin" ---
        // Sumber:
        // (pemetaan dari save ASLI + analisis kode game).
        // v1.7.0: 18 label. v1.7.1: +30 label dari analisis kode, dan
        // 2 koreksi: `aifnefnis` "1.7.0.1" adalah VERSI DATA SAVE (bukan
        // versi aplikasi — aplikasi terpasang 1.6.3.6/code 43), dan
        // `auhfenyefs`/`akfbnefes` BUKAN koin/diamond (dugaan v1 yang
        // terbantahkan kode): koin = `yhuefadefe`, diamond =
        // `ukesfhidas`; `auhfenyefs` = elapsed realtime saat save,
        // `akfbnefes` = total detik bermain.
        // Key "Kemungkinan" (`auhfbasss`, `sunbktti`) dan "Belum
        // diketahui" (`afnueafhis`, `uabfeyafh2..6`) SENGAJA tidak
        // diberi label: arti yang belum pasti tidak boleh tampil
        // sebagai fakta.
        // `luhfnseifo` (ID pemain) berlabel, tapi nilainya disamarkan
        // di daftar (lihat MainActivity) — token pemain jangan tampil
        // utuh di UI.
        "aifnefnis" to "Versi data save",
        "ldraunbgc" to "Bahasa",
        "uahfeyadse" to "Tanggal",
        "luhfnseifo" to "ID pemain",
        "aufheidkds" to "Timestamp regen energy berikutnya",
        "fuhayfetsas" to "Waktu save (timestamp)",
        "svteircski" to "Penanda save",
        "eusghsfss" to "Slot equipment terpasang",
        "aufesufsde" to "Senjata aktif/terpilih",
        "ueshfad" to "Daftar senjata dimiliki",
        "aifneyuadsag" to "Chest/bundle",
        "aufhysefasce" to "Rekor level (waktu/skor + bintang)",
        "aufhysefasce2" to "Rekor level (waktu/skor + bintang)",
        "dmnaiislosyi" to "Daftar misi + hadiah",
        "erojandfasrs" to "Progres level",
        "allfeufs" to "Slot (10 slot)",
        "auwfhaujiss" to "Item/achievement berkode",
        "zbpsatatlaezz" to "State boss/event",
        // --- Pocong Outbreak (v1.7.1): +30 label dari analisis kode ---
        "yhuefadefe" to "Uang (koin)",
        "ukesfhidas" to "Diamond",
        "fakuefhsuf" to "Energy",
        "ajlfilefd" to "Nomor hari",
        "auhgenyfas" to "Pocong tajir tersedia",
        "whfaufefe" to "Nomor stage",
        "akfbnefes" to "Total waktu bermain (detik)",
        "auhfenyefs" to "Elapsed realtime saat save (ms)",
        "afbefhaife" to "Sisa waktu hadiah harian (detik)",
        "aufheysade" to "Sisa waktu stiker WA (detik)",
        "sghujisfe" to "Volume efek suara (SFX)",
        "uahfbeyasd" to "Volume musik latar (BGM)",
        "aufhafyeus2" to "Jumlah roulette tersedia",
        "sukghuss" to "Jumlah video tersedia",
        "aykgbefa" to "Rekor wave endless tertinggi",
        "aygfbefyaw" to "Jumlah kill endless",
        "akufnede" to "Delay mode Pojir (detik)",
        "akufhaeyfa" to "Perlu kasih beta",
        "hansufesoas" to "Perlu restart story",
        "uafyfeas" to "Sudah beli Tako",
        "aufhneuas" to "Tampilkan notifikasi",
        "bsatottrley" to "Sudah story BusterBot",
        "afyaekdues2" to "Flag BusterBot bug check",
        "sejfsejsd" to "Pernah sign-in Google",
        "iahfnyefgs" to "Hari terakhir klaim target",
        "lgaisftt" to "Hari terakhir klaim hadiah harian",
        "lvearssti" to "Versi terakhir klaim stiker WA",
        "nbltaspiba" to "Jumlah beli battle pass",
        "fhueasije" to "Daftar upgrade fortress dimiliki",
        "aijaefyss" to "Daftar upgrade fortress dipasang",
        // --- Truckers of Europe 3 (v1.8.0): label dari nama key JSON
        // game itu sendiri (truk/garasi/roda di nilai string PlayerPrefs
        // yang sudah di-URL-decode) — bukan tebakan arti, hanya
        // terjemahan nama field-nya. Arti field angka yang tidak jelas
        // (mis. Bbmk02xd03ww1) tetap tanpa label.
        "Brand" to "Merek",
        "Year" to "Tahun",
        "Value" to "Nilai",
        "GarageID" to "ID garasi",
        "DriverID" to "ID sopir",
        "Chassis" to "Sasis",
        "ChassisName" to "Nama sasis",
        "Cabin" to "Kabin",
        "Name" to "Nama",
        "Capacity" to "Kapasitas",
        "MaxCapacity" to "Kapasitas maks",
        "Available" to "Tersedia",
        "Torque" to "Torsi",
        "Hp" to "Tenaga (HP)",
        "Rpm" to "RPM",
        "Axles" to "Sumbu roda",
        "ChasisLength" to "Panjang sasis",
        "Accessories" to "Aksesori",
        "Color" to "Warna",
        "WheelData" to "Data roda",
        "Details" to "Detail",
        "Type" to "Tipe",
        "Tyre" to "Ban",
        "Selected" to "Dipilih",
        "ColorMiddle" to "Warna tengah",
        "ColorFrame" to "Warna frame",
        "MetallicMiddle" to "Metallic tengah",
        "MetallicFrame" to "Metallic frame",
        // --- 2048 (Androbaby v3.4): label dari nama key save itu
        // sendiri + arti yang TERBUKTI dari smali MainActivity.save/
        // load dan MainGame. Kunci sel papan
        // ("<x> <y>", "undo<x> <y>") dinamis — labelnya dari pola di
        // labelFor, bukan dari peta ini. ("score" sudah ada di atas
        // dengan label yang sama, "Skor" — tidak diulang di sini.)
        "high score temp" to "Skor tertinggi",
        "undo score" to "Skor sebelum undo",
        "can undo" to "Undo tersedia",
        "game state" to "Status game",
        "undo game state" to "Status game sebelum undo",
        "width" to "Lebar papan",
        "height" to "Tinggi papan",
        // --- Servis Jaya: Bengkel Simulator (v1.9.0): nama key JSON
        // game itu sendiri (Godot/C#) — arti dari nama field,
        // terverifikasi dari save asli yang ter-decrypt.
        // Semua 20 field top-level.
        "Version" to "Versi format save",
        "Day" to "Hari ke-",
        "Money" to "Uang",
        "Level" to "Level bengkel",
        "Xp" to "XP bengkel",
        "Reputation" to "Reputasi bengkel",
        "Minute" to "Menit waktu game",
        "Inventory" to "Inventaris (per item)",
        "ToolLevels" to "Level alat (per alat)",
        "Upgrades" to "Upgrade yang dibeli",
        "Tickets" to "Tiket servis",
        "Pickups" to "Barang diambil/diantar",
        "NextTicketNo" to "Nomor tiket berikutnya",
        "NextCustomerId" to "ID pelanggan berikutnya",
        "TotalIncome" to "Total pendapatan",
        "TotalServed" to "Total pelanggan dilayani",
        "PlaySeconds" to "Lama bermain (detik)",
        "Seed" to "Seed acak save",
        "Rintisan" to "Mode rintisan (usaha baru)",
        "Difficulty" to "Tingkat kesulitan",
        // --- PC Simulator (v1.10.0): nama key JSON game itu sendiri
        // (Unity/C#) — arti dari nama field, terverifikasi dari save
        // asli yang ter-decrypt.
        // 12 field gameData + 3 field content.
        "version" to "Versi game",
        "roomName" to "Nama ruangan/scene",
        "coin" to "Koin",
        "room" to "ID ruangan",
        "gravity" to "Gravitasi aktif",
        "hardcore" to "Mode hardcore",
        "playtime" to "Lama bermain (detik)",
        "temperature" to "Suhu ruangan",
        "ac" to "AC menyala",
        "light" to "Lampu menyala",
        "sign" to "Teks papan nama",
        "icon" to "Ikon scene (base64 PNG)",
        "playerData" to "Posisi pemain",
        "itemData" to "Daftar item terpasang",
        "gtaSaveName" to "Nama save GTA SA",
        "gtaLastMission" to "Misi terakhir GTA SA",
        "gtaMoney" to "Uang GTA SA",
        "gtaInfiniteRun" to "Lari tak terbatas",
        "gtaFastReload" to "Isi peluru cepat",
        "gtaFireproof" to "Tahan api",
        "gtaMaxArmor" to "Armor maksimum",
        "scPlayerName" to "Nama pemain SimCity",
        "scLevel" to "Level pemain SimCity",
        "scXp" to "XP level berjalan SimCity",
        "scHappiness" to "Kebahagiaan kota SimCity",
        "scPopulation" to "Populasi kota SimCity",
        "scCapacity" to "Kapasitas populasi SimCity",
        "scSimoleons" to "Simoleons SimCity",
        "scSimCash" to "SimCash SimCity",
        "scGoldenKeys" to "Kunci emas SimCity",
        "scPlatinumKeys" to "Kunci Platinum SimCity",
        "scGoldenTickets" to "Tiket Emas SimCity",
        "scVuPoints" to "Poin Vu SimCity",
        "scLightTokens" to "Token Cahaya SimCity",
        "scMayorPassPoints" to "Poin Pas Wali Kota SimCity",
        "scNeoSimoleons" to "Neo Simoleons SimCity",
        "scCityName" to "Nama kota SimCity",
        "scBio" to "Bio pemain SimCity",
        "scPlayerId" to "ID Akun SimCity",
        "scComPoints" to "Poin Kontes Wali Kota SimCity",
        "scWarPoints" to "Poin Perang SimCity",
        "scene" to "Data scene (lift dll.)",
    )

    /** Kunci sel papan 2048: "<x> <y>" = nilai tile di posisi (x, y). */
    private val CELL_KEY = Regex("""^(\d+) (\d+)$""")

    /** Kunci penghitung musiman generik SimCity (v1.38.0): "scCounter/<id record f101>". */
    private val SC_COUNTER_KEY = Regex("""^scCounter/(.+)$""")

    /** Label field Bus Company Manager: "busco/<field>". */
    private val BUSCO_LABELS: Map<String, String> = mapOf(
        "busco/cash" to "Cash perusahaan (Rp) — saldo utama",
        "busco/reputation" to "Reputasi perusahaan (skala 0–5)",
        "busco/garageLevel" to "Level garasi",
        "busco/companyName" to "Nama perusahaan",
        "busco/minute" to "Menit waktu game (mentah) — menggeser jadwal; hari = minute/1440 + 1",
        "busco/openingCash" to "Modal awal tercatat (Rp) — catatan pembuka, bukan saldo",
        "busco/info/hari" to "Hari berjalan (turunan menit — hanya-lihat)",
        "busco/info/armada" to "Ringkasan armada & staf (hanya-lihat)",
    )

    /** Label entri info Cooking Fever: "cooking/<field>". */
    private val COOKING_LABELS: Map<String, String> = mapOf(
        "cooking/jenis" to "Jenis berkas Cooking Fever (hanya-lihat)",
        "cooking/ukuran" to "Ukuran berkas Cooking Fever (byte, hanya-lihat)",
        "cooking/segel" to "Segel Gear Cooking Fever — ketiga cek muat game (hanya-lihat)",
        "cooking/blok" to "Blok lokasi terpetakan Cooking Fever (hanya-lihat)",
        "cooking/pasangan" to "Berkas pasangan slot Cooking Fever (disinkronkan identik, hanya-lihat)",
        "cooking/levelAkun" to "Level Akun Cooking Fever (TERBUKTI — bisa diedit, baca peringatannya)",
        "cooking/status" to "Status editor Cooking Fever (hanya-lihat)",
    )

    /** Label entri Orang Susah Simulator: "os/<field>". */
    private val ORANGSUSAH_LABELS: Map<String, String> = mapOf(
        "os/info/jenis" to "Jenis berkas Orang Susah Simulator (hanya-lihat)",
        "os/info/pemilik" to "Pemilik save Orang Susah (id akun Play Games, hanya-lihat)",
        "os/info/ukuran" to "Ukuran berkas Orang Susah (byte, hanya-lihat)",
        "os/info/riwayat" to "Riwayat kematian lintas-run (hanya-lihat)",
        "os/info/showroom" to "Ringkasan kredit showroom (hanya-lihat — semantik belum terbukti)",
        "os/info/gameSeconds" to "Waktu game berjalan (detik, hanya-lihat — konteks masa aktif Batu Bacan)",
        "os/info/id" to "Id kwitansi bantuan tertunda (hanya-lihat)",
        "os/money" to "Uang (Rp) — saldo tunggal Orang Susah",
        "os/halalIncome" to "Total penghasilan halal seumur run (penghitung, bukan saldo terpisah)",
        "os/haramIncome" to "Total penghasilan haram seumur run (penghitung, bukan saldo terpisah)",
        "os/theftIncome" to "Total hasil copetan seumur run (penghitung)",
        "os/nickname" to "Nama panggilan pemain — Orang Susah",
        "os/vitals/hp" to "HP (0–150) — Orang Susah",
        "os/vitals/energy" to "Energi (0–100) — Orang Susah",
        "os/vitals/hunger" to "Lapar (0–100) — Orang Susah",
        "os/vitals/hydration" to "Hidrasi (0–100) — Orang Susah",
        "os/vitals/stamina" to "Stamina (0–100) — Orang Susah",
        "os/debt" to "Utang kontrakan berjalan (Rp) — Orang Susah",
        "os/requiredPayment" to "Tagihan kontrakan yang harus dibayar (Rp) — Orang Susah",
        "os/phase" to "Fase kontrakan 0–7 (PERCOBAAN — kombinasi dengan jadwal tagihan dibaca Ratna)",
        "os/utang/warteg" to "Utang Warteg (Rp) — Orang Susah",
        "os/utang/padang" to "Utang Warteg Padang (Rp) — Orang Susah",
        "os/utang/residentialWarteg" to "Utang Warteg Perumahan (Rp) — Orang Susah",
        "os/utang/highwayWarteg" to "Utang Warteg Jalan Raya (Rp) — Orang Susah",
        "os/utang/ngojekWarteg" to "Utang Warteg Ngojek (Rp) — Orang Susah",
        "os/utang/kelontong" to "Utang Warung Kelontong (Rp, maks 50.000) — Orang Susah",
        "os/utang/fuelCredit" to "Utang SPBU / bahan bakar (Rp, maks 50.000) — Orang Susah",
        "os/utang/workshop" to "Utang Bengkel (Rp) — Orang Susah",
        "os/utang/phoneDebt" to "Utang HP (Rp) — Orang Susah",
        "os/pinjol/stage" to "Tahap Pinjol 0–7 (7 = Lunas; ubah tahap mentah = PERCOBAAN, pakai tombol Pinjol Lunas untuk jalur aman)",
        "os/pinjol/installmentsPaid" to "Angsuran Pinjol terbayar (0–4) — Orang Susah",
        "os/pinjol/feeDays" to "Hari biaya Pinjol berjalan — Orang Susah",
        "os/phoneCredit/total" to "Total kredit HP (Rp) — cicilan berjalan, bukan utang warung",
        "os/phoneCredit/paidInstallments" to "Cicilan kredit HP terbayar — Orang Susah",
        "os/batuBacanExpiresAt" to "Batu Bacan aktif sampai (detik game; PERCOBAAN)",
        "os/duelWins" to "Kemenangan duel pejalan kaki (≥10 = gelar Jagoan Wilayah) — Orang Susah",
        "os/titleCreditLocations" to "Bitmask lokasi kredit gelar duel — Orang Susah",
        "os/polisi/caughtPickpocket" to "Status tertangkap copet (PERCOBAAN — pakai tombol Bersihkan Status Polisi untuk membersihkan semuanya sekaligus)",
        "os/pendingAmount" to "Jumlah kwitansi bantuan tertunda (Rp; PERCOBAAN — klaim divalidasi alur iklan)",
        "os/pref/effects" to "Volume efek suara 0–1 — Orang Susah",
        "os/pref/music" to "Volume musik 0–1 — Orang Susah",
        "os/pref/hideFight" to "Sembunyikan adegan duel — Orang Susah",
        "os/pref/hidePocongFight" to "Sembunyikan adegan duel pocong — Orang Susah",
        "os/pref/hidePakOgahTutorial" to "Sembunyikan tutorial Pak Ogah — Orang Susah",
    )

    /** Kunci rokok Orang Susah (dinamis): "os/rokok/<indeks produk>". */
    private val OS_ROKOK_KEY = Regex("""^os/rokok/(\d+)$""")

    /** Kunci kuantitas item Orang Susah (dinamis): "os/item/<id>". */
    private val OS_ITEM_KEY = Regex("""^os/item/(.+)$""")

    /** Kunci saldo CURR OTR 2 (v1.42.0): "otr/curr/<slot>" — nama slot dari OtrSave.CURR_SLOT_NAMES. */
    private val OTR_CURR_KEY = Regex("""^otr/curr/(\d+)$""")

    /** Label kunci terstruktur EC2 (v1.44.0) — nama plaintext hasil decrypt Ec2Save. */
    private val EC2_LABELS: Map<String, String> = mapOf(
        "EC2_PROFILE_NEW" to "Profil EC2 (User: gold, ruby, premium, item eksklusif)",
        "EC2_CLOUD_ALL_DATA" to "Bundel cloud EC2 (cermin profil, hero, inventaris)",
        "EC2_HERO_NEW" to "Data hero EC2 (level, EXP, STR/INT/DEX/AGI/VIT, equipment)",
        "EC2_INVENTORY_EQ" to "Inventaris EC2: equipment",
        "EC2_INVENTORY_MATS" to "Inventaris EC2: material",
        "EC2_INVENTORY_CONSUM" to "Inventaris EC2: consumable",
        "EC2_INVENTORY_KEYS" to "Inventaris EC2: item kunci",
        "EC2_INVENTORY_RUNES" to "Inventaris EC2: rune",
        "EC2_INVENTORY_PETS" to "Inventaris EC2: pet",
        "EC2_STORAGE_EQ" to "Penyimpanan (storage) equipment EC2",
        "ec2journal/info" to "Info jurnal offline EC2 (akun, versi jurnal, saldo Latest)",
        "ec2journal/bundle" to "Bundel state EC2 di jurnal offline (userData, hero, inventaris) — sumber muat game",
    )

    /** Label entri Plants vs. Zombies 2: "pvz2/...". */
    private val PVZ2_LABELS: Map<String, String> = mapOf(
        "pvz2/info/ukuran" to "Ukuran berkas PvZ 2 (byte, hanya-lihat)",
        "pvz2/info/jenis" to "Jenis berkas PvZ 2 (hanya-lihat)",
        "pvz2/info/nama" to "Nama profil PvZ 2 (hanya-lihat)",
        "pvz2/info/uid" to "Id profil PvZ 2 (hanya-lihat)",
        "pvz2/info/petaTerakhir" to "Level terakhir dimainkan PvZ 2 menurut profil (hanya-lihat)",
        "pvz2/curr/c" to "Koin — PvZ 2 (profil pp.dat)",
        "pvz2/curr/g" to "Permata — PvZ 2 (profil pp.dat)",
        "pvz2/curr/t" to "Gauntlet — PvZ 2 (profil pp.dat)",
        "pvz2/curr/m" to "Mint — PvZ 2 (profil pp.dat)",
        "pvz2/curr/pf" to "Bahan Bakar Penny — PvZ 2 (profil pp.dat)",
        "pvz2/curr/pt" to "Perk — PvZ 2 (profil pp.dat)",
        "pvz2/info/kontainerGlobal" to "Kontainer unlock PvZ 2 ada di global_save_data (hanya-lihat)",
        "pvz2/info/indeksProfil" to "Indeks profil PvZ 2 (hanya-lihat)",
        "pvz2/info/levelTerakhir" to "Level terakhir dimainkan PvZ 2 (hanya-lihat)",
        "pvz2/info/tanamanTerakhir" to "Tanaman terakhir diperoleh PvZ 2 (hanya-lihat)",
        "pvz2/info/tanamanGlobal" to "m_unlockedPlants global PvZ 2 (hanya-lihat)",
        "pvz2/info/fitur" to "m_unlockedGameFeatures PvZ 2 (hanya-lihat)",
        "pvz2/info/gerbang" to "m_unlockedMapGates PvZ 2 (hanya-lihat)",
        "pvz2/info/pembelian" to "Transaksi non-consumable PvZ 2 — receipt server (hanya-lihat)",
    )

    /** Kunci level tanaman PvZ 2 (dinamis per id tanaman): "pvz2/plant/<id>". */
    private val PVZ2_PLANT_KEY = Regex("""^pvz2/plant/(\d+)$""")

    /** Kunci paket biji PvZ 2 (dinamis per id tanaman): "pvz2/seed/<id>". */
    private val PVZ2_SEED_KEY = Regex("""^pvz2/seed/(\d+)$""")

    /** Kunci mastery PvZ 2 (dinamis per id tanaman): "pvz2/mastery/<id>". */
    private val PVZ2_MASTERY_KEY = Regex("""^pvz2/mastery/(\d+)$""")

    /** Kunci jumlah powerup PvZ 2 (dinamis per nama): "pvz2/power/<nama>". */
    private val PVZ2_POWER_KEY = Regex("""^pvz2/power/(.+)$""")

    /** Kunci info progres dunia PvZ 2 (dinamis per WorldID): "pvz2/info/world/<id>". */
    private val PVZ2_WORLD_KEY = Regex("""^pvz2/info/world/(\d+)$""")

    /** Label entri data CDN PvZ 2: "pvzc/...". */
    private val PVZC_LABELS: Map<String, String> = mapOf(
        "pvzc/info/ukuran" to "Ukuran berkas CDN PvZ 2 (byte, hanya-lihat)",
        "pvzc/info/jenis" to "Jenis berkas data CDN PvZ 2 (hanya-lihat)",
        "pvzc/mastery/cap" to "Batas mastery global — PvZ 2 (PlantMastery CDN)",
    )

    /** Kunci info per tanaman CDN: "pvzc/(levels|props)/<alias>/info". */
    private val PVZC_INFO_KEY = Regex("""^pvzc/(levels|props)/([^/]+)/info$""")

    /** Kunci kurva LevelXP CDN: "pvzc/levels/<alias>/xp/<i>". */
    private val PVZC_XP_KEY = Regex("""^pvzc/levels/([^/]+)/xp/(\d+)$""")

    /** Kunci skalar PlantLevels CDN: "pvzc/levels/<alias>/(cap|spc)". */
    private val PVZC_LEVEL_SCALAR_KEY = Regex("""^pvzc/levels/([^/]+)/(cap|spc)$""")

    /** Kunci statistik dasar CDN: "pvzc/props/<alias>/(cost|hp|cd|scd)". */
    private val PVZC_PROP_KEY = Regex("""^pvzc/props/([^/]+)/(cost|hp|cd|scd)$""")

    /** Kunci kurva mastery CDN: "pvzc/mastery/(xp|coins)/<i>". */
    private val PVZC_MASTERY_KEY = Regex("""^pvzc/mastery/(xp|coins)/(\d+)$""")

    /** "Nama (id N)" untuk alias CDN; alias saja bila pemetaan tak terbukti. */
    private fun pvzcPlantLabel(alias: String): String {
        val name = Pvz2Plants.nameOfAlias(alias)
        val id = Pvz2Plants.idOfAlias(alias)
        return if (name != null && id != null) "$name (id $id)" else alias
    }

    /** Kunci sel undo 2048: "undo<x> <y>" = nilai tile undo di (x, y). */
    private val UNDO_CELL_KEY = Regex("""^undo(\d+) (\d+)$""")

    /** Key nama cabang (§B) — dipakai untuk mengenali objek cabang. */
    val CABANG_KEYS: Set<String> = setOf(
        "laeiga2fsa", "83jdawdkmd", "8q2rjolfqf", "9qi2qfmkas", "q92rkmcslc",
        "174inksadf", "7has23qsds", "cmq932feas", "57qwdasgsd", "q2rkqdasff",
        "18fildafgs", "q83ruqmdas", "5awduhkasd", "a8wfjaliss", "31rnkamsaj",
        "13jmsrnaka", "41murbsm1a", "47ln1547", "f73r5y50", "4tlryatns1", "4ln1ts47",
    )

    /** Deskripsi untuk key, atau null bila key tidak dipetakan. */
    fun labelFor(key: String): String? {
        LABELS[key]?.let { return it }
        BUSCO_LABELS[key]?.let { return it }
        COOKING_LABELS[key]?.let { return it }
        ORANGSUSAH_LABELS[key]?.let { return it }
        PVZ2_LABELS[key]?.let { return it }
        // Level tanaman PvZ 2 (dinamis per id —
        // id internal urutan Almanak).
        val pvz2Plant = PVZ2_PLANT_KEY.matchEntire(key)
        if (pvz2Plant != null) {
            return "Level tanaman id ${pvz2Plant.groupValues[1]} — PvZ 2 (lewat Mode Edit Level)"
        }
        // Paket biji PvZ 2 (dinamis per id).
        val pvz2Seed = PVZ2_SEED_KEY.matchEntire(key)
        if (pvz2Seed != null) {
            return "Paket biji tanaman id ${pvz2Seed.groupValues[1]} — PvZ 2"
        }
        // Mastery PvZ 2 (dinamis per id).
        val pvz2Mastery = PVZ2_MASTERY_KEY.matchEntire(key)
        if (pvz2Mastery != null) {
            return "Mastery tanaman id ${pvz2Mastery.groupValues[1]} — PvZ 2"
        }
        // Jumlah powerup PvZ 2 (dinamis per nama).
        val pvz2Power = PVZ2_POWER_KEY.matchEntire(key)
        if (pvz2Power != null) {
            return "Jumlah powerup ${pvz2Power.groupValues[1]} — PvZ 2"
        }
        // Info progres dunia PvZ 2 (dinamis per WorldID).
        val pvz2World = PVZ2_WORLD_KEY.matchEntire(key)
        if (pvz2World != null) {
            val w = Pvz2Save.WORLDS.firstOrNull { it.id == pvz2World.groupValues[1].toInt() }
            return "Progres dunia ${w?.name ?: pvz2World.groupValues[1]} — PvZ 2 (hanya-lihat)"
        }
        PVZC_LABELS[key]?.let { return it }
        // Data CDN PvZ 2 (push95): label memuat nama
        // tampil game + id internal + alias CDN.
        val pvzcInfo = PVZC_INFO_KEY.matchEntire(key)
        if (pvzcInfo != null) {
            val alias = pvzcInfo.groupValues[2]
            val kind = if (pvzcInfo.groupValues[1] == "levels") "PlantLevels" else "PlantProperties"
            return "${pvzcPlantLabel(alias)} — $kind CDN PvZ 2 (hanya-lihat)"
        }
        val pvzcXp = PVZC_XP_KEY.matchEntire(key)
        if (pvzcXp != null) {
            val i = pvzcXp.groupValues[2].toInt()
            return "${pvzcPlantLabel(pvzcXp.groupValues[1])} — paket naik Lv.${i + 1}→${i + 2} (PlantLevels CDN)"
        }
        val pvzcScalar = PVZC_LEVEL_SCALAR_KEY.matchEntire(key)
        if (pvzcScalar != null) {
            val what = if (pvzcScalar.groupValues[2] == "cap") "batas level (LevelCap)" else "paket buka (SeedPacketCost)"
            return "${pvzcPlantLabel(pvzcScalar.groupValues[1])} — $what (PlantLevels CDN)"
        }
        val pvzcProp = PVZC_PROP_KEY.matchEntire(key)
        if (pvzcProp != null) {
            val what = when (pvzcProp.groupValues[2]) {
                "cost" -> "biaya matahari (Cost)"
                "hp" -> "Toughness/HP dasar (Hitpoints)"
                "cd" -> "isi ulang detik (PacketCooldown)"
                else -> "isi ulang awal detik (StartingCooldown)"
            }
            return "${pvzcPlantLabel(pvzcProp.groupValues[1])} — $what (PlantProperties CDN)"
        }
        val pvzcMastery = PVZC_MASTERY_KEY.matchEntire(key)
        if (pvzcMastery != null) {
            val i = pvzcMastery.groupValues[2].toInt()
            val what = if (pvzcMastery.groupValues[1] == "xp") "paket" else "koin"
            return "Mastery M${i + 1} — biaya $what (PlantMastery CDN)"
        }
        // Rokok Orang Susah (dinamis per indeks produk).
        val osRokok = OS_ROKOK_KEY.matchEntire(key)
        if (osRokok != null) {
            return "Batang rokok produk ke-${osRokok.groupValues[1].toInt() + 1} — Orang Susah"
        }
        // Kuantitas item Orang Susah (dinamis per id katalog).
        val osItem = OS_ITEM_KEY.matchEntire(key)
        if (osItem != null) {
            val id = osItem.groupValues[1]
            return "Kuantitas item: ${OrangSusahSave.itemDisplayName(id)} ($id) — Orang Susah"
        }
        // Kunci sel papan 2048 (dinamis, tidak ada di peta statis):
        // posisi (x, y) di Grid.field / undoField — terbukti dari
        // save/load yang membangun kunci dari indeks loop x, y.
        val cell = CELL_KEY.matchEntire(key)
        if (cell != null) return "Tile di (${cell.groupValues[1]}, ${cell.groupValues[2]})"
        val undo = UNDO_CELL_KEY.matchEntire(key)
        if (undo != null) return "Tile undo di (${undo.groupValues[1]}, ${undo.groupValues[2]})"
        val counter = SC_COUNTER_KEY.matchEntire(key)
        if (counter != null) return "Penghitung musiman SimCity: ${counter.groupValues[1]}"
        // Saldo CURR OTR 2 (v1.42.0): nama terbukti per
        // slot dari OtrSave.CURR_SLOT_NAMES; slot tanpa
        // nama tetap generik jujur.
        val otrCurr = OTR_CURR_KEY.matchEntire(key)
        if (otrCurr != null) {
            val slot = otrCurr.groupValues[1].toInt()
            val nm = OtrSave.CURR_SLOT_NAMES[slot]
            return if (nm != null) "$nm — OTR 2"
            else "Currency $slot (belum teridentifikasi) — OTR 2"
        }
        // Kunci terstruktur EC2 (v1.44.0).
        EC2_LABELS[key]?.let { return it }
        return null
    }

    /** True bila key adalah nama cabang (§B). */
    fun isCabang(key: String): Boolean = key in CABANG_KEYS
}
