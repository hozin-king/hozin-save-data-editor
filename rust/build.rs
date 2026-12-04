//! Build script: encode payload data + payload brain
//! (push108 — remediasi publikasi, model RUNTIME).
//!
//! Build TIDAK membutuhkan kunci/rahasia apa pun:
//! seluruh material sensitif vault hidup terenkripsi
//! di berkas brain yang di-commit
//! (rust/brain/byhozinking.brain, format v4) dan
//! dibuka vault di memori saat aplikasi dipakai
//! (lihat src/brain.rs). build.rs hanya:
//!
//! 1. meng-XOR payload data benign (ec2_items,
//!    simcity_layout, help_texts, credit_text) dengan
//!    keystream src/table_codec.rs ke OUT_DIR/*.enc —
//!    kode krate menanam versi .enc dan mendekodenya
//!    saat runtime. Sumber payload, berurutan: env
//!    SDE_DATA_<NAMA> > rust/data-private/ (lokal,
//!    gitignore) > rust/data/ (yang di-commit).
//! 2. melakukan hal yang sama untuk sc_tables.bin —
//!    kini HANYA untuk perbandingan tes host (payload
//!    runtime-nya sendiri ada di dalam brain; berkas
//!    data/ yang di-commit adalah placeholder).
//! 3. meng-encode CIPHERTEXT brain apa adanya
//!    (brain/byhozinking.brain -> OUT_DIR/brain.enc
//!    dengan TAG_BRAIN) supaya tertanam di krate
//!    sebagai payload runtime. build.rs TIDAK PERNAH
//!    membuka brain — tidak ada kunci di build, titik.

use std::env;
use std::fs;
use std::path::PathBuf;

include!("src/table_codec.rs");

/// Pilih sumber payload: env > data-private > data.
fn resolve_payload(root: &std::path::Path, rel: &str, env_name: &str) -> PathBuf {
    println!("cargo:rerun-if-env-changed={env_name}");
    if let Ok(p) = env::var(env_name) {
        if !p.is_empty() {
            return PathBuf::from(p);
        }
    }
    let name = rel.rsplit('/').next().unwrap();
    let priv_path = root.join("data-private").join(name);
    if priv_path.exists() {
        println!("cargo:rerun-if-changed={}", priv_path.display());
        return priv_path;
    }
    root.join(rel)
}

fn main() {
    let root = PathBuf::from(env::var("CARGO_MANIFEST_DIR").unwrap());
    let out = PathBuf::from(env::var("OUT_DIR").unwrap());

    // ---- payload data: encode ke OUT_DIR/*.enc ----
    // (berkas sumber, nama keluaran, tag keystream, env)
    let jobs: [(&str, &str, u64, &str); 5] = [
        ("data/ec2_items.txt", "ec2_items.enc", TAG_EC2_ITEMS, "SDE_DATA_EC2_ITEMS"),
        (
            "data/simcity_layout_data.txt",
            "simcity_layout_data.enc",
            TAG_SIMCITY_LAYOUT,
            "SDE_DATA_SIMCITY_LAYOUT",
        ),
        ("data/sc_tables.bin", "sc_tables.enc", TAG_SC_TABLES, "SDE_DATA_SC_TABLES"),
        ("data/help_texts.txt", "help_texts.enc", TAG_HELP_TEXTS, "SDE_DATA_HELP_TEXTS"),
        (
            "data/credit_text.txt",
            "credit_text.enc",
            TAG_CREDIT_TEXT,
            "SDE_DATA_CREDIT_TEXT",
        ),
    ];
    for (rel, name, tag, env_name) in jobs {
        let path = resolve_payload(&root, rel, env_name);
        println!("cargo:rerun-if-changed={}", path.display());
        let plain = fs::read(&path)
            .unwrap_or_else(|e| panic!("gagal baca {}: {e}", path.display()));
        let enc = apply_keystream(&plain, tag);
        fs::write(out.join(name), enc)
            .unwrap_or_else(|e| panic!("gagal tulis {name}: {e}"));
    }

    // ---- payload brain: ciphertext apa adanya ----
    let brain_path = root.join("brain/byhozinking.brain");
    println!("cargo:rerun-if-changed={}", brain_path.display());
    let cipher = fs::read(&brain_path)
        .unwrap_or_else(|e| panic!("gagal baca {}: {e}", brain_path.display()));
    let enc = apply_keystream(&cipher, TAG_BRAIN);
    fs::write(out.join("brain.enc", ), enc)
        .unwrap_or_else(|e| panic!("gagal tulis brain.enc: {e}"));

    println!("cargo:rerun-if-changed=build.rs");
}
