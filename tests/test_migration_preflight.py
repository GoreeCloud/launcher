import tempfile
import hashlib
import unittest
from pathlib import Path
from unittest.mock import patch
import migration_preflight as pre

class MigrationPreflightTests(unittest.TestCase):
    def setUp(self):
        self.old = {"package": pre.gate.PACKAGE, "version_code": 50, "signer_sha256": "a"*64}
        self.new = dict(self.old, version_code=52)
    def test_same_signer_metadata_only(self):
        self.assertEqual(pre.classify(self.old, self.new), "same_signer_metadata_match_only")
    def test_signer_mismatch(self):
        self.assertEqual(pre.classify(self.old, dict(self.new, signer_sha256="b"*64)),
                         "blocked_signer_mismatch_or_unverified_rotation")
    def test_nonincreasing_version(self):
        for code in (49,50):
            self.assertEqual(pre.classify(self.old, dict(self.new, version_code=code)), "blocked_version_not_increasing")
    def test_distinct_package(self):
        self.assertEqual(pre.classify(self.old, dict(self.new, package="com.example.other")),
                         "blocked_distinct_package_review_required")
    def test_unexpected_installed_package(self):
        self.assertEqual(pre.classify(dict(self.old, package="other"), self.new), "blocked_unexpected_installed_package")
    def inspect(self, badging=None, manifest="", signed=None, api=35):
        badging = badging or "package: name='com.goreecloud.launcher' versionCode='50' versionName='0.20.3'\nsdkVersion:'26'\n"
        signed = signed if signed is not None else "Signer #1 certificate SHA-256 digest: " + "a"*64
        with tempfile.TemporaryDirectory() as d:
            apk = Path(d)/"fixture.apk"
            apk.touch()
            with patch.object(pre.gate, "run", side_effect=[badging, manifest, signed]) as run:
                result = pre.inspect(apk, Path("tools"), api)
                self.assertEqual(run.call_args.args[4:8], ("--min-sdk-version", api, "--max-sdk-version", api))
                return result
    def test_digest_requires_exact_approved_bytes(self):
        with tempfile.TemporaryDirectory() as d:
            f = Path(d) / "fixture.apk"
            f.write_bytes(b"fixture")
            expected = hashlib.sha256(b"fixture").hexdigest()
            self.assertEqual(pre.checked_digest(f, expected), expected)
            for bad in ("0"*64, "not-a-hash"):
                with self.assertRaises(SystemExit):
                    pre.checked_digest(f, bad)
            f.write_bytes(b"changed")
            with self.assertRaises(SystemExit):
                pre.checked_digest(f, expected)
    def test_split_rejected(self):
        with self.assertRaises(SystemExit):
            self.inspect(badging="package: name='com.goreecloud.launcher' versionCode='50' versionName='0.20.3' split='config.arm64_v8a'\nsdkVersion:'26'\n")
    def test_target_api_probe(self):
        self.assertEqual(self.inspect()["signer_sha256"], "a"*64)
    def test_missing_and_multiple_signers(self):
        for signed in ("Verifies", "Signer #1 certificate SHA-256 digest: "+"a"*64+"\nSigner #2 certificate SHA-256 digest: "+"b"*64):
            with self.assertRaises(SystemExit):
                self.inspect(signed=signed)
    def test_unsupported_api(self):
        with self.assertRaises(SystemExit):
            self.inspect(api=25)
    def test_test_only_rejected(self):
        with self.assertRaises(SystemExit):
            self.inspect(manifest="android:testOnly(0x01010272)=(type 0x12)0xffffffff")
    def test_debug_rejected(self):
        with self.assertRaises(SystemExit):
            self.inspect(signed="Signer #1 certificate SHA-256 digest: "+"a"*64+"\nSigner #1 certificate DN: CN=Android Debug")

if __name__ == "__main__":
    unittest.main()
