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
        } else if (getIntent().getBooleanExtra("qudsi", fal
