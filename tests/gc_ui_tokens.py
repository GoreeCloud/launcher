#!/usr/bin/env python3
"""Offline, deterministic Android XML bridge from pinned GC UI semantic source."""
import argparse
import hashlib
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
VENDOR = ROOT / "vendor/gc-ui"
OUT = ROOT / "app/src/main/res/values/gc_colors.xml"

SEMANTIC = {
    "canvas": "canvas", "surface": "surface", "surfaceRaised": "surface-tonal",
    "onSurface": "text", "onSurfaceMuted": "text-soft",
    "outline": "outline", "outlineVariant": "outline-soft",
    "error": "negative", "onError": "on-negative",
    "lensSolid": "lens-solid",
}
ACCENT = {"info": "brand", "onInfo": "on-brand", "infoContainer": "brand-container",
          "onInfoContainer": "on-brand-container"}

def render(source, lock):
    if hashlib.sha256(source).hexdigest() != lock["sha256"]:
        raise ValueError("GC UI source digest mismatch")
    if lock["repository"] != "GoreeCloud/gc-ui" or lock["path"] != "tokens/gc.tokens.json":
        raise ValueError("Unexpected token authority")
    if not re.fullmatch(r"[0-9a-f]{40}", lock["commit"]):
        raise ValueError("Exact source revision required")
    t = json.loads(source)
    if t["meta"]["license"] != "MIT" or lock["license"] != "MIT":
        raise ValueError("License mismatch")
    lines = ['<resources>', '  <!-- Generated from pinned GoreeCloud UI tokens; verify using tests/gc_ui_tokens.py. -->']
    for mode in ("light", "dark"):
        for names, roles in ((SEMANTIC, t["semantic"][mode]),
                             (ACCENT, t["accents"][lock["accent"]][mode])):
            for alias, role in names.items():
                color = roles[role]
                if not re.fullmatch(r"#[0-9A-Fa-f]{6}", color):
                    raise ValueError("Unsupported color")
                lines.append(f'  <color name="gc_{mode}_{alias}">{color.upper()}</color>')
    return "\n".join(lines + ["</resources>", ""])

def verify_native_module():
    lock = json.loads((VENDOR / "native-module-lock.json").read_text())
    source = json.loads((VENDOR / "source.json").read_text())
    if (lock["repository"], lock["commit"], lock["path"]) != (
        source["repository"], source["commit"], "android/material3-expressive/gc-ui-compose"
    ):
        raise ValueError("Native UI module source mismatch")
    root = VENDOR / "gc-ui-compose"
    expected = {
        "build.gradle.kts",
        "src/main/AndroidManifest.xml",
        "src/main/java/com/goreecloud/ui/material3/GeneratedGoreePalettes.kt",
        "src/main/java/com/goreecloud/ui/material3/GoreeAdaptiveNavigation.kt",
        "src/main/java/com/goreecloud/ui/material3/GoreeCloudExpressiveTheme.kt",
        "src/main/java/com/goreecloud/ui/material3/GoreeCustomColors.kt",
        "src/main/java/com/goreecloud/ui/material3/GoreeExpressiveControls.kt",
        "src/main/java/com/goreecloud/ui/material3/GoreeExpressiveMenus.kt",
        "src/main/java/com/goreecloud/ui/material3/GoreeExpressiveTextControls.kt",
        "src/main/java/com/goreecloud/ui/material3/GoreeExpressiveTypography.kt",
        "src/main/java/com/goreecloud/ui/material3/GoreeFloatingNavigationBar.kt",
        "src/main/java/com/goreecloud/ui/material3/GoreeMotion.kt",
        "src/test/java/com/goreecloud/ui/material3/CanonicalColorSchemeTest.kt",
        "src/test/java/com/goreecloud/ui/material3/GeneratedGoreePalettesTest.kt",
        "src/test/java/com/goreecloud/ui/material3/GoreeAdaptiveNavigationTest.kt",
        "src/test/java/com/goreecloud/ui/material3/GoreeCustomColorsTest.kt",
        "src/test/java/com/goreecloud/ui/material3/GoreeExpressiveControlsTest.kt",
        "src/test/java/com/goreecloud/ui/material3/GoreeExpressiveMenusTest.kt",
        "src/test/java/com/goreecloud/ui/material3/GoreeExpressiveTextControlsTest.kt",
        "src/test/java/com/goreecloud/ui/material3/GoreeExpressiveTypographyTest.kt",
        "src/test/java/com/goreecloud/ui/material3/GoreeMotionTest.kt",
    }
    if set(lock["files"]) != expected:
        raise ValueError("Unexpected native module manifest")
    actual = {p.relative_to(root).as_posix() for p in (root / "src").rglob("*") if p.is_file()}
    if actual | {"build.gradle.kts"} != expected:
        raise ValueError("Unexpected native source file")
    for path, digest in lock["files"].items():
        p = root / path
        if p.is_symlink() or hashlib.sha256(p.read_bytes()).hexdigest() != digest:
            raise ValueError("Native UI module source drift: " + path)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    mode = p.add_mutually_exclusive_group(required=True)
    mode.add_argument("--check", action="store_true")
    mode.add_argument("--write", action="store_true")
    args = p.parse_args()
    expected = render((VENDOR / "gc.tokens.json").read_bytes(), json.loads((VENDOR / "source.json").read_text()))
    if args.write:
        OUT.write_text(expected, encoding="utf-8")
    elif OUT.read_text(encoding="utf-8") != expected:
        raise SystemExit("GC UI resource drift; review pin and regenerate")
    verify_native_module()
    print("GC UI source, generated resource bridge and native module verified")

if __name__ == "__main__":
    main()
