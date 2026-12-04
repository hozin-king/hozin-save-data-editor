package com.hozinking.tahubulatsavetool

/**
 * File "ids" SimCity BuildIt (v1.18.0): file teks ASCII
 * 52 byte di folder yang sama dengan file.pb, isinya pola
 * "<idPemain>,<idLain>/<idPemain>-<angkaPanjang>" — contoh
 * asli user: "2828735490,3070730267/2828735490-4370...".
 * Bukan protobuf/biner; diedit sebagai satu teks utuh dan
 * ditulis kembali apa adanya (ASCII).
 */
object SimCityIds {

    private val PATTERN = Regex("""^\d+,\d+/\d+-\d+$""")

    fun isIdsText(text: String): Boolean = PATTERN.matches(text.trim())

    fun isIdsFile(bytes: ByteArray): Boolean {
        if (bytes.isEmpty() || bytes.size > 256) return false
        return isIdsText(String(bytes, Charsets.US_ASCII))
    }
}
