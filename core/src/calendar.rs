//! Business days since a quote, in the market that publishes it.

/// Days since 1970-01-01 (Gregorian).
fn to_days(year: i64, month: i64, day: i64) -> i64 {
    let year = if month <= 2 { year - 1 } else { year };
    let era = year.div_euclid(400);
    let of_era = year.rem_euclid(400);
    let of_year = (153 * ((month + 9) % 12) + 2) / 5 + day - 1;
    era * 146_097 + of_era * 365 + of_era / 4 - of_era / 100 + of_year - 719_468
}

fn from_days(days: i64) -> (i64, i64, i64) {
    let days = days + 719_468;
    let era = days.div_euclid(146_097);
    let of_era = days.rem_euclid(146_097);
    let year = (of_era - of_era / 1460 + of_era / 36_524 - of_era / 146_096) / 365;
    let of_year = of_era - (365 * year + year / 4 - year / 100);
    let shifted = (5 * of_year + 2) / 153;
    let month = if shifted < 10 {
        shifted + 3
    } else {
        shifted - 9
    };
    let day = of_year - (153 * shifted + 2) / 5 + 1;
    (year + era * 400 + i64::from(month <= 2), month, day)
}

fn number(text: &str) -> Option<i64> {
    text.bytes()
        .all(|c| c.is_ascii_digit())
        .then(|| text.parse().ok())?
}

/// Reads the `YYYY-MM-DD` at the start of a date or timestamp.
pub fn date(text: &str) -> Option<i64> {
    let (year, month, day) = (text.get(..4)?, text.get(5..7)?, text.get(8..10)?);
    let separators = (text.get(4..5)?, text.get(7..8)?);
    let ends = matches!(text.as_bytes().get(10), None | Some(b'T' | b' '));
    if separators != ("-", "-") || !ends {
        return None;
    }
    let parts = (number(year)?, number(month)?, number(day)?);
    let days = to_days(parts.0, parts.1, parts.2);
    (from_days(days) == parts).then_some(days)
}

/// Reads a UTC `YYYY-MM-DDTHH:MM` as minutes since 1970.
pub fn minutes(text: &str) -> Option<i64> {
    if text.len() != 16 || text.get(10..11) != Some("T") || text.get(13..14) != Some(":") {
        return None;
    }
    let (hour, minute) = (number(text.get(11..13)?)?, number(text.get(14..16)?)?);
    (hour < 24 && minute < 60).then_some(date(text)? * 1440 + hour * 60 + minute)
}

fn easter(year: i64) -> i64 {
    let a = year % 19;
    let (b, c) = (year / 100, year % 100);
    let h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30;
    let l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7;
    let m = (a + 11 * h + 22 * l) / 451;
    let n = h + l - 7 * m + 114;
    to_days(year, n / 31, n % 31 + 1)
}

/// The first `weekday` (0 is Monday) of the month on or after a day, at a minute of standard time.
struct Change(i64, i64, i64, i64);

struct Market<'a> {
    /// Standard time, in minutes from UTC.
    offset: i64,
    /// Start and end of daylight saving time.
    summer: Option<(Change, Change)>,
    weekend: [i64; 2],
    code: &'a str,
}

/// `US2027 0101 0118 ...`: weekdays without banking, from tools/holidays_table.py.
/// shortcut: 2026 to 2035, later years have only weekends. Run the tool every year.
const HOLIDAYS: &str = include_str!("holidays.txt");

/// Civil time of the financial center. `EU` stands for the euro area as a whole.
fn market(code: &str) -> Option<Market<'_>> {
    let hours = match code {
        "NZ" => 12,
        "AU" => 10,
        "JP" | "KR" => 9,
        "CN" | "HK" | "MY" | "PH" | "SG" | "TW" => 8,
        "ID" | "TH" => 7,
        "AE" => 4,
        "RU" | "SA" | "TR" => 3,
        "BG" | "CY" | "EE" | "FI" | "GR" | "IL" | "LT" | "LV" | "ZA" => 2,
        "AT" | "BE" | "CH" | "CZ" | "DE" | "DK" | "ES" | "EU" | "FR" | "HR" | "HU" | "IT"
        | "LI" | "LU" | "MT" | "NL" | "NO" | "PL" | "SE" | "SI" | "SK" => 1,
        "GB" | "IE" | "PT" => 0,
        "AR" | "BR" | "PY" | "UY" => -3,
        "CL" => -4,
        "CA" | "CO" | "EC" | "PA" | "PE" | "US" => -5,
        "MX" | "SV" => -6,
        "IN" => 5,
        _ => return None,
    };
    let offset = hours * 60 + if code == "IN" { 30 } else { 0 };
    let sunday = |month, day, minute| Change(month, day, 6, minute);
    let summer = match code {
        "CA" | "US" => Some((sunday(3, 8, 120), sunday(11, 1, 60))),
        "AU" => Some((sunday(10, 1, 120), sunday(4, 1, 120))),
        "NZ" => Some((sunday(9, 24, 120), sunday(4, 1, 120))),
        "CL" => Some((sunday(9, 2, 0), sunday(4, 2, -60))),
        "IL" => Some((Change(3, 23, 4, 120), sunday(10, 25, 60))),
        "ZA" | "RU" | "TR" | "SA" | "AE" => None,
        // The whole of Europe changes at 01:00 UTC.
        _ if (0..=120).contains(&offset) => {
            Some((sunday(3, 25, 60 + offset), sunday(10, 25, 60 + offset)))
        }
        _ => None,
    };
    let weekend = match code {
        "IL" | "SA" => [4, 5],
        _ => [5, 6],
    };
    Some(Market {
        offset,
        summer,
        weekend,
        code,
    })
}

/// 0 is Monday. 1970-01-01 was a Thursday.
fn weekday(day: i64) -> i64 {
    (day + 3).rem_euclid(7)
}

impl Market<'_> {
    fn today(&self, now: i64) -> i64 {
        let standard = now + self.offset;
        let (year, _, _) = from_days(standard.div_euclid(1440));
        let at = |Change(month, day, wanted, minute): &Change| {
            let first = to_days(year, *month, *day);
            (first + (wanted - weekday(first)).rem_euclid(7)) * 1440 + minute
        };
        let summer = self.summer.as_ref().is_some_and(|(start, end)| {
            let (start, end) = (at(start), at(end));
            if start < end {
                (start..end).contains(&standard)
            } else {
                !(end..start).contains(&standard)
            }
        });
        (standard + if summer { 60 } else { 0 }).div_euclid(1440)
    }

    fn is_business_day(&self, day: i64) -> bool {
        if self.weekend.contains(&weekday(day)) {
            return false;
        }
        let (year, month, of_month) = from_days(day);
        let from_easter = day - easter(year);
        let fixed = (month, of_month);
        match self.code {
            // National bank holidays, with Carnival and Corpus Christi.
            "BR" => {
                !matches!(from_easter, -48 | -47 | -2 | 60)
                    && !matches!(
                        fixed,
                        (1, 1)
                            | (4, 21)
                            | (5, 1)
                            | (9, 7)
                            | (10, 12)
                            | (11, 2)
                            | (11, 15)
                            | (12, 25)
                    )
                    && !(fixed == (11, 20) && year >= 2024)
            }
            // TARGET closing days.
            "EU" => {
                !matches!(from_easter, -2 | 1)
                    && !matches!(fixed, (1, 1) | (5, 1) | (12, 25) | (12, 26))
            }
            code => {
                let key = format!("{code}{year} ");
                let date = format!("{month:02}{of_month:02}");
                !HOLIDAYS
                    .lines()
                    .find_map(|line| line.strip_prefix(&key))
                    .is_some_and(|days| days.split(' ').any(|day| day == date))
            }
        }
    }
}

/// The date in the market at a UTC minute.
pub fn today(code: &str, now: i64) -> Option<i64> {
    Some(market(code)?.today(now))
}

/// Business days after the quote date until now. `None` for a future date or an unknown market.
pub fn age(code: &str, quote: i64, now: i64) -> Option<u32> {
    let market = market(code)?;
    let today = market.today(now);
    if quote > today {
        return None;
    }
    // Every validity limit is far below 60 days.
    let days = (quote + 1..=today.min(quote + 60)).filter(|day| market.is_business_day(*day));
    Some(days.count() as u32)
}

pub fn add_business_days(code: &str, day: i64, count: u32) -> Option<i64> {
    let market = market(code)?;
    let mut days = (day + 1..).filter(|day| market.is_business_day(*day));
    match count {
        0 => Some(day),
        _ => days.nth(count as usize - 1),
    }
}

pub fn format(day: i64) -> String {
    let (year, month, day) = from_days(day);
    format!("{year:04}-{month:02}-{day:02}")
}

#[cfg(test)]
mod tests {
    use super::*;

    fn check(market: &str, quote: &str, now: &str, expected: Option<u32>) {
        let result = age(market, date(quote).unwrap(), minutes(now).unwrap());
        assert_eq!(result, expected, "{market} {quote} {now}");
    }

    #[test]
    fn counts_only_business_days_of_the_market() {
        check("BR", "2026-12-21", "2026-12-21T20:00", Some(0));
        check("BR", "2026-12-18", "2026-12-21T12:00", Some(1)); // weekend
        check("BR", "2026-12-24", "2026-12-28T12:00", Some(1)); // Christmas, then weekend
        check("BR", "2026-02-13", "2026-02-18T12:00", Some(1)); // Carnival
        check("EU", "2026-02-13", "2026-02-18T12:00", Some(3));
        check("BR", "2026-04-02", "2026-04-06T12:00", Some(1)); // Good Friday
        check("EU", "2026-04-02", "2026-04-07T12:00", Some(1)); // and Easter Monday
        check("BR", "2026-06-03", "2026-06-05T12:00", Some(1)); // Corpus Christi
        check("BR", "2020-01-01", "2026-06-05T12:00", Some(40));
    }

    #[test]
    fn uses_the_local_date_of_the_market() {
        check("BR", "2026-12-21", "2026-12-22T02:59", Some(0));
        check("BR", "2026-12-21", "2026-12-22T03:00", Some(1));
        check("BR", "2026-12-22", "2026-12-22T02:59", None); // still the 21st in Brasília
        check("XX", "2026-12-21", "2026-12-21T12:00", None);
        check("EU", "2026-07-01", "2026-07-01T22:30", Some(1)); // summer time
        check("US", "2026-12-24", "2026-12-29T15:00", Some(2)); // Christmas on Friday
        check("SA", "2026-12-24", "2026-12-27T12:00", Some(1)); // Friday and Saturday off
    }

    /// The apps ask for an earlier purchase at 10:59 UTC of its date.
    #[test]
    fn at_10_59_utc_every_market_is_on_the_same_date() {
        let codes = "AE AR AT AU BE BG BR CA CH CL CN CO CY CZ DE DK EC EE ES EU FI FR GB GR HK HR HU ID IE IL IN \
                     IT JP KR LI LT LU LV MT MX MY NL NO NZ PA PE PH PL PT PY RU SA SE SG SI SK SV TH TR TW US UY ZA";
        let first = date("2024-01-01").unwrap();
        for code in codes.split_whitespace() {
            for day in first..first + 366 {
                assert_eq!(today(code, day * 1440 + 10 * 60 + 59), Some(day), "{code}");
            }
        }
    }

    #[test]
    fn a_deadline_skips_national_holidays() {
        let check = |code, day: &str, expected: &str| {
            let end = add_business_days(code, date(day).unwrap(), 3).unwrap();
            assert_eq!(format(end), expected, "{code}");
        };
        check("BR", "2026-12-23", "2026-12-29");
        check("ZA", "2026-12-23", "2026-12-29"); // 26 December is a Saturday
        check("GB", "2026-12-23", "2026-12-30"); // and moves to Monday
        check("CN", "2027-02-04", "2027-02-17"); // Spring Festival
        check("FR", "2027-07-13", "2027-07-19"); // not a TARGET closing day
        check("FR", "2027-03-25", "2027-04-01"); // only a TARGET closing day
    }

    #[test]
    fn rejects_impossible_dates() {
        for text in [
            "2026-02-29",
            "2026-13-01",
            "2026-1-01",
            "21/12/2026",
            "",
            "2026-12-21x",
            "+026-12-21",
            "2026–12-21",
        ] {
            assert_eq!(date(text), None, "{text}");
        }
        assert_eq!(date("2024-02-29 13:00"), Some(to_days(2024, 2, 29)));
        for text in ["2026-12-21", "2026-12-21T24:00", "2026-12-21 10:00"] {
            assert_eq!(minutes(text), None, "{text}");
        }
        for day in -200_000..200_000 {
            let (y, m, d) = from_days(day);
            assert_eq!(to_days(y, m, d), day);
        }
    }
}
