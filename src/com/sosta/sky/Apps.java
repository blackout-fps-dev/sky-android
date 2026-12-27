package com.sosta.sky;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.List;

public class Apps {
    public static final String[][] KNOWN = {
            {"whatsapp", "com.whatsapp"}, {"واتس", "com.whatsapp"}, {"واتساب", "com.whatsapp"}, {"وتس", "com.whatsapp"},
            {"youtube", "com.google.android.youtube"}, {"يوتيوب", "com.google.android.youtube"}, {"يوتيوب موسيقى", "com.google.android.apps.youtube.music"},
            {"facebook", "com.facebook.katana"}, {"فيسبوك", "com.facebook.katana"}, {"فيس", "com.facebook.katana"},
            {"instagram", "com.instagram.android"}, {"انستجرام", "com.instagram.android"}, {"انستا", "com.instagram.android"},
            {"telegram", "org.telegram.messenger"}, {"تليجرام", "org.telegram.messenger"}, {"تلجرام", "org.telegram.messenger"},
            {"chrome", "com.android.chrome"}, {"كروم", "com.android.chrome"}, {"المتصفح", "com.android.chrome"},
            {"settings", "com.android.settings"}, {"الاعدادات", "com.android.settings"}, {"اعدادات", "com.android.settings"},
            {"phone", "com.android.dialer"}, {"التليفون", "com.android.dialer"}, {"تليفون", "com.android.dialer"},
            {"messages", "com.google.android.apps.messaging"}, {"الرسايل", "com.google.android.apps.messaging"}, {"رسايل", "com.google.android.apps.messaging"},
            {"gmail", "com.google.android.gm"}, {"جيميل", "com.google.android.gm"},
            {"maps", "com.google.android.apps.maps"}, {"خرايط", "com.google.android.apps.maps"},
            {"camera", "com.android.camera"}, {"الكاميرا", "com.android.camera"}, {"كاميرا", "com.android.camera"},
            {"music", "com.google.android.apps.youtube.music"}, {"اغاني", "com.google.android.apps.youtube.music"}, {"موسيقى", "com.google.android.apps.youtube.music"}
    };

    public static String norm(String s) {
        if (s == null) return "";
        s = s.trim().toLowerCase();
        s = s.replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
             .replace("ة", "ه").replace("ى", "ي").replace("ـ", "");
        s = s.replace(" ", "");
        if (s.startsWith("ال") && s.length() > 3) s = s.substring(2);
        return s;
    }

    public static String findPackage(Context c, String name) {
        String q = norm(name);
        if (q.length() == 0) return null;
        for (int i = 0; i < KNOWN.length; i++) {
            if (norm(KNOWN[i][0]).equals(q)) return KNOWN[i][1];
        }
        PackageManager pm = c.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> all = pm.queryIntentActivities(i, 0);
        String partial = null;
        for (int k = 0; k < all.size(); k++) {
            ResolveInfo ri = all.get(k);
            String pkg = ri.activityInfo.packageName;
            String label = norm(ri.loadLabel(pm).toString());
            if (pkg.equalsIgnoreCase(name)) return pkg;
            if (label.equals(q)) return pkg;
            if (partial == null && q.length() > 2 && (label.contains(q) || q.contains(label))) partial = pkg;
        }
        return partial;
    }

    public static boolean open(Context c, String name) {
        String pkg = findPackage(c, name);
        if (pkg == null) return false;
        Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) return false;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { c.startActivity(i); return true; } catch (Throwable t) { return false; }
    }
}
