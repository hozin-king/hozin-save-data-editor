package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Uji CriminalCaseCrypto: PBKDF2-HMAC-SHA256 (vektor uji
 * terpublikasi), parse blank.png (struktur format),
 * dan round-trip AES-256-CBC + base64.
 */
class CriminalCaseCryptoTest {

    private fun hex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    @Test
    fun pbkdf2KnownAnswerVectors() {
        val pw = "password".toByteArray(Charsets.UTF_8)
        val salt = "salt".toByteArray(Charsets.UTF_8)
        assertEquals(
            "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b",
            hex(CriminalCaseCrypto.pbkdf2HmacSha256(pw, salt, 1, 32)),
        )
        assertEquals(
            "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43",
            hex(CriminalCaseCrypto.pbkdf2HmacSha256(pw, salt, 2, 32)),
        )
        assertEquals(
            "c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a",
            hex(CriminalCaseCrypto.pbkdf2HmacSha256(pw, salt, 4096, 32)),
        )
    }

    /** Bangun blank.png sintetis persis format game: header PNG 89 byte + salt + IV + N + password. */
    private fun buildKeyFile(password: ByteArray): ByteArray {
        val header = ByteArray(0x59)
        val sig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        System.arraycopy(sig, 0, header, 0, sig.size)
        val iend = byteArrayOf(0, 0, 0, 0, 0x49, 0x45, 0x4E, 0x44, 0xAE.toByte(), 0x42, 0x60, 0x82.toByte())
        System.arraycopy(iend, 0, header, 0x59 - iend.size, iend.size)
        val salt = ByteArray(8) { (it * 7 + 1).toByte() }
        val iv = ByteArray(16) { (it * 3 + 2).toByte() }
        val n = password.size
        val len = byteArrayOf(
            n.toByte(), (n ushr 8).toByte(), (n ushr 16).toByte(), (n ushr 24).toByte(),
        )
        return header + salt + iv + len + password
    }

    @Test
    fun parseKeyFileReadsFields() {
        val password = ByteArray(512) { (it * 5 + 3).toByte() }
        val km = CriminalCaseCrypto.parseKeyFile(buildKeyFile(password))
        assertNotNull(km)
        assertArrayEquals(ByteArray(8) { (it * 7 + 1).toByte() }, km!!.salt)
        assertArrayEquals(ByteArray(16) { (it * 3 + 2).toByte() }, km.iv)
        assertArrayEquals(password, km.password)
        assertEquals(32, km.key.size)
    }

    @Test
    fun parseKeyFileRejectsBadFiles() {
        val good = buildKeyFile(ByteArray(512) { 0x41 })
        // Ukuran tidak persis 0x75 + N.
        assertNull(CriminalCaseCrypto.parseKeyFile(good.copyOf(good.size - 1)))
        assertNull(CriminalCaseCrypto.parseKeyFile(good + byteArrayOf(0)))
        // Signature PNG rusak.
        val badSig = good.copyOf()
        badSig[0] = 0
        assertNull(CriminalCaseCrypto.parseKeyFile(badSig))
        // Terlalu pendek.
        assertNull(CriminalCaseCrypto.parseKeyFile(ByteArray(16)))
    }

    private fun sampleKeyMaterial(): CriminalCaseCrypto.KeyMaterial =
        CriminalCaseCrypto.parseKeyFile(buildKeyFile(ByteArray(512) { (it * 11 + 7).toByte() }))!!

    @Test
    fun encryptDecryptRoundTrip() {
        val km = sampleKeyMaterial()
        val plain = "{\"energy\":65542,\"country\":\"id\"}".toByteArray(Charsets.UTF_8)
        val fileBytes = CriminalCaseCrypto.encrypt(plain, km)
        assertNotNull(fileBytes)
        // Isi file = teks base64 satu baris (tanpa newline).
        val text = String(fileBytes!!, Charsets.UTF_8)
        assertFalse(text.contains('\n'))
        val dec = CriminalCaseCrypto.decrypt(fileBytes, km)
        assertNotNull(dec)
        assertArrayEquals(plain, dec!!.plain)
        assertTrue(CriminalCaseCrypto.verifySave(fileBytes, km, plain))
    }

    @Test
    fun decryptWithWrongKeyDoesNotYieldPlaintext() {
        val km = sampleKeyMaterial()
        val wrong = CriminalCaseCrypto.parseKeyFile(
            buildKeyFile(ByteArray(512) { (it * 13 + 1).toByte() })
        )!!
        val plain = "[{\"id\":6,\"start_time\":1788840000}]".toByteArray(Charsets.UTF_8)
        val fileBytes = CriminalCaseCrypto.encrypt(plain, km)!!
        val dec = CriminalCaseCrypto.decrypt(fileBytes, wrong)
        assertTrue(dec == null || !dec.plain.contentEquals(plain))
    }

    @Test
    fun detectionRequiresJsonNameAndBase64Body() {
        val km = sampleKeyMaterial()
        val plain = "{\"a\":1}".toByteArray(Charsets.UTF_8)
        val fileBytes = CriminalCaseCrypto.encrypt(plain, km)!!
        assertTrue(CriminalCaseCrypto.isCriminalCaseFile(fileBytes, "hh.json"))
        assertTrue(CriminalCaseCrypto.isCriminalCaseFile(fileBytes, "game_state.json"))
        assertFalse(CriminalCaseCrypto.isCriminalCaseFile(fileBytes, "hh.txt"))
        // JSON polos (bukan base64) tidak terdeteksi.
        assertFalse(CriminalCaseCrypto.isCriminalCaseFile(plain, "hh.json"))
        // Teks acak juga tidak.
        assertFalse(
            CriminalCaseCrypto.isCriminalCaseFile(
                "bukan base64 sama sekali!!!".toByteArray(Charsets.UTF_8), "x.json",
            )
        )
    }

    @Test
    fun storedKeyFileRoundTrip() {
        // Representasi simpanan v1.14.1: base64 byte blank.png —
        // parse ulang harus menghasilkan material kunci yang sama.
        val keyFile = buildKeyFile(ByteArray(512) { (it * 5 + 3).toByte() })
        val stored = CriminalCaseCrypto.encodeKeyFile(keyFile)
        val km = CriminalCaseCrypto.decodeStoredKeyFile(stored)
        assertNotNull(km)
        assertArrayEquals(ByteArray(8) { (it * 7 + 1).toByte() }, km!!.salt)
        assertArrayEquals(ByteArray(16) { (it * 3 + 2).toByte() }, km.iv)
        assertEquals(512, km.password.size)
        // Simpanan rusak -> null, bukan crash.
        assertNull(CriminalCaseCrypto.decodeStoredKeyFile("!!!bukan-base64!!!"))
        assertNull(CriminalCaseCrypto.decodeStoredKeyFile(""))
    }

    @Test
    fun buildPlainArrayRoundTrip() {
        val doc = CriminalCaseCrypto.Doc(isArray = true)
        val values = listOf("{\"id\":6}", "{\"id\":5}", "42")
        val built = CriminalCaseCrypto.buildPlain(doc, emptyList(), values)
        assertEquals("[{\"id\":6},{\"id\":5},42]", String(built, Charsets.UTF_8))
    }
}
