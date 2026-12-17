import 'package:coincalc/services/settings_service.dart';
import 'package:coincalc/ui/payment_editor.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  for (var locale in ['pt_BR', 'en', 'es', 'de', 'fr', 'ja']) {
    testWidgets('payment choices at 320px in $locale', (tester) async {
      SharedPreferences.setMockInitialValues({});
      tester.view.physicalSize = const Size(320, 720);
      tester.view.devicePixelRatio = 1;
      addTearDown(tester.view.resetPhysicalSize);
      addTearDown(tester.view.resetDevicePixelRatio);
      final settings = AppSettings()..language = locale;
      await tester.pumpWidget(MaterialApp(
          home: Scaffold(
              body: SingleChildScrollView(
                  child: Padding(
                      padding: const EdgeInsets.all(16),
                      child: StatefulBuilder(
                          builder: (context, change) => PaymentEditor(
                              settings, 'BRL', () => change(() {}))))))));
      expect(find.byType(ChoiceChip), findsNWidgets(7));
      await tester.tap(find.text("VISA"));
      await tester.pumpAndSettle();
      expect(settings.cards['BRL']!['brand'], 'Visa');
      expect(find.textContaining("Visa"), findsOneWidget);
      expect(tester.takeException(), isNull);
    });
  }
}
