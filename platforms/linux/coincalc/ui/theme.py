"""Dynamic theming, accent colors, font colors, and responsive/zoom scaling."""

import re
import gi

gi.require_version("Gtk", "4.0")
gi.require_version("Adw", "1")
from gi.repository import Adw, Gdk, Gtk

_SAFE_HEX_RE = re.compile(r"^#[0-9a-fA-F]{6}$")


def sanitize_hex_color(value: str, fallback: str = "#3584e4") -> str:
    """Strictly validate a #RRGGBB color before interpolating into CSS."""
    s = (value or "").strip()
    if _SAFE_HEX_RE.match(s):
        return s.lower()
    return fallback

ACCENT_PRESETS = [
    ("Zorin Blue", "#3584e4"),
    ("Emerald", "#2ec27e"),
    ("Purple", "#9141ac"),
    ("Orange", "#e66100"),
    ("Red", "#e01b24"),
    ("Pink", "#d14d72"),
    ("Teal", "#2190a4"),
]

# Fixed 10-color exclusive palette for Chart customization (NO free color wheel on charts)
CHART_COLOR_PRESETS = [
    *ACCENT_PRESETS,
    ("Graphite", "#1c1e24"),
    ("Light Gray", "#cbd5e1"),
    ("White", "#ffffff"),
]

ZOOM_STEPS = [75, 90, 100, 115, 130, 150]

_css_provider: Gtk.CssProvider | None = None


def parse_hex_rgb(hex_color: str) -> tuple[float, float, float]:
    h = hex_color.strip().lstrip("#")
    if len(h) == 3:
        h = "".join(c * 2 for c in h)
    if len(h) != 6:
        return (0.21, 0.52, 0.89)
    try:
        return (
            int(h[0:2], 16) / 255.0,
            int(h[2:4], 16) / 255.0,
            int(h[4:6], 16) / 255.0,
        )
    except ValueError:
        return (0.21, 0.52, 0.89)


def _linearize_channel(c: float) -> float:
    return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4


def relative_luminance(hex_color: str) -> float:
    r, g, b = parse_hex_rgb(hex_color)
    return (
        0.2126 * _linearize_channel(r)
        + 0.7152 * _linearize_channel(g)
        + 0.0722 * _linearize_channel(b)
    )


def contrast_ratio(c1: str, c2: str) -> float:
    l1 = relative_luminance(c1)
    l2 = relative_luminance(c2)
    hi, lo = max(l1, l2), min(l1, l2)
    return (hi + 0.05) / (lo + 0.05)


def contrast_fg_for(hex_color: str) -> str:
    return "#16181d" if relative_luminance(hex_color) > 0.38 else "#f8fafc"


def _mix_hex(c1: str, c2: str, t: float) -> str:
    r1, g1, b1 = parse_hex_rgb(c1)
    r2, g2, b2 = parse_hex_rgb(c2)
    r = max(0, min(255, round((r1 * (1.0 - t) + r2 * t) * 255)))
    g = max(0, min(255, round((g1 * (1.0 - t) + g2 * t) * 255)))
    b = max(0, min(255, round((b1 * (1.0 - t) + b2 * t) * 255)))
    return f"#{r:02x}{g:02x}{b:02x}"


def apply_theme(
    theme: str,
    accent_color: str,
    font_color_mode: str,
    font_color: str,
    zoom_percent: int = 100,
    window_scale: float = 1.0,
    bg_color_mode: str = "auto",
    bg_color: str = "#fafafa",
    auto_contrast: bool = True,
) -> None:
    global _css_provider
    style_mgr = Adw.StyleManager.get_default()

    safe_accent = sanitize_hex_color(accent_color, "#3584e4")
    safe_font = sanitize_hex_color(font_color, "#242424")
    safe_bg = sanitize_hex_color(bg_color, "#fafafa")

    bg_is_light = relative_luminance(safe_bg) > 0.42
    if auto_contrast and bg_color_mode == "custom":
        style_mgr.set_color_scheme(
            Adw.ColorScheme.FORCE_LIGHT if bg_is_light else Adw.ColorScheme.FORCE_DARK
        )
    elif theme == "light":
        style_mgr.set_color_scheme(Adw.ColorScheme.FORCE_LIGHT)
    elif theme == "dark":
        style_mgr.set_color_scheme(Adw.ColorScheme.FORCE_DARK)
    else:
        style_mgr.set_color_scheme(Adw.ColorScheme.DEFAULT)

    dark_ctx = style_mgr.get_dark()
    effective_bg = safe_bg if bg_color_mode == "custom" else ("#1e1e24" if dark_ctx else "#fafafa")

    resolved_fg = None
    if font_color_mode == "custom" and safe_font:
        if auto_contrast and contrast_ratio(safe_font, effective_bg) < 4.2:
            resolved_fg = contrast_fg_for(effective_bg)
        else:
            resolved_fg = safe_font
    elif auto_contrast and bg_color_mode == "custom":
        resolved_fg = contrast_fg_for(effective_bg)

    accent_fg = contrast_fg_for(safe_accent)
    scale = max(0.72, min(1.85, (zoom_percent / 100.0) * window_scale))

    border_base = "#f8fafc" if relative_luminance(effective_bg) <= 0.42 else "#0f172a"
    border_alpha = "0.24" if (auto_contrast and bg_color_mode == "custom") else ("0.18" if dark_ctx else "0.15")

    custom_fg_css = ""
    if resolved_fg:
        muted_fg = _mix_hex(resolved_fg, effective_bg, 0.30)
        custom_fg_css = f"""
        @define-color window_fg_color {resolved_fg};
        @define-color view_fg_color {resolved_fg};
        @define-color headerbar_fg_color {resolved_fg};
        @define-color card_fg_color {resolved_fg};
        @define-color popover_fg_color {resolved_fg};
        window, .coincalc-root, .coincalc-card, .coincalc-value-entry, .coincalc-currency-btn {{
            color: {resolved_fg};
        }}
        .coincalc-rate-label, .dim-label {{
            color: {muted_fg};
        }}
        """

    custom_bg_css = ""
    if bg_color_mode == "custom" and safe_bg:
        if relative_luminance(safe_bg) <= 0.42:
            card_surface = _mix_hex(safe_bg, "#ffffff", 0.08 if auto_contrast else 0.04)
            header_surface = _mix_hex(safe_bg, "#ffffff", 0.04)
            entry_surface = _mix_hex(safe_bg, "#ffffff", 0.12)
        else:
            card_surface = _mix_hex(safe_bg, "#ffffff", 0.55) if auto_contrast else _mix_hex(safe_bg, "#000000", 0.03)
            header_surface = _mix_hex(safe_bg, "#000000", 0.04)
            entry_surface = _mix_hex(safe_bg, "#000000", 0.05)
        custom_bg_css = f"""
        @define-color window_bg_color {safe_bg};
        @define-color view_bg_color {safe_bg};
        @define-color headerbar_bg_color {header_surface};
        @define-color card_bg_color {card_surface};
        @define-color popover_bg_color {card_surface};
        window, .coincalc-root {{
            background-color: {safe_bg};
        }}
        .coincalc-value-entry {{
            background-color: {entry_surface};
            border: 1px solid alpha({border_base}, {border_alpha});
        }}
        """

    card_pad = round(14 * scale)
    entry_font = 1.65 * scale
    entry_h = round(46 * scale)
    expr_font = 1.15 * scale  # +4-5pt larger for clear readability
    rate_font = 0.88 * scale
    curr_font = 0.96 * scale
    key_font = 1.05 * scale
    key_h = round(38 * scale)

    css = f"""
    @define-color accent_color {safe_accent};
    @define-color accent_bg_color {safe_accent};
    @define-color accent_fg_color {accent_fg};
    {custom_fg_css}
    {custom_bg_css}

    .coincalc-card {{
        border-radius: 14px;
        padding: {card_pad}px;
        border: 1px solid alpha({border_base}, {border_alpha});
        transition: all 180ms ease;
    }}
    .coincalc-card-active {{
        outline: 2px solid alpha(@accent_color, 0.55);
    }}
    .coincalc-value-entry {{
        font-size: {entry_font:.2f}em;
        font-weight: 700;
        font-variant-numeric: tabular-nums;
        min-height: {entry_h}px;
        padding: 6px 10px;
    }}
    .coincalc-currency-btn {{
        font-size: {curr_font:.2f}em;
        font-weight: 600;
        padding: 5px 10px;
        border-radius: 10px;
        border: 1px solid alpha({border_base}, {border_alpha});
    }}
    .coincalc-swap-btn {{
        border-radius: 999px;
        min-width: 34px;
        min-height: 34px;
    }}
    .coincalc-add-btn {{
        border-radius: 14px;
        min-width: 42px;
    }}
    .coincalc-keypad-btn {{
        font-size: {key_font:.2f}em;
        font-weight: 600;
        min-height: {key_h}px;
        border-radius: 10px;
    }}
    .coincalc-rate-label {{
        font-size: {rate_font:.2f}em;
        opacity: 0.78;
        font-variant-numeric: tabular-nums;
    }}
    .coincalc-expr-badge {{
        font-size: {expr_font:.2f}em;
        font-weight: 700;
        color: @accent_color;
    }}
    .coincalc-mini-toggle {{
        font-size: 0.8em;
        min-height: 24px;
        padding: 2px 8px;
    }}
    .coincalc-source-pill {{
        background-color: alpha(@window_fg_color, 0.06);
        border: 1px solid alpha(@window_fg_color, 0.14);
        border-radius: 10px;
        padding: 2px 4px;
    }}
    .coincalc-offline-pill {{
        background-color: alpha(#e66100, 0.18);
        color: #e66100;
        border-radius: 999px;
        padding: 2px 10px;
        font-size: 0.82em;
        font-weight: 600;
    }}
    .coincalc-var-pos {{
        color: #2ec27e;
        font-weight: 700;
    }}
    .coincalc-var-neg {{
        color: #e01b24;
        font-weight: 700;
    }}
    .coincalc-report-btn {{
        color: #e01b24;
        font-weight: 600;
    }}
    .coincalc-date-box {{
        border: 1px solid alpha(@window_fg_color, 0.24);
        border-radius: 8px;
        padding: 2px 6px;
        background-color: alpha(@window_fg_color, 0.04);
    }}
    .coincalc-date-box-invalid {{
        border-color: {"#f87171" if dark_ctx else "#dc2626"};
    }}
    .coincalc-date-seg {{
        min-height: 24px;
        padding: 2px 4px;
        background: transparent;
        border: none;
        box-shadow: none;
    }}
    .coincalc-date-error {{
        color: {"#f87171" if dark_ctx else "#dc2626"};
        border: 1px solid {"alpha(#f87171, 0.65)" if dark_ctx else "alpha(#dc2626, 0.55)"};
        background-color: {"alpha(#f87171, 0.10)" if dark_ctx else "alpha(#dc2626, 0.07)"};
        border-radius: 8px;
        padding: 6px 10px;
        font-size: 0.88em;
        font-weight: 500;
    }}
    .coincalc-swatch {{
        min-width: 28px;
        min-height: 28px;
        border-radius: 999px;
        padding: 0;
    }}
    """

    display = Gdk.Display.get_default()
    if display is None:
        return
    if _css_provider is None:
        _css_provider = Gtk.CssProvider()
        Gtk.StyleContext.add_provider_for_display(
            display,
            _css_provider,
            Gtk.STYLE_PROVIDER_PRIORITY_APPLICATION,
        )
    _css_provider.load_from_data(css.encode("utf-8"))


def set_tip(widget: Gtk.Widget, text: str | None) -> None:
    """Tooltip of a widget without a visible label. Screen readers use it as the name."""
    widget.set_tooltip_text(text)
    widget.update_property([Gtk.AccessibleProperty.LABEL], [text or ""])
