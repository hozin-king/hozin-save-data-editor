package com.hozinking.tahubulatsavetool

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * Editor TATA LETAK KOTA SimCity BuildIt (v1.32.0) — port
 * setia model Python terbukti city_layout.py + city_editor.py
 * (workdir; spesifikasi CITY_LAYOUT_FORMAT.md,
 * format JSON `simcity-layout` v1).
 *
 * Cakupan (persis model Python):
 * - Parse doc13 -> grup kota f10: entitas f12 (bangunan) +
 *  segmen jalan f10.f1 + area terbuka f11. Nama geometri
 *  memakai nama-ce (katalog 555 + ekstra, otoritatif untuk
 *  FOOTPRINT/FIXED_TYPES); nama tampilan/ekspor memakai
 *  ename (dengan tebakan djb2 pool/varian) — keduanya dari
 *  berkas data aset `simcity_layout_data.txt` yang
 *  dibangkitkan dari tool Python (_gen_layout_data.py),
 *  BUKAN ditebak ulang di sini.
 * - Pindah/tukar posisi: validasi keadaan FINAL global
 *  (validate_final city_layout): entitas ber-footprint
 *  terbukti tidak boleh tumpang tindih antar-bangunan /
 *  menabrak jalan / lepas dari jalan; entitas berpindah
 *  ber-footprint tak terbukti divalidasi titik-anchor +
 *  peringatan. Objek tetap dunia (FIXED_TYPES atau anchor
 *  ganjil) tidak boleh dipindah. Yang ditulis hanya
 *  f1/f2/f3 entitas berpindah (f3 dihitung ulang dari sisi
 *  jalan yang tersentuh) — sync_derived SENGAJA tidak
 *  dijalankan, jadi impor/pindah tanpa perubahan lain
 *  menghasilkan payload byte-identik (terbukti di Python).
 * - Ekspor/impor JSON `simcity-layout` v1 yang sama persis
 *  dengan tool PC: alur kerja user — ekspor dari aplikasi,
 *  tata ulang di PC (aturan cakupan: layanan WAJIB terpenuhi
 *  dulu, boost sesudahnya), impor kembali.
 * - Impor TOLERAN (v1.34.0): identitas kota dijaga oleh
 *  `player_id` berkas vs save (berkas player lain ditolak
 *  total); selisih himpunan entitas DITOLERANSI — entitas
 *  berkas yang sudah tidak ada di save dilewati, entitas
 *  save yang tidak ada di berkas dibiarkan, dan langkah
 *  yang melanggar validasi keadaan final dilewati satu
 *  per satu — semuanya dilaporkan ke user, supaya berkas
 *  tata letak lama tetap bisa dipakai mengembalikan kota
 *  walau save sudah berubah. (v1.32.0 menolak total bila
 *  himpunan id instans tidak persis sama.)
 * - Impor TANPA validasi posisi (v1.36.0, perintah Kas
 *  2 Des 09:05 WIB): saringan validasi keadaan final di
 *  impor DIHAPUS — di perangkat Kas saringan itu menolak
 *  48 dari 54 langkah pemulihan kota asalnya. Semua
 *  langkah yang cocok kini diterapkan persis isi berkas;
 *  partisi toleran v1.34.0 (missingInSave / typeMismatch /
 *  fixedSkipped / leftAloneCount) dipertahankan, dan
 *  penolakan total hanya untuk integritas berkas (JSON
 *  rusak, format salah, player_id kota lain). Moves hasil
 *  impor ditandai di SaveFile
 *  (simCityLayoutMovesUnvalidated) supaya jalur Simpan
 *  File menerapkannya apa adanya juga — editor manual
 *  per bangunan tetap tervalidasi seperti sebelumnya.
 * - Jalan hanya ditampilkan/diekspor: impor tidak pernah
 *  mengubah jalan (semantik Python).
 * - Format v2 (v1.40.0): segmen jalan BISA dipindah —
 *  editor manual + ekspor/impor v2 (daftar `jalan`
 *  berisi objek {i,h,x1,y1,x2,y2}); segmen pintu masuk
 *  (Highway1) TERKUNCI. Kelayakan struktural terbukti
 *  di PC. Impor berkas v1 tetap
 *  diterima dan TIDAK mengubah jalan (semantik v1).
 *  Editor juga bisa MENAMBAH bangunan baru: entitas
 *  diklon dari donor sejenis di kota yang sama, id
 *  instans mengikuti penghitung doc13 f10.f13
 *  (terbukti f13 = id terbesar + 1 di save asli).
 *
 * Hasil edit posisi dinyatakan sebagai replacement span
 * pesan doc13 (grup f10 yang di-refresh) untuk disambung
 * SimCitySave.build bersama span statistiknya; segel HMAC
 * dihitung ulang oleh build seperti edit SimCity lain.
 */
object SimCityLayout {

    // ================= data aset (dibangkitkan dari Python) =================

    /** Satu baris tabel Units (definisi resmi game). */
    class UnitDef(
        val sizeX: Long, val sizeY: Long,
        val radiusX: Long, val radiusY: Long,
        val radiusOffX: Long, val radiusOffY: Long,
        val offX: Long, val offY: Long,
        val capacity: Long, val incCapacity: Long,
    )

    private class LayoutData(
        /** hash tipe -> (nama-ce, nama tampilan/ename). */
        val names: Map<Long, Pair<String, String>>,
        /** nama unit -> definisi (hanya unit berbaris di tabel Units). */
        val units: Map<String, UnitDef>,
        /** ename terklasifikasi -> (nama unit?, sumber "record"/"tebakan"?). */
        val buildingUnit: Map<String, Pair<String?, String?>>,
    )

    @Volatile
    private var layoutData: LayoutData? = null

    /**
     * Muat berkas data aset (simcity_layout_data.txt) sekali.
     * Mengembalikan false bila berkas rusak/tidak lengkap —
     * editor + ekspor/impor lalu ditolak (fail-closed),
     * karena nama/unit tebakan lokal akan menyimpang dari
     * tool PC terbukti.
     */
    fun ensureData(bytes: ByteArray): Boolean {
        if (layoutData != null) return true
        return try {
            val text = String(bytes, Charsets.UTF_8)
            val names = HashMap<Long, Pair<String, String>>()
            val units = HashMap<String, UnitDef>()
            val bunit = HashMap<String, Pair<String?, String?>>()
            var section = ""
            for (line in text.split('\n')) {
                val l = line.trimEnd('\r')
                if (l.isEmpty() || l.startsWith("# simcity")) continue
                if (l == "##NAMES" || l == "##UNITS" || l == "##BUNIT") {
                    section = l
                    continue
                }
                val parts = l.split('\t')
                when (section) {
                    "##NAMES" -> {
                        if (parts.size != 3) return false
                        val h = parts[0].toLongOrNull() ?: return false
                        names[h] = parts[1] to parts[2]
                    }
                    "##UNITS" -> {
                        if (parts.size != 2) return false
                        val v = parts[1].split(',').map { it.toLongOrNull() ?: return false }
                        if (v.size != 10) return false
                        units[parts[0]] = UnitDef(
                            v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9],
                        )
                    }
                    "##BUNIT" -> {
                        if (parts.size != 3) return false
                        bunit[parts[0]] = Pair(
                            if (parts[1] == "-") null else parts[1],
                            if (parts[2] == "-") null else parts[2],
                        )
                    }
                    else -> return false
                }
            }
            if (names.isEmpty() || units.isEmpty() || bunit.isEmpty()) return false
            layoutData = LayoutData(names, units, bunit)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun dataLoaded(): Boolean = layoutData != null

    private fun data(): LayoutData =
        layoutData ?: throw IllegalStateException("Data tata letak belum dimuat")

    // ================= node protobuf (mirror sst.Node) =================

    /**
     * Node protobuf generik (wire 0/1/2/5 + grup proto2 3/4),
     * mirror Node di : raw asli disimpan
     * apa adanya; refresh menghitung ulang raw dari anak
     * (persis refresh city_editor) — serialisasi ulang sub-
     * pohon yang tidak diedit menghasilkan byte yang sama.
     * [start]/[rawLen] = rentang raw SAAT parse di buffer
     * pesan asal (hanya dipakai untuk node grup kota f10).
     */
    class PbNode(
        val field: Int,
        val wire: Int,
        var value: Long = 0L,
        var bytes: ByteArray? = null,
        var children: MutableList<PbNode>? = null,
        var raw: ByteArray,
        val start: Int = 0,
        val rawLen: Int = 0,
    )

    private class ParseFail(msg: String) : Exception(msg)

    private fun readVarint(buf: ByteArray, pos: Int, end: Int): Pair<Long, Int> {
        var result = 0L
        var shift = 0
        var p = pos
        while (true) {
            if (p >= end) throw ParseFail("varint overrun")
            val b = buf[p].toInt() and 0xFF
            p++
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) return result to p
            shift += 7
            if (shift > 70) throw ParseFail("varint too long")
        }
    }

    private class ParseResult(
        val nodes: MutableList<PbNode>,
        val pos: Int,
        val closed: Boolean,
    )

    /** Mirror _parse_fields. */
    private fun parseFields(
        buf: ByteArray, pos0: Int, end: Int, depth: Int, groupField: Int?,
    ): ParseResult {
        val nodes = ArrayList<PbNode>()
        var pos = pos0
        while (pos < end) {
            val nstart = pos
            val (key, np) = readVarint(buf, pos, end)
            pos = np
            val field = (key ushr 3).toInt()
            val wire = (key and 7).toInt()
            if (field == 0) throw ParseFail("field 0 at $nstart")
            when (wire) {
                4 -> {
                    if (groupField != null && field == groupField) {
                        return ParseResult(nodes, pos, true)
                    }
                    throw ParseFail("unmatched end-group at $nstart")
                }
                0 -> {
                    val (v, np2) = readVarint(buf, pos, end)
                    pos = np2
                    nodes.add(
                        PbNode(field, wire, value = v,
                            raw = buf.copyOfRange(nstart, pos), start = nstart,
                            rawLen = pos - nstart)
                    )
                }
                1 -> {
                    if (pos + 8 > end) throw ParseFail("fixed64 overrun")
                    var v = 0L
                    for (i in 0 until 8) {
                        v = v or ((buf[pos + i].toInt() and 0xFF).toLong() shl (8 * i))
                    }
                    pos += 8
                    nodes.add(
                        PbNode(field, wire, value = v,
                            raw = buf.copyOfRange(nstart, pos), start = nstart,
                            rawLen = pos - nstart)
                    )
                }
                5 -> {
                    if (pos + 4 > end) throw ParseFail("fixed32 overrun")
                    var v = 0L
                    for (i in 0 until 4) {
                        v = v or ((buf[pos + i].toInt() and 0xFF).toLong() shl (8 * i))
                    }
                    pos += 4
                    nodes.add(
                        PbNode(field, wire, value = v,
                            raw = buf.copyOfRange(nstart, pos), start = nstart,
                            rawLen = pos - nstart)
                    )
                }
                2 -> {
                    val (lnL, np2) = readVarint(buf, pos, end)
                    pos = np2
                    if (lnL < 0 || pos + lnL > end) throw ParseFail("len overrun")
                    val ln = lnL.toInt()
                    val chunk = buf.copyOfRange(pos, pos + ln)
                    pos += ln
                    var children: MutableList<PbNode>? = null
                    if (ln > 0 && depth < 100) {
                        children = try {
                            parseFields(chunk, 0, ln, depth + 1, null).nodes
                        } catch (e: ParseFail) {
                            null
                        }
                    }
                    nodes.add(
                        PbNode(field, wire, bytes = chunk, children = children,
                            raw = buf.copyOfRange(nstart, pos), start = nstart,
                            rawLen = pos - nstart)
                    )
                }
                3 -> {
                    if (depth >= 100) throw ParseFail("too deep")
                    val r = parseFields(buf, pos, end, depth + 1, field)
                    pos = r.pos
                    if (!r.closed) throw ParseFail("group not closed")
                    nodes.add(
                        PbNode(field, wire, children = r.nodes,
                            raw = buf.copyOfRange(nstart, pos), start = nstart,
                            rawLen = pos - nstart)
                    )
                }
                else -> throw ParseFail("bad wire $wire at $nstart")
            }
        }
        return ParseResult(nodes, pos, groupField == null)
    }

    /** Mirror parse_message: pesan harus terurai 100% bersih. */
    private fun parseMessage(buf: ByteArray): List<PbNode>? {
        return try {
            val r = parseFields(buf, 0, buf.size, 0, null)
            if (r.pos != buf.size) null else r.nodes
        } catch (e: ParseFail) {
            null
        }
    }

    /** Mirror enc_varint city_editor (kanonik, 64-bit). */
    private fun encVarint(v: Long): ByteArray {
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

    private fun tagOf(field: Int, wire: Int): ByteArray =
        encVarint((field.toLong() shl 3) or wire.toLong())

    /** Mirror refresh city_editor: hitung ulang raw dari anak/nilai. */
    private fun refresh(n: PbNode) {
        val ch = n.children
        if (ch != null) {
            for (c in ch) refresh(c)
            val bodyStream = ByteArrayOutputStream()
            for (c in ch) bodyStream.write(c.raw)
            val body = bodyStream.toByteArray()
            when (n.wire) {
                3 -> n.raw = tagOf(n.field, 3) + body + tagOf(n.field, 4)
                2 -> {
                    n.raw = tagOf(n.field, 2) + encVarint(body.size.toLong()) + body
                    n.bytes = body
                }
            }
            return
        }
        when (n.wire) {
            0 -> n.raw = tagOf(n.field, 0) + encVarint(n.value)
            2 -> {
                val b = n.bytes ?: ByteArray(0)
                n.raw = tagOf(n.field, 2) + encVarint(b.size.toLong()) + b
            }
            5 -> {
                val out = ByteArrayOutputStream()
                out.write(tagOf(n.field, 5))
                for (i in 0 until 4) out.write(((n.value ushr (8 * i)) and 0xFF).toInt())
                n.raw = out.toByteArray()
            }
            1 -> {
                val out = ByteArrayOutputStream()
                out.write(tagOf(n.field, 1))
                for (i in 0 until 8) out.write(((n.value ushr (8 * i)) and 0xFF).toInt())
                n.raw = out.toByteArray()
            }
        }
    }

    private fun get1(ns: List<PbNode>, f: Int): PbNode? = ns.firstOrNull { it.field == f }

    /** Mirror set_varint city_editor: field wajib ada + varint. */
    private fun setVarint(ns: List<PbNode>, f: Int, value: Long) {
        val n = get1(ns, f)
        if (n == null || n.wire != 0) {
            throw IllegalStateException("field $f bukan varint / tidak ada")
        }
        n.value = value
        refresh(n)
    }

    // ================= model kota (mirror City city_editor) =================

    /** Satu entitas bangunan doc13.f10.f12 (mirror _decode). */
    class Entity(
        val node: PbNode,
        val iid: Long,
        val x: Long,
        val y: Long,
        val f3: Long,
        val thash: Long,
        /** Nama-ce: katalog + ekstra — otoritatif untuk geometri. */
        val ceName: String,
        /** Nama tampilan (ename): untuk UI + ekspor "t". */
        val displayName: String,
        val content: Long?,
        val variant: Long?,
        /** Populasi per bangunan (grup f21) — penanda residensial. */
        val pop: Long?,
    ) {
        /** Objek tetap dunia: tipe FIXED_TYPES atau anchor ganjil. */
        val isFixed: Boolean
            get() = ceName in FIXED_TYPES || x % 2 != 0L || y % 2 != 0L
    }

    /** Hasil parse grup kota dari pesan doc13. */
    class City(
        val cityMsg: PbNode,
        val entities: List<Entity>,
        /** Segmen jalan untuk ekspor: [x1, y1, x2, y2, hash tipe] (boleh null per elemen). */
        val roadExport: List<List<Long?>>,
        /** Segmen jalan untuk geometri: (x1, y1, x2, y2). */
        val roadSegs: List<LongArray>,
        val openAreas: List<Long>,
        /** Node segmen jalan (urut sama dengan [roadSegs]) — bahan planReplacements v2. */
        val roadNodes: List<PbNode> = emptyList(),
        /** Nilai penghitung id instans grup kota (f13) saat parse; id baru dialokasi dari sini. */
        val nextIid: Long = 0L,
    ) {
        val byIid: Map<Long, Entity> = entities.associateBy { it.iid }
    }

    /** Hash segmen pintu masuk dunia luar (Highway1) — TERKUNCI di editor/impor jalan. */
    const val HIGHWAY_HASH = 16051015L

    /** Hash tipe jalan tertinggi Road7 (djb2 'road7'). */
    const val ROAD7_HASH = 273445218L

    /**
     * Perpindahan satu segmen jalan (format v2): indeks
     * segmen di daftar kota + koordinat ujung BARU.
     * Identitas segmen = indeks + koordinat lama.
     */
    class RoadMove(val x1: Int, val y1: Int, val x2: Int, val y2: Int)

    /**
     * Permintaan tambah bangunan baru di editor: hash
     * tipe (donornya wajib ada di kota target yang sama)
     * + posisi anchor pilihan user.
     */
    class LayoutAdd(val thash: Long, val x: Int, val y: Int)

    /** Nama tampilan tier jalan dari hash tipenya (untuk UI editor + dialog). */
    fun roadTierName(hash: Long?): String = when {
        hash == null -> "Jalan (tipe tidak dikenal)"
        hash == HIGHWAY_HASH -> "Highway1 — pintu masuk"
        hash in 273445212L..273445218L -> "Road${hash - 273445211L}"
        else -> "Jalan tipe #$hash"
    }

    /**
     * Katalog tipe bangunan yang bisa DITAMBAHKAN di
     * kota target: tipe-tipe yang sudah punya contoh
     * (donor) di kota itu, selain objek tetap dunia —
     * (hash tipe, nama tampilan), urut nama.
     */
    fun buildingCatalog(
        doc: SimCitySave.Doc,
        region: Boolean = false,
    ): List<Pair<Long, String>> {
        val city = parseCity(doc, region) ?: return emptyList()
        val seen = LinkedHashMap<Long, String>()
        for (e in city.entities) {
            if (e.ceName in FIXED_TYPES) continue
            if (e.thash !in seen) seen[e.thash] = e.displayName
        }
        return seen.entries.map { it.key to it.value }.sortedBy { it.second }
    }

    /**
     * True bila save punya dokumen kota REGION (doc13
     * f40) yang terurai bersih sebagai kota — gerbang
     * pemilih target Editor Tata Letak (v1.38.0). Region
     * baru muncul di save sesudah user membuka region
     * pertamanya di game (di save asli: Limestone
     * Cliffs, pertama kali di kas-save10).
     */
    fun hasRegion(doc: SimCitySave.Doc): Boolean = parseCity(doc, region = true) != null

    /**
     * Parse pesan doc13 dari [doc] menjadi model kota.
     * Null bila struktur tidak persis cocok (fail-closed):
     * pesan tidak terurai bersih, grup kota/entitas tanpa
     * anak, entitas tanpa f1/f2/f4/f28, atau segmen jalan
     * tanpa koordinat lengkap (Python akan crash pada save
     * seperti itu — di sini ditolak bersih-bersih).
     */
    fun parseCity(doc: SimCitySave.Doc, region: Boolean = false): City? {
        val d = layoutData ?: return null
        val msg = doc.docs[doc.cityDocIndex].second
        val nodes = parseMessage(msg) ?: return null
        // v1.38.0: target REGION membaca simpul kota kedua
        // doc13 f40 (dokumen kota region utuh, format isi
        // identik grup kota f10 — FEATURE_AUDIT §2.2,
        // terbukti di save asli: entitas Limestone,
        // jalan, area). Ibu Kota tetap f10 seperti biasa.
        val cityMsg = get1(nodes, if (region) 40 else 10) ?: return null
        val cm = cityMsg.children ?: return null

        val entities = ArrayList<Entity>()
        for (node in cm) {
            if (node.field != 12) continue
            val ch = node.children ?: return null
            fun v(f: Int): Long? {
                val n = get1(ch, f) ?: return null
                return if (n.wire == 0) n.value else null
            }
            val x = v(1) ?: return null
            val y = v(2) ?: return null
            val f3 = v(3) ?: 0L
            val thash = v(4) ?: return null
            val iid = v(28) ?: return null
            val g10 = get1(ch, 10)
            val content = g10?.children?.let { gc ->
                get1(gc, 1)?.let { if (it.wire == 0) it.value else null }
            }
            val variant = g10?.children?.let { gc ->
                get1(gc, 2)?.let { if (it.wire == 0) it.value else null }
            }
            val g21 = get1(ch, 21)
            val pop = g21?.children?.let { gc ->
                get1(gc, 1)?.let { if (it.wire == 0) it.value else null }
            }
            val names = d.names[thash]
            entities.add(
                Entity(
                    node, iid, x, y, f3, thash,
                    names?.first ?: "hash_$thash",
                    names?.second ?: "hash_$thash",
                    content, variant, pop,
                )
            )
        }

        val roadExport = ArrayList<List<Long?>>()
        val roadSegs = ArrayList<LongArray>()
        val roadNodes = ArrayList<PbNode>()
        val roadsGroup = get1(cm, 10)
        val roadsChildren = roadsGroup?.children
        if (roadsChildren != null) {
            for (seg in roadsChildren) {
                if (seg.field != 1) continue
                val segChildren = seg.children ?: continue
                val vmap = HashMap<Int, Long>()
                for (c in segChildren) {
                    if (c.wire == 0) vmap[c.field] = c.value
                }
                roadExport.add(listOf(vmap[3], vmap[4], vmap[5], vmap[6], vmap[1]))
                val x1 = vmap[3] ?: return null
                val y1 = vmap[4] ?: return null
                val x2 = vmap[5] ?: return null
                val y2 = vmap[6] ?: return null
                roadSegs.add(longArrayOf(x1, y1, x2, y2))
                roadNodes.add(seg)
            }
        }

        // Penghitung id instans grup kota (f13):
        // terbukti = id instans terbesar + 1 di save
        // asli (847 vs maks 846 di kas-save11) — id
        // bangunan baru dialokasi dari nilai ini.
        val f13Node = get1(cm, 13)
        val maxIid = entities.maxOfOrNull { it.iid } ?: 0L
        val nextIid = if (f13Node != null && f13Node.wire == 0) {
            maxOf(f13Node.value, maxIid + 1)
        } else {
            maxIid + 1
        }

        val openAreas = ArrayList<Long>()
        val g11 = get1(cm, 11)
        val g11Children = g11?.children
        if (g11Children != null) {
            for (e in g11Children) {
                val ch = e.children ?: continue
                val n = get1(ch, 1) ?: continue
                if (n.wire == 0) openAreas.add(n.value)
            }
        }
        return City(cityMsg, entities, roadExport, roadSegs, openAreas, roadNodes, nextIid)
    }

    // ================= geometri (mirror city_editor) =================

    private const val TILE = 4L

    /** Footprint TERBUKTI (petak) — mirror FOOTPRINT city_editor. */
    private val FOOTPRINT: Map<String, Pair<Int, Int>> = mapOf(
        "Residential_Base" to (2 to 2), "Residential_L1" to (2 to 2),
        "Residential_L2" to (2 to 2), "Residential_L3" to (2 to 2),
        "Residential_L4" to (2 to 2), "Residential_L5" to (2 to 2),
        "ConstructionMaterialsFactory" to (2 to 2), "AdTechFactory" to (2 to 2),
        "Wind_Power_Plant_L1" to (2 to 2), "Wind_Power_Plant_L5" to (2 to 2),
        "BuildingMaterialShop" to (2 to 2), "ToolShop" to (2 to 2),
        "Material_Storage_L1" to (1 to 2), "City_Hall" to (2 to 3),
        "Water_Tower_L1" to (1 to 1), "Small_Wind_Power_Plant_L1" to (1 to 1),
        "Park_Fountain" to (1 to 1), "Trade_Depot_L1" to (3 to 2),
    )

    /** Objek tetap dunia — mirror FIXED_TYPES city_editor. */
    private val FIXED_TYPES: Set<String> = setOf(
        "Truck_Terminal", "Ship_Terminal_WIP1", "Trade_HQ", "Vu_Tower_WIP1",
        "Airport_WIP0", "AdBillboard", "AdBillboardSecond",
        "Competition_Tower_WIP1", "Merchant_Shop_WIP1", "Clan_House_WIP1",
        "War_Submarine_WIP", "War_Delivery_WIP", "Monster",
        "MassTransitHQ_UnderConstruction", "OutsideCity_DummyStation",
    )

    /** Span (x0, x1, y0, y1) entitas bernama [ceName] di anchor (x, y); null bila footprint tak terbukti. */
    private fun spanOf(ceName: String, x: Long, y: Long): LongArray? {
        val fp = FOOTPRINT[ceName] ?: return null
        val w = fp.first * TILE
        val h = fp.second * TILE
        return longArrayOf(x - w / 2, x + w / 2, y - h / 2, y + h / 2)
    }

    private fun roadSpans(city: City): List<LongArray> = roadSpansOf(city.roadSegs)

    /** Span jalan (dengan bantalan 2) untuk daftar segmen arbitrer — mis. keadaan final sesudah road moves. */
    private fun roadSpansOf(segs: List<LongArray>): List<LongArray> =
        segs.map { s ->
            longArrayOf(
                minOf(s[0], s[2]) - 2, maxOf(s[0], s[2]) + 2,
                minOf(s[1], s[3]) - 2, maxOf(s[1], s[3]) + 2,
            )
        }

    /** Daftar segmen final: segmen save ditimpa [roadMoves] per indeks. */
    private fun finalRoadSegs(
        city: City,
        roadMoves: Map<Int, RoadMove>,
    ): List<LongArray> =
        city.roadSegs.mapIndexed { i, s ->
            roadMoves[i]?.let {
                longArrayOf(it.x1.toLong(), it.y1.toLong(), it.x2.toLong(), it.y2.toLong())
            } ?: s
        }

    /** Titik potong dua segmen sejajar sumbu yang tidak sejajar satu sama lain; null bila tidak berpotongan. */
    private fun segCrossPoint(a: LongArray, b: LongArray): Pair<Long, Long>? {
        val aH = a[1] == a[3]
        val bH = b[1] == b[3]
        if (aH == bH) return null
        val h = if (aH) a else b
        val v = if (aH) b else a
        val cx = v[0]
        val cy = h[1]
        if (cx < minOf(h[0], h[2]) || cx > maxOf(h[0], h[2])) return null
        if (cy < minOf(v[1], v[3]) || cy > maxOf(v[1], v[3])) return null
        return cx to cy
    }

    /** True bila garis segmen menembus INTERIOR span bangunan (sentuhan tepi = berdampingan, bukan menembus). */
    private fun segStrictlyInsideSpan(seg: LongArray, span: LongArray): Boolean {
        return if (seg[1] == seg[3]) { // horizontal
            seg[1] > span[2] && seg[1] < span[3] &&
                minOf(maxOf(seg[0], seg[2]), span[1]) - maxOf(minOf(seg[0], seg[2]), span[0]) > 0
        } else { // vertikal
            seg[0] > span[0] && seg[0] < span[1] &&
                minOf(maxOf(seg[1], seg[3]), span[3]) - maxOf(minOf(seg[1], seg[3]), span[2]) > 0
        }
    }

    private fun overlaps(a: LongArray, b: LongArray): Boolean =
        a[0] < b[1] && b[0] < a[1] && a[2] < b[3] && b[2] < a[3]

    private fun touchedSides(spans: List<LongArray>, span: LongArray): Set<String> {
        val sides = HashSet<String>()
        for (rs in spans) {
            if (span[1] == rs[0] && span[2] < rs[3] && rs[2] < span[3]) sides.add("+x")
            if (span[0] == rs[1] && span[2] < rs[3] && rs[2] < span[3]) sides.add("-x")
            if (span[3] == rs[2] && span[0] < rs[1] && rs[0] < span[1]) sides.add("+y")
            if (span[2] == rs[3] && span[0] < rs[1] && rs[0] < span[1]) sides.add("-y")
        }
        return sides
    }

    /** Urutan preferensi f3 terbukti: -y(6) > +y(2) > -x(5) > +x(0). */
    private val F3_ORDER: List<Pair<String, Long>> =
        listOf("-y" to 6L, "+y" to 2L, "-x" to 5L, "+x" to 0L)

    private fun f3For(spans: List<LongArray>, span: LongArray): Long? {
        val sides = touchedSides(spans, span)
        for ((side, code) in F3_ORDER) {
            if (side in sides) return code
        }
        return null
    }

    private fun spanText(s: LongArray): String = "(${s[0]}, ${s[1]}, ${s[2]}, ${s[3]})"

    // ================= validasi (mirror validate_final city_layout) =================

    /** Posisi final semua entitas: posisi save ditimpa [moves]. */
    fun finalPositions(city: City, moves: Map<Long, Pair<Int, Int>>): Map<Long, Pair<Long, Long>> {
        val out = HashMap<Long, Pair<Long, Long>>()
        for (e in city.entities) {
            val m = moves[e.iid]
            out[e.iid] = if (m != null) m.first.toLong() to m.second.toLong() else e.x to e.y
        }
        return out
    }

    /**
     * Mirror validate_final city_layout.py atas keadaan akhir.
     * Mengembalikan (errors, warnings) — errors non-kosong =
     * tata letak ditolak.
     */
    private fun validateFinal(
        city: City,
        finalPos: Map<Long, Pair<Long, Long>>,
        moved: Set<Long>,
    ): Pair<List<String>, List<String>> {
        val errors = ArrayList<String>()
        val warnings = ArrayList<String>()
        val spans = HashMap<Long, LongArray?>()
        for (e in city.entities) {
            val (x, y) = finalPos.getValue(e.iid)
            spans[e.iid] = spanOf(e.ceName, x, y)
        }
        val rspans = roadSpans(city)
        val modeled = city.entities.filter { spans[it.iid] != null }
        for ((i, a) in modeled.withIndex()) {
            val sa = spans[a.iid]!!
            for (rs in rspans) {
                if (overlaps(sa, rs)) {
                    errors.add("id${a.iid} ${a.displayName}: menabrak jalan ${spanText(rs)}")
                }
            }
            for (b in modeled.subList(i + 1, modeled.size)) {
                if (overlaps(sa, spans[b.iid]!!)) {
                    errors.add(
                        "id${a.iid} ${a.displayName} menabrak id${b.iid} ${b.displayName}"
                    )
                }
            }
            if (touchedSides(rspans, sa).isEmpty()) {
                errors.add(
                    "id${a.iid} ${a.displayName}: tidak menempel jalan mana pun pada posisi final"
                )
            }
        }
        for (iid in moved) {
            val e = city.byIid.getValue(iid)
            val (x, y) = finalPos.getValue(iid)
            if (x % 2 != 0L || y % 2 != 0L) {
                errors.add(
                    "id$iid ${e.displayName}: anchor tujuan ($x,$y) di luar kisi " +
                        "(koordinat harus genap)"
                )
            }
            if (spans[iid] == null) {
                val pt = longArrayOf(x - 2, x + 2, y - 2, y + 2)
                for (rs in rspans) {
                    if (overlaps(pt, rs)) {
                        errors.add(
                            "id$iid ${e.displayName}: anchor berada di atas jalan ${spanText(rs)}"
                        )
                    }
                }
                for (b in modeled) {
                    if (overlaps(pt, spans[b.iid]!!)) {
                        errors.add(
                            "id$iid ${e.displayName}: anchor berada di dalam " +
                                "${b.displayName} id${b.iid}"
                        )
                    }
                }
                if (touchedSides(rspans, pt).isEmpty()) {
                    errors.add("id$iid ${e.displayName}: tidak menempel jalan (cek titik anchor)")
                }
                warnings.add(
                    "id$iid ${e.displayName}: footprint belum terbukti — " +
                        "validasi diturunkan ke cek titik anchor"
                )
            }
        }
        return errors to warnings
    }

    /** Id instans yang benar-benar berpindah oleh [moves] (posisi beda dari save). */
    private fun movedIids(city: City, moves: Map<Long, Pair<Int, Int>>): Set<Long> {
        val out = HashSet<Long>()
        for ((iid, m) in moves) {
            val e = city.byIid[iid] ?: continue
            if (e.x != m.first.toLong() || e.y != m.second.toLong()) out.add(iid)
        }
        return out
    }

    /**
     * Validasi satu set moves terhadap save: id harus ada,
     * objek tetap tidak boleh berpindah, dan keadaan final
     * harus lulus validateFinal. Daftar kesalahan (kosong =
     * sah) — dipakai editor manual dan planReplacements
     * mode tervalidasi. Impor berkas TIDAK memakainya lagi
     * sejak v1.36.0 (moves impor diterapkan apa adanya
     * lewat planReplacements mode unvalidated).
     */
    fun validateMoves(
        doc: SimCitySave.Doc,
        moves: Map<Long, Pair<Int, Int>>,
        region: Boolean = false,
    ): List<String> = validateAll(doc, moves, emptyMap(), emptyList(), region)

    /**
     * Validasi GABUNGAN keadaan final (v1.40.0): moves
     * bangunan + road moves + bangunan tambahan dinilai
     * terhadap keadaan akhir yang sama — bangunan
     * dinilai validateFinal di atas jalan FINAL (sesudah
     * road moves), bangunan tambahan sebagai entitas
     * semu berdonor, dan segmen yang berpindah dinilai
     * aturan jalan §4c (ujung ≡ 2
     * mod 4, sejajar sumbu, panjang kelipatan 4,
     * tersambung di ujung segmen lain, tanpa tumpang
     * tindih/potongan di tengah segmen, tanpa menembus
     * bangunan, pintu masuk terkunci). Daftar kesalahan
     * (kosong = sah) — dipakai editor manual dan
     * planReplacements mode tervalidasi.
     */
    fun validateAll(
        doc: SimCitySave.Doc,
        moves: Map<Long, Pair<Int, Int>>,
        roadMoves: Map<Int, RoadMove>,
        adds: List<LayoutAdd>,
        region: Boolean = false,
    ): List<String> {
        val city = parseCity(doc, region)
            ?: return listOf("Tata letak kota tidak bisa diurai dari file ini")
        val errors = ArrayList<String>()
        for (iid in moves.keys) {
            if (iid !in city.byIid) errors.add("id instans $iid tidak ditemukan")
        }
        if (errors.isNotEmpty()) return errors
        val moved = movedIids(city, moves)
        for (iid in moved) {
            val e = city.byIid.getValue(iid)
            if (e.isFixed) {
                errors.add("id$iid ${e.displayName} adalah objek tetap dunia — tidak boleh dipindah")
            }
        }
        // Entitas semu untuk bangunan tambahan (donor =
        // contoh sejenis di kota yang sama; id semu
        // negatif supaya tidak bertabrakan id asli).
        val pseudo = ArrayList<Entity>()
        for ((k, a) in adds.withIndex()) {
            val donor = city.entities.firstOrNull { it.thash == a.thash }
            if (donor == null) {
                errors.add(
                    "Bangunan tipe #${a.thash} tidak punya contoh di kota ini — tidak bisa ditambahkan"
                )
                continue
            }
            if (donor.ceName in FIXED_TYPES) {
                errors.add("${donor.displayName} adalah objek tetap dunia — tidak boleh ditambah")
                continue
            }
            pseudo.add(
                Entity(
                    donor.node, -(k + 1).toLong(), a.x.toLong(), a.y.toLong(),
                    donor.f3, donor.thash, donor.ceName, donor.displayName,
                    donor.content, donor.variant, donor.pop,
                )
            )
        }
        val finalSegs = finalRoadSegs(city, roadMoves)
        val finalEntities = city.entities + pseudo
        val finalPos = HashMap(finalPositions(city, moves))
        for (p in pseudo) finalPos[p.iid] = p.x to p.y
        val synth = City(
            city.cityMsg, finalEntities, city.roadExport, finalSegs,
            city.openAreas, city.roadNodes, city.nextIid,
        )
        val (verr, _) = validateFinal(synth, finalPos, moved + pseudo.map { it.iid }.toSet())
        errors.addAll(verr)
        errors.addAll(validateRoadMoves(city, roadMoves, finalSegs, finalEntities, finalPos))
        return errors
    }

    /** Aturan jalan §4c untuk segmen yang berpindah (keadaan final [finalSegs]). */
    private fun validateRoadMoves(
        city: City,
        roadMoves: Map<Int, RoadMove>,
        finalSegs: List<LongArray>,
        finalEntities: List<Entity>,
        finalPos: Map<Long, Pair<Long, Long>>,
    ): List<String> {
        val errors = ArrayList<String>()
        for ((idx, rm) in roadMoves) {
            if (idx !in city.roadSegs.indices) {
                errors.add("Segmen jalan #${idx + 1} tidak ditemukan")
                continue
            }
            val orig = city.roadSegs[idx]
            if (orig[0] == rm.x1.toLong() && orig[1] == rm.y1.toLong() &&
                orig[2] == rm.x2.toLong() && orig[3] == rm.y2.toLong()
            ) {
                continue
            }
            val label = "Segmen jalan #${idx + 1}"
            if (city.roadExport[idx].getOrNull(4) == HIGHWAY_HASH) {
                errors.add("$label adalah pintu masuk (Highway1) — terkunci, tidak bisa dipindah")
                continue
            }
            val pts = listOf(rm.x1 to rm.y1, rm.x2 to rm.y2)
            for ((px, py) in pts) {
                if ((px - 2) % 4 != 0 || (py - 2) % 4 != 0) {
                    errors.add("$label: ujung ($px, $py) tidak di garis jalan (koordinat harus ≡ 2 mod 4)")
                }
            }
            if (rm.x1 != rm.x2 && rm.y1 != rm.y2) {
                errors.add("$label: segmen harus lurus sejajar sumbu (horizontal atau vertikal)")
            }
            val len = kotlin.math.abs(rm.x2 - rm.x1) + kotlin.math.abs(rm.y2 - rm.y1)
            if (len < 4 || len % 4 != 0) {
                errors.add("$label: panjang segmen harus kelipatan 4 dan minimal 4 (sekarang $len)")
            }
            // Konektivitas: tiap ujung WAJIB berimpit
            // dengan ujung segmen LAIN pada keadaan final
            // (game membelah segmen di persimpangan —
            // sambungan di tengah segmen berisiko).
            for ((px, py) in pts) {
                val ok = finalSegs.withIndex().any { (j, s) ->
                    j != idx &&
                        ((s[0] == px.toLong() && s[1] == py.toLong()) ||
                            (s[2] == px.toLong() && s[3] == py.toLong()))
                }
                if (!ok) {
                    errors.add(
                        "$label: ujung ($px, $py) tidak menempel ujung segmen jalan lain — " +
                            "jalan harus tetap tersambung"
                    )
                }
            }
            val a = finalSegs[idx]
            for ((j, b) in finalSegs.withIndex()) {
                if (j == idx) continue
                // Tumpang tindih sejajar (satu garis, irisan positif).
                if (a[1] == a[3] && b[1] == b[3] && a[1] == b[1]) {
                    val ov = minOf(maxOf(a[0], a[2]), maxOf(b[0], b[2])) -
                        maxOf(minOf(a[0], a[2]), minOf(b[0], b[2]))
                    if (ov > 0) errors.add("$label tumpang tindih dengan segmen #${j + 1}")
                }
                if (a[0] == a[2] && b[0] == b[2] && a[0] == b[0]) {
                    val ov = minOf(maxOf(a[1], a[3]), maxOf(b[1], b[3])) -
                        maxOf(minOf(a[1], a[3]), minOf(b[1], b[3]))
                    if (ov > 0) errors.add("$label tumpang tindih dengan segmen #${j + 1}")
                }
                // Potongan di titik yang bukan ujung kedua segmen.
                val cross = segCrossPoint(a, b)
                if (cross != null) {
                    val (cx, cy) = cross
                    val aEnd = (cx == a[0] && cy == a[1]) || (cx == a[2] && cy == a[3])
                    val bEnd = (cx == b[0] && cy == b[1]) || (cx == b[2] && cy == b[3])
                    if (!(aEnd && bEnd)) {
                        errors.add(
                            "$label memotong segmen #${j + 1} di ($cx, $cy) — persimpangan " +
                                "harus di ujung kedua segmen"
                        )
                    }
                }
            }
            // Menembus bangunan ber-footprint terbukti.
            for (e in finalEntities) {
                val (ex, ey) = finalPos[e.iid] ?: continue
                val sp = spanOf(e.ceName, ex, ey) ?: continue
                if (segStrictlyInsideSpan(a, sp)) {
                    errors.add("$label menembus bangunan ${e.displayName} id${e.iid}")
                }
            }
        }
        return errors
    }

    // ================= terapkan moves -> replacement doc13 =================

    /**
     * Hitung replacement span pesan doc13 untuk [moves]
     * (mirror import_layout city_layout: tulis f1/f2/f3
     * entitas berpindah, refresh node + grup kota).
     * Melempar IllegalStateException berpesan Bahasa
     * Indonesia bila validasi gagal — tidak ada byte yang
     * dihasilkan sebagian. Moves kosong/no-op -> daftar
     * kosong (build berjalan seperti biasa).
     *
     * [unvalidated] (v1.36.0) = moves berasal dari IMPOR
     * berkas: validasi posisi (validateMoves) DILEWATI dan
     * moves diterapkan apa adanya, sesuai perintah Kas —
     * tanpa ini moves impor akan ditolak di sini dan
     * pemulihan kota buntu di tombol Simpan. Bila posisi
     * tujuan tidak menyentuh sisi jalan mana pun, f3 tidak
     * bisa dihitung ulang: mode unvalidated mempertahankan
     * f3 lama entitas (mode tervalidasi tetap melempar —
     * tak terjangkau sesudah validasi lulus). Moves editor
     * manual selalu lewat mode tervalidasi (default).
     */
    fun planReplacements(
        doc: SimCitySave.Doc,
        moves: Map<Long, Pair<Int, Int>>,
        unvalidated: Boolean = false,
        region: Boolean = false,
        roadMoves: Map<Int, RoadMove> = emptyMap(),
        adds: List<LayoutAdd> = emptyList(),
    ): List<Pair<Pair<Int, Int>, ByteArray>> {
        if (moves.isEmpty() && roadMoves.isEmpty() && adds.isEmpty() && !unvalidated) {
            return emptyList()
        }
        if (!unvalidated) {
            val errors = validateAll(doc, moves, roadMoves, adds, region)
            if (errors.isNotEmpty()) {
                throw IllegalStateException(
                    "Validasi tata letak final GAGAL:\n  - " +
                        errors.take(20).joinToString("\n  - ")
                )
            }
        }
        if (unvalidated && adds.isNotEmpty()) {
            // Tambahan bangunan tidak pernah datang dari
            // impor berkas (impor hanya memindah) — jalur
            // ini berarti pemanggil keliru.
            throw IllegalStateException("Impor berkas tidak bisa menambah bangunan")
        }
        val city = parseCity(doc, region)
            ?: throw IllegalStateException("Tata letak kota tidak bisa diurai dari file ini")
        val moved = movedIids(city, moves)
        // Road moves efektif: indeks sah + bukan pintu
        // masuk + koordinat benar-benar berubah. Mode
        // tervalidasi sudah menolak pelanggaran lewat
        // validateAll; saringan ini pertahanan struktural
        // untuk mode unvalidated (impor v2).
        val effRoadMoves = roadMoves.filter { (idx, rm) ->
            idx in city.roadSegs.indices &&
                city.roadExport[idx].getOrNull(4) != HIGHWAY_HASH &&
                !(city.roadSegs[idx][0] == rm.x1.toLong() &&
                    city.roadSegs[idx][1] == rm.y1.toLong() &&
                    city.roadSegs[idx][2] == rm.x2.toLong() &&
                    city.roadSegs[idx][3] == rm.y2.toLong())
        }
        if (moved.isEmpty() && effRoadMoves.isEmpty() && adds.isEmpty()) return emptyList()
        val finalPos = finalPositions(city, moves)
        val rspans = roadSpansOf(finalRoadSegs(city, effRoadMoves))
        for (iid in moved.sorted()) {
            val e = city.byIid.getValue(iid)
            val (x, y) = finalPos.getValue(iid)
            val span = spanOf(e.ceName, x, y) ?: longArrayOf(x - 2, x + 2, y - 2, y + 2)
            val code = f3For(rspans, span) ?: if (unvalidated) {
                e.f3
            } else {
                throw IllegalStateException("id$iid: f3 tidak bisa ditentukan")
            }
            val ch = e.node.children
                ?: throw IllegalStateException("id$iid: node entitas tidak punya anak")
            setVarint(ch, 1, x)
            setVarint(ch, 2, y)
            setVarint(ch, 3, code)
            refresh(e.node)
        }
        // Pindah segmen jalan (v2): hanya f3..f6 segmen
        // yang ditulis — f1 (tipe), f2, f7 (penghitung
        // mundur) tidak disentuh.
        for ((idx, rm) in effRoadMoves) {
            val seg = city.roadNodes[idx]
            val ch = seg.children
                ?: throw IllegalStateException("Segmen jalan #${idx + 1}: node tidak punya anak")
            setVarint(ch, 3, rm.x1.toLong())
            setVarint(ch, 4, rm.y1.toLong())
            setVarint(ch, 5, rm.x2.toLong())
            setVarint(ch, 6, rm.y2.toLong())
            refresh(seg)
        }
        // Tambah bangunan (v1.40.0): klon entitas donor
        // sejenis, id instans dialokasi dari penghitung
        // grup kota f13 (aturan game: id baru = f13,
        // lalu f13 naik) — populasi turunan TIDAK
        // ditulis (game menghitung ulang dari bangunan).
        if (adds.isNotEmpty()) {
            val cmChildren = city.cityMsg.children
                ?: throw IllegalStateException("Grup kota tidak punya anak")
            var nextId = city.nextIid
            for (add in adds) {
                val donor = city.entities.firstOrNull { it.thash == add.thash }
                    ?: throw IllegalStateException(
                        "Bangunan #${add.thash} tidak punya contoh di kota ini — tambahan dibatalkan"
                    )
                val clone = parseMessage(donor.node.raw)?.singleOrNull()
                    ?: throw IllegalStateException("Entitas donor tidak bisa disalin")
                val ch = clone.children
                    ?: throw IllegalStateException("Entitas donor tidak punya anak")
                val span = spanOf(donor.ceName, add.x.toLong(), add.y.toLong())
                    ?: longArrayOf(add.x - 2L, add.x + 2L, add.y - 2L, add.y + 2L)
                val code = f3For(rspans, span)
                    ?: throw IllegalStateException(
                        "Posisi bangunan baru (${add.x}, ${add.y}) tidak menempel jalan — " +
                            "kode sisi jalan tidak bisa ditentukan"
                    )
                setVarint(ch, 1, add.x.toLong())
                setVarint(ch, 2, add.y.toLong())
                setVarint(ch, 3, code)
                setVarint(ch, 28, nextId)
                refresh(clone)
                cmChildren.add(clone)
                nextId++
            }
            val f13Node = get1(cmChildren, 13)
            if (f13Node != null && f13Node.wire == 0) {
                f13Node.value = nextId
                refresh(f13Node)
            }
        }
        refresh(city.cityMsg)
        val span = city.cityMsg.start to (city.cityMsg.start + city.cityMsg.rawLen)
        return listOf(span to city.cityMsg.raw)
    }

    // ================= klasifikasi + cakupan (mirror city_layout) =================

    private val WAJIB = listOf("polisi", "pemadam", "kesehatan", "limbah", "air", "listrik")
    private val BOOST = listOf(
        "taman", "hiburan", "pendidikan", "transportasi",
        "perjudian", "landmark", "pantai", "gunung",
    )

    /** Mirror classify city_layout: (kelas, jenis) dari nama — INDIKASI kuat. */
    private fun classify(n: String): Pair<String, String>? {
        if ("Police" in n) return "polisi" to "wajib"
        if ("Firework" in n) return "hiburan" to "boost"
        if ("Fire" in n) return "pemadam" to "wajib"
        if (listOf("Hospital", "Clinic", "Health").any { it in n }) {
            return "kesehatan" to "wajib"
        }
        if ("Sewage" in n) return "limbah" to "wajib"
        if (listOf("WaterTower", "Water_Tower", "Water_Pumping", "WaterPlant", "Water_Plant")
                .any { it in n }
        ) {
            return "air" to "wajib"
        }
        if (listOf("Power_Plant", "PowerPlant").any { it in n }) {
            return "listrik" to "wajib"
        }
        if ("Beach" in n || "Boardwalk" in n) return "pantai" to "boost"
        if (listOf("Mountain", "Alpine", "Ski_").any { it in n }) {
            return "gunung" to "boost"
        }
        if ("Casino" in n || "Gambling" in n) return "perjudian" to "boost"
        if (listOf("School", "Library", "University", "College", "Education")
                .any { it in n }
        ) {
            return "pendidikan" to "boost"
        }
        if ("Park" in n) return "taman" to "boost"
        if (listOf("Entertainment", "Stadium", "Theatre", "Theater", "Cinema", "Concert")
                .any { it in n }
        ) {
            return "hiburan" to "boost"
        }
        if (n != "Trade_Depot_L1" && listOf(
                "Airport", "Station", "Bus_", "Train", "Tram", "Ferry", "Metro",
            ).any { it in n }
        ) {
            return "transportasi" to "boost"
        }
        if (listOf(
                "Landmark", "Statue", "Monument", "Shrine",
                "Mansion", "Castle", "Tower", "Art",
            ).any { it in n }
        ) {
            return "landmark" to "boost"
        }
        return null
    }

    private class Provider(
        val iid: Long, val tipe: String, val kelas: String, val jenis: String,
        val x: Long, val y: Long,
        val unit: String?, val unitSumber: String?, val unitDef: UnitDef?,
        val mode: String,
    )

    private const val DEF_PER_TILE = 40.0
    private const val DEF_PER_SAVEUNIT = 10L

    /** Mirror coverage city_layout: (layanan, cakupan) untuk posisi final. */
    private fun coverage(
        city: City,
        finalPos: Map<Long, Pair<Long, Long>>,
    ): Pair<JSONArray, JSONObject> {
        val d = data()
        val res = city.entities.filter { it.pop != null }
        val providers = LinkedHashMap<String, MutableList<Provider>>()
        for (k in WAJIB + BOOST) providers[k] = ArrayList()
        for (e in city.entities) {
            val (kelas, jenis) = classify(e.displayName) ?: continue
            val bu = d.buildingUnit[e.displayName]
            val unit = bu?.first
            val usrc = bu?.second
            val u = unit?.let { d.units[it] }
            val (x, y) = finalPos.getValue(e.iid)
            val mode = when {
                jenis == "wajib" && kelas in listOf("air", "listrik", "limbah") ->
                    "kapasitas"
                u != null && (u.radiusX > 0 || u.radiusY > 0) -> "jarak"
                else -> "tanpa-radius"
            }
            providers.getValue(kelas).add(
                Provider(e.iid, e.displayName, kelas, jenis, x, y, unit, usrc, u, mode)
            )
        }

        fun coveredBy(p: Provider, r: Entity): Boolean {
            val u = p.unitDef ?: return false
            val (rx, ry) = finalPos.getValue(r.iid)
            val cx = p.x * DEF_PER_SAVEUNIT + u.radiusOffX
            val cy = p.y * DEF_PER_SAVEUNIT + u.radiusOffY
            return kotlin.math.abs(rx * DEF_PER_SAVEUNIT - cx) <= u.radiusX &&
                kotlin.math.abs(ry * DEF_PER_SAVEUNIT - cy) <= u.radiusY
        }

        val cakupan = JSONObject()
        val cakWajib = JSONObject()
        for (kelas in WAJIB) {
            val provs = providers.getValue(kelas)
            val jarak = provs.filter { it.mode == "jarak" }
            val o = JSONObject()
            if (jarak.isNotEmpty()) {
                val covered = HashSet<Long>()
                for (p in jarak) {
                    for (r in res) {
                        if (coveredBy(p, r)) covered.add(r.iid)
                    }
                }
                o.put("mode", "jarak")
                o.put("penyedia", JSONArray(provs.map { it.iid }))
                o.put("tercakup", covered.size)
                o.put(
                    "tak_tercakup",
                    JSONArray(res.filter { it.iid !in covered }.map { it.iid }.sorted()),
                )
            } else {
                o.put("mode", if (provs.isNotEmpty()) "kapasitas" else "tidak-ada-penyedia")
                o.put("penyedia", JSONArray(provs.map { it.iid }))
                o.put("tercakup", res.size)
                o.put("tak_tercakup", JSONArray())
                o.put(
                    "catatan",
                    if (provs.isNotEmpty()) {
                        "layanan berbasis kapasitas (radius definisi 0 / bukan " +
                            "cakupan jarak) — tidak ada perumahan di luar jangkauan"
                    } else {
                        "tidak ada bangunan layanan kelas ini di kota"
                    },
                )
            }
            cakWajib.put(kelas, o)
        }
        cakupan.put("wajib", cakWajib)
        val cakBoost = JSONObject()
        for (kelas in BOOST) {
            val provs = providers.getValue(kelas)
            val jarak = provs.filter { it.mode == "jarak" }
            val covered = HashSet<Long>()
            for (p in jarak) {
                for (r in res) {
                    if (coveredBy(p, r)) covered.add(r.iid)
                }
            }
            val o = JSONObject()
            o.put("penyedia", JSONArray(provs.map { it.iid }))
            o.put("tercakup", covered.size)
            o.put("perumahan_tercakup", JSONArray(covered.sorted()))
            cakBoost.put(kelas, o)
        }
        cakupan.put("boost", cakBoost)

        val layanan = JSONArray()
        for (kelas in WAJIB + BOOST) {
            for (p in providers.getValue(kelas)) {
                val o = JSONObject()
                o.put("iid", p.iid)
                o.put("tipe", p.tipe)
                o.put("kelas", p.kelas)
                o.put("jenis", p.jenis)
                o.put("x", p.x)
                o.put("y", p.y)
                o.put("unit", p.unit ?: JSONObject.NULL)
                o.put("unit_sumber", p.unitSumber ?: JSONObject.NULL)
                val u = p.unitDef
                if (u != null) {
                    o.put("radius_def", JSONArray(listOf(u.radiusX, u.radiusY)))
                    o.put(
                        "radius_petak",
                        JSONArray(
                            listOf(
                                u.radiusX / DEF_PER_TILE,
                                u.radiusY / DEF_PER_TILE,
                            )
                        ),
                    )
                    o.put("kapasitas", u.capacity)
                } else {
                    o.put("radius_def", JSONObject.NULL)
                    o.put("radius_petak", JSONObject.NULL)
                    o.put("kapasitas", JSONObject.NULL)
                }
                o.put("mode", p.mode)
                if (p.mode == "jarak" && u != null) {
                    o.put(
                        "radius_offset_def",
                        JSONArray(listOf(u.radiusOffX, u.radiusOffY)),
                    )
                }
                layanan.put(o)
            }
        }
        return layanan to cakupan
    }

    // ================= ekspor JSON (mirror export_layout) =================

    /**
     * Ekspor tata letak kota sebagai JSON `simcity-layout`
     * v2 (v1.40.0) — bangunan ekuivalen ekspor v1
     * city_layout.py dari file yang sama; daftar `jalan`
     * kini berisi OBJEK {i, h, x1, y1, x2, y2} (indeks,
     * hash tipe, koordinat ujung) supaya segmen bisa
     * dipindah lewat impor v2. Posisi memakai posisi
     * final (save + [moves]/[roadMoves]/[adds] yang
     * sedang tertahan di editor); f3 entitas berpindah
     * dihitung ulang seperti saat disimpan. Bangunan
     * tambahan tampil dengan id instans alokasi f13.
     */
    fun exportJson(
        doc: SimCitySave.Doc,
        sourceName: String,
        moves: Map<Long, Pair<Int, Int>>,
        region: Boolean = false,
        roadMoves: Map<Int, RoadMove> = emptyMap(),
        adds: List<LayoutAdd> = emptyList(),
    ): JSONObject {
        val city = parseCity(doc, region)
            ?: throw IllegalStateException("Tata letak kota tidak bisa diurai dari file ini")
        val finalPos = finalPositions(city, moves)
        val moved = movedIids(city, moves)
        val rspans = roadSpansOf(finalRoadSegs(city, roadMoves))

        val root = JSONObject()
        root.put("format", "simcity-layout")
        root.put("versi", 2)
        root.put("sumber", sourceName)
        root.put("player_id", doc.playerId)
        // v1.38.0: penanda target kota — berkas region
        // hanya boleh diimpor kembali ke region (impor
        // membaca penanda ini; berkas lama tanpa
        // penanda = Ibu Kota, kompatibel ke belakang).
        root.put("target", if (region) "region" else "ibu-kota")

        val kota = JSONObject()
        kota.put("level", doc.level)
        kota.put("populasi", doc.population)
        kota.put("kapasitas", doc.capacity)
        kota.put("kebahagiaan", doc.happiness)
        kota.put("simoleons", doc.simoleons)
        kota.put("simcash", doc.simCash)
        kota.put("entitas", city.entities.size)
        kota.put("segmen_jalan", city.roadExport.size)
        kota.put("perumahan", city.entities.count { it.pop != null })
        root.put("kota", kota)

        root.put("area_terbuka", JSONArray(city.openAreas))

        val bangunan = JSONArray()
        for (e in city.entities) {
            val (x, y) = finalPos.getValue(e.iid)
            val o = JSONObject()
            o.put("i", e.iid)
            o.put("t", e.displayName)
            o.put("h", e.thash)
            o.put("x", x)
            o.put("y", y)
            var f3 = e.f3
            if (e.iid in moved) {
                val span = spanOf(e.ceName, x, y) ?: longArrayOf(x - 2, x + 2, y - 2, y + 2)
                val code = f3For(rspans, span)
                if (code != null) f3 = code
            }
            o.put("o", f3)
            o.put("c", e.content ?: JSONObject.NULL)
            o.put("v", e.variant ?: JSONObject.NULL)
            if (e.pop != null) o.put("p", e.pop)
            val kj = classify(e.displayName)
            if (kj != null) {
                o.put("k", kj.first)
                o.put("j", kj.second)
            }
            bangunan.put(o)
        }
        // Bangunan tambahan tertahan (v1.40.0): tampil
        // sebagai baris bangunan biasa dengan id alokasi
        // penghitung f13 — berkas hasil ekspor bisa
        // diimpor kembali sebagai moves bangunan itu
        // sesudah tambahan tersimpan.
        var nextAddId = city.nextIid
        for (add in adds) {
            val donor = city.entities.firstOrNull { it.thash == add.thash } ?: continue
            val o = JSONObject()
            o.put("i", nextAddId)
            nextAddId++
            o.put("t", donor.displayName)
            o.put("h", add.thash)
            o.put("x", add.x)
            o.put("y", add.y)
            val span = spanOf(donor.ceName, add.x.toLong(), add.y.toLong())
                ?: longArrayOf(add.x - 2L, add.x + 2L, add.y - 2L, add.y + 2L)
            o.put("o", f3For(rspans, span) ?: donor.f3)
            o.put("c", donor.content ?: JSONObject.NULL)
            o.put("v", donor.variant ?: JSONObject.NULL)
            if (donor.pop != null) o.put("p", donor.pop)
            val kj = classify(donor.displayName)
            if (kj != null) {
                o.put("k", kj.first)
                o.put("j", kj.second)
            }
            bangunan.put(o)
        }
        root.put("bangunan", bangunan)

        // Format v2: segmen sebagai objek {i, h, x1, y1,
        // x2, y2} dengan koordinat FINAL (road moves
        // tertahan diterapkan) — impor v2 mencocokkan
        // segmen lewat indeks + hash tipe.
        val jalan = JSONArray()
        for ((idx, seg) in city.roadExport.withIndex()) {
            val o = JSONObject()
            o.put("i", idx)
            o.put("h", seg.getOrNull(4) ?: JSONObject.NULL)
            val rm = roadMoves[idx]
            o.put("x1", rm?.x1?.toLong() ?: seg.getOrNull(0) ?: JSONObject.NULL)
            o.put("y1", rm?.y1?.toLong() ?: seg.getOrNull(1) ?: JSONObject.NULL)
            o.put("x2", rm?.x2?.toLong() ?: seg.getOrNull(2) ?: JSONObject.NULL)
            o.put("y2", rm?.y2?.toLong() ?: seg.getOrNull(3) ?: JSONObject.NULL)
            jalan.put(o)
        }
        root.put("jalan", jalan)

        val (layanan, cakupan) = coverage(city, finalPos)
        root.put("layanan", layanan)
        root.put("cakupan", cakupan)
        return root
    }

    // ================= impor JSON toleran (v1.34.0; tanpa validasi posisi sejak v1.36.0) =================

    /**
     * Hasil impor JSON tata letak TOLERAN (v1.34.0) —
     * pengganti penolakan kaku v1.32.0. Berkas tata letak
     * lama tetap bisa dipakai mengembalikan kota walau save
     * sudah berubah sejak berkas diekspor: yang hilang
     * dilewati, yang baru dibiarkan — semuanya tercatat di
     * sini untuk ditampilkan ke user. Sejak v1.36.0 tidak
     * ada lagi kategori langkah yang gugur oleh validasi
     * posisi: semua langkah yang cocok diterapkan apa
     * adanya (lihat importLayoutJson).
     */
    class LayoutImport(
        /**
         * Moves final untuk ditahan di SaveFile: moves
         * editor yang sudah tertahan digabung moves berkas
         * yang diterima (tanpa saring — v1.36.0).
         */
        val moves: Map<Long, Pair<Int, Int>>,
        /** Bangunan dari berkas yang berpindah dan diterima. */
        val movedCount: Int,
        /** Ada di berkas tapi TIDAK di save — dilewati: (iid, nama di berkas). */
        val missingInSave: List<Pair<Long, String>>,
        /** Id ada di save tapi hash tipenya beda — dilewati: (iid, nama di berkas). */
        val typeMismatch: List<Pair<Long, String>>,
        /** Objek tetap dunia yang diminta berpindah oleh berkas — dilewati: (iid, nama save). */
        val fixedSkipped: List<Pair<Long, String>>,
        /** Bangunan di save yang tidak ada di berkas — dibiarkan di posisi sekarang. */
        val leftAloneCount: Int,
        /** Moves editor lama yang gugur karena bangunannya sudah tidak ada di save. */
        val baseDroppedCount: Int,
        /** Target kota hasil impor (v1.38.0): true = Region (doc13 f40), false = Ibu Kota. */
        val region: Boolean = false,
        /**
         * Road moves final untuk ditahan (v1.40.0, hanya
         * berkas v2): fondasi editor digabung langkah
         * berkas yang diterima — kunci indeks segmen.
         */
        val roadMoves: Map<Int, RoadMove> = emptyMap(),
        /** Segmen jalan dari berkas v2 yang berpindah dan diterima. */
        val roadMovedCount: Int = 0,
        /** Segmen jalan berkas v2 yang dilewati + alasannya (indeks/hilang/tipe beda/pintu masuk). */
        val roadSkipped: List<String> = emptyList(),
    )

    /**
     * Baca JSON `simcity-layout` dan turunkan moves-nya
     * terhadap save yang terbuka — TOLERAN (v1.34.0) dan
     * TANPA VALIDASI POSISI (v1.36.0, perintah Kas):
     *
     * - Penolakan total (IllegalStateException) HANYA untuk
     *  integritas berkas: berkas tidak terbaca / format
     *  bukan `simcity-layout` / daftar 'bangunan' tidak
     *  ada / entri tidak lengkap, tata letak save tidak
     *  terurai, dan `player_id` berkas != player save
     *  (berkas milik kota/player lain).
     * - Entitas berkas yang sudah tidak ada di save
     *  dilewati (missingInSave); id yang hash tipenya beda
     *  dilewati (typeMismatch); objek tetap dunia tidak
     *  dipindah (fixedSkipped); bangunan save yang tidak
     *  ada di berkas dibiarkan (leftAloneCount).
     * - SEMUA langkah sisanya DITERAPKAN apa adanya dari
     *  berkas — tidak ada lagi validasi keadaan final
     *  (tabrakan footprint / anchor-jalan / saring serakah
     *  v1.34.0 dihapus atas perintah Kas 2 Des 09:05 WIB,
     *  sesudah saringan itu menolak 48 dari 54 langkah
     *  pemulihan kotanya). User diperingatkan lewat dialog
     *  hasil impor bahwa posisi diterapkan persis isi
     *  berkas tanpa pemeriksaan.
     * - [baseMoves] (moves editor yang sudah tertahan untuk
     *  save yang sama) menjadi fondasi dan ikut diterapkan
     *  tanpa saring; yang bangunannya sudah tidak ada di
     *  save gugur secara struktural dan dihitung di
     *  baseDroppedCount.
     */
    fun importLayoutJson(
        doc: SimCitySave.Doc,
        jsonText: String,
        baseMoves: Map<Long, Pair<Int, Int>>,
        region: Boolean = false,
        baseRoadMoves: Map<Int, RoadMove> = emptyMap(),
    ): LayoutImport {
        val root = try {
            JSONObject(jsonText)
        } catch (e: Exception) {
            throw IllegalStateException("Berkas JSON tata letak tidak terbaca: ${e.message}")
        }
        if (root.optString("format") != "simcity-layout") {
            throw IllegalStateException("Format JSON bukan simcity-layout")
        }
        // Penanda target berkas (v1.38.0) harus cocok
        // dengan target yang diminta pemanggil — berkas
        // region yang diimpor sebagai Ibu Kota (atau
        // sebaliknya) ditolak sebagai ketidaksesuaian
        // integritas. Berkas lama tanpa penanda hanya
        // sah untuk Ibu Kota.
        val fileTarget = root.optString("target")
        if (fileTarget.isNotEmpty() && (fileTarget == "region") != region) {
            throw IllegalStateException(
                "Berkas ini untuk target “$fileTarget” — impor ditolak untuk target ini"
            )
        }
        if (fileTarget.isEmpty() && region) {
            throw IllegalStateException(
                "Berkas lama tanpa penanda target hanya bisa diimpor ke Ibu Kota"
            )
        }
        if (!root.isNull("player_id")) {
            val pid = try {
                root.getLong("player_id")
            } catch (e: Exception) {
                Long.MIN_VALUE
            }
            if (pid != doc.playerId) {
                throw IllegalStateException(
                    "Berkas ini milik kota/player lain (player_id berkas " +
                        "$pid != player save ${doc.playerId}) — impor ditolak"
                )
            }
        }
        val arr = root.optJSONArray("bangunan")
            ?: throw IllegalStateException("JSON tidak punya daftar 'bangunan'")
        val city = parseCity(doc, region)
            ?: throw IllegalStateException("Tata letak kota tidak bisa diurai dari file ini")

        val want = LinkedHashMap<Long, LongArray>()
        val wantName = HashMap<Long, String>()
        for (idx in 0 until arr.length()) {
            val b = arr.optJSONObject(idx)
                ?: throw IllegalStateException("Entri bangunan ke-$idx bukan objek JSON")
            val iid: Long
            val h: Long
            val x: Long
            val y: Long
            try {
                iid = b.getLong("i")
                h = b.getLong("h")
                x = b.getLong("x")
                y = b.getLong("y")
            } catch (e: Exception) {
                throw IllegalStateException(
                    "Entri bangunan ke-$idx tidak lengkap — wajib ada i, h, x, y"
                )
            }
            want[iid] = longArrayOf(h, x, y)
            wantName[iid] = b.optString("t", "hash_$h")
        }

        val missingInSave = ArrayList<Pair<Long, String>>()
        val typeMismatch = ArrayList<Pair<Long, String>>()
        val fixedSkipped = ArrayList<Pair<Long, String>>()
        val candidates = LinkedHashMap<Long, Pair<Int, Int>>()
        var matched = 0
        for ((iid, w) in want) {
            val e = city.byIid[iid]
            if (e == null) {
                missingInSave.add(iid to wantName.getValue(iid))
                continue
            }
            if (w[0] != e.thash) {
                typeMismatch.add(iid to wantName.getValue(iid))
                continue
            }
            matched++
            if (e.x == w[1] && e.y == w[2]) continue
            if (e.isFixed) {
                fixedSkipped.add(iid to e.displayName)
                continue
            }
            candidates[iid] = w[1].toInt() to w[2].toInt()
        }
        val leftAloneCount = city.entities.size - matched - typeMismatch.size

        // Fondasi: moves editor yang sudah tertahan untuk
        // save yang sama, diterapkan apa adanya (v1.36.0 —
        // tanpa saring ulang). Hanya moves yang bangunannya
        // sudah tidak ada di save yang gugur, murni karena
        // tidak bisa diterapkan secara struktural.
        val foundation: Map<Long, Pair<Int, Int>> =
            baseMoves.filterKeys { it in city.byIid }
        val baseDroppedCount = baseMoves.size - foundation.size

        // Semua langkah cocok dari berkas diterima apa
        // adanya — tidak ada validasi posisi (v1.36.0).
        val moves = LinkedHashMap<Long, Pair<Int, Int>>()
        moves.putAll(foundation)
        moves.putAll(candidates)

        // Segmen jalan (format v2, v1.40.0): berkas v1
        // TIDAK menyentuh jalan sama sekali (semantik
        // v1 dipertahankan). Berkas v2 mencocokkan
        // segmen lewat indeks + hash tipe; pintu masuk
        // (Highway1) terkunci; langkah cocok diterapkan
        // apa adanya seperti bangunan (v1.36.0). Fondasi
        // = road moves editor yang sudah tertahan untuk
        // target yang sama (indeks yang sudah tidak sah
        // gugur diam-diam).
        val roadMoves = LinkedHashMap<Int, RoadMove>()
        val roadSkipped = ArrayList<String>()
        var roadMovedCount = 0
        for ((idx, rm) in baseRoadMoves) {
            if (idx in city.roadSegs.indices) roadMoves[idx] = rm
        }
        if (root.optInt("versi", 1) >= 2) {
            val jarr = root.optJSONArray("jalan")
            if (jarr != null) {
                for (k in 0 until jarr.length()) {
                    val o = jarr.optJSONObject(k) ?: continue
                    val si: Int
                    val h: Long
                    val nx1: Long
                    val ny1: Long
                    val nx2: Long
                    val ny2: Long
                    try {
                        si = o.getInt("i")
                        h = o.getLong("h")
                        nx1 = o.getLong("x1")
                        ny1 = o.getLong("y1")
                        nx2 = o.getLong("x2")
                        ny2 = o.getLong("y2")
                    } catch (e: Exception) {
                        roadSkipped.add("entri jalan ke-$k tidak lengkap (wajib i, h, x1, y1, x2, y2)")
                        continue
                    }
                    if (si !in city.roadSegs.indices) {
                        roadSkipped.add("segmen indeks $si: sudah tidak ada di save")
                        continue
                    }
                    if (city.roadExport[si].getOrNull(4) != h) {
                        roadSkipped.add("segmen indeks $si: tipe jalan beda dengan save — dilewati")
                        continue
                    }
                    if (h == HIGHWAY_HASH) {
                        roadSkipped.add("segmen indeks $si: pintu masuk (Highway1) terkunci — tidak dipindah")
                        continue
                    }
                    val cur = city.roadSegs[si]
                    if (cur[0] == nx1 && cur[1] == ny1 && cur[2] == nx2 && cur[3] == ny2) {
                        // Berkas menaruh segmen di posisi
                        // save-nya: langkah editor lama
                        // untuk segmen ini gugur.
                        roadMoves.remove(si)
                        continue
                    }
                    roadMoves[si] = RoadMove(
                        nx1.toInt(), ny1.toInt(), nx2.toInt(), ny2.toInt()
                    )
                    roadMovedCount++
                }
            }
        }
        return LayoutImport(
            moves = moves,
            movedCount = candidates.size,
            missingInSave = missingInSave,
            typeMismatch = typeMismatch,
            fixedSkipped = fixedSkipped,
            leftAloneCount = leftAloneCount,
            baseDroppedCount = baseDroppedCount,
            region = region,
            roadMoves = roadMoves,
            roadMovedCount = roadMovedCount,
            roadSkipped = roadSkipped,
        )
    }
}
