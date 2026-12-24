package com.goreecloud.launcher.qa;
import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.CalendarContract;
import java.util.Collections;
import java.util.TimeZone;
/** Test profile policy. It works only where the shell made this app the owner of a disposable profile. */
public final class FixtureAdmin extends DeviceAdminReceiver {
    private static final String LAUNCHER = "com.goreecloud.launcher";
    static void handle(Context context, String action) {
        DevicePolicyManager policy = context.getSystemService(DevicePolicyManager.class);
        if (Build.VERSION.SDK_INT < 29 || !policy.isProfileOwnerApp(context.getPackageName())) return;
        ComponentName admin = new ComponentName(context, FixtureAdmin.class);
        if ("allow".equals(action)) { policy.setProfileEnabled(admin); policy.setCrossProfileCalendarPackages(admin, Collections.singleton(LAUNCHER)); }
        if ("block".equals(action)) policy.setCrossProfileCalendarPackages(admin, Collections.emptySet());
        if ("meeting".equals(action)) meeting(context);
    }
    private static void meeting(Context context) {
        Uri calendars = CalendarContract.Calendars.CONTENT_URI.buildUpon()
            .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, "qa")
            .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL).build();
        ContentValues calendar = new ContentValues();
        calendar.put(CalendarContract.Calendars.ACCOUNT_NAME, "qa");
        calendar.put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL);
        calendar.put(CalendarContract.Calendars.NAME, "qa");
        calendar.put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, "Synthetic");
        calendar.put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER);
        calendar.put(CalendarContract.Calendars.OWNER_ACCOUNT, "qa");
        calendar.put(CalendarContract.Calendars.VISIBLE, 1);
        calendar.put(CalendarContract.Calendars.SYNC_EVENTS, 1);
        long id = ContentUris.parseId(context.getContentResolver().insert(calendars, calendar));
        long begin = System.currentTimeMillis() + 3 * 3600_000L;
        ContentValues event = new ContentValues();
        event.put(CalendarContract.Events.CALENDAR_ID, id);
        event.put(CalendarContract.Events.TITLE, "Synthetic standup");
        event.put(CalendarContract.Events.DTSTART, begin);
        event.put(CalendarContract.Events.DTEND, begin + 1800_000L);
        event.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());
        context.getContentResolver().insert(CalendarContract.Events.CONTENT_URI, event);
    }
}
