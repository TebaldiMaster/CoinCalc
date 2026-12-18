"""Update checker and installer helpers for GitHub Releases, Flatpak, and APT."""

from dataclasses import dataclass
import json
from pathlib import Path
import re
import subprocess
import urllib.request

from . import __version__

GITHUB_REPO = "TebaldiMaster/CoinCalc"
MAX_UPDATE_BYTES = 2 * 1024 * 1024
RELEASE_ROOT = f"https://github.com/{GITHUB_REPO}/releases/"
LINUX_TAG = re.compile(r"(?:(linux)-)?v([0-9]+\.[0-9]+(?:\.[0-9]+){0,2})(?:-r([1-9][0-9]*))?")


@dataclass
class UpdateCheckResult:
    status: str  # "up_to_date" | "update_available" | "not_configured" | "error"
    latest_version: str = ""
    release_url: str = ""
    install_type: str = "source"  # "flatpak" | "deb" | "source"
    error_detail: str = ""
    summary: str = ""
    changelog_body: str = ""
    channel: str = ""


def detect_install_type() -> str:
    if Path("/.flatpak-info").exists():
        return "flatpak"
    if str(Path(__file__).resolve()).startswith("/usr/"):
        return "deb"
    return "source"


def _version_parts(version: str) -> tuple[int, ...]:
    parts = tuple(map(int, version.split(".")))
    return parts + (0,) * (4 - len(parts))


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


def select_linux_update(
    releases: list, current_version: str, install_type: str, *, include_experimental: bool = False
) -> UpdateCheckResult:
    current = _version_parts(current_version.removeprefix("v"))
    suffix = {"flatpak": ".flatpak", "deb": ".deb"}.get(install_type, ".tar.gz")
    best = None
    best_rank = None
    for item in releases:
        if not isinstance(item, dict) or item.get("draft") is not False:
            continue
        experimental = item.get("prerelease")
        if not isinstance(experimental, bool) or (experimental and not include_experimental):
            continue
        tag = item.get("tag_name")
        match = LINUX_TAG.fullmatch(tag) if isinstance(tag, str) else None
        assets = item.get("assets")
        if not match or not isinstance(assets, list):
            continue
        if not any(
            isinstance(asset, dict)
            and isinstance(name := asset.get("name"), str)
            and name.startswith("CoinCalc-linux-")
            and name.endswith(suffix)
            and re.fullmatch(r"[a-zA-Z0-9._-]+", name)
            and asset.get("browser_download_url") == f"{RELEASE_ROOT}download/{tag}/{name}"
            for asset in assets
        ):
            continue
        platform, version, revision = match.groups()
        rank = (_version_parts(version), not experimental, int(revision or 0), bool(platform))
        if best_rank is None or rank > best_rank:
            best, best_rank = item, rank
    if best is None:
        return UpdateCheckResult("up_to_date", current_version, install_type=install_type)
    tag = best["tag_name"]
    body = str(best.get("body") or "")
    return UpdateCheckResult(
        "update_available" if best_rank[0] > current else "up_to_date",
        tag,
        release_url=f"{RELEASE_ROOT}tag/{tag}",
        install_type=install_type,
        summary=extract_one_sentence_summary(body),
        changelog_body=body,
        channel="experimental" if best["prerelease"] else "stable",
    )


def check_for_updates(*, include_experimental: bool = False) -> UpdateCheckResult:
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
            if resp.geturl() != url:
                raise ValueError("Unexpected redirect during update check")
            raw = resp.read(MAX_UPDATE_BYTES + 1)
            if len(raw) > MAX_UPDATE_BYTES:
                raise ValueError("Update metadata exceeds 2 MB limit")
            payload = json.loads(raw.decode("utf-8"))
        if not isinstance(payload, list):
            raise ValueError("Unexpected release metadata")
        return select_linux_update(payload, __version__, install_type,
                                   include_experimental=include_experimental)
    except Exception as exc:
        return UpdateCheckResult("error", install_type=install_type, error_detail=str(exc))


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
