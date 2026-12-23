"""Unit tests for CoinCalc core logic."""

import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
from xml.etree import ElementTree

from coincalc import __version__, desktop_shortcut
from coincalc.calculator import copied_formula, evaluate_expression, format_amount, is_math_expression
from coincalc.currencies import CURRENCIES, currency_name, fiat_after_crypto, first_free_crypto, fitting_unit, get_scale_factor, rate_text, search_currencies
from coincalc.errors import (
    ERROR_CATALOG,
    AppErrorReport,
    build_github_issue_url,
    error_subject_line,
    format_error_report_body,
)
from coincalc.i18n import LANGUAGES, TRANSLATIONS
from coincalc.logger import log_event
from coincalc.providers import PROVIDER_MAP, HistoryPoint, resolve_chart_cascade, supported_periods_for_category
from coincalc.taxes import get_wise_tax_info
from coincalc.updater import check_for_updates, select_linux_update


class TestPackaging(unittest.TestCase):
    def test_app_stores_show_this_version(self):
        metainfo = Path(__file__).parents[1] / "packaging/linux/com.tebaldi.CoinCalc.metainfo.xml"
        self.assertEqual(ElementTree.parse(metainfo).find("releases/release").get("version"), __version__)


class TestDesktopShortcut(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.desktop = Path(folder.name)
        patcher = patch.object(desktop_shortcut, "_resolve_desktop_dir", lambda: self.desktop)
        patcher.start()
        self.addCleanup(patcher.stop)

    def found(self, name, command, file="x.desktop", extra=""):
        path = self.desktop / file
        path.write_text(f"[Desktop Entry]\nType=Application\nName={name}\nExec={command}\n{extra}", encoding="utf-8")
        try:
            return desktop_shortcut.desktop_shortcut_exists()
        finally:
            path.unlink()

    def test_finds_a_shortcut_under_any_spelling(self):
        self.assertFalse(desktop_shortcut.desktop_shortcut_exists())
        for name in ("CoinCalc", "COIN calc", "coin_calc", "coin-calc", "Coin - Calc", "cOiNcAlC", "CoinCalc 0.5.3 (Prévia)"):
            self.assertTrue(self.found(name, "coincalc"), name)
        for command in ("flatpak run com.tebaldi.CoinCalc", '"/usr/bin/python3" "/home/ana/.CoinCalc/main.py"', "/opt/abrir-coincalc.sh %U", '"/opt/Coin Calc/run"',
                        f'python3 "{desktop_shortcut.LAUNCHER_DIR / "main.py"}"'):
            self.assertTrue(self.found("CoinCalc", command), command)

    def test_ignores_other_programs(self):
        for name, command in (("CoinCalculator", "coincalculator"), ("Coin Calc", "firefox https://example.com/coincalc"), ("CoinCalc", "othercoin"),
                              ("Bitcoin Calc", "coincalc"), ("CoinCalc Pro", "coincalc-pro"), ("Calc", "libreoffice --calc")):
            self.assertFalse(self.found(name, command), (name, command))
        self.assertFalse(self.found("CoinCalc", "coincalc", extra="Hidden=true\n"))
        self.assertFalse(self.found("CoinCalc", "coincalc", "notes.txt"))
        (self.desktop / "broken.desktop").write_bytes(b"\xff\xfe")
        (self.desktop / "gone.desktop").symlink_to(self.desktop / "missing")
        self.assertFalse(desktop_shortcut.desktop_shortcut_exists())

    def test_creates_a_shortcut_that_it_finds(self):
        other = self.desktop / "coincalc.desktop"
        other.write_text("[Desktop Entry]\nType=Application\nName=Other\nExec=other\n", encoding="utf-8")
        ok, path = desktop_shortcut.create_desktop_shortcut()
        self.assertEqual((ok, Path(path).name), (True, "com.tebaldi.CoinCalc.desktop"))
        self.assertIn("Exec=other", other.read_text(encoding="utf-8"))
        self.assertTrue(desktop_shortcut.desktop_shortcut_exists())


class TestLinuxReleaseSelection(unittest.TestCase):
    def test_filters_packages_channels_and_revisions(self):
        def release(tag, name, *, experimental=False, draft=False, url=None):
            return {
                "tag_name": tag, "prerelease": experimental, "draft": draft,
                "assets": [{"name": name, "browser_download_url": url or
                            f"https://github.com/TebaldiMaster/CoinCalc/releases/download/{tag}/{name}"}],
            }

        deb = "CoinCalc-linux-0.5.2.1-amd64.deb"
        releases = [
            release("linux-v0.5.2.1-r1", deb, experimental=True),
            release("linux-v0.5.2.1-r10", deb, experimental=True),
            release("linux-v0.5.2.2-r20", deb, draft=True),
            release("windows-v0.9.0-r1", deb),
            release("v0.9.0", "CoinCalc-android-kotlin.apk"),
            release("linux-v0.9.0", deb, url="https://example.org/linux.deb"),
            release("linux-v0.4.4", "CoinCalc-linux-all.deb"),
        ]
        stable = select_linux_update(releases, "0.4.3", "deb")
        self.assertEqual((stable.latest_version, stable.channel), ("linux-v0.4.4", "stable"))
        preview = select_linux_update(releases, "0.5.2", "deb", include_experimental=True)
        self.assertEqual((preview.latest_version, preview.status), ("linux-v0.5.2.1-r10", "update_available"))
        installed = select_linux_update(releases, "0.5.2.1", "deb", include_experimental=True)
        self.assertEqual(installed.status, "up_to_date")
        self.assertEqual(select_linux_update(releases, "0.4.3", "flatpak").release_url, "")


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

    def test_rust_adapter_parity(self) -> None:
        from coincalc.native_core import run

        self.assertEqual(evaluate_expression("0,1 + 0,2"), 0.3)
        self.assertEqual(run(11, "20 + 0.01", 5, 1, 1, 2), "100.05")
        self.assertEqual(run(11, "-2,5", 0.003, 1000, 1, 2), "-7.50")
        self.assertEqual(run(2, 20, 5, 4, 3.5), "107.64\n100\n4\n3.64\n0")
        self.assertEqual(run(7, "awesome", "30y", 0, 1).splitlines()[0], "bcb\t30y")

    def test_copied_formula(self) -> None:
        self.assertEqual(copied_formula("10+5", "sides", "USD", None, 2), "10+5 USD = 15 USD")
        self.assertEqual(copied_formula("0.001+0.002", "terms", "BTC", "BTC", 2), "0.001 BTC + 0.002 BTC = 0.003 BTC")
        self.assertEqual(copied_formula("5+1", "sides", "BTC", "sat", 2), "5+1 sat = 6 sat")
        self.assertEqual(copied_formula("10+", "sides", "USD", None, 2), "10+")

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
        self.assertEqual([c.code for c in search_currencies("韓国")], ["KRW"])
        usd = search_currencies("USD", category="fiat")[0]
        self.assertEqual([currency_name(usd, lang) for lang in ("pt_BR", "en", "es", "de_DE", "fr", "ja")],
                         ["Dólar Americano", "US Dollar", "Dólar estadounidense", "US-Dollar", "Dollar des États-Unis", "米ドル"])
        for cur in (c for c in CURRENCIES if c.category == "fiat"):
            self.assertNotEqual(currency_name(cur, "ja"), cur.name_en)
        self.assertAlmostEqual(get_scale_factor("BTC", "sat"), 1e-8)
        self.assertAlmostEqual(get_scale_factor("ETH", "Gwei"), 1e-9)

    def test_small_crypto_amounts_use_the_smallest_unit(self):
        for code, unit, amount, decimals, want in [
            ("BTC", "BTC", 0.00211, 2, "sat"), ("BTC", "BTC", 0.00211, 3, "BTC"), ("BTC", None, 0.01, 2, "BTC"),
            ("BTC", "mBTC", 0.00211, 2, "mBTC"), ("BTC", "mBTC", 0.000001, 2, "sat"), ("BTC", "sat", 1e-12, 2, "sat"),
            ("BTC", "BTC", 0, 2, "BTC"), ("ETH", "sat", 0.0001, 2, "Gwei"), ("XRP", None, 0.0001, 2, None),
        ]:
            self.assertEqual(fitting_unit(code, unit, amount, decimals), want, (code, unit, amount, decimals))
        self.assertEqual(fitting_unit("BTC", "BTC", 0.00211, 2, auto=False), "BTC")
        self.assertEqual(rate_text(0.0000211, "BTC", 2), "2110.00 sat")
        self.assertEqual(rate_text(0.0000211, "BTC", 2, auto=False), "0.00 BTC")
        self.assertEqual(rate_text(0.18, "USD", 2), "0.18 USD")

    def test_first_free_crypto_never_repeats(self) -> None:
        self.assertEqual(first_free_crypto({"USD"}), "BTC")
        self.assertEqual(first_free_crypto({"USD", "BTC"}), "ETH")
        self.assertEqual(first_free_crypto({"BTC", "ETH", "SOL"}), "ADA")

    def test_fiat_after_crypto_never_repeats(self) -> None:
        self.assertEqual(fiat_after_crypto({"BRL"}, {}), "USD")
        for others in ({"USD"}, {"USD", "BRL"}, {"USD", "BRL", "EUR"}):
            picks = {fiat_after_crypto(others, {"USD", "BRL", "EUR", "JPY", "CHF", "BTC"}) for _ in range(300)}
            self.assertEqual(picks, {"BRL", "EUR", "JPY", "CHF"} - others)
        fiat = {c.code for c in CURRENCIES if c.category == "fiat"}
        self.assertIn(fiat_after_crypto({"USD"}, {}), fiat - {"USD"})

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
            frozenset({"hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "custom"}),
        )
        self.assertEqual(
            PROVIDER_MAP["awesome"].supported_periods,
            frozenset({"week", "15d", "month", "3m", "6m", "year"}),
        )
        self.assertEqual(
            PROVIDER_MAP["frankfurter"].supported_periods,
            frozenset({"week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "custom"}),
        )
        self.assertEqual(
            PROVIDER_MAP["bcb"].supported_periods,
            frozenset({"week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "30y", "custom"}),
        )
        self.assertEqual(
            PROVIDER_MAP["boc"].supported_periods,
            frozenset({"week", "15d", "month", "3m", "6m", "year", "decade", "custom"}),
        )
        self.assertEqual(
            PROVIDER_MAP["binance"].supported_periods,
            frozenset({"hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "custom"}),
        )
        self.assertEqual(
            PROVIDER_MAP["yahoo_crypto"].supported_periods,
            frozenset({"hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "custom"}),
        )
        self.assertIn("coingecko", PROVIDER_MAP)
        self.assertIn("binance", PROVIDER_MAP)
        self.assertIn("kraken", PROVIDER_MAP)


class TestErrorsAndUpdater(unittest.TestCase):
    def test_formspree_report_and_github_fallback(self) -> None:
        log_event("TEST", "Switched source to wise")
        subj = error_subject_line("CC-NET-001")
        self.assertEqual(subj, "CC-NET-001 QUOTE_TIMEOUT")

        body_anon = format_error_report_body(
            AppErrorReport("CC-NET-001", "Timeout", "details", "wise", "USD,BRL"),
            reply_email="",
            user_context="Happened after refresh",
        )
        self.assertIn("CC-NET-001 QUOTE_TIMEOUT", body_anon)
        self.assertIn("Anônimo", body_anon)
        self.assertIn("Happened after refresh", body_anon)
        self.assertIn("Switched source to wise", body_anon)

        issue_url = build_github_issue_url(
            subj,
            format_error_report_body(
                AppErrorReport("CC-NET-001", "Timeout", "details", "wise", "USD,BRL"),
                reply_email="secret_user@example.com",
            ),
        )
        self.assertTrue(issue_url.startswith("https://github.com/TebaldiMaster/CoinCalc/issues/new?"))
        self.assertNotIn("secret_user", issue_url)
        self.assertIn("CC-CRASH-001", ERROR_CATALOG)

    def test_wise_tax_and_chart_cascade(self) -> None:
        t_brl = get_wise_tax_info("USD", "BRL", "pt_BR")
        self.assertEqual(t_brl.short_tag, "Taxas da Wise + IOF")
        t_eur = get_wise_tax_info("USD", "EUR", "en")
        self.assertEqual(t_eur.short_tag, "Wise fees")

        fiat_union = supported_periods_for_category(False)
        self.assertIn("30y", fiat_union)
        self.assertIn("hour", fiat_union)

        def fake_fetch(src: str, _b: str, _t: str, per: str, **_kw):
            if src == "awesome" and per == "week":
                return [HistoryPoint(1, "a", 5.0), HistoryPoint(2, "b", 5.1)]
            if src == "bcb" and per == "30y":
                return [HistoryPoint(1, "a", 1.0), HistoryPoint(2, "b", 5.0)]
            return []

        # User explicitly picks 30y while awesome is active -> resolves directly on BCB 30y
        pts, used_s, used_p, err = resolve_chart_cascade(
            "awesome", "30y", False, "USD", "BRL", user_selected_period=True, fetcher=fake_fetch
        )
        self.assertEqual((len(pts), used_s, used_p, err), (2, "bcb", "30y", None))

        # Auto cascade on category switch (hour on awesome fails Year -> nearest neighbor week on awesome)
        pts2, used_s2, used_p2, err2 = resolve_chart_cascade(
            "awesome", "hour", False, "USD", "BRL", user_selected_period=False, fetcher=fake_fetch
        )
        self.assertEqual((len(pts2), used_s2, used_p2, err2), (2, "awesome", "week", None))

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

        # Header CRLF injection stripped + 10 fixed chart presets
        from coincalc.ui.theme import CHART_COLOR_PRESETS
        self.assertEqual(len(CHART_COLOR_PRESETS), 10)
        body = format_error_report_body(
            AppErrorReport("CC-NET-001", "Err", "Det"),
            reply_email="foo@bar.com\nBcc: evil@attacker.com",
        )
        self.assertNotIn("\nBcc:", body)

        # Default display mode, chart defaults, calc behavior, logs 7d retention & date/time settings
        defaults = AppSettings()
        self.assertTrue(defaults.delete_logs_after_7_days)
        self.assertEqual(defaults.chart_source_sync, "auto")
        self.assertTrue(defaults.show_desktop_shortcut_btn)
        self.assertEqual(defaults.currency_display_mode, "code_name")
        self.assertEqual(defaults.bg_color_mode, "auto")
        self.assertEqual(defaults.chart_fallback_mode, "manual")
        self.assertEqual(defaults.chart_period, "year")
        self.assertEqual(defaults.desktop_calc_behavior, "manual")
        self.assertEqual(defaults.date_format, "auto")
        self.assertEqual(defaults.time_format, "auto")
        for code, _name in LANGUAGES:
            self.assertNotEqual(
                TRANSLATIONS[code]["settings_custom_accent"],
                TRANSLATIONS[code]["settings_custom_font"],
            )

        # Locale-aware date/time formatting and strict Start < End validation
        from coincalc.formatting import (
            format_date,
            format_time,
            parts_to_iso,
            split_iso_to_parts,
            validate_custom_date_range,
        )

        self.assertEqual(format_date("2026-09-16T15:30:00", "pt_BR", "auto"), "16/09/2026")
        self.assertEqual(format_date("2026-09-16T15:30:00", "en", "auto"), "09/16/2026")
        self.assertEqual(format_date("2026-09-16T15:30:00", "ja", "auto"), "2026/09/16")
        self.assertEqual(format_date("2026-09-16T15:30:00", "pt_BR", "us"), "09/16/2026")
        self.assertEqual(format_date("2026-09-16T15:30:00", "en", "eu"), "16/09/2026")
        self.assertEqual(format_time("2026-09-16T15:30:05", "pt_BR", "auto"), "15:30:05")
        self.assertEqual(format_time("2026-09-16T15:30:05", "en", "auto"), "03:30:05 PM")
        self.assertEqual(format_time("2026-09-16T15:30:05", "en", "24h"), "15:30:05")
        self.assertEqual(split_iso_to_parts("2026-09-16", "en", "auto"), ("09", "16", "2026"))
        self.assertEqual(parts_to_iso("16", "09", "2026", "pt_BR", "eu"), "2026-09-16")
        ok, _s, _e, key = validate_custom_date_range("2026-09-16", "2026-09-10")
        self.assertFalse(ok)
        self.assertEqual(key, "custom_date_inverted")
        ok_eq, _s2, _e2, key_eq = validate_custom_date_range("2026-09-16", "2026-09-16")
        self.assertFalse(ok_eq)
        self.assertEqual(key_eq, "custom_date_inverted")

        # Release summary extraction
        self.assertEqual(
            extract_one_sentence_summary("## v0.4.3\n- **Security:** Hardened HTTP clients. More details."),
            "Security: Hardened HTTP clients.",
        )

    def test_v052_features(self) -> None:
        from datetime import datetime, timedelta
        import tempfile
        from pathlib import Path
        from coincalc.taxes import get_wise_tax_info
        from coincalc.changelog_utils import (
            strip_warnings_and_header,
            extract_version_diff_markdown,
            extract_short_update_bullets,
            split_update_preview_and_full,
        )
        from coincalc.errors import ERROR_CATALOG, error_subject_line, build_github_issue_url
        import coincalc.logger as cc_logger

        # Dynamic Wise local taxes across currency pairs and languages
        brl_pt = get_wise_tax_info("USD", "BRL", "pt_BR")
        self.assertEqual(brl_pt.acronym, "IOF")
        self.assertIn("IOF", brl_pt.short_tag)
        eur_en = get_wise_tax_info("USD", "EUR", "en")
        self.assertEqual(eur_en.acronym, "Wise Fee")

        # Changelog helpers strip Warnings for update popups & filter missed versions only
        sample_md = (
            "# Changelog\n\n## Warnings\n- Android APK warning\n\n"
            "## [0.5.2] - 2026-12-16\n- Feature A\n- Feature B\n\n"
            "## [0.5.1] - 2026-12-16\n- Old fix\n\n"
            "## [0.5.0] - 2026-12-16\n- Base\n"
        )
        stripped = strip_warnings_and_header(sample_md)
        self.assertFalse(stripped.startswith("## Warnings"))
        self.assertTrue(stripped.startswith("## [0.5.2]"))
        diff = extract_version_diff_markdown("en", "0.5.0", "0.5.2")
        self.assertIn("## [0.5.2]", diff)
        self.assertIn("## [0.5.1]", diff)
        self.assertNotIn("## [0.5.0]", diff)
        self.assertNotIn("macOS (`.dmg`) & Portable Windows", diff)
        bullets = extract_short_update_bullets(sample_md, max_items=4)
        self.assertEqual(bullets, ["Feature A", "Feature B", "Old fix", "Base"])
        prev, full = split_update_preview_and_full("\n".join(f"- Line {i}" for i in range(12)), 7)
        self.assertNotEqual(prev, full)
        self.assertEqual(len(prev.splitlines()), 7)

        # Unified error catalog & PII-scrubbed GitHub Issue builder
        for required_code in ("CC-CRASH-001", "CC-NET-001", "CC-HIST-002", "CC-SRC-003", "CC-VAL-005", "CC-UPD-006", "CC-IO-007", "CC-CLIP-008"):
            self.assertIn(required_code, ERROR_CATALOG)
        self.assertIn("CC-NET-001", error_subject_line("CC-NET-001"))
        gh_url = build_github_issue_url("CC-NET-001 Test", "Contact user@example.com or Bearer secret123")
        self.assertTrue(gh_url.startswith("https://github.com/TebaldiMaster/CoinCalc/issues/new?"))
        self.assertNotIn("user@example.com", gh_url)
        self.assertNotIn("secret123", gh_url)

        # Log sanitization, 7-day auto-pruning & crash persistence
        sanitized = cc_logger.sanitize_log_text(f"{Path.home()}/secret\nnext")
        self.assertNotIn(str(Path.home()), sanitized)
        self.assertEqual(cc_logger.sanitize_log_text("uri=https://x/?a=1&sendAmount=12.5&b=2, sendAmount=9"), "uri=https://x/?a=1&sendAmount=[redacted]&b=2, sendAmount=[redacted]")
        old_data_dir = cc_logger.DATA_DIR
        old_log_file = cc_logger.PERSIST_LOG_FILE
        old_crash_file = cc_logger.CRASH_FILE
        try:
            with tempfile.TemporaryDirectory() as tmp:
                tmp_path = Path(tmp)
                cc_logger.DATA_DIR = tmp_path
                cc_logger.PERSIST_LOG_FILE = tmp_path / "coincalc.log"
                cc_logger.CRASH_FILE = tmp_path / "last_crash.json"
                now_dt = datetime.now()
                stale_ts = (now_dt - timedelta(days=9)).strftime("%Y-%m-%d %H:%M:%S")
                fresh_ts = (now_dt - timedelta(hours=1)).strftime("%Y-%m-%d %H:%M:%S")
                cc_logger.PERSIST_LOG_FILE.write_text(
                    f"=== Session {stale_ts} ===\n[OLD] stale line\n"
                    f"=== Session {fresh_ts} ===\n[NEW] fresh line\n",
                    encoding="utf-8",
                )
                cc_logger.set_persist_logs(True, delete_after_7_days=True)
                cc_logger.prune_old_logs(delete_after_7_days=True, now=now_dt)
                log_contents = cc_logger.PERSIST_LOG_FILE.read_text(encoding="utf-8")
                self.assertNotIn("stale line", log_contents)
                self.assertIn("fresh line", log_contents)

                cc_logger.record_crash_report("RuntimeError", "Boom at token=xyz123")
                self.assertTrue(cc_logger.CRASH_FILE.exists())
                crash = cc_logger.consume_pending_crash()
                self.assertIsNotNone(crash)
                self.assertEqual(crash["code"], "CC-CRASH-001")
                self.assertFalse(cc_logger.CRASH_FILE.exists())
        finally:
            cc_logger.DATA_DIR = old_data_dir
            cc_logger.PERSIST_LOG_FILE = old_log_file
            cc_logger.CRASH_FILE = old_crash_file


if __name__ == "__main__":
    unittest.main()
