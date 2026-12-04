package com.hozinking.tahubulatsavetool

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile

/**
 * Inti penampil BUSSID Tahap 1 (push102): parser + penulis
 * ulang berkas `.bussidmod` (kontainer serialisasi NRBF /
 * BinaryFormatter.NET dari framework mod BUSSID).
 *
 * Format TERBUKTI dari bedah berkas nyata : berkas = stream NRBF #1
 * (`ModFile+Header`) + u32 LE panjang sisa + stream-stream
 * NRBF mandiri berikutnya (Header kendaraan/peta, data
 * lapangan VehicleData/MapData, lalu `ModelFile.MFModel`).
 * TIDAK ada enkripsi di lapisan mana pun.
 *
 * Kelas ini SENGAJA murni (hanya kotlin stdlib + java.io)
 * supaya gerbang JVM bisa mengujinya langsung, sama seperti
 * [PubgPak]. Dua lapis:
 *
 * 1. Lapis mentah NRBF ([NrbfStream] + [NrbfRecord]):
 *  pohon record persis seperti tertulis di berkas.
 *  Array primitif TIDAK disalin ke memori — hanya
 *  (offset, jumlah, tipe elemen) yang dicatat; isinya
 *  dibaca dari [ByteSource] saat dibutuhkan saja
 *  (disiplin memori perintah Kas: jangan muat seluruh
 *  tekstur/mesh mod besar sekaligus). Lapis ini bisa
 *  ditulis ulang byte-identik ([BussidModFile.reserialize])
 *  — gerbang round-trip Tahap 1 dan fondasi penulis
 *  Tahap 2.
 *
 * 2. Lapis semantik ([BussidModFile]): header mod, data
 *  lapangan (grup part/material beserta field-fieldnya),
 *  dan tabel model (tekstur/mesh/material/gameObject)
 *  sebagai data kelas Kotlin yang siap ditampilkan UI.
 *  Referensi antar-objek (MemberReference, pola objek
 *  tertunda khas CustomDictionary) diresolusi SETELAH
 *  seluruh stream selesai diurai, sama seperti parser
 *  acuan.
 *
 * Modul ini BACA-SAJA terhadap berkas asal: satu-satunya
 * keluaran tulis adalah hasil [BussidModFile.reserialize]
 * ke buffer baru, bukan ke berkas sumber.
 */

// =====================================================================
// Sumber byte
// =====================================================================

/** Sumber byte acak untuk parser; isi array besar tidak pernah disalin utuh. */
interface ByteSource {
    val size: Long
    /** Membaca tepat [length] byte mulai [offset]; melempar bila di luar berkas. */
    fun read(offset: Long, length: Int): ByteArray
}

/** [ByteSource] dari array di memori (dipakai gerbang JVM dan berkas kecil). */
class ByteArraySource(val bytes: ByteArray) : ByteSource {
    override val size: Long get() = bytes.size.toLong()
    override fun read(offset: Long, length: Int): ByteArray {
        if (offset < 0 || length < 0 || offset + length > bytes.size)
            throw IndexOutOfBoundsException("baca $length byte @ $offset di luar ${bytes.size}")
        return bytes.copyOfRange(offset.toInt(), (offset + length).toInt())
    }
}

/** [ByteSource] dari berkas lewat [RandomAccessFile]; pembacaan disinkronkan. */
class FileSource(val file: File) : ByteSource {
    private val raf = RandomAccessFile(file, "r")
    override val size: Long get() = raf.length()
    @Synchronized
    override fun read(offset: Long, length: Int): ByteArray {
        val out = ByteArray(length)
        raf.seek(offset)
        raf.readFully(out)
        return out
    }
    fun close() = raf.close()
}

// =====================================================================
// Tipe-tipe NRBF
// =====================================================================

/** PrimitiveTypeEnumeration MS-NRBF (nilai = kode di berkas). */
enum class PrimType(val code: Int, val byteSize: Int) {
    BOOLEAN(1, 1), BYTE(2, 1), CHAR(3, 0), DECIMAL(5, 0), DOUBLE(6, 8),
    INT16(7, 2), INT32(8, 4), INT64(9, 8), SBYTE(10, 1), SINGLE(11, 4),
    TIMESPAN(12, 8), DATETIME(13, 8), UINT16(14, 2), UINT32(15, 4),
    UINT64(16, 8), NULL(17, 0), STRING(18, 0);
    companion object {
        fun fromCode(code: Int): PrimType =
            values().firstOrNull { it.code == code }
                ?: throw BussidParseException("kode PrimitiveType tidak dikenal: $code")
    }
}

/** BinaryTypeEnumeration MS-NRBF (nilai = kode di berkas). */
object BinType {
    const val PRIMITIVE = 0
    const val STRING = 1
    const val OBJECT = 2
    const val SYSTEM_CLASS = 3
    const val CLASS = 4
    const val OBJECT_ARRAY = 5
    const val STRING_ARRAY = 6
    const val PRIMITIVE_ARRAY = 7
}

/** Info tipe tambahan sesudah kode BinaryType (sesuai urutan baca parser acuan). */
sealed class TypeInfo {
    data class Prim(val type: PrimType) : TypeInfo()
    data class SysClass(val name: String) : TypeInfo()
    data class Cls(val name: String, val libraryId: Int) : TypeInfo()
    data class PrimArrayOf(val type: PrimType) : TypeInfo()
    object None : TypeInfo()
}

/**
 * Nilai primitif satu anggota. [raw] adalah byte persis
 * seperti di berkas (untuk Char: byte UTF-8 karakternya;
 * untuk Decimal/String-prim: byte isi stringnya tanpa
 * awalan panjang) supaya penulisan ulang byte-identik.
 */
class PrimVal(val type: PrimType, val raw: ByteArray) {
    fun asBoolean(): Boolean = raw[0].toInt() != 0
    fun asByte(): Int = raw[0].toInt() and 0xFF
    fun asSByte(): Int = raw[0].toInt()
    fun asInt16(): Int {
        val v = (raw[0].toInt() and 0xFF) or ((raw[1].toInt() and 0xFF) shl 8)
        return if (v >= 0x8000) v - 0x10000 else v
    }
    fun asUInt16(): Int = (raw[0].toInt() and 0xFF) or ((raw[1].toInt() and 0xFF) shl 8)
    fun asInt32(): Int {
        var v = 0
        for (i in 0..3) v = v or ((raw[i].toInt() and 0xFF) shl (8 * i))
        return v
    }
    fun asUInt32(): Long = asInt32().toLong() and 0xFFFFFFFFL
    fun asInt64(): Long {
        var v = 0L
        for (i in 0..7) v = v or ((raw[i].toLong() and 0xFF) shl (8 * i))
        return v
    }
    fun asFloat(): Float = Float.fromBits(asInt32())
    fun asDouble(): Double = Double.fromBits(asInt64())
    fun asString(): String = String(raw, Charsets.UTF_8)
    override fun toString(): String = when (type) {
        PrimType.BOOLEAN -> asBoolean().toString()
        PrimType.SINGLE -> asFloat().toString()
        PrimType.DOUBLE -> asDouble().toString()
        PrimType.DECIMAL, PrimType.STRING, PrimType.CHAR -> asString()
        PrimType.INT64, PrimType.UINT64, PrimType.TIMESPAN, PrimType.DATETIME -> asInt64().toString()
        PrimType.UINT32 -> asUInt32().toString()
        else -> asInt32().toString()
    }
}

/** Skema kelas: nama + daftar anggota + tipe, sesuai urutan di berkas. */
class ClassSchema(
    val name: String,
    val memberNames: List<String>,
    val binaryTypes: IntArray,
    val typeInfos: List<TypeInfo>,
    /** LibraryId untuk record Class* (5); null untuk SystemClass* (4) dan skema pakai-ulang. */
    val libraryId: Int?,
)

/** Nilai satu anggota kelas: primitif sebaris atau record anak. */
sealed class NrbfValue {
    data class Prim(val value: PrimVal) : NrbfValue()
    data class Rec(val record: NrbfRecord) : NrbfValue()
}

/** Deskriptor array primitif: isi TIDAK disalin; baca lewat [ByteSource] saat perlu. */
class PrimArrayInfo(
    val objectId: Int,
    /** Offset absolut awal data elemen di berkas. */
    val dataOffset: Long,
    /** Jumlah elemen. */
    val count: Int,
    val elemType: PrimType,
) {
    val byteLength: Long get() = count.toLong() * elemType.byteSize
    fun readBytes(source: ByteSource): ByteArray = source.read(dataOffset, byteLength.toInt())
    fun readInts(source: ByteSource): IntArray {
        val b = readBytes(source)
        val out = IntArray(count)
        var p = 0
        for (i in 0 until count) {
            out[i] = (b[p].toInt() and 0xFF) or ((b[p + 1].toInt() and 0xFF) shl 8) or
                ((b[p + 2].toInt() and 0xFF) shl 16) or ((b[p + 3].toInt() and 0xFF) shl 24)
            p += 4
        }
        return out
    }
    fun readFloats(source: ByteSource): FloatArray {
        val ints = readInts(source)
        return FloatArray(count) { Float.fromBits(ints[it]) }
    }
    override fun toString(): String = "${elemType.name}[$count] @$dataOffset"
}

/** Satu record NRBF di pohon mentah. [start] = offset absolut record di berkas. */
sealed class NrbfRecord {
    abstract val start: Long

    data class Header(
        override val start: Long, val rootId: Int, val headerId: Int,
        val majorVersion: Int, val minorVersion: Int,
    ) : NrbfRecord()

    data class Library(
        override val start: Long, val libraryId: Int, val name: String,
    ) : NrbfRecord()

    /** Record 4/5: kelas dengan skema lengkap tertulis di berkas. */
    data class ClassWithTypes(
        override val start: Long, val recordType: Int, val objectId: Int,
        val schema: ClassSchema, val members: List<NrbfValue>,
    ) : NrbfRecord()

    /** Record 2/3: kelas dengan skema pakai-ulang menurut nama (tanpa info tipe di berkas). */
    data class ClassWithMembers(
        override val start: Long, val recordType: Int, val objectId: Int,
        val schema: ClassSchema, val members: List<NrbfValue>,
    ) : NrbfRecord()

    /** Record 1: kelas yang skemanya sudah didefinisikan record lain (metadataId). */
    data class ClassWithId(
        override val start: Long, val objectId: Int, val metadataId: Int,
        val schema: ClassSchema, val members: List<NrbfValue>,
    ) : NrbfRecord()

    data class ObjectString(
        override val start: Long, val objectId: Int, val value: String,
    ) : NrbfRecord()

    /** Record 7: BinaryArray. Untuk elemen primitif, [primArray] terisi dan [elements] kosong. */
    data class BinaryArrayRec(
        override val start: Long, val objectId: Int, val arrayType: Int,
        val lengths: IntArray, val lowerBounds: IntArray?,
        val elemBinaryType: Int, val elemInfo: TypeInfo,
        val primArray: PrimArrayInfo?, val elements: List<NrbfRecord>,
    ) : NrbfRecord()

    /** Record 15: ArraySinglePrimitive. */
    data class SinglePrimArrayRec(
        override val start: Long, val info: PrimArrayInfo,
    ) : NrbfRecord()

    /** Record 16/17: ArraySingleObject / ArraySingleString. */
    data class SingleObjectArrayRec(
        override val start: Long, val recordType: Int, val objectId: Int,
        val elements: List<NrbfRecord>,
    ) : NrbfRecord()

    data class MemberPrimTyped(
        override val start: Long, val value: PrimVal,
    ) : NrbfRecord()

    data class MemberRef(
        override val start: Long, val refId: Int,
    ) : NrbfRecord()

    data class ObjectNull(override val start: Long) : NrbfRecord()

    /** Record 13 (u8) / 14 (i32): rentetan null terkompaksi. */
    data class NullMultiple(
        override val start: Long, val recordType: Int, val count: Int,
    ) : NrbfRecord()

    data class MessageEnd(override val start: Long) : NrbfRecord()
}

class BussidParseException(message: String) : Exception(message)

/** Satu stream NRBF utuh: daftar record + registri objek/skema stream itu sendiri. */
class NrbfStream(
    val index: Int,
    /** Offset absolut awal stream di berkas. */
    val start: Long,
    /** Offset absolut sesudah MessageEnd (== awal potongan berikutnya). */
    val end: Long,
    val records: List<NrbfRecord>,
    /** objectId -> nilai (ClassWithTypes/ClassWithId/ObjectString/array) untuk resolusi ref. */
    val objects: Map<Int, NrbfRecord>,
    /** metadataId -> skema, untuk ClassWithId. */
    val classes: Map<Int, ClassSchema>,
) {
    val length: Long get() = end - start
    /** Record akar: record pertama yang bukan Header/Library (pola parser acuan). */
    val root: NrbfRecord? = records.firstOrNull {
        it !is NrbfRecord.Header && it !is NrbfRecord.Library && it !is NrbfRecord.MessageEnd
    }
}

// =====================================================================
// Pembaca NRBF (cermin nrbf_full.py yang terbukti)
// =====================================================================

/**
 * Pembaca sekuensial satu stream NRBF di atas [ByteSource].
 * Semantik mengikuti parser acuan Python baris demi baris,
 * termasuk quirk yang terbukti di berkas nyata:
 * - record SystemClassWithMembersAndTypes (4) TIDAK punya
 *  LibraryId; hanya ClassWithMembersAndTypes (5) yang punya.
 * - record ClassWithMembers (2/3) memakai ulang skema menurut
 *  NAMA kelas (kecocokan pertama yang terlihat di stream).
 * - objek dictionary besar muncul sebagai MemberReference di
 *  akar dan record objeknya menyusul sebagai record lepas
 *  di stream yang sama (objek tertunda) — registri stream
 *  menampung semuanya; resolusi terjadi sesudah parse.
 */
private class NrbfReader(
    private val source: ByteSource,
    startAt: Long,
) {
    var pos: Long = startAt
        private set
    val classes = LinkedHashMap<Int, ClassSchema>()
    val objects = LinkedHashMap<Int, NrbfRecord>()
    private val schemasSeen = ArrayList<ClassSchema>()

    private fun rd(n: Int): ByteArray {
        val b = source.read(pos, n)
        pos += n
        return b
    }
    private fun u8(): Int = rd(1)[0].toInt() and 0xFF
    private fun i32(): Int {
        val b = rd(4)
        return (b[0].toInt() and 0xFF) or ((b[1].toInt() and 0xFF) shl 8) or
            ((b[2].toInt() and 0xFF) shl 16) or ((b[3].toInt() and 0xFF) shl 24)
    }
    private fun varint(): Int {
        var r = 0; var s = 0
        while (true) {
            val b = u8(); r = r or ((b and 0x7F) shl s); s += 7
            if (b and 0x80 == 0) return r
        }
    }
    private fun lpstr(): String {
        val n = varint()
        return String(rd(n), Charsets.UTF_8)
    }

    /** Membaca satu nilai primitif; byte mentahnya dipertahankan utuh di [PrimVal.raw]. */
    private fun readPrim(type: PrimType): PrimVal {
        return when (type) {
            PrimType.CHAR -> {
                // NRBF menulis Char sebagai karakter UTF-8 (1-3 byte), cermin parser acuan.
                val b0 = u8()
                val raw = when {
                    b0 < 0x80 -> byteArrayOf(b0.toByte())
                    b0 and 0xE0 == 0xC0 -> byteArrayOf(b0.toByte(), u8().toByte())
                    else -> byteArrayOf(b0.toByte(), u8().toByte(), u8().toByte())
                }
                PrimVal(type, raw)
            }
            PrimType.DECIMAL, PrimType.STRING -> {
                val n = varint()
                PrimVal(type, rd(n))
            }
            PrimType.NULL -> PrimVal(type, ByteArray(0))
            else -> PrimVal(type, rd(type.byteSize))
        }
    }

    private fun readTypeInfo(binaryType: Int): TypeInfo = when (binaryType) {
        BinType.PRIMITIVE -> TypeInfo.Prim(PrimType.fromCode(u8()))
        BinType.SYSTEM_CLASS -> TypeInfo.SysClass(lpstr())
        BinType.CLASS -> TypeInfo.Cls(lpstr(), i32())
        BinType.PRIMITIVE_ARRAY -> TypeInfo.PrimArrayOf(PrimType.fromCode(u8()))
        else -> TypeInfo.None
    }

    private fun parseValue(binaryType: Int, info: TypeInfo): NrbfValue {
        return if (binaryType == BinType.PRIMITIVE) {
            NrbfValue.Prim(readPrim((info as TypeInfo.Prim).type))
        } else {
            NrbfValue.Rec(parseRecord())
        }
    }

    private fun parseClassBody(
        start: Long, recordType: Int, objectId: Int, name: String, withTypes: Boolean,
    ): NrbfRecord {
        val count = i32()
        val names = List(count) { lpstr() }
        val schema: ClassSchema
        if (withTypes) {
            val btypes = IntArray(count) { u8() }
            val infos = List(count) { readTypeInfo(btypes[it]) }
            val libId = if (recordType == 5) i32() else null
            schema = ClassSchema(name, names, btypes, infos, libId)
        } else {
            val prev = schemasSeen.firstOrNull { it.name == name }
                ?: throw BussidParseException(
                    "ClassWithMembers untuk kelas yang belum terlihat: $name @ $pos")
            schema = ClassSchema(name, names, prev.binaryTypes, prev.typeInfos, prev.libraryId)
        }
        classes[objectId] = schema
        schemasSeen.add(schema)
        val members = ArrayList<NrbfValue>(count)
        val rec: NrbfRecord = if (withTypes) {
            NrbfRecord.ClassWithTypes(start, recordType, objectId, schema, members)
        } else {
            NrbfRecord.ClassWithMembers(start, recordType, objectId, schema, members)
        }
        objects[objectId] = rec
        for (i in 0 until count) members.add(parseValue(schema.binaryTypes[i], schema.typeInfos[i]))
        return rec
    }

    fun parseRecord(): NrbfRecord {
        val start = pos
        return when (val rt = u8()) {
            0 -> NrbfRecord.Header(start, i32(), i32(), i32(), i32())
            12 -> NrbfRecord.Library(start, i32(), lpstr())
            4, 5 -> {
                val oid = i32(); val name = lpstr()
                parseClassBody(start, rt, oid, name, withTypes = true)
            }
            2, 3 -> {
                val oid = i32(); val name = lpstr()
                parseClassBody(start, rt, oid, name, withTypes = false)
            }
            1 -> {
                val oid = i32(); val mid = i32()
                val schema = classes[mid]
                    ?: throw BussidParseException("ClassWithId ke metadata tak dikenal $mid @ $start")
                val members = ArrayList<NrbfValue>(schema.memberNames.size)
                val rec = NrbfRecord.ClassWithId(start, oid, mid, schema, members)
                objects[oid] = rec
                for (i in schema.memberNames.indices)
                    members.add(parseValue(schema.binaryTypes[i], schema.typeInfos[i]))
                rec
            }
            6 -> {
                val oid = i32(); val s = lpstr()
                val rec = NrbfRecord.ObjectString(start, oid, s)
                objects[oid] = rec
                rec
            }
            7 -> parseBinaryArray(start)
            15 -> {
                val oid = i32(); val n = i32(); val et = PrimType.fromCode(u8())
                val info = PrimArrayInfo(oid, pos, n, et)
                pos += info.byteLength
                val rec = NrbfRecord.SinglePrimArrayRec(start, info)
                objects[oid] = rec
                rec
            }
            16, 17 -> {
                val oid = i32(); val n = i32()
                val elements = ArrayList<NrbfRecord>(n)
                val rec = NrbfRecord.SingleObjectArrayRec(start, rt, oid, elements)
                objects[oid] = rec
                repeat(n) { elements.add(parseRecord()) }
                rec
            }
            8 -> NrbfRecord.MemberPrimTyped(start, readPrim(PrimType.fromCode(u8())))
            9 -> NrbfRecord.MemberRef(start, i32())
            10 -> NrbfRecord.ObjectNull(start)
            13 -> NrbfRecord.NullMultiple(start, rt, u8())
            14 -> NrbfRecord.NullMultiple(start, rt, i32())
            11 -> NrbfRecord.MessageEnd(start)
            else -> throw BussidParseException("tipe record tidak dikenal $rt @ $start")
        }
    }

    private fun parseBinaryArray(start: Long): NrbfRecord {
        val oid = i32(); val atype = u8(); val rank = i32()
        val lengths = IntArray(rank) { i32() }
        val lowerBounds = if (atype in 3..5) IntArray(rank) { i32() } else null
        val bt = u8()
        var total = 1L
        for (l in lengths) total *= l
        if (total > Int.MAX_VALUE) throw BussidParseException("BinaryArray terlalu besar @ $start")
        if (bt == BinType.PRIMITIVE) {
            val et = PrimType.fromCode(u8())
            val info = PrimArrayInfo(oid, pos, total.toInt(), et)
            pos += info.byteLength
            val rec = NrbfRecord.BinaryArrayRec(
                start, oid, atype, lengths, lowerBounds, bt, TypeInfo.Prim(et), info, emptyList())
            objects[oid] = rec
            return rec
        }
        val info: TypeInfo = when (bt) {
            BinType.SYSTEM_CLASS -> TypeInfo.SysClass(lpstr())
            BinType.CLASS -> TypeInfo.Cls(lpstr(), i32())
            else -> TypeInfo.None
        }
        val elements = ArrayList<NrbfRecord>()
        val rec = NrbfRecord.BinaryArrayRec(
            start, oid, atype, lengths, lowerBounds, bt, info, null, elements)
        objects[oid] = rec
        repeat(total.toInt()) { elements.add(parseRecord()) }
        return rec
    }

    /** Mengurai stream sampai MessageEnd; mengembalikan stream + posisi akhir. */
    fun parseStream(index: Int): NrbfStream {
        val start = pos
        val records = ArrayList<NrbfRecord>()
        while (true) {
            val r = parseRecord()
            records.add(r)
            if (r is NrbfRecord.MessageEnd) break
        }
        return NrbfStream(index, start, pos, records, objects, classes)
    }
}

// =====================================================================
// Penulis NRBF (kebalikan persis pembaca; gerbang round-trip)
// =====================================================================

/** Penulis byte sekuensial untuk serialisasi ulang. */
private class NrbfWriter(private val source: ByteSource) {
    private val out = ByteArrayOutputStream()
    fun bytes(): ByteArray = out.toByteArray()
    fun u8(v: Int) { out.write(v and 0xFF) }
    fun i32(v: Int) {
        out.write(v and 0xFF); out.write((v shr 8) and 0xFF)
        out.write((v shr 16) and 0xFF); out.write((v shr 24) and 0xFF)
    }
    fun varint(v: Int) {
        var x = v
        while (true) {
            val b = x and 0x7F
            x = x ushr 7
            if (x == 0) { out.write(b); return }
            out.write(b or 0x80)
        }
    }
    fun raw(b: ByteArray) { out.write(b) }
    fun lpstr(s: String) {
        val b = s.toByteArray(Charsets.UTF_8)
        varint(b.size); raw(b)
    }
    fun prim(v: PrimVal) {
        when (v.type) {
            PrimType.DECIMAL, PrimType.STRING -> { varint(v.raw.size); raw(v.raw) }
            else -> raw(v.raw)
        }
    }
    fun typeInfo(info: TypeInfo) {
        when (info) {
            is TypeInfo.Prim -> u8(info.type.code)
            is TypeInfo.SysClass -> lpstr(info.name)
            is TypeInfo.Cls -> { lpstr(info.name); i32(info.libraryId) }
            is TypeInfo.PrimArrayOf -> u8(info.type.code)
            TypeInfo.None -> {}
        }
    }
    fun value(v: NrbfValue) {
        when (v) {
            is NrbfValue.Prim -> prim(v.value)
            is NrbfValue.Rec -> record(v.record)
        }
    }
    fun record(r: NrbfRecord) {
        when (r) {
            is NrbfRecord.Header -> {
                u8(0); i32(r.rootId); i32(r.headerId); i32(r.majorVersion); i32(r.minorVersion)
            }
            is NrbfRecord.Library -> { u8(12); i32(r.libraryId); lpstr(r.name) }
            is NrbfRecord.ClassWithTypes -> {
                u8(r.recordType); i32(r.objectId); lpstr(r.schema.name)
                i32(r.schema.memberNames.size)
                for (n in r.schema.memberNames) lpstr(n)
                for (bt in r.schema.binaryTypes) u8(bt)
                for (info in r.schema.typeInfos) typeInfo(info)
                if (r.recordType == 5) i32(r.schema.libraryId ?: 0)
                for (m in r.members) value(m)
            }
            is NrbfRecord.ClassWithMembers -> {
                u8(r.recordType); i32(r.objectId); lpstr(r.schema.name)
                i32(r.schema.memberNames.size)
                for (n in r.schema.memberNames) lpstr(n)
                for (m in r.members) value(m)
            }
            is NrbfRecord.ClassWithId -> {
                u8(1); i32(r.objectId); i32(r.metadataId)
                for (m in r.members) value(m)
            }
            is NrbfRecord.ObjectString -> { u8(6); i32(r.objectId); lpstr(r.value) }
            is NrbfRecord.BinaryArrayRec -> {
                u8(7); i32(r.objectId); u8(r.arrayType); i32(r.lengths.size)
                for (l in r.lengths) i32(l)
                if (r.lowerBounds != null) for (lb in r.lowerBounds) i32(lb)
                u8(r.elemBinaryType)
                val pa = r.primArray
                if (pa != null) {
                    u8(pa.elemType.code)
                    raw(source.read(pa.dataOffset, pa.byteLength.toInt()))
                } else {
                    typeInfo(r.elemInfo)
                    for (e in r.elements) record(e)
                }
            }
            is NrbfRecord.SinglePrimArrayRec -> {
                u8(15); i32(r.info.objectId); i32(r.info.count); u8(r.info.elemType.code)
                raw(source.read(r.info.dataOffset, r.info.byteLength.toInt()))
            }
            is NrbfRecord.SingleObjectArrayRec -> {
                u8(r.recordType); i32(r.objectId); i32(r.elements.size)
                for (e in r.elements) record(e)
            }
            is NrbfRecord.MemberPrimTyped -> { u8(8); u8(r.value.type.code); prim(r.value) }
            is NrbfRecord.MemberRef -> { u8(9); i32(r.refId) }
            is NrbfRecord.ObjectNull -> u8(10)
            is NrbfRecord.NullMultiple -> {
                if (r.recordType == 13) { u8(13); u8(r.count) } else { u8(14); i32(r.count) }
            }
            is NrbfRecord.MessageEnd -> u8(11)
        }
    }
}

// =====================================================================
// Lapis semantik
// =====================================================================

/** Vektor 4 float (dipakai Vector/ColorSerial/MFVector4/rotasi). */
data class Vec4(val x: Float, val y: Float, val z: Float, val w: Float)

/** Vektor 3 float (posisi/skala MFGameObject). */
data class Vec3(val x: Float, val y: Float, val z: Float)

/** Header stream 1 (`ModFile+Header`). type: 0 = kendaraan, 1 = peta. */
data class ModHeader(
    val type: Int,
    val title: String?,
    val description: String?,
    val author: String?,
    val version: Int,
    val hasThumbnail: Boolean,
) {
    val isVehicle: Boolean get() = type == 0
    val isMap: Boolean get() = type == 1
}

/** Stream 2 untuk kendaraan (`ModFile+VehicleHeader`). */
data class VehicleHeader(val name: String?, val version: Int)

/** Stream 2 untuk peta (`ModFile+MapHeader`). */
data class MapHeader(val id: Int, val name: String?, val version: Int)

/**
 * Hasil uraian header-saja (push103): header mod +
 * header kendaraan/peta dari dua stream pertama saja,
 * tanpa FieldData / ModelTables. Dipakai daftar mod
 * penampil supaya murah (lihat
 * [BussidModFile.parseHeaders]).
 */
data class BussidHeaders(
    val header: ModHeader,
    val vehicleHeader: VehicleHeader?,
    val mapHeader: MapHeader?,
)

/**
 * Satu `EditableFieldGroup`: 10 sub-dictionary bertipe.
 * Nilai primitif sudah jadi tipe Kotlin; [objArrays] berisi
 * daftar nilai semantik per elemen (grup bersarang, array
 * primitif sebagai [PrimArrayInfo], atau nilai polos).
 */
class FieldGroup(
    val bools: Map<String, Boolean>,
    val floats: Map<String, Float>,
    val ints: Map<String, Int>,
    val vectors: Map<String, Vec4>,
    val strings: Map<String, String>,
    val colors: Map<String, Vec4>,
    /** Dictionary enum: nilai di berkas adalah NAMA anggota enum (string), mis. "NotUsed". */
    val enums: Map<String, String>,
    val objArrays: Map<String, List<Any?>>,
    val intArrays: Map<String, PrimArrayInfo>,
    val vectorArrays: Map<String, List<Vec4>>,
) {
    /** Jumlah entri per sub-dictionary (ringkasan murah untuk UI). */
    fun subCounts(): Map<String, Int> = linkedMapOf(
        "bools" to bools.size, "floats" to floats.size, "ints" to ints.size,
        "vectors" to vectors.size, "strings" to strings.size, "colors" to colors.size,
        "enums" to enums.size, "objArrays" to objArrays.size,
        "intArrays" to intArrays.size, "vectorArrays" to vectorArrays.size,
    )
    val totalFields: Int get() = subCounts().values.sum()
}

/**
 * Isi stream 3 — bentuknya sama untuk `VehicleData` dan
 * `MapData`: partTypes (nama -> nilai enum), parts dan
 * materials (nama -> grup field). Untuk peta, seksi peta
 * adalah kunci-kunci parts: _MapStartingPoint,
 * _MapEndingPoint, _MapRestorePoints, _MapTrees,
 * _MapObjects, _MapTraffic, _MapTrafficLights, dst.
 */
class FieldData(
    val rootClassName: String,
    val partTypes: Map<String, Int>,
    val parts: Map<String, FieldGroup>,
    val materials: Map<String, FieldGroup>,
)

/** Header KTX 1.1 dari byte tekstur (null bila bukan KTX). */
data class KtxHeader(
    val glType: Int, val glTypeSize: Int, val glFormat: Int,
    val glInternalFormat: Int, val glBaseInternalFormat: Int,
    val pixelWidth: Int, val pixelHeight: Int, val pixelDepth: Int,
    val arrayElements: Int, val faces: Int, val mipLevels: Int,
    val bytesOfKeyValueData: Int,
    /** Offset data gambar mip 0 di dalam array byte tekstur (relatif awal tekstur). */
    val imageDataOffset: Int,
    /** imageSize mip 0 sebagaimana tertulis di berkas KTX. */
    val imageSize: Int,
) {
    val isEtc1: Boolean get() = glInternalFormat == 0x8D64
    companion object {
        val MAGIC = byteArrayOf(
            0xAB.toByte(), 0x4B, 0x54, 0x58, 0x20, 0x31, 0x31, 0xBB.toByte(),
            0x0D, 0x0A, 0x1A, 0x0A)
        /** Mengurai header dari awal array byte tekstur; null bila magic tidak cocok. */
        fun parse(bytes: ByteArray, maxBytes: Int = 68): KtxHeader? {
            if (bytes.size < 68) return null
            for (i in MAGIC.indices) if (bytes[i] != MAGIC[i]) return null
            fun u32(o: Int): Int =
                (bytes[o].toInt() and 0xFF) or ((bytes[o + 1].toInt() and 0xFF) shl 8) or
                    ((bytes[o + 2].toInt() and 0xFF) shl 16) or ((bytes[o + 3].toInt() and 0xFF) shl 24)
            val kv = u32(60)
            val imgOff = 64 + kv
            if (bytes.size < imgOff + 4 && maxBytes < imgOff + 4) return null
            val imgSize = if (bytes.size >= imgOff + 4) u32(imgOff) else 0
            return KtxHeader(
                glType = u32(16), glTypeSize = u32(20), glFormat = u32(24),
                glInternalFormat = u32(28), glBaseInternalFormat = u32(32),
                pixelWidth = u32(36), pixelHeight = u32(40), pixelDepth = u32(44),
                arrayElements = u32(48), faces = u32(52), mipLevels = u32(56),
                bytesOfKeyValueData = kv, imageDataOffset = imgOff + 4, imageSize = imgSize)
        }
    }
}

/** Satu entri tabel tekstur MFModel (warna atau alpha). Isi byte dibaca on-demand. */
class TextureEntry(
    val id: Int,
    val isAlpha: Boolean,
    val formatEnum: Int,
    val name: String?,
    val storeAlpha: Boolean,
    /** Lokasi array byte tekstur (KTX utuh) di berkas mod. */
    val data: PrimArrayInfo,
    /** Header KTX hasil uraian 68 byte pertama; null bila bukan KTX. */
    val ktx: KtxHeader?,
) {
    val width: Int get() = ktx?.pixelWidth ?: -1
    val height: Int get() = ktx?.pixelHeight ?: -1
    val byteLength: Long get() = data.byteLength
    /** Membaca seluruh byte tekstur (hanya saat UI benar-benar menampilkannya). */
    fun readBytes(source: ByteSource): ByteArray = data.readBytes(source)
}

/** Satu entri tabel material MFModel. */
class MaterialEntry(
    val id: Int,
    val name: String?,
    val shaderName: String?,
    val colors: Map<String, Vec4>,
    val floats: Map<String, Float>,
    val vectors: Map<String, Vec4>,
    /** Nama properti shader -> id tekstur. */
    val textureIds: Map<String, Int>,
)

/** Satu submesh: lokasi array segitiga + hitungan. */
class SubmeshEntry(val triangles: PrimArrayInfo) {
    val indexCount: Int get() = triangles.count
    val triangleCount: Int get() = triangles.count / 3
}

/** Satu entri tabel mesh MFModel. Array geometri dibaca on-demand. */
class MeshEntry(
    val id: Int,
    val vertices: PrimArrayInfo?,
    val normals: PrimArrayInfo?,
    val tangents: PrimArrayInfo?,
    val uv1: PrimArrayInfo?,
    val uv2: PrimArrayInfo?,
    val colors: PrimArrayInfo?,
    val submeshes: List<SubmeshEntry>,
) {
    val vertexCount: Int get() = (vertices?.count ?: 0) / 3
    val totalTriangles: Int get() = submeshes.sumOf { it.triangleCount }
    /** Kotak batas (min,max) dari verteks; membaca array verteks dari sumber. */
    fun boundingBox(source: ByteSource): Pair<Vec3, Vec3>? {
        val v = vertices ?: return null
        if (v.count < 3) return null
        val f = v.readFloats(source)
        var mnx = Float.MAX_VALUE; var mny = Float.MAX_VALUE; var mnz = Float.MAX_VALUE
        var mxx = -Float.MAX_VALUE; var mxy = -Float.MAX_VALUE; var mxz = -Float.MAX_VALUE
        var i = 0
        while (i + 2 < f.size) {
            if (f[i] < mnx) mnx = f[i]; if (f[i] > mxx) mxx = f[i]
            if (f[i + 1] < mny) mny = f[i + 1]; if (f[i + 1] > mxy) mxy = f[i + 1]
            if (f[i + 2] < mnz) mnz = f[i + 2]; if (f[i + 2] > mxz) mxz = f[i + 2]
            i += 3
        }
        return Vec3(mnx, mny, mnz) to Vec3(mxx, mxy, mxz)
    }
}

/** Satu node hierarki MFGameObject (anak sudah diresolusi rekursif). */
class GameObjectNode(
    val name: String?,
    val position: Vec3,
    val rotation: Vec4,
    val localScale: Vec3,
    val meshId: Int,
    val materialIds: List<Int>,
    val children: List<GameObjectNode>,
) {
    fun countNodes(): Int = 1 + children.sumOf { it.countNodes() }
}

/** Tabel-tabel stream 4 (`ModelFile.MFModel`). */
class ModelTables(
    val textures: List<TextureEntry>,
    val alphaTextures: List<TextureEntry>,
    val materials: List<MaterialEntry>,
    val meshes: List<MeshEntry>,
    val gameObjectRoots: List<GameObjectNode>,
) {
    val allTextures: List<TextureEntry> get() = textures + alphaTextures
    val totalVertices: Int get() = meshes.sumOf { it.vertexCount }
    val totalTriangles: Int get() = meshes.sumOf { it.totalTriangles }
    val gameObjectCount: Int get() = gameObjectRoots.sumOf { it.countNodes() }
}

// =====================================================================
// Resolusi semantik (sesudah parse, meniru extract.py)
// =====================================================================

/** Konteks resolusi satu stream: registri objek stream itu. */
private class Resolver(private val stream: NrbfStream) {

    /** Menyelesaikan MemberReference berantai ke record tujuannya. */
    fun deref(rec: NrbfRecord?): NrbfRecord? {
        var r = rec
        while (r is NrbfRecord.MemberRef) r = stream.objects[r.refId]
        return r
    }

    fun valueOf(v: NrbfValue?): Any? = when (v) {
        null -> null
        is NrbfValue.Prim -> primToKotlin(v.value)
        is NrbfValue.Rec -> recordToKotlin(v.record)
    }

    fun primToKotlin(p: PrimVal): Any = when (p.type) {
        PrimType.BOOLEAN -> p.asBoolean()
        PrimType.BYTE -> p.asByte()
        PrimType.SBYTE -> p.asSByte()
        PrimType.INT16 -> p.asInt16()
        PrimType.UINT16 -> p.asUInt16()
        PrimType.INT32 -> p.asInt32()
        PrimType.UINT32 -> p.asUInt32()
        PrimType.INT64, PrimType.TIMESPAN, PrimType.DATETIME -> p.asInt64()
        PrimType.UINT64 -> p.asInt64()
        PrimType.SINGLE -> p.asFloat()
        PrimType.DOUBLE -> p.asDouble()
        PrimType.DECIMAL, PrimType.STRING, PrimType.CHAR -> p.asString()
        PrimType.NULL -> Unit
    }

    /** Nilai semantik generik satu record (untuk isi dictionary/array). */
    fun recordToKotlin(rec: NrbfRecord?): Any? {
        return when (val r = deref(rec)) {
            null, is NrbfRecord.ObjectNull -> null
            is NrbfRecord.ObjectString -> r.value
            is NrbfRecord.SinglePrimArrayRec -> r.info
            is NrbfRecord.BinaryArrayRec -> r.primArray ?: expandElements(r.elements)
            is NrbfRecord.SingleObjectArrayRec -> expandElements(r.elements)
            is NrbfRecord.MemberPrimTyped -> primToKotlin(r.value)
            is NrbfRecord.ClassWithTypes -> classToKotlin(r.schema, r.members)
            is NrbfRecord.ClassWithMembers -> classToKotlin(r.schema, r.members)
            is NrbfRecord.ClassWithId -> classToKotlin(r.schema, r.members)
            else -> null
        }
    }

    /** Elemen array objek dengan NullMultiple dikembangkan (pola expand acuan). */
    fun expandElements(elements: List<NrbfRecord>): List<Any?> {
        val out = ArrayList<Any?>()
        for (e in elements) {
            if (e is NrbfRecord.NullMultiple) repeat(e.count) { out.add(null) }
            else out.add(recordToKotlin(e))
        }
        return out
    }

    fun classMembers(rec: NrbfRecord?): Map<String, NrbfValue> {
        val r = deref(rec) ?: return emptyMap()
        val (schema, members) = when (r) {
            is NrbfRecord.ClassWithTypes -> r.schema to r.members
            is NrbfRecord.ClassWithMembers -> r.schema to r.members
            is NrbfRecord.ClassWithId -> r.schema to r.members
            else -> return emptyMap()
        }
        val out = LinkedHashMap<String, NrbfValue>()
        for (i in schema.memberNames.indices) out[schema.memberNames[i]] = members[i]
        return out
    }

    fun classNameOf(rec: NrbfRecord?): String? = when (val r = deref(rec)) {
        is NrbfRecord.ClassWithTypes -> r.schema.name
        is NrbfRecord.ClassWithMembers -> r.schema.name
        is NrbfRecord.ClassWithId -> r.schema.name
        else -> null
    }

    /** Objek kelas -> nilai Kotlin: enum jadi Int, dictionary jadi Map, List jadi List, sisanya Map anggota. */
    fun classToKotlin(schema: ClassSchema, members: List<NrbfValue>): Any {
        val byName = LinkedHashMap<String, NrbfValue>()
        for (i in schema.memberNames.indices) byName[schema.memberNames[i]] = members[i]
        if (schema.memberNames.size == 1 && schema.memberNames[0] == "value__") {
            return valueOf(byName["value__"]) ?: 0
        }
        if (schema.name.contains("CustomDictionary")) {
            val kvps = recordToKotlin((byName["KeyValuePairs"] as? NrbfValue.Rec)?.record)
            val out = LinkedHashMap<Any?, Any?>()
            if (kvps is List<*>) {
                for (e in kvps) {
                    if (e is Map<*, *>) {
                        @Suppress("UNCHECKED_CAST")
                        val kv = e as Map<String, Any?>
                        out[kv["key"]] = kv["value"]
                    }
                }
            }
            return out
        }
        if (schema.name.startsWith("System.Collections.Generic.List")) {
            val items = recordToKotlin((byName["_items"] as? NrbfValue.Rec)?.record)
            val size = (valueOf(byName["_size"]) as? Number)?.toInt() ?: 0
            return if (items is List<*>) items.take(size) else emptyList<Any?>()
        }
        val out = LinkedHashMap<String, Any?>()
        for ((k, v) in byName) out[k] = valueOf(v)
        return out
    }

    /** Dictionary CustomDictionary -> pasangan (kunci, nilai record) tanpa mengonversi nilai. */
    fun dictEntries(rec: NrbfRecord?): List<Pair<Any?, NrbfValue?>> {
        val members = classMembers(rec)
        val kvpValue = (members["KeyValuePairs"] as? NrbfValue.Rec)?.record ?: return emptyList()
        val kvpArray = deref(kvpValue)
        val elements: List<NrbfRecord> = when (kvpArray) {
            is NrbfRecord.BinaryArrayRec -> kvpArray.elements
            is NrbfRecord.SingleObjectArrayRec -> kvpArray.elements
            else -> return emptyList()
        }
        val out = ArrayList<Pair<Any?, NrbfValue?>>()
        for (e in elements) {
            if (e is NrbfRecord.NullMultiple) continue
            val kv = classMembers(e)
            if (kv.isEmpty()) continue
            out.add(valueOf(kv["key"]) to kv["value"])
        }
        return out
    }
}

// =====================================================================
// Berkas mod terurai
// =====================================================================

/**
 * Hasil uraian satu berkas `.bussidmod`: lapis mentah
 * ([streams]) untuk round-trip + lapis semantik untuk UI.
 */
class BussidModFile(
    val source: ByteSource,
    val streams: List<NrbfStream>,
    val header: ModHeader,
    val vehicleHeader: VehicleHeader?,
    val mapHeader: MapHeader?,
    val fieldData: FieldData?,
    val model: ModelTables?,
) {
    /** Offset awal stream 2 dst (== akhir stream 1 + 4 byte awalan u32). */
    val restPrefixOffset: Long = streams.firstOrNull()?.end ?: 0L
    /** Nilai u32 panjang-sisa sebagaimana tertulis di berkas. */
    val restLengthField: Long

    init {
        restLengthField = if (streams.isNotEmpty()) {
            val b = source.read(restPrefixOffset, 4)
            (b[0].toLong() and 0xFF) or ((b[1].toLong() and 0xFF) shl 8) or
                ((b[2].toLong() and 0xFF) shl 16) or ((b[3].toLong() and 0xFF) shl 24)
        } else 0L
    }

    /**
     * Menulis ulang seluruh berkas dari pohon record.
     * Untuk berkas yang terurai penuh, hasilnya byte-identik
     * dengan berkas asal (gerbang round-trip Tahap 1).
     */
    fun reserialize(): ByteArray {
        val w = NrbfWriter(source)
        val first = streams.first()
        for (r in first.records) w.record(r)
        val rest = ByteArrayOutputStream()
        val w2 = NrbfWriter(source)
        for (s in streams.drop(1)) for (r in s.records) w2.record(r)
        val restBytes = w2.bytes()
        rest.write(restBytes)
        val out = ByteArrayOutputStream()
        out.write(w.bytes())
        val n = restBytes.size
        out.write(n and 0xFF); out.write((n shr 8) and 0xFF)
        out.write((n shr 16) and 0xFF); out.write((n shr 24) and 0xFF)
        out.write(rest.toByteArray())
        return out.toByteArray()
    }

    companion object {
        /**
         * Mengurai berkas `.bussidmod` dari [source]: stream 1,
         * awalan u32, lalu stream-stream berikutnya sampai EOF.
         * Melempar [BussidParseException] bila struktur menyimpang.
         */
        fun parse(source: ByteSource): BussidModFile {
            val streams = ArrayList<NrbfStream>()
            val r1 = NrbfReader(source, 0)
            val s1 = r1.parseStream(1)
            streams.add(s1)
            var pos = s1.end + 4
            if (pos > source.size) throw BussidParseException("awalan u32 terpotong @ ${s1.end}")
            var idx = 2
            while (pos < source.size) {
                val r = NrbfReader(source, pos)
                val s = r.parseStream(idx)
                streams.add(s)
                pos = s.end
                idx++
            }
            if (pos != source.size)
                throw BussidParseException("urai berhenti di $pos dari ${source.size}")

            // --- semantik ---
            val res1 = Resolver(s1)
            val headMembers = res1.classMembers(s1.root)
            val header = ModHeader(
                type = (res1.valueOf(headMembers["type"]) as? Number)?.toInt() ?: -1,
                title = res1.valueOf(headMembers["title"]) as? String,
                description = res1.valueOf(headMembers["description"]) as? String,
                author = res1.valueOf(headMembers["author"]) as? String,
                version = (res1.valueOf(headMembers["version"]) as? Number)?.toInt() ?: 0,
                hasThumbnail = headMembers["thumbnail"] is NrbfValue.Rec,
            )
            var vehicleHeader: VehicleHeader? = null
            var mapHeader: MapHeader? = null
            var fieldData: FieldData? = null
            var model: ModelTables? = null
            for (s in streams.drop(1)) {
                val res = Resolver(s)
                when (res.classNameOf(s.root)) {
                    "ModFile+VehicleHeader" -> {
                        val m = res.classMembers(s.root)
                        vehicleHeader = VehicleHeader(
                            res.valueOf(m["name"]) as? String,
                            (res.valueOf(m["version"]) as? Number)?.toInt() ?: 0)
                    }
                    "ModFile+MapHeader" -> {
                        val m = res.classMembers(s.root)
                        mapHeader = MapHeader(
                            (res.valueOf(m["id"]) as? Number)?.toInt() ?: 0,
                            res.valueOf(m["name"]) as? String,
                            (res.valueOf(m["version"]) as? Number)?.toInt() ?: 0)
                    }
                    "VehicleData", "MapData" -> fieldData = buildFieldData(res, s)
                    "ModelFile.MFModel" -> model = buildModel(res, s, source)
                }
            }
            return BussidModFile(source, streams, header, vehicleHeader, mapHeader, fieldData, model)
        }

        /**
         * Uraian HEADER-SAJA untuk daftar mod (push103,
         * pemasangan UI Tahap 1): hanya stream 1 + stream 2
         * yang diurai — FieldData dan MFModel TIDAK disentuh,
         * jadi menampilkan daftar mod tidak membayar biaya
         * uraian model penuh. Semantik header diekstrak
         * dengan kode yang sama persis seperti di [parse]
         * (Resolver + classMembers atas stream yang sama);
         * [parse] sendiri tidak berubah sama sekali.
         *
         * Validasi isi: akar stream 1 WAJIB kelas
         * "ModFile+Header" — berkas NRBF lain (atau bukan
         * NRBF) ditolak dengan [BussidParseException], jadi
         * fungsi ini sekaligus gerbang pengenalan format
         * untuk perutean penampil. Melempar
         * [BussidParseException] juga bila stream 1
         * terpotong / tidak rapat.
         */
        fun parseHeaders(source: ByteSource): BussidHeaders {
            val r1 = NrbfReader(source, 0)
            val s1 = r1.parseStream(1)
            val res1 = Resolver(s1)
            if (res1.classNameOf(s1.root) != "ModFile+Header") {
                throw BussidParseException(
                    "akar stream 1 bukan ModFile+Header: " +
                        (res1.classNameOf(s1.root) ?: "(tanpa nama)"))
            }
            val headMembers = res1.classMembers(s1.root)
            val header = ModHeader(
                type = (res1.valueOf(headMembers["type"]) as? Number)?.toInt() ?: -1,
                title = res1.valueOf(headMembers["title"]) as? String,
                description = res1.valueOf(headMembers["description"]) as? String,
                author = res1.valueOf(headMembers["author"]) as? String,
                version = (res1.valueOf(headMembers["version"]) as? Number)?.toInt() ?: 0,
                hasThumbnail = headMembers["thumbnail"] is NrbfValue.Rec,
            )
            var vehicleHeader: VehicleHeader? = null
            var mapHeader: MapHeader? = null
            val pos2 = s1.end + 4
            if (pos2 < source.size) {
                val s2 = NrbfReader(source, pos2).parseStream(2)
                val res2 = Resolver(s2)
                val m = res2.classMembers(s2.root)
                when (res2.classNameOf(s2.root)) {
                    "ModFile+VehicleHeader" -> vehicleHeader = VehicleHeader(
                        res2.valueOf(m["name"]) as? String,
                        (res2.valueOf(m["version"]) as? Number)?.toInt() ?: 0)
                    "ModFile+MapHeader" -> mapHeader = MapHeader(
                        (res2.valueOf(m["id"]) as? Number)?.toInt() ?: 0,
                        res2.valueOf(m["name"]) as? String,
                        (res2.valueOf(m["version"]) as? Number)?.toInt() ?: 0)
                }
            }
            return BussidHeaders(header, vehicleHeader, mapHeader)
        }

        private fun buildFieldData(res: Resolver, stream: NrbfStream): FieldData {
            val root = res.classMembers(stream.root)
            val rootName = res.classNameOf(stream.root) ?: ""
            fun groupOf(v: NrbfValue?): FieldGroup {
                val m = res.classMembers((v as? NrbfValue.Rec)?.record)
                fun <T> sub(name: String, conv: (Any?) -> T?): Map<String, T> {
                    val out = LinkedHashMap<String, T>()
                    for ((k, vv) in res.dictEntries((m[name] as? NrbfValue.Rec)?.record)) {
                        val key = k as? String ?: continue
                        val converted = conv(res.valueOf(vv))
                        if (converted != null) out[key] = converted
                    }
                    return out
                }
                // objArrays: elemen yang berupa EditableFieldGroup bersarang
                // dibangun jadi FieldGroup beneran dari record mentahnya.
                val objArrMap = LinkedHashMap<String, List<Any?>>()
                for ((k, vv) in res.dictEntries((m["objArrays"] as? NrbfValue.Rec)?.record)) {
                    val key = k as? String ?: continue
                    val elems = res.arrayRecords((vv as? NrbfValue.Rec)?.record)
                    objArrMap[key] = elems.map { el ->
                        if (res.classNameOf(el) == "EditableFieldGroup") groupOf(NrbfValue.Rec(el))
                        else res.recordToKotlin(el)
                    }
                }
                return FieldGroup(
                    bools = sub("bools") { it as? Boolean },
                    floats = sub("floats") { (it as? Number)?.toFloat() },
                    ints = sub("ints") { (it as? Number)?.toInt() },
                    vectors = sub("vectors") { it.toVec4() },
                    strings = sub("strings") { it as? String },
                    colors = sub("colors") { it.toVec4() },
                    enums = sub("enums") { it as? String },
                    objArrays = objArrMap,
                    intArrays = sub("intArrays") { it as? PrimArrayInfo },
                    vectorArrays = sub("vectorArrays") { raw -> raw.toVec4List() },
                )
            }
            val partTypes = LinkedHashMap<String, Int>()
            for ((k, v) in res.dictEntries((root["partTypes"] as? NrbfValue.Rec)?.record)) {
                val key = k as? String ?: continue
                val n = (res.valueOf(v) as? Number)?.toInt()
                if (n != null) partTypes[key] = n
            }
            fun groupMap(name: String): Map<String, FieldGroup> {
                val out = LinkedHashMap<String, FieldGroup>()
                for ((k, v) in res.dictEntries((root[name] as? NrbfValue.Rec)?.record)) {
                    val key = k as? String ?: continue
                    out[key] = groupOf(v)
                }
                return out
            }
            return FieldData(rootName, partTypes, groupMap("parts"), groupMap("materials"))
        }

        private fun buildModel(res: Resolver, stream: NrbfStream, source: ByteSource): ModelTables {
            val root = res.classMembers(stream.root)
            fun texEntries(name: String, isAlpha: Boolean): List<TextureEntry> {
                val out = ArrayList<TextureEntry>()
                for ((k, v) in res.dictEntries((root[name] as? NrbfValue.Rec)?.record)) {
                    val id = (k as? Number)?.toInt() ?: continue
                    val tm = res.classMembers((v as? NrbfValue.Rec)?.record)
                    val dataInfo = (res.valueOf(tm["bytes"]) as? PrimArrayInfo) ?: continue
                    val head = if (dataInfo.byteLength >= 68)
                        KtxHeader.parse(source.read(dataInfo.dataOffset, 68)) else null
                    out.add(TextureEntry(
                        id = id, isAlpha = isAlpha,
                        formatEnum = (res.valueOf(tm["format"]) as? Number)?.toInt() ?: -1,
                        name = res.valueOf(tm["nameLCase"]) as? String,
                        storeAlpha = res.valueOf(tm["storeAlpha"]) as? Boolean ?: false,
                        data = dataInfo, ktx = head))
                }
                return out.sortedBy { it.id }
            }
            fun matEntries(): List<MaterialEntry> {
                val out = ArrayList<MaterialEntry>()
                for ((k, v) in res.dictEntries((root["materials"] as? NrbfValue.Rec)?.record)) {
                    val id = (k as? Number)?.toInt() ?: continue
                    val mm = res.classMembers((v as? NrbfValue.Rec)?.record)
                    fun <T> sub(name: String, conv: (Any?) -> T?): Map<String, T> {
                        val o = LinkedHashMap<String, T>()
                        for ((kk, vv) in res.dictEntries((mm[name] as? NrbfValue.Rec)?.record)) {
                            val key = kk as? String ?: continue
                            val c = conv(res.valueOf(vv))
                            if (c != null) o[key] = c
                        }
                        return o
                    }
                    out.add(MaterialEntry(
                        id = id,
                        name = res.valueOf(mm["name"]) as? String,
                        shaderName = res.valueOf(mm["shaderName"]) as? String,
                        colors = sub("colors") { it.toVec4() },
                        floats = sub("floats") { (it as? Number)?.toFloat() },
                        vectors = sub("vectors") { it.toVec4() },
                        textureIds = sub("textures") { (it as? Number)?.toInt() },
                    ))
                }
                return out.sortedBy { it.id }
            }
            fun meshEntries(): List<MeshEntry> {
                val out = ArrayList<MeshEntry>()
                for ((k, v) in res.dictEntries((root["meshes"] as? NrbfValue.Rec)?.record)) {
                    val id = (k as? Number)?.toInt() ?: continue
                    val mm = res.classMembers((v as? NrbfValue.Rec)?.record)
                    fun arr(name: String): PrimArrayInfo? = res.valueOf(mm[name]) as? PrimArrayInfo
                    val subs = ArrayList<SubmeshEntry>()
                    val subList = res.recordToKotlin((mm["submeshes"] as? NrbfValue.Rec)?.record)
                    if (subList is List<*>) {
                        for (e in subList) {
                            if (e is Map<*, *>) {
                                val tri = e["triangles"] as? PrimArrayInfo
                                if (tri != null) subs.add(SubmeshEntry(tri))
                            }
                        }
                    }
                    out.add(MeshEntry(
                        id, arr("vertices"), arr("normals"), arr("tangents"),
                        arr("uv1"), arr("uv2"), arr("colors"), subs))
                }
                return out.sortedBy { it.id }
            }
            fun goNode(v: NrbfValue?): GameObjectNode? {
                val gm = res.classMembers((v as? NrbfValue.Rec)?.record)
                if (gm.isEmpty()) return null
                val kids = ArrayList<GameObjectNode>()
                // children tersimpan sebagai List<MFGameObject>; anak dibangun
                // langsung dari record mentahnya (bukan nilai terkonversi) supaya
                // hierarkinya bisa direkursi utuh.
                val childRecs = res.arrayRecords((gm["children"] as? NrbfValue.Rec)?.record)
                for (c in childRecs) goNode(NrbfValue.Rec(c))?.let { kids.add(it) }
                val matIds = (res.valueOf(gm["materialsIds"]) as? PrimArrayInfo)
                    ?.let { info -> if (info.elemType == PrimType.INT32) info.readInts(source).toList() else emptyList() }
                    ?: emptyList()
                return GameObjectNode(
                    name = res.valueOf(gm["name"]) as? String,
                    position = res.valueOf(gm["position"]).toVec3(),
                    rotation = res.valueOf(gm["rotation"]).toVec4() ?: Vec4(0f, 0f, 0f, 1f),
                    localScale = res.valueOf(gm["localScale"]).toVec3(),
                    meshId = (res.valueOf(gm["meshId"]) as? Number)?.toInt() ?: 0,
                    materialIds = matIds,
                    children = kids)
            }
            val roots = ArrayList<GameObjectNode>()
            for ((_, v) in res.dictEntries((root["gameObjects"] as? NrbfValue.Rec)?.record)) {
                goNode(v)?.let { roots.add(it) }
            }
            return ModelTables(
                textures = texEntries("textures", isAlpha = false),
                alphaTextures = texEntries("alphaTextures", isAlpha = true),
                materials = matEntries(),
                meshes = meshEntries(),
                gameObjectRoots = roots)
        }
    }
}

/** Map anggota {x,y,z,w} -> [Vec4]; nol bila bentuknya lain. */
private fun Any?.toVec4(): Vec4? {
    if (this is Map<*, *>) {
        val x = (this["x"] as? Number)?.toFloat() ?: return null
        val y = (this["y"] as? Number)?.toFloat() ?: return null
        val z = (this["z"] as? Number)?.toFloat() ?: return null
        val w = (this["w"] as? Number)?.toFloat() ?: return null
        return Vec4(x, y, z, w)
    }
    return null
}

private fun Any?.toVec3(): Vec3 {
    if (this is Map<*, *>) {
        return Vec3(
            (this["x"] as? Number)?.toFloat() ?: 0f,
            (this["y"] as? Number)?.toFloat() ?: 0f,
            (this["z"] as? Number)?.toFloat() ?: 0f)
    }
    return Vec3(0f, 0f, 0f)
}

/** Nilai VectorArray ({vectors: [...]}) -> daftar [Vec4]. */
private fun Any?.toVec4List(): List<Vec4>? {
    val list: List<*>? = when (this) {
        is Map<*, *> -> this["vectors"] as? List<*>
        is List<*> -> this
        else -> null
    }
    return list?.mapNotNull { it.toVec4() }
}

/** Elemen record mentah sebuah nilai array/List (untuk hierarki gameObject). */
private fun Resolver.arrayRecords(rec: NrbfRecord?): List<NrbfRecord> {
    val r = deref(rec) ?: return emptyList()
    return when (r) {
        is NrbfRecord.BinaryArrayRec -> expandRawElements(r.elements)
        is NrbfRecord.SingleObjectArrayRec -> expandRawElements(r.elements)
        else -> {
            // List<T>: ambil anggota _items, potong ke _size elemen pertama
            val m = classMembers(r)
            if (!m.containsKey("_items")) return emptyList()
            val items = (m["_items"] as? NrbfValue.Rec)?.record
            val size = (valueOf(m["_size"]) as? Number)?.toInt() ?: 0
            arrayRecords(items).take(size.coerceAtLeast(0))
        }
    }
}

private fun expandRawElements(elements: List<NrbfRecord>): List<NrbfRecord> {
    val out = ArrayList<NrbfRecord>()
    for (e in elements) {
        if (e is NrbfRecord.NullMultiple) continue
        out.add(e)
    }
    return out
}
