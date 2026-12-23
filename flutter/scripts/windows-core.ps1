$ErrorActionPreference = 'Stop'
cargo build --manifest-path ../core/Cargo.toml --release --locked
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$cmake = 'windows/CMakeLists.txt'
if (-not (Select-String -Path $cmake -Pattern 'coincalc_core.dll' -SimpleMatch -Quiet)) {
    Add-Content -Path $cmake -Value '
# Install the Rust core beside the Flutter runner.
install(FILES "${CMAKE_CURRENT_SOURCE_DIR}/../../core/target/release/coincalc_core.dll"
        DESTINATION "${CMAKE_INSTALL_PREFIX}" COMPONENT Runtime)
# A new Windows does not have the Visual C++ libraries, so they go beside the app.
set(CMAKE_INSTALL_SYSTEM_RUNTIME_DESTINATION "${CMAKE_INSTALL_PREFIX}")
set(CMAKE_INSTALL_SYSTEM_RUNTIME_COMPONENT Runtime)
include(InstallRequiredSystemLibraries)
'
}
