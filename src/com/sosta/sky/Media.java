package com.sosta.sky;

import android.content.Context;
import android.media.AudioManager;
import android.os.SystemClock;
import android.view.KeyEvent;

public class Media {
    public static String send(Context c, String cmd) {
        String s = cmd == null ? "" : cmd.toLowerCase();
        int code = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
        if (s.contains("next") || s.contains("تالي") || s.contains("جاي")) code = KeyEvent.KEYCODE_MEDIA_NEXT;
        else if (s.contains("prev") || s.contains("سابق") || s.contains("قبل")) code = KeyEvent.KEYCODE_MEDIA_PREVIOUS;
        else if (s.contains("stop") || s.contains("وقف")) code = KeyEvent.KEYCODE_MEDIA_STOP;
        else if (s.contains("play") || s.contains("شغل")) code = KeyEvent.KEYCODE_MEDIA_PLAY;
        else if (s.contains("pause") || s.contains("اطفي") || s.contains("طفي") || s.contains("اقفل")) code = KeyEvent.KEYCODE_MEDIA_PAUSE;
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return "no audio manager";
        long t = SystemClock.uptimeMillis();
        try {
            am.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0));
            am.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0));
        } catch (Throwable x) {
            return "media failed: " + x.getMessage();
        }
        return "media ok (" + code + ")";
    }
}
