"""Session and optional persistent logger for CoinCalc."""

from collections import deque
from datetime import datetime
from pathlib import Path
import sys
import tempfile
import threading
import traceback

from .settings import DATA_DIR

TMP_LOG_FILE = Path(tempfile.gettempdir()) / "coincalc-session.log"
PERSIST_LOG_FILE = DATA_DIR / "coincalc.log"
_BUFFER: deque[str] = deque(maxlen=80)
_LOCK = threading.Lock()
_PERSIST = False


def set_persist_logs(persist: bool) -> None:
    global _PERSIST
    with _LOCK:
        _PERSIST = persist
        if persist:
            DATA_DIR.mkdir(parents=True, exist_ok=True)


def init_session_log(persist: bool = False) -> None:
    """Initialize session log (and persistent log if enabled) + crash hooks."""
    global _PERSIST
    with _LOCK:
        _PERSIST = persist
        _BUFFER.clear()
        try:
            TMP_LOG_FILE.write_text("", encoding="utf-8")
        except Exception:
            pass
        if persist:
            try:
                DATA_DIR.mkdir(parents=True, exist_ok=True)
                with PERSIST_LOG_FILE.open("a", encoding="utf-8") as f:
                    f.write(f"\n=== Session {datetime.now().strftime('%Y-%m-%d %H:%M:%S')} ===\n")
            except Exception:
                pass

    log_event("APP", "Session started")

    def _sys_hook(exc_type, exc_value, exc_tb) -> None:
        tb = "".join(traceback.format_exception(exc_type, exc_value, exc_tb))
        log_event("CRASH", tb.strip())
        sys.__excepthook__(exc_type, exc_value, exc_tb)

    def _thread_hook(args: threading.ExceptHookArgs) -> None:
        tb = "".join(traceback.format_exception(args.exc_type, args.exc_value, args.exc_traceback))
        log_event("THREAD_ERR", tb.strip())

    sys.excepthook = _sys_hook
    threading.excepthook = _thread_hook


def log_event(category: str, message: str) -> None:
    ts = datetime.now().strftime("%H:%M:%S")
    line = f"[{ts}] [{category}] {message}"
    with _LOCK:
        _BUFFER.append(line)
        try:
            with TMP_LOG_FILE.open("a", encoding="utf-8") as f:
                f.write(line + "\n")
        except Exception:
            pass
        if _PERSIST:
            try:
                DATA_DIR.mkdir(parents=True, exist_ok=True)
                with PERSIST_LOG_FILE.open("a", encoding="utf-8") as f:
                    f.write(line + "\n")
            except Exception:
                pass


def get_recent_log(max_lines: int = 35, max_chars: int = 1800) -> str:
    """Return recent session log lines trimmed to fit safely inside mailto: body."""
    with _LOCK:
        lines = list(_BUFFER)[-max_lines:]
    text = "\n".join(lines)
    if len(text) > max_chars:
        text = "...\n" + text[-max_chars:]
    return text
