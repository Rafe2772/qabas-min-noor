package com.qabas.minnoor;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.text.method.LinkMovementMethod;
import android.text.style.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

public class QuranActivity extends Activity {

    static final int NAVY = Color.rgb(27, 42, 74);
    static final int GOLD = Color.rgb(150, 115, 50);
    static final int CREAM = Color.rgb(247, 241, 227);

    int sura, aya, page;
    Typeface font;
    JSONArray chapters, pages;
    JSONObject quran;
    GestureDetector swipe;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        sura = getIntent().getIntExtra("sura", 0);
        aya = getIntent().getIntExtra("aya", 0);
        font = Typeface.createFromAsset(getAssets(), "quran.ttf");
        getWindow().getDecorView().setBackgroundColor(CREAM);
        if (Build.VERSION.SDK_INT >= 30) {
            int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            getWindow().getInsetsController().setSystemBarsAppearance(light, light);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (page == 0 || Math.abs(vx) < 800 || Math.abs(vx) < 2 * Math.abs(vy)) {
                    return false;
                }
                // السحب من الشمال لليمين يفتح الصفحة التالية
                turn(vx > 0 ? page + 1 : page - 1);
                return true;
            }
        });
        try {
            chapters = new JSONObject(read("chapters.json")).getJSONArray("chapters");
            quran = new JSONObject(read("quran.json"));
            pages = new JSONArray(read("pages.json"));
            if (aya > 0) showTafsir();
            else showList();
        } catch (Exception e) {
            show(text("تعذر فتح الملف: " + e.getMessage(), 18, NAVY));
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
            try {
                showList();
            } catch (Exception e) {
                finish();
            }
        } else {
            super.onBackPressed();
        }
    }

    void showList() throws Exception {
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < chapters.length(); i++) {
            JSONObject s = chapters.getJSONObject(i);
            int count = s.getInt("total_verses");
            rows.add(number(i + 1) + " - سورة " + s.getString("name")
                    + " (" + number(count) + (count <= 10 ? " آيات" : " آية")
                    + ") • " + kind(s));
        }
        ListView list = new ListView(this);
        list.addHeaderView(text("المصحف الشريف", 28, NAVY), null, false);
        TextView resume = text("متابعة آخر قراءة", 19, GOLD);
        resume.setOnClickListener(v -> {
            int last = MainActivity.prefs(this).getInt("lastPage", 0);
            if (last == 0) {
                Toast.makeText(this, "لم تبدأ القراءة بعد", Toast.LENGTH_SHORT).show();
            } else {
                turn(last);
            }
        });
        list.addHeaderView(resume);
        list.setAdapter(new ArrayAdapter<String>(this, 0, rows) {
            @Override
            public View getView(int position, View old, ViewGroup parent) {
                TextView t = old instanceof TextView ? (TextView) old : text("", 18, NAVY);
                t.setText(getItem(position));
                return t;
            }
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            int i = position - list.getHeaderViewsCount();
            if (i >= 0) turn(pageOf(i + 1));
        });
        show(list);
    }

    // الصفحة التي تبدأ فيها السورة
    int pageOf(int s) {
        int first = 1;
        for (int i = 0; i < s - 1; i++) {
            first += chapters.optJSONObject(i).optInt("total_verses");
        }
        int p = 1;
        while (p < 604 && pages.optInt(p + 1) <= first) p++;
        return p;
    }

    void turn(int p) {
        if (p < 1 || p > 604) return;
        page = p;
        MainActivity.prefs(this).edit().putInt("lastPage", p).apply();
        try {
            showPage();
        } catch (Exception e) {
            show(text("تعذر فتح الصفحة: " + e.getMessage(), 18, NAVY));
        }
    }

    void showPage() throws Exception {
        SpannableStringBuilder out = new SpannableStringBuilder();
        int start = pages.getInt(page);
        int end = pages.getInt(page + 1);
        int id = 1;
        for (int s = 1; s <= 114 && id < end; s++) {
            JSONArray verses = quran.getJSONArray(String.valueOf(s));
            for (int v = 1; v <= verses.length() && id < end; v++, id++) {
                if (id < start) continue;
                String words = verses.getJSONObject(v - 1).getString("text");
                if (v == 1) {
                    JSONObject info = chapters.getJSONObject(s - 1);
                    centered(out, "﴿ سورة " + info.getString("name") + " • "
                            + kind(info) + " ﴾", GOLD);
                    if (s != 1 && s != 9) {
                        // البسملة أول أربع كلمات من الآية الأولى
                        int cut = -1;
                        for (int k = 0; k < 4; k++) cut = words.indexOf(' ', cut + 1);
                        centered(out, words.substring(0, cut), NAVY);
                        words = words.substring(cut + 1);
                    }
                }
                int from = out.length();
                out.append(words).append(" \u06DD").append(number(v)).append(" ");
                final int sn = s, vn = v;
                out.setSpan(new ClickableSpan() {
                    @Override
                    public void onClick(View view) {
                        startActivity(new Intent(QuranActivity.this, QuranActivity.class)
                                .putExtra("sura", sn).putExtra("aya", vn));
                    }
                    @Override
                    public void updateDrawState(TextPaint paint) {
                        paint.setColor(NAVY);
                    }
                }, from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        TextView body = new TextView(this);
        body.setTypeface(font);
        body.setTextColor(NAVY);
        body.setText(out);
        body.setGravity(Gravity.CENTER);
        body.setTextDirection(View.TEXT_DIRECTION_RTL);
        body.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD);
        body.setAutoSizeTextTypeUniformWithConfiguration(
                12, 32, 1, TypedValue.COMPLEX_UNIT_SP);
        body.setPadding(dp(14), dp(8), dp(14), dp(8));
        body.setMovementMethod(LinkMovementMethod.getInstance());
        body.setHighlightColor(Color.argb(40, 150, 115, 50));
        box.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bar = new LinearLayout(this);
        bar.addView(button("السابقة", page - 1), new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(text(number(page), 16, GOLD), new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(button("التالية", page + 1), new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(bar);
        show(box);
    }

    TextView button(String label, int target) {
        TextView t = text(label, 16, NAVY);
        t.setOnClickListener(v -> turn(target));
        return t;
    }

    void centered(SpannableStringBuilder out, String line, int color) {
        if (out.length() > 0 && out.charAt(out.length() - 1) != '\n') out.append('\n');
        int from = out.length();
        out.append(line).append('\n');
        out.setSpan(new AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER),
                from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        out.setSpan(new ForegroundColorSpan(color),
                from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    void showTafsir() throws Exception {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        String words = quran.getJSONArray(String.valueOf(sura))
                .getJSONObject(aya - 1).getString("text");
        TextView verse = text(words + " \u06DD" + number(aya), 24, NAVY);
        verse.setTypeface(font);
        box.addView(verse);
        box.addView(text("تفسير ابن كثير", 18, GOLD));

        JSONArray all = new JSONArray(read("tafsir/" + sura + ".json"));
        String tafsir = "";
        for (int i = 0; i < all.length(); i++) {
            JSONObject t = all.getJSONObject(i);
            if (t.getInt("ayah") == aya) tafsir = t.getString("text");
        }
        // إخفاء حواشي المحقق عن فروق النسخ
        tafsir = tafsir.replaceAll("(?s)\\s*\\[\\[.*?\\]\\]", "");
        TextView body = text(tafsir, 19, Color.rgb(40, 40, 40));
        body.setGravity(Gravity.START);
        box.addView(body);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        show(scroll);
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
        t.setLineSpacing(0, 1.25f);
        t.setPadding(dp(14), dp(14), dp(14), dp(14));
        return t;
    }

    int dp(int n) {
        return (int) (n * getResources().getDisplayMetrics().density);
    }

    static String kind(JSONObject s) {
        return "meccan".equals(s.optString("type")) ? "مكية" : "مدنية";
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
