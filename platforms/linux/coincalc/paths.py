"""Shared files in the source tree or next to a packaged launcher."""

from pathlib import Path

LAUNCHER_DIR = Path(__file__).resolve().parent.parent
ROOT_DIR = (
    LAUNCHER_DIR.parent.parent
    if LAUNCHER_DIR.parts[-2:] == ("platforms", "linux")
    else LAUNCHER_DIR
)
