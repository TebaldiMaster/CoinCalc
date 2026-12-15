"""Cairo historical exchange rate chart with hover tooltip and period dropdown."""

import math
from typing import Callable

import cairo
import gi

gi.require_version("Gtk", "4.0")
from gi.repository import Gtk

from ..i18n import tr
from ..providers import PROVIDER_MAP, HistoryPoint
from .theme import parse_hex_rgb

PERIOD_KEYS = ["hour", "day", "week", "month", "year", "decade"]


class HistoryChartWidget(Gtk.Revealer):
    """Expandable historical chart card for Advanced mode (2 currencies only)."""

    def __init__(
        self,
        lang: str,
        period: str,
        accent_color: str,
        decimals: int,
        on_period_changed: Callable[[str], None],
    ) -> None:
        super().__init__(
            transition_type=Gtk.RevealerTransitionType.SLIDE_DOWN,
            transition_duration=240,
            reveal_child=False,
        )
        self.lang = lang
        self.period = period
        self.accent_color = accent_color
        self.decimals = decimals
        self._on_period_changed = on_period_changed
        self._points: list[HistoryPoint] = []
        self._hover_idx: int | None = None
        self._source_id = "yahoo"
        self._status_msg: str | None = None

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

        # Period dropdown (MenuButton + Popover so unsupported periods can be disabled)
        self.period_btn = Gtk.MenuButton()
        self.period_btn_label = Gtk.Label()
        p_inner = Gtk.Box(orientation=Gtk.Orientation.HORIZONTAL, spacing=6)
        p_inner.append(self.period_btn_label)
        p_inner.append(Gtk.Image.new_from_icon_name("pan-down-symbolic"))
        self.period_btn.set_child(p_inner)
        self._build_period_popover()
        header.append(self.period_btn)
        card.append(header)

        # Stack: either DrawingArea or Status message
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

        self.status_label = Gtk.Label()
        self.status_label.add_css_class("dim-label")
        self.status_label.set_wrap(True)
        self.status_label.set_margin_top(40)
        self.status_label.set_margin_bottom(40)

        self.stack.add_named(self.drawing_area, "chart")
        self.stack.add_named(self.status_label, "status")
        card.append(self.stack)

        self.set_child(card)
        self.update_translations(lang)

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
        pop.connect("show", lambda _p: self.update_source_support(self._source_id))
        self.period_btn.set_popover(pop)

    def _select_period(self, pkey: str) -> None:
        self.period = pkey
        self.period_btn.get_popover().popdown()
        self.period_btn_label.set_text(tr(self.lang, f"period_{pkey}"))
        self._on_period_changed(pkey)

    def update_source_support(self, source_id: str) -> None:
        self._source_id = source_id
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

    def update_translations(self, lang: str) -> None:
        self.lang = lang
        for pkey, btn in self._period_buttons.items():
            btn.set_label(tr(lang, f"period_{pkey}"))
        self.period_btn_label.set_text(tr(lang, f"period_{self.period}"))
        self.update_source_support(self._source_id)
        self._refresh_stats()
        if self._status_msg:
            self.status_label.set_text(self._status_msg)

    def set_style(self, accent_color: str, decimals: int) -> None:
        self.accent_color = accent_color
        self.decimals = decimals
        self._refresh_stats()
        self.drawing_area.queue_draw()

    def set_disabled_multi(self) -> None:
        self._points = []
        self._status_msg = tr(self.lang, "chart_disabled_multi")
        self.title_lbl.set_text(tr(self.lang, "chart_title"))
        self.stats_box.set_visible(False)
        self.period_btn.set_sensitive(False)
        self.status_label.set_text(self._status_msg)
        self.stack.set_visible_child_name("status")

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

        if self.period not in supported:
            self._status_msg = tr(self.lang, "chart_no_support")
            self.stats_box.set_visible(False)
            self.status_label.set_text(self._status_msg)
            self.stack.set_visible_child_name("status")
            return

        if len(clean_points) < 2:
            self._status_msg = tr(self.lang, "chart_unavailable")
            self.stats_box.set_visible(False)
            self.status_label.set_text(self._status_msg)
            self.stack.set_visible_child_name("status")
            return

        self._status_msg = None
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

        # Horizontal grid lines & Y labels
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

        # Compute coordinates
        coords: list[tuple[float, float]] = []
        n = len(self._points)
        for i, p in enumerate(self._points):
            px = pad_l + (i / (n - 1)) * plot_w
            py = pad_t + plot_h - ((p.value - vmin) / span) * plot_h
            coords.append((px, py))

        # Gradient fill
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

        # Line stroke
        cr.set_source_rgb(r, g, b)
        cr.set_line_width(2.4)
        cr.set_line_join(cairo.LINE_JOIN_ROUND)
        cr.move_to(*coords[0])
        for px, py in coords[1:]:
            cr.line_to(px, py)
        cr.stroke()

        # X-axis labels (start, mid, end)
        cr.set_source_rgba(0.55, 0.55, 0.55, 0.9)
        for idx, align in [(0, 0.0), (n // 2, 0.5), (n - 1, 1.0)]:
            txt = self._points[idx].label
            ext = cr.text_extents(txt)
            tx = coords[idx][0] - ext.width * align
            tx = max(pad_l, min(pad_l + plot_w - ext.width, tx))
            cr.move_to(tx, height - 6)
            cr.show_text(txt)

        # Hover guide & tooltip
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

            # Point circle
            cr.set_source_rgb(r, g, b)
            cr.arc(hx, hy, 5.0, 0, 2 * math.pi)
            cr.fill()
            cr.set_source_rgb(1, 1, 1)
            cr.arc(hx, hy, 2.3, 0, 2 * math.pi)
            cr.fill()

            # Tooltip pill
            tip = f"{pt.label}  •  {pt.value:.{self.decimals}f}"
            cr.set_font_size(11.5)
            ext = cr.text_extents(tip)
            tw = ext.width + 16
            th = 24
            tx = min(max(pad_l, hx - tw / 2), width - tw - 6)
            ty = max(4, hy - th - 10)
            if ty < 4:
                ty = hy + 12

            # Rounded rect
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
