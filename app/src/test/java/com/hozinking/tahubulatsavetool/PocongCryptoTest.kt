package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

/**
 * Verifikasi crypto + auto-deteksi Pocong Outbreak (v1.7.0).
 *
 * Fixture = file.owndata SINTETIS (bukan save asli pemain): plaintext
 * JSON 56 key — SET KEY diambil dari save asli (game 1.7.0.1,
 * lihat ), tapi SEMUA NILAI diganti sintetis
 * (angka 0, string "x", false/null/[]/{}) supaya tidak ada data
 * pribadi di repo. Di-encrypt dengan decryptor referensi Python
 * (pocong_save_decrypt.py, DES/ECB/PKCS5Padding, key `ufajdm2d3`) —
 * jadi test ini mengunci kompatibilitas Kotlin dengan referensi
 * tersebut byte-per-byte, TANPA menebak arti field apa pun.
 * Fixture ikut di-commit di src/test/resources/pocong/ supaya test
 * jalan di CI juga (bukan skip seperti fixture file asli user).
 *
 * Hash SHA-256 plaintext di bawah dihitung dari decrypt referensi
 * Python terhadap fixture yang sama. Save asli user (11.272 byte)
 * juga terverifikasi round-trip byte-identical — tapi file
 * aslinya TIDAK PERNAH masuk repo (data pribadi).
 */
class PocongCryptoTest {

    private fun fixture(name: String): ByteArray {
        val stream = javaClass.getResourceAsStream("/pocong/$name")
            ?: throw AssertionError("fixture tidak ada di resources: pocong/$name")
        return stream.use { it.readBytes() }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    /** SHA-256 plaintext fixture (922 byte, JSON compact 56 key). */
    private val plainHash = "d1aebc093a7fd084f6ab8cddb777407f348af5e4243312f2b3189ed8f4aa193f"

    /** Label "Yakin" dari (v2, analisis kode.so)
     * — hanya ini yang boleh berlabel: 18 dari v1.7.0 + 30 dari v1.7.1,
     * dengan 3 koreksi v1: `aifnefnis` = "Versi data save" (bukan versi
     * aplikasi), `aufheidkds` = "Timestamp regen energy berikutnya",
     * `fuhayfetsas` = "Waktu save (timestamp)"; koin = `yhuefadefe`,
     * diamond = `ukesfhidas` (dugaan v1 auhfenyefs/akfbnefes
     * terbantahkan kode). */
    private val expectedLabels = mapOf(
        "aifnefnis" to "Versi data save",
        "ldraunbgc" to "Bahasa",
        "uahfeyadse" to "Tanggal",
        "luhfnseifo" to "ID pemain",
        "aufheidkds" to "Timestamp regen energy berikutnya",
        "fuhayfetsas" to "Waktu save (timestamp)",
        "svteircski" to "Penanda save",
        "eusghsfss" to "Slot equipment terpasang",
        "aufesufsde" to "Senjata aktif/terpilih",
        "ueshfad" to "Daftar senjata dimiliki",
        "aifneyuadsag" to "Chest/bundle",
        "aufhysefasce" to "Rekor level (waktu/skor + bintang)",
        "aufhysefasce2" to "Rekor level (waktu/skor + bintang)",
        "dmnaiislosyi" to "Daftar misi + hadiah",
        "erojandfasrs" to "Progres level",
        "allfeufs" to "Slot (10 slot)",
        "auwfhaujiss" to "Item/achievement berkode",
        "zbpsatatlaezz" to "State boss/event",
        "yhuefadefe" to "Uang (koin)",
        "ukesfhidas" to "Diamond",
        "fakuefhsuf" to "Energy",
        "ajlfilefd" to "Nomor hari",
        "auhgenyfas" to "Pocong tajir tersedia",
        "whfaufefe" to "Nomor stage",
        "akfbnefes" to "Total waktu bermain (detik)",
        "auhfenyefs" to "Elapsed realtime saat save (ms)",
        "afbefhaife" to "Sisa waktu hadiah harian (detik)",
        "aufheysade" to "Sisa waktu stiker WA (detik)",
        "sghujisfe" to "Volume efek suara (SFX)",
        "uahfbeyasd" to "Volume musik latar (BGM)",
        "aufhafyeus2" to "Jumlah roulette tersedia",
        "sukghuss" to "Jumlah video tersedia",
        "aykgbefa" to "Rekor wave endless tertinggi",
        "aygfbefyaw" to "Jumlah kill endless",
        "akufnede" to "Delay mode Pojir (detik)",
        "akufhaeyfa" to "Perlu kasih beta",
        "hansufesoas" to "Perlu restart story",
        "uafyfeas" to "Sudah beli Tako",
        "aufhneuas" to "Tampilkan notifikasi",
        "bsatottrley" to "Sudah story BusterBot",
        "afyaekdues2" to "Flag BusterBot bug check",
        "sejfsejsd" to "Pernah sign-in Google",
        "iahfnyefgs" to "Hari terakhir klaim target",
        "lgaisftt" to "Hari terakhir klaim hadiah harian",
        "lvearssti" to "Versi terakhir klaim stiker WA",
        "nbltaspiba" to "Jumlah beli battle pass",
        "fhueasije" to "Daftar upgrade fortress dimiliki",
        "aijaefyss" to "Daftar upgrade fortress dipasang",
    )

    @Test
    fun decryptMatchesPythonReference() {
        for (name in listOf("save_data_beta.owndata", "save_data_rilis.owndata")) {
            // v1.50.0: keyForFile/decrypt(key) hilang — decrypt
            // berjalan di vault Rust menurut nama file.
            assertNotNull("key tidak ditemukan: $name", TahuCrypto.keyNameForFile(name))
            val plain = TahuCrypto.decryptForFile(name, fixture(name))
            assertNotNull("decrypt gagal: $name", plain)
            assertEquals("plaintext tidak sama dengan referensi Python: $name", plainHash, sha256(plain!!))
        }
    }

    @Test
    fun encryptDecryptRoundTripByteIdentical() {
        for (name in listOf("save_data_beta.owndata", "save_data_rilis.owndata")) {
            val cipher = fixture(name)
            val plain = TahuCrypto.decryptForFile(name, cipher)
            assertNotNull(plain)
            // Encrypt ulang plaintext harus menghasilkan cipher yang sama
            // persis (DES/ECB deterministik) — banding BYTE, bukan teks
            // JSON (pelajaran Sniper v1.6.0: format angka bisa beda
            // antar library padahal nilainya sama).
            val reEncrypted = TahuCrypto.encryptForFile(name, plain!!)
            assertNotNull(reEncrypted)
            assertArrayEquals("encrypt ulang tidak byte-identik: $name", cipher, reEncrypted)
            assertArrayEquals(plain, TahuCrypto.decryptForFile(name, reEncrypted!!))
        }
    }

    @Test
    fun saveFileParseRebuildByteIdentical() {
        for ((name, keyName) in listOf(
            "save_data_beta.owndata" to "pocong:beta",
            "save_data_rilis.owndata" to "pocong:rilis",
        )) {
            val cipher = fixture(name)
            val plain = TahuCrypto.decryptForFile(name, cipher)!!
            val save = SaveFile.parse(name, cipher, keyName)
            assertNotNull("parse gagal: $name", save)
            assertTrue(save!!.isJsonObject)
            assertTrue("harus ditandai file Pocong: $name", save.isPocong)
            assertEquals(56, save.entries.size)
            // Rakit ulang tanpa edit harus byte-identik dengan plaintext asli.
            assertArrayEquals("rebuild tidak byte-identik: $name", plain, save.toPlainBytes())
        }
    }

    @Test
    fun wrongKeyFails() {
        // Key Tahu Bulat terhadap file Pocong harus gagal — tiap game
        // key-nya sendiri; file.owndata yang salah key jangan sampai
        // terbuka sebagai sampah. Sejak v1.50.0 kunci dipilih vault
        // menurut NAMA file, jadi cipher Pocong yang di-parse
        // dengan nama file Tahu Bulat ter-decrypt memakai key
        // Tahu Bulat.
        val cipher = fixture("save_data_rilis.owndata")
        assertNull(
            "parse harus gagal dengan key Tahu Bulat",
            SaveFile.parse("walaidwjss2_0_cio0.owndata", cipher, "walaidwjss2.own"),
        )
    }

    @Test
    fun autoDetectionByFileName() {
        // Pocong: nama kanonis + varian huruf besar + sufiks export.
        assertEquals("pocong:beta", TahuCrypto.keyNameForFile("save_data_beta.owndata"))
        assertEquals("pocong:rilis", TahuCrypto.keyNameForFile("save_data_rilis.owndata"))
        assertEquals("pocong:rilis", TahuCrypto.keyNameForFile("SAVE_DATA_RILIS.OWNDATA"))
        assertEquals("pocong:beta", TahuCrypto.keyNameForFile("Save_Data_Beta.owndata"))
        assertEquals("pocong:rilis", TahuCrypto.keyNameForFile("save_data_rilis_1.owndata"))
        assertEquals("pocong:beta", TahuCrypto.keyNameForFile("save_data_beta_0_x.owndata"))
        assertNotNull(TahuCrypto.keyNameForFile("save_data_beta.owndata"))
        assertNotNull(TahuCrypto.keyNameForFile("save_data_rilis.owndata"))
        // Tahu Bulat tetap dikenali seperti sebelumnya. Nama.owndata
        // yang bukan Pocong jatuh ke key Tahu Bulat (perilaku lama:
        // semua.owndata = walaidwjss2.own).
        assertEquals("walaidwjss2.own", TahuCrypto.keyNameForFile("walaidwjss2_0_cio0.owndata"))
        assertEquals("walaidwjss2.own", TahuCrypto.keyNameForFile("apa saja.owndata"))
        assertEquals("walaidwjss2.own", TahuCrypto.keyNameForFile("save_data.owndata"))
        assertEquals("kgvrjevfw.own", TahuCrypto.keyNameForFile("kgvrjevfw.own"))
        // Nama tak dikenal -> tolak (fail-closed).
        assertNull(TahuCrypto.keyNameForFile("save_data_beta.txt"))
        assertNull(TahuCrypto.keyNameForFile("random.bin"))
        assertNull(TahuCrypto.keyNameForFile("random.bin"))
    }

    @Test
    fun pocongLabelsOnlyForMappedKeys() {
        // Hanya 48 key "Yakin" yang boleh berlabel. Key "Kemungkinan"
        // (auhfbasss, sunbktti) dan "Belum diketahui" (afnueafhis,
        // uabfeyafh2..6) TIDAK BOLEH punya label — arti yang belum pasti
        // tidak boleh tampil sebagai fakta.
        val save = SaveFile.parse(
            "save_data_rilis.owndata", fixture("save_data_rilis.owndata"), "pocong:rilis",
        )!!
        assertEquals(48, expectedLabels.size)
        for (entry in save.entries) {
            val expected = expectedLabels[entry.key]
            if (expected != null) {
                assertEquals("label salah untuk ${entry.key}", expected, KeyLabels.labelFor(entry.key))
            } else {
                assertNull("key ${entry.key} tidak boleh punya label", KeyLabels.labelFor(entry.key))
            }
        }
        // 8 key yang tersisa tanpa label — eksplisit.
        assertNull(KeyLabels.labelFor("auhfbasss"))
        assertNull(KeyLabels.labelFor("sunbktti"))
        assertNull(KeyLabels.labelFor("afnueafhis"))
        assertNull(KeyLabels.labelFor("uabfeyafh2"))
        assertNull(KeyLabels.labelFor("uabfeyafh3"))
        assertNull(KeyLabels.labelFor("uabfeyafh4"))
        assertNull(KeyLabels.labelFor("uabfeyafh5"))
        assertNull(KeyLabels.labelFor("uabfeyafh6"))
        // Koreksi v1 yang terbantahkan kode — label barunya harus benar.
        assertEquals("Uang (koin)", KeyLabels.labelFor("yhuefadefe"))
        assertEquals("Diamond", KeyLabels.labelFor("ukesfhidas"))
        assertEquals("Elapsed realtime saat save (ms)", KeyLabels.labelFor("auhfenyefs"))
        assertEquals("Total waktu bermain (detik)", KeyLabels.labelFor("akfbnefes"))
    }
}
