package com.hozinking.tahubulatsavetool

import org.json.JSONArray
import org.json.JSONObject

/**
 * Editor lapis berkas Epic Conquest 2 (com.GacoGames.EC2) v3.2.1 —
 * v1.45.0. Murni (org.json, bisa diuji
 * JVM), beroperasi pada berkas jurnal profil offline di folder
 * offline-saves pada penyimpanan eksternal game
 * (Android/data/com.GacoGames.EC2/files/offline-saves).
 *
 * Format (terverifikasi pada sampel asli):
 * - Jurnal inilah SUMBER MUAT game v3.2.1 — PlayerPrefs hanya
 *  snapshot keluaran yang ditulis ulang game dari profil ini
 *.
 *  Nama berkas = SHA-256 hex dari AccountId, ekstensi.json,
 *  ditemani.json.bak (salinan penulisan sebelumnya) dan folder
 *  legacy-recovery (jurnal benih kosong).
 * - TIDAK ada enkripsi XOR di lapis ini (dugaan lama
 *  soal enkripsi gugur oleh sampel): berkas luar adalah
 *  objek Json + Checksum; Checksum = SHA-256 hex dari string
 *  Json (UTF-8). String Json adalah amplop berisi Format,
 *  AccountId, DeviceId, LoginMethod, DisplayName, Version,
 *  Baseline, Latest, PendingJson, Pending, PendingVersion,
 *  Conflict, ConflictVersion.
 * - Baseline = snapshot terakhir yang diakui cloud; Latest =
 *  state lokal terkini yang dimuat game. Keduanya berisi Data
 *  (peta kunci cloud ke string JSON), Playtime, Fingerprint.
 *  Data hanya 9 kunci; state permainan lengkap ada di nilai
 *  EC2_CLOUD_ALL_DATA (bundel userData, heroesData, dan array
 *  inventaris) — satu sumber per datum, tanpa cermin kedua.
 * - Fingerprint = nilai turunan kanonis dari Data
 *  (resepnya di inti amplop — Ec2EnvelopeCore,
 *  badannya tidak di-commit, push108 lapis 2).
 *
 * Strategi byte-identik: build TIDAK menserialkan ulang amplop.
 * Ia membedah string Json asli (mencari rentang nilai string
 * bundel di Latest.Data dan rentang Fingerprint di Latest),
 * mengganti tepat dua nilai itu, lalu menghitung ulang Checksum.
 * Semua byte lain — Baseline, urutan kunci, gaya float amplop —
 * dipertahankan persis. Bundel yang diedit diserialkan dengan
 * penulis JSON modul ini (urutan kunci sisipan dipertahankan,
 * float gaya repr terpendek ala Python/JsonUtility).
 *
 * Fail-closed: parse menjalankan verifikasi mandiri atas data
 * nyata pengguna — checksum cocok, Fingerprint hasil regenerasi
 * sama dengan yang tersimpan, penulisan ulang bundel tanpa
 * ubahan sama dengan string aslinya, dan rakit ulang tanpa edit
 * sama dengan berkas aslinya. Bila satu saja gagal, Doc tetap
 * terbuka sebagai hanya-lihat (verified = false) dan
 * MainActivity menolak semua tombol edit jurnal.
 *
 * EC2_SUS (pelacak anti-cheat di Data) TIDAK pernah disentuh
 * modul ini; ruby tetap di balik dialog peringatan terkeras di
 * MainActivity. Premium tidak disentuh sama sekali.
 */
object Ec2Journal {

    const val BUNDLE_KEY = "EC2_CLOUD_ALL_DATA"

    /** Kunci entri SaveFile untuk info jurnal (hanya-lihat). */
    const val ENTRY_INFO = "ec2journal/info"

    /** Kunci entri SaveFile untuk teks bundel Latest (yang diedit tombol). */
    const val ENTRY_BUNDLE = "ec2journal/bundle"

    class Doc(
        /** Teks berkas utuh apa adanya (basis bedah string). */
        val originalText: String,
        val accountId: String,
        val displayName: String?,
        /** Nilai Version amplop (penghitung revisi jurnal game). */
        val version: Long,
        /** Teks bundel Latest saat dibuka; string kosong bila absen. */
        val bundleText: String,
        /** True bila semua verifikasi mandiri parse lolos. */
        val verified: Boolean,
    ) {
        /** Ringkasan satu baris untuk entri info. */
        fun infoText(): String {
            val w = if (bundleText.isNotEmpty()) wallet(bundleText) else null
            val saldo = if (w != null) {
                " — gold ${w.first}, ruby ${w.second} (Latest)"
            } else {
                " — tanpa bundel state (jurnal benih/pemulihan)"
            }
            val name = displayName?.let { " · $it" } ?: ""
            return "Akun $accountId$name · versi jurnal $version$saldo"
        }
    }

    // ---------- parse + verifikasi ----------

    /** Prefiks khas berkas jurnal; penolakan murah untuk berkas lain. */
    fun looksLike(text: String): Boolean = text.startsWith("{\"Json\":\"")

    /**
     * Parse + verifikasi berkas jurnal. Null bila bukan jurnal
     * atau checksum tidak cocok (parse ketat — tidak mungkin
     * salah tembak berkas lain). Doc dengan verified = false
     * berarti strukturnya jurnal tapi penulis modul ini tidak
     * berhasil mereproduksi byte game pada data ini — editor
     * wajib hanya-lihat.
     */
    fun parse(text: String): Doc? {
        if (!looksLike(text)) return null
        val outer = try { JSONObject(text) } catch (e: Exception) { return null }
        val innerText = outer.optString("Json", "")
        val checksum = outer.optString("Checksum", "")
        if (innerText.isEmpty() || checksum.isEmpty()) return null
        if (sha256Hex(innerText) != checksum) return null
        val inner = try { JSONObject(innerText) } catch (e: Exception) { return null }
        val accountId = inner.optString("AccountId", "")
        if (accountId.isEmpty()) return null
        val latest = inner.optJSONObject("Latest") ?: return null
        val data = latest.optJSONObject("Data") ?: return null
        val bundleText = data.optString(BUNDLE_KEY, "")
        var verified = true
        // (1) Fingerprint Latest hasil regenerasi == tersimpan.
        val fpStored = latest.optString("Fingerprint", "")
        val fpRegen = fingerprint(data)
        if (fpRegen == null || fpRegen != fpStored) verified = false
        // (2) Tulis ulang bundel tanpa ubahan == string aslinya.
        if (verified && bundleText.isNotEmpty()) {
            val rewritten = try {
                writeJson(JSONObject(bundleText), sorted = false)
            } catch (e: Exception) {
                null
            }
            if (rewritten != bundleText) verified = false
        }
        // (3) Rakit ulang tanpa edit == berkas asli.
        if (verified) {
            val doc0 = Doc(
                text, accountId,
                if (inner.isNull("DisplayName")) null
                else inner.optString("DisplayName", ""),
                inner.optLong("Version", 0), bundleText, true,
            )
            if (build(doc0, null) != text) verified = false
        }
        return Doc(
            text, accountId,
            if (inner.isNull("DisplayName")) null
            else inner.optString("DisplayName", ""),
            inner.optLong("Version", 0), bundleText, verified,
        )
    }

    // ---------- build (bedah string) ----------

    /**
     * Rakit ulang teks berkas dari Doc. editedBundleText null =
     * tanpa edit (hasilnya wajib sama dengan originalText pada
     * Doc terverifikasi). Bila ada edit: nilai bundel di
     * Latest.Data diganti, Fingerprint Latest diregenerasi dari
     * Data baru, Checksum dihitung ulang; Baseline dan semua
     * byte lain dipertahankan persis. Null bila struktur tidak
     * dikenal atau bundel hasil edit tidak valid.
     */
    fun build(doc: Doc, editedBundleText: String?): String? {
        val outer = try { JSONObject(doc.originalText) } catch (e: Exception) {
            return null
        }
        val innerText = outer.optString("Json", "")
        if (innerText.isEmpty()) return null
        if (editedBundleText == null) return doc.originalText
        // Bundel hasil edit wajib JSON objek valid.
        try { JSONObject(editedBundleText) } catch (e: Exception) { return null }
        // Data Latest baru (objek) untuk regenerasi Fingerprint:
        // salinan Data asli dengan nilai bundel diganti.
        val inner = try { JSONObject(innerText) } catch (e: Exception) { return null }
        val data = inner.optJSONObject("Latest")?.optJSONObject("Data")
            ?: return null
        if (!data.has(BUNDLE_KEY)) return null
        data.put(BUNDLE_KEY, editedBundleText)
        val newFp = fingerprint(data) ?: return null
        // Bedah string: ganti rentang nilai bundel di Latest.Data
        // dan rentang Fingerprint di Latest pada teks asli.
        val latestSpan = findMemberValueSpan(innerText, 0, "Latest")
            ?: return null
        val fpSpan = findMemberValueSpan(innerText, latestSpan.first, "Fingerprint")
            ?: return null
        val dataSpan = findMemberValueSpan(innerText, latestSpan.first, "Data")
            ?: return null
        val bundleSpan = findMemberValueSpan(innerText, dataSpan.first, BUNDLE_KEY)
            ?: return null
        // Dua rentang yang diganti wajib berupa nilai string.
        if (innerText[fpSpan.first] != '"' ||
            innerText[bundleSpan.first] != '"'
        ) {
            return null
        }
        // Terapkan dari rentang paling akhir agar offset awal tetap sah.
        var out = innerText
        val edits = listOf(
            bundleSpan to JSONObject.quote(editedBundleText),
            fpSpan to JSONObject.quote(newFp),
        ).sortedByDescending { it.first.first }
        for ((span, replacement) in edits) {
            out = out.substring(0, span.first) + replacement +
                out.substring(span.second)
        }
        val digest = sha256Hex(out)
        return "{\"Json\":" + JSONObject.quote(out) +
            ",\"Checksum\":\"" + digest + "\"}"
    }

    /** Rentang (awal, akhir-eksklusif) nilai string ter-quote sebuah kunci. */
    private data class Span(val first: Int, val second: Int)

    /**
     * Cari rentang nilai milik kunci [key] di dalam objek JSON
     * yang mulai pada [objStart] (teks pada objStart harus '{').
     * Pemindai sadar-escape dan sadar-kedalaman; hanya anggota
     * tingkat teratas objek itu yang diperiksa. Nilai boleh
     * jenis apa pun (objek untuk navigasi Latest/Data, string
     * untuk Fingerprint dan bundel — pemanggil build memeriksa
     * jenisnya). Null bila kunci tidak ketemu.
     */
    private fun findMemberValueSpan(
        text: String, objStart: Int, key: String,
    ): Span? {
        if (objStart >= text.length || text[objStart] != '{') return null
        var i = objStart + 1
        while (i < text.length) {
            i = skipWs(text, i)
            if (i >= text.length) return null
            if (text[i] == '}') return null
            if (text[i] != '"') return null
            val keyEnd = stringEnd(text, i) ?: return null
            val k = decodeString(text.substring(i, keyEnd)) ?: return null
            i = skipWs(text, keyEnd)
            if (i >= text.length || text[i] != ':') return null
            i = skipWs(text, i + 1)
            if (i >= text.length) return null
            val vStart = i
            val vEnd = valueEnd(text, vStart) ?: return null
            if (k == key) {
                return Span(vStart, vEnd)
            }
            i = skipWs(text, vEnd)
            if (i < text.length && text[i] == ',') i++
        }
        return null
    }

    private fun skipWs(text: String, from: Int): Int {
        var i = from
        while (i < text.length && text[i] <= ' ') i++
        return i
    }

    /** Indeks sesudah tanda kutip penutup string yang mulai di [start]. */
    private fun stringEnd(text: String, start: Int): Int? {
        var i = start + 1
        while (i < text.length) {
            when (text[i]) {
                '\\' -> i += 2
                '"' -> return i + 1
                else -> i++
            }
        }
        return null
    }

    /** Indeks sesudah nilai JSON apa pun yang mulai di [start]. */
    private fun valueEnd(text: String, start: Int): Int? {
        if (start >= text.length) return null
        return when (text[start]) {
            '"' -> stringEnd(text, start)
            '{', '[' -> {
                val open = text[start]
                val close = if (open == '{') '}' else ']'
                var depth = 0
                var i = start
                var end: Int? = null
                while (i < text.length) {
                    val c = text[i]
                    if (c == '"') {
                        i = stringEnd(text, i) ?: return null
                        continue
                    }
                    if (c == open) depth++
                    if (c == close) {
                        depth--
                        if (depth == 0) {
                            end = i + 1
                            break
                        }
                    }
                    i++
                }
                end
            }
            else -> {
                var i = start
                while (i < text.length &&
                    text[i] !in ",}] \t\r\n"
                ) i++
                i
            }
        }
    }

    /** Dekode satu string JSON ter-quote (untuk membaca kunci anggota). */
    private fun decodeString(quoted: String): String? =
        try { JSONObject("{\"k\":$quoted}").getString("k") } catch (e: Exception) { null }

    private fun sha256Hex(text: String): String =
        Ec2EnvelopeCore.sha256Hex(text)

    // ---------- Fingerprint ----------

    /**
     * Regenerasi Fingerprint dari objek Data — dihitung
     * inti amplop terpisah (Ec2EnvelopeCore; badannya
     * tidak di-commit, push108 lapis 2). Null bila ada
     * nilai yang tidak bisa di-parse sebagai JSON.
     */
    fun fingerprint(data: JSONObject): String? =
        Ec2EnvelopeCore.fingerprint(data)

    // ---------- penulis JSON (urutan sisipan / kanonis) ----------

    /**
     * Tulis nilai org.json menjadi JSON kompak — penulis
     * kanonisnya di inti amplop (Ec2EnvelopeCore).
     * sorted = false mempertahankan urutan kunci
     * sisipan; sorted = true mengurutkan kunci
     * rekursif.
     */
    fun writeJson(value: Any?, sorted: Boolean): String =
        Ec2EnvelopeCore.writeJson(value, sorted)

    /**
     * Format double mengikuti gaya serialisasi game —
     * dihitung inti amplop (Ec2EnvelopeCore).
     */
    fun formatDouble(d: Double): String =
        Ec2EnvelopeCore.formatDouble(d)

    // ---------- operasi bundel (satu lapis) ----------

    private fun parseBundle(bundleText: String): JSONObject? =
        try { JSONObject(bundleText) } catch (e: Exception) { null }

    /** Nilai gold/ruby efektif dari teks bundel (null bila tak terbaca). */
    fun wallet(bundleText: String): Pair<Long, Long>? {
        val ud = parseBundle(bundleText)?.optJSONObject("userData") ?: return null
        if (!ud.has("gold") || !ud.has("ruby")) return null
        return ud.optLong("gold") to ud.optLong("ruby")
    }

    private fun setUserField(bundleText: String, field: String, value: Long): String? {
        val b = parseBundle(bundleText) ?: return null
        val ud = b.optJSONObject("userData") ?: return null
        if (!ud.has(field)) return null
        ud.put(field, value)
        return writeJson(b, sorted = false)
    }

    fun setGold(bundleText: String, value: Long) =
        setUserField(bundleText, "gold", value)

    fun setRuby(bundleText: String, value: Long) =
        setUserField(bundleText, "ruby", value)

    private fun heroesArray(bundleText: String): JSONArray? =
        parseBundle(bundleText)?.optJSONObject("heroesData")
            ?.optJSONArray("heroes")

    /** Ringkasan hero untuk pemilih: "Hero 1 — Level 11". */
    fun heroSummaries(bundleText: String): List<String>? {
        val arr = heroesArray(bundleText) ?: return null
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val hero = arr.optJSONObject(i) ?: return null
            out += "Hero ${hero.optInt("HERO", i + 1)} — Level ${hero.optInt("LEVEL", 0)}"
        }
        return out
    }

    /** Nilai stat hero ke-[index] saat ini (semua field Ec2Data.HERO_FIELDS). */
    fun heroStats(bundleText: String, index: Int): Map<String, Long>? {
        val arr = heroesArray(bundleText) ?: return null
        val hero = arr.optJSONObject(index) ?: return null
        val out = LinkedHashMap<String, Long>()
        for (f in Ec2Data.HERO_FIELDS) out[f] = hero.optLong(f, 0)
        return out
    }

    /** Tulis stat hero ke-[index] di heroesData bundel. Null bila gagal. */
    fun setHeroStats(
        bundleText: String, index: Int, stats: Map<String, Long>,
    ): String? {
        val b = parseBundle(bundleText) ?: return null
        val hero = b.optJSONObject("heroesData")?.optJSONArray("heroes")
            ?.optJSONObject(index) ?: return null
        for ((f, v) in stats) {
            if (f !in Ec2Data.HERO_FIELDS) return null
            hero.put(f, v)
        }
        return writeJson(b, sorted = false)
    }

    /**
     * Tambah item ke array kategori di bundel (nama array
     * mengikuti peta cermin Ec2Data.CATEGORY_CLOUD). Kategori
     * stackable: gabung ke instans se-id yang ada; equipments:
     * tambah instans baru per unit (dibatasi
     * Ec2Data.MAX_NEW_INSTANCES). Null bila gagal.
     */
    fun addItem(bundleText: String, def: Ec2Data.ItemDef, qty: Int): String? {
        if (qty <= 0) return null
        val cloudKey = Ec2Data.CATEGORY_CLOUD[def.category] ?: return null
        val b = parseBundle(bundleText) ?: return null
        val arr = b.optJSONArray(cloudKey) ?: return null
        if (def.category == "equipments") {
            val n = minOf(qty, Ec2Data.MAX_NEW_INSTANCES)
            repeat(n) { arr.put(Ec2Data.newInstance(def, 1)) }
        } else {
            mergeStack(arr, def, qty)
        }
        return writeJson(b, sorted = false)
    }

    private fun mergeStack(arr: JSONArray, def: Ec2Data.ItemDef, qty: Int) {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("id") == def.id) {
                o.put("quantity", o.optInt("quantity", 1) + qty)
                return
            }
        }
        arr.put(Ec2Data.newInstance(def, qty))
    }

    /** Id eksklusif tercatat di userData bundel (list kosong bila null/absen). */
    fun exclusiveIds(bundleText: String): List<String>? {
        val ud = parseBundle(bundleText)?.optJSONObject("userData") ?: return null
        val arr = ud.optJSONArray("eventExclusiveItems") ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) out += arr.optString(i)
        return out
    }

    /**
     * Catat id ke userData.eventExclusiveItems di bundel
     * (null menjadi array baru; tidak menggandakan). Instans
     * itemnya ditambahkan lewat [addItem]. Null bila gagal.
     */
    fun addExclusiveId(bundleText: String, id: String): String? {
        val b = parseBundle(bundleText) ?: return null
        val ud = b.optJSONObject("userData") ?: return null
        var arr = ud.optJSONArray("eventExclusiveItems")
        if (arr == null) {
            arr = JSONArray()
            ud.put("eventExclusiveItems", arr)
        }
        for (i in 0 until arr.length()) {
            if (arr.optString(i) == id) {
                return writeJson(b, sorted = false)
            }
        }
        arr.put(id)
        return writeJson(b, sorted = false)
    }
}
