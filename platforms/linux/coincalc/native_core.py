"""ctypes adapter for CoinCalc's versioned Rust core."""

import ctypes
from functools import lru_cache
from pathlib import Path

from .paths import LAUNCHER_DIR, ROOT_DIR


@lru_cache(maxsize=1)
def _library():
    filename = "libcoincalc_core.so"
    for path in (LAUNCHER_DIR / filename, ROOT_DIR / "core" / "target" / "release" / filename):
        if path.is_file():
            lib = ctypes.CDLL(str(path))
            break
    else:
        raise RuntimeError("CoinCalc core is missing. Build core/Cargo.toml in release mode.")
    lib.cc_abi_version.restype = ctypes.c_uint32
    if lib.cc_abi_version() >> 16 != 1 or lib.cc_abi_version() & 0xffff < 2:
        raise RuntimeError("CoinCalc requires core ABI 1.2 or later in major version 1.")
    lib.cc_v1_run.argtypes = (
        ctypes.c_uint32, ctypes.c_char_p, ctypes.c_size_t, ctypes.c_void_p, ctypes.c_size_t,
    )
    lib.cc_v1_run.restype = ctypes.c_int32
    return lib


def run(operation: int, *fields: object) -> str | None:
    if any("\n" in str(field) for field in fields):
        return None
    request = "\n".join(map(str, fields)).encode("utf-8")
    invoke = _library().cc_v1_run
    length = invoke(operation, request, len(request), None, 0)
    if length < 0:
        return None
    output = ctypes.create_string_buffer(length + 1)
    if invoke(operation, request, len(request), output, len(output)) != length:
        raise RuntimeError("CoinCalc core returned an inconsistent output length.")
    return output.raw[:length].decode("utf-8")
