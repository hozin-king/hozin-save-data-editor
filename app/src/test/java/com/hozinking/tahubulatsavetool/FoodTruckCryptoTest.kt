package com.hozinking.tahubulatsavetool

import org.json.JSONObject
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
 * Verifikasi crypto + auto-deteksi Food Truck Tahu Bulat (v1.2.0).
 *
 * Fixture dibaca dari properti sistem `foodtruck.fixtures` (default
 * folder fixture hasil decrypt). Bila fixture tidak ada (mis. di CI),
 * test di-skip, bukan gagal — pola sama seperti TahuCryptoTest.
 *
 * Hash SHA-256 plaintext di bawah dihitung dari decrypt referensi
 * Python (foodtruck_keys_LOCAL_ONLY.py) — test ini mengunci
 * kompatibilitas Kotlin dengan referensi tersebut byte-per-byte.
 */
class FoodTruckCryptoTest {

    private val fixturesDir: File
        get() = File(System.getProperty("foodtruck.fixtures") ?: "/home/hatch/workspace/rea-foodtruck-decrypt")

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    @Test
    fun decryptMatchesPythonReference() {
        val f = File(fixturesDir, "Datadata_1_hjdc.bin")
        assumeTrue("fixture tidak ada: $f", f.exists())
        // v1.50.0: keyForFile/decrypt(key) hilang — decrypt
        // berjalan di vault Rust menurut nama file.
        assertNotNull(TahuCrypto.keyNameForFile("Datadata_1_hjdc.bin"))
        val plain = TahuCrypto.decryptForFile("Datadata_1_hjdc.bin", f.readBytes())
        assertNotNull("decrypt gagal: Datadata_1_hjdc.bin", plain)
        // SHA-256 plaintext mentah (compact JSON, 1934 byte).
        assertEquals(
            "plaintext tidak sama dengan referensi Python",
            "e52b6cbe0ab96115b8d92df82dc453dcf16566261e162daea26ea322f0ca48c2",
            sha256(plain!!),
        )
        // Isi JSON-nya sama dengan datadata.decrypted.json referensi
        // (file itu pretty-print, jadi bandingkan secara semantik).
        val refFile = File(fixturesDir, "datadata.decrypted.json")
        assumeTrue("referensi tidak ada: $refFile", refFile.exists())
        val refObj = JSONObject(refFile.readText())
        val plainObj = JSONObject(String(plain, Charsets.UTF_8))
        assertTrue("isi JSON tidak sama dengan referensi", plainObj.similar(refObj))
    }

    @Test
    fun encryptDecryptRoundTripByteIdentical() {
        val f = File(fixturesDir, "Datadata_1_hjdc.bin")
        assumeTrue("fixture tidak ada: $f", f.exists())
        assertNotNull(TahuCrypto.keyNameForFile("Datadata_1_hjdc.bin"))
        val cipher = f.readBytes()
        val plain = TahuCrypto.decryptForFile("Datadata_1_hjdc.bin", cipher)
        assertNotNull(plain)
        // Encrypt ulang plaintext harus menghasilkan cipher yang sama
        // persis (DES/ECB deterministik).
        val reEncrypted = TahuCrypto.encryptForFile("Datadata_1_hjdc.bin", plain!!)
        assertNotNull(reEncrypted)
        assertArrayEquals("encrypt ulang tidak byte-identik", cipher, reEncrypted)
        assertArrayEquals(plain, TahuCrypto.decryptForFile("Datadata_1_hjdc.bin", reEncrypted!!))
    }

    @Test
    fun saveFileParseRebuildByteIdentical() {
        val f = File(fixturesDir, "Datadata_1_hjdc.bin")
        assumeTrue("fixture tidak ada: $f", f.exists())
        assertNotNull(TahuCrypto.keyNameForFile("Datadata_1_hjdc.bin"))
        val cipher = f.readBytes()
        val plain = TahuCrypto.decryptForFile("Datadata_1_hjdc.bin", cipher)!!
        val save = SaveFile.parse("Datadata_1_hjdc.bin", cipher, "foodtruck:Data")
        assertNotNull("parse gagal", save)
        assertTrue(save!!.isJsonObject)
        assertEquals(39, save.entries.size)
        // Rakit ulang tanpa edit harus byte-identik dengan plaintext asli.
        assertArrayEquals("rebuild tidak byte-identik", plain, save.toPlainBytes())
    }

    @Test
    fun wrongSlotKeyFails() {
        val f = File(fixturesDir, "Datadata_1_hjdc.bin")
        assumeTrue("fixture tidak ada: $f", f.exists())
        // Key slot lain terhadap file Data harus gagal — tiap slot
        // key-nya sendiri. Sejak v1.50.0 kunci dipilih vault
        // menurut NAMA file, jadi file Data yang di-parse dengan
        // nama slot lain ter-decrypt memakai key slot itu.
        for (slot in listOf("Config", "Achievement", "AnalyticData")) {
            assertEquals("foodtruck:$slot", TahuCrypto.keyNameForFile("${slot}data"))
            val save = SaveFile.parse("${slot}data", f.readBytes(), "foodtruck:$slot")
            assertNull("parse harus gagal dengan key $slot", save)
        }
    }

    @Test
    fun autoDetectionByFileName() {
        // Food Truck: nama disk kanonis + varian export.
        assertEquals("foodtruck:Data", TahuCrypto.keyNameForFile("Datadata_1_hjdc.bin"))
        assertEquals("foodtruck:Data", TahuCrypto.keyNameForFile("Datadata"))
        assertEquals("foodtruck:Data", TahuCrypto.keyNameForFile("DATADATA_1_HJDC.BIN"))
        assertEquals("foodtruck:Config", TahuCrypto.keyNameForFile("Configdata"))
        assertEquals("foodtruck:Config", TahuCrypto.keyNameForFile("Configdata_1_abc.bin"))
        assertEquals("foodtruck:Achievement", TahuCrypto.keyNameForFile("Achievementdata"))
        assertEquals("foodtruck:AnalyticData", TahuCrypto.keyNameForFile("AnalyticDatadata"))
        assertEquals("foodtruck:AnalyticData", TahuCrypto.keyNameForFile("AnalyticDatadata_2_x.bin"))
        assertNotNull(TahuCrypto.keyNameForFile("Datadata_1_hjdc.bin"))
        assertNotNull(TahuCrypto.keyNameForFile("Configdata"))
        // Tahu Bulat tetap dikenali seperti sebelumnya.
        assertEquals("walaidwjss2.own", TahuCrypto.keyNameForFile("walaidwjss2_0_cio0.owndata"))
        assertEquals("kgvrjevfw.own", TahuCrypto.keyNameForFile("kgvrjevfw.own"))
        // Nama tak dikenal -> tolak (fail-closed).
        assertNull(TahuCrypto.keyNameForFile("data.bin"))
        assertNull(TahuCrypto.keyNameForFile("random.bin"))
        assertNull(TahuCrypto.keyNameForFile("save.xml"))
        assertNull(TahuCrypto.keyNameForFile("Datadatax.bin"))
        assertNull(TahuCrypto.keyNameForFile("random.bin"))
    }
}
