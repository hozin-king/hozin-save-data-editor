package com.hozinking.tahubulatsavetool

/**
 * Save game 2048 (Androbaby, v3.4) — file SharedPreferences XML
 * `view<N>.xml` (N = ukuran papan), murni tanpa Android (bisa
 * di-unit-test di JVM).
 *
 * Catatan format:
 * - Lokasi di perangkat:
 * `/data/data/com.androbaby.game2048/shared_prefs/view<N>.xml`,
 * N ∈ {3, 4, 5, 6, 8} (default 4 = papan 4×4).
 * - Format: SharedPreferences XML standar Android (plaintext, tanpa
 * enkripsi) — struktur `<map>` yang sama persis dengan PlayerPrefs
 * XML ToE3, jadi parse + rebuild memakai [Toe3Prefs] (sudah
 * terverifikasi round-trip byte-identik di sana).
 * - Kunci:
 * `width`/`height` (int, ukuran papan), `"<x> <y>"` (int, nilai
 * tile di posisi itu, 0 = kosong), `"undo<x> <y>"` (int, tile
 * undo), `score` (long), `high score temp` (long, skor tertinggi
 * papan ini), `undo score` (long), `can undo` (boolean),
 * `game state` (int: 0 main, 1 menang, 2 endless, 3 menang
 * endless, -1 kalah), `undo game state` (int).
 * - Kunci `"high score"` di default prefs adalah kode mati di v3.4
 * (getter/setter tidak pernah dipanggil) — bukan bagian save ini.
 * - Tidak ada save server-side; leaderboard Play Games hanya
 * menerima submit skor, bukan state papan.
 *
 * Deteksi file 2048 HANYA dari nama file (bukan isi): isi XML-nya
 * tidak bisa dibedakan dari PlayerPrefs XML ToE3, jadi nama
 * `view<N>.xml` yang menjadi pembeda.
 */
object Game2048Prefs {

    /** Nama file save 2048: view3/view4/view5/view6/view8.xml. */
    private val VIEW_FILE = Regex("""^view([34568])\.xml$""")

    /** True bila [name] adalah nama file save 2048. */
    fun isGame2048File(name: String): Boolean = VIEW_FILE.matches(name)

    /** Ukuran papan (3/4/5/6/8) dari nama file, atau null bila bukan file 2048. */
    fun boardSize(name: String): Int? =
        VIEW_FILE.matchEntire(name)?.groupValues?.get(1)?.toIntOrNull()
}
