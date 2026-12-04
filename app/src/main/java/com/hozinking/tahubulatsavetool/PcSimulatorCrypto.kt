package com.hozinking.tahubulatsavetool

/**
 * Crypto save PC Simulator (com.Yiming.PC, Unity IL2CPP).
 *
 * Skema terverifikasi terhadap file save asli: decrypt
 * menghasilkan JSON utuh dan encrypt ulang tanpa edit
 * BYTE-IDENTIK dengan file asli (lihat PcSimulatorCryptoTest).
 *
 * Format file (TEKS UTF-8, ekstensi ".pc", folder "/saves/" game):
 * cipher_char = plain_char XOR kunci untuk SETIAP karakter teks.
 * - Kunci = satu nilai int global game; encrypt dan
 * decrypt memakai operasi yang sama (XOR per
 * UTF-16 code unit, hasil di-mask 16 bit — persis semantik
 * char Kotlin/C#). Sejak v1.50.0 nilai kunci + operasi XOR
 * hidup di vault Rust (VaultNative.pcXorText); Kotlin tidak
 * lagi memuat nilainya.
 * - Plaintext = DUA dokumen JSON dipisah satu newline ("\n"):
 * baris 1 gameData (version, roomName, coin, room, gravity,
 * hardcore, playtime, temperature, ac, light, sign,
 * icon = screenshot scene sebagai base64 PNG) dan baris 2
 * content (playerData, itemData[], scene).
 * - Kunci global game (bukan per file / per perangkat) — save
 * bisa dibuka dan di-edit di mana saja.
 */
object PcSimulatorCrypto {

    /** Hasil decrypt: plaintext (dua dokumen JSON dipisah newline, UTF-8). */
    class Decrypted(
        val plain: ByteArray,
    )

    /** XOR setiap karakter teks dengan kunci game (encrypt = decrypt; di vault Rust). */
    fun xorText(text: String): String = VaultNative.pcXorText(text)

    /**
 * True bila isi file adalah save PC Simulator — deteksi dari
 * ISI, bukan nama file (nama scene bebas, mis. "New Scene 0.pc"):
 * bytes harus UTF-8 valid dan hasil XOR-nya harus berbentuk
 * plaintext save (lihat looksLikePlaintext).
 */
    fun isPcSimulatorFile(bytes: ByteArray): Boolean {
        if (!SaveEntry.isValidUtf8(bytes)) return false
        return looksLikePlaintext(xorText(String(bytes, Charsets.UTF_8)))
    }

    /**
 * Bentuk plaintext save: dokumen JSON pertama (gameData) yang
 * memuat field khas "roomName" + "coin", dipisah newline dari
 * dokumen JSON kedua (content).
 */
    private fun looksLikePlaintext(plain: String): Boolean {
        if (!plain.startsWith("{")) return false
        val nl = plain.indexOf('\n')
        if (nl < 0) return false
        val line1 = plain.substring(0, nl)
        val rest = plain.substring(nl + 1).trimStart()
        return rest.startsWith("{") &&
            line1.contains("\"roomName\"") && line1.contains("\"coin\"")
    }

    /** Decrypt isi file.pc -> plaintext, atau null bila strukturnya tidak cocok. */
    fun decrypt(bytes: ByteArray): Decrypted? {
        return try {
            if (!SaveEntry.isValidUtf8(bytes)) return null
            val plain = xorText(String(bytes, Charsets.UTF_8))
            if (!looksLikePlaintext(plain)) return null
            Decrypted(plain.toByteArray(Charsets.UTF_8))
        } catch (e: Exception) {
            null
        }
    }

    /** Encrypt plaintext -> isi file.pc utuh (teks, sebagai byte UTF-8). */
    fun encrypt(plain: ByteArray): ByteArray? {
        return try {
            xorText(String(plain, Charsets.UTF_8)).toByteArray(Charsets.UTF_8)
        } catch (e: Exception) {
            null
        }
    }

    /**
 * Verifikasi simpan PC Simulator: decrypt cipher harus
 * menghasilkan plaintext yang sama persis. (XOR deterministik —
 * tanpa edit, encrypt ulang bahkan byte-identik dengan file
 * asli game.)
 */
    fun verifySave(cipher: ByteArray, plain: ByteArray): Boolean {
        val check = decrypt(cipher) ?: return false
        return check.plain.contentEquals(plain)
    }
}
