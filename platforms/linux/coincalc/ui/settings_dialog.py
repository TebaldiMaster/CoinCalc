"""Adwaita PreferencesWindow for CoinCalc settings."""

import platform
import re
import threading
from typing import Callable

import gi

gi.require_version("Gtk", "4.0")
gi.require_version("Adw", "1")
from gi.repository import Adw, Gdk, Gio, GLib, Gtk

from .. import APP_NAME, __version__
from ..catalog import catalog
from ..changelog_utils import extract_short_update_bullets, extract_version_diff_markdown
from ..errors import build_github_issue_url, format_feedback_report_body, send_formspree_report
from ..formatting import format_datetime_str
from ..i18n import LANGUAGES, tr
from ..logger import log_event, set_persist_logs
from ..paths import ROOT_DIR
from ..payments import PREFERENCES, preference, set_preference
from ..settings import AppSettings
from ..updater import UpdateCheckResult, check_for_updates
from .markdown_view import show_markdown_modal
from .theme import ACCENT_PRESETS, sanitize_hex_color

ICON_PATH = ROOT_DIR / "assets" / "coincalc.svg"
LICENSE_PATH = ROOT_DIR / "LICENSE"

CHANGELOG_FILES = {
    "pt_BR": ROOT_DIR / "docs" / "CHANGELOG.pt-BR.md",
    "es": ROOT_DIR / "docs" / "CHANGELOG.es.md",
    "de": ROOT_DIR / "docs" / "CHANGELOG.de.md",
    "fr": ROOT_DIR / "docs" / "CHANGELOG.fr.md",
    "ja": ROOT_DIR / "docs" / "CHANGELOG.ja.md",
    "en": ROOT_DIR / "CHANGELOG.md",
}


def _rgba_to_hex(rgba: Gdk.RGBA) -> str:
    return "#{:02x}{:02x}{:02x}".format(
        max(0, min(255, round(rgba.red * 255))),
        max(0, min(255, round(rgba.green * 255))),
        max(0, min(255, round(rgba.blue * 255))),
    )


def _hex_to_rgba(hex_color: str) -> Gdk.RGBA:
    rgba = Gdk.RGBA()
    if not rgba.parse(hex_color):
        rgba.parse("#3584e4")
    return rgba


class SettingsDialog(Adw.PreferencesWindow):
    """Settings window for decimals, mode, language, theme, accent & font colors."""

    def __init__(
        self,
        parent: Gtk.Window,
        settings: AppSettings,
        on_changed: Callable[[], None],
        pending_update: UpdateCheckResult | None = None,
        auto_update_error: str = "",
        on_trigger_update: Callable[[UpdateCheckResult], None] | None = None,
    ) -> None:
        super().__init__(transient_for=parent, modal=True, search_enabled=False)
        self.settings = settings
        self._on_changed = on_changed
        self._pending_update = pending_update
        self._auto_update_error = auto_update_error
        self._on_trigger_update = on_trigger_update
        self._syncing = False
        self.set_default_size(520, 580)
        self._build_ui()

    def _build_ui(self) -> None:
        lang = self.settings.language
        self.set_title(tr(lang, "settings"))

        # Page 1: General
        self._general_page = Adw.PreferencesPage(
            title=tr(lang, "settings_general"),
            icon_name="preferences-system-symbolic",
        )
        self.add(self._general_page)

        # Group 1: App behavior
        app_behavior_group = Adw.PreferencesGroup(title=tr(lang, "settings_group_app_behavior"))
        self._general_page.add(app_behavior_group)

        self._calc_behavior_row = Adw.ComboRow(
            title=tr(lang, "settings_calc_behavior"),
            subtitle=tr(lang, "settings_calc_behavior_sub"),
        )
        self._calc_behavior_row.set_model(
            Gtk.StringList.new([tr(lang, "calc_behavior_manual"), tr(lang, "calc_behavior_auto")])
        )
        self._calc_behavior_row.set_selected(1 if self.settings.desktop_calc_behavior == "auto" else 0)
        self._calc_behavior_row.connect("notify::selected", self._on_calc_behavior_changed)
        app_behavior_group.add(self._calc_behavior_row)
        self._quotes_section = Adw.ExpanderRow(title=tr(lang, "prefs_quotes"))
        self._tariffs_section = Adw.ExpanderRow(title=tr(lang, "prefs_tariffs"))
        for section, fill in ((self._quotes_section, self._fill_quotes), (self._tariffs_section, self._fill_tariffs)):
            section.rows = []
            fill()
            app_behavior_group.add(section)

        # Group 2: Sources and Charts
        sources_group = Adw.PreferencesGroup(title=tr(lang, "settings_group_sources_charts"))
        self._general_page.add(sources_group)

        # Auto-fallback source combo for quotes (Manual / Automatic)
        self._auto_fallback_row = Adw.ComboRow(
            title=tr(lang, "settings_auto_fallback"),
            subtitle=tr(lang, "settings_auto_fallback_sub"),
        )
        self._auto_fallback_row.set_model(
            Gtk.StringList.new([tr(lang, "chart_fallback_manual"), tr(lang, "chart_fallback_auto")])
        )
        self._auto_fallback_row.set_selected(1 if self.settings.auto_fallback_source else 0)
        self._auto_fallback_row.connect("notify::selected", self._on_auto_fallback_changed)
        sources_group.add(self._auto_fallback_row)

        # Chart source fallback behavior (Manual default / Auto)
        self._chart_fallback_row = Adw.ComboRow(
            title=tr(lang, "settings_chart_fallback"),
            subtitle=tr(lang, "settings_chart_fallback_sub"),
        )
        self._chart_fallback_row.set_model(
            Gtk.StringList.new([tr(lang, "chart_fallback_manual"), tr(lang, "chart_fallback_auto")])
        )
        self._chart_fallback_row.set_selected(0 if self.settings.chart_fallback_mode != "auto" else 1)
        self._chart_fallback_row.connect("notify::selected", self._on_chart_fallback_changed)
        sources_group.add(self._chart_fallback_row)

        # Sync chart source with quote source (Auto default / Manual)
        self._chart_sync_row = Adw.ComboRow(
            title=tr(lang, "settings_chart_sync_source"),
            subtitle=tr(lang, "settings_chart_sync_source_sub"),
        )
        self._chart_sync_row.set_model(
            Gtk.StringList.new([tr(lang, "chart_fallback_auto"), tr(lang, "chart_fallback_manual")])
        )
        self._chart_sync_row.set_selected(0 if self.settings.chart_source_sync == "auto" else 1)
        self._chart_sync_row.connect("notify::selected", self._on_chart_sync_changed)
        sources_group.add(self._chart_sync_row)

        # Group 3: Updates and diagnostics
        updates_group = Adw.PreferencesGroup(title=tr(lang, "settings_group_updates_diag"))
        self._general_page.add(updates_group)

        # Auto-check updates switch
        self._auto_check_row = Adw.SwitchRow(
            title=tr(lang, "settings_auto_check"),
            subtitle=tr(lang, "settings_auto_check_sub"),
        )
        self._auto_check_row.set_active(self.settings.auto_check_updates)
        self._auto_check_row.connect("notify::active", self._on_auto_check_changed)
        updates_group.add(self._auto_check_row)

        # Auto-update switch (only enabled when auto_check_updates is active)
        self._auto_update_row = Adw.SwitchRow(
            title=tr(lang, "settings_auto_update"),
            subtitle=tr(lang, "settings_auto_update_sub"),
        )
        self._auto_update_row.set_active(self.settings.auto_update)
        self._auto_update_row.set_sensitive(self.settings.auto_check_updates)
        self._auto_update_row.connect("notify::active", self._on_auto_update_changed)
        updates_group.add(self._auto_update_row)

        # Persist logs switch
        self._persist_logs_row = Adw.SwitchRow(
            title=tr(lang, "settings_persist_logs"),
            subtitle=tr(lang, "settings_persist_logs_sub"),
        )
        self._persist_logs_row.set_active(self.settings.persist_logs)
        self._persist_logs_row.connect("notify::active", self._on_persist_logs_changed)
        updates_group.add(self._persist_logs_row)

        # Delete logs after 7 days (ON by default; dimmed when persist_logs is OFF)
        self._delete_logs_7d_row = Adw.SwitchRow(
            title=tr(lang, "settings_delete_logs_7d"),
            subtitle=tr(lang, "settings_delete_logs_7d_sub"),
        )
        self._delete_logs_7d_row.set_active(self.settings.delete_logs_after_7_days)
        self._delete_logs_7d_row.set_sensitive(self.settings.persist_logs)
        self._delete_logs_7d_row.connect("notify::active", self._on_delete_logs_7d_changed)
        updates_group.add(self._delete_logs_7d_row)

        # Page 2: Appearance
        self._app_page = Adw.PreferencesPage(
            title=tr(lang, "settings_appearance"),
            icon_name="applications-graphics-symbolic",
        )
        self.add(self._app_page)

        # Group 1: Display behavior (exact order: Language -> Date format -> Time format -> Default mode -> Currency display -> Decimals -> Zoom)
        display_group = Adw.PreferencesGroup(title=tr(lang, "settings_group_display_behavior"))
        self._app_page.add(display_group)

        # 1. Language (6 languages)
        self._lang_row = Adw.ComboRow(title=tr(lang, "settings_language"))
        self._lang_row.set_model(Gtk.StringList.new([name for _code, name in LANGUAGES]))
        lang_idx = next((i for i, (c, _n) in enumerate(LANGUAGES) if c == lang), 0)
        self._lang_row.set_selected(lang_idx)
        self._lang_row.connect("notify::selected", self._on_lang_changed)
        display_group.add(self._lang_row)

        # 2. Date format (Auto / European / American)
        self._date_format_row = Adw.ComboRow(title=tr(lang, "settings_date_format"))
        self._date_format_row.set_model(
            Gtk.StringList.new([
                tr(lang, "date_format_auto"),
                tr(lang, "date_format_eu"),
                tr(lang, "date_format_us"),
            ])
        )
        df_idx = {"auto": 0, "eu": 1, "us": 2}.get(self.settings.date_format, 0)
        self._date_format_row.set_selected(df_idx)
        self._date_format_row.connect("notify::selected", self._on_date_format_changed)
        display_group.add(self._date_format_row)

        # 3. Time format (Auto / 24h / 12h AM-PM)
        self._time_format_row = Adw.ComboRow(title=tr(lang, "settings_time_format"))
        self._time_format_row.set_model(
            Gtk.StringList.new([
                tr(lang, "time_format_auto"),
                tr(lang, "time_format_24h"),
                tr(lang, "time_format_12h"),
            ])
        )
        tf_idx = {"auto": 0, "24h": 1, "12h": 2}.get(self.settings.time_format, 0)
        self._time_format_row.set_selected(tf_idx)
        self._time_format_row.connect("notify::selected", self._on_time_format_changed)
        display_group.add(self._time_format_row)

        # 4. Default display mode (Simple / Charts)
        self._mode_row = Adw.ComboRow(title=tr(lang, "settings_mode"))
        self._mode_row.set_model(Gtk.StringList.new([tr(lang, "simple_mode"), tr(lang, "advanced_mode")]))
        self._mode_row.set_selected(0 if self.settings.mode == "simple" else 1)
        self._mode_row.connect("notify::selected", self._on_mode_changed)
        display_group.add(self._mode_row)

        # 5. Currency display format (Code only / Code & name [default] / Name only)
        self._display_row = Adw.ComboRow(title=tr(lang, "settings_currency_display"))
        self._display_row.set_model(
            Gtk.StringList.new([
                tr(lang, "display_code_only"),
                tr(lang, "display_code_name"),
                tr(lang, "display_name_only"),
            ])
        )
        disp_idx = {"code": 0, "code_name": 1, "name": 2}.get(self.settings.currency_display_mode, 1)
        self._display_row.set_selected(disp_idx)
        self._display_row.connect("notify::selected", self._on_display_mode_changed)
        display_group.add(self._display_row)

        # 6. Decimals (2-10)
        adj = Gtk.Adjustment(value=self.settings.decimals, lower=2, upper=10, step_increment=1, page_increment=1)
        self._decimals_row = Adw.SpinRow(
            title=tr(lang, "settings_decimals"),
            subtitle=tr(lang, "settings_decimals_sub"),
            adjustment=adj,
        )
        self._decimals_row.connect("notify::value", self._on_decimals_changed)
        display_group.add(self._decimals_row)

        # 7. Zoom (%)
        zoom_adj = Gtk.Adjustment(value=self.settings.zoom_percent, lower=75, upper=150, step_increment=5, page_increment=15)
        self._zoom_row = Adw.SpinRow(
            title=tr(lang, "settings_zoom"),
            subtitle=tr(lang, "settings_zoom_sub"),
            adjustment=zoom_adj,
        )
        self._zoom_row.connect("notify::value", self._on_zoom_changed)
        display_group.add(self._zoom_row)

        # 8. Show desktop shortcut header button (Desktop only)
        self._desktop_shortcut_btn_row = Adw.SwitchRow(
            title=tr(lang, "settings_show_desktop_shortcut"),
            subtitle=tr(lang, "settings_show_desktop_shortcut_sub"),
        )
        self._desktop_shortcut_btn_row.set_active(self.settings.show_desktop_shortcut_btn)
        self._desktop_shortcut_btn_row.connect("notify::active", self._on_desktop_shortcut_btn_changed)
        display_group.add(self._desktop_shortcut_btn_row)

        # Group 2: Colors and themes
        colors_group = Adw.PreferencesGroup(title=tr(lang, "settings_group_colors_themes"))
        self._app_page.add(colors_group)

        # Theme (System / Light / Dark)
        self._theme_row = Adw.ComboRow(title=tr(lang, "settings_theme"))
        self._theme_row.set_model(
            Gtk.StringList.new([tr(lang, "theme_system"), tr(lang, "theme_light"), tr(lang, "theme_dark")])
        )
        theme_idx = {"system": 0, "light": 1, "dark": 2}.get(self.settings.theme, 0)
        self._theme_row.set_selected(theme_idx)
        self._theme_row.connect("notify::selected", self._on_theme_changed)
        colors_group.add(self._theme_row)

        # Accent color presets
        accent_row = Adw.ActionRow(title=tr(lang, "settings_accent"))
        swatch_box = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        swatch_box.set_valign(Gtk.Align.CENTER)
        for name, hex_val in ACCENT_PRESETS:
            btn = Gtk.Button()
            btn.add_css_class("coincalc-swatch")
            btn.set_tooltip_text(name)
            prov = Gtk.CssProvider()
            prov.load_from_data(f"button {{ background: {hex_val}; border: 2px solid alpha(#000, 0.2); }}".encode())
            btn.get_style_context().add_provider(prov, Gtk.STYLE_PROVIDER_PRIORITY_APPLICATION)
            btn.connect("clicked", lambda _b, c=hex_val: self._set_accent(c))
            swatch_box.append(btn)
        accent_row.add_suffix(swatch_box)
        colors_group.add(accent_row)

        # Custom accent color picker
        custom_accent_row = Adw.ActionRow(title=tr(lang, "settings_custom_accent"))
        self._accent_picker = Gtk.ColorDialogButton(dialog=Gtk.ColorDialog())
        self._accent_picker.set_rgba(_hex_to_rgba(self.settings.accent_color))
        self._accent_picker.set_valign(Gtk.Align.CENTER)
        self._accent_picker.connect("notify::rgba", self._on_accent_picker)
        custom_accent_row.add_suffix(self._accent_picker)
        colors_group.add(custom_accent_row)

        # Font color (Auto / Custom)
        self._font_mode_row = Adw.ComboRow(title=tr(lang, "settings_font_color"))
        self._font_mode_row.set_model(Gtk.StringList.new([tr(lang, "font_auto"), tr(lang, "font_custom")]))
        self._font_mode_row.set_selected(0 if self.settings.font_color_mode == "auto" else 1)
        self._font_mode_row.connect("notify::selected", self._on_font_mode_changed)
        colors_group.add(self._font_mode_row)

        self._font_color_row = Adw.ActionRow(title=tr(lang, "settings_custom_font"))
        self._font_picker = Gtk.ColorDialogButton(dialog=Gtk.ColorDialog())
        self._font_picker.set_rgba(_hex_to_rgba(self.settings.font_color))
        self._font_picker.set_valign(Gtk.Align.CENTER)
        self._font_picker.connect("notify::rgba", self._on_font_picker)
        self._font_color_row.add_suffix(self._font_picker)
        self._font_color_row.set_sensitive(self.settings.font_color_mode == "custom")
        colors_group.add(self._font_color_row)

        # Background color (Auto / Custom)
        self._bg_mode_row = Adw.ComboRow(title=tr(lang, "settings_bg_color"))
        self._bg_mode_row.set_model(Gtk.StringList.new([tr(lang, "font_auto"), tr(lang, "font_custom")]))
        self._bg_mode_row.set_selected(0 if self.settings.bg_color_mode == "auto" else 1)
        self._bg_mode_row.connect("notify::selected", self._on_bg_mode_changed)
        colors_group.add(self._bg_mode_row)

        self._bg_color_row = Adw.ActionRow(title=tr(lang, "settings_custom_bg"))
        self._bg_picker = Gtk.ColorDialogButton(dialog=Gtk.ColorDialog())
        self._bg_picker.set_rgba(_hex_to_rgba(self.settings.bg_color))
        self._bg_picker.set_valign(Gtk.Align.CENTER)
        self._bg_picker.connect("notify::rgba", self._on_bg_picker)
        self._bg_color_row.add_suffix(self._bg_picker)
        self._bg_color_row.set_sensitive(self.settings.bg_color_mode == "custom")
        colors_group.add(self._bg_color_row)

        # Auto-contrast toggle for custom colors
        self._auto_contrast_row = Adw.SwitchRow(
            title=tr(lang, "settings_auto_contrast"),
            subtitle=tr(lang, "settings_auto_contrast_sub"),
        )
        self._auto_contrast_row.set_active(self.settings.auto_contrast)
        self._auto_contrast_row.connect("notify::active", self._on_auto_contrast_changed)
        colors_group.add(self._auto_contrast_row)

        # Page 3: Help (all options grouped together; About is clickable)
        self._help_page = Adw.PreferencesPage(
            title=tr(lang, "settings_help"),
            icon_name="help-about-symbolic",
        )
        self.add(self._help_page)

        help_group = Adw.PreferencesGroup()
        self._help_page.add(help_group)

        # 1. About (clickable)
        about_row = Adw.ActionRow(
            title=tr(lang, "help_about"),
            subtitle=f"{APP_NAME} · {tr(lang, 'about_version')}",
            icon_name="help-about-symbolic",
            activatable=True,
        )
        about_row.add_suffix(Gtk.Image.new_from_icon_name("go-next-symbolic"))
        about_row.connect("activated", self._on_open_about)
        help_group.add(about_row)

        # 2. Shortcuts (expandable)
        shortcuts_expander = Adw.ExpanderRow(
            title=tr(lang, "help_shortcuts"),
            subtitle=tr(lang, "settings_shortcuts"),
            icon_name="preferences-desktop-keyboard-shortcuts-symbolic",
        )
        for key, accel in [
            ("shortcut_refresh", "Ctrl+R"),
            ("shortcut_mode", "Ctrl+G"),
            ("shortcut_help", "Ctrl+H"),
            ("shortcut_keypad", "Ctrl+T"),
            ("shortcut_zoom", "Ctrl + Scroll / Ctrl+0"),
            ("shortcut_settings", "Ctrl+, / Ctrl+S"),
        ]:
            row = Adw.ActionRow(title=tr(lang, key))
            lbl = Gtk.Label(label=accel)
            lbl.add_css_class("dim-label")
            row.add_suffix(lbl)
            shortcuts_expander.add_row(row)
        help_group.add(shortcuts_expander)

        # 3. Send feedback (expandable, no separate group title)
        feedback_expander = Adw.ExpanderRow(
            title=tr(lang, "help_feedback"),
            subtitle=tr(lang, "help_feedback_sub"),
            icon_name="mail-send-symbolic",
        )
        fb_box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        fb_box.set_margin_top(10)
        fb_box.set_margin_bottom(10)
        fb_box.set_margin_start(12)
        fb_box.set_margin_end(12)

        self._fb_email = Gtk.Entry()
        self._fb_email.set_placeholder_text(tr(lang, "error_reply_email_placeholder"))
        self._fb_email.set_input_purpose(Gtk.InputPurpose.EMAIL)
        fb_box.append(self._fb_email)

        fb_scroll = Gtk.ScrolledWindow()
        fb_scroll.set_min_content_height(90)
        fb_scroll.add_css_class("card")
        self._fb_text = Gtk.TextView()
        self._fb_text.set_wrap_mode(Gtk.WrapMode.WORD_CHAR)
        self._fb_text.set_top_margin(8)
        self._fb_text.set_bottom_margin(8)
        self._fb_text.set_left_margin(8)
        self._fb_text.set_right_margin(8)
        fb_scroll.set_child(self._fb_text)
        fb_box.append(fb_scroll)

        fb_footer = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=8)
        self._fb_status = Gtk.Label(xalign=0.0)
        self._fb_status.add_css_class("dim-label")
        self._fb_status.set_hexpand(True)
        fb_footer.append(self._fb_status)

        fb_gh_btn = Gtk.Button(label=tr(lang, "error_open_github_issue"))
        fb_gh_btn.connect("clicked", self._on_feedback_github_issue)
        fb_footer.append(fb_gh_btn)

        self._fb_send_btn = Gtk.Button(label=tr(lang, "feedback_send"))
        self._fb_send_btn.add_css_class("suggested-action")
        self._fb_send_btn.connect("clicked", self._on_send_feedback)
        fb_footer.append(self._fb_send_btn)
        fb_box.append(fb_footer)

        fb_row = Gtk.ListBoxRow(activatable=False, selectable=False)
        fb_row.set_child(fb_box)
        feedback_expander.add_row(fb_row)
        help_group.add(feedback_expander)

        # 4. Check for updates (no separate group title)
        self._updates_row = Adw.ActionRow(
            title=tr(lang, "check_updates"),
            icon_name="software-update-available-symbolic",
        )
        self._check_updates_btn = Gtk.Button(label=tr(lang, "check_updates"))
        self._check_updates_btn.set_valign(Gtk.Align.CENTER)
        self._check_updates_btn.connect("clicked", self._on_check_updates)
        self._updates_row.add_suffix(self._check_updates_btn)
        help_group.add(self._updates_row)

        # Update invite & summary rows shown directly below Check Updates when an update exists
        self._update_invite_row = Adw.ActionRow(
            title=tr(lang, "update_invite_title"),
            icon_name="software-update-urgent-symbolic",
        )
        self._update_invite_btn = Gtk.Button(label=tr(lang, "update_now"))
        self._update_invite_btn.add_css_class("suggested-action")
        self._update_invite_btn.set_valign(Gtk.Align.CENTER)
        self._update_invite_btn.connect("clicked", self._on_invite_update_clicked)
        self._update_invite_row.add_suffix(self._update_invite_btn)
        help_group.add(self._update_invite_row)

        self._update_changes_row = Adw.ActionRow(
            title=tr(lang, "update_summary_fallback"),
            icon_name="document-properties-symbolic",
        )
        self._update_changes_btn = Gtk.Button(label=tr(lang, "update_view_changes"))
        self._update_changes_btn.set_valign(Gtk.Align.CENTER)
        self._update_changes_btn.connect("clicked", self._on_view_update_changes_clicked)
        self._update_changes_row.add_suffix(self._update_changes_btn)
        help_group.add(self._update_changes_row)

        self._sync_update_banner()

        # 5. License
        license_row = Adw.ActionRow(
            title=tr(lang, "help_license"),
            subtitle=tr(lang, "help_license_sub"),
            icon_name="text-x-generic-symbolic",
            activatable=True,
        )
        license_row.add_suffix(Gtk.Image.new_from_icon_name("go-next-symbolic"))
        license_row.connect("activated", self._on_open_license)
        help_group.add(license_row)

        # 6. Changelog
        changelog_row = Adw.ActionRow(
            title=tr(lang, "help_changelog"),
            subtitle=tr(lang, "help_changelog_sub"),
            icon_name="view-list-symbolic",
            activatable=True,
        )
        changelog_row.add_suffix(Gtk.Image.new_from_icon_name("go-next-symbolic"))
        changelog_row.connect("activated", self._on_open_changelog)
        help_group.add(changelog_row)

    def _menu(self, title, prefix, values, current, choose, subtitle="") -> Adw.ComboRow:
        lang = self.settings.language
        row = Adw.ComboRow(title=tr(lang, title), subtitle=subtitle)
        row.set_model(Gtk.StringList.new([tr(lang, f"{prefix}_{value}") for value in values]))
        row.set_selected(values.index(current))

        def selected(row, _pspec):
            choose(values[row.get_selected()])
            self._emit()
        row.connect("notify::selected", selected)
        return row

    def _count(self, title, subtitle, field, upper) -> Adw.SpinRow:
        lang = self.settings.language
        adjustment = Gtk.Adjustment(value=getattr(self.settings, field), lower=0, upper=upper, step_increment=1,
                                    page_increment=1)
        row = Adw.SpinRow(title=tr(lang, title), subtitle=tr(lang, subtitle), adjustment=adjustment)

        def changed(row, _pspec):
            setattr(self.settings, field, int(row.get_value()))
            self._emit()
        row.connect("notify::value", changed)
        return row

    def _global_preference(self, key) -> Adw.ComboRow:
        saved = self.settings.card_prefs
        return self._menu(f"card_{key}", f"card_{key}", PREFERENCES[key], preference(saved, key)[0],
                          lambda value: set_preference(saved, "", key, value),
                          tr(self.settings.language, "card_prefs_sub"))

    def _reset_row(self, fields, keys, fill) -> Adw.ActionRow:
        lang = self.settings.language
        row = Adw.ActionRow()
        button = Gtk.Button(label=tr(lang, "prefs_reset"), valign=Gtk.Align.CENTER)

        def reset(_button):
            for field in fields:
                setattr(self.settings, field, getattr(AppSettings, field))
            for key in keys:
                set_preference(self.settings.card_prefs, "", key, "")
            fill()
            self._emit()
        button.connect("clicked", reset)
        row.add_suffix(button)
        return row

    @staticmethod
    def _fill(section, rows) -> None:
        for row in section.rows:
            section.remove(row)
        section.rows = rows
        for row in rows:
            section.add_row(row)

    def _fill_quotes(self) -> None:
        s = self.settings

        def share(value):
            s.wise_share, s.wise_consent = value, None
        self._fill(self._quotes_section, [
            self._menu("card_update", "card_update", PREFERENCES["update"], s.rate_update,
                       lambda value: setattr(s, "rate_update", value)),
            self._count("quote_days", "business_days_sub", "quote_days", 30),
            self._global_preference("fallback"),
            self._menu("wise_share", "wise_share", ("tax", "ask", "never"), s.wise_share, share,
                       tr(s.language, "wise_share_sub")),
            self._reset_row(("rate_update", "quote_days", "wise_share"), ("fallback",), self._fill_quotes)])

    def _fill_tariffs(self) -> None:
        lang = self.settings.language
        self._catalog_row = Adw.ActionRow(title=tr(lang, "catalog_title"))
        restore_btn = Gtk.Button(label=tr(lang, "catalog_restore"), valign=Gtk.Align.CENTER)
        restore_btn.connect("clicked", self._on_restore_catalog)
        self._catalog_row.add_suffix(restore_btn)
        self._sync_catalog_row()
        self._fill(self._tariffs_section, [
            self._global_preference("update"),
            self._count("tariff_days", "business_days_sub", "tariff_tolerance_days", 30),
            self._count("catalog_backups", "catalog_backups_sub", "catalog_backups", 10),
            self._catalog_row,
            self._reset_row(("tariff_tolerance_days", "catalog_backups"), ("update",), self._fill_tariffs)])

    def _emit(self) -> None:
        self.settings.save()
        self._on_changed()

    def _on_decimals_changed(self, row: Adw.SpinRow, _pspec) -> None:
        self.settings.decimals = int(row.get_value())
        self._emit()

    def _on_mode_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.mode = "simple" if row.get_selected() == 0 else "advanced"
        self._emit()

    def _on_lang_changed(self, row: Adw.ComboRow, _pspec) -> None:
        idx = row.get_selected()
        if 0 <= idx < len(LANGUAGES):
            self.settings.language = LANGUAGES[idx][0]
            self._emit()
            # Rebuild dialog labels cleanly
            self.remove(self._general_page)
            self.remove(self._app_page)
            self.remove(self._help_page)
            self._build_ui()

    def _on_theme_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.theme = ["system", "light", "dark"][row.get_selected()]
        self._emit()

    def _set_accent(self, hex_color: str) -> None:
        self._syncing = True
        self.settings.accent_color = hex_color
        self._accent_picker.set_rgba(_hex_to_rgba(hex_color))
        self._syncing = False
        self._emit()

    def _on_accent_picker(self, btn: Gtk.ColorDialogButton, _pspec) -> None:
        if self._syncing:
            return
        self.settings.accent_color = _rgba_to_hex(btn.get_rgba())
        self._emit()

    def _on_font_mode_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.font_color_mode = "auto" if row.get_selected() == 0 else "custom"
        self._font_color_row.set_sensitive(self.settings.font_color_mode == "custom")
        self._emit()

    def _on_font_picker(self, btn: Gtk.ColorDialogButton, _pspec) -> None:
        self.settings.font_color = sanitize_hex_color(_rgba_to_hex(btn.get_rgba()), "#242424")
        self._emit()

    def _on_bg_mode_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.bg_color_mode = "auto" if row.get_selected() == 0 else "custom"
        self._bg_color_row.set_sensitive(self.settings.bg_color_mode == "custom")
        self._emit()

    def _on_bg_picker(self, btn: Gtk.ColorDialogButton, _pspec) -> None:
        self.settings.bg_color = sanitize_hex_color(_rgba_to_hex(btn.get_rgba()), "#fafafa")
        self._emit()

    def _on_auto_contrast_changed(self, row: Adw.SwitchRow, _pspec) -> None:
        self.settings.auto_contrast = row.get_active()
        self._emit()

    def _on_display_mode_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.currency_display_mode = ["code", "code_name", "name"][row.get_selected()]
        self._emit()

    def _on_zoom_changed(self, row: Adw.SpinRow, _pspec) -> None:
        self.settings.zoom_percent = int(row.get_value())
        self._emit()

    def _on_auto_check_changed(self, row: Adw.SwitchRow, _pspec) -> None:
        enabled = row.get_active()
        self.settings.auto_check_updates = enabled
        self._auto_update_row.set_sensitive(enabled)
        self._emit()

    def _on_auto_update_changed(self, row: Adw.SwitchRow, _pspec) -> None:
        self.settings.auto_update = row.get_active()
        self._emit()

    def _on_persist_logs_changed(self, row: Adw.SwitchRow, _pspec) -> None:
        self.settings.persist_logs = row.get_active()
        self._delete_logs_7d_row.set_sensitive(self.settings.persist_logs)
        set_persist_logs(self.settings.persist_logs, self.settings.delete_logs_after_7_days)
        self._emit()

    def _on_delete_logs_7d_changed(self, row: Adw.SwitchRow, _pspec) -> None:
        self.settings.delete_logs_after_7_days = row.get_active()
        set_persist_logs(self.settings.persist_logs, self.settings.delete_logs_after_7_days)
        self._emit()

    def _on_desktop_shortcut_btn_changed(self, row: Adw.SwitchRow, _pspec) -> None:
        self.settings.show_desktop_shortcut_btn = row.get_active()
        self._emit()

    def _on_auto_fallback_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.auto_fallback_source = row.get_selected() == 1
        self._emit()

    def _on_chart_fallback_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.chart_fallback_mode = "auto" if row.get_selected() == 1 else "manual"
        self._emit()

    def _on_chart_sync_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.chart_source_sync = "auto" if row.get_selected() == 0 else "manual"
        if self.settings.chart_source_sync == "auto":
            self.settings.chart_source = ""
        self._emit()

    def _on_calc_behavior_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.desktop_calc_behavior = "auto" if row.get_selected() == 1 else "manual"
        self._emit()

    def _on_date_format_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.date_format = ["auto", "eu", "us"][row.get_selected()]
        self._emit()

    def _on_time_format_changed(self, row: Adw.ComboRow, _pspec) -> None:
        self.settings.time_format = ["auto", "24h", "12h"][row.get_selected()]
        self._emit()

    def _on_feedback_github_issue(self, _btn: Gtk.Button) -> None:
        buf = self._fb_text.get_buffer()
        start, end = buf.get_bounds()
        msg = buf.get_text(start, end, False).strip()
        url = build_github_issue_url(
            f"[Feedback] {APP_NAME} v{__version__}",
            msg or "Feedback submitted from CoinCalc Settings -> Help.",
            labels="feedback",
        )
        Gio.AppInfo.launch_default_for_uri(url, None)

    def _on_send_feedback(self, _btn: Gtk.Button) -> None:
        buf = self._fb_text.get_buffer()
        start, end = buf.get_bounds()
        msg = buf.get_text(start, end, False).strip()
        reply_email = self._fb_email.get_text().strip()
        lang = self.settings.language
        if not msg:
            self._fb_status.set_text(tr(lang, "feedback_empty"))
            return
        self._fb_send_btn.set_sensitive(False)
        self._fb_status.set_text(tr(lang, "feedback_sending"))
        body = format_feedback_report_body(msg, reply_email=reply_email)

        def _worker() -> None:
            ok, err = send_formspree_report("Feedback", f"{APP_NAME} Feedback", body, reply_email=reply_email)
            GLib.idle_add(self._on_feedback_finished, ok, msg, err)

        threading.Thread(target=_worker, daemon=True).start()

    def _on_feedback_finished(self, ok: bool, msg: str, _err: str) -> bool:
        lang = self.settings.language
        self._fb_send_btn.set_sensitive(True)
        if ok:
            self._fb_status.set_text(tr(lang, "feedback_opened"))
            self.add_toast(Adw.Toast.new(tr(lang, "feedback_opened")))
            return False
        self._fb_status.set_text(tr(lang, "error_dialog_title"))
        prompt = Adw.MessageDialog(
            transient_for=self,
            heading=tr(lang, "error_dialog_title"),
            body=tr(lang, "feedback_send_failed_body"),
        )
        prompt.add_response("cancel", tr(lang, "cancel_btn"))
        prompt.add_response("yes", tr(lang, "yes_btn"))
        prompt.set_response_appearance("yes", Adw.ResponseAppearance.SUGGESTED)

        def _on_resp(_d: Adw.MessageDialog, resp: str) -> None:
            if resp == "yes":
                url = build_github_issue_url(
                    f"[Feedback] {APP_NAME} v{__version__}",
                    msg,
                    labels="feedback",
                )
                Gio.AppInfo.launch_default_for_uri(url, None)

        prompt.connect("response", _on_resp)
        prompt.present()
        return False

    def _sync_catalog_row(self) -> None:
        self._catalog_row.set_subtitle(f"{tr(self.settings.language, 'catalog_in_use')}: {catalog().current.version or '—'}")

    def _on_restore_catalog(self, _btn: Gtk.Button) -> None:
        s = self.settings
        lang = s.language
        copies = catalog().backups()
        dialog = Adw.MessageDialog(
            transient_for=self,
            heading=tr(lang, "catalog_restore_title"),
            body=tr(lang, "catalog_restore_body" if copies else "catalog_no_copy"),
        )
        dialog.add_response("cancel", tr(lang, "cancel_btn") if copies else "OK")
        if not copies:
            dialog.present()
            return
        dialog.add_response("restore", tr(lang, "catalog_restore"))
        dialog.set_response_appearance("restore", Adw.ResponseAppearance.DESTRUCTIVE)
        dialog.set_response_enabled("restore", False)
        dialog.set_default_response("cancel")
        dialog.set_close_response("cancel")
        choices = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        chosen = []
        first = None
        for package in copies:
            origin = tr(lang, "catalog_from_app" if package.bundled else "catalog_from_download")
            date = format_datetime_str(package.date, lang, s.date_format, s.time_format)
            label = Gtk.Label(label=f"{origin} · {package.version}\n{date}", wrap=True, xalign=0)
            check = Gtk.CheckButton(child=label, group=first)
            first = first or check

            def _on_toggled(button: Gtk.CheckButton, digest: str = package.digest) -> None:
                if button.get_active():
                    chosen[:] = [digest]
                    dialog.set_response_enabled("restore", True)

            check.connect("toggled", _on_toggled)
            choices.append(check)
        dialog.set_extra_child(choices)

        def _worker() -> None:  # an update in progress may hold the catalog
            try:
                ok = catalog().restore(chosen[0])
            except OSError as exc:
                log_event("CATALOG_ERR", str(exc))
                ok = False
            GLib.idle_add(self._on_catalog_restored, ok)

        def _on_response(_d: Adw.MessageDialog, response: str) -> None:
            if response == "restore":
                threading.Thread(target=_worker, daemon=True).start()

        dialog.connect("response", _on_response)
        dialog.present()

    def _on_catalog_restored(self, ok: bool) -> bool:
        self._sync_catalog_row()
        self.add_toast(Adw.Toast.new(tr(self.settings.language, "catalog_restored" if ok else "catalog_restore_failed")))
        if ok:
            self._on_changed()
        return False

    def _on_check_updates(self, _btn: Gtk.Button) -> None:
        lang = self.settings.language
        self._check_updates_btn.set_sensitive(False)
        self._updates_row.set_subtitle(tr(lang, "checking_updates"))

        def _worker() -> None:
            res = check_for_updates()
            GLib.idle_add(self._on_updates_checked, res)

        threading.Thread(target=_worker, daemon=True).start()

    def _sync_update_banner(self) -> None:
        lang = self.settings.language
        res = self._pending_update
        has_upd = bool(res and res.status == "update_available")
        self._update_invite_row.set_visible(has_upd)
        self._update_changes_row.set_visible(has_upd)
        if has_upd and res is not None:
            latest = res.latest_version.lstrip("vV")
            sub = f"v{__version__} → v{latest}"
            if self._auto_update_error:
                sub = f"{sub} · {tr(lang, 'update_auto_failed_title')}"
            self._update_invite_row.set_subtitle(sub)
            diff_src = res.changelog_body or extract_version_diff_markdown(lang, __version__, res.latest_version)
            short_bullets = extract_short_update_bullets(diff_src, max_items=4)
            if short_bullets:
                self._update_changes_row.set_title(" • ".join(short_bullets))
            else:
                self._update_changes_row.set_title(res.summary or tr(lang, "update_summary_fallback"))

    def _on_invite_update_clicked(self, _btn: Gtk.Button) -> None:
        if self._pending_update and self._on_trigger_update:
            self._on_trigger_update(self._pending_update)
        elif self._pending_update and self._pending_update.release_url:
            Gio.AppInfo.launch_default_for_uri(self._pending_update.release_url, None)

    def _on_view_update_changes_clicked(self, _btn: Gtk.Button) -> None:
        lang = self.settings.language
        res = self._pending_update
        if not res:
            return
        body = extract_version_diff_markdown(lang, __version__, res.latest_version, remote_body=res.changelog_body)
        if not body:
            body = res.summary or tr(lang, "update_summary_fallback")
        if res.release_url:
            body = f"{body}\n\n[{tr(lang, 'update_open_release')}]({res.release_url})"
        show_markdown_modal(self, f"{tr(lang, 'update_changelog_title')} ({res.latest_version})", body)

    def _on_updates_checked(self, res: UpdateCheckResult) -> bool:
        lang = self.settings.language
        self._check_updates_btn.set_sensitive(True)
        if res.status == "not_configured":
            self._updates_row.set_subtitle(tr(lang, "updates_not_configured"))
        elif res.status == "up_to_date":
            self._pending_update = None
            msg = f"{tr(lang, 'updates_up_to_date')} (v{__version__})"
            self._updates_row.set_subtitle(msg)
            self.add_toast(Adw.Toast.new(msg))
        elif res.status == "update_available":
            self._pending_update = res
            self._updates_row.set_subtitle(f"{tr(lang, 'updates_available')} {res.latest_version}")
        else:
            self._updates_row.set_subtitle(f"{tr(lang, 'updates_error')} ({res.error_detail})")
        self._sync_update_banner()
        return False

    def _on_open_about(self, _row: Adw.ActionRow) -> None:
        lang = self.settings.language
        base_w, base_h = 450, 515
        win = Adw.Window(
            transient_for=self,
            modal=True,
            title=tr(lang, "help_about"),
            default_width=base_w,
            default_height=base_h,
        )
        tv = Adw.ToolbarView()
        tv.add_top_bar(Adw.HeaderBar())

        box = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=8)
        box.set_margin_top(20)
        box.set_margin_bottom(28)
        box.set_margin_start(24)
        box.set_margin_end(24)
        box.set_halign(Gtk.Align.CENTER)

        if ICON_PATH.exists():
            icon_img = Gtk.Image.new_from_file(str(ICON_PATH))
            icon_img.set_pixel_size(64)
            box.append(icon_img)

        name_lbl = Gtk.Label(label=APP_NAME)
        name_lbl.add_css_class("title-2")
        box.append(name_lbl)

        ver_lbl = Gtk.Label(label=tr(lang, "about_version"))
        ver_lbl.add_css_class("dim-label")
        box.append(ver_lbl)

        dev_lbl = Gtk.Label()
        dev_lbl.set_markup(
            f"{tr(lang, 'about_developer_prefix')} "
            f'<a href="https://github.com/TebaldiMaster">Tebaldi</a>'
        )
        dev_lbl.set_margin_top(6)
        dev_css = Gtk.CssProvider()
        dev_css.load_from_data(b"label link { color: inherit; text-decoration: none; }")
        dev_lbl.get_style_context().add_provider(dev_css, Gtk.STYLE_PROVIDER_PRIORITY_APPLICATION)
        box.append(dev_lbl)

        assist_lbl = Gtk.Label(label=tr(lang, "about_assistant"))
        assist_lbl.add_css_class("dim-label")
        assist_lbl.set_wrap(True)
        assist_lbl.set_justify(Gtk.Justification.CENTER)
        box.append(assist_lbl)

        links_list = Gtk.ListBox()
        links_list.add_css_class("boxed-list")
        links_list.add_css_class("coincalc-about-links")
        links_list.set_selection_mode(Gtk.SelectionMode.NONE)
        links_list.set_margin_top(14)
        links_list.set_margin_bottom(8)
        links_list.set_size_request(360, -1)
        about_css = Gtk.CssProvider()
        about_css.load_from_data(
            b"""
            .coincalc-about-links row:selected,
            .coincalc-about-links row:checked,
            .coincalc-about-links row.expander:checked,
            .coincalc-about-links row.expander:checked > box.header {
                background-color: transparent;
                color: inherit;
            }
            .coincalc-about-links row:hover,
            .coincalc-about-links row.expander:hover > box.header {
                background-color: alpha(@window_fg_color, 0.06);
                color: inherit;
            }
            """
        )
        Gtk.StyleContext.add_provider_for_display(
            Gdk.Display.get_default(),
            about_css,
            Gtk.STYLE_PROVIDER_PRIORITY_APPLICATION,
        )

        # 1. Website link (above GitHub)
        site_row = Adw.ActionRow(title=f"{tr(lang, 'link_website')}:", activatable=True)
        site_lbl = Gtk.Label(label="tebaldimaster.github.io/CoinCalc")
        site_lbl.add_css_class("accent")
        site_row.add_suffix(site_lbl)
        site_row.add_suffix(Gtk.Image.new_from_icon_name("adw-external-link-symbolic"))
        site_row.connect(
            "activated",
            lambda _r: Gio.AppInfo.launch_default_for_uri("https://tebaldimaster.github.io/CoinCalc/", None),
        )
        links_list.append(site_row)

        # 2. GitHub link
        gh_row = Adw.ActionRow(title=f"{tr(lang, 'link_github')}:", activatable=True)
        gh_lbl = Gtk.Label(label="TebaldiMaster/CoinCalc")
        gh_lbl.add_css_class("accent")
        gh_row.add_suffix(gh_lbl)
        gh_row.add_suffix(Gtk.Image.new_from_icon_name("adw-external-link-symbolic"))
        gh_row.connect(
            "activated",
            lambda _r: Gio.AppInfo.launch_default_for_uri("https://github.com/TebaldiMaster/CoinCalc", None),
        )
        links_list.append(gh_row)

        # 3. Flathub
        flat_row = Adw.ActionRow(title=f"{tr(lang, 'link_flathub')}:")
        flat_lbl = Gtk.Label(label=tr(lang, "coming_soon"))
        flat_lbl.add_css_class("dim-label")
        flat_row.add_suffix(flat_lbl)
        links_list.append(flat_row)

        # 4. Collapsible "Other platforms" excluding the current OS
        sys_name = platform.system().lower()
        current_os = "windows" if "windows" in sys_name else ("macos" if "darwin" in sys_name else "linux")
        other_platforms = [
            (pid, pname)
            for pid, pname in (
                ("linux", "Linux"),
                ("android", "Android"),
                ("ios", "iOS"),
                ("macos", "macOS"),
                ("windows", "Windows"),
            )
            if pid != current_os
        ]
        other_expander = Adw.ExpanderRow(title=f"{tr(lang, 'other_platforms')}:")
        for _pid, pname in other_platforms:
            prow = Adw.ActionRow(title=pname, activatable=True)
            plbl = Gtk.Label(label=tr(lang, "link_website"))
            plbl.add_css_class("accent")
            prow.add_suffix(plbl)
            prow.add_suffix(Gtk.Image.new_from_icon_name("adw-external-link-symbolic"))
            prow.connect(
                "activated",
                lambda _r: Gio.AppInfo.launch_default_for_uri("https://tebaldimaster.github.io/CoinCalc/#downloads", None),
            )
            other_expander.add_row(prow)

        def _on_other_toggled(exp: Adw.ExpanderRow, _pspec) -> None:
            expanded = exp.get_expanded()
            target_h = base_h + (len(other_platforms) * 52 + 12 if expanded else 0)
            win.set_default_size(base_w, target_h)

        other_expander.connect("notify::expanded", _on_other_toggled)
        links_list.append(other_expander)
        box.append(links_list)

        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        scroll.set_child(box)
        tv.set_content(scroll)
        win.set_content(tv)
        win.present()

    def _show_text_window(self, title: str, text: str) -> None:
        win = Adw.Window(
            transient_for=self,
            modal=True,
            title=title,
            default_width=560,
            default_height=460,
        )
        tv = Adw.ToolbarView()
        hb = Adw.HeaderBar()
        tv.add_top_bar(hb)

        scroll = Gtk.ScrolledWindow()
        scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
        view = Gtk.TextView(editable=False, cursor_visible=False, wrap_mode=Gtk.WrapMode.WORD_CHAR)
        view.set_top_margin(16)
        view.set_bottom_margin(16)
        view.set_left_margin(18)
        view.set_right_margin(18)
        tv_css = Gtk.CssProvider()
        tv_css.load_from_data(b"textview, textview text { background: transparent; }")
        view.get_style_context().add_provider(tv_css, Gtk.STYLE_PROVIDER_PRIORITY_APPLICATION)
        buf = view.get_buffer()
        buf.set_text(text)
        scroll.set_child(view)
        tv.set_content(scroll)
        win.set_content(tv)
        win.present()

    def _show_markdown_window(self, title: str, md_text: str) -> None:
        show_markdown_modal(self, title, md_text)

    def _on_open_license(self, _row: Adw.ActionRow) -> None:
        lang = self.settings.language
        try:
            text = LICENSE_PATH.read_text(encoding="utf-8")
        except Exception:
            text = "LICENSE file not found."
        self._show_text_window(tr(lang, "help_license"), text)

    def _on_open_changelog(self, _row: Adw.ActionRow) -> None:
        lang = self.settings.language
        path = CHANGELOG_FILES.get(lang, CHANGELOG_FILES["en"])
        if not path.exists():
            path = CHANGELOG_FILES["en"]
        try:
            text = path.read_text(encoding="utf-8")
        except Exception:
            text = "CHANGELOG file not found."
        self._show_markdown_window(tr(lang, "help_changelog"), text)
