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
 * Verifikasi crypto save Servis Jaya (format teks SJE1, v1.9.0).
 *
 * Test sintetis berjalan di mana saja (termasuk CI — cipher AES
 * jalan di Rust host lewat NativeCrypto). Test file asli membaca
 * fixture dari properti `servisjaya.fixture` (default folder
 * analisis); bila file tidak ada, test di-skip, bukan gagal —
 * pola sama seperti SniperCryptoTest.
 */
class ServisJayaCryptoTest {

    private val fixtureFile: File
        get() = File(
            System.getProperty("servisjaya.fixture")
                ?: "/home/hatch/workspace/sje-analysis/save_0_58n3.json",
        )

    @Test
    fun decryptRealFileMatchesKnownValues() {
        val f = fixtureFile
        assumeTrue("fixture tidak ada: $f", f.exists())
        val bytes = f.readBytes()
        assertTrue(ServisJayaCrypto.isServisJayaFile(bytes))
        val dec = ServisJayaCrypto.decrypt(bytes)
        assertNotNull("decrypt gagal — HMAC/kunci salah?", dec)
        val json = JSONObject(String(dec!!.plain, Charsets.UTF_8))
        // Nilai dari save asli (terverifikasi dari DLL game).
        assertEquals(2, json.getInt("Version"))
        assertEquals(1, json.getInt("Day"))
        assertEquals(490000, json.getInt("Money"))
        assertEquals(1, json.getInt("Level"))
        assertEquals(11, json.getInt("Xp"))
        assertEquals(13.6488, json.getDouble("Reputation"), 0.0001)
        assertEquals(62, json.getInt("NextTicketNo"))
        assertEquals(1, json.getInt("TotalServed"))
        // Encrypt ulang plaintext yang sama -> decrypt lagi -> sama.
        val reEncrypted = ServisJayaCrypto.encrypt(dec.plain)
        assertNotNull(reEncrypted)
        val dec2 = ServisJayaCrypto.decrypt(reEncrypted!!)
        assertNotNull(dec2)
        assertArrayEquals(dec.plain, dec2!!.plain)
    }

    @Test
    fun syntheticRoundTrip() {
        val doc = """{"Version":2,"Day":3,"Money":123456,"Level":2,"Xp":40,"Reputation":20.5,"Minute":300.25,"Inventory":{},"ToolLevels":{},"Upgrades":{},"Tickets":{},"Pickups":{},"NextTicketNo":7,"NextCustomerId":3,"TotalIncome":5000,"TotalServed":2,"PlaySeconds":900,"Seed":42,"Rintisan":false,"Difficulty":1}"""
            .toByteArray(Charsets.UTF_8)
        val file = ServisJayaCrypto.encrypt(doc)
        assertNotNull("encrypt sintetis gagal", file)
        val text = String(file!!, Charsets.UTF_8)
        assertTrue("file harus berawalan SJE1:", text.startsWith("SJE1:"))
        val dec = ServisJayaCrypto.decrypt(file)
        assertNotNull("decrypt sintetis gagal", dec)
        assertArrayEquals("dokumen round-trip berubah", doc, dec!!.plain)
        assertTrue("verifySave harus lolos", ServisJayaCrypto.verifySave(file, doc))
        // IV acak per encrypt: dua encrypt dokumen yang sama menghasilkan
        // byte file berbeda, tapi decrypt-nya sama.
        val file2 = ServisJayaCrypto.encrypt(doc)
        assertNotNull(file2)
        assertTrue("IV acak — byte file tidak boleh sama", !file.contentEquals(file2!!))
        assertArrayEquals(doc, ServisJayaCrypto.decrypt(file2)!!.plain)
    }

    @Test
    fun tamperedFileRejected() {
        val doc = """{"Version":2,"Day":1,"Money":1}""".toByteArray(Charsets.UTF_8)
        val file = ServisJayaCrypto.encrypt(doc)
        assertNotNull(file)
        val text = String(file!!, Charsets.UTF_8)
        // Ubah satu karakter Base64 di tengah payload -> HMAC gagal -> null.
        val mid = text.length / 2
        val flipped = if (text[mid] == 'A') 'B' else 'A'
        val tampered = text.substring(0, mid) + flipped + text.substring(mid + 1)
        assertNull(
            "file yang diubah isinya harus ditolak (HMAC)",
            ServisJayaCrypto.decrypt(tampered.toByteArray(Charsets.UTF_8)),
        )
        // Awalan salah / bukan Base64 / terlalu pendek -> null (bukan crash).
        assertNull(ServisJayaCrypto.decrypt("SJE2:AAAA".toByteArray(Charsets.UTF_8)))
        assertNull(ServisJayaCrypto.decrypt("SJE1:!!!bukan-base64!!!".toByteArray(Charsets.UTF_8)))
        assertNull(ServisJayaCrypto.decrypt("SJE1:AAAA".toByteArray(Charsets.UTF_8)))
        assertNull(ServisJayaCrypto.decrypt(ByteArray(0)))
        assertNull(ServisJayaCrypto.decrypt("halo".toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun detectionByPrefix() {
        val doc = """{"Version":2}""".toByteArray(Charsets.UTF_8)
        val file = ServisJayaCrypto.encrypt(doc)
        assertNotNull(file)
        assertTrue(ServisJayaCrypto.isServisJayaFile(file!!))
        // Newline di akhir file (hasil copy/share) tetap terdeteksi + ter-decrypt.
        val withNewline = file + "\n".toByteArray(Charsets.UTF_8)
        assertTrue(ServisJayaCrypto.isServisJayaFile(withNewline))
        assertNotNull(ServisJayaCrypto.decrypt(withNewline))
        assertTrue(!ServisJayaCrypto.isServisJayaFile(ByteArray(0)))
        assertTrue(!ServisJayaCrypto.isServisJayaFile("FSD1xxxx".toByteArray(Charsets.UTF_8)))
        assertTrue(!ServisJayaCrypto.isServisJayaFile("{\"Version\":2}".toByteArray(Charsets.UTF_8)))
        assertTrue(!ServisJayaCrypto.isServisJayaFile("<map></map>".toByteArray(Charsets.UTF_8)))
    }
}
