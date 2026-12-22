"""Card catalog: the copy inside the app, the newest verified download and the tariff applied to each card.

The Rust core decides what is valid. Files in the local store are named by their SHA-256, and
replacing `active.json` is what activates a download, so an interruption changes nothing.
"""

import json
import os
import threading
from functools import lru_cache
from pathlib import Path

from . import settings
from .logger import log_event
from .native_core import run
from .paths import ROOT_DIR

BUNDLED = ROOT_DIR / "assets" / "catalog"
RELEASES = "https://github.com/TebaldiMaster/CoinCalc-Data/releases"
# Terms of the issuer: another version of them needs authorization for each card.
# Everything else in a rule, like its taxes, follows the newest catalog.
COMMERCIAL = ("revision", "fx_model", "benefit", "valid_from", "valid_until", "scheduled_revisions")
# Products saved before the catalog.
OLD_PRODUCTS = {"nu": ("br.nubank.gold", "br.nubank.platinum_comum"), "sapphire": ("us.chase.sapphire_preferred",)}


class _Package:
    def __init__(self, version="", digest="", files=None):
        self.version, self.digest = version, digest
        self.files = files or {}  # key -> (sha256, bytes, version of the last change)
        self.texts: dict[str, str] = {}
        self._parsed: dict = {}

    def json(self, key):
        if key not in self._parsed:
            self._parsed[key] = json.loads(self.texts.get(key, "{}"))
        return self._parsed[key]


def _accept(origin, installed, package):
    result = run(13, origin, installed.version, installed.digest, json.dumps(package))
    (status, *head), *files = (line.split("\t") for line in (result or "rejected\tinvalid").split("\n"))
    if status != "accepted":
        log_event("CATALOG_REJECTED", f"{origin}: {head[0]}")
        return None
    return _Package(*head, {key: (sha, int(size), version) for _, key, sha, size, version in files})


def _write(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary = path.with_suffix(".tmp")
    with open(temporary, "w", encoding="utf-8", newline="") as file:
        file.write(text)
        file.flush()
        os.fsync(file.fileno())
    os.replace(temporary, path)


def _read(path: Path) -> str:
    try:
        return path.read_bytes().decode("utf-8")
    except (OSError, UnicodeDecodeError):
        return ""


def _read_json(path: Path) -> dict:
    try:
        value = json.loads(_read(path))
        return value if isinstance(value, dict) else {}
    except ValueError:
        return {}


class Catalog:
    def __init__(self):
        self._dir = settings.DATA_DIR / "catalog"
        self._lock = threading.Lock()
        self._state_lock = threading.Lock()
        state = _read_json(self._dir / "state.json")
        self.applied: dict[str, dict] = state.get("applied", {})  # rule ID -> version and rule
        self.revocations: list[dict] = state.get("revocations", [])

        self.current = _Package()
        bundled = _accept("bundled", self.current, {"manifest": _read(BUNDLED / "manifest.json")})
        if bundled and self._fill(bundled, lambda key: _read(BUNDLED / f"{key}.json")):
            self.current = bundled
        active = self._dir / "active.json"
        if active.exists():
            # Older than the copy of an updated app: rejected.
            package = _accept("signed", self.current, _read_json(active))
            if package and self._fill(package, lambda key: ""):
                self.current = package
        self._keep_revocations()

    def _fill(self, package, fetch):
        """Reads every file from the current package, the store or `fetch`. False if one is not valid."""
        for key, (sha, size, _) in package.files.items():
            if self.current.files.get(key, ("",))[0] == sha:
                package.texts[key] = self.current.texts[key]
                continue
            stored = self._dir / "files" / f"{sha}.json"
            for read in (lambda: _read(stored), lambda: fetch(key)):
                text = read()
                if text and run(14, sha, size, json.dumps(text)) == "1":
                    package.texts[key] = text
                    break
            else:
                log_event("CATALOG_REJECTED", f"file {key}")
                return False
        return True

    def _save_state(self):
        try:
            with self._state_lock:
                _write(self._dir / "state.json",
                       json.dumps({"applied": self.applied, "revocations": self.revocations}))
        except OSError as error:  # still valid until the app closes
            log_event("CATALOG_ERR", str(error))

    def _keep_revocations(self):
        """A revocation is permanent, even if a later catalog does not have it."""
        identity = lambda r: (r["target_type"], r["target_id"], r["revoked_from"])
        known = {identity(r) for r in self.revocations}
        new = [r for r in self.current.json("revocations").get("revocations", []) if identity(r) not in known]
        if new:
            self.revocations = self.revocations + new
            self._save_state()

    def update(self, http_get) -> bool:
        """Compares the published index and downloads only the changed files. True if the catalog changed."""
        with self._lock:
            latest = f"{RELEASES}/latest/download"
            content = {"manifest": http_get(f"{latest}/manifest.json"),
                       "signatures": http_get(f"{latest}/manifest.sig.json")}
            package = _accept("signed", self.current, content)
            if not package or package.digest == self.current.digest:
                return False
            folder = f"{RELEASES}/download/data-v{package.version}"
            if not self._fill(package, lambda key: http_get(f"{folder}/{key.replace('/', '-')}.json")):
                return False
            for key, (sha, *_) in package.files.items():
                stored = self._dir / "files" / f"{sha}.json"
                if not stored.exists() or _read(stored) != package.texts[key]:
                    _write(stored, package.texts[key])
            _write(self._dir / "active.json", json.dumps(content))
            self.current = package
            self._keep_revocations()
            used = {sha for sha, *_ in package.files.values()}
            for stored in (self._dir / "files").glob("*.json"):
                if stored.stem not in used:
                    stored.unlink(missing_ok=True)
            log_event("CATALOG_OK", package.version)
            return True

    def rules(self, code, iso, network, bank, product=None):
        """Rules of the selected card with the terms applied to it. Empty if unknown or if its products differ."""
        metadata = self.current.json("metadata")
        issuer = next((i["issuer_id"] for i in metadata.get("issuers", [])
                       if (i["market_iso"], i["brand_name"]) == (iso, bank)), None)
        network = next((n["network_id"] for n in metadata.get("networks", []) if n["display_name"] == network), None)
        rules = {r["rule_id"]: r for r in self.current.json(f"currencies/{code}").get("rules", [])}
        # A rule that left the catalog keeps the terms already applied.
        for rule_id, entry in self.applied.items():
            newest = rules.get(rule_id, entry["rule"])
            rules[rule_id] = newest | {key: entry["rule"].get(key) for key in COMMERCIAL}
        products = OLD_PRODUCTS.get(product, (product,))
        found = [r for r in rules.values()
                 if (r["issuer_id"], r["network_id"], r["market_iso"], r["billing_currency"]) == (issuer, network, iso, code)
                 and (not product or r["product_id"] in products)]
        terms = {json.dumps([r.get(k) for k in (*COMMERCIAL[1:], "tax_rule_ids")], sort_keys=True) for r in found}
        if len(terms) != 1:
            return []
        first_use = [r["rule_id"] for r in found if r["rule_id"] not in self.applied]
        if first_use:
            self.authorize(first_use)
        return found

    def pending(self, rule_ids) -> list[str]:
        """Rules whose newest terms are not the ones applied."""
        newest = self._newest(rule_ids)
        return [i for i, r in newest.items() if i in self.applied
                and any(r.get(k) != self.applied[i]["rule"].get(k) for k in COMMERCIAL)]

    def authorize(self, rule_ids) -> None:
        """Applies the newest downloaded terms to these cards only."""
        version = lambda rule: self.current.files[f"currencies/{rule['billing_currency']}"][2]
        self.applied = self.applied | {
            i: {"version": version(rule), "rule": rule} for i, rule in self._newest(rule_ids).items()}
        self._save_state()

    def _newest(self, rule_ids):
        return {r["rule_id"]: r for key in self.current.files if key.startswith("currencies/")
                for r in self.current.json(key)["rules"] if r["rule_id"] in rule_ids}

    def purchase_data(self, rule, iso) -> str:
        """What the core needs from the catalog to calculate a purchase."""
        market = next((m for m in self.current.json("metadata").get("markets", []) if m["market_iso"] == iso), {})
        return json.dumps({
            "rule": rule, "tax_rule_ids": market.get("default_tax_rule_ids", []),
            "taxes": self.current.json("taxes").get("rules", []), "revocations": self.revocations,
            "feeds": self.current.json("rates/latest").get("feeds", {})})


@lru_cache(maxsize=1)
def catalog() -> Catalog:
    return Catalog()
