package de.baumann.browser.browser;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Reads URL-only legacy sessions and persists a last-use timestamp for each tab. */
public final class TabSessionCodec {
    private TabSessionCodec() {}

    public static final class Entry {
        public final String url;
        public final long lastUsed;
        public Entry(String url, long lastUsed) { this.url = url; this.lastUsed = lastUsed; }
    }

    /** Use the tab's requested URL while its WebView has not yet committed a URL. */
    public static String preferredUrl(String currentUrl, String pendingUrl) {
        return currentUrl == null || currentUrl.isEmpty() ? pendingUrl : currentUrl;
    }

    public static List<Entry> decode(String raw, long now) {
        List<Entry> entries = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return entries;
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                Object item = array.opt(i);
                String url;
                long lastUsed;
                if (item instanceof JSONObject) {
                    JSONObject object = (JSONObject) item;
                    url = object.optString("url", "");
                    lastUsed = object.optLong("lastUsed", now);
                } else if (item instanceof String) {
                    url = (String) item;
                    lastUsed = now;
                } else continue;
                if (!url.isEmpty()) entries.add(new Entry(url, lastUsed > 0 ? lastUsed : now));
            }
        } catch (JSONException ignored) {
            for (String url : raw.split("‚‗‚")) if (!url.isEmpty()) entries.add(new Entry(url, now));
        }
        return entries;
    }

    public static String encode(List<Entry> entries) {
        JSONArray array = new JSONArray();
        for (Entry entry : entries) {
            try {
                JSONObject object = new JSONObject();
                object.put("url", entry.url);
                object.put("lastUsed", entry.lastUsed);
                array.put(object);
            } catch (JSONException error) {
                throw new IllegalStateException("Could not save tab session", error);
            }
        }
        return array.toString();
    }
}
