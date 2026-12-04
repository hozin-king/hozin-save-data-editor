package com.hozinking.tahubulatsavetool


/**
 * Save Homescapes (com.playrix.homescapes) — v1.31.0
 * (penyajian entri berlabel + dipin di atas: v1.31.1).
 *
 * Save utama game ini adalah SATU file SaveGame.db di
 * folder data paket (/data/user/0/com.playrix.homescapes/)
 * ditemani dua snapshot bergulir SaveGame.db.bak dan
 * SaveGame.db.buf. Formatnya lengkap:
 *
 *  plaintext = JSON DataStore (serialisasi kompak)
 *  + satu byte NUL (terminator)
 *  file[i] = plaintext[i] XOR KEYSTREAM[i mod 731]
 *
 * KEYSTREAM 731 byte ada di vault Rust. Ia berlaku
 * untuk set save ini (semua snapshot decode valid +
 * round-trip byte-identik); untuk instalasi lain
 * decode bisa gagal — parse menolak secara
 * fail-closed (tepat satu
 * NUL di ujung + JSON valid + store dikenal wajib ada)
 * dan aplikasi menampilkan pesan jelas, bukan file rusak.
 *
 * Pohon JSON diparse dengan TOKEN ANGKA MENTAH
 * dipertahankan (int maupun float): game/JsonCpp menulis
 * mis. 153.710340 yang akan berubah bila di-round-trip
 * lewat Double. Serialisasi ulang memakai aturan escape
 * yang sama dengan serializer referensi (byte-identik
 * pada semua snapshot asli), jadi build
 * tanpa edit menghasilkan file byte-identik.
 *
 * Entri editor (lihat Doc.fields): per store tingkat atas —
 * nilai skalar menjadi entri leaf ("hs/<Store>.<kunci>",
 * kunci asli memang bisa mengandung titik, mis.
 * "lives.current"), nilai objek/array menjadi entri
 * sub-pohon berisi teks JSON mentah sub-pohon itu. Path
 * diselesaikan dengan pencocokan kunci TERPANJANG,
 * persis aturan acuan. Field bernama yang
 * TERBUKTI: koin (Properties.coins — demo edit
 * 4510 -> 999999 diterima game), nyawa
 * (Properties.lives.current), nyawa tak terbatas sampai
 * (Properties.lives.protectionTo, detik unix; pendamping
 * lives.protectionBase = durasi buff), tiket ekspedisi
 * (Currency.ExpeditionTickets.amount), nama pemain.
 * Level match-3 BUKAN entri generik biasa: sumbernya
 * skalar Properties.level (level selesai; tampil =
 * nilai + 1), tetapi mengubahnya sendirian membuat
 * save tidak konsisten — sejak v1.39.0 ada entri
 * khusus "Level HC (level tampil)" (lihat di bawah).
 *
 * Penyajian daftar (v1.31.1, murni UX — format dan
 * perilaku edit TIDAK berubah): field bernama yang
 * paling dicari (Koin, Nyawa, Nyawa ∞ sampai, Petir
 * Ekspedisi) DIPIN paling atas dengan label Bahasa
 * Indonesia sebagai kunci tampil, berbentuk
 * "<Label> — (<path mentah>)", disusul entri leaf
 * per item inventaris ekspedisi ("Item Ekspedisi:
 * <kunci item> — (<path mentah>)"); sesudahnya entri
 * generik per store persis seperti v1.31.0. Path
 * mentah sengaja tetap tertulis di label supaya
 * pencarian teks tetap menemukan entri dari
 * path-nya; collectEdits memulihkan path dari
 * kurung penutup label itu.
 *
 * v1.33.0: mesin pohon JSON token-preserving di file
 * ini dipakai BERSAMA oleh HomescapesFiles (file
 * tracking + PLXE Homescapes) — generateStoreFields,
 * applyEdits, dan collectPrefixedEdits adalah helper
 * generiknya (awalan kunci + catatan bisa diatur per
 * format); perilaku SaveGame.db sendiri tidak berubah
 * (gerbang mirror v1.31.1 tetap berlaku).
 *
 * v1.39.0 — entri "Level HC (level tampil)": resep
 * audit rollback (flag_audit_work/FLAG_AUDIT.md §1a,
 * prototipe terverifikasi: trio kas-save4 -> tampil
 * 11, diff tepat 5 daun). Pengguna mengisi LEVEL
 * TAMPIL; build menyetel sekaligus, secara
 * struktural (bukan hardcode sesi tertentu):
 * Properties.level = tampil - 1, cermin
 * Properties.LastCompletedEventLevelNumber, dan
 * setiap entri array "*Historic" di Session
 * statistik yang val-nya melebihi target diturunkan
 * ke target. Entri generik Properties.level +
 * LastCompletedEventLevelNumber menjadi hanya-lihat
 * supaya tidak diedit lepas dari pasangannya.
 * Target yang membuat saldo bintang turunan negatif
 * (level selesai < tugas Repairs yang sudah selesai)
 * DITOLAK. Record anti-cheat game (CeReas dsb.)
 * TIDAK PERNAH disentuh resep ini. Peringatan risiko
 * tampil di MainActivity sebelum menyimpan.
 *
 * v1.48.0 — sintesis penuh + hapus penanda (audit
 * save bersih flag_audit_work/CLEAN_SAVE_AUDIT.md
 * §5–§6; perintah Kas 2 Des 2026):
 *  - Entri Level HC mode NAIK kini mensintesis
 *  seluruh sidik jari satu penyelesaian sah:
 *  penghitung seumur akun (Acc.LevelCompleted :=
 *  S1, LevelCompletedStoryChain := S1, LevelTry
 *  += Δ, LevelWinRow), penghitung sesi + cermin
 *  Historic[0], WinRow, stempel waktu
 *  ExtendedMetricHistory (Δ stempel di jendela
 *  sesi berjalan), catatan upaya terakhir
 *  (M3LevelAwardCoins = 10 × S1, MovesMade kisaran
 *  wajar, LevelEarnedCoins 0–100 + cermin akar),
 *  upaya first-try eksplisit (1/0), dan kemenangan
 *  harian Match3DailyWins. Mode TURUN tetap resep
 *  rollback v1.39.0 persis. Nilai sintesis
 *  diturunkan deterministik dari isi save (PRNG
 *  LCG32) supaya berkas utama + pendamping yang
 *  dibangun pada aksi simpan yang sama memuat
 *  daun sintesis yang sama.
 *  - Entri Koin: kenaikan koin menaikkan
 *  earnedCoinsCount sebesar Δ yang sama dan
 *  penurunan koin menaikkan spentCoinsCount —
 *  identitas keras save sah coins == earned -
 *  spent (yang patah di demo1 dan memicu
 *  CeReas_R1) tetap berlaku sesudah edit.
 *  - Perintah khusus "Hapus Penanda Anti-Cheat
 *  (Percobaan)": path sintetis CLEAR_MARKERS_PATH
 *  menghapus kelima kunci penanda (CeReas_R1,
 *  TestCheck_R2, CCSecretB, CCSecretC,
 *  SwrveUserInfoCheatedTracked) dari Properties —
 *  bentuk pra-insiden game sendiri (save awal Kas
 *  tidak memuat kunci-kunci itu sama sekali).
 *  Keluarga penanda menjadi hanya-lihat di entri
 *  generik dan edit generik ke path-nya ditelan
 *  build: HANYA perintah khusus ini yang boleh
 *  menyentuhnya. Penanda di server TIDAK ikut
 *  terhapus; dialog terkuat ada di MainActivity.
 *
 * Jalur tulis pendamping (.bak/.buf) ada di MainActivity:
 * edit yang sama diterapkan per file lewat buildLenient
 * karena snapshot pendamping adalah keadaan bergulir
 * yang sama (selisih hanya stempel waktu sesi) — tanpa
 * itu game bisa memulihkan keadaan lama dari cadangan.
 */
object HomescapesSave {

    // Keystream XOR SaveGame.db (731 byte) sejak
    // v1.50.0 hanya ada di vault Rust — lihat xor
    // di bagian codec dan keystreamSize di akhir
    // berkas ini (keduanya membungkus VaultNative).

    /** Nama file yang dikenali sebagai save Homescapes (utama + pendamping). */
    private val FILE_NAMES = setOf("SaveGame.db", "SaveGame.db.bak", "SaveGame.db.buf")

    /**
     * Pemisah label <-> path mentah di kunci tampil
     * entri berlabel (v1.31.1): "<Label> — (<path>)".
     * Dipakai generateFields untuk menyusun label dan
     * collectEdits untuk memulihkan path darinya.
     */
    private const val LABEL_SEP = " \u2014 ("

    /** Path sintetis entri Level HC (v1.39.0) — BUKAN path JSON asli. */
    const val LEVEL_PATH = "hsLevel"

    /** Label tampil entri Level HC (v1.39.0). */
    private const val LEVEL_LABEL = "Level HC (level tampil)"

    /** Kunci tampil penuh entri Level HC: "<Label> — (hsLevel)". */
    val LEVEL_ENTRY_KEY: String = "$LEVEL_LABEL$LABEL_SEP$LEVEL_PATH)"

    /** Path sintetis perintah Hapus Penanda (v1.48.0) — BUKAN path JSON asli. */
    const val CLEAR_MARKERS_PATH = "hsClearMarkers"

    /** Label tampil entri perintah Hapus Penanda (v1.48.0). */
    private const val CLEAR_MARKERS_LABEL = "Hapus Penanda Anti-Cheat (isi 1)"

    /** Kunci tampil penuh entri perintah Hapus Penanda: "<Label> — (<path>)". */
    val CLEAR_MARKERS_ENTRY_KEY: String =
        "$CLEAR_MARKERS_LABEL$LABEL_SEP$CLEAR_MARKERS_PATH)"

    /**
     * Lima kunci penanda anti-cheat di store
     * Properties (audit bendera HC: ditulis game
     * sendiri saat insiden terdeteksi, tulis-sekali
     * dan menetap; save pra-insiden tidak memuatnya).
     */
    val MARKER_KEYS: List<String> = listOf(
        "CeReas_R1", "TestCheck_R2", "CCSecretB", "CCSecretC",
        "SwrveUserInfoCheatedTracked",
    )

    /** Path JSON kelima penanda anti-cheat. */
    val MARKER_PATHS: Set<String> =
        MARKER_KEYS.map { "Properties.$it" }.toSet()

    /**
     * PRNG LCG 32-bit untuk sintesis deterministik
     * (v1.48.0): state = state*1664525 + 1013904223
     * (mod 2^32) — diturunkan dari isi save, BUKAN
     * dari jam acak, supaya build berkas utama dan
     * pendamping pada aksi simpan yang sama
     * menghasilkan daun sintesis yang sama.
     */
    private class Lcg(seed: Long) {
        private var state: Long = seed and 0xFFFFFFFFL

        fun nextBelow(n: Int): Int {
            state = (state * 1664525L + 1013904223L) and 0xFFFFFFFFL
            return ((state shr 8) % n).toInt()
        }
    }

    /** Nilai bilangan bulat dari node Num (token int murni); null bila bukan. */
    private fun intNum(n: Node?): Long? =
        (n as? Node.Num)?.raw?.toLongOrNull()

    // ------------------------------------------------------------ pohon JSON

    /**
     * Node pohon JSON token-preserving. Num menyimpan
     * token angka PERSIS seperti tertulis di file
     * (int/float), Str menyimpan nilai string ter-decode
     * (di-escape ulang saat serialisasi dengan aturan
     * serializer referensi). Dipakai bersama
     * HomescapesFiles sejak v1.33.0; tetap publik
     * karena Doc/TrackingDoc/PlxeDoc memaparkannya.
     */
    sealed class Node {
        class Obj(val map: LinkedHashMap<String, Node>) : Node()
        class Arr(val items: MutableList<Node>) : Node()
        class Str(val value: String) : Node()
        class Num(val raw: String) : Node()
        class Bool(val value: Boolean) : Node()
        object Null : Node()
    }

    internal fun isScalar(n: Node): Boolean =
        n is Node.Str || n is Node.Num || n is Node.Bool || n is Node.Null

    /** Parser JSON ketat (rekursif) -> pohon token-preserving; null bila tidak valid. */
    internal class Parser(private val s: String) {
        var pos = 0

        fun parseDocument(): Node? {
            val v = parseValue() ?: return null
            skipWs()
            return if (pos == s.length) v else null
        }

        private fun skipWs() {
            while (pos < s.length &&
                (s[pos] == ' ' || s[pos] == '\t' || s[pos] == '\n' || s[pos] == '\r')
            ) pos++
        }

        private fun parseValue(): Node? {
            skipWs()
            if (pos >= s.length) return null
            return when (s[pos]) {
                '{' -> parseObj()
                '[' -> parseArr()
                '"' -> parseString()?.let { Node.Str(it) }
                't' -> if (s.startsWith("true", pos)) {
                    pos += 4; Node.Bool(true)
                } else null
                'f' -> if (s.startsWith("false", pos)) {
                    pos += 5; Node.Bool(false)
                } else null
                'n' -> if (s.startsWith("null", pos)) {
                    pos += 4; Node.Null
                } else null
                else -> parseNumber()
            }
        }

        private fun parseObj(): Node? {
            pos++ // '{'
            val map = LinkedHashMap<String, Node>()
            skipWs()
            if (pos < s.length && s[pos] == '}') {
                pos++
                return Node.Obj(map)
            }
            while (true) {
                skipWs()
                if (pos >= s.length || s[pos] != '"') return null
                val key = parseString() ?: return null
                skipWs()
                if (pos >= s.length || s[pos] != ':') return null
                pos++
                val v = parseValue() ?: return null
                map[key] = v
                skipWs()
                if (pos >= s.length) return null
                when (s[pos]) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return Node.Obj(map)
                    }
                    else -> return null
                }
            }
        }

        private fun parseArr(): Node? {
            pos++ // '['
            val items = ArrayList<Node>()
            skipWs()
            if (pos < s.length && s[pos] == ']') {
                pos++
                return Node.Arr(items)
            }
            while (true) {
                val v = parseValue() ?: return null
                items.add(v)
                skipWs()
                if (pos >= s.length) return null
                when (s[pos]) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return Node.Arr(items)
                    }
                    else -> return null
                }
            }
        }

        /** Parse string JSON di posisi '"' -> nilai ter-decode; null bila tidak valid. */
        private fun parseString(): String? {
            if (pos >= s.length || s[pos] != '"') return null
            pos++
            val sb = StringBuilder()
            while (pos < s.length) {
                val c = s[pos]
                when {
                    c == '"' -> {
                        pos++
                        return sb.toString()
                    }
                    c == '\\' -> {
                        pos++
                        if (pos >= s.length) return null
                        when (s[pos]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 >= s.length) return null
                                val hex = s.substring(pos + 1, pos + 5)
                                val code = hex.toIntOrNull(16) ?: return null
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> return null
                        }
                        pos++
                    }
                    c < ' ' -> return null // kontrol mentah tidak sah di string JSON
                    else -> {
                        sb.append(c)
                        pos++
                    }
                }
            }
            return null
        }

        private val NUM_TOKEN = Regex("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")

        private fun parseNumber(): Node? {
            val start = pos
            while (pos < s.length &&
                (s[pos] in '0'..'9' || s[pos] == '-' || s[pos] == '+' ||
                    s[pos] == '.' || s[pos] == 'e' || s[pos] == 'E')
            ) pos++
            if (pos == start) return null
            val tok = s.substring(start, pos)
            return if (NUM_TOKEN.matches(tok)) Node.Num(tok) else null
        }
    }

    /**
     * Escape string persis aturan serializer referensi
     * (json.dumps ensure_ascii=False): kutip, backslash,
     * dan kontrol < 0x20 (bentuk pendek \b \f \n \r \t,
     * sisanya \u00xx); karakter lain mentah (UTF-8).
     * Byte-identik pada semua snapshot asli.
     */
    private fun escapeString(v: String, sb: StringBuilder) {
        sb.append('"')
        for (c in v) {
            when (c) {
                '"', '\\' -> {
                    sb.append('\\')
                    sb.append(c)
                }
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (c < ' ') {
                    sb.append("\\u")
                    sb.append(c.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(c)
                }
            }
        }
        sb.append('"')
    }

    private fun serialize(node: Node, sb: StringBuilder) {
        when (node) {
            is Node.Num -> sb.append(node.raw)
            is Node.Bool -> sb.append(if (node.value) "true" else "false")
            is Node.Null -> sb.append("null")
            is Node.Str -> escapeString(node.value, sb)
            is Node.Arr -> {
                sb.append('[')
                for ((i, x) in node.items.withIndex()) {
                    if (i > 0) sb.append(',')
                    serialize(x, sb)
                }
                sb.append(']')
            }
            is Node.Obj -> {
                sb.append('{')
                var first = true
                for ((k, x) in node.map) {
                    if (!first) sb.append(',')
                    first = false
                    escapeString(k, sb)
                    sb.append(':')
                    serialize(x, sb)
                }
                sb.append('}')
            }
        }
    }

    internal fun serialize(node: Node): String {
        val sb = StringBuilder()
        serialize(node, sb)
        return sb.toString()
    }

    /** Parse teks menjadi akar objek JSON token-preserving; null bila tidak valid / bukan objek. */
    internal fun parseJsonObject(text: String): Node.Obj? =
        Parser(text).parseDocument() as? Node.Obj

    internal fun deepCopy(node: Node): Node = when (node) {
        is Node.Obj -> {
            val m = LinkedHashMap<String, Node>()
            for ((k, v) in node.map) m[k] = deepCopy(v)
            Node.Obj(m)
        }
        is Node.Arr -> Node.Arr(node.items.map { deepCopy(it) }.toMutableList())
        else -> node
    }

    // ------------------------------------------------------------ path

    /**
     * Resolusi path bertitik dengan pencocokan kunci
     * TERPANJANG di setiap tingkat objek (kunci asli
     * mengandung titik); elemen list via segmen angka
     * atau [n]. Mengembalikan (parent, kunci) — kunci
     * String untuk Obj, Int untuk Arr — atau null.
     */
    internal fun resolvePath(root: Node, path: String): Pair<Node, Any>? {
        val segs = path.split('.')
        var cur: Node = root
        var i = 0
        while (i < segs.size) {
            when (cur) {
                is Node.Obj -> {
                    var hitKey: String? = null
                    var hitEnd = -1
                    for (j in segs.size downTo i + 1) {
                        val cand = segs.subList(i, j).joinToString(".")
                        if (cur.map.containsKey(cand)) {
                            hitKey = cand
                            hitEnd = j
                            break
                        }
                    }
                    val key = hitKey ?: return null
                    i = hitEnd
                    if (i == segs.size) return cur to key
                    cur = cur.map.getValue(key)
                }
                is Node.Arr -> {
                    var seg = segs[i]
                    if (seg.startsWith("[") && seg.endsWith("]")) {
                        seg = seg.substring(1, seg.length - 1)
                    }
                    val idx = seg.toIntOrNull() ?: return null
                    if (idx < 0 || idx >= cur.items.size) return null
                    if (i == segs.size - 1) return cur to idx
                    cur = cur.items[idx]
                    i++
                }
                else -> return null
            }
        }
        return null
    }

    internal fun nodeAt(root: Node, path: String): Node? {
        val (parent, key) = resolvePath(root, path) ?: return null
        return when (parent) {
            is Node.Obj -> parent.map[key as String]
            is Node.Arr -> parent.items[key as Int]
            else -> null
        }
    }

    internal fun setAt(parent: Node, key: Any, value: Node) {
        when (parent) {
            is Node.Obj -> parent.map[key as String] = value
            is Node.Arr -> parent.items[key as Int] = value
            else -> throw IllegalStateException("Induk path bukan wadah")
        }
    }

    // ------------------------------------------------------------ level HC

    /**
     * Jumlah tugas Repairs yang sudah selesai = bintang
     * yang sudah terpakai (saldo bintang turunan =
     * level selesai - nilai ini; audit FLAG_AUDIT §1a).
     * Tugas Repairs berbentuk objek terbungkus
     * {"t","v"} dengan bendera "@completed" di v-nya.
     */
    internal fun repairsCompleted(root: Node.Obj): Int {
        val rep = root.map["Repairs"] as? Node.Obj ?: return 0
        var n = 0
        for ((_, v) in rep.map) {
            val task = v as? Node.Obj ?: continue
            val inner = (task.map["v"] as? Node.Obj) ?: task
            if ((inner.map["@completed"] as? Node.Bool)?.value == true) n++
        }
        return n
    }

    /**
     * Keadaan level save: (level selesai S dari
     * Properties.level, bintang terpakai Repairs) —
     * null bila Properties.level tidak ada / bukan
     * bilangan (entri Level HC tidak ditawarkan).
     */
    internal fun levelState(root: Node.Obj): Pair<Long, Int>? {
        val props = root.map["Properties"] as? Node.Obj ?: return null
        val s = (props.map["level"] as? Node.Num)?.raw?.toLongOrNull()
            ?: return null
        return s to repairsCompleted(root)
    }

    /**
     * Kunci penanda anti-cheat yang hadir di [root]
     * (urutan MARKER_KEYS); kosong bila tidak ada.
     */
    internal fun markerKeysPresent(root: Node.Obj): List<String> {
        val props = root.map["Properties"] as? Node.Obj ?: return emptyList()
        return MARKER_KEYS.filter { props.map.containsKey(it) }
    }

    /**
     * Hapus kelima kunci penanda anti-cheat dari
     * Properties [root] — bentuk pra-insiden game
     * sendiri (save awal Kas tidak memuat kunci itu
     * sama sekali, jadi penghapusan kunci adalah
     * bentuknya, bukan pengosongan nilai).
     * Mengembalikan jumlah kunci yang terhapus.
     */
    internal fun removeMarkers(root: Node.Obj): Int {
        val props = root.map["Properties"] as? Node.Obj ?: return 0
        var n = 0
        for (k in MARKER_KEYS) {
            if (props.map.remove(k) != null) n++
        }
        return n
    }

    /** Setel Historic[0].val pada array riwayat sesi [key] (bila berbentuk sah). */
    private fun setHistoric0(sessV: Node.Obj, key: String, value: Long) {
        val arr = sessV.map[key] as? Node.Arr ?: return
        val first = arr.items.firstOrNull() as? Node.Obj ?: return
        val inner = (first.map["v"] as? Node.Obj) ?: first
        if (intNum(inner.map["val"]) != null) {
            inner.map["val"] = Node.Num(value.toString())
        }
    }

    /**
     * Terapkan target LEVEL TAMPIL [displayed] ke pohon
     * [root]. Dasar bersama kedua mode (struktural dari
     * berkas yang dibuka, BUKAN hardcode sesi tertentu):
     *  - Properties.level = S (= displayed - 1)
     *  - Properties.LastCompletedEventLevelNumber = S
     *  (bila ada dan numerik)
     * Mode TURUN (S < level sekarang): resep audit
     * rollback (FLAG_AUDIT §1a) persis seperti v1.39.0 —
     * setiap entri array "*Historic" di Session
     * statistik yang val-nya > S diturunkan ke S;
     * penghitung yang sudah <= S dibiarkan.
     * Mode NAIK (S > level sekarang): SINTESIS PENUH
     * sidik jari satu penyelesaian sah (audit save
     * bersih §5–§6) lewat synthesizeLevelUp.
     * Record anti-cheat game (CeReas dsb.) TIDAK
     * disentuh kedua mode. Mengembalikan false
     * (lenient) / melempar IllegalStateException
     * (strict) bila target tidak sah: displayed < 1,
     * struktur level tidak ditemukan, atau S < bintang
     * terpakai Repairs (saldo bintang turunan akan
     * negatif). [nowSec] = waktu simpan (detik unix)
     * untuk penempatan stempel riwayat + hari berjalan.
     */
    internal fun applyLevelTarget(
        root: Node.Obj,
        displayed: Long,
        strict: Boolean,
        nowSec: Long,
    ): Boolean {
        fun fail(msg: String): Boolean {
            if (strict) throw IllegalStateException(msg)
            return false
        }
        if (displayed < 1) {
            return fail("Level HC harus bilangan bulat ≥ 1 (level tampil)")
        }
        val s = displayed - 1
        val props = root.map["Properties"] as? Node.Obj
            ?: return fail(
                "Store Properties tidak ditemukan — Level HC tidak bisa diterapkan"
            )
        val lvlNode = props.map["level"] as? Node.Num
            ?: return fail(
                "Properties.level tidak ditemukan di file ini — " +
                    "entri Level HC tidak tersedia"
            )
        val s0 = lvlNode.raw.toLongOrNull()
            ?: return fail("Properties.level bukan bilangan bulat — Level HC tidak bisa diterapkan")
        val spent = repairsCompleted(root)
        if (s < spent) {
            return fail(
                "Level selesai $s lebih kecil dari bintang yang sudah " +
                    "terpakai ($spent tugas Repairs selesai) — saldo " +
                    "bintang akan negatif. Pilih level tampil minimal " +
                    "${spent + 1}."
            )
        }
        props.map["level"] = Node.Num(s.toString())
        val mirror = props.map["LastCompletedEventLevelNumber"]
        if (mirror is Node.Num && mirror.raw.toLongOrNull() != null) {
            props.map["LastCompletedEventLevelNumber"] = Node.Num(s.toString())
        }
        if (s < s0) {
            // Sapu entri Historic sesi: statistik = store
            // yang anak "Session"-nya (terbungkus {"t","v"}
            // atau langsung) memuat array "*Historic".
            for ((_, store) in root.map) {
                val storeObj = store as? Node.Obj ?: continue
                val session = storeObj.map["Session"] as? Node.Obj ?: continue
                val sessV = (session.map["v"] as? Node.Obj) ?: session
                for ((k, v) in sessV.map) {
                    if (!k.endsWith("Historic")) continue
                    val arr = v as? Node.Arr ?: continue
                    for (item in arr.items) {
                        val itemObj = item as? Node.Obj ?: continue
                        val inner = (itemObj.map["v"] as? Node.Obj) ?: itemObj
                        val valNode = inner.map["val"] as? Node.Num ?: continue
                        val cur = valNode.raw.toLongOrNull() ?: continue
                        if (cur > s) inner.map["val"] = Node.Num(s.toString())
                    }
                }
            }
            return true
        }
        if (s == s0) return true
        synthesizeLevelUp(root, props, s0, s, nowSec)
        return true
    }

    /**
     * Sintesis penuh kenaikan level (v1.48.0; audit
     * save bersih §5–§6): loncat Δ level disintesis
     * sebagai URUTAN penyelesaian per level yang
     * runtut — seolah Δ level itu dimainkan satu per
     * satu, first-try beruntun, pada sesi berjalan:
     * satu stempel riwayat per level dengan jarak
     * antar penyelesaian meniru sesi asli, nilai
     * turunan per level mengikuti rumus per levelnya,
     * dan semua penghitung berakhir persis pada
     * keadaan yang dihasilkan urutan itu. Bukan
     * sekadar menyetel nilai akhir.
     * Semua daun digerakkan struktural (yang tidak
     * berbentuk sah dilewati):
     *  - Properties.WinRow += Δ; upaya terakhir
     *  first-try eksplisit LastLevelAttemptsCount
     *  := 1 / LevelAttemptsCount := 0.
     *  - AccumulatedSatistics: LevelCompleted := S1,
     *  LevelCompletedStoryChain := S1, LevelTry
     *  += Δ, LevelWinRow := WinRow baru; Session
     *  menyamakan ketiganya + Historic[0].val
     *  ketiganya (entri sesudahnya potret masa lalu,
     *  TIDAK diubah; panjang array tidak diubah).
     *  - LastLevelTry: M3LevelAwardCoins := 10 × S1
     *  (linear terbukti L1=10 → L5=50), MovesMade
     *  kisaran wajar level (basis 5 + (S1-1) × 11,
     *  jitter deterministik ±20%), LevelEarnedCoins
     *  0–100; ketiga-tiganya dicerminkan ke akar
     *  AccumulatedSatistics bila ada di sana.
     *  - ExtendedMetricHistory.LevelCompleted:
     *  tambahkan Δ stempel berjarak menaik (dasar
     *  69–307 dtk — rentang antar penyelesaian yang
     *  teramati pada sesi asli save bersih) sesudah
     *  stempel sesi terakhir /
     *  stempel penyelesaian terakhir, mana yang
     *  lebih besar; bila rentang alaminya melewati
     *  waktu simpan, stempel dipadatkan merata ke
     *  dalam [awal, nowSec].
     *  - Match3DailyWins.counts hari berjalan += Δ
     *  (hanya bila jangkar harinya memang hari
     *  berjalan UTC — di luar itu jendela hariannya
     *  urusan game saat diluncurkan).
     * Urutan tarikan PRNG tetap: jitter MovesMade,
     * LevelEarnedCoins, lalu jeda stempel.
     */
    private fun synthesizeLevelUp(
        root: Node.Obj,
        props: Node.Obj,
        s0: Long,
        s1: Long,
        nowSec: Long,
    ) {
        val delta = s1 - s0
        val sessions = intNum(props.map["sessionsCount"]) ?: 0L
        val seed = ((s0 + 1) * 73856093L) xor ((s1 + 1) * 19349663L) xor
            (delta * 83492791L) xor (sessions * 2971215073L)
        val rng = Lcg(seed)
        val baseMoves = 5L + (s1 - 1) * 11L
        val moves = maxOf(1L, baseMoves * (80L + rng.nextBelow(41)) / 100L)
        val earnedCoins = rng.nextBelow(101).toLong()
        val gaps = LongArray(delta.toInt()) { 69L + rng.nextBelow(239) }

        val winRowNew = (intNum(props.map["WinRow"]) ?: 0L) + delta
        props.map["WinRow"] = Node.Num(winRowNew.toString())
        props.map["LastLevelAttemptsCount"] = Node.Num("1")
        props.map["LevelAttemptsCount"] = Node.Num("0")

        val acc = root.map["AccumulatedSatistics"] as? Node.Obj
        if (acc != null) {
            if (intNum(acc.map["LevelCompleted"]) != null) {
                acc.map["LevelCompleted"] = Node.Num(s1.toString())
            }
            if (intNum(acc.map["LevelCompletedStoryChain"]) != null) {
                acc.map["LevelCompletedStoryChain"] = Node.Num(s1.toString())
            }
            var levelTryNew: Long? = null
            val ltOld = intNum(acc.map["LevelTry"])
            if (ltOld != null) {
                levelTryNew = ltOld + delta
                acc.map["LevelTry"] = Node.Num(levelTryNew.toString())
            }
            if (intNum(acc.map["LevelWinRow"]) != null) {
                acc.map["LevelWinRow"] = Node.Num(winRowNew.toString())
            }
            val session = acc.map["Session"] as? Node.Obj
            if (session != null) {
                val sv = (session.map["v"] as? Node.Obj) ?: session
                if (intNum(sv.map["LevelCompleted"]) != null) {
                    sv.map["LevelCompleted"] = Node.Num(s1.toString())
                }
                if (levelTryNew != null && intNum(sv.map["LevelTry"]) != null) {
                    sv.map["LevelTry"] = Node.Num(levelTryNew.toString())
                }
                if (intNum(sv.map["LevelWinRow"]) != null) {
                    sv.map["LevelWinRow"] = Node.Num(winRowNew.toString())
                }
                setHistoric0(sv, "LevelCompletedHistoric", s1)
                if (levelTryNew != null) {
                    setHistoric0(sv, "LevelTryHistoric", levelTryNew)
                }
                setHistoric0(sv, "LevelWinRowHistoric", winRowNew)
            }
            val llt = acc.map["LastLevelTry"] as? Node.Obj
            if (llt != null) {
                val lv = (llt.map["v"] as? Node.Obj) ?: llt
                if (intNum(lv.map["M3LevelAwardCoins"]) != null) {
                    lv.map["M3LevelAwardCoins"] = Node.Num((10L * s1).toString())
                }
                if (intNum(lv.map["MovesMade"]) != null) {
                    lv.map["MovesMade"] = Node.Num(moves.toString())
                }
                if (intNum(lv.map["LevelEarnedCoins"]) != null) {
                    lv.map["LevelEarnedCoins"] = Node.Num(earnedCoins.toString())
                }
            }
            if (intNum(acc.map["M3LevelAwardCoins"]) != null) {
                acc.map["M3LevelAwardCoins"] = Node.Num((10L * s1).toString())
            }
            if (intNum(acc.map["MovesMade"]) != null) {
                acc.map["MovesMade"] = Node.Num(moves.toString())
            }
            if (intNum(acc.map["LevelEarnedCoins"]) != null) {
                acc.map["LevelEarnedCoins"] = Node.Num(earnedCoins.toString())
            }
        }

        val emh = root.map["ExtendedMetricHistory"] as? Node.Obj
        if (emh != null) {
            val stamps = emh.map["LevelCompleted"] as? Node.Arr
            if (stamps != null) {
                val sessArr = emh.map["Sessions"] as? Node.Arr
                val lastSess = sessArr?.items?.lastOrNull()
                    ?.let { (it as? Node.Num)?.raw?.toDoubleOrNull() } ?: 0.0
                val lastStamp = stamps.items.lastOrNull()
                    ?.let { (it as? Node.Num)?.raw?.toDoubleOrNull() } ?: lastSess
                val start = maxOf(lastSess, lastStamp)
                val natural = ArrayList<Long>(delta.toInt())
                var t = start
                for (g in gaps) {
                    t += g
                    natural.add(t.toLong())
                }
                val newStamps: List<Long> = if (natural.last() <= nowSec) {
                    natural
                } else {
                    val avail = nowSec - start.toLong()
                    if (avail >= delta) {
                        val step = maxOf(1L, (avail - 1) / delta)
                        (0 until delta.toInt()).map {
                            start.toLong() + 1L + it * step
                        }
                    } else {
                        (0 until delta.toInt()).map {
                            start.toLong() + 1L + it
                        }
                    }
                }
                for (ns in newStamps) {
                    stamps.items.add(Node.Num("$ns.0"))
                }
            }
        }

        val mdw = root.map["Match3DailyWins"] as? Node.Obj
        if (mdw != null) {
            val anchor = mdw.map["anchor"] as? Node.Obj
            val counts = mdw.map["counts"] as? Node.Arr
            val anchorDay = when (val v = anchor?.map?.get("v")) {
                is Node.Str -> v.value.toLongOrNull()
                is Node.Num -> v.raw.toLongOrNull()
                else -> null
            }
            if (anchorDay != null && counts != null &&
                counts.items.isNotEmpty() && anchorDay == nowSec / 86400L
            ) {
                val lastIdx = counts.items.size - 1
                val last = intNum(counts.items[lastIdx]) ?: 0L
                val base = if (last > 0) last else 0L
                counts.items[lastIdx] = Node.Num((base + delta).toString())
            }
        }
    }

    /**
     * Sintesis koin (v1.48.0; audit save bersih
     * §4.5/§6): identitas keras save sah adalah
     * coins == earnedCoinsCount - spentCoinsCount —
     * edit koin demo1 mematahkannya dan terbukti
     * memicu penulisan CeReas_R1 oleh klien. Bila
     * entri koin diterapkan (dan kedua penghitung
     * pendamping TIDAK ikut diedit manual): kenaikan
     * koin menaikkan earnedCoinsCount sebesar delta
     * yang sama; penurunan koin menaikkan
     * spentCoinsCount sebesar turunnya. Kedua
     * penghitung itu seumur akun dan monoton naik
     * dalam tulisan game sendiri, jadi penurunan
     * TIDAK mengurangkan earnedCoinsCount (koin yang
     * hilang dibaca sebagai belanja). [origRoot] =
     * dokumen asal; [root] = pohon hasil edit;
     * [applied] = edit yang diterapkan; [rest] = peta
     * edit generik mentah. Mengembalikan (path,
     * nilai-baru) penghitung yang disesuaikan untuk
     * verifikasi baca-balik, atau null.
     */
    private fun applyCoinSynthesis(
        origRoot: Node.Obj,
        root: Node.Obj,
        applied: Map<String, Node>,
        rest: Map<String, String>,
    ): Pair<String, Long>? {
        val newCoinsNode = applied["Properties.coins"] as? Node.Num ?: return null
        if ("Properties.earnedCoinsCount" in rest ||
            "Properties.spentCoinsCount" in rest
        ) {
            return null
        }
        val newCoins = newCoinsNode.raw.toLongOrNull() ?: return null
        val origProps = origRoot.map["Properties"] as? Node.Obj ?: return null
        val oldCoins = intNum(origProps.map["coins"]) ?: return null
        val delta = newCoins - oldCoins
        if (delta == 0L) return null
        val props = root.map["Properties"] as? Node.Obj ?: return null
        return if (delta > 0) {
            val e = intNum(props.map["earnedCoinsCount"]) ?: return null
            val nv = e + delta
            props.map["earnedCoinsCount"] = Node.Num(nv.toString())
            "Properties.earnedCoinsCount" to nv
        } else {
            val s = intNum(props.map["spentCoinsCount"]) ?: return null
            val nv = s - delta
            props.map["spentCoinsCount"] = Node.Num(nv.toString())
            "Properties.spentCoinsCount" to nv
        }
    }

    // ------------------------------------------------------------ dokumen

    /** Satu entri editor Homescapes (dipetakan ke SaveEntry oleh SaveFile). */
    class Field(
        /**
         * Kunci tampil entri: "hs/<path>" untuk entri
         * generik; "<Label> — (<path>)" untuk entri
         * berlabel yang dipin di atas (v1.31.1).
         */
        val key: String,
        /** Path JSON bertitik (tanpa awalan "hs/"). */
        val path: String,
        /** Teks editor: token JSON nilai (string tetap ber-kutip JSON). */
        val editorText: String,
        /** True bila nilai adalah skalar (edit = satu token skalar JSON). */
        val leaf: Boolean,
        val readOnly: Boolean,
        val note: String?,
    )

    /** Catatan bernama untuk field yang TERBUKTI di peta field. */
    private val NAMED_NOTES: Map<String, String> = mapOf(
        "Properties.coins" to
            "Koin utama Homescapes (TERBUKTI: demo edit 4510 \u2192 999999 diterima game). " +
                "Sejak v1.48.0 kenaikan koin otomatis menaikkan \"Total koin diperoleh\" " +
                "sebesar yang sama dan penurunan menaikkan \"Total koin dibelanjakan\", " +
                "supaya identitas saldo == diperoleh \u2212 dibelanjakan (tulisan game " +
                "sendiri) tetap berlaku",
        "Properties.earnedCoinsCount" to
            "Total koin pernah diperoleh (penghitung seumur akun — sejak v1.48.0 ikut " +
                "naik otomatis saat Koin dinaikkan; mengeditnya manual mematikan " +
                "penyesuaian otomatis itu)",
        "Properties.spentCoinsCount" to
            "Total koin dibelanjakan (penghitung seumur akun — sejak v1.48.0 ikut " +
                "naik otomatis saat Koin diturunkan)",
        "Properties.boughtCoins" to
            "Koin hasil pembelian (penghitung pendamping)",
        "Properties.realCoins" to
            "Penghitung koin real-money (pendamping)",
        "Properties.coinsForDesign" to
            "Koin teralokasi ke desain/renovasi (pendamping)",
        "Properties.lives.current" to
            "Nyawa (hati) saat ini",
        "Properties.lives.protectionTo" to
            "Nyawa \u221e sampai — batas waktu nyawa tak terbatas (detik unix; +315619200 \u2248 +10 tahun)",
        "Properties.lives.protectionBase" to
            "Durasi buff nyawa tak terbatas (detik; bawaan 1800 = 30 menit)",
        "Properties.name" to
            "Nama pemain",
        "Currency.ExpeditionTickets.amount" to
            "Tiket/energi Ekspedisi saat ini",
        "Currency.ExpeditionTickets.prevAmount" to
            "Jumlah tiket sebelum perubahan terakhir (state regen)",
        "Currency.ExpeditionTickets.next" to
            "Waktu regenerasi tiket berikutnya (detik unix)",
    )

    /** Field identitas yang ditandai jangan diedit di peta field. */
    private fun isReadOnlyPath(path: String): Boolean =
        path == "Properties.gameId" || path.startsWith("UsedIds.") ||
            // Daun level: hanya lewat entri Level HC
            // (v1.39.0) supaya pasangannya ikut konsisten.
            path == "Properties.level" ||
            path == "Properties.LastCompletedEventLevelNumber" ||
            // Penanda anti-cheat (v1.48.0): hanya lewat
            // perintah Hapus Penanda khusus, tidak pernah
            // lewat entri generik.
            path in MARKER_PATHS

    private fun readOnlyNote(path: String): String? = when {
        path in MARKER_PATHS ->
            "Penanda anti-cheat yang ditulis game sendiri — tidak " +
                "bisa diedit lewat entri biasa; penghapusan hanya " +
                "lewat tombol \"Hapus Penanda Anti-Cheat (Percobaan)\""
        path == "Properties.gameId" ->
            "ID save/akun lokal — jangan diedit (risiko sinkronisasi)"
        path.startsWith("UsedIds.") ->
            "ID tertaut (save/Facebook/Google) — jangan diedit"
        path == "Properties.level" ->
            "Level selesai (sumber level tampil) — ubah lewat entri " +
                "\"Level HC (level tampil)\" di paling atas supaya daun " +
                "pasangannya ikut konsisten"
        path == "Properties.LastCompletedEventLevelNumber" ->
            "Cermin level terakhir selesai — ikut diubah entri " +
                "\"Level HC (level tampil)\""
        else -> null
    }

    /**
     * Pembangkit entri GENERIK per kunci tingkat atas
     * (dipakai SaveGame.db dengan awalan "hs/" dan —
     * sejak v1.33.0 — file tracking + PLXE JSON
     * Homescapes lewat HomescapesFiles dengan awalan
     * "hst/" / "hsp/"): nilai objek dipecah per anak —
     * skalar menjadi entri leaf, objek/array menjadi
     * entri sub-pohon teks JSON; nilai tingkat atas
     * non-objek menjadi satu entri teks JSON.
     * [noteFor] / [readOnlyFor] mengatur catatan +
     * hanya-lihat per path (SaveGame memakai peta
     * field bernama; format lain meneruskan catatan
     * sub-pohon generik + tanpa hanya-lihat).
     */
    internal fun generateStoreFields(
        root: Node.Obj,
        prefix: String,
        noteFor: (path: String, v: Node) -> String?,
        readOnlyFor: (path: String) -> Boolean,
    ): List<Field> {
        val out = ArrayList<Field>()
        for ((store, value) in root.map) {
            if (value is Node.Obj) {
                for ((k, v) in value.map) {
                    val path = "$store.$k"
                    out.add(
                        Field(
                            key = "$prefix$path",
                            path = path,
                            editorText = serialize(v),
                            leaf = isScalar(v),
                            readOnly = readOnlyFor(path),
                            note = noteFor(path, v),
                        )
                    )
                }
            } else {
                out.add(
                    Field(
                        key = "$prefix$store",
                        path = store,
                        editorText = serialize(value),
                        leaf = false,
                        readOnly = false,
                        note = if (value is Node.Null) {
                            "Store $store kosong (null) di save ini"
                        } else {
                            "Isi store $store — edit sebagai teks JSON"
                        },
                    )
                )
            }
        }
        return out
    }

    /** Dokumen Homescapes ter-parse: pohon JSON token-preserving. */
    class Doc(val root: Node.Obj) {

        /** Daftar entri editor menurut aturan peta field §5. */
        val fields: List<Field> by lazy { generateFields(root) }

        companion object {
            /**
             * Field bernama yang dipin paling atas
             * (v1.31.1): pasangan path -> label Bahasa
             * Indonesia, sesuai urutan tampil yang
             * diminta. Entri yang path-nya tidak ada di
             * save dilewati (mis. protectionTo belum
             * ada sebelum buff nyawa ∞ pertama).
             */
            private val PINNED_LABELS: List<Pair<String, String>> = listOf(
                "Properties.coins" to "Koin",
                "Properties.lives.current" to "Nyawa",
                "Properties.lives.protectionTo" to
                    "Nyawa \u221e sampai (detik unix; +315619200 \u2248 +10 tahun)",
                "Currency.ExpeditionTickets.amount" to "Petir Ekspedisi",
            )

            /** Awalan label entri item inventaris ekspedisi (v1.31.1). */
            private const val ITEM_LABEL_PREFIX = "Item Ekspedisi: "

            /**
             * Cari map item inventaris ekspedisi: objek
             * bernama "Inventory" di subtree store
             * ExpeditionModule yang anak "v"-nya objek
             * berisi jumlah item. Mengembalikan
             * (path bertitik ke map item, map-nya) atau
             * null. Kunci-kunci di jalur ini tidak
             * mengandung titik, jadi path gabungannya
             * tetap terselesaikan resolvePath (aturan
             * kunci terpanjang).
             */
            private fun findExpeditionInventory(root: Node.Obj): Pair<String, Node.Obj>? {
                val store = root.map["ExpeditionModule"] as? Node.Obj ?: return null
                fun walk(node: Node, path: String): Pair<String, Node.Obj>? {
                    if (node !is Node.Obj) return null
                    val inv = node.map["Inventory"] as? Node.Obj
                    if (inv != null) {
                        val items = inv.map["v"] as? Node.Obj
                        if (items != null) return "$path.Inventory.v" to items
                    }
                    for ((k, v) in node.map) {
                        walk(v, "$path.$k")?.let { return it }
                    }
                    return null
                }
                return walk(store, "ExpeditionModule")
            }

            internal fun generateFields(root: Node.Obj): List<Field> {
                // 1) Entri generik per store — persis
                // v1.31.0 (urutan store + kunci di file),
                // kini lewat helper bersama
                // generateStoreFields (awalan "hs/" +
                // catatan peta field bernama).
                val generic = generateStoreFields(
                    root,
                    prefix = "hs/",
                    noteFor = { path, v ->
                        readOnlyNote(path) ?: NAMED_NOTES[path]
                            ?: if (!isScalar(v)) {
                                "Sub-pohon JSON $path — edit sebagai teks JSON"
                            } else {
                                null
                            }
                    },
                    readOnlyFor = { path -> isReadOnlyPath(path) },
                )
                // 2) Susunan tampil v1.31.1: field bernama
                // berlabel dipin di atas, lalu entri leaf
                // per item inventaris ekspedisi, lalu sisa
                // entri generik apa adanya (yang sudah
                // dipin tidak diulang). Himpunan path
                // generik tidak berubah; total entri =
                // generik + jumlah item ekspedisi.
                val byPath = generic.associateBy { it.path }
                val out = ArrayList<Field>(generic.size + 8)
                // 0) Entri Level HC (v1.39.0) paling atas:
                // path sintetis LEVEL_PATH (bukan path
                // JSON); nilai editor = LEVEL TAMPIL.
                // Hanya ditawarkan bila Properties.level
                // ada dan bilangan bulat.
                val lvlState = levelState(root)
                if (lvlState != null) {
                    val (curS, spent) = lvlState
                    out.add(
                        Field(
                            key = LEVEL_ENTRY_KEY,
                            path = LEVEL_PATH,
                            editorText = (curS + 1).toString(),
                            leaf = true,
                            readOnly = false,
                            note = "Level match-3 HC yang DITAMPILKAN game " +
                                "(level selesai + 1). Mengubah entri ini " +
                                "menerapkan tulisan game sendiri secara " +
                                "penuh: untuk KENAIKAN, level + cermin + " +
                                "penghitung sesi & seumur akun + riwayat " +
                                "waktu penyelesaian + catatan upaya " +
                                "terakhir disintesis konsisten sekaligus " +
                                "(audit save bersih); untuk PENURUNAN, " +
                                "resep rollback audit (level + cermin + " +
                                "entri Historic sesi yang lebih tinggi). " +
                                "Record anti-cheat game TIDAK disentuh " +
                                "entri ini. " +
                                "Bintang terpakai renovasi: $spent — level " +
                                "selesai tidak boleh di bawah itu.",
                        )
                    )
                }
                // 0b) Entri perintah Hapus Penanda
                // Anti-Cheat (v1.48.0): sintetis seperti
                // entri Level — hanya ditawarkan bila
                // minimal satu kunci penanda hadir di
                // save ini. Nilai "1" menjalankan
                // penghapusan saat build; tombol "Hapus
                // Penanda Anti-Cheat (Percobaan)" di
                // MainActivity menahan nilai ini sesudah
                // dialog peringatan terkuat.
                if (markerKeysPresent(root).isNotEmpty()) {
                    out.add(
                        Field(
                            key = CLEAR_MARKERS_ENTRY_KEY,
                            path = CLEAR_MARKERS_PATH,
                            editorText = "0",
                            leaf = true,
                            readOnly = false,
                            note = "PERCOBAAN (perintah Kas): isi 1 (atau " +
                                "pakai tombol Hapus Penanda Anti-Cheat) " +
                                "untuk MENGHAPUS kelima penanda anti-cheat " +
                                "game (CeReas_R1, TestCheck_R2, CCSecretB, " +
                                "CCSecretC, SwrveUserInfoCheatedTracked) " +
                                "dari save ini saat disimpan. Penanda di " +
                                "SERVER tidak ikut terhapus dan pembatasan " +
                                "akun TIDAK terangkat oleh ini.",
                        )
                    )
                }
                val pinnedPaths = HashSet<String>()
                for ((path, label) in PINNED_LABELS) {
                    val f = byPath[path] ?: continue
                    pinnedPaths.add(path)
                    out.add(
                        Field(
                            key = "$label$LABEL_SEP$path)",
                            path = f.path,
                            editorText = f.editorText,
                            leaf = f.leaf,
                            readOnly = f.readOnly,
                            note = f.note,
                        )
                    )
                }
                val inv = findExpeditionInventory(root)
                if (inv != null) {
                    val (invPath, items) = inv
                    for ((itemKey, v) in items.map) {
                        if (v !is Node.Num) continue
                        val path = "$invPath.$itemKey"
                        out.add(
                            Field(
                                key = "$ITEM_LABEL_PREFIX$itemKey$LABEL_SEP$path)",
                                path = path,
                                editorText = serialize(v),
                                leaf = true,
                                readOnly = false,
                                note = "Item ekspedisi \"$itemKey\" — jumlah di inventaris ekspedisi",
                            )
                        )
                    }
                }
                for (f in generic) {
                    if (f.path in pinnedPaths) continue
                    out.add(f)
                }
                return out
            }
        }
    }

    // ------------------------------------------------------------ codec

    private fun xor(data: ByteArray): ByteArray = VaultNative.hsApplyKeystream(data)

    /**
     * Deteksi: nama file persis (utama/.bak/.buf) DAN
     * isi lolos decode ketat. Nama saja tidak cukup —
     * validasi decode yang memutuskan.
     */
    fun isHomescapesFile(fileName: String, bytes: ByteArray): Boolean =
        fileName in FILE_NAMES && parse(bytes) != null

    /**
     * Parse SaveGame.db: XOR keystream -> plaintext
     * wajib berakhir tepat satu byte NUL, sisanya JSON
     * objek valid yang memuat store dikenal (Properties
     * / Currency). Null bila tidak cocok (termasuk
     * keystream instalasi lain).
     */
    fun parse(bytes: ByteArray): Doc? {
        if (bytes.isEmpty()) return null
        val plain = xor(bytes)
        if (plain[plain.size - 1].toInt() != 0) return null
        var nulCount = 0
        for (b in plain) if (b.toInt() == 0) nulCount++
        if (nulCount != 1) return null
        val jsonBytes = plain.copyOf(plain.size - 1)
        if (!SaveEntry.isValidUtf8(jsonBytes)) return null
        val text = String(jsonBytes, Charsets.UTF_8)
        val root = Parser(text).parseDocument() as? Node.Obj ?: return null
        if (!root.map.containsKey("Properties") && !root.map.containsKey("Currency")) {
            return null
        }
        return Doc(root)
    }

    /** Encode pohon -> byte file (JSON kompak + NUL, XOR keystream). */
    private fun encode(root: Node.Obj): ByteArray {
        val text = serialize(root).toByteArray(Charsets.UTF_8)
        val data = ByteArray(text.size + 1)
        System.arraycopy(text, 0, data, 0, text.size)
        data[text.size] = 0
        return xor(data)
    }

    /** Parse teks editor menjadi node; melempar IllegalStateException bila tidak valid. */
    internal fun parseValueText(text: String, what: String): Node {
        val t = text.trim()
        if (t.isEmpty()) throw IllegalStateException("Nilai $what kosong")
        return Parser(t).parseDocument()
            ?: throw IllegalStateException("Nilai $what bukan JSON valid: ${text.take(60)}")
    }

    /**
     * Terapkan edit (path -> teks editor) ke SALINAN
     * pohon [root]; mengembalikan (pohon baru, peta
     * path -> node yang diterapkan). Mode strict:
     * path tak ditemukan / teks tidak valid / nilai
     * leaf bukan skalar -> IllegalStateException.
     * Mode lenient: edit yang tidak berlaku dilewati
     * diam-diam. Dipakai build SaveGame.db dan —
     * sejak v1.33.0 — build file tracking + PLXE
     * JSON di HomescapesFiles.
     */
    internal fun applyEdits(
        root: Node.Obj,
        fields: List<Field>,
        edits: Map<String, String>,
        strict: Boolean,
    ): Pair<Node.Obj, Map<String, Node>> {
        val work = deepCopy(root) as Node.Obj
        val leafByPath = fields.associate { it.path to it.leaf }
        val applied = LinkedHashMap<String, Node>()
        for ((path, text) in edits) {
            val target = resolvePath(work, path)
            if (target == null) {
                if (strict) throw IllegalStateException("Path tidak ditemukan: $path")
                continue
            }
            val node = try {
                val n = parseValueText(text, path)
                if (leafByPath[path] == true && !isScalar(n)) {
                    throw IllegalStateException("Nilai $path harus skalar JSON")
                }
                n
            } catch (e: IllegalStateException) {
                if (strict) throw e
                continue
            }
            setAt(target.first, target.second, node)
            applied[path] = node
        }
        return work to applied
    }

    /**
     * Rakit ulang file SaveGame.db dari [doc] + edit.
     * Hasil selalu diverifikasi: decode ulang wajib
     * valid dan setiap edit yang diterapkan terbaca
     * kembali persis. Tanpa edit hasil byte-identik
     * dengan file asal dokumen ini di-parse.
     */
    private fun buildInternal(doc: Doc, edits: Map<String, String>, strict: Boolean): ByteArray =
        buildInternal(doc, edits, strict, System.currentTimeMillis() / 1000L)

    /**
     * Inti build dengan waktu simpan [nowSec] eksplisit
     * (dipakai gerbang JVM; produksi memakai jam sistem
     * lewat overload di atas). Urutan penerapan:
     * edit generik (path penanda anti-cheat DITELAN —
     * keluarga itu hanya berubah lewat perintah
     * khusus), sintesis koin, resep Level HC, lalu
     * perintah Hapus Penanda.
     */
    internal fun buildInternal(
        doc: Doc,
        edits: Map<String, String>,
        strict: Boolean,
        nowSec: Long,
    ): ByteArray {
        // Edit Level HC (v1.39.0) + perintah Hapus
        // Penanda (v1.48.0) dipisah dulu: path-nya
        // sintetis, diterapkan sebagai resep multi-daun
        // ke pohon hasil applyEdits. Edit generik ke
        // path penanda anti-cheat dibuang dari sisa
        // edit (pertahanan berlapis di samping entri
        // hanya-lihat): keluarga anti-cheat TIDAK
        // PERNAH diubah entri biasa.
        val levelText = edits[LEVEL_PATH]
        val clearText = edits[CLEAR_MARKERS_PATH]
        val rest = edits.filterKeys {
            it != LEVEL_PATH && it != CLEAR_MARKERS_PATH && it !in MARKER_PATHS
        }
        val (root, applied) = applyEdits(doc.root, doc.fields, rest, strict)
        // Sintesis koin (v1.48.0): sesudah edit generik,
        // sebelum resep level (daunnya tidak beririsan).
        val coinExpect = applyCoinSynthesis(doc.root, root, applied, rest)
        var levelS: Long? = null
        if (levelText != null) {
            val node = Parser(levelText.trim()).parseDocument()
            val displayed = (node as? Node.Num)?.raw?.toLongOrNull()
            if (displayed == null) {
                if (strict) {
                    throw IllegalStateException(
                        "Nilai Level HC bukan bilangan bulat: ${levelText.take(40)}"
                    )
                }
            } else if (applyLevelTarget(root, displayed, strict, nowSec)) {
                levelS = displayed - 1
            }
        }
        var clearRequested = false
        if (clearText != null && clearText.trim() == "1") {
            clearRequested = true
            val removed = removeMarkers(root)
            if (removed == 0 && strict) {
                throw IllegalStateException(
                    "Tidak ada penanda anti-cheat ditemukan di file ini — " +
                        "tidak ada yang dihapus"
                )
            }
        }
        val out = encode(root)
        // Verifikasi: decode ulang + baca kembali edit yang diterapkan.
        val back = parse(out)
            ?: throw IllegalStateException("Homescapes build gagal verifikasi decode ulang")
        for ((path, node) in applied) {
            val got = nodeAt(back.root, path)
            if (got == null || serialize(got) != serialize(node)) {
                throw IllegalStateException("Homescapes build gagal verifikasi nilai: $path")
            }
        }
        if (coinExpect != null) {
            val got = nodeAt(back.root, coinExpect.first) as? Node.Num
            if (got == null || got.raw != coinExpect.second.toString()) {
                throw IllegalStateException(
                    "Homescapes build gagal verifikasi nilai: ${coinExpect.first}"
                )
            }
        }
        if (levelS != null) {
            val got = nodeAt(back.root, "Properties.level") as? Node.Num
            if (got == null || got.raw != levelS.toString()) {
                throw IllegalStateException(
                    "Homescapes build gagal verifikasi nilai: Level HC"
                )
            }
        }
        if (clearRequested && markerKeysPresent(back.root).isNotEmpty()) {
            throw IllegalStateException(
                "Homescapes build gagal verifikasi nilai: Hapus Penanda"
            )
        }
        return out
    }

    /** Build file utama (ketat) — dipakai SaveFile.toPlainBytes. */
    fun build(doc: Doc, edits: Map<String, String>): ByteArray =
        buildInternal(doc, edits, strict = true)

    /**
     * Build file pendamping (.bak/.buf): edit yang sama
     * diterapkan sebisa snapshot itu (path yang tidak
     * ada dilewati). Null bila dokumen tidak valid.
     */
    fun buildLenient(doc: Doc, edits: Map<String, String>): ByteArray =
        buildInternal(doc, edits, strict = false)

    /**
     * Kumpulkan edit dari entri editor (yang kotor saja)
     * -> peta path -> teks editor apa adanya (token
     * JSON; string tetap ber-kutip seperti konvensi
     * format JSON lain di aplikasi). Kunci entri
     * generik berbentuk "hs/<path>"; kunci entri
     * berlabel (v1.31.1) berbentuk "<Label> — (<path>)"
     * dan path-nya dipulihkan dari kurung penutup
     * label. Kunci lain (format lain) dilewati.
     */
    fun collectEdits(entries: List<SaveEntry>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (e in entries) {
            if (!e.isDirty) continue
            val path = when {
                e.key.startsWith("hs/") -> e.key.substring(3)
                e.key.endsWith(")") && e.key.contains(LABEL_SEP) ->
                    e.key.substring(
                        e.key.lastIndexOf(LABEL_SEP) + LABEL_SEP.length,
                        e.key.length - 1,
                    )
                else -> continue
            }
            out[path] = e.editedText ?: continue
        }
        return out
    }

    /**
     * Kumpulkan edit dari entri editor berawalan kunci
     * [prefix] (yang kotor saja) -> peta path -> teks
     * editor. Dipakai format Homescapes lain di
     * HomescapesFiles (tracking "hst/", PLXE "hsp/")
     * yang tidak memakai label pin SaveGame.db.
     */
    fun collectPrefixedEdits(entries: List<SaveEntry>, prefix: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (e in entries) {
            if (!e.isDirty) continue
            if (!e.key.startsWith(prefix)) continue
            out[e.key.substring(prefix.length)] = e.editedText ?: continue
        }
        return out
    }

    /** Panjang keystream (untuk diagnostik/pengujian; byte-nya sendiri di vault Rust). */
    fun keystreamSize(): Int = VaultNative.hsKeystreamSize()
}
