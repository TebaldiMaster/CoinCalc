import 'package:flutter_test/flutter_test.dart';
import 'package:coincalc/services/payments.dart';
import 'package:coincalc/services/markets.dart';

import 'package:coincalc/services/providers.dart' show compareSemVer;

void main() {
  test('Release revisions stay within their parent version', () {
    expect(compareSemVer('v0.5.2.1-r2', '0.5.2.1'), greaterThan(0));
    expect(compareSemVer('v0.5.2.1-r2', '0.5.2.2'), lessThan(0));
  });
  test('Country and issuer applicability', () {
    expect(markets.length, 38);
    expect(markets.values.fold<int>(0, (a, v) => a + v.length), 62);
    expect(issuersFor('BRL', 'BR', 'Visa'), isNot(contains('Nubank')));
    expect(cardQuote('BTC', 'BRL', 5, {}), isNull);
    expect(cardQuote('USD', 'EUR', 1, {'country': 'PT'})!.partial, isTrue);
  });
  test('Manual conversion, separate costs, inverse and included fees', () {
    final p = {'bank': 'Nubank', 'product': 'nu', 'rate': '5', 'pair': 'USD'};
    final f = cardQuote('USD', 'BRL', 5.71, p)!.factor;
    expect(20 * f, closeTo(107.64, .00001));
    expect(107.64 / f, closeTo(20, .00001));
    expect(
        20 *
            cardQuote('USD', 'BRL', 5.71, {...p, 'rate': '5,2', 'spread': '0'})!
                .factor,
        closeTo(107.64, .00001));
    expect(cardQuote('EUR', 'BRL', 6, p)!.rate, 6);
  });
}
