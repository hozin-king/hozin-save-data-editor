package com.hozinking.tahubulatsavetool

import java.util.Locale

/**
 * Penulis ekspor OBJ (Wavefront) untuk mesh BUSSID
 * (push102). Formatnya cermin penulis acuan Python
 * `extract.py`: komentar `# MFMesh id=... vertices=...`,
 * baris v/vt/vn dengan %.6f (Locale.US), grup `g submesh<i>`
 * per submesh, dan muka 1-based dalam bentuk v/vt/vn,
 * v//vn, atau v polos mengikuti kelengkapan uv1/normals —
 * persis cabang-cabang di penulis acuan.
 *
 * Koordinat ditulis apa adanya (konvensi Unity: Y-up,
 * left-handed, satuan game), tanpa konversi sumbu — sama
 * seperti hasil ekstraksi acuan.
 */
object BussidObj {

    private fun f(v: Float): String = String.format(Locale.US, "%.6f", v)

    /** Menulis satu mesh ke teks OBJ. Array geometri dibaca on-demand dari [source]. */
    fun writeMesh(source: ByteSource, mesh: MeshEntry, out: Appendable) {
        val verts = mesh.vertices?.readFloats(source) ?: FloatArray(0)
        val normals = mesh.normals?.readFloats(source) ?: FloatArray(0)
        val uv1 = mesh.uv1?.readFloats(source) ?: FloatArray(0)
        val nv = verts.size / 3
        out.append("# MFMesh id=").append(mesh.id.toString())
            .append(" vertices=").append(nv.toString()).append('\n')
        var i = 0
        while (i + 2 < verts.size) {
            out.append("v ").append(f(verts[i])).append(' ')
                .append(f(verts[i + 1])).append(' ').append(f(verts[i + 2])).append('\n')
            i += 3
        }
        val hasVt = uv1.size == nv * 2
        val hasVn = normals.size == nv * 3
        if (hasVt) {
            var j = 0
            while (j + 1 < uv1.size) {
                out.append("vt ").append(f(uv1[j])).append(' ').append(f(uv1[j + 1])).append('\n')
                j += 2
            }
        }
        if (hasVn) {
            var k = 0
            while (k + 2 < normals.size) {
                out.append("vn ").append(f(normals[k])).append(' ')
                    .append(f(normals[k + 1])).append(' ').append(f(normals[k + 2])).append('\n')
                k += 3
            }
        }
        for ((si, sub) in mesh.submeshes.withIndex()) {
            out.append("g submesh").append(si.toString()).append('\n')
            val tris = sub.triangles.readInts(source)
            var t = 0
            while (t + 2 < tris.size) {
                val a = tris[t] + 1; val b = tris[t + 1] + 1; val c = tris[t + 2] + 1
                when {
                    hasVt && hasVn -> out.append("f $a/$a/$a $b/$b/$b $c/$c/$c\n")
                    hasVn -> out.append("f $a//$a $b//$b $c//$c\n")
                    else -> out.append("f $a $b $c\n")
                }
                t += 3
            }
        }
    }

    /** Teks OBJ lengkap satu mesh (untuk ekspor per-mesh dari UI). */
    fun meshToObjString(source: ByteSource, mesh: MeshEntry): String {
        val sb = StringBuilder()
        writeMesh(source, mesh, sb)
        return sb.toString()
    }
}
