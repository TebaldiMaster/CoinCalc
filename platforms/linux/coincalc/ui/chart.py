"""Cairo historical exchange rate chart with hover tooltip, period dropdown, custom date range, and source probe."""

from datetime import date
import math
from typing import Callable

import cairo
import gi

gi.require_version("Gtk", "4.0")
from gi.repository import GLib, Gtk

from ..formatting import (
    default_custom_dates,
    format_history_label,
    get_date_placeholders,
    parts_to_iso,
    split_iso_to_parts,
    validate_custom_date_range,
)
from ..i18n import tr
from ..providers import (
    CRYPTO_PROVIDERS,
    PROVIDERS,
    PROVIDER_MAP,
    HistoryPoint,
    supported_periods_for_category,
)
from .theme import parse_hex_rgb

PERIOD_KEYS = ["hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "30y", "custom"]


class _DateSegmentPicker(Gtk.Box):
    """Desktop date input with drawn '/' slashes (DD/MM/YYYY) + dropdown Gtk.Calendar."""

    def __init__(
        self,
        initial_iso: str,
        lang: str,
        date_format: str,
        on_changed: Callable[[], None],
    ) -> None:
        super().__init__(orientation=Gtk.Orientation.HORIZONTAL, spacing=4)
        self.lang = lang
        self.date_format = date_format
        self._on_changed = on_changed
        self._syncing = False
        self._iso_value = initial_iso

        self.frame_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=2)
        self.frame_box.add_css_class("coincalc-date-box")
        self.frame_box.set_valign(Gtk.Align.CENTER)

        self.seg1 = self._make_seg()
        self.slash1 = Gtk.Label(label="/")
        self.slash1.add_css_class("dim-label")
        self.seg2 = self._make_seg()
        self.slash2 = Gtk.Label(label="/")
        self.slash2.add_css_class("dim-label")
        self.seg3 = self._make_seg()

        self.frame_box.append(self.seg1)
        self.frame_box.append(self.slash1)
        self.frame_box.append(self.seg2)
        self.frame_box.append(self.slash2)
        self.frame_box.append(self.seg3)
        self.append(self.frame_box)

        # App built-in calendar popover
        self.cal_btn = Gtk.MenuButton()
        self.cal_btn.set_icon_name("x-office-calendar-symbolic")
        self.cal_btn.set_tooltip_text(tr(lang, "custom_pick_date"))
        pop = Gtk.Popover()
        self.calendar = Gtk.Calendar()
        self.calendar.connect("day-selected", self._on_calendar_day_selected)
        pop.set_child(self.calendar)
        pop.connect("show", self._sync_calendar_from_iso)
        self.cal_btn.set_popover(pop)
        self.append(self.cal_btn)

        self.seg1.connect("changed", self._on_seg_changed, 0)
        self.seg2.connect("changed", self._on_seg_changed, 1)
        self.seg3.connect("changed", self._on_seg_changed, 2)

        self._apply_format_and_iso()

    def _make_seg(self) -> Gtk.Entry:
        ent = Gtk.Entry()
        ent.set_has_frame(False)
        ent.set_alignment(0.5)
        ent.add_css_class("coincalc-date-seg")
        return ent

    def _apply_format_and_iso(self) -> None:
        self._syncing = True
        try:
            ph1, ph2, ph3 = get_date_placeholders(self.lang, self.date_format)
            for seg, ph in ((self.seg1, ph1), (self.seg2, ph2), (self.seg3, ph3)):
                max_len = 4 if len(ph) == 4 else 2
                seg.set_max_length(max_len)
                seg.set_width_chars(max_len + 1)
                seg.set_max_width_chars(max_len + 1)
                seg.set_placeholder_text(ph)

            p1, p2, p3 = split_iso_to_parts(self._iso_value, self.lang, self.date_format)
            self.seg1.set_text(p1)
            self.seg2.set_text(p2)
            self.seg3.set_text(p3)
        finally:
            self._syncing = False

    def set_format(self, lang: str, date_format: str) -> None:
        self.lang = lang
        self.date_format = date_format
        self.cal_btn.set_tooltip_text(tr(lang, "custom_pick_date"))
        self._apply_format_and_iso()

    def set_invalid(self, invalid: bool) -> None:
        if invalid:
            self.frame_box.add_css_class("coincalc-date-box-invalid")
        else:
            self.frame_box.remove_css_class("coincalc-date-box-invalid")

    def get_iso(self) -> str | None:
        return parts_to_iso(
            self.seg1.get_text(),
            self.seg2.get_text(),
            self.seg3.get_text(),
            self.lang,
            self.date_format,
        )

    def _on_seg_changed(self, entry: Gtk.Entry, idx: int) -> None:
        if self._syncing:
            return
        raw = entry.get_text()
        digits = "".join(ch for ch in raw if ch.isdigit())
        if digits != raw:
            self._syncing = True
            entry.set_text(digits)
            entry.set_position(len(digits))
            self._syncing = False

        max_len = entry.get_max_length()
        if max_len > 0 and len(digits) >= max_len:
            if idx == 0:
                self.seg2.grab_focus()
            elif idx == 1:
                self.seg3.grab_focus()

        iso = self.get_iso()
        if iso:
            self._iso_value = iso
        self._on_changed()

    def _sync_calendar_from_iso(self, _pop: Gtk.Popover) -> None:
        iso = self.get_iso() or self._iso_value
        try:
            d = date.fromisoformat(iso)
        except ValueError:
            d = date.today()
        self._syncing = True
        try:
            self.calendar.select_day(GLib.DateTime.new_local(d.year, d.month, d.day, 0, 0, 0))
        finally:
            self._syncing = False

    def _on_calendar_day_selected(self, cal: Gtk.Calendar) -> None:
        if self._syncing:
            return
        dt = cal.get_date()
        self._iso_value = f"{dt.get_year():04d}-{dt.get_month():02d}-{dt.get_day_of_month():02d}"
        self._apply_format_and_iso()
        self._on_changed()


class HistoryChartWidget(Gtk.Revealer):
    """Expandable historical chart card for Advanced mode (2 currencies only)."""

    def __init__(
        self,
        lang: str,
        period: str,
        accent_color: str,
        decimals: int,
        on_period_changed: Callable[[str], None],
        custom_start: str = "",
        custom_end: str = "",
        date_format: str = "auto",
        time_format: str = "auto",
        on_custom_dates_changed: Callable[[str, str], None] | None = None,
        on_switch_chart_source: Callable[[str, list[HistoryPoint]], None] | None = None,
        on_bottom_source_changed: Callable[[str], None] | None = None,
    ) -> None:
        super().__init__(
            transition_type=Gtk.RevealerTransitionType.SLIDE_DOWN,
            transition_duration=240,
            reveal_child=False,
        )
        self.lang = lang
        self.period = period if period in PERIOD_KEYS else "year"
        self.accent_color = accent_color
        self.decimals = decimals
        self.date_format = date_format
        self.time_format = time_format
        self._on_period_changed = on_period_changed
        self._on_custom_dates_changed = on_custom_dates_changed
        self._on_switch_chart_source = on_switch_chart_source
        self._on_bottom_source_changed = on_bottom_source_changed

        def_start, def_end = default_custom_dates()
        self.custom_start = custom_start or def_start
        self.custom_end = custom_end or def_end

        self._points: list[HistoryPoint] = []
        self._hover_idx: int | None = None
        self._source_id = "yahoo"
        self._has_crypto = False
        self._auto_mode = False
        self._bottom_provider_ids: list[str] = []
        self._syncing_bottom_src = False
        self._status_msg: str | None = None
        self._probe_options: list[tuple[str, list[HistoryPoint]]] = []

        card = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=10)
        card.add_css_class("card")
        card.add_css_class("coincalc-card")
        card.set_margin_top(6)
        card.set_hexpand(True)

        # Header row
        header = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=10)
        self.title_lbl = Gtk.Label(xalign=0.0)
        self.title_lbl.add_css_class("heading")
        header.append(self.title_lbl)

        self.stats_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=12)
        self.stats_box.set_hexpand(True)
        self.min_lbl = Gtk.Label()
        self.min_lbl.add_css_class("coincalc-rate-label")
        self.max_lbl = Gtk.Label()
        self.max_lbl.add_css_class("coincalc-rate-label")
        self.var_lbl = Gtk.Label()
        self.stats_box.append(self.min_lbl)
        self.stats_box.append(self.max_lbl)
        self.stats_box.append(self.var_lbl)
        header.append(self.stats_box)

        # Period dropdown (Option B: unsupported periods dimmed and disabled)
        self.period_btn = Gtk.MenuButton()
        self.period_btn_label = Gtk.Label()
        p_inner = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        p_inner.append(self.period_btn_label)
        p_inner.append(Gtk.Image.new_from_icon_name("pan-down-symbolic"))
        self.period_btn.set_child(p_inner)
        self._build_period_popover()
        header.append(self.period_btn)
        card.append(header)

        # Custom date range controls (Desktop masked DD/MM/YYYY + Calendar popover)
        self.custom_section = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        custom_row = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=10)
        custom_row.set_hexpand(True)

        self.start_lbl = Gtk.Label()
        self.start_lbl.add_css_class("coincalc-rate-label")
        self.start_picker = _DateSegmentPicker(self.custom_start, lang, date_format, self._on_custom_inputs_edited)

        self.end_lbl = Gtk.Label()
        self.end_lbl.add_css_class("coincalc-rate-label")
        self.end_picker = _DateSegmentPicker(self.custom_end, lang, date_format, self._on_custom_inputs_edited)

        self.apply_dates_btn = Gtk.Button()
        self.apply_dates_btn.add_css_class("suggested-action")
        self.apply_dates_btn.connect("clicked", self._on_apply_custom_dates)

        custom_row.append(self.start_lbl)
        custom_row.append(self.start_picker)
        custom_row.append(self.end_lbl)
        custom_row.append(self.end_picker)
        spacer = Gtk.Box()
        spacer.set_hexpand(True)
        custom_row.append(spacer)
        custom_row.append(self.apply_dates_btn)
        self.custom_section.append(custom_row)

        self.date_error_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        self.date_error_box.add_css_class("coincalc-date-error")
        self.date_error_lbl = Gtk.Label(xalign=0.0)
        self.date_error_lbl.set_wrap(True)
        self.date_error_box.append(self.date_error_lbl)
        self.date_error_box.set_visible(False)
        self.custom_section.append(self.date_error_box)

        self.custom_section.set_visible(self.period == "custom")
        card.append(self.custom_section)

        # Stack: either DrawingArea or Status message + smart source prompt
        self.stack = Gtk.Stack()
        self.stack.set_transition_type(Gtk.StackTransitionType.CROSSFADE)

        self.drawing_area = Gtk.DrawingArea()
        self.drawing_area.set_content_height(225)
        self.drawing_area.set_hexpand(True)
        self.drawing_area.set_draw_func(self._draw_chart)

        motion = Gtk.EventControllerMotion()
        motion.connect("motion", self._on_motion)
        motion.connect("leave", self._on_leave)
        self.drawing_area.add_controller(motion)

        status_box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=10)
        status_box.set_valign(Gtk.Align.CENTER)
        status_box.set_margin_top(24)
        status_box.set_margin_bottom(24)

        self.status_label = Gtk.Label()
        self.status_label.add_css_class("dim-label")
        self.status_label.set_wrap(True)
        self.status_label.set_justify(Gtk.Justification.CENTER)
        status_box.append(self.status_label)

        self.probe_box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        self.probe_box.set_halign(Gtk.Align.CENTER)
        self.probe_lbl = Gtk.Label()
        self.probe_lbl.set_wrap(True)
        self.probe_lbl.set_justify(Gtk.Justification.CENTER)
        self.probe_box.append(self.probe_lbl)

        self.probe_controls = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
        self.probe_controls.set_halign(Gtk.Align.CENTER)
        self.probe_dropdown = Gtk.DropDown()
        self.probe_apply_btn = Gtk.Button()
        self.probe_apply_btn.add_css_class("suggested-action")
        self.probe_apply_btn.connect("clicked", self._on_probe_apply_clicked)
        self.probe_controls.append(self.probe_dropdown)
        self.probe_controls.append(self.probe_apply_btn)
        self.probe_box.append(self.probe_controls)
        self.probe_box.set_visible(False)
        status_box.append(self.probe_box)

        self.stack.add_named(self.drawing_area, "chart")
        self.stack.add_named(status_box, "status")
        card.append(self.stack)

        # Chart bottom bar: external title + independent/sync chart source dropdown
        bottom_src_row = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
        bottom_src_row.set_margin_top(2)
        self.bottom_source_lbl = Gtk.Label(xalign=0.0)
        self.bottom_source_lbl.add_css_class("coincalc-rate-label")
        bottom_src_row.append(self.bottom_source_lbl)
        self.bottom_source_dropdown = Gtk.DropDown()
        self.bottom_source_dropdown.connect("notify::selected", self._handle_bottom_source_selected)
        bottom_src_row.append(self.bottom_source_dropdown)
        card.append(bottom_src_row)

        self.set_child(card)
        self.update_translations(lang, date_format, time_format)

    def _handle_bottom_source_selected(self, dropdown: Gtk.DropDown, _pspec) -> None:
        if self._syncing_bottom_src:
            return
        idx = dropdown.get_selected()
        if 0 <= idx < len(self._bottom_provider_ids) and self._on_bottom_source_changed:
            self._on_bottom_source_changed(self._bottom_provider_ids[idx])

    def sync_period_selection(self, pkey: str) -> None:
        """Update displayed period after cascade resolution without firing _on_period_changed."""
        if pkey in PERIOD_KEYS:
            self.period = pkey
            self.period_btn_label.set_text(tr(self.lang, f"period_{pkey}"))
            self.custom_section.set_visible(pkey == "custom")

    def _build_period_popover(self) -> None:
        pop = Gtk.Popover()
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=2)
        box.set_margin_top(4)
        box.set_margin_bottom(4)
        box.set_margin_start(4)
        box.set_margin_end(4)

        self._period_buttons: dict[str, Gtk.Button] = {}
        for pkey in PERIOD_KEYS:
            btn = Gtk.Button()
            btn.add_css_class("flat")
            btn.connect("clicked", lambda _b, k=pkey: self._select_period(k))
            self._period_buttons[pkey] = btn
            box.append(btn)

        pop.set_child(box)
        pop.connect("show", lambda _p: self.update_source_support(self._source_id, self._has_crypto, self._auto_mode))
        self.period_btn.set_popover(pop)

    def _select_period(self, pkey: str) -> None:
        self.period = pkey
        self.period_btn.get_popover().popdown()
        self.period_btn_label.set_text(tr(self.lang, f"period_{pkey}"))
        self.custom_section.set_visible(pkey == "custom")
        self._validate_custom_dates_ui()
        self._on_period_changed(pkey)

    def _on_custom_inputs_edited(self) -> None:
        self._validate_custom_dates_ui()

    def _validate_custom_dates_ui(self) -> bool:
        if self.period != "custom":
            self.date_error_box.set_visible(False)
            self.start_picker.set_invalid(False)
            self.end_picker.set_invalid(False)
            return True
        s_iso = self.start_picker.get_iso()
        e_iso = self.end_picker.get_iso()
        if not s_iso or not e_iso:
            self.date_error_lbl.set_text(tr(self.lang, "custom_date_invalid"))
            self.date_error_box.set_visible(True)
            self.start_picker.set_invalid(not bool(s_iso))
            self.end_picker.set_invalid(not bool(e_iso))
            return False
        ok, _sd, _ed, err_key = validate_custom_date_range(s_iso, e_iso)
        if not ok:
            self.date_error_lbl.set_text(tr(self.lang, err_key))
            self.date_error_box.set_visible(True)
            self.start_picker.set_invalid(True)
            self.end_picker.set_invalid(True)
            return False
        self.date_error_box.set_visible(False)
        self.start_picker.set_invalid(False)
        self.end_picker.set_invalid(False)
        self.custom_start = s_iso
        self.custom_end = e_iso
        return True

    def _on_apply_custom_dates(self, _btn: Gtk.Button) -> None:
        if not self._validate_custom_dates_ui():
            return
        if self._on_custom_dates_changed:
            self._on_custom_dates_changed(self.custom_start, self.custom_end)

    def update_source_support(
        self,
        source_id: str,
        has_crypto: bool | None = None,
        auto_mode: bool | None = None,
    ) -> None:
        self._source_id = source_id
        if has_crypto is not None:
            self._has_crypto = has_crypto
        if auto_mode is not None:
            self._auto_mode = auto_mode
        if self._auto_mode:
            supported = supported_periods_for_category(self._has_crypto)
        else:
            info = PROVIDER_MAP.get(source_id)
            supported = info.supported_periods if info else frozenset()
        for pkey, btn in self._period_buttons.items():
            is_ok = pkey in supported
            btn.set_sensitive(is_ok)
            btn.set_opacity(1.0 if is_ok else 0.42)
            if is_ok:
                btn.remove_css_class("dim-label")
            else:
                btn.add_css_class("dim-label")
            btn.set_tooltip_text("" if is_ok else tr(self.lang, "chart_no_support"))

        group = CRYPTO_PROVIDERS if self._has_crypto else PROVIDERS
        chart_provs = [p for p in group if p.supported_periods]
        ids = [p.id for p in chart_provs]
        self._syncing_bottom_src = True
        try:
            if ids != self._bottom_provider_ids:
                self._bottom_provider_ids = ids
                self.bottom_source_dropdown.set_model(Gtk.StringList.new([p.name for p in chart_provs]))
            if source_id in self._bottom_provider_ids:
                self.bottom_source_dropdown.set_selected(self._bottom_provider_ids.index(source_id))
        finally:
            self._syncing_bottom_src = False

    def update_translations(self, lang: str, date_format: str | None = None, time_format: str | None = None) -> None:
        self.lang = lang
        if date_format is not None:
            self.date_format = date_format
        if time_format is not None:
            self.time_format = time_format
        for pkey, btn in self._period_buttons.items():
            btn.set_label(tr(lang, f"period_{pkey}"))
        self.period_btn_label.set_text(tr(lang, f"period_{self.period}"))
        self.start_lbl.set_text(tr(lang, "custom_start_date"))
        self.end_lbl.set_text(tr(lang, "custom_end_date"))
        self.apply_dates_btn.set_label(tr(lang, "custom_apply"))
        self.probe_apply_btn.set_label(tr(lang, "chart_apply_source"))
        self.bottom_source_lbl.set_text(tr(lang, "chart_source_label"))
        self.start_picker.set_format(lang, self.date_format)
        self.end_picker.set_format(lang, self.date_format)
        self._validate_custom_dates_ui()
        self.update_source_support(self._source_id, self._has_crypto, self._auto_mode)
        self._refresh_stats()
        if self._status_msg:
            self.status_label.set_text(self._status_msg)
        self.drawing_area.queue_draw()

    def set_style(self, accent_color: str, decimals: int) -> None:
        self.accent_color = accent_color
        self.decimals = decimals
        self._refresh_stats()
        self.drawing_area.queue_draw()

    @property
    def has_points(self) -> bool:
        return bool(self._points)

    def set_disabled_multi(self) -> None:
        self._points = []
        self._status_msg = tr(self.lang, "chart_disabled_multi")
        self.title_lbl.set_text(tr(self.lang, "chart_title"))
        self.stats_box.set_visible(False)
        self.period_btn.set_sensitive(False)
        self.probe_box.set_visible(False)
        self.status_label.set_text(self._status_msg)
        self.stack.set_visible_child_name("status")

    def set_probing_state(self, base: str, target: str, source_id: str, support_source_id: str | None = None) -> None:
        """Display chart warning + loading prompt while probing free sources."""
        self.period_btn.set_sensitive(True)
        self.update_source_support(support_source_id or source_id)
        self.title_lbl.set_text(f"{base} → {target}")
        self._points = []
        self._probe_options = []
        info = PROVIDER_MAP.get(source_id)
        supported = info.supported_periods if info else frozenset()
        self._status_msg = tr(self.lang, "chart_no_support" if self.period not in supported else "chart_unavailable")
        self.stats_box.set_visible(False)
        self.status_label.set_text(self._status_msg)
        self.probe_lbl.set_text(tr(self.lang, "chart_probing_sources"))
        self.probe_controls.set_visible(False)
        self.probe_box.set_visible(True)
        self.stack.set_visible_child_name("status")

    def set_probe_results(self, options: list[tuple[str, list[HistoryPoint]]]) -> None:
        """Populate smart source dropdown with providers that have available chart data."""
        self._probe_options = options
        if not options:
            self.probe_lbl.set_text(tr(self.lang, "chart_no_other_sources"))
            self.probe_controls.set_visible(False)
            self.probe_box.set_visible(True)
            return
        names = [PROVIDER_MAP[cid].name if cid in PROVIDER_MAP else cid for cid, _pts in options]
        self.probe_dropdown.set_model(Gtk.StringList.new(names))
        self.probe_dropdown.set_selected(0)
        self.probe_lbl.set_text(tr(self.lang, "chart_prompt_switch"))
        self.probe_apply_btn.set_label(tr(self.lang, "chart_apply_source"))
        self.probe_controls.set_visible(True)
        self.probe_box.set_visible(True)

    def _on_probe_apply_clicked(self, _btn: Gtk.Button) -> None:
        idx = self.probe_dropdown.get_selected()
        if idx < 0 or idx >= len(self._probe_options):
            return
        cid, pts = self._probe_options[idx]
        if self._on_switch_chart_source:
            self._on_switch_chart_source(cid, pts)

    def set_data(
        self,
        base: str,
        target: str,
        points: list[HistoryPoint],
        source_id: str,
        support_source_id: str | None = None,
    ) -> None:
        self.period_btn.set_sensitive(True)
        effective_support = support_source_id or source_id
        self.update_source_support(effective_support)
        self.title_lbl.set_text(f"{base} → {target}")
        clean_points = [p for p in points if math.isfinite(p.value) and p.value > 0]
        self._points = clean_points
        self._hover_idx = None

        info = PROVIDER_MAP.get(source_id)
        supported = info.supported_periods if info else frozenset()

        if self.period not in (supported_periods_for_category(self._has_crypto) if self._auto_mode else supported):
            self._status_msg = tr(self.lang, "chart_no_support")
            self.stats_box.set_visible(False)
            self.probe_box.set_visible(False)
            self.status_label.set_text(self._status_msg)
            self.stack.set_visible_child_name("status")
            return

        if len(clean_points) < 2:
            self._status_msg = tr(self.lang, "chart_unavailable")
            self.stats_box.set_visible(False)
            self.probe_box.set_visible(False)
            self.status_label.set_text(self._status_msg)
            self.stack.set_visible_child_name("status")
            return

        self._status_msg = None
        self.probe_box.set_visible(False)
        self.stats_box.set_visible(True)
        self._refresh_stats()
        self.stack.set_visible_child_name("chart")
        self.drawing_area.queue_draw()

    def _refresh_stats(self) -> None:
        if len(self._points) < 2:
            return
        vals = [p.value for p in self._points]
        vmin = min(vals)
        vmax = max(vals)
        first = vals[0]
        last = vals[-1]
        pct = ((last - first) / first * 100.0) if first else 0.0

        self.min_lbl.set_text(f"{tr(self.lang, 'min_label')}: {vmin:.{self.decimals}f}")
        self.max_lbl.set_text(f"{tr(self.lang, 'max_label')}: {vmax:.{self.decimals}f}")
        sign = "+" if pct >= 0 else ""
        self.var_lbl.set_text(f"{tr(self.lang, 'var_label')}: {sign}{pct:.2f}%")
        self.var_lbl.remove_css_class("coincalc-var-pos")
        self.var_lbl.remove_css_class("coincalc-var-neg")
        self.var_lbl.add_css_class("coincalc-var-pos" if pct >= 0 else "coincalc-var-neg")

    def _span_days(self) -> int | None:
        if len(self._points) < 2:
            return None
        return max(1, (self._points[-1].timestamp - self._points[0].timestamp) // 86400)

    def _format_pt_label(self, pt: HistoryPoint) -> str:
        return format_history_label(
            pt.timestamp,
            self.period,
            self.lang,
            self.date_format,
            self.time_format,
            span_days=self._span_days(),
        )

    def _on_motion(self, _ctrl: Gtk.EventControllerMotion, x: float, _y: float) -> None:
        if len(self._points) < 2:
            return
        width = self.drawing_area.get_width()
        pad_l, pad_r = 64, 18
        plot_w = max(1, width - pad_l - pad_r)
        rel = max(0.0, min(1.0, (x - pad_l) / plot_w))
        idx = round(rel * (len(self._points) - 1))
        if idx != self._hover_idx:
            self._hover_idx = idx
            self.drawing_area.queue_draw()

    def _on_leave(self, _ctrl: Gtk.EventControllerMotion) -> None:
        if self._hover_idx is not None:
            self._hover_idx = None
            self.drawing_area.queue_draw()

    def _draw_chart(self, _area: Gtk.DrawingArea, cr: cairo.Context, width: int, height: int) -> None:
        if len(self._points) < 2:
            return

        pad_l, pad_r, pad_t, pad_b = 64, 18, 22, 28
        plot_w = max(10, width - pad_l - pad_r)
        plot_h = max(10, height - pad_t - pad_b)

        vals = [p.value for p in self._points]
        vmin = min(vals)
        vmax = max(vals)
        span = vmax - vmin
        if span == 0:
            span = max(1e-6, vmax * 0.01)
            vmin -= span / 2
            vmax += span / 2
        else:
            vmin -= span * 0.08
            vmax += span * 0.08
            span = vmax - vmin

        r, g, b = parse_hex_rgb(self.accent_color)

        cr.set_line_width(1.0)
        cr.select_font_face("Sans", cairo.FONT_SLANT_NORMAL, cairo.FONT_WEIGHT_NORMAL)
        cr.set_font_size(10.5)
        steps = 4
        for i in range(steps + 1):
            frac = i / steps
            y = pad_t + plot_h - frac * plot_h
            val = vmin + frac * span
            cr.set_source_rgba(0.5, 0.5, 0.5, 0.18)
            cr.move_to(pad_l, y)
            cr.line_to(pad_l + plot_w, y)
            cr.stroke()

            cr.set_source_rgba(0.55, 0.55, 0.55, 0.9)
            lbl = f"{val:.{min(self.decimals, 4)}f}"
            ext = cr.text_extents(lbl)
            cr.move_to(pad_l - ext.width - 8, y + ext.height / 2)
            cr.show_text(lbl)

        coords: list[tuple[float, float]] = []
        n = len(self._points)
        for i, p in enumerate(self._points):
            px = pad_l + (i / (n - 1)) * plot_w
            py = pad_t + plot_h - ((p.value - vmin) / span) * plot_h
            coords.append((px, py))

        pat = cairo.LinearGradient(0, pad_t, 0, pad_t + plot_h)
        pat.add_color_stop_rgba(0, r, g, b, 0.30)
        pat.add_color_stop_rgba(1, r, g, b, 0.02)
        cr.move_to(coords[0][0], pad_t + plot_h)
        for px, py in coords:
            cr.line_to(px, py)
        cr.line_to(coords[-1][0], pad_t + plot_h)
        cr.close_path()
        cr.set_source(pat)
        cr.fill()

        cr.set_source_rgb(r, g, b)
        cr.set_line_width(2.4)
        cr.set_line_join(cairo.LINE_JOIN_ROUND)
        cr.move_to(*coords[0])
        for px, py in coords[1:]:
            cr.line_to(px, py)
        cr.stroke()

        cr.set_source_rgba(0.55, 0.55, 0.55, 0.9)
        for idx, align in [(0, 0.0), (n // 2, 0.5), (n - 1, 1.0)]:
            txt = self._format_pt_label(self._points[idx])
            ext = cr.text_extents(txt)
            tx = coords[idx][0] - ext.width * align
            tx = max(pad_l, min(pad_l + plot_w - ext.width, tx))
            cr.move_to(tx, height - 6)
            cr.show_text(txt)

        if self._hover_idx is not None and 0 <= self._hover_idx < n:
            hx, hy = coords[self._hover_idx]
            pt = self._points[self._hover_idx]

            cr.set_source_rgba(r, g, b, 0.45)
            cr.set_line_width(1.2)
            cr.set_dash([4, 3])
            cr.move_to(hx, pad_t)
            cr.line_to(hx, pad_t + plot_h)
            cr.stroke()
            cr.set_dash([])

            cr.set_source_rgb(r, g, b)
            cr.arc(hx, hy, 5.0, 0, 2 * math.pi)
            cr.fill()
            cr.set_source_rgb(1, 1, 1)
            cr.arc(hx, hy, 2.3, 0, 2 * math.pi)
            cr.fill()

            tip = f"{self._format_pt_label(pt)}  •  {pt.value:.{self.decimals}f}"
            cr.set_font_size(11.5)
            ext = cr.text_extents(tip)
            tw = ext.width + 16
            th = 24
            tx = min(max(pad_l, hx - tw / 2), width - tw - 6)
            ty = max(4, hy - th - 10)
            if ty < 4:
                ty = hy + 12

            rad = 6
            cr.new_sub_path()
            cr.arc(tx + tw - rad, ty + rad, rad, -math.pi / 2, 0)
            cr.arc(tx + tw - rad, ty + th - rad, rad, 0, math.pi / 2)
            cr.arc(tx + rad, ty + th - rad, rad, math.pi / 2, math.pi)
            cr.arc(tx + rad, ty + rad, rad, math.pi, 3 * math.pi / 2)
            cr.close_path()
            cr.set_source_rgba(0.12, 0.12, 0.14, 0.90)
            cr.fill()

            cr.set_source_rgb(1, 1, 1)
            cr.move_to(tx + 8, ty + 16)
            cr.show_text(tip)
