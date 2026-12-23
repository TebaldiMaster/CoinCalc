import 'dart:io';

/// Trusts the root certificates of the app besides those of the system.
///
/// Windows downloads a root only when one of its own programs needs it, and Flutter reads just the ones
/// already there. Without this, a new Windows refuses GitHub and other sources.
// shortcut: a root that Mozilla removes stays trusted until the app is updated; refresh assets/roots.pem in each release.
class RootCertificates extends HttpOverrides {
  final SecurityContext _context;
  RootCertificates(List<int> pem, {bool withSystem = true})
      : _context = SecurityContext(withTrustedRoots: withSystem)..setTrustedCertificatesBytes(pem);

  @override
  HttpClient createHttpClient(SecurityContext? context) => super.createHttpClient(context ?? _context);
}
