import 'dart:convert';
import 'dart:io' show Platform;
import 'package:shared_preferences/shared_preferences.dart';
import '../models/currency.dart';
import 'calculator.dart';

/// Off on phones and macOS until the app is in the official stores. A preference saved before that has no effect.
final bool autoUpdateAvailable = Platform.isWindows || Platform.isLinux;

class AppSettings {
  String language = 'pt_BR';
  String theme = 'system'; // system | light | dark
  int accentColor = 0xFF3584E4;
  String fontColorMode = 'auto'; // auto | custom
  int fontColor = 0xFF242424;
  String bgColorMode = 'auto'; // auto | custom
  int bgColor = 0xFF10131A;
  bool autoContrast = true;
  String currencyDisplayMode = 'code_name'; // code | code_name | name
  String mobileInputMode = 'calculator'; // calculator | keyboard
  String copyStyle = 'sides'; // pure | sides | terms
  String cryptoUnit = 'auto'; // auto | manual
  String desktopCalcBehavior = 'manual'; // manual | auto
  int decimals = 2;
  String mode = 'simple'; // simple | advanced
  String source = 'wise';
  String cryptoSource = 'coingecko';
  String sourceView = 'fiat';
  Map<String, Map<String, String>> cards = {};
  bool wiseWithTax = false;
  Map<String, Map<String, String>> cardPrefs = {}; // '' (every card), currency or card ID
  String wiseShare = 'tax'; // tax | ask | never: send the typed amount, only while its tax option applies
  bool? wiseConsent; // answer to 'ask', not saved: valid until the app closes
  String rateUpdate = 'always'; // always | click | ask
  int quoteDays = 3; // business days that a stored official quote is valid
  String catalogMethod = 'incremental'; // incremental, selective or full
  int catalogBackups = 3; // previous catalogs, besides the one in use and the copy inside the app
  bool keypadVisible = false;
  String chartPeriod = 'year';
  String chartCustomStart = '';
  String chartCustomEnd = '';
  List<String> currencies = ['USD', 'BRL'];
  Map<String, String> columnScales = {};
  Map<String, String> chosenUnits = {}; // by currency, while a smaller unit is shown
  String lastAmount = '100';
  int activeColumn = 0;
  bool autoCheckUpdates = true;
  bool autoUpdate = false;
  String dismissedUpdateVersion = '';
  bool persistLogs = false;
  bool deleteLogsAfter7Days = true;
  bool autoFallbackSource = true;
  int tariffToleranceDays = 3; // business days without reconfirmation of a card tariff
  String chartFallbackMode = 'manual'; // manual | auto
  String chartSourceSync = 'auto'; // auto | manual
  String chartSource = '';
  bool chartSyncPrompted = false;
  Map<String, int> chartLineColors = {};
  String dateFormat = 'auto'; // auto | eu | us
  String timeFormat = 'auto'; // auto | 24h | 12h
  int zoomPercent = 100;

  /// Wise deductions exist only for a fiat exchange with Wise selected.
  bool wiseTaxAvailable(bool paying) =>
      !paying && source == 'wise' && sourceView != 'crypto' && !currencies.any(isCrypto);
  bool wiseTaxApplies(bool paying) => wiseWithTax && wiseTaxAvailable(paying);
  bool sharesAmount(bool paying) =>
      wiseTaxApplies(paying) && (wiseShare == 'tax' || wiseShare == 'ask' && wiseConsent == true);
  bool asksToShare(bool paying) => wiseTaxApplies(paying) && wiseShare == 'ask' && wiseConsent == null;
  bool showDesktopShortcutBtn = true;
  bool desktopShortcutPrompted = false;

  Future<void> load() async {
    final prefs = await SharedPreferences.getInstance();
    language = prefs.getString('language') ?? 'pt_BR';
    theme = prefs.getString('theme') ?? 'system';
    accentColor = prefs.getInt('accentColor') ?? 0xFF3584E4;
    fontColorMode = prefs.getString('fontColorMode') ?? 'auto';
    fontColor = prefs.getInt('fontColor') ?? 0xFF242424;
    bgColorMode = prefs.getString('bgColorMode') ?? 'auto';
    bgColor = prefs.getInt('bgColor') ?? 0xFF10131A;
    autoContrast = prefs.getBool('autoContrast') ?? true;
    final disp = prefs.getString('currencyDisplayMode') ?? 'code_name';
    currencyDisplayMode = (disp == 'code' || disp == 'code_name' || disp == 'name') ? disp : 'code_name';
    final minp = prefs.getString('mobileInputMode') ?? 'calculator';
    mobileInputMode = (minp == 'calculator' || minp == 'keyboard') ? minp : 'calculator';
    final style = prefs.getString('copyStyle') ?? 'sides';
    copyStyle = copyStyles.contains(style) ? style : 'sides';
    cryptoUnit = prefs.getString('cryptoUnit') == 'manual' ? 'manual' : 'auto';
    final dcb = prefs.getString('desktopCalcBehavior') ?? 'manual';
    desktopCalcBehavior = (dcb == 'manual' || dcb == 'auto') ? dcb : 'manual';
    decimals = (prefs.getInt('decimals') ?? 2).clamp(2, 10);
    mode = prefs.getString('mode') ?? 'simple';
    source = prefs.getString('source') ?? 'wise';
    cryptoSource = prefs.getString('cryptoSource') ?? 'coingecko';
    sourceView = prefs.getString('sourceView') ?? 'fiat';
    Map<String, Map<String, String>> maps(String name) {
      try {
        final raw = jsonDecode(prefs.getString(name) ?? '{}') as Map;
        final saved = raw.map((k, v) => MapEntry(k.toString(), Map<String, String>.from(v)));
        for (final card in saved.values) {
          if (card['fallback'] == 'once') card.remove('fallback'); // valid until the app closes
        }
        return saved;
      } catch (_) {
        return {};
      }
    }

    cards = maps('cards');
    cardPrefs = maps('cardPrefs');
    wiseWithTax = prefs.getBool('wiseWithTax') ?? false;
    final share = prefs.getString('wiseShare') ?? 'tax';
    wiseShare = const ['tax', 'ask', 'never'].contains(share) ? share : 'ask';
    final update = prefs.getString('rateUpdate') ?? 'always';
    rateUpdate = const ['always', 'click', 'ask'].contains(update) ? update : 'always';
    quoteDays = (prefs.getInt('quoteDays') ?? 3).clamp(0, 30);
    catalogMethod = prefs.getString('catalogMethod') ?? 'incremental';
    if (!const ['incremental', 'selective', 'full'].contains(catalogMethod)) catalogMethod = 'incremental';
    catalogBackups = (prefs.getInt('catalogBackups') ?? 3).clamp(0, 10);
    keypadVisible = prefs.getBool('keypadVisible') ?? false;
    chartPeriod = prefs.getString('chartPeriod') ?? 'year';
    chartCustomStart = prefs.getString('chartCustomStart') ?? '';
    chartCustomEnd = prefs.getString('chartCustomEnd') ?? '';
    currencies = prefs.getStringList('currencies') ?? ['USD', 'BRL'];
    if (currencies.length < 2) currencies = ['USD', 'BRL'];
    if (currencies.length > 4) currencies = currencies.sublist(0, 4);
    final rawScales = prefs.getString('columnScales');
    if (rawScales != null) {
      try {
        columnScales = Map<String, String>.from(jsonDecode(rawScales) as Map);
      } catch (_) {}
    }
    try {
      chosenUnits = Map<String, String>.from(jsonDecode(prefs.getString('chosenUnits') ?? '{}') as Map);
    } catch (_) {}
    lastAmount = prefs.getString('lastAmount') ?? '100';
    activeColumn = (prefs.getInt('activeColumn') ?? 0).clamp(0, currencies.length - 1);
    autoCheckUpdates = prefs.getBool('autoCheckUpdates') ?? true;
    autoUpdate = autoUpdateAvailable && (prefs.getBool('autoUpdate') ?? false);
    dismissedUpdateVersion = prefs.getString('dismissedUpdateVersion') ?? '';
    persistLogs = prefs.getBool('persistLogs') ?? false;
    deleteLogsAfter7Days = prefs.getBool('deleteLogsAfter7Days') ?? true;
    autoFallbackSource = prefs.getBool('autoFallbackSource') ?? true;
    tariffToleranceDays = (prefs.getInt('tariffToleranceDays') ?? 3).clamp(0, 30);
    final cfm = prefs.getString('chartFallbackMode') ?? 'manual';
    chartFallbackMode = (cfm == 'auto' || cfm == 'manual') ? cfm : 'manual';
    final css = prefs.getString('chartSourceSync') ?? 'auto';
    chartSourceSync = (css == 'auto' || css == 'manual') ? css : 'auto';
    chartSource = prefs.getString('chartSource') ?? '';
    chartSyncPrompted = prefs.getBool('chartSyncPrompted') ?? false;
    final rawLc = prefs.getString('chartLineColors');
    if (rawLc != null) {
      try {
        chartLineColors = (jsonDecode(rawLc) as Map).map((k, v) => MapEntry(k.toString(), (v as num).toInt()));
      } catch (_) {}
    }
    final dfmt = prefs.getString('dateFormat') ?? 'auto';
    dateFormat = (dfmt == 'auto' || dfmt == 'eu' || dfmt == 'us') ? dfmt : 'auto';
    final tfmt = prefs.getString('timeFormat') ?? 'auto';
    timeFormat = (tfmt == 'auto' || tfmt == '24h' || tfmt == '12h') ? tfmt : 'auto';
    zoomPercent = (prefs.getInt('zoomPercent') ?? 100).clamp(75, 150);
    showDesktopShortcutBtn = prefs.getBool('showDesktopShortcutBtn') ?? true;
    desktopShortcutPrompted = prefs.getBool('desktopShortcutPrompted') ?? false;
  }

  Future<void> save() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('language', language);
    await prefs.setString('theme', theme);
    await prefs.setInt('accentColor', accentColor);
    await prefs.setString('fontColorMode', fontColorMode);
    await prefs.setInt('fontColor', fontColor);
    await prefs.setString('bgColorMode', bgColorMode);
    await prefs.setInt('bgColor', bgColor);
    await prefs.setBool('autoContrast', autoContrast);
    await prefs.setString('currencyDisplayMode', currencyDisplayMode);
    await prefs.setString('mobileInputMode', mobileInputMode);
    await prefs.setString('copyStyle', copyStyle);
    await prefs.setString('cryptoUnit', cryptoUnit);
    await prefs.setString('desktopCalcBehavior', desktopCalcBehavior);
    await prefs.setInt('decimals', decimals);
    await prefs.setString('mode', mode);
    await prefs.setString('source', source);
    await prefs.setString('cryptoSource', cryptoSource);
    await prefs.setString('sourceView', sourceView);
    await prefs.setString('cards', jsonEncode(cards));
    await prefs.setBool('wiseWithTax', wiseWithTax);
    await prefs.setString('cardPrefs', jsonEncode(cardPrefs));
    await prefs.setString('wiseShare', wiseShare);
    await prefs.setString('rateUpdate', rateUpdate);
    await prefs.setInt('quoteDays', quoteDays);
    await prefs.setString('catalogMethod', catalogMethod);
    await prefs.setInt('catalogBackups', catalogBackups);
    await prefs.setBool('keypadVisible', keypadVisible);
    await prefs.setString('chartPeriod', chartPeriod);
    await prefs.setString('chartCustomStart', chartCustomStart);
    await prefs.setString('chartCustomEnd', chartCustomEnd);
    await prefs.setStringList('currencies', currencies);
    await prefs.setString('columnScales', jsonEncode(columnScales));
    await prefs.setString('chosenUnits', jsonEncode(chosenUnits));
    await prefs.setString('lastAmount', lastAmount);
    await prefs.setInt('activeColumn', activeColumn);
    await prefs.setBool('autoCheckUpdates', autoCheckUpdates);
    await prefs.setBool('autoUpdate', autoUpdate);
    await prefs.setString('dismissedUpdateVersion', dismissedUpdateVersion);
    await prefs.setBool('persistLogs', persistLogs);
    await prefs.setBool('deleteLogsAfter7Days', deleteLogsAfter7Days);
    await prefs.setBool('autoFallbackSource', autoFallbackSource);
    await prefs.setInt('tariffToleranceDays', tariffToleranceDays);
    await prefs.setString('chartFallbackMode', chartFallbackMode);
    await prefs.setString('chartSourceSync', chartSourceSync);
    await prefs.setString('chartSource', chartSource);
    await prefs.setBool('chartSyncPrompted', chartSyncPrompted);
    await prefs.setString('chartLineColors', jsonEncode(chartLineColors));
    await prefs.setString('dateFormat', dateFormat);
    await prefs.setString('timeFormat', timeFormat);
    await prefs.setInt('zoomPercent', zoomPercent);
    await prefs.setBool('showDesktopShortcutBtn', showDesktopShortcutBtn);
    await prefs.setBool('desktopShortcutPrompted', desktopShortcutPrompted);
  }

  Future<void> saveCachedRates(String src, String base, Map<String, double> rates, String updatedAt) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(
      'cache_$src',
      jsonEncode({'base': base, 'rates': rates, 'updatedAt': updatedAt}),
    );
  }

  Future<Map<String, dynamic>?> loadCachedRates(String src) async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getString('cache_$src');
    if (raw == null) return null;
    try {
      return jsonDecode(raw) as Map<String, dynamic>;
    } catch (_) {
      return null;
    }
  }
}
