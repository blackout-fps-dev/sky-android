package com.sosta.sky;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;

public class Voice {

    public interface Cb {
        void onText(String text);
        void onError(String msg);
        void onState(String state);
    }

    private final Context ctx;
    private final Cb cb;
    private SpeechRecognizer sr;

    public Voice(Context c, Cb cb) {
        this.ctx = c.getApplicationContext();
        this.cb = cb;
    }

    public static boolean available(Context c) {
        try { return SpeechRecognizer.isRecognitionAvailable(c); } catch (Throwable t) { return false; }
    }

    public void start() {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
                cb.onError("التعرف على الصوت مش متاح على الجهاز");
                return;
            }
            stop();
            sr = SpeechRecognizer.createSpeechRecognizer(ctx);
            sr.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle params) { cb.onState("بسمع…"); }
                public void onBeginningOfSpeech() { }
                public void onRmsChanged(float rmsdB) { }
                public void onBufferReceived(byte[] buffer) { }
                public void onEndOfSpeech() { cb.onState("لحظة…"); }
                public void onError(int error) {
                    Sky.log("VOICE_ERROR " + error);
                    cb.onError("مسمعتش الكلام (" + error + ")");
                }
                public void onResults(Bundle results) {
                    String best = first(results);
                    if (best == null || best.trim().length() == 0) cb.onError("مفيش كلام واضح");
                    else cb.onText(best.trim());
                }
                public void onPartialResults(Bundle partial) {
                    String p = first(partial);
                    if (p != null && p.length() > 0) cb.onState(p);
                }
                public void onEvent(int eventType, Bundle params) { }
            });
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG");
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-EG");
            i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
            sr.startListening(i);
        } catch (Throwable t) {
            cb.onError("مشكلة في المايك: " + t.getMessage());
        }
    }

    private static String first(Bundle b) {
        try {
            ArrayList<String> list = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (list != null && list.size() > 0) return list.get(0);
        } catch (Throwable t) { }
        return null;
    }

    public void stop() {
        if (sr != null) {
            try { sr.stopListening(); } catch (Throwable t) { }
            try { sr.destroy(); } catch (Throwable t) { }
            sr = null;
        }
    }
}
