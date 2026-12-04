package com.hozinking.tahubulatsavetool

import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/**
 * Save Hill Climb Racing 2 (com.fingersoft.hcr2) —
 * v1.41.0, game katalog ke-18.
 *
 * Save utama game ini adalah SATU file gamestatus.bin
 * di folder files data paket
 * (/data/data/com.fingersoft.hcr2/files/gamestatus.bin).
 * Formatnya lengkap dan TERVERIFIKASI
 * ujung-ke-ujung :
 *
 *  file = header 136 byte || AES-256-CBC/PKCS#7
 *  (protobuf gamestatus)
 *  8 byte pertama header selalu
 *  12 13 aa 12 13 ba 13 ba
 *  IV = 16 byte irisan header pada offset
 *  per-file (0..120) — tidak ada penunjuk
 *  offset yang terbaca; parse menemukannya
 *  lewat dekripsi-coba + validasi plaintext
 *  ketat (padding + magic 0a 24 + parse
 *  protobuf penuh), persis acuan
 *  kunci = kunci wadah khusus gamestatus.bin —
 *  sejak v1.50.0 hanya ada di vault Rust;
 *  Kotlin menjalankan pencarian offset IV
 *  + validasi, Rust yang mendekripsi
 *
 * Enkripsi ulang mempertahankan header asli + offset
 * IV yang sama, jadi file tanpa edit byte-identik
 * dengan berkas game. Semantik sisa header tidak
 * perlu diurai (disalin apa adanya).
 *
 * Peta field protobuf :
 * - f4 = KOIN, tersimpan = saldo tampil + 1
 *  (1073 <-> 1072; INDIKASI KUAT dari ground
 *  truth layar — pasangan pola +1 yang sama di
 *  gem; konfirmasi penentu = save kedua).
 * - f24 = GEM, tersimpan = saldo tampil + 1
 *  (61 <-> 60; INDIKASI KUAT — seluruh gem akun
 *  baru ini hadiah tutorial 60 menurut
 *  economy.json, dan 61 di f24 satu-satunya
 *  jejaknya).
 * - f5 = BUKAN mata uang (1063; dugaan penghitung
 *  jarak seumur akun) — ditampilkan HANYA-LIHAT
 *  sampai identitasnya terkunci.
 * - f2 nama profil, f3 negara, f1 UUID profil,
 *  f75 FSACCOUNTID di dalam save, f69
 *  deviceSignature, f116/f117 info perangkat.
 * - f18 = record kendaraan: f18.1 id kendaraan,
 *  f18.2 record part {f1 id part, f2/f3 dua subfield
 *  level}; f341 = record inventaris part tuning
 *  {f1 id, f2 jumlah, f3 flag, f5 cap waktu}.
 *
 * ZONA LARANGAN KERAS : f352
 * (kandidat hash 32-bit), f420 (kandidat segel
 * integritas base64 32 byte), blok record
 * f400–f407 dan f514 (blok mirip-hash belum
 * teridentifikasi) TIDAK ditampilkan di editor sama
 * sekali — termasuk editor generik — dan jalur
 * build menolak edit apa pun yang mengarah ke sana.
 * Ini bukan risiko yang bisa diterima user: ketiganya
 * kandidat segel; sampai terbukti bukan segel
 * (diff dua save asli sesi berurutan), menyentuhnya
 * tidak ditawarkan sama sekali.
 *
 * Cap waktu f27/f28/f160/f301/f302 ditampilkan
 * hanya-lihat (mengubahnya melanggar aturan
 * anti-flag). Field identitas (f1/f75/f69/f116/f117)
 * BISA diedit atas perintah user (2 Des 2026, risiko
 * diterima) tetapi setiap penyimpanan yang
 * menyentuhnya memicu dialog peringatan terkuat di
 * MainActivity (pola entri ID Akun SimCity / Level
 * HC), dan penyimpanan berkas HCR2 yang diedit apa
 * pun memicu dialog peringatan umum (save diunggah
 * ke cloud Fingersoft; flag murni server-side).
 *
 * Mesin protobuf di sini mengikuti pola SimCityPb:
 * pindai field mentah per tingkat, daun diurai
 * rekursif, rakit ulang bottom-up dengan varint
 * panjang induk dihitung ulang; field yang tidak
 * diedit disalin byte mentahnya apa adanya. Hasil
 * build selalu diverifikasi: dekripsi ulang wajib
 * valid dan setiap nilai edit terbaca kembali persis.
 */
object Hcr2Save {

    const val KIND_VARINT = 0
    const val KIND_STRING = 1
    const val KIND_FIXED = 2

    /** Panjang header wadah (byte). */
    private const val HEADER_LEN = 136

    /** 8 byte pertama header di semua berkas wadah. */
    private val HEADER_MAGIC = byteArrayOf(
        0x12, 0x13, 0xAA.toByte(), 0x12, 0x13, 0xBA.toByte(), 0x13, 0xBA.toByte(),
    )

    /** Nama file save yang dikenali (deteksi nama + validasi isi). */
    const val FILE_NAME = "gamestatus.bin"

    /**
     * Zona larangan keras: nomor field top-level yang
     * TIDAK PERNAH ditampilkan / diedit.
     */
    val FORBIDDEN_FIELDS: Set<Int> =
        setOf(352, 420, 514) + (400..407).toSet()

    /** Cap waktu top-level: tampil hanya-lihat. */
    private val TIMESTAMP_FIELDS = setOf(27, 28, 160, 301, 302)

    /** Field identitas: edit memicu dialog peringatan terkuat. */
    private val IDENTITY_FIELDS = setOf(1, 69, 75, 116, 117)

    /** Pemisah label <-> path di kunci tampil entri bernama. */
    private const val LABEL_SEP = " \u2014 (hcr2/"

    // ------------------------------------------------------------ wadah AES
    // Sejak v1.50.0 kunci wadah + AES-nya hidup di vault
    // Rust (VaultNative.hcr2DecryptAt / hcr2Encrypt).
    // Kotlin hanya menjalankan pencarian offset IV +
    // seluruh pemeriksaan penerimaan parse di bawah —
    // offset IV adalah posisi di header berkas ini
    // sendiri, bukan material rahasia.

    /** Enkripsi plaintext memakai header asli + offset IV yang sama. */
    private fun encryptContainer(plain: ByteArray, header: ByteArray, ivPos: Int): ByteArray {
        return VaultNative.hcr2Encrypt(header, ivPos, plain)
            ?: throw IllegalStateException("HCR2 encrypt di vault gagal")
    }

    // ------------------------------------------------------------ protobuf mentah

    /** Field mentah hasil pindai satu tingkat (posisi di pesan yang dipindai). */
    private class Raw(
        val num: Int,
        val wt: Int,
        val tagStart: Int,
        val vStart: Int,
        val vEnd: Int,
        val encStart: Int,
    )

    /**
     * Pindai field satu pesan; null bila tidak bersih
     * 100%. Wire type grup (3/4) dan tak dikenal
     * ditolak — gamestatus adalah protobuf biasa
     * (terbukti di acuan); fail-closed.
     */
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
                .decode(ByteBuffer.wrap(b)).toString()
        } catch (e: Exception) {
            return false
        }
        return text.all { !it.isISOControl() || it == '\n' || it == '\r' || it == '\t' }
    }

    private fun varintAt(d: ByteArray, f: Raw): Long? =
        SimCitySave.readVarint(d, f.vStart)?.first

    private fun textAt(d: ByteArray, f: Raw): String? {
        val sub = d.copyOfRange(f.vStart, f.vEnd)
        return if (isPrintableText(sub)) String(sub, Charsets.UTF_8) else null
    }

    /** Teks tampil nilai fixed: f32 (wire 5) / f64 (wire 1), little-endian. */
    private fun fixedText(d: ByteArray, f: Raw): String {
        val b = d.copyOfRange(f.vStart, f.vEnd)
        return if (f.wt == 5) {
            val bits = (b[0].toInt() and 0xFF) or ((b[1].toInt() and 0xFF) shl 8) or
                ((b[2].toInt() and 0xFF) shl 16) or ((b[3].toInt() and 0xFF) shl 24)
            Float.fromBits(bits).toString()
        } else {
            var bits = 0L
            for (i in 7 downTo 0) bits = (bits shl 8) or (b[i].toInt() and 0xFF).toLong()
            Double.fromBits(bits).toString()
        }
    }

    // ------------------------------------------------------------ entri editor

    /** Satu entri editor HCR2 (dipetakan ke SaveEntry oleh SaveFile). */
    class Field(
        /** Kunci tampil: "<Label> — (hcr2/<path>)" bernama, atau "hcr2/<path>". */
        val key: String,
        /** Jalur protobuf: segmen "f<nomor>[<indeks saudara>]" dirangkai titik. */
        val path: String,
        /** Teks editor: desimal untuk varint, string ber-kutip JSON untuk string. */
        val editorText: String,
        val kind: Int,
        val readOnly: Boolean,
        val note: String?,
        /**
         * True untuk dompet (f4/f24): pengguna mengetik
         * NILAI TAMPIL; nilai tersimpan = tampil + 1
         * (dan sebaliknya saat parse). INDIKASI KUAT
         *  — bila uji save-kedua
         * memalsifikannya, transformasi ini dicabut.
         */
        val plusOne: Boolean = false,
    )

    /** Label manusiawi field identitas (untuk dialog peringatan). */
    private fun identityName(num: Int): String = when (num) {
        1 -> "UUID profil (f1)"
        75 -> "FSID akun di dalam save (f75)"
        69 -> "deviceSignature (f69)"
        116 -> "model perangkat tertanam (f116)"
        117 -> "versi Android tertanam (f117)"
        else -> "field identitas f$num"
    }

    /** Nomor field top-level dari jalur ("f18[0].f2[1]..." -> 18). */
    private fun topFieldOf(path: String): Int? {
        if (!path.startsWith("f")) return null
        val end = path.indexOf('[')
        if (end < 0) return null
        return path.substring(1, end).toIntOrNull()
    }

    /**
     * Pulihkan jalur protobuf dari kunci entri: kunci
     * generik "hcr2/<path>", kunci bernama
     * "<Label> — (hcr2/<path>)". Null bila bukan kunci
     * HCR2.
     */
    fun pathOfKey(key: String): String? = when {
        key.startsWith("hcr2/") -> key.substring(5)
        key.contains(LABEL_SEP) && key.endsWith(")") ->
            key.substring(key.lastIndexOf(LABEL_SEP) + LABEL_SEP.length, key.length - 1)
        else -> null
    }

    /**
     * Nama-nama field identitas yang sedang DIEDIT
     * (kotor) di daftar entri — dipakai MainActivity
     * untuk dialog peringatan terkuat. Kosong = tidak
     * ada identitas yang disentuh.
     */
    fun dirtyIdentityNames(entries: List<SaveEntry>): List<String> {
        val out = ArrayList<String>()
        for (e in entries) {
            if (!e.isDirty) continue
            val path = pathOfKey(e.key) ?: continue
            val num = topFieldOf(path) ?: continue
            if (num in IDENTITY_FIELDS) out.add(identityName(num))
        }
        return out
    }

    /** Catatan jujur untuk skalar top-level generik. */
    private fun genericNote(num: Int, wt: Int): String? = when (num) {
        9 -> "Penghitung kecil — belum teridentifikasi pasti (dugaan terkait balapan)"
        10 -> "Penghitung — dugaan: jumlah sesi balap (belum terkunci)"
        11, 12 -> "Statistik jarak (float) — hanya lihat"
        26 -> "Jarak terbaik adventure (meter). PERINGATAN: rekor divalidasi server " +
            "balapan + data frame — rekor tanpa jejak balapan adalah inkonsistensi " +
            "paling mudah dideteksi"
        29 -> "Penghitung — belum teridentifikasi"
        37 -> "Garage power — nilai turunan dari level part; game kemungkinan " +
            "menghitung ulang, mengeditnya saja bisa tidak berpengaruh"
        38 -> "Penghitung — belum teridentifikasi"
        42, 49 -> "Nilai float — hanya lihat"
        43 -> "Stage saat ini (id stage) — harus id stage yang valid"
        51 -> "Cup aktif — merujuk definisi cup yang berlaku"
        52, 54, 58, 61, 72 -> "Penghitung — belum teridentifikasi"
        69 -> "deviceSignature — tanda tangan perangkat. RISIKO TINGGI: mengubahnya " +
            "mensimulasikan pindah perangkat (dialog peringatan identitas tampil " +
            "saat menyimpan)"
        70 -> "Kode/tag tim — keanggotaan tim adalah data server; edit lokal " +
            "kemungkinan hanya tampilan / ditimpa server"
        82 -> "Bitmask flag — belum teridentifikasi"
        116 -> "Model perangkat tertanam di save. RISIKO TINGGI: ketidakcocokan " +
            "dengan perangkat nyata = sinyal anomali (dialog peringatan identitas " +
            "tampil saat menyimpan)"
        117 -> "Versi Android tertanam di save. RISIKO TINGGI: ketidakcocokan " +
            "dengan perangkat nyata = sinyal anomali (dialog peringatan identitas " +
            "tampil saat menyimpan)"
        120 -> "Stage yang pernah terbuka/dimainkan — menambah id stage kandidat " +
            "membuka stage (struktur kepemilikan stage penuh belum terpetakan)"
        170, 172, 181, 182, 202, 203, 208, 220, 303, 305, 308, 314, 315, 441 ->
            "Skalar — belum teridentifikasi"
        530 -> "Nilai float (pengaturan/statistik) — hanya lihat"
        else -> if (wt == 2) {
            "String field f$num — belum teridentifikasi"
        } else {
            "Skalar field f$num — belum teridentifikasi"
        }
    }

    /**
     * Entri level part untuk satu record kendaraan f18:
     * f18.1 = id kendaraan; setiap record part f18.2
     * {f1 id part, f2/f3 level} menjadi dua entri.
     * Struktur menyimpang -> dilewati diam-diam (record
     * kendaraan itu sendiri tidak disentuh editor).
     */
    private fun vehicleFields(plain: ByteArray, rec: Raw, path: String, out: MutableList<Field>) {
        val content = plain.copyOfRange(rec.vStart, rec.vEnd)
        val inner = scanRaw(content) ?: return
        var vehicleId = "?"
        for (g in inner) {
            if (g.num == 1 && g.wt == 2) {
                vehicleId = textAt(content, g) ?: "?"
                break
            }
        }
        val counts = HashMap<Int, Int>()
        for (g in inner) {
            val occ = counts.getOrDefault(g.num, 0)
            counts[g.num] = occ + 1
            if (g.num != 2 || g.wt != 2) continue
            val partContent = content.copyOfRange(g.vStart, g.vEnd)
            val pin = scanRaw(partContent) ?: continue
            var partId = "?"
            for (h in pin) {
                if (h.num == 1 && h.wt == 2) {
                    partId = textAt(partContent, h) ?: "?"
                    break
                }
            }
            val pcounts = HashMap<Int, Int>()
            for (h in pin) {
                val hocc = pcounts.getOrDefault(h.num, 0)
                pcounts[h.num] = hocc + 1
                if ((h.num == 2 || h.num == 3) && h.wt == 0) {
                    val p = "$path.f2[$occ].f${h.num}[$hocc]"
                    val v = varintAt(partContent, h) ?: continue
                    out.add(
                        Field(
                            key = "Part $vehicleId: $partId (subfield ${h.num})$LABEL_SEP$p)",
                            path = p,
                            editorText = v.toString(),
                            kind = KIND_VARINT,
                            readOnly = false,
                            note = "Level part kendaraan \"$vehicleId\" — part " +
                                "\"$partId\", subfield ${h.num} (setiap part punya " +
                                "dua subfield level, f2 dan f3). Batas rentang " +
                                "level part belum terpetakan.",
                        )
                    )
                }
            }
        }
    }

    /**
     * Entri jumlah untuk satu record inventaris part
     * tuning f341 {f1 id, f2 jumlah, f3 flag, f5 cap
     * waktu}: HANYA f2 yang ditawarkan — flag dan cap
     * waktu perolehan tidak disentuh.
     */
    private fun tuningField(plain: ByteArray, rec: Raw, path: String, out: MutableList<Field>) {
        val content = plain.copyOfRange(rec.vStart, rec.vEnd)
        val inner = scanRaw(content) ?: return
        var id: Long? = null
        var countField: Raw? = null
        var countOcc = 0
        val counts = HashMap<Int, Int>()
        for (g in inner) {
            val occ = counts.getOrDefault(g.num, 0)
            counts[g.num] = occ + 1
            if (g.num == 1 && g.wt == 0 && id == null) id = varintAt(content, g)
            if (g.num == 2 && g.wt == 0 && countField == null) {
                countField = g
                countOcc = occ
            }
        }
        val cf = countField ?: return
        val v = varintAt(content, cf) ?: return
        val idText = id?.toString() ?: "?"
        val p = "$path.f2[$countOcc]"
        out.add(
            Field(
                key = "Part Tuning id $idText (jumlah)$LABEL_SEP$p)",
                path = p,
                editorText = v.toString(),
                kind = KIND_VARINT,
                readOnly = false,
                note = "Jumlah inventaris part tuning id $idText. Hanya jumlah " +
                    "yang diedit — flag (f3) dan cap waktu perolehan (f5) di " +
                    "record yang sama TIDAK disentuh.",
            )
        )
    }

    /**
     * Bangun daftar entri editor dari plaintext
     * protobuf: entri bernama dipin di atas (Koin,
     * Gem, Nama, Negara, UUID, FSID), lalu level part
     * per kendaraan, inventaris part tuning, dan
     * editor generik skalar top-level (pola editor
     * token f101 SimCity: semua skalar lain yang
     * ditemukan, teridentifikasi maupun berlabel
     * "belum teridentifikasi").
     *
     * Zona larangan (FORBIDDEN_FIELDS) TIDAK PERNAH
     * menghasilkan entri — bahkan hanya-lihat.
     * Record top-level lain (f18/f341 ditangani
     * khusus; sisanya pesan bersarang) bukan skalar
     * dan tidak menjadi entri generik.
     */
    private fun generateFields(plain: ByteArray): List<Field> {
        val top = scanRaw(plain) ?: return emptyList()
        var coins: Field? = null
        var gems: Field? = null
        var name: Field? = null
        var country: Field? = null
        var uuid: Field? = null
        var fsid: Field? = null
        val vehicle = ArrayList<Field>()
        val tuning = ArrayList<Field>()
        val generic = ArrayList<Field>()
        val counts = HashMap<Int, Int>()
        for (f in top) {
            val occ = counts.getOrDefault(f.num, 0)
            counts[f.num] = occ + 1
            val path = "f${f.num}[$occ]"
            if (f.num in FORBIDDEN_FIELDS) continue
            when {
                f.num == 4 && occ == 0 && f.wt == 0 -> {
                    val stored = varintAt(plain, f) ?: continue
                    coins = Field(
                        key = "Koin HCR2 (nilai tampil)$LABEL_SEP$path)",
                        path = path,
                        editorText = (stored - 1).toString(),
                        kind = KIND_VARINT,
                        readOnly = false,
                        note = "Koin utama. Kamu mengetik NILAI TAMPIL — di file " +
                            "tersimpan sebagai tampil + 1 (1073 <-> 1072 pada " +
                            "sampel; INDIKASI KUAT dari ground truth layar). " +
                            "Lonjakan besar terhadap statistik akun = pemicu " +
                            "flag terindikasi; naikkan wajar/bertahap.",
                        plusOne = true,
                    )
                }
                f.num == 24 && occ == 0 && f.wt == 0 -> {
                    val stored = varintAt(plain, f) ?: continue
                    gems = Field(
                        key = "Gem HCR2 (nilai tampil)$LABEL_SEP$path)",
                        path = path,
                        editorText = (stored - 1).toString(),
                        kind = KIND_VARINT,
                        readOnly = false,
                        note = "Gem. Kamu mengetik NILAI TAMPIL — di file " +
                            "tersimpan sebagai tampil + 1 (61 <-> 60 pada " +
                            "sampel; INDIKASI KUAT). Gem adalah mata uang " +
                            "IAP — ketidakwajaran paling diawasi validasi " +
                            "server.",
                        plusOne = true,
                    )
                }
                f.num == 2 && occ == 0 && f.wt == 2 -> {
                    val s = textAt(plain, f) ?: continue
                    name = Field(
                        key = "Nama Profil HCR2$LABEL_SEP$path)",
                        path = path,
                        editorText = JSONObject.quote(s),
                        kind = KIND_STRING,
                        readOnly = false,
                        note = "Nama pemain — tersinkron ke server; filter kata " +
                            "server bisa menolak/mengganti nama.",
                    )
                }
                f.num == 3 && occ == 0 && f.wt == 2 -> {
                    val s = textAt(plain, f) ?: continue
                    country = Field(
                        key = "Negara HCR2$LABEL_SEP$path)",
                        path = path,
                        editorText = JSONObject.quote(s),
                        kind = KIND_STRING,
                        readOnly = false,
                        note = "Kode negara 2 huruf — memengaruhi " +
                            "matchmaking/bahasa.",
                    )
                }
                f.num == 1 && occ == 0 && f.wt == 2 -> {
                    val s = textAt(plain, f) ?: continue
                    uuid = Field(
                        key = "UUID Profil HCR2 (IDENTITAS \u2014 RISIKO SANGAT TINGGI)$LABEL_SEP$path)",
                        path = path,
                        editorText = JSONObject.quote(s),
                        kind = KIND_STRING,
                        readOnly = false,
                        note = "UUID profil — identitas yang menjadi kunci data " +
                            "cloud GameData Fingersoft. Mengubahnya kemungkinan " +
                            "besar meng-orphan profil / ditimpa salinan server " +
                            "/ save tak dikenali. Dialog peringatan terkuat " +
                            "tampil saat menyimpan.",
                    )
                }
                f.num == 75 && occ == 0 && f.wt == 2 -> {
                    val s = textAt(plain, f) ?: continue
                    fsid = Field(
                        key = "FSID Akun HCR2 (IDENTITAS \u2014 RISIKO SANGAT TINGGI)$LABEL_SEP$path)",
                        path = path,
                        editorText = JSONObject.quote(s),
                        kind = KIND_STRING,
                        readOnly = false,
                        note = "FSACCOUNTID di dalam save — pengait profil <-> " +
                            "akun cloud FSID. Berkas FSACCOUNTID terpisah di " +
                            "folder yang sama TIDAK ikut diubah aplikasi — " +
                            "mengubah satu tanpa yang lain = inkonsistensi " +
                            "pasti. Dialog peringatan terkuat tampil saat " +
                            "menyimpan.",
                    )
                }
                f.num == 18 && f.wt == 2 -> vehicleFields(plain, f, path, vehicle)
                f.num == 341 && f.wt == 2 -> tuningField(plain, f, path, tuning)
                f.wt == 0 -> {
                    val v = varintAt(plain, f) ?: continue
                    val ro = f.num == 5 || f.num in TIMESTAMP_FIELDS
                    generic.add(
                        Field(
                            key = "hcr2/$path",
                            path = path,
                            editorText = v.toString(),
                            kind = KIND_VARINT,
                            readOnly = ro,
                            note = when {
                                f.num == 5 ->
                                    "BUKAN mata uang — jangan diedit. Dugaan " +
                                        "penghitung jarak seumur akun (1063 pada " +
                                        "sampel; koin = f4, gem = f24). Ditampilkan " +
                                        "hanya-lihat sampai identitasnya terkunci " +
                                        "oleh save kedua."
                                f.num in TIMESTAMP_FIELDS ->
                                    "Cap waktu (detik epoch) — ditampilkan " +
                                        "hanya-lihat; mengubah cap waktu melanggar " +
                                        "aturan anti-flag."
                                else -> genericNote(f.num, f.wt)
                            },
                        )
                    )
                }
                f.wt == 2 -> {
                    val s = textAt(plain, f) ?: continue // record biner: bukan entri
                    generic.add(
                        Field(
                            key = "hcr2/$path",
                            path = path,
                            editorText = JSONObject.quote(s),
                            kind = KIND_STRING,
                            readOnly = false,
                            note = genericNote(f.num, f.wt),
                        )
                    )
                }
                f.wt == 1 || f.wt == 5 -> {
                    generic.add(
                        Field(
                            key = "hcr2/$path",
                            path = path,
                            editorText = fixedText(plain, f),
                            kind = KIND_FIXED,
                            readOnly = true,
                            note = genericNote(f.num, f.wt),
                        )
                    )
                }
            }
        }
        val out = ArrayList<Field>()
        for (nf in listOf(coins, gems, name, country, uuid, fsid)) {
            if (nf != null) out.add(nf)
        }
        out.addAll(vehicle)
        out.addAll(tuning)
        out.addAll(generic)
        return out
    }

    // ------------------------------------------------------------ dokumen

    /** Dokumen gamestatus.bin ter-parse. */
    class Doc(
        /** Header 136 byte berkas asli (disalin apa adanya saat enkripsi ulang). */
        val header: ByteArray,
        /** Offset IV di dalam header yang terbukti mendekripsi berkas ini. */
        val ivPos: Int,
        /** Plaintext protobuf gamestatus. */
        val plain: ByteArray,
        /** Daftar entri editor menurut peta field. */
        val fields: List<Field>,
    )

    /**
     * Deteksi: nama file persis DAN isi lolos dekripsi
     * + validasi ketat. Nama saja tidak cukup —
     * validasi isi yang memutuskan.
     */
    fun isHcr2File(fileName: String, bytes: ByteArray): Boolean =
        fileName == FILE_NAME && parse(bytes) != null

    /**
     * Parse gamestatus.bin: pisahkan header 136 byte,
     * coba setiap offset IV (0..120) — dekripsi yang
     * lolos padding + magic protobuf (0a 24 = field 1
     * string 36 byte UUID) + pindai protobuf penuh +
     * memuat entri UUID adalah dokumen yang sah.
     * Null bila tidak ada offset yang cocok
     * (fail-closed).
     */
    fun parse(bytes: ByteArray): Doc? {
        if (bytes.size < HEADER_LEN + 16) return null
        if (!bytes.copyOf(HEADER_MAGIC.size).contentEquals(HEADER_MAGIC)) return null
        val ctSize = bytes.size - HEADER_LEN
        if (ctSize % 16 != 0) return null
        val header = bytes.copyOf(HEADER_LEN)
        for (pos in 0..(HEADER_LEN - 16)) {
            val pt = VaultNative.hcr2DecryptAt(bytes, pos) ?: continue
            if (pt.size < 2 || pt[0] != 0x0A.toByte() || pt[1] != 0x24.toByte()) continue
            val top = scanRaw(pt) ?: continue
            val first = top.firstOrNull() ?: continue
            if (first.num != 1 || first.wt != 2 || first.vEnd - first.vStart != 36) continue
            val fields = generateFields(pt)
            if (fields.none { it.path == "f1[0]" }) continue
            return Doc(header, pos, pt, fields)
        }
        return null
    }

    // ------------------------------------------------------------ rakit ulang

    /**
     * Kumpulkan edit dari entri editor (yang kotor
     * saja) -> peta jalur -> NILAI TERSIMPAN final:
     * varint sebagai teks desimal tersimpan (entri
     * dompet plusOne: tampil + 1), string sebagai teks
     * mentah (dibuka dari kutip JSON editor).
     * Zona larangan + entri hanya-lihat yang kotor =
     * IllegalStateException (pertahanan berlapis —
     * UI seharusnya sudah mencegahnya).
     */
    fun collectEdits(entries: List<SaveEntry>, fields: List<Field>): Map<String, String> {
        val byPath = fields.associateBy { it.path }
        val out = LinkedHashMap<String, String>()
        for (e in entries) {
            if (!e.isDirty) continue
            val path = pathOfKey(e.key) ?: continue
            val topNum = topFieldOf(path)
            if (topNum != null && topNum in FORBIDDEN_FIELDS) {
                throw IllegalStateException(
                    "Field f$topNum adalah zona larangan (kandidat segel " +
                        "integritas) — tidak bisa diedit"
                )
            }
            val field = byPath[path] ?: continue
            if (field.readOnly) {
                throw IllegalStateException(
                    "Entri ${e.key} hanya-lihat — tidak bisa disimpan sebagai edit"
                )
            }
            val text = (e.editedText ?: e.rawValue).trim()
            when (field.kind) {
                KIND_VARINT -> {
                    var v = text.toLongOrNull()
                        ?: throw IllegalStateException(
                            "Nilai ${e.key} bukan bilangan bulat: ${text.take(40)}"
                        )
                    if (field.plusOne) {
                        if (v < 0) {
                            throw IllegalStateException(
                                "Nilai ${e.key} (nilai tampil) tidak boleh negatif"
                            )
                        }
                        v += 1
                    }
                    out[path] = v.toString()
                }
                KIND_STRING -> {
                    val s = try {
                        JSONTokener(text).nextValue() as String
                    } catch (ex: Exception) {
                        throw IllegalStateException(
                            "Nilai ${e.key} bukan string JSON ber-kutip"
                        )
                    }
                    out[path] = s
                }
                else -> throw IllegalStateException("Entri ${e.key} tidak bisa diedit")
            }
        }
        return out
    }

    /**
     * Rakit ulang satu pesan secara rekursif (pola
     * SimCityPb): tag dan isi field yang tak tersentuh
     * edit disalin apa adanya; varint panjang pesan
     * yang isinya berubah dihitung ulang. [edits]
     * memuat nilai tersimpan final per jalur daun.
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
                    val v = edit.toLongOrNull()
                        ?: throw IllegalStateException("Nilai angka tidak valid untuk $seg: $edit")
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
     * Peta jalur daun -> nilai tersimpan kanonik
     * (varint: desimal; string: teks mentah) untuk
     * verifikasi baca-balik hasil rakit ulang.
     * Klasifikasi string vs pesan bersarang PERSIS
     * seperti buildMsg.
     */
    private fun leafValues(d: ByteArray, prefix: String, depth: Int, out: MutableMap<String, String>) {
        val fields = scanRaw(d) ?: return
        val counts = HashMap<Int, Int>()
        for (f in fields) {
            val idx = counts.getOrDefault(f.num, 0)
            counts[f.num] = idx + 1
            val seg = prefix + "f" + f.num + "[" + idx + "]"
            when (f.wt) {
                0 -> {
                    val v = varintAt(d, f) ?: continue
                    out[seg] = v.toString()
                }
                2 -> {
                    val sub = d.copyOfRange(f.vStart, f.vEnd)
                    if (isPrintableText(sub)) {
                        out[seg] = String(sub, Charsets.UTF_8)
                    } else if (depth < 8 && sub.isNotEmpty() && scanRaw(sub) != null) {
                        leafValues(sub, "$seg.", depth + 1, out)
                    }
                }
            }
        }
    }

    /**
     * Rakit ulang file gamestatus.bin dari [doc] +
     * [edits] (jalur -> nilai tersimpan final).
     * Tanpa edit hasilnya byte-identik dengan berkas
     * asal (enkripsi CBC deterministik atas header +
     * IV yang sama). Hasil selalu diverifikasi:
     * dekripsi ulang wajib valid dan setiap nilai
     * edit terbaca kembali persis — gagal =
     * IllegalStateException (simpan ditolak).
     */
    fun build(doc: Doc, edits: Map<String, String>): ByteArray {
        for (path in edits.keys) {
            val n = topFieldOf(path)
            if (n != null && n in FORBIDDEN_FIELDS) {
                throw IllegalStateException(
                    "Field f$n adalah zona larangan (kandidat segel " +
                        "integritas) — edit ditolak"
                )
            }
        }
        val newPlain = buildMsg(doc.plain, "", 0, edits)
        val out = encryptContainer(newPlain, doc.header, doc.ivPos)
        val back = parse(out)
            ?: throw IllegalStateException("HCR2 build gagal verifikasi dekripsi ulang")
        val leaves = HashMap<String, String>()
        leafValues(back.plain, "", 0, leaves)
        for ((path, want) in edits) {
            val got = leaves[path]
                ?: throw IllegalStateException(
                    "HCR2 build gagal verifikasi nilai: $path hilang"
                )
            if (got != want) {
                throw IllegalStateException(
                    "HCR2 build gagal verifikasi nilai: $path"
                )
            }
        }
        return out
    }
}
