package de.baumann.browser.unit;

import org.json.JSONArray;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;

/** Unauthenticated, bounded suggestion requests. Never reads WebView cookies. */
public final class GoogleSuggestions {
    private GoogleSuggestions() {}

    public static boolean shouldRequest(String input) {
        if (input == null) return false;
        String q = input.trim();
        return q.length() >= 2 && q.length() <= 200 && !q.contains("://")
                && !q.contains("/") && !q.contains("@")
                && !q.contains("?") && !q.contains("#") && !BrowserUnit.isURL(q);
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (java.io.UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }

    public static String requestUrl(String query) {
        return "https://suggestqueries.google.com/complete/search?client=firefox&q=" + encode(query);
    }

    public static String searchUrl(String query) {
        return "https://www.google.com/search?q=" + encode(query);
    }

    public static List<String> fetch(String query) {
        List<String> suggestions = new ArrayList<>();
        if (!shouldRequest(query)) return suggestions;
        HttpsURLConnection connection = null;
        try {
            connection = (HttpsURLConnection) new URL(requestUrl(query)).openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3000);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setRequestProperty("Cookie", "");
            if (connection.getResponseCode() != 200) return suggestions;
            try (InputStream in = connection.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[2048];
                int count;
                while ((count = in.read(buffer)) != -1) {
                    if (out.size() + count > 65536) return suggestions;
                    out.write(buffer, 0, count);
                }
                JSONArray response = new JSONArray(out.toString(StandardCharsets.UTF_8.name()));
                if (!query.equals(response.optString(0))) return suggestions;
                JSONArray items = response.optJSONArray(1);
                if (items == null) return suggestions;
                for (int i = 0; i < items.length() && suggestions.size() < 5; i++) {
                    String item = items.optString(i, "").trim();
                    if (!item.isEmpty() && item.length() <= 200) suggestions.add(item);
                }
            }
        } catch (Exception ignored) {
            // Search still works when suggestions are unavailable.
        } finally {
            if (connection != null) connection.disconnect();
        }
        return suggestions;
    }
}
