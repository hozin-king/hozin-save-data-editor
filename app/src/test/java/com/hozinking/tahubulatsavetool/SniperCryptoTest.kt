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

/**
 * Verifikasi crypto save Sniper 3D (.bin FSD1, v1.6.0).
 *
 * Fixture dibaca dari properti sistem `sniper.fixtures` (default
 * folder fixture hasil decrypt). Guid user asli HANYA lewat env var
 * SNIPER_TEST_GUID (atau properti `sniper.test.guid`) — TIDAK PERNAH
 * di-hardcode di repo. Bila fixture/Guid tidak ada (mis. di CI),
 * test di-skip, bukan gagal — pola sama seperti CitampiCryptoTest.
 */
class SniperCryptoTest {

    private val fixturesDir: File
        get() = File(System.getProperty("sniper.fixtures") ?: "/home/hatch/workspace/rea-sniper3d")

    /** Guid user asli — hanya dari env/properti saat verifikasi lokal. */
    private val testGuid: String?
        get() = System.getenv("SNIPER_TEST_GUID") ?: System.getProperty("sniper.test.guid")

    private fun realFile(): File = File(fixturesDir, "savegame_0_r4cg.bin")

    @Test
    fun decryptRealFileMatchesReference() {
        val guid = testGuid
        assumeTrue("Guid uji tidak ada (set SNIPER_TEST_GUID)", guid != null)
        val f = realFile()
        assumeTrue("fixture tidak ada: $f", f.exists())
        val dec = SniperCrypto.decrypt(f.readBytes(), guid!!)
        assertNotNull("decrypt gagal — Guid salah?", dec)
        // version byte file = 1 (RC4); Version dokumen = 0 (dua hal berbeda).
        assertEquals("version byte file harus 1 (RC4)", 1, dec!!.version)
        val doc = JSONObject(String(dec.doc, Charsets.UTF_8))
        assertEquals("Version harus 0", 0, doc.getInt("Version"))
        val root = doc.getJSONObject("root")
        assertEquals("jumlah entri root", 39, root.length())
        // Nilai yang dicek user dari hasil decrypt Python.
        val profile = root.getJSONObject("UserProfile").getJSONObject("value")
        assertEquals(
            "XPLevel tidak cocok",
            2.0, profile.getJSONObject("XPLevel").getDouble("value"), 0.0,
        )
        assertEquals(
            "SelectedWeapon tidak cocok",
            "117db25f", profile.getJSONObject("SelectedWeapon").getString("value"),
        )
        val mission = root.getJSONObject("DailyMission").getJSONObject("value")
        assertEquals(
            "CurrentDay tidak cocok",
            0.0, mission.getJSONObject("CurrentDay").getDouble("value"), 0.0,
        )
        // Bandingkan struktur dengan referensi Python (bukan teks mentah —
        // format indent berbeda, isinya yang harus sama).
        val refFile = File(fixturesDir, "savegame_decrypted.json")
        assumeTrue("referensi tidak ada: $refFile", refFile.exists())
        val ref = JSONObject(refFile.readText())
        val refRoot = ref.getJSONObject("root")
        assertEquals("key root != referensi", refRoot.keys().asSequence().toSet(), root.keys().asSequence().toSet())
        assertEquals("Version != referensi", ref.getInt("Version"), doc.getInt("Version"))
    }

    @Test
    fun encryptUneditedByteIdentical() {
        val guid = testGuid
        assumeTrue("Guid uji tidak ada (set SNIPER_TEST_GUID)", guid != null)
        val f = realFile()
        assumeTrue("fixture tidak ada: $f", f.exists())
        val original = f.readBytes()
        val dec = SniperCrypto.decrypt(original, guid!!)
        assertNotNull(dec)
        // Encrypt ulang dokumen tak-diedit harus byte-identik dengan file asli.
        val reEncrypted = SniperCrypto.encrypt(dec!!.doc, dec.guid, dec.version)
        assertNotNull(reEncrypted)
        assertArrayEquals("encrypt ulang tidak byte-identik", original, reEncrypted)
    }

    @Test
    fun wrongGuidFailsCrc() {
        val guid = testGuid
        assumeTrue("Guid uji tidak ada (set SNIPER_TEST_GUID)", guid != null)
        val f = realFile()
        assumeTrue("fixture tidak ada: $f", f.exists())
        val original = f.readBytes()
        // Guid valid tapi bukan milik file ini -> CRC gagal -> null (bukan crash).
        assertNull(
            "Guid salah harus gagal",
            SniperCrypto.decrypt(original, "00112233-4455-6677-8899-aabbccddeeff"),
        )
        // Guid format salah -> null.
        assertNull(SniperCrypto.decrypt(original, "bukan-guid"))
        assertNull(SniperCrypto.decrypt(original, ""))
    }

    @Test
    fun guidNormalization() {
        assertEquals(
            "dashed vs non-dashed harus sama",
            SniperCrypto.normalizeGuid("00112233-4455-6677-8899-aabbccddeeff"),
            SniperCrypto.normalizeGuid("00112233445566778899aabbccddeeff"),
        )
        assertEquals(
            "huruf besar harus jadi kecil",
            "00112233445566778899aabbccddeeff",
            SniperCrypto.normalizeGuid("00112233-4455-6677-8899-AABBCCDDEEFF"),
        )
        assertNull("31 hex harus ditolak", SniperCrypto.normalizeGuid("00112233445566778899aabbccddee"))
        assertNull("karakter non-hex harus ditolak", SniperCrypto.normalizeGuid("00112233-4455-6677-8899-aabbccddeefg"))
        assertNull("string kosong harus ditolak", SniperCrypto.normalizeGuid(""))
        // Dashed vs non-dashed menghasilkan decrypt yang sama.
        val guid = testGuid
        assumeTrue("Guid uji tidak ada (set SNIPER_TEST_GUID)", guid != null)
        val f = realFile()
        assumeTrue("fixture tidak ada: $f", f.exists())
        val original = f.readBytes()
        val dec1 = SniperCrypto.decrypt(original, guid!!)
        assertNotNull(dec1)
        val dashed = guid.replace(Regex("(.{8})(.{4})(.{4})(.{4})(.{12})"), "$1-$2-$3-$4-$5")
        val dec2 = SniperCrypto.decrypt(original, dashed)
        assertNotNull(dec2)
        assertArrayEquals("dokumen dashed != non-dashed", dec1!!.doc, dec2!!.doc)
    }

    @Test
    fun syntheticRoundTrip() {
        // Guid dummy + dokumen sintetis (tidak ada data user asli).
        val guid = "00112233-4455-6677-8899-aabbccddeeff"
        val doc = """{"Version":3,"root":{"Name":{"${'$'}type":"String","value":"Hozin"},"Level":{"${'$'}type":"Number","value":42.5},"Alive":{"${'$'}type":"Bool","value":true}}}"""
            .toByteArray(Charsets.UTF_8)
        val file = SniperCrypto.encrypt(doc, guid, 1)
        assertNotNull("encrypt sintetis gagal", file)
        assertEquals("magic harus FSD1", "FSD1", String(file!!.copyOfRange(0, 4), Charsets.UTF_8))
        assertEquals("version byte harus 1", 1, file[8].toInt() and 0xFF)
        val dec = SniperCrypto.decrypt(file, guid)
        assertNotNull("decrypt sintetis gagal", dec)
        assertEquals("dokumen round-trip berubah", String(doc, Charsets.UTF_8), String(dec!!.doc, Charsets.UTF_8))
        // Encrypt ulang hasil decrypt -> byte-identik.
        assertArrayEquals(
            "encrypt ulang sintetis tidak byte-identik",
            file, SniperCrypto.encrypt(dec.doc, dec.guid, dec.version),
        )
        // Version 0 (plaintext) juga round-trip.
        val plainFile = SniperCrypto.encrypt(doc, guid, 0)
        assertNotNull(plainFile)
        assertEquals("version byte harus 0", 0, plainFile!![8].toInt() and 0xFF)
        assertArrayEquals("dokumen version 0 berubah", doc, SniperCrypto.decrypt(plainFile, guid)!!.doc)
        // Version > 1 ditolak.
        assertNull(SniperCrypto.encrypt(doc, guid, 2))
        // Dokumen rusak ditolak.
        assertNull(SniperCrypto.encrypt("{\"Version\":0}".toByteArray(Charsets.UTF_8), guid, 1))
        assertNull(SniperCrypto.encrypt("bukan json".toByteArray(Charsets.UTF_8), guid, 1))
    }

    @Test
    fun detectionByMagic() {
        val f = realFile()
        assumeTrue("fixture tidak ada: $f", f.exists())
        assertTrue(SniperCrypto.isSniperFile(f.readBytes()))
        assertTrue(!SniperCrypto.isSniperFile(ByteArray(0)))
        assertTrue(!SniperCrypto.isSniperFile("FSD2xxxx".toByteArray(Charsets.UTF_8)))
        assertTrue(!SniperCrypto.isSniperFile("{\"Version\":0}".toByteArray(Charsets.UTF_8)))
    }
}
