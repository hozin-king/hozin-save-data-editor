package com.hozinking.tahubulatsavetool

import android.content.Context
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Enkripsi save Criminal Case (Pretty Simple, framework
 * "montana" di atas Cocos2d-x) — game v2.45.2, ARM32:
 *
 * File save di disk (hh.json, game_state.json, sales.json,
 * best_scores.json, user_settings.json, product_info.json,
 * data/dl_cache.json...) adalah TEKS base64 standar satu
 * baris; hasil decode-nya ciphertext AES-256-CBC dengan
 * padding PKCS#7 (OpenSSL EVP standar).
 *
 * Password/salt/IV acak per perangkat, dibuat game
 * saat pertama kali menyimpan dan disimpan di file
 * "blank.png" pada folder writable yang sama dengan
 * file save:
 *  0x00 template PNG 2x2 valid, 89 byte (konstanta format)
 *  0x59 salt mentah, 8 byte
 *  0x61 IV mentah, 16 byte
 *  0x71 uint32le N = panjang password (<= 0x200)
 *  0x75 password mentah, N byte (512 byte acak saat dibuat)
 *
 * Derivasi kunci (PKCS5_PBKDF2_HMAC + EVP_sha256 di game):
 *  key = PBKDF2-HMAC-SHA256(password, salt, 1000, 32 byte)
 * AES-256-CBC, IV = iv mentah, padding PKCS#7.
 *
 * Terverifikasi ke file ASLI Kas (30 Nov 2026): hh.json,
 * game_state.json, sales.json, best_scores.json,
 * user_settings.json, product_info.json dan dl_cache.json
 * semuanya ter-decrypt dengan blank.png yang sama, dan
 * encrypt ulang byte-identik (tool Python ).
 */
@OptIn(ExperimentalEncodingApi::class)
object CriminalCaseCrypto {

    /** Material kunci dari blank.png (salt/IV/password mentah). */
    class KeyMaterial(
        val salt: ByteArray,
        val iv: ByteArray,
        val password: ByteArray,
    ) {
        /** Kunci AES-256 hasil PBKDF2 (diturunkan sekali, malas). */
        val key: ByteArray by lazy { pbkdf2HmacSha256(password, salt, ITERATIONS, 32) }
    }

    /** Hasil decrypt: plaintext + material kunci yang dipakai. */
    class Decrypted(val plain: ByteArray, val keyMaterial: KeyMaterial)

    /** Dokumen plaintext Criminal Case: akar objek atau array. */
    class Doc(val isArray: Boolean)

    private const val SALT_OFF = 0x59
    private const val IV_OFF = 0x61
    private const val LEN_OFF = 0x71
    private const val PW_OFF = 0x75
    private const val MAX_PW = 0x200
    private const val ITERATIONS = 1000

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    )

    /** 12 byte chunk IEND yang menutup template PNG di 0x4D..0x58. */
    private val PNG_IEND = byteArrayOf(
        0, 0, 0, 0, 0x49, 0x45, 0x4E, 0x44,
        0xAE.toByte(), 0x42, 0x60, 0x82.toByte(),
    )

    /**
     * Parse file blank.png -> material kunci. Ketat (fail-closed):
     * signature PNG + chunk IEND template di offset yang benar,
     * panjang password 1..0x200, dan ukuran file harus persis
     * 0x75 + N (file asli Kas: 629 = 0x75 + 512).
     */
    fun parseKeyFile(bytes: ByteArray): KeyMaterial? {
        if (bytes.size < PW_OFF + 1) return null
        for (i in PNG_SIGNATURE.indices) {
            if (bytes[i] != PNG_SIGNATURE[i]) return null
        }
        for (i in PNG_IEND.indices) {
            if (bytes[SALT_OFF - PNG_IEND.size + i] != PNG_IEND[i]) return null
        }
        val n = (bytes[LEN_OFF].toInt() and 0xFF) or
            ((bytes[LEN_OFF + 1].toInt() and 0xFF) shl 8) or
            ((bytes[LEN_OFF + 2].toInt() and 0xFF) shl 16) or
            ((bytes[LEN_OFF + 3].toInt() and 0xFF) shl 24)
        if (n < 1 || n > MAX_PW) return null
        if (bytes.size != PW_OFF + n) return null
        return KeyMaterial(
            salt = bytes.copyOfRange(SALT_OFF, IV_OFF),
            iv = bytes.copyOfRange(IV_OFF, LEN_OFF),
            password = bytes.copyOfRange(PW_OFF, PW_OFF + n),
        )
    }

    /**
     * PBKDF2-HMAC-SHA256. Implementasi manual Kotlin lama
     * diganti derivasi di vault Rust sejak v1.50.0
     * (VaultNative.ccDeriveKey) — signature dipertahankan
     * untuk pemanggil yang ada; hasil byte-identik
     * (dibuktikan gerbang paritas pada save asli).
     */
    fun pbkdf2HmacSha256(password: ByteArray, salt: ByteArray, iterations: Int, dkLen: Int): ByteArray {
        return VaultNative.ccDeriveKey(password, salt, iterations, dkLen)
    }

    // --- Penyimpanan blank.png (v1.14.1) ---
    // blank.png dibuat game SEKALI per perangkat dan tidak
    // pernah berubah, jadi cukup dipilih satu kali: isinya
    // disimpan di SharedPreferences aplikasi (pola yang sama
    // seperti Guid Sniper) dan dicoba otomatis setiap file
    // Criminal Case dibuka. Bila decrypt dengan kunci
    // tersimpan gagal (mis. save dari HP lain), aplikasi
    // kembali meminta blank.png dan menimpa simpanan ini.

    private const val PREFS = "criminalcase"
    private const val PREF_KEYFILE = "blank_png_base64"

    /** Representasi simpanan blank.png: base64 dari byte file aslinya. */
    fun encodeKeyFile(keyFileBytes: ByteArray): String = Base64.encode(keyFileBytes)

    /** Parse ulang blank.png dari representasi simpanan; null bila rusak/tidak valid. */
    fun decodeStoredKeyFile(stored: String): KeyMaterial? {
        val bytes = try {
            Base64.decode(stored.filter { !it.isWhitespace() })
        } catch (e: Exception) {
            return null
        }
        return parseKeyFile(bytes)
    }

    /** Simpan blank.png yang baru saja berhasil dipakai decrypt. */
    fun saveKeyFile(context: Context, keyFileBytes: ByteArray) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_KEYFILE, encodeKeyFile(keyFileBytes))
            .apply()
    }

    /** Material kunci dari blank.png tersimpan; null bila belum pernah disimpan. */
    fun loadKeyMaterial(context: Context): KeyMaterial? {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(PREF_KEYFILE, null) ?: return null
        return decodeStoredKeyFile(stored)
    }

    /**
     * Kandidat file Criminal Case: nama *.json dan isi teks
     * base64 murni yang ter-decode ke >= 32 byte kelipatan 16.
     * Ini baru saringan awal — bukti sesungguhnya adalah
     * decrypt + parse JSON yang berhasil dengan blank.png.
     */
    fun isCriminalCaseFile(bytes: ByteArray, fileName: String): Boolean {
        if (!fileName.lowercase().endsWith(".json")) return false
        val raw = decodeCipher(bytes) ?: return false
        return raw.size >= 32
    }

    /** Decode isi file (teks base64) -> ciphertext mentah; null bila bukan base64/blok tidak utuh. */
    fun decodeCipher(fileBytes: ByteArray): ByteArray? {
        val text = try {
            String(fileBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            return null
        }
        val compact = text.filter { !it.isWhitespace() }
        if (compact.length < 44) return null
        for (c in compact) {
            val ok = c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' ||
                c == '+' || c == '/' || c == '='
            if (!ok) return null
        }
        val raw = try {
            Base64.decode(compact)
        } catch (e: Exception) {
            return null
        }
        if (raw.isEmpty() || raw.size % 16 != 0) return null
        return raw
    }

    /** Decrypt file save (teks base64) dengan material kunci blank.png. */
    fun decrypt(fileBytes: ByteArray, km: KeyMaterial): Decrypted? {
        val raw = decodeCipher(fileBytes) ?: return null
        val plain = try {
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(km.key, "AES"),
                IvParameterSpec(km.iv),
            )
            cipher.doFinal(raw)
        } catch (e: Exception) {
            null
        } ?: return null
        return Decrypted(plain, km)
    }

    /** Encrypt plaintext -> isi file save (teks base64 satu baris). */
    fun encrypt(plain: ByteArray, km: KeyMaterial): ByteArray? {
        val raw = try {
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(km.key, "AES"),
                IvParameterSpec(km.iv),
            )
            cipher.doFinal(plain)
        } catch (e: Exception) {
            return null
        }
        return Base64.encode(raw).toByteArray(Charsets.UTF_8)
    }

    /** Verifikasi: decrypt hasil encrypt harus menghasilkan plaintext yang sama persis. */
    fun verifySave(fileBytes: ByteArray, km: KeyMaterial, expectedPlain: ByteArray): Boolean {
        val dec = decrypt(fileBytes, km) ?: return false
        return dec.plain.contentEquals(expectedPlain)
    }

    /**
     * Rakit ulang plaintext dari teks nilai entri menurut urutan
     * dokumen. Objek: {"k":v,...} dengan kunci dari [keys];
     * array: [v,...]. Teks nilai dipertahankan apa adanya
     * supaya tanpa edit hasilnya byte-identik.
     */
    fun buildPlain(doc: Doc, keys: List<String>, values: List<String>): ByteArray {
        val sb = StringBuilder()
        if (doc.isArray) {
            sb.append('[')
            for ((i, v) in values.withIndex()) {
                if (i > 0) sb.append(',')
                sb.append(v)
            }
            sb.append(']')
        } else {
            sb.append('{')
            for ((i, v) in values.withIndex()) {
                if (i > 0) sb.append(',')
                sb.append(org.json.JSONObject.quote(keys[i]))
                sb.append(':')
                sb.append(v)
            }
            sb.append('}')
        }
        return sb.toString().toByteArray(Charsets.UTF_8)
    }
}
