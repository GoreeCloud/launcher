import re
import hashlib
import ast
import shlex
import pathlib
import unittest
import xml.etree.ElementTree as ET
from search_focus import focused_search_input
from editor_preview import active_editor_preview
ROOT = pathlib.Path(__file__).resolve().parents[1]
NS = "{http://schemas.android.com/apk/res/android}"
class RuntimeWorkflowCoverageTests(unittest.TestCase):
    def test_runtime_workflows_cover_consumer_sources_and_build_inputs(self):
        import re
        required = {
            "app/**", "vendor/gc-ui/**", "qa-fixture/**",
            "build.gradle.kts", "settings.gradle.kts", "gradle.properties",
            "gradle/**", "gradlew", "gradlew.bat", "tests/**",
        }
        for name in ("focused-smoke", "motion-smoke", "upgrade-acceptance"):
            with self.subTest(workflow=name):
                path=f".github/workflows/{name}.yml"
                workflow=(ROOT/path).read_text()
                trigger=workflow.split("permissions:",1)[0]
                match=re.search(r"(?m)^  pull_request:\n    paths:\n((?:      - '[^'\n]+'\n)+)",trigger)
                self.assertIsNotNone(match, "Expected explicit pull-request path rules")
                actual=re.findall(r"(?m)^      - '([^']+)'$",match.group(1))
                self.assertEqual(set(actual),required|{path})
                self.assertEqual(len(actual),len(set(actual)))
                self.assertIn("  workflow_dispatch:\n",trigger)

class VisualEvidenceTests(unittest.TestCase):
    def test_full_motion_runs_both_folder_visual_states(self):
        source=ast.parse((ROOT/"tests/motion_smoke.py").read_text())
        def direct_calls(body,name):
            return [n.value for n in body if isinstance(n,ast.Expr)
                    and isinstance(n.value,ast.Call) and isinstance(n.value.func,ast.Name)
                    and n.value.func.id==name]
        full=direct_calls(source.body,"exercise_default_home_items")
        self.assertEqual(len(full),1,"Full motion must execute the folder acceptance scenario")
        self.assertEqual(full[0].args,[])
        self.assertEqual([(k.arg,ast.literal_eval(k.value)) for k in full[0].keywords],
                         [("remove_defaults",False)])
        focused=next(n for n in source.body if isinstance(n,ast.If)
                     and ast.unparse(n.test)=="args.focused == 'interactions'")
        self.assertEqual(len(direct_calls(focused.body,"exercise_default_home_items")),1)
        self.assertEqual(direct_calls(focused.body,"exercise_default_home_items")[0].keywords,[])
        helper=next(n for n in source.body if isinstance(n,ast.FunctionDef)
                    and n.name=="exercise_default_home_items")
        self.assertEqual([a.arg for a in helper.args.kwonlyargs],["remove_defaults"])
        self.assertTrue(ast.literal_eval(helper.args.kw_defaults[0]))
        captures=[ast.literal_eval(c.args[0]) for c in direct_calls(helper.body,"capture_visual")]
        self.assertEqual(captures,["folder-compact","folder-expanded"])
        guard=next(n for n in helper.body if isinstance(n,ast.If)
                   and ast.unparse(n.test)=="not remove_defaults")
        self.assertTrue(any(isinstance(n,ast.Return) for n in guard.body))
        removal=next(n for n in helper.body if isinstance(n,ast.For)
                     and any(isinstance(c,ast.Constant) and c.value=="Remove from Home" for c in ast.walk(n)))
        self.assertLess(guard.lineno,removal.lineno)
        self.assertLess(max(c.lineno for c in direct_calls(helper.body,"capture_visual")),guard.lineno)

    def test_capture_is_optional_allowlisted_and_secure_window_gated(self):
        import struct,tempfile,types
        source=ast.parse((ROOT/"tests/motion_smoke.py").read_text())
        node=next(n for n in source.body if isinstance(n,ast.FunctionDef) and n.name=="capture_visual")
        events=[]
        payload=b"\x89PNG\r\n\x1a\n"+struct.pack(">I",13)+b"IHDR"+struct.pack(">II",1080,1920)+b"x"*16
        with tempfile.TemporaryDirectory() as tmp:
            args=types.SimpleNamespace(visual_evidence=None)
            def secure(expected):events.append(("secure",expected))
            def screenshot(*a,**kw):events.append(("capture",));return payload
            env={"args":args,"VISUAL_STATES":("home-center",),"assert_secure_window":secure,
                 "subprocess":types.SimpleNamespace(check_output=screenshot),"struct":struct,"adb":[]}
            exec(compile(ast.Module(body=[node],type_ignores=[]),"<visual capture>","exec"),env)
            capture=env["capture_visual"]
            capture("home-center")
            self.assertEqual(events,[])
            args.visual_evidence=pathlib.Path(tmp)
            with self.assertRaises(AssertionError):capture("credential")
            self.assertEqual(events,[])
            def blocked(expected):raise AssertionError("secure window")
            env["assert_secure_window"]=blocked
            with self.assertRaises(AssertionError):capture("home-center")
            self.assertEqual(events,[])
            env["assert_secure_window"]=secure
            capture("home-center")
            self.assertEqual(events,[("secure",False),("capture",)])
            self.assertEqual((args.visual_evidence/"home-center.png").read_bytes(),payload)
            with self.assertRaises(FileExistsError):capture("home-center")
            env["subprocess"].check_output=lambda *a,**kw:b"invalid"
            with self.assertRaises(AssertionError):capture("home-center")
            self.assertEqual((args.visual_evidence/"home-center.png").read_bytes(),payload)

class SearchFocusTests(unittest.TestCase):
    def test_actual_focused_editor_with_unfocused_wrapper(self):
        wrapper={"class":"android.view.View","content-desc":"Universal Search query",
                 "package":"com.goreecloud.launcher","bounds":"[60,72][1021,198]",
                 "focused":"false","focusable":"false"}
        editor={"class":"android.widget.EditText","package":wrapper["package"],
                "bounds":wrapper["bounds"],"focusable":"true","focused":"true"}
        self.assertTrue(focused_search_input([wrapper,editor]))
        self.assertFalse(focused_search_input([wrapper,dict(editor,focused="false")]))
        self.assertFalse(focused_search_input([dict(wrapper,focused="true")]))
        self.assertFalse(focused_search_input([wrapper,dict(editor,bounds="[0,0][1,1]")]))
        self.assertFalse(focused_search_input([wrapper,dict(editor,package="other")]))
        self.assertFalse(focused_search_input([wrapper,editor,dict(editor)]))
        self.assertFalse(focused_search_input([wrapper,dict(wrapper),editor]))
        self.assertFalse(focused_search_input([wrapper,dict(editor,focusable="false")]))
        self.assertTrue(focused_search_input([wrapper,dict(editor,text="")],cleared=True))
        self.assertFalse(focused_search_input([wrapper,dict(editor,text="wifi")],cleared=True))
        self.assertFalse(focused_search_input([wrapper,editor,{"content-desc":"Clear search"}],cleared=True))
        self.assertTrue(focused_search_input([wrapper,dict(editor,text="wifi")],expected="wifi"))
        self.assertFalse(focused_search_input([wrapper,dict(editor,text="ifi")],expected="wifi"))

    def test_fresh_query_waits_for_focus_and_exact_input_without_retry(self):
        source=ast.parse((ROOT/"tests/motion_smoke.py").read_text())
        node=next(n for n in source.body if isinstance(n,ast.FunctionDef) and n.name=="enter_fresh_search_query")
        events=[]
        def wait(**kw):events.append(("wait",kw))
        def touch(*args):events.append(("touch",args))
        env={"wait_search_input":wait,"touch":touch,"shlex":shlex}
        exec(compile(ast.Module(body=[node],type_ignores=[]),"<query helper>","exec"),env)
        env["enter_fresh_search_query"]("1 km to m")
        self.assertEqual(events,[("wait",{"cleared":True}),("touch",("text","1%skm%sto%sm")),("wait",{"expected":"1 km to m"})])
        events.clear()
        def reject(**kw):raise AssertionError("editor not ready")
        env["wait_search_input"]=reject
        with self.assertRaises(AssertionError):env["enter_fresh_search_query"]("AAA")
        self.assertEqual(events,[])
        def reject_after(**kw):
            events.append(("wait",kw))
            if "expected" in kw:raise AssertionError("incomplete input")
        env["wait_search_input"]=reject_after
        with self.assertRaises(AssertionError):env["enter_fresh_search_query"]("AAA")
        self.assertEqual(events,[("wait",{"cleared":True}),("touch",("text","AAA")),("wait",{"expected":"AAA"})])

class EditorPreviewTests(unittest.TestCase):
    def test_exclusive_trash_identifies_active_preview(self):
        page={"content-desc":"Home preview 1","package":"com.goreecloud.launcher",
              "bounds":"[20,100][420,700]","selected":"false"}
        other=dict(page,bounds="[430,100][700,700]",**{"content-desc":"Home preview 2"})
        trash=dict(page,bounds="[340,110][400,170]",**{"content-desc":"Delete page"})
        self.assertIs(active_editor_preview([page,other,trash],1),page)
        self.assertIsNone(active_editor_preview([page,other,trash],2))
        self.assertIsNone(active_editor_preview([page,other]))
        self.assertIsNone(active_editor_preview([page,trash,trash]))
        self.assertIsNone(active_editor_preview([page,dict(other,bounds=page["bounds"]),trash]))
        self.assertIsNone(active_editor_preview([page,dict(trash,bounds="[10,90][40,120]")]))
        self.assertIsNone(active_editor_preview([page,dict(trash,package="other")]))
        self.assertIsNone(active_editor_preview([page,dict(trash,bounds="invalid")]))
        moved=dict(trash,bounds="[500,110][560,170]")
        self.assertIs(active_editor_preview([page,other,moved],2),other)

class ManifestTests(unittest.TestCase):
    def setUp(self):
        self.m = ET.parse(ROOT / "app/src/main/AndroidManifest.xml").getroot()
    def test_scoped_runtime_permissions_and_only_system_bound_service(self):
        self.assertEqual({p.get(NS+"name") for p in self.m.findall("uses-permission")},{"android.permission.READ_CALENDAR","android.permission.REQUEST_DELETE_PACKAGES","android.permission.INTERNET","android.permission.READ_CONTACTS","android.permission.ACCESS_COARSE_LOCATION"})
        services=self.m.findall("./application/service")
        self.assertEqual(len(services),1)
        self.assertEqual(services[0].get(NS+"name"),".BadgeNotificationListener")
        self.assertEqual(services[0].get(NS+"permission"),"android.permission.BIND_NOTIFICATION_LISTENER_SERVICE")
        self.assertEqual(services[0].find("./intent-filter/action").get(NS+"name"),"android.service.notification.NotificationListenerService")
        self.assertEqual(self.m.find("application").get(NS+"allowBackup"), "false")
    def test_no_cloud_or_device_transfer(self):
        self.assertEqual(self.m.find("application").get(NS+"dataExtractionRules"), "@xml/data_extraction_rules")
        rules=ET.parse(ROOT/"app/src/main/res/xml/data_extraction_rules.xml").getroot()
        for section in ("cloud-backup","device-transfer"):
            self.assertEqual({x.get("domain") for x in rules.find(section).findall("exclude")}, {"root","sharedpref","file","database"})
    def test_native_compose(self):
        gradle=(ROOT/"app/build.gradle.kts").read_text()
        self.assertIn("compose = true", gradle)
        self.assertTrue((ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").is_file())
    def test_home_role(self):
        filters = self.m.findall("./application/activity/intent-filter")
        self.assertTrue(any("android.intent.category.HOME" in {x.get(NS+"name") for x in f.findall("category")} and "android.intent.category.DEFAULT" in {x.get(NS+"name") for x in f.findall("category")} for f in filters))
    def test_tips_come_once_after_setup_and_use_the_real_screens(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text();tips=(base/"Tips.kt").read_text();backup=(base/"LayoutBackup.kt").read_text()
        # Only the first setup starts them; an update or a second setup never does.
        self.assertEqual(activity.count("TipGuide.encode(TipGuide.series("),1)
        self.assertIn('if(snapshot["home_onboarding_done"]!=true)editor.putString(TipGuide.WAITING',activity)
        for key in ("tips_waiting","tips_enabled","tip_search_seen","TipGuide"):self.assertNotIn(key,backup)
        for call in ("SharedPreferences","startActivity","edit{","Card(","AlertDialog","Surface("):self.assertNotIn(call,tips)
        # Every gesture has an action for screen readers, and motion can be off.
        self.assertIn("onClick(label){act();true}",tips);self.assertIn("if(reducedMotion)null else rememberInfiniteTransition",tips)
    def test_icons_from_other_apps_are_asked_for_and_confirmed_by_android(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        ask=(base/"PinRequestActivity.kt").read_text();pins=(base/"PinnedShortcuts.kt").read_text()
        activity=next(x for x in self.m.findall("./application/activity") if x.get(NS+"name")==".PinRequestActivity")
        self.assertEqual({x.get(NS+"name") for x in activity.iter("action")},{"android.content.pm.action.CONFIRM_PIN_SHORTCUT"})
        # Everything that is open to other apps: Home, this question and the notification listener that only Android may bind.
        self.assertEqual({x.get(NS+"name") for x in self.m.find("application") if x.get(NS+"exported")=="true"},{".HomeActivity",".PinRequestActivity",".BadgeNotificationListener"})
        self.assertEqual(ask.count("PinnedShortcuts.add("),1);self.assertIn("Button({add(place)}",ask);self.assertNotIn(".accept()",ask)
        self.assertEqual(pins.count(".accept()"),1)
        self.assertLess(pins.index("?:return Result.EXPIRED"),pins.index("if(editor.commit())return Result.ADDED"))
    def test_narrow_package_visibility(self):
        q = self.m.find("queries")
        self.assertEqual(len(q), 10)
        self.assertEqual({(x.find("action").get(NS+"name"), x.find("data").get(NS+"scheme") if x.find("data") is not None else None) for x in q.findall("intent")}, {
            ("android.intent.action.MAIN",None),("org.adw.launcher.THEMES",None),
            ("com.novalauncher.THEME",None),("com.anddoes.launcher.THEME",None),
            ("android.intent.action.DIAL","tel"),("android.intent.action.SENDTO","smsto"),
            ("android.intent.action.SENDTO","mailto"),("android.intent.action.VIEW","https"),
            ("android.media.action.STILL_IMAGE_CAMERA",None),("android.intent.action.VIEW","geo")})
        self.assertFalse(q.findall("package"))
        self.assertFalse(q.findall("provider"))
        self.assertEqual({x.get(NS+"name") for x in q.findall("./intent/action")}, {"android.intent.action.MAIN","org.adw.launcher.THEMES","com.novalauncher.THEME","com.anddoes.launcher.THEME","android.intent.action.DIAL","android.intent.action.SENDTO","android.intent.action.VIEW","android.media.action.STILL_IMAGE_CAMERA"})
        self.assertEqual(q.find("./intent/category").get(NS+"name"), "android.intent.category.LAUNCHER")
    def test_onboarding_explicit_default_launcher_action(self):
        wizard=(ROOT/"app/src/main/java/com/goreecloud/launcher/SetupWizard.kt").read_text()
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        self.assertIn('Button(onClick={finish(!state.isDefaultLauncher)}',wizard)
        self.assertIn('"Set as default launcher"',wizard)
        self.assertIn('if(extras.chooseDefault)defaultHome()',activity)
        self.assertIn('Finish setup without changing default',wizard)
        self.assertIn('if(!state.isDefaultLauncher)TextButton(onClick={finish(false)})',wizard)
        self.assertIn('roles.createRequestRoleIntent(RoleManager.ROLE_HOME)',activity)
        self.assertIn('Settings.ACTION_HOME_SETTINGS',activity)
        self.assertIn('homeRoleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))',activity)
        self.assertIn('homeSettingsPending',activity)
        self.assertIn('Default home unchanged',activity)
        default_method=activity[activity.index("private fun defaultHome()"):activity.index("private fun toggle(")]
        self.assertLess(default_method.index("Settings.ACTION_HOME_SETTINGS"),default_method.index("homeRoleRequest.launch"))
        self.assertIn('if(completeSetup(options))',activity)
    def test_setup_applies_nothing_before_it_is_finished(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        wizard=(base/"SetupWizard.kt").read_text();activity=(base/"HomeActivity.kt").read_text()
        head=wizard[:wizard.index("internal fun GesturePractice")]
        for call in ("edit{","SharedPreferences","useWallpaper","startActivity","InfoCard(\"","Surface("):self.assertNotIn(call,head)
        finish=activity[activity.index("SetupWizard(SetupOptions.from"):activity.index("// The same menu composition survives")]
        self.assertLess(finish.index("if(completeSetup(options))"),finish.index("extras.personalWallpaper?.let{useWallpaper(it,false,quiet=true)}"))
        # A Work home, weather and notification counts need their own switch in setup.
        for consent in ("else if(extras.workHome)createWorkHome","if(extras.weather)saveWeather(true,","if(extras.counts&&setBadgeStyle("):self.assertIn(consent,finish)
        self.assertIn("workHome=state.workFound&&state.workCertain&&!state.workReady",wizard)
        self.assertIn("val weather:Boolean=false",wizard);self.assertIn("val counts:Boolean=false",wizard)
    def test_each_home_draws_its_own_wallpaper_and_never_changes_android(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        for source in base.glob("*.kt"):
            text=source.read_text()
            for call in ("setBitmap(","setStream(","setResource(","clearWallpaper("):self.assertNotIn(call,text,source.name)
        activity=(base/"HomeActivity.kt").read_text();wallpaper=(base/"HomeWallpaper.kt").read_text()
        self.assertIn("if(!opaqueOverlay)HomeWallpaperLayer(this@HomeActivity,rawPrefs.all,twoHomes(),count,pager",activity)
        self.assertIn("ActivityResultContracts.PickVisualMedia()",activity)
        self.assertNotIn("READ_MEDIA_IMAGES",(ROOT/"app/src/main/AndroidManifest.xml").read_text())
        # The Work picture is Work data: same key prefix as the rest, and the file goes with the home.
        self.assertIn('if(work)WorkSpace.PREFIX+"wallpaper" else "wallpaper"',wallpaper)
        self.assertIn("File(filesDir,HomeWallpaper.photoFile(true)).delete()",activity[activity.index("private fun eraseWorkHome"):activity.index("private fun workGone")])
        self.assertIn("File(filesDir,HomeWallpaper.draftFile(true)).delete()",activity[activity.index("private fun eraseWorkHome"):activity.index("private fun workGone")])
        # A picked photo waits in its own file, is saved only by the button, and never outlives a restart.
        self.assertIn('fun placeKey(work:Boolean)=key(work)+"_place"',wallpaper);self.assertIn("File(context.filesDir,HomeWallpaper.draftFile(work));val part=",wallpaper)
        # Three places for the own photo, and one that drops it when a saved copy has lost its photo.
        self.assertEqual(activity.count("HomeWallpaper.placeKey("),4);self.assertIn("for(work in listOf(false,true))java.io.File(filesDir,HomeWallpaper.draftFile(work)).delete()",activity)
    def test_saved_versions_stay_private_and_lose_work_with_the_profile(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text();saved=(base/"SavedLayout.kt").read_text();store=(base/"VersionStore.kt").read_text()
        self.assertIn("versions.forgetWork()",activity[activity.index("private fun eraseWorkHome"):activity.index("private fun workGone")])
        self.assertIn('key=="hidden"||key=="favorites"||key=="launcher_layout_mode"||key.startsWith("search_")',saved)
        for word in ("getExternal","contentResolver","Uri","http"):self.assertNotIn(word,store);self.assertNotIn(word,saved)
    def test_start_guard_comes_first_and_stays_away_from_the_layout(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text();guard=(base/"StartGuard.kt").read_text()
        create=activity.split("override fun onCreate(savedInstanceState: Bundle?) {",1)[1].split("\n    }\n",1)[0]
        # Before the first read of a setting, so that damaged settings are noticed too.
        self.assertIn("if(StartGuard.begin(this,buildNumber()))openRescue() else openHome(savedInstanceState)",create);self.assertNotIn("prefs",create.lower())
        # Rescue Mode loads nothing of the normal Home.
        rescue=activity.split("    private fun openRescue(){",1)[1].split("\n    }\n",1)[0]
        for part in ("loadApps","widgetHost","startVersions","Launcher()","registerReceiver","loadPins"):self.assertNotIn(part,rescue)
        screen=(base/"RescueMode.kt").read_text()
        for part in ("http","R.drawable","BitmapFactory","WallpaperLoader","startActivity"):self.assertNotIn(part,screen)
        self.assertIn("if(appLocked(app.key))pinRequest=PinRequest(app.key,\"launch\") else rescueLaunch(app.key)",activity)
        self.assertIn("if(!isChangingConfigurations)StartGuard.steady(this)",activity)
        self.assertIn(".commit()",guard);self.assertNotIn(".apply()",guard)
        for word in ("local_home","LauncherWidgets.PREFS","filesDir","http","Log."):self.assertNotIn(word,guard)
    def test_work_brief_counts_notifications_without_reading_them(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text();brief=(base/"WorkBrief.kt").read_text();badges=(base/"NotificationBadges.kt").read_text()
        for source in (brief,badges):
            for content in ("extras","EXTRA_TEXT","EXTRA_TITLE","tickerText"):self.assertNotIn("notification."+content,source)
        self.assertIn("val access=badgeEnabled()&&NotificationBadges.connected.value&&NotificationBadges.granted(this)",activity)
        self.assertIn("if(access)WorkBrief.waiting(NotificationBadges.counts.value,serial,keys) else emptyList()",activity)
        # The widgets exist only on the Work home and their settings are Work data.
        self.assertIn("if(page==WorkSpace.PAGE)WorkSpace.widgets.filter{HomeCompanions.enabled(all,it)}",(base/"HomePages.kt").read_text())
        self.assertIn('BRIEF_KEY=WorkSpace.BRIEF+"_surface"',(base/"HomeSurface.kt").read_text())
        # A picture is prepared for the blur style only.
        self.assertIn('if(style !in HomeSurface.sampled)return null',activity)
    def test_work_meeting_is_opt_in_read_only_and_never_kept(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text();meeting=(base/"WorkMeeting.kt").read_text()
        self.assertIn("prefs.getBoolean(WorkMeeting.ENABLED,false)&&WorkMeeting.granted(this)",activity)
        self.assertEqual(activity.count("Manifest.permission.READ_CALENDAR"),1)
        self.assertIn("if(on&&!WorkMeeting.granted(this))calendarPermission.launch(",activity)
        # The Work calendar only, never the Personal one, and no writing, saving, logging or sending.
        self.assertIn("Instances.ENTERPRISE_CONTENT_URI",meeting);self.assertNotIn("Instances.CONTENT_URI",meeting)
        for call in (".insert(",".update(",".delete(","putString","Log.","HttpURLConnection","DESCRIPTION","ATTENDEE","ORGANIZER"):self.assertNotIn(call,meeting)
        # Android refuses when this launcher is missing in Work or the organization blocks it. The card says which, also while notifications wait.
        self.assertIn("is UnsupportedOperationException->Answer(null,BLOCKED)",meeting);self.assertIn("!copyInWork->Answer(null,NEEDS_COPY)",meeting)
        self.assertIn('Say("Workday",date,answer?.reason.orEmpty())',(base/"WorkDay.kt").read_text())
        # An empty answer may still hide a meeting of another calendar.
        self.assertNotIn("No meetings",meeting+activity)
        for source in base.glob("*.kt"):
            if source.name!="WorkMeeting.kt":self.assertNotIn("CalendarContract.Instances",source.read_text(),source.name)
    def test_home_spacing_is_shared_by_drawing_and_dropping(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        self.assertIn("val cellWidth=HomeLayout.columnWidth(maxWidth.value,columns,iconSize,homeGap())",activity)
        self.assertEqual(activity.count("val area=gridArea(page,grid.columns)"),2)
        self.assertIn("rows.at(point.y-area.top+",activity);self.assertIn("area.top+rows.top(span.row)-",activity)
        self.assertIn('item("Home spacing"',activity)

    def test_system_bar_contrast_stays_outside_workspace_geometry(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        widgets=(base/"WidgetPicker.kt").read_text()
        scrims=(base/"SystemBarContrast.kt").read_text()
        self.assertIn("navigationBarStyle=SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)",activity)
        self.assertIn("isAppearanceLightNavigationBars = darkStatusIcons",activity)
        self.assertIn("window.isNavigationBarContrastEnforced=false",activity)
        # Founder feedback: wallpaper must continue behind gesture navigation, with no painted strip.
        self.assertIn("if(!opaqueOverlay&&!overview&&backdrop<.72f)WallpaperNavigationFade()",activity)
        self.assertNotIn("SystemBarContrastScrims",activity)
        self.assertIn("if(buttons.getBottom(density)>0)Spacer",scrims)
        self.assertNotIn("darkSurface",scrims)
        self.assertIn("LauncherPresentation.wallpaperScrimAlpha(overview,opaqueOverlay)",activity)
        self.assertIn("DialogWindowProvider",widgets)
        self.assertIn("isAppearanceLightNavigationBars=lightBars",widgets)
        self.assertIn("isAppearanceLightStatusBars=lightBars",widgets)
        self.assertIn("val lightBars=scheme.background.luminance()>.5f",widgets)
        for inset in ("windowInsetsBottomHeight(WindowInsets.navigationBars)",
                      "windowInsetsStartWidth(WindowInsets.navigationBars)","windowInsetsEndWidth(WindowInsets.navigationBars)"):
            self.assertIn(inset,scrims)
        self.assertNotIn("clickable",scrims)
        self.assertIn("WidgetPreviewContrast.darkBackdrop(pixels,lightPreviewColor,darkPreviewColor)",widgets)
        self.assertIn("val image = preview?.bitmap",widgets)
        self.assertIn("null->scheme.surfaceContainerHigh",widgets)
        self.assertNotIn("context.getColor(",widgets)
        self.assertIn("produceState<WidgetPreview?>(null, info, lightPreviewColor, darkPreviewColor)",widgets)
    def test_two_homes_keep_their_data_apart(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher";activity=(base/"HomeActivity.kt").read_text()
        self.assertIn("private val prefs by lazy { ScopedPreferences(rawPrefs) }",activity)
        # Every way of moving an item checks its home, and pausing never erases.
        for name in ("togglePage","movePage","placeShortcut","transferFolderMember"):
            start=activity.index("private fun "+name+"(");self.assertIn("crossesHome(",activity[start:start+3600].split("\n    }\n")[0],name)
        self.assertIn("if(crossesHome(key,from?:if(source==\"dock\")activePage() else null,t.page))return false",activity)
        self.assertIn("if(workGone()){eraseWorkHome(true);return@LaunchedEffect}",activity)
        self.assertEqual(activity.count("eraseWorkHome(true)"),2);self.assertEqual(activity.count("if(workGone()){eraseWorkHome(true);return@LaunchedEffect}"),2);self.assertEqual(activity.count("eraseWorkHome(false)"),1)
        self.assertIn("getUserForSerialNumber(serial)==null}.getOrDefault(false)",activity)
        backup=(base/"LayoutBackup.kt").read_text()
        for word in ("WorkSpace","work_profile","titles.keys"):self.assertNotIn(word,backup)
        for call in ("LayoutBackup.encode(prefs.all)","RemovedApps.changes(prefs.all,packageName,null)"):self.assertNotIn(call,activity.replace("rawPrefs","raw_"))
    def test_visual_evidence_lists_match(self):
        motion=(ROOT/"tests/motion_smoke.py").read_text()
        workflow=(ROOT/".github/workflows/motion-smoke.yml").read_text()
        states=re.findall(r'"([a-z-]+)"',re.search(r'VISUAL_STATES=\(([^)]*)\)',motion)[1])
        self.assertEqual(sorted(states),sorted(re.search(r'for name in ([a-z -]+); do test -s',workflow)[1].split()))
        self.assertIn("-type f | wc -l)\" = "+str(len(states)),workflow)
        self.assertEqual(sorted(set(states)),sorted(set(re.findall(r'capture_visual\("([a-z-]+)"\)',motion))))
    def test_physical_feedback_search_home_and_folder_controls(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        # One Home layout. Universal Search opens only from the Home swipe-down gesture.
        for retired in ("LauncherLayoutMode","layoutMode","Search Only Home","Apps Only Home","LauncherModePicker"):self.assertNotIn(retired,activity)
        self.assertIn('val down=prefs.getString("swipe_down"',activity)
        folder=activity[activity.index("private fun FolderContents("):activity.index("private fun FolderEditor(")]
        self.assertLess(folder.index('contentDescription="Folder actions"'),folder.index("LazyVerticalGrid("))
        # Folders open at the bottom, wide and tall enough to show most of their apps.
        self.assertIn('LauncherPresentation.folderPosition(',folder);self.assertIn('coerceAtMost(viewportHeight*.78f)',folder)
        self.assertIn('if(!expanded)controls()',folder)
        self.assertLess(folder.index("HorizontalPager("),folder.index("if(expanded)controls()"))
        self.assertIn('decorFitsSystemWindows=false',folder)
        self.assertIn('paneTitle=if(expanded)"Expanded folder" else "Compact folder"',folder)
        self.assertNotIn('${visible.size} apps',folder)
        self.assertNotIn('Text(if(visible.size==1)',folder)
        self.assertIn('Arrangement.spacedBy(if(expanded)6.dp else 2.dp)',folder)
        self.assertNotIn("FlowRow(",folder)
        self.assertLess(folder.index('contentDescription="Next folder page"'),folder.index("HorizontalPager("))
        self.assertIn('if(settings.search)LauncherSearchField(',folder)
        self.assertIn('contentDescription="Close folder"',folder)
        self.assertIn('folderSource?.takeIf{editable&&!live},folderLabel=true',folder)
        self.assertIn('FolderPreferences.tileHeight(size,settings.labels,expanded,LocalDensity.current.fontScale)',folder)
        self.assertIn('else if(folderLabel)Text(a.label,color=fg,fontSize=12.sp,lineHeight=16.sp,minLines=2,maxLines=2,',activity)
        # Five columns: the name uses the full width, so a word such as GoreeCloud is not broken.
        self.assertIn('padding(start=1.dp,end=1.dp,top=4.dp),letterSpacing=0.sp',activity)
        self.assertIn('BackHandler(onBack=close)',folder)
        self.assertIn('UserFolderPanel(selected,selectedPage',activity)
        self.assertIn('deferMenu=dragOrigin.startsWith("member:")',activity)
        self.assertIn('source=="member:$selected"',activity)
        self.assertIn('val folderCell=source.startsWith("member:")',activity)
        self.assertIn('if(source.startsWith("member:"))return transferFolderMember',activity)
        self.assertIn('FolderMemberTransfer.plan(key,sourceId,target.key',activity)
        self.assertIn('FolderMemberTransfer.eligibleTargets(key,sourceId',activity)
        self.assertIn('Text("Move to folder")',folder)
        self.assertIn("height(gridHeight)",folder)
        # Leaving a ranked page needs an answer first, and only the agreed change runs.
        self.assertIn("if(!rankingExitAgreed)rankingExit=retry",activity)
        self.assertIn("try{change()}finally{rankingExitAgreed=false}",activity)
        weather=(ROOT/"app/src/main/java/com/goreecloud/launcher/GlanceWeather.kt").read_text()
        self.assertIn("enabled(p)&&p[CONSENT]==true&&permission",weather)
        self.assertIn('const val PROVIDER="https://api.open-meteo.com"',weather)
        self.assertIn("require(configuration(config.lat,config.lon,config.fahrenheit)==config)",weather)
        location=(ROOT/"app/src/main/java/com/goreecloud/launcher/WeatherLocation.kt").read_text()
        self.assertIn("ACCESS_COARSE_LOCATION",location)
        self.assertNotIn("ACCESS_FINE_LOCATION",location)
        self.assertIn("continuation.invokeOnCancellation{signal.cancel()}",location)
        self.assertIn("WeatherLocation.resolve",activity)
        # Pausing requests for a menu must not blank an authorized reading.
        self.assertNotIn("}finally{value=WeatherDisplay()",activity)
        self.assertIn("LocationManagerCompat.isLocationEnabled(manager)",location)
        self.assertIn("instanceFollowRedirects=false",weather)
        self.assertIn("output.size()+n>MAX_BYTES",weather)
        self.assertIn("Lifecycle.State.RESUMED",activity)
        self.assertIn("continuation.invokeOnCancellation",weather)
        self.assertIn("SynchronousQueue<Runnable>()",weather)
        self.assertIn("withTimeoutOrNull(20_000L)",weather)
        self.assertIn("aborts.execute{runCatching{connection.disconnect()}}",weather)

    def test_home_editor_does_not_show_legacy_bottom_panel(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        self.assertNotIn('Text("Delete empty")',activity)
        self.assertNotIn('Editing recommendations switches to Manual',activity)
        self.assertIn('overview=false}else scope.launch',activity)
        self.assertIn('LauncherPresentation.darkStatusIcons(if(opaqueOverlay)light else DrawerSurface.light(drawerStyle,light),opaqueOverlay,backdrop)',activity)
        self.assertIn('contentDescription="Edit shortcuts"',activity)
        footer=activity[activity.index('val actions=listOf<Triple<String,String,()->Unit>>('):activity.index('.chunked(actionColumns)')]
        self.assertEqual(re.findall(r'Triple\("([^"]+)"',footer),['Wallpapers','Widgets','Settings','GoreeCloud AI'])
        # GoreeCloud AI is added in front, from Work first, and only where it is installed.
        self.assertIn('(listOfNotNull(ai?.let{Triple("GoreeCloud AI","goreecloud-ai"){overview=false;launchApp(it.key)}})+actions)',footer)
        self.assertIn("return find(if(workAvailable)workIndex.values else emptyList())?:find(apps)",activity)
        self.assertIn('TextButton(onClick={finishEditing();dragHint=""})',activity)
        self.assertIn('stableHome=true',activity)
        self.assertIn('HomeLayout.rows(maxHeight.value,grid.totalRows,iconSize,fontScale,homeRowGap(),grid.topBlockRows)',activity)
        self.assertNotIn('val widgetLimit=',activity)
    def test_folder_material_shared_and_portable(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        material=(base/"FolderSurface.kt").read_text()
        preferences=(base/"FolderPreferences.kt").read_text()
        backup=(base/"LayoutBackup.kt").read_text()
        self.assertIn('val labels:Boolean=true',preferences)
        self.assertIn('p["folder_labels"] as? Boolean?:true',preferences)
        self.assertIn('AppTile(a,size,settings.labels,ink',activity)
        self.assertIn('prefs.edit().putBoolean("folder_labels",!settings.labels).commit()',activity)
        self.assertIn('contentDescription=if(profile==null)a.label',activity)
        self.assertIn('val opacity:Int=100',preferences)
        self.assertIn('val opacityRange=80..100',preferences)
        self.assertIn('FolderPreferences.OPACITY to FolderPreferences.opacityRange',backup)
        self.assertIn('FolderSurfacePicker(FolderPreferences.from(prefs.all)',activity)
        self.assertIn('folderMaterial(shape,material)',activity)
        self.assertIn('folderPanelSurface(RoundedCornerShape(30.dp),material,',activity)
        self.assertIn('(if(material.opaque)shadow(elevation,shape) else this).folderMaterial(shape,material)',material)
        # Elevation on a transparent Surface renders its shadow over the painted material.
        for surface in re.findall(r'Surface\((?:[^(){}]|\([^()]*\))*?\{',activity):
            self.assertFalse('color=Color.Transparent' in surface and 'shadowElevation' in surface)
        start=activity.index('Surface(shape=RoundedCornerShape(30.dp),color=Color.Transparent')
        self.assertNotIn('shadowElevation',activity[start:activity.index('paneTitle',start)])
        self.assertIn('folderMaterial(initial.copy(tone=tone,opacity=opacity),scheme)',material)
        self.assertIn('save(tone,opacity)',material)

    def test_widget_options_and_editor_alignment(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        host=(base/"LauncherWidgetHost.kt").read_text()
        self.assertIn("LauncherWidgetHost(this, HOST_ID)",activity)
        self.assertIn("MotionEvent.ACTION_CANCEL",host)
        self.assertIn("ViewConfiguration.getLongPressTimeout()",host)
        self.assertIn("parent?.requestDisallowInterceptTouchEvent(true)",host)
        self.assertNotIn("reposition?.invoke(dx,dy)",host)
        # Icons, default items and widgets share one capture path and one landing calculation.
        self.assertNotIn("dispatchWidgetDrag",activity)
        self.assertIn('dragTargets[registration]=DragTarget(widgetBlock(slot)+":$id"',activity)
        self.assertIn("DisposableEffect(registration){onDispose{dragTargets.remove(registration)}}",activity)
        self.assertIn("HomeGrid.landBlock(",activity)
        self.assertIn("beginHold()",activity)
        self.assertIn("cancel.action=android.view.MotionEvent.ACTION_CANCEL",activity)
        self.assertIn("WidgetSlots.transferSlot",activity)
        self.assertIn("keepBlocks(editor,page)",activity)
        self.assertIn("WidgetOptionsRoute(widgetTarget,shareCount>1",activity)
        self.assertIn("target.matches(widgetId(target.page,target.slot))",activity)
        self.assertIn('Text("Remove widget?")',activity)
        self.assertIn("height(IntrinsicSize.Min)",activity)
        self.assertIn("minLines=2,maxLines=2",activity)
        self.assertEqual(activity.count('contentDescription="Add page"'),1)
        self.assertLess(activity.index('contentDescription="Add page"'),activity.index('Triple("Wallpapers","wallpaper"'))
    def test_drawer_labels_use_two_lines_without_changing_home_or_dock(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        layout=(base/"HomeLayout.kt").read_text()
        tile=activity[activity.index("private fun AppTile("):activity.index("private fun FolderTile(")]
        self.assertIn("if(fixedDrawerIcon)Text(a.label,color=fg,fontSize=12.sp,lineHeight=16.sp,minLines=2,maxLines=2",tile)
        self.assertIn("else Text(a.label,color=fg,fontSize=12.sp,letterSpacing=0.sp,maxLines=1,overflow=TextOverflow.Ellipsis,",tile)
        self.assertIn("val labelHeight=if(labels)ceil(40*scale).toInt() else 0",layout)
        self.assertIn("if(fixedDrawerIcon)Modifier.requiredSize(size.dp)",tile)
        self.assertIn("val dockTileHeight=DockLayout.tileHeight(dockLabels).dp",activity)
        self.assertIn("dockSurface(26.dp,dockStyle,activeWork).padding(horizontal=8.dp,vertical=5.dp)",activity)
        self.assertIn("ceil(24*scale).toInt()+8",layout)
        self.assertNotIn('else "All apps"',activity)
        drawer=activity[activity.index('val dismissSwipe='):activity.index('val searchQuery=query.trim()')]
        self.assertIn("Column(Modifier.fillMaxWidth().then(dismissSwipe)){\n                            DrawerBar(",drawer)
        self.assertLess(drawer.index("DrawerBar("),drawer.index('"All profiles"'))
        # Only the panel shows filters, and the bar says when one is on.
        self.assertIn("favoritesOnly||drawerCategory!=null||drawerProfile!=null",drawer)
        self.assertNotIn("FilterChip(",drawer)

    def test_universal_search_inline_clear_restores_focus(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        overlay=activity[activity.index("private fun UniversalSearchOverlay("):]
        clear=overlay[overlay.index('GlyphButton("Clear search","close")'):overlay.index('else Glyph("search",scheme.onSurfaceVariant,20.dp)')]
        self.assertIn('query="";resultFilter="all";invalidateAi()',clear)
        self.assertIn("clearFocusRequest++",clear)
        self.assertNotIn("focus.requestFocus()",clear)
        effect=overlay[overlay.index("LaunchedEffect(clearFocusRequest)"):overlay.index("LaunchedEffect(Unit)",overlay.index("LaunchedEffect(clearFocusRequest)"))]
        self.assertLess(effect.index("withFrameNanos{}"),effect.index("focus.requestFocus()"))
        self.assertIn("if(autoKeyboard)searchKeyboard?.show()",effect)
        self.assertIn("val searchKeyboard=LocalSoftwareKeyboardController.current",overlay)
        self.assertIn("alwaysShowTrailing=true",overlay)

    def test_universal_search_local_only(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        search=(base/"UniversalSearch.kt").read_text()
        self.assertIn("UniversalSearch.rank(query",activity)
        self.assertIn("hidden.toSet()",activity)
        self.assertIn("UniversalSearch.calculate(query)",activity)
        self.assertIn("UniversalSearch.matchingActions(query)",activity)
        self.assertIn("it.key !in excluded",search)
        self.assertIn("require(depth<=12)",search)
        self.assertIn("Local queries are not stored",activity)
    def test_drawer_icon_size_is_independent_of_search_height(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        self.assertIn("HomeLayout.drawerRowHeight(if(typing&&drawerBaseHeight>0)",activity)
        self.assertIn("tileHeight=cellHeight,stableHome=true,fixedDrawerIcon=true",activity)
        self.assertIn("if(fixedDrawerIcon)Modifier.requiredSize(size.dp)",activity)
        self.assertIn("HomeLayout.drawerColumns(maxWidth.value.toInt()",activity)
        self.assertNotIn("(maxHeight/drawerRows).coerceAtLeast(58.dp)",activity)
    def test_swipe_down_search_default(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        presentation=(base/"SearchPresentation.kt").read_text()
        self.assertIn('DEFAULT_SWIPE_DOWN="search"',presentation)
        self.assertIn('swipe_down_default_v2',activity)
        self.assertIn('downward&&action=="search"',activity)
        self.assertIn('closeDrawer();searchOverlay=searchMode',activity)
        self.assertIn('SearchPresentation.pullProgress(dy,70.dp.toPx())',activity)
        self.assertIn('finally{pullPreview=0f}',activity)
        self.assertIn('if(pullDown)Alignment.TopCenter',activity)
        self.assertIn('if(pullDown&&!reducedMotion)reveal.animateTo',activity)
    def test_universal_search_separated_from_drawer(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        presentation=(base/"SearchPresentation.kt").read_text()
        self.assertIn('?:PULL_DOWN',presentation)
        self.assertIn("UniversalSearchOverlay(mode,apps,hidden.toSet()",activity)
        self.assertIn("allApps.filter{it.key !in hidden}",activity)
        self.assertIn('var query by remember{mutableStateOf("")}',activity)
        self.assertIn('fun closeDrawer(){drawer=false;query=""',activity)
        self.assertIn('DrawerOrganization.matches(searchQuery',activity)
        self.assertIn('SetupOptions.gesturesFor(setting)',activity)
        self.assertNotIn('openUniversalSearch()',activity)
        self.assertNotIn('HomeSearchBar',activity)
        self.assertNotIn('UniversalSearch.calculate(searchQuery)',activity)
        self.assertNotIn('UniversalSearch.rank(searchQuery',activity)
        # The Home gesture is the only way in: no widget, shortcut or button.
        self.assertEqual(activity.count('searchOverlay=searchMode'),1)
        gesture=activity[activity.index('val currentGesture by'):activity.index('searchOverlay=searchMode')]
        self.assertLess(len(gesture),1200)
    def test_app_pin_and_opt_in_ai_boundaries(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        pin=(base/"AppPinStore.kt").read_text()
        ai=(base/"SearchAi.kt").read_text()
        self.assertIn('if(appLocked(key)){pinRequest=PinRequest(key,"launch");return}',activity)
        self.assertIn("AndroidKeyStore",pin)
        self.assertIn("MessageDigest.isEqual",pin)
        self.assertIn("count>=5",pin)
        self.assertIn('require(approved&&query.isNotBlank()',ai)
        self.assertIn("instanceFollowRedirects=false",ai)
        self.assertIn('data_collection","deny',ai)
        self.assertNotIn('GoreeCloud AI',ai)
        self.assertIn("aiConsent=query",activity)
        self.assertEqual(self.m.find("application").get(NS+"usesCleartextTraffic"),"false")
    def test_activity_owned_drag_and_sparse_positions(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        self.assertIn("override fun dispatchTouchEvent",activity)
        self.assertIn("MotionEvent.ACTION_CANCEL",activity)
        self.assertIn("DragTouchGate.Result.CAPTURE",activity)
        self.assertIn("if(drawer){keyboard?.hide();closeDrawer()}",activity)
        self.assertIn("HomeGrid.placeApp(grid,key,index,source==destination,unseenTiles(to))",activity)
        self.assertIn('Text("Drag-and-Drop Mode"',activity)
        self.assertIn('else "Edit Mode"',activity)
        self.assertIn("delay(650)",activity)
        self.assertNotIn('Drop on home page',activity)
    def test_editor_sparse_preview_and_drawer_search_controls(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        self.assertIn("val previewTiles=workspaceCells.getOrNull(index).orEmpty()",activity)
        self.assertNotIn('Text("Tap preview to open"',activity)
        self.assertIn('contentDescription="Home Editor page indicators"',activity)
        self.assertIn('deleteTarget=index;dialog="deletePage"',activity)
        self.assertIn("LauncherPresentation.editorPreviewWidth(maxWidth.value,maxHeight.value*.98f).dp",activity)
        self.assertIn("LauncherPresentation.editorActionColumns(maxWidth.value,LocalDensity.current.fontScale)",activity)
        self.assertIn(".chunked(actionColumns)",activity)
        self.assertIn("if(active||reducedMotion)1f",activity)
        self.assertIn('dialog="deletePage"',activity)

        self.assertIn('contentDescription="Drawer search query"',(ROOT/"app/src/main/java/com/goreecloud/launcher/DrawerBar.kt").read_text())
        self.assertIn("if(matches.isNotEmpty())drawerState.scrollToItem(0)",activity)
    def test_categorized_settings_sections_preserve_accessibility(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        settings=(base/"LauncherSettings.kt").read_text()
        search=(base/"UniversalSearchSettingsPage.kt").read_text()
        activity=(base/"HomeActivity.kt").read_text()
        self.assertIn("semantics{heading()}",settings)
        self.assertIn("clickable(role=Role.Button,onClick=onClick)",settings)
        self.assertNotIn("SearchSettingsGroup(",search)
        self.assertIn("SettingsHeader(title,back=",search)
        self.assertIn("toggleable(value=checked,role=Role.Switch",search)
        self.assertIn("Switch(checked=checked,onCheckedChange=null)",search)
        # A calm list of places first; a place shows names and values only, without a fill per row, and switches announce themselves.
        row=settings[settings.index("private fun SettingRow"):settings.index("/** Shared settings toolbar")]
        self.assertNotIn("surfaceContainer",row);self.assertNotIn("glyph(",row)
        self.assertIn("toggleable(value=entry.checked,role=Role.Switch",row)
        self.assertIn("Switch(checked=entry.checked,onCheckedChange=null)",row)
        # Homes come before what both share, less used settings wait behind one row, and search covers all of them.
        self.assertIn('if(section=="Homes")"Your homes"',settings);self.assertIn("SettingsCatalog.split(group.entries)",settings);self.assertIn('Text("More options"',settings)
        for scope in ('LAUNCHER("Launcher-wide"','PERSONAL("Personal"','WORK("Work"'):self.assertIn(scope,settings)
        self.assertIn("SettingScope.PERSONAL)",activity);self.assertIn("SettingScope.WORK)",activity)
        self.assertIn("BackHandler(enabled=query.isNotBlank()||open!=null)",settings)
        self.assertNotIn('Text("All settings")',settings)
        self.assertNotIn('category=entry.title',settings)
        self.assertIn("group.entries.filter{SettingsSearch.matches",settings)
        self.assertIn(".heightIn(min=64.dp)",settings)
        self.assertIn('SettingGroup("Dock"',activity)
        self.assertIn("+localSearchSettings{dialog=it}",activity)
        self.assertIn("LauncherSearchField(query",settings)
        self.assertIn("SettingsHeader(",settings)
        self.assertIn("SettingsHeader(title,back=",search)
        self.assertIn('SettingEntry("GoreeCloud Search server"',activity)
        self.assertIn('SettingEntry("Web search"',activity)
        # Every existing settings category is exposed once by the landing catalog.
        import re
        expected=re.findall(r'SettingGroup\("([^"]+)"',activity)
        actual=re.findall(r'Category\("([^"]+)"',settings)
        self.assertCountEqual(expected,actual)
        self.assertEqual(len(actual),len(set(actual)))
        self.assertNotIn("Mango PRO",settings)
    def test_dock_material_default_and_shared_preview(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        layout=(base/"DockLayout.kt").read_text()
        appearance=(base/"DockAppearance.kt").read_text()
        activity=(base/"HomeActivity.kt").read_text()
        self.assertIn('const val DEFAULT_STYLE="frosted"',layout)
        for style in ("frosted","dark","tinted","glass","clear_glass","light","solid","transparent"):
            self.assertIn('"'+style+'" to ',layout)
        self.assertIn("DockAppearancePicker(dockStyle",activity)
        self.assertIn("dockMaterial(radius,style",activity)
        self.assertIn("dockMaterial(8.dp,id,darkSurface)",appearance)
        self.assertIn("dockInk(dockStyle)",activity)
        self.assertIn("selectable(selected=active,role=Role.RadioButton",appearance)
        self.assertIn('contentDescription="Dock style choices"',appearance)
        self.assertIn('contentDescription="Dock style: "+label',appearance)
        self.assertIn('putString("dock_style",value).commit()',activity)

    def test_packaged_license_source_bytes(self):
        import package_notices as notices
        for entry,source in notices.NOTICES.items():
            self.assertEqual((ROOT/"app/src/main"/entry).read_bytes(),(ROOT/source).read_bytes())
    def test_about_uses_installed_version(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        self.assertIn("packageManager.getPackageInfo(packageName,0).versionName",activity)
        self.assertNotIn('Text("0.20.3 · Release candidate"',activity)
        self.assertIn('LauncherMark(56.dp)',activity)
    def test_app_icon_is_the_approved_one(self):
        listed=re.findall(r"(?m)^([0-9a-f]{64})  (\S+)$",(ROOT/"docs/brand/launcher-source.txt").read_text())
        self.assertEqual(len(listed),5)
        self.assertIn("Modifier.requiredSize(size*1.5f)",(ROOT/"app/src/main/java/com/goreecloud/launcher/SetupWizard.kt").read_text())
        for digest,path in listed:self.assertEqual(hashlib.sha256((ROOT/path).read_bytes()).hexdigest(),digest,path)
    def test_app_adds_one_to_five_safe_widgets(self):
        manifest=ET.parse(ROOT/"app/src/main/AndroidManifest.xml").getroot();A="{http://schemas.android.com/apk/res/android}"
        found=[r for r in manifest.iter("receiver") if any(m.get(A+"name")=="android.appwidget.provider" for m in r.iter("meta-data"))]
        self.assertTrue(1<=len(found)<=5,len(found));self.assertEqual({r.get(A+"name") for r in found},{".GlanceWidget",".FavoritesWidget"})
        for r in found:self.assertEqual(r.get(A+"exported"),"false")
        launch=next(a for a in manifest.iter("activity") if a.get(A+"name")==".WidgetLaunchActivity");self.assertEqual(launch.get(A+"exported"),"false")
        code=(ROOT/"app/src/main/java/com/goreecloud/launcher/LauncherWidgets.kt").read_text()
        self.assertEqual(code.count("PendingIntent.get"),code.count("PendingIntent.FLAG_IMMUTABLE"))
        for word in ("GlanceWeather.fetch","WeatherLocation.resolve","URL("):self.assertNotIn(word,code)
        res=ROOT/"app/src/main/res"
        for name in ("glance","favorites"):
            info=ET.parse(res/f"xml/widget_{name}.xml").getroot();self.assertEqual(info.get(A+"previewImage"),f"@drawable/widget_preview_{name}")
            for folder in ("drawable-nodpi","drawable-night-nodpi"):self.assertTrue((res/folder/f"widget_preview_{name}.webp").is_file())
    def test_empty_dock_offers_apps(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        self.assertIn('if(dragSource==null&&list(dockKey()).isEmpty()&&homeApps().isNotEmpty())Row(',activity)
        self.assertIn('Text("Add apps to your dock"',activity)

    def test_centered_dock_and_immediate_hold(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        self.assertIn("DockLayout.occupiedSlots(items.size,capacity)",activity)
        self.assertIn("Modifier.width(dockSlotWidth)",activity)
        self.assertIn('(dialog=="app"||dialog=="folderMenu"||dialog=="companionOptions")&&iconHoldActive',activity)
        self.assertIn('if(dialog=="app"){',activity)
        self.assertIn("Layout(content=content",activity)
        self.assertEqual(activity.count("AppContextMenu(app(selected)"),1)
        self.assertNotIn("PopupPositionProvider",activity)
        self.assertIn('BackHandler(enabled=!holding,onBack=close)',activity)
        self.assertIn('contentDescription="App shortcut actions"',activity)
        self.assertIn('val menuHeight=LauncherPresentation.menuMaxHeightDp(maxHeight.value).dp',activity)
        self.assertIn('.width(LauncherPresentation.menuWidthDp(tileColumns,maxWidth.value).dp).heightIn(max=menuHeight)',activity)
        self.assertIn('Column(Modifier.weight(1f,fill=false).fillMaxWidth().clipToBounds().semantics{contentDescription="App shortcut actions"}.verticalScroll(rememberScrollState()))',activity)
        # Open only at the final size, so late shortcuts cannot move an anchored panel.
        self.assertIn('if(offset!=null&&nativeActions!=null)child.place(x,y)',activity)
        menu=activity[activity.index("private fun AppContextMenu"):activity.index("private fun PinDialog")]
        self.assertIn('IconButton(onClick=close,modifier=Modifier.size(48.dp).semantics{contentDescription=if(folder)"Close folder shortcuts" else "Close app shortcuts"})',menu)
        self.assertLess(menu.index('contentDescription=if(folder)"Close folder shortcuts" else "Close app shortcuts"'),menu.index('contentDescription="App shortcut actions"'))
        hold=activity[activity.index("private fun iconHoldModifier"):activity.index("private fun AppTile")]
        member=hold[hold.index("if(deferMenu)"):hold.index("beginHold()")]
        ordinary=hold[hold.index("beginHold()"):]
        self.assertLess(ordinary.index("menu()"),ordinary.index("waitForUpOrCancellation()"))
        self.assertIn("waitForUpOrCancellation()?.let{it.consume();menu()}",member)
    def test_all_app_launches_share_recording_and_consent(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        launch=activity[activity.index("private fun launchVerified"):activity.index("private fun appInfo")]
        self.assertLess(launch.index("startMainActivity"),launch.index("recordSuccessfulLaunch(key)"))
        self.assertIn('editor.putString("local_launch_history",UsageRank.encode(UsageRank.next(localUsageRecords(),key,now)))',launch)
        self.assertNotIn('!key.startsWith("profile:")',launch)
        self.assertIn("UsageRank.recommendations(eligible,excluded+pinned,localUsageRecords(),homeMode(page),HomeDefaults.homeCount(columns))",activity)
        rank=(ROOT/"app/src/main/java/com/goreecloud/launcher/UsageRank.kt").read_text()
        self.assertIn("rank(eligible.filterNot{it in excluded},records,mode).take",rank)
        self.assertIn("drawerSort,localUsageRecords()",activity)
        self.assertIn("val now=System.currentTimeMillis()",launch)
        self.assertIn("val saved=editor.commit();revision++",launch)
        self.assertIn("val workspaceCells=remember(rev,apps,appsLoading,appsLoadFailed,count,columns,rows,related,profileRevision,hasPersonalCatalog,relatedCatalogRevision,editing)",activity)
        self.assertIn("val cells=workspaceCells[index]",activity)
        self.assertIn("DrawerOrganization.orderBy(filtered.map",activity)
        self.assertIn("DrawerOrganization.effectiveSort",activity)
        self.assertIn("onLaunch={appKey->searchOverlay=null;launchApp(appKey)}",activity)

    def test_automatic_home_does_not_flash_manual_or_invalidate_stable_profiles(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        display=activity[activity.index("private fun displayedTiles"):activity.index("private fun pageTiles")]
        self.assertIn('if(!autoPage(page))return manual',display)
        self.assertIn("if(!rankingReady(page))return pinned",display)
        self.assertIn("workAvailable&&relatedCatalog!=null else AppRefreshPolicy.automaticHomeReady(hasPersonalCatalog,relatedCatalog!=null)",activity)
        self.assertNotIn("pendingCatalog(appsLoading,appsLoadFailed))return manual",display)
        resume=activity[activity.index("override fun onResume()"):activity.index("override fun onDestroy()")]
        self.assertIn("invalidateRelatedOnResume(profileCallbackRegistered,lastResumeProfileScope,scope)",resume)
        self.assertNotIn("revision++;profileRevision++",resume)
        self.assertIn("relatedCatalogRevision==profileRevision",activity)
        self.assertIn("if(user==android.os.Process.myUserHandle())loadApps() else profileRevision++",activity)
        self.assertIn("ensureActive();apps=loaded;hasPersonalCatalog=true",activity)
        self.assertIn("automaticHomeReady(hasPersonalCatalog,currentRelated()!=null)",activity)
        self.assertIn("if(isWorkPage(page))workAvailable&&currentRelated()!=null else",activity)
        self.assertIn("filter(::autoPage).all{rankingSavable(it)}",activity)
        for guard in ("allowAutomaticPageEdit(page)","allowAutomaticPageEdit(primary)","allowAutomaticPageEdit(source,target)","allowAutomaticPageEdit(from,t.page)","allowAutomaticPageEdit(from,to,if(dissolve)memberPage else null)"):
            self.assertIn(guard,activity)

    def test_profile_search_grid_and_local_history(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        discovery=(base/"SearchDiscovery.kt").read_text()
        self.assertIn('SearchDiscovery.tabs.forEach',activity)
        self.assertIn('SearchResultTile(entry,searchIconSize',activity)
        self.assertIn('Modifier.requiredSize(size.dp)',activity)
        self.assertIn('Modifier.align(Alignment.TopStart)',activity)
        self.assertIn('launcher.getActivityList(null,user)',activity)
        self.assertIn('launcher.startMainActivity(component,user,null,opening(key))',activity)
        self.assertIn('!users.isQuietModeEnabled(user)',activity)
        self.assertIn('users.isUserUnlocked(user)',activity)
        self.assertIn('getBoolean(SearchDiscovery.HISTORY_ENABLED,SearchDiscovery.DEFAULT_HISTORY_ENABLED)',activity)
        self.assertIn('const val DEFAULT_HISTORY_ENABLED=true',discovery)
        self.assertIn('SearchDiscovery.component(key)',activity)
        self.assertIn('val tabs=listOf("Frequent","Recent","New/Updated")',discovery)
        self.assertNotIn('ACCESS_HIDDEN_PROFILES',(ROOT/"app/src/main/AndroidManifest.xml").read_text())
    def test_drawer_related_profiles_are_separate_and_ephemeral(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        manifest=(ROOT/"app/src/main/AndroidManifest.xml").read_text()
        for required in ('relatedApps().entries','relatedCatalogRevision==profileRevision','registerCallback(profileCallback',
                         'unregisterCallback(profileCallback)','ACTION_MANAGED_PROFILE_UNAVAILABLE',
                         'ACTION_MANAGED_PROFILE_UNLOCKED','SearchDiscovery.visible(profileEntries.map{it.entry}',
                         'it.entry.profile==drawerProfile','profile=relatedProfile','DrawerChoice("Personal"','DrawerChoice("All profiles"'):
            self.assertIn(required,activity)
        self.assertNotIn("ACCESS_HIDDEN_PROFILES",manifest)
        self.assertNotIn("QUERY_ALL_PACKAGES",manifest)
        self.assertIn('profileAvailable(launcher,user)&&launcher.isActivityEnabled(component,user)',activity)

    def test_search_history_is_independent_and_revocable(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        reader=activity[activity.index("private fun searchRecords()"):activity.index("private fun appLocked(")]
        self.assertIn("if(!searchHistoryEnabled())return emptyMap()",reader)
        self.assertIn("SearchDiscovery.HISTORY_KEY",reader)
        self.assertNotIn("local_launch_history",reader)
        setter=activity[activity.index("private fun setSearchHistory("):activity.index("private fun searchRecords()")]
        self.assertIn("if(!enabled||!searchHistoryEnabled())editor.remove(SearchDiscovery.HISTORY_KEY)",setter)
        self.assertIn("val saved=editor.commit()",setter)
        self.assertIn("if(!saved)",setter)
        self.assertIn('remove("local_launch_history").remove(SearchDiscovery.HISTORY_KEY).commit()',activity)
    def test_badges_opt_in_and_profile_scoped(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        listener=(base/"NotificationBadges.kt").read_text()
        self.assertIn("NotificationBadge(badgeCount(a.key),Modifier.align(Alignment.TopEnd))",activity)
        self.assertIn("Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS",activity)
        self.assertIn("Settings.ACTION_APPLICATION_DETAILS_SETTINGS",activity)
        self.assertIn("notificationAccessHelp",activity)
        self.assertIn("allow restricted settings for Launcher",activity)
        self.assertIn("getBoolean(NotificationBadges.ENABLED,false)",listener)
        self.assertIn("r.canShowBadge()",listener)
        self.assertIn("users.getSerialNumberForUser(user)",listener)
        self.assertIn("NotificationBadges.clear()",listener)
        self.assertNotIn(".extras",listener)
        self.assertNotIn("java.net",listener)
        self.assertIn("Request Android Home role",activity)
    def test_onboarding_palette_and_privacy_copy(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        palette=(base/"LauncherPalette.kt").read_text()
        wizard=(base/"SetupWizard.kt").read_text()
        activity=(base/"HomeActivity.kt").read_text()
        self.assertIn("GoreeCloudExpressiveTheme(darkTheme=!light,accent=GoreeAccent.Lagoon",activity)
        self.assertIn("dynamicWallpaperColors=false,reduceMotion=reducedMotion",activity)
        self.assertIn("val scheme=MaterialTheme.colorScheme",activity)
        self.assertNotIn("MaterialTheme(colorScheme=scheme)",activity)
        self.assertIn('implementation(project(":gc-ui-compose"))',(ROOT/"app/build.gradle.kts").read_text())
        self.assertIn('file("vendor/gc-ui/gc-ui-compose")',(ROOT/"settings.gradle.kts").read_text())
        self.assertIn("launcherColorScheme(context,false)",wizard)
        for role in ("primaryContainer","secondaryContainer","tertiaryContainer"):
            self.assertIn(role+"=selected",palette)
        self.assertIn("surfaceVariant=raised,onSurfaceVariant=muted",palette)
        self.assertIn("primaryContainer=selected,onPrimaryContainer=onSelected",palette)
        self.assertNotIn("No account, network access",wizard)
        self.assertIn("optional AI sends only a question you explicitly approve",wizard)
    def test_gc_ui_pinned_source_and_generated_resources(self):
        import gc_ui_tokens as t
        import json
        source=(t.VENDOR/"gc.tokens.json").read_bytes()
        lock=json.loads((t.VENDOR/"source.json").read_text())
        self.assertEqual(t.render(source,lock),t.OUT.read_text())
        t.verify_native_module()
        for data,invalid in ((source+b" ",lock),(source,lock|{"commit":"main"}),(source,lock|{"repository":"wrong"})):
            with self.assertRaises(ValueError):
                t.render(data,invalid)
    def test_gc_ui_native_module_rejects_incomplete_or_modified_import(self):
        import gc_ui_tokens as t
        import json
        import shutil
        import tempfile
        from unittest.mock import patch
        from pathlib import Path
        with tempfile.TemporaryDirectory() as tmp:
            vendor=Path(tmp)/"gc-ui"
            shutil.copytree(t.VENDOR,vendor,ignore=shutil.ignore_patterns("build",".gradle"))
            lock_path=vendor/"native-module-lock.json"
            original=lock_path.read_text()
            lock=json.loads(original)
            theme="src/main/java/com/goreecloud/ui/material3/GoreeCloudExpressiveTheme.kt"
            with patch.object(t,"VENDOR",vendor):
                t.verify_native_module()
                for invalid in (lock|{"commit":"0"*40},
                                lock|{"files":{k:v for k,v in lock["files"].items() if k!=theme}}):
                    lock_path.write_text(json.dumps(invalid))
                    with self.assertRaises(ValueError):
                        t.verify_native_module()
                lock_path.write_text(original)
                target=vendor/"gc-ui-compose"/theme
                data=target.read_bytes()
                target.write_bytes(data+b"\n")
                with self.assertRaises(ValueError):
                    t.verify_native_module()
                target.write_bytes(data)
                extra=target.with_name("Unexpected.kt")
                extra.write_text("// unexpected source")
                with self.assertRaises(ValueError):
                    t.verify_native_module()
                extra.unlink()
                t.verify_native_module()
    def test_selection_palette_text_contrast(self):
        colors={n.attrib["name"]:n.text for n in ET.parse(ROOT/"app/src/main/res/values/gc_colors.xml").getroot()}
        def rgb(hex):
            return tuple(int(hex[i:i+2],16)/255 for i in (1,3,5))
        def luminance(values):
            return sum(w*(x/12.92 if x<=.04045 else ((x+.055)/1.055)**2.4) for w,x in zip((.2126,.7152,.0722),values))
        for theme in ("light","dark"):
            c=lambda role:rgb(colors["gc_"+theme+"_"+role])
            selected=c("infoContainer")
            for role in ("onSurface","onSurfaceMuted","info"):
                dark,light=sorted((luminance(selected),luminance(c(role))))
                self.assertGreaterEqual((light+.05)/(dark+.05),4.5,(theme,role))
            for fg,bg in (("onInfo","info"),("onInfoContainer","infoContainer"),("onError","error"),("onSurfaceMuted","surfaceRaised"),("onSurface","surface"),("onSurface","canvas")):
                dark,light=sorted((luminance(c(fg)),luminance(c(bg))))
                self.assertGreaterEqual((light+.05)/(dark+.05),4.5,(theme,fg,bg))
    def test_search_glyphs_and_app_first_results(self):
        activity=(ROOT/"app/src/main/java/com/goreecloud/launcher/HomeActivity.kt").read_text()
        tile=activity[activity.index("private fun SearchResultTile"):activity.index("/** Translucent tint")]
        for glyph in ("person","briefcase","profiles"):
            self.assertIn('"'+glyph+'"',tile)
        self.assertNotIn('Text(glyph',tile)
        self.assertIn("Alignment.TopStart",tile)
        self.assertIn("Alignment.TopEnd",tile)
        self.assertIn("SearchDiscovery.labelLines",tile)
        self.assertIn("softWrap=false",tile)
        search=activity[activity.index("private fun UniversalSearchOverlay"):activity.index("private fun SearchResultTile")]
        self.assertIn("SearchDiscovery.columns",search)
        self.assertIn("SearchDiscovery.suggestionLimit",search)
        self.assertIn("imePadding()",search)
        self.assertNotIn("HorizontalDivider(color=scheme.outlineVariant)",search)
        self.assertIn("weight(1f,fill=immersive)",search)
        self.assertNotIn("430.dp else 500.dp).fillMaxHeight()",search)
        self.assertIn("if(immersive)Modifier.fillMaxHeight() else Modifier",search)
        self.assertIn('if(!appsEnabled)emptyList() else if(query.isBlank())matched.take(SearchDiscovery.suggestionLimit(gridColumns))',search)
        # The first match has its own row; every other match stays available.
        self.assertIn('matched.drop(1).take(SearchConversions.appLimit(matched.size-1,gridColumns,true,compactApps,expandedApps))',search)
        self.assertIn('expandedApps=!expandedApps',search)
        self.assertIn('prefs.getBoolean(SearchConversions.COMPACT,false)',search)
        self.assertIn('if(conversionsEnabled)SearchConversions.convert(query) else null',search)
    def test_unified_search_settings_and_session_credentials(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        page=(base/"UniversalSearchSettingsPage.kt").read_text()
        # Founder, December 23, 2026: no settings button in the search bar. Settings are found by typing, and never open behind it.
        self.assertNotIn('"Universal Search Settings"',activity)
        self.assertIn('onSetting={title->searchOverlay=null;settingsQuery=title;settingsOpen=true}',activity)
        self.assertIn('{searchOverlay=null;settingsQuery="";settingsOpen=true}',activity)
        self.assertIn('(searchOverlay!=null&&!opaqueOverlay)',activity)
        self.assertIn('if(!expandedAnswer&&!fileSearch)Dialog',activity)
        self.assertIn('if(contactsEnabled&&contactsGranted',activity)
        self.assertIn('if(shortcutsEnabled&&shortcutGranted',activity)
        # Work shortcuts start in the Work profile, and only while their app is visible and unlocked.
        self.assertIn("val user=if(shortcut.work)workUser()?:return false else android.os.Process.myUserHandle()",activity)
        self.assertIn("if(owner.none{!appLocked(it.key)}||shortcut.pkg in list(\"hidden\")",activity)
        self.assertNotIn('UniversalSearchSettingsPage(',activity+page)
        self.assertIn('localSearchSettings{dialog=it}',activity)
        self.assertIn('SettingEntry("Configure AI Support"',activity)
        upgrade=(ROOT/"tests/upgrade_smoke.py").read_text()
        self.assertIn('def open_ai_credentials(unified):',upgrade)
        self.assertIn('find("1 matching setting")',upgrade)
        self.assertIn('find("AI Support configuration")',upgrade)
        self.assertIn('find("Configured")',upgrade)
        self.assertIn('SettingEntry("GoreeCloud Search server"',activity)
        self.assertIn('SettingEntry("Web search"',activity)
        self.assertIn('{open("searchServer")}',activity)
        self.assertIn('putString(WebSearchEngine.ORIGIN_KEY,next).commit()',activity)
        self.assertIn('SearchServerEditor(',page)
        editor=activity[activity.index("private fun SearchCredentialEditor"):activity.index("private fun UniversalSearchOverlay")]
        self.assertIn('securePolicy=androidx.compose.ui.window.SecureFlagPolicy.SecureOn',editor)
        self.assertIn('SearchAiCredentialsPage(',editor)
        self.assertIn('if(rememberKey)openRouterVault.save(config) else openRouterVault.clear()',editor)
        self.assertIn('searchSessionAi=if(rememberKey)null else config',editor)
        search=activity[activity.index("private fun UniversalSearchOverlay"):activity.index("private fun SearchResultTile")]
        self.assertIn('DisposableEffect(Unit){onDispose{searchSessionAi=null}}',search)
        self.assertIn('val aiConfig=searchSessionAi?:savedAi',search)
        self.assertIn('LaunchedEffect(aiConfigVersion)',search)
        for label in ("Pull-down · On-device","Installed or updated · other profiles use available install dates","Optional AI","Off · local search only",'Text("AI Support"','Text("Enable")'):
            self.assertNotIn(label,search)
        for v in ("historyEnabled","appsEnabled","contactsEnabled","webOrigin","calculatorEnabled","resultOrder","directAi"):
            self.assertIn("var "+v+" by remember(revision)",search)
        self.assertIn('if(calculatorEnabled)UniversalSearch.calculate(query) else null',activity)
        self.assertIn('if(actionsEnabled)UniversalSearch.matchingActions(query) else emptyList()',activity)
        self.assertIn('setSearchHistory(!searchHistoryEnabled())',activity)
        self.assertIn('PasswordVisualTransformation()',page)
        self.assertIn('KeyboardType.Password',page)
        self.assertIn('toggleable(value=checked,role=Role.Switch',page)
        self.assertIn('SearchAi.valid(SearchAi.Config(model.trim(),token.trim()))',page)
        self.assertNotIn('rememberSaveable',page)
        self.assertNotIn('SharedPreferences',page)
        self.assertNotIn('SearchAi.ask(',page)
    def test_local_sources_and_explicit_web_search(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        native=(base/"NativeSearchSources.kt").read_text()
        activity=(base/"HomeActivity.kt").read_text()
        for key in ("apps","contacts","shortcuts","calculator","actions"):
            self.assertIn('getBoolean("search_'+key+'_enabled",true)',activity)
        self.assertIn("contactsGranted(context)",native)
        self.assertIn("hasShortcutHostPermission()",native)
        self.assertIn("Process.myUserHandle()",native)
        self.assertIn("s.`package` in allowed",native)
        self.assertIn("contactPermission.launch(android.Manifest.permission.READ_CONTACTS)",activity)
        self.assertIn("NativeSearchSources.webUri(current,query)",activity)
        self.assertIn("getBoolean(WebSearchEngine.ENABLED_KEY,true)",activity)
        self.assertIn("val webEnabled = webRequested",activity)
        self.assertIn("putString(WebSearchEngine.ORIGIN_KEY,next).commit()",activity)
        self.assertNotIn('getBoolean("search_web_enabled"',activity)
        backup=(base/"LayoutBackup.kt").read_text()
        self.assertNotIn("search_web_origin",backup)
        self.assertNotIn("WebSearchEngine.ORIGIN_KEY",backup)
        self.assertNotIn("WebSearchEngine.ENABLED_KEY",backup)
        self.assertNotIn("SearchAi.ask",native)
        self.assertNotIn("SharedPreferences",native)
    def test_openrouter_encrypted_storage_and_explicit_web(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        vault=(base/"OpenRouterVault.kt").read_text()
        ai=(base/"SearchAi.kt").read_text()
        activity=(base/"HomeActivity.kt").read_text()
        for part in ("AndroidKeyStore","AES/GCM/NoPadding","setRandomizedEncryptionRequired(true)","encrypted_config"):
            self.assertIn(part,vault)
        self.assertIn('openRouterVault.save(config)',activity)
        self.assertIn('openRouterVault.clear()',activity)
        self.assertIn('if(web){',ai)
        self.assertIn('openrouter:web_search',ai)
        self.assertIn('step_count_is',ai)
        self.assertIn('put("zdr",true)',ai)
        self.assertIn('put("require_parameters",true)',ai)
        self.assertIn("SearchAi.details(answer)",activity)
        self.assertIn('url_citation',ai)
        self.assertIn('SearchAi.safeSource(source.url)',activity)
        self.assertIn('https://openrouter.ai/api/v1/key',ai)
        self.assertNotIn("openrouter_vault",(base/"LayoutBackup.kt").read_text())
    def test_ai_answer_reader_and_optional_consent(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        formatter=(base/"AiAnswerFormat.kt").read_text()
        self.assertIn('if(query.isNotBlank()&&(webEnabled||aiEnabled))',activity)
        self.assertIn('getBoolean("search_ai_direct",false)',activity)
        self.assertIn('if(directAi&&!useWeb)requestAnswer(query,false) else aiConsent=query',activity)
        self.assertIn('Text("Read full answer")',activity)
        self.assertIn('if(initialSearchFocus)',activity)
        self.assertIn('if(!aiGate.complete(ticket)||!aiEnabled||query!=question||aiAnswerQuery!=question)return@launch',activity)
        self.assertIn('val ticket=aiGate.begin()?:return',activity)
        self.assertIn('aiGate.invalidate();aiConsent=null',activity)
        self.assertIn('if(aiBusy||!aiEnabled||question.isBlank()||question!=query)return',activity)
        self.assertIn('Text(question,Modifier.padding(12.dp)',activity)
        self.assertIn('Text(formatAiAnswer(aiAnswer)',activity)
        self.assertIn('buildAnnotatedString',formatter)
        self.assertIn('FontFamily.Monospace',formatter)
        self.assertNotIn('WebView',formatter)
    def test_search_order_and_native_gesture_actions(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        self.assertIn("SearchOrder.sections(resultOrder)",activity)
        self.assertIn('putString("search_result_order",SearchOrder.sanitize(v))',activity)
        self.assertIn('"search_result_order" to SearchOrder.labels.keys',(base/"LayoutBackup.kt").read_text())
        self.assertIn('"device_settings" -> runCatching{startActivity(Intent(Settings.ACTION_SETTINGS))}',activity)
        self.assertIn('"notification_access" -> openNotificationAccess()',activity)
    def test_native_icon_swipe_and_web_providers(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        self.assertIn("iconSwipeAction(target.key)",activity)
        self.assertIn("if(action!=null)launchApp(action)",activity)
        self.assertIn("acceptsSwipe={source->tip==null&&settled&&!drawer&&!editing",activity)
        engine=(base/"WebSearchEngine.kt").read_text()
        self.assertNotIn("const val ENDPOINT",engine)
        self.assertNotIn("goreecloud.com",engine)
        # Only the connected GoreeCloud Search server, then Startpage. The query leaves only on a tap.
        self.assertIn('if (server.isNullOrBlank()) FALLBACK else requireNotNull(origin(server))',engine)
        self.assertIn('fun available(server: String?) = !configured(server) || origin(server) != null',engine)
        self.assertNotIn('origin(server)?.let { "$it/search?q=" } ?: FALLBACK',engine)
        self.assertIn('const val FALLBACK = "https://www.startpage.com/sp/search?query="',engine)
        # No preset endpoint: only the explicit Startpage constant is a literal URL.
        self.assertEqual(re.findall(r'"https://[^"\s]+',engine),['"https://www.startpage.com/sp/search?query='])
        self.assertEqual(activity.count("NativeSearchSources.webUri("),1)
        web_action=activity.split("fun openWeb(){",1)[1].split("if(!expandedAnswer",1)[0]
        guards=['val current=prefs.getString(WebSearchEngine.ORIGIN_KEY,null)',
                'if(!prefs.getBoolean(WebSearchEngine.ENABLED_KEY,true))return',
                'if(!WebSearchEngine.available(current))',
                'if(current!=webOrigin)',
                'startActivity(Intent(Intent.ACTION_VIEW,NativeSearchSources.webUri(current,query)))']
        for guard in guards:
            self.assertIn(guard,web_action)
        positions=[web_action.index(guard) for guard in guards]
        self.assertEqual(positions,sorted(positions))
        self.assertIn('mutableStateOf(prefs.getString(WebSearchEngine.ORIGIN_KEY,null))',activity)
        self.assertNotIn('mutableStateOf(WebSearchEngine.origin(prefs.getString(WebSearchEngine.ORIGIN_KEY,null)))',activity)
        self.assertIn('if(hasSavedOrigin)TextButton(onClick={save("")})',(base/"UniversalSearchSettingsPage.kt").read_text())
        # Keyboard submission is local. Only the labeled web row may open the browser.
        keyboard=activity.split('GlyphButton("Close Universal Search","close",dismiss)},onSearch={',1)[1].split('},alwaysShowTrailing=true)',1)[0]
        self.assertIn("matched.firstOrNull()?.takeIf{appsEnabled&&query.isNotBlank()}",keyboard)
        self.assertIn("searchKeyboard?.hide()",keyboard)
        self.assertIn("if(first!=null)onLaunch(first.entry.key)",keyboard)
        for remote in ("openWeb","webUri","startActivity","ACTION_VIEW"):
            self.assertNotIn(remote,keyboard)
        self.assertEqual(activity.count("openWeb"),2)  # Declaration and explicit action.
        self.assertRegex(activity,r'if\(webEnabled\)CompactRow\("Search .*?,::openWeb\)')
        self.assertIn('uri.userInfo == null && uri.rawQuery == null && uri.rawFragment == null',engine)
        self.assertIn('uri.scheme.equals("https", ignoreCase = true)',engine)
        self.assertNotIn("webEngine",activity)
        self.assertNotIn("Web search engine",(base/"UniversalSearchSettingsPage.kt").read_text())
        self.assertIn('CompactRow("Search ${WebSearchEngine.label(webOrigin)}"',activity)
        self.assertNotIn("search.brave.com",engine)
        self.assertNotIn("duckduckgo.com",engine)
        self.assertNotIn("google.com",engine)
        self.assertNotIn("bing.com",engine)
        self.assertIn("FLAG_MATCH_PINNED",(base/"NativeSearchSources.kt").read_text())
    def test_compact_search_filters_and_profile_distinctions(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        activity=(base/"HomeActivity.kt").read_text()
        page=(base/"UniversalSearchSettingsPage.kt").read_text()
        self.assertIn('SearchFilter.allowed(effectiveFilter,it)',activity)
        self.assertIn('SearchFilter.showProfileBadge(profile,duplicate,standardBadges)',activity)
        self.assertIn('getBoolean("search_standard_badges",false)',activity)
        self.assertIn('SettingEntry("Search result order"',activity)
        self.assertIn('item("Search presentation"',activity)
        self.assertNotIn('SearchSettingChoice(',page)
    def test_badge_resume_refresh_and_release_preflight(self):
        base=ROOT/"app/src/main/java/com/goreecloud/launcher"
        listener=(base/"NotificationBadges.kt").read_text()
        for part in ("activeListener","listener.scheduleRefresh()","handler.removeCallbacks(refreshTask)","NotificationBadges.detach(this)","refreshQueued=false"):
            self.assertIn(part,listener)
        activity=(base/"HomeActivity.kt").read_text()
        badge=activity.split("private fun badgeCount(key:String):Int{",1)[1].split("@Composable",1)[0]
        self.assertLess(badge.index("NotificationBadges.connected.value"),badge.index("!NotificationBadges.granted(this)"))
        self.assertLess(badge.index("NotificationBadges.counts.value"),badge.index("!NotificationBadges.granted(this)"))
        self.assertIn("if(!NotificationBadges.isCurrent(this))return",listener)
        workflow=(ROOT/".github/workflows/android.yml").read_text()
        self.assertIn(":app:assembleRelease :app:lintRelease",workflow)
        self.assertIn("tests/release_gate.py",workflow)
        self.assertNotIn("path: app/build/outputs/apk/release",workflow)
    def test_launcher_icon_packaged(self):
        self.assertEqual(self.m.find("application").get(NS+"icon"), "@mipmap/ic_launcher")
        self.assertTrue((ROOT/"app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml").is_file())
if __name__ == "__main__":
    unittest.main()
