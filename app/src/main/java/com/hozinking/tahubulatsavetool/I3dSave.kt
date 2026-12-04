package com.hozinking.tahubulatsavetool

import java.util.zip.Adler32

/**
 * File appdata.i3d SimCity BuildIt (com.ea.game.
 * simcitymobile_row) — token persisten per-instal di
 * folder files game, di samping file *.pb.
 *
 * Format: TIDAK ada enkripsi —
 * wadah integritas sederhana 204 byte:
 *
 * file = [ Adler-32 LE atas payload (4 byte) ]
 * [ payload mentah (200 byte) ]
 *
 * - Penulis: hitung Adler-32 payload,
 * tulis sebagai header u32le, lalu salin payload apa
 * adanya — tidak ada XOR/AES/kompresi di jalur ini.
 * - Pembaca: periksa ukuran == len+4,
 * hitung ulang Adler-32, bandingkan dengan header;
 * tidak cocok -> file ditolak (status error 1001).
 * - Payload[0x40..0x44] = magic fc 2a 3a c9, diperiksa
 * manajer file setiap load.
 *
 * Payload adalah blob acak per-instal yang dibuat
 * sekali saat file pertama kali dibuat — BUKAN data
 * progres (tetap sama di semua snapshot satu instal,
 * dan berbeda antar instal). Karena
 * itu dukungan editor di sini HANYA baca/validasi:
 * semua entri read-only, payload tidak bisa diedit
 * (mengubahnya berisiko game menganggap instal
 * berbeda). Parse fail-closed: ukuran harus tepat
 * 204 byte, Adler-32 wajib cocok, magic wajib ada —
 * selain itu ditolak (null) supaya file lain tidak
 * pernah salah terbuka sebagai appdata.i3d.
 *
 * build menulis ulang header dari payload (payload
 * dipertahankan verbatim), jadi tanpa edit hasilnya
 * byte-identik dengan file asli.
 */
object I3dSave {

    /** Dokumen hasil parse: payload asli file. */
    class Doc(
        /** Nilai Adler-32 tersimpan di header (u32le). */
        val storedAdler: Long,
        /** Payload mentah 200 byte (sesudah header). */
        val payload: ByteArray,
    )

    /** Ukuran file appdata.i3d yang sah, dalam byte. */
    const val FILE_SIZE = 204

    /** Ukuran payload (file tanpa header 4 byte). */
    const val PAYLOAD_SIZE = 200

    /** Offset absolut magic di dalam file (payload 0x40 + header 4). */
    private const val MAGIC_OFFSET = 0x44

    /** Magic di payload[0x40..0x44] (word 0xc93a2afc). */
    private val MAGIC = byteArrayOf(0xfc.toByte(), 0x2a, 0x3a, 0xc9.toByte())

    /** File ini appdata.i3d yang sah? (deteksi konten ketat). */
    fun isI3dFile(bytes: ByteArray): Boolean = parse(bytes) != null

    /**
 * Parse + validasi ketat appdata.i3d. Mengembalikan
 * null bila ukuran bukan tepat 204 byte, Adler-32
 * payload tidak cocok dengan header, atau magic
 * tidak ada di tempatnya (fail-closed).
 */
    fun parse(bytes: ByteArray): Doc? {
        if (bytes.size != FILE_SIZE) return null
        val payload = bytes.copyOfRange(4, FILE_SIZE)
        val stored = u32le(bytes, 0)
        if (adler32(payload) != stored) return null
        for (i in MAGIC.indices) {
            if (bytes[MAGIC_OFFSET + i] != MAGIC[i]) return null
        }
        return Doc(stored, payload)
    }

    /**
 * Rakit ulang file dari dokumen: header ditulis
 * ulang dari payload (Adler-32 dihitung ulang),
 * payload disalin verbatim — byte-identik dengan
 * file asli untuk dokumen hasil parse.
 */
    fun build(doc: Doc): ByteArray {
        val out = ByteArray(FILE_SIZE)
        writeU32le(out, 0, adler32(doc.payload))
        System.arraycopy(doc.payload, 0, out, 4, PAYLOAD_SIZE)
        return out
    }

    /** Adler-32 atas data (sama seperti penulis game). */
    fun adler32(data: ByteArray): Long {
        val a = Adler32()
        a.update(data)
        return a.value
    }

    /** Baca u32 little-endian sebagai Long tak bertanda. */
    private fun u32le(bytes: ByteArray, off: Int): Long =
        (bytes[off].toLong() and 0xFF) or
            ((bytes[off + 1].toLong() and 0xFF) shl 8) or
            ((bytes[off + 2].toLong() and 0xFF) shl 16) or
            ((bytes[off + 3].toLong() and 0xFF) shl 24)

    /** Tulis u32 little-endian dari Long tak bertanda. */
    private fun writeU32le(out: ByteArray, off: Int, value: Long) {
        out[off] = (value and 0xFF).toByte()
        out[off + 1] = ((value shr 8) and 0xFF).toByte()
        out[off + 2] = ((value shr 16) and 0xFF).toByte()
        out[off + 3] = ((value shr 24) and 0xFF).toByte()
    }

    /** Hex huruf kecil tanpa pemisah (gaya entri hex lain). */
    fun bytesToHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(HEX_DIGITS[v shr 4])
            sb.append(HEX_DIGITS[v and 0xF])
        }
        return sb.toString()
    }

    private const val HEX_DIGITS = "0123456789abcdef"
}
