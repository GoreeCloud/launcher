#!/usr/bin/env python3
"""Fail-closed APK preflight; no signing, installation, publication or secret access."""
import argparse
import hashlib
import json
import re
import subprocess
import zipfile
from pathlib import Path

PACKAGE = "com.goreecloud.launcher"
DEVELOPMENT_CERT = "1182a19bd68de4fc95cd513a509391026c8e64173f00a38028190fae2f3b68d9"
ALLOWED_PERMISSIONS = {
    # Owner-authorized December 23, 2026: opt-in next meeting of the Work calendar, read only.
    "android.permission.READ_CALENDAR",
    "android.permission.INTERNET",
    # Owner-requested December 26, 2026: Uninstall in the menu of an app. Android asks before anything is removed.
    "android.permission.REQUEST_DELETE_PACKAGES",
    "android.permission.READ_CONTACTS",
    # Owner-authorized, foreground-only approximate weather location.
    "android.permission.ACCESS_COARSE_LOCATION",
    PACKAGE + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
}

def require(condition, message):
    if not condition:
        raise SystemExit(message)

def verify_permissions(permissions):
    require(permissions <= ALLOWED_PERMISSIONS,"Unexpected permission: "+str(sorted(permissions-ALLOWED_PERMISSIONS)))
    require("android.permission.ACCESS_COARSE_LOCATION" in permissions,"Missing required approximate weather location permission")

def run(tool, *args):
    result = subprocess.run([str(tool), *map(str,args)], text=True,
                            capture_output=True, timeout=90)
    require(result.returncode == 0, tool.name + " failed: " + result.stderr.strip())
    return result.stdout

def verify_production_signer(build_tools, apk, expected, min_sdk):
    # Full-range apksigner output reports the newest signer. Check each
    # signature-scheme boundary separately so a legacy key cannot be hidden.
    require(isinstance(min_sdk,int) and min_sdk>=1,"Invalid minimum SDK")
    tool=build_tools/"apksigner"
    def check(label, *options):
        signed=run(tool,"verify","--verbose","--print-certs",*options,apk)
        fingerprints=re.findall(r"^Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]{64})$",signed,re.M)
        require([f.lower() for f in fingerprints]==[expected],"Signer mismatch or ambiguous signer: "+label)
        require("CN=Android Debug" not in signed,"Debug certificate rejected: "+label)
    check("full supported range")
    levels=sorted({min_sdk,*[level for level in (24,28,33) if level>=min_sdk]})
    for level in levels:
        check("API "+str(level),"--min-sdk-version",str(level),"--max-sdk-version",str(level))
    return levels

def apk_footprint(entries, archive_bytes, budgets=None):
    """Static ZIP footprint, not installed size or runtime optimization proof."""
    require(type(archive_bytes) is int and archive_bytes > 0, "Invalid APK byte count")
    require(0 < len(entries) <= 20000, "APK entry limit exceeded")
    names = [item.filename for item in entries]
    require(len(names) == len(set(names)), "Duplicate APK entry")
    require(all(item.file_size >= 0 and item.compress_size >= 0 for item in entries),
            "Invalid APK entry size")
    unpacked = sum(item.file_size for item in entries)
    require(unpacked <= 256 * 1024**2, "APK uncompressed size limit exceeded")
    dex = [item for item in entries if re.fullmatch(r"classes(?:[2-9]|[1-9][0-9]+)?\.dex", item.filename)]
    report = {"archive_bytes": archive_bytes, "uncompressed_entry_bytes": unpacked,
              "dex_uncompressed_bytes": sum(item.file_size for item in dex),
              "dex_compressed_bytes": sum(item.compress_size for item in dex),
              "entry_count": len(entries),
              "status": "MEASURED_NO_REVIEWED_BUDGET"}
    if budgets is not None:
        keys = {"archive_bytes", "uncompressed_entry_bytes", "dex_uncompressed_bytes"}
        require(isinstance(budgets, dict) and budgets.keys() == keys
                and all(type(v) is int and v > 0 for v in budgets.values()),
                "Complete reviewed APK footprint budgets required")
        for key, limit in budgets.items():
            require(report[key] <= limit, "APK footprint budget exceeded: " + key)
        report.update(status="BUDGETS_MET", budgets=budgets)
    return report


def inspect_dependency_markers(apk, footprint_budgets=None):
    """Bounded static inventory only. Marker names are hints, not a resolved SBOM."""
    with zipfile.ZipFile(apk) as archive:
        entries = archive.infolist()
        footprint = apk_footprint(entries, apk.stat().st_size, footprint_budgets)
        names = [item.filename for item in entries]
        candidates, unresolved = [], []
        for item in sorted(entries, key=lambda entry: entry.filename):
            name = item.filename
            if not (name.startswith("META-INF/") and name.endswith(".version")):
                continue
            require(len(candidates) + len(unresolved) < 1000, "APK marker limit exceeded")
            if not re.fullmatch(r"META-INF/[A-Za-z0-9_.-]{1,180}\.version", name):
                unresolved.append({"reason": "unsupported marker path"})
                continue
            if not 0 < item.file_size <= 256:
                unresolved.append({"marker": name, "reason": "invalid marker size"})
                continue
            try:
                version = archive.read(item).decode("ascii").strip()
            except UnicodeError:
                unresolved.append({"marker": name, "reason": "invalid encoding"})
                continue
            if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+(?:[-+][A-Za-z0-9.]+)?", version):
                unresolved.append({"marker": name, "reason": "unresolved version"})
                continue
            match = re.fullmatch(r"META-INF/(androidx\.[a-z0-9.]+)_([a-z0-9.-]+)\.version", name)
            if match:
                group, artifact = match.groups()
            elif name == "META-INF/kotlinx_coroutines_android.version":
                group, artifact = "org.jetbrains.kotlinx", "kotlinx-coroutines-android"
            elif name == "META-INF/kotlinx_coroutines_core.version":
                group, artifact = "org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm"
            else:
                unresolved.append({"marker": name, "reason": "unmapped coordinate"})
                continue
            candidates.append({"marker": name, "candidate_maven_coordinate": group + ":" + artifact,
                               "version": version})
        return {"status": "incomplete inventory; not vulnerability assessment or release approval",
                "footprint": footprint,
                "marker_count": len(candidates) + len(unresolved),
                "candidate_coordinates": candidates, "unresolved_markers": unresolved,
                "native_library_count": sum(name.startswith("lib/") and name.endswith(".so") for name in names),
                "dex_count": sum(name.endswith(".dex") for name in names)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--build-tools", type=Path, required=True)
    parser.add_argument("--version-code", type=int, required=True)
    parser.add_argument("--version-name", required=True)
    parser.add_argument("--production-cert", help="Approved public certificate SHA-256 fingerprint; omitting performs packaging preflight only")
    parser.add_argument("--max-apk-bytes", type=int, help="Reviewed APK archive budget")
    parser.add_argument("--max-unpacked-bytes", type=int, help="Reviewed uncompressed ZIP entry budget")
    parser.add_argument("--max-dex-bytes", type=int, help="Reviewed uncompressed DEX budget")
    args = parser.parse_args()
    values = (args.max_apk_bytes, args.max_unpacked_bytes, args.max_dex_bytes)
    require(all(v is None for v in values) or all(type(v) is int and v > 0 for v in values),
            "Supply all three positive reviewed footprint budgets, or none")
    budgets = None if values[0] is None else dict(zip(
        ("archive_bytes", "uncompressed_entry_bytes", "dex_uncompressed_bytes"), values))
    require(args.apk.is_file(), "APK missing")
    aapt = args.build_tools / "aapt"
    badging = run(aapt,"dump","badging",args.apk)
    package = re.search(r"^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging,re.M)
    require(package is not None and package.groups() == (PACKAGE,str(args.version_code),args.version_name),
            "Package or version mismatch")
    require(args.version_code > 0, "Invalid version code")
    require("application-debuggable" not in badging, "Debuggable APK rejected")
    permissions = set(re.findall(r"^uses-permission(?:-sdk-23)?: name='([^']+)'",badging,re.M))
    verify_permissions(permissions)
    manifest=run(aapt,"dump","xmltree",args.apk,"AndroidManifest.xml")
    for attribute in ("debuggable","testOnly"):
        require(not re.search(r"android:"+attribute+r"\([^)]*\)=.*0xffffffff",manifest),
                attribute+" must not be true")
    for attribute in ("allowBackup","usesCleartextTraffic"):
        require(re.search(r"android:"+attribute+r"\([^)]*\)=\(type 0x12\)0x0(?:\s|$)",manifest) is not None,
                attribute+" must be explicitly false")
    output={"package":PACKAGE,"version_code":args.version_code,"version_name":args.version_name,
            "sha256":hashlib.file_digest(args.apk.open("rb"),"sha256").hexdigest(),
            "bytes":args.apk.stat().st_size,"permissions":sorted(permissions),
            "status":"packaging-preflight-only; not release approval"}
    output["dependency_marker_inventory"] = inspect_dependency_markers(args.apk, budgets)
    if args.production_cert:
        expected=args.production_cert.lower().replace(":","")
        require(re.fullmatch(r"[0-9a-f]{64}",expected) is not None and expected!=DEVELOPMENT_CERT,
                "Approved non-development signing certificate required")
        require(re.fullmatch(r"\d+\.\d+\.\d+",args.version_name) is not None,
                "Stable version name required")
        sdk=re.search(r"^sdkVersion:'([0-9]+)'$",badging,re.M)
        require(sdk is not None,"Cannot verify minimum SDK")
        levels=verify_production_signer(args.build_tools,args.apk,expected,int(sdk.group(1)))
        output.update(signer_sha256=expected,signer_checked_api_levels=levels,
                      status="signed APK preflight passed; runtime and approval gates remain")
    print(json.dumps(output,indent=2))

if __name__ == "__main__":
    main()
