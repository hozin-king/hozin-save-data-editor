package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tes katalog GamePaths: path yang diberikan user
 * (1 Des 2026) harus absolut, unik, dan jenisnya
 * (folder/file) sesuai bentuk path-nya.
 */
class GamePathsTest {

    @Test
    fun catalogEntriesAreAbsoluteAndUnique() {
        val paths = GamePaths.GAMES.map { it.path }
        assertEquals(paths.size, paths.toSet().size)
        for (g in GamePaths.GAMES) {
            assertTrue("path harus absolut: ${g.path}", g.path.startsWith("/"))
            assertTrue("nama game tidak boleh kosong", g.name.isNotBlank())
        }
    }

    @Test
    fun packagesAndFilters() {
        val byName = GamePaths.GAMES.associateBy { it.name }
        for (g in GamePaths.GAMES) {
            assertTrue("pkg tidak boleh kosong: ${g.name}", g.pkg.isNotBlank())
        }
        assertEquals("com.Yiming.PC", byName["PC Simulator"]!!.pkg)
        assertTrue(byName["SimCity BuildIt"]!!.acceptsFile("0.pb"))
        assertTrue(byName["SimCity BuildIt"]!!.acceptsFile("ids"))
        assertFalse(byName["SimCity BuildIt"]!!.acceptsFile("appdata.i3d"))
        assertTrue(byName["Hybrid Animals"]!!.acceptsDir("Slot_0"))
        assertTrue(byName["Hybrid Animals"]!!.acceptsDir("General"))
        assertFalse(byName["Hybrid Animals"]!!.acceptsDir("Unity"))
        assertFalse(byName["Hybrid Animals"]!!.acceptsFile("Terms.txt"))
        assertTrue(byName["Tahu Bulat"]!!.acceptsFile("walaidwjss2.owndata"))
        assertFalse(byName["Criminal Case"]!!.acceptsFile("blank.png"))
        assertTrue(byName["Food Truck Tahu Bulat"]!!.acceptsFile("Datadata"))
        assertTrue(byName["Food Truck Tahu Bulat"]!!.acceptsFile("Configdata"))
        assertFalse(byName["Food Truck Tahu Bulat"]!!.acceptsFile("lainnya"))
        assertTrue(byName["Sniper 3D"]!!.acceptsFile("savegame.bin"))
        assertTrue(byName["Pocong Outbreak"]!!.acceptsFile("save_data_rilis.owndata"))
        assertTrue(byName["Pou"]!!.acceptsFile("me.pou.app_preferences.xml"))
        assertTrue(byName["Epic Conquest 2"]!!.acceptsFile("com.GacoGames.EC2.v2.playerprefs.xml"))
    }

    @Test
    fun knownGamesPresent() {
        val byName = GamePaths.GAMES.associateBy { it.name }
        assertEquals(
            "/storage/emulated/0/Android/data/com.ea.game.simcitymobile_row/files",
            byName["SimCity BuildIt"]!!.path,
        )
        assertTrue(byName["SimCity BuildIt"]!!.isFolder)
        assertTrue(byName["Hybrid Animals"]!!.isFolder)
        assertTrue(byName["PC Simulator"]!!.path.endsWith("/files/saves"))
        assertTrue(byName["PC Simulator"]!!.isFolder)
        assertTrue(byName["Tahu Bulat"]!!.path.endsWith("/files"))
        assertTrue(byName["GTA San Andreas"]!!.path.endsWith("/files"))
        assertEquals(
            "/data/user/0/com.owngames.merge.food.truck.tahu.bulat.foodtruck/files",
            byName["Food Truck Tahu Bulat"]!!.path,
        )
        assertEquals(
            "/data/user/0/com.fungames.sniper3d/files",
            byName["Sniper 3D"]!!.path,
        )
        assertEquals(
            "/data/user/0/com.owngames.pocongoutbreak/files",
            byName["Pocong Outbreak"]!!.path,
        )
        assertEquals(
            "/data/user/0/me.pou.app/shared_prefs",
            byName["Pou"]!!.path,
        )
        assertEquals(
            "/data/user/0/com.GacoGames.EC2/shared_prefs",
            byName["Epic Conquest 2"]!!.path,
        )
    }
}
