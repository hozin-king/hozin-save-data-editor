#!/bin/bash
# Build libhozincrypto.so untuk HOST (x86_64) — dipakai unit test JVM.
# Dipanggil Gradle (task buildRustHost) atau manual dari root repo.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
export PATH="$HOME/.cargo/bin:$PATH"
cargo build --release --manifest-path "$ROOT/rust/Cargo.toml"
echo "Host .so: $ROOT/rust/target/release/libhozincrypto.so"
