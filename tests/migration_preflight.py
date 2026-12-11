#!/usr/bin/env python3
"""Read-only same-signer update preflight at one explicit Android API level.
Never installs, signs, modifies APKs, reads keys, or authorizes migration.
A signer mismatch (including a potential rotated signer) requires independent
lineage/capability review. Matching signers alone do not prove runtime safety.
"""
import argparse
import hashlib
import json
import re
from pathlib import Path
import release_gate as gate

def checked_digest(apk, expected):
    gate.require(re.fullmatch(r"[0-9a-f]{64}", expected) is not None, "Approved SHA-256 required")
    gate.require(apk.is_file() and apk.stat().st_size <= 256 * 1024**2, "APK missing or oversized")
    with apk.open("rb") as stream:
        actual = hashlib.file_digest(stream, "sha256").hexdigest()
    gate.require(actual == expected, "APK checksum mismatch")
    return actual

def inspect(apk, tools, api):
    gate.require(apk.is_file(), "APK missing")
    badging = gate.run(tools / "aapt", "dump", "badging", apk)
    package = re.search(r"^package: name='([^']+)' versionCode='([0-9]+)' versionName='([^']*)'", badging, re.M)
    gate.require(not re.search(r"^package: .*\bsplit=", badging, re.M), "Split APK unsupported")
    sdk = re.search(r"^sdkVersion:'([0-9]+)'$", badging, re.M)
    gate.require(package is not None and sdk is not None, "Cannot verify APK metadata")
    gate.require("application-debuggable" not in badging, "Debuggable APK rejected")
    manifest = gate.run(tools / "aapt", "dump", "xmltree", apk, "AndroidManifest.xml")
    for attr in ("debuggable", "testOnly"):
        gate.require(not re.search(r"android:" + attr + r"\([^)]*\)=.*0xffffffff", manifest), attr + " APK rejected")
    gate.require(api >= int(sdk.group(1)), "Target Android API below APK minimum")
    signed = gate.run(tools / "apksigner", "verify", "--verbose", "--print-certs",
                      "--min-sdk-version", api, "--max-sdk-version", api, apk)
    certs = re.findall(r"^Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]{64})$", signed, re.M)
    gate.require(len(certs) == 1 and "CN=Android Debug" not in signed, "Missing, ambiguous or debug signer")
    gate.require(certs[0].lower() != gate.DEVELOPMENT_CERT, "Development signer rejected")
    return {"package": package.group(1), "version_code": int(package.group(2)),
            "version_name": package.group(3), "min_sdk": int(sdk.group(1)),
            "signer_sha256": certs[0].lower()}

def classify(installed, candidate):
    if installed["package"] != gate.PACKAGE:
        return "blocked_unexpected_installed_package"
    if candidate["package"] != installed["package"]:
        return "blocked_distinct_package_review_required"
    if candidate["version_code"] <= installed["version_code"]:
        return "blocked_version_not_increasing"
    if candidate["signer_sha256"] != installed["signer_sha256"]:
        return "blocked_signer_mismatch_or_unverified_rotation"
    return "same_signer_metadata_match_only"

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--installed-apk", type=Path, required=True)
    parser.add_argument("--candidate-apk", type=Path, required=True)
    parser.add_argument("--build-tools", type=Path, required=True)
    parser.add_argument("--target-api", type=int, required=True)
    parser.add_argument("--installed-sha256", required=True, help="Independently recorded installed APK digest")
    parser.add_argument("--candidate-sha256", required=True, help="Independently recorded signed candidate digest")
    parser.add_argument("--production-cert", required=True, help="Approved public certificate SHA-256; not a private key")
    args = parser.parse_args()
    gate.require(26 <= args.target_api <= 100, "Explicit supported Android API required")
    expected = args.production_cert.lower().replace(":", "")
    gate.require(re.fullmatch(r"[0-9a-f]{64}", expected) is not None and expected != gate.DEVELOPMENT_CERT,
                 "Approved non-development certificate required")
    old_sha = checked_digest(args.installed_apk, args.installed_sha256)
    new_sha = checked_digest(args.candidate_apk, args.candidate_sha256)
    installed = inspect(args.installed_apk, args.build_tools, args.target_api)
    candidate = inspect(args.candidate_apk, args.build_tools, args.target_api)
    gate.require(candidate["signer_sha256"] == expected, "Candidate signer not approved")
    gate.verify_production_signer(args.build_tools, args.candidate_apk, expected, candidate["min_sdk"])
    gate.require(checked_digest(args.installed_apk, old_sha) == old_sha and
                 checked_digest(args.candidate_apk, new_sha) == new_sha, "APK changed during inspection")
    installed["sha256"], candidate["sha256"] = old_sha, new_sha
    result = classify(installed, candidate)
    print(json.dumps({"target_api": args.target_api, "installed": installed,
                      "candidate": candidate, "status": result,
                      "installation_authorized": False,
                      "limitations": "Same-signer metadata at one device API; candidate signer also checked at supported signature boundaries. No lineage capability, complete split APK set, actual device, policy, backup or runtime qualification."}, indent=2))
    return 0 if result == "same_signer_metadata_match_only" else 2

if __name__ == "__main__":
    raise SystemExit(main())
