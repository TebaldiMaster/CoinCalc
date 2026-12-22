//! Itemizes a card purchase so every interface shows the same parts, origins and gaps.

use crate::{calendar, expression, flag, money, wire_decimal, Error, Result};
use rust_decimal::Decimal;

const HUNDRED: Decimal = Decimal::ONE_HUNDRED;

struct Rate<'a> {
    fields: [&'a str; 4], // kind, source, from, to
    value: Decimal,
    date: &'a str,
}

struct Tax<'a> {
    id: &'a str,
    percent: Option<Decimal>,
    base: &'a str,
    origin: &'a str,
    date: &'a str,
    refund: Option<Decimal>,
    cap: Option<Decimal>,
}

/// Labels come back unchanged in the result, so they must stay on one line.
fn label(text: &str) -> Result<&str> {
    if text.len() <= 64 && !text.chars().any(char::is_control) {
        Ok(text)
    } else {
        Err(Error::Invalid)
    }
}

fn currency(text: &str) -> Result<&str> {
    if (3..=5).contains(&text.len()) && text.bytes().all(|c| c.is_ascii_uppercase()) {
        Ok(text)
    } else {
        Err(Error::Invalid)
    }
}

fn percent(text: &str, limit: Decimal) -> Result<Option<Decimal>> {
    if text.is_empty() {
        return Ok(None);
    }
    let value = money::nonnegative(wire_decimal(text)?)?;
    if value > limit {
        return Err(Error::Invalid);
    }
    Ok(Some(value))
}

fn share(base: Option<Decimal>, percent: Option<Decimal>) -> Result<Option<Decimal>> {
    match (base, percent) {
        (Some(base), Some(percent)) => base
            .checked_mul(percent / HUNDRED)
            .map(Some)
            .ok_or(Error::Range),
        _ => Ok(None),
    }
}

fn add(left: Decimal, right: Option<Decimal>) -> Result<Decimal> {
    left.checked_add(right.unwrap_or_default())
        .ok_or(Error::Range)
}

struct Validity<'a> {
    market: &'a str,
    now: i64,
    days: u32,
    allow_reference: bool,
}

/// The rates to use. Empty when there are none, with the reason in `missing`.
struct Selection<'a> {
    rates: Vec<Rate<'a>>,
    age: Option<u32>,
    missing: String,
}

fn links<'a>(pairs: impl Iterator<Item = [&'a str; 4]>, purchase: &str, billing: &str) -> bool {
    let mut at = purchase;
    for [_, _, from, to] in pairs {
        if from != at {
            return false;
        }
        at = to;
    }
    at == billing
}

/// A manual quote for this exact pair wins. Then come the official quotes that the card
/// contract requires. A reference replaces them only with permission.
fn select_rates<'a>(
    mut rates: Vec<Rate<'a>>,
    official: &[[&str; 4]],
    validity: Option<Validity>,
    purchase: &str,
    billing: &str,
) -> Selection<'a> {
    let found = |rates, age| Selection {
        rates,
        age,
        missing: String::new(),
    };
    let none = |missing: String| Selection {
        rates: Vec::new(),
        age: None,
        missing,
    };
    if let Some(i) = rates
        .iter()
        .position(|r| r.fields[0] == "manual" && r.fields[2..] == [purchase, billing])
    {
        return found(vec![rates.swap_remove(i)], None);
    }
    rates.retain(|r| r.fields[0] != "manual");
    let Some(validity) = validity else {
        return if links(rates.iter().map(|r| r.fields), purchase, billing) {
            found(rates, None)
        } else {
            none("missing\trate".into())
        };
    };

    let mut missing = "missing\trate\tofficial".to_string();
    let mut chosen = Vec::new();
    let mut oldest = 0;
    if links(official.iter().copied(), purchase, billing) {
        for leg in official {
            let quote = rates
                .iter()
                .enumerate()
                .filter(|(_, r)| r.fields == *leg)
                .filter_map(|(i, r)| {
                    let date = calendar::date(r.date)?;
                    Some((date, i, calendar::age(validity.market, date, validity.now)?))
                })
                .max();
            match quote {
                Some((_, i, age)) if age <= validity.days => {
                    chosen.push(rates.swap_remove(i));
                    oldest = oldest.max(age);
                }
                Some((_, i, _)) => {
                    missing = format!("missing\trate\texpired\t{}", rates[i].date);
                    break;
                }
                None => break,
            }
        }
        if chosen.len() == official.len() {
            return found(chosen, Some(oldest));
        }
    }
    rates.retain(|r| r.fields[0] == "reference");
    if validity.allow_reference && links(rates.iter().map(|r| r.fields), purchase, billing) {
        found(rates, None)
    } else {
        none(missing)
    }
}

fn text(value: Option<Decimal>) -> String {
    value.map_or_else(String::new, |v| v.normalize().to_string())
}

pub fn purchase(input: &str, header: &str, records: &[&str]) -> Result<String> {
    let header: Vec<_> = header.split('\t').collect();
    let [source_scale, target_scale, places, purchase, billing] = header[..] else {
        return Err(Error::Invalid);
    };
    let source_scale = money::positive(wire_decimal(source_scale)?)?;
    let target_scale = money::positive(wire_decimal(target_scale)?)?;
    let places: u32 = places.parse().map_err(|_| Error::Invalid)?;
    let (purchase, billing) = (currency(purchase)?, currency(billing)?);
    let amount = expression::evaluate(input)?
        .checked_mul(source_scale)
        .ok_or(Error::Range)?;

    let mut rates = Vec::new();
    let mut official = Vec::new();
    let mut validity = None;
    let mut markup = None;
    let mut taxes: Vec<Tax> = Vec::new();
    for record in records {
        let fields: Vec<_> = record.split('\t').collect();
        match fields[..] {
            ["rate", kind @ ("manual" | "issuer" | "network" | "central_bank" | "reference"), source, from, to, value, date] => {
                rates.push(Rate {
                    fields: [kind, label(source)?, currency(from)?, currency(to)?],
                    value: money::positive(wire_decimal(value)?)?,
                    date: label(date)?,
                })
            }
            ["markup", mode @ ("added" | "embedded"), value, origin, date] if markup.is_none() => {
                // An embedded markup is already in the rate, so a percentage here would be charged twice.
                if mode == "embedded" && !value.is_empty() {
                    return Err(Error::Invalid);
                }
                let value = percent(value, Decimal::ONE_THOUSAND)?;
                markup = Some((mode, value, label(origin)?, label(date)?));
            }
            ["tax", id, value, base @ ("converted_plus_markup" | "principal_only" | "markup_only"), origin, date]
                if !id.is_empty() && taxes.iter().all(|t| t.id != id) =>
            {
                taxes.push(Tax {
                    id: label(id)?,
                    percent: percent(value, Decimal::ONE_THOUSAND)?,
                    base,
                    origin: label(origin)?,
                    date: label(date)?,
                    refund: None,
                    cap: None,
                })
            }
            ["official", kind @ ("issuer" | "network" | "central_bank"), source, from, to] => {
                official.push([kind, label(source)?, currency(from)?, currency(to)?]);
            }
            ["validity", market, now, days, reference] if validity.is_none() => {
                validity = Some(Validity {
                    market: label(market)?,
                    now: calendar::minutes(now).ok_or(Error::Invalid)?,
                    days: days
                        .parse()
                        .ok()
                        .filter(|d| *d <= 30)
                        .ok_or(Error::Invalid)?,
                    allow_reference: flag(reference)?,
                });
            }
            // Benefits follow the tax they change.
            ["benefit", kind, id, value] => {
                let tax = taxes
                    .iter_mut()
                    .find(|t| t.id == id)
                    .ok_or(Error::Invalid)?;
                let slot = match kind {
                    "tax_cashback" => &mut tax.refund,
                    "effective_tax_cap" => &mut tax.cap,
                    _ => return Err(Error::Invalid),
                };
                if slot.is_some() {
                    return Err(Error::Invalid);
                }
                *slot = Some(percent(value, HUNDRED)?.ok_or(Error::Invalid)?);
            }
            _ => return Err(Error::Invalid),
        }
    }

    if official.is_empty() != validity.is_none() {
        return Err(Error::Invalid);
    }

    let money = |value: Option<Decimal>| -> Result<String> {
        value.map_or(Ok(String::new()), |v| {
            money::round(v, places).map(|v| format!("{v:.width$}", width = places as usize))
        })
    };
    let mut lines = Vec::new();
    let mut missing = Vec::new();

    // The store already charges in the billing currency: nothing to convert or mark up.
    let same = purchase == billing;
    let Selection {
        rates,
        age,
        missing: no_rate,
    } = if same {
        Selection {
            rates: Vec::new(),
            age: None,
            missing: String::new(),
        }
    } else {
        select_rates(rates, &official, validity, purchase, billing)
    };
    let converted = if same {
        Some(amount)
    } else if rates.is_empty() {
        missing.push(no_rate);
        None
    } else {
        let value = rates
            .iter()
            .try_fold(amount, |sum, rate| sum.checked_mul(rate.value));
        Some(value.ok_or(Error::Range)?)
    };
    for rate in &rates {
        let [kind, source, from, to] = rate.fields;
        let value = rate.value.normalize();
        lines.push(format!(
            "rate\t{kind}\t{source}\t{from}\t{to}\t{value}\t{}",
            rate.date
        ));
    }
    if let Some(age) = age {
        lines.push(format!("age\t{age}"));
    }
    lines.push(format!("converted\t{}", money(converted)?));

    let (mode, markup_percent, origin, date) = if same {
        ("none", Some(Decimal::ZERO), "", "")
    } else {
        markup.unwrap_or(("added", None, "", ""))
    };
    let markup_amount = share(converted, markup_percent)?;
    if mode == "added" && markup_percent.is_none() {
        missing.push("missing\tmarkup".to_string());
    }
    lines.push(format!(
        "markup\t{mode}\t{}\t{}\t{origin}\t{date}",
        text(markup_percent),
        money(markup_amount)?
    ));

    let mut total = converted.map(|v| add(v, markup_amount)).transpose()?;
    let with_markup = total;
    let mut refunds = Decimal::ZERO;
    let mut has_refund = false;
    for tax in &taxes {
        let base = match tax.base {
            "principal_only" => converted,
            "markup_only" => markup_amount,
            _ => with_markup,
        };
        let charged = match (tax.percent, tax.cap) {
            (Some(percent), Some(cap)) => Some(percent.min(cap)),
            (percent, _) => percent,
        };
        let value = share(base, charged)?;
        // With an embedded markup, a tax on the markup alone has no known base.
        if charged.is_none() || (value.is_none() && converted.is_some()) {
            missing.push(format!("missing\ttax\t{}", tax.id));
        }
        total = total.map(|sum| add(sum, value)).transpose()?;
        lines.push(format!(
            "tax\t{}\t{}\t{}\t{}\t{}\t{}",
            tax.id,
            text(charged),
            tax.base,
            money(value)?,
            tax.origin,
            tax.date
        ));
        if tax.cap.is_some() {
            let saved = match (share(base, tax.percent)?, value) {
                (Some(full), Some(value)) => Some(full - value),
                _ => None,
            };
            lines.push(format!(
                "benefit\teffective_tax_cap\t{}\t{}",
                tax.id,
                money(saved)?
            ));
        }
        if tax.refund.is_some() {
            let refund = share(value, tax.refund)?;
            refunds = add(refunds, refund)?;
            has_refund |= refund.is_some();
            lines.push(format!(
                "benefit\ttax_cashback\t{}\t{}",
                tax.id,
                money(refund)?
            ));
        }
    }

    let status = match (total, missing.is_empty()) {
        (None, _) => "unavailable",
        (_, true) => "total",
        _ => "subtotal",
    };
    let display = total
        .map(|v| v.checked_div(target_scale).ok_or(Error::Range))
        .transpose()?;
    let mut result = vec![
        format!("status\t{status}"),
        format!("display\t{}", money(display)?),
        format!("total\t{}\t{billing}", money(total)?),
        format!("purchase\t{}\t{purchase}", money(Some(amount))?),
    ];
    result.append(&mut lines);
    if let (Some(total), true) = (total, has_refund) {
        result.push(format!("net\t{}", money(Some(total - refunds))?));
    }
    result.append(&mut missing);
    Ok(result.join("\n"))
}

#[cfg(test)]
mod tests {
    use super::*;

    const IOF: &str = "tax\tiof\t3.5\tconverted_plus_markup\t\t";

    fn run(header: &str, records: &[&str]) -> Vec<String> {
        purchase("20", header, records)
            .unwrap()
            .lines()
            .map(str::to_string)
            .collect()
    }

    fn check(header: &str, records: &[&str], expected: &[&str]) {
        let result = run(header, records);
        for line in expected {
            assert!(result.iter().any(|l| l == line), "{line:?} in {result:#?}");
        }
    }

    const BRL: &str = "1\t1\t2\tUSD\tBRL";
    const ONLINE: &str = "rate\treference\terapi\tUSD\tBRL\t5\t";

    #[test]
    fn manual_rate_wins_and_works_without_an_online_rate() {
        let manual = "rate\tmanual\t\tUSD\tBRL\t6\t";
        for rates in [vec![manual], vec![ONLINE, manual]] {
            check(BRL, &rates, &[manual, "converted\t120.00"]);
        }
        // Another pair, or the opposite direction, does not count.
        for other in [
            "rate\tmanual\t\tEUR\tBRL\t6\t",
            "rate\tmanual\t\tBRL\tUSD\t6\t",
        ] {
            check(BRL, &[other, ONLINE], &["converted\t100.00"]);
        }
    }

    const PTAX: &str = "official\tcentral_bank\tptax\tUSD\tBRL";

    #[test]
    fn official_rate_is_never_replaced_silently() {
        let ptax = "rate\tcentral_bank\tptax\tUSD\tBRL\t6\t2026-12-16T13:10";
        let at =
            |day: u32, reference: u8| format!("validity\tBR\t2026-12-{day}T15:00\t3\t{reference}");
        // Wednesday quote: valid until Monday, the third business day.
        for reference in [0, 1] {
            check(
                BRL,
                &[PTAX, &at(21, reference), ptax, ONLINE],
                &[ptax, "age\t3", "converted\t120.00"],
            );
        }
        check(
            BRL,
            &[PTAX, &at(22, 0), ptax, ONLINE],
            &[
                "status\tunavailable",
                "missing\trate\texpired\t2026-12-16T13:10",
            ],
        );
        check(
            BRL,
            &[PTAX, &at(22, 1), ptax, ONLINE],
            &[ONLINE, "converted\t100.00"],
        );
        check(
            BRL,
            &[PTAX, &at(21, 0), ONLINE],
            &["status\tunavailable", "missing\trate\tofficial"],
        );
        // The entered rate still comes first.
        let manual = "rate\tmanual\t\tUSD\tBRL\t7\t";
        check(
            BRL,
            &[PTAX, &at(21, 0), ptax, manual],
            &[manual, "converted\t140.00"],
        );
        // The newest of two copies wins.
        let newer = "rate\tcentral_bank\tptax\tUSD\tBRL\t5.5\t2026-12-18T13:04";
        check(BRL, &[PTAX, &at(21, 0), newer, ptax], &[newer, "age\t1"]);
        // Neither another source, a future date, nor a quote without a date is accepted.
        for other in [
            "rate\tcentral_bank\tecb\tUSD\tBRL\t6\t2026-12-21",
            "rate\tissuer\tptax\tUSD\tBRL\t6\t2026-12-21",
            "rate\tcentral_bank\tptax\tUSD\tBRL\t6\t2026-12-22",
            "rate\tcentral_bank\tptax\tUSD\tBRL\t6\t",
            "rate\tcentral_bank\tptax\tBRL\tUSD\t6\t2026-12-21",
        ] {
            check(
                BRL,
                &[PTAX, &at(21, 0), other],
                &["missing\trate\tofficial"],
            );
        }
    }

    #[test]
    fn every_official_step_is_required() {
        let header = "1\t1\t2\tEUR\tBRL";
        let step = "official\tnetwork\tmc\tEUR\tUSD";
        let ptax = "rate\tcentral_bank\tptax\tUSD\tBRL\t6\t2026-12-21";
        let network = "rate\tnetwork\tmc\tEUR\tUSD\t1.1\t2026-12-18";
        let now = "validity\tBR\t2026-12-21T15:00\t3\t1";
        let reference = "rate\treference\t\tEUR\tBRL\t6.5\t";
        check(
            header,
            &[step, PTAX, now, ptax, network, reference],
            &[network, ptax, "age\t1", "converted\t132.00"],
        );
        check(
            header,
            &[step, PTAX, now, ptax, reference],
            &[reference, "converted\t130.00"],
        );
        check(header, &[PTAX, now, ptax], &["missing\trate\tofficial"]);
        for records in [
            vec![PTAX],
            vec![now],
            vec![PTAX, now, now],
            vec![PTAX, "validity\tBR\t2026-12-21\t3\t0"],
            vec![PTAX, "validity\tBR\t2026-12-21T15:00\t31\t0"],
        ] {
            assert_eq!(
                purchase("20", BRL, &records),
                Err(Error::Invalid),
                "{records:?}"
            );
        }
    }

    #[test]
    fn unknown_parts_are_listed_and_never_become_zero() {
        check(
            BRL,
            &[ONLINE, "tax\tiof\t\tprincipal_only\t\t"],
            &[
                "status\tsubtotal",
                "total\t100.00\tBRL",
                "missing\tmarkup",
                "missing\ttax\tiof",
            ],
        );
        check(
            BRL,
            &["markup\tadded\t0\t\t", IOF],
            &[
                "status\tunavailable",
                "display\t",
                "total\t\tBRL",
                "missing\trate",
            ],
        );
        // The base of a tax on the markup is unknown when the markup is inside the rate.
        check(
            BRL,
            &[
                ONLINE,
                "markup\tembedded\t\t\t",
                "tax\tvat\t15\tmarkup_only\t\t",
            ],
            &["status\tsubtotal", "missing\ttax\tvat"],
        );
        // Explicit zero is known.
        check(
            BRL,
            &[ONLINE, "markup\tadded\t0\t\t"],
            &["status\ttotal", "total\t100.00\tBRL"],
        );
    }

    #[test]
    fn intermediate_currency_must_link_the_pair() {
        let header = "1\t1\t2\tEUR\tBRL";
        let first = "rate\tnetwork\tmc\tEUR\tUSD\t1.1\t2026-12-21";
        check(
            header,
            &[first, ONLINE],
            &[first, ONLINE, "converted\t110.00"],
        );
        check(header, &[first], &["status\tunavailable"]);
        check(header, &[ONLINE, first], &["status\tunavailable"]);
    }

    #[test]
    fn store_conversion_is_not_repeated() {
        check(
            "1\t1\t2\tBRL\tBRL",
            &[ONLINE, "markup\tadded\t4\t\t"],
            &[
                "status\ttotal",
                "converted\t20.00",
                "markup\tnone\t0\t0.00\t\t",
                "total\t20.00\tBRL",
            ],
        );
    }

    #[test]
    fn taxes_use_their_own_base_and_benefits_apply() {
        let four = "markup\tadded\t4\t\t";
        check(
            BRL,
            &[
                ONLINE,
                four,
                "tax\tvat\t15\tmarkup_only\t\t",
                "tax\trg\t30\tprincipal_only\t\t",
            ],
            &[
                "tax\tvat\t15\tmarkup_only\t0.60\t\t",
                "tax\trg\t30\tprincipal_only\t30.00\t\t",
                "total\t134.60\tBRL",
            ],
        );
        // Nubank Ultravioleta, documented in 05.03 for USD 100.
        let result = purchase(
            "100",
            BRL,
            &[
                ONLINE,
                "markup\tadded\t3.5\t\t",
                IOF,
                "benefit\ttax_cashback\tiof\t100",
            ],
        )
        .unwrap();
        for line in [
            "converted\t500.00",
            "total\t535.61\tBRL",
            "benefit\ttax_cashback\tiof\t18.11",
            "net\t517.50",
        ] {
            assert!(result.lines().any(|l| l == line), "{line:?} in {result}");
        }
        check(
            BRL,
            &[
                ONLINE,
                "markup\tembedded\t\t\t",
                IOF,
                "benefit\teffective_tax_cap\tiof\t1.10",
            ],
            &[
                "status\ttotal",
                "total\t101.10\tBRL",
                "benefit\teffective_tax_cap\tiof\t2.40",
            ],
        );
    }

    #[test]
    fn rounds_once_and_scales_only_the_display() {
        check(
            "1000\t100\t2\tUSD\tBRL",
            &[
                "rate\treference\t\tUSD\tBRL\t5.00001\t",
                "markup\tadded\t0\t\t",
            ],
            &[
                "purchase\t20000.00\tUSD",
                "total\t100000.20\tBRL",
                "display\t1000.00",
            ],
        );
        // 20 × 0.00125 = 0.025: ties go to even. The markup does not use the rounded value.
        check(
            BRL,
            &[
                "rate\treference\t\tUSD\tBRL\t0.00125\t",
                "markup\tadded\t20\t\t",
            ],
            &[
                "converted\t0.02",
                "markup\tadded\t20\t0.00\t\t",
                "total\t0.03\tBRL",
            ],
        );
    }

    #[test]
    fn rejects_ambiguous_requests() {
        let four = "markup\tadded\t4\t\t";
        for records in [
            vec!["markup\tembedded\t4\t\t"],
            vec![four, four],
            vec![IOF, IOF],
            vec!["benefit\ttax_cashback\tiof\t100"],
            vec![IOF, "benefit\ttax_cashback\tiof\t101"],
            vec!["markup\tadded\t-1\t\t"],
            vec!["markup\tadded\t1001\t\t"],
            vec!["rate\treference\t\tUSD\tBRL\t0\t"],
            vec!["tax\tiof\t3.5\tother\t\t"],
            vec![""],
        ] {
            assert_eq!(
                purchase("20", BRL, &records),
                Err(Error::Invalid),
                "{records:?}"
            );
        }
        assert_eq!(purchase("20", "1\t1\t2\tUSD", &[]), Err(Error::Invalid));
        assert_eq!(purchase("1/0", BRL, &[]), Err(Error::Invalid));
    }
}
