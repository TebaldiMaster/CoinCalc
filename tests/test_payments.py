import unittest

from coincalc.payments import MARKETS, card_cost, country, issuers
from coincalc.updater import select_release


class PaymentTest(unittest.TestCase):
    def setUp(self):
        self.card = dict(country="BR", brand="Mastercard", bank="Nubank", product="nu", pair="USD", rate="5")

    def test_markup_and_tax(self):
        quote = card_cost("USD", "BRL", 6, self.card)
        self.assertAlmostEqual(20 * quote.factor, 107.64)
        self.assertAlmostEqual(215.28 / quote.factor, 40)
        self.assertIn("3.64 BRL", quote.explain(20, "BRL", "pt_BR", "Wise")[1])
        self.card.update(spread="0", rate="5,20")
        self.assertAlmostEqual(20 * card_cost("USD", "BRL", 6, self.card).factor, 107.64)

    def test_no_cross_pair_or_cross_brand_fees(self):
        self.assertEqual(card_cost("GBP", "BRL", 7, self.card).rate, 7)
        self.card.update(brand="Visa")
        self.assertIsNone(card_cost("USD", "BRL", 6, self.card).markup)
        self.assertIsNone(card_cost("USD", "BTC", 6, self.card))
        self.assertEqual(card_cost("BRL", "BRL", 3, self.card).factor, 1)
        self.assertIsNone(card_cost("EUR", "BRL", None, self.card))

    def test_market_choice(self):
        self.assertEqual(len(MARKETS), 38)
        self.assertEqual(sum(map(len, MARKETS.values())), 62)
        self.assertNotIn("Nubank", issuers("BRL", "BR", "Visa"))
        self.assertEqual(country("EUR", {"country": "PT"}), "PT")
        self.assertNotEqual(country("EUR", {"country": "BR"}), "BR")
        q = card_cost("USD", "EUR", 0.9, {})
        self.assertIsNone(q.tax)
        self.assertIn("Subtotal", q.explain(20, "EUR", "en", "Wise")[0])

    def test_channel_and_platform(self):
        def item(tag, exp):
            return dict(tag_name=tag, prerelease=exp, html_url="https://github.com/TebaldiMaster/CoinCalc/releases/tag/"+tag)
        releases = [item("windows-v9.0", True), item("ios-v10.0", False), item("v2.0", False)]
        current = [item("windows-v0.5.2.1-r2", True)]
        self.assertEqual(select_release(current, "both", "source", "windows").status, "up_to_date")
        current.append(item("windows-v0.5.2.1-r3", True))
        self.assertEqual(select_release(current, "both", "source", "windows").latest_version, "windows-v0.5.2.1-r3")
        both = select_release(releases, "both", "source", "windows")
        self.assertEqual(both.latest_version, "v2.0")
        self.assertEqual(both.alternate.latest_version, "windows-v9.0")
        self.assertEqual(select_release(releases, "exp", "source", "linux").status, "up_to_date")
        self.assertIsNone(select_release(releases, "stable", "source", "windows").alternate)
