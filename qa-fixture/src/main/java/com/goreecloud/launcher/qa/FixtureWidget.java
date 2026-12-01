package com.goreecloud.launcher.qa;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
public final class FixtureWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            RemoteViews view = new RemoteViews(context.getPackageName(), R.layout.fixture_widget);
            Intent open = new Intent(context, FixtureActivity.class);
            view.setOnClickPendingIntent(R.id.fixture_label, PendingIntent.getActivity(context,id,open,PendingIntent.FLAG_IMMUTABLE));
            manager.updateAppWidget(id, view);
        }
    }
}
