package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

/**
 * GTA San Andreas mobile (.b) v1.12.0 — format biner BLOCK +
 * checksum jumlah byte. Sampel sintetis meniru struktur save
 * asli yang sudah terverifikasi decrypt-nya (Block 0 428 byte
 * dengan nama UTF-16LE, Block 15 44 byte diawali 0x28, Block 16
 * 1940 byte dengan kunci GXT di 0x544).
 */
class GtaSaSaveTest {

    private fun writeInt(b: ByteArray, off: Int, v: Int) {
        b[off] = (v and 0xFF).toByte()
        b[off + 1] = ((v shr 8) and 0xFF).toByte()
        b[off + 2] = ((v shr 16) and 0xFF).toByte()
        b[off + 3] = ((v shr 24) and 0xFF).toByte()
    }

    private fun sampleBytes(): ByteArray {
        val out = ByteArrayOutputStream()
        fun block(payload: ByteArray) {
            out.write("BLOCK".toByteArray(Charsets.US_ASCII))
            out.write(payload)
        }
        // Block 0: version ID + nama UTF-16LE di +4.
        val b0 = ByteArray(428)
        writeInt(b0, 0, 0x147728C3)
        val nameBytes = "HEIST_9".toByteArray(Charset.forName("UTF-16LE"))
        System.arraycopy(nameBytes, 0, b0, 4, nameBytes.size)
        block(b0)
        // Block 15: 0x28, money 123456, flags.
        val b15 = ByteArray(44)
        writeInt(b15, 0, 0x28)
        writeInt(b15, 4, 123456)
        writeInt(b15, 0x10, 123456)
        b15[0x20] = 1 // infinite run
        b15[0x21] = 0 // fast reload
        b15[0x22] = 1 // fireproof
        b15[0x24] = 150.toByte() // max armor
        block(b15)
        // Block 16: kunci GXT misi terakhir di 0x544.
        val b16 = ByteArray(1940)
        val gxt = "HEIST_9".toByteArray(Charsets.US_ASCII)
        System.arraycopy(gxt, 0, b16, 0x544, gxt.size)
        block(b16)
        out.write(ByteArray(64)) // padding
        val body = out.toByteArray()
        var sum = 0
        for (x in body) sum += x.toInt() and 0xFF
        val tail = ByteArray(4)
        writeInt(tail, 0, sum)
        return body + tail
    }

    @Test
    fun parseExtractsVerifiedFields() {
        val bytes = sampleBytes()
        assertTrue(GtaSaSave.isGtaSaFile(bytes))
        val doc = GtaSaSave.parse(bytes)
        assertNotNull(doc)
        assertEquals("HEIST_9", doc!!.saveName)
        assertEquals("HEIST_9", doc.lastMission)
        assertEquals(123456, doc.money)
        assertEquals(1, doc.infiniteRun)
        assertEquals(0, doc.fastReload)
        assertEquals(1, doc.fireproof)
        assertEquals(150, doc.maxArmor)
    }

    @Test
    fun uneditedBuildIsByteIdentical() {
        val bytes = sampleBytes()
        val doc = GtaSaSave.parse(bytes)!!
        val rebuilt = GtaSaSave.build(
            doc, doc.money, doc.infiniteRun, doc.fastReload, doc.fireproof, doc.maxArmor,
        )
        assertTrue(bytes.contentEquals(rebuilt))
    }

    @Test
    fun buildPatchesMoneyAndFixesChecksum() {
        val bytes = sampleBytes()
        val doc = GtaSaSave.parse(bytes)!!
        val rebuilt = GtaSaSave.build(doc, 777, 0, 1, 0, 100)
        assertTrue(GtaSaSave.checksumOk(rebuilt))
        val reparsed = GtaSaSave.parse(rebuilt)
        assertNotNull(reparsed)
        assertEquals(777, reparsed!!.money)
        assertEquals(0, reparsed.infiniteRun)
        assertEquals(1, reparsed.fastReload)
        assertEquals(0, reparsed.fireproof)
        assertEquals(100, reparsed.maxArmor)
        // Money tampilan ikut sinkron (dibaca mentah dari Block 15).
        val shown = (rebuilt[doc.block15Offset + 0x10].toInt() and 0xFF) or
            ((rebuilt[doc.block15Offset + 0x11].toInt() and 0xFF) shl 8) or
            ((rebuilt[doc.block15Offset + 0x12].toInt() and 0xFF) shl 16) or
            ((rebuilt[doc.block15Offset + 0x13].toInt() and 0xFF) shl 24)
        assertEquals(777, shown)
    }

    @Test
    fun parseRejectsCorruptedFile() {
        val bytes = sampleBytes()
        val broken = bytes.copyOf()
        broken[100] = (broken[100] + 1).toByte() // checksum rusak
        assertNull(GtaSaSave.parse(broken))
        assertFalse(GtaSaSave.isGtaSaFile(broken))
        assertNull(GtaSaSave.parse("bukan save".toByteArray(Charsets.US_ASCII)))
    }

    @Test
    fun buildRejectsInvalidFlags() {
        val doc = GtaSaSave.parse(sampleBytes())!!
        try {
            GtaSaSave.build(doc, 1, 2, 0, 0, 100)
            fail("flag 2 harus ditolak")
        } catch (e: IllegalArgumentException) {
            // diharapkan
        }
        try {
            GtaSaSave.build(doc, 1, 0, 0, 0, 300)
            fail("maxArmor 300 harus ditolak")
        } catch (e: IllegalArgumentException) {
            // diharapkan
        }
    }

    @Test
    fun saveFileIntegrationEditMoney() {
        val doc = GtaSaSave.parse(sampleBytes())!!
        val file = SaveFile.parseGtaSa("GTASAsf2.b", doc)
        assertTrue(file.isGtaSa)
        assertTrue(file.isJsonObject)
        assertEquals("gtasa:.b", file.keyName)
        assertEquals(7, file.entries.size)
        // Info read-only; field Block 15 bisa diedit.
        assertTrue(file.entries.first { it.key == "gtaSaveName" }.readOnly)
        assertFalse(file.entries.first { it.key == "gtaMoney" }.readOnly)
        // Simulasi DetailActivity.applyEdit pada gtaMoney.
        val money = file.entries.first { it.key == "gtaMoney" }
        money.rawValue = "555"
        money.editedText = "555"
        val plain = file.toPlainBytes()
        val reparsed = GtaSaSave.parse(plain)
        assertNotNull(reparsed)
        assertEquals(555, reparsed!!.money)
        // Label lengkap untuk semua kunci GTA.
        for (e in file.entries) {
            assertNotNull("label hilang: ${e.key}", KeyLabels.labelFor(e.key))
        }
        assertEquals("Uang GTA SA", KeyLabels.labelFor("gtaMoney"))
    }
}
