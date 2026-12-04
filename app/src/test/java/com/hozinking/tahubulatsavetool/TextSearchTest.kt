package com.hozinking.tahubulatsavetool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cari di dalam detail (v1.4.0): semua indeks match, next/prev wrap-around. */
class TextSearchTest {

    @Test
    fun findAllReturnsAllNonOverlappingRanges() {
        assertEquals(
            listOf(0..2, 4..6),
            TextSearch.findAll("abcXabc", "abc"),
        )
    }

    @Test
    fun findAllIsCaseInsensitive() {
        assertEquals(
            listOf(0..3, 15..18),
            TextSearch.findAll("Uang di Cabang uang", "uang"),
        )
    }

    @Test
    fun findAllSkipsOverlappingMatches() {
        // "aa" di "aaa": match pertama 0..1, lalu lanjut dari indeks 2.
        assertEquals(listOf(0..1), TextSearch.findAll("aaa", "aa"))
    }

    @Test
    fun findAllEmptyQueryOrNoMatchReturnsEmpty() {
        assertTrue(TextSearch.findAll("abc", "").isEmpty())
        assertTrue(TextSearch.findAll("abc", "zzz").isEmpty())
        assertTrue(TextSearch.findAll("", "a").isEmpty())
    }

    @Test
    fun nextWrapsAround() {
        assertEquals(1, TextSearch.next(0, 3))
        assertEquals(0, TextSearch.next(2, 3))
        assertEquals(0, TextSearch.next(-1, 3))
        assertEquals(-1, TextSearch.next(0, 0))
    }

    @Test
    fun prevWrapsAround() {
        assertEquals(2, TextSearch.prev(0, 3))
        assertEquals(0, TextSearch.prev(1, 3))
        assertEquals(-1, TextSearch.prev(0, 0))
    }
}
