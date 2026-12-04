package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * Save Happy Mall Story (com.happylabs.happymall2) — v1.24.0.
 *
 * Format terverifikasi di file asli user (save.dat 964 byte,
 * SHA-256 cocok) dan acuan:
 *
 * save.dat — semua integer u32 little-endian:
 *  +0x00 version (3; legacy 2)
 *  +0x04 xor_key (acak per save, TERSIMPAN di file — bukan
 *  kunci hardcoded/perangkat)
 *  --- dari +0x08 semua kata 32-bit LE di-XOR xor_key ---
 *  header v3 (0x98 byte): field_a, SHA-256 payload
 *, offset 7 seksi +8*i (koordinat blob =
 *  header ikut dihitung, seksi pertama di 0x98), ukuran
 *  payload, lalu stream zlib.
 *  header v2 (0x78 byte): SHA-256, ukuran,
 *  stream zlib, tanpa offset seksi.
 *  Payload terdekompres = gabungan 7 seksi serialisasi
 *  biner (PlayerData, ItemManager, NPCData,
 *  MapObjectManager, TourData, RewardsData, InventoryData).
 *
 * Game menulis zlib level 1 (terbukti: zlib.compress
 * (payload, 1) atas payload file asli user menghasilkan
 * stream yang byte-identik) — build memakai level yang
 * sama, jadi rakit ulang tanpa edit byte-identik.
 *
 * acct.bin — struct CAccountData mentah 296 byte, TANPA
 * enkripsi; di aplikasi hanya ditampilkan (satu entri hex
 * hanya-lihat).
 */
object HappyMallSave {

    const val HEADER_V3 = 0x98
    const val HEADER_V2 = 0x78
    const val ACCT_SIZE = 296

    val SECTION_NAMES: List<String> = listOf(
        "PlayerData", "ItemManager", "NPCData", "MapObjectManager",
        "TourData", "RewardsData", "InventoryData",
    )

    /** Dokumen save.dat ter-parse: header + payload + seksi. */
    class Doc(
        val version: Int,
        val xorKey: Int,
        val fieldA: Int,
        val headerSize: Int,
        /** Payload terdekompres utuh (gabungan semua seksi). */
        val payload: ByteArray,
        /** Offset 7 seksi dalam koordinat blob; null untuk v2. */
        val sectionOffsets: List<Int>?,
    ) {
        /**
         * Rentang [awal, akhir) tiap seksi dalam koordinat
         * payload. v2: satu rentang = payload utuh.
         */
        fun sectionRanges(): List<Pair<Int, Int>> {
            val offs = sectionOffsets
                ?: return listOf(0 to payload.size)
            val out = ArrayList<Pair<Int, Int>>(offs.size)
            for (i in offs.indices) {
                val s = offs[i] - headerSize
                val e = if (i + 1 < offs.size) offs[i + 1] - headerSize
                else payload.size
                out.add(s to e)
            }
            return out
        }

        /** Isi mentah seksi ke-[index] dari payload asli. */
        fun sectionBytes(index: Int): ByteArray {
            val (s, e) = sectionRanges()[index]
            return payload.copyOfRange(s, e)
        }
    }

    private fun readU32LE(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or
            ((b[off + 1].toInt() and 0xFF) shl 8) or
            ((b[off + 2].toInt() and 0xFF) shl 16) or
            ((b[off + 3].toInt() and 0xFF) shl 24)

    private fun writeU32LE(b: ByteArray, off: Int, v: Int) {
        b[off] = (v and 0xFF).toByte()
        b[off + 1] = ((v ushr 8) and 0xFF).toByte()
        b[off + 2] = ((v ushr 16) and 0xFF).toByte()
        b[off + 3] = ((v ushr 24) and 0xFF).toByte()
    }

    private fun readU16LE(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)

    private fun writeU16LE(b: ByteArray, off: Int, v: Int) {
        b[off] = (v and 0xFF).toByte()
        b[off + 1] = ((v ushr 8) and 0xFF).toByte()
    }

    /** XOR setiap kata 32-bit LE penuh mulai offset 8 (simetris). */
    private fun xorWords(data: ByteArray, key: Int): ByteArray {
        val out = data.copyOf()
        var off = 8
        while (off + 4 <= out.size) {
            writeU32LE(out, off, readU32LE(out, off) xor key)
            off += 4
        }
        return out
    }

    private fun inflate(data: ByteArray): ByteArray? {
        val inf = Inflater()
        inf.setInput(data)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        try {
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n == 0) break
                out.write(buf, 0, n)
            }
        } catch (e: Exception) {
            return null
        } finally {
            inf.end()
        }
        return if (inf.finished()) out.toByteArray() else null
    }

    private fun deflate(data: ByteArray, level: Int): ByteArray {
        val def = Deflater(level)
        def.setInput(data)
        def.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (!def.finished()) {
            val n = def.deflate(buf)
            out.write(buf, 0, n)
        }
        def.end()
        return out.toByteArray()
    }

    /**
     * Parse save.dat. Ketat: versi 2/3, stream zlib utuh,
     * ukuran payload cocok dengan header, dan SHA-256
     * payload WAJIB cocok dengan yang tersimpan di header
     * (jadi deteksi otomatis tidak salah tembak file lain).
     * Null bila tidak cocok.
     */
    fun parse(bytes: ByteArray): Doc? {
        if (bytes.size < 8) return null
        val version = readU32LE(bytes, 0)
        if (version != 2 && version != 3) return null
        val key = readU32LE(bytes, 4)
        val plain = xorWords(bytes, key)
        val headerSize = if (version == 3) HEADER_V3 else HEADER_V2
        if (plain.size <= headerSize) return null
        val shaOff = if (version == 3) 0x18 else 0x14
        val shaStored = plain.copyOfRange(shaOff, shaOff + 32)
        val payloadSize = readU32LE(plain, if (version == 3) 0x70 else 0x54)
        if (payloadSize <= 0) return null
        val fieldA = if (version == 3) readU32LE(plain, 0x08) else 0
        val offsets = if (version == 3) {
            (0 until 7).map { readU32LE(plain, 0x38 + 8 * it) }
        } else {
            null
        }
        val payload = inflate(plain.copyOfRange(headerSize, plain.size))
            ?: return null
        if (payload.size != payloadSize) return null
        val shaReal = MessageDigest.getInstance("SHA-256").digest(payload)
        if (!shaReal.contentEquals(shaStored)) return null
        if (offsets != null) {
            // Offset harus menaik dan di dalam blob.
            for (i in offsets.indices) {
                if (offsets[i] < headerSize ||
                    offsets[i] > headerSize + payload.size
                ) {
                    return null
                }
                if (i > 0 && offsets[i] < offsets[i - 1]) return null
            }
        }
        return Doc(version, key, fieldA, headerSize, payload, offsets)
    }

    fun isHappyMallFile(bytes: ByteArray): Boolean = parse(bytes) != null

    /** acct.bin: struct mentah tepat 296 byte, tanpa magic. */
    fun isAcctFile(bytes: ByteArray): Boolean = bytes.size == ACCT_SIZE

    /**
     * Rakit ulang save.dat dari [doc] dengan isi seksi baru
     * ([sections] mengikuti urutan Doc.sectionRanges: 7
     * seksi untuk v3, 1 blob payload utuh untuk v2).
     * field_a + xor_key dipertahankan; offset seksi dihitung
     * ulang (celah antar seksi, bila ada, disalin dari
     * payload asli); SHA-256 dihitung ulang. Tanpa edit,
     * hasil byte-identik dengan file asli (header asli
     * memang nol di luar field yang ditulis di sini —
     * terverifikasi di file asli user).
     */
    fun build(doc: Doc, sections: List<ByteArray>): ByteArray {
        val newPayload: ByteArray
        val newOffsets: List<Int>?
        if (doc.version == 3) {
            val ranges = doc.sectionRanges()
            require(sections.size == ranges.size) {
                "Jumlah seksi tidak cocok: ${sections.size} vs ${ranges.size}"
            }
            val out = ByteArrayOutputStream()
            val offs = ArrayList<Int>(ranges.size)
            var pos = 0
            for (i in ranges.indices) {
                val (s, e) = ranges[i]
                if (s > pos) out.write(doc.payload, pos, s - pos)
                offs.add(doc.headerSize + out.size())
                out.write(sections[i])
                pos = e
            }
            if (pos < doc.payload.size) {
                out.write(doc.payload, pos, doc.payload.size - pos)
            }
            newPayload = out.toByteArray()
            newOffsets = offs
        } else {
            require(sections.size == 1) { "v2 butuh tepat 1 blob payload" }
            newPayload = sections[0]
            newOffsets = null
        }
        val header = ByteArray(doc.headerSize)
        writeU32LE(header, 0, doc.version)
        writeU32LE(header, 4, doc.xorKey)
        val sha = MessageDigest.getInstance("SHA-256").digest(newPayload)
        if (doc.version == 3) {
            writeU32LE(header, 0x08, doc.fieldA)
            sha.copyInto(header, 0x18)
            for (i in 0 until 7) {
                writeU32LE(header, 0x38 + 8 * i, newOffsets!![i])
            }
            writeU32LE(header, 0x70, newPayload.size)
        } else {
            sha.copyInto(header, 0x14)
            writeU32LE(header, 0x54, newPayload.size)
        }
        // Level 1 = yang dipakai game (byte-identik).
        val blob = header + deflate(newPayload, Deflater.BEST_SPEED)
        return xorWords(blob, doc.xorKey)
    }

    /** Byte -> hex huruf kecil tanpa pemisah (untuk entri editor). */
    fun bytesToHex(data: ByteArray): String {
        val sb = StringBuilder(data.size * 2)
        for (b in data) {
            val v = b.toInt() and 0xFF
            sb.append(HEX_DIGITS[v ushr 4])
            sb.append(HEX_DIGITS[v and 0x0F])
        }
        return sb.toString()
    }

    /** Hex -> byte; null bila ada karakter non-hex / panjang ganjil. */
    fun hexToBytes(text: String): ByteArray? {
        val t = text.replace(WS_RUN, "")
        if (t.length % 2 != 0) return null
        val out = ByteArray(t.length / 2)
        var i = 0
        while (i < t.length) {
            val hi = Character.digit(t[i], 16)
            val lo = Character.digit(t[i + 1], 16)
            if (hi < 0 || lo < 0) return null
            out[i / 2] = ((hi shl 4) or lo).toByte()
            i += 2
        }
        return out
    }

    // ================================================================
    // AUDIT SEKSI (v1.25.0) — port setia parse-sections /
    // apply_edits acuan: parse mengonsumsi tiap seksi
    // persis, rebuild byte-identik. Nilai di file POLOS —
    // obfuscation XOR hanya di memori game.
    //
    // Semantik rebuild sama seperti acuan: field
    // teredit di-patch ke salinan payload asli; semua byte lain
    // (blok unknown, rekaman bersarang, ekor subkelas)
    // dipertahankan verbatim, jadi tanpa edit hasilnya
    // byte-identik dan tidak ada byte yang hilang/bergeser.
    //
    // Field hitungan struktural (entryCount, shopItemCount,
    // floorCount, npcCount, buildingCount, itemUseCount,
    // countA/countB, itemCount InventoryData) ditampilkan
    // bernama tetapi HANYA-LIHAT: mengubahnya tanpa mengubah
    // isi daftarnya akan mengacaukan parse game (sama seperti
    // keputusan read-only countA/countB di tool audit).
    // ================================================================

    enum class FieldKind { U8, U16, I16, U32, I32, F32, STRZ, RAW }

    /** Satu field bernama di dalam seksi payload. */
    class Field(
        /** Path ala acuan, mis. "PlayerData.coins". */
        val path: String,
        val sectionIndex: Int,
        /** Offset absolut dalam payload terdekompres. */
        val off: Int,
        val kind: FieldKind,
        /** Lebar field dalam byte (untuk STRZ/RAW: panjang blok). */
        val size: Int,
        /** Long (numerik), Float (F32), String (STRZ), ByteArray (RAW). */
        val value: Any,
        val editable: Boolean,
        /** Label bukti (TERBUKTI/INDIKASI/unknown) + keterangan. */
        val note: String,
    )

    /** Pengumpul field satu seksi (base = awal seksi di payload). */
    private class Collector(
        private val b: ByteArray,
        private val base: Int,
        private val sectionIndex: Int,
    ) {
        val fields = ArrayList<Field>()

        fun buffer(): ByteArray = b
        fun baseOffset(): Int = base

        fun num(
            path: String, off: Int, kind: FieldKind,
            editable: Boolean, note: String,
        ): Long {
            val abs = base + off
            val v: Long = when (kind) {
                FieldKind.U8 -> (b[abs].toInt() and 0xFF).toLong()
                FieldKind.U16 -> readU16LE(b, abs).toLong()
                FieldKind.I16 -> readU16LE(b, abs).toShort().toLong()
                FieldKind.U32 -> readU32LE(b, abs).toLong() and 0xFFFFFFFFL
                FieldKind.I32 -> readU32LE(b, abs).toLong()
                else -> throw IllegalArgumentException("bukan numerik: $kind")
            }
            val size = when (kind) {
                FieldKind.U8 -> 1
                FieldKind.U16, FieldKind.I16 -> 2
                else -> 4
            }
            fields.add(Field(path, sectionIndex, abs, kind, size, v, editable, note))
            return v
        }

        fun f32(path: String, off: Int, editable: Boolean, note: String): Float {
            val v = Float.fromBits(readU32LE(b, base + off))
            fields.add(Field(path, sectionIndex, base + off, FieldKind.F32, 4, v, editable, note))
            return v
        }

        fun raw(path: String, off: Int, size: Int, note: String) {
            val v = b.copyOfRange(base + off, base + off + size)
            fields.add(Field(path, sectionIndex, base + off, FieldKind.RAW, size, v, false, note))
        }

        fun strz(
            path: String, off: Int, size: Int,
            editable: Boolean, note: String,
        ): String {
            val raw = b.copyOfRange(base + off, base + off + size)
            var end = raw.indexOf(0)
            if (end < 0) end = raw.size
            val txt = String(raw, 0, end, Charsets.UTF_8)
            fields.add(Field(path, sectionIndex, base + off, FieldKind.STRZ, size, txt, editable, note))
            return txt
        }
    }

    // ---- PlayerData (CPlayerData::SaveGame/LoadGame, 0xE0 byte) ----
    private fun parsePlayerData(c: Collector): Int {
        val p = "PlayerData"
        c.num("$p.version", 0x00, FieldKind.U32, false, "TERBUKTI SaveGame (=1)")
        c.num("$p.coins", 0x04, FieldKind.U32, true, "TERBUKTI CPlayerData::GetCoins (nilai polos di file)")
        c.num("$p.diamonds", 0x08, FieldKind.U32, true, "TERBUKTI CPlayerData::GetDiamonds")
        c.num("$p.bgmEnabled", 0x0C, FieldKind.U8, true, "TERBUKTI IsBGMEnabled")
        c.num("$p.seEnabled", 0x0D, FieldKind.U8, true, "TERBUKTI IsSEEnabled")
        c.num("$p.advertisementRemoved", 0x0E, FieldKind.U8, true, "TERBUKTI IsAdvertisementRemoved")
        c.num("$p.unknown_0f", 0x0F, FieldKind.U8, false, "unknown")
        c.num("$p.language", 0x10, FieldKind.U32, true, "TERBUKTI GetLanguage (EFONT_LANGUAGE)")
        c.num("$p.unknown_14", 0x14, FieldKind.U32, false, "unknown")
        c.num("$p.maxWorker", 0x18, FieldKind.U32, true, "TERBUKTI GetMaxWorker")
        c.strz("$p.name", 0x1C, 0x40, true, "TERBUKTI GetName/SetName (char[0x40], NUL-padded)")
        c.num("$p.avatarID", 0x5C, FieldKind.U32, true, "TERBUKTI GetAvatarID")
        c.num("$p.donatedCoinNum", 0x60, FieldKind.U32, true, "TERBUKTI GetDonatedCoinNum")
        c.num("$p.tutorialStep", 0x64, FieldKind.U32, true, "TERBUKTI GetTutorialStep")
        c.num("$p.fraudulentFlag", 0x68, FieldKind.U8, false, "TERBUKTI IsFraudulent — flag tamper CDataHasher; hanya-lihat karena bila != 0 game membuat GetCoins/GetDiamonds mengembalikan 0")
        c.num("$p.notificationsOff", 0x69, FieldKind.U8, true, "TERBUKTI IsNotificationsEnabled mengembalikan byte ini == 0")
        c.num("$p.touristClickingEnabled", 0x6A, FieldKind.U8, true, "TERBUKTI IsTouristClickingEnabled")
        c.num("$p.unknown_6b", 0x6B, FieldKind.U8, false, "unknown")
        c.num("$p.playTimeLapsed", 0x6C, FieldKind.U32, true, "TERBUKTI GetPlayTimeLapsed")
        c.num("$p.reserved_xorCoins", 0x70, FieldKind.U32, false, "TERBUKTI SaveGame menulis 0 (slot XOR koin di memori, tidak disimpan)")
        c.num("$p.reserved_xorDiamonds", 0x74, FieldKind.U32, false, "TERBUKTI SaveGame menulis 0 (slot XOR berlian di memori, tidak disimpan)")
        c.num("$p.largeStatusBarEnable", 0x78, FieldKind.U8, true, "TERBUKTI IsLargeStatusBarEnable")
        c.num("$p.multiStoryVisitDisabled", 0x79, FieldKind.U8, true, "TERBUKTI IsMultiStoryVisitDisabled")
        c.num("$p.subscriptionActive", 0x7A, FieldKind.U8, true, "TERBUKTI IsSubscriptionActive")
        c.num("$p.unknown_7b", 0x7B, FieldKind.U8, false, "unknown")
        c.num("$p.houseAdFetchTime", 0x7C, FieldKind.U32, false, "TERBUKTI GetHouseAdFetchTime")
        c.raw("$p.unknown_80", 0x80, 0x60, "unknown (wilayah struct verbatim; dipertahankan apa adanya)")
        return 0xE0
    }

    // ---- ItemManager (CItemManager; konten 0x168 + 16/shop entri, lalu padding nol) ----
    private fun parseItemManager(c: Collector): Int {
        val p = "ItemManager"
        c.num("$p.version", 0x00, FieldKind.U32, false, "TERBUKTI SaveGame (=1)")
        c.num("$p.itemTypeCount", 0x04, FieldKind.U32, false, "TERBUKTI SaveGame menulis konstan 0x57 = 87 (struktural — hanya lihat)")
        val n = c.num("$p.shopItemCount", 0x08, FieldKind.U32, false, "TERBUKTI SaveGame (ukuran vektor toko; struktural — hanya lihat)")
        for (i in 0 until 87) {
            c.num("$p.itemCount[$i]", 0x0C + 4 * i, FieldKind.U32, true, "TERBUKTI GetItemCount/AddItem (jumlah kepemilikan per indeks EITEM_NAME)")
        }
        for (i in 0 until n.toInt()) {
            val e = 0x168 + 16 * i
            c.num("$p.shopItem[$i].itemName", e, FieldKind.U32, false, "TERBUKTI GetShopItem (kunci EITEM_NAME)")
            c.num("$p.shopItem[$i].unknown_04", e + 4, FieldKind.U32, false, "unknown (INDIKASI stok/syarat level)")
            c.num("$p.shopItem[$i].coinCost", e + 8, FieldKind.U32, true, "TERBUKTI GetShopCoinCost")
            c.num("$p.shopItem[$i].diamondCost", e + 12, FieldKind.U32, true, "TERBUKTI GetShopDiamondCost")
        }
        return 0x168 + 16 * n.toInt()
    }

    // ---- NPCData (CNPCData; header 0x30 + entri) ----
    private fun parseNpcData(c: Collector): Int {
        val p = "NPCData"
        c.num("$p.version", 0x00, FieldKind.U32, false, "TERBUKTI SaveGame (=1)")
        val n = c.num("$p.entryCount", 0x04, FieldKind.U32, false, "TERBUKTI SaveGame (ukuran std::map; struktural — hanya lihat)")
        c.raw("$p.fixedBlock_08", 0x08, 0x28, "unknown (blok tetap objek CNPCData; dipertahankan apa adanya)")
        var pos = 0x30
        for (i in 0 until n.toInt()) {
            c.num("$p.entry[$i].npcType", pos, FieldKind.U32, false, "TERBUKTI LoadGame (kunci map ENPC_TYPE)")
            c.num("$p.entry[$i].bonusMaxCoin", pos + 4, FieldKind.U32, true, "TERBUKTI CNPCData::GetBonusMaxCoin")
            val m = c.num("$p.entry[$i].itemUseCount", pos + 8, FieldKind.U32, false, "TERBUKTI LoadGame (jumlah pasangan itemUse; struktural — hanya lihat)")
            pos += 12
            for (j in 0 until m.toInt()) {
                c.num("$p.entry[$i].itemUse[$j].itemType", pos, FieldKind.U32, false, "TERBUKTI CNPCData::GetItemUse")
                c.num("$p.entry[$i].itemUse[$j].useCount", pos + 4, FieldKind.U32, false, "TERBUKTI CNPCData::GetItemUse")
                pos += 8
            }
        }
        return pos
    }

    // ---- MapObjectManager (CMapObjectManager) ----
    private fun parseNpcRecord(c: Collector, p: String, pos: Int, secEnd: Int): Int {
        val size = c.num("$p.dataSize", pos, FieldKind.U32, false, "TERBUKTI CMapObjectManager::LoadData (ukuran rekaman tanpa awalan; struktural — hanya lihat)")
        val total = 4L + size
        require(pos + total <= secEnd) { "rekaman NPC melebihi seksi" }
        c.raw(p, pos, total.toInt(), "Rekaman NPC mentah (inti CMapObject + CNPCObject + perintah 40 byte; dipertahankan apa adanya)")
        return pos + total.toInt()
    }

    private fun parseBuildingRecord(c: Collector, p: String, pos: Int, secEnd: Int): Int {
        val w = readU32LE(cBytes(c), cBase(c) + pos)
        val size = w ushr 16
        require(pos + 4 + size <= secEnd) { "rekaman bangunan melebihi seksi" }
        c.num("$p.buildingType", pos, FieldKind.U16, false, "TERBUKTI CMapObjectManager::LoadData (CreateBuilding, EBUILDING_TYPE)")
        c.num("$p.dataSize", pos + 2, FieldKind.U16, false, "TERBUKTI CMapObjectManager::LoadData (struktural — hanya lihat)")
        val rec = pos + 4
        val b = rec + 12 // awal badan CBaseBuildingObject
        var baseOk = size >= 12 + 0x68 && readU32LE(cBytes(c), cBase(c) + b) == 1
        if (baseOk) {
            val la = cByte(c, b + 0x15)
            val lb = cByte(c, b + 0x16)
            var used = 12L + 0x68 + la * 4L + lb * 8L
            for (k in 0 until 4) {
                used += (readU32LE(cBytes(c), cBase(c) + b + 0x30 + 4 * k).toLong() and 0xFFFFFFFFL) * 4L
            }
            baseOk = used <= size
            if (baseOk) {
                c.num("$p.base.earnings", b + 0x24, FieldKind.U16, true, "TERBUKTI CBaseBuildingObject::GetEarnings (nilai polos di file)")
            }
        }
        c.raw(p, pos, 4 + size, if (baseOk) {
            "Rekaman bangunan mentah (inti + badan CBaseBuildingObject + daftar + ekor subkelas; dipertahankan apa adanya — earnings bisa diedit lewat field base.earnings)"
        } else {
            "Rekaman bangunan mentah yang tidak mengikuti tata letak CBaseBuildingObject (dipertahankan apa adanya)"
        })
        return rec + size
    }

    private fun parseMapObjects(c: Collector, seclen: Int): Int {
        val p = "MapObjectManager"
        c.num("$p.version", 0x00, FieldKind.U32, false, "TERBUKTI SaveData (=1)")
        c.num("$p.unknown_04", 0x04, FieldKind.U32, false, "unknown (nilai mirip hash)")
        c.num("$p.unknown_08", 0x08, FieldKind.U8, false, "unknown")
        val floors = c.num("$p.floorCount", 0x09, FieldKind.U8, false, "TERBUKTI SaveData (ukuran vektor lantai; struktural — hanya lihat)")
        c.num("$p.unknown_0a", 0x0A, FieldKind.U16, false, "unknown")
        c.num("$p.unknown_0c", 0x0C, FieldKind.U32, false, "unknown (nilai mirip hash)")
        c.num("$p.unknown_10", 0x10, FieldKind.U32, false, "unknown")
        c.num("$p.unknown_14", 0x14, FieldKind.U32, false, "unknown (pola bit mirip float; tipe belum terbukti)")
        c.raw("$p.dataHash_18", 0x18, 0x20, "INDIKASI blok CDataHasher (nilai 16 byte disimpan dua kali; dipertahankan apa adanya)")
        c.raw("$p.reserved_38", 0x38, 8, "TERBUKTI SaveData menolkan (dipertahankan apa adanya)")
        var pos = 0x40
        for (li in 0 until floors.toInt()) {
            val l = "$p.level[$li]"
            c.num("$l.field_00", pos, FieldKind.U32, false, "unknown (kata pertama struct lantai)")
            val nn = c.num("$l.npcCount", pos + 4, FieldKind.U32, false, "TERBUKTI SaveData/LoadData (struktural — hanya lihat)")
            val nb = c.num("$l.buildingCount", pos + 8, FieldKind.U32, false, "TERBUKTI SaveData/LoadData (struktural — hanya lihat)")
            c.raw("$l.dataHash_0c", pos + 0x0C, 0x20, "INDIKASI blok CDataHasher (dipertahankan apa adanya)")
            c.raw("$l.reserved_2c", pos + 0x2C, 4, "TERBUKTI SaveData menolkan (dipertahankan apa adanya)")
            pos += 0x30
            for (i in 0 until nn.toInt()) {
                pos = parseNpcRecord(c, "$l.npc[$i]", pos, seclen)
            }
            for (i in 0 until nb.toInt()) {
                pos = parseBuildingRecord(c, "$l.building[$i]", pos, seclen)
            }
        }
        return pos
    }

    // ---- TourData (CTourData, dump struct 0xC0) ----
    private fun parseTourData(c: Collector): Int {
        val p = "TourData"
        c.num("$p.version", 0x00, FieldKind.U32, false, "TERBUKTI LoadGame memeriksa == 1")
        c.num("$p.tourState", 0x04, FieldKind.U32, true, "TERBUKTI CTourData::GetTourState")
        c.num("$p.tourEndTime", 0x08, FieldKind.U32, true, "TERBUKTI GetTimeRemainingSec (waktu unix; sisa = end - now, maks 43200 dtk)")
        c.raw("$p.unknown_0c", 0x0C, 0x20, "unknown (dipertahankan apa adanya)")
        c.strz("$p.helperID", 0x2C, 0x20, false, "TERBUKTI GetHelperID (ukuran INDIKASI dari kedekatan field)")
        c.strz("$p.helperName", 0x4C, 0x40, true, "TERBUKTI GetHelperName (ukuran INDIKASI dari kedekatan field)")
        c.num("$p.helperLevel", 0x8C, FieldKind.U8, true, "TERBUKTI GetHelperLevel")
        c.num("$p.helperAvatarID", 0x8D, FieldKind.U8, false, "TERBUKTI GetHelperAvatarID")
        c.num("$p.helpedFlag", 0x8E, FieldKind.U8, false, "TERBUKTI IsHelped")
        c.num("$p.durationHoursSet", 0x8F, FieldKind.U8, false, "TERBUKTI GetDurationHoursSet")
        c.raw("$p.unknown_90", 0x90, 0x30, "unknown (dipertahankan apa adanya)")
        return 0xC0
    }

    // ---- RewardsData (CRewardsData; header 0x38 + daftar A/B) ----
    private fun parseRewardsData(c: Collector): Int {
        val p = "RewardsData"
        c.num("$p.version", 0x00, FieldKind.U32, false, "TERBUKTI SaveData memaksa 2")
        c.num("$p.unknown_04", 0x04, FieldKind.U32, false, "unknown")
        val na = c.num("$p.countA", 0x08, FieldKind.U32, false, "TERBUKTI LoadData/GetDataSize (struktural — hanya lihat)")
        val nb = c.num("$p.countB", 0x0C, FieldKind.U32, false, "TERBUKTI LoadData/GetDataSize (struktural — hanya lihat)")
        c.raw("$p.headerReserved_10", 0x10, 0x28, "unknown (sisa header verbatim 0x38 byte; dipertahankan apa adanya)")
        var pos = 0x38
        for (i in 0 until na.toInt()) {
            c.num("$p.listA[$i].f0", pos, FieldKind.U32, false, "unknown (field node +8 di LoadData)")
            c.num("$p.listA[$i].f1", pos + 4, FieldKind.U32, false, "unknown (field node +0x0c di LoadData)")
            pos += 8
        }
        for (i in 0 until nb.toInt()) {
            c.num("$p.listB[$i].typeId", pos, FieldKind.U32, false, "INDIKASI id tipe reward/quest (LoadData memperlakukan khusus 0x18/0x19)")
            c.num("$p.listB[$i].f1", pos + 4, FieldKind.U32, false, "unknown")
            c.num("$p.listB[$i].b08", pos + 8, FieldKind.U8, false, "unknown")
            c.num("$p.listB[$i].u16_09", pos + 9, FieldKind.U16, false, "unknown")
            c.num("$p.listB[$i].b11", pos + 11, FieldKind.U8, false, "unknown")
            pos += 12
        }
        return pos
    }

    // ---- InventoryData (CInventoryData) ----
    private fun parseInventoryData(c: Collector): Int {
        val p = "InventoryData"
        c.strz("$p.magic", 0x00, 4, false, "TERBUKTI \"INVT\"")
        c.strz("$p.formatVersion", 0x04, 4, false, "TERBUKTI \"1001\"")
        val n = c.num("$p.itemCount", 0x08, FieldKind.U32, false, "TERBUKTI LoadData (struktural — hanya lihat)")
        c.num("$p.unknown_0c", 0x0C, FieldKind.U32, false, "unknown")
        var pos = 0x10
        for (i in 0 until n.toInt()) {
            val ds = c.num("$p.item[$i].dataSize", pos, FieldKind.U32, false, "TERBUKTI GetDataSize (struktural — hanya lihat)")
            c.num("$p.item[$i].buildingType", pos + 4, FieldKind.U32, false, "TERBUKTI LoadData (objek+0x48)")
            c.raw("$p.item[$i].record", pos + 8, ds.toInt(), "unknown (data save bangunan tersimpan, format rekaman sama seperti MapObjectManager; dipertahankan apa adanya)")
            pos += 8 + ds.toInt()
        }
        return pos
    }

    // Akses byte mentah untuk parser MapObjectManager (Collector
    // menyembunyikan buffer; fungsi kecil ini menjaga keterbacaan).
    private fun cBytes(c: Collector): ByteArray = c.buffer()
    private fun cBase(c: Collector): Int = c.baseOffset()
    private fun cByte(c: Collector, off: Int): Int =
        c.buffer()[c.baseOffset() + off].toInt() and 0xFF

    /**
     * Parse field bernama dari ke-7 seksi payload [doc] (khusus
     * v3 yang punya offset seksi). Mengembalikan null bila
     * struktur tidak pas persis dengan peta audit (tiap seksi
     * wajib teronsumsi sampai batasnya; padding ItemManager
     * wajib nol) — pemanggil lalu jatuh ke mode hex lama,
     * sehingga file asing/tidak dikenal tidak pernah rusak.
     */
    fun parseFields(doc: Doc): List<Field>? {
        if (doc.version != 3 || doc.sectionOffsets == null) return null
        val ranges = doc.sectionRanges()
        val out = ArrayList<Field>()
        try {
            for (i in 0 until 7) {
                val (s, e) = ranges[i]
                val seclen = e - s
                val c = Collector(doc.payload, s, i)
                val consumed = when (i) {
                    0 -> parsePlayerData(c)
                    1 -> parseItemManager(c)
                    2 -> parseNpcData(c)
                    3 -> parseMapObjects(c, seclen)
                    4 -> parseTourData(c)
                    5 -> parseRewardsData(c)
                    else -> parseInventoryData(c)
                }
                if (i == 1) {
                    if (consumed > seclen) return null
                    for (k in s + consumed until e) {
                        if (doc.payload[k] != 0.toByte()) return null
                    }
                } else if (consumed != seclen) {
                    return null
                }
                out.addAll(c.fields)
            }
        } catch (ex: Exception) {
            return null
        }
        return out
    }

    /**
     * Rakit ulang save.dat dengan [edits] (path field -> nilai
     * logis: teks angka untuk numerik/float, string mentah
     * tanpa kutip untuk STRZ) di-patch ke salinan payload asli
     * — semantik apply_edits acuan. Field hanya-lihat
     * dan path tak dikenal ditolak. Hasil diverifikasi dengan
     * parse ulang (SHA-256 wajib cocok di dalam parse).
     */
    fun buildWithFieldEdits(doc: Doc, edits: Map<String, String>): ByteArray {
        val fields = parseFields(doc)
            ?: throw IllegalStateException("Peta field Happy Mall tidak tersedia untuk file ini")
        val byPath = fields.associateBy { it.path }
        val out = doc.payload.copyOf()
        for ((path, text) in edits) {
            val f = byPath[path]
                ?: throw IllegalStateException("Field tidak dikenal: $path")
            if (!f.editable) {
                throw IllegalStateException("Field $path hanya-lihat, tidak bisa diedit")
            }
            val t = text.trim()
            when (f.kind) {
                FieldKind.U8, FieldKind.U16, FieldKind.I16,
                FieldKind.U32, FieldKind.I32 -> {
                    val v = parseEditLong(t, path)
                    val range = when (f.kind) {
                        FieldKind.U8 -> 0L..255L
                        FieldKind.U16 -> 0L..65535L
                        FieldKind.I16 -> -32768L..32767L
                        FieldKind.U32 -> 0L..4294967295L
                        else -> -2147483648L..2147483647L
                    }
                    if (v !in range) {
                        throw IllegalStateException("Nilai $path di luar jangkauan ${f.kind}: $t")
                    }
                    var bits = v.toInt()
                    for (k in 0 until f.size) {
                        out[f.off + k] = (bits and 0xFF).toByte()
                        bits = bits ushr 8
                    }
                }
                FieldKind.F32 -> {
                    val v = t.toFloatOrNull()
                        ?: throw IllegalStateException("Nilai $path bukan angka desimal: $t")
                    writeU32LE(out, f.off, v.toRawBits())
                }
                FieldKind.STRZ -> {
                    val raw = text.toByteArray(Charsets.UTF_8)
                    if (raw.size >= f.size) {
                        throw IllegalStateException("Nilai $path terlalu panjang (maks ${f.size - 1} karakter)")
                    }
                    raw.copyInto(out, f.off)
                    for (k in raw.size until f.size) out[f.off + k] = 0
                }
                FieldKind.RAW ->
                    throw IllegalStateException("Field $path adalah blok mentah, tidak bisa diedit")
            }
        }
        val sections = doc.sectionRanges().map { (s, e) -> out.copyOfRange(s, e) }
        val built = build(doc, sections)
        if (parse(built) == null) {
            throw IllegalStateException("Rakit ulang Happy Mall gagal diverifikasi (SHA-256)")
        }
        return built
    }

    /** Angka edit: desimal (boleh bertanda) atau heks 0x… seperti int(v, 0) Python. */
    private fun parseEditLong(t: String, path: String): Long {
        t.toLongOrNull()?.let { return it }
        if (t.startsWith("0x") || t.startsWith("0X")) {
            t.substring(2).toLongOrNull(16)?.let { return it }
        }
        throw IllegalStateException("Nilai $path bukan angka: $t")
    }

    private const val HEX_DIGITS = "0123456789abcdef"
    private val WS_RUN = Regex("\\s+")
}
