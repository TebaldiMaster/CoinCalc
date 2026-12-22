import 'package:flutter/material.dart';
import '../services/catalog.dart';
import '../services/i18n.dart';
import '../services/markets.dart';
import '../services/payments.dart';
import '../services/settings_service.dart';

/// Menu for the first scope. The others are where it can inherit from, before the global one.
class PreferenceMenu extends StatelessWidget {
  final AppSettings settings;
  final String name;
  final List<String> scopes;
  final VoidCallback changed;
  const PreferenceMenu(this.settings, this.name, this.scopes, this.changed, {super.key});

  @override
  Widget build(BuildContext context) {
    final s = settings;
    String t(String k) => tr(s.language, k);
    final (inherited, origin) = preference(s.cardPrefs, name, scopes.sublist(1));
    final own = s.cardPrefs[scopes.first]?[name] ?? '';
    final choices = cardPreferences[name]!;
    return DropdownButtonFormField<String>(
      key: ValueKey('${scopes.first}/$name/$own'),
      initialValue: choices.contains(own) ? own : '',
      isExpanded: true,
      decoration: InputDecoration(labelText: t('card_$name')),
      items: [
        DropdownMenuItem(
            value: '',
            child: Text(
                '${t('card_inherit')} (${origin.isEmpty ? 'Global' : origin}) · ${t('card_${name}_$inherited')}',
                softWrap: true)),
        for (final c in choices) DropdownMenuItem(value: c, child: Text(t('card_${name}_$c'), softWrap: true)),
      ],
      onChanged: (v) {
        if (v == null) return;
        setPreference(s.cardPrefs, scopes.first, name, v);
        s.save();
        changed();
      },
    );
  }
}

class PaymentEditor extends StatelessWidget {
  final AppSettings settings;
  final String code;
  final VoidCallback changed;
  const PaymentEditor(this.settings, this.code, this.changed, {super.key});

  @override
  Widget build(BuildContext context) {
    final s = settings;
    final countries = markets[code];
    if (countries == null) return const SizedBox.shrink();
    String t(String k) => tr(s.language, k);
    final p = s.cards.putIfAbsent(code, () => {});
    final locale =
        ['pt_BR', 'en', 'es', 'de', 'fr', 'ja'].indexOf(s.language).clamp(0, 5);
    final card = selectedCard(code, p);
    final brand = card['brand']!;
    final country = card['country']!;
    final bank = card['bank']!;
    final known = networksFor(code, country);
    final products = catalog.products(code, country, brand, bank);
    final id = cardId(code, p);
    final typed = s.cardPrefs[id] ?? const {};
    void save() {
      s.save();
      changed();
    }

    void choose(String key, String value) {
      final next = chooseCard(code, p, key, value);
      p
        ..clear()
        ..addAll(next);
      save();
    }

    Widget select(String key, String label, Map<String, String> labels,
            String current) =>
        DropdownButtonFormField<String>(
          key: ValueKey(
              [code, brand, country, bank, key, current].join('/')),
          initialValue:
              labels.containsKey(current) ? current : labels.keys.first,
          isExpanded: true,
          decoration: InputDecoration(labelText: t(label)),
          items: [
            for (final l in labels.entries)
              DropdownMenuItem(
                  value: l.key, child: Text(l.value, softWrap: true))
          ],
          onChanged: (v) {
            if (v != null) choose(key, v);
          },
        );
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      const SizedBox(height: 8),
      Text('${t("card_brand")} · $brand'),
      Wrap(spacing: 4, children: [
        for (var i = 0; i < brands.length; i++)
          Tooltip(
              message: brands[i],
              child: ChoiceChip(
                showCheckmark: false,
                visualDensity: VisualDensity.compact,
                label: Text(badges[i], semanticsLabel: brands[i]),
                selected: brand == brands[i],
                onSelected: known.isEmpty || known.contains(brands[i])
                    ? (v) {
                        if (v) choose('brand', brands[i]);
                      }
                    : null,
              ))
      ]),
      select(
          'country',
          'issuing_country',
          {
            if (countries.length > 1) '': t('card_unknown'),
            for (final e in countries.entries) e.key: e.value.first[locale]
          },
          country),
      select(
          'bank',
          'card_bank',
          {
            '': t('card_unknown'),
            for (final b in issuersFor(code, country, brand)) b: b,
            'other': t('card_other')
          },
          bank),
      if (products.isNotEmpty)
        select('product', 'card_product', {'': t('card_unknown'), ...products}, card['product']!),
      ExpansionTile(
          key: ValueKey([code, bank == 'other'].join('/')),
          initiallyExpanded: bank == 'other',
          tilePadding: EdgeInsets.zero,
          title: Text(t('card_adjust')),
          children: [
            Text(t('card_tip')),
            for (final key in ['rate', 'spread', 'tax'])
              TextFormField(
                key: ValueKey([
                  s.currencies.first,
                  code,
                  brand,
                  country,
                  bank,
                  card['product'],
                  key
                ].join('/')),
                keyboardType:
                    const TextInputType.numberWithOptions(decimal: true),
                initialValue: key == 'rate' && typed['pair'] != s.currencies.first
                    ? ''
                    : typed[key] ?? '',
                decoration: InputDecoration(
                    labelText: t('card_$key'), hintText: t('card_missing')),
                autovalidateMode: AutovalidateMode.onUserInteraction,
                validator: (v) => (v ?? '').isNotEmpty &&
                        cardNumber(v, rate: key == 'rate') == null
                    ? '—'
                    : null,
                onChanged: (v) {
                  setPreference(s.cardPrefs, id, key, v.trim());
                  if (key == 'rate') setPreference(s.cardPrefs, id, 'pair', s.currencies.first);
                  save();
                },
              )
          ]),
      ExpansionTile(
          key: ValueKey('$code/prefs'),
          tilePadding: EdgeInsets.zero,
          expandedCrossAxisAlignment: CrossAxisAlignment.stretch,
          title: Text(t('card_prefs')),
          children: [
            Text('$code · ${t('card_prefs_all')}', style: Theme.of(context).textTheme.titleSmall),
            for (final name in cardPreferences.keys) PreferenceMenu(s, name, [code], changed),
            if (!const ['', 'other'].contains(bank)) ...[
              const SizedBox(height: 12),
              Text([bank, if (products[card['product']] != null) products[card['product']]].join(' · '),
                  style: Theme.of(context).textTheme.titleSmall),
              for (final name in cardPreferences.keys) PreferenceMenu(s, name, [id, code], changed),
            ],
          ]),
    ]);
  }
}
