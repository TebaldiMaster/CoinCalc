import 'catalog.dart';
import 'i18n.dart';
import 'native_core.dart';
import 'payments.dart';
import 'providers.dart';

class WiseTaxMeta {
  final String acronym;
  final String shortTag;
  final String localName;
  final String translatedName;
  final String summary;

  const WiseTaxMeta({
    required this.acronym,
    required this.shortTag,
    required this.localName,
    required this.translatedName,
    required this.summary,
  });
}

/// Only taxes that Wise itself says it charges from who sends the currency. Sources in the notes of stage 05.21.
const _sourceTaxes = {
  'AED': (
    'VAT',
    'Value Added Tax (United Arab Emirates)',
    {
      'pt_BR': 'Imposto sobre Valor Agregado (Emirados Árabes Unidos)',
      'en': '',
      'es': 'Impuesto sobre el Valor Añadido (Emiratos Árabes Unidos)',
      'de': 'Mehrwertsteuer (Vereinigte Arabische Emirate)',
      'fr': 'Taxe sur la valeur ajoutée (Émirats arabes unis)',
      'ja': '付加価値税（アラブ首長国連邦）',
    },
    {
      'pt_BR': 'A Wise cobra VAT sobre a própria tarifa de quem mora nos Emirados e envia dirhams.',
      'en': 'Wise charges VAT on its own fee to UAE residents who send dirhams.',
      'es': 'Wise cobra VAT sobre su propia tarifa a los residentes de los Emiratos que envían dírhams.',
      'de': 'Wise berechnet Einwohnern der Emirate, die Dirham senden, VAT auf die eigene Gebühr.',
      'fr': 'Wise applique la VAT sur ses propres frais aux résidents des Émirats qui envoient des dirhams.',
      'ja': 'UAE居住者がディルハムを送金する場合、WiseはWise自身の手数料にVATを課します。',
    },
  ),
  'INR': (
    'GST',
    'Goods and Services Tax (India)',
    {
      'pt_BR': 'Imposto sobre Bens e Serviços (Índia)',
      'en': '',
      'es': 'Impuesto sobre Bienes y Servicios (India)',
      'de': 'Waren- und Dienstleistungssteuer (Indien)',
      'fr': 'Taxe sur les biens et services (Inde)',
      'ja': '物品サービス税（インド）',
    },
    {
      'pt_BR': 'O GST é cobrado sobre a tarifa da Wise. Conforme o valor e a finalidade, a Índia também pode reter o TCS, um adiantamento de imposto de renda que não é tarifa da Wise.',
      'en': 'GST is charged on Wise\'s fee. Depending on the amount and purpose, India may also collect TCS, an advance income tax that is not a Wise fee.',
      'es': 'El GST se cobra sobre la tarifa de Wise. Según el importe y la finalidad, India también puede retener el TCS, un anticipo del impuesto sobre la renta que no es una tarifa de Wise.',
      'de': 'GST wird auf die Wise-Gebühr erhoben. Je nach Betrag und Zweck kann Indien auch TCS einbehalten, eine Vorauszahlung auf die Einkommensteuer, die keine Wise-Gebühr ist.',
      'fr': 'La GST s\'applique aux frais de Wise. Selon le montant et le motif, l\'Inde peut aussi prélever la TCS, un acompte d\'impôt sur le revenu qui ne fait pas partie des frais de Wise.',
      'ja': 'GSTはWiseの手数料に課されます。金額と目的によっては、インドがTCSも徴収することがあります。TCSは所得税の前払いで、Wiseの手数料ではありません。',
    },
  ),
  'MXN': (
    'IVA',
    'Impuesto al Valor Agregado (México)',
    {
      'pt_BR': 'Imposto sobre Valor Agregado (México)',
      'en': 'Value Added Tax (Mexico)',
      'es': '',
      'de': 'Mehrwertsteuer (Mexiko)',
      'fr': 'Taxe sur la valeur ajoutée (Mexique)',
      'ja': '付加価値税（メキシコ）',
    },
    {
      'pt_BR': 'O IVA é cobrado sobre a tarifa da Wise de quem envia pesos mexicanos.',
      'en': 'IVA is charged on Wise\'s fee when you send Mexican pesos.',
      'es': 'El IVA se cobra sobre la tarifa de Wise al enviar pesos mexicanos.',
      'de': 'Die IVA wird auf die Wise-Gebühr erhoben, wenn Sie mexikanische Pesos senden.',
      'fr': 'L\'IVA s\'applique aux frais de Wise lorsque vous envoyez des pesos mexicains.',
      'ja': 'メキシコペソを送金する場合、IVAはWiseの手数料に課されます。',
    },
  ),
  'PHP': (
    'VAT',
    'Value Added Tax (Philippines)',
    {
      'pt_BR': 'Imposto sobre Valor Agregado (Filipinas)',
      'en': '',
      'es': 'Impuesto sobre el Valor Añadido (Filipinas)',
      'de': 'Mehrwertsteuer (Philippinen)',
      'fr': 'Taxe sur la valeur ajoutée (Philippines)',
      'ja': '付加価値税（フィリピン）',
    },
    {
      'pt_BR': 'A Wise cobra VAT sobre a própria tarifa de quem envia pesos filipinos.',
      'en': 'Wise charges VAT on its own fee when you send Philippine pesos.',
      'es': 'Wise cobra VAT sobre su propia tarifa al enviar pesos filipinos.',
      'de': 'Wise berechnet VAT auf die eigene Gebühr, wenn Sie philippinische Pesos senden.',
      'fr': 'Wise applique la VAT sur ses propres frais lorsque vous envoyez des pesos philippins.',
      'ja': 'フィリピンペソを送金する場合、WiseはWise自身の手数料にVATを課します。',
    },
  ),
};

/// Add the tax that the quote of Wise leaves out. The Brazilian one is already in the quote.
(double, double) addFeeTax(String base, double fee, double received, double rate) {
  final tax = fee * (double.tryParse(catalog.wiseFeeTax(base)) ?? 0) / 100;
  return (fee + tax, (received - tax * rate).clamp(0.0, double.infinity));
}

WiseTaxMeta getWiseTaxMeta(String base, String target, String lang) {
  final l = lang;
  final pair = {base.toUpperCase(), target.toUpperCase()};

  final source = _sourceTaxes[base.toUpperCase()];
  if (source != null && catalog.wiseFeeTax(base).isNotEmpty) {
    return WiseTaxMeta(
      acronym: source.$1,
      shortTag: '${tr(l, 'wise_fees')} + ${source.$1}',
      localName: source.$2,
      translatedName: source.$3[l] ?? '',
      summary: source.$4[l] ?? source.$4['en']!,
    );
  }
  if (pair.contains('BRL')) {
    const trNames = {
      'pt_BR': '',
      'en': 'Tax on Financial Operations (Brazil)',
      'es': 'Impuesto sobre Operaciones Financieras (Brasil)',
      'de': 'Steuer auf Finanztransaktionen (Brasilien)',
      'fr': 'Taxe sur les opérations financières (Brésil)',
      'ja': '金融取引税（ブラジル）',
    };
    const summaries = {
      'pt_BR': 'Tributo federal brasileiro cobrado sobre operações de câmbio e remessas internacionais. O valor exibido combina a tarifa da Wise com a alíquota de IOF estimada para o par.',
      'en': 'Brazilian federal tax levied on foreign exchange operations and international transfers. The displayed deduction combines Wise\'s transfer fee with the estimated IOF tax.',
      'es': 'Tributo federal brasileño aplicado a operaciones de cambio y envíos internacionales. La deducción combina la tarifa de Wise con el IOF estimado.',
      'de': 'Brasilianische Bundessteuer auf Devisengeschäfte und Auslandsüberweisungen. Der angezeigte Abzug kombiniert die Wise-Gebühr mit der geschätzten IOF-Steuer.',
      'fr': 'Taxe fédérale brésilienne appliquée aux opérations de change et transferts internationaux. La déduction combine les frais Wise et l\'IOF estimé.',
      'ja': '外国為替取引および国際送金に課されるブラジルの連邦税です。表示額にはWiseの手数料と概算IOFが含まれます。',
    };
    return WiseTaxMeta(
      acronym: 'IOF',
      shortTag: '${tr(l, 'wise_fees')} + IOF',
      localName: 'Imposto sobre Operações Financeiras (Brasil)',
      translatedName: trNames[l] ?? '',
      summary: summaries[l] ?? summaries['en']!,
    );
  }

  const generic = {
    'pt_BR': ('Taxa Wise', 'Tarifa de câmbio e envio (Wise)', 'Inclui a tarifa de serviço da Wise e eventuais encargos/impostos locais cobrados na conversão deste par.'),
    'en': ('Wise Fee', 'Wise transfer & FX fee', 'Includes Wise\'s service fee and any applicable local transfer taxes included in the quote.'),
    'es': ('Tarifa Wise', 'Comisión e impuestos locales (Wise)', 'Incluye la tarifa de servicio de Wise y los posibles impuestos locales aplicados a este par.'),
    'de': ('Wise-Gebühr', 'Wise-Überweisungs- und Wechselgebühr', 'Enthält die Wise-Servicegebühr sowie etwaige lokale Transaktionssteuern für dieses Paar.'),
    'fr': ('Frais Wise', 'Frais et taxes de change (Wise)', 'Inclut les frais de service Wise ainsi que les éventuelles taxes locales applicables.'),
    'ja': ('Wise手数料', 'Wise送金・両替手数料', 'この通貨ペアの見積もりに含まれるWiseのサービス手数料および現地税額の概算です。'),
  };
  final g = generic[l] ?? generic['en']!;
  return WiseTaxMeta(
    acronym: g.$1,
    shortTag: tr(l, 'wise_fees'),
    localName: g.$2,
    translatedName: '',
    summary: g.$3,
  );
}

/// What Wise deducts in this direction: one line, and the explanation in Markdown.
(String, String)? wiseCosts(
    String base, String code, double amount, double rate, WiseFeeInfo info, String lang, String date,
    [String Function(String)? dateText]) {
  String t(String k) => tr(lang, k);
  String money(double value) => groupThousands(value.toStringAsFixed(2));
  final sent = info.send; // the quote was for this amount
  final reported = sent == amount && info.fee > 0 ? info.fee : sent * info.feePct / 100;
  final result = NativeCore.run(3, [
    for (final value in [amount, sent, rate, reported, sent * info.effectiveRate]) value.toStringAsFixed(12),
  ]);
  if (result == null) return null;
  final [received, fee, effective, ...] = result.split('\n');
  final meta = getWiseTaxMeta(base, code, lang);
  final tax = catalog.wiseTax(base);
  // CoinCalc added this tax to the fee, so only here the two parts are known.
  final percent = tax['rate_pct'] as String? ?? '';
  final own = double.parse(fee) / (1 + (double.tryParse(percent) ?? 0) / 100);
  final deduction =
      '-${money(double.parse(fee))} $base / -${money(double.parse(fee) * rate)} $code (-${info.feePct.toStringAsFixed(2)}%)';
  return (
    '${meta.shortTag}: $deduction',
    [
      '# $base → $code',
      '${t('wise_sent')} · ${money(amount)} $base',
      '${t('wise_quote')} · 1 $base = ${shortRate('$rate')} $code',
      date,
      if (tax.isNotEmpty) ...[
        '${t('wise_fee')} · ${money(own)} $base',
        '${tax['tax_code']} · ${shortRate(percent)}% ${t('cost_on_fee')} (${money(own)} $base) · ${money(double.parse(fee) - own)} $base · ${t('cost_catalog')}',
      ],
      '${meta.shortTag} · $deduction',
      '${t('wise_effective')} · 1 $base = ${shortRate(effective)} $code',
      '${t('cost_calculation')} · (${money(amount)} - ${money(double.parse(fee))}) $base × ${shortRate('$rate')} ≈ ${money(double.parse(received))} $code',
      '${t('wise_received')} · ${money(double.parse(received))} $code',
      sent == amount ? t('wise_exact') : '${t('wise_scaled')} ${money(sent)} $base.',
      tax.isEmpty ? t('wise_one_sum') : '${t('wise_tax_added')} ${shortRate(percent)}%',
      if (tax.isNotEmpty) taxSource(lang, tax['tax_code'], catalog.taxOrigin(tax), dateText ?? (d) => d),
      if (meta.shortTag.contains(' + ')) '**${meta.acronym}** · ${meta.localName}',
      meta.translatedName,
      meta.summary,
    ].where((line) => line.isNotEmpty).join('\n\n'),
  );
}
