package com.qabas.minnoor;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import org.json.JSONObject;

public class HomeActivity extends Activity {

    static final int GREEN = Color.rgb(28, 66, 47);
    static final int GOLD = Color.rgb(176, 142, 80);
    static final int IVORY = Color.rgb(250, 247, 238);
    static final int MINT = Color.rgb(228, 237, 228);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout page = column();
        page.setPadding(dp(16), dp(12), dp(16), dp(16));
        page.addView(text("قَبَسٌ مِنْ نُور", 32, GREEN));
        page.addView(text("تطبيق القرآن والسنة والأذكار\nإعداد: محمد رافع", 14, GOLD));

        MainActivity.Hadith h = MainActivity.PROPHET_HADITHS[0];
        LinearLayout today = column();
        today.setBackground(shape(Color.WHITE, GOLD, 20));
        today.setPadding(dp(14), dp(10), dp(14), dp(10));
        today.addView(text("❖ قَبَسُ اليَوْم ❖", 20, GOLD));
        today.addView(text("«" + h.text + "»", 19, Color.BLACK));
        today.addView(text(h.narrator + "\n" + h.source, 13, GOLD));
        TextView share = text("مشاركة ⤴", 15, GREEN);
        share.setOnClickListener(v -> startActivity(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, h.text + "\n" + h.source),
                "مشاركة")));
        today.addView(share);
        add(page, today);

        page.addView(text("الأقسام الرئيسة", 20, GREEN));
        add(page, row(
                tile("📖\nالقرآن الكريم", () -> open(QuranActivity.class)),
                tile("📜\nالأحاديث النبوية", () -> open(HadithActivity.class))));
        add(page, row(
                tile("✨\nالأحاديث القدسية", () -> startActivity(
                        new Intent(this, HadithActivity.class).putExtra("qudsi", true))),
                tile("📿\nالأذكار", this::adhkar)));

        LinearLayout remind = column();
        remind.setBackground(shape(MINT, MINT, 16));
        remind.setPadding(dp(14), dp(10), dp(14), dp(10));
        TextView verse = text(verse(), 22, GREEN);
        verse.setTypeface(Typeface.createFromAsset(getAssets(), "quran.ttf"));
        remind.addView(verse);
        Switch toggle = new Switch(this);
        toggle.setText("تذكير بالذكر كل 20 دقيقة");
        toggle.setTextColor(GREEN);
        toggle.setChecked(MainActivity.prefs(this).getBoolean("on", false));
        toggle.setOnCheckedChangeListener((button, on) -> {
            MainActivity.prefs(this).edit().putBoolean("on", on).apply();
            if (on) MainActivity.Reminder.schedule(this);
            else MainActivity.Reminder.cancel(this);
        });
        remind.addView(toggle);
        add(page, remind);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);

        LinearLayout nav = row(
                tab("🏠\nالرئيسية", () -> scroll.smoothScrollTo(0, 0)),
                tab("📖\nالمصحف", () -> open(QuranActivity.class)),
                tab("🌙\nالأذكار", this::adhkar));
        nav.setBackgroundColor(Color.WHITE);

        LinearLayout root = column();
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setFitsSystemWindows(true);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(nav);
        setContentView(root);

        getWindow().getDecorView().setBackgroundColor(IVORY);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(
                    new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    // الكلمات الخمس الأخيرة من سورة الرعد آية ٢٨ من ملف المصحف
    String verse() {
        try (InputStream in = getAssets().open("quran.json");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16384];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            String[] w = new JSONObject(out.toString("UTF-8"))
                    .getJSONArray("13").getJSONObject(27)
                    .getString("text").split(" ");
            int i = w.length - 5;
            return w[i] + " " + w[i + 1] + " " + w[i + 2] + " "
                    + w[i + 3] + " " + w[i + 4];
        } catch (Exception e) {
            return "";
        }
    }

    void open(Class<?> screen) {
        startActivity(new Intent(this, screen));
    }

    void adhkar() {
        startActivity(new Intent(this, MainActivity.class).putExtra("adhkar", true));
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row(View... items) {
        LinearLayout l = new LinearLayout(this);
        for (View item : items) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            p.setMargins(dp(4), 0, dp(4), 0);
            l.addView(item, p);
        }
        return l;
    }

    void add(LinearLayout parent, View child) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        parent.addView(child, p);
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    TextView tab(String label, Runnable action) {
        TextView t = text(label, 13, GREEN);
        t.setOnClickListener(v -> action.run());
        return t;
    }

    TextView tile(String label, Runnable action) {
        TextView t = tab(label, action);
        t.setTextSize(17);
        t.setPadding(dp(6), dp(18), dp(6), dp(18));
        t.setBackground(shape(Color.WHITE, Color.rgb(150, 175, 155), 16));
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
