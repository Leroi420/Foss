package de.baumann.browser.browser;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Message;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.HttpAuthHandler;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SslErrorHandler;
import android.webkit.WebBackForwardList;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.io.ByteArrayInputStream;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import de.baumann.browser.R;
import de.baumann.browser.database.Record;
import de.baumann.browser.database.RecordAction;
import de.baumann.browser.database.RecordUnit;
import de.baumann.browser.unit.BrowserUnit;
import de.baumann.browser.unit.HelperUtils;
import de.baumann.browser.view.CatToast;
import de.baumann.browser.view.NinjaWebView;

public class NinjaWebViewClient extends WebViewClient {

    private final NinjaWebView ninjaWebView;
    private final Context context;
    private final SharedPreferences sp;
    private final AdBlock adBlock;

    private View errorLayout;
    private ImageView errorIcon;
    private TextView errorTitle;
    private TextView errorMessage;
    private TextView errorCode;
    private boolean hasError;

    public boolean hasError() {
        return hasError;
    }

    public View getErrorLayout() {
        return errorLayout;
    }

    public NinjaWebViewClient(@NonNull NinjaWebView ninjaWebView) {
        this.ninjaWebView = ninjaWebView;
        this.context = ninjaWebView.getContext();
        this.sp = PreferenceManager.getDefaultSharedPreferences(context);
        this.adBlock = new AdBlock(context);
    }

    @Override
    public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
        CatToast.show(context, context.getString(R.string.app_error) + ": " + detail, 2);
        view.reload();
        return true;
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public void onPageFinished(WebView view, String url) {
        super.onPageFinished(view, url);

        if (ninjaWebView.isForeground()) ninjaWebView.invalidate();
        else ninjaWebView.postInvalidate();

        CookieManager.getInstance().flush();
        sp.edit().putString("mCurrentUrl", url).apply();

        if (ninjaWebView.isSaveData()) {
            view.evaluateJavascript("document.querySelectorAll('video').forEach(v => v.pause());", null);
        }

        if (ninjaWebView.isHistory()) {
            RecordAction action = new RecordAction(context);
            action.open(true);
            String currentUrl = ninjaWebView.getUrl();
            if (action.checkUrl(currentUrl, RecordUnit.TABLE_HISTORY)) {
                action.deleteURL(currentUrl, RecordUnit.TABLE_HISTORY);
            }
            action.addHistory(new Record(ninjaWebView.getTitle(), currentUrl, System.currentTimeMillis(), 0));
            action.close();
        }

        String profile = NinjaWebView.getProfile();
        if (sp.getBoolean(profile + "_deny_cookie_banners", false)) {
            String script = BannerBlock.getBannerBlockScriptPageFinished();
            if (script != null) view.evaluateJavascript(script, null);
        }

        if (view != null) {
            android.webkit.WebSettings settings = view.getSettings();
            boolean wasJsEnabled = settings.getJavaScriptEnabled();

            if (!wasJsEnabled) {
                settings.setJavaScriptEnabled(true);
            }

            android.util.TypedValue bgValue = new android.util.TypedValue();
            android.util.TypedValue textValue = new android.util.TypedValue();

            // 1. Highlight-Farbe aus dem aktuellen Theme auslesen (zieht automatisch Day oder Night)
            view.getContext().getTheme().resolveAttribute(
                    android.R.attr.textColorHighlight,
                    bgValue,
                    true
            );

            // 2. Passende Schriftfarbe für den Kontrast auslesen
            view.getContext().getTheme().resolveAttribute(
                    com.google.android.material.R.attr.colorOnSurface,
                    textValue,
                    true
            );

            int bgColor = (bgValue.resourceId != 0)
                    ? androidx.core.content.ContextCompat.getColor(view.getContext(), bgValue.resourceId)
                    : bgValue.data;

            int textColor = (textValue.resourceId != 0)
                    ? androidx.core.content.ContextCompat.getColor(view.getContext(), textValue.resourceId)
                    : textValue.data;

            int r = android.graphics.Color.red(bgColor);
            int g = android.graphics.Color.green(bgColor);
            int b = android.graphics.Color.blue(bgColor);

            // Textmarkierung: Sattere 55 % Deckkraft
            String selectionRgba = String.format(java.util.Locale.US, "rgba(%d, %d, %d, 0.55)", r, g, b);

            // Link-Antippen (Tap-Highlight): Gut sichtbare 38 % Deckkraft
            String tapRgba = String.format(java.util.Locale.US, "rgba(%d, %d, %d, 0.38)", r, g, b);

            String textHex = String.format("#%06X", (0xFFFFFF & textColor));

            // 3. CSS für Textmarkierung UND Link-Antippen erstellen
            String css = "::selection { background-color: " + selectionRgba + " !important; color: " + textHex + " !important; } " +
                    "* { -webkit-tap-highlight-color: " + tapRgba + " !important; outline-color: " + tapRgba + " !important; }";

            String js = "(function() {" +
                    "  var style = document.getElementById('custom-selection-style');" +
                    "  if (!style) {" +
                    "    style = document.createElement('style');" +
                    "    style.id = 'custom-selection-style';" +
                    "    document.head.appendChild(style);" +
                    "  }" +
                    "  style.innerHTML = '" + css + "';" +
                    "})();";

            // 4. Einfügen und JS bei Bedarf direkt wieder deaktivieren
            view.postDelayed(() -> view.evaluateJavascript(js, value -> {
                if (!wasJsEnabled) {
                    settings.setJavaScriptEnabled(false);
                }
            }), wasJsEnabled ? 0 : 150);
        }

    }

    @Override
    public void onPageStarted(WebView view, String url, Bitmap favicon) {
        hideNativeErrorOverlay(view);

        // Workaround für Treiber-Abstürze bei DRM/MediaKeys auf bestimmten Medienportalen
        if (url != null && (url.contains("ntv.de") || url.contains("n-tv.de") || url.contains("rtl.de"))) {
            view.evaluateJavascript(
                    "delete window.MediaKeys; delete window.WebKitMediaKeys;" +
                            "if (navigator.requestMediaKeySystemAccess) { navigator.requestMediaKeySystemAccess = null; }",
                    null
            );
        }

        super.onPageStarted(view, url, favicon);
        ninjaWebView.resetFavicon();

        String profile = NinjaWebView.getProfile();
        if (sp.getBoolean(profile + "_deny_cookie_banners", false)) {
            String script = BannerBlock.getBannerBlockScriptPageStarted();
            if (script != null) view.evaluateJavascript(script, null);
        }

        if (ninjaWebView.isFingerPrintProtection()) {
            injectFingerprintProtection(view);
        }
    }

    @Override
    public void onLoadResource(WebView view, String url) {
        if (!ninjaWebView.isFingerPrintProtection()) return;

        if (view.getSettings().getUseWideViewPort() && view.getWidth() < 1300) {
            view.evaluateJavascript("document.querySelector('meta[name=\"viewport\"]')?.setAttribute('content', 'width=1200px');", null);
        }

        view.evaluateJavascript("""
                document.querySelectorAll('a[ping]').forEach(a => a.removeAttribute('ping'));
                const defineRO = (obj, prop, val) => {
                    try {
                        if (obj && (obj[prop] === undefined || obj[prop] === null)) {
                            Object.defineProperty(obj, prop, { value: val, writable: false, configurable: false });
                        } else if (obj) {
                            obj[prop] = val;
                        }
                    } catch (e) {}
                };
                defineRO(navigator, 'globalPrivacyControl', true);
                defineRO(navigator, 'doNotTrack', 1);
                defineRO(window, 'doNotTrack', 1);
                defineRO(navigator, 'msDoNotTrack', 1);
                """, null);
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        final Uri uri = request.getUrl();
        final String url = uri.toString();

        if (url.startsWith("http:") || url.startsWith("https:")) {
            String currentUrl = sp.getString("mCurrentUrl", "");
            if (url.equals(currentUrl) && sp.getBoolean("backPressed", false)) {
                WebBackForwardList list = view.copyBackForwardList();
                String historyUrl = (list.getCurrentIndex() > 0)
                        ? list.getItemAtIndex(list.getCurrentIndex() - 1).getUrl()
                        : "";
                view.loadUrl(historyUrl);
                sp.edit().putString("mCurrentUrl", "").putBoolean("backPressed", false).apply();
                return true;
            }
            // false lässt die WebView die normale HTTP/HTTPS-URL direkt einmalig selbst laden
            return false;
        }

        // Unsichere oder ungültige lokale file:// Weiterleitungen blockieren
        if (url.startsWith("file://")) {
            return true;
        }

        // Externe App-Links (z. B. mailto:, tel:, intent:) an Android übergeben
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            context.startActivity(Intent.createChooser(intent, url));
        } catch (Exception ignored) {
        }
        return true;
    }

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        if (ninjaWebView.isAdBlock() && adBlock.isAd(request.getUrl().toString())) {
            return new WebResourceResponse(
                    BrowserUnit.MIME_TYPE_TEXT_PLAIN,
                    BrowserUnit.URL_ENCODING,
                    new ByteArrayInputStream(new byte[0])
            );
        }
        return super.shouldInterceptRequest(view, request);
    }

    @Override
    public void onFormResubmission(WebView view, @NonNull final Message doNotResend, final Message resend) {
        View dialogView = View.inflate(context, R.layout.dialog_menu, null);
        AtomicBoolean isHandled = new AtomicBoolean(false);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(dialogView)
                .setPositiveButton(R.string.app_ok, (d, which) -> {
                    if (isHandled.compareAndSet(false, true)) {
                        resend.sendToTarget();
                    }
                })
                .setNegativeButton(R.string.app_cancel, (d, which) -> d.cancel())
                .setOnCancelListener(d -> {
                    if (isHandled.compareAndSet(false, true)) {
                        doNotResend.sendToTarget();
                    }
                })
                .create();

        String message = context.getString(R.string.dialog_content_resubmission);
        final TextView overflowMessage = dialogView.findViewById(R.id.overflowMessage);
        overflowMessage.setText(message);
        overflowMessage.setVisibility(View.VISIBLE);
        HelperUtils.setupCardView(HelperUtils.getActivity(context), dialogView, view.getTitle(), view.getUrl(), view, message, dialog, true);
        Objects.requireNonNull(dialog.getWindow()).setGravity(Gravity.BOTTOM);
        dialog.show();
    }
    @SuppressLint("WebViewClientOnReceivedSslError")
    @Override
    public void onReceivedSslError(WebView view, final SslErrorHandler handler, SslError error) {
        view.stopLoading();

        String reason = switch (error.getPrimaryError()) {
            case SslError.SSL_UNTRUSTED -> "Certificate authority is not trusted.";
            case SslError.SSL_EXPIRED -> "Certificate has expired.";
            case SslError.SSL_IDMISMATCH -> "Certificate hostname mismatch.";
            case SslError.SSL_NOTYETVALID -> "Certificate is not yet valid.";
            case SslError.SSL_DATE_INVALID -> "Certificate date is invalid.";
            default -> "Certificate is invalid.";
        };

        View dialogView = View.inflate(context, R.layout.dialog_menu, null);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(dialogView)
                .setPositiveButton(R.string.app_ok, (d, which) -> handler.proceed())
                .setNegativeButton(R.string.app_cancel, (d, which) -> d.cancel())
                .setOnCancelListener(d -> handler.cancel())
                .create();

        String url = error.getUrl() != null ? error.getUrl() : view.getUrl();
        String message = reason + " - " + context.getString(R.string.dialog_content_ssl_error);

        final TextView overflowMessage = dialogView.findViewById(R.id.overflowMessage);
        overflowMessage.setText(message);
        overflowMessage.setVisibility(View.VISIBLE);

        HelperUtils.setupCardView(HelperUtils.getActivity(context), dialogView, view.getTitle(), url, view, message, dialog, true);
        Objects.requireNonNull(dialog.getWindow()).setGravity(Gravity.BOTTOM);
        dialog.show();
    }

    @Override
    public void onReceivedHttpAuthRequest(WebView view, @NonNull final HttpAuthHandler handler, String host, String realm) {
        view.stopLoading();

        View dialogView = View.inflate(context, R.layout.dialog_edit, null);
        TextInputLayout userLayout = dialogView.findViewById(R.id.editTopLayout);
        TextInputLayout passLayout = dialogView.findViewById(R.id.editBottomLayout);
        EditText userInput = dialogView.findViewById(R.id.editTop);
        EditText passInput = dialogView.findViewById(R.id.editBottom);

        userLayout.setHint(context.getString(R.string.dialog_sign_in_username));
        passLayout.setHint(context.getString(R.string.dialog_sign_in_password));
        passInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(dialogView)
                .setPositiveButton(context.getString(R.string.app_ok), (d, w) -> {
                    String user = Objects.requireNonNull(userInput.getText()).toString().trim();
                    String pass = Objects.requireNonNull(passInput.getText()).toString().trim();
                    handler.proceed(user, pass);
                    d.dismiss();
                })
                .setNegativeButton(context.getString(R.string.app_cancel), (d, w) -> {
                    handler.cancel();
                    d.dismiss();
                })
                .create();

        dialog.setOnCancelListener(d -> handler.cancel());

        Activity activity = HelperUtils.getActivity(context);
        if (activity != null) {
            HelperUtils.setupCardView(activity, dialogView, ninjaWebView.getTitle(), ninjaWebView.getUrl(), ninjaWebView, null, dialog, true);
        }
        Objects.requireNonNull(dialog.getWindow()).setGravity(Gravity.BOTTOM);
        dialog.show();
    }

    // =========================================================================
    // Natives XML-Fehler-Overlay
    // =========================================================================

    @Override
    public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
        if (request == null || !request.isForMainFrame()) {
            super.onReceivedError(view, request, error);
            return;
        }

        String url = request.getUrl().toString();
        String desc = (error != null && error.getDescription() != null)
                ? error.getDescription().toString()
                : "ERR_UNKNOWN";

        showNativeErrorOverlay(view, url, desc);
    }

    private void showNativeErrorOverlay(WebView view, String url, String rawDescription) {
        hasError = true;

        if (!(view.getParent() instanceof ViewGroup parent)) return;

        if (errorLayout == null) {
            errorLayout = LayoutInflater.from(context).inflate(R.layout.layout_error, parent, false);
            errorIcon = errorLayout.findViewById(R.id.error_icon);
            errorMessage = errorLayout.findViewById(R.id.error_message);
            errorTitle = errorLayout.findViewById(R.id.error_title);
            errorCode = errorLayout.findViewById(R.id.error_code);
        }

        // Sicherstellen, dass errorLayout sauber im aktuellen Parent hängt (wichtig nach Tab-Wechseln)
        if (errorLayout.getParent() != parent) {
            if (errorLayout.getParent() instanceof ViewGroup oldParent) {
                oldParent.removeView(errorLayout);
            }
            parent.addView(errorLayout);
        }

        int[] catIcons = {
                R.drawable.icon_cat_happy,
                R.drawable.icon_cat_grumpy,
                R.drawable.icon_cat_surprised
        };

        boolean catMode = sp.getBoolean("cat_mode_enabled", false);
        int iconRes = catMode
                ? catIcons[java.util.concurrent.ThreadLocalRandom.current().nextInt(catIcons.length)]
                : R.drawable.icon_alert;

        errorIcon.setImageResource(iconRes);

        errorMessage.setText(url);

        String title = view.getTitle();
        String m = context.getString(R.string.app_error) + ": " + rawDescription;
        errorTitle.setText((title != null && !title.isEmpty()) ? title : context.getString(R.string.app_error));
        errorCode.setText(m);

        errorLayout.findViewById(R.id.error_retry_button).setOnClickListener(v -> {
            hideNativeErrorOverlay(view);
            view.loadUrl(url);
        });

        view.setVisibility(View.INVISIBLE);
        errorLayout.setVisibility(View.VISIBLE);
        errorLayout.bringToFront();
    }

    private void hideNativeErrorOverlay(WebView view) {
        hasError = false;

        if (errorLayout != null) {
            errorLayout.setVisibility(View.GONE);
            if (errorLayout.getParent() instanceof ViewGroup parent) {
                parent.removeView(errorLayout);
            }
        }
        // WebView IMMER wieder sichtbar schalten, damit sie nie unsichtbar hängen bleibt
        if (view.getVisibility() != View.VISIBLE) {
            view.setVisibility(View.VISIBLE);
        }
    }

    // =========================================================================
    // Fingerprinting-Schutz (WebRTC, Canvas, WebGL, Audio, Font, Navigator)
    // =========================================================================

    private void injectFingerprintProtection(WebView view) {
        // 1. WebRTC IP-Leak blockieren
        view.evaluateJavascript("""
                ['createOffer', 'createAnswer', 'setLocalDescription', 'setRemoteDescription'].forEach(m => {
                    if (window.webkitRTCPeerConnection) {
                        webkitRTCPeerConnection.prototype[m] = function() { return null; };
                    }
                });
                """, null);

        // 2. Canvas Fingerprinting (MPL 2.0 - ilGur)
        view.evaluateJavascript("""
                const toBlob = HTMLCanvasElement.prototype.toBlob;
                const toDataURL = HTMLCanvasElement.prototype.toDataURL;
                const getImageData = CanvasRenderingContext2D.prototype.getImageData;
                const noisify = function(canvas, context) {
                    if (!context) return;
                    const shift = {
                        r: Math.floor(Math.random() * 10) - 5,
                        g: Math.floor(Math.random() * 10) - 5,
                        b: Math.floor(Math.random() * 10) - 5,
                        a: Math.floor(Math.random() * 10) - 5
                    };
                    const { width, height } = canvas;
                    if (width && height) {
                        const imageData = getImageData.apply(context, [0, 0, width, height]);
                        for (let i = 0; i < imageData.data.length; i += 4) {
                            imageData.data[i] += shift.r;
                            imageData.data[i + 1] += shift.g;
                            imageData.data[i + 2] += shift.b;
                            imageData.data[i + 3] += shift.a;
                        }
                        window.top.postMessage("canvas-fingerprint-defender-alert", '*');
                        context.putImageData(imageData, 0, 0);
                    }
                };
                Object.defineProperty(HTMLCanvasElement.prototype, "toBlob", { value: function() { noisify(this, this.getContext("2d")); return toBlob.apply(this, arguments); } });
                Object.defineProperty(HTMLCanvasElement.prototype, "toDataURL", { value: function() { noisify(this, this.getContext("2d")); return toDataURL.apply(this, arguments); } });
                Object.defineProperty(CanvasRenderingContext2D.prototype, "getImageData", { value: function() { noisify(this.canvas, this); return getImageData.apply(this, arguments); } });
                """, null);

        // 3. WebGL Fingerprinting (MPL 2.0 - ilGur)
        view.evaluateJavascript("""
                const randItem = e => e[Math.floor(e.length * Math.random())];
                const randPow = p => randItem(p.map(x => Math.pow(2, x)));
                const spoofWebGL = target => {
                    if (!target) return;
                    const proto = target.prototype || target.__proto__;
                    const origBuffer = proto.bufferData;
                    proto.bufferData = function() {
                        if (arguments && arguments.length) {
                            const idx = Math.floor(Math.random() * arguments.length);
                            if (arguments[idx] !== undefined) arguments[idx] += 0.1 * Math.random() * arguments[idx];
                        }
                        window.top.postMessage("webgl-fingerprint-defender-alert", '*');
                        return origBuffer.apply(this, arguments);
                    };
                    const origParam = proto.getParameter;
                    proto.getParameter = function(p) {
                        window.top.postMessage("webgl-fingerprint-defender-alert", '*');
                        const map = {
                            3415: 0, 3414: 24, 36348: 30, 7936: "WebKit", 37445: "Google Inc.", 7937: "WebKit WebGL",
                            3379: randPow([14, 15]), 36347: randPow([12, 13]), 34076: randPow([14, 15]), 34024: randPow([14, 15]),
                            3386: new Int32Array([randPow([13, 14, 15]), randPow([13, 14, 15])]),
                            3413: randPow([1, 2, 3, 4]), 3412: randPow([1, 2, 3, 4]), 3411: randPow([1, 2, 3, 4]),
                            3410: randPow([1, 2, 3, 4]), 34047: randPow([1, 2, 3, 4]), 34930: randPow([1, 2, 3, 4]),
                            34921: randPow([1, 2, 3, 4]), 35660: randPow([1, 2, 3, 4]), 35661: randPow([4, 5, 6, 7, 8]),
                            36349: randPow([10, 11, 12, 13]),
                            33902: new Float32Array([1, randPow([0, 10, 11, 12, 13])]),
                            33901: new Float32Array([1, randPow([0, 10, 11, 12, 13])]),
                            37446: randItem(["Graphics", "HD Graphics", "Intel(R) HD Graphics"]),
                            7938: randItem(["WebGL 1.0", "WebGL 1.0 (OpenGL)", "WebGL 1.0 (OpenGL Chromium)"]),
                            35724: randItem(["WebGL", "WebGL GLSL", "WebGL GLSL ES", "WebGL GLSL ES (OpenGL Chromium)"])
                        };
                        return (p in map) ? map[p] : origParam.apply(this, arguments);
                    };
                };
                spoofWebGL(window.WebGLRenderingContext);
                spoofWebGL(window.WebGL2RenderingContext);
                """, null);

        // 4. AudioContext & Font Fingerprinting (MPL 2.0 - ilGur)
        view.evaluateJavascript("""
                let audioBuf = null;
                const spoofAudio = cls => {
                    if (!cls) return;
                    const orig = cls.prototype.getChannelData;
                    cls.prototype.getChannelData = function() {
                        const res = orig.apply(this, arguments);
                        if (audioBuf !== res) {
                            audioBuf = res;
                            for (let i = 0; i < res.length; i += 100) {
                                res[Math.floor(Math.random() * i)] += Math.random() * 0.0000001;
                            }
                        }
                        return res;
                    };
                };
                spoofAudio(window.AudioBuffer);
                const noiseFont = () => (Math.random() < 0.1 ? (Math.random() < 0.5 ? -1 : 1) : 0);
                ['offsetHeight', 'offsetWidth'].forEach(prop => {
                    const fn = prop === 'offsetHeight' ? r => r.height : r => r.width;
                    Object.defineProperty(HTMLElement.prototype, prop, {
                        get() {
                            const val = Math.floor(fn(this.getBoundingClientRect()));
                            return val ? val + noiseFont() : val;
                        }
                    });
                });
                """, null);

        // 5. Bildschirmauflösung & Hardware-Eigenschaften vereinheitlichen
        view.evaluateJavascript("""
                Object.defineProperty(window, 'devicePixelRatio', { value: 1 });
                [['width', 1000], ['availWidth', 1000], ['height', 900], ['availHeight', 900], ['colorDepth', 24]].forEach(([k, v]) => {
                    Object.defineProperty(window.screen, k, { value: v });
                });
                [['outerWidth', 1000], ['outerHeight', 900], ['innerWidth', 1000], ['innerHeight', 900]].forEach(([k, v]) => {
                    Object.defineProperty(window, k, { value: v });
                });
                const ram = Math.pow(2, Math.floor(Math.random() * 4));
                const hw = Math.pow(2, Math.floor(Math.random() * 4));
                Object.defineProperty(navigator, 'getBattery', { value: () => {} });
                Object.defineProperty(navigator, 'deviceMemory', { value: ram });
                Object.defineProperty(navigator, 'hardwareConcurrency', { value: hw });
                Object.defineProperty(navigator, 'connection', { value: null });
                Object.defineProperty(navigator, 'keyboard', { value: null });
                Object.defineProperty(navigator, 'sendBeacon', { value: null });
                """, null);

        if (!ninjaWebView.isCamera()) {
            view.evaluateJavascript("Object.defineProperty(navigator, 'mediaDevices', { value: null });", null);
        }
    }
}
