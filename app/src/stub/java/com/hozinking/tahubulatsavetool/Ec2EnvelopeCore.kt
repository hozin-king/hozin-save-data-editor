package com.hozinking.tahubulatsavetool

import org.json.JSONObject

/**
 * Inti amplop jurnal EC2 — VERSI PLACEHOLDER PUBLIK
 * (push108 lapis 2). PLACEHOLDER-NO-METHOD-BODIES:
 * tanda tangan sama persis dengan aslinya, badan
 * konstruksi amplop asli TIDAK PERNAH di-commit.
 * build.gradle memakai berkas ini HANYA bila set
 * privat (app/src/private/java, dari GitHub Secrets
 * di CI) tidak ada; build dari sumber publik membuat
 * Ec2Journal selalu gagal verifikasi (fail-closed) —
 * jurnal asli tidak lolos parse dan tidak bisa
 * dirakit ulang.
 */
object Ec2EnvelopeCore {

    /** Fingerprint Data — tidak tersedia di build sumber publik. */
    fun fingerprint(data: JSONObject): String? = null

    /** Penulis JSON kanonis — tidak tersedia di build sumber publik. */
    fun writeJson(value: Any?, sorted: Boolean): String = ""

    /** Format double gaya serialisasi game — tidak tersedia. */
    fun formatDouble(d: Double): String = d.toString()

    /** Checksum amplop luar — tidak tersedia di build sumber publik. */
    fun sha256Hex(text: String): String = ""
}
