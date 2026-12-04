package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2048 (Androbaby v3.4) — file save SharedPreferences XML view<N>.xml.
 *
 * Sampel di sini meniru file asli (struktur standar Android): papan
 * 4x4, beberapa tile terisi, skor 1240, skor tertinggi 8640, undo
 * tersedia, game state 0 (main). Arti tiap kunci sesuai peta format
 * (smali MainActivity.save/load + MainGame) — lihat Game2048Prefs.
 */
class Game2048SaveFileTest {

    private fun sampleView4(): String {
        val cells = StringBuilder()
        // Papan 4x4: isi (0,0)=2, (0,1)=4, (0,3)=8, (2,2)=16, sisanya 0.
        val values = mapOf(
            "0 0" to 2, "0 1" to 4, "0 3" to 8, "2 2" to 16,
        )
        for (x in 0..3) {
            for (y in 0..3) {
                cells.append("    <int name=\"$x $y\" value=\"${values["$x $y"] ?: 0}\" />\n")
            }
        }
        for (x in 0..3) {
            for (y in 0..3) {
                cells.append("    <int name=\"undo$x $y\" value=\"0\" />\n")
            }
        }
        return "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n" +
            "<map>\n" +
            "    <int name=\"width\" value=\"4\" />\n" +
            "    <int name=\"height\" value=\"4\" />\n" +
            cells.toString() +
            "    <long name=\"score\" value=\"1240\" />\n" +
            "    <long name=\"high score temp\" value=\"8640\" />\n" +
            "    <long name=\"undo score\" value=\"1180\" />\n" +
            "    <boolean name=\"can undo\" value=\"true\" />\n" +
            "    <int name=\"game state\" value=\"0\" />\n" +
            "    <int name=\"undo game state\" value=\"0\" />\n" +
            "</map>\n"
    }

    private fun parseSample(): SaveFile {
        val doc = Toe3Prefs.parse(sampleView4())
        assertNotNull("sampel view4.xml harus ter-parse", doc)
        return SaveFile.parseGame2048("view4.xml", doc!!)
    }

    @Test
    fun parseProduces40Entries() {
        val file = parseSample()
        assertTrue(file.isGame2048)
        assertFalse(file.isToe3)
        // 2 ukuran + 16 sel + 16 sel undo + 6 skalar = 40.
        assertEquals(40, file.entries.size)
        val byKey = file.entries.associateBy { it.key }
        assertEquals("2", byKey["0 0"]?.rawValue)
        assertEquals("4", byKey["0 1"]?.rawValue)
        assertEquals("0", byKey["0 2"]?.rawValue)
        assertEquals("16", byKey["2 2"]?.rawValue)
        assertEquals("0", byKey["undo0 0"]?.rawValue)
        assertEquals("1240", byKey["score"]?.rawValue)
        assertEquals("8640", byKey["high score temp"]?.rawValue)
        assertEquals("1180", byKey["undo score"]?.rawValue)
        assertEquals("true", byKey["can undo"]?.rawValue)
        assertEquals("0", byKey["game state"]?.rawValue)
        assertEquals("0", byKey["undo game state"]?.rawValue)
        assertEquals("4", byKey["width"]?.rawValue)
        assertEquals("4", byKey["height"]?.rawValue)
        // Semua entri bisa diedit (2048 tidak punya kunci sesi).
        assertTrue(file.entries.none { it.readOnly })
    }

    @Test
    fun labelsForProvenKeys() {
        assertEquals("Skor", KeyLabels.labelFor("score"))
        assertEquals("Skor tertinggi", KeyLabels.labelFor("high score temp"))
        assertEquals("Skor sebelum undo", KeyLabels.labelFor("undo score"))
        assertEquals("Undo tersedia", KeyLabels.labelFor("can undo"))
        assertEquals("Status game", KeyLabels.labelFor("game state"))
        assertEquals("Status game sebelum undo", KeyLabels.labelFor("undo game state"))
        assertEquals("Lebar papan", KeyLabels.labelFor("width"))
        assertEquals("Tinggi papan", KeyLabels.labelFor("height"))
        // Kunci sel dinamis — label dari pola, bukan peta statis.
        assertEquals("Tile di (0, 0)", KeyLabels.labelFor("0 0"))
        assertEquals("Tile di (2, 2)", KeyLabels.labelFor("2 2"))
        assertEquals("Tile undo di (3, 1)", KeyLabels.labelFor("undo3 1"))
        assertEquals("Tile undo di (0, 0)", KeyLabels.labelFor("undo0 0"))
        assertNull(KeyLabels.labelFor("high score"))
    }

    @Test
    fun roundTripByteIdentical() {
        val file = parseSample()
        val rebuilt = String(file.toPlainBytes(), Charsets.UTF_8)
        assertEquals(sampleView4(), rebuilt)
    }

    @Test
    fun editCellAndScoreRoundTrips() {
        val file = parseSample()
        val byKey = file.entries.associateBy { it.key }
        byKey["2 2"]!!.editedText = "1024"
        byKey["score"]!!.editedText = "5000"
        byKey["game state"]!!.editedText = "1"
        val rebuilt = String(file.toPlainBytes(), Charsets.UTF_8)
        // Hanya 3 baris yang berubah dari file asli.
        val changed = sampleView4().lines().zip(rebuilt.lines())
            .count { (a, b) -> a != b }
        assertEquals(3, changed)
        // Parse ulang: nilai editan bertahan, sisanya sama.
        val reparsed = SaveFile.parseGame2048(
            "view4.xml", Toe3Prefs.parse(rebuilt)!!,
        )
        val again = reparsed.entries.associateBy { it.key }
        assertEquals("1024", again["2 2"]?.rawValue)
        assertEquals("5000", again["score"]?.rawValue)
        assertEquals("1", again["game state"]?.rawValue)
        assertEquals("2", again["0 0"]?.rawValue)
        assertEquals("8640", again["high score temp"]?.rawValue)
    }

    @Test
    fun fileNameDetection() {
        assertTrue(Game2048Prefs.isGame2048File("view3.xml"))
        assertTrue(Game2048Prefs.isGame2048File("view4.xml"))
        assertTrue(Game2048Prefs.isGame2048File("view5.xml"))
        assertTrue(Game2048Prefs.isGame2048File("view6.xml"))
        assertTrue(Game2048Prefs.isGame2048File("view8.xml"))
        assertFalse(Game2048Prefs.isGame2048File("view2.xml"))
        assertFalse(Game2048Prefs.isGame2048File("view7.xml"))
        assertFalse(Game2048Prefs.isGame2048File("view4.xml.bak"))
        assertFalse(Game2048Prefs.isGame2048File("View4.xml"))
        assertFalse(
            Game2048Prefs.isGame2048File(
                "com.WandaSoftware.TruckersofEurope3.v2.playerprefs.xml",
            ),
        )
        assertEquals(4, Game2048Prefs.boardSize("view4.xml"))
        assertEquals(8, Game2048Prefs.boardSize("view8.xml"))
        assertNull(Game2048Prefs.boardSize("view2.xml"))
    }

    @Test
    fun malformedFileRejected() {
        // Kunci duplikat -> parse gagal (fail-closed, seperti ToE3).
        val bad = sampleView4().replace(
            "<int name=\"width\" value=\"4\" />",
            "<int name=\"width\" value=\"4\" />\n    <int name=\"width\" value=\"4\" />",
        )
        assertNull(Toe3Prefs.parse(bad))
    }
}
