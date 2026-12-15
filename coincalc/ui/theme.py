"""Dynamic theming, accent colors, font colors, and responsive/zoom scaling."""

import gi

gi.require_version("Gtk", "4.0")
gi.require_version("Adw", "1")
from gi.repository import Adw, Gdk, Gtk

ACCENT_PRESETS = [
    ("Zorin Blue", "#3584e4"),
    ("Emerald", "#2ec27e"),
    ("Purple", "#9141ac"),
    ("Orange", "#e66100"),
    ("Red", "#e01b24"),
    ("Pink", "#d14d72"),
    ("Teal", "#2190a4"),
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


def contrast_fg_for(hex_color: str) -> str:
    r, g, b = parse_hex_rgb(hex_color)
    luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b
    return "#1e1e1e" if luminance > 0.6 else "#ffffff"


def apply_theme(
    theme: str,
    accent_color: str,
    font_color_mode: str,
    font_color: str,
    zoom_percent: int = 100,
    window_scale: float = 1.0,
) -> None:
    global _css_provider
    style_mgr = Adw.StyleManager.get_default()
    if theme == "light":
        style_mgr.set_color_scheme(Adw.ColorScheme.FORCE_LIGHT)
    elif theme == "dark":
        style_mgr.set_color_scheme(Adw.ColorScheme.FORCE_DARK)
    else:
        style_mgr.set_color_scheme(Adw.ColorScheme.DEFAULT)

    accent_fg = contrast_fg_for(accent_color)
    scale = max(0.72, min(1.85, (zoom_percent / 100.0) * window_scale))

    custom_fg_css = ""
    if font_color_mode == "custom" and font_color:
        custom_fg_css = f"""
        @define-color window_fg_color {font_color};
        @define-color view_fg_color {font_color};
        @define-color card_fg_color {font_color};
        window, .coincalc-root, .coincalc-card, .coincalc-value-entry {{
            color: {font_color};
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
    @define-color accent_color {accent_color};
    @define-color accent_bg_color {accent_color};
    @define-color accent_fg_color {accent_fg};
    {custom_fg_css}

    .coincalc-card {{
        border-radius: 14px;
        padding: {card_pad}px;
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
