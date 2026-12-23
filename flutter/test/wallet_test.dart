import 'dart:io';

import 'package:coincalc/main.dart';
import 'package:coincalc/services/catalog.dart';
import 'package:coincalc/services/i18n.dart';
import 'package:coincalc/services/settings_service.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

class _Offline extends HttpOverrides {
  @override
  HttpClient createHttpClient(SecurityContext? context) => throw const SocketException('offline');
}

void main() {
  for (final language in ['pt_BR', 'en_US', 'es_ES', 'de_DE', 'fr_FR', 'ja_JP']) {
    testWidgets('the wallet area fits and changes the source: $language', (tester) async {
      HttpOverrides.global = _Offline();
      tester.view.devicePixelRatio = 1;
      tester.view.physicalSize = const Size(1100, 800);
      addTearDown(tester.view.reset);
      SharedPreferences.setMockInitialValues({
        'language': language, 'source': 'wise', 'autoCheckUpdates': false, 'desktopShortcutPrompted': true,
      });
      final settings = AppSettings();
      await tester.runAsync(() async {
        await settings.load();
        await catalog.load();
      });
      await tester.pumpWidget(CoinCalcApp(settings: settings));
      await tester.pump(const Duration(seconds: 1));

      expect(find.text(tr(language, 'with_tax')), findsOneWidget);
      await tester.tap(find.text('Wise'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Frankfurter (BCE)').last);
      await tester.pumpAndSettle();
      expect(settings.source, 'frankfurter');
      expect(find.text(tr(language, 'with_tax')), findsNothing);

      await tester.pumpWidget(const SizedBox());
      await tester.pump(const Duration(seconds: 5));
    });
  }
}
