"""Require exact first-party license texts in the release APK; no binary execution."""
import argparse
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parents[1]
NOTICES = {
    "assets/licenses/launcher-Apache-2.0.txt": "LICENSE",
    "assets/licenses/goreecloud-ui-MIT.txt": "vendor/gc-ui/LICENSE",
}

def verify(apk):
    with zipfile.ZipFile(apk) as archive:
        for entry, source in NOTICES.items():
            expected = (ROOT / source).read_bytes()
            matches = [i for i in archive.infolist() if i.filename == entry]
            if len(matches) != 1 or matches[0].file_size != len(expected):
                raise ValueError("Missing, duplicate or invalid license entry: " + entry)
            if archive.read(matches[0]) != expected:
                raise ValueError("License bytes differ: " + entry)

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    verify(parser.parse_args().apk)
    print("Exact Launcher and GC UI packaged license texts verified")
