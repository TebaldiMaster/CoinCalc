"""Selective catalog updates, without network, display or signing key."""
import hashlib
import json
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "platforms" / "linux"))
from coincalc import catalog as module, native_core, payments, settings  # noqa: E402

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


class CatalogTest(unittest.TestCase):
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

        nubank = [r["rule_id"] for r in catalog.rules("BRL", "BR", "Mastercard", "Nubank", "nu")]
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
                       next_release({}, "2026.01.01-r1")):  # older
            get, _ = self.server(broken)
            try:
                self.assertFalse(module.catalog().update(get))
            except KeyError:
                pass
            self.assertEqual(module.catalog().current.version, before)
            self.assertEqual(self.restart().current.version, before)
        self.trust = False
        get, _ = self.server(files)
        self.assertFalse(module.catalog().update(get))

    def test_damaged_store_falls_back_to_the_app_copy_and_keeps_revocations(self):
        bundled = module.catalog().current.version
        get, _ = self.server(next_release(self.changed()))
        module.catalog().update(get)
        sha = module.catalog().current.files["taxes"][0]
        (settings.DATA_DIR / "catalog" / "files" / f"{sha}.json").write_text("{}")
        catalog = self.restart()
        self.assertEqual(catalog.current.version, bundled)
        self.assertEqual([r["target_id"] for r in catalog.revocations], ["x"])
        self.assertTrue(catalog.update(get))


if __name__ == "__main__":
    unittest.main()
