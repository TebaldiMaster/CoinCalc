"""Currency exchange rate and historical data providers."""

from concurrent.futures import ThreadPoolExecutor, as_completed
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
import json
import math
from typing import Any
import urllib.error
import urllib.parse
import urllib.request

from .currencies import CURRENCIES, get_currency, is_crypto
from .logger import log_event
from .formatting import validate_custom_date_range
from .taxes import add_fee_tax

USER_AGENT = "CoinCalc/0.5.3 (Zorin OS; +https://github.com/TebaldiMaster)"
TIMEOUT = 10
MAX_RESPONSE_BYTES = 2 * 1024 * 1024


@dataclass(frozen=True)
class ProviderInfo:
    id: str
    name: str
    supported_periods: frozenset[str]
    supports_tax_option: bool = False


PROVIDERS: list[ProviderInfo] = [
    ProviderInfo("wise", "Wise", frozenset(), supports_tax_option=True),
    ProviderInfo("yahoo", "Yahoo Finance", frozenset({"hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "custom"})),
    ProviderInfo("awesome", "AwesomeAPI", frozenset({"week", "15d", "month", "3m", "6m", "year"})),
    ProviderInfo("frankfurter", "Frankfurter (BCE)", frozenset({"week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "custom"})),
    ProviderInfo("bcb", "Banco Central do Brasil (PTAX)", frozenset({"week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "30y", "custom"})),
    ProviderInfo("boc", "Bank of Canada", frozenset({"week", "15d", "month", "3m", "6m", "year", "decade", "custom"})),
    ProviderInfo("erapi", "ExchangeRate-API", frozenset()),
]

CRYPTO_PROVIDERS: list[ProviderInfo] = [
    ProviderInfo("coingecko", "CoinGecko", frozenset({"hour", "day", "week", "15d", "month", "3m", "6m", "year"})),
    ProviderInfo("binance", "Binance", frozenset({"hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "custom"})),
    ProviderInfo("kraken", "Kraken", frozenset({"hour", "day", "week", "15d", "month", "3m", "6m", "year"})),
    ProviderInfo("yahoo_crypto", "Yahoo Finance (Crypto)", frozenset({"hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "custom"})),
]

PROVIDER_MAP: dict[str, ProviderInfo] = {p.id: p for p in (*PROVIDERS, *CRYPTO_PROVIDERS)}

PERIOD_DAYS = {
    "hour": 1,
    "day": 1,
    "week": 7,
    "15d": 15,
    "month": 30,
    "3m": 90,
    "6m": 180,
    "year": 365,
    "decade": 3650,
    "15y": 5475,
    "20y": 7300,
    "30y": 10950,
}


ORDERED_PERIODS = ["hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "30y", "custom"]


def supported_periods_for_category(has_crypto: bool) -> frozenset[str]:
    """Return the union of all chart periods supported by providers in this category."""
    group = CRYPTO_PROVIDERS if has_crypto else PROVIDERS
    merged: set[str] = set()
    for p in group:
        merged.update(p.supported_periods)
    return frozenset(merged)


def nearest_periods_from(period: str, ordered: list[str] | None = None) -> list[str]:
    """Return non-custom periods sorted outward by alternating distance (next, prev) from period."""
    seq = [p for p in (ordered or ORDERED_PERIODS) if p != "custom"]
    if period not in seq:
        return list(seq)
    idx = seq.index(period)
    out: list[str] = []
    for dist in range(1, len(seq)):
        if idx + dist < len(seq):
            out.append(seq[idx + dist])
        if idx - dist >= 0:
            out.append(seq[idx - dist])
    return out


def effective_chart_source(source: str, has_crypto: bool) -> str:
    """Resolve effective chart provider while preserving Wise default chart bridge."""
    info = PROVIDER_MAP.get(source)
    if not info or not info.supported_periods:
        return "coingecko" if has_crypto else "yahoo"
    return source


def resolve_chart_cascade(
    preferred_source: str,
    requested_period: str,
    has_crypto: bool,
    base: str,
    target: str,
    custom_start: str = "",
    custom_end: str = "",
    user_selected_period: bool = False,
    fetcher: Any = None,
) -> tuple[list["HistoryPoint"], str, str, str | None]:
    """Resolve chart history in Automatic mode with full period+source fallback cascade.

    Order:
    - If user explicitly selected a period (e.g. 30y) unsupported/failing on preferred_source:
      try alternate providers supporting requested_period first.
    - Otherwise (or if direct cross-provider lookup failed):
      (1) 'year' on preferred_source -> (2) nearest supported periods on preferred_source ->
      (3) alternate providers starting at 'year' then nearest supported periods.
    """
    fetch_fn = fetcher or fetch_history
    from .native_core import run

    attempts = run(7, preferred_source, requested_period, int(has_crypto), int(user_selected_period))
    last_err: str | None = None
    for attempt in attempts.splitlines() if attempts is not None else ():
        source, period = attempt.split("\t", maxsplit=1)
        try:
            points = fetch_fn(source, base, target, period, custom_start=custom_start, custom_end=custom_end)
            if len(points) >= 2:
                return points, source, period, None
        except Exception as exc:
            last_err = str(exc)

    if last_err is None:
        last_err = f"No chart history available for {base}->{target} ({requested_period}) on {preferred_source}"
    return [], preferred_source, requested_period, last_err


@dataclass
class QuoteResult:
    base: str
    rates: dict[str, float]
    updated_at: str
    wise_fees: dict[str, dict[str, float]] | None = None  # target -> {"fee": x, "received": y, "send": z}
    from_cache: bool = False


@dataclass
class HistoryPoint:
    timestamp: int
    label: str
    value: float


def _http_get(url: str, accept: str = "application/json") -> str:
    parsed = urllib.parse.urlparse(url)
    if parsed.scheme != "https" or not parsed.netloc:
        raise ValueError("Only HTTPS URLs are allowed")
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT, "Accept": accept})
    with urllib.request.urlopen(req, timeout=TIMEOUT) as resp:
        final_parsed = urllib.parse.urlparse(resp.geturl())
        if final_parsed.scheme != "https":
            raise ValueError("Unsafe non-HTTPS redirect")
        raw = resp.read(MAX_RESPONSE_BYTES + 1)
        if len(raw) > MAX_RESPONSE_BYTES:
            raise ValueError("Response payload exceeds 2 MB limit")
        return raw.decode("utf-8")


def _http_get_json(url: str) -> Any:
    return json.loads(_http_get(url))


def fetch_wise_rates(base: str, targets: list[str], send_amount: float, share_amount: bool) -> QuoteResult:
    # The typed amount leaves the device only when the caller allows it.
    amount = send_amount if share_amount and send_amount > 0 else 1000.0
    rates: dict[str, float] = {base: 1.0}
    wise_fees: dict[str, dict[str, float]] = {}
    failure: Exception = ValueError("Wise did not return quotes for selected currencies")

    def _query_wise(tgt: str, query_amt: float) -> dict[str, Any] | None:
        url = (
            f"https://api.wise.com/v4/comparisons/"
            f"?sourceCurrency={urllib.parse.quote(base)}"
            f"&targetCurrency={urllib.parse.quote(tgt)}"
            f"&sendAmount={query_amt}"
        )
        data = _http_get_json(url)
        wise_provider = next(
            (p for p in data.get("providers", []) if p.get("alias") == "wise"),
            None,
        )
        if not wise_provider or not wise_provider.get("quotes"):
            return None
        return wise_provider["quotes"][0]

    for tgt in targets:
        if tgt == base:
            continue
        q = None
        used_amt = amount
        try:
            q = _query_wise(tgt, amount)
        except Exception as exc:
            q = None
            failure = exc
        if q is None and amount != 1000.0:
            try:
                q = _query_wise(tgt, 1000.0)
                used_amt = 1000.0
            except Exception:
                q = None
        if q is None:
            continue
        rate = float(q["rate"])
        rates[tgt] = rate
        fee = float(q.get("fee") or 0.0)
        received = float(q.get("receivedAmount") or (max(0.0, used_amt - fee) * rate))
        fee, received = add_fee_tax(base, fee, received, rate)
        eff_rate = (received / used_amt) if used_amt > 0 else rate
        fee_pct = max(0.0, (1.0 - (eff_rate / rate)) * 100.0) if rate > 0 else 0.0
        scaled_fee = fee if used_amt == amount else (fee * (amount / used_amt) if used_amt > 0 else 0.0)
        wise_fees[tgt] = {
            "fee": scaled_fee,
            "fee_pct": fee_pct,
            "received": received,
            "send": used_amt,
            "effective_rate": eff_rate,
        }

    if len(rates) <= 1 and any(t != base for t in targets):
        raise failure

    return QuoteResult(
        base=base,
        rates=rates,
        updated_at=datetime.now().isoformat(timespec="seconds"),
        wise_fees=wise_fees,
    )


def fetch_erapi_rates(base: str) -> QuoteResult:
    url = f"https://open.er-api.com/v6/latest/{urllib.parse.quote(base)}"
    data = _http_get_json(url)
    if data.get("result") != "success":
        raise ValueError("ER-API returned error")
    rates = {k: float(v) for k, v in data.get("rates", {}).items()}
    rates[base] = 1.0
    return QuoteResult(
        base=base,
        rates=rates,
        updated_at=datetime.now().isoformat(timespec="seconds"),
    )


def fetch_frankfurter_rates(base: str) -> QuoteResult:
    url = f"https://api.frankfurter.app/latest?from={urllib.parse.quote(base)}"
    data = _http_get_json(url)
    rates = {k: float(v) for k, v in data.get("rates", {}).items()}
    rates[base] = 1.0
    return QuoteResult(
        base=base,
        rates=rates,
        updated_at=datetime.now().isoformat(timespec="seconds"),
    )


def fetch_yahoo_rates(base: str, targets: list[str]) -> QuoteResult:
    rates: dict[str, float] = {base: 1.0}
    for tgt in targets:
        if tgt == base:
            continue
        symbol = f"{base}{tgt}=X"
        url = f"https://query1.finance.yahoo.com/v8/finance/chart/{urllib.parse.quote(symbol)}?range=1d&interval=15m"
        data = _http_get_json(url)
        result = (data.get("chart") or {}).get("result") or []
        if not result:
            continue
        meta = result[0].get("meta", {})
        price = meta.get("regularMarketPrice")
        if price is None:
            closes = [c for c in result[0].get("indicators", {}).get("quote", [{}])[0].get("close", []) if c is not None]
            if closes:
                price = closes[-1]
        if price is not None:
            rates[tgt] = float(price)

    if len(rates) <= 1 and any(t != base for t in targets):
        raise ValueError("Yahoo Finance returned no quotes")

    return QuoteResult(
        base=base,
        rates=rates,
        updated_at=datetime.now().isoformat(timespec="seconds"),
    )


def fetch_awesome_rates(base: str, targets: list[str]) -> QuoteResult:
    # AwesomeAPI excels at pairs with BRL/USD/EUR; cross via BRL if direct pair fails
    rates: dict[str, float] = {base: 1.0}
    needed = [t for t in targets if t != base]
    if not needed:
        return QuoteResult(base=base, rates=rates, updated_at=datetime.now().isoformat(timespec="seconds"))

    pairs = [f"{base}-{t}" for t in needed]
    url = f"https://economia.awesomeapi.com.br/json/last/{','.join(pairs)}"
    try:
        data = _http_get_json(url)
        for t in needed:
            key = f"{base}{t}"
            if key in data:
                rates[t] = float(data[key]["bid"])
    except urllib.error.HTTPError:
        data = {}

    missing = [t for t in needed if t not in rates]
    if missing:
        # Cross via BRL
        cross_codes = set(missing) | ({base} if base != "BRL" else set())
        cross_pairs = [f"{c}-BRL" for c in cross_codes if c != "BRL"]
        if cross_pairs:
            cdata = _http_get_json(f"https://economia.awesomeapi.com.br/json/last/{','.join(cross_pairs)}")
            brl_per: dict[str, float] = {"BRL": 1.0}
            for c in cross_codes:
                k = f"{c}BRL"
                if k in cdata:
                    brl_per[c] = float(cdata[k]["bid"])
            if base in brl_per:
                for t in missing:
                    if t in brl_per and brl_per[t] > 0:
                        rates[t] = brl_per[base] / brl_per[t]

    if len(rates) <= 1 and needed:
        raise ValueError("AwesomeAPI returned no quotes")

    return QuoteResult(
        base=base,
        rates=rates,
        updated_at=datetime.now().isoformat(timespec="seconds"),
    )


def _bcb_url(currency: str, start_dt: datetime, end_dt: datetime, top: int = 50, select_fields: str = "") -> str:
    di = start_dt.strftime("%m-%d-%Y")
    df = end_dt.strftime("%m-%d-%Y")
    sel = f"&%24select={urllib.parse.quote(select_fields, safe=',')}" if select_fields else ""
    return (
        "https://olinda.bcb.gov.br/olinda/servico/PTAX/versao/v1/odata/"
        "CotacaoMoedaPeriodo(moeda=@moeda,dataInicial=@dataInicial,dataFinalCotacao=@dataFinalCotacao)"
        f"?@moeda='{urllib.parse.quote(currency)}'&@dataInicial='{di}'&@dataFinalCotacao='{df}'"
        f"&%24top={top}{sel}&%24format=json"
    )


def _fetch_bcb_brl_rate(currency: str) -> float | None:
    if currency == "BRL":
        return 1.0
    end_dt = datetime.now()
    start_dt = end_dt - timedelta(days=10)
    data = _http_get_json(_bcb_url(currency, start_dt, end_dt, top=50))
    vals = data.get("value") or []
    if not vals:
        return None
    return float(vals[-1]["cotacaoVenda"])


def fetch_bcb_rates(base: str, targets: list[str]) -> QuoteResult:
    needed = set(targets) | {base}
    brl_per: dict[str, float] = {"BRL": 1.0}
    for code in needed:
        if code == "BRL":
            continue
        r = _fetch_bcb_brl_rate(code)
        if r is not None:
            brl_per[code] = r

    if base not in brl_per:
        raise ValueError(f"BCB PTAX does not support {base}")

    rates: dict[str, float] = {base: 1.0}
    for t in targets:
        if t in brl_per and brl_per[t] > 0:
            rates[t] = brl_per[base] / brl_per[t]

    return QuoteResult(
        base=base,
        rates=rates,
        updated_at=datetime.now().isoformat(timespec="seconds"),
    )


def fetch_official_ptax(base: str, day: str = "") -> QuoteResult:
    """Latest closing PTAX, or the one in force on `day`, with the time published by the Central Bank.

    `rates` holds BRL per USD. For another `base`, it also holds the currencies per USD from the table
    of the same day. The table can come out later than the closing, so a previous day may be used.
    """
    end = datetime.fromisoformat(day) if day else datetime.now()
    url = _bcb_url("USD", end - timedelta(days=10), end).replace(
        "&%24top=50", "&%24filter=tipoBoletim%20eq%20'Fechamento'")
    rows = sorted(_http_get_json(url)["value"], key=lambda v: v["dataHoraCotacao"], reverse=True)
    for row in rows[:3]:
        date, usd = row["dataHoraCotacao"][:19], float(row["cotacaoVenda"])
        if base == "USD":
            return QuoteResult("USD", {"BRL": usd}, date)
        try:
            table = _http_get(f"https://www4.bcb.gov.br/Download/fechamento/{date[:10].replace('-', '')}.csv",
                              accept="text/csv, */*")  # the server rejects requests for JSON here
            rates = {}
            for line in table.splitlines():
                # Type A is quoted per USD, type B is USD per unit. Both sides match the selling rate in BRL.
                _, _, kind, code, _, _, buy, sell = line.replace(",", ".").split(";")
                per_usd = float(buy) if kind == "A" else 1 / float(sell)
                if per_usd > 0:
                    rates[code] = per_usd
            return QuoteResult("USD", {**rates, "BRL": usd}, date)
        except (OSError, ValueError, ZeroDivisionError) as exc:
            log_event("PTAX_TABLE_ERR", f"{date[:10]} {exc}")
    raise ValueError("No closing PTAX available")


def fetch_day_rates(source: str, base: str, targets: list[str], day: str, auto_fallback: bool,
                    ecb: bool = False) -> dict[str, tuple[float, str, str]]:
    """The rate, its date and its source for each target on `day`, or on the last day with a quote before it.
    Targets without a quote are left out. `ecb` starts with the table of the European Central Bank."""
    end = datetime.fromisoformat(day)
    # More than 21 days, for Yahoo to answer with one quote per day, also for old dates.
    start = (end - timedelta(days=25)).strftime("%Y-%m-%d")
    oldest = (end - timedelta(days=10)).strftime("%Y-%m-%d")
    sources = dict.fromkeys((["frankfurter"] if ecb else []) + [source] +
                            (["frankfurter", "yahoo"] if auto_fallback else []))
    found: dict[str, tuple[float, str, str]] = {}
    failure = None
    for name in sources:
        if "custom" not in PROVIDER_MAP[name].supported_periods:
            continue
        for target in targets:
            if target in found or target == base:
                continue
            try:
                points = fetch_history(name, base, target, "custom", start, day)
            except (OSError, ValueError, KeyError) as exc:
                log_event("DAY_RATE_ERR", f"{name} {base}->{target} {day} {exc}")
                failure = exc
                continue
            for point in reversed(points):
                # Yahoo dates a day by its start in London. The others use the local date.
                date = (datetime.fromtimestamp(point.timestamp + 7200, timezone.utc) if name == "yahoo"
                        else datetime.fromtimestamp(point.timestamp)).strftime("%Y-%m-%d")
                if date <= day:
                    if date >= oldest:
                        found[target] = (point.value, date, name)
                    break
    if failure and not found:
        raise failure
    return found


def fetch_boc_rates(base: str, targets: list[str]) -> QuoteResult:
    url = "https://www.bankofcanada.ca/valet/observations/group/FX_RATES_DAILY/json?recent=1"
    data = _http_get_json(url)
    obs = data.get("observations") or []
    cad_per: dict[str, float] = {"CAD": 1.0}
    for row in obs:
        for k, v in row.items():
            if k.startswith("FX") and k.endswith("CAD") and isinstance(v, dict) and v.get("v"):
                code = k[2:-3]
                cad_per[code] = float(v["v"])

    if base not in cad_per:
        raise ValueError(f"Bank of Canada does not support {base}")

    rates: dict[str, float] = {base: 1.0}
    for t in targets:
        if t in cad_per and cad_per[t] > 0:
            rates[t] = cad_per[base] / cad_per[t]

    return QuoteResult(
        base=base,
        rates=rates,
        updated_at=datetime.now().isoformat(timespec="seconds"),
    )


def fetch_rates(source: str, base: str, targets: list[str], send_amount: float = 1000.0, share_amount: bool = False) -> QuoteResult:
    if source == "wise":
        return fetch_wise_rates(base, targets, send_amount, share_amount)
    if source == "yahoo":
        return fetch_yahoo_rates(base, targets)
    if source == "awesome":
        return fetch_awesome_rates(base, targets)
    if source == "frankfurter":
        return fetch_frankfurter_rates(base)
    if source == "bcb":
        return fetch_bcb_rates(base, targets)
    if source == "boc":
        return fetch_boc_rates(base, targets)
    if source == "erapi":
        return fetch_erapi_rates(base)
    raise ValueError(f"Unknown source: {source}")


def _fetch_crypto_usd_prices(crypto_source: str, crypto_codes: list[str]) -> dict[str, float]:
    """Return USD price for 1 unit of each requested crypto code."""
    if not crypto_codes:
        return {}
    prices: dict[str, float] = {}
    failure: Exception | None = None

    if crypto_source == "coingecko":
        ids = [get_currency(c).coingecko_id for c in crypto_codes if get_currency(c).coingecko_id]
        if ids:
            url = f"https://api.coingecko.com/api/v3/simple/price?ids={','.join(ids)}&vs_currencies=usd"
            data = _http_get_json(url)
            for c in crypto_codes:
                cg_id = get_currency(c).coingecko_id
                if cg_id in data and "usd" in data[cg_id]:
                    prices[c] = float(data[cg_id]["usd"])

    elif crypto_source == "binance":
        for c in crypto_codes:
            if c in ("USDT", "USDC"):
                prices[c] = 1.0
                continue
            sym = f"{c}USDT"
            try:
                data = _http_get_json(f"https://api.binance.com/api/v3/ticker/price?symbol={sym}")
                if "price" in data:
                    prices[c] = float(data["price"])
            except Exception as exc:
                failure = exc

    elif crypto_source == "kraken":
        pair_map = {
            "BTC": "XBTUSD", "ETH": "ETHUSD", "SOL": "SOLUSD", "XRP": "XRPUSD",
            "ADA": "ADAUSD", "LTC": "LTCUSD", "LINK": "LINKUSD", "USDT": "USDTZUSD",
            "USDC": "USDCUSD", "DAI": "DAIUSD",
        }
        for c in crypto_codes:
            if c not in pair_map:
                continue
            try:
                data = _http_get_json(f"https://api.kraken.com/0/public/Ticker?pair={pair_map[c]}")
                res = data.get("result") or {}
                if res:
                    first_val = next(iter(res.values()))
                    prices[c] = float(first_val["c"][0])
            except Exception as exc:
                failure = exc

    elif crypto_source == "yahoo_crypto":
        for c in crypto_codes:
            try:
                url = f"https://query1.finance.yahoo.com/v8/finance/chart/{c}-USD?range=1d&interval=15m"
                data = _http_get_json(url)
                res = (data.get("chart") or {}).get("result") or []
                if res:
                    price = res[0].get("meta", {}).get("regularMarketPrice")
                    if price is not None:
                        prices[c] = float(price)
            except Exception as exc:
                failure = exc

    if failure and not prices:
        raise failure
    return prices


def fetch_combined_rates(
    fiat_source: str,
    crypto_source: str,
    currencies: list[str],
    active_code: str,
    send_amount: float = 1000.0,
    share_amount: bool = False,
    auto_fallback: bool = True,
) -> tuple[QuoteResult, str, str]:
    """Fetch fiat and crypto rates simultaneously; optionally fall back to compatible sources."""
    fiat_codes = [c for c in currencies if not is_crypto(c)]
    crypto_codes = [c for c in currencies if is_crypto(c)]

    used_fiat = fiat_source
    used_crypto = crypto_source

    if not crypto_codes:
        targets = [c for c in fiat_codes if c != active_code]
        fiat_candidates = [fiat_source] + ([s for s in ("erapi", "yahoo", "frankfurter") if s != fiat_source] if auto_fallback else [])
        last_err: Exception | None = None
        for cand in fiat_candidates:
            try:
                res = fetch_rates(cand, active_code, targets, send_amount=send_amount, share_amount=share_amount)
                if all(c in res.rates for c in currencies):
                    return res, cand, used_crypto
                if not auto_fallback:
                    return res, cand, used_crypto
            except Exception as exc:
                last_err = exc
        if last_err:
            raise last_err
        raise ValueError("Unable to fetch fiat rates")

    fiat_base = active_code if not is_crypto(active_code) else "USD"
    fiat_targets = list({*fiat_codes, "USD"} - {fiat_base})
    fiat_candidates = [fiat_source] + ([s for s in ("erapi", "yahoo", "frankfurter") if s != fiat_source] if auto_fallback else [])
    fiat_res: QuoteResult | None = None
    last_fiat_err: Exception | None = None
    for cand in fiat_candidates:
        try:
            r = fetch_rates(cand, fiat_base, fiat_targets, send_amount=send_amount, share_amount=share_amount)
            if all(fc in r.rates for fc in fiat_codes) and ("USD" in r.rates or fiat_base == "USD"):
                fiat_res = r
                used_fiat = cand
                break
            if not auto_fallback:
                fiat_res = r
                used_fiat = cand
                break
        except Exception as exc:
            last_fiat_err = exc
    if fiat_res is None:
        raise last_fiat_err or ValueError("Unable to fetch fiat rates")

    usd_per_fiat_base = fiat_res.rates.get("USD", 1.0) if fiat_base != "USD" else 1.0
    usd_per_currency: dict[str, float] = {}
    for fc in fiat_codes:
        r = fiat_res.rates.get(fc)
        if r and r > 0:
            usd_per_currency[fc] = usd_per_fiat_base / r
    usd_per_currency["USD"] = 1.0

    crypto_candidates = [crypto_source] + ([s for s in ("coingecko", "binance", "yahoo_crypto", "kraken") if s != crypto_source] if auto_fallback else [])
    crypto_usd: dict[str, float] = {}
    crypto_err: Exception | None = None
    for ccand in crypto_candidates:
        try:
            c_prices = _fetch_crypto_usd_prices(ccand, crypto_codes)
        except Exception as exc:
            crypto_err = exc
            continue
        if len(c_prices) > len(crypto_usd):
            crypto_usd = c_prices
            used_crypto = ccand
        if all(c in crypto_usd for c in crypto_codes):
            break
    if not crypto_usd:
        raise crypto_err or ValueError("Unable to fetch crypto prices")

    usd_per_currency.update(crypto_usd)

    if active_code not in usd_per_currency or usd_per_currency[active_code] <= 0:
        raise ValueError(f"No rate available for active currency {active_code}")

    active_usd = usd_per_currency[active_code]
    combined_rates: dict[str, float] = {active_code: 1.0}
    for c in currencies:
        if c in usd_per_currency and usd_per_currency[c] > 0:
            combined_rates[c] = active_usd / usd_per_currency[c]

    return (
        QuoteResult(
            base=active_code,
            rates=combined_rates,
            updated_at=fiat_res.updated_at,
            wise_fees=fiat_res.wise_fees,
        ),
        used_fiat,
        used_crypto,
    )


def _resolve_history_window(
    period: str,
    custom_start: str = "",
    custom_end: str = "",
) -> tuple[datetime, datetime, int]:
    """Compute (start_dt, end_dt, span_days) with strict custom range validation."""
    if period == "custom":
        ok, s_d, e_d, err_key = validate_custom_date_range(custom_start, custom_end)
        if not ok or s_d is None or e_d is None:
            raise ValueError(err_key or "Invalid custom date range")
        start_dt = datetime(s_d.year, s_d.month, s_d.day, 0, 0, 0)
        end_dt = datetime(e_d.year, e_d.month, e_d.day, 23, 59, 59)
        return start_dt, end_dt, max(1, (e_d - s_d).days)
    end_dt = datetime.now()
    days = PERIOD_DAYS.get(period, 7)
    return end_dt - timedelta(days=days), end_dt, days


def _yahoo_chart_url(sym: str, period: str, start_dt: datetime, end_dt: datetime, span_days: int) -> str:
    fixed = {
        "hour": ("2d", "1m"),
        "day": ("2d", "15m"),
        "week": ("5d", "1h"),
        "month": ("1mo", "1d"),
        "3m": ("3mo", "1d"),
        "6m": ("6mo", "1d"),
        "year": ("1y", "1d"),
        "decade": ("10y", "1wk"),
    }
    if period in fixed:
        rng, iv = fixed[period]
        return f"https://query1.finance.yahoo.com/v8/finance/chart/{urllib.parse.quote(sym)}?range={rng}&interval={iv}"
    iv = "15m" if span_days <= 2 else ("1h" if span_days <= 21 else ("1d" if span_days <= 365 else ("1wk" if span_days <= 3650 else "1mo")))
    p1 = int(start_dt.timestamp())
    p2 = int(end_dt.timestamp())
    return f"https://query1.finance.yahoo.com/v8/finance/chart/{urllib.parse.quote(sym)}?period1={p1}&period2={p2}&interval={iv}"


def fetch_history(
    source: str,
    base: str,
    target: str,
    period: str,
    custom_start: str = "",
    custom_end: str = "",
) -> list[HistoryPoint]:
    info = PROVIDER_MAP.get(source)
    if not info or period not in info.supported_periods:
        return []
    if base == target:
        return []

    start_dt, end_dt, span_days = _resolve_history_window(period, custom_start, custom_end)

    if source == "yahoo":
        symbol = f"{base}{target}=X"
        url = _yahoo_chart_url(symbol, period, start_dt, end_dt, span_days)
        data = _http_get_json(url)
        res = (data.get("chart") or {}).get("result") or []
        if not res:
            return []
        timestamps = res[0].get("timestamp") or []
        closes = res[0].get("indicators", {}).get("quote", [{}])[0].get("close") or []
        valid = [
            (int(ts), float(val))
            for ts, val in zip(timestamps, closes)
            if val is not None and math.isfinite(float(val)) and float(val) > 0
        ]
        if not valid:
            return []
        ref_ts = valid[-1][0]
        cutoff = (ref_ts - 3600) if period == "hour" else ((ref_ts - 86400) if period == "day" else 0)
        filtered = [(ts, val) for ts, val in valid if ts >= cutoff]
        if len(filtered) < 2 and len(valid) >= 2:
            filtered = valid[-min(len(valid), 12):]
        return [
            HistoryPoint(ts, datetime.fromtimestamp(ts).strftime("%Y-%m-%d %H:%M"), val)
            for ts, val in filtered
        ]

    if source == "awesome":
        days = PERIOD_DAYS[period]
        url = f"https://economia.awesomeapi.com.br/json/daily/{urllib.parse.quote(base)}-{urllib.parse.quote(target)}/{days}"
        data = _http_get_json(url)
        if not isinstance(data, list):
            return []
        points = []
        for item in reversed(data):
            ts = int(item["timestamp"])
            lbl = datetime.fromtimestamp(ts).strftime("%Y-%m-%d %H:%M")
            points.append(HistoryPoint(ts, lbl, float(item["bid"])))
        return points

    if source == "frankfurter":
        url = (
            f"https://api.frankfurter.app/{start_dt.strftime('%Y-%m-%d')}..{end_dt.strftime('%Y-%m-%d')}"
            f"?from={urllib.parse.quote(base)}&to={urllib.parse.quote(target)}"
        )
        data = _http_get_json(url)
        rates_map = data.get("rates") or {}
        points = []
        for d_str in sorted(rates_map.keys()):
            val = rates_map[d_str].get(target)
            if val is not None:
                dt = datetime.strptime(d_str, "%Y-%m-%d")
                points.append(HistoryPoint(int(dt.timestamp()), dt.strftime("%Y-%m-%d %H:%M"), float(val)))
        return points

    if source == "bcb":
        def _bcb_series(code: str) -> dict[str, float]:
            if code == "BRL":
                return {}
            # Slice multi-decade windows into <= 10-year requests with $select so every chunk stays < 2 MB
            by_day: dict[str, float] = {}
            chunk_end = end_dt
            while chunk_end >= start_dt:
                chunk_start = max(start_dt, chunk_end - timedelta(days=3650))
                res = _http_get_json(
                    _bcb_url(code, chunk_start, chunk_end, top=15000, select_fields="cotacaoVenda,dataHoraCotacao")
                ).get("value") or []
                for row in res:
                    day = row["dataHoraCotacao"][:10]
                    by_day[day] = float(row["cotacaoVenda"])
                if chunk_start <= start_dt:
                    break
                chunk_end = chunk_start - timedelta(days=1)
            return by_day

        if target == "BRL":
            s_base = _bcb_series(base)
            return [
                HistoryPoint(int(datetime.strptime(d, "%Y-%m-%d").timestamp()), f"{d} 00:00", v)
                for d, v in sorted(s_base.items())
            ]
        if base == "BRL":
            s_tgt = _bcb_series(target)
            return [
                HistoryPoint(int(datetime.strptime(d, "%Y-%m-%d").timestamp()), f"{d} 00:00", 1.0 / v)
                for d, v in sorted(s_tgt.items()) if v > 0
            ]
        s_base = _bcb_series(base)
        s_tgt = _bcb_series(target)
        points = []
        for d in sorted(set(s_base.keys()) & set(s_tgt.keys())):
            if s_tgt[d] > 0:
                dt = datetime.strptime(d, "%Y-%m-%d")
                points.append(HistoryPoint(int(dt.timestamp()), f"{d} 00:00", s_base[d] / s_tgt[d]))
        return points

    if source == "boc":
        if period in ("custom", "15d", "3m", "6m"):
            param = f"start_date={start_dt.strftime('%Y-%m-%d')}&end_date={end_dt.strftime('%Y-%m-%d')}"
        else:
            param = {
                "week": "recent_weeks=2",
                "month": "recent_months=1",
                "year": "recent_years=1",
                "decade": "recent_years=10",
            }[period]

        def _boc_series(code: str) -> dict[str, float]:
            if code == "CAD":
                return {}
            series_name = f"FX{urllib.parse.quote(code)}CAD"
            u = f"https://www.bankofcanada.ca/valet/observations/{series_name}/json?{param}"
            res = _http_get_json(u).get("observations") or []
            out: dict[str, float] = {}
            for row in res:
                d = row.get("d")
                val = (row.get(series_name) or {}).get("v")
                if d and val:
                    out[d] = float(val)
            return out

        if target == "CAD":
            s_base = _boc_series(base)
            return [
                HistoryPoint(int(datetime.strptime(d, "%Y-%m-%d").timestamp()), datetime.strptime(d, "%Y-%m-%d").strftime("%d/%m/%Y"), v)
                for d, v in sorted(s_base.items())
            ]
        if base == "CAD":
            s_tgt = _boc_series(target)
            return [
                HistoryPoint(int(datetime.strptime(d, "%Y-%m-%d").timestamp()), datetime.strptime(d, "%Y-%m-%d").strftime("%d/%m/%Y"), 1.0 / v)
                for d, v in sorted(s_tgt.items()) if v > 0
            ]
        s_base = _boc_series(base)
        s_tgt = _boc_series(target)
        points = []
        for d in sorted(set(s_base.keys()) & set(s_tgt.keys())):
            if s_tgt[d] > 0:
                dt = datetime.strptime(d, "%Y-%m-%d")
                points.append(HistoryPoint(int(dt.timestamp()), dt.strftime("%d/%m/%Y"), s_base[d] / s_tgt[d]))
        return points

    if source == "coingecko":
        days = {"hour": 1, "day": 1, "week": 7, "15d": 15, "month": 30, "3m": 90, "6m": 180, "year": 365}[period]
        cg_base = get_currency(base).coingecko_id
        cg_tgt = get_currency(target).coingecko_id
        fmt = "%H:%M" if period == "hour" else ("%d/%m %H:%M" if period in ("day", "week", "15d") else "%d/%m/%Y")

        def _cg_filter(raw_pts: list[tuple[int, float]]) -> list[HistoryPoint]:
            if not raw_pts:
                return []
            ref_ts = raw_pts[-1][0]
            cutoff = (ref_ts - 3600) if period == "hour" else ((ref_ts - 86400) if period == "day" else 0)
            filtered = [(t, v) for t, v in raw_pts if t >= cutoff]
            if len(filtered) < 2 and len(raw_pts) >= 2:
                filtered = raw_pts[-min(len(raw_pts), 12):]
            return [
                HistoryPoint(t, datetime.fromtimestamp(t).strftime(fmt), v)
                for t, v in filtered
            ]

        if cg_base and not is_crypto(target):
            url = f"https://api.coingecko.com/api/v3/coins/{cg_base}/market_chart?vs_currency={target.lower()}&days={days}"
            prices = _http_get_json(url).get("prices") or []
            raw = [
                (int(ts // 1000), float(val))
                for ts, val in prices
                if val is not None and math.isfinite(float(val)) and float(val) > 0
            ]
            return _cg_filter(raw)
        if not is_crypto(base) and cg_tgt:
            url = f"https://api.coingecko.com/api/v3/coins/{cg_tgt}/market_chart?vs_currency={base.lower()}&days={days}"
            prices = _http_get_json(url).get("prices") or []
            raw = [
                (int(ts // 1000), 1.0 / float(val))
                for ts, val in prices
                if val is not None and math.isfinite(float(val)) and float(val) > 0
            ]
            return _cg_filter(raw)
        if cg_base and cg_tgt:
            p1 = _http_get_json(f"https://api.coingecko.com/api/v3/coins/{cg_base}/market_chart?vs_currency=usd&days={days}").get("prices") or []
            p2 = _http_get_json(f"https://api.coingecko.com/api/v3/coins/{cg_tgt}/market_chart?vs_currency=usd&days={days}").get("prices") or []
            raw_cc: list[tuple[int, float]] = []
            if p1 and p2:
                j = 0
                for ts_ms, v1 in p1:
                    ts_s = int(ts_ms // 1000)
                    if v1 is None or not math.isfinite(float(v1)) or float(v1) <= 0:
                        continue
                    while j + 1 < len(p2) and abs(p2[j + 1][0] - ts_ms) <= abs(p2[j][0] - ts_ms):
                        j += 1
                    v2 = p2[j][1]
                    if v2 is not None and math.isfinite(float(v2)) and float(v2) > 0:
                        raw_cc.append((ts_s, float(v1) / float(v2)))
            return _cg_filter(raw_cc)
        return []

    if source == "binance":
        invert = False
        if not is_crypto(base) and is_crypto(target):
            b_sym, t_sym = target, ("USDT" if base in ("USD", "USDT") else base)
            invert = True
        else:
            b_sym, t_sym = base, ("USDT" if target in ("USD", "USDT") else target)
        if period == "custom":
            interval = "15m" if span_days <= 2 else ("1h" if span_days <= 30 else ("1d" if span_days <= 900 else "1w"))
            url = (
                f"https://api.binance.com/api/v3/klines?symbol={b_sym}{t_sym}"
                f"&interval={interval}&startTime={int(start_dt.timestamp() * 1000)}&endTime={int(end_dt.timestamp() * 1000)}&limit=1000"
            )
        else:
            interval_map = {
                "hour": ("1m", 60),
                "day": ("15m", 96),
                "week": ("1h", 168),
                "15d": ("4h", 90),
                "month": ("1d", 30),
                "3m": ("1d", 90),
                "6m": ("1d", 180),
                "year": ("1d", 365),
                "decade": ("1w", 520),
            }
            interval, limit = interval_map[period]
            url = f"https://api.binance.com/api/v3/klines?symbol={b_sym}{t_sym}&interval={interval}&limit={limit}"
        rows = _http_get_json(url)
        if not isinstance(rows, list):
            return []
        return [
            HistoryPoint(
                int(r[0] // 1000),
                datetime.fromtimestamp(r[0] / 1000).strftime("%Y-%m-%d %H:%M"),
                (1.0 / float(r[4])) if invert else float(r[4]),
            )
            for r in rows if isinstance(r, list) and len(r) > 4 and math.isfinite(float(r[4])) and float(r[4]) > 0
        ]

    if source == "kraken":
        pair_map = {
            "BTC": "XBTUSD", "ETH": "ETHUSD", "SOL": "SOLUSD", "XRP": "XRPUSD",
            "ADA": "ADAUSD", "LTC": "LTCUSD", "LINK": "LINKUSD", "USDT": "USDTZUSD",
            "USDC": "USDCUSD", "DAI": "DAIUSD",
        }
        interval_map = {"hour": 1, "day": 15, "week": 60, "15d": 60, "month": 1440, "3m": 1440, "6m": 1440, "year": 1440}
        since_secs = {"hour": 3600, "day": 86400, "week": 7 * 86400, "15d": 15 * 86400, "month": 30 * 86400, "3m": 90 * 86400, "6m": 180 * 86400, "year": 365 * 86400}[period]
        since_ts = int(datetime.now().timestamp()) - since_secs
        fmt = "%H:%M" if period == "hour" else ("%d/%m %H:%M" if period in ("day", "week", "15d") else "%d/%m/%Y")
        invert = False
        crypto_code = base if is_crypto(base) else target
        fiat_code = target if is_crypto(base) else base
        if not is_crypto(base) and is_crypto(target):
            invert = True
        if crypto_code in pair_map and fiat_code in ("USD", "USDT"):
            url = f"https://api.kraken.com/0/public/OHLC?pair={pair_map[crypto_code]}&interval={interval_map[period]}&since={since_ts}"
            res = _http_get_json(url).get("result") or {}
            keys = [k for k in res.keys() if k != "last"]
            if keys and isinstance(res[keys[0]], list):
                rows = res[keys[0]]
                return [
                    HistoryPoint(
                        int(r[0]),
                        datetime.fromtimestamp(int(r[0])).strftime(fmt),
                        (1.0 / float(r[4])) if invert else float(r[4]),
                    )
                    for r in rows if isinstance(r, list) and len(r) > 4 and math.isfinite(float(r[4])) and float(r[4]) > 0
                ]
        return []

    if source == "yahoo_crypto":
        def _yf_series(sym: str) -> list[tuple[int, float]]:
            u = _yahoo_chart_url(sym, period, start_dt, end_dt, span_days)
            d = _http_get_json(u)
            r = (d.get("chart") or {}).get("result") or []
            if not r:
                return []
            ts_list = r[0].get("timestamp") or []
            cl_list = r[0].get("indicators", {}).get("quote", [{}])[0].get("close") or []
            valid = [
                (int(t), float(v))
                for t, v in zip(ts_list, cl_list)
                if v is not None and math.isfinite(float(v)) and float(v) > 0
            ]
            if not valid:
                return []
            ref_ts = valid[-1][0]
            cutoff = (ref_ts - 3600) if period == "hour" else ((ref_ts - 86400) if period == "day" else 0)
            out = [(t, v) for t, v in valid if t >= cutoff]
            if len(out) < 2 and len(valid) >= 2:
                out = valid[-min(len(valid), 12):]
            return out

        if is_crypto(base) and target in ("USD", "USDT"):
            return [
                HistoryPoint(t, datetime.fromtimestamp(t).strftime("%Y-%m-%d %H:%M"), v)
                for t, v in _yf_series(f"{base}-USD")
            ]
        if base in ("USD", "USDT") and is_crypto(target):
            return [
                HistoryPoint(t, datetime.fromtimestamp(t).strftime("%Y-%m-%d %H:%M"), 1.0 / v)
                for t, v in _yf_series(f"{target}-USD") if v > 0
            ]
        if is_crypto(base) and is_crypto(target):
            s1 = _yf_series(f"{base}-USD")
            s2 = _yf_series(f"{target}-USD")
            if s1 and s2:
                pts_cc: list[HistoryPoint] = []
                j = 0
                for t, v1 in s1:
                    while j + 1 < len(s2) and abs(s2[j + 1][0] - t) <= abs(s2[j][0] - t):
                        j += 1
                    if s2[j][1] > 0:
                        pts_cc.append(HistoryPoint(t, datetime.fromtimestamp(t).strftime("%Y-%m-%d %H:%M"), v1 / s2[j][1]))
                return pts_cc
            return []
        if is_crypto(base) and not is_crypto(target):
            s_c = _yf_series(f"{base}-USD")
            s_f = _yf_series(f"USD{target}=X")
            if s_c and s_f:
                ratio = s_f[-1][1]
                return [
                    HistoryPoint(t, datetime.fromtimestamp(t).strftime("%Y-%m-%d %H:%M"), v * (s_f[min(i, len(s_f) - 1)][1] if len(s_f) == len(s_c) else ratio))
                    for i, (t, v) in enumerate(s_c)
                ]
        if not is_crypto(base) and is_crypto(target):
            s_c = _yf_series(f"{target}-USD")
            s_f = _yf_series(f"USD{base}=X")
            if s_c and s_f:
                ratio = s_f[-1][1]
                return [
                    HistoryPoint(t, datetime.fromtimestamp(t).strftime("%Y-%m-%d %H:%M"), (s_f[min(i, len(s_f) - 1)][1] if len(s_f) == len(s_c) else ratio) / v)
                    for i, (t, v) in enumerate(s_c) if v > 0
                ]
        return []


def probe_available_chart_sources(
    base: str,
    target: str,
    period: str,
    custom_start: str = "",
    custom_end: str = "",
    exclude_source: str = "",
) -> list[tuple[str, list[HistoryPoint]]]:
    """Probe free providers concurrently and return those with >= 2 chart points."""
    if base == target:
        return []
    has_crypto = is_crypto(base) or is_crypto(target)
    pool = ("coingecko", "yahoo_crypto", "binance", "kraken") if has_crypto else ("yahoo", "frankfurter", "awesome", "bcb", "boc")
    candidates = [
        cid for cid in pool
        if cid != exclude_source and (info := PROVIDER_MAP.get(cid)) and period in info.supported_periods
    ]
    if not candidates:
        return []

    found: dict[str, list[HistoryPoint]] = {}

    def _try(cid: str) -> tuple[str, list[HistoryPoint]]:
        try:
            pts = fetch_history(cid, base, target, period, custom_start=custom_start, custom_end=custom_end)
            return cid, pts if len(pts) >= 2 else []
        except Exception:
            return cid, []

    with ThreadPoolExecutor(max_workers=min(4, len(candidates))) as ex:
        for cid, pts in ex.map(_try, candidates):
            if pts:
                found[cid] = pts
    return [(cid, found[cid]) for cid in candidates if cid in found]
