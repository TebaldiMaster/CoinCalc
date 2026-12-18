import 'package:coincalc/services/providers.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('a revision of the installed version does not prompt an endless update',
      () {
    expect(compareSemVer('v0.5.2.1-r1', '0.5.2.1'), 0);
    expect(compareSemVer('v0.5.2.1-r1', '0.5.2'), greaterThan(0));
    expect(compareSemVer('v0.5.2.1-r20', '0.5.2.2'), lessThan(0));
  });

  test('candidate tags prefer the newer revision only within the same version',
      () {
    expect(compareReleaseTags('v0.5.2.1-r2', 'v0.5.2.1-r1'), greaterThan(0));
    expect(compareReleaseTags('v0.5.2.1-r1', 'v0.5.2.1'), greaterThan(0));
    expect(compareReleaseTags('v0.5.2.1-r20', 'v0.5.2.2'), lessThan(0));
  });

  test('chooses installable packages for the requested platform and channel',
      () {
    Map<String, dynamic> release(String tag, String name,
            {bool preview = false, bool draft = false}) =>
        {
          'tag_name': tag,
          'draft': draft,
          'prerelease': preview,
          'assets': [
            {
              'name': name,
              'browser_download_url':
                  'https://github.com/TebaldiMaster/CoinCalc/releases/download/$tag/$name'
            }
          ],
        };
    final releases = [
      release('v0.4.3.2', 'CoinCalc-flutter-windows-setup.exe'),
      release('windows-v0.5.2.1-r1', 'CoinCalc-Windows-0.5.2.1-x64-setup.exe',
          preview: true),
      release('windows-v0.5.2.1-r10', 'CoinCalc-Windows-0.5.2.1-x64-setup.exe',
          preview: true),
      release('linux-v9.0.0', 'CoinCalc-flutter-windows-setup.exe'),
      release('windows-v9.0.0', 'CoinCalc-flutter-windows-setup.exe',
          draft: true),
      release('ios-v9.0.0', 'CoinCalc-iOS-device-unsigned.xcarchive.zip'),
      release('ios-v0.4.4', 'CoinCalc-iOS-unsigned.ipa'),
      release('macos-v0.4.4', 'CoinCalc-macOS.dmg'),
    ];
    expect(selectFlutterUpdate(releases, '0.4.2', 'windows').latestVersion,
        'v0.4.3.2');
    final preview = selectFlutterUpdate(releases, '0.5.2', 'windows',
        includeExperimental: true);
    expect(preview.latestVersion, 'windows-v0.5.2.1-r10');
    expect(preview.channel, 'experimental');
    expect(
        selectFlutterUpdate(releases, '0.5.2.1', 'windows',
                includeExperimental: true)
            .status,
        'up_to_date');
    expect(selectFlutterUpdate(releases, '0.4.2', 'ios').latestVersion,
        'ios-v0.4.4');
    expect(selectFlutterUpdate(releases, '0.4.2', 'macos').latestVersion,
        'macos-v0.4.4');
  });
}
