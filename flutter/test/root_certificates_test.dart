import 'dart:io';
import 'package:coincalc/services/root_certificates.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('the roots of the app load alone and beside those of the system', () {
    final pem = File('assets/roots.pem');
    expect('BEGIN CERTIFICATE'.allMatches(pem.readAsStringSync()).length, greaterThan(100));
    for (final withSystem in [false, true]) {
      RootCertificates(pem.readAsBytesSync(), withSystem: withSystem).createHttpClient(null).close();
    }
  });
}
