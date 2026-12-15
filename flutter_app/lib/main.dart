import 'package:flutter/material.dart';
import 'services/logger.dart';
import 'services/settings_service.dart';
import 'ui/home_screen.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final settings = AppSettings();
  await settings.load();
  await SessionLogger.init(settings.persistLogs);
  runApp(CoinCalcApp(settings: settings));
}

class CoinCalcApp extends StatefulWidget {
  final AppSettings settings;
  const CoinCalcApp({super.key, required this.settings});

  @override
  State<CoinCalcApp> createState() => _CoinCalcAppState();
}

class _CoinCalcAppState extends State<CoinCalcApp> {
  ThemeMode get _themeMode {
    switch (widget.settings.theme) {
      case 'light':
        return ThemeMode.light;
      case 'dark':
        return ThemeMode.dark;
      default:
        return ThemeMode.system;
    }
  }

  @override
  Widget build(BuildContext context) {
    final seed = Color(widget.settings.accentColor);
    final customBg = widget.settings.bgColorMode == 'custom' ? Color(widget.settings.bgColor) : null;
    final customFg = widget.settings.fontColorMode == 'custom' ? Color(widget.settings.fontColor) : null;
    final lightScheme = ColorScheme.fromSeed(seedColor: seed, brightness: Brightness.light);
    final darkScheme = ColorScheme.fromSeed(seedColor: seed, brightness: Brightness.dark);

    ThemeData buildTheme(ColorScheme scheme) {
      var adjustedScheme = customBg != null ? scheme.copyWith(surface: customBg) : scheme;
      if (customFg != null) {
        adjustedScheme = adjustedScheme.copyWith(
          onSurface: customFg,
          onPrimaryContainer: customFg,
        );
      }
      final base = ThemeData(useMaterial3: true, colorScheme: adjustedScheme);
      return base.copyWith(
        scaffoldBackgroundColor: customBg ?? base.scaffoldBackgroundColor,
        iconTheme: customFg != null ? base.iconTheme.copyWith(color: customFg) : base.iconTheme,
        textTheme: customFg != null
            ? base.textTheme.apply(bodyColor: customFg, displayColor: customFg)
            : base.textTheme,
      );
    }

    return MaterialApp(
      title: 'CoinCalc',
      debugShowCheckedModeBanner: false,
      themeMode: _themeMode,
      theme: buildTheme(lightScheme),
      darkTheme: buildTheme(darkScheme),
      home: MediaQuery(
        data: MediaQuery.of(context).copyWith(
          textScaler: TextScaler.linear(widget.settings.zoomPercent / 100.0),
        ),
        child: HomeScreen(
          settings: widget.settings,
          onThemeChanged: () => setState(() {}),
        ),
      ),
    );
  }
}
