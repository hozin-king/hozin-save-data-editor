package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes parser Changelog: teks mentah -> daftar seksi per versi. */
class ChangelogTest {

    private val sample = """# Hozin Tahu Bulat Save Tool v1.20.1

- Perbaikan A.
- Perbaikan B.

# Hozin Tahu Bulat Save Tool v1.20.0

- Fitur X.

Save Data Editor v1.0.0 - v1.2.0

- Rilis-rilis awal.
"""

    @Test
    fun splitsPerVersion() {
        val sections = Changelog.parseSections(sample)
        assertEquals(3, sections.size)
        assertEquals("v1.20.1", sections[0].title)
        assertTrue(sections[0].body.contains("Perbaikan A."))
        assertEquals("v1.20.0", sections[1].title)
        assertTrue(sections[1].body.contains("Fitur X."))
        assertEquals("v1.0.0 - v1.2.0", sections[2].title)
        assertTrue(sections[2].body.contains("Rilis-rilis awal."))
    }
}
