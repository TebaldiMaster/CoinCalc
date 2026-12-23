"""What the start of the app or a user action updates, and the request that does it."""
import ssl
import threading
import urllib.error
from dataclasses import dataclass, field

from .catalog import catalog
from .payments import card_id, preference, selected


def plan(event, modes):
    """Keys to update now, and keys that need authorization first. `modes` has always, click or ask for each key."""
    if event == "open":
        return [key for key, mode in modes.items() if mode == "always"], []
    return ([key for key, mode in modes.items() if mode != "ask"],
            [key for key, mode in modes.items() if mode == "ask"])


@dataclass
class CardInUse:
    code: str
    id: str
    label: str
    rules: list[str]
    prefs: dict  # the selection when the request started

    def mode(self, saved):
        return preference(saved, "update", self.id, self.code)[0]


def card_in_use(code, cards):
    """The card billed in this currency, or None while the selection does not identify its tariff."""
    prefs = cards.get(code, {})
    card = selected(code, prefs)
    rules = catalog().rules(code, card["country"], card["brand"], card["bank"], card["product"])
    if not rules:
        return None
    name = catalog().products(code, card["country"], card["brand"], card["bank"]).get(card["product"])
    label = " · ".join(filter(None, (code, card["bank"], name)))
    return CardInUse(code, card_id(code, prefs), label, [r["rule_id"] for r in rules], dict(prefs))


def authorize_cards(cards_in_use, cards):
    """Applies the newest terms to the cards of a request that are still selected."""
    rules = [i for card in cards_in_use if cards.get(card.code, {}) == card.prefs for i in card.rules]
    if pending := catalog().pending(rules):
        catalog().authorize(pending)


def failure_kind(error) -> str:
    """offline if the source was not reached, or invalid if its answer cannot be used."""
    if isinstance(error, urllib.error.URLError) and isinstance(getattr(error, "reason", None), Exception):
        error = error.reason
    if isinstance(error, OSError) and not isinstance(error, (urllib.error.HTTPError, ssl.SSLError)):
        return "offline"
    return "invalid"


class Cancelled(Exception):
    pass


@dataclass
class Update:
    rates: bool = False
    official: bool = False
    tariffs: bool = False
    cards: list[CardInUse] = field(default_factory=list)  # their newest terms are applied at the end
    user: bool = True  # started by the user: shows progress and can be cancelled

    def __post_init__(self):
        self._lock = threading.Lock()
        self._state = ""

    def cancel(self) -> bool:
        """False if its data is already being applied."""
        with self._lock:
            self._state = self._state or "cancelled"
            return self._state == "cancelled"

    def claim(self) -> bool:
        """After this the data is applied. False if the request was cancelled."""
        with self._lock:
            self._state = self._state or "claimed"
            return self._state == "claimed"

    def replaces(self, old) -> bool:
        """Joins an equivalent request that is still running."""
        same = any(getattr(self, key) and getattr(old, key) for key in ("rates", "official", "tariffs"))
        if not same or not old.cancel():
            return False
        for key in ("rates", "official", "tariffs", "user"):
            setattr(self, key, getattr(self, key) or getattr(old, key))
        codes = {card.code for card in self.cards}
        self.cards += [card for card in old.cards if card.code not in codes]
        return True

    def run(self, jobs, update_catalog):
        """Runs in a worker thread. Results by key, as (value, exception), or None if cancelled.
        Nothing is applied before every answer arrived."""
        results = {}

        def attempt(key, job):
            try:
                results[key] = job(), None
            except Exception as error:
                results[key] = None, error

        threads = [threading.Thread(target=attempt, args=item, daemon=True) for item in jobs.items()]
        for thread in threads:
            thread.start()

        def ready():
            for thread in threads:
                thread.join()
            return self.claim()

        if self.tariffs:
            attempt("tariffs", lambda: update_catalog(self._checked, ready))
        return results if ready() else None

    def _checked(self, http_get):
        def get(url):
            if self._state == "cancelled":
                raise Cancelled
            return http_get(url)
        return get
