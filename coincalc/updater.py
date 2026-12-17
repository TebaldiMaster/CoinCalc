"""Update checker and installer helpers for GitHub Releases, Flatpak, and APT."""

from dataclasses import dataclass
import json
import sys
from pathlib import Path
import re
import subprocess
import urllib.parse
import urllib.request

from . import __version__

GITHUB_REPO = "TebaldiMaster/CoinCalc"
MAX_UPDATE_BYTES = 2 * 1024 * 1024


@dataclass
class UpdateCheckResult:
    status: str  # "up_to_date" | "update_available" | "not_configured" | "error"
    latest_version: str = ""
    release_url: str = ""
    install_type: str = "source"  # "flatpak" | "deb" | "source"
    error_detail: str = ""
    summary: str = ""
    changelog_body: str = ""
    experimental: bool = False
    alternate: "UpdateCheckResult | None" = None


def detect_install_type() -> str:
    if Path("/.flatpak-info").exists():
        return "flatpak"
    if str(Path(__file__).resolve()).startswith("/usr/"):
        return "deb"
    return "source"


def _parse_version(ver: str) -> tuple[int, ...]:
    cleaned = re.sub(r"-r([0-9]+)$", r".\1", ver.strip())
    for pref in ("windows-v", "linux-v", "linux-V", "v", "V"):
        if cleaned.startswith(pref):
            cleaned = cleaned[len(pref):]
            break
    parts = []
    for p in cleaned.split("."):
        num = "".join(ch for ch in p if ch.isdigit())
        parts.append(int(num) if num else 0)
    return tuple(parts)


def extract_one_sentence_summary(body: str) -> str:
    """Extract a clean one-sentence summary from release markdown notes."""
    for raw_line in body.splitlines():
        raw = raw_line.strip()
        if not raw or raw.startswith("#"):
            continue
        line = re.sub(r"^(?:[-*•>]\s+)+", "", raw).strip()
        if not line or line.lower().startswith("full changelog"):
            continue
        clean = re.sub(r"\*\*([^*]+)\*\*", r"\1", line)
        clean = re.sub(r"`([^`]+)`", r"\1", clean)
        clean = clean.split(". ")[0].strip()
        if clean:
            if not clean.endswith("."):
                clean += "."
            return (clean[:117] + "...") if len(clean) > 120 else clean
    return ""


def _fallback_latest_from_web(install_type: str) -> UpdateCheckResult | None:
    """Resolve latest GitHub release tag via web redirect if REST API is rate-limited."""
    web_url = f"https://github.com/{GITHUB_REPO}/releases/latest"
    req = urllib.request.Request(web_url, headers={"User-Agent": f"CoinCalc/{__version__}"})
    with urllib.request.urlopen(req, timeout=8) as resp:
        final_url = resp.geturl()
        parsed = urllib.parse.urlparse(final_url)
        if parsed.scheme != "https" or parsed.netloc not in ("github.com", "www.github.com"):
            raise ValueError("Unsafe redirect host during fallback update check")
        tag = parsed.path.rstrip("/").split("/")[-1]
        if not re.match(r"^v?[0-9]+\.[0-9]+", tag):
            return None
        status = "update_available" if _parse_version(tag) > _parse_version(__version__) else "up_to_date"
        return UpdateCheckResult(
            status=status,
            latest_version=tag,
            release_url=final_url,
            install_type=install_type,
        )


def check_for_updates(channel="stable") -> UpdateCheckResult:
    install_type = detect_install_type()
    if not GITHUB_REPO:
        return UpdateCheckResult(status="not_configured", install_type=install_type)

    url = f"https://api.github.com/repos/{GITHUB_REPO}/releases?per_page=30"
    try:
        req = urllib.request.Request(
            url,
            headers={"User-Agent": f"CoinCalc/{__version__}", "Accept": "application/vnd.github+json"},
        )
        with urllib.request.urlopen(req, timeout=8) as resp:
            if urllib.parse.urlparse(resp.geturl()).scheme != "https":
                raise ValueError("Unsafe non-HTTPS redirect during update check")
            raw = resp.read(MAX_UPDATE_BYTES + 1)
            if len(raw) > MAX_UPDATE_BYTES:
                raise ValueError("Update metadata exceeds 2 MB limit")
            payload = json.loads(raw.decode("utf-8"))
        candidates = payload if isinstance(payload, list) else [payload]
        return select_release(candidates, channel, install_type)
    except Exception as exc:
        try:
            fallback = _fallback_latest_from_web(install_type) if channel != "exp" else None
            if fallback is not None:
                return fallback
        except Exception:
            pass
        return UpdateCheckResult(
            status="error",
            install_type=install_type,
            error_detail=str(exc),
        )


def attempt_auto_update(res: UpdateCheckResult) -> tuple[bool, str]:
    """Try applying an update automatically on supported package managers."""
    if res.install_type == "flatpak":
        try:
            proc = subprocess.run(
                ["flatpak", "update", "-y", "com.tebaldi.CoinCalc"],
                capture_output=True,
                text=True,
                timeout=120,
            )
            if proc.returncode == 0:
                return True, ""
            return False, (proc.stderr or proc.stdout or f"flatpak exit {proc.returncode}").strip()
        except Exception as exc:
            return False, str(exc)
    return False, f"Automatic in-place update is unavailable for '{res.install_type}' installs; manual download from Release required."

def select_release(items, channel, install_type, platform=None):
    """Select the highest matching tag independently for each release channel."""
    prefix = (platform or ("windows" if sys.platform == "win32" else "linux")) + "-v"
    newest = {}
    for item in items:
        if not isinstance(item, dict) or item.get("draft"):
            continue
        tag = str(item.get("tag_name") or "")
        if not re.fullmatch(rf"(?:v|{prefix})[0-9]+(?:[.][0-9]+)+(?:-r[0-9]+)?", tag):
            continue
        exp = bool(item.get("prerelease"))
        if channel != "both" and exp != (channel == "exp"):
            continue
        url = str(item.get("html_url") or "")
        if not url.startswith(f"https://github.com/{GITHUB_REPO}/releases/"):
            continue
        version = _parse_version(tag)
        current = __version__ + ("-r2" if prefix == "windows-v" and __version__ == "0.5.2.1" else "")
        if version <= _parse_version(current):
            continue
        if exp in newest and version <= _parse_version(newest[exp].latest_version):
            continue
        body = str(item.get("body") or "")
        newest[exp] = UpdateCheckResult("update_available", tag, url, install_type,
            summary=extract_one_sentence_summary(body), changelog_body=body, experimental=exp)
    if len(newest)==2:
        newest[False].alternate = newest[True]
    return newest.get(False) or newest.get(True) or UpdateCheckResult("up_to_date", __version__, install_type=install_type)
