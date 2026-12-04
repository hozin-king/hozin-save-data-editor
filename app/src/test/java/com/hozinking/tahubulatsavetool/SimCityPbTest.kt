package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tes SimCityPb (editor protobuf generik.pb selain 0.pb) +
 * SimCityIds. Fixture: pesan bersarang dengan varint,
 * string, field berulang, dan satu blob biner — dibungkus
 * gzip + trailer 20 byte seperti file asli (64/65/67/71.pb).
 */
class SimCityPbTest {

    private fun varint(v: Long): ByteArray {
        var x = v
        val out = ByteArrayOutputStream()
        while (true) {
            val b = (x and 0x7F).toInt()
            x = x ushr 7
            if (x == 0L) {
                out.write(b)
                return out.toByteArray()
            }
            out.write(b or 0x80)
        }
    }

    private fun fieldVarint(num: Int, v: Long): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(varint((num.toLong() shl 3) or 0))
        out.write(varint(v))
        return out.toByteArray()
    }

    private fun fieldBytes(num: Int, data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(varint((num.toLong() shl 3) or 2))
        out.write(varint(data.size.toLong()))
        out.write(data)
        return out.toByteArray()
    }

    private fun samplePayload(): ByteArray {
        val inner1 = ByteArrayOutputStream()
        inner1.write(fieldBytes(1, "halo".toByteArray(Charsets.UTF_8)))
        inner1.write(fieldVarint(2, 7))
        val inner2 = ByteArrayOutputStream()
        inner2.write(fieldBytes(1, "dunia".toByteArray(Charsets.UTF_8)))
        val out = ByteArrayOutputStream()
        out.write(fieldVarint(1, 42))
        out.write(fieldBytes(2, inner1.toByteArray()))
        out.write(fieldBytes(2, inner2.toByteArray()))
        out.write(fieldBytes(3, byteArrayOf(0x08))) // blob: bukan teks, bukan pesan bersih
        return out.toByteArray()
    }

    private fun sampleFile(): ByteArray {
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(samplePayload()) }
        return baos.toByteArray() + ByteArray(20) { 0x55 }
    }

    @Test
    fun parseLeaves() {
        val doc = SimCityPb.parse(sampleFile())!!
        val byPath = doc.leaves.associateBy { it.path }
        assertEquals(5, doc.leaves.size)
        assertEquals("42", byPath["f1[0]"]!!.text)
        assertEquals(SimCityPb.KIND_VARINT, byPath["f1[0]"]!!.kind)
        assertEquals("halo", byPath["f2[0].f1[0]"]!!.text)
        assertEquals(SimCityPb.KIND_STRING, byPath["f2[0].f1[0]"]!!.kind)
        assertEquals("7", byPath["f2[0].f2[0]"]!!.text)
        assertEquals("dunia", byPath["f2[1].f1[0]"]!!.text)
        assertEquals(SimCityPb.KIND_BLOB, byPath["f3[0]"]!!.kind)
    }

    @Test
    fun buildWithoutEditsKeepsPayload() {
        val doc = SimCityPb.parse(sampleFile())!!
        val rebuilt = SimCityPb.build(doc, emptyMap())
        val again = SimCityPb.parse(rebuilt)!!
        assertTrue(doc.payload.contentEquals(again.payload))
        assertTrue(doc.trailer.contentEquals(again.trailer))
    }

    @Test
    fun buildAppliesEdits() {
        val doc = SimCityPb.parse(sampleFile())!!
        val rebuilt = SimCityPb.build(
            doc,
            mapOf("f1[0]" to "100", "f2[0].f1[0]" to "hai"),
        )
        val again = SimCityPb.parse(rebuilt)!!
        val byPath = again.leaves.associateBy { it.path }
        assertEquals("100", byPath["f1[0]"]!!.text)
        assertEquals("hai", byPath["f2[0].f1[0]"]!!.text)
        assertEquals("dunia", byPath["f2[1].f1[0]"]!!.text)
    }

    @Test
    fun saveFileRoundTrip() {
        val doc = SimCityPb.parse(sampleFile())!!
        val file = SaveFile.parseSimCityPb("67.pb", doc)
        assertEquals(5, file.entries.size)
        assertTrue(file.entries.first { it.key == "pb/f3[0]" }.readOnly)
        assertEquals("\"halo\"", file.entries.first { it.key == "pb/f2[0].f1[0]" }.rawValue)
        file.entries.first { it.key == "pb/f1[0]" }.editedText = "1000"
        file.entries.first { it.key == "pb/f2[0].f1[0]" }.editedText = "\"hai\""
        val again = SimCityPb.parse(file.toPlainBytes())!!
        val byPath = again.leaves.associateBy { it.path }
        assertEquals("1000", byPath["f1[0]"]!!.text)
        assertEquals("hai", byPath["f2[0].f1[0]"]!!.text)
    }

    @Test
    fun rejectsNonPbData() {
        assertNull(SimCityPb.parse("bukan gzip".toByteArray(Charsets.UTF_8)))
        assertFalse(SimCityPb.isPbFile(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun emptyPayloadFile() {
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(ByteArray(0)) }
        val doc = SimCityPb.parse(baos.toByteArray() + ByteArray(20) { 0x55 })
        assertNotNull(doc)
        assertEquals(0, doc!!.leaves.size)
    }

    @Test
    fun idsFileDetectionAndRoundTrip() {
        val sample = "2828735490,3070730267/2828735490-4370496708192650032"
        assertTrue(SimCityIds.isIdsFile(sample.toByteArray(Charsets.US_ASCII)))
        assertFalse(SimCityIds.isIdsFile("halo dunia".toByteArray(Charsets.US_ASCII)))
        val file = SaveFile.parseSimCityIds("ids", sample)
        assertEquals(sample, String(file.toPlainBytes(), Charsets.US_ASCII))
    }
}
