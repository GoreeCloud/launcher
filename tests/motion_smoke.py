"""Fresh disposable Android emulator acceptance test; never use a personal phone.
Run with --serial emulator-5554 --confirm-disposable-emulator after a fresh install.
Does not change default home, wallpaper, or launch third-party apps.
"""
import argparse
import re
import shlex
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
def tree(all_packages=False):
    try:
        run("shell","uiautomator","dump",remote)
        return [n for n in ET.fromstring(run("exec-out","cat",remote)).iter("node") if all_packages or n.get("package")==PKG]
    finally:
        run("shell","rm","-f",remote)
def wait_for(label,key="text",timeout=25,all_packages=False):
    deadline=time.monotonic()+timeout
    while time.monotonic()<deadline:
        try:
            for n in tree(all_packages):
                if n.get(key)==label:
                    return n
        except (subprocess.SubprocessError,ET.ParseError):
            pass
        time.sleep(.35)
    print("Visible launcher labels:",[(n.get("text"),n.get("content-desc"),n.get("long-clickable")) for n in tree() if n.get("text") or n.get("content-desc")][:40],flush=True)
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
    if direction in ("up","down"):
        assert y2-y1>160
        start,end=(y2-12,y1+12) if direction=="up" else (y1+12,y2-12)
        touch("swipe",x,start,x,end,350)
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
swipe_workspace("down")
wait_for("Pull-down · On-device")
touch("text",shlex.quote("2+3*4"))
wait_for("14")
tap("Close Universal Search","content-desc")
wait_for("Page 1 of 2","content-desc")
print("PASS default swipe-down opens top Universal Search and closes to home",flush=True)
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
# Use a known installed fixture, not a system app or a long-clickable flag.
# The merged semantics may expose the label as text or content description.
fixture=None
deadline=time.monotonic()+40
while time.monotonic()<deadline and fixture is None:
    fixture=next((n for n in tree() if n.get("content-desc")=="AAA Launcher QA" or n.get("text")=="AAA Launcher QA"),None)
    if fixture is None: time.sleep(.5)
assert fixture is not None,"Installed QA app not visible in drawer"
x,y=center(fixture)
touch("swipe",x,y,x,y,800)
wait_for("App shortcuts")
tap("Close app shortcuts","content-desc")
wait_for("All apps")
print("PASS drawer app context menu",flush=True)
tap("Search","content-desc")
wait_for("Universal Search")
touch("text",shlex.quote("2+3*4"))
wait_for("Instant result · Calculator")
wait_for("14")
tap("Clear search","content-desc")
touch("text","wifi")
wait_for("Wi-Fi settings")
tap("Clear search","content-desc")
tap("Search","content-desc")
print("PASS local calculator and allowlisted device search",flush=True)
if not any(n.get("content-desc")=="Page 1 of 2" for n in tree()):
    touch("keyevent","KEYCODE_BACK")
wait_for("Page 1 of 2","content-desc")
swipe_workspace("up")
title=wait_for("All apps")
x,y=center(title)
touch("swipe",x,y,x,y+350,400)
wait_for("Page 1 of 2","content-desc")
# Bind only on a disposable emulator. Android's official binding confirmation
# remains in the app; the shell grant is scoped to the QA runner.
run("shell","appwidget","grantbind","--package",PKG,"--user","0")
open_editor()
tap("Widgets")
tap("AAA Launcher QA Widget")
widget=wait_for("QA widget hold target",timeout=40,all_packages=True)
def widget_ids():
    data=run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml")
    root=ET.fromstring(data)
    assert root.tag=="map"
    return {n.get("name"):n.get("value") for n in root if re.fullmatch(r"widget_(?:extra_)?[0-9]+",n.get("name",""))}
bound=widget_ids()
assert len(bound)==1,"Expected exactly one fixture widget"
x,y=center(widget)
touch("tap",x,y)
wait_for("Disposable launcher test application",all_packages=True)
touch("keyevent","KEYCODE_BACK")
widget=wait_for("QA widget hold target",timeout=40,all_packages=True)
x,y=center(widget)
touch("swipe",x,y,x,y,900)
wait_for("Widget options")
tap("Remove widget")
wait_for("Remove widget?")
tap("Cancel")
wait_for("Widget options")
assert widget_ids()==bound,"Cancel unexpectedly removed widget"
tap("Remove widget")
wait_for("Remove widget?")
tap("Remove")
wait_for("Page 1 of 2","content-desc")
assert not widget_ids(),"Widget binding remains in launcher preferences"
assert not any(n.get("text")=="QA widget hold target" for n in tree(True)), "Widget remains after removal"
assert home()==original,"Default launcher changed"
print("PASS fixture widget long press, cancel and confirmed removal",flush=True)
print("PASS repeated drawer open/close and unchanged default",flush=True)

# Phase 2: select real settings, enable the bar, exercise both search dialogs.
def settings_item(label):
    for _ in range(8):
        n=next((n for n in tree() if n.get("text")==label),None)
        if n is not None:
            touch("tap",*center(n))
            return
        touch("swipe",540,1600,540,550,350)
    raise AssertionError("Settings item not found: "+label)

def open_settings():
    swipe_workspace("up")
    wait_for("All apps")
    tap("Settings","content-desc")
    wait_for("Launcher Settings")

def back_to_home():
    tap("Back from settings","content-desc")
    wait_for("All apps")
    touch("keyevent","KEYCODE_BACK")
    wait_for("Page 1 of 2","content-desc")

open_settings()
settings_item("Search presentation")
tap("Windowed")
settings_item("Home search bar")
tap("Top of home")
back_to_home()
tap("Open home search","content-desc")
wait_for("Windowed · On-device")
touch("text",shlex.quote("2+3*4"))
wait_for("14")
tap("Close Universal Search","content-desc")
wait_for("Page 1 of 2","content-desc")
tap("Open home search","content-desc")
wait_for("Windowed · On-device")
assert not any(n.get("text")=="14" for n in tree()),"Search query survived close"
tap("Close Universal Search","content-desc")
open_settings()
settings_item("Search presentation")
tap("Immersive")
settings_item("Home search bar")
tap("Above dock")
back_to_home()
tap("Open home search","content-desc")
wait_for("Immersive · On-device")
touch("text","wifi")
wait_for("Wi-Fi settings")
tap("Close Universal Search","content-desc")
wait_for("Page 1 of 2","content-desc")
assert home()==original
print("PASS windowed and immersive search, opt-in home bar and fresh query on reopen",flush=True)
