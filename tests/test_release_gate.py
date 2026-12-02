import unittest
from unittest.mock import patch
from pathlib import Path
import release_gate as gate

EXPECTED = "a"*64
OLD = "b"*64

def signed(cert):
    return "Signer #1 certificate SHA-256 digest: "+cert+"\n"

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

if __name__=="__main__":
    unittest.main()
