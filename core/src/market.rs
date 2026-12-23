use crate::{Error, Result};
use std::cmp::Ordering;

const PERIODS: &[&str] = &[
    "hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "30y",
];
const SHORT: &str = "hour day week 15d month 3m 6m year";
const FIAT: &[&str] = &["yahoo", "frankfurter", "awesome", "bcb", "boc"];
const CRYPTO: &[&str] = &["coingecko", "yahoo_crypto", "binance", "kraken"];
const SYSTEMS: &[&str] = &["linux", "android", "windows", "macos", "ios"];

fn supports(source: &str, period: &str) -> bool {
    let available = match source {
        "yahoo" => "hour day week 15d month 3m 6m year decade 15y 20y custom",
        "awesome" => "week 15d month 3m 6m year",
        "frankfurter" => "week 15d month 3m 6m year decade 15y 20y custom",
        "bcb" => "week 15d month 3m 6m year decade 15y 20y 30y custom",
        "boc" => "week 15d month 3m 6m year decade custom",
        "coingecko" | "kraken" => SHORT,
        "binance" => "hour day week 15d month 3m 6m year decade custom",
        "yahoo_crypto" => "hour day week 15d month 3m 6m year decade 15y 20y custom",
        _ => "",
    };
    available
        .split_ascii_whitespace()
        .any(|value| value == period)
}

pub fn quote_sources(source: &str, crypto: bool, fallback: bool) -> Vec<&str> {
    let pool: &[&str] = if crypto {
        &["coingecko", "binance", "yahoo_crypto", "kraken"]
    } else {
        &["erapi", "yahoo", "frankfurter"]
    };
    let mut sources = vec![source];
    if fallback {
        sources.extend(pool.iter().copied().filter(|&item| item != source));
    }
    sources
}

fn near(period: &str) -> Vec<&'static str> {
    let Some(index) = PERIODS.iter().position(|&candidate| candidate == period) else {
        return PERIODS.to_vec();
    };
    let mut result = Vec::new();
    for distance in 1..PERIODS.len() {
        result.extend(PERIODS.get(index + distance).copied());
        result.extend(
            index
                .checked_sub(distance)
                .map(|previous| PERIODS[previous]),
        );
    }
    result
}

pub fn history_attempts<'a>(
    preferred: &'a str,
    period: &'a str,
    crypto: bool,
    explicit: bool,
) -> Vec<(&'a str, &'a str)> {
    let pool = if crypto { CRYPTO } else { FIAT };
    let mut attempts = Vec::new();
    let mut add = |source, period| {
        if supports(source, period) && !attempts.contains(&(source, period)) {
            attempts.push((source, period));
        }
    };
    add(preferred, period);
    if explicit {
        for &source in pool {
            add(source, period);
        }
    }
    if period != "year" {
        add(preferred, "year");
    }
    for candidate in near(period).into_iter().chain(near("year")) {
        if candidate != period {
            add(preferred, candidate);
        }
    }
    for &source in pool {
        if source != preferred {
            add(source, "year");
            add(source, period);
            for candidate in near("year") {
                add(source, candidate);
            }
        }
    }
    attempts
}

#[derive(Clone, Copy, Eq, Ord, PartialEq, PartialOrd)]
struct Version {
    parts: [u32; 4],
    revision: u32,
}

fn parse_version(tag: &str) -> Result<Version> {
    let version = tag.strip_prefix('v').unwrap_or(tag);
    let (parts, revision) = match version.split_once("-r") {
        Some((parts, revision)) => {
            let revision = parse_number(revision)?;
            if revision == 0 {
                return Err(Error::Invalid);
            }
            (parts, revision)
        }
        None => (version, 0),
    };
    let mut version = Version {
        parts: [0; 4],
        revision,
    };
    let mut count = 0;
    for part in parts.split('.') {
        *version.parts.get_mut(count).ok_or(Error::Invalid)? = parse_number(part)?;
        count += 1;
    }
    if count < 2 {
        return Err(Error::Invalid);
    }
    Ok(version)
}

fn parse_number(text: &str) -> Result<u32> {
    if text.is_empty() || !text.bytes().all(|c| c.is_ascii_digit()) {
        return Err(Error::Invalid);
    }
    text.parse().map_err(|_| Error::Range)
}

pub fn update_available(
    platform: &str,
    current: &str,
    candidate: &str,
    experimental: bool,
    prerelease: bool,
    draft: bool,
) -> Result<bool> {
    if !SYSTEMS.contains(&platform) {
        return Err(Error::Invalid);
    }
    let stem = format!("{platform}-");
    let current = parse_version(current.strip_prefix(&stem).unwrap_or(current))?;
    if draft || (prerelease && !experimental) {
        return Ok(false);
    }
    let matched = candidate
        .strip_prefix(&stem)
        .filter(|tag| tag.starts_with('v'));
    let legacy = !prerelease && candidate.starts_with('v') && !candidate.contains('-');
    let candidate = match matched {
        Some(version) => parse_version(version)?,
        None if legacy => parse_version(candidate)?,
        None => return Ok(false),
    };
    Ok(candidate.cmp(&current) == Ordering::Greater)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn maintains_history_precedence_and_provider_capabilities() {
        let explicit = history_attempts("awesome", "30y", false, true);
        assert_eq!(explicit.first(), Some(&("bcb", "30y")));
        let automatic = history_attempts("awesome", "hour", false, false);
        assert_eq!(automatic.first(), Some(&("awesome", "year")));
        assert!(
            automatic
                .iter()
                .position(|p| *p == ("awesome", "week"))
                .unwrap()
                < automatic.iter().position(|p| p.0 == "yahoo").unwrap()
        );
        let crypto = history_attempts("wise", "custom", true, true);
        assert_eq!(
            &crypto[..2],
            &[("yahoo_crypto", "custom"), ("binance", "custom")]
        );
        assert!(crypto
            .iter()
            .all(|(source, period)| CRYPTO.contains(source) && supports(source, period)));
        let mut unique = crypto.clone();
        unique.sort_unstable();
        unique.dedup();
        assert_eq!(unique.len(), crypto.len());
    }
}
