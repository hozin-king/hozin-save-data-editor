package com.hozinking.tahubulatsavetool

/**
 * Jembatan JNI ke modul vault di libhozincrypto.so
 * (rust/src/vault.rs, sejak v1.50.0).
 *
 * Semua kunci statis aplikasi + operasi yang
 * memakainya + tabel data besar hidup di dalam.so;
 * Kotlin TIDAK pernah melihat kunci — ia menyerahkan
 * data dan menerima hasil operasi. Fungsi-fungsi di
 * sini didaftarkan Rust lewat RegisterNatives dari
 * JNI_OnLoad (bukan simbol JNI biasa), jadi daftar
 * `external fun` ini adalah satu-satunya peta API
 * vault di sisi Kotlin.
 *
 * Pemuatan.so sama dengan NativeCrypto: hanya
 * loadLibrary dengan nama baku (push75: jalur muat
 * alternatif lewat properti sistem dihapus).
 */
object VaultNative {

    init {
        System.loadLibrary("hozincrypto")
    }

    // ---- HCR2 (wadah gamestatus.bin) ----

    /** Decrypt wadah dengan IV header pada [ivPos]; null bila gagal. */
    @JvmStatic
    external fun hcr2DecryptAt(container: ByteArray, ivPos: Int): ByteArray?

    /** Encrypt [plain] dengan header asli + IV pada [ivPos]; null bila gagal. */
    @JvmStatic
    external fun hcr2Encrypt(header: ByteArray, ivPos: Int, plain: ByteArray): ByteArray?

    // ---- Homescapes ----

    /** XOR keystream SaveGame.db (simetris decrypt/encrypt). */
    @JvmStatic
    external fun hsApplyKeystream(data: ByteArray): ByteArray

    /** Panjang keystream Homescapes (byte). */
    @JvmStatic
    external fun hsKeystreamSize(): Int

    /** Blok kunci PLXE keyId-1 final untuk nama berkas [basename]; null bila blok rusak. */
    @JvmStatic
    external fun hsPlxeKeyBlock(basename: String): ByteArray?

    /** Transform cipher PLXE (XorDecoder) memakai [keyblock]; [decode] memilih arah state. */
    @JvmStatic
    external fun hsPlxeXor(keyblock: ByteArray, data: ByteArray, decode: Boolean): ByteArray

    // ---- EC2 prefs ----

    /** Decrypt nama key ter-obfuscate; null bila format tidak sah. */
    @JvmStatic
    external fun ec2DecodeName(rawName: String): String?

    /** Encrypt nama key plaintext ke bentuk simpan. */
    @JvmStatic
    external fun ec2EncodeName(plainName: String): String

    /** Decrypt nilai tersimpan: hasil = konten plaintext diikuti trailer 7 byte asli; null bila gagal. */
    @JvmStatic
    external fun ec2DecodeValue(plainName: String, stored: String): ByteArray?

    /** Encrypt [content] + [trailer] asli menjadi bentuk simpan. */
    @JvmStatic
    external fun ec2EncodeValue(plainName: String, content: ByteArray, trailer: ByteArray): String

    /** Kunci XOR nilai untuk nama key plaintext (dipakai jalur baca mentah editor). */
    @JvmStatic
    external fun ec2ValueKey(plainName: String): ByteArray

    // ---- OTR 2 ----

    /** Segel integritas filesconfig.dat atas [body] (heks 32 char). */
    @JvmStatic
    external fun otrSeal(body: ByteArray): String

    // ---- Keluarga Tahu (Tahu Bulat / Food Truck / Pocong) ----

    /** Decrypt isi berkas menurut [fileName]; null bila nama tak dikenal / DES gagal. */
    @JvmStatic
    external fun tahuDecrypt(fileName: String, data: ByteArray): ByteArray?

    /** Encrypt isi berkas menurut [fileName]; null bila nama tak dikenal. */
    @JvmStatic
    external fun tahuEncrypt(fileName: String, data: ByteArray): ByteArray?

    /**
     * Nama kunci logis untuk [fileName] keluarga Tahu
     * (nama kunci.owndata / nama berkas.own itu sendiri /
     * "pocong:<slot>" / "foodtruck:<slot>"); null bila nama
     * tidak dikenal. Sejak push77 peta nama hidup di vault —
     * Kotlin tidak lagi memuat daftar nama berkas yang
     * dikenal maupun pemetaan slotnya.
     */
    @JvmStatic
    external fun tahuResolveKeyName(fileName: String): String?

    // ---- Servis Jaya ----

    /** Decrypt berkas SJE1 menjadi plaintext; null bila format/HMAC/padding gagal. */
    @JvmStatic
    external fun sjDecrypt(data: ByteArray): ByteArray?

    /** Encrypt plaintext menjadi berkas SJE1 utuh (IV acak baru); null bila gagal. */
    @JvmStatic
    external fun sjEncrypt(plain: ByteArray): ByteArray?

    /**
     * True bila [data] adalah berkas Servis Jaya: sesudah
     * BOM UTF-8 dan spasi/tab/newline di awal dilewati, isi
     * berawalan magic format. Sejak push77 magic-nya hidup
     * di vault — Kotlin berhenti membandingkan literalnya.
     */
    @JvmStatic
    external fun sjIsServisJaya(data: ByteArray): Boolean

    // ---- Criminal Case ----

    /** PBKDF2-HMAC-SHA256 (derivasi material kunci dari berkas pengguna). */
    @JvmStatic
    external fun ccDeriveKey(password: ByteArray, salt: ByteArray, iterations: Int, dkLen: Int): ByteArray

    // ---- SimCity ----

    /** Turunkan kunci segel 64 byte dari isi appdata.i3d; null bila berkas tidak sah. */
    @JvmStatic
    external fun scDeriveKey(i3dBytes: ByteArray): ByteArray?

    /** HMAC-SHA1 segel SimCity. */
    @JvmStatic
    external fun scHmacSha1(key: ByteArray, data: ByteArray): ByteArray

    // ---- PC Simulator ----

    /** XOR code unit UTF-16 dengan kunci PC Simulator; data berupa byte UTF-16LE. */
    @JvmStatic
    external fun pcXorUtf16(data: ByteArray): ByteArray

    // ---- Tabel data tertanam ----

    /** Seluruh isi tabel [table] ("ec2_items" / "simcity_layout_data"); null bila nama tak dikenal. */
    @JvmStatic
    external fun vaultTableAll(table: String): ByteArray?

    /** Nilai satu baris tabel menurut medan kunci pertamanya; null bila tak ada. */
    @JvmStatic
    external fun vaultTableGet(table: String, key: String): String?

    /** Semua baris tabel yang diawali [prefix], digabung newline; null bila nama tabel tak dikenal. */
    @JvmStatic
    external fun vaultTableList(table: String, prefix: String): String?

    /**
     * XOR teks PC Simulator per code unit UTF-16:
     * jembatan byte UTF-16LE ke pcXorUtf16 supaya
     * semantik code unit persis (termasuk pasangan
     * surrogate).
     */
    fun pcXorText(text: String): String {
        if (text.isEmpty()) return text
        val bytes = text.toByteArray(Charsets.UTF_16LE)
        val out = pcXorUtf16(bytes)
        return String(out, Charsets.UTF_16LE)
    }

    // ---- Pou (SharedPreferences XML + checksum MD5) ----
    // Migrasi vault fase 2 langkah 1: seluruh parser /
    // builder / aturan checksum PouSave pindah ke Rust.
    // Deklarasi di bawah ini adalah kontraknya; façade
    // PouSave memakainya (pengalihan façade menunggu
    // gerbang paritas save asli).

    /**
     * Parse teks SharedPreferences Pou -> array datar:
     * [header, footer, isPou ("1"/"0"), checkKeyName,
     * lalu per entri (tag, name, value, indent,
     * rawLine)]; null bila struktur tidak dikenal.
     */
    @JvmStatic
    external fun pouParse(text: String): Array<String>?

    /**
     * Rakit ulang dari teks asli + edit per indeks
     * ([editedMask] menandai indeks yang diedit,
     * [edited] teksnya — indeks tak diedit isinya
     * diabaikan); null bila parse/build gagal. Checksum
     * dihitung ulang di Rust bila state diedit.
     */
    @JvmStatic
    external fun pouBuild(text: String, edited: Array<String>, editedMask: BooleanArray): String?

    /** Rakit ulang tanpa edit (byte-identik); null bila parse gagal. */
    @JvmStatic
    external fun pouBuildRaw(text: String): String?

    /** MD5 hex rumus checksum Pou; [session] boleh null. */
    @JvmStatic
    external fun pouComputeCheck(version: Int, state: String, session: String?): String

    /** True bila key dikunci dari edit (check/session/version/revision). */
    @JvmStatic
    external fun pouIsReadOnly(name: String): Boolean

    /** Catatan per key Pou; null bila key tak punya catatan. */
    @JvmStatic
    external fun pouNoteFor(name: String): String?

    // ---- Update aplikasi (blob Pastebin terenkripsi, push84) ----

    /**
     * Dekripsi blob info update: base64( salt16 || iv12 ||
     * ciphertext AES-256-GCM ) dengan kunci PBKDF2-HMAC-
     * SHA256(password vault, salt, 100.000) -> plaintext
     * key=value untuk [UpdateChecker.parse]; null untuk
     * SEMUA kegagalan (format / password / tag GCM /
     * UTF-8). Password hidup hanya di vault — Kotlin
     * tidak pernah melihatnya.
     */
    @JvmStatic
    external fun updateDecryptPaste(blobBase64: String): String?

    // ---- PUBG Mobile (penampil.pak baca-saja, push99) ----
    // Parser kontainer pak UE4 hidup di Rust: Kotlin hanya
    // menyerahkan sumber baca (path berkas lepas atau fd +
    // offset dasar untuk pak di dalam OBB) dan menerima
    // daftar entri + hasil ekstrak per entri. TIDAK ada
    // fungsi tulis ke berkas pak di sini — penampil ini
    // murni baca; ekstrak menulis ke berkas TUJUAN baru
    // di folder Pak TOOL, berkas sumber tidak disentuh.

    /**
     * Buka pak dari berkas lepas di [path]; jendela baca
     * dibatasi [baseOffset]..[baseOffset]+[totalSize].
     * Handle > 0 = sukses, 0 = gagal (lihat pubgLastError).
     */
    @JvmStatic
    external fun pubgOpenPath(path: String, baseOffset: Long, totalSize: Long): Long

    /** Seperti pubgOpenPath tetapi sumbernya fd terbuka (mode baca). */
    @JvmStatic
    external fun pubgOpenFd(fd: Int, baseOffset: Long, totalSize: Long): Long

    /** Pesan kesalahan operasi PUBG terakhir; null bila tidak ada. */
    @JvmStatic
    external fun pubgLastError(): String?

    /** Info pak: "versi\nmountPoint\njumlahEntri"; null bila handle tidak sah. */
    @JvmStatic
    external fun pubgInfo(handle: Long): String?

    /** Jumlah entri di dalam pak. */
    @JvmStatic
    external fun pubgEntryCount(handle: Long): Int

    /**
     * Potongan daftar entri sebagai baris TSV:
     * idx\tname\tsize\tcompSize\tcompMethod\tencFlag\toffset\tencrypted(1/0).
     */
    @JvmStatic
    external fun pubgEntries(handle: Long, start: Int, count: Int): String?

    /**
     * Ekstrak entri [entryIndex] ke berkas baru [destPath].
     * Null = sukses; string = pesan error.
     */
    @JvmStatic
    external fun pubgExtract(handle: Long, entryIndex: Int, destPath: String): String?

    /** Tutup handle pak dan bebaskan sumber bacanya. */
    @JvmStatic
    external fun pubgClose(handle: Long)

    /**
     * Keystream XOR string bytecode Lua PUBG (push106):
     * 32 byte data game yang tertanam TERENCODE di vault
     * (rust/data/pubg_lua_data.bin) dan didekode Rust
     * saat dipanggil. Inilah SATU-SATUNYA jalan byte itu
     * keluar ke Kotlin — tidak ada literalnya di sumber
     * Kotlin mana pun. Dipakai PubgLua untuk mendekripsi
     * konstanta string saat pratinjau. Null bila payload
     * vault tidak sah.
     */
    @JvmStatic
    external fun pubgLuaKeystream(): ByteArray?

    /**
     * push108: kunci AES profil Subway Surfers dari
     * vault (dulu string polos di SubwaySave.kt).
     * Null bila vault tidak membawa kunci sah
     * (build sumber publik) — pemanggil gagal tertutup.
     */
    @JvmStatic
    external fun subwayProfileKey(): ByteArray?

    // ---- Credit + integritas aplikasi (push108) ----

    /**
     * Teks credit aplikasi, disimpan terencode di vault
     * dan didekode Rust saat dipanggil; null bila
     * payload tidak sah. Inilah satu-satunya sumber
     * teks credit yang ditampilkan UI.
     */
    @JvmStatic
    external fun creditText(): String?

    /**
     * Pemeriksaan integritas credit: true hanya bila
     * brain SUDAH terbuka dan tag integritas di
     * dalamnya cocok dengan hitungan atas teks credit
     * + sidik data vault. Selagi vault terkunci selalu
     * false.
     */
    @JvmStatic
    external fun creditCheck(): Boolean

    // ---- Buka brain (push108, model runtime) ----

    /**
     * Buka brain vault dengan kunci online 32 byte.
     * Kunci itu TIDAK ada di aplikasi: paket aplikasi
     * mengambilnya dari layanan kunci Kas saat
     * aktivasi (pengguna memasukkan kunci pribadi;
     * layanan memvalidasi lalu melepas kunci online).
     * Kode status: 0 berhasil; -1 format brain rusak;
     * -2 versi kunci tidak cocok; -3 kunci online
     * salah; -5 panjang kunci tidak sah; -6 isi brain
     * tidak sah. Selagi terkunci, semua fungsi vault
     * lain gagal tertutup.
     */
    @JvmStatic
    external fun unlockWithOnlineKey(key: ByteArray): Int

    /**
     * Buka brain dengan kunci admin Kas — jalur
     * LURING penuh (penurunan PBKDF2 di dalam Rust,
     * tanpa jaringan, tanpa kedaluwarsa). Kode status
     * sama dengan unlockWithOnlineKey; -4 = kunci
     * admin salah.
     */
    @JvmStatic
    external fun unlockWithAdminKey(adminKey: String): Int

    /** True selama brain belum dibuka di proses ini. */
    @JvmStatic
    external fun isVaultLocked(): Boolean
}
