package com.hozinking.tahubulatsavetool

/**
 * Crypto save Servis Jaya: Bengkel Simulator (Godot + C#,
 * game Kolabtech Digital Solusi).
 *
 * Skema terverifikasi terhadap file save asli
 * (lihat ServisJayaCryptoTest).
 *
 * Format file (TEKS, bukan biner):
 * <magic> + Base64( IV(16) || ciphertext || HMAC-SHA256(32) )
 * - <magic> = awalan teks 5 karakter penanda format; nilainya
 * hidup di vault Rust (sejak push77 TIDAK lagi literal di
 * berkas ini — audit black-box ronde 3 menandainya sebagai
 * jangkar plaintext di DEX).
 * - ciphertext = AES-256-CBC/PKCS7 atas JSON UTF-8.
 * - HMAC-SHA256 dihitung atas IV || ciphertext (bukan atas plaintext).
 * - Kunci AES = SHA-256( UTF8( S + "::enc" ) )
 * - Kunci HMAC = SHA-256( UTF8( S + "::mac" ) )
 * - S = rahasia bawaan game. Kunci TIDAK terikat
 * perangkat (tanpa pencampur id perangkat) — save bisa
 * dibuka/di-edit di mana saja.
 * Sejak v1.50.0 nilai S + derivasi kunci + seluruh operasi
 * decrypt/encrypt hidup di vault Rust (VaultNative.sjDecrypt
 * dan sjEncrypt); sejak push77 deteksi magic pun pindah ke
 * sana (VaultNative.sjIsServisJaya). Berkas ini hanya
 * membungkus hasilnya.
 *
 * Simpan ulang memakai IV acak baru + HMAC dihitung ulang (persis
 * perilaku encrypt game), jadi file hasil edit TIDAK byte-identik
 * dengan file asli — yang dijaga: decrypt file hasil harus
 * menghasilkan plaintext yang sama persis (lihat verifySave).
 *
 * Format cloud-sync game berbeda (awalan lain, file
 * user://cloud_sync.json) — TIDAK didukung di sini.
 */
object ServisJayaCrypto {

    /** Hasil decrypt: plaintext JSON save (UTF-8). */
    class Decrypted(
        val plain: ByteArray,
    )

    /**
 * True bila isi file adalah save Servis Jaya — deteksi dari ISI
 * (teks berawalan magic format), bukan nama file, karena nama
 * file save-nya bebas saat diekspor/dibagikan. BOM UTF-8 dan
 * spasi/newline di awal dilewati. Perbandingan magic dilakukan
 * di vault Rust (sjIsServisJaya) dengan semantik byte yang
 * sama persis seperti implementasi Kotlin lama.
 */
    fun isServisJayaFile(bytes: ByteArray): Boolean {
        return VaultNative.sjIsServisJaya(bytes)
    }

    /** Decrypt isi file Servis Jaya -> plaintext, atau null bila HMAC/padding gagal. */
    fun decrypt(bytes: ByteArray): Decrypted? {
        return try {
            val plain = VaultNative.sjDecrypt(bytes) ?: return null
            Decrypted(plain)
        } catch (e: Exception) {
            null
        }
    }

    /** Encrypt plaintext -> isi file Servis Jaya utuh (teks, sebagai byte UTF-8). */
    fun encrypt(plain: ByteArray): ByteArray? {
        return try {
            VaultNative.sjEncrypt(plain)
        } catch (e: Exception) {
            null
        }
    }

    /**
 * Verifikasi simpan Servis Jaya dari cipher yang sudah dibuat:
 * decrypt cipher harus menghasilkan plaintext yang sama persis.
 * (Banding plaintext, bukan byte file — IV acak per encrypt
 * membuat byte file selalu berbeda, seperti perilaku game.)
 */
    fun verifySave(cipher: ByteArray, plain: ByteArray): Boolean {
        val check = decrypt(cipher) ?: return false
        return check.plain.contentEquals(plain)
    }
}
