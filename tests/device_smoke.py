"""Explicit opt-in smoke test on an unlocked, authorized Android test device.

Does not install/uninstall packages, change default launcher, grant permissions,
or clear data. Adds then removes a temporary empty workspace page. Uses only
the launcher's accessibility tree and returns to the previous default home.
Run: python3 tests/device_smoke.py --serial TEST_SERIAL --confirm-test-device
"""
import argparse
import re
import subprocess
import time
import uuid
import xml.etree.ElementTree as ET
from editor_preview import active_editor_preview

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--serial", required=True)
parser.add_argument("--confirm-test-device", action="store_true", required=True)
args = parser.parse_args()
adb = ["adb", "-s", args.serial]
pkg = "com.goreecloud.launcher"
remote = "/data/local/tmp/gc-launcher-smoke-" + uuid.uuid4().hex + ".xml"

def run(*args):
    return subprocess.check_output(adb + list(args), text=True, timeout=30)

def home():
    return run("shell", "cmd", "package", "resolve-activity", "--brief", "-a", "android.intent.action.MAIN", "-c", "android.intent.category.HOME").strip().splitlines()[-1]

def nodes():
    try:
        run("shell", "uiautomator", "dump", remote)
        root = ET.fromstring(run("exec-out", "cat", remote))
        return [n for n in root.iter("node") if n.get("package") == pkg]
    finally:
        run("shell", "rm", "-f", remote)

def matching(label, key="text"):
    return [n for n in nodes() if n.get(key) == label]

def expect(label, key="text"):
    for _ in range(3):
        if matching(label,key):
            print("PASS",label,flush=True)
            return
        time.sleep(.4)
    raise AssertionError("Missing expected control: " + label)

def tap(label,key="text"):
    matches = matching(label,key)
    assert matches, "Missing control: " + label
    x1,y1,x2,y2=map(int,re.findall(r"\d+",matches[0].get("bounds","")))
    assert x2>x1 and y2>y1
    run("shell","input","tap",str((x1+x2)//2),str((y1+y2)//2))
    time.sleep(.6)

original_home = home()
assert original_home.startswith(tuple("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ")), "No resolved default launcher"
assert pkg not in original_home, "Use a test device with a different default home"
assert run("get-state").strip()=="device"
assert pkg in run("shell","pm","path",pkg)
try:
    run("shell","am","force-stop",pkg)
    run("shell","am","start","-W","-n",pkg+"/.HomeActivity")
    if matching("Skip setup"):
        expect("Get started")
        tap("Skip setup");expect("Skip setup?");tap("Skip");expect("Skip tips");tap("Skip tips")
    elif matching("Not now"):tap("Not now")
    start = next((n.get("content-desc") for n in nodes() if re.fullmatch(r"Page 1 of [1-8]", n.get("content-desc",""))),None)
    assert start, "Home page not available"
    count=int(start.rsplit(" ",1)[-1])
    assert count<8, "Need one free page slot for a temporary page"
    expect(start,"content-desc")
    assert not any(n.get("text") in ("⌃  All apps","All apps","Edit") for n in nodes()),"Visible home buttons"
    print("PASS minimal home",flush=True)
    def gesture(label,up=False):
        matches=[]
        for _ in range(3):
            matches=matching(label,"content-desc")
            if matches: break
            time.sleep(.4)
        assert matches,"Missing gesture target "+label
        x1,y1,x2,y2=map(int,re.findall(r"\d+",matches[0].get("bounds","")))
        x=(x1+x2)//2;y=(y1+y2)//2
        if up:
            assert y2-y1>160,"Insufficient empty workspace for test gesture"
            run("shell","input","swipe",str(x),str(y2-20),str(x),str(y1+20),"350")
        else:
            run("shell","input","swipe",str(x),str(y),str(x),str(y),"750")
        time.sleep(.6)
    gesture("Home workspace");expect("Home Editor")
    expect("Wallpapers");expect("Settings");expect("Widgets");expect("Edit shortcuts")
    assert not matching("Move right") and not matching("Add Page"),"Unexpected legacy editor text buttons"
    tap("Add page","content-desc")
    def active_preview(index):
        for _ in range(5):
            preview=active_editor_preview(nodes(),index)
            if preview is not None:return preview
            time.sleep(.4)
        raise AssertionError("Wrong selected editor preview")
    def preview_swipe(index,direction,hold=False):
        node=active_preview(index)
        x1,y1,x2,y2=map(int,re.findall(r"\d+",node.get("bounds","")))
        x,y=(x1+x2)//2,(y1+y2)//2
        dest=x+direction*min(180,(x2-x1)//3)
        if hold:
            run("shell",f"input motionevent DOWN {x} {y}; sleep 0.8; input motionevent MOVE {dest} {y}; input motionevent UP {dest} {y}")
        else:
            run("shell","input","swipe",str(x),str(y),str(dest),str(y),"300")
        time.sleep(.6)
    expect("Home Editor page indicators","content-desc")
    active_preview(count+1)
    preview_swipe(count+1,-1,hold=True);active_preview(count)
    preview_swipe(count,1,hold=True);active_preview(count+1)
    tap("Delete page","content-desc");expect("Delete home screen?");tap("Delete")
    expect(f"Page {count} of {count}","content-desc")
    gesture("Home workspace");expect("Home Editor")
    tap("Wallpapers");expect("10 originals")
    expect("Shoreline");tap("Shoreline");expect("Use on Home")
    # Preview only: never change the user's wallpaper.
    tap("Choose another")
    tap("Back","content-desc");expect("Home Editor")
    tap("Settings");expect("Launcher Settings");expect("Home screen")
    tap("Home screen");expect("Home grid");tap("More options");tap("Home grid columns");expect("Home grid columns")
    tap("Close");tap("Close settings","content-desc");expect("Home Editor")
    tap("Close Home Editor","content-desc")
    gesture("Home workspace",True);expect("Drawer search query","content-desc")
    expect("Search apps");expect("Sort","content-desc");expect("Filter","content-desc")
    assert not matching("Back to home","content-desc"),"Drawer has an explicit back control"
    tap("Filter","content-desc");tap("Launcher Settings");expect("Home screen")
    tap("Back from settings","content-desc");expect("Drawer search query","content-desc")
    # Drag down from the upper visible grid, away from the status bar.
    n=matching("Drawer search query","content-desc")[0]
    x1,y1,x2,y2=map(int,re.findall(r"\d+",n.get("bounds","")))
    x=(x1+x2)//2;y=y2+80
    run("shell","input","swipe",str(x),str(y),str(x),str(y+460),"450")
    expect(f"Page {count} of {count}","content-desc")
    assert home()==original_home,"Default home changed"
    print("PASS default launcher preserved",flush=True)
finally:
    run("shell","input","keyevent","KEYCODE_HOME")
