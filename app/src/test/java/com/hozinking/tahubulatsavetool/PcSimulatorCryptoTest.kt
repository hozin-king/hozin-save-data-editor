package com.hozinking.tahubulatsavetool

import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Verifikasi crypto save PC Simulator (format.pc, XOR 129, v1.10.0).
 *
 * Test sintetis berjalan di mana saja (crypto murni Kotlin, tanpa
 * native). Test file asli membaca fixture dari properti
 * `pcsimulator.fixture` (default file save user dari analisis);
 * bila file tidak ada, test di-skip, bukan gagal — pola sama
 * seperti ServisJayaCryptoTest.
 */
class PcSimulatorCryptoTest {

    private val fixtureFile: File
        get() = File(
            System.getProperty("pcsimulator.fixture")
                ?: "/home/hatch/workspace/user/files/New_Scene_0_as7i.pc",
        )

    /** Plaintext sintetis — struktur sama dengan save asli (dua dokumen JSON). */
    private fun samplePlain(): String =
        """{"version":"1.8.3","roomName":"Test Room","coin":2000,"room":3,"gravity":true,"hardcore":false,"playtime":74.5,"temperature":30.0,"ac":false,"light":true,"sign":"","icon":"iVBORw0KGgo="}""" +
            "\n" +
            """{"playerData":{"x":1.5,"y":2.5,"z":3.5,"ry":10.0,"rx":20.0},"itemData":[{"spawnId":"Hammer","id":123,"pos":{"x":0.0,"y":0.0,"z":0.0},"rot":{"x":0.0,"y":0.0,"z":0.0,"w":1.0},"data":{"glue":false}}],"scene":{"elv":{"pos":{"x":1.0,"y":2.0,"z":3.0},"goA":false}}}"""

    @Test
    fun decryptRealFileMatchesKnownValues() {
        val f = fixtureFile
        assumeTrue("fixture tidak ada: $f", f.exists())
        val bytes = f.readBytes()
        assertTrue(PcSimulatorCrypto.isPcSimulatorFile(bytes))
        val dec = PcSimulatorCrypto.decrypt(bytes)
        assertNotNull("decrypt gagal — kunci/struktur salah?", dec)
        val text = String(dec!!.plain, Charsets.UTF_8)
        val lines = text.split("\n", limit = 2)
        assertEquals(2, lines.size)
        val gameData = JSONObject(lines[0])
        // Nilai dari save asli (terverifikasi).
        assertEquals("1.8.3", gameData.getString("version"))
        assertEquals("New Scene", gameData.getString("roomName"))
        assertEquals(2000, gameData.getInt("coin"))
        assertEquals(3, gameData.getInt("room"))
        val content = JSONObject(lines[1])
        val items = content.getJSONArray("itemData")
        assertEquals(1, items.length())
        assertEquals("Hammer", items.getJSONObject(0).getString("spawnId"))
        assertEquals(
            4.27340937,
            content.getJSONObject("playerData").getDouble("x"),
            0.000001,
        )
    }

    @Test
    fun reEncryptRealFileByteIdentical() {
        val f = fixtureFile
        assumeTrue("fixture tidak ada: $f", f.exists())
        val bytes = f.readBytes()
        val dec = PcSimulatorCrypto.decrypt(bytes)
        assertNotNull(dec)
        // XOR deterministik: encrypt ulang plaintext hasil decrypt
        // harus menghasilkan byte file yang PERSIS sama dengan asli.
        val reEncrypted = PcSimulatorCrypto.encrypt(dec!!.plain)
        assertNotNull(reEncrypted)
        assertArrayEquals(bytes, reEncrypted)
    }

    @Test
    fun syntheticRoundTrip() {
        val plain = samplePlain().toByteArray(Charsets.UTF_8)
        val cipher = PcSimulatorCrypto.encrypt(plain)
        assertNotNull(cipher)
        assertTrue(PcSimulatorCrypto.isPcSimulatorFile(cipher!!))
        assertTrue(PcSimulatorCrypto.verifySave(cipher, plain))
        val dec = PcSimulatorCrypto.decrypt(cipher)
        assertNotNull(dec)
        assertArrayEquals(plain, dec!!.plain)
    }

    @Test
    fun detectionRejectsOtherFormats() {
        // Teks Servis Jaya (SJE1:) bukan save PC Simulator.
        assertFalse(
            PcSimulatorCrypto.isPcSimulatorFile(
                "SJE1:AAAABBBBCCCC".toByteArray(Charsets.UTF_8),
            ),
        )
        // Satu dokumen JSON saja (tanpa dokumen content) ditolak.
        val single = PcSimulatorCrypto.encrypt(
            """{"roomName":"X","coin":1}""".toByteArray(Charsets.UTF_8),
        )
        assertNotNull(single)
        assertFalse(PcSimulatorCrypto.isPcSimulatorFile(single!!))
        assertNull(PcSimulatorCrypto.decrypt(single))
        // Byte acak bukan UTF-8 valid -> ditolak.
        assertFalse(PcSimulatorCrypto.isPcSimulatorFile(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x01)))
        assertNull(PcSimulatorCrypto.decrypt(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0x01)))
    }
}
