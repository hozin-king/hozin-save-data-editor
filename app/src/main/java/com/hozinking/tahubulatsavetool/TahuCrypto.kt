package com.hozinking.tahubulatsavetool

/**
 * Crypto save keluarga Tahu (Tahu Bulat, Food Truck Tahu
 * Bulat, Pocong Outbreak — skema OwnSaveData yang sama:
 * DES/ECB/PKCS5Padding atas JSON, kunci diturunkan dari
 * kata kunci per berkas).
 *
 * Sejak v1.50.0 resolusi nama berkas -> kunci + cipher-nya
 * berjalan di vault Rust (VaultNative.tahuDecrypt /
 * tahuEncrypt menerima NAMA BERKAS dan data; kunci tidak
 * pernah keluar dari.so). Sampai push76 berkas ini masih
 * menyimpan salinan peta nama (daftar nama berkas.own
 * yang dikenal, pemetaan slot Food Truck + Pocong, nama
 * kunci logis) untuk kebutuhan tampilan/validasi — audit
 * black-box ronde 3 menandai peta plaintext itu sebagai
 * jangkar tersisa di DEX.
 *
 * Sejak push77 peta itu PINDAH TOTAL ke vault:
 * [keyNameForFile] kini hanya meneruskan pertanyaan ke
 * VaultNative.tahuResolveKeyName, dan berkas ini tidak
 * memuat satu pun nama berkas save, nama slot, atau nama
 * kunci sebagai literal. Semantik fail-closed identik
 * dengan peta lama (nama tak dikenal -> null di semua
 * jalur; urutan cek Pocong -> Tahu ->.own -> Food Truck
 * dipertahankan di sisi Rust).
 */
object TahuCrypto {

    /**
 * Nama kunci logis untuk berkas ini (dipakai tampilan
 * dan SaveFile.parse), atau null bila nama berkas
 * tidak dikenal. Resolusi dilakukan di vault Rust.
 */
    fun keyNameForFile(fileName: String): String? {
        return VaultNative.tahuResolveKeyName(fileName)
    }

    /**
 * Decrypt seluruh isi berkas menurut NAMA berkas-nya
 * (resolusi kunci di dalam vault Rust), atau null
 * bila nama tidak dikenal / DES gagal.
 */
    fun decryptForFile(fileName: String, cipherBytes: ByteArray): ByteArray? {
        return VaultNative.tahuDecrypt(fileName, cipherBytes)
    }

    /**
 * Encrypt plaintext untuk NAMA berkas (resolusi
 * kunci di dalam vault Rust), atau null bila nama
 * tidak dikenal.
 */
    fun encryptForFile(fileName: String, plainBytes: ByteArray): ByteArray? {
        return VaultNative.tahuEncrypt(fileName, plainBytes)
    }
}
