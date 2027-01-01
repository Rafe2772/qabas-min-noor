package com.qabas.minnoor;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.text.method.LinkMovementMethod;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

public class QuranActivity extends Activity {

    int ink, gold, back, paper;
    int page, current = 1, lastTarget;
    Typeface font;
    JSONArray chapters, pages;
    JSONObject quran;
    GestureDetector swipe;

    void theme() {
        int t = MainActivity.prefs(this).getInt("theme", 0);
        if (t == 1) { // أخضر هادئ
            ink = Color.rgb(28, 48, 34);
            gold = Color.rgb(120, 100, 45);
            back = Color.rgb(208, 222, 203);
            paper = Color.rgb(226, 236, 218);
        } else if (t == 2) { // ليلي
            ink = Color.rgb(222, 214, 196);
            gold = Color.rgb(196, 166, 100);
            back = Color.rgb(16, 19, 24);
            paper = Color.rgb(26, 30, 36);
        } else { // ورقي دافئ
            ink = Color.rgb(45, 34, 20);
            gold = Color.rgb(140, 105, 45);
            back = Color.rgb(228, 214, 182);
            paper = Color.rgb(243, 232, 205);
        }
        getWindow().getDecorView().setBackgroundColor(back);
        int light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(t == 2 ? 0 : light);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        font = Typeface.createFromAsset(getAssets(), "quran.ttf");
        theme();
        swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (page == 0 || Math.abs(vx) < 800 || Math.abs(vx) < 2 * Math.abs(vy)) {
                    return false;
                }
                turn(vx > 0 ? page + 1 : page - 1, 0);
                return true;
            }
        });
        try {
            chapters = new JSONObject(read("chapters.json")).getJSONArray("chapters");
            quran = new JSONObject(read("quran.json"));
            pages = new JSONArray(read("pages.json"));
            int sura = getIntent().getIntExtra("sura", 0);
            if (sura > 0) showTafsir(sura, getIntent().getIntExtra("aya", 1));
            else showList();
        } catch (Exception e) {
            show(text("تعذر فتح الملف: " + e.getMessage(), 18, ink));
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (swipe.onTouchEvent(event)) {
            event.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(event);
            return true;
        }
        return super.dispatchTouchEvent(event);
    }

    @Override
    public void onBackPressed() {
        if (page > 0) {
            page = 0;
            showList();
        } else {
            super.onBackPressed();
        }
    }

    void showList() {
        List<String> rows = new ArrayList<>();
        for (int s = 1; s <= 114; s++) {
            rows.add(number(s) + " - سورة " + info(s).optString("name")
                    + " (" + count(s) + ") • " + kind(s));
        }
        ListView list = new ListView(this);
        list.addHeaderView(text("المصحف الشريف", 28, ink), null, false);
        TextView resume = text("متابعة آخر صفحة", 20, gold);
        resume.setOnClickListener(v ->
                turn(MainActivity.prefs(this).getInt("lastPage", 1), 0));
        list.addHeaderView(resume);
        TextView mark = text("الذهاب إلى علامتي", 20, gold);
        mark.setOnClickListener(v -> {
            int id = MainActivity.prefs(this).getInt("mark", 0);
            if (id == 0) toast("اضغط على آية لحفظ علامة");
            else turn(pageOf(id), id);
        });
        list.addHeaderView(mark);
        list.setAdapter(new ArrayAdapter<String>(this, 0, rows) {
            @Override
            public View getView(int position, View old, ViewGroup parent) {
                TextView t = old instanceof TextView ? (TextView) old : text("", 19, ink);
                t.setText(getItem(position));
                return t;
            }
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            int s = position - list.getHeaderViewsCount() + 1;
            if (s > 0) openSura(s);
        });
        show(list);
    }

    void openSura(int s) {
        current = s;
        int first = firstId(s);
        turn(pageOf(first), first);
    }

    int firstId(int s) {
        int id = 1;
        for (int i = 1; i < s; i++) id += info(i).optInt("total_verses");
        return id;
    }

    int pageOf(int id) {
        int p = 1;
        while (p < 604 && pages.optInt(p + 1) <= id) p++;
        return p;
    }

    void turn(int p, int target) {
        if (p < 1 || p > 604) return;
        page = p;
        lastTarget = target;
        MainActivity.prefs(this).edit().putInt("lastPage", p).apply();
        try {
            showPage(target);
        } catch (Exception e) {
            show(text("تعذر فتح الصفحة: " + e.getMessage(), 18, ink));
        }
    }

    void showPage(int target) throws Exception {
        int size = MainActivity.prefs(this).getInt("size2", 28);
        int mark = MainActivity.prefs(this).getInt("mark", 0);
        int start = pages.getInt(page);
        int end = pages.getInt(page + 1);

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(12), dp(12), dp(12), dp(12));
        View goal = null;
        int firstShown = 0, lastShown = 0;

        int id = 1;
        for (int s = 1; s <= 114 && id < end; s++) {
            int total = info(s).optInt("total_verses");
            if (id + total <= start) {
                id += total;
                continue;
            }
            JSONArray verses = quran.getJSONArray(String.valueOf(s));
            if (firstShown == 0) firstShown = s;
            lastShown = s;
            SpannableStringBuilder out = new SpannableStringBuilder();
            for (int v = 1; v <= total && id < end; v++, id++) {
                if (id < start) continue;
                String words = verses.getJSONObject(v - 1).getString("text");
                if (v == 1) {
                    View header = header(s);
                    sheet.addView(header);
                    if (id == target) goal = header;
                    if (s != 1 && s != 9) {
                        int cut = -1;
                        for (int k = 0; k < 4; k++) cut = words.indexOf(' ', cut + 1);
                        TextView basmala = text(words.substring(0, cut), size, ink);
                        basmala.setTypeface(font);
                        sheet.addView(basmala);
                        words = words.substring(cut + 1);
                    }
                }
                int from = out.length();
                out.append(words).append(" \u06DD").append(number(v)).append(" ");
                final int sn = s, vn = v, an = id;
                out.setSpan(new ClickableSpan() {
                    @Override
                    public void onClick(View view) {
                        choose(sn, vn, an);
                    }
                    @Override
                    public void updateDrawState(TextPaint paint) {
                        paint.setColor(ink);
                    }
                }, from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (id == mark) {
                    out.setSpan(new BackgroundColorSpan(Color.argb(70, 191, 155, 84)),
                            from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            }
            TextView body = text("", size, ink);
            body.setTypeface(font);
            body.setText(out);
            body.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD);
            body.setMovementMethod(LinkMovementMethod.getInstance());
            sheet.addView(body);
            if (goal == null && target >= firstId(s) && target < id) goal = body;
        }
        if (current < firstShown || current > lastShown) current = firstShown;

        sheet.setBackground(frame(paper, 2, 8));
        ScrollView scroll = new ScrollView(this);
        scroll.setPadding(dp(6), dp(4), dp(6), dp(4));
        scroll.addView(sheet);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(bar(
                button("السورة السابقة", () -> { if (current > 1) openSura(current - 1); }),
                button("أ −", () -> resize(-2)),
                button("الخلفية", this::nextTheme),
                button("أ +", () -> resize(2)),
                button("السورة التالية", () -> { if (current < 114) openSura(current + 1); })));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(bar(
                button("الصفحة السابقة", () -> turn(page - 1, 0)),
                button(number(page), () -> { }),
                button("الصفحة التالية", () -> turn(page + 1, 0))));
        show(root);

        final View view = goal;
        if (view != null) scroll.post(() -> scroll.scrollTo(0, view.getTop()));
    }

    void nextTheme() {
        int t = MainActivity.prefs(this).getInt("theme", 0);
        MainActivity.prefs(this).edit().putInt("theme", (t + 1) % 3).apply();
        theme();
        turn(page, lastTarget);
    }

    View header(int s) {
        boolean meccan = "مكية".equals(kind(s));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(frame(back, 2, 14));
        TextView name = text("سورة " + info(s).optString("name"), 30, ink);
        name.setTypeface(font);
        box.addView(name);
        box.addView(text(kind(s) + (meccan ? " (نزلت قبل الهجرة)" : " (نزلت بعد الهجرة)")
                + " • " + count(s), 15, gold));
        return box;
    }

    void choose(int s, int v, int id) {
        String[] items = {"تفسير ابن كثير", "حفظ علامة عند هذه الآية"};
        new AlertDialog.Builder(this)
                .setTitle("سورة " + info(s).optString("name") + " - آية " + number(v))
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        startActivity(new Intent(this, QuranActivity.class)
                                .putExtra("sura", s).putExtra("aya", v));
                    } else {
                        MainActivity.prefs(this).edit().putInt("mark", id).apply();
                        turn(page, id);
                    }
                })
                .show();
    }

    void resize(int step) {
        int size = MainActivity.prefs(this).getInt("size2", 28) + step;
        if (size < 18 || size > 46) return;
        MainActivity.prefs(this).edit().putInt("size2", size).apply();
        turn(page, 0);
    }

    void showTafsir(int sura, int aya) throws Exception {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        String words = quran.getJSONArray(String.valueOf(sura))
                .getJSONObject(aya - 1).getString("text");
        TextView verse = text(words + " \u06DD" + number(aya), 28, ink);
        verse.setTypeface(font);
        box.addView(verse);
        box.addView(text("تفسير ابن كثير", 19, gold));
        JSONArray all = new JSONArray(read("tafsir/" + sura + ".json"));
        String tafsir = "";
        for (int i = 0; i < all.length(); i++) {
            JSONObject t = all.getJSONObject(i);
            if (t.getInt("ayah") == aya) tafsir = t.getString("text");
        }
        tafsir = tafsir.replaceAll("(?s)\\s*\\[\\[.*?\\]\\]", "");
        TextView body = text(tafsir, 21, ink);
        body.setGravity(Gravity.START);
        box.addView(body);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        show(scroll);
    }

    LinearLayout bar(View... items) {
        LinearLayout row = new LinearLayout(this);
        for (View item : items) {
            row.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return row;
    }

    TextView button(String label, Runnable action) {
        TextView t = text(label, 13, ink);
        t.setOnClickListener(v -> action.run());
        return t;
    }

    GradientDrawable frame(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setStroke(dp(stroke), gold);
        d.setCornerRadius(dp(radius));
        return d;
    }

    void show(View content) {
        FrameLayout root = new FrameLayout(this);
        root.setFitsSystemWindows(true);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(content);
        setContentView(root);
        root.requestApplyInsets();
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setLineSpacing(0, 1.5f);
        t.setPadding(dp(6), dp(10), dp(6), dp(10));
        return t;
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    int dp(int n) {
        return (int) (n * getResources().getDisplayMetrics().density);
    }

    JSONObject info(int s) {
        return chapters.optJSONObject(s - 1);
    }

    String kind(int s) {
        return "meccan".equals(info(s).optString("type")) ? "مكية" : "مدنية";
    }

    String count(int s) {
        int n = info(s).optInt("total_verses");
        return number(n) + (n <= 10 ? " آيات" : " آية");
    }

    String read(String name) throws IOException {
        try (InputStream in = getAssets().open(name);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16384];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            return out.toString("UTF-8");
        }
    }

    static String number(int n) {
        StringBuilder s = new StringBuilder();
        for (char c : String.valueOf(n).toCharArray()) {
            s.append((char) ('\u0660' + c - '0'));
        }
        return s.toString();
    }
}
// نهاية الملف
