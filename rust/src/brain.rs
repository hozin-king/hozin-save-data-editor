//! Brain runtime (push108 — model kunci online Kas,
//! 4 Des 18:21–18:24 WIB).
//!
//! Seluruh material sensitif vault (kunci-kunci game,
//! konstanta metode, tag integritas credit, dan
//! payload data sensitif) hidup sebagai SATU berkas
//! terenkripsi — "brain" — yang tertanam di aplikasi
//! sebagai payload (rust/brain/byhozinking.brain,
//! di-encode build.rs dengan keystream tabel seperti
//! payload lain) dan dibuka DI MEMORI saat runtime:
//!
//!   format brain v4 (amplop dua jalur):
//!     header: magic "SDEBRAIN" || versi format 4 ||
//!       versi kunci (u16 BE)
//!     bungkus A (online): ivA[12] || wrappedA[48] =
//!       AES-256-GCM(kunci_online, BK)
//!     bungkus B (admin luring): saltB[16] || iterasi
//!       (u32 BE) || ivB[12] || wrappedB[48] =
//!       AES-256-GCM(PBKDF2-HMAC-SHA256(kunci_admin,
//!       saltB, iterasi, 32), BK)
//!     badan (urutan byte dibalik): salt[16] ||
//!       iv[12] || ciphertext AES-256-GCM, kunci
//!       berkas = SHA-256(BK || salt)
//!   BK = kunci otak acak 32 byte.
//!
//! Kunci online (32 byte) TIDAK ada di aplikasi dan
//! TIDAK dibutuhkan build sama sekali: aplikasi
//! mengambilnya dari layanan kunci Kas saat dipakai
//! (jalur aplikasi, di luar modul ini) lalu menyerahkan
//! byte-nya ke unlock_online. Kunci admin adalah
//! string pribadi Kas: unlock_admin menurunkannya
//! lokal (PBKDF2-HMAC-SHA256, iterasi dari header;
//! bawaan 600.000) — luring penuh, tanpa kedaluwarsa,
//! tidak bisa dicabut server; bocornya hanya bisa
//! diperbaiki build baru dengan BK dibungkus ulang.
//!
//! Selama belum terbuka (TERKUNCI), semua aksesor di
//! sini mengembalikan kosong/None dan fungsi vault
//! yang membutuhkan material gagal tertutup. Plaintext
//! brain (format "SDEPLN1": seksi-seksi TLV berisi
//! entri kunci + tag credit + payload) hanya pernah
//! ada di memori proses.

use std::sync::OnceLock;

use aes_gcm::aead::{Aead, Payload};
use aes_gcm::{Aes256Gcm, KeyInit, Nonce};
use sha2::{Digest, Sha256};

static BRAIN_ENC: &[u8] = include_bytes!(concat!(env!("OUT_DIR"), "/brain.enc"));

/// Versi kunci brain yang diterima build ini (rotasi
/// menaikkan angka ini + enkripsi ulang brain).
const EXPECTED_KEY_VERSION: u16 = 1;

/// Tabel kunci terbagi (nama slot, paruh A, paruh B).
pub type SplitTable = Vec<(String, Vec<u8>, Vec<u8>)>;

/// Isi brain sesudah dibuka: semua material vault.
pub struct BrainData {
    tahu: SplitTable,
    foodtruck: SplitTable,
    pocong: SplitTable,
    hcr2_bin_key: Vec<u8>,
    hs_keystream: Vec<u8>,
    hs_plxe_stored: Vec<u8>,
    ec2_magic: Vec<u8>,
    ec2_name_key: Vec<u8>,
    otr_seal_name: Vec<u8>,
    otr_seal_salt: Vec<u8>,
    sj_secret: Vec<u8>,
    update_password_a: Vec<u8>,
    update_password_b: Vec<u8>,
    subway_profile_key: Vec<u8>,
    #[allow(dead_code)]
    gear_key11: Vec<u8>,
    credit_tag: Vec<u8>,
    sc_tables: Vec<u8>,
    pubg_pak: Vec<u8>,
    pubg_lua: Vec<u8>,
}

static DATA: OnceLock<BrainData> = OnceLock::new();

/// True selama brain belum dibuka di proses ini.
pub fn is_locked() -> bool {
    data_opt().is_none()
}

fn data_opt() -> Option<&'static BrainData> {
    #[cfg(test)]
    test_auto_unlock();
    DATA.get()
}

// ---------------------------------------------------------------- Aksesor material
// Pola: aksesor Option untuk pemanggil yang memang
// gagal-tertutup; aksesor slice (kosong saat terkunci)
// untuk pemanggil berbentuk lama yang memeriksa
// panjang/kekosongan sendiri.

pub fn tahu_table() -> Option<&'static SplitTable> {
    data_opt().map(|d| &d.tahu)
}

pub fn foodtruck_table() -> Option<&'static SplitTable> {
    data_opt().map(|d| &d.foodtruck)
}

pub fn pocong_table() -> Option<&'static SplitTable> {
    data_opt().map(|d| &d.pocong)
}

pub fn hcr2_bin_key() -> Option<&'static [u8]> {
    data_opt().map(|d| d.hcr2_bin_key.as_slice())
}

pub fn hs_keystream() -> &'static [u8] {
    data_opt().map(|d| d.hs_keystream.as_slice()).unwrap_or(&[])
}

pub fn hs_plxe_stored() -> Option<&'static [u8]> {
    data_opt().map(|d| d.hs_plxe_stored.as_slice())
}

pub fn ec2_magic() -> Option<&'static [u8]> {
    data_opt().map(|d| d.ec2_magic.as_slice())
}

pub fn ec2_name_key() -> &'static [u8] {
    data_opt().map(|d| d.ec2_name_key.as_slice()).unwrap_or(&[])
}

pub fn otr_seal_name() -> &'static [u8] {
    data_opt().map(|d| d.otr_seal_name.as_slice()).unwrap_or(&[])
}

pub fn otr_seal_salt() -> &'static [u8] {
    data_opt().map(|d| d.otr_seal_salt.as_slice()).unwrap_or(&[])
}

pub fn sj_secret() -> Option<String> {
    data_opt().and_then(|d| String::from_utf8(d.sj_secret.clone()).ok())
}

pub fn update_password_a() -> Option<&'static [u8]> {
    data_opt().map(|d| d.update_password_a.as_slice())
}

pub fn update_password_b() -> Option<&'static [u8]> {
    data_opt().map(|d| d.update_password_b.as_slice())
}

pub fn subway_profile_key() -> Option<&'static [u8]> {
    data_opt().map(|d| d.subway_profile_key.as_slice())
}

pub fn credit_tag() -> Option<&'static [u8]> {
    data_opt().map(|d| d.credit_tag.as_slice())
}

pub fn sc_tables() -> &'static [u8] {
    data_opt().map(|d| d.sc_tables.as_slice()).unwrap_or(&[])
}

pub fn pubg_pak() -> &'static [u8] {
    data_opt().map(|d| d.pubg_pak.as_slice()).unwrap_or(&[])
}

pub fn pubg_lua() -> &'static [u8] {
    data_opt().map(|d| d.pubg_lua.as_slice()).unwrap_or(&[])
}

// ---------------------------------------------------------------- Buka brain

/// Kode status buka (dipakai juga JNI):
/// 0 berhasil; -1 format brain rusak; -2 versi kunci
/// tidak cocok; -3 kunci online salah; -4 kunci admin
/// salah; -5 panjang kunci tidak sah; -6 isi brain
/// tidak sah.
pub fn status_code(e: &UnlockError) -> i32 {
    match e {
        UnlockError::BadFormat => -1,
        UnlockError::BadKeyVersion => -2,
        UnlockError::BadOnlineKey => -3,
        UnlockError::BadAdminKey => -4,
        UnlockError::BadKeyLength => -5,
        UnlockError::BadPlaintext => -6,
    }
}

#[derive(Debug)]
pub enum UnlockError {
    BadFormat,
    BadKeyVersion,
    BadOnlineKey,
    BadAdminKey,
    BadKeyLength,
    BadPlaintext,
}

fn brain_ciphertext() -> Vec<u8> {
    crate::table_codec::apply_keystream(BRAIN_ENC, crate::table_codec::TAG_BRAIN)
}

struct Header {
    iv_a: Vec<u8>,
    wrapped_a: Vec<u8>,
    salt_b: Vec<u8>,
    iters: u32,
    iv_b: Vec<u8>,
    wrapped_b: Vec<u8>,
    body_at: usize,
}

fn parse_header(blob: &[u8]) -> Result<Header, UnlockError> {
    if blob.len() < 11 + 60 + 92 + 44 {
        return Err(UnlockError::BadFormat);
    }
    if &blob[..8] != b"SDEBRAIN" || blob[8] != 4 {
        return Err(UnlockError::BadFormat);
    }
    let kv = u16::from_be_bytes([blob[9], blob[10]]);
    if kv != EXPECTED_KEY_VERSION {
        return Err(UnlockError::BadKeyVersion);
    }
    let mut at = 11usize;
    let iv_a = blob[at..at + 12].to_vec();
    at += 12;
    let wrapped_a = blob[at..at + 48].to_vec();
    at += 48;
    let salt_b = blob[at..at + 16].to_vec();
    at += 16;
    let iters = u32::from_be_bytes([blob[at], blob[at + 1], blob[at + 2], blob[at + 3]]);
    at += 4;
    let iv_b = blob[at..at + 12].to_vec();
    at += 12;
    let wrapped_b = blob[at..at + 48].to_vec();
    at += 48;
    Ok(Header { iv_a, wrapped_a, salt_b, iters, iv_b, wrapped_b, body_at: at })
}

fn gcm_open(key: &[u8], iv: &[u8], ct: &[u8]) -> Option<Vec<u8>> {
    let cipher = Aes256Gcm::new_from_slice(key).ok()?;
    cipher.decrypt(Nonce::from_slice(iv), Payload { msg: ct, aad: &[] }).ok()
}

fn file_key(bk: &[u8; 32], salt: &[u8]) -> [u8; 32] {
    let mut h = Sha256::new();
    h.update(bk);
    h.update(salt);
    let out = h.finalize();
    let mut key = [0u8; 32];
    key.copy_from_slice(&out);
    key
}

fn install(bk: [u8; 32], blob: &[u8], body_at: usize) -> Result<(), UnlockError> {
    let mut body = blob[body_at..].to_vec();
    body.reverse();
    if body.len() < 28 {
        return Err(UnlockError::BadFormat);
    }
    let (salt, rest) = body.split_at(16);
    let (iv, ct) = rest.split_at(12);
    let plain = gcm_open(&file_key(&bk, salt), iv, ct).ok_or(UnlockError::BadFormat)?;
    let data = parse_plain(&plain)?;
    let _ = DATA.set(data);
    Ok(())
}

/// Buka brain dengan kunci online 32 byte (jalur
/// layanan kunci). Idempoten: sesudah terbuka,
/// panggilan berikutnya berhasil tanpa memeriksa
/// ulang.
pub fn unlock_online(key: &[u8]) -> Result<(), UnlockError> {
    // DATA.get() langsung, BUKAN data_opt(): jalur uji
    // otomatis (test_auto_unlock) memanggil fungsi ini
    // dari dalam inisialisasi OnceLock-nya sendiri.
    if DATA.get().is_some() {
        return Ok(());
    }
    if key.len() != 32 {
        return Err(UnlockError::BadKeyLength);
    }
    let blob = brain_ciphertext();
    let h = parse_header(&blob)?;
    let bk_vec = gcm_open(key, &h.iv_a, &h.wrapped_a).ok_or(UnlockError::BadOnlineKey)?;
    if bk_vec.len() != 32 {
        return Err(UnlockError::BadFormat);
    }
    let mut bk = [0u8; 32];
    bk.copy_from_slice(&bk_vec);
    install(bk, &blob, h.body_at)
}

/// Buka brain dengan kunci admin (jalur luring):
/// PBKDF2-HMAC-SHA256 atas string admin dengan salt +
/// iterasi dari header brain.
pub fn unlock_admin(admin: &str) -> Result<(), UnlockError> {
    if DATA.get().is_some() {
        return Ok(());
    }
    if admin.is_empty() {
        return Err(UnlockError::BadKeyLength);
    }
    let blob = brain_ciphertext();
    let h = parse_header(&blob)?;
    let mut wk = [0u8; 32];
    pbkdf2::pbkdf2_hmac::<Sha256>(admin.as_bytes(), &h.salt_b, h.iters, &mut wk);
    let bk_vec = gcm_open(&wk, &h.iv_b, &h.wrapped_b).ok_or(UnlockError::BadAdminKey)?;
    if bk_vec.len() != 32 {
        return Err(UnlockError::BadFormat);
    }
    let mut bk = [0u8; 32];
    bk.copy_from_slice(&bk_vec);
    install(bk, &blob, h.body_at)
}

// ---------------------------------------------------------------- Urai plaintext

fn read_u32le(b: &[u8], at: &mut usize) -> Option<u32> {
    let v = b.get(*at..*at + 4)?;
    *at += 4;
    Some(u32::from_le_bytes([v[0], v[1], v[2], v[3]]))
}

fn decode_split(raw: &[u8]) -> Option<SplitTable> {
    let mut at = 0usize;
    let count = {
        let v = raw.get(at..at + 2)?;
        at += 2;
        u16::from_le_bytes([v[0], v[1]]) as usize
    };
    let mut out = Vec::with_capacity(count);
    for _ in 0..count {
        let nl = *raw.get(at)? as usize;
        at += 1;
        let name = String::from_utf8(raw.get(at..at + nl)?.to_vec()).ok()?;
        at += nl;
        let la = {
            let v = raw.get(at..at + 2)?;
            at += 2;
            u16::from_le_bytes([v[0], v[1]]) as usize
        };
        let a = raw.get(at..at + la)?.to_vec();
        at += la;
        let lb = {
            let v = raw.get(at..at + 2)?;
            at += 2;
            u16::from_le_bytes([v[0], v[1]]) as usize
        };
        let b = raw.get(at..at + lb)?.to_vec();
        at += lb;
        out.push((name, a, b));
    }
    Some(out)
}

fn parse_plain(plain: &[u8]) -> Result<BrainData, UnlockError> {
    if plain.len() < 7 || &plain[..7] != b"SDEPLN1" {
        return Err(UnlockError::BadPlaintext);
    }
    let mut at = 7usize;
    let mut keys_sec: Option<&[u8]> = None;
    let mut tag: Option<&[u8]> = None;
    let mut sc: Option<&[u8]> = None;
    let mut pak: Option<&[u8]> = None;
    let mut lua: Option<&[u8]> = None;
    while at < plain.len() {
        let id = plain[at];
        at += 1;
        let len = read_u32le(plain, &mut at).ok_or(UnlockError::BadPlaintext)? as usize;
        let body = plain.get(at..at + len).ok_or(UnlockError::BadPlaintext)?;
        at += len;
        match id {
            1 => keys_sec = Some(body),
            2 => tag = Some(body),
            3 => sc = Some(body),
            4 => pak = Some(body),
            5 => lua = Some(body),
            _ => return Err(UnlockError::BadPlaintext),
        }
    }
    let keys_sec = keys_sec.ok_or(UnlockError::BadPlaintext)?;
    // Entri kunci: [len-nama u8][nama][len u32 LE][nilai]
    let mut map: Vec<(String, Vec<u8>)> = Vec::new();
    let mut kat = 0usize;
    while kat < keys_sec.len() {
        let nl = keys_sec[kat] as usize;
        kat += 1;
        let name = String::from_utf8(keys_sec.get(kat..kat + nl).ok_or(UnlockError::BadPlaintext)?.to_vec())
            .map_err(|_| UnlockError::BadPlaintext)?;
        kat += nl;
        let vlen = read_u32le(keys_sec, &mut kat).ok_or(UnlockError::BadPlaintext)? as usize;
        let val = keys_sec.get(kat..kat + vlen).ok_or(UnlockError::BadPlaintext)?.to_vec();
        kat += vlen;
        map.push((name, val));
    }
    let get = |n: &str| -> Result<Vec<u8>, UnlockError> {
        map.iter()
            .find(|(name, _)| name == n)
            .map(|(_, v)| v.clone())
            .ok_or(UnlockError::BadPlaintext)
    };
    let tag = tag.ok_or(UnlockError::BadPlaintext)?;
    if tag.len() != 32 {
        return Err(UnlockError::BadPlaintext);
    }
    Ok(BrainData {
        tahu: decode_split(&get("TAHU_KEYS_SPLIT")?).ok_or(UnlockError::BadPlaintext)?,
        foodtruck: decode_split(&get("FOODTRUCK_KEYS_SPLIT")?).ok_or(UnlockError::BadPlaintext)?,
        pocong: decode_split(&get("POCONG_KEYS_SPLIT")?).ok_or(UnlockError::BadPlaintext)?,
        hcr2_bin_key: get("HCR2_BIN_KEY")?,
        hs_keystream: get("HS_KEYSTREAM")?,
        hs_plxe_stored: get("HS_PLXE_STORED")?,
        ec2_magic: get("EC2_MAGIC")?,
        ec2_name_key: get("EC2_NAME_KEY")?,
        otr_seal_name: get("OTR_SEAL_NAME")?,
        otr_seal_salt: get("OTR_SEAL_SALT")?,
        sj_secret: get("SJ_SECRET")?,
        update_password_a: get("UPDATE_PASSWORD_A")?,
        update_password_b: get("UPDATE_PASSWORD_B")?,
        subway_profile_key: get("SUBWAY_PROFILE_KEY")?,
        gear_key11: get("GEAR_KEY11")?,
        credit_tag: tag.to_vec(),
        sc_tables: sc.ok_or(UnlockError::BadPlaintext)?.to_vec(),
        pubg_pak: pak.ok_or(UnlockError::BadPlaintext)?.to_vec(),
        pubg_lua: lua.ok_or(UnlockError::BadPlaintext)?.to_vec(),
    })
}

// ---------------------------------------------------------------- Gerbang uji
// Mode uji host: aksesor membuka brain otomatis dari
// berkas kunci lokal gerbang (env BRAIN_TEST_ONLINE_
// KEY_FILE) supaya seluruh tes lama berjalan dalam
// keadaan TERBUKA tanpa mengubah badan tes. Tanpa env
// itu brain tetap terkunci (dipakai gerbang keadaan
// terkunci). Kode produksi tidak pernah melakukan ini.

#[cfg(test)]
fn test_auto_unlock() {
    static TRIED: OnceLock<()> = OnceLock::new();
    TRIED.get_or_init(|| {
        if let Ok(path) = std::env::var("BRAIN_TEST_ONLINE_KEY_FILE") {
            if let Ok(text) = std::fs::read_to_string(&path) {
                if let Some(raw) = b64_decode(text.trim()) {
                    let _ = unlock_online(&raw);
                }
            }
        }
    });
}

#[cfg(test)]
fn b64_decode(s: &str) -> Option<Vec<u8>> {
    const B64: &[u8; 64] = b"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    let mut table = [255u8; 256];
    for (i, &c) in B64.iter().enumerate() {
        table[c as usize] = i as u8;
    }
    let clean: Vec<u8> = s.bytes().filter(|b| !b.is_ascii_whitespace()).collect();
    if clean.is_empty() || clean.len() % 4 != 0 {
        return None;
    }
    let mut out = Vec::with_capacity(clean.len() / 4 * 3);
    for chunk in clean.chunks(4) {
        let mut vals = [0u8; 4];
        let mut pad = 0usize;
        for (i, &c) in chunk.iter().enumerate() {
            if c == b'=' {
                pad += 1;
            } else {
                if pad > 0 {
                    return None;
                }
                let v = table[c as usize];
                if v == 255 {
                    return None;
                }
                vals[i] = v;
            }
        }
        let n = ((vals[0] as u32) << 18) | ((vals[1] as u32) << 12) | ((vals[2] as u32) << 6) | vals[3] as u32;
        out.push((n >> 16) as u8);
        if pad < 2 {
            out.push((n >> 8) as u8);
        }
        if pad < 1 {
            out.push(n as u8);
        }
    }
    Some(out)
}
