package com.sosta.sky;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class Http {
    public static final String UA = "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36";

    public static String get(String url, String auth, String ua) {
        return req("GET", url, null, auth, ua, null);
    }

    public static String post(String url, String body, String auth, String ua, String ctype) {
        return req("POST", url, body, auth, ua, ctype == null ? "application/json" : ctype);
    }

    private static String req(String method, String url, String body, String auth, String ua, String ctype) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(45000);
            c.setRequestMethod(method);
            c.setRequestProperty("User-Agent", ua == null ? UA : ua);
            c.setRequestProperty("Accept-Language", "ar,en;q=0.8");
            if (auth != null) c.setRequestProperty("Authorization", auth);
            if (body != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", ctype);
                byte[] b = body.getBytes("UTF-8");
                c.setFixedLengthStreamingMode(b.length);
                OutputStream o = c.getOutputStream();
                o.write(b);
                o.flush();
                o.close();
            }
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String s = readAll(in);
            if (code >= 400) {
                String shortS = s == null ? "" : (s.length() > 300 ? s.substring(0, 300) : s);
                throw new RuntimeException("HTTP " + code + ": " + shortS);
            }
            return s;
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage() == null ? e.toString() : e.getMessage());
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }
}
