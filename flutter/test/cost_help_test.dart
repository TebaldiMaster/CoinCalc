import 'package:coincalc/services/catalog.dart';
import 'package:coincalc/services/payments.dart';
import 'package:coincalc/services/providers.dart';
import 'package:coincalc/services/taxes.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() => test('The help shows the result of the Rust core', () async {
      TestWidgetsFlutterBinding.ensureInitialized();
      SharedPreferences.setMockInitialValues({});
      await catalog.load();
      // The same text is expected in the tests of the other apps.
      const card = {'bank': 'Nubank', 'product': 'br.nubank.ultravioleta_black'};
      final saved = {
        cardId('BRL', card): {'rate': '5.5', 'pair': 'USD'},
      };
      final quote = cardQuote('USD', 'BRL', '1000', 1, 1, 2, 5.6, 'erapi', '2026-12-22', card, null, saved)!;
      expect(quote.explanation('pt_BR', (d) => d, 'total').split('\n\n').take(10), [
        'Mastercard · BR · Nubank · Ultravioleta Black',
        'Preço · 1,000.00 USD',
        'Cotação informada · 1 USD = 5.5 BRL',
        'COT · Valor convertido pela cotação · 5,500.00 BRL',
        'ACR · Acréscimo · 3.5% sobre o valor convertido (5,500.00 BRL) · 192.50 BRL · taxa armazenada',
        'IOF (Imposto sobre Operações Financeiras) · 3.5% sobre o valor convertido com acréscimo (5,692.50 BRL) · 199.24 BRL · taxa armazenada',
        'Cálculo · COT 5,500.00 + ACR 192.50 + IOF 199.24 = 5,891.74 BRL',
        'Benefício: imposto devolvido depois pelo emissor · 199.24 BRL',
        'Valor líquido após a devolução · 5,692.50 BRL',
        'total',
      ]);
      expect(quote.explanation('pt_BR', (d) => d, ''), contains('Fonte do imposto · IOF · legis.senado.gov.br · vigente desde 2025-05-23 · conferida em 2026-12-21'));
      expect(quote.legend('pt_BR', 'total'), 'COT 5,500.00 + ACR 192.50 + IOF 199.24');
      // An earlier purchase uses the quote and the tax of its date, never the ones of today.
      const gold = {'country': 'BR', 'brand': 'Mastercard', 'bank': 'Nubank', 'product': 'br.nubank.gold'};
      CardQuote past(String day, String? closing) => cardQuote('USD', 'BRL', '100', 1, 1, 2, null, '', '', gold,
          closing == null ? null : {'rates': {'BRL': 5.0}, 'updatedAt': '$closing 13:00:00'}, const {}, 3, 3, day)!;
      expect(past('2026-02-17', '2026-02-13').status, 'total');
      // An archived copy confirms this tariff since 2024-12-10.
      expect([for (final d in ['2024-12-09', '2026-02-13']) past(d, d).explanation('en', (d) => d, '').contains('may have been different on that date')],
          [true, false]);
      expect(past('2022-07-28', '2022-07-28').legend('en', 'subtotal'), 'subtotal');
      expect(past('2022-07-28', '2022-07-28').status, 'subtotal'); // the catalog has no tax before 2022-07-29
      String iof(String day) => past(day, day).explanation('en', (d) => d, '').split('\n').firstWhere((l) => l.startsWith('IOF'));
      expect([for (final d in ['2022-12-30', '2024-06-03', '2025-05-22', '2025-05-23']) iof(d).split(' · ')[1].split('%').first],
          ['6.38', '4.38', '3.38', '3.5']);
      const entry = {'fx_model': 'old', 'replaced_on': '2026-06-10', 'end_detected': true, 'last_seen': '2026-05-20'};
      Rule at(String day) => onDay({'fx_model': 'new', 'confirmed_since': 'c', 'history': [entry]}, day);
      expect([for (final d in ['2026-05-20', '2026-06-09', '2026-06-10', '2026-08-01', '']) (at(d)['fx_model'], at(d)['change_seen'], at(d)['confirmed_since'])],
          [('old', '', null), ('old', '2026-06-10', null), ('new', '2026-06-10', 'c'), ('new', '', 'c'), ('new', null, 'c')]);
      for (final closing in [null, '2026-12-21', '2026-01-05']) {
        expect(past('2026-02-17', closing).notice('en', false, (d) => d), startsWith('No rate for the purchase date.'));
      }
      const info = WiseFeeInfo(fee: 0, feePct: 4.511, send: 1000, received: 168.98, effectiveRate: 0.16897559);
      const php = WiseFeeInfo(fee: 24.7968, feePct: 1.24, send: 2000, received: 31.998, effectiveRate: 0.01599914592);
      final help = wiseCosts('PHP', 'USD', 2000, 0.0162, php, 'pt_BR', '')!.$2;
      for (final text in ['Tarifa da Wise · 22.14 PHP', 'VAT · 12% sobre a tarifa da Wise (22.14 PHP) · 2.66 PHP · taxa armazenada', 'Cálculo · (2,000.00 - 24.80) PHP × 0.0162 ≈ 32.00 USD', 'Fonte do imposto · VAT · wise.com · conferida em 2026-12-22']) {
        expect(help, contains(text));
      }
      final sum = wiseCosts('BRL', 'USD', 250, 0.176958, info, 'pt_BR', '')!.$2;
      expect(sum, allOf(contains('Cálculo · (250.00 - 11.28) BRL × 0.176958 ≈ 42.24 USD'), isNot(contains('Tarifa da Wise'))));
      expect(wiseCosts('BRL', 'USD', 250, 0.176958, info, 'pt_BR', '')!.$1, 'Taxas da Wise + IOF: -11.28 BRL / -2.00 USD (-4.51%)');
      expect([
        for (final (base, target) in [('BRL', 'USD'), ('USD', 'BRL'), ('AED', 'USD'), ('USD', 'AED'), ('MXN', 'USD'), ('USD', 'MXN'), ('INR', 'USD'), ('USD', 'INR'), ('MXN', 'BRL'), ('PHP', 'USD'), ('USD', 'PHP'), ('TRY', 'USD'), ('USD', 'EUR')])
          getWiseTaxMeta(base, target, 'en').shortTag.replaceFirst('Wise fees', '')
      ], [' + IOF', ' + IOF', ' + VAT', '', ' + IVA', '', ' + GST', '', ' + IVA', ' + VAT', '', '', '']);
      // Wise publishes 22.14 + 2.66 of VAT for 2,000 PHP; its quote has only 22.14.
      final (fee, received) = addFeeTax('PHP', 22.14, 1977.86, 1);
      expect([fee.toStringAsFixed(2), received.toStringAsFixed(2)], ['24.80', '1975.20']);
      expect(addFeeTax('BRL', 45.11, 168.86, 0.17), (45.11, 168.86));
      expect([shortRate('0.9339684318670028953021387877'), shortRate('5.50'), shortRate('15000'), shortRate('0.0000012')],
          ['0.93396843', '5.5', '15000', '0.0000012']);
    });
