#!/usr/bin/env bash
set -euo pipefail

android_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
root="$(cd "$android_dir/../.." && pwd)"
toolchain="${1:?NDK path required}/toolchains/llvm/prebuilt/linux-x86_64/bin"
output="${2:?JNI output directory required}"
target_dir="$android_dir/app/build/rust"

while read -r abi triple clang_prefix; do
    clang="$toolchain/${clang_prefix}24-clang"
    linker="CARGO_TARGET_${triple^^}_LINKER"
    env "${linker//-/_}=$clang" CARGO_TARGET_DIR="$target_dir" \
        cargo build --manifest-path "$root/core/Cargo.toml" --release --locked --target "$triple"
    mkdir -p "$output/$abi"
    "$clang" -std=c11 -shared -fPIC -Wall -Wextra -Werror \
        -I"$root/core/include" "$android_dir/app/src/main/c/coincalc_jni.c" \
        "$target_dir/$triple/release/libcoincalc_core.a" -ldl -lm -llog \
        -Wl,--no-undefined -Wl,--exclude-libs,ALL -o "$output/$abi/libcoincalc_jni.so"
done <<'TARGETS'
arm64-v8a aarch64-linux-android aarch64-linux-android
armeabi-v7a armv7-linux-androideabi armv7a-linux-androideabi
x86_64 x86_64-linux-android x86_64-linux-android
x86 i686-linux-android i686-linux-android
TARGETS
