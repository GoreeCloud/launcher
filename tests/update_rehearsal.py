"""Update from the build before to this one on a disposable emulator, with a Personal and a Work home in use.

patch: turns the earlier build's own motion test into the setup for the rehearsal.
go: called from there. Synthetic apps and data only.
"""
from pathlib import Path
import re,subprocess,sys,time

def patch(source,target):
    text=Path(source).read_text()
    def one(a,b):
        nonlocal text
        assert text.count(a)==1,(text.count(a),a);text=text.replace(a,b)
    one('        print("PASS Work Brief on Work only, with its own style",flush=True)\n',
        '        print("PASS Work Brief on Work only, with its own style",flush=True)\n'
        '        import update_rehearsal;update_rehearsal.go(run,adb,saved,start,tree,wait_for,swipe_workspace,saved_versions,fixture);raise SystemExit(0)\n')
    one('    exercise_profiles(required=True)\n','')
    Path(target).write_text(text)

LAYOUT=re.compile(r"(home|dock|members_|name_|color_|page_|columns|rows|wallpaper|widget_|work_space_|work_profile_|hidden|favorites|swipe_|double_|icon_)")
def go(run,adb,saved,start,tree,wait_for,swipe,versions,fixture,new="new.apk",old="old.apk"):
    PKG="com.goreecloud.launcher"
    code=lambda:int(re.search(r"versionCode=(\d+)",run("shell","dumpsys","package",PKG)).group(1))
    start();wait_for("Page 1 of 2","content-desc");time.sleep(3)
    run("shell","am","force-stop",PKG);time.sleep(1);before=saved();first=code()
    permissions=lambda:sorted(set(re.findall(r"android\.permission\.[A-Z_]+",run("shell","dumpsys","package",PKG))))
    asked=permissions();run("logcat","-b","crash","-c")
    print("INSTALL",subprocess.run(adb+["install","-r",new],text=True,capture_output=True,timeout=180).stdout.strip(),flush=True)
    assert code()==83 and first==81,(first,code())
    start();wait_for("Page 1 of 2","content-desc",timeout=60);wait_for("Home workspace","content-desc");time.sleep(12)
    swipe("left");wait_for("Page 2 of 2","content-desc");wait_for(fixture,"content-desc",timeout=40)
    shown=[n.get("content-desc") for n in tree() if n.get("content-desc")];print("WORK HOME",shown,flush=True)
    start();wait_for("Page 1 of 2","content-desc");time.sleep(2)
    run("shell","am","force-stop",PKG);time.sleep(1);after=saved()
    for key in sorted(set(before)|set(after)):
        if before.get(key)!=after.get(key):print("CHANGED",key,repr(before.get(key))[:160],"->",repr(after.get(key))[:160],flush=True)
    lost=[k for k in before if LAYOUT.match(k) and after.get(k)!=before[k]]
    print("LAYOUT VALUES COMPARED",sum(1 for k in before if LAYOUT.match(k)),"CHANGED",lost,flush=True)
    assert not lost,"The update changed the layout: "+str(lost)
    assert any(why=="UPDATE" for why,_ in versions()),"No copy of how Home looked before the update"
    assert permissions()==asked,("Permissions changed",asked,permissions())
    crashes=run("logcat","-b","crash","-d");assert PKG not in crashes,crashes[-2000:]
    back=subprocess.run(adb+["install","-r",old],text=True,capture_output=True,timeout=180)
    assert "DOWNGRADE" in back.stdout+back.stderr and code()==83,"Going back was not refused: "+back.stdout+back.stderr
    start();wait_for("Page 1 of 2","content-desc",timeout=60);time.sleep(3);run("shell","am","force-stop",PKG);time.sleep(1)
    again=saved();assert {k:again.get(k) for k in before if LAYOUT.match(k)}=={k:before[k] for k in before if LAYOUT.match(k)},"A restart changed the layout"
    print("PASS update 81 to 83: both homes unchanged, copy kept, same permissions, no crash, going back refused",flush=True)

if __name__=="__main__":patch(sys.argv[1],sys.argv[2])
