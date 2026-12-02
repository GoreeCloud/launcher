#!/usr/bin/env python3
"""Fail-closed APK preflight; no signing, installation, publication or secret access."""
import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path

PACKAGE = "com.goreecloud.launcher"
DEVELOPMENT_CERT = "1182a19bd68de4fc95cd513a509391026c8e64173f00a38028190fae2f3b68d9"
ALLOWED_PERMISSIONS = {
    "android.permission.SET_WALLPAPER",
    "android.permission.INTERNET",
    "android.permission.READ_CONTACTS",
    PACKAGE + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
}

def require(condition, message):
    if not condition:
        raise SystemExit(message)

def run(tool, *args):
    result = subprocess.run([str(tool), *map(str,args)], text=True,
                            capture_output=True, timeout=90)
    require(result.returncode == 0, tool.name + " failed: " + result.stderr.strip())
    return result.stdout

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--build-tools", type=Path, required=True)
    parser.add_argument("--version-code", type=int, required=True)
    parser.add_argument("--version-name", required=True)
    parser.add_argument("--production-cert", help="Approved public certificate SHA-256 fingerprint; omitting performs packaging preflight only")
    args = parser.parse_args()
    require(args.apk.is_file(), "APK missing")
    aapt = args.build_tools / "aapt"
    badging = run(aapt,"dump","badging",args.apk)
    package = re.search(r"^package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging,re.M)
    require(package is not None and package.groups() == (PACKAGE,str(args.version_code),args.version_name),
            "Package or version mismatch")
    require(args.version_code > 0, "Invalid version code")
    require("application-debuggable" not in badging, "Debuggable APK rejected")
    permissions = set(re.findall(r"^uses-permission(?:-sdk-23)?: name='([^']+)'",badging,re.M))
    require(permissions <= ALLOWED_PERMISSIONS,"Unexpected permission: "+str(sorted(permissions-ALLOWED_PERMISSIONS)))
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
    if args.production_cert:
        expected=args.production_cert.lower().replace(":","")
        require(re.fullmatch(r"[0-9a-f]{64}",expected) is not None and expected!=DEVELOPMENT_CERT,
                "Approved non-development signing certificate required")
        require(re.fullmatch(r"\d+\.\d+\.\d+",args.version_name) is not None,
                "Stable version name required")
        signed=run(args.build_tools/"apksigner","verify","--verbose","--print-certs",args.apk)
        fingerprints=re.findall(r"^Signer #\d+ certificate SHA-256 digest: ([0-9a-fA-F]{64})$",signed,re.M)
        require([f.lower() for f in fingerprints]==[expected],"Signer mismatch or ambiguous signer")
        require("CN=Android Debug" not in signed,"Debug certificate rejected")
        output.update(signer_sha256=expected,status="signed APK preflight passed; runtime and approval gates remain")
    print(json.dumps(output,indent=2))

if __name__ == "__main__":
    main()
