package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream
import java.nio.charset.CodingErrorAction

/**
 * Editor protobuf GENERIK untuk file.pb SimCity BuildIt
 * SELAIN 0.pb (v1.18.0): 64.pb (metadata login), 65.pb
 * (log analitik), 67.pb (cache key-value), 71.pb (cache
 * teks lokalisasi), 73.pb (kosong).
 *
 * Semua file itu berbungkus sama dengan 0.pb — satu member
 * gzip (protobuf mentah) + trailer 20 byte, TANPA enkripsi
 * (terverifikasi di save asli) — tetapi isinya pesan
 * protobuf biasa, bukan multi-dokumen. Di sini seluruh
 * field diurai rekursif menjadi "daun":
 *
 * - varint (wire 0) -> entri angka, bisa diedit;
 * - bytes yang terbaca sebagai teks UTF-8 tercetak (wire 2)
 * -> entri teks, bisa diedit;
 * - bytes yang terurai bersih sebagai pesan bersarang
 * -> diurai lebih dalam (jalur "f2[0].f1[0]" dst.);
 * - sisanya (biner, fixed32/64, grup) -> entri HANYA LIHAT.
 *
 * Rakit ulang menelusur pohon field: byte tag dan isi
 * field yang tidak diedit disalin apa adanya, sedangkan
 * varint panjang setiap pesan induk dihitung ulang —
 * wajib, karena daun bersarang yang berubah ukuran
 * mengubah panjang semua induknya. Panjang ditulis
 * kanonik (sama dengan tulisan game; terverifikasi
 * byte-identik tanpa edit di semua file asli user).
 *
 * Trailer 20 byte di ujung file adalah segel HMAC-SHA1
 * atas byte member gzip (lihat SimCitySeal) dan
 * game memverifikasinya saat memuat.
 * Sejak v1.27.0 build MENGHITUNG ULANG segel dari
 * member rakitan — kunci (turunan appdata.i3d folder
 * yang sama) wajib ada; tanpa kunci build DITOLAK
 * (fail-closed), karena file tanpa segel baru pasti
 * gagal autentikasi game.
 */
object SimCityPb {

    const val KIND_VARINT = 0
    const val KIND_STRING = 1
    const val KIND_BLOB = 2

    /** Satu daun protobuf: jalur unik + rentang byte di payload. */
    class Leaf(
        val path: String,
        /** Awal nilai (untuk string: awal isi, sesudah varint panjang). */
        val vStart: Int,
        /** Akhir nilai (eksklusif). */
        val vEnd: Int,
        /** Awal kode nilai (untuk string: posisi varint panjang). */
        val encStart: Int,
        val kind: Int,
        /** Nilai awal: desimal untuk varint, teks mentah untuk string, ringkasan untuk blob. */
        val text: String,
    )

    /** Dokumen.pb generik: payload ter-gunzip + trailer + daun. */
    class Doc(
        val payload: ByteArray,
        val trailer: ByteArray,
        val leaves: List<Leaf>,
    )

    /** Field mentah hasil pindai satu tingkat (dengan posisi tag). */
    private class Raw(
        val num: Int,
        val wt: Int,
        val tagStart: Int,
        val vStart: Int,
        val vEnd: Int,
        val encStart: Int,
    )

    /** Pindai field top-level satu pesan; null bila tidak bersih 100%. */
    private fun scanRaw(d: ByteArray): List<Raw>? {
        val out = ArrayList<Raw>()
        var i = 0
        while (i < d.size) {
            val (tag, j) = SimCitySave.readVarint(d, i) ?: return null
            val num = (tag ushr 3).toInt()
            val wt = (tag and 7).toInt()
            if (num <= 0) return null
            when (wt) {
                0 -> {
                    val (_, k) = SimCitySave.readVarint(d, j) ?: return null
                    out.add(Raw(num, wt, i, j, k, j))
                    i = k
                }
                1 -> {
                    if (j + 8 > d.size) return null
                    out.add(Raw(num, wt, i, j, j + 8, j))
                    i = j + 8
                }
                5 -> {
                    if (j + 4 > d.size) return null
                    out.add(Raw(num, wt, i, j, j + 4, j))
                    i = j + 4
                }
                2 -> {
                    val (len, m) = SimCitySave.readVarint(d, j) ?: return null
                    if (len < 0 || m + len > d.size) return null
                    val e = (m + len).toInt()
                    out.add(Raw(num, wt, i, m, e, j))
                    i = e
                }
                3 -> {
                    val e = SimCitySave.skipGroup(d, j) ?: return null
                    out.add(Raw(num, wt, i, j, e, j))
                    i = e
                }
                else -> return null
            }
        }
        return out
    }

    /** True bila byte terbaca sebagai teks UTF-8 tercetak (tab/newline boleh). */
    private fun isPrintableText(b: ByteArray): Boolean {
        val text = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(java.nio.ByteBuffer.wrap(b)).toString()
        } catch (e: Exception) {
            return false
        }
        return text.all { !it.isISOControl() || it == '\n' || it == '\r' || it == '\t' }
    }

    private fun blobText(b: ByteArray): String {
        val hex = b.take(12).joinToString(" ") { "%02x".format(it.toInt() and 0xFF) }
        return if (b.isEmpty()) "⟨kosong⟩" else "⟨${b.size} byte: $hex${if (b.size > 12) " …" else ""}⟩"
    }

    /**
 * Urai [d] (pada offset payload [base]) menjadi daun.
 * Jalur daun: segmen "f<nomor>[<indeks antar saudara
 * bernomor sama>]" dirangkai titik. False bila struktur
 * tidak bersih.
 */
    private fun walk(
        d: ByteArray,
        base: Int,
        prefix: String,
        depth: Int,
        out: ArrayList<Leaf>,
    ): Boolean {
        val fields = scanRaw(d) ?: return false
        val counts = HashMap<Int, Int>()
        for (f in fields) {
            val idx = counts.getOrDefault(f.num, 0)
            counts[f.num] = idx + 1
            val seg = prefix + "f" + f.num + "[" + idx + "]"
            when (f.wt) {
                0 -> {
                    val v = SimCitySave.readVarint(d, f.vStart)?.first ?: return false
                    out.add(
                        Leaf(seg, base + f.vStart, base + f.vEnd, base + f.encStart, KIND_VARINT, v.toString())
                    )
                }
                2 -> {
                    val sub = d.copyOfRange(f.vStart, f.vEnd)
                    if (isPrintableText(sub)) {
                        out.add(
                            Leaf(
                                seg, base + f.vStart, base + f.vEnd, base + f.encStart,
                                KIND_STRING, String(sub, Charsets.UTF_8),
                            )
                        )
                    } else if (depth < 8 && sub.isNotEmpty() && scanRaw(sub) != null) {
                        if (!walk(sub, base + f.vStart, "$seg.", depth + 1, out)) return false
                    } else {
                        out.add(
                            Leaf(seg, base + f.vStart, base + f.vEnd, base + f.encStart, KIND_BLOB, blobText(sub))
                        )
                    }
                }
                else -> {
                    val sub = d.copyOfRange(f.vStart, f.vEnd)
                    out.add(
                        Leaf(seg, base + f.vStart, base + f.vEnd, base + f.encStart, KIND_BLOB, blobText(sub))
                    )
                }
            }
        }
        return true
    }

    /**
 * Parse file.pb SimCity generik (gzip + protobuf +
 * trailer). Null bila bungkus/isi tidak cocok. Payload
 * kosong (73.pb) menghasilkan dokumen tanpa daun.
 */
    fun parse(bytes: ByteArray): Doc? {
        val (payload, trailer) = SimCitySave.splitGzip(bytes) ?: return null
        val leaves = ArrayList<Leaf>()
        if (payload.isNotEmpty() && !walk(payload, 0, "", 0, leaves)) return null
        return Doc(payload, trailer, leaves)
    }

    fun isPbFile(bytes: ByteArray): Boolean = parse(bytes) != null

    /**
 * Rakit ulang satu pesan secara rekursif: tag dan isi
 * field yang tak tersentuh edit disalin apa adanya;
 * varint panjang pesan yang isinya berubah dihitung
 * ulang dari ukuran isi barunya.
 */
    private fun buildMsg(
        d: ByteArray,
        prefix: String,
        depth: Int,
        edits: Map<String, String>,
    ): ByteArray {
        val fields = scanRaw(d)
            ?: throw IllegalStateException("Struktur protobuf berubah saat rakit ulang")
        val out = ByteArrayOutputStream()
        val counts = HashMap<Int, Int>()
        for (f in fields) {
            val idx = counts.getOrDefault(f.num, 0)
            counts[f.num] = idx + 1
            val seg = prefix + "f" + f.num + "[" + idx + "]"
            val edit = edits[seg]
            when {
                f.wt == 0 && edit != null -> {
                    val v = edit.trim().toLongOrNull()
                        ?: throw IllegalStateException("Nilai angka tidak valid untuk $seg: $edit")
                    require(v >= 0) { "Nilai angka tidak boleh negatif ($seg)" }
                    out.write(d, f.tagStart, f.encStart - f.tagStart)
                    out.write(SimCitySave.writeVarint(v))
                }
                f.wt == 2 -> {
                    val sub = d.copyOfRange(f.vStart, f.vEnd)
                    val newContent: ByteArray = when {
                        edit != null && isPrintableText(sub) ->
                            edit.toByteArray(Charsets.UTF_8)
                        depth < 8 && sub.isNotEmpty() && !isPrintableText(sub) &&
                            scanRaw(sub) != null ->
                            buildMsg(sub, "$seg.", depth + 1, edits)
                        else -> sub
                    }
                    out.write(d, f.tagStart, f.encStart - f.tagStart)
                    out.write(SimCitySave.writeVarint(newContent.size.toLong()))
                    out.write(newContent)
                }
                else -> out.write(d, f.tagStart, f.vEnd - f.tagStart)
            }
        }
        return out.toByteArray()
    }

    /**
 * Rakit ulang file dari [doc] dengan [edits] (jalur daun
 * -> teks nilai baru; teks string TANPA quote), lalu
 * segel ulang: trailer = HMAC-SHA1([sealKey], byte
 * member gzip rakitan). [sealKey] wajib ada; null ->
 * IllegalStateException (fail-closed, lihat header).
 */
    fun build(doc: Doc, edits: Map<String, String>, sealKey: ByteArray?): ByteArray {
        val key = sealKey
            ?: throw IllegalStateException(SimCitySeal.KEY_MISSING_MESSAGE)
        val payload = buildMsg(doc.payload, "", 0, edits)
        val member = SimCitySave.gzip(payload)
        return member + SimCitySeal.hmacSha1(key, member)
    }
}
