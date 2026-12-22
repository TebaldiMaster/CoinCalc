#!/usr/bin/env bash
# Runs CatalogCheck on the connected x86_64 emulator, with test releases signed by a throwaway key.
# It works on a temporary copy under another application id: the trusted keys of the project and an
# installed CoinCalc stay as they are. Arguments go to Gradle, such as --offline.
set -euo pipefail

root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../../.." && pwd)"
adb="${ANDROID_HOME:?Android SDK path required}/platform-tools/adb"
id=com.tebaldi.coincalc.check
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

(cd "$root" && git ls-files -z platforms/android core docs | tar --null -T - -c) | tar -x -C "$work"
openssl genpkey -algorithm ed25519 -out "$work/key.pem"
python3 - "$work" "$id" <<'PY'
import base64, hashlib, json, re, subprocess, sys
from pathlib import Path

work, app_id = Path(sys.argv[1]), sys.argv[2]
app = work / "platforms/android/app"


def replace(path, pattern, text):
    content, count = re.subn(pattern, text, path.read_text(), count=1, flags=re.S)
    assert count == 1, (path, pattern)
    path.write_text(content)


def openssl(*args):
    return subprocess.run(["openssl", *args], check=True, capture_output=True).stdout


public = openssl("pkey", "-in", work / "key.pem", "-pubout", "-outform", "DER")[-32:]
replace(work / "core/src/catalog.rs", r'(TRUSTED_KEYS: \[&str; 2\] = \[\s*")[^"]+', rf"\g<1>{base64.b64encode(public).decode()}")
replace(app / "build.gradle.kts", r'applicationId = "[^"]+', f'applicationId = "{app_id}')
replace(app / "build.gradle.kts", r"coincalc\.CoreParity", "coincalc.CatalogCheck")
replace(app.parent / "scripts/build-core.sh", r"<<'TARGETS'\n.*\nTARGETS", "<<'TARGETS'\nx86_64 x86_64-linux-android x86_64-linux-android\nTARGETS")

catalog = app / "src/main/assets/catalog"
for n in "123":
    out = app / f"src/androidTest/assets/releases/{n}"
    out.mkdir(parents=True)
    load = lambda key: json.loads((catalog / f"{key}.json").read_text())
    version, manifest, cards, taxes = f"2099.01.0{n}-r1", load("manifest"), load("currencies/BRL"), load("taxes")
    for rule in cards["rules"]:
        if rule["issuer_id"] in ("br.nubank", "br.inter"):
            rule["fx_model"].update(markup_mode="added", markup_pct=f"{n}.50")
    taxes["rules"][0]["rate_pct"] = "2.00"
    # Only release 2 has the revocation: it must stay after release 3 and after a restore.
    revocation = {"target_type": "card_rule", "target_id": "x", "revoked_from": "2026-12-01", "source_ids": []}
    changed = {"currencies/BRL": cards, "taxes": taxes, "revocations": {"revocations": [revocation] if n == "2" else []}}
    for key, data in changed.items():
        raw = json.dumps(data, ensure_ascii=False).encode()
        (out / f"{key.replace('/', '-')}.json").write_bytes(raw)
        manifest["files"][key].update(bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest(), version=version)
    manifest["catalog_version"] = version
    (out / "manifest.json").write_text(json.dumps(manifest))
    signature = openssl("pkeyutl", "-sign", "-rawin", "-inkey", work / "key.pem", "-in", out / "manifest.json")
    (out / "manifest.sig.json").write_text(json.dumps({"signatures": [{
        "algorithm": "ed25519",
        "key_id": hashlib.sha256(public).hexdigest()[:16],
        "signature": base64.b64encode(signature).decode(),
    }]}))
PY

cd "$work/platforms/android"
"${GRADLE:-gradle}" --no-daemon -q "$@" :app:assembleDebug :app:assembleDebugAndroidTest
trap '"$adb" uninstall "$id.test" >/dev/null || true; "$adb" uninstall "$id" >/dev/null || true; rm -rf "$work"' EXIT
"$adb" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
"$adb" shell am instrument -w "$id.test/com.tebaldi.coincalc.CatalogCheck" | tee "$work/result.txt"
grep -qF COINCALC_CATALOG_OK "$work/result.txt"
