package com.hozinking.tahubulatsavetool

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Label deskripsi key (KeyLabels) — dikunci terhadap hasil pemetaan
 * save_keys_mapped.md (25 Nov 2026). SEMUA key dari pemetaan harus
 * punya label: "yakin"/"mungkin" dengan arti yang jelas, "tebakan"
 * diawali "Kemungkinan:...", "tidak diketahui" = "Arti belum
 * diketahui" (jujur, jangan ngarang).
 */
class KeyLabelsTest {

    @Test
    fun knownKeysHaveLabels() {
        assertEquals("Uang di cabang", KeyLabels.labelFor("dqjliddsa"))
        assertEquals(
            "Uang total sepanjang waktu",
            KeyLabels.labelFor("ijadsfafs"),
        )
        assertEquals("Cabang: Tahu Con", KeyLabels.labelFor("5awduhkasd"))
        assertEquals("Cabang: Bandung", KeyLabels.labelFor("83jdawdkmd"))
        assertEquals("Cabang: Jakarta", KeyLabels.labelFor("laeiga2fsa"))
        assertEquals("Versi game/save", KeyLabels.labelFor("vaevakmfa"))
        assertEquals("Nama pemain/profil", KeyLabels.labelFor("afjaisfalif"))
        assertEquals(
            "Flag perbaikan kalender",
            KeyLabels.labelFor("FIX_KALENDAR"),
        )
        // "mungkin" juga punya label.
        assertEquals("Kode bahasa", KeyLabels.labelFor("fwaldafg"))
        assertEquals("Data VIP", KeyLabels.labelFor("amlfudwahfnfe"))
        // Key plaintext (namanya sudah menjelaskan artinya).
        assertEquals("Versi", KeyLabels.labelFor("versi"))
        assertEquals("Nama pet", KeyLabels.labelFor("namaPet"))
        // Food Truck (v1.2.0): key plaintext dibaca dari namanya.
        assertEquals("Emas (uang)", KeyLabels.labelFor("gold"))
        assertEquals("Diamond", KeyLabels.labelFor("diamond"))
        assertEquals(
            "Level mobil tertinggi",
            KeyLabels.labelFor("highestMobilLevel"),
        )
        assertEquals(
            "Pendapatan seumur hidup",
            KeyLabels.labelFor("lifetimeRevenue"),
        )
        assertEquals("Daftar mobil", KeyLabels.labelFor("mobil"))
        assertEquals("Nama pemain", KeyLabels.labelFor("playerName"))
        assertEquals("Sisa putaran spinner", KeyLabels.labelFor("spinnerLeft"))
        // `exp` dan `level` dipakai kedua game (sudah ada dari Tahu).
        assertEquals("EXP", KeyLabels.labelFor("exp"))
        assertEquals("Level", KeyLabels.labelFor("level"))
        // Servis Jaya (v1.9.0): key plaintext dibaca dari namanya.
        assertEquals("Uang", KeyLabels.labelFor("Money"))
        assertEquals("Hari ke-", KeyLabels.labelFor("Day"))
        assertEquals(
            "Nomor tiket berikutnya",
            KeyLabels.labelFor("NextTicketNo"),
        )
        // PC Simulator (v1.10.0): key plaintext dibaca dari namanya.
        assertEquals("Koin", KeyLabels.labelFor("coin"))
        assertEquals("Nama ruangan/scene", KeyLabels.labelFor("roomName"))
        assertEquals("Daftar item terpasang", KeyLabels.labelFor("itemData"))
        // SimCity BuildIt (v1.15.0): dompet + info kota, terbukti
        // dari save asli + tangkapan layar user.
        assertEquals("Simoleons SimCity", KeyLabels.labelFor("scSimoleons"))
        assertEquals("SimCash SimCity", KeyLabels.labelFor("scSimCash"))
        assertEquals("Nama pemain SimCity", KeyLabels.labelFor("scPlayerName"))
        assertEquals("Populasi kota SimCity", KeyLabels.labelFor("scPopulation"))
        // Citampi (v1.3.0): key plaintext dibaca dari namanya.
        assertEquals("Uang", KeyLabels.labelFor("MONEY"))
        assertEquals("Tabungan bank", KeyLabels.labelFor("BANK_MONEY_SAVING"))
        assertEquals("Nama pemain", KeyLabels.labelFor("PLAYER_NAME"))
        assertEquals("Level furnitur", KeyLabels.labelFor("FURNITURE_LEVEL"))
        assertEquals("Level memasak", KeyLabels.labelFor("COOKING_LEVEL"))
        assertEquals("Skill manajemen", KeyLabels.labelFor("MANAGEMENT_SKILL"))
        assertEquals("Versi game", KeyLabels.labelFor("GameVersion"))
        assertEquals("Waktu save", KeyLabels.labelFor("SaveTime"))
    }

    @Test
    fun guessKeysAreMarkedPossible() {
        // "tebakan" di pemetaan — labelnya diawali "Kemungkinan:...".
        assertEquals(
            "Kemungkinan: ID/token unik pemain",
            KeyLabels.labelFor("fisjefkasda"),
        )
        assertEquals(
            "Kemungkinan: rentang waktu event",
            KeyLabels.labelFor("auwfkassd"),
        )
        assertEquals(
            "Kemungkinan: ID game lintas-game",
            KeyLabels.labelFor("FTTB"),
        )
        assertEquals(
            "Kemungkinan: ID game lintas-game",
            KeyLabels.labelFor("KTB"),
        )
    }

    @Test
    fun pocongUnknownKeysStayUnlabeled() {
        // v1.8.1: 8 kunci Pocong yang artinya belum pasti (2
        // "kemungkinan" + 6 "tidak diketahui") SENGAJA tanpa label —
        // tampil mentah + bisa diedit lewat fallback
        // LabeledEditor.displayLabel ("key (Arti belum diketahui)"),
        // bukan ditebak artinya.
        for (key in listOf(
            "auhfbasss", "sunbktti",
            "afnueafhis", "uabfeyafh2", "uabfeyafh3", "uabfeyafh4",
            "uabfeyafh5", "uabfeyafh6",
        )) {
            assertEquals(null, KeyLabels.labelFor(key))
            assertEquals(
                "$key (Arti belum diketahui)",
                LabeledEditor.displayLabel(key),
            )
        }
        // Dan entri mentah tetap bisa diedit (readOnly default false).
        val entry = SaveEntry("auhfbasss", "410", EntryStatus.OK)
        assertFalse(entry.readOnly)
    }

    @Test
    fun unknownKeysSayUnknown() {
        // "tidak diketahui" di pemetaan — jujur, bukan ditebak.
        for (key in listOf(
            "lfawogkaeg",
            "anwlfaliejf",
            "iiafefked",
            "kafefma2s",
            "a2jricadl",
            "bfeuiksatv",
            "fotrpens",
            "sifmefad",
        )) {
            assertEquals("Arti belum diketahui", KeyLabels.labelFor(key))
        }
        // Key yang sama sekali tidak ada di pemetaan tetap null
        // (bukan "Arti belum diketahui") — itu sinyal save versi baru.
        assertEquals(null, KeyLabels.labelFor("tidak_ada_key_ini"))
        // Citampi (v1.3.0): kode yang artinya tidak jelas — jujur.
        for (key in listOf(
            "ADSIAP", "AVIAP_3", "AVIAP_4", "GOJIAP", "JInstIAP",
            "WIAP_20", "WIAP_21", "WIAP_22",
        )) {
            assertEquals("Arti belum diketahui", KeyLabels.labelFor(key))
        }
    }

    @Test
    fun cabangKeysRecognized() {
        assertTrue(KeyLabels.isCabang("5awduhkasd"))
        assertTrue(KeyLabels.isCabang("83jdawdkmd"))
        assertTrue(KeyLabels.isCabang("laeiga2fsa"))
        assertTrue(!KeyLabels.isCabang("dqjliddsa"))
        assertTrue(!KeyLabels.isCabang("vaevakmfa"))
        assertEquals(21, KeyLabels.CABANG_KEYS.size)
    }

    @Test
    fun labelsAreShortIndonesian() {
        // Semua label maks 8 kata; jumlah label dikunci supaya ada yang
        // sadar bila ada label hilang/bertambah saat pemetaan diperbarui.
        // 775 = 274 label Tahu Bulat (v1.1.0) + 43 label Food Truck
        // (v1.2.0) + 375 label Citampi (v1.3.0; 376 key - 1 tabrakan
        // `playerName` yang sudah ada) + 48 label Pocong Outbreak
        // (v1.7.0 18 + v1.7.1 30; hanya key "Yakin" dari
        // ) + 28 label Truckers of Europe 3
        // (v1.8.0; nama key JSON game itu sendiri) + 7 label 2048
        // (high score temp, undo score, can undo, game state,
        // undo game state, width, height — arti sesuai peta format;
        // "score" tidak dihitung karena sudah ada dengan label sama)
        // + 20 label Servis Jaya (v1.9.0; semua field top-level save
        // game itu, nama key JSON-nya sendiri) + 15 label PC
        // Simulator (v1.10.0; 12 field gameData + 3 field content
        // save game itu, nama key JSON-nya sendiri) + 7 label GTA
        // SA (v1.12.0) + 9 label SimCity BuildIt (v1.15.0; dompet
        // + info kota, terbukti dari save asli).
        assertEquals(826, KeyLabels.LABELS.size)
        var unknownCount = 0
        var guessCount = 0
        for ((key, label) in KeyLabels.LABELS) {
            val words = label.trim().split(Regex("\\s+")).size
            assertTrue("label terlalu panjang ($key): $label", words <= 8)
            assertTrue("label kosong ($key)", label.isNotBlank())
            if (label == "Arti belum diketahui") unknownCount++
            if (label.startsWith("Kemungkinan: ")) guessCount++
        }
        assertEquals(97, unknownCount)
        assertEquals(4, guessCount)
    }

    @Test
    fun allKeysInRealSaveHaveLabels() {
        // Kunci utama v1.1.0: TIDAK ADA entri di file save asli yang
        // tampil tanpa deskripsi. Kumpulkan semua key (top-level +
        // nested, rekursif) dari kedua file.owndata asli, lalu pastikan
        // semuanya punya label.
        val fixturesDir = File(
            System.getProperty("tahubulat.fixtures")
                ?: "/home/hatch/workspace/user/files",
        )
        // v1.50.0: keyForFile hilang (kunci tidak lagi
        // keluar dari vault Rust) — deteksi nama yang
        // dipakai di sini; parse mendekripsi menurut
        // nama file.
        val keyName = TahuCrypto.keyNameForFile("walaidwjss2_0_cio0.owndata")
        assertNotNull(keyName)
        var totalDistinct = 0
        for (name in listOf(
            "walaidwjss2_0_cio0.owndata",
            "walaidwjss2_0_jecm.owndata",
        )) {
            val f = File(fixturesDir, name)
            assumeTrue("fixture tidak ada: $f", f.exists())
            val save = SaveFile.parse(name, f.readBytes(), "walaidwjss2.own")
            assertNotNull("parse gagal: $name", save)
            val found = HashSet<String>()
            for (entry in save!!.entries) {
                found.add(entry.key)
                collectKeys(entry.rawValue, found)
            }
            // File baru: 248 key distinct (109 top-level + 139 nested).
            if (name == "walaidwjss2_0_cio0.owndata") totalDistinct = found.size
            val unlabeled = found.filter { KeyLabels.labelFor(it) == null }
            assertTrue("key tanpa label di $name: $unlabeled", unlabeled.isEmpty())
        }
        assertEquals(248, totalDistinct)
    }

    @Test
    fun allKeysInFoodTruckSaveHaveLabels() {
        // v1.2.0: semua key (top-level + nested) di file save Food
        // Truck harus punya label — tidak ada entri yang tampil tanpa
        // deskripsi. 47 = 39 top-level + 8 nested-only (level dipakai
        // di top-level dan nested, dihitung sekali).
        val fixturesDir = File(
            System.getProperty("foodtruck.fixtures")
                ?: "/home/hatch/workspace/rea-foodtruck-decrypt",
        )
        val keyName = TahuCrypto.keyNameForFile("Datadata_1_hjdc.bin")
        assertNotNull(keyName)
        val f = File(fixturesDir, "Datadata_1_hjdc.bin")
        assumeTrue("fixture tidak ada: $f", f.exists())
        val save = SaveFile.parse("Datadata_1_hjdc.bin", f.readBytes(), "foodtruck:Data")
        assertNotNull("parse gagal", save)
        val found = HashSet<String>()
        for (entry in save!!.entries) {
            found.add(entry.key)
            collectKeys(entry.rawValue, found)
        }
        assertEquals(47, found.size)
        val unlabeled = found.filter { KeyLabels.labelFor(it) == null }
        assertTrue("key tanpa label: $unlabeled", unlabeled.isEmpty())
    }

    @Test
    fun allKeysInCitampiSaveHaveLabels() {
        // v1.3.0: semua key top-level di kedua file.sav Citampi harus
        // punya label — tidak ada entri yang tampil tanpa deskripsi.
        // 376 = key distinct gabungan save00 (376 entri) + save09
        // (377 entri, DeviceID dobel).
        val fixturesDir = File(
            System.getProperty("citampi.fixtures")
                ?: "/home/hatch/workspace/rea-citampi",
        )
        val found = HashSet<String>()
        for (name in listOf("citampi_save00.sav", "citampi_save09.sav")) {
            val f = File(fixturesDir, name)
            assumeTrue("fixture tidak ada: $f", f.exists())
            val dec = CitampiCrypto.decrypt(f.readBytes())
            assertNotNull("decrypt gagal: $name", dec)
            val save = SaveFile.parseCitampi(name, dec!!)
            assertNotNull("parse gagal: $name", save)
            for (entry in save!!.entries) found.add(entry.key)
        }
        assertEquals(376, found.size)
        val unlabeled = found.filter { KeyLabels.labelFor(it) == null }
        assertTrue("key tanpa label: $unlabeled", unlabeled.isEmpty())
    }

    /** Kumpulkan semua nama key dari satu nilai JSON (rekursif). */
    private fun collectKeys(rawValue: String, out: MutableSet<String>) {
        val t = rawValue.trim()
        try {
            when {
                t.startsWith("{") -> collectFromObject(JSONObject(t), out)
                t.startsWith("[") -> collectFromArray(JSONArray(t), out)
            }
        } catch (e: Exception) {
            // Bukan JSON / nilai rusak — tidak ada key untuk dikumpulkan.
        }
    }

    private fun collectFromObject(obj: JSONObject, out: MutableSet<String>) {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out.add(k)
            val v = obj.opt(k) ?: continue
            if (v is JSONObject) collectFromObject(v, out)
            if (v is JSONArray) collectFromArray(v, out)
        }
    }

    private fun collectFromArray(arr: JSONArray, out: MutableSet<String>) {
        for (i in 0 until arr.length()) {
            val v = arr.opt(i) ?: continue
            if (v is JSONObject) collectFromObject(v, out)
            if (v is JSONArray) collectFromArray(v, out)
        }
    }
}
