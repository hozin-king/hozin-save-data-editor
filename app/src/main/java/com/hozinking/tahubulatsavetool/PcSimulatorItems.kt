package com.hozinking.tahubulatsavetool

import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Katalog item + penambahan item PC Simulator (.pc) — v1.11.0.
 *
 * Katalog (prefab game v1.8.3):
 * - Item yang bisa ditambah langsung: prefab-nya ada di Resources
 *  game dengan nama == spawnId, jadi game me-load-nya dari save
 *  lewat Resources.Load(spawnId). Di luar daftar ini (komponen PC
 *  dalam kardus generik) tidak ditawarkan — format isi kardusnya
 *  di kolom data belum terverifikasi dari save asli.
 * - PC rakitan: item ditaruh di
 *  pos = insertPos + slotOffset dan
 *  rot = rotasi dunia insertPos, lalu menyambungkannya dengan
 *  Joint fisik. Sambungan TIDAK disimpan di save — game
 *  mendeteksinya ulang dari posisi saat save dimuat. Jadi PC
 *  rakitan di save = case + tiap komponen tepat di posisi
 *  slotnya (tanpa kardus/sampah). Tabel slot di bawah diekstrak
 *  dari prefab Case_ATX(Black) dan motherboard ATX.
 * - Penambahan item biasa (auto-nata): berderet di samping item
 *  terakhir (grid 5 per baris, jarak 0.7, lantai sama).
 * - PC tambang: rig tambang game ini adalah frame
 *  khusus spawnId "Miner" dengan slot Motherboard match 0
 *  (hanya Mini_ITX), GPU 8x di frame, Drive match 0 2x,
 *  dan Supply match 1 2x (hanya PSU 2kW). Aplikasi Miner
 *  di OS bernama "EZ Mining": skor tambang = jumlah Score
 *  semua GPU + CPU PC itu; mode BTC membayar
 *  skor/10000000 BTC per detik, mode tunai membayar
 *  skor/2000 dolar per detik.
 *  SSD rig ditulis dengan data persis pola save asli
 *  (System/boot.bin "pcos" + App Downloader.exe +
 *  EZ Mining.exe ukuran 673 sesuai App.size prefab),
 *  dan bios.order motherboard menunjuk id SSD itu.
 *  Rig ditaruh BERTUMPUK di ruangan besar lantai atas
 *  (Platform scene level6, permukaan y 64.74) — hanya
 *  save room 3. Frame ditumpuk langsung (rim atas prefab
 *  penuh, tidak ada komponen menonjol di atas +1.25),
 *  pitch tingkat 2.5, maks 4 tingkat di bawah lampu
 *  langit-langit y 76.47. Rig dasar tiap tumpukan
 *  dilengkapi meja kendali + monitor + keyboard dengan
 *  pola baku save contoh: monitor dan keyboard menumpu
 *  tepat di permukaan meja, dan monitorId motherboard
 *  menunjuk id monitor itu.
 *
 * v1.49.0: satu ketuk "+ Tambah PC Tambang" MEMENUHI
 * seluruh platform: 48 rig (12 tumpukan x 4 tingkat;
 * 3 pita z berjarak 14.3: tumpukan + meja pasangan +
 * meja kendali + gang 1.2) dan SETIAP rig — termasuk
 * tingkat atas — tersambung ke monitornya sendiri.
 * 12 meja (Table_1) masing-masing memuat 4 monitor
 * (2 baris x 2; AABB monitor 3.84 lebar → maksimal 2
 * per baris meja selebar 8.0) = 48 monitor persis.
 * Keyboard TIDAK lagi dipasang (perintah Kas: 1
 * monitor cukup untuk miner; keyboard di baris depan
 * meja juga terbukti bertabrakan volume dengan
 * monitor baris depan). Bila slot meja habis (mis.
 * terhalang keyboard susunan lama), monitor sisanya
 * ditaruh di lantai gang antar-pita (dasar monitor
 * == lantai, terbukti dari save contoh Classic) —
 * maksimal 10 titik luapan, lebih dari itu
 * gagal-aman. Pertanian penuh dari kosong = 876
 * entri (48 rig x 17 + 48 monitor + 12 meja).
 *
 * v1.49.0 juga: "Rapikan Area Gaming" (tidyGamingArea)
 * — PC rakitan pemain di LUAR zona tambang ditata
 * jadi deretan rapi di lantai areanya sendiri.
 * Pengelompokan: komponen (asal di dalam AABB lokal
 * casing + 0.3) milik casing itu; klaster = casing
 * berantai (lantai selisih <= 1.5 dan jarak xz
 * <= 12). Komponen yang terlepas/berhamburan
 * DIPASANG OTOMATIS ke slot kosong yang cocok (hanya
 * casing Case_ATX(Black) dan Miner yang peta slotnya
 * terbukti penuh; jenis lain fail-closed —
 * komponennya ditata rapi di samping deretan, tidak
 * dipasang). Grup lalu bergerak KAKU (rotasi yaw
 * kelipatan 90 derajat mode kelompok + delta posisi
 * sama) termasuk komponen yang baru terpasang;
 * barang lepas yang tidak kebagian slot dan menumpu
 * di lantai ditata di samping deretan. Item non-PC
 * tidak pernah dipindah. Bila satu komponen masuk
 * ke 2+ casing, seluruh operasi menolak
 * (fail-closed).
 *
 * v1.51.0 (perbaikan dari diagnosis uji in-game
 * v1.49.0, DIAGNOSIS_V149_INGAME): (1) klaster
 * Rapikan yang lantainya TERANGKAT dari lantai
 * dasar ruangan (mezzanine; selisih > 0.5) TIDAK
 * lagi direposisi — model lama menganggap lantai
 * tak terbatas dan casing mezzanine Kas jatuh
 * saat game memuat; klaster seperti itu hanya
 * dipasangi komponen di tempat. Ditambah uji
 * tumpuan fail-closed untuk semua klaster:
 * deretan disimulasikan dulu, dan jejak hasil
 * tiap casing harus berada di dalam bentangan
 * jejak asal klaster (toleransi 0.3); bila
 * tidak, grup tidak dipindahkan. (2) Tata Ulang
 * kini juga membuang entri YATIM lantai atas:
 * Monitor(Black) yang tidak dirujuk monitorId
 * mana pun dan SSD yang tidak dirujuk bios.order
 * mana pun DAN datanya persis templat SSD
 * tambang aplikasi — sisa operasi perantara yang
 * lolos dari penyapuan zona karena asal
 * posisinya di luar zona (fail-closed: ragu =
 * tidak dibuang). (3) Pitch tingkat tambang
 * 2.5 -> 2.515 (celah epsilon 0.015/tingkat
 * melawan ambles fisika kontak-pas 5-7 cm) dan
 * pitch deretan Rapikan 0.6 -> 0.65.
 *
 * v1.53.0 (WARNET_AND_MECHANICS.md): tombol
 * "Perbaiki Semua Komponen Rusak" (damaged := false
 * + health storage := 100.0 — di dalam game TIDAK
 * ADA jalur repair, damaged permanen; nilai sehat
 * dibaca game lewat FromData yang sama) dan tombol
 * "Tata Warnet Lantai Bawah" (9 meja x 2 stasiun =
 * 18 PC ATX terakit lengkap ber-OS + monitor +
 * keyboard di zona barat lantai bawah room 3;
 * strip selatan + mezzanine tidak disentuh; zona
 * terhalang entri asing -> batal fail-closed; set
 * yang sudah ada dibangun ulang set itu saja).
 * Auto-nyala dan preset mode BTC TIDAK dibuat:
 * terbukti mustahil dari save (daya murni runtime;
 * Miner.Start memaksa mode tunai tiap aplikasi
 * dibuka) — PC disiapkan siap satu klik saja.
 *
 * Semua fungsi mengubah entri itemData file yang sedang dibuka
 * (rawValue + editedText, pola yang sama dengan DetailActivity)
 * dan mengembalikan false tanpa mengubah apa pun bila gagal.
 */
object PcSimulatorItems {

    /** spawnId yang aman ditambah langsung (prefab Resources). */
    val DIRECT_ITEMS: List<String> = listOf(
        "Apson_A3",
        "BannerStand",
        "Bitcoin",
        "BoxRemovalBomb",
        "CardboardBox",
        "CardboardBox 2",
        "Case_ATX 2(Black)",
        "Case_ATX 2(White)",
        "Case_ATX(Black)",
        "Case_ATX(White)",
        "Case_ITX(Black)",
        "Case_ITX(Blue)",
        "Case_ITX(Green)",
        "Case_ITX(Red)",
        "Case_ITX(White)",
        "Case_ITX(Yellow)",
        "Chair",
        "Cover_ATX(Black)",
        "Cover_ATX(Glass)",
        "Cover_ATX(White)",
        "Cover_ITX(Black)",
        "Cover_ITX(Glass)",
        "Cover_ITX(White)",
        "Crate",
        "Crate_CRT_Monitor",
        "Crate_Case_ATX 2(Black)",
        "Crate_Case_ATX 2(White)",
        "Crate_Case_ATX(Black)",
        "Crate_Case_ATX(White)",
        "Crate_Case_ITX(Black)",
        "Crate_Case_ITX(Blue)",
        "Crate_Case_ITX(Green)",
        "Crate_Case_ITX(Red)",
        "Crate_Case_ITX(White)",
        "Crate_Case_ITX(Yellow)",
        "Crate_Cover_ATX(Glass)",
        "Crate_Cover_ITX(Glass)",
        "Crate_CurvedMonitor",
        "Crate_FlatMonitor",
        "Crate_Monitor 2(Blue)",
        "Crate_Monitor 2(Green)",
        "Crate_Monitor 2(Red)",
        "Crate_Monitor 2(White)",
        "Crate_Monitor 2(Yellow)",
        "Crate_Monitor(Black)",
        "Crate_Monitor(White)",
        "Crate_TV",
        "Crate_Table",
        "Cube",
        "GamingChair",
        "GamingChair_1",
        "GamingChair_2",
        "GamingChair_3",
        "Generator",
        "Gift",
        "Glue",
        "Hammer",
        "Headphone",
        "HeadphoneStand",
        "HolographicProjector",
        "Keyboard",
        "Laptop",
        "LedDisplay_Clock",
        "LedDisplay_PC",
        "LedDisplay_Rain",
        "LongCardboardBox",
        "MechanicalKeyboard",
        "MechanicalKeyboard_Red",
        "MechanicalKeyboard_White",
        "Miner",
        "MonitorStand",
        "Mouse",
        "Mug",
        "OfficeChair",
        "Paper",
        "PaperBall",
        "Part",
        "Part_1",
        "Part_2",
        "Part_3",
        "Part_4",
        "Part_5",
        "PictureFrameStand",
        "PrinterInk_C",
        "PrinterInk_K",
        "PrinterInk_M",
        "PrinterInk_Y",
        "PuoioPhone",
        "RotatingDisplayStand",
        "Table",
        "Table_1",
        "TestBench",
        "ToiletBowl",
        "VR_Glasses",
        "Webcam",
        "cover_atx_custom",
        "cover_atx_glass_custom",
        "cover_itx_custom",
        "cover_itx_glass_custom"
    )

    /** Titik terendah collider Case_ATX(Black) dari origin-nya. */
    private const val CASE_BOTTOM = -2.0

    /** Titik terendah collider frame Miner dari origin-nya. */
    private const val MINER_BOTTOM = -1.25

    /** Permukaan Platform besar lantai atas (scene room 3). */
    private const val UPSTAIRS_FLOOR_TOP = 64.74

    // Tata pertanian penuh area tambang (v1.49.0): 12
    // tumpukan x 4 tingkat = 48 rig dalam 3 pita z
    // (pitch 14.3: tumpukan 5.3 + sela 0.4 + meja
    // pasangan 3.5 + sela 0.4 + meja kendali 3.5 +
    // gang 1.2); tiap pita 2 pasang x (pitch 8.4),
    // tiap pasang 2 tumpukan (pitch 4.1). Pitch
    // tingkat = tinggi frame penuh 2.5 + celah
    // epsilon 0.015 (v1.51.0) = 2.515; maks 4
    // tingkat (puncak 74.785 < lampu langit-langit
    // 76.47). 12 meja: indeks = (pita*2 + pasang)*2 +
    // jenis (0 = meja pasangan, 1 = meja kendali).
    private const val MINING_TIERS = 4
    private const val MINING_TIER_PITCH = 2.515
    private const val MINING_MAX_RIGS = 48
    private const val MINING_PAIR_X0 = 10.24
    private const val MINING_PAIR_STEP_X = 8.4
    private const val MINING_BAND_Z0 = -20.9
    private const val MINING_BAND_STEP_Z = 14.3
    private const val FARM_DESKS = 12
    // Monitor di meja: asal meja y 66.3691 (dasar
    // -1.6291 di lantai 64.74), permukaan meja
    // 67.9982; asal monitor = permukaan + 1.53 (dasar
    // AABB monitor -1.53) = 69.5282. Slot meja: x meja
    // +/- 2.05, z meja -/+ 0.83 (baris belakang/depan).
    private const val DESK_ORIGIN_Y = 66.3691
    private const val MONITOR_Y = 69.5282
    // Titik luapan monitor di lantai gang antar-pita
    // (asal y = 64.74 + 1.53 = 66.27); dua titik strip
    // depan menghindari panel dinding (x 20.7..23.5).
    private val OVERFLOW_SPOTS: Array<DoubleArray> = arrayOf(
        doubleArrayOf(12.29, 66.27, -7.2), doubleArrayOf(16.39, 66.27, -7.2),
        doubleArrayOf(20.69, 66.27, -7.2), doubleArrayOf(24.79, 66.27, -7.2),
        doubleArrayOf(12.29, 66.27, 7.1), doubleArrayOf(16.39, 66.27, 7.1),
        doubleArrayOf(20.69, 66.27, 7.1), doubleArrayOf(24.79, 66.27, 7.1),
        doubleArrayOf(12.29, 66.27, 21.39), doubleArrayOf(16.39, 66.27, 21.39),
    )
    // Zona pembersihan tata ulang = volume Platform besar
    // (collider scene terbukti): x 10.04..26.79, z
    // -21.80..21.98, dari permukaan 64.74 ke atas.
    private const val ZONE_X0 = 10.04
    private const val ZONE_X1 = 26.79
    private const val ZONE_Z0 = -21.80
    private const val ZONE_Z1 = 21.98

    // Slot frame Miner (insertPos lokal terhadap akar frame,
    // hasil komposisi rantai transform prefab di
    // resources.assets; GPU terurut menurut z menaik).
    private val MINER_SLOTS: Map<String, List<DoubleArray>> = mapOf(
        "Motherboard" to listOf(doubleArrayOf(-0.3, -1.08, 1.4, 0.0, 1.0, 0.0, 0.0)),
        "Drive" to listOf(
            doubleArrayOf(0.914, -0.965, -1.748, 0.0, 0.0, 0.0, 1.0),
            doubleArrayOf(0.914, -0.615, -1.748, 0.0, 0.0, 0.0, 1.0),
        ),
        "Supply" to listOf(
            doubleArrayOf(-0.7, -0.7, -0.35, 0.0, -0.7071, 0.0, 0.7071),
            doubleArrayOf(-0.7, -0.7, -1.7, 0.0, -0.7071, 0.0, 0.7071),
        ),
        "GPU" to listOf(
            doubleArrayOf(0.074, 0.3855, -2.1776, 0.7071, 0.0, 0.0, 0.7071),
            doubleArrayOf(0.074, 0.3855, -1.5576, 0.7071, 0.0, 0.0, 0.7071),
            doubleArrayOf(0.074, 0.3855, -0.9376, 0.7071, 0.0, 0.0, 0.7071),
            doubleArrayOf(0.074, 0.3855, -0.3176, 0.7071, 0.0, 0.0, 0.7071),
            doubleArrayOf(0.074, 0.3855, 0.3024, 0.7071, 0.0, 0.0, 0.7071),
            doubleArrayOf(0.074, 0.3855, 0.9224, 0.7071, 0.0, 0.0, 0.7071),
            doubleArrayOf(0.074, 0.3855, 1.5424, 0.7071, 0.0, 0.0, 0.7071),
            doubleArrayOf(0.074, 0.3855, 2.1624, 0.7071, 0.0, 0.0, 0.7071),
        ),
    )

    // Slot motherboard Mini_ITX (satu-satunya yang cocok di
    // slot Motherboard frame Miner, match 0).
    private val MINI_ITX_SLOTS: Map<String, List<DoubleArray>> = mapOf(
        "CPU" to listOf(doubleArrayOf(0.01, 0.073, -0.26, 0.0, 0.0, 0.0, 1.0)),
        "Cooler" to listOf(doubleArrayOf(0.01, 0.636, -0.26, 0.0, 0.0, 0.0, 1.0)),
        "RAM" to listOf(
            doubleArrayOf(-0.8504, 0.27, -0.1124, 0.5, -0.5, 0.5, 0.5),
            doubleArrayOf(-0.7496, 0.27, -0.1124, 0.5, -0.5, 0.5, 0.5),
        ),
    )

    // Slot per target: [px, py, pz, qx, qy, qz, qw] = insertPos
    // dalam frame induknya (case / motherboard).
    private val CASE_SLOTS: Map<String, List<DoubleArray>> = mapOf(
        "Cover" to listOf(doubleArrayOf(0.9125, 0.0, 0.0, 0.0, 0.70711, 0.0, 0.70711)),
        "Drive" to listOf(doubleArrayOf(-0.135, -0.615, 1.714, 0.0, -0.70711, 0.0, 0.70711), doubleArrayOf(-0.135, -1.015, 1.714, 0.0, -0.70711, 0.0, 0.70711), doubleArrayOf(-0.135, -1.415, 1.714, 0.0, -0.70711, 0.0, 0.70711), doubleArrayOf(-0.135, -1.815, 1.714, 0.0, -0.70711, 0.0, 0.70711)),
        "Fan" to listOf(doubleArrayOf(0.275, 1.15, -2.11, 0.70711, 0.0, 0.0, 0.70711)),
        "Motherboard" to listOf(doubleArrayOf(-0.72, 0.44, -0.835, 0.5, 0.5, -0.5, 0.5)),
        "Supply" to listOf(doubleArrayOf(-0.0875, -1.55, -1.5, 0.0, 1.0, 0.0, 0.0)),
    )

    private val MOBO_SLOTS: Map<String, List<DoubleArray>> = mapOf(
        "CPU" to listOf(doubleArrayOf(0.18, 0.073, -0.76, 0.0, 0.0, 0.0, 1.0)),
        "Cooler" to listOf(doubleArrayOf(0.18, 0.636, -0.76, 0.0, 0.0, 0.0, 1.0)),
        "GPU" to listOf(doubleArrayOf(-0.04713, 0.5305, 0.43859, 0.70711, 0.0, 0.0, 0.70711), doubleArrayOf(-0.04713, 0.5305, 1.07306, 0.70711, 0.0, 0.0, 0.70711)),
        "RAM" to listOf(doubleArrayOf(-0.9324, 0.27, -0.61242, 0.5, -0.5, 0.5, 0.5), doubleArrayOf(-0.8316, 0.27, -0.61242, 0.5, -0.5, 0.5, 0.5), doubleArrayOf(-0.6804, 0.27, -0.61242, 0.5, -0.5, 0.5, 0.5), doubleArrayOf(-0.5796, 0.27, -0.61242, 0.5, -0.5, 0.5, 0.5)),
        "USB" to listOf(doubleArrayOf(1.5, 0.115, -0.997, 0.0, -0.70711, 0.0, 0.70711)),
    )

    /** slotOffset per spawnId komponen rakitan. */
    private val SLOT_OFFSETS: Map<String, DoubleArray> = mapOf(
        "ATX" to doubleArrayOf(0.0, 0.0, 0.0),
        "CPU i5-8400" to doubleArrayOf(0.0, 0.0, 0.0),
        "Cooler" to doubleArrayOf(0.0, 0.0, 0.0),
        "RAM 8GB" to doubleArrayOf(0.0, 0.0, 0.0),
        "GTX1070" to doubleArrayOf(0.0, 0.0, 0.0),
        "PSU 500W" to doubleArrayOf(0.0, 0.0, 0.0),
        "SSD 512GB" to doubleArrayOf(0.0, 0.0, 0.0),
        "Cover_ATX(Glass)" to doubleArrayOf(0.0, 0.0, 0.0),
        "CaseFan" to doubleArrayOf(0.0, 0.0, 0.0),
    )

    /** (spawnId, induk, target slot, indeks slot) — urutan rakit. */
    private val PC_BUILD: List<Array<Any?>> = listOf(
        arrayOf("Case_ATX(Black)", null, null, 0),
        arrayOf("ATX", "case", "Motherboard", 0),
        arrayOf("CPU i5-8400", "mobo", "CPU", 0),
        arrayOf("Cooler", "mobo", "Cooler", 0),
        arrayOf("RAM 8GB", "mobo", "RAM", 0),
        arrayOf("RAM 8GB", "mobo", "RAM", 1),
        arrayOf("GTX1070", "mobo", "GPU", 0),
        arrayOf("PSU 500W", "case", "Supply", 0),
        arrayOf("SSD 512GB", "case", "Drive", 0),
        arrayOf("Cover_ATX(Glass)", "case", "Cover", 0),
        arrayOf("CaseFan", "case", "Fan", 0),
    )

    // Pembulatan 4 desimal half-even atas nilai biner
    // eksak — semantik yang sama dengan round model
    // Python yang menjadi rujukan gerbang (v1.49.0;
    // sebelumnya (v*10000).roundToInt yang berbeda
    // tepat di batas.00005 pada komponen rotasi hasil
    // pemasangan otomatis).
    private fun round4(v: Double): Double =
        BigDecimal(v).setScale(4, RoundingMode.HALF_EVEN).toDouble()

    private fun qmul(a: DoubleArray, b: DoubleArray): DoubleArray {
        val (ax, ay, az, aw) = a
        val (bx, by, bz, bw) = b
        return doubleArrayOf(
            aw * bx + ax * bw + ay * bz - az * by,
            aw * by - ax * bz + ay * bw + az * bx,
            aw * bz + ax * by - ay * bx + az * bw,
            aw * bw - ax * bx - ay * by - az * bz,
        )
    }

    private fun qrot(q: DoubleArray, v: DoubleArray): DoubleArray {
        val (x, y, z, w) = q
        val cx = y * v[2] - z * v[1]
        val cy = z * v[0] - x * v[2]
        val cz = x * v[1] - y * v[0]
        val dx = y * cz - z * cy
        val dy = z * cx - x * cz
        val dz = x * cy - y * cx
        return doubleArrayOf(
            v[0] + 2 * (dx + w * cx),
            v[1] + 2 * (dy + w * cy),
            v[2] + 2 * (dz + w * cz),
        )
    }

    /** pos/rot dunia item di slot: TransformPoint(slotOffset) + rotasi insertPos. */
    private fun place(
        parentPos: DoubleArray, parentRot: DoubleArray,
        ins: DoubleArray, slotOffset: DoubleArray,
    ): Pair<DoubleArray, DoubleArray> {
        val insPos = doubleArrayOf(ins[0], ins[1], ins[2])
        val insRot = doubleArrayOf(ins[3], ins[4], ins[5], ins[6])
        val p = qrot(parentRot, insPos)
        val wpos = doubleArrayOf(parentPos[0] + p[0], parentPos[1] + p[1], parentPos[2] + p[2])
        val wrot = qmul(parentRot, insRot)
        val o = qrot(wrot, slotOffset)
        return doubleArrayOf(wpos[0] + o[0], wpos[1] + o[1], wpos[2] + o[2]) to wrot
    }

    private fun entryJson(spawnId: String, id: Int, pos: DoubleArray, rot: DoubleArray): JSONObject {
        val data = JSONObject()
        data.put("glue", false)
        return entryJson(spawnId, id, pos, rot, data)
    }

    private fun entryJson(
        spawnId: String, id: Int, pos: DoubleArray, rot: DoubleArray,
        data: JSONObject,
    ): JSONObject {
        val e = JSONObject()
        e.put("spawnId", spawnId)
        e.put("id", id)
        val p = JSONObject()
        p.put("x", round4(pos[0])); p.put("y", round4(pos[1])); p.put("z", round4(pos[2]))
        e.put("pos", p)
        val r = JSONObject()
        r.put("x", round4(rot[0])); r.put("y", round4(rot[1])); r.put("z", round4(rot[2])); r.put("w", round4(rot[3]))
        e.put("rot", r)
        e.put("data", data)
        return e
    }

    /** Anchor penempatan: posisi item terakhir, atau posisi pemain bila belum ada item. */
    private fun anchor(file: SaveFile, items: JSONArray): DoubleArray? {
        if (items.length() > 0) {
            val pos = items.getJSONObject(items.length() - 1).getJSONObject("pos")
            return doubleArrayOf(pos.getDouble("x"), pos.getDouble("y"), pos.getDouble("z"))
        }
        val pd = file.entries.firstOrNull { it.key == "playerData" } ?: return null
        val o = JSONObject(pd.rawValue)
        return doubleArrayOf(o.getDouble("x"), o.getDouble("y"), o.getDouble("z"))
    }

    /** Tempel entri baru ke array itemData + commit ke entri (dirty). */
    private fun appendEntries(file: SaveFile, newEntries: List<JSONObject>): Boolean {
        val entry = file.entries.firstOrNull { it.key == "itemData" } ?: return false
        return try {
            val items = JSONArray(entry.rawValue)
            for (e in newEntries) items.put(e)
            val text = items.toString()
            entry.rawValue = text
            entry.editedText = text
            true
        } catch (ex: Exception) {
            false
        }
    }

    private fun usedIds(items: JSONArray): MutableSet<Int> {
        val used = HashSet<Int>()
        for (i in 0 until items.length()) {
            val id = items.getJSONObject(i).optInt("id", 0)
            if (id != 0) used.add(id)
        }
        return used
    }

    private fun nextId(used: MutableSet<Int>): Int {
        var id = Random.nextInt(1, Int.MAX_VALUE)
        while (id in used) id = Random.nextInt(1, Int.MAX_VALUE)
        used.add(id)
        return id
    }

    private fun itemDataArray(file: SaveFile): JSONArray? {
        val entry = file.entries.firstOrNull { it.key == "itemData" } ?: return null
        return try {
            JSONArray(entry.rawValue)
        } catch (ex: Exception) {
            null
        }
    }

    /**
     * Tambah item lepas (auto-nata): berderet di samping item
     * terakhir, grid 5 per baris, jarak 0.7, lantai/ketinggian sama.
     * spawnId di luar DIRECT_ITEMS ditolak.
     */
    fun addItems(file: SaveFile, spawnIds: List<String>): Boolean {
        if (!file.isPcSimulator) return false
        if (spawnIds.any { it !in DIRECT_ITEMS }) return false
        val items = itemDataArray(file) ?: return false
        val a = anchor(file, items) ?: return false
        val used = usedIds(items)
        val newEntries = ArrayList<JSONObject>()
        for ((n, sid) in spawnIds.withIndex()) {
            val col = n % 5
            val row = n / 5
            val pos = doubleArrayOf(a[0] + 0.7 * (col + 1), a[1] + 0.05, a[2] + 0.7 * row)
            newEntries.add(entryJson(sid, nextId(used), pos, doubleArrayOf(0.0, 0.0, 0.0, 1.0)))
        }
        return appendEntries(file, newEntries)
    }

    /**
     * Spawn satu PC rakitan utuh (11 item) di samping item
     * terakhir: Case ATX (Black) + motherboard ATX + i5-8400 +
     * Cooler + RAM 8GB x2 + GTX 1070 + PSU 500W + SSD 512GB +
     * Cover kaca + Case Fan, tiap komponen tepat di slotnya.
     */
    fun buildPc(file: SaveFile): Boolean {
        if (!file.isPcSimulator) return false
        val items = itemDataArray(file) ?: return false
        val a = anchor(file, items) ?: return false
        val used = usedIds(items)
        val floorTop = a[1] - 0.03
        val casePos = doubleArrayOf(a[0] + 3.6, floorTop - CASE_BOTTOM, a[2])
        val caseRot = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
        val frames = HashMap<String, Pair<DoubleArray, DoubleArray>>()
        val newEntries = ArrayList<JSONObject>()
        for (part in PC_BUILD) {
            val sid = part[0] as String
            val parent = part[1] as String?
            val target = part[2] as String?
            val idx = part[3] as Int
            val pos: DoubleArray
            val rot: DoubleArray
            if (parent == null) {
                pos = casePos; rot = caseRot
                frames["case"] = pos to rot
            } else {
                val slots = if (parent == "case") CASE_SLOTS else MOBO_SLOTS
                val ins = slots[target]?.getOrNull(idx) ?: return false
                val (pp, pr) = frames[parent] ?: return false
                val off = SLOT_OFFSETS[sid] ?: doubleArrayOf(0.0, 0.0, 0.0)
                val placed = place(pp, pr, ins, off)
                pos = placed.first; rot = placed.second
                if (sid == "ATX") frames["mobo"] = pos to rot
            }
            newEntries.add(entryJson(sid, nextId(used), pos, rot))
        }
        return appendEntries(file, newEntries)
    }

    /** Data SSD rig tambang: pola persis save asli game. */
    private fun miningStorageData(): JSONObject {
        fun f(path: String, content: String, hidden: Boolean, size: Int): JSONObject {
            val o = JSONObject()
            o.put("path", path)
            o.put("content", content)
            o.put("hidden", hidden)
            o.put("size", size)
            o.put("StorageSize", size)
            return o
        }
        val files = JSONArray()
        files.put(f("App Downloader.exe", "", false, 432))
        files.put(f("EZ Mining.exe", "", false, 673))
        files.put(f("System/boot.bin", "pcos", true, 60000))
        val d = JSONObject()
        d.put("storageName", "Local Disk")
        d.put("password", "")
        d.put("files", files)
        d.put("uptime", 0.0)
        d.put("health", 100.0)
        d.put("damaged", false)
        d.put("glue", false)
        return d
    }

    /** Posisi frame rig indeks n pada tata pertanian penuh. */
    private fun farmFramePos(n: Int): DoubleArray {
        val stack = n / MINING_TIERS
        val tier = n % MINING_TIERS
        val band = stack / 4
        val pair = (stack / 2) % 2
        val s = stack % 2
        return doubleArrayOf(
            MINING_PAIR_X0 + pair * MINING_PAIR_STEP_X + 2.05 + 4.1 * s,
            UPSTAIRS_FLOOR_TOP - MINER_BOTTOM + tier * MINING_TIER_PITCH,
            MINING_BAND_Z0 + band * MINING_BAND_STEP_Z + 2.65,
        )
    }

    /** Posisi asal meja indeks d (0..11). */
    private fun farmDeskPos(d: Int): DoubleArray {
        val band = d / 4
        val pair = (d % 4) / 2
        val kind = d % 2
        return doubleArrayOf(
            MINING_PAIR_X0 + pair * MINING_PAIR_STEP_X + 4.0,
            DESK_ORIGIN_Y,
            MINING_BAND_Z0 + band * MINING_BAND_STEP_Z + if (kind == 0) 7.45 else 11.35,
        )
    }

    /** 4 slot monitor meja d: [belakang-kiri, belakang-kanan, depan-kiri, depan-kanan]. */
    private fun farmDeskSlots(d: Int): Array<DoubleArray> {
        val dp = farmDeskPos(d)
        return arrayOf(
            doubleArrayOf(dp[0] - 2.05, MONITOR_Y, dp[2] - 0.83),
            doubleArrayOf(dp[0] + 2.05, MONITOR_Y, dp[2] - 0.83),
            doubleArrayOf(dp[0] - 2.05, MONITOR_Y, dp[2] + 0.83),
            doubleArrayOf(dp[0] + 2.05, MONITOR_Y, dp[2] + 0.83),
        )
    }

    /** True bila asal Monitor/Keyboard yang ada menabrak AABB slot yang diperluas. */
    private fun slotBlocked(items: JSONArray, slot: DoubleArray): Boolean {
        for (i in 0 until items.length()) {
            val o = items.getJSONObject(i)
            val sid = o.optString("spawnId")
            if (sid != "Monitor(Black)" && sid != "Keyboard") continue
            val p = o.getJSONObject("pos")
            if (kotlin.math.abs(p.getDouble("x") - slot[0]) <= 2.92 &&
                kotlin.math.abs(p.getDouble("y") - slot[1]) <= 2.53 &&
                kotlin.math.abs(p.getDouble("z") - slot[2]) <= 1.30
            ) {
                return true
            }
        }
        return false
    }

    /** True bila Table_1 sudah berdiri di posisi meja d. */
    private fun deskExists(items: JSONArray, dp: DoubleArray): Boolean {
        for (i in 0 until items.length()) {
            val o = items.getJSONObject(i)
            if (o.optString("spawnId") != "Table_1") continue
            val p = o.getJSONObject("pos")
            if (kotlin.math.abs(p.getDouble("x") - dp[0]) <= 0.5 &&
                kotlin.math.abs(p.getDouble("y") - dp[1]) <= 0.5 &&
                kotlin.math.abs(p.getDouble("z") - dp[2]) <= 0.5
            ) {
                return true
            }
        }
        return false
    }

    /**
     * Alokasi monitor untuk rig [from, to): per rig IntArray
     * [jenis, a, b, c] — jenis 0 = meja (a = indeks meja,
     * b = indeks slot, c = 1 bila meja baru dibuat); jenis
     * 1 = luapan lantai (a = indeks titik luapan). Urutan
     * pilihan: meja pasangan sendiri, meja kendali sendiri,
     * meja pasangan lain, meja kendali lain, semua meja.
     * Null bila slot meja + titik luapan habis.
     */
    private fun farmAllocate(items: JSONArray, from: Int, to: Int): ArrayList<IntArray>? {
        val used = HashSet<Int>()
        val blocked = HashSet<Int>()
        val exists = BooleanArray(FARM_DESKS)
        for (d in 0 until FARM_DESKS) {
            val dp = farmDeskPos(d)
            exists[d] = deskExists(items, dp)
            val slots = farmDeskSlots(d)
            for (s in 0 until 4) {
                if (slotBlocked(items, slots[s])) blocked.add(d * 10 + s)
            }
        }
        val freeSpots = ArrayList<Int>()
        for (i in OVERFLOW_SPOTS.indices) {
            if (!slotBlocked(items, OVERFLOW_SPOTS[i])) freeSpots.add(i)
        }
        val plan = ArrayList<IntArray>()
        val created = HashSet<Int>()
        for (n in from until to) {
            val stack = n / MINING_TIERS
            val band = stack / 4
            val pair = (stack / 2) % 2
            val other = 1 - pair
            val pref = ArrayList<Int>()
            pref.add((band * 2 + pair) * 2)
            pref.add((band * 2 + pair) * 2 + 1)
            pref.add((band * 2 + other) * 2)
            pref.add((band * 2 + other) * 2 + 1)
            for (d in 0 until FARM_DESKS) if (d !in pref) pref.add(d)
            var chosenD = -1
            var chosenS = -1
            for (d in pref) {
                for (s in 0 until 4) {
                    val key = d * 10 + s
                    if (key !in used && key !in blocked) {
                        chosenD = d
                        chosenS = s
                        break
                    }
                }
                if (chosenD >= 0) break
            }
            if (chosenD < 0) {
                if (freeSpots.isEmpty()) return null
                plan.add(intArrayOf(1, freeSpots.removeAt(0), 0, 0))
                continue
            }
            used.add(chosenD * 10 + chosenS)
            val newDesk = !exists[chosenD] && chosenD !in created
            if (newDesk) created.add(chosenD)
            plan.add(intArrayOf(0, chosenD, chosenS, if (newDesk) 1 else 0))
        }
        return plan
    }

    /** Uji titik asal entri di dalam volume Platform besar. */
    private fun inMiningZone(x: Double, y: Double, z: Double): Boolean =
        x >= ZONE_X0 && x <= ZONE_X1 && z >= ZONE_Z0 && z <= ZONE_Z1 &&
            y >= UPSTAIRS_FLOOR_TOP

    /** Jumlah frame Miner di lantai atas (y > 60) pada daftar items. */
    private fun countUpstairsRigs(items: JSONArray): Int {
        var n = 0
        for (i in 0 until items.length()) {
            val o = items.getJSONObject(i)
            if (o.optString("spawnId") == "Miner" &&
                o.getJSONObject("pos").getDouble("y") > 60.0
            ) {
                n++
            }
        }
        return n
    }

    /**
     * Bangun 17 entri satu rig tambang pada posisi frame
     * tertentu dengan monitorId tertentu: frame Miner +
     * SSD 512GB (OS + EZ Mining) + Mini_ITX (bios
     * menunjuk SSD itu) + CPU i7-14700K + Cooler +
     * RAM 8GB x2 + RTX3080Ti x8 di slot GPU frame +
     * PSU 2kW x2.
     */
    private fun buildOneRig(
        framePos: DoubleArray,
        monitorId: Int,
        used: MutableSet<Int>,
        out: ArrayList<JSONObject>,
    ) {
        val frameRot = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
        val zero = doubleArrayOf(0.0, 0.0, 0.0)
        fun hwData(): JSONObject {
            val d = JSONObject()
            d.put("damaged", false)
            d.put("glue", false)
            return d
        }
        // Frame Miner (case): data bawaan case {"glue": false}.
        out.add(entryJson("Miner", nextId(used), framePos, frameRot))
        // SSD lebih dulu: id-nya dirujuk bios.order motherboard.
        val ssdId = nextId(used)
        val ssdPlaced = place(
            framePos, frameRot, MINER_SLOTS.getValue("Drive")[0], zero,
        )
        out.add(
            entryJson("SSD 512GB", ssdId, ssdPlaced.first, ssdPlaced.second, miningStorageData()),
        )
        // Motherboard Mini_ITX di slot frame.
        val moboPlaced = place(
            framePos, frameRot, MINER_SLOTS.getValue("Motherboard")[0], zero,
        )
        val moboData = JSONObject()
        moboData.put("bios", JSONObject().put("order", JSONArray().put(ssdId)))
        moboData.put("damaged", false)
        moboData.put("glue", false)
        moboData.put("monitorId", monitorId)
        out.add(
            entryJson("Mini_ITX", nextId(used), moboPlaced.first, moboPlaced.second, moboData),
        )
        val moboPos = moboPlaced.first
        val moboRot = moboPlaced.second
        // Komponen di motherboard.
        val cpuPlaced = place(moboPos, moboRot, MINI_ITX_SLOTS.getValue("CPU")[0], zero)
        out.add(entryJson("CPU i7-14700K", nextId(used), cpuPlaced.first, cpuPlaced.second, hwData()))
        val coolerPlaced = place(moboPos, moboRot, MINI_ITX_SLOTS.getValue("Cooler")[0], zero)
        out.add(entryJson("Cooler", nextId(used), coolerPlaced.first, coolerPlaced.second, hwData()))
        for (ins in MINI_ITX_SLOTS.getValue("RAM")) {
            val ramPlaced = place(moboPos, moboRot, ins, zero)
            out.add(entryJson("RAM 8GB", nextId(used), ramPlaced.first, ramPlaced.second, hwData()))
        }
        // 8 GPU di slot frame + 2 PSU 2kW di slot Supply frame.
        for (ins in MINER_SLOTS.getValue("GPU")) {
            val gpuPlaced = place(framePos, frameRot, ins, zero)
            out.add(entryJson("RTX3080Ti", nextId(used), gpuPlaced.first, gpuPlaced.second, hwData()))
        }
        for (ins in MINER_SLOTS.getValue("Supply")) {
            val psuPlaced = place(framePos, frameRot, ins, zero)
            out.add(entryJson("PSU 2kW", nextId(used), psuPlaced.first, psuPlaced.second, hwData()))
        }
    }

    /**
     * Bangun entri untuk MEMENUHI pertanian: semua rig
     * dari jumlah yang sudah ada sampai 48, tiap rig
     * dengan monitornya sendiri (meja baru dibuat lebih
     * dulu bila rig memakainya; monitor luapan ditaruh
     * di lantai gang). Null bila sudah penuh atau slot
     * monitor habis.
     */
    private fun buildFarmEntries(
        items: JSONArray,
        used: MutableSet<Int>,
    ): ArrayList<JSONObject>? {
        val existing = countUpstairsRigs(items)
        if (existing >= MINING_MAX_RIGS) return null
        val plan = farmAllocate(items, existing, MINING_MAX_RIGS) ?: return null
        val frameRot = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
        val newEntries = ArrayList<JSONObject>()
        fun hwData(): JSONObject {
            val d = JSONObject()
            d.put("damaged", false)
            d.put("glue", false)
            return d
        }
        for (i in plan.indices) {
            val n = existing + i
            val pl = plan[i]
            val monPos: DoubleArray
            if (pl[0] == 0) {
                if (pl[3] == 1) {
                    newEntries.add(
                        entryJson("Table_1", nextId(used), farmDeskPos(pl[1]), frameRot),
                    )
                }
                monPos = farmDeskSlots(pl[1])[pl[2]]
            } else {
                monPos = OVERFLOW_SPOTS[pl[1]]
            }
            // Monitor lebih dulu: id-nya dirujuk motherboard.
            val monitorId = nextId(used)
            newEntries.add(
                entryJson("Monitor(Black)", monitorId, monPos, frameRot, hwData()),
            )
            buildOneRig(farmFramePos(n), monitorId, used, newEntries)
        }
        return newEntries
    }

    /**
     * Rencana penuhi pertanian: [jumlah rig baru, jumlah
     * monitor baru, jumlah meja baru, total entri baru].
     * Semua nol bila pertanian sudah penuh (48 rig).
     * Null bila bukan save PC Simulator room 3 atau slot
     * monitor habis.
     */
    fun miningFillPlan(file: SaveFile): IntArray? {
        if (!file.isPcSimulator) return null
        val room = file.entries.firstOrNull { it.key == "room" }
            ?.rawValue?.trim()?.toIntOrNull()
        if (room != 3) return null
        val items = itemDataArray(file) ?: return null
        val existing = countUpstairsRigs(items)
        if (existing >= MINING_MAX_RIGS) return intArrayOf(0, 0, 0, 0)
        val plan = farmAllocate(items, existing, MINING_MAX_RIGS) ?: return null
        var desks = 0
        for (pl in plan) if (pl[0] == 0 && pl[3] == 1) desks++
        val rigs = MINING_MAX_RIGS - existing
        return intArrayOf(rigs, rigs, desks, rigs * 18 + desks)
    }

    /**
     * Penuhi pertanian tambang: pasang SEMUA rig yang
     * belum ada sampai penuh 48 rig (12 tumpukan x 4
     * tingkat), SETIAP rig tersambung ke monitornya
     * sendiri (di meja kendali, atau di lantai gang bila
     * slot meja habis). Skor per rig 60250 = 0.006025
     * BTC/detik atau 30 dolar/detik saat EZ Mining
     * berjalan di game. Hanya save room 3 (rumah dua
     * lantai). Mengembalikan false tanpa mengubah apa
     * pun bila sudah penuh atau syarat tidak terpenuhi.
     */
    fun buildMiningRig(file: SaveFile): Boolean {
        if (!file.isPcSimulator) return false
        val room = file.entries.firstOrNull { it.key == "room" }
            ?.rawValue?.trim()?.toIntOrNull()
        if (room != 3) return false
        val items = itemDataArray(file) ?: return false
        val used = usedIds(items)
        val newEntries = buildFarmEntries(items, used) ?: return false
        return appendEntries(file, newEntries)
    }

    /**
     * Jumlah entri yang asal posisinya berada di zona
     * Platform besar lantai atas (yang akan dibuang oleh
     * tata ulang). -1 bila bukan save PC Simulator room 3
     * atau itemData tidak terbaca.
     */
    fun miningZoneCount(file: SaveFile): Int {
        if (!file.isPcSimulator) return -1
        val room = file.entries.firstOrNull { it.key == "room" }
            ?.rawValue?.trim()?.toIntOrNull()
        if (room != 3) return -1
        val items = itemDataArray(file) ?: return -1
        var n = 0
        for (i in 0 until items.length()) {
            val pos = items.getJSONObject(i).getJSONObject("pos")
            if (inMiningZone(
                    pos.getDouble("x"), pos.getDouble("y"), pos.getDouble("z"),
                )
            ) {
                n++
            }
        }
        return n
    }

    /** Bandingkan dua nilai JSON secara struktural (angka dibandingkan sebagai double). */
    private fun jsonEquals(a: Any?, b: Any?): Boolean {
        if (a is JSONObject && b is JSONObject) {
            if (a.length() != b.length()) return false
            val keys = a.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (!b.has(k) || !jsonEquals(a.get(k), b.get(k))) return false
            }
            return true
        }
        if (a is JSONArray && b is JSONArray) {
            if (a.length() != b.length()) return false
            for (i in 0 until a.length()) {
                if (!jsonEquals(a.get(i), b.get(i))) return false
            }
            return true
        }
        if (a is Number && b is Number) return a.toDouble() == b.toDouble()
        return a == b
    }

    /**
     * Indeks entri YATIM lantai atas (v1.51.0): asal
     * y > 60, berupa Monitor(Black) yang tidak dirujuk
     * monitorId mana pun, atau SSD (set SATA) yang
     * tidak dirujuk bios.order mana pun DAN datanya
     * persis templat SSD tambang aplikasi. Fail-closed:
     * entri yang meragukan (data hilang, masih
     * dirujuk, di lantai bawah) tidak pernah masuk.
     */
    private fun miningOrphanIndices(items: JSONArray): ArrayList<Int> {
        val monRefs = HashSet<Int>()
        val biosRefs = HashSet<Int>()
        for (i in 0 until items.length()) {
            val d = items.getJSONObject(i).optJSONObject("data") ?: continue
            val mid = d.optInt("monitorId", 0)
            if (mid != 0) monRefs.add(mid)
            val bios = d.optJSONObject("bios") ?: continue
            val order = bios.optJSONArray("order") ?: continue
            for (j in 0 until order.length()) biosRefs.add(order.optInt(j))
        }
        val tmpl = miningStorageData()
        val out = ArrayList<Int>()
        for (i in 0 until items.length()) {
            val o = items.getJSONObject(i)
            if (o.getJSONObject("pos").getDouble("y") <= 60.0) continue
            val sid = o.optString("spawnId")
            val id = o.optInt("id", 0)
            if (sid == "Monitor(Black)") {
                if (id !in monRefs) out.add(i)
            } else if (sid in SATA_SET_TIDY) {
                val d = o.optJSONObject("data")
                if (id !in biosRefs && d != null && jsonEquals(d, tmpl)) out.add(i)
            }
        }
        return out
    }

    /**
     * Rencana tata ulang area tambang: [jumlah entri
     * yang akan dibuang dari zona platform, jumlah
     * entri yatim lantai atas di luar zona yang ikut
     * dibuang]. Null bila bukan save PC Simulator
     * room 3 atau itemData tidak terbaca.
     */
    fun miningRearrangePlan(file: SaveFile): IntArray? {
        if (!file.isPcSimulator) return null
        val room = file.entries.firstOrNull { it.key == "room" }
            ?.rawValue?.trim()?.toIntOrNull()
        if (room != 3) return null
        val items = itemDataArray(file) ?: return null
        var zone = 0
        val kept = JSONArray()
        for (i in 0 until items.length()) {
            val o = items.getJSONObject(i)
            val pos = o.getJSONObject("pos")
            if (inMiningZone(
                    pos.getDouble("x"), pos.getDouble("y"), pos.getDouble("z"),
                )
            ) {
                zone++
            } else {
                kept.put(o)
            }
        }
        return intArrayOf(zone, miningOrphanIndices(kept).size)
    }

    /**
     * Tata ulang area tambang: buang SEMUA entri yang asal
     * posisinya di zona Platform besar lantai atas, lalu
     * pasang pertanian PENUH dari nol (48 rig + 48 monitor
     * + 12 meja = 876 item dari zona kosong). Entri di
     * luar zona tidak disentuh KECUALI yatim lantai atas
     * hasil audit (lihat miningOrphanIndices). Hanya
     * save room 3.
     * Mengembalikan false tanpa mengubah apa pun bila
     * syarat tidak terpenuhi.
     */
    fun rearrangeMiningArea(file: SaveFile): Boolean {
        if (!file.isPcSimulator) return false
        val room = file.entries.firstOrNull { it.key == "room" }
            ?.rawValue?.trim()?.toIntOrNull()
        if (room != 3) return false
        val entry = file.entries.firstOrNull { it.key == "itemData" } ?: return false
        val items = try {
            JSONArray(entry.rawValue)
        } catch (ex: Exception) {
            return false
        }
        var kept = JSONArray()
        for (i in 0 until items.length()) {
            val o = items.getJSONObject(i)
            val pos = o.getJSONObject("pos")
            if (!inMiningZone(
                    pos.getDouble("x"), pos.getDouble("y"), pos.getDouble("z"),
                )
            ) {
                kept.put(o)
            }
        }
        // Audit yatim lantai atas (v1.51.0): monitor/SSD
        // sisa tak-terujuk di luar zona ikut dibuang.
        val orphanIdx = miningOrphanIndices(kept).toHashSet()
        if (orphanIdx.isNotEmpty()) {
            val swept = JSONArray()
            for (j in 0 until kept.length()) {
                if (j !in orphanIdx) swept.put(kept.getJSONObject(j))
            }
            kept = swept
        }
        val used = usedIds(kept)
        val newEntries = buildFarmEntries(kept, used) ?: return false
        for (e in newEntries) kept.put(e)
        val text = kept.toString()
        entry.rawValue = text
        entry.editedText = text
        return true
    }

    // ===== Rapikan Area Gaming (v1.49.0) =====
    // Tabel AABB lokal casing (min xyz, max xyz) dari
    // ekstraksi collider prefab; asal komponen di dalam
    // AABB lokal casing (+0.3) = anggota casing itu.

    private val CASE_AABB_TIDY: Map<String, DoubleArray> = mapOf(
        "Case_ATX(Black)" to doubleArrayOf(-0.8875, -2.0, -2.25, 0.9375, 2.0, 2.3),
        "Case_ATX(White)" to doubleArrayOf(-0.8875, -2.0, -2.25, 0.9375, 2.0, 2.3),
        "Case_ATX 2(Black)" to doubleArrayOf(-0.8875, -2.0, -2.325, 0.9375, 2.0, 2.35),
        "Case_ATX 2(White)" to doubleArrayOf(-0.8875, -2.0, -2.325, 0.9375, 2.0, 2.35),
        "Case_ITX(Black)" to doubleArrayOf(-0.8875, -1.5, -1.75, 0.9375, 1.5, 1.8),
        "Case_ITX(Blue)" to doubleArrayOf(-0.8875, -1.5, -1.75, 0.9375, 1.5, 1.8),
        "Case_ITX(Green)" to doubleArrayOf(-0.8875, -1.5, -1.75, 0.9375, 1.5, 1.8),
        "Case_ITX(Red)" to doubleArrayOf(-0.8875, -1.5, -1.75, 0.9375, 1.5, 1.8),
        "Case_ITX(White)" to doubleArrayOf(-0.8875, -1.5, -1.75, 0.9375, 1.5, 1.8),
        "Case_ITX(Yellow)" to doubleArrayOf(-0.8875, -1.5, -1.75, 0.9375, 1.5, 1.8),
        "TestBench" to doubleArrayOf(-1.4098, -2.1363, -0.9986, 1.4098, 2.1394, 0.9986),
        "Miner" to doubleArrayOf(-1.6, -1.25, -2.65, 1.6, 1.25, 2.65),
    )

    private val MOBO_MATCH_TIDY: Map<String, Int> = mapOf(
        "ATX" to 1, "ATX 2" to 1, "EATX" to 1, "Micro_ATX" to 1, "Mini_ITX" to 0,
    )
    private val CPU_SET_TIDY: Set<String> = setOf(
        "CPU Celeron G3920", "CPU RMD Ryzen 9 7950X", "CPU i3-8300", "CPU i5-8400",
        "CPU i7-13700K", "CPU i7-14700K", "CPU i7-8700K", "CPU i9-12900K",
        "CPU i9-7900X", "CPU i9-9900K",
    )
    private val COOLER_SET_TIDY: Set<String> = setOf(
        "Cooler", "Cooler(RGB)", "TowerCooler", "TowerCooler(RGB)",
        "WaterCooler", "WaterCooler_1", "Carrot",
    )
    private val RAM_SET_TIDY: Set<String> = setOf(
        "RAM 1GB", "RAM 2GB", "RAM 4GB", "RAM 4GB(RGB)", "RAM 8GB", "RAM 8GB(RGB)",
        "RAM 16GB", "RAM 16GB(RGB)", "RAM 32GB", "RAM 32GB(RGB)",
    )
    private val GPU_SET_TIDY: Set<String> = setOf(
        "GT1030", "GT440", "GTX1060", "GTX1070", "GTX1070Ti", "GTX1080", "GTX1080Ti",
        "RTX2080", "RTX2080Ti", "RTX3080", "RTX3080Ti", "RTX4080", "RTX4080Ti", "Titan V",
    )
    private val FAN_SET_TIDY: Set<String> = setOf("CaseFan", "CaseFan(RGB)")
    private val SUPPLY_MATCH_TIDY: Map<String, Int> = mapOf(
        "PSU 300W" to 0, "PSU 500W" to 0, "PSU 1kW" to 0, "PSU 2kW" to 1,
    )
    private val SATA_SET_TIDY: Set<String> = setOf(
        "SSD 128GB", "SSD 256GB", "SSD 512GB", "SSD 1TB", "SSD 2TB",
        "HDD 500GB", "HDD 1TB", "HDD 2TB", "HDD 5TB",
    )
    private val M2_SET_TIDY: Set<String> = setOf(
        "SSD_M.2 128GB", "SSD_M.2 256GB", "SSD_M.2 512GB", "SSD_M.2 1TB",
    )
    private val COVER_ATX_SET_TIDY: Set<String> = setOf(
        "Cover_ATX(Black)", "Cover_ATX(Glass)", "Cover_ATX(White)",
        "cover_atx_custom", "cover_atx_glass_custom",
    )
    private val COVER_ITX_SET_TIDY: Set<String> = setOf(
        "Cover_ITX(Black)", "Cover_ITX(Glass)", "Cover_ITX(White)",
        "cover_itx_custom", "cover_itx_glass_custom",
    )
    private val COMPONENT_SET_TIDY: Set<String> =
        MOBO_MATCH_TIDY.keys + CPU_SET_TIDY + COOLER_SET_TIDY + RAM_SET_TIDY +
            GPU_SET_TIDY + FAN_SET_TIDY + SUPPLY_MATCH_TIDY.keys + SATA_SET_TIDY +
            M2_SET_TIDY + setOf("FlashDrive") + COVER_ATX_SET_TIDY + COVER_ITX_SET_TIDY

    /** Batas komponen (dasar, ukuran x, ukuran z) untuk penataan barang lepas. */
    private val BOUNDS_TIDY: Map<String, DoubleArray> = run {
        val b = HashMap<String, DoubleArray>()
        for (n in GPU_SET_TIDY - setOf("GT1030", "GT440", "RTX4080", "RTX4080Ti")) {
            b[n] = doubleArrayOf(-0.1957, 2.8087, 1.2331)
        }
        b["GT1030"] = doubleArrayOf(-0.0904, 1.8247, 1.1984)
        b["GT440"] = doubleArrayOf(-0.0996, 1.5755, 1.2323)
        b["RTX4080"] = doubleArrayOf(-0.2936, 3.2133, 1.462)
        b["RTX4080Ti"] = doubleArrayOf(-0.2936, 3.2133, 1.462)
        for (n in RAM_SET_TIDY) {
            b[n] = if (n.contains("(RGB)")) {
                doubleArrayOf(-0.036, 1.512, 0.4401)
            } else {
                doubleArrayOf(-0.0225, 1.512, 0.3402)
            }
        }
        for (n in CPU_SET_TIDY) {
            b[n] = if (n.contains("Ryzen")) {
                doubleArrayOf(-0.0248, 0.4258, 0.4258)
            } else {
                doubleArrayOf(-0.0206, 0.418, 0.418)
            }
        }
        b["Cooler"] = doubleArrayOf(-0.54, 0.9, 0.9)
        b["Cooler(RGB)"] = doubleArrayOf(-0.54, 0.9, 0.9)
        b["TowerCooler"] = doubleArrayOf(-0.54, 0.68, 1.0)
        b["TowerCooler(RGB)"] = doubleArrayOf(-0.54, 0.68, 1.0)
        b["WaterCooler"] = doubleArrayOf(-0.1926, 3.0574, 1.0525)
        b["WaterCooler_1"] = doubleArrayOf(-0.1766, 3.0574, 1.0525)
        b["Carrot"] = doubleArrayOf(0.0, 0.6946, 0.7085)
        for (n in FAN_SET_TIDY) b[n] = doubleArrayOf(-0.09, 1.1, 1.1)
        for (n in SUPPLY_MATCH_TIDY.keys) {
            b[n] = if (n == "PSU 2kW") {
                doubleArrayOf(-0.4, 1.3, 1.7)
            } else {
                doubleArrayOf(-0.4, 1.5, 1.4)
            }
        }
        for (n in SATA_SET_TIDY) {
            b[n] = if (n.startsWith("HDD")) {
                doubleArrayOf(-0.135, 0.972, 1.404)
            } else {
                doubleArrayOf(-0.08, 0.972, 1.404)
            }
        }
        for (n in M2_SET_TIDY) b[n] = doubleArrayOf(-0.0195, 1.443, 0.312)
        b["FlashDrive"] = doubleArrayOf(-0.08, 0.28, 0.905)
        b["ATX"] = doubleArrayOf(-0.02, 2.945, 3.0)
        b["ATX 2"] = doubleArrayOf(-0.02, 2.945, 3.0)
        b["EATX"] = doubleArrayOf(-0.02, 3.145, 3.0)
        b["Micro_ATX"] = doubleArrayOf(-0.02, 2.945, 2.4)
        b["Mini_ITX"] = doubleArrayOf(-0.02, 2.605, 2.0)
        b
    }

    /** Offset slot per komponen (slotOffset prefab, dari hw_raw). */
    private val SLOT_OFFSET_TIDY: Map<String, DoubleArray> = mapOf(
        "Micro_ATX" to doubleArrayOf(0.0, 0.0, -0.30000001192092896),
        "EATX" to doubleArrayOf(-0.10000000149011612, 0.0, 0.0),
        "GT1030" to doubleArrayOf(0.49198633432388306, -0.10530498623847961, 0.017318546772003174),
        "GT440" to doubleArrayOf(0.6166124939918518, -0.09616091847419739, 0.00037866830825805664),
        "RTX3080" to doubleArrayOf(-0.08461427688598633, 0.0, 0.0),
        "RTX3080Ti" to doubleArrayOf(-0.08461427688598633, 0.0, 0.0),
        "RTX4080" to doubleArrayOf(-0.20000000298023224, 0.07199999690055847, -0.09000000357627869),
        "RTX4080Ti" to doubleArrayOf(-0.20000000298023224, 0.07199999690055847, -0.09000000357627869),
        "WaterCooler" to doubleArrayOf(0.0, -0.3400000035762787, 0.0),
        "WaterCooler_1" to doubleArrayOf(0.0, -0.3400000035762787, 0.0),
        "Carrot" to doubleArrayOf(0.0, -0.5299999713897705, 0.0),
    )

    /** Hanya casing ini yang peta slotnya terbukti penuh untuk pemasangan otomatis. */
    private val INSTALLABLE_CASES_TIDY: Set<String> = setOf("Case_ATX(Black)", "Miner")

    private class SlotSpec(
        val target: String,
        val ins: DoubleArray,
        val matches: IntArray?,
        val family: String?,
    )

    private class SlotEntry(
        val spec: SlotSpec,
        val wp: DoubleArray,
        val wr: DoubleArray,
        val parentIsCase: Boolean,
    )

    private class GamingPc(val caseIdx: Int) {
        val members = ArrayList<Int>()
        var moboIdx: Int = -1
        var caseSlots: List<SlotEntry> = emptyList()
        var moboSlots: List<SlotEntry> = emptyList()
        fun allSlots(): List<SlotEntry> = caseSlots + moboSlots
    }

    private class TidyCounter {
        var installed: Int = 0
        val ids = ArrayList<Int>()
    }

    private fun slotListCase(caseSid: String): List<SlotSpec> {
        val out = ArrayList<SlotSpec>()
        when (caseSid) {
            "Case_ATX(Black)" -> {
                for (ins in CASE_SLOTS.getValue("Cover")) out.add(SlotSpec("Cover", ins, null, "ATX"))
                for (ins in CASE_SLOTS.getValue("Drive")) out.add(SlotSpec("Drive", ins, intArrayOf(0), null))
                for (ins in CASE_SLOTS.getValue("Fan")) out.add(SlotSpec("Fan", ins, null, null))
                for (ins in CASE_SLOTS.getValue("Motherboard")) out.add(SlotSpec("Motherboard", ins, intArrayOf(1), null))
                for (ins in CASE_SLOTS.getValue("Supply")) out.add(SlotSpec("Supply", ins, intArrayOf(0), null))
            }
            "Miner" -> {
                for (ins in MINER_SLOTS.getValue("Motherboard")) out.add(SlotSpec("Motherboard", ins, intArrayOf(0), null))
                for (ins in MINER_SLOTS.getValue("Drive")) out.add(SlotSpec("Drive", ins, intArrayOf(0), null))
                for (ins in MINER_SLOTS.getValue("Supply")) out.add(SlotSpec("Supply", ins, intArrayOf(1), null))
                for (ins in MINER_SLOTS.getValue("GPU")) out.add(SlotSpec("GPU", ins, null, null))
            }
        }
        return out
    }

    private fun slotListMobo(moboSid: String): List<SlotSpec> {
        val out = ArrayList<SlotSpec>()
        when (moboSid) {
            "ATX" -> {
                for (t in listOf("CPU", "Cooler", "GPU", "RAM", "USB")) {
                    for (ins in MOBO_SLOTS.getValue(t)) out.add(SlotSpec(t, ins, null, null))
                }
            }
            "Mini_ITX" -> {
                for (t in listOf("CPU", "Cooler", "RAM")) {
                    for (ins in MINI_ITX_SLOTS.getValue(t)) out.add(SlotSpec(t, ins, null, null))
                }
            }
        }
        return out
    }

    private fun slotTargetOf(sid: String): String? = when {
        sid in MOBO_MATCH_TIDY -> "Motherboard"
        sid in CPU_SET_TIDY -> "CPU"
        sid in COOLER_SET_TIDY -> "Cooler"
        sid in RAM_SET_TIDY -> "RAM"
        sid in GPU_SET_TIDY -> "GPU"
        sid in FAN_SET_TIDY -> "Fan"
        sid in SUPPLY_MATCH_TIDY -> "Supply"
        sid in SATA_SET_TIDY || sid in M2_SET_TIDY -> "Drive"
        sid == "FlashDrive" -> "USB"
        sid in COVER_ATX_SET_TIDY -> "CoverATX"
        sid in COVER_ITX_SET_TIDY -> "CoverITX"
        else -> null
    }

    private fun matchOf(sid: String): Int? = when {
        sid in MOBO_MATCH_TIDY -> MOBO_MATCH_TIDY.getValue(sid)
        sid in SUPPLY_MATCH_TIDY -> SUPPLY_MATCH_TIDY.getValue(sid)
        sid in SATA_SET_TIDY -> 0
        sid in M2_SET_TIDY -> 1
        sid == "FlashDrive" -> 0
        else -> null
    }

    private fun slotAccepts(spec: SlotSpec, sid: String): Boolean {
        val t = slotTargetOf(sid)
        if (spec.target == "Cover") return t == "Cover" + (spec.family ?: "")
        if (t != spec.target) return false
        val m = spec.matches ?: return true
        val mm = matchOf(sid) ?: return false
        return mm in m
    }

    private fun itemPos(items: JSONArray, i: Int): DoubleArray {
        val p = items.getJSONObject(i).getJSONObject("pos")
        return doubleArrayOf(p.getDouble("x"), p.getDouble("y"), p.getDouble("z"))
    }

    private fun itemRot(items: JSONArray, i: Int): DoubleArray {
        val r = items.getJSONObject(i).getJSONObject("rot")
        return doubleArrayOf(r.getDouble("x"), r.getDouble("y"), r.getDouble("z"), r.getDouble("w"))
    }

    private fun setItemPos(items: JSONArray, i: Int, p: DoubleArray) {
        val o = items.getJSONObject(i).getJSONObject("pos")
        o.put("x", round4(p[0]))
        o.put("y", round4(p[1]))
        o.put("z", round4(p[2]))
    }

    private fun setItemRot(items: JSONArray, i: Int, q: DoubleArray) {
        val o = items.getJSONObject(i).getJSONObject("rot")
        o.put("x", round4(q[0]))
        o.put("y", round4(q[1]))
        o.put("z", round4(q[2]))
        o.put("w", round4(q[3]))
    }

    private fun qconj(q: DoubleArray): DoubleArray =
        doubleArrayOf(-q[0], -q[1], -q[2], q[3])

    private fun dist3(a: DoubleArray, b: DoubleArray): Double {
        val dx = a[0] - b[0]
        val dy = a[1] - b[1]
        val dz = a[2] - b[2]
        return kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
    }

    private fun computeSlots(items: JSONArray, pc: GamingPc) {
        val zero = doubleArrayOf(0.0, 0.0, 0.0)
        val cp = itemPos(items, pc.caseIdx)
        val cr = itemRot(items, pc.caseIdx)
        val caseSid = items.getJSONObject(pc.caseIdx).optString("spawnId")
        val cs = ArrayList<SlotEntry>()
        for (spec in slotListCase(caseSid)) {
            val pl = place(cp, cr, spec.ins, zero)
            cs.add(SlotEntry(spec, pl.first, pl.second, true))
        }
        pc.caseSlots = cs
        val ms = ArrayList<SlotEntry>()
        if (pc.moboIdx >= 0) {
            val mp = itemPos(items, pc.moboIdx)
            val mr = itemRot(items, pc.moboIdx)
            val mSid = items.getJSONObject(pc.moboIdx).optString("spawnId")
            for (spec in slotListMobo(mSid)) {
                val pl = place(mp, mr, spec.ins, zero)
                ms.add(SlotEntry(spec, pl.first, pl.second, false))
            }
        }
        pc.moboSlots = ms
    }

    private fun slotTaken(items: JSONArray, pc: GamingPc, wp: DoubleArray, skipIdx: Int): Boolean {
        for (mi in pc.members) {
            if (mi == skipIdx) continue
            if (dist3(itemPos(items, mi), wp) <= 0.35) return true
        }
        return false
    }

    /** Pasang komponen ci persis di posisi slot (semantik Slot.SetComponent). */
    private fun installInto(items: JSONArray, pc: GamingPc, se: SlotEntry, ci: Int) {
        val sid = items.getJSONObject(ci).optString("spawnId")
        val off = SLOT_OFFSET_TIDY[sid] ?: doubleArrayOf(0.0, 0.0, 0.0)
        val parentIdx = if (se.parentIsCase) pc.caseIdx else pc.moboIdx
        val pl = place(itemPos(items, parentIdx), itemRot(items, parentIdx), se.spec.ins, off)
        setItemPos(items, ci, pl.first)
        setItemRot(items, ci, pl.second)
    }

    /**
     * Dudukkan motherboard anggota (bila slot casing
     * dikenal) lalu pasang anggota yang belum duduk ke
     * slot kosong PC ini. Anggota yang sudah duduk di
     * slot lain yang cocok tidak dipindah.
     */
    private fun seatAndInstallOwn(
        items: JSONArray,
        pc: GamingPc,
        counter: TidyCounter,
    ) {
        val caseSid = items.getJSONObject(pc.caseIdx).optString("spawnId")
        if (caseSid !in INSTALLABLE_CASES_TIDY) return
        computeSlots(items, pc)
        val moboSlot = pc.caseSlots.firstOrNull { it.spec.target == "Motherboard" }
        if (moboSlot != null) {
            var seated = -1
            for (mi in pc.members) {
                val msid = items.getJSONObject(mi).optString("spawnId")
                if (msid in MOBO_MATCH_TIDY && dist3(itemPos(items, mi), moboSlot.wp) <= 0.35) {
                    seated = mi
                    break
                }
            }
            if (seated >= 0) {
                pc.moboIdx = seated
            } else {
                for (mi in ArrayList(pc.members)) {
                    if (slotAccepts(moboSlot.spec, items.getJSONObject(mi).optString("spawnId"))) {
                        installInto(items, pc, moboSlot, mi)
                        pc.moboIdx = mi
                        counter.installed++
                        counter.ids.add(mi)
                        break
                    }
                }
            }
        }
        computeSlots(items, pc)
        for (se in pc.allSlots()) {
            val slot = se.spec
            if (slot.target == "Motherboard") continue
            if (slotTaken(items, pc, se.wp, -1)) continue
            for (mi in ArrayList(pc.members)) {
                if (mi == pc.moboIdx) continue
                val msid = items.getJSONObject(mi).optString("spawnId")
                if (!slotAccepts(slot, msid)) continue
                var seatedElsewhere = false
                for (se2 in pc.allSlots()) {
                    if (dist3(itemPos(items, mi), se2.wp) <= 0.35 && slotAccepts(se2.spec, msid)) {
                        seatedElsewhere = true
                        break
                    }
                }
                if (seatedElsewhere) continue
                installInto(items, pc, se, mi)
                counter.installed++
                counter.ids.add(mi)
                computeSlots(items, pc)
                break
            }
        }
    }

    /**
     * Pasang komponen kolam lepas ke slot kosong PC ini:
     * motherboard dulu (membuka slot mobo), lalu semua slot.
     */
    private fun installFromPool(
        items: JSONArray,
        pc: GamingPc,
        pool: ArrayList<Int>,
        counter: TidyCounter,
    ) {
        val caseSid = items.getJSONObject(pc.caseIdx).optString("spawnId")
        if (caseSid !in INSTALLABLE_CASES_TIDY) return
        computeSlots(items, pc)
        if (pc.moboIdx < 0) {
            val moboSlot = pc.caseSlots.firstOrNull { it.spec.target == "Motherboard" }
            if (moboSlot != null && !slotTaken(items, pc, moboSlot.wp, -1)) {
                for (ci in ArrayList(pool)) {
                    if (slotAccepts(moboSlot.spec, items.getJSONObject(ci).optString("spawnId"))) {
                        installInto(items, pc, moboSlot, ci)
                        pc.moboIdx = ci
                        pc.members.add(ci)
                        pool.remove(ci)
                        counter.installed++
                        counter.ids.add(ci)
                        break
                    }
                }
            }
        }
        computeSlots(items, pc)
        for (se in pc.allSlots()) {
            val slot = se.spec
            if (slot.target == "Motherboard") continue
            if (slotTaken(items, pc, se.wp, -1)) continue
            for (ci in ArrayList(pool)) {
                if (slotAccepts(slot, items.getJSONObject(ci).optString("spawnId"))) {
                    installInto(items, pc, se, ci)
                    pc.members.add(ci)
                    pool.remove(ci)
                    counter.installed++
                    counter.ids.add(ci)
                    computeSlots(items, pc)
                    break
                }
            }
        }
    }

    private val YAW_QUATS_TIDY: Map<Int, DoubleArray> = mapOf(
        0 to doubleArrayOf(0.0, 0.0, 0.0, 1.0),
        90 to doubleArrayOf(0.0, 0.7071067811865476, 0.0, 0.7071067811865476),
        180 to doubleArrayOf(0.0, 1.0, 0.0, 0.0),
        270 to doubleArrayOf(0.0, -0.7071067811865476, 0.0, 0.7071067811865476),
    )
    private val YAW_FWD_TIDY: Map<Int, DoubleArray> = mapOf(
        0 to doubleArrayOf(0.0, 1.0),
        90 to doubleArrayOf(1.0, 0.0),
        180 to doubleArrayOf(0.0, -1.0),
        270 to doubleArrayOf(-1.0, 0.0),
    )

    /** Snap yaw rotasi ke kelipatan 90 derajat; null bila sumbu hadap tak menentu. */
    private fun snappedYaw(rot: DoubleArray): Int? {
        val f = qrot(rot, doubleArrayOf(0.0, 0.0, 1.0))
        if (f[0] * f[0] + f[2] * f[2] < 0.09) return null
        var deg = Math.toDegrees(kotlin.math.atan2(f[0], f[2])) % 360.0
        if (deg < 0) deg += 360.0
        return (deg / 90.0).roundToInt() * 90 % 360
    }

    private fun sizeAlong(sx: Double, sz: Double, along: Boolean, ai: Int, rotated: Boolean): Double =
        if (along) {
            if (ai == 0) (if (rotated) sz else sx) else (if (rotated) sx else sz)
        } else {
            if (ai == 0) (if (rotated) sx else sz) else (if (rotated) sz else sx)
        }

    /** Tata satu klaster: deretan casing kaku + antrean barang lepas di sisi hadap. */
    private fun tidyCluster(
        items: JSONArray,
        clPcs: List<GamingPc>,
        floor: Double,
        lined: List<Int>,
    ) {
        val cases = clPcs.map { it.caseIdx }
        var minX = Double.MAX_VALUE
        var maxX = -Double.MAX_VALUE
        var minZ = Double.MAX_VALUE
        var maxZ = -Double.MAX_VALUE
        for (ci in cases) {
            val p = itemPos(items, ci)
            if (p[0] < minX) minX = p[0]
            if (p[0] > maxX) maxX = p[0]
            if (p[2] < minZ) minZ = p[2]
            if (p[2] > maxZ) maxZ = p[2]
        }
        val ai = if ((maxX - minX) >= (maxZ - minZ)) 0 else 2
        val pi = if (ai == 0) 2 else 0
        val votes = HashMap<Int, Int>()
        val voteOrder = ArrayList<Int>()
        for (ci in cases) {
            val y = snappedYaw(itemRot(items, ci)) ?: continue
            if (y !in votes) {
                votes[y] = 0
                voteOrder.add(y)
            }
            votes[y] = votes.getValue(y) + 1
        }
        var targetYaw = 0
        if (voteOrder.isNotEmpty()) {
            var best = voteOrder[0]
            for (y in voteOrder) if (votes.getValue(y) > votes.getValue(best)) best = y
            targetYaw = best
        }
        val rotated = (targetYaw % 180) != 0
        val order = cases.sortedBy { itemPos(items, it)[ai] }
        val widths = ArrayList<Double>()
        for (ci in order) {
            val ab = CASE_AABB_TIDY.getValue(items.getJSONObject(ci).optString("spawnId"))
            widths.add(sizeAlong(ab[3] - ab[0], ab[5] - ab[2], true, ai, rotated))
        }
        var total = 0.65 * (order.size - 1)
        for (w in widths) total += w
        var centroidAxis = 0.0
        var perpCoord = 0.0
        for (ci in cases) {
            val p = itemPos(items, ci)
            centroidAxis += p[ai]
            perpCoord += p[pi]
        }
        centroidAxis /= cases.size
        perpCoord /= cases.size
        var cursor = centroidAxis - total / 2.0
        val pcByCase = HashMap<Int, GamingPc>()
        for (pc in clPcs) pcByCase[pc.caseIdx] = pc
        val yawQuat = YAW_QUATS_TIDY.getValue(targetYaw)
        for (k in order.indices) {
            val ci = order[k]
            val cSid = items.getJSONObject(ci).optString("spawnId")
            val ab = CASE_AABB_TIDY.getValue(cSid)
            val centerAxis = cursor + widths[k] / 2.0
            cursor += widths[k] + 0.65
            val newPos = doubleArrayOf(0.0, floor - ab[1], 0.0)
            newPos[ai] = centerAxis
            newPos[pi] = perpCoord
            val oldPos = itemPos(items, ci)
            val oldRot = itemRot(items, ci)
            val qDelta = qmul(yawQuat, qconj(oldRot))
            val pc = pcByCase.getValue(ci)
            for (mi in pc.members) {
                val mp = itemPos(items, mi)
                val rel = doubleArrayOf(mp[0] - oldPos[0], mp[1] - oldPos[1], mp[2] - oldPos[2])
                val rr = qrot(qDelta, rel)
                setItemPos(
                    items, mi,
                    doubleArrayOf(newPos[0] + rr[0], newPos[1] + rr[1], newPos[2] + rr[2]),
                )
                setItemRot(items, mi, qmul(qDelta, itemRot(items, mi)))
            }
            setItemPos(items, ci, newPos)
            setItemRot(items, ci, yawQuat)
        }
        if (lined.isNotEmpty()) {
            val fwd = YAW_FWD_TIDY.getValue(targetYaw)
            val perpVec = if (ai == 0) doubleArrayOf(0.0, 1.0) else doubleArrayOf(1.0, 0.0)
            val dot = fwd[0] * perpVec[0] + fwd[1] * perpVec[1]
            val sign = if (dot >= 0) 1.0 else -1.0
            var rowDepth = 0.0
            for (ci in order) {
                val ab = CASE_AABB_TIDY.getValue(items.getJSONObject(ci).optString("spawnId"))
                val d = sizeAlong(ab[3] - ab[0], ab[5] - ab[2], false, ai, rotated)
                if (d > rowDepth) rowDepth = d
            }
            val lineBase = perpCoord + sign * (rowDepth / 2.0 + 0.9)
            val linedSorted = lined.sortedBy { itemPos(items, it)[ai] }
            var cursor2 = centroidAxis - total / 2.0
            for (i in linedSorted) {
                val b = BOUNDS_TIDY.getValue(items.getJSONObject(i).optString("spawnId"))
                val halfAxis = sizeAlong(b[1], b[2], true, ai, rotated) / 2.0
                val axisCoord = cursor2 + halfAxis
                cursor2 += 2 * halfAxis + 0.4
                val perpItem = lineBase + sign * (sizeAlong(b[1], b[2], false, ai, rotated) / 2.0)
                val newPos = doubleArrayOf(0.0, floor - b[0], 0.0)
                newPos[ai] = axisCoord
                newPos[pi] = perpItem
                setItemPos(items, i, newPos)
                setItemRot(items, i, yawQuat)
            }
        }
    }

    /**
     * Bentangan xz jejak satu casing: AABB lokal
     * diputar rotasi casing, digeser ke posisinya.
     * [minX, maxX, minZ, maxZ].
     */
    private fun caseFootprint(items: JSONArray, ci: Int): DoubleArray {
        val ab = CASE_AABB_TIDY.getValue(items.getJSONObject(ci).optString("spawnId"))
        val p = itemPos(items, ci)
        val r = itemRot(items, ci)
        var minX = Double.MAX_VALUE
        var maxX = -Double.MAX_VALUE
        var minZ = Double.MAX_VALUE
        var maxZ = -Double.MAX_VALUE
        for (lx in doubleArrayOf(ab[0], ab[3])) {
            for (lz in doubleArrayOf(ab[2], ab[5])) {
                val w = qrot(r, doubleArrayOf(lx, 0.0, lz))
                val wx = p[0] + w[0]
                val wz = p[2] + w[2]
                if (wx < minX) minX = wx
                if (wx > maxX) maxX = wx
                if (wz < minZ) minZ = wz
                if (wz > maxZ) maxZ = wz
            }
        }
        return doubleArrayOf(minX, maxX, minZ, maxZ)
    }

    /**
     * Jalankan rapikan pada items (MUTASI pos/rot entri
     * yang dipindah). Mengembalikan [jumlah PC, jumlah
     * komponen terpasang otomatis, jumlah barang ditata
     * di samping deretan] atau null (fail-closed / tidak
     * ada PC memenuhi syarat). Semua penolakan terjadi
     * SEBELUM mutasi apa pun.
     */
    private fun runTidy(items: JSONArray): IntArray? {
        val nItems = items.length()
        val zone = BooleanArray(nItems)
        val caseIdxs = ArrayList<Int>()
        for (i in 0 until nItems) {
            val o = items.getJSONObject(i)
            val p = o.getJSONObject("pos")
            zone[i] = inMiningZone(p.getDouble("x"), p.getDouble("y"), p.getDouble("z"))
            if (o.optString("spawnId") in CASE_AABB_TIDY && !zone[i]) caseIdxs.add(i)
        }
        if (caseIdxs.isEmpty()) return null
        val caseSet = HashSet(caseIdxs)
        val memberOf = HashMap<Int, Int>()
        for (i in 0 until nItems) {
            val o = items.getJSONObject(i)
            val sid = o.optString("spawnId")
            if (sid !in COMPONENT_SET_TIDY || i in caseSet || zone[i]) continue
            val ip = itemPos(items, i)
            var hit = -1
            var hits = 0
            for (ci in caseIdxs) {
                val c = items.getJSONObject(ci)
                val ab = CASE_AABB_TIDY.getValue(c.optString("spawnId"))
                val cp = itemPos(items, ci)
                val loc = qrot(
                    qconj(itemRot(items, ci)),
                    doubleArrayOf(ip[0] - cp[0], ip[1] - cp[1], ip[2] - cp[2]),
                )
                if (loc[0] >= ab[0] - 0.3 && loc[0] <= ab[3] + 0.3 &&
                    loc[1] >= ab[1] - 0.3 && loc[1] <= ab[4] + 0.3 &&
                    loc[2] >= ab[2] - 0.3 && loc[2] <= ab[5] + 0.3
                ) {
                    hits++
                    hit = ci
                }
            }
            if (hits > 1) return null
            if (hits == 1) memberOf[i] = hit
        }
        val pcs = HashMap<Int, GamingPc>()
        for (ci in caseIdxs) pcs[ci] = GamingPc(ci)
        for (i in 0 until nItems) {
            val ci = memberOf[i] ?: continue
            pcs.getValue(ci).members.add(i)
        }
        fun bottom(ci: Int): Double =
            itemPos(items, ci)[1] +
                CASE_AABB_TIDY.getValue(items.getJSONObject(ci).optString("spawnId"))[1]
        val parent = HashMap<Int, Int>()
        for (ci in caseIdxs) parent[ci] = ci
        fun find(x: Int): Int {
            var r = x
            while (parent.getValue(r) != r) r = parent.getValue(r)
            var c = x
            while (parent.getValue(c) != r) {
                val nxt = parent.getValue(c)
                parent[c] = r
                c = nxt
            }
            return r
        }
        for (aI in caseIdxs.indices) {
            for (bI in aI + 1 until caseIdxs.size) {
                val a = caseIdxs[aI]
                val b = caseIdxs[bI]
                val pa = itemPos(items, a)
                val pb = itemPos(items, b)
                val dx = pa[0] - pb[0]
                val dz = pa[2] - pb[2]
                if (kotlin.math.abs(bottom(a) - bottom(b)) <= 1.5 &&
                    kotlin.math.sqrt(dx * dx + dz * dz) <= 12.0
                ) {
                    parent[find(a)] = find(b)
                }
            }
        }
        val clusters = LinkedHashMap<Int, ArrayList<Int>>()
        for (ci in caseIdxs) {
            val r = find(ci)
            var cl = clusters[r]
            if (cl == null) {
                cl = ArrayList()
                clusters[r] = cl
            }
            cl.add(ci)
        }
        val qualifying = ArrayList<ArrayList<Int>>()
        for (cl in clusters.values) {
            var any = false
            for (ci in cl) if (pcs.getValue(ci).members.isNotEmpty()) any = true
            if (any) qualifying.add(cl)
        }
        if (qualifying.isEmpty()) return null
        // Lantai tiap klaster + lantai dasar ruangan
        // (v1.51.0): klaster yang lantainya terangkat
        // > 0.5 dari lantai dasar TIDAK direposisi.
        fun clusterFloor(cl: ArrayList<Int>): Double {
            val floorVals = ArrayList<Double>()
            for (ci in cl) floorVals.add(bottom(ci))
            floorVals.sort()
            val m = floorVals.size
            return if (m % 2 == 1) {
                floorVals[m / 2]
            } else {
                (floorVals[m / 2 - 1] + floorVals[m / 2]) / 2.0
            }
        }
        val clusterFloors = ArrayList<Double>()
        for (cl in qualifying) clusterFloors.add(clusterFloor(cl))
        var roomFloor = Double.MAX_VALUE
        for (f in clusterFloors) if (f < roomFloor) roomFloor = f
        var totalPcs = 0
        val counter = TidyCounter()
        var totalLined = 0
        for (clIdx in qualifying.indices) {
            val cl = qualifying[clIdx]
            val clPcs = ArrayList<GamingPc>()
            for (ci in cl) clPcs.add(pcs.getValue(ci))
            totalPcs += clPcs.size
            val floor = clusterFloors[clIdx]
            var minX = Double.MAX_VALUE
            var maxX = -Double.MAX_VALUE
            var minZ = Double.MAX_VALUE
            var maxZ = -Double.MAX_VALUE
            for (ci in cl) {
                val p = itemPos(items, ci)
                if (p[0] < minX) minX = p[0]
                if (p[0] > maxX) maxX = p[0]
                if (p[2] < minZ) minZ = p[2]
                if (p[2] > maxZ) maxZ = p[2]
            }
            val installedSoFar = HashSet(counter.ids)
            val pool = ArrayList<Int>()
            for (i in 0 until nItems) {
                val o = items.getJSONObject(i)
                val sid = o.optString("spawnId")
                if (sid !in COMPONENT_SET_TIDY || i in caseSet || memberOf.containsKey(i) ||
                    zone[i] || i in installedSoFar
                ) {
                    continue
                }
                val p = itemPos(items, i)
                if (p[0] >= minX - 8 && p[0] <= maxX + 8 && p[2] >= minZ - 8 && p[2] <= maxZ + 8) {
                    pool.add(i)
                }
            }
            for (pc in clPcs) seatAndInstallOwn(items, pc, counter)
            for (pc in clPcs) installFromPool(items, pc, pool, counter)
            val lined = ArrayList<Int>()
            for (ci in pool) {
                val b = BOUNDS_TIDY[items.getJSONObject(ci).optString("spawnId")] ?: continue
                if (kotlin.math.abs((itemPos(items, ci)[1] + b[0]) - floor) <= 0.6) {
                    lined.add(ci)
                }
            }
            if (floor > roomFloor + 0.5) {
                // Klaster terangkat (mezzanine): casing
                // TIDAK dipindahkan sama sekali — tumpuan
                // deretan di lantai terangkat tidak penuh
                // (diagnosis v1.49.0). Pemasangan komponen
                // di atas tetap berlaku.
                continue
            }
            // Uji tumpuan fail-closed: jalankan deretan,
            // lalu periksa jejak hasil tiap casing harus
            // di dalam bentangan jejak asal klaster
            // (toleransi 0.3); bila tidak, kembalikan
            // semua entri klaster ke posisi asal.
            var sMinX = Double.MAX_VALUE
            var sMaxX = -Double.MAX_VALUE
            var sMinZ = Double.MAX_VALUE
            var sMaxZ = -Double.MAX_VALUE
            for (ci in cl) {
                val fp = caseFootprint(items, ci)
                if (fp[0] < sMinX) sMinX = fp[0]
                if (fp[1] > sMaxX) sMaxX = fp[1]
                if (fp[2] < sMinZ) sMinZ = fp[2]
                if (fp[3] > sMaxZ) sMaxZ = fp[3]
            }
            val affected = HashSet<Int>()
            for (pc in clPcs) {
                affected.add(pc.caseIdx)
                affected.addAll(pc.members)
            }
            affected.addAll(lined)
            val snapPos = HashMap<Int, DoubleArray>()
            val snapRot = HashMap<Int, DoubleArray>()
            for (i in affected) {
                snapPos[i] = itemPos(items, i)
                snapRot[i] = itemRot(items, i)
            }
            tidyCluster(items, clPcs, floor, lined)
            var supported = true
            for (ci in cl) {
                val fp = caseFootprint(items, ci)
                if (fp[0] < sMinX - 0.3 || fp[1] > sMaxX + 0.3 ||
                    fp[2] < sMinZ - 0.3 || fp[3] > sMaxZ + 0.3
                ) {
                    supported = false
                    break
                }
            }
            if (!supported) {
                for (i in affected) {
                    setItemPos(items, i, snapPos.getValue(i))
                    setItemRot(items, i, snapRot.getValue(i))
                }
                continue
            }
            totalLined += lined.size
        }
        return intArrayOf(totalPcs, counter.installed, totalLined)
    }

    /**
     * Rencana rapikan area gaming: [jumlah PC yang akan
     * dirapikan, jumlah komponen lepas yang akan dipasang
     * otomatis ke slot kosong, jumlah barang lepas yang
     * akan ditata di samping deretan]. Null bila tidak
     * ada PC rakitan di luar zona tambang atau
     * pengelompokan ambigu (fail-closed).
     */
    fun gamingTidyPlan(file: SaveFile): IntArray? {
        if (!file.isPcSimulator) return null
        val items = itemDataArray(file) ?: return null
        val copy = JSONArray(items.toString())
        return runTidy(copy)
    }

    /**
     * Rapikan area gaming: tata semua PC rakitan pemain
     * di LUAR zona tambang menjadi deretan rapi sejajar
     * di lantai areanya sendiri — grup casing + komponen
     * slotnya bergerak KAKU; komponen yang terlepas
     * dipasang otomatis ke slot kosong yang cocok lebih
     * dulu; sisanya ditata di samping deretan. Item
     * non-PC dan entri zona tambang tidak disentuh.
     * Mengembalikan false tanpa mengubah apa pun bila
     * tidak ada PC yang memenuhi syarat atau
     * pengelompokan ambigu.
     */
    fun tidyGamingArea(file: SaveFile): Boolean {
        if (!file.isPcSimulator) return false
        val entry = file.entries.firstOrNull { it.key == "itemData" } ?: return false
        val items = try {
            JSONArray(entry.rawValue)
        } catch (ex: Exception) {
            return false
        }
        runTidy(items) ?: return false
        val text = items.toString()
        entry.rawValue = text
        entry.editedText = text
        return true
    }
    // ===== Perbaiki Rusak + Tata Warnet (v1.53.0) =====
    // Mekanisme dari WARNET_AND_MECHANICS.md (2 Des 2026):
    // (1) Komponen rusak: SEMUA Hardware menyimpan
    // "damaged" di datanya dan Storage menambah "health"
    // (100.0 = sehat). Di dalam game TIDAK ADA jalur
    // repair sama sekali (set_Damaged tanpa pemanggil) —
    // damaged permanen, pemain hanya bisa mengganti
    // komponen. Dari editor, menulis damaged=false +
    // health=100.0 adalah perbaikan yang sah secara
    // format: game membacanya lewat FromData yang sama.
    // (2) Tata warnet lantai bawah: pola stasiun meja
    // game sendiri (contoh 1.7.0/1.8.0 + audit tambang)
    // — Table_1 memuat 2 stasiun (monitor di separuh
    // jauh, keyboard di separuh pengguna, casing ATX
    // terakit lengkap berdiri di lantai di belakang
    // meja), satu-satunya sambungan = monitorId
    // motherboard + bios.order ke SSD ber-OS. Zona
    // barat lantai utama; strip selatan (deretan gaming
    // Kas) + mezzanine TIDAK disentuh; pad lift
    // terlarang dihormati oleh geometri desain.
    // Auto-nyala + preset mode BTC SENGAJA tidak
    // dibuat: terbukti mustahil dari save (daya murni
    // runtime; Miner.Start memaksa mode tunai tiap
    // aplikasi dibuka) — tidak ada tombol pura-pura.

    /** spawnId kelas Storage (data-nya membawa health). */
    private val STORAGE_SET_V153: Set<String> = setOf(
        "FlashDrive", "HDD 1TB", "HDD 2TB", "HDD 500GB", "HDD 5TB",
        "SSD 128GB", "SSD 1TB", "SSD 256GB", "SSD 2TB", "SSD 512GB",
        "SSD_M.2 128GB", "SSD_M.2 1TB", "SSD_M.2 256GB", "SSD_M.2 512GB",
        "usb_sandwich",
    )

    /** Permukaan lantai utama lantai bawah (room 3). */
    private const val DOWNSTAIRS_FLOOR_TOP = -5.788

    // Geometri warnet (WARNET_AND_MECHANICS.md §4):
    // asal meja = lantai + 1.6291; permukaan meja =
    // asal + 1.6291; asal monitor = permukaan + 1.53
    // (dasar AABB monitor -1.53); asal keyboard =
    // permukaan + 0.063 (dasar AABB keyboard -0.063);
    // asal casing = lantai - CASE_BOTTOM.
    private const val WARNET_DESK_Y = -4.1589
    private const val WARNET_SURFACE_Y = -2.5298
    private const val WARNET_MONITOR_Y = -0.9998
    private const val WARNET_KEYBOARD_Y = -2.4668
    private const val WARNET_CASE_Y = -3.788
    private val WARNET_DESK_XS = doubleArrayOf(-20.9, -12.5, -4.1)
    private val WARNET_DESK_ZS = doubleArrayOf(-14.75, -4.35, 6.05)
    private val WARNET_STATION_DX = doubleArrayOf(-2.0, 2.0)
    private const val WARNET_CASE_DZ = -4.375
    private const val WARNET_MONITOR_DZ = -0.83
    private const val WARNET_KEYBOARD_DZ = 0.69

    /** Total entri satu set warnet penuh (9 meja x 27). */
    private const val WARNET_ENTRIES = 243

    /**
     * Pindai komponen rusak: [jumlah komponen yang akan
     * diperbaiki, jumlah damaged, jumlah storage
     * ber-health < 100]. Null bila bukan save PC
     * Simulator atau itemData tidak terbaca.
     */
    fun repairDamagedPlan(file: SaveFile): IntArray? {
        if (!file.isPcSimulator) return null
        val items = itemDataArray(file) ?: return null
        return repairScan(items)
    }

    private fun repairScan(items: JSONArray): IntArray {
        var comp = 0
        var dmg = 0
        var hlth = 0
        for (i in 0 until items.length()) {
            val o = items.getJSONObject(i)
            val d = o.optJSONObject("data") ?: continue
            var fix = false
            if (d.opt("damaged") == true) {
                dmg++
                fix = true
            }
            val h = d.opt("health")
            if (o.optString("spawnId") in STORAGE_SET_V153 &&
                h is Number && h.toDouble() < 100.0
            ) {
                hlth++
                fix = true
            }
            if (fix) comp++
        }
        return intArrayOf(comp, dmg, hlth)
    }

    /**
     * Perbaiki semua komponen rusak: damaged := false
     * di mana pun true, dan health storage := 100.0
     * bila di bawah 100. Mengembalikan jumlah komponen
     * yang diperbaiki; 0 bila tidak ada yang rusak
     * (tanpa perubahan apa pun); -1 bila gagal membaca.
     */
    fun repairAllDamaged(file: SaveFile): Int {
        if (!file.isPcSimulator) return -1
        val entry = file.entries.firstOrNull { it.key == "itemData" } ?: return -1
        val items = try {
            JSONArray(entry.rawValue)
        } catch (ex: Exception) {
            return -1
        }
        var comp = 0
        for (i in 0 until items.length()) {
            val o = items.getJSONObject(i)
            val d = o.optJSONObject("data") ?: continue
            var fix = false
            if (d.opt("damaged") == true) {
                d.put("damaged", false)
                fix = true
            }
            val h = d.opt("health")
            if (o.optString("spawnId") in STORAGE_SET_V153 &&
                h is Number && h.toDouble() < 100.0
            ) {
                d.put("health", 100.0)
                fix = true
            }
            if (fix) comp++
        }
        if (comp == 0) return 0
        val text = items.toString()
        entry.rawValue = text
        entry.editedText = text
        return comp
    }

    /** Hasil klasifikasi warnet: indeks anggota set + jumlah penghalang. */
    private class WarnetClass(val members: HashSet<Int>, val blockers: Int)

    /** 9 posisi asal meja warnet (baris z, lalu kolom x). */
    private fun warnetDeskPositions(): ArrayList<DoubleArray> {
        val out = ArrayList<DoubleArray>()
        for (z in WARNET_DESK_ZS) {
            for (x in WARNET_DESK_XS) {
                out.add(doubleArrayOf(x, WARNET_DESK_Y, z))
            }
        }
        return out
    }

    /** 18 posisi asal casing warnet (di belakang mejanya). */
    private fun warnetCasePositions(): ArrayList<DoubleArray> {
        val out = ArrayList<DoubleArray>()
        for (z in WARNET_DESK_ZS) {
            for (x in WARNET_DESK_XS) {
                for (dx in WARNET_STATION_DX) {
                    out.add(doubleArrayOf(x + dx, WARNET_CASE_Y, z + WARNET_CASE_DZ))
                }
            }
        }
        return out
    }

    private fun posClose(p: DoubleArray, q: DoubleArray, tol: Double): Boolean =
        kotlin.math.abs(p[0] - q[0]) <= tol &&
            kotlin.math.abs(p[1] - q[1]) <= tol &&
            kotlin.math.abs(p[2] - q[2]) <= tol

    /**
     * Persegi xz perabot rencana warnet (+ kelonggaran
     * 0.3): [x0, x1, z0, z1] per meja/casing/monitor/
     * keyboard. Entri asing ber-asal di dalamnya =
     * penghalang (fail-closed: barang Kas tidak
     * tertimpa).
     */
    private fun warnetPlannedRects(): ArrayList<DoubleArray> {
        val out = ArrayList<DoubleArray>()
        for (z in WARNET_DESK_ZS) {
            for (x in WARNET_DESK_XS) {
                out.add(
                    doubleArrayOf(
                        x - 4.0 - 0.3, x + 4.0 + 0.3,
                        z - 1.75 - 0.3, z + 1.75 + 0.3,
                    ),
                )
                for (dx in WARNET_STATION_DX) {
                    val sx = x + dx
                    val cz = z + WARNET_CASE_DZ
                    out.add(
                        doubleArrayOf(
                            sx - 0.8875 - 0.3, sx + 0.9375 + 0.3,
                            cz - 2.25 - 0.3, cz + 2.3 + 0.3,
                        ),
                    )
                    val mz = z + WARNET_MONITOR_DZ
                    out.add(
                        doubleArrayOf(
                            sx - 1.92 - 0.3, sx + 1.92 + 0.3,
                            mz - 0.7 - 0.3, mz + 0.7 + 0.3,
                        ),
                    )
                    val kz = z + WARNET_KEYBOARD_DZ
                    out.add(
                        doubleArrayOf(
                            sx - 1.0 - 0.3, sx + 1.0 + 0.3,
                            kz - 0.4 - 0.3, kz + 0.4 + 0.3,
                        ),
                    )
                }
            }
        }
        return out
    }

    /**
     * Klasifikasi entri terhadap set warnet: anggota =
     * meja/casing di posisi desain (toleransi
     * pengendapan fisika) + komponen di dalam AABB
     * lokal casing warnet + monitor/keyboard yang
     * menumpu di meja warnet + target rujukan
     * monitorId/bios.order anggota (menangkap yang
     * bergeser jauh). Penghalang = entri BUKAN anggota
     * yang asalnya berada di persegi perabot rencana
     * pada pita y lantai bawah.
     */
    private fun warnetClassify(items: JSONArray): WarnetClass {
        val members = HashSet<Int>()
        val deskPos = warnetDeskPositions()
        val warnetDesks = ArrayList<Int>()
        for (di in deskPos.indices) {
            for (i in 0 until items.length()) {
                val o = items.getJSONObject(i)
                if (o.optString("spawnId") == "Table_1" &&
                    posClose(itemPos(items, i), deskPos[di], 0.5)
                ) {
                    members.add(i)
                    warnetDesks.add(di)
                    break
                }
            }
        }
        val warnetCases = ArrayList<Int>()
        for (cp in warnetCasePositions()) {
            for (i in 0 until items.length()) {
                val o = items.getJSONObject(i)
                if (o.optString("spawnId") == "Case_ATX(Black)" &&
                    posClose(itemPos(items, i), cp, 0.6)
                ) {
                    if (members.add(i)) warnetCases.add(i)
                    break
                }
            }
        }
        val ab = CASE_AABB_TIDY.getValue("Case_ATX(Black)")
        for (ci in warnetCases) {
            val cp = itemPos(items, ci)
            val cq = qconj(itemRot(items, ci))
            for (i in 0 until items.length()) {
                if (i in members) continue
                val o = items.getJSONObject(i)
                if (o.optString("spawnId") !in COMPONENT_SET_TIDY) continue
                val p = itemPos(items, i)
                val loc = qrot(
                    cq,
                    doubleArrayOf(p[0] - cp[0], p[1] - cp[1], p[2] - cp[2]),
                )
                if (loc[0] >= ab[0] - 0.3 && loc[0] <= ab[3] + 0.3 &&
                    loc[1] >= ab[1] - 0.3 && loc[1] <= ab[4] + 0.3 &&
                    loc[2] >= ab[2] - 0.3 && loc[2] <= ab[5] + 0.3
                ) {
                    members.add(i)
                }
            }
        }
        for (di in warnetDesks) {
            val dx = WARNET_DESK_XS[di % 3]
            val dz = WARNET_DESK_ZS[di / 3]
            for (i in 0 until items.length()) {
                if (i in members) continue
                val o = items.getJSONObject(i)
                val p = itemPos(items, i)
                if (kotlin.math.abs(p[0] - dx) > 4.3 ||
                    kotlin.math.abs(p[2] - dz) > 2.05
                ) {
                    continue
                }
                val sid = o.optString("spawnId")
                if (sid == "Monitor(Black)" &&
                    p[1] >= WARNET_SURFACE_Y - 1.0 &&
                    p[1] <= WARNET_SURFACE_Y + 2.6
                ) {
                    members.add(i)
                } else if (sid == "Keyboard" &&
                    p[1] >= WARNET_SURFACE_Y - 1.0 &&
                    p[1] <= WARNET_SURFACE_Y + 1.0
                ) {
                    members.add(i)
                }
            }
        }
        val byId = HashMap<Int, Int>()
        for (i in 0 until items.length()) {
            val id = items.getJSONObject(i).optInt("id", 0)
            if (id != 0) byId[id] = i
        }
        var changed = true
        while (changed) {
            changed = false
            for (i in ArrayList(members)) {
                val d = items.getJSONObject(i).optJSONObject("data") ?: continue
                val refs = ArrayList<Int>()
                val mid = d.opt("monitorId")
                if (mid is Int || mid is Long) {
                    val midVal = (mid as Number).toInt()
                    if (midVal > 0) refs.add(midVal)
                }
                val bios = d.optJSONObject("bios")
                if (bios != null) {
                    val order = bios.optJSONArray("order")
                    if (order != null) {
                        for (k in 0 until order.length()) {
                            val v = order.opt(k)
                            if (v is Int || v is Long) {
                                refs.add((v as Number).toInt())
                            }
                        }
                    }
                }
                for (r in refs) {
                    val j = byId[r]
                    if (j != null && members.add(j)) changed = true
                }
            }
        }
        val rects = warnetPlannedRects()
        var blockers = 0
        for (i in 0 until items.length()) {
            if (i in members) continue
            val p = itemPos(items, i)
            if (p[1] < DOWNSTAIRS_FLOOR_TOP - 0.6 ||
                p[1] > DOWNSTAIRS_FLOOR_TOP + 5.0
            ) {
                continue
            }
            for (r in rects) {
                if (p[0] >= r[0] && p[0] <= r[1] &&
                    p[2] >= r[2] && p[2] <= r[3]
                ) {
                    blockers++
                    break
                }
            }
        }
        return WarnetClass(members, blockers)
    }

    /**
     * Rencana tata warnet: [sudahAda (0/1), jumlah
     * penghalang, jumlah entri anggota set yang ada,
     * entri baru satu set penuh (243)]. Null bila
     * bukan save PC Simulator room 3 atau itemData
     * tidak terbaca.
     */
    fun warnetPlan(file: SaveFile): IntArray? {
        if (!file.isPcSimulator) return null
        val room = file.entries.firstOrNull { it.key == "room" }
            ?.rawValue?.trim()?.toIntOrNull()
        if (room != 3) return null
        val items = itemDataArray(file) ?: return null
        val c = warnetClassify(items)
        return intArrayOf(
            if (c.members.isNotEmpty()) 1 else 0,
            c.blockers, c.members.size, WARNET_ENTRIES,
        )
    }

    /** Data SSD stasiun warnet: pola save asli, OS saja (tanpa EZ Mining). */
    private fun warnetStorageData(): JSONObject {
        fun f(path: String, content: String, hidden: Boolean, size: Int): JSONObject {
            val o = JSONObject()
            o.put("path", path)
            o.put("content", content)
            o.put("hidden", hidden)
            o.put("size", size)
            o.put("StorageSize", size)
            return o
        }
        val files = JSONArray()
        files.put(f("App Downloader.exe", "", false, 432))
        files.put(f("System/boot.bin", "pcos", true, 60000))
        val d = JSONObject()
        d.put("storageName", "Local Disk")
        d.put("password", "")
        d.put("files", files)
        d.put("uptime", 0.0)
        d.put("health", 100.0)
        d.put("damaged", false)
        d.put("glue", false)
        return d
    }

    /**
     * Bangun 243 entri satu set warnet penuh persis
     * desain: per meja — Table_1, lalu per stasiun
     * (x -2.0 lalu +2.0): Monitor(Black) di meja,
     * Keyboard di meja, Case_ATX(Black) di lantai
     * belakang meja, SSD 512GB ber-OS di slot Drive,
     * motherboard ATX (bios.order -> SSD itu,
     * monitorId -> monitor stasiun), CPU i5-8400,
     * Cooler, RAM 8GB x2, GTX1070, PSU 500W,
     * Cover_ATX(Glass), CaseFan — tiap komponen tepat
     * di posisi slotnya (pola buildPc).
     */
    private fun buildWarnetEntries(used: MutableSet<Int>): ArrayList<JSONObject> {
        val out = ArrayList<JSONObject>()
        val ident = doubleArrayOf(0.0, 0.0, 0.0, 1.0)
        val zero = doubleArrayOf(0.0, 0.0, 0.0)
        fun hwData(): JSONObject {
            val d = JSONObject()
            d.put("damaged", false)
            d.put("glue", false)
            return d
        }
        val parts: List<Array<Any?>> = listOf(
            arrayOf("CPU i5-8400", "mobo", "CPU", 0),
            arrayOf("Cooler", "mobo", "Cooler", 0),
            arrayOf("RAM 8GB", "mobo", "RAM", 0),
            arrayOf("RAM 8GB", "mobo", "RAM", 1),
            arrayOf("GTX1070", "mobo", "GPU", 0),
            arrayOf("PSU 500W", "case", "Supply", 0),
            arrayOf("Cover_ATX(Glass)", "case", "Cover", 0),
            arrayOf("CaseFan", "case", "Fan", 0),
        )
        for (dz in WARNET_DESK_ZS) {
            for (dx in WARNET_DESK_XS) {
                out.add(
                    entryJson(
                        "Table_1", nextId(used),
                        doubleArrayOf(dx, WARNET_DESK_Y, dz), ident,
                    ),
                )
                for (sdx in WARNET_STATION_DX) {
                    val sx = dx + sdx
                    val monId = nextId(used)
                    out.add(
                        entryJson(
                            "Monitor(Black)", monId,
                            doubleArrayOf(
                                sx, WARNET_MONITOR_Y, dz + WARNET_MONITOR_DZ,
                            ),
                            ident, hwData(),
                        ),
                    )
                    out.add(
                        entryJson(
                            "Keyboard", nextId(used),
                            doubleArrayOf(
                                sx, WARNET_KEYBOARD_Y, dz + WARNET_KEYBOARD_DZ,
                            ),
                            ident,
                        ),
                    )
                    val casePos = doubleArrayOf(sx, WARNET_CASE_Y, dz + WARNET_CASE_DZ)
                    out.add(entryJson("Case_ATX(Black)", nextId(used), casePos, ident))
                    val ssdId = nextId(used)
                    val ssdPlaced = place(
                        casePos, ident, CASE_SLOTS.getValue("Drive")[0], zero,
                    )
                    out.add(
                        entryJson(
                            "SSD 512GB", ssdId, ssdPlaced.first, ssdPlaced.second,
                            warnetStorageData(),
                        ),
                    )
                    val moboPlaced = place(
                        casePos, ident, CASE_SLOTS.getValue("Motherboard")[0], zero,
                    )
                    val moboData = JSONObject()
                    moboData.put("bios", JSONObject().put("order", JSONArray().put(ssdId)))
                    moboData.put("damaged", false)
                    moboData.put("glue", false)
                    moboData.put("monitorId", monId)
                    out.add(
                        entryJson(
                            "ATX", nextId(used), moboPlaced.first, moboPlaced.second,
                            moboData,
                        ),
                    )
                    for (part in parts) {
                        val sid = part[0] as String
                        val parent = part[1] as String
                        val target = part[2] as String
                        val idx = part[3] as Int
                        val slots = if (parent == "case") CASE_SLOTS else MOBO_SLOTS
                        val ins = slots.getValue(target)[idx]
                        val pp: DoubleArray
                        val pr: DoubleArray
                        if (parent == "case") {
                            pp = casePos
                            pr = ident
                        } else {
                            pp = moboPlaced.first
                            pr = moboPlaced.second
                        }
                        val placed = place(pp, pr, ins, SLOT_OFFSETS[sid] ?: zero)
                        out.add(
                            entryJson(
                                sid, nextId(used), placed.first, placed.second,
                                hwData(),
                            ),
                        )
                    }
                }
            }
        }
        return out
    }

    /**
     * Tata warnet lantai bawah: bila set warnet sudah
     * ada, entri anggotanya dibuang lalu set baru
     * dipasang (bangun ulang set itu SAJA — entri lain
     * tidak disentuh); bila belum ada, set dipasang
     * baru. Mengembalikan false tanpa mengubah apa pun
     * bila bukan save room 3 atau zona desain terhalang
     * entri asing (fail-closed — barang Kas tidak
     * tertimpa).
     */
    fun buildWarnet(file: SaveFile): Boolean {
        if (!file.isPcSimulator) return false
        val room = file.entries.firstOrNull { it.key == "room" }
            ?.rawValue?.trim()?.toIntOrNull()
        if (room != 3) return false
        val entry = file.entries.firstOrNull { it.key == "itemData" } ?: return false
        val items = try {
            JSONArray(entry.rawValue)
        } catch (ex: Exception) {
            return false
        }
        val c = warnetClassify(items)
        if (c.blockers > 0) return false
        val kept = JSONArray()
        for (i in 0 until items.length()) {
            if (i !in c.members) kept.put(items.getJSONObject(i))
        }
        val used = usedIds(kept)
        for (e in buildWarnetEntries(used)) kept.put(e)
        val text = kept.toString()
        entry.rawValue = text
        entry.editedText = text
        return true
    }
}
