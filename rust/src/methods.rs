//! Metode vault yang parameter rahasianya hidup di
//! brain (push108, model runtime): badan-badan di sini
//! adalah algoritme yang sejak model runtime memang
//! tertanam di vault; SEMUA masukan rahasianya
//! (blok tersimpan PLXE, MAGIC EC2) TIDAK lagi berupa
//! konstanta kompilasi melainkan dibaca dari brain
//! yang sudah dibuka (crate::brain) — tanpa brain
//! terbuka metode-metode ini gagal tertutup (None).
//! Diturunkan persis dari badan privat lapis 2 push108
//! (riwayat: berkas itu membuktikan paritasnya lewat
//! gerbang diferensial sebelum model runtime).

use crate::md5::md5;

fn rol8(b: u8, r: u32) -> u8 {
    if r == 0 {
        b
    } else {
        ((b as u32) << r | (b as u32) >> (8 - r)) as u8
    }
}

fn adler32(data: &[u8]) -> u32 {
    let mut a: u32 = 1;
    let mut b: u32 = 0;
    for &x in data {
        a = (a + x as u32) % 65521;
        b = (b + a) % 65521;
    }
    (b << 16) | a
}

// ================================================================ Homescapes PLXE
// Rantai keyId-1: deobfuscate blok tersimpan -> Base64 ->
// blok 63 byte -> KDF nama berkas -> blok final per
// berkas; cipher XOR berstatus di atas blok itu.

/// Deobfuscate string block (Core ): byte
/// terakhir = kunci k; kk mulai (k - n^2) mod 2^32,
/// out[i] = stored[i] XOR (kk & 0xFF), kk += n.
fn deobfuscate_string_block(stored: &[u8]) -> Option<Vec<u8>> {
    if stored.len() < 2 {
        return None;
    }
    let n = (stored.len() - 1) as u32;
    let mut kk = (stored[n as usize] as u32).wrapping_sub(n.wrapping_mul(n));
    let mut out = vec![0u8; n as usize];
    for i in 0..n as usize {
        out[i] = stored[i] ^ (kk as u8);
        kk = kk.wrapping_add(n);
    }
    Some(out)
}

/// Blok encode keyId 1 (63 byte): deobfuscate + Base64.
fn encode_block_keyid1() -> Option<Vec<u8>> {
    let s = deobfuscate_string_block(crate::brain::hs_plxe_stored()?)?;
    crate::vault::b64_decode_lenient(&s)
}

/// KDF nama file : H = MD5(basename) heks
/// UPPERCASE; byte heks dikonsumsi bit per bit (LSB
/// dulu per byte, siklis); byte ke-i blok di-ROL8
/// sebesar 4*b[3i] + 2*b[3i+1] + b[3i+2].
fn kdf_key_block(block: &[u8], basename: &str) -> Vec<u8> {
    let digest = md5(basename.as_bytes());
    let mut hb = [0u8; 16];
    for i in 0..16 {
        let hi = char::from_digit((digest[i] >> 4) as u32, 16).unwrap().to_ascii_uppercase();
        let lo = char::from_digit((digest[i] & 0xF) as u32, 16).unwrap().to_ascii_uppercase();
        let pair = [hi as u8, lo as u8];
        hb[i] = u8::from_str_radix(std::str::from_utf8(&pair).unwrap(), 16).unwrap();
    }
    // Catatan: heks UPPERCASE lalu di-parse kembali =
    // byte MD5 itu sendiri (persis rantai Kotlin:
    // digest -> "%02X" -> hexToBytes). Bit LSB dulu:
    let nbits = hb.len() * 8;
    let bit = |idx: usize| -> u32 { ((hb[(idx % nbits) / 8] >> ((idx % nbits) % 8)) & 1) as u32 };
    let mut out = vec![0u8; block.len()];
    for i in 0..block.len() {
        let rot = 4 * bit(3 * i) + 2 * bit(3 * i + 1) + bit(3 * i + 2);
        out[i] = rol8(block[i], rot);
    }
    out
}

/// Blok kunci XorDecoder final untuk satu nama berkas
/// PLXE (keyId 1). None bila blok tersimpan rusak.
pub fn hs_plxe_key_block(basename: &str) -> Option<Vec<u8>> {
    let block = encode_block_keyid1()?;
    Some(kdf_key_block(&block, basename))
}

/// Transform XorDecoder persis acuan: state s
/// mulai 0; per posisi p: c = p * 0x17 (u64),
/// u = ((c >> 16) XOR c) & 0xFFFFFFFF, out = s XOR
/// ((u >> 8) & 0xFF) XOR (k XOR in) XOR (u & 0xFF);
/// s = ROL8(s,1) XOR byte plaintext (input saat
/// encode, output saat decode).
pub fn hs_plxe_xor(keyblock: &[u8], data: &[u8], decode: bool) -> Vec<u8> {
    let mut out = vec![0u8; data.len()];
    let mut s: u8 = 0;
    for p in 0..data.len() {
        let c = (p as u64).wrapping_mul(0x17);
        let u = (((c >> 16) ^ c) & 0xFFFF_FFFF) as u32;
        let k = keyblock[p % keyblock.len()] as u32;
        let inp = data[p] as u32;
        let o = ((s as u32) ^ ((u >> 8) & 0xFF) ^ (k ^ inp) ^ (u & 0xFF)) & 0xFF;
        out[p] = o as u8;
        let plain = if decode { o } else { inp };
        s = rol8(s, 1) ^ (plain as u8);
    }
    out
}

// ================================================================ SimCity segel
// Penurunan kunci segel dari isi appdata.i3d memakai
// tabel substitusi yang sudah didekode vault
// (parameter `tables`); validasi berkas i3d persis
// seperti aslinya (fail-closed).

/// Turunkan kunci segel 64 byte dari isi appdata.i3d;
/// None bila berkas tidak sah (fail-closed).
pub fn sc_derive_key(i3d_bytes: &[u8], tables: &[u8]) -> Option<Vec<u8>> {
    if i3d_bytes.len() != 204 || tables.len() < 64 * 256 {
        return None;
    }
    let payload = &i3d_bytes[4..204];
    let stored = u32::from_le_bytes([
        i3d_bytes[0],
        i3d_bytes[1],
        i3d_bytes[2],
        i3d_bytes[3],
    ]);
    if adler32(payload) != stored {
        return None;
    }
    if i3d_bytes[0x44..0x48] != [0xFC, 0x2A, 0x3A, 0xC9] {
        return None;
    }
    let mut out = vec![0u8; 64];
    for i in 0..64 {
        out[i] = tables[i * 256 + payload[i] as usize];
    }
    Some(out)
}

// ================================================================ EC2 prefs — skema nilai
// Kunci nilai diturunkan dari nama kunci plaintext;
// nilai tersimpan = konten ter-XOR kunci itu + trailer
// 7 byte asli yang tidak ikut terenkripsi.

/// Kunci nilai dari nama key PLAINTEXT:
/// MAGIC(4) + name[:ceil(n/2)], di-pad NOL sampai n + 7.
pub fn ec2_value_key(plain_name: &str) -> Option<Vec<u8>> {
    let magic = crate::brain::ec2_magic()?;
    let name_bytes = plain_name.as_bytes();
    let n = name_bytes.len();
    let k = (n + 1) / 2;
    let mut key = vec![0u8; n + 7];
    key[..magic.len()].copy_from_slice(magic);
    key[magic.len()..magic.len() + k].copy_from_slice(&name_bytes[..k]);
    Some(key)
}

/// Decrypt nilai string ter-obfuscate: hasil = konten
/// plaintext DIIKUTI trailer 7 byte asli (pemanggil
/// Kotlin memisahkannya). None bila Base64 gagal /
/// terlalu pendek.
pub fn ec2_decode_value(plain_name: &str, stored_value: &str) -> Option<Vec<u8>> {
    let raw = crate::vault::b64_decode_strict(&crate::vault::url_decode_to_bytes(stored_value))?;
    if raw.len() < 7 {
        return None;
    }
    let content = &raw[..raw.len() - 7];
    let trailer = &raw[raw.len() - 7..];
    let mut out = crate::vault::xor_repeating(content, &ec2_value_key(plain_name)?);
    out.extend_from_slice(trailer);
    Some(out)
}

/// Encrypt konten baru + trailer asli -> bentuk
/// simpan.
pub fn ec2_encode_value(plain_name: &str, content: &[u8], trailer: &[u8]) -> Option<String> {
    let mut cipher = crate::vault::xor_repeating(content, &ec2_value_key(plain_name)?);
    cipher.extend_from_slice(trailer);
    let b64 = crate::vault::b64_encode(&cipher);
    Some(crate::vault::url_encode(b64.as_bytes()))
}
