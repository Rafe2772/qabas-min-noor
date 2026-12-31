
package com.qabas.minnoor;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;

import java.util.Calendar;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {

    static final int NAVY = Color.rgb(27, 42, 74);
    static final int GOLD = Color.rgb(191, 155, 84);
    static final int BEIGE = Color.rgb(245, 237, 220);

    static final String[] ADHKAR = {
        "سُبْحَانَ اللهِ وَبِحَمْدِهِ",
        "سُبْحَانَ اللهِ العَظِيمِ",
        "الحَمْدُ للهِ",
        "لَا إِلَهَ إِلَّا اللهُ",
        "اللهُ أَكْبَرُ",
        "أَسْتَغْفِرُ اللهَ وَأَتُوبُ إِلَيْهِ",
        "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللهِ",
        "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ"
    };

    LinearLayout box;

    static class Hadith {
        String title;
        String text;
        String narrator;
        String sanad;
        String source;
        String number;
        String grade;

        Hadith(String text, String narrator, String sanad,
               String source, String grade) {

            this.title = "";
            this.text = text;
            this.narrator = narrator;
            this.sanad = sanad;
            this.source = source;
            this.number = "";
            this.grade = grade;
        }

        Hadith(String title, String text, String narrator,
               String source, String number, String grade) {

            this.title = title;
            this.text = text;
            this.narrator = narrator;
            this.sanad = "";
            this.source = source;
            this.number = number;
            this.grade = grade;
        }
    }

    static final Hadith[] PROPHET_HADITHS = {
        new Hadith(
            "إنما الأعمال بالنيات، وإنما لكل امرئ ما نوى، فمن كانت هجرته إلى دنيا يصيبها، أو إلى امرأة ينكحها، فهجرته إلى ما هاجر إليه.",
            "عمر بن الخطاب رضي الله عنه",
            "يراجع السند من المصدر الأصلي",
            "صحيح البخاري، الحديث رقم 1",
            "صحيح"
        ),
        new Hadith(
            "لا يؤمن أحدكم حتى يحب لأخيه، أو قال: لجاره، ما يحب لنفسه.",
            "أنس بن مالك رضي الله عنه",
            "يراجع السند من المصدر الأصلي",
            "صحيح مسلم، الحديث رقم 45",
            "صحيح"
        )
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(dp(18), dp(18), dp(18), dp(18));

        if (getIntent().getBooleanExtra("adhkar", false)) {
            showAdhkar();

        } else if (getIntent().getBooleanExtra("hadith", false)) {
            showHadiths(false);

        } else if (getIntent().getBooleanExtra("qudsi", false)) {
            showHadiths(true);

        } else {
            showHome();
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackground(pattern());
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);

        darkBarIcons();
    }

    void showHome() {
        title("قَبَس مِن نُور", 34);
        title("إعداد: محمد رافع", 15);

        card("المصحف الشريف", 22, v ->
                toast("قريبًا إن شاء الله"));

        card("الأحاديث النبوية", 22, v ->
                startActivity(new Intent(this, HadithActivity.class)));

        card("الأحاديث القدسية", 22, v ->
                startActivity(new Intent(this, MainActivity.class)
                        .putExtra("qudsi", true)));

        card("الأذكار", 22, v ->
                startActivity(new Intent(this, MainActivity.class)
                        .putExtra("adhkar", true)));

        card("تشغيل التذكير كل 20 دقيقة", 17, v -> {
            prefs(this).edit().putBoolean("on", true).apply();
            Reminder.schedule(this);
            toast("تم التشغيل");
        });

        card("إيقاف التذكير", 17, v -> {
            prefs(this).edit().putBoolean("on", false).apply();
            Reminder.cancel(this);
            toast("تم الإيقاف");
        });

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    // قراءة الأحاديث القدسية من ملف qudsi.json
    Hadith[] loadQudsiHadiths() {

        java.util.ArrayList<Hadith> result =
                new java.util.ArrayList<>();

        try {
            InputStream input = getAssets().open("qudsi.json");

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(input, "UTF-8"));

            StringBuilder jsonText = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                jsonText.append(line);
            }

            reader.close();
            input.close();

            JSONArray array = new JSONArray(jsonText.toString());

            for (int i = 0; i < array.length(); i++) {

                JSONObject object = array.getJSONObject(i);

                String title = object.optString("title", "");
                String text = object.optString("text", "");
                String narrator = object.optString("narrator", "");
                String source = object.optString("source", "");
                String number = object.optString("number", "");
                String grade = object.optString("grade", "");

                result.add(new Hadith(
                        title,
                        text,
                        narrator,
                        source,
                        number,
                        grade
                ));
            }

        } catch (Exception e) {
            toast("تعذر تحميل ملف الأحاديث القدسية");
        }

        return result.toArray(new Hadith[0]);
    }

    void showHadiths(boolean qudsi) {

        title(qudsi ? "الأحاديث القدسية" : "الأحاديث النبوية", 29);
        title("من هدي النبوة ونور الوحي", 16);

        Hadith[] list = qudsi
                ? loadQudsiHadiths()
                : PROPHET_HADITHS;

        if (list.length == 0) {

            card("لا توجد أحاديث متاحة حاليًا.\nراجع ملف البيانات.",
                    19, v -> { });

        } else {

            if (qudsi) {
                title("عدد الأحاديث: " + list.length, 17);
            }

            for (int i = 0; i < list.length; i++) {

                final Hadith h = list[i];

                String heading = h.title.isEmpty()
                        ? "الحديث رقم " + (i + 1)
                        : h.title;

                card(heading + "\n\n" + h.text,
                        19, v -> showHadithDetails(h));
            }
        }

        card("العودة إلى الصفحة الرئيسية", 18, v -> {
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        });
    }

    void showHadithDetails(Hadith h) {

        String details = "";

        if (!h.title.isEmpty()) {
            details += h.title + "\n\n";
        }

        details += "نص الحديث:\n\n" + h.text;

        if (!h.narrator.isEmpty()) {
            details += "\n\nالراوي:\n" + h.narrator;
        }

        if (!h.sanad.isEmpty()) {
            details += "\n\nالسند:\n" + h.sanad;
        }

        if (!h.source.isEmpty()) {
            details += "\n\nالمصدر:\n" + h.source;
        }

        if (!h.number.isEmpty()) {
            details += "\n\nرقم الحديث:\n" + h.number;
        }

        if (!h.grade.isEmpty()) {
            details += "\n\nدرجة الحديث:\n" + h.grade;
        }

        // إصلاح خطأ Java المتعلق باستخدام المتغير داخل Lambda
        final String finalDetails = details;

        new AlertDialog.Builder(this)
                .setTitle("تفاصيل الحديث الشريف")
                .setMessage(finalDetails)
                .setPositiveButton("إغلاق", null)
                .setNeutralButton("نسخ الحديث", (dialog, which) -> {

                    android.content.ClipboardManager clipboard =
                            (android.content.ClipboardManager)
                                    getSystemService(CLIPBOARD_SERVICE);

                    android.content.ClipData clip =
                            android.content.ClipData.newPlainText(
                                    "الحديث الشريف", finalDetails);

                    clipboard.setPrimaryClip(clip);
                    toast("تم نسخ الحديث");
                })
                .show();
    }

    void showAdhkar() {
        title("الأذكار", 30);
        title("اضغط على الذكر للعد", 15);

        for (String dhikr : ADHKAR) {

            final int[] count = {0};

            card(dhikr, 21, v ->
                    ((TextView) v).setText(
                            dhikr + "\n" + (++count[0])));
        }

        card("العودة إلى الصفحة الرئيسية", 18, v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }

    int dp(int n) {
        return (int) (n * getResources()
                .getDisplayMetrics().density);
    }

    void title(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(NAVY);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, dp(6));
        box.addView(t);
    }

    void card(String s, int size, View.OnClickListener click) {

        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.rgb(240, 214, 150));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14), dp(18), dp(14), dp(18));

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(NAVY);
        shape.setCornerRadius(dp(18));
        shape.setStroke(dp(2), GOLD);

        t.setBackground(shape);
        t.setOnClickListener(click);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);

        p.setMargins(0, dp(7), 0, dp(7));
        box.addView(t, p);
    }

    Drawable pattern() {

        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1));
        paint.setColor(Color.argb(55, 191, 155, 84));

        return new Drawable() {

            @Override
            public void draw(Canvas canvas) {

                canvas.drawColor(BEIGE);

                int cell = dp(80);
                float r = dp(22);

                for (int x = 0;
                     x < getBounds().width() + cell; x += cell) {

                    for (int y = 0;
                         y < getBounds().height() + cell; y += cell) {

                        canvas.save();
                        canvas.translate(x, y);
                        canvas.drawRect(-r, -r, r, r, paint);
                        canvas.rotate(45);
                        canvas.drawRect(-r, -r, r, r, paint);
                        canvas.restore();
                    }
                }
            }

            @Override
            public void setAlpha(int a) { }

            @Override
            public void setColorFilter(ColorFilter f) { }

            @Override
            public int getOpacity() {
                return PixelFormat.OPAQUE;
            }
        };
    }

    void darkBarIcons() {

        getWindow().getDecorView().setBackgroundColor(BEIGE);

        if (Build.VERSION.SDK_INT >= 30) {

            int light =
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;

            getWindow().getInsetsController()
                    .setSystemBarsAppearance(light, light);

        } else {

            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("qabas", Context.MODE_PRIVATE);
    }

    public static class Reminder extends BroadcastReceiver {

        static PendingIntent pending(Context c) {

            Intent i = new Intent(c, Reminder.class)
                    .setAction("REMIND");

            return PendingIntent.getBroadcast(
                    c, 0, i, PendingIntent.FLAG_IMMUTABLE);
        }

        static void schedule(Context c) {

            AlarmManager am =
                    c.getSystemService(AlarmManager.class);

            am.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime()
                            + 20 * 60 * 1000,
                    pending(c));
        }

        static void cancel(Context c) {

            c.getSystemService(AlarmManager.class)
                    .cancel(pending(c));
        }

        @Override
        public void onReceive(Context c, Intent intent) {

            if (!prefs(c).getBoolean("on", false)) return;

            schedule(c);

            if (!"REMIND".equals(intent.getAction())) return;

            int hour = Calendar.getInstance()
                    .get(Calendar.HOUR_OF_DAY);

            if (hour >= 23 || hour < 6) return;

            int n = prefs(c).getInt("next", 0);

            prefs(c).edit()
                    .putInt("next", (n + 1) % ADHKAR.length)
                    .apply();

            NotificationManager nm =
                    c.getSystemService(NotificationManager.class);

            nm.createNotificationChannel(
                    new NotificationChannel(
                            "dhikr",
                            "التذكير بالذكر",
                            NotificationManager.IMPORTANCE_DEFAULT));

            PendingIntent open = PendingIntent.getActivity(
                    c, 1,
                    new Intent(c, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE);

            nm.notify(1,
                    new Notification.Builder(c, "dhikr")
                            .setSmallIcon(
                                    android.R.drawable.ic_popup_reminder)
                            .setContentTitle("قَبَس مِن نُور")
                            .setContentText(ADHKAR[n])
                            .setContentIntent(open)
                            .setAutoCancel(true)
                            .build());
        }
    }
}
