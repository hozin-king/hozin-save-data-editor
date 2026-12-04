package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream

/**
 * Pvz2Save — codec + model save Plants vs. Zombies 2
 * (game katalog ke-23, push92; perintah Kas 3 Des
 * 19:03 + 20:15 WIB: full feature di bawah aturan
 * risiko umum, level bisa diedit dengan TOMBOL/TOGGLE
 * tersendiri, tombol serapih mungkin).
 *
 * Codec terverifikasi atas berkas profil asli:
 * parse penuh sampai EOF + rakit ulang tanpa edit
 * BYTE-IDENTIK untuk semuanya (gerbang harness JVM
 * push92; port setia parser acuan yang lolos gerbang
 * yang sama).
 *
 * FORMAT (terbukti dari berkas asli):
 * - RTON MENTAH: magic "RTON" + versi u32 LE (1) +
 *  badan objek akar (pasangan kunci/nilai TANPA token
 *  0x85 pembungkus) + trailer 4 byte "DONE". TIDAK
 *  ada bungkus persistor.
 * - Token RTON: sejak push97 parser mendukung
 *  SELURUH tabel 40 token (diekstrak
 *  dari pembaca/penulis biner game + sensus berkas):
 *  0x90 string literal (varint len, MASUK tabel
 *  string), 0x91 referensi tabel (varint idx),
 *  0x81 string (varint len, TIDAK masuk tabel —
 *  dipakai uid), 0x82 string (dua varint a,b lalu
 *  a byte; satu-satunya kemunculan a==b==9 =
 *  "User Dave"; disimpan apa adanya), 0x85 objek
 *  …0xFF, 0x86 larik (0xFD + varint jumlah, elemen,
 *  0xFE), varint POLOS 0x24/0x25 (int32), 0x44/0x45
 *  (int64), 0x48 (uint64) dan 0x28 (uint32 —
 *  DIPERBAIKI push97: payload 0x28 varint menurut
 *  biner, bukan 1 byte seperti parser lama; §15.3a),
 *  int tetap LE 0x20/0x26 (4B), 0x40 (int64 8B),
 *  0x10 int16 bertanda / 0x12 uint16 tak bertanda
 *  (2B), 0x08 int8 / 0x0A uint8 (1B), float32 0x22,
 *  float64 0x42, 0x46 = uint64 tetap 8 byte (§15.3d:
 *  BUKAN format khusus — nilai "rsid" kebetulan
 *  berisi digit UTF-16LE; dipertahankan mentah
 *  supaya nilai non-angka tidak ditafsirkan),
 *  0x83 RTID + 0x87 blob (payload mentah utuh),
 *  token nol-byte 0x00 false / 0x01 true / 0x09
 *  (bentuk-nol int8, §14) / 0x0B / 0x11 / 0x13 /
 *  0x21 (= angka 0 pada field hitungan) / 0x23 /
 *  0x27 / 0x41 / 0x43 / 0x47 / 0x84 null. Token di
 *  luar tabel ditangani jaring pengaman RawNode
 *  §15.4 (payload verbatim, tulis-balik byte-
 *  identik, diterima hanya bila tepat satu lebar
 *  kandidat membuat sisa berkas ter-parse utuh).
 * - Penulis kanonik game: string yang sudah ada di
 *  tabel selalu ditulis sebagai referensi 0x91 —
 *  penulis di sini meniru persis (terbukti
 *  byte-identik). Angka yang diubah/ditambah editor
 *  ditulis sebagai varint 0x24 (token angka generik
 *  game); simpul yang tidak diubah mempertahankan
 *  token + byte mentah aslinya.
 *
 * PETA BERKAS:
 * - pp.dat / snapshot1.dat / snapshot2.dat =
 *  PlayerInfo (kunci minifikasi): plis = tanaman
 *  dimiliki [{p = id internal urutan Almanak,
 *  l = level BASIS-0 (0 = Lv.1), x = paket biji,
 *  m = mastery (dari 1; 0 = belum ada)}],
 *  pr = powerup [{n, i}], wmed = cermin dunia,
 *  blok profil berisi mata uang TERBUKTI
 *  : c = Koin (save Kas 170),
 *  g = Permata, t = Gauntlet, m = Mint,
 *  pf = Bahan Bakar Penny, pt = Perk.
 *  pp.dat == snapshot2.dat byte-identik pada save
 *  Kas; snapshot1 = keadaan lebih lama (rotasi).
 *  Aturan editor: edit PlayerInfo ditulis IDENTIK
 *  ke ketiga berkas (meniru keadaan konsisten game).
 * - local_profiles = PlayerInfoLocalSaveData:
 *  WorldData [{WorldID, EventData [{EventID,
 *  PlayCount}]}] = progres level per dunia;
 *  LastLevelPlayed, LastPlantObtained, ProfileIndex.
 * - global_save_data = GlobalSaveData:
 *  m_unlockedPlants [], m_unlockedGameFeatures [83],
 *  m_unlockedMapGates [],
 *  m_purchasedNonconsumableTransactions [] —
 *  pada save Kas ketiganya kosong/terbatas dan
 *  tanaman yang benar-benar dimiliki hidup di plis
 *  pp.dat, jadi berkas ini HANYA-LIHAT di editor
 *  (menambah id ke larik-larik ini = fabrikasi:
 *  himpunan id sahnya tidak terbukti).
 * - draper_<id> = DraperSaveData (telemetri iklan/
 *  penawaran), loot<id> = LootSaveData (jadwal
 *  drop loot) — teridentifikasi, bukan target edit.
 * - global_save_data.hash (24 byte): cakupannya
 *  TIDAK bisa ditentukan sesudah uji menyeluruh
 *  (md5/sha1/sha256 atas seluruh/isi berkas dengan
 *  berbagai garam — nihil; tidak ada rujukan
 *  ".hash" di biner game) — editor TIDAK
 *  menyentuhnya; kemungkinan besar penanda
 *  perubahan sinkronisasi cloud kerangka kerja.
 *
 * YANG DIBANGUN (hanya yang terbukti):
 * - Selesaikan level per dunia / semua dunia
 *  (WorldData local_profiles + cermin wmed pp.dat
 *  disinkronkan sesudah simpan oleh MainActivity).
 *  Jumlah level per dunia dari katalog data game
 *  CDN.13.6 (hitungan berkas levels/ per dunia).
 *  WorldID 1 = tutorial dan 2 = egypt TERBUKTI
 *  (5 EventData = 5 berkas tutorial; LastLevelPlayed
 *  egypt2 + tepat 2 EventData); 3..12 mengikuti
 *  urutan perjalanan kanonik PvZ 2 = INDIKASI.
 * - Level tanaman yang DIMILIKI (plis.l): entri per
 *  tanaman (level TAMPIL 1..20, fail-closed) +
 *  tombol massal ke level tampil 10. PERBAIKAN
 *  push93: bedah §10 membuktikan plis.l BASIS-0 —
 *  push92 menulis level tampil langsung (tombol
 *  "level 10" sebenarnya menyetel Lv.11); kini
 *  tersimpan = tampil − 1. Pemetaan id <-> nama
 *  mengikuti tabel internal urutan Almanak §10.4
 *  (12 tanaman Kas terpetakan persis, cabbagepult
 *  = p6 ✓), tetapi label entri tetap nomor id
 *  internal apa adanya.
 * - Mata uang profil pp.dat (push93, TERBUKTI
 *  §10.3): entri per mata uang 0..999.999.999 +
 *  tombol massal. 'tc'/'s'/'zs'/'tp' tetap
 *  INDIKASI — tidak dibangun. LastMintPurchasePrice
 *  TIDAK disentuh (nilai sampah).
 * - Paket biji (plis.x, push93, TERBUKTI §10.5):
 *  entri per tanaman 0..99.999 + tombol "Paket
 *  Cukup Level Maks" memakai kurva LevelXP katalog
 *  (total 5.788 paket Lv.1->20).
 * - Mastery (plis.m, push93, wadah TERBUKTI §10.5):
 *  entri 0..200 yang HANYA bisa disetel bila
 *  tanaman sudah level tampil maksimum (gerbang
 *  fail-closed di build, sesuai panduan komunitas
 *  di §10.8 — mastery tanpa level maks = glitch).
 * - Buka semua tanaman (push93, INDIKASI KUAT ->
 *  tombol PERCOBAAN): tambah entri plis
 *  {p, l:0, x:0, m:0} untuk id internal 1..229
 *  (tabel urutan Almanak §10.4) kecuali id
 *  beta/terhapus + sub-objek (§10.8 butir 4).
 *  Larik 'p' kedua dan m_unlockedPlants TIDAK
 *  disentuh (bukan wadah kepemilikan aktif).
 * - Jumlah powerup (pr.i): semantik jumlah TERBUKTI
 *  sejak bedah §10.7 (id unlock gf {22,23,24,30,34}
 *  cocok persis dengan kelima powerup Kas) — label
 *  PERCOBAAN dicabut push93; risiko server tetap
 *  berlaku seperti semua edit.
 *
 * YANG SENGAJA TIDAK DIBANGUN (tidak ada wadah
 * terbukti — aturan Kas: jangan fabrikasi):
 * - Grup fitur 'gf': wadahnya terbukti (§10.6)
 *  tetapi DILEWATI rilis ini atas perintah.
 * - Kostum (cos pp.dat): wadah terbukti, belum
 *  dibangun rilis ini.
 * - Buka gerbang/dunia: m_unlockedMapGates kosong
 *  padahal Kas bermain di egypt → gerbang BUKAN
 *  mekanisme buka dunia normal; dunia terbuka lewat
 *  WorldData (yang memang diedit editor ini).
 * - Buka fitur: hanya id 83 yang teramati, identitas
 *  fitur per id tidak diketahui.
 * - Item premium: polanya receipt server
 *  (m_purchasedNonconsumableTransactions kosong,
 *  tanpa bentuk entri terbukti).
 * - Bintang per level: tidak ada di PvZ 2 modern.
 *
 * PERINGATAN (juga tampil di dialog aplikasi): save
 * punya ko-otoritas server (OnlineDataPersistor +
 * validasi sesudah muat dari RE) — edit bisa ditimpa
 * atau di-rollback saat sinkron; main offline
 * menunda sinkron; backup dulu, edit saat game
 * tertutup.
 *
 * Parse/build FAIL-CLOSED: magic/versi/trailer
 * salah, token tak dikenal, referensi tabel di luar
 * jangkauan, hitungan larik tidak cocok, objclass
 * tidak sesuai nama berkas, atau validasi struktur
 * per jenis gagal → null (berkas tidak disentuh).
 * Tanpa edit, [build] mengembalikan byte asli persis.
 */
object Pvz2Save {

    enum class Kind { PLAYER_INFO, LOCAL_PROFILES, GLOBAL, DRAPER, LOOT }

    /** Operasi tertahan dari tombol aksi MainActivity. */
    sealed class Op {
        /** Selesaikan semua level satu dunia (WorldData + cermin wmed). */
        data class CompleteWorld(val worldId: Int) : Op()

        /** Selesaikan semua level di semua dunia. */
        object CompleteAllWorlds : Op()

        /** Semua tanaman dimiliki -> level tampil [PLANT_LEVEL_BULK]. */
        object PlantLevelsMax : Op()

        /** Semua powerup -> [POWERUP_BULK]. */
        object PowerupsMax : Op()

        /** Semua mata uang profil -> [CURRENCY_MAX] (push93). */
        object CurrenciesMax : Op()

        /** Paket biji tiap tanaman dimiliki -> cukup sampai level maks (push93). */
        object PacketsToMaxAll : Op()

        /** Mastery 200 hanya untuk tanaman yang sudah level maks (push93). */
        object MasteryMaxEligible : Op()

        /** Tambah semua tanaman sah ke plis (PERCOBAAN, push93; v2 push95). */
        object UnlockAllPlants : Op()

        /**
         * MAX SEMUA TANAMAN : tiap tanaman DIMILIKI -> l := cap-1
         * (cap per tanaman dari katalog [Pvz2Plants]) dan
         * m := 200 dalam build yang sama; x dibiarkan.
         */
        object AllPlantsMax : Op()
    }

    /** Satu dunia: id WorldData, nama tampil, jumlah level (katalog CDN). */
    data class World(val id: Int, val name: String, val levels: Int)

    /**
     * Katalog dunia. Jumlah level = hitungan berkas
     * levels/<dunia><n>.rton di data game CDN.13.6
     * pada zip yang sama dengan save Kas. Id 1..2
     * terbukti; 3..12 urutan perjalanan kanonik
     * (INDIKASI — dilabeli begitu di catatan entri).
     */
    val WORLDS: List<World> = listOf(
        World(1, "Tutorial", 5),
        World(2, "Mesir Kuno", 35),
        World(3, "Laut Bajak Laut", 35),
        World(4, "Barat Liar", 35),
        World(5, "Masa Depan Jauh", 35),
        World(6, "Zaman Kegelapan", 30),
        World(7, "Gua Es", 30),
        World(8, "Pantai Ombak Besar", 32),
        World(9, "Kota yang Hilang", 32),
        World(10, "Tur Mixtape Neon", 32),
        World(11, "Rawa Jurassic", 35),
        World(12, "Zaman Modern", 44),
    )

    /** Batas atas rentang edit level tampil tanaman (fail-closed). */
    const val PLANT_LEVEL_EDIT_MAX = 20

    /** Level tampil massal tombol tanaman: batas bawah katalog (10/15/20) — aman untuk semua. */
    const val PLANT_LEVEL_BULK = 10

    /** Jumlah massal tombol powerup. */
    const val POWERUP_BULK = 99

    /** Batas atas edit jumlah powerup per entri (fail-closed). */
    const val POWERUP_COUNT_MAX = 999999

    /**
     * Field mata uang blok profil PlayerInfo : kunci RTON -> nama tampil.
     * 'c' pada save Kas = 170 = koin persis (screenshot
     * + klaim hadiah terverifikasi silang di §10).
     * Field 'tc'/'s'/'zs'/'tp' tetap INDIKASI (nama
     * tebak panduan komunitas, nilai 0 semua) — TIDAK
     * dibangun. 'LastMintPurchasePrice' = nilai sampah
     * memori belum terinisialisasi — JANGAN disentuh.
     */
    val CURRENCY_FIELDS: List<Pair<String, String>> = listOf(
        "c" to "Koin",
        "g" to "Permata",
        "t" to "Gauntlet",
        "m" to "Mint",
        "pf" to "Bahan Bakar Penny",
        "pt" to "Perk",
    )

    /** Batas atas edit mata uang (fail-closed; batas keras format int32 = 2.147.483.647). */
    const val CURRENCY_MAX = 999999999L

    /** Batas atas edit paket biji per tanaman (fail-closed; kebutuhan nyata maks 7.185). */
    const val SEED_PACKET_MAX = 99999L

    /** Batas atas mastery tanaman (PlantMastery LevelCap terbukti 200; 0 = belum ada). */
    const val MASTERY_MAX = 200L

    /**
     * Kurva LevelXP katalog untuk tanaman batas 20
     * : LevelXP[i] = paket dari level
     * tampil (i+1) ke (i+2); total Lv.1 -> 20 = 5.788.
     */
    val LEVEL_XP: LongArray = longArrayOf(
        3, 10, 25, 50, 75, 100, 125, 175, 225, 300,
        350, 350, 400, 450, 500, 550, 600, 700, 800,
    )

    /**
     * Paket yang masih dibutuhkan tanaman dengan level
     * TERSIMPAN [storedL] (basis-0) untuk mencapai
     * level tampil maksimum 20 menurut kurva [LEVEL_XP].
     * 0 bila sudah maksimum.
     */
    fun packetsToMax(storedL: Long): Long {
        if (storedL < 0) return 0
        var sum = 0L
        var i = storedL.toInt()
        while (i < LEVEL_XP.size) {
            sum += LEVEL_XP[i]
            i++
        }
        return sum
    }

    /**
     * Id yang DIKECUALIKAN dari buka-semua-tanaman
     * : beta/terhapus
     * 43, 45-49, 56, 57, 73 + sub-objek yang hidup di
     * tanaman induk 127, 128, 146, 148, 180, 209,
     * 213, 218.
     */
    val UNLOCK_EXCLUDED: Set<Int> = setOf(
        43, 45, 46, 47, 48, 49, 56, 57, 73,
        127, 128, 146, 148, 180, 209, 213, 218,
    )

    /** Himpunan id target buka-semua-tanaman: 1..229 minus [UNLOCK_EXCLUDED] (212 id). */
    fun unlockTargetIds(): List<Int> = (1..229).filter { it !in UNLOCK_EXCLUDED }

    // ================= Model simpul RTON =================

    /**
     * Simpul RTON yang mempertahankan token + payload
     * mentah simpul tak diubah (rakit ulang persis),
     * meniru Node parser Python rton2.py yang terbukti.
     * Kunci objek selalu string kanonik 0x90/0x91
     * (parser game menolak token kunci lain).
     */
    sealed class N {
        /**
         * Objek: pasangan kunci/nilai. Kunci selalu
         * string kanonik — KECUALI kunci bertoken asing
         * yang lolos jaring pengaman RawNode : pasangan itu kuncinya string
         * penampung "\u0000RAWKEY<indeks>" (tidak pernah
         * cocok dengan kunci nyata mana pun, jadi semua
         * pencarian semantik melewatinya) dan simpul
         * mentah kuncinya disimpan di [rawKeys] menurut
         * indeks pasangan, ditulis kembali byte-identik
         * oleh penulis.
         */
        class Obj(
            val pairs: MutableList<Pair<String, N>>,
            val rawKeys: MutableMap<Int, Raw> = HashMap(),
        ) : N()
        class Arr(val items: MutableList<N>, val hasCount: Boolean = true) : N()
        data class Str(val value: String) : N()
        data class Str81(val value: String) : N()
        class Str82(val a: Long, val b: Long, val value: String) : N()
        class Num(val token: Int, val raw: ByteArray, val value: Long) : N()
        class F32(val bits: Int) : N()
        class F64(val bits: Long) : N()
        class Raw46(val bytes: ByteArray) : N()
        class Zero(val token: Int) : N()

        /**
         * RTID : payload
         * utuh sesudah token (varint subtipe + dua
         * string <len,len,byte>) disimpan mentah dan
         * ditulis kembali persis; struktur divalidasi
         * saat baca.
         */
        class Rtid(val raw: ByteArray) : N()

        /**
         * Blob biner :
         * awalan panjang varint + isi disimpan mentah
         * (termasuk byte awalan panjangnya) dan ditulis
         * kembali persis.
         */
        class Bin(val raw: ByteArray) : N()

        /**
         * Node mentah jaring pengaman : token di luar tabel 40 token yang
         * payloadnya ditebak lebarnya dan terbukti oleh
         * parse sisa berkas yang EOF-persis. Token +
         * payload disimpan verbatim dan ditulis kembali
         * byte-identik; nilainya BURAM (tidak bisa
         * diedit, tidak dibaca semantik).
         */
        class Raw(val token: Int, val payload: ByteArray) : N()
    }

    private class Fail(message: String) : Exception(message)

    /**
     * Token di luar tabel 40 token : dilempar pembaca supaya [parse] bisa
     * mencoba lebar payload kandidat untuk offset ini
     * (pencarian RawNode). Bukan kegagalan akhir.
     */
    private class UnknownTok(val offset: Int, val token: Int) :
        Exception("token tak dikenal 0x${token.toString(16)} di 0x${offset.toString(16)}")

    // ================= Pembaca =================

    private class Reader(
        private val data: ByteArray,
        private val rawDecisions: Map<Int, Int> = emptyMap(),
    ) {
        var pos = 0
        val table = ArrayList<String>()

        fun varint(): Long {
            var r = 0L
            var s = 0
            while (true) {
                if (pos >= data.size) throw Fail("EOF varint")
                val b = data[pos].toInt() and 0xFF
                pos++
                r = r or ((b and 0x7F).toLong() shl s)
                if (b and 0x80 == 0) return r
                s += 7
                if (s > 63) throw Fail("varint terlalu panjang")
            }
        }

        private fun bytes(n: Int): ByteArray {
            if (n < 0 || pos + n > data.size) throw Fail("EOF byte")
            val out = data.copyOfRange(pos, pos + n)
            pos += n
            return out
        }

        private fun lenPrefix(): Int {
            val n = varint()
            if (n < 0 || n > data.size) throw Fail("panjang string tidak masuk akal")
            return n.toInt()
        }

        /**
         * Konsumsi payload token asing menurut kandidat
         * lebar [cand] : 0/1/2/3/4 =
         * tetap 0/1/2/4/8 byte, 5 = varint, 6 = bentuk
         * string (varint panjang + byte). Mengembalikan
         * byte payload persis seperti di berkas.
         */
        private fun rawPayload(cand: Int): ByteArray {
            val start = pos
            when (cand) {
                0 -> Unit
                1 -> bytes(1)
                2 -> bytes(2)
                3 -> bytes(4)
                4 -> bytes(8)
                5 -> varint()
                6 -> bytes(lenPrefix())
                else -> throw Fail("kandidat RawNode tidak sah")
            }
            return data.copyOfRange(start, pos)
        }

        fun value(): N {
            if (pos >= data.size) throw Fail("EOF nilai")
            val tOffset = pos
            val t = data[pos].toInt() and 0xFF
            pos++
            return when (t) {
                0x90 -> {
                    val raw = bytes(lenPrefix())
                    val s = String(raw, Charsets.UTF_8)
                    table.add(s)
                    N.Str(s)
                }
                0x91 -> {
                    val idx = varint()
                    if (idx < 0 || idx >= table.size) {
                        throw Fail("referensi string di luar tabel")
                    }
                    N.Str(table[idx.toInt()])
                }
                0x81 -> N.Str81(String(bytes(lenPrefix()), Charsets.UTF_8))
                0x82 -> {
                    val a = varint()
                    val b = varint()
                    if (a < 0 || a > data.size) throw Fail("panjang 0x82 tidak masuk akal")
                    N.Str82(a, b, String(bytes(a.toInt()), Charsets.UTF_8))
                }
                // Varint polos (dialek berkas,
                // §15.3b): 0x24/0x25 int32, 0x44/0x45
                // int64, 0x48 uint64 — dan 0x28 uint32.
                // 0x28 DIPERBAIKI push97 (§15.3a): payload
                // 0x28 adalah VARINT menurut penulis biner
                // game, BUKAN 1 byte seperti yang dibaca
                // parser lama — parser lama hanya selamat
                // karena semua nilai teratestasi < 0x80.
                0x24, 0x25, 0x28, 0x44, 0x45, 0x48 -> {
                    val start = pos
                    val v = varint()
                    N.Num(t, data.copyOfRange(start, pos), v)
                }
                0x0A -> {
                    val raw = bytes(1)
                    N.Num(t, raw, (raw[0].toInt() and 0xFF).toLong())
                }
                // int8 bertanda (push97, §15 — teratestasi
                // biner + berkas CDN; bentuk-nolnya 0x09).
                0x08 -> {
                    val raw = bytes(1)
                    N.Num(t, raw, raw[0].toLong())
                }
                0x20, 0x26 -> {
                    val raw = bytes(4)
                    var v = 0L
                    for (i in 3 downTo 0) v = (v shl 8) or (raw[i].toInt() and 0xFF).toLong()
                    // int32 bertanda -> perluas tanda ke Long.
                    N.Num(t, raw, v.toInt().toLong())
                }
                // 0x10 int16 bertanda; 0x12 uint16 TAK
                // bertanda (push97, §15 — sebelumnya
                // keduanya diperluas-tanda: nilai mentahnya
                // sama-sama dipertahankan jadi round-trip
                // tidak berubah, hanya nilai semantik 0x12
                // >= 0x8000 yang kini benar tak bertanda).
                0x10 -> {
                    val raw = bytes(2)
                    val v = (raw[0].toInt() and 0xFF) or ((raw[1].toInt() and 0xFF) shl 8)
                    N.Num(t, raw, v.toShort().toLong())
                }
                0x12 -> {
                    val raw = bytes(2)
                    val v = (raw[0].toInt() and 0xFF) or ((raw[1].toInt() and 0xFF) shl 8)
                    N.Num(t, raw, v.toLong())
                }
                // int64 tetap (push97, §15): 8 byte LE
                // bertanda, pola sama dengan 0x46.
                0x40 -> {
                    val raw = bytes(8)
                    var v = 0L
                    for (i in 7 downTo 0) v = (v shl 8) or (raw[i].toInt() and 0xFF).toLong()
                    N.Num(t, raw, v)
                }
                0x22 -> {
                    val raw = bytes(4)
                    var bits = 0
                    for (i in 3 downTo 0) bits = (bits shl 8) or (raw[i].toInt() and 0xFF)
                    N.F32(bits)
                }
                0x42 -> {
                    val raw = bytes(8)
                    var bits = 0L
                    for (i in 7 downTo 0) bits = (bits shl 8) or (raw[i].toInt() and 0xFF).toLong()
                    N.F64(bits)
                }
                0x46 -> N.Raw46(bytes(8))
                // RTID (push97, §15): varint subtipe +
                // dua string <len,len,byte>; payload
                // disimpan mentah utuh, struktur
                // divalidasi (kedua panjang string harus
                // masuk akal dan terjangkau).
                0x83 -> {
                    val start = pos
                    varint() // subtipe
                    repeat(2) {
                        val n1 = varint()
                        val n2 = varint()
                        if (n1 < 0 || n2 < 0 || n1 > data.size || n2 > data.size) {
                            throw Fail("panjang string RTID tidak masuk akal")
                        }
                        bytes(n2.toInt())
                    }
                    N.Rtid(data.copyOfRange(start, pos))
                }
                // Blob biner (push97, §15): varint
                // panjang + byte mentah; awalan panjang
                // ikut disimpan supaya tulis-balik persis.
                0x87 -> {
                    val start = pos
                    bytes(lenPrefix())
                    N.Bin(data.copyOfRange(start, pos))
                }
                // 0x09 : bentuk-nol
                // int8 — literal 0 TANPA payload, dipakai
                // penulis server EA pada field arc di
                // objdata/tei[] pp.dat tulisan server.
                // Node Zero mempertahankan tokennya, jadi
                // tulis-balik byte-identik sebagai 0x09.
                // push97 melengkapi pasangan nol dari
                // tabel §15: 0x13 (uint16 nol) dan 0x43
                // (float64 nol) — keduanya INDIKASI tangga,
                // belum pernah teratestasi di berkas.
                0x00, 0x01, 0x09, 0x0B, 0x11, 0x13, 0x21, 0x23, 0x27, 0x41, 0x43, 0x47, 0x84 -> N.Zero(t)
                0x85 -> objBody()
                0x86 -> arr()
                else -> {
                    // Jaring pengaman RawNode (§15.4):
                    // keputusan lebar untuk offset ini
                    // datang dari pencarian di [parse];
                    // tanpa keputusan, lempar UnknownTok
                    // supaya pencarian mencoba kandidat.
                    val cand = rawDecisions[tOffset]
                        ?: throw UnknownTok(tOffset, t)
                    N.Raw(t, rawPayload(cand))
                }
            }
        }

        /** Badan objek: pasangan kunci/nilai sampai 0xFF (tanpa token pembuka). */
        fun objBody(): N.Obj {
            val pairs = ArrayList<Pair<String, N>>()
            val rawKeys = HashMap<Int, N.Raw>()
            while (true) {
                if (pos >= data.size) throw Fail("EOF objek")
                if (data[pos].toInt() and 0xFF == 0xFF) {
                    pos++
                    return N.Obj(pairs, rawKeys)
                }
                val k = value()
                when (k) {
                    is N.Str -> pairs.add(k.value to value())
                    // Kunci bertoken asing yang lolos
                    // RawNode (§15.4 butir 3): kunci
                    // buram disimpan mentah; nilainya
                    // tetap terurai normal. Kunci
                    // penampung tidak pernah cocok
                    // dengan pencarian semantik mana pun.
                    is N.Raw -> {
                        rawKeys[pairs.size] = k
                        pairs.add("\u0000RAWKEY${pairs.size}" to value())
                    }
                    else -> throw Fail("kunci objek bukan string kanonik")
                }
            }
        }

        private fun arr(): N.Arr {
            var count: Long? = null
            if (pos < data.size && data[pos].toInt() and 0xFF == 0xFD) {
                pos++
                count = varint()
            }
            val items = ArrayList<N>()
            while (true) {
                if (pos >= data.size) throw Fail("EOF larik")
                if (data[pos].toInt() and 0xFF == 0xFE) {
                    pos++
                    if (count != null && count != items.size.toLong()) {
                        throw Fail("hitungan larik tidak cocok")
                    }
                    return N.Arr(items, hasCount = count != null)
                }
                items.add(value())
            }
        }
    }

    // ================= Penulis =================

    private class Writer {
        val out = ByteArrayOutputStream()
        private val index = HashMap<String, Int>()

        fun varint(v: Long) {
            require(v >= 0) { "varint negatif" }
            var x = v
            while (true) {
                val b = (x and 0x7F).toInt()
                x = x ushr 7
                if (x != 0L) {
                    out.write(b or 0x80)
                } else {
                    out.write(b)
                    return
                }
            }
        }

        /** String kanonik: literal 0x90 pertama kali, referensi 0x91 sesudahnya. */
        private fun canonical(s: String) {
            val idx = index[s]
            if (idx != null) {
                out.write(0x91)
                varint(idx.toLong())
            } else {
                index[s] = index.size
                out.write(0x90)
                val raw = s.toByteArray(Charsets.UTF_8)
                varint(raw.size.toLong())
                out.write(raw)
            }
        }

        fun value(n: N) {
            when (n) {
                is N.Str -> canonical(n.value)
                is N.Str81 -> {
                    out.write(0x81)
                    val raw = n.value.toByteArray(Charsets.UTF_8)
                    varint(raw.size.toLong())
                    out.write(raw)
                }
                is N.Str82 -> {
                    out.write(0x82)
                    varint(n.a)
                    varint(n.b)
                    out.write(n.value.toByteArray(Charsets.UTF_8))
                }
                is N.Num -> {
                    out.write(n.token)
                    out.write(n.raw)
                }
                is N.F32 -> {
                    out.write(0x22)
                    for (i in 0..3) out.write((n.bits shr (8 * i)) and 0xFF)
                }
                is N.F64 -> {
                    out.write(0x42)
                    for (i in 0..7) out.write(((n.bits shr (8 * i)) and 0xFF).toInt())
                }
                is N.Raw46 -> {
                    out.write(0x46)
                    out.write(n.bytes)
                }
                is N.Rtid -> {
                    out.write(0x83)
                    out.write(n.raw)
                }
                is N.Bin -> {
                    out.write(0x87)
                    out.write(n.raw)
                }
                is N.Raw -> {
                    out.write(n.token)
                    out.write(n.payload)
                }
                is N.Zero -> out.write(n.token)
                is N.Obj -> {
                    out.write(0x85)
                    objBody(n)
                }
                is N.Arr -> {
                    out.write(0x86)
                    if (n.hasCount) {
                        out.write(0xFD)
                        varint(n.items.size.toLong())
                    }
                    for (item in n.items) value(item)
                    out.write(0xFE)
                }
            }
        }

        /** Badan objek (juga dipakai akar berkas): pasangan + 0xFF. */
        fun objBody(o: N.Obj) {
            for (i in o.pairs.indices) {
                val rawKey = o.rawKeys[i]
                if (rawKey != null) {
                    // Kunci RawNode: tulis simpul mentah
                    // persis; string penampung tidak
                    // pernah masuk tabel kanonik.
                    value(rawKey)
                } else {
                    canonical(o.pairs[i].first)
                }
                value(o.pairs[i].second)
            }
            out.write(0xFF)
        }
    }

    // ================= Dokumen =================

    /** Dokumen save terurai: pohon simpul + byte asli. */
    class Doc internal constructor(
        val kind: Kind,
        val fileName: String,
        val version: Int,
        val root: N.Obj,
        val original: ByteArray,
    ) {
        /** Objek pertama larik "objects" akar (yang memuat objclass/objdata). */
        fun mainObject(): N.Obj? {
            val objects = get(root, "objects") as? N.Arr ?: return null
            return objects.items.firstOrNull() as? N.Obj
        }

        /** Nilai "objdata" objek utama — tempat semua field save tinggal. */
        fun objdata(): N.Obj? {
            val main = mainObject() ?: return null
            return get(main, "objdata") as? N.Obj
        }
    }

    /** Nilai simpul untuk kunci [key] di objek [obj] (null bila absen). */
    fun get(obj: N.Obj, key: String): N? {
        for ((k, v) in obj.pairs) if (k == key) return v
        return null
    }

    /** Teks simpul string (0x90/0x91/0x81/0x82), null untuk jenis lain. */
    fun strOf(n: N?): String? = when (n) {
        is N.Str -> n.value
        is N.Str81 -> n.value
        is N.Str82 -> n.value
        else -> null
    }

    /**
     * Angka simpul: Num -> nilainya; Zero 0x21 -> 0
     * (token nol field hitungan, terbukti dari plis/
     * pr/wmed save asli); token nol-byte lain -> null
     * (semantiknya bukan angka terbukti).
     */
    fun numOf(n: N?): Long? = when (n) {
        is N.Num -> n.value
        is N.Zero -> if (n.token == 0x21) 0L else null
        else -> null
    }

    /** Simpul angka varint 0x24 baru (token angka generik game). */
    private fun numVarint(v: Long): N.Num {
        val buf = ByteArrayOutputStream()
        var x = v
        while (true) {
            val b = (x and 0x7F).toInt()
            x = x ushr 7
            if (x != 0L) {
                buf.write(b or 0x80)
            } else {
                buf.write(b)
                break
            }
        }
        return N.Num(0x24, buf.toByteArray(), v)
    }

    /** Ganti nilai [key] di [obj] dengan angka varint baru; false bila kunci absen. */
    private fun setNum(obj: N.Obj, key: String, v: Long): Boolean {
        for (i in obj.pairs.indices) {
            if (obj.pairs[i].first == key) {
                obj.pairs[i] = key to numVarint(v)
                return true
            }
        }
        return false
    }

    /**
     * Seperti [setNum] tetapi menambahkan pasangan baru
     * di akhir objek bila kunci absen (entri plis lama
     * bisa tak punya field "m"/"x"). Selalu berhasil.
     */
    private fun setOrAddNum(obj: N.Obj, key: String, v: Long): Boolean {
        if (setNum(obj, key, v)) return true
        obj.pairs.add(key to numVarint(v))
        return true
    }

    /**
     * Rencana MAX SEMUA TANAMAN untuk dialog konfirmasi
     * (push95): jumlah tanaman yang akan dimaksimalkan,
     * jumlah yang dilewati karena datanya tak terbukti,
     * dan total biaya sah (paket level + koin level +
     * paket mastery + koin mastery) yang dilewati dari
     * keadaan profil saat ini, dihitung dari kurva
     * katalog [Pvz2Plants] yang diekstrak dari CDN game.
     */
    data class MaxPlan(
        val plants: Int,
        val skippedNoData: Int,
        val levelPackets: Long,
        val levelCoins: Long,
        val masteryPackets: Long,
        val masteryCoins: Long,
    )

    /** Hitung [MaxPlan] atas dokumen profil; null bila bukan PLAYER_INFO. */
    fun allPlantsMaxPlan(doc: Doc): MaxPlan? {
        if (doc.kind != Kind.PLAYER_INFO) return null
        var plants = 0
        var skipped = 0
        var levelPackets = 0L
        var levelCoins = 0L
        var masteryPackets = 0L
        var masteryCoins = 0L
        for (rec in plants(doc)) {
            val id = rec.id.toInt()
            val cap = Pvz2Plants.capOf(id)
            if (cap == null) {
                skipped++
                continue
            }
            if (cap <= 1) continue
            plants++
            val l = (rec.level ?: 0L).toInt()
            val xp = Pvz2Plants.levelXpCurve(id)
            val coins = Pvz2Plants.levelCoinCurve(id)
            if (xp != null && coins != null) {
                var k = l
                while (k <= cap - 2 && k < xp.size) {
                    levelPackets += xp[k]
                    levelCoins += coins[k]
                    k++
                }
            }
            val m = (rec.m ?: 0L).toInt()
            var j = m
            while (j < Pvz2Plants.MASTERY_XP.size && j < Pvz2Plants.MASTERY_CAP) {
                masteryPackets += Pvz2Plants.MASTERY_XP[j]
                masteryCoins += Pvz2Plants.MASTERY_COINS[j]
                j++
            }
        }
        return MaxPlan(plants, skipped, levelPackets, levelCoins, masteryPackets, masteryCoins)
    }

    // ================= Deteksi + parse =================

    private fun kindForName(fileName: String): Pair<Kind, String>? = when {
        fileName == "pp.dat" || fileName == "snapshot1.dat" || fileName == "snapshot2.dat" ->
            Kind.PLAYER_INFO to "PlayerInfo"
        fileName == "local_profiles" ->
            Kind.LOCAL_PROFILES to "PlayerInfoLocalSaveData"
        fileName == "global_save_data" ->
            Kind.GLOBAL to "GlobalSaveData"
        fileName.startsWith("draper_") ->
            Kind.DRAPER to "DraperSaveData"
        fileName.startsWith("loot") ->
            Kind.LOOT to "LootSaveData"
        else -> null
    }

    /** Berkas ini kandidat save PvZ 2? (nama dikenal + magic RTON) */
    fun isPvz2File(fileName: String, bytes: ByteArray): Boolean {
        if (kindForName(fileName) == null) return false
        if (bytes.size < 4) return false
        return bytes[0] == 'R'.code.toByte() && bytes[1] == 'T'.code.toByte() &&
            bytes[2] == 'O'.code.toByte() && bytes[3] == 'N'.code.toByte()
    }

    /**
     * Urai berkas save PvZ 2 secara ketat (fail-closed):
     * magic + versi 1 + parse penuh + trailer "DONE"
     * pas di akhir + objclass sesuai nama + validasi
     * struktur per jenis. Null = bukan/rusak.
     *
     * Jaring pengaman RawNode :
     * bila parse ketat menabrak token di luar tabel 40
     * token, [parse] mencari lebar payload kandidat per
     * offset token asing (0/1/2/4/8 byte, varint, bentuk
     * string). Kandidat hanya diterima bila SELURUH
     * sisa berkas ter-parse EOF-persis sampai DONE,
     * semua referensi string 0x91 dalam jangkauan, dan
     * validasi struktur per jenis lolos. Pencarian
     * berjalan menaik menurut JUMLAH simpul mentah
     * (iterative deepening): rangkaian keputusan
     * diterima hanya bila ia satu-satunya solusi pada
     * jumlah simpul mentah minimum — tebakan yang
     * menelan byte tetangga sebagai token asing
     * tambahan selalu kalah dari tebakan yang lebih
     * hemat, dan dua solusi sama-hemat = ambigu ->
     * null. Solusi dihitung dari HASILNYA, bukan label
     * kandidatnya: dua rangkaian keputusan yang
     * menghasilkan serialisasi byte yang sama (mis.
     * lebar-tetap 2 vs varint atas payload AC 02)
     * adalah SATU solusi. Nol solusi di semua tingkat
     * -> null, sama fail-closed seperti sebelumnya.
     */
    fun parse(fileName: String, bytes: ByteArray): Doc? {
        for (maxRaw in 0..8) {
            var solutions = 0
            var found: Doc? = null
            var foundBytes: ByteArray? = null
            var attempts = 0
            fun attempt(decisions: Map<Int, Int>): Boolean {
                if (attempts > 400) return true
                attempts++
                val doc = try {
                    parseInternal(fileName, bytes, decisions)
                } catch (e: UnknownTok) {
                    if (decisions.size >= maxRaw) return false
                    for (cand in 0..6) {
                        if (attempt(decisions + (e.offset to cand))) return true
                    }
                    return false
                }
                if (doc != null) {
                    val ser = serialize(doc)
                    if (found == null) {
                        found = doc
                        foundBytes = ser
                        solutions = 1
                    } else if (ser == null || foundBytes == null ||
                        !ser.contentEquals(foundBytes!!)
                    ) {
                        solutions = 2
                        return true
                    }
                }
                return false
            }
            attempt(emptyMap())
            if (solutions == 1) return found
            if (solutions >= 2) return null
        }
        return null
    }

    /** Satu percobaan parse dengan keputusan RawNode tetap; [UnknownTok] diteruskan. */
    private fun parseInternal(
        fileName: String,
        bytes: ByteArray,
        rawDecisions: Map<Int, Int>,
    ): Doc? {
        val (kind, expectedClass) = kindForName(fileName) ?: return null
        if (!isPvz2File(fileName, bytes)) return null
        if (bytes.size < 12) return null
        val version = (bytes[4].toInt() and 0xFF) or
            ((bytes[5].toInt() and 0xFF) shl 8) or
            ((bytes[6].toInt() and 0xFF) shl 16) or
            ((bytes[7].toInt() and 0xFF) shl 24)
        if (version != 1) return null
        val doc = try {
            val reader = Reader(bytes, rawDecisions)
            reader.pos = 8
            val root = reader.objBody()
            if (reader.pos + 4 != bytes.size) return null
            if (String(bytes, reader.pos, 4, Charsets.US_ASCII) != "DONE") return null
            Doc(kind, fileName, version, root, bytes)
        } catch (e: UnknownTok) {
            throw e
        } catch (e: Fail) {
            return null
        } catch (e: Exception) {
            return null
        }
        val main = doc.mainObject() ?: return null
        if (strOf(get(main, "objclass")) != expectedClass) return null
        val data = doc.objdata() ?: return null
        val valid = when (kind) {
            Kind.PLAYER_INFO -> {
                val plis = get(data, "plis") as? N.Arr
                val pr = get(data, "pr") as? N.Arr
                plis != null && pr != null &&
                    plis.items.all { it is N.Obj && numOf(get(it, "p")) != null } &&
                    pr.items.all { it is N.Obj && strOf(get(it, "n")) != null }
            }
            Kind.LOCAL_PROFILES -> {
                val wd = get(data, "WorldData") as? N.Arr
                wd != null && wd.items.all {
                    it is N.Obj && numOf(get(it, "WorldID")) != null &&
                        get(it, "EventData") is N.Arr
                }
            }
            Kind.GLOBAL ->
                get(data, "m_unlockedPlants") is N.Arr &&
                    get(data, "m_unlockedGameFeatures") is N.Arr &&
                    get(data, "m_unlockedMapGates") is N.Arr
            Kind.DRAPER, Kind.LOOT -> true
        }
        return if (valid) doc else null
    }

    // ================= Akses semantik (untuk entri editor) =================

    data class PlantRec(val id: Long, val level: Long?, val x: Long?, val m: Long?)

    data class PowerRec(val name: String, val count: Long?)

    /** Tanaman dimiliki dari plis pp.dat (urutan berkas). */
    fun plants(doc: Doc): List<PlantRec> {
        val data = doc.objdata() ?: return emptyList()
        val plis = get(data, "plis") as? N.Arr ?: return emptyList()
        val out = ArrayList<PlantRec>()
        for (item in plis.items) {
            val o = item as? N.Obj ?: continue
            val p = numOf(get(o, "p")) ?: continue
            out.add(
                PlantRec(
                    p,
                    numOf(get(o, "l")),
                    numOf(get(o, "x")),
                    numOf(get(o, "m")),
                )
            )
        }
        return out
    }

    /** Powerup dari pr pp.dat (urutan berkas). */
    fun powerups(doc: Doc): List<PowerRec> {
        val data = doc.objdata() ?: return emptyList()
        val pr = get(data, "pr") as? N.Arr ?: return emptyList()
        val out = ArrayList<PowerRec>()
        for (item in pr.items) {
            val o = item as? N.Obj ?: continue
            val n = strOf(get(o, "n")) ?: continue
            out.add(PowerRec(n, numOf(get(o, "i"))))
        }
        return out
    }

    /** Progres dunia local_profiles: WorldID -> himpunan EventID tercatat. */
    fun worldProgress(doc: Doc): Map<Int, Set<Int>> {
        val data = doc.objdata() ?: return emptyMap()
        val wd = get(data, "WorldData") as? N.Arr ?: return emptyMap()
        val out = LinkedHashMap<Int, Set<Int>>()
        for (item in wd.items) {
            val o = item as? N.Obj ?: continue
            val wid = numOf(get(o, "WorldID")) ?: continue
            val events = get(o, "EventData") as? N.Arr ?: continue
            val ids = LinkedHashSet<Int>()
            for (e in events.items) {
                val eo = e as? N.Obj ?: continue
                val eid = numOf(get(eo, "EventID")) ?: continue
                ids.add(eid.toInt())
            }
            out[wid.toInt()] = ids
        }
        return out
    }

    /** Isi tiga larik unlock global_save_data: (tanaman, fitur, gerbang). */
    fun globalUnlocks(doc: Doc): Triple<List<Long>, List<Long>, List<Long>> {
        val data = doc.objdata() ?: return Triple(emptyList(), emptyList(), emptyList())
        fun ids(key: String): List<Long> {
            val arr = get(data, key) as? N.Arr ?: return emptyList()
            return arr.items.mapNotNull { numOf(it) }
        }
        return Triple(
            ids("m_unlockedPlants"),
            ids("m_unlockedGameFeatures"),
            ids("m_unlockedMapGates"),
        )
    }

    /** Jumlah transaksi non-consumable tercatat (receipt server) di global_save_data. */
    fun purchasedCount(doc: Doc): Int {
        val data = doc.objdata() ?: return 0
        val arr = get(data, "m_purchasedNonconsumableTransactions") as? N.Arr ?: return 0
        return arr.items.size
    }

    // ================= Serialisasi =================

    /** Serialisasi pohon dokumen saat ini (untuk jalur cermin/sinkron). */
    fun serialize(doc: Doc): ByteArray? {
        return try {
            val w = Writer()
            w.out.write(byteArrayOf('R'.code.toByte(), 'T'.code.toByte(), 'O'.code.toByte(), 'N'.code.toByte()))
            for (i in 0..3) w.out.write((doc.version shr (8 * i)) and 0xFF)
            w.objBody(doc.root)
            w.out.write(byteArrayOf('D'.code.toByte(), 'O'.code.toByte(), 'N'.code.toByte(), 'E'.code.toByte()))
            w.out.toByteArray()
        } catch (e: Exception) {
            null
        }
    }

    // ================= Operasi edit =================

    /** Himpunan dunia yang diselesaikan operasi [ops] (kosong bila bukan operasi dunia). */
    fun completedWorldIds(ops: List<Op>): Set<Int> {
        val out = LinkedHashSet<Int>()
        for (op in ops) {
            when (op) {
                is Op.CompleteWorld -> out.add(op.worldId)
                Op.CompleteAllWorlds -> for (w in WORLDS) out.add(w.id)
                else -> {}
            }
        }
        return out
    }

    private fun worldById(id: Int): World? = WORLDS.firstOrNull { it.id == id }

    /** Objek EventData baru {PlayCount: 1, EventID: id} — urutan kunci sesuai berkas asli. */
    private fun newEvent(eventId: Int): N.Obj = N.Obj(
        mutableListOf(
            "PlayCount" to numVarint(1),
            "EventID" to numVarint(eventId.toLong()),
        )
    )

    /**
     * Lengkapi WorldData local_profiles untuk [worlds]:
     * tiap dunia punya EventData EventID 1..N dengan
     * PlayCount >= 1 (yang sudah tercatat dipertahankan,
     * PlayCount 0 diangkat ke 1; dunia yang belum ada
     * ditambahkan utuh di akhir larik).
     */
    private fun completeWorlds(doc: Doc, worlds: Set<Int>): Boolean {
        val data = doc.objdata() ?: return false
        val wd = get(data, "WorldData") as? N.Arr ?: return false
        for (worldId in worlds) {
            val world = worldById(worldId) ?: return false
            var entry: N.Obj? = null
            for (item in wd.items) {
                val o = item as? N.Obj ?: continue
                if (numOf(get(o, "WorldID")) == worldId.toLong()) {
                    entry = o
                    break
                }
            }
            if (entry == null) {
                val events = N.Arr(
                    (1..world.levels).map { newEvent(it) }.toMutableList(),
                )
                wd.items.add(
                    N.Obj(
                        mutableListOf(
                            "EventData" to events,
                            "WorldID" to numVarint(worldId.toLong()),
                        )
                    )
                )
            } else {
                val events = get(entry, "EventData") as? N.Arr ?: return false
                val have = HashSet<Int>()
                for (e in events.items) {
                    val eo = e as? N.Obj ?: continue
                    val eid = numOf(get(eo, "EventID")) ?: continue
                    have.add(eid.toInt())
                    if (numOf(get(eo, "PlayCount")) == 0L) {
                        if (!setNum(eo, "PlayCount", 1)) return false
                    }
                }
                for (id in 1..world.levels) {
                    if (id !in have) events.items.add(newEvent(id))
                }
            }
        }
        return true
    }

    /**
     * Terapkan penyelesaian dunia ke cermin wmed
     * PlayerInfo (dipakai sinkron sesudah local_profiles
     * disimpan): e per dunia = entri lama dipertahankan
     * (termasuk entri non-level seperti i: 6 di dunia 1
     * save Kas) + {i: 1..N} yang belum ada ditambahkan
     * menaik. Dunia yang belum ada di wmed ditambahkan
     * utuh {w, e, r: false}. True bila pohon berubah.
     */
    fun applyWorldMirror(doc: Doc, worlds: Set<Int>): Boolean {
        if (doc.kind != Kind.PLAYER_INFO) return false
        val data = doc.objdata() ?: return false
        val wmed = get(data, "wmed") as? N.Arr ?: return false
        var changed = false
        for (worldId in worlds) {
            val world = worldById(worldId) ?: continue
            var entry: N.Obj? = null
            for (item in wmed.items) {
                val o = item as? N.Obj ?: continue
                if (numOf(get(o, "w")) == worldId.toLong()) {
                    entry = o
                    break
                }
            }
            if (entry == null) {
                val e = N.Arr(
                    (1..world.levels).map {
                        N.Obj(mutableListOf("i" to numVarint(it.toLong())))
                    }.toMutableList(),
                )
                wmed.items.add(
                    N.Obj(
                        mutableListOf(
                            "w" to numVarint(worldId.toLong()),
                            "e" to e,
                            "r" to N.Zero(0x00),
                        )
                    )
                )
                changed = true
            } else {
                val e = get(entry, "e") as? N.Arr ?: continue
                val have = HashSet<Int>()
                for (item in e.items) {
                    val io = item as? N.Obj ?: continue
                    val iv = numOf(get(io, "i")) ?: continue
                    have.add(iv.toInt())
                }
                for (id in 1..world.levels) {
                    if (id !in have) {
                        e.items.add(N.Obj(mutableListOf("i" to numVarint(id.toLong()))))
                        changed = true
                    }
                }
            }
        }
        return changed
    }

    /**
     * Rakit berkas akhir dari [doc] + edit entri + operasi
     * tertahan. Tanpa edit dan tanpa operasi -> byte
     * asli persis. Pelanggaran rentang / kunci tak
     * dikenal / operasi untuk jenis berkas yang salah
     * -> null (fail-closed; berkas tidak disentuh).
     * Hasil selalu diverifikasi parse-ulang sebelum
     * dikembalikan.
     */
    fun build(
        doc: Doc,
        edits: Map<String, String>,
        ops: List<Op>,
        lenientRanges: Boolean = false,
    ): ByteArray? {
        if (edits.isEmpty() && ops.isEmpty()) return doc.original
        val data = doc.objdata() ?: return null
        when (doc.kind) {
            Kind.PLAYER_INFO -> {
                val plis = get(data, "plis") as? N.Arr ?: return null
                val pr = get(data, "pr") as? N.Arr ?: return null
                fun plantObj(pid: Long): N.Obj? {
                    for (item in plis.items) {
                        val o = item as? N.Obj ?: continue
                        if (numOf(get(o, "p")) == pid) return o
                    }
                    return null
                }
                // Edit mastery ditahan dulu: gerbangnya
                // menilai level AKHIR tanaman sesudah
                // edit level entri + operasi level pada
                // build yang sama (§10.8 butir 3).
                val masteryEdits = LinkedHashMap<Long, Long>()
                for ((key, rawValue) in edits) {
                    val value = rawValue.trim()
                    when {
                        key.startsWith("pvz2/curr/") -> {
                            val field = key.removePrefix("pvz2/curr/")
                            if (CURRENCY_FIELDS.none { it.first == field }) return null
                            val amount = value.toLongOrNull() ?: return null
                            if (amount < 0) return null
                            if (!lenientRanges && amount > CURRENCY_MAX) return null
                            if (!setNum(data, field, amount)) return null
                        }
                        key.startsWith("pvz2/plant/") -> {
                            val pid = key.removePrefix("pvz2/plant/").toLongOrNull()
                                ?: return null
                            // Nilai entri = level TAMPIL
                            // 1..20; tersimpan basis-0
                            // (perbaikan off-by-one push93).
                            val level = value.toLongOrNull() ?: return null
                            if (level < 1) return null
                            if (!lenientRanges && level > PLANT_LEVEL_EDIT_MAX) return null
                            val o = plantObj(pid) ?: return null
                            if (!setNum(o, "l", level - 1)) return null
                        }
                        key.startsWith("pvz2/seed/") -> {
                            val pid = key.removePrefix("pvz2/seed/").toLongOrNull()
                                ?: return null
                            val packets = value.toLongOrNull() ?: return null
                            if (packets < 0) return null
                            if (!lenientRanges && packets > SEED_PACKET_MAX) return null
                            val o = plantObj(pid) ?: return null
                            if (!setNum(o, "x", packets)) return null
                        }
                        key.startsWith("pvz2/mastery/") -> {
                            val pid = key.removePrefix("pvz2/mastery/").toLongOrNull()
                                ?: return null
                            val mastery = value.toLongOrNull() ?: return null
                            if (mastery < 0) return null
                            if (!lenientRanges && mastery > MASTERY_MAX) return null
                            if (plantObj(pid) == null) return null
                            masteryEdits[pid] = mastery
                        }
                        key.startsWith("pvz2/power/") -> {
                            val name = key.removePrefix("pvz2/power/")
                            val count = value.toLongOrNull() ?: return null
                            if (count < 0) return null
                            if (!lenientRanges && count > POWERUP_COUNT_MAX) return null
                            var found = false
                            for (item in pr.items) {
                                val o = item as? N.Obj ?: continue
                                if (strOf(get(o, "n")) == name) {
                                    if (!setNum(o, "i", count)) return null
                                    found = true
                                    break
                                }
                            }
                            if (!found) return null
                        }
                        else -> return null
                    }
                }
                for (op in ops) {
                    when (op) {
                        Op.PlantLevelsMax -> {
                            for (item in plis.items) {
                                val o = item as? N.Obj ?: continue
                                if (!setNum(o, "l", (PLANT_LEVEL_BULK - 1).toLong())) return null
                            }
                        }
                        Op.PowerupsMax -> {
                            for (item in pr.items) {
                                val o = item as? N.Obj ?: continue
                                if (!setNum(o, "i", POWERUP_BULK.toLong())) return null
                            }
                        }
                        Op.CurrenciesMax -> {
                            for ((field, _) in CURRENCY_FIELDS) {
                                if (!setNum(data, field, CURRENCY_MAX)) return null
                            }
                        }
                        Op.PacketsToMaxAll -> {
                            for (item in plis.items) {
                                val o = item as? N.Obj ?: continue
                                val l = numOf(get(o, "l")) ?: return null
                                if (!setNum(o, "x", packetsToMax(l))) return null
                            }
                        }
                        Op.MasteryMaxEligible -> {
                            for (item in plis.items) {
                                val o = item as? N.Obj ?: continue
                                if (numOf(get(o, "l")) ==
                                    (PLANT_LEVEL_EDIT_MAX - 1).toLong()
                                ) {
                                    if (!setNum(o, "m", MASTERY_MAX)) return null
                                }
                            }
                        }
                        Op.UnlockAllPlants -> {
                            // v2 (push95, rancangan
                            // §12.5): entri plis + promosi
                            // ambang paket — x dinaikkan ke
                            // ambang buka tanaman itu
                            // (SeedPacketCost, else
                            // LevelXP[0] katalog) karena
                            // v1 terbukti GAGAL di perangkat
                            // (entri plis saja tidak diakui
                            // sebagai kepemilikan; Almanak
                            // menampilkan x/ambang pada
                            // tanaman terkunci). Tanaman
                            // yang sudah dimiliki ikut
                            // dipromosikan ambangnya; yang
                            // belum, dibuat dengan x =
                            // ambang. Id tanpa data ambang
                            // (pemetaan tak terbukti)
                            // mempertahankan perilaku v1
                            // (x apa adanya / 0).
                            val byId = HashMap<Long, N.Obj>()
                            for (item in plis.items) {
                                val o = item as? N.Obj ?: continue
                                val p = numOf(get(o, "p")) ?: continue
                                byId[p] = o
                            }
                            for (id in unlockTargetIds()) {
                                val threshold = Pvz2Plants.unlockThreshold(id)
                                val existing = byId[id.toLong()]
                                if (existing == null) {
                                    plis.items.add(
                                        N.Obj(
                                            mutableListOf(
                                                "p" to numVarint(id.toLong()),
                                                "l" to numVarint(0),
                                                "x" to numVarint(threshold ?: 0),
                                                "m" to numVarint(0),
                                            )
                                        )
                                    )
                                } else if (threshold != null) {
                                    val cur = numOf(get(existing, "x")) ?: 0
                                    if (cur < threshold &&
                                        !setOrAddNum(existing, "x", threshold)
                                    ) {
                                        return null
                                    }
                                }
                            }
                        }
                        Op.AllPlantsMax -> {
                            // MAX SEMUA TANAMAN (§11.6):
                            // l dan m ditulis dalam build
                            // yang sama — tidak pernah ada
                            // keadaan m-tinggi/l-rendah di
                            // disk. x tidak disentuh.
                            for (item in plis.items) {
                                val o = item as? N.Obj ?: continue
                                val pid = numOf(get(o, "p")) ?: continue
                                val cap = Pvz2Plants.capOf(pid.toInt())
                                    ?: continue
                                if (cap <= 1) continue
                                if (!setOrAddNum(o, "l", (cap - 1).toLong())) {
                                    return null
                                }
                                if (!setOrAddNum(o, "m", MASTERY_MAX)) {
                                    return null
                                }
                            }
                        }
                        else -> return null
                    }
                }
                // Gerbang mastery (fail-closed): tanaman
                // wajib sudah level tampil maksimum pada
                // keadaan akhir build ini.
                for ((pid, mastery) in masteryEdits) {
                    val o = plantObj(pid) ?: return null
                    if (!lenientRanges &&
                        numOf(get(o, "l")) !=
                        (PLANT_LEVEL_EDIT_MAX - 1).toLong()
                    ) {
                        return null
                    }
                    if (!setNum(o, "m", mastery)) return null
                }
            }
            Kind.LOCAL_PROFILES -> {
                if (edits.isNotEmpty()) return null
                var worlds: Set<Int> = emptySet()
                for (op in ops) {
                    when (op) {
                        is Op.CompleteWorld -> {
                            if (worldById(op.worldId) == null) return null
                        }
                        Op.CompleteAllWorlds -> {}
                        else -> return null
                    }
                }
                worlds = completedWorldIds(ops)
                if (worlds.isNotEmpty() && !completeWorlds(doc, worlds)) return null
            }
            Kind.GLOBAL, Kind.DRAPER, Kind.LOOT -> return null
        }
        val built = serialize(doc) ?: return null
        // Verifikasi diri: hasil rakitan wajib lolos
        // parse ketat yang sama sebelum boleh ditulis.
        if (parse(doc.fileName, built) == null) return null
        return built
    }

    /**
     * Pindai edit manual terhadap rentang logika game
     * (push96 — edit manual bebas global, perintah Kas
     * 4 Des 00:19 WIB): daftar pelanggaran NILAI murni,
     * yaitu nilai yang secara struktural tetap bisa
     * ditulis (varint tak bertanda: >= 0; level tampil
     * >= 1 karena tersimpan basis-0) tetapi di luar
     * rentang wajar game. Dipakai dialog peringatan
     * simpan di MainActivity; [build] mode longgar
     * (lenientRanges) menulis nilai-nilai ini apa
     * adanya. Nilai bukan angka / kunci tak dikenal
     * BUKAN pelanggaran nilai — itu struktural dan
     * tetap ditolak build. Operasi tombol tidak pernah
     * memakai mode longgar.
     */
    fun manualEditIssues(
        doc: Doc,
        edits: Map<String, String>,
    ): List<ManualEditIssue> {
        val out = ArrayList<ManualEditIssue>()
        if (doc.kind != Kind.PLAYER_INFO) return out
        val data = doc.objdata() ?: return out
        val plis = get(data, "plis") as? N.Arr ?: return out
        fun plantObj(pid: Long): N.Obj? {
            for (item in plis.items) {
                val o = item as? N.Obj ?: continue
                if (numOf(get(o, "p")) == pid) return o
            }
            return null
        }
        fun plantLabel(pid: Long): String {
            val name = Pvz2Plants.nameOf(pid.toInt())
            return if (name != null) "$name (id $pid)" else "Tanaman id $pid"
        }
        val levelEdits = HashMap<Long, Long>()
        for ((key, raw) in edits) {
            if (key.startsWith("pvz2/plant/")) {
                val pid = key.removePrefix("pvz2/plant/").toLongOrNull()
                    ?: continue
                val v = raw.trim().toLongOrNull() ?: continue
                levelEdits[pid] = v
            }
        }
        for ((key, rawValue) in edits) {
            val value = rawValue.trim()
            when {
                key.startsWith("pvz2/curr/") -> {
                    val field = key.removePrefix("pvz2/curr/")
                    val label = CURRENCY_FIELDS
                        .firstOrNull { it.first == field }?.second ?: continue
                    val v = value.toLongOrNull() ?: continue
                    if (v > CURRENCY_MAX) {
                        out += ManualEditIssue(
                            key, label, value,
                            "wajarnya 0–999.999.999",
                        )
                    }
                }
                key.startsWith("pvz2/plant/") -> {
                    val pid = key.removePrefix("pvz2/plant/").toLongOrNull()
                        ?: continue
                    val v = value.toLongOrNull() ?: continue
                    if (v > PLANT_LEVEL_EDIT_MAX) {
                        out += ManualEditIssue(
                            key, "Level ${plantLabel(pid)}", value,
                            "wajarnya 1–$PLANT_LEVEL_EDIT_MAX",
                        )
                    }
                }
                key.startsWith("pvz2/seed/") -> {
                    val pid = key.removePrefix("pvz2/seed/").toLongOrNull()
                        ?: continue
                    val v = value.toLongOrNull() ?: continue
                    if (v > SEED_PACKET_MAX) {
                        out += ManualEditIssue(
                            key, "Paket Biji ${plantLabel(pid)}", value,
                            "wajarnya 0–99.999",
                        )
                    }
                }
                key.startsWith("pvz2/mastery/") -> {
                    val pid = key.removePrefix("pvz2/mastery/").toLongOrNull()
                        ?: continue
                    val v = value.toLongOrNull() ?: continue
                    if (v > MASTERY_MAX) {
                        out += ManualEditIssue(
                            key, "Mastery ${plantLabel(pid)}", value,
                            "wajarnya 0–$MASTERY_MAX",
                        )
                    }
                    val effective = levelEdits[pid]
                        ?: plantObj(pid)?.let { numOf(get(it, "l"))?.plus(1) }
                    if (effective != null &&
                        effective < PLANT_LEVEL_EDIT_MAX.toLong()
                    ) {
                        out += ManualEditIssue(
                            key, "Mastery ${plantLabel(pid)}", value,
                            "mastery wajarnya hanya terisi bila level " +
                                "tanaman sudah $PLANT_LEVEL_EDIT_MAX (maks); " +
                                "level efektif tanaman ini $effective",
                        )
                    }
                }
                key.startsWith("pvz2/power/") -> {
                    val v = value.toLongOrNull() ?: continue
                    if (v > POWERUP_COUNT_MAX) {
                        out += ManualEditIssue(
                            key,
                            "Power-up ${key.removePrefix("pvz2/power/")}",
                            value, "wajarnya 0–999.999",
                        )
                    }
                }
            }
        }
        return out
    }
}
