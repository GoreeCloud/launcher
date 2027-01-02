import unittest
import tempfile
import warnings
import zipfile
from unittest.mock import patch
from pathlib import Path
import release_gate as gate

EXPECTED = "a"*64
OLD = "b"*64

def signed(cert):
    return "Signer #1 certificate SHA-256 digest: "+cert+"\n"

class PermissionPolicyTests(unittest.TestCase):
    def test_approved_foreground_coarse_only(self):
        permissions={"android.permission.READ_CALENDAR","android.permission.INTERNET","android.permission.REQUEST_DELETE_PACKAGES",
                     "android.permission.READ_CONTACTS","android.permission.ACCESS_COARSE_LOCATION"}
        gate.verify_permissions(permissions)
        gate.verify_permissions(permissions|{gate.PACKAGE+".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"})

    def test_missing_coarse_permission_rejected(self):
        with self.assertRaisesRegex(SystemExit,"Missing required approximate"):
            gate.verify_permissions(gate.ALLOWED_PERMISSIONS-{"android.permission.ACCESS_COARSE_LOCATION"})

    def test_unapproved_permissions_rejected(self):
        for extra in ("ACCESS_FINE_LOCATION","ACCESS_BACKGROUND_LOCATION","FOREGROUND_SERVICE_LOCATION",
                      "SET_WALLPAPER","DELETE_PACKAGES","REQUEST_INSTALL_PACKAGES","WRITE_CALENDAR","RECORD_AUDIO","READ_SMS","MANAGE_EXTERNAL_STORAGE"):
            with self.subTest(permission=extra),self.assertRaisesRegex(SystemExit,"Unexpected permission"):
                gate.verify_permissions(gate.ALLOWED_PERMISSIONS|{"android.permission."+extra})


class SignerRangeTests(unittest.TestCase):
    def test_checks_full_range_and_signature_boundaries(self):
        with patch.object(gate,"run",return_value=signed(EXPECTED)) as tool:
            self.assertEqual(gate.verify_production_signer(Path("tools"),Path("candidate.apk"),EXPECTED,26),[26,28,33])
        self.assertEqual(tool.call_count,4)
        self.assertIn(("--min-sdk-version","26","--max-sdk-version","26"),[c.args[4:-1] for c in tool.call_args_list])
    def test_legacy_fallback_fails_even_if_full_range_matches(self):
        with patch.object(gate,"run",side_effect=[signed(EXPECTED),signed(OLD)]):
            with self.assertRaisesRegex(SystemExit,"API 26"):
                gate.verify_production_signer(Path("tools"),Path("candidate.apk"),EXPECTED,26)
    def test_minimum_sdk_28_has_no_legacy_probe(self):
        with patch.object(gate,"run",return_value=signed(EXPECTED)):
            self.assertEqual(gate.verify_production_signer(Path("tools"),Path("candidate.apk"),EXPECTED,28),[28,33])
    def test_unexpected_multiple_signers_rejected(self):
        with patch.object(gate,"run",return_value=signed(EXPECTED)+"Signer #2 certificate SHA-256 digest: "+OLD+"\n"):
            with self.assertRaises(SystemExit):
                gate.verify_production_signer(Path("tools"),Path("candidate.apk"),EXPECTED,26)
    def test_missing_signer_rejected(self):
        with patch.object(gate,"run",return_value="Verifies"):
            with self.assertRaises(SystemExit):
                gate.verify_production_signer(Path("tools"),Path("candidate.apk"),EXPECTED,26)
    def test_debug_identity_rejected(self):
        with patch.object(gate,"run",return_value=signed(EXPECTED)+"Signer #1 certificate DN: CN=Android Debug"):
            with self.assertRaises(SystemExit):
                gate.verify_production_signer(Path("tools"),Path("candidate.apk"),EXPECTED,26)

class DependencyMarkerTests(unittest.TestCase):
    def inventory(self, files):
        with tempfile.TemporaryDirectory() as directory:
            apk = Path(directory) / "fixture.apk"
            with zipfile.ZipFile(apk, "w") as archive:
                for name, data in files:
                    archive.writestr(name, data)
            return gate.inspect_dependency_markers(apk)

    def test_candidates_and_unresolved_are_separate(self):
        report = self.inventory([
            ("META-INF/androidx.activity_activity.version", "1.12.3"),
            ("META-INF/kotlinx_coroutines_core.version", "1.9.0"),
            ("META-INF/androidx.arch.core_core-runtime.version", "unresolved task"),
            ("META-INF/other_unknown.version", "1.0.0"),
            ("lib/arm64-v8a/libtest.so", b"synthetic"),
            ("classes.dex", b"synthetic"),
        ])
        self.assertEqual(report["marker_count"], 4)
        self.assertEqual([x["candidate_maven_coordinate"] for x in report["candidate_coordinates"]],
                         ["androidx.activity:activity", "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm"])
        self.assertEqual(len(report["unresolved_markers"]), 2)
        self.assertEqual((report["native_library_count"], report["dex_count"]), (1, 1))
        self.assertIn("not vulnerability assessment", report["status"])

    def test_no_markers_is_not_a_security_pass(self):
        report = self.inventory([("classes.dex", b"fixture")])
        self.assertEqual(report["marker_count"], 0)
        self.assertIn("incomplete inventory", report["status"])

    def test_oversize_and_non_ascii_markers_are_unresolved(self):
        report = self.inventory([("META-INF/androidx.core_core.version", b"x"*257),
                                 ("META-INF/androidx.core_core-ktx.version", b"\xff")])
        self.assertEqual(len(report["unresolved_markers"]), 2)
        self.assertEqual(report["candidate_coordinates"], [])

    def test_duplicate_entries_are_rejected(self):
        with warnings.catch_warnings():
            warnings.simplefilter("ignore", UserWarning)
            with self.assertRaisesRegex(SystemExit, "Duplicate APK entry"):
                self.inventory([("META-INF/androidx.core_core.version", "1.0.0"),
                                ("META-INF/androidx.core_core.version", "2.0.0")])


class FootprintTests(unittest.TestCase):
    def test_static_metrics_and_budget_controls(self):
        with tempfile.TemporaryDirectory() as directory:
            apk = Path(directory) / "fixture.apk"
            with zipfile.ZipFile(apk, "w", compression=zipfile.ZIP_DEFLATED) as archive:
                archive.writestr("classes.dex", b"a"*100)
                archive.writestr("classes2.dex", b"b"*50)
                archive.writestr("assets/not-classes.dex", b"c"*20)
            first = gate.inspect_dependency_markers(apk)["footprint"]
            self.assertEqual(first["status"], "MEASURED_NO_REVIEWED_BUDGET")
            self.assertEqual(first["archive_bytes"], apk.stat().st_size)
            self.assertEqual(first["uncompressed_entry_bytes"], 170)
            self.assertEqual(first["dex_uncompressed_bytes"], 150)
            self.assertEqual(first["entry_count"], 3)
            self.assertGreater(first["dex_compressed_bytes"], 0)
            budgets = {k: first[k] for k in
                       ("archive_bytes", "uncompressed_entry_bytes", "dex_uncompressed_bytes")}
            self.assertEqual(gate.inspect_dependency_markers(apk, budgets)["footprint"]["status"], "BUDGETS_MET")
            for key in budgets:
                with self.subTest(key=key), self.assertRaisesRegex(SystemExit, "budget exceeded"):
                    gate.inspect_dependency_markers(apk, dict(budgets, **{key: budgets[key]-1}))
            for invalid in ({}, dict(budgets, archive_bytes=True), dict(budgets, dex_uncompressed_bytes=0)):
                with self.subTest(invalid=invalid), self.assertRaisesRegex(SystemExit, "reviewed APK"):
                    gate.inspect_dependency_markers(apk, invalid)

    def test_empty_inventory_rejected(self):
        with self.assertRaisesRegex(SystemExit, "entry limit"):
            gate.apk_footprint([], 100)


if __name__=="__main__":
    unittest.main()
