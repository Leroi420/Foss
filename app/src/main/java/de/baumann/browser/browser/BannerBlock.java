package de.baumann.browser.browser;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public final class BannerBlock {

    private static final String TAG = "BannerBlock";
    private static final String FILE_NAME = "banners.txt";
    private static final String RULES_URL = "https://githubusercontent.com";
    private static final int BUFFER_SIZE = 8192;
    private static final long ONE_DAY_MS = 24 * 60 * 60 * 1000L;
    private static final long THREE_DAYS_MS = 3 * ONE_DAY_MS;

    private static volatile String configString = "";
    private static final AtomicBoolean isLoading = new AtomicBoolean();
    private static final AtomicBoolean isDownloading = new AtomicBoolean();
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    private BannerBlock() {}

    public static void init(Context context) {
        Context appContext = context.getApplicationContext();
        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(appContext);

        boolean isEnabled = false;
        for (Map.Entry<String, ?> entry : sp.getAll().entrySet()) {
            if (entry.getKey().endsWith("_deny_cookie_banners") && Boolean.TRUE.equals(entry.getValue())) {
                isEnabled = true;
                break;
            }
        }

        if (!isEnabled) {
            configString = "";
            return;
        }

        long now = System.currentTimeMillis();
        long lastCheckTime = sp.getLong("banner_last_check_time", 0);

        if (now - lastCheckTime >= ONE_DAY_MS) {
            File file = new File(appContext.getFilesDir(), FILE_NAME);
            boolean shouldDownload = !file.exists()
                    || (now - file.lastModified() > THREE_DAYS_MS && sp.getBoolean("profileStandard_adBlock", true));

            if (shouldDownload) {
                downloadBanners(appContext);
                sp.edit().putLong("banner_last_check_time", now).apply();
            }
        }

        if (configString.isEmpty()) {
            loadHosts(appContext);
        }
    }

    private static void loadHosts(final Context appContext) {
        if (!isLoading.compareAndSet(false, true)) return;

        executor.execute(() -> {
            try {
                File file = new File(appContext.getFilesDir(), FILE_NAME);
                if (!file.exists()) return;

                byte[] fileBytes = Files.readAllBytes(file.toPath());
                String jsonDataString = new String(fileBytes, StandardCharsets.UTF_8);
                JSONArray data = new JSONObject(jsonDataString).getJSONArray("data");
                configString = data.toString();
                Log.d(TAG, "Cookie banner rules loaded successfully.");
            } catch (Exception e) {
                Log.e(TAG, "Error loading banner hosts", e);
            } finally {
                isLoading.set(false);
            }
        });
    }

    public static void downloadBanners(final Context appContext) {
        if (!isDownloading.compareAndSet(false, true)) return;

        executor.execute(() -> {
            try {
                Log.d(TAG, "Downloading Mozilla cookie banner rules...");
                URLConnection ucon = new URL(RULES_URL).openConnection();
                ucon.setConnectTimeout(10000);
                ucon.setReadTimeout(5000);

                File bannerFile = new File(appContext.getFilesDir(), FILE_NAME);
                try (InputStream is = ucon.getInputStream();
                     BufferedInputStream inStream = new BufferedInputStream(is, BUFFER_SIZE);
                     FileOutputStream outStream = new FileOutputStream(bannerFile)) {
                    byte[] buff = new byte[BUFFER_SIZE];
                    int len;
                    while ((len = inStream.read(buff)) != -1) {
                        outStream.write(buff, 0, len);
                    }
                    outStream.flush();
                }
                loadHosts(appContext);
                Log.i(TAG, "Mozilla cookie banner rules updated on storage.");
            } catch (Exception e) {
                Log.w(TAG, "Error updating Mozilla cookie banner rules", e);
            } finally {
                isDownloading.set(false);
            }
        });
    }

    private static String getBaseJsLogic() {
        return "var config = JSON.parse(" + JSONObject.quote(configString) + ");\n" +
                "var curDom = window.location.hostname;\n" +
                "var match = (item) => !item.domains || item.domains.length === 0 || item.domains.some(d => curDom.endsWith('.' + d) || curDom === d);\n";
    }

    public static String getBannerBlockScriptPageStarted() {
        if (configString == null || configString.isEmpty()) return null;
        return getBaseJsLogic() +
                "config.forEach(item => {\n" +
                "    if (match(item) && item.cookies && Array.isArray(item.cookies.optOut)) {\n" +
                "        item.cookies.optOut.forEach(c => document.cookie = c.name + '=' + c.value + '; path=/; domain=' + curDom);\n" +
                "    }\n" +
                "});";
    }

    public static String getBannerBlockScriptPageFinished() {
        if (configString == null || configString.isEmpty()) return null;
        return getBaseJsLogic() +
                "for (var i = 0; i < config.length; i++) {\n" +
                "    var item = config[i];\n" +
                "    if (match(item) && item.click && item.click.presence && item.click.optOut) {\n" +
                "        if (document.querySelectorAll(item.click.presence).length > 0) {\n" +
                "            setTimeout(() => document.querySelectorAll(item.click.optOut).forEach(el => el.click()), 300);\n" +
                "            break;\n" +
                "        }\n" +
                "    }\n" +
                "}";
    }
}