package com.sosta.sky;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

public class Llm {

    public static final String DEF_GEMINI_MODEL = "gemini-2.5-flash";
    public static final String DEF_OPENAI_MODEL = "llama-3.3-70b-versatile";
    public static final String DEF_GEMINI_BASE = "https://generativelanguage.googleapis.com";
    public static final String DEF_OPENAI_BASE = "https://api.groq.com/openai/v1";

    public static class Cfg {
        public String provider = "gemini";
        public String model = DEF_GEMINI_MODEL;
        public String key = "";
        public String base = DEF_GEMINI_BASE;
    }

    public static Cfg cfg(Context c) {
        SharedPreferences p = Sky.prefs(c);
        Cfg g = new Cfg();
        g.provider = p.getString("provider", "gemini");
        g.key = p.getString("key", "");
        g.base = p.getString("base", "");
        g.model = p.getString("model", "");
        boolean gem = !"openai".equals(g.provider);
        if (g.base == null || g.base.length() == 0) g.base = gem ? DEF_GEMINI_BASE : DEF_OPENAI_BASE;
        if (g.model == null || g.model.length() == 0) g.model = gem ? DEF_GEMINI_MODEL : DEF_OPENAI_MODEL;
        return g;
    }

    public static final String SYSTEM =
            "انت «سكاي»، وكيل شغال جوه موبايل أندرويد. بيجيلك وصف للشاشة الحالية (عناصر مرقّمة #0 #1 …) "
          + "وطلب المستخدم بالعربي، ومطلوب منك تنفّذ الطلب خطوة واحدة في كل رد.\n"
          + "ردّك لازم يكون JSON واحد بس، من غير أي كلام قبله أو بعده:\n"
          + "{\"action\":\"click\",\"index\":12}\n"
          + "{\"action\":\"set_text\",\"index\":3,\"text\":\"النص\"}\n"
          + "{\"action\":\"scroll\",\"direction\":\"down\"}   (down = تنزل لتحت في المحتوى، up = تطلع لفوق)\n"
          + "{\"action\":\"back\"}  {\"action\":\"home\"}  {\"action\":\"recents\"}\n"
          + "{\"action\":\"open_app\",\"name\":\"whatsapp\"}\n"
          + "{\"action\":\"media\",\"command\":\"play\"|\"pause\"|\"next\"|\"prev\"}\n"
          + "{\"action\":\"search\",\"query\":\"نص البحث\"}\n"
          + "{\"action\":\"answer\",\"text\":\"الرد النهائي بالعربي\"}\n"
          + "{\"action\":\"wait\"}\n"
          + "قواعد: استخدم أرقام العناصر اللي في وصف الشاشة بس. لو اللي محتاجه مش ظاهر اعمل scroll. "
          + "لو محتاج معلومة من النت اعمل search وبعدين استخدم النتايج في answer. "
          + "لو خلصت أو الطلب سؤال محتاج إجابة، استخدم answer واكتب رد قصير ومفيد بالمصري. "
          + "لو المستخدم طلب يشغّل أو يوقف أغنية استخدم media. متكررش خطوة فشلت قبل كده. "
          + "لو الطلب محتاج تفتح تطبيق مش موجود في الشاشة استخدم open_app.";

    public static String ask(Context c, String request, String screen, String trace) {
        Cfg g = cfg(c);
        String user = "طلب المستخدم: " + request + "\n\nالشاشة الحالية:\n" + screen
                + "\n\nالخطوات اللي عملتها قبل كده:\n" + (trace == null || trace.length() == 0 ? "(لسه مفيش)" : trace)
                + "\n\nردّك (JSON واحد بس):";
        if (g.key == null || g.key.trim().length() == 0) {
            throw new RuntimeException("مفيش مفتاح محفوظ في الإعدادات");
        }
        if ("openai".equals(g.provider)) return openai(g, user);
        return gemini(g, user);
    }

    private static String gemini(Cfg g, String user) {
        try {
            JSONObject body = new JSONObject();
            body.put("systemInstruction", new JSONObject().put("parts",
                    new JSONArray().put(new JSONObject().put("text", SYSTEM))));
            body.put("contents", new JSONArray().put(new JSONObject()
                    .put("role", "user")
                    .put("parts", new JSONArray().put(new JSONObject().put("text", user)))));
            body.put("generationConfig", new JSONObject().put("temperature", 0.2).put("maxOutputTokens", 700));
            String url = g.base + "/v1beta/models/" + g.model + ":generateContent?key=" + g.key;
            String resp = Http.post(url, body.toString(), null, null, "application/json");
            JSONObject o = new JSONObject(resp);
            JSONArray cands = o.optJSONArray("candidates");
            if (cands == null || cands.length() == 0) throw new RuntimeException("رد فاضي من الموديل");
            JSONObject content = cands.getJSONObject(0).optJSONObject("content");
            if (content == null) throw new RuntimeException("رد من غير محتوى");
            JSONArray parts = content.optJSONArray("parts");
            StringBuilder sb = new StringBuilder();
            if (parts != null) {
                for (int i = 0; i < parts.length(); i++) {
                    sb.append(parts.getJSONObject(i).optString("text", ""));
                }
            }
            return sb.toString();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    private static String openai(Cfg g, String user) {
        try {
            JSONObject body = new JSONObject();
            body.put("model", g.model);
            body.put("temperature", 0.2);
            body.put("max_tokens", 700);
            JSONArray msgs = new JSONArray();
            msgs.put(new JSONObject().put("role", "system").put("content", SYSTEM));
            msgs.put(new JSONObject().put("role", "user").put("content", user));
            body.put("messages", msgs);
            String url = g.base + "/chat/completions";
            String resp = Http.post(url, body.toString(), "Bearer " + g.key, null, "application/json");
            JSONObject o = new JSONObject(resp);
            JSONArray ch = o.optJSONArray("choices");
            if (ch == null || ch.length() == 0) throw new RuntimeException("رد فاضي من الموديل");
            JSONObject msg = ch.getJSONObject(0).optJSONObject("message");
            if (msg == null) throw new RuntimeException("رد من غير رسالة");
            return msg.optString("content", "");
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }
}
