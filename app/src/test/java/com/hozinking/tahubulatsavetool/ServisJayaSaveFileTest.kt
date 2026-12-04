package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Servis Jaya: Bengkel Simulator (v1.9.0) — file save teks SJE1.
 *
 * Sampel di sini meniru struktur save asli (20 field top-level,
 * nilai dari save user yang sudah terverifikasi decrypt-nya) tapi
 * dibuat sintetis lewat ServisJayaCrypto.encrypt, jadi test berjalan
 * di mana saja tanpa fixture eksternal.
 */
class ServisJayaSaveFileTest {

    /** JSON save sintetis — struktur sama dengan save asli (kompak, tanpa spasi). */
    private fun sampleJson(): String =
        """{"Version":2,"Day":1,"Money":490000,"Level":1,"Xp":11,"Reputation":13.6488,"Minute":716.9263,"Inventory":{"item1":3},"ToolLevels":{"tool1":2},"Upgrades":{},"Tickets":{"t1":1},"Pickups":{},"NextTicketNo":62,"NextCustomerId":6,"TotalIncome":40000,"TotalServed":1,"PlaySeconds":473,"Seed":1795956194,"Rintisan":true,"Difficulty":1}"""

    private fun sampleFileBytes(): ByteArray {
        val bytes = ServisJayaCrypto.encrypt(sampleJson().toByteArray(Charsets.UTF_8))
        assertNotNull("encrypt sampel gagal", bytes)
        return bytes!!
    }

    private fun parseSample(): SaveFile {
        val dec = ServisJayaCrypto.decrypt(sampleFileBytes())
        assertNotNull("decrypt sampel gagal", dec)
        val file = SaveFile.parseServisJaya("save_servis_jaya.txt", dec!!)
        assertNotNull("parse sampel gagal", file)
        return file!!
    }

    @Test
    fun parseProduces20Entries() {
        val file = parseSample()
        assertTrue(file.isServisJaya)
        assertTrue(file.isJsonObject)
        assertFalse(file.isCitampi)
        assertFalse(file.isSniper)
        assertFalse(file.isToe3)
        assertFalse(file.isGame2048)
        assertEquals("servisjaya:sje1", file.keyName)
        assertEquals(20, file.entries.size)
        val byKey = file.entries.associateBy { it.key }
        assertEquals("490000", byKey["Money"]!!.rawValue)
        assertEquals("13.6488", byKey["Reputation"]!!.rawValue)
        assertEquals("716.9263", byKey["Minute"]!!.rawValue)
        assertEquals("true", byKey["Rintisan"]!!.rawValue)
        assertEquals("""{"item1":3}""", byKey["Inventory"]!!.rawValue)
        assertTrue(file.entries.all { it.status == EntryStatus.OK })
    }

    @Test
    fun labelsExistForAllTopLevelKeys() {
        val file = parseSample()
        val unlabeled = file.entries.filter { KeyLabels.labelFor(it.key) == null }
        assertTrue("key tanpa label: ${unlabeled.map { it.key }}", unlabeled.isEmpty())
        assertEquals("Uang", KeyLabels.labelFor("Money"))
        assertEquals("Hari ke-", KeyLabels.labelFor("Day"))
        assertEquals("Nomor tiket berikutnya", KeyLabels.labelFor("NextTicketNo"))
    }

    @Test
    fun uneditedPlainBytesIdentical() {
        val file = parseSample()
        // Rakit ulang plaintext dari entri tak-diedit harus byte-identik
        // dengan JSON asli (rawValue dipertahankan apa adanya).
        assertEquals(sampleJson(), String(file.toPlainBytes(), Charsets.UTF_8))
    }

    @Test
    fun editMoneyThenEncryptParsesBack() {
        val file = parseSample()
        // Simulasi DetailActivity.applyEdit: entri JSON diedit lewat rawValue.
        val money = file.entries.first { it.key == "Money" }
        money.rawValue = "999999999"
        val plain = file.toPlainBytes()
        val cipher = ServisJayaCrypto.encrypt(plain)
        assertNotNull(cipher)
        assertTrue(ServisJayaCrypto.verifySave(cipher!!, plain))
        val dec = ServisJayaCrypto.decrypt(cipher)
        assertNotNull(dec)
        val reparsed = SaveFile.parseServisJaya("save_servis_jaya.txt", dec!!)
        assertNotNull(reparsed)
        assertEquals(
            "999999999",
            reparsed!!.entries.first { it.key == "Money" }.rawValue,
        )
        // Field lain tidak berubah.
        assertEquals(
            "62",
            reparsed.entries.first { it.key == "NextTicketNo" }.rawValue,
        )
    }

    @Test
    fun parseRejectsNonObjectPlaintext() {
        // Plaintext bukan objek JSON (array / teks) -> parse null (fail-closed).
        val arr = ServisJayaCrypto.encrypt("[1,2,3]".toByteArray(Charsets.UTF_8))
        assertNotNull(arr)
        val decArr = ServisJayaCrypto.decrypt(arr!!)
        assertNotNull(decArr)
        assertNull(SaveFile.parseServisJaya("x.txt", decArr!!))
        val txt = ServisJayaCrypto.encrypt("halo".toByteArray(Charsets.UTF_8))
        assertNotNull(txt)
        val decTxt = ServisJayaCrypto.decrypt(txt!!)
        assertNotNull(decTxt)
        assertNull(SaveFile.parseServisJaya("x.txt", decTxt!!))
    }
}
