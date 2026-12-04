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
 * Hybrid Animals (SingleFile/Packet biner) v1.13.0 — format
 * terverifikasi pada game v200661
 * (SingleFile.LoadFromBytes/ToByteArray + Packet). Sampel
 * sintetis dibangun byte-per-byte mengikuti format Packet:
 * versi 3, jumlah segmen int16le, per segmen nama string
 * (u16le panjang byte + UTF-16LE), penanda 1, lalu tiga
 * kelompok entri (short/string/long) yang masing-masing
 * didahului jumlah int32le.
 */
class HybridAnimalsSaveTest {

    private class W {
        private val out = ByteArrayOutputStream()
        fun byte(v: Int) = out.write(v and 0xFF)
        fun short(v: Int) {
            out.write(v and 0xFF); out.write((v shr 8) and 0xFF)
        }
        fun long(v: Int) {
            for (i in 0..3) out.write((v shr (8 * i)) and 0xFF)
        }
        fun str(s: String) {
            val raw = s.toByteArray(Charset.forName("UTF-16LE"))
            out.write(raw.size and 0xFF); out.write((raw.size shr 8) and 0xFF)
            out.write(raw)
        }
        fun done(): ByteArray = out.toByteArray()
    }

    private fun sampleBytes(): ByteArray {
        val w = W()
        w.byte(3) // versi
        w.short(2) // dua segmen
        // Segmen 1: default
        w.str("default")
        w.byte(1)
        w.long(2) // shorts
        w.str("hp"); w.short(100)
        w.str("lvl"); w.short(-7)
        w.long(1) // strings
        w.str("player_name"); w.str("Hozin")
        w.long(2) // longs
        w.str("coins"); w.long(123456)
        w.str("xp"); w.long(-42)
        // Segmen 2: chunk_1_2
        w.str("chunk_1_2")
        w.byte(1)
        w.long(0)
        w.long(1)
        w.str("blob"); w.str("")
        w.long(1)
        w.str("blocks"); w.long(999999)
        w.str("") // footer validator (pada save asli selalu kosong)
        return w.done()
    }

    @Test
    fun parseExtractsVerifiedFields() {
        val bytes = sampleBytes()
        assertTrue(HybridAnimalsSave.isHybridFile(bytes))
        val doc = HybridAnimalsSave.parse(bytes)
        assertNotNull(doc)
        assertEquals(2, doc!!.segments.size)
        val s0 = doc.segments[0]
        assertEquals("default", s0.name)
        assertEquals(1, s0.marker)
        assertEquals(listOf("hp" to 100, "lvl" to -7), s0.shorts)
        assertEquals(listOf("player_name" to "Hozin"), s0.strings)
        assertEquals(listOf("coins" to 123456, "xp" to -42), s0.longs)
        val s1 = doc.segments[1]
        assertEquals("chunk_1_2", s1.name)
        assertEquals(listOf("blob" to ""), s1.strings)
        assertEquals(listOf("blocks" to 999999), s1.longs)
        // 5 entri segmen 1 + 2 entri segmen 2 = 7 (tes lama
        // menulis 8 — keliru; tidak pernah terdeteksi karena
        // CI hanya menjalankan assembleRelease).
        assertEquals(7, doc.entryCount)
        assertEquals("", doc.footer)
    }

    @Test
    fun uneditedBuildIsByteIdentical() {
        val bytes = sampleBytes()
        val doc = HybridAnimalsSave.parse(bytes)!!
        val values = ArrayList<String>()
        for (seg in doc.segments) {
            for ((_, v) in seg.shorts) values.add(v.toString())
            for ((_, v) in seg.strings) values.add(v)
            for ((_, v) in seg.longs) values.add(v.toString())
        }
        val rebuilt = HybridAnimalsSave.build(doc, values)
        assertTrue(bytes.contentEquals(rebuilt))
    }

    @Test
    fun buildAppliesEdits() {
        val doc = HybridAnimalsSave.parse(sampleBytes())!!
        val values = ArrayList<String>()
        for (seg in doc.segments) {
            for ((_, v) in seg.shorts) values.add(v.toString())
            for ((_, v) in seg.strings) values.add(v)
            for ((_, v) in seg.longs) values.add(v.toString())
        }
        // Urutan traversal: hp, lvl, player_name, coins, xp, blob, blocks.
        values[0] = "32767" // hp (short maksimum)
        values[3] = "999999999" // coins
        values[2] = "Kas" // player_name
        val rebuilt = HybridAnimalsSave.build(doc, values)
        val reparsed = HybridAnimalsSave.parse(rebuilt)
        assertNotNull(reparsed)
        assertEquals(32767, reparsed!!.segments[0].shorts[0].second)
        assertEquals("Kas", reparsed.segments[0].strings[0].second)
        assertEquals(999999999, reparsed.segments[0].longs[0].second)
        assertEquals(-42, reparsed.segments[0].longs[1].second)
        assertEquals(999999, reparsed.segments[1].longs[0].second)
    }

    @Test
    fun parseRejectsCorruptedFiles() {
        val bytes = sampleBytes()
        // Versi salah.
        val wrongVersion = bytes.copyOf(); wrongVersion[0] = 2
        assertNull(HybridAnimalsSave.parse(wrongVersion))
        // Terpotong.
        assertNull(HybridAnimalsSave.parse(bytes.copyOf(bytes.size - 3)))
        // Sisa byte di ujung.
        assertNull(HybridAnimalsSave.parse(bytes + byteArrayOf(0)))
        // Bukan save sama sekali.
        assertNull(HybridAnimalsSave.parse("bukan save".toByteArray(Charsets.US_ASCII)))
        assertFalse(HybridAnimalsSave.isHybridFile(wrongVersion))
    }

    @Test
    fun buildRejectsOutOfRangeShort() {
        val doc = HybridAnimalsSave.parse(sampleBytes())!!
        val values = ArrayList<String>()
        for (seg in doc.segments) {
            for ((_, v) in seg.shorts) values.add(v.toString())
            for ((_, v) in seg.strings) values.add(v)
            for ((_, v) in seg.longs) values.add(v.toString())
        }
        values[0] = "40000" // di luar int16
        try {
            HybridAnimalsSave.build(doc, values)
            fail("short 40000 harus ditolak")
        } catch (e: IllegalStateException) {
            // diharapkan
        }
        values[0] = "abc"
        try {
            HybridAnimalsSave.build(doc, values)
            fail("short 'abc' harus ditolak")
        } catch (e: IllegalStateException) {
            // diharapkan
        }
    }

    @Test
    fun catalogCountsMatchGameData() {
        // Katalog dari TextAsset game.
        assertEquals(57, HybridAnimalsSave.SPECIES_DEFAULT.size)
        assertEquals(70, HybridAnimalsSave.SPECIES_PREMIUM.size)
        assertEquals(127, HybridAnimalsSave.ALL_SPECIES.size)
        assertEquals(33, HybridAnimalsSave.PERK_IDS.size)
        assertEquals(13, HybridAnimalsSave.HOUSES.size)
        assertEquals(12, HybridAnimalsSave.STRUCTURES.size)
        assertEquals(listOf("A", "B"), HybridAnimalsSave.PERK_SLOTS)
    }

    @Test
    fun lockedKeysAreRecognized() {
        assertTrue(HybridAnimalsSave.isIteratorKey("bandit_camp_id_iterator"))
        assertTrue(HybridAnimalsSave.isIteratorKey("unique_id_iterator_new"))
        assertTrue(HybridAnimalsSave.isIteratorKey("n_recycled_unique_ids"))
        assertTrue(HybridAnimalsSave.isIteratorKey("recycled_unique_id_12"))
        assertTrue(HybridAnimalsSave.isLockedKey("PLAYER_ALIVE"))
        assertFalse(HybridAnimalsSave.isLockedKey("new_playerLevel"))
        assertFalse(HybridAnimalsSave.isLockedKey("GEMS"))
    }

    @Test
    fun opsRejectLockedKeys() {
        val doc = HybridAnimalsSave.parse(sampleBytes())!!
        try {
            HybridAnimalsSave.applyOps(
                doc,
                listOf(HybridAnimalsSave.Op.SetLong("default", "unique_id_iterator_new", 9)),
            )
            fail("op ke kunci iterator harus ditolak")
        } catch (e: IllegalStateException) {
            // diharapkan
        }
        try {
            HybridAnimalsSave.applyOps(
                doc,
                listOf(HybridAnimalsSave.Op.SetShort("default", "PLAYER_ALIVE", 0)),
            )
            fail("op ke PLAYER_ALIVE harus ditolak")
        } catch (e: IllegalStateException) {
            // diharapkan
        }
    }

    @Test
    fun buildRejectsEditedLockedValue() {
        // Dokumen berisi kunci iterator dibangun langsung
        // lewat konstruktor (op memang MENOLAK menyentuh
        // kunci terkunci, jadi fixture tidak bisa lewat op).
        val withIter = HybridAnimalsSave.Doc(
            listOf(
                HybridAnimalsSave.Segment(
                    "default", 1,
                    listOf("PLAYER_ALIVE" to 1),
                    emptyList(),
                    listOf("unique_id_iterator_new" to 3),
                ),
            ),
        )
        val values = arrayListOf("1", "3")
        // Tanpa perubahan: build lolos dan byte stabil.
        val clean = HybridAnimalsSave.build(withIter, values)
        assertTrue(clean.contentEquals(HybridAnimalsSave.serialize(withIter)))
        // Ubah nilai iterator di daftar nilai editor -> build menolak.
        values[1] = "4"
        try {
            HybridAnimalsSave.build(withIter, values)
            fail("build dengan iterator berubah harus ditolak")
        } catch (e: IllegalStateException) {
            // diharapkan
        }
    }

    @Test
    fun addCompanionRoundTrips() {
        var doc = HybridAnimalsSave.Doc(emptyList())
        doc = HybridAnimalsSave.applyOps(
            doc,
            listOf(
                HybridAnimalsSave.Op.AddCompanion("yeti", "human", "Buddy", 1),
                HybridAnimalsSave.Op.AddCompanion("dragon", "panda", "Naga", 5),
            ),
        )
        assertEquals(2, HybridAnimalsSave.companionCount(doc))
        val bytes = HybridAnimalsSave.serialize(doc)
        val back = HybridAnimalsSave.parse(bytes)
        assertNotNull(back)
        val seg = HybridAnimalsSave.segmentOrNull(back!!, "default")!!
        val item = HybridAnimalsSave.decodeItem(seg, "companion_1")!!
        assertEquals("Companion", item.strings["item_id"])
        assertEquals("dragon", item.strings["creature_A"])
        assertEquals(5, item.longs["level"])
        // Serialisasi ulang dokumen terparse = byte-identik.
        assertTrue(bytes.contentEquals(HybridAnimalsSave.serialize(back)))
    }

    @Test
    fun gemsOpRespectsInt16() {
        val doc = HybridAnimalsSave.Doc(emptyList())
        val withGems = HybridAnimalsSave.applyOps(
            doc,
            listOf(HybridAnimalsSave.Op.SetShort("default", "GEMS", 32767)),
        )
        assertEquals(
            32767,
            HybridAnimalsSave.getShort(withGems, "default", "GEMS"),
        )
        try {
            HybridAnimalsSave.applyOps(
                doc,
                listOf(HybridAnimalsSave.Op.SetShort("default", "GEMS", 40000)),
            )
            fail("GEMS 40000 harus ditolak (int16)")
        } catch (e: IllegalStateException) {
            // diharapkan
        }
    }

    @Test
    fun saveFileIntegrationEditLong() {
        val doc = HybridAnimalsSave.parse(sampleBytes())!!
        val file = SaveFile.parseHybrid("general", doc)
        assertTrue(file.isHybridAnimals)
        assertTrue(file.isJsonObject)
        assertEquals("hybridanimals:slotfile", file.keyName)
        assertEquals(7, file.entries.size)
        assertEquals("hybrid/default/coins", file.entries[3].key)
        assertEquals("123456", file.entries[3].rawValue)
        // Simulasi DetailActivity.applyEdit pada coins.
        val coins = file.entries.first { it.key == "hybrid/default/coins" }
        coins.rawValue = "777"
        coins.editedText = "777"
        val plain = file.toPlainBytes()
        val reparsed = HybridAnimalsSave.parse(plain)
        assertNotNull(reparsed)
        assertEquals(777, reparsed!!.segments[0].longs[0].second)
        // Tanpa edit: byte-identik dengan sampel.
        val clean = SaveFile.parseHybrid("general", HybridAnimalsSave.parse(sampleBytes())!!)
        assertTrue(sampleBytes().contentEquals(clean.toPlainBytes()))
    }
}
