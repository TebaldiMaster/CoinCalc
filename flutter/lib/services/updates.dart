import 'dart:async';
import 'dart:io' show SocketException;
import 'package:http/http.dart' show ClientException;
import 'catalog.dart';
import 'markets.dart';
import 'payments.dart';

/// Keys to update now, and keys that need authorization first. [modes] has always, click or ask for each key.
(List<String>, List<String>) planUpdate(String event, Map<String, String> modes) {
  List<String> keys(bool Function(String mode) test) =>
      [for (final e in modes.entries) if (test(e.value)) e.key];
  if (event == 'open') return (keys((m) => m == 'always'), const []);
  return (keys((m) => m != 'ask'), keys((m) => m == 'ask'));
}

class CardInUse {
  final String code, id, label;
  final List<String> rules;
  final Map<String, String> prefs; // the selection when the request started
  const CardInUse(this.code, this.id, this.label, this.rules, this.prefs);

  String mode(CardPrefs saved) => preference(saved, 'update', [id, code]).$1;
}

/// The card billed in this currency, or null while the selection does not identify its tariff.
CardInUse? cardInUse(String code, Map<String, Map<String, String>> cards) {
  if (!markets.containsKey(code)) return null;
  final prefs = {...?cards[code]};
  final card = selectedCard(code, prefs);
  final iso = card['country']!, network = card['brand']!, bank = card['bank']!, product = card['product']!;
  final rules = catalog.rules(code, iso, network, bank, product);
  if (rules.isEmpty) return null;
  final name = catalog.products(code, iso, network, bank)[product];
  final label = [code, bank, if (name != null) name].join(' · ');
  return CardInUse(code, cardId(code, prefs), label, [for (final r in rules) r['rule_id'] as String], prefs);
}

/// Currency -> ID of its card, only for the complete ones.
Map<String, String> completeCards(Map<String, Map<String, String>> cards) => {
      for (final code in cards.keys)
        if (cardInUse(code, cards) case final card?) code: card.id,
    };

/// Applies the newest terms to the cards of a request that are still selected.
Future<void> authorizeCards(List<CardInUse> inUse, Map<String, Map<String, String>> cards) async {
  bool selected(CardInUse card) {
    final now = cards[card.code] ?? const {};
    return now.length == card.prefs.length && now.entries.every((e) => card.prefs[e.key] == e.value);
  }

  final pending = catalog.pending([for (final card in inUse) if (selected(card)) ...card.rules]);
  if (pending.isNotEmpty) await catalog.authorize(pending);
}

/// offline if the source was not reached, or invalid if its answer cannot be used.
String failureKind(Object error) =>
    error is SocketException || error is TimeoutException || error is ClientException ? 'offline' : 'invalid';

typedef GetText = Future<String> Function(String url);

/// The value, or the error.
typedef Answer = (Object?, Object?);

/// [cards] get their newest terms at the end. With [user], it was started by the user: shows progress and can be cancelled.
class Update {
  bool rates, official, tariffs, user;
  List<CardInUse> cards;
  String _state = '';
  Update({this.rates = false, this.official = false, this.tariffs = false, this.cards = const [], this.user = true});

  /// False if its data is already being applied.
  bool cancel() {
    if (_state.isEmpty) _state = 'cancelled';
    return _state == 'cancelled';
  }

  /// After this the data is applied. False if the request was cancelled.
  bool claim() {
    if (_state.isEmpty) _state = 'claimed';
    return _state == 'claimed';
  }

  /// Joins an equivalent request that is still running.
  bool replaces(Update old) {
    final same = rates && old.rates || official && old.official || tariffs && old.tariffs;
    if (!same || !old.cancel()) return false;
    rates = rates || old.rates;
    official = official || old.official;
    tariffs = tariffs || old.tariffs;
    user = user || old.user;
    cards = [...cards, ...old.cards.where((card) => !cards.any((c) => c.code == card.code))];
    return true;
  }

  /// Answers by key, or null if cancelled. Nothing is applied before every answer arrived.
  Future<Map<String, Answer>?> run(Map<String, Future<Object?> Function()> jobs, GetText get, int backups,
      [String method = 'incremental', Iterable<String> codes = const []]) async {
    final answers = <String, Answer>{};
    Future<void> attempt(String key, Future<Object?> Function() job) async {
      try {
        answers[key] = (await job(), null);
      } catch (e) {
        answers[key] = (null, e);
      }
    }

    final running = [for (final e in jobs.entries) attempt(e.key, e.value)];
    Future<bool> ready() async {
      await Future.wait(running);
      return claim();
    }

    Future<String> checked(String url) {
      if (_state == 'cancelled') throw StateError('cancelled');
      return get(url);
    }

    if (tariffs) await attempt('tariffs', () => catalog.update(checked, backups, ready, method, codes));
    return await ready() ? answers : null;
  }
}
