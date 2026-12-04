package com.hozinking.tahubulatsavetool

import java.io.File

/**
 * Akses file lewat root (su — Magisk / KernelSU Next /
 * SuperSU) untuk fitur Pilih Game: membaca file save dari
 * folder data game lain (termasuk /data/user/0/... yang
 * privat) dan menulisnya kembali ke tempat yang sama.
 *
 * Tulis memakai "cat tmp > tujuan" sebagai root: file
 * tujuan DITIMPA ISINYA di tempat (truncate), jadi pemilik
 * (uid aplikasi game) dan izin file aslinya tidak berubah —
 * game tetap bisa membaca save-nya sendiri sesudah diedit.
 *
 * STRATEGI ROOT (v1.22.0, diperbaiki v1.22.1): perintah
 * tidak lagi dijalankan hanya lewat "su -c". Di sebagian
 * perangkat (terutama KernelSU) shell "su -c" biasa
 * berjalan di namespace mount aplikasi sehingga /data/data
 * milik aplikasi LAIN tidak terlihat ("Folder tidak
 * ditemukan") padahal su bekerja. Karena itu ada RANTAI
 * strategi yang dicoba berurutan:
 *  1. su -c (bentuk standar)
 *  2. su -M -c (namespace mount global, Magisk)
 *  3. su --mount-master -c (nama panjang bentuk yang sama)
 *  4. su -c + nsenter -t1 -m (masuk namespace mount init)
 *  5. su 0 -c (bentuk alternatif)
 *
 * PERBAIKAN v1.22.1 — pemilihan strategi kini diuji pada
 * PATH TUJUAN sebenarnya, bukan lagi pada /data/data
 * generik. Bukti dari HP user (diagnostik v1.22.0, game
 * Criminal Case + Pocong Outbreak, pola identik): "su -c"
 * memberi uid=0 dan BISA me-ls /data/data, tetapi isinya
 * hanya tampilan kosong semu (3 entri) — folder game
 * terbaca "No such file or directory"; sedangkan
 * "su -M -c" / "su --mount-master -c" berhasil me-ls
 * folder tujuan. Di v1.22.0 uji lemah itu meloloskan
 * "su -c" sebagai pemenang sesi sehingga folder tetap
 * gagal dibuka. Kini strategi hanya dinyatakan pemenang
 * untuk satu tujuan bila ia berhasil me-ls path tujuan
 * itu sendiri (untuk file: folder induknya), dan
 * kemenangan itu di-cache per path tujuan. Bila semua
 * strategi gagal pada tujuan, strategi uid=0 pertama
 * dipakai sebagai cadangan (folder /storage biasanya
 * tetap terbaca) TANPA dicatat sebagai pemenang terbukti,
 * dan probe melaporkan hasil tiap strategi.
 *
 * Semua fungsi memblokir (proses su) — panggil dari thread
 * latar, bukan main thread: panggilan pertama bisa memicu
 * dialog izin root dari manajer root.
 */
object RootHelper {

    data class DirEntry(val name: String, val isDir: Boolean)

    /** Satu cara memanggil shell root untuk satu perintah. */
    private class Strategy(val name: String, val build: (String) -> List<String>)

    private val STRATEGIES: List<Strategy> = listOf(
        Strategy("su -c") { cmd -> listOf("su", "-c", cmd) },
        Strategy("su -M -c") { cmd -> listOf("su", "-M", "-c", cmd) },
        Strategy("su --mount-master -c") { cmd -> listOf("su", "--mount-master", "-c", cmd) },
        Strategy("nsenter (namespace init)") { cmd -> listOf("su", "-c", "nsenter -t1 -m $cmd") },
        Strategy("su 0 -c") { cmd -> listOf("su", "0", "-c", cmd) },
    )

    /**
     * Path uji -> strategi yang TERBUKTI bisa me-ls path
     * uji itu. Hanya keberhasilan nyata yang dicatat di
     * sini; cadangan uid=0 tidak pernah masuk peta ini.
     */
    private val provenTargets = HashMap<String, Strategy>()

    /**
     * Strategi uid=0 pertama yang ditemukan selama
     * pemilihan — cadangan saat tidak ada strategi yang
     * terbukti untuk suatu tujuan (mis. folder /storage).
     * Bukan pemenang terbukti; pemilihan untuk tujuan
     * berikutnya tetap diuji ulang dari awal.
     */
    @Volatile
    private var uid0Fallback: Strategy? = null

    /** Strategi yang terakhir dipilih (label diagnostik). */
    @Volatile
    private var lastSelected: Strategy? = null

    private var rootCache: Boolean? = null

    /** Quote satu argumen untuk shell POSIX. */
    private fun shq(s: String): String = "'" + s.replace("'", "'\\''") + "'"

    private class Result(val code: Int, val out: ByteArray, val err: ByteArray)

    private fun errLine(r: Result?): String =
        if (r == null) "(proses tidak bisa dimulai)"
        else String(r.err, Charsets.UTF_8).trim().lineSequence().firstOrNull().orEmpty()
            .ifEmpty { "(tanpa stderr, kode ${r.code})" }

    /** Jalankan satu perintah lewat satu strategi; null bila proses gagal start. */
    private fun runWith(strategy: Strategy, cmd: String): Result? {
        return try {
            val p = ProcessBuilder(strategy.build(cmd)).start()
            // Kuras stderr di thread terpisah supaya proses tidak
            // macet saat buffer stderr penuh; isinya DISIMPAN
            // (diagnostik: "Permission denied" vs "No such file"
            // membedakan folder terlarang vs folder tidak ada).
            val errBuf = java.io.ByteArrayOutputStream()
            val errThread = Thread {
                try {
                    p.errorStream.copyTo(errBuf)
                } catch (e: Exception) {
                    // Abaikan — hasil dinilai dari kode keluar + stdout.
                }
            }
            errThread.start()
            val out = p.inputStream.readBytes()
            val code = p.waitFor()
            errThread.join(1000)
            Result(code, out, errBuf.toByteArray())
        } catch (e: Exception) {
            null
        }
    }

    private fun isUid0(r: Result?): Boolean =
        r != null && r.code == 0 && String(r.out, Charsets.UTF_8).contains("uid=0")

    /** True bila strategi [s] berhasil me-ls [path]. */
    private fun canList(s: Strategy, path: String): Boolean {
        val r = runWith(s, "ls -1 -- " + shq(path))
        return r != null && r.code == 0
    }

    /**
     * Pilih strategi untuk path uji [testPath]: strategi
     * pertama yang memberi uid=0 DAN berhasil me-ls path
     * uji ITU SENDIRI (bukan /data/data generik — lihat
     * catatan v1.22.1 di atas). Strategi yang sudah
     * terbukti di path lain dicoba lebih dulu karena
     * namespace yang tembus biasanya tembus di semua
     * folder aplikasi. Keberhasilan di-cache per path
     * uji; kegagalan total mengembalikan cadangan uid=0
     * TANPA mencatatnya sebagai pemenang terbukti.
     */
    @Synchronized
    private fun selectStrategy(testPath: String): Strategy {
        provenTargets[testPath]?.let {
            lastSelected = it
            return it
        }
        val alreadyProven = provenTargets.values.distinct()
        for (s in alreadyProven) {
            if (canList(s, testPath)) {
                provenTargets[testPath] = s
                lastSelected = s
                return s
            }
        }
        var firstUid0: Strategy? = null
        for (s in STRATEGIES) {
            if (s in alreadyProven) {
                // Sudah uid=0 (terbukti di path lain) dan
                // sudah gagal untuk path ini di putaran
                // atas — cukup catat sebagai calon cadangan.
                if (firstUid0 == null) firstUid0 = s
                continue
            }
            if (!isUid0(runWith(s, "id"))) continue
            if (firstUid0 == null) firstUid0 = s
            if (canList(s, testPath)) {
                provenTargets[testPath] = s
                lastSelected = s
                return s
            }
        }
        if (firstUid0 != null && uid0Fallback == null) uid0Fallback = firstUid0
        val chosen = uid0Fallback ?: STRATEGIES[0]
        lastSelected = chosen
        return chosen
    }

    /** True bila ada strategi yang tercatat TERBUKTI untuk [testPath]. */
    @Synchronized
    private fun isProvenFor(testPath: String): Boolean =
        provenTargets.containsKey(testPath)

    /** Path uji untuk operasi folder: folder itu sendiri. */
    private fun dirTestPath(path: String): String = normalize(path)

    /**
     * Path uji untuk operasi file: folder INDUK file.
     * Strategi yang bisa me-ls folder induk bisa membaca
     * dan menimpa file di dalamnya (keterlihatan namespace
     * berlaku per pohon folder), dan satu entri cache
     * berlaku untuk semua file dalam folder yang sama.
     */
    private fun fileTestPath(path: String): String {
        val norm = normalize(path)
        val idx = norm.lastIndexOf('/')
        return if (idx > 0) norm.substring(0, idx) else "/"
    }

    /** Nama strategi yang terakhir dipilih (untuk diagnostik). */
    fun activeStrategyName(): String = lastSelected?.name ?: "(belum ditentukan)"

    /**
     * True bila strategi yang terakhir dipilih adalah
     * pemenang TERBUKTI untuk tujuannya (bukan cadangan
     * uid=0 yang belum terbukti).
     */
    fun activeStrategySeesData(): Boolean {
        val s = lastSelected ?: return false
        return synchronized(this) { provenTargets.values.any { it === s } }
    }

    /** True bila su tersedia dan memberi uid=0. Hasil di-cache per sesi. */
    fun isRootAvailable(): Boolean {
        rootCache?.let { return it }
        var ok = false
        for (s in STRATEGIES) {
            if (isUid0(runWith(s, "id"))) {
                ok = true
                break
            }
        }
        rootCache = ok
        return ok
    }

    /**
     * Kanonisasi path: /data/user/0/ adalah symlink ke
     * /data/data/, tapi di namespace mount root (KernelSU)
     * bentuk symlink itu kadang tidak ter-resolve sehingga
     * folder game terbaca "tidak ditemukan" padahal ada —
     * pakai bentuk kanonisnya langsung.
     */
    fun normalize(path: String): String {
        return if (path.startsWith("/data/user/0/")) {
            "/data/data/" + path.removePrefix("/data/user/0/")
        } else {
            path
        }
    }

    /** True bila [path] ada (file/folder) menurut root. */
    fun exists(path: String): Boolean {
        val s = selectStrategy(fileTestPath(path))
        val r = runWith(s, "test -e " + shq(normalize(path))) ?: return false
        return r.code == 0
    }

    /** Baca seluruh isi file di [path]; null bila gagal. */
    fun readBytes(path: String): ByteArray? {
        val s = selectStrategy(fileTestPath(path))
        val r = runWith(s, "cat -- " + shq(normalize(path))) ?: return null
        return if (r.code == 0) r.out else null
    }

    /** Satuan blok dd untuk [readRange]: 64 KiB. */
    private const val RENTANG_BLOK: Long = 65536L

    /**
     * Baca SATU rentang byte [offset, offset+length) dari
     * [path] lewat root (push100, untuk cadangan buka pak
     * PUBG): `dd bs=64 KiB skip=<offset/64 KiB>
     * count=<ceil(length/64 KiB)>` pada strategi terpilih
     * untuk folder induk berkas, hasilnya dipotong persis
     * ke [length] byte di sini. Kontrak: [offset] WAJIB
     * kelipatan 64 KiB (mesin salin PubgPak.salinRentang
     * meminta rentang 4 MiB berurutan dari 0, jadi selalu
     * terpenuhi); offset tak sejajar, panjang tak sah,
     * kode keluar bukan 0, atau keluaran lebih pendek
     * dari [length] (berkas menyusut / EOF lebih awal)
     * → null (gagal-aman, pemanggil membatalkan salinan).
     */
    fun readRange(path: String, offset: Long, length: Int): ByteArray? {
        if (length <= 0 || offset < 0) return null
        if (offset % RENTANG_BLOK != 0L) return null
        val skip = offset / RENTANG_BLOK
        val count = (length + RENTANG_BLOK - 1) / RENTANG_BLOK
        val s = selectStrategy(fileTestPath(path))
        val cmd = "dd if=" + shq(normalize(path)) +
            " bs=" + RENTANG_BLOK + " skip=" + skip + " count=" + count
        val r = runWith(s, cmd) ?: return null
        if (r.code != 0) return null
        if (r.out.size < length) return null
        return if (r.out.size == length) r.out else r.out.copyOf(length)
    }

    /** Daftar isi folder (ls -1p: folder berakhiran '/'); null bila gagal. */
    fun listDir(path: String): List<DirEntry>? {
        var r = runWith(
            selectStrategy(dirTestPath(path)),
            "ls -1p -- " + shq(normalize(path)),
        )
        // Cadangan: bila bentuk kanonis /data/data gagal, coba
        // path persis seperti tertulis (/data/user/0/...) —
        // di sebagian namespace root justru bentuk symlink
        // yang ter-resolve.
        if ((r == null || r.code != 0) && normalize(path) != path) {
            val r2 = runWith(selectStrategy(path), "ls -1p -- " + shq(path))
            if (r2 != null && r2.code == 0) r = r2
        }
        if (r == null || r.code != 0) return null
        return String(r.out, Charsets.UTF_8)
            .split('\n')
            .map { it.trimEnd('\r') }
            .filter { it.isNotEmpty() }
            .map { line ->
                if (line.endsWith("/")) DirEntry(line.dropLast(1), isDir = true)
                else DirEntry(line, isDir = false)
            }
    }

    /**
     * Diagnostik akses root untuk satu path: strategi
     * aktif UNTUK PATH INI (pemenang per tujuan v1.22.1),
     * hasil TIAP strategi root (uid + bisa/tidak membaca
     * folder tujuan), identitas shell (id + konteks
     * SELinux), hasil ls -ld pada path, dan apakah
     * /data/data bisa dibaca. Ditampilkan ke user saat
     * folder/file game gagal dibuka — satu tangkapan layar
     * cukup untuk memastikan penyebab: "No such file or
     * directory" = folder memang tidak ada; "Permission
     * denied" = shell root terhalang SELinux / namespace
     * ke data privat aplikasi lain.
     */
    fun probe(path: String): String {
        val target = normalize(path)
        val w = selectStrategy(target)
        val proven = isProvenFor(target)
        val sb = StringBuilder()
        sb.append("Strategi aktif: ").append(w.name)
            .append(
                if (proven) " (terbukti bisa membaca path tujuan ini)"
                else " (BELUM terbukti untuk path ini — cadangan uid=0)"
            )
            .append("\n\nPer strategi (uji ls folder tujuan):\n")
        for (s in STRATEGIES) {
            val idr = runWith(s, "id")
            if (!isUid0(idr)) {
                sb.append("• ").append(s.name).append(": gagal — ").append(errLine(idr).take(120)).append("\n")
                continue
            }
            val lr = runWith(s, "ls -1 -- " + shq(target))
            sb.append("• ").append(s.name).append(": uid=0, ls tujuan ")
                .append(
                    if (lr != null && lr.code == 0) "BERHASIL"
                    else "gagal — " + errLine(lr).take(120)
                ).append("\n")
        }
        val idr = runWith(w, "id")
        sb.append("\nid: ").append(
            if (idr == null) "(su tidak merespons)"
            else String(idr.out, Charsets.UTF_8).trim().take(160)
        ).append("\n")
        val lr = runWith(w, "ls -ld -- " + shq(target))
        sb.append("ls -ld $target -> ").append(
            if (lr == null) "(gagal jalan)"
            else if (lr.code == 0) "ADA: " + String(lr.out, Charsets.UTF_8).trim().take(120)
            else "gagal (kode ${lr.code}): " + errLine(lr).take(160)
        ).append("\n")
        val dr = runWith(w, "ls -1 /data/data")
        sb.append("/data/data: ").append(
            if (dr == null) "(gagal jalan)"
            else if (dr.code == 0) "bisa dibaca, " +
                String(dr.out, Charsets.UTF_8).split('\n').count { it.isNotBlank() } + " entri"
            else "gagal (kode ${dr.code}): " + errLine(dr).take(160)
        )
        return sb.toString()
    }

    /**
     * Ukuran + waktu ubah (mtime epoch detik) satu berkas
     * lewat root, dari SATU perintah `stat -c %s:%Y` pada
     * strategi terpilih untuk folder induk berkas itu.
     * Null bila stat gagal / keluarannya tidak terparse.
     * Dipakai penampil PUBG (push99) untuk kunci cache
     * indeks pak tanpa membaca isi berkasnya.
     */
    fun stat(path: String): Pair<Long, Long>? {
        val s = selectStrategy(fileTestPath(path))
        val r = runWith(s, "stat -c %s:%Y -- " + shq(normalize(path))) ?: return null
        if (r.code != 0) return null
        val text = String(r.out, Charsets.UTF_8).trim()
        val parts = text.split(':')
        if (parts.size != 2) return null
        val size = parts[0].trim().toLongOrNull() ?: return null
        val mtime = parts[1].trim().toLongOrNull() ?: return null
        return size to mtime
    }

    /** Buat folder [path] beserta induknya (`mkdir -p`) lewat root. */
    fun mkdirs(path: String): Boolean {
        val s = selectStrategy(dirTestPath(path))
        val r = runWith(s, "mkdir -p -- " + shq(normalize(path))) ?: return false
        return r.code == 0
    }

    /**
     * Pindahkan berkas [src] ke [dst] lewat root: folder
     * induk tujuan dibuat dulu, lalu `mv` — satu perintah
     * gabungan "&&" pada strategi terpilih untuk folder
     * induk tujuan. Dipakai jalur cadangan ekstrak PUBG:
     * hasil ekstrak di cache aplikasi dipindah ke folder
     * Pak TOOL bila penulisan langsung ke sana gagal.
     */
    fun moveFile(src: String, dst: String): Boolean {
        val parent = fileTestPath(dst)
        val s = selectStrategy(parent)
        val cmd = "mkdir -p -- " + shq(normalize(parent)) +
            " && mv -- " + shq(normalize(src)) + " " + shq(normalize(dst))
        val r = runWith(s, cmd) ?: return false
        return r.code == 0
    }

    /**
     * Tulis [bytes] ke [path] lewat root (timpa isi di tempat,
     * pemilik file dipertahankan). Byte disalurkan lewat file
     * tmp di cacheDir aplikasi yang bisa dibaca root.
     */
    fun writeBytes(path: String, bytes: ByteArray, cacheDir: File): Boolean {
        val tmp = File(cacheDir, "root_write_tmp")
        return try {
            tmp.writeBytes(bytes)
            val s = selectStrategy(fileTestPath(path))
            val r = runWith(s, "cat " + shq(tmp.absolutePath) + " > " + shq(normalize(path)))
            tmp.delete()
            r != null && r.code == 0
        } catch (e: Exception) {
            false
        }
    }
}
