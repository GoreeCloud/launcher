"""Fresh disposable Android emulator acceptance test; never use a personal phone.
Run with --serial emulator-5554 --confirm-disposable-emulator after a fresh install.
Only the disposable emulator may change its default home during the final role test; it restores the original home. Only synthetic built-in wallpaper may be applied on the disposable emulator; no personal device access.
"""
import argparse
import json
import os
from pathlib import Path
import re
import shlex
import subprocess
import struct
import time
import uuid
import xml.etree.ElementTree as ET
from search_focus import focused_search_input
from editor_preview import active_editor_preview
from settings_route import next_tap

PKG="com.goreecloud.launcher"
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument("--serial",required=True)
parser.add_argument("--confirm-disposable-emulator",required=True,action="store_true")
parser.add_argument("--focused",choices=("setup","profiles","interactions","widgets","reset","look"))
parser.add_argument("--shortcut-evidence",type=Path,metavar="NEW_PRIVATE_DIRECTORY",
                    help="Keep shortcut-scroll diagnostic snapshots locally; synthetic disposable emulator only")
parser.add_argument("--visual-evidence",type=Path,metavar="HOSTED_SYNTHETIC_DIRECTORY",
                    help="Capture an allowlisted set of non-secret states on the fresh hosted QA runner only")
args=parser.parse_args()
assert re.fullmatch(r"emulator-\d+",args.serial), "Emulator serial required"
adb=["adb","-s",args.serial]
def run(*parts):
    return subprocess.check_output(adb+list(parts),text=True,timeout=35)
assert run("shell","getprop","ro.kernel.qemu").strip()=="1" or run("shell","getprop","ro.boot.qemu").strip()=="1", "Not an emulator"
VISUAL_STATES=("home-center","home-editor","search-settings-light","wallpaper-collection",
               "wallpaper-preview","widget-catalog","launcher-settings-light","launcher-settings-dark","folder",
               "app-menu","glance-weather","folder-compact","folder-expanded","settings-category",
               "drawer","drawer-search","drawer-sort","drawer-filter","work-home")
if args.visual_evidence is not None:
    assert os.environ.get("GITHUB_ACTIONS")=="true" and os.environ.get("CI")=="true"
    assert args.focused is None and args.serial=="emulator-5554"
    assert run("emu","avd","name").splitlines()[0].strip()=="launcher_motion_qa"
    expected=Path(os.environ["RUNNER_TEMP"]).resolve()/"launcher-visual-evidence"
    assert args.visual_evidence.resolve()==expected and not expected.exists()
    expected.mkdir(mode=0o700)

def capture_visual(state):
    if args.visual_evidence is None:return
    assert state in VISUAL_STATES
    # Never capture a secure credential window or another application's foreground.
    assert_secure_window(False)
    png=subprocess.check_output(adb+["exec-out","screencap","-p"],timeout=20)
    assert 32<len(png)<=12_000_000 and png[:8]==b"\x89PNG\r\n\x1a\n"
    assert png[12:16]==b"IHDR" and struct.unpack(">II",png[16:24])==(1080,1920)
    with (args.visual_evidence/(state+".png")).open("xb") as f:f.write(png)
    print("Captured synthetic visual state:",state,flush=True)

remote="/data/local/tmp/launcher-motion-"+uuid.uuid4().hex+".xml"
def hierarchy():
    # Android's own tool sometimes answers "null root node" while a window changes. Ask again; a screen that never comes still fails.
    try:
        for attempt in range(4):
            run("shell","rm","-f",remote);run("shell","uiautomator","dump",remote);data=run("exec-out","cat",remote)
            if data.lstrip().startswith("<"):break
            time.sleep(1)
        return data
    finally:
        run("shell","rm","-f",remote)
def tree(all_packages=False):
    return [n for n in ET.fromstring(hierarchy()).iter("node") if all_packages or n.get("package")==PKG]
def shortcut_evidence(stage):
    if args.shortcut_evidence is None:
        return
    try:
        data=hierarchy()
        nodes=list(ET.fromstring(data).iter("node"))
        fields={label:[n.get("bounds") for n in nodes if n.get("package")==PKG and n.get(key)==label]
                for key,label in (("content-desc","Close app shortcuts"),("content-desc","App shortcut actions"),
                                  ("text","App info"),("text","Remove from page"))}
        (args.shortcut_evidence/(stage+".json")).write_text(json.dumps(fields,indent=2)+"\n",encoding="utf-8")
        (args.shortcut_evidence/(stage+".xml")).write_text(data,encoding="utf-8")
    except (OSError,subprocess.SubprocessError,ET.ParseError) as exc:
        print(f"Shortcut hierarchy diagnostic {stage}: {type(exc).__name__}",flush=True)
    try:
        png=subprocess.check_output(adb+["exec-out","screencap","-p"],timeout=15)
        if png.startswith(b"\x89PNG\r\n\x1a\n"):
            (args.shortcut_evidence/(stage+".png")).write_bytes(png)
    except (OSError,subprocess.SubprocessError) as exc:
        print(f"Shortcut screenshot diagnostic {stage}: {type(exc).__name__}",flush=True)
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
def menu_of(node):
    """Hold an icon and return the words in its menu."""
    x,y=center(node);touch("swipe",x,y,x,y,900);wait_for("Close app shortcuts","content-desc")
    return {n.get("text") for n in tree() if n.get("text")}
def answer_uninstall(confirm):
    """Answer Android's own question. The launcher must not remove anything without it."""
    deadline=time.monotonic()+30
    while time.monotonic()<deadline:
        nodes=[n for n in tree(True) if (n.get("package") or "").endswith("packageinstaller")]
        for n in nodes:
            if n.get("clickable")=="true" and (n.get("resource-id")=="android:id/button"+("1" if confirm else "2") or n.get("text") in (("OK","Uninstall") if confirm else ("Cancel",))):
                x,y=center(n);touch("tap",x,y);return
        time.sleep(.5)
    raise AssertionError("Android did not ask before uninstalling")
def installed(package,user=0):
    return "package:"+package in run("shell","pm","list","packages","--user",str(user),package).split()
def assert_secure_window(expected):
    dump=run("shell","dumpsys","window","windows")
    focus=re.search(r"mCurrentFocus=Window\{([0-9a-f]+)\b",dump)
    if not focus:
        dump=run("shell","dumpsys","window")
        focus=re.search(r"mCurrentFocus=Window\{([0-9a-f]+)\b",dump)
    assert focus,"No focused window"
    blocks=re.split(r"(?m)^\s*Window #\d+ ",dump)
    block=next((b for b in blocks[1:] if b.startswith("Window{"+focus.group(1)+" ")),None)
    assert block and PKG in block,"Expected focused launcher window"
    attrs=re.search(r"(?ms)mAttrs=\{(.*?)(?:\n\s*m[A-Z]|\n\s*})",block)
    assert attrs,"No focused window attributes"
    flags=re.search(r"(?m)\bfl=([^\n]+)",attrs.group(1))
    assert flags,"No focused window flags"
    raw=flags.group(1).strip()
    secure=bool(re.search(r"\bSECURE\b",raw))
    if re.fullmatch(r"0x[0-9a-fA-F]+",raw):secure=bool(int(raw,16)&0x2000)
    assert secure==expected,"Focused window screenshot policy mismatch"
def bounds(n):
    x1,y1,x2,y2=map(int,re.findall(r"\d+",n.get("bounds","")))
    assert x2>x1 and y2>y1
    return x1,y1,x2,y2
def assert_folder_header(first,search_enabled=False):
    actions=bounds(wait_for("Folder actions","content-desc"))
    assert actions[3]<=first[1],"Folder actions must sit above app grid"
    if search_enabled:
        search=bounds(wait_for("Find apps in folder"))
        assert actions[3]<=search[1] and search[3]<=first[1],"Folder search must sit between header actions and app grid"
    else:
        assert not any(n.get("text")=="Find apps in folder" for n in tree()),"Folder search must be off by default"
    assert not any(re.fullmatch(r"\d+ apps?",n.get("text") or "") for n in tree()),"Folder must not display a membership count"
    width,height=map(int,re.findall(r"(\d+)x(\d+)",run("shell","wm","size"))[-1])
    assert first[3]>height*.6,"A short folder must open near the bottom of the screen"

def assert_uniform_folder_panel(title,last,close):
    """Default White folder must be one opaque color, including the padding around its content."""
    density=int(re.findall(r"density:\s*(\d+)",run("shell","wm","density"))[-1])
    dp=lambda value:int(value*density/160)
    raw=subprocess.check_output(adb+["exec-out","screencap"],timeout=35)
    w,h,fmt=struct.unpack_from("<III",raw)
    assert fmt in (1,2) and 0<w<=4096 and 0<h<=4096,"Unexpected emulator screenshot format"
    offset=len(raw)-w*h*4
    assert offset in (12,16),"Unexpected screenshot stride or header"
    points=panel_sample_points(title,last,close,dp)
    colors={name:tuple(raw[offset+(y*w+x)*4:offset+(y*w+x)*4+3]) for name,(x,y) in points.items()}
    assert all(min(rgb)>=250 for rgb in colors.values()),f"White folder panel is not uniform: {colors}"
def panel_sample_points(title,last,close,dp):
    row=(title[1]+title[3])//2
    return {"left padding":(title[0]-dp(6),row),"header gap":(title[2]-dp(4),row),
            "right padding":(close[2]+dp(6),row),"bottom padding":((title[0]+title[2])//2,last[3]+dp(5))}

def center(n):
    x1,y1,x2,y2=bounds(n)
    return ((x1+x2)//2,(y1+y2)//2)
def touch(*parts):
    run("shell","input",*map(str,parts))
def tap(label,key="text"):
    touch("tap",*center(wait_for(label,key)))
def in_drawer(nodes):
    return any(n.get("content-desc")=="Drawer search query" for n in nodes)
def wait_drawer():
    """The search bar is always at the top of all apps."""
    return wait_for("Drawer search query","content-desc")
def drawer_settings():
    tap("Filter","content-desc");tap("Launcher Settings");wait_for("Back from settings","content-desc")
def drawer_filter(label,also=()):
    """Chooses in the filter panel and closes it again."""
    tap("Filter","content-desc")
    for other in also:wait_for(other)
    tap(label);tap("Filter","content-desc");deadline=time.monotonic()+15
    while any(n.get("text")=="Launcher Settings" for n in tree()) and time.monotonic()<deadline:time.sleep(.25)
def leave_settings():
    """Close settings from the list of places or from inside one of them."""
    tap("Close settings","content-desc")
def home_rows(top,bottom,rows=6,icon=48,gap=16):
    """Top of the first line and line height of a page without widgets on top, at the default spacing, in pixels."""
    density=int(re.findall(r"density: (\d+)",run("shell","wm","density"))[-1])/160
    height=min((bottom-top)/rows,(icon+20+gap)*density)
    return bottom-height*rows,height
def swipe_workspace(direction):
    x1,y1,x2,y2=bounds(wait_for("Home workspace","content-desc"))
    x=(x1+x2)//2;y=(y1+y2)//2
    if direction in ("up","down"):
        assert y2-y1>160
        start,end=(y2-12,y1+12) if direction=="up" else (y1+(y2-y1)//5,y2-12)
        # Home now starts right below the status bar; begin lower so Android does not open its own shade.
        touch("swipe",x,start,x,end,350)
    else:
        assert x2-x1>160
        start,end=(x2-25,x1+25) if direction=="left" else (x1+25,x2-25)
        touch("swipe",start,y,end,y,350)
def wait_search_input(expected=None,cleared=False):
    deadline=time.monotonic()+10
    while time.monotonic()<deadline:
        # Observe the actual editor, not the separate description wrapper.
        nodes=tree()
        if focused_search_input(nodes,expected=expected,cleared=cleared):return
        time.sleep(.3)
    print("Search input diagnostic:",[(n.get("class"),n.get("content-desc"),n.get("text"),n.get("focused"),n.get("bounds")) for n in nodes if n.get("class")=="android.widget.EditText" or n.get("content-desc") in ("Universal Search query","Clear search")],flush=True)
    raise AssertionError("Universal Search input not ready or query incomplete")

def enter_fresh_search_query(query):
    # Do not inject input while the pull-down reveal is still acquiring focus.
    # Wait for the editable node, not its description wrapper or just the dialog.
    wait_search_input(cleared=True)
    touch("text",shlex.quote(query.replace(" ","%s")))
    wait_search_input(expected=query)

def home():
    return run("shell","cmd","package","resolve-activity","--brief","-a","android.intent.action.MAIN","-c","android.intent.category.HOME").strip().splitlines()[-1]
def settings_item(label,click=True,key="text"):
    size=re.findall(r"(\d+)x(\d+)",run("shell","wm","size"))[-1]
    w,h=map(int,size)
    direction=1
    previous=None
    for _ in range(45):
        nodes=tree()
        all_settings=next((n for n in nodes if n.get("text")=="All settings"),None)
        if all_settings is not None and label!="All settings":
            touch("tap",*center(all_settings))
            continue
        n=next((n for n in nodes if n.get(key)==label),None)
        if n is not None:
            if click: touch("tap",*center(n))
            return n
        step=next_tap(nodes,label) if key=="text" else None
        if step is not None:
            touch("tap",*center(step));time.sleep(.6);previous=None;direction=1
            continue
        signature=tuple((n.get("text"),n.get("bounds")) for n in nodes if n.get("text"))
        if signature==previous: direction=-direction
        previous=signature
        start,end=(.78,.42) if direction>0 else (.42,.78)
        touch("swipe",w//2,int(h*start),w//2,int(h*end),480)
    print("Settings labels:",[(n.get("text"),n.get("content-desc")) for n in tree() if n.get("text")][:50],flush=True)
    raise AssertionError("Settings item not found: "+label)

def system_home_choice():
    deadline=time.monotonic()+35
    while time.monotonic()<deadline:
        try:
            found=next((n for n in tree(True) if n.get("text")=="Launcher"
                        and ("permissioncontroller" in n.get("package","") or n.get("package")=="com.android.settings")),None)
            if found is not None: return found
        except (subprocess.SubprocessError,ET.ParseError): pass
        time.sleep(.5)
    raise AssertionError("Android Home app chooser did not show Launcher")

def dock_keys():
    data=run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml")
    return next((n.text or "" for n in ET.fromstring(data) if n.get("name")=="dock"),"").splitlines()

def prefs_now():
    # Android writes this file anew, so for a moment it is empty.
    for attempt in range(6):
        data=run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml")
        if data.rstrip().endswith("</map>"):break
        time.sleep(.3)
    root=ET.fromstring(data)
    return {n.get("name"):n.get("value") if n.get("value") is not None else n.text or "" for n in root}
def recommended_setup():
    """The short way through setup. The regression fixture needs fixed shortcuts, so only the ranking is changed."""
    tap("Review recommended settings");wait_for("Ready");wait_for("Set as default launcher")
    for title in ("Try the gestures","At a glance","Look","Your apps"):tap("Back");wait_for(title)
    tap("Manual")
    for title in ("Look","At a glance","Try the gestures","Ready"):tap("Continue");wait_for(title)
    tap("Finish setup without changing default")
    # The tips follow the first setup. They have their own test; here they are skipped like a person would.
    tap("Skip tips");wait_for("Home workspace","content-desc")
def words(first):
    deadline=time.monotonic()+30
    while time.monotonic()<deadline:
        for n in tree():
            if (n.get("text") or "").replace("\n"," ").startswith(first):return n
        time.sleep(.4)
    print("Visible instead:",[n.get("text") or n.get("content-desc") for n in tree(True) if n.get("text") or n.get("content-desc")][:30],"waiting:",prefs_now().get("tips_waiting"),flush=True)
    raise AssertionError("Missing tip "+first)

def saved_versions():
    """The copies on the phone, newest first: (why, values)."""
    found=[]
    for name in sorted((x for x in run("shell","run-as",PKG,"ls","files/versions").split() if x.endswith(".copy")),reverse=True):
        lines=[x for x in run("exec-out","run-as",PKG,"cat","files/versions/"+name).splitlines() if x and not x.startswith("#")]
        raw=dict(x.split("=",1) for x in lines);clean=lambda x:x.replace("\\n","\n").replace("\\:",":").replace("\\=","=").replace("\\ "," ")
        found.append((raw["why"],{k.split("\\:",1)[1]:clean(v) for k,v in raw.items() if "\\:" in k}))
    return found
def exercise_reset():
    """Reset to my setup brings back what setup made, keeps the rest, and can be undone; earlier versions bring back any saved state."""
    looks=("home","home_slots_0","home_page_1","home_slots_1","dock","wallpaper","columns","rows")
    state=lambda:{k:v for k,v in prefs_now().items() if k in looks and v!=""}
    def reach(check,message):
        deadline=time.monotonic()+25
        while time.monotonic()<deadline:
            if check():return
            time.sleep(.5)
        raise AssertionError(message+": "+str(state()))
    def press(label):
        nodes=[n for n in tree() if n.get("text")==label];assert nodes,"Missing "+label;x,y=center(max(nodes,key=lambda n:center(n)[1]));touch("tap",x,y)
    def page(title):
        run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity");wait_for("Home workspace","content-desc");swipe_workspace("up");drawer_settings();settings_item(title)
    run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity");wait_for("Home workspace","content-desc")
    reach(lambda:any(w=="SETUP" for w,_ in saved_versions()),"Setup was not remembered")
    start=next(v for w,v in saved_versions() if w=="SETUP");target={k:v for k,v in start.items() if k in looks and v!=""}
    # Change the wallpaper and take an app away.
    x,y=center(wait_for("Home workspace","content-desc"));touch("swipe",x,y,x,y,800);wait_for("Home Editor");tap("Wallpapers");tap("Balance","content-desc");tap("Use on Home");reach(lambda:prefs_now().get("wallpaper")=="Balance","Wallpaper was not changed")
    run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity");wait_for("Home workspace","content-desc")
    x,y=center(wait_for("AAA Launcher QA","content-desc"));touch("swipe",x,y,x,y,900);tap("Remove from page");reach(lambda:not any("launcher.qa/" in v for k,v in state().items() if k.startswith("home")),"The app was not removed")
    changed=state();assert changed!=target
    page("Reset to my setup");wait_for("Now");wait_for("Your setup");wait_for("Hidden apps stay hidden")
    # Leaving changes nothing.
    tap("Cancel");time.sleep(1);assert state()==changed,"Cancel changed Home"
    settings_item("Reset to my setup");wait_for("Your setup");press("Reset to my setup")
    undo=center(wait_for("Undo"));reach(lambda:state()==target,"The reset did not bring back the setup")
    touch("tap",*undo);reach(lambda:state()==changed,"Undo did not return exactly to before")
    # The same again through Earlier versions, after a restart.
    page("Reset to my setup");wait_for("Your setup");press("Reset to my setup");wait_for("Back to your setup");reach(lambda:state()==target,"The second reset failed");wait_for("AAA Launcher QA","content-desc")
    run("shell","am","force-stop",PKG);page("Earlier versions");wait_for("What changes");tap("Before a reset");wait_for("Wallpaper: Balance");tap("Use this version")
    wait_for("An earlier version is back");reach(lambda:state()==changed,"The earlier version did not come back")
    for why,values in saved_versions():
        private=[k for k in values if k in ("hidden","favorites","local_launch_history") or k.startswith(("search_","glance_weather","tips_"))];assert not private,"Private data in a saved copy: "+str(private)
    print("PASS Reset to my setup, Undo and Earlier versions",flush=True)
def shot(name):
    """Keeps a picture of synthetic data, only where a folder for it was named."""
    folder=os.environ.get("LAUNCHER_SHOTS")
    if folder:(Path(folder)/(name+".png")).write_bytes(subprocess.check_output(adb+["exec-out","screencap","-p"],timeout=35))
def exercise_start_guard():
    """Three crashes right after the start open Rescue Mode, a force stop does not, and every way back keeps or returns the layout."""
    def guard():
        for attempt in range(6):
            data=run("exec-out","run-as",PKG,"cat","shared_prefs/start_guard.xml")
            if data.rstrip().endswith("</map>"):break
            time.sleep(.3)
        return {n.get("name"):int(n.get("value")) for n in ET.fromstring(data)}
    def reach(check,message,timeout=30,show=guard):
        deadline=time.monotonic()+timeout
        while time.monotonic()<deadline:
            if check(show()):return
            time.sleep(.3)
        raise AssertionError(message+": "+str(show()))
    def home():run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
    def start():
        """A new process. Its start is open until Home has worked for a while."""
        before=guard()["open"];home()
        reach(lambda g:g["open"] not in (0,before),"The start was not written down",8);return guard()
    def crash(failures):
        pid=guard()["open"];assert pid;run("shell","am","crash",str(pid));deadline=time.monotonic()+15
        while time.monotonic()<deadline and str(pid) in subprocess.run(adb+["shell","pidof",PKG],text=True,capture_output=True,timeout=35).stdout.split():time.sleep(.2)
        # As the Home app, the launcher can be started again by Android itself.
        if guard()["open"]==pid:home()
        reach(lambda g:g["open"]!=pid and g["failures"]==failures,"Failed start "+str(failures)+" was not counted",8)
    def texts():return [n.get("text") for n in tree() if n.get("text")]
    def press(label):
        nodes=[n for n in tree() if n.get("text")==label];assert nodes,"Missing "+label;touch("tap",*center(max(nodes,key=lambda n:center(n)[1])))
    def colors(box,*wanted):
        """How many points of an area are close to each color."""
        raw=subprocess.check_output(adb+["exec-out","screencap"],timeout=35);w,h,_=struct.unpack_from("<III",raw);offset=len(raw)-w*h*4;found=[0]*len(wanted)
        for y in range(max(0,box[1]),min(h,box[3]),3):
            for x in range(max(0,box[0]),min(w,box[2]),3):
                i=offset+(y*w+x)*4
                for n,c in enumerate(wanted):
                    if all(abs(raw[i+k]-c[k])<=14 for k in range(3)):found[n]+=1
        return found
    def drawn():
        """The approved drawing: the lit lighthouse at night above, then title, eight apps, search and two ways on, all inside the screen."""
        nodes={n.get("text"):bounds(n) for n in tree() if n.get("text")};order=["Rescue Mode","Settings","Search all apps","Start my Home again","More ways back"]
        for label in order:assert label in nodes and nodes[label][0]>=0 and nodes[label][2]<=1080 and nodes[label][3]<=1920 and nodes[label][2]>nodes[label][0],"Not fully visible: "+label+" "+str(nodes.get(label))
        for above,below in zip(order,order[1:]):assert nodes[above][3]<=nodes[below][1],above+" overlaps "+below
        labels=[text for text,box in nodes.items() if nodes["Rescue Mode"][3]<box[1] and box[3]<nodes["Search all apps"][1] and not text.startswith("Your Home stopped")]
        assert len(labels)==8,"Not eight apps: "+str(labels)
        night,lamp,roof=colors((0,0,1080,nodes["Rescue Mode"][1]),(0x15,0x1b,0x47),(0xff,0xf3,0xcb),(0xb2,0x34,0x62));assert night>2000 and lamp>40 and roof>40,"The lighthouse is not drawn: "+str((night,lamp,roof))
        x1,y1,x2,y2=nodes["Start my Home again"];teal,=colors((60,y1-20,1020,y2+20),(0x00,0x69,0x7a));assert teal>3000,"The main button has another color: "+str(teal)
    def returned():
        wait_for("Your Home is back");shot("rescue-home-is-back");wait_for("Home workspace","content-desc")
    looks=lambda:{k:v for k,v in prefs_now().items() if k in ("home","home_slots_0","home_page_1","home_slots_1","dock","wallpaper","columns","rows") and v!=""}
    run("shell","settings","put","global","hide_error_dialogs","1")
    try:
        home();reach(lambda g:g["open"]==0 and g["failures"]==0,"Home that works was not noticed");layout=looks()
        run("shell","am","force-stop",PKG);start();run("shell","am","force-stop",PKG)
        assert start()["failures"]==0,"A force stop counted as a failed start"
        for failures in (1,2,3):crash(failures)
        # The simple home: the person's apps, search and the ways back. Nothing of the normal Home is there.
        wait_for("Rescue Mode");wait_for("Settings");time.sleep(1.5);shot("rescue-first");drawn()
        assert not any(n.get("content-desc")=="Home workspace" for n in tree()),"The normal Home was loaded in Rescue Mode"
        # Rescue Mode that works is no proof that Home works, and turning the screen does not leave it.
        time.sleep(11);assert guard()["failures"]==3,"Rescue Mode cleared the count"
        run("shell","settings","put","system","accelerometer_rotation","0");run("shell","settings","put","system","user_rotation","1")
        try:time.sleep(3);wait_for("Start my Home again");shot("rescue-wide")
        finally:run("shell","settings","put","system","user_rotation","0")
        time.sleep(2);wait_for("Rescue Mode")
        tap("Search all apps");time.sleep(1);touch("text","AAA%sLauncher");wait_for("AAA Launcher QA");shot("rescue-search");tap("AAA Launcher QA");deadline=time.monotonic()+15
        while time.monotonic()<deadline and PKG+".qa" not in run("shell","dumpsys","activity","activities").split("topResumedActivity",1)[-1].split("\n",1)[0]:time.sleep(.4)
        assert PKG+".qa" in run("shell","dumpsys","activity","activities").split("topResumedActivity",1)[-1].split("\n",1)[0],"The app did not open from Rescue Mode"
        home();wait_for("Rescue Mode");assert guard()["failures"]==3 and looks()==layout
        tap("More ways back");wait_for("Keeps your layout");time.sleep(1);shot("rescue-more");seen=texts()
        for way in ("Start my Home again","Use an earlier version","Reset to my setup","Choose another Home app"):assert way in seen,"Missing way back: "+way
        for n in tree():
            if n.get("text"):assert bounds(n)[2]<=1080 and bounds(n)[3]<=1920,"Cut off: "+n.get("text")
        # A try that fails leads straight back, without three more crashes.
        tap("Start my Home again");returned();crash(3);wait_for("Rescue Mode");assert looks()==layout,"The crashes changed the layout"
        # Widgets can stay off, in their places, until a tap.
        tap("More ways back");tap("Start without widgets");returned();assert prefs_now().get("widgets_off_since_rescue")=="true" and looks()==layout
        wait_for("Widget is off. Tap to turn widgets on.");time.sleep(1.5);shot("rescue-widgets-off");tap("Widget is off. Tap to turn widgets on.")
        reach(lambda p:"widgets_off_since_rescue" not in p,"Widgets did not come back",show=prefs_now)
        reach(lambda g:g["open"]==0 and g["failures"]==0,"Home that works again did not clear the count")
        # Reset from Rescue Mode, and back again with Undo.
        run("shell","am","force-stop",PKG);start()
        for failures in (1,2,3):crash(failures)
        wait_for("Rescue Mode");tap("More ways back");tap("Reset to my setup");wait_for("Your setup");time.sleep(1);shot("rescue-reset");press("Reset to my setup");returned()
        reach(lambda l:l!=layout,"The reset changed nothing",show=looks);tap("Undo");reach(lambda l:l==layout,"Undo did not return the layout",show=looks)
        reach(lambda g:g["open"]==0 and g["failures"]==0,"The count stayed after the reset")
    finally:run("shell","settings","delete","global","hide_error_dialogs")
    home();wait_for("Home workspace","content-desc");assert looks()==layout,"Rescue Mode changed the layout"
    print("PASS Rescue Mode after three failed starts: apps, search, every way back, and the layout is kept",flush=True)
def exercise_look():
    """One shape for all icons only when it is chosen, and animations that can be off and never hide Home."""
    def pink(corner=False):
        """Is the test app's square icon there, and does it reach into its corner?"""
        left,top,right,bottom=bounds(wait_for("AAA Launcher QA","content-desc"));raw=subprocess.check_output(adb+["exec-out","screencap"],timeout=35);w,h,_=struct.unpack_from("<III",raw);offset=len(raw)-w*h*4
        hit={(x,y) for y in range(max(0,top),min(h,bottom)) for x in range(max(0,left),min(w,right)) if (lambda p:p[0]>=200 and p[1]<=75 and 95<=p[2]<=200)(raw[offset+(y*w+x)*4:offset+(y*w+x)*4+3])}
        if len(hit)<400:return False
        x0=min(x for x,_ in hit);y0=min(y for _,y in hit);return not corner or (x0+3,y0+3) in hit
    def until(check,message):
        deadline=time.monotonic()+20
        while time.monotonic()<deadline:
            if check():return
            time.sleep(.6)
        raise AssertionError(message)
    def home():run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity");wait_for("Home workspace","content-desc")
    def look(item):home();swipe_workspace("up");drawer_settings();settings_item(item)
    home()
    if not any(n.get("content-desc")=="AAA Launcher QA" for n in tree()):
        # The test app stands on the page that Home opens.
        page=re.search(r"Page (\d+) of",next(n.get("content-desc") for n in tree() if n.get("content-desc","").startswith("Page ")))[1]
        swipe_workspace("up");x,y=center(wait_for("AAA Launcher QA","content-desc"));touch("swipe",x,y,x,y,900);wait_for("Close app shortcuts","content-desc");tap("Move app")
        # Ten times slower, an app added from the app drawer is still landing seconds later, and then it is at rest.
        run("shell","settings","put","global","animator_duration_scale","10")
        try:
            tap("Home page "+page);began=time.monotonic();wait_for("Home workspace","content-desc");spot=bounds(wait_for("AAA Launcher QA","content-desc"))
            def look_at_it():
                raw=subprocess.check_output(adb+["exec-out","screencap"],timeout=35);w,h,_=struct.unpack_from("<III",raw);offset=len(raw)-w*h*4
                return [raw[offset+(y*w+spot[0])*4:offset+(y*w+spot[2])*4] for y in range(max(0,spot[1]),min(h,spot[3]))]
            time.sleep(max(0,6-(time.monotonic()-began)));moving=look_at_it();late=time.monotonic()-began
            time.sleep(max(0,30-(time.monotonic()-began)));rest=look_at_it();time.sleep(2);assert rest==look_at_it(),"The icon never came to rest"
            assert late>18 or moving!=rest,"An app added from the app drawer did not land"
            print("PASS an app from the app drawer lands on Home",flush=True)
        finally:run("shell","settings","put","global","animator_duration_scale","1")
    assert prefs_now().get("icon_shape","original")=="original","Icon masking is not off";until(lambda:pink(True),"The square icon was cut without being asked")
    look("Icon masking");tap("Shape: Circle","content-desc");until(lambda:prefs_now().get("icon_shape")=="circle","The shape was not saved");tap("Done")
    home();until(lambda:pink() and not pink(True),"The icon did not take the shape")
    look("Icon masking");tap("One shape for all icons","content-desc");until(lambda:prefs_now().get("icon_shape")=="original","Icon masking did not turn off");tap("Done")
    home();until(lambda:pink(True),"The icon did not get its own shape back")
    # After the screen was dark Home lights up and is complete again, with and without animations.
    for on in ("true","false"):
        if on=="false":
            for item,key in (("Icon animations","icon_motion"),("Widget animations","widget_motion")):look(item);until(lambda:prefs_now().get(key)=="false",item+" did not turn off")
            home()
        run("shell","input","keyevent","SLEEP");time.sleep(2);run("shell","input","keyevent","WAKEUP");run("shell","wm","dismiss-keyguard");until(pink,"Home stayed dark");tap("AAA Launcher QA","content-desc")
        wait_for("Disposable launcher test application",all_packages=True);home();until(pink,"The icon did not come back")
    for item,key in (("Icon animations","icon_motion"),("Widget animations","widget_motion")):look(item);until(lambda:prefs_now().get(key)=="true",item+" did not turn on")
    home();print("PASS icon masking and animation switches",flush=True)
def exercise_tips():
    """After the first setup each tip waits for the real gesture, opens the real screen, comes once, and can be seen again."""
    waiting=lambda:[x for x in prefs_now().get("tips_waiting","").split(",") if x]
    run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
    words("Swipe up for");assert waiting()==["apps","search","icon","edit"],"Unexpected series "+str(waiting())
    assert not any(n.get("content-desc")=="Home workspace" for n in tree()),"Home below a tip is still announced"
    l,t,r,b=bounds(next(n for n in tree() if n.get("package")==PKG));w,h=r-l,b-t
    # A tap or the wrong direction opens nothing.
    touch("tap",w//2,h*7//10);touch("swipe",w//2,h*3//10,w//2,h*6//10,250);time.sleep(1);words("Swipe up for")
    touch("swipe",w//2,h*3//4,w//2,h*4//10,250);time.sleep(2)
    assert waiting()==["search","icon","edit"],"The first tip did not end with the gesture"
    run("shell","input","keyevent","BACK");words("Swipe down")
    touch("swipe",w//2,h*3//10,w//2,h*6//10,250);wait_for("Universal Search query","content-desc");assert waiting()==["icon","edit"]
    run("shell","am","start","-W","--user","0","-a","android.intent.action.MAIN","-c","android.intent.category.HOME","-n",PKG+"/.HomeActivity")
    words("Hold an icon")
    # Holding next to the icon does nothing; holding the icon opens its own menu.
    touch("swipe",w//2,h*3//20,w//2,h*3//20,900);time.sleep(1);assert waiting()==["icon","edit"]
    for y in range(h*55//100,h*80//100,h//50):
        for x in (w//2,w*3//10,w*7//10):
            if waiting()!=["icon","edit"]:break
            touch("swipe",x,y,x,y,800)
        if waiting()!=["icon","edit"]:break
    wait_for("Close app shortcuts","content-desc");assert waiting()==["edit"];tap("Close app shortcuts","content-desc")
    words("Hold a free spot");touch("swipe",w//2,h*55//100,w//2,h*55//100,900);wait_for("Home Editor");assert waiting()==[]
    run("shell","input","keyevent","BACK");wait_for("Home workspace","content-desc");time.sleep(2)
    assert not any("Skip tips"==n.get("text") for n in tree()),"A tip came back"
    run("shell","am","force-stop",PKG);run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity");wait_for("Home workspace","content-desc",timeout=45);time.sleep(2)
    assert not any("Skip tips"==n.get("text") for n in tree()),"The tips started again after a restart"
    x,y=center(wait_for("Home workspace","content-desc"));touch("swipe",x,y,x,y,900);wait_for("Home Editor");tap("Settings");settings_item("Tips");wait_for("Show tips when they help")
    tap("All your apps");words("Swipe up for");tap("Got it");wait_for("Home workspace","content-desc")
    print("PASS tips: four in a row on the real screens, once, skippable by gesture and shown again from Settings",flush=True)
def exercise_setup(expected_pins=None):
    pins_before_setup=expected_pins
    weather_before={k:v for k,v in prefs_now().items() if k.startswith("glance_weather_")}
    def step(title):
        wait_for(title)
        tap("Continue")
    tap("Get started")
    step("Your homes")
    wait_for("Pick a wallpaper")
    tap("Wallpaper Shoreline","content-desc");wait_for("Shoreline")
    assert prefs_now().get("wallpaper")!="Shoreline","Setup applied a wallpaper before it was finished"
    tap("Continue")
    wait_for("Your apps");tap("Manual");tap("Continue")
    wait_for("Look")
    assert not any("layout mode" in ((n.get("text") or "")+(n.get("content-desc") or "")).lower() for n in tree()),"Setup still offers retired Home layouts"
    for capacity in (4,5,6):
        settings_item("Dock apps per page: "+str(capacity),key="content-desc")
    tap("Continue")
    step("At a glance")
    step("Try the gestures")
    wait_for("Ready");settings_item("Shoreline",click=False)
    tap("Set as default launcher")
    choice=system_home_choice()
    root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
    assert next(n.get("value") for n in root if n.get("name")=="dock_slots")=="6"
    if pins_before_setup is not None:assert dock_keys()==pins_before_setup,"Onboarding changed existing dock pins"
    deadline=time.monotonic()+10
    while prefs_now().get("wallpaper")!="Shoreline" and time.monotonic()<deadline:time.sleep(.3)
    assert prefs_now().get("wallpaper")=="Shoreline","Chosen wallpaper was not applied"
    assert prefs_now().get("home_mode")=="manual" and {k:v for k,v in prefs_now().items() if k.startswith("glance_weather_")}==weather_before,"Setup saved something that was not chosen"
    print("PASS setup steps, dock selector, wallpaper applied only at the end and preserved pins",flush=True)
    try:
        touch("tap",*center(choice))
        deadline=time.monotonic()+20
        while time.monotonic()<deadline and not home().startswith(PKG+"/"):
            time.sleep(.5)
        assert home().startswith(PKG+"/"),"System did not select GoreeCloud Launcher"
        print("PASS onboarding chooser selects GoreeCloud Launcher",flush=True)
    finally:
        if home()!=original:
            run("shell","cmd","package","set-home-activity","--user","0",original)
        assert home()==original,"Disposable emulator original home not restored"

def exercise_profiles(required=False):
    api=int(run("shell","getprop","ro.build.version.sdk").strip())
    legacy=api<35
    profile_tab="Other profiles" if legacy else "Work"
    profile_app="AAA Launcher QA, Other profile profile" if legacy else "AAA Launcher QA, Work profile"
    unavailable_label="Profile app unavailable" if legacy else "Work app unavailable"
    if "android.software.managed_users" in run("shell","pm","list","features"):
        created=run("shell","pm","create-user","--profileOf","0","--managed","Launcher QA Work")
        match=re.search(r"(?:user id|user)\s+(\d+)",created)
        assert match, "Could not create disposable managed profile"
        profile=int(match.group(1))
        assert profile>0
        work_pin=None
        def saved_page_two():
            # Read only the disposable debug fixture preferences; never real handset data.
            root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
            return next((n.text or "" for n in root if n.get("name")=="home_page_1"),"").splitlines()
        def assert_work_launch():
            deadline=time.monotonic()+20
            while time.monotonic()<deadline:
                active=run("shell","dumpsys","activity","activities")
                if re.search(r"(?:topResumedActivity|mResumedActivity).*u"+str(profile)+r"\s+com\.goreecloud\.launcher\.qa/",active):return
                time.sleep(.5)
            raise AssertionError("Pinned shortcut did not launch the managed-profile fixture")
        try:
            run("shell","am","start-user","-w",str(profile))
            run("shell","cmd","package","install-existing","--user",str(profile),"com.goreecloud.launcher.qa")
            run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
            # The new profile is noticed once. Declining keeps one Personal layout with optional Work pins.
            wait_for("Set up your Work home?",timeout=45);tap("Not now")
            wait_for("Page 1 of 2","content-desc")
            swipe_workspace("up")
            wait_drawer()
            drawer_filter(profile_tab,also=("All profiles","Personal"))
            wait_for(profile_app,"content-desc",timeout=35)
            assert not any(n.get("content-desc")=="AAA Launcher QA" for n in tree()),"Personal app leaked into work tab"
            tap(profile_app,"content-desc")
            deadline=time.monotonic()+20
            while time.monotonic()<deadline:
                active=run("shell","dumpsys","activity","activities")
                if re.search(r"(?:topResumedActivity|mResumedActivity).*u"+str(profile)+r"\s+com\.goreecloud\.launcher\.qa/",active):break
                time.sleep(.5)
            else:raise AssertionError("Work drawer opened the wrong profile")
            print("PASS dedicated Work drawer launches correct managed-profile app",flush=True)
            run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
            touch("keyevent","KEYCODE_BACK") if in_drawer(tree()) else None
            wait_for("Page 1 of 2","content-desc")
            swipe_workspace("down")
            enter_fresh_search_query("AAA")
            wait_for("AAA Launcher QA, Personal profile","content-desc")
            work=wait_for(profile_app,"content-desc",timeout=35)
            touch("tap",*center(work))
            deadline=time.monotonic()+20
            while time.monotonic()<deadline:
                active=run("shell","dumpsys","activity","activities")
                if re.search(r"(?:topResumedActivity|mResumedActivity).*u"+str(profile)+r"\s+com\.goreecloud\.launcher\.qa/",active):break
                time.sleep(.5)
            else:raise AssertionError("Work result did not open fixture in the managed profile")
            print("PASS distinct Personal and Work results; selected work app launched in correct profile",flush=True)
            if required:
                # Work has two launches; personal will have one newer launch.
                # Compare rendered cells, not only the stored preference or presence.
                def leave_drawer():
                    # Compose dialog dismissal and drawer animations are asynchronous.
                    # Never send Back while the sort dialog still owns the window.
                    deadline=time.monotonic()+25
                    while time.monotonic()<deadline:
                        nodes=tree()
                        if any(n.get("content-desc")=="Page 1 of 2" for n in nodes):
                            return
                        if in_drawer(nodes) and not any(n.get("text")=="Most recent" for n in nodes):
                            touch("keyevent","KEYCODE_BACK")
                            # Wait for the actual workspace instead of rapidly injecting Back.
                            for _ in range(4):
                                time.sleep(.5)
                                if any(n.get("content-desc")=="Page 1 of 2" for n in tree()):return
                        time.sleep(.4)
                    wait_for("Page 1 of 2","content-desc",timeout=5)
                def reopen_home():
                    run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
                    leave_drawer()
                def assert_rank(first,second):
                    deadline=time.monotonic()+25
                    while time.monotonic()<deadline:
                        found={n.get("content-desc"):center(n) for n in tree() if n.get("content-desc") in (first,second)}
                        if len(found)==2:
                            x,y=found[first];xx,yy=found[second]
                            if y<yy-12 or (abs(y-yy)<=12 and x<xx):return
                        time.sleep(.4)
                    raise AssertionError("Expected mixed profile rank "+first+" before "+second)
                def select_home_rank(label):
                    swipe_workspace("up");wait_drawer();drawer_settings()
                    # Use the actual settings search to avoid relying on scroll position
                    # in the expanded settings list. Require the dialog before choosing.
                    tap("Search settings")
                    # Use a strict prefix, not the exact result title: UIAutomator
                    # otherwise matches the editable query text before the actual row.
                    touch("text","Home%sapp%sselectio")
                    wait_for("1 matching setting")
                    tap("Home app selection")
                    wait_for("Choose home apps")
                    tap(label);tap("Save")
                    wait_for("Launcher Settings")
                    # Read back the selection before returning to the actual ranked Home.
                    expected={"Most used":"frequent","Recently used":"recent","Manual shortcuts":"manual"}[label]
                    root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
                    assert next((n.text for n in root if n.get("name")=="home_mode"),None)==expected,"Home rank selection not persisted"
                    leave_settings();wait_drawer();leave_drawer()
                reopen_home()
                swipe_workspace("up");wait_drawer();drawer_filter("All profiles")
                wait_for(profile_app,"content-desc",timeout=35);tap("AAA Launcher QA","content-desc")
                wait_for("Disposable launcher test application",all_packages=True)
                root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
                history=next((n.text or "" for n in root if n.get("name")=="local_launch_history"),"")
                records=[row.split("\t") for row in history.splitlines()]
                work=[row for row in records if len(row)==3 and row[0].startswith("profile:") and ":com.goreecloud.launcher.qa/" in row[0]]
                personal=[row for row in records if len(row)==3 and row[0].startswith("com.goreecloud.launcher.qa/")]
                assert len(work)==len(personal)==1 and int(work[0][1])==2 and int(personal[0][1])==1 and int(personal[0][2])>int(work[0][2]),"Profile identities or counts were not independent"
                reopen_home();swipe_workspace("up");wait_drawer();drawer_filter("All profiles")
                tap("Sort","content-desc");tap("Most used");assert_rank(profile_app,"AAA Launcher QA")
                tap("Sort","content-desc");tap("Most recent");assert_rank("AAA Launcher QA",profile_app)
                tap("Sort","content-desc");tap("A–Z")
                leave_drawer()
                def saved_manual_home():
                    root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
                    return next((n.text or "" for n in root if n.get("name")=="home"),"")
                def rank_positions(nodes):
                    names=(profile_app,"AAA Launcher QA")
                    return {n.get("content-desc"):center(n) for n in nodes if n.get("content-desc") in names}
                def verify_stable_rank(first,second):
                    # Capture settled workspace geometry and then assert each sampled warm return.
                    # Start the fixture directly, so this exercise does not change usage records.
                    assert_rank(first,second)
                    expected=rank_positions(tree())
                    assert len(expected)==2,"Missing ranked apps in baseline"
                    manual=saved_manual_home()
                    for _ in range(3):
                        run("shell","am","start","-W","--user","0","-n","com.goreecloud.launcher.qa/.FixtureActivity")
                        wait_for("Disposable launcher test application",all_packages=True)
                        run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
                        for _sample in range(2):
                            assert rank_positions(tree())==expected,"Ranked Home shifted or lost an app on ordinary resume"
                    # Cold start can load asynchronously; measure first observed correct rank,
                    # not frame-level startup latency. Never require stale shortcuts as fallback.
                    run("shell","am","force-stop",PKG)
                    started=time.monotonic()
                    run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
                    assert_rank(first,second)
                    observed_ms=round((time.monotonic()-started)*1000)
                    assert rank_positions(tree())==expected,"Cold start produced different ranked geometry"
                    assert saved_manual_home()==manual,"Automatic Home changed saved manual shortcuts"
                    print("PASS stable sampled warm returns and cold rank restoration; first correct observation ms="+str(observed_ms),flush=True)
                select_home_rank("Most used");verify_stable_rank(profile_app,"AAA Launcher QA")
                select_home_rank("Recently used");verify_stable_rank("AAA Launcher QA",profile_app)
                select_home_rank("Manual shortcuts")
                print("PASS combined personal/work drawer and Home frequency/recency with distinct local identities",flush=True)
                run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
                wait_for("Page 1 of 2","content-desc")
                before=saved_page_two()
                swipe_workspace("up")
                wait_drawer()
                drawer_filter(profile_tab)
                work=wait_for(profile_app,"content-desc",timeout=35)
                x,y=center(work)
                touch("swipe",x,y,x,y,900)
                tap("Pin to Home 2")
                wait_for("Page 2 of 2","content-desc")
                work=wait_for(profile_app,"content-desc",timeout=35)
                deadline=time.monotonic()+10
                while time.monotonic()<deadline:
                    pins=saved_page_two()
                    added=[k for k in pins if k not in before]
                    if len(added)==1 and re.fullmatch(r"profile:\d+:com\.goreecloud\.launcher\.qa/[^\s]+",added[0]):break
                    time.sleep(.25)
                else:raise AssertionError("Work pin missing or not serial-qualified")
                work_pin=added[0]
                assert len(pins)==len(before)+1 and set(before)<=set(pins),"Existing home pins changed"
                touch("tap",*center(work))
                assert_work_launch()
                run("shell","am","force-stop",PKG)
                run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
                wait_for("Page 1 of 2","content-desc")
                swipe_workspace("left")
                wait_for("Page 2 of 2","content-desc")
                tap(profile_app,"content-desc")
                assert_work_launch()
                assert saved_page_two()==pins,"Work pin changed after restart"
                print("PASS explicit Work home pin preserves personal layout, correct-profile launch and restart persistence",flush=True)
                # Stop only the disposable managed user, not Android quiet mode.
                # This exercises an unavailable/locked profile and subsequent reactivation.
                run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
                run("shell","am","stop-user","-w","-f",str(profile))
                run("shell","am","force-stop",PKG)
                run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
                wait_for("Page 1 of 2","content-desc")
                swipe_workspace("left")
                wait_for("Page 2 of 2","content-desc")
                wait_for(unavailable_label)
                assert not any(n.get("content-desc")==profile_app for n in tree()),"Stopped profile identity exposed"
                assert saved_page_two()==pins,"Stopped profile lost its pin"
                run("shell","am","start-user","-w",str(profile))
                run("shell","am","force-stop",PKG)
                run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
                wait_for("Page 1 of 2","content-desc")
                swipe_workspace("left")
                wait_for("Page 2 of 2","content-desc")
                tap(profile_app,"content-desc")
                assert_work_launch()
                assert saved_page_two()==pins,"Reactivated profile pin changed"
                print("PASS stopped synthetic profile conceals app identity and reactivation restores correct-profile launch",flush=True)
        finally:
            run("shell","pm","remove-user",str(profile))
        run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
        wait_for("Page 1 of 2","content-desc")
        swipe_workspace("up")
        wait_drawer()
        # Work remains discoverable even when the older Other profiles choice disappears.
        drawer_filter("Work")
        deadline=time.monotonic()+25
        clear_samples=0
        while time.monotonic()<deadline:
            user_present=re.search(r"UserInfo\{"+str(profile)+r":",run("shell","pm","list","users"))
            nodes=tree()
            work_visible=any(n.get("content-desc")==profile_app for n in nodes)
            if legacy:work_visible=work_visible or any(n.get("text")=="Other profiles" for n in nodes)
            absent_guidance=any(n.get("text","").startswith("No Android-visible work profile.") for n in nodes)
            clear_samples=clear_samples+1 if not user_present and absent_guidance and not work_visible else 0
            if clear_samples>=3:break
            time.sleep(.5)
        else:raise AssertionError("Removed profile remains visible")
        touch("keyevent","KEYCODE_BACK")
        wait_for("Page 1 of 2","content-desc")
        print("PASS removed synthetic profile apps absent; Work tab explains unavailable profile",flush=True)
        if work_pin is not None:
            swipe_workspace("left")
            wait_for("Page 2 of 2","content-desc")
            unavailable=wait_for(unavailable_label)
            assert not any(n.get("content-desc")==profile_app for n in tree()),"Removed profile label/icon still exposed on home"
            assert work_pin in saved_page_two(),"Unavailable shortcut cannot be explicitly removed"
            touch("tap",*center(unavailable))
            tap("Remove from Home 2")
            deadline=time.monotonic()+10
            while time.monotonic()<deadline:
                if saved_page_two()==before and not any(n.get("text")==unavailable_label for n in tree()):break
                time.sleep(.25)
            else:raise AssertionError("Removing unavailable work pin did not preserve original personal layout")
            swipe_workspace("right")
            wait_for("Page 1 of 2","content-desc")
            print("PASS removed profile exposes no app identity; unavailable home pin removable without changing personal shortcuts",flush=True)
    else:
        assert not required,"Managed-profile capability required for focused acceptance"
        print("SKIP managed-profile integration: emulator lacks managed_users feature",flush=True)

def show_work_home():
    """A new Work home as it looks right after setup, for the pictures."""
    if args.visual_evidence is None:return
    created=run("shell","pm","create-user","--profileOf","0","--managed","Launcher QA Work Picture")
    profile=int(re.search(r"(?:user id|user)\s+(\d+)",created).group(1));assert profile>0
    try:
        run("shell","am","start-user","-w",str(profile));run("shell","cmd","package","install-existing","--user",str(profile),"com.goreecloud.launcher.qa")
        run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity");wait_for("Home workspace","content-desc")
        swipe_workspace("up");drawer_settings();settings_item("Work profile");wait_for("Set up your Work home?");tap("Set up Work home")
        wait_for("Page 2 of 2","content-desc",timeout=40);wait_for("Workday","content-desc");wait_for("Work is on");time.sleep(2)
        capture_visual("work-home")
    finally:
        run("shell","pm","remove-user",str(profile))
def exercise_work_home():
    """Two homes on a disposable managed profile: setup, separation, pause and removal."""
    legacy=int(run("shell","getprop","ro.build.version.sdk").strip())<35
    fixture="AAA Launcher QA";component="com.goreecloud.launcher.qa/"
    def saved():
        root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
        return {n.get("name"):n.text or n.get("value") or "" for n in root}
    def wait_saved(check,message):
        deadline=time.monotonic()+20
        while time.monotonic()<deadline:
            if check(saved()):return
            time.sleep(.4)
        raise AssertionError(message+" "+str({k:v for k,v in saved().items() if k.startswith(("work_","home","dock"))}))
    def start():run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
    def hold(label):
        x,y=center(wait_for(label,"content-desc",timeout=35));touch("swipe",x,y,x,y,900);wait_for("Close app shortcuts","content-desc")
    def resumed_user():
        deadline=time.monotonic()+20
        while time.monotonic()<deadline:
            found=re.search(r"(?:topResumedActivity|mResumedActivity).*u(\d+)\s+com\.goreecloud\.launcher\.qa/",run("shell","dumpsys","activity","activities"))
            if found:return int(found.group(1))
            time.sleep(.5)
        raise AssertionError("Fixture did not open")
    start();wait_for("Page 1 of 2","content-desc")
    personal=saved()
    created=run("shell","pm","create-user","--profileOf","0","--managed","Launcher QA Work Home")
    profile=int(re.search(r"(?:user id|user)\s+(\d+)",created).group(1));assert profile>0
    try:
        run("shell","am","start-user","-w",str(profile))
        run("shell","cmd","package","install-existing","--user",str(profile),"com.goreecloud.launcher.qa")
        start();wait_for("Page 1 of 2","content-desc")
        # A Work pin that already exists on a Personal page must move, and nothing else may change.
        swipe_workspace("up");wait_drawer();drawer_filter("Other profiles" if legacy else "Work")
        x,y=center(wait_for(fixture+(", Other profile profile" if legacy else ", Work profile"),"content-desc",timeout=35))
        touch("swipe",x,y,x,y,900);tap("Pin to Home 2");wait_for("Page 2 of 2","content-desc")
        wait_saved(lambda p:"profile:" in p.get("home_page_1",""),"Work pin was not saved")
        x,y=center(wait_for("Home workspace","content-desc"));touch("swipe",x,y,x,y,800);wait_for("Home Editor")
        assert not any(n.get("text")=="Profiles" for n in tree()),"Retired Profiles button remains in Home Editor"
        tap("Settings");wait_for("Launcher Settings");settings_item("Work profile");wait_for("Set up your Work home?");tap("Set up Work home")
        wait_for("Page 2 of 2","content-desc",timeout=40);wait_for(fixture,"content-desc",timeout=35)
        wait_saved(lambda p:p.get("work_profile_serial") and "profile:" in p.get("work_space_home",""),"Work home was not created")
        state=saved()
        for key in ("home","home_page_1","page_count","dock","home_mode"):
            assert state.get(key,"")==personal.get(key,""),"Work setup changed Personal "+key
        assert not any(", Work profile" in (n.get("content-desc") or "") or ", Other profile" in (n.get("content-desc") or "") for n in tree()),"Work badge on the Work home"
        capture=[n.get("content-desc") for n in tree()];assert "Default folder GoreeCloud" in capture,"Work home has no GoreeCloud folder"
        tap(fixture,"content-desc");assert resumed_user()==profile,"Work home opened the wrong profile"
        print("PASS Work home setup moves only Work pins and opens Work apps without badges",flush=True)
        # Each home has its own wallpaper; choosing one leaves the other and Android alone.
        # Back on Personal, one tip shows where Work is. It goes away for good.
        start();words("Swipe sideways");tap("Got it");wait_saved(lambda p:"work" not in p.get("tips_waiting",""),"The Work tip was not remembered as seen")
        wait_for("Page 1 of 2","content-desc");swipe_workspace("left");wait_for("Page 2 of 2","content-desc")
        x,y=center(wait_for("Home workspace","content-desc"));touch("swipe",x,y,x,y,800);wait_for("Home Editor");tap("Wallpapers")
        wait_for("Clay Steps · in use");assert not any(n.get("text")=="Shoreline" for n in tree()),"Work offers a Personal design"
        tap("Personal");wait_for("Golden Hour · in use");tap("Shoreline");tap("Use for Personal");wait_for("Shoreline · in use")
        wait_saved(lambda p:p.get("wallpaper")=="Shoreline" and "work_space_wallpaper" not in p,"Personal wallpaper was not saved on its own")
        print("PASS separate Personal and Work wallpapers",flush=True)
        # Settings say what they change. A Work choice leaves Personal alone, whichever home is on screen.
        tap("Back","content-desc");wait_for("Home Editor");tap("Settings");wait_for("Your homes");wait_for("Launcher-wide")
        tap("Personal home");wait_for("GoreeCloud Glance");wait_for("These change only your Personal home.")
        assert not any(n.get("text") in ("Workday","Waiting","Work switch") for n in tree()),"Personal settings offer Work widgets"
        tap("Back to all settings","content-desc");tap("Work home");wait_for("These change only your Work home. Your organization's rules always come first.");tap("Home app selection");tap("Recently used");tap("Save")
        wait_saved(lambda p:p.get("work_space_home_mode")=="recent" and p.get("home_mode")==personal.get("home_mode") and state.get("work_space_home_mode")=="manual","Work ranking was not saved on its own")
        tap("Home app selection");tap("Manual shortcuts");tap("Save");wait_saved(lambda p:p.get("work_space_home_mode")=="manual","Work ranking was not restored")
        tap("Back to all settings","content-desc");tap("Search settings");touch("text","ranking");touch("keyevent","KEYCODE_BACK");wait_for("3 matching settings")
        assert all(any(n.get("text")==t for n in tree()) for t in ("Personal home","Work home","Clear launch history")),"Settings search does not tell the homes apart"
        print("PASS settings scoped to launcher, Personal and Work",flush=True)
        # The three Work widgets are on the Work home from the start; their one style is Work data.
        widgets=("Workday","Waiting","Work switch")
        start();wait_for("Page 1 of 2","content-desc");assert not any(n.get("content-desc") in widgets for n in tree()),"A Work widget is on Personal"
        swipe_workspace("left");wait_for("Page 2 of 2","content-desc")
        day,waiting,switch=[bounds(wait_for(name,"content-desc")) for name in widgets]
        assert day[3]<=waiting[1]+4 and abs(waiting[1]-switch[1])<=4 and waiting[2]<=switch[0]+4,"The Work widgets do not stand together"
        wait_for("Turn on counts");wait_for("Work is on")
        if int(run("shell","getprop","ro.build.version.sdk"))>=29:wait_for("Show my meetings")
        touch("swipe",day[0]+40,day[1]+40,day[0]+40,day[1]+40,800);wait_for("Style");tap("Style")
        wait_for("Work widget style");tap("Tinted");tap("Done")
        wait_saved(lambda p:p.get("work_space_home_work_brief_surface")=="tinted" and "home_work_brief_surface" not in p,"Work widget style was not saved as Work data")
        wait_for("Page 2 of 2","content-desc")
        print("PASS three Work widgets on Work only, with one style of their own",flush=True)
        # An empty dock offers Work apps from the home itself and returns there, not to settings.
        tap("Add apps to your dock");wait_for("Add dock apps");wait_for(fixture);tap("Cancel")
        wait_for("Page 2 of 2","content-desc");wait_for("Add apps to your dock")
        assert not any(n.get("text")=="Launcher Settings" for n in tree()),"Closing the dock editor opened settings"
        print("PASS empty Work dock offers Work apps on the home",flush=True)
        start();wait_for("Page 1 of 2","content-desc")
        for page in (2,1,2):swipe_workspace("left");wait_for(f"Page {page} of 2","content-desc")
        # The Work drawer has Work apps only; an app stays in its home.
        swipe_workspace("up");wait_for("Sort","content-desc")
        tap("Filter","content-desc");wait_for("Launcher Settings")
        assert not any(n.get("text") in ("All profiles","Favorites") for n in tree()),"The Work drawer offers Personal filters"
        tap("Filter","content-desc");wait_drawer()
        hold(fixture)
        labels={n.get("text") for n in tree()};assert not labels&{"Lock","Unlock","Add to favorites","Personalize app"},"Shared actions offered for a Work app"
        tap("Move app");wait_for("Work home")
        assert not any(n.get("text") in ("Personal home","Home page 1","Home page 2") for n in tree()),"Work app can be moved to Personal"
        tap("Dock");wait_saved(lambda p:"profile:" in p.get("work_space_dock",""),"Work dock was not saved")
        assert saved().get("dock","")==personal.get("dock",""),"Work dock changed the Personal dock"
        wait_for("Page 2 of 2","content-desc");assert not any(n.get("text")=="Add apps to your dock" for n in tree()),"A dock with an app still looks empty"
        swipe_workspace("right");wait_for("Page 1 of 2","content-desc")
        swipe_workspace("up");wait_for("Sort","content-desc")
        tap(fixture,"content-desc");assert resumed_user()==0,"Personal drawer opened a Work app"
        # Universal Search is the one place where both profiles meet.
        start();wait_for("Page 1 of 2","content-desc");swipe_workspace("left");wait_for("Page 2 of 2","content-desc")
        swipe_workspace("down");enter_fresh_search_query("AAA")
        wait_for(fixture+", Personal profile","content-desc");wait_for(fixture+", Work profile","content-desc",timeout=35)
        tap("Close Universal Search","content-desc");wait_for("Page 2 of 2","content-desc")
        print("PASS separate docks and drawers, no cross-profile move, looping homes and shared search",flush=True)
        before=saved()
        run("shell","am","stop-user","-w","-f",str(profile));run("shell","am","force-stop",PKG);start()
        wait_for("Page 1 of 2","content-desc");swipe_workspace("left");wait_for("Page 2 of 2","content-desc");wait_for("Work is paused",timeout=35)
        assert not any(n.get("content-desc")==fixture for n in tree()),"Paused Work app is still shown"
        assert {k:v for k,v in saved().items() if k.startswith("work_")}=={k:v for k,v in before.items() if k.startswith("work_")},"Pausing changed the Work home"
        run("shell","am","start-user","-w",str(profile));run("shell","am","force-stop",PKG);start()
        wait_for("Page 1 of 2","content-desc");swipe_workspace("left");wait_for("Page 2 of 2","content-desc");wait_for(fixture,"content-desc",timeout=45)
        print("PASS paused Work keeps two homes and returns unchanged",flush=True)
        # Uninstall is about the profile of the icon only. Without its last GoreeCloud app, Work loses the folder and Personal keeps its own.
        wait_for("Default folder GoreeCloud","content-desc");hold(fixture);tap("Uninstall");answer_uninstall(True);deadline=time.monotonic()+40
        while (installed(PKG+".qa",profile) or any(n.get("content-desc") in (fixture,"Default folder GoreeCloud") for n in tree())) and time.monotonic()<deadline:time.sleep(.5)
        assert not installed(PKG+".qa",profile) and installed(PKG+".qa"),"Uninstall did not stay in Work"
        assert not any(n.get("content-desc") in (fixture,"Default folder GoreeCloud") for n in tree()),"Work still shows an app it no longer has"
        swipe_workspace("right");wait_for("Page 1 of 2","content-desc");wait_for("Default folder GoreeCloud","content-desc")
        print("PASS Uninstall in Work leaves Personal alone, one GoreeCloud folder per home",flush=True)
    finally:
        run("shell","pm","remove-user",str(profile))
    start()
    try:wait_for("Work profile removed",timeout=45)
    except AssertionError:
        print("Work keys left:",sorted(k for k in saved() if k.startswith("work_")),"| users:",run("shell","pm","list","users"),flush=True);raise
    tap("OK")
    wait_for("Page 1 of 2","content-desc")
    state=saved()
    assert not any(k.startswith("work_") for k in state),"Work data remained after removal"
    left={k:v for k,v in state.items() if "profile:" in v}
    assert not left,f"A Work app identity remained after removal: {left}; before setup: { {k:personal.get(k) for k in left} }"
    for key in ("home","home_page_1","page_count","dock","home_mode","hidden"):
        assert state.get(key,"")==personal.get(key,""),"Work removal changed Personal "+key
    print("PASS Work removal erases Work data and restores every Personal page",flush=True)

def exercise_local_file_search():
    # The global guard above requires a disposable emulator. Never use real files.
    suffix=uuid.uuid4().hex[:8]
    name="GCQA-"+suffix
    root="/sdcard/Documents/"+name
    query="gc-qa-"+suffix
    match=query+".txt"
    nested=query+"-nested.txt"
    other="unrelated-fixture.txt"
    def picker_nodes():
        return [n for n in tree(True) if n.get("package") in ("com.android.documentsui","com.google.android.documentsui")]
    def picker_node(labels,key="text",timeout=25):
        wanted={label.casefold() for label in labels if label}
        deadline=time.monotonic()+timeout
        while time.monotonic()<deadline:
            try:
                found=next((n for n in picker_nodes() if (n.get(key) or "").casefold() in wanted),None)
                if found is not None:return found
            except (subprocess.SubprocessError,ET.ParseError):pass
            time.sleep(.4)
        print("Disposable picker controls:",[(n.get("text"),n.get("content-desc"),n.get("resource-id")) for n in picker_nodes() if n.get("text") or n.get("content-desc")][:60],flush=True)
        raise AssertionError("Document picker missing expected control: "+str(labels))
    def picker_tap(labels,key="text",timeout=25):
        touch("tap",*center(picker_node(labels,key,timeout)))
    def select_folder():
        # The initial-location hint is not a grant. Select the exact synthetic
        # directory and confirm access in the real system picker.
        try:
            folder=picker_node((name,),timeout=12)
        except AssertionError:
            nodes=picker_nodes()
            # Some Android variants start in storage root rather than Documents.
            doc=next((n for n in nodes if n.get("text")=="Documents"),None)
            if doc is not None:
                touch("tap",*center(doc))
            else:
                drawer=next((n for n in nodes if n.get("content-desc") in ("Show roots","Open navigation drawer")),None)
                if drawer is not None:
                    touch("tap",*center(drawer))
                model=run("shell","getprop","ro.product.model").strip()
                device=run("shell","settings","get","global","device_name").strip()
                picker_tap(("Internal storage","Phone",model,device))
                picker_tap(("Documents",))
            folder=picker_node((name,),timeout=25)
        touch("tap",*center(folder))
        # The observed API36 picker occasionally leaves the original button
        # visible after a tap. Retry only on the verified synthetic folder,
        # never on a different root or after the confirmation dialog appears.
        deadline=time.monotonic()+35
        attempts=0
        next_attempt=0.0
        while time.monotonic()<deadline:
            try:
                nodes=picker_nodes()
            except (subprocess.SubprocessError,ET.ParseError):
                time.sleep(.4);continue
            allow=next((n for n in nodes if (n.get("text") or "").casefold()=="allow" and n.get("enabled")=="true"),None)
            if allow is not None:
                assert attempts>0,"Unexpected permission dialog before explicit folder selection"
                touch("tap",*center(allow))
                return
            breadcrumbs=[n.get("text") for n in nodes if (n.get("resource-id") or "").endswith(":id/breadcrumb_text")]
            selected=bool(breadcrumbs and breadcrumbs[-1]==name) or any(n.get("text")=="Files in "+name for n in nodes)
            button=next((n for n in nodes if (n.get("text") or "").casefold()=="use this folder" and n.get("enabled")=="true"),None)
            if selected and button is not None and attempts<2 and time.monotonic()>=next_attempt:
                touch("tap",*center(button));attempts+=1
                next_attempt=time.monotonic()+5
                print("Disposable exact-folder confirmation attempt "+str(attempts),flush=True)
            time.sleep(.4)
        print("Disposable picker controls:",[(n.get("text"),n.get("content-desc"),n.get("resource-id")) for n in picker_nodes() if n.get("text") or n.get("content-desc")][:60],flush=True)
        raise AssertionError("Explicit synthetic folder confirmation did not reach Allow")
    run("shell","mkdir","-p",root+"/nested")
    try:
        for f in (root+"/"+match,root+"/nested/"+nested,root+"/"+other):
            run("shell","touch",f)
        run("shell","echo",query,">",root+"/nested/"+nested)
        swipe_workspace("down");wait_for("Universal Search query","content-desc")
        enter_fresh_search_query(query);tap("Search local files","content-desc")
        wait_for("Choose folder");wait_for("Select a folder to begin.")
        # Cancellation must leave the app with no selected root.
        tap("Choose folder");picker_node(("Use this folder",))
        # Back may move up within DocumentsUI before dismissing the picker.
        # Send another Back only while the actual system picker still owns the UI.
        deadline=time.monotonic()+35
        attempts=0
        while time.monotonic()<deadline:
            nodes=tree(True)
            if any(n.get("package")==PKG and n.get("text")=="Choose folder" for n in nodes):break
            if attempts<5 and any(n.get("package") in ("com.android.documentsui","com.google.android.documentsui") for n in nodes):
                touch("keyevent","KEYCODE_BACK");attempts+=1
                time.sleep(.8)
            else:time.sleep(.4)
        else:
            print("Disposable cancellation controls:",[(n.get("package"),n.get("text"),n.get("content-desc"),n.get("resource-id")) for n in tree(True) if n.get("text") or n.get("content-desc")][:60],flush=True)
            raise AssertionError("System picker did not return to unselected Launcher file-search panel")
        wait_for("Choose folder");wait_for("Select a folder to begin.")
        tap("Choose folder")
        select_folder()
        wait_for("Change folder",timeout=35)
        wait_for(match,timeout=35);wait_for(nested,timeout=35)
        assert not any(n.get("text")==other for n in tree()),"Unmatched file appeared"
        tap("Forget folder");wait_for("Select a folder to begin.")
        assert not any(n.get("text") in (match,nested) for n in tree()),"Forgotten folder retained results"
        tap("Back to Universal Search");wait_for("Universal Search query","content-desc")
        tap("Search local files","content-desc");wait_for("Choose folder");wait_for("Select a folder to begin.")
        tap("Choose folder");select_folder()
        wait_for(nested,timeout=35);tap(nested)
        # Real ACTION_VIEW; the QA receiver validates URI identity, read-only grant
        # and exact generated marker. Do not grant the receiver access via adb.
        deadline=time.monotonic()+35
        verified=False
        while time.monotonic()<deadline:
            nodes=tree(True)
            if any(n.get("package")=="com.goreecloud.launcher.qa" and n.get("text")=="QA document read-only marker verified" for n in nodes):
                verified=True;break
            assert not any(n.get("package")=="com.goreecloud.launcher.qa" and n.get("text")=="QA document rejected" for n in nodes),"QA document receiver rejected URI or grant"
            chooser=next((n for n in nodes if n.get("text")=="Launcher QA document" and n.get("package") in ("android","com.android.intentresolver","com.google.android.intentresolver")),None)
            if chooser is not None:touch("tap",*center(chooser));time.sleep(.5)
            once=next((n for n in tree(True) if (n.get("text") or "").casefold()=="just once" and n.get("package") in ("android","com.android.intentresolver","com.google.android.intentresolver")),None)
            if once is not None:touch("tap",*center(once))
            time.sleep(.4)
        assert verified,"Synthetic document did not open with verified read-only access"
        touch("keyevent","KEYCODE_BACK");wait_for("Universal Search query","content-desc",timeout=35)
        tap("Close Universal Search","content-desc")
        print("PASS actual nested document ACTION_VIEW with read-only grant and exact marker",flush=True)
        wait_for("Page 1 of 2","content-desc")
        print("PASS explicit local folder picker, cancellation, nested filename matches, forget and fresh session",flush=True)
    finally:
        for f in (root+"/"+match,root+"/nested/"+nested,root+"/"+other):run("shell","rm","-f",f)
        run("shell","rmdir",root+"/nested",root)

def exercise_default_home_items(*, remove_defaults=True):
    # Test the actual default Home before the independent legacy interaction fixture.
    labels=("Default folder GoreeCloud","GoreeCloud Glance")
    def assert_defaults():
        boxes=[bounds(wait_for(label,"content-desc")) for label in labels]
        assert boxes[1][3]<=boxes[0][1],"Glance must precede default folder"
        assert not any(n.get("content-desc")=="Default folder Productivity" for n in tree()),"Productivity should not be implicit"
    def mode(label):
        swipe_workspace("up");wait_drawer();drawer_settings();settings_item("Home app selection");tap(label);tap("Save")
        leave_settings();wait_drawer();touch("keyevent","KEYCODE_BACK")
        wait_for("Page 1 of 2","content-desc")
    assert_defaults()
    tap(labels[0],"content-desc")
    wait_for("GoreeCloud")
    wait_for("AAA Launcher QA","content-desc")
    actions=bounds(wait_for("Folder actions","content-desc"))
    first=bounds(wait_for("AAA Launcher QA","content-desc"))
    assert actions[3]<=first[1],"Folder actions must be above app grid"
    assert_folder_header(first)
    assert any(n.get("text")=="AAA Launcher QA" for n in tree()),"Folder app names are not shown by default"
    capture_visual("folder-compact")
    tap("Folder actions","content-desc");wait_for("Open first app")
    touch("keyevent","KEYCODE_BACK")
    tap("Close folder","content-desc")
    swipe_workspace("up");wait_drawer();drawer_settings()
    settings_item("Folder search")
    leave_settings();wait_drawer();touch("keyevent","KEYCODE_BACK")
    wait_for("Page 1 of 2","content-desc");tap(labels[0],"content-desc")
    assert_folder_header(bounds(wait_for("AAA Launcher QA","content-desc")),search_enabled=True)
    tap("Find apps in folder")
    touch("text","NoSuchFixture987")
    wait_for("No matching apps")
    tap("Clear folder search","content-desc")
    wait_for("AAA Launcher QA","content-desc")
    tap("Close folder","content-desc")
    for ranking in ("Most used","Recently used"):
        mode(ranking);assert_defaults()
        nodes=tree()
        boundary=bounds(wait_for("Page 1 of 2","content-desc"))[1]
        bottom=bounds(wait_for(labels[0],"content-desc"))[3]
        candidates=[bounds(n) for n in nodes if n.get("long-clickable")=="true" and n.get("content-desc")
                    and n.get("content-desc") not in labels and bounds(n)[3]<=boundary]
        assert candidates and min(x[1] for x in candidates)>=bottom,"Default folders must precede ranked Home apps"
    mode("Manual shortcuts")
    # Default live folder can move independently of automatic membership and glance.
    def workspace_entries():
        root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
        return {n.get("name"):n.text for n in root if n.get("name") in ("home","home_page_1","dock","hidden","home_slots_0","home_slots_1")}
    original_entries=workspace_entries()
    x,y=center(wait_for(labels[0],"content-desc"));touch("swipe",x,y,x,y,850)
    tap("Move page");wait_for("Move default folder");tap("Page 2 · Home 2")
    wait_for("Page 2 of 2","content-desc");wait_for(labels[0],"content-desc")
    assert not any(n.get("content-desc")==labels[1] for n in tree()),"Glance moved together with folder"
    tap(labels[0],"content-desc");wait_for("AAA Launcher QA","content-desc");tap("Close folder","content-desc")
    assert workspace_entries()==original_entries
    root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
    assert next(n.get("value") for n in root if n.get("name")=="home_default_goreecloud_page")=="1"
    run("shell","am","force-stop",PKG)
    run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
    wait_for("Page 1 of 2","content-desc");wait_for(labels[1],"content-desc")
    assert not any(n.get("content-desc")==labels[0] for n in tree()),"Moved folder returned to wrong page after restart"
    swipe_workspace("left");wait_for("Page 2 of 2","content-desc");wait_for(labels[0],"content-desc")
    x,y=center(wait_for(labels[0],"content-desc"));touch("swipe",x,y,x,y,850)
    tap("Move page");tap("Page 1 · Main home")
    wait_for("Page 1 of 2","content-desc");assert_defaults()
    assert workspace_entries()==original_entries
    print("PASS default folder page movement, persisted membership and independent glance",flush=True)
    swipe_workspace("up");wait_drawer();drawer_settings()
    settings_item("Folder appearance")
    wait_for("App labels · Shown")
    tap("App labels · Shown");wait_for("App labels · Hidden")
    tap("Preview · Grid");tap("First app icon")
    wait_for("Preview · First app icon")
    tap("Surface · Frosted");wait_for("Folder surface")
    tap("Folder opacity 90 percent","content-desc")
    settings_item("Folder surface: White",key="content-desc")
    tap("Cancel")
    wait_for("Surface · Frosted")
    tap("Surface · Frosted");wait_for("Folder surface")
    settings_item("Folder surface: White",key="content-desc")
    tap("Apply");wait_for("Surface · White");tap("Close")
    leave_settings();wait_drawer();touch("keyevent","KEYCODE_BACK")
    wait_for("Page 1 of 2","content-desc");tap(labels[0],"content-desc")
    first=bounds(wait_for("AAA Launcher QA","content-desc"))
    assert_uniform_folder_panel(bounds(wait_for("GoreeCloud")),first,bounds(wait_for("Close folder","content-desc")))
    tap("Close folder","content-desc")
    swipe_workspace("up");wait_drawer();drawer_settings()
    settings_item("Folder appearance");tap("Surface · White");wait_for("Folder surface")
    tap("Folder opacity 90 percent","content-desc")
    settings_item("Folder surface: Lagoon",key="content-desc")
    tap("Apply");wait_for("Surface · Lagoon");tap("Close")
    settings_item("Folder window");tap("Scroll · Vertical");tap("Horizontal")
    wait_for("Scroll · Horizontal");tap("Window · Floating panel");tap("Expanded")
    wait_for("Window · Expanded");tap("Close")
    leave_settings();wait_drawer();touch("keyevent","KEYCODE_BACK")
    wait_for("Page 1 of 2","content-desc")
    tap(labels[0],"content-desc");first=bounds(wait_for("AAA Launcher QA","content-desc"))
    assert_folder_header(first,search_enabled=True)
    next_button=bounds(wait_for("Next folder page","content-desc"))
    assert next_button[1]>=first[3],"Expanded folder pagination must be below the app grid"
    capture_visual("folder-expanded")
    tap("Close folder","content-desc")
    root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
    values={n.get("name"):n.text for n in root}
    assert values.get("folder_preview")=="first" and values.get("folder_window")=="expanded" and values.get("folder_scroll")=="horizontal"
    assert next(n.get("value") for n in root if n.get("name")=="folder_labels")=="false","Folder label choice not saved"
    assert values.get("folder_tone")=="lagoon","Folder surface not saved"
    assert next(n.get("value") for n in root if n.get("name")=="folder_opacity")=="90","Folder opacity not saved"
    # Restore baseline style through the same public controls before unrelated gesture fixtures.
    swipe_workspace("up");wait_drawer();drawer_settings()
    settings_item("Folder appearance")
    wait_for("App labels · Hidden")
    tap("Preview · First app icon");tap("Grid")
    tap("Surface · Lagoon");wait_for("Folder surface")
    # Horizontal opacity chips may be clipped on a narrow dialog.
    for _ in range(4):
        if any(n.get("content-desc")=="Folder opacity 100 percent" for n in tree()):break
        x,y=center(wait_for("Folder opacity 90 percent","content-desc"))
        touch("swipe",x,y,max(12,x-140),y,450)
    tap("Folder opacity 100 percent","content-desc")
    settings_item("Folder surface: White",key="content-desc")
    tap("Apply");wait_for("Surface · White");tap("Close")
    settings_item("Folder window");tap("Scroll · Horizontal");tap("Vertical")
    tap("Window · Expanded");tap("Floating panel");tap("Close")
    settings_item("Folder search")
    leave_settings();wait_drawer();touch("keyevent","KEYCODE_BACK")
    wait_for("Page 1 of 2","content-desc")
    print("PASS native folder search, preview, expanded window, horizontal pagination and persisted preferences",flush=True)
    if not remove_defaults:
        # The full motion suite still needs its original default Home items.
        assert_defaults()
        return
    # Without any GoreeCloud app the folder takes no place; it comes back with the first one.
    for state,shown in (("disable-user",False),("enable",True)):
        run("shell","am","force-stop",PKG);run("shell","pm",state,"--user","0","com.goreecloud.launcher.qa")
        run("shell","am","start","-W","-n",PKG+"/.HomeActivity");wait_for(labels[1],"content-desc",timeout=45)
        deadline=time.monotonic()+30
        while any(n.get("content-desc")==labels[0] for n in tree())!=shown:
            assert time.monotonic()<deadline,"GoreeCloud folder without apps is "+("missing" if shown else "still shown")
            time.sleep(.5)
    print("PASS GoreeCloud folder shows only while there are GoreeCloud apps",flush=True)
    # Explicitly dismiss the defaults, then independently verify persisted removal after restart.
    for label in labels:
        x,y=center(wait_for(label,"content-desc"));touch("swipe",x,y,x,y,850)
        tap("Remove from Home")
        assert not any(n.get("content-desc")==label for n in tree()),"Removed default remains visible"
    run("shell","am","force-stop",PKG)
    run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
    wait_for("Page 1 of 2","content-desc")
    assert not any(n.get("content-desc") in labels for n in tree()),"Removed defaults reappeared after restart"
    root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
    prefs={n.get("name"):n.get("value") for n in root}
    for key in ("home_default_goreecloud","home_default_glance"):
        assert prefs.get(key)=="false","Default removal was not persisted"
    print("PASS default folders, glance, ranked ordering and persistent independent removal",flush=True)

def exercise_interactions():
    fixture="AAA Launcher QA"
    def open_settings_local():
        swipe_workspace("up")
        wait_drawer()
        drawer_settings()
    def leave_settings_local():
        leave_settings()
        wait_drawer()
        touch("keyevent","KEYCODE_BACK")
        wait_for("Page 1 of 2","content-desc")
    def fixture_node():
        return wait_for(fixture,"content-desc")
    def reopen():
        run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
    def prefs():
        return {n.get("name"):n.text or n.get("value") or "" for n in ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))}
    def wait_usage(expected,previous=0):
        deadline=time.monotonic()+10
        while time.monotonic()<deadline:
            state=prefs()
            records=[]
            for name in ("search_launch_history","local_launch_history"):
                rows=[line.split("\t") for line in state.get(name,"").splitlines() if line.startswith("com.goreecloud.launcher.qa/")]
                records.append(rows)
            if all(len(rows)==1 and int(rows[0][1])==expected and int(rows[0][2])>previous for rows in records):
                assert records[0][0][2]==records[1][0][2],"Launch timestamps disagree"
                return int(records[0][0][2])
            time.sleep(.25)
        raise AssertionError(f"Expected exact count {expected} in both consented histories; got {records}")
    open_settings_local()
    settings_item("Dock apps per page")
    tap("6 apps")
    leave_settings_local()
    before=dock_keys()
    assert not any(k.startswith("com.goreecloud.launcher.qa/") for k in before)
    dock=wait_for("Dock workspace","content-desc")
    x1,y1,x2,y2=bounds(dock)
    swipe_workspace("up")
    wait_drawer()
    x,y=center(fixture_node())
    # Verify the popup opens before the finger is released.
    hold=subprocess.Popen(adb+["shell","input","swipe",str(x),str(y),str(x),str(y),"10000"],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
    try:
        deadline=time.monotonic()+8
        while time.monotonic()<deadline:
            nodes=tree();labels={n.get("text") for n in nodes}|{n.get("content-desc") for n in nodes}
            if {"Close app shortcuts","Drag-and-Drop Mode · move to place"}<=labels:
                assert hold.poll() is None,"Context menu did not appear until release"
                break
            time.sleep(.25)
        else:raise AssertionError("Context menu and drag notice not visible together during hold")
    finally:
        hold.wait(timeout=15)
    tap("Close app shortcuts","content-desc")
    x,y=center(fixture_node())
    touch("draganddrop",x,y,(x1+x2)//2,(y1+y2)//2,1800)
    wait_for("Page 1 of 2","content-desc")
    wait_for("Dock workspace","content-desc")
    after=dock_keys()
    assert len(after)==len(before)+1 and set(before)<=set(after),"Dock drag lost or duplicated pins"
    assert not any(n.get("content-desc")=="Close app shortcuts" or n.get("text") in ("Drag-and-Drop Mode","Drag-and-Drop Mode · move to place") for n in tree()),"Drag UI remained after drop"
    # Test actual occupied tile geometry, not a model of the layout.
    dock=wait_for("Dock workspace","content-desc");x1,y1,x2,y2=bounds(dock)
    nodes=[bounds(n) for n in tree() if n.get("content-desc") and n.get("content-desc")!="Dock workspace" and n.get("long-clickable")=="true"]
    cells=sorted({(a,c) for a,b,c,d in nodes if b>=y1-3 and d<=y2+3 and a>=x1-3 and c<=x2+3})
    assert len(cells)==min(6,len(after)),f"Unexpected dock tile bounds: {cells}"
    assert abs((cells[0][0]+cells[-1][1])-(x1+x2))<=8,"Dock icons not centered"
    if len(cells)>1:
        widths=[c-a for a,c in cells]
        assert max(widths)-min(widths)<=3,"Unequal dock slot widths"
    print("PASS immediate hold menu, continuous drawer-to-dock drag, retained pins and centered dock geometry",flush=True)
    # Free placement: one icon reaches exact cells above, below and beside it, and nothing else moves.
    def home_cells():
        state=prefs();keys=(state.get("home_page_1") or "").splitlines();slots=(state.get("home_slots_1") or "").split(",")
        return dict(zip(keys,map(int,slots))) if keys else {}
    # Keep a second-page fixture copy so auto recommendations do not exclude the home test target.
    swipe_workspace("left");wait_for("Page 2 of 2","content-desc")
    left,top,right,bottom=bounds(wait_for("Home workspace","content-desc"))
    target=(left+(right-left)//5,bottom-min(110,(bottom-top)//4))
    swipe_workspace("up");wait_drawer()
    x,y=center(fixture_node())
    touch("draganddrop",x,y,*target,1800)
    wait_for("Page 2 of 2","content-desc")
    deadline=time.monotonic()+10
    while time.monotonic()<deadline:
        if any(k.startswith("com.goreecloud.launcher.qa/") for k in prefs().get("home_page_1","").splitlines()):break
        time.sleep(.25)
    else:raise AssertionError("Fixture was not persisted on home page two")
    assert dock_keys()==after,"Home placement changed the dock pins"
    left,top,right,bottom=bounds(wait_for("Home workspace","content-desc"))
    for cell in (2,14,20,8):
        source=next(n for n in tree() if n.get("content-desc")==fixture and bounds(n)[3]<=bottom)
        others={k:v for k,v in home_cells().items() if not k.startswith("com.goreecloud.launcher.qa/")}
        touch("draganddrop",*center(source),int(left+(right-left)*(cell%5+.5)/5),int(home_rows(top,bottom)[0]+home_rows(top,bottom)[1]*(cell//5+.5)),1500)
        deadline=time.monotonic()+10
        while time.monotonic()<deadline:
            now=home_cells();placed=next(v for k,v in now.items() if k.startswith("com.goreecloud.launcher.qa/"))
            if placed==cell:break
            time.sleep(.25)
        else:raise AssertionError(f"Icon did not reach cell {cell}: {placed}")
        assert {k:v for k,v in now.items() if not k.startswith("com.goreecloud.launcher.qa/")}==others,"Icon drag moved another item"
    print("PASS free icon placement up, down and across without moving other items",flush=True)
    swipe_workspace("right");wait_for("Page 1 of 2","content-desc")
    open_settings_local()
    settings_item("Home app selection");tap("Most used");tap("Save")
    settings_item("Frequent and Recent enabled · on-device",click=False)
    leave_settings_local()
    assert "search_launch_history" not in prefs() and "local_launch_history" not in prefs(),"Unexpected launch record before fixture launches"
    swipe_workspace("up");wait_drawer();tap(fixture,"content-desc")
    wait_for("Disposable launcher test application",all_packages=True)
    stamp=wait_usage(1);reopen();wait_for("Page 1 of 2","content-desc")
    # The fixture is pinned on the dock; its original drag position is on page one.
    dock_bounds=bounds(wait_for("Dock workspace","content-desc"))
    dock_nodes=[n for n in tree() if n.get("content-desc")==fixture and bounds(n)[1]>=dock_bounds[1]-3 and bounds(n)[3]<=dock_bounds[3]+3]
    assert len(dock_nodes)==1,"Expected exactly one visible dock fixture"
    touch("tap",*center(dock_nodes[0]));wait_for("Disposable launcher test application",all_packages=True)
    stamp=wait_usage(2,stamp);reopen();wait_for("Page 1 of 2","content-desc")
    swipe_workspace("left");wait_for("Page 2 of 2","content-desc")
    home_nodes=[n for n in tree() if n.get("content-desc")==fixture and bounds(n)[3]<y1]
    assert home_nodes,"Missing fixture home shortcut"
    touch("tap",*center(home_nodes[0]));wait_for("Disposable launcher test application",all_packages=True)
    stamp=wait_usage(3,stamp);reopen()
    # Resume may preserve page two; both pages support Universal Search.
    swipe_workspace("down");wait_for("Universal Search query","content-desc")
    enter_fresh_search_query("AAA");tap("AAA Launcher QA, Personal profile","content-desc")
    wait_for("Disposable launcher test application",all_packages=True)
    wait_usage(4,stamp)
    # Existing synthetic aliases let us distinguish true ranking from A-Z or mere visibility.
    # This focused test is restricted to the guarded disposable emulator above.
    alias="ZZZ Folder B QA"
    qa="com.goreecloud.launcher.qa"
    def folder_aliases(enabled):
        run("shell","am","start","-W","-n",qa+"/.FixtureActivity","--es","folder_fixture","enable" if enabled else "disable")
        deadline=time.monotonic()+15
        while time.monotonic()<deadline:
            available=run("shell","cmd","package","query-activities","--brief","-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER",qa)
            found=[bool(re.search(r"com\.goreecloud\.launcher\.qa/(?:com\.goreecloud\.launcher\.qa)?\.Folder"+letter+r"\b",available)) for letter in ("B","C")]
            if all(value==enabled for value in found):return
            time.sleep(.4)
        raise AssertionError("Synthetic alias state did not change")
    def assert_order(first,second):
        deadline=time.monotonic()+25
        while time.monotonic()<deadline:
            positions={n.get("content-desc"):center(n) for n in tree() if n.get("content-desc") in (first,second)}
            if len(positions)==2:
                x,y=positions[first]; x2,y2=positions[second]
                if y<y2-12 or (abs(y-y2)<=12 and x<x2):return
            time.sleep(.4)
        raise AssertionError("Expected rendered order: "+first+" before "+second)
    try:
        folder_aliases(True)
        reopen();wait_for("Page 1 of 2","content-desc")
        swipe_workspace("down");wait_for("Universal Search query","content-desc")
        enter_fresh_search_query("ZZZ");tap(alias+", Personal profile","content-desc")
        wait_for("Disposable launcher test application",all_packages=True)
        deadline=time.monotonic()+10
        while time.monotonic()<deadline:
            records=[{row[0]:(int(row[1]),int(row[2])) for line in prefs().get(name,"").splitlines() if len(row:=line.split("\t"))==3} for name in ("search_launch_history","local_launch_history")]
            aliases=[[(k,v) for k,v in record.items() if k.startswith(qa+"/") and k.endswith(".FolderB")] for record in records]
            if all(len(rows)==1 and rows[0][1][0]==1 for rows in aliases):
                assert aliases[0]==aliases[1],"Alias launch histories disagree"
                break
            time.sleep(.25)
        else:raise AssertionError("Alias launch not recorded exactly once")
        reopen();wait_for("Page 1 of 2","content-desc")
        # The first fixture is dock-pinned; the alias is eligible for automatic Home.
        wait_for(alias,"content-desc")
        swipe_workspace("down");wait_for("Recent");tap("Recent")
        assert_order(alias+", Personal profile",fixture+", Personal profile")
        tap("Frequent");assert_order(fixture+", Personal profile",alias+", Personal profile")
        tap("Close Universal Search","content-desc")
        swipe_workspace("up");wait_drawer()
        tap("Sort","content-desc");tap("Most recent")
        assert_order(alias,fixture)
        assert prefs().get("drawer_sort")=="recent","Recent drawer sort was not persisted"
        tap("Sort","content-desc");tap("Most used")
        assert_order(fixture,alias)
        assert prefs().get("drawer_sort")=="frequent","Frequent drawer sort was not persisted"
        drawer_settings()
        settings_item("Search suggestions")
        settings_item("Frequent and Recent history off",click=False)
        assert "search_launch_history" not in prefs(),"Revoked search history retained"
        assert prefs().get("drawer_sort")=="frequent","Required drawer sort lost after optional suggestion revocation"
        assert "local_launch_history" in prefs(),"Independent Home history lost"
        print("PASS exact launch counts, automatic Home refresh, distinct Recent/Frequent rendered order, drawer sort and revocation",flush=True)
    finally:
        folder_aliases(False)
    # Real uninstall on this disposable emulator, with existing saved page and dock
    # references, and retained automatic ranking. Never uninstall on a personal device.
    folder_aliases(True)
    reopen();wait_for("Page 1 of 2","content-desc")
    wait_for(alias,"content-desc")
    def ranked_home_tiles():
        # Home workspace semantics intentionally cover only the blank gesture region;
        # app tiles are siblings below it. The page indicator separates Home from dock.
        nodes=tree()
        blank=next(n for n in nodes if n.get("content-desc")=="Home workspace")
        indicator=next(n for n in nodes if n.get("content-desc")=="Page 1 of 2")
        l,t,r,_=bounds(blank)
        boundary=bounds(indicator)[1]
        return {n.get("content-desc") for n in nodes if n.get("content-desc") and n.get("long-clickable")=="true"
                and (lambda box: box[0]>=l and box[1]>=t and box[2]<=r and box[3]<=boundary)(bounds(n))}
    def eligible_personal_keys(state):
        # Independent Android shell catalog on the fresh, personal-only disposable emulator.
        # Normalize abbreviated components to the launcher's flattened full keys.
        catalog=run("shell","cmd","package","query-activities","--components","--user","0",
                    "-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER")
        keys=set()
        for line in catalog.splitlines():
            line=line.strip()
            if not re.fullmatch(r"[A-Za-z0-9_.$]+/[A-Za-z0-9_.$]+",line):continue
            pkg,component=line.split("/",1)
            if pkg==PKG:continue
            keys.add(pkg+"/"+(pkg+component if component.startswith(".") else component))
        assert keys,"No Android launcher activities returned for independent expected capacity"
        excluded=set(state.get("dock","").splitlines()+state.get("hidden","").splitlines())
        return keys-excluded
    before=prefs()
    previous_tiles=ranked_home_tiles()
    capacity=2*int(before.get("columns") or "5")
    prior_eligible=eligible_personal_keys(before)
    assert alias in previous_tiles and len(previous_tiles)==min(capacity,len(prior_eligible)),"Missing ranked baseline"
    assert any(k.startswith(qa+"/") for k in before.get("dock","").splitlines())
    assert any(k.startswith(qa+"/") for k in before.get("home_page_1","").splitlines())
    assert any(k.startswith(qa+"/") for k in before.get("local_launch_history","").splitlines())
    # From the menu: on Home, in the dock and in the drawer. Apps of the phone do not offer it, and Android asks first.
    removed_names={alias,"ZZZ Folder C QA",fixture}
    def reopen_drawer():
        # Android's question may leave the drawer open behind it.
        time.sleep(1)
        if not in_drawer(tree()):
            reopen();wait_for("Page 1 of 2","content-desc");swipe_workspace("up");wait_drawer()
    assert "Uninstall" in menu_of(wait_for(alias,"content-desc")),"No Uninstall on Home"
    tap("Close app shortcuts","content-desc")
    docked=next(n for n in tree() if n.get("content-desc") in removed_names and n.get("long-clickable")=="true" and center(n)[1]>=bounds(wait_for("Dock workspace","content-desc"))[1])
    assert "Uninstall" in menu_of(docked),"No Uninstall in the dock"
    tap("Close app shortcuts","content-desc")
    swipe_workspace("up");wait_drawer()
    system=next(n for n in tree() if n.get("long-clickable")=="true" and n.get("content-desc") and n.get("content-desc") not in removed_names)
    assert "Uninstall" not in menu_of(system),"Uninstall offered for an app of the phone: "+system.get("content-desc")
    tap("Close app shortcuts","content-desc")
    for confirm in (False,True):
        assert "Uninstall" in menu_of(wait_for(alias,"content-desc")),"No Uninstall in the drawer"
        tap("Uninstall");answer_uninstall(confirm);deadline=time.monotonic()+30
        while confirm and installed(qa) and time.monotonic()<deadline:time.sleep(.5)
        assert installed(qa)!=confirm,"Uninstall did not follow the answer"
        if not confirm:reopen_drawer()
    print("PASS Uninstall in the menus of Home, dock and drawer, after Android asked",flush=True)
    if in_drawer(tree()):touch("keyevent","KEYCODE_BACK")
    reopen();wait_for("Page 1 of 2","content-desc")
    deadline=time.monotonic()+30
    while time.monotonic()<deadline:
        after=prefs()
        if all(not any(line.startswith(qa+"/") for line in after.get(key,"").splitlines())
               for key in ("home","home_page_1","dock","favorites","local_launch_history","search_launch_history")):
            break
        time.sleep(.4)
    else:raise AssertionError("Uninstalled app references remained in saved layout or history")
    assert after.get("home_mode")==before.get("home_mode")=="frequent","Uninstall reset automatic Home ranking"
    assert after.get("dock","").splitlines()==[k for k in before.get("dock","").splitlines() if not k.startswith(qa+"/")],"Uninstall removed unrelated dock pins"
    remaining=eligible_personal_keys(after)
    assert remaining=={k for k in prior_eligible if not k.startswith(qa+"/")},"Unexpected independent catalog change"
    expected_count=min(capacity,len(remaining))
    # Even on a small catalog, every eligible remaining slot must be filled.
    # Where a surplus exists, verify that an actual previously unseen tile is promoted.
    assert expected_count>0,"No surviving recommendation fixture"
    removed_labels={alias,"ZZZ Folder C QA",fixture}
    surviving_visible=previous_tiles-removed_labels
    deadline=time.monotonic()+25
    while time.monotonic()<deadline:
        visible=ranked_home_tiles()
        if not visible&removed_labels and len(visible)==expected_count and surviving_visible<=visible:
            if expected_count>len(surviving_visible):
                assert visible-previous_tiles,"No next-ranked app promoted despite eligible surplus"
            break
        time.sleep(.4)
    else:raise AssertionError(f"Ranked Home did not fill eligible slots: expected {expected_count}, observed {visible}")
    swipe_workspace("left");wait_for("Page 2 of 2","content-desc")
    assert not any(n.get("text")=="Unavailable" or n.get("content-desc")==fixture for n in tree()),"Uninstall left a rendered home remnant"
    swipe_workspace("right");wait_for("Page 1 of 2","content-desc")
    swipe_workspace("up");wait_drawer()
    assert not any(n.get("content-desc")==fixture for n in tree()),"Uninstalled app remains in ranked drawer"
    print("PASS actual fixture uninstall removes saved references, retains unrelated pins and automatic ranking",flush=True)

original=home()
assert "/" in original and PKG not in original
# First launch is a distinct gate: a completed install or boot is not a
# foreground, unlocked and rendered application. Keep the same UI assertion.
try:
    started=run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
    print("Initial activity start:",started.strip()[:1000],flush=True)
    assert re.search(r"(?m)^Status:\s*ok\s*$",started),"Initial activity launch failed"
    try:
        wait_for("Get started",timeout=60)
    except AssertionError:
        # Only the confirmed disposable emulator may recover this exact
        # stock-Home obstruction. Never suppress a GoreeCloud ANR or crash.
        # Android 15 names the focused window only among the activities.
        focus=run("shell","dumpsys","window","windows")+"\n"+run("shell","dumpsys","activity","activities")
        stock_anr=any(re.search(r"mCurrentFocus=Window\{[^\n]*Application Not Responding: com\.android\.launcher3\}",line)
                      for line in focus.splitlines())
        if not stock_anr or not original.startswith("com.android.launcher3/") or home()!=original:
            raise
        print("Disposable startup obstruction: stock Launcher3 ANR; one recovery attempt",flush=True)
        run("shell","am","force-stop","--user","0","com.android.launcher3")
        assert home()==original,"Stock Home identity changed during recovery"
        restarted=run("shell","am","start","-W","--user","0","-n",PKG+"/.HomeActivity")
        print("Recovery activity start:",restarted.strip()[:1000],flush=True)
        assert re.search(r"(?m)^Status:\s*ok\s*$",restarted),"Recovery activity launch failed"
        wait_for("Get started",timeout=60)
except (AssertionError,subprocess.SubprocessError,ET.ParseError):
    # This script rejects non-emulators before any access. Logs are from the
    # synthetic CI fixture, bounded and emitted only on startup failure.
    for label,parts in (
        ("window focus",("shell","dumpsys","window","windows")),
        ("resumed activity",("shell","dumpsys","activity","activities")),
        ("crash buffer",("logcat","-d","-b","crash","-t","80")),
    ):
        try:
            lines=run(*parts).splitlines()
            if label!="crash buffer":
                lines=[line for line in lines if any(k in line for k in ("mCurrentFocus","mFocusedApp","topResumedActivity","mResumedActivity"))]
            print("Startup diagnostic "+label+":\n"+"\n".join(lines[-80:])[:12000],flush=True)
        except (subprocess.SubprocessError,OSError):
            print("Startup diagnostic unavailable: "+label,flush=True)
    raise
def exercise_ranking_exit():
    def prefs():
        return {n.get("name"):n.text or n.get("value") or "" for n in ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))}
    def wait_mode(expected):
        deadline=time.monotonic()+10
        while time.monotonic()<deadline:
            if prefs().get("home_mode")==expected:return
            time.sleep(.25)
        raise AssertionError("Home app selection is not "+expected)
    def remove_first():
        deadline=time.monotonic()+20
        while time.monotonic()<deadline:
            nodes=tree();dock=bounds(next(n for n in nodes if n.get("content-desc")=="Dock workspace"))
            page=bounds(next(n for n in nodes if n.get("content-desc")=="Home workspace"))
            apps=[n for n in nodes if n.get("long-clickable")=="true" and n.get("content-desc") and page[1]<=bounds(n)[1]<dock[1]
                  and not n.get("content-desc").startswith(("Default folder","Folder","GoreeCloud Glance","Home workspace"))]
            if apps:break
            time.sleep(.5)
        else:raise AssertionError("Ranked Home is empty")
        name=apps[0].get("content-desc");x,y=center(apps[0]);touch("swipe",x,y,x,y,900)
        wait_for("Close app shortcuts","content-desc")
        wait_for("App shortcut actions","content-desc");wait_for("Remove from page")
        nodes=tree()
        def target(label):
            # The label is a child of the button; measure the smallest button around it.
            inner=bounds(next(n for n in nodes if n.get("text")==label))
            around=[box for box in (bounds(n) for n in nodes if n.get("clickable")=="true")
                    if box[0]<=inner[0] and box[1]<=inner[1] and box[2]>=inner[2] and box[3]>=inner[3]]
            assert around,"No menu button around "+label
            return min(around,key=lambda box:(box[2]-box[0])*(box[3]-box[1]))
        targets={label:target(label) for label in ("Lock","App info","Move app","Remove from page")}
        for label,box in targets.items():
            assert min(box[2]-box[0],box[3]-box[1])>=47*density,f"Menu target too small: {label} {box}"
        # Eight actions fill two rows of four, nine (with Uninstall) three rows of three.
        assert len({box[1] for box in targets.values()})<=2,f"Menu actions are not side by side: {targets}"
        tap("Remove from page");wait_for("Switch to manual?")
        return name
    density=int(re.findall(r"\d+",run("shell","wm","density"))[-1])/160
    # Earlier checks can leave the drawer open.
    if in_drawer(tree()):touch("keyevent","KEYCODE_BACK")
    wait_for("Page 1 of 2","content-desc")
    swipe_workspace("up");wait_drawer();drawer_settings()
    settings_item("Home app selection");wait_for("Choose home apps");tap("Most used");tap("Save")
    wait_for("Launcher Settings");leave_settings();wait_drawer()
    touch("keyevent","KEYCODE_BACK");wait_for("Page 1 of 2","content-desc");wait_mode("frequent")
    saved=prefs().get("home")
    name=remove_first();tap("Keep ranking");wait_for("Page 1 of 2","content-desc");wait_for(name,"content-desc")
    wait_mode("frequent");assert prefs().get("home")==saved,"Declined change altered saved shortcuts"
    assert remove_first()==name;tap("Switch to manual");wait_mode("manual")
    wait_for("Page 1 of 2","content-desc")
    assert not any(n.get("content-desc")==name for n in tree()),"Agreed change did not run"
    print("PASS compact menu targets and ranking exit warning, declined and agreed",flush=True)

def exercise_centered_defaults():
    # Verify the real fresh layout before using a two-page legacy regression fixture.
    wait_for("Page 2 of 3","content-desc")
    def snapshot():
        root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
        return {n.get("name"):n.get("value") if n.get("value") is not None else n.text or "" for n in root}
    deadline=time.monotonic()+20
    before=snapshot()
    while before.get("seeded")!="true" and time.monotonic()<deadline:
        time.sleep(.25);before=snapshot()
    assert before.get("seeded")=="true","Fresh home was not seeded"
    assert before.get("page_count")=="3" and before.get("primary_home_page")=="1" and before.get("default_home_page")=="1",before.keys()
    assert not before.get("home") and not before.get("home_page_2"),"Fresh neighboring pages are not empty"
    capture_visual("home-center")
    wait_for("GoreeCloud Glance","content-desc")
    assert any("Set up" in ((n.get("text") or "")+" "+(n.get("content-desc") or "")+" "+(n.get("state-description") or "")) for n in tree()),"Default weather display missing"
    assert not any(k.startswith("glance_weather_") for k in snapshot()),"Fresh Home has unexpected weather configuration"
    if args.focused is None or args.focused=="interactions":
        tap("GoreeCloud Glance","content-desc")
        tap("Weather settings")
        wait_for("Glance weather")
        # Compose exposes these controls as generic accessibility views on this device.
        # Check actual model-driven state labels and exercise both physical toggle transitions.
        wait_for("Enable automatic weather","content-desc")
        toggle=wait_for("Show weather: On","content-desc")
        touch("tap",*center(toggle))
        wait_for("Show weather: Off","content-desc")
        wait_for("Save weather disabled","content-desc")
        touch("tap",*center(wait_for("Show weather: Off","content-desc")))
        wait_for("Show weather: On","content-desc")
        wait_for("Enable automatic weather","content-desc")
        assert not any(n.get("text") in ("Weather HTTPS origin","Approximate latitude","Approximate longitude") for n in tree()),"Manual weather configuration remains"
        assert not any(k.startswith("glance_weather_") for k in snapshot()),"Unconfirmed weather settings persisted"
        capture_visual("glance-weather")
        tap("Cancel")
        wait_for("Page 2 of 3","content-desc")
        assert not any(k.startswith("glance_weather_") for k in snapshot()),"Cancelled weather setup persisted configuration"
        print("PASS default weather display, explicit consent gate and cancellation",flush=True)
    for direction,sequence in (("left",(3,1,2)),("right",(1,3,2))):
        for index in sequence:
            swipe_workspace(direction)
            wait_for(f"Page {index} of 3","content-desc")
    saved_keys=("home","home_page_1","home_page_2","page_count","primary_home_page","default_home_page","dock")
    after_swipe=snapshot()
    assert all(after_swipe.get(k)==before.get(k) for k in saved_keys),"Navigation mutated saved page data"
    x,y=center(wait_for("Home workspace","content-desc"))
    touch("swipe",x,y,x,y,800)
    wait_for("Home Editor")
    def preview(index):
        deadline=time.monotonic()+15
        while time.monotonic()<deadline:
            nodes=tree()
            current=active_editor_preview(nodes,index)
            if current is not None:return current,nodes
            time.sleep(.35)
        raise AssertionError(f"Missing selected preview {index}")
    active,nodes=preview(2)
    left=next(n for n in nodes if n.get("content-desc")=="Home preview 1")
    right=next(n for n in nodes if n.get("content-desc")=="Home preview 3")
    a,b,c=map(bounds,(left,active,right))
    assert a[0]<b[0] and c[2]>b[2] and a[2]-a[0]>24 and c[2]-c[0]>24,"Editor neighbors not meaningfully visible"
    capture_visual("home-editor")
    x1,y1,x2,y2=b
    touch("swipe",x1+16,(y1+y2)//2,x2-16,(y1+y2)//2,350)
    preview(1)
    # Explicitly remove only the empty left page to retain all existing two-page regressions.
    tap("Delete page","content-desc")
    wait_for("Delete home screen?")
    tap("Delete")
    wait_for("Page 1 of 2","content-desc")
    after=snapshot()
    assert after.get("home","")==before.get("home_page_1","") and not after.get("home_page_1"),"Main shortcuts lost on page remap"
    assert after.get("primary_home_page")=="0" and after.get("default_home_page")=="0"
    assert after.get("dock")==before.get("dock"),"Page change altered dock"
    print("PASS centered three-page seed, both wrap directions, editor neighbors and safe legacy fixture remap",flush=True)

def exercise_widgets():
    # Bind only on a disposable emulator. Android's official binding confirmation
    # remains in the app; the shell grant is scoped to the QA runner.
    run("shell","appwidget","grantbind","--package",PKG,"--user","0")
    # GoreeCloud Glance starts two rows high. Making it one row leaves the widget room to move.
    x,y=center(wait_for("GoreeCloud Glance","content-desc"));touch("swipe",x,y,x,y,900);tap("Shorter")
    deadline=time.monotonic()+10
    while time.monotonic()<deadline and prefs_now().get("home_default_glance_cell")!="0,0,5,1":time.sleep(.3)
    assert prefs_now().get("home_default_glance_cell")=="0,0,5,1","Glance was not made one row high"
    if not any(n.get("content-desc")=="Page 1 of 2" for n in tree()):touch("keyevent","KEYCODE_BACK")
    wait_for("Page 1 of 2","content-desc")
    x,y=center(wait_for("Home workspace","content-desc"))
    touch("swipe",x,y,x,y,800)
    wait_for("Home Editor")
    tap("Widgets")
    wait_for("Widgets");wait_for("GoreeCloud Glance, on this page","content-desc")
    # Apps are closed groups; opening one shows its widgets to add.
    settings_item("AAA Launcher QA");wait_for("Add AAA Launcher QA Widget from AAA Launcher QA","content-desc")
    capture_visual("widget-catalog")
    settings_item("Find widgets",click=False)
    tap("Find widgets")
    touch("text","zzznomatchingwidget")
    touch("keyevent","KEYCODE_BACK")
    wait_for("No matching widgets")
    tap("Clear widget search","content-desc")
    tap("Find widgets")
    touch("text","AAA")
    touch("keyevent","KEYCODE_BACK")
    wait_for("1 available widget")
    tap("Add AAA Launcher QA Widget from AAA Launcher QA","content-desc")
    widget=wait_for("QA widget hold target",timeout=40,all_packages=True)
    print("PASS local widget search, no-results recovery and explicit fixture add",flush=True)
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
    def saved_positions():
        root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
        values={n.get("name"):n.text for n in root}
        slot=next(iter(bound));slot=slot.replace("widget_","widget_cell_") if "extra" not in slot else slot.replace("extra_","extra_cell_")
        span=tuple(map(int,values[slot].split(",")))
        return span,{k:v for k,v in values.items() if k in ("home","home_slots_0","home_page_1","home_slots_1","dock","home_default_goreecloud_cell","home_default_glance_cell")}
    def wait_span(expected,label):
        deadline=time.monotonic()+10
        while time.monotonic()<deadline:
            span,rest=saved_positions()
            if span==expected:return rest
            time.sleep(.25)
        raise AssertionError(f"{label}: expected {expected}, observed {saved_positions()[0]}")
    start,_=saved_positions()
    touch("swipe",x,y,x,y,900)
    wait_for("Widget options")
    # A person who does not drag can make the same moves.
    tap("Down");baseline=wait_span((start[0]+1,)+start[1:],"Menu move down")
    tap("Up");wait_span(start,"Menu move up")
    # The same with a finger: an edge follows it and settles on whole cells; everything else stays.
    tap("Drag to resize");handle=wait_for("Resize width","content-desc")
    # While an edge is dragged, a layer to finish covers the page and has its size.
    l,t,r,b=bounds(wait_for("Finish resizing","content-desc"));cell=(r-l)/5;step=-1 if start[2]>1 else 1
    x,y=center(handle);touch("swipe",x,y,int(x+step*cell),y,900);assert wait_span(start[:2]+(start[2]+step,start[3]),"Drag the edge")==baseline,"Resizing moved another item"
    time.sleep(1.5);x,y=center(wait_for("Resize width","content-desc"));touch("swipe",x,y,int(x-step*cell),y,900);assert wait_span(start,"Drag the edge back")==baseline,"Resizing moved another item"
    # Less than half a cell changes nothing.
    time.sleep(1.5);x,y=center(wait_for("Resize width","content-desc"));touch("swipe",x,y,int(x-step*cell*.3),y,900);time.sleep(1.5);assert saved_positions()[0]==start,"A small pull changed the size"
    touch("keyevent","KEYCODE_BACK");time.sleep(1);assert not any(n.get("content-desc")=="Resize width" for n in tree()),"Resizing did not end"
    wait_for("Page 1 of 2","content-desc")
    assert widget_ids()==bound,"Moving widget changed host ID"
    left,top,right,bottom=bounds(wait_for("Home workspace","content-desc"))
    cell_w=(right-left)/5;cell_h=home_rows(top,bottom)[1]
    # Down, sideways and back up; nothing else on the page may move.
    for rows,columns,label in ((1,0,"down"),(0,1,"right"),(-1,-1,"up and left")):
        span,_=saved_positions()
        x,y=center(wait_for("QA widget hold target",timeout=40,all_packages=True))
        touch("draganddrop",x,y,int(x+columns*cell_w),int(y+rows*cell_h),1600)
        rest=wait_span((span[0]+rows,span[1]+columns)+span[2:],"Drag "+label)
        assert rest==baseline,"Widget drag moved another item"
        assert widget_ids()==bound,"Widget drag changed host ID"
    widget=wait_for("QA widget hold target",timeout=40,all_packages=True)
    x,y=center(widget)
    touch("swipe",x,y,x,y,900)
    wait_for("Widget options")
    tap("Move to another page")
    wait_for("Move widget to page")
    page_choices=[n for n in tree() if n.get("text") and n.get("text") not in ("Move widget to page","Close")]
    assert len(page_choices)==1,"Expected one available destination page"
    touch("tap",*center(page_choices[0]))
    wait_for("Page 2 of 2","content-desc")
    moved=widget_ids()
    assert list(moved.values())==list(bound.values()) and set(moved)!=set(bound),"Widget page move changed or lost ID"
    widget=wait_for("QA widget hold target",timeout=40,all_packages=True)
    x,y=center(widget)
    touch("swipe",x,y,x,y,900)
    wait_for("Widget options")
    tap("Move to another page")
    wait_for("Move widget to page")
    page_choices=[n for n in tree() if n.get("text") and n.get("text") not in ("Move widget to page","Close")]
    assert len(page_choices)==1,"Expected one available return page"
    touch("tap",*center(page_choices[0]))
    wait_for("Page 1 of 2","content-desc")
    assert list(widget_ids().values())==list(bound.values()),"Widget return changed host ID"
    bound=widget_ids()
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

def exercise_own_widgets():
    """The two widgets this app adds to the phone's widget list, shown by the test app at the sizes of the approved drawings."""
    qa=PKG+".qa";board=qa+"/.WidgetBoardActivity";fixture="AAA Launcher QA"
    def resumed():
        m=re.search(r"topResumedActivity=ActivityRecord\{\S+ u\d+ (\S+)",run("shell","dumpsys","activity","activities"));return m.group(1) if m else ""
    def show(spec):
        run("shell","am","force-stop",qa);run("shell","am","start","-W","-n",board,"--es","widgets","'"+spec+"'")
    def on_board(label,key="text"):
        # Android names the widget's own app, not the app that shows it, so the open screen is what proves where it is.
        node=wait_for(label,key,timeout=45,all_packages=True);assert "WidgetBoardActivity" in resumed(),"Not on the widget board: "+label+" / "+resumed()
        return node
    listed=run("shell","dumpsys","appwidget")
    names=set(re.findall(re.escape(PKG)+r"/(?:"+re.escape(PKG)+r")?\.(\w+)",listed))&{"GlanceWidget","FavoritesWidget"}
    assert names=={"GlanceWidget","FavoritesWidget"},"The phone does not list both widgets: "+str(names)
    run("shell","appwidget","grantbind","--package",qa,"--user","0")
    try:
        # Empty first: it leads to the list where favorites are chosen.
        show("favorites:342x164,glance:342x164,glance:164x164,glance:342x72")
        on_board("No favorites yet");battery=[n for n in tree(True) if re.fullmatch(r"(Battery \d+%|Alarm .+|Sun(rise|set) .+)",n.get("text") or "")]
        assert battery,"Glance does not say what comes next"
        touch("tap",*center(on_board("Choose apps")));wait_for("Choose the apps you open most.");tap(fixture);wait_for("1 chosen · shown in the app drawer and in the Favorites widget");tap("Done")
        assert fixture.replace(" ","") and "favorites" in run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml")
        show("favorites:342x164,favorites:164x164,favorites:342x72")
        node=on_board("Open "+fixture,"content-desc");assert not any(n.get("text")=="No favorites yet" for n in tree(True)),"The widget still looks empty"
        touch("tap",*center(node));deadline=time.monotonic()+20
        while time.monotonic()<deadline and "FixtureActivity" not in resumed():time.sleep(.4)
        assert "FixtureActivity" in resumed(),"The favorite did not open: "+resumed()
        # Nobody else may use the screenless opener.
        refused=subprocess.run(adb+["shell","am","start","-n",PKG+"/.WidgetLaunchActivity"],capture_output=True,text=True);assert "Permission Denial" in refused.stdout+refused.stderr or "not exported" in refused.stdout+refused.stderr,"The opener is reachable from outside"
        print("PASS own Glance and Favorites widgets: listed, empty state, choosing, opening and a closed door for other apps",flush=True)
    finally:
        run("shell","am","force-stop",qa);run("shell","input","keyevent","HOME")

def exercise_photo():
    """An own photo is moved and zoomed on Home, saved only when used, and shown exactly there."""
    import zlib
    def chunk(kind,data):return struct.pack(">I",len(data))+kind+data+struct.pack(">I",zlib.crc32(kind+data))
    w,h=600,1200;red,green,blue,yellow=b"\xc8\x1e\x1e",b"\x1e\xa0\x32",b"\x1e\x3c\xc8",b"\xd2\xb4\x1e"
    rows=(b"\0"+red*(w//2)+green*(w//2))*(h//2)+(b"\0"+blue*(w//2)+yellow*(w//2))*(h//2)
    png=b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",w,h,8,2,0,0,0))+chunk(b"IDAT",zlib.compress(rows))+chunk(b"IEND",b"")
    def store(name,data):
        import tempfile
        with tempfile.NamedTemporaryFile() as f:
            f.write(data);f.flush();there="/data/local/tmp/launcher-photo-"+uuid.uuid4().hex
            run("push",f.name,there);run("shell","chmod","644",there)
            try:run("shell","run-as",PKG,"cp",there,name)
            finally:run("shell","rm","-f",there)
    run("shell","am","force-stop",PKG)
    root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
    for n in [n for n in root if n.get("name") in ("wallpaper","wallpaper_place","wallpaper_dim")]:root.remove(n)
    ET.SubElement(root,"string",name="wallpaper").text="photo"
    store("files/wallpaper-personal.jpg",png);store("shared_prefs/local_home.xml",ET.tostring(root,encoding="utf-8",xml_declaration=True))
    run("shell","am","start","-W","-n",PKG+"/.HomeActivity");x,y=center(wait_for("Home workspace","content-desc",timeout=45))
    touch("swipe",x,y,x,y,900);wait_for("Home Editor");tap("Wallpapers");wait_for("Your photo · in use");tap("Adjust")
    wait_for("Place your photo");photo=wait_for("Your photo","content-desc");l,t,r,b=bounds(photo)
    assert not any(n.get("content-desc")=="Home workspace" for n in tree()),"Home can still be used below the photo screen"
    # Leaving without using it changes nothing.
    tap("Zoom in","content-desc");tap("Cancel");wait_for("Your photo · in use");assert "wallpaper_place" not in prefs_now(),"Cancel saved a position"
    tap("Adjust");wait_for("Place your photo")
    for _ in range(4):tap("Zoom in","content-desc")
    for _ in range(4):touch("swipe",l+(r-l)//5,t+(b-t)//6,l+(r-l)*9//10,t+(b-t)*11//20,350)
    wait_for("Place your photo");tap("Use on Home");wait_for("Home workspace","content-desc")
    deadline=time.monotonic()+10
    while time.monotonic()<deadline and "wallpaper_place" not in prefs_now():time.sleep(.3)
    zoom,px,py=(float(v) for v in prefs_now().get("wallpaper_place","1,0,0").split(","));assert zoom>2 and px<-.95 and py<-.95,"Unexpected position: "+str((zoom,px,py))
    time.sleep(2);raw=subprocess.check_output(adb+["exec-out","screencap"],timeout=35);sw,sh,_=struct.unpack_from("<III",raw);offset=len(raw)-sw*sh*4
    for fx,fy in ((.02,.40),(.98,.40),(.02,.62)):
        i=offset+(int(sh*fy)*sw+int(sw*fx))*4;c=raw[i:i+3];assert c[0]>c[1]*2 and c[0]>c[2]*2,"Home does not show the chosen corner: "+str((fx,fy,tuple(c)))
    left=run("exec-out","run-as",PKG,"ls","files");assert "new-wallpaper" not in left,"An unused photo was kept"
    print("PASS own photo: moved, zoomed, cancelled without a trace and shown exactly as placed",flush=True)

def exercise_added_icons():
    """Another app asks for an icon: nothing without Add, then it opens, follows its app and leaves without a trace."""
    fixture=PKG+".qa/.FixtureActivity"
    def ask(what):run("shell","am","start","-W","--activity-clear-task","-n",fixture,"--es","pin_action",what)
    def home():run("shell","input","keyevent","HOME");wait_for("Home workspace","content-desc",timeout=45)
    def wait_saved(check,message):
        deadline=time.monotonic()+20
        while time.monotonic()<deadline:
            if check(prefs_now()):return
            time.sleep(.4)
        raise AssertionError(message)
    run("shell","cmd","package","set-home-activity",PKG+"/.HomeActivity");home()
    def pages(p):return {k:v for k,v in p.items() if k=="home" or k.startswith("home_page_") and k[-1].isdigit()}
    def pinned(p):return any("/pin$" in v for v in pages(p).values())
    before=pages(prefs_now());mode=prefs_now().get("home_mode")
    ask("ask");wait_for("Add to Home?");wait_for("QA Recipes");wait_for("Asked by AAA Launcher QA");tap("Cancel");time.sleep(2)
    assert "pinned_shortcuts" not in prefs_now() and pages(prefs_now())==before,"Cancel added something"
    ask("ask");wait_for("Add to Home?");tap("Add");wait_saved(pinned,"The icon was not saved on Home")
    now=pages(prefs_now());assert all(now.get(k,"").startswith(v) for k,v in before.items()),"Adding an icon changed other icons"
    home();tap("QA Recipes","content-desc");wait_for("Opened by the QA shortcut",all_packages=True)
    ask("ask");wait_for("It is already on your Home.");tap("Close")
    ask("rename");home();wait_for("QA Dinner","content-desc")
    run("shell","am","force-stop",PKG);home();wait_for("QA Dinner","content-desc")
    ask("disable");home();time.sleep(2);tap("QA Dinner","content-desc");time.sleep(3)
    wait_for("Home workspace","content-desc");assert not any(n.get("text")=="Opened by the QA shortcut" for n in tree(True)),"A shortcut that its app turned off was opened"
    ask("enable");home();time.sleep(2)
    x,y=center(wait_for("QA Dinner","content-desc"));touch("swipe",x,y,x,y,900);wait_for("Move shortcut")
    assert not any(n.get("text") in ("Personalize app","Hide from drawer","Add to favorites","Lock") for n in tree()),"The menu offers app actions for a shortcut"
    tap("Remove from page");wait_saved(lambda p:not pinned(p),"The icon was not removed");assert prefs_now().get("home_mode")==mode,"Removing an added icon ended the ranking"
    run("shell","am","force-stop",PKG);home();wait_saved(lambda p:"pinned_shortcuts" not in p,"A removed icon left its record")
    assert ".png" not in run("shell","run-as",PKG,"ls","-R","files"),"A removed icon left its picture"
    # The screen is open to every app, so a start without a real request must do nothing.
    run("shell","am","start","-W","-n",PKG+"/.PinRequestActivity","-a","android.content.pm.action.CONFIRM_PIN_SHORTCUT");time.sleep(2)
    assert not any(n.get("text")=="Add" for n in tree()) and "pinned_shortcuts" not in prefs_now(),"A start without a request was accepted"
    print("PASS icons from other apps: asked, cancelled, added, opened, renamed, turned off and removed without a trace",flush=True)

if args.focused=="widgets":
    recommended_setup()
    exercise_centered_defaults()
    exercise_widgets()
    exercise_own_widgets()
    exercise_photo()
    exercise_added_icons()
    print("PASS focused widget acceptance",flush=True)
    raise SystemExit(0)
if args.focused=="setup":
    exercise_setup()
    exercise_tips()
    exercise_reset()
    exercise_start_guard()
    exercise_look()
    print("PASS focused onboarding acceptance",flush=True)
    raise SystemExit(0)
if args.focused in ("reset","look"):
    recommended_setup()
    if args.focused=="reset":exercise_reset();exercise_start_guard()
    else:exercise_look()
    raise SystemExit(0)
if args.focused=="interactions":
    recommended_setup()
    exercise_centered_defaults()
    exercise_default_home_items()
    exercise_local_file_search()
    exercise_interactions()
    exercise_ranking_exit()
    print("PASS focused interaction acceptance",flush=True)
    raise SystemExit(0)
if args.focused=="profiles":
    recommended_setup()
    exercise_centered_defaults()
    exercise_profiles(required=True)
    exercise_work_home()
    print("PASS focused work-profile acceptance",flush=True)
    raise SystemExit(0)
recommended_setup()
exercise_centered_defaults()
print("PASS first-launch review and optional default action",flush=True)
# The full visual-evidence gate requires both folder modes as well as the
# independent user-created folder. Keep the default Home fixture intact.
exercise_default_home_items(remove_defaults=False)
# The fresh setup must persist the new light recommendation.
def theme_pref():
    root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
    return next((n.get("value") for n in root if n.get("name")=="light_drawer"),None)
def wait_theme(expected):
    deadline=time.monotonic()+10
    while time.monotonic()<deadline:
        if theme_pref()==expected:return
        time.sleep(.25)
    raise AssertionError("Theme preference did not persist: expected "+expected+", got "+str(theme_pref()))

wait_theme("true")
print("PASS fresh light theme preference",flush=True)
def leave_search_for_settings():
    """Search has no settings button, and settings never open behind it."""
    tap("Close Universal Search","content-desc");wait_for("Page 1 of 2","content-desc")
    swipe_workspace("up");wait_drawer();drawer_settings()
def search_choice(label):
    """Choices are one row that scrolls sideways."""
    width=bounds(wait_for("Universal Search query","content-desc"));y=center(wait_for("All"))[1]
    for _ in range(6):
        found=[n for n in tree() if n.get("text")==label and abs(center(n)[1]-y)<12 and bounds(n)[2]-bounds(n)[0]>40]
        if found:touch("tap",*center(found[0]));return
        touch("swipe",width[2]-20,y,width[0]+20,y,400);time.sleep(.6)
    raise AssertionError("Search choice not reachable: "+label)
def return_to_search(query=None):
    # Back leads to where settings were opened: the drawer, or Home when a search result opened them.
    leave_settings()
    deadline=time.monotonic()+25
    while time.monotonic()<deadline and not any(n.get("content-desc") in ("Drawer search query","Page 1 of 2") for n in tree()):time.sleep(.3)
    if in_drawer(tree()):touch("keyevent","KEYCODE_BACK")
    wait_for("Page 1 of 2","content-desc")
    swipe_workspace("down")
    if query is not None:enter_fresh_search_query(query)
swipe_workspace("down")
wait_for("Universal Search query","content-desc")
wait_for("Frequent")
wait_for("Recent")
wait_for("New/Updated")
assert not any(n.get("text") in ("Pull-down · On-device","Installed or updated · other profiles use available install dates","Optional AI","Off · local search only") for n in tree()),"Retired search labels remain"
tap("Frequent")
wait_for("Apps appear here after you launch them")
tap("Recent")
wait_for("Apps appear here after you launch them")
tap("New/Updated")
# The header settings affordance remains reachable; AI configuration is never
# a persistent row in the app-first result panel, including with the IME open.
def assert_search_has_no_ai_footer():
    nodes=tree()
    assert not any(n.get("text") in ("AI Support","Enable","Configure","Configure AI Support") for n in nodes),"AI configuration leaked into search results"
    query_bounds=bounds(wait_for("Universal Search query","content-desc"))
    assert not any(n.get("content-desc")=="Universal Search Settings" for n in nodes),"Retired settings button remains in the search bar"
    for label in ("Close Universal Search",):
        action=bounds(wait_for(label,"content-desc"))
        assert query_bounds[0]<=action[0]<action[2]<=query_bounds[2] and query_bounds[1]<=action[1]<action[3]<=query_bounds[3],"Search action outside query bar: "+label
assert_search_has_no_ai_footer()
enter_fresh_search_query("AAA")
result=bounds(wait_for("AAA Launcher QA, Personal profile","content-desc"))
query_box=bounds(wait_for("Universal Search query","content-desc"))
assert result[1]>=query_box[3],"Search result overlaps query"
# On the standard fixture viewport, both typed-search actions share one row.
category_bounds=bounds(wait_for("All"))
files_bounds=bounds(wait_for("Search local files","content-desc"))
assert category_bounds[2]<=files_bounds[0] or files_bounds[2]<=category_bounds[0],"Search toolbar actions overlap horizontally"
assert max(category_bounds[1],files_bounds[1])<min(category_bounds[3],files_bounds[3]),"Search toolbar should share a row at fixture width"
assert result[1]>=max(category_bounds[3],files_bounds[3]),"Search result overlaps toolbar"
print("PASS consolidated typed search toolbar",flush=True)
assert_search_has_no_ai_footer()
density=int(re.findall(r"\d+",run("shell","wm","density"))[-1])/160
# Without a connected server the fallback is offered, and nothing opens until it is tapped.
fallback=bounds(wait_for("Search Startpage"))
assert fallback[1]>=result[3],"Web action overlaps results"
leave_search_for_settings()
settings_item("Search presentation",click=False)
capture_visual("search-settings-light")
settings_item("GoreeCloud Search server")
wait_for("GoreeCloud Search server")
tap("Your server HTTPS address")
touch("text","https://search.example")
tap("Save server")
wait_for("Launcher Settings")
return_to_search("AAA")
result=bounds(wait_for("AAA Launcher QA, Personal profile","content-desc"))
web_row=bounds(wait_for("Search GoreeCloud Search"))
assert not any(n.get("text")=="Search Startpage" for n in tree()),"Fallback offered beside the connected server"
assert web_row[1]>=result[3],"Web action overlaps results"
assert web_row[1]-result[3]<=int(40*density),"Unnecessary blank space around web action"
tap("Apps")
wait_for("AAA Launcher QA, Personal profile","content-desc")
assert not any(n.get("text")=="Search GoreeCloud Search" for n in tree()),"App-only filter exposed browser action"
tap("All")
wait_for("Search GoreeCloud Search")
# Turning web search off removes every web action.
leave_search_for_settings()
settings_item("Web search")
return_to_search("AAA")
wait_for("AAA Launcher QA, Personal profile","content-desc")
assert not any((n.get("text") or "").startswith(("Search GoreeCloud Search","Search Startpage")) for n in tree()),"Disabled web search still offered"
# Never activate the browser action against a real server in the fixture.
leave_search_for_settings()
settings_item("Web search")
settings_item("GoreeCloud Search server")
tap("Clear server")
wait_for("Launcher Settings")
return_to_search("AAA")
wait_for("AAA Launcher QA, Personal profile","content-desc")
wait_for("Search Startpage")

def clear_universal_search():
    tap("Clear search","content-desc")
    # Wait for the visible Clear action to disappear and actual input focus.
    # No additional tap, retry of text injection, or arbitrary delay.
    wait_search_input(cleared=True)

clear_universal_search()
print("PASS compact search tabs, category filtering, default-enabled local suggestions and profile-aware tile",flush=True)
touch("text",shlex.quote("2+3*4"))
wait_search_input(expected="2+3*4")
wait_for("14")
clear_universal_search()
touch("text","1%skm%sto%sm")
wait_search_input(expected="1 km to m")
wait_for("1000 m")
wait_for("Instant result · Conversion")
wait_for("Copy")
leave_search_for_settings()
settings_item("Search unit conversions")
return_to_search("1 km to m")
assert not any(n.get("text")=="1000 m" for n in tree()),"Disabled conversions still rendered"
leave_search_for_settings()
settings_item("Search unit conversions")
return_to_search("1 km to m")
wait_for("1000 m")
clear_universal_search()
# A launcher setting is found by name; its switch works in the results and settings open readable, not behind a blur.
touch("text","icon%slab")
wait_search_input(expected="icon lab")
wait_for("Launcher · Appearance");labels_before=prefs_now().get("labels","true");tap("Icon labels")
deadline=time.monotonic()+10
while prefs_now().get("labels","true")==labels_before and time.monotonic()<deadline:time.sleep(.3)
assert prefs_now().get("labels","true")!=labels_before,"Switch in search results did not work"
tap("Icon labels")
clear_universal_search()
touch("text","icon%smas")
wait_search_input(expected="icon mas")
tap("Icon masking");wait_for("Launcher Settings");wait_for("1 matching setting")
assert not any(n.get("content-desc")=="Universal Search query" for n in tree()),"Search stayed open over settings"
tap("Clear settings search","content-desc")
return_to_search("wifi")
wait_for("Wi-Fi settings")
tap("Close Universal Search","content-desc")
wait_for("Page 1 of 2","content-desc")
print("PASS home-only swipe-down Universal Search, calculator, device actions and return to home",flush=True)
swipe_workspace("left")
wait_for("Page 2 of 2","content-desc")
swipe_workspace("right")
wait_for("Page 1 of 2","content-desc")
# Verify both wrap edges, not just ordinary adjacent transitions.
swipe_workspace("right")
wait_for("Page 2 of 2","content-desc")
swipe_workspace("right")
wait_for("Page 1 of 2","content-desc")
swipe_workspace("left")
wait_for("Page 2 of 2","content-desc")
swipe_workspace("left")
wait_for("Page 1 of 2","content-desc")
print("PASS horizontal home transitions and bidirectional wrap",flush=True)
def selected_editor_preview(index=None):
    deadline=time.monotonic()+15
    while time.monotonic()<deadline:
        nodes=tree()
        preview=active_editor_preview(nodes,index)
        if preview is not None:return preview
        time.sleep(.35)
    print("Editor preview diagnostic:",[(n.get("content-desc"),n.get("text"),n.get("selected"),n.get("enabled"),n.get("bounds")) for n in nodes if "Home preview" in n.get("content-desc","") or n.get("content-desc") in ("Delete page","Home Editor page indicators")],flush=True)
    raise AssertionError(f"Active editor preview not identified: {index}")

def open_editor():
    x,y=center(wait_for("Home workspace","content-desc"))
    touch("swipe",x,y,x,y,800)
    wait_for("Home Editor")
    plus=bounds(wait_for("Add page","content-desc"))
    footer=[bounds(wait_for(label)) for label in ("Wallpapers","Widgets","Settings")]
    assert all(a[0]<b[0] for a,b in zip(footer,footer[1:])),"Editor footer order is incorrect"
    assert plus[3]<min(b[1] for b in footer),"Add page not above editor footer"
    dots=bounds(wait_for("Home Editor page indicators","content-desc"))
    preview=bounds(selected_editor_preview())
    trash=bounds(wait_for("Delete page","content-desc"))
    assert preview[0]<=trash[0]<trash[2]<=preview[2] and preview[1]<=trash[1]<trash[3]<=preview[3],"Delete action must be inside preview"
    assert dots[1]>=preview[3],"Indicators must be below preview"
    assert not any(n.get("text") in ("Page 1 of 2","Tap preview to open") or n.get("content-desc") in ("Move page left","Move page right") for n in tree()),"Retired editor footer remains"
    assert max(b[1] for b in footer)-min(b[1] for b in footer)<=8,"Editor footer labels not aligned"
def assert_clean_home():
    wait_for("Page 1 of 2","content-desc")
    assert not any(n.get("text") in ("Done","Folder","Delete empty","Editing recommendations switches to Manual") for n in tree()), "Legacy editing toolbar visible on normal home"
    assert not any(n.get("content-desc")=="Editing actions" for n in tree())
open_editor()
def editor_swipe(index,direction):
    x1,y1,x2,y2=bounds(wait_for(f"Home preview {index}","content-desc"))
    y=(y1+y2)//2
    a,b=(x2-16,x1+16) if direction=="left" else (x1+16,x2-16)
    touch("swipe",a,y,b,y,350)
selected_editor_preview(1)
editor_swipe(1,"left");selected_editor_preview(2)
editor_swipe(2,"right");selected_editor_preview(1)
tap("Home preview 1","content-desc")
assert_clean_home()
open_editor()
tap("Edit shortcuts","content-desc")
wait_for("Edit Mode")
wait_for("Done")
tap("Done")
assert_clean_home()
open_editor()
tap("Edit shortcuts","content-desc")
wait_for("Edit Mode")
wait_for("Done")
touch("keyevent","KEYCODE_BACK")
assert_clean_home()
print("PASS explicit edit mode; preview, Done and Back return to clean home",flush=True)
open_editor()
tap("Wallpapers")
wait_for("10 originals")
wait_for("Your photo");wait_for("Android wallpaper");wait_for("Golden Hour · in use")
wait_for("Shoreline")
assert not any(n.get("text")=="Clay Steps" for n in tree()),"Personal offers a Work design"
if args.visual_evidence is not None:
    wait_for("Shoreline","content-desc")
    capture_visual("wallpaper-collection")
tap("Shoreline")
wait_for("Use on Home")
if args.visual_evidence is not None:
    wait_for("Shoreline","content-desc")
    capture_visual("wallpaper-preview")
tap("Choose another")
wait_for("Golden Hour · in use")
tap("Back","content-desc")
wait_for("Home Editor")
tap("Close Home Editor","content-desc")
assert_clean_home()
print("PASS separate wallpaper set and explicit preview without application",flush=True)

swipe_workspace("up")
wait_drawer()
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
wait_for("Close app shortcuts","content-desc")
tap("Close app shortcuts","content-desc")
wait_drawer()
print("PASS drawer app context menu",flush=True)
# Compare the actual uniquely-colored rendered icon, not just the tile's bounds.
def fixture_icon_pixels(node):
    left,top,right,bottom=bounds(node)
    raw=subprocess.check_output(adb+["exec-out","screencap"],timeout=35)
    w,h,fmt=struct.unpack_from("<III",raw)
    assert fmt in (1,2) and 0<w<=4096 and 0<h<=4096,"Unexpected emulator screenshot format"
    offset=len(raw)-w*h*4
    assert offset in (12,16),"Unexpected screenshot stride or header"
    xs=[];ys=[]
    for y in range(max(0,top),min(h,bottom)):
        row=offset+y*w*4
        for x in range(max(0,left),min(w,right)):
            i=row+x*4
            r,g,b=raw[i:i+3]
            if r>=210 and g<=65 and 105<=b<=190:
                xs.append(x);ys.append(y)
    assert len(xs)>100,"QA fixture icon color not detected"
    return max(xs)-min(xs)+1,max(ys)-min(ys)+1
fixture_key="content-desc" if fixture.get("content-desc")=="AAA Launcher QA" else "text"
def keyboard_shown():
    return re.search(r"(?:mInputShown|mIsInputViewShown|isInputViewShown)=true",run("shell","dumpsys","input_method")) is not None
def close_keyboard():
    """The first Back belongs to the keyboard. The drawer stays."""
    if not keyboard_shown():return
    touch("keyevent","KEYCODE_BACK");deadline=time.monotonic()+15
    while keyboard_shown() and time.monotonic()<deadline:time.sleep(.25)
    assert not keyboard_shown(),"Keyboard did not close";wait_drawer()
wait_for("Search apps");assert not keyboard_shown(),"The keyboard opened with the drawer"
before=fixture_icon_pixels(wait_for("AAA Launcher QA",fixture_key))
tap("Drawer search query","content-desc")
touch("text","AAA")
fixture_after=wait_for("AAA Launcher QA",fixture_key)
assert keyboard_shown(),"Keyboard not shown"
capture_visual("drawer-search")
after=fixture_icon_pixels(fixture_after)
density=int(re.findall(r"density:\s*(\d+)",run("shell","wm","density"))[-1])
assert min(before)>=int(36*density/160),"QA icon was undersized before search"
assert all(abs(a-b)<=3 for a,b in zip(before,after)),f"Rendered icon shrank: {before} -> {after}"
print(f"PASS actual rendered drawer icon unchanged with keyboard: {before} -> {after}",flush=True)
tap("Clear search","content-desc")
touch("text",shlex.quote("2+3*4"))
wait_for("No matching apps")
assert not any(n.get("text") in ("Instant result · Calculator","14","Device actions","Universal Search") for n in tree()),"Universal Search leaked into app drawer"
tap("Clear search","content-desc");wait_for("Search apps")
close_keyboard()
print("PASS drawer filters apps only; no calculator or Universal Search",flush=True)
if not any(n.get("content-desc")=="Page 1 of 2" for n in tree()):
    touch("keyevent","KEYCODE_BACK")
wait_for("Page 1 of 2","content-desc")
swipe_workspace("up")
title=wait_drawer()
assert not any(n.get("text") in ("All apps","All profiles") for n in tree()),"Filters are shown before anyone asked for them"
assert bounds(title)[2]<=bounds(wait_for("Sort","content-desc"))[0]<bounds(wait_for("Filter","content-desc"))[0],"Sort and filter are not inside the search bar"
drawer_fixture=next(n for n in tree() if n.get("content-desc")=="AAA Launcher QA" or n.get("text")=="AAA Launcher QA")
assert bounds(title)[3]<=bounds(drawer_fixture)[1],"The search bar must stand above the apps"
capture_visual("drawer")
tap("Sort","content-desc");wait_for("Most recent");capture_visual("drawer-sort");tap("Sort","content-desc")
# Favorites narrow the list and the bar says so; choosing all apps brings everything back.
drawer_filter("Favorites",also=("All apps","Launcher Settings"));wait_for("No matching favorites. Long-press an app to add it.")
tap("Filter","content-desc");wait_for("Launcher Settings");capture_visual("drawer-filter");tap("Filter","content-desc")
drawer_filter("All apps");wait_for("AAA Launcher QA",fixture_key)
print("PASS search bar with sort and filter",flush=True)
x,y=center(title)
touch("swipe",x,y,x,y+350,400)
wait_for("Page 1 of 2","content-desc")
exercise_widgets()
print("PASS repeated drawer open/close and unchanged default",flush=True)

# Configure presentation only; all modes must open via home swipe-down.

def open_settings():
    swipe_workspace("up")
    wait_drawer()
    drawer_settings()

def back_to_home():
    leave_settings()
    wait_drawer()
    touch("keyevent","KEYCODE_BACK")
    wait_for("Page 1 of 2","content-desc")

open_settings()
capture_visual("launcher-settings-light")
# Verify direct grouped rows and global search without a category landing page.
assert not any(n.get("text")=="All settings" for n in tree()),"Duplicate settings route remains"
tap("Search settings")
touch("text","folder");wait_for("Folder appearance");wait_for("Folder window")
capture_visual("settings-category")
tap("Clear settings search","content-desc");wait_for("Getting started")
tap("Search settings")
touch("text","dark%smode");wait_for("Launcher theme")
tap("Clear settings search","content-desc");wait_for("Getting started")
# Detailed settings are reachable directly from the unified list.
settings_item("Launcher theme",click=False)
settings_item("Light",click=False)
settings_item("Launcher theme")
wait_theme("false")
settings_item("Dark",click=False)
back_to_home()
# Verify persistence after a real process restart, not just recomposition.
run("shell","am","force-stop",PKG)
run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
wait_for("Page 1 of 2","content-desc")
open_settings()
capture_visual("launcher-settings-dark")
settings_item("Launcher theme",click=False)
settings_item("Dark",click=False)
wait_theme("false")
settings_item("Launcher theme")
wait_theme("true")
settings_item("Light",click=False)
back_to_home()
print("PASS launcher theme can switch and persist both choices",flush=True)
open_settings()
settings_item("Search presentation")
tap("Windowed")
back_to_home()
swipe_workspace("down")
wait_for("Universal Search query","content-desc")
enter_fresh_search_query("2+3*4")
wait_for("14")
tap("Close Universal Search","content-desc")
wait_for("Page 1 of 2","content-desc")
swipe_workspace("down")
wait_for("Universal Search query","content-desc")
assert not any(n.get("text")=="14" for n in tree()),"Search query survived close"
tap("Close Universal Search","content-desc")
open_settings()
settings_item("Search presentation")
tap("Immersive")
back_to_home()
swipe_workspace("down")
wait_for("Universal Search query","content-desc")
enter_fresh_search_query("wifi")
wait_for("Wi-Fi settings")
tap("Close Universal Search","content-desc")
wait_for("Page 1 of 2","content-desc")
assert home()==original
print("PASS windowed and immersive via home swipe-down only, fresh query on reopen",flush=True)
swipe_workspace("up")
wait_drawer()
wait_for("Search apps");assert not any(n.get("content-desc")=="Clear search" for n in tree()),"Drawer search should reset when reopened"
tap("Drawer search query","content-desc")
touch("text","AAA")
wait_for("AAA Launcher QA",fixture_key)
assert not any(n.get("content-desc")=="Universal Search query" for n in tree()),"Selected presentation changed drawer search"
close_keyboard()
touch("keyevent","KEYCODE_BACK")
wait_for("Page 1 of 2","content-desc")
print("PASS immersive preference cannot activate Universal Search from drawer",flush=True)

# Continuous native touch sequence: the drawer must disappear while the finger
# remains down and the shortcut must be stored at a real, sparse home grid cell.
def layout_state():
    data=run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml")
    return {n.get("name"):n.text or "" for n in ET.fromstring(data)}
def fixture_positions():
    state=layout_state()
    items=state.get("home_page_1","").splitlines()
    positions=state.get("home_slots_1","").split(",")
    assert len(items)==len(positions),"Sparse placement not persisted"
    return {k:int(pos) for k,pos in zip(items,positions)}
swipe_workspace("left")
wait_for("Page 2 of 2","content-desc")
before=layout_state()
assert not before.get("home_page_1"),"Fresh second page must be empty"
x1,y1,x2,y2=bounds(wait_for("Home workspace","content-desc"))
target=(x1+(x2-x1)//5,y2-min(110,(y2-y1)//4))
swipe_workspace("up")
wait_drawer()
source=center(wait_for("AAA Launcher QA",fixture_key))
touch("draganddrop",*source,*target,1800)
wait_for("Page 2 of 2","content-desc")
n=wait_for("AAA Launcher QA",fixture_key)
positions=fixture_positions()
key=next(k for k in positions if k.startswith("com.goreecloud.launcher.qa/"))
old_position=positions[key]
assert not any(n.get("text")=="Drag-and-Drop Mode" for n in tree()),"Drag indicator stayed after release"
# Place the same icon into a different visible empty cell of this page.
x,y=center(n)
target_x=x2-(x2-x1)//8 if x < (x1+x2)//2 else x1+(x2-x1)//8
touch("draganddrop",x,y,target_x,y,1600)
wait_for("AAA Launcher QA",fixture_key)
assert fixture_positions()[key]!=old_position,"Home shortcut did not move to a different cell"
assert len(fixture_positions())==1,"Shortcut duplicated during move"
print("PASS continuous drawer-to-home drag, sparse cell movement and clean drag exit",flush=True)
# Verify the real home context menu retains its anchor through release and scrolling.
n=wait_for("AAA Launcher QA",fixture_key);x,y=center(n)
hold=subprocess.Popen(adb+["shell","input","swipe",str(x),str(y),str(x),str(y),"10000"],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
try:
    before_header=bounds(wait_for("Close app shortcuts","content-desc",timeout=8))
    assert hold.poll() is None,"Home menu did not appear during hold"
finally:
    hold.wait(timeout=15)
header=bounds(wait_for("Close app shortcuts","content-desc"))
if args.shortcut_evidence is not None:
    args.shortcut_evidence.mkdir(mode=0o700)
shortcut_evidence("released")
capture_visual("app-menu")
assert all(abs(a-b)<=3 for a,b in zip(before_header,header)),f"Home menu jumped on release {before_header} -> {header}"
actions=wait_for("App shortcut actions","content-desc")
x1,y1,x2,y2=bounds(actions)
for index in range(4):
    if any(n.get("text")=="App info" for n in tree()):break
    touch("swipe",(x1+x2)//2,y2-15,(x1+x2)//2,y1+15,400)
    shortcut_evidence(f"up-{index+1}")
wait_for("App info")
after_up=bounds(wait_for("Close app shortcuts","content-desc"))
assert after_up==header,f"Home menu header moved while scrolling {header} -> {after_up}"
for index in range(4):
    if any(n.get("text")=="Remove from page" for n in tree()):break
    touch("swipe",(x1+x2)//2,y1+15,(x1+x2)//2,y2-15,400)
    shortcut_evidence(f"down-{index+1}")
after_down=bounds(wait_for("Close app shortcuts","content-desc"))
assert after_down==header,f"Home menu header moved returning to first actions {header} -> {after_down}"
print("PASS home stationary hold, release and scroll-stable header",flush=True)
# Remove only the disposable fixture from page 2 before remaining tests.
tap("Remove from page")
wait_for("Page 2 of 2","content-desc")
assert not layout_state().get("home_page_1")
swipe_workspace("right")
wait_for("Page 1 of 2","content-desc")

# Lock/unlock uses only a disposable fixture and synthetic PIN.
def fixture_menu():
    n=wait_for("AAA Launcher QA",fixture_key)
    x,y=center(n)
    touch("swipe",x,y,x,y,800)
    wait_for("Close app shortcuts","content-desc")

# Dock pages are off by default. Turn them on so an extra pin has somewhere to go.
assert not any((n.get("content-desc") or "").startswith("Dock page ") for n in tree()),"Dock pages on by default"
open_settings()
settings_item("Dock pages")
tap("2 pages")
back_to_home()
wait_for("Dock page 1 of 2","content-desc")
swipe_workspace("up")
wait_drawer()
fixture_menu()
tap("Lock")
wait_for("Lock app")
tap("PIN")
touch("text","2718")
tap("Confirm PIN")
touch("text","2718")
tap("Lock")
wait_drawer()
tap("AAA Launcher QA",fixture_key)
wait_for("Enter app PIN")
tap("PIN")
touch("text","1111")
tap("Open")
wait_for("PIN incorrect or secure storage unavailable.")
tap("Cancel")
fixture_menu()
tap("Unlock")
wait_for("Unlock app")
tap("PIN")
touch("text","2718")
tap("Unlock")
wait_drawer()
fixture_menu()
wait_for("Lock")
tap("Move app")
tap("Dock")
wait_for("Page 1 of 2","content-desc")
# The fixture is now in the expanded dock; read only the synthetic emulator layout.

assert any(k.startswith("com.goreecloud.launcher.qa/") for k in dock_keys()),"Fixture not pinned"
print("PASS launcher PIN lock, incorrect PIN rejection, unlock and move-to-dock",flush=True)
before_pins=dock_keys()
for capacity in (4,6,5):
    open_settings()
    settings_item("Dock apps per page")
    tap(str(capacity)+" apps")
    back_to_home()
    root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
    assert next(n.get("value") for n in root if n.get("name")=="dock_slots")==str(capacity)
    assert dock_keys()==before_pins,"Changing dock capacity changed pinned apps"
print("PASS all dock capacities persist and retain pinned apps",flush=True)
open_settings()
tap("Search settings")
touch("text","dock")
wait_for("Manage dock apps")
assert not any(n.get("text")=="Setup Wizard" for n in tree()),"Unrelated settings remained visible"
tap("Manage dock apps")
wait_for("Save dock")
before_edit=dock_keys()
tap("Unpin AAA Launcher QA","content-desc")
tap("Cancel")
assert dock_keys()==before_edit,"Cancel modified dock pins"
tap("Manage dock apps")
tap("Unpin AAA Launcher QA","content-desc")
tap("Add apps")
tap("Find an app")
touch("text","AAA")
tap("AAA Launcher QA")
tap("Back to pinned apps")
# Re-adding the same last pin yields the same draft; cancel remains safe.
tap("Cancel")
assert dock_keys()==before_edit
def choose_dock_style(label):
    tap("Dock appearance")
    wait_for("Dock style choices","content-desc")
    target="Dock style: "+label
    for attempt in range(12):
        nodes=tree()
        viewport=next((n for n in nodes if n.get("content-desc")=="Dock style choices"),None)
        assert viewport is not None,"Dock style picker closed unexpectedly"
        x1,y1,x2,y2=bounds(viewport)
        for n in nodes:
            if n.get("content-desc")==target:
                x,y=center(n)
                if x1<=x<=x2 and y1+4<y<y2-4:
                    touch("tap",x,y)
                    return
        x=(x1+x2)//2
        margin=max(8,(y2-y1)//6)
        assert y2-y1>2*margin,"Dock style picker viewport too small"
        touch("swipe",x,y2-margin,x,y1+margin,450)
    raise AssertionError("Dock style not reachable: "+label)
choose_dock_style("Transparent")
def wait_dock_style(expected):
    deadline=time.monotonic()+10
    observed=None
    while time.monotonic()<deadline:
        root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
        observed=next((n.text for n in root if n.get("name")=="dock_style"),None)
        if observed==expected:return
        time.sleep(.25)
    raise AssertionError(f"Dock style preference expected {expected}, observed {observed}")
wait_dock_style("transparent")
for label,style in (("Frosted glass","frosted"),("Dark","dark"),("Tinted","tinted"),
                    ("Clear glass","clear_glass"),("Light","light"),("Solid","solid"),("Dark glass","glass")):
    choose_dock_style(label)
    wait_dock_style(style)
    assert dock_keys()==before_edit,"Dock style changed pinned apps"
tap("Clear settings search","content-desc")
back_to_home()
assert dock_keys()==before_edit
print("PASS local settings search, dock draft cancellation, add picker and appearance persistence",flush=True)
open_settings()
settings_item("Dock pages")
tap("Off")
back_to_home()
wait_for("Dock workspace","content-desc")
assert not any((n.get("content-desc") or "").startswith("Dock page ") for n in tree()),"Dock pages remained on"
assert dock_keys()==before_edit,"Turning dock pages off changed saved pins"
open_settings()
settings_item("Dock pages")
tap("3 pages")
back_to_home()
wait_for("Dock page 1 of 3","content-desc")
print("PASS dock pages off by default, retained pins and configured swipeable pages",flush=True)
# The drawer background is a look, never a change of the apps in it.
def drawer_background(label,expected):
    settings_item("Drawer background");tap("Drawer background: "+label,"content-desc")
    deadline=time.monotonic()+10
    while prefs_now().get("drawer_surface")!=expected and time.monotonic()<deadline:time.sleep(.25)
    assert prefs_now().get("drawer_surface")==expected,"Drawer background was not saved: "+label
    wait_for("Launcher Settings")
open_settings();wait_for("Search settings")
for label,expected in (("Blurred","blur"),("Tinted","tinted"),("Dark glass","glass"),("Transparent","transparent"),("Solid","solid")):drawer_background(label,expected)
back_to_home();swipe_workspace("up");wait_drawer();wait_for("AAA Launcher QA",fixture_key);touch("keyevent","KEYCODE_BACK");wait_for("Page 1 of 2","content-desc")
open_settings();drawer_background("Frosted glass","frosted");back_to_home()
print("PASS drawer background styles",flush=True)
# AI stays disabled unless deliberately configured; never use a real API key in CI.
swipe_workspace("down")
enter_fresh_search_query("zzqa-no-app-98765")
wait_for("No matching results")
assert_search_has_no_ai_footer()
leave_search_for_settings()
assert_secure_window(False)
settings_item("Search calculator")
settings_item("Search device actions")
def search_option(key,expected):
    deadline=time.monotonic()+10
    while time.monotonic()<deadline:
        root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
        value=next((n.get("value") for n in root if n.get("name")==key),None)
        if value==expected:return
        time.sleep(.25)
    raise AssertionError("Search preference not persisted: "+key)
search_option("search_calculator_enabled","false")
search_option("search_actions_enabled","false")
return_to_search("2+3*4")
wait_for("No matching results")
clear_universal_search()
touch("text","wifi")
wait_search_input(expected="wifi")
assert not any(n.get("text")=="Wi-Fi settings" for n in tree()),"Disabled device action appeared"
leave_search_for_settings()
settings_item("Search calculator")
settings_item("Search device actions")
search_option("search_calculator_enabled","true")
search_option("search_actions_enabled","true")
settings_item("Configure AI Support")
wait_for("AI Support configuration")
assert_secure_window(True)
settings_item("OpenRouter",click=False)
settings_item("OpenRouter API key",click=False)
settings_item("Remember API key",click=False,key="content-desc")
settings_item("Check key and budget",click=False)
tap("Back")
wait_for("Launcher Settings")
assert_secure_window(False)
return_to_search("wifi")
wait_for("Wi-Fi settings")
assert_search_has_no_ai_footer()
# The physical "acc" query previously clipped the second horizontal action.
clear_universal_search()
touch("text","acc")
wait_search_input(expected="acc")
touch("keyevent","KEYCODE_BACK")
search_choice("Settings")
first=bounds(wait_for("Notification access settings"))
second=bounds(wait_for("Accessibility settings"))
assert first[3]<=second[1],"Device actions must be distinct vertically readable rows"
print("PASS vertically arranged device action results",flush=True)
tap("Close Universal Search","content-desc")
wait_for("Page 1 of 2","content-desc")
print("PASS unified launcher search settings, persisted options, preserved query, optional provider choice without network request",flush=True)

# Verify default-enabled suggestions can be explicitly disabled in dedicated search settings.
open_settings()
settings_item("Search suggestions")
search_option("search_history_enabled","false")
return_to_search()
tap("Frequent")
wait_for("Private suggestions are off")
assert "search_launch_history" not in layout_state(),"Disabled suggestion history retained"
tap("Enable local suggestions")
wait_for("Apps appear here after you launch them")
# Returning from settings does not promise automatic keyboard focus.
tap("Universal Search query","content-desc")
enter_fresh_search_query("AAA")
tap("AAA Launcher QA, Personal profile","content-desc")
wait_for("Disposable launcher test application",all_packages=True)
run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
wait_for("Page 1 of 2","content-desc")
assert "com.goreecloud.launcher.qa/" in layout_state().get("search_launch_history",""),"Approved launch was not recorded"
swipe_workspace("down")
wait_for("AAA Launcher QA, Personal profile","content-desc")
tap("Recent")
wait_for("AAA Launcher QA, Personal profile","content-desc")
tap("Close Universal Search","content-desc")
wait_for("Page 1 of 2","content-desc")
open_settings()
# Scroll until the enabled subtitle is visible before tapping the row;
# the title alone can be visible while the rest of the row is clipped.
settings_item("Frequent and Recent enabled · on-device",click=False)
settings_item("Search suggestions")
settings_item("Frequent and Recent history off",click=False)
def assert_search_history_erased():
    deadline=time.monotonic()+8
    while time.monotonic()<deadline:
        # SharedPreferences booleans are stored in XML value attributes.
        root=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
        consent=next((n.get("value") for n in root if n.get("name")=="search_history_enabled"),None)
        present=any(n.get("name")=="search_launch_history" for n in root)
        if consent=="false" and not present:return
        time.sleep(.25)
    raise AssertionError("Revocation did not persist both disabled consent and erased search history")
assert_search_history_erased()
back_to_home()
swipe_workspace("down")
tap("Frequent")
tap("Enable local suggestions")
wait_for("Apps appear here after you launch them")
assert "search_launch_history" not in layout_state(),"Re-enabling suggestions resurrected history"
tap("Close Universal Search","content-desc")
wait_for("Page 1 of 2","content-desc")
open_settings()
# Scroll until the enabled subtitle is visible before tapping the row;
# the title alone can be visible while the rest of the row is clipped.
settings_item("Frequent and Recent enabled · on-device",click=False)
settings_item("Search suggestions")
settings_item("Frequent and Recent history off",click=False)
assert_search_history_erased()
back_to_home()
print("PASS suggestion consent, frequent/recent launch records and revocation without resurrection",flush=True)

# Synthetic notifications only, on the guarded disposable emulator.
# Enable the real listener through the emulator's system service, never on a personal device.
fixture="com.goreecloud.launcher.qa"
listener=PKG+"/.BadgeNotificationListener"

def wait_badge(kind):
    deadline=time.monotonic()+25
    while time.monotonic()<deadline:
        nodes=tree()
        descriptions=[n.get("content-desc","") for n in nodes]
        fixture_visible=any("AAA Launcher QA, Personal profile" in d for d in descriptions)
        count_visible=any("2 active notifications" in d for d in descriptions) or any(n.get("text")=="2" for n in nodes)
        dot_visible=any("Active notifications" in d for d in descriptions)
        if fixture_visible and ((kind=="count" and count_visible) or (kind=="dot" and dot_visible and not count_visible) or (kind=="off" and not dot_visible and not count_visible)):
            return
        time.sleep(.35)
    raise AssertionError("Fixture badge state not reached: "+kind)

# Android cmd help can return -1/255 even when the help text is valid.
notification_help=subprocess.run(adb+["shell","cmd","notification","help"],text=True,capture_output=True,timeout=35)
assert "allow_listener" in (notification_help.stdout+notification_help.stderr), "Notification listener command not advertised"
run("shell","pm","grant",fixture,"android.permission.POST_NOTIFICATIONS")
open_settings()
settings_item("Show notification badges")
tap("Count")
wait_for("Enable notification access")
wait_for("Open App info")
tap("Open notification access")
# Android may open the notification access screen. Grant only in disposable QA.
try:
    run("shell","cmd","notification","allow_listener",listener)
    run("shell","am","start","-W","-n",fixture+"/.FixtureActivity","--es","badge_action","post")
    run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
    wait_for("Page 1 of 2","content-desc")
    swipe_workspace("down")
    enter_fresh_search_query("AAA")
    wait_badge("count")
    tap("Close Universal Search","content-desc")
    open_settings()
    settings_item("Show notification badges")
    tap("Dot")
    back_to_home()
    swipe_workspace("down")
    enter_fresh_search_query("AAA")
    wait_badge("dot")
    tap("Close Universal Search","content-desc")
    open_settings()
    settings_item("Show notification badges")
    tap("Count")
    back_to_home()
    swipe_workspace("down")
    enter_fresh_search_query("AAA")
    wait_badge("count")
    # Revocation must clear counts while the launcher remains enabled, and a
    # subsequent user-granted listener must repopulate from existing notifications.
    run("shell","cmd","notification","disallow_listener",listener)
    wait_badge("off")
    run("shell","cmd","notification","allow_listener",listener)
    wait_badge("count")
    tap("Close Universal Search","content-desc")
    run("shell","am","start","-W","-n",fixture+"/.FixtureActivity","--es","badge_action","clear")
    run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
    wait_for("Page 1 of 2","content-desc")
    swipe_workspace("down")
    enter_fresh_search_query("AAA")
    wait_badge("off")
    tap("Close Universal Search","content-desc")
    wait_for("Page 1 of 2","content-desc")
    open_settings()
    settings_item("Show notification badges")
    tap("Off")
    # Verify the persisted opt-out, not only a potentially clipped settings subtitle.
    deadline=time.monotonic()+12
    while time.monotonic()<deadline:
        prefs_xml=ET.fromstring(run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml"))
        enabled=prefs_xml.find("./boolean[@name='notification_badges_enabled']")
        style=prefs_xml.find("./string[@name='notification_badge_style']")
        if enabled is not None and enabled.get("value")=="false" and style is not None and style.text=="off":break
        time.sleep(.4)
    else:raise AssertionError("Notification badge opt-out did not persist")
    settings_item("Off · no notification counts",click=False)
    # Keep OS access granted while new notifications arrive, to verify the app's own Off setting.
    back_to_home()
    run("shell","am","start","-W","-n",fixture+"/.FixtureActivity","--es","badge_action","post")
    run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
    wait_for("Page 1 of 2","content-desc")
    swipe_workspace("down")
    enter_fresh_search_query("AAA")
    wait_badge("off")
    tap("Close Universal Search","content-desc")
    run("shell","am","start","-W","-n",fixture+"/.FixtureActivity","--es","badge_action","clear")
    run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
    wait_for("Page 1 of 2","content-desc")
    print("PASS notification count, dot, clearing and persisted Off with new notifications",flush=True)
finally:
    run("shell","cmd","notification","disallow_listener",listener)



# A separate synthetic folder test runs only after the original drag and badge checks.
# Enable two otherwise-disabled fixture aliases so prior single-fixture tests are unchanged.
def set_folder_fixtures(enabled):
    run("shell","am","start","-W","-n",fixture+"/.FixtureActivity",
        "--es","folder_fixture","enable" if enabled else "disable")
    deadline=time.monotonic()+15
    while time.monotonic()<deadline:
        available=run("shell","cmd","package","query-activities","--brief",
            "-a","android.intent.action.MAIN","-c","android.intent.category.LAUNCHER",fixture)
        found=[bool(re.search(r"com\.goreecloud\.launcher\.qa/(?:com\.goreecloud\.launcher\.qa)?\.Folder"+letter+r"\b",available)) for letter in ("B","C")]
        if all(value==enabled for value in found):return
        time.sleep(.4)
    raise AssertionError("Synthetic folder aliases not in requested state")

def assert_folder_drop_state(expected):
    # Only the already-admitted disposable debug emulator. A visible title can
    # be at the clipped bottom edge of the lazy settings viewport; scroll to
    # the exact state label AND verify the persisted value, never infer it.
    label="On · hold over icon to group" if expected else "Off · existing folders accept apps"
    settings_item(label,click=False)
    deadline=time.monotonic()+10
    while time.monotonic()<deadline:
        data=run("exec-out","run-as",PKG,"cat","shared_prefs/local_home.xml")
        nodes=[n for n in ET.fromstring(data) if n.get("name")=="folder_drop_enabled"]
        if len(nodes)==1 and nodes[0].tag=="boolean" and nodes[0].get("value")==str(expected).lower():
            print("PASS folder drop persisted state",expected,flush=True)
            return
        time.sleep(.25)
    raise AssertionError("Folder drop preference did not persist expected state: "+str(expected))

set_folder_fixtures(True)
run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
wait_for("Page 1 of 2","content-desc")
open_settings()
settings_item("Create folders by dragging (preview)")
assert_folder_drop_state(True)
back_to_home()

def place_fixture_on_page2(label):
    swipe_workspace("up")
    wait_drawer()
    tap("Drawer search query","content-desc")
    touch("text",shlex.quote(label.replace(" ","%s")))
    n=wait_for(label,"content-desc")
    x,y=center(n)
    touch("swipe",x,y,x,y,800)
    wait_for("Close app shortcuts","content-desc")
    tap("Move app")
    tap("Home page 2")
    wait_for("Page 2 of 2","content-desc")
    wait_for(label,"content-desc")

def hover_drop(source_label,target_label):
    start=center(wait_for(source_label,"content-desc"))
    end=center(wait_for(target_label,"content-desc"))
    assert start!=end
    touch("motionevent","DOWN",*start)
    try:
        time.sleep(.85)
        touch("motionevent","MOVE",*end)
        time.sleep(.9)
        touch("motionevent","UP",*end)
    except BaseException:
        touch("motionevent","CANCEL",*end)
        raise

place_fixture_on_page2("AAA Launcher QA")
place_fixture_on_page2("ZZZ Folder B QA")
before=fixture_positions()
assert len(before)==2
hover_drop("ZZZ Folder B QA","AAA Launcher QA")
wait_for("Folder Folder","content-desc")
after=fixture_positions()
assert len(after)==1 and next(iter(after)).startswith("folder:"),"Expected one folder in place of two shortcuts"
folder=next(iter(after))
members=layout_state().get("members_"+folder,"").splitlines()
assert set(members)==set(before),"Folder membership must preserve both fixture shortcuts"
place_fixture_on_page2("ZZZ Folder C QA")
third=next(k for k in fixture_positions() if k!=folder)
hover_drop("ZZZ Folder C QA","Folder Folder")
assert fixture_positions()==after,"Adding a member changed the folder position"
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members+[third])
# A stationary long hold must expose an anchored folder menu, not open the folder.
x,y=center(wait_for("Folder Folder","content-desc"))
touch("swipe",x,y,x,y,850)
wait_for("Close folder shortcuts","content-desc")
tap("Close folder shortcuts","content-desc")
# Drag the folder to a distinct cell, retaining its identity and members.
x,y=center(wait_for("Folder Folder","content-desc"))
l,t,r,b=bounds(wait_for("Home workspace","content-desc"))
tx=r-(r-l)//8 if x<(l+r)//2 else l+(r-l)//8
touch("draganddrop",x,y,tx,y,1800)
wait_for("Folder Folder","content-desc")
moved=fixture_positions()
assert set(moved)=={folder} and moved[folder]!=after[folder],"Folder drag did not preserve and move its identity"
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members+[third])
# Capture real target bounds before opening the modal panel.
dock_target=center(wait_for("Dock workspace","content-desc"))
home_target=center(wait_for("Home workspace","content-desc"))
before_member_drag=layout_state()
tap("Folder Folder","content-desc")
for label in ("AAA Launcher QA","ZZZ Folder B QA","ZZZ Folder C QA"):
    wait_for(label,"content-desc")
assert_folder_header(bounds(wait_for("AAA Launcher QA","content-desc")))
capture_visual("folder")
# Cancel a captured drag: neither source membership nor destination may change.
member_start=center(wait_for("ZZZ Folder C QA","content-desc"))
touch("motionevent","DOWN",*member_start)
try:
    time.sleep(.85)
    touch("motionevent","MOVE",*dock_target)
    time.sleep(.3)
finally:
    touch("motionevent","CANCEL",*dock_target)
assert layout_state().get("members_"+folder)==before_member_drag.get("members_"+folder),"Canceled drag modified membership"
assert layout_state().get("dock")==before_member_drag.get("dock"),"Canceled drag modified dock"
# The panel closes when drag capture starts; reopen if needed.
if not any(n.get("content-desc")=="Close folder" for n in tree()):
    tap("Folder Folder","content-desc")
member_start=center(wait_for("ZZZ Folder C QA","content-desc"))
touch("draganddrop",*member_start,*home_target,1800)
wait_for("Page 2 of 2","content-desc")
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members),"Folder-to-home drag did not move member"
assert set(fixture_positions())=={folder,third},"Member did not reach home"
assert third not in layout_state().get("dock","").splitlines(),"Unexpected dock mutation"
hover_drop("ZZZ Folder C QA","Folder Folder")
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members+[third]),"Home-to-folder return failed"
assert fixture_positions()==moved,"Returning member changed folder position"
tap("Folder Folder","content-desc")
member_start=center(wait_for("ZZZ Folder C QA","content-desc"))
touch("draganddrop",*member_start,*dock_target,1800)
wait_for("Page 2 of 2","content-desc")
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members),"Folder-to-dock drag did not move member"
assert third in layout_state().get("dock","").splitlines(),"Member was not pinned"
assert fixture_positions()==moved,"Folder-to-dock drag changed page cells"
# Return the member using the existing deliberate dock-to-folder drop.
hover_drop("ZZZ Folder C QA","Folder Folder")
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members+[third]),"Returning member failed"
assert third not in layout_state().get("dock","").splitlines(),"Member remained in dock"
# A deliberate folder-to-folder hover transfers only membership. Create a second
# user folder via the same drawer and grouping actions; the original remains at its slot.
source_center=center(wait_for("Folder Folder","content-desc"))
place_fixture_on_page2("AAA Launcher QA")
place_fixture_on_page2("ZZZ Folder B QA")
hover_drop("ZZZ Folder B QA","AAA Launcher QA")
deadline=time.monotonic()+10
while time.monotonic()<deadline:
    folder_nodes=[n for n in tree() if n.get("content-desc")=="Folder Folder"]
    if len(folder_nodes)==2:break
    time.sleep(.25)
assert len(folder_nodes)==2,"Second synthetic folder missing"
two_folders=fixture_positions()
assert len(two_folders)==2 and two_folders[folder]==moved[folder]
other=next(k for k in two_folders if k!=folder)
other_members=layout_state().get("members_"+other,"").splitlines()
assert set(other_members)==set(members),"Second folder fixture mismatch"
source_node=min(folder_nodes,key=lambda n:sum((x-y)**2 for x,y in zip(center(n),source_center)))
source_point=center(source_node)
other_point=center(next(n for n in folder_nodes if n is not source_node))
assert source_point!=other_point

def transfer_folder_fixture(start_folder,label,target):
    touch("tap",*start_folder)
    start=center(wait_for(label,"content-desc"))
    touch("motionevent","DOWN",*start)
    try:
        time.sleep(.85)
        touch("motionevent","MOVE",*target)
        time.sleep(.9)
        touch("motionevent","UP",*target)
    except BaseException:
        touch("motionevent","CANCEL",*target)
        raise
    wait_for("Page 2 of 2","content-desc")

transfer_folder_fixture(source_point,"ZZZ Folder C QA",other_point)
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members)
assert set(layout_state().get("members_"+other,"").splitlines())==set(other_members+[third])
assert fixture_positions()==two_folders and third not in layout_state().get("dock","").splitlines()
# Reject a duplicate in the target, without moving either folder or altering either list.
transfer_folder_fixture(source_point,"ZZZ Folder B QA",other_point)
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members)
assert set(layout_state().get("members_"+other,"").splitlines())==set(other_members+[third])
transfer_folder_fixture(other_point,"ZZZ Folder C QA",source_point)
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members+[third])
assert set(layout_state().get("members_"+other,"").splitlines())==set(other_members)
assert fixture_positions()==two_folders
# Exercise the no-drag accessibility route and its cancel behavior.
def menu_transfer(start_folder,label,destination_slot,choose=True):
    # A folder that is still closing takes the tap for itself.
    wait_for("Page 2 of 2","content-desc");time.sleep(1);touch("tap",*start_folder)
    x,y=center(wait_for(label,"content-desc"))
    touch("swipe",x,y,x,y,850)
    tap("Move to folder")
    wait_for("Move to folder")
    suffix=" · Position "+str(destination_slot+1)
    deadline=time.monotonic()+10
    while time.monotonic()<deadline:
        options=[n for n in tree() if (n.get("text") or "").endswith(suffix)]
        if len(options)==1:break
        time.sleep(.25)
    assert len(options)==1,"Unique accessible destination required"
    if choose:
        touch("tap",*center(options[0]))
        wait_for("Page 2 of 2","content-desc")
    else:
        tap("Close")
        wait_for(label,"content-desc")
        tap("Close folder","content-desc")

menu_transfer(source_point,"ZZZ Folder C QA",two_folders[other],choose=False)
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members+[third])
assert set(layout_state().get("members_"+other,"").splitlines())==set(other_members)
menu_transfer(source_point,"ZZZ Folder C QA",two_folders[other])
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members)
assert set(layout_state().get("members_"+other,"").splitlines())==set(other_members+[third])
# Remove only the additional copies from the destination fixture; its final member
# can then move back via the same menu and dissolve the empty folder.
touch("tap",*other_point)
for label in ("AAA Launcher QA","ZZZ Folder B QA"):
    x,y=center(wait_for(label,"content-desc"))
    touch("swipe",x,y,x,y,850)
    tap("Remove from folder")
    wait_for("ZZZ Folder C QA","content-desc")
assert layout_state().get("members_"+other,"").splitlines()==[third]
tap("Close folder","content-desc")
menu_transfer(other_point,"ZZZ Folder C QA",two_folders[folder])
assert fixture_positions()==moved and not layout_state().get("members_"+other)
assert not layout_state().get("name_"+other)
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members+[third])
print("PASS direct and accessible folder-member transfer, cancellation, duplicate rejection and last-member dissolution",flush=True)
tap("Folder Folder","content-desc")
wait_for("ZZZ Folder C QA","content-desc")
# The member action removes only the shortcut, not the installed app or other folder members.
x,y=center(wait_for("ZZZ Folder C QA","content-desc"))
touch("swipe",x,y,x,y,850)
tap("Remove from folder")
wait_for("AAA Launcher QA","content-desc")
assert set(layout_state().get("members_"+folder,"").splitlines())==set(members)
tap("Folder actions","content-desc")
tap("Remove")
wait_for("Remove folder?")
tap("Remove")
wait_for("Page 2 of 2","content-desc")
assert not layout_state().get("home_page_1"),"Synthetic folder cleanup failed"
swipe_workspace("right")
wait_for("Page 1 of 2","content-desc")
open_settings()
settings_item("Create folders by dragging (preview)")
assert_folder_drop_state(False)
back_to_home()
set_folder_fixtures(False)
run("shell","am","start","-W","-n",PKG+"/.HomeActivity")
wait_for("Page 1 of 2","content-desc")
print("PASS deliberate home folder creation and addition; sparse position preserved",flush=True)

# Both buttons must open the genuine Android chooser. Do not simulate acceptance
# by directly granting the launcher role. Select the actual system option once,
# then restore the original home only on this already-verified disposable emulator.

open_settings()
settings_item("Set as default launcher")
system_home_choice()
touch("keyevent","KEYCODE_BACK")
wait_for("Launcher Settings")
assert home()==original,"Cancel changed default home"
print("PASS settings default-home chooser and cancellation",flush=True)
# Reenter settings to reset scroll position before locating the setup wizard.
back_to_home()
open_settings()
settings_item("Setup Wizard")
wait_for("Get started")
# Exercise the full setup path on this disposable emulator, including dock capacity.
exercise_setup(dock_keys())

# Optional system feature: create a managed profile only on the disposable
# emulator; fail on setup errors if the platform advertises support.
exercise_profiles()
show_work_home()
