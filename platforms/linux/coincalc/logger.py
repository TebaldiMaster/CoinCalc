"""Session and optional persistent logger with 7-day auto-prune and crash capture."""

from collections import deque
from datetime import datetime, timedelta
import json
import os
from pathlib import Path
import platform
import re
import sys
import threading
import traceback

from . import APP_NAME, __version__
from .formatting import format_datetime_str, format_time, parse_datetime_any
from .settings import DATA_DIR

_CACHE_HOME = Path(os.environ.get("XDG_CACHE_HOME", Path.home() / ".cache")) / "coincalc"
TMP_LOG_FILE = _CACHE_HOME / "session.log"
PERSIST_LOG_FILE = DATA_DIR / "coincalc.log"
CRASH_FILE = DATA_DIR / "last_crash.json"
_BUFFER: deque[str] = deque(maxlen=80)
_LOCK = threading.Lock()
_PERSIST = False
_DELETE_AFTER_7D = True
_FORMAT_CFG: tuple[str, str, str] = ("pt_BR", "auto", "auto")

_SESSION_HEADER_RE = re.compile(r"^=== Session (.+?) ===$")


def sanitize_log_text(text: str) -> str:
    """Strip unsafe ASCII control characters and redact local home username paths."""
    cleaned = re.sub(r"[\x00-\x08\x0b\x0c\x0e-\x1f\x7f]", "", str(text or ""))
    home = str(Path.home())
    if home and len(home) > 1:
        cleaned = cleaned.replace(home, "~")
    return re.sub(r"(?<=sendAmount=)[^&\s]+", "[redacted]", cleaned)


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


def prune_old_logs(delete_after_7_days: bool = True, now: datetime | None = None) -> None:
    """Delete persistent log session blocks older than 7 days when enabled."""
    if not delete_after_7_days or not PERSIST_LOG_FILE.exists():
        return
    cutoff = (now or datetime.now()) - timedelta(days=7)
    try:
        lines = PERSIST_LOG_FILE.read_text(encoding="utf-8", errors="replace").splitlines()
    except OSError:
        return

    kept_lines: list[str] = []
    keep_current = True
    any_header = False

    for raw in lines:
        m = _SESSION_HEADER_RE.match(raw.strip())
        if m:
            any_header = True
            dt = parse_datetime_any(m.group(1).strip())
            keep_current = True if dt is None else (dt.replace(tzinfo=None) >= cutoff)
        if keep_current:
            kept_lines.append(raw)

    if not any_header:
        # Fallback to file mtime if file has no parseable session headers
        try:
            mtime = datetime.fromtimestamp(PERSIST_LOG_FILE.stat().st_mtime)
            if mtime < cutoff:
                PERSIST_LOG_FILE.write_text("", encoding="utf-8")
                return
        except OSError:
            pass
        return

    if len(kept_lines) < len(lines):
        try:
            _ensure_private_dir(PERSIST_LOG_FILE.parent)
            PERSIST_LOG_FILE.write_text("\n".join(kept_lines) + ("\n" if kept_lines else ""), encoding="utf-8")
            os.chmod(PERSIST_LOG_FILE, 0o600)
        except OSError:
            pass


def set_persist_logs(persist: bool, delete_after_7_days: bool | None = None) -> None:
    global _PERSIST, _DELETE_AFTER_7D
    with _LOCK:
        _PERSIST = persist
        if delete_after_7_days is not None:
            _DELETE_AFTER_7D = bool(delete_after_7_days)
        if persist:
            _ensure_private_dir(DATA_DIR)
    if persist and _DELETE_AFTER_7D:
        prune_old_logs(True)


def record_crash_report(exc_type_name: str, tb_text: str) -> None:
    """Persist sanitized unhandled exception metadata for next-launch user prompt."""
    try:
        _ensure_private_dir(CRASH_FILE.parent)
        payload = {
            "code": "CC-CRASH-001",
            "short_name": "UNHANDLED_EXCEPTION",
            "timestamp": datetime.now().isoformat(timespec="seconds"),
            "app": f"{APP_NAME} v{__version__}",
            "platform": f"{platform.system()} {platform.release()} ({platform.machine()})",
            "exception": sanitize_log_text(exc_type_name)[:120],
            "traceback": sanitize_log_text(tb_text)[-2200:],
            "logs": sanitize_log_text(get_recent_log(max_lines=35, max_chars=1800)),
        }
        CRASH_FILE.write_text(json.dumps(payload, indent=2, ensure_ascii=False), encoding="utf-8")
        os.chmod(CRASH_FILE, 0o600)
    except Exception:
        pass


def consume_pending_crash() -> dict[str, str] | None:
    """Read and remove any crash marker written by a previous crashed session."""
    if not CRASH_FILE.exists():
        return None
    try:
        data = json.loads(CRASH_FILE.read_text(encoding="utf-8"))
        CRASH_FILE.unlink(missing_ok=True)
        return data if isinstance(data, dict) else None
    except Exception:
        try:
            CRASH_FILE.unlink(missing_ok=True)
        except OSError:
            pass
        return None


def init_session_log(persist: bool = False, delete_after_7_days: bool = True) -> None:
    """Initialize session log (and persistent log if enabled) + crash hooks."""
    global _PERSIST, _DELETE_AFTER_7D
    _DELETE_AFTER_7D = bool(delete_after_7_days)
    if persist and _DELETE_AFTER_7D:
        prune_old_logs(True)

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
        record_crash_report(getattr(exc_type, "__name__", "Exception"), tb)
        sys.__excepthook__(exc_type, exc_value, exc_tb)

    def _thread_hook(args: threading.ExceptHookArgs) -> None:
        tb = "".join(traceback.format_exception(args.exc_type, args.exc_value, args.exc_traceback))
        log_event("THREAD_ERR", tb.strip())
        record_crash_report(getattr(args.exc_type, "__name__", "ThreadException"), tb)

    sys.excepthook = _sys_hook
    threading.excepthook = _thread_hook


def log_event(category: str, message: str) -> None:
    with _LOCK:
        lang, dfmt, tfmt = _FORMAT_CFG
    now = datetime.now()
    ts = format_time(now, lang, tfmt, with_seconds=True)
    dstr = format_datetime_str(now, lang, dfmt, tfmt, with_seconds=True)
    safe_msg = sanitize_log_text(message)
    line = f"[{dstr if category == 'CRASH' else ts}] [{category}] {safe_msg}"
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
    """Return recent session log lines trimmed and sanitized."""
    with _LOCK:
        lines = list(_BUFFER)[-max_lines:]
    text = sanitize_log_text("\n".join(lines))
    if len(text) > max_chars:
        text = "...\n" + text[-max_chars:]
    return text
