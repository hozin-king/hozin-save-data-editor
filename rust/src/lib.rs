//! Crypto save Tahu Bulat / Food Truck / Citampi / Sniper 3D.
//!
//! Port Rust dari implementasi Kotlin (TahuCrypto.kt, CitampiCrypto.kt).
//! - DES/ECB/PKCS5 untuk save Tahu Bulat + Food Truck (OwnSaveData)
//! - AES-256-CBC/PKCS7 + System.Random.NET Core untuk save Citampi
//! (Ikaan.Utility.IkaanDataFormat)
//! - RC4 + CRC32 + SaveDocument biner untuk save Sniper 3D
//! (TFG.Core.SaveDocument, magic FSD1)
//!
//! Fungsi publik di sini murni (tanpa JNI) supaya bisa diuji langsung
//! lewat `cargo test`. Lapisan JNI di bawah hanya meneruskan byte.
//!
//! Sejak v1.50.0 crate ini juga memuat modul `vault`
//! (src/vault.rs): semua kunci statis aplikasi + operasi
//! yang memakainya + tabel data tertanam. Fungsi vault
//! TIDAK diekspor sebagai simbol JNI — ia didaftarkan
//! lewat RegisterNatives dari JNI_OnLoad di bawah ini,
//! supaya.dynsym tidak menjadi peta jalan pembedah.

mod md5;
mod pubg_pak;
mod table_codec;
mod vault;
// push108 (model runtime): TIDAK ada lagi modul
// bangkitan build. Material sensitif vault hidup di
// berkas brain terenkripsi yang tertanam sebagai
// payload dan dibuka saat runtime oleh modul brain;
// metode-metode vault ada di modul methods dengan
// masukan rahasia dari brain.
mod brain;
mod methods;

/// Titik masuk pemuatan.so: daftarkan fungsi-fungsi
/// vault ke kelas VaultNative (RegisterNatives).
/// Fail-soft dengan sengaja: kegagalan registrasi TIDAK
/// boleh menggagalkan pemuatan.so, karena fungsi
/// NativeCrypto lama (simbol JNI biasa) harus tetap
/// hidup; kesalahan tertunda dibersihkan supaya tidak
/// bocor ke pemanggil loadLibrary.
#[no_mangle]
pub extern "system" fn JNI_OnLoad(
    vm: jni::JavaVM,
    _reserved: *mut std::ffi::c_void,
) -> jni::sys::jint {
    if let Ok(mut env) = vm.get_env() {
        if vault::register_vault_natives(&mut env).is_err() {
            let _ = env.exception_clear();
        }
    }
    jni::sys::JNI_VERSION_1_6
}

use aes::Aes256;
use cbc::{Decryptor, Encryptor};
use cipher::{
    generic_array::GenericArray, BlockDecrypt, BlockDecryptMut, BlockEncrypt, BlockEncryptMut,
    KeyInit, KeyIvInit,
};
use des::Des;

// ---------------------------------------------------------------- DES

fn des_crypt_blocks(key8: &[u8], data: &mut [u8], encrypt: bool) {
    let cipher = Des::new_from_slice(key8).expect("kunci DES selalu 8 byte");
    for chunk in data.chunks_exact_mut(8) {
        let block = GenericArray::from_mut_slice(chunk);
        if encrypt {
            cipher.encrypt_block(block);
        } else {
            cipher.decrypt_block(block);
        }
    }
}

/// DES/ECB/PKCS5 encrypt. None bila panjang kunci bukan 8 byte.
pub fn des_encrypt(key8: &[u8], plain: &[u8]) -> Option<Vec<u8>> {
    if key8.len() != 8 {
        return None;
    }
    let pad_len = 8 - (plain.len() % 8);
    let mut padded = plain.to_vec();
    padded.extend(std::iter::repeat(pad_len as u8).take(pad_len));
    des_crypt_blocks(key8, &mut padded, true);
    Some(padded)
}

/// DES/ECB/PKCS5 decrypt. None bila panjang data bukan kelipatan 8,
/// data kosong, atau padding tidak valid (sama seperti BadPaddingException
/// di javax.crypto yang ditangkap jadi null di Kotlin).
pub fn des_decrypt(key8: &[u8], data: &[u8]) -> Option<Vec<u8>> {
    if key8.len() != 8 || data.is_empty() || data.len() % 8 != 0 {
        return None;
    }
    let mut out = data.to_vec();
    des_crypt_blocks(key8, &mut out, false);
    let pad = *out.last()? as usize;
    if pad == 0 || pad > 8 {
        return None;
    }
    if !out[out.len() - pad..].iter().all(|&b| b as usize == pad) {
        return None;
    }
    out.truncate(out.len() - pad);
    Some(out)
}

// ---------------------------------------------------------------- AES

/// AES-256-CBC/PKCS7 encrypt. None bila panjang key/IV salah.
pub fn aes_cbc_encrypt(key32: &[u8], iv16: &[u8], plain: &[u8]) -> Option<Vec<u8>> {
    let enc = Encryptor::<Aes256>::new_from_slices(key32, iv16).ok()?;
    Some(enc.encrypt_padded_vec_mut::<cipher::block_padding::Pkcs7>(plain))
}

/// AES-256-CBC/PKCS7 decrypt. None bila panjang key/IV salah, panjang
/// data bukan kelipatan 16, atau padding tidak valid.
pub fn aes_cbc_decrypt(key32: &[u8], iv16: &[u8], data: &[u8]) -> Option<Vec<u8>> {
    let dec = Decryptor::<Aes256>::new_from_slices(key32, iv16).ok()?;
    dec.decrypt_padded_vec_mut::<cipher::block_padding::Pkcs7>(data)
        .ok()
}

// ------------------------------------------------------- System.Random

/// System.Random.NET Core (subtractive generator), port persis dari
/// CitampiCrypto.kt. Aritmetika i64 supaya tidak ada overflow: semua
/// nilai Kotlin tetap di dalam rentang i32, jadi hasilnya identik.
struct DotNetRandom {
    seed_array: [i64; 56],
    inext: usize,
    inextp: usize,
}

impl DotNetRandom {
    fn new(seed: i32) -> Self {
        const MBIG: i64 = 2147483647;
        const MSEED: i64 = 161803398;
        let mut seed_array = [0i64; 56];
        let num = if seed == i32::MIN {
            MBIG
        } else {
            (seed as i64).abs()
        };
        let mut num2 = MSEED - num;
        seed_array[55] = num2;
        let mut num3: i64 = 1;
        for i in 1..=54 {
            let num4 = (21 * i) % 55;
            seed_array[num4 as usize] = num3;
            num3 = num2 - num3;
            if num3 < 0 {
                num3 += MBIG;
            }
            num2 = seed_array[num4 as usize];
        }
        for _ in 0..4 {
            for k in 1..=55 {
                let idx = 1 + (k + 30) % 55;
                seed_array[k as usize] -= seed_array[idx as usize];
                if seed_array[k as usize] < 0 {
                    seed_array[k as usize] += MBIG;
                }
            }
        }
        DotNetRandom {
            seed_array,
            inext: 0,
            inextp: 21,
        }
    }

    fn next_double(&mut self) -> f64 {
        const MBIG: i64 = 2147483647;
        self.inext += 1;
        if self.inext >= 56 {
            self.inext = 1;
        }
        self.inextp += 1;
        if self.inextp >= 56 {
            self.inextp = 1;
        }
        let mut num = self.seed_array[self.inext] - self.seed_array[self.inextp];
        if num == MBIG {
            num -= 1;
        }
        if num < 0 {
            num += MBIG;
        }
        self.seed_array[self.inext] = num;
        num as f64 * (1.0 / MBIG as f64)
    }
}

/// 16 posisi IV (1..47, terurut naik) — replika _getIndiciesMap.
pub fn citampi_indicies(seed: i32) -> [i32; 16] {
    let mut rng = DotNetRandom::new(seed);
    let mut out: Vec<i32> = Vec::with_capacity(16);
    while out.len() < 16 {
        let v = (rng.next_double() * 48.0) as i32;
        if v == 0 || out.contains(&v) {
            continue;
        }
        out.push(v);
    }
    out.sort_unstable();
    let mut arr = [0i32; 16];
    arr.copy_from_slice(&out);
    arr
}

// ---------------------------------------------------------------- Sniper 3D

use serde_json::{Map, Value};

/// App.DefaultSaveGameKey (16 byte, konstanta game dari APK).
/// Repo aplikasi ini privat — perlakuannya sama seperti key DES
/// Tahu Bulat/Food Truck yang sudah ada di TahuCrypto.kt.
const SNIPER_MASK: [u8; 16] = [
    0x5b, 0x52, 0x65, 0x24, 0x03, 0xe8, 0xab, 0x09, 0xc4, 0x2a, 0x29, 0xfe, 0xa7, 0x04, 0x52, 0x59,
];

/// Parse Guid string (32 hex, boleh pakai '-') ke byte.NET
/// Guid.ToByteArray: Data1 u32 LE, Data2 u16 LE, Data3 u16 LE,
/// 8 byte terakhir apa adanya. BUKAN urutan uuid big-endian —
/// itulah bug yang dulu bikin CRC gagal di file asli (Python:
/// `uuid.UUID.bytes` salah, `bytes_le` benar).
pub fn guid_to_bytes_le(guid: &str) -> Option<[u8; 16]> {
    let hex: String = guid.chars().filter(|c| *c != '-').collect();
    if hex.len() != 32 || !hex.bytes().all(|b| b.is_ascii_hexdigit()) {
        return None;
    }
    let raw: Vec<u8> = (0..16)
        .map(|i| u8::from_str_radix(&hex[i * 2..i * 2 + 2], 16).ok())
        .collect::<Option<Vec<u8>>>()?;
    let mut out = [0u8; 16];
    out[0..4].copy_from_slice(&[raw[3], raw[2], raw[1], raw[0]]);
    out[4..6].copy_from_slice(&[raw[5], raw[4]]);
    out[6..8].copy_from_slice(&[raw[7], raw[6]]);
    out[8..16].copy_from_slice(&raw[8..16]);
    Some(out)
}

/// Kunci save 16 byte = Guid(userId).ToByteArray XOR mask.
/// Guid kosong -> kunci = mask itu sendiri (SaveGameKeyFromUserId).
pub fn sniper_derive_key(guid: &str) -> Option<[u8; 16]> {
    if guid.trim().is_empty() {
        return Some(SNIPER_MASK);
    }
    let g = guid_to_bytes_le(guid)?;
    let mut key = [0u8; 16];
    for i in 0..16 {
        key[i] = g[i] ^ SNIPER_MASK[i];
    }
    Some(key)
}

/// RC4 standar (KSA+PRGA, tanpa drop). Enkripsi = dekripsi.
pub fn rc4(key: &[u8], data: &[u8]) -> Vec<u8> {
    let mut s = [0u8; 256];
    for i in 0..256 {
        s[i] = i as u8;
    }
    let mut j = 0usize;
    for i in 0..256 {
        j = (j + s[i] as usize + key[i % key.len()] as usize) & 0xFF;
        s.swap(i, j);
    }
    let mut out = Vec::with_capacity(data.len());
    let (mut i, mut j) = (0usize, 0usize);
    for &b in data {
        i = (i + 1) & 0xFF;
        j = (j + s[i] as usize) & 0xFF;
        s.swap(i, j);
        out.push(b ^ s[(s[i] as usize + s[j] as usize) & 0xFF]);
    }
    out
}

const fn make_crc_table() -> [u32; 256] {
    let mut table = [0u32; 256];
    let mut i = 0;
    while i < 256 {
        let mut c = i as u32;
        let mut k = 0;
        while k < 8 {
            c = if c & 1 != 0 { 0xEDB8_8320 ^ (c >> 1) } else { c >> 1 };
            k += 1;
        }
        table[i] = c;
        i += 1;
    }
    table
}
const CRC_TABLE: [u32; 256] = make_crc_table();

/// CRC-32 zlib (IEEE, reflected) — sama seperti binascii.crc32.
pub fn crc32(data: &[u8]) -> u32 {
    let mut crc = 0xFFFF_FFFFu32;
    for &b in data {
        crc = CRC_TABLE[((crc ^ b as u32) & 0xFF) as usize] ^ (crc >> 8);
    }
    crc ^ 0xFFFF_FFFF
}

// --- SaveDocument biner <-> JSON -----------------------------------------
// Node JSON memakai format yang sama dengan decryptor Python:
// {"$type": "Object"|"Array"|"String"|"Number"|"Bool", "value":...}
// Dokumen: {"Version": <int>, "root": {<key>: <node>...}}

struct BinReader<'a> {
    d: &'a [u8],
    p: usize,
}

impl<'a> BinReader<'a> {
    fn byte(&mut self) -> Option<u8> {
        let v = *self.d.get(self.p)?;
        self.p += 1;
        Some(v)
    }

    fn i32(&mut self) -> Option<i32> {
        let b: [u8; 4] = self.d.get(self.p..self.p + 4)?.try_into().ok()?;
        self.p += 4;
        Some(i32::from_le_bytes(b))
    }

    fn f64(&mut self) -> Option<f64> {
        let b: [u8; 8] = self.d.get(self.p..self.p + 8)?.try_into().ok()?;
        self.p += 8;
        Some(f64::from_le_bytes(b))
    }

    ///.NET BinaryReader.ReadString: panjang varint 7-bit + UTF-8.
    fn string(&mut self) -> Option<String> {
        let mut n: usize = 0;
        let mut shift = 0;
        loop {
            let b = self.byte()?;
            n |= ((b & 0x7F) as usize) << shift;
            if b & 0x80 == 0 {
                break;
            }
            shift += 7;
            if shift > 28 {
                return None;
            }
        }
        let bytes = self.d.get(self.p..self.p + n)?;
        self.p += n;
        String::from_utf8(bytes.to_vec()).ok()
    }
}

fn parse_value(r: &mut BinReader) -> Option<Value> {
    match r.byte()? {
        1 => {
            let obj = parse_object(r)?;
            let mut node = Map::new();
            node.insert("$type".to_string(), Value::String("Object".to_string()));
            node.insert("value".to_string(), Value::Object(obj));
            Some(Value::Object(node))
        }
        2 => {
            let n = r.i32()?;
            if n < 0 {
                return None;
            }
            let mut arr = Vec::with_capacity(n as usize);
            for _ in 0..n {
                arr.push(parse_value(r)?);
            }
            let mut node = Map::new();
            node.insert("$type".to_string(), Value::String("Array".to_string()));
            node.insert("value".to_string(), Value::Array(arr));
            Some(Value::Object(node))
        }
        3 => {
            let s = r.string()?;
            let mut node = Map::new();
            node.insert("$type".to_string(), Value::String("String".to_string()));
            node.insert("value".to_string(), Value::String(s));
            Some(Value::Object(node))
        }
        4 => {
            let v = r.f64()?;
            let mut node = Map::new();
            node.insert("$type".to_string(), Value::String("Number".to_string()));
            node.insert(
                "value".to_string(),
                Value::Number(serde_json::Number::from_f64(v)?),
            );
            Some(Value::Object(node))
        }
        5 => {
            let v = r.byte()? & 1 != 0;
            let mut node = Map::new();
            node.insert("$type".to_string(), Value::String("Bool".to_string()));
            node.insert("value".to_string(), Value::Bool(v));
            Some(Value::Object(node))
        }
        _ => None,
    }
}

fn parse_object(r: &mut BinReader) -> Option<Map<String, Value>> {
    let n = r.i32()?;
    if n < 0 {
        return None;
    }
    let mut obj = Map::new();
    for _ in 0..n {
        let k = r.string()?;
        let v = parse_value(r)?;
        obj.insert(k, v);
    }
    Some(obj)
}

/// Payload biner (sudah di-RC4-decrypt bila version 1) -> dokumen JSON.
pub fn sniper_parse_document(payload: &[u8]) -> Option<Value> {
    let mut r = BinReader { d: payload, p: 0 };
    let version = r.i32()?;
    let root = parse_object(&mut r)?;
    if r.p != payload.len() {
        return None;
    }
    let mut doc = Map::new();
    doc.insert("Version".to_string(), Value::Number(version.into()));
    doc.insert("root".to_string(), Value::Object(root));
    Some(Value::Object(doc))
}

fn write_string(w: &mut Vec<u8>, s: &str) {
    let raw = s.as_bytes();
    let mut n = raw.len();
    loop {
        let b = (n & 0x7F) as u8;
        n >>= 7;
        if n != 0 {
            w.push(b | 0x80);
        } else {
            w.push(b);
            break;
        }
    }
    w.extend_from_slice(raw);
}

fn write_value(w: &mut Vec<u8>, v: &Value) -> bool {
    let obj = match v.as_object() {
        Some(o) => o,
        None => return false,
    };
    let t = match obj.get("$type").and_then(|t| t.as_str()) {
        Some(t) => t,
        None => return false,
    };
    let value = match obj.get("value") {
        Some(v) => v,
        None => return false,
    };
    match t {
        "Object" => {
            let map = match value.as_object() {
                Some(m) => m,
                None => return false,
            };
            w.push(1);
            write_object(w, map)
        }
        "Array" => {
            let arr = match value.as_array() {
                Some(a) => a,
                None => return false,
            };
            w.push(2);
            w.extend_from_slice(&(arr.len() as i32).to_le_bytes());
            for e in arr {
                if !write_value(w, e) {
                    return false;
                }
            }
            true
        }
        "String" => {
            let s = match value.as_str() {
                Some(s) => s,
                None => return false,
            };
            w.push(3);
            write_string(w, s);
            true
        }
        "Number" => {
            let n = match value.as_f64() {
                Some(n) => n,
                None => return false,
            };
            w.push(4);
            w.extend_from_slice(&n.to_le_bytes());
            true
        }
        "Bool" => {
            let b = match value.as_bool() {
                Some(b) => b,
                None => return false,
            };
            w.push(5);
            w.push(if b { 1 } else { 0 });
            true
        }
        _ => false,
    }
}

fn write_object(w: &mut Vec<u8>, obj: &Map<String, Value>) -> bool {
    w.extend_from_slice(&(obj.len() as i32).to_le_bytes());
    for (k, v) in obj {
        write_string(w, k);
        if !write_value(w, v) {
            return false;
        }
    }
    true
}

/// Dokumen JSON -> payload biner (belum di-RC4).
pub fn sniper_build_document(doc: &Value) -> Option<Vec<u8>> {
    let obj = doc.as_object()?;
    let version = obj.get("Version")?.as_i64()?;
    if !(i32::MIN as i64..=i32::MAX as i64).contains(&version) {
        return None;
    }
    let root = obj.get("root")?.as_object()?;
    let mut w = Vec::new();
    w.extend_from_slice(&(version as i32).to_le_bytes());
    if !write_object(&mut w, root) {
        return None;
    }
    Some(w)
}

/// Decrypt file.bin FSD1 -> dokumen JSON (compact), atau None bila
/// magic salah, CRC tidak cocok (Guid salah), atau payload rusak.
pub fn sniper_decrypt(guid: &str, file: &[u8]) -> Option<Vec<u8>> {
    if file.len() < 9 || &file[0..4] != b"FSD1" {
        return None;
    }
    let stored = u32::from_le_bytes(file[4..8].try_into().ok()?);
    let version = file[8];
    let payload = &file[9..];
    let key = sniper_derive_key(guid)?;
    let key_int = u32::from_le_bytes(key[0..4].try_into().ok()?);
    // CRC dihitung atas payload TERENKRIPSI — cek sebelum decrypt.
    if stored ^ key_int != crc32(payload) {
        return None;
    }
    let plain = match version {
        1 => rc4(&key, payload),
        0 => payload.to_vec(),
        _ => return None,
    };
    let doc = sniper_parse_document(&plain)?;
    serde_json::to_vec(&doc).ok()
}

/// Encrypt dokumen JSON -> file.bin FSD1 utuh (header CRC dihitung
/// ulang). `version` 0 = plaintext, 1 = RC4 (yang dipakai game).
pub fn sniper_encrypt(guid: &str, doc_json: &[u8], version: u8) -> Option<Vec<u8>> {
    if version > 1 {
        return None;
    }
    let doc: Value = serde_json::from_slice(doc_json).ok()?;
    let payload = sniper_build_document(&doc)?;
    let key = sniper_derive_key(guid)?;
    let enc = if version == 1 { rc4(&key, &payload) } else { payload };
    let key_int = u32::from_le_bytes(key[0..4].try_into().ok()?);
    let stored = crc32(&enc) ^ key_int;
    let mut out = Vec::with_capacity(9 + enc.len());
    out.extend_from_slice(b"FSD1");
    out.extend_from_slice(&stored.to_le_bytes());
    out.push(version);
    out.extend_from_slice(&enc);
    Some(out)
}

// ---------------------------------------------------------------- JNI

use jni::objects::{JByteArray, JClass, JString};
use jni::sys::{jbyteArray, jint, jintArray};
use jni::JNIEnv;

fn bytes_or_null(env: &mut JNIEnv, result: Option<Vec<u8>>) -> jbyteArray {
    match result {
        Some(out) => env
            .byte_array_from_slice(&out)
            .map(|a| a.into_raw())
            .unwrap_or(std::ptr::null_mut()),
        None => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_hozinking_tahubulatsavetool_NativeCrypto_desDecrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    key: JByteArray<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| {
        let k = env.convert_byte_array(&key).ok()?;
        let d = env.convert_byte_array(&data).ok()?;
        des_decrypt(&k, &d)
    })();
    bytes_or_null(&mut env, result)
}

#[no_mangle]
pub extern "system" fn Java_com_hozinking_tahubulatsavetool_NativeCrypto_desEncrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    key: JByteArray<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| {
        let k = env.convert_byte_array(&key).ok()?;
        let d = env.convert_byte_array(&data).ok()?;
        des_encrypt(&k, &d)
    })();
    bytes_or_null(&mut env, result)
}

#[no_mangle]
pub extern "system" fn Java_com_hozinking_tahubulatsavetool_NativeCrypto_aesCbcDecrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    key: JByteArray<'local>,
    iv: JByteArray<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| {
        let k = env.convert_byte_array(&key).ok()?;
        let v = env.convert_byte_array(&iv).ok()?;
        let d = env.convert_byte_array(&data).ok()?;
        aes_cbc_decrypt(&k, &v, &d)
    })();
    bytes_or_null(&mut env, result)
}

#[no_mangle]
pub extern "system" fn Java_com_hozinking_tahubulatsavetool_NativeCrypto_aesCbcEncrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    key: JByteArray<'local>,
    iv: JByteArray<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| {
        let k = env.convert_byte_array(&key).ok()?;
        let v = env.convert_byte_array(&iv).ok()?;
        let d = env.convert_byte_array(&data).ok()?;
        aes_cbc_encrypt(&k, &v, &d)
    })();
    bytes_or_null(&mut env, result)
}

#[no_mangle]
pub extern "system" fn Java_com_hozinking_tahubulatsavetool_NativeCrypto_citampiIndicies<'local>(
    env: JNIEnv<'local>,
    _class: JClass<'local>,
    seed: jint,
) -> jintArray {
    let idx = citampi_indicies(seed);
    match env.new_int_array(16) {
        Ok(arr) => {
            let _ = env.set_int_array_region(&arr, 0, &idx);
            arr.into_raw()
        }
        Err(_) => std::ptr::null_mut(),
    }
}

/// Decrypt file Sniper 3D (.bin FSD1) -> dokumen JSON, atau null bila
/// magic salah / CRC tidak cocok (Guid salah) / payload rusak.
#[no_mangle]
pub extern "system" fn Java_com_hozinking_tahubulatsavetool_NativeCrypto_sniperDecrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    guid: JString<'local>,
    data: JByteArray<'local>,
) -> jbyteArray {
    let result = (|| {
        let g: String = env.get_string(&guid).ok()?.into();
        let d = env.convert_byte_array(&data).ok()?;
        sniper_decrypt(&g, &d)
    })();
    bytes_or_null(&mut env, result)
}

/// Encrypt dokumen JSON -> file Sniper 3D (.bin FSD1), atau null bila
/// JSON/dokumen tidak valid.
#[no_mangle]
pub extern "system" fn Java_com_hozinking_tahubulatsavetool_NativeCrypto_sniperEncrypt<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    guid: JString<'local>,
    doc: JByteArray<'local>,
    version: jint,
) -> jbyteArray {
    let result = (|| {
        let g: String = env.get_string(&guid).ok()?.into();
        let d = env.convert_byte_array(&doc).ok()?;
        sniper_encrypt(&g, &d, version as u8)
    })();
    bytes_or_null(&mut env, result)
}

// ---------------------------------------------------------------- test

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn indicies_seed_ff_matches_python() {
        assert_eq!(
            citampi_indicies(0xff),
            [2, 4, 6, 7, 13, 14, 16, 17, 19, 22, 25, 26, 30, 44, 45, 47]
        );
    }

    #[test]
    fn des_round_trip_and_bad_padding() {
        let key = b"testkey1";
        let plain = b"{\"uang\":12345}";
        let cipher = des_encrypt(key, plain).unwrap();
        assert_eq!(cipher.len() % 8, 0);
        assert_eq!(des_decrypt(key, &cipher).unwrap(), plain);
        // Padding rusak -> None.
        let mut bad = cipher.clone();
        *bad.last_mut().unwrap() = 0x07;
        assert!(des_decrypt(key, &bad).is_none());
        // Panjang bukan kelipatan 8 -> None.
        assert!(des_decrypt(key, &[1, 2, 3]).is_none());
        // Plaintext kosong -> satu blok padding penuh.
        assert_eq!(des_encrypt(key, b"").unwrap().len(), 8);
        assert_eq!(des_decrypt(key, &des_encrypt(key, b"").unwrap()).unwrap(), b"");
    }

    #[test]
    fn aes_round_trip_and_bad_padding() {
        let key = [7u8; 32];
        let iv = [3u8; 16];
        let plain = b"[{\"key\":\"MONEY\",\"value\":\"100\"}]";
        let cipher = aes_cbc_encrypt(&key, &iv, plain).unwrap();
        assert_eq!(cipher.len() % 16, 0);
        assert_eq!(aes_cbc_decrypt(&key, &iv, &cipher).unwrap(), plain);
        let mut bad = cipher.clone();
        *bad.last_mut().unwrap() ^= 0x01;
        assert!(aes_cbc_decrypt(&key, &iv, &bad).is_none());
        assert!(aes_cbc_decrypt(&key, &iv, &[1, 2, 3]).is_none());
    }

    // --- Sniper 3D -----------------------------------------------------

    #[test]
    fn guid_bytes_le_dotnet_order() {
        // Guid dummy (BUKAN Guid user asli): Data1/Data2/Data3
        // little-endian, 8 byte terakhir apa adanya.
        assert_eq!(
            guid_to_bytes_le("00112233-4455-6677-8899-aabbccddeeff").unwrap(),
            [0x33, 0x22, 0x11, 0x00, 0x55, 0x44, 0x77, 0x66,
             0x88, 0x99, 0xaa, 0xbb, 0xcc, 0xdd, 0xee, 0xff]
        );
        // Tanpa '-' hasilnya sama.
        assert_eq!(
            guid_to_bytes_le("00112233445566778899aabbccddeeff").unwrap(),
            guid_to_bytes_le("00112233-4455-6677-8899-aabbccddeeff").unwrap()
        );
        // Format salah -> None.
        assert!(guid_to_bytes_le("xyz").is_none());
        assert!(guid_to_bytes_le("00112233-4455-6677-8899-aabbccddee").is_none());
        assert!(guid_to_bytes_le("00112233-4455-6677-8899-aabbccddeefg").is_none());
        // Guid kosong -> kunci = mask itu sendiri.
        assert_eq!(sniper_derive_key("").unwrap(), SNIPER_MASK);
        assert_eq!(sniper_derive_key("   ").unwrap(), SNIPER_MASK);
    }

    #[test]
    fn rc4_known_vector_and_crc32() {
        // Vektor klasik RC4 (Wikipedia): key "Key", plaintext "Plaintext".
        assert_eq!(
            rc4(b"Key", b"Plaintext"),
            vec![0xBB, 0xF3, 0x16, 0xE8, 0xD9, 0x40, 0xAF, 0x0A, 0xD3]
        );
        // RC4 simetris: decrypt(cipher) = plain.
        let key = b"sniper-test-key!";
        let data = b"{\"Version\":0,\"root\":{}}";
        assert_eq!(rc4(key, &rc4(key, data)), data);
        // CRC-32 zlib: "123456789" -> 0xCBF43926.
        assert_eq!(crc32(b"123456789"), 0xCBF4_3926);
        assert_eq!(crc32(b""), 0);
    }

    #[test]
    fn sniper_round_trip_synthetic() {
        let guid = "00112233-4455-6677-8899-aabbccddeeff";
        let doc = serde_json::json!({
            "Version": 3,
            "root": {
                "Name": {"$type": "String", "value": "Hozin ✓"},
                "Level": {"$type": "Number", "value": 42.5},
                "Alive": {"$type": "Bool", "value": true},
                "Bag": {"$type": "Array", "value": [
                    {"$type": "Number", "value": 1.0},
                    {"$type": "String", "value": "x"}
                ]},
                "Nested": {"$type": "Object", "value": {
                    "Empty": {"$type": "Object", "value": {}}
                }}
            }
        });
        let doc_json = serde_json::to_vec(&doc).unwrap();
        let file = sniper_encrypt(guid, &doc_json, 1).unwrap();
        assert_eq!(&file[0..4], b"FSD1");
        assert_eq!(file[8], 1);
        let back = sniper_decrypt(guid, &file).unwrap();
        assert_eq!(serde_json::from_slice::<Value>(&back).unwrap(), doc);
        // Encrypt ulang hasil decrypt -> byte-identik dengan file pertama.
        assert_eq!(sniper_encrypt(guid, &back, 1).unwrap(), file);
        // Version 0 (plaintext) juga round-trip.
        let plain_file = sniper_encrypt(guid, &doc_json, 0).unwrap();
        assert_eq!(plain_file[8], 0);
        assert_eq!(sniper_decrypt(guid, &plain_file).unwrap(), back);
        // Version > 1 ditolak.
        assert!(sniper_encrypt(guid, &doc_json, 2).is_none());
        // Dokumen rusak ditolak (tanpa root / tanpa Version).
        assert!(sniper_encrypt(guid, b"{\"Version\":0}", 1).is_none());
        assert!(sniper_encrypt(guid, b"not json", 1).is_none());
    }

    #[test]
    fn sniper_wrong_guid_fails_crc_and_bad_magic() {
        let guid_a = "00112233-4455-6677-8899-aabbccddeeff";
        let guid_b = "ffeeddcc-bbaa-9988-7766-554433221100";
        let doc = serde_json::json!({"Version": 0, "root": {
            "X": {"$type": "Number", "value": 1.0}
        }});
        let file = sniper_encrypt(guid_a, &serde_json::to_vec(&doc).unwrap(), 1).unwrap();
        // Guid lain -> CRC tidak cocok -> None (bukan crash).
        assert!(sniper_decrypt(guid_b, &file).is_none());
        // Guid format salah -> None.
        assert!(sniper_decrypt("bukan-guid", &file).is_none());
        // Magic salah -> None.
        let mut bad = file.clone();
        bad[0] = b'X';
        assert!(sniper_decrypt(guid_a, &bad).is_none());
        // File terlalu pendek -> None.
        assert!(sniper_decrypt(guid_a, b"FSD1").is_none());
        // Payload dirusak 1 byte -> CRC gagal.
        let mut corrupt = file.clone();
        let last = corrupt.len() - 1;
        corrupt[last] ^= 0x01;
        assert!(sniper_decrypt(guid_a, &corrupt).is_none());
    }
}
