package com.hozinking.tahubulatsavetool

/** Cari di dalam detail: semua indeks match, next/prev wrap-around. */
object TextSearch {

    /**
     * Semua rentang match [query] di [text], tidak peka huruf besar/kecil,
     * tidak tumpang tindih (sesudah match, pencarian lanjut dari akhir
     * match itu). Query kosong / tidak ada match → daftar kosong.
     */
    fun findAll(text: String, query: String): List<IntRange> {
        if (query.isEmpty() || text.isEmpty()) return emptyList()
        val out = ArrayList<IntRange>()
        var from = 0
        while (from <= text.length - query.length) {
            val idx = text.indexOf(query, from, ignoreCase = true)
            if (idx < 0) break
            out.add(idx..(idx + query.length - 1))
            from = idx + query.length
        }
        return out
    }

    /** Indeks match berikutnya, memutar kembali ke 0; -1 bila tidak ada match. */
    fun next(current: Int, count: Int): Int {
        if (count <= 0) return -1
        return (current + 1) % count
    }

    /** Indeks match sebelumnya, memutar kembali ke yang terakhir; -1 bila tidak ada match. */
    fun prev(current: Int, count: Int): Int {
        if (count <= 0) return -1
        return (current - 1 + count) % count
    }
}
