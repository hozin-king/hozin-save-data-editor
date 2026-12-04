package com.hozinking.tahubulatsavetool

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * Draf autosave (v1.4.0): editan tersimpan sebagai draf di penyimpanan
 * internal aplikasi, dikunci ke identitas file sumber (nama + byte
 * asli) dan key entri. Draf tidak pernah menyentuh file asli.
 */
class DraftStoreTest {

    private lateinit var dir: File
    private lateinit var store: DraftStore

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("drafts-test").toFile()
        store = DraftStore(dir)
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    @Test
    fun saveAndLoadRoundTrip() {
        val key = DraftStore.keyFor("walaidwjss2.owndata", "isi-asli".toByteArray(), "dqjliddsa")
        store.save(key, "{\"a\": 1}")
        assertEquals("{\"a\": 1}", store.load(key))
    }

    @Test
    fun loadMissingReturnsNull() {
        assertNull(store.load("tidak-ada"))
    }

    @Test
    fun saveOverwritesPreviousDraft() {
        val key = DraftStore.keyFor("a.owndata", "isi".toByteArray(), "k")
        store.save(key, "versi 1")
        store.save(key, "versi 2")
        assertEquals("versi 2", store.load(key))
    }

    @Test
    fun clearRemovesDraft() {
        val key = DraftStore.keyFor("a.owndata", "isi".toByteArray(), "k")
        store.save(key, "draf")
        store.clear(key)
        assertNull(store.load(key))
    }

    @Test
    fun keyStableForSameFileAndEntry() {
        val a = DraftStore.keyFor("a.owndata", "isi".toByteArray(), "k")
        val b = DraftStore.keyFor("a.owndata", "isi".toByteArray(), "k")
        assertEquals(a, b)
    }

    @Test
    fun keyDiffersPerFileNameContentAndEntry() {
        val base = DraftStore.keyFor("a.owndata", "isi".toByteArray(), "k")
        assertNotEquals(base, DraftStore.keyFor("b.owndata", "isi".toByteArray(), "k"))
        assertNotEquals(base, DraftStore.keyFor("a.owndata", "isi-lain".toByteArray(), "k"))
        assertNotEquals(base, DraftStore.keyFor("a.owndata", "isi".toByteArray(), "k2"))
    }

    @Test
    fun clearForFileRemovesOnlyThatFileDrafts() {
        val keyA1 = DraftStore.keyFor("a.owndata", "isi-a".toByteArray(), "k1")
        val keyA2 = DraftStore.keyFor("a.owndata", "isi-a".toByteArray(), "k2")
        val keyB1 = DraftStore.keyFor("b.owndata", "isi-b".toByteArray(), "k1")
        store.save(keyA1, "draf a1")
        store.save(keyA2, "draf a2")
        store.save(keyB1, "draf b1")
        store.clearForFile("a.owndata", "isi-a".toByteArray())
        assertNull(store.load(keyA1))
        assertNull(store.load(keyA2))
        assertEquals("draf b1", store.load(keyB1))
    }

    @Test
    fun draftDoesNotTouchOriginalFile() {
        val origDir = Files.createTempDirectory("orig-test").toFile()
        try {
            val orig = File(origDir, "walaidwjss2.owndata")
            val bytes = "isi-asli-file".toByteArray()
            orig.writeBytes(bytes)
            val key = DraftStore.keyFor("walaidwjss2.owndata", bytes, "dqjliddsa")
            store.save(key, "{\"diubah\": true}")
            // File asli byte-identik, dan tidak ada file baru di foldernya.
            assertTrue(orig.readBytes().contentEquals(bytes))
            assertEquals(listOf("walaidwjss2.owndata"), origDir.list()?.toList())
            // Draf hanya ada di folder draf.
            assertEquals(listOf(key + ".draft"), dir.list()?.toList())
        } finally {
            origDir.deleteRecursively()
        }
    }
}
