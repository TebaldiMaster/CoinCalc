import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';
import '../test/native_core_test.dart' show coreParity;

void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();
  testWidgets('Rust core in the packaged Flutter runner', (_) async => coreParity());
}
