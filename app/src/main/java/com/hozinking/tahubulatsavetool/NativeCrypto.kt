package com.hozinking.tahubulatsavetool

/**
 * Jembatan JNI ke crypto Rust (libhozincrypto.so).
 *
 * Semua operasi cipher (DES/AES) + System.Random.NET Core jalan di
 * Rust; Kotlin di sini hanya meneruskan byte. Pustaka dimuat hanya
 * dengan nama baku lewat loadLibrary (push75: jalur muat alternatif
 * lewat properti sistem dihapus dari build).
 */
object NativeCrypto {

    init {
        System.loadLibrary("hozincrypto")
    }

    /** DES/ECB/PKCS5 decrypt, atau null bila padding/kunci tidak valid. */
    @JvmStatic
    external fun desDecrypt(key: ByteArray, data: ByteArray): ByteArray?

    /** DES/ECB/PKCS5 encrypt. */
    @JvmStatic
    external fun desEncrypt(key: ByteArray, data: ByteArray): ByteArray?

    /** AES-256-CBC/PKCS7 decrypt, atau null bila padding tidak valid. */
    @JvmStatic
    external fun aesCbcDecrypt(key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray?

    /** AES-256-CBC/PKCS7 encrypt. */
    @JvmStatic
    external fun aesCbcEncrypt(key: ByteArray, iv: ByteArray, data: ByteArray): ByteArray?

    /** 16 posisi IV (1..47, terurut) untuk seed Citampi — replika _getIndiciesMap. */
    @JvmStatic
    external fun citampiIndicies(seed: Int): IntArray

    /** Decrypt file Sniper 3D (.bin FSD1) -> dokumen JSON, atau null bila Guid salah / file rusak. */
    @JvmStatic
    external fun sniperDecrypt(guidHex: String, data: ByteArray): ByteArray?

    /** Encrypt dokumen JSON -> file Sniper 3D (.bin FSD1), atau null bila dokumen tidak valid. */
    @JvmStatic
    external fun sniperEncrypt(guidHex: String, doc: ByteArray, version: Int): ByteArray?
}
