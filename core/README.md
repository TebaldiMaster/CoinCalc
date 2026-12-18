# CoinCalc core

The Rust library exposes a versioned C interface for GTK/Python,
Android/Kotlin and Flutter/Dart. It builds as a shared or static library.
Platform adapters supply data fetched from quote providers or release sources
and handle network I/O, credentials, caching, localization and installation.

## ABI 1.1

Include [coincalc_core.h](include/coincalc_core.h). The high and low halves of
`cc_abi_version()` identify the major and minor versions. Existing `cc_v1_*`
operations keep their field layout and meanings within major version 1.

`cc_v1_run` accepts UTF-8 fields separated by LF, with at most 1024 input bytes.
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

Scaled conversion also accepts scientific notation for machine-provided rates
and scales. A signed expression keeps its sign, and a zero effective rate
yields zero received. The result is rounded once, after conversion and scaling.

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
```

The C program exercises the exported binary interface, buffer contracts and
representative calculations. The Python test compares 2,000 calculations with
the standard library's independent Decimal implementation.
