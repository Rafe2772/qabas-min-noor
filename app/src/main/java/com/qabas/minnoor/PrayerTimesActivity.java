package com.qabas.minnoor;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PrayerTimesActivity extends Activity {

    static final int GREEN = Color.rgb(28, 66, 47);
    static final int GOLD = Color.rgb(150, 118, 58);
    static final int IVORY = Color.rgb(244, 238, 222);
    static final int CARD = Color.rgb(251, 247, 235);
    static final int LOCATION_PERMISSION = 41;

    final String[] prayerNames = {
            "الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"
    };
    final String[] prayerKeys = {
            "Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"
    };

    final String[] cityNames = {
            "أبو المطامير", "دمنهور", "الإسكندرية", "القاهرة",
            "طنطا", "كفر الشيخ", "الجيزة", "المنصورة",
            "الزقازيق", "أسيوط", "سوهاج", "الأقصر", "أسوان"
    };
    final double[][] cityCoordinates = {
            {30.9106, 30.1744}, {31.0341, 30.4682}, {31.2001, 29.9187},
            {30.0444, 31.2357}, {30.7865, 31.0004}, {31.1107, 30.9388},
            {30.0131, 31.2089}, {31.0409, 31.3785}, {30.5877, 31.5020},
            {27.1809, 31.1837}, {26.5569, 31.6948}, {25.6872, 32.6396},
            {24.0889, 32.8998}
    };

    LinearLayout root;
    TextView locationText, dateText, statusText;
    TextView[] timeViews = new TextView[6];
    LocationManager locationManager;
    LocationListener pendingListener;
    final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        buildScreen();
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        loadSavedOrLocate();
    }

    void buildScreen() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(16), dp(16), dp(16));
        root.setBackgroundColor(IVORY);

        TextView heading = text("مواقيت الصلاة", 29, GREEN);
        heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        add(heading);

        dateText = text(today(), 15, GOLD);
        add(dateText);

        locationText = text("جارٍ تحديد الموقع...", 16, GREEN);
        add(locationText);

        for (int i = 0; i < prayerNames.length; i++) {
            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(dp(16), dp(13), dp(16), dp(13));
            line.setBackground(shape(CARD, GOLD, 15));
            line.setLayoutDirection(LinearLayout.HORIZONTAL);

            TextView name = text(prayerNames[i], 19, GREEN);
            name.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
            timeViews[i] = text("--:--", 20, GREEN);
            timeViews[i].setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            timeViews[i].setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);

            line.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            line.addView(timeViews[i], new LinearLayout.LayoutParams(
                    dp(105), -2));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
            p.setMargins(0, dp(5), 0, dp(5));
            root.addView(line, p);
        }

        statusText = text("طريقة الحساب: الهيئة المصرية العامة للمساحة", 13, GOLD);
        statusText.setPadding(0, dp(8), 0, dp(8));
        add(statusText);

        addButton("تحديث الموقع والمواقيت", this::loadSavedOrLocate);
        addButton("اختيار المدينة يدويًا", this::chooseCity);
        addButton("العودة", this::finish);

        setContentView(root);
        getWindow().getDecorView().setSystemUiVisibility(
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    }

    void loadSavedOrLocate() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                    new String[]{Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION);
            return;
        }

        try {
            Location last = locationManager.getLastKnownLocation(
                    LocationManager.NETWORK_PROVIDER);
            if (last != null) {
                fetchTimes(last.getLatitude(), last.getLongitude(), "موقعك الحالي");
                return;
            }
            waitForLocation();
        } catch (SecurityException e) {
            chooseCity();
        } catch (Exception e) {
            chooseCity();
        }
    }

    void waitForLocation() {
        locationText.setText("جارٍ انتظار تحديد موقعك...");
        if (pendingListener != null) {
            try { locationManager.removeUpdates(pendingListener); }
            catch (Exception ignored) { }
        }

        pendingListener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (pendingListener != null) {
                    try { locationManager.removeUpdates(pendingListener); }
                    catch (Exception ignored) { }
                    pendingListener = null;
                }
                fetchTimes(location.getLatitude(), location.getLongitude(),
                        "موقعك الحالي");
            }
            @Override public void onProviderEnabled(String provider) { }
            @Override public void onProviderDisabled(String provider) { }
            @Override public void onStatusChanged(String provider, int status,
                                                  android.os.Bundle extras) { }
        };

        try {
            locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER, 0, 0, pendingListener);
            handler.postDelayed(() -> {
                if (pendingListener != null) {
                    try { locationManager.removeUpdates(pendingListener); }
                    catch (Exception ignored) { }
                    pendingListener = null;
                    locationText.setText("لم نتمكن من تحديد الموقع تلقائيًا");
                    chooseCity();
                }
            }, 12000);
        } catch (Exception e) {
            chooseCity();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
            String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                loadSavedOrLocate();
            } else {
                locationText.setText("يمكنك اختيار المدينة يدويًا");
                chooseCity();
            }
        }
    }

    void chooseCity() {
        new AlertDialog.Builder(this)
                .setTitle("اختر مدينتك")
                .setItems(cityNames, (dialog, which) -> {
                    fetchTimes(cityCoordinates[which][0],
                            cityCoordinates[which][1], cityNames[which]);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    void fetchTimes(double latitude, double longitude, String place) {
        locationText.setText("الموقع: " + place);
        dateText.setText(today());
        statusText.setText("جارٍ تحميل مواقيت الصلاة...");
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String date = new SimpleDateFormat("dd-MM-yyyy", Locale.US)
                        .format(new Date());
                String address = "https://api.aladhan.com/v1/timings/"
                        + date + "?latitude=" + latitude
                        + "&longitude=" + longitude + "&method=5&school=0";
                connection = (HttpURLConnection) new URL(address).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                connection.setRequestProperty("Accept", "application/json");

                InputStream input = connection.getInputStream();
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(input, "UTF-8"));
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                JSONObject response = new JSONObject(body.toString());
                JSONObject timings = response.getJSONObject("data")
                        .getJSONObject("timings");

                String[] values = new String[prayerKeys.length];
                for (int i = 0; i < prayerKeys.length; i++) {
                    values[i] = cleanTime(timings.optString(prayerKeys[i], "--:--"));
                }

                runOnUiThread(() -> {
                    for (int i = 0; i < values.length; i++) {
                        timeViews[i].setText(values[i]);
                    }
                    statusText.setText("طريقة الحساب: الهيئة المصرية العامة للمساحة");
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    statusText.setText("تعذر تحميل المواقيت. تحقق من الإنترنت وحاول مرة أخرى.");
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    String cleanTime(String value) {
        if (value == null || value.isEmpty()) return "--:--";
        int space = value.indexOf(' ');
        String time = space > 0 ? value.substring(0, space) : value;
        try {
            String[] parts = time.split(":");
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return time;
            String period = hour < 12 ? "ص" : "م";
            int hour12 = hour % 12;
            if (hour12 == 0) hour12 = 12;
            return String.format(Locale.getDefault(), "%02d:%02d %s",
                    hour12, minute, period);
        } catch (Exception ignored) {
            return time;
        }
    }

    String today() {
        return new SimpleDateFormat("EEEE، d MMMM yyyy",
                new Locale("ar")).format(new Date());
    }

    void add(View view) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(4), 0, dp(8));
        root.addView(view, p);
    }

    void addButton(String label, Runnable action) {
        TextView button = text(label, 17, CARD);
        button.setPadding(dp(12), dp(13), dp(12), dp(13));
        button.setBackground(shape(GREEN, GOLD, 15));
        button.setOnClickListener(v -> action.run());
        add(button);
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(5), dp(6), dp(5), dp(6));
        return t;
    }

    GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), stroke);
        return d;
    }

    int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (pendingListener != null && locationManager != null) {
            try { locationManager.removeUpdates(pendingListener); }
            catch (Exception ignored) { }
            pendingListener = null;
        }
    }
}
