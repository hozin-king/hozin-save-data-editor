package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream
import java.util.zip.Adler32
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * File Homescapes LAINNYA selain SaveGame.db — v1.33.0:
 * file tracking (mtracking.bin / ctracking.bin /
 * cmtracking.bin) dan file kontainer PLXE (GameEvents
 *.json / GlobalVars.xml / StoreProducts.json). Semua
 * duduk di folder data yang sama (/data/user/0/
 * com.playrix.homescapes/) dan formatnya didukung
 * PENUH dari acuan
 *;
 * gerbang mirror Python membuktikan round-trip
 * byte-identik + edit terkungkung di semua sampel
 * asli user sebelum rilis ini disiapkan.
 *
 * Berbeda dengan SaveGame.db, kedua format ini TIDAK
 * punya file pendamping — sinkron.bak/.buf di
 * MainActivity hanya berlaku untuk trio SaveGame.db.
 * Catatan kejujuran: file tracking adalah LOG
 * analitik/sinkronisasi dan file PLXE adalah DATA
 * KONFIGURASI game (jadwal event, variabel global,
 * harga toko) — bukan progres pemain; apakah game
 * menerima hasil editnya di dalam game BELUM teruji
 * (yang terbukti: formatnya bisa dibaca/ditulis
 * ulang secara byte-exact untuk yang tidak diedit,
 * dan hasil edit ter-decrypt kembali persis).
 *
 * TRACKING :
 *  [0]=0x01, [1:5] u32 LE (= ukuran file - 4 di
 *  semua sampel), member gzip di offset 5 ->
 *  plaintext JSON; sisa file sesudah stream gzip
 *  adalah slack (file berukuran tetap per set).
 *  Parse memverifikasi CRC32 + ISIZE trailer gzip.
 *  Rebuild tanpa edit = byte asli apa adanya
 *  (passthrough). Rebuild dengan edit: header 5
 *  byte asli + member gzip baru (header persis
 *  file game) + slack asli dipertahankan dan
 *  panjang total file dipertahankan.
 *
 * PLXE :
 *  header 'PLXE' + u16 mode (3) + u16 panjang
 *  deskriptor + deskriptor coder [04 09 44] =
 *  ZipDecoder4(param 9) + sisa 1 byte -> keyId 1;
 *  payload = stream zlib ter-XOR XorDecoder dengan
 *  blok kunci per file yang diturunkan vault dari
 *  nama file (rantai keyId 1; badan penurunannya
 *  tidak di-commit — push108 lapis 2). Hanya keyId 1
 *  yang terbukti; keyId lain ditolak fail-closed.
 *
 *  Enkripsi ulang (khusus file yang diedit) memakai
 *  stream zlib BLOK TERSIMPAN (stored) ber-header
 *  manual 0x18 0xD3: decoder game memakai
 *  windowBits=9 (jendela 512 byte) dan TERBUKTI
 *  menolak stream zlib jendela 32K standar
 *  ("invalid window size"), sedangkan Deflater
 *  Java tidak bisa membatasi jendelanya ke 512 —
 *  blok tersimpan tidak memakai referensi jarak
 *  sama sekali jadi selalu bisa dibaca decoder
 *  game (decrypt-balik lewat jalur persis game
 *  membuktikannya di gerbang mirror). Konsekuensi:
 *  file PLXE hasil edit lebih besar dari aslinya
 *  (nyaris sebesar plaintext-nya); yang tidak
 *  diedit selalu passthrough byte-identik.
 *
 * Entri editor memakai mesin pohon JSON
 * token-preserving HomescapesSave (awalan kunci
 * "hst/" untuk tracking, "hsp/" untuk PLXE JSON);
 * GlobalVars.xml dipecah per elemen <value> dengan
 * pembangunan ulang berbasis rentang (span) —
 * semua byte di luar atribut value yang diedit
 * dipertahankan persis.
 */
object HomescapesFiles {

    // ============================================================ bersama

    private fun u16le(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8)

    private fun u32le(b: ByteArray, off: Int): Long =
        (b[off].toInt() and 0xFF).toLong() or
            ((b[off + 1].toInt() and 0xFF).toLong() shl 8) or
            ((b[off + 2].toInt() and 0xFF).toLong() shl 16) or
            ((b[off + 3].toInt() and 0xFF).toLong() shl 24)

    private fun putU32le(out: ByteArrayOutputStream, v: Long) {
        out.write((v and 0xFF).toInt())
        out.write(((v shr 8) and 0xFF).toInt())
        out.write(((v shr 16) and 0xFF).toInt())
        out.write(((v shr 24) and 0xFF).toInt())
    }


    /** Catatan sub-pohon generik untuk field format JSON bersama. */
    private val JSON_SUBTREE_NOTE: (String, HomescapesSave.Node) -> String? =
        { path, v ->
            if (!HomescapesSave.isScalar(v)) {
                "Sub-pohon JSON $path — edit sebagai teks JSON"
            } else {
                null
            }
        }

    // ============================================================ tracking

    /** Nama file tracking yang dikenali (persis, dari folder data game). */
    private val TRACKING_NAMES = setOf("mtracking.bin", "ctracking.bin", "cmtracking.bin")

    /**
     * Dokumen tracking ter-parse: pohon JSON log +
     * potongan byte asli untuk rakit ulang setia
     * (header 5 byte, panjang member gzip asli,
     * slack sesudah stream).
     */
    class TrackingDoc(
        val fileName: String,
        val originalBytes: ByteArray,
        val header5: ByteArray,
        val memberLen: Int,
        val root: HomescapesSave.Node.Obj,
    ) {
        /** Byte slack asli sesudah member gzip (dipertahankan saat rebuild). */
        val slack: ByteArray = originalBytes.copyOfRange(5 + memberLen, originalBytes.size)

        /** Entri editor (awalan "hst/"). */
        val fields: List<HomescapesSave.Field> by lazy {
            HomescapesSave.generateStoreFields(
                root,
                prefix = "hst/",
                noteFor = JSON_SUBTREE_NOTE,
                readOnlyFor = { false },
            )
        }
    }

    /**
     * Parse header gzip di [off] (termasuk flag
     * opsional FEXTRA/FNAME/FCOMMENT/FHCRC), inflate
     * deflate mentahnya, dan verifikasi CRC32 + ISIZE
     * trailer. Mengembalikan (plaintext, panjang
     * member penuh termasuk header + trailer) atau
     * null bila tidak sah.
     */
    /** Cari byte 0 mulai posisi [from] (ByteArray.indexOf tak punya varian offset). */
    private fun indexOfZero(raw: ByteArray, from: Int): Int {
        for (i in from until raw.size) if (raw[i] == 0.toByte()) return i
        return -1
    }

    private fun gunzipMember(raw: ByteArray, off: Int): Pair<ByteArray, Int>? {
        if (raw.size < off + 18) return null
        if (raw[off].toInt() and 0xFF != 0x1F ||
            raw[off + 1].toInt() and 0xFF != 0x8B ||
            raw[off + 2].toInt() and 0xFF != 0x08
        ) return null
        val flg = raw[off + 3].toInt() and 0xFF
        var pos = off + 10
        if (flg and 0x04 != 0) { // FEXTRA
            if (pos + 2 > raw.size) return null
            pos += 2 + u16le(raw, pos)
        }
        if (flg and 0x08 != 0) { // FNAME
            val end = indexOfZero(raw, pos)
            if (end < 0) return null
            pos = end + 1
        }
        if (flg and 0x10 != 0) { // FCOMMENT
            val end = indexOfZero(raw, pos)
            if (end < 0) return null
            pos = end + 1
        }
        if (flg and 0x02 != 0) pos += 2 // FHCRC
        if (pos > raw.size) return null
        val inf = Inflater(true)
        inf.setInput(raw, pos, raw.size - pos)
        val bos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var remaining = -1
        try {
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n > 0) {
                    bos.write(buf, 0, n)
                } else if (inf.needsInput() || inf.needsDictionary()) {
                    return null
                }
            }
            remaining = inf.remaining
        } catch (e: Exception) {
            return null
        } finally {
            inf.end()
        }
        val plain = bos.toByteArray()
        val consumed = (raw.size - pos) - remaining
        val tend = pos + consumed
        if (tend + 8 > raw.size) return null
        val crc = CRC32()
        crc.update(plain)
        if (u32le(raw, tend) != crc.value) return null
        if (u32le(raw, tend + 4) != (plain.size.toLong() and 0xFFFFFFFFL)) return null
        return plain to (tend + 8 - off)
    }

    /**
     * Member gzip baru dengan header persis file
     * game (1f 8b 08 00, MTIME 0, XFL 0, OS 03) +
     * deflate mentah + trailer CRC32/ISIZE.
     */
    private fun gzipMember(plain: ByteArray): ByteArray {
        val def = Deflater(Deflater.DEFAULT_COMPRESSION, true)
        def.setInput(plain)
        def.finish()
        val bos = ByteArrayOutputStream(plain.size + 64)
        bos.write(byteArrayOf(0x1F, 0x8B.toByte(), 0x08, 0, 0, 0, 0, 0, 0, 0x03))
        val buf = ByteArray(8192)
        while (!def.finished()) {
            val n = def.deflate(buf)
            if (n > 0) bos.write(buf, 0, n)
        }
        def.end()
        val crc = CRC32()
        crc.update(plain)
        putU32le(bos, crc.value)
        putU32le(bos, plain.size.toLong() and 0xFFFFFFFFL)
        return bos.toByteArray()
    }

    /** Deteksi tracking: nama persis + header sniff + parse penuh lolos. */
    fun isTrackingFile(fileName: String, bytes: ByteArray): Boolean =
        parseTracking(fileName, bytes) != null

    /**
     * Parse file tracking: [0]=0x01, member gzip di
     * offset 5 (CRC terverifikasi), plaintext wajib
     * JSON objek valid. Null bila tidak cocok.
     */
    fun parseTracking(fileName: String, bytes: ByteArray): TrackingDoc? {
        if (fileName !in TRACKING_NAMES) return null
        if (bytes.size < 13) return null
        if (bytes[0].toInt() != 0x01) return null
        if (bytes[5].toInt() and 0xFF != 0x1F ||
            bytes[6].toInt() and 0xFF != 0x8B ||
            bytes[7].toInt() and 0xFF != 0x08
        ) return null
        val (plain, memberLen) = gunzipMember(bytes, 5) ?: return null
        if (!SaveEntry.isValidUtf8(plain)) return null
        val root = HomescapesSave.parseJsonObject(String(plain, Charsets.UTF_8))
            ?: return null
        return TrackingDoc(
            fileName, bytes, bytes.copyOf(5), memberLen, root,
        )
    }

    /**
     * Rakit ulang file tracking. Tanpa edit:
     * passthrough byte-identik. Dengan edit: header
     * 5 byte asli + member gzip baru + slack asli
     * sebagai pengisi (panjang total dipertahankan;
     * file hanya tumbuh bila member baru + header
     * melebihi ukuran asli). Hasil diverifikasi
     * parse ulang + baca-balik nilai teredit.
     */
    fun buildTracking(doc: TrackingDoc, edits: Map<String, String>): ByteArray {
        if (edits.isEmpty()) return doc.originalBytes
        val (root, applied) = HomescapesSave.applyEdits(
            doc.root, doc.fields, edits, strict = true,
        )
        val plain = HomescapesSave.serialize(root).toByteArray(Charsets.UTF_8)
        val gz = gzipMember(plain)
        val head = doc.header5 + gz
        val target = doc.originalBytes.size
        val out = when {
            head.size >= target -> head + doc.slack
            else -> {
                val need = target - head.size
                val filler = if (need <= doc.slack.size) {
                    doc.slack.copyOf(need)
                } else {
                    doc.slack + ByteArray(need - doc.slack.size)
                }
                head + filler
            }
        }
        val back = parseTracking(doc.fileName, out)
            ?: throw IllegalStateException("Tracking build gagal verifikasi parse ulang")
        for ((path, node) in applied) {
            val got = HomescapesSave.nodeAt(back.root, path)
            if (got == null ||
                HomescapesSave.serialize(got) != HomescapesSave.serialize(node)
            ) {
                throw IllegalStateException("Tracking build gagal verifikasi nilai: $path")
            }
        }
        return out
    }

    /** Kumpulkan edit entri "hst/..." (yang kotor saja). */
    fun collectTrackingEdits(entries: List<SaveEntry>): Map<String, String> =
        HomescapesSave.collectPrefixedEdits(entries, "hst/")

    // ============================================================ PLXE

    /** Nama file PLXE yang dikenali (persis, dari folder data game). */
    private val PLXE_NAMES = setOf("GameEvents.json", "GlobalVars.xml", "StoreProducts.json")

    /** Jenis isi PLXE: JSON (per-kunci) atau XML GlobalVars (per elemen <value>). */
    enum class PlxeKind { JSON, XML }

    /** Satu elemen <value> GlobalVars: nama, tipe, nilai ter-decode, rentang isi atribut value di teks. */
    class XmlValue(
        val name: String,
        val type: String,
        val value: String,
        val spanStart: Int,
        val spanEndInclusive: Int,
    )

    /**
     * Dokumen PLXE ter-parse: byte asli + header
     * kontainer asli dipertahankan; isi berupa pohon
     * JSON (kind JSON) atau teks XML + daftar elemen
     * <value> (kind XML).
     */
    class PlxeDoc(
        val fileName: String,
        val originalBytes: ByteArray,
        val headerBytes: ByteArray,
        val kind: PlxeKind,
        val plainBytes: ByteArray,
        val jsonRoot: HomescapesSave.Node.Obj?,
        val xmlText: String?,
        val xmlValues: List<XmlValue>,
    ) {
        /** Entri editor (awalan "hsp/"). */
        val fields: List<HomescapesSave.Field> by lazy {
            when (kind) {
                PlxeKind.JSON -> HomescapesSave.generateStoreFields(
                    jsonRoot!!,
                    prefix = "hsp/",
                    noteFor = JSON_SUBTREE_NOTE,
                    readOnlyFor = { false },
                )
                PlxeKind.XML -> xmlValues.map { v ->
                    HomescapesSave.Field(
                        key = "hsp/${v.name}",
                        path = v.name,
                        editorText = v.value,
                        leaf = true,
                        readOnly = false,
                        note = "Variabel GlobalVars \"${v.name}\" (type=${v.type})",
                    )
                }
            }
        }
    }

    // ---- blok kunci keyId 1 + cipher XorDecoder:
    // vault Rust (v1.50.0). Rantai blok kunci keyId 1
    // dan transform XorDecoder hanya ada di vault
    // Rust (badan metodenya tidak di-commit —
    // push108 lapis 2); dua pembungkus di bawah
    // mempertahankan signature lama untuk
    // parsePlxe/buildPlxe.

    /** Blok kunci XorDecoder final untuk satu nama file PLXE (keyId 1). */
    private fun plxeKeyBlock(basename: String): ByteArray =
        VaultNative.hsPlxeKeyBlock(basename)
            ?: throw IllegalStateException("Blok kunci PLXE di vault rusak")

    /** Transform XorDecoder (state + keystream posisi dihitung di Rust). */
    private fun xorCipher(data: ByteArray, keyblock: ByteArray, decode: Boolean): ByteArray =
        VaultNative.hsPlxeXor(keyblock, data, decode)

    // ---- ZipDecoder4: unwrap (decode) + stream blok tersimpan (encode)

    /**
     * Buka stream ZipDecoder4: bila diawali u32
     * 0xFFFF0000, u32 berikutnya adalah ukuran
     * plaintext dan data deflate mengikuti; selain
     * itu seluruh stream adalah data zlib (file asli
     * user termasuk bentuk kedua). Inflate format
     * zlib; null bila gagal / ukuran tak cocok.
     */
    private fun zipUnwrap(stream: ByteArray): ByteArray? {
        var data = stream
        var total: Long? = null
        if (data.size >= 8 && u32le(data, 0) == 0xFFFF0000L) {
            total = u32le(data, 4)
            data = data.copyOfRange(8, data.size)
        }
        val inf = Inflater(false)
        inf.setInput(data)
        val bos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        try {
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n > 0) {
                    bos.write(buf, 0, n)
                } else if (inf.needsInput() || inf.needsDictionary()) {
                    return null
                }
            }
        } catch (e: Exception) {
            return null
        } finally {
            inf.end()
        }
        val out = bos.toByteArray()
        if (total != null && out.size.toLong() != total) return null
        return out
    }

    /**
     * Stream zlib BLOK TERSIMPAN (stored) untuk
     * encode ulang: header manual 0x18 0xD3 (CMF
     * CINFO=1 — jendela 512 seperti stream game;
     * FCHECK sah karena 0x18D3 mod 31 == 0), blok
     * data mentah <= 65535 byte (header 1 byte:
     * BFINAL di bit 0, LEN + NLEN u16 LE), trailer
     * Adler-32 big-endian. Tanpa referensi jarak ->
     * selalu bisa di-inflate decoder windowBits=9
     * game (lihat KDoc objek).
     */
    private fun zlibStore(plain: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream(plain.size + 64)
        bos.write(0x18)
        bos.write(0xD3)
        if (plain.isEmpty()) {
            bos.write(1)
            bos.write(0)
            bos.write(0)
            bos.write(0xFF)
            bos.write(0xFF)
        }
        var pos = 0
        while (pos < plain.size) {
            val len = minOf(65535, plain.size - pos)
            val last = pos + len >= plain.size
            bos.write(if (last) 1 else 0)
            bos.write(len and 0xFF)
            bos.write((len shr 8) and 0xFF)
            val nlen = len xor 0xFFFF
            bos.write(nlen and 0xFF)
            bos.write((nlen shr 8) and 0xFF)
            bos.write(plain, pos, len)
            pos += len
        }
        val adler = Adler32()
        adler.update(plain)
        val v = adler.value
        bos.write(((v shr 24) and 0xFF).toInt())
        bos.write(((v shr 16) and 0xFF).toInt())
        bos.write(((v shr 8) and 0xFF).toInt())
        bos.write((v and 0xFF).toInt())
        return bos.toByteArray()
    }

    // ---- parse kontainer PLXE

    private class PlxeParts(
        val headerBytes: ByteArray,
        val zipParam: Int,
        val payload: ByteArray,
    )

    /**
     * Urai header PLXE persis plxe_parse tool
     * referensi: mode wajib 3; deskriptor diuraikan
     * per blok (tipe 2 = 6 byte, tipe 3/4 = 2 byte);
     * sisa deskriptor -> byte pertama XOR 0x45 =
     * keyId (wajib 1, satu-satunya yang terbukti);
     * wajib tepat satu blok Zip dan ia ZipDecoder4.
     */
    private fun plxeParts(bytes: ByteArray): PlxeParts? {
        if (bytes.size < 8) return null
        if (bytes[0] != 'P'.code.toByte() || bytes[1] != 'L'.code.toByte() ||
            bytes[2] != 'X'.code.toByte() || bytes[3] != 'E'.code.toByte()
        ) return null
        val mode = u16le(bytes, 4)
        if (mode != 3) return null
        val dlen = u16le(bytes, 6)
        if (8 + dlen > bytes.size) return null
        val desc = bytes.copyOfRange(8, 8 + dlen)
        var zipCount = 0
        var zipName: String? = null
        var zipParam = -1
        var i = 0
        while (i < desc.size) {
            val t = desc[i].toInt() and 0xFF
            when {
                t == 2 && i + 6 <= desc.size -> {
                    zipCount++
                    zipName = "ZipDecoder"
                    zipParam = desc[i + 1].toInt() and 0xFF
                    i += 6
                }
                t == 3 && i + 2 <= desc.size -> {
                    zipCount++
                    zipName = "ZipDecoder3"
                    zipParam = desc[i + 1].toInt() and 0xFF
                    i += 2
                }
                t == 4 && i + 2 <= desc.size -> {
                    zipCount++
                    zipName = "ZipDecoder4"
                    zipParam = desc[i + 1].toInt() and 0xFF
                    i += 2
                }
                else -> break
            }
        }
        val leftover = desc.copyOfRange(i, desc.size)
        if (leftover.isEmpty()) return null
        val keyId = (leftover[0].toInt() and 0xFF) xor 0x45
        if (keyId != 1) return null
        if (zipCount != 1 || zipName != "ZipDecoder4") return null
        return PlxeParts(
            headerBytes = bytes.copyOf(8 + dlen),
            zipParam = zipParam,
            payload = bytes.copyOfRange(8 + dlen, bytes.size),
        )
    }

    /** Decrypt payload PLXE -> plaintext; null bila rantai mana pun gagal. */
    private fun plxeDecrypt(fileName: String, parts: PlxeParts): ByteArray? {
        val kb = try {
            plxeKeyBlock(fileName)
        } catch (e: Exception) {
            return null
        }
        val unxored = xorCipher(parts.payload, kb, decode = true)
        return zipUnwrap(unxored)
    }

    // ---- XML GlobalVars

    private val XML_VALUE_RE = Regex(
        """<value\s+name="([^"]*)"\s+type="([^"]*)"\s+value="([^"]*)"\s*/>"""
    )

    private val XML_ENTITY_RE = Regex(
        """&(#x[0-9a-fA-F]+|#[0-9]+|quot|amp|lt|gt|apos);"""
    )

    /** Decode entitas XML yang dipakai file game (&quot; &amp; &lt; + bentuk lain untuk ketahanan). */
    private fun xmlUnescape(s: String): String =
        XML_ENTITY_RE.replace(s) { m ->
            val ent = m.groupValues[1]
            when {
                ent.startsWith("#x") ->
                    ent.substring(2).toIntOrNull(16)?.toChar()?.toString() ?: m.value
                ent.startsWith("#") ->
                    ent.substring(1).toIntOrNull()?.toChar()?.toString() ?: m.value
                ent == "quot" -> "\""
                ent == "amp" -> "&"
                ent == "lt" -> "<"
                ent == "gt" -> ">"
                ent == "apos" -> "'"
                else -> m.value
            }
        }

    /** Escape atribut XML persis himpunan file game: & -> &amp;, < -> &lt;, " -> &quot. */
    private fun xmlEscape(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;")

    /** Pindai semua elemen <value name=.. type=.. value=../> beserta rentang isi atribut value-nya. */
    private fun xmlScan(text: String): List<XmlValue> {
        val out = ArrayList<XmlValue>()
        for (m in XML_VALUE_RE.findAll(text)) {
            val g = m.groups[3] ?: continue
            out.add(
                XmlValue(
                    name = xmlUnescape(m.groupValues[1]),
                    type = m.groupValues[2],
                    value = xmlUnescape(m.groupValues[3]),
                    spanStart = g.range.first,
                    spanEndInclusive = g.range.last,
                )
            )
        }
        return out
    }

    /** Deteksi PLXE: nama persis + magic + parse penuh lolos. */
    fun isPlxeFile(fileName: String, bytes: ByteArray): Boolean =
        parsePlxe(fileName, bytes) != null

    /**
     * Parse file PLXE: header + deskriptor (keyId
     * wajib 1) -> un-XOR blok kunci dari nama file
     * -> inflate. Isi.json wajib JSON objek valid;
     * isi.xml wajib teks XML GlobalVars (diawali
     * <?xml, memuat <values>, >= 1 elemen <value>
     * terpindai). Null bila tidak cocok (termasuk
     * nama file lain — KDF bergantung basename).
     */
    fun parsePlxe(fileName: String, bytes: ByteArray): PlxeDoc? {
        if (fileName !in PLXE_NAMES) return null
        val parts = plxeParts(bytes) ?: return null
        val plain = plxeDecrypt(fileName, parts) ?: return null
        if (!SaveEntry.isValidUtf8(plain)) return null
        val text = String(plain, Charsets.UTF_8)
        return if (fileName.endsWith(".xml")) {
            if (!text.startsWith("<?xml") || !text.contains("<values>")) return null
            val values = xmlScan(text)
            if (values.isEmpty()) return null
            PlxeDoc(
                fileName, bytes, parts.headerBytes, PlxeKind.XML,
                plain, null, text, values,
            )
        } else {
            val root = HomescapesSave.parseJsonObject(text) ?: return null
            PlxeDoc(
                fileName, bytes, parts.headerBytes, PlxeKind.JSON,
                plain, root, null, emptyList(),
            )
        }
    }

    /**
     * Rakit ulang file PLXE. Tanpa edit: passthrough
     * byte-identik. Dengan edit: plaintext baru
     * (JSON hasil applyEdits / XML hasil penggantian
     * rentang atribut) -> stream zlib blok tersimpan
     * -> XOR blok kunci nama file -> header kontainer
     * asli. Hasil diverifikasi decrypt-balik lewat
     * jalur yang sama persis dengan parse.
     */
    fun buildPlxe(doc: PlxeDoc, edits: Map<String, String>): ByteArray {
        if (edits.isEmpty()) return doc.originalBytes
        val plain: ByteArray = when (doc.kind) {
            PlxeKind.JSON -> {
                val (root, _) = HomescapesSave.applyEdits(
                    doc.jsonRoot!!, doc.fields, edits, strict = true,
                )
                HomescapesSave.serialize(root).toByteArray(Charsets.UTF_8)
            }
            PlxeKind.XML -> {
                var text = doc.xmlText!!
                val byName = doc.xmlValues.associateBy { it.name }
                val reps = ArrayList<Triple<Int, Int, String>>()
                for ((name, newText) in edits) {
                    val v = byName[name]
                        ?: throw IllegalStateException("Elemen XML tidak ditemukan: $name")
                    reps.add(Triple(v.spanStart, v.spanEndInclusive, xmlEscape(newText)))
                }
                for ((start, endIncl, rep) in reps.sortedByDescending { it.first }) {
                    text = text.substring(0, start) + rep + text.substring(endIncl + 1)
                }
                text.toByteArray(Charsets.UTF_8)
            }
        }
        val kb = plxeKeyBlock(doc.fileName)
        val out = doc.headerBytes + xorCipher(zlibStore(plain), kb, decode = false)
        val back = parsePlxe(doc.fileName, out)
            ?: throw IllegalStateException("PLXE build gagal verifikasi decrypt-balik")
        if (!back.plainBytes.contentEquals(plain)) {
            throw IllegalStateException("PLXE build gagal verifikasi isi plaintext")
        }
        return out
    }

    /** Kumpulkan edit entri "hsp/..." (yang kotor saja). */
    fun collectPlxeEdits(entries: List<SaveEntry>): Map<String, String> =
        HomescapesSave.collectPrefixedEdits(entries, "hsp/")
}
