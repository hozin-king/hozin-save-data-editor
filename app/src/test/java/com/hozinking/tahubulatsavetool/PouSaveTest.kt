package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tes PouSave: parse SharedPreferences Pou, checksum MD5
 * dihitung ulang hanya saat state diedit, rebuild tanpa
 * edit byte-identik, entitas XML pulang-pergi.
 */
class PouSaveTest {

    private val state = """{"coins":10,"lvl":3}"""
    private val session = "sess-abc"

    private fun fixture(): String {
        val check = PouSave.computeCheck(4, state, session)
        return """<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="state">$state</string>
    <string name="check">$check</string>
    <int name="version" value="4" />
    <int name="revision" value="285" />
    <string name="session">$session</string>
    <string name="nickname">Kas &amp; Co</string>
</map>
"""
    }

    @Test
    fun detectsPouAndDecodesEntities() {
        val doc = PouSave.parse(fixture())
        assertNotNull(doc)
        assertTrue(PouSave.isPou(doc!!))
        val byName = doc.entries.associateBy { it.name }
        assertEquals(state, byName["state"]!!.value)
        assertEquals("Kas & Co", byName["nickname"]!!.value)
        assertTrue(PouSave.isReadOnly(byName["check"]!!))
        assertTrue(PouSave.isReadOnly(byName["session"]!!))
        assertFalse(PouSave.isReadOnly(byName["state"]!!))
    }

    @Test
    fun uneditedBuildIsByteIdentical() {
        val doc = PouSave.parse(fixture())!!
        assertEquals(fixture(), PouSave.buildRaw(doc))
        assertEquals(fixture(), PouSave.build(doc, doc.entries.map { null }))
    }

    @Test
    fun editingStateRecomputesCheck() {
        val doc = PouSave.parse(fixture())!!
        val newState = """{"coins":999,"lvl":3}"""
        val edited = doc.entries.mapIndexed { i, e -> if (e.name == "state") newState else null }
        val built = PouSave.build(doc, edited)
        assertNotNull(built)
        val doc2 = PouSave.parse(built!!)!!
        val byName = doc2.entries.associateBy { it.name }
        assertEquals(newState, byName["state"]!!.value)
        assertEquals(PouSave.computeCheck(4, newState, session), byName["check"]!!.value)
    }

    @Test
    fun editingOtherKeyKeepsCheck() {
        val doc = PouSave.parse(fixture())!!
        val oldCheck = doc.entries.first { it.name == "check" }.value
        val edited = doc.entries.mapIndexed { i, e -> if (e.name == "nickname") "Kas Baru" else null }
        val built = PouSave.build(doc, edited)
        assertNotNull(built)
        val doc2 = PouSave.parse(built!!)!!
        val byName = doc2.entries.associateBy { it.name }
        assertEquals("Kas Baru", byName["nickname"]!!.value)
        assertEquals(oldCheck, byName["check"]!!.value)
    }

    @Test
    fun nonPouDocumentRejected() {
        val xml = """<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="state">x</string>
</map>
"""
        val doc = PouSave.parse(xml)
        assertNotNull(doc)
        assertFalse(PouSave.isPou(doc!!))
        assertNull(PouSave.parse("bukan xml"))
    }
}
