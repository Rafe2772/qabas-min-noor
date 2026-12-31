package com.qabas.minnoor;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

public class QuranActivity extends Activity {

    static final int NAVY = Color.rgb(27, 42, 74);
    static final int GOLD = Color.rgb(150, 115, 50);
    static final int CREAM = Color.rgb(247, 241, 227);

    int sura, aya;
    Typeface font;
    ListView list;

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
        try {
            if (sura == 0) showList();
            else if (aya == 0) showSura();
            else showTafsir();
        } catch (Exception e) {
            show(text("تعذر فتح الملف: " + e.getMessage(), 18, NAVY));
        }
    }

    void showList() throws Exception {
        JSONArray all = chapters();
        List<CharSequence> rows = new ArrayList<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject s = all.getJSONObject(i);
            rows.add(number(s.getInt("id")) + " - سورة " + s.getString("name")
                    + "   (" + number(s.getInt("total_verses")) + " آية)");
        }
        list = newList();
        list.addHeaderView(text("المصحف الشريف", 28, NAVY), null, false);
        TextView resume = text("متابعة آخر قراءة", 19, GOLD);
        resume.setOnClickListener(v -> {
            SharedPreferences p = MainActivity.prefs(this);
            int last = p.getInt("lastSura", 0);
            if (last == 0) {
                Toast.makeText(this, "لم تبدأ القراءة بعد", Toast.LENGTH_SHORT).show();
            } else {
                open(last, 0, p.getInt("lastPos", 0));
            }
        });
        list.addHeaderView(resume);
        list.setAdapter(adapter(rows, 20, Typeface.DEFAULT));
        list.setOnItemClickListener((parent, view, position, id) -> {
            int i = position - list.getHeaderViewsCount();
            if (i >= 0) open(i + 1, 0, 0);
        });
        show(list);
    }

    void showSura() throws Exception {
        JSONArray verses = verses();
        List<CharSequence> rows = new ArrayList<>();
        for (int i = 0; i < verses.length(); i++) {
            JSONObject v = verses.getJSONObject(i);
            rows.add(v.getString("text") + " \u06DD" + number(v.getInt("verse")));
        }
        list = newList();
        String name = chapters().getJSONObject(sura - 1).getString("name");
        list.addHeaderView(text("سورة " + name, 26, NAVY), null, false);
        list.addHeaderView(text("اضغط على الآية لقراءة تفسير ابن كثير\n"
                + "نص القرآن: مشروع تنزيل tanzil.net", 14, GOLD), null, false);
        list.setAdapter(adapter(rows, 26, font));
        list.setOnItemClickListener((parent, view, position, id) -> {
            int i = position - list.getHeaderViewsCount();
            if (i >= 0) open(sura, i + 1, 0);
        });
        list.setSelection(getIntent().getIntExtra("pos", 0));
        show(list);
    }

    void showTafsir() throws Exception {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView verse = text(verses().getJSONObject(aya - 1).getString("text")
                + " \u06DD" + number(aya), 24, NAVY);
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

    @Override
    protected void onPause() {
        super.onPause();
        if (sura > 0 && aya == 0 && list != null) {
            MainActivity.prefs(this).edit()
                    .putInt("lastSura", sura)
                    .putInt("lastPos", list.getFirstVisiblePosition())
                    .apply();
        }
    }

    void open(int s, int a, int pos) {
        startActivity(new Intent(this, QuranActivity.class)
                .putExtra("sura", s).putExtra("aya", a).putExtra("pos", pos));
    }

    void show(View content) {
        FrameLayout root = new FrameLayout(this);
        root.setFitsSystemWindows(true);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(content);
        setContentView(root);
    }

    ListView newList() {
        ListView l = new ListView(this);
        l.setDivider(new android.graphics.drawable.ColorDrawable(
                Color.argb(60, 150, 115, 50)));
        l.setDividerHeight(2);
        return l;
    }

    ArrayAdapter<CharSequence> adapter(List<CharSequence> rows, int size, Typeface face) {
        return new ArrayAdapter<CharSequence>(this, 0, rows) {
            @Override
            public View getView(int position, View old, ViewGroup parent) {
                TextView t = old instanceof TextView
                        ? (TextView) old : text("", size, NAVY);
                t.setTypeface(face);
                t.setText(getItem(position));
                return t;
            }
        };
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setLineSpacing(0, 1.25f);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        t.setPadding(pad, pad, pad, pad);
        return t;
    }

    JSONArray chapters() throws Exception {
        return new JSONObject(read("chapters.json")).getJSONArray("chapters");
    }

    JSONArray verses() throws Exception {
        return new JSONObject(read("quran.json")).getJSONArray(String.valueOf(sura));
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
