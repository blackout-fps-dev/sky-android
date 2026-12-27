package com.sosta.sky;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

public class Speaker {
    private static TextToSpeech tts;

    public static void speak(final Context c, final String text) {
        if (text == null || text.trim().length() == 0) return;
        try {
            if (tts == null) {
                tts = new TextToSpeech(c.getApplicationContext(), new TextToSpeech.OnInitListener() {
                    public void onInit(int status) {
                        if (status == TextToSpeech.SUCCESS) {
                            setArabic();
                            say(text);
                        } else {
                            Sky.log("TTS_FAILED");
                        }
                    }
                });
            } else {
                say(text);
            }
        } catch (Throwable t) {
            Sky.log("TTS_ERROR " + t.getMessage());
        }
    }

    private static void say(String text) {
        try {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sky");
            Sky.log("TTS_SPEAK " + Sky.clip(text, 120));
        } catch (Throwable t) { }
    }

    private static void setArabic() {
        try {
            int r = tts.setLanguage(new Locale("ar", "EG"));
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.setLanguage(new Locale("ar"));
            }
            tts.setSpeechRate(1.0f);
        } catch (Throwable t) { }
    }
}
