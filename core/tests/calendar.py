"""Compare the local dates of the core with the system time zone database, 2026 to 2030."""

import ctypes
from datetime import date, datetime, timedelta, timezone
import sys
from zoneinfo import ZoneInfo

ZONES = {
    "AE": "Asia/Dubai", "AR": "America/Argentina/Buenos_Aires", "AT": "Europe/Vienna", "AU": "Australia/Sydney",
    "BE": "Europe/Brussels", "BG": "Europe/Sofia", "BR": "America/Sao_Paulo", "CA": "America/Toronto",
    "CH": "Europe/Zurich", "CL": "America/Santiago", "CN": "Asia/Shanghai", "CO": "America/Bogota",
    "CY": "Asia/Nicosia", "CZ": "Europe/Prague", "DE": "Europe/Berlin", "DK": "Europe/Copenhagen",
    "EC": "America/Guayaquil", "EE": "Europe/Tallinn", "ES": "Europe/Madrid", "EU": "Europe/Berlin",
    "FI": "Europe/Helsinki", "FR": "Europe/Paris", "GB": "Europe/London", "GR": "Europe/Athens",
    "HK": "Asia/Hong_Kong", "HR": "Europe/Zagreb", "HU": "Europe/Budapest", "ID": "Asia/Jakarta",
    "IE": "Europe/Dublin", "IL": "Asia/Jerusalem", "IN": "Asia/Kolkata", "IT": "Europe/Rome", "JP": "Asia/Tokyo",
    "KR": "Asia/Seoul", "LI": "Europe/Vaduz", "LT": "Europe/Vilnius", "LU": "Europe/Luxembourg",
    "LV": "Europe/Riga", "MT": "Europe/Malta", "MX": "America/Mexico_City", "MY": "Asia/Kuala_Lumpur",
    "NL": "Europe/Amsterdam", "NO": "Europe/Oslo", "NZ": "Pacific/Auckland", "PA": "America/Panama",
    "PE": "America/Lima", "PH": "Asia/Manila", "PL": "Europe/Warsaw", "PT": "Europe/Lisbon",
    "PY": "America/Asuncion", "RU": "Europe/Moscow", "SA": "Asia/Riyadh", "SE": "Europe/Stockholm",
    "SG": "Asia/Singapore", "SI": "Europe/Ljubljana", "SK": "Europe/Bratislava", "SV": "America/El_Salvador",
    "TH": "Asia/Bangkok", "TR": "Europe/Istanbul", "TW": "Asia/Taipei", "US": "America/New_York",
    "UY": "America/Montevideo", "ZA": "Africa/Johannesburg",
}
core = ctypes.CDLL(sys.argv[1]).cc_v1_run
core.argtypes = [ctypes.c_uint32, ctypes.c_char_p, ctypes.c_size_t, ctypes.c_void_p, ctypes.c_size_t]
output = ctypes.create_string_buffer(1024)


def in_force(market, day, now):
    request = (f"1\n1\t1\t2\tUSD\tEUR\ntax\tt\t\tprincipal_only\t\t\nterm\tt\t1\t{day}\t\t\n"
               f"terms\t{market}\t{now:%Y-%m-%dT%H:%M}\t3").encode()
    size = core(12, request, len(request), output, len(output))
    assert size > 0, (size, request)
    return b"\ntax\tt\t1\t" in output.value


failures = {}
for market, zone in ZONES.items():
    for offset in range(5 * 365):
        day = date(2026, 1, 1) + timedelta(offset)
        # First instant of the day, also where the clock skips midnight.
        start = datetime(day.year, day.month, day.day, tzinfo=ZoneInfo(zone)).astimezone(timezone.utc)
        if in_force(market, day, start - timedelta(minutes=1)) or not in_force(market, day, start):
            failures.setdefault(market, []).append(str(day))
for market, days in failures.items():
    print(market, len(days), days[:4])
if failures:
    sys.exit(1)
print(f"{len(ZONES)} markets match the time zone database, {5 * 365} days each")
