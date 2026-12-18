import 'package:coincalc/services/providers.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('a revision of the installed version does not prompt an endless update', () {
    expect(compareSemVer('v0.5.2.1-r1', '0.5.2.1'), 0);
    expect(compareSemVer('v0.5.2.1-r1', '0.5.2'), greaterThan(0));
    expect(compareSemVer('v0.5.2.1-r20', '0.5.2.2'), lessThan(0));
  });

  test('candidate tags prefer the newer revision only within the same version', () {
    expect(compareReleaseTags('v0.5.2.1-r2', 'v0.5.2.1-r1'), greaterThan(0));
    expect(compareReleaseTags('v0.5.2.1-r1', 'v0.5.2.1'), greaterThan(0));
    expect(compareReleaseTags('v0.5.2.1-r20', 'v0.5.2.2'), lessThan(0));
  });
}
