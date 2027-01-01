package com.qabas.minnoor;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class TodayVerseActivity extends Activity {
    static final int GREEN = Color.rgb(28, 66, 47);
    static final int GOLD = Color.rgb(150, 118, 58);
    static final int IVORY = Color.rgb(244, 238, 222);
    static final int CARD = Color.rgb(251, 247, 235);

    JSONObject quran;
    JSONArray chapters;
    MediaPlayer player;
    int surah, ayah, globalId;
    TextView audioButton;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setBackgroundColor(IVORY);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        try {
            quran = new JSONObject(read("quran.json"));
            chapters = new JSONObject(read("chapters.json")).getJSONArray("chapters");
            chooseDailyVerse();
            showVerse();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر تحميل آية اليوم", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    void chooseDailyVerse() throws Exception {
        int total = 0;
        for (int i = 0; i < chapters.length(); i++)
            total += chapters.getJSONObject(i).getInt("total_verses");
        long day = System.currentTimeMillis() / 86400000L;
        int target = (int)Math.floorMod(day, (long)total);
        for (int s = 1; s <= chapters.length(); s++) {
            int count = chapters.getJSONObject(s - 1).getInt("total_verses");
            if (target < count) {
                surah = s;
                ayah = target + 1;
                break;
            }
            target -= count;
        }
        globalId = 1;
        for (int s = 1; s < surah; s++)
            globalId += chapters.getJSONObject(s - 1).getInt("total_verses");
        globalId += ayah - 1;
    }

    void showVerse() throws Exception {
        String verse = quran.getJSONArray(String.valueOf(surah))
                .getJSONObject(ayah - 1).getString("text");
        String surahName = chapters.getJSONObject(surah - 1).getString("name");

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setPadding(dp(18), dp(20), dp(18), dp(24));

        TextView title = text("❖ آيَةُ اليَوْم ❖", 27, GOLD);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        add(page, title);

        TextView date = text(new SimpleDateFormat("EEEE، d MMMM yyyy", new Locale("ar"))
                .format(new Date()), 15, GREEN);
        add(page, date);

        TextView verseCard = text(verse + "  ﴿" + arabicNumber(ayah) + "﴾", 29, GREEN);
        verseCard.setLineSpacing(dp(8), 1.35f);
        verseCard.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        verseCard.setBackground(shape(CARD, GOLD, 20));
        verseCard.setPadding(dp(18), dp(28), dp(18), dp(28));
        add(page, verseCard);

        add(page, text("سورة " + surahName + " • الآية " + arabicNumber(ayah), 17, GOLD));

        TextView tafsirTitle = text("تفسير مختصر – ابن كثير", 21, GREEN);
        tafsirTitle.setTypeface(Typeface.DEFAULT_BOLD);
        add(page, tafsirTitle);

        String tafsir = readTafsir(surah, ayah);
        TextView tafsirText = text(tafsir, 19, Color.rgb(45, 45, 40));
        tafsirText.setGravity(Gravity.RIGHT);
        tafsirText.setLineSpacing(dp(5), 1.25f);
        tafsirText.setBackground(shape(CARD, GOLD, 16));
        tafsirText.setPadding(dp(14), dp(16), dp(14), dp(16));
        add(page, tafsirText);

        TextView benefitTitle = text("وقفة مع الآية", 20, GREEN);
        benefitTitle.setTypeface(Typeface.DEFAULT_BOLD);
        add(page, benefitTitle);
        add(page, text("اقرأ الآية بتدبّر، وتأمّل معناها، وحاول أن تجعل هدايتها حاضرة في عملك اليومي.", 17, Color.rgb(45,45,40)));

        audioButton = action("▶ استماع للآية", this::playVerse);
        add(page, audioButton);
        add(page, action("📖 فتح موضع الآية في المصحف", () ->
                startActivity(new Intent(this, QuranActivity.class)
                        .putExtra("sura", surah).putExtra("aya", ayah))));
        add(page, action("مشاركة الآية", () -> {
            String share = verse + "\n(سورة " + surahName + "، الآية " + arabicNumber(ayah) + ")"
                    + "\n\n" + tafsir;
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND)
                    .setType("text/plain").putExtra(Intent.EXTRA_TEXT, share), "مشاركة آية اليوم"));
        }));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    String readTafsir(int s, int a) {
        try {
            JSONArray list = new JSONArray(read("tafsir/" + s + ".json"));
            for (int i = 0; i < list.length(); i++) {
                JSONObject item = list.getJSONObject(i);
                if (item.optInt("ayah") == a) {
                    String t = item.optString("text").replaceAll("(?s)\\s*\\[\\[.*?\\]\\]", "").trim();
                    if (t.length() > 1200) t = t.substring(0, 1200).trim() + "…";
                    return t;
                }
            }
        } catch (Exception ignored) { }
        return "يمكنك قراءة التفسير الكامل بالضغط على فتح موضع الآية في المصحف.";
    }

    void playVerse() {
        try {
            stopAudio();
            int reciter = MainActivity.prefs(this).getInt("reciterIndex", 0);
            reciter = Math.max(0, Math.min(QuranActivity.RECITER_FOLDERS.length - 1, reciter));
            String url = QuranActivity.AUDIO_BASE + QuranActivity.RECITER_FOLDERS[reciter] + "/"
                    + String.format(Locale.US, "%03d%03d.mp3", surah, ayah);
            audioButton.setText("⏳ جارٍ التحميل...");
            player = new MediaPlayer();
            player.setDataSource(url);
            player.setOnPreparedListener(mp -> {
                mp.start();
                audioButton.setText("⏸ جارٍ الاستماع");
            });
            player.setOnCompletionListener(mp -> {
                audioButton.setText("▶ استماع للآية");
                stopAudio();
            });
            player.setOnErrorListener((mp, what, extra) -> {
                audioButton.setText("▶ استماع للآية");
                stopAudio();
                Toast.makeText(this, "تعذر تشغيل التلاوة، تحقق من الإنترنت", Toast.LENGTH_LONG).show();
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            audioButton.setText("▶ استماع للآية");
            stopAudio();
            Toast.makeText(this, "تعذر تشغيل التلاوة", Toast.LENGTH_SHORT).show();
        }
    }

    void stopAudio() {
        if (player != null) {
            try { if (player.isPlaying()) player.stop(); } catch (Exception ignored) {}
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
    }

    String read(String name) throws IOException {
        try (InputStream in = getAssets().open(name);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] b = new byte[16384]; int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            return out.toString("UTF-8");
        }
    }

    TextView action(String label, Runnable run) {
        TextView t = text(label, 17, CARD);
        t.setBackground(shape(GREEN, GOLD, 15));
        t.setPadding(dp(12), dp(14), dp(12), dp(14));
        t.setOnClickListener(v -> run.run());
        return t;
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER); t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setPadding(dp(5), dp(6), dp(5), dp(6));
        return t;
    }

    void add(LinearLayout parent, View child) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(7), 0, dp(7)); parent.addView(child, p);
    }

    GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill); d.setStroke(dp(1), stroke); d.setCornerRadius(dp(radius));
        return d;
    }

    String arabicNumber(int n) {
        StringBuilder b = new StringBuilder();
        for (char c : String.valueOf(n).toCharArray()) b.append((char)('\u0660' + c - '0'));
        return b.toString();
    }

    int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density); }

    @Override protected void onStop() { stopAudio(); super.onStop(); }
}
