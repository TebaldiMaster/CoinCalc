import 'package:coincalc/services/logger.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  test('the log hides the amount sent to Wise', () {
    expect(
      sanitizeLogText('ClientException, uri=https://api.wise.com/v4/comparisons/?sendAmount=12.5&sourceCurrency=BRL'),
      'ClientException, uri=https://api.wise.com/v4/comparisons/?sendAmount=[redacted]&sourceCurrency=BRL',
    );
  });

  test('the privacy policy is packaged in every language', () async {
    for (final suffix in ['', '.pt-BR', '.es', '.de', '.fr', '.ja']) {
      expect(await rootBundle.loadString('assets/privacy$suffix.md'), contains('CoinCalc'));
    }
  });
}
