#!/usr/bin/env python3
"""Exercise migration preflight with throwaway signers and verified unsigned APKs.

No ADB, production signing key, installation, or distributable output. Temporary
signed copies and synthetic keys are removed on normal or exceptional exit.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import sys
import tempfile

import migration_preflight as pre

APIS = (26, 28, 33, 35, 36)

def invoke(argv, *, env=None, expected=0, expected_error=None):
    p = subprocess.run([str(x) for x in argv], env=env, capture_output=True,
                       text=True, timeout=90)
    if p.returncode != expected:
        raise SystemExit(f"{Path(str(argv[0])).name}: expected exit {expected}, got {p.returncode}")
    if expected_error is not None and expected_error not in p.stderr:
        raise SystemExit("Expected explicit rejection reason was not observed")
    return p.stdout

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--confirm-disposable-signers", required=True, action="store_true")
    p.add_argument("--old-unsigned", type=Path, required=True)
    p.add_argument("--new-unsigned", type=Path, required=True)
    p.add_argument("--old-sha256", required=True)
    p.add_argument("--new-sha256", required=True)
    p.add_argument("--build-tools", type=Path, required=True)
    args = p.parse_args()
    tools = args.build_tools.resolve(strict=True)
    old = args.old_unsigned.resolve(strict=True)
    new = args.new_unsigned.resolve(strict=True)
    pre.checked_digest(old, args.old_sha256)
    pre.checked_digest(new, args.new_sha256)
    # Use only unsigned release-shape inputs, not production-signed copies.
    for apk in (old, new):
        r = subprocess.run([str(tools/"apksigner"), "verify", str(apk)],
                           text=True,capture_output=True,timeout=90)
        pre.gate.require(r.returncode != 0 and "DOES NOT VERIFY" in r.stdout+r.stderr,
                         "Expected unsigned evidence input")
        b = pre.gate.run(tools/"aapt","dump","badging",apk)
        pre.gate.require("application-debuggable" not in b, "Debug input rejected")
    keytool = shutil.which("keytool")
    pre.gate.require(keytool is not None,"Existing JDK keytool required")
    report = {"scope":"synthetic same-signer metadata only; never an installation authorization",
              "unsigned_inputs":[args.old_sha256,args.new_sha256],"checks":[]}
    with tempfile.TemporaryDirectory(prefix="launcher-synthetic-migration-") as directory:
        d=Path(directory)
        env=os.environ.copy()
        env["GC_SYNTHETIC_PASS"]=secrets.token_hex(24)
        for name in ("a","b"):
            invoke([keytool,"-genkeypair","-noprompt","-storetype","PKCS12",
                    "-keystore",d/(name+".p12"),"-storepass:env","GC_SYNTHETIC_PASS",
                    "-keypass:env","GC_SYNTHETIC_PASS","-alias","probe","-keyalg","RSA",
                    "-keysize","2048","-validity","30","-dname","CN=Disposable migration probe "+name],env=env)
        def signed(source, name, key):
            target=d/name
            invoke([tools/"apksigner","sign","--ks",d/(key+".p12"),"--ks-key-alias","probe",
                    "--ks-pass","env:GC_SYNTHETIC_PASS","--debuggable-apk-permitted","false",
                    "--out",target,source],env=env)
            return target
        a=signed(old,"old.apk","a")
        b=signed(new,"new.apk","a")
        c=signed(new,"wrong.apk","b")
        def cert(apk):
            out=invoke([tools/"apksigner","verify","--print-certs",apk])
            matches=re.findall(r"^Signer #\d+ certificate SHA-256 digest: ([a-f0-9]{64})$",out,re.M)
            pre.gate.require(len(matches)==1,"Expected one synthetic signer")
            return matches[0]
        ca,cb=cert(a),cert(c)
        pre.gate.require(ca!=cb and cert(b)==ca,"Synthetic signer mismatch")
        def digest(apk):
            with apk.open("rb") as f:return hashlib.file_digest(f,"sha256").hexdigest()
        def probe(api, target, expected_cert, exit_code, status):
            cmd=[sys.executable,Path(__file__).with_name("migration_preflight.py"),
                 "--installed-apk",a,"--candidate-apk",target,"--build-tools",tools,
                 "--target-api",api,"--installed-sha256",digest(a),
                 "--candidate-sha256",digest(target),"--production-cert",expected_cert]
            out=invoke(cmd,expected=exit_code,expected_error="Candidate signer not approved" if status is None else None)
            if status is not None:
                result=json.loads(out)
                pre.gate.require(result["status"]==status and result["installation_authorized"] is False,
                                 "Unexpected classification")
                if status=="same_signer_metadata_match_only":
                    pre.gate.require(result["candidate"]["version_code"]>result["installed"]["version_code"],
                                     "Version monotonicity not proved")
                    report["versions"]=[result["installed"]["version_code"],result["candidate"]["version_code"]]
            report["checks"].append({"api":api,"expected_exit":exit_code,"classification":status or "rejected_unapproved_signer"})
        for api in APIS:
            probe(api,b,ca,0,"same_signer_metadata_match_only")
        probe(35,c,ca,1,None)
        probe(35,c,cb,2,"blocked_signer_mismatch_or_unverified_rotation")
        probe(35,a,ca,2,"blocked_version_not_increasing")
    pre.checked_digest(old,args.old_sha256)
    pre.checked_digest(new,args.new_sha256)
    report["installation_authorized"]=False
    print(json.dumps(report,indent=2))
    return 0

if __name__=="__main__":
    raise SystemExit(main())
