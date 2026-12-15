"""Unit tests for CoinCalc core logic."""

import unittest

from coincalc.calculator import evaluate_expression, format_amount, is_math_expression
from coincalc.currencies import get_scale_factor, search_currencies
from coincalc.errors import AppErrorReport, FEEDBACK_EMAIL, build_mailto_uri, format_error_email_body
from coincalc.i18n import LANGUAGES, TRANSLATIONS
from coincalc.logger import log_event
from coincalc.providers import PROVIDER_MAP
from coincalc.updater import check_for_updates


class TestCalculator(unittest.TestCase):
    def test_numbers_and_expressions(self) -> None:
        self.assertEqual(evaluate_expression("100"), 100.0)
        self.assertEqual(evaluate_expression("100,50"), 100.5)
        self.assertEqual(evaluate_expression("150 + 45"), 195.0)
        self.assertAlmostEqual(evaluate_expression("200 * 1.15"), 230.0)
        self.assertEqual(evaluate_expression("500 / 2"), 250.0)
        self.assertEqual(evaluate_expression("(10 + 5) * 2"), 30.0)
        self.assertIsNone(evaluate_expression("10 / 0"))
        self.assertIsNone(evaluate_expression(""))

    def test_is_math_expression(self) -> None:
        self.assertFalse(is_math_expression("123.45"))
        self.assertFalse(is_math_expression("-50"))
        self.assertTrue(is_math_expression("150 + 45"))
        self.assertTrue(is_math_expression("200 * 1.15"))

    def test_format_amount(self) -> None:
        self.assertEqual(format_amount(1234.5678, 2), "1,234.57")
        self.assertEqual(format_amount(1.2345678901, 10), "1.2345678901")


class TestCurrenciesAndI18n(unittest.TestCase):
    def test_search_currencies(self) -> None:
        self.assertTrue(any(c.code == "JPY" for c in search_currencies("iene")))
        self.assertTrue(any(c.code == "BRL" for c in search_currencies("brasil")))
        self.assertTrue(any(c.code == "GBP" for c in search_currencies("gbp")))
        self.assertTrue(any(c.code == "PEARL" for c in search_currencies("pearl", category="crypto")))
        self.assertFalse(any(c.code == "BTC" for c in search_currencies("btc", category="fiat")))
        self.assertAlmostEqual(get_scale_factor("BTC", "sat"), 1e-8)
        self.assertAlmostEqual(get_scale_factor("ETH", "Gwei"), 1e-9)

    def test_all_languages_complete(self) -> None:
        base_keys = set(TRANSLATIONS["pt_BR"].keys())
        for code, _name in LANGUAGES:
            self.assertIn(code, TRANSLATIONS)
            self.assertEqual(set(TRANSLATIONS[code].keys()), base_keys)


class TestProviders(unittest.TestCase):
    def test_supported_periods(self) -> None:
        self.assertEqual(PROVIDER_MAP["wise"].supported_periods, frozenset())
        self.assertTrue(PROVIDER_MAP["wise"].supports_tax_option)
        self.assertEqual(
            PROVIDER_MAP["yahoo"].supported_periods,
            frozenset({"hour", "day", "week", "month", "year", "decade"}),
        )
        self.assertEqual(
            PROVIDER_MAP["awesome"].supported_periods,
            frozenset({"week", "month", "year"}),
        )
        self.assertEqual(
            PROVIDER_MAP["frankfurter"].supported_periods,
            frozenset({"week", "month", "year", "decade"}),
        )
        self.assertEqual(
            PROVIDER_MAP["bcb"].supported_periods,
            frozenset({"week", "month", "year", "decade"}),
        )
        self.assertEqual(
            PROVIDER_MAP["boc"].supported_periods,
            frozenset({"week", "month", "year", "decade"}),
        )
        self.assertIn("coingecko", PROVIDER_MAP)
        self.assertIn("binance", PROVIDER_MAP)
        self.assertIn("kraken", PROVIDER_MAP)


class TestErrorsAndUpdater(unittest.TestCase):
    def test_mailto_uri_and_body(self) -> None:
        log_event("TEST", "Switched source to wise")
        uri = build_mailto_uri("Test Subject", "Hello")
        self.assertTrue(uri.startswith(f"mailto:{FEEDBACK_EMAIL}?"))
        self.assertIn("subject=Test%20Subject", uri)
        body = format_error_email_body(
            AppErrorReport("CC-NET-001", "Timeout", "details", "wise", "USD,BRL"),
            reply_email="user@example.com",
        )
        self.assertIn("CC-NET-001", body)
        self.assertIn("wise", body)
        self.assertIn("Switched source to wise", body)
        self.assertIn("user@example.com", body)

    def test_updater_not_configured(self) -> None:
        from unittest.mock import patch
        import coincalc.updater as updater

        self.assertEqual(updater.GITHUB_REPO, "TebaldiMaster/CoinCalc")
        with patch.object(updater, "GITHUB_REPO", ""):
            res = check_for_updates()
            self.assertEqual(res.status, "not_configured")

    def test_security_hardening(self) -> None:
        from coincalc.settings import AppSettings
        from coincalc.ui.theme import sanitize_hex_color
        from coincalc.updater import extract_one_sentence_summary

        # AST & expression length limits
        self.assertIsNone(evaluate_expression("1+" * 200))
        self.assertIsNone(evaluate_expression("2 ** 9999"))
        self.assertIsNone(evaluate_expression("0+(" * 20 + "1" + ")" * 20))

        # CSS hex color injection protection
        self.assertEqual(sanitize_hex_color("#AAbbCC"), "#aabbcc")
        self.assertEqual(sanitize_hex_color("#3584e4; window{background:red}"), "#3584e4")

        # Mailto CRLF injection stripped
        body = format_error_email_body(
            AppErrorReport("CC-NET-001", "Err", "Det"),
            reply_email="foo@bar.com\nBcc: evil@attacker.com",
        )
        self.assertNotIn("\nBcc:", body)

        # Default display mode & background customization
        defaults = AppSettings()
        self.assertEqual(defaults.currency_display_mode, "code_name")
        self.assertEqual(defaults.bg_color_mode, "auto")

        # Release summary extraction
        self.assertEqual(
            extract_one_sentence_summary("## v0.4.3\n- **Security:** Hardened HTTP clients. More details."),
            "Security: Hardened HTTP clients.",
        )


if __name__ == "__main__":
    unittest.main()
