package com.sosta.sky;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.List;

public class SkyAccessibilityService extends AccessibilityService {

    public static volatile SkyAccessibilityService instance;
    private final List<AccessibilityNodeInfo> shown = new ArrayList<AccessibilityNodeInfo>();
    private volatile String lastPkg = "";

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        Sky.log("SERVICE_CONNECTED خدمة قراءة الشاشة اتوصلت");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override
    public void onInterrupt() { }

    @Override
    public void onDestroy() {
        instance = null;
        Sky.log("SERVICE_DISCONNECTED");
        super.onDestroy();
    }

    public static boolean ready() { return instance != null; }

    public String lastPackage() { return lastPkg; }

    public synchronized String dumpScreen() {
        AccessibilityNodeInfo root = null;
        try { root = getRootInActiveWindow(); } catch (Throwable t) { }
        if (root == null) return "";
        List<AccessibilityNodeInfo> raw = new ArrayList<AccessibilityNodeInfo>();
        try { collect(root, raw, 0); } catch (Throwable t) { }
        CharSequence pk = root.getPackageName();
        lastPkg = pk == null ? "" : pk.toString();
        List<AccessibilityNodeInfo> list = new ArrayList<AccessibilityNodeInfo>();
        StringBuilder sb = new StringBuilder();
        sb.append("package=").append(lastPkg).append("\n");
        for (int i = 0; i < raw.size() && list.size() < 120; i++) {
            AccessibilityNodeInfo n = raw.get(i);
            String text = str(n.getText());
            String desc = str(n.getContentDescription());
            String hint = str(n.getHintText());
            boolean ed = n.isEditable();
            boolean cl = n.isClickable();
            boolean sc = n.isScrollable();
            boolean ck = n.isCheckable() && n.isChecked();
            if (text.length() == 0 && desc.length() == 0 && hint.length() == 0 && !ed && !cl && !sc) continue;
            Rect r = new Rect();
            n.getBoundsInScreen(r);
            if (r.width() <= 0 || r.height() <= 0) continue;
            int idx = list.size();
            list.add(n);
            sb.append("#").append(idx).append(" ").append(shortClass(n.getClassName()));
            if (text.length() > 0) sb.append(" text=\"").append(Sky.clip(text, 160)).append("\"");
            if (desc.length() > 0) sb.append(" desc=\"").append(Sky.clip(desc, 120)).append("\"");
            if (hint.length() > 0) sb.append(" hint=\"").append(Sky.clip(hint, 80)).append("\"");
            if (ed) sb.append(" [input]");
            if (cl) sb.append(" [tap]");
            if (sc) sb.append(" [scroll]");
            if (ck) sb.append(" [checked]");
            sb.append(" @").append(r.centerX()).append(",").append(r.centerY());
            sb.append("\n");
        }
        synchronized (shown) {
            shown.clear();
            shown.addAll(list);
        }
        return sb.toString();
    }

    private void collect(AccessibilityNodeInfo n, List<AccessibilityNodeInfo> out, int depth) {
        if (n == null || depth > 40 || out.size() >= 400) return;
        out.add(n);
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo ch = null;
            try { ch = n.getChild(i); } catch (Throwable t) { }
            if (ch != null) collect(ch, out, depth + 1);
        }
    }

    private AccessibilityNodeInfo nodeAt(int idx) {
        synchronized (shown) {
            if (idx < 0 || idx >= shown.size()) return null;
            return shown.get(idx);
        }
    }

    public synchronized boolean clickIndex(int idx) {
        AccessibilityNodeInfo n = nodeAt(idx);
        if (n == null) return false;
        AccessibilityNodeInfo t = n;
        for (int i = 0; i < 6 && t != null; i++) {
            if (t.isClickable()) {
                try { if (t.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true; } catch (Throwable x) { }
            }
            try { t = t.getParent(); } catch (Throwable x) { t = null; }
        }
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        if (r.width() <= 0) return false;
        return tap(r.centerX(), r.centerY());
    }

    public synchronized boolean setText(int idx, String text) {
        AccessibilityNodeInfo n = nodeAt(idx);
        if (n == null) return false;
        AccessibilityNodeInfo t = n;
        for (int i = 0; i < 4 && t != null; i++) {
            if (t.isEditable()) {
                if (setNodeText(t, text)) return true;
                try { t.performAction(AccessibilityNodeInfo.ACTION_FOCUS); } catch (Throwable x) { }
                if (setNodeText(t, text)) return true;
            }
            try { t = t.getParent(); } catch (Throwable x) { t = null; }
        }
        if (clickIndex(idx)) {
            sleep(400);
            AccessibilityNodeInfo f = null;
            try { f = findFocus(AccessibilityNodeInfo.FOCUS_INPUT); } catch (Throwable x) { }
            if (f != null && setNodeText(f, text)) return true;
        }
        return false;
    }

    private boolean setNodeText(AccessibilityNodeInfo node, String text) {
        try {
            Bundle b = new Bundle();
            b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
        } catch (Throwable t) {
            return false;
        }
    }

    public synchronized boolean scrollDir(String dir) {
        boolean fwd = !("up".equalsIgnoreCase(dir) || "above".equalsIgnoreCase(dir));
        List<AccessibilityNodeInfo> cands = new ArrayList<AccessibilityNodeInfo>();
        synchronized (shown) { cands.addAll(shown); }
        for (int i = 0; i < cands.size(); i++) {
            AccessibilityNodeInfo n = cands.get(i);
            try {
                if (n.isScrollable()) {
                    int a = fwd ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD;
                    if (n.performAction(a)) return true;
                }
            } catch (Throwable t) { }
        }
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        if (fwd) swipe(w / 2, (int) (h * 0.72f), w / 2, (int) (h * 0.30f), 320);
        else swipe(w / 2, (int) (h * 0.30f), w / 2, (int) (h * 0.72f), 320);
        return true;
    }

    public boolean tap(int x, int y) {
        Path p = new Path();
        p.moveTo(x, y);
        GestureDescription.StrokeDescription s = new GestureDescription.StrokeDescription(p, 0, 60);
        return dispatchGesture(new GestureDescription.Builder().addStroke(s).build(), null, null);
    }

    public boolean swipe(int x1, int y1, int x2, int y2, int ms) {
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        GestureDescription.StrokeDescription s = new GestureDescription.StrokeDescription(p, 0, ms);
        return dispatchGesture(new GestureDescription.Builder().addStroke(s).build(), null, null);
    }

    public boolean global(int what) {
        return performGlobalAction(what);
    }

    private static String shortClass(CharSequence cn) {
        if (cn == null) return "View";
        String s = cn.toString();
        int i = s.lastIndexOf('.');
        return i >= 0 ? s.substring(i + 1) : s;
    }

    private static String str(CharSequence cs) { return cs == null ? "" : cs.toString().replace('\n', ' ').trim(); }

    private static void sleep(long ms) { try { Thread.sleep(ms); } catch (Throwable t) { } }
}
