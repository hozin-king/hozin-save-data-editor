// Codec tabel data tertanam (push74).
//
// Payload di `rust/data/` (ec2_items.txt,
// simcity_layout_data.txt, sc_tables.bin) TIDAK lagi
// tertanam mentah di.so: `build.rs` meng-XOR-nya
// dengan keystream di bawah ini ke OUT_DIR, dan jalur
// vault mendekodenya sekali saat pertama dipakai.
// Tujuannya menaikkan biaya bongkar — `strings` dan
// hex editor tidak lagi menampilkan teks tabel apa
// adanya. Ini BUKAN brankas: siapa pun yang membaca
// kode ini bisa membalik encode-nya; yang berubah
// adalah teks mentah tidak lagi terpampang di.rodata.
//
// Skema: XOR simetris (encode == decode) dengan
// keystream xorshift64* yang state-nya diturunkan per
// payload dari fragmen numerik yang dipecah di fungsi
// `fold_seed` — tidak ada satu pun string kunci utuh
// di kode maupun di biner. Keystream bergantung pada
// posisi (state berevolusi tiap byte), jadi pola teks
// berulang tidak menghasilkan pola cipher berulang.
//
// Berkas ini dipakai DUA kali: sebagai modul krate
// (`mod table_codec;` di lib.rs, sisi decode) dan
// di-`include!` oleh build.rs (sisi encode). Karena
// itu ia hanya boleh memakai std/core polos.

/// Tag payload ec2_items.txt.
pub const TAG_EC2_ITEMS: u64 = 1;
/// Tag payload simcity_layout_data.txt.
pub const TAG_SIMCITY_LAYOUT: u64 = 2;
/// Tag payload sc_tables.bin.
#[allow(dead_code)]
pub const TAG_SC_TABLES: u64 = 3;
/// Tag payload help_texts.txt (push77).
pub const TAG_HELP_TEXTS: u64 = 4;
/// Tag payload pubg_pak_data.bin (push99, penampil PUBG).
#[allow(dead_code)]
pub const TAG_PUBG_PAK: u64 = 5;
/// Tag payload pubg_lua_data.bin (push106, keystream
/// string bytecode Lua PUBG untuk pratinjau terbaca).
#[allow(dead_code)]
pub const TAG_PUBG_LUA: u64 = 6;
/// Tag payload credit_text.txt (push108, teks credit
/// aplikasi — publik, ditampilkan dari vault).
pub const TAG_CREDIT_TEXT: u64 = 7;
/// Tag payload brain (push108 runtime): ciphertext
/// brain v4 yang tertanam di aplikasi dan dibuka
/// vault saat runtime (src/brain.rs).
pub const TAG_BRAIN: u64 = 8;

/// Gabung fragmen numerik + tag payload menjadi state
/// awal keystream (avalanche gaya splitmix64).
fn fold_seed(tag: u64) -> u64 {
    let a: u64 = 0xA076_1D64_78BD_642F;
    let b: u64 = 0xE703_7ED1_A0B4_28DB;
    let c: u64 = 0x8EBC_6AF0_9C88_C6E3;
    let mut s = (a ^ b.rotate_left(23) ^ c.rotate_right(11))
        ^ tag.wrapping_mul(0x9E37_79B9_7F4A_7C15);
    s ^= s >> 33;
    s = s.wrapping_mul(0xFF51_AFD7_ED55_8CCD);
    s ^= s >> 33;
    s = s.wrapping_mul(0xC4CE_B9FE_1A85_EC53);
    s ^= s >> 33;
    if s == 0 {
        // xorshift macet di state 0 — jangan sampai.
        s = 0x9E37_79B9_7F4A_7C15;
    }
    s
}

/// XOR `data` dengan keystream payload `tag`.
/// Simetris: memanggilnya dua kali mengembalikan
/// byte semula persis.
pub fn apply_keystream(data: &[u8], tag: u64) -> Vec<u8> {
    let mut state = fold_seed(tag);
    let mut out = Vec::with_capacity(data.len());
    for &b in data {
        state ^= state >> 12;
        state ^= state << 25;
        state ^= state >> 27;
        let k = (state.wrapping_mul(0x2545_F491_4F6C_DD1D) >> 56) as u8;
        out.push(b ^ k);
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn keystream_symmetric_and_not_identity() {
        let plain = b"182280405\thash_182280405\tSmall_Sewage_Plant_L3\n";
        let enc = apply_keystream(plain, TAG_SIMCITY_LAYOUT);
        assert_ne!(enc, plain.to_vec());
        // Tidak ada potongan nama yang selamat sebagai teks.
        assert!(!enc
            .windows(b"Sewage".len())
            .any(|w| w == b"Sewage"));
        assert_eq!(apply_keystream(&enc, TAG_SIMCITY_LAYOUT), plain.to_vec());
    }

    #[test]
    fn keystream_tags_differ() {
        let plain = b"data yang sama persis";
        assert_ne!(
            apply_keystream(plain, TAG_EC2_ITEMS),
            apply_keystream(plain, TAG_SC_TABLES)
        );
    }
}
