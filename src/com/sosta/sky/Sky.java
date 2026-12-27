package com.sosta.sky;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Sky {
    public static final String TAG = "SKY";
    public static final String P = "sky";
    private static final List<String> LOG = new ArrayList<String>();
    public interface Listener { void onLog(String line); }
    private static volatile Listener listener;

    public static void setListener(Listener l) { listener = l; }

    public static void log(String s) {
        Log.i(TAG, s == null ? "" : s);
        String line = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + "  " + s;
        synchronized (LOG) {
            LOG.add(line);
            while (LOG.size() > 300) LOG.remove(0);
        }
        Listener l = listener;
        if (l != null) { try { l.onLog(line); } catch (Throwable t) { } }
    }

    public static String logText() {
        StringBuilder sb = new StringBuilder();
        synchronized (LOG) { for (String s : LOG) sb.append(s).append("\n"); }
        return sb.toString();
    }

    public static SharedPreferences prefs(Context c) { return c.getSharedPreferences(P, Context.MODE_PRIVATE); }

    public static String clip(String s, int n) {
        if (s == null) return "";
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }
}
