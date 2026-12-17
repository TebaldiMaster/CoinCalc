"""Cross-platform Desktop shortcut detection and creation (Linux, Windows, macOS)."""

import os
from functools import lru_cache
from pathlib import Path
import platform
import shutil
import subprocess
import sys

ROOT_DIR = Path(__file__).resolve().parent.parent


def _resolve_desktop_dir() -> Path:
    sys_name = platform.system().lower()
    if "linux" in sys_name:
        try:
            proc = subprocess.run(
                ["xdg-user-dir", "DESKTOP"],
                capture_output=True,
                text=True,
                timeout=3,
            )
            out = (proc.stdout or "").strip()
            if out and Path(out).is_dir():
                return Path(out)
        except Exception:
            pass
    return Path.home() / "Desktop"


def _desktop_shortcut_path() -> Path:
    desktop = _resolve_desktop_dir()
    sys_name = platform.system().lower()
    if "windows" in sys_name:
        return desktop / "CoinCalc.lnk"
    if "darwin" in sys_name:
        return desktop / "CoinCalc.app"
    return desktop / "coincalc.desktop"


@lru_cache(maxsize=1)
def desktop_shortcut_exists() -> bool:
    if platform.system().lower() != "linux":
        path = _desktop_shortcut_path()
        return path.exists() or path.is_symlink()
    folders = [_resolve_desktop_dir(), Path(os.environ.get("XDG_DATA_HOME", Path.home()/".local/share"))/"applications"]
    folders.extend(Path(p)/"applications" for p in os.environ.get("XDG_DATA_DIRS", "/usr/local/share:/usr/share").split(":") if p)
    for folder in folders:
        try:
            for path in folder.iterdir():
                if path.name.casefold() in {"coincalc.desktop", "com.tebaldi.coincalc.desktop"} and path.is_file():
                    return True
        except OSError:
            continue
    return False


def create_desktop_shortcut() -> tuple[bool, str]:
    """Create an OS-native Desktop shortcut with the official CoinCalc icon."""
    desktop = _resolve_desktop_dir()
    try:
        desktop.mkdir(parents=True, exist_ok=True)
    except OSError as exc:
        return False, str(exc)

    sys_name = platform.system().lower()
    if "windows" in sys_name:
        lnk_path = desktop / "CoinCalc.lnk"
        exe_path = sys.executable
        icon_ico = ROOT_DIR / "packaging" / "windows" / "coincalc.ico"
        ps_cmd = (
            "$WshShell = New-Object -comObject WScript.Shell; "
            f"$Shortcut = $WshShell.CreateShortcut('{str(lnk_path).replace(chr(39), chr(39)*2)}'); "
            f"$Shortcut.TargetPath = '{str(exe_path).replace(chr(39), chr(39)*2)}'; "
            f"$Shortcut.WorkingDirectory = '{str(ROOT_DIR).replace(chr(39), chr(39)*2)}'; "
            + (f"$Shortcut.IconLocation = '{str(icon_ico).replace(chr(39), chr(39)*2)}'; " if icon_ico.exists() else "")
            + "$Shortcut.Save()"
        )
        try:
            proc = subprocess.run(["powershell", "-NoProfile", "-Command", ps_cmd], capture_output=True, text=True, timeout=8)
            if proc.returncode == 0 and lnk_path.exists():
                return True, str(lnk_path)
            return False, (proc.stderr or proc.stdout or "PowerShell shortcut creation failed").strip()
        except Exception as exc:
            return False, str(exc)

    if "darwin" in sys_name:
        alias_path = desktop / "CoinCalc.app"
        target_app = Path("/Applications/CoinCalc.app")
        if not target_app.exists():
            # Fallback to workspace bundle if present
            candidate = ROOT_DIR / "CoinCalc.app"
            if candidate.exists():
                target_app = candidate
        try:
            if alias_path.exists() or alias_path.is_symlink():
                return True, str(alias_path)
            alias_path.symlink_to(target_app)
            return True, str(alias_path)
        except Exception as exc:
            return False, str(exc)

    # Linux (.desktop file on $DESKTOP)
    desktop_file = desktop / "coincalc.desktop"
    if Path("/.flatpak-info").exists():
        exec_cmd = "flatpak run com.tebaldi.CoinCalc"
        icon_val = "com.tebaldi.CoinCalc"
    elif shutil.which("coincalc"):
        exec_cmd = "coincalc"
        icon_path = ROOT_DIR / "assets" / "coincalc.svg"
        icon_val = str(icon_path) if icon_path.exists() else "coincalc"
    else:
        main_py = ROOT_DIR / "main.py"
        exec_cmd = f'"{sys.executable}" "{main_py}"'
        icon_path = ROOT_DIR / "assets" / "coincalc.svg"
        icon_val = str(icon_path) if icon_path.exists() else "coincalc"

    content = (
        "[Desktop Entry]\n"
        "Type=Application\n"
        "Version=1.0\n"
        "Name=CoinCalc\n"
        "Comment=Native multi-currency calculator & exchange rate charts\n"
        f"Exec={exec_cmd}\n"
        f"Icon={icon_val}\n"
        "Terminal=false\n"
        "Categories=Office;Finance;Utility;\n"
        "StartupNotify=true\n"
    )
    try:
        desktop_file.write_text(content, encoding="utf-8")
        os.chmod(desktop_file, 0o755)
        try:
            subprocess.run(
                ["gio", "set", str(desktop_file), "metadata::trusted", "true"],
                capture_output=True,
                timeout=3,
            )
        except Exception:
            pass
        return True, str(desktop_file)
    except Exception as exc:
        return False, str(exc)
