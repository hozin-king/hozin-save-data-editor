package com.hozinking.tahubulatsavetool

/**
 * Crypto save Cinta di Citampi.
 *
 * Skema terverifikasi round-trip terhadap kedua
 * file .sav asli (lihat CitampiCryptoTest).
 *
 * Sejak v1.5.0 cipher + System.Random-nya jalan di Rust
 * (libhozincrypto.so, lihat NativeCrypto) — Kotlin di sini hanya
 * memegang format header dan meneruskan byte.
 *
 * Format.sav:
 * - byte[0] = dictSeed (0xff, konstan di pemanggilan Encode saveHelper)
 * - byte[1..48] = IV AES (16 B) + key AES (32 B) yang dipermutasi via
 * System.Random(dictSeed) — 16 posisi distinct 1..47, posisi di map
 * berisi byte IV, sisanya byte key
 * - byte[49..] = AES-256-CBC, PKCS7, plaintext JSON UTF-8 (array berisi
 * objek {"key":..., "value":...})
 *
 * Key/IV acak per file dan tersimpan di dalam file itu sendiri — TIDAK
 * ADA kunci hardcoded. Simpan ulang memakai key/IV/seed ASLI dari file
 * (header byte 0..48 ditulis ulang identik), jadi file yang tidak
 * diedit hasilnya byte-identik.
 *
 * Jebakan: System.Random di sini memakai seeding.NET Core
 * (SeedArray[55] = 161803398 - |seed|, shuffle 54 iterasi). Varian
 *.NET Framework klasik (SeedArray[0], 55 iterasi) menghasilkan nilai
 * yang SALAH mulai sample ke-3 — jangan dipakai.
 */
object CitampiCrypto {

    /** Hasil decrypt: plaintext + key/IV/seed asli file (untuk encrypt-balik). */
    class Decrypted(
        val plain: ByteArray,
        val key: ByteArray,
        val iv: ByteArray,
        val seed: Int,
    )

    const val HEADER_SIZE = 0x31 // 49 byte: seed + 48 byte IV/key terpermutasi

    /** 16 posisi IV (1..47), terurut naik — replika _getIndiciesMap. */
    internal fun getIndiciesMap(dictSeed: Int): List<Int> {
        return NativeCrypto.citampiIndicies(dictSeed).toList()
    }

    /** True bila nama file adalah save Citampi (.sav, case-insensitive). */
    fun isCitampiFile(fileName: String): Boolean {
        val base = fileName.substringAfterLast('/').substringAfterLast('\\')
        return base.endsWith(".sav", ignoreCase = true)
    }

    /** Decrypt isi file.sav -> plaintext + key/IV/seed, atau null bila gagal. */
    fun decrypt(bytes: ByteArray): Decrypted? {
        if (bytes.size <= 0x30) return null
        return try {
            val seed = bytes[0].toInt() and 0xFF
            val indicies = getIndiciesMap(seed)
            val iv = ByteArray(16)
            val key = ByteArray(32)
            var j = 0
            var k = 0
            for (i in 0 until 0x30) {
                val p = i + 1
                if (j <= 15 && indicies[j] == p) {
                    iv[j] = bytes[1 + i]
                    j++
                } else {
                    key[k] = bytes[1 + i]
                    k++
                }
            }
            val plain = NativeCrypto.aesCbcDecrypt(
                key, iv, bytes.copyOfRange(HEADER_SIZE, bytes.size),
            ) ?: return null
            Decrypted(plain, key, iv, seed)
        } catch (e: Exception) {
            null
        }
    }

    /** Encrypt plaintext -> file.sav utuh (header dibangun dari key/IV/seed). */
    fun encrypt(plain: ByteArray, key: ByteArray, iv: ByteArray, seed: Int): ByteArray? {
        return try {
            val indicies = getIndiciesMap(seed)
            val header = ByteArray(HEADER_SIZE)
            header[0] = seed.toByte()
            var j = 0
            var k = 0
            for (i in 0 until 0x30) {
                val p = i + 1
                if (j <= 15 && indicies[j] == p) {
                    header[1 + i] = iv[j]
                    j++
                } else {
                    header[1 + i] = key[k]
                    k++
                }
            }
            val cipherText = NativeCrypto.aesCbcEncrypt(key, iv, plain) ?: return null
            header + cipherText
        } catch (e: Exception) {
            null
        }
    }
}
