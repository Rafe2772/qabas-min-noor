
package com.qabas.minnoor;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.text.TextUtils;
import android.content.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;

public class HadithActivity extends Activity {

    static final int NAVY = Color.rgb(27, 42, 74);
    static final int GOLD = Color.rgb(191, 155, 84);
    static final int BEIGE = Color.rgb(245, 237, 220);
    static final int DARK = Color.rgb(48, 43, 36);
    static final int PALE = Color.rgb(255, 250, 239);

    static final String API = "https://hadeethenc.com/api/v1/";

    static final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    LinearLayout box;
    ScrollView scroll;

    boolean qudsiMode = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        qudsiMode = getIntent().getBooleanExtra("qudsi", false);

        if (qudsiMode) {
            showQudsiHome();
        } else {
            showHome();
        }
    }

    int dp(int n) {
        return (int)(n * getResources()
                .getDisplayMetrics().density);
    }

    GradientDrawable shape(int color, int stroke,
                           int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(2), stroke);
        return d;
    }

    void setup(String heading) {
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(15), dp(15), dp(15), dp(20));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackgroundColor(BEIGE);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BEIGE);
        scroll.addView(box);

        setContentView(scroll);

        header(heading);
    }

    void header(String heading) {

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setGravity(Gravity.CENTER);
        head.setPadding(dp(12), dp(15), dp(12), dp(15));
        head.setBackground(shape(NAVY, GOLD, 20));

        TextView ornament = new TextView(this);
        ornament.setText("✦  ❖  ☾  ❖  ✦");
        ornament.setTextColor(GOLD);
        ornament.setTextSize(19);
        ornament.setGravity(Gravity.CENTER);
        head.addView(ornament);

        TextView lantern = new TextView(this);
        lantern.setText("🏮");
        lantern.setTextSize(34);
        lantern.setGravity(Gravity.CENTER);
        head.addView(lantern);

        TextView appName = new TextView(this);
        appName.setText("قَـبَـس مِن نُـور");
        appName.setTextColor(Color.rgb(245, 220, 166));
        appName.setTextSize(27);
        appName.setTypeface(Typeface.SERIF, Typeface.BOLD);
        appName.setGravity(Gravity.CENTER);
        head.addView(appName);

        TextView pageTitle = new TextView(this);
        pageTitle.setText(heading);
        pageTitle.setTextColor(Color.WHITE);
        pageTitle.setTextSize(19);
        pageTitle.setGravity(Gravity.CENTER);
        pageTitle.setPadding(0, dp(8), 0, dp(3));
        head.addView(pageTitle);

        TextView bottom = new TextView(this);
        bottom.setText("۞  ❖  ۞");
        bottom.setTextColor(GOLD);
        bottom.setTextSize(20);
        bottom.setGravity(Gravity.CENTER);
        head.addView(bottom);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, 0, 0, dp(18));
        box.addView(head, p);
    }

    void title(String text, int size) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(NAVY);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(5), dp(10), dp(5), dp(10));
        box.addView(t);
    }

    void card(String text, View.OnClickListener action) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(18);
        t.setTextColor(Color.rgb(240, 214, 150));
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(14), dp(17), dp(14), dp(17));
        t.setBackground(shape(NAVY, GOLD, 18));
        t.setOnClickListener(action);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(6), 0, dp(6));
        box.addView(t, p);
    }

    void message(String text) {
        Toast.makeText(this, text,
                Toast.LENGTH_LONG).show();
    }

    void loading(String text) {
        title(text, 17);
    }

    String request(String address) throws Exception {
        HttpURLConnection connection = null;

        try {
            URL url = new URL(address);
            connection = (HttpURLConnection)
                    url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(20000);
            connection.setRequestProperty(
                    "Accept", "application/json");
            connection.setRequestProperty(
                    "User-Agent", "QabasMinNoor/1.0");

            int code = connection.getResponseCode();

            if (code < 200 || code >= 300) {
                throw new Exception("خطأ الاتصال: " + code);
            }

            BufferedReader reader =
                    new BufferedReader(
                            new InputStreamReader(
                                    connection.getInputStream(),
                                    "UTF-8"));

            StringBuilder result = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line);
            }

            reader.close();
            return result.toString();

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // =====================================
    // الأحاديث النبوية
    // =====================================

    void showHome() {
        qudsiMode = false;
        setup("الأحاديث النبوية");

        title("اختر بابًا من أبواب الحديث الشريف", 17);

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(17);
        search.setHint("ابحث عن حديث...");
        search.setTextColor(NAVY);
        search.setHintTextColor(Color.GRAY);
        search.setBackground(shape(PALE, GOLD, 12));
        box.addView(search);

        card("بحث عن الحديث", v -> {
            String phrase = search.getText().toString().trim();

            if (phrase.length() < 3) {
                message("اكتب ثلاث حروف على الأقل");
                return;
            }

            searchHadith(phrase);
        });

        loading("جاري تحميل أبواب الأحاديث...");

        executor.execute(() -> {
            try {
                String result = request(
                        API + "categories/roots/?language=ar");

                JSONArray categories = new JSONArray(result);

                runOnUiThread(() -> {
                    if (isFinishing()) return;

                    for (int i = 0; i < categories.length(); i++) {
                        JSONObject item =
                                categories.optJSONObject(i);

                        if (item == null) continue;

                        String id = item.optString("id");
                        String name = item.optString("title");
                        String count =
                                item.optString("hadeeths_count");

                        card(name + "\nعدد الأحاديث: " + count,
                                v -> loadCategory(id, name, 1));
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (!isFinishing()) {
                        message("تعذر تحميل الأبواب. تأكد من الإنترنت.");
                    }
                });
            }
        });
    }

    void loadCategory(String id, String name, int page) {
        qudsiMode = false;
        setup(name);
        loading("جاري تحميل الأحاديث...");

        executor.execute(() -> {
            try {
                String address = API
                        + "hadeeths/list/?language=ar"
                        + "&category_id=" + id
                        + "&page=" + page
                        + "&per_page=20";

                JSONObject response =
                        new JSONObject(request(address));

                JSONArray data = response.optJSONArray("data");
                JSONObject meta = response.optJSONObject("meta");

                int lastPage = meta == null ? 1 :
                        meta.optInt("last_page", 1);

                runOnUiThread(() -> {
                    if (isFinishing()) return;

                    box.removeAllViews();
                    header(name);
                    title("صفحة " + page + " من " + lastPage, 15);

                    if (data == null || data.length() == 0) {
                        title("لا توجد أحاديث في هذا الباب.", 17);
                        return;
                    }

                    for (int i = 0; i < data.length(); i++) {
                        JSONObject item =
                                data.optJSONObject(i);

                        if (item == null) continue;

                        String hadithId = item.optString("id");
                        String hadithTitle =
                                item.optString("title");

                        card(hadithTitle, v ->
                                loadDetails(hadithId, name));
                    }

                    if (page > 1) {
                        card("الصفحة السابقة", v ->
                                loadCategory(id, name, page - 1));
                    }

                    if (page < lastPage) {
                        card("المزيد من الأحاديث", v ->
                                loadCategory(id, name, page + 1));
                    }

                    card("العودة للأبواب", v -> showHome());
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (!isFinishing()) {
                        message("حدث خطأ أثناء تحميل الأحاديث.");
                    }
                });
            }
        });
    }

    void searchHadith(String phrase) {
        qudsiMode = false;
        setup("نتائج البحث");
        loading("جاري البحث...");

        executor.execute(() -> {
            try {
                String encoded = URLEncoder.encode(
                        phrase, "UTF-8");

                String address = API
                        + "hadeeths/search/?phrase="
                        + encoded + "&language=ar";

                JSONArray results =
                        new JSONArray(request(address));

                runOnUiThread(() -> {
                    if (isFinishing()) return;

                    box.removeAllViews();
                    header("نتائج البحث");

                    if (results.length() == 0) {
                        title("لم يتم العثور على نتائج.", 18);
                    }

                    for (int i = 0; i < results.length(); i++) {
                        JSONObject item =
                                results.optJSONObject(i);

                        if (item == null) continue;

                        String id = item.optString("id");
                        String text = item.optString("title");

                        card(text, v ->
                                loadDetails(id, "نتيجة البحث"));
                    }

                    card("العودة للأبواب", v -> showHome());
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (!isFinishing()) {
                        message("تعذر تنفيذ البحث.");
                    }
                });
            }
        });
    }

    // =====================================
    // الأحاديث القدسية من ملف JSON
    // =====================================

    void showQudsiHome() {
        qudsiMode = true;
        setup("الأحاديث القدسية");
        loading("جاري تحميل الأحاديث القدسية...");

        executor.execute(() -> {
            try {
                JSONArray hadiths = readQudsiFile();

                runOnUiThread(() -> {
                    if (isFinishing()) return;

                    box.removeAllViews();
                    header("الأحاديث القدسية");

                    title("أحاديث قدسية من مصادرها", 19);
                    title("عدد الأحاديث: " + hadiths.length(), 16);

                    if (hadiths.length() == 0) {
                        title("لا توجد أحاديث في الملف.", 18);
                        return;
                    }

                    for (int i = 0; i < hadiths.length(); i++) {
                        JSONObject item =
                                hadiths.optJSONObject(i);

                        if (item == null) continue;

                        final JSONObject selected = item;

                        String hadithTitle =
                                item.optString("title", "حديث قدسي");

                        card(hadithTitle, v ->
                                showQudsiDetails(selected));
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (!isFinishing()) {
                        message("تعذر تحميل ملف الأحاديث القدسية.");
                    }
                });
            }
        });
    }

    JSONArray readQudsiFile() throws Exception {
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

        return new JSONArray(jsonText.toString());
    }

    void showQudsiDetails(JSONObject h) {
        qudsiMode = true;
        setup("تفاصيل الحديث القدسي");

        String hadithTitle = getValue(h, "title");
        String hadithText = getValue(h, "text");
        String narrator = getValue(h, "narrator");
        String source = getValue(h, "source");
        String number = getValue(h, "number");
        String grade = getValue(h, "grade");
        String explanation = getValue(h, "explanation");

        if (!TextUtils.isEmpty(hadithTitle)) {
            title(hadithTitle, 22);
        }

        addSection("أولًا: نص الحديث الشريف",
                hadithText, 21);

        StringBuilder sources = new StringBuilder();

        sources.append("الراوي:\n");
        sources.append(valueOrDefault(narrator));

        sources.append("\n\nالمصدر والتخريج:\n");
        sources.append(valueOrDefault(source));

        sources.append("\n\nدرجة الحديث:\n");
        sources.append(valueOrDefault(grade));

        sources.append("\n\nرقم الحديث:\n");
        sources.append(valueOrDefault(number));

        addSection("ثانيًا: المصادر والتخريج",
                sources.toString(), 17);

        addSection("ثالثًا: شرح الحديث",
                explanation, 18);

        signature();

        card("نسخ تفاصيل الحديث", v ->
                copyQudsiDetails(h));

        card("مشاركة الحديث", v ->
                shareQudsiDetails(h));

        card("العودة للأحاديث القدسية",
                v -> showQudsiHome());
    }

    String valueOrDefault(String value) {
        if (TextUtils.isEmpty(value)) {
            return "غير متوفر في بيانات الحديث";
        }
        return value;
    }

    String buildQudsiDetails(JSONObject h) {
        return "قَبَس مِن نُور\n\n"
                + "نص الحديث الشريف:\n"
                + getValue(h, "text")
                + "\n\nالراوي:\n"
                + getValue(h, "narrator")
                + "\n\nالمصدر والتخريج:\n"
                + getValue(h, "source")
                + "\n\nدرجة الحديث:\n"
                + getValue(h, "grade")
                + "\n\nرقم الحديث:\n"
                + getValue(h, "number")
                + "\n\nشرح الحديث:\n"
                + getValue(h, "explanation")
                + "\n\nأعداد وتقديم\nأستاذ\nمحمد رافع عبدالله عبدالونيس";
    }

    void copyQudsiDetails(JSONObject h) {
        String details = buildQudsiDetails(h);

        android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);

        android.content.ClipData clip =
                android.content.ClipData.newPlainText(
                        "الحديث القدسي", details);

        clipboard.setPrimaryClip(clip);
        message("تم نسخ تفاصيل الحديث القدسي");
    }

    void shareQudsiDetails(JSONObject h) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT,
                buildQudsiDetails(h));

        startActivity(Intent.createChooser(
                intent, "مشاركة الحديث القدسي"));
    }

    // =====================================
    // تفاصيل الحديث النبوي
    // =====================================

    String getValue(JSONObject h, String... keys) {
        for (String key : keys) {
            String value = h.optString(key, "").trim();

            if (!TextUtils.isEmpty(value)
                    && !"null".equalsIgnoreCase(value)) {
                return value;
            }
        }
        return "";
    }

    void addSection(String heading, String content) {
        addSection(heading, content, 18);
    }

    void addSection(String heading, String content, int size) {
        if (TextUtils.isEmpty(content)) {
            content = "غير متوفر في بيانات المصدر";
        }

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(10), dp(14), dp(14));
        panel.setBackground(shape(PALE, GOLD, 15));

        TextView decoration = new TextView(this);
        decoration.setText("❖  ✦  ❖");
        decoration.setTextColor(GOLD);
        decoration.setTextSize(16);
        decoration.setGravity(Gravity.CENTER);
        panel.addView(decoration);

        TextView headingView = new TextView(this);
        headingView.setText(heading);
        headingView.setTextColor(NAVY);
        headingView.setTextSize(20);
        headingView.setTypeface(Typeface.SERIF, Typeface.BOLD);
        headingView.setGravity(Gravity.RIGHT);
        headingView.setPadding(0, dp(5), 0, dp(8));
        panel.addView(headingView);

        View line = new View(this);
        line.setBackgroundColor(GOLD);
        panel.addView(line, new LinearLayout.LayoutParams(
                -1, dp(1)));

        TextView text = new TextView(this);
        text.setText(content);
        text.setTextSize(size);
        text.setTextColor(DARK);
        text.setGravity(Gravity.RIGHT);
        text.setLineSpacing(dp(5), 1.1f);
        text.setPadding(0, dp(12), 0, dp(5));
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        panel.addView(text);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(7), 0, dp(10));

        box.addView(panel, p);
    }

    void loadDetails(String id, String category) {
        qudsiMode = false;
        setup("تفاصيل الحديث");
        loading("جاري تحميل تفاصيل الحديث...");

        executor.execute(() -> {
            try {
                String address = API
                        + "hadeeths/one/?id=" + id
                        + "&language=ar";

                JSONObject h =
                        new JSONObject(request(address));

                runOnUiThread(() -> {
                    if (isFinishing()) return;

                    showHadithDetails(h, category);
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (!isFinishing()) {
                        message("تعذر تحميل تفاصيل الحديث.");
                    }
                });
            }
        });
    }

    void showHadithDetails(JSONObject h, String category) {

        setup("تفاصيل الحديث");

        String hadithTitle = getValue(h, "title");
        String hadithText = getValue(h, "hadeeth");
        String narrator = getValue(h, "attribution");
        String grade = getValue(h, "grade");
        String source = getValue(h, "reference");
        String number = getValue(h,
                "hadith_number", "hadeeth_number",
                "number", "hadith_no");

        String explanation = getValue(h, "explanation");

        if (!TextUtils.isEmpty(hadithTitle)) {
            title(hadithTitle, 22);
        }

        addSection("أولًا: نص الحديث الشريف",
                hadithText, 21);

        StringBuilder sources = new StringBuilder();

        sources.append("الراوي:\n");
        sources.append(valueOrDefault(narrator));

        sources.append("\n\nالمصدر والتخريج:\n");
        sources.append(valueOrDefault(source));

        sources.append("\n\nدرجة الحديث:\n");
        sources.append(valueOrDefault(grade));

        sources.append("\n\nرقم الحديث:\n");
        sources.append(valueOrDefault(number));

        addSection("ثانيًا: المصادر والتخريج",
                sources.toString(), 17);

        addSection("ثالثًا: شرح الحديث",
                explanation, 18);

        JSONArray hints = h.optJSONArray("hints");

        if (hints != null && hints.length() > 0) {
            StringBuilder benefits = new StringBuilder();

            for (int i = 0; i < hints.length(); i++) {
                benefits.append("• ")
                        .append(hints.optString(i))
                        .append("\n\n");
            }

            addSection("فوائد الحديث",
                    benefits.toString(), 17);
        }

        signature();

        card("نسخ تفاصيل الحديث", v ->
                copyDetails(h));

        card("مشاركة الحديث", v ->
                shareDetails(h));

        card("العودة", v -> showHome());
    }

    // =====================================
    // التوقيع
    // =====================================

    void signature() {
        LinearLayout sign = new LinearLayout(this);
        sign.setOrientation(LinearLayout.VERTICAL);
        sign.setGravity(Gravity.CENTER);
        sign.setPadding(dp(12), dp(13), dp(12), dp(13));
        sign.setBackground(shape(NAVY, GOLD, 15));

        TextView ornament = new TextView(this);
        ornament.setText("۞  ❖  ۞");
        ornament.setTextColor(GOLD);
        ornament.setTextSize(19);
        ornament.setGravity(Gravity.CENTER);
        sign.addView(ornament);

        TextView text = new TextView(this);
        text.setText("أعداد وتقديم\nأستاذ\nمحمد رافع عبدالله عبدالونيس");
        text.setTextColor(Color.rgb(245, 220, 166));
        text.setTextSize(20);
        text.setTypeface(Typeface.SERIF, Typeface.BOLD);
        text.setGravity(Gravity.CENTER);
        text.setLineSpacing(dp(5), 1.1f);
        sign.addView(text);

        LinearLayout.LayoutParams p =
                new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(10), 0, dp(12));

        box.addView(sign, p);
    }

    // =====================================
    // نسخ ومشاركة الحديث النبوي
    // =====================================

    String buildDetails(JSONObject h) {
        return "قَبَس مِن نُور\n\n"
                + "نص الحديث:\n"
                + getValue(h, "hadeeth")
                + "\n\nالراوي:\n"
                + getValue(h, "attribution")
                + "\n\nالمصدر والتخريج:\n"
                + getValue(h, "reference")
                + "\n\nدرجة الحديث:\n"
                + getValue(h, "grade")
                + "\n\nشرح الحديث:\n"
                + getValue(h, "explanation")
                + "\n\nأعداد وتقديم\nأستاذ\nمحمد رافع عبدالله عبدالونيس";
    }

    void copyDetails(JSONObject h) {
        String details = buildDetails(h);

        android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);

        android.content.ClipData clip =
                android.content.ClipData.newPlainText(
                        "الحديث الشريف", details);

        clipboard.setPrimaryClip(clip);
        message("تم نسخ تفاصيل الحديث");
    }

    void shareDetails(JSONObject h) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, buildDetails(h));

        startActivity(Intent.createChooser(
                intent, "مشاركة الحديث الشريف"));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}
