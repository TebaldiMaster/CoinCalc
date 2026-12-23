import 'dart:convert';
import 'dart:io';

import 'package:coincalc/main.dart';
import 'package:coincalc/models/currency.dart';
import 'package:coincalc/services/catalog.dart';
import 'package:coincalc/services/settings_service.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

class _Offline extends HttpOverrides {
  @override
  HttpClient createHttpClient(SecurityContext? context) => throw const SocketException('offline');
}

void main() {
  test('Small crypto amounts use the smallest unit', () {
    for (final (code, unit, amount, decimals, want) in [
      ('BTC', 'BTC', 0.00211, 2, 'sat'),
      ('BTC', 'BTC', 0.00211, 3, 'BTC'),
      ('BTC', null, 0.01, 2, 'BTC'),
      ('BTC', 'mBTC', 0.00211, 2, 'mBTC'),
      ('BTC', 'mBTC', 0.000001, 2, 'sat'),
      ('BTC', 'sat', 1e-12, 2, 'sat'),
      ('BTC', 'BTC', 0.0, 2, 'BTC'),
      ('ETH', 'sat', 0.0001, 2, 'Gwei'),
      ('XRP', null, 0.0001, 2, null),
    ]) {
      expect(fittingUnit(code, unit, amount, decimals), want, reason: '$code $unit $amount $decimals');
    }
    expect(fittingUnit('BTC', 'BTC', 0.00211, 2, auto: false), 'BTC');
    expect(rateText(0.0000211, 'BTC', 2), '2110.00 sat');
    expect(rateText(0.0000211, 'BTC', 2, auto: false), '0.00 BTC');
    expect(rateText(0.18, 'USD', 2), '0.18 USD');
  });

  testWidgets('The unit changes while a small amount is shown and then goes back', (tester) async {
    HttpOverrides.global = _Offline();
    tester.view.devicePixelRatio = 1;
    tester.view.physicalSize = const Size(1100, 800);
    addTearDown(tester.view.reset);
    SharedPreferences.setMockInitialValues({
      'language': 'en_US', 'source': 'erapi', 'autoCheckUpdates': false, 'desktopShortcutPrompted': true,
      'currencies': ['USD', 'BTC'],
      'cache_erapi': jsonEncode({'base': 'USD', 'rates': {'USD': 1.0, 'BTC': 1 / 47210}, 'updatedAt': ''}),
    });
    final settings = AppSettings();
    await tester.runAsync(() async {
      await settings.load();
      await catalog.load();
    });
    await tester.pumpWidget(CoinCalcApp(settings: settings));
    await tester.pump(const Duration(seconds: 1));

    String amount(int i) => tester.widget<TextField>(find.byType(TextField).at(i)).controller!.text;
    Future<void> type(int i, String text) async {
      await tester.enterText(find.byType(TextField).at(i), text);
      await tester.pump(const Duration(seconds: 1));
    }

    expect((amount(1), settings.columnScales['1']), ('211819.53', 'sat'));
    expect(find.text('1 USD = 2118.20 sat'), findsOneWidget);
    // Manual gives the chosen unit back and does not change it again.
    settings.cryptoUnit = 'manual';
    await type(0, '100.0');
    expect((amount(1), settings.columnScales['1'], settings.chosenUnits.isEmpty), ('0.00', 'BTC', true));
    expect(find.text('1 USD = 0.00 BTC'), findsOneWidget);
    settings.cryptoUnit = 'auto';
    await type(0, '1000000');
    expect((amount(1), settings.columnScales['1']), ('21.18', 'BTC'));
    await type(0, '100');
    await tester.tap(find.text('mBTC'));
    await tester.pump();
    expect(amount(1), '2.12');
    await type(0, '0.01');
    expect((amount(1), settings.columnScales['1']), ('21.18', 'sat'));
    // Typing in satoshis keeps satoshis.
    await type(1, '5000');
    expect((amount(0), settings.columnScales['1']), ('2.36', 'sat'));
    // The first amount stays, so it goes back to the chosen unit.
    await type(0, '100');
    await tester.tap(find.byIcon(Icons.swap_horiz));
    await tester.pump(const Duration(seconds: 1));
    expect((amount(0), settings.columnScales['0'], amount(1)), ('100', 'mBTC', '4721.00'));

    await tester.pumpWidget(const SizedBox());
    await tester.pump(const Duration(seconds: 5));
  });
}
