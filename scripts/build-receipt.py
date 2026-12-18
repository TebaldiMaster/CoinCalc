"""Record the exact GitHub build and checksums for staged application packages."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("platform", choices=("linux", "android", "windows", "macos", "ios"))
parser.add_argument("directory", type=Path)
parser.add_argument("--signing", required=True)
args = parser.parse_args()
commit = subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
if commit != os.environ["GITHUB_SHA"]:
    parser.error("checked-out commit differs from the triggering commit")
ref = os.environ["GITHUB_REF_NAME"]
match = re.fullmatch(rf"platforms/{args.platform}/v(\d+(?:\.\d+){{2,3}})", ref)
if not match:
    parser.error("expected the matching platform development branch")
files = sorted(path for path in args.directory.iterdir() if path.is_file()
               and path.name not in {"SHA256SUMS", "build.json"})
if not files or any(path.stat().st_size == 0 for path in files):
    parser.error("no packages or at least one package is empty")

receipt = {
    "platform": args.platform,
    "version": match[1],
    "source": ref,
    "commit": commit,
    "run": os.environ["GITHUB_RUN_ID"],
    "attempt": os.environ["GITHUB_RUN_ATTEMPT"],
    "signing": args.signing,
    "packages": [],
}
for path in files:
    digest = hashlib.sha256()
    with path.open("rb") as package:
        for block in iter(lambda: package.read(1024 * 1024), b""):
            digest.update(block)
    receipt["packages"].append({"name": path.name, "sha256": digest.hexdigest()})
(args.directory / "SHA256SUMS").write_text(
    "".join(f"{item['sha256']}  {item['name']}\n" for item in receipt["packages"]),
    encoding="utf-8", newline="\n",
)
(args.directory / "build.json").write_text(json.dumps(receipt, indent=2) + "\n", encoding="utf-8")
