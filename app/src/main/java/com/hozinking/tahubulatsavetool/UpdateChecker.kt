package com.hozinking.tahubulatsavetool

import java.net.HttpURLConnection
import java.net.URL

/**
 * Cek update aplikasi lewat berkas daring terenkripsi
 * (diaktifkan user 3 Des 2026 — menggantikan skema
 * redirect hozinking.my.id/app-update/<TOKEN>/latest
 * yang tidak pernah diisi datanya di server). Wadah
 * sumbernya = GitHub Gist secret milik user (push85;
 * Pastebin sempat direncanakan tapi tidak jadi dipakai).
 *
 * Wadah TIDAK memakai fitur password bawaannya:
 * endpoint raw tidak menyerahkan isi berpassword ke
 * aplikasi. Sebagai gantinya ISI berkas dienkripsi
 * sendiri oleh pembuatnya (alat:
 * tools/paste-maker.html di staging push84):
 *
 *  isi berkas = base64( salt16 || iv12 || ciphertext
 *  AES-256-GCM ), kunci = PBKDF2-HMAC-
 *  SHA256(password, salt, 100.000, 256-bit)
 *
 * Dekripsi terjadi DI DALAM vault Rust
 * ([VaultNative.updateDecryptPaste]) — password tidak
 * pernah ada di Kotlin. Plaintext hasil dekripsi
 * berbentuk key=value:
 *
 *  versionCode=90
 *  versionName=1.62.0
 *  url=https://.../SaveDataEditor-v1.62.0.apk
 *  notes=Catatan rilis satu baris (opsional)
 *  sha256=<64 hex> (opsional — bila ada, hasil
 *  unduhan diverifikasi terhadapnya)
 *
 * Parse FAIL-CLOSED: versionCode wajib int valid > 0,
 * versionName wajib terisi, url wajib http/https, dan
 * sha256 (bila ditulis) wajib 64 hex sah. Satu saja
 * tidak sah -> null: aplikasi TIDAK pernah menawarkan
 * update dari data yang tidak terparse sempurna.
 * Baris tak dikenal diabaikan.
 *
 * Keputusan update memakai versionCode (bukan lagi
 * versionName): info.versionCode > versionCode
 * terpasang -> tawarkan.
 *
 * Semua panggilan jaringan memblokir — panggil dari
 * thread latar. Kegagalan apa pun -> null (senyap).
 */
object UpdateChecker {

    /**
     * SATU-SATUNYA alamat sumber update: URL RAW tanpa
     * hash revisi dari berkas update.txt di GitHub Gist
     * secret milik user — bentuk tanpa hash selalu
     * melayani revisi terbaru gist itu. Mengganti
     * sumber = mengganti konstanta ini saja.
     */
    const val UPDATE_SOURCE_URL = "https://gist.githubusercontent.com/hozin-king/ddbbeef9f18b744d0a13ba0c05e4ffff/raw/update.txt"

    data class Info(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
        val notes: String,
        val sha256: String?,
    )

    private val SHA256_HEX = Regex("""^[0-9a-fA-F]{64}$""")

    /** Info rilis terbaru dari sumber, atau null bila gagal/rusak. */
    fun fetch(): Info? {
        val raw = try {
            val conn = URL(UPDATE_SOURCE_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.instanceFollowRedirects = true
            if (conn.responseCode != 200) return null
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            return null
        }
        // Dekripsi di vault. Throwable (bukan hanya
        // Exception): kegagalan memuat.so / JNI tidak
        // boleh menjatuhkan aplikasi dari jalur cek
        // update — semua dianggap "tidak ada info".
        val plain = try {
            VaultNative.updateDecryptPaste(raw)
        } catch (e: Throwable) {
            null
        } ?: return null
        return parse(plain)
    }

    /**
     * Parse teks key=value hasil dekripsi. Murni (tanpa
     * jaringan / JNI) supaya bisa diuji harness JVM.
     * Null untuk SEMUA bentuk rusak — termasuk halaman
     * HTML error (tidak memuat kunci wajib yang sah).
     */
    fun parse(text: String): Info? {
        var versionCode: Int? = null
        var versionName: String? = null
        var apkUrl: String? = null
        var notes = ""
        var sha256: String? = null
        var sha256Seen = false
        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val eq = line.indexOf('=')
            if (eq <= 0) continue
            val key = line.substring(0, eq).trim()
            val value = line.substring(eq + 1).trim()
            when (key) {
                "versionCode" -> versionCode = value.toIntOrNull()
                "versionName" -> versionName = value
                "url" -> apkUrl = value
                "notes" -> notes = value
                "sha256" -> {
                    sha256Seen = true
                    sha256 = value.takeIf { SHA256_HEX.matches(it) }?.lowercase()
                }
            }
        }
        // sha256 ditulis tapi tidak sah = data rusak,
        // bukan "tanpa sha" — tolak seluruhnya.
        if (sha256Seen && sha256 == null) return null
        val code = versionCode ?: return null
        if (code <= 0) return null
        val name = versionName?.takeIf { it.isNotEmpty() } ?: return null
        val url = apkUrl?.takeIf {
            it.startsWith("http://") || it.startsWith("https://")
        } ?: return null
        return Info(code, name, url, notes, sha256)
    }

    /** -1/0/1: bandingkan versi "x.y.z" per komponen angka. */
    fun compareVersions(a: String, b: String): Int {
        val pa = a.split('.').map { it.toIntOrNull() ?: 0 }
        val pb = b.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return if (x < y) -1 else 1
        }
        return 0
    }
}
