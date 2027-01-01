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
import java.util.Date;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class KhatmaReminderReceiver extends BroadcastReceiver {

    private static final String ACTION = "KHATMA_DAILY_REMINDER";
    private static final int REQUEST_CODE = 7301;
    private static final String CHANNEL = "khatma_reminders";

    static PendingIntent alarmIntent(Context context) {
        Intent intent = new Intent(context, KhatmaReminderReceiver.class)
                .setAction(ACTION);
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void schedule(Context context) {
        if (MainActivity.prefs(context).getInt("khDays", 0) <= 0) return;

        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, 21);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (!next.getTime().after(new Date())) next.add(Calendar.DAY_OF_YEAR, 1);

        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager != null) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                    next.getTimeInMillis(), alarmIntent(context));
        }
    }

    public static void cancel(Context context) {
        AlarmManager manager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (manager != null) manager.cancel(alarmIntent(context));
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent != null
                && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            schedule(context);
            return;
        }

        if (MainActivity.prefs(context).getInt("khDays", 0) <= 0) return;

        String today = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        String completed = MainActivity.prefs(context).getString("khDoneDate", "");
        if (!today.equals(completed)) {
            NotificationManager manager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

            if (Build.VERSION.SDK_INT >= 26) {
                manager.createNotificationChannel(new NotificationChannel(
                        CHANNEL, "تذكير ختمة القرآن",
                        NotificationManager.IMPORTANCE_DEFAULT));
            }

            Intent open = new Intent(context, QuranActivity.class)
                    .putExtra("open_khatma", true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent content = PendingIntent.getActivity(context, REQUEST_CODE,
                    open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder notification = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(context, CHANNEL)
                    : new Notification.Builder(context);
            manager.notify(7301, notification
                    .setSmallIcon(android.R.drawable.ic_menu_agenda)
                    .setContentTitle("وردك من القرآن 🌿")
                    .setContentText("لم تسجل إتمام ورد ختمتك اليوم، ما زال في يومك متسع للقراءة.")
                    .setStyle(new Notification.BigTextStyle().bigText(
                            "تذكير لطيف: لم تسجل إتمام ورد ختمتك اليوم. افتح ختمتك وأكمل ما تيسر لك."))
                    .setContentIntent(content)
                    .setAutoCancel(true)
                    .build());
        }

        schedule(context);
    }
}
