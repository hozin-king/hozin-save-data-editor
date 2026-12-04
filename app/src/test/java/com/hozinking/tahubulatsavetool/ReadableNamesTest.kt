package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Mode tampil "nama arti" (v1.3.0): JSON entri dirender dengan key
 * diganti "Label (kode_asli)". HANYA TAMPILAN — render tidak boleh
 * mengubah rawValue, dan Simpan tetap menulis JSON berkode asli.
 */
class ReadableNamesTest {

    @Test
    fun rendersMedanCabangWithReadableNames() {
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
        val f = File(fixturesDir, "walaidwjss2_0_cio0.owndata")
        assumeTrue("fixture tidak ada: $f", f.exists())
        val save = SaveFile.parse("walaidwjss2_0_cio0.owndata", f.readBytes(), "walaidwjss2.own")
        assertNotNull("parse gagal", save)
        val entry = save!!.entries.firstOrNull { it.key == "9qi2qfmkas" }
        assertNotNull("entri cabang Medan (9qi2qfmkas) tidak ada", entry)
        val before = entry!!.rawValue
        val rendered = ReadableNames.render(before)
        assertNotNull("render gagal", rendered)
        // Key yang diminta user: uang di cabang tampil dengan namanya.
        assertTrue(
            "harus ada \"Uang di cabang (dqjliddsa)\": $rendered",
            rendered!!.contains("\"Uang di cabang (dqjliddsa)\""),
        )
        // Field yang artinya belum diketahui tetap jujur
        // ("Arti belum diketahui (kode)" — labelnya memang itu).
        assertTrue(
            "harus ada penanda \"Arti belum diketahui\": $rendered",
            rendered.contains("Arti belum diketahui"),
        )
        // Render tidak mengubah rawValue (tampilan saja).
        assertEquals("rawValue berubah setelah render", before, entry.rawValue)
        // Dan rebuild entri yang tidak diedit tetap byte-identik.
        val plain = f.readBytes().let { TahuCrypto.decryptForFile("walaidwjss2_0_cio0.owndata", it) }!!
        assertArrayEquals(
            "rebuild tidak byte-identik",
            plain, save.toPlainBytes(),
        )
    }

    @Test
    fun unknownKeyShowsUnknownMarker() {
        val rendered = ReadableNames.render("{\"zzzqq\": 1}")
        assertNotNull(rendered)
        assertTrue(rendered!!.contains("\"zzzqq (Arti belum diketahui)\": 1"))
    }

    @Test
    fun nestedObjectsAndArraysAreRelabeled() {
        val rendered = ReadableNames.render(
            "{\"rempah\": [{\"dqjliddsa\": \"5\"}, {\"zzzqq\": true}], \"kosong\": {}, \"list\": []}",
        )
        assertNotNull(rendered)
        assertTrue(rendered!!.contains("\"Uang di cabang (dqjliddsa)\": \"5\""))
        assertTrue(rendered.contains("\"zzzqq (Arti belum diketahui)\": true"))
        // Key tanpa label tampil "kode (Arti belum diketahui)".
        assertTrue(rendered.contains("\"kosong (Arti belum diketahui)\": {}"))
        assertTrue(rendered.contains("\"list (Arti belum diketahui)\": []"))
        // Urutan key dipertahankan (rempah dulu, kosong, list).
        assertTrue(rendered.indexOf("rempah") < rendered.indexOf("kosong"))
        assertTrue(rendered.indexOf("kosong") < rendered.indexOf("list"))
    }

    @Test
    fun stringWrappedJsonIsRendered() {
        // Nilai string yang isinya JSON (pola field Citampi) — isi
        // JSON-nya ikut dirender dengan nama arti.
        val rendered = ReadableNames.render("\"{\\\"dqjliddsa\\\": \\\"7\\\"}\"")
        assertNotNull(rendered)
        assertTrue(rendered!!.contains("\"Uang di cabang (dqjliddsa)\": \"7\""))
    }

    @Test
    fun primitivesReturnNull() {
        assertNull(ReadableNames.render("\"abc\""))
        assertNull(ReadableNames.render("123"))
        assertNull(ReadableNames.render("true"))
        assertNull(ReadableNames.render("null"))
        assertNull(ReadableNames.render("{bukan json"))
        assertNull(ReadableNames.render("[1, 2"))
    }
}
