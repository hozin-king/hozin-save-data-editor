package com.hozinking.tahubulatsavetool

import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Save Subway Surfers (com.kiloo.subwaysurf) — game
 * katalog ke-19.
 *
 * Profil pemain game ini BUKAN satu berkas: ia folder
 * `files/profile/` di PENYIMPANAN EKSTERNAL
 * (/storage/emulated/0/Android/data/com.kiloo.subwaysurf/
 * files/profile/, TANPA root) berisi SATU berkas per
 * model (wallet.json, characters_inventory.json, dst.).
 * Editor ini membuka SATU berkas model dalam satu waktu,
 * persis pola berkas tunggal game lain.
 *
 * Format TERBUKTI PENUH di perangkat :
 *
 *  berkas = JSON pembungkus {"version":N,"data":"<base64>"}
 *  data = Base64( AES-256-CBC(kunci, IV = 16 byte NOL,
 *  PKCS7(UTF-8 JSON model)) )
 *
 * IV TIDAK disimpan di mana pun (jalur PrependIV di kelas
 * SimpleAES game BUKAN yang dipakai lapis penyimpanan
 * ini — terbukti dari contoh perangkat). Versi pembungkus
 * dipertahankan apa adanya saat menulis ulang. Kunci =
 * konstanta string enkripsi profil game; sumbernya
 * konstanta lokal acuan — nilainya
 * sengaja tidak ditulis ulang di catatan rilis / memori.
 *
 * Pohon JSON dikelola dengan mesin token-preserving
 * HomescapesSave.Node (dipakai bersama sejak v1.33.0):
 * token angka dipertahankan persis, urutan kunci
 * dipertahankan, jadi rakit ulang tanpa edit
 * BYTE-IDENTIK dengan berkas game (dibuktikan gerbang
 * pada ke-9 model yang disentuh fitur ini).
 *
 * Model yang DIDUKUNG (9): wallet, characters_inventory,
 * boards_inventory, user_stats, upgrades,
 * profile_portrait, profile_frame, profile_background,
 * achievements. Berkas identitas / sinkronisasi TIDAK
 * PERNAH dikenali di sini (bukan bagian peta di bawah):
 * identity.json, cloud_sync.json, data_consent.json,
 * profile_flag.json, dan seluruh folder tower/ (konfigur
 * game bervalidasi SHA1 server) — jangan disentuh.
 *
 * Risiko yang melekat (disebut juga di dialog simpan
 * MainActivity): model-model ini DISINKRONKAN ke cloud
 * SYBO dan digabung ModelMerger — edit bisa DITIMPA
 * salinan server; WalletSanitizer game bisa menormalkan
 * nilai dompet saat muat; skor terlihat server lewat
 * metadata profil; inventaris direkonsiliasi patcher
 * terhadap gamedata saat muat, jadi id yang tidak dikenal
 * game bisa dibuang. Nilai HeadStarts / ScoreBoosters
 * contoh asli user tersimpan NEGATIF (wrap int32 dari
 * nilai modded) — editor menampilkan apa adanya sesuai
 * data, tanpa "memperbaiki".
 */
@OptIn(ExperimentalEncodingApi::class)
object SubwaySave {

    /** Model berkas profil yang didukung editor. */
    enum class Model {
        WALLET, CHARACTERS, BOARDS, USER_STATS, UPGRADES,
        PORTRAIT, FRAME, BACKGROUND, ACHIEVEMENTS,
    }

    /** Nama berkas -> model. Nama di luar peta ini TIDAK dikenali. */
    val MODEL_FILES: Map<String, Model> = linkedMapOf(
        "wallet.json" to Model.WALLET,
        "characters_inventory.json" to Model.CHARACTERS,
        "boards_inventory.json" to Model.BOARDS,
        "user_stats.json" to Model.USER_STATS,
        "upgrades.json" to Model.UPGRADES,
        "profile_portrait.json" to Model.PORTRAIT,
        "profile_frame.json" to Model.FRAME,
        "profile_background.json" to Model.BACKGROUND,
        "achievements.json" to Model.ACHIEVEMENTS,
    )

    /** Label manusiawi model untuk label berkas di UI. */
    fun modelLabel(model: Model): String = when (model) {
        Model.WALLET -> "dompet (wallet.json)"
        Model.CHARACTERS -> "inventaris karakter (characters_inventory.json)"
        Model.BOARDS -> "inventaris board (boards_inventory.json)"
        Model.USER_STATS -> "statistik pemain (user_stats.json)"
        Model.UPGRADES -> "powerup (upgrades.json)"
        Model.PORTRAIT -> "potret profil (profile_portrait.json)"
        Model.FRAME -> "frame profil (profile_frame.json)"
        Model.BACKGROUND -> "background profil (profile_background.json)"
        Model.ACHIEVEMENTS -> "pencapaian + lencana (achievements.json)"
    }

    // ------------------------------------------------------------ kripto

    /**
     * Kunci AES-256 profil: 32 byte konstanta
     * ProfileEncryption.
     *
     * push108: nilainya TIDAK lagi tertanam di sini —
     * ia tinggal di vault Rust (vault_keys, disuntik-
     * kan dari luar repo) dan diambil lewat
     * [VaultNative.subwayProfileKey]. Build sumber
     * publik (kunci dummy) membuat fitur ini gagal
     * tertutup, bukan membuka save dengan kunci salah.
     */
    private val KEY: ByteArray by lazy {
        VaultNative.subwayProfileKey() ?: ByteArray(0)
    }

    /** IV tetap 16 byte NOL (terbukti — tidak disimpan di berkas). */
    private val ZERO_IV = ByteArray(16)

    private fun encrypt(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/CBC/PKCS5Padding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(KEY, "AES"), IvParameterSpec(ZERO_IV))
        return c.doFinal(plain)
    }

    private fun decrypt(blob: ByteArray): ByteArray? {
        if (blob.isEmpty() || blob.size % 16 != 0) return null
        return try {
            val c = Cipher.getInstance("AES/CBC/PKCS5Padding")
            c.init(Cipher.DECRYPT_MODE, SecretKeySpec(KEY, "AES"), IvParameterSpec(ZERO_IV))
            c.doFinal(blob)
        } catch (e: Exception) {
            null
        }
    }

    // ------------------------------------------------------------ pembungkus

    /** Hasil buka pembungkus: versi + teks JSON model. */
    private class Wrapper(val version: Int, val plainText: String)

    /**
     * Buka pembungkus {"version":N,"data":"<base64>"}
     * secara ketat (tanpa org.json — bentuknya tetap):
     * versi bilangan bulat >= 1, data base64 bersih yang
     * terdekripsi AES-CBC/PKCS7 menjadi UTF-8 valid.
     * Null bila bentuk apa pun tidak cocok (fail-closed).
     */
    private fun unwrap(bytes: ByteArray): Wrapper? {
        val text = try {
            String(bytes, Charsets.UTF_8)
        } catch (e: Exception) {
            return null
        }
        val t = text.trim()
        if (!t.startsWith("{\"version\":")) return null
        val vStart = "{\"version\":".length
        var vEnd = vStart
        while (vEnd < t.length && t[vEnd].isDigit()) vEnd++
        if (vEnd == vStart) return null
        val version = t.substring(vStart, vEnd).toIntOrNull() ?: return null
        if (version < 1) return null
        val dataMark = "\"data\":\""
        val dIdx = t.indexOf(dataMark, vEnd)
        if (dIdx < 0) return null
        val dStart = dIdx + dataMark.length
        val dEnd = t.indexOf('"', dStart)
        if (dEnd < 0) return null
        // Sesudah data hanya boleh penutup objek.
        if (t.substring(dEnd + 1).trim() != "}") return null
        val blob = try {
            Base64.decode(t.substring(dStart, dEnd))
        } catch (e: Exception) {
            return null
        }
        val plain = decrypt(blob) ?: return null
        if (!SaveEntry.isValidUtf8(plain)) return null
        return Wrapper(version, String(plain, Charsets.UTF_8))
    }

    /** Bungkus ulang: versi sama, enkripsi deterministik yang sama. */
    private fun wrap(version: Int, plainText: String): ByteArray {
        val ct = encrypt(plainText.toByteArray(Charsets.UTF_8))
        val b64 = Base64.encode(ct)
        return "{\"version\":$version,\"data\":\"$b64\"}".toByteArray(Charsets.UTF_8)
    }

    // ------------------------------------------------------------ entri editor

    private const val LABEL_SEP = " \u2014 (subway/"

    /** Satu entri editor Subway (dipetakan ke SaveEntry oleh SaveFile). */
    class Field(
        /** Kunci tampil: "<Label> — (subway/<path>)" bernama, atau "subway/<path>". */
        val key: String,
        /** Jalur logis di pohon model (dipakai collectEdits + build). */
        val path: String,
        /** Teks editor: token angka desimal untuk entri angka. */
        val editorText: String,
        val readOnly: Boolean,
        val note: String?,
    )

    /** Path logis dari kunci tampil; null bila bukan kunci Subway bernama. */
    fun pathOfKey(key: String): String? = when {
        key.startsWith("subway/") -> key.substring("subway/".length)
        key.contains(LABEL_SEP) && key.endsWith(")") ->
            key.substring(key.lastIndexOf(LABEL_SEP) + LABEL_SEP.length, key.length - 1)
        else -> null
    }

    // ------------------------------------------------------------ operasi tertahan

    /**
     * Aksi tertahan dari tombol wadah aksi (pola aksi
     * SimCity): diterapkan build ke salinan pohon saat
     * Simpan File, bukan saat tombol ditekan.
     */
    sealed class Op {
        /** Tambah entri owned karakter yang belum dimiliki. */
        class UnlockCharacters(val ids: List<String>) : Op()

        /** Tambah entri owned board yang belum dimiliki. */
        class UnlockBoards(val ids: List<String>) : Op()

        /** Tambah entri owned kosmetik (potret/frame/background) yang belum dimiliki. */
        class UnlockCosmetics(val ids: List<String>) : Op()

        /** Ganti pilihan aktif (karakter/board/kosmetik, menurut model dokumen). */
        class SetSelected(val id: String) : Op()

        /** Pasang lencana achievement ke slot equippedProfileBadges (0..3). */
        class EquipBadge(val slot: Int, val id: String) : Op()
    }

    // ------------------------------------------------------------ dokumen

    /**
     * Dokumen model Subway ter-parse: pohon JSON
     * token-preserving + versi pembungkus + daftar
     * entri editor. Pohon TIDAK diubah parse; [build]
     * bekerja pada salinan dalam.
     */
    class Doc(
        val model: Model,
        val version: Int,
        val root: HomescapesSave.Node.Obj,
        val fields: List<Field>,
    ) {
        private fun objAt(vararg path: String): HomescapesSave.Node.Obj? {
            var cur: HomescapesSave.Node? = root
            for (p in path) {
                cur = (cur as? HomescapesSave.Node.Obj)?.map?.get(p) ?: return null
            }
            return cur as? HomescapesSave.Node.Obj
        }

        /** Id owned saat ini (model inventaris / kosmetik); kosong untuk model lain. */
        fun ownedIds(): List<String> {
            val owned = objAt("owned") ?: return emptyList()
            return owned.map.keys.toList()
        }

        /** Pilihan aktif saat ini (karakter/board/kosmetik); null untuk model lain. */
        fun selectedId(): String? = when (model) {
            Model.CHARACTERS ->
                ((root.map["selected"] as? HomescapesSave.Node.Obj)
                    ?.map?.get("character") as? HomescapesSave.Node.Str)?.value
            Model.BOARDS, Model.PORTRAIT, Model.FRAME, Model.BACKGROUND ->
                (root.map["selected"] as? HomescapesSave.Node.Str)?.value
            else -> null
        }

        /** Outfit aktif karakter terpilih (hanya model karakter). */
        fun selectedOutfit(): String? =
            ((root.map["selected"] as? HomescapesSave.Node.Obj)
                ?.map?.get("outfit") as? HomescapesSave.Node.Str)?.value

        /** Semua id achievement yang ada di achievements.json. */
        fun achievementIds(): List<String> {
            val entries = objAt("achievementEntries") ?: return emptyList()
            return entries.map.keys.toList()
        }

        /** Isi 4 slot lencana terpasang (null = slot kosong). */
        fun badgeSlotIds(): List<String?> {
            val arr = root.map["equippedProfileBadges"] as? HomescapesSave.Node.Arr
                ?: return emptyList()
            return arr.items.map { item ->
                ((item as? HomescapesSave.Node.Obj)?.map?.get("id")
                    as? HomescapesSave.Node.Str)?.value
            }
        }

        /** Kandidat buka-semua yang belum dimiliki (menurut model). */
        fun unlockCandidates(): List<String> {
            val known = when (model) {
                Model.CHARACTERS -> KNOWN_CHARACTER_IDS
                Model.BOARDS -> KNOWN_BOARD_IDS
                Model.PORTRAIT -> KNOWN_PORTRAIT_IDS
                Model.FRAME -> KNOWN_FRAME_IDS
                Model.BACKGROUND -> KNOWN_BACKGROUND_IDS
                else -> return emptyList()
            }
            val owned = ownedIds().toHashSet()
            return known.filter { it !in owned }
        }
    }

    // ------------------------------------------------------------ parse

    /** Nama berkas model yang didukung + isi lolos parse ketat? */
    fun isSubwayFile(name: String, bytes: ByteArray): Boolean =
        MODEL_FILES.containsKey(name) && parse(name, bytes) != null

    /**
     * Parse berkas model -> dokumen. Validasi berlapis:
     * nama persis di peta model, pembungkus ketat,
     * dekripsi AES valid, JSON objek valid, dan penanda
     * struktur khas model wajib ada — fail-closed.
     */
    fun parse(name: String, bytes: ByteArray): Doc? {
        val model = MODEL_FILES[name] ?: return null
        val w = unwrap(bytes) ?: return null
        val root = HomescapesSave.parseJsonObject(w.plainText) ?: return null
        if (!hasModelMarker(model, root)) return null
        val fields = buildFields(model, root) ?: return null
        return Doc(model, w.version, root, fields)
    }

    /** Penanda struktur khas per model (fail-closed). */
    private fun hasModelMarker(model: Model, root: HomescapesSave.Node.Obj): Boolean {
        fun hasObj(k: String) = root.map[k] is HomescapesSave.Node.Obj
        return when (model) {
            Model.WALLET -> hasObj("currencies")
            Model.CHARACTERS, Model.BOARDS ->
                hasObj("owned") && root.map.containsKey("selected")
            Model.USER_STATS -> hasObj("highScoreCollection")
            Model.UPGRADES -> hasObj("powerupLevels")
            Model.PORTRAIT, Model.FRAME, Model.BACKGROUND ->
                hasObj("owned") && root.map["selected"] is HomescapesSave.Node.Str
            Model.ACHIEVEMENTS ->
                hasObj("achievementEntries") &&
                    root.map["equippedProfileBadges"] is HomescapesSave.Node.Arr
        }
    }

    /** Nama tampil mata uang menurut id; null = tak dikenal. */
    private fun currencyName(id: String): String? = when (id) {
        "1" -> "Coins"
        "2" -> "Keys"
        "3" -> "Hoverboards"
        "4" -> "HeadStarts"
        "5" -> "ScoreBoosters"
        "6" -> "EventCoins"
        "7" -> "Tickets"
        "8" -> "SeasonTokens"
        "9" -> "SeasonPoints"
        "11" -> "GoldenKeys"
        "12" -> "CollectionPoints"
        "15" -> "PvpTicket"
        "16" -> "CrewCaps"
        "20" -> "SprayCan (token event)"
        "21" -> "Boombox (token event)"
        "22" -> "Hat (token event)"
        "23" -> "Guitar (token event)"
        "24" -> "UFO (token event)"
        else -> null
    }

    private fun buildFields(
        model: Model,
        root: HomescapesSave.Node.Obj,
    ): List<Field>? {
        val out = ArrayList<Field>()
        when (model) {
            Model.WALLET -> {
                val currencies = root.map["currencies"] as? HomescapesSave.Node.Obj
                    ?: return null
                for ((id, node) in currencies.map) {
                    val entry = node as? HomescapesSave.Node.Obj ?: return null
                    val valueNode = entry.map["value"] as? HomescapesSave.Node.Num
                    val name = currencyName(id)
                    val label = if (name != null) "$name (mata uang $id)" else "Mata uang $id"
                    val note = StringBuilder()
                    if (valueNode == null) {
                        note.append(
                            "Belum ada nilai tersimpan untuk mata uang ini " +
                                "(diperlakukan 0 oleh game); mengedit entri ini " +
                                "akan menulis nilai ke berkas. "
                        )
                    }
                    if (id == "4" || id == "5") {
                        note.append(
                            "Nilai tersimpan bisa NEGATIF (wrap int32 dari nilai " +
                                "sangat besar) — ditampilkan apa adanya sesuai " +
                                "data; mengetik nilai baru menggantinya persis. "
                        )
                    }
                    note.append(
                        "Dompet disinkronkan ke cloud dan dilewati " +
                            "WalletSanitizer game saat muat — nilai ekstrem " +
                            "bisa dinormalkan game / ditimpa server."
                    )
                    out += Field(
                        key = "$label$LABEL_SEP" + "wallet/$id)",
                        path = "wallet/$id",
                        editorText = valueNode?.raw ?: "0",
                        readOnly = false,
                        note = note.toString(),
                    )
                }
            }
            Model.USER_STATS -> {
                val hs = (root.map["highScoreCollection"] as? HomescapesSave.Node.Obj)
                    ?.map?.get("default") as? HomescapesSave.Node.Num ?: return null
                out += Field(
                    key = "Highscore$LABEL_SEP" + "user_stats/highscore)",
                    path = "user_stats/highscore",
                    editorText = hs.raw,
                    readOnly = false,
                    note = "Skor tertinggi utama (kategori \"default\"). Skor " +
                        "TERLIHAT server lewat metadata profil / papan " +
                        "peringkat dan digabung ModelMerger saat sinkron — " +
                        "edit bisa ditimpa salinan server.",
                )
            }
            Model.UPGRADES -> {
                val levels = root.map["powerupLevels"] as? HomescapesSave.Node.Obj
                    ?: return null
                for ((k, node) in levels.map) {
                    val num = node as? HomescapesSave.Node.Num ?: return null
                    out += Field(
                        key = "Level Powerup $k$LABEL_SEP" + "upgrades/powerup/$k)",
                        path = "upgrades/powerup/$k",
                        editorText = num.raw,
                        readOnly = false,
                        note = "Level powerup $k (contoh asli user: semua 6).",
                    )
                }
            }
            Model.CHARACTERS, Model.BOARDS -> {
                val isChar = model == Model.CHARACTERS
                val owned = root.map["owned"] as? HomescapesSave.Node.Obj ?: return null
                val selText = if (isChar) {
                    val sel = root.map["selected"] as? HomescapesSave.Node.Obj
                    val ch = (sel?.map?.get("character") as? HomescapesSave.Node.Str)?.value
                    val of = (sel?.map?.get("outfit") as? HomescapesSave.Node.Str)?.value
                    if (ch != null) "\"$ch\" / outfit \"$of\"" else "\"\""
                } else {
                    val s = (root.map["selected"] as? HomescapesSave.Node.Str)?.value
                    if (s != null) "\"$s\"" else "\"\""
                }
                out += Field(
                    key = (if (isChar) "Karakter aktif" else "Board aktif") +
                        "$LABEL_SEP" + (if (isChar) "characters/selected" else "boards/selected") + ")",
                    path = if (isChar) "characters/selected" else "boards/selected",
                    editorText = selText,
                    readOnly = true,
                    note = "Pilihan aktif saat ini. Ganti lewat tombol " +
                        (if (isChar) "\"Pilih Karakter Aktif\"" else "\"Pilih Board Aktif\"") +
                        " di wadah aksi Subway Surfers.",
                )
                out += Field(
                    key = (if (isChar) "Karakter dimiliki" else "Board dimiliki") +
                        "$LABEL_SEP" + (if (isChar) "characters/owned" else "boards/owned") + ")",
                    path = if (isChar) "characters/owned" else "boards/owned",
                    editorText = owned.map.size.toString(),
                    readOnly = true,
                    note = "Jumlah yang dimiliki: ${owned.map.size}. Id-nya: " +
                        owned.map.keys.joinToString(", ") +
                        ". Tambah lewat tombol buka-semua di wadah aksi.",
                )
            }
            Model.PORTRAIT, Model.FRAME, Model.BACKGROUND -> {
                val kindName = when (model) {
                    Model.PORTRAIT -> "Potret"
                    Model.FRAME -> "Frame"
                    else -> "Background"
                }
                val pathBase = when (model) {
                    Model.PORTRAIT -> "portrait"
                    Model.FRAME -> "frame"
                    else -> "background"
                }
                val owned = root.map["owned"] as? HomescapesSave.Node.Obj ?: return null
                val sel = (root.map["selected"] as? HomescapesSave.Node.Str)?.value
                out += Field(
                    key = "$kindName aktif$LABEL_SEP$pathBase/selected)",
                    path = "$pathBase/selected",
                    editorText = if (sel != null) "\"$sel\"" else "\"\"",
                    readOnly = true,
                    note = "$kindName profil yang sedang dipakai. Ganti lewat " +
                        "tombol \"Pilih $kindName Aktif\" di wadah aksi " +
                        "Subway Surfers.",
                )
                out += Field(
                    key = "$kindName dimiliki$LABEL_SEP$pathBase/owned)",
                    path = "$pathBase/owned",
                    editorText = owned.map.size.toString(),
                    readOnly = true,
                    note = "Jumlah yang dimiliki: ${owned.map.size}. Id-nya: " +
                        owned.map.keys.joinToString(", ") +
                        ". Tambah lewat tombol buka-semua di wadah aksi.",
                )
            }
            Model.ACHIEVEMENTS -> {
                val arr = root.map["equippedProfileBadges"] as? HomescapesSave.Node.Arr
                    ?: return null
                for ((i, item) in arr.items.withIndex()) {
                    val id = ((item as? HomescapesSave.Node.Obj)?.map?.get("id")
                        as? HomescapesSave.Node.Str)?.value
                    out += Field(
                        key = "Lencana slot ${i + 1}" +
                            (id?.let { " — ${badgeDisplay(it)}" } ?: "") +
                            "$LABEL_SEP" + "achievements/badge/$i)",
                        path = "achievements/badge/$i",
                        editorText = if (id != null) "\"$id\"" else "\"(kosong)\"",
                        readOnly = true,
                        note = "Lencana terpasang di slot ${i + 1} profil" +
                            (id?.let { ": ${badgeDisplay(it)}" } ?: "") +
                            ". Pasang / ganti lewat tombol \"Pasang Lencana\" " +
                            "di wadah aksi Subway Surfers.",
                    )
                }
                val entries = root.map["achievementEntries"] as? HomescapesSave.Node.Obj
                    ?: return null
                out += Field(
                    key = "Pencapaian tercatat$LABEL_SEP" + "achievements/entries)",
                    path = "achievements/entries",
                    editorText = entries.map.size.toString(),
                    readOnly = true,
                    note = "Jumlah entri pencapaian di berkas: ${entries.map.size} " +
                        "(40 entri pada contoh asli). Nama tampil tiap " +
                        "pencapaian terlihat di pemilih \"Pasang Lencana\". " +
                        "Lencana adalah pencapaian yang dipasang ke slot profil.",
                )
            }
        }
        return out
    }

    // ------------------------------------------------------------ kumpulkan edit

    /**
     * Kumpulkan edit entri -> peta path -> token angka
     * baru. Validasi ketat: nilai wajib bilangan bulat;
     * dompet + powerup dalam rentang int32 (SafeInt
     * game), highscore dalam rentang int64 (SafeLong).
     * Entri hanya-lihat yang kotor = penolakan keras.
     */
    fun collectEdits(
        entries: List<SaveEntry>,
        fields: List<Field>,
    ): Map<String, String> {
        val byPath = fields.associateBy { it.path }
        val out = LinkedHashMap<String, String>()
        for (e in entries) {
            if (!e.isDirty) continue
            val path = pathOfKey(e.key) ?: continue
            val field = byPath[path] ?: continue
            if (field.readOnly) {
                throw IllegalStateException(
                    "Entri ${e.key} hanya-lihat — tidak bisa disimpan sebagai edit"
                )
            }
            val text = (e.editedText ?: e.rawValue).trim()
            val v = text.toLongOrNull()
                ?: throw IllegalStateException(
                    "Nilai ${e.key} bukan bilangan bulat: ${text.take(40)}"
                )
            val intScoped = path.startsWith("wallet/") || path.startsWith("upgrades/")
            if (intScoped && (v < Int.MIN_VALUE || v > Int.MAX_VALUE)) {
                throw IllegalStateException(
                    "Nilai ${e.key} di luar rentang int32: $v"
                )
            }
            out[path] = v.toString()
        }
        return out
    }

    // ------------------------------------------------------------ build

    private fun nodeAt(root: HomescapesSave.Node.Obj, vararg path: String): HomescapesSave.Node? {
        var cur: HomescapesSave.Node? = root
        for (p in path) {
            cur = (cur as? HomescapesSave.Node.Obj)?.map?.get(p) ?: return null
        }
        return cur
    }

    /** Sisipkan kunci sebagai kunci PERTAMA objek (urutan serializer game untuk "value"). */
    private fun putFirst(obj: HomescapesSave.Node.Obj, key: String, value: HomescapesSave.Node) {
        if (obj.map.containsKey(key)) {
            obj.map[key] = value
            return
        }
        val nm = LinkedHashMap<String, HomescapesSave.Node>()
        nm[key] = value
        nm.putAll(obj.map)
        obj.map.clear()
        obj.map.putAll(nm)
    }

    /**
     * Rakit ulang berkas model dari dokumen + edit
     * entri + operasi tertahan. Bekerja pada salinan
     * dalam pohon; hasil diverifikasi dengan parse
     * ulang penuh + baca-balik setiap edit dan efek
     * operasi sebelum dikembalikan (fail-closed).
     * Tanpa edit + tanpa operasi hasilnya byte-identik
     * dengan berkas asli (enkripsi deterministik).
     */
    fun build(
        doc: Doc,
        edits: Map<String, String>,
        ops: List<Op> = emptyList(),
    ): ByteArray {
        val root = HomescapesSave.deepCopy(doc.root) as HomescapesSave.Node.Obj

        // --- edit entri angka ---
        for ((path, token) in edits) {
            val seg = path.split("/")
            when {
                seg.size == 2 && seg[0] == "wallet" -> {
                    val entry = nodeAt(root, "currencies", seg[1])
                        as? HomescapesSave.Node.Obj
                        ?: throw IllegalStateException("Mata uang ${seg[1]} tidak ditemukan")
                    val num = HomescapesSave.Node.Num(token)
                    if (entry.map.containsKey("value")) {
                        entry.map["value"] = num
                    } else {
                        putFirst(entry, "value", num)
                    }
                }
                seg.size == 2 && seg[0] == "user_stats" && seg[1] == "highscore" -> {
                    val hs = nodeAt(root, "highScoreCollection")
                        as? HomescapesSave.Node.Obj
                        ?: throw IllegalStateException("highScoreCollection tidak ditemukan")
                    hs.map["default"] = HomescapesSave.Node.Num(token)
                }
                seg.size == 3 && seg[0] == "upgrades" && seg[1] == "powerup" -> {
                    val levels = nodeAt(root, "powerupLevels")
                        as? HomescapesSave.Node.Obj
                        ?: throw IllegalStateException("powerupLevels tidak ditemukan")
                    if (!levels.map.containsKey(seg[2])) {
                        throw IllegalStateException("Powerup ${seg[2]} tidak ditemukan")
                    }
                    levels.map[seg[2]] = HomescapesSave.Node.Num(token)
                }
                else -> throw IllegalStateException("Jalur edit tidak dikenal: $path")
            }
        }

        // --- operasi tertahan ---
        for (op in ops) {
            when (op) {
                is Op.UnlockCharacters -> {
                    val owned = nodeAt(root, "owned") as? HomescapesSave.Node.Obj
                        ?: throw IllegalStateException("owned karakter tidak ditemukan")
                    for (id in op.ids) {
                        if (owned.map.containsKey(id)) continue
                        val entry = HomescapesSave.Node.Obj(
                            linkedMapOf<String, HomescapesSave.Node>(
                                "id" to HomescapesSave.Node.Str(id),
                                "ownedOutfits" to HomescapesSave.Node.Arr(
                                    mutableListOf<HomescapesSave.Node>(
                                        HomescapesSave.Node.Str("default")
                                    )
                                ),
                            )
                        )
                        owned.map[id] = entry
                    }
                }
                is Op.UnlockBoards -> {
                    val owned = nodeAt(root, "owned") as? HomescapesSave.Node.Obj
                        ?: throw IllegalStateException("owned board tidak ditemukan")
                    for (id in op.ids) {
                        if (owned.map.containsKey(id)) continue
                        val entry = HomescapesSave.Node.Obj(
                            linkedMapOf<String, HomescapesSave.Node>(
                                "id" to HomescapesSave.Node.Str(id),
                                "ownedUpgrades" to HomescapesSave.Node.Obj(
                                    linkedMapOf<String, HomescapesSave.Node>(
                                        "default" to HomescapesSave.Node.Bool(true)
                                    )
                                ),
                            )
                        )
                        owned.map[id] = entry
                    }
                }
                is Op.UnlockCosmetics -> {
                    val owned = nodeAt(root, "owned") as? HomescapesSave.Node.Obj
                        ?: throw IllegalStateException("owned kosmetik tidak ditemukan")
                    for (id in op.ids) {
                        if (owned.map.containsKey(id)) continue
                        // Bentuk entri sama seperti save asli:
                        // potret/frame {id, isSeen}; background {id}.
                        val entry = if (doc.model == Model.BACKGROUND) {
                            HomescapesSave.Node.Obj(
                                linkedMapOf<String, HomescapesSave.Node>(
                                    "id" to HomescapesSave.Node.Str(id)
                                )
                            )
                        } else {
                            HomescapesSave.Node.Obj(
                                linkedMapOf<String, HomescapesSave.Node>(
                                    "id" to HomescapesSave.Node.Str(id),
                                    "isSeen" to HomescapesSave.Node.Bool(false),
                                )
                            )
                        }
                        owned.map[id] = entry
                    }
                }
                is Op.SetSelected -> applySetSelected(doc.model, root, op.id)
                is Op.EquipBadge -> {
                    val arr = nodeAt(root, "equippedProfileBadges")
                        as? HomescapesSave.Node.Arr
                        ?: throw IllegalStateException("equippedProfileBadges tidak ditemukan")
                    if (op.slot !in arr.items.indices) {
                        throw IllegalStateException("Slot lencana ${op.slot} di luar jangkauan")
                    }
                    arr.items[op.slot] = HomescapesSave.Node.Obj(
                        linkedMapOf<String, HomescapesSave.Node>(
                            "id" to HomescapesSave.Node.Str(op.id)
                        )
                    )
                }
            }
        }

        val out = wrap(doc.version, HomescapesSave.serialize(root))

        // --- verifikasi: parse ulang + baca-balik ---
        val name = MODEL_FILES.entries.first { it.value == doc.model }.key
        val check = parse(name, out)
            ?: throw IllegalStateException("Verifikasi gagal: hasil rakit tidak ter-parse ulang")
        for ((path, token) in edits) {
            val seg = path.split("/")
            val readBack: String? = when {
                seg.size == 2 && seg[0] == "wallet" ->
                    ((nodeAt(check.root, "currencies", seg[1]) as? HomescapesSave.Node.Obj)
                        ?.map?.get("value") as? HomescapesSave.Node.Num)?.raw
                seg.size == 2 && seg[0] == "user_stats" ->
                    ((nodeAt(check.root, "highScoreCollection") as? HomescapesSave.Node.Obj)
                        ?.map?.get("default") as? HomescapesSave.Node.Num)?.raw
                seg.size == 3 && seg[0] == "upgrades" ->
                    ((nodeAt(check.root, "powerupLevels") as? HomescapesSave.Node.Obj)
                        ?.map?.get(seg[2]) as? HomescapesSave.Node.Num)?.raw
                else -> null
            }
            if (readBack != token) {
                throw IllegalStateException(
                    "Verifikasi gagal: edit $path terbaca $readBack, diharapkan $token"
                )
            }
        }
        for (op in ops) {
            when (op) {
                is Op.UnlockCharacters ->
                    if (!check.ownedIds().containsAll(op.ids)) {
                        throw IllegalStateException("Verifikasi gagal: buka karakter tidak lengkap")
                    }
                is Op.UnlockBoards ->
                    if (!check.ownedIds().containsAll(op.ids)) {
                        throw IllegalStateException("Verifikasi gagal: buka board tidak lengkap")
                    }
                is Op.UnlockCosmetics ->
                    if (!check.ownedIds().containsAll(op.ids)) {
                        throw IllegalStateException("Verifikasi gagal: buka kosmetik tidak lengkap")
                    }
                is Op.SetSelected ->
                    if (check.selectedId() != op.id) {
                        throw IllegalStateException("Verifikasi gagal: pilihan aktif tidak berubah")
                    }
                is Op.EquipBadge ->
                    if (check.badgeSlotIds().getOrNull(op.slot) != op.id) {
                        throw IllegalStateException("Verifikasi gagal: lencana tidak terpasang")
                    }
            }
        }
        return out
    }

    /**
     * Terapkan ganti pilihan aktif. Karakter: outfit
     * mengikuti entri owned karakter tujuan (lastOutfit
     * bila ada, else outfit pertama, else "default") —
     * persis perilaku contoh gerbang.
     */
    private fun applySetSelected(model: Model, root: HomescapesSave.Node.Obj, id: String) {
        when (model) {
            Model.CHARACTERS -> {
                val owned = nodeAt(root, "owned") as? HomescapesSave.Node.Obj
                    ?: throw IllegalStateException("owned karakter tidak ditemukan")
                val entry = owned.map[id] as? HomescapesSave.Node.Obj
                    ?: throw IllegalStateException("Karakter $id tidak dimiliki")
                val outfit = ((entry.map["lastOutfit"] as? HomescapesSave.Node.Str)?.value)
                    ?: ((entry.map["ownedOutfits"] as? HomescapesSave.Node.Arr)
                        ?.items?.firstOrNull() as? HomescapesSave.Node.Str)?.value
                    ?: "default"
                val sel = nodeAt(root, "selected") as? HomescapesSave.Node.Obj
                    ?: throw IllegalStateException("selected karakter tidak ditemukan")
                sel.map["character"] = HomescapesSave.Node.Str(id)
                sel.map["outfit"] = HomescapesSave.Node.Str(outfit)
            }
            Model.BOARDS, Model.PORTRAIT, Model.FRAME, Model.BACKGROUND -> {
                val owned = nodeAt(root, "owned") as? HomescapesSave.Node.Obj
                    ?: throw IllegalStateException("owned tidak ditemukan")
                if (!owned.map.containsKey(id)) {
                    throw IllegalStateException("Id $id tidak dimiliki")
                }
                root.map["selected"] = HomescapesSave.Node.Str(id)
            }
            else -> throw IllegalStateException("Model ini tidak punya pilihan aktif")
        }
    }

    // ------------------------------------------------------------ id dikenal

    /**
     * Id karakter yang dikenal tombol buka-semua:
     * 16 id PERSIS dari profil asli user (15 owned +
     * zihao yang terpilih) diikuti nama aset karakter
     * Addressables. Id yang tidak
     * dikenal gamedata berjalan bisa dibuang patcher
     * inventaris game saat muat — dialog tombol
     * menyebut risiko ini.
     */
    val KNOWN_CHARACTER_IDS: List<String> = listOf(
        "jake", "tsukiChan", "runaDarko", "trym", "soul", "qin", "nikos", "diego", "pink", "morgan", "alfie",
        "ruhi", "amira", "jaro", "hou", "zihao", "almabrava", "bonnie", "boombot", "brody", "bruno",
        "bunnybetty", "dino", "dinorange", "electra", "ella", "finn", "frank", "fresh", "george", "ginger",
        "grandjuke", "hammybee", "helene", "jamie", "jimbo", "kaito", "king", "koral", "lawrence", "liu",
        "lucy", "manny", "missmaia", "mrgobbles", "nflpa", "ninja", "noel", "onihime", "peter", "princek",
        "pumpkinpete", "queenofcards", "redino", "rosie", "runadarko", "saru", "silhouette", "skye", "spike",
        "sprinkle", "superrunnerfresh", "superrunnerjake", "superrunnertricky", "superrunneryutani",
        "tagbot", "tasha", "teabot", "thunder", "thursday", "tricky", "whiterabbit", "yutani", "zoe",
    )

    /**
     * Id board yang dikenal: 8 id PERSIS profil asli
     * user (termasuk ejaan persis "fastFurward")
     * digabung 351 nama aset board Addressables
     *, dideduplikasi peka-huruf dengan
     * mengutamakan ejaan profil asli. Peringatan yang
     * sama seperti daftar karakter berlaku.
     */
    val KNOWN_BOARD_IDS: List<String> = listOf(
        "default", "fastFurward", "spring", "turbostump", "vulkarion", "bouncer", "clockwork", "birdie",
        "14thbirthday", "4thofjuly", "aero", "aerofish", "alarmon", "arara", "arenarider", "arrow",
        "astrobelt", "astronave", "astrotune", "atomictile", "backtothefuture", "badabomb", "bamboo",
        "bambooster", "banana", "bassblaster", "batluck", "baydrifter", "beach", "beachpop", "beelzebook",
        "bengal", "betty", "biasboom", "bigblue", "bigboss", "bigkahuna", "birthday", "birthday2021",
        "birthday2022", "birthday2023", "birthday2024", "birthday2025", "bloomboom", "bloomster", "blueriff",
        "bombbastic", "boombastic", "brainstormer", "brasswhizz", "broom", "bubblegum", "bucklightdeer",
        "buddybear", "bunny", "businesstime", "buzzbny", "camel", "candycrash", "carpdiem", "casket",
        "catalyst", "cathleticride", "chameleon", "champ", "charmer", "cherry", "chicky", "chillout",
        "choochoo", "chopchopboard", "chrome", "circuitbunny", "clockandroll", "cobra", "colorcloud",
        "colourshift", "confetticrush", "cookexpress", "coral", "couchsurfer", "cozycruiser", "crane",
        "crashtest", "croc", "cruiser", "cyannote", "dangerdasher", "daredevil", "deardart", "delivroom",
        "desertracer", "diablo", "digidash", "discovery", "dragon", "dragonboat", "dynastydrifter", "eagle",
        "edinburst", "eggscalibur", "eightball", "electroshock", "endeavour", "energy", "eracer",
        "fallspeed", "fantastic", "fastandfestive", "fauxpunx", "feartractor", "feelingbeachy", "fiesta",
        "finishline", "firedragon", "firefly5", "firestarter", "flabingo", "flamingdoll", "flamingo",
        "flashjet", "flashofflavor", "floatbooster", "flyinghorse", "forestforce", "fourleafflux",
        "foxtrail", "foxtrotter", "frankmobile", "freebird", "freestyler", "freshlove", "futurewave",
        "gadgetforce", "galacticpeel", "ghastlyglider", "gingerboom", "glacier", "glarx3000",
        "glitterblaster", "goat", "gobbletrouble", "goldrush", "gondola", "greatwhite", "groovy",
        "guardboard", "hammer", "heartstopper", "heavymetal", "hexed", "hohohoverboard", "hotdog", "hotrod",
        "hyperviper", "icecool", "icicle", "interstellar", "iscream", "jak", "jamanta", "jazz", "jellyboard",
        "jetaime", "jewelled", "jingledingle", "jingles", "joker", "jouster", "kdillac", "kickoff", "kite",
        "kitty", "koinobori", "lantern", "laserflip", "leaf", "liberty", "lion", "lowrider", "luckyfish",
        "lumberjack", "lunarscroll", "lunarsurfer", "lunartiger", "magiccarpet", "magneato", "majorspeed",
        "mapleleaf", "marbleous", "mayomania", "meangreenmachine", "medal", "meggabite", "midsummer",
        "mizudash", "monster", "moonbiter", "mooncake", "moongazer", "moose", "moped", "mosaic",
        "motormania", "naga", "neoglarx4000", "neoseoul", "nflpabarkley", "nflpabeckham", "nflpabrady",
        "nflpajackson", "nflpamahomes", "nflpaprescott", "nflpaschuster", "nightlute", "nimbuslink",
        "noxdrift", "offroadranger", "olddusty", "orni", "outback", "override", "paintpalette", "panda",
        "parasol", "pathfinder", "pedal", "perfectoplasma", "phantom", "pieceofcake", "pieexpress",
        "pitchdark", "pixelheart", "pixelhoverboard", "pixelperfect", "plankenstein", "prickly",
        "principalsnightmare", "pumpkin", "punk", "purplespin", "queenofhearts", "rabbitracer",
        "radiantrider", "raggedyrunner", "rattrap", "raverider", "ray", "redvelvet", "renegade",
        "retroorange", "retrowave", "rickshaw", "riskyride", "roadrage", "roaringheart", "roarsome",
        "rocket", "rocknriley", "rockstar", "roller", "rollsrabbit", "roorush", "rose", "roto", "royalflash",
        "rudy", "sakarblueice", "sakarcrew", "sakarcrewcrush", "sakarsurfspray", "sakarwildstyle", "sakura",
        "scarab", "scifly", "scoot", "scratchy", "scroll", "secretsociety", "sevenseas", "sewersurfer",
        "shamrockshebang", "sharpeed", "shinsupreme", "shinysurprise", "shuttle", "silhouette",
        "silverflame", "skeletuna", "sketchyskater", "skullfire", "skyrocket", "sleigh", "smokingslime",
        "snowcloud", "snowdown", "snowflake", "spaceship", "speeder", "splash", "sportysummer", "ssskater",
        "stallion", "standingovation", "starboard", "starcruiser", "streetgrace", "streetstyle",
        "suitcasesaga", "sunnysailor", "sunnysideup", "sunset", "superhero", "supersurfer", "sweetchili",
        "sweetelite", "sweetheart", "tagger", "teatimer", "teddy", "teleporter", "templerush",
        "thedelyreious", "thegreenflame", "thunderbolt", "tiki", "torito", "toucan", "trespasser",
        "trickster", "tumi", "turbolove", "turtle", "ukulele", "uprock", "veggievelocity", "viking",
        "viperfish", "waverider", "wayfarer", "windglider", "winduprocket", "woody", "xmas2022", "xtracool",
        "yellowcab", "yellowfellow", "yellowsub", "youarehere", "zapline", "zuperzapper",
    )

    /**
     * Id potret yang dikenal: 11 id PERSIS profil asli
     * user + kandidat berpola dari nama karakter yang
     * dikenal ("<nama>_portrait" dan
     * "<nama>_illustration_portrait" — dua pola yang
     * terbukti di profil asli). Id potret terkunci di
     * layar user yang tidak berpola begini TIDAK ada di
     * daftar ini.
     */
    val KNOWN_PORTRAIT_IDS: List<String> = listOf(
        "jake_portrait", "tricky_portrait", "fresh_portrait", "yutani_portrait", "spike_portrait",
        "ella_portrait", "king_portrait", "tagbot_portrait", "tsukichan_illustration_portrait",
        "runadarko_illustration_portrait", "bubbletea_graffiti_portrait", "alfie_illustration_portrait",
        "alfie_portrait", "almabrava_illustration_portrait", "almabrava_portrait",
        "bonnie_illustration_portrait", "bonnie_portrait", "boombot_illustration_portrait",
        "boombot_portrait", "brody_illustration_portrait", "brody_portrait", "bruno_illustration_portrait",
        "bruno_portrait", "bunnybetty_illustration_portrait", "bunnybetty_portrait",
        "dino_illustration_portrait", "dino_portrait", "dinorange_illustration_portrait",
        "dinorange_portrait", "electra_illustration_portrait", "electra_portrait",
        "ella_illustration_portrait", "finn_illustration_portrait", "finn_portrait",
        "frank_illustration_portrait", "frank_portrait", "fresh_illustration_portrait",
        "george_illustration_portrait", "george_portrait", "ginger_illustration_portrait", "ginger_portrait",
        "grandjuke_illustration_portrait", "grandjuke_portrait", "hammybee_illustration_portrait",
        "hammybee_portrait", "helene_illustration_portrait", "helene_portrait", "jake_illustration_portrait",
        "jamie_illustration_portrait", "jamie_portrait", "jimbo_illustration_portrait", "jimbo_portrait",
        "kaito_illustration_portrait", "kaito_portrait", "king_illustration_portrait",
        "koral_illustration_portrait", "koral_portrait", "lawrence_illustration_portrait",
        "lawrence_portrait", "liu_illustration_portrait", "liu_portrait", "lucy_illustration_portrait",
        "lucy_portrait", "manny_illustration_portrait", "manny_portrait", "missmaia_illustration_portrait",
        "missmaia_portrait", "mrgobbles_illustration_portrait", "mrgobbles_portrait",
        "nflpa_illustration_portrait", "nflpa_portrait", "ninja_illustration_portrait", "ninja_portrait",
        "noel_illustration_portrait", "noel_portrait", "onihime_illustration_portrait", "onihime_portrait",
        "peter_illustration_portrait", "peter_portrait", "princek_illustration_portrait", "princek_portrait",
        "pumpkinpete_illustration_portrait", "pumpkinpete_portrait", "queenofcards_illustration_portrait",
        "queenofcards_portrait", "redino_illustration_portrait", "redino_portrait",
        "rosie_illustration_portrait", "rosie_portrait", "runadarko_portrait", "saru_illustration_portrait",
        "saru_portrait", "silhouette_illustration_portrait", "silhouette_portrait",
        "skye_illustration_portrait", "skye_portrait", "spike_illustration_portrait",
        "sprinkle_illustration_portrait", "sprinkle_portrait", "superrunnerfresh_illustration_portrait",
        "superrunnerfresh_portrait", "superrunnerjake_illustration_portrait", "superrunnerjake_portrait",
        "superrunnertricky_illustration_portrait", "superrunnertricky_portrait",
        "superrunneryutani_illustration_portrait", "superrunneryutani_portrait",
        "tagbot_illustration_portrait", "tasha_illustration_portrait", "tasha_portrait",
        "teabot_illustration_portrait", "teabot_portrait", "thunder_illustration_portrait",
        "thunder_portrait", "thursday_illustration_portrait", "thursday_portrait",
        "tricky_illustration_portrait", "tsukichan_portrait", "whiterabbit_illustration_portrait",
        "whiterabbit_portrait", "yutani_illustration_portrait", "zoe_illustration_portrait", "zoe_portrait",
    )

    /**
     * Id frame yang dikenal: default_frame (dimiliki
     * contoh asli) + dua skinLine dari leveledEntries
     * berkas frame contoh asli itu sendiri
     * (collection_revamp_frame, subway_pvp_frame).
     * Apakah menambahkannya ke owned langsung membuka
     * frame-nya BELUM terbukti (keduanya entri
     * berjenjang di data game) — dialog tombol menyebut
     * ini apa adanya.
     */
    val KNOWN_FRAME_IDS: List<String> = listOf(
        "default_frame", "collection_revamp_frame", "subway_pvp_frame",
    )

    /**
     * Id background yang dikenal: hanya default_background
     * (satu-satunya di contoh asli; katalog background
     * lengkap ada di gamedata tower yang masih
     * terenkripsi). Tombol buka-semua background akan
     * melaporkan tidak ada kandidat sampai ada sumber
     * katalog baru.
     */
    val KNOWN_BACKGROUND_IDS: List<String> = listOf(
        "default_background",
    )

    /**
     * Nama tampil lencana (achievement) Bahasa Indonesia
     * RESMI dari data game v3.72.10 (push81): dipanen dari
     * bundle lokalisasi Addressables
     * `localization_strings_id` (kunci
     * `achievements.<kunci>.title`), dipetakan dari
     * `achievementData` gamedata Tower perangkat
     * (objective.title per id) dan tervalidasi silang:
     * tierGoals gamedata == goals di achievements.json
     * asli user untuk 40/40 id. TIDAK ada achievement_15
     * di data game (id melompat _14 -> _16). Nama murni
     * data TAMPILAN: nilai yang ditulis ke berkas tetap
     * id persis; id di luar peta ini tampil apa adanya.
     */
    val BADGE_NAMES_ID: Map<String, String> = mapOf(
        "achievement_01" to "Pemburu Trofi",
        "achievement_02" to "Pemburu Trofi Super",
        "achievement_03" to "Bantuan",
        "achievement_04" to "Makin Banyak, Makin Meriah",
        "achievement_05" to "Agen Surfer Super",
        "achievement_06" to "Pemburu Huruf",
        "achievement_07" to "Pengendara Papan",
        "achievement_08" to "Selalu Di Puncak",
        "achievement_09" to "Aku Berkuasa",
        "achievement_10" to "Terlihat Bagus",
        "achievement_11" to "Hindari Koin",
        "achievement_12" to "Master Misi",
        "achievement_13" to "Surfer Emas",
        "achievement_14" to "Pelompat Tinggi",
        "achievement_16" to "Master Kunci",
        "achievement_17" to "Maestro Misteri",
        "achievement_18" to "Tanpa Akrobat",
        "achievement_19" to "Keseruan Akhir Pekan",
        "achievement_20" to "Jagoan Akhir Pekan",
        "achievement_21" to "Bebek Keberuntungan",
        "achievement_22" to "Maestro Misteri Super",
        "achievement_23" to "Surfer Berlian",
        "achievement_24" to "Terus Lurus",
        "achievement_25" to "Pesta Nonton",
        "achievement_26" to "Tantangan Diterima",
        "achievement_27" to "Sapu Bersih",
        "achievement_28" to "Hanya Ada Satu Pemenang",
        "achievement_29" to "Tur Dunia",
        "achievement_30" to "Surfer Sosial",
        "achievement_31" to "Sebar Permen",
        "achievement_32" to "Lomba Melawan Waktu",
        "achievement_33" to "Foto Sempurna",
        "achievement_34" to "Terungkap",
        "achievement_35" to "Pengganda Super",
        "achievement_36" to "Sahabat Brawl",
        "achievement_37" to "Bintang Liga",
        "achievement_38" to "Pelari Super",
        "achievement_39" to "Sangat Populer",
        "achievement_40" to "Pertemuan Darurat",
        "achievement_41" to "Kamu dijebak",
    )

    /**
     * Label tampil lencana untuk pemilih dan daftar
     * entri: "Nama (achievement_XX)" — nama Bahasa
     * Indonesia persis tampilan game di depan, id tetap
     * terlihat; id tak dikenal tampil mentah apa adanya.
     */
    fun badgeDisplay(id: String): String =
        BADGE_NAMES_ID[id]?.let { "$it ($id)" } ?: id
}
