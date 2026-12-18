import 'dart:io';

import 'package:coincalc/services/calculator.dart';
import 'package:coincalc/services/native_core.dart';
import 'package:flutter/widgets.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  final report = File('${Directory.systemTemp.path}/coincalc-core-parity.txt');
  try {
    if (MathEvaluator.evaluate('0,1 + 0,2') != 0.3 ||
        MathEvaluator.evaluate('1/0') != null ||
        NativeCore.convert('20 + 0.01', 5, 1, 1, 2) != '100.05' ||
        NativeCore.convert('-2,5', 0.003, 1000, 1, 2) != '-7.50' ||
        NativeCore.run(2, ['20', '5', '4', '3.5']) != '107.64\n100\n4\n3.64\n0' ||
        NativeCore.run(7, ['awesome', '30y', 0, 1])?.split('\n').first != 'bcb\t30y') {
      throw StateError('The bundled Rust core returned an unexpected result.');
    }
    report.writeAsStringSync('COINCALC_PARITY_OK');
  } catch (error, stack) {
    report.writeAsStringSync('$error\n$stack');
  }
  runApp(const SizedBox.shrink());
}
