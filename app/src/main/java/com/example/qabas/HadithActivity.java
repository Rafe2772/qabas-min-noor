package com.example.qabas;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class HadithActivity extends Activity {

    public static final String EXTRA_ASSET_FILE = "asset_file";
    public static final String EXTRA_SCREEN_TITLE = "screen_title";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String assetFile = getIntent().getStringExtra(EXTRA_ASSET_FILE);
        String screenTitle = getIntent().getStringExtra(EXTRA_SCREEN_TITLE);
        if (assetFile == null) assetFile = "qudsi.json";
        if (screenTitle == null) screenTitle = "الأحاديث";

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#F5EFE6"));

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(36, 48, 36, 64);

        TextView header = new TextView(this);
        header.setText(screenTitle);
        header.setTextSize(26f);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setTextColor(Color.parseColor("#0F2342"));
        header.setGravity(Gravity.CENTER);
        header.setPadding(0, 0, 0, 32);
        container.addView(header);

        try {
            String json = loadAsset(assetFile);
            JSONArray arr = new JSONArray(json);

            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.getJSONObject(i);
                String title = item.optString("title", "");
                String text = item.optString("text", "");
                String source = item.optString("source", "");

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundColor(Color.WHITE);
                card.setPadding(28, 24, 28, 24);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(0, 0, 0, 24);
                card.setLayoutParams(params);

                TextView tvTitle = new TextView(this);
                tvTitle.setText((i + 1) + ". " + title);
                tvTitle.setTextSize(19f);
                tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
                tvTitle.setTextColor(Color.parseColor("#0F2342"));
                card.addView(tvTitle);

                TextView tvText = new TextView(this);
                tvText.setText(text);
                tvText.setTextSize(17f);
                tvText.setTextColor(Color.parseColor("#222222"));
                tvText.setPadding(0, 12, 0, 12);
                card.addView(tvText);

                TextView tvSource = new TextView(this);
                tvSource.setText("المصدر: " + source);
                tvSource.setTextSize(14f);
                tvSource.setTextColor(Color.parseColor("#8C6D1F"));
                card.addView(tvSource);

                final String fullCopy = title + "\n\n" + text + "\n(" + source + ")";
                card.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(ClipData.newPlainText("hadith", fullCopy));
                            Toast.makeText(HadithActivity.this, "تم نسخ الحديث", Toast.LENGTH_SHORT).show();
                        }
                    }
                });

                container.addView(card);
            }
        } catch (Exception e) {
            TextView err = new TextView(this);
            err.setText("تعذر تحميل البيانات: " + e.getMessage());
            err.setTextColor(Color.RED);
            container.addView(err);
        }

        scrollView.addView(container);
        setContentView(scrollView);
    }

    private String loadAsset(String fileName) throws Exception {
        InputStream is = getAssets().open(fileName);
        byte[] buffer = new byte[is.available()];
        int read = is.read(buffer);
        is.close();
        return new String(buffer, 0, read, StandardCharsets.UTF_8);
    }
}
