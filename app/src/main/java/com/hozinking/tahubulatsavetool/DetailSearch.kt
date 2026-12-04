package com.hozinking.tahubulatsavetool

/**
 * Pencarian di dalam detail (murni, tanpa Android).
 *
 * Satu baris = satu label + satu nilai yang tampil di editor
 * (baris daun, atau header grup objek/array). Query dicari di label
 * DAN nilai (termasuk isi objek/array bersarang — tiap daun jadi
 * barisnya sendiri, jadi cari menjangkau sampai ke dalam).
 */
object DetailSearch {

    /** Satu baris yang bisa dicari: label + nilai (nilai kosong untuk header grup). */
    data class Row(val label: String, val value: String)

    /** Satu match: baris ke-[row], di label (true) atau nilai (false), rentang match. */
    data class Hit(val row: Int, val inLabel: Boolean, val range: IntRange)

    /** Semua match query di semua baris (case-insensitive, tidak tumpang tindih). */
    fun findHits(rows: List<Row>, query: String): List<Hit> {
        if (query.isEmpty()) return emptyList()
        val out = ArrayList<Hit>()
        for ((i, r) in rows.withIndex()) {
            for (rg in TextSearch.findAll(r.label, query)) out.add(Hit(i, true, rg))
            for (rg in TextSearch.findAll(r.value, query)) out.add(Hit(i, false, rg))
        }
        return out
    }
}
