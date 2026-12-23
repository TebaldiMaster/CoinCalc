"""Main Adwaita ApplicationWindow for CoinCalc."""

import threading
from datetime import date

import gi

gi.require_version("Gtk", "4.0")
gi.require_version("Adw", "1")
from gi.repository import Adw, Gdk, Gio, GLib, GObject, Gtk

from .. import APP_NAME, __version__
from ..calculator import copied_formula, evaluate_expression, format_amount
from ..native_core import run as run_core
from ..changelog_utils import extract_version_diff_markdown, split_update_preview_and_full
from ..currencies import CURRENCIES, fiat_after_crypto, first_free_crypto, fitting_unit, get_currency, get_scale_factor, is_crypto, rate_text
from ..desktop_shortcut import create_desktop_shortcut, desktop_shortcut_exists
from ..errors import (
    ERROR_CODES,
    AppErrorReport,
    build_github_issue_url,
    error_subject_line,
    format_error_report_body,
    send_formspree_report,
)
from ..formatting import default_custom_dates, format_date, format_datetime_str, validate_custom_date_range
from ..i18n import tr
from ..logger import consume_pending_crash, log_event, set_log_format
from ..providers import (
    CRYPTO_PROVIDERS,
    PROVIDERS,
    PROVIDER_MAP,
    HistoryPoint,
    QuoteResult,
    _http_get as http_get,
    effective_chart_source,
    fetch_combined_rates,
    fetch_day_rates,
    fetch_official_ptax,
    fetch_history,
    probe_available_chart_sources,
    resolve_chart_cascade,
)
from ..settings import AppSettings, RateCache
from ..taxes import wise_costs
from ..updater import UpdateCheckResult, attempt_auto_update, check_for_updates
from .chart import HistoryChartWidget
from .currency_column import CurrencyColumn
from .keypad import CalculatorKeypad
from .markdown_view import populate_markdown_box, show_markdown_modal
from .settings_dialog import SettingsDialog, about_row, shortcuts_row, tutorials_row
from .theme import CHART_COLOR_PRESETS, ZOOM_STEPS, apply_theme, set_tip

DEFAULT_EXTRA_CURRENCIES = ["EUR", "GBP", "JPY", "CHF", "CAD", "AUD", "USD", "BRL"]


from ..paths import ROOT_DIR
from ..catalog import catalog
from ..payments import card_cost, card_id, migrate, needs_official, preference, ptax_key, selected, MARKETS
from ..updates import Update, authorize_cards, card_in_use, failure_kind, plan
from .payment_editor import PaymentEditor, preference_menu
from .recovery import notice_dialog, restore_dialog

class CoinCalcWindow(Adw.ApplicationWindow):
    """Main CoinCalc window with multi-column converter, keypad, and chart."""

    def __init__(self, app: Adw.Application) -> None:
        super().__init__(application=app, title="CoinCalc")
        self.settings = AppSettings.load()
        if not self.settings.chart_custom_start or not self.settings.chart_custom_end:
            ds, de = default_custom_dates()
            self.settings.chart_custom_start = self.settings.chart_custom_start or ds
            self.settings.chart_custom_end = self.settings.chart_custom_end or de
        set_log_format(self.settings.language, self.settings.date_format, self.settings.time_format)
        self.cache = RateCache()
        self._rates: dict[str, float] = {}
        self._base_currency = self.settings.currencies[self.settings.active_column]
        self._wise_fees: dict[str, dict[str, float]] = {}
        self._is_offline = False
        self._rate_source = ""
        self._updated_at = ""
        self._updates: list[Update] = []
        self._chart_ready = self.settings.rate_update == "always"  # otherwise the app opens without a query
        self._progress: Adw.MessageDialog | None = None
        self._progress_id: int | None = None
        self._hist_seq = 0
        self._chart_source_override: str | None = (
            self.settings.chart_source
            if (self.settings.chart_source_sync == "manual" and self.settings.chart_source)
            else None
        )
        self._user_selected_chart_period = False
        self._syncing_header_sources = False
        self._wise_debounce_id: int | None = None
        self._wise_dialog: Adw.MessageDialog | None = None
        self._wise_share_used = self.settings.wise_share
        migrate(self.settings.cards, self.settings.card_prefs)
        self._columns: list[CurrencyColumn] = []
        self._simple_size: tuple[int, int] = (760, 380)
        self._last_error: AppErrorReport | None = None
        self._failures: dict[str, Exception] = {}  # the last answer of rates, official or tariffs, if it failed
        self._failed_cards: list = []
        self._chart_shown: tuple = ()
        self._stay_offline = False  # chosen by the person, until the refresh button or the end of the app
        catalog()  # loaded here, before a worker thread needs it
        self._cards_seen = self._complete_cards()
        self._window_scale: float = 1.0
        self._programmatic_resize = False
        self._resize_debounce_id: int | None = None
        self._collapse_chart_id: int | None = None
        self._collapse_keypad_id: int | None = None
        self._last_added_currency: str | None = None
        self._pending_update: UpdateCheckResult | None = None
        self._auto_update_error: str = ""

        self.set_default_size(760, 380)
        self._apply_current_theme()

        # Ctrl + Scroll zoom & debounced window size scaling
        scroll_ctrl = Gtk.EventControllerScroll.new(Gtk.EventControllerScrollFlags.VERTICAL)
        scroll_ctrl.connect("scroll", self._on_ctrl_scroll)
        self.add_controller(scroll_ctrl)
        self.connect("notify::maximized", lambda *_: self._schedule_resize_scale())
        self.connect("notify::default-width", lambda *_: self._update_responsive_header())

        self._build_ui()
        self._load_cached_rates()
        self._rebuild_columns(animate=False)
        self._update_translations()
        self._sync_mode_ui()
        self._has_shortcut = desktop_shortcut_exists()  # checked once per start
        self._sync_shortcut_button()
        self._chart_ready = True

        # Auto-fetch rates, pending crash recovery, shortcut prompt, and update check on startup
        GLib.idle_add(self.refresh_rates, "open")
        GLib.idle_add(self._check_pending_crash)
        if catalog().damaged:
            GLib.idle_add(restore_dialog, self, self.settings, self._on_catalog_restored)
        GLib.idle_add(self._prompt_first_desktop_shortcut)
        if self.settings.auto_check_updates:
            GLib.idle_add(self._start_startup_update_check)

    def _build_ui(self) -> None:
        self._toast_overlay = Adw.ToastOverlay()
        self.set_content(self._toast_overlay)
        toolbar_view = Adw.ToolbarView()
        self._toast_overlay.set_child(toolbar_view)

        # HeaderBar
        header = Adw.HeaderBar()
        toolbar_view.add_top_bar(header)

        # Grouped source pill: [Fiat | Crypto] + active source dropdown
        self.source_pill = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        self.source_pill.add_css_class("coincalc-source-pill")

        src_view_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL)
        src_view_box.add_css_class("linked")
        self.src_fiat_btn = Gtk.ToggleButton()
        self.src_fiat_btn.add_css_class("coincalc-mini-toggle")
        self.src_crypto_btn = Gtk.ToggleButton(group=self.src_fiat_btn)
        self.src_crypto_btn.add_css_class("coincalc-mini-toggle")
        self.src_fiat_btn.set_active(self.settings.source_view != "crypto")
        self.src_crypto_btn.set_active(self.settings.source_view == "crypto")
        self.src_fiat_btn.connect("toggled", self._on_source_view_toggled, "fiat")
        self.src_crypto_btn.connect("toggled", self._on_source_view_toggled, "crypto")
        src_view_box.append(self.src_fiat_btn)
        src_view_box.append(self.src_crypto_btn)
        self.source_pill.append(src_view_box)

        self.pay_mode = False
        self.purchase_day = ""  # empty for today, not saved
        self._past = {}  # quotes of that date
        self.mode_groups = []
        self.source_pill.append(self._mode_selector())

        # Fiat source selector
        self.source_dropdown = Gtk.DropDown.new_from_strings([p.name for p in PROVIDERS])
        src_idx = next((i for i, p in enumerate(PROVIDERS) if p.id == self.settings.source), 0)
        self.source_dropdown.set_selected(src_idx)
        self.source_dropdown.connect("notify::selected", self._on_source_changed)
        self.source_pill.append(self.source_dropdown)

        # Crypto source selector
        self.crypto_source_dropdown = Gtk.DropDown.new_from_strings([p.name for p in CRYPTO_PROVIDERS])
        csrc_idx = next((i for i, p in enumerate(CRYPTO_PROVIDERS) if p.id == self.settings.crypto_source), 0)
        self.crypto_source_dropdown.set_selected(csrc_idx)
        self.crypto_source_dropdown.connect("notify::selected", self._on_crypto_source_changed)
        self.source_pill.append(self.crypto_source_dropdown)
        header.pack_start(self.source_pill)

        # Compact "Fontes" button shown automatically when header space is narrow
        self.sources_compact_btn = Gtk.MenuButton()
        self.sources_compact_btn.set_visible(False)
        self._build_compact_sources_popover()
        header.pack_start(self.sources_compact_btn)

        # Wise "Com imposto" checkbox
        self.tax_check = Gtk.CheckButton()
        self.tax_check.set_active(self.settings.wise_with_tax)
        self.tax_check.connect("toggled", self._on_tax_toggled)
        self.source_pill.append(self.tax_check)
        flags = GObject.BindingFlags.SYNC_CREATE
        for prop in ("visible", "label", "tooltip-text"):
            self.tax_check.bind_property(prop, self.compact_tax_check, prop, flags)
        self.tax_check.bind_property(
            "active", self.compact_tax_check, "active", flags | GObject.BindingFlags.BIDIRECTIONAL
        )

        # Right header controls (packed right-to-left: Settings at corner, Help, Chart, Desktop Shortcut, Refresh)
        self.settings_btn = Gtk.Button.new_from_icon_name("emblem-system-symbolic")
        self.settings_btn.connect("clicked", lambda _b: self.open_settings())
        header.pack_end(self.settings_btn)

        self.help_btn = Gtk.Button.new_from_icon_name("dialog-question-symbolic")
        self.help_btn.connect("clicked", lambda _b: self.toggle_help())
        header.pack_end(self.help_btn)

        self.mode_btn = Gtk.ToggleButton()
        self.mode_btn.set_icon_name("utilities-system-monitor-symbolic")
        self.mode_btn.set_active(self.settings.mode == "advanced")
        self.mode_btn.connect("toggled", self._on_mode_btn_toggled)
        header.pack_end(self.mode_btn)

        self.shortcut_btn = Gtk.Button.new_from_icon_name("insert-link-symbolic")
        self.shortcut_btn.set_visible(False)
        self.shortcut_btn.connect("clicked", self._on_create_desktop_shortcut_clicked)
        header.pack_end(self.shortcut_btn)

        self.refresh_btn = Gtk.Button.new_from_icon_name("view-refresh-symbolic")
        self.refresh_btn.connect("clicked", lambda _b: self._cancel_updates() or self.refresh_rates("refresh"))
        header.pack_end(self.refresh_btn)

        # Main scrollable content (NEVER horizontal policy avoids wrap-label layout loops)
        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        toolbar_view.set_content(scroll)

        main_box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=10)
        main_box.add_css_class("coincalc-root")
        main_box.set_margin_top(14)
        main_box.set_margin_bottom(14)
        main_box.set_margin_start(16)
        main_box.set_margin_end(16)
        scroll.set_child(main_box)

        # Outside click listener collapses calculator keypad in ALL modes (Manual and Automatic)
        outside_click = Gtk.GestureClick()
        outside_click.set_propagation_phase(Gtk.PropagationPhase.CAPTURE)
        outside_click.connect("pressed", self._on_window_click_capture)
        self.add_controller(outside_click)

        # Columns container + Add button
        cols_outer = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
        cols_outer.set_hexpand(True)
        cols_outer.set_vexpand(True)

        self.columns_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
        self.columns_box.set_hexpand(True)
        cols_outer.append(self.columns_box)

        self.add_col_btn = Gtk.Button.new_from_icon_name("list-add-symbolic")
        self.add_col_btn.add_css_class("coincalc-add-btn")
        self.add_col_btn.add_css_class("suggested-action")
        self.add_col_btn.connect("clicked", lambda _b: self._add_currency_column())
        cols_outer.append(self.add_col_btn)

        main_box.append(cols_outer)

        # Expandable calculator keypad
        self.keypad = CalculatorKeypad(
            on_key=self._on_keypad_key,
            on_collapse=self._collapse_keypad,
            collapse_label=tr(self.settings.language, "collapse_keypad"),
        )
        self.keypad.set_visible(self.settings.keypad_visible)
        self.keypad.set_reveal_child(self.settings.keypad_visible)
        main_box.append(self.keypad)

        # Status bar
        status_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
        status_box.set_margin_top(2)
        self.spinner = Gtk.Spinner()
        self.spinner.set_visible(False)
        status_box.append(self.spinner)

        self.status_label = Gtk.Label(xalign=0.0)
        self.status_label.add_css_class("dim-label")
        self.status_label.set_hexpand(True)
        status_box.append(self.status_label)

        self.offline_pill = Gtk.Label()
        self.offline_pill.add_css_class("coincalc-offline-pill")
        self.offline_pill.set_visible(False)
        status_box.append(self.offline_pill)

        self.report_err_btn = Gtk.Button()
        self.report_err_btn.add_css_class("flat")
        self.report_err_btn.add_css_class("coincalc-report-btn")
        self.report_err_btn.set_visible(False)
        self.report_err_btn.connect(
            "clicked", lambda _b: self._show_failures() if self._failures else self._show_error_report_dialog())
        status_box.append(self.report_err_btn)

        main_box.append(status_box)

        # Historical chart (Advanced mode — decoupled color from UI accent_color)
        self.chart = HistoryChartWidget(
            lang=self.settings.language,
            period=self.settings.chart_period,
            accent_color=self._get_chart_color_for_col(1),
            decimals=self.settings.decimals,
            on_period_changed=self._on_chart_period_changed,
            custom_start=self.settings.chart_custom_start,
            custom_end=self.settings.chart_custom_end,
            date_format=self.settings.date_format,
            time_format=self.settings.time_format,
            on_custom_dates_changed=self._on_custom_dates_changed,
            on_switch_chart_source=self._on_chart_source_switched,
            on_bottom_source_changed=self._on_chart_bottom_source_changed,
        )
        main_box.append(self.chart)

    def _build_compact_sources_popover(self) -> None:
        pop = Gtk.Popover()
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        box.set_margin_top(10)
        box.set_margin_bottom(10)
        box.set_margin_start(12)
        box.set_margin_end(12)
        box.set_size_request(240, -1)

        self._compact_pop_title = Gtk.Label(xalign=0.5)
        self._compact_pop_title.add_css_class("heading")
        box.append(self._compact_pop_title)
        mode = self._mode_selector()
        mode.set_homogeneous(True)
        box.append(mode)

        self._compact_src_title = Gtk.Label(xalign=0.5)
        self._compact_src_title.add_css_class("heading")
        self._compact_src_title.set_margin_top(4)
        box.append(self._compact_src_title)

        sw_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL)
        sw_box.add_css_class("linked")
        self._compact_fiat_btn = Gtk.ToggleButton()
        self._compact_fiat_btn.add_css_class("coincalc-mini-toggle")
        self._compact_fiat_btn.set_hexpand(True)
        self._compact_crypto_btn = Gtk.ToggleButton(group=self._compact_fiat_btn)
        self._compact_crypto_btn.add_css_class("coincalc-mini-toggle")
        self._compact_crypto_btn.set_hexpand(True)
        self._compact_fiat_btn.set_active(self.settings.source_view != "crypto")
        self._compact_crypto_btn.set_active(self.settings.source_view == "crypto")
        self._compact_fiat_btn.connect("toggled", lambda b: b.get_active() and self.src_fiat_btn.set_active(True))
        self._compact_crypto_btn.connect("toggled", lambda b: b.get_active() and self.src_crypto_btn.set_active(True))
        sw_box.append(self._compact_fiat_btn)
        sw_box.append(self._compact_crypto_btn)
        sw_box.set_homogeneous(True)
        box.append(sw_box)
        self.crypto_notice = Gtk.Label(wrap=True)
        self.crypto_notice.set_visible(False)
        box.append(self.crypto_notice)

        self._compact_fiat_dd = Gtk.DropDown.new_from_strings([p.name for p in PROVIDERS])
        self._compact_fiat_dd.set_selected(self.source_dropdown.get_selected())
        self._compact_fiat_dd.connect(
            "notify::selected",
            self._queue_wallet_selection, self.source_dropdown,
        )
        box.append(self._compact_fiat_dd)

        self._compact_crypto_dd = Gtk.DropDown.new_from_strings([p.name for p in CRYPTO_PROVIDERS])
        self._compact_crypto_dd.set_selected(self.crypto_source_dropdown.get_selected())
        self._compact_crypto_dd.connect(
            "notify::selected",
            self._queue_wallet_selection, self.crypto_source_dropdown,
        )
        box.append(self._compact_crypto_dd)

        self.compact_tax_check = Gtk.CheckButton()
        self.compact_tax_check.set_halign(Gtk.Align.CENTER)
        box.append(self.compact_tax_check)
        close = Gtk.Button(label="OK")
        close.connect("clicked", lambda _: pop.popdown())
        box.append(close)
        pop.set_child(box)
        self.sources_compact_btn.set_popover(pop)

    def _queue_wallet_selection(self, dropdown, _pspec, target):
        if self._syncing_header_sources:
            return
        index = dropdown.get_selected()
        if index == Gtk.INVALID_LIST_POSITION or index == target.get_selected():
            return

        def apply():
            # Let the nested dropdown finish dismissing before resizing its parent.
            if dropdown.get_selected() != index or target.get_selected() == index:
                return GLib.SOURCE_REMOVE
            keep_open = (target is self.source_dropdown and not self.pay_mode
                         and PROVIDERS[index].id == "wise")
            if not keep_open:
                self.sources_compact_btn.popdown()
            target.set_selected(index)
            return GLib.SOURCE_REMOVE

        GLib.idle_add(apply)

    def _mode_selector(self):
        row = Gtk.Box()
        row.add_css_class("linked")
        exchange = Gtk.ToggleButton()
        pay = Gtk.ToggleButton(group=exchange)
        exchange.set_active(True)
        self.mode_groups.append((exchange, pay))
        for button, paying in ((exchange, False), (pay, True)):
            button.add_css_class("coincalc-mini-toggle")
            button.connect("toggled", self._select_mode, paying)
            row.append(button)
        return row

    def _label_currency(self, col):
        locked = self.pay_mode and col.index > 0
        col.entry.set_editable(not locked)
        col.entry.set_can_focus(not locked)
        if not hasattr(col, "card_box"):
            col.card_box = Gtk.Expander()
            col.card_box.add_css_class("card")
            col.insert_child_after(col.card_box, col.expr_label)
            col.fallback_box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2, visible=False)
            col.insert_child_after(col.fallback_box, col.tax_box)
        eligible = locked and col.code in MARKETS and self.settings.currencies[0] in MARKETS
        col.card_box.set_visible(eligible)
        if eligible:
            col.card_box.set_label(tr(self.settings.language, "card_costs"))
            col.card_box.set_child(PaymentEditor(self.settings, col.code, self._on_card_changed))
            self._sync_fallback(col)
        else:
            col.fallback_box.set_visible(False)
        if col.index == 0 and not hasattr(col, "day_btn"):
            col.day_btn = Gtk.MenuButton()
            col.insert_child_after(col.day_btn, col.tax_box)
        if hasattr(col, "day_btn"):
            col.day_btn.set_visible(self.pay_mode and col.index == 0)
            self._sync_day(col)
        col.crypto_btn.set_sensitive(not self.pay_mode)
        origin = (col.index == 0) != self.pay_mode
        label = tr(self.settings.language, "currency_origin" if origin else "currency_destination")
        col.role_label.set_text(label if col.index == 0 else f"{label} {col.index}")

    def _sync_day(self, col):
        """The date of the purchase, and the calendar to change it."""
        t = lambda key: tr(self.settings.language, key)
        col.day_btn.set_label(
            f"{t('purchase_date')} · {self._date_text(self.purchase_day) or t('purchase_today')}")
        calendar = Gtk.Calendar()
        if self.purchase_day:
            calendar.select_day(GLib.DateTime.new_from_iso8601(f"{self.purchase_day}T12:00:00Z", None))
        today = Gtk.Button(label=t("purchase_today"))
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        box.append(calendar)
        box.append(today)
        popover = Gtk.Popover(child=box)
        col.day_btn.set_popover(popover)

        def choose(day):
            popover.popdown()
            if day > date.today().isoformat():
                self._toast_overlay.add_toast(Adw.Toast.new(t("custom_date_future")))
                return
            self._set_purchase_day("" if day == date.today().isoformat() else day)
        calendar.connect("day-selected", lambda c: choose(c.get_date().format("%Y-%m-%d")))
        today.connect("clicked", lambda _b: choose(date.today().isoformat()))

    def _set_purchase_day(self, day):
        if day == self.purchase_day:
            return
        self.purchase_day = day
        GLib.idle_add(self._sync_day, self._columns[0])  # after the calendar closes
        self._recalculate_all()
        if not self._stay_offline:  # choosing the date asks for its quotes
            self._start_update(Update(rates=True, official=self._needs_official()))

    def _day(self):
        """Date of the purchase when it is not today."""
        return self.purchase_day if self.pay_mode else ""

    def _past_quotes(self):
        """The quotes of that date for this purchase currency, or none."""
        same = (self._past.get("day"), self._past.get("base")) == (self._day(), self.settings.currencies[0])
        return self._past if same else {}

    def _sync_fallback(self, col):
        """What to do without an official rate, for the card in this column."""
        while child := col.fallback_box.get_first_child():
            col.fallback_box.remove(child)
        scopes = (card_id(col.code, self.settings.cards.get(col.code, {})), col.code)
        col.fallback_box.append(preference_menu(self.settings, "fallback", scopes, self._refresh_editors))

    def _refresh_editors(self):
        for col in self._columns:
            if isinstance(editor := col.card_box.get_child(), PaymentEditor):
                editor.refresh()
                self._sync_fallback(col)
        self._recalculate_all()

    def _on_card_changed(self):
        self._recalculate_all()
        for col in self._columns:
            if col.card_box.get_visible():
                self._sync_fallback(col)
        seen, self._cards_seen = self._cards_seen, self._complete_cards()
        new = [code for code, card in self._cards_seen.items() if seen.get(code) != card]
        if new:
            self.refresh_rates("select", new, "official" if self._needs_official() else "")
            GLib.idle_add(self._show_incident)

    def _complete_cards(self):
        cards = self.settings.cards
        return {code: card.id for code in cards if code in MARKETS and (card := card_in_use(code, cards))}

    def _needs_official(self):
        """The official rate is only for a selected card that requires it."""
        codes = self.settings.currencies
        return self.pay_mode and needs_official(codes[0], self.settings.cards, codes[1:])

    def _on_catalog_changed(self):
        self._refresh_editors()  # another catalog can have other issuers
        self._cards_seen = self._complete_cards()

    def _on_ptax(self, base, quote):
        stored = self.cache.get_provider(ptax_key(base))
        if not stored or stored["updated_at"] <= quote.updated_at:
            self.cache.set_provider(ptax_key(base), quote.base, quote.rates, quote.updated_at)
        self._recalculate_all()
        return False

    def _date_text(self, raw):
        s = self.settings
        if len(raw) == 10:  # a validity date has no time
            return format_date(raw, s.language, s.date_format)
        return format_datetime_str(raw, s.language, s.date_format, s.time_format) if raw else ""

    def _select_mode(self, button, paying):
        if not button.get_active() or paying == self.pay_mode:
            return
        msg = tr(self.settings.language, "crypto_exchange_only")
        if paying and any(is_crypto(code) for code in self.settings.currencies):
            for group in self.mode_groups:
                group[0].set_active(True)
            self._toast_overlay.add_toast(Adw.Toast.new(msg))
            return
        self.pay_mode = paying
        self.crypto_notice.set_visible(paying)
        if paying:
            self._toast_overlay.add_toast(Adw.Toast.new(msg))
        for btn in (self.src_crypto_btn, self._compact_crypto_btn):
            btn.set_sensitive(not paying)
            btn.set_tooltip_text(msg if paying else None)
        fiat = paying or self.settings.source_view != "crypto"
        self._forcing_view = True
        try:
            (self.src_fiat_btn if fiat else self.src_crypto_btn).set_active(True)
            (self._compact_fiat_btn if fiat else self._compact_crypto_btn).set_active(True)
        finally:
            self._forcing_view = False
        self.settings.active_column = 0
        self.settings.last_amount = self._columns[0].get_value_text()
        for col in self._columns:
            col.set_active(col.index == 0)
            self._label_currency(col)
        for group in self.mode_groups:
            group[int(paying)].set_active(True)
        self._update_tax_visibility()
        self._update_window_geometry()
        self._recalculate_all()
        self.refresh_rates()
        GLib.idle_add(self._show_incident)

    def _update_responsive_header(self) -> None:
        w = self.get_width() or self.get_default_size()[0] or 760
        narrow = w < 850 or w < self.get_height()
        self.source_pill.set_visible(not narrow)
        self.sources_compact_btn.set_visible(narrow)

    def _get_chart_color_for_col(self, idx: int) -> str:
        valid_hexes = [h for _n, h in CHART_COLOR_PRESETS]
        saved = str(self.settings.chart_line_colors.get(str(idx), "")).lower()
        if saved in [h.lower() for h in valid_hexes]:
            return saved
        used = {
            str(v).lower()
            for k, v in self.settings.chart_line_colors.items()
            if k != str(idx)
        }
        chosen = next((h for h in valid_hexes if h.lower() not in used), valid_hexes[idx % len(valid_hexes)])
        self.settings.chart_line_colors[str(idx)] = chosen
        return chosen

    def _sync_column_constraints(self) -> None:
        all_codes = set(self.settings.currencies)
        charts_vis = self.settings.mode == "advanced" and len(self._columns) >= 2
        used_colors: dict[int, str] = {}
        for i in range(1, len(self._columns)):
            used_colors[i] = self._get_chart_color_for_col(i)
        for i, col in enumerate(self._columns):
            col.set_disabled_currencies(all_codes - {col.code})
            col_hex = used_colors.get(i, CHART_COLOR_PRESETS[0][1])
            others = {v for k, v in used_colors.items() if k != i}
            col.set_chart_color_state(charts_vis, col_hex, others)
        if 1 in used_colors:
            self.chart.set_style(used_colors[1], self.settings.decimals)

    def _on_col_chart_color_changed(self, idx: int, hex_color: str) -> None:
        self.settings.chart_line_colors[str(idx)] = hex_color.lower()
        self.settings.save()
        self._sync_column_constraints()

    def _rebuild_columns(self, animate: bool = True) -> None:
        while True:
            child = self.columns_box.get_first_child()
            if child is None:
                break
            self.columns_box.remove(child)
        self._columns.clear()

        currencies = self.settings.currencies
        n = len(currencies)
        self.add_col_btn.set_visible(n < 4)

        for idx, code in enumerate(currencies):
            saved_scale = self.settings.column_scales.get(str(idx))
            col = CurrencyColumn(
                index=idx,
                code=code,
                lang=self.settings.language,
                scale_name=saved_scale,
                on_currency_changed=self._on_col_currency_changed,
                on_value_changed=self._on_col_value_changed,
                on_focus=self._on_col_focus,
                on_remove=self._on_col_remove,
                on_copy_formatted=self._format_column_summary,
                on_copy_formula=self._format_column_formula,
                on_scale_changed=self._on_col_scale_changed,
                pick_currency=self._pick_free_currency,
                display_mode=self.settings.currency_display_mode,
                on_toggle_keypad=self.toggle_keypad,
                on_costs_help=self._show_costs,
                on_chart_color_changed=self._on_col_chart_color_changed,
                chart_color=self._get_chart_color_for_col(idx) if idx >= 1 else CHART_COLOR_PRESETS[0][1],
                disabled_currencies=set(currencies) - {code},
            )
            self._label_currency(col)
            col.set_removable(n > 2)
            col.set_active(idx == self.settings.active_column)
            self._columns.append(col)

            if animate and idx == n - 1 and n > 2:
                rev = Gtk.Revealer(
                    transition_type=Gtk.RevealerTransitionType.SLIDE_RIGHT,
                    transition_duration=220,
                    reveal_child=False,
                )
                rev.set_hexpand(True)
                rev.set_child(col)
                self.columns_box.append(rev)
                GLib.idle_add(lambda r=rev: r.set_reveal_child(True) and False)
            else:
                self.columns_box.append(col)

            if idx < n - 1:
                swap_btn = Gtk.Button.new_from_icon_name("object-flip-horizontal-symbolic")
                swap_btn.add_css_class("flat")
                swap_btn.add_css_class("coincalc-swap-btn")
                swap_btn.set_valign(Gtk.Align.CENTER)
                set_tip(swap_btn, tr(self.settings.language, "swap_tooltip"))
                swap_btn.connect("clicked", lambda _b, i=idx: self._swap_adjacent(i))
                self.columns_box.append(swap_btn)

        active_idx = 0 if self.pay_mode else self.settings.active_column
        if 0 <= active_idx < len(self._columns):
            self._columns[active_idx].set_value_text(self.settings.last_amount)
            self._recalculate_all()

        self._update_tax_visibility()
        self._sync_column_constraints()
        self._refresh_chart()

    def _update_tax_visibility(self) -> None:
        is_fiat_view = self.pay_mode or self.settings.source_view != "crypto"
        self.source_dropdown.set_visible(is_fiat_view)
        self.crypto_source_dropdown.set_visible(not is_fiat_view)
        if hasattr(self, "_compact_fiat_dd"):
            self._compact_fiat_dd.set_visible(is_fiat_view)
            self._compact_crypto_dd.set_visible(not is_fiat_view)
        info = PROVIDER_MAP.get(self.settings.source)
        self.tax_check.set_visible(not self.pay_mode and is_fiat_view and bool(info and info.supports_tax_option)
                                   and not any(is_crypto(code) for code in self.settings.currencies))

    def _update_translations(self) -> None:
        lang = self.settings.language
        self.src_fiat_btn.set_label(tr(lang, "cat_fiat"))
        self.src_crypto_btn.set_label(tr(lang, "cat_crypto"))
        self.sources_compact_btn.set_child(Gtk.Image.new_from_file(str(ROOT_DIR / "assets" / "wallet.svg")))
        set_tip(self.sources_compact_btn, tr(lang, "sources_popup_title"))
        for exchange, pay in self.mode_groups:
            exchange.set_label(tr(lang, "mode_exchange"))
            pay.set_label(tr(lang, "mode_pay"))
        self.crypto_notice.set_text(tr(lang, "crypto_exchange_only"))
        self._compact_pop_title.set_text(tr(lang, "financial_mode"))
        self._compact_fiat_btn.set_label(tr(lang, "cat_fiat"))
        self._compact_crypto_btn.set_label(tr(lang, "cat_crypto"))
        self._compact_src_title.set_text(tr(lang, "quote_source_title"))
        self.tax_check.set_label(tr(lang, "with_tax"))
        self.tax_check.set_tooltip_text(tr(lang, "with_tax_tooltip"))
        set_tip(self.refresh_btn, f"{tr(lang, 'refresh')} (Ctrl+R)")
        set_tip(self.shortcut_btn, tr(lang, "desktop_shortcut_btn_tooltip"))
        set_tip(self.settings_btn, f"{tr(lang, 'settings')} (Ctrl+, / Ctrl+S)")
        set_tip(self.help_btn, f"{tr(lang, 'help_tooltip')} (Ctrl+H)")
        set_tip(self.add_col_btn, tr(lang, "add_currency"))
        self.offline_pill.set_text(tr(lang, "offline_cache"))
        self._sync_report_button()
        set_tip(self.mode_btn, f"{tr(lang, 'show_charts')} (Ctrl+G)")
        self.keypad.update_translations(tr(lang, "collapse_keypad"))
        for col in self._columns:
            col.update_translations(lang)
        self._sync_column_constraints()
        self.chart.update_translations(lang, self.settings.date_format, self.settings.time_format)
        self._update_status_label()

    def _update_status_label(self) -> None:
        lang = self.settings.language
        if self._updated_at:
            formatted_ts = format_datetime_str(
                self._updated_at,
                lang,
                self.settings.date_format,
                self.settings.time_format,
            )
            self.status_label.set_text(f"{tr(lang, 'last_update')} {formatted_ts}")
        else:
            self.status_label.set_text("")
        self.offline_pill.set_visible(self._is_offline)

    def _update_window_geometry(self) -> None:
        if self.is_maximized():
            return
        base_w, base_h = self._simple_size
        has_scales = any(col.scale_box.get_visible() for col in self._columns)
        has_tax_row = self.pay_mode or self.settings.wise_tax_applies(self.pay_mode)
        if has_scales and has_tax_row:
            base_h = max(base_h, 436)
        elif has_scales:
            base_h = max(base_h, 416)
        elif has_tax_row:
            base_h = max(base_h, 404)
        custom_h = 56 if (self.settings.mode == "advanced" and self.settings.chart_period == "custom") else 0
        chart_h = 330 if self.settings.mode == "advanced" else 0
        extra_h = (285 if self.settings.keypad_visible else 0) + chart_h + custom_h
        target_w = max(760, base_w)
        target_h = max(340, base_h + extra_h)
        self._programmatic_resize = True
        self.set_default_size(target_w, target_h)
        GLib.timeout_add(80, self._clear_programmatic_resize)

    def _clear_programmatic_resize(self) -> bool:
        self._programmatic_resize = False
        return False

    def _sync_mode_ui(self) -> None:
        is_adv = self.settings.mode == "advanced"
        self.mode_btn.set_active(is_adv)
        set_tip(self.mode_btn, f"{tr(self.settings.language, 'show_charts')} (Ctrl+G)")
        if self._collapse_chart_id is not None:
            GLib.source_remove(self._collapse_chart_id)
            self._collapse_chart_id = None
        if is_adv:
            self.chart.set_transition_type(Gtk.RevealerTransitionType.SLIDE_DOWN)
            self.chart.set_visible(True)
            self.chart.set_reveal_child(True)
            self._sync_column_constraints()
            self._update_window_geometry()
            self._refresh_chart()
        else:
            # Cancel any in-flight history fetch and collapse without SLIDE_DOWN
            # to prevent GTK4 ScrolledWindow/DrawingArea allocation loops.
            self._hist_seq += 1
            self.chart.set_transition_type(Gtk.RevealerTransitionType.NONE)
            self.chart.set_reveal_child(False)
            self.chart.set_visible(False)
            self._sync_column_constraints()
            self._update_window_geometry()

    # --- Event handlers ---

    def _on_source_view_toggled(self, btn: Gtk.ToggleButton, view: str) -> None:
        if not btn.get_active():
            return
        if getattr(self, "_forcing_view", False) or self.pay_mode:
            return
        self.settings.source_view = view
        self._syncing_header_sources = True
        try:
            if hasattr(self, "_compact_fiat_btn"):
                self._compact_fiat_btn.set_active(view != "crypto")
                self._compact_crypto_btn.set_active(view == "crypto")
        finally:
            self._syncing_header_sources = False
        self.settings.save()
        self._update_tax_visibility()
        self._recalculate_all()

    def _on_source_changed(self, dropdown: Gtk.DropDown, _pspec) -> None:
        if self._syncing_header_sources:
            return
        idx = dropdown.get_selected()
        if 0 <= idx < len(PROVIDERS):
            self.settings.source = PROVIDERS[idx].id
            self._syncing_header_sources = True
            try:
                if hasattr(self, "_compact_fiat_dd"):
                    self._compact_fiat_dd.set_selected(idx)
            finally:
                self._syncing_header_sources = False
            if self.settings.chart_source_sync == "auto":
                self._chart_source_override = None
                self.settings.chart_source = ""
            self._user_selected_chart_period = False
            log_event("SOURCE", f"Changed fiat source to {self.settings.source}")
            self.settings.save()
            self._update_tax_visibility()
            self._load_cached_rates()
            self.refresh_rates("select")
            self._refresh_chart()

    def _on_crypto_source_changed(self, dropdown: Gtk.DropDown, _pspec) -> None:
        if self._syncing_header_sources:
            return
        idx = dropdown.get_selected()
        if 0 <= idx < len(CRYPTO_PROVIDERS):
            self.settings.crypto_source = CRYPTO_PROVIDERS[idx].id
            self._syncing_header_sources = True
            try:
                if hasattr(self, "_compact_crypto_dd"):
                    self._compact_crypto_dd.set_selected(idx)
            finally:
                self._syncing_header_sources = False
            if self.settings.chart_source_sync == "auto":
                self._chart_source_override = None
                self.settings.chart_source = ""
            self._user_selected_chart_period = False
            log_event("SOURCE", f"Changed crypto source to {self.settings.crypto_source}")
            self.settings.save()
            self.refresh_rates("select")
            self._refresh_chart()

    def _on_col_scale_changed(self, idx: int, scale_name: str) -> None:
        self.settings.column_scales[str(idx)] = scale_name
        self.settings.chosen_units.pop(self._columns[idx].code, None)
        self.settings.save()
        self._recalculate_all()

    def _fit_unit(self, idx: int, value: float) -> None:
        """Shows a small crypto amount in the smallest unit, and goes back to the chosen one when it fits."""
        col, chosen_units = self._columns[idx], self.settings.chosen_units
        chosen = chosen_units.get(col.code, col.scale_name)
        unit = fitting_unit(col.code, chosen, value, self.settings.decimals, self.settings.crypto_unit == "auto")
        if unit is None or unit == col.scale_name:
            return
        if unit == chosen:
            chosen_units.pop(col.code, None)
        else:
            chosen_units[col.code] = chosen
        col.show_unit(unit)
        self.settings.column_scales[str(idx)] = unit
        self.settings.save()

    def _apply_current_theme(self) -> None:
        apply_theme(
            self.settings.theme,
            self.settings.accent_color,
            self.settings.font_color_mode,
            self.settings.font_color,
            zoom_percent=self.settings.zoom_percent,
            window_scale=self._window_scale,
            bg_color_mode=self.settings.bg_color_mode,
            bg_color=self.settings.bg_color,
            auto_contrast=self.settings.auto_contrast,
        )

    def _on_ctrl_scroll(self, ctrl: Gtk.EventControllerScroll, _dx: float, dy: float) -> bool:
        state = ctrl.get_current_event_state()
        if not (state & Gdk.ModifierType.CONTROL_MASK):
            return False
        cur = self.settings.zoom_percent
        if dy < 0:
            nxt = next((z for z in ZOOM_STEPS if z > cur), ZOOM_STEPS[-1])
        else:
            nxt = next((z for z in reversed(ZOOM_STEPS) if z < cur), ZOOM_STEPS[0])
        if nxt != cur:
            self.settings.zoom_percent = nxt
            self.settings.save()
            self._apply_current_theme()
        return True

    def reset_zoom(self) -> None:
        self.settings.zoom_percent = 100
        self.settings.save()
        self._apply_current_theme()

    def _schedule_resize_scale(self) -> None:
        if self._programmatic_resize:
            return
        if self._resize_debounce_id is not None:
            GLib.source_remove(self._resize_debounce_id)
        self._resize_debounce_id = GLib.timeout_add(160, self._on_window_resized)

    def _on_window_resized(self) -> bool:
        self._resize_debounce_id = None
        self._update_responsive_header()
        if self._programmatic_resize:
            return False
        w = self.get_width() or 760
        h = self.get_height() or 380
        is_max = self.is_maximized()
        scale = 1.0
        if is_max or (w > 960 and h > 560):
            scale = min(1.26, max(1.0, min(w / 920.0, h / 500.0)))
        if abs(scale - self._window_scale) > 0.04:
            self._window_scale = scale
            self._apply_current_theme()
        return False

    def _on_tax_toggled(self, btn: Gtk.CheckButton) -> None:
        self.settings.wise_with_tax = btn.get_active()
        # Keep the 1st block (index 0) as the reference so toggling tax only updates blocks 2..N
        self.settings.active_column = 0
        if self._columns:
            self.settings.last_amount = self._columns[0].get_value_text()
            for i, col in enumerate(self._columns):
                col.set_active(i == 0)
        self.settings.save()
        self._update_window_geometry()
        self._recalculate_all()
        self.refresh_rates()

    def _on_mode_btn_toggled(self, btn: Gtk.ToggleButton) -> None:
        self.settings.mode = "advanced" if btn.get_active() else "simple"
        log_event("MODE", f"Switched to {self.settings.mode}")
        self.settings.save()
        self._sync_mode_ui()

    def toggle_mode(self) -> None:
        self.mode_btn.set_active(not self.mode_btn.get_active())

    def toggle_help(self) -> None:
        lang = self.settings.language
        win = Adw.Window(
            transient_for=self,
            modal=True,
            title=tr(lang, "help_tooltip"),
            default_width=440,
            default_height=340,
        )
        tv = Adw.ToolbarView()
        tv.add_top_bar(Adw.HeaderBar())

        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=10)
        box.set_margin_top(16)
        box.set_margin_bottom(20)
        box.set_margin_start(18)
        box.set_margin_end(18)

        lb = Gtk.ListBox()
        lb.add_css_class("boxed-list")
        lb.set_selection_mode(Gtk.SelectionMode.NONE)
        for row in (tutorials_row(lang), shortcuts_row(lang), about_row(lang, win)):
            lb.append(row)
        box.append(lb)

        scroll.set_child(box)
        tv.set_content(scroll)
        win.set_content(tv)
        win.present()

    def _set_keypad_visible(self, visible: bool) -> None:
        if self._collapse_keypad_id is not None:
            GLib.source_remove(self._collapse_keypad_id)
            self._collapse_keypad_id = None
        if self.settings.keypad_visible == visible and self.keypad.get_visible() == visible:
            return
        self.settings.keypad_visible = visible
        self.settings.save()
        if visible:
            self.keypad.set_transition_type(Gtk.RevealerTransitionType.SLIDE_DOWN)
            self.keypad.set_visible(True)
            self.keypad.set_reveal_child(True)
            self._update_window_geometry()
        else:
            self.keypad.set_transition_type(Gtk.RevealerTransitionType.NONE)
            self.keypad.set_reveal_child(False)
            self.keypad.set_visible(False)
            self._update_window_geometry()

    def _collapse_keypad(self) -> None:
        self._set_keypad_visible(False)

    def toggle_keypad(self) -> None:
        self._set_keypad_visible(not self.settings.keypad_visible)

    def _on_window_click_capture(self, _gesture: Gtk.GestureClick, _n_press: int, x: float, y: float) -> None:
        if not self.settings.keypad_visible:
            return
        picked = self.pick(x, y, Gtk.PickFlags.DEFAULT)
        if picked is not None:
            if picked == self.keypad or picked.is_ancestor(self.keypad):
                return
            for col in self._columns:
                if picked == col.entry or picked.is_ancestor(col.entry):
                    return
        self._set_keypad_visible(False)

    def _on_keypad_key(self, token: str) -> None:
        idx = 0 if self.pay_mode else self.settings.active_column
        if 0 <= idx < len(self._columns):
            self._columns[idx].apply_keypad_token(token, self.settings.decimals)

    def _on_col_focus(self, idx: int) -> None:
        if self.pay_mode and idx > 0:
            return
        if self.settings.desktop_calc_behavior == "auto":
            self._set_keypad_visible(True)
        if idx == self.settings.active_column:
            return
        self.settings.active_column = idx
        self.settings.last_amount = self._columns[idx].get_value_text()
        self.settings.save()
        for i, col in enumerate(self._columns):
            col.set_active(i == idx)
        if self.settings.source == "wise":
            self.refresh_rates()

    def _on_col_currency_changed(self, idx: int, code: str) -> None:
        self.settings.currencies[idx] = code
        for col in self._columns:
            self._label_currency(col)
        self.settings.column_scales.pop(str(idx), None)
        self._chart_source_override = None
        if not self.pay_mode:
            crypto = is_crypto(code)
            self.settings.source_view = "crypto" if crypto else "fiat"
            (self.src_crypto_btn if crypto else self.src_fiat_btn).set_active(True)
        self._update_tax_visibility()
        self.settings.save()
        self._sync_column_constraints()
        self._update_window_geometry()
        self._recalculate_all()
        self.refresh_rates("select", [code] if idx else [])
        self._refresh_chart()

    def _on_col_value_changed(self, idx: int, text: str) -> None:
        if self.pay_mode and idx > 0:
            return
        self.settings.active_column = idx
        self.settings.last_amount = text
        self.settings.save()
        for i, col in enumerate(self._columns):
            col.set_active(i == idx)
        self._recalculate_all()

        if self.settings.shares_amount(self.pay_mode) or self.settings.asks_to_share(self.pay_mode):
            if self._wise_debounce_id:
                GLib.source_remove(self._wise_debounce_id)
            self._wise_debounce_id = GLib.timeout_add(450, self._debounced_wise_refresh)

    def _debounced_wise_refresh(self) -> bool:
        self._wise_debounce_id = None
        self.refresh_rates("typing")
        return False

    def _pick_calculable_fiat(self, used: set[str], available_rates: dict[str, float] | None = None) -> str:
        rates_map = available_rates if available_rates is not None else self._rates
        pool = [c for c in DEFAULT_EXTRA_CURRENCIES if not is_crypto(c)] + [
            c.code for c in CURRENCIES if c.category == "fiat" and c.code not in DEFAULT_EXTRA_CURRENCIES
        ]
        if rates_map:
            calculable = next((c for c in pool if c not in used and c in rates_map), None)
            if calculable:
                return calculable
        return next((c for c in pool if c not in used), "EUR")

    def _pick_free_currency(self, idx: int, category: str) -> str:
        others = {code for i, code in enumerate(self.settings.currencies) if i != idx}
        if category == "crypto":
            return first_free_crypto(others)
        # Replaced after the next quote if the source does not have it.
        self._last_added_currency = fiat_after_crypto(others, self._rates)
        return self._last_added_currency

    def _add_currency_column(self) -> None:
        if len(self.settings.currencies) >= 4:
            return
        used = set(self.settings.currencies)
        next_code = self._pick_calculable_fiat(used)
        self._last_added_currency = next_code
        self.settings.currencies.append(next_code)
        self.settings.save()
        self._rebuild_columns(animate=True)
        self.refresh_rates("select", [next_code])

    def _on_col_remove(self, idx: int) -> None:
        if len(self.settings.currencies) <= 2:
            return
        self.settings.currencies.pop(idx)
        self.settings.column_scales = {
            str(int(k) - (int(k) > idx)): v for k, v in self.settings.column_scales.items() if int(k) != idx
        }
        if self.settings.active_column >= len(self.settings.currencies):
            self.settings.active_column = 0
        self.settings.save()
        self._rebuild_columns(animate=False)
        self.refresh_rates()

    def _swap_adjacent(self, left_idx: int) -> None:
        right_idx = left_idx + 1
        if right_idx >= len(self.settings.currencies):
            return
        c = self.settings.currencies
        c[left_idx], c[right_idx] = c[right_idx], c[left_idx]
        # The units follow the currencies, as the amount does.
        swapped = {str(left_idx): str(right_idx), str(right_idx): str(left_idx)}
        self.settings.column_scales = {swapped.get(k, k): v for k, v in self.settings.column_scales.items()}
        lc_left = self._get_chart_color_for_col(left_idx) if left_idx >= 1 else ""
        lc_right = self._get_chart_color_for_col(right_idx)
        if left_idx >= 1 and lc_right:
            self.settings.chart_line_colors[str(left_idx)] = lc_right
            self.settings.chart_line_colors[str(right_idx)] = lc_left
        if self.settings.active_column == left_idx:
            self.settings.active_column = right_idx
        elif self.settings.active_column == right_idx:
            self.settings.active_column = left_idx
        self.settings.save()
        self._rebuild_columns(animate=False)
        if self.settings.mode == "advanced" and len(self.settings.currencies) <= 2:
            self._refresh_chart()
        if self.settings.source == "wise":
            self.refresh_rates()

    def _on_chart_period_changed(self, period: str) -> None:
        self._user_selected_chart_period = True
        self.settings.chart_period = period
        self.settings.save()
        self._update_window_geometry()
        self._refresh_chart()

    def _on_custom_dates_changed(self, start_iso: str, end_iso: str) -> None:
        self.settings.chart_custom_start = start_iso
        self.settings.chart_custom_end = end_iso
        self.settings.save()
        self._refresh_chart()

    def _on_chart_source_switched(self, source_id: str, pts: list[HistoryPoint]) -> None:
        self._chart_source_override = source_id
        self.settings.chart_source = source_id
        self.settings.save()
        if len(self.settings.currencies) >= 2:
            base, target = self.settings.currencies[0], self.settings.currencies[1]
            has_crypto = is_crypto(base) or is_crypto(target)
            auto_mode = self.settings.chart_fallback_mode == "auto"
            self.chart.update_source_support(source_id, has_crypto=has_crypto, auto_mode=auto_mode)
            self.chart.set_data(base, target, pts, source_id, support_source_id=source_id)

    def _on_chart_bottom_source_changed(self, new_source_id: str) -> None:
        def _apply(sync_quotes: bool) -> None:
            if sync_quotes:
                self._chart_source_override = None
                self.settings.chart_source = ""
                if new_source_id in [p.id for p in CRYPTO_PROVIDERS]:
                    cidx = next((i for i, p in enumerate(CRYPTO_PROVIDERS) if p.id == new_source_id), None)
                    if cidx is not None:
                        self.settings.crypto_source = new_source_id
                        self.crypto_source_dropdown.set_selected(cidx)
                else:
                    sidx = next((i for i, p in enumerate(PROVIDERS) if p.id == new_source_id), None)
                    if sidx is not None:
                        self.settings.source = new_source_id
                        self.source_dropdown.set_selected(sidx)
                self.settings.save()
                self._update_tax_visibility()
                self.refresh_rates("select")
            else:
                self._chart_source_override = new_source_id
                self.settings.chart_source = new_source_id
                self.settings.save()
            self._user_selected_chart_period = False
            self._refresh_chart()

        if not self.settings.chart_sync_prompted:
            lang = self.settings.language
            dlg = Adw.MessageDialog(
                transient_for=self,
                heading=tr(lang, "chart_sync_prompt_title"),
                body=tr(lang, "chart_sync_prompt_body"),
            )
            dlg.add_response("no", tr(lang, "chart_sync_no"))
            dlg.add_response("yes", tr(lang, "chart_sync_yes"))
            dlg.set_response_appearance("yes", Adw.ResponseAppearance.SUGGESTED)

            def _on_resp(_d: Adw.MessageDialog, resp: str) -> None:
                self.settings.chart_sync_prompted = True
                sync_yes = resp == "yes"
                self.settings.chart_source_sync = "auto" if sync_yes else "manual"
                self.settings.save()
                _apply(sync_yes)

            dlg.connect("response", _on_resp)
            dlg.present()
            return

        _apply(self.settings.chart_source_sync == "auto")

    # --- Rate calculation & fetching ---

    def _load_cached_rates(self) -> None:
        cached = self.cache.get_provider(self.settings.source)
        if cached:
            self._base_currency = cached.get("base", "USD")
            self._rates = {k: float(v) for k, v in cached.get("rates", {}).items()}
            self._rate_source = self.settings.source
            self._updated_at = cached.get("updated_at", "")
            self._wise_fees = cached.get("extra", {}).get("wise_fees", {})
            self._is_offline = True
            self._recalculate_all()
            self._update_status_label()

    def _get_pair_rate(self, src: str, tgt: str) -> float | None:
        if src == tgt:
            return 1.0
        if not self._rates:
            return None
        if src == self._base_currency and tgt in self._rates:
            return self._rates[tgt]
        if src in self._rates and tgt in self._rates and self._rates[src] > 0:
            return self._rates[tgt] / self._rates[src]
        return None

    def _recalculate_all(self) -> None:
        active_idx = 0 if self.pay_mode else self.settings.active_column
        if not (0 <= active_idx < len(self._columns)):
            return
        active_col = self._columns[active_idx]
        active_code = active_col.code
        active_scale = get_scale_factor(active_code, active_col.scale_name)
        expression = active_col.get_value_text()
        raw_amount = evaluate_expression(expression)
        amount = (raw_amount * active_scale) if raw_amount is not None else None
        decimals = self.settings.decimals
        auto_unit = self.settings.crypto_unit == "auto"

        for idx, col in enumerate(self._columns):
            col.payment_details = ""
            col.unofficial = False
            col.official_date = ""
            col.tax_help_btn.set_visible(not self.pay_mode)
            if hasattr(col, "fallback_box"):
                col.fallback_box.set_visible(False)
            col_scale = get_scale_factor(col.code, col.scale_name)
            if idx == active_idx:
                col.set_tax_info("")
                # Show direct -> inverse rate with first neighbor
                other_idx = 1 if idx == 0 else 0
                if other_idx < len(self._columns):
                    other_code = self._columns[other_idx].code
                    r = self._get_pair_rate(active_code, other_code)
                    if r and not self.pay_mode:
                        col.set_rate_info(f"1 {active_code} = {rate_text(r, other_code, decimals, auto_unit)}")
                    else:
                        col.set_rate_info("")
                continue

            if amount is None:
                col.set_value_text("")
                col.set_rate_info("")
                col.set_tax_info("")
                continue

            rate = self._get_pair_rate(active_code, col.code)
            quote = None
            if self.pay_mode:
                day, past = self._day(), self._past_quotes()
                source, updated_at = self._rate_source, self._updated_at
                ptax = self.cache.get_provider(ptax_key(active_code))
                if day:  # never the quotes of today
                    rate, updated_at, source = past.get("rates", {}).get(col.code, (None, "", ""))
                    ptax = past.get("ptax")
                # A manual rate must work even without an online one.
                quote = card_cost(active_code, col.code, expression, active_scale, col_scale, decimals,
                                  rate, source, updated_at,
                                  self.settings.cards.get(col.code, {}), ptax,
                                  self.settings.card_prefs, self.settings.tariff_tolerance_days,
                                  self.settings.quote_days, day)
                if quote:
                    col.card_box.set_label(selected(col.code, self.settings.cards.get(col.code, {}))["brand"])
                    col.unofficial = quote.unofficial
                    col.official_date = quote.official_date
                    col.fallback_box.set_visible(quote.unofficial)
            if quote and quote.display is None:
                card = card_id(col.code, self.settings.cards.get(col.code, {}))
                waiting = preference(self.settings.card_prefs, "fallback", card, col.code)[0] == "wait"
                col.set_value_text("—")
                col.set_rate_info("")
                notice = quote.notice(self.settings.language, waiting, self._date_text)
                col.payment_details = quote.explain(
                    self.settings.language, self._provider_name, self._date_text, notice)
                col.tax_help_btn.set_visible(bool(col.payment_details))
                col.set_tax_info(notice, tooltip=tr(self.settings.language, "card_costs"))
                continue
            if rate is None and quote is None:
                col.set_value_text("—")
                col.set_rate_info("")
                col.set_tax_info("")
                continue

            effective_rate = rate
            tax_note = ""
            tax_tip = ""
            if self.settings.wise_tax_applies(self.pay_mode) and self._wise_fees:
                wf = self._wise_fees.get(col.code) if active_code == self._base_currency else None
                if wf:
                    effective_rate = wf.get("effective_rate", rate)
                    if wf.get("fee_pct") and amount > 0:
                        tax_note, col.payment_details = wise_costs(
                            active_code, col.code, amount, rate, wf, self.settings.language, self._date_text(self._updated_at),
                            self._date_text)
                        tax_tip = tr(self.settings.language, "wise_fees")

            if self.pay_mode:
                if quote:
                    tax_note = tr(self.settings.language, "card_total" if quote.status == "total" else "card_partial")
                else:
                    tax_note = tr(self.settings.language, "card_unavailable")
            if not quote:
                self._fit_unit(idx, amount * effective_rate)
                col_scale = get_scale_factor(col.code, col.scale_name)
            converted = quote.display if quote else run_core(
                11, expression, effective_rate, active_scale, col_scale, decimals)
            if converted is None:
                col.set_value_text("—")
            else:
                whole, dot, fraction = converted.partition(".")
                col.set_value_text(f"{int(whole):,}{dot}{fraction}" if whole != "-0" else converted)
            if self.pay_mode and quote:
                lang = self.settings.language
                tax_note += f" · {col.get_value_text()} {col.code}"
                tax_tip = tr(lang, "card_costs")
                col.payment_details = quote.explain(lang, self._provider_name, self._date_text, tax_note)
                tax_note = quote.legend(lang, tax_note)
                col.tax_help_btn.set_visible(True)
            inv = (1.0 / rate) if rate and rate > 0 else 0.0
            col.set_rate_info(f"1 {col.code} = {rate_text(inv, active_code, decimals, auto_unit)}" if rate and not self.pay_mode else "")
            col.set_tax_info(tax_note, tooltip=tax_tip)

    @staticmethod
    def _provider_name(source: str) -> str:
        return PROVIDER_MAP[source].name if source in PROVIDER_MAP else source

    def _show_costs(self, idx: int) -> None:
        details = self._columns[idx].payment_details if 0 <= idx < len(self._columns) else ""
        if details:
            title = tr(self.settings.language, "card_costs" if self.pay_mode else "wise_fees")
            show_markdown_modal(self, f"{title} · {self._columns[idx].code}", details)

    def _format_column_formula(self, idx: int) -> str:
        col = self._columns[idx]
        return copied_formula(
            col.get_value_text().strip(), self.settings.copy_style, col.code, col.scale_name, self.settings.decimals
        )

    def _format_column_summary(self, idx: int) -> str:
        active_idx = 0 if self.pay_mode else self.settings.active_column
        src_col = self._columns[active_idx]
        tgt_col = self._columns[idx]
        # Without an update, the rates can still be from the previous source.
        source = self._rate_source or self.settings.source
        src_name = PROVIDER_MAP[source].name if source in PROVIDER_MAP else source
        if self._day():
            src_name = f"{tr(self.settings.language, 'purchase_date')} · {self._date_text(self._day())}"
        return f"{src_col.get_value_text()} {src_col.code} = {tgt_col.get_value_text()} {tgt_col.code} ({src_name})"

    def _ask_wise_share(self) -> None:
        """Until there is an answer, the amount is not sent."""
        if self._wise_dialog:
            return
        t = lambda key: tr(self.settings.language, key)
        dialog = self._wise_dialog = Adw.MessageDialog(
            transient_for=self, heading=t("wise_ask_title"), body=t("wise_ask_body"))
        dialog.add_response("no", t("wise_ask_no"))
        dialog.add_response("yes", t("wise_ask_yes"))
        dialog.set_close_response("no")

        def answered(_dialog, response):
            self._wise_dialog = None
            self.settings.wise_consent = response == "yes"
            if response == "yes":
                self.refresh_rates()
        dialog.connect("response", answered)
        dialog.present()

    def refresh_rates(self, event: str = "follow", codes=(), quotes: str = "rates") -> bool:
        """Updates what the preferences allow. `event` is:
        open, refresh (the button), select (a currency, source or card), typing, or follow (the rest).
        `codes` are the currencies of the cards just selected. `quotes` is rates, official or empty."""
        s = self.settings
        if event == "refresh":
            self._stay_offline = False
        elif self._stay_offline:
            return False
        if event in ("follow", "typing"):
            # Selecting Wise with tax already authorizes its quotes, which depend on the amount.
            if s.rate_update != "ask" or s.wise_tax_applies(self.pay_mode):
                if s.asks_to_share(self.pay_mode):
                    self._ask_wise_share()
                self._start_update(Update(rates=True, official=self._needs_official(), user=event == "follow"))
            return False
        if event == "open":
            codes = [code for code in s.cards if code in MARKETS]
        elif not self.pay_mode:
            codes = ()
        elif event == "refresh":
            codes = s.currencies[1:]
        cards = {code: card for code in codes if code in MARKETS and (card := card_in_use(code, s.cards))}
        modes = ({quotes: s.rate_update} if quotes else {}) | {code: c.mode(s.card_prefs) for code, c in cards.items()}
        now, ask = plan(event, modes)
        # Without a card, the button and the start of the app still look for another catalog.
        other_cards = event != "select" and bool(plan(event, {"": preference(s.card_prefs, "update")[0]})[0])
        if quotes in now + ask and s.asks_to_share(self.pay_mode):
            if event == "open":
                self._ask_wise_share()
            else:
                ask.append("wise")

        def start(keys):
            chosen = [card for code, card in cards.items() if code in keys]
            tariffs = bool(chosen) or other_cards
            rates = "rates" in keys
            official = rates and self._needs_official() or "official" in keys
            if event == "open":  # the quotes do not wait for the catalog
                self._start_update(Update(tariffs=tariffs, cards=chosen, user=False))
                self._start_update(Update(rates, official, user=False))
            else:
                self._start_update(Update(rates, official, tariffs, chosen))
            if event == "refresh" and rates and not self.chart.has_points:
                self._refresh_chart()

        if ask:
            self._ask_update(now, ask, cards, start)
        else:
            start(now)
        return False

    def _on_catalog_restored(self, ok: bool) -> bool:
        lang = self.settings.language
        self._toast_overlay.add_toast(Adw.Toast.new(tr(lang, "catalog_restored" if ok else "catalog_restore_failed")))
        if ok:
            self._on_catalog_changed()
            self._recalculate_all()
        return False

    def _source_names(self) -> str:
        names = [p.name for p in PROVIDERS if p.id == self.settings.source]
        if any(is_crypto(code) for code in self.settings.currencies):
            names += [p.name for p in CRYPTO_PROVIDERS if p.id == self.settings.crypto_source]
        return " / ".join(names)

    def _failure_text(self, key, error) -> tuple[str, bool]:
        """What failed and why, with the saved data that can still be used, if any."""
        t = lambda name: tr(self.settings.language, name)
        saved = alternative = ""
        if key == "rates":
            title = f"{t('prefs_quotes')} · {self._source_names()}"
            if not self._day() and self._rates and all(code in self._rates for code in self.settings.currencies):
                origin = next((p.name for p in PROVIDERS if p.id == self._rate_source), self._rate_source)
                saved = f"{origin} · {self._date_text(self._updated_at)}"
        elif key == "official":
            title = f"{t('card_official')} · Banco Central do Brasil (PTAX)"
            # The core refuses a quote that is older than the limit.
            if not any(col.unofficial for col in self._columns):
                saved = self._date_text(next((col.official_date for col in self._columns if col.official_date), ""))
            alternative = t("failure_official")
        else:
            title = f"{t('prefs_tariffs')} · CoinCalc-Data (GitHub)"
            if catalog().current.texts:
                saved = f"{catalog().current.version} · {self._date_text(catalog().current.date)}"
            alternative = t("failure_tariffs")
        lines = [title, t(f"failure_{failure_kind(error)}")]
        lines.append(f"{t('failure_saved')}: {saved}" if saved else f"{t('failure_none')} {alternative}".strip())
        return "\n".join(lines), bool(saved)

    def _show_failures(self) -> None:
        if not self._failures or self._has_window():
            return
        t = lambda key: tr(self.settings.language, key)
        texts, saved = zip(*(self._failure_text(*item) for item in self._failures.items()))
        body = "\n\n".join(texts)
        offline = "offline" in map(failure_kind, self._failures.values())
        responses = [("cancel", t("cancel_btn")), ("retry", t("failure_retry"))]
        if any(saved):
            responses.insert(1, ("offline", t("failure_stay_offline")) if offline else ("last", t("failure_use_last")))

        def answered(response):
            if response == "retry":
                keys = self._failures
                self._start_update(Update("rates" in keys, "official" in keys, "tariffs" in keys,
                                          self._failed_cards if "tariffs" in keys else []))
            elif response == "feedback":
                self._report("CC-NET-001" if offline else "CC-SRC-013", body,
                             "\n".join(f"{key}: {error}" for key, error in self._failures.items()))
            elif response in ("last", "offline"):
                self._failures.clear()
                self._sync_report_button()
                if response == "offline":
                    self._stay_offline = True
                    self._toast_overlay.add_toast(Adw.Toast.new(t("failure_offline_on")))
        notice_dialog(self, self.settings.language, t("failure_title"), body, responses, answered)

    def _report(self, code, summary, details="") -> None:
        """Opens the form. Nothing is sent before the person confirms it there."""
        self._last_error = AppErrorReport(
            code=code, summary=summary, details=details, source=f"{self.settings.source} / {self.settings.crypto_source}",
            currencies=",".join(self.settings.currencies))
        self._show_error_report_dialog()

    def _has_window(self) -> bool:
        return any(w.get_transient_for() is self and w.get_visible() for w in Gtk.Window.list_toplevels())

    def _sync_report_button(self) -> None:
        self.report_err_btn.set_label(tr(self.settings.language, "failure_details" if self._failures else "report_error_btn"))
        self.report_err_btn.set_visible(bool(self._failures or self._last_error))

    def _show_incident(self) -> bool:
        """An incident of the published data that affects a card on the screen, once."""
        if not self.pay_mode or self._has_window():
            return False
        for code in self.settings.currencies[1:]:
            card = card_in_use(code, self.settings.cards) if code in MARKETS else None
            incident = card and catalog().incident(card.rules)
            if not incident:
                continue
            t = lambda key: tr(self.settings.language, key)
            error = incident["error_code"]
            revoked = incident["failure_class"] == "confirmed_revocation"
            text = t("incident_revoked") + " " + t("card_enter_manual") if revoked else t("incident_stalled")
            body = f"{card.label}\n{text}\n{error_subject_line(error)}"
            notice_dialog(self, self.settings.language, t("incident_title"), body, [("cancel", "OK")],
                          lambda name: self._report(error, body, incident["incident_id"]) if name == "feedback" else None)
            break
        return False

    def _ask_update(self, now, ask, cards, start) -> None:
        """One window for everything that needs authorization. Cancelling it updates nothing."""
        t = lambda key: tr(self.settings.language, key)
        names = {"rates": t("prefs_quotes"), "official": t("card_official"), "wise": t("wise_ask_title")}
        names |= {code: card.label for code, card in cards.items()}
        dialog = Adw.MessageDialog(transient_for=self, heading=t("update_ask_title"))
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        checks = {}
        for key in ask:
            # Sending the amount is never chosen in advance.
            check = checks[key] = Gtk.CheckButton(active=key != "wise")
            check.set_child(Gtk.Label(label=names[key], wrap=True, xalign=0))
            box.append(check)
            if key == "wise":
                box.append(Gtk.Label(label=t("wise_ask_body"), wrap=True, xalign=0, css_classes=["caption"]))
        if len(ask) > 1:
            every = Gtk.CheckButton(label=t("update_ask_all"), active="wise" not in ask)
            every.connect("toggled", lambda w: [c.set_active(w.get_active()) for c in checks.values()])
            box.prepend(every)
        if now:
            box.append(Gtk.Label(label=t("update_ask_auto"), xalign=0, css_classes=["heading"]))
            for key in now:
                box.append(Gtk.Label(label=names[key], wrap=True, xalign=0))
        dialog.set_extra_child(box)
        dialog.add_response("cancel", t("cancel_btn"))
        dialog.add_response("update", t("update_ask_yes"))
        dialog.set_response_appearance("update", Adw.ResponseAppearance.SUGGESTED)
        dialog.set_default_response("update")
        dialog.set_close_response("cancel")

        def answered(_dialog, response):
            if response != "update":
                return
            if "wise" in checks:
                self.settings.wise_consent = checks["wise"].get_active()
            start(now + [key for key, check in checks.items() if check.get_active()])
        dialog.connect("response", answered)
        dialog.present()

    def _start_update(self, update: Update) -> None:
        if not (update.rates or update.official or update.tariffs):
            return
        self._updates = [old for old in self._updates if not update.replaces(old)] + [update]
        source = self.settings.source
        currencies = list(self.settings.currencies)
        backups, method = self.settings.catalog_backups, self.settings.catalog_method
        jobs = {}
        day = self._day()
        if update.rates and day:
            ecb = needs_official(currencies[0], self.settings.cards, currencies[1:], "ecb")
            fallback = self.settings.auto_fallback_source
            jobs["rates"] = lambda: fetch_day_rates(source, currencies[0], currencies[1:], day, fallback, ecb)
        elif update.rates:
            jobs["rates"] = self._rates_job()
        if update.official:
            jobs["official"] = lambda: fetch_official_ptax(currencies[0], day)

        def worker():
            results = update.run(jobs, lambda checked, ready: catalog().update(
                checked(http_get), backups, ready, method, currencies[1:]))
            if results is not None:
                GLib.idle_add(self._on_update_done, update, results, source, currencies, day)

        threading.Thread(target=worker, daemon=True).start()
        self._sync_progress()

    def _on_update_done(self, update, results, source, currencies, day) -> bool:
        self._updates = [other for other in self._updates if other is not update]
        self._sync_progress()
        if "tariffs" in results:
            changed, error = results["tariffs"]
            if error:
                log_event("CATALOG_ERR", str(error))
                self._failed_cards = update.cards
            else:
                authorize_cards(update.cards, self.settings.cards)
            if changed:
                self._on_catalog_changed()
        if day != self._day() or day and currencies[0] != self.settings.currencies[0]:  # the date changed meanwhile
            results = {key: answer for key, answer in results.items() if key == "tariffs"}
        elif day:
            past = {"day": day, "base": currencies[0], **self._past_quotes()}
            for key, (value, error) in results.items():
                if key == "tariffs" or error:
                    continue
                past["ptax" if key == "official" else "rates"] = (
                    {"rates": value.rates, "updated_at": value.updated_at} if key == "official"
                    else past.get("rates", {}) | value)
            self._past = past
        if "official" in results and not day:
            quote, error = results["official"]
            if quote:
                self._on_ptax(currencies[0], quote)
            else:
                log_event("PTAX_ERR", str(error))
        # An answer for another selection is not used.
        if source != self.settings.source or not set(self.settings.currencies) <= set(currencies):
            results.pop("rates", None)
        if "rates" in results and not day:
            value, error = results["rates"]
            self._on_rates_fetched(source, *(value or (None, source, "")), str(error or ""))
        self._recalculate_all()
        for key, (_, error) in results.items():
            self._failures.pop(key, None)
            if error:
                self._failures[key] = error
        self._sync_report_button()
        # The start of the app and typing only change the status bar.
        if update.user and any(error for _, error in results.values()):
            self._show_failures()
        self._show_incident()
        return False

    def _cancel_updates(self) -> bool:
        """Cancels what the user started. False if there was nothing to cancel."""
        running = [update for update in self._updates if update.user]
        self._updates = [update for update in self._updates if not (update.user and update.cancel())]
        self._sync_progress()
        return bool(running)

    def _sync_progress(self) -> None:
        """The start of the app only has the spinner. A tariff update by the user also has a window."""
        lang = self.settings.language
        self.spinner.set_visible(bool(self._updates))
        self.spinner.set_spinning(bool(self._updates))
        if any(update.rates for update in self._updates):
            self.status_label.set_text(tr(lang, "updating"))
        else:
            self._update_status_label()
        cancellable = any(update.user for update in self._updates)
        self.refresh_btn.set_icon_name("process-stop-symbolic" if cancellable else "view-refresh-symbolic")
        set_tip(self.refresh_btn, tr(lang, "cancel_btn") if cancellable else f"{tr(lang, 'refresh')} (Ctrl+R)")
        waiting = any(update.user and update.cards for update in self._updates)
        if waiting and not self._progress and not self._progress_id:
            self._progress_id = GLib.timeout_add(300, self._show_progress)  # a fast answer does not flash a window
        elif not waiting:
            if self._progress_id:
                GLib.source_remove(self._progress_id)
                self._progress_id = None
            if self._progress:
                dialog, self._progress = self._progress, None
                dialog.close()

    def _show_progress(self) -> bool:
        self._progress_id = None
        labels = [card.label for update in self._updates if update.user for card in update.cards]
        lang = self.settings.language
        dialog = self._progress = Adw.MessageDialog(
            transient_for=self, heading=tr(lang, "updating"), body="\n".join(labels))
        dialog.set_extra_child(Gtk.Spinner(spinning=True, height_request=32))
        dialog.add_response("cancel", tr(lang, "cancel_btn"))
        dialog.set_close_response("cancel")
        dialog.connect("response", lambda w, _: self._cancel_updates() if w is self._progress else None)
        dialog.present()
        return False

    def _rates_job(self):
        source = self.settings.source
        crypto_source = self.settings.crypto_source
        active_idx = 0 if self.pay_mode else self.settings.active_column
        base = self.settings.currencies[active_idx]
        currencies = list(self.settings.currencies)
        amt = evaluate_expression(self._columns[active_idx].get_value_text()) if self._columns else 1000.0
        scale = get_scale_factor(base, self._columns[active_idx].scale_name) if self._columns else 1.0
        send_amt = (amt * scale) if (amt is not None and amt > 0) else 1000.0
        self._wise_share_used = self.settings.wise_share
        share_amount = self.settings.shares_amount(self.pay_mode)
        auto_fallback = self.settings.auto_fallback_source
        log_event("FETCH", f"fiat={source} crypto={crypto_source} base={base} all={currencies} share_amount={share_amount}")
        return lambda: fetch_combined_rates(
            fiat_source=source,
            crypto_source=crypto_source,
            currencies=currencies,
            active_code=base,
            send_amount=send_amt,
            share_amount=share_amount,
            auto_fallback=auto_fallback,
        )

    def _on_rates_fetched(
        self,
        source: str,
        res: QuoteResult | None,
        used_fiat: str,
        used_crypto: str,
        err: str,
    ) -> bool:
        if res is not None:
            if used_fiat and used_fiat != self.settings.source:
                self.settings.source = used_fiat
                self._syncing_header_sources = True
                try:
                    idx = next((i for i, p in enumerate(PROVIDERS) if p.id == used_fiat), None)
                    if idx is not None:
                        self.source_dropdown.set_selected(idx)
                        if hasattr(self, "_compact_fiat_dd"):
                            self._compact_fiat_dd.set_selected(idx)
                finally:
                    self._syncing_header_sources = False
                self._update_tax_visibility()
                self.settings.save()
            if used_crypto and used_crypto != self.settings.crypto_source:
                self.settings.crypto_source = used_crypto
                self._syncing_header_sources = True
                try:
                    cidx = next((i for i, p in enumerate(CRYPTO_PROVIDERS) if p.id == used_crypto), None)
                    if cidx is not None:
                        self.crypto_source_dropdown.set_selected(cidx)
                        if hasattr(self, "_compact_crypto_dd"):
                            self._compact_crypto_dd.set_selected(cidx)
                finally:
                    self._syncing_header_sources = False
                self.settings.save()
            log_event("FETCH_OK", f"source={source} rates={len(res.rates)}")
            self._base_currency = res.base
            self._rates = res.rates
            self._rate_source = used_fiat or source
            self._updated_at = res.updated_at
            self._wise_fees = res.wise_fees or {}
            self._is_offline = False
            missing = [c for c in self.settings.currencies if c not in res.rates]
            # If the newly auto-added fiat currency isn't calculable on this source, swap it automatically
            if self._last_added_currency and self._last_added_currency in missing and not is_crypto(self._last_added_currency):
                used = set(self.settings.currencies)
                replacement = self._pick_calculable_fiat(used, available_rates=res.rates)
                if replacement in res.rates:
                    for i, c in enumerate(self.settings.currencies):
                        if c == self._last_added_currency:
                            self.settings.currencies[i] = replacement
                    self._last_added_currency = None
                    self.settings.save()
                    self._rebuild_columns(animate=False)
                    missing = [c for c in self.settings.currencies if c not in res.rates]
            self._last_added_currency = None
            if missing:
                self._last_error = AppErrorReport(
                    code="CC-SRC-003",
                    summary=ERROR_CODES["CC-SRC-003"],
                    details=f"{tr(self.settings.language, 'quote_missing')}: {', '.join(missing)}",
                    source=f"{source} / {self.settings.crypto_source}",
                    currencies=",".join(self.settings.currencies),
                )
                self.report_err_btn.set_visible(True)
                self._show_error_report_dialog()
            else:
                self._last_error = None
                self.report_err_btn.set_visible(False)
            self.cache.set_provider(
                source,
                res.base,
                res.rates,
                res.updated_at,
                extra={"wise_fees": self._wise_fees},
            )
            self._recalculate_all()
            self._update_status_label()
        else:
            log_event("FETCH_ERR", f"source={source} err={err}")
            self._is_offline = True
            self._update_status_label()
            if not self._rates:
                self.status_label.set_text(tr(self.settings.language, "failure_title"))
        return False

    def _check_pending_crash(self) -> bool:
        crash = consume_pending_crash()
        if not crash:
            return False
        lang = self.settings.language
        code = str(crash.get("code") or "CC-CRASH-001")
        exc_name = str(crash.get("exception") or "Crash")
        tb = str(crash.get("traceback") or "")
        logs = str(crash.get("logs") or "")
        self._last_error = AppErrorReport(
            code=code,
            summary=f"{tr(lang, 'crash_dialog_body')} ({exc_name})",
            details=tb,
            source=f"crash-recovery ({crash.get('timestamp', '')})",
            currencies=",".join(self.settings.currencies),
            extra_logs=logs,
        )
        self.report_err_btn.set_visible(True)
        self._show_error_report_dialog(is_crash=True)
        return False

    def _sync_shortcut_button(self) -> None:
        show_btn = bool(self.settings.show_desktop_shortcut_btn) and not self._has_shortcut
        self.shortcut_btn.set_visible(show_btn)

    def _prompt_first_desktop_shortcut(self) -> bool:
        if self.settings.desktop_shortcut_prompted or self._has_shortcut:
            return False
        self.settings.desktop_shortcut_prompted = True
        self.settings.save()
        lang = self.settings.language
        dlg = Adw.MessageDialog(
            transient_for=self,
            heading=tr(lang, "desktop_shortcut_prompt_title"),
            body=tr(lang, "desktop_shortcut_prompt_body"),
        )
        dlg.add_response("no", tr(lang, "cancel_btn"))
        dlg.add_response("yes", tr(lang, "yes_btn"))
        dlg.set_response_appearance("yes", Adw.ResponseAppearance.SUGGESTED)

        def _on_resp(_d: Adw.MessageDialog, resp: str) -> None:
            if resp == "yes":
                self._on_create_desktop_shortcut_clicked(self.shortcut_btn)

        dlg.connect("response", _on_resp)
        dlg.present()
        return False

    def _on_create_desktop_shortcut_clicked(self, _btn: Gtk.Button) -> None:
        lang = self.settings.language
        ok, info = create_desktop_shortcut()
        if ok:
            self._has_shortcut = True
            self._sync_shortcut_button()
            self._toast_overlay.add_toast(Adw.Toast.new(tr(lang, "desktop_shortcut_created")))
        else:
            log_event("SHORTCUT_ERR", f"CC-IO-007: {info}")
            self._toast_overlay.add_toast(Adw.Toast.new(tr(lang, "desktop_shortcut_failed")))

    def _show_error_report_dialog(self, is_crash: bool = False) -> None:
        if self._last_error is None:
            return
        lang = self.settings.language
        err = self._last_error
        subj_token = error_subject_line(err.code)

        win = Adw.Window(
            transient_for=self,
            modal=True,
            title=tr(lang, "crash_dialog_title" if is_crash else "error_dialog_title"),
            default_width=470,
            default_height=340,
        )
        tv = Adw.ToolbarView()
        tv.add_top_bar(Adw.HeaderBar())

        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=10)
        box.set_margin_top(16)
        box.set_margin_bottom(18)
        box.set_margin_start(18)
        box.set_margin_end(18)

        title_lbl = Gtk.Label(label=subj_token, xalign=0.0)
        title_lbl.add_css_class("heading")
        box.append(title_lbl)

        desc_lbl = Gtk.Label(label=f"{err.summary}\n{err.details}" if err.details else err.summary, xalign=0.0, wrap=True)
        desc_lbl.add_css_class("dim-label")
        box.append(desc_lbl)

        email_entry = Gtk.Entry()
        email_entry.set_placeholder_text(tr(lang, "error_reply_email_placeholder"))
        email_entry.set_input_purpose(Gtk.InputPurpose.EMAIL)
        box.append(email_entry)

        ctx_toggle = Gtk.ToggleButton(label=tr(lang, "error_write_context"))
        ctx_toggle.add_css_class("flat")
        ctx_toggle.set_halign(Gtk.Align.START)
        box.append(ctx_toggle)

        ctx_rev = Gtk.Revealer(transition_type=Gtk.RevealerTransitionType.SLIDE_DOWN, reveal_child=False)
        ctx_scroll = Gtk.ScrolledWindow()
        ctx_scroll.set_min_content_height(75)
        ctx_scroll.add_css_class("card")
        ctx_view = Gtk.TextView()
        ctx_view.set_wrap_mode(Gtk.WrapMode.WORD_CHAR)
        ctx_view.set_top_margin(6)
        ctx_view.set_bottom_margin(6)
        ctx_view.set_left_margin(8)
        ctx_view.set_right_margin(8)
        ctx_scroll.set_child(ctx_view)
        ctx_rev.set_child(ctx_scroll)
        ctx_toggle.connect("toggled", lambda b: ctx_rev.set_reveal_child(b.get_active()))
        box.append(ctx_rev)

        status_lbl = Gtk.Label(xalign=0.0)
        status_lbl.add_css_class("dim-label")
        status_lbl.set_visible(False)
        box.append(status_lbl)

        actions = Gtk.FlowBox()
        actions.set_selection_mode(Gtk.SelectionMode.NONE)
        actions.set_max_children_per_line(3)
        actions.set_min_children_per_line(1)
        actions.set_column_spacing(8)
        actions.set_row_spacing(8)
        actions.set_halign(Gtk.Align.END)

        close_btn = Gtk.Button(label="OK")
        close_btn.connect("clicked", lambda _b: win.close())
        actions.append(close_btn)

        gh_btn = Gtk.Button(label=tr(lang, "error_open_github_issue"))
        gh_btn.connect(
            "clicked",
            lambda _b: Gio.AppInfo.launch_default_for_uri(
                build_github_issue_url(
                    subj_token,
                    format_error_report_body(err, user_context=self._get_textview_str(ctx_view)),
                    labels="report bug",
                ),
                None,
            ),
        )
        actions.append(gh_btn)

        send_btn = Gtk.Button(label=tr(lang, "error_send_report"))
        send_btn.add_css_class("suggested-action")
        actions.append(send_btn)
        box.append(actions)

        def _on_send_clicked(_b: Gtk.Button) -> None:
            reply_email = email_entry.get_text().strip()
            user_ctx = self._get_textview_str(ctx_view)
            body = format_error_report_body(err, reply_email=reply_email, user_context=user_ctx)
            rep_type = "Crash Report" if is_crash else "Error Report"
            send_btn.set_sensitive(False)
            status_lbl.set_text(tr(lang, "feedback_sending"))
            status_lbl.set_visible(True)

            def _worker() -> None:
                ok, fail_err = send_formspree_report(rep_type, subj_token, body, reply_email=reply_email)
                GLib.idle_add(self._on_error_send_finished, win, send_btn, status_lbl, err, user_ctx, ok, fail_err)

            threading.Thread(target=_worker, daemon=True).start()

        send_btn.connect("clicked", _on_send_clicked)

        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        scroll.set_child(box)
        tv.set_content(scroll)
        win.set_content(tv)
        win.present()

    @staticmethod
    def _get_textview_str(tv: Gtk.TextView) -> str:
        buf = tv.get_buffer()
        s, e = buf.get_bounds()
        return buf.get_text(s, e, False).strip()

    def _on_error_send_finished(
        self,
        parent_win: Adw.Window,
        send_btn: Gtk.Button,
        status_lbl: Gtk.Label,
        err: AppErrorReport,
        user_ctx: str,
        ok: bool,
        _fail_err: str,
    ) -> bool:
        lang = self.settings.language
        if ok:
            parent_win.close()
            self._toast_overlay.add_toast(Adw.Toast.new(tr(lang, "feedback_opened")))
            return False

        send_btn.set_sensitive(True)
        status_lbl.set_visible(False)
        prompt = Adw.MessageDialog(
            transient_for=parent_win,
            heading=tr(lang, "error_dialog_title"),
            body=tr(lang, "feedback_send_failed_body"),
        )
        prompt.add_response("cancel", tr(lang, "cancel_btn"))
        prompt.add_response("yes", tr(lang, "yes_btn"))
        prompt.set_response_appearance("yes", Adw.ResponseAppearance.SUGGESTED)

        def _on_fail_resp(_d: Adw.MessageDialog, resp: str) -> None:
            if resp == "yes":
                url = build_github_issue_url(
                    error_subject_line(err.code),
                    format_error_report_body(err, user_context=user_ctx),
                    labels="report bug",
                )
                parent_win.close()
                Gio.AppInfo.launch_default_for_uri(url, None)
            elif resp == "cancel":
                # Cancel dismisses BOTH this prompt and the parent error/crash window
                parent_win.close()

        prompt.connect("response", _on_fail_resp)
        prompt.present()
        return False

    def _effective_chart_support_source(self, base: str, target: str) -> str:
        has_crypto = is_crypto(base) or is_crypto(target)
        if self._chart_source_override:
            return self._chart_source_override
        source = self.settings.crypto_source if has_crypto else self.settings.source
        return effective_chart_source(source, has_crypto)

    def _refresh_chart(self) -> None:
        if self.settings.mode != "advanced" or not self._chart_ready:
            return
        if self._stay_offline:
            shown = (*self.settings.currencies, self.settings.chart_period)
            if shown != self._chart_shown:
                self._hist_seq += 1
                self.chart.set_data(*self.settings.currencies[:2], [], self.settings.source)
            return
        if len(self.settings.currencies) > 2:
            self.chart.set_disabled_multi()
            return

        base, target = self.settings.currencies[0], self.settings.currencies[1]
        if base == target:
            self.settings.mode = "simple"
            self.settings.save()
            self._sync_mode_ui()
            return

        period = self.settings.chart_period
        c_start = self.settings.chart_custom_start
        c_end = self.settings.chart_custom_end
        if period == "custom":
            ok, _sd, _ed, _err = validate_custom_date_range(c_start, c_end)
            if not ok:
                return

        has_crypto = is_crypto(base) or is_crypto(target)
        raw_source = self.settings.crypto_source if has_crypto else self.settings.source
        if self.settings.chart_source_sync == "manual" and self._chart_source_override:
            source = self._chart_source_override
        else:
            source = effective_chart_source(self._chart_source_override or raw_source, has_crypto)
        support_source = source
        auto_mode = self.settings.chart_fallback_mode == "auto"
        self.chart.update_source_support(support_source, has_crypto=has_crypto, auto_mode=auto_mode)
        manual_mode = not auto_mode
        user_clicked_period = self._user_selected_chart_period
        self._user_selected_chart_period = False

        self._hist_seq += 1
        seq = self._hist_seq
        info = PROVIDER_MAP.get(source)

        if manual_mode and (not info or period not in info.supported_periods):
            self.chart.set_probing_state(base, target, source, support_source_id=support_source)

            def _probe_unsupported() -> None:
                opts = probe_available_chart_sources(
                    base, target, period, custom_start=c_start, custom_end=c_end, exclude_source=source
                )
                GLib.idle_add(self._on_chart_probe_finished, seq, opts)

            threading.Thread(target=_probe_unsupported, daemon=True).start()
            return

        def _worker() -> None:
            pts: list[HistoryPoint] = []
            used_src = source
            used_period = period
            hist_err: str | None = None
            if manual_mode:
                try:
                    pts = fetch_history(source, base, target, period, custom_start=c_start, custom_end=c_end)
                except Exception as exc:
                    hist_err = str(exc)
                if len(pts) >= 2:
                    GLib.idle_add(self._on_history_fetched, seq, base, target, pts, used_src, support_source, used_period, None)
                    return
                GLib.idle_add(self.chart.set_probing_state, base, target, source, support_source)
                opts = probe_available_chart_sources(
                    base, target, period, custom_start=c_start, custom_end=c_end, exclude_source=source
                )
                GLib.idle_add(self._on_chart_probe_finished, seq, opts)
                if not opts and hist_err:
                    log_event("HIST_ERR", f"source={source} pair={base}->{target} err={hist_err}")
                return

            # Automatic fallback cascade: Year on selected source -> nearest neighbor -> other sources starting at Year
            pts, used_src, used_period, hist_err = resolve_chart_cascade(
                preferred_source=source,
                requested_period=period,
                has_crypto=has_crypto,
                base=base,
                target=target,
                custom_start=c_start,
                custom_end=c_end,
                user_selected_period=user_clicked_period,
            )
            GLib.idle_add(self._on_history_fetched, seq, base, target, pts, used_src, support_source, used_period, hist_err)

        threading.Thread(target=_worker, daemon=True).start()

    def _on_chart_probe_finished(self, seq: int, options: list[tuple[str, list[HistoryPoint]]]) -> bool:
        if seq != self._hist_seq:
            return False
        self.chart.set_probe_results(options)
        return False

    def _on_history_fetched(
        self,
        seq: int,
        base: str,
        target: str,
        pts: list[HistoryPoint],
        source: str,
        support_source: str,
        resolved_period: str = "",
        hist_err: str | None = None,
    ) -> bool:
        if seq != self._hist_seq:
            return False
        has_crypto = is_crypto(base) or is_crypto(target)
        auto_mode = self.settings.chart_fallback_mode == "auto"
        if resolved_period and resolved_period != self.chart.period:
            self.chart.sync_period_selection(resolved_period)
        self.chart.update_source_support(source, has_crypto=has_crypto, auto_mode=auto_mode)
        self._chart_shown = (base, target, self.settings.chart_period)
        self.chart.set_data(base, target, pts, source, support_source_id=source if auto_mode else support_source)
        if len(pts) < 2 and hist_err:
            log_event("HIST_ERR", f"source={source} pair={base}->{target} err={hist_err}")
            self._last_error = AppErrorReport(
                code="CC-HIST-002",
                summary=tr(self.settings.language, "chart_error_summary"),
                details=hist_err,
                source=source,
                currencies=f"{base}->{target}",
            )
            self._sync_report_button()  # the chart itself says that it has no data
        return False

    # --- Updates & Settings ---

    def _start_startup_update_check(self) -> bool:
        def _worker() -> None:
            res = check_for_updates()
            auto_err = ""
            if res.status == "update_available" and self.settings.auto_update:
                ok, err = attempt_auto_update(res)
                if not ok:
                    auto_err = err
            GLib.idle_add(self._on_startup_update_checked, res, auto_err)

        threading.Thread(target=_worker, daemon=True).start()
        return False

    def _on_startup_update_checked(self, res: UpdateCheckResult, auto_err: str) -> bool:
        if res.status != "update_available":
            return False
        self._pending_update = res
        self._auto_update_error = auto_err
        if self.settings.auto_update and auto_err:
            self._show_auto_update_failed_dialog(res, auto_err)
            return False
        if res.latest_version != self.settings.dismissed_update_version:
            self._show_update_available_dialog(res)
        return False

    def _show_update_available_dialog(self, res: UpdateCheckResult) -> None:
        lang = self.settings.language
        diff_md = extract_version_diff_markdown(lang, __version__, res.latest_version, remote_body=res.changelog_body)
        if not diff_md:
            diff_md = res.summary or tr(lang, "update_summary_fallback")
        preview_md, full_md = split_update_preview_and_full(diff_md, preview_lines=7)
        has_more = len(full_md) > len(preview_md)

        win = Adw.Window(
            transient_for=self,
            modal=True,
            title=tr(lang, "update_popup_title"),
            default_width=520,
            default_height=400,
        )
        root_box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=0)
        root_box.append(Adw.HeaderBar())

        header_info = Gtk.Label(
            label=f"{tr(lang, 'update_popup_body')} v{__version__} → {res.latest_version}",
            xalign=0.0,
            wrap=True,
        )
        header_info.add_css_class("heading")
        header_info.set_margin_top(12)
        header_info.set_margin_bottom(8)
        header_info.set_margin_start(18)
        header_info.set_margin_end(18)
        root_box.append(header_info)

        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        scroll.set_vexpand(True)
        md_box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        md_box.set_margin_top(4)
        md_box.set_margin_bottom(12)
        md_box.set_margin_start(18)
        md_box.set_margin_end(18)
        populate_markdown_box(md_box, preview_md)
        scroll.set_child(md_box)
        root_box.append(scroll)

        if has_more:
            toggle_btn = Gtk.ToggleButton(label=tr(lang, "update_see_all"))
            toggle_btn.add_css_class("flat")
            toggle_btn.set_halign(Gtk.Align.START)
            toggle_btn.set_margin_start(14)
            toggle_btn.set_margin_bottom(6)

            def _on_toggle_all(btn: Gtk.ToggleButton) -> None:
                expanded = btn.get_active()
                populate_markdown_box(md_box, full_md if expanded else preview_md)
                btn.set_label(tr(lang, "update_see_less") if expanded else tr(lang, "update_see_all"))

            toggle_btn.connect("toggled", _on_toggle_all)
            root_box.append(toggle_btn)

        # Pinned footer outside scroll: 1 row when width/zoom fits, adaptive wrap otherwise
        footer_flow = Gtk.FlowBox()
        footer_flow.set_selection_mode(Gtk.SelectionMode.NONE)
        footer_flow.set_max_children_per_line(3)
        footer_flow.set_min_children_per_line(1)
        footer_flow.set_column_spacing(8)
        footer_flow.set_row_spacing(8)
        footer_flow.set_margin_top(8)
        footer_flow.set_margin_bottom(14)
        footer_flow.set_margin_start(18)
        footer_flow.set_margin_end(18)
        footer_flow.set_halign(Gtk.Align.END)

        cancel_btn = Gtk.Button(label=tr(lang, "update_cancel"))
        later_btn = Gtk.Button(label=tr(lang, "update_remind_later"))
        upd_btn = Gtk.Button(label=tr(lang, "update_now"))
        upd_btn.add_css_class("suggested-action")

        cancel_btn.connect("clicked", lambda _b: (win.close(), self._on_update_popup_response(None, "cancel", res)))
        later_btn.connect("clicked", lambda _b: (win.close(), self._on_update_popup_response(None, "later", res)))
        upd_btn.connect("clicked", lambda _b: (win.close(), self._on_update_popup_response(None, "update", res)))

        footer_flow.append(cancel_btn)
        footer_flow.append(later_btn)
        footer_flow.append(upd_btn)
        root_box.append(Gtk.Separator(orientation=Gtk.Orientation.HORIZONTAL))
        root_box.append(footer_flow)

        win.set_content(root_box)
        win.present()

    def _on_update_popup_response(self, _dlg: object, response: str, res: UpdateCheckResult) -> None:
        if response == "later":
            # Remind again on next launch
            self.settings.dismissed_update_version = ""
            self.settings.save()
        elif response == "cancel":
            self.settings.dismissed_update_version = res.latest_version
            self.settings.save()
        elif response == "update":
            self._trigger_update_action(res)

    def _show_auto_update_failed_dialog(self, res: UpdateCheckResult, err_detail: str) -> None:
        lang = self.settings.language
        dlg = Adw.MessageDialog(
            transient_for=self,
            heading=f"{tr(lang, 'update_auto_failed_title')} ({res.latest_version})",
            body=f"{tr(lang, 'update_auto_failed_body')}\n\n{err_detail}",
        )
        dlg.add_response("close", "OK")
        dlg.add_response("report", tr(lang, "report_error_btn"))
        dlg.add_response("retry", tr(lang, "update_retry"))
        dlg.set_response_appearance("retry", Adw.ResponseAppearance.SUGGESTED)
        dlg.connect("response", self._on_auto_update_failed_response, res, err_detail)
        dlg.present()

    def _on_auto_update_failed_response(
        self, _dlg: Adw.MessageDialog, response: str, res: UpdateCheckResult, err_detail: str
    ) -> None:
        if response == "report":
            self._last_error = AppErrorReport(
                code="CC-NET-001",
                summary=tr(self.settings.language, "update_auto_failed_title"),
                details=err_detail,
                source=f"updater ({res.install_type})",
                currencies=",".join(self.settings.currencies),
            )
            self._show_error_report_dialog()
        elif response == "retry":
            self._trigger_update_action(res)

    def _trigger_update_action(self, res: UpdateCheckResult) -> None:
        if res.install_type == "flatpak":
            def _worker() -> None:
                ok, err = attempt_auto_update(res)
                if not ok:
                    GLib.idle_add(self._show_auto_update_failed_dialog, res, err)

            threading.Thread(target=_worker, daemon=True).start()
        elif res.release_url:
            Gio.AppInfo.launch_default_for_uri(res.release_url, None)

    def open_settings(self) -> None:
        dlg = SettingsDialog(
            self,
            self.settings,
            on_changed=self._on_settings_changed,
            pending_update=self._pending_update,
            auto_update_error=self._auto_update_error,
            on_trigger_update=self._trigger_update_action,
        )
        dlg.present()

    def _on_settings_changed(self) -> None:
        set_log_format(self.settings.language, self.settings.date_format, self.settings.time_format)
        self._apply_current_theme()
        for col in self._columns:
            col.display_mode = self.settings.currency_display_mode
        if self.settings.chart_source_sync == "auto":
            self._chart_source_override = None
        self._sync_shortcut_button()
        self._sync_column_constraints()
        self._update_translations()
        self._sync_mode_ui()
        self._refresh_editors()
        # With "ask", the question comes with the next query, not over the settings.
        if (self.settings.wise_share != self._wise_share_used and self.settings.wise_tax_applies(self.pay_mode)
                and not self.settings.asks_to_share(self.pay_mode)):
            self.refresh_rates()
        self._refresh_chart()
