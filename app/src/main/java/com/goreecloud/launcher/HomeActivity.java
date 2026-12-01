package com.goreecloud.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;
import java.text.Collator;

public final class HomeActivity extends Activity {
    private int canvas, surface, raised, text, muted, accent;
    private android.content.SharedPreferences prefs;
    private final ArrayList<App> apps = new ArrayList<>();
    private LinearLayout root;
    private FrameLayout frame;
    private boolean drawer;
    private EditText search;
    private GridLayout appGrid;
    private float downX, downY;
    private boolean receiverRegistered;
    private static final String PREFS = "local_home";
    private static final String HOME = "home", DOCK = "dock", HIDDEN = "hidden";
    private record App(ComponentName component, String label, android.graphics.drawable.Drawable icon) {
        String key() { return component.flattenToString(); }
    }
    private final BroadcastReceiver changes = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            loadApps();
            if (drawer && search != null) fillDrawer(search.getText().toString()); else home();
        }
    };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED); filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED); filter.addDataScheme("package");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(changes, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(changes, filter);
        receiverRegistered = true;
        loadApps(); seed(); home();
    }
    @Override protected void onResume() {
        super.onResume();
        if (prefs != null) { loadApps(); if (drawer && search != null) fillDrawer(search.getText().toString()); else home(); }
    }
    @Override protected void onDestroy() {
        if (receiverRegistered) unregisterReceiver(changes);
        super.onDestroy();
    }
    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); setIntent(intent); home(); }
    @Override public void onBackPressed() { if (drawer) home(); }
    private void loadApps() {
        apps.clear();
        PackageManager pm = getPackageManager();
        Intent launch = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        HashSet<String> seen = new HashSet<>();
        for (ResolveInfo r : pm.queryIntentActivities(launch, 0)) {
            if (r.activityInfo == null || getPackageName().equals(r.activityInfo.packageName)) continue;
            ComponentName c = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
            if (seen.add(c.flattenToString())) {
                CharSequence label = r.loadLabel(pm);
                apps.add(new App(c, label == null ? c.getPackageName() : label.toString(), r.loadIcon(pm)));
            }
        }
        Collator collator = Collator.getInstance();
        apps.sort((a,b) -> { int n=collator.compare(a.label(),b.label()); return n!=0?n:a.key().compareTo(b.key()); });
    }
    private ArrayList<String> keys(String name) {
        ArrayList<String> list = new ArrayList<>();
        for (String s : prefs.getString(name, "").split("\n")) if (!s.isEmpty() && !list.contains(s)) list.add(s);
        return list;
    }
    private void save(String name, List<String> list) { prefs.edit().putString(name, String.join("\n",list)).apply(); }
    private App find(String key) { for (App a:apps) if (a.key().equals(key)) return a; return null; }
    private void seed() {
        if (prefs.getBoolean("seeded", false) || apps.isEmpty()) return;
        ArrayList<String> dock = new ArrayList<>();
        String[] actions = {Intent.ACTION_DIAL, Intent.ACTION_SENDTO, Intent.ACTION_VIEW, android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA};
        Uri[] data = {Uri.parse("tel:"),Uri.parse("smsto:"),Uri.parse("https://example.invalid"),null};
        for (int i=0;i<actions.length;i++) {
            Intent in = new Intent(actions[i]); if (data[i]!=null) in.setData(data[i]);
            ResolveInfo ri=getPackageManager().resolveActivity(in, PackageManager.MATCH_DEFAULT_ONLY);
            if(ri!=null && ri.activityInfo!=null) for(App a:apps) if(a.component().getPackageName().equals(ri.activityInfo.packageName) && !dock.contains(a.key())) { dock.add(a.key()); break; }
        }
        for(App a:apps) if(dock.size()<4 && !dock.contains(a.key())) dock.add(a.key());
        ArrayList<String> pins=new ArrayList<>();
        for(App a:apps) if(!dock.contains(a.key()) && pins.size()<8) pins.add(a.key());
        prefs.edit().putString(DOCK,String.join("\n",dock)).putString(HOME,String.join("\n",pins)).putBoolean("seeded",true).apply();
    }
    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private int col(int id) { return getColor(id); }
    private void palette() {
        boolean light=prefs.getBoolean("light_drawer",false);
        canvas=col(light?R.color.gc_light_canvas:R.color.gc_dark_canvas);
        surface=col(light?R.color.gc_light_surface:R.color.gc_dark_surface);
        raised=col(light?R.color.gc_light_surfaceRaised:R.color.gc_dark_surfaceRaised);
        text=col(light?R.color.gc_light_onSurface:R.color.gc_dark_onSurface);
        muted=col(light?R.color.gc_light_onSurfaceMuted:R.color.gc_dark_onSurfaceMuted);
        accent=col(light?R.color.gc_light_info:R.color.gc_dark_info);
    }
    private GradientDrawable bg(int color,int radius) {
        GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(radius)); return g;
    }
    private TextView label(String value,float size,int color) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }
    private TextView control(String value,int fg,int background,Runnable action) {
        TextView t=label(value,14,fg); t.setGravity(Gravity.CENTER); t.setMinHeight(dp(48));
        t.setPadding(dp(16),dp(8),dp(16),dp(8)); t.setBackground(bg(background,26));
        t.setFocusable(true); t.setOnClickListener(v->action.run()); return t;
    }
    private void add(LinearLayout box, View view, int height) {
        box.addView(view,new LinearLayout.LayoutParams(-1,height<0?height:dp(height)));
    }
    private void base(boolean isDrawer) {
        drawer=isDrawer; palette();
        frame=new FrameLayout(this);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(12),dp(16),dp(12));
        frame.setBackgroundColor(isDrawer?canvas:0x46000000);
        frame.addView(root,new FrameLayout.LayoutParams(-1,-1));
        frame.setOnApplyWindowInsetsListener((v,i)-> {
            if(Build.VERSION.SDK_INT>=30) {
                android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                root.setPadding(dp(16)+b.left,dp(12)+b.top,dp(16)+b.right,dp(12)+b.bottom);
            } else root.setPadding(dp(16)+i.getSystemWindowInsetLeft(),dp(12)+i.getSystemWindowInsetTop(),dp(16)+i.getSystemWindowInsetRight(),dp(12)+i.getSystemWindowInsetBottom());
            return i;
        });
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        setContentView(frame);
    }
    private int columns() { int wanted=prefs.getInt("columns",4); return getResources().getConfiguration().screenWidthDp>=600?Math.max(6,wanted):wanted; }
    private void home() {
        if (prefs==null) return;
        if (search!=null) ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);
        search=null; base(false);
        TextClock date=new TextClock(this); date.setFormat12Hour("EEEE, MMMM d"); date.setFormat24Hour("EEEE, MMMM d");
        date.setTextSize(16); date.setTextColor(Color.WHITE); date.setShadowLayer(dp(3),0,dp(1),Color.BLACK);
        TextClock clock=new TextClock(this); clock.setFormat12Hour("h:mm"); clock.setFormat24Hour("HH:mm");
        clock.setTextSize(52); clock.setTextColor(Color.WHITE); clock.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL)); clock.setShadowLayer(dp(4),0,dp(1),Color.BLACK);
        add(root,date,-2); add(root,clock,-2);
        LinearLayout space=new LinearLayout(this); space.setOrientation(LinearLayout.VERTICAL);
        root.addView(space,new LinearLayout.LayoutParams(-1,0,1)); space.setGravity(Gravity.BOTTOM);
        space.setOnLongClickListener(v->{ settings(); return true; });
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(false); scroll.setVerticalScrollBarEnabled(false);
        GridLayout grid=new GridLayout(this); grid.setColumnCount(columns());
        for(String k:keys(HOME)) { App a=find(k); if(a!=null) grid.addView(tile(a,columns(),Color.WHITE,true,false)); }
        scroll.addView(grid); space.addView(scroll,new LinearLayout.LayoutParams(-1,-2));
        TextView all=control("⌃   All apps",Color.WHITE,0xB31D2231,this::openDrawer);
        LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(48)); ap.topMargin=dp(12); ap.bottomMargin=dp(8); root.addView(all,ap);
        LinearLayout dock=new LinearLayout(this); dock.setGravity(Gravity.CENTER); dock.setBackground(bg(0xA61D2231,36)); dock.setPadding(dp(4),dp(8),dp(4),dp(8));
        for(String k:keys(DOCK)) { App a=find(k); if(a!=null) dock.addView(tile(a,0,Color.WHITE,false,true),new LinearLayout.LayoutParams(0,dp(64),1)); }
        add(root,dock,-2);
        root.setOnLongClickListener(v->{settings();return true;});
    }
    private View tile(App a,int cols,int fg,boolean shadow,boolean dock) {
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setGravity(Gravity.CENTER);
        box.setPadding(dp(3),dp(4),dp(3),dp(4));
        if(cols>0) {
            GridLayout.LayoutParams gp=new GridLayout.LayoutParams(); gp.width=0; gp.height=dp(88);
            gp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1,1f); box.setLayoutParams(gp);
        }
        ImageView icon=new ImageView(this); icon.setImageDrawable(a.icon()); icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int size=prefs.getInt("icon_size",48); box.addView(icon,new LinearLayout.LayoutParams(dp(size),dp(size)));
        if(!dock && prefs.getBoolean("labels",true)) {
            TextView name=label(a.label(),12,fg); name.setGravity(Gravity.CENTER); name.setMaxLines(1); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            if(shadow) name.setShadowLayer(dp(2),0,dp(1),Color.BLACK);
            box.addView(name,new LinearLayout.LayoutParams(-1,-2));
        }
        box.setContentDescription(a.label()); box.setFocusable(true);
        box.setOnClickListener(v->launch(a)); box.setOnLongClickListener(v->{appMenu(a);return true;}); return box;
    }
    private void launch(App a) {
        try { startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.component()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)); }
        catch (ActivityNotFoundException|SecurityException e) { Toast.makeText(this,"App is unavailable",Toast.LENGTH_SHORT).show(); loadApps(); if(drawer) fillDrawer(search.getText().toString()); else home(); }
    }
    private void openDrawer() {
        base(true);
        LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=label("All apps",24,text); title.setTypeface(Typeface.DEFAULT,Typeface.BOLD); header.addView(title,new LinearLayout.LayoutParams(0,dp(56),1));
        header.addView(control("Settings",accent,raised,this::settings)); add(root,header,-2);
        search=new EditText(this); search.setSingleLine(true); search.setTextColor(text); search.setHintTextColor(muted); search.setTextSize(16); search.setHint("Search apps");
        search.setContentDescription("Search installed apps"); search.setPadding(dp(16),0,dp(16),0); search.setBackground(bg(surface,26)); add(root,search,52);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); appGrid=new GridLayout(this); appGrid.setColumnCount(columns()); scroll.addView(appGrid);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int count){fillDrawer(s.toString());} public void afterTextChanged(Editable e){}});
        fillDrawer(""); root.setFocusableInTouchMode(true); root.requestFocus();
    }
    private void fillDrawer(String q) {
        if(appGrid==null) return; appGrid.removeAllViews();
        String query=q.trim().toLowerCase(Locale.ROOT); List<String> hidden=keys(HIDDEN);
        for(App a:apps) if(!hidden.contains(a.key()) && (a.label().toLowerCase(Locale.ROOT).contains(query)||a.component().getPackageName().toLowerCase(Locale.ROOT).contains(query))) appGrid.addView(tile(a,columns(),text,false,false));
        if(appGrid.getChildCount()==0) { TextView empty=label("No matching apps",16,muted); empty.setPadding(dp(8),dp(20),0,0); appGrid.addView(empty); }
    }
    private void appMenu(App a) {
        List<String> home=keys(HOME),dock=keys(DOCK);
        String[] options={home.contains(a.key())?"Remove from home":"Pin to home",dock.contains(a.key())?"Remove from dock":"Pin to dock","Hide from drawer","App info"};
        new AlertDialog.Builder(this).setTitle(a.label()).setItems(options,(d,i)->{
            if(i==0) toggle(HOME,a.key(),40);
            if(i==1) toggle(DOCK,a.key(),5);
            if(i==2) { ArrayList<String> list=keys(HIDDEN); if(!list.contains(a.key())) {list.add(a.key());save(HIDDEN,list);} }
            if(i==3) { try {startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package",a.component().getPackageName(),null)));} catch(ActivityNotFoundException e){Toast.makeText(this,"App settings unavailable",Toast.LENGTH_SHORT).show();} }
            if(drawer) fillDrawer(search.getText().toString()); else home();
        }).show();
    }
    private void toggle(String name,String key,int max) {
        ArrayList<String> list=keys(name);
        if(!list.remove(key)) { if(list.size()>=max){Toast.makeText(this,"No more slots available",Toast.LENGTH_SHORT).show(); return;} list.add(key); }
        save(name,list);
    }
    private void settings() {
        String[] options={"Set as default home","Home grid • "+prefs.getInt("columns",4)+" columns","Icon size • "+prefs.getInt("icon_size",48)+" dp",prefs.getBoolean("labels",true)?"Hide app labels":"Show app labels",prefs.getBoolean("light_drawer",false)?"Dark app drawer":"Light app drawer","Manage hidden apps","Change wallpaper","Privacy & about"};
        new AlertDialog.Builder(this).setTitle("Home settings").setItems(options,(d,i)->{
            switch(i) {
                case 0 -> selectHome();
                case 1 -> choices("Grid columns",new String[]{"4","5","6"},"columns",new int[]{4,5,6});
                case 2 -> choices("Icon size",new String[]{"40 dp","48 dp","56 dp"},"icon_size",new int[]{40,48,56});
                case 3 -> {prefs.edit().putBoolean("labels",!prefs.getBoolean("labels",true)).apply(); refresh();}
                case 4 -> {prefs.edit().putBoolean("light_drawer",!prefs.getBoolean("light_drawer",false)).apply(); refresh();}
                case 5 -> hiddenApps();
                case 6 -> {try {startActivity(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER),"Wallpaper"));}catch(ActivityNotFoundException e){Toast.makeText(this,"Wallpaper picker unavailable",Toast.LENGTH_SHORT).show();}}
                case 7 -> new AlertDialog.Builder(this).setTitle("GoreeCloud Launcher").setMessage("0.1.0 development preview\n\nApp discovery and home preferences stay on this device. No internet permission, advertising, accounts or telemetry. Hidden apps remain installed and visible in Android Settings.").setPositiveButton("Close",null).show();
            }
        }).show();
    }
    private void choices(String title,String[] labels,String key,int[] values) {
        new AlertDialog.Builder(this).setTitle(title).setItems(labels,(d,i)->{prefs.edit().putInt(key,values[i]).apply();refresh();}).show();
    }
    private void refresh(){if(drawer)openDrawer();else home();}
    private void hiddenApps() {
        ArrayList<String> list=keys(HIDDEN); ArrayList<String> names=new ArrayList<>();
        for(String key:list){App a=find(key); names.add(a==null?key:a.label());}
        if(list.isEmpty()){new AlertDialog.Builder(this).setMessage("No hidden apps").setPositiveButton("Close",null).show();return;}
        new AlertDialog.Builder(this).setTitle("Tap an app to restore").setItems(names.toArray(new String[0]),(d,i)->{list.remove(i);save(HIDDEN,list);refresh();}).setNegativeButton("Cancel",null).show();
    }
    private void selectHome() {
        try {
            if(Build.VERSION.SDK_INT>=29){RoleManager rm=getSystemService(RoleManager.class);if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME)&&!rm.isRoleHeld(RoleManager.ROLE_HOME)){startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME),1);return;}}
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Open Android default apps settings",Toast.LENGTH_LONG).show();}
    }
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) {
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();}
        if(e.getActionMasked()==MotionEvent.ACTION_UP && !drawer) {
            float dy=e.getY()-downY,dx=e.getX()-downX;
            if(dy<-dp(90)&&Math.abs(dy)>Math.abs(dx)*1.5f){MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();openDrawer();return true;}
        }
        return super.dispatchTouchEvent(e);
    }
}
