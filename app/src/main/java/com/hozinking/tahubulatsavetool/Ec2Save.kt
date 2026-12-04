package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream

/**
 * Save Epic Conquest 2 (com.GacoGames.EC2) — PlayerPrefs XML
 * `com.GacoGames.EC2.v2.playerprefs.xml`. Murni, tanpa Android
 * (bisa di-unit-test di JVM). Skema terverifikasi
 * round-trip byte-for-byte pada entri ter-obfuscate
 * dan nama key-nya.
 *
 * Struktur XML memakai parser [Toe3Prefs] (SharedPreferences
 * XML standar, fail-closed). Skema EC2 sendiri:
 * - Nama key ter-obfuscate diawali `w4fC`:
 *  simpan = urlEncode(base64( utf8( latin1( xor(nama) ) ) )),
 *  kunci nama = 7 byte berulang (NAME_KEY), dengan langkah
 *  mojibake Latin-1 -> UTF-8.
 * - Nilai string ter-obfuscate:
 *  simpan = urlEncode(base64( xor(content) + trailer )),
 *  kunci nilai diturunkan dari nama PLAINTEXT: MAGIC (4 byte)
 *  + name[:ceil(len/2)], di-pad NOL sampai L = len(name)+7,
 *  XOR berulang. 7 byte terakhir hasil decode = trailer yang
 *  DIPERTAHANKAN apa adanya saat encrypt ulang (fungsinya
 *  belum diketahui — bukan checksum standar — jangan dihitung
 *  ulang).
 * - String plain (nama tidak diawali w4fC) hanya di-URL-encode
 *  (charset EC2: yang lolos hanya [A-Za-z0-9-_.~]).
 * - Tag non-string (int/float/long/boolean) tidak dienkripsi.
 * - Konten hasil decrypt yang bukan UTF-8 valid = biner
 *  (mis. hungryness, lovemeter, account_created) — ditampilkan
 *  sebagai hex dan hanya-baca.
 *
 * Base64 di sini dulunya implementasi murni Kotlin; sejak
 * v1.50.0 seluruh operasi yang menyentuh kunci (decrypt/
 * encrypt nama + nilai, derivasi kunci nilai) pindah ke
 * vault Rust (VaultNative.ec2DecodeName dan kawan-kawan) —
 * MAGIC + NAME_KEY tidak lagi ada di sumber Kotlin. Codec
 * URL non-kunci tetap di sini.
 */
object Ec2Save {

    const val TRAILER_LEN = 7

    /** Satu entri EC2 di atas entri XML mentah [Toe3Prefs]. */
    data class Item(
        /** Indeks sejajar dengan Toe3Prefs.Document.entries. */
        val index: Int,
        val tag: String,
        /** Nama mentah persis seperti di file. */
        val rawName: String,
        /** Nama plaintext (hasil decrypt untuk yang ter-obfuscate). */
        val plainName: String,
        val obfuscated: Boolean,
        /** Trailer 7 byte asli (hanya untuk string ter-obfuscate yang berhasil di-decrypt). */
        val trailer: ByteArray?,
        /** Konten biner (decrypt berhasil tapi bukan UTF-8) — hanya-baca. */
        val binary: Boolean,
        /** Decrypt nama/nilai gagal — hanya-baca. */
        val failed: Boolean,
    )

    class Doc(val prefs: Toe3Prefs.Document, val items: List<Item>)

    /** True bila dokumen ini save EC2: minimal satu nama string diawali `w4fC`. */
    fun isEc2(doc: Toe3Prefs.Document): Boolean =
        doc.entries.any { it.tag == "string" && isObfuscatedName(it.name) }

    /** Bangun model EC2 dari dokumen XML; null bila bukan EC2. */
    fun parse(doc: Toe3Prefs.Document): Doc? {
        if (!isEc2(doc)) return null
        val items = doc.entries.mapIndexed { i, e -> buildItem(i, e) }
        return Doc(doc, items)
    }

    private fun buildItem(index: Int, e: Toe3Prefs.Entry): Item {
        if (e.tag != "string") {
            return Item(index, e.tag, e.name, urlDecodeToString(e.name), false, null, false, false)
        }
        if (!isObfuscatedName(e.name)) {
            return Item(index, e.tag, e.name, urlDecodeToString(e.name), false, null, false, false)
        }
        val plainName = decryptName(e.name)
            ?: return Item(index, e.tag, e.name, e.name, true, null, false, true)
        val dec = decryptValue(plainName, e.rawValue)
            ?: return Item(index, e.tag, e.name, plainName, true, null, false, true)
        val binary = !SaveEntry.isValidUtf8(dec.content)
        return Item(index, e.tag, e.name, plainName, true, dec.trailer, binary, false)
    }

    /** Nilai editor untuk satu item (teks decrypt / teks plain / hex biner). */
    fun editorValue(item: Item, e: Toe3Prefs.Entry): String {
        if (e.tag != "string") return e.rawValue
        if (!item.obfuscated) return urlDecodeToString(e.rawValue)
        if (item.failed) return e.rawValue
        val dec = decryptValue(item.plainName, e.rawValue) ?: return e.rawValue
        return if (item.binary) hexDump(dec.content) else String(dec.content, Charsets.UTF_8)
    }

    fun noteFor(item: Item): String? {
        return when {
            item.failed -> "Decrypt nama/nilai gagal — entri hanya-baca."
            item.binary -> "Konten biner (bukan teks) — ditampilkan sebagai hex, hanya-baca."
            item.obfuscated -> "Entri ter-obfuscate EC2 — trailer 7 byte dipertahankan otomatis saat simpan."
            else -> null
        }
    }

    /** Validasi teks edit: string bebas; tag angka harus angka JSON valid. */
    fun isValidEditedValue(item: Item, text: String): Boolean {
        return if (item.tag == "string") true else SaveEntry.isValidJsonValue(text)
    }

    /**
     * Rakit ulang XML dari teks editor per indeks ([edited] =
     * teks baru, null = tidak diedit). Entri yang tidak diedit
     * memakai baris mentah asli — file tanpa edit byte-identik.
     */
    fun build(doc: Doc, edited: List<String?>): String? {
        if (edited.size != doc.items.size) return null
        val sb = StringBuilder()
        sb.append(doc.prefs.header)
        for (item in doc.items) {
            val e = doc.prefs.entries[item.index]
            val text = edited[item.index]
            if (text == null) {
                sb.append(e.rawLine)
            } else {
                sb.append(editedLine(item, e, text))
            }
            sb.append('\n')
        }
        sb.append(doc.prefs.footer)
        return sb.toString()
    }

    private fun editedLine(item: Item, e: Toe3Prefs.Entry, text: String): String {
        return if (e.tag == "string") {
            val stored = when {
                item.obfuscated -> encryptValue(
                    item.plainName,
                    text.toByteArray(Charsets.UTF_8),
                    item.trailer ?: ByteArray(TRAILER_LEN),
                )
                else -> urlEncode(text.toByteArray(Charsets.UTF_8))
            }
            "${e.indent}<string name=\"${e.name}\">$stored</string>"
        } else {
            "${e.indent}<${e.tag} name=\"${e.name}\" value=\"$text\" />"
        }
    }

    // ===== Crypto: dipindah ke vault Rust (v1.50.0) =====
    // MAGIC + NAME_KEY + seluruh rantai obfuscate nama/nilai
    // hidup di rust/src/vault.rs; fungsi di bawah hanya
    // membungkus VaultNative dengan signature lama.

    fun isObfuscatedName(rawName: String): Boolean = rawName.startsWith("w4fC")

    /** Kunci nilai dari nama key PLAINTEXT (hasil decrypt nama). */
    fun valueKey(plainName: String): ByteArray = VaultNative.ec2ValueKey(plainName)

    /** URL-decode %XX. '+' literal dibiarkan apa adanya (file tidak memakainya). */
    fun urlDecodeToBytes(s: String): ByteArray {
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '%' && i + 2 < s.length) {
                val hi = Character.digit(s[i + 1], 16)
                val lo = Character.digit(s[i + 2], 16)
                if (hi >= 0 && lo >= 0) {
                    out.write((hi shl 4) or lo)
                    i += 3
                    continue
                }
            }
            out.write(c.code)
            i++
        }
        return out.toByteArray()
    }

    /** URL-encode gaya EC2: semua byte kecuali [A-Za-z0-9-_.~] jadi %XX (huruf besar). */
    fun urlEncode(bytes: ByteArray): String {
        val sb = StringBuilder()
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            val ch = c.toChar()
            if (ch.isLetterOrDigit() || ch == '-' || ch == '_' || ch == '.' || ch == '~') {
                sb.append(ch)
            } else {
                sb.append('%')
                sb.append("0123456789ABCDEF"[c shr 4])
                sb.append("0123456789ABCDEF"[c and 0x0F])
            }
        }
        return sb.toString()
    }

    fun urlDecodeToString(s: String): String =
        String(urlDecodeToBytes(s), Charsets.UTF_8)

    /** Decrypt nama key ter-obfuscate -> nama plaintext, atau null bila gagal. */
    fun decryptName(rawName: String): String? {
        return try {
            VaultNative.ec2DecodeName(rawName)
        } catch (e: Exception) {
            null
        }
    }

    /** Encrypt nama key plaintext -> bentuk simpan (Base64 + URL-encode). */
    fun encryptName(plainName: String): String {
        return VaultNative.ec2EncodeName(plainName)
    }

    /** Hasil decrypt nilai: content plaintext + trailer asli (7 byte). */
    class DecryptedValue(val content: ByteArray, val trailer: ByteArray)

    /** Decrypt nilai string ter-obfuscate. Butuh nama key PLAINTEXT. */
    fun decryptValue(plainName: String, storedValue: String): DecryptedValue? {
        return try {
            val joined = VaultNative.ec2DecodeValue(plainName, storedValue) ?: return null
            if (joined.size < TRAILER_LEN) return null
            val content = joined.copyOfRange(0, joined.size - TRAILER_LEN)
            val trailer = joined.copyOfRange(joined.size - TRAILER_LEN, joined.size)
            DecryptedValue(content, trailer)
        } catch (e: Exception) {
            null
        }
    }

    /** Encrypt content baru + trailer asli -> bentuk simpan. */
    fun encryptValue(plainName: String, content: ByteArray, trailer: ByteArray): String {
        return VaultNative.ec2EncodeValue(plainName, content, trailer)
    }

    /** Hex dump spasi per byte, 16 byte per baris (tampilan konten biner). */
    fun hexDump(bytes: ByteArray): String {
        val sb = StringBuilder()
        for (i in bytes.indices) {
            if (i > 0 && i % 16 == 0) sb.append('\n')
            else if (i > 0) sb.append(' ')
            sb.append(String.format("%02X", bytes[i]))
        }
        return sb.toString()
    }
}
