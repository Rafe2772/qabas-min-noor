package com.qabas.minnoor;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.Calendar;

public class MainActivity extends Activity {

    static final String[] ADHKAR = {
        "سُبْحَانَ اللهِ وَبِحَمْدِهِ",
        "سُبْحَانَ اللهِ العَظِيمِ",
        "الحَمْدُ للهِ",
        "لَا إِلَهَ إِلَّا اللهُ",
        "اللهُ أَكْبَرُ",
        "أَسْتَغْفِرُ اللهَ وَأَتُوبُ إِلَيْهِ",
        "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللهِ",
        "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ"
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(48, 48, 48, 48);

        box.addView(text("قَبَس مِن نُور", 32));
        box.addView(text("إعداد: محمد رافع", 16));

        Button on = new Button(this);
        on.setText("تشغيل التذكير كل 20 دقيقة");
        on.setOnClickListener(v -> {
            prefs(this).edit().putBoolean("on", true).apply();
            Reminder.schedule(this);
            toast("تم التشغيل");
        });
        box.addView(on);

        Button off = new Button(this);
        off.setText("إيقاف التذكير");
        off.setOnClickListener(v -> {
            prefs(this).edit().putBoolean("on", false).apply();
            Reminder.cancel(this);
            toast("تم الإيقاف");
        });
        box.addView(off);

        box.addView(text("اضغط على الذكر للعد", 16));
        for (String dhikr : ADHKAR) {
            Button b = new Button(this);
            b.setText(dhikr);
            b.setTextSize(20);
            final int[] count = {0};
            b.setOnClickListener(v -> b.setText(dhikr + "\n(" + (++count[0]) + ")"));
            box.addView(b);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.rgb(20, 90, 60));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 16, 0, 16);
        return t;
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("qabas", Context.MODE_PRIVATE);
    }

    public static class Reminder extends BroadcastReceiver {

        static PendingIntent pending(Context c) {
            Intent i = new Intent(c, Reminder.class).setAction("REMIND");
            return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_IMMUTABLE);
        }

        static void schedule(Context c) {
            AlarmManager am = c.getSystemService(AlarmManager.class);
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + 20 * 60 * 1000, pending(c));
        }

        static void cancel(Context c) {
            c.getSystemService(AlarmManager.class).cancel(pending(c));
        }

        @Override
        public void onReceive(Context c, Intent intent) {
            if (!prefs(c).getBoolean("on", false)) return;
            schedule(c);
            if (!"REMIND".equals(intent.getAction())) return;

            // لا تنبيهات من 11 مساءً إلى 6 صباحاً
            int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            if (hour >= 23 || hour < 6) return;

            int n = prefs(c).getInt("next", 0);
            prefs(c).edit().putInt("next", (n + 1) % ADHKAR.length).apply();

            NotificationManager nm = c.getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(
                    "dhikr", "التذكير بالذكر", NotificationManager.IMPORTANCE_DEFAULT));
            PendingIntent open = PendingIntent.getActivity(c, 1,
                    new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            nm.notify(1, new Notification.Builder(c, "dhikr")
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle("قَبَس مِن نُور")
                    .setContentText(ADHKAR[n])
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build());
        }
    }
}
