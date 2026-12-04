package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * SimCity BuildIt (0.pb): gzip + protobuf multi-dokumen.
 * Fixture dibangun di kode meniru struktur save asli
 * (terverifikasi 1 Des 2026): header 8 byte + varint ID
 * pemain + dokumen berbingkai [tipe][panjang][pesan] +
 * trailer 20 byte di dalam payload + trailer 20 byte di
 * luar member gzip. Dompet (dokumen tipe 12): f3 Simoleons
 * 28.439, f4 SimCash 20 — persis tangkapan layar user.
 */
class SimCitySaveTest {

    private fun encVarint(v: Long): ByteArray {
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
        out.write(encVarint((num.toLong() shl 3) or 0))
        out.write(encVarint(v))
        return out.toByteArray()
    }

    private fun fieldBytes(num: Int, data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(encVarint((num.toLong() shl 3) or 2))
        out.write(encVarint(data.size.toLong()))
        out.write(data)
        return out.toByteArray()
    }

    private fun gzip(data: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream()
        GZIPOutputStream(baos).use { it.write(data) }
        return baos.toByteArray()
    }

    private fun gunzip(data: ByteArray): ByteArray =
        GZIPInputStream(data.inputStream()).use { it.readBytes() }

    /** Satu entri inventaris (pesan {f1 hash, f2 jumlah}). */
    private fun invEntry(hash: Long, count: Long): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(fieldVarint(1, hash))
        out.write(fieldVarint(2, count))
        return out.toByteArray()
    }

    /** Pesan dompet (tipe 12): kepala dompet + quest + inventaris (metal 4, nails 0 — seperti save asli 09:39). */
    private fun walletMsg(): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(fieldVarint(1, 1))
        out.write(fieldBytes(2, "0x777fff777".toByteArray(Charsets.US_ASCII)))
        out.write(fieldVarint(3, 28439))
        out.write(fieldVarint(4, 20))
        out.write(fieldVarint(5, 0))
        out.write(fieldBytes(6, byteArrayOf(0x0A, 0x01, 0x00)))
        out.write(fieldBytes(11, invEntry(267176888, 4)))
        out.write(fieldBytes(11, invEntry(268207452, 0)))
        return out.toByteArray()
    }

    /** Pesan Player + City (tipe 13) sesuai save asli. */
    private fun cityMsg(): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(fieldVarint(1, 1))
        out.write(fieldVarint(3, 250))
        out.write(fieldVarint(4, 4))
        out.write(fieldBytes(11, "Hozin King".toByteArray(Charsets.UTF_8)))
        out.write(fieldVarint(12, 98))
        out.write(fieldVarint(13, 1256))
        out.write(fieldVarint(14, 1425))
        return out.toByteArray()
    }

    /** Pesan LiveOps (tipe 15) dengan satu grup proto2 (menguji skip grup). */
    private fun liveOpsMsg(): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(fieldVarint(1, 7))
        out.write(encVarint((2L shl 3) or 3)) // awal grup field 2
        out.write(fieldVarint(1, 1))
        out.write(encVarint((2L shl 3) or 4)) // akhir grup field 2
        return out.toByteArray()
    }

    private fun samplePayload(): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)) // header opak
        out.write(encVarint(2828735490L)) // ID pemain user
        for ((type, msg) in listOf(12 to walletMsg(), 13 to cityMsg(), 15 to liveOpsMsg())) {
            out.write(type)
            out.write(encVarint(msg.size.toLong()))
            out.write(msg)
        }
        out.write(ByteArray(20) { 0xAB.toByte() }) // trailer dalam payload
        return out.toByteArray()
    }

    private fun sampleFile(): ByteArray {
        val gz = gzip(samplePayload())
        val out = ByteArrayOutputStream()
        out.write(gz)
        out.write(ByteArray(20) { 0xCD.toByte() }) // trailer luar member
        return out.toByteArray()
    }

    @Test
    fun parseReadsWalletAndCity() {
        val doc = SimCitySave.parse(sampleFile())
        assertNotNull(doc)
        doc!!
        assertEquals(2828735490L, doc.playerId)
        assertEquals(28439L, doc.simoleons)
        assertEquals(20L, doc.simCash)
        assertEquals(0L, doc.goldenKeys)
        assertEquals("Hozin King", doc.playerName)
        assertEquals(250L, doc.xp)
        assertEquals(4L, doc.level)
        assertEquals(98L, doc.happiness)
        assertEquals(1256L, doc.population)
        assertEquals(1425L, doc.capacity)
        assertTrue(SimCitySave.isSimCityFile(sampleFile()))
    }

    @Test
    fun buildWithoutEditsKeepsPayloadIdentical() {
        val doc = SimCitySave.parse(sampleFile())!!
        val built = SimCitySave.build(doc, 28439, 20, 0, "Hozin King", 250, 4, 98, 1256, 1425, doc.inventory)
        // Payload hasil rakit byte-identik; trailer luar dipertahankan.
        assertTrue(gunzip(built).contentEquals(samplePayload()))
        assertTrue(built.copyOfRange(built.size - 20, built.size)
            .contentEquals(ByteArray(20) { 0xCD.toByte() }))
        // Dan file hasil tetap ter-parse ke nilai yang sama.
        val again = SimCitySave.parse(built)
        assertNotNull(again)
        assertEquals(28439L, again!!.simoleons)
    }

    @Test
    fun buildAppliesWalletEditsOnly() {
        val doc = SimCitySave.parse(sampleFile())!!
        val built = SimCitySave.build(doc, 999999999, 777, 5, "Hozin King", 250, 4, 98, 1256, 1425, doc.inventory)
        val again = SimCitySave.parse(built)!!
        assertEquals(999999999L, again.simoleons)
        assertEquals(777L, again.simCash)
        assertEquals(5L, again.goldenKeys)
        // Info kota tidak berubah; dokumen lain byte-identik.
        assertEquals("Hozin King", again.playerName)
        assertEquals(1256L, again.population)
        assertEquals(doc.docs[1].second.size, again.docs[1].second.size)
        assertTrue(doc.docs[1].second.contentEquals(again.docs[1].second))
        assertTrue(doc.docs[2].second.contentEquals(again.docs[2].second))
        // Selisih panjang payload = selisih panjang varint dompet
        // (3->5 byte, 1->2 byte, 1->1 byte) = +3.
        assertEquals(samplePayload().size + 3, gunzip(built).size)
    }

    @Test
    fun buildAppliesCityEdits() {
        // v1.15.1: semua entri bisa diedit, termasuk info kota.
        val doc = SimCitySave.parse(sampleFile())!!
        val built = SimCitySave.build(doc, 28439, 20, 0, "Kas", 999, 9, 100, 5000, 6000, doc.inventory)
        val again = SimCitySave.parse(built)!!
        assertEquals("Kas", again.playerName)
        assertEquals(999L, again.xp)
        assertEquals(9L, again.level)
        assertEquals(100L, again.happiness)
        assertEquals(5000L, again.population)
        assertEquals(6000L, again.capacity)
        // Dompet + dokumen LiveOps tidak berubah.
        assertEquals(28439L, again.simoleons)
        assertEquals(20L, again.simCash)
        assertTrue(doc.docs[2].second.contentEquals(again.docs[2].second))
    }

    @Test
    fun parseInventoryAndDjb2() {
        val doc = SimCitySave.parse(sampleFile())!!
        assertEquals(
            listOf(267176888L to 4L, 268207452L to 0L),
            doc.inventory,
        )
        // Skema hash terbukti dari save asli (huruf besar diabaikan).
        assertEquals(267176888L, SimCitySave.djb2("metal"))
        assertEquals(268207452L, SimCitySave.djb2("Nails"))
        assertEquals(2090874750L, SimCitySave.djb2("wood"))
        assertEquals("Metal", SimCitySave.knownId(267176888L))
        // Hash misterius storage user — teridentifikasi audit v1.17.0.
        assertEquals(
            "U57_5_Saltwater_Treatment_Plant_L1",
            SimCitySave.knownId(2616189533L),
        )
    }

    @Test
    fun buildChangesInventory() {
        val doc = SimCitySave.parse(sampleFile())!!
        // Metal 4 -> 10, nails dibuang, wood baru masuk.
        val newInv = listOf(267176888L to 10L, 2090874750L to 3L)
        val built = SimCitySave.build(
            doc, 28439, 20, 0, "Hozin King", 250, 4, 98, 1256, 1425, newInv,
        )
        val again = SimCitySave.parse(built)!!
        assertEquals(newInv, again.inventory)
        assertEquals(28439L, again.simoleons)
        assertEquals("Hozin King", again.playerName)
    }

    @Test
    fun rejectsNonSimCityData() {
        assertNull(SimCitySave.parse(ByteArray(128) { (it * 7).toByte() }))
        assertNull(SimCitySave.parse(gzip("bukan protobuf".toByteArray(Charsets.UTF_8))))
        // Gzip valid berisi protobuf bersih tapi BUKAN bingkai
        // multi-dokumen 0.pb (mis. file cache.pb lain) — ditolak.
        val bareMsg = fieldVarint(1, 2828735490L)
        assertNull(SimCitySave.parse(gzip(bareMsg)))
        assertFalse(SimCitySave.isSimCityFile(ByteArray(64)))
    }

    @Test
    fun saveFileRoundTripWithEdit() {
        val doc = SimCitySave.parse(sampleFile())!!
        val file = SaveFile.parseSimCity("0.pb", doc)
        // 9 entri dompet/kota + 2 entri inventaris fixture.
        assertEquals(11, file.entries.size)
        val money = file.entries.first { it.key == "scSimoleons" }
        assertEquals("28439", money.rawValue)
        assertFalse(money.readOnly)
        // v1.15.1: info kota pun tidak dikunci lagi.
        assertFalse(file.entries.first { it.key == "scPopulation" }.readOnly)
        assertFalse(file.entries.first { it.key == "scHappiness" }.readOnly)
        val metal = file.entries.first { it.key == "scItem/Metal" }
        assertEquals("4", metal.rawValue)
        money.editedText = "30000"
        file.entries.first { it.key == "scPopulation" }.editedText = "2000"
        metal.editedText = "7"
        val rebuilt = file.toPlainBytes()
        val again = SimCitySave.parse(rebuilt)!!
        assertEquals(30000L, again.simoleons)
        assertEquals(20L, again.simCash)
        assertEquals(2000L, again.population)
        assertEquals(
            listOf(267176888L to 7L, 268207452L to 0L),
            again.inventory,
        )
    }

    @Test
    fun addItemViaCatalog() {
        val doc = SimCitySave.parse(sampleFile())!!
        val file = SaveFile.parseSimCity("0.pb", doc)
        // Item yang sudah ada: jumlah efektif +1 lewat editedText.
        val bumped = SimCityItems.addItem(file, "Metal")!!
        assertEquals("5", bumped.entries.first { it.key == "scItem/Metal" }.editedText)
        // Item baru: entri tambahan di file baru (dari file bersih).
        val file2 = SaveFile.parseSimCity("0.pb", SimCitySave.parse(sampleFile())!!)
        val added = SimCityItems.addItem(file2, "Wood")!!
        val wood = added.entries.first { it.key == "scItem/Wood" }
        assertEquals("1", wood.editedText)
        val rebuilt = added.toPlainBytes()
        val again = SimCitySave.parse(rebuilt)!!
        assertEquals(
            listOf(267176888L to 4L, 268207452L to 0L, 2090874750L to 1L),
            again.inventory,
        )
        // Di luar katalog / bukan file SimCity: ditolak.
        assertEquals(null, SimCityItems.addItem(file, "item_ngawur"))
    }
}
