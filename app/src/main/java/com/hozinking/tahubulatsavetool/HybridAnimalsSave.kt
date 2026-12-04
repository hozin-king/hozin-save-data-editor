package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

/**
 * Save Hybrid Animals (com.abstractsoft.hybridanimals) —
 * file per slot di folder save game (TANPA ekstensi, nama
 * generik seperti "general", "the_inventory", "perks", dst.).
 *
 * Format game versi 200661 (serialisasi biner
 * Packet): TIDAK ada enkripsi/kompresi — data ditulis
 * apa adanya, jadi "decrypt"-nya adalah parse
 * serialisasi biner Packet ini:
 *
 *  byte version = 3 (validator format)
 *  int16le jumlah segmen
 *  per segmen:
 *  string nama segmen (u16le panjang byte + UTF-16LE)
 *  byte penanda = 1
 *  int32le jumlah entri SHORT; per entri: string kunci,
 *  int16le nilai
 *  int32le jumlah entri STRING; per entri: string kunci,
 *  string nilai
 *  int32le jumlah entri LONG; per entri: string kunci,
 *  int32le nilai
 *  string footer (validator LoadFromBytes; pada save asli
 *  selalu string kosong — dipertahankan apa adanya)
 *
 * String memakai Encoding.Unicode.NET (UTF-16LE tanpa BOM),
 * panjangnya dalam BYTE (u16). Nama segmen kosong saat dibaca
 * diganti "default" oleh game. Parse di sini KETAT: seluruh
 * byte harus habis terpakai persis — di luar pola itu file
 * ditolak (fail-closed), jadi deteksi dari isi aman.
 *
 * Nilai editor dipertahankan sebagai teks per entri menurut
 * urutan traversal dokumen (per segmen: shorts, strings,
 * longs) — build mengonsumsi daftar teks itu dengan urutan
 * yang sama. Rakit ulang tanpa edit byte-identik dengan file
 * asli (urutan segmen/entri dipertahankan dari file).
 */
object HybridAnimalsSave {

    const val VERSION = 3
    const val SEGMENT_MARKER = 1

    enum class Kind { SHORT, STRING, LONG }

    class Segment(
        val name: String,
        val marker: Int,
        val shorts: List<Pair<String, Int>>,
        val strings: List<Pair<String, String>>,
        val longs: List<Pair<String, Int>>,
    )

    class Doc(val segments: List<Segment>, val footer: String = "") {
        /** Jumlah entri editor = total entri semua segmen. */
        val entryCount: Int
            get() = segments.sumOf { it.shorts.size + it.strings.size + it.longs.size }
    }

    private class Reader(private val data: ByteArray) {
        var pos = 0
            private set

        fun getByte(): Int {
            if (pos + 1 > data.size) throw IllegalStateException("EOF GetByte")
            return data[pos++].toInt() and 0xFF
        }

        fun getShort(): Int {
            if (pos + 2 > data.size) throw IllegalStateException("EOF GetShort")
            val v = (data[pos].toInt() and 0xFF) or ((data[pos + 1].toInt() and 0xFF) shl 8)
            pos += 2
            return if (v >= 0x8000) v - 0x10000 else v
        }

        fun getLong(): Int {
            if (pos + 4 > data.size) throw IllegalStateException("EOF GetLong")
            var v = 0
            for (i in 0..3) v = v or ((data[pos + i].toInt() and 0xFF) shl (8 * i))
            pos += 4
            return v
        }

        fun getString(): String {
            if (pos + 2 > data.size) throw IllegalStateException("EOF GetString")
            val n = (data[pos].toInt() and 0xFF) or ((data[pos + 1].toInt() and 0xFF) shl 8)
            pos += 2
            if (pos + n > data.size) throw IllegalStateException("EOF GetString isi")
            val s = String(data, pos, n, Charset.forName("UTF-16LE"))
            pos += n
            return s
        }
    }

    private class Writer {
        private val out = ByteArrayOutputStream()

        fun putByte(v: Int) {
            out.write(v and 0xFF)
        }

        fun putShort(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        fun putLong(v: Int) {
            for (i in 0..3) out.write((v shr (8 * i)) and 0xFF)
        }

        fun putString(s: String) {
            var raw = s.toByteArray(Charset.forName("UTF-16LE"))
            // Perilaku game: string >= 64KB byte dipotong.
            if (raw.size >= 0x10000) raw = raw.copyOf(0xFFFC)
            out.write(raw.size and 0xFF)
            out.write((raw.size shr 8) and 0xFF)
            out.write(raw)
        }

        fun toByteArray(): ByteArray = out.toByteArray()
    }

    /** Parse ketat satu file SingleFile. Null bila tidak cocok. */
    fun parse(bytes: ByteArray): Doc? {
        if (bytes.size < 3) return null
        return try {
            val r = Reader(bytes)
            if (r.getByte() != VERSION) return null
            val nSeg = r.getShort()
            if (nSeg < 0) return null
            val segments = ArrayList<Segment>(nSeg)
            repeat(nSeg) {
                var name = r.getString()
                if (name.isEmpty()) name = "default"
                val marker = r.getByte()
                val shorts = readEntries(r, Kind.SHORT)
                val strings = readEntries(r, Kind.STRING)
                val longs = readEntries(r, Kind.LONG)
                @Suppress("UNCHECKED_CAST")
                segments.add(
                    Segment(
                        name, marker,
                        shorts as List<Pair<String, Int>>,
                        strings as List<Pair<String, String>>,
                        longs as List<Pair<String, Int>>,
                    )
                )
            }
            val footer = r.getString()
            if (r.pos != bytes.size) return null
            Doc(segments, footer)
        } catch (e: Exception) {
            null
        }
    }

    private fun readEntries(r: Reader, kind: Kind): List<Pair<String, Any>> {
        val n = r.getLong()
        if (n < 0) throw IllegalStateException("jumlah entri negatif")
        // Tiap entri minimal 2 byte panjang kunci + ukuran nilai.
        val minPer = when (kind) {
            Kind.SHORT -> 4
            Kind.STRING -> 4
            Kind.LONG -> 6
        }
        if (n > (Int.MAX_VALUE / minPer)) throw IllegalStateException("jumlah entri mustahil")
        val out = ArrayList<Pair<String, Any>>()
        repeat(n) {
            val key = r.getString()
            val value: Any = when (kind) {
                Kind.SHORT -> r.getShort()
                Kind.STRING -> r.getString()
                Kind.LONG -> r.getLong()
            }
            out.add(key to value)
        }
        return out
    }

    fun isHybridFile(bytes: ByteArray): Boolean = parse(bytes) != null

    /**
     * Rakit ulang file dari dokumen + daftar teks nilai editor
     * (urutan traversal: per segmen shorts, strings, longs —
     * sama dengan urutan entri di SaveFile). Angka di luar
     * rentang tipenya ditolak (lempar IllegalStateException).
     */
    fun build(doc: Doc, values: List<String>): ByteArray =
        build(doc, values, emptyList())

    /**
     * Varian dengan operasi terstruktur tertahan ([Op]) —
     * pola yang sama seperti SubwaySave: nilai editor
     * diterapkan lebih dulu ([applyValues]), lalu operasi
     * diterapkan ke dokumen hasil ([applyOps]), terakhir
     * diserialisasi ([serialize]). Kunci terkunci
     * ([isLockedKey]) yang nilainya berubah DITOLAK di sini
     * (gerbang build, bukan hanya kunci tampilan).
     */
    fun build(doc: Doc, values: List<String>, ops: List<Op>): ByteArray {
        validateLockedUnchanged(doc, values)
        return serialize(applyOps(applyValues(doc, values), ops))
    }

    /** Serialisasi dokumen apa adanya (tanpa substitusi nilai). */
    fun serialize(doc: Doc): ByteArray {
        val w = Writer()
        w.putByte(VERSION)
        w.putShort(doc.segments.size)
        for (seg in doc.segments) {
            w.putString(seg.name)
            w.putByte(seg.marker)
            w.putLong(seg.shorts.size)
            for ((key, v) in seg.shorts) {
                w.putString(key)
                w.putShort(v)
            }
            w.putLong(seg.strings.size)
            for ((key, v) in seg.strings) {
                w.putString(key)
                w.putString(v)
            }
            w.putLong(seg.longs.size)
            for ((key, v) in seg.longs) {
                w.putString(key)
                w.putLong(v)
            }
        }
        w.putString(doc.footer)
        return w.toByteArray()
    }

    /**
     * Terapkan daftar teks nilai editor ke dokumen (urutan
     * traversal sama seperti [build] lama) dan kembalikan
     * dokumen BARU; dokumen asal tidak diubah. Validasi
     * rentang/angka persis perilaku build lama.
     */
    fun applyValues(doc: Doc, values: List<String>): Doc {
        require(values.size == doc.entryCount) {
            "jumlah nilai ${values.size} != jumlah entri ${doc.entryCount}"
        }
        var idx = 0
        val segments = doc.segments.map { seg ->
            val shorts = seg.shorts.map { (key, _) ->
                val text = values[idx++].trim()
                val v = text.toIntOrNull()
                    ?: throw IllegalStateException("Nilai short '$key' bukan angka: $text")
                if (v !in -32768..32767) {
                    throw IllegalStateException("Nilai short '$key' di luar rentang int16: $v")
                }
                key to v
            }
            val strings = seg.strings.map { (key, _) -> key to values[idx++] }
            val longs = seg.longs.map { (key, _) ->
                val text = values[idx++].trim()
                val v = text.toIntOrNull()
                    ?: throw IllegalStateException("Nilai long '$key' bukan angka: $text")
                key to v
            }
            Segment(seg.name, seg.marker, shorts, strings, longs)
        }
        return Doc(segments, doc.footer)
    }

    // ---------------------------------------------------------------
    // Kunci terkunci (delta editor, APP_DELTA butir 6 +
    //  1.3): penghitung id unik lokal — mengubahnya
    // menimbulkan tabrakan id PERMANEN. Ditambah PLAYER_ALIVE
    // (APP_DELTA butir 2: hanya-baca). Terkunci di UI (readOnly)
    // DAN ditolak di build lewat [validateLockedUnchanged];
    // operasi terstruktur juga menolak menyentuhnya.
    // ---------------------------------------------------------------

    private val ITERATOR_KEYS = setOf(
        "bandit_camp_id_iterator",
        "unique_id_iterator_new",
        "n_recycled_unique_ids",
    )
    private const val RECYCLED_PREFIX = "recycled_unique_id_"

    /** True bila [key] adalah penghitung id (blacklist cloud general). */
    fun isIteratorKey(key: String): Boolean =
        key in ITERATOR_KEYS || key.startsWith(RECYCLED_PREFIX)

    /** True bila [key] terkunci hanya-lihat (iterator id + PLAYER_ALIVE). */
    fun isLockedKey(key: String): Boolean =
        isIteratorKey(key) || key == "PLAYER_ALIVE"

    /**
     * Gerbang build: nilai editor untuk kunci terkunci harus
     * sama persis dengan nilai dokumen; selain itu lempar
     * IllegalStateException. [values] mengikuti urutan
     * traversal yang sama seperti [build].
     */
    fun validateLockedUnchanged(doc: Doc, values: List<String>) {
        require(values.size == doc.entryCount) {
            "jumlah nilai ${values.size} != jumlah entri ${doc.entryCount}"
        }
        var idx = 0
        for (seg in doc.segments) {
            for ((key, v) in seg.shorts) {
                val text = values[idx++]
                if (isLockedKey(key) && text.trim() != v.toString()) {
                    throw IllegalStateException(
                        "Kunci terkunci '$key' tidak boleh diubah (penghitung id / penanda hidup)"
                    )
                }
            }
            for ((key, v) in seg.strings) {
                val text = values[idx++]
                if (isLockedKey(key) && text != v) {
                    throw IllegalStateException(
                        "Kunci terkunci '$key' tidak boleh diubah (penghitung id / penanda hidup)"
                    )
                }
            }
            for ((key, v) in seg.longs) {
                val text = values[idx++]
                if (isLockedKey(key) && text.trim() != v.toString()) {
                    throw IllegalStateException(
                        "Kunci terkunci '$key' tidak boleh diubah (penghitung id / penanda hidup)"
                    )
                }
            }
        }
    }

    // ---------------------------------------------------------------
    // Katalog :
    // spesies 127 = 57 Default + 70 Premium (daftar toko per
    // paket); perk 33 dari "(Auto Gen) Perks List"; rumah 13 +
    // struktur kustom 12 dari VENDOR_Houses / VENDOR_Custom
    // Structures (harga dalam gems).
    // ---------------------------------------------------------------

    val SPECIES_DEFAULT: List<String> = listOf(
        "alligator", "ant", "bat", "bear", "beaver", "bunny", "camel",
        "cheeseburger", "chicken", "chimpanzee", "crab", "dolphin", "duck",
        "dwarf", "elephant", "fork", "frog", "giraffe", "goat", "goose",
        "gorilla", "guitar", "hippo", "horse", "human", "kangaroo", "lion",
        "moose", "narwhal", "octopus", "ostrich", "owl", "pig", "polarBear",
        "poodle", "pufferfish", "racoon", "rhino", "salmon", "santa",
        "scorpion", "seahorse", "shark", "sloth", "snail", "snake", "spider",
        "squirrel", "starfish", "stingray", "tiger", "trex", "turtle",
        "walrus", "wasp", "wolf", "yeti",
    )

    val SPECIES_PREMIUM: List<String> = listOf(
        // Animal Pack (Birds)
        "crow", "seagull", "hummingbird", "vulture", "peacock",
        // Animal Pack (Bugs)
        "butterfly", "caterpillar", "ladybug", "mantis", "cockroach",
        // Animal Pack (Cute 1)
        "alpaca", "unicorn", "red panda", "fox", "mouse",
        // Animal Pack (Cute 2)
        "chinchilla", "gecko", "hedgehog", "manatee", "puffin",
        // Animal Pack (Dogs)
        "chihuahua", "pug", "shiba inu", "great dane", "corgi",
        // Animal Pack (Food 1)
        "avocado", "pumpkin", "corn", "carrot", "asparagus",
        // Animal Pack (Food 2)
        "banana", "pineapple", "cookie", "cupcake", "watermelon",
        // Animal Pack (Food 3)
        "hotdog", "frenchfries", "doughnut", "pizza", "chickenwing",
        // Animal Pack (Jungle)
        "orangutan", "baboon", "chameleon", "panther", "macaw",
        // Animal Pack (Mix 1)
        "cow", "raptor", "komodoDragon", "skunk", "panda",
        // Animal Pack (Mix 2)
        "kitten", "astronaut", "devil", "tree", "slide",
        // Animal Pack (Mix 3)
        "dragon", "flamingo", "grasshopper", "fly", "eagle",
        // Animal Pack (People)
        "politician", "ninja", "influencer", "angel", "samurai",
        // Animal Pack (Vehicles)
        "bicycle", "garbagetruck", "helicopter", "airplane", "car",
    )

    /** Semua spesies yang dikenal game (127) — Default lalu Premium. */
    val ALL_SPECIES: List<String> = SPECIES_DEFAULT + SPECIES_PREMIUM

    /** Id perk lengkap (dengan awalan "perk_"), 33 dari Perks List game. */
    val PERK_IDS: List<String> = listOf(
        "perk_charm", "perk_cleanse", "perk_cockroach_squish", "perk_dash",
        "perk_defensive_shell", "perk_disguise", "perk_eagle_eye",
        "perk_fireball", "perk_fire_storm", "perk_forceful_push",
        "perk_freeze", "perk_ghost", "perk_giant", "perk_healing_touch",
        "perk_ignite", "perk_ink_cannon", "perk_lightning",
        "perk_poison_sting", "perk_pollinator", "perk_rage", "perk_ram",
        "perk_rejuvenate", "perk_screech", "perk_shrink", "perk_sprint",
        "perk_sticky_web", "perk_summon_bandits", "perk_summon_big_momma",
        "perk_summon_pack", "perk_tail_slap", "perk_toxic_plume",
        "perk_vampire", "perk_weaken",
    )

    /** Slot perk yang dibaca game (field perk_slot_A / perk_slot_B). */
    val PERK_SLOTS: List<String> = listOf("A", "B")

    /** Rumah vendor: nama item -> harga gems (VENDOR_Houses). */
    val HOUSES: List<Pair<String, Int>> = listOf(
        "Shack" to 23, "Igloo" to 26, "Tent" to 240, "Mansion" to 1040,
        "Windmill" to 1916, "Warehouse" to 3422, "Underground Room" to 4996,
        "Upstairs Room" to 4996, "Magic Bean" to 5000, "Spooky Well" to 5000,
        "Castle" to 5146, "Underground Room (Auto Teleport)" to 6170,
        "Personal Mine" to 27999,
    )

    /** Struktur kustom vendor: nama item -> harga gems. */
    val STRUCTURES: List<Pair<String, Int>> = listOf(
        "Dirt Path" to 0, "Stick" to 3, "Wood Rails" to 4,
        "Cobblestone Path" to 5, "Palisade Wall" to 8, "Stone Bricks" to 10,
        "Stone Ore" to 10, "Hedge Wall" to 11, "Low Stone Wall" to 23,
        "Tall Stone Wall" to 34, "Wooden Gate" to 119, "Bouncy Floor" to 155,
    )

    // ---------------------------------------------------------------
    // Transformasi dokumen (immutable): set-atau-sisip entri
    // meniru seg_set tool Python — kunci yang sudah ada diganti
    // DI TEMPAT (posisi dipertahankan), kunci baru disisipkan
    // di AKHIR kelompoknya. Urutan ini menentukan byte hasil.
    // ---------------------------------------------------------------

    private fun Segment.withShort(key: String, value: Int): Segment {
        val list = shorts.toMutableList()
        val i = list.indexOfFirst { it.first == key }
        if (i >= 0) list[i] = key to value else list.add(key to value)
        return Segment(name, marker, list, strings, longs)
    }

    private fun Segment.withString(key: String, value: String): Segment {
        val list = strings.toMutableList()
        val i = list.indexOfFirst { it.first == key }
        if (i >= 0) list[i] = key to value else list.add(key to value)
        return Segment(name, marker, shorts, list, longs)
    }

    private fun Segment.withLong(key: String, value: Int): Segment {
        val list = longs.toMutableList()
        val i = list.indexOfFirst { it.first == key }
        if (i >= 0) list[i] = key to value else list.add(key to value)
        return Segment(name, marker, shorts, strings, list)
    }

    private fun Doc.withSegment(
        name: String,
        transform: (Segment) -> Segment,
    ): Doc {
        val i = segments.indexOfFirst { it.name == name }
        val out = segments.toMutableList()
        if (i >= 0) {
            out[i] = transform(out[i])
        } else {
            out.add(transform(Segment(name, SEGMENT_MARKER, emptyList(), emptyList(), emptyList())))
        }
        return Doc(out, footer)
    }

    fun segmentOrNull(doc: Doc, name: String): Segment? =
        doc.segments.firstOrNull { it.name == name }

    fun getShort(doc: Doc, segment: String, key: String): Int? =
        segmentOrNull(doc, segment)?.shorts?.firstOrNull { it.first == key }?.second

    fun getLong(doc: Doc, segment: String, key: String): Int? =
        segmentOrNull(doc, segment)?.longs?.firstOrNull { it.first == key }?.second

    fun getString(doc: Doc, segment: String, key: String): String? =
        segmentOrNull(doc, segment)?.strings?.firstOrNull { it.first == key }?.second

    // ---------------------------------------------------------------
    // Codec item terkode (TERBUKTI dari objek chunk save asli —
    //  2.4): item = kantong kunci-nilai datar di
    // satu segmen dengan awalan P. Urutan tulis encode meniru
    // hybrid_save_tool.encode_item PERSIS: P_n_shorts lebih
    // dulu, lalu per entri kunci (kelompok strings) dan nilai
    // (kelompok tipenya) berseling, lalu P_n_strings, dst.
    // ---------------------------------------------------------------

    class Item(
        val shorts: Map<String, Int>,
        val strings: Map<String, String>,
        val longs: Map<String, Int>,
    )

    fun encodeItem(
        seg: Segment,
        prefix: String,
        shorts: List<Pair<String, Int>>,
        strings: List<Pair<String, String>>,
        longs: List<Pair<String, Int>>,
    ): Segment {
        var s = seg.withShort("${prefix}_n_shorts", shorts.size)
        for ((j, kv) in shorts.withIndex()) {
            s = s.withString("${prefix}_short${j}_key", kv.first)
            s = s.withShort("${prefix}_short${j}_value", kv.second)
        }
        s = s.withShort("${prefix}_n_strings", strings.size)
        for ((j, kv) in strings.withIndex()) {
            s = s.withString("${prefix}_string${j}_key", kv.first)
            s = s.withString("${prefix}_string${j}_value", kv.second)
        }
        s = s.withShort("${prefix}_n_longs", longs.size)
        for ((j, kv) in longs.withIndex()) {
            s = s.withString("${prefix}_long${j}_key", kv.first)
            s = s.withLong("${prefix}_long${j}_value", kv.second)
        }
        return s
    }

    /** Baca balik item terkode; null bila awalan bukan item utuh. */
    fun decodeItem(seg: Segment, prefix: String): Item? {
        val nStrings = seg.shorts.firstOrNull { it.first == "${prefix}_n_strings" }
            ?.second ?: return null
        fun shortOf(k: String): Int? = seg.shorts.firstOrNull { it.first == k }?.second
        fun stringOf(k: String): String? = seg.strings.firstOrNull { it.first == k }?.second
        fun longOf(k: String): Int? = seg.longs.firstOrNull { it.first == k }?.second
        val shorts = LinkedHashMap<String, Int>()
        for (j in 0 until (shortOf("${prefix}_n_shorts") ?: 0)) {
            val k = stringOf("${prefix}_short${j}_key") ?: continue
            shorts[k] = shortOf("${prefix}_short${j}_value") ?: continue
        }
        val strings = LinkedHashMap<String, String>()
        for (j in 0 until nStrings) {
            val k = stringOf("${prefix}_string${j}_key") ?: continue
            strings[k] = stringOf("${prefix}_string${j}_value") ?: continue
        }
        val longs = LinkedHashMap<String, Int>()
        for (j in 0 until (shortOf("${prefix}_n_longs") ?: 0)) {
            val k = stringOf("${prefix}_long${j}_key") ?: continue
            longs[k] = longOf("${prefix}_long${j}_value") ?: continue
        }
        return Item(shorts, strings, longs)
    }

    /** Jumlah companion aktif pada dokumen active_companions. */
    fun companionCount(doc: Doc): Int =
        getShort(doc, "default", "n_entries") ?: 0

    /**
     * shack_id terbesar di seluruh objek semua segmen chunk
     * (0 bila tidak ada). Dipakai resep tambah bangunan:
     * shack_id baru = maks + 1 — dihitung LOKAL dari berkas
     * chunk; penghitung id di berkas general TIDAK disentuh.
     */
    fun maxShackId(doc: Doc): Int {
        var best = 0
        for (seg in doc.segments) {
            for ((key, n) in seg.shorts) {
                if (!key.endsWith("_numObjects")) continue
                val tile = key.removeSuffix("_numObjects")
                for (i in 0 until n) {
                    val item = decodeItem(seg, "$tile,$i") ?: continue
                    val id = item.longs["shack_id"] ?: continue
                    if (id > best) best = id
                }
            }
        }
        return best
    }

    // ---------------------------------------------------------------
    // Operasi terstruktur tertahan (pola SubwaySave.Op) —
    // diterapkan [applyOps] saat build. Semua operasi
    // fail-closed: target terkunci / di luar katalog / segmen
    // bangunan tidak ada -> IllegalStateException.
    // ---------------------------------------------------------------

    sealed class Op {
        /** Set/sisip entri SHORT pada segmen (mis. GEMS di general_). */
        class SetShort(val segment: String, val key: String, val value: Int) : Op()

        /** Set/sisip entri LONG pada segmen (mis. new_playerLevel). */
        class SetLong(val segment: String, val key: String, val value: Int) : Op()

        /** Set/sisip entri STRING pada segmen (mis. parent0/parent1). */
        class SetString(val segment: String, val key: String, val value: String) : Op()

        /**
         * Tambah hewan pendamping ke berkas active_companions
         * (resep TERBUKTI dari kode: n_entries + item
         * companion_{i}, item_id "Companion").
         */
        class AddCompanion(
            val speciesA: String,
            val speciesB: String,
            val name: String,
            val level: Int,
        ) : Op()

        /** Pasang perk ke slot (string perk_slot_<slot> di berkas perks). */
        class SetPerkSlot(val slot: String, val perkId: String) : Op()

        /**
         * PERCOBAAN (INDIKASI KUAT): sisip objek bangunan/
         * struktur sebagai objek chunk baru pada ubin
         * (tileX, tileZ) segmen chunk [segment]; rumah
         * membawa shack_id baru = maks + 1 lokal.
         */
        class AddBuilding(
            val segment: String,
            val tileX: Int,
            val tileZ: Int,
            val itemId: String,
            val house: Boolean,
        ) : Op()
    }

    fun applyOps(doc: Doc, ops: List<Op>): Doc {
        var out = doc
        for (op in ops) {
            out = when (op) {
                is Op.SetShort -> {
                    requireUnlocked(op.key)
                    if (op.value !in -32768..32767) {
                        throw IllegalStateException(
                            "Nilai short '${op.key}' di luar rentang int16: ${op.value}"
                        )
                    }
                    out.withSegment(op.segment) { it.withShort(op.key, op.value) }
                }
                is Op.SetLong -> {
                    requireUnlocked(op.key)
                    out.withSegment(op.segment) { it.withLong(op.key, op.value) }
                }
                is Op.SetString -> {
                    requireUnlocked(op.key)
                    out.withSegment(op.segment) { it.withString(op.key, op.value) }
                }
                is Op.AddCompanion -> applyAddCompanion(out, op)
                is Op.SetPerkSlot -> {
                    if (op.slot !in PERK_SLOTS) {
                        throw IllegalStateException("Slot perk tidak dikenal: ${op.slot}")
                    }
                    if (op.perkId !in PERK_IDS) {
                        throw IllegalStateException("Perk di luar katalog: ${op.perkId}")
                    }
                    out.withSegment("default") {
                        it.withString("perk_slot_${op.slot}", op.perkId)
                    }
                }
                is Op.AddBuilding -> applyAddBuilding(out, op)
            }
        }
        return out
    }

    private fun requireUnlocked(key: String) {
        if (isLockedKey(key)) {
            throw IllegalStateException("Kunci terkunci '$key' tidak boleh diubah operasi")
        }
    }

    private fun applyAddCompanion(doc: Doc, op: Op.AddCompanion): Doc {
        if (op.speciesA !in ALL_SPECIES || op.speciesB !in ALL_SPECIES) {
            throw IllegalStateException(
                "Spesies companion di luar katalog: ${op.speciesA} / ${op.speciesB}"
            )
        }
        if (op.level < 1) {
            throw IllegalStateException("Level companion harus >= 1: ${op.level}")
        }
        val n = companionCount(doc)
        val withItem = doc.withSegment("default") { seg ->
            encodeItem(
                seg, "companion_$n",
                shorts = emptyList(),
                strings = listOf(
                    "item_id" to "Companion",
                    "creature_A" to op.speciesA,
                    "creature_B" to op.speciesB,
                    "name" to op.name,
                    "combat_name" to op.name,
                ),
                longs = listOf(
                    "level" to op.level,
                    "curr_exp" to 0,
                    "next_exp" to 100,
                ),
            )
        }
        return withItem.withSegment("default") { it.withShort("n_entries", n + 1) }
    }

    private fun applyAddBuilding(doc: Doc, op: Op.AddBuilding): Doc {
        val catalog = if (op.house) HOUSES else STRUCTURES
        if (catalog.none { it.first == op.itemId }) {
            throw IllegalStateException(
                "Bangunan di luar katalog ${if (op.house) "rumah" else "struktur"}: ${op.itemId}"
            )
        }
        if (op.tileX !in 0..9 || op.tileZ !in 0..9) {
            throw IllegalStateException(
                "Koordinat ubin di luar kisi chunk 0..9: ${op.tileX},${op.tileZ}"
            )
        }
        val seg = segmentOrNull(doc, op.segment)
            ?: throw IllegalStateException("Segmen chunk tidak ada di berkas: ${op.segment}")
        val tile = "${op.tileX},${op.tileZ}"
        val n = seg.shorts.firstOrNull { it.first == "${tile}_numObjects" }?.second ?: 0
        val prefix = "$tile,$n"
        val strings = listOf("item_id" to op.itemId)
        val longs = if (op.house) {
            listOf("shack_id" to (maxShackId(doc) + 1))
        } else {
            emptyList()
        }
        return doc.withSegment(op.segment) { s ->
            var out = encodeItem(s, prefix, emptyList(), strings, longs)
            out = out.withShort("${prefix}_rot", 0)
            out = out.withShort("${tile}_numObjects", n + 1)
            out
        }
    }
}
