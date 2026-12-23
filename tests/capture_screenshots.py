"""Headless GTK 4 screenshot capture and UI regression verification under Xvfb."""

import os
import sys
import time
import traceback
import urllib.request

import gi

gi.require_version("Gtk", "4.0")
gi.require_version("Adw", "1")
from gi.repository import Adw, Gdk, GLib, Graphene, Gsk, Gtk

from pathlib import Path
import tempfile

import coincalc.settings as _cc_settings
_TMP_DIR = Path(tempfile.mkdtemp(prefix="coincalc_test_"))
_cc_settings.DATA_DIR = _TMP_DIR
_cc_settings.SETTINGS_FILE = _TMP_DIR / "settings.json"
_cc_settings.CACHE_FILE = _TMP_DIR / "rates_cache.json"
_cc_settings.SETTINGS_FILE.write_text('{"desktop_shortcut_prompted": true}', encoding="utf-8")

from coincalc.providers import HistoryPoint
from coincalc.ui.window import CoinCalcWindow


def _offline(*_args, **_kwargs):
    raise OSError("no network in this test")


# The window only shows the values set below, never an answer from the network.
urllib.request.urlopen = _offline


def _pump(ms: int = 250) -> None:
    ctx = GLib.MainContext.default()
    end = time.monotonic() + (ms / 1000.0)
    while time.monotonic() < end:
        while ctx.pending():
            ctx.iteration(False)
        time.sleep(0.01)


def _snapshot_widget(widget: Gtk.Widget, out_path: str) -> bool:
    paintable = Gtk.WidgetPaintable.new(widget)
    # A slow computer can take a while to draw the first frame.
    for _attempt in range(40):
        w = max(1, widget.get_width())
        h = max(1, widget.get_height())
        snap = Gtk.Snapshot.new()
        paintable.snapshot(snap, float(w), float(h))
        node = snap.to_node()
        if node is not None:
            break
        _pump(250)
    if node is None:
        return False
    native = widget.get_native()
    renderer = native.get_renderer() if native else None
    if renderer is None:
        renderer = Gsk.CairoRenderer.new()
        renderer.realize(None)
    rect = Graphene.Rect().init(0, 0, float(w), float(h))
    texture = renderer.render_texture(node, rect)
    texture.save_to_png(out_path)
    return True


class ScreenshotApp(Adw.Application):
    def __init__(self, out_dir: str) -> None:
        super().__init__(application_id="com.tebaldi.CoinCalc.TestCapture")
        self.out_dir = out_dir
        self.results: list[str] = []

    def do_activate(self) -> None:
        # GTK only prints an exception raised here, and the window would stay open forever.
        try:
            self._capture()
        except Exception:
            traceback.print_exc()
            self.results.clear()
        finally:
            self.quit()

    def _capture(self) -> None:
        os.makedirs(self.out_dir, exist_ok=True)
        win = CoinCalcWindow(self)
        win.spinner.stop()
        win.spinner.set_visible(False)
        win._rates = {"USD": 1.0, "BRL": 5.77, "EUR": 0.92, "BTC": 0.00001}
        win._base_currency = "USD"
        win._updated_at = "14/12/2026 22:55:00"
        win._is_offline = False

        # 1. Simple Fiat with Wise Tax description (value + %)
        win.settings.mode = "simple"
        win.settings.keypad_visible = False
        win.settings.currencies = ["USD", "BRL"]
        win.settings.source_view = "fiat"
        win.settings.source = "wise"
        win.settings.wise_with_tax = True
        win._wise_fees = {
            "BRL": {
                "fee": 7.70,
                "fee_pct": 7.70,
                "send": 100.0,
                "effective_rate": 5.3264,
            }
        }
        win.mode_groups[1][1].set_active(True)
        assert win.pay_mode and win.mode_groups[0][1].get_active()
        assert not win.tax_check.get_visible()
        win.mode_groups[0][0].set_active(True)
        assert not win.pay_mode and win.mode_groups[1][0].get_active()
        assert win.tax_check.get_visible()
        win.tax_check.set_active(True)
        win._rebuild_columns(animate=False)
        win._sync_mode_ui()
        win._recalculate_all()
        win.present()
        _pump(400)
        p1 = os.path.join(self.out_dir, "01_simple_fiat.png")
        if _snapshot_widget(win, p1):
            self.results.append(p1)

        # 2. Simple Crypto with scales (USD -> BTC)
        win.settings.currencies = ["USD", "BTC"]
        win.settings.source_view = "crypto"
        win._rebuild_columns(animate=False)
        win._update_window_geometry()
        win._recalculate_all()
        _pump(350)
        p2 = os.path.join(self.out_dir, "02_simple_crypto.png")
        if _snapshot_widget(win, p2):
            self.results.append(p2)

        # 3. Keypad expanded (focus entry icon / Ctrl+T / Bottom Collapse ↑)
        win._set_keypad_visible(True)
        _pump(400)
        p3 = os.path.join(self.out_dir, "03_keypad_open.png")
        if _snapshot_widget(win, p3):
            self.results.append(p3)
        win._collapse_keypad()
        _pump(300)

        # 4. Charts Mode with 24h chart data + 30y/decade support checks
        win.mode_btn.set_active(True)
        _pump(300)
        pts = [
            HistoryPoint(1734134400 + i * 3600, f"{i:02d}:00", 98000.0 + (i % 5) * 350.0)
            for i in range(24)
        ]
        win.chart.set_data("BTC", "USD", pts, "yahoo_crypto", support_source_id="coingecko")
        assert win.chart._period_buttons["decade"].get_sensitive() is False, "CoinGecko decade must stay dimmed"
        assert win.chart._period_buttons["day"].get_sensitive() is True, "CoinGecko day must be enabled"
        assert win.chart._period_buttons["15d"].get_sensitive() is True, "CoinGecko 15d must be enabled"
        win.chart.update_source_support("yahoo")
        assert win.chart._period_buttons["30y"].get_sensitive() is False, "Yahoo 30y must stay dimmed"
        win.chart.update_source_support("bcb")
        assert win.chart._period_buttons["30y"].get_sensitive() is True, "BCB 30y must be enabled"
        win.chart.update_source_support("coingecko")
        _pump(400)
        p4 = os.path.join(self.out_dir, "04_advanced_chart.png")
        if _snapshot_widget(win, p4):
            self.results.append(p4)

        # 5. Switching Crypto -> Fiat when USD is already selected picks another free currency
        win._columns[1].fiat_btn.set_active(True)
        _pump(400)
        assert win.settings.currencies[0] == "USD" != win.settings.currencies[1], "USD must not repeat"
        assert win.settings.mode == "advanced", "The chart must stay open with a different pair"
        # Back to USD -> BTC in Simple mode
        win.settings.mode = "simple"
        win._sync_mode_ui()
        win.settings.currencies = ["USD", "BTC"]
        win._rebuild_columns(animate=False)
        win._update_window_geometry()
        _pump(300)
        p5 = os.path.join(self.out_dir, "05_collapsed_simple.png")
        if _snapshot_widget(win, p5):
            self.results.append(p5)

        win.close()


def main() -> int:
    out_dir = sys.argv[1] if len(sys.argv) > 1 else "/tmp/coincalc_screenshots"
    app = ScreenshotApp(out_dir)
    app.run(None)
    for path in app.results:
        print(f"CAPTURED: {path}")
    return 0 if len(app.results) == 5 else 1


if __name__ == "__main__":
    raise SystemExit(main())
