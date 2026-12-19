"""Adwaita Application entry and keyboard shortcut bindings."""

import os
import gi

gi.require_version("Gtk", "4.0")
gi.require_version("Adw", "1")
from gi.repository import Adw, Gdk, Gio

from . import APP_ID
from .logger import init_session_log
from .paths import ROOT_DIR
from .settings import AppSettings
from .ui.window import CoinCalcWindow

ASSETS_ICONS_DIR = ROOT_DIR / "assets" / "icons"


class CoinCalcApp(Adw.Application):
    def __init__(self) -> None:
        super().__init__(application_id=APP_ID + ".Review" if os.getenv("COINCALC_REVIEW") else APP_ID, flags=Gio.ApplicationFlags.FLAGS_NONE)
        self._win: CoinCalcWindow | None = None

    def do_startup(self) -> None:
        Adw.Application.do_startup(self)
        s = AppSettings.load()
        init_session_log(persist=s.persist_logs, delete_after_7_days=s.delete_logs_after_7_days)
        display = Gdk.Display.get_default()
        if display and ASSETS_ICONS_DIR.exists():
            Gtk_theme = __import__("gi.repository", fromlist=["Gtk"]).Gtk.IconTheme.get_for_display(display)
            Gtk_theme.add_search_path(str(ASSETS_ICONS_DIR))

        actions = [
            ("refresh", lambda _a, _p: self._win and self._win.refresh_rates(), ["<Control>r"]),
            ("toggle_mode", lambda _a, _p: self._win and self._win.toggle_mode(), ["<Control>g"]),
            ("toggle_help", lambda _a, _p: self._win and self._win.toggle_help(), ["<Control>h"]),
            ("toggle_keypad", lambda _a, _p: self._win and self._win.toggle_keypad(), ["<Control>t"]),
            ("zoom_reset", lambda _a, _p: self._win and self._win.reset_zoom(), ["<Control>0"]),
            ("open_settings", lambda _a, _p: self._win and self._win.open_settings(), ["<Control>comma", "<Control>s"]),
        ]
        for name, cb, accels in actions:
            act = Gio.SimpleAction.new(name, None)
            act.connect("activate", cb)
            self.add_action(act)
            self.set_accels_for_action(f"app.{name}", accels)

    def do_activate(self) -> None:
        if self._win is None:
            self._win = CoinCalcWindow(self)
        self._win.present()


def main() -> int:
    app = CoinCalcApp()
    return app.run(None)
