package com.qabas.minnoor;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import java.util.Locale;

public class AdhkarReminderActivity extends Activity {

    static final int GREEN = 0xFF1C422F;
    static final int GOLD = 0xFF96763A;
    static final int CARD = 0xFFFBF7EB;
    android.content.SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = MainActivity.prefs(this);
        getWindow().getDecorView().setBackgroundColor(0xFFF4EEDF);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        showPage();
    }

    void showPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setPadding(dp(18), dp(18), dp(18), dp(24));

        TextView title = text("تنبيهات الأذكار", 27, CARD);
        title.setBackground(MainActivityShape.make(this, GREEN, GOLD, 20));
        title.setPadding(dp(12), dp(18), dp(12), dp(18));
        page.addView(title);

        page.addView(text("اختر مواعيد تذكيرك بأذكار الصباح والمساء. يمكنك تغيير الوقت أو إيقاف أي تنبيه في أي وقت.", 16, GREEN));

        addReminderRow(page, "أذكار الصباح", "morning", 7, 0);
        addReminderRow(page, "أذكار المساء", "evening", 17, 0);
        addReminderRow(page, "أذكار النوم", "sleep", 22, 0);

        TextView note = text("عند وصول التنبيه اضغط عليه لفتح حصن المسلم. لا تُرسل التنبيهات خلال وضع عدم الإزعاج إذا كان الهاتف يمنعها.", 14, GOLD);
        note.setPadding(0, dp(12), 0, dp(12));
        page.addView(note);

        TextView back = text("العودة للرئيسية", 17, CARD);
        back.setBackground(MainActivityShape.make(this, GREEN, GOLD, 16));
        back.setPadding(dp(10), dp(14), dp(10), dp(14));
        back.setOnClickListener(v -> finish());
        page.addView(back);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    void addReminderRow(LinearLayout page, String label, String key, int defaultHour, int defaultMinute) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(MainActivityShape.make(this, CARD, GOLD, 18));

        Switch toggle = new Switch(this);
        toggle.setText(label);
        toggle.setTextSize(18);
        toggle.setTextColor(GREEN);
        toggle.setChecked(prefs.getBoolean(key + "_on", false));
        card.addView(toggle);

        int hour = prefs.getInt(key + "_hour", defaultHour);
        int minute = prefs.getInt(key + "_minute", defaultMinute);
        TextView time = text("", 17, GREEN);
        updateTimeLabel(time, hour, minute);
        time.setPadding(dp(8), dp(12), dp(8), dp(12));
        time.setOnClickListener(v -> new TimePickerDialog(this, (picker, h, m) -> {
            prefs.edit().putInt(key + "_hour", h).putInt(key + "_minute", m).apply();
            updateTimeLabel(time, h, m);
            if (prefs.getBoolean(key + "_on", false)) {
                AdhkarAlarmReceiver.schedule(this, key, h, m);
            }
        }, hour, minute, false).show());
        card.addView(time);

        toggle.setOnCheckedChangeListener((button, enabled) -> {
            if (enabled && Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 20);
            }
            prefs.edit().putBoolean(key + "_on", enabled).apply();
            if (enabled) {
                int h = prefs.getInt(key + "_hour", defaultHour);
                int m = prefs.getInt(key + "_minute", defaultMinute);
                AdhkarAlarmReceiver.schedule(this, key, h, m);
            } else {
                AdhkarAlarmReceiver.cancel(this, key);
            }
        });

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(10), 0, dp(10));
        page.addView(card, p);
    }

    void updateTimeLabel(TextView view, int hour, int minute) {
        String period = hour < 12 ? "صباحًا" : "مساءً";
        int shown = hour % 12;
        if (shown == 0) shown = 12;
        view.setText("⏰ وقت التنبيه: " + String.format(Locale.getDefault(),
                "%02d:%02d", shown, minute) + " " + period + "\nاضغط لتغيير الوقت");
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setLineSpacing(0, 1.25f);
        return t;
    }

    int dp(int n) {
        return (int) (n * getResources().getDisplayMetrics().density);
    }
}
