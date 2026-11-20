package de.baumann.browser.view;

import static android.content.ContentValues.TAG;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.WebBackForwardList;
import android.webkit.WebHistoryItem;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.PreferenceManager;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

import de.baumann.browser.R;
import de.baumann.browser.browser.AlbumController;
import de.baumann.browser.browser.BrowserController;
import de.baumann.browser.browser.List_standard;
import de.baumann.browser.browser.NinjaDownloadListener;
import de.baumann.browser.browser.NinjaWebChromeClient;
import de.baumann.browser.browser.NinjaWebViewClient;
import de.baumann.browser.browser.WebAppInterface;
import de.baumann.browser.database.FaviconHelper;
import de.baumann.browser.database.Record;
import de.baumann.browser.database.RecordAction;
import de.baumann.browser.unit.BrowserUnit;
import de.baumann.browser.unit.HelperUtils;

public class NinjaWebView extends WebView implements AlbumController  {

    public boolean fingerPrintProtection;
    public boolean history;
    public boolean adBlock;
    public boolean saveData;
    public boolean camera;
    private Context context;
    private boolean stopped;
    private AlbumController predecessor;
    private NinjaWebViewClient webViewClient;
    private NinjaWebChromeClient webChromeClient;
    private NinjaDownloadListener downloadListener;
    private static String profile;
    private List_standard listStandard;
    private Bitmap favicon;
    private static SharedPreferences sp;
    private boolean foreground;
    private static BrowserController browserController;
    private AdapterTabs adapterTabRecycling;
    private String currentAlbumTitle = "";
    private String currentAlbumUrl = "";


    public NinjaWebView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public NinjaWebView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public NinjaWebView(Context context) {
        super(context);
        sp = PreferenceManager.getDefaultSharedPreferences(context);
        String profile = sp.getString("profile", "standard");
        this.context = context;
        this.foreground = false;
        this.fingerPrintProtection = sp.getBoolean(profile + "_fingerPrintProtection", true);
        this.history = sp.getBoolean(profile + "_history", true);
        this.adBlock = sp.getBoolean(profile + "_adBlock", false);
        this.saveData = sp.getBoolean(profile + "_saveData", false);
        this.camera = sp.getBoolean(profile + "_camera", false);

        this.stopped = false;
        this.listStandard = new List_standard(this.context);
        this.webViewClient = new NinjaWebViewClient(this);
        this.webChromeClient = new NinjaWebChromeClient(this);
        this.downloadListener = new NinjaDownloadListener( this);

        initWebView();
    }

    public boolean isForeground() {
        return foreground;
    }

    public static BrowserController getBrowserController() {
        return browserController;
    }

    public void setBrowserController(BrowserController browserController) {
        NinjaWebView.browserController = browserController;
    }

    public void setAdapterTabRecycling(AdapterTabs adapterTabRecycling) {
        this.adapterTabRecycling = adapterTabRecycling;
    }

    @Override
    public String getAlbumTitle() {
        if (currentAlbumTitle != null && !currentAlbumTitle.isEmpty()) {
            return currentAlbumTitle;
        }
        return getTitle() != null ? getTitle() : "";
    }

    @Override
    public String getAlbumUrl() {
        if (currentAlbumUrl != null && !currentAlbumUrl.isEmpty()) {
            return currentAlbumUrl;
        }
        return getUrl() != null ? getUrl() : "";
    }

    private synchronized void initWebView() {
        setWebViewClient(webViewClient);
        setWebChromeClient(webChromeClient);
        setDownloadListener(downloadListener);
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    public synchronized void initPreferences(String url) {

        this.setRendererPriorityPolicy(RENDERER_PRIORITY_IMPORTANT, true);
        WebSettings webSettings = getSettings();
        webSettings.setDefaultTextEncodingName("utf-8");
        webSettings.setSafeBrowsingEnabled(true);
        webSettings.setSupportZoom(true);
        webSettings.setBuiltInZoomControls(true);
        webSettings.setDisplayZoomControls(false);

        setVerticalScrollBarEnabled(true);
        setHorizontalScrollBarEnabled(true);
        setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        setScrollbarFadingEnabled(false);

        webSettings.setSupportMultipleWindows(true);
        webSettings.setAllowFileAccess(true);
        webSettings.setTextZoom(Integer.parseInt(Objects.requireNonNull(sp.getString("sp_fontSize", "100"))));
        webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);

        profile = sp.getString("profile", "profileStandard");
        String profileOriginal = profile;

        if (listStandard.isWhite(url)) {
            profile = HelperUtils.domain(url);
        }

        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webSettings, sp.getBoolean(profile + "_night", true));
        }

        // 1. Standard Mobil-User-Agent holen
        String defaultAgent = WebSettings.getDefaultUserAgent(context);
        String mobileUserAgent = defaultAgent;
        // 2. Desktop-User-Agent DYNAMISCH generieren (Entfernt "Android" und "Mobile")// Dadurch bleibt die Chrome-Version immer auf dem neuesten Stand des Geräts!
        String desktopUserAgent = defaultAgent
                .replaceAll("Android.*? ;", "")
                .replaceAll("Android.*?;", "")
                .replace("Mobile Safari", "Safari")
                .replace("Version/[0-9.]+", "");
        // 3. Eigene User-Agents aus den Einstellungen laden
        String ownUserAgentMobile = sp.getString("sp_userAgent", "").trim();
        String ownUserAgentDesktop = sp.getString("sp_userAgent_desktop", "").trim();

        if (sp.getBoolean("userAgentSwitch", false) && !ownUserAgentMobile.isEmpty()) {
            mobileUserAgent = ownUserAgentMobile;
        }
        if (sp.getBoolean("userAgentSwitch_desktop", false) && !ownUserAgentDesktop.isEmpty()) {
            desktopUserAgent = ownUserAgentDesktop;
        }

        if (sp.getBoolean(profile + "_desktop", false)) {
            webSettings.setUserAgentString(desktopUserAgent);
            // Desktop-Ansicht erzwingen
            webSettings.setUseWideViewPort(true);
            webSettings.setLoadWithOverviewMode(true);
            // Zoom erlauben, damit der Nutzer die PC-Seite lesen kann
            webSettings.setSupportZoom(true);
            webSettings.setBuiltInZoomControls(true);
            webSettings.setDisplayZoomControls(false);
            this.setInitialScale(100);
        } else {
            webSettings.setUserAgentString(mobileUserAgent);
            // Normale Mobil-Ansicht
            webSettings.setUseWideViewPort(false);
            webSettings.setLoadWithOverviewMode(false);
            // Standard-Zoom für Mobilgeräte
            webSettings.setSupportZoom(true);
            webSettings.setBuiltInZoomControls(true);
            webSettings.setDisplayZoomControls(false);
            this.setInitialScale(0);
        }

        webSettings.setDomStorageEnabled(sp.getBoolean(profile + "_dom", true));
        webSettings.setMediaPlaybackRequiresUserGesture(sp.getBoolean(profile + "_saveData", true));
        webSettings.setBlockNetworkImage(!sp.getBoolean(profile + "_images", true));
        webSettings.setGeolocationEnabled(sp.getBoolean(profile + "_location", false));
        webSettings.setJavaScriptEnabled(sp.getBoolean(profile + "_javascript", true));
        webSettings.setJavaScriptCanOpenWindowsAutomatically(sp.getBoolean(profile + "_javascriptPopUp", false));

        fingerPrintProtection = sp.getBoolean(profile + "_fingerPrintProtection", false);
        history = sp.getBoolean(profile + "_saveHistory", true);
        adBlock = sp.getBoolean(profile + "_adBlock", true);
        saveData = sp.getBoolean(profile + "_saveData", true);
        camera = sp.getBoolean(profile + "_camera", true);

        try {
            CookieManager manager = CookieManager.getInstance();
            manager.setAcceptCookie(sp.getBoolean(profile + "_cookies", true));
            manager.setAcceptThirdPartyCookies(this, sp.getBoolean(profile + "_cookiesThirdParty", false));
            manager.getCookie(url);
        } catch (Exception e) {
            Log.i(TAG, "Error loading cookies: " + e);
        }
        this.addJavascriptInterface(new WebAppInterface(context), "AndroidInterface");
        profile = profileOriginal;
    }

    public void setProfileDefaultValues() {

        RecordAction action = new RecordAction(context);
        action.open(true);
        action.addBookmark(new Record("FOSS Browser - WIKI", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki", 0, 0));
        action.close();

        sp.edit()
                .putBoolean("profileStandard_saveData", true)
                .putBoolean("profileStandard_images", true)
                .putBoolean("profileStandard_adBlock", true)
                .putBoolean("profileStandard_trackingULS", false)
                .putBoolean("profileStandard_location", false)
                .putBoolean("profileStandard_fingerPrintProtection", false)
                .putBoolean("profileStandard_cookies", true)
                .putBoolean("profileStandard_cookiesThirdParty", false)
                .putBoolean("profileStandard_deny_cookie_banners", true)
                .putBoolean("profileStandard_javascript", true)
                .putBoolean("profileStandard_javascriptPopUp", false)
                .putBoolean("profileStandard_saveHistory", true)
                .putBoolean("profileStandard_camera", false)
                .putBoolean("profileStandard_microphone", false)
                .putBoolean("profileStandard_dom", true)
                .putBoolean("profileStandard_night", true)
                .putBoolean("profileStandard_desktop", false).apply();
    }

    public void setProfileChanged () {
        sp.edit()
                .putString("profile", "profileChanged")
                .putBoolean("profileChanged_saveData", sp.getBoolean( "profileStandard_saveData", true))
                .putBoolean("profileChanged_images", sp.getBoolean( "profileStandard_images", true))
                .putBoolean("profileChanged_adBlock", sp.getBoolean( "profileStandard_adBlock", true))
                .putBoolean("profileChanged_trackingULS", sp.getBoolean( "profileStandard_trackingULS", true))
                .putBoolean("profileChanged_location", sp.getBoolean( "profileStandard_location", false))
                .putBoolean("profileChanged_fingerPrintProtection", sp.getBoolean( "profileStandard_fingerPrintProtection", true))
                .putBoolean("profileChanged_cookies", sp.getBoolean( "_cookies", false))
                .putBoolean("profileChanged_cookiesThirdParty", sp.getBoolean( "profileStandard_cookiesThirdParty", false))
                .putBoolean("profileChanged_deny_cookie_banners", sp.getBoolean( "profileStandard_deny_cookie_banners", false))
                .putBoolean("profileChanged_javascript", sp.getBoolean( "profileStandard_javascript", true))
                .putBoolean("profileChanged_javascriptPopUp", sp.getBoolean( "profileStandard_javascriptPopUp", false))
                .putBoolean("profileChanged_saveHistory", sp.getBoolean( "profileStandard_saveHistory", true))
                .putBoolean("profileChanged_camera", sp.getBoolean( "profileStandard_camera", false))
                .putBoolean("profileChanged_microphone", sp.getBoolean( "profileStandard_microphone", false))
                .putBoolean("profileChanged_dom", sp.getBoolean( "profileStandard_dom", true))
                .putBoolean("profileChanged_night", sp.getBoolean( "profileStandard_night", true))
                .putBoolean("profileChanged_desktop", sp.getBoolean( "profileStandard_desktop", false)).apply();
    }

    public synchronized HashMap<String, String> getRequestHeaders() {
        HashMap<String, String> requestHeaders = new HashMap<>();
        requestHeaders.put("DNT", "1");
        //  Server-side detection for GlobalPrivacyControl
        requestHeaders.put("Sec-GPC", "1");
        requestHeaders.put("X-Requested-With", "com.duckduckgo.mobile.android");
        requestHeaders.put("Referer", this.getUrl());
        profile = sp.getString("profile", "profileStandard");
        if (sp.getBoolean(profile + "_saveData", true)) requestHeaders.put("Save-Data", "on");
        return requestHeaders;
    }

    @Override
    public synchronized void stopLoading() {
        stopped = true;
        super.stopLoading();
    }

    @SuppressLint("ApplySharedPref")
    public synchronized void goBack() {
        WebBackForwardList mWebBackForwardList = this.copyBackForwardList();
        int currentIndex = mWebBackForwardList.getCurrentIndex();
        if (currentIndex > 0) {
            WebHistoryItem historyItem = mWebBackForwardList.getItemAtIndex(currentIndex - 1);
            if (historyItem != null) {
                String historyUrl = historyItem.getUrl();
                initPreferences(historyUrl);
                String currentUrl = this.getUrl();
                if (currentUrl != null && !Objects.equals(HelperUtils.domain(currentUrl), HelperUtils.domain(historyUrl))
                        && sp.getBoolean("sp_standard_always", true)) {
                    sp.edit().putString("profile", "profileStandard").commit();
                }
            }
        }
        super.goBack();
    }

    @Override
    public synchronized void reload() {
        stopped = false;
        this.initPreferences(this.getUrl());
        super.reload();
    }

    @Override
    public synchronized void loadUrl(@NonNull String url) {

        InputMethodManager imm = (InputMethodManager) this.context.getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(this.getWindowToken(), 0);

        if (url.contains(";jsessionid=")) {
            String tracking = url.substring(url.lastIndexOf(";"));
            url = url.replace(tracking, "");
        }

        String urlToLoad = BrowserUnit.redirectURL( this, sp, url);

        if (!Objects.equals(HelperUtils.domain(this.getUrl()), HelperUtils.domain(urlToLoad)) && sp.getBoolean("sp_standard_always", true)) {
            sp.edit().putString("profile", "profileStandard").apply();
        }

        favicon = null;
        stopped = false;

        listStandard = new List_standard(context);
        profile = sp.getString("profile", "profileStandard");
        if (listStandard.isWhite(url)) profile = HelperUtils.domain(urlToLoad);

        if (sp.getBoolean(profile + "_trackingULS", true) && urlToLoad.contains("?") && urlToLoad.contains("/")) {

            String lastIndex = urlToLoad.substring(urlToLoad.lastIndexOf("/"));
            String tracking = urlToLoad.substring(urlToLoad.lastIndexOf("?"));
            String urlClean = urlToLoad.replace(tracking, "");
            if (lastIndex.contains(tracking)) {

                stopLoading();
                String m = context.getString(R.string.dialog_tracking) + " \"" + tracking + "\"" + "?";

                if (m.length() > 150) {
                    m = m.substring(0, 150) + " [...]?\"";
                }

                MenuItem item_01 = new MenuItem(context.getString(R.string.app_ok), R.drawable.icon_check);
                MenuItem item_02 = new MenuItem( context.getString(R.string.app_no), R.drawable.icon_close);
                MenuItem item_03 = new MenuItem( context.getString(R.string.menu_edit), R.drawable.icon_edit);

                View dialogView = View.inflate(context, R.layout.dialog_menu, null);
                MaterialAlertDialogBuilder builderTrack = new MaterialAlertDialogBuilder(context);
                builderTrack.setPositiveButton(context.getString(R.string.app_cancel), (dialog, which) -> {
                    dialog.cancel();
                    loadUrl("about:blank");
                });
                builderTrack.setView(dialogView);

                final TextView overflowMessage = dialogView.findViewById(R.id.overflowMessage);
                overflowMessage.setText(m);
                overflowMessage.setVisibility(View.VISIBLE);

                AlertDialog dialogTrack = builderTrack.create();
                HelperUtils.setupCardView(HelperUtils.getActivity(context), dialogView, HelperUtils.domain(url), url,this, m, dialogTrack, true);
                Objects.requireNonNull(dialogTrack.getWindow()).setGravity(Gravity.BOTTOM);
                dialogTrack.show();
                dialogTrack.setCancelable(false);

                final List<MenuItem> gridList = new LinkedList<>();
                gridList.add(item_01);
                gridList.add(item_02);
                gridList.add(item_03);

                final AdapterMenu gridAdapter = new AdapterMenu(context, gridList, (item, position) -> {
                    switch (position) {
                        case 0:
                            dialogTrack.cancel();
                            initPreferences(BrowserUnit.queryWrapper(context, urlClean));
                            super.loadUrl(BrowserUnit.queryWrapper(context, urlClean), getRequestHeaders());
                            break;
                        case 1:
                            dialogTrack.cancel();
                            initPreferences(BrowserUnit.queryWrapper(context, urlToLoad));
                            super.loadUrl(BrowserUnit.queryWrapper(context, urlToLoad), getRequestHeaders());
                            break;
                        case 2:
                            dialogTrack.cancel();

                            View dialogEdit = View.inflate(context, R.layout.dialog_edit, null);
                            String u = context.getString(R.string.dialog_tracking) + " \"" + tracking + "\"" + "?";
                            if (u.length() > 150) {
                                u = u.substring(0, 150) + " [...]?\"";
                            }

                            TextInputLayout editBottomLayout = dialogEdit.findViewById(R.id.editBottomLayout);
                            TextInputLayout editTopLayout = dialogEdit.findViewById(R.id.editTopLayout);
                            editBottomLayout.setHint(context.getString(R.string.dialog_URL_hint));
                            editTopLayout.setVisibility(GONE);
                            EditText input = dialogEdit.findViewById(R.id.editBottom);
                            input.setText(urlToLoad);
                            HelperUtils.showSoftKeyboard(input);

                            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
                            builder.setPositiveButton(context.getString(R.string.app_ok), (dialog, which) -> {
                                dialog.dismiss();
                                String newValue = Objects.requireNonNull(input.getText()).toString();
                                initPreferences(BrowserUnit.queryWrapper(context, newValue));
                                super.loadUrl(BrowserUnit.queryWrapper(context, newValue), getRequestHeaders());
                            });
                            builder.setNegativeButton(context.getString(R.string.app_cancel), (dialog1, which) -> dialog1.cancel());
                            builder.setView(dialogEdit);
                            Dialog dialog = builder.create();
                            HelperUtils.setupCardView(HelperUtils.getActivity(context), dialogEdit, HelperUtils.domain(urlToLoad), urlToLoad, this, u, dialog, true);
                            Objects.requireNonNull(dialog.getWindow()).setGravity(Gravity.BOTTOM);
                            dialog.setCancelable(false);
                            dialog.show();
                            HelperUtils.showSoftKeyboard(input);
                            break;
                    }
                });

                HelperUtils.setupRecylerView(context, dialogView, gridAdapter);

            }

        } else if (url.startsWith("http://") && sp.getBoolean("http_dialog", true)) {

            stopLoading();

            MenuItem item_01 = new MenuItem("https://", R.drawable.icon_secure);
            MenuItem item_02 = new MenuItem( "http://", R.drawable.icon_unsecure);
            MenuItem item_03 = new MenuItem( context.getString(R.string.app_never), R.drawable.icon_close);

            View dialogView = View.inflate(context, R.layout.dialog_menu, null);

            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
            builder.setPositiveButton(context.getString(R.string.app_cancel), (dialog, which) -> {
                dialog.cancel();
                loadUrl("about:blank");
            });
            builder.setView(dialogView);

            final TextView overflowMessage = dialogView.findViewById(R.id.overflowMessage);
            overflowMessage.setText(context.getString(R.string.toast_unsecured));
            overflowMessage.setVisibility(View.VISIBLE);

            String secure = url.replace("http://", "https://");
            String unSecure = url;

            AlertDialog dialog = builder.create();
            HelperUtils.setupCardView(HelperUtils.getActivity(context), dialogView, HelperUtils.domain(url), url, this, context.getString(R.string.toast_unsecured), dialog, true);
            Objects.requireNonNull(dialog.getWindow()).setGravity(Gravity.BOTTOM);
            dialog.show();
            dialog.setCancelable(false);

            final List<MenuItem> gridList = new LinkedList<>();
            gridList.add(item_01);
            gridList.add(item_02);
            gridList.add(item_03);

            final AdapterMenu gridAdapter = new AdapterMenu(context, gridList, (item, position) -> {
                switch (position) {
                    case 0:
                        dialog.cancel();
                        initPreferences(BrowserUnit.queryWrapper(context, secure));
                        super.loadUrl(BrowserUnit.queryWrapper(context, secure), getRequestHeaders());
                        break;
                    case 1:
                        dialog.cancel();
                        initPreferences(BrowserUnit.queryWrapper(context, unSecure));
                        super.loadUrl(BrowserUnit.queryWrapper(context, unSecure), getRequestHeaders());
                        break;
                    case 2:
                        dialog.cancel();
                        sp.edit().putBoolean("http_dialog", false).apply();
                        initPreferences(BrowserUnit.queryWrapper(context, unSecure));
                        super.loadUrl(BrowserUnit.queryWrapper(context, unSecure), getRequestHeaders());
                        break;
                }
            });

            HelperUtils.setupRecylerView(context, dialogView, gridAdapter);

        } else {
            initPreferences(BrowserUnit.queryWrapper(context, urlToLoad));
            super.loadUrl(BrowserUnit.queryWrapper(context, urlToLoad), getRequestHeaders());
        }
    }

    public void setAlbumTitle(String title, String url) {
        updateRecyclingMeta(title, url);
    }

    @Override
    public synchronized void activate() {
        requestFocus();
        foreground = true;
        if (adapterTabRecycling != null) {
            adapterTabRecycling.setActiveAlbum(this);
        }
    }

    @Override
    public synchronized void deactivate() {
        clearFocus();
        foreground = false;
    }

    public synchronized void updateTitle(int progress) {
        if (foreground && !stopped) browserController.updateProgress(progress);
        else if (foreground) browserController.updateProgress(BrowserUnit.LOADING_STOPPED);
    }

    public synchronized void updateTitle(String title, String url) {
        updateRecyclingMeta(title, url);
    }

    // Hilfsmethode, damit beide Update-Wege den neuen Adapter sauber füttern
    private void updateRecyclingMeta(String title, String url) {
        this.currentAlbumTitle = title;
        this.currentAlbumUrl = url;
        if (adapterTabRecycling != null) {
            adapterTabRecycling.updateAlbumMeta(this);
        }
        // NEU: Wenn dieser Tab gerade im Vordergrund ist, sofort die Omnibox aktualisieren
        if (foreground && browserController != null) {
            browserController.updateOmniBox();
        }
    }

    public void setFavicon(Bitmap favicon) {
        this.favicon = favicon;
        FaviconHelper faviconHelper = new FaviconHelper(context);
        RecordAction action = new RecordAction(context);
        action.open(false);
        action.close();
        faviconHelper.addFavicon(this.context, getUrl(), getFavicon());

        if (adapterTabRecycling != null) {
            adapterTabRecycling.updateAlbumFavicon(this);
        }
        // NEU: Live-Favicon auch sofort in der Omnibox anzeigen
        if (foreground && browserController != null) {
            browserController.updateOmniBox();
        }
    }

    public void resetFavicon() {
        this.favicon = null;
        if (adapterTabRecycling != null) {
            adapterTabRecycling.updateAlbumFavicon(this);
        }
        // NEU: Beim Start einer neuen Seite altes Favicon aus der Omnibox entfernen
        if (foreground && browserController != null) {
            browserController.updateOmniBox();
        }
    }


    @Override
    public synchronized void destroy() {
        stopLoading();
        onPause();
        clearHistory();
        setVisibility(GONE);
        removeAllViews();
        super.destroy();
    }

    public boolean isFingerPrintProtection() {
        return fingerPrintProtection;
    }

    public boolean isHistory() {
        return history;
    }

    public boolean isAdBlock() {
        return adBlock;
    }

    public boolean isSaveData() {
        return saveData;
    }

    public boolean isCamera() {
        return camera;
    }

    @Override
    public Bitmap getFavicon() {
        return favicon;
    }
    
    public static String getProfile() {
        return sp.getString("profile", "profileStandard");
    }

    public AlbumController getPredecessor() {
        return predecessor;
    }

    public void setPredecessor(AlbumController predecessor) {
        this.predecessor = predecessor;
    }
}