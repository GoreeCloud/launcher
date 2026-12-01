"""Fresh disposable Android emulator acceptance test; never use a personal phone.
Run with --serial emulator-5554 --confirm-disposable-emulator after a fresh install.
Does not change default home, wallpaper, or launch third-party apps.
"""
import argparse
import re
import subprocess
import time
import uuid
import xml.etree.ElementTree as ET

PKG="com.goreecloud.launcher"
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument("--serial",required=True)
parser.add_argument("--confirm-disposable-emulator",required=True,action="store_true")
args=parser.parse_args()
assert re.fullmatch(r"emulator-\d+",args.serial), "Emulator serial required"
adb=["adb","-s",args.serial]
def run(*parts):
    return subprocess.check_output(adb+list(parts),text=True,timeout=35)
assert run("shell","getprop","ro.kernel.qemu").strip()=="1" or run("shell","getprop","ro.boot.qemu").strip()=="1", "Not an emulator"
remote="/data/local/tmp/launcher-motion-"+uuid.uuid4().hex+".xml"
def tree():
    try:
        run("shell","uiautomator","dump",remote)
        return [n for n in ET.fromstring(run("exec-out","cat",remote)).iter("node") if n.get("package")==PKG]
    finally:
        run("shell","rm","-f",remote)
def wait_for(label,key="text",timeout=25):
    deadline=time.monotonic()+timeout
    while time.monotonic()<deadline:
        try:
            for n in tree():
                if n.get(key)==label:
                    return n
        except (subprocess.SubprocessError,ET.ParseError):
            pass
        time.sleep(.35)
    raise AssertionError("Missing "+label)
def bounds(n):
    x1,y1,x2,y2=map(int,re.findall(r"\d+",n.get("bounds","")))
    assert x2>x1 and y2>y1
    return x1,y1,x2,y2
def center(n):
    x1,y1,x2,y2=bounds(n)
    return ((x1+x2)//2,(y1+y2)//2)
def touch(*parts):
    run("shell","input",*map(str,parts))
def tap(label,key="text"):
    touch("tap",*center(wait_for(label,key)))
def swipe_workspace(direction):
    x1,y1,x2,y2=bounds(wait_for("Home workspace","content-desc"))
    x=(x1+x2)//2;y=(y1+y2)//2
    if direction=="up":
        assert y2-y1>160
        touch("swipe",x,y2-12,x,y1+12,350)
    else:
        assert x2-x1>160
        start,end=(x2-25,x1+25) if direction=="left" else (x1+25,x2-25)
        touch("swipe",start,y,end,y,350)
def home():
    return run("shell","cmd","package","resolve-activity","--brief","-a","android.intent.action.MAIN","-c","android.intent.category.HOME").strip().splitlines()[-1]
original=home()
assert "/" in original and PKG not in original
run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
wait_for("Setup Wizard")
tap("Review recommended settings")
wait_for("Set as default launcher")
tap("Finish setup without changing default")
wait_for("Page 1 of 2","content-desc")
print("PASS first-launch review and optional default action",flush=True)
swipe_workspace("left")
wait_for("Page 2 of 2","content-desc")
swipe_workspace("right")
wait_for("Page 1 of 2","content-desc")
print("PASS horizontal home transitions",flush=True)
def open_editor():
    x,y=center(wait_for("Home workspace","content-desc"))
    touch("swipe",x,y,x,y,800)
    wait_for("Home Editor")
    plus=bounds(wait_for("Add page","content-desc"))
    footer=[bounds(wait_for(label)) for label in ("Wallpapers","Settings","Widgets","Edit shortcuts")]
    assert plus[3]<min(b[1] for b in footer),"Add page not above editor footer"
    assert max(b[1] for b in footer)-min(b[1] for b in footer)<=8,"Editor footer labels not aligned"
def assert_clean_home():
    wait_for("Page 1 of 2","content-desc")
    assert not any(n.get("text") in ("Done","Folder","Delete empty","Editing recommendations switches to Manual") for n in tree()), "Legacy editing toolbar visible on normal home"
    assert not any(n.get("content-desc")=="Editing actions" for n in tree())
open_editor()
tap("Home preview 1","content-desc")
assert_clean_home()
open_editor()
tap("Edit shortcuts")
wait_for("Done")
tap("Done")
assert_clean_home()
open_editor()
tap("Edit shortcuts")
wait_for("Done")
touch("keyevent","KEYCODE_BACK")
assert_clean_home()
print("PASS explicit edit mode; preview, Done and Back return to clean home",flush=True)
swipe_workspace("up")
wait_for("All apps")
wait_for("Sort","content-desc")
deadline=time.monotonic()+20
while time.monotonic()<deadline:
    candidates=[n for n in tree() if n.get("long-clickable")=="true" and n.get("content-desc")]
    if candidates: break
    time.sleep(.5)
assert candidates,"No long-press app targets"
x,y=center(candidates[0])
touch("swipe",x,y,x,y,800)
wait_for("App shortcuts")
tap("Close app shortcuts","content-desc")
wait_for("All apps")
print("PASS drawer app context menu",flush=True)
tap("Search","content-desc")
wait_for("Universal Search")
touch("text","2+3*4")
wait_for("Instant result · Calculator")
wait_for("14")
tap("Clear search","content-desc")
touch("text","wifi")
wait_for("Wi-Fi settings")
tap("Clear search","content-desc")
touch("keyevent","KEYCODE_BACK")
print("PASS local calculator and allowlisted device search",flush=True)
touch("keyevent","KEYCODE_BACK")
wait_for("Page 1 of 2","content-desc")
swipe_workspace("up")
title=wait_for("All apps")
x,y=center(title)
touch("swipe",x,y,x,y+350,400)
wait_for("Page 1 of 2","content-desc")
assert home()==original,"Default launcher changed"
print("PASS repeated drawer open/close and unchanged default",flush=True)
