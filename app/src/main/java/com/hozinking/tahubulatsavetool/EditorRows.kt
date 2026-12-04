package com.hozinking.tahubulatsavetool

import java.util.IdentityHashMap

/**
 * Model baris ratakan editor detail (push94, perintah Kas
 * 3 Des 19:54 WIB) — pengganti pembangunan baris satu-satu ke
 * LinearLayout yang membuat editor entri besar nge-lag.
 *
 * Pohon [LabeledEditor.Node] diratakan menjadi daftar baris
 * (satu baris daun per field + satu baris header per grup
 * objek/array, urutan pre-order persis seperti builder lama
 * DetailActivity.buildNode). Keadaan buka/tutup grup hidup di
 * model ini ([GroupRow.expanded]), dan nilai edit hidup di
 * node daun itu sendiri ([LabeledEditor.Leaf.rawText]) —
 * BUKAN di view. RecyclerView di DetailActivity hanya
 * menggambar baris yang tampil dari [Model.visibleRows] dan
 * menulis ketikan kembali ke node daun, jadi baris yang
 * didaur ulang tidak pernah kehilangan atau menukar nilai.
 *
 * Kelas ini MURNI (tanpa Android) supaya ekuivalensinya
 * dengan perilaku builder lama bisa dibuktikan harness JVM
 * atas save asli.
 */
object EditorRows {

    /** Satu baris editor: daun nilai atau header grup. */
    sealed class Row {
        abstract val node: LabeledEditor.Node

        /** Kedalaman bersarang (0 = anak langsung akar). */
        abstract val depth: Int

        /** Label tampil baris (sama dengan label node). */
        val label: String get() = node.label

        /** Nilai yang bisa dicari: teks daun; kosong untuk grup. */
        abstract val searchValue: String
    }

    /** Baris daun: label + nilai yang bisa diedit. */
    class LeafRow(
        val leaf: LabeledEditor.Leaf,
        override val depth: Int,
    ) : Row() {
        override val node: LabeledEditor.Node get() = leaf
        override val searchValue: String get() = leaf.rawText
    }

    /** Baris header grup (objek/array): label + saklar buka. */
    class GroupRow(
        val group: LabeledEditor.Node,
        override val depth: Int,
        var expanded: Boolean,
    ) : Row() {
        override val node: LabeledEditor.Node get() = group
        override val searchValue: String get() = ""

        /** Anak langsung grup (field/objek/item array). */
        val children: List<LabeledEditor.Node> = when (group) {
            is LabeledEditor.Obj -> group.children
            is LabeledEditor.Arr -> group.items
            else -> emptyList()
        }
    }

    /**
     * Ambang anak grup untuk keadaan awal tertutup — sama
     * dengan builder lama: grup berisi > 10 anak mulai
     * tertutup, sisanya terbuka.
     */
    const val GROUP_AUTO_EXPAND_MAX = 10

    /**
     * Model satu pohon editor. Grup diindeks per node
     * (identitas objek), jadi keadaan buka/tutup bertahan
     * selama pohon yang sama dipakai.
     */
    class Model(val root: LabeledEditor.Node) {

        private val groupByNode = IdentityHashMap<LabeledEditor.Node, GroupRow>()
        private val parentByNode = IdentityHashMap<LabeledEditor.Node, GroupRow>()

        init {
            // Akar TIDAK didaftarkan sebagai baris grup:
            // anak-anaknya adalah baris kedalaman 0 (sama
            // dengan builder lama yang memanggil buildNode
            // per anak akar dengan depth 0). Mendaftarkan
            // akar sebagai grup akan menggeser kedalaman
            // semua grup anak akar menjadi 1 — ketahuan
            // harness ekuivalensi push94.
            when (root) {
                is LabeledEditor.Obj ->
                    for (child in root.children) register(child, null)
                is LabeledEditor.Arr ->
                    for (child in root.items) register(child, null)
                is LabeledEditor.Leaf -> Unit
            }
        }

        private fun register(
            node: LabeledEditor.Node,
            parent: GroupRow?,
        ) {
            if (parent != null) parentByNode[node] = parent
            when (node) {
                is LabeledEditor.Obj -> {
                    val row = GroupRow(
                        node, depthOf(parent),
                        node.children.size <= GROUP_AUTO_EXPAND_MAX,
                    )
                    groupByNode[node] = row
                    for (child in node.children) register(child, row)
                }
                is LabeledEditor.Arr -> {
                    val row = GroupRow(
                        node, depthOf(parent),
                        node.items.size <= GROUP_AUTO_EXPAND_MAX,
                    )
                    groupByNode[node] = row
                    for (child in node.items) register(child, row)
                }
                is LabeledEditor.Leaf -> Unit
            }
        }

        private fun depthOf(parent: GroupRow?): Int =
            if (parent == null) 0 else parent.depth + 1

        /** Baris grup untuk [node] (null bila node daun). */
        fun groupRow(node: LabeledEditor.Node): GroupRow? =
            groupByNode[node]

        /** Grup induk langsung dari [node] (null di akar). */
        fun parentGroup(node: LabeledEditor.Node): GroupRow? =
            parentByNode[node]

        private fun rowFor(node: LabeledEditor.Node, depth: Int): Row =
            groupByNode[node] ?: LeafRow(node as LabeledEditor.Leaf, depth)

        /**
         * Baris yang TAMPIL: pre-order dari akar, menuruni
         * hanya grup yang terbuka. Akar sendiri tidak pernah
         * jadi baris (anak-anaknya yang jadi baris kedalaman
         * 0) — sama dengan builder lama. Akar daun menghasilkan
         * satu baris daun.
         */
        fun visibleRows(): List<Row> {
            val out = ArrayList<Row>()
            fun walk(node: LabeledEditor.Node, depth: Int) {
                val row = rowFor(node, depth)
                out.add(row)
                if (row is GroupRow && row.expanded) {
                    for (child in row.children) walk(child, depth + 1)
                }
            }
            when (root) {
                is LabeledEditor.Obj ->
                    for (child in root.children) walk(child, 0)
                is LabeledEditor.Arr ->
                    for (child in root.items) walk(child, 0)
                is LabeledEditor.Leaf ->
                    out.add(LeafRow(root, 0))
            }
            return out
        }

        /**
         * SEMUA baris (pre-order penuh, abaikan buka/tutup) —
         * basis pencarian: cari menjangkau field di dalam grup
         * tertutup juga, sama seperti perilaku lama sesudah
         * buildAllDeferred.
         */
        fun allRows(): List<Row> {
            val out = ArrayList<Row>()
            fun walk(node: LabeledEditor.Node, depth: Int) {
                val row = rowFor(node, depth)
                out.add(row)
                if (row is GroupRow) {
                    for (child in row.children) walk(child, depth + 1)
                }
            }
            when (root) {
                is LabeledEditor.Obj ->
                    for (child in root.children) walk(child, 0)
                is LabeledEditor.Arr ->
                    for (child in root.items) walk(child, 0)
                is LabeledEditor.Leaf ->
                    out.add(LeafRow(root, 0))
            }
            return out
        }

        /** Semua baris daun dalam urutan tampil penuh. */
        fun allLeaves(): List<LeafRow> =
            allRows().filterIsInstance<LeafRow>()

        /**
         * Buka semua grup leluhur dari [row] supaya baris itu
         * masuk [visibleRows]. True bila ada yang berubah.
         */
        fun expandAncestorsOf(row: Row): Boolean {
            var changed = false
            var g = parentByNode[row.node]
            while (g != null) {
                if (!g.expanded) {
                    g.expanded = true
                    changed = true
                }
                g = parentByNode[g.group]
            }
            return changed
        }

        /** Indeks [row] di [visibleRows] saat ini (-1 bila
         * masih tersembunyi di grup tertutup). */
        fun visibleIndexOf(row: Row): Int =
            visibleRows().indexOfFirst { it.node === row.node }
    }
}
