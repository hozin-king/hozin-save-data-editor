package com.hozinking.tahubulatsavetool

import java.io.File
import java.security.MessageDigest

/**
 * Draf autosave: editan disimpan sebagai draf di penyimpanan internal
 * aplikasi, dikunci ke identitas file sumber (nama + byte asli) dan key
 * entri. Draf tidak pernah menyentuh file asli — satu draf = satu berkas
 * `<key>.draft` di folder draf.
 *
 * Format key: `<sidik file>-<sidik entri>` (SHA-256 heksadesimal).
 * Bagian sidik file dihitung dari nama file + byte asli, sehingga
 * [clearForFile] dapat menghapus seluruh draf milik satu file sumber
 * (semua entri) hanya dengan mencocokkan awalan key.
 */
class DraftStore(private val dir: File) {

    fun save(key: String, text: String) {
        dir.mkdirs()
        draftFile(key).writeText(text, Charsets.UTF_8)
    }

    fun load(key: String): String? {
        val f = draftFile(key)
        return if (f.isFile) f.readText(Charsets.UTF_8) else null
    }

    fun clear(key: String) {
        draftFile(key).delete()
    }

    /** Hapus semua draf milik file sumber (nama + byte asli) ini, entri apa pun. */
    fun clearForFile(fileName: String, content: ByteArray) {
        val prefix = filePart(fileName, content) + SEPARATOR
        dir.listFiles()?.forEach { f ->
            if (f.name.startsWith(prefix) && f.name.endsWith(EXTENSION)) f.delete()
        }
    }

    private fun draftFile(key: String): File = File(dir, key + EXTENSION)

    companion object {
        private const val EXTENSION = ".draft"
        private const val SEPARATOR = "-"

        /** Key draf yang stabil untuk kombinasi file sumber + entri yang sama. */
        fun keyFor(fileName: String, content: ByteArray, entryKey: String): String =
            filePart(fileName, content) + SEPARATOR + sha256Hex(entryKey.toByteArray(Charsets.UTF_8))

        /** Sidik identitas file sumber: nama file + byte asli. */
        private fun filePart(fileName: String, content: ByteArray): String {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(fileName.toByteArray(Charsets.UTF_8))
            md.update(0)
            md.update(content)
            return md.digest().toHexString()
        }

        private fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()

        private fun ByteArray.toHexString(): String =
            joinToString("") { "%02x".format(it) }
    }
}
