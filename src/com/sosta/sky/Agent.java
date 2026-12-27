package com.sosta.sky;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.accessibilityservice.AccessibilityService;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Agent {
    public interface Ui {
        void onStep(String line);
        void onAnswer(String text);
        void onState(String state);
    }

    private static final int MAX_STEPS = 6;
    private static Agent current;
    private final Context app;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private volatile boolean busy = false;

    public Agent(Context c) { app = c.getApplicationContext(); }

    public static synchronized Agent get(Context c) {
        if (current == null) current = new Agent(c);
        return current;
    }

    public boolean busy() { return busy; }

    public void run(final String request, final Ui cb) {
        if (request == null || request.trim().length() == 0) return;
        if (busy) {
            Sky.log("BUSY");
            if (cb != null) cb.onState("مشغول بطلب تاني");
            return;
        }
        busy = true;
        Sky.log("CMD " + request);
        if (cb != null) cb.onState("بشتغل على: " + request);
        new Thread(new Runnable() {
            public void run() { loop(request, cb); }
        }).start();
    }

    private void loop(String request, Ui cb) {
        List<String> trace = new ArrayList<String>();
        String answer = null;
        try {
            if (!SkyAccessibilityService.ready()) Sky.log("ACC_NOT_READY");
            for (int step = 0; step < MAX_STEPS; step++) {
                String screen = "";
                if (SkyAccessibilityService.ready()) {
                    try { screen = SkyAccessibilityService.instance.dumpScreen(); } catch (Throwable t) { }
                }
                if (screen == null || screen.length() == 0) screen = "(مفيش شاشة متاحة — خدمة قراءة الشاشة مش شغالة أو الشاشة محمية)";
                String raw;
                try {
                    raw = Llm.ask(app, request, screen, join(trace));
                } catch (Throwable t) {
                    Sky.log("LLM_FAIL " + t.getMessage());
                    state(cb, "مش قادر أوصل للموديل: " + Sky.clip(t.getMessage(), 120));
                    break;
                }
                Sky.log("LLM " + Sky.clip(raw, 300));
                JSONObject a = parseAction(raw);
                if (a == null) {
                    Sky.log("BAD_ACTION");
                    state(cb, "الرد مكانش مفهوم");
                    break;
                }
                String type = a.optString("action", "");
                if ("answer".equals(type)) {
                    answer = a.optString("text", "");
                    break;
                }
                String res = exec(a);
                trace.add(type + " -> " + Sky.clip(res, 400));
                Sky.log("STEP " + (step + 1) + " " + type + " " + Sky.clip(res, 200));
                step(cb, (step + 1) + ". " + type + ": " + Sky.clip(res, 100));
                sleep(900);
            }
        } catch (Throwable t) {
            Sky.log("AGENT_ERROR " + t);
        } finally {
            busy = false;
        }
        if (answer != null && answer.trim().length() > 0) {
            Sky.log("ANSWER " + answer);
            answer(cb, answer);
            Speaker.speak(app, answer);
        } else {
            state(cb, "خلصت من غير رد نهائي");
        }
    }

    private String exec(JSONObject a) {
        String type = a.optString("action", "");
        SkyAccessibilityService s = SkyAccessibilityService.instance;
        try {
            if ("click".equals(type)) {
                if (s == null) return "خدمة الشاشة مش شغالة";
                return s.clickIndex(a.optInt("index", -1)) ? "تم الضغط" : "الضغط فشل";
            }
            if ("set_text".equals(type)) {
                if (s == null) return "خدمة الشاشة مش شغالة";
                String txt = a.optString("text", "");
                return s.setText(a.optInt("index", -1), txt) ? "تم الكتابة" : "الكتابة فشلت";
            }
            if ("scroll".equals(type)) {
                if (s == null) return "خدمة الشاشة مش شغالة";
                return s.scrollDir(a.optString("direction", "down")) ? "تم التحريك" : "التحريك فشل";
            }
            if ("back".equals(type)) {
                if (s == null) return "خدمة الشاشة مش شغالة";
                return s.global(AccessibilityService.GLOBAL_ACTION_BACK) ? "رجعت" : "فشل";
            }
            if ("home".equals(type)) {
                if (s == null) return "خدمة الشاشة مش شغالة";
                return s.global(AccessibilityService.GLOBAL_ACTION_HOME) ? "روحت للرئيسية" : "فشل";
            }
            if ("recents".equals(type)) {
                if (s == null) return "خدمة الشاشة مش شغالة";
                return s.global(AccessibilityService.GLOBAL_ACTION_RECENTS) ? "فتحت التطبيقات" : "فشل";
            }
            if ("open_app".equals(type)) {
                String name = a.optString("name", "");
                return Apps.open(app, name) ? "فتحت " + name : "مش لاقي تطبيق اسمه " + name;
            }
            if ("media".equals(type)) {
                return Media.send(app, a.optString("command", "play"));
            }
            if ("search".equals(type)) {
                String q = a.optString("query", "");
                String r = Search.web(q);
                Sky.log("SEARCH " + q + " -> " + (r == null || r.length() == 0 ? "مفيش نتايج" : Sky.clip(r, 200)));
                if (r == null || r.length() == 0) return "مفيش نتايج بحث";
                return "نتايج البحث عن " + q + ":\n" + Sky.clip(r, 1600);
            }
            if ("wait".equals(type)) {
                sleep(1200);
                return "استنيت";
            }
            return "أمر مش معروف: " + type;
        } catch (Throwable t) {
            return "خطأ: " + t.getMessage();
        }
    }

    public static JSONObject parseAction(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        s = s.replace("```json", "").replace("```", "").trim();
        int i = s.indexOf('{');
        int j = s.lastIndexOf('}');
        if (i < 0 || j <= i) return null;
        s = s.substring(i, j + 1);
        try {
            return new JSONObject(s);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String join(List<String> t) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < t.size(); i++) sb.append(i + 1).append(") ").append(t.get(i)).append("\n");
        return sb.toString();
    }

    private void state(final Ui cb, final String s) {
        Sky.log("STATE " + s);
        if (cb == null) return;
        ui.post(new Runnable() { public void run() { cb.onState(s); } });
    }

    private void step(final Ui cb, final String s) {
        if (cb == null) return;
        ui.post(new Runnable() { public void run() { cb.onStep(s); } });
    }

    private void answer(final Ui cb, final String s) {
        if (cb == null) return;
        ui.post(new Runnable() { public void run() { cb.onAnswer(s); } });
    }

    private static void sleep(long ms) { try { Thread.sleep(ms); } catch (Throwable t) { } }
}
