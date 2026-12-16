"""Adwaita Application entry and keyboard shortcut bindings."""

import gi

gi.require_version("Gtk", "4.0")
gi.require_version("Adw", "1")
from gi.repository import Adw, Gio

from . import APP_ID
from .logger import init_session_log
from .settings import AppSettings
from .ui.window import CoinCalcWindow


class CoinCalcApp(Adw.Application):
    def __init__(self) -> None:
        super().__init__(application_id=APP_ID, flags=Gio.ApplicationFlags.FLAGS_NONE)
        self._win: CoinCalcWindow | None = None

    def do_startup(self) -> None:
        Adw.Application.do_startup(self)
        init_session_log(persist=AppSettings.load().persist_logs)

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
