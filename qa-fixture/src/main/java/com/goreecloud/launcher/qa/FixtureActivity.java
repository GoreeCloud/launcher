package com.goreecloud.launcher.qa;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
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
