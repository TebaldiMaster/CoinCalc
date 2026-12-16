"""Currency column widget with searchable currency selector, math entry, and copy actions."""

from typing import Callable

import gi

gi.require_version("Gtk", "4.0")
from gi.repository import Gdk, GLib, Gtk

from ..calculator import evaluate_expression, format_amount, is_math_expression
from ..currencies import get_currency, is_crypto, search_currencies
from ..i18n import tr


class CurrencyColumn(Gtk.Box):
    """A single currency column in the multi-column converter."""

    def __init__(
        self,
        index: int,
        code: str,
        lang: str,
        scale_name: str | None,
        on_currency_changed: Callable[[int, str], None],
        on_value_changed: Callable[[int, str], None],
        on_focus: Callable[[int], None],
        on_remove: Callable[[int], None],
        on_copy_formatted: Callable[[int], str],
        on_scale_changed: Callable[[int, str], None],
        display_mode: str = "code_name",
        on_toggle_keypad: Callable[[], None] | None = None,
    ) -> None:
        super().__init__(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        self.index = index
        self.code = code
        self.lang = lang
        self.display_mode = display_mode if display_mode in ("code", "code_name", "name") else "code_name"
        self.category = "crypto" if is_crypto(code) else "fiat"
        self.scale_name = scale_name
        self._on_currency_changed = on_currency_changed
        self._on_value_changed = on_value_changed
        self._on_focus = on_focus
        self._on_remove = on_remove
        self._on_copy_formatted = on_copy_formatted
        self._on_scale_changed = on_scale_changed
        self._on_toggle_keypad = on_toggle_keypad
        self._updating_text = False
        self._syncing_cat = False
        self._has_focus = False

        self.add_css_class("card")
        self.add_css_class("coincalc-card")
        self.set_hexpand(True)
        self.set_vexpand(True)
        self.set_size_request(210, -1)

        # Category switch row (Fiat | Crypto) + Remove button
        cat_row = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        cat_group = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL)
        cat_group.add_css_class("linked")
        self.fiat_btn = Gtk.ToggleButton()
        self.fiat_btn.add_css_class("coincalc-mini-toggle")
        self.crypto_btn = Gtk.ToggleButton(group=self.fiat_btn)
        self.crypto_btn.add_css_class("coincalc-mini-toggle")
        self.fiat_btn.set_active(self.category == "fiat")
        self.crypto_btn.set_active(self.category == "crypto")
        self.fiat_btn.connect("toggled", self._on_cat_toggled, "fiat")
        self.crypto_btn.connect("toggled", self._on_cat_toggled, "crypto")
        cat_group.append(self.fiat_btn)
        cat_group.append(self.crypto_btn)
        cat_row.append(cat_group)

        spacer = Gtk.Box()
        spacer.set_hexpand(True)
        cat_row.append(spacer)

        self.remove_btn = Gtk.Button.new_from_icon_name("window-close-symbolic")
        self.remove_btn.add_css_class("flat")
        self.remove_btn.add_css_class("circular")
        self.remove_btn.connect("clicked", lambda _b: self._on_remove(self.index))
        cat_row.append(self.remove_btn)
        self.append(cat_row)

        # Currency selector row
        top_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=4)
        self.selector_btn = Gtk.MenuButton()
        self.selector_btn.add_css_class("flat")
        self.selector_btn.add_css_class("coincalc-currency-btn")
        self.selector_btn.set_hexpand(True)

        self._selector_label = Gtk.Label(xalign=0.0)
        self._selector_label.set_ellipsize(3)  # PANGO_ELLIPSIZE_END
        arrow = Gtk.Image.new_from_icon_name("pan-down-symbolic")
        btn_inner = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        btn_inner.append(self._selector_label)
        btn_inner.append(arrow)
        self.selector_btn.set_child(btn_inner)
        self._build_selector_popover()
        top_box.append(self.selector_btn)
        self.append(top_box)

        # Value entry
        self.entry = Gtk.Entry()
        self.entry.add_css_class("coincalc-value-entry")
        self.entry.set_placeholder_text("0.00")
        self.entry.set_hexpand(True)
        self._changed_id = self.entry.connect("changed", self._handle_entry_changed)
        self.entry.connect("activate", lambda _e: self.commit_expression())
        self.entry.connect("icon-release", self._on_entry_icon_release)

        focus_ctrl = Gtk.EventControllerFocus()
        focus_ctrl.connect("enter", self._on_entry_focus_enter)
        focus_ctrl.connect("leave", self._on_entry_focus_leave)
        self.entry.add_controller(focus_ctrl)
        self.append(self.entry)

        # Expression preview label
        self.expr_label = Gtk.Label(xalign=0.0)
        self.expr_label.add_css_class("coincalc-expr-badge")
        self.expr_label.set_visible(False)
        self.append(self.expr_label)

        # Sub-unit scale selector (e.g. BTC / mBTC / sat)
        self.scale_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL)
        self.scale_box.add_css_class("linked")
        self.scale_box.set_visible(False)
        self.append(self.scale_box)

        # Wise tax / fee deduction description (dedicated line below value)
        self.tax_label = Gtk.Label(xalign=0.0)
        self.tax_label.add_css_class("coincalc-expr-badge")
        self.tax_label.set_ellipsize(3)
        self.tax_label.set_visible(False)
        self.append(self.tax_label)

        # Bottom bar: unit rate + copy buttons
        bottom_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=4)
        self.rate_label = Gtk.Label(xalign=0.0)
        self.rate_label.add_css_class("coincalc-rate-label")
        self.rate_label.set_hexpand(True)
        self.rate_label.set_ellipsize(3)  # PANGO_ELLIPSIZE_END; avoid wrap oscillation in ScrolledWindow
        bottom_box.append(self.rate_label)

        self.copy_val_btn = Gtk.Button.new_from_icon_name("edit-copy-symbolic")
        self.copy_val_btn.add_css_class("flat")
        self.copy_val_btn.add_css_class("circular")
        self.copy_val_btn.connect("clicked", lambda _b: self._copy_text(self.entry.get_text()))
        bottom_box.append(self.copy_val_btn)

        self.copy_fmt_btn = Gtk.Button.new_from_icon_name("view-list-symbolic")
        self.copy_fmt_btn.add_css_class("flat")
        self.copy_fmt_btn.add_css_class("circular")
        self.copy_fmt_btn.connect("clicked", lambda _b: self._copy_text(self._on_copy_formatted(self.index)))
        bottom_box.append(self.copy_fmt_btn)

        self.append(bottom_box)

        self.copied_label = Gtk.Label(xalign=1.0)
        self.copied_label.add_css_class("coincalc-expr-badge")
        self.copied_label.set_visible(False)
        self.append(self.copied_label)

        self.set_currency(code)
        self.update_translations(lang)

    def _build_selector_popover(self) -> None:
        pop = Gtk.Popover()
        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        box.set_size_request(260, 320)
        box.set_margin_top(6)
        box.set_margin_bottom(6)
        box.set_margin_start(6)
        box.set_margin_end(6)

        self._search_entry = Gtk.SearchEntry()
        self._search_entry.connect("search-changed", self._on_search_changed)
        box.append(self._search_entry)

        scrolled = Gtk.ScrolledWindow()
        scrolled.set_vexpand(True)
        scrolled.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)

        self._list_box = Gtk.ListBox()
        self._list_box.set_selection_mode(Gtk.SelectionMode.NONE)
        self._list_box.connect("row-activated", self._on_row_activated)
        scrolled.set_child(self._list_box)
        box.append(scrolled)

        pop.set_child(box)
        pop.connect("show", lambda _p: self._reset_search())
        self.selector_btn.set_popover(pop)
        self._populate_list(search_currencies("", self.category))

    def _on_cat_toggled(self, btn: Gtk.ToggleButton, cat: str) -> None:
        if self._syncing_cat or not btn.get_active():
            return
        self.category = cat
        self._populate_list(search_currencies("", self.category))
        if (cat == "crypto") != is_crypto(self.code):
            default_code = "BTC" if cat == "crypto" else "USD"
            self.set_currency(default_code)
            self._on_currency_changed(self.index, default_code)

    def _reset_search(self) -> None:
        self._search_entry.set_text("")
        self._populate_list(search_currencies("", self.category))
        self._search_entry.grab_focus()

    def _on_search_changed(self, entry: Gtk.SearchEntry) -> None:
        self._populate_list(search_currencies(entry.get_text(), self.category))

    def _populate_list(self, items) -> None:
        while True:
            row = self._list_box.get_row_at_index(0)
            if row is None:
                break
            self._list_box.remove(row)
        for cur in items:
            row = Gtk.ListBoxRow()
            row.currency_code = cur.code
            hbox = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
            hbox.set_margin_top(6)
            hbox.set_margin_bottom(6)
            hbox.set_margin_start(8)
            hbox.set_margin_end(8)
            name = cur.name_pt if self.lang == "pt_BR" else cur.name_en
            lbl = Gtk.Label(label=f"{cur.flag}  {cur.code} — {name}", xalign=0.0)
            lbl.set_ellipsize(3)
            hbox.append(lbl)
            row.set_child(hbox)
            self._list_box.append(row)

    def _on_row_activated(self, _lb: Gtk.ListBox, row: Gtk.ListBoxRow) -> None:
        code = getattr(row, "currency_code", None)
        if code:
            self.selector_btn.get_popover().popdown()
            self.set_currency(code)
            self._on_currency_changed(self.index, code)

    def _format_selector_label(self, cur) -> str:
        name = cur.name_pt if self.lang == "pt_BR" else cur.name_en
        if self.display_mode == "code":
            return f"{cur.flag}  {cur.code}"
        if self.display_mode == "name":
            return f"{cur.flag}  {name}"
        return f"{cur.flag}  {cur.code} — {name}"

    def set_display_mode(self, mode: str) -> None:
        self.display_mode = mode if mode in ("code", "code_name", "name") else "code_name"
        cur = get_currency(self.code)
        self._selector_label.set_text(self._format_selector_label(cur))

    def set_currency(self, code: str) -> None:
        self.code = code
        cur = get_currency(code)
        self._syncing_cat = True
        self.category = cur.category
        self.fiat_btn.set_active(cur.category == "fiat")
        self.crypto_btn.set_active(cur.category == "crypto")
        self._syncing_cat = False
        self._selector_label.set_text(self._format_selector_label(cur))
        self._rebuild_scales(cur.scales)

    def _rebuild_scales(self, scales: tuple[tuple[str, float], ...]) -> None:
        while True:
            child = self.scale_box.get_first_child()
            if child is None:
                break
            self.scale_box.remove(child)
        if not scales:
            self.scale_name = None
            self.scale_box.set_visible(False)
            return
        if not self.scale_name or all(s[0] != self.scale_name for s in scales):
            self.scale_name = scales[0][0]
        first_btn: Gtk.ToggleButton | None = None
        for name, _factor in scales:
            btn = Gtk.ToggleButton(label=name, group=first_btn)
            btn.add_css_class("coincalc-mini-toggle")
            if first_btn is None:
                first_btn = btn
            btn.set_active(name == self.scale_name)
            btn.connect("toggled", self._on_scale_btn_toggled, name)
            self.scale_box.append(btn)
        self.scale_box.set_visible(True)

    def _on_scale_btn_toggled(self, btn: Gtk.ToggleButton, name: str) -> None:
        if btn.get_active() and self.scale_name != name:
            self.scale_name = name
            self._on_scale_changed(self.index, name)

    def set_active(self, active: bool) -> None:
        if active:
            self.add_css_class("coincalc-card-active")
        else:
            self.remove_css_class("coincalc-card-active")

    def set_removable(self, removable: bool) -> None:
        self.remove_btn.set_visible(removable)

    def set_value_text(self, text: str) -> None:
        self._updating_text = True
        self.entry.set_text(text)
        self.expr_label.set_visible(False)
        self._updating_text = False

    def get_value_text(self) -> str:
        return self.entry.get_text()

    def set_rate_info(self, text: str) -> None:
        self.rate_label.set_text(text)

    def set_tax_info(self, text: str) -> None:
        self.tax_label.set_text(text)
        self.tax_label.set_visible(bool(text))

    def update_translations(self, lang: str) -> None:
        self.lang = lang
        self.fiat_btn.set_label(tr(lang, "cat_fiat"))
        self.crypto_btn.set_label(tr(lang, "cat_crypto"))
        self._search_entry.set_placeholder_text(tr(lang, "search_currency"))
        self.remove_btn.set_tooltip_text(tr(lang, "remove_currency"))
        self.copy_val_btn.set_tooltip_text(tr(lang, "copy_value"))
        self.copy_fmt_btn.set_tooltip_text(tr(lang, "copy_formatted"))
        self.copied_label.set_text(tr(lang, "copied"))
        self._selector_label.set_text(self._format_selector_label(get_currency(self.code)))
        self._populate_list(search_currencies(self._search_entry.get_text(), self.category))
        self._sync_entry_calc_icon()

    def _sync_entry_calc_icon(self) -> None:
        if self._has_focus:
            self.entry.set_icon_from_icon_name(Gtk.EntryIconPosition.SECONDARY, "accessories-calculator-symbolic")
            self.entry.set_icon_activatable(Gtk.EntryIconPosition.SECONDARY, True)
            self.entry.set_icon_tooltip_text(Gtk.EntryIconPosition.SECONDARY, tr(self.lang, "calculator_icon_tooltip"))
        else:
            self.entry.set_icon_from_icon_name(Gtk.EntryIconPosition.SECONDARY, None)

    def _on_entry_focus_enter(self, _ctrl: Gtk.EventControllerFocus) -> None:
        self._has_focus = True
        self._sync_entry_calc_icon()
        self._on_focus(self.index)

    def _on_entry_focus_leave(self, _ctrl: Gtk.EventControllerFocus) -> None:
        self._has_focus = False
        self._sync_entry_calc_icon()

    def _on_entry_icon_release(self, _entry: Gtk.Entry, pos: Gtk.EntryIconPosition) -> None:
        if pos == Gtk.EntryIconPosition.SECONDARY and self._on_toggle_keypad:
            self._on_toggle_keypad()

    def _handle_entry_changed(self, entry: Gtk.Entry) -> None:
        if self._updating_text:
            return
        txt = entry.get_text()
        if is_math_expression(txt):
            val = evaluate_expression(txt)
            if val is not None:
                self.expr_label.set_text(f"= {format_amount(val, 2)}")
                self.expr_label.set_visible(True)
            else:
                self.expr_label.set_visible(False)
        else:
            self.expr_label.set_visible(False)
        self._on_value_changed(self.index, txt)

    def commit_expression(self, decimals: int = 2) -> None:
        txt = self.entry.get_text()
        if is_math_expression(txt):
            val = evaluate_expression(txt)
            if val is not None:
                self.set_value_text(f"{val:.{decimals}f}".rstrip("0").rstrip(".") if "." in f"{val:.{decimals}f}" else f"{val}")
                self._on_value_changed(self.index, self.entry.get_text())

    def apply_keypad_token(self, token: str, decimals: int = 2) -> None:
        if token == "C":
            self.entry.set_text("")
            return
        if token == "BACKSPACE":
            txt = self.entry.get_text()
            self.entry.set_text(txt[:-1])
            self.entry.set_position(-1)
            return
        if token == "=":
            self.commit_expression(decimals)
            return
        txt = self.entry.get_text()
        self.entry.set_text(txt + token)
        self.entry.set_position(-1)

    def _copy_text(self, text: str) -> None:
        if not text:
            return
        display = Gdk.Display.get_default()
        if display:
            display.get_clipboard().set(text)
            self.copied_label.set_visible(True)
            GLib.timeout_add(1400, lambda: self.copied_label.set_visible(False) and False)
