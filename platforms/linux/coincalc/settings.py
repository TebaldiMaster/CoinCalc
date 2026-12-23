"""Persistent configuration and offline rate cache."""

from dataclasses import dataclass, field, asdict
import json
import os
from pathlib import Path
from typing import Any

from .currencies import is_crypto
from .paths import ROOT_DIR


def _resolve_data_dir() -> Path:
    local_dir = ROOT_DIR / "data"
    in_system_dir = any(
        str(local_dir).startswith(prefix) for prefix in ("/usr/", "/app/", "/opt/")
    )
    if not in_system_dir and not Path("/.flatpak-info").exists():
        try:
            if local_dir.exists() and os.access(local_dir, os.W_OK):
                return local_dir
            if not local_dir.exists() and os.access(local_dir.parent, os.W_OK):
                return local_dir
        except OSError:
            pass
    xdg_data = Path(os.environ.get("XDG_DATA_HOME", Path.home() / ".local" / "share"))
    return xdg_data / "coincalc"


DATA_DIR = _resolve_data_dir()
SETTINGS_FILE = DATA_DIR / "settings.json"
CACHE_FILE = DATA_DIR / "rates_cache.json"
COPY_STYLES = ("pure", "sides", "terms")


@dataclass
class AppSettings:
    language: str = "pt_BR"
    theme: str = "system"          # system | light | dark
    accent_color: str = "#3584e4"  # Zorin/Adwaita blue default
    font_color_mode: str = "auto"  # auto | custom
    font_color: str = "#242424"
    bg_color_mode: str = "auto"    # auto | custom
    bg_color: str = "#fafafa"
    auto_contrast: bool = True
    currency_display_mode: str = "code_name"  # code | code_name | name
    decimals: int = 2
    mode: str = "simple"           # simple | advanced
    source: str = "wise"
    crypto_source: str = "coingecko"
    source_view: str = "fiat"      # fiat | crypto (UI toggle only; both run simultaneously)
    cards: dict[str, dict[str, str]] = field(default_factory=dict)
    wise_with_tax: bool = False
    card_prefs: dict[str, dict[str, str]] = field(default_factory=dict)  # "" (every card), currency or card ID
    wise_share: str = "tax"              # tax | ask | never: send the typed amount, only while its tax option applies
    wise_consent = None                  # answer to "ask", not saved: valid until the app closes
    rate_update: str = "always"          # always | click | ask
    quote_days: int = 3                  # business days that a stored official quote is valid
    catalog_backups: int = 3             # previous catalogs, besides the one in use and the copy inside the app
    catalog_method: str = "incremental"  # incremental | selective | full
    keypad_visible: bool = False
    chart_period: str = "year"     # hour | day | week | 15d | month | 3m | 6m | year | decade | 15y | 20y | 30y | custom
    chart_custom_start: str = ""   # YYYY-MM-DD
    chart_custom_end: str = ""     # YYYY-MM-DD
    desktop_calc_behavior: str = "manual"  # manual | auto
    copy_style: str = "sides"              # pure | sides | terms
    crypto_unit: str = "auto"              # auto | manual
    currencies: list[str] = field(default_factory=lambda: ["USD", "BRL"])
    column_scales: dict[str, str] = field(default_factory=dict)
    chosen_units: dict[str, str] = field(default_factory=dict)  # by currency, while a smaller unit is shown
    last_amount: str = "100"
    active_column: int = 0
    auto_check_updates: bool = True
    auto_update: bool = False
    dismissed_update_version: str = ""
    persist_logs: bool = False
    delete_logs_after_7_days: bool = True
    auto_fallback_source: bool = True
    tariff_tolerance_days: int = 3       # business days without reconfirmation of a card tariff
    chart_fallback_mode: str = "manual"  # manual | auto
    chart_source_sync: str = "auto"      # auto | manual
    chart_source: str = ""               # manual chart override provider id
    chart_sync_prompted: bool = False
    chart_line_colors: dict[str, str] = field(default_factory=dict)  # col idx -> fixed #hex
    date_format: str = "auto"            # auto | eu | us
    time_format: str = "auto"            # auto | 24h | 12h
    zoom_percent: int = 100
    show_desktop_shortcut_btn: bool = True
    desktop_shortcut_prompted: bool = False

    @classmethod
    def load(cls) -> "AppSettings":
        DATA_DIR.mkdir(parents=True, exist_ok=True)
        if not SETTINGS_FILE.exists():
            return cls()
        try:
            raw = json.loads(SETTINGS_FILE.read_text(encoding="utf-8"))
            obj = cls()
            for key, val in raw.items():
                if hasattr(obj, key):
                    setattr(obj, key, val)
            if not isinstance(obj.currencies, list) or len(obj.currencies) < 2:
                obj.currencies = ["USD", "BRL"]
            obj.currencies = obj.currencies[:4]
            obj.decimals = max(2, min(10, int(obj.decimals)))
            obj.tariff_tolerance_days = max(0, min(30, int(obj.tariff_tolerance_days)))
            obj.quote_days = max(0, min(30, int(obj.quote_days)))
            obj.catalog_backups = max(0, min(10, int(obj.catalog_backups)))
            if obj.catalog_method not in ("incremental", "selective", "full"):
                obj.catalog_method = "incremental"
            if obj.wise_share not in ("tax", "ask", "never"):
                obj.wise_share = "ask"
            if obj.rate_update not in ("always", "click", "ask"):
                obj.rate_update = "always"
            obj.zoom_percent = max(75, min(150, int(obj.zoom_percent)))
            if obj.currency_display_mode not in ("code", "code_name", "name"):
                obj.currency_display_mode = "code_name"
            if obj.bg_color_mode not in ("auto", "custom"):
                obj.bg_color_mode = "auto"
            if obj.desktop_calc_behavior not in ("manual", "auto"):
                obj.desktop_calc_behavior = "manual"
            if obj.crypto_unit not in ("auto", "manual"):
                obj.crypto_unit = "auto"
            if obj.copy_style not in COPY_STYLES:
                obj.copy_style = "sides"
            if obj.font_color_mode not in ("auto", "custom"):
                obj.font_color_mode = "auto"
            if obj.chart_fallback_mode not in ("manual", "auto"):
                obj.chart_fallback_mode = "manual"
            if obj.chart_source_sync not in ("auto", "manual"):
                obj.chart_source_sync = "auto"
            if not isinstance(obj.chart_line_colors, dict):
                obj.chart_line_colors = {}
            if obj.date_format not in ("auto", "eu", "us"):
                obj.date_format = "auto"
            if obj.time_format not in ("auto", "24h", "12h"):
                obj.time_format = "auto"
            for card in (*obj.cards.values(), *obj.card_prefs.values()):
                if card.get("fallback") == "once":  # valid until the app closes
                    del card["fallback"]
            if obj.active_column >= len(obj.currencies):
                obj.active_column = 0
            return obj
        except Exception:
            return cls()

    def wise_tax_applies(self, paying: bool) -> bool:
        """Wise deductions exist only for a fiat exchange with Wise selected."""
        return (self.wise_with_tax and not paying and self.source == "wise" and self.source_view != "crypto"
                and not any(is_crypto(code) for code in self.currencies))

    def shares_amount(self, paying: bool) -> bool:
        return self.wise_tax_applies(paying) and (
            self.wise_share == "tax" or self.wise_share == "ask" and self.wise_consent is True)

    def asks_to_share(self, paying: bool) -> bool:
        return self.wise_tax_applies(paying) and self.wise_share == "ask" and self.wise_consent is None

    def save(self) -> None:
        DATA_DIR.mkdir(parents=True, exist_ok=True)
        SETTINGS_FILE.write_text(
            json.dumps(asdict(self), indent=2, ensure_ascii=False),
            encoding="utf-8",
        )


class RateCache:
    """Offline JSON cache of exchange rates keyed by provider."""

    def __init__(self) -> None:
        self._data: dict[str, Any] = {}
        self.load()

    def load(self) -> None:
        DATA_DIR.mkdir(parents=True, exist_ok=True)
        if not CACHE_FILE.exists():
            self._data = {}
            return
        try:
            self._data = json.loads(CACHE_FILE.read_text(encoding="utf-8"))
        except Exception:
            self._data = {}

    def save(self) -> None:
        DATA_DIR.mkdir(parents=True, exist_ok=True)
        CACHE_FILE.write_text(
            json.dumps(self._data, indent=2, ensure_ascii=False),
            encoding="utf-8",
        )

    def get_provider(self, source: str) -> dict[str, Any] | None:
        return self._data.get(source)

    def set_provider(self, source: str, base: str, rates: dict[str, float], updated_at: str, extra: dict[str, Any] | None = None) -> None:
        self._data[source] = {
            "base": base,
            "rates": rates,
            "updated_at": updated_at,
            "extra": extra or {},
        }
        self.save()
