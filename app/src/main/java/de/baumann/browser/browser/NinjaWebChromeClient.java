package de.baumann.browser.browser;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Message;
import android.util.Log;
import android.view.View;
import android.webkit.ConsoleMessage;
import android.webkit.GeolocationPermissions;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import de.baumann.browser.R;
import de.baumann.browser.activity.BrowserActivity;
import de.baumann.browser.unit.BrowserUnit;
import de.baumann.browser.unit.HelperUtils;
import de.baumann.browser.view.CatToast;
import de.baumann.browser.view.NinjaWebView;

public class NinjaWebChromeClient extends WebChromeClient {

    private static final String TAG = "NinjaWebChromeClient";
    private final NinjaWebView ninjaWebView;
    private final BrowserActivity activity;

    public NinjaWebChromeClient(@NonNull NinjaWebView ninjaWebView) {
        super();
        this.ninjaWebView = ninjaWebView;
        Context context = ninjaWebView.getContext();
        this.activity = (context instanceof BrowserActivity) ? (BrowserActivity) context : null;
    }

    @Override
    public boolean onJsAlert(WebView view, String url, String message, final JsResult result) {
        new MaterialAlertDialogBuilder(ninjaWebView.getContext())
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> result.confirm())
                .show();
        return true;
    }

    @Override
    public boolean onJsConfirm(WebView view, String url, String message, final JsResult result) {
        new MaterialAlertDialogBuilder(ninjaWebView.getContext())
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> result.confirm())
                .setNegativeButton(android.R.string.cancel, (dialog, which) -> result.cancel())
                .show();
        return true;
    }

    @Override
    public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, final JsPromptResult result) {
        Context context = ninjaWebView.getContext();
        final EditText input = new EditText(context);
        input.setText(defaultValue);

        FrameLayout container = new FrameLayout(context);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        int margin = (int) (20 * context.getResources().getDisplayMetrics().density);
        params.setMargins(margin, 0, margin, 0);
        input.setLayoutParams(params);
        container.addView(input);

        new MaterialAlertDialogBuilder(context)
                .setTitle(message)
                .setView(container)
                .setCancelable(false)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> result.confirm(input.getText().toString()))
                .setNegativeButton(android.R.string.cancel, (dialog, which) -> result.cancel())
                .show();
        return true;
    }

    @Override
    public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
        if (consoleMessage != null && consoleMessage.message() != null
                && consoleMessage.message().contains("NotAllowedError: Write permission denied.")) {
            CatToast.show(ninjaWebView.getContext(), R.string.app_error_copy, 2);
            return true;
        }
        return false;
    }
    @Override
    public void onProgressChanged(WebView view, int progress) {
        super.onProgressChanged(view, progress);
        ninjaWebView.updateTitle(progress);

        String url = ninjaWebView.getUrl();
        if (url == null || url.isEmpty()) return;

        String rawTitle = ninjaWebView.getTitle();
        String newTitle = (rawTitle == null || rawTitle.isEmpty()) ? HelperUtils.domain(url) : rawTitle;

        // Nur aktualisieren, wenn sich Titel oder URL gegenüber dem letzten Stand wirklich geändert haben
        if (!newTitle.equals(ninjaWebView.getAlbumTitle()) || !url.equals(ninjaWebView.getAlbumUrl())) {
            ninjaWebView.updateTitle(newTitle, url);
        }
    }


    @Override
    public boolean onCreateWindow(WebView view, boolean dialog, boolean userGesture, Message resultMsg) {
        Context context = view.getContext();
        NinjaWebView newWebView = new NinjaWebView(context);
        view.addView(newWebView);

        WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
        transport.setWebView(newWebView);
        resultMsg.sendToTarget();

        newWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView popupView, WebResourceRequest request) {
                try {
                    BrowserUnit.intentURL(context, request.getUrl());
                } catch (Exception e) {
                    Log.i(TAG, "shouldOverrideUrlLoading Exception: " + e);
                    Intent intent = new Intent(Intent.ACTION_VIEW, request.getUrl());
                    context.startActivity(Intent.createChooser(intent, request.getUrl().toString()));
                } finally {
                    // Temporäre WebView wieder entfernen und zerstören (verhindert Memory-Leaks)
                    view.removeView(popupView);
                    popupView.destroy();
                }
                return true;
            }

            @Override
            public boolean onRenderProcessGone(WebView popupView, RenderProcessGoneDetail detail) {
                view.removeView(popupView);
                popupView.destroy();
                return true;
            }
        });
        return true;
    }

    @Override
    public void onShowCustomView(View view, CustomViewCallback callback) {
        if (NinjaWebView.getBrowserController() != null) {
            NinjaWebView.getBrowserController().onShowCustomView(view, callback);
        }
        super.onShowCustomView(view, callback);
    }

    @Override
    public void onHideCustomView() {
        if (NinjaWebView.getBrowserController() != null) {
            NinjaWebView.getBrowserController().onHideCustomView();
        }
        super.onHideCustomView();
    }

    @Override
    public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, FileChooserParams fileChooserParams) {
        if (NinjaWebView.getBrowserController() != null) {
            NinjaWebView.getBrowserController().showFileChooser(filePathCallback);
            return true;
        }
        return false;
    }

    @Override
    public void onPermissionRequest(final PermissionRequest request) {
        List<String> resources = Arrays.asList(request.getResources());

        // 1. DRM-Prüfung
        if (resources.contains(PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID)) {
            SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(ninjaWebView.getContext());
            String profile = sp.getString("profile", "profileStandard");

            if (sp.getBoolean(profile + "_drm", true)) {
                request.grant(new String[]{PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID});
            } else {
                request.deny();
            }
            return;
        }

        if (activity == null) {
            request.deny();
            return;
        }

        // 2. Kamera und Mikrofon
        final boolean needsCamera = resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE);
        final boolean needsMicrophone = resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE);

        if (needsCamera && needsMicrophone) {
            activity.requestCameraPermission(isCameraGranted -> activity.requestMicrophonePermission(isMicGranted -> {
                ArrayList<String> granted = new ArrayList<>();
                if (isCameraGranted) granted.add(PermissionRequest.RESOURCE_VIDEO_CAPTURE);
                if (isMicGranted) granted.add(PermissionRequest.RESOURCE_AUDIO_CAPTURE);

                if (!granted.isEmpty()) {
                    request.grant(granted.toArray(new String[0]));
                } else {
                    request.deny();
                }
            }));
        } else if (needsCamera) {
            activity.requestCameraPermission(isGranted -> {
                if (isGranted) request.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                else request.deny();
            });
        } else if (needsMicrophone) {
            activity.requestMicrophonePermission(isGranted -> {
                if (isGranted) request.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
                else request.deny();
            });
        } else {
            // Unbekannte Anfragen immer sauber ablehnen, damit die Seite nicht hängt
            request.deny();
        }
    }

    @Override
    public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
        if (activity != null) {
            activity.requestLocationPermission(isGranted -> callback.invoke(origin, isGranted, false));
        } else {
            callback.invoke(origin, false, false);
        }
    }

    @Override
    public void onReceivedIcon(WebView view, Bitmap icon) {
        ninjaWebView.setFavicon(icon);
        super.onReceivedIcon(view, icon);
    }
}
