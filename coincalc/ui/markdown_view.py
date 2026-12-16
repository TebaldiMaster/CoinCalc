"""Shared Markdown-to-Pango renderer and formatted modal viewer for GTK 4."""

import re
import gi

gi.require_version("Gtk", "4.0")
gi.require_version("Adw", "1")
from gi.repository import Adw, GLib, Gtk


def md_inline_to_pango(text: str) -> str:
    """Convert inline Markdown links, code, bold, and italic into safe Pango markup."""
    tokens: list[tuple[str, str]] = []
    pattern = re.compile(r"(\[[^\]]+\]\([^)\s]+\)|`[^`]+`|\*\*[^*]+\*\*|\*[^*]+\*)")
    pos = 0
    for m in pattern.finditer(text):
        if m.start() > pos:
            tokens.append(("plain", text[pos:m.start()]))
        tok = m.group(0)
        if tok.startswith("["):
            inner = tok[1:].split("](", 1)
            raw_url = inner[1][:-1]
            if not raw_url.startswith(("http://", "https://")):
                clean_rel = raw_url.lstrip("./")
                raw_url = f"https://github.com/TebaldiMaster/CoinCalc/blob/main/{clean_rel}"
            tokens.append(("link", f"{inner[0]}\x00{raw_url}"))
        elif tok.startswith("`"):
            tokens.append(("code", tok[1:-1]))
        elif tok.startswith("**"):
            tokens.append(("bold", tok[2:-2]))
        else:
            tokens.append(("italic", tok[1:-1]))
        pos = m.end()
    if pos < len(text):
        tokens.append(("plain", text[pos:]))

    out: list[str] = []
    for kind, val in tokens:
        if kind == "link":
            label, url = val.split("\x00", 1)
            out.append(f'<a href="{GLib.markup_escape_text(url)}">{GLib.markup_escape_text(label)}</a>')
        elif kind == "code":
            out.append(f"<tt>{GLib.markup_escape_text(val)}</tt>")
        elif kind == "bold":
            inner_bold = re.sub(
                r"`([^`]+)`",
                lambda mm: f"<tt>{GLib.markup_escape_text(mm.group(1))}</tt>",
                GLib.markup_escape_text(val),
            )
            out.append(f"<b>{inner_bold}</b>")
        elif kind == "italic":
            out.append(f"<i>{GLib.markup_escape_text(val)}</i>")
        else:
            out.append(GLib.markup_escape_text(val))
    return "".join(out)


def populate_markdown_box(container: Gtk.Box, md_text: str) -> None:
    """Render Markdown headings, lists, blockquotes, rules, and links into a Gtk.Box."""
    while True:
        child = container.get_first_child()
        if child is None:
            break
        container.remove(child)

    lines = md_text.splitlines()
    while lines and (not lines[0].strip() or lines[0].lstrip().startswith("🌐")):
        lines.pop(0)

    for raw_line in lines:
        stripped = raw_line.strip()
        if not stripped:
            spacer = Gtk.Box()
            spacer.set_size_request(-1, 4)
            container.append(spacer)
            continue
        if stripped == "---":
            container.append(Gtk.Separator(orientation=Gtk.Orientation.HORIZONTAL))
            continue

        indent = len(raw_line) - len(raw_line.lstrip(" "))
        lbl = Gtk.Label(xalign=0.0, yalign=0.0, wrap=True, selectable=True)
        lbl.set_can_focus(False)
        if stripped.startswith("# "):
            lbl.set_markup(f'<span size="x-large" weight="bold">{md_inline_to_pango(stripped[2:].strip())}</span>')
            lbl.set_margin_bottom(4)
        elif stripped.startswith("## "):
            lbl.set_markup(f'<span size="large" weight="bold">{md_inline_to_pango(stripped[3:].strip())}</span>')
            lbl.set_margin_top(8)
            lbl.set_margin_bottom(2)
        elif stripped.startswith("### "):
            lbl.set_markup(f'<b>{md_inline_to_pango(stripped[4:].strip())}</b>')
            lbl.set_margin_top(4)
        elif stripped.startswith(("- ", "* ")):
            bullet = "•  " + md_inline_to_pango(stripped[2:].strip())
            lbl.set_markup(bullet)
            lbl.set_margin_start(14 if indent >= 2 else 6)
        elif stripped.startswith("> "):
            lbl.set_markup(f'<i>{md_inline_to_pango(stripped[2:].strip())}</i>')
            lbl.add_css_class("dim-label")
            lbl.set_margin_start(8)
        else:
            lbl.set_markup(md_inline_to_pango(stripped))
        container.append(lbl)


def show_markdown_modal(parent: Gtk.Window, title: str, md_text: str) -> None:
    """Present formatted Markdown document in an Adwaita modal window."""
    win = Adw.Window(
        transient_for=parent,
        modal=True,
        title=title,
        default_width=640,
        default_height=540,
    )
    tv = Adw.ToolbarView()
    tv.add_top_bar(Adw.HeaderBar())

    scroll = Gtk.ScrolledWindow()
    scroll.set_policy(Gtk.PolicyType.NEVER, Gtk.PolicyType.AUTOMATIC)
    content = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=6)
    content.set_margin_top(16)
    content.set_margin_bottom(22)
    content.set_margin_start(20)
    content.set_margin_end(20)
    populate_markdown_box(content, md_text)

    scroll.set_child(content)
    tv.set_content(scroll)
    win.set_content(tv)
    win.present()
