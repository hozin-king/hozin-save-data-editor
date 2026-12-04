package com.hozinking.tahubulatsavetool

import android.content.Context
import java.security.MessageDigest

/**
 * Crypto save Sniper 3D (magic FSD1).
 *
 * Skema terverifikasi round-trip terhadap file save
 * asli (lihat SniperCryptoTest).
 *
 * Sejak v1.6.0 cipher + CRC + parse biner jalan di Rust
 * (libhozincrypto.so, lihat NativeCrypto) — Kotlin di sini hanya
 * memegang format Guid dan meneruskan byte.
 *
 * Format file:
 * - byte[0..3] = magic "FSD1"
 * - byte[4..7] = uint32 LE = CRC32(zlib) payload TERENKRIPSI XOR keyInt
 *  (keyInt = u32 LE pertama dari kunci 16 byte)
 * - byte[8] = version (1 = RC4, 0 = plaintext)
 * - byte[9..] = payload SaveDocument (int32 Version + root SaveObject),
 *  di-RC4 bila version 1
 *
 * Kunci = Guid(userId).ToByteArray XOR mask game 16 byte. Guid
 *.NET itu little-endian untuk Data1/Data2/Data3 (di Rust:
 * guid_to_bytes_le) — JANGAN pakai urutan big-endian, CRC akan gagal.
 * Guid kosong -> kunci = mask itu sendiri.
 *
 * Dokumen JSON hasil decrypt: {"Version": <int>, "root": {...}} dengan
 * tiap node {"$type": "Object"|"Array"|"String"|"Number"|"Bool",
 * "value":...} — format yang sama dengan decryptor Python.
 */
object SniperCrypto {

    /** Hasil decrypt: dokumen JSON + Guid (normalisasi) + version byte file. */
    class Decrypted(
        val doc: ByteArray,
        val guid: String,
        val version: Int,
    )

    /** True bila 4 byte pertama adalah magic FSD1 (deteksi dari isi, bukan nama). */
    fun isSniperFile(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 'F'.code.toByte() && bytes[1] == 'S'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() && bytes[3] == '1'.code.toByte()
    }

    /**
     * Normalisasi Guid: buang '-', huruf kecil, harus tepat 32 hex.
     * Menerima "xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx" maupun 32 hex
     * tanpa '-'. Null bila format salah.
     */
    fun normalizeGuid(input: String): String? {
        val hex = input.trim().replace("-", "").lowercase()
        if (hex.length != 32) return null
        if (!hex.all { it in '0'..'9' || it in 'a'..'f' }) return null
        return hex
    }

    /** Decrypt isi file.bin -> dokumen JSON, atau null bila Guid salah / file rusak. */
    fun decrypt(bytes: ByteArray, guid: String): Decrypted? {
        val norm = normalizeGuid(guid) ?: return null
        if (bytes.size < 9) return null
        return try {
            val doc = NativeCrypto.sniperDecrypt(norm, bytes) ?: return null
            Decrypted(doc, norm, bytes[8].toInt() and 0xFF)
        } catch (e: Exception) {
            null
        }
    }

    /** Encrypt dokumen JSON -> file.bin utuh (header CRC dihitung ulang). */
    fun encrypt(doc: ByteArray, guid: String, version: Int): ByteArray? {
        val norm = normalizeGuid(guid) ?: return null
        return try {
            NativeCrypto.sniperEncrypt(norm, doc, version)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Verifikasi simpan Sniper dari cipher yang sudah dibuat: decrypt
     * lalu encrypt-ulang; lolos bila file hasil byte-identik.
     *
     * Banding BYTE file, bukan teks JSON — Rust (serde_json) dan
     * Kotlin (org.json, dipakai DetailActivity.applyEdit) memformat
     * angka yang sama secara berbeda (mis. 0.00002 vs 2e-5) sehingga
     * banding teks selalu gagal setelah edit, padahal dokumen binernya
     * benar (bug v1.6.0). RC4 + CRC deterministik untuk kunci +
     * dokumen yang sama, jadi dokumen yang sama -> file byte-identik.
     */
    fun verifySave(cipher: ByteArray, guid: String, version: Int): Boolean {
        val check = decrypt(cipher, guid) ?: return false
        val cipher2 = encrypt(check.doc, guid, version) ?: return false
        return cipher.contentEquals(cipher2)
    }

    // --- Penyimpanan Guid per-file (supaya tidak ditanya ulang) ---------
    // Kunci = SHA-256 byte file asli; nilai = Guid normalisasi.
    // Guid pemain BUKAN rahasia akun (bisa dilihat di profil game),
    // tapi tetap disimpan lokal saja, tidak pernah di-commit/di-push.

    private const val PREFS = "sniper_guids"

    /** SHA-256 byte file sebagai kunci penyimpanan, hex huruf kecil. */
    fun fileHash(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    fun loadGuid(context: Context, fileHash: String): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(fileHash, null)?.takeIf { normalizeGuid(it) != null }
    }

    fun saveGuid(context: Context, fileHash: String, guid: String) {
        val norm = normalizeGuid(guid) ?: return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(fileHash, norm).apply()
    }
}
