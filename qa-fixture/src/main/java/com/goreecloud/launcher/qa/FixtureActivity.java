package com.goreecloud.launcher.qa;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.widget.TextView;
import java.util.Collections;
public final class FixtureActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        TextView text = new TextView(this);
        text.setText("Disposable launcher test application");
        setContentView(text);
        handle(getIntent());
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handle(intent);
    }
    private void handle(Intent intent) {
        // This test-only app may modify its own two fixed fixture aliases.
        // No shell component-state override and no arbitrary component input.
        String folderAction = intent.getStringExtra("folder_fixture");
        if ("enable".equals(folderAction) || "disable".equals(folderAction)) {
            int state = "enable".equals(folderAction)
                ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
            for (String suffix : new String[]{"FolderB", "FolderC"}) {
                getPackageManager().setComponentEnabledSetting(
                    new ComponentName(this, getPackageName() + "." + suffix),
                    state, PackageManager.DONT_KILL_APP);
            }
            return;
        }
        if (intent.getBooleanExtra("opened_by_shortcut", false)) {
            TextView text = new TextView(this);
            text.setText("Opened by the QA shortcut");
            setContentView(text);
            return;
        }
        // Asks the home app for one fixed synthetic icon, or changes that icon later.
        String pinAction = intent.getStringExtra("pin_action");
        if (pinAction != null) {
            ShortcutManager shortcuts = getSystemService(ShortcutManager.class);
            String id = "qa/recipes 1";
            ShortcutInfo recipe = new ShortcutInfo.Builder(this, id)
                .setShortLabel("rename".equals(pinAction) ? "QA Dinner" : "QA Recipes").setIcon(Icon.createWithResource(this, R.drawable.qa_icon))
                .setIntent(new Intent(Intent.ACTION_VIEW).setComponent(new ComponentName(this, FixtureActivity.class)).putExtra("opened_by_shortcut", true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)).build();
            if ("ask".equals(pinAction)) shortcuts.requestPinShortcut(recipe, null);
            else if ("rename".equals(pinAction)) shortcuts.updateShortcuts(Collections.singletonList(recipe));
            else if ("disable".equals(pinAction)) shortcuts.disableShortcuts(Collections.singletonList(id), "QA switched this off");
            else if ("enable".equals(pinAction)) shortcuts.enableShortcuts(Collections.singletonList(id));
            return;
        }
        String calendarAction = intent.getStringExtra("calendar_action");
        if (calendarAction != null) { FixtureAdmin.handle(this, calendarAction); return; }
        String action = intent.getStringExtra("badge_action");
        if (action == null) return;
        NotificationManager manager = getSystemService(NotificationManager.class);
        if ("clear".equals(action)) { manager.cancelAll(); return; }
        if (!"post".equals(action)) return;
        NotificationChannel channel = new NotificationChannel("badge-test", "Disposable badge test", NotificationManager.IMPORTANCE_DEFAULT);
        channel.setShowBadge(true);
        manager.createNotificationChannel(channel);
        for (int id = 1; id <= 2; id++) {
            manager.notify(id, new Notification.Builder(this, "badge-test")
                .setSmallIcon(R.drawable.qa_icon).setContentTitle("Synthetic test").build());
        }
    }
}
