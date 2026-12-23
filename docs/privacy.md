🌐 **English** | [Português (Brasil)](privacy.pt-BR.md) | [Español](privacy.es.md) | [Deutsch](privacy.de.md) | [Français](privacy.fr.md) | [日本語](privacy.ja.md)

# CoinCalc privacy policy

Applies to the CoinCalc 0.5.3 apps. Updated on 2026-12-23.

CoinCalc has no account, ads, or usage tracking. It never needs your card number. Do not type it anywhere in the app.

## What stays on your device

- Preferences, selected currencies, and the last amount typed.
- Card choices in Pay (country, network, issuer, and product) and the costs that you typed.
- The latest quotes and the card tariff catalog, with its earlier copies.
- A log of the current session and, after a crash, a summary of the error. Logs are kept across sessions only if you turn that on. They are then deleted after 7 days, unless you turn the deletion off.

You can remove this data by clearing the app data or deleting its data folder.

## What the app sends

Each service below receives your IP address, as with any internet connection. Most requests include the app name and version.

- **Quote and chart sources** (Yahoo Finance, AwesomeAPI, Frankfurter, Banco Central do Brasil, Bank of Canada, ExchangeRate-API, CoinGecko, Binance, Kraken): when quotes or charts are updated. They receive the currencies, and the dates or period.
- **Wise:** only when you select it. It receives the currencies and an amount: 1,000, or the amount you typed in the case described below.
- **GitHub:** when the app looks for updates or a new tariff catalog. It receives the name of the file requested. The catalog is split by currency, so GitHub can tell the currency, but not the issuer or the card. With **Only currencies in use** as the catalog download, the files requested show which currencies you use.
- **Formspree:** only when you press Send in a feedback or error form. It receives your message, your email if you give one, the app version, and the system. Error reports also include the source, the currencies, and the recent log.

## The amount sent to Wise

Wise fees depend on the amount. The amount you type is sent only in **Exchange**, with Wise selected and **With tax** on. **Pay**, charts, and catalog updates never send it.

In **Settings → App behavior → Exchange rates** you can choose to be asked first or to never send it. The app then asks Wise about 1,000 and calculates the fees in proportion.

## Logs in error reports

The log lists sources, currencies, and error messages. The app hides the path of your user folder and the amount sent to Wise, but removes nothing else. When you open a GitHub issue from the app, emails are also hidden.

## Your choices

- Update quotes and tariffs only when you click, or ask every time.
- Turn off the check for app updates.
- Use the app offline, with saved data or values that you type.

Each service has its own privacy policy. For questions, open an issue in the [CoinCalc repository](https://github.com/TebaldiMaster/CoinCalc/issues). Issues are public, so do not include personal data.
