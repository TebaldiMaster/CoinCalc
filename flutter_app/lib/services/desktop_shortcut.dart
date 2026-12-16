import 'dart:io';
import 'package:flutter/foundation.dart' show kIsWeb;

String? _desktopDir() {
  if (kIsWeb) return null;
  if (Platform.isWindows) {
    final up = Platform.environment['USERPROFILE'];
    if (up != null && up.isNotEmpty) return '$up\\Desktop';
  }
  final home = Platform.environment['HOME'];
  if (home != null && home.isNotEmpty) return '$home/Desktop';
  return null;
}

bool desktopShortcutExists() {
  if (kIsWeb || !(Platform.isWindows || Platform.isMacOS || Platform.isLinux)) return true;
  final dir = _desktopDir();
  if (dir == null) return true;
  if (Platform.isWindows) {
    return File('$dir\\CoinCalc.lnk').existsSync();
  }
  if (Platform.isMacOS) {
    final p = '$dir/CoinCalc.app';
    return Directory(p).existsSync() || Link(p).existsSync();
  }
  return File('$dir/coincalc.desktop').existsSync() || File('$dir/com.tebaldi.CoinCalc.desktop').existsSync();
}

Future<(bool, String)> createDesktopShortcut() async {
  if (kIsWeb) return (false, 'Unsupported');
  final dir = _desktopDir();
  if (dir == null) return (false, 'Desktop directory not found');
  try {
    await Directory(dir).create(recursive: true);
    if (Platform.isWindows) {
      final lnk = '$dir\\CoinCalc.lnk'.replaceAll("'", "''");
      final exe = Platform.resolvedExecutable.replaceAll("'", "''");
      final workDir = File(Platform.resolvedExecutable).parent.path.replaceAll("'", "''");
      final ps = "\$s=(New-Object -COM WScript.Shell).CreateShortcut('$lnk');\$s.TargetPath='$exe';\$s.WorkingDirectory='$workDir';\$s.Save()";
      final res = await Process.run('powershell', ['-NoProfile', '-Command', ps]);
      if (res.exitCode == 0 && File('$dir\\CoinCalc.lnk').existsSync()) {
        return (true, '$dir\\CoinCalc.lnk');
      }
      return (false, (res.stderr ?? res.stdout ?? 'PowerShell shortcut failed').toString());
    }
    if (Platform.isMacOS) {
      final target = '/Applications/CoinCalc.app';
      final link = Link('$dir/CoinCalc.app');
      if (await link.exists() || await Directory('$dir/CoinCalc.app').exists()) {
        return (true, '$dir/CoinCalc.app');
      }
      await link.create(target);
      return (true, '$dir/CoinCalc.app');
    }
    if (Platform.isLinux) {
      final file = File('$dir/coincalc.desktop');
      await file.writeAsString(
        '[Desktop Entry]\nType=Application\nName=CoinCalc\nExec=${Platform.resolvedExecutable}\nIcon=com.tebaldi.CoinCalc\nTerminal=false\nCategories=Office;Finance;\n',
      );
      await Process.run('chmod', ['+x', file.path]);
      return (true, file.path);
    }
    return (false, 'Unsupported OS');
  } catch (e) {
    return (false, e.toString());
  }
}
