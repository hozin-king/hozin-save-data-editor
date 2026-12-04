package com.hozinking.tahubulatsavetool

import java.io.File

/**
 * Logika murni penampil BUSSID "Lihat & Ekstrak Mod"
 * (push103, Tahap 1 — baca-saja): pengenalan nama/kepala
 * berkas untuk perutean, daftar sumber pindai, penamaan
 * folder keluaran, dan pembentukan baris tampilan dari
 * lapis semantik inti (BussidMod). Tanpa dependensi
 * Android — pola yang sama dengan PubgPak.kt — supaya
 * bisa diuji harness JVM.
 *
 * Berkas mod TIDAK pernah ditulis di Tahap 1: modul ini
 * hanya membaca + membentuk teks tampilan; penulisan
 * satu-satunya adalah hasil EKSPOR (PNG/KTX/OBJ) ke
 * folder keluaran oleh lapisan UI.
 */
object BussidViewer {

    /** Nama paket game (ASSET_MAP BUSSID 4.7.1). */
    const val PKG = "com.maleo.bussimulatorid"

    const val EKSTENSI_MOD = ".bussidmod"
    const val AKHIRAN_CADANGAN = ".bussidmod.bak"

    /** Folder keluaran ekspor penampil (pola Pak TOOL PUBG). */
    const val FOLDER_KELUARAN = "/storage/emulated/0/Bussid TOOL"

    /** Batas kedalaman pindai rekursif folder sumber. */
    const val BATAS_KEDALAMAN_PINDAI = 4

    /** Batas jumlah berkas kandidat per sumber pindai. */
    const val BATAS_KANDIDAT = 500

    /** Batas baris elemen array / hierarki yang dirender. */
    const val BATAS_RENDER = 500

    /** Nama berkas ini nama mod BUSSID (termasuk cadangan.bak Tahap 2)? */
    fun adalahNamaMod(nama: String): Boolean {
        val n = nama.lowercase()
        return n.endsWith(EKSTENSI_MOD) || n.endsWith(AKHIRAN_CADANGAN)
    }

    /**
 * Saringan kepala NRBF: 17 byte pertama sebuah stream
 * BinaryFormatter selalu record SerializationHeader
 * (tipe 0x00) + rootId i32 + headerId i32 (selalu -1)
 * + versi mayor 1 + versi minor 0. Ini pengenalan ISI
 * lapis pertama untuk perutean pemilih berkas; gerbang
 * sesungguhnya tetap uraian stream 1 di
 * [BussidModFile.parseHeaders] (akar wajib
 * "ModFile+Header").
 */
    fun sniffKepalaNrbf(bytes: ByteArray): Boolean {
        if (bytes.size < 17) return false
        fun i32(o: Int): Int =
            (bytes[o].toInt() and 0xFF) or ((bytes[o + 1].toInt() and 0xFF) shl 8) or
                ((bytes[o + 2].toInt() and 0xFF) shl 16) or ((bytes[o + 3].toInt() and 0xFF) shl 24)
        return bytes[0].toInt() == 0 && i32(5) == -1 && i32(9) == 1 && i32(13) == 0
    }

    /** Satu folder sumber pindai daftar mod. */
    data class SumberMod(
        val label: String,
        val path: String,
        /** True bila folder hanya bisa didaftar lewat root (data aplikasi lain). */
        val lewatRoot: Boolean,
    )

    /**
 * Folder sumber pindai (dikelompokkan per sumber di
 * daftar, pola pengelompokan daftar pak push100):
 * folder bersama BUSSID — string di dalam game sendiri
 * membuktikan folder "/storage/emulated/0/BUSSID" +
 * konsep folder mods-nya (HaveBUSSIDModsFolder) —,
 * folder data game (Android/data, didaftar lewat
 * root), dan folder Unduhan (tempat lazim berkas mod
 * singgah). Pindai bersifat rekursif terbatas; berkas
 * di luar ketiga folder ini tetap bisa dibuka lewat
 * tombol BUKA FILE SAVE (perutean pemilih).
 */
    val SUMBER_PINDAI: List<SumberMod> = listOf(
        SumberMod("Folder BUSSID", "/storage/emulated/0/BUSSID", lewatRoot = false),
        SumberMod(
            "Data game",
            "/storage/emulated/0/Android/data/com.maleo.bussimulatorid",
            lewatRoot = true,
        ),
        SumberMod("Unduhan", "/storage/emulated/0/Download", lewatRoot = false),
    )

    /** Label jenis mod dari header (0 kendaraan, 1 peta). */
    fun jenisLabel(header: ModHeader): String = when (header.type) {
        0 -> "Kendaraan"
        1 -> "Peta"
        else -> "Jenis tidak dikenal (type=${header.type})"
    }

    /** Nama subfolder keluaran satu mod (aman untuk nama folder). */
    fun stemKeluaran(namaBerkas: String): String {
        var s = namaBerkas
        val lower = s.lowercase()
        when {
            lower.endsWith(AKHIRAN_CADANGAN) ->
                s = s.dropLast(AKHIRAN_CADANGAN.length)
            lower.endsWith(EKSTENSI_MOD) ->
                s = s.dropLast(EKSTENSI_MOD.length)
        }
        s = s.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_', '.')
        return s.ifEmpty { "mod" }
    }

    /** Folder keluaran satu mod: Bussid TOOL/<stem>/. */
    fun folderKeluaranMod(namaBerkas: String): File =
        File(FOLDER_KELUARAN, stemKeluaran(namaBerkas))

    /** Nama berkas aman dari nama tekstur/mesh (jatuh ke cadangan bila kosong). */
    fun namaBerkasAman(nama: String?, cadangan: String): String {
        val s = (nama ?: "").replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_', '.')
        return s.ifEmpty { cadangan }
    }

    /** Angka dengan pemisah ribuan gaya Indonesia (133.546). */
    fun fmtAngka(n: Long): String {
        val negatif = n < 0
        val s = kotlin.math.abs(n).toString()
        val sb = StringBuilder()
        for ((i, c) in s.withIndex()) {
            if (i > 0 && (s.length - i) % 3 == 0) sb.append('.')
            sb.append(c)
        }
        return (if (negatif) "-" else "") + sb.toString()
    }

    /** Float apa adanya (tanpa konversi satuan / pembulatan makna). */
    fun fmtFloat(v: Float): String {
        if (v == v.toLong().toFloat() && kotlin.math.abs(v) < 1e15f) {
            return v.toLong().toString()
        }
        return v.toString()
    }

    fun fmtVec3(v: Vec3): String =
        "(${fmtFloat(v.x)}, ${fmtFloat(v.y)}, ${fmtFloat(v.z)})"

    fun fmtVec4(v: Vec4): String =
        "(${fmtFloat(v.x)}, ${fmtFloat(v.y)}, ${fmtFloat(v.z)}, ${fmtFloat(v.w)})"

    /** Teks satu nilai objek generik (isi dictionary / elemen array). */
    fun fmtNilai(v: Any?): String = when (v) {
        null -> "(kosong)"
        is Boolean -> v.toString()
        is Float -> fmtFloat(v)
        is Double -> v.toString()
        is Number -> v.toString()
        is String -> v
        is Vec4 -> fmtVec4(v)
        is PrimArrayInfo -> "array ${v.elemType.name}[${fmtAngka(v.count.toLong())}]"
        is FieldGroup -> "grup bersarang (${v.totalFields} field)"
        is Map<*, *> -> "objek (${v.size} anggota)"
        is List<*> -> "daftar (${v.size} elemen)"
        else -> v.toString()
    }

    /** Ringkasan isi satu grup field: "85 field: 40 float, 12 int, …". */
    fun ringkasanGrup(g: FieldGroup): String {
        val label = linkedMapOf(
            "bools" to "bool", "floats" to "float", "ints" to "int",
            "vectors" to "vektor", "strings" to "teks", "colors" to "warna",
            "enums" to "enum", "objArrays" to "array objek",
            "intArrays" to "array int", "vectorArrays" to "array vektor",
        )
        val bagian = g.subCounts().entries
            .filter { it.value > 0 }
            .map { "${it.value} ${label[it.key] ?: it.key}" }
        return if (bagian.isEmpty()) "grup kosong"
        else "${g.totalFields} field: " + bagian.joinToString(", ")
    }

    /** Satu baris tampilan isi grup field (layar Data Lapangan). */
    sealed class EntriLapangan {
        /** Nilai skalar siap tampil: label = teks. */
        data class Skalar(val label: String, val teks: String) : EntriLapangan()
        /** Array vektor (elemen sudah di ingatan). */
        data class Vektor(val label: String, val nilai: List<Vec4>) : EntriLapangan()
        /** Array int (elemen dibaca on-demand dari sumber lewat info ini). */
        data class IntArrayRef(val label: String, val info: PrimArrayInfo) : EntriLapangan()
        /** Elemen array objek yang sudah berbentuk teks. */
        data class Objek(val label: String, val teks: String) : EntriLapangan()
        /** Grup bersarang (elemen EditableFieldGroup di objArrays). */
        data class Grup(val label: String, val grup: FieldGroup) : EntriLapangan()
    }

    /**
 * Bentuk daftar baris tampilan satu [FieldGroup]:
 * skalar per sub-dictionary (urutan sub mengikuti
 * FieldGroup.subCounts), lalu array sebagai ringkasan
 * yang bisa dibuka, dan grup bersarang dari objArrays.
 */
    fun barisGrup(g: FieldGroup): List<EntriLapangan> {
        val out = ArrayList<EntriLapangan>()
        for ((k, v) in g.bools) out.add(EntriLapangan.Skalar(k, v.toString()))
        for ((k, v) in g.floats) out.add(EntriLapangan.Skalar(k, fmtFloat(v)))
        for ((k, v) in g.ints) out.add(EntriLapangan.Skalar(k, fmtAngka(v.toLong())))
        for ((k, v) in g.vectors) out.add(EntriLapangan.Skalar(k, fmtVec4(v)))
        for ((k, v) in g.strings) out.add(EntriLapangan.Skalar(k, v))
        for ((k, v) in g.colors) out.add(EntriLapangan.Skalar(k, "warna " + fmtVec4(v)))
        for ((k, v) in g.enums) out.add(EntriLapangan.Skalar(k, v))
        for ((k, v) in g.objArrays) {
            v.forEachIndexed { i, el ->
                if (el is FieldGroup) {
                    out.add(EntriLapangan.Grup("$k[$i]", el))
                } else {
                    out.add(EntriLapangan.Objek("$k[$i]", fmtNilai(el)))
                }
            }
        }
        for ((k, v) in g.intArrays) out.add(EntriLapangan.IntArrayRef(k, v))
        for ((k, v) in g.vectorArrays) out.add(EntriLapangan.Vektor(k, v))
        return out
    }

    /** Judul baris daftar untuk satu entri lapangan. */
    fun judulEntri(e: EntriLapangan): String = when (e) {
        is EntriLapangan.Skalar -> e.label
        is EntriLapangan.Vektor -> "${e.label} — array vektor (${fmtAngka(e.nilai.size.toLong())})"
        is EntriLapangan.IntArrayRef ->
            "${e.label} — array int (${fmtAngka(e.info.count.toLong())})"
        is EntriLapangan.Objek -> e.label
        is EntriLapangan.Grup -> "${e.label} — grup bersarang"
    }

    /** Subjudul baris daftar untuk satu entri lapangan. */
    fun subEntri(e: EntriLapangan): String = when (e) {
        is EntriLapangan.Skalar -> e.teks
        is EntriLapangan.Vektor -> "Ketuk untuk rincian elemen"
        is EntriLapangan.IntArrayRef -> "Ketuk untuk rincian elemen"
        is EntriLapangan.Objek -> e.teks
        is EntriLapangan.Grup -> ringkasanGrup(e.grup)
    }

    /** Nama tampil tekstur: nameLCase, "(tanpa nama)" untuk alpha / kosong. */
    fun namaTekstur(e: TextureEntry): String =
        e.name?.takeIf { it.isNotBlank() } ?: "(tanpa nama)"

    /** Subjudul tekstur: dimensi + format + ukuran byte. */
    fun subTekstur(e: TextureEntry): String {
        val jenis = if (e.isAlpha) "alpha" else "warna"
        val format = when {
            e.ktx == null -> "bukan KTX"
            e.ktx.isEtc1 -> "KTX ETC1"
            else -> "KTX (bukan ETC1)"
        }
        val dimensi = if (e.ktx != null) "${e.ktx.pixelWidth}×${e.ktx.pixelHeight}" else "ukuran tidak dikenal"
        return "$jenis • $dimensi • $format • ${PubgPak.formatSize(e.byteLength)}"
    }

    /** Subjudul mesh: verteks / segitiga / submesh. */
    fun subMesh(m: MeshEntry): String =
        "${fmtAngka(m.vertexCount.toLong())} verteks • " +
            "${fmtAngka(m.totalTriangles.toLong())} segitiga • " +
            "${m.submeshes.size} submesh"

    /**
 * Ratakan hierarki gameObject menjadi baris teks
 * indentasi (nama — mesh/material/posisi), dibatasi
 * [BATAS_RENDER] baris; boolean kedua hasil = true
 * bila terpotong.
 */
    fun ratakanHierarki(
        roots: List<GameObjectNode>,
    ): Pair<List<String>, Boolean> {
        val out = ArrayList<String>()
        var terpotong = false
        fun jalan(node: GameObjectNode, kedalaman: Int) {
            if (out.size >= BATAS_RENDER) {
                terpotong = true
                return
            }
            val indent = "  ".repeat(kedalaman)
            val nama = node.name?.takeIf { it.isNotBlank() } ?: "(tanpa nama)"
            val bahan = StringBuilder()
            bahan.append(indent).append(nama)
            bahan.append(" — mesh ").append(node.meshId)
            if (node.materialIds.isNotEmpty()) {
                bahan.append(" • material ")
                    .append(node.materialIds.joinToString(", ", "[", "]"))
            }
            bahan.append(" • ").append(fmtVec3(node.position))
            out.add(bahan.toString())
            for (anak in node.children) jalan(anak, kedalaman + 1)
        }
        for (r in roots) jalan(r, 0)
        return out to terpotong
    }
}
