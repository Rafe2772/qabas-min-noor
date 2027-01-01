package com.qabas.minnoor;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.JSONArray;

public class SahihActivity extends Activity {

    static final int GREEN = Color.rgb(28, 66, 47);
    static final int GOLD = Color.rgb(150, 118, 58);
    static final int IVORY = Color.rgb(244, 238, 222);
    static final int CARD = Color.rgb(251, 247, 235);

    String book, title;
    JSONArray all;
    List<Integer> shown = new ArrayList<>();
    int page = 0;
    String query = "";
    boolean inDetails = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setBackgroundColor(IVORY);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        showBooks();
    }

    @Override
    public void onBackPressed() {
        if (inDetails) showPage();
        else if (book != null) showBooks();
        else super.onBackPressed();
    }

    void showBooks() {
        book = null;
        LinearLayout box = column();
        box.addView(text("الصحيحان بالسند", 28, GREEN));
        box.addView(card("صحيح البخاري", 22, () -> load("bukhari", "صحيح البخاري")));
        box.addView(card("صحيح مسلم", 22, () -> load("muslim", "صحيح مسلم")));
        show(box);
    }

    void load(String name, String label) {
        book = name;
        title = label;
        LinearLayout box = column();
        box.addView(text("جاري التحميل...", 20, GREEN));
        show(box);
        new Thread(() -> {
            try (InputStream in = getAssets().open("sahih_" + name + ".json");
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[65536];
                int n;
                while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
                JSONArray data = new JSONArray(out.toString("UTF-8"));
                runOnUiThread(() -> {
                    if (!name.equals(book)) return;
                    all = data;
                    search("");
                });
            } catch (Exception e) {
                runOnUiThread(() -> toast("تعذر فتح الكتاب"));
            }
        }).start();
    }

    // إزالة التشكيل وتوحيد الألف والياء للبحث
    static String plain(String s) {
        return s.replaceAll("[\\u064B-\\u065F\\u0670\\u0640]", "")
                .replaceAll("[أإآ]", "ا")
                .replace('ى', 'ي');
    }

    void search(String q) {
        query = q.trim();
        shown.clear();
        boolean byNumber = query.matches("\\d+");
        String wanted = plain(query);
        for (int i = 0; i < all.length(); i++) {
            JSONArray h = all.optJSONArray(i);
            if (query.isEmpty()
                    || (byNumber && h.optString(0).equals(query))
                    || (!byNumber && plain(h.optString(1)).contains(wanted))) {
                shown.add(i);
            }
        }
        page = 0;
        showPage();
    }

    void showPage() {
        inDetails = false;
        LinearLayout box = column();
        box.addView(text(title, 26, GREEN));

        EditText field = new EditText(this);
        field.setHint("ابحث بكلمة أو برقم الحديث");
        field.setText(query);
        field.setSingleLine(true);
        box.addView(field);
        box.addView(card("بحث", 18, () -> search(field.getText().toString())));

        int pages = Math.max(1, (shown.size() + 19) / 20);
        box.addView(text("النتائج: " + shown.size()
                + "  •  صفحة " + (page + 1) + " من " + pages, 14, GOLD));

        for (int i = page * 20; i < Math.min(shown.size(), page * 20 + 20); i++) {
            JSONArray h = all.optJSONArray(shown.get(i));
            String number = h.optString(0);
            String body = h.optString(1);
            String preview = body.length() > 160
                    ? "…" + body.substring(body.length() - 160) : body;
            box.addView(card("حديث " + number + "\n" + preview, 18,
                    () -> details(number, body)));
        }

        if (page + 1 < pages) {
            box.addView(card("الصفحة التالية", 18, () -> { page++; showPage(); }));
        }
        if (page > 0) {
            box.addView(card("الصفحة السابقة", 18, () -> { page--; showPage(); }));
        }
        show(box);
    }

    void details(String number, String body) {
        inDetails = true;
        String source = title + " - حديث رقم " + number;
        String full = body + "\n\n" + source;

        LinearLayout box = column();
        box.addView(text("حديث رقم " + number, 24, GREEN));

        heading(box, "أولًا: نص الحديث بسنده");
        TextView hadith = text(body, 22, Color.rgb(35, 35, 30));
        hadith.setTextIsSelectable(true);
        box.addView(hadith);

        heading(box, "ثانيًا: مصدر الحديث");
        box.addView(text(source, 19, Color.rgb(35, 35, 30)));

        heading(box, "ثالثًا: شرح الحديث");
        String end = body.length() > 80
                ? body.substring(body.length() - 80) : body;
        box.addView(card("ابحث عن الحديث في الدرر السنية", 18, () -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                        "https://dorar.net/hadith/search?q="
                                + Uri.encode(plain(end)))));
            } catch (Exception e) {
                toast("لا يوجد متصفح");
            }
        }));

        heading(box, "رابعًا: فوائد الحديث");
        box.addView(text("غير متوفرة حاليًا لهذا الحديث", 17, GOLD));

        box.addView(card("مشاركة", 18, () -> startActivity(
                Intent.createChooser(new Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, full), "مشاركة"))));
        box.addView(card("العودة للأحاديث", 18, this::showPage));
        show(box);
    }

    // فاصل ثم عنوان القسم
    void heading(LinearLayout box, String s) {
        View line = new View(this);
        line.setBackgroundColor(GOLD);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(2));
        p.setMargins(0, dp(16), 0, dp(8));
        box.addView(line, p);
        TextView t = text(s, 21, GREEN);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(t);
    }

    LinearLayout column() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(16), dp(16), dp(16), dp(16));
        return box;
    }

    void show(LinearLayout box) {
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
        t.setLineSpacing(0, 1.35f);
        t.setPadding(dp(10), dp(8), dp(10), dp(8));
        return t;
    }

    TextView card(String s, int size, Runnable action) {
        TextView t = text(s, size, GREEN);
        GradientDrawable d = new GradientDrawable();
        d.setColor(CARD);
        d.setStroke(dp(1), GOLD);
        d.setCornerRadius(dp(16));
        t.setBackground(d);
        t.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        t.setLayoutParams(p);
        t.setOnClickListener(v -> action.run());
        return t;
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    int dp(int n) {
        return (int) (n * getResources().getDisplayMetrics().density);
    }
}
// نهاية الملف
