"""Changelog parsing helpers enforcing localized full view vs diff-only update views."""

from pathlib import Path
import re

ROOT_DIR = Path(__file__).resolve().parent.parent

CHANGELOG_FILES = {
    "pt_BR": ROOT_DIR / "docs" / "CHANGELOG.pt-BR.md",
    "es": ROOT_DIR / "docs" / "CHANGELOG.es.md",
    "de": ROOT_DIR / "docs" / "CHANGELOG.de.md",
    "fr": ROOT_DIR / "docs" / "CHANGELOG.fr.md",
    "ja": ROOT_DIR / "docs" / "CHANGELOG.ja.md",
    "en": ROOT_DIR / "CHANGELOG.md",
}

_VER_HEADING_RE = re.compile(r"^##\s+\[([^\]]+)\](.*)$")
_WARNINGS_HEADING_RE = re.compile(r"^##\s+.*(warnings|avisos|advertencias|warnhinweise|avertissements|注意事項|注意)", re.IGNORECASE)


def _parse_ver(v: str) -> tuple[int, ...]:
    cleaned = v.strip()
    for pref in ("linux-v", "linux-V", "android-v", "flutter-v", "v", "V"):
        if cleaned.startswith(pref):
            cleaned = cleaned[len(pref):]
            break
    out: list[int] = []
    for part in cleaned.split("."):
        digits = "".join(ch for ch in part if ch.isdigit())
        out.append(int(digits) if digits else 0)
    return tuple(out)


def read_changelog_for_lang(lang: str) -> str:
    path = CHANGELOG_FILES.get(lang, CHANGELOG_FILES["en"])
    if not path.exists():
        path = CHANGELOG_FILES["en"]
    try:
        return path.read_text(encoding="utf-8")
    except Exception:
        return ""


def strip_warnings_and_header(md_text: str) -> str:
    """Return version sections starting at first `## [v...]` without leading Warnings or nav bars."""
    lines = md_text.splitlines()
    start_idx = 0
    for i, raw in enumerate(lines):
        if _VER_HEADING_RE.match(raw.strip()):
            start_idx = i
            break
    else:
        return md_text
    return "\n".join(lines[start_idx:]).strip()


def extract_version_diff_markdown(
    lang: str,
    installed_ver: str,
    latest_ver: str,
    remote_body: str = "",
) -> str:
    """Return newest-first version sections between installed_ver and latest_ver, EXCLUDING Warnings."""
    raw = read_changelog_for_lang(lang)
    versions_only = strip_warnings_and_header(raw)
    inst_t = _parse_ver(installed_ver)
    lat_t = _parse_ver(latest_ver)

    sections: list[tuple[tuple[int, ...], str]] = []
    cur_ver: tuple[int, ...] | None = None
    cur_lines: list[str] = []

    for line in versions_only.splitlines():
        m = _VER_HEADING_RE.match(line.strip())
        if m:
            if cur_ver is not None and cur_lines:
                sections.append((cur_ver, "\n".join(cur_lines).strip()))
            cur_ver = _parse_ver(m.group(1))
            cur_lines = [line]
        elif cur_ver is not None:
            cur_lines.append(line)
    if cur_ver is not None and cur_lines:
        sections.append((cur_ver, "\n".join(cur_lines).strip()))

    missed = [txt for ver, txt in sections if inst_t < ver <= lat_t]
    if missed:
        return "\n\n".join(missed)
    if remote_body.strip():
        return strip_warnings_and_header(remote_body)
    return sections[0][1] if sections else ""


def extract_short_update_bullets(md_body: str, max_items: int = 4) -> list[str]:
    """Extract <=4 ultra-short bullet items for the external Settings Help card."""
    clean_body = strip_warnings_and_header(md_body)
    bullets: list[str] = []
    for raw in clean_body.splitlines():
        s = raw.strip()
        if not s or s.startswith("#") or s.startswith("---"):
            continue
        if s.startswith(("- ", "* ")):
            item = re.sub(r"\*\*([^*]+)\*\*", r"\1", s[2:].strip())
            item = re.sub(r"`([^`]+)`", r"\1", item)
            item = re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", item)
            item = item.split(":")[0].strip() if len(item) > 78 and ":" in item[:60] else item
            if len(item) > 84:
                item = item[:81].rstrip() + "..."
            if item and item not in bullets:
                bullets.append(item)
                if len(bullets) >= max_items:
                    break
    return bullets


def split_update_preview_and_full(diff_md: str, preview_lines: int = 8) -> tuple[str, str]:
    """Return (compact_preview_md, full_diff_md) without Warnings for startup update pop-up."""
    cleaned = strip_warnings_and_header(diff_md).strip()
    lines = [ln for ln in cleaned.splitlines() if ln.strip() != "---"]
    if len(lines) <= preview_lines:
        return cleaned, cleaned
    preview = "\n".join(lines[:preview_lines]).strip()
    return preview, cleaned
