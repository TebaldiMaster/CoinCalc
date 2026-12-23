import 'dart:io';

import 'package:coincalc/models/currency.dart';
import 'package:coincalc/ui/currency_icon.dart';
import 'package:flutter_test/flutter_test.dart';

void main() => test('every currency with an emoji has its image', () {
      expect([
        for (final c in kCurrencies.where(CurrencyIcon.hasImage))
          if (!File('assets/flags/${c.code}.png').existsSync()) c.code
      ], isEmpty);
    });
