from pathlib import Path
import tempfile
import unittest
import warnings
import zipfile
import package_notices as notices

class NoticeTests(unittest.TestCase):
    def check(self, change=None):
        with tempfile.TemporaryDirectory() as temp:
            apk = Path(temp) / "fixture.apk"
            with zipfile.ZipFile(apk, "w") as z:
                for name, source in notices.NOTICES.items():
                    data = (notices.ROOT / source).read_bytes()
                    if name.endswith("MIT.txt"):
                        if change == "missing":
                            continue
                        if change == "modified":
                            data = b"x" + data[1:]
                    z.writestr(name, data)
                    if name.endswith("MIT.txt") and change == "duplicate":
                        with warnings.catch_warnings():
                            warnings.simplefilter("ignore", UserWarning)
                            z.writestr(name, data)
            notices.verify(apk)

    def test_exact(self):
        self.check()

    def test_missing(self):
        with self.assertRaises(ValueError):
            self.check("missing")

    def test_modified_same_size(self):
        with self.assertRaises(ValueError):
            self.check("modified")

    def test_duplicate(self):
        with self.assertRaises(ValueError):
            self.check("duplicate")

if __name__ == "__main__":
    unittest.main()
