package com.hozinking.tahubulatsavetool

/**
 * Logika MURNI pengelolaan berkas APK update di
 * cacheDir aplikasi (push96, spesifikasi Kas 4 Des
 * 00:21 WIB) — dipisahkan dari Android API supaya bisa
 * diuji harness JVM:
 *
 * - Nama berkas versi-spesifik: "update-<versionCode>.apk"
 * (nama lama tetap "update.apk" dari versi <= 1.70.0).
 * - CEK UPDATE: bila berkas untuk versionCode target
 * SUDAH ada dan sha256-nya cocok dengan blob, tawarkan
 * pasang langsung tanpa unduh ulang; selain itu unduh.
 * - Pembersihan saat aplikasi start: berkas update yang
 * versionCode-nya <= versionCode terpasang sudah tidak
 * berguna (sudah terpasang / basi) -> hapus, termasuk
 * nama lama "update.apk". Inilah mekanisme "APK
 * dihapus sesudah pemasangan berhasil" yang andal di
 * Android: pemasangan terjadi di installer sistem di
 * luar proses aplikasi, jadi penghapusan dilakukan
 * pada start berikutnya.
 */
object UpdateFiles {

    /** Nama berkas update versi lama (<= v1.70.0). */
    const val LEGACY_NAME: String = "update.apk"

    private val NAME_RE = Regex("""^update-(\d+)\.apk$""")

    /** Nama berkas untuk [versionCode] target unduhan. */
    fun fileNameFor(versionCode: Int): String = "update-$versionCode.apk"

    /** versionCode dari nama berkas update; null bila pola tak cocok. */
    fun versionCodeOf(fileName: String): Int? {
        val m = NAME_RE.matchEntire(fileName) ?: return null
        return m.groupValues[1].toIntOrNull()
    }

    /** Satu berkas update yang tersimpan di folder unduhan aplikasi. */
    data class Stored(
        val name: String,
        val versionCode: Int,
        /** sha256 isi berkas (huruf kecil), null bila belum dihitung. */
        val sha256: String?,
    )

    /** Keputusan alur update untuk satu target. */
    enum class Plan { INSTALL_EXISTING, DOWNLOAD }

    /**
 * Putuskan pakai-ulang vs unduh: pakai-ulang hanya
 * bila ada berkas tersimpan dengan versionCode SAMA
 * dengan target DAN blob membawa sha256 DAN sha256
 * berkas cocok persis (huruf kecil). Tanpa sha256 di
 * blob tidak ada bukti kecocokan — selalu unduh
 * (verifikasi sesudah unduh tetap wajib seperti
 * sebelumnya).
 */
    fun plan(info: UpdateChecker.Info, stored: List<Stored>): Plan {
        val want = info.sha256?.lowercase() ?: return Plan.DOWNLOAD
        val hit = stored.firstOrNull {
            it.versionCode == info.versionCode &&
                it.sha256?.lowercase() == want
        }
        return if (hit != null) Plan.INSTALL_EXISTING else Plan.DOWNLOAD
    }

    /** Nama berkas yang dipasang bila [plan] = INSTALL_EXISTING. */
    fun reusableName(info: UpdateChecker.Info, stored: List<Stored>): String? {
        if (plan(info, stored) != Plan.INSTALL_EXISTING) return null
        val want = info.sha256?.lowercase() ?: return null
        return stored.firstOrNull {
            it.versionCode == info.versionCode &&
                it.sha256?.lowercase() == want
        }?.name
    }

    /**
 * Nama berkas yang harus dibersihkan pada start
 * aplikasi: semua berkas update berversi dengan
 * versionCode <= [installedVersionCode] (sudah
 * terpasang atau lebih lama — basi), plus nama lama
 * "update.apk" (selalu basi: tidak membawa versi).
 * Berkas berversi yang LEBIH BARU dari terpasang
 * dipertahankan (itu unduhan update yang menunggu
 * dipasang — justru dipakai ulang oleh [plan]).
 */
    fun cleanupCandidates(
        storedNames: List<String>,
        installedVersionCode: Int,
    ): List<String> {
        val out = ArrayList<String>()
        for (name in storedNames) {
            if (name == LEGACY_NAME) {
                out += name
                continue
            }
            val code = versionCodeOf(name) ?: continue
            if (code <= installedVersionCode) out += name
        }
        return out
    }
}
