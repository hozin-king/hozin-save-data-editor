# =====================================================================
# Aturan keep R8 — Save Data Editor (ditambahkan push76)
#
# Prinsip: SEMUA kelas aplikasi boleh diobfuscate/dipangkas, kecuali
# permukaan kecil yang namanya menjadi kontrak dengan pihak di luar
# kendali R8 (pustaka native Rust + AndroidManifest). Hanya itu yang
# dijaga di berkas ini; sisanya sengaja dibiarkan terobfuscate.
# =====================================================================

# ---------------------------------------------------------------------
# 1. Jembatan JNI — NativeCrypto
#
# Method native kelas ini di-resolve JVM lewat simbol ekspor bernama
# Java_com_hozinking_tahubulatsavetool_NativeCrypto_<namaMethod>
# di libhozincrypto.so. Nama kelas DAN nama method adalah kontrak
# biner dengan pustaka: berubah satu huruf = UnsatisfiedLinkError.
# Kelasnya kecil dan seluruh isinya adalah permukaan JNI, jadi
# dijaga utuh (nama kelas + semua anggota).
# ---------------------------------------------------------------------
-keep class com.hozinking.tahubulatsavetool.NativeCrypto {
    *;
}

# ---------------------------------------------------------------------
# 2. Jembatan JNI — VaultNative
#
# Kelas ini dicari pustaka Rust saat JNI_OnLoad lewat
# FindClass("com/hozinking/tahubulatsavetool/VaultNative"), lalu
# method native-nya didaftarkan lewat RegisterNatives berdasarkan
# nama + signature persis seperti tertulis di Kotlin. Sama seperti
# NativeCrypto: nama kelas + semua method adalah kontrak biner,
# dijaga utuh.
# ---------------------------------------------------------------------
-keep class com.hozinking.tahubulatsavetool.VaultNative {
    *;
}

# ---------------------------------------------------------------------
# 3. Komponen yang disebut AndroidManifest
#
# Keempat activity di bawah dideklarasikan di AndroidManifest dan
# diinstansiasi framework berdasarkan NAMA KELAS (refleksi sistem).
# AGP sebenarnya sudah membangkitkan aturan setara dari manifest
# (aapt rules); aturan eksplisit ini menjadi jaring pengaman kedua
# sekaligus dokumentasi permukaannya. Yang dijaga hanya nama kelas
# + konstruktor bawaan framework; method di dalamnya tetap boleh
# diobfuscate (pemanggilan framework bersifat virtual, dan tidak
# ada android:onClick berbasis nama di layout mana pun — teraudit).
# ---------------------------------------------------------------------
-keep class com.hozinking.tahubulatsavetool.MainActivity {
    <init>(...);
}
-keep class com.hozinking.tahubulatsavetool.DetailActivity {
    <init>(...);
}
-keep class com.hozinking.tahubulatsavetool.ChangelogActivity {
    <init>(...);
}
-keep class com.hozinking.tahubulatsavetool.ChangelogDetailActivity {
    <init>(...);
}

# ---------------------------------------------------------------------
# 4. Atribut yang dibutuhkan runtime Kotlin/framework
#
# Sebagian sudah tercakup proguard-android-optimize.txt bawaan;
# ditulis eksplisit supaya perilaku tidak bergantung pada isi
# berkas bawaan AGP yang bisa berubah antar versi.
# ---------------------------------------------------------------------
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# ---------------------------------------------------------------------
# TIDAK dijaga (hasil audit push76, lihat CATATAN_PUSH76.md):
# - Tidak ada Class.forName / akses reflektif method-field /
#   DexClassLoader / ServiceLoader / addJavascriptInterface di
#   seluruh sumber aplikasi.
# - Tidak ada Parcelable/Serializable/Gson/Moshi/Jackson/
#   kotlinx.serialization: tidak ada serialisasi berbasis nama kelas.
# - Intent antar-activity memakai literal kelas (::class.java),
#   bukan string nama — ikut berganti konsisten saat obfuscation.
# - Resource dimuat hanya lewat konstanta R.* waktu-kompilasi;
#   Resources.getIdentifier = 0 temuan (dasar keamanan
#   shrinkResources).
# - Library AndroidX/Kotlin memakai consumer rules bawaannya
#   masing-masing; tidak perlu aturan tambahan di sini.
# ---------------------------------------------------------------------
