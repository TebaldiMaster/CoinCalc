# CoinCalc privacy policy

Applies to the CoinCalc 0.5.3 apps. Updated on 2026-12-22. [Português](privacy.pt-BR.md)

CoinCalc has no account, ads, or usage tracking. It never needs your card number. Do not type it anywhere in the app.

## What stays on your device

- Preferences, selected currencies, and the last amount typed.
- Card choices in Pay (country, network, issuer, and product) and the costs that you typed.
- The latest quotes and the card tariff catalog, with its earlier copies.
- A log of the current session and, after a crash, a summary of the error. Logs are kept across sessions only if you turn that on. They are then deleted after 7 days, unless you turn the deletion off.

You can remove this data by clearing the app data or deleting its data folder.

## What the app sends

Each service below receives your IP address, as with any internet connection, and most requests include the app name and version.

| Service | When | What it receives |
| --- | --- | --- |
| Quote and chart sources (Yahoo Finance, AwesomeAPI, Frankfurter, Banco Central do Brasil, Bank of Canada, ExchangeRate-API, CoinGecko, Binance, Kraken) | When quotes or charts are updated | Currencies, and dates or period |
| Wise | Only when you select Wise | Currencies and an amount: 1,000, or the amount you typed in the case below |
| GitHub | When looking for app updates or a new tariff catalog | The file requested. Catalog files are split by currency, so GitHub can tell the currency, but not the issuer or the card |
| Formspree | Only when you press Send in a feedback or error form | Your message, your email if you give one, the app version, and the system. Error reports also include the source, the currencies, and the recent log |

## The amount sent to Wise

Wise fees depend on the amount. The amount you type is sent only in **Exchange**, with Wise selected and **With tax** on. **Pay**, charts, and catalog updates never send it.

In **Settings → App behavior → Exchange rates** you can choose to be asked first or to never send it. The app then asks Wise about 1,000 and calculates the fees in proportion.

## Logs in error reports

Error reports include the recent log. The app replaces the path of your user folder, but does not remove anything else from it. The log lists sources, currencies, and error messages. On Windows, an error message can include the address of the failed request, which in rare cases contains the amount sent to Wise. When you open a GitHub issue from the app, emails are also removed.

## Your choices

- Update quotes and tariffs only when you click, or ask every time.
- Turn off the check for app updates.
- Use the app offline, with saved data or values that you type.

Each service has its own privacy policy. For questions, open an issue in the [CoinCalc repository](https://github.com/TebaldiMaster/CoinCalc/issues). Issues are public, so do not include personal data.
