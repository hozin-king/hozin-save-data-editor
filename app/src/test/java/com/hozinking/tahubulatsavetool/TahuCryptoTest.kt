package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/**
 * Verifikasi crypto Kotlin terhadap kedua file.owndata asli.
 *
 * Fixture dibaca dari properti sistem `tahubulat.fixtures` (default
 * folder file kiriman user). Bila fixture tidak ada (mis. di CI), test
 * di-skip, bukan gagal.
 *
 * Hash SHA-256 plaintext di bawah dihitung dari decrypt referensi Python
 * (tahubulat_decrypt.py) — test ini mengunci kompatibilitas Kotlin
 * dengan referensi tersebut byte-per-byte.
 */
class TahuCryptoTest {

    private val fixturesDir: File
        get() = File(System.getProperty("tahubulat.fixtures") ?: "/home/hatch/workspace/user/files")

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    @Test
    fun decryptMatchesPythonReference() {
        val cases = mapOf(
            "walaidwjss2_0_cio0.owndata" to
                "c72b0041a2aaf1c1b46fba17fd845824a21575dccb907d328cf6b7005e4e4186",
            "walaidwjss2_0_jecm.owndata" to
                "ffc5b7b0338b4bce19f0bf3489c88670d306973e22a5fc052ccecf8f734d9b2e",
        )
        // v1.50.0: keyForFile/decrypt(key) hilang — decrypt
        // berjalan di vault Rust menurut nama file.
        assertNotNull(TahuCrypto.keyNameForFile("walaidwjss2_0_cio0.owndata"))
        for ((name, expectedHash) in cases) {
            val f = File(fixturesDir, name)
            assumeTrue("fixture tidak ada: $f", f.exists())
            val plain = TahuCrypto.decryptForFile(name, f.readBytes())
            assertNotNull("decrypt gagal: $name", plain)
            assertEquals("plaintext tidak sama dengan referensi Python: $name", expectedHash, sha256(plain!!))
        }
    }

    @Test
    fun encryptDecryptRoundTripByteIdentical() {
        assertNotNull(TahuCrypto.keyNameForFile("walaidwjss2_0_cio0.owndata"))
        for (name in listOf("walaidwjss2_0_cio0.owndata", "walaidwjss2_0_jecm.owndata")) {
            val f = File(fixturesDir, name)
            assumeTrue("fixture tidak ada: $f", f.exists())
            val cipher = f.readBytes()
            val plain = TahuCrypto.decryptForFile(name, cipher)
            assertNotNull(plain)
            // Encrypt ulang plaintext harus menghasilkan cipher yang sama
            // persis (DES/ECB deterministik) — kunci + padding sudah benar.
            val reEncrypted = TahuCrypto.encryptForFile(name, plain!!)
            assertNotNull(reEncrypted)
            assertArrayEquals("encrypt ulang tidak byte-identik: $name", cipher, reEncrypted)
            // Decrypt hasil encrypt ulang = plaintext awal.
            val plain2 = TahuCrypto.decryptForFile(name, reEncrypted!!)
            assertArrayEquals(plain, plain2)
        }
    }

    @Test
    fun saveFileParseRebuildByteIdentical() {
        assertNotNull(TahuCrypto.keyNameForFile("walaidwjss2_0_cio0.owndata"))
        for ((name, expectedEntries) in listOf(
            "walaidwjss2_0_cio0.owndata" to 109,
            "walaidwjss2_0_jecm.owndata" to 107,
        )) {
            val f = File(fixturesDir, name)
            assumeTrue("fixture tidak ada: $f", f.exists())
            val cipher = f.readBytes()
            val plain = TahuCrypto.decryptForFile(name, cipher)!!
            val save = SaveFile.parse(name, cipher, "walaidwjss2.own")
            assertNotNull("parse gagal: $name", save)
            assertTrue(save!!.isJsonObject)
            assertEquals(expectedEntries, save.entries.size)
            // Rakit ulang tanpa edit harus byte-identik dengan plaintext asli.
            assertArrayEquals("rebuild tidak byte-identik: $name", plain, save.toPlainBytes())
        }
    }

    @Test
    fun editEntryThenReEncryptKeepsOtherEntries() {
        assertNotNull(TahuCrypto.keyNameForFile("walaidwjss2_0_cio0.owndata"))
        val f = File(fixturesDir, "walaidwjss2_0_cio0.owndata")
        assumeTrue("fixture tidak ada: $f", f.exists())
        val cipher = f.readBytes()
        val plain = TahuCrypto.decryptForFile("walaidwjss2_0_cio0.owndata", cipher)!!
        val save = SaveFile.parse("walaidwjss2_0_cio0.owndata", cipher, "walaidwjss2.own")!!
        // Ubah satu entri (KEY_END_SEASON) lalu rebuild + encrypt + decrypt.
        val target = save.entries.first { it.key == "KEY_END_SEASON" }
        target.rawValue = "\"11-04-2027\""
        target.editedText = "\"11-04-2027\""
        val rebuilt = save.toPlainBytes()
        val cipher2 = TahuCrypto.encryptForFile("walaidwjss2_0_cio0.owndata", rebuilt)!!
        val plain2 = TahuCrypto.decryptForFile("walaidwjss2_0_cio0.owndata", cipher2)!!
        val save2 = SaveFile.parse("walaidwjss2_0_cio0.owndata", cipher2, "walaidwjss2.own")!!
        assertEquals("\"11-04-2027\"", save2.entries.first { it.key == "KEY_END_SEASON" }.rawValue)
        // Semua entri lain tidak berubah.
        for ((a, b) in save.entries.zip(save2.entries)) {
            if (a.key != "KEY_END_SEASON") assertEquals(a.key, a.rawValue, b.rawValue)
        }
        assertTrue("plaintext hasil edit harus beda dari asli", !plain.contentEquals(plain2))
    }

    @Test
    fun keySelectionByFileName() {
        assertEquals("walaidwjss2.own", TahuCrypto.keyNameForFile("walaidwjss2_0_cio0.owndata"))
        assertEquals("walaidwjss2.own", TahuCrypto.keyNameForFile("walaidwjss2_0_jecm.owndata"))
        assertEquals("walaidwjss2.own", TahuCrypto.keyNameForFile("apa saja.owndata"))
        assertEquals("kgvrjevfw.own", TahuCrypto.keyNameForFile("kgvrjevfw.own"))
        assertEquals("makjfmeoasce.own", TahuCrypto.keyNameForFile("makjfmeoasce.own"))
        assertNull(TahuCrypto.keyNameForFile("tidakdikenal.own"))
        assertNull(TahuCrypto.keyNameForFile("save.xml"))
        assertNull(TahuCrypto.keyNameForFile("walaidwjss2.own.bak"))
        assertNotNull(TahuCrypto.keyNameForFile("walaidwjss2_0_cio0.owndata"))
        assertNull(TahuCrypto.keyNameForFile("tidakdikenal.own"))
    }

    @Test
    fun splitTopLevelKeepsRawText() {
        val top = SaveFile.splitTopLevel("""{"a":1,"b":[1, 2.5, "x,y"],"c":{"d":null},"e":"a\"b"}""")
        assertNotNull(top)
        assertEquals(4, top!!.size)
        assertEquals("a" to "1", top[0])
        assertEquals("b" to """[1, 2.5, "x,y"]""", top[1])
        assertEquals("c" to """{"d":null}""", top[2])
        assertEquals("e" to """"a\"b"""", top[3])
        assertNull(SaveFile.splitTopLevel("bukan json"))
        assertNull(SaveFile.splitTopLevel("[1,2,3]"))
    }

    @Test
    fun jsonValueValidation() {
        assertTrue(SaveEntry.isValidJsonValue("""{"a": 1}"""))
        assertTrue(SaveEntry.isValidJsonValue("[1, 2]"))
        assertTrue(SaveEntry.isValidJsonValue("\"teks\""))
        assertTrue(SaveEntry.isValidJsonValue("123"))
        assertTrue(SaveEntry.isValidJsonValue("true"))
        assertTrue(SaveEntry.isValidJsonValue("null"))
        assertTrue(!SaveEntry.isValidJsonValue("""{"a": }"""))
        assertTrue(!SaveEntry.isValidJsonValue("""{"a": 1} sisa"""))
        assertTrue(!SaveEntry.isValidJsonValue(""))
    }
}
