package com.qabas.minnoor;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

public class AdhkarAlarmReceiver extends BroadcastReceiver {

    static final String MORNING = "morning";
    static final String EVENING = "evening";
    static final String SLEEP = "sleep";
    static final String CHANNEL = "daily_adhkar";

    static PendingIntent pending(Context context, String key) {
        Intent intent = new Intent(context, AdhkarAlarmReceiver.class)
                .setAction("ADHKAR_" + key.toUpperCase());
        return PendingIntent.getBroadcast(context,
                key.equals(MORNING) ? 701 : key.equals(EVENING) ? 702 : 703, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context context, String key, int hour, int minute) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, hour);
        next.set(Calendar.MINUTE, minute);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) {
            next.add(Calendar.DAY_OF_YEAR, 1);
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                next.getTimeInMillis(), pending(context, key));
    }

    static void cancel(Context context, String key) {
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarms.cancel(pending(context, key));
    }

    static void restore(Context context, String key) {
        android.content.SharedPreferences p = MainActivity.prefs(context);
        if (!p.getBoolean(key + "_on", false)) return;
        int defaultHour = key.equals(MORNING) ? 7 : key.equals(EVENING) ? 17 : 22;
        schedule(context, key, p.getInt(key + "_hour", defaultHour),
                p.getInt(key + "_minute", 0));
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? "" : intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            restore(context, MORNING);
            restore(context, EVENING);
            restore(context, SLEEP);
            return;
        }

        String alarmKey = action.replace("ADHKAR_", "").toLowerCase(java.util.Locale.ROOT);
        String key = MORNING.equals(alarmKey) ? MORNING
                : SLEEP.equals(alarmKey) ? SLEEP : EVENING;
        android.content.SharedPreferences p = MainActivity.prefs(context);
        if (!p.getBoolean(key + "_on", false)) return;

        restore(context, key);

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL, "تنبيهات أذكار الصباح والمساء والنوم",
                    NotificationManager.IMPORTANCE_DEFAULT));
        }

        Intent open = new Intent(context, HisnActivity.class)
                .putExtra("hisn_section", key.equals(SLEEP) ? 2 : 1);
        PendingIntent content = PendingIntent.getActivity(context,
                key.equals(MORNING) ? 711 : key.equals(EVENING) ? 712 : 713, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String title = key.equals(MORNING) ? "حان وقت أذكار الصباح"
                : key.equals(EVENING) ? "حان وقت أذكار المساء" : "حان وقت أذكار النوم";
        String body = key.equals(MORNING)
                ? "ابدأ يومك بذكر الله. اضغط لفتح حصن المسلم."
                : key.equals(EVENING) ? "اختم يومك بذكر الله. اضغط لفتح حصن المسلم."
                : "اذكر الله قبل نومك. اضغط لفتح حصن المسلم.";

        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, CHANNEL)
                : new Notification.Builder(context);
        Notification notification = builder
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("قَبَس مِن نُور")
                .setContentText(title + " — " + body)
                .setStyle(new Notification.BigTextStyle().bigText(title + ". " + body))
                .setContentIntent(content)
                .setAutoCancel(true)
                .build();
        manager.notify(key.equals(MORNING) ? 701 : key.equals(EVENING) ? 702 : 703, notification);
    }
}
