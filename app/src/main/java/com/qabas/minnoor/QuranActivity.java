
package com.qabas.minnoor;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.*;
import android.text.*;
import android.text.method.LinkMovementMethod;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.net.*;
import java.util.concurrent.*;
import org.json.*;

public class QuranActivity extends Activity {

    static final String AUDIO_BASE = "https://everyayah.com/data/";
    static final String[] RECITER_NAMES = {
            "المنشاوي", "الطبلاوي", "السديس", "الشريم", "ماهر المعيقلي", "مشاري العفاسي", "محمد أيوب", "فارس عباد"
    };
    static final String[] RECITER_FOLDERS = {
            "Minshawy_Murattal_128kbps",
            "Mohammad_al_Tablaway_128kbps",
            "Abdurrahmaan_As-Sudais_192kbps",
            "Saood_bin_Ibraaheem_Ash-Shuraym_128kbps",
            "MaherAlMuaiqly128kbps",
            "Alafasy_128kbps",
            "Muhammad_Ayyoub_128kbps",
            "Fares_Abbad_64kbps"
    };

    int ink, gold, back, paper;
    int page, current = 1, lastTarget, playing = 0;
    MediaPlayer player;
    Typeface font;
    JSONArray chapters, pages;
    JSONObject quran;
    JSONArray tajweed;
    HashMap<String, JSONArray> tajweedMap = new HashMap<>();
    GestureDetector swipe;
    final ExecutorService pageLoader = Executors.newSingleThreadExecutor();
    volatile int pageRequest = 0;
    LinearLayout topBar, bottomBar;
    boolean barsVisible = true;
    boolean keepAwake = true;
    boolean memorizeMode = false;
    int memorizeStartId, memorizeEndId;
    int memorizeCyclesRemaining, memorizeCyclesTotal;

    void theme() {
        int t = MainActivity.prefs(this).getInt("theme", 0);
        if (t == 2) {
            // الوضع الليلي: أخضر رمادي داكن ونص سكري هادئ.
            ink = Color.rgb(232, 228, 217);       // #E8E4D9
            gold = Color.rgb(184, 155, 94);       // #B89B5E
            back = Color.rgb(18, 25, 23);         // #121917
            paper = Color.rgb(18, 25, 23);
        } else {
            // الوضع النهاري: ورق دافئ ونص زمردي داكن.
            ink = Color.rgb(27, 46, 37);          // #1B2E25
            gold = Color.rgb(184, 155, 94);       // #B89B5E
            back = Color.rgb(247, 245, 239);      // #F7F5EF
            paper = Color.WHITE;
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
                if (page == 0) return false;
                boolean vertical = MainActivity.prefs(QuranActivity.this).getBoolean("quran_vertical", false);
                if (vertical) {
                    if (Math.abs(vy) < 800 || Math.abs(vy) < Math.abs(vx) * 1.2f) return false;
                    turn(vy > 0 ? page - 1 : page + 1, 0);
                } else {
                    if (Math.abs(vx) < 800 || Math.abs(vx) < 2 * Math.abs(vy)) return false;
                    turn(vx > 0 ? page + 1 : page - 1, 0);
                }
                return true;
            }
        });

        try {
            chapters = new JSONObject(read("chapters.json")).getJSONArray("chapters");
            quran = new JSONObject(read("quran.json"));
            pages = new JSONArray(read("pages.json"));

            // تحميل بيانات التجويد
            tajweed = new JSONArray(read("tajweed.json"));
            loadTajweed();

            if (MainActivity.prefs(this).getInt("khDays", 0) > 0) {
                KhatmaReminderReceiver.schedule(this);
            }
            int sura = getIntent().getIntExtra("sura", 0);
            if (sura > 0) showTafsir(sura, getIntent().getIntExtra("aya", 1));
            else if (getIntent().getBooleanExtra("open_khatma", false)) khatma();
            else showList();

        } catch (Exception e) {
            show(text("تعذر فتح الملف: " + e.getMessage(), 18, ink));
        }
    }

    // ===== تحميل بيانات التجويد =====

    void loadTajweed() {
        tajweedMap.clear();

        for (int i = 0; i < tajweed.length(); i++) {
            JSONObject verse = tajweed.optJSONObject(i);
            if (verse == null) continue;

            int surah = verse.optInt("surah");
            int ayah = verse.optInt("ayah");

            JSONArray annotations = verse.optJSONArray("annotations");

            if (surah > 0 && ayah > 0 && annotations != null) {
                tajweedMap.put(surah + ":" + ayah, annotations);
            }
        }
    }

    // ===== ألوان أحكام التجويد =====

    int ruleColor(String rule) {
        if (rule == null) return ink;

        String r = rule.toLowerCase(Locale.ROOT);

        if (r.contains("hamzat_wasl")
                || r.contains("lam_shamsiyyah")
                || r.contains("silent")) {
            return Color.rgb(135, 135, 135);
        }

        if (r.contains("qalqalah")) {
            return Color.rgb(210, 55, 55);
        }

        if (r.contains("ghunnah")) {
            return Color.rgb(30, 145, 75);
        }

        if (r.contains("ikhfa")) {
            return Color.rgb(20, 145, 155);
        }

        if (r.contains("idgham")) {
            return Color.rgb(40, 100, 195);
        }

        if (r.contains("iqlab")) {
            return Color.rgb(220, 125, 35);
        }

        if (r.contains("madd")) {
            return Color.rgb(155, 75, 175);
        }

        if (r.contains("tafkhim")) {
            return Color.rgb(165, 90, 40);
        }

        if (r.contains("tarqiq")) {
            return Color.rgb(90, 125, 165);
        }

        return Color.rgb(185, 105, 45);
    }

    // ===== تطبيق ألوان التجويد على الآية =====

    // توحيد لون نص المصحف: جميع الحروف بالأسود دون تلوين أحكام التجويد.
    void applyTajweed(
            SpannableStringBuilder out,
            int from,
            String original,
            int removed,
            int surah,
            int ayah
    ) {
        // لا نضيف ألوانًا على حروف الآيات.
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
            stop();
            page = 0;
            showList();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        stop();
    }

    // ===== التلاوة =====

    void play(int id) {
        release();

        if (id > 6236) {
            playing = 0;
            turn(page, 0);
            return;
        }

        playing = id;
        turn(pageOf(id), id);

        int s = suraOf(id);
        String url = AUDIO_BASE + reciterFolder() + "/" 
                + String.format(Locale.US, "%03d%03d.mp3",
                s, id - firstId(s) + 1);

        try {
            player = new MediaPlayer();
            player.setDataSource(url);
            player.setOnPreparedListener(MediaPlayer::start);
            player.setOnCompletionListener(m -> onAudioCompleted());

            player.setOnErrorListener((m, a, b) -> {
                toast("تعذر تشغيل التلاوة، تأكد من الإنترنت");
                stop();
                turn(page, 0);
                return true;
            });

            player.prepareAsync();

        } catch (IOException e) {
            toast("تعذر تشغيل التلاوة");
            stop();
        }
    }

    int reciterIndex() {
        int selected = MainActivity.prefs(this).getInt("reciterIndex", 0);
        return Math.max(0, Math.min(RECITER_NAMES.length - 1, selected));
    }

    String reciterFolder() {
        return RECITER_FOLDERS[reciterIndex()];
    }

    TextView reciterButton() {
        TextView control = new TextView(this);
        control.setText("القارئ الحالي: " + RECITER_NAMES[reciterIndex()] + "  ▼");
        control.setTextSize(15);
        control.setTextColor(ink);
        control.setGravity(Gravity.CENTER);
        control.setPadding(dp(10), dp(7), dp(10), dp(7));
        control.setBackground(frame(Color.rgb(245, 250, 244), 1, 7));
        control.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("اختر القارئ")
                    .setSingleChoiceItems(RECITER_NAMES, reciterIndex(), (dialog, which) -> {
                        MainActivity.prefs(this).edit().putInt("reciterIndex", which).apply();
                        if (playing > 0) stop();
                        dialog.dismiss();
                        turn(page, 0);
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
        });
        return control;
    }

    void release() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    void stop() {
        release();
        playing = 0;
        memorizeMode = false;
        memorizeCyclesRemaining = 0;
    }

    void onAudioCompleted() {
        int completedId = playing;
        if (memorizeMode) {
            if (completedId >= memorizeEndId) {
                memorizeCyclesRemaining--;
                if (memorizeCyclesRemaining > 0) {
                    play(memorizeStartId);
                } else {
                    stop();
                    toast("انتهى تكرار المقطع، أحسنت");
                    turn(page, 0);
                }
            } else {
                play(completedId + 1);
            }
            return;
        }
        play(completedId + 1);
    }

    // ===== القائمة =====

    void showList() {
        List<Integer> suras = new ArrayList<>();
        for (int s = 1; s <= 114; s++) suras.add(s);

        LinearLayout pageBox = new LinearLayout(this);
        pageBox.setOrientation(LinearLayout.VERTICAL);
        pageBox.setBackgroundColor(back);

        TextView title = text("فهرس سور القرآن الكريم", 23, Color.BLACK);
        title.setTypeface(font, Typeface.BOLD);
        title.setBackground(frame(paper, 1, 8));
        pageBox.addView(title, new LinearLayout.LayoutParams(-1, dp(58)));

        LinearLayout shortcuts = new LinearLayout(this);
        shortcuts.setOrientation(LinearLayout.HORIZONTAL);
        shortcuts.setGravity(Gravity.CENTER);
        shortcuts.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        shortcuts.addView(head("متابعة آخر صفحة", () ->
                turn(MainActivity.prefs(this).getInt("lastPage", 1), 0)),
                new LinearLayout.LayoutParams(0, dp(48), 1));
        shortcuts.addView(head("علاماتي", this::showMarks),
                new LinearLayout.LayoutParams(0, dp(48), 1));
        shortcuts.addView(head("خطة الختمة", this::khatma),
                new LinearLayout.LayoutParams(0, dp(48), 1));
        shortcuts.addView(head("إحصائياتي", this::showReadingStats),
                new LinearLayout.LayoutParams(0, dp(48), 1));
        shortcuts.addView(head("الحفظ", () -> showMemorizationSetup(1, 1)),
                new LinearLayout.LayoutParams(0, dp(48), 1));
        pageBox.addView(shortcuts);

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(dp(5));
        list.setPadding(dp(7), dp(5), dp(7), dp(8));
        list.setClipToPadding(false);
        list.setAdapter(new ArrayAdapter<Integer>(this, 0, suras) {
            @Override
            public View getView(int position, View old, ViewGroup parent) {
                int s = getItem(position);
                LinearLayout card = new LinearLayout(QuranActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                card.setPadding(dp(12), dp(7), dp(12), dp(7));
                card.setBackground(frame(paper, 1, 9));

                TextView numberView = text(number(s), 17, gold);
                numberView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                numberView.setBackground(frame(Color.rgb(245, 240, 224), 1, 24));
                LinearLayout.LayoutParams numberParams =
                        new LinearLayout.LayoutParams(dp(42), dp(42));
                numberParams.setMargins(0, 0, 0, 0);
                card.addView(numberView, numberParams);

                LinearLayout details = new LinearLayout(QuranActivity.this);
                details.setOrientation(LinearLayout.VERTICAL);
                details.setGravity(Gravity.CENTER_VERTICAL);
                details.setPadding(dp(12), 0, dp(8), 0);
                TextView suraName = text("سورة " + info(s).optString("name"), 18, Color.BLACK);
                suraName.setTypeface(font, Typeface.BOLD);
                suraName.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
                TextView meta = text(kind(s) + " • " + count(s), 12, ink);
                meta.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
                details.addView(suraName);
                details.addView(meta);
                card.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
                TextView arrow = text("‹", 25, gold);
                card.addView(arrow, new LinearLayout.LayoutParams(dp(24), -1));
                return card;
            }
        });
        list.setOnItemClickListener((parent, view, position, id) -> openSura(suras.get(position)));
        pageBox.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        show(pageBox);
    }

    TextView head(String label, Runnable action) {
        TextView t = text(label, 20, gold);
        t.setOnClickListener(v -> action.run());
        return t;
    }

    // ===== العلامات =====

    List<Integer> marks() {
        List<Integer> out = new ArrayList<>();

        String saved = MainActivity.prefs(this).getString("marks", null);

        if (saved == null) {
            int old = MainActivity.prefs(this).getInt("mark", 0);
            if (old > 0) out.add(old);
        } else {
            for (String s : saved.split(",")) {
                if (!s.isEmpty()) out.add(Integer.parseInt(s));
            }
        }

        return out;
    }

    void toggleMark(int id) {
        List<Integer> m = marks();

        if (!m.remove(Integer.valueOf(id))) m.add(id);

        Collections.sort(m);

        StringBuilder s = new StringBuilder();
        for (int i : m) s.append(i).append(',');

        MainActivity.prefs(this).edit().putString("marks", s.toString()).apply();
    }

    void showMarks() {
        List<Integer> m = marks();

        if (m.isEmpty()) {
            toast("اضغط على آية لحفظ علامة");
            return;
        }

        String[] items = new String[m.size()];

        for (int i = 0; i < items.length; i++) {
            items[i] = name(m.get(i));
        }

        new AlertDialog.Builder(this)
                .setTitle("علاماتي")
                .setItems(items, (d, which) ->
                        turn(pageOf(m.get(which)), m.get(which)))
                .show();
    }

    // ===== الختمة =====

    void khatma() {
        SharedPreferences p = MainActivity.prefs(this);
        int days = p.getInt("khDays", 0);

        if (days == 0) {
            int[] plans = {30, 60, 90};
            String[] items = {
                    "ختمة في ٣٠ يوم",
                    "ختمة في ٦٠ يوم",
                    "ختمة في ٩٠ يوم"
            };

            new AlertDialog.Builder(this)
                    .setTitle("اختر خطة الختمة")
                    .setItems(items, (d, which) -> {
                        p.edit().putInt("khDays", plans[which])
                                .putInt("khNext", 1)
                                .remove("khDoneDate").apply();
                        KhatmaReminderReceiver.schedule(this);
                        khatma();
                    })
                    .show();
            return;
        }

        int from = p.getInt("khNext", 1);
        int to = Math.min(604,
                from + (int) Math.ceil(604.0 / days) - 1);

        new AlertDialog.Builder(this)
                .setTitle("ورد اليوم")
                .setMessage("من صفحة " + number(from)
                        + " إلى صفحة " + number(to))
                .setPositiveButton("اقرأ الورد",
                        (d, w) -> turn(from, 0))
                .setNeutralButton("أتممت الورد", (d, w) -> {
                    p.edit().putString("khDoneDate",
                            new java.text.SimpleDateFormat("yyyyMMdd", Locale.US)
                                    .format(new java.util.Date())).apply();
                    if (to == 604) {
                        p.edit().remove("khDays").remove("khNext").apply();
                        KhatmaReminderReceiver.cancel(this);
                        toast("أتممت الختمة، تقبل الله منك");
                    } else {
                        p.edit().putInt("khNext", to + 1).apply();
                        khatma();
                    }
                })
                .setNegativeButton("إلغاء الخطة",
                        (d, w) -> {
                            p.edit().remove("khDays").remove("khNext")
                                    .remove("khDoneDate").apply();
                            KhatmaReminderReceiver.cancel(this);
                        })
                .show();
    }

    // ===== الصفحة =====

    void openSura(int s) {
        current = s;
        int first = firstId(s);
        turn(pageOf(first), first);
    }

    int firstId(int s) {
        int id = 1;
        for (int i = 1; i < s; i++) {
            id += info(i).optInt("total_verses");
        }
        return id;
    }

    int suraOf(int id) {
        int s = 1;
        while (s < 114 && firstId(s + 1) <= id) s++;
        return s;
    }

    String name(int id) {
        int s = suraOf(id);
        return "سورة " + info(s).optString("name")
                + " - آية " + number(id - firstId(s) + 1);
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
        recordReadPage(p);

        MainActivity.prefs(this).edit().putInt("lastPage", p).apply();

        try {
            showPage(target);
        } catch (Exception e) {
            show(text("تعذر فتح الصفحة: " + e.getMessage(), 18, ink));
        }
    }


    // ===== إحصائيات القراءة =====

    String readingDayKey(Calendar day) {
        return new java.text.SimpleDateFormat("yyyyMMdd", Locale.US)
                .format(day.getTime());
    }

    void recordReadPage(int pageNumber) {
        SharedPreferences prefs = MainActivity.prefs(this);
        String pageValue = String.valueOf(pageNumber);
        Set<String> allPages = new HashSet<>(
                prefs.getStringSet("reading_pages_all", new HashSet<>()));
        allPages.add(pageValue);

        Calendar today = Calendar.getInstance();
        String dayKey = readingDayKey(today);
        String dailyKey = "reading_pages_" + dayKey;
        Set<String> dailyPages = new HashSet<>(
                prefs.getStringSet(dailyKey, new HashSet<>()));
        dailyPages.add(pageValue);

        prefs.edit()
                .putStringSet("reading_pages_all", allPages)
                .putStringSet(dailyKey, dailyPages)
                .apply();
    }

    void showReadingStats() {
        SharedPreferences prefs = MainActivity.prefs(this);
        Set<String> allPages = new HashSet<>(
                prefs.getStringSet("reading_pages_all", new HashSet<>()));

        Calendar today = Calendar.getInstance();
        String todayKey = readingDayKey(today);
        Set<String> todayPages = new HashSet<>(
                prefs.getStringSet("reading_pages_" + todayKey, new HashSet<>()));

        int weekPages = 0;
        Calendar day = (Calendar) today.clone();
        for (int i = 0; i < 7; i++) {
            Set<String> daily = prefs.getStringSet(
                    "reading_pages_" + readingDayKey(day), new HashSet<>());
            weekPages += daily == null ? 0 : daily.size();
            day.add(Calendar.DAY_OF_YEAR, -1);
        }

        int completedJuz = 0;
        int[] juzStarts = {
                1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
                201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
                402, 422, 442, 462, 482, 502, 522, 542, 562, 582
        };
        for (int juz = 0; juz < juzStarts.length; juz++) {
            int endPage = juz == juzStarts.length - 1
                    ? 604 : juzStarts[juz + 1] - 1;
            boolean complete = true;
            for (int p = juzStarts[juz]; p <= endPage; p++) {
                if (!allPages.contains(String.valueOf(p))) {
                    complete = false;
                    break;
                }
            }
            if (complete) completedJuz++;
        }

        String message = "صفحات قرأتها اليوم: " + number(todayPages.size())
                + "\nصفحات القراءة خلال آخر ٧ أيام: " + number(weekPages)
                + "\nإجمالي الصفحات التي زرتها: " + number(allPages.size())
                + " من ٦٠٤"
                + "\nالأجزاء التي أتممت صفحاتها: " + number(completedJuz)
                + " من ٣٠ جزءًا";

        new AlertDialog.Builder(this)
                .setTitle("إحصائيات القراءة")
                .setMessage(message)
                .setPositiveButton("حسنًا", null)
                .show();
    }

    // ===== عارض مصحف المدينة المنورة: صفحة ثابتة من 15 سطرًا =====

    void showPage(int target) {
        final int requestedPage = page;
        final int request = ++pageRequest;
        pageLoader.execute(() -> {
            try {
                JSONObject data = new JSONObject(read(
                        "mushaf-pages/page-" + String.format(Locale.US, "%03d", requestedPage) + ".json"));
                Typeface pageTypeface = Typeface.createFromFile(
                        downloadMushafFont(requestedPage, false));
                Typeface basmallahTypeface = Typeface.createFromFile(
                        downloadMushafFont(0, true));
                runOnUiThread(() -> {
                    if (request != pageRequest || page != requestedPage || isFinishing()) return;
                    try {
                        buildMadinahPage(data, pageTypeface, basmallahTypeface, target);
                    } catch (Exception e) {
                        showLegacyAfterMadinahError(target, e);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (request != pageRequest || page != requestedPage || isFinishing()) return;
                    showLegacyAfterMadinahError(target, e);
                });
            }
        });
    }

    File downloadMushafFont(int pageNumber, boolean basmallah) throws Exception {
        File folder = new File(getFilesDir(), "mushaf-fonts");
        if (!folder.exists() && !folder.mkdirs()) throw new IOException("تعذر إنشاء مجلد الخطوط");
        String fileName = basmallah ? "QCF2BSML.ttf"
                : String.format(Locale.US, "QCF2%03d.ttf", pageNumber);
        File target = new File(folder, fileName);
        if (target.isFile() && target.length() > 10000) return target;

        String url = basmallah
                ? "https://raw.githubusercontent.com/nuqayah/qpc-fonts/8a4f39d563ea69c994416a1692827e38156c548d/mushaf-v2/QCF2BSML.ttf"
                : "https://raw.githubusercontent.com/nuqayah/qpc-fonts/8a4f39d563ea69c994416a1692827e38156c548d/mushaf-v2/" + fileName;
        File temp = new File(folder, fileName + ".tmp");
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(20000);
        connection.setInstanceFollowRedirects(true);
        try (InputStream in = connection.getInputStream();
             FileOutputStream out = new FileOutputStream(temp)) {
            byte[] buffer = new byte[16384];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
        } finally {
            connection.disconnect();
        }
        if (!temp.isFile() || temp.length() < 10000) {
            temp.delete();
            throw new IOException("ملف خط المصحف غير مكتمل");
        }
        if (target.exists()) target.delete();
        if (!temp.renameTo(target)) throw new IOException("تعذر حفظ خط المصحف");
        return target;
    }

    void showLegacyAfterMadinahError(int target, Exception error) {
        try {
            toast("تعذر تحميل خط الصفحة؛ سيتم عرض النسخة الاحتياطية");
            showLegacyPage(target);
        } catch (Exception fallbackError) {
            show(text("تعذر فتح الصفحة: " + fallbackError.getMessage(), 18, ink));
        }
    }

    // عارض صفحة المصحف مع إبقاء كل كلمة في عنصر مستقل بخط الصفحة المخصص.
    // هذا يمنع Android من إعادة تشكيل/ترميز محارف QPC الخاصة داخل سطر مركب.
    void buildMadinahPage(JSONObject data, Typeface pageTypeface,
                          Typeface basmallahTypeface, int target) throws Exception {
        JSONArray lines = data.getJSONArray("lines");
        int firstGlobal = firstGlobalId(lines);
        if (firstGlobal > 0) current = suraOf(firstGlobal);
        int size = MainActivity.prefs(this).getInt("size2", 28) + 1;
        List<Integer> savedMarks = marks();

        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int lineHeight = Math.max(42, Math.min(58,
                (screenHeight - dp(190)) / 15));
        // احسب مساحة السطر الفعلية حتى لا تتجاوز الحروف والزخارف إطار الصفحة.
        float density = getResources().getDisplayMetrics().density;
        float availableLineWidth = getResources().getDisplayMetrics().widthPixels - dp(54);
        Paint measurePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        measurePaint.setTypeface(pageTypeface);
        measurePaint.setStyle(Paint.Style.FILL);
        Rect glyphBounds = new Rect();
        float maxGlyphHeight = 0f;

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(4), dp(4), dp(4), dp(4));
        outer.setClipChildren(false);
        outer.setClipToPadding(false);
        outer.setBackground(frame(back, 1, 5));

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(6), dp(5), dp(6), dp(5));
        sheet.setClipChildren(false);
        sheet.setClipToPadding(false);
        sheet.setBackground(frame(paper, 0, 3));
        outer.addView(sheet, new LinearLayout.LayoutParams(-1, -1));

        for (int i = 0; i < lines.length(); i++) {
            JSONObject line = lines.getJSONObject(i);
            String type = line.optString("type", "blank");

            if ("blank".equals(type)) {
                sheet.addView(new View(this),
                        new LinearLayout.LayoutParams(-1, dp(lineHeight)));
                continue;
            }

            if ("surah_name".equals(type)) {
                JSONObject decor = line.optJSONObject("decor");
                int s = decor == null ? 1 : decor.optInt("surah", 1);
                TextView heading = text("سُورَةُ " + info(s).optString("name"),
                        Math.max(20, size - 2), Color.BLACK);
                heading.setTypeface(font);
                heading.setGravity(Gravity.CENTER);
                heading.setIncludeFontPadding(true);
                heading.setPadding(dp(4), 0, dp(4), 0);
                heading.setBackground(frame(Color.rgb(245, 250, 244), 1, 4));
                sheet.addView(heading,
                        new LinearLayout.LayoutParams(-1, dp(lineHeight)));
                continue;
            }

            if ("basmallah".equals(type)) {
                TextView b = text("﷽", size + 1, Color.BLACK);
                b.setTypeface(basmallahTypeface);
                b.getPaint().setStyle(Paint.Style.FILL);
                b.setGravity(Gravity.CENTER);
                b.setIncludeFontPadding(true);
                b.setPadding(0, 0, 0, 0);
                sheet.addView(b,
                        new LinearLayout.LayoutParams(-1, dp(lineHeight)));
                continue;
            }

            JSONArray words = line.optJSONArray("words");
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            row.setClipChildren(false);
            row.setClipToPadding(false);

            // قياس مجموع محارف السطر بخط الصفحة نفسه ثم تصغيرها بنسبة موحدة.
            float measuredLineWidth = 0f;
            if (words != null) {
                measurePaint.setTextSize(size * density);
                Paint.FontMetrics fontMetrics = measurePaint.getFontMetrics();
                maxGlyphHeight = Math.max(0f, fontMetrics.bottom - fontMetrics.top);
                for (int w = 0; w < words.length(); w++) {
                    JSONObject word = words.optJSONObject(w);
                    if (word == null) continue;
                    String glyph = word.optString("qpcV2");
                    if (!glyph.isEmpty()) {
                        boolean marker = "marker".equals(word.optString("kind"));
                        measuredLineWidth += measurePaint.measureText(glyph) + dp(marker ? 4 : 2);
                        // قياس حدود الرسم الفعلية لكل كلمة، بما فيها الحركات والمدود.
                        measurePaint.getTextBounds(glyph, 0, glyph.length(), glyphBounds);
                        maxGlyphHeight = Math.max(maxGlyphHeight, glyphBounds.height());
                    }
                }
            }
            float widthScale = measuredLineWidth > 0
                    ? Math.min(1f, availableLineWidth / measuredLineWidth) : 1f;
            // اترك هامش أمان رأسيًا حتى لا تُقصّ العلامات أعلى الحروف أو أسفلها.
            float heightScale = maxGlyphHeight > 0
                    ? Math.min(1f, Math.max(1f, lineHeight * density - dp(6)) / maxGlyphHeight)
                    : 1f;
            float lineScale = Math.max(0.1f, Math.min(widthScale, heightScale));

            if (words != null) {
                for (int w = 0; w < words.length(); w++) {
                    JSONObject word = words.getJSONObject(w);
                    String[] parts = word.optString("location").split(":");
                    if (parts.length != 3) continue;

                    int surah = Integer.parseInt(parts[0]);
                    int ayah = Integer.parseInt(parts[1]);
                    int wordNumber = Integer.parseInt(parts[2]);
                    int globalId = firstId(surah) + ayah - 1;
                    String glyph = word.optString("qpcV2");
                    if (glyph.isEmpty()) continue;

                    boolean marker = "marker".equals(word.optString("kind"));
                    int wordColor = Color.BLACK;
                    TextView token = new TextView(this);
                    token.setText(glyph);
                    token.setTypeface(pageTypeface);
                    token.getPaint().setStyle(Paint.Style.FILL_AND_STROKE);
                    token.getPaint().setStrokeWidth(0.22f);
                    token.setTextSize(size * lineScale);
                    token.setTextColor(Color.rgb(0, 0, 0));
                    token.setGravity(Gravity.CENTER);
                    token.setIncludeFontPadding(true);
                    token.setSingleLine(true);
                    token.setPadding(dp(marker ? 2 : 1), 0, dp(marker ? 2 : 1), 0);
                    token.setOnClickListener(v -> choose(globalId));

                    if (globalId == playing || savedMarks.contains(globalId)) {
                        token.setBackgroundColor(globalId == playing
                                ? Color.argb(90, 90, 160, 110)
                                : Color.argb(65, 191, 155, 84));
                    }
                    row.addView(token, new LinearLayout.LayoutParams(-2, -1));
                }
            }
            sheet.addView(row, new LinearLayout.LayoutParams(-1, dp(lineHeight)));
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(4), dp(4), dp(4), dp(4));
        scroll.addView(outer, new ScrollView.LayoutParams(-1, -1));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.VERTICAL);
        TextView title = text("سورة " + info(current).optString("name")
                + " • الجزء " + number(juzForPage(page)) + " • صفحة " + number(page), 15, ink);
        title.setBackground(frame(paper, 0, 2));
        title.setOnClickListener(v -> quickSearch());
        topBar.addView(title);
        topBar.addView(bar(button("بحث", this::quickSearch), button("الفهرس", this::showIndex)));
        content.addView(topBar, new LinearLayout.LayoutParams(-1, -2));
        content.addView(reciterButton(), new LinearLayout.LayoutParams(-1, -2));
        content.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        // شريط أفقي واحد ثابت أسفل كل صفحة، يضم أدوات المصحف في صف واحد.
        bottomBar = bar(
                button("الفهرس", this::showIndex),
                button("A− / A+", this::fontSettings),
                button("☆ فاصل", () -> { int id=firstGlobalId(data.optJSONArray("lines")); if(id>0){toggleMark(id);toast("تم حفظ موضعك");} }),
                button(playing > 0 ? "■ إيقاف" : "▶ تلاوة", () -> {
                    if (playing > 0) { stop(); turn(page, 0); }
                    else { int id=firstGlobalId(data.optJSONArray("lines")); if(id>0) play(id); }
                })
        );
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER);
        bottomBar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bottomBar.setBackground(frame(paper, 1, 8));
        bottomBar.setPadding(dp(3), dp(2), dp(3), dp(2));
        content.addView(bottomBar, new LinearLayout.LayoutParams(-1, dp(54)));
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(back);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));

        // أسهم تقليب واضحة على جانبي صفحة المصحف.
        TextView previousPage = pageArrow("‹", "الصفحة السابقة");
        FrameLayout.LayoutParams previousParams = new FrameLayout.LayoutParams(
                dp(28), dp(40), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        previousParams.setMargins(0, 0, dp(3), 0);
        root.addView(previousPage, previousParams);
        previousPage.setOnClickListener(v -> turn(page - 1, 0));

        TextView nextPage = pageArrow("›", "الصفحة التالية");
        FrameLayout.LayoutParams nextParams = new FrameLayout.LayoutParams(
                dp(28), dp(40), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        nextParams.setMargins(dp(3), 0, 0, 0);
        root.addView(nextPage, nextParams);
        nextPage.setOnClickListener(v -> turn(page + 1, 0));

        scroll.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP && event.getY()>v.getHeight()*.30f && event.getY()<v.getHeight()*.70f) toggleBars();
            return false;
        });
        show(root);
    }


    TextView pageArrow(String glyph, String description) {
        TextView arrow = new TextView(this);
        arrow.setText(glyph);
        arrow.setContentDescription(description);
        arrow.setTextSize(25);
        arrow.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        arrow.setTextColor(Color.WHITE);
        arrow.setGravity(Gravity.CENTER);
        arrow.setBackground(frame(Color.argb(190, 27, 46, 37), 1, 9));
        arrow.setElevation(dp(8));
        arrow.setClickable(true);
        arrow.setFocusable(true);
        return arrow;
    }

    void toggleBars() {
        barsVisible=!barsVisible;
        if(topBar!=null) topBar.setVisibility(barsVisible?View.VISIBLE:View.GONE);
        if(bottomBar!=null) bottomBar.setVisibility(barsVisible?View.VISIBLE:View.GONE);
    }
    int juzForPage(int p) {
        int[] starts={1,22,42,62,82,102,121,142,162,182,201,222,242,262,282,302,322,342,362,382,402,422,442,462,482,502,522,542,562,582};
        int j=1; for(int i=0;i<starts.length;i++) if(p>=starts[i]) j=i+1; return j;
    }
    void showIndex() {
        String[] items={"السور","الأجزاء","علاماتي","مفضلتي","متابعة آخر موضع"};
        new AlertDialog.Builder(this).setTitle("فهرس المصحف").setItems(items,(d,w)->{
            if(w==0) showList(); else if(w==1) showJuzList(); else if(w==2) showMarks();
            else if(w==3) showFavorites(); else turn(MainActivity.prefs(this).getInt("lastPage",1),0);
        }).show();
    }
    void showJuzList() {
        String[] names=new String[30]; for(int i=0;i<30;i++) names[i]="الجزء "+number(i+1);
        new AlertDialog.Builder(this).setTitle("اختر الجزء").setItems(names,(d,w)->{
            int[] starts={1,22,42,62,82,102,121,142,162,182,201,222,242,262,282,302,322,342,362,382,402,422,442,462,482,502,522,542,562,582};
            turn(starts[w],0);
        }).show();
    }
    void quickSearch() {
        EditText input=new EditText(this); input.setSingleLine(true); input.setHint("اسم السورة أو رقم الصفحة");
        new AlertDialog.Builder(this).setTitle("بحث سريع").setView(input).setPositiveButton("انتقال",(d,w)->{
            String q=input.getText().toString().trim();
            try { int n=Integer.parseInt(q); if(n>=1 && n<=604) turn(n,0); }
            catch(Exception e){ for(int s=1;s<=114;s++) if(info(s).optString("name").contains(q)){openSura(s);break;} }
        }).setNegativeButton("إلغاء",null).show();
    }
    void fontSettings() {
        String[] a={"تصغير الخط","تكبير الخط","الوضع النهاري / الليلي","التقليب الأفقي / العمودي","تبديل إبقاء الشاشة مضاءة"};
        new AlertDialog.Builder(this).setTitle("إعدادات القراءة").setItems(a,(d,w)->{
            if(w==0) resize(-2); else if(w==1) resize(2); else if(w==2) nextTheme();
            else if(w==3){boolean v=MainActivity.prefs(this).getBoolean("quran_vertical",false);MainActivity.prefs(this).edit().putBoolean("quran_vertical",!v).apply();toast(!v?"تم تفعيل التمرير العمودي":"تم تفعيل التقليب الأفقي");}
            else {keepAwake=!keepAwake;if(keepAwake)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
        }).show();
    }
    List<Integer> favorites() {
        List<Integer> out=new ArrayList<>(); String raw=MainActivity.prefs(this).getString("quran_favorites","");
        for(String x:raw.split(",")) try{if(!x.isEmpty())out.add(Integer.parseInt(x));}catch(Exception ignored){}
        return out;
    }
    void toggleFavorite(int id) {
        List<Integer> a=favorites(); if(!a.remove(Integer.valueOf(id)))a.add(id);
        StringBuilder b=new StringBuilder();for(int x:a)b.append(x).append(',');
        MainActivity.prefs(this).edit().putString("quran_favorites",b.toString()).apply();
    }
    void showFavorites() {
        List<Integer> a=favorites(); if(a.isEmpty()){toast("لا توجد آيات محفوظة");return;}
        String[] labels=new String[a.size()];for(int i=0;i<a.size();i++)labels[i]=name(a.get(i));
        new AlertDialog.Builder(this).setTitle("مفضلتي").setItems(labels,(d,w)->turn(pageOf(a.get(w)),a.get(w))).show();
    }

    TextView playbackButton(JSONObject data) {
        TextView control = new TextView(this);
        control.setText(playing > 0 ? "■ إيقاف التلاوة" : "▶ تشغيل القرآن الكريم");
        control.setTextSize(17);
        control.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        control.setTextColor(Color.WHITE);
        control.setGravity(Gravity.CENTER);
        control.setMinHeight(dp(48));
        control.setPadding(dp(12), dp(8), dp(12), dp(8));
        control.setBackground(frame(Color.rgb(35, 125, 70), 1, 8));
        control.setOnClickListener(v -> {
            if (playing > 0) {
                stop();
                turn(page, 0);
            } else {
                int firstIdOnPage = firstGlobalId(data.optJSONArray("lines"));
                if (firstIdOnPage > 0) play(firstIdOnPage);
            }
        });
        return control;
    }

    int firstGlobalId(JSONArray lines) {
        if (lines == null) return 0;
        for (int i = 0; i < lines.length(); i++) {
            JSONArray words = lines.optJSONObject(i) == null ? null
                    : lines.optJSONObject(i).optJSONArray("words");
            if (words == null) continue;
            for (int j = 0; j < words.length(); j++) {
                String[] p = words.optJSONObject(j).optString("location").split(":");
                if (p.length == 3) {
                    try { return firstId(Integer.parseInt(p[0])) + Integer.parseInt(p[1]) - 1; }
                    catch (Exception ignored) { }
                }
            }
        }
        return 0;
    }

    int tajweedColorForWord(int surah, int ayah, int wordNumber, boolean marker) {
        if (marker) return gold;
        JSONArray annotations = tajweedMap.get(surah + ":" + ayah);
        if (annotations == null) return ink;
        try {
            String verse = quran.getJSONArray(String.valueOf(surah))
                    .getJSONObject(ayah - 1).getString("text");
            String[] tokens = verse.trim().split("\\s+");
            if (wordNumber < 1 || wordNumber > tokens.length) return ink;
            int start = 0;
            for (int i = 0; i < wordNumber - 1; i++) start += tokens[i].length() + 1;
            int end = start + tokens[wordNumber - 1].length();
            for (int i = 0; i < annotations.length(); i++) {
                JSONObject a = annotations.optJSONObject(i);
                if (a == null) continue;
                int aStart = a.optInt("start", -1);
                int aEnd = a.optInt("end", -1);
                if (aStart < end && aEnd > start) return ruleColor(a.optString("rule", ""));
            }
        } catch (Exception ignored) { }
        return ink;
    }

    void showLegacyPage(int target) throws Exception {
        int size = MainActivity.prefs(this).getInt("size2", 28);

        List<Integer> marks = marks();

        int start = pages.getInt(page);
        int end = pages.getInt(page + 1);

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(12), dp(12), dp(12), dp(12));

        TextView goal = null;
        int goalAt = 0;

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
            TextView body = text("", size, ink);

            for (int v = 1; v <= total && id < end; v++, id++) {
                if (id < start) continue;

                String originalWords =
                        verses.getJSONObject(v - 1).getString("text");

                String words = originalWords;
                int removed = 0;

                if (v == 1) {
                    sheet.addView(header(s));

                    if (s != 1 && s != 9) {
                        int cut = -1;

                        for (int k = 0; k < 4; k++) {
                            cut = words.indexOf(' ', cut + 1);
                        }

                        if (cut > 0) {
                            TextView basmala =
                                    text(words.substring(0, cut), size, ink);
                            basmala.setTypeface(font);
                            sheet.addView(basmala);

                            removed = cut + 1;
                            words = words.substring(removed);
                        }
                    }
                }

                int from = out.length();

                // إضافة نص الآية
                out.append(words);

                // تطبيق ألوان التجويد
                applyTajweed(
                        out,
                        from,
                        originalWords,
                        removed,
                        s,
                        v
                );

                // إضافة علامة نهاية الآية
                out.append(" \u06DD").append(number(v)).append(" ");

                final int an = id;

                out.setSpan(new ClickableSpan() {
                    @Override
                    public void onClick(View view) {
                        choose(an);
                    }

                    @Override
                    public void updateDrawState(TextPaint paint) {
                        // الحفاظ على ألوان التجويد
                        paint.setUnderlineText(false);
                    }
                }, from, out.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                // تظليل الآية المشغلة أو المحفوظة
                if (id == playing || marks.contains(id)) {
                    int color = id == playing
                            ? Color.argb(110, 90, 160, 110)
                            : Color.argb(70, 191, 155, 84);

                    out.setSpan(
                            new BackgroundColorSpan(color),
                            from,
                            out.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    );
                }

                if (id == target) {
                    goal = body;
                    goalAt = from;
                }
            }

            body.setTypeface(font);
            body.setText(out);
            body.setJustificationMode(
                    Layout.JUSTIFICATION_MODE_INTER_WORD);
            body.setMovementMethod(LinkMovementMethod.getInstance());

            sheet.addView(body);
        }

        if (current < firstShown || current > lastShown) {
            current = firstShown;
        }

        sheet.setBackground(frame(paper, 2, 8));

        ScrollView scroll = new ScrollView(this);
        scroll.setPadding(dp(6), dp(4), dp(6), dp(4));
        scroll.addView(sheet);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        root.addView(bar(
                button("السورة السابقة", () -> {
                    if (current > 1) openSura(current - 1);
                }),
                button("أ −", () -> resize(-2)),
                button("الخلفية", this::nextTheme),
                button("أ +", () -> resize(2)),
                button("السورة التالية", () -> {
                    if (current < 114) openSura(current + 1);
                })
        ));

        root.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1));

        root.addView(bar(
                button("السابقة", () -> turn(page - 1, 0)),
                button(playing > 0 ? "■ إيقاف" : "▶ المنشاوي", () -> {
                    if (playing > 0) {
                        stop();
                        turn(page, 0);
                    } else {
                        play(start);
                    }
                }),
                button(number(page), () -> { }),
                button("التالية", () -> turn(page + 1, 0))
        ));

        root.addView(text(
                "التلاوة: المنشاوي • everyayah.com", 11, gold));

        show(root);

        final TextView view = goal;
        final int at = goalAt;

        if (view != null) scroll.post(() -> {
            Layout layout = view.getLayout();
            if (layout == null) return;

            scroll.scrollTo(0, view.getTop()
                    + layout.getLineTop(layout.getLineForOffset(at))
                    - dp(40));
        });
    }

    void nextTheme() {
        int t = MainActivity.prefs(this).getInt("theme", 0);

        MainActivity.prefs(this).edit()
                .putInt("theme", t == 2 ? 0 : 2).apply();

        theme();
        turn(page, lastTarget);
    }

    View header(int s) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(frame(back, 2, 14));

        TextView name = text(
                "سورة " + info(s).optString("name"), 30, ink);
        name.setTypeface(font);

        box.addView(name);
        box.addView(text(kind(s) + " • " + count(s), 15, gold));

        return box;
    }

    void choose(int id) {
        int s = suraOf(id), v = id - firstId(s) + 1;
        String[] items = {
                "تفسير ابن كثير",
                "معاني كلمات الآية",
                "أسباب النزول",
                "مصحف الحفظ والتكرار",
                "إضافة / حذف من مفضلتي",
                "مشاركة الآية كبطاقة",
                "▶ استمع من هنا",
                marks().contains(id) ? "حذف الفاصل" : "حفظ فاصل"
        };
        new AlertDialog.Builder(this).setTitle(name(id)).setItems(items, (d, w) -> {
            if (w == 0) showTafsirDialog(s, v);
            else if (w == 1) showWordMeanings(s, v);
            else if (w == 2) showAsbabDialog(s, v);
            else if (w == 3) showMemorizationSetup(s, v);
            else if (w == 4) { toggleFavorite(id); toast("تم تحديث المفضلة"); }
            else if (w == 5) shareVerseCard(s, v);
            else if (w == 6) play(id);
            else { toggleMark(id); toast("تم تحديث الفواصل"); turn(page, id); }
        }).show();
    }

    // ===== أسباب النزول =====

    void showAsbabDialog(int sura, int aya) {
        try {
            JSONArray all = new JSONArray(read("asbab.json"));
            StringBuilder result = new StringBuilder();
            int reports = 0;

            for (int i = 0; i < all.length(); i++) {
                JSONObject item = all.optJSONObject(i);
                if (item == null || item.optInt("surah") != sura) continue;
                JSONArray ayahs = item.optJSONArray("ayahs");
                JSONArray occasions = item.optJSONArray("occasions");
                if (ayahs == null || occasions == null) continue;

                boolean matches = false;
                for (int a = 0; a < ayahs.length(); a++) {
                    if (ayahs.optInt(a) == aya) {
                        matches = true;
                        break;
                    }
                }
                if (!matches) continue;

                for (int n = 0; n < occasions.length(); n++) {
                    String occasion = occasions.optString(n, "").trim();
                    if (occasion.isEmpty()) continue;
                    reports++;
                    if (result.length() > 0) result.append("\n\n");
                    result.append("الرواية ").append(number(reports)).append("\n")
                            .append(occasion);
                }
            }

            String message;
            if (reports == 0) {
                message = "لم يُدرج في المصدر المتاح سبب نزول لهذه الآية. "
                        + "وهذا لا يعني بالضرورة عدم وجود سبب؛ وإنما يعني أن قاعدة البيانات "
                        + "المستخدمة هنا لا تحتوي على رواية مرتبطة بهذه الآية.";
            } else {
                message = result.toString();
            }

            TextView body = text(message, 17, ink);
            body.setGravity(Gravity.RIGHT | Gravity.TOP);
            body.setTextIsSelectable(true);
            body.setPadding(dp(14), dp(12), dp(14), dp(12));

            LinearLayout content = new LinearLayout(this);
            content.setOrientation(LinearLayout.VERTICAL);
            content.addView(text("سورة " + info(sura).optString("name")
                    + " • الآية " + number(aya), 16, gold));
            ScrollView scroll = new ScrollView(this);
            scroll.addView(body);
            content.addView(scroll, new LinearLayout.LayoutParams(-1, dp(360)));
            content.addView(text(
                    "المصدر: بيانات مبنية على كتاب «صحيح أسباب النزول: دراسة حديثية» "
                            + "لإبراهيم محمد العلي. وقد تُذكر أكثر من رواية للآية.",
                    12, ink));

            new AlertDialog.Builder(this)
                    .setTitle("أسباب النزول")
                    .setView(content)
                    .setPositiveButton("إغلاق", null)
                    .show();
        } catch (Exception e) {
            toast("تعذر تحميل بيانات أسباب النزول");
        }
    }

    // ===== مصحف الحفظ والتكرار =====

    void showMemorizationSetup(int presetSurah, int presetAyah) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(16), dp(8), dp(16), dp(4));

        TextView surahLabel = text("اختر السورة", 15, ink);
        form.addView(surahLabel);
        Spinner surahPicker = new Spinner(this);
        List<String> surahNames = new ArrayList<>();
        for (int s = 1; s <= 114; s++) {
            surahNames.add("سورة " + info(s).optString("name"));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, surahNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        surahPicker.setAdapter(adapter);
        surahPicker.setSelection(Math.max(0, Math.min(113, presetSurah - 1)));
        form.addView(surahPicker);

        EditText fromField = memorizationNumberField(
                presetAyah > 0 ? String.valueOf(presetAyah) : "1", "من آية");
        EditText toField = memorizationNumberField(
                presetAyah > 0 ? String.valueOf(presetAyah) : "1", "إلى آية");
        EditText repeatsField = memorizationNumberField("5", "عدد مرات التكرار");

        form.addView(text("من آية", 14, ink));
        form.addView(fromField);
        form.addView(text("إلى آية", 14, ink));
        form.addView(toField);
        form.addView(text("عدد مرات تكرار المقطع (من ١ إلى ٥٠)", 14, ink));
        form.addView(repeatsField);
        form.addView(text("يمكنك اختيار آية واحدة أو مجموعة آيات متتالية. "
                + "سيُعاد تشغيل المقطع كاملًا بالترتيب.", 12, gold));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("مصحف الحفظ والتكرار")
                .setView(form)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("ابدأ التكرار", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    int sura = surahPicker.getSelectedItemPosition() + 1;
                    int from, to, repeats;
                    try {
                        from = Integer.parseInt(fromField.getText().toString().trim());
                        to = Integer.parseInt(toField.getText().toString().trim());
                        repeats = Integer.parseInt(repeatsField.getText().toString().trim());
                    } catch (Exception e) {
                        toast("أدخل أرقام الآيات وعدد التكرار");
                        return;
                    }

                    int total = info(sura).optInt("total_verses");
                    if (from < 1 || to < from || to > total
                            || repeats < 1 || repeats > 50) {
                        toast("راجع نطاق الآيات وعدد مرات التكرار");
                        return;
                    }

                    memorizeStartId = firstId(sura) + from - 1;
                    memorizeEndId = firstId(sura) + to - 1;
                    memorizeCyclesTotal = repeats;
                    memorizeCyclesRemaining = repeats;
                    memorizeMode = true;
                    dialog.dismiss();
                    toast("بدأ تكرار المقطع " + number(repeats) + " مرات");
                    play(memorizeStartId);
                }));
        dialog.show();
    }

    EditText memorizationNumberField(String value, String hint) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setText(value);
        field.setHint(hint);
        field.setTextSize(17);
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        field.setGravity(Gravity.CENTER);
        field.setPadding(dp(10), dp(4), dp(10), dp(4));
        return field;
    }

    void showTafsirDialog(int sura,int aya) {
        try {
            JSONArray all=new JSONArray(read("tafsir/"+sura+".json")); String result="لم يتوفر التفسير.";
            for(int i=0;i<all.length();i++){JSONObject t=all.optJSONObject(i);if(t!=null&&t.optInt("ayah")==aya){result=t.optString("text",result);break;}}
            result=result.replaceAll("(?s)\\s*\\[\\[.*?\\]\\]","");
            ScrollView sc=new ScrollView(this);TextView body=text(result,18,ink);body.setGravity(Gravity.START);sc.addView(body);
            new AlertDialog.Builder(this).setTitle("تفسير ابن كثير").setView(sc).setPositiveButton("إغلاق",null).show();
        } catch(Exception e){toast("تعذر تحميل التفسير");}
    }

    void showWordMeanings(int sura,int aya) {
        try {
            String verse=quran.getJSONArray(String.valueOf(sura)).getJSONObject(aya-1).getString("text");
            String[] words=verse.split("\\s+");
            new AlertDialog.Builder(this).setTitle("معاني كلمات الآية")
                    .setItems(words,(d,w)->toast("الكلمة: "+words[w]+" — راجع تفسير الآية لفهم معناها في السياق."))
                    .setPositiveButton("إغلاق",null).show();
        } catch(Exception e){toast("تعذر عرض الكلمات");}
    }

    void shareVerseCard(int sura,int aya) {
        try {
            String verse=quran.getJSONArray(String.valueOf(sura)).getJSONObject(aya-1).getString("text");
            int width=1080,height=1350; Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(bitmap);canvas.drawColor(Color.rgb(247,245,239));
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(Color.rgb(184,155,94));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);
            canvas.drawRoundRect(35,35,width-35,height-35,28,28,p);
            p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setColor(Color.rgb(27,46,37));p.setTextSize(48);p.setTypeface(Typeface.create("serif",Typeface.NORMAL));
            String[] ws=verse.split("\\s+");List<String> lines=new ArrayList<>();String line="";
            for(String word:ws){String test=line.isEmpty()?word:line+" "+word;if(p.measureText(test)>900&&!line.isEmpty()){lines.add(line);line=word;}else line=test;}
            if(!line.isEmpty())lines.add(line);int y=675-lines.size()*58/2;
            for(String l:lines){canvas.drawText(l,540,y,p);y+=58;}
            p.setTextSize(32);p.setColor(Color.rgb(184,155,94));canvas.drawText("سورة "+info(sura).optString("name")+" • آية "+number(aya),540,1080,p);
            p.setTextSize(28);p.setColor(Color.rgb(27,46,37));canvas.drawText("قَبَس مِن نُور",540,1200,p);canvas.drawText("إعداد وتقديم أستاذ محمد رافع",540,1250,p);
            File file=new File(getCacheDir(),"qabas-verse-"+sura+"-"+aya+".png");
            try(FileOutputStream out=new FileOutputStream(file)){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}
            String savedUri=android.provider.MediaStore.Images.Media.insertImage(getContentResolver(),bitmap,"قَبَس مِن نُور - آية","بطاقة آية قرآنية");
            Uri uri=savedUri==null?null:Uri.parse(savedUri);
            bitmap.recycle();
            if(uri==null) throw new IOException("تعذر حفظ البطاقة");
            Intent share=new Intent(Intent.ACTION_SEND);share.setType("image/png");share.putExtra(Intent.EXTRA_STREAM,uri);share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share,"مشاركة الآية"));
        } catch(Exception e){toast("تعذرت مشاركة البطاقة");}
    }

    void resize(int step) {
        int size = MainActivity.prefs(this).getInt("size2", 28) + step;

        if (size < 18 || size > 46) return;

        MainActivity.prefs(this).edit()
                .putInt("size2", size).apply();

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
            if (t.getInt("ayah") == aya) {
                tafsir = t.getString("text");
            }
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
            row.addView(item,
                    new LinearLayout.LayoutParams(0, -2, 1));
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
        t.setPadding(dp(6), dp(8), dp(6), dp(8));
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
        return "meccan".equals(info(s).optString("type"))
                ? "مكية" : "مدنية";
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

            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }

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