package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tes Ec2Save (Epic Conquest 2). Fixture nama/nilai ter-obfuscate
 * dihitung dengan model independen skema EC2 (XOR + mojibake
 * Latin-1 + Base64 + URL-encode): nama plaintext "Energy" (nama
 * asli game berawalan 'E' — dari situlah awalan simpan `w4fC`),
 * konten {"v":1}, trailer 01..07.
 */
class Ec2SaveTest {

    private val xml = """<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="w4fCpDleVsO%2B">%2BegqDn9fGAECAwQFBgc%3D</string>
    <string name="nickname">Kas</string>
    <int name="launch_count" value="12" />
</map>
"""

    private fun parseDoc(): Ec2Save.Doc {
        val prefs = Toe3Prefs.parse(xml)
        assertNotNull(prefs)
        val doc = Ec2Save.parse(prefs!!)
        assertNotNull(doc)
        return doc!!
    }

    @Test
    fun detectsEc2AndDecrypts() {
        val doc = parseDoc()
        assertEquals(3, doc.items.size)
        val energy = doc.items[0]
        assertTrue(energy.obfuscated)
        assertFalse(energy.failed)
        assertFalse(energy.binary)
        assertEquals("Energy", energy.plainName)
        assertEquals("{\"v\":1}", Ec2Save.editorValue(energy, doc.prefs.entries[0]))
        assertTrue(Ec2Save.isEc2(doc.prefs))
    }

    @Test
    fun plainAndNumericEntriesPassThrough() {
        val doc = parseDoc()
        val nick = doc.items[1]
        assertFalse(nick.obfuscated)
        assertEquals("nickname", nick.plainName)
        assertEquals("Kas", Ec2Save.editorValue(nick, doc.prefs.entries[1]))
        val count = doc.items[2]
        assertEquals("int", count.tag)
        assertEquals("12", Ec2Save.editorValue(count, doc.prefs.entries[2]))
    }

    @Test
    fun uneditedBuildIsByteIdentical() {
        val doc = parseDoc()
        val built = Ec2Save.build(doc, listOf(null, null, null))
        assertEquals(xml, built)
    }

    @Test
    fun editedValueReencryptsWithSameTrailer() {
        val doc = parseDoc()
        val built = Ec2Save.build(doc, listOf("{\"v\":2}", null, null))
        assertNotNull(built)
        // Parse ulang hasil edit: nilai baru harus ter-decrypt ke
        // konten baru dengan trailer yang sama persis.
        val prefs2 = Toe3Prefs.parse(built!!)
        assertNotNull(prefs2)
        val doc2 = Ec2Save.parse(prefs2!!)
        assertNotNull(doc2)
        assertEquals("{\"v\":2}", Ec2Save.editorValue(doc2!!.items[0], prefs2.entries[0]))
        val dec = Ec2Save.decryptValue("Energy", prefs2.entries[0].rawValue)
        assertNotNull(dec)
        assertTrue(dec!!.trailer.contentEquals(byteArrayOf(1, 2, 3, 4, 5, 6, 7)))
    }

    @Test
    fun nameCryptoRoundTrip() {
        for (name in listOf("Energy", "EC2Data", "Exp", "Emerald")) {
            val stored = Ec2Save.encryptName(name)
            assertTrue(stored.startsWith("w4fC"))
            assertEquals(name, Ec2Save.decryptName(stored))
        }
    }

    @Test
    fun nonEc2DocumentRejected() {
        val prefs = Toe3Prefs.parse(xml.replace("w4fCpDleVsO%2B", "plainname"))
        assertNotNull(prefs)
        assertNull(Ec2Save.parse(prefs!!))
    }
}
