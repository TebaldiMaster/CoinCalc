import 'package:coincalc/models/currency.dart';
import 'package:flutter_test/flutter_test.dart';

void main() => test('Changing the category never repeats a currency', () {
      expect(firstFreeCrypto(['USD']), 'BTC');
      expect(firstFreeCrypto(['USD', 'BTC']), 'ETH');
      expect(firstFreeCrypto(['BTC', 'ETH', 'SOL']), 'ADA');
      expect(fiatAfterCrypto(['BRL'], []), 'USD');
      for (final others in [
        ['USD'],
        ['USD', 'BRL'],
        ['USD', 'BRL', 'EUR'],
      ]) {
        final picks = {
          for (var i = 0; i < 300; i++) fiatAfterCrypto(others, ['USD', 'BRL', 'EUR', 'JPY', 'CHF', 'BTC']),
        };
        expect(picks, {'BRL', 'EUR', 'JPY', 'CHF'}.difference(others.toSet()));
      }
      final offline = fiatAfterCrypto(['USD'], []);
      expect(offline != 'USD' && !isCrypto(offline), isTrue);
    });
