package com.floattranslate.app;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Free translation via the Google Translate web endpoint (no API key needed). */
public final class Translator {

    public interface Callback {
        void onResult(String translated, String detectedSourceCode);
        void onError(String message);
    }

    private static final ExecutorService EXEC = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void translate(final String text, final String source, final String target,
                                 final Callback cb) {
        EXEC.execute(() -> {
            try {
                String q = URLEncoder.encode(text, "UTF-8");
                String urlStr = "https://translate.googleapis.com/translate_a/single?client=gtx"
                        + "&sl=" + source + "&tl=" + target + "&dt=t&q=" + q;
                HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14)");
                conn.setConnectTimeout(12000);
                conn.setReadTimeout(12000);
                int code = conn.getResponseCode();
                if (code != 200) throw new Exception("Server returned " + code);

                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }

                JSONArray root = new JSONArray(sb.toString());
                JSONArray sentences = root.getJSONArray(0);
                StringBuilder out = new StringBuilder();
                for (int i = 0; i < sentences.length(); i++) {
                    JSONArray piece = sentences.getJSONArray(i);
                    if (!piece.isNull(0)) out.append(piece.getString(0));
                }
                String detected = root.length() > 2 && !root.isNull(2) ? root.getString(2) : source;
                final String result = out.toString();
                final String det = detected;
                MAIN.post(() -> cb.onResult(result, det));
            } catch (Exception e) {
                final String msg = e.getMessage() == null ? "Network error" : e.getMessage();
                MAIN.post(() -> cb.onError(msg));
            }
        });
    }

    private Translator() {}
}
