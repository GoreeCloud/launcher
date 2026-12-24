package com.goreecloud.launcher.qa;
import android.app.Activity;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
/** Test only: shows the launcher's own widgets at exact sizes, given as "glance:342x164,favorites:164x164". Needs "appwidget grantbind". */
public final class WidgetBoardActivity extends Activity {
    private AppWidgetHost host;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        host = new AppWidgetHost(this, 77);
        host.deleteHost();
        host = new AppWidgetHost(this, 77);
        show(getIntent());
    }
    @Override protected void onNewIntent(Intent intent) { super.onNewIntent(intent); host.deleteHost(); host = new AppWidgetHost(this, 77); host.startListening(); show(intent); }
    private void show(Intent intent) {
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        float density = getResources().getDisplayMetrics().density;
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding((int) (24 * density), (int) (56 * density), 0, (int) (56 * density));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(night ? 0xFF07060D : 0xFFFFFFFF);
        scroll.addView(list);
        setContentView(scroll);
        String spec = intent.getStringExtra("widgets");
        if (spec == null) return;
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        LinearLayout row = null; float used = 1000;
        for (String item : spec.split(",")) {
            String[] parts = item.split("[:x]");
            String name = parts[0].equals("glance") ? "GlanceWidget" : "FavoritesWidget";
            float w = Float.parseFloat(parts[1]), h = Float.parseFloat(parts[2]);
            int id = host.allocateAppWidgetId();
            Bundle options = new Bundle();
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, (int) w); options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, (int) w);
            options.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, (int) h); options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, (int) h);
            if (Build.VERSION.SDK_INT >= 31) { ArrayList<SizeF> sizes = new ArrayList<>(); sizes.add(new SizeF(w, h)); options.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, sizes); }
            boolean bound = manager.bindAppWidgetIdIfAllowed(id, new ComponentName("com.goreecloud.launcher", "com.goreecloud.launcher." + name), options);
            android.util.Log.i("WidgetBoard", item + " bound " + bound);
            if (!bound) { android.widget.TextView text = new android.widget.TextView(this); text.setText("Not allowed: " + item); list.addView(text); continue; }
            AppWidgetHostView view = host.createView(getApplicationContext(), id, manager.getAppWidgetInfo(id));
            view.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(Math.round(w * density), Math.round(h * density));
            place.setMargins(0, 0, (int) (14 * density), (int) (16 * density));
            if (used + w > 360) { row = new LinearLayout(this); list.addView(row); used = 0; }
            row.addView(view, place); used += w + 14;
        }
    }
    @Override protected void onStart() { super.onStart(); host.startListening(); }
    @Override protected void onStop() { super.onStop(); host.stopListening(); }
}
