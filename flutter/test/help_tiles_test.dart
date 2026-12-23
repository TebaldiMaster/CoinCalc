import 'package:coincalc/services/i18n.dart';
import 'package:coincalc/ui/help_tiles.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

void main() => testWidgets('The shortcuts fit in the help of a narrow phone', (t) async {
      await t.pumpWidget(const MaterialApp(
          home: Material(child: Center(child: SizedBox(width: 232, child: SingleChildScrollView(child: ShortcutsTile('en')))))));
      await t.tap(find.text(tr('en', 'shortcuts')));
      await t.pumpAndSettle();
      expect(t.takeException(), isNull);
      expect(find.text('Ctrl+, / Ctrl+S'), findsOneWidget);
    });
