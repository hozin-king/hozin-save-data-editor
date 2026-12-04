package com.hozinking.tahubulatsavetool

import java.nio.charset.Charset

/**
 * Save GTA San Andreas MOBILE (Android/iOS) — file GTASAsf*.b.
 *
 * Format biner (terverifikasi dari save asli + dokumentasi
 * format GTASA): rangkaian blok yang masing-masing diawali
 * string "BLOCK" (5 byte), diakhiri padding + checksum 4 byte
 * di ujung file. Checksum = jumlah semua byte sebelumnya
 * mod 2^32 (little-endian) — game menolak save bila tidak
 * cocok, jadi build selalu menghitungnya ulang.
 *
 * Yang didukung editor:
 * - Block 15 (Player data): payload 44 byte diawali dword 0x28.
 *  +0x04 money, +0x10 money tampilan (disinkronkan build),
 *  +0x20 infinite run, +0x21 fast reload, +0x22 fireproof,
 *  +0x24 max armor. Lokasinya dicari lewat signature itu dan
 *  wajib unik + diikuti Block 16 (Stats, 1940 byte) — di luar
 *  pola itu file ditolak (fail-closed).
 * - Block 0: nama save UTF-16LE di +0x04 (field 100 byte).
 * - Block 16: +0x544 char[8] kunci GXT misi terakhir.
 *
 * File ini BUKAN format teks/JSON seperti game lain di aplikasi
 * ini, jadi datanya ditampung sebagai Doc berisi byte asli;
 * build menyalin byte asli, menambal field yang diedit, lalu
 * memperbaiki checksum — byte lain tidak berubah sama sekali.
 */
object GtaSaSave {

    class Doc(
        val bytes: ByteArray,
        /** Offset payload Block 15 (tepat sesudah string "BLOCK"). */
        val block15Offset: Int,
        /** Offset payload Block 16. */
        val block16Offset: Int,
        val saveName: String,
        val lastMission: String,
    ) {
        val money: Int get() = readInt(bytes, block15Offset + 4)
        val infiniteRun: Int get() = bytes[block15Offset + 0x20].toInt() and 0xFF
        val fastReload: Int get() = bytes[block15Offset + 0x21].toInt() and 0xFF
        val fireproof: Int get() = bytes[block15Offset + 0x22].toInt() and 0xFF
        val maxArmor: Int get() = bytes[block15Offset + 0x24].toInt() and 0xFF
    }

    private fun readInt(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8) or
            ((b[off + 2].toInt() and 0xFF) shl 16) or ((b[off + 3].toInt() and 0xFF) shl 24)

    private fun writeInt(b: ByteArray, off: Int, v: Int) {
        b[off] = (v and 0xFF).toByte()
        b[off + 1] = ((v shr 8) and 0xFF).toByte()
        b[off + 2] = ((v shr 16) and 0xFF).toByte()
        b[off + 3] = ((v shr 24) and 0xFF).toByte()
    }

    /** Jumlah semua byte (mod 2^32) — checksum format save ini. */
    fun checksum(data: ByteArray, endExclusive: Int): Int {
        var sum = 0
        for (i in 0 until endExclusive) sum += data[i].toInt() and 0xFF
        return sum
    }

    fun checksumOk(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        return readInt(bytes, bytes.size - 4) == checksum(bytes, bytes.size - 4)
    }

    private fun startsWithBlock(bytes: ByteArray): Boolean {
        if (bytes.size < 5) return false
        val magic = byteArrayOf('B'.code.toByte(), 'L'.code.toByte(), 'O'.code.toByte(), 'C'.code.toByte(), 'K'.code.toByte())
        for (i in 0..4) if (bytes[i] != magic[i]) return false
        return true
    }

    private fun blockMarkers(bytes: ByteArray): List<Int> {
        val out = ArrayList<Int>()
        var i = 0
        val last = bytes.size - 5
        while (i <= last) {
            if (bytes[i] == 'B'.code.toByte() && bytes[i + 1] == 'L'.code.toByte() &&
                bytes[i + 2] == 'O'.code.toByte() && bytes[i + 3] == 'C'.code.toByte() &&
                bytes[i + 4] == 'K'.code.toByte()
            ) {
                out.add(i)
                i += 5
            } else {
                i++
            }
        }
        return out
    }

    /**
     * Parse + validasi save GTA SA mobile. Mengembalikan null
     * bila magic/checksum/signature Block 15 tidak cocok.
     */
    fun parse(bytes: ByteArray): Doc? {
        if (!startsWithBlock(bytes) || !checksumOk(bytes)) return null
        val markers = blockMarkers(bytes)
        var b15Payload = -1
        for ((n, m) in markers.withIndex()) {
            val segEnd = if (n + 1 < markers.size) markers[n + 1] else bytes.size - 4
            if (segEnd - (m + 5) != 44) continue
            if (m + 9 > bytes.size || readInt(bytes, m + 5) != 0x28) continue
            // Block 16 (Stats, 1940 byte) wajib tepat sesudahnya.
            if (n + 1 >= markers.size) continue
            val nextEnd = if (n + 2 < markers.size) markers[n + 2] else bytes.size - 4
            if (nextEnd - (markers[n + 1] + 5) != 1940) continue
            if (b15Payload >= 0) return null // ambigu — fail-closed
            b15Payload = m + 5
        }
        if (b15Payload < 0) return null
        val b16Payload = b15Payload + 44 + 5
        val name = try {
            val raw = bytes.copyOfRange(9, 109)
            val s = String(raw, Charset.forName("UTF-16LE"))
            val nul = s.indexOf('\u0000')
            if (nul >= 0) s.substring(0, nul) else s
        } catch (e: Exception) {
            ""
        }
        val gxt = try {
            val raw = bytes.copyOfRange(b16Payload + 0x544, b16Payload + 0x544 + 8)
            val s = String(raw, Charsets.US_ASCII)
            val nul = s.indexOf('\u0000')
            if (nul >= 0) s.substring(0, nul) else s
        } catch (e: Exception) {
            ""
        }
        return Doc(bytes, b15Payload, b16Payload, name, gxt)
    }

    fun isGtaSaFile(bytes: ByteArray): Boolean = parse(bytes) != null

    /**
     * Salin byte asli, tambal field Block 15, perbaiki checksum.
     * money tampilan (+0x10) disinkronkan ke money. Flag harus
     * 0/1 dan maxArmor 0..255 — di luar itu lempar exception
     * (ditangkap pemanggil sebagai gagal simpan).
     */
    fun build(
        doc: Doc,
        money: Int,
        infiniteRun: Int,
        fastReload: Int,
        fireproof: Int,
        maxArmor: Int,
    ): ByteArray {
        require(infiniteRun == 0 || infiniteRun == 1) { "infiniteRun harus 0/1" }
        require(fastReload == 0 || fastReload == 1) { "fastReload harus 0/1" }
        require(fireproof == 0 || fireproof == 1) { "fireproof harus 0/1" }
        require(maxArmor in 0..255) { "maxArmor harus 0..255" }
        val out = doc.bytes.copyOf()
        val b = doc.block15Offset
        writeInt(out, b + 4, money)
        writeInt(out, b + 0x10, money)
        out[b + 0x20] = infiniteRun.toByte()
        out[b + 0x21] = fastReload.toByte()
        out[b + 0x22] = fireproof.toByte()
        out[b + 0x24] = maxArmor.toByte()
        writeInt(out, out.size - 4, checksum(out, out.size - 4))
        return out
    }
}
