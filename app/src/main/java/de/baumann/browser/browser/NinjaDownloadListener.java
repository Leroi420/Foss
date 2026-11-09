package de.baumann.browser.browser;


import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.URLUtil;
import android.webkit.WebView;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import de.baumann.browser.R;
import de.baumann.browser.unit.BrowserUnit;
import de.baumann.browser.unit.HelperUtils;
import de.baumann.browser.view.NinjaToast;
import de.baumann.browser.view.NinjaWebView;

public class NinjaDownloadListener implements DownloadListener {
    private final WebView webView;

    public NinjaDownloadListener(WebView webView) {
        super();
        this.webView = webView;
    }

    private static String prepareInitialFilename(WebView webView, String url, String customName, String mimeType) {
        if (customName != null && !customName.isEmpty()) return customName;
        // Lokale Erzeugung für Blobs und Data-URIs mit Zeitstempel
        if (url != null && (url.startsWith("blob:") || url.startsWith("data:"))) {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String domain = webView != null ? HelperUtils.domain(webView.getUrl()) : "download";
            String ext = mimeType != null && mimeType.contains("pdf") ? "pdf" :
                    mimeType != null && mimeType.contains("image/png") ? "png" :
                    mimeType != null && mimeType.contains("image/jpeg") ? "jpg" : "bin";
            return domain + "_" + timestamp + "." + ext;
        }
        // Standard-Erkennung für reguläre HTTP/HTTPS Web-Links
        String guessed = URLUtil.guessFileName(url, null, mimeType);
        if (guessed.contains("?")) guessed = guessed.substring(0, guessed.indexOf("?"));
        if (guessed.contains("#")) guessed = guessed.substring(0, guessed.indexOf("#"));
        return guessed;
    }
    // Erforderliche Interface-Methode vollständig implementiert
    @Override
    public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimeType, long contentLength) {
        Context context = webView.getContext();
        if (context instanceof Activity) {
            saveAs((Activity) context, webView, url, null, mimeType);
        } else {
            Log.e("FOSS Browser", "Context is not an Activity, cannot show saveAs dialog.");
        }
    }

    @SuppressLint("SetTextI18n")
    public static void saveAs(final Activity activity, final WebView webView, final String url, final String name, final String mimeType) {
        if (url == null) return;

        try {
            BrowserController browserController = NinjaWebView.getBrowserController();
            assert browserController != null;

            String filename = prepareInitialFilename(webView, url, name, mimeType);
            String prefix = filename;
            String extension = ".bin";

            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity);
            View dialogView = View.inflate(activity, R.layout.dialog_edit, null);

            EditText editTop = dialogView.findViewById(R.id.editTop);
            EditText editBottom = dialogView.findViewById(R.id.editBottom);
            ((TextInputLayout) dialogView.findViewById(R.id.editBottomLayout)).setHint(activity.getString(R.string.dialog_extension_hint));
            ((TextInputLayout) dialogView.findViewById(R.id.editTopLayout)).setHint(activity.getString(R.string.dialog_title_hint));

            int dotIndex = filename.lastIndexOf(".");
            if (dotIndex > 0 && dotIndex < filename.length() - 1) {
                prefix = filename.substring(0, dotIndex);
                extension = filename.substring(dotIndex);
            }
            editTop.setText(prefix);
            editBottom.setText(extension.length() <= 8 ? extension : ".bin");

            builder.setPositiveButton(activity.getString(R.string.app_ok), (dialog, which) -> {
                String title = editTop.getText().toString().trim();
                String extInput = editBottom.getText().toString().trim();
                if (!extInput.isEmpty() && !extInput.startsWith(".")) extInput = "." + extInput;

                final String finalFileName = title + extInput;
                if (title.isEmpty() || extInput.isEmpty() || extInput.equals(".")) {
                    NinjaToast.show(activity, activity.getString(R.string.toast_input_empty));
                    return;
                }
                // VERARBEITUNG NACH DEM OK-KLICK
                if (url.startsWith("blob:")) {
                    if (webView == null) return;
                    // 1. Signal im Interface zurücksetzen (Entwarnung auf false)
                    WebAppInterface.isScriptRunning = false;
                    // 2. Das JavaScript: Meldet sich SOFORT im ersten Schritt bei Java an
                    String jsCode = "javascript:(function() {" +
                            "   try {" +
                            "       if (window.AndroidInterface) window.AndroidInterface.registerScriptStarted();" + // Sofortiges Lebenszeichen
                            "       fetch('" + url + "').then(r => r.blob()).then(b => {" +
                            "           var reader = new FileReader();" +
                            "           reader.onloadend = () => {" +
                            "               if (window.AndroidInterface) window.AndroidInterface.processBlobSaveAs(reader.result, '" + mimeType + "', '" + finalFileName + "');" +
                            "           };" +
                            "           reader.readAsDataURL(b);" +
                            "       });" +
                            "   } catch (err) { console.error(err); }" +
                            "})();";

                    activity.runOnUiThread(() -> webView.evaluateJavascript(jsCode, null));
                    // 3. DER ERSEHNTE CATCH-BLOCK (Verschlankter Timer-Check)
                    webView.postDelayed(() -> {
                        // Wenn das Skript nicht angesprungen ist (z.B. weil das Interface fehlte oder abgestürzt ist)
                        if (!WebAppInterface.isScriptRunning) {
                            Snackbar snackbar = Snackbar.make(webView, R.string.hint_blob, Snackbar.LENGTH_SHORT);
                            HelperUtils.makeSnackbarRound(snackbar);
                            snackbar.setAction(activity.getString(R.string.app_ok), v -> {
                                Uri webpage = Uri.parse(webView.getUrl());
                                BrowserUnit.intentURL(activity, webpage);
                            });
                            snackbar.show();
                        }
                    }, 150);
                } else if (url.startsWith("data:")) {
                    saveBytesToMediaStore(activity, webView, url, finalFileName, mimeType);
                } else {
                    try {
                        DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                        r.addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url));
                        r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                        r.setTitle(finalFileName);
                        String cleanExt = extInput.length() > 1 ? extInput.substring(1).toLowerCase() : "";
                        r.setMimeType(android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(cleanExt));
                        r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, finalFileName);
                        DownloadManager m = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
                        if (m != null) m.enqueue(r);
                    } catch (Exception e) {
                        Log.e("FOSS Browser", "DownloadManager Error: " + e);
                    }
                }
            });
            builder.setNegativeButton(activity.getString(R.string.app_cancel), (dialog1, which) -> dialog1.cancel());
            builder.setView(dialogView);
            AlertDialog dialog = builder.create();
            HelperUtils.setupCardView(activity, dialogView, filename, url, webView, activity.getString(R.string.menu_save_as), dialog, true);
            HelperUtils.setupDialog(activity, dialog);
            dialog.show();
        } catch (Exception e) {
            Log.e("FOSS Browser", "SaveAs Error: " + e);
        }
    }
    // 3. UNIVERSELLE SCHREIBMETHODE: Verarbeitet Bytes asynchron und zeigt die fertige Snackbar an
    public static void saveBytesToMediaStore(Context context, WebView webView, String dataUrl, String savedFileName, String mimeType) {
        new Thread(() -> {
            try {
                DataURIParser parser = new DataURIParser(dataUrl);
                byte[] decodedBytes = parser.getImagedata();
                if (decodedBytes == null || decodedBytes.length == 0) return;

                android.content.ContentValues values = new android.content.ContentValues();
                values.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, savedFileName);
                values.put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mimeType != null ? mimeType : "application/octet-stream");
                values.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                android.content.ContentResolver resolver = context.getContentResolver();
                android.net.Uri uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);

                if (uri != null) {
                    try (java.io.OutputStream os = resolver.openOutputStream(uri)) {
                        if (os != null) {
                            os.write(decodedBytes);
                            os.flush();
                        }
                    }
                }

                if (webView != null) {
                    webView.post(() -> {
                        String text = context.getString(R.string.app_done) + ". " + context.getString(R.string.menu_download) + "?";
                        NinjaToast.show(context, text);
                    });
                }
            } catch (Exception e) {
                Log.e("FOSS Browser", "Write Error: " + e);
            }
        }).start();
    }

    public static class DataURIParser {
        private final byte[] imagedata;

        public DataURIParser(String url) {
            if (url == null || !url.startsWith("data:")) {
                this.imagedata = new byte[0];
                return;
            }
            int commaIndex = url.indexOf(",");
            String data = (commaIndex != -1) ? url.substring(commaIndex + 1) : "";
            byte[] decodedBytes;
            try {
                if (url.contains(";base64")) {
                    decodedBytes = Base64.decode(data, Base64.DEFAULT);
                } else {
                    decodedBytes = android.net.Uri.decode(data).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                }
            } catch (Exception e) {
                decodedBytes = new byte[0];
            }
            this.imagedata = decodedBytes;
        }
        public byte[] getImagedata() {
            return imagedata;
        }
    }
}