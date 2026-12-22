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

WiseTaxMeta getWiseTaxMeta(String base, String target, String lang) {
  final l = lang;
  final pair = {base.toUpperCase(), target.toUpperCase()};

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
  if (pair.contains('INR')) {
    const trNames = {
      'pt_BR': 'Imposto sobre Bens e Serviços / Retido na Fonte (Índia)',
      'en': '',
      'es': 'Impuesto sobre Bienes y Servicios / Retención en Origen (India)',
      'de': 'Waren- und Dienstleistungssteuer / Quellensteuer (Indien)',
      'fr': 'Taxe sur les biens et services / retenue à la source (Inde)',
      'ja': '物品サービス税・源泉徴収税（インド）',
    };
    const summaries = {
      'pt_BR': 'Impostos indianos incidentes sobre conversão de moeda e remessas internacionais, somados à tarifa da Wise.',
      'en': 'Indian taxes applied to currency conversion and cross-border remittances, combined with Wise\'s transfer fee.',
      'es': 'Impuestos de India aplicados al cambio de divisas y remesas internacionales junto con la tarifa de Wise.',
      'de': 'Indische Steuern auf Währungsumrechnung und Auslandsüberweisungen kombiniert mit der Wise-Gebühr.',
      'fr': 'Taxes indiennes appliquées au change et aux transferts internationaux avec les frais Wise.',
      'ja': 'インドの通貨換算および海外送金に課される税金とWise手数料の概算合計です。',
    };
    return WiseTaxMeta(
      acronym: 'GST / TCS',
      shortTag: '${tr(l, 'wise_fees')} + GST / TCS',
      localName: 'Goods and Services Tax / Tax Collected at Source (India)',
      translatedName: trNames[l] ?? '',
      summary: summaries[l] ?? summaries['en']!,
    );
  }
  // Only who buys another currency with liras pays this tax.
  if (base.toUpperCase() == 'TRY') {
    const trNames = {
      'pt_BR': 'Imposto sobre Transações Bancárias e de Câmbio (Turquia)',
      'en': 'Banking and Insurance Transactions Tax (Turkey)',
      'es': 'Impuesto sobre Transacciones Bancarias y Cambiarias (Turquía)',
      'de': 'Bank- und Versicherungstransaktionssteuer (Türkei)',
      'fr': 'Taxe sur les transactions bancaires et de change (Turquie)',
      'ja': '銀行・保険取引税（トルコ）',
    };
    const summaries = {
      'pt_BR': 'Tributo turco sobre compra de moeda estrangeira somado à tarifa da Wise.',
      'en': 'Turkish foreign exchange levy applied to currency purchases, combined with Wise\'s fee estimate.',
      'es': 'Tributo turco sobre operaciones cambiarias combinado con la tarifa de Wise.',
      'de': 'Türkische Devisentransaktionssteuer kombiniert mit der geschätzten Wise-Gebühr.',
      'fr': 'Taxe turque sur les opérations de change combinée aux frais Wise.',
      'ja': 'トルコの外貨購入に課される取引税とWise手数料の概算合計です。',
    };
    return WiseTaxMeta(
      acronym: 'BSMV',
      shortTag: '${tr(l, 'wise_fees')} + BSMV',
      localName: 'Banka ve Sigorta Muameleleri Vergisi (Türkiye)',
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
    String base, String code, double amount, double rate, WiseFeeInfo info, String lang, String date) {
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
  final deduction =
      '-${money(double.parse(fee))} $base / -${money(double.parse(fee) * rate)} $code (-${info.feePct.toStringAsFixed(2)}%)';
  return (
    '${meta.shortTag}: $deduction',
    [
      '# $base → $code',
      '${t('wise_sent')} · ${money(amount)} $base',
      '${t('wise_quote')} · 1 $base = ${shortRate('$rate')} $code',
      date,
      '${meta.shortTag} · $deduction',
      '${t('wise_effective')} · 1 $base = ${shortRate(effective)} $code',
      '${t('wise_received')} · ${money(double.parse(received))} $code',
      sent == amount ? t('wise_exact') : '${t('wise_scaled')} ${money(sent)} $base.',
      t('wise_one_sum'),
      if (meta.shortTag.contains(' + ')) '**${meta.acronym}** · ${meta.localName}',
      meta.translatedName,
      meta.summary,
    ].where((line) => line.isNotEmpty).join('\n\n'),
  );
}
