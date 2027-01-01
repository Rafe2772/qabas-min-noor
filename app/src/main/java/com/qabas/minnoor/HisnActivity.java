package com.qabas.minnoor;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;

public class HisnActivity extends Activity {

    static final int GREEN = Color.rgb(28, 66, 47);
    static final int GOLD = Color.rgb(150, 118, 58);
    static final int IVORY = Color.rgb(244, 238, 222);
    static final int CARD = Color.rgb(251, 247, 235);
    static final int DONE = Color.rgb(219, 232, 214);

    JSONArray data;
    boolean inSection = false;
    ProgressBar bar;
    TextView summary;
    int finished, total;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setBackgroundColor(IVORY);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        try (InputStream in = getAssets().open("hisn.json");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16384];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            data = new JSONArray(out.toString("UTF-8"));
            showHome();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح الأذكار", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    public void onBackPressed() {
        if (inSection) showHome();
        else super.onBackPressed();
    }

    void showHome() {
        inSection = false;
        LinearLayout box = column();
        box.addView(header("حصن المسلم", "أذكار يومك"));
        section(box, 1, "🌤\nأذكار الصباح والمساء");
        section(box, 2, "🌙\nأذكار النوم");
        section(box, 3, "☀\nأذكار الاستيقاظ");
        show(box);
    }

    void section(LinearLayout box, int id, String label) {
        TextView t = text(label, 22, GREEN);
        t.setBackground(shape(CARD, GOLD, 20));
        t.setPadding(dp(12), dp(22), dp(12), dp(22));
        t.setOnClickListener(v -> showSection(id, label));
        add(box, t);
    }

    void showSection(int id, String label) {
        JSONArray list = null;
        for (int i = 0; i < data.length(); i++) {
            JSONObject c = data.optJSONObject(i);
            if (c.optInt("id") == id) list = c.optJSONArray("array");
        }
        if (list == null) return;
        inSection = true;
        total = list.length();
        finished = 0;

        LinearLayout box = column();
        box.addView(header(label.substring(label.indexOf('\n') + 1),
                "اضغط على الذكر للعد"));

        summary = text("", 16, GOLD);
        box.addView(summary);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(total);
        bar.setProgressTintList(ColorStateList.valueOf(GREEN));
        box.addView(bar);

        String day = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());

        for (int i = 0; i < list.length(); i++) {
            JSONObject item = list.optJSONObject(i);
            int repeat = Math.max(1, item.optInt("count", 1));
            String key = "hisn_" + id + "_" + i;
            String saved = MainActivity.prefs(this).getString(key, "");
            final int[] count = {0};
            if (saved.startsWith(day + ":")) {
                count[0] = Integer.parseInt(saved.substring(day.length() + 1));
            }
            if (count[0] >= repeat) finished++;

            LinearLayout card = column();
            card.setPadding(dp(16), dp(10), dp(16), dp(14));
            card.addView(text("❖ " + (i + 1) + " من " + total + " ❖", 14, GOLD));
            TextView body = text(item.optString("text"), 22,
                    Color.rgb(35, 35, 30));
            body.setLineSpacing(0, 1.6f);
            card.addView(body);
            TextView counter = text("", 19, CARD);
            counter.setTypeface(Typeface.DEFAULT_BOLD);
            counter.setBackground(shape(GREEN, GOLD, 30));
            counter.setPadding(dp(10), dp(12), dp(10), dp(12));
            add(card, counter);
            paint(card, counter, count[0], repeat);

            card.setOnClickListener(v -> {
                if (count[0] >= repeat) return;
                count[0]++;
                MainActivity.prefs(this).edit()
                        .putString(key, day + ":" + count[0]).apply();
                paint(card, counter, count[0], repeat);
                if (count[0] == repeat) {
                    finished++;
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    progress();
                }
            });
            add(box, card);
        }

        TextView reset = text("البدء من جديد", 17, GREEN);
        reset.setBackground(shape(CARD, GOLD, 16));
        reset.setOnClickListener(v -> {
            for (int i = 0; i < total; i++) {
                MainActivity.prefs(this).edit()
                        .remove("hisn_" + id + "_" + i).apply();
            }
            showSection(id, label);
        });
        add(box, reset);
        progress();
        show(box);
    }

    void paint(View card, TextView counter, int count, int repeat) {
        boolean done = count >= repeat;
        card.setBackground(shape(done ? DONE : CARD, done ? GREEN : GOLD, 20));
        counter.setText(done ? "✓ تم" : count + " / " + repeat);
    }

    void progress() {
        bar.setProgress(finished);
        summary.setText(finished == total
                ? "أتممت الأذكار، تقبل الله منك"
                : "تم " + finished + " من " + total);
    }

    TextView header(String title, String sub) {
        TextView t = text(title + "\n" + sub, 24, CARD);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setBackground(shape(GREEN, GOLD, 22));
        t.setPadding(dp(12), dp(18), dp(12), dp(18));
        return t;
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    void add(LinearLayout parent, View child) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(8), 0, dp(8));
        parent.addView(child, p);
    }

    void show(LinearLayout box) {
        box.setPadding(dp(16), dp(14), dp(16), dp(20));
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);
        scroll.requestApplyInsets();
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    GradientDrawable shape(int fill, int line, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setStroke(dp(1), line);
        d.setCornerRadius(dp(radius));
        return d;
    }

    int dp(int n) {
        return (int) (n * getResources().getDisplayMetrics().density);
    }
}
// نهاية الملف
