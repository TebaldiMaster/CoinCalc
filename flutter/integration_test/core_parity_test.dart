import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';
import '../test/native_core_test.dart' show coreParity;

import 'package:flutter/material.dart';
import '../lib/ui/home_screen.dart';
import '../lib/services/settings_service.dart';

void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();
  testWidgets('Rust core in the packaged Flutter runner', (_) async => coreParity());
  testWidgets('toggle payment mode in the sources dialog', (tester) async {
    tester.view.devicePixelRatio = 1;
    tester.view.physicalSize = const Size(600, 800);
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    final settings = AppSettings()..language = 'pt_BR'..desktopShortcutPrompted = true..autoCheckUpdates = false;
    await tester.pumpWidget(MaterialApp(home: HomeScreen(settings: settings, onThemeChanged: () {})));
    await tester.tap(find.byIcon(Icons.account_balance_wallet_outlined));
    await tester.pump(const Duration(milliseconds: 350));
    final selector = find.byType(SegmentedButton<bool>);
    expect(tester.widget<SegmentedButton<bool>>(selector).selected, {false});
    await tester.tap(find.text('Pagar'));
    await tester.pump();
    expect(tester.widget<SegmentedButton<bool>>(selector).selected, {true});
    await tester.tap(find.text('Câmbio'));
    await tester.pump();
    expect(tester.widget<SegmentedButton<bool>>(selector).selected, {false});
  });
}
