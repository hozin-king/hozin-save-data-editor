package com.hozinking.tahubulatsavetool

/**
 * Dekoder ETC1 murni-Kotlin untuk pratinjau tekstur BUSSID
 * (push102). Port persis dekoder acuan Python
 * ` dengan pemetaan
 * bit yang dipilih empiris di sana dan terverifikasi visual:
 * pindai kolom (p = x*4 + y), bit indeks LSB-first.
 *
 * Keluaran: IntArray piksel terkemas 0xRRGGBB, baris-mayor,
 * ukuran pixelWidth x pixelHeight dari header KTX. Dimensi
 * dibulatkan ke kelipatan 4 (blok ETC1) lalu dipotong.
 */
object BussidEtc1 {

    /** Tabel modifier ETC1 (pasangan small/large per indeks tabel). */
    private val MOD = arrayOf(
        intArrayOf(2, 8), intArrayOf(5, 17), intArrayOf(9, 29), intArrayOf(13, 42),
        intArrayOf(18, 60), intArrayOf(24, 80), intArrayOf(33, 106), intArrayOf(47, 183),
    )

    private fun ext4(v: Int): Int = (v shl 4) or v
    private fun ext5(v: Int): Int = (v shl 3) or (v shr 2)
    private fun sext3(v: Int): Int = if (v >= 4) v - 8 else v
    private fun clamp(v: Int): Int = if (v < 0) 0 else if (v > 255) 255 else v

    /**
 * Mendekode data ETC1 mentah (mip 0) menjadi piksel RGB.
 * [data] mulai tepat di awal data gambar KTX (sesudah
 * field imageSize); panjangnya harus mencakup semua blok.
 */
    fun decodeEtc1Rgb(data: ByteArray, width: Int, height: Int): IntArray {
        val bw = (width + 3) / 4
        val bh = (height + 3) / 4
        val out = IntArray(width * height)
        val nBlocks = bw * bh
        for (bi in 0 until nBlocks) {
            val off = bi * 8
            if (off + 8 > data.size) break
            var b: Long = 0
            for (i in 0 until 8) b = b or ((data[off + i].toLong() and 0xFF) shl (56 - 8 * i))
            val diff = ((b shr 33) and 1L).toInt() == 1
            val flip = ((b shr 32) and 1L).toInt() == 1
            val r1: Int; val g1: Int; val b1: Int
            val r2: Int; val g2: Int; val b2: Int
            if (diff) {
                val r1d5 = ((b shr 59) and 0x1F).toInt()
                val g1d5 = ((b shr 51) and 0x1F).toInt()
                val b1d5 = ((b shr 43) and 0x1F).toInt()
                r1 = ext5(r1d5); g1 = ext5(g1d5); b1 = ext5(b1d5)
                r2 = ext5((r1d5 + sext3(((b shr 56) and 0x7).toInt())) and 0x1F)
                g2 = ext5((g1d5 + sext3(((b shr 48) and 0x7).toInt())) and 0x1F)
                b2 = ext5((b1d5 + sext3(((b shr 40) and 0x7).toInt())) and 0x1F)
            } else {
                r1 = ext4(((b shr 60) and 0xF).toInt()); r2 = ext4(((b shr 56) and 0xF).toInt())
                g1 = ext4(((b shr 52) and 0xF).toInt()); g2 = ext4(((b shr 48) and 0xF).toInt())
                b1 = ext4(((b shr 44) and 0xF).toInt()); b2 = ext4(((b shr 40) and 0xF).toInt())
            }
            val t1 = ((b shr 37) and 0x7).toInt()
            val t2 = ((b shr 34) and 0x7).toInt()
            val low = b and 0xFFFFFFFFL
            val bx = bi % bw
            val by = bi / bw
            for (y in 0 until 4) {
                for (x in 0 until 4) {
                    val p = x * 4 + y // pindai kolom (cermin acuan)
                    val msb = ((low shr (16 + p)) and 1L).toInt()
                    val lsb = ((low shr p) and 1L).toInt()
                    val v = (msb shl 1) or lsb
                    val sub2 = if (flip) y >= 2 else x >= 2
                    val table = if (sub2) t2 else t1
                    val br = if (sub2) r2 else r1
                    val bg = if (sub2) g2 else g1
                    val bb = if (sub2) b2 else b1
                    val small = MOD[table][0]; val large = MOD[table][1]
                    val modif = when (v) {
                        0 -> small
                        1 -> large
                        2 -> -small
                        else -> -large
                    }
                    val px = bx * 4 + x
                    val py = by * 4 + y
                    if (px < width && py < height) {
                        out[py * width + px] =
                            (clamp(br + modif) shl 16) or (clamp(bg + modif) shl 8) or clamp(bb + modif)
                    }
                }
            }
        }
        return out
    }

    /**
 * Mendekode satu [TextureEntry] ETC1 dari berkas mod:
 * membaca byte KTX-nya on-demand lalu mendekode mip 0.
 * Null bila tekstur bukan KTX/ETC1.
 */
    fun decodeTexture(source: ByteSource, entry: TextureEntry): IntArray? {
        val ktx = entry.ktx ?: return null
        if (!ktx.isEtc1) return null
        val bytes = entry.readBytes(source)
        if (bytes.size < ktx.imageDataOffset + ktx.imageSize) return null
        val img = bytes.copyOfRange(ktx.imageDataOffset, ktx.imageDataOffset + ktx.imageSize)
        return decodeEtc1Rgb(img, ktx.pixelWidth, ktx.pixelHeight)
    }

    /**
 * Versi thumbnail: mendekode penuh lalu mengambil sampel
 * kotak terbesar [maxDim] piksel (kotak rata-rata kasar
 * lewat langkah sampel) — cukup untuk pratinjau ≤96px dan
 * tidak menyimpan bitmap penuh lebih lama dari perlu.
 * Mengembalikan (lebar, tinggi, piksel) hasil susut.
 */
    fun decodeThumbnail(source: ByteSource, entry: TextureEntry, maxDim: Int = 96): Triple<Int, Int, IntArray>? {
        val ktx = entry.ktx ?: return null
        val full = decodeTexture(source, entry) ?: return null
        val w = ktx.pixelWidth; val h = ktx.pixelHeight
        if (w <= maxDim && h <= maxDim) return Triple(w, h, full)
        val step = maxOf(1, maxOf(w, h) / maxDim)
        val tw = (w + step - 1) / step
        val th = (h + step - 1) / step
        val out = IntArray(tw * th)
        for (ty in 0 until th) {
            for (tx in 0 until tw) {
                out[ty * tw + tx] = full[(ty * step) * w + tx * step]
            }
        }
        return Triple(tw, th, out)
    }
}
