package com.hozinking.tahubulatsavetool

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * Save Dragon Mania Legends (com.gameloft.android.AMAZ.
 * GloftDRLAS) versi patch offline — v1.24.0.
 *
 * Profil pemain game ini server-side; yang tersimpan lokal
 * di no_backup/dml_local/ adalah tangkapan runtime
 * dari memori, formatnya terverifikasi di file asli:
 *
 * state_k3.bin — profil pemain (PlayerSave JSON):
 *  [0]=2 [1..5) u32 BE waktu unix [5]=5 [6..10) u32 BE
 *  panjang stream, lalu zlib JSON. Stream asli user
 *  byte-identik dengan zlib level 6 (default).
 * state_k4.bin — data sesi/server (JSON besar):
 *  [0]=5 [1..5) u32 BE panjang stream, lalu zlib JSON.
 *  Stream asli user byte-identik dengan zlib level 9.
 *
 * build memakai level yang sama per jenis: rakit ulang
 * k4 tanpa edit byte-identik; k3 isi JSON identik (byte
 * waktu unix di header memang berubah mengikuti waktu
 * simpan, sesuai perilaku pack acuan).
 */
object DmlSave {

    const val KIND_K3 = 3
    const val KIND_K4 = 4

    /** Dokumen DML ter-parse: jenis file + teks JSON utuh. */
    class Doc(
        val kind: Int,
        val jsonText: String,
    )

    private fun readU32BE(b: ByteArray, off: Int): Int =
        ((b[off].toInt() and 0xFF) shl 24) or
            ((b[off + 1].toInt() and 0xFF) shl 16) or
            ((b[off + 2].toInt() and 0xFF) shl 8) or
            (b[off + 3].toInt() and 0xFF)

    private fun writeU32BE(out: ByteArrayOutputStream, v: Int) {
        out.write((v ushr 24) and 0xFF)
        out.write((v ushr 16) and 0xFF)
        out.write((v ushr 8) and 0xFF)
        out.write(v and 0xFF)
    }

    private fun inflate(data: ByteArray): ByteArray? {
        val inf = Inflater()
        inf.setInput(data)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        try {
            while (!inf.finished()) {
                val n = inf.inflate(buf)
                if (n == 0) break
                out.write(buf, 0, n)
            }
        } catch (e: Exception) {
            return null
        } finally {
            inf.end()
        }
        return if (inf.finished()) out.toByteArray() else null
    }

    private fun deflate(data: ByteArray, level: Int): ByteArray {
        val def = Deflater(level)
        def.setInput(data)
        def.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (!def.finished()) {
            val n = def.deflate(buf)
            out.write(buf, 0, n)
        }
        def.end()
        return out.toByteArray()
    }

    /** Teks harus JSON valid (objek atau array) — gerbang deteksi. */
    private fun isValidJson(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return false
        return try {
            when {
                t.startsWith("{") -> JSONObject(t)
                t.startsWith("[") -> JSONArray(t)
                else -> return false
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun inflateJson(bytes: ByteArray, off: Int, len: Int): String? {
        if (len < 0 || off + len > bytes.size) return null
        val raw = inflate(bytes.copyOfRange(off, off + len)) ?: return null
        if (!SaveEntry.isValidUtf8(raw)) return null
        val text = String(raw, Charsets.UTF_8)
        return if (isValidJson(text)) text else null
    }

    /**
     * Parse state_k3.bin / state_k4.bin dari isinya (magic
     * byte + stream zlib yang ter-inflate menjadi JSON
     * valid). Null bila tidak cocok.
     */
    fun parse(bytes: ByteArray): Doc? {
        // k3: [2][u32 BE waktu][5][u32 BE panjang][zlib]
        if (bytes.size >= 11 &&
            bytes[0].toInt() == 2 && bytes[5].toInt() == 5
        ) {
            val text = inflateJson(bytes, 10, readU32BE(bytes, 6))
            if (text != null) return Doc(KIND_K3, text)
        }
        // k4: [5][u32 BE panjang][zlib]
        if (bytes.size >= 6 && bytes[0].toInt() == 5) {
            val text = inflateJson(bytes, 5, readU32BE(bytes, 1))
            if (text != null) return Doc(KIND_K4, text)
        }
        return null
    }

    fun isDmlFile(bytes: ByteArray): Boolean = parse(bytes) != null

    /**
     * Pack ulang JSON menjadi file DML sejenis [doc].
     * k3: header waktu unix = waktu simpan (detik ini);
     * level zlib mengikuti encoder asli tiap jenis file.
     */
    fun build(doc: Doc, jsonText: String): ByteArray {
        val data = jsonText.toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        if (doc.kind == KIND_K3) {
            val stream = deflate(data, Deflater.DEFAULT_COMPRESSION)
            out.write(2)
            writeU32BE(out, (System.currentTimeMillis() / 1000).toInt())
            out.write(5)
            writeU32BE(out, stream.size)
            out.write(stream)
        } else {
            val stream = deflate(data, Deflater.BEST_COMPRESSION)
            out.write(5)
            writeU32BE(out, stream.size)
            out.write(stream)
        }
        return out.toByteArray()
    }
}
