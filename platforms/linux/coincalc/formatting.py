"""Locale- and user-preference-aware date/time formatting and validation helpers."""

from datetime import date, datetime, timedelta


def resolve_date_style(lang: str, date_format: str = "auto") -> str:
    """Return 'eu' (DD/MM/YYYY), 'us' (MM/DD/YYYY), or 'ymd' (YYYY/MM/DD)."""
    if date_format in ("eu", "us"):
        return date_format
    if lang == "en":
        return "us"
    if lang == "ja":
        return "ymd"
    return "eu"


def resolve_time_style(lang: str, time_format: str = "auto") -> str:
    """Return '24h' or '12h'."""
    if time_format in ("24h", "12h"):
        return time_format
    return "12h" if lang == "en" else "24h"


def get_date_placeholders(lang: str, date_format: str = "auto") -> tuple[str, str, str]:
    """Return 3-segment placeholders matching the active date order."""
    style = resolve_date_style(lang, date_format)
    if style == "us":
        return ("MM", "DD", "YYYY")
    if style == "ymd":
        return ("YYYY", "MM", "DD")
    return ("DD", "MM", "YYYY")


def parse_datetime_any(value: str | int | float | datetime | date | None) -> datetime | None:
    """Parse ISO strings, legacy DD/MM/YYYY HH:MM:SS timestamps, or Unix epochs."""
    if value is None:
        return None
    if isinstance(value, datetime):
        return value
    if isinstance(value, date):
        return datetime(value.year, value.month, value.day)
    if isinstance(value, (int, float)):
        try:
            return datetime.fromtimestamp(float(value))
        except (ValueError, OSError, OverflowError):
            return None
    text = str(value).strip()
    if not text:
        return None
    try:
        return datetime.fromisoformat(text.replace("Z", "+00:00"))
    except ValueError:
        pass
    for fmt in ("%d/%m/%Y %H:%M:%S", "%m/%d/%Y %H:%M:%S", "%Y-%m-%d %H:%M:%S", "%Y-%m-%d"):
        try:
            return datetime.strptime(text, fmt)
        except ValueError:
            continue
    return None


def _to_local_naive(dt: datetime) -> datetime:
    return dt.astimezone().replace(tzinfo=None) if dt.tzinfo is not None else dt


def format_date(value: str | int | float | datetime | date | None, lang: str, date_format: str = "auto") -> str:
    """Format a date according to language & date_format preference."""
    dt = parse_datetime_any(value)
    if dt is None:
        return ""
    dt = _to_local_naive(dt)
    style = resolve_date_style(lang, date_format)
    if style == "us":
        return dt.strftime("%m/%d/%Y")
    if style == "ymd":
        return dt.strftime("%Y/%m/%d")
    return dt.strftime("%d/%m/%Y")


def format_short_date(value: str | int | float | datetime | date | None, lang: str, date_format: str = "auto") -> str:
    """Format day+month concisely according to date_format preference."""
    dt = parse_datetime_any(value)
    if dt is None:
        return ""
    dt = _to_local_naive(dt)
    style = resolve_date_style(lang, date_format)
    return dt.strftime("%m/%d") if style == "us" else (dt.strftime("%m/%d") if style == "ymd" else dt.strftime("%d/%m"))


def format_time(
    value: str | int | float | datetime | date | None,
    lang: str,
    time_format: str = "auto",
    with_seconds: bool = True,
) -> str:
    """Format time in 24h or 12h AM/PM."""
    dt = parse_datetime_any(value)
    if dt is None:
        return ""
    dt = _to_local_naive(dt)
    style = resolve_time_style(lang, time_format)
    if style == "12h":
        return dt.strftime("%I:%M:%S %p" if with_seconds else "%I:%M %p")
    return dt.strftime("%H:%M:%S" if with_seconds else "%H:%M")


def format_datetime_str(
    value: str | int | float | datetime | None,
    lang: str,
    date_format: str = "auto",
    time_format: str = "auto",
    with_seconds: bool = True,
) -> str:
    """Format date + time cleanly; returns raw string if unparseable."""
    dt = parse_datetime_any(value)
    if dt is None:
        return str(value or "")
    return f"{format_date(dt, lang, date_format)} {format_time(dt, lang, time_format, with_seconds=with_seconds)}"


def format_history_label(
    ts: int,
    period: str,
    lang: str,
    date_format: str = "auto",
    time_format: str = "auto",
    span_days: int | None = None,
) -> str:
    """Format chart axis / tooltip timestamp dynamically using active preferences."""
    dt = parse_datetime_any(ts)
    if dt is None:
        return ""
    if period == "hour" or (period == "custom" and span_days is not None and span_days <= 2):
        return format_time(dt, lang, time_format, with_seconds=False)
    if period in ("day", "week") or (period == "custom" and span_days is not None and span_days <= 14):
        return f"{format_short_date(dt, lang, date_format)} {format_time(dt, lang, time_format, with_seconds=False)}"
    return format_date(dt, lang, date_format)


def default_custom_dates() -> tuple[str, str]:
    """Return default (90-days-ago, today) ISO YYYY-MM-DD pair."""
    today = date.today()
    start = today - timedelta(days=90)
    return start.isoformat(), today.isoformat()


def split_iso_to_parts(iso_str: str, lang: str, date_format: str = "auto") -> tuple[str, str, str]:
    """Split YYYY-MM-DD into ordered 3 fields matching active date format."""
    try:
        d = date.fromisoformat(iso_str.strip())
    except ValueError:
        return ("", "", "")
    style = resolve_date_style(lang, date_format)
    dd, mm, yyyy = f"{d.day:02d}", f"{d.month:02d}", f"{d.year:04d}"
    if style == "us":
        return (mm, dd, yyyy)
    if style == "ymd":
        return (yyyy, mm, dd)
    return (dd, mm, yyyy)


def parts_to_iso(p1: str, p2: str, p3: str, lang: str, date_format: str = "auto") -> str | None:
    """Convert 3 displayed segments back into validated ISO YYYY-MM-DD."""
    a, b, c = p1.strip(), p2.strip(), p3.strip()
    if not (a.isdigit() and b.isdigit() and c.isdigit()):
        return None
    style = resolve_date_style(lang, date_format)
    try:
        if style == "us":
            mm, dd, yyyy = int(a), int(b), int(c)
        elif style == "ymd":
            yyyy, mm, dd = int(a), int(b), int(c)
        else:
            dd, mm, yyyy = int(a), int(b), int(c)
        if yyyy < 1970 or yyyy > 2100:
            return None
        return date(yyyy, mm, dd).isoformat()
    except ValueError:
        return None


def validate_custom_date_range(start_iso: str, end_iso: str) -> tuple[bool, date | None, date | None, str]:
    """Validate strict Start Date < End Date; return (ok, start, end, error_key)."""
    try:
        s_dt = date.fromisoformat((start_iso or "").strip())
        e_dt = date.fromisoformat((end_iso or "").strip())
    except ValueError:
        return (False, None, None, "custom_date_invalid")
    if s_dt >= e_dt:
        return (False, s_dt, e_dt, "custom_date_inverted")
    if e_dt > date.today():
        return (False, s_dt, e_dt, "custom_date_future")
    return (True, s_dt, e_dt, "")
