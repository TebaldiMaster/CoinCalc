"""Expandable calculator keypad widget."""

from typing import Callable

import gi

gi.require_version("Gtk", "4.0")
from gi.repository import Gtk


class CalculatorKeypad(Gtk.Revealer):
    """Collapsible on-screen calculator keypad for math expressions."""

    def __init__(self, on_key: Callable[[str], None]) -> None:
        super().__init__(
            transition_type=Gtk.RevealerTransitionType.SLIDE_DOWN,
            transition_duration=220,
            reveal_child=False,
        )
        self._on_key = on_key

        outer = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
        outer.add_css_class("card")
        outer.set_margin_top(6)
        outer.set_margin_bottom(4)
        outer.set_margin_start(2)
        outer.set_margin_end(2)
        outer.set_hexpand(True)

        grid = Gtk.Grid(row_spacing=6, column_spacing=6, column_homogeneous=True)
        grid.set_margin_top(10)
        grid.set_margin_bottom(10)
        grid.set_margin_start(10)
        grid.set_margin_end(10)

        rows = [
            [("C", "C", "destructive-action"), ("(", "(", None), (")", ")", None), ("⌫", "BACKSPACE", None), ("÷", "/", None)],
            [("7", "7", None), ("8", "8", None), ("9", "9", None), ("×", "*", None), ("%", "%", None)],
            [("4", "4", None), ("5", "5", None), ("6", "6", None), ("−", "-", None), ("00", "00", None)],
            [("1", "1", None), ("2", "2", None), ("3", "3", None), ("+", "+", None), ("=", "=", "suggested-action")],
            [("0", "0", None), (".", ".", None)],
        ]

        for r_idx, row in enumerate(rows):
            for c_idx, (label, token, css) in enumerate(row):
                btn = Gtk.Button(label=label)
                btn.add_css_class("coincalc-keypad-btn")
                if css:
                    btn.add_css_class(css)
                btn.set_can_focus(False)
                btn.connect("clicked", lambda _b, t=token: self._on_key(t))
                width = 2 if (r_idx == 4 and c_idx == 0) else 1
                col = c_idx if r_idx != 4 else (0 if c_idx == 0 else 2)
                if r_idx == 4 and c_idx == 1:
                    width = 3
                grid.attach(btn, col, r_idx, width, 1)

        outer.append(grid)
        self.set_child(outer)
