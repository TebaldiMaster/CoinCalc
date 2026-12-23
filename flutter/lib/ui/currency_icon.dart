import 'package:flutter/material.dart';

import '../models/currency.dart';

/// The flag or the coin of a currency. Windows has no drawings for the flag emojis, so they are images.
class CurrencyIcon extends StatelessWidget {
  final CurrencyInfo currency;
  final double size;
  const CurrencyIcon(this.currency, {super.key, this.size = 22});

  /// The other symbols, such as the one of Bitcoin, are plain text in the color of the theme.
  static bool hasImage(CurrencyInfo currency) => currency.flag.runes.first >= 0x1F000;

  @override
  Widget build(BuildContext context) => ExcludeSemantics(
        child: SizedBox.square(
          dimension: size,
          child: hasImage(currency)
              ? Image.asset('assets/flags/${currency.code}.png', filterQuality: FilterQuality.medium)
              : FittedBox(child: Text(currency.flag)),
        ),
      );
}
