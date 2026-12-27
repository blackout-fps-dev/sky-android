package com.sosta.sky;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity implements Agent.Ui {

    private static final int ACCENT = 0xFF2FE0B0;
    private static final int BG = 0xFF0B1020;

    private TextView status;
    private TextView logView;
    private EditText cmd;
    private EditText keyView;
    private EditText providerView;
    private EditText modelView;
    private Button speakBtn;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Voice voice;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
        Sky.setListener(new Sky.Listener() {
            public void onLog(final String line) {
                ui.post(new Runnable() { public void run() { refreshLog(); } });
            }
        });
        Agent.get(this);
        if (Build.VERSION.SDK_INT >= 23) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 7);
        }
        Sky.log("SKY_UI_READY");
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    @Override
    protected void onDestroy() {
        Sky.setListener(null);
        if (voice != null) voice.stop();
        super.onDestroy();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(20), dp(16), dp(12));

        TextView title = new TextView(this);
        title.setText("سكاي");
        title.setTextColor(ACCENT);
        title.setTextSize(26);
        title.setGravity(Gravity.RIGHT);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("اتكلم وهو يقرا الشاشة ويضغط ويكتب بدالك");
        sub.setTextColor(0xFF9AA4B2);
        sub.setTextSize(13);
        sub.setGravity(Gravity.RIGHT);
        root.addView(sub);

        status = new TextView(this);
        status.setTextColor(0xFFE6EAF2);
        status.setTextSize(13);
        status.setPadding(0, dp(10), 0, dp(6));
        root.addView(status);

        root.addView(button("١) فعّل خدمة قراءة الشاشة", new View.OnClickListener() {
            public void onClick(View v) {
                try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
                catch (Throwable t) { Sky.log("OPEN_ACC_FAIL " + t.getMessage()); }
            }
        }));
        root.addView(button("٢) صلاحية الزرار العايم فوق التطبيقات", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Throwable t) { Sky.log("OPEN_OVERLAY_FAIL " + t.getMessage()); }
            }
        }));
        root.addView(button("٣) شغّل الزرار العايم", new View.OnClickListener() {
            public void onClick(View v) {
                try { startService(new Intent(MainActivity.this, BubbleService.class)); Sky.log("BUBBLE_START"); }
                catch (Throwable t) { Sky.log("BUBBLE_FAIL " + t.getMessage()); }
            }
        }));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(8), 0, 0);
        cmd = new EditText(this);
        cmd.setHint("اكتب طلبك هنا… مثال: افتح واتساب وابعت لأحمد سلام");
        cmd.setTextColor(0xFFE6EAF2);
        cmd.setHintTextColor(0xFF6B7686);
        cmd.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        cmd.setBackgroundColor(0xFF151B2E);
        cmd.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(cmd, lp);
        Button run = new Button(this);
        run.setText("نفّذ");
        run.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { runText(cmd.getText().toString()); }
        });
        row.addView(run);
        root.addView(row);

        speakBtn = button("🎤 اتكلم", new View.OnClickListener() {
            public void onClick(View v) { listen(); }
        });
        root.addView(speakBtn);

        providerView = field("gemini", "المزوّد (gemini أو openai)");
        root.addView(providerView);
        modelView = field("فاضي = الافتراضي", "الموديل");
        root.addView(modelView);
        keyView = field("مفتاح الـAPI", "المفتاح");
        keyView.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(keyView);
        root.addView(button("احفظ المفتاح", new View.OnClickListener() {
            public void onClick(View v) {
                SharedPreferences.Editor e = Sky.prefs(MainActivity.this).edit();
                e.putString("provider", providerView.getText().toString().trim());
                e.putString("model", modelView.getText().toString().trim());
                e.putString("key", keyView.getText().toString().trim());
                e.apply();
                Sky.log("KEY_SAVED");
                refreshStatus();
            }
        }));

        TextView logTitle = new TextView(this);
        logTitle.setText("الخطوات");
        logTitle.setTextColor(0xFF9AA4B2);
        logTitle.setTextSize(12);
        logTitle.setPadding(0, dp(10), 0, dp(4));
        root.addView(logTitle);

        ScrollView sc = new ScrollView(this);
        logView = new TextView(this);
        logView.setTextColor(0xFFB8C2D0);
        logView.setTextSize(11);
        sc.addView(logView);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(sc, slp);

        setContentView(root);
        refreshLog();
        loadPrefs();
    }

    private Button button(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF1B2340);
        g.setCornerRadius(dp(12));
        b.setBackground(g);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        b.setLayoutParams(lp);
        return b;
    }

    private EditText field(String hint, String label) {
        EditText e = new EditText(this);
        e.setHint(label + " — " + hint);
        e.setTextColor(0xFFE6EAF2);
        e.setHintTextColor(0xFF6B7686);
        e.setTextSize(13);
        e.setBackgroundColor(0xFF151B2E);
        e.setPadding(dp(10), dp(6), dp(10), dp(6));
        return e;
    }

    private void loadPrefs() {
        SharedPreferences p = Sky.prefs(this);
        providerView.setText(p.getString("provider", "gemini"));
        modelView.setText(p.getString("model", ""));
        String k = p.getString("key", "");
        if (k.length() > 0) keyView.setText(k);
    }

    private void refreshLog() {
        if (logView != null) logView.setText(Sky.logText());
    }

    private void refreshStatus() {
        boolean acc = SkyAccessibilityService.ready();
        boolean key = Sky.prefs(this).getString("key", "").length() > 0;
        String s = "خدمة قراءة الشاشة: " + (acc ? "شغالة ✓" : "مقفولة ✗") + "\n"
                + "المفتاح: " + (key ? "محفوظ ✓" : "ناقص ✗") + "\n"
                + "الصوت: " + (Voice.available(this) ? "متاح ✓" : "مش متاح ✗");
        status.setText(s);
    }

    private void runText(String t) {
        if (t == null || t.trim().length() == 0) return;
        refreshStatus();
        Agent.get(this).run(t.trim(), this);
    }

    private void listen() {
        if (voice == null) {
            voice = new Voice(this, new Voice.Cb() {
                public void onText(String text) {
                    Sky.log("VOICE_TEXT " + text);
                    runText(text);
                }
                public void onError(String msg) { setState(msg); }
                public void onState(String state) { setState(state); }
            });
        }
        voice.start();
        speakBtn.setText("بسمع…");
    }

    private void setState(final String s) {
        ui.post(new Runnable() {
            public void run() {
                status.setText(s);
                speakBtn.setText("🎤 اتكلم");
            }
        });
    }

    @Override
    public void onStep(final String line) {
        ui.post(new Runnable() { public void run() { refreshLog(); } });
    }

    @Override
    public void onAnswer(final String text) {
        ui.post(new Runnable() {
            public void run() {
                status.setText("الرد: " + text);
                speakBtn.setText("🎤 اتكلم");
                refreshLog();
            }
        });
    }

    @Override
    public void onState(final String state) { setState(state); }

    private void handleIntent(Intent it) {
        if (it == null) return;
        SharedPreferences.Editor e = Sky.prefs(this).edit();
        boolean changed = false;
        if (it.hasExtra("sky_key")) { e.putString("key", it.getStringExtra("sky_key")); changed = true; }
        if (it.hasExtra("sky_llm_url")) { e.putString("base", it.getStringExtra("sky_llm_url")); changed = true; }
        if (it.hasExtra("sky_provider")) { e.putString("provider", it.getStringExtra("sky_provider")); changed = true; }
        if (it.hasExtra("sky_model")) { e.putString("model", it.getStringExtra("sky_model")); changed = true; }
        if (changed) { e.apply(); loadPrefs(); refreshStatus(); }
        final String c = it.getStringExtra("sky_cmd");
        if (c != null && c.length() > 0) {
            ui.postDelayed(new Runnable() {
                public void run() { runText(c); }
            }, 1500);
        }
        if (it.getBooleanExtra("listen", false)) {
            ui.postDelayed(new Runnable() {
                public void run() { listen(); }
            }, 800);
        }
    }
}
