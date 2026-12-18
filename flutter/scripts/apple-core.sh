#!/usr/bin/env bash
set -euo pipefail

flutter_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$flutter_dir"
rust_lib="../core/target"
build_core() {
    rustup target add "$1"
    cargo build --manifest-path ../core/Cargo.toml --release --locked --target "$1"
}

case "${1:?expected macos or ios}" in
    macos)
        build_core aarch64-apple-darwin
        build_core x86_64-apple-darwin
        lipo -create \
            "$rust_lib/aarch64-apple-darwin/release/libcoincalc_core.dylib" \
            "$rust_lib/x86_64-apple-darwin/release/libcoincalc_core.dylib" \
            -output "$rust_lib/libcoincalc_core.dylib"
        ruby -rxcodeproj - <<'RUBY'
project = Xcodeproj::Project.open('macos/Runner.xcodeproj')
runner = project.targets.find { |target| target.name == 'Runner' } or abort 'Missing Runner'
name = 'Embed CoinCalc core'
unless runner.copy_files_build_phases.any? { |phase| phase.name == name }
  lib = project.main_group.new_file('../../core/target/libcoincalc_core.dylib')
  phase = runner.new_copy_files_build_phase(name)
  phase.symbol_dst_subfolder_spec = :frameworks
  phase.add_file_reference(lib).settings = { 'ATTRIBUTES' => ['CodeSignOnCopy'] }
  project.save
end
RUBY
        ;;
    ios)
        build_core aarch64-apple-ios
        build_core aarch64-apple-ios-sim
        build_core x86_64-apple-ios
        lipo -create \
            "$rust_lib/aarch64-apple-ios-sim/release/libcoincalc_core.a" \
            "$rust_lib/x86_64-apple-ios/release/libcoincalc_core.a" \
            -output "$rust_lib/libcoincalc_core-simulator.a"
        for configuration in Debug Release; do
            config="ios/Flutter/$configuration.xcconfig"
            if ! grep -q 'CoinCalcCore.xcconfig' "$config"; then
                printf '\n#include "CoinCalcCore.xcconfig"\n' >> "$config"
            fi
        done
        cat > ios/Flutter/CoinCalcCore.xcconfig <<'CONFIG'
COINCALC_CORE_LIBRARY[sdk=iphoneos*] = $(SRCROOT)/../../core/target/aarch64-apple-ios/release/libcoincalc_core.a
COINCALC_CORE_LIBRARY[sdk=iphonesimulator*] = $(SRCROOT)/../../core/target/libcoincalc_core-simulator.a
OTHER_LDFLAGS = $(inherited) -force_load "$(COINCALC_CORE_LIBRARY)" -Wl,-export_dynamic -Wl,-u,_cc_v1_run -Wl,-u,_cc_abi_version -Wl,-exported_symbol,_cc_v1_run -Wl,-exported_symbol,_cc_abi_version
CONFIG
        ;;
    *)
        exit 2
        ;;
esac
