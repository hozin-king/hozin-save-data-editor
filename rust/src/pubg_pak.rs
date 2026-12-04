//! Penampil baca-saja.pak PUBG Mobile (com.tencent.ig),
//! port setia dari implementasi acuan yang
//! terverifikasi. DEKRIPSI + EKSTRAK SAJA — tidak ada
//! fungsi enkripsi/repack apa pun di modul ini.
//!
//! Semua konstanta skema (S-box SM4/ZUC, modulus RSA,
//! salt, kunci header) TIDAK ditulis di sini: ia datang
//! dari blob data ter-encode yang diurai `Scheme::parse`
//! (di jalur vault: pubg_pak_data.bin terenkode oleh
//! build.rs dengan TAG_PUBG_PAK, didekode sekali di
//! vault.rs). Modul ini murni mesin: gagal = PakError
//! dengan pesan jelas (fail-closed), bukan data sampah.
//!
//! Batas streaming: SEMUA pembacaan ke `PakSource` yang
//! mendasari dipotong <= 64 KiB per operasi di lapisan
//! Pak ini (lihat `read_rel`), dan `extract_entry`
//! menulis per blok — plaintext tidak pernah ditahan
//! utuh selain per blok (<= 64 KiB tak-terkompresi).

use std::fmt;
use std::io::{Read, Write};

use sha1::{Digest, Sha1};

// ============================================================ error

#[derive(Debug)]
pub struct PakError(pub String);

impl fmt::Display for PakError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        f.write_str(&self.0)
    }
}
impl std::error::Error for PakError {}

fn err<T>(msg: impl Into<String>) -> Result<T, PakError> {
    Err(PakError(msg.into()))
}

macro_rules! perr {
    ($($arg:tt)*) => { PakError(format!($($arg)*)) };
}

// ============================================================ skema

/// Konstanta skema dari blob "PUBGPAK1" (digenerate
/// mekanis dari pak_extract.py//).
/// Urutan parse PERSIS format blob; konsumsi harus
/// habis — sisa byte = error.
#[derive(Clone, Debug)]
pub struct Scheme {
    pub sm4_sbox: [u8; 256],
    pub sm4_fk: [u32; 4],
    pub sm4_ck: [u32; 32],
    pub zuc_s0: [u8; 256],
    pub zuc_s1: [u8; 256],
    pub zuc_ek_d: [u16; 16],
    pub rsa_modulus_v8_12: [u32; 64],
    pub rsa_modulus_v13p: [u32; 64],
    pub rsa_exponent: u32,
    pub sm4_salts: Vec<Vec<u8>>,
    pub dyn_salts: Vec<Vec<u8>>,
    pub sp_key: [u8; 4],
    pub zuc_key: [u8; 16],
    pub zuc_iv: [u8; 16],
    pub index_xor_key: u8,
    pub pak_magic: u32,
}

struct Cursor<'a> {
    d: &'a [u8],
    p: usize,
}
impl<'a> Cursor<'a> {
    fn take(&mut self, n: usize) -> Result<&'a [u8], PakError> {
        let s = self
            .d
            .get(self.p..self.p + n)
            .ok_or_else(|| perr!("blob skema terpotong di {} (+{n})", self.p))?;
        self.p += n;
        Ok(s)
    }
    fn u8(&mut self) -> Result<u8, PakError> {
        Ok(self.take(1)?[0])
    }
    fn u32(&mut self) -> Result<u32, PakError> {
        Ok(u32::from_le_bytes(self.take(4)?.try_into().unwrap()))
    }
    fn u32s<const N: usize>(&mut self) -> Result<[u32; N], PakError> {
        let mut out = [0u32; N];
        for v in out.iter_mut() {
            *v = self.u32()?;
        }
        Ok(out)
    }
    fn salts(&mut self) -> Result<Vec<Vec<u8>>, PakError> {
        let n = self.u32()? as usize;
        if n > 4096 {
            return err(format!("jumlah salt skema tidak wajar: {n}"));
        }
        let mut out = Vec::with_capacity(n);
        for _ in 0..n {
            let len = self.u8()? as usize;
            out.push(self.take(len)?.to_vec());
        }
        Ok(out)
    }
}

impl Scheme {
    pub fn parse(data: &[u8]) -> Result<Scheme, PakError> {
        let mut c = Cursor { d: data, p: 0 };
        if c.take(8)? != b"PUBGPAK1" {
            return err("magic blob skema PUBGPAK1 tidak ditemukan");
        }
        let sm4_sbox: [u8; 256] = c.take(256)?.try_into().unwrap();
        let sm4_fk = c.u32s::<4>()?;
        let sm4_ck = c.u32s::<32>()?;
        let zuc_s0: [u8; 256] = c.take(256)?.try_into().unwrap();
        let zuc_s1: [u8; 256] = c.take(256)?.try_into().unwrap();
        let mut zuc_ek_d = [0u16; 16];
        for v in zuc_ek_d.iter_mut() {
            *v = u16::from_le_bytes(c.take(2)?.try_into().unwrap());
        }
        let rsa_modulus_v8_12 = c.u32s::<64>()?;
        let rsa_modulus_v13p = c.u32s::<64>()?;
        let rsa_exponent = c.u32()?;
        let sm4_salts = c.salts()?;
        let dyn_salts = c.salts()?;
        let sp_key: [u8; 4] = c.take(4)?.try_into().unwrap();
        let zuc_key: [u8; 16] = c.take(16)?.try_into().unwrap();
        let zuc_iv: [u8; 16] = c.take(16)?.try_into().unwrap();
        let index_xor_key = c.u8()?;
        let pak_magic = c.u32()?;
        if c.p != data.len() {
            return err(format!(
                "blob skema tidak terkonsumsi persis: {} dari {} byte",
                c.p,
                data.len()
            ));
        }
        Ok(Scheme {
            sm4_sbox,
            sm4_fk,
            sm4_ck,
            zuc_s0,
            zuc_s1,
            zuc_ek_d,
            rsa_modulus_v8_12,
            rsa_modulus_v13p,
            rsa_exponent,
            sm4_salts,
            dyn_salts,
            sp_key,
            zuc_key,
            zuc_iv,
            index_xor_key,
            pak_magic,
        })
    }

    fn xor_key16(&self) -> [u8; 16] {
        [self.index_xor_key; 16]
    }
}

// ============================================================ ZUC
// Port (ZUC standar GM/T 0001-2016): fase
// inisialisasi 32 langkah + 1 langkah ekstra meniru
// GenerateKeyArray referensi, lalu kata-kata keystream.

const M31: u32 = 0x7FFF_FFFF;

fn zuc_mul_pow2(x: u32, k: u32) -> u32 {
    ((((x as u64) << k) | ((x as u64) >> (31 - k))) & (M31 as u64)) as u32
}
fn zuc_addm(a: u32, b: u32) -> u32 {
    let c = a as u64 + b as u64;
    ((c & (M31 as u64)) + (c >> 31)) as u32
}
fn rot32(x: u32, k: u32) -> u32 {
    x.rotate_left(k)
}

struct Zuc {
    s: [u32; 16],
    r1: u32,
    r2: u32,
    x: [u32; 4],
    s0: [u8; 256],
    s1: [u8; 256],
}

impl Zuc {
    fn new(scheme: &Scheme, key: &[u8; 16], iv: &[u8; 16]) -> Zuc {
        let mut z = Zuc {
            s: std::array::from_fn(|i| {
                (((key[i] as u32) << 23)
                    | ((scheme.zuc_ek_d[i] as u32) << 8)
                    | (iv[i] as u32))
                    & M31
            }),
            r1: 0,
            r2: 0,
            x: [0; 4],
            s0: scheme.zuc_s0,
            s1: scheme.zuc_s1,
        };
        for _ in 0..32 {
            z.bit_reorg();
            let w = z.f();
            z.lfsr_init(w >> 1);
        }
        z.bit_reorg();
        z.f();
        z.lfsr_work();
        z
    }

    fn bit_reorg(&mut self) {
        let s = &self.s;
        self.x[0] = (((s[15] & 0x7FFF_8000) << 1) | (s[14] & 0xFFFF)) & 0xFFFF_FFFF;
        self.x[1] = ((s[11] & 0xFFFF) << 16) | (s[9] >> 15);
        self.x[2] = ((s[7] & 0xFFFF) << 16) | (s[5] >> 15);
        self.x[3] = ((s[2] & 0xFFFF) << 16) | (s[0] >> 15);
    }

    fn f(&mut self) -> u32 {
        let x = self.x;
        let w = (x[0] ^ self.r1).wrapping_add(self.r2);
        let w1 = self.r1.wrapping_add(x[1]);
        let w2 = self.r2 ^ x[2];
        let u = Self::l1((w1 << 16) | (w2 >> 16));
        let v = Self::l2((w2 << 16) | (w1 >> 16));
        self.r1 = ((self.s0[(u >> 24) as usize] as u32) << 24)
            | ((self.s1[((u >> 16) & 0xFF) as usize] as u32) << 16)
            | ((self.s0[((u >> 8) & 0xFF) as usize] as u32) << 8)
            | (self.s1[(u & 0xFF) as usize] as u32);
        self.r2 = ((self.s0[(v >> 24) as usize] as u32) << 24)
            | ((self.s1[((v >> 16) & 0xFF) as usize] as u32) << 16)
            | ((self.s0[((v >> 8) & 0xFF) as usize] as u32) << 8)
            | (self.s1[(v & 0xFF) as usize] as u32);
        w
    }

    fn l1(x: u32) -> u32 {
        x ^ rot32(x, 2) ^ rot32(x, 10) ^ rot32(x, 18) ^ rot32(x, 24)
    }
    fn l2(x: u32) -> u32 {
        x ^ rot32(x, 8) ^ rot32(x, 14) ^ rot32(x, 22) ^ rot32(x, 30)
    }

    fn lfsr_common(&mut self, u: Option<u32>) {
        let s = self.s;
        let mut f = s[0];
        f = zuc_addm(f, zuc_mul_pow2(s[0], 8));
        f = zuc_addm(f, zuc_mul_pow2(s[4], 20));
        f = zuc_addm(f, zuc_mul_pow2(s[10], 21));
        f = zuc_addm(f, zuc_mul_pow2(s[13], 17));
        f = zuc_addm(f, zuc_mul_pow2(s[15], 15));
        if let Some(u) = u {
            f = zuc_addm(f, u);
        }
        let mut ns = [0u32; 16];
        ns[..15].copy_from_slice(&s[1..]);
        ns[15] = f & M31;
        self.s = ns;
    }
    fn lfsr_init(&mut self, u: u32) {
        self.lfsr_common(Some(u));
    }
    fn lfsr_work(&mut self) {
        self.lfsr_common(None);
    }
    fn next_word(&mut self) -> u32 {
        self.bit_reorg();
        let w = self.f() ^ self.x[3];
        self.lfsr_work();
        w
    }
}

fn generate_key_array(scheme: &Scheme, count: usize) -> Vec<u32> {
    let mut z = Zuc::new(scheme, &scheme.zuc_key, &scheme.zuc_iv);
    (0..count).map(|_| z.next_word()).collect()
}

// ============================================================ RSA
// modexp manual di atas bigint sederhana (limb u32 LE)
// — tanpa crate baru. Cukup untuk e = 0x10001 atas
// modulus 2048-bit: square-and-multiply dengan mulmod
// bit-serial (addmod/dblmod), ~34 mulmod per pemulihan.

#[derive(Clone, PartialEq, Eq)]
struct BigUint {
    /// Limb little-endian, tanpa zero di ujung atas
    /// (kecuali nilai 0 = vec kosong).
    limbs: Vec<u32>,
}

impl BigUint {
    fn from_bytes_be(bytes: &[u8]) -> BigUint {
        let mut limbs = Vec::with_capacity(bytes.len() / 4 + 1);
        let mut i = bytes.len();
        while i >= 4 {
            limbs.push(u32::from_be_bytes(bytes[i - 4..i].try_into().unwrap()));
            i -= 4;
        }
        if i > 0 {
            let mut v: u32 = 0;
            for &b in &bytes[..i] {
                v = (v << 8) | (b as u32);
            }
            limbs.push(v);
        }
        let mut b = BigUint { limbs };
        b.normalize();
        b
    }
    fn normalize(&mut self) {
        while self.limbs.last() == Some(&0) {
            self.limbs.pop();
        }
    }
    fn is_zero(&self) -> bool {
        self.limbs.is_empty()
    }
    fn bit_len(&self) -> usize {
        match self.limbs.last() {
            None => 0,
            Some(&top) => (self.limbs.len() - 1) * 32 + (32 - top.leading_zeros() as usize),
        }
    }
    fn bit(&self, i: usize) -> bool {
        let limb = i / 32;
        limb < self.limbs.len() && (self.limbs[limb] >> (i % 32)) & 1 == 1
    }
    fn to_bytes_be(&self) -> Vec<u8> {
        if self.is_zero() {
            return Vec::new();
        }
        let n = (self.bit_len() + 7) / 8;
        let mut out = vec![0u8; n];
        for i in 0..n {
            let byte_idx_from_lsb = i;
            let limb = byte_idx_from_lsb / 4;
            let shift = (byte_idx_from_lsb % 4) * 8;
            out[n - 1 - i] = (self.limbs[limb] >> shift) as u8;
        }
        out
    }
    fn cmp_mag(&self, other: &BigUint) -> std::cmp::Ordering {
        use std::cmp::Ordering::*;
        if self.limbs.len() != other.limbs.len() {
            return self.limbs.len().cmp(&other.limbs.len());
        }
        for i in (0..self.limbs.len()).rev() {
            if self.limbs[i] != other.limbs[i] {
                return self.limbs[i].cmp(&other.limbs[i]);
            }
        }
        Equal
    }
    /// self -= other; wajib self >= other.
    fn sub_assign(&mut self, other: &BigUint) {
        let mut borrow: i64 = 0;
        for i in 0..self.limbs.len() {
            let o = if i < other.limbs.len() {
                other.limbs[i] as i64
            } else {
                0
            };
            let mut v = self.limbs[i] as i64 - o - borrow;
            if v < 0 {
                v += 1 << 32;
                borrow = 1;
            } else {
                borrow = 0;
            }
            self.limbs[i] = v as u32;
        }
        debug_assert_eq!(borrow, 0);
        self.normalize();
    }
    /// (self + other) mod n, dengan self, other < n.
    fn addmod(&self, other: &BigUint, n: &BigUint) -> BigUint {
        let len = self.limbs.len().max(other.limbs.len()) + 1;
        let mut limbs = vec![0u32; len];
        let mut carry: u64 = 0;
        for i in 0..len {
            let a = if i < self.limbs.len() { self.limbs[i] as u64 } else { 0 };
            let b = if i < other.limbs.len() { other.limbs[i] as u64 } else { 0 };
            let v = a + b + carry;
            limbs[i] = v as u32;
            carry = v >> 32;
        }
        let mut r = BigUint { limbs };
        r.normalize();
        if r.cmp_mag(n) != std::cmp::Ordering::Less {
            r.sub_assign(n);
        }
        r
    }
    /// (2*self) mod n, dengan self < n.
    fn dblmod(&self, n: &BigUint) -> BigUint {
        let mut limbs = vec![0u32; self.limbs.len() + 1];
        let mut carry: u32 = 0;
        for i in 0..self.limbs.len() {
            limbs[i] = (self.limbs[i] << 1) | carry;
            carry = self.limbs[i] >> 31;
        }
        limbs[self.limbs.len()] = carry;
        let mut r = BigUint { limbs };
        r.normalize();
        if r.cmp_mag(n) != std::cmp::Ordering::Less {
            r.sub_assign(n);
        }
        r
    }
    /// (a * b) mod n, bit-serial atas bit-bit a.
    fn mulmod(a: &BigUint, b: &BigUint, n: &BigUint) -> BigUint {
        let mut result = BigUint { limbs: Vec::new() };
        if a.is_zero() || b.is_zero() {
            return result;
        }
        let bits = a.bit_len();
        for i in (0..bits).rev() {
            result = result.dblmod(n);
            if a.bit(i) {
                result = result.addmod(b, n);
            }
        }
        result
    }
    fn modexp(base: &BigUint, exp: u32, n: &BigUint) -> BigUint {
        let mut result = BigUint { limbs: vec![1] };
        if result.cmp_mag(n) != std::cmp::Ordering::Less {
            result.sub_assign(n);
        }
        let bits = 32 - exp.leading_zeros();
        for i in (0..bits).rev() {
            result = BigUint::mulmod(&result, &result, n);
            if (exp >> i) & 1 == 1 {
                result = BigUint::mulmod(&result, base, n);
            }
        }
        result
    }
}

/// Unpad OAEP-like referensi (_rsa_unpad): FH/LH
/// saling-XOR dengan SHA-1 satu sama lain; LH harus
/// berawalan SHA-1(20 byte nol), lalu nol-nol, lalu
/// 0x01, lalu payload.
fn rsa_unpad(g: &[u8]) -> Option<Vec<u8>> {
    if g.len() < 43 || g[0] != 0 {
        return None;
    }
    let mut fh = g[1..21].to_vec();
    let mut lh = g[21..].to_vec();
    let h = Sha1::digest(&lh);
    for i in 0..20 {
        fh[i] ^= h[i];
    }
    let h = Sha1::digest(&fh);
    for i in 0..lh.len() {
        lh[i] ^= h[i % 20];
    }
    if Sha1::digest([0u8; 20]).as_slice() != &lh[..20] {
        return None;
    }
    let mut idx = 0usize;
    while idx < lh.len() - 20 && lh[20 + idx] == 0 {
        idx += 1;
    }
    if idx >= lh.len() - 20 || lh[20 + idx] != 1 {
        return None;
    }
    Some(lh[20 + idx + 1..].to_vec())
}

/// rsa_recover pak_extract.py: blob diperlakukan
/// little-endian, modulus = kata-kata u32 LE yang
/// dibaca big-endian, hasil di-byte-reverse sebelum
/// unpad.
fn rsa_recover(scheme: &Scheme, blob: &[u8], modulus_words: &[u32; 64]) -> Option<Vec<u8>> {
    let mut mod_bytes = Vec::with_capacity(256);
    for w in modulus_words {
        mod_bytes.extend_from_slice(&w.to_le_bytes());
    }
    let n = BigUint::from_bytes_be(&mod_bytes);
    let rev: Vec<u8> = blob.iter().rev().cloned().collect();
    let m = BigUint::from_bytes_be(&rev);
    let r = BigUint::modexp(&m, scheme.rsa_exponent, &n);
    let rb = r.to_bytes_be();
    let grev: Vec<u8> = rb.iter().rev().cloned().collect();
    rsa_unpad(&grev)
}

// ============================================================ SM4 kustom
// Port : struktur SM4 standar (32 ronde,
// ECB) dengan S-box/FK/CK milik game dari blob skema.
// Blok sisa < 16 byte diteruskan utuh (persis referensi).

fn sm4_tau(sbox: &[u8; 256], w: u32) -> u32 {
    let b = w.to_be_bytes();
    ((sbox[b[0] as usize] as u32) << 24)
        | ((sbox[b[1] as usize] as u32) << 16)
        | ((sbox[b[2] as usize] as u32) << 8)
        | (sbox[b[3] as usize] as u32)
}
fn sm4_l(w: u32) -> u32 {
    w ^ rot32(w, 2) ^ rot32(w, 10) ^ rot32(w, 18) ^ rot32(w, 24)
}
fn sm4_lk(w: u32) -> u32 {
    w ^ rot32(w, 13) ^ rot32(w, 23)
}

fn sm4_round_keys(scheme: &Scheme, key: &[u8]) -> [u32; 32] {
    let mut k = [0u32; 36];
    for i in 0..4 {
        let mk = u32::from_be_bytes(key[i * 4..i * 4 + 4].try_into().unwrap());
        k[i] = mk ^ scheme.sm4_fk[i];
    }
    let mut rk = [0u32; 32];
    for i in 0..32 {
        k[i + 4] = k[i] ^ sm4_lk(sm4_tau(&scheme.sm4_sbox, k[i + 1] ^ k[i + 2] ^ k[i + 3] ^ scheme.sm4_ck[i]));
        rk[i] = k[i + 4];
    }
    rk
}

fn sm4_crypt_block(scheme: &Scheme, block: &[u8], rk: &[u32; 32]) -> [u8; 16] {
    let mut x = [0u32; 36];
    for i in 0..4 {
        x[i] = u32::from_be_bytes(block[i * 4..i * 4 + 4].try_into().unwrap());
    }
    for i in 0..32 {
        x[i + 4] = x[i] ^ sm4_l(sm4_tau(&scheme.sm4_sbox, x[i + 1] ^ x[i + 2] ^ x[i + 3] ^ rk[i]));
    }
    let mut out = [0u8; 16];
    for (j, w) in [x[35], x[34], x[33], x[32]].iter().enumerate() {
        out[j * 4..j * 4 + 4].copy_from_slice(&w.to_be_bytes());
    }
    out
}

/// Dekripsi ECB; ekor parsial diteruskan utuh.
fn sm4_ecb_decrypt(scheme: &Scheme, key: &[u8], data: &[u8]) -> Vec<u8> {
    let mut rk = sm4_round_keys(scheme, key);
    rk.reverse();
    let n = (data.len() / 16) * 16;
    let mut out = Vec::with_capacity(data.len());
    for chunk in data[..n].chunks_exact(16) {
        out.extend_from_slice(&sm4_crypt_block(scheme, chunk, &rk));
    }
    out.extend_from_slice(&data[n..]);
    out
}

// ============================================================ AES indeks

fn aes256_cbc_decrypt(key: &[u8], iv: &[u8], data: &[u8]) -> Result<Vec<u8>, PakError> {
    use aes::Aes256;
    use cbc::Decryptor;
    use cipher::{BlockDecryptMut, KeyIvInit};
    if key.len() != 32 || iv.len() != 16 || data.is_empty() || data.len() % 16 != 0 {
        return err("parameter AES-256-CBC indeks tidak sah");
    }
    let mut dec = Decryptor::<Aes256>::new_from_slices(key, iv)
        .map_err(|e| perr!("AES-256-CBC init gagal: {e}"))?;
    let mut buf = data.to_vec();
    for chunk in buf.chunks_exact_mut(16) {
        dec.decrypt_block_mut(chunk.into());
    }
    Ok(buf)
}

fn xor_rep(data: &[u8], key: &[u8]) -> Vec<u8> {
    data.iter()
        .enumerate()
        .map(|(i, b)| b ^ key[i % key.len()])
        .collect()
}

fn sha1(data: &[u8]) -> [u8; 20] {
    Sha1::digest(data).into()
}

// ============================================================ sumber

/// Sumber byte acak-akses di balik sebuah pak. `off`
/// adalah offset absolut di sumber (Pak sudah
/// menambahkan base_offset-nya).
pub trait PakSource: Send + Sync {
    fn size(&self) -> u64;
    fn read_at(&self, off: u64, buf: &mut [u8]) -> Result<(), PakError>;
}

/// PakSource atas berkas nyata (read_at posisional,
/// tanpa menggerakkan kursor bersama).
pub struct FileSource {
    file: std::fs::File,
    size: u64,
}

impl FileSource {
    pub fn from_file(file: std::fs::File) -> Result<FileSource, PakError> {
        let size = file
            .metadata()
            .map_err(|e| perr!("metadata berkas gagal: {e}"))?
            .len();
        Ok(FileSource { file, size })
    }
    pub fn open_path(path: &str) -> Result<FileSource, PakError> {
        let file = std::fs::File::open(path)
            .map_err(|e| perr!("buka berkas {path} gagal: {e}"))?;
        Self::from_file(file)
    }
}

impl PakSource for FileSource {
    fn size(&self) -> u64 {
        self.size
    }
    fn read_at(&self, off: u64, buf: &mut [u8]) -> Result<(), PakError> {
        use std::os::unix::fs::FileExt;
        self.file
            .read_exact_at(buf, off)
            .map_err(|e| perr!("baca berkas pada {off} gagal: {e}"))
    }
}

/// PakSource atas potongan memori (untuk uji).
pub struct SliceSource {
    data: Vec<u8>,
}
impl SliceSource {
    pub fn new(data: Vec<u8>) -> SliceSource {
        SliceSource { data }
    }
}
impl PakSource for SliceSource {
    fn size(&self) -> u64 {
        self.data.len() as u64
    }
    fn read_at(&self, off: u64, buf: &mut [u8]) -> Result<(), PakError> {
        let off = off as usize;
        let end = off
            .checked_add(buf.len())
            .filter(|e| *e <= self.data.len())
            .ok_or_else(|| perr!("baca SliceSource di luar batas: {off}+{}", buf.len()))?;
        buf.copy_from_slice(&self.data[off..end]);
        Ok(())
    }
}

// ============================================================ entri

pub const COMP_NONE: i32 = 0;
pub const COMP_ZLIB: i32 = 1;
pub const COMP_ZSTD: i32 = 6;
pub const COMP_OODLE: i32 = 7;
pub const COMP_ZSTDDICT: i32 = 8;

pub const FLAG_NONE: u32 = 0;
pub const FLAG_XOR: u32 = 1;
pub const FLAG_SM4_PH1: u32 = 2;
pub const FLAG_SM4_PH2: u32 = 4;
pub const FLAG_SP: u32 = 16;
pub const FLAG_DYN_SM4: u32 = 17;

pub const MAX_READ: usize = 64 * 1024;

#[derive(Clone, Debug)]
pub struct Entry {
    pub name: Option<String>,
    pub size: i64,
    pub comp_size: u64,
    pub comp_method: i32,
    pub encrypted: bool,
    pub enc_flag: u32,
    pub enc_key_id: i32,
    pub offset: i64,
    pub blocks: Vec<(i64, i64)>,
    pub block_size: u32,
}

// ============================================================ Pak

pub struct Pak {
    scheme: std::sync::Arc<Scheme>,
    source: Box<dyn PakSource>,
    base_offset: u64,
    total_size: u64,
    version: u32,
    mount_point: String,
    mount_bytes: Vec<u8>,
    is_mini: bool,
    entries: Vec<Entry>,
    dictionary: Option<Vec<u8>>,
    noncompressed_content_off: i64,
    padding: u64,
    index_offset: u64,
    index_size: u64,
}

struct IndexCursor<'a> {
    d: &'a [u8],
    p: usize,
}
impl<'a> IndexCursor<'a> {
    fn take(&mut self, n: usize) -> Result<&'a [u8], PakError> {
        let s = self
            .d
            .get(self.p..self.p + n)
            .ok_or_else(|| perr!("indeks terpotong di {} (+{n})", self.p))?;
        self.p += n;
        Ok(s)
    }
    fn u8(&mut self) -> Result<u8, PakError> {
        Ok(self.take(1)?[0])
    }
    fn u32(&mut self) -> Result<u32, PakError> {
        Ok(u32::from_le_bytes(self.take(4)?.try_into().unwrap()))
    }
    fn i32(&mut self) -> Result<i32, PakError> {
        Ok(i32::from_le_bytes(self.take(4)?.try_into().unwrap()))
    }
    fn u64(&mut self) -> Result<u64, PakError> {
        Ok(u64::from_le_bytes(self.take(8)?.try_into().unwrap()))
    }
    fn i64(&mut self) -> Result<i64, PakError> {
        Ok(i64::from_le_bytes(self.take(8)?.try_into().unwrap()))
    }
}

impl Pak {
    pub fn open(
        scheme: std::sync::Arc<Scheme>,
        source: Box<dyn PakSource>,
        base_offset: u64,
        total_size: u64,
    ) -> Result<Pak, PakError> {
        if total_size < 45 {
            return err(format!("ukuran pak terlalu kecil: {total_size}"));
        }
        if base_offset.checked_add(total_size).map_or(true, |e| e > source.size()) {
            return err("rentang pak di luar ukuran sumber");
        }
        let mut pak = Pak {
            scheme,
            source,
            base_offset,
            total_size,
            version: 0,
            mount_point: String::new(),
            mount_bytes: Vec::new(),
            is_mini: false,
            entries: Vec::new(),
            dictionary: None,
            noncompressed_content_off: 0,
            padding: 0,
            index_offset: 0,
            index_size: 0,
        };
        pak.parse_footer_and_index()?;
        Ok(pak)
    }

    pub fn version(&self) -> u32 {
        self.version
    }
    pub fn mount_point(&self) -> &str {
        &self.mount_point
    }
    pub fn entries(&self) -> &[Entry] {
        &self.entries
    }

    /// Baca `buf` penuh dari offset relatif pak `rel`,
    /// dipotong <= 64 KiB per panggilan ke sumber.
    fn read_rel(&self, rel: u64, buf: &mut [u8]) -> Result<(), PakError> {
        let end = rel
            .checked_add(buf.len() as u64)
            .filter(|e| *e <= self.total_size)
            .ok_or_else(|| perr!("baca di luar pak: {rel}+{}", buf.len()))?;
        let _ = end;
        let mut done = 0usize;
        while done < buf.len() {
            let n = (buf.len() - done).min(MAX_READ);
            self.source
                .read_at(self.base_offset + rel + done as u64, &mut buf[done..done + n])?;
            done += n;
        }
        Ok(())
    }

    fn read_vec(&self, rel: u64, len: usize) -> Result<Vec<u8>, PakError> {
        let mut buf = vec![0u8; len];
        self.read_rel(rel, &mut buf)?;
        Ok(buf)
    }

    fn parse_footer_and_index(&mut self) -> Result<(), PakError> {
        // ---- footer 45 byte + deobfuskasi ZUC ----
        let hdr = self.read_vec(self.total_size - 45, 45)?;
        let b_enc_raw = hdr[0];
        let magic = u32::from_le_bytes(hdr[1..5].try_into().unwrap());
        if magic != self.scheme.pak_magic {
            return err(format!("magic pak tidak didukung: 0x{magic:08X}"));
        }
        self.version = u32::from_le_bytes(hdr[5..9].try_into().unwrap());
        let version = self.version;
        let mut ihash: [u8; 20] = hdr[9..29].try_into().unwrap();
        let mut isize = u64::from_le_bytes(hdr[29..37].try_into().unwrap());
        let mut ioff = u64::from_le_bytes(hdr[37..45].try_into().unwrap());
        let hk = generate_key_array(&self.scheme, 16);
        ioff ^= ((hk[0] as u64) << 32) | (hk[1] as u64);
        isize ^= ((hk[10] as u64) << 32) | (hk[11] as u64);
        let mut b_enc = b_enc_raw;
        if version > 4 {
            b_enc ^= (hk[3] & 0xFF) as u8;
        }
        if version >= 6 {
            for i in 0..5 {
                let w = u32::from_le_bytes(ihash[i * 4..i * 4 + 4].try_into().unwrap()) ^ hk[4 + i];
                ihash[i * 4..i * 4 + 4].copy_from_slice(&w.to_le_bytes());
            }
        }
        self.index_offset = ioff;
        self.index_size = isize;
        self.padding = if version <= 8 {
            0
        } else if version < 12 {
            8
        } else {
            28
        };
        self.noncompressed_content_off = if version > 10 { 0 } else { 0x4A };

        // ---- muat + dekripsi indeks ----
        if ioff.checked_add(isize).map_or(true, |e| e > self.total_size) {
            return err(format!(
                "rentang indeks di luar pak: {ioff}+{isize} > {}",
                self.total_size
            ));
        }
        let mut raw = self.read_vec(ioff, isize as usize)?;
        if b_enc == 1 {
            if version >= 8 {
                let enc_off = self
                    .total_size
                    .checked_sub(45 + self.padding + 0x300)
                    .ok_or_else(|| perr!("pak terlalu kecil untuk info enkripsi"))?;
                let enc = self.read_vec(enc_off, 0x300)?;
                let modulus = if version >= 13 {
                    &self.scheme.rsa_modulus_v13p
                } else {
                    &self.scheme.rsa_modulus_v8_12
                };
                let key = rsa_recover(&self.scheme, &enc[0..256], modulus)
                    .ok_or_else(|| perr!("pemulihan RSA kunci indeks gagal"))?;
                let iv = rsa_recover(&self.scheme, &enc[256..512], modulus)
                    .ok_or_else(|| perr!("pemulihan RSA IV indeks gagal"))?;
                if key.len() != 32 || iv.len() != 32 {
                    return err("kunci/IV indeks hasil RSA bukan 32 byte");
                }
                let mut dec = aes256_cbc_decrypt(&key, &iv[..16], &raw)?;
                let pad = *dec.last().ok_or_else(|| perr!("indeks terdekripsi kosong"))?;
                if (1..=16).contains(&pad) && dec.len() >= pad as usize {
                    let p = pad as usize;
                    if dec[dec.len() - p..].iter().all(|&b| b == pad) {
                        dec.truncate(dec.len() - p);
                    }
                }
                raw = dec;
            } else {
                raw = xor_rep(&raw, &self.scheme.xor_key16());
            }
        }
        if sha1(&raw) != ihash {
            return err("SHA-1 indeks tidak cocok — dekripsi indeks gagal");
        }
        self.parse_index(&raw)
    }

    fn parse_index(&mut self, d: &[u8]) -> Result<(), PakError> {
        let mut c = IndexCursor { d, p: 0 };
        let mpl = c.u32()? as usize;
        let mount = c.take(mpl)?.to_vec();
        self.is_mini = mpl > 10;
        self.mount_bytes = if self.is_mini {
            mount.get(9..).unwrap_or(&[]).to_vec()
        } else {
            mount.clone()
        };
        self.mount_point = String::from_utf8_lossy(&self.mount_bytes).into_owned();
        let num_entries = c.u32()? as usize;
        if num_entries > 10_000_000 {
            return err(format!("jumlah entri tidak wajar: {num_entries}"));
        }
        let mut entries = Vec::with_capacity(num_entries);
        for _ in 0..num_entries {
            entries.push(self.parse_entry(&mut c)?);
        }
        self.entries = entries;
        let entries_end = c.p;
        self.load_text_section(d, entries_end)?;
        self.init_dictionary()?;
        Ok(())
    }

    fn parse_entry(&self, c: &mut IndexCursor) -> Result<Entry, PakError> {
        c.take(20)?; // hash entri
        let offset = c.i64()?;
        let size = c.i64()?;
        let comp_method = c.i32()? & 0x0F;
        let comp_size = c.u64()?;
        c.u8()?; // u_00
        c.take(20)?; // hash isi
        let mut blocks = Vec::new();
        if comp_method != COMP_NONE {
            let cnt = c.i32()?;
            if cnt < 0 || cnt > 1_000_000 {
                return err(format!("jumlah blok tidak wajar: {cnt}"));
            }
            for _ in 0..cnt {
                let s = c.i64()?;
                let en = c.i64()?;
                blocks.push((s, en));
            }
        }
        let mut block_size = 0u32;
        let mut encrypted = false;
        let mut enc_flag = 0u32;
        let mut enc_key_id = -1i32;
        if self.version >= 3 {
            block_size = c.u32()?;
            encrypted = c.u8()? != 0;
        }
        if self.version >= 12 {
            enc_flag = c.u32()?;
        }
        if self.version >= 14 {
            enc_key_id = c.i32()?;
        }
        Ok(Entry {
            name: None,
            size,
            comp_size,
            comp_method,
            encrypted,
            enc_flag,
            enc_key_id,
            offset,
            blocks,
            block_size,
        })
    }

    fn load_text_section(&mut self, index: &[u8], rel: usize) -> Result<(), PakError> {
        let ts_owned: Vec<u8>;
        let ts: &[u8] = if rel < index.len() {
            &index[rel..]
        } else {
            let off = self.index_offset + rel as u64;
            let mut szb = [0u8; 8];
            self.read_rel(off, &mut szb)?;
            let sz = i64::from_le_bytes(szb);
            if sz < 0 || sz > 1_000_000_000 {
                return err(format!("ukuran seksi teks tidak wajar: {sz}"));
            }
            ts_owned = self.read_vec(off + 8, sz as usize)?;
            &ts_owned
        };
        let mut c = IndexCursor { d: ts, p: 0 };
        let total_dirs = c.u64()?;
        if total_dirs > 1_000_000 {
            return err(format!("jumlah direktori tidak wajar: {total_dirs}"));
        }
        let clean = |s: &str| -> String {
            s.replace('\x00', "")
                .trim_end_matches(['\r', '\n'])
                .to_string()
        };
        let prefix = if self.is_mini {
            String::from_utf8_lossy(&self.mount_bytes).into_owned()
        } else {
            String::new()
        };
        for _ in 0..total_dirs {
            let nl = c.i32()?;
            if nl < 0 {
                return err("panjang nama direktori negatif");
            }
            let dname = String::from_utf8_lossy(c.take(nl as usize)?).into_owned();
            let fcount = c.i64()?;
            if fcount < 0 || fcount > 10_000_000 {
                return err(format!("jumlah berkas direktori tidak wajar: {fcount}"));
            }
            for _ in 0..fcount {
                let fnl = c.i32()?;
                let name: String = if fnl < 0 {
                    let nchars = (-fnl) as usize;
                    let bytes = c.take(nchars * 2)?;
                    let units: Vec<u16> = bytes
                        .chunks_exact(2)
                        .map(|b| u16::from_le_bytes([b[0], b[1]]))
                        .collect();
                    String::from_utf16_lossy(&units)
                } else {
                    String::from_utf8_lossy(c.take(fnl as usize)?).into_owned()
                };
                let mut didx = c.i32()?;
                if didx < 0 {
                    didx = !didx;
                }
                let full = format!("{}{}", clean(&format!("{prefix}{dname}")), clean(&name));
                if didx >= 0 && (didx as usize) < self.entries.len() {
                    self.entries[didx as usize].name = Some(full);
                }
            }
        }
        Ok(())
    }

    fn init_dictionary(&mut self) -> Result<(), PakError> {
        if !self.entries.iter().any(|e| e.comp_method == COMP_ZSTDDICT) {
            return Ok(());
        }
        let last = self.entries.last().unwrap().clone();
        if last.comp_size != last.size as u64 || last.size < 8 || last.offset <= 0 {
            return Ok(());
        }
        let mut szb = [0u8; 8];
        self.read_rel(last.offset as u64, &mut szb)?;
        let dsz = u64::from_le_bytes(szb);
        if dsz > 512 * 1024 * 1024 {
            return err(format!("ukuran dictionary zstd tidak wajar: {dsz}"));
        }
        self.dictionary = Some(self.read_vec(last.offset as u64 + 16, dsz as usize)?);
        self.entries.pop();
        Ok(())
    }

    // ---- dekripsi blok ----

    fn enc_method(&self, e: &Entry) -> &'static str {
        let v = self.version;
        if v < 10 || e.enc_flag == FLAG_XOR || (e.enc_flag == 0 && e.comp_method == COMP_NONE) {
            return "XOR";
        }
        if (10..12).contains(&v)
            || e.enc_flag == FLAG_SM4_PH1
            || e.enc_flag == FLAG_SM4_PH2
            || (e.enc_flag & 32) == 32
        {
            return "SM4";
        }
        if e.enc_flag == FLAG_SP && v >= 13 {
            return "SP";
        }
        if v >= 14 && (0..3).contains(&(e.enc_flag as i64 - 17)) {
            return "DYN";
        }
        "UNKNOWN"
    }

    fn sm4_key(&self, e: &Entry) -> Result<[u8; 16], PakError> {
        let flag = e.enc_flag;
        let salt: Vec<u8> = if flag == FLAG_NONE || flag == FLAG_SM4_PH1 {
            self.scheme.sm4_salts[0].clone()
        } else if flag == FLAG_SM4_PH2 {
            self.scheme.sm4_salts[1].clone()
        } else {
            let kidx = flag as i64 - 31;
            if kidx < 0 || kidx as usize >= self.scheme.sm4_salts.len() - 2 {
                return err(format!("indeks salt SM4 di luar rentang untuk flag {flag}"));
            }
            let mut s = self.scheme.sm4_salts[2 + kidx as usize].clone();
            s.extend_from_slice(flag.to_string().as_bytes());
            s
        };
        let full = e.name.clone().unwrap_or_default();
        let base = full.rsplit('/').next().unwrap_or("").to_string();
        let stem = match base.rfind('.') {
            Some(idx) => base[..idx].to_string(),
            None => base,
        };
        let mut input = stem.to_lowercase().into_bytes();
        input.extend_from_slice(&salt);
        Ok(sha1(&input)[..16].try_into().unwrap())
    }

    fn dyn_key(&self, e: &Entry) -> Result<[u8; 16], PakError> {
        let idx = (e.enc_key_id as u32 & 0xFF_FFFF) as usize;
        if idx >= self.scheme.dyn_salts.len() {
            return err(format!("indeks kunci dinamis {idx} di luar rentang"));
        }
        Ok(sha1(&self.scheme.dyn_salts[idx])[..16].try_into().unwrap())
    }

    fn decrypt_block(&self, e: &Entry, buf: &[u8]) -> Result<Vec<u8>, PakError> {
        match self.enc_method(e) {
            "XOR" => Ok(xor_rep(buf, &self.scheme.xor_key16())),
            "SP" => Ok(decrypt_sp(&self.scheme, buf)),
            "SM4" => {
                let key = self.sm4_key(e)?;
                Ok(sm4_ecb_decrypt(&self.scheme, &key, buf))
            }
            "DYN" => {
                if e.enc_flag != FLAG_DYN_SM4 {
                    return err(format!("flag DYN belum diimplementasikan: {}", e.enc_flag));
                }
                let key = self.dyn_key(e)?;
                Ok(sm4_ecb_decrypt(&self.scheme, &key, buf))
            }
            _ => err(format!(
                "metode enkripsi tidak dikenal untuk flag {}",
                e.enc_flag
            )),
        }
    }

    /// Urutan baca blok (permutasi LCG semantik int32
    /// C++ persis referensi; hanya untuk SM4/DYN).
    fn block_order(&self, e: &Entry) -> Vec<usize> {
        let n = e.blocks.len();
        let identity: Vec<usize> = (0..n).collect();
        if n < 2 || !e.encrypted {
            return identity;
        }
        let m = self.enc_method(e);
        if m != "SM4" && !(m == "DYN" && e.enc_flag == FLAG_DYN_SM4) {
            return identity;
        }
        let mut indices: Vec<usize> = Vec::with_capacity(n);
        let mut seed: i32 = n as i32;
        while indices.len() < n {
            seed = (0x41C64E6Du64 as i32).wrapping_mul(seed).wrapping_add(12345);
            // q = trunc(seed / 65536) ala C++/Python referensi
            let q: i32 = seed / 0x10000;
            let idx = (((q as u32) as u64 % 0x7FFF) % (n as u64)) as usize;
            if indices.contains(&idx) {
                continue;
            }
            indices.push(idx);
        }
        let mut inv = vec![0usize; n];
        for i in 0..n {
            inv[i] = indices.iter().position(|&v| v == i).unwrap();
        }
        inv
    }

    fn decompress(&self, e: &Entry, chunk: &[u8], expected: usize) -> Result<Vec<u8>, PakError> {
        match e.comp_method {
            COMP_ZLIB => {
                let mut dec = flate2::read::ZlibDecoder::new(chunk);
                let mut out = Vec::with_capacity(expected);
                dec.read_to_end(&mut out)
                    .map_err(|er| perr!("dekompresi zlib gagal: {er}"))?;
                Ok(out)
            }
            COMP_ZSTD => zstd_decompress(chunk, expected, None),
            COMP_ZSTDDICT => zstd_decompress(chunk, expected, self.dictionary.as_deref()),
            COMP_OODLE => err("dekompresi Oodle tidak tersedia"),
            other => err(format!("metode kompresi tidak didukung: {other}")),
        }
    }

    /// Ekstrak satu entri, streaming per blok ke `out`.
    pub fn extract_entry(&self, idx: usize, out: &mut dyn Write) -> Result<(), PakError> {
        let e = self
            .entries
            .get(idx)
            .ok_or_else(|| perr!("indeks entri {idx} di luar rentang"))?
            .clone();
        if e.comp_method == COMP_NONE {
            let start = e.offset + self.noncompressed_content_off;
            if start < 0 || e.size < 0 {
                return err("offset/ukuran entri tak-terkompresi tidak sah");
            }
            if !e.encrypted {
                // salin streaming per 64 KiB
                let mut remaining = e.size as u64;
                let mut pos = start as u64;
                let mut buf = vec![0u8; MAX_READ];
                while remaining > 0 {
                    let n = remaining.min(MAX_READ as u64) as usize;
                    self.read_rel(pos, &mut buf[..n])?;
                    out.write_all(&buf[..n])
                        .map_err(|er| perr!("tulis hasil ekstrak gagal: {er}"))?;
                    pos += n as u64;
                    remaining -= n as u64;
                }
                return Ok(());
            }
            let buf = self.read_vec(start as u64, e.size as usize)?;
            let plain = self.decrypt_block(&e, &buf)?;
            out.write_all(&plain)
                .map_err(|er| perr!("tulis hasil ekstrak gagal: {er}"))?;
            return Ok(());
        }
        let order = self.block_order(&e);
        let mut produced: i64 = 0;
        for out_pos in 0..e.blocks.len() {
            let (s, en) = e.blocks[order[out_pos]];
            let bsz = en - s;
            if bsz < 0 {
                return err("rentang blok negatif");
            }
            let read_len = if e.encrypted {
                ((bsz + 15) & !15) as usize
            } else {
                bsz as usize
            };
            let mut buf = self.read_vec(s as u64, read_len)?;
            if e.encrypted {
                buf = self.decrypt_block(&e, &buf)?;
            }
            buf.truncate(bsz as usize);
            let expected = ((e.size - produced).min(e.block_size as i64)).max(0) as usize;
            let plain = self.decompress(&e, &buf, expected)?;
            produced += plain.len() as i64;
            out.write_all(&plain)
                .map_err(|er| perr!("tulis hasil ekstrak gagal: {er}"))?;
        }
        Ok(())
    }
}

/// Dekripsi SP (flag 16): 4 byte pertama di-XOR byte
/// kunci terpilih menurut ukuran blok, lalu tiap kata
/// berikutnya di-XOR kata plaintext sebelumnya.
fn decrypt_sp(scheme: &Scheme, buf: &[u8]) -> Vec<u8> {
    let mut b = buf.to_vec();
    let size = b.len();
    if size < 8 {
        return b;
    }
    let k = &scheme.sp_key;
    b[0] ^= k[size & 3];
    b[1] ^= k[(size + 1) & 3];
    b[2] ^= k[(size + 2) & 3];
    b[3] ^= k[(size - 1) & 3];
    let words = size / 4;
    let mut prev = u32::from_le_bytes(b[0..4].try_into().unwrap());
    for i in 1..words {
        let w = u32::from_le_bytes(b[i * 4..i * 4 + 4].try_into().unwrap()) ^ prev;
        b[i * 4..i * 4 + 4].copy_from_slice(&w.to_le_bytes());
        prev = w;
    }
    b
}

/// Dekompresi satu blok zstd (<= 64 KiB keluaran) via
/// ruzstd murni-Rust; dictionary opsional (format
/// terlatih atau konten mentah).
fn zstd_decompress(chunk: &[u8], expected: usize, dictionary: Option<&[u8]>) -> Result<Vec<u8>, PakError> {
    use ruzstd::decoding::{Dictionary, FrameDecoder};
    let mut decoder = FrameDecoder::new();
    if let Some(dict) = dictionary {
        // Dictionary terlatih (bermagic, format yang
        // disimpan UE) didukung penuh. Dictionary
        // konten-mentah tidak bisa dibangun di ruzstd
        // 0.8.3 (tipe scratch-nya privat, tanpa
        // konstruktor raw) -> fail-closed, bukan tebak.
        let d = Dictionary::decode_dict(dict).map_err(|e| {
            perr!("dictionary zstd tidak ter-parse (mentah?): {e:?}")
        })?;
        decoder
            .add_dict(d)
            .map_err(|e| perr!("dictionary zstd ditolak: {e:?}"))?;
    }
    decoder
        .init(chunk)
        .map_err(|e| perr!("inisialisasi frame zstd gagal: {e:?}"))?;
    let mut out = vec![0u8; expected];
    let n = decoder
        .decode_all(chunk, &mut out)
        .map_err(|e| perr!("dekompresi zstd gagal: {e:?}"))?;
    out.truncate(n);
    Ok(out)
}
