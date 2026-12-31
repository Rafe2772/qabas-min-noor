
package com.qabas.minnoor;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.text.TextUtils;

import org.json.*;

import java.net.*;
import java.io.*;
import java.util.concurrent.*;

public class HadithActivity extends Activity {

    static final int NAVY = Color.rgb(27, 42, 74);
    static final int GOLD = Color.rgb(191, 155, 84);
    static final int BEIGE = Color.rgb(245, 237, 220);

    static final String API =
            "https://hadeethenc.com/api/v1/";

    static final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    LinearLayout box;
    ScrollView scroll;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        showHome();
    }

    int dp(int n) {
        return (int)(n * getResources()
                .getDisplayMetrics().density);
    }

    void setup(String heading) {
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(18), dp(18), dp(18));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(BEIGE);
        scroll.addView(box);
        setContentView(scroll);

        title(heading, 27);
        title("قَبَس مِن نُور", 15);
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

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(NAVY);
        shape.setCornerRadius(dp(18));
        shape.setStroke(dp(2), GOLD);

        t.setBackground(shape);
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
                throw new Exception(
                        "تعذر تحميل البيانات. رمز الاتصال: "
                                + code);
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

    void showHome() {
        setup("الأحاديث النبوية");

        title("اختر بابًا من أبواب الحديث الشريف", 17);

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(17);
        search.setHint("ابحث عن حديث...");
        search.setTextColor(NAVY);
        search.setHintTextColor(Color.GRAY);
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
                    title(name, 27);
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
                    title("نتائج البحث", 27);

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

    void loadDetails(String id, String category) {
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

                    box.removeAllViews();

                    title(h.optString("title"), 24);

                    addSection("نص الحديث",
                            h.optString("hadeeth"));

                    addSection("درجة الحديث",
                            h.optString("grade"));

                    addSection("المصدر والرواية",
                            h.optString("attribution"));

                    addSection("شرح الحديث",
                            h.optString("explanation"));

                    JSONArray hints = h.optJSONArray("hints");

                    if (hints != null && hints.length() > 0) {
                        StringBuilder benefits =
                                new StringBuilder();

                        for (int i = 0; i < hints.length(); i++) {
                            benefits.append("• ")
                                    .append(hints.optString(i))
                                    .append("\n\n");
                        }

                        addSection("فوائد الحديث",
                                benefits.toString());
                    }

                    addSection("التخريج والمراجع",
                            h.optString("reference"));

                    title("المصدر: HadeethEnc.com", 14);

                    card("نسخ تفاصيل الحديث", v ->
                            copyDetails(h));

                    card("العودة", v -> showHome());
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

    void addSection(String heading, String content) {
        if (TextUtils.isEmpty(content)
                || "null".equals(content)) return;

        title(heading, 20);

        TextView text = new TextView(this);
        text.setText(content);
        text.setTextSize(18);
        text.setTextColor(NAVY);
        text.setGravity(Gravity.RIGHT);
        text.setPadding(dp(10), dp(12), dp(10), dp(12));

        box.addView(text);
    }

    void copyDetails(JSONObject h) {
        String details =
                "قَبَس مِن نُور\n\n"
                + "الحديث: " + h.optString("hadeeth")
                + "\n\nالدرجة: " + h.optString("grade")
                + "\n\nالمصدر: " + h.optString("reference")
                + "\n\nالشرح: " + h.optString("explanation")
                + "\n\nالموسوعة: HadeethEnc.com";

        android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);

        android.content.ClipData clip =
                android.content.ClipData.newPlainText(
                        "الحديث الشريف", details);

        clipboard.setPrimaryClip(clip);
        message("تم نسخ تفاصيل الحديث");
    }
}
