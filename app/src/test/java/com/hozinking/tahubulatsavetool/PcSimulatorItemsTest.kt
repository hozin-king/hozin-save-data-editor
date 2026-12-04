package com.hozinking.tahubulatsavetool

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * PC Simulator v1.11.0 — katalog item + tambah item + PC rakitan.
 *
 * Sampel sintetis yang sama dengan PcSimulatorSaveFileTest
 * (Hammer di (0,0,0)); nilai emas posisi dihitung dari tabel slot
 * hasil audit prefab game v1.8.3 (lihat PcSimulatorItems).
 */
class PcSimulatorItemsTest {

    private fun samplePlain(): String =
        """{"version":"1.8.3","roomName":"Test Room","coin":2000,"room":3,"gravity":true,"hardcore":false,"playtime":74.5,"temperature":30.0,"ac":false,"light":true,"sign":"","icon":"iVBORw0KGgo="}""" +
            "\n" +
            """{"playerData":{"x":1.5,"y":2.5,"z":3.5,"ry":10.0,"rx":20.0},"itemData":[{"spawnId":"Hammer","id":123,"pos":{"x":0.0,"y":0.0,"z":0.0},"rot":{"x":0.0,"y":0.0,"z":0.0,"w":1.0},"data":{"glue":false}}],"scene":{"elv":{"pos":{"x":1.0,"y":2.0,"z":3.0},"goA":false}}}"""

    private fun parseSample(): SaveFile {
        val cipher = PcSimulatorCrypto.encrypt(samplePlain().toByteArray(Charsets.UTF_8))
        assertNotNull(cipher)
        val dec = PcSimulatorCrypto.decrypt(cipher!!)
        assertNotNull(dec)
        val file = SaveFile.parsePcSimulator("Test Room.pc", dec!!)
        assertNotNull(file)
        return file!!
    }

    private fun items(file: SaveFile): JSONArray =
        JSONArray(file.entries.first { it.key == "itemData" }.rawValue)

    private fun assertClose(expected: Double, actual: Double) {
        assertTrue("expected $expected, got $actual", abs(expected - actual) < 0.001)
    }

    @Test
    fun catalogHas99VerifiedDirectItems() {
        assertEquals(99, PcSimulatorItems.DIRECT_ITEMS.size)
        assertTrue("Hammer" in PcSimulatorItems.DIRECT_ITEMS)
        assertTrue("Keyboard" in PcSimulatorItems.DIRECT_ITEMS)
        assertTrue("Case_ATX(Black)" in PcSimulatorItems.DIRECT_ITEMS)
        // Komponen dalam kardus generik TIDAK termasuk (belum terverifikasi).
        assertFalse("CPU i5-8400" in PcSimulatorItems.DIRECT_ITEMS)
    }

    @Test
    fun addItemsAppendsNextToLastItem() {
        val file = parseSample()
        assertTrue(PcSimulatorItems.addItems(file, listOf("Keyboard", "Mouse")))
        val arr = items(file)
        assertEquals(3, arr.length())
        val kb = arr.getJSONObject(1)
        assertEquals("Keyboard", kb.getString("spawnId"))
        val pos = kb.getJSONObject("pos")
        assertClose(0.7, pos.getDouble("x"))
        assertClose(0.05, pos.getDouble("y"))
        assertClose(0.0, pos.getDouble("z"))
        assertEquals(1.0, kb.getJSONObject("rot").getDouble("w"), 0.0)
        assertFalse(kb.getJSONObject("data").getBoolean("glue"))
        // id unik dan bukan id Hammer (123).
        assertTrue(kb.getInt("id") > 0 && kb.getInt("id") != 123)
        val ms = arr.getJSONObject(2)
        assertClose(1.4, ms.getJSONObject("pos").getDouble("x"))
        assertTrue(ms.getInt("id") != kb.getInt("id"))
        // Entri tertandai dirty (pola DetailActivity) supaya bisa disimpan.
        assertTrue(file.entries.first { it.key == "itemData" }.isDirty)
    }

    @Test
    fun addItemsRejectsUnverifiedSpawnId() {
        val file = parseSample()
        assertFalse(PcSimulatorItems.addItems(file, listOf("CPU i5-8400")))
        assertEquals(1, items(file).length())
    }

    @Test
    fun buildPcAppendsFullAssembledPc() {
        val file = parseSample()
        assertTrue(PcSimulatorItems.buildPc(file))
        val arr = items(file)
        assertEquals(12, arr.length())
        val names = (0 until arr.length()).map { arr.getJSONObject(it).getString("spawnId") }
        assertEquals(
            listOf(
                "Hammer", "Case_ATX(Black)", "ATX", "CPU i5-8400", "Cooler",
                "RAM 8GB", "RAM 8GB", "GTX1070", "PSU 500W", "SSD 512GB",
                "Cover_ATX(Glass)", "CaseFan",
            ),
            names,
        )
        // Case berdiri di lantai sampel (anchor Hammer y=0): (3.6, 1.97, 0).
        val casePos = arr.getJSONObject(1).getJSONObject("pos")
        assertClose(3.6, casePos.getDouble("x"))
        assertClose(1.97, casePos.getDouble("y"))
        assertClose(0.0, casePos.getDouble("z"))
        // Motherboard di slot case: (2.88, 2.41, -0.835), rotasi slotnya.
        val mobo = arr.getJSONObject(2)
        val moboPos = mobo.getJSONObject("pos")
        assertClose(2.88, moboPos.getDouble("x"))
        assertClose(2.41, moboPos.getDouble("y"))
        assertClose(-0.835, moboPos.getDouble("z"))
        assertClose(0.5, mobo.getJSONObject("rot").getDouble("x"))
        assertClose(-0.5, mobo.getJSONObject("rot").getDouble("z"))
        // CPU di slot motherboard: (2.953, 3.17, -1.015).
        val cpuPos = arr.getJSONObject(3).getJSONObject("pos")
        assertClose(2.953, cpuPos.getDouble("x"))
        assertClose(3.17, cpuPos.getDouble("y"))
        assertClose(-1.015, cpuPos.getDouble("z"))
        // Semua id unik.
        val ids = (0 until arr.length()).map { arr.getJSONObject(it).getInt("id") }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun buildThenSaveRoundTrips() {
        val file = parseSample()
        assertTrue(PcSimulatorItems.buildPc(file))
        val plain = file.toPlainBytes()
        val cipher = PcSimulatorCrypto.encrypt(plain)
        assertNotNull(cipher)
        assertTrue(PcSimulatorCrypto.verifySave(cipher!!, plain))
        val dec = PcSimulatorCrypto.decrypt(cipher)
        val reparsed = SaveFile.parsePcSimulator("Test Room.pc", dec!!)
        assertNotNull(reparsed)
        val arr = JSONArray(reparsed!!.entries.first { it.key == "itemData" }.rawValue)
        assertEquals(12, arr.length())
    }

    @Test
    fun itemsRejectNonPcFile() {
        // File sintetis PC yang isPcSimulator-nya dimatikan tidak disentuh.
        val file = parseSample()
        val other = SaveFile(
            file.fileName, file.keyName, file.entries, file.isJsonObject,
            isPcSimulator = false, pcContentStart = file.pcContentStart,
        )
        assertFalse(PcSimulatorItems.addItems(other, listOf("Keyboard")))
        assertFalse(PcSimulatorItems.buildPc(other))
    }
}
