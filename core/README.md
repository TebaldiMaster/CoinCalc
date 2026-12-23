# CoinCalc core

The Rust library exposes a versioned C interface for GTK/Python,
Android/Kotlin and Flutter/Dart. It builds as a shared or static library.
Platform adapters supply data fetched from quote providers or release sources
and handle network I/O, credentials, caching, localization and installation.

## ABI 1.2

Include [coincalc_core.h](include/coincalc_core.h). The high and low halves of
`cc_abi_version()` identify the major and minor versions. Existing `cc_v1_*`
operations keep their field layout and meanings within major version 1.

`cc_v1_run` accepts UTF-8 fields separated by LF, with at most 1024 input bytes.
CARD_PURCHASE accepts 16 KiB, and CATALOG_MANIFEST, CATALOG_FILE and CARD_RECORDS 4 MiB.
Retain an empty final field when passing an unknown optional value. Decimal
inputs use ASCII digits and a dot, with an optional sign and no grouping or
scientific notation. Booleans are the single character `0` or `1`. Output is
NUL-terminated. A size query with a null output and capacity zero returns the
required length without the terminator. Error statuses leave the output
untouched. The caller owns both buffers. Calls have no shared state.

| Operation | Input fields in order | Output fields in order |
| --- | --- | --- |
| CONVERT | Origin amount, destination units per origin unit | Destination amount |
| PAYMENT | Purchase amount, payer units per purchase unit, markup %, tax % | Total or subtotal, principal, markup amount, tax amount, partial flag |
| WISE_QUOTE | Amount entered, reference amount used by Wise, quoted rate, total fee reported by Wise, received amount (optional) | Estimated received amount, estimated fee, effective rate |
| CROSS_RATE | Pivot units per source unit, pivot units per target unit | Target units per source unit |
| ROUND | Amount, decimal places from 0 to 28 | Rounded amount |
| QUOTE_SOURCES | Preferred provider ID, crypto flag, fallback flag | Ordered provider IDs, one per line |
| HISTORY_ATTEMPTS | Preferred provider ID, requested period, crypto flag, explicit selection flag | Ordered provider and period, tab-separated, one attempt per line |
| UPDATE_AVAILABLE | Platform ID, installed version, candidate tag, allow experimental flag, candidate pre-release flag, candidate draft flag | Update flag for this candidate |
| EXPRESSION | One arithmetic expression (256 characters maximum) | Result |
| HISTORY_CHANGE | Positive starting quote, positive ending quote | Percentage change |
| SCALED_CONVERSION (1.1) | Expression, rate, source scale, target scale, decimal places | Fixed-scale converted amount |
| CARD_PURCHASE (1.2) | See [Card purchase](#card-purchase) | See [Card purchase](#card-purchase) |
| CATALOG_MANIFEST (1.2) | See [Card catalog](#card-catalog) | See [Card catalog](#card-catalog) |
| CATALOG_FILE (1.2) | SHA-256, size in bytes, file content as a JSON string | Match flag |
| CARD_RECORDS (1.2) | See [Card catalog](#card-catalog) | Request lines for CARD_PURCHASE |
| FORMULA (1.2) | Expression, style (`pure`, `sides` or `terms`), unit, decimal places | The expression alone, or with its result and the unit on both sides or in each term |

Scaled conversion also accepts scientific notation for machine-provided rates
and scales. A signed expression keeps its sign, and a zero effective rate
yields zero received. The result is rounded once, after conversion and scaling.

## Card purchase

One request returns the whole itemization of a card purchase, so the interfaces
only format it. Lines are separated by LF and their fields by TAB. An empty
field is an unknown value, never zero.

| Request line | Fields |
| --- | --- |
| First | Expression with the purchase amount |
| Second | Source scale, target scale, decimal places, purchase currency, billing currency |
| `rate` | Kind (`manual`, `issuer`, `network`, `central_bank` or `reference`), source, from, to, units of `to` per unit of `from`, date |
| `official` | Kind, source, from, to: one step of the conversion that the card contract requires |
| `validity` | Market (`BR` or `EU`), current UTC time as `YYYY-MM-DDTHH:MM`, business days allowed (0 to 30), reference allowed flag |
| `markup` | `added` or `embedded`, %, origin, date |
| `tax` | ID, %, base (`converted_plus_markup`, `principal_only` or `markup_only`), origin, date |
| `terms` | Market of the card, current UTC time as `YYYY-MM-DDTHH:MM`, business days of commercial tolerance (0 to 30) |
| `term` | `markup` or a tax ID, %, first day, last day, first day without confirmation: one revision |
| `revoked` | `markup` or a tax ID, first day of the revocation |
| `benefit` | `tax_cashback` (refund %) or `effective_tax_cap` (maximum %), tax ID, % |

Send every `rate` line in conversion order, at most one `markup`, one `tax` per
applicable tax, and each `benefit` after its tax. Omit taxes that do not apply.
Send an applicable tax with an unknown percentage as an empty field.

| Result line | Fields |
| --- | --- |
| `status` | `total`, `subtotal` (something is missing) or `unavailable` (no rate) |
| `display` | Amount to pay in the target scale |
| `total` | Amount to pay, billing currency |
| `purchase` | Amount, purchase currency |
| `rate` | The rates used, with the same fields as the request |
| `age` | Business days since the oldest official quote used |
| `converted` | Amount in the billing currency |
| `markup` | `added`, `embedded` or `none`, %, amount, origin, date |
| `tax` | ID, % charged, base, amount, origin, date, amount of the base (empty if unknown) |
| `benefit` | Kind, tax ID, amount |
| `net` | Total after the refunds, which the issuer credits later |
| `notice` | `markup` or a tax ID, then `changed` or `scheduled` with the first day and %, or `unconfirmed` with the last day of the tolerance |
| `missing` | `rate`, `markup`, or `tax` and its ID |

With `official` lines, `missing rate` also has a reason: `official` (no quote) or
`expired` and the date of the last one. With `term` lines, `missing markup` and
`missing tax` also have a reason and a date: `revoked`, `expired` or `scheduled`.

`net`, `rate`, `age`, `tax`, `benefit`, `notice` and `missing` appear only when they apply.

- A manual rate for the exact pair and direction replaces the other rates, so a
  manual calculation does not need an online rate. The other rates must link the
  two currencies in order, directly or through an intermediate currency.
- Send `official` for every step of the contract, in order, and one `validity`.
  An official quote must match the kind, source, pair and direction. Its date
  must not be in the future or older than the business days allowed. Otherwise
  the total is unavailable, unless the reference allowed flag is `1`. The rate
  line in the result shows which one was used. Without `official` lines, any
  quotes that link the pair are accepted.
- To let the core choose the percentage, leave it empty in `markup` or `tax` and
  send one `terms` and every known `term`. The core uses the latest revision that
  has started in the local date of the market. An entered percentage wins.
- A card tariff past its last day, or without confirmation, is still used for the
  business days of tolerance, with a notice. A tax has no tolerance. After that
  the percentage is unknown, never zero.
- `revoked` stops at once every revision that started before it, without
  tolerance. Only a later revision can be used. Keep known revocations apart
  from the catalog, so that restoring an old copy does not lose them.
- When the card tariff is out of force, its benefits do not apply either.
- All dates come from the source. The time of a download is never an input, so a
  download or a restored copy cannot extend anything.
- Business days skip weekends and holidays, so a holiday always moves a deadline
  to a later day. `BR` uses the national bank holidays and `EU` the TARGET
  closing days, both calculated. The other markets use `src/holidays.txt`, with
  national, bank and government holidays from 2026 to 2035. The euro countries
  also have the TARGET days. Later years have only weekends.
- `tools/holidays_table.py` writes that table with the `holidays` package. Run it
  every year, because governments change dates and some follow the Moon.
- With the same purchase and billing currency, the store has already converted
  the price. Rates and markup are ignored.
- An embedded markup is already in the rate and takes no percentage. A tax on
  the markup alone is then missing, because its base is unknown. A `reference`
  rate does not include it, so with that rate the markup is missing.
- Each tax applies to its own base. Taxes do not apply to each other.
- `effective_tax_cap` lowers the tax charged. `tax_cashback` leaves the total
  unchanged and is deducted only in `net`.
- Amounts are rounded once, from the exact values. The rounded parts can
  therefore differ from the rounded total by a unit in the last place.

## Card catalog

The catalog comes from CoinCalc-Data. Its distribution rules are in
`docs/distribution-security.md` there. The core has no files or network: the
adapters read, download and store, and the core decides what is valid.

CATALOG_MANIFEST takes the origin (`bundled` or `signed`), the version and the
manifest digest of the newest catalog ever accepted (both empty if none), and one
line of JSON: `{"manifest": "<file text>", "signatures": "<file text>"}`. Only
the copy inside the app package is `bundled`, which skips the signature. The
result is `rejected` and the reason, or `accepted` with the version and the
digest, and then one `file` line for each file: key, SHA-256, bytes and the
version of its last change. The trusted keys are in `src/catalog.rs`.

CARD_RECORDS takes one TAB-separated line and one line of JSON. The first has
the purchase currency, billing currency, market of the card, current UTC time,
business days of commercial tolerance, business days that an official quote is
valid, entered markup %, entered tax % and the reference allowed flag. The JSON object has:

| Key | Value |
| --- | --- |
| `rule` | The card rule in use, or null for an unknown card |
| `tax_rule_ids` | The default taxes of the market, for an unknown card |
| `taxes` | The rules of `taxes.json` in force, for every card |
| `revocations` | Every revocation ever received |
| `feeds` | The quotes of `rates/latest.json` |

The adapter adds its own quotes to the result and sends it to CARD_PURCHASE.
A markup that the rule does not state as one percentage (`tiered`), or a fixed
fee, is a missing cost, never zero. A tax without a rule is also missing.

## Calculation rules

- Monetary calculations use decimal arithmetic with a 96-bit coefficient and up to
  28 decimal places. Overflow returns `CC_V1_RANGE`. Division and products at
  the representation limit can round to the available precision. Apply ROUND at
  the boundary required by the caller, using ties to even. Formatting and
  trailing zeros belong to the interface.
- Payment adds the markup to the converted principal, then applies the tax to
  that sum. Unknown percentages leave the known subtotal with the partial flag
  set. Explicit zero is a known rate. Adapters supply the applicable terms
  rather than relying on a percentage inferred from a card network.
- Wise uses the provider's received amount when available, including an explicit
  zero. Without it, the core deducts the supplied fee before conversion. When
  the reference amount differs from the requested amount, both received amount
  and fee are proportional estimates. Plain conversion uses CONVERT.
- The history planner reproduces the provider/period cascade. The adapter tries
  the returned pairs in order and accepts the first history with at least two
  points. The update rule rejects drafts, matches platform tags first and allows
  older global stable tags. Adapters still verify asset and install compatibility.
- The expression evaluator supports grouped decimal numbers, parentheses,
  unary signs, arithmetic, modulo, scientific notation, literal percentages and
  bounded powers. Literal `10%` gives `0.1`. Fractional powers of nonnegative
  numbers are approximate.

## Verification on Linux

Run from this directory.

```sh
cargo fmt --check
cargo clippy --locked --all-targets -- -D warnings
cargo test --locked
cargo build --locked --release
cc -std=c11 -Wall -Wextra -Werror -Iinclude tests/abi.c -Ltarget/release -lcoincalc_core -o target/abi-c
LD_LIBRARY_PATH=target/release target/abi-c
python3 tests/precision.py target/release/libcoincalc_core.so
python3 tests/time_zones.py target/release/libcoincalc_core.so
```

The C program exercises the exported binary interface, buffer contracts and
representative calculations. The Python test compares 3,000 calculations with
the standard library's independent Decimal implementation. The time zone test compares the
local dates of every market with the system time zone database.
