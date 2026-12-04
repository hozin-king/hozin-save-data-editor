package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PC Simulator (v1.10.0) — file save.pc (XOR 129, dua dokumen JSON).
 *
 * Sampel di sini meniru struktur save asli (gameData 12 field +
 * content 3 field, nilai dari save user yang sudah terverifikasi
 * decrypt-nya) tapi dibuat sintetis lewat PcSimulatorCrypto.encrypt,
 * jadi test berjalan di mana saja tanpa fixture eksternal.
 */
class PcSimulatorSaveFileTest {

    /** Plaintext sintetis dua dokumen — struktur sama dengan save asli. */
    private fun samplePlain(): String =
        """{"version":"1.8.3","roomName":"Test Room","coin":2000,"room":3,"gravity":true,"hardcore":false,"playtime":74.5,"temperature":30.0,"ac":false,"light":true,"sign":"","icon":"iVBORw0KGgo="}""" +
            "\n" +
            """{"playerData":{"x":1.5,"y":2.5,"z":3.5,"ry":10.0,"rx":20.0},"itemData":[{"spawnId":"Hammer","id":123,"pos":{"x":0.0,"y":0.0,"z":0.0},"rot":{"x":0.0,"y":0.0,"z":0.0,"w":1.0},"data":{"glue":false}}],"scene":{"elv":{"pos":{"x":1.0,"y":2.0,"z":3.0},"goA":false}}}"""

    private fun parseSample(): SaveFile {
        val cipher = PcSimulatorCrypto.encrypt(samplePlain().toByteArray(Charsets.UTF_8))
        assertNotNull("encrypt sampel gagal", cipher)
        val dec = PcSimulatorCrypto.decrypt(cipher!!)
        assertNotNull("decrypt sampel gagal", dec)
        val file = SaveFile.parsePcSimulator("Test Room.pc", dec!!)
        assertNotNull("parse sampel gagal", file)
        return file!!
    }

    @Test
    fun parseProduces15EntriesFromTwoDocuments() {
        val file = parseSample()
        assertTrue(file.isPcSimulator)
        assertTrue(file.isJsonObject)
        assertFalse(file.isCitampi)
        assertFalse(file.isSniper)
        assertFalse(file.isServisJaya)
        assertFalse(file.isToe3)
        assertFalse(file.isGame2048)
        assertEquals("pcsimulator:.pc", file.keyName)
        // 12 entri gameData + 3 entri content; batas di indeks 12.
        assertEquals(15, file.entries.size)
        assertEquals(12, file.pcContentStart)
        val byKey = file.entries.associateBy { it.key }
        assertEquals("2000", byKey["coin"]!!.rawValue)
        assertEquals("\"Test Room\"", byKey["roomName"]!!.rawValue)
        assertEquals("30.0", byKey["temperature"]!!.rawValue)
        assertTrue(byKey["itemData"]!!.rawValue.contains("\"spawnId\":\"Hammer\""))
        assertTrue(file.entries.all { it.status == EntryStatus.OK })
    }

    @Test
    fun labelsExistForAllTopLevelKeys() {
        val file = parseSample()
        val unlabeled = file.entries.filter { KeyLabels.labelFor(it.key) == null }
        assertTrue("key tanpa label: ${unlabeled.map { it.key }}", unlabeled.isEmpty())
        assertEquals("Koin", KeyLabels.labelFor("coin"))
        assertEquals("Nama ruangan/scene", KeyLabels.labelFor("roomName"))
        assertEquals("Daftar item terpasang", KeyLabels.labelFor("itemData"))
    }

    @Test
    fun uneditedPlainBytesIdentical() {
        val file = parseSample()
        // Rakit ulang plaintext dari entri tak-diedit harus
        // byte-identik dengan plaintext asli (dua dokumen + newline).
        assertEquals(samplePlain(), String(file.toPlainBytes(), Charsets.UTF_8))
    }

    @Test
    fun editCoinThenEncryptParsesBack() {
        val file = parseSample()
        // Simulasi DetailActivity.applyEdit: entri JSON diedit lewat rawValue.
        val coin = file.entries.first { it.key == "coin" }
        coin.rawValue = "999999"
        val plain = file.toPlainBytes()
        val cipher = PcSimulatorCrypto.encrypt(plain)
        assertNotNull(cipher)
        assertTrue(PcSimulatorCrypto.verifySave(cipher!!, plain))
        val dec = PcSimulatorCrypto.decrypt(cipher)
        assertNotNull(dec)
        val reparsed = SaveFile.parsePcSimulator("Test Room.pc", dec!!)
        assertNotNull(reparsed)
        assertEquals(
            "999999",
            reparsed!!.entries.first { it.key == "coin" }.rawValue,
        )
        // Dokumen content tidak berubah.
        assertTrue(
            reparsed.entries.first { it.key == "itemData" }.rawValue
                .contains("\"spawnId\":\"Hammer\""),
        )
    }

    @Test
    fun parseRejectsMalformedPlaintext() {
        // Satu dokumen saja (tanpa newline + dokumen content) -> null.
        val single = PcSimulatorCrypto.Decrypted(
            """{"version":"1.8.3","roomName":"X","coin":1}""".toByteArray(Charsets.UTF_8),
        )
        assertNull(SaveFile.parsePcSimulator("x.pc", single))
        // Dokumen kedua bukan objek JSON -> null (fail-closed).
        val badSecond = PcSimulatorCrypto.Decrypted(
            ("""{"version":"1.8.3","roomName":"X","coin":1}""" + "\n" + "[1,2,3]")
                .toByteArray(Charsets.UTF_8),
        )
        assertNull(SaveFile.parsePcSimulator("x.pc", badSecond))
    }
}
