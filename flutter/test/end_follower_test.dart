import 'package:coincalc/ui/end_follower.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  final scroll = ScrollController();
  final follower = EndFollower(scroll);

  Future<void> page(WidgetTester tester, double height) => tester.pumpWidget(MaterialApp(
        home: NotificationListener<Notification>(
          onNotification: follower.onNotification,
          child: SingleChildScrollView(controller: scroll, child: SizedBox(height: height, width: 100)),
        ),
      ));

  testWidgets('follows the end when the chart appears and when its data arrives', (tester) async {
    await page(tester, 900);
    follower.start();
    await page(tester, 1000);
    await tester.pumpAndSettle();
    expect(scroll.offset, 400);
    await page(tester, 1300);
    await tester.pumpAndSettle();
    expect(scroll.offset, 700);
    await tester.pump(const Duration(seconds: 15));
    await page(tester, 1500);
    await tester.pumpAndSettle();
    expect(scroll.offset, 700);
  });

  testWidgets('leaves the page alone after the user drags it', (tester) async {
    await page(tester, 1000);
    follower.start();
    await tester.pumpAndSettle();
    await tester.drag(find.byType(SingleChildScrollView), const Offset(0, 200));
    await tester.pumpAndSettle();
    final chosen = scroll.offset;
    expect(chosen, lessThan(400));
    await page(tester, 1300);
    await tester.pumpAndSettle();
    expect(scroll.offset, chosen);
  });
}
