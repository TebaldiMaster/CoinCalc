mod calendar;
mod card;
mod catalog;
mod expression;
mod market;
mod money;
mod terms;

use std::{panic, ptr, slice, str};

type Result<T> = std::result::Result<T, Error>;

#[repr(i32)]
#[derive(Clone, Copy, Debug, PartialEq, Eq)]
enum Error {
    Invalid = -1,
    Range = -2,
    Buffer = -3,
    Internal = -4,
}

fn flag(text: &str) -> Result<bool> {
    match text {
        "0" => Ok(false),
        "1" => Ok(true),
        _ => Err(Error::Invalid),
    }
}

fn optional_decimal(text: &str) -> Result<Option<rust_decimal::Decimal>> {
    if text.is_empty() {
        Ok(None)
    } else {
        money::decimal(text).map(Some)
    }
}

fn dispatch(op: u32, input: &str) -> Result<String> {
    use money::decimal as d;
    let fields: Vec<_> = input.split('\n').collect();
    match (op, fields.as_slice()) {
        (1, [amount, rate]) => Ok(money::convert(d(amount)?, d(rate)?)?
            .normalize()
            .to_string()),
        (2, [amount, rate, markup, tax]) => {
            let estimate = money::payment(
                d(amount)?,
                d(rate)?,
                optional_decimal(markup)?,
                optional_decimal(tax)?,
            )?;
            let total = estimate.total.normalize();
            let principal = estimate.principal.normalize();
            let markup = estimate.markup.normalize();
            let tax = estimate.tax.normalize();
            let partial = u8::from(estimate.partial);
            Ok(format!("{total}\n{principal}\n{markup}\n{tax}\n{partial}"))
        }
        (3, [amount, reference, rate, fee, received]) => {
            let quote = money::wise_quote(
                d(amount)?,
                d(reference)?,
                d(rate)?,
                d(fee)?,
                optional_decimal(received)?,
            )?;
            Ok(format!(
                "{}\n{}\n{}",
                quote.received.normalize(),
                quote.estimated_fee.normalize(),
                quote.effective_rate.normalize()
            ))
        }
        (4, [source, target]) => Ok(money::cross_rate(d(source)?, d(target)?)?
            .normalize()
            .to_string()),
        (5, [amount, places]) => {
            let places = places.parse().map_err(|_| Error::Invalid)?;
            Ok(money::round(d(amount)?, places)?.normalize().to_string())
        }
        (6, [source, crypto, fallback]) if identifier(source) => {
            Ok(market::quote_sources(source, flag(crypto)?, flag(fallback)?).join("\n"))
        }
        (7, [source, period, crypto, explicit]) if identifier(source) && identifier(period) => {
            let attempts = market::history_attempts(source, period, flag(crypto)?, flag(explicit)?);
            Ok(attempts
                .iter()
                .map(|(source, period)| format!("{source}\t{period}"))
                .collect::<Vec<_>>()
                .join("\n"))
        }
        (8, [platform, current, candidate, experimental, prerelease, draft]) => {
            let available = market::update_available(
                platform,
                current,
                candidate,
                flag(experimental)?,
                flag(prerelease)?,
                flag(draft)?,
            )?;
            Ok(u8::from(available).to_string())
        }
        (9, [expression]) => Ok(expression::evaluate(expression)?.normalize().to_string()),
        (10, [start, end]) => {
            let relative = money::cross_rate(d(end)?, d(start)?)?;
            let percent = (relative - rust_decimal::Decimal::ONE)
                .checked_mul(rust_decimal::Decimal::from(100))
                .ok_or(Error::Range)?;
            Ok(percent.normalize().to_string())
        }
        (11, [input, rate, source_scale, target_scale, places]) => {
            let amount = expression::evaluate(input)?;
            let rate = money::nonnegative(wire_decimal(rate)?)?;
            let source_scale = money::positive(wire_decimal(source_scale)?)?;
            let target_scale = money::positive(wire_decimal(target_scale)?)?;
            let places = places.parse().map_err(|_| Error::Invalid)?;
            let converted = amount
                .checked_mul(source_scale)
                .and_then(|amount| amount.checked_mul(rate))
                .and_then(|amount| amount.checked_div(target_scale))
                .ok_or(Error::Range)?;
            let rounded = money::round(converted, places)?;
            Ok(format!(
                "{rounded:.precision$}",
                precision = places as usize
            ))
        }
        (12, [expression, header, records @ ..]) => card::purchase(expression, header, records),
        (13, [origin, version, digest, package]) => {
            catalog::manifest(origin, version, digest, package)
        }
        (14, [sha, bytes, content]) => {
            Ok(u8::from(catalog::file_matches(sha, bytes, content)?).to_string())
        }
        (15, [header, data]) => catalog::card_records(header, data),
        (16, [input, style, unit, places]) if !unit.is_empty() => {
            let places = places.parse().map_err(|_| Error::Invalid)?;
            expression::formula(input, style, unit, places)
        }
        _ => Err(Error::Invalid),
    }
}

fn wire_decimal(input: &str) -> Result<rust_decimal::Decimal> {
    if let Some((mantissa, exponent)) = input.split_once(['e', 'E']) {
        let mantissa = money::decimal(mantissa)?.normalize();
        let exponent: i32 = exponent.parse().map_err(|_| Error::Invalid)?;
        rust_decimal::Decimal::from_scientific(&format!("{mantissa}e{exponent}"))
            .map_err(|_| Error::Range)
    } else {
        money::decimal(input)
    }
}

fn identifier(text: &str) -> bool {
    !text.is_empty()
        && text.len() <= 32
        && text
            .bytes()
            .all(|c| c.is_ascii_lowercase() || c.is_ascii_digit() || c == b'_')
}

#[no_mangle]
pub extern "C" fn cc_abi_version() -> u32 {
    (1 << 16) | 2
}

fn input_limit(op: u32) -> usize {
    match op {
        12 => 1 << 14,
        13..=15 => 1 << 22,
        _ => 1024,
    }
}

/// Evaluates a v1 request. See the C header for buffer and lifetime contracts.
///
/// # Safety
/// The input and output must be valid for their declared sizes if non-null.
/// The output must be writable and may overlap the input.
#[no_mangle]
pub unsafe extern "C" fn cc_v1_run(
    op: u32,
    input: *const u8,
    input_len: usize,
    output: *mut u8,
    output_capacity: usize,
) -> i32 {
    if input.is_null()
        || input_len == 0
        || input_len > input_limit(op)
        || (output.is_null() && output_capacity != 0)
    {
        return Error::Invalid as i32;
    }

    let result = panic::catch_unwind(|| {
        // The input borrow ends before any write, allowing in-place use.
        let bytes = unsafe { slice::from_raw_parts(input, input_len) };
        let text = str::from_utf8(bytes).map_err(|_| Error::Invalid)?;
        dispatch(op, text)
    });
    let payload = match result {
        Ok(Ok(value)) => value,
        Ok(Err(error)) => return error as i32,
        Err(_) => return Error::Internal as i32,
    };

    let len = payload.len();
    if !output.is_null() {
        if output_capacity <= len {
            return Error::Buffer as i32;
        }
        unsafe {
            ptr::copy_nonoverlapping(payload.as_ptr(), output, len);
            *output.add(len) = 0;
        }
    }
    len as i32
}
