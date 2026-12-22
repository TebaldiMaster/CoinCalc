//! Accepts signed card catalogs and turns a card rule into the records of a purchase.
//! The checks and their order follow `docs/distribution-security.md` in CoinCalc-Data.

use crate::{money, Error, Result};
use ed25519_compact::{PublicKey, Signature};
use hmac_sha256::Hash;
use serde_json::Value;

/// Main and reserve public keys. Never take them from a downloaded catalog.
const TRUSTED_KEYS: [&str; 2] = [
    "OCzpbPGPDhMHTL0gfSjvU860juzBq/9xk3CsEDAusGU=",
    "VFdCSdXR4m8AoBmc4cJztGpfn6Vr6AzRiToP/kWp/uA=",
];
const SCHEMA_VERSION: u64 = 1;
/// The newest `min_core_version` that this core can read.
const READER_VERSION: [u32; 3] = [0, 5, 3];

fn base64(text: &str) -> Option<Vec<u8>> {
    let digits = text.trim_end_matches('=');
    if !text.len().is_multiple_of(4) || text.len() - digits.len() > 2 {
        return None;
    }
    let (mut bits, mut count, mut bytes) = (0u32, 0, Vec::new());
    for c in digits.bytes() {
        let value = match c {
            b'A'..=b'Z' => c - b'A',
            b'a'..=b'z' => c - b'a' + 26,
            b'0'..=b'9' => c - b'0' + 52,
            b'+' => 62,
            b'/' => 63,
            _ => return None,
        };
        bits = (bits << 6 | u32::from(value)) & 0xffff;
        count += 6;
        if count >= 8 {
            count -= 8;
            bytes.push((bits >> count) as u8);
        }
    }
    Some(bytes)
}

fn sha256(bytes: &[u8]) -> String {
    Hash::hash(bytes)
        .iter()
        .map(|b| format!("{b:02x}"))
        .collect()
}

/// `2026.12.22-r10` is newer than `2026.12.22-r9`.
fn version(text: &str) -> Option<[u32; 4]> {
    let (date, revision) = text.split_once("-r")?;
    let mut parts = date.split('.').chain([revision]);
    let mut next = || {
        let part = parts.next()?;
        (!part.is_empty() && part.bytes().all(|c| c.is_ascii_digit())).then(|| part.parse().ok())?
    };
    let result = [next()?, next()?, next()?, next()?];
    parts.next().is_none().then_some(result)
}

/// The key names the file in the local store and in the release, so its shape is fixed.
fn file_key(key: &str) -> bool {
    let mut parts = key.split('/');
    let folder = parts.next().unwrap_or_default();
    let name = parts.next();
    !folder.is_empty()
        && folder.bytes().all(|c| c.is_ascii_lowercase())
        && name.is_none_or(|n| !n.is_empty() && n.bytes().all(|c| c.is_ascii_alphabetic()))
        && parts.next().is_none()
}

fn signed(manifest: &str, signatures: &str, trusted: &[&str]) -> bool {
    let Ok(file) = serde_json::from_str::<Value>(signatures) else {
        return false;
    };
    let entries = file["signatures"].as_array();
    entries.into_iter().flatten().any(|entry| {
        let signature = entry["signature"].as_str().and_then(base64);
        let Some(signature) = signature.and_then(|s| Signature::from_slice(&s).ok()) else {
            return false;
        };
        trusted.iter().any(|key| {
            let raw = base64(key).unwrap_or_default();
            entry["key_id"].as_str() == Some(&sha256(&raw)[..16])
                && PublicKey::from_slice(&raw).is_ok_and(|k| k.verify(manifest, &signature).is_ok())
        })
    })
}

fn accept(
    origin: &str,
    installed: [&str; 2],
    package: &str,
    trusted: &[&str],
) -> std::result::Result<String, &'static str> {
    let package: Value = serde_json::from_str(package).map_err(|_| "incomplete")?;
    let raw = package["manifest"].as_str().ok_or("incomplete")?;
    // The catalog inside the app has the protection of the app package.
    if origin != "bundled" {
        let signatures = package["signatures"].as_str().ok_or("incomplete")?;
        if !signed(raw, signatures, trusted) {
            return Err("signature");
        }
    }
    let manifest: Value = serde_json::from_str(raw).map_err(|_| "incompatible")?;
    let reader = manifest["min_core_version"].as_str().and_then(|v| {
        let parts: Option<Vec<u32>> = v.split('.').map(|n| n.parse().ok()).collect();
        parts
    });
    if manifest["schema_version"] != SCHEMA_VERSION
        || reader.is_none_or(|needed| needed[..] > READER_VERSION[..])
    {
        return Err("incompatible");
    }
    let name = manifest["catalog_version"].as_str().unwrap_or_default();
    let new = version(name).ok_or("incompatible")?;
    let digest = sha256(raw.as_bytes());
    let [installed_version, installed_digest] = installed;
    if !installed_version.is_empty() {
        let old = version(installed_version).ok_or("incompatible")?;
        if new < old || (new == old && digest != installed_digest) {
            return Err("regressive");
        }
    }
    let mut lines = vec![format!("accepted\t{name}\t{digest}")];
    for (key, file) in manifest["files"].as_object().ok_or("incompatible")? {
        let sha = file["sha256"].as_str().unwrap_or_default();
        let hex = sha.len() == 64 && sha.bytes().all(|c| matches!(c, b'0'..=b'9' | b'a'..=b'f'));
        let since = file["version"].as_str().unwrap_or_default();
        if !file_key(key) || file["path"].as_str() != Some(&format!("{key}.json")) || !hex {
            return Err("tampered");
        }
        version(since).ok_or("incompatible")?;
        let bytes = file["bytes"].as_u64().ok_or("incompatible")?;
        lines.push(format!("file\t{key}\t{sha}\t{bytes}\t{since}"));
    }
    Ok(lines.join("\n"))
}

pub fn manifest(origin: &str, version: &str, digest: &str, package: &str) -> Result<String> {
    if !matches!(origin, "bundled" | "signed") {
        return Err(Error::Invalid);
    }
    Ok(accept(origin, [version, digest], package, &TRUSTED_KEYS)
        .unwrap_or_else(|reason| format!("rejected\t{reason}")))
}

pub fn file_matches(sha: &str, bytes: &str, content: &str) -> Result<bool> {
    let bytes: usize = bytes.parse().map_err(|_| Error::Invalid)?;
    let content: String = serde_json::from_str(content).map_err(|_| Error::Invalid)?;
    Ok(content.len() == bytes && sha256(content.as_bytes()) == sha)
}

/// Text for one field of a record. Null is an unknown value.
fn field(value: &Value) -> Result<&str> {
    match value {
        Value::Null => Ok(""),
        Value::String(text) if !text.chars().any(char::is_control) => Ok(text),
        _ => Err(Error::Invalid),
    }
}

fn list(value: &Value) -> &[Value] {
    value.as_array().map_or(&[], Vec::as_slice)
}

/// The quotes that the card contract requires, in conversion order.
fn steps<'a>(rule: &'a Value, purchase: &'a str, billing: &'a str) -> Result<Vec<[&'a str; 4]>> {
    let model = &rule["fx_model"];
    let last = match field(&model["base_rate_kind"])? {
        "network" => ["network", field(&rule["network_id"])?, purchase, billing],
        "central_bank_ecb" => ["central_bank", "ecb", purchase, billing],
        "central_bank_ptax" => ["central_bank", "bcb", "USD", billing],
        // Without automatic collection, the contract still requires the quote of the issuer.
        "issuer_daily_series" | "issuer_waf_fallback" => {
            let from = match field(&model["intermediate_currency"])? {
                "" => purchase,
                currency => currency,
            };
            ["issuer", field(&rule["issuer_id"])?, from, billing]
        }
        _ => return Err(Error::Invalid),
    };
    if last[2] == purchase {
        return Ok(vec![last]);
    }
    // The network makes the first conversion. In Brazil the Central Bank table estimates it.
    let first = if billing == "BRL" {
        ["central_bank", "bcb", purchase, last[2]]
    } else {
        ["network", field(&rule["network_id"])?, purchase, last[2]]
    };
    Ok(vec![first, last])
}

/// The quote for a step, when the catalog has it.
fn feed_rate(feeds: &Value, [kind, source, from, to]: [&str; 4]) -> Result<Option<String>> {
    let quote = |feed: &Value, rate: String| -> Result<Option<String>> {
        let date = field(&feed["quote_date"])?;
        Ok((!rate.is_empty() && !date.is_empty())
            .then(|| format!("rate\t{kind}\t{source}\t{from}\t{to}\t{rate}\t{date}")))
    };
    if source == "ecb" {
        let feed = &feeds["fx.cb.ecb_daily"];
        let per_euro = |code: &str| match code {
            "EUR" => Ok(Some(rust_decimal::Decimal::ONE)),
            _ => match field(&feed["rates"][code])? {
                "" => Ok(None),
                rate => money::decimal(rate).map(Some),
            },
        };
        let (Some(from), Some(to)) = (per_euro(from)?, per_euro(to)?) else {
            return Ok(None);
        };
        return quote(feed, money::cross_rate(to, from)?.normalize().to_string());
    }
    for (id, feed) in feeds.as_object().into_iter().flatten() {
        let same_source = match kind {
            "issuer" => !id.starts_with("fx.cb.") && field(&feed["issuer_id"])? == source,
            _ => source == "bcb" && id == "fx.cb.bcb_ptax",
        };
        if same_source
            && field(&feed["base_currency"])? == from
            && field(&feed["quote_currency"])? == to
        {
            return quote(feed, field(&feed["rate"])?.to_string());
        }
    }
    Ok(None)
}

/// The revisions of one percentage, as `term` lines.
fn terms(
    target: &str,
    rule: &Value,
    percent: &str,
    key: &str,
    lines: &mut Vec<String>,
) -> Result<()> {
    let day = |value: &Value, name: &str| field(&value[name]).map(str::to_string);
    let since = day(rule, "unconfirmed_since")?;
    let (from, until) = (day(rule, "valid_from")?, day(rule, "valid_until")?);
    lines.push(format!(
        "term\t{target}\t{percent}\t{from}\t{until}\t{since}"
    ));
    for next in list(&rule["scheduled_revisions"]) {
        let percent = field(&next[key])?;
        let (from, until) = (day(next, "valid_from")?, day(next, "valid_until")?);
        lines.push(format!("term\t{target}\t{percent}\t{from}\t{until}\t"));
    }
    Ok(())
}

pub fn card_records(header: &str, data: &str) -> Result<String> {
    let header: Vec<_> = header.split('\t').collect();
    let [purchase, billing, market, now, tolerance, quote_days, spread, tax, reference] =
        header[..]
    else {
        return Err(Error::Invalid);
    };
    let data: Value = serde_json::from_str(data).map_err(|_| Error::Invalid)?;
    let rule = &data["rule"];
    let model = &rule["fx_model"];
    let mut lines = Vec::new();
    let mut dated = Vec::new();

    if !rule.is_null() {
        let steps = steps(rule, purchase, billing)?;
        for step in &steps {
            lines.extend(feed_rate(&data["feeds"], *step)?);
        }
        lines.extend(
            steps
                .iter()
                .map(|step| format!("official\t{}", step.join("\t"))),
        );
        lines.push(format!(
            "validity\t{market}\t{now}\t{quote_days}\t{reference}"
        ));

        // The core has no fixed fees, so a rule with one has an unknown cost.
        let percent = match field(&model["markup_mode"])? {
            _ if !model["fixed_fee_amount"].is_null() => "",
            "added" => field(&model["markup_pct"])?,
            "zero" => "0",
            _ => "",
        };
        terms("markup", rule, percent, "markup_pct", &mut dated)?;
    }
    let embedded = spread.is_empty() && model["markup_mode"] == "embedded";
    let mode = if embedded { "embedded" } else { "added" };
    let origin = |entered: &str| {
        if entered.is_empty() {
            "catalog"
        } else {
            "manual"
        }
    };
    lines.push(format!("markup\t{mode}\t{spread}\t{}\t", origin(spread)));

    let applicable = list(if rule.is_null() {
        &data["tax_rule_ids"]
    } else {
        &rule["tax_rule_ids"]
    });
    let ids: Vec<_> = applicable.iter().map(field).collect::<Result<_>>()?;
    if ids.is_empty() || !tax.is_empty() {
        let id = ids.first().unwrap_or(&"local");
        let origin = origin(tax);
        lines.push(format!(
            "tax\t{id}\t{tax}\tconverted_plus_markup\t{origin}\t"
        ));
    } else {
        for id in &ids {
            let known = list(&data["taxes"])
                .iter()
                .find(|t| t["tax_rule_id"] == *id && t["status"] == "active");
            let base = match known {
                Some(tax) => {
                    terms(id, tax, field(&tax["rate_pct"])?, "rate_pct", &mut dated)?;
                    field(&tax["tax_base"])?
                }
                None => "converted_plus_markup",
            };
            lines.push(format!("tax\t{id}\t\t{base}\tcatalog\t"));
        }
        let benefit = &rule["benefit"];
        let target = field(&benefit["target_tax_rule_id"])?;
        if ids.contains(&target) {
            let kind = field(&benefit["kind"])?;
            let percent = field(match kind {
                "tax_cashback" => &benefit["rebate_pct"],
                _ => &benefit["effective_tax_pct"],
            })?;
            lines.push(format!("benefit\t{kind}\t{target}\t{percent}"));
        }
    }

    if !dated.is_empty() {
        lines.push(format!("terms\t{market}\t{now}\t{tolerance}"));
        let is_dated = |target: &str| {
            let start = format!("term\t{target}\t");
            dated.iter().any(|line| line.starts_with(&start))
        };
        for revocation in list(&data["revocations"]) {
            let id = field(&revocation["target_id"])?;
            let target = match field(&revocation["target_type"])? {
                "card_rule" if rule["rule_id"] == id => "markup",
                "tax_rule" if ids.contains(&id) => id,
                _ => continue,
            };
            if is_dated(target) {
                let day = field(&revocation["revoked_from"])?;
                lines.push(format!("revoked\t{target}\t{day}"));
            }
        }
        lines.append(&mut dated);
    }
    Ok(lines.join("\n"))
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::card::purchase;
    use ed25519_compact::{KeyPair, Seed};
    use serde_json::json;

    fn encode(bytes: &[u8]) -> String {
        const DIGITS: &[u8] = b"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
        let mut text = String::new();
        for chunk in bytes.chunks(3) {
            let bits = (0..3).fold(0, |b, i| b << 8 | u32::from(*chunk.get(i).unwrap_or(&0)));
            for i in 0..4 {
                let digit = DIGITS[(bits >> (18 - 6 * i) & 63) as usize] as char;
                text.push(if i <= chunk.len() { digit } else { '=' });
            }
        }
        text
    }

    fn manifest_text(version: &str) -> String {
        let sha = "a".repeat(64);
        json!({"schema_version": 1, "min_core_version": "0.5.3", "catalog_version": version, "files": {
            "taxes": {"path": "taxes.json", "sha256": sha, "bytes": 3, "version": version}
        }})
        .to_string()
    }

    fn package(manifest: &str, seed: u8) -> (String, String) {
        let pair = KeyPair::from_seed(Seed::new([seed; 32]));
        let id = sha256(&pair.pk[..])[..16].to_string();
        let signature = encode(&pair.sk.sign(manifest, None)[..]);
        let entry = json!({"algorithm": "ed25519", "key_id": id, "signature": signature});
        let signatures = json!({"signatures": [entry]}).to_string();
        let package = json!({"manifest": manifest, "signatures": signatures}).to_string();
        (package, encode(&pair.pk[..]))
    }

    #[test]
    fn only_a_trusted_signature_is_accepted() {
        let text = manifest_text("2026.12.22-r9");
        let (good, key) = package(&text, 1);
        let run = |package: &str, key: &str| accept("signed", ["", ""], package, &[key]);
        let accepted = run(&good, &key).unwrap();
        assert!(accepted.starts_with("accepted\t2026.12.22-r9\t"));
        assert!(accepted.contains("\nfile\ttaxes\t"));
        let (_, other) = package(&text, 2);
        assert_eq!(run(&good, &other), Err("signature"));
        assert_eq!(run(&good.replace("-r9", "-r8"), &key), Err("signature"));
        assert_eq!(
            run(&json!({"manifest": text}).to_string(), &key),
            Err("incomplete")
        );
        assert_eq!(run("{", &key), Err("incomplete"));
        // The real keys are well formed, and a test key is not one of them.
        for key in TRUSTED_KEYS {
            assert_eq!(base64(key).unwrap().len(), 32);
            assert_eq!(encode(&base64(key).unwrap()), key);
        }
        assert_eq!(
            manifest("signed", "", "", &good).unwrap(),
            "rejected\tsignature"
        );
        assert!(manifest("bundled", "", "", &good)
            .unwrap()
            .starts_with("accepted"));
        assert_eq!(manifest("other", "", "", &good), Err(Error::Invalid));
    }

    #[test]
    fn signature_made_by_openssl() {
        // openssl pkeyutl -sign -rawin, over the bytes "coincalc".
        let key = include_str!("../tests/openssl.txt")
            .lines()
            .collect::<Vec<_>>();
        let signatures = json!({"signatures": [{
            "key_id": sha256(&base64(key[0]).unwrap())[..16], "signature": key[1]
        }]})
        .to_string();
        assert!(signed("coincalc", &signatures, &[key[0]]));
        assert!(!signed("coincalC", &signatures, &[key[0]]));
    }

    #[test]
    fn older_or_incompatible_catalogs_are_rejected() {
        let run = |text: &str, installed: [&str; 2]| {
            accept(
                "bundled",
                installed,
                &json!({"manifest": text}).to_string(),
                &[],
            )
        };
        let text = manifest_text("2026.12.22-r10");
        let digest = sha256(text.as_bytes());
        assert!(run(&text, ["2026.12.22-r9", "x"]).is_ok());
        assert!(run(&text, ["2026.12.22-r10", &digest]).is_ok());
        assert_eq!(run(&text, ["2026.12.22-r10", "x"]), Err("regressive"));
        assert_eq!(run(&text, ["2026.12.23-r1", "x"]), Err("regressive"));
        for (from, to, reason) in [
            (
                "\"schema_version\":1",
                "\"schema_version\":2",
                "incompatible",
            ),
            ("0.5.3", "0.6.0", "incompatible"),
            ("-r10", "-10", "incompatible"),
            ("taxes.json", "../taxes.json", "tampered"),
            ("\"taxes\":", "\"../taxes\":", "tampered"),
        ] {
            assert_eq!(run(&text.replace(from, to), ["", ""]), Err(reason), "{to}");
        }
    }

    #[test]
    fn a_file_matches_its_exact_bytes() {
        let sha = sha256("é\n".as_bytes());
        assert_eq!(file_matches(&sha, "3", "\"é\\n\""), Ok(true));
        assert_eq!(file_matches(&sha, "2", "\"é\\n\""), Ok(false));
        assert_eq!(file_matches(&sha, "3", "\"è\\n\""), Ok(false));
        // Known digest, from the FIPS 180 examples.
        assert!(sha256(b"abc").starts_with("ba7816bf8f01cfea"));
    }

    fn rule(kind: &str, mode: &str, percent: Value) -> Value {
        json!({"rule_id": "r", "issuer_id": "br.bank", "network_id": "visa",
            "tax_rule_ids": ["iof"], "valid_from": null, "valid_until": null,
            "fx_model": {"base_rate_kind": kind, "markup_mode": mode, "markup_pct": percent,
                "intermediate_currency": "USD", "fixed_fee_amount": null}})
    }

    fn catalog(rule: Value) -> Value {
        json!({"rule": rule, "revocations": [], "taxes": [{"tax_rule_id": "iof", "status": "active",
            "rate_pct": "3.50", "tax_base": "converted_plus_markup", "valid_from": "2025-05-23"}],
            "feeds": {
                "fx.br.bank": {"issuer_id": "br.bank", "base_currency": "USD", "quote_currency": "BRL",
                    "rate": "6", "quote_date": "2026-12-21"},
                "fx.cb.bcb_ptax": {"issuer_id": "br.bank", "base_currency": "USD", "quote_currency": "BRL",
                    "rate": "5", "quote_date": "2026-12-21"},
                "fx.cb.ecb_daily": {"quote_date": "2026-12-21", "rates": {"USD": "1.25", "HUF": "400"}}}})
    }

    fn buy(data: &Value, pair: &str, entered: &str, extra: &[&str]) -> Vec<String> {
        let header = format!("{pair}\tBR\t2026-12-22T15:00\t3\t3\t{entered}");
        let records = card_records(&header, &data.to_string()).unwrap();
        let mut lines: Vec<_> = records.lines().collect();
        lines.extend(extra);
        let result = purchase("20", &format!("1\t1\t2\t{pair}"), &lines).unwrap();
        result.lines().map(str::to_string).collect()
    }

    fn expect(result: &[String], lines: &[&str]) {
        for line in lines {
            assert!(result.iter().any(|l| l == line), "{line:?} in {result:#?}");
        }
    }

    const REFERENCE: &str = "rate\treference\terapi\tUSD\tBRL\t5\t";

    #[test]
    fn rules_become_complete_purchases() {
        let ptax = catalog(rule("central_bank_ptax", "added", json!("4.00")));
        expect(
            &buy(&ptax, "USD\tBRL", "\t\t0", &[]),
            &["total\t107.64\tBRL", "age\t1"],
        );
        // The rate of the issuer already has its markup.
        let issuer = catalog(rule("issuer_daily_series", "embedded", Value::Null));
        expect(
            &buy(&issuer, "USD\tBRL", "\t\t0", &[]),
            &["status\ttotal", "total\t124.20\tBRL"],
        );
        // Another purchase currency needs the first conversion too.
        let table = "rate\tcentral_bank\tbcb\tEUR\tUSD\t1.2\t2026-12-21";
        expect(
            &buy(&issuer, "EUR\tBRL", "\t\t0", &[]),
            &["missing\trate\tofficial"],
        );
        expect(
            &buy(&issuer, "EUR\tBRL", "\t\t0", &[table]),
            &["total\t149.04\tBRL"],
        );
        let mut ecb = catalog(rule("central_bank_ecb", "zero", Value::Null));
        ecb["rule"]["tax_rule_ids"] = json!([]);
        expect(
            &buy(&ecb, "USD\tHUF", "\t\t0", &[]),
            &["total\t6400.00\tHUF", "missing\ttax\tlocal"],
        );
    }

    #[test]
    fn unknown_costs_are_missing_and_entered_ones_win() {
        // A reference rate does not have the markup of the issuer.
        let mut issuer = catalog(rule("issuer_waf_fallback", "embedded", Value::Null));
        issuer["feeds"] = Value::Null;
        expect(
            &buy(&issuer, "USD\tBRL", "\t\t0", &[REFERENCE]),
            &["status\tunavailable"],
        );
        expect(
            &buy(&issuer, "USD\tBRL", "\t\t1", &[REFERENCE]),
            &["status\tsubtotal", "missing\tmarkup", "total\t103.50\tBRL"],
        );
        expect(
            &buy(&issuer, "USD\tBRL", "4\t\t1", &[REFERENCE]),
            &["total\t107.64\tBRL"],
        );
        let tiered = catalog(rule("network", "tiered", Value::Null));
        expect(
            &buy(&tiered, "USD\tBRL", "\t1\t1", &[REFERENCE]),
            &["missing\tmarkup", "total\t101.00\tBRL"],
        );
        let mut fee = catalog(rule("network", "added", json!("4.00")));
        fee["rule"]["fx_model"]["fixed_fee_amount"] = json!("1.00");
        expect(
            &buy(&fee, "USD\tBRL", "\t\t1", &[REFERENCE]),
            &["missing\tmarkup"],
        );
        // Without a known card, only the taxes of the market apply.
        let mut none = catalog(Value::Null);
        none["tax_rule_ids"] = json!(["iof"]);
        expect(
            &buy(&none, "USD\tBRL", "\t\t0", &[REFERENCE]),
            &["missing\tmarkup", "total\t103.50\tBRL"],
        );
    }

    #[test]
    fn dates_benefits_and_revocations_reach_the_purchase() {
        let mut data = catalog(rule("central_bank_ptax", "added", json!("4.00")));
        data["rule"]["valid_until"] = json!("2026-12-31");
        data["rule"]["scheduled_revisions"] =
            json!([{"markup_pct": "5.00", "valid_from": "2027-01-01"}]);
        data["rule"]["benefit"] =
            json!({"kind": "tax_cashback", "rebate_pct": "100.00", "target_tax_rule_id": "iof"});
        expect(
            &buy(&data, "USD\tBRL", "\t\t0", &[]),
            &["notice\tmarkup\tscheduled\t2027-01-01\t5", "net\t104.00"],
        );
        data["revocations"] = json!([
            {"target_type": "card_rule", "target_id": "r", "revoked_from": "2026-12-20"},
            {"target_type": "card_rule", "target_id": "iof", "revoked_from": "2026-12-20"},
            {"target_type": "tax_rule", "target_id": "other", "revoked_from": "2026-12-20"}
        ]);
        let result = buy(&data, "USD\tBRL", "\t\t0", &[]);
        expect(
            &result,
            &["missing\tmarkup\trevoked\t2026-12-20", "total\t103.50\tBRL"],
        );
        assert!(!result.iter().any(|l| l.starts_with("net")));
        // The deadlines of the quote and of the tariff are independent.
        let header = "USD\tBRL\tBR\t2026-12-22T15:00\t7\t5\t\t\t0";
        let records = card_records(header, &data.to_string()).unwrap();
        for line in [
            "validity\tBR\t2026-12-22T15:00\t5\t0",
            "terms\tBR\t2026-12-22T15:00\t7",
        ] {
            assert!(
                records.lines().any(|l| l == line),
                "{line:?} in {records:#?}"
            );
        }
        // Text from the catalog cannot add a record.
        data["rule"]["valid_until"] = json!("2026-12-31\nrevoked\tiof\t2026-01-01");
        let header = "USD\tBRL\tBR\t2026-12-22T15:00\t3\t5\t\t\t0";
        assert_eq!(card_records(header, &data.to_string()), Err(Error::Invalid));
    }
}
