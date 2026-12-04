//! Modul vault (v1.50.0, fase 1): semua material kunci
//! statis aplikasi + operasi yang memakainya hidup di
//! sini, di dalam libhozincrypto.so. Kotlin TIDAK pernah
//! melihat kunci — ia menyerahkan data dan menerima hasil
//! operasi (Pola A desain, rust-vault/DESIGN.md §3.1).
//!
//! Setiap fungsi di sini adalah port perilaku persis dari
//! implementasi Kotlin lama (nama berkas sumber disebut
//! per bagian) dan dibuktikan byte-identik oleh gerbang
//! paritas v1.50.0 pada save asli tiap game.
//!
//! Fungsi JNI di bagian bawah TIDAK diekspor sebagai
//! simbol: semuanya didaftarkan lewat RegisterNatives
//! dari JNI_OnLoad (lihat lib.rs) dengan visibilitas
//! tersembunyi —.dynsym.so hanya memuat JNI_OnLoad +
//! fungsi NativeCrypto lama.

use hmac::{Hmac, Mac};
use sha1::Sha1;
use sha2::{Digest, Sha256};

use crate::md5::md5_hex;
// push108 (model runtime): material kunci TIDAK lagi
// konstanta kompilasi — semuanya dibaca dari brain
// yang dibuka saat runtime (crate::brain). Vault
// terkunci = aksesor brain kosong/None = fungsi di
// sini gagal tertutup.
use crate::{aes_cbc_decrypt, aes_cbc_encrypt, des_decrypt, des_encrypt};

type HmacSha256 = Hmac<Sha256>;
type HmacSha1 = Hmac<Sha1>;

fn hmac_sha256(key: &[u8], data: &[u8]) -> Vec<u8> {
    let mut mac = <HmacSha256 as Mac>::new_from_slice(key).expect("HMAC menerima kunci apa pun");
    mac.update(data);
    mac.finalize().into_bytes().to_vec()
}

fn hmac_sha1(key: &[u8], data: &[u8]) -> Vec<u8> {
    let mut mac = <HmacSha1 as Mac>::new_from_slice(key).expect("HMAC menerima kunci apa pun");
    mac.update(data);
    mac.finalize().into_bytes().to_vec()
}

fn sha256(data: &[u8]) -> Vec<u8> {
    let mut h = Sha256::new();
    h.update(data);
    h.finalize().to_vec()
}

// ================================================================ HCR2
// Port wadah AES Hcr2Save.kt (push55): header 136 byte,
// IV tertanam di header pada offset yang ditemukan saat
// parse; kunci BIN_KEY hanya ada di sini.

const HCR2_HEADER_LEN: usize = 136;

/// Dekripsi wadah gamestatus.bin dengan IV pada offset
/// `iv_pos` di header. None bila wadah/IV tidak sah atau
/// padding AES gagal (persis aesDecrypt lama).
pub fn hcr2_decrypt_at(container: &[u8], iv_pos: usize) -> Option<Vec<u8>> {
    if container.len() < HCR2_HEADER_LEN + 16 || iv_pos + 16 > HCR2_HEADER_LEN {
        return None;
    }
    let header = &container[..HCR2_HEADER_LEN];
    let ct = &container[HCR2_HEADER_LEN..];
    if ct.is_empty() || ct.len() % 16 != 0 {
        return None;
    }
    let iv = &header[iv_pos..iv_pos + 16];
    aes_cbc_decrypt(crate::brain::hcr2_bin_key()?, iv, ct)
}

/// Enkripsi plaintext memakai header asli + IV pada
/// offset yang sama (persis encryptContainer lama):
/// hasil = header || AES-256-CBC/PKCS7(plain).
pub fn hcr2_encrypt(header: &[u8], iv_pos: usize, plain: &[u8]) -> Option<Vec<u8>> {
    if header.len() != HCR2_HEADER_LEN || iv_pos + 16 > HCR2_HEADER_LEN {
        return None;
    }
    let iv = &header[iv_pos..iv_pos + 16];
    let ct = aes_cbc_encrypt(crate::brain::hcr2_bin_key()?, iv, plain)?;
    let mut out = header.to_vec();
    out.extend_from_slice(&ct);
    Some(out)
}

// ================================================================ Homescapes.db
// Port xor HomescapesSave.kt (push64): XOR keystream
// 731 byte berulang (simetris encrypt/decrypt).

pub fn hs_apply_keystream(data: &[u8]) -> Vec<u8> {
    let ks = crate::brain::hs_keystream();
    if ks.is_empty() {
        // Brain terkunci: gagal tertutup (hasil kosong
        // tidak pernah lolos pemeriksaan pemanggil).
        return Vec::new();
    }
    data.iter()
        .enumerate()
        .map(|(i, b)| b ^ ks[i % ks.len()])
        .collect()
}

pub fn hs_keystream_size() -> usize {
    crate::brain::hs_keystream().len()
}

// ================================================================ Homescapes PLXE
// Rantai blok kunci PLXE (keyId 1) + transform
// cipher-nya hidup di modul vault_methods (push108
// lapis 2 — badan metode tidak di-commit; lihat
// src/vault_methods.rs). Di sini hanya pembungkus +
// pembantu Base64 bersama di bawah.

/// Decode Base64 semantik kotlin.io.encoding.Base64
/// (semantik pemanggil lama di Kotlin): alfabet
/// standar; '=' menghentikan pembacaan; sisa 2 char ->
/// 1 byte, sisa 3 char -> 2 byte. None bila ada char
/// di luar alfabet sebelum '='.
pub(crate) fn b64_decode_lenient(s: &[u8]) -> Option<Vec<u8>> {
    fn val(c: u8) -> Option<u8> {
        match c {
            b'A'..=b'Z' => Some(c - b'A'),
            b'a'..=b'z' => Some(c - b'a' + 26),
            b'0'..=b'9' => Some(c - b'0' + 52),
            b'+' => Some(62),
            b'/' => Some(63),
            _ => None,
        }
    }
    let mut out = Vec::with_capacity(s.len() * 3 / 4 + 3);
    let mut acc: u32 = 0;
    let mut nacc = 0usize;
    for &c in s {
        if c == b'=' {
            break;
        }
        let v = val(c)? as u32;
        acc = (acc << 6) | v;
        nacc += 1;
        if nacc == 4 {
            out.push((acc >> 16) as u8);
            out.push((acc >> 8) as u8);
            out.push(acc as u8);
            acc = 0;
            nacc = 0;
        }
    }
    match nacc {
        0 => {}
        2 => out.push((acc >> 4) as u8),
        3 => {
            out.push((acc >> 10) as u8);
            out.push((acc >> 2) as u8);
        }
        _ => return None,
    }
    Some(out)
}

/// Blok kunci final untuk satu nama berkas PLXE
/// (keyId 1). None bila blok tersimpan rusak / brain
/// terkunci. Badan metode di methods (push108).
pub fn hs_plxe_key_block(basename: &str) -> Option<Vec<u8>> {
    crate::methods::hs_plxe_key_block(basename)
}

/// Transform cipher PLXE di atas blok kunci.
/// Badan metode di methods (push108).
pub fn hs_plxe_xor(keyblock: &[u8], data: &[u8], decode: bool) -> Vec<u8> {
    crate::methods::hs_plxe_xor(keyblock, data, decode)
}

// ================================================================ EC2 prefs
// Port skema crypto Ec2Save.kt (push25). MAGIC +
// NAME_KEY hanya ada di sini.

/// URL-decode %XX persis Ec2Save.urlDecodeToBytes:
/// '+' dibiarkan; char non-%XX ditulis sebagai byte
/// rendah code point-nya.
pub(crate) fn url_decode_to_bytes(s: &str) -> Vec<u8> {
    let chars: Vec<char> = s.chars().collect();
    let mut out = Vec::with_capacity(s.len());
    let mut i = 0usize;
    while i < chars.len() {
        let c = chars[i];
        if c == '%' && i + 2 < chars.len() {
            let hi = chars[i + 1].to_digit(16);
            let lo = chars[i + 2].to_digit(16);
            if let (Some(hi), Some(lo)) = (hi, lo) {
                out.push(((hi << 4) | lo) as u8);
                i += 3;
                continue;
            }
        }
        out.push((c as u32 & 0xFF) as u8);
        i += 1;
    }
    out
}

/// URL-encode gaya EC2: semua byte kecuali
/// [A-Za-z0-9-_.~] jadi %XX huruf besar. (Pemanggil
/// Kotlin lama memeriksa Char.isLetterOrDigit atas
/// char Latin-1; satu-satunya masukan nyata fungsi ini
/// adalah teks Base64 ASCII, jadi pemeriksaan ASCII
/// di sini setara pada semua masukan nyata.)
pub(crate) fn url_encode(bytes: &[u8]) -> String {
    let mut sb = String::with_capacity(bytes.len());
    for &b in bytes {
        let c = b as char;
        if c.is_ascii_alphanumeric() || c == '-' || c == '_' || c == '.' || c == '~' {
            sb.push(c);
        } else {
            sb.push('%');
            sb.push(char::from_digit((b >> 4) as u32, 16).unwrap().to_ascii_uppercase());
            sb.push(char::from_digit((b & 0xF) as u32, 16).unwrap().to_ascii_uppercase());
        }
    }
    sb
}

const B64_ALPHABET: &[u8] = b"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";

/// Base64 encode standar berpadded (port
/// Ec2Save.base64Encode).
pub(crate) fn b64_encode(data: &[u8]) -> String {
    let mut sb = String::with_capacity((data.len() + 2) / 3 * 4);
    let mut i = 0usize;
    while i < data.len() {
        let b0 = data[i] as u32;
        let b1 = if i + 1 < data.len() { data[i + 1] as u32 } else { 0 };
        let b2 = if i + 2 < data.len() { data[i + 2] as u32 } else { 0 };
        sb.push(B64_ALPHABET[(b0 >> 2) as usize] as char);
        sb.push(B64_ALPHABET[(((b0 & 0x03) << 4) | (b1 >> 4)) as usize] as char);
        if i + 1 < data.len() {
            sb.push(B64_ALPHABET[(((b1 & 0x0F) << 2) | (b2 >> 6)) as usize] as char);
        } else {
            sb.push('=');
        }
        if i + 2 < data.len() {
            sb.push(B64_ALPHABET[(b2 & 0x3F) as usize] as char);
        } else {
            sb.push('=');
        }
        i += 3;
    }
    sb
}

/// Base64 decode ketat (port Ec2Save.base64Decode):
/// input byte ASCII di-trim; panjang wajib kelipatan
/// 4; padding hanya di grup terakhir. None bila tidak
/// sah.
pub(crate) fn b64_decode_strict(input: &[u8]) -> Option<Vec<u8>> {
    // String(US_ASCII) mengganti byte non-ASCII dengan
    // U+FFFD; trim Kotlin membuang whitespace di tepi.
    // Byte masukan nyata selalu ASCII; perlakuan tepi:
    // potong spasi/tab/CR/LF di kedua ujung byte mentah,
    // dan tolak byte >= 0x80 (akan jadi U+FFFD -> char
    // tak dikenal -> null di Kotlin juga).
    let mut s = input;
    while let Some((&first, rest)) = s.split_first() {
        if matches!(first, b' ' | b'\t' | b'\n' | b'\r' | 0x0B | 0x0C) {
            s = rest;
        } else {
            break;
        }
    }
    while let Some((&last, rest)) = s.split_last() {
        if matches!(last, b' ' | b'\t' | b'\n' | b'\r' | 0x0B | 0x0C) {
            s = rest;
        } else {
            break;
        }
    }
    if s.is_empty() || s.len() % 4 != 0 {
        return None;
    }
    let mut out = Vec::with_capacity(s.len() * 3 / 4);
    let mut i = 0usize;
    while i < s.len() {
        let mut acc: u32 = 0;
        let mut pad = 0usize;
        for j in 0..4 {
            let c = s[i + j];
            if pad > 0 && c != b'=' {
                return None;
            }
            let v = match c {
                b'A'..=b'Z' => (c - b'A') as u32,
                b'a'..=b'z' => (c - b'a' + 26) as u32,
                b'0'..=b'9' => (c - b'0' + 52) as u32,
                b'+' => 62,
                b'/' => 63,
                b'=' => {
                    if j < 2 {
                        return None;
                    }
                    pad += 1;
                    0
                }
                _ => return None,
            };
            acc = (acc << 6) | v;
        }
        if pad > 0 && i + 4 < s.len() {
            return None;
        }
        out.push((acc >> 16) as u8);
        if pad < 2 {
            out.push((acc >> 8) as u8);
        }
        if pad < 1 {
            out.push(acc as u8);
        }
        i += 4;
    }
    Some(out)
}

pub(crate) fn xor_repeating(data: &[u8], key: &[u8]) -> Vec<u8> {
    data.iter()
        .enumerate()
        .map(|(i, b)| b ^ key[i % key.len()])
        .collect()
}

/// String UTF-8 dengan semantik penggantian Java
/// (String(bytes, UTF_8)): urutan tak sah diganti
/// U+FFFD. Rust from_utf8_lossy memakai kebijakan
/// substitusi subbagian maksimal yang sama untuk
/// masukan yang benar-benar muncul dari save asli.
fn java_utf8_string(bytes: &[u8]) -> String {
    String::from_utf8_lossy(bytes).into_owned()
}

/// String(bytes, UTF_8).getBytes(ISO_8859_1) ala Java:
/// decode UTF-8 (dengan U+FFFD), lalu tiap char <=
/// 0xFF jadi byte-nya, char lain jadi '?' (0x3F).
fn java_utf8_to_latin1(bytes: &[u8]) -> Vec<u8> {
    let s = String::from_utf8_lossy(bytes);
    s.chars()
        .map(|c| {
            let v = c as u32;
            if v <= 0xFF {
                v as u8
            } else {
                0x3F
            }
        })
        .collect()
}

/// Kunci nilai dari nama key PLAINTEXT.
/// Badan metode di methods (push108); None saat brain
/// terkunci.
pub fn ec2_value_key(plain_name: &str) -> Option<Vec<u8>> {
    crate::methods::ec2_value_key(plain_name)
}

/// Decrypt nama key ter-obfuscate -> plaintext (port
/// Ec2Save.decryptName). None bila Base64 gagal /
/// brain terkunci.
pub fn ec2_decode_name(raw_name: &str) -> Option<String> {
    let name_key = crate::brain::ec2_name_key();
    if name_key.is_empty() {
        return None;
    }
    let b64 = url_decode_to_bytes(raw_name);
    let decoded = b64_decode_strict(&b64)?;
    let latin1 = java_utf8_to_latin1(&decoded);
    let plain = xor_repeating(&latin1, name_key);
    Some(java_utf8_string(&plain))
}

/// Encrypt nama key plaintext -> bentuk simpan (port
/// Ec2Save.encryptName). String kosong saat brain
/// terkunci (gagal tertutup: tidak ada nama tersimpan
/// yang cocok dengan kekosongan itu).
pub fn ec2_encode_name(plain_name: &str) -> String {
    let name_key = crate::brain::ec2_name_key();
    if name_key.is_empty() {
        return String::new();
    }
    let xored = xor_repeating(plain_name.as_bytes(), name_key);
    // String(xored, ISO_8859_1).getBytes(UTF_8): byte
    // < 0x80 tetap 1 byte, byte >= 0x80 jadi 2 byte.
    let mut utf8 = Vec::with_capacity(xored.len() * 2);
    for &b in &xored {
        if b < 0x80 {
            utf8.push(b);
        } else {
            utf8.push(0xC0 | (b >> 6));
            utf8.push(0x80 | (b & 0x3F));
        }
    }
    let b64 = b64_encode(&utf8);
    url_encode(b64.as_bytes())
}

/// Decrypt nilai string ter-obfuscate: hasil =
/// konten plaintext diikuti trailer aslinya
/// (pemanggil Kotlin memisahkannya). None bila
/// Base64 gagal / terlalu pendek / brain terkunci.
/// Badan metode di methods (push108).
pub fn ec2_decode_value(plain_name: &str, stored_value: &str) -> Option<Vec<u8>> {
    crate::methods::ec2_decode_value(plain_name, stored_value)
}

/// Encrypt konten baru + trailer asli -> bentuk
/// simpan. Badan metode di methods (push108); None
/// saat brain terkunci.
pub fn ec2_encode_value(plain_name: &str, content: &[u8], trailer: &[u8]) -> Option<String> {
    crate::methods::ec2_encode_value(plain_name, content, trailer)
}

// ================================================================ OTR 2
// Port OtrSave.sealHex (push56): MD5(SEAL_NAME + body
// + SEAL_SALT) sebagai heks huruf kecil 32 char.

pub fn otr_seal(body: &[u8]) -> Option<String> {
    let name = crate::brain::otr_seal_name();
    let salt = crate::brain::otr_seal_salt();
    if name.is_empty() || salt.is_empty() {
        // Brain terkunci: JANGAN hasilkan segel salah.
        return None;
    }
    let mut data = Vec::with_capacity(name.len() + body.len() + salt.len());
    data.extend_from_slice(name);
    data.extend_from_slice(body);
    data.extend_from_slice(salt);
    Some(md5_hex(&data))
}

// ================================================================ Tahu / Food Truck / Pocong
// Port pemetaan nama berkas -> kunci TahuCrypto.kt
// (push21/fetch = salinan root): resolusi nama persis
// sama (Pocong dicek dulu untuk.owndata, lalu
//.owndata Tahu, lalu.own, lalu Food Truck), lalu
// DES/ECB/PKCS5 dengan kunci = 8 byte pertama UTF-8
// kata kunci, di-pad NOL.

/// Rakit nilai kunci keluarga Tahu dari bentuk
/// terpecah di brain (push75): nilai asli =
/// paruh A XOR paruh B per byte. Tidak ada nilai
/// kunci utuh berurutan di.rodata.
fn tahu_assemble(split: &crate::brain::SplitTable, slot: &str) -> Option<String> {
    let (_, a, b) = split.iter().find(|(k, _, _)| k.as_str() == slot)?;
    let bytes: Vec<u8> = a.iter().zip(b.iter()).map(|(x, y)| x ^ y).collect();
    String::from_utf8(bytes).ok()
}

fn tahu_key_for_file(file_name: &str) -> Option<String> {
    let base = file_name.rsplit(['/', '\\']).next().unwrap_or(file_name);
    let lower = base.to_lowercase();
    if lower.ends_with(".owndata") {
        // Pocong Outbreak dicek dulu.
        let stem_full = match base.rfind('.') {
            Some(idx) => &base[..idx],
            None => base,
        };
        let stem = stem_full.to_lowercase();
        for (disk, slot) in [("save_data_beta", "beta"), ("save_data_rilis", "rilis")] {
            if stem == disk || stem.starts_with(&format!("{disk}_")) {
                return tahu_assemble(crate::brain::pocong_table()?, slot);
            }
        }
        return tahu_assemble(crate::brain::tahu_table()?, "walaidwjss2.own");
    }
    if lower.ends_with(".own") {
        return tahu_assemble(crate::brain::tahu_table()?, base);
    }
    // Food Truck: ekstensi dibuang, sufiks export
    // sesudah '_' pertama diabaikan.
    let no_ext = match base.rfind('.') {
        Some(idx) => &base[..idx],
        None => base,
    };
    let stem = no_ext.split('_').next().unwrap_or("").to_lowercase();
    let slot = match stem.as_str() {
        "datadata" => "Data",
        "configdata" => "Config",
        "achievementdata" => "Achievement",
        "analyticdatadata" => "AnalyticData",
        _ => return None,
    };
    tahu_assemble(crate::brain::foodtruck_table()?, slot)
}

/// Nama kunci LOGIS untuk berkas keluarga Tahu —
/// port persis TahuCrypto.keyNameForFile versi Kotlin
/// (yang sejak push77 hanya meneruskan ke sini):
/// - ".owndata": Pocong dicek dulu -> "pocong:<slot>",
/// selain itu nama kunci Tahu "walaidwjss2.own".
/// - ".own": nama berkas itu sendiri bila termasuk
/// himpunan nama yang dikenal (= slot TAHU_KEYS_SPLIT,
/// pencocokan case-sensitive persis seperti
/// KNOWN_OWN_NAMES lama), selain itu None.
/// - selain itu Food Truck -> "foodtruck:<slot>", atau
/// None (fail-closed).
/// Yang dikembalikan adalah NAMA (bukan material
/// kunci) — aman menyeberang ke Kotlin untuk tampilan
/// dan SaveFile.parse. Himpunan nama.own yang dikenal
/// diturunkan dari slot TAHU_KEYS_SPLIT supaya resolver
/// UI tidak bisa berbeda pendapat dengan resolver
/// kunci di tahu_key_for_file.
pub fn tahu_resolve_key_name(file_name: &str) -> Option<String> {
    let base = file_name.rsplit(['/', '\\']).next().unwrap_or(file_name);
    let lower = base.to_lowercase();
    if lower.ends_with(".owndata") {
        // Pocong Outbreak dicek dulu (persis Kotlin).
        let stem_full = match base.rfind('.') {
            Some(idx) => &base[..idx],
            None => base,
        };
        let stem = stem_full.to_lowercase();
        for (disk, slot) in [("save_data_beta", "beta"), ("save_data_rilis", "rilis")] {
            if stem == disk || stem.starts_with(&format!("{disk}_")) {
                return Some(format!("pocong:{slot}"));
            }
        }
        return Some("walaidwjss2.own".to_string());
    }
    if lower.ends_with(".own") {
        if crate::brain::tahu_table()
            .map(|t| t.iter().any(|(k, _, _)| k == base))
            .unwrap_or(false)
        {
            return Some(base.to_string());
        }
        return None;
    }
    // Food Truck: ekstensi dibuang, sufiks export
    // sesudah '_' pertama diabaikan (persis Kotlin).
    let no_ext = match base.rfind('.') {
        Some(idx) => &base[..idx],
        None => base,
    };
    let stem = no_ext.split('_').next().unwrap_or("").to_lowercase();
    let slot = match stem.as_str() {
        "datadata" => "Data",
        "configdata" => "Config",
        "achievementdata" => "Achievement",
        "analyticdatadata" => "AnalyticData",
        _ => return None,
    };
    Some(format!("foodtruck:{slot}"))
}

fn tahu_des_key(key_str: &str) -> [u8; 8] {
    let raw = key_str.as_bytes();
    let mut out = [0u8; 8];
    let take = raw.len().min(8);
    out[..take].copy_from_slice(&raw[..take]);
    out
}

/// Decrypt seluruh isi berkas save keluarga Tahu
/// menurut namanya; None bila nama tak dikenal atau
/// DES gagal (persis decrypt lama dengan keyStr dari
/// keyForFile).
pub fn tahu_decrypt(file_name: &str, data: &[u8]) -> Option<Vec<u8>> {
    let key = tahu_key_for_file(file_name)?;
    des_decrypt(&tahu_des_key(&key), data)
}

/// Encrypt plaintext untuk nama berkas keluarga Tahu.
pub fn tahu_encrypt(file_name: &str, data: &[u8]) -> Option<Vec<u8>> {
    let key = tahu_key_for_file(file_name)?;
    des_encrypt(&tahu_des_key(&key), data)
}

// ================================================================ Servis Jaya
// Port ServisJayaCrypto.kt: berkas teks
// "SJE1:" + Base64( IV(16) || AES-256-CBC/PKCS7 ||
// HMAC-SHA256(32) ); kunci dari SHA-256(SECRET +
// "::enc" / "::mac"). SECRET hanya ada di sini.

fn sj_enc_key() -> Option<Vec<u8>> {
    let secret = crate::brain::sj_secret()?;
    Some(sha256(format!("{secret}::enc").as_bytes()))
}

fn sj_mac_key() -> Option<Vec<u8>> {
    let secret = crate::brain::sj_secret()?;
    Some(sha256(format!("{secret}::mac").as_bytes()))
}

/// True bila `bytes` adalah berkas Servis Jaya —
/// port persis ServisJayaCrypto.isServisJayaFile versi
/// Kotlin (yang sejak push77 hanya meneruskan ke sini):
/// BOM UTF-8 (EF BB BF) dilewati, lalu byte spasi /
/// \n / \r / \t dilewati, lalu isi harus berawalan
/// magic format. Bekerja pada BYTE mentah — berbeda
/// dari sj_decrypt yang men-trim teks utuh (keduanya
/// memang berbeda sejak versi Kotlin; dipertahankan).
pub fn sj_is_servis_jaya(bytes: &[u8]) -> bool {
    let mut i = 0;
    if bytes.len() >= 3 && bytes[0] == 0xEF && bytes[1] == 0xBB && bytes[2] == 0xBF {
        i = 3;
    }
    while i < bytes.len() && matches!(bytes[i], b' ' | b'\n' | b'\r' | b'\t') {
        i += 1;
    }
    bytes.len() - i >= 5 && &bytes[i..i + 5] == b"SJE1:"
}

/// Decrypt isi berkas SJE1 -> plaintext; None bila
/// format/HMAC/padding gagal (persis decrypt lama).
pub fn sj_decrypt(bytes: &[u8]) -> Option<Vec<u8>> {
    let mut text = String::from_utf8_lossy(bytes).into_owned();
    if let Some(stripped) = text.strip_prefix('\u{FEFF}') {
        text = stripped.to_string();
    }
    let text = text.trim();
    let rest = text.strip_prefix("SJE1:")?;
    let raw = b64_decode_lenient(rest.as_bytes())?;
    if raw.len() < 64 || (raw.len() - 48) % 16 != 0 {
        return None;
    }
    let body = &raw[..raw.len() - 32];
    let tag = &raw[raw.len() - 32..];
    if hmac_sha256(&sj_mac_key()?, body) != tag {
        return None;
    }
    let iv = &raw[..16];
    let ct = &raw[16..raw.len() - 32];
    aes_cbc_decrypt(&sj_enc_key()?, iv, ct)
}

/// Encrypt plaintext -> isi berkas SJE1 utuh (IV acak
/// baru dari /dev/urandom, seperti SecureRandom di
/// encrypt lama — byte berkas memang selalu berbeda).
pub fn sj_encrypt(plain: &[u8]) -> Option<Vec<u8>> {
    let mut iv = [0u8; 16];
    read_urandom(&mut iv)?;
    let ct = aes_cbc_encrypt(&sj_enc_key()?, &iv, plain)?;
    let mut body = iv.to_vec();
    body.extend_from_slice(&ct);
    let tag = hmac_sha256(&sj_mac_key()?, &body);
    let mut raw = body;
    raw.extend_from_slice(&tag);
    let mut out = b"SJE1:".to_vec();
    out.extend_from_slice(b64_encode(&raw).as_bytes());
    Some(out)
}

fn read_urandom(buf: &mut [u8]) -> Option<()> {
    use std::io::Read;
    let mut f = std::fs::File::open("/dev/urandom").ok()?;
    f.read_exact(buf).ok()?;
    Some(())
}

// ================================================================ Criminal Case
// Port CriminalCaseCrypto.pbkdf2HmacSha256:
// PBKDF2-HMAC-SHA256 standar (material dari
// blank.png pengguna — password/salt masukan runtime,
// yang pindah ke Rust hanya algoritma derivasinya).

pub fn cc_derive_key(password: &[u8], salt: &[u8], iterations: i32, dk_len: i32) -> Option<Vec<u8>> {
    if iterations < 1 || dk_len < 0 {
        return None;
    }
    let dk_len = dk_len as usize;
    let mut out = Vec::with_capacity(dk_len);
    let mut block: u32 = 1;
    while out.len() < dk_len {
        let mut first = salt.to_vec();
        first.extend_from_slice(&block.to_be_bytes());
        let mut u = hmac_sha256(password, &first);
        let mut t = u.clone();
        let mut i = 1;
        while i < iterations {
            u = hmac_sha256(password, &u);
            for j in 0..t.len() {
                t[j] ^= u[j];
            }
            i += 1;
        }
        let take = (32 - 0).min(dk_len - out.len());
        out.extend_from_slice(&t[..take]);
        block += 1;
    }
    Some(out)
}

// ================================================================ SimCity segel
// Kunci segel diturunkan dari isi appdata.i3d oleh
// modul vault_methods (push108 lapis 2 — badan
// penurunan tidak di-commit) memakai tabel
// substitusi dari berkas data sc_tables.bin
// (tertanam TERENCODE sejak push74, lihat
// sc_tables). Berkas i3d tidak sah -> gagal
// tertutup (None).

/// Tabel substitusi segel dari brain (push108
/// runtime; dulu payload terencode push74). Kosong
/// saat brain terkunci.
fn sc_tables() -> &'static [u8] {
    crate::brain::sc_tables()
}

/// Turunkan kunci segel 64 byte dari isi appdata.i3d;
/// None bila berkas tidak sah (fail-closed, sama
/// seperti deriveKey lama).
/// Badan metode di methods (push108); tabel
/// substitusi dari brain diserahkan sebagai
/// parameter.
pub fn sc_derive_key(i3d_bytes: &[u8]) -> Option<Vec<u8>> {
    crate::methods::sc_derive_key(i3d_bytes, sc_tables())
}

/// HMAC-SHA1 (yang dipakai segel SimCity).
pub fn sc_hmac_sha1(key: &[u8], data: &[u8]) -> Vec<u8> {
    hmac_sha1(key, data)
}

// ================================================================ PC Simulator
// Port PcSimulatorCrypto.xorText: XOR tiap code unit
// UTF-16 dengan 129. Jembatan Kotlin menyerahkan
// byte UTF-16LE supaya semantik code unit persis
// (termasuk pasangan surrogate).

pub fn pc_xor_utf16le(data: &[u8]) -> Vec<u8> {
    let mut out = data.to_vec();
    for pair in out.chunks_exact_mut(2) {
        let v = u16::from_le_bytes([pair[0], pair[1]]) ^ 129;
        pair.copy_from_slice(&v.to_le_bytes());
    }
    out
}

// ================================================================ Pou
// Port PouSave.kt (push25) — migrasi fase 2 langkah 1
// (rust-vault/DESIGN.md §4). SharedPreferences
// me.pou.app_preferences.xml: XML polos, integritas =
// MD5 hex "p@v_" + version + state + session (atau
// literal "null" untuk version < 3, key `stateCheck`).
// Tanpa kunci aplikasi — yang pindah adalah seluruh
// parser/builder + aturan checksum supaya DEX tidak
// lagi memuat logika format ini.
//
// Semantik direplikasi persis dari Kotlin, termasuk
// yang tidak kasat mata:
// - split('\n') Kotlin mempertahankan string kosong
//  ekor; trim Kotlin = Character.isWhitespace ||
//  isSpaceChar (termasuk 0x1C..=0x1F, tanpa 0x85);
// - dua regex Kotlin (SELF_CLOSE / PAIR) ditulis ulang
//  manual (crate ini tanpa regex): kelas [^"] boleh
//  memuat \r, sedangkan (.*) pada PAIR tidak boleh
//  memuat pemutus baris (\n \r U+0085 U+2028 U+2029)
//  dan rakus sampai "</string>" terakhir;
// - xmlUnescape: entitas bernama + numerik &#NN; /
//  &#xNN;, jendela pencarian ';' <= 10 unit UTF-16
//  (di sini dihitung per char — identik untuk entitas
//  ASCII mana pun, satu-satunya yang bisa ter-decode).
// Dua divergensi patologis yang disadari (tidak ada di
// save nyata): entitas numerik yang menamai code point
// surrogate (U+D800..U+DFFF) — Java Character.toChars
// menerimanya sebagai surrogate lepas yang tidak bisa
// diwakili String Rust — di sini dibiarkan literal;
// dan digit non-ASCII pada entitas numerik (Character
//.digit Kotlin menerimanya, parser Rust ASCII-saja).

/// Satu entri SharedPreferences Pou (cermin Entry Kotlin).
#[derive(Clone, Debug, PartialEq)]
pub struct PouEntry {
    pub tag: String,
    pub name: String,
    pub value: String,
    pub indent: String,
    pub raw_line: String,
}

/// Dokumen Pou ter-parse (cermin Document Kotlin).
#[derive(Clone, Debug, PartialEq)]
pub struct PouDocument {
    pub header: String,
    pub entries: Vec<PouEntry>,
    pub footer: String,
}

/// whitespace ala Kotlin trim/isBlank:
/// Character.isWhitespace || isSpaceChar di JVM.
fn pou_kotlin_ws(c: char) -> bool {
    (c.is_whitespace() && c != '\u{85}') || ('\u{1c}'..='\u{1f}').contains(&c)
}

fn pou_trim(s: &str) -> &str {
    s.trim_matches(pou_kotlin_ws)
}

fn pou_is_blank(s: &str) -> bool {
    s.chars().all(pou_kotlin_ws)
}

/// \s pada regex Java: [ \t\n\x0B\f\r].
fn pou_regex_ws(c: char) -> bool {
    matches!(c, ' ' | '\t' | '\n' | '\u{b}' | '\u{c}' | '\r')
}

/// Pemutus baris untuk '.' pada regex Java.
fn pou_line_terminator(c: char) -> bool {
    matches!(c, '\n' | '\r' | '\u{85}' | '\u{2028}' | '\u{2029}')
}

/// Hasil SELF_CLOSE Kotlin:
/// ^(\s*)<(int|float|long|boolean) name="([^"]*)" value="([^"]*)" />$
/// -> (indent, tag, nama mentah, nilai mentah).
fn pou_match_self_close(line: &str) -> Option<(String, String, String, String)> {
    let chars: Vec<char> = line.chars().collect();
    let mut i = 0usize;
    while i < chars.len() && pou_regex_ws(chars[i]) {
        i += 1;
    }
    let indent: String = chars[..i].iter().collect();
    let rest: String = chars[i..].iter().collect();
    let rest = rest.strip_prefix('<')?;
    let mut tag: Option<&str> = None;
    for cand in ["int", "float", "long", "boolean"] {
        if let Some(tail) = rest.strip_prefix(cand) {
            if tail.starts_with(" name=\"") {
                tag = Some(cand);
                break;
            }
        }
    }
    let tag = tag?;
    let after_tag = &rest[tag.len()..];
    let after_name_open = after_tag.strip_prefix(" name=\"")?;
    let q = after_name_open.find('"')?;
    let raw_name = &after_name_open[..q];
    let after_value_open = after_name_open[q..].strip_prefix("\" value=\"")?;
    let q2 = after_value_open.find('"')?;
    let raw_value = &after_value_open[..q2];
    if &after_value_open[q2..] != "\" />" {
        return None;
    }
    Some((
        indent,
        tag.to_string(),
        raw_name.to_string(),
        raw_value.to_string(),
    ))
}

/// Hasil PAIR Kotlin:
/// ^(\s*)<string name="([^"]*)">(.*)</string>$
/// -> (indent, nama mentah, nilai mentah).
fn pou_match_pair(line: &str) -> Option<(String, String, String)> {
    let chars: Vec<char> = line.chars().collect();
    let mut i = 0usize;
    while i < chars.len() && pou_regex_ws(chars[i]) {
        i += 1;
    }
    let indent: String = chars[..i].iter().collect();
    let rest: String = chars[i..].iter().collect();
    let after_open = rest.strip_prefix("<string name=\"")?;
    let q = after_open.find('"')?;
    let raw_name = &after_open[..q];
    let after_name = after_open[q..].strip_prefix("\">")?;
    let raw_value = after_name.strip_suffix("</string>")?;
    if raw_value.chars().any(pou_line_terminator) {
        return None;
    }
    Some((indent, raw_name.to_string(), raw_value.to_string()))
}

/// Escape teks elemen XML (& < >) — port xmlEscapeText.
pub fn pou_xml_escape_text(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for c in s.chars() {
        match c {
            '&' => out.push_str("&amp;"),
            '<' => out.push_str("&lt;"),
            '>' => out.push_str("&gt;"),
            _ => out.push(c),
        }
    }
    out
}

/// Escape nilai atribut XML (& < > " ') — port xmlEscapeAttr.
pub fn pou_xml_escape_attr(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for c in s.chars() {
        match c {
            '&' => out.push_str("&amp;"),
            '<' => out.push_str("&lt;"),
            '>' => out.push_str("&gt;"),
            '"' => out.push_str("&quot;"),
            '\'' => out.push_str("&apos;"),
            _ => out.push(c),
        }
    }
    out
}

/// Parse int ala Kotlin String.toInt(radix) untuk
/// entitas numerik: tanda +/- opsional + digit ASCII;
/// None bila gagal / meluap (Kotlin melempar, ditangkap
/// pemanggil menjadi entitas dibiarkan literal).
fn pou_parse_entity_int(digits: &str, radix: u32) -> Option<i64> {
    if digits.is_empty() {
        return None;
    }
    let (sign, body) = match digits.strip_prefix('-') {
        Some(rest) => (-1i64, rest),
        None => (1i64, digits.strip_prefix('+').unwrap_or(digits)),
    };
    if body.is_empty() || !body.chars().all(|c| c.is_digit(radix)) {
        return None;
    }
    let v = i64::from_str_radix(body, radix).ok()?;
    Some(sign * v)
}

/// Decode entitas XML bernama + numerik — port xmlUnescape.
pub fn pou_xml_unescape(s: &str) -> String {
    if !s.contains('&') {
        return s.to_string();
    }
    let chars: Vec<char> = s.chars().collect();
    let mut out = String::with_capacity(s.len());
    let mut i = 0usize;
    while i < chars.len() {
        let c = chars[i];
        if c == '&' {
            let semi = (i..chars.len()).find(|&j| chars[j] == ';');
            if let Some(semi) = semi {
                if semi > i && semi - i <= 10 {
                    let ent: String = chars[i + 1..semi].iter().collect();
                    let decoded: Option<String> = match ent.as_str() {
                        "amp" => Some("&".to_string()),
                        "lt" => Some("<".to_string()),
                        "gt" => Some(">".to_string()),
                        "quot" => Some("\"".to_string()),
                        "apos" => Some("'".to_string()),
                        _ => {
                            let num = if let Some(hex) = ent
                                .strip_prefix("#x")
                                .or_else(|| ent.strip_prefix("#X"))
                            {
                                pou_parse_entity_int(hex, 16)
                            } else if let Some(dec) = ent.strip_prefix('#') {
                                pou_parse_entity_int(dec, 10)
                            } else {
                                None
                            };
                            num.and_then(|v| {
                                if (0..=0x10FFFF).contains(&v) {
                                    char::from_u32(v as u32).map(|ch| ch.to_string())
                                } else {
                                    None
                                }
                            })
                        }
                    };
                    if let Some(d) = decoded {
                        out.push_str(&d);
                        i = semi + 1;
                        continue;
                    }
                }
            }
        }
        out.push(c);
        i += 1;
    }
    out
}

/// Parse teks file -> PouDocument, atau None bila
/// bukan struktur SharedPreferences yang dikenal
/// (fail-closed persis PouSave.parse).
pub fn pou_parse(text: &str) -> Option<PouDocument> {
    if !text.starts_with("<?xml") {
        return None;
    }
    let lines: Vec<&str> = text.split('\n').collect();
    if lines.len() < 4 {
        return None;
    }
    if !lines[0].starts_with("<?xml") {
        return None;
    }
    if pou_trim(lines[1]) != "<map>" {
        return None;
    }
    let last_is_empty = lines.last().map(|l| l.is_empty()).unwrap_or(false);
    let last_idx = if last_is_empty {
        lines.len() - 2
    } else {
        lines.len() - 1
    };
    if last_idx < 2 || pou_trim(lines[last_idx]) != "</map>" {
        return None;
    }
    let header = format!("{}\n{}\n", lines[0], lines[1]);
    let footer = if last_is_empty {
        "</map>\n".to_string()
    } else {
        "</map>".to_string()
    };
    let mut entries: Vec<PouEntry> = Vec::new();
    let mut seen: Vec<String> = Vec::new();
    for line in &lines[2..last_idx] {
        if pou_is_blank(line) {
            return None;
        }
        if line.contains("<set") {
            return None;
        }
        if let Some((indent, tag, raw_name, raw_value)) = pou_match_self_close(line) {
            let name = pou_xml_unescape(&raw_name);
            if seen.contains(&name) {
                return None;
            }
            seen.push(name.clone());
            entries.push(PouEntry {
                tag,
                name,
                value: pou_xml_unescape(&raw_value),
                indent,
                raw_line: line.to_string(),
            });
            continue;
        }
        let (indent, raw_name, raw_value) = pou_match_pair(line)?;
        let name = pou_xml_unescape(&raw_name);
        if seen.contains(&name) {
            return None;
        }
        seen.push(name.clone());
        entries.push(PouEntry {
            tag: "string".to_string(),
            name,
            value: pou_xml_unescape(&raw_value),
            indent,
            raw_line: line.to_string(),
        });
    }
    if entries.is_empty() {
        return None;
    }
    Some(PouDocument {
        header,
        entries,
        footer,
    })
}

/// True bila dokumen ini save Pou (port isPou).
pub fn pou_is_pou(doc: &PouDocument) -> bool {
    let state = doc
        .entries
        .iter()
        .any(|e| e.tag == "string" && e.name == "state");
    let check = doc
        .entries
        .iter()
        .any(|e| e.tag == "string" && (e.name == "check" || e.name == "stateCheck"));
    let version = doc
        .entries
        .iter()
        .any(|e| e.tag == "int" && e.name == "version");
    state && check && version
}

/// Versi dokumen: entri bernama `version` pertama
/// (tag apa pun), trim + parse int; bawaan 4.
fn pou_doc_version(doc: &PouDocument) -> i32 {
    doc.entries
        .iter()
        .find(|e| e.name == "version")
        .and_then(|e| pou_trim(&e.value).parse::<i32>().ok())
        .unwrap_or(4)
}

/// Nama key checksum menurut versi (port checkKeyName).
pub fn pou_check_key_name(doc: &PouDocument) -> String {
    if pou_doc_version(doc) < 3 {
        "stateCheck".to_string()
    } else {
        "check".to_string()
    }
}

/// Key yang dikunci dari edit (port isReadOnly —
/// Kotlin menerima Entry tetapi hanya membaca nama).
pub fn pou_is_read_only(name: &str) -> bool {
    matches!(name, "check" | "stateCheck" | "session" | "version" | "revision")
}

/// Catatan per key (port noteFor; teks persis Kotlin).
pub fn pou_note_for(name: &str) -> Option<&'static str> {
    match name {
        "state" => Some(
            "State game Pou (JSON plaintext). Checksum MD5 dihitung ulang otomatis saat simpan.",
        ),
        "check" | "stateCheck" => {
            Some("Checksum MD5 state — dihitung ulang otomatis, tidak bisa diedit.")
        }
        "session" => Some("Cookie sesi server — tidak bisa diedit."),
        "version" | "revision" => Some("Ikut menentukan checksum — tidak bisa diedit."),
        _ => None,
    }
}

/// MD5 hex huruf kecil dari rumus checksum Pou
/// (port computeCheck).
pub fn pou_compute_check(version: i32, state: &str, session: Option<&str>) -> String {
    let tail = if version < 3 {
        "null"
    } else {
        session.unwrap_or("")
    };
    let input = format!("p@v_{}{}{}", version, state, tail);
    md5_hex(input.as_bytes())
}

/// Rakit ulang tanpa edit — byte-identik (port buildRaw).
pub fn pou_build_raw(doc: &PouDocument) -> String {
    let mut out = String::new();
    out.push_str(&doc.header);
    for e in &doc.entries {
        out.push_str(&e.raw_line);
        out.push('\n');
    }
    out.push_str(&doc.footer);
    out
}

fn pou_edited_line(e: &PouEntry, value: &str) -> String {
    if e.tag == "string" {
        format!(
            "{}<string name=\"{}\">{}</string>",
            e.indent,
            pou_xml_escape_attr(&e.name),
            pou_xml_escape_text(value)
        )
    } else {
        format!(
            "{}<{} name=\"{}\" value=\"{}\" />",
            e.indent,
            e.tag,
            pou_xml_escape_attr(&e.name),
            pou_xml_escape_attr(value)
        )
    }
}

/// Rakit ulang dari teks editor per indeks (None =
/// tidak diedit). Bila `state` diedit, check/stateCheck
/// dihitung ulang; selain itu check dibiarkan
/// (port build).
pub fn pou_build(doc: &PouDocument, edited: &[Option<String>]) -> Option<String> {
    if edited.len() != doc.entries.len() {
        return None;
    }
    let mut values: Vec<String> = doc
        .entries
        .iter()
        .enumerate()
        .map(|(i, e)| edited[i].clone().unwrap_or_else(|| e.value.clone()))
        .collect();
    let state_idx = doc
        .entries
        .iter()
        .position(|e| e.tag == "string" && e.name == "state");
    if let Some(si) = state_idx {
        if edited[si].is_some() {
            let version = pou_doc_version(doc);
            let session = doc
                .entries
                .iter()
                .find(|e| e.name == "session")
                .map(|e| e.value.clone());
            let check_name = pou_check_key_name(doc);
            let check_idx = doc
                .entries
                .iter()
                .position(|e| e.tag == "string" && e.name == check_name);
            if let Some(ci) = check_idx {
                let new_check =
                    pou_compute_check(version, &values[si].clone(), session.as_deref());
                values[ci] = new_check;
            }
        }
    }
    let mut out = String::new();
    out.push_str(&doc.header);
    for (i, e) in doc.entries.iter().enumerate() {
        if edited[i].is_none() && values[i] == e.value {
            out.push_str(&e.raw_line);
        } else {
            out.push_str(&pou_edited_line(e, &values[i]));
        }
        out.push('\n');
    }
    out.push_str(&doc.footer);
    Some(out)
}

// ================================================================ Tabel data
// ec2_items.txt + simcity_layout_data.txt tertanam di
//.so — sejak push74 dalam keadaan TERENCODE: build.rs
// meng-XOR payload data/ dengan keystream
// (src/table_codec.rs) ke OUT_DIR, yang tertanam di
// sini; jalur di bawah mendekodenya sekali (OnceLock)
// saat pertama dipakai. API vault TIDAK berubah dan
//.rodata.so tidak lagi memuat teks tabel mentah.

static EC2_ITEMS_ENC: &[u8] = include_bytes!(concat!(env!("OUT_DIR"), "/ec2_items.enc"));
static SIMCITY_LAYOUT_ENC: &[u8] =
    include_bytes!(concat!(env!("OUT_DIR"), "/simcity_layout_data.enc"));
static HELP_TEXTS_ENC: &[u8] = include_bytes!(concat!(env!("OUT_DIR"), "/help_texts.enc"));

fn table_bytes(table: &str) -> Option<&'static [u8]> {
    use std::sync::OnceLock;
    static EC2_ITEMS: OnceLock<Vec<u8>> = OnceLock::new();
    static SIMCITY_LAYOUT: OnceLock<Vec<u8>> = OnceLock::new();
    static HELP_TEXTS: OnceLock<Vec<u8>> = OnceLock::new();
    match table {
        "ec2_items" => Some(EC2_ITEMS.get_or_init(|| {
            crate::table_codec::apply_keystream(EC2_ITEMS_ENC, crate::table_codec::TAG_EC2_ITEMS)
        })),
        "simcity_layout_data" => Some(SIMCITY_LAYOUT.get_or_init(|| {
            crate::table_codec::apply_keystream(
                SIMCITY_LAYOUT_ENC,
                crate::table_codec::TAG_SIMCITY_LAYOUT,
            )
        })),
        // push77: teks bantuan UI (toast "file tidak
        // dikenal") — dipindah dari literal raksasa di
        // MainActivity ke tabel terencode yang sama.
        "help_texts" => Some(HELP_TEXTS.get_or_init(|| {
            crate::table_codec::apply_keystream(HELP_TEXTS_ENC, crate::table_codec::TAG_HELP_TEXTS)
        })),
        _ => None,
    }
}

/// Seluruh isi tabel sebagai byte mentah.
pub fn vault_table_all(table: &str) -> Option<Vec<u8>> {
    table_bytes(table).map(|b| b.to_vec())
}

/// Satu baris tabel menurut kuncinya: baris data
/// (bukan komentar '#', bukan kosong) pertama yang
/// medan pertamanya (sebelum TAB pertama) == key;
/// hasil = sisa baris sesudah TAB pertama ("" bila
/// baris tak punya TAB). None bila tak ada.
pub fn vault_table_get(table: &str, key: &str) -> Option<String> {
    let text = std::str::from_utf8(table_bytes(table)?).ok()?;
    for line in text.split('\n') {
        let line = line.strip_suffix('\r').unwrap_or(line);
        if line.is_empty() || line.starts_with('#') {
            continue;
        }
        let (first, rest) = match line.find('\t') {
            Some(idx) => (&line[..idx], &line[idx + 1..]),
            None => (line, ""),
        };
        if first == key {
            return Some(rest.to_string());
        }
    }
    None
}

/// Semua baris yang diawali prefix, digabung '\n'
/// (tanpa newline penutup). "" bila tak ada.
pub fn vault_table_list(table: &str, prefix: &str) -> Option<String> {
    let text = std::str::from_utf8(table_bytes(table)?).ok()?;
    let hits: Vec<&str> = text
        .split('\n')
        .map(|l| l.strip_suffix('\r').unwrap_or(l))
        .filter(|l| l.starts_with(prefix))
        .collect();
    Some(hits.join("\n"))
}

// ================================================================ Update aplikasi
// Dekripsi blob info update (push84): sumber update
// aplikasi = berkas update.txt di GitHub Gist secret
// milik user (push85; wadah daring generik — skema
// redirect hozinking.my.id lama tidak pernah diisi
// datanya, dan Pastebin tidak jadi dipakai). Wadah
// TIDAK memakai fitur password bawaannya (endpoint
// raw tidak menyerahkan isi berpassword ke aplikasi);
// sebagai gantinya ISI berkas dienkripsi sendiri
// oleh pembuatnya:
//
//  blob = base64( salt[16] || iv[12] || ciphertext )
//  kunci = PBKDF2-HMAC-SHA256(password, salt,
//  UPDATE_PBKDF2_ITERATIONS, 32 byte)
//  cipher = AES-256-GCM (tag 16 byte menempel di
//  akhir ciphertext — format WebCrypto, supaya
//  alat pembuat paste HTML Kas menghasilkan
//  blob yang persis bisa dibuka di sini)
//
// Plaintext hasil dekripsi = teks key=value yang
// di-parse UpdateChecker (Kotlin). Fungsi ini
// FAIL-CLOSED total: format salah / password salah /
// tag GCM tidak cocok / plaintext bukan UTF-8 ->
// None, dan Kotlin menganggapnya "tidak ada info
// update" (senyap, tanpa crash).
//
// Password TIDAK pernah dilihat Kotlin (Pola A): ia
// hidup di sini sebagai dua paruh XOR (pola
// *_KEYS_SPLIT push75), dirakit hanya di memori saat
// derivasi. PASSWORD FINAL pilihan Kas TERPASANG
// sejak push85 (diganti dari berkas aman mode-600
// milik Kas; nilainya tidak ditulis di berkas mana
// pun selain sebagai dua paruh XOR di vault_keys);
// mengganti password TIDAK mengubah format blob.
// push108: kedua paruh kini tinggal di vault_keys
// (disuntikkan dari luar repo), bukan di berkas ini.

/// Iterasi PBKDF2 blob update. WAJIB sama dengan alat
/// pembuat paste (tools/paste-maker.html) dan vektor
/// uji di gate_work/gen_vector.mjs.
pub const UPDATE_PBKDF2_ITERATIONS: u32 = 100_000;


fn update_password() -> Vec<u8> {
    // Paruh-paruhnya hidup di brain (push108 runtime);
    // brain terkunci -> kosong -> penurunan kunci blob
    // gagal di GCM (fail-closed).
    let a = crate::brain::update_password_a().unwrap_or(&[]);
    let b = crate::brain::update_password_b().unwrap_or(&[]);
    a.iter().zip(b.iter()).map(|(a, b)| a ^ b).collect()
}

/// Dekripsi blob info update -> plaintext key=value.
/// None untuk SEMUA kegagalan (fail-closed).
pub fn update_decrypt_paste(blob_b64: &str) -> Option<String> {
    use aes_gcm::aead::{Aead, KeyInit, Payload};
    use aes_gcm::{Aes256Gcm, Nonce};

    // Wadah menyerahkan teks apa adanya; whitespace
    // (newline pembungkus / spasi tepi dari tempelan)
    // dibuang semua sebelum decode ketat.
    let cleaned: Vec<u8> = blob_b64
        .bytes()
        .filter(|b| !matches!(b, b' ' | b'\t' | b'\n' | b'\r' | 0x0B | 0x0C))
        .collect();
    let raw = b64_decode_strict(&cleaned)?;
    // salt 16 + iv 12 + tag 16 = minimal 44 byte.
    if raw.len() < 16 + 12 + 16 {
        return None;
    }
    let (salt, rest) = raw.split_at(16);
    let (iv, ciphertext) = rest.split_at(12);

    let mut key = [0u8; 32];
    pbkdf2::pbkdf2::<HmacSha256>(&update_password(), salt, UPDATE_PBKDF2_ITERATIONS, &mut key)
        .ok()?;
    let cipher = Aes256Gcm::new_from_slice(&key).ok()?;
    let plain = cipher
        .decrypt(
            Nonce::from_slice(iv),
            Payload { msg: ciphertext, aad: &[] },
        )
        .ok()?;
    String::from_utf8(plain).ok()
}

// ================================================================ PUBG pak
// Penampil baca-saja.pak PUBG Mobile (push99): skema
// dari blob terenkode pubg_pak_data.enc (TAG_PUBG_PAK),
// registry handle terbuka di memori proses, pesan
// error terakhir untuk jembatan Kotlin. Mesinnya di
// src/pubg_pak.rs (port pak_extract.py terbukti).

/// Skema PUBG dari payload brain (push108 runtime),
/// dimuat sekali — hanya sesudah brain terbuka
/// (keadaan terkunci TIDAK di-cache).
fn pubg_scheme() -> Option<std::sync::Arc<crate::pubg_pak::Scheme>> {
    use std::sync::OnceLock;
    static SCHEME: OnceLock<Option<std::sync::Arc<crate::pubg_pak::Scheme>>> = OnceLock::new();
    if crate::brain::is_locked() {
        return None;
    }
    SCHEME
        .get_or_init(|| {
            crate::pubg_pak::Scheme::parse(crate::brain::pubg_pak())
                .ok()
                .map(std::sync::Arc::new)
        })
        .clone()
}

/// Kunci AES profil Subway Surfers (push108): nilai
/// tinggal di brain (SUBWAY_PROFILE_KEY); Kotlin
/// menerimanya HANYA lewat jni_subway_profile_key —
/// tidak ada lagi salinan string kunci di sumber
/// Kotlin (dulu SubwaySave.kt). None saat terkunci.
fn subway_profile_key() -> Option<Vec<u8>> {
    let key = crate::brain::subway_profile_key()?;
    if key.len() == 32 {
        Some(key.to_vec())
    } else {
        None
    }
}

// ================================================================ PUBG Lua
// Keystream XOR string bytecode Lua PUBG (push106):
// 32 byte data game di pubg_lua_data.bin, terenkode
// oleh build.rs dengan TAG_PUBG_LUA, didekode sekali
// di sini. Kotlin menerimanya HANYA lewat
// jni_pubg_lua_keystream — tidak ada salinan byte ini
// di sumber Kotlin.

/// Keystream Lua (tepat 32 byte) dari payload brain,
/// dimuat sekali — hanya sesudah brain terbuka
/// (keadaan terkunci TIDAK di-cache).
fn pubg_lua_keystream() -> Option<Vec<u8>> {
    use std::sync::OnceLock;
    static KS: OnceLock<Option<Vec<u8>>> = OnceLock::new();
    if crate::brain::is_locked() {
        return None;
    }
    KS.get_or_init(|| {
        let plain = pubg_lua_plain();
        if plain.len() == 32 {
            Some(plain)
        } else {
            None
        }
    })
    .clone()
}

/// Byte polos payload Lua dari brain (dipakai juga
/// sidik integritas credit di bawah).
fn pubg_lua_plain() -> Vec<u8> {
    crate::brain::pubg_lua().to_vec()
}

// ================================================================ Credit + integritas
// Credit aplikasi (push108): teksnya PUBLIK — payload
// data/credit_text.txt tertanam terencode seperti tabel
// lain dan ditampilkan aplikasi lewat credit_text().
// Yang dijaga adalah KEUTUHANNYA: credit_check()
// menghitung tag SHA-256 atas (teks credit || 0x00 ||
// sidik data tertanam vault) dan membandingkannya
// dengan tag yang diharapkan — sejak model runtime
// tag itu adalah seksi credit di dalam brain, jadi
// pemeriksaan hanya bisa bernilai true SESUDAH brain
// terbuka dengan material asli (brain terkunci ->
// false). Sidik = SHA-256 atas keenam payload
// terdekode dalam urutan tetap, masing-masing
// dibingkai panjang u64 LE (tiga payload sensitif
// kini datang dari brain, tiga benign tetap payload
// tertanam). Menghapus/mengubah teks credit ATAU
// mengganti data tertanam membuat tag tidak cocok.
// Ini penghalang bagi penghapus credit kasual,
// BUKAN benteng: pembedah yang tekun bisa membuang
// pemeriksanya juga (batas ini diterima Kas).

static CREDIT_TEXT_ENC: &[u8] =
    include_bytes!(concat!(env!("OUT_DIR"), "/credit_text.enc"));

/// Byte polos teks credit terdekode.
fn credit_plain() -> Vec<u8> {
    crate::table_codec::apply_keystream(CREDIT_TEXT_ENC, crate::table_codec::TAG_CREDIT_TEXT)
}

/// Teks credit aplikasi untuk ditampilkan; None bila
/// payload tidak sah sebagai UTF-8.
pub fn credit_text() -> Option<String> {
    String::from_utf8(credit_plain()).ok()
}

/// Sidik data tertanam vault: SHA-256 atas payload
/// terdekode (ec2_items, simcity_layout, sc_tables,
/// help_texts, pubg_pak, pubg_lua), dibingkai panjang.
fn vault_data_fingerprint() -> Vec<u8> {
    let payloads: [&[u8]; 6] = [
        table_bytes("ec2_items").unwrap_or(&[]),
        table_bytes("simcity_layout_data").unwrap_or(&[]),
        sc_tables(),
        table_bytes("help_texts").unwrap_or(&[]),
        crate::brain::pubg_pak(),
        crate::brain::pubg_lua(),
    ];
    let mut h = Sha256::new();
    for p in payloads {
        h.update((p.len() as u64).to_le_bytes());
        h.update(p);
    }
    h.finalize().to_vec()
}

/// Pemeriksaan integritas credit: true HANYA bila
/// brain terbuka (tag harapan ada di dalamnya, 32
/// byte) dan tag hitungan cocok persis.
pub fn credit_check() -> bool {
    let expected = match crate::brain::credit_tag() {
        Some(t) if t.len() == 32 => t,
        _ => return false,
    };
    let credit = credit_plain();
    if credit.is_empty() {
        return false;
    }
    let mut h = Sha256::new();
    h.update(&credit);
    h.update([0u8]);
    h.update(vault_data_fingerprint());
    h.finalize().to_vec() == expected
}

fn pubg_handles(
) -> &'static std::sync::Mutex<std::collections::HashMap<i64, std::sync::Arc<crate::pubg_pak::Pak>>> {
    use std::sync::OnceLock;
    static HANDLES: OnceLock<
        std::sync::Mutex<std::collections::HashMap<i64, std::sync::Arc<crate::pubg_pak::Pak>>>,
    > = OnceLock::new();
    HANDLES.get_or_init(|| std::sync::Mutex::new(std::collections::HashMap::new()))
}

fn pubg_last_error() -> &'static std::sync::Mutex<Option<String>> {
    use std::sync::OnceLock;
    static LAST_ERROR: OnceLock<std::sync::Mutex<Option<String>>> = OnceLock::new();
    LAST_ERROR.get_or_init(|| std::sync::Mutex::new(None))
}

fn pubg_set_error(msg: String) {
    if let Ok(mut slot) = pubg_last_error().lock() {
        *slot = Some(msg);
    }
}

fn pubg_open_source(
    source: Box<dyn crate::pubg_pak::PakSource>,
    base_offset: i64,
    total_size: i64,
) -> Result<i64, String> {
    let scheme = pubg_scheme().ok_or_else(|| "skema PUBG gagal dimuat".to_string())?;
    if base_offset < 0 {
        return Err("baseOffset negatif".to_string());
    }
    let total = if total_size <= 0 {
        source
            .size()
            .checked_sub(base_offset as u64)
            .ok_or_else(|| "baseOffset di luar ukuran berkas".to_string())?
    } else {
        total_size as u64
    };
    let pak = crate::pubg_pak::Pak::open(scheme, source, base_offset as u64, total)
        .map_err(|e| e.to_string())?;
    static NEXT_ID: std::sync::atomic::AtomicI64 = std::sync::atomic::AtomicI64::new(1);
    let id = NEXT_ID.fetch_add(1, std::sync::atomic::Ordering::SeqCst);
    pubg_handles()
        .lock()
        .map_err(|_| "kunci registry PUBG rusak".to_string())?
        .insert(id, std::sync::Arc::new(pak));
    Ok(id)
}

fn pubg_get(handle: i64) -> Result<std::sync::Arc<crate::pubg_pak::Pak>, String> {
    pubg_handles()
        .lock()
        .map_err(|_| "kunci registry PUBG rusak".to_string())?
        .get(&handle)
        .cloned()
        .ok_or_else(|| format!("handle PUBG {handle} tidak ditemukan"))
}

// ================================================================ JNI
// Semua fungsi di bawah ini TIDAK diekspor (tanpa
// #[no_mangle], visibilitas bawaan modul): alamatnya
// hanya diserahkan ke JVM lewat RegisterNatives dari
// JNI_OnLoad. Nama + signature harus persis sama
// dengan deklarasi external fun di VaultNative.kt.

use jni::objects::{JBooleanArray, JByteArray, JClass, JObjectArray, JString};
use jni::sys::{jboolean, jbyteArray, jint, jobjectArray, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;

fn out_bytes(env: &mut JNIEnv, result: Option<Vec<u8>>) -> jbyteArray {
    match result {
        Some(out) => env
            .byte_array_from_slice(&out)
            .map(|a| a.into_raw())
            .unwrap_or(std::ptr::null_mut()),
        None => std::ptr::null_mut(),
    }
}

fn out_string(env: &mut JNIEnv, result: Option<String>) -> jstring {
    match result {
        Some(s) => env
            .new_string(s)
            .map(|a| a.into_raw())
            .unwrap_or(std::ptr::null_mut()),
        None => std::ptr::null_mut(),
    }
}

fn in_bytes(env: &mut JNIEnv, arr: &JByteArray) -> Option<Vec<u8>> {
    env.convert_byte_array(arr).ok()
}

fn in_string(env: &mut JNIEnv, s: &JString) -> Option<String> {
    env.get_string(s).ok().map(|g| g.into())
}

extern "system" fn jni_hcr2_decrypt_at<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    container: JByteArray<'local>,
    iv_pos: jint,
) -> jbyteArray {
    let result = (|| {
        if iv_pos < 0 {
            return None;
        }
        hcr2_decrypt_at(&in_bytes(&mut env, &container)?, iv_pos as usize)
    })();
    out_bytes(&mut env, result)
}

extern "system" fn jni_hcr2_encrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    header: JByteArray<'local>,
    iv_pos: jint,
    plain: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| {
        if iv_pos < 0 {
            return None;
        }
        hcr2_encrypt(
            &in_bytes(&mut env, &header)?,
            iv_pos as usize,
            &in_bytes(&mut env, &plain)?,
        )
    })();
    out_bytes(&mut env, result)
}

extern "system" fn jni_hs_apply_keystream<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = in_bytes(&mut env, &data).map(|d| hs_apply_keystream(&d));
    out_bytes(&mut env, result)
}

extern "system" fn jni_hs_keystream_size<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jint {
    hs_keystream_size() as jint
}

extern "system" fn jni_hs_plxe_key_block<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    basename: JString<'local>,
) -> jbyteArray {
    let result = (|| hs_plxe_key_block(&in_string(&mut env, &basename)?))();
    out_bytes(&mut env, result)
}

extern "system" fn jni_hs_plxe_xor<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    keyblock: JByteArray<'local>,
    data: JByteArray<'local>,
    decode: jboolean,
) -> jbyteArray {
    let result = (|| {
        let kb = in_bytes(&mut env, &keyblock)?;
        if kb.is_empty() {
            return None;
        }
        let d = in_bytes(&mut env, &data)?;
        Some(hs_plxe_xor(&kb, &d, decode == JNI_TRUE))
    })();
    out_bytes(&mut env, result)
}

extern "system" fn jni_ec2_decode_name<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    raw_name: JString<'local>,
) -> jstring {
    let result = (|| ec2_decode_name(&in_string(&mut env, &raw_name)?))();
    out_string(&mut env, result)
}

extern "system" fn jni_ec2_encode_name<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    plain_name: JString<'local>,
) -> jstring {
    let result = in_string(&mut env, &plain_name).map(|n| ec2_encode_name(&n));
    out_string(&mut env, result)
}

extern "system" fn jni_ec2_decode_value<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    plain_name: JString<'local>,
    stored: JString<'local>,
) -> jbyteArray {
    let result = (|| {
        ec2_decode_value(
            &in_string(&mut env, &plain_name)?,
            &in_string(&mut env, &stored)?,
        )
    })();
    out_bytes(&mut env, result)
}

extern "system" fn jni_ec2_encode_value<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    plain_name: JString<'local>,
    content: JByteArray<'local>,
    trailer: JByteArray<'local>,
) -> jstring {
    let result = (|| {
        ec2_encode_value(
            &in_string(&mut env, &plain_name)?,
            &in_bytes(&mut env, &content)?,
            &in_bytes(&mut env, &trailer)?,
        )
    })();
    out_string(&mut env, result)
}

extern "system" fn jni_ec2_value_key<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    plain_name: JString<'local>,
) -> jbyteArray {
    let result = in_string(&mut env, &plain_name).and_then(|n| ec2_value_key(&n));
    out_bytes(&mut env, result)
}

extern "system" fn jni_otr_seal<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    body: JByteArray<'local>,
) -> jstring {
    let result = in_bytes(&mut env, &body).and_then(|b| otr_seal(&b));
    out_string(&mut env, result)
}

extern "system" fn jni_tahu_decrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    file_name: JString<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| {
        tahu_decrypt(
            &in_string(&mut env, &file_name)?,
            &in_bytes(&mut env, &data)?,
        )
    })();
    out_bytes(&mut env, result)
}

extern "system" fn jni_tahu_encrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    file_name: JString<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| {
        tahu_encrypt(
            &in_string(&mut env, &file_name)?,
            &in_bytes(&mut env, &data)?,
        )
    })();
    out_bytes(&mut env, result)
}

extern "system" fn jni_tahu_resolve_key_name<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    file_name: JString<'local>,
) -> jstring {
    let result = in_string(&mut env, &file_name).and_then(|n| tahu_resolve_key_name(&n));
    out_string(&mut env, result)
}

extern "system" fn jni_sj_decrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| sj_decrypt(&in_bytes(&mut env, &data)?))();
    out_bytes(&mut env, result)
}

extern "system" fn jni_sj_encrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    plain: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| sj_encrypt(&in_bytes(&mut env, &plain)?))();
    out_bytes(&mut env, result)
}

extern "system" fn jni_sj_is_servis_jaya<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    data: JByteArray<'local>,
) -> jboolean {
    match in_bytes(&mut env, &data) {
        Some(b) if sj_is_servis_jaya(&b) => JNI_TRUE,
        _ => JNI_FALSE,
    }
}

extern "system" fn jni_cc_derive_key<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    password: JByteArray<'local>,
    salt: JByteArray<'local>,
    iterations: jint,
    dk_len: jint,
) -> jbyteArray {
    let result = (|| {
        cc_derive_key(
            &in_bytes(&mut env, &password)?,
            &in_bytes(&mut env, &salt)?,
            iterations,
            dk_len,
        )
    })();
    out_bytes(&mut env, result)
}

extern "system" fn jni_sc_derive_key<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    i3d_bytes: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| sc_derive_key(&in_bytes(&mut env, &i3d_bytes)?))();
    out_bytes(&mut env, result)
}

extern "system" fn jni_sc_hmac_sha1<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    key: JByteArray<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| {
        Some(sc_hmac_sha1(
            &in_bytes(&mut env, &key)?,
            &in_bytes(&mut env, &data)?,
        ))
    })();
    out_bytes(&mut env, result)
}

extern "system" fn jni_pc_xor_utf16<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = in_bytes(&mut env, &data).map(|d| pc_xor_utf16le(&d));
    out_bytes(&mut env, result)
}

extern "system" fn jni_vault_table_all<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    table: JString<'local>,
) -> jbyteArray {
    let result = (|| vault_table_all(&in_string(&mut env, &table)?))();
    out_bytes(&mut env, result)
}

extern "system" fn jni_vault_table_get<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    table: JString<'local>,
    key: JString<'local>,
) -> jstring {
    let result = (|| {
        vault_table_get(
            &in_string(&mut env, &table)?,
            &in_string(&mut env, &key)?,
        )
    })();
    out_string(&mut env, result)
}

extern "system" fn jni_vault_table_list<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    table: JString<'local>,
    prefix: JString<'local>,
) -> jstring {
    let result = (|| {
        vault_table_list(
            &in_string(&mut env, &table)?,
            &in_string(&mut env, &prefix)?,
        )
    })();
    out_string(&mut env, result)
}

/// Baca Array<String> JNI menjadi Vec<String>;
/// elemen null mana pun -> None (fail-closed).
fn in_string_array(env: &mut JNIEnv, arr: &JObjectArray) -> Option<Vec<String>> {
    let len = env.get_array_length(arr).ok()?;
    let mut out = Vec::with_capacity(len as usize);
    for i in 0..len {
        let obj = env.get_object_array_element(arr, i).ok()?;
        if obj.as_raw().is_null() {
            return None;
        }
        let js = JString::from(obj);
        out.push(in_string(env, &js)?);
    }
    Some(out)
}

/// Baca BooleanArray JNI menjadi Vec<bool>.
fn in_bool_array(env: &mut JNIEnv, arr: &JBooleanArray) -> Option<Vec<bool>> {
    let len = env.get_array_length(arr).ok()?;
    let mut buf = vec![0u8; len as usize];
    env.get_boolean_array_region(arr, 0, &mut buf).ok()?;
    Some(buf.iter().map(|&b| b == JNI_TRUE).collect())
}

/// Parse Pou -> array datar: [header, footer,
/// isPou "1"/"0", checkKeyName, lalu per entri
/// (tag, name, value, indent, rawLine)]; null bila
/// parse gagal. Tata letak ini kontrak dengan
/// jembatan di VaultNative.kt — ubah keduanya
/// bersama-sama.
extern "system" fn jni_pou_parse<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    text: JString<'local>,
) -> jobjectArray {
    let result = (|| {
        let doc = pou_parse(&in_string(&mut env, &text)?)?;
        let mut flat: Vec<String> = Vec::with_capacity(4 + doc.entries.len() * 5);
        flat.push(doc.header.clone());
        flat.push(doc.footer.clone());
        flat.push(if pou_is_pou(&doc) { "1".into() } else { "0".into() });
        flat.push(pou_check_key_name(&doc));
        for e in &doc.entries {
            flat.push(e.tag.clone());
            flat.push(e.name.clone());
            flat.push(e.value.clone());
            flat.push(e.indent.clone());
            flat.push(e.raw_line.clone());
        }
        let arr = env
            .new_object_array(
                flat.len() as jni::sys::jsize,
                "java/lang/String",
                jni::objects::JObject::null(),
            )
            .ok()?;
        for (i, s) in flat.iter().enumerate() {
            let js = env.new_string(s).ok()?;
            env.set_object_array_element(&arr, i as jni::sys::jsize, js)
                .ok()?;
        }
        Some(arr)
    })();
    match result {
        Some(arr) => arr.into_raw(),
        None => std::ptr::null_mut(),
    }
}

/// Rakit ulang Pou dari teks asli + edit per indeks
/// ([edited_mask] menandai indeks yang diedit,
/// [edited] teksnya); null bila parse/build gagal.
extern "system" fn jni_pou_build<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    text: JString<'local>,
    edited: JObjectArray<'local>,
    edited_mask: JBooleanArray<'local>,
) -> jstring {
    let result = (|| {
        let doc = pou_parse(&in_string(&mut env, &text)?)?;
        let vals = in_string_array(&mut env, &edited)?;
        let mask = in_bool_array(&mut env, &edited_mask)?;
        if vals.len() != mask.len() {
            return None;
        }
        let edited_opt: Vec<Option<String>> = vals
            .into_iter()
            .zip(mask)
            .map(|(v, m)| if m { Some(v) } else { None })
            .collect();
        pou_build(&doc, &edited_opt)
    })();
    out_string(&mut env, result)
}

/// Rakit ulang Pou tanpa edit (byte-identik);
/// null bila parse gagal.
extern "system" fn jni_pou_build_raw<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    text: JString<'local>,
) -> jstring {
    let result = (|| {
        let doc = pou_parse(&in_string(&mut env, &text)?)?;
        Some(pou_build_raw(&doc))
    })();
    out_string(&mut env, result)
}

/// Checksum MD5 Pou; [session] boleh null
/// (diperlakukan sebagai string kosong / "null"
/// menurut versi, persis computeCheck Kotlin).
extern "system" fn jni_pou_compute_check<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    version: jint,
    state: JString<'local>,
    session: JString<'local>,
) -> jstring {
    let result = (|| {
        let state = in_string(&mut env, &state)?;
        let session = if session.as_raw().is_null() {
            None
        } else {
            Some(in_string(&mut env, &session)?)
        };
        Some(pou_compute_check(version, &state, session.as_deref()))
    })();
    out_string(&mut env, result)
}

extern "system" fn jni_pou_is_read_only<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    name: JString<'local>,
) -> jboolean {
    match in_string(&mut env, &name) {
        Some(n) if pou_is_read_only(&n) => JNI_TRUE,
        _ => JNI_FALSE,
    }
}

extern "system" fn jni_pou_note_for<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    name: JString<'local>,
) -> jstring {
    let result = (|| {
        let n = in_string(&mut env, &name)?;
        Some(pou_note_for(&n).map(|s| s.to_string()))
    })();
    out_string(&mut env, result.flatten())
}

extern "system" fn jni_update_decrypt_paste<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    blob: JString<'local>,
) -> jstring {
    let result = (|| {
        let b = in_string(&mut env, &blob)?;
        update_decrypt_paste(&b)
    })();
    out_string(&mut env, result)
}

// ---- PUBG pak (push99) ------------------------------------------

extern "system" fn jni_pubg_open_path<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    path: JString<'local>,
    base_offset: jni::sys::jlong,
    total_size: jni::sys::jlong,
) -> jni::sys::jlong {
    let result = (|| {
        let p = in_string(&mut env, &path)
            .ok_or_else(|| "path tidak terbaca".to_string())?;
        let src = crate::pubg_pak::FileSource::open_path(&p).map_err(|e| e.to_string())?;
        pubg_open_source(Box::new(src), base_offset, total_size)
    })();
    match result {
        Ok(id) => id,
        Err(e) => {
            pubg_set_error(e);
            0
        }
    }
}

extern "system" fn jni_pubg_open_fd<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    fd: jint,
    base_offset: jni::sys::jlong,
    total_size: jni::sys::jlong,
) -> jni::sys::jlong {
    let result = (|| {
        use std::os::unix::io::FromRawFd;
        let dup_fd = unsafe { libc::dup(fd) };
        if dup_fd < 0 {
            return Err(format!(
                "dup fd {fd} gagal: {}",
                std::io::Error::last_os_error()
            ));
        }
        let file = unsafe { std::fs::File::from_raw_fd(dup_fd) };
        let src = crate::pubg_pak::FileSource::from_file(file).map_err(|e| e.to_string())?;
        pubg_open_source(Box::new(src), base_offset, total_size)
    })();
    match result {
        Ok(id) => id,
        Err(e) => {
            pubg_set_error(e);
            0
        }
    }
}

extern "system" fn jni_pubg_last_error<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jstring {
    let taken = pubg_last_error()
        .lock()
        .ok()
        .and_then(|mut slot| slot.take());
    out_string(&mut env, taken)
}

extern "system" fn jni_pubg_info<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jni::sys::jlong,
) -> jstring {
    let result = pubg_get(handle).map(|pak| {
        format!(
            "{}\n{}\n{}",
            pak.version(),
            pak.mount_point(),
            pak.entries().len()
        )
    });
    match result {
        Ok(s) => out_string(&mut env, Some(s)),
        Err(e) => {
            pubg_set_error(e);
            std::ptr::null_mut()
        }
    }
}

extern "system" fn jni_pubg_entry_count<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jni::sys::jlong,
) -> jint {
    match pubg_get(handle) {
        Ok(pak) => pak.entries().len() as jint,
        Err(e) => {
            pubg_set_error(e);
            0
        }
    }
}

extern "system" fn jni_pubg_entries<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jni::sys::jlong,
    start: jint,
    count: jint,
) -> jstring {
    let result = (|| {
        let pak = pubg_get(handle)?;
        if start < 0 || count < 0 {
            return Err("start/count negatif".to_string());
        }
        let entries = pak.entries();
        let from = (start as usize).min(entries.len());
        let to = ((start as usize) + (count as usize)).min(entries.len());
        let mut lines = Vec::with_capacity(to - from);
        for idx in from..to {
            let e = &entries[idx];
            lines.push(format!(
                "{}\t{}\t{}\t{}\t{}\t{}\t{}\t{}",
                idx,
                e.name.as_deref().unwrap_or(""),
                e.size,
                e.comp_size,
                e.comp_method,
                e.enc_flag,
                e.offset,
                if e.encrypted { 1 } else { 0 }
            ));
        }
        Ok(lines.join("\n"))
    })();
    match result {
        Ok(s) => out_string(&mut env, Some(s)),
        Err(e) => {
            pubg_set_error(e);
            std::ptr::null_mut()
        }
    }
}

extern "system" fn jni_pubg_extract<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jni::sys::jlong,
    idx: jint,
    dest_path: JString<'local>,
) -> jstring {
    let result = (|| {
        let pak = pubg_get(handle)?;
        if idx < 0 {
            return Err("indeks entri negatif".to_string());
        }
        let dest = in_string(&mut env, &dest_path)
            .ok_or_else(|| "destPath tidak terbaca".to_string())?;
        let mut file = std::fs::File::create(&dest)
            .map_err(|e| format!("buat berkas tujuan {dest} gagal: {e}"))?;
        pak.extract_entry(idx as usize, &mut file)
            .map_err(|e| e.to_string())?;
        std::io::Write::flush(&mut file)
            .map_err(|e| format!("flush berkas tujuan gagal: {e}"))?;
        Ok(())
    })();
    match result {
        Ok(()) => std::ptr::null_mut(),
        Err(e) => out_string(&mut env, Some(e)),
    }
}

extern "system" fn jni_pubg_close<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
    handle: jni::sys::jlong,
) {
    if let Ok(mut map) = pubg_handles().lock() {
        map.remove(&handle);
    }
}

extern "system" fn jni_pubg_lua_keystream<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jbyteArray {
    out_bytes(&mut env, pubg_lua_keystream())
}

extern "system" fn jni_subway_profile_key<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jbyteArray {
    out_bytes(&mut env, subway_profile_key())
}

extern "system" fn jni_credit_text<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jstring {
    out_string(&mut env, credit_text())
}

extern "system" fn jni_credit_check<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jboolean {
    if credit_check() {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

// ---- Buka brain (push108, model runtime) ----
// Kode status: 0 berhasil; -1 format brain rusak;
// -2 versi kunci tidak cocok; -3 kunci online salah;
// -4 kunci admin salah; -5 panjang kunci tidak sah;
// -6 isi brain tidak sah. Selagi terkunci semua
// fungsi vault lain gagal tertutup.

extern "system" fn jni_unlock_online<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    key: JByteArray<'local>,
) -> jint {
    let result = (|| {
        let bytes = in_bytes(&mut env, &key)?;
        Some(crate::brain::unlock_online(&bytes))
    })();
    match result {
        Some(Ok(())) => 0,
        Some(Err(e)) => crate::brain::status_code(&e) as jint,
        None => -5,
    }
}

extern "system" fn jni_unlock_admin<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    admin: JString<'local>,
) -> jint {
    let result = (|| {
        let s = in_string(&mut env, &admin)?;
        Some(crate::brain::unlock_admin(&s))
    })();
    match result {
        Some(Ok(())) => 0,
        Some(Err(e)) => crate::brain::status_code(&e) as jint,
        None => -5,
    }
}

extern "system" fn jni_is_locked<'local>(
    _env: JNIEnv<'local>,
    _class: JClass<'local>,
) -> jboolean {
    if crate::brain::is_locked() {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

/// Daftarkan semua fungsi vault ke kelas VaultNative.
/// Dipanggil JNI_OnLoad (lib.rs). Kegagalan di sini
/// TIDAK menggagalkan pemuatan.so (fail-soft):
/// fungsi NativeCrypto lama harus tetap hidup apa pun
/// yang terjadi pada registrasi vault.
pub fn register_vault_natives(env: &mut JNIEnv) -> Result<(), jni::errors::Error> {
    use jni::NativeMethod;
    let class = env.find_class("com/hozinking/tahubulatsavetool/VaultNative")?;
    let methods: &[NativeMethod] = &[
        NativeMethod {
            name: "hcr2DecryptAt".into(),
            sig: "([BI)[B".into(),
            fn_ptr: jni_hcr2_decrypt_at as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "hcr2Encrypt".into(),
            sig: "([BI[B)[B".into(),
            fn_ptr: jni_hcr2_encrypt as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "hsApplyKeystream".into(),
            sig: "([B)[B".into(),
            fn_ptr: jni_hs_apply_keystream as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "hsKeystreamSize".into(),
            sig: "()I".into(),
            fn_ptr: jni_hs_keystream_size as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "hsPlxeKeyBlock".into(),
            sig: "(Ljava/lang/String;)[B".into(),
            fn_ptr: jni_hs_plxe_key_block as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "hsPlxeXor".into(),
            sig: "([B[BZ)[B".into(),
            fn_ptr: jni_hs_plxe_xor as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "ec2DecodeName".into(),
            sig: "(Ljava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_ec2_decode_name as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "ec2EncodeName".into(),
            sig: "(Ljava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_ec2_encode_name as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "ec2DecodeValue".into(),
            sig: "(Ljava/lang/String;Ljava/lang/String;)[B".into(),
            fn_ptr: jni_ec2_decode_value as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "ec2EncodeValue".into(),
            sig: "(Ljava/lang/String;[B[B)Ljava/lang/String;".into(),
            fn_ptr: jni_ec2_encode_value as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "ec2ValueKey".into(),
            sig: "(Ljava/lang/String;)[B".into(),
            fn_ptr: jni_ec2_value_key as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "otrSeal".into(),
            sig: "([B)Ljava/lang/String;".into(),
            fn_ptr: jni_otr_seal as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "tahuDecrypt".into(),
            sig: "(Ljava/lang/String;[B)[B".into(),
            fn_ptr: jni_tahu_decrypt as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "tahuEncrypt".into(),
            sig: "(Ljava/lang/String;[B)[B".into(),
            fn_ptr: jni_tahu_encrypt as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "tahuResolveKeyName".into(),
            sig: "(Ljava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_tahu_resolve_key_name as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "sjDecrypt".into(),
            sig: "([B)[B".into(),
            fn_ptr: jni_sj_decrypt as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "sjEncrypt".into(),
            sig: "([B)[B".into(),
            fn_ptr: jni_sj_encrypt as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "sjIsServisJaya".into(),
            sig: "([B)Z".into(),
            fn_ptr: jni_sj_is_servis_jaya as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "ccDeriveKey".into(),
            sig: "([B[BII)[B".into(),
            fn_ptr: jni_cc_derive_key as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "scDeriveKey".into(),
            sig: "([B)[B".into(),
            fn_ptr: jni_sc_derive_key as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "scHmacSha1".into(),
            sig: "([B[B)[B".into(),
            fn_ptr: jni_sc_hmac_sha1 as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pcXorUtf16".into(),
            sig: "([B)[B".into(),
            fn_ptr: jni_pc_xor_utf16 as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "vaultTableAll".into(),
            sig: "(Ljava/lang/String;)[B".into(),
            fn_ptr: jni_vault_table_all as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "vaultTableGet".into(),
            sig: "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_vault_table_get as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "vaultTableList".into(),
            sig: "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_vault_table_list as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pouParse".into(),
            sig: "(Ljava/lang/String;)[Ljava/lang/String;".into(),
            fn_ptr: jni_pou_parse as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pouBuild".into(),
            sig: "(Ljava/lang/String;[Ljava/lang/String;[Z)Ljava/lang/String;".into(),
            fn_ptr: jni_pou_build as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pouBuildRaw".into(),
            sig: "(Ljava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_pou_build_raw as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pouComputeCheck".into(),
            sig: "(ILjava/lang/String;Ljava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_pou_compute_check as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pouIsReadOnly".into(),
            sig: "(Ljava/lang/String;)Z".into(),
            fn_ptr: jni_pou_is_read_only as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pouNoteFor".into(),
            sig: "(Ljava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_pou_note_for as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "updateDecryptPaste".into(),
            sig: "(Ljava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_update_decrypt_paste as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pubgOpenPath".into(),
            sig: "(Ljava/lang/String;JJ)J".into(),
            fn_ptr: jni_pubg_open_path as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pubgOpenFd".into(),
            sig: "(IJJ)J".into(),
            fn_ptr: jni_pubg_open_fd as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pubgLastError".into(),
            sig: "()Ljava/lang/String;".into(),
            fn_ptr: jni_pubg_last_error as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pubgInfo".into(),
            sig: "(J)Ljava/lang/String;".into(),
            fn_ptr: jni_pubg_info as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pubgEntryCount".into(),
            sig: "(J)I".into(),
            fn_ptr: jni_pubg_entry_count as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pubgEntries".into(),
            sig: "(JII)Ljava/lang/String;".into(),
            fn_ptr: jni_pubg_entries as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pubgExtract".into(),
            sig: "(JILjava/lang/String;)Ljava/lang/String;".into(),
            fn_ptr: jni_pubg_extract as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pubgClose".into(),
            sig: "(J)V".into(),
            fn_ptr: jni_pubg_close as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "pubgLuaKeystream".into(),
            sig: "()[B".into(),
            fn_ptr: jni_pubg_lua_keystream as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "subwayProfileKey".into(),
            sig: "()[B".into(),
            fn_ptr: jni_subway_profile_key as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "creditText".into(),
            sig: "()Ljava/lang/String;".into(),
            fn_ptr: jni_credit_text as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "creditCheck".into(),
            sig: "()Z".into(),
            fn_ptr: jni_credit_check as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "unlockWithOnlineKey".into(),
            sig: "([B)I".into(),
            fn_ptr: jni_unlock_online as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "unlockWithAdminKey".into(),
            sig: "(Ljava/lang/String;)I".into(),
            fn_ptr: jni_unlock_admin as *mut std::ffi::c_void,
        },
        NativeMethod {
            name: "isVaultLocked".into(),
            sig: "()Z".into(),
            fn_ptr: jni_is_locked as *mut std::ffi::c_void,
        },
    ];
    env.register_native_methods(&class, methods)
}

#[cfg(test)]
mod tests {
    use super::*;

    // push108 runtime: payload sc_tables terencode
    // tetap dibangkitkan build.rs khusus untuk
    // perbandingan "tidak polos" di tes tabel bawah;
    // sumber tabel runtime sendiri kini brain.
    static SC_TABLES_ENC: &[u8] =
        include_bytes!(concat!(env!("OUT_DIR"), "/sc_tables.enc"));

    #[test]
    fn plxe_block_is_63_bytes() {
        // Blok keyId-1 ter-decode 63 byte; KDF
        // mempertahankan panjang blok, jadi blok kunci
        // final per berkas juga 63 byte (diuji lewat
        // jalur publik — pembantu internal rantai kini
        // di vault_methods, push108 lapis 2).
        // KDF deterministik per nama berkas.
        let a = hs_plxe_key_block("GlobalVars.xml").unwrap();
        let b = hs_plxe_key_block("GlobalVars.xml").unwrap();
        assert_eq!(a, b);
        assert_eq!(a.len(), 63);
    }

    #[test]
    fn ec2_name_round_trip() {
        for name in ["EC2_PROFILE_NEW", "EC2_HERO_NEW", "EC2_CLOUD_ALL_DATA", "hungryness"] {
            let enc = ec2_encode_name(name);
            if name.starts_with("EC") {
                // Awalan w4fC = hasil Base64 tetap untuk
                // nama berawalan "EC" (temuan format lama).
                assert!(enc.starts_with("w4fC"), "{enc}");
            }
            assert_eq!(ec2_decode_name(&enc).as_deref(), Some(name));
        }
    }

    #[test]
    fn ec2_value_round_trip() {
        let trailer = [1u8, 2, 3, 4, 5, 6, 7];
        let stored = ec2_encode_value("EC2_PROFILE_NEW", b"{\"gold\":49051}", &trailer).unwrap();
        let back = ec2_decode_value("EC2_PROFILE_NEW", &stored).unwrap();
        assert_eq!(&back[..back.len() - 7], b"{\"gold\":49051}");
        assert_eq!(&back[back.len() - 7..], &trailer);
    }

    #[test]
    fn tahu_key_resolution() {
        assert!(tahu_key_for_file("walaidwjss2.owndata").is_some());
        assert!(tahu_key_for_file("save_data_beta.owndata").is_some());
        assert!(tahu_key_for_file("save_data_rilis_1_hjdc.owndata").is_some());
        assert!(tahu_key_for_file("Datadata").is_some());
        assert!(tahu_key_for_file("Configdata.bin").is_some());
        assert!(tahu_key_for_file("kgvrjevfw.own").is_some());
        assert!(tahu_key_for_file("tidakdikenal.own").is_none());
        assert!(tahu_key_for_file("acak.bin").is_none());
        // Round-trip DES per keluarga.
        for name in ["kgvrjevfw.own", "x.owndata", "Datadata", "save_data_beta.owndata"] {
            let plain = b"{\"uang\":12345}";
            let ct = tahu_encrypt(name, plain).unwrap();
            assert_eq!(tahu_decrypt(name, &ct).unwrap(), plain);
        }
    }

    #[test]
    fn tahu_resolve_key_name_cases() {
        // Cermin assertion TahuCryptoTest.keySelectionByFileName
        // + FoodTruckCryptoTest (semantik Kotlin lama).
        assert_eq!(tahu_resolve_key_name("walaidwjss2_0_cio0.owndata").as_deref(), Some("walaidwjss2.own"));
        assert_eq!(tahu_resolve_key_name("walaidwjss2_0_jecm.owndata").as_deref(), Some("walaidwjss2.own"));
        assert_eq!(tahu_resolve_key_name("apa saja.owndata").as_deref(), Some("walaidwjss2.own"));
        assert_eq!(tahu_resolve_key_name("kgvrjevfw.own").as_deref(), Some("kgvrjevfw.own"));
        assert_eq!(tahu_resolve_key_name("makjfmeoasce.own").as_deref(), Some("makjfmeoasce.own"));
        assert_eq!(tahu_resolve_key_name("tidakdikenal.own"), None);
        assert_eq!(tahu_resolve_key_name("save.xml"), None);
        assert_eq!(tahu_resolve_key_name("walaidwjss2.own.bak"), None);
        // Pocong.
        assert_eq!(tahu_resolve_key_name("save_data_beta.owndata").as_deref(), Some("pocong:beta"));
        assert_eq!(tahu_resolve_key_name("save_data_rilis.owndata").as_deref(), Some("pocong:rilis"));
        assert_eq!(tahu_resolve_key_name("save_data_rilis_1_hjdc.owndata").as_deref(), Some("pocong:rilis"));
        assert_eq!(tahu_resolve_key_name("SAVE_DATA_BETA.OWNDATA").as_deref(), Some("pocong:beta"));
        // Food Truck.
        assert_eq!(tahu_resolve_key_name("Datadata_1_hjdc.bin").as_deref(), Some("foodtruck:Data"));
        assert_eq!(tahu_resolve_key_name("Datadata").as_deref(), Some("foodtruck:Data"));
        assert_eq!(tahu_resolve_key_name("DATADATA_1_HJDC.BIN").as_deref(), Some("foodtruck:Data"));
        assert_eq!(tahu_resolve_key_name("Configdata").as_deref(), Some("foodtruck:Config"));
        assert_eq!(tahu_resolve_key_name("Configdata_1_abc.bin").as_deref(), Some("foodtruck:Config"));
        assert_eq!(tahu_resolve_key_name("Achievementdata").as_deref(), Some("foodtruck:Achievement"));
        assert_eq!(tahu_resolve_key_name("AnalyticDatadata").as_deref(), Some("foodtruck:AnalyticData"));
        assert_eq!(tahu_resolve_key_name("AnalyticDatadata_2_x.bin").as_deref(), Some("foodtruck:AnalyticData"));
        assert_eq!(tahu_resolve_key_name("data.bin"), None);
        assert_eq!(tahu_resolve_key_name("random.bin"), None);
        assert_eq!(tahu_resolve_key_name("Datadatax.bin"), None);
        // Jalur berkas: hanya nama dasar yang dinilai.
        assert_eq!(tahu_resolve_key_name("/sdcard/Download/kgvrjevfw.own").as_deref(), Some("kgvrjevfw.own"));
        assert_eq!(tahu_resolve_key_name("C:\\save\\Datadata").as_deref(), Some("foodtruck:Data"));
        //.own case-sensitive persis seperti KNOWN_OWN_NAMES lama:
        // sufiks lolos ignoreCase, keanggotaan himpunan tidak.
        assert_eq!(tahu_resolve_key_name("KGVRJEVFW.own"), None);
        assert_eq!(tahu_resolve_key_name("kgvrjevfw.OWN"), None);
        // Konsistensi resolver nama vs resolver kunci:
        // keduanya harus sepakat soal dikenal/tidak.
        for name in [
            "walaidwjss2_0_cio0.owndata", "save_data_beta.owndata", "kgvrjevfw.own",
            "Datadata_1_hjdc.bin", "tidakdikenal.own", "acak.bin", "save.xml",
        ] {
            assert_eq!(tahu_resolve_key_name(name).is_some(), tahu_key_for_file(name).is_some(), "{name}");
        }
    }

    #[test]
    fn sj_is_servis_jaya_cases() {
        assert!(sj_is_servis_jaya(b"SJE1:AAAA"));
        assert!(sj_is_servis_jaya(b"SJE1:"));
        // BOM UTF-8 + whitespace dilewati.
        assert!(sj_is_servis_jaya(b"\xEF\xBB\xBFSJE1:AAAA"));
        assert!(sj_is_servis_jaya(b"\xEF\xBB\xBF \n\tSJE1:AAAA"));
        assert!(sj_is_servis_jaya(b"  \r\nSJE1:AAAA"));
        // Negatif (cermin ServisJayaCryptoTest.detectionByPrefix + tepi).
        assert!(!sj_is_servis_jaya(b""));
        assert!(!sj_is_servis_jaya(b"FSD1xxxx"));
        assert!(!sj_is_servis_jaya(b"{\"Version\":2}"));
        assert!(!sj_is_servis_jaya(b"<map></map>"));
        assert!(!sj_is_servis_jaya(b"SJE1"));
        assert!(!sj_is_servis_jaya(b" SJE1"));
        assert!(!sj_is_servis_jaya(b"\xEF\xBB\xBFSJE1"));
        assert!(!sj_is_servis_jaya(b"\x0BSJE1:AAAA")); // \v BUKAN whitespace Kotlin di sini
        assert!(!sj_is_servis_jaya(b"SJE1xAAAA"));
    }

    #[test]
    fn help_texts_table() {
        let t = vault_table_get("help_texts", "unknown_file_toast").unwrap();
        assert!(t.starts_with("File tidak dikenal: key tidak tersedia untuk \"{name}\""));
        assert!(t.contains("Subway Surfers"));
        assert!(!t.contains('\t'));
        assert_eq!(vault_table_get("help_texts", "tidak_ada"), None);
    }

    #[test]
    fn sj_round_trip() {
        let plain = b"{\"gold\":777}";
        let file = sj_encrypt(plain).unwrap();
        assert!(file.starts_with(b"SJE1:"));
        assert_eq!(sj_decrypt(&file).unwrap(), plain);
        // Berkas rusak ditolak.
        let mut bad = file.clone();
        let mid = bad.len() / 2;
        bad[mid] ^= 0x01;
        assert!(sj_decrypt(&bad).is_none());
    }

    #[test]
    fn cc_pbkdf2_rfc_vector() {
        // Vektor PBKDF2-HMAC-SHA256 yang dikenal luas
        // (password/"salt"/1 iterasi/32 byte).
        let dk = cc_derive_key(b"password", b"salt", 1, 32).unwrap();
        let hex: String = dk.iter().map(|b| format!("{b:02x}")).collect();
        assert_eq!(
            hex,
            "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b"
        );
        let dk2 = cc_derive_key(b"password", b"salt", 2, 32).unwrap();
        let hex2: String = dk2.iter().map(|b| format!("{b:02x}")).collect();
        assert_eq!(
            hex2,
            "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43"
        );
    }

    #[test]
    fn tables_present() {
        let ec2 = vault_table_all("ec2_items").unwrap();
        assert!(ec2.len() > 20_000);
        let layout = vault_table_all("simcity_layout_data").unwrap();
        assert!(layout.len() > 300_000);
        assert!(vault_table_all("tidak_ada").is_none());
        assert!(vault_table_list("ec2_items", "maid_").is_some());
    }

    #[test]
    fn tables_decode_matches_source_files() {
        // Paritas push74: payload terencode yang tertanam
        // harus terdekode PERSIS ke berkas sumber di data/,
        // dan byte tertanamnya sendiri tidak boleh polos.
        assert_eq!(
            vault_table_all("ec2_items").unwrap(),
            include_bytes!("../data/ec2_items.txt").to_vec()
        );
        assert_eq!(
            vault_table_all("simcity_layout_data").unwrap(),
            include_bytes!("../data/simcity_layout_data.txt").to_vec()
        );
        assert_eq!(
            sc_tables(),
            include_bytes!("../data/sc_tables.bin").as_slice()
        );
        assert_ne!(
            EC2_ITEMS_ENC,
            include_bytes!("../data/ec2_items.txt").as_slice()
        );
        assert_ne!(
            SIMCITY_LAYOUT_ENC,
            include_bytes!("../data/simcity_layout_data.txt").as_slice()
        );
        assert_ne!(
            SC_TABLES_ENC,
            include_bytes!("../data/sc_tables.bin").as_slice()
        );
    }

    // --- Pou -----------------------------------------------------------
    // Fixture = fixture PouSaveTest.kt (sintetis, BUKAN
    // save perangkat asli); nilai check dihitung
    // independen (md5sum atas rumus "p@v_"+versi+state
    // +session) supaya tes ini juga menguji MD5-nya.

    fn pou_fixture_v4() -> String {
        "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <string name=\"state\">{\"coins\":10,\"lvl\":3}</string>\n    <string name=\"check\">7b8023200cf17a2d914970147e674652</string>\n    <int name=\"version\" value=\"4\" />\n    <int name=\"revision\" value=\"285\" />\n    <string name=\"session\">sess-abc</string>\n    <string name=\"nickname\">Kas &amp; Co</string>\n</map>\n".to_string()
    }

    #[test]
    fn pou_check_vectors() {
        // md5("p@v_4{\"coins\":10,\"lvl\":3}sess-abc")
        assert_eq!(
            pou_compute_check(4, "{\"coins\":10,\"lvl\":3}", Some("sess-abc")),
            "7b8023200cf17a2d914970147e674652"
        );
        // version < 3: ekor literal "null", session diabaikan.
        // md5("p@v_2{\"coins\":10,\"lvl\":3}null")
        assert_eq!(
            pou_compute_check(2, "{\"coins\":10,\"lvl\":3}", Some("sess-abc")),
            "614328258274421e4e969efb8ede6928"
        );
        assert_eq!(
            pou_compute_check(2, "{\"coins\":10,\"lvl\":3}", None),
            "614328258274421e4e969efb8ede6928"
        );
        // Session null pada version >= 3 = string kosong.
        assert_eq!(
            pou_compute_check(4, "{\"coins\":10,\"lvl\":3}", None),
            pou_compute_check(4, "{\"coins\":10,\"lvl\":3}", Some(""))
        );
    }

    #[test]
    fn pou_parse_build_fixture() {
        let text = pou_fixture_v4();
        let doc = pou_parse(&text).expect("fixture harus ter-parse");
        assert!(pou_is_pou(&doc));
        assert_eq!(pou_check_key_name(&doc), "check");
        let by_name = |n: &str| doc.entries.iter().find(|e| e.name == n).unwrap();
        assert_eq!(by_name("state").value, "{\"coins\":10,\"lvl\":3}");
        assert_eq!(by_name("nickname").value, "Kas & Co");
        assert!(pou_is_read_only("check"));
        assert!(pou_is_read_only("session"));
        assert!(!pou_is_read_only("state"));
        assert!(pou_note_for("state").is_some());
        assert!(pou_note_for("nickname").is_none());
        // Tanpa edit: buildRaw + build byte-identik.
        assert_eq!(pou_build_raw(&doc), text);
        let no_edit: Vec<Option<String>> = doc.entries.iter().map(|_| None).collect();
        assert_eq!(pou_build(&doc, &no_edit).unwrap(), text);
        // Ukuran edited salah -> None.
        assert!(pou_build(&doc, &[]).is_none());
    }

    #[test]
    fn pou_edit_state_recomputes_check() {
        let text = pou_fixture_v4();
        let doc = pou_parse(&text).unwrap();
        let new_state = "{\"coins\":999,\"lvl\":3}";
        let edited: Vec<Option<String>> = doc
            .entries
            .iter()
            .map(|e| {
                if e.name == "state" {
                    Some(new_state.to_string())
                } else {
                    None
                }
            })
            .collect();
        let built = pou_build(&doc, &edited).unwrap();
        let doc2 = pou_parse(&built).unwrap();
        let by_name = |n: &str| doc2.entries.iter().find(|e| e.name == n).unwrap();
        assert_eq!(by_name("state").value, new_state);
        // md5("p@v_4{\"coins\":999,\"lvl\":3}sess-abc")
        assert_eq!(by_name("check").value, "f596ef0cb2babf5c492ffd3da54723d7");
        // Edit key lain: check TIDAK berubah.
        let edited2: Vec<Option<String>> = doc
            .entries
            .iter()
            .map(|e| {
                if e.name == "nickname" {
                    Some("Kas Baru".to_string())
                } else {
                    None
                }
            })
            .collect();
        let built2 = pou_build(&doc, &edited2).unwrap();
        let doc3 = pou_parse(&built2).unwrap();
        assert_eq!(
            doc3.entries.iter().find(|e| e.name == "check").unwrap().value,
            "7b8023200cf17a2d914970147e674652"
        );
        assert_eq!(
            doc3.entries.iter().find(|e| e.name == "nickname").unwrap().value,
            "Kas Baru"
        );
    }

    #[test]
    fn pou_v2_state_check() {
        let text = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <string name=\"state\">{\"coins\":10,\"lvl\":3}</string>\n    <string name=\"stateCheck\">614328258274421e4e969efb8ede6928</string>\n    <int name=\"version\" value=\"2\" />\n    <string name=\"session\">sess-abc</string>\n</map>\n";
        let doc = pou_parse(text).unwrap();
        assert!(pou_is_pou(&doc));
        assert_eq!(pou_check_key_name(&doc), "stateCheck");
        let edited: Vec<Option<String>> = doc
            .entries
            .iter()
            .map(|e| {
                if e.name == "state" {
                    Some("{\"coins\":11,\"lvl\":3}".to_string())
                } else {
                    None
                }
            })
            .collect();
        let built = pou_build(&doc, &edited).unwrap();
        let doc2 = pou_parse(&built).unwrap();
        assert_eq!(
            doc2.entries.iter().find(|e| e.name == "stateCheck").unwrap().value,
            pou_compute_check(2, "{\"coins\":11,\"lvl\":3}", Some("sess-abc"))
        );
    }

    #[test]
    fn pou_rejections_and_entities() {
        // Bukan XML / bukan Pou.
        assert!(pou_parse("bukan xml").is_none());
        let not_pou = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <string name=\"state\">x</string>\n</map>\n";
        let doc = pou_parse(not_pou).unwrap();
        assert!(!pou_is_pou(&doc));
        // <set> ditolak.
        let with_set = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <set name=\"s\"><string>a</string></set>\n    <string name=\"state\">x</string>\n</map>\n";
        assert!(pou_parse(with_set).is_none());
        // Nama duplikat ditolak.
        let dup = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <string name=\"state\">x</string>\n    <string name=\"state\">y</string>\n</map>\n";
        assert!(pou_parse(dup).is_none());
        // Baris kosong di tengah ditolak.
        let blank = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <string name=\"state\">x</string>\n\n</map>\n";
        assert!(pou_parse(blank).is_none());
        // CRLF ditolak (regex Kotlin: '.' dan akhir baris
        // tidak menelan \r pada baris entri).
        let crlf = pou_fixture_v4().replace('\n', "\r\n");
        assert!(pou_parse(&crlf).is_none());
        // Entitas: bernama + desimal + heks + tak dikenal
        // (dibiarkan literal) + tanpa ';' (literal).
        assert_eq!(pou_xml_unescape("&#65;&#x42;&unknown;&amp"), "AB&unknown;&amp");
        assert_eq!(pou_xml_unescape("a &lt;b&gt; &quot;c&quot;"), "a <b> \"c\"");
        assert_eq!(pou_xml_unescape("tanpa entitas"), "tanpa entitas");
        // (.*) rakus: "</string>" di dalam nilai string
        // bukan penutup.
        let greedy = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <string name=\"state\">a</string>b</string>\n    <string name=\"check\">x</string>\n    <int name=\"version\" value=\"4\" />\n</map>\n";
        let gdoc = pou_parse(greedy).unwrap();
        assert_eq!(gdoc.entries[0].value, "a</string>b");
        // Escape pulang-pergi.
        assert_eq!(pou_xml_escape_attr("a\"b'c&"), "a&quot;b&apos;c&amp;");
        assert_eq!(pou_xml_escape_text("<x>&"), "&lt;x&gt;&amp;");
    }
}

#[cfg(test)]
mod update_tests {
    use super::*;

    // Vektor dibuat gate_work/gen_vector.mjs (WebCrypto —
    // tumpukan yang sama dengan alat pembuat paste Kas):
    // salt 00..0f, iv 10..1b, PBKDF2 100.000 iterasi.
    // Blob asli dari URL sumber updater (Gist) +
    // plaintext harapannya — gerbang akhir push85.
    const REAL_PLAINTEXT: &str = "versionCode=90\nversionName=1.62.0\nurl=https://github.com/hozin-king/tahubulat-save-tool/releases/download/v1.62.0/HozinTahuBulatSaveTool-v1.62.0.apk\nnotes=Ekspansi Bus Company Manager, ikon otomatis, nama lencana Subway, scrollbar cepat, updater online";
    const REAL_BLOB: &str = "lpwb33MvRtfKyF4DrwQh0cBW3HKMD+LG2t4QAnx1MxubUNXMdZ1skUJDm7BUIJBkchOIxiiqz2Zn0BlPZGGqy22nLX8taE/rSYdPUlYNHMVUMddWAChXNrcRuGhMGmhqpJi6qnBkzMsWpELjyJKsm1rzOvPA449jXjxq4Acsb/uahDIh+8XO53eMhthDgUuthhtC7AECehodZWj3b9LIqJnzOG94VbWCpeJ4xU7uh+7MkR1PTY9yvvHLAkkY8QKyxruYnnGgDNKP+jBgFL9SaTcnUpB+SadaFSrn2qJ4fN8bIlbjuWlhKa7fevCyjE3Jxszob7AgYbIm+2YAFPP6JkZC1Xq2cflnB2QInLCnCG5c9FqLZQHvYXpHAtf5TEtmJR/uwmSjul8=";
    const VECTOR_PLAINTEXT: &str = "versionCode=90\nversionName=1.62.0\nurl=https://example.com/dl?id=42&name=sde\nnotes=Rilis uji updater\nsha256=0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
    const VECTOR_BLOB_OK: &str = "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGyH0Q9hDQWbelk8i7gwJeQdXwZWkRy/VZr2PHOvnNGKkzJH38zUfxer9uhcEPNtbGHOhjVGL6qlUGx4+2id0qnDCMa7wYjJgfnA6CEw8/hzA82/BFVN2wZOVhlo6VLI/naZxI+ph3pxkfpaWgun9ay5w47Dqfn9sKwAaA+tll2pP0FIVSFu0F2D0AmF2ue3DzDj2CbSms5Hcb8bax1mqSjrboklnKGVZtxQKMYavGzwzE0AgAit6pvpijp4=";
    const VECTOR_BLOB_WRONGPW: &str = "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGytDg+e2NYuCyFU/kcaigmouI2EKSmKdjqFCUVQ+IJzEH38pBOSJjtj/Iyqrm0pmQyLoUJb0Fw8RfZA2v/V8+UEauIZCEj9HQxzyVlPI7KpclNzqXZ0F8vxWuOyk8e95njuq1zd+PQ79i0nrqDvggn/pfCBzrD8vSamv/I7CFT36Lu96QNisibcHvqEW5DWXh7KY6I5IGK0zeYaMWjyV90Mzz8NSk0aQp7B8K2RbT9UTNGCn8oh2gRh7gK0=";

    #[test]
    fn update_password_is_final_not_placeholder() {
        // Penjaga push85: password final Kas sudah
        // terpasang — paruh XOR TIDAK boleh lagi merakit
        // password uji staging push84. (Nilai final
        // sengaja tidak ditulis di tes ini; buktinya =
        // gerbang blob asli di bawah.)
        assert_ne!(update_password(), b"GANTI-DENGAN-PASSWORD-KAS");
        assert!(!update_password().is_empty());
    }

    #[test]
    fn update_real_blob_decrypts_exact() {
        // GERBANG AKHIR push85: blob ASLI yang dilayani
        // URL sumber updater (Gist update.txt, dibuat
        // make_blob.mjs dari password final yang sama)
        // harus terbuka byte-persis menjadi info rilis
        // v1.62.0. Gagal di sini = password vault tidak
        // cocok dengan password pembuat blob.
        assert_eq!(
            update_decrypt_paste(REAL_BLOB).as_deref(),
            Some(REAL_PLAINTEXT)
        );
    }

    #[test]
    fn update_vector_decrypts_exact() {
        // Paritas lintas implementasi: blob WebCrypto
        // (Node) harus terbuka byte-persis di Rust.
        assert_eq!(
            update_decrypt_paste(VECTOR_BLOB_OK).as_deref(),
            Some(VECTOR_PLAINTEXT)
        );
    }

    #[test]
    fn update_wrong_password_fails_closed() {
        assert_eq!(update_decrypt_paste(VECTOR_BLOB_WRONGPW), None);
    }

    #[test]
    fn update_corrupted_and_truncated_fail_closed() {
        // Satu karakter base64 di tengah diganti -> tag
        // GCM tidak cocok -> None.
        let mut bad = VECTOR_BLOB_OK.to_string();
        let mid = bad.len() / 2;
        bad.replace_range(mid..mid + 1, "A");
        if bad == VECTOR_BLOB_OK {
            bad.replace_range(mid..mid + 1, "B");
        }
        assert_eq!(update_decrypt_paste(&bad), None);
        // Terpotong -> None.
        assert_eq!(update_decrypt_paste(&VECTOR_BLOB_OK[..40]), None);
    }

    #[test]
    fn update_garbage_fails_closed() {
        // Halaman HTML error wadah, teks kosong, dan
        // base64 terlalu pendek: semua None (senyap).
        assert_eq!(
            update_decrypt_paste("<!DOCTYPE html><html><head><title>Pastebin</title></head></html>"),
            None
        );
        assert_eq!(update_decrypt_paste(""), None);
        assert_eq!(update_decrypt_paste("AAAA"), None);
        assert_eq!(update_decrypt_paste("bukan base64 sama sekali!!!"), None);
    }

    #[test]
    fn update_whitespace_tolerated() {
        // Tempelan dari wadah bisa membawa newline /
        // spasi tepi — dekripsi tetap harus berhasil.
        let wrapped = format!("  {}\n", VECTOR_BLOB_OK.replace("G/0A", "G/0A\n"));
        assert_eq!(
            update_decrypt_paste(&wrapped).as_deref(),
            Some(VECTOR_PLAINTEXT)
        );
    }
}
