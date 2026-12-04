package com.hozinking.tahubulatsavetool

/**
 * Segel integritas save SimCity BuildIt:
 *
 * - Trailer 20 byte tiap file .pb adalah HMAC-SHA1;
 *  game MEMVERIFIKASI segel ini saat memuat — file
 *  editan yang trailernya tidak dihitung ulang gagal
 *  autentikasi dan ditolak game.
 * - Kunci HMAC diturunkan dari appdata.i3d instal yang
 *  sama oleh vault Rust (badan penurunannya tidak
 *  di-commit — push108 lapis 2; tabel datanya berkas
 *  tertanam sc_tables.bin). deriveKey + hmacSha1
 *  membungkus VaultNative dan kunci turunannya tetap
 *  material berkas pengguna (per-instal), bukan
 *  rahasia app.
 * - Cakupan segel: file N.pb (N != 0) — HMAC atas byte
 *  member gzip persis seperti tersimpan, trailer
 *  ditempel SESUDAH member. File 0.pb — HMAC atas
 *  payload tanpa 20 byte terakhir (header 8 byte ikut
 *  tersegel), trailer adalah 20 byte terakhir payload
 *  itu sendiri (di dalam member gzip).
 *
 * Kunci bersifat per-instal (payload i3d acak dibuat
 * game sekali), jadi appdata.i3d dari instal lain
 * menghasilkan kunci yang salah — verifikasi segel
 * atas file save adalah pemeriksa kecocokannya.
 */
object SimCitySeal {

    /** Ukuran trailer segel (digest SHA-1), dalam byte. */
    const val SEAL_SIZE = 20

    /**
     * Pesan penolakan simpan bila kunci segel tidak
     * tersedia: file SimCity TIDAK PERNAH ditulis tanpa
     * segel baru (fail-closed) — game pasti menolaknya.
     */
    const val KEY_MISSING_MESSAGE: String =
        "Segel tidak bisa dihitung ulang karena appdata.i3d " +
        "tidak ditemukan di folder yang sama \u2014 buka file ini " +
        "lewat Pilih Game (Root) agar appdata.i3d terbaca."

    // 64 tabel penurun kunci segel (16 KB) sejak v1.50.0
    // hanya ada di vault Rust sebagai berkas data
    // tertanam (rust/data/sc_tables.bin); deriveKey
    // dan hmacSha1 di bawah membungkus VaultNative.

    /**
     * Turunkan kunci segel (64 byte) dari isi file
     * appdata.i3d — dihitung di vault Rust
     * (VaultNative.scDeriveKey) dengan validasi
     * format berkas i3d — null bila file tidak sah
     * (fail-closed).
     */
    fun deriveKey(i3dBytes: ByteArray): ByteArray? {
        return VaultNative.scDeriveKey(i3dBytes)
    }

    /** HMAC-SHA1 standar (dihitung di vault Rust). */
    fun hmacSha1(key: ByteArray, data: ByteArray): ByteArray {
        return VaultNative.scHmacSha1(key, data)
    }

    /**
     * Verifikasi segel file save utama (0.pb): trailer
     * internal = HMAC atas payload tanpa 20 byte
     * terakhir, dan TIDAK ada trailer di luar member.
     */
    fun verifyMainSave(bytes: ByteArray, key: ByteArray): Boolean {
        val (payload, outer) = SimCitySave.splitGzip(bytes) ?: return false
        if (outer.isNotEmpty()) return false
        if (payload.size < SEAL_SIZE) return false
        val body = payload.copyOfRange(0, payload.size - SEAL_SIZE)
        val trailer = payload.copyOfRange(payload.size - SEAL_SIZE, payload.size)
        return hmacSha1(key, body).contentEquals(trailer)
    }

    /**
     * Verifikasi segel file.pb lain (N != 0): trailer
     * eksternal 20 byte = HMAC atas byte member gzip
     * persis seperti tersimpan di file.
     */
    fun verifyPbFile(bytes: ByteArray, key: ByteArray): Boolean {
        val (_, trailer) = SimCitySave.splitGzip(bytes) ?: return false
        if (trailer.size != SEAL_SIZE) return false
        val member = bytes.copyOfRange(0, bytes.size - SEAL_SIZE)
        return hmacSha1(key, member).contentEquals(trailer)
    }
}
