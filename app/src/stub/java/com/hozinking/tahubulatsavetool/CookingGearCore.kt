package com.hozinking.tahubulatsavetool

/**
 * Inti segel Cooking Fever — VERSI PLACEHOLDER PUBLIK
 * (push108 lapis 2). PLACEHOLDER-NO-METHOD-BODIES:
 * tanda tangan sama persis dengan aslinya, badan
 * metode asli TIDAK PERNAH di-commit. build.gradle
 * memakai berkas ini HANYA bila set privat
 * (app/src/private/java, dari GitHub Secrets di CI)
 * tidak ada; build dari sumber publik mengembalikan
 * nilai yang membuat verifikasi CookingSave selalu
 * gagal (fail-closed) — berkas save asli tidak bisa
 * dibuka dan segel tidak bisa dihasilkan.
 */
object CookingGearCore {

    /** Hash segel — tidak tersedia di build sumber publik. */
    fun gearHash(data: ByteArray): Int = 0

    /** Lapisan XOR berkas — tidak tersedia; mengembalikan salinan apa adanya. */
    fun xorData(data: ByteArray, mask: ByteArray): ByteArray = data.copyOf()
}
