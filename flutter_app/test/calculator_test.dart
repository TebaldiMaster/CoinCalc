import 'package:flutter_test/flutter_test.dart';
import 'package:coincalc/services/calculator.dart';

void main() {
  test('MathEvaluator evaluates arithmetic expressions safely', () {
    expect(MathEvaluator.evaluate('150 + 45'), 195.0);
    expect(MathEvaluator.evaluate('200 * 1.15'), closeTo(230.0, 0.001));
    expect(MathEvaluator.evaluate('100,50'), 100.5);
    expect(MathEvaluator.evaluate('10 / 0'), isNull);
  });
}
