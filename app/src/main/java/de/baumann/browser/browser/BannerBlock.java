package de.baumann.browser.browser;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import de.baumann.browser.view.NinjaToast;

public class BannerBlock {
    private static final String TAG = "BannerBlock";
    private static final String FILE_NAME = "banners.txt";

    private static volatile String configString = "";
    private static volatile boolean isLoading = false;

    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public BannerBlock(Context context) {
        File file = new File(context.getFilesDir(), FILE_NAME);

        if (!file.exists()) {
            downloadBanners(context);
        } else {
            Calendar time = Calendar.getInstance();
            time.add(Calendar.DAY_OF_YEAR, -3);

            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(context);
            Date lastModified = new Date(file.lastModified());
            if (lastModified.before(time.getTime())) {
                if (sp.getBoolean("profileStandard_adBlock", true)) {
                    downloadBanners(context);
                }
            }
        }

        if (configString.isEmpty() && !isLoading) {
            loadHosts(context);
        }
    }

    private static void loadHosts(final Context context) {
        if (isLoading) return;
        isLoading = true;

        executor.execute(() -> {
            File file = new File(context.getFilesDir(), FILE_NAME);
            if (!file.exists()) {
                isLoading = false;
                return;
            }

            try {
                byte[] bytes = Files.readAllBytes(file.toPath());
                String jsonDataString = new String(bytes, StandardCharsets.UTF_8);

                JSONObject jsonData = new JSONObject(jsonDataString);
                JSONArray data = jsonData.getJSONArray("data");

                configString = data.toString().replaceAll("\\\\\"", "\\\\\\\\\"");
                Log.d(TAG, "Cookie banner rules loaded successfully.");
            } catch (IOException | JSONException e) {
                Log.e(TAG, "Error loading banner hosts", e);
            } finally {
                isLoading = false;
            }
        });
    }

    public static void downloadBanners(final Context context) {
        executor.execute(() -> {
            String hostURL = "https://githubusercontent.com";
            File bannerFile = new File(context.getFilesDir(), FILE_NAME);

            if (context instanceof Activity) {
                ((Activity) context).runOnUiThread(() -> NinjaToast.show(context, "Downloading cookie-banner-rules."));
            }

            try {
                Log.d(TAG, "Downloading Mozilla cookie banner rules...");
                URL url = new URL(hostURL);
                URLConnection ucon = url.openConnection();
                ucon.setConnectTimeout(10000);
                ucon.setReadTimeout(5000);

                try (InputStream is = ucon.getInputStream();
                     BufferedInputStream inStream = new BufferedInputStream(is, 1024 * 8);
                     FileOutputStream outStream = new FileOutputStream(bannerFile)) {

                    byte[] buff = new byte[1024 * 8];
                    int len;
                    while ((len = inStream.read(buff)) != -1) {
                        outStream.write(buff, 0, len);
                    }
                    outStream.flush();
                }

                loadHosts(context);
                Log.w(TAG, "Mozilla cookie banner rules updated on storage.");
            } catch (IOException e) {
                Log.w(TAG, "Error updating Mozilla cookie banner rules", e);
            }
        });
    }

    public static String getBannerBlockScriptPageStarted() {
        if (configString == null || configString.isEmpty()) return null;

        // JavaScript robuster aufgebaut (Prüfung auf Vorhandensein von item.cookies hinzugefügt)
        return "var configString = '" + configString + "';\n" +
                "var config = JSON.parse(configString);\n" +
                "var currentDomain = window.location.hostname;\n" +
                "function isSubdomain(subdomain, domain) {\n" +
                "    return subdomain.endsWith(\".\" + domain) || subdomain === domain;\n" +
                "}\n" +
                "for (var i = 0; i < config.length; i++) {\n" +
                "    var item = config[i];\n" +
                "    if (item.domains && item.domains.some(domain => isSubdomain(currentDomain, domain))) {\n" +
                "          if (item.cookies && item.cookies.optOut) {\n" +
                "              var optOutCookies = item.cookies.optOut;\n" +
                "              if (Array.isArray(optOutCookies) && optOutCookies.length > 0) {\n" +
                "                  for (var k = 0; k < optOutCookies.length; k++) { \n" +
                "                      var cookie = optOutCookies[k];\n" +
                "                      document.cookie = cookie.name + \"=\" + cookie.value + \"; path=/; domain=\" + currentDomain;\n" +
                "                  }\n" +
                "              }\n" +
                "          }\n" +
                "    }\n" +
                "}";
    }

    public static String getBannerBlockScriptPageFinished() {
        if (configString == null || configString.isEmpty()) return null;

        // Gefixt: "item.click"-Existenzprüfung hinzugefügt, um JavaScript-Crashs zu vermeiden
        return "var configString = '" + configString + "';\n" +
                "var config = JSON.parse(configString);\n" +
                "var currentDomain = window.location.hostname;\n" +
                "function isSubdomain(subdomain, domain) {\n" +
                "    return subdomain.endsWith(\".\" + domain) || subdomain === domain;\n" +
                "}\n" +
                "for (var i = 0; i < config.length; i++) {\n" +
                "    var item = config[i];\n" +
                "    if (item.domains && (item.domains.length === 0 || item.domains.some(domain => isSubdomain(currentDomain, domain)))) {\n" +
                "       if (item.click && item.click.presence && item.click.optOut) { \n" +
                "           var presenceElements = document.querySelectorAll(item.click.presence);\n" +
                "           if (presenceElements.length > 0) {\n" +
                "               setTimeout(function () {\n" +
                "                   var optOutElements = document.querySelectorAll(item.click.optOut);\n" +
                "                   for (var j = 0; j < optOutElements.length; j++) {\n" +
                "                       optOutElements[j].click();\n" +
                "                   }\n" +
                "               }, 300);\n" +
                "              break;\n" + // Stoppt die Schleife, sobald ein passendes Element geklickt wird
                "           }\n" +
                "       }\n" +
                "    }\n" +
                "}";
    }
}