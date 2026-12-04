package com.hozinking.tahubulatsavetool

import org.json.JSONObject
import org.json.JSONTokener

/**
 * Editor berlabel untuk detail view (murni, tanpa Android).
 *
 * PENGGANTI preview read-only (DILARANG permanen — perintah user
 * 27 Nov 2026): detail view TIDAK LAGI menampilkan blok JSON
 * berlabel read-only di bawah editor, dan TIDAK LAGI menampilkan
 * editor JSON mentah. Sebagai gantinya, nilai entri dipecah jadi
 * satu baris per field: label arti dari [KeyLabels] + nilai yang
 * BISA DIEDIT. Ini EDITOR, bukan preview — nilai yang diedit
 * dipetakan balik ke key obfuscate aslinya saat simpan.
 *
 * - Satu baris per field: label tampil, nilai diedit sebagai teks
 * JSON (angka/boolean/null/string ber-kutip — sama seperti
 * editor mentah dulu, jadi validasi [SaveEntry.isValidJsonValue]
 * tetap berlaku per field).
 * - Objek/array nested bisa dibuka (expandable di UI); key yang
 * tidak diketahui tetap bisa diedit pakai key mentahnya.
 * - Teks nilai mentah dipertahankan apa adanya (lewat
 * [SaveFile.splitTopLevel]/[SaveFile.splitTopLevelArray]) supaya
 * field yang tidak diedit nilainya tetap sama persis saat simpan
 * ulang; entri yang tidak diedit sama sekali tetap byte-identik
 * karena [SaveFile.toPlainBytes] memakai rawValue apa adanya.
 * - Nilai string yang isinya JSON (mis. field Citampi berisi objek
 * ter-escape) dibuka satu lapis dan dibungkus lagi saat rebuild.
 */
object LabeledEditor {

    /** Satu node nilai: daun (nilai) atau wadah (objek/array). */
    sealed class Node {
        abstract val key: String
        abstract val label: String
    }

    /** Nilai daun: teks JSON mentah (angka/boolean/null/string). */
    class Leaf(
        override val key: String,
        var rawText: String,
        /** True bila nilai ini teks biasa (bukan JSON) — simpan verbatim. */
        val plainText: Boolean = false,
        labelOverride: String? = null,
    ) : Node() {
        override val label: String = labelOverride ?: displayLabel(key)
    }

    /** Objek JSON: anak = field langsungnya. */
    class Obj(
        override val key: String,
        val children: List<Node>,
        /** True bila objek ini aslinya string-JSON terbungkus kutip. */
        val wrapped: Boolean = false,
        labelOverride: String? = null,
    ) : Node() {
        override val label: String = labelOverride ?: displayLabel(key)
    }

    /** Array JSON: anak = item-itemnya. */
    class Arr(
        override val key: String,
        val items: List<Node>,
        /** True bila array ini aslinya string-JSON terbungkus kutip. */
        val wrapped: Boolean = false,
        labelOverride: String? = null,
    ) : Node() {
        override val label: String = labelOverride ?: displayLabel(key)
    }

    /**
 * Label tampil untuk satu key: "Label (key)" bila label diketahui,
 * "key (Arti belum diketahui)" bila belum ada label.
 */
    fun displayLabel(key: String): String {
        val label = KeyLabels.labelFor(key)
        return if (label != null) "$label ($key)" else "$key (Arti belum diketahui)"
    }

    /**
 * Pecah nilai entri jadi tree. Tidak pernah null: bila struktur
 * gagal di-parse, kembalikan satu daun teks biasa (verbatim).
 */
    fun parse(entryKey: String, rawValue: String): Node {
        val t = rawValue.trim()
        if (!SaveEntry.isValidJsonValue(t)) {
            return Leaf(entryKey, rawValue, plainText = true)
        }
        return when {
            t.startsWith("{") -> parseObject(entryKey, t) ?: Leaf(entryKey, rawValue, plainText = true)
            t.startsWith("[") -> parseArray(entryKey, t) ?: Leaf(entryKey, rawValue, plainText = true)
            t.startsWith("\"") -> parseWrapped(entryKey, t) ?: Leaf(entryKey, rawValue)
            else -> Leaf(entryKey, rawValue)
        }
    }

    private fun parseWrapped(entryKey: String, quoted: String): Node? {
        val inner = try {
            JSONTokener(quoted).nextValue() as String
        } catch (e: Exception) {
            return null
        }
        val t = inner.trim()
        return when {
            t.startsWith("{") -> parseObject(entryKey, t, wrapped = true)
            t.startsWith("[") -> parseArray(entryKey, t, wrapped = true)
            else -> null
        }
    }

    private fun parseObject(
        key: String,
        text: String,
        wrapped: Boolean = false,
        labelOverride: String? = null,
    ): Obj? {
        val fields = SaveFile.splitTopLevel(text) ?: return null
        return Obj(key, fields.map { (k, v) -> parseValue(k, v) }, wrapped, labelOverride)
    }

    private fun parseArray(
        key: String,
        text: String,
        wrapped: Boolean = false,
        labelOverride: String? = null,
    ): Arr? {
        val items = SaveFile.splitTopLevelArray(text) ?: return null
        return Arr(key, items.mapIndexed { i, v -> parseValue("", v, itemIndex = i) }, wrapped, labelOverride)
    }

    private fun parseValue(key: String, raw: String, itemIndex: Int = -1): Node {
        val labelOverride = if (itemIndex >= 0) "Item ${itemIndex + 1}" else null
        val t = raw.trim()
        return when {
            t.startsWith("{") -> parseObject(key, t, labelOverride = labelOverride)
                ?: Leaf(key, raw, labelOverride = labelOverride)
            t.startsWith("[") -> parseArray(key, t, labelOverride = labelOverride)
                ?: Leaf(key, raw, labelOverride = labelOverride)
            t.startsWith("\"") -> {
                val inner = try {
                    JSONTokener(t).nextValue() as String
                } catch (e: Exception) {
                    null
                }
                val it = inner?.trim()
                when {
                    it != null && it.startsWith("{") ->
                        parseObject(key, it, wrapped = true, labelOverride = labelOverride)
                            ?: Leaf(key, raw, labelOverride = labelOverride)
                    it != null && it.startsWith("[") ->
                        parseArray(key, it, wrapped = true, labelOverride = labelOverride)
                            ?: Leaf(key, raw, labelOverride = labelOverride)
                    else -> Leaf(key, raw, labelOverride = labelOverride)
                }
            }
            else -> Leaf(key, raw, labelOverride = labelOverride)
        }
    }

    /** Rakit ulang tree jadi teks JSON compact (key obfuscate asli). */
    fun rebuild(node: Node): String {
        return when (node) {
            is Leaf -> node.rawText
            is Obj -> {
                val body = node.children.joinToString(",") { child ->
                    JSONObject.quote(child.key) + ":" + rebuild(child)
                }
                val text = "{$body}"
                if (node.wrapped) JSONObject.quote(text) else text
            }
            is Arr -> {
                val body = node.items.joinToString(",") { rebuild(it) }
                val text = "[$body]"
                if (node.wrapped) JSONObject.quote(text) else text
            }
        }
    }
}
