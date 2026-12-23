import 'dart:io';
import 'dart:ui';
import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/material.dart';
import 'package:flutter/services.dart' show rootBundle;
import 'services/catalog.dart';
import 'services/logger.dart';
import 'services/payments.dart';
import 'services/root_certificates.dart';
import 'services/settings_service.dart';
import 'ui/home_screen.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  if (!kIsWeb && Platform.isWindows) {
    HttpOverrides.global = RootCertificates((await rootBundle.load('assets/roots.pem')).buffer.asUint8List());
  }
  final settings = AppSettings();
  await settings.load();
  await catalog.load();
  migrateCards(settings.cards, settings.cardPrefs);
  await SessionLogger.init(settings.persistLogs, deleteAfter7d: settings.deleteLogsAfter7Days);

  FlutterError.onError = (details) {
    FlutterError.presentError(details);
    SessionLogger.recordCrashReport(
      details.exception.runtimeType.toString(),
      '${details.exceptionAsString()}\n${details.stack ?? ''}',
    );
  };
  PlatformDispatcher.instance.onError = (error, stack) {
    SessionLogger.recordCrashReport(error.runtimeType.toString(), '$error\n$stack');
    return false;
  };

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
    final autoContrast = widget.settings.autoContrast;

    final effectiveMode = (autoContrast && customBg != null)
        ? (customBg.computeLuminance() > 0.42 ? ThemeMode.light : ThemeMode.dark)
        : _themeMode;

    final lightScheme = ColorScheme.fromSeed(seedColor: seed, brightness: Brightness.light);
    final darkScheme = ColorScheme.fromSeed(seedColor: seed, brightness: Brightness.dark);

    ThemeData buildTheme(ColorScheme scheme) {
      final isDarkBg = customBg != null ? customBg.computeLuminance() <= 0.42 : scheme.brightness == Brightness.dark;
      final bgRef = customBg ?? scheme.surface;
      Color? effectiveFg = customFg;
      if (autoContrast && customBg != null) {
        final contrastColor = isDarkBg ? const Color(0xFFF8FAFC) : const Color(0xFF16181D);
        if (effectiveFg == null) {
          effectiveFg = contrastColor;
        } else {
          final l1 = effectiveFg.computeLuminance();
          final l2 = bgRef.computeLuminance();
          final ratio = (l1 > l2 ? l1 + 0.05 : l2 + 0.05) / (l1 > l2 ? l2 + 0.05 : l1 + 0.05);
          if (ratio < 4.2) effectiveFg = contrastColor;
        }
      }
      final cardSurface = customBg != null
          ? Color.lerp(customBg, isDarkBg ? Colors.white : Colors.white, isDarkBg ? (autoContrast ? 0.08 : 0.04) : (autoContrast ? 0.55 : 0.12))!
          : scheme.surfaceContainerLow;
      var adjustedScheme = customBg != null
          ? scheme.copyWith(surface: customBg, surfaceContainerLow: cardSurface)
          : scheme;
      if (effectiveFg != null) {
        adjustedScheme = adjustedScheme.copyWith(
          onSurface: effectiveFg,
          onPrimaryContainer: effectiveFg,
          outline: effectiveFg.withValues(alpha: autoContrast ? 0.34 : 0.22),
        );
      }
      final base = ThemeData(useMaterial3: true, colorScheme: adjustedScheme);
      return base.copyWith(
        scaffoldBackgroundColor: customBg ?? base.scaffoldBackgroundColor,
        cardColor: cardSurface,
        iconTheme: effectiveFg != null ? base.iconTheme.copyWith(color: effectiveFg) : base.iconTheme,
        textTheme: effectiveFg != null
            ? base.textTheme.apply(bodyColor: effectiveFg, displayColor: effectiveFg)
            : base.textTheme,
        // The same small rounded buttons of the Linux and Android apps.
        segmentedButtonTheme: SegmentedButtonThemeData(
          style: SegmentedButton.styleFrom(
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(8)),
            padding: const EdgeInsets.symmetric(horizontal: 12),
            textStyle: base.textTheme.labelMedium,
            visualDensity: VisualDensity.compact,
          ),
        ),
      );
    }

    return MaterialApp(
      title: 'CoinCalc',
      debugShowCheckedModeBanner: false,
      themeMode: effectiveMode,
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
