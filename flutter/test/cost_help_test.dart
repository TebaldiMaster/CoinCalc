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
      expect(quote.explanation('pt_BR', (d) => d, 'total').split('\n\n').take(9), [
        'Mastercard · BR · Nubank · Ultravioleta Black',
        'Preço · 1,000.00 USD',
        'Cotação informada · 1 USD = 5.5 BRL',
        'Valor convertido · 5,500.00 BRL',
        'Acréscimo · 3.5% · 192.50 BRL · taxa armazenada',
        'IOF (Imposto sobre Operações Financeiras) · 3.5% sobre o valor convertido com acréscimo · 199.24 BRL · taxa armazenada',
        'Benefício: imposto devolvido depois pelo emissor · 199.24 BRL',
        'Valor líquido após a devolução · 5,692.50 BRL',
        'total',
      ]);
      const info = WiseFeeInfo(fee: 0, feePct: 4.511, send: 1000, received: 168.98, effectiveRate: 0.16897559);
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
