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
    return MaterialApp(
      title: 'CoinCalc',
      debugShowCheckedModeBanner: false,
      themeMode: _themeMode,
      theme: ThemeData(
        useMaterial3: true,
        colorScheme: ColorScheme.fromSeed(seedColor: seed, brightness: Brightness.light),
      ),
      darkTheme: ThemeData(
        useMaterial3: true,
        colorScheme: ColorScheme.fromSeed(seedColor: seed, brightness: Brightness.dark),
      ),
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
