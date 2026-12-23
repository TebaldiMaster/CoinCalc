import 'dart:io';

import 'package:coincalc/models/currency.dart';
import 'package:coincalc/services/markets.dart';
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
      // Every currency with cards can be chosen, has a flag, and has a name in the six languages.
      final fiat = {for (final c in searchCurrencies('', category: 'fiat')) c.code};
      expect(fiat, markets.keys.toSet());
      for (final code in fiat) {
        expect(File('assets/flags/$code.png').existsSync(), isTrue, reason: code);
        expect(currencyName(getCurrency(code), 'ja_JP'), isNot(getCurrency(code).nameEn));
      }
      expect([for (final l in ['pt_BR', 'en_US', 'es', 'de', 'fr', 'ja']) currencyName(getCurrency('USD'), l)],
          ['Dólar Americano', 'US Dollar', 'Dólar estadounidense', 'US-Dollar', 'Dollar des États-Unis', '米ドル']);
      expect([for (final c in searchCurrencies('韓国')) c.code], ['KRW']);
      final offline = fiatAfterCrypto(['USD'], []);
      expect(offline != 'USD' && !isCrypto(offline), isTrue);
    });
