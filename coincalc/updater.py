"""Update checker for GitHub Releases, Flatpak, and APT."""

from dataclasses import dataclass
import json
from pathlib import Path
import urllib.request

from . import __version__

# Set this to "owner/CoinCalc" once the GitHub repository is published.
GITHUB_REPO = "TebaldiMaster/CoinCalc"


@dataclass
class UpdateCheckResult:
    status: str  # "up_to_date" | "update_available" | "not_configured" | "error"
    latest_version: str = ""
    release_url: str = ""
    install_type: str = "source"  # "flatpak" | "deb" | "source"
    error_detail: str = ""


def detect_install_type() -> str:
    if Path("/.flatpak-info").exists():
        return "flatpak"
    if str(Path(__file__).resolve()).startswith("/usr/"):
        return "deb"
    return "source"


def _parse_version(ver: str) -> tuple[int, ...]:
    cleaned = ver.strip().lstrip("vV")
    parts = []
    for p in cleaned.split("."):
        num = "".join(ch for ch in p if ch.isdigit())
        parts.append(int(num) if num else 0)
    return tuple(parts)


def check_for_updates() -> UpdateCheckResult:
    install_type = detect_install_type()
    if not GITHUB_REPO:
        return UpdateCheckResult(status="not_configured", install_type=install_type)

    url = f"https://api.github.com/repos/{GITHUB_REPO}/releases/latest"
    try:
        req = urllib.request.Request(
            url,
            headers={"User-Agent": f"CoinCalc/{__version__}", "Accept": "application/vnd.github+json"},
        )
        with urllib.request.urlopen(req, timeout=8) as resp:
            data = json.loads(resp.read().decode("utf-8"))
        tag = str(data.get("tag_name") or "")
        html_url = str(data.get("html_url") or "")
        if _parse_version(tag) > _parse_version(__version__):
            return UpdateCheckResult(
                status="update_available",
                latest_version=tag,
                release_url=html_url,
                install_type=install_type,
            )
        return UpdateCheckResult(
            status="up_to_date",
            latest_version=tag or __version__,
            release_url=html_url,
            install_type=install_type,
        )
    except Exception as exc:
        return UpdateCheckResult(
            status="error",
            install_type=install_type,
            error_detail=str(exc),
        )
