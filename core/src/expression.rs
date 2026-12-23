use crate::{money, Error, Result};
use rust_decimal::{
    prelude::{FromPrimitive, ToPrimitive},
    Decimal,
};

struct Parser<'a> {
    rest: &'a str,
    nodes: u8,
    /// Characters left at each plus or minus between the terms of the whole expression.
    cuts: Vec<usize>,
}

pub fn evaluate(text: &str) -> Result<Decimal> {
    parse(text).map(|(answer, _)| answer)
}

/// The expression as copied: alone (`pure`), or with its result and the unit on both sides (`sides`) or in each
/// term (`terms`). Factors stay together, since only the whole term is an amount.
pub fn formula(text: &str, style: &str, unit: &str, places: u32) -> Result<String> {
    let text = text.trim();
    let (answer, cuts) = parse(text)?;
    let unsigned = text.trim_start_matches(['+', '-', '−']);
    let plain = unsigned
        .chars()
        .all(|c| c.is_ascii_digit() || matches!(c, '.' | ','));
    let left = match style {
        "pure" => return Ok(text.to_string()),
        "terms" => {
            let mut left = String::new();
            let mut remaining = text.chars().count();
            for c in text.chars() {
                if cuts.contains(&remaining) {
                    left.truncate(left.trim_end().len());
                    left.push_str(&format!(" {unit} {c} "));
                } else if !(c.is_whitespace() && left.ends_with(' ')) {
                    left.push(c);
                }
                remaining -= 1;
            }
            left
        }
        "sides" => text.to_string(),
        _ => return Err(Error::Invalid),
    };
    if plain {
        return Ok(format!("{left} {unit}"));
    }
    let result = money::round(answer, places)?.normalize();
    Ok(format!("{left} {unit} = {result} {unit}"))
}

fn parse(text: &str) -> Result<(Decimal, Vec<usize>)> {
    if text.chars().count() > 256 {
        return Err(Error::Invalid);
    }
    let text = text.replace('×', "*").replace('÷', "/").replace('−', "-");
    let mut parser = Parser {
        rest: &text,
        nodes: 0,
        cuts: Vec::new(),
    };
    let answer = parser.expression(0, 0)?;
    if parser.rest.trim().is_empty() {
        Ok((answer, parser.cuts))
    } else {
        Err(Error::Invalid)
    }
}

impl Parser<'_> {
    fn eat(&mut self, prefix: &str) -> bool {
        let rest = self.rest.trim_start();
        if let Some(next) = rest.strip_prefix(prefix) {
            self.rest = next;
            true
        } else {
            false
        }
    }

    fn node(&mut self) -> Result<()> {
        self.nodes += 1;
        if self.nodes > 64 {
            Err(Error::Invalid)
        } else {
            Ok(())
        }
    }

    fn expression(&mut self, limit: u8, depth: u8) -> Result<Decimal> {
        if depth > 16 {
            return Err(Error::Invalid);
        }
        self.node()?;
        let mut left = if self.eat("+") {
            self.expression(5, depth + 1)?
        } else if self.eat("-") {
            -self.expression(5, depth + 1)?
        } else if self.eat("(") {
            let inside = self.expression(0, depth + 1)?;
            if !self.eat(")") {
                return Err(Error::Invalid);
            }
            inside
        } else {
            self.number()?
        };
        loop {
            let next = self.rest.trim_start();
            let op = if next.starts_with("**") {
                "**"
            } else {
                match next.as_bytes().first() {
                    Some(b'+') => "+",
                    Some(b'-') => "-",
                    Some(b'*') => "*",
                    Some(b'/') => "/",
                    Some(b'%') => "%",
                    _ => break,
                }
            };
            let (precedence, right_limit) = match op {
                "+" | "-" => (1, 2),
                "*" | "/" | "%" => (3, 4),
                _ => (6, 6),
            };
            if precedence < limit {
                break;
            }
            self.node()?;
            if depth == 0 && precedence == 1 {
                self.cuts.push(next.chars().count());
            }
            self.rest = &next[op.len()..];
            let right = self.expression(right_limit, depth + 1)?;
            left = apply(op, left, right)?;
        }
        Ok(left)
    }

    fn number(&mut self) -> Result<Decimal> {
        let rest = self.rest.trim_start();
        let end = rest
            .bytes()
            .take_while(|b| b.is_ascii_digit() || matches!(b, b'.' | b','))
            .count();
        let token = &rest[..end];
        self.rest = &rest[end..];
        let normalized = match (token.rfind('.'), token.rfind(',')) {
            (Some(dot), Some(comma)) if dot < comma => token.replace('.', "").replace(',', "."),
            (Some(_), Some(_)) => token.replace(',', ""),
            (None, Some(_)) if token.matches(',').count() == 1 => token.replace(',', "."),
            (None, Some(_)) => token.replace(',', ""),
            _ => token.to_string(),
        };
        let mut number = money::decimal(&normalized)?;
        if let Some(exponent) = self.rest.strip_prefix(['e', 'E']) {
            let digits = exponent.strip_prefix(['+', '-']).unwrap_or(exponent);
            let count = digits.bytes().take_while(u8::is_ascii_digit).count();
            if count == 0 {
                return Err(Error::Invalid);
            }
            let len = exponent.len() - digits.len() + count;
            number =
                Decimal::from_scientific(&format!("{}e{}", number.normalize(), &exponent[..len]))
                    .map_err(|_| Error::Range)?;
            self.rest = &exponent[len..];
        }
        if let Some(tail) = self.rest.trim_start().strip_prefix('%') {
            let next = tail.trim_start().as_bytes().first().copied();
            if !next.is_some_and(|b| b.is_ascii_digit() || matches!(b, b'.' | b',' | b'(')) {
                self.rest = tail;
                return number.checked_div(Decimal::from(100)).ok_or(Error::Range);
            }
        }
        Ok(number)
    }
}

fn apply(op: &str, left: Decimal, right: Decimal) -> Result<Decimal> {
    if matches!(op, "/" | "%") && right.is_zero() {
        return Err(Error::Invalid);
    }
    match op {
        "+" => left.checked_add(right),
        "-" => left.checked_sub(right),
        "*" => left.checked_mul(right),
        "/" => left.checked_div(right),
        "%" => {
            let rem = left.checked_rem(right).ok_or(Error::Range)?;
            if !rem.is_zero() && rem.is_sign_negative() != right.is_sign_negative() {
                rem.checked_add(right)
            } else {
                Some(rem)
            }
        }
        "**" => return power(left, right),
        _ => return Err(Error::Invalid),
    }
    .ok_or(Error::Range)
}

fn power(mut base: Decimal, exponent: Decimal) -> Result<Decimal> {
    if base.abs() > Decimal::from(1_000_000)
        || exponent.abs() > Decimal::from(100)
        || (base.is_zero() && exponent.is_sign_negative())
        || (base.is_sign_negative() && !exponent.fract().is_zero())
    {
        return Err(Error::Invalid);
    }
    if !exponent.fract().is_zero() {
        // Fractional powers are approximate calculator results. Monetary
        // operations and integer powers never pass through binary floats.
        let base = base.to_f64().ok_or(Error::Range)?;
        let exponent = exponent.to_f64().ok_or(Error::Range)?;
        return Decimal::from_f64(base.powf(exponent)).ok_or(Error::Range);
    }
    let signed = exponent.to_i32().ok_or(Error::Range)?;
    if signed < 0 {
        base = Decimal::ONE.checked_div(base).ok_or(Error::Range)?;
    }
    let mut n = signed.unsigned_abs();
    let mut product = Decimal::ONE;
    while n > 0 {
        if n % 2 == 1 {
            product = product.checked_mul(base).ok_or(Error::Range)?;
        }
        n /= 2;
        if n > 0 {
            base = base.checked_mul(base).ok_or(Error::Range)?;
        }
    }
    Ok(product)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn copies_the_formula_in_each_style() {
        let check = |text: &str, sides: &str, terms: &str| {
            assert_eq!(formula(text, "pure", "USD", 2).unwrap(), text.trim());
            assert_eq!(formula(text, "sides", "USD", 2).unwrap(), sides);
            assert_eq!(formula(text, "terms", "USD", 2).unwrap(), terms);
        };
        check("10+5", "10+5 USD = 15 USD", "10 USD + 5 USD = 15 USD");
        check(
            " 10 − 5×2 ",
            "10 − 5×2 USD = 0 USD",
            "10 USD − 5×2 USD = 0 USD",
        );
        check(
            "(10+5)*-2",
            "(10+5)*-2 USD = -30 USD",
            "(10+5)*-2 USD = -30 USD",
        );
        check(
            "-1,50+1e-2",
            "-1,50+1e-2 USD = -1.49 USD",
            "-1,50 USD + 1e-2 USD = -1.49 USD",
        );
        check("10/3", "10/3 USD = 3.33 USD", "10/3 USD = 3.33 USD");
        check("1.234,50", "1.234,50 USD", "1.234,50 USD");
        check("-5", "-5 USD", "-5 USD");
        assert_eq!(
            formula("0.1+0.2", "terms", "sat", 8).unwrap(),
            "0.1 sat + 0.2 sat = 0.3 sat"
        );
        assert!(formula("10+", "sides", "USD", 2).is_err());
        assert!(formula("10+5", "other", "USD", 2).is_err());
    }
}
