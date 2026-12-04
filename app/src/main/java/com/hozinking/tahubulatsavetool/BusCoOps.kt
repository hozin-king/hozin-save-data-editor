package com.hozinking.tahubulatsavetool

/**
 * Bus Company Manager — AKSI STRUKTURAL atas busco_save.json
 * (tambah bus/cabang, rekrut sopir, pasang trayek, servis,
 * upgrade maksimal, lengkapi semua pool).
 *
 * Semua aksi meniru SEMANTIK GAME ASLI:
 *
 *  - BuyNew: uid = nextUid++ (satu penghitung bersama bus+staf),
 *  condition 100.0, km 0, bookValue = purchasePrice = harga
 *  katalog, plat dari rumus Plate(uid), slot bebas terkecil,
 *  lalu Post('capex', harga, -harga, 'buy:<uid>').
 *  - OpenBranch: Post('capex', biaya, -biaya, 'branch:<id>:0'),
 *  BranchState{level 0, openDay = Day}, reputasi +0.05 (maks 5).
 *  UpgradeBranch/Garage: pola Post yang sama ('branch:<id>:<lvl>'
 *  / 'garage:<lvl>') dengan biaya dari tabel data game.
 *  - Hire sopir: gaji dari tabel driverSalary[skill-1], biaya
 *  rekrut ceil(gaji/4) lewat Post('salary', fee, -fee,
 *  'hire:<uid>'), rating = 3.4 + 0.3*skill (float32).
 *  - AssignDriver: tautan dua arah bus.driverUid <-> staf.busUid,
 *  tautan lama kedua sisi dilepas dulu (semantik game persis).
 *  - SetSchedule: rute hanya dari kota pool bus itu; harga tiket
 *  = BaseTicket (ticketEco x pengali kelas, dibulatkan ke
 *  5.000 terdekat half-to-even); autoDaily = true.
 *  - Post: cash += delta, buku harian hari ini bertambah di
 *  kategori yang sama + cashEnd diperbarui, Txn ditambah dengan
 *  id nextTxn++; ledger dipangkas ke 4.000 entri tertua masuk
 *  ledgerTrimmedCash.
 *
 * Aturan trayek ANTI-NABRAK (perintah user): dalam satu pool,
 * fase 1 tiap bus mengisi rute yang belum dipakai bus lain;
 * hanya bila semua rute sudah terisi 1 bus, bus sisa boleh
 * menempati rute yang sudah ada (fase limpahan, urutan data).
 *
 * Penyuntingan memakai MODEL SEGMENT bedah yang sama seperti
 * referensi: dokumen dipecah sekali menjadi segmen nilai
 * top-level; skalar = token mentah, array = daftar teks elemen
 * mentah. Elemen yang tidak disentuh tetap byte-identik dan
 * rakitan ulang tanpa edit round-trip byte-identik
 * save asli (gerbang push79). Aksi yang gagal syarat (pool
 * penuh / cash kurang / struktur tak dikenal) mengembalikan
 * null — TIDAK menebak (fail-closed).
 */
object BusCoOps {

    // ---------------- tabel data (dari BusCoData) ----------------

    data class Model(val id: String, val name: String, val cls: Int, val seats: Int, val priceNew: Long)
    data class City(val id: String, val name: String, val plate: String)
    data class Route(val id: String, val to: String, val eco: Long)

    val MODELS: List<Model> = BusCoData.MODELS.map { line ->
        val p = line.split('|')
        Model(p[0], p[1], p[2].toInt(), p[3].toInt(), p[4].toLong())
    }
    val MODEL_BY_ID: Map<String, Model> = MODELS.associateBy { it.id }
    val CITIES: List<City> = BusCoData.CITIES.map { line ->
        val p = line.split('|')
        City(p[0], p[1], p[2])
    }
    val CITY_BY_ID: Map<String, City> = CITIES.associateBy { it.id }
    val ROUTES_BY_CITY: Map<String, List<Route>> = run {
        val m = LinkedHashMap<String, MutableList<Route>>()
        for (line in BusCoData.ROUTES) {
            val p = line.split('|')
            m.getOrPut(p[0]) { ArrayList() }.add(Route(p[1], p[2], p[3].toLong()))
        }
        m
    }

    private val CLASS_TICKET_MUL = floatArrayOf(0.7f, 0.85f, 1.0f, 1.15f, 1.45f, 1.3f)
    private val GARAGE_CAPACITY = intArrayOf(6, 10, 15, 20, 40, 80)
    private val GARAGE_COST = longArrayOf(0L, 1500000000L, 4000000000L, 9000000000L, 14000000000L, 32000000000L)
    private val BRANCH_CAPACITY = intArrayOf(10, 20, 40)
    private val BRANCH_AREA = longArrayOf(1500L, 3000L, 6000L)
    private val BRANCH_BUILD = longArrayOf(800000000L, 1200000000L, 2500000000L)
    private val LAND_PER_M2 = longArrayOf(3500000L, 2200000L, 1300000L)
    private val TIER1 = setOf("jkt", "bdg", "sby", "smg", "ygy", "dps", "bgr", "srg")
    private val TIER2 = setOf("mlg", "slo", "crb", "kds", "tgl", "pwt", "mad", "kdr", "tsk")
    private val DRIVER_SALARY = longArrayOf(3800000L, 4300000L, 4900000L, 5600000L, 6500000L)
    private val FIRST_NAMES = listOf("Gilang", "Imam", "Eko", "Fajar", "Sari", "Bayu", "Rizal", "Yudi", "Hendra", "Dewi")
    private val LAST_NAMES = listOf("Hidayat", "Firmansyah", "Wibowo", "Nugroho", "Gunawan", "Saputra", "Prasetyo")
    private const val LEDGER_KEEP = 4000
    private const val REP_BRANCH_BONUS = 0.05f
    private const val REP_MAX = 5.0f

    /** Model termahal/terbaik menurut data katalog (Bus 10 Double Decker). */
    const val BEST_MODEL_ID = "jb5dd"

    class Result(val text: String, val summary: String)

    /** Ringkasan dokumen untuk dialog pemilih di UI. */
    class Summary(
        val cash: Long,
        val garageLevel: Int,
        val homeBase: String,
        val branchIds: List<String>,
        val busCountByPool: Map<String, Int>,
        val capacityByPool: Map<String, Int>
    )

    private class FailE : Exception()

    private fun fail(): Nothing = throw FailE()

    // ---------------- mesin span (port dari BusCoSave/referensi) ----------------

    private fun scanValueEnd(text: String, start: Int): Int {
        val n = text.length
        if (start >= n) return -1
        val c = text[start]
        if (c == '"') {
            var j = start + 1
            while (j < n) {
                if (text[j] == '\\') {
                    j += 2
                    continue
                }
                if (text[j] == '"') return j + 1
                j++
            }
            return -1
        }
        if (c == '{' || c == '[') {
            var depth = 0
            var inStr = false
            var esc = false
            var i = start
            while (i < n) {
                val ch = text[i]
                if (inStr) {
                    if (esc) esc = false
                    else if (ch == '\\') esc = true
                    else if (ch == '"') inStr = false
                } else if (ch == '"') inStr = true
                else if (ch == '{' || ch == '[') depth++
                else if (ch == '}' || ch == ']') {
                    depth--
                    if (depth == 0) return i + 1
                }
                i++
            }
            return -1
        }
        var j = start
        while (j < n && text[j] !in ",}] \t\r\n") j++
        return j
    }

    private fun unescapeToken(tok: String): String? {
        if (tok.length < 2 || tok[0] != '"' || tok[tok.length - 1] != '"') return null
        val sb = StringBuilder()
        var i = 1
        val end = tok.length - 1
        while (i < end) {
            val c = tok[i]
            if (c == '\\') {
                if (i + 1 >= end) return null
                when (tok[i + 1]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (i + 5 >= end) return null
                        val v = tok.substring(i + 2, i + 6).toIntOrNull(16) ?: return null
                        sb.append(v.toChar())
                        i += 4
                    }
                    else -> return null
                }
                i += 2
                continue
            }
            sb.append(c)
            i++
        }
        return sb.toString()
    }

    /** Span [start, end) nilai field [key] pada objek ber-field kedalaman 1. */
    private fun valueSpan(text: String, key: String): IntArray? {
        var depth = 0
        var inStr = false
        var esc = false
        var i = 0
        val n = text.length
        while (i < n) {
            val c = text[i]
            if (inStr) {
                if (esc) esc = false
                else if (c == '\\') esc = true
                else if (c == '"') inStr = false
                i++
                continue
            }
            if (c == '"') {
                var j = i + 1
                val sb = StringBuilder()
                var closed = false
                while (j < n) {
                    val cj = text[j]
                    if (cj == '\\' && j + 1 < n) {
                        sb.append(cj)
                        sb.append(text[j + 1])
                        j += 2
                        continue
                    }
                    if (cj == '"') {
                        closed = true
                        break
                    }
                    sb.append(cj)
                    j++
                }
                if (!closed) return null
                var k = j + 1
                while (k < n && text[k].isWhitespace()) k++
                if (depth == 1 && k < n && text[k] == ':') {
                    val name = unescapeToken("\"" + sb.toString() + "\"")
                    if (name == key) {
                        var v = k + 1
                        while (v < n && text[v].isWhitespace()) v++
                        val vend = scanValueEnd(text, v)
                        if (vend < 0) return null
                        return intArrayOf(v, vend)
                    }
                }
                i = j + 1
                continue
            }
            if (c == '{' || c == '[') depth++
            else if (c == '}' || c == ']') depth--
            i++
        }
        return null
    }

    private fun setToken(text: String, key: String, newTok: String): String? {
        val sp = valueSpan(text, key) ?: return null
        return text.substring(0, sp[0]) + newTok + text.substring(sp[1])
    }

    private fun tokenOf(text: String, key: String): String? {
        val sp = valueSpan(text, key) ?: return null
        return text.substring(sp[0], sp[1])
    }

    private class SplitTop(
        val order: List<String>,
        val headers: List<String>,
        val values: List<String>,
        val tail: String
    )

    private fun splitTop(text: String): SplitTop? {
        val order = ArrayList<String>()
        val headers = ArrayList<String>()
        val values = ArrayList<String>()
        var depth = 0
        var inStr = false
        var esc = false
        var i = 0
        val n = text.length
        var segStart = 0
        while (i < n) {
            val c = text[i]
            if (inStr) {
                if (esc) esc = false
                else if (c == '\\') esc = true
                else if (c == '"') inStr = false
                i++
                continue
            }
            if (c == '"') {
                var j = i + 1
                val sb = StringBuilder()
                var closed = false
                while (j < n) {
                    val cj = text[j]
                    if (cj == '\\' && j + 1 < n) {
                        sb.append(cj)
                        sb.append(text[j + 1])
                        j += 2
                        continue
                    }
                    if (cj == '"') {
                        closed = true
                        break
                    }
                    sb.append(cj)
                    j++
                }
                if (!closed) return null
                var k = j + 1
                while (k < n && text[k].isWhitespace()) k++
                if (depth == 1 && k < n && text[k] == ':') {
                    val name = unescapeToken("\"" + sb.toString() + "\"") ?: return null
                    var v = k + 1
                    while (v < n && text[v].isWhitespace()) v++
                    val vend = scanValueEnd(text, v)
                    if (vend < 0) return null
                    order.add(name)
                    headers.add(text.substring(segStart, v))
                    values.add(text.substring(v, vend))
                    segStart = vend
                    i = vend
                    continue
                }
                i = j + 1
                continue
            }
            if (c == '{' || c == '[') depth++
            else if (c == '}' || c == ']') depth--
            i++
        }
        return SplitTop(order, headers, values, text.substring(segStart))
    }

    private fun splitArray(arrText: String): MutableList<String>? {
        if (!arrText.startsWith("[") || !arrText.endsWith("]")) return null
        val elems = ArrayList<String>()
        var i = 1
        val n = arrText.length
        while (i < n - 1) {
            while (i < n - 1 && (arrText[i].isWhitespace() || arrText[i] == ',')) i++
            if (i >= n - 1) break
            val e = scanValueEnd(arrText, i)
            if (e < 0 || e > n) return null
            elems.add(arrText.substring(i, e))
            i = e
        }
        return elems
    }

    private fun jsonEscape(s: String): String {
        val sb = StringBuilder()
        sb.append('"')
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c < ' ') sb.append("\\u%04x".format(c.code)) else sb.append(c)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    // ---------------- model semantik ----------------

    private class BusS(
        var uid: Int, var model: String, var pool: String, var slot: Int,
        var driverUid: Int, var routeId: String, var condition: Float
    )

    private class StaffS(var uid: Int, var role: Int, var busUid: Int)

    private class BranchS(var id: String, var level: Int)

    private class BookS(var day: Int, var capex: Long, var salary: Long, var cashEnd: Long)

    private class TxnS(var id: Int, var cash: Long)

    private class Doc(
        val order: List<String>,
        val headers: List<String>,
        val tail: String,
        val tokens: HashMap<String, String>,
        val arrays: HashMap<String, MutableList<String>>,
        var cash: Long,
        var minute: Double,
        var reputation: Float,
        var garageLevel: Int,
        var nextUid: Int,
        var nextTxn: Int,
        var ledgerTrimmedCash: Long,
        var homeBase: String,
        val minuteToken: String,
        val buses: MutableList<BusS>,
        val staff: MutableList<StaffS>,
        val branches: MutableList<BranchS>,
        val books: MutableList<BookS>,
        val ledger: MutableList<TxnS>
    ) {
        val staffIdx = HashMap<Int, Int>()
        val busIdx = HashMap<Int, Int>()

        init {
            staff.forEachIndexed { i, s -> staffIdx[s.uid] = i }
            buses.forEachIndexed { i, b -> busIdx[b.uid] = i }
        }

        fun buildText(): String {
            val sb = StringBuilder()
            for (i in order.indices) {
                sb.append(headers[i])
                val k = order[i]
                val arr = arrays[k]
                if (arr != null) {
                    sb.append('[')
                    sb.append(arr.joinToString(","))
                    sb.append(']')
                } else {
                    sb.append(tokens[k])
                }
            }
            sb.append(tail)
            return sb.toString()
        }

        fun day(): Int = Math.floor((minute + 360.0) / 1440.0).toInt()

        /** Tahun kalender dari Epoch 2027-01-01 + Day hari (aritmetika sipil, tanpa java.time). */
        fun yearNow(): Int = civilYear(day())

        fun branch(id: String): BranchS? = branches.firstOrNull { it.id == id }

        fun poolOf(bus: BusS): String =
            if (bus.pool.isNotEmpty() && branch(bus.pool) != null) bus.pool else ""

        fun poolCityId(pool: String): String = if (pool.isEmpty()) homeBase else pool

        fun capacityOf(pool: String): Int =
            if (pool.isEmpty()) GARAGE_CAPACITY[garageLevel]
            else BRANCH_CAPACITY[branch(pool)!!.level]

        fun busesIn(pool: String): List<BusS> = buses.filter { poolOf(it) == pool }

        fun freeSlot(pool: String): Int {
            val used = HashSet<Int>()
            for (b in busesIn(pool)) used.add(b.slot)
            var s = 0
            while (used.contains(s)) s++
            return s
        }

        fun plateFor(uid: Int): String {
            val prefix = CITY_BY_ID[homeBase]?.plate ?: fail()
            val num = 7000 + (37 * uid) % 2000
            val c1 = 'A' + (uid % 26)
            val c2 = 'B' + ((7 * uid) % 24)
            return "$prefix $num $c1$c2"
        }

        // primitif teks (model dijaga selaras di situs panggil)
        fun setTop(key: String, tok: String) {
            if (!tokens.containsKey(key)) fail()
            tokens[key] = tok
        }

        fun setElem(arr: String, idx: Int, field: String, tok: String) {
            val list = arrays[arr] ?: fail()
            val ne = setToken(list[idx], field, tok) ?: fail()
            list[idx] = ne
        }

        fun appendElem(arr: String, elemText: String) {
            val list = arrays[arr] ?: fail()
            list.add(elemText)
        }

        fun removeFirstElem(arr: String) {
            val list = arrays[arr] ?: fail()
            list.removeAt(0)
        }

        /** Post game (varian tanpa kunci, dipakai beli/rekrut/cabang/garasi). */
        fun post(cat: String, amount: Long, delta: Long, src: String) {
            val today = day()
            var bookIdx = books.indexOfFirst { it.day == today }
            if (bookIdx < 0) {
                appendElem("books", bookText(today, cash))
                books.add(BookS(today, 0L, 0L, cash))
                bookIdx = books.size - 1
            }
            val newCash = cash + delta
            cash = newCash
            setTop("cash", newCash.toString())
            if (cat == "capex" || cat == "salary") {
                val b = books[bookIdx]
                if (cat == "capex") {
                    b.capex += amount
                    setElem("books", bookIdx, "capex", b.capex.toString())
                } else {
                    b.salary += amount
                    setElem("books", bookIdx, "salary", b.salary.toString())
                }
            }
            books[bookIdx].cashEnd = newCash
            setElem("books", bookIdx, "cashEnd", newCash.toString())
            val tid = nextTxn
            nextTxn = tid + 1
            setTop("nextTxn", nextTxn.toString())
            appendElem("ledger", txnText(tid, today, minuteToken, cat, amount, delta, src))
            ledger.add(TxnS(tid, delta))
            while (ledger.size > LEDGER_KEEP) {
                val removed = ledger.removeAt(0)
                removeFirstElem("ledger")
                ledgerTrimmedCash += removed.cash
                setTop("ledgerTrimmedCash", ledgerTrimmedCash.toString())
            }
        }
    }

    // ---------------- pembangun teks elemen (urutan kunci = save game) ----------------

    private fun busText(b: BusS, plate: String, year: Int, price: Long): String {
        val f = ArrayList<String>()
        f.add("\"uid\":" + b.uid)
        f.add("\"model\":" + jsonEscape(b.model))
        f.add("\"plate\":" + jsonEscape(plate))
        f.add("\"year\":" + year)
        f.add("\"pool\":" + jsonEscape(b.pool))
        f.add("\"nick\":\"\"")
        f.add("\"nickFont\":\"\"")
        f.add("\"nickColor\":\"\"")
        f.add("\"condition\":100.0")
        f.add("\"km\":0.0")
        f.add("\"bookValue\":" + price)
        f.add("\"purchasePrice\":" + price)
        f.add("\"status\":0")
        f.add("\"driverUid\":-1")
        f.add("\"slot\":" + b.slot)
        f.add("\"routeId\":\"\"")
        f.add("\"ticketPrice\":0")
        f.add("\"departHour\":7")
        f.add("\"autoDaily\":true")
        f.add("\"tripStart\":0.0")
        f.add("\"tripEnd\":0.0")
        f.add("\"tripLeg\":0")
        f.add("\"paxOut\":0")
        f.add("\"paxBack\":0")
        f.add("\"tripRevenue\":0")
        f.add("\"tripCost\":0")
        f.add("\"lastDepartDay\":-1")
        f.add("\"lastSlot\":-1")
        f.add("\"readyAt\":0.0")
        f.add("\"tripsDay\":-1")
        f.add("\"tripsToday\":0")
        f.add("\"serviceUntil\":0.0")
        f.add("\"lastTripProfit\":0")
        f.add("\"lastTripDay\":-1")
        f.add("\"cashbackDone\":false")
        f.add("\"brokeOnTrip\":false")
        f.add("\"livery\":-2")
        f.add("\"charterTitle\":\"\"")
        f.add("\"charterPrice\":0")
        f.add("\"charterKm\":0.0")
        f.add("\"charterDays\":0")
        return f.joinToString(",", "{", "}")
    }

    private fun staffText(uid: Int, name: String, role: Int, skill: Int, salary: Long, rating: Float): String =
        "{\"uid\":" + uid + ",\"name\":" + jsonEscape(name) + ",\"role\":" + role +
            ",\"skill\":" + skill + ",\"salary\":" + salary + ",\"fatigue\":0.0,\"trips\":0,\"rating\":" +
            rating.toString() + ",\"busUid\":-1}"

    private fun branchText(id: String, level: Int, openDay: Int): String =
        "{\"id\":" + jsonEscape(id) + ",\"level\":" + level + ",\"openDay\":" + openDay + "}"

    private fun txnText(id: Int, day: Int, minuteTok: String, cat: String, amount: Long, delta: Long, src: String): String =
        "{\"id\":" + id + ",\"day\":" + day + ",\"minute\":" + minuteTok + ",\"cat\":" + jsonEscape(cat) +
            ",\"amount\":" + amount + ",\"cash\":" + delta + ",\"src\":" + jsonEscape(src) + "}"

    private val BOOK_KEYS = listOf(
        "day", "ticket", "charter", "other", "fuel", "toll", "salary", "crew",
        "maintenance", "tax", "office", "interest", "emergency", "depreciation",
        "capex", "assetSale", "loanIn", "loanPrincipal", "pax", "trips",
        "subsidy", "adIncome", "paxWanted", "paxLost", "seats", "cashStart", "cashEnd"
    )

    private fun bookText(day: Int, cash: Long): String {
        val parts = ArrayList<String>()
        for (k in BOOK_KEYS) {
            val v = when (k) {
                "day" -> day.toLong()
                "cashStart", "cashEnd" -> cash
                else -> 0L
            }
            parts.add("\"" + k + "\":" + v)
        }
        return parts.joinToString(",", "{", "}")
    }

    // ---------------- rumus game ----------------

    fun branchCost(cityId: String, level: Int): Long {
        val tier = when {
            TIER1.contains(cityId) -> 0
            TIER2.contains(cityId) -> 1
            else -> 2
        }
        val prevArea = if (level > 0) BRANCH_AREA[level - 1] else 0L
        return (BRANCH_AREA[level] - prevArea) * LAND_PER_M2[tier] + BRANCH_BUILD[level]
    }

    fun baseTicket(eco: Long, cls: Int): Long {
        val mul = CLASS_TICKET_MUL[cls.coerceIn(0, CLASS_TICKET_MUL.size - 1)]
        val x = eco.toFloat() * mul
        val q = x / 5000f
        return Math.rint(q.toDouble()).toLong() * 5000L
    }

    fun driverRating(skill: Int): Float = 3.4f + 0.3f * skill

    /** Tahun kalender untuk indeks hari sejak Epoch 2027-01-01 (Hinnant civil-from-days). */
    fun civilYear(dayIndex: Int): Int {
        val z = dayIndex.toLong() + 20819L + 719468L // + hari 1970-01-01 -> 2027-01-01
        val era = Math.floorDiv(z, 146097L)
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        var y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val m = if (mp < 10) mp + 3 else mp - 9
        if (m <= 2) y += 1
        return y.toInt()
    }

    private fun driverName(uid: Int): String =
        FIRST_NAMES[(uid * 7 + 3) % FIRST_NAMES.size] + " " + LAST_NAMES[(uid * 11 + 4) % LAST_NAMES.size]

    // ---------------- parse dokumen ----------------

    private fun tokLong(elem: String, key: String): Long =
        tokenOf(elem, key)?.toLongOrNull() ?: fail()

    private fun tokInt(elem: String, key: String): Int =
        tokenOf(elem, key)?.toIntOrNull() ?: fail()

    private fun tokFloat(elem: String, key: String): Float =
        tokenOf(elem, key)?.toFloatOrNull() ?: fail()

    private fun tokStr(elem: String, key: String): String =
        tokenOf(elem, key)?.let { unescapeToken(it) } ?: fail()

    private fun parseDoc(text: String): Doc {
        val split = splitTop(text) ?: fail()
        val tokens = HashMap<String, String>()
        val arrays = HashMap<String, MutableList<String>>()
        for (i in split.order.indices) {
            val k = split.order[i]
            val v = split.values[i]
            if (v.startsWith("[")) {
                arrays[k] = splitArray(v) ?: fail()
            } else {
                tokens[k] = v
            }
        }
        if (tokens["version"] != "4") fail()
        val buses = ArrayList<BusS>()
        for (e in arrays["buses"] ?: fail()) {
            buses.add(
                BusS(
                    tokInt(e, "uid"), tokStr(e, "model"), tokStr(e, "pool"),
                    tokInt(e, "slot"), tokInt(e, "driverUid"), tokStr(e, "routeId"),
                    tokFloat(e, "condition")
                )
            )
        }
        val staff = ArrayList<StaffS>()
        for (e in arrays["staff"] ?: fail()) {
            staff.add(StaffS(tokInt(e, "uid"), tokInt(e, "role"), tokInt(e, "busUid")))
        }
        val branches = ArrayList<BranchS>()
        for (e in arrays["branches"] ?: fail()) {
            branches.add(BranchS(tokStr(e, "id"), tokInt(e, "level")))
        }
        val books = ArrayList<BookS>()
        for (e in arrays["books"] ?: fail()) {
            books.add(BookS(tokInt(e, "day"), tokLong(e, "capex"), tokLong(e, "salary"), tokLong(e, "cashEnd")))
        }
        val ledger = ArrayList<TxnS>()
        for (e in arrays["ledger"] ?: fail()) {
            ledger.add(TxnS(tokInt(e, "id"), tokLong(e, "cash")))
        }
        return Doc(
            split.order, split.headers, split.tail, tokens, arrays,
            tokens["cash"]?.toLongOrNull() ?: fail(),
            tokens["minute"]?.toDoubleOrNull() ?: fail(),
            tokens["reputation"]?.toFloatOrNull() ?: fail(),
            tokens["garageLevel"]?.toIntOrNull() ?: fail(),
            tokens["nextUid"]?.toIntOrNull() ?: fail(),
            tokens["nextTxn"]?.toIntOrNull() ?: fail(),
            tokens["ledgerTrimmedCash"]?.toLongOrNull() ?: fail(),
            tokens["homeBase"]?.let { unescapeToken(it) } ?: fail(),
            tokens["minute"] ?: fail(),
            buses, staff, branches, books, ledger
        )
    }

    /** Ringkasan untuk dialog UI; null bila dokumen tidak valid. */
    fun summarize(text: String): Summary? {
        return try {
            val doc = parseDoc(text)
            val counts = LinkedHashMap<String, Int>()
            val caps = LinkedHashMap<String, Int>()
            val pools = ArrayList<String>()
            pools.add("")
            for (b in doc.branches) pools.add(b.id)
            for (p in pools) {
                counts[p] = doc.busesIn(p).size
                caps[p] = doc.capacityOf(p)
            }
            Summary(
                doc.cash, doc.garageLevel, doc.homeBase,
                doc.branches.map { it.id }, counts, caps
            )
        } catch (e: FailE) {
            null
        }
    }

    // ---------------- aksi (semantik game; FailE = ditolak) ----------------

    private fun setBusDriver(doc: Doc, busIdx: Int, v: Int) {
        doc.setElem("buses", busIdx, "driverUid", v.toString())
        doc.buses[busIdx].driverUid = v
    }

    private fun setStaffBus(doc: Doc, staffIdx: Int, v: Int) {
        doc.setElem("staff", staffIdx, "busUid", v.toString())
        doc.staff[staffIdx].busUid = v
    }

    private fun actAddBus(doc: Doc, modelId: String, pool: String): String {
        val m = MODEL_BY_ID[modelId] ?: fail()
        if (pool.isNotEmpty() && doc.branch(pool) == null) fail()
        if (doc.busesIn(pool).size >= doc.capacityOf(pool)) fail()
        val price = m.priceNew
        if (doc.cash < price) fail()
        val uid = doc.nextUid
        doc.nextUid = uid + 1
        doc.setTop("nextUid", doc.nextUid.toString())
        val slot = doc.freeSlot(pool)
        val bus = BusS(uid, modelId, pool, slot, -1, "", 100.0f)
        doc.appendElem("buses", busText(bus, doc.plateFor(uid), doc.yearNow(), price))
        doc.buses.add(bus)
        doc.busIdx[uid] = doc.buses.size - 1
        doc.post("capex", price, -price, "buy:$uid")
        val poolLabel = if (pool.isEmpty()) "Pool Utama" else "Pool " + (CITY_BY_ID[pool]?.name ?: pool)
        return "Bus baru #$uid (${m.name}) ditambah ke $poolLabel — Rp $price"
    }

    private fun actOpenBranch(doc: Doc, cityId: String): String {
        if (!CITY_BY_ID.containsKey(cityId)) fail()
        if (cityId == doc.homeBase) fail()
        if (doc.branch(cityId) != null) fail()
        val cost = branchCost(cityId, 0)
        if (doc.cash < cost) fail()
        doc.post("capex", cost, -cost, "branch:$cityId:0")
        doc.appendElem("branches", branchText(cityId, 0, doc.day()))
        doc.branches.add(BranchS(cityId, 0))
        val rep = minOf(REP_MAX, doc.reputation + REP_BRANCH_BONUS)
        doc.reputation = rep
        doc.setTop("reputation", rep.toString())
        return "Cabang ${CITY_BY_ID[cityId]?.name ?: cityId} dibuka — Rp $cost"
    }

    private fun actUpgradeBranch(doc: Doc, cityId: String) {
        val br = doc.branch(cityId) ?: fail()
        if (br.level >= 2) fail()
        val target = br.level + 1
        val cost = branchCost(cityId, target)
        if (doc.cash < cost) fail()
        doc.post("capex", cost, -cost, "branch:$cityId:$target")
        val idx = doc.branches.indexOfFirst { it.id == cityId }
        doc.setElem("branches", idx, "level", target.toString())
        br.level = target
    }

    private fun actUpgradeGarage(doc: Doc) {
        val lvl = doc.garageLevel
        if (lvl >= 5) fail()
        val cost = GARAGE_COST[lvl + 1]
        if (doc.cash < cost) fail()
        doc.post("capex", cost, -cost, "garage:${lvl + 1}")
        doc.garageLevel = lvl + 1
        doc.setTop("garageLevel", doc.garageLevel.toString())
    }

    private fun actHireDriver(doc: Doc, skill: Int): Int {
        if (skill < 1 || skill > 5) fail()
        val salary = DRIVER_SALARY[skill - 1]
        val fee = (salary + 3) / 4 // ceil(gaji/4) — (salary + 3) >> 2 di game
        if (doc.cash < fee) fail()
        val uid = doc.nextUid
        doc.nextUid = uid + 1
        doc.setTop("nextUid", doc.nextUid.toString())
        val rating = driverRating(skill)
        doc.appendElem("staff", staffText(uid, driverName(uid), 0, skill, salary, rating))
        doc.staff.add(StaffS(uid, 0, -1))
        doc.staffIdx[uid] = doc.staff.size - 1
        doc.post("salary", fee, -fee, "hire:$uid")
        return uid
    }

    private fun actAssignDriver(doc: Doc, busUid: Int, driverUid: Int) {
        val bi = doc.busIdx[busUid] ?: fail()
        val si = doc.staffIdx[driverUid] ?: fail()
        val drv = doc.staff[si]
        if (drv.role != 0) fail()
        val bus = doc.buses[bi]
        if (drv.busUid >= 0) {
            val obi = doc.busIdx[drv.busUid]
            if (obi != null) setBusDriver(doc, obi, -1)
        }
        if (bus.driverUid >= 0) {
            val osi = doc.staffIdx[bus.driverUid]
            if (osi != null) setStaffBus(doc, osi, -1)
        }
        setBusDriver(doc, bi, driverUid)
        setStaffBus(doc, si, busUid)
    }

    private fun actSetRoute(doc: Doc, busUid: Int, route: Route) {
        val bi = doc.busIdx[busUid] ?: fail()
        val bus = doc.buses[bi]
        val m = MODEL_BY_ID[bus.model] ?: fail()
        val price = baseTicket(route.eco, m.cls)
        doc.setElem("buses", bi, "routeId", jsonEscape(route.id))
        bus.routeId = route.id
        doc.setElem("buses", bi, "ticketPrice", price.toString())
        doc.setElem("buses", bi, "autoDaily", "true")
    }

    private fun actServiceAll(doc: Doc): String {
        var n = 0
        for (i in doc.buses.indices) {
            val b = doc.buses[i]
            if (b.condition != 100.0f) {
                doc.setElem("buses", i, "condition", "100.0")
                b.condition = 100.0f
                n++
            }
        }
        return "$n bus diservis — semua kondisi kembali 100%"
    }

    private fun validDriverOf(doc: Doc, bus: BusS): StaffS? {
        if (bus.driverUid < 0) return null
        val si = doc.staffIdx[bus.driverUid] ?: return null
        val s = doc.staff[si]
        return if (s.role == 0 && s.busUid == bus.uid) s else null
    }

    private class PoolSummary(
        var hired: Int = 0, var assigned: Int = 0,
        var routesUnique: Int = 0, var routesOverflow: Int = 0, var added: Int = 0
    )

    /** Sopir + trayek untuk satu pool — aturan dua fase anti-nabrak. */
    private fun autoSetPool(doc: Doc, pool: String): PoolSummary {
        val sum = PoolSummary()
        val buses = doc.busesIn(pool).sortedBy { it.uid }
        // sopir bebas, dihitung sekali: peran sopir & tidak terikat valid ke bus mana pun
        val free = ArrayDeque<StaffS>()
        for (s in doc.staff.sortedBy { it.uid }) {
            if (s.role != 0) continue
            if (s.busUid >= 0) {
                val bi = doc.busIdx[s.busUid]
                if (bi != null && doc.buses[bi].driverUid == s.uid) continue
            }
            free.addLast(s)
        }
        for (bus in buses) {
            if (validDriverOf(doc, bus) != null) continue
            val drv: StaffS
            if (free.isNotEmpty()) {
                drv = free.removeFirst()
            } else {
                val uid = try {
                    actHireDriver(doc, 5)
                } catch (e: FailE) {
                    break
                }
                sum.hired++
                drv = doc.staff[doc.staffIdx[uid]!!]
            }
            actAssignDriver(doc, bus.uid, drv.uid)
            sum.assigned++
        }
        // trayek: fase 1 unik, fase 2 limpahan (hanya bila rute habis)
        val routes = ROUTES_BY_CITY[doc.poolCityId(pool)] ?: emptyList()
        val poolBuses = doc.busesIn(pool).sortedBy { it.uid }
        val occupied = HashSet<String>()
        for (b in poolBuses) if (b.routeId.isNotEmpty()) occupied.add(b.routeId)
        val needing = poolBuses.filter { it.routeId.isEmpty() }
        val freeRoutes = routes.filter { !occupied.contains(it.id) }
        var ui = 0
        while (ui < needing.size && ui < freeRoutes.size) {
            actSetRoute(doc, needing[ui].uid, freeRoutes[ui])
            ui++
        }
        sum.routesUnique = ui
        if (routes.isNotEmpty()) {
            var i = 0
            while (ui + i < needing.size) {
                actSetRoute(doc, needing[ui + i].uid, routes[i % routes.size])
                i++
            }
            sum.routesOverflow = i
        }
        return sum
    }

    private fun actAutoSetAll(doc: Doc, fillModel: String?): String {
        val pools = ArrayList<String>()
        pools.add("")
        for (b in doc.branches) pools.add(b.id)
        var added = 0
        var hired = 0
        var assigned = 0
        var unique = 0
        var overflow = 0
        for (pool in pools) {
            if (fillModel != null) {
                val cap = doc.capacityOf(pool)
                while (doc.busesIn(pool).size < cap) {
                    try {
                        actAddBus(doc, fillModel, pool)
                        added++
                    } catch (e: FailE) {
                        break
                    }
                }
            }
            val s = autoSetPool(doc, pool)
            hired += s.hired
            assigned += s.assigned
            unique += s.routesUnique
            overflow += s.routesOverflow
        }
        val parts = ArrayList<String>()
        if (fillModel != null) parts.add("$added bus ditambah")
        if (hired > 0) parts.add("$hired sopir direkrut")
        if (assigned > 0) parts.add("$assigned sopir dipasang")
        if (unique > 0) parts.add("$unique trayek unik dipasang")
        if (overflow > 0) parts.add("$overflow trayek limpahan")
        if (parts.isEmpty()) parts.add("semua bus sudah lengkap")
        return "Auto-set selesai: " + parts.joinToString(", ")
    }

    private fun actUpgradeAll(doc: Doc): String {
        var total = 0L
        for (lvl in doc.garageLevel + 1..5) total += GARAGE_COST[lvl]
        for (br in doc.branches) {
            for (lvl in br.level + 1..2) total += branchCost(br.id, lvl)
        }
        if (doc.cash < total) fail()
        while (doc.garageLevel < 5) actUpgradeGarage(doc)
        for (br in ArrayList(doc.branches)) {
            while (doc.branch(br.id)!!.level < 2) actUpgradeBranch(doc, br.id)
        }
        return if (total == 0L) "Semua upgrade sudah maksimal"
        else "Semua upgrade maksimal — total Rp $total"
    }

    /**
     * Jalankan satu aksi atas teks dokumen.
     * action: add_bus (model, pool) / open_branch (city) /
     * upgrade_all / service_all / auto_set_all (model = model
     * pengisi, boleh null) / hire_driver.
     * Null = aksi ditolak (fail-closed); UI menampilkan pesan.
     */
    fun apply(
        text: String,
        action: String,
        model: String? = null,
        pool: String? = null,
        city: String? = null
    ): Result? {
        return try {
            val doc = parseDoc(text)
            val summary = when (action) {
                "add_bus" -> actAddBus(doc, model ?: fail(), pool ?: "")
                "open_branch" -> actOpenBranch(doc, city ?: fail())
                "upgrade_all" -> actUpgradeAll(doc)
                "service_all" -> actServiceAll(doc)
                "auto_set_all" -> actAutoSetAll(doc, model)
                "hire_driver" -> {
                    val uid = actHireDriver(doc, 5)
                    "Sopir baru #$uid direkrut (skill 5)"
                }
                else -> fail()
            }
            val out = doc.buildText()
            parseDoc(out) // verifikasi diri: hasil harus parse ketat lagi
            Result(out, summary)
        } catch (e: FailE) {
            null
        }
    }
}
