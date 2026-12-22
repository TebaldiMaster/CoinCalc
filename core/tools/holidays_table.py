"""Write src/holidays.txt: weekdays without banking in each market. Needs the `holidays` package (MIT).

Usage: python tools/holidays_table.py. Run it again every year, because governments change dates.
Each line has the market, the year and its dates as MMDD. BR is calculated in calendar.rs.
"""

from datetime import timedelta
from pathlib import Path

import holidays

YEARS = range(2026, 2036)
MARKETS = """AE AR AT AU BE BG CA CH CL CN CO CY CZ DE DK EC EE ES FI FR GB GR HK HR HU ID IE IL IN IT JP KR LI LT LU LV
MT MX MY NL NO NZ PA PE PH PL PT PY RU SA SE SG SI SK SV TH TR TW US UY ZA""".split()
# Region of the financial center, where the national list is incomplete.
REGIONS = {"AU": "NSW", "CA": "ON", "CH": "ZH", "DE": "HE", "ES": "MD", "GB": "ENG", "IN": "MH", "MY": "14", "NZ": "AUK"}

EURO = "AT BE BG CY DE EE ES FI FR GR HR IE IT LT LU LV MT NL PT SI SK".split()


def closed_days(market):
    supported = holidays.country_holidays(market).supported_categories
    calendar = holidays.country_holidays(
        market, subdiv=REGIONS.get(market), years=range(YEARS.start - 1, YEARS.stop + 1), language="en_US",
        categories=[c for c in ("public", "bank", "government") if c in supported])
    days = set(calendar)
    if market in EURO:
        days |= set(holidays.financial_holidays("XECB", years=YEARS))
    # The Moon can move these by a day. A longer deadline is the safe side.
    for day, name in calendar.items():
        if "estimated" in name:
            days |= {day - timedelta(1), day + timedelta(1)}
    weekend = (4, 5) if market in ("IL", "SA") else (5, 6)
    return sorted(d for d in days if d.year in YEARS and d.weekday() not in weekend)


if __name__ == "__main__":
    lines = []
    for market in MARKETS:
        days = closed_days(market)
        lines += [f"{market}{year} " + " ".join(f"{d:%m%d}" for d in days if d.year == year) for year in YEARS]
    path = Path(__file__).parent.parent / "src" / "holidays.txt"
    path.write_text("\n".join(lines) + "\n", encoding="ascii")
    print(f"{len(lines)} lines, {path.stat().st_size} bytes, holidays {holidays.__version__}")
