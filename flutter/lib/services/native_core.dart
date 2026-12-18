import 'dart:ffi';
import 'dart:io';
import 'package:ffi/ffi.dart';

typedef _RunNative = Int32 Function(
    Uint32, Pointer<Uint8>, Size, Pointer<Uint8>, Size);
typedef _RunDart = int Function(int, Pointer<Uint8>, int, Pointer<Uint8>, int);

class NativeCore {
  static final _RunDart _invoke = _load();

  static _RunDart _load() {
    final override = Platform.environment['COINCALC_CORE_LIBRARY'];
    final executable = File(Platform.resolvedExecutable).parent.path;
    final DynamicLibrary library;
    if (override != null && override.isNotEmpty) {
      library = DynamicLibrary.open(override);
    } else if (Platform.isIOS) {
      library = DynamicLibrary.process();
    } else if (Platform.isMacOS) {
      library = DynamicLibrary.open(
          '$executable/../Frameworks/libcoincalc_core.dylib');
    } else if (Platform.isWindows) {
      library = DynamicLibrary.open('$executable\\coincalc_core.dll');
    } else {
      library = DynamicLibrary.open('libcoincalc_core.so');
    }
    final version =
        library.lookupFunction<Uint32 Function(), int Function()>('cc_abi_version')();
    if ((version >> 16) != 1 || (version & 0xffff) < 1) {
      throw StateError('CoinCalc requires native core ABI 1.1.');
    }
    return library.lookupFunction<_RunNative, _RunDart>('cc_v1_run');
  }

  static String? run(int op, List<Object> fields) {
    final strings = fields.map((field) => field.toString()).toList();
    if (strings.any((field) => field.contains('\n'))) return null;
    final input = strings.join('\n').toNativeUtf8(allocator: calloc);
    try {
      final length = _invoke(op, input.cast(), input.length, nullptr, 0);
      if (length < 0) return null;
      final output = calloc<Uint8>(length + 1);
      try {
        if (_invoke(op, input.cast(), input.length, output, length + 1) != length) {
          throw StateError('CoinCalc core returned an inconsistent length.');
        }
        return output.cast<Utf8>().toDartString(length: length);
      } finally {
        calloc.free(output);
      }
    } finally {
      calloc.free(input);
    }
  }

  static String? convert(
      String raw, double rate, double sourceScale, double targetScale, int decimals) {
    return run(11, [raw, rate, sourceScale, targetScale, decimals]);
  }
}
