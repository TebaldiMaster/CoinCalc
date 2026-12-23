"""Card catalog: the copy inside the app, the newest verified download and the tariff applied to each card.

The Rust core decides what is valid. Files in the local store are named by their SHA-256, and
replacing `active.json` is what activates a download, so an interruption changes nothing.
That file also lists the previous downloads, which can be restored.
"""

import json
import os
import re
import threading
from datetime import date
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
COMMERCIAL = ("revision", "fx_model", "benefit", "valid_from", "valid_until", "scheduled_revisions", "history")


def on_day(rule, day):
    """The card rule or tax with the terms of that day. `change_seen` is the date of a change near it, if the issuer gave none."""
    history = rule.get("history") or []
    if not day or not history:
        return rule
    days = lambda end: (date.fromisoformat(day) - date.fromisoformat(end)).days
    near = lambda e: days(e["replaced_on"]) <= 31 and (day > e["last_seen"] if e.get("last_seen") else days(e["replaced_on"]) >= -31)
    seen = next((e["replaced_on"] for e in history if e.get("end_detected") and near(e)), "")
    entry = next((e for e in history if day < e["replaced_on"]), None)
    return rule | ({"confirmed_since": None} | entry if entry else {}) | {"change_seen": seen}


class _Package:
    def __init__(self, version="", digest="", files=None, content=None):
        self.version, self.digest = version, digest
        self.content = content or {}  # the manifest and its signatures, as published
        self.files = files or {}  # key -> (sha256, bytes, version of the last change)
        self.older: dict[str, dict] = {}  # key -> publication of a file that a selective download did not replace
        self.texts: dict[str, str] = {}
        self._parsed: dict = {}

    def json(self, key):
        if key not in self._parsed:
            self._parsed[key] = json.loads(self.texts.get(key, "{}"))
        return self._parsed[key]

    def rules(self, rule_ids):
        return {r["rule_id"]: r for key in self.files if key.startswith("currencies/")
                for r in self.json(key)["rules"] if r["rule_id"] in rule_ids}

    def terms(self, rule_ids):
        """These rules, as they are stored for the cards that use them."""
        return {i: {"version": self.files[f"currencies/{rule['billing_currency']}"][2], "rule": rule}
                for i, rule in self.rules(rule_ids).items()}

    def saved(self) -> dict:
        """The publication, and the earlier ones that signed the files it did not replace."""
        groups = []
        for key, content in self.older.items():
            group = next((g for g in groups if g["content"] == content), None)
            if not group:
                groups.append(group := {"content": content, "keys": []})
            group["keys"].append(key)
        return self.content | ({"older": groups} if groups else {})

    @property
    def date(self) -> str:
        return json.loads(self.content["manifest"])["generated_at"]

    @property
    def bundled(self) -> bool:
        return "signatures" not in self.content


def _newer(version, other):
    numbers = lambda text: [int(n) for n in re.findall(r"\d+", text)]
    return numbers(version) > numbers(other)


def _differ(rules) -> bool:
    return len({json.dumps([r.get(k) for k in (*COMMERCIAL[1:], "tax_rule_ids")], sort_keys=True) for r in rules}) > 1


def _accept(origin, installed, package, download=False):
    result = run(13, origin, installed.version, installed.digest, json.dumps(package))
    (status, *head), *files = (line.split("\t") for line in (result or "rejected\tinvalid").split("\n"))
    if status != "accepted":
        log_event("CATALOG_REJECTED", f"{origin}: {head[0]}")
        # An index older than the local one is not a failure of the server.
        if download and head[0] != "regressive":
            raise ValueError(f"Catalog rejected: {head[0]}")
        return None
    return _Package(*head, {key: (sha, int(size), version) for _, key, sha, size, version in files}, package)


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
        self._notified: list[str] = state.get("notified", [])  # incidents already shown

        self.current = _Package()
        self._bundled = _accept("bundled", self.current, {"manifest": _read(BUNDLED / "manifest.json")}) or _Package()
        if self._fill(self._bundled, lambda key: _read(BUNDLED / f"{key}.json")):
            self.current = self._bundled
        else:
            self._bundled.texts.clear()
        active = self._dir / "active.json"
        saved = _read_json(active)
        # Newest first. A package without a trusted signature is dropped.
        self._packages = [p for content in saved.get("packages", []) if (p := self._open(content))]
        after_app = lambda package: _accept("signed", self._bundled, package.content)
        # A download must be newer than this one, even while an older copy is in use.
        self._highest = self._packages[0] if self._packages and after_app(self._packages[0]) else self._bundled
        self._choice = ""  # digest of the download in use. Empty is the copy inside the app.
        chosen = next((p for p in self._packages if p.digest == saved.get("use")), None)
        # The copy in use could not be read. The app uses its own one until the person chooses.
        self.damaged = not self.current.texts or active.exists() and not chosen and (
            not saved or saved.get("use") != saved.get("app"))
        # An updated app replaces a download that is older than its own copy.
        if chosen and (saved.get("app") == self._bundled.digest or after_app(chosen)):
            self._choice = chosen.digest
            if self._fill(chosen):
                self.current = chosen
            else:
                self.damaged = True
        self._keep_revocations()

    def _open(self, saved):
        """A saved download. Every file comes from a publication with a trusted signature, or from the app."""
        package = _accept("signed", _Package(), {k: v for k, v in saved.items() if k != "older"})
        for group in saved.get("older", []) if package else ():
            content = group["content"]
            source = _accept("signed", _Package(), content) if "signatures" in content else self._bundled
            for key in group["keys"] if source else ():
                if key.startswith("currencies/") and key in source.files:
                    package.files[key], package.older[key] = source.files[key], content
        return package

    def _fill(self, package, fetch=lambda key: "", reuse=True):
        """Reads every file from a package in memory, the store or `fetch`. False if one is not valid.
        Without `reuse`, everything comes from `fetch`."""
        for key, (sha, size, _) in package.files.items():
            known = next((p for p in (self.current, self._bundled) if key in p.texts and p.files[key][0] == sha), None)
            if known and reuse:
                package.texts[key] = known.texts[key]
                continue
            stored = self._dir / "files" / f"{sha}.json"
            for read in (lambda: _read(stored) if reuse else "", lambda: fetch(key)):
                text = read()
                if text and run(14, sha, size, json.dumps(text)) == "1":
                    package.texts[key] = text
                    break
            else:
                log_event("CATALOG_REJECTED", f"file {key}")
                return False
        return True

    def _write_state(self, applied):
        with self._state_lock:
            _write(self._dir / "state.json", json.dumps({
                "applied": applied, "revocations": self.revocations, "notified": self._notified}))

    def _activate(self, package, packages):
        for key, (sha, *_) in package.files.items() if package is not self._bundled else ():
            stored = self._dir / "files" / f"{sha}.json"
            if _read(stored) != package.texts[key]:
                _write(stored, package.texts[key])
        _write(self._dir / "active.json", json.dumps({
            "use": package.digest, "app": self._bundled.digest, "packages": [p.saved() for p in packages]}))
        self._packages, self._choice, self.current = packages, package.digest, package
        self.damaged = False

    def _save_state(self):
        try:
            self._write_state(self.applied)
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

    def update(self, http_get, backups=3, ready=lambda: True, method="incremental", codes=()) -> bool:
        """Compares the published index and downloads what changed. True if the catalog changed.
        `method`: incremental gets the changed files, selective skips the currencies that are not in
        `codes` nor billed by a card already used, and full gets every file again.
        `backups` is how many previous downloads stay, besides the one in use and the copy inside the app.
        `ready` is called before the first change. If it returns False, nothing changes.
        Raises an exception if the answer cannot be used."""
        with self._lock:
            latest = f"{RELEASES}/latest/download"
            content = {"manifest": http_get(f"{latest}/manifest.json"),
                       "signatures": http_get(f"{latest}/manifest.sig.json")}
            package = _accept("signed", self._highest, content, download=True)
            # The newest one stays unused after a restore, but is downloaded again if it was in use and got damaged.
            damaged = package and package.digest == self._choice != self.current.digest
            if not package:
                return False
            used = {f"currencies/{code}" for code in (*codes, *(e["rule"]["billing_currency"] for e in self.applied.values()))}
            old = {key for key, file in package.files.items() if self.current.files.get(key, file)[0] != file[0]}
            skipped = {key for key in old if method == "selective" and key.startswith("currencies/") and key not in used}
            # The version in use can still have files that an earlier selective download skipped.
            incomplete = package.digest == self.current.digest and old - skipped
            if package.digest == self._highest.digest and not damaged and not incomplete:
                return False
            for key in skipped:
                package.files[key] = self.current.files[key]
                package.older[key] = self.current.older.get(key, self.current.content)
            folder = f"{RELEASES}/download/data-v{package.version}"
            if not self._fill(package, lambda key: http_get(f"{folder}/{key.replace('/', '-')}.json"), method != "full"):
                raise ValueError("Catalog rejected: file")
            previous = [p for p in self._packages if p.digest != package.digest and self._fill(p)][:backups]
            if not ready():
                return False
            self._activate(package, [package, *previous])
            self._highest = package
            self._keep_revocations()
            used = {sha for p in self._packages for sha, *_ in p.files.values()}
            for stored in (self._dir / "files").glob("*.json"):
                if stored.stem not in used:
                    stored.unlink(missing_ok=True)
            log_event("CATALOG_OK", package.version)
            return True

    def backups(self) -> list[_Package]:
        """The other copies that can be used, newest download first and then the copy inside the app."""
        copies = [p for p in self._packages if p.digest != self._bundled.digest and self._fill(p)]
        if self._bundled.texts:  # verified when the app started
            copies.append(self._bundled)
        return [p for p in copies if self.damaged or p.digest != self.current.digest]

    def restore(self, digest) -> bool:
        """Uses another copy until a newer catalog is published. False if that copy is not usable."""
        with self._lock:
            package = next((p for p in self.backups() if p.digest == digest), None)
            if not package:
                return False
            # No card stays with terms newer than this copy. Older ones still need authorization to change.
            newer = {i for i, entry in self.applied.items() if _newer(entry["version"], package.version)}
            applied = {i: e for i, e in self.applied.items() if i not in newer} | package.terms(newer)
            self._write_state(applied)
            self._activate(package, self._packages)
            self.applied = applied
            log_event("CATALOG_RESTORED", package.version)
            return True

    def cards(self, code, iso=""):
        """(network, issuer, rule) of the cards billed in this currency, with the terms applied to each one.
        An empty `iso` means every issuing country."""
        metadata = self.current.json("metadata")
        issuers = {i["issuer_id"]: i["brand_name"] for i in metadata.get("issuers", [])}
        networks = {n["network_id"]: n["display_name"] for n in metadata.get("networks", [])}
        rules = {r["rule_id"]: r for r in self.current.json(f"currencies/{code}").get("rules", [])}
        # A rule that left the catalog keeps the terms already applied.
        for rule_id, entry in self.applied.items():
            newest = rules.get(rule_id, entry["rule"])
            rules[rule_id] = newest | {key: entry["rule"].get(key) for key in COMMERCIAL}
        return [(networks.get(r["network_id"]), issuers.get(r["issuer_id"]), r) for r in rules.values()
                if r["billing_currency"] == code and iso in ("", r["market_iso"])]

    def products(self, code, iso, network, bank):
        """Product ID -> name, only if the terms change between the cards of this issuer."""
        found = [r for *card, r in self.cards(code, iso) if card == [network, bank]]
        return {r["product_id"]: r["product_name"] for r in found} if _differ(found) else {}

    def rules(self, code, iso, network, bank, product=None):
        """Rules of the selected card with the terms applied to it. Empty if unknown or if its products differ."""
        found = [r for *card, r in self.cards(code, iso) if card == [network, bank] and product in (None, "", r["product_id"])]
        if _differ(found):
            return []
        first_use = [r["rule_id"] for r in found if r["rule_id"] not in self.applied]
        if first_use:
            self.authorize(first_use)
        return found

    def pending(self, rule_ids) -> list[str]:
        """Rules whose newest terms are not the ones applied."""
        newest = self.current.rules(rule_ids)
        return [i for i, r in newest.items() if i in self.applied
                and any(r.get(k) != self.applied[i]["rule"].get(k) for k in COMMERCIAL)]

    def authorize(self, rule_ids) -> None:
        """Applies the newest downloaded terms to these cards only."""
        self.applied = self.applied | self.current.terms(rule_ids)
        self._save_state()

    def incident(self, rule_ids):
        """An incident of these rules that was not shown yet and needs a window, or None."""
        listed = {f"{i['incident_id']} {i['error_code']}": i for i in self.current.json("incidents").get("incidents", [])
                  if i["prompt_error_dialog"]}
        found = next((k for k, i in listed.items()
                      if k not in self._notified and set(rule_ids) & set(i["affected_rule_ids"])), None)
        # One that ended and comes back is shown again.
        notified = [k for k in self._notified if k in listed] + ([found] if found else [])
        if notified != self._notified:
            self._notified = notified
            self._save_state()
        return listed.get(found)

    def tax_terms(self, tax, day="") -> dict:
        """The tax with what is in force today or on an earlier `day`, or {} with nothing in force."""
        day = day or date.today().isoformat()  # shortcut: the day of the device, use the day of the country if a change matters by hours
        tax = on_day(tax, day)
        valid = [t for t in (tax, *(tax.get("scheduled_revisions") or [])) if (t["valid_from"] or "") <= day <= (t.get("valid_until") or "9999")]
        return tax | max(valid, key=lambda t: t["valid_from"] or "") if valid else {}

    def tax_origin(self, terms) -> tuple:
        """Sites that publish this tax, its first day in force and when the sites were checked."""
        checked = [s["last_verified_at"] for s in self.current.json("metadata").get("sources", []) if s["source_id"] in terms["source_ids"]]
        return self.source(terms), terms["valid_from"] or "", min(checked, default="")

    def taxes(self, day="") -> dict:
        """Name of each tax, in the language of its country, its code and its origin on that day."""
        return {r["tax_rule_id"]: (f"{r['tax_code']} ({r['name']})", r["tax_code"], self.tax_origin(self.tax_terms(r, day) or r))
                for r in self.current.json("taxes").get("rules", [])}

    def wise_tax(self, currency) -> dict:
        """The tax that Wise adds to its fee when this currency is sent, or {} without one in force."""
        today = date.today().isoformat()
        for tax in self.current.json("taxes").get("rules", []):
            # A currency code starts with the code of its country.
            if (tax["tax_rule_id"].endswith(".wise_fee") and tax["market_iso"] == currency[:2].upper() and tax["status"] == "active"
                    and not any(r["target_id"] == tax["tax_rule_id"] and r["revoked_from"] <= today for r in self.revocations)):
                return self.tax_terms(tax)
        return {}

    def wise_fee_tax(self, currency) -> str:
        """Percent of that tax, or ""."""
        return self.wise_tax(currency).get("rate_pct", "")

    def source(self, rule) -> str:
        """Sites where the terms of this card or tax are published."""
        sites = [s["domain"] for s in self.current.json("metadata").get("sources", [])
                 if s["source_id"] in rule["source_ids"]]
        return ", ".join(dict.fromkeys(site.removeprefix("www.") for site in sites))

    def purchase_data(self, rule, iso, day="") -> str:
        """What the core needs from the catalog to calculate a purchase, today or on an earlier `day`."""
        market = next((m for m in self.current.json("metadata").get("markets", []) if m["market_iso"] == iso), {})
        return json.dumps({
            "rule": rule, "tax_rule_ids": market.get("default_tax_rule_ids", []),
            "taxes": [on_day(t, day) for t in self.current.json("taxes").get("rules", [])], "revocations": self.revocations,
            "feeds": self.current.json("rates/latest").get("feeds", {})})


@lru_cache(maxsize=1)
def catalog() -> Catalog:
    return Catalog()
