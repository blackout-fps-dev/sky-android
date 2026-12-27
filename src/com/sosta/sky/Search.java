package com.sosta.sky;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Search {

    public static String web(String q) {
        String out = tryEngine("https://lite.duckduckgo.com/lite/?q=", q, "result-link", "result-snippet");
        if (out == null || out.length() < 40) {
            out = tryEngine("https://html.duckduckgo.com/html/?q=", q, "result__a", "result__snippet");
        }
        if (out == null || out.length() < 40) return "";
        return out;
    }

    private static String tryEngine(String base, String q, String linkClass, String snipClass) {
        try {
            String url = base + URLEncoder.encode(q, "UTF-8");
            String html = Http.get(url, null, Http.UA);
            if (html == null) return null;
            List<String> titles = grab(html, "(?is)<a[^>]*class=\"[^\"]*" + linkClass + "[^\"]*\"[^>]*>(.*?)</a>");
            List<String> snips = grab(html, "(?is)<(?:td|a)[^>]*class=\"[^\"]*" + snipClass + "[^\"]*\"[^>]*>(.*?)</(?:td|a)>");
            if (titles.isEmpty()) return null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < titles.size() && i < 6; i++) {
                sb.append(i + 1).append(". ").append(titles.get(i));
                if (i < snips.size()) sb.append(" — ").append(Sky.clip(snips.get(i), 300));
                sb.append("\n");
            }
            return sb.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    private static List<String> grab(String html, String regex) {
        List<String> out = new ArrayList<String>();
        Pattern p = Pattern.compile(regex);
        Matcher m = p.matcher(html);
        while (m.find() && out.size() < 8) {
            String s = strip(m.group(1));
            if (s.length() > 0) out.add(s);
        }
        return out;
    }

    private static String strip(String s) {
        s = s.replaceAll("(?s)<[^>]+>", " ");
        s = s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#x27;", "'")
             .replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ");
        return s.replaceAll("\\s+", " ").trim();
    }
}
