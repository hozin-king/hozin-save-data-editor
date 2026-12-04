#!/bin/bash
# Build libhozincrypto.so untuk arm64-v8a (Android, minSdk 24).
# SATU ABI saja (64-bit only) — keputusan Kas 2 Des 2026 19:20 WIB;
# perluasan armeabi-v7a yang sempat direncanakan untuk v1.50.0
# DIBATALKAN, skrip ini kembali seperti basis HEAD.
# Dipanggil Gradle (task buildRustAndroid) atau manual dari root repo.
# NDK dicari dari ANDROID_NDK_HOME, lalu folder ndk di bawah ANDROID_HOME.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

if [ -n "${ANDROID_NDK_HOME:-}" ]; then
  NDK="$ANDROID_NDK_HOME"
else
  SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/android-sdk}}"
  NDK="$(ls -d "$SDK"/ndk/*/ 2>/dev/null | sort -V | tail -1 || true)"
fi
[ -n "${NDK:-}" ] && [ -d "$NDK" ] || {
  echo "NDK tidak ketemu (set ANDROID_NDK_HOME atau ANDROID_HOME)" >&2
  exit 1
}
TOOLCHAIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
export PATH="$HOME/.cargo/bin:$PATH"
export CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER="$TOOLCHAIN/aarch64-linux-android24-clang"
export CC_aarch64_linux_android="$TOOLCHAIN/aarch64-linux-android24-clang"
export AR_aarch64_linux_android="$TOOLCHAIN/llvm-ar"

cargo build --release --target aarch64-linux-android --manifest-path "$ROOT/rust/Cargo.toml"

mkdir -p "$ROOT/app/src/main/jniLibs/arm64-v8a"
cp "$ROOT/rust/target/aarch64-linux-android/release/libhozincrypto.so" \
   "$ROOT/app/src/main/jniLibs/arm64-v8a/libhozincrypto.so"
# Buang simbol debug — profil rilis Cargo kini sudah strip="symbols"
# (sejak v1.50.0); langkah ini dipertahankan sebagai lapis kedua.
"$TOOLCHAIN/llvm-strip" "$ROOT/app/src/main/jniLibs/arm64-v8a/libhozincrypto.so"
echo "Android .so: $ROOT/app/src/main/jniLibs/arm64-v8a/libhozincrypto.so"
