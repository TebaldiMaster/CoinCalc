"""Selective catalog updates, without network, display or signing key."""
import hashlib
import json
import shutil
import socket
import ssl
import sys
import tempfile
import unittest
import urllib.error
from datetime import datetime
from pathlib import Path
from unittest.mock import patch

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "platforms" / "linux"))
from coincalc.taxes import add_fee_tax, get_wise_tax_info, wise_costs
from coincalc import catalog as module, native_core, payments, providers, settings, updates  # noqa: E402
from coincalc.i18n import tr  # noqa: E402

NUBANK = {"brand": "Mastercard", "bank": "Nubank", "product": "nu"}
INTER = {"brand": "Mastercard", "bank": "Inter"}


def next_release(changes, version="2099.01.01-r1"):
    """The bundled catalog with changed files, as the server would publish it."""
    manifest = json.loads((module.BUNDLED / "manifest.json").read_text(encoding="utf-8"))
    files = {}
    for key, content in changes.items():
        raw = json.dumps(content, ensure_ascii=False)
        files[f"{key.replace('/', '-')}.json"] = raw
        manifest["files"][key] |= {"bytes": len(raw.encode()), "version": version,
                                   "sha256": hashlib.sha256(raw.encode()).hexdigest()}
    manifest["catalog_version"] = version
    return files | {"manifest.json": json.dumps(manifest), "manifest.sig.json": "{}"}


class CatalogCase(unittest.TestCase):
    def setUp(self):
        self.folder = tempfile.TemporaryDirectory()
        self.addCleanup(self.folder.cleanup)
        settings.DATA_DIR = Path(self.folder.name)
        # The core tests cover signatures. Here every package counts as signed.
        self.trust = True
        module.run = lambda op, *fields: native_core.run(
            op, *(("bundled", *fields[1:]) if op == 13 and self.trust else fields))
        self.addCleanup(setattr, module, "run", native_core.run)
        self.restart()

    def restart(self):
        module.catalog.cache_clear()
        return module.catalog()

    def markup(self, card):
        """Percentage of the rule in use, or its mode."""
        rules, _ = payments.card_records("USD", "BRL", card)
        return rules and (rules[0]["fx_model"]["markup_pct"] or rules[0]["fx_model"]["markup_mode"])

    def tax(self, card):
        _, records = payments.card_records("USD", "BRL", card)
        return [r.split("\t")[2] for r in records if r.startswith("term\tbr.iof")]

    def changed(self):
        catalog = module.catalog()
        cards = json.loads(json.dumps(catalog.current.json("currencies/BRL")))
        for rule in cards["rules"]:
            if rule["issuer_id"] in ("br.nubank", "br.inter"):
                rule["fx_model"] |= {"markup_mode": "added", "markup_pct": "6.00"}
        taxes = json.loads(json.dumps(catalog.current.json("taxes")))
        next(t for t in taxes["rules"] if t["tax_rule_id"] == "br.iof.credit_intl")["rate_pct"] = "2.00"
        revoked = {"revocations": [
            {"target_type": "card_rule", "target_id": "x", "revoked_from": "2026-12-01", "source_ids": []}]}
        return {"currencies/BRL": cards, "taxes": taxes, "revocations": revoked}

    def server(self, files):
        requests = []

        def get(url):
            requests.append(url)
            return files[url.rsplit("/", 1)[1]]
        return get, requests


class CatalogTest(CatalogCase):
    def test_authorizing_one_card_keeps_the_other(self):
        self.assertEqual([self.markup(NUBANK), self.markup(INTER), self.tax(INTER)], ["4.00", "embedded", ["3.50"]])
        get, requests = self.server(next_release(self.changed()))
        self.assertTrue(module.catalog().update(get))
        self.assertEqual(len(requests), 5)  # the index, its signature and the three changed files

        for catalog in (module.catalog(), self.restart()):
            self.assertEqual(catalog.current.version, "2099.01.01-r1")
            # The terms of the cards stay, and the tax applies to both.
            self.assertEqual([self.markup(NUBANK), self.markup(INTER)], ["4.00", "embedded"])
            self.assertEqual([self.tax(NUBANK), self.tax(INTER)], [["2.00"], ["2.00"]])

        nubank = [r["rule_id"] for r in catalog.rules("BRL", "BR", "Mastercard", "Nubank", "br.nubank.gold")]
        inter = [r["rule_id"] for r in catalog.rules("BRL", "BR", "Mastercard", "Inter")]
        self.assertEqual(catalog.pending(nubank + inter), catalog.pending(inter + nubank))
        self.assertEqual(set(catalog.pending(nubank + inter)), set(nubank + inter))
        catalog.authorize(nubank)
        self.assertEqual(catalog.pending(nubank), [])
        self.restart()
        self.assertEqual([self.markup(NUBANK), self.markup(INTER)], ["6.00", "embedded"])
        module.catalog().authorize(inter)  # later, from the file already downloaded
        self.assertEqual(self.markup(INTER), "6.00")
        self.assertEqual(module.catalog().applied[inter[0]]["version"], "2099.01.01-r1")

        self.assertFalse(module.catalog().update(get))
        self.assertEqual(len(requests), 7)

    def test_bad_downloads_change_nothing(self):
        files = next_release(self.changed())
        before = module.catalog().current.version
        for broken in (files | {"taxes.json": files["taxes.json"] + " "},  # tampered
                       {k: v for k, v in files.items() if k != "taxes.json"},  # interrupted
                       files | {"manifest.json": "{"}):
            get, _ = self.server(broken)
            with self.assertRaises((KeyError, ValueError)):
                module.catalog().update(get)
            self.assertEqual(module.catalog().current.version, before)
            self.assertEqual(self.restart().current.version, before)
        # An older index is not a failure.
        self.assertFalse(module.catalog().update(self.server(next_release({}, "2026.01.01-r1"))[0]))
        self.trust = False
        get, _ = self.server(files)
        with self.assertRaises(ValueError):
            module.catalog().update(get)

    def test_damaged_store_falls_back_to_the_app_copy_and_keeps_revocations(self):
        bundled = module.catalog().current.version
        get, _ = self.server(next_release(self.changed()))
        module.catalog().update(get)
        sha = module.catalog().current.files["taxes"][0]
        (settings.DATA_DIR / "catalog" / "files" / f"{sha}.json").write_text("{}")
        catalog = self.restart()
        self.assertEqual(catalog.current.version, bundled)
        self.assertEqual([r["target_id"] for r in catalog.revocations], ["x"])
        self.assertTrue(catalog.damaged)
        self.assertTrue(catalog.update(get))
        self.assertFalse(catalog.damaged)

    def test_a_damaged_catalog_waits_for_the_choice(self):
        self.assertFalse(module.catalog().damaged)
        original = module.catalog().current.version
        for n in (1, 2):
            module.catalog().update(self.server(self.release(n, f"{n}.50"))[0])
        self.assertFalse(self.restart().damaged)
        folder = settings.DATA_DIR / "catalog"
        sha = module.catalog().current.files["currencies/BRL"][0]
        (folder / "files" / f"{sha}.json").write_text("{}")
        for _ in range(2):  # closing the window changes nothing
            self.assertTrue(self.restart().damaged)
            self.assertEqual(self.versions(), ["2099.01.01-r1", original])
        self.assertTrue(module.catalog().restore(module.catalog().backups()[1].digest))
        self.assertFalse(self.restart().damaged)
        (folder / "active.json").write_text("{")
        self.assertTrue(self.restart().damaged)
        self.assertEqual(self.versions(), [original])

    def test_an_incident_is_shown_once(self):
        rule = self.nubank()[0]
        incident = {"incident_id": "inc.card_rule.x", "error_code": "CC-DATA-010", "prompt_error_dialog": True,
                    "affected_rule_ids": [rule]}
        silent = incident | {"incident_id": "inc.y", "error_code": "CC-DATA-012", "prompt_error_dialog": False}
        for n, listed in ((1, [silent, incident]), (2, []), (3, [incident])):
            module.catalog().update(self.server(next_release({"incidents": {"incidents": listed}}, f"2099.01.01-r{n}"))[0])
            self.assertIsNone(module.catalog().incident(["other"]))
            self.assertEqual(module.catalog().incident([rule]), incident if listed else None)
            self.assertIsNone(self.restart().incident([rule]))

    def release(self, number, percent):
        """A signed release where Nubank charges this percentage."""
        cards = json.loads(json.dumps(module.catalog().current.json("currencies/BRL")))
        for rule in cards["rules"]:
            if rule["issuer_id"] == "br.nubank":
                rule["fx_model"]["markup_pct"] = percent
        changes = {"currencies/BRL": cards}
        if number == 2:
            changes["revocations"] = self.changed()["revocations"]
        return next_release(changes, f"2099.01.01-r{number}")

    def versions(self):
        return [p.version for p in module.catalog().backups()]

    def nubank(self):
        return [r["rule_id"] for r in module.catalog().rules("BRL", "BR", "Mastercard", "Nubank", "br.nubank.gold")]

    def test_restoring_a_copy(self):
        original = module.catalog().current.version
        self.assertEqual([self.markup(NUBANK), self.markup(INTER), self.versions()], ["4.00", "embedded", []])
        releases = {n: self.release(n, f"{n}.50") for n in range(1, 11)}
        for n in (1, 2, 3):
            self.assertTrue(module.catalog().update(self.server(releases[n])[0]))
        self.assertEqual(self.versions(), ["2099.01.01-r2", "2099.01.01-r1", original])
        module.catalog().authorize(self.nubank())
        self.assertEqual(self.markup(NUBANK), "3.50")
        inter = module.catalog().applied["br.inter.mastercard.gold.credit"]

        # Only looking at the copies changes nothing, and an unknown one is refused.
        before = [(p.name, p.read_bytes()) for p in (settings.DATA_DIR / "catalog").glob("*.json")]
        self.versions()
        self.assertFalse(module.catalog().restore("0" * 64))
        self.assertEqual(before, [(p.name, p.read_bytes()) for p in (settings.DATA_DIR / "catalog").glob("*.json")])

        self.assertTrue(module.catalog().restore(module.catalog().backups()[1].digest))
        for catalog in (module.catalog(), self.restart()):
            self.assertEqual([catalog.current.version, self.markup(NUBANK)], ["2099.01.01-r1", "1.50"])
            self.assertEqual(catalog.applied["br.inter.mastercard.gold.credit"], inter)
            self.assertEqual([r["target_id"] for r in catalog.revocations], ["x"])  # came in r2
            # The published r3 does not undo the choice, and r2 is still a regression.
            for n in (3, 2):
                self.assertFalse(catalog.update(self.server(releases[n])[0]))
        self.assertEqual(self.versions(), ["2099.01.01-r3", "2099.01.01-r2", original])

        # The copy inside the app is also a choice, and only something newer than r3 replaces it.
        self.assertTrue(module.catalog().restore(module.catalog().backups()[2].digest))
        self.assertEqual([self.restart().current.version, self.markup(NUBANK)], [original, "4.00"])
        self.assertFalse(module.catalog().update(self.server(releases[3])[0]))
        self.assertTrue(module.catalog().update(self.server(releases[10])[0]))  # r10 is newer than r3
        self.assertEqual(self.versions(), ["2099.01.01-r3", "2099.01.01-r2", "2099.01.01-r1", original])
        self.assertEqual(self.markup(NUBANK), "4.00")  # the new terms wait for authorization

    def test_unusable_copies_are_not_listed(self):
        original = module.catalog().current.version
        for n in (1, 2, 3, 4, 5):
            module.catalog().update(self.server(self.release(n, f"{n}.50"))[0])
        self.assertEqual(self.versions(), [*(f"2099.01.01-r{n}" for n in (4, 3, 2)), original])
        kept = {sha for p in module.catalog()._packages for sha, *_ in p.files.values()}
        folder = settings.DATA_DIR / "catalog" / "files"
        self.assertLessEqual({f.stem for f in folder.iterdir()}, kept)

        damaged = module.catalog().backups()[0]
        (folder / f"{damaged.files['currencies/BRL'][0]}.json").write_text("{}")
        self.restart()
        self.assertEqual(self.versions(), ["2099.01.01-r3", "2099.01.01-r2", original])
        self.assertFalse(module.catalog().restore(damaged.digest))
        self.trust = False  # signatures that the core does not accept
        self.assertEqual([self.restart().current.version, self.versions()], [original, [original]])  # waits for the choice

    def test_failed_write_keeps_the_copy_in_use(self):
        module.catalog().update(self.server(self.release(1, "1.50"))[0])
        module.catalog().authorize(self.nubank())
        write = module._write

        def full_disk(path, text):
            if path.name == "active.json":
                raise OSError("disk full")
            write(path, text)
        module._write = full_disk
        self.addCleanup(setattr, module, "_write", write)
        with self.assertRaises(OSError):
            module.catalog().restore(module.catalog().backups()[0].digest)
        self.assertEqual([module.catalog().current.version, self.markup(NUBANK)], ["2099.01.01-r1", "1.50"])
        self.assertEqual(self.restart().current.version, "2099.01.01-r1")

    def test_an_updated_app_replaces_an_older_download(self):
        module.catalog().update(self.server(self.release(1, "1.50"))[0])
        app = settings.DATA_DIR / "app"
        shutil.copytree(module.BUNDLED, app)
        manifest = json.loads((app / "manifest.json").read_text()) | {"catalog_version": "2100.01.01-r1"}
        (app / "manifest.json").write_text(json.dumps(manifest))
        self.addCleanup(setattr, module, "BUNDLED", module.BUNDLED)
        module.BUNDLED = app
        self.assertEqual([self.restart().current.version, self.versions()], ["2100.01.01-r1", ["2099.01.01-r1"]])
        # The person can still go back, and that lasts until the next app update.
        self.assertTrue(module.catalog().restore(module.catalog().backups()[0].digest))
        self.assertEqual(self.restart().current.version, "2099.01.01-r1")


class SelectionTest(CatalogCase):
    def test_lists_come_from_the_catalog(self):
        brazil = payments.issuers("BRL", "BR", "Mastercard")
        self.assertEqual(brazil[0], "Nubank")
        self.assertIn("C6 Bank", brazil)
        self.assertNotIn("Itaú", brazil)  # no known tariff
        self.assertNotIn("Nubank", payments.issuers("BRL", "BR", "Visa"))
        self.assertIn("Mercado Pago", payments.issuers("BRL", "BR", "Visa"))
        self.assertNotIn("JCB", payments.networks("BRL", "BR"))
        self.assertIn("Elo", payments.networks("BRL", "BR"))
        for code, countries in payments.MARKETS.items():
            for iso in countries:
                for network in payments.networks(code, iso):
                    self.assertTrue(payments.issuers(code, iso, network), (code, iso, network))

    def test_card_menu_only_when_terms_differ(self):
        products = module.catalog().products
        self.assertIn("br.nubank.ultravioleta_black", products("BRL", "BR", "Mastercard", "Nubank"))
        self.assertEqual(products("BRL", "BR", "Mastercard", "Inter"), {})
        self.assertEqual(self.markup({"bank": "Nubank"}), [])
        self.assertEqual(self.markup({"bank": "Nubank", "product": "br.nubank.ultravioleta_black"}), "3.50")

    def test_old_preferences(self):
        self.assertEqual(payments.selected("BRL", NUBANK)["product"], "br.nubank.gold")
        self.assertEqual(self.markup(NUBANK), "4.00")
        self.assertEqual(payments.selected("USD", {"brand": "Visa", "bank": "Chase", "product": "sapphire"})["country"], "US")
        # What was typed goes to the key of each card. An issuer without a known tariff becomes "other".
        cards = {"BRL": {"bank": "Itaú", "spread": "5"}, "USD": {"bank": "Itaú", "fallback": "ask"},
                 "GBP": {"brand": "Mastercard", "country": "GB", "fallback": "wait"}}
        saved = {}
        payments.migrate(cards, saved)
        self.assertEqual(saved, {"BRL/BR/Mastercard/other/": {"spread": "5"},
                                 "GBP/GB/Mastercard//": {"fallback": "wait"}})
        self.assertEqual(cards["BRL"], {"bank": "other"})
        self.assertEqual(cards["USD"], {"bank": "Itaú"})
        payments.migrate(cards, saved)
        self.assertEqual(len(saved), 2)
        self.assertEqual(payments.selected("BRL", {"bank": "Itaú"})["bank"], "")
        self.assertEqual(payments.selected("BRL", {"brand": "JCB"})["brand"], "Mastercard")

    def test_country_is_not_guessed(self):
        self.assertEqual(payments.selected("EUR", {})["country"], "")
        self.assertEqual(payments.selected("BRL", {})["country"], "BR")
        self.assertEqual(payments.issuers("EUR", "", "Mastercard"), [])
        cost = payments.card_cost("USD", "EUR", "100", 1, 1, 2, 0.9, "ecb", "2026-12-22", {})
        self.assertEqual((cost.status, cost.display), ("subtotal", "90.00"))
        self.assertEqual(cost.legend("en", "subtotal"), "subtotal")

    def test_help_shows_the_result_of_the_core(self):
        # The same text is expected in the tests of the other apps.
        card = {"bank": "Nubank", "product": "br.nubank.ultravioleta_black"}
        saved = {payments.card_id("BRL", card): {"rate": "5.5", "pair": "USD"}}
        cost = payments.card_cost("USD", "BRL", "1000", 1, 1, 2, 5.6, "erapi", "2026-12-22", card, saved=saved)
        self.assertEqual(cost.explain("pt_BR", str, str, "total").split("\n\n")[:10], [
            "Mastercard · BR · Nubank · Ultravioleta Black",
            "Preço · 1,000.00 USD",
            "Cotação informada · 1 USD = 5.5 BRL",
            "COT · Valor convertido pela cotação · 5,500.00 BRL",
            "ACR · Acréscimo · 3.5% sobre o valor convertido (5,500.00 BRL) · 192.50 BRL · taxa armazenada",
            "IOF (Imposto sobre Operações Financeiras) · 3.5% sobre o valor convertido com acréscimo (5,692.50 BRL) · 199.24 BRL · taxa armazenada",
            "Cálculo · COT 5,500.00 + ACR 192.50 + IOF 199.24 = 5,891.74 BRL",
            "Benefício: imposto devolvido depois pelo emissor · 199.24 BRL",
            "Valor líquido após a devolução · 5,692.50 BRL",
            "total",
        ])
        self.assertEqual(cost.legend("pt_BR", "total"), "COT 5,500.00 + ACR 192.50 + IOF 199.24")
        self.assertIn("Fonte do imposto · IOF · legis.senado.gov.br · vigente desde 2025-05-23 · conferida em 2026-12-21", cost.explain("pt_BR", str, str, ""))
        zero = payments.card_cost("USD", "BRL", "1000", 1, 1, 2, 5.6, "erapi", "2026-12-22", card, saved={payments.card_id("BRL", card): {"rate": "5.5", "pair": "USD", "tax": "1"}})
        self.assertNotIn("Fonte do imposto", zero.explain("pt_BR", str, str, ""))  # a typed tax has no stored source
        # The two parts are known only where CoinCalc added the tax to the fee. The rest of the time Wise gives one sum.
        php = wise_costs("PHP", "USD", 2000, 0.0162, {"send": 2000, "fee": 24.7968, "fee_pct": 1.24, "effective_rate": 0.0162 * (1 - 24.7968 / 2000)}, "pt_BR", "")[1]
        for text in ["Tarifa da Wise · 22.14 PHP", "VAT · 12% sobre a tarifa da Wise (22.14 PHP) · 2.66 PHP · taxa armazenada", "Cálculo · (2,000.00 - 24.80) PHP × 0.0162 ≈ 32.00 USD", "Fonte do imposto · VAT · wise.com · conferida em 2026-12-22"]:
            self.assertIn(text, php)
        info = {"send": 1000, "fee_pct": 4.511, "effective_rate": 0.16897559}
        line, details = wise_costs("BRL", "USD", 250, 0.176958, info, "pt_BR", "")
        reported = wise_costs("BRL", "USD", 1000, 0.176958, info | {"fee": 45.14}, "pt_BR", "")[0]
        self.assertIn("-45.14 BRL", reported)
        self.assertEqual(line, "Taxas da Wise + IOF: -11.28 BRL / -2.00 USD (-4.51%)")
        self.assertNotIn("Tarifa da Wise", details)
        self.assertIn("Cálculo · (250.00 - 11.28) BRL × 0.176958 ≈ 42.24 USD", details)
        self.assertIn("Estimativa proporcional à dedução que a Wise informou para 1,000.00 BRL.", details)
        for lang in payments.LANGS:  # a missing translation returns the key
            for text in (cost.explain(lang, str, str, ""), wise_costs("BRL", "USD", 1000, 0.176958, info, lang, "")[1]):
                self.assertNotRegex(text, r"\b(cost|card|wise)_")

    def test_an_earlier_purchase_never_uses_the_quotes_of_today(self):
        card = {"country": "BR", "brand": "Mastercard", "bank": "Nubank", "product": "br.nubank.gold"}
        def cost(day, ptax, rate=None, prefs=card, base="USD", code="BRL", source="yahoo"):
            return payments.card_cost(base, code, "100", 1, 1, 2, rate, source, day, prefs, ptax, day=day)

        ptax = lambda rate, date: {"rates": {"BRL": rate}, "updated_at": f"{date} 13:00:00"}
        past = cost("2026-02-17", ptax(5, "2026-02-13"))  # Carnival: the last closing before it
        self.assertEqual((past.status, past.official_date[:10]), ("total", "2026-02-13"))
        self.assertNotIn(tr("en", "card_day_costs"), past.explain("en", str, str, ""))  # an archived copy confirms it since 2024-12-10
        self.assertIn(tr("en", "card_day_costs"), cost("2024-12-09", ptax(5, "2024-12-09")).explain("en", str, str, ""))
        for quote in (None, ptax(5, "2026-12-21"), ptax(5, "2026-01-05")):  # none, later, and too old
            missing = cost("2026-02-17", quote)
            self.assertIsNone(missing.display)
            self.assertEqual(missing.notice("en", False, str), tr("en", "card_no_day"))
        unknown = cost("2026-02-17", None, prefs={})  # no card and no quote
        self.assertIn(tr("en", "card_no_day"), unknown.explain("en", str, str, unknown.notice("en", False, str)))
        # Each purchase pays the IOF of its date. The catalog starts on 2022-07-29.
        for day, percent in (("2022-07-28", None), ("2022-12-30", "6.38"), ("2023-01-03", "5.38"), ("2024-06-03", "4.38"),
                             ("2025-05-22", "3.38"), ("2025-05-23", "3.50"), ("2026-02-13", "3.50")):
            quote = cost(day, ptax(5, day))
            self.assertEqual((quote.status, float(quote.rows("tax")[0][1] or 0)), ("total" if percent else "subtotal", float(percent or 0)), day)
        self.assertNotIn(tr("en", "card_day_costs"), cost("", ptax(5, "2026-12-21")).explain("en", str, str, ""))
        euro = next(r for r in module.catalog().current.json("currencies/EUR")["rules"]
                    if r["fx_model"]["base_rate_kind"] == "central_bank_ecb")
        name = next(n for n, b, r in module.catalog().cards("EUR", euro["market_iso"]) if r["rule_id"] == euro["rule_id"])
        bank = next(b for n, b, r in module.catalog().cards("EUR", euro["market_iso"]) if r["rule_id"] == euro["rule_id"])
        prefs = {"country": euro["market_iso"], "brand": name, "bank": bank, "product": euro["product_id"]}
        self.assertEqual(cost("2026-02-17", None, 0.8, prefs, "USD", "EUR", "frankfurter").official_date, "2026-02-17")

    def test_an_earlier_purchase_uses_the_tariff_of_its_date(self):
        card = {"country": "BR", "brand": "Mastercard", "bank": "Nubank", "product": "br.nubank.gold"}
        rule = module.catalog().rules("BRL", "BR", "Mastercard", "Nubank", "br.nubank.gold")[0]
        rule = next(r for r in module.catalog().current.json("currencies/BRL")["rules"] if r["rule_id"] == rule["rule_id"])
        self.addCleanup(module.catalog.cache_clear)
        rule["history"] = [{k: rule[k] for k in ("revision", "fx_model", "benefit", "valid_from", "scheduled_revisions")}
                           | {"verified_at": "2026-01-01", "replaced_on": "2026-06-10", "end_detected": True, "last_seen": "2026-05-20"}]
        rule |= {"confirmed_since": "2026-06-20", "fx_model": rule["fx_model"] | {"markup_pct": "9"}, "valid_from": "2026-06-10", "revision": 2}
        def cost(day):
            return payments.card_cost("USD", "BRL", "100", 1, 1, 2, None, "", "", card,
                                      {"rates": {"BRL": 5}, "updated_at": f"{day or datetime.now().date()} 13:00:00"}, day=day)
        costs, change = tr("en", "card_day_costs"), "changed around 2026-06-10"
        for day, percent, unsure, near in (("2025-12-30", 4, True, False), ("2026-02-13", 4, False, False), ("2026-05-20", 4, False, False), ("2026-06-09", 4, False, True),
                                           ("2026-06-10", 9, True, True), ("2026-06-20", 9, False, True), ("2026-12-01", 9, False, False), ("", 9, False, False)):
            quote = cost(day)
            text = quote.explain("en", str, str, "")
            self.assertEqual((float(quote.rows("markup")[0][1]), costs in text, change in text), (percent, unsure, near), day)

    def test_rate_of_a_day(self):
        point = lambda day, value: providers.HistoryPoint(int(datetime.fromisoformat(day).timestamp()), day, value)
        answers = {"BRL": [point("2026-02-12", 4), point("2026-02-13", 5), point("2026-02-18", 6)], "ARS": [point("2026-01-20", 9)]}
        with patch.object(providers, "fetch_history", lambda name, base, target, *_: answers.get(target, [])):
            self.assertEqual(providers.fetch_day_rates("erapi", "USD", ["BRL", "ARS", "CLP"], "2026-02-17", True),
                             {"BRL": (5, "2026-02-13", "frankfurter")})
            self.assertEqual(providers.fetch_day_rates("erapi", "USD", ["BRL"], "2026-02-17", False), {})

    def test_taxes_on_the_wise_fee_come_from_the_catalog(self):
        for base, target, tax in (
            ("BRL", "USD", "IOF"),
            ("USD", "BRL", "IOF"),
            ("AED", "USD", "VAT"),
            ("USD", "AED", ""),
            ("MXN", "USD", "IVA"),
            ("USD", "MXN", ""),
            ("INR", "USD", "GST"),
            ("USD", "INR", ""),
            ("MXN", "BRL", "IVA"),
            ("PHP", "USD", "VAT"),
            ("USD", "PHP", ""),
            ("TRY", "USD", ""),
            ("USD", "EUR", ""),
        ):  # the same table is in the tests of the other apps
            self.assertEqual(get_wise_tax_info(base, target, "en").short_tag, "Wise fees" + (f" + {tax}" if tax else ""))
        # Wise publishes 22.14 + 2.66 of VAT for 2,000 PHP; its quote has only 22.14.
        self.assertEqual([round(x, 2) for x in add_fee_tax("PHP", 22.14, 1977.86, 1)], [24.8, 1975.2])
        self.assertEqual(add_fee_tax("BRL", 45.11, 168.86, 0.17), (45.11, 168.86))
        self.assertEqual([module.catalog().wise_fee_tax(c) for c in ("AED", "INR", "MXN", "PHP", "BRL", "USD", "EUR")],
                         ["5.00", "18.00", "16.00", "12.00", "", "", ""])

        copy = module.catalog()
        tax = next(t for t in copy.current.json("taxes")["rules"] if t["tax_rule_id"] == "ph.vat.wise_fee")
        for change, expected in (
            ({"rate_pct": "13.00"}, "13.00"),
            ({"scheduled_revisions": [{"rate_pct": "14.00", "valid_from": "2020-01-01"}]}, "14.00"),
            ({"scheduled_revisions": [{"rate_pct": "14.00", "valid_from": "2999-01-01"}]}, "12.00"),
            ({"valid_until": "2020-01-01"}, ""), ({"status": "revoked"}, ""),
        ):
            with self.subTest(change):
                copy.current.json = lambda key: {"rules": [tax | change]}
                self.assertEqual(copy.wise_fee_tax("PHP"), expected)
        # Without a tax in force, its name is not shown either.
        self.assertEqual(get_wise_tax_info("PHP", "USD", "en").short_tag, "Wise fees")
        copy.current.json = lambda key: {"rules": [tax]}
        copy.revocations = [{"target_id": "ph.vat.wise_fee", "revoked_from": "2020-01-01"}]
        self.assertEqual(copy.wise_fee_tax("PHP"), "")

    def test_choice_keeps_what_is_compatible(self):
        card = payments.choose("BRL", {"bank": "Santander"}, "brand", "Visa")
        self.assertEqual(card, {"country": "BR", "brand": "Visa", "bank": "Santander"})
        self.assertNotIn("bank", payments.choose("BRL", NUBANK, "brand", "Visa"))
        portugal = payments.choose("EUR", {}, "country", "PT")
        self.assertEqual(portugal, {"country": "PT", "brand": "Mastercard"})
        self.assertNotIn("bank", payments.choose("EUR", {"country": "ES", "bank": "Santander"}, "country", "PT"))
        self.assertEqual(payments.choose("RUB", {}, "bank", "other")["bank"], "other")  # country without data


class PreferenceTest(CatalogCase):
    def test_the_most_specific_choice_wins(self):
        saved, gold = {}, payments.card_id("BRL", NUBANK)
        value = lambda *scopes: payments.preference(saved, "update", *scopes)
        self.assertEqual(gold, "BRL/BR/Mastercard/br.nubank/br.nubank.gold")
        self.assertEqual(value(gold, "BRL"), ("always", ""))
        payments.set_preference(saved, "", "update", "click")
        payments.set_preference(saved, "BRL", "update", "ask")
        # A card never selected before already follows its currency.
        self.assertEqual(value(payments.card_id("BRL", INTER), "BRL"), ("ask", "BRL"))
        self.assertEqual(value(payments.card_id("EUR", {}), "EUR"), ("click", ""))
        payments.set_preference(saved, gold, "update", "always")
        self.assertEqual(value(gold, "BRL"), ("always", gold))
        payments.set_preference(saved, gold, "update", "")  # inherits again
        self.assertEqual(value(gold, "BRL"), ("ask", "BRL"))
        saved["BRL"]["update"] = "unknown"
        self.assertEqual(value(gold, "BRL"), ("click", ""))

    def test_costs_belong_to_one_card(self):
        gold = payments.card_id("BRL", NUBANK)
        saved = {gold: {"spread": "9", "rate": "7", "pair": "EUR"}, "BRL": {"fallback": "always"}}
        total = lambda card, base="USD", **days: payments.card_cost(
            base, "BRL", "100", 1, 1, 2, 5.0, "ecb", "2026-12-22", card, None, saved, **days)
        self.assertEqual(total(NUBANK).rows("markup")[0][1], "9")
        self.assertEqual(total(NUBANK, "EUR").rows("rate")[0][0], "manual")
        self.assertNotEqual(total(NUBANK).rows("rate")[0][0], "manual")  # typed for purchases in EUR
        black = NUBANK | {"product": "br.nubank.ultravioleta_black"}
        self.assertEqual(total(black).rows("markup")[0][1], "3.5")
        saved[gold]["fallback"] = "wait"
        reference = lambda card: [r[-1] for r in payments.card_records("USD", "BRL", card, saved)[1]
                                  if r.startswith("validity")]
        self.assertEqual([reference(NUBANK), reference(black)], [["0"], ["1"]])

    def test_deadlines_are_independent(self):
        _, records = payments.card_records("USD", "BRL", NUBANK, {}, 7, 5)
        self.assertTrue(any(r.startswith("validity\t") and r.endswith("\t5\t0") for r in records))
        self.assertTrue(any(r.startswith("terms\t") and r.endswith("\t7") for r in records))

    def test_number_of_copies(self):
        for n in (1, 2, 3):
            module.catalog().update(self.server(next_release({}, f"2099.01.01-r{n}"))[0], 1)
        self.assertEqual([p.version for p in module.catalog().backups()][:-1], ["2099.01.01-r2"])
        module.catalog().update(self.server(next_release({}, "2099.01.01-r4"))[0], 0)
        self.assertEqual(len(module.catalog().backups()), 1)  # the copy inside the app always stays

    def test_download_methods(self):
        def release(n):
            files = {}
            for code in ("BRL", "USD"):
                files[f"currencies/{code}"] = cards = json.loads((module.BUNDLED / f"currencies/{code}.json").read_text())
                for rule in cards["rules"]:
                    rule["revision"] = 100 + n
            return next_release(files, f"2099.01.01-r{n}")

        def update(n, method, *codes):
            get, requests = self.server(release(n))
            changed = module.catalog().update(get, method=method, codes=codes)
            return changed, sorted(url.rsplit("/", 1)[1] for url in requests[2:])

        def seen():
            catalog = module.catalog()
            return [catalog.current.json(f"currencies/{c}")["rules"][0]["revision"] for c in ("BRL", "USD")]

        bundled = seen()
        self.assertEqual(update(1, "selective", "BRL"), (True, ["currencies-BRL.json"]))
        self.restart()
        self.assertEqual((seen(), module.catalog().damaged), ([101, bundled[1]], False))
        self.assertEqual(update(1, "selective", "BRL"), (False, []))
        self.assertEqual(update(1, "selective", "USD"), (True, ["currencies-USD.json"]))  # another currency came into use
        self.assertEqual(seen(), [101, 101])
        self.assertEqual(update(2, "selective", "USD"), (True, ["currencies-USD.json"]))
        self.markup(NUBANK)  # its currency is in use from now on, with the older terms
        applied = module.catalog().applied
        self.assertEqual({e["version"] for e in applied.values()}, {"2099.01.01-r1"})
        self.restart()
        self.assertEqual((seen(), module.catalog().applied), ([101, 102], applied))
        self.assertEqual(update(2, "incremental"), (True, ["currencies-BRL.json"]))  # completes the same version
        self.assertEqual((seen(), module.catalog().applied), ([102, 102], applied))
        self.assertTrue(module.catalog().pending(applied))
        self.assertEqual(update(3, "selective"), (True, ["currencies-BRL.json"]))
        copies = module.catalog().backups()
        self.assertEqual([p.version for p in copies], ["2099.01.01-r2", "2099.01.01-r1", module.catalog()._bundled.version])
        self.assertTrue(module.catalog().restore(copies[1].digest))
        self.restart()
        self.assertEqual((seen(), module.catalog().damaged), ([101, 101], False))
        self.assertEqual(update(3, "incremental"), (False, []))  # the restored copy stays

    def test_full_download_gets_every_file(self):
        files = next_release({})
        for key in module.catalog().current.files:
            files[f"{key.replace('/', '-')}.json"] = module.catalog().current.texts[key]
        get, requests = self.server(files)
        self.assertTrue(module.catalog().update(get, method="full"))
        self.assertEqual(len(requests), 2 + len(module.catalog().current.files))
        self.assertFalse(module.catalog().update(get, method="full"))

    def test_older_file_needs_a_trusted_publication(self):
        module.catalog().update(self.server(next_release(self.changed()))[0], method="selective", codes=["USD"])
        path = settings.DATA_DIR / "catalog" / "active.json"
        saved = json.loads(path.read_text())
        group = saved["packages"][0]["older"][0]
        self.assertEqual(group["keys"], ["currencies/BRL"])
        forged = json.loads(group["content"]["manifest"]) | {"catalog_version": "bad"}
        group["content"] = {"manifest": json.dumps(forged), "signatures": "{}"}
        path.write_text(json.dumps(saved))
        self.trust = False
        self.assertTrue(self.restart().current.bundled)

    def test_the_amount_goes_to_wise_only_with_permission(self):
        s = settings.AppSettings(wise_with_tax=True)
        self.assertEqual([s.shares_amount(False), s.shares_amount(True)], [True, False])
        s.wise_share = "never"
        self.assertFalse(s.shares_amount(False) or s.asks_to_share(False))
        s.wise_share = "ask"
        self.assertEqual([s.shares_amount(False), s.asks_to_share(False), s.asks_to_share(True)], [False, True, False])
        s.wise_consent = False
        self.assertFalse(s.shares_amount(False) or s.asks_to_share(False))
        s.wise_consent = True
        self.assertTrue(s.shares_amount(False))
        settings.SETTINGS_FILE = settings.DATA_DIR / "settings.json"
        s.save()
        self.assertTrue(settings.AppSettings.load().asks_to_share(False))  # asks again in another session


class UpdateTest(CatalogCase):
    def request(self, *codes_and_prefs, **options):
        cards = dict(codes_and_prefs)
        return updates.Update(tariffs=True, cards=[updates.card_in_use(c, cards) for c in cards], **options), cards

    def run_update(self, request, files, jobs={}):
        get, requests = self.server(files)
        update = lambda checked, ready: module.catalog().update(checked(get), 3, ready)
        return request.run(jobs, update), requests

    def test_when_to_update(self):
        modes = {"rates": "always", "BRL": "click", "EUR": "ask"}
        self.assertEqual(updates.plan("open", modes), (["rates"], []))
        for event in ("select", "refresh"):
            self.assertEqual(updates.plan(event, modes), (["rates", "BRL"], ["EUR"]))

    def test_only_a_complete_card_is_updated(self):
        card = lambda prefs: updates.card_in_use("BRL", {"BRL": prefs})
        self.assertEqual(card(NUBANK).label, "BRL · Nubank · Gold")
        self.assertEqual([card({}), card({"bank": "other"}), card({"bank": "Nubank"})], [None] * 3)
        saved = {"BRL": {"update": "ask"}, card(NUBANK).id: {"update": "always"}}
        self.assertEqual([card(NUBANK).mode(saved), card(INTER).mode(saved)], ["always", "ask"])

    def test_only_the_chosen_card_changes(self):
        before = self.markup(INTER), self.markup(NUBANK)
        request, cards = self.request(("BRL", NUBANK))
        results, requests = self.run_update(request, next_release(self.changed()))
        self.assertEqual(results["tariffs"], (True, None))
        self.assertEqual(sum("BRL" in url for url in requests), 1)
        self.assertEqual(self.markup(NUBANK), before[1])  # nothing before the answer is applied
        updates.authorize_cards(request.cards, cards | {"BRL": INTER})
        self.assertEqual(self.markup(NUBANK), before[1])  # the selection changed meanwhile
        updates.authorize_cards(request.cards, cards)
        self.assertEqual((self.markup(INTER), self.markup(NUBANK)), (before[0], "6.00"))

    def test_cancelling_changes_nothing(self):
        version = module.catalog().current.version
        request, _ = self.request(("BRL", NUBANK))
        # Cancelled while the last answer arrives, after the whole catalog was downloaded.
        results, _ = self.run_update(request, next_release(self.changed()), {"rates": request.cancel})
        self.assertIsNone(results)
        self.assertEqual(module.catalog().current.version, version)
        self.assertEqual(self.restart().current.version, version)
        request, _ = self.request(("BRL", NUBANK))
        request.cancel()
        results, requests = self.run_update(request, next_release(self.changed()))
        self.assertEqual((results, requests), (None, []))
        request, _ = self.request(("BRL", NUBANK))
        results, _ = self.run_update(request, next_release(self.changed()))
        self.assertFalse(request.cancel())  # too late

    def test_equivalent_requests_are_joined(self):
        old, _ = self.request(("BRL", NUBANK), user=False)
        new, _ = self.request(("BRL", INTER))
        self.assertTrue(new.replaces(old))
        self.assertEqual([c.prefs for c in new.cards], [INTER])  # the newest choice of each currency
        self.assertIsNone(self.run_update(old, {})[0])
        self.assertFalse(updates.Update(rates=True).replaces(new))
        quotes = updates.Update(rates=True, tariffs=True)
        self.assertTrue(quotes.replaces(new))
        self.assertEqual(len(quotes.cards), 1)

    def test_a_failure_does_not_stop_the_other_answers(self):
        request, _ = self.request(("BRL", NUBANK))
        results, _ = self.run_update(request, {}, {"rates": lambda: 5, "official": lambda: 1 / 0})
        self.assertEqual(results["rates"], (5, None))
        self.assertTrue(results["tariffs"][1] and results["official"][1])

    def test_causes_of_a_failure(self):
        unreachable = urllib.error.URLError(socket.gaierror(-2, "Name or service not known"))
        for error in (unreachable, TimeoutError(), ConnectionResetError()):
            self.assertEqual(updates.failure_kind(error), "offline")
        for error in (urllib.error.HTTPError("https://x", 404, "Not Found", {}, None), json.JSONDecodeError("", "", 0),
                      urllib.error.URLError(ssl.SSLCertVerificationError(1, "self-signed")), KeyError("rates")):
            self.assertEqual(updates.failure_kind(error), "invalid")


if __name__ == "__main__":
    unittest.main()
