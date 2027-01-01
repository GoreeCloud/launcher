"""Disposable emulator only: real old-to-new APK update and layout recovery.
The workflow supplies synthetic, never-production signed APKs. No secrets,
personal device, shell role grants, clear-data, uninstall or preference edits.
"""
import argparse
import re
import subprocess
import time
import uuid
import xml.etree.ElementTree as ET
from pathlib import Path
from settings_route import next_tap

PKG="com.goreecloud.launcher"
FIXTURE="AAA Launcher QA"
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument("--serial",required=True)
parser.add_argument("--confirm-disposable-emulator",required=True,action="store_true")
parser.add_argument("--old-apk",required=True,type=Path)
parser.add_argument("--new-apk",required=True,type=Path)
parser.add_argument("--final-apk",required=True,type=Path)
parser.add_argument("--old-code",required=True,type=int)
parser.add_argument("--new-code",required=True,type=int)
parser.add_argument("--final-code",required=True,type=int)
args=parser.parse_args()
assert args.final_code>args.new_code>args.old_code
assert re.fullmatch(r"emulator-\d+",args.serial)
adb=["adb","-s",args.serial]
def run(*parts):
    return subprocess.check_output(adb+list(map(str,parts)),text=True,timeout=60)
assert run("shell","getprop","ro.kernel.qemu").strip()=="1" or run("shell","getprop","ro.boot.qemu").strip()=="1"
assert not subprocess.run(adb+["shell","pm","path",PKG],capture_output=True,text=True,timeout=35).stdout.strip(), "Launcher already installed"
assert args.old_apk.is_file() and args.new_apk.is_file() and args.final_apk.is_file()
remote="/data/local/tmp/launcher-upgrade-"+uuid.uuid4().hex+".xml"

def tree():
    try:
        run("shell","uiautomator","dump",remote)
        return [n for n in ET.fromstring(run("exec-out","cat",remote)).iter("node") if n.get("package")==PKG]
    finally:
        run("shell","rm","-f",remote)

def find(label,key="text",timeout=25):
    end=time.monotonic()+timeout
    while time.monotonic()<end:
        try:
            for n in tree():
                if n.get(key)==label:return n
        except (subprocess.SubprocessError,ET.ParseError):pass
        time.sleep(.4)
    raise AssertionError("Missing "+label+"; labels="+str([(n.get("text"),n.get("content-desc")) for n in tree()][:50]))

def bounds(node):
    coords=list(map(int,re.findall(r"\d+",node.get("bounds",""))))
    assert len(coords)==4 and coords[0]<coords[2] and coords[1]<coords[3]
    return coords

def center(node):
    x1,y1,x2,y2=bounds(node)
    return (x1+x2)//2,(y1+y2)//2

def touch(*parts):run("shell","input",*parts)
def tap(label,key="text"):touch("tap",*center(find(label,key)))
def workspace(direction):
    x1,y1,x2,y2=bounds(find("Home workspace","content-desc"))
    x,y=(x1+x2)//2,(y1+y2)//2
    pts={"up":(x,y2-12,x,y1+12),"down":(x,y1+12,x,y2-12),"left":(x2-25,y,x1+25,y),"right":(x1+25,y,x2-25,y)}
    touch("swipe",*pts[direction],350)
def settings_item(label,click=True):
    w,h=map(int,re.findall(r"(\d+)x(\d+)",run("shell","wm","size"))[-1])
    direction=1
    previous=None
    for _ in range(45):
        nodes=tree()
        all_settings=next((n for n in nodes if n.get("text")=="All settings"),None)
        if all_settings is not None and label!="All settings":
            touch("tap",*center(all_settings))
            continue
        n=next((n for n in nodes if n.get("text")==label),None)
        if n is not None:
            if click:touch("tap",*center(n))
            return n
        step=next_tap(nodes,label)
        if step is not None:
            touch("tap",*center(step));time.sleep(.6);previous=None;direction=1
            continue
        signature=tuple((n.get("text"),n.get("bounds")) for n in nodes if n.get("text"))
        if signature==previous: direction=-direction
        previous=signature
        start,end=(.78,.42) if direction>0 else (.42,.78)
        touch("swipe",w//2,int(h*start),w//2,int(h*end),480)
    raise AssertionError("Settings item not found: "+label)
def find_drawer():
    """The control in the drawer that leads to settings: the filter in the search bar, or a button before Build 83."""
    deadline=time.monotonic()+25
    while time.monotonic()<deadline:
        for label in ("Filter","Settings"):
            if any(n.get("content-desc")==label for n in tree()):return label
        time.sleep(.4)
    raise AssertionError("Drawer did not open")
def settings():
    workspace("up");tap(find_drawer(),"content-desc")
    if any(n.get("content-desc")=="Drawer search query" for n in tree()):tap("Launcher Settings")
    find("Back from settings","content-desc")
def leave_settings():
    # A page of settings has its own way back; older versions had one list.
    if any(n.get("content-desc")=="Back to all settings" for n in tree()):tap("Back to all settings","content-desc")
    tap("Back from settings","content-desc");find_drawer();touch("keyevent","KEYCODE_BACK")
def home():
    return run("shell","cmd","package","resolve-activity","--brief","-a","android.intent.action.MAIN","-c","android.intent.category.HOME").strip().splitlines()[-1]
def launch():
    run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
def installed_code():
    text=run("shell","dumpsys","package",PKG)
    return int(re.search(r"\bversionCode=(\d+)",text).group(1))

def search_settings():
    workspace("down")
    find("Universal Search query","content-desc")
    # From Build 75 search has no settings button; its settings are in Launcher Settings.
    if not any(n.get("content-desc")=="Universal Search Settings" for n in tree()):
        tap("Close Universal Search","content-desc");find("Page 1 of 2","content-desc");settings()
        return "home"
    tap("Universal Search Settings","content-desc")
    end=time.monotonic()+25
    while time.monotonic()<end:
        titles={n.get("text") for n in tree()}
        if "Launcher Settings" in titles:return True
        if "Universal Search Settings" in titles:return False
        time.sleep(.3)
    raise AssertionError("Neither legacy nor unified settings opened")
def open_ai_credentials(unified):
    if unified:
        # Use the actual searchable catalog, not a coordinate scroll across
        # a long group whose partially visible title can be clipped by chrome.
        find("Launcher Settings")
        tap("Search settings")
        touch("text","Configure%sAI%sSuppor")
        find("1 matching setting")
        find("Launcher Settings")
        result=find("Configure AI Support")
        header=bounds(find("Launcher Settings"))
        assert bounds(result)[1]>=header[3],"AI settings result overlaps header"
        touch("tap",*center(result))
    else:
        settings_item("Configure AI Support")
    find("AI Support configuration")

def configure_synthetic_key():
    unified=search_settings()
    open_ai_credentials(unified)
    tap("OpenRouter API key")
    touch("text","gc-disposable-qa-key-never-send")
    settings_item("Save and enable AI")
    find("AI Support")
    tap("Close Universal Search","content-desc")
    find("Page 1 of 2","content-desc")
def assert_vault_configured():
    unified=search_settings()
    open_ai_credentials(unified)
    find("Configured")
    tap("Back")
    find("Launcher Settings" if unified else "Universal Search Settings")
    if unified=="home":
        tap("Clear settings search","content-desc");find("Launcher Settings");leave_settings();find("Page 1 of 2","content-desc")
        print("PASS encrypted synthetic OpenRouter configuration decrypts after restart or update",flush=True)
        return
    if unified:
        tap("Clear settings search","content-desc")
        find("Launcher Settings")
        tap("Back from settings","content-desc")
    else:tap("Back")
    find("Universal Search query","content-desc")
    tap("Close Universal Search","content-desc")
    find("Page 1 of 2","content-desc")
    print("PASS encrypted synthetic OpenRouter configuration decrypts after restart or update",flush=True)

original=home()
assert "/" in original and not original.startswith(PKG+"/")
assert "Success" in run("install",args.old_apk)
assert installed_code()==args.old_code
launch()
find("Setup Wizard")
tap("Review recommended settings")
tap("Finish setup without changing default")
find("Page 1 of 2","content-desc")
# Set a non-default icon size through actual UI, then place a synthetic app.
settings()
settings_item("Icon size")
tap("56")
leave_settings()
find("Page 1 of 2","content-desc")
workspace("left")
find("Page 2 of 2","content-desc")
x1,y1,x2,y2=bounds(find("Home workspace","content-desc"))
target=(x1+(x2-x1)//5,y2-min(110,(y2-y1)//4))
workspace("up")
find_drawer()
source=center(find(FIXTURE,"content-desc"))
touch("draganddrop",*source,*target,1800)
find("Page 2 of 2","content-desc")
before=bounds(find(FIXTURE,"content-desc"))
def grid_position():
    # Each version draws a shortcut in one full cell. Compare the cell, because Build 68
    # spreads rows over the page instead of stacking them at a fixed height. Build 72 centers
    # the columns, so the column is counted from the middle of the page, which both share.
    x1,y1,x2,y2=bounds(find(FIXTURE,"content-desc"))
    left,_,right,_=bounds(find("Home workspace","content-desc"))
    page_bottom=bounds(find("Page 2 of 2","content-desc"))[1]
    assert y2<=page_bottom+2,"Shortcut extends past the page"
    return round(((x1+x2)-(left+right))/2/(x2-x1)+2),(page_bottom-(y1+y2)/2)//(y2-y1)
before_cell=grid_position()
workspace("right")
find("Page 1 of 2","content-desc")
settings()
settings_item("Local recovery copy")
tap("Save current layout locally")
find("Save recovery copy?")
tap("Save")
settings_item("Saved on this device",click=False)
leave_settings()
find("Page 1 of 2","content-desc")
assert home()==original
print("PASS old preview: real sparse shortcut, custom appearance and saved recovery",flush=True)
configure_synthetic_key()
run("shell","am","force-stop",PKG)
launch()
find("Page 1 of 2","content-desc")
assert_vault_configured()

# Actual Android PackageManager update, not an uninstall/reinstall.
run("shell","am","force-stop",PKG)
assert "Success" in run("install","-r",args.new_apk)
assert installed_code()==args.new_code
assert home()==original,"Upgrade changed default launcher"
launch()
find("Page 1 of 2","content-desc")
assert not any(n.get("text")=="Setup Wizard" for n in tree()),"Onboarding reset"
workspace("left")
find("Page 2 of 2","content-desc")
assert bounds(find(FIXTURE,"content-desc"))==before,"Shortcut geometry changed after upgrade"
workspace("right")
find("Page 1 of 2","content-desc")
settings()
settings_item("56 dp",click=False)
settings_item("Saved on this device",click=False)
print("PASS real rotated non-debug update preserves layout, appearance, recovery and original Home",flush=True)
leave_settings()
find("Page 1 of 2","content-desc")
assert_vault_configured()

# Test restoring the pre-upgrade recovery file, through UI only.
find("Page 1 of 2","content-desc")
settings()
settings_item("Icon size")
tap("40")
settings_item("40 dp",click=False)
settings_item("Local recovery copy")
tap("Restore last recovery copy")
find("Replace current layout?")
tap("Restore")
# Restore saves a recovery copy asynchronously, then returns to home on success.
# Do not stop the process until its actual completion transition is visible.
find("Home workspace","content-desc",timeout=35)
find("Page 1 of 2","content-desc")
run("shell","am","force-stop",PKG)
launch()
find("Page 1 of 2","content-desc")
workspace("left")
find("Page 2 of 2","content-desc")
assert bounds(find(FIXTURE,"content-desc"))==before,"Recovery changed saved shortcut"
workspace("right")
find("Page 1 of 2","content-desc")
settings()
settings_item("56 dp",click=False)
assert home()==original
result=subprocess.run(adb+["shell","run-as",PKG,"id"],capture_output=True,text=True,timeout=35)
assert result.returncode!=0 and "not debuggable" in (result.stdout+result.stderr).lower(),"Release remains debuggable"
print("PASS pre-upgrade local recovery restores appearance and sparse layout in non-debug APK",flush=True)
leave_settings()
find("Page 1 of 2","content-desc")
assert_vault_configured()

# Verify the same new signer can replace the bridge with a strictly newer
# production-only-shaped APK. Synthetic keys only; no publication approval.
run("shell","am","force-stop",PKG)
assert "Success" in run("install","-r",args.final_apk)
assert installed_code()==args.final_code
assert home()==original,"Production-only-shaped update changed default home"
launch()
find("Page 1 of 2","content-desc")
workspace("left")
find("Page 2 of 2","content-desc")
assert grid_position()==before_cell,f"Final update moved the shortcut: {before_cell} to {grid_position()}"
workspace("right")
find("Page 1 of 2","content-desc")
assert_vault_configured()
result=subprocess.run(adb+["shell","run-as",PKG,"id"],capture_output=True,text=True,timeout=35)
assert result.returncode!=0 and "not debuggable" in (result.stdout+result.stderr).lower()
print("PASS synthetic bridge-to-new-only update preserves layout and decrypted credential configuration",flush=True)
