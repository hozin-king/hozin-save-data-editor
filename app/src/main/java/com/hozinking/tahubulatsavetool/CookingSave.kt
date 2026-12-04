package com.hozinking.tahubulatsavetool

/**
 * Cooking Fever (com.nordcurrent.canteenhd) — berkas
 * folder Saves eksternal:
 * /storage/emulated/0/Android/data/com.nordcurrent.canteenhd/files/Saves
 * berisi 4 pasang berkas slot (0.save/1.save,
 * locs0.save/locs1.save, gardens0.save/gardens1.save,
 * tutorials0.save/tutorials1.save; tiap pasang
 * byte-identik ).
 *
 * Format "Gear": berkas = header 12 byte (panjang
 * data + dua kata segel) + data ter-encode. Game
 * memverifikasi segel itu setiap load; satu saja
 * gagal -> slot ditolak dan pemuat jatuh ke berkas
 * pasangannya. parse di sini menerapkan cek yang
 * sama persis (fail-closed): berkas yang gagal
 * satu cek TIDAK dibuka sebagai Cooking Fever.
 * build me-reseal persis seperti game (kata segel
 * dihitung ulang dari data oleh inti segel —
 * CookingGearCore, badannya tidak di-commit,
 * push108 lapis 2), jadi rakit ulang tanpa
 * perubahan data byte-identik menurut konstruksi.
 *
 * BATAS EDITOR:
 * - LEVEL AKUN TERBUKTI bisa diedit (push88): kata
 *  u32 pada offset 272960 data terdekode berkas MAIN
 *  (0.save/1.save) bernilai 1 -> 2 -> 3 pada TIGA
 *  save asli yang berurutan, dan nilai 2 + 3
 *  terkonfirmasi screenshot game (akun level 2 lalu
 *  level 3). Ini SATU-SATUNYA field yang bisa diedit
 *  di game ini; rentang tulis dibatasi 1..100
 *  (fail-closed). Level akun TERSINKRON ke server —
 *  lihat peringatan kuat di entri editornya.
 * - Progres lokasi: locs memuat 80 blok lokasi x
 *  6.424 byte (0.save: 40 blok sesudah header 28
 *  byte) dan pada save contoh SEMUA blok masih
 *  keadaan awal yang byte-identik satu sama lain —
 *  tidak ada satu pun kata yang terbukti sebagai
 *  "terbuka"/"level" (nilai {1, 2} di kepala blok
 *  adalah konstanta templat yang sama di blok yang
 *  belum pernah dimainkan). Dua kata skalar MAIN
 *  yang ikut berubah antar-sampel (offset 261428:
 *  1 -> 20 -> 20; offset 261500: 2 -> 4 -> 2)
 *  semantiknya TIDAK terbukti (hipotesis "level
 *  tertinggi terbuka" untuk 261500 GUGUR oleh
 *  sampel ketiga) — TIDAK dibangun sebagai entri.
 * - Bintang/skor per level: mekaniknya ada di game
 *  (CGameData::GetLevelStarsCount /
 *  GetCurrentLevelStars), tetapi wadahnya di berkas
 *  TIDAK ditemukan — tidak ada nilai skor besar di
 *  berkas mana pun dan larik per-level di dalam blok
 *  semuanya masih nilai awal (-1/0) tanpa pembeda.
 * - Mata uang (Coins/Gems/dll): tidak ada di berkas
 *  lokal mana pun (sapu nilai tuntas atas tiga
 *  lokasi penyimpanan, termasuk shared_prefs) —
 *  saldo hanya di server (model CCurrencyManager:
 *  saldo server + delta pending; pipeline
 *  cheater-rollback terbukti di FLAG_AUDIT §5).
 * Selain Level Akun, dokumen ini hanya-lihat: parse
 * + tampil info + rakit ulang byte-identik. Field
 * tebakan tidak ditulis.
 */
object CookingSave {

    enum class Kind { MAIN, LOCS, GARDENS, TUTORIALS }

    /** Nama berkas yang didukung (4 pasang slot). */
    val FILE_NAMES: Set<String> = setOf(
        "0.save", "1.save",
        "locs0.save", "locs1.save",
        "gardens0.save", "gardens1.save",
        "tutorials0.save", "tutorials1.save",
    )

    /** Pasangan slot tiap berkas (ditulis identik berdua saat simpan). */
    private val PAIRS: Map<String, String> = mapOf(
        "0.save" to "1.save", "1.save" to "0.save",
        "locs0.save" to "locs1.save", "locs1.save" to "locs0.save",
        "gardens0.save" to "gardens1.save", "gardens1.save" to "gardens0.save",
        "tutorials0.save" to "tutorials1.save", "tutorials1.save" to "tutorials0.save",
    )

    /** Ukuran blok lokasi terbukti (kedua berkas 0.save dan locs). */
    const val BLOCK_SIZE: Int = 6424

    /** Offset mulai blok lokasi di data 0.save (sesudah header struct 28 byte). */
    const val MAIN_BLOCK_OFFSET: Int = 28

    /**
     * Offset kata u32 LEVEL AKUN di data terdekode
     * berkas MAIN — TERBUKTI dari tiga save asli
     * berurutan (1 -> 2 -> 3; nilai 2 dan 3 cocok
     * screenshot level akun di game). Koordinat Doc.data
     * (sesudah header berkas 12 byte dilepas).
     */
    const val ACCOUNT_LEVEL_OFFSET: Int = 272960

    /** Rentang tulis Level Akun yang diizinkan editor (fail-closed di luar ini). */
    const val ACCOUNT_LEVEL_MIN: Int = 1
    const val ACCOUNT_LEVEL_MAX: Int = 100

    /** Kata pertama blok lokasi terbukti (konstanta templat keadaan awal). */
    private const val BLOCK_FIRST_WORD: Int = 2

    /** Kata konstanta 86400 (detik/hari) di blok+5356 — jangkar pola blok terbukti. */
    private const val BLOCK_ANCHOR_OFFSET: Int = 5356
    private const val BLOCK_ANCHOR_VALUE: Int = 86400

    fun isCookingFile(name: String): Boolean = name in FILE_NAMES

    fun pairName(name: String): String? = PAIRS[name]

    fun kindOf(name: String): Kind = when (name) {
        "0.save", "1.save" -> Kind.MAIN
        "locs0.save", "locs1.save" -> Kind.LOCS
        "gardens0.save", "gardens1.save" -> Kind.GARDENS
        else -> Kind.TUTORIALS
    }

    /** Label jenis berkas untuk tampilan. */
    fun kindLabel(kind: Kind): String = when (kind) {
        Kind.MAIN -> "save utama (SSaveData)"
        Kind.LOCS -> "progres lokasi (LocationsSave)"
        Kind.GARDENS -> "kebun (SGardenSaveData)"
        Kind.TUTORIALS -> "tutorial (STutorialsSaveData)"
    }

    /** Dokumen tervalidasi: jenis + data struct terdekode (tanpa header 12 byte). */
    class Doc(
        val kind: Kind,
        val data: ByteArray,
    )

    // ---------- gear_hash ----------

    /**
     * Hash Gear game — dihitung inti segel terpisah
     * (CookingGearCore; badannya tidak di-commit,
     * push108 lapis 2). Mengembalikan pola bit u32
     * sebagai Int.
     */
    fun gearHash(data: ByteArray): Int = CookingGearCore.gearHash(data)

    private fun u32le(data: ByteArray, off: Int): Long =
        (data[off].toLong() and 0xFF) or
            ((data[off + 1].toLong() and 0xFF) shl 8) or
            ((data[off + 2].toLong() and 0xFF) shl 16) or
            ((data[off + 3].toLong() and 0xFF) shl 24)

    private fun u32leInt(data: ByteArray, off: Int): Int = u32le(data, off).toInt()

    private fun putU32le(out: ByteArray, off: Int, value: Int) {
        out[off] = (value and 0xFF).toByte()
        out[off + 1] = ((value shr 8) and 0xFF).toByte()
        out[off + 2] = ((value shr 16) and 0xFF).toByte()
        out[off + 3] = ((value shr 24) and 0xFF).toByte()
    }

    /** Lapisan XOR berkas — dihitung inti segel (CookingGearCore); simetris. */
    private fun xorData(data: ByteArray, mask: ByteArray): ByteArray =
        CookingGearCore.xorData(data, mask)

    // ---------- Verifikasi / parse / build ----------

    /**
     * Ketiga cek muat game atas panjang, header, dan
     * segel berkas (dihitung inti segel). Satu gagal
     * -> false.
     */
    fun verify(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        if (u32le(bytes, 0) != (bytes.size - 12).toLong()) return false
        if (gearHash(bytes.copyOfRange(8, bytes.size)) != u32leInt(bytes, 4)) return false
        val mask = bytes.copyOfRange(8, 12)
        val plain = xorData(bytes.copyOfRange(12, bytes.size), mask)
        return gearHash(plain) == u32leInt(mask, 0)
    }

    /**
     * Parse ketat (fail-closed): nama harus salah satu
     * dari 4 pasang berkas DAN ketiga cek muat game
     * lolos. Selain itu -> null.
     */
    fun parse(fileName: String, bytes: ByteArray): Doc? {
        if (!isCookingFile(fileName)) return null
        if (!verify(bytes)) return null
        val mask = bytes.copyOfRange(8, 12)
        val data = xorData(bytes.copyOfRange(12, bytes.size), mask)
        return Doc(kindOf(fileName), data)
    }

    /**
     * Rakit ulang dari data terdekode, me-reseal
     * persis seperti game lewat inti segel. Tanpa
     * perubahan data hasilnya byte-identik dengan
     * berkas asal (kata segel adalah fungsi murni
     * dari data).
     */
    fun build(doc: Doc): ByteArray {
        val mask = ByteArray(4)
        putU32le(mask, 0, gearHash(doc.data))
        val enc = xorData(doc.data, mask)
        val tail = mask + enc
        val out = ByteArray(12 + doc.data.size)
        putU32le(out, 0, doc.data.size)
        putU32le(out, 4, gearHash(tail))
        System.arraycopy(tail, 0, out, 8, tail.size)
        return out
    }

    /**
     * Baca Level Akun dari dokumen MAIN (null bila
     * bukan MAIN atau data terlalu pendek). Nilai
     * dikembalikan apa adanya dari berkas; validasi
     * rentang hanya dilakukan saat MENULIS.
     */
    fun accountLevel(doc: Doc): Int? {
        if (doc.kind != Kind.MAIN) return null
        if (ACCOUNT_LEVEL_OFFSET + 4 > doc.data.size) return null
        return u32leInt(doc.data, ACCOUNT_LEVEL_OFFSET)
    }

    /**
     * Salinan dokumen MAIN dengan Level Akun diganti
     * [level] (fail-closed: bukan MAIN, level di luar
     * 1..100, atau data terlalu pendek -> null).
     * Reseal dilakukan build seperti biasa.
     * Mode longgar (push96, edit manual bebas global):
     * rentang 1..100 dilewati — field-nya u32le polos
     * di offset tetap, jadi rentang itu aturan logika
     * game, bukan batas format; nilai Int apa pun
     * tertulis dan terbaca balik persis.
     */
    fun withAccountLevel(
        doc: Doc, level: Int, lenientRanges: Boolean = false,
    ): Doc? {
        if (doc.kind != Kind.MAIN) return null
        if (!lenientRanges &&
            (level < ACCOUNT_LEVEL_MIN || level > ACCOUNT_LEVEL_MAX)
        ) {
            return null
        }
        if (ACCOUNT_LEVEL_OFFSET + 4 > doc.data.size) return null
        val data = doc.data.copyOf()
        putU32le(data, ACCOUNT_LEVEL_OFFSET, level)
        return Doc(doc.kind, data)
    }

    /**
     * Hitung blok lokasi utuh yang cocok pola terbukti
     * (kata pertama 2 + jangkar 86400 di +5356) mulai
     * [startOffset] di data terdekode — pengukuran
     * jujur atas berkas ini, berhenti di blok pertama
     * yang tidak cocok pola. Pada save asli:
     * locs -> 80 (mulai 0), 0.save -> 40 (mulai 28).
     */
    fun countLocationBlocks(data: ByteArray, startOffset: Int): Int {
        var count = 0
        var off = startOffset
        while (off + BLOCK_SIZE <= data.size) {
            if (u32leInt(data, off) != BLOCK_FIRST_WORD) break
            if (u32leInt(data, off + BLOCK_ANCHOR_OFFSET) != BLOCK_ANCHOR_VALUE) break
            count++
            off += BLOCK_SIZE
        }
        return count
    }
}
