package com.qabas.minnoor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;

public class HomeActivity extends Activity {

    static final int GREEN = Color.rgb(28, 66, 47);
    static final int GOLD = Color.rgb(150, 118, 58);
    static final int IVORY = Color.rgb(244, 238, 222);
    static final int CARD = Color.rgb(251, 247, 235);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout page = column();
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        page.setPadding(dp(16), dp(16), dp(16), dp(22));

        LinearLayout brand = column();
        brand.setGravity(Gravity.CENTER);
        brand.setBackground(shape(GREEN, GOLD, 24));
        brand.setPadding(dp(14), dp(14), dp(14), dp(14));
        TextView appName = text("قَبَسٌ مِنْ نُور", 30, CARD);
        appName.setTypeface(Typeface.DEFAULT_BOLD);
        brand.addView(appName);
        brand.addView(text("تطبيق القرآن والسنة والأذكار", 15, 0xFFE8D9B7));
        TextView credit = text("أعداد وتقديم\nأستاذ\nمحمد رافع عبدالله عبدالونيس", 16, CARD);
        credit.setTypeface(Typeface.DEFAULT_BOLD);
        credit.setPadding(0, dp(8), 0, 0);
        brand.addView(credit);
        add(page, brand);

        MainActivity.Hadith h = MainActivity.PROPHET_HADITHS[0];
        LinearLayout today = column();
        today.setBackground(shape(CARD, GOLD, 20));
        today.setPadding(dp(16), dp(10), dp(16), dp(10));
        today.addView(text("❖ قَبَسُ اليَوْم ❖", 21, GOLD));
        today.addView(text("«" + h.text + "»", 21, Color.rgb(35, 35, 30)));
        today.addView(text(h.narrator + "\n" + h.source, 14, GOLD));
        TextView share = text("مشاركة ⤴", 17, GREEN);
        share.setOnClickListener(v -> startActivity(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, h.text + "\n" + h.source),
                "مشاركة")));
        today.addView(share);
        add(page, today);
        add(page, benefitCard());

        sectionTitle(page, "اكتشف التطبيق");
        add(page, row(
                tile("🌿\nآية اليوم", () -> open(TodayVerseActivity.class)),
                tile("📖\nالقرآن الكريم", () -> open(QuranActivity.class))));
        add(page, tile("📚\nختمة القرآن الكريم", () -> startActivity(
                new Intent(this, QuranActivity.class).putExtra("open_khatma", true))));
        add(page, row(
                tile("📜\nالأحاديث النبوية", this::hadithMenu),
                tile("✨\nالأحاديث القدسية", () -> startActivity(
                        new Intent(this, HadithActivity.class).putExtra("qudsi", true)))));
        add(page, row(
                tile("📿\nحصن المسلم", () -> open(HisnActivity.class)),
                tile("🕌\nمواقيت الصلاة", () -> open(PrayerTimesActivity.class))));
        add(page, tile("🔔\nتنبيهات أذكار الصباح والمساء",
                () -> open(AdhkarReminderActivity.class)));

        Switch toggle = new Switch(this);
        toggle.setText("تذكير بالذكر كل 20 دقيقة");
        toggle.setTextSize(17);
        toggle.setTextColor(GREEN);
        toggle.setPadding(dp(16), dp(16), dp(16), dp(16));
        toggle.setBackground(shape(CARD, GOLD, 16));
        toggle.setChecked(MainActivity.prefs(this).getBoolean("on", false));
        toggle.setOnCheckedChangeListener((button, on) -> {
            MainActivity.prefs(this).edit().putBoolean("on", on).apply();
            if (on) MainActivity.Reminder.schedule(this);
            else MainActivity.Reminder.cancel(this);
        });
        add(page, toggle);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        scroll.addView(page);

        LinearLayout nav = row(
                tab("🏠\nالرئيسية", () -> scroll.smoothScrollTo(0, 0)),
                tab("📖\nالمصحف", () -> open(QuranActivity.class)),
                tab("🌙\nالأذكار", () -> open(HisnActivity.class)));
        nav.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        nav.setBackgroundColor(CARD);
        nav.setPadding(dp(8), dp(5), dp(8), dp(5));
        nav.setElevation(dp(8));

        LinearLayout root = column();
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(IVORY);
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


    LinearLayout benefitCard() {
        String[] titles = {
                "النية أساس العمل",
                "حافظ على أركان الإسلام",
                "لا تؤذِ أحدًا",
                "اشتغل بما ينفعك",
                "النصيحة من الدين"
        };
        String[] lessons = {
                "اجعل نيتك صالحة في أعمالك اليومية؛ فالعمل يرتبط بالنية.",
                "اعتنِ بأركان الإسلام واجعلها أساسًا ثابتًا في حياتك.",
                "احرص ألا يصدر منك ضرر للناس بقول أو فعل.",
                "اترك ما لا يعنيك، ووجّه وقتك لما ينفعك في دينك ودنياك.",
                "أخلص النصيحة لله، ولكتابه، ولرسوله، ولأئمة المسلمين وعامتهم."
        };
        String[] sources = {
                "حديث «إنما الأعمال بالنيات» — متفق عليه",
                "حديث «بُني الإسلام على خمس» — متفق عليه",
                "حديث «لا ضرر ولا ضرار» — رواه ابن ماجه وحسنه الألباني",
                "حديث «من حسن إسلام المرء تركه ما لا يعنيه» — رواه الترمذي",
                "حديث «الدين النصيحة» — رواه مسلم"
        };
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        int index = (calendar.get(java.util.Calendar.DAY_OF_YEAR)
                + calendar.get(java.util.Calendar.YEAR)) % titles.length;

        LinearLayout card = column();
        card.setBackground(shape(CARD, GOLD, 20));
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.addView(text("🌱 فائدة اليوم", 21, GOLD));
        card.addView(text(titles[index], 20, GREEN));
        card.addView(text(lessons[index], 17, Color.rgb(35, 35, 30)));
        card.addView(text(sources[index], 13, GOLD));
        return card;
    }

    void sectionTitle(LinearLayout page, String value) {
        TextView heading = text(value, 20, GREEN);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        heading.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        heading.setPadding(dp(4), dp(12), dp(4), dp(4));
        page.addView(heading);
    }

    void hadithMenu() {
        String[] items = {"أحاديث مشروحة (تحتاج إنترنت)", "صحيح البخاري ومسلم بالسند"};
        new AlertDialog.Builder(this)
                .setTitle("الأحاديث النبوية")
                .setItems(items, (dialog, which) -> open(
                        which == 0 ? HadithActivity.class : SahihActivity.class))
                .show();
    }

    void open(Class<?> screen) {
        startActivity(new Intent(this, screen));
    }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row(View... items) {
        LinearLayout l = new LinearLayout(this);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        for (View item : items) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            p.setMargins(dp(4), 0, dp(4), 0);
            l.addView(item, p);
        }
        return l;
    }

    void add(LinearLayout parent, View child) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(7), 0, dp(7));
        parent.addView(child, p);
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.2f);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    TextView tab(String label, Runnable action) {
        TextView t = text(label, 13, GREEN);
        t.setMinHeight(dp(58));
        t.setGravity(Gravity.CENTER);
        t.setBackground(rippleShape(CARD, CARD, 14));
        t.setOnClickListener(v -> action.run());
        return t;
    }

    TextView tile(String label, Runnable action) {
        TextView t = text(label, 17, GREEN);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setMinHeight(dp(94));
        t.setPadding(dp(8), dp(14), dp(8), dp(14));
        t.setBackground(rippleShape(CARD, GOLD, 18));
        t.setElevation(dp(1));
        t.setOnClickListener(v -> action.run());
        return t;
    }

    RippleDrawable rippleShape(int fill, int line, int radius) {
        return new RippleDrawable(
                ColorStateList.valueOf(0x338C7A45),
                shape(fill, line, radius), null);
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
