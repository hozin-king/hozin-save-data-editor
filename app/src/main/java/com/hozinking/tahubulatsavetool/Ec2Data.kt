package com.hozinking.tahubulatsavetool

import org.json.JSONArray
import org.json.JSONObject

/**
 * Editor terstruktur Epic Conquest 2 (com.GacoGames.EC2) v3.2.1 —
 * v1.44.0. Murni (org.json saja, bisa diuji JVM), beroperasi di atas
 * TEKS nilai PlayerPrefs yang sudah ter-decrypt oleh [Ec2Save];
 * hasilnya ditahan sebagai editedText entri oleh MainActivity dan
 * ditulis lewat jalur simpan EC2 yang lama (trailer dipertahankan).
 *
 * Peta penyimpanan NYATA v3.2.1 :
 * - [KEY_PROFILE] = JSON User lengkap (gold, ruby, premiumUser,
 *  eventExclusiveItems...).
 * - [KEY_HERO] = {"heroes": daftar HeroData} (LEVEL/EXP/STR/INT/
 *  DEX/AGI/VIT per hero; TIDAK ada cermin current* di 3.2.1).
 * - Inventaris per kategori = array ItemInstance polos di
 *  EC2_INVENTORY_EQ/MATS/CONSUM/KEYS/RUNES/PETS.
 * - [KEY_CLOUD] = bundel cloud EC2_CLOUD_ALL_DATA yang dicerminkan
 *  lokal: userData == PROFILE, heroesData == HERO, array
 *  inventaris == kunci kategorinya. SETIAP edit di sini WAJIB
 *  menulis kunci manajer DAN cermin cloud-nya sekaligus.
 *
 * Ruby: field pristineRuby/pristineLedgerSequence TIDAK ada di
 * JSON lokal sama sekali (0 kemunculan di sampel) — keduanya hanya
 * kunci data PlayFab di server. Jadi editor TIDAK menyuntikkan
 * field pristine apa pun (game sendiri tidak menulisnya lokal);
 * edit ruby hanya mengubah `ruby` di dua lapis di atas dan WAJIB
 * lewat dialog peringatan terkeras di MainActivity.
 *
 * Premium (premiumUser/bought*) TIDAK disentuh modul ini sama
 * sekali: terikat receipt PlayFab.
 */
object Ec2Data {

    const val KEY_PROFILE = "EC2_PROFILE_NEW"
    const val KEY_CLOUD = "EC2_CLOUD_ALL_DATA"
    const val KEY_HERO = "EC2_HERO_NEW"

    /** Kategori katalog -> kunci prefs inventaris kategori itu. */
    val CATEGORY_PREFS: Map<String, String> = mapOf(
        "equipments" to "EC2_INVENTORY_EQ",
        "materials" to "EC2_INVENTORY_MATS",
        "consumables" to "EC2_INVENTORY_CONSUM",
        "keys" to "EC2_INVENTORY_KEYS",
        "runes" to "EC2_INVENTORY_RUNES",
        "pets" to "EC2_INVENTORY_PETS",
    )

    /** Kategori katalog -> nama array cermin di EC2_CLOUD_ALL_DATA. */
    val CATEGORY_CLOUD: Map<String, String> = mapOf(
        "equipments" to "equipments",
        "materials" to "materials",
        "consumables" to "consumables",
        "keys" to "keyItems",
        "runes" to "runeItems",
        "pets" to "petItems",
    )

    /** Field stat hero yang bisa diedit (urutan tampil). */
    val HERO_FIELDS = listOf("LEVEL", "EXP", "STR", "INT", "DEX", "AGI", "VIT")

    /** Batas instans equipment baru per aksi tambah (anti-salah-ketik). */
    const val MAX_NEW_INSTANCES = 20

    /** Satu baris katalog item (aset ec2_items.txt). */
    data class ItemDef(
        val id: String,
        val name: String,
        val category: String,
        val exclusive: Boolean,
        val rarity: Int,
    )

    /** Parse aset katalog: id<TAB>nama<TAB>kategori<TAB>eksklusif<TAB>rarity. */
    fun parseCatalog(text: String): List<ItemDef> {
        val out = ArrayList<ItemDef>()
        for (line in text.lineSequence()) {
            val t = line.trim()
            if (t.isEmpty() || t.startsWith("#")) continue
            val p = t.split('\t')
            if (p.size < 5) continue
            val cat = p[2].trim()
            if (cat !in CATEGORY_PREFS) continue
            out += ItemDef(
                p[0].trim(), p[1].trim(), cat,
                p[3].trim() == "1", p[4].trim().toIntOrNull() ?: 0,
            )
        }
        return out
    }

    /**
     * ItemInstance baru persis bentuk sampel asli: urutan field
     * id, enhancementLevel, currentEXP (0.0), currentRarity,
     * randomStat (null), fixedStats [], socketStats [], quantity,
     * seed 0.
     */
    fun newInstance(def: ItemDef, quantity: Int): JSONObject {
        val o = JSONObject()
        o.put("id", def.id)
        o.put("enhancementLevel", 0)
        o.put("currentEXP", 0.0)
        o.put("currentRarity", def.rarity)
        o.put("randomStat", JSONObject.NULL)
        o.put("fixedStats", JSONArray())
        o.put("socketStats", JSONArray())
        o.put("quantity", quantity)
        o.put("seed", 0)
        return o
    }

    private fun parseObject(text: String): JSONObject? =
        try { JSONObject(text) } catch (e: Exception) { null }

    private fun parseArray(text: String): JSONArray? =
        try { JSONArray(text) } catch (e: Exception) { null }

    /** Salinan dalam via teks (org.json tidak punya deep-copy). */
    private fun deepCopy(o: JSONObject): JSONObject = JSONObject(o.toString())
    private fun deepCopy(a: JSONArray): JSONArray = JSONArray(a.toString())

    // ---------- User: gold & ruby (dua lapis) ----------

    /** Nilai gold/ruby efektif dari teks PROFILE (null bila tak terbaca). */
    fun wallet(profileText: String): Pair<Long, Long>? {
        val p = parseObject(profileText) ?: return null
        if (!p.has("gold") || !p.has("ruby")) return null
        return p.optLong("gold") to p.optLong("ruby")
    }

    /**
     * Tulis field User yang sama di PROFILE + cermin
     * cloud.userData. Mengembalikan (teksProfileBaru, teksCloudBaru)
     * atau null bila struktur tidak dikenal (fail-closed).
     */
    private fun setUserField(
        profileText: String, cloudText: String, field: String, value: Long,
    ): Pair<String, String>? {
        val p = parseObject(profileText) ?: return null
        val c = parseObject(cloudText) ?: return null
        val ud = c.optJSONObject("userData") ?: return null
        if (!p.has(field) || !ud.has(field)) return null
        p.put(field, value)
        ud.put(field, value)
        return p.toString() to c.toString()
    }

    fun setGold(profileText: String, cloudText: String, value: Long) =
        setUserField(profileText, cloudText, "gold", value)

    fun setRuby(profileText: String, cloudText: String, value: Long) =
        setUserField(profileText, cloudText, "ruby", value)

    // ---------- Hero: stat (dua lapis) ----------

    /** Ringkasan hero untuk pemilih: "Hero 1 — Level 11". */
    fun heroSummaries(heroText: String): List<String>? {
        val h = parseObject(heroText) ?: return null
        val arr = h.optJSONArray("heroes") ?: return null
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val hero = arr.optJSONObject(i) ?: return null
            out += "Hero ${hero.optInt("HERO", i + 1)} — Level ${hero.optInt("LEVEL", 0)}"
        }
        return out
    }

    /** Nilai stat hero ke-[index] saat ini (semua HERO_FIELDS). */
    fun heroStats(heroText: String, index: Int): Map<String, Long>? {
        val h = parseObject(heroText) ?: return null
        val arr = h.optJSONArray("heroes") ?: return null
        val hero = arr.optJSONObject(index) ?: return null
        val out = LinkedHashMap<String, Long>()
        for (f in HERO_FIELDS) out[f] = hero.optLong(f, 0)
        return out
    }

    /**
     * Tulis stat hero ke-[index] di HERO + cermin cloud.heroesData
     * (objek yang sama persis di sampel). Null bila gagal.
     */
    fun setHeroStats(
        heroText: String, cloudText: String, index: Int,
        stats: Map<String, Long>,
    ): Pair<String, String>? {
        val h = parseObject(heroText) ?: return null
        val c = parseObject(cloudText) ?: return null
        val heroes = h.optJSONArray("heroes") ?: return null
        val cHeroes = c.optJSONObject("heroesData")?.optJSONArray("heroes")
            ?: return null
        val hero = heroes.optJSONObject(index) ?: return null
        val cHero = cHeroes.optJSONObject(index) ?: return null
        for ((f, v) in stats) {
            if (f !in HERO_FIELDS) return null
            hero.put(f, v)
            cHero.put(f, v)
        }
        return h.toString() to c.toString()
    }

    // ---------- Inventaris: tambah item (dua lapis) ----------

    /**
     * Tambah item ke array kategori (teks prefs) + array cermin
     * cloud. Kategori stackable (bukan equipments): gabung ke
     * instans se-id yang ada (quantity ditambah, field lain
     * dipertahankan). equipments: tambah [qty] instans baru
     * (quantity 1 per instans, dibatasi MAX_NEW_INSTANCES).
     * Mengembalikan (teksInvBaru, teksCloudBaru) atau null.
     */
    fun addItem(
        invText: String, cloudText: String, def: ItemDef, qty: Int,
    ): Pair<String, String>? {
        if (qty <= 0) return null
        val cloudKey = CATEGORY_CLOUD[def.category] ?: return null
        val inv = parseArray(invText) ?: return null
        val c = parseObject(cloudText) ?: return null
        val cArr = c.optJSONArray(cloudKey) ?: return null
        if (def.category == "equipments") {
            val n = minOf(qty, MAX_NEW_INSTANCES)
            repeat(n) {
                inv.put(newInstance(def, 1))
                cArr.put(newInstance(def, 1))
            }
        } else {
            mergeStack(inv, def, qty)
            mergeStack(cArr, def, qty)
        }
        return inv.toString() to c.toString()
    }

    private fun mergeStack(arr: JSONArray, def: ItemDef, qty: Int) {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id") == def.id) {
                o.put("quantity", o.optInt("quantity", 1) + qty)
                return
            }
        }
        arr.put(newInstance(def, qty))
    }

    /** Id eksklusif yang sudah tercatat di PROFILE (list kosong bila null/absen). */
    fun exclusiveIds(profileText: String): List<String>? {
        val p = parseObject(profileText) ?: return null
        val arr = p.optJSONArray("eventExclusiveItems") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) out += arr.optString(i)
        return out
    }

    /**
     * Catat id ke eventExclusiveItems di PROFILE + cermin
     * cloud.userData (null -> array baru; tidak menggandakan).
     * Mengembalikan (teksProfileBaru, teksCloudBaru) atau null.
     * ItemInstance-nya sendiri ditambahkan lewat [addItem].
     */
    fun addExclusiveId(
        profileText: String, cloudText: String, id: String,
    ): Pair<String, String>? {
        val p = parseObject(profileText) ?: return null
        val c = parseObject(cloudText) ?: return null
        val ud = c.optJSONObject("userData") ?: return null
        ensureExclusive(p, id)
        ensureExclusive(ud, id)
        return p.toString() to c.toString()
    }

    private fun ensureExclusive(user: JSONObject, id: String) {
        var arr = user.optJSONArray("eventExclusiveItems")
        if (arr == null) {
            arr = JSONArray()
            user.put("eventExclusiveItems", arr)
        }
        for (i in 0 until arr.length()) {
            if (arr.optString(i) == id) return
        }
        arr.put(id)
    }
}
