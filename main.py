#!/usr/bin/env python3
"""Run CoinCalc from a checkout with the existing root entry point."""

from pathlib import Path
import subprocess
import sys

if __name__ == "__main__":
    launcher = Path(__file__).resolve().parent / "platforms" / "linux" / "main.py"
    sys.exit(subprocess.call([sys.executable, str(launcher), *sys.argv[1:]]))
