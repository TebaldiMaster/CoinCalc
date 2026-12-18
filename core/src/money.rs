use crate::{Error, Result};
use rust_decimal::{Decimal, RoundingStrategy};

pub fn decimal(text: &str) -> Result<Decimal> {
    let unsigned = text.strip_prefix(['-', '+']).unwrap_or(text);
    let mut parts = unsigned.split('.');
    let whole = parts.next().unwrap_or_default();
    let fraction = parts.next().unwrap_or_default();
    if parts.next().is_some()
        || (whole.is_empty() && fraction.is_empty())
        || !whole
            .bytes()
            .chain(fraction.bytes())
            .all(|b| b.is_ascii_digit())
    {
        return Err(Error::Invalid);
    }
    Decimal::from_str_exact(text).map_err(|_| Error::Range)
}

pub fn nonnegative(value: Decimal) -> Result<Decimal> {
    if value < Decimal::ZERO {
        Err(Error::Invalid)
    } else {
        Ok(value)
    }
}

pub fn positive(value: Decimal) -> Result<Decimal> {
    if value <= Decimal::ZERO {
        Err(Error::Invalid)
    } else {
        Ok(value)
    }
}

fn percent(value: Decimal) -> Result<Decimal> {
    if value > Decimal::from(1000) {
        return Err(Error::Invalid);
    }
    nonnegative(value)?
        .checked_div(Decimal::from(100))
        .ok_or(Error::Range)
}

pub fn convert(amount: Decimal, rate: Decimal) -> Result<Decimal> {
    nonnegative(amount)?
        .checked_mul(positive(rate)?)
        .ok_or(Error::Range)
}

pub fn cross_rate(source_pivot: Decimal, target_pivot: Decimal) -> Result<Decimal> {
    let rate = positive(source_pivot)?
        .checked_div(positive(target_pivot)?)
        .ok_or(Error::Range)?;
    if rate.is_zero() {
        Err(Error::Range)
    } else {
        Ok(rate)
    }
}

#[derive(Debug)]
pub struct Payment {
    pub principal: Decimal,
    pub markup: Decimal,
    pub tax: Decimal,
    pub total: Decimal,
    pub partial: bool,
}

pub fn payment(
    amount: Decimal,
    rate: Decimal,
    markup: Option<Decimal>,
    tax: Option<Decimal>,
) -> Result<Payment> {
    let principal = convert(amount, rate)?;
    let markup_value = principal
        .checked_mul(percent(markup.unwrap_or_default())?)
        .ok_or(Error::Range)?;
    let taxable = principal.checked_add(markup_value).ok_or(Error::Range)?;
    let tax_value = taxable
        .checked_mul(percent(tax.unwrap_or_default())?)
        .ok_or(Error::Range)?;
    let total = taxable.checked_add(tax_value).ok_or(Error::Range)?;
    Ok(Payment {
        principal,
        markup: markup_value,
        tax: tax_value,
        total,
        partial: markup.is_none() || tax.is_none(),
    })
}

#[derive(Debug)]
pub struct WiseQuote {
    pub estimated_fee: Decimal,
    pub received: Decimal,
    pub effective_rate: Decimal,
}

pub fn wise_quote(
    amount: Decimal,
    reference_amount: Decimal,
    rate: Decimal,
    fee: Decimal,
    provider_received: Option<Decimal>,
) -> Result<WiseQuote> {
    nonnegative(amount)?;
    positive(reference_amount)?;
    positive(rate)?;
    nonnegative(fee)?;
    let quoted_received = match provider_received {
        Some(value) => nonnegative(value)?,
        None => convert(
            reference_amount
                .checked_sub(fee)
                .ok_or(Error::Range)?
                .max(Decimal::ZERO),
            rate,
        )?,
    };
    let effective_rate = quoted_received
        .checked_div(reference_amount)
        .ok_or(Error::Range)?;
    let estimated_fee = if amount == reference_amount {
        fee
    } else if fee.is_zero() || amount.is_zero() {
        Decimal::ZERO
    } else {
        fee.checked_mul(cross_rate(amount, reference_amount)?)
            .ok_or(Error::Range)?
    };
    let received = if amount == reference_amount {
        quoted_received
    } else {
        amount.checked_mul(effective_rate).ok_or(Error::Range)?
    };
    Ok(WiseQuote {
        estimated_fee,
        received,
        effective_rate,
    })
}

pub fn round(amount: Decimal, places: u32) -> Result<Decimal> {
    if places > 28 {
        return Err(Error::Invalid);
    }
    Ok(amount.round_dp_with_strategy(places, RoundingStrategy::MidpointNearestEven))
}
