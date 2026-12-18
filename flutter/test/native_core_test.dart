import 'package:coincalc/services/calculator.dart';
import 'package:coincalc/services/native_core.dart';
import 'package:flutter_test/flutter_test.dart';

void coreParity() {
  expect(MathEvaluator.evaluate('0,1 + 0,2'), 0.3);
  expect(MathEvaluator.evaluate('1/0'), isNull);
  expect(NativeCore.convert('20 + 0.01', 5, 1, 1, 2), '100.05');
  expect(NativeCore.convert('-2,5', 0.003, 1000, 1, 2), '-7.50');
  expect(NativeCore.run(2, ['20', '5', '4', '3.5']), '107.64\n100\n4\n3.64\n0');
  expect(NativeCore.run(7, ['awesome', '30y', 0, 1])?.split('\n').first, 'bcb\t30y');
}

void main() => test('Rust core through the Flutter FFI adapter', coreParity);
