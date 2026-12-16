"""Session and optional persistent logger for CoinCalc."""

from collections import deque
from datetime import datetime
import os
from pathlib import Path
import sys
import threading
import traceback

from .formatting import format_datetime_str, format_time
from .settings import DATA_DIR

_CACHE_HOME = Path(os.environ.get("XDG_CACHE_HOME", Path.home() / ".cache")) / "coincalc"
TMP_LOG_FILE = _CACHE_HOME / "session.log"
PERSIST_LOG_FILE = DATA_DIR / "coincalc.log"
_BUFFER: deque[str] = deque(maxlen=80)
_LOCK = threading.Lock()
_PERSIST = False
_FORMAT_CFG: tuple[str, str, str] = ("pt_BR", "auto", "auto")


def set_log_format(lang: str, date_format: str = "auto", time_format: str = "auto") -> None:
    """Update active date/time formatting used for session log entries."""
    global _FORMAT_CFG
    with _LOCK:
        _FORMAT_CFG = (lang, date_format, time_format)


def _ensure_private_dir(path: Path) -> None:
    path.mkdir(parents=True, exist_ok=True, mode=0o700)
    try:
        os.chmod(path, 0o700)
    except OSError:
        pass


def _append_private_line(path: Path, line: str) -> None:
    _ensure_private_dir(path.parent)
    fd = os.open(str(path), os.O_WRONLY | os.O_CREAT | os.O_APPEND, 0o600)
    try:
        os.write(fd, line.encode("utf-8"))
    finally:
        os.close(fd)
    try:
        os.chmod(path, 0o600)
    except OSError:
        pass


def set_persist_logs(persist: bool) -> None:
    global _PERSIST
    with _LOCK:
        _PERSIST = persist
        if persist:
            _ensure_private_dir(DATA_DIR)


def init_session_log(persist: bool = False) -> None:
    """Initialize session log (and persistent log if enabled) + crash hooks."""
    global _PERSIST
    with _LOCK:
        _PERSIST = persist
        _BUFFER.clear()
        try:
            _ensure_private_dir(TMP_LOG_FILE.parent)
            fd = os.open(str(TMP_LOG_FILE), os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
            os.close(fd)
            os.chmod(TMP_LOG_FILE, 0o600)
        except Exception:
            pass
        if persist:
            try:
                with _LOCK:
                    lang, dfmt, tfmt = _FORMAT_CFG
                _append_private_line(
                    PERSIST_LOG_FILE,
                    f"\n=== Session {format_datetime_str(datetime.now(), lang, dfmt, tfmt)} ===\n",
                )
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
    with _LOCK:
        lang, dfmt, tfmt = _FORMAT_CFG
    now = datetime.now()
    ts = format_time(now, lang, tfmt, with_seconds=True)
    dstr = format_datetime_str(now, lang, dfmt, tfmt, with_seconds=True)
    line = f"[{dstr if category == 'CRASH' else ts}] [{category}] {message}"
    with _LOCK:
        _BUFFER.append(line)
        try:
            _append_private_line(TMP_LOG_FILE, line + "\n")
        except Exception:
            pass
        if _PERSIST:
            try:
                _append_private_line(PERSIST_LOG_FILE, line + "\n")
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
