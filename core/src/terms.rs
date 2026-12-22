//! Chooses the revision of a tariff or tax that is in force on a given day.

use crate::{calendar, Error, Result};
use rust_decimal::Decimal;

pub struct Term {
    pub percent: Option<Decimal>,
    pub from: Option<i64>,
    /// Last day in force.
    pub until: Option<i64>,
    /// First day on which the source could not be confirmed again.
    pub unconfirmed: Option<i64>,
}

pub enum State {
    /// `deadline` is the last day of the tolerance, when it is running.
    InForce {
        term: usize,
        deadline: Option<i64>,
    },
    Out {
        reason: &'static str,
        date: i64,
    },
}

/// A start counts as news for this long.
const NEWS_DAYS: i64 = 30;

/// `tolerance` is in business days. Taxes have none: they follow their legal dates only.
pub fn resolve(
    terms: &[Term],
    revoked: &[i64],
    market: &str,
    today: i64,
    tolerance: Option<u32>,
) -> Result<State> {
    if tolerance.is_none() && terms.iter().any(|t| t.unconfirmed.is_some()) {
        return Err(Error::Invalid);
    }
    let started = |t: &Term| t.from.is_none_or(|from| from <= today);
    let Some((index, term)) = terms
        .iter()
        .enumerate()
        .filter(|(_, t)| started(t))
        .max_by_key(|(_, t)| t.from)
    else {
        let date = terms.iter().filter_map(|t| t.from).min();
        return Ok(State::Out {
            reason: "scheduled",
            date: date.ok_or(Error::Invalid)?,
        });
    };
    // Only a revision that starts on or after the revocation can be used again.
    let revocation = revoked
        .iter()
        .filter(|day| **day <= today && term.from.is_none_or(|from| from < **day))
        .max();
    if let Some(day) = revocation {
        return Ok(State::Out {
            reason: "revoked",
            date: *day,
        });
    }
    let ended = term.until.filter(|day| *day < today);
    let pending = term.unconfirmed.filter(|day| *day <= today);
    let Some(since) = ended.into_iter().chain(pending).min() else {
        return Ok(State::InForce {
            term: index,
            deadline: None,
        });
    };
    let deadline = match tolerance {
        Some(days) => calendar::add_business_days(market, since, days).ok_or(Error::Invalid)?,
        None => since,
    };
    Ok(if today <= deadline {
        State::InForce {
            term: index,
            deadline: Some(deadline),
        }
    } else {
        State::Out {
            reason: "expired",
            date: deadline,
        }
    })
}

/// Recent and future changes, as the kind, the first day and the percentage.
pub fn news(
    terms: &[Term],
    state: &State,
    today: i64,
) -> Vec<(&'static str, i64, Option<Decimal>)> {
    let mut news = Vec::new();
    if let State::InForce { term, .. } = state {
        let term = &terms[*term];
        if let Some(from) = term.from.filter(|from| today - from < NEWS_DAYS) {
            news.push(("changed", from, term.percent));
        }
    }
    let next = terms
        .iter()
        .filter_map(|t| t.from.filter(|from| *from > today).map(|from| (from, t)))
        .min_by_key(|(from, _)| *from);
    if let Some((from, term)) = next {
        news.push(("scheduled", from, term.percent));
    }
    news
}
