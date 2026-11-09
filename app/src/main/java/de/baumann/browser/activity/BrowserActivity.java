package de.baumann.browser.activity;

import static android.content.ContentValues.TAG;
import static android.os.Build.VERSION.SDK_INT;
import static android.view.View.GONE;
import static android.view.View.INVISIBLE;
import static android.view.View.VISIBLE;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import android.Manifest;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.app.DownloadManager;
import android.app.NotificationManager;
import android.app.SearchManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;

import android.util.Log;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.ValueCallback;
import android.webkit.WebBackForwardList;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.widget.NestedScrollView;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.webkit.WebViewFeature;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.badge.BadgeUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import de.baumann.browser.R;
import de.baumann.browser.browser.AdBlock;
import de.baumann.browser.browser.AlbumController;
import de.baumann.browser.browser.BannerBlock;
import de.baumann.browser.browser.BrowserContainer;
import de.baumann.browser.browser.BrowserController;
import de.baumann.browser.browser.List_standard;
import de.baumann.browser.browser.NinjaDownloadListener;
import de.baumann.browser.database.FaviconHelper;
import de.baumann.browser.database.Record;
import de.baumann.browser.database.RecordAction;
import de.baumann.browser.unit.CustomItemsUtils;
import de.baumann.browser.unit.HelperUtils;
import de.baumann.browser.view.CustomRedirectsDialog;
import de.baumann.browser.unit.BrowserUnit;
import de.baumann.browser.unit.DeleteUtils;
import de.baumann.browser.unit.PermissionCallback;
import de.baumann.browser.unit.PermissionUtils;
import de.baumann.browser.unit.RecordUnit;
import de.baumann.browser.view.AdapterCustomList;
import de.baumann.browser.view.AdapterMenu;
import de.baumann.browser.view.AdapterSearch;
import de.baumann.browser.view.AdapterGrid;
import de.baumann.browser.view.GridItem;
import de.baumann.browser.view.MenuItem;
import de.baumann.browser.view.NinjaToast;
import de.baumann.browser.view.NinjaWebView;
import de.baumann.browser.view.AdapterRecord;
import de.baumann.browser.view.SwipeTouchListener;
import de.baumann.browser.view.WebsiteInfoDialog;

public class BrowserActivity extends AppCompatActivity implements BrowserController {

    // ==========================================
    // UI VIEWS & LAYOUTS
    // ==========================================
    private LinearLayout appBar;
    private LinearLayout appBar_buttons;
    private TextView appBar_title;
    private View contentView;
    private View customView;
    private FrameLayout contentFrame;
    private FrameLayout fullscreenHolder;
    private LinearLayout tab_container;
    private BottomNavigationView bottom_navigation;
    private CircularProgressIndicator progressBar;

    // Listen & Adapter
    private ListView listView;
    private ListView list_search;
    private AdapterRecord adapter;
    private AdapterSearch adapterSearch;

    // Eingabefelder (Suche)
    private TextInputEditText search_input;
    private EditText searchOnSiteInput;
    private RelativeLayout searchOnSiteLayout;

    // Tasten (Buttons) & Zubehör
    private ImageButton fab_overview;
    private FloatingActionButton fab_menu;
    private BadgeDrawable badgeDrawable;

    // Multimedia
    private VideoView videoView;

    // Dialoge
    private AlertDialog dialogOverview;
    private AlertDialog dialog_overflow;
    private AlertDialog dialogSearch;
    private AlertDialog dialogCustomSearches;
    private View dialogViewSearch;

    // ==========================================
    // ANWENDUNGS-KONTROLLE & SYSTEM (CORE)
    // ==========================================
    private Activity activity;
    private SharedPreferences sp;
    private List_standard listStandard;
    private AlbumController currentAlbumController = null;
    private String overViewTab;

    private long newIcon;
    private long filterBy;
    private boolean filter;

    @SuppressLint("StaticFieldLeak")
    private static Context context;

    @SuppressLint("StaticFieldLeak")
    private static NinjaWebView ninjaWebView;

    public static Context getAppContext() {
        return context;
    }

    // ==========================================
    // BERECHTIGUNGEN (PERMISSIONS)
    // ==========================================
    private PermissionCallback activeCallback;

    private final ActivityResultLauncher<String> locationLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), isGranted -> handleSystemResult(isGranted, "Standort"));

    private final ActivityResultLauncher<String> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), isGranted -> handleSystemResult(isGranted, "Kamera"));

    private final ActivityResultLauncher<String> microphoneLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), isGranted -> handleSystemResult(isGranted, "Mikrofon"));

    // Universelle Hilfsmethode, um den Code der 3 Einzelmethoden drastisch zu verkürzen
    private void checkAndRequestPermission(String profileKey, PermissionUtils.PermissionType type, ActivityResultLauncher<String> launcher, PermissionCallback callback) {
        if (sp.getBoolean(NinjaWebView.getProfile() + profileKey, false)) {
            if (PermissionUtils.hasPermission(this, type)) {
                callback.onPermissionResult(true);
            } else {
                this.activeCallback = callback;
                launcher.launch(PermissionUtils.getManifestString(type));
            }
        }
    }

    public void requestLocationPermission(PermissionCallback callback) {
        checkAndRequestPermission("_location", PermissionUtils.PermissionType.LOCATION, locationLauncher, callback);
    }

    public void requestCameraPermission(PermissionCallback callback) {
        checkAndRequestPermission("_camera", PermissionUtils.PermissionType.CAMERA, cameraLauncher, callback);
    }

    public void requestMicrophonePermission(PermissionCallback callback) {
        checkAndRequestPermission("_microphone", PermissionUtils.PermissionType.MICROPHONE, microphoneLauncher, callback);
    }

    private void handleSystemResult(boolean isGranted, String name) {
        if (activeCallback != null) {
            activeCallback.onPermissionResult(isGranted);
            activeCallback = null;
        }
        if (!isGranted) {
            Toast.makeText(this, name + ": " + getString(R.string.app_permission), Toast.LENGTH_SHORT).show();
        }
    }

    // ==========================================
    // FILE CHOOSER & FOTO-DATEIEN
    // ==========================================
    private ValueCallback<Uri[]> filePathCallback; // Unverändert gelassen, falls extern genutzt
    private ValueCallback<Uri[]> mFilePathCallback;
    private Uri cameraPhotoUri;
    private File currentPhotoFile;
    private ActivityResultLauncher<String> requestCameraPermissionLauncher;

    private final ActivityResultLauncher<Intent> fileChooserLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (mFilePathCallback == null) return;
                Uri[] results = null;
                if (result.getResultCode() == Activity.RESULT_OK && cameraPhotoUri != null) {
                    if (currentPhotoFile != null && currentPhotoFile.exists() && currentPhotoFile.length() > 0) {
                        results = new Uri[]{cameraPhotoUri};
                    }
                }
                if (results == null && result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    if (data.getData() != null) {
                        results = new Uri[]{data.getData()};
                    } else if (data.getClipData() != null) {
                        int count = data.getClipData().getItemCount();
                        results = new Uri[count];
                        for (int i = 0; i < count; i++) {
                            results[i] = data.getClipData().getItemAt(i).getUri();
                        }
                    }
                }
                mFilePathCallback.onReceiveValue(results != null ? results : new Uri[0]);
                mFilePathCallback = null;
                currentPhotoFile = null;
            }
    );

    // ==========================================
    // EIGENE HILFSKLASSEN & METHODEN
    // ==========================================
    private AlbumController nextAlbumController(boolean next) {
        if (BrowserContainer.size() <= 1) return currentAlbumController;
        List<AlbumController> list = BrowserContainer.list();
        int index = list.indexOf(currentAlbumController);
        if (next) {
            index = (index + 1) % list.size();
        } else {
            index = (index - 1 < 0) ? list.size() - 1 : index - 1;
        }
        return list.get(index);
    }

    private class VideoCompletionListener implements MediaPlayer.OnCompletionListener, MediaPlayer.OnErrorListener {
        @Override
        public boolean onError(MediaPlayer mp, int what, int extra) {
            return false;
        }
        @Override
        public void onCompletion(MediaPlayer mp) {
            onHideCustomView();
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Basis-Initialisierungen & Themes
        activity = BrowserActivity.this;
        context = BrowserActivity.this;
        sp = PreferenceManager.getDefaultSharedPreferences(context);

        new BannerBlock(context);
        new AdBlock(context);
        HelperUtils.initTheme(activity);

        // 2. SharedPreferences Konfiguration & Flags
        if (sp.getBoolean("sp_screenOn", false)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        // Zuerst prüfen, ob das Profil zurückgesetzt werden muss
        if (sp.getBoolean("sp_standard_restart", false)) {
            sp.edit().putString("profile", "profileStandard").apply();
        }

        // Standard-Werte für diesen App-Start setzen
        sp.edit()
                .putInt("restart_changed", 0)
                .putBoolean("pdf_create", false)
                .putBoolean("show_overview", true)
                .putString("openBackground_dialog", "show")
                .apply();

        // Start-Tab festlegen
        switch (sp.getString("start_tab", "3")) {
            case "4" -> overViewTab = getString(R.string.album_title_history);
            case "5" -> overViewTab = getString(R.string.album_title_tab);
            default  -> overViewTab = getString(R.string.album_title_bookmarks);
        }

        // 3. UI-Layout & Kantenloses Design (Edge-to-Edge)
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        contentFrame = findViewById(R.id.main_content);

        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        findViewById(R.id.main).setBackgroundColor(ContextCompat.getColor(context, com.google.android.material.R.color.design_default_color_on_secondary));

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int keyboardHeight = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            boolean isKeyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            int paddingBottom = isKeyboardVisible ? keyboardHeight : systemBars.bottom;
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, paddingBottom);
            return insets;
        });

        // 4. Launcher & Dialoge initialisieren
        requestCameraPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), this::startCustomFileChooser);

        // Dialog: Übersicht
        MaterialAlertDialogBuilder builderOverview = new MaterialAlertDialogBuilder(context);
        View dialogViewOverview = View.inflate(context, R.layout.dialog_overview, null);
        builderOverview.setView(dialogViewOverview);
        dialogOverview = builderOverview.create();
        bottom_navigation = dialogViewOverview.findViewById(R.id.bottom_navigation);
        tab_container = dialogViewOverview.findViewById(R.id.listTabs);
        HelperUtils.setupDialog(context, dialogOverview);
        dialogOverview.show();

        // Dialog: Suche
        MaterialAlertDialogBuilder builderSearch = new MaterialAlertDialogBuilder(context);
        dialogViewSearch = View.inflate(context, R.layout.dialog_search, null);
        builderSearch.setView(dialogViewSearch);
        dialogSearch = builderSearch.create();
        HelperUtils.setupDialog(context, dialogSearch);
        dialogSearch.show();

        // 5. Download Receiver (Hier ist dein stabiler Snackbar-Code!)
        BroadcastReceiver downloadReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String text = context.getString(R.string.app_done) + ". " + context.getString(R.string.menu_download) + "?";
                NinjaToast.show(context, text);
            }
        };

        int flag = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ? RECEIVER_EXPORTED : 0;
        registerReceiver(downloadReceiver, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), flag);

        // 6. Komponenten-Inits
        initOmniBox();
        initSearchOnSite();
        initOverview();
        hideSearch();

        // 7. Tabs aus den SharedPreferences wiederherstellen
        if (sp.getBoolean("sp_restoreTabs", false) || sp.getBoolean("sp_reloadTabs", false) || sp.getBoolean("restoreOnRestart", false)) {
            String saveDefaultProfile = sp.getString("profile", "profileStandard");
            String savedTabs = sp.getString("openTabs", "");

            if (!savedTabs.isEmpty()) {
                ArrayList<String> openTabs = new ArrayList<>(Arrays.asList(TextUtils.split(savedTabs, "‚‗‚")));
                for (int counter = 0; counter < openTabs.size(); counter++) {
                    addAlbum(getString(R.string.app_name), openTabs.get(counter), BrowserContainer.size() < 1);
                }
            }
            sp.edit()
                    .putString("profile", saveDefaultProfile)
                    .putBoolean("restoreOnRestart", false)
                    .apply();
        }

        // 8. Zurück-Taste (OnBackPressed) Handler für moderne Geräte
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Ruft deine exakte Logik auf modernen Geräten auf
                executeBackPressLogic();
            }
        });
    }

    // Hier lebt exakt deine Logik, zentral an einem Ort
    private void executeBackPressLogic() {
        if (fullscreenHolder != null || customView != null || videoView != null) {
            Log.v(TAG, "FOSS Browser in fullscreen mode");
        } else if (searchOnSiteLayout.getVisibility() == VISIBLE) {
            searchOnSiteInput.setText("");
            searchOnSiteLayout.setVisibility(GONE);
            appBar.setVisibility(VISIBLE);
        } else if (ninjaWebView.canGoBack()) {
            sp.edit().putBoolean("backPressed", true).apply();
            ninjaWebView.goBack();
        } else {
            removeAlbum(currentAlbumController);
        }
    }

    // Der universelle Fallback für alle Android-Versionen (inklusive Android 15),
    // falls der Dispatcher das Event mal nicht abfängt (z. B. durch WebView-Fokus)
    @SuppressLint("GestureBackNavigation")
    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent event) {
        if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == android.view.KeyEvent.ACTION_UP) {
                // Führe die Browser-Logik aus
                executeBackPressLogic();
                return true; // Dem System sagen: Event erfolgreich verarbeitet!
            }
            // Mitzählen/Konsumieren des DOWN-Events, damit das System nicht doppelt feuert
            return true;
        }
        // Bei allen anderen Tasten arbeitet das System ganz normal weiter
        return super.dispatchKeyEvent(event);
    }



    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (sp.getInt("restart_changed", 1) == 1) {
            triggerRebirth(context);
        }
        if (sp.getBoolean("pdf_create", false)) {
            sp.edit().putBoolean("pdf_create", false).apply();
            String text = getString(R.string.app_done) + ". " + getString(R.string.menu_download) +"?";
            NinjaToast.show(context, text);
        }
        Intent intent = getIntent();
        if (intent != null && intent.getAction() != null && !intent.getAction().isEmpty()) {
            dispatchIntent(intent);
            intent.setAction("");
            intent.setData(null);
        }
    }

    @Override
    public void onDestroy() {
        DeleteUtils.checkAndExecuteAutoDelete(getApplicationContext());
        NotificationManager notificationManager = (NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
        notificationManager.cancel(1);
        BrowserContainer.clear();
        if (!sp.getBoolean("sp_reloadTabs", false) || sp.getInt("restart_changed", 1) == 1) {
            sp.edit().putString("openTabs", "").apply();
        }
        super.onDestroy();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_MENU) {
            showOverflow(null, null, 0, ninjaWebView.getTitle(), ninjaWebView.getUrl(), null, null, 0);
        }
        return false;
    }

    @Override
    public synchronized void showAlbum(AlbumController controller) {
        if (controller == null) return;

        // 1. Tab-Status umschalten
        if (currentAlbumController != null) currentAlbumController.deactivate();
        currentAlbumController = controller;
        currentAlbumController.activate();

        View av = (View) controller;
        if (av.getBackground() != null) {
            contentFrame.setBackground(av.getBackground());
        }
        if (av.getParent() != null) {
            ((ViewGroup) av.getParent()).removeView(av);
        }

        // 2. Ansicht mit weicher Überblendung austauschen (falls mehrere Tabs offen sind)
        if (contentFrame.isLaidOut() && contentFrame.getChildCount() > 0 && BrowserContainer.size() > 1) {
            View oldView = contentFrame.getChildAt(0);
            oldView.animate()
                    .alpha(0f)
                    .setDuration(250)
                    .withEndAction(() -> contentFrame.removeView(oldView))
                    .start();

            av.setAlpha(0f);
            contentFrame.addView(av);
            av.animate().alpha(1f).setDuration(250).start();
        } else {
            // Sofortiger Austausch ohne Animation
            contentFrame.removeAllViews();
            contentFrame.addView(av);
            av.setAlpha(1f);
        }

        // 3. Adresszeile aktualisieren
        try { updateOmniBox(); } catch (Exception ignored) {}
    }

    @Override
    public synchronized void removeAlbum(final AlbumController controller) {
        // Fall A: Es ist nur noch ein einziger Tab offen
        if (BrowserContainer.size() <= 1) {
            if (!sp.getBoolean("sp_reopenLastTab", false)) {
                doubleTapsQuit();
            } else {
                String favoriteUrl = sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki");
                ninjaWebView.loadUrl(Objects.requireNonNull(favoriteUrl));
            }
            updateOmniBox();
            return;
        }

        // Fall B: Mehrere Tabs sind offen -> Bestätigungs-Dialog abwarten
        closeTabConfirmation(() -> {
            // Ermitteln, welcher Tab als nächstes in den Fokus rückt
            AlbumController predecessor = (controller == currentAlbumController)
                    ? ((NinjaWebView) controller).getPredecessor()
                    : currentAlbumController;

            tab_container.removeView(controller.getAlbumView());
            int index = BrowserContainer.indexOf(controller);
            BrowserContainer.remove(controller);

            // Vorgänger-Tab reaktivieren, falls er noch im Speicher existiert
            if (predecessor != null && BrowserContainer.indexOf(predecessor) != -1) {
                showAlbum(predecessor);
            } else {
                // Fallback: Den mathematisch nächsten Tab fokussieren
                if (index >= BrowserContainer.size()) index = BrowserContainer.size() - 1;
                showAlbum(BrowserContainer.get(index));
            }
        });

        updateOmniBox();
    }

    @Override
    public synchronized void updateProgress(int progress) {
        assert progressBar != null;
        if (ninjaWebView.isForeground()) {
            if (progress < 100) {
                progressBar.setVisibility(VISIBLE);
                progressBar.setProgressCompat(progress, true);
            } else {
                updateOmniBox();
            }
        }
    }

    @Override
    public void showFileChooser(ValueCallback<Uri[]> filePathCallback) {
        if (mFilePathCallback != null) {
            mFilePathCallback.onReceiveValue(null);
        }
        mFilePathCallback = filePathCallback;
        checkPermissionAndProceed();
    }
    private void checkPermissionAndProceed() {
        if (PermissionUtils.hasPermission(this, PermissionUtils.PermissionType.CAMERA)) {
            startCustomFileChooser(true);
        } else {
            String cameraPermission = PermissionUtils.getManifestString(PermissionUtils.PermissionType.CAMERA);
            requestCameraPermissionLauncher.launch(cameraPermission);
        }
    }
    private void startCustomFileChooser(boolean includeCamera) {
        Intent pickIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pickIntent.addCategory(Intent.CATEGORY_OPENABLE);
        pickIntent.setType("*/*");

        String[] mimeTypes = {"image/*", "video/*", "*/*"};
        pickIntent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        pickIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);

        Intent chooserIntent;
        if (includeCamera) {
            Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            setupCameraUri();
            if (cameraPhotoUri != null) {
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraPhotoUri);
                chooserIntent = Intent.createChooser(pickIntent, null);
                chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{takePictureIntent});
            } else {
                chooserIntent = Intent.createChooser(pickIntent, null);
            }
        } else {
            android.widget.Toast.makeText(this, "abgelehnt.", android.widget.Toast.LENGTH_LONG).show();
            chooserIntent = Intent.createChooser(pickIntent, null);
        }
        fileChooserLauncher.launch(chooserIntent);
    }
    private void setupCameraUri() {
        try {
            currentPhotoFile = createImageFile();
            cameraPhotoUri = FileProvider.getUriForFile(this, "de.baumann.browser.fileprovider", currentPhotoFile);
        } catch (IOException e) {
            Log.e("Upload", "Fehler beim Erstellen der Kamera-Datei", e);
            currentPhotoFile = null;
            cameraPhotoUri = null;
        }
    }
    private File createImageFile() throws IOException {
        String imageFileName = "JPEG_" + System.currentTimeMillis() + "_";
        File storageDir = getCacheDir();
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }
    @Override
    public void onShowCustomView(View view, WebChromeClient.CustomViewCallback callback) {
        if (view == null) return;
        if (customView != null && callback != null) {
            callback.onCustomViewHidden();
            return;
        }
        customView = view;
        fullscreenHolder = new FrameLayout(context);
        fullscreenHolder.addView(
                customView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                ));
        FrameLayout decorView = (FrameLayout) getWindow().getDecorView();
        decorView.addView(
                fullscreenHolder,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                ));
        customView.setKeepScreenOn(true);
        ((View) currentAlbumController).setVisibility(GONE);
        setCustomFullscreen(true);

        if (view instanceof FrameLayout) {
            if (((FrameLayout) view).getFocusedChild() instanceof VideoView) {
                videoView = (VideoView) ((FrameLayout) view).getFocusedChild();
                videoView.setOnErrorListener(new VideoCompletionListener());
                videoView.setOnCompletionListener(new VideoCompletionListener());
            }
        }
    }

    @Override
    public void onHideCustomView() {
        FrameLayout decorView = (FrameLayout) getWindow().getDecorView();
        decorView.removeView(fullscreenHolder);
        customView.setKeepScreenOn(false);
        ((View) currentAlbumController).setVisibility(VISIBLE);
        setCustomFullscreen(false);
        fullscreenHolder = null;
        customView = null;
        if (videoView != null) {
            videoView.setOnErrorListener(null);
            videoView.setOnCompletionListener(null);
            videoView = null; }
        contentFrame.requestFocus();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void initOverview() {
        listView = dialogOverview.findViewById(R.id.list_overView);

        AtomicInteger intPage = new AtomicInteger();
        // 1. Theme-Farben für Badges auslesen
        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorPrimaryInverse, typedValue, true);
        int color = typedValue.data;
        TypedValue typedValue2 = new TypedValue();
        context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorOnSurface, typedValue2, true);
        int color2 = typedValue2.data;
        // 2. Tab-Badge konfigurieren
        var pageZeroBadge = bottom_navigation.getOrCreateBadge(R.id.page_0);
        pageZeroBadge.setBackgroundColor(color);
        pageZeroBadge.setBadgeTextColor(color2);
        pageZeroBadge.setHorizontalOffset(0);
        pageZeroBadge.setVerticalOffset(0);

        if (BrowserContainer.size() > 1) {
            pageZeroBadge.setNumber(BrowserContainer.size());
        }
        // 3. Navigation-Listener für die Übersicht festlegen
        bottom_navigation.setOnItemSelectedListener(menuItem -> {

            View scrollDividerBottom = dialogOverview.findViewById(R.id.scrollDividerBottom);
            View scrollDividerTop = dialogOverview.findViewById(R.id.scrollDividerTop);
            NestedScrollView scrollViewTabs = dialogOverview.findViewById(R.id.scrollViewTabs);
            assert scrollDividerBottom != null;
            assert scrollDividerTop != null;
            assert scrollViewTabs != null;
            HelperUtils.setupDialogDividers(listView, scrollDividerTop, scrollDividerBottom);

            int itemId = menuItem.getItemId();

            // REITER A: Offene Tabs (Page 0)
            if (itemId == R.id.page_0) {
                fab_overview.setImageResource(R.drawable.icon_tab);
                overViewTab = getString(R.string.album_title_tab);
                intPage.set(R.id.page_0);
                listView.setVisibility(GONE);
                tab_container.setVisibility(VISIBLE);
                scrollDividerTop.setVisibility(GONE);
                scrollDividerBottom.setVisibility(GONE);
            }
            // REITER B: Lesezeichen (Page 2)
            else if (itemId == R.id.page_2) {
                RecordAction action = new RecordAction(context);
                try {
                    action.open(true);
                    boolean isBookmarked = action.checkUrl(ninjaWebView.getUrl(), RecordUnit.TABLE_BOOKMARK);
                    fab_overview.setImageResource(isBookmarked ? R.drawable.icon_bookmark_added : R.drawable.icon_bookmark);
                } catch (Exception e) {
                    Log.e(TAG, "Bookmark action error: " + e);
                } finally {
                    action.close();
                }
                overViewTab = getString(R.string.album_title_bookmarks);
                intPage.set(R.id.page_2);
                listView.setVisibility(VISIBLE);
                tab_container.setVisibility(GONE);

                action.open(false);
                List<Record> bookmarkList = action.listBookmark(activity, filter, filterBy);
                action.close();

                adapter = new AdapterRecord(context, bookmarkList);
                listView.setAdapter(adapter);
                adapter.notifyDataSetChanged();
                filter = false;
                listView.setOnItemClickListener((parent, view, position, id) -> {
                    ninjaWebView.loadUrl(bookmarkList.get(position).getUrl());
                    hideOverview();
                });

                listView.setOnItemLongClickListener((parent, view, position, id) -> {
                    showOverflow(dialogOverview, listView, 3, bookmarkList.get(position).getTitle(), bookmarkList.get(position).getUrl(), adapter, bookmarkList, position); // Korrigiert: getUrl() statt getURL()
                    return true;
                });

            }
            // REITER C: Verlauf / Chronik (Page 3)
            else if (itemId == R.id.page_3) {
                fab_overview.setImageResource(R.drawable.icon_history);
                overViewTab = getString(R.string.album_title_history);
                intPage.set(R.id.page_3);
                listView.setVisibility(VISIBLE);
                tab_container.setVisibility(GONE);

                RecordAction action = new RecordAction(context);
                action.open(false);
                List<Record> historyList = action.listHistory(context);
                action.close();
                //noinspection NullableProblems
                adapter = new AdapterRecord(context, historyList) {
                    @Override
                    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                        View v = super.getView(position, convertView, parent);
                        v.findViewById(R.id.dateView).setVisibility(VISIBLE);
                        return v;
                    }
                };
                listView.setAdapter(adapter);
                adapter.notifyDataSetChanged();
                listView.setOnItemClickListener((parent, view, position, id) -> {
                    ninjaWebView.loadUrl(historyList.get(position).getUrl());
                    hideOverview();
                });
                listView.setOnItemLongClickListener((parent, view, position, id) -> {
                    showOverflow(dialogOverview, listView, 4, historyList.get(position).getTitle(), historyList.get(position).getUrl(), adapter, historyList, position);
                    return true;
                });
            }
            // REITER D: Optionen-Menü (Page 4)
            else if (itemId == R.id.page_4) {
                PopupMenu popup = new PopupMenu(this, bottom_navigation.findViewById(R.id.page_2));
                popup.setForceShowIcon(true);
                popup.setOnDismissListener(menu -> setSelectedTab());

                int currentSelected = bottom_navigation.getSelectedItemId();
                if (currentSelected == R.id.page_0) popup.inflate(R.menu.menu_help);
                else if (currentSelected == R.id.page_2) popup.inflate(R.menu.menu_list_bookmark);
                else if (currentSelected == R.id.page_3) popup.inflate(R.menu.menu_list_history);

                popup.setOnMenuItemClickListener(item -> {
                    int id = item.getItemId();

                    if (id == R.id.menu_delete) {
                        Snackbar snackbarBottom = Snackbar.make(bottom_navigation, R.string.hint_database, Snackbar.LENGTH_SHORT);
                        HelperUtils.makeSnackbarRound(snackbarBottom);
                        snackbarBottom.setAction(context.getString(R.string.app_ok), v -> {
                            if (overViewTab.equals(getString(R.string.album_title_bookmarks))) {
                                BrowserUnit.clearBookmark(context);
                                bottom_navigation.setSelectedItemId(R.id.page_2);
                            } else if (overViewTab.equals(getString(R.string.album_title_history))) {
                                BrowserUnit.clearHistory(context);
                                bottom_navigation.setSelectedItemId(R.id.page_3);
                            }
                        });
                        snackbarBottom.show();
                    } else if (id == R.id.menu_sortName) {
                        sp.edit().putString("sort_bookmark", "title").putBoolean("sort_bookmarkDomain", false).apply();
                        bottom_navigation.setSelectedItemId(R.id.page_2);
                    } else if (id == R.id.menu_sortIcon) {
                        sp.edit().putString("sort_bookmark", "time").putBoolean("sort_bookmarkDomain", false).apply();
                        bottom_navigation.setSelectedItemId(R.id.page_2);
                    } else if (id == R.id.menu_sortDate) {
                        sp.edit().putBoolean("sort_historyDomain", false).apply();
                        bottom_navigation.setSelectedItemId(R.id.page_3);
                    } else if (id == R.id.menu_sortDomain) {
                        if (overViewTab.equals(getString(R.string.album_title_bookmarks))) {
                            sp.edit().putBoolean("sort_bookmarkDomain", true).apply();
                            bottom_navigation.setSelectedItemId(R.id.page_2);
                        } else if (overViewTab.equals(getString(R.string.album_title_history))) {
                            sp.edit().putBoolean("sort_historyDomain", true).apply();
                            bottom_navigation.setSelectedItemId(R.id.page_3);
                        }
                    } else if (id == R.id.menu_filter) {
                        showDialogFilter();
                    } else if (id == R.id.menu_help) {
                        Uri webpage = Uri.parse("https://codeberg.org");
                        BrowserUnit.intentURL(this, webpage);
                    }
                    return true;
                });
                popup.show();
            }
            return true;
        });
        // 4. Long-Click-Geste für das Lesezeichen-Icon konfigurieren
        View pageTwoView = bottom_navigation.findViewById(R.id.page_2);
        if (pageTwoView != null) {
            pageTwoView.setOnLongClickListener(v -> {
                showDialogFilter();
                return true;
            });
        }
        setSelectedTab();
    }

    // ==========================================
    // OMNIBOX ANIMATIONS-HILFSMETHODE
    // ==========================================
    private void animateAppBar(View appBar, View buttons, float translationY) {
        ObjectAnimator animAppBar = ObjectAnimator.ofFloat(appBar, View.TRANSLATION_Y, translationY);
        ObjectAnimator animButtons = ObjectAnimator.ofFloat(buttons, View.TRANSLATION_Y, translationY);
        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(animAppBar, animButtons);
        animatorSet.setDuration(250);
        animatorSet.start();
    }

    // ==========================================
    // OMNIBOX INITIALISIERUNG (TEIL 1 & 2)
    // ==========================================
    @SuppressLint({"ClickableViewAccessibility", "UnsafeOptInUsageError"})
    private void initOmniBox() {
        appBar = findViewById(R.id.appBar);
        appBar_title = findViewById(R.id.appBar_title);
        contentView = findViewById(android.R.id.content);
        appBar_buttons = findViewById(R.id.appBar_buttons);
        FloatingActionButton fab_showAppBar = findViewById(R.id.fab_showAppBar);

        fab_showAppBar.setOnClickListener(v1 -> {
            sp.edit().putBoolean("hideToolbar", false).apply();
            appBar.setVisibility(VISIBLE);
            animateAppBar(appBar, appBar_buttons, 0f);
            animateAppBar(searchOnSiteLayout, appBar_buttons, 0f);
        });

        fab_showAppBar.setOnLongClickListener(v -> {
            fab_showAppBar.setEnabled(false);
            fab_showAppBar.animate()
                    .alpha(0f).scaleX(0f).scaleY(0f)
                    .setDuration(250)
                    .withEndAction(() -> {
                        fab_showAppBar.setVisibility(INVISIBLE);

                        Runnable fadeInAction = () -> {
                            fab_showAppBar.setVisibility(View.VISIBLE);
                            fab_showAppBar.animate()
                                    .alpha(1f).scaleX(1f).scaleY(1f)
                                    .setDuration(250)
                                    .withEndAction(() -> fab_showAppBar.setEnabled(true))
                                    .start();
                        };

                        fab_showAppBar.postDelayed(fadeInAction, 5000);
                        fab_showAppBar.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                            @Override
                            public void onViewAttachedToWindow(@NonNull View v) {}
                            @Override
                            public void onViewDetachedFromWindow(@NonNull View v) {
                                fab_showAppBar.removeCallbacks(fadeInAction);
                                fab_showAppBar.removeOnAttachStateChangeListener(this);
                            }
                        });
                    })
                    .start();
            return true;
        });

        appBar.setOnClickListener(view -> {
            initSearch();
            sp.edit().putString("sp_search_customSearches", "").apply();
            search_input.setText(ninjaWebView.getUrl());
            dialogSearch.show();
            HelperUtils.showSoftKeyboard(search_input);
        });

        appBar.setOnLongClickListener(v -> {
            sp.edit().putBoolean("hideToolbar", true).apply();
            animateAppBar(appBar, appBar_buttons, 275f);
            animateAppBar(searchOnSiteLayout, appBar_buttons, 275f);
            return true;
        });

        fab_menu = findViewById(R.id.fab_menu);
        fab_menu.setOnClickListener(view -> showOverflow(null, null, 0, ninjaWebView.getTitle(), ninjaWebView.getUrl(), null, null, 0));
        fab_menu.setOnLongClickListener(view -> {
            performGesture("setting_gesture_tabButton", ninjaWebView.getUrl());
            return true;
        });

        fab_overview = findViewById(R.id.fab_overview);
        fab_overview.setOnClickListener(v -> showOverview());
        fab_overview.setOnLongClickListener(v -> {
            performGesture("setting_gesture_overViewButton", ninjaWebView.getUrl());
            return true;
        });

        list_search = dialogViewSearch.findViewById(R.id.list_search);
        progressBar = findViewById(R.id.menu_progress_bar);
        badgeDrawable = BadgeDrawable.create(context);

        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorPrimaryInverse, typedValue, true);
        badgeDrawable.setBackgroundColor(typedValue.data);
        context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorOnSurface, typedValue, true);
        badgeDrawable.setBadgeTextColor(typedValue.data);
        badgeDrawable.setHorizontalOffsetWithText(56);
        badgeDrawable.setVerticalOffset(56);

        fab_overview.setOnTouchListener(new SwipeTouchListener(context) {
            public void onSwipeTop() { performGesture("setting_gesture_tb_up", ninjaWebView.getUrl()); hideOverview(); }
            public void onSwipeBottom() { performGesture("setting_gesture_tb_down", ninjaWebView.getUrl()); hideOverview(); }
            public void onSwipeRight() { performGesture("setting_gesture_tb_right", ninjaWebView.getUrl()); hideOverview(); }
            public void onSwipeLeft() { performGesture("setting_gesture_tb_left", ninjaWebView.getUrl()); hideOverview(); }
        });

        fab_menu.setOnTouchListener(new SwipeTouchListener(context) {
            public void onSwipeTop() { performGesture("setting_gesture_nav_up", ninjaWebView.getUrl()); hideOverflow(); }
            public void onSwipeBottom() { performGesture("setting_gesture_nav_down", ninjaWebView.getUrl()); hideOverflow(); }
            public void onSwipeRight() { performGesture("setting_gesture_nav_right", ninjaWebView.getUrl()); hideOverflow(); }
            public void onSwipeLeft() { performGesture("setting_gesture_nav_left", ninjaWebView.getUrl()); hideOverflow(); }
        });

        TextInputLayout search_textField = dialogViewSearch.findViewById(R.id.search_textField);
        search_textField.setStartIconOnClickListener(v -> {
            if (Objects.requireNonNull(search_input.getText()).toString().isEmpty()) {
                hideSearch();
            } else {
                search_input.setText("");
            }
        });

        search_textField.setEndIconOnLongClickListener(v -> {
            String query = Objects.requireNonNull(search_input.getText()).toString().trim();
            if (!query.isEmpty() && !query.equals(ninjaWebView.getUrl())) {
                showDialogCustomSearches(query);
            } else {
                NinjaToast.show(this, R.string.toast_input_empty);
            }
            return false;
        });

        search_textField.setEndIconOnClickListener(v -> handleFinalSearch(Objects.requireNonNull(search_input.getText()).toString().trim()));

        search_input = dialogViewSearch.findViewById(R.id.search_input);
        search_input.setOnEditorActionListener((v, actionId, event) -> {
            handleFinalSearch(Objects.requireNonNull(search_input.getText()).toString().trim());
            return true;
        });

        context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorOnSurface, typedValue, true);
        ColorStateList colorActive = ColorStateList.valueOf(typedValue.data);
        ColorStateList colorInactive = ColorStateList.valueOf(Color.GRAY);

        search_input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s == null) return;
                ColorStateList tint = (!TextUtils.isEmpty(s)) ? colorActive : colorInactive;
                search_textField.setStartIconTintList(tint);
                search_textField.setEndIconTintList(tint);
                adapterSearch.getFilter().filter(s);
                sp.edit().putString("searchInput", s.toString()).apply();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    // ==========================================
    // FINALE SUCHABFRAGE AUSFÜHREN
    // ==========================================
    private void handleFinalSearch(String query) {
        if (!query.isEmpty() && !query.equals(ninjaWebView.getUrl())) {
            hideSearch();
            ninjaWebView.loadUrl(query);
        } else {
            NinjaToast.show(this, R.string.toast_input_empty);
        }
    }

    @SuppressLint({"UnsafeOptInUsageError"})
    public void updateOmniBox() {
        // 1. Sicheres Casting und Early Return
        if (!(currentAlbumController instanceof NinjaWebView)) return;
        ninjaWebView = (NinjaWebView) currentAlbumController;

        String url = ninjaWebView.getUrl();
        ninjaWebView.initPreferences(url);
        saveOpenedTabs();

        // 2. String-Vergleich umdrehen, um NPEs zu vermeiden
        if (getString(R.string.album_title_bookmarks).equals(overViewTab)) {
            // OPTIMIERUNGSHINWEIS: Dieser Block sollte idealerweise in einen Hintergrund-Thread (z.B. Executor oder Coroutine) ausgelagert werden.
            RecordAction action = new RecordAction(context);
            try {
                action.open(true);
                boolean isBookmarked = action.checkUrl(url, RecordUnit.TABLE_BOOKMARK);
                fab_overview.setImageResource(isBookmarked ? R.drawable.icon_bookmark_added : R.drawable.icon_bookmark);
            } catch (Exception e) {
                Log.e("BrowserActivity", "Bookmark-Check Error: " + e.getMessage());
            } finally {
                action.close();
            }
        }

        searchOnSiteLayout.setVisibility(GONE);
        appBar.setVisibility(VISIBLE);
        searchOnSiteInput.setText("");

        // 3. View-Referenzen einmalig außerhalb der Bedingung holen
        int tabCount = BrowserContainer.size();
        boolean showBadge = tabCount > 1;
        badgeDrawable.setVisible(showBadge);
        if (showBadge) {
            badgeDrawable.setNumber(tabCount);
        }
        BadgeUtils.attachBadgeDrawable(badgeDrawable, fab_overview);
        bottom_navigation.getOrCreateBadge(R.id.page_0).setNumber(tabCount);

        // 4. Strukturierter Null-Check für URL und Sichtbarkeit
        if (url != null && ninjaWebView.isForeground()) {
            setProfileIcon(fab_menu, url);
            String title = ninjaWebView.getTitle();
            appBar_title.setText(TextUtils.isEmpty(title) ? HelperUtils.domain(url) : title);
            TextView overflowURL = findViewById(R.id.appbar_URL);
            if (overflowURL != null) {
                overflowURL.setText(url);
                HelperUtils.setHighlightedText(context, overflowURL, HelperUtils.domain(url), url);
            }
            final Handler handler = new Handler(Looper.getMainLooper());
            handler.postDelayed(() -> {
                FaviconHelper.setFavicon(context, contentView, url, R.id.icon_start, R.drawable.icon_image_broken);
                progressBar.setVisibility(GONE);
            }, 250); // Hier endet das postDelayed mit der Zeitangabe
        }
    }

    public void reloadWebview () {
        ninjaWebView.reload();
    }

    private void initSearchOnSite () {
        searchOnSiteLayout = findViewById(R.id.searchOnSiteLayout);
        searchOnSiteInput = findViewById(R.id.searchOnSite_input);

        Button searchOnSite_buttonHide = findViewById(R.id.searchOnSite_buttonHide);
        searchOnSite_buttonHide.setOnClickListener(v -> {
            sp.edit().putBoolean("hideToolbar", true).apply();
            animateAppBar(appBar, appBar_buttons, 275f);
            animateAppBar(searchOnSiteLayout, appBar_buttons, 275f);
        });
        Button searchOnSite_buttonClose = findViewById(R.id.searchOnSite_buttonClose);
        TextInputLayout searchOnSite_textField  = findViewById(R.id.searchOnSite_textField);
        assert searchOnSite_textField != null;
        searchOnSite_buttonClose.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(searchOnSiteInput.getText())) searchOnSiteInput.setText("");
            else {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(searchOnSiteInput.getWindowToken(), 0);
                searchOnSiteLayout.setVisibility(GONE);
                appBar.setVisibility(VISIBLE);
            }
        });
        searchOnSite_textField.setStartIconOnClickListener(v -> ((NinjaWebView) currentAlbumController).findNext(false));
        searchOnSite_textField.setEndIconOnClickListener(v -> ((NinjaWebView) currentAlbumController).findNext(true));
        searchOnSiteInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override
            public void afterTextChanged(Editable s) { if (currentAlbumController != null) ((NinjaWebView) currentAlbumController).findAllAsync(s.toString()); }
        });
    }
    public void initSearch() {

        View scrollDividerBottom = dialogViewSearch.findViewById(R.id.scrollDividerBottom);
        View scrollDividerTop = dialogViewSearch.findViewById(R.id.scrollDividerTop);
        assert scrollDividerBottom != null;
        assert scrollDividerTop != null;
        HelperUtils.setupDialogDividers(list_search, scrollDividerTop, scrollDividerBottom);

        RecordAction action = new RecordAction(this);
        List<Record> list = action.listEntries(activity);
        adapterSearch = new AdapterSearch(this, R.layout.item_list, list);

        // 1. ListView so konfigurieren, dass sie am Boden klebt
        list_search.setStackFromBottom(true);
        list_search.setTranscriptMode(ListView.TRANSCRIPT_MODE_ALWAYS_SCROLL);

        list_search.setAdapter(adapterSearch);
        list_search.setTextFilterEnabled(true);

        // 2. Klick-Listener optimiert (Daten direkt aus dem Adapter lesen)
        list_search.setOnItemClickListener((parent, view, position, id) -> {
            hideSearch();
            AdapterSearch.CompleteItem item = (AdapterSearch.CompleteItem) adapterSearch.getItem(position);
            ninjaWebView.loadUrl(item.getUrl()); // Nutzt die URL direkt aus dem Objekt statt aus der View
        });

        list_search.setOnItemLongClickListener((adapterView, view, position, id) -> {
            AdapterSearch.CompleteItem item = (AdapterSearch.CompleteItem) adapterSearch.getItem(position);
            showOverflow(dialogSearch, list_search, 2, item.getTitle(), item.getUrl(), null, null, 0);
            return true;
        });
    }
    
    private void showOverview() {
        initOverview();
        dialogOverview.show();
    }

    public void hideSearch() {
        dialogSearch.cancel();
        try {dialogCustomSearches.cancel();} catch (Exception e) {Log.i(TAG, "dialogCustomSearches:" + e);}
    }

    public void hideOverview() {
        dialogOverview.cancel();
    }

    private void setSelectedTab() {
        if (overViewTab.equals(getString(R.string.album_title_tab))) bottom_navigation.setSelectedItemId(R.id.page_0);
        else if (overViewTab.equals(getString(R.string.album_title_bookmarks))) bottom_navigation.setSelectedItemId(R.id.page_2);
        else if (overViewTab.equals(getString(R.string.album_title_history))) bottom_navigation.setSelectedItemId(R.id.page_3);
    }

    public void hideOverflow () {
        try {dialog_overflow.cancel();} catch (Exception e) {Log.i(TAG, "Overflow already closed:" + e);}
    }
    private List<MenuItem> loadSelectedFromStorage() {
        SharedPreferences prefs = getSharedPreferences(Settings_Menu.PREF_NAME, Context.MODE_PRIVATE);
        String jsonString = prefs.getString(Settings_Menu.KEY_LIST, null);
        List<MenuItem> selected = new ArrayList<>();

        if (jsonString != null) {
            try {
                org.json.JSONArray jsonArray = new org.json.JSONArray(jsonString);
                for (int i = 0; i < jsonArray.length(); i++) {
                    org.json.JSONObject jsonObject = jsonArray.getJSONObject(i);
                    if (jsonObject.optBoolean("isSelected", true)) {

                        // SPRACHSICHER: Wir holen uns die ID und den Titel direkt
                        String title = jsonObject.optString("title", "");
                        int iconResId = jsonObject.optInt("iconResId", 0);

                        // Falls beim ersten Laden das Icon im JSON noch 0 ist,
                        // mappen wir es einmalig sicher über den Ressourcen-String-Key statt dem übersetzten Text.
                        if (iconResId == 0) {
                            iconResId = getIconByResourceKey(title);
                        }

                        selected.add(new MenuItem(title, iconResId, true));
                    }
                }
            } catch (org.json.JSONException e) {
                android.util.Log.e("Storage", "Fehler beim Laden der Selektionen", e);
            }
        }
        return selected;
    }

    public void removeItemByIcon(int targetIconResId, List<MenuItem> selectedItemsList, AdapterMenu adapter) {
        int indexToRemove = -1;
        // 1. Position des Elements anhand der Icon-ID im aktuellen Grid finden
        for (int i = 0; i < selectedItemsList.size(); i++) {
            if (selectedItemsList.get(i).getIconResId() == targetIconResId) {
                indexToRemove = i;
                break;
            }
        }
        // Wenn das Element im aktuellen Grid existiert
        if (indexToRemove != -1) {
            // 2. Aus der Liste für die Anzeige entfernen
            selectedItemsList.remove(indexToRemove);
            // 3. Den Adapter über das Entfernen informieren (zeigt eine schöne Animation)
            if (adapter != null) {
                adapter.notifyItemRemoved(indexToRemove);
            }
        }
    }

    /**
     * Ersetzt dein altes getIconForTitle.
     * Falls du Einträge initial mappen musst, übergibst du hier am besten
     * den unübersetzbaren XML-Namen (z.B. "menu_openFav") statt dem übersetzten Text!
     */
    private int getIconByResourceKey(String resourceKey) {
        if (resourceKey == null) return 0;

        return switch (resourceKey) {
            case "menu_openFav" -> R.drawable.icon_fav;
            case "main_menu_new_tabOpen" -> R.drawable.icon_tab_plus;
            case "main_menu_new_tab" -> R.drawable.icon_tab_background;
            case "menu_other_searchSite" -> R.drawable.icon_search_site;
            case "menu_closeTab" -> R.drawable.icon_tab_remove;
            case "menu_reload" -> R.drawable.icon_refresh;
            case "menu_share_link" -> R.drawable.icon_share;
            case "menu_shareClipboard" -> R.drawable.icon_clipboard;
            case "dialog_postOnWebsite" -> R.drawable.icon_post;
            case "menu_save_bookmark" -> R.drawable.icon_bookmark;
            case "menu_save_pdf" -> R.drawable.icon_file;
            case "menu_save_as" -> R.drawable.icon_menu_save;
            case "menu_shareOpenWith" -> R.drawable.icon_share_open_with;
            case "menu_sc" -> R.drawable.icon_home;
            case "menu_download" -> R.drawable.icon_download;
            case "menu_quit" -> R.drawable.icon_close;
            case "setting_label" -> R.drawable.icon_settings;
            case "menu_restart" -> R.drawable.icon_restart;
            case "menu_edit" -> R.drawable.icon_edit;
            case "menu_delete" -> R.drawable.icon_delete;
            case "menu_delete_entry" -> R.drawable.icon_delete_alt;
            case "app_help" -> R.drawable.icon_help;
            case "menu_fav" -> R.drawable.icon_fav_plus;
            default -> 0;
        };
    }

    private void setupEditSubMenu(String title, String url, List<Record> recordList, int location, RecordAction action) {
        MaterialAlertDialogBuilder builderSubMenuEdit = new MaterialAlertDialogBuilder(context);
        View dialogViewSubMenu = View.inflate(context, R.layout.dialog_edit, null);

        TextInputLayout editBottomLayout = dialogViewSubMenu.findViewById(R.id.editBottomLayout);
        TextInputLayout editTopLayout = dialogViewSubMenu.findViewById(R.id.editTopLayout);
        editBottomLayout.setHint(activity.getString(R.string.dialog_URL_hint));
        editTopLayout.setHint(activity.getString(R.string.dialog_title_hint));

        EditText editTop = dialogViewSubMenu.findViewById(R.id.editTop);
        EditText editBottom = dialogViewSubMenu.findViewById(R.id.editBottom);
        editTop.setText(title);
        editBottom.setText(url);

        MaterialCardView ib_icon = dialogViewSubMenu.findViewById(R.id.editIcon);
        boolean isBookmark = overViewTab.equals(getString(R.string.album_title_bookmarks));
        ib_icon.setVisibility(isBookmark ? VISIBLE : GONE);

        ib_icon.setOnClickListener(v -> {
            MaterialAlertDialogBuilder builderFilter = new MaterialAlertDialogBuilder(context);
            View dialogViewFilter = View.inflate(context, R.layout.dialog_menu, null);
            builderFilter.setView(dialogViewFilter);
            builderFilter.setTitle(R.string.setting_filter).setIcon(R.drawable.icon_filter);

            AlertDialog dialogFilter = builderFilter.create();
            dialogFilter.show();
            HelperUtils.setupDialog(context, dialogFilter);
            dialogViewFilter.findViewById(R.id.item_CardViewItem).setVisibility(GONE);

            GridView menuEditFilter = dialogViewFilter.findViewById(R.id.menu_grid);
            final List<GridItem> menuEditFilterList = new LinkedList<>();
            sp.edit().putString("showFilterDialogX", "true").apply();
            HelperUtils.addFilterItems(activity, menuEditFilterList);

            int spacing = context.getResources().getDimensionPixelSize(R.dimen.spacing_small);
            AdapterGrid menuEditFilterAdapter = new AdapterGrid(context, menuEditFilterList);
            menuEditFilter.setNumColumns(2);
            menuEditFilter.setHorizontalSpacing(spacing);
            menuEditFilter.setVerticalSpacing(spacing);
            menuEditFilter.setAdapter(menuEditFilterAdapter);

            menuEditFilter.setOnItemClickListener((parent, view2, position, id) -> {
                newIcon = menuEditFilterList.get(position).data();
                HelperUtils.setFilterIcons(context, ib_icon, newIcon);
                dialogFilter.cancel();
            });

            int spacing_large = context.getResources().getDimensionPixelSize(R.dimen.spacing_large);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(spacing_large, spacing_large, spacing_large, spacing_large);
            menuEditFilter.setLayoutParams(params);
            dialogFilter.setOnCancelListener(dialogInterface -> sp.edit().putString("showFilterDialogX", "false").apply());
        });

        newIcon = recordList.get(location).getIconColor();
        HelperUtils.setFilterIcons(context, ib_icon, newIcon);

        builderSubMenuEdit.setPositiveButton(activity.getString(R.string.app_ok), (dialog2, which) -> {
            action.open(true);
            action.deleteURL(url, RecordUnit.TABLE_BOOKMARK);
            action.deleteURL(editBottom.getText().toString(), RecordUnit.TABLE_BOOKMARK);
            action.addBookmark(new Record(editTop.getText().toString(), editBottom.getText().toString(), 0, newIcon));
            updateOmniBox();
            NinjaToast.show(activity, R.string.app_done);
            action.close();
            bottom_navigation.setSelectedItemId(R.id.page_2);
            dialog2.cancel();
        });

        builderSubMenuEdit.setNegativeButton(activity.getString(R.string.app_cancel), (dialog1, which) -> dialog1.cancel());
        builderSubMenuEdit.setView(dialogViewSubMenu);
        Dialog dialogSubMenuEdit = builderSubMenuEdit.create();
        HelperUtils.setupCardView(activity, dialogViewSubMenu, title, url, ninjaWebView, null, dialogSubMenuEdit, true);
        HelperUtils.setupDialog(context, dialogSubMenuEdit);
        dialogSubMenuEdit.show();
    }

    @SuppressLint("ClickableViewAccessibility")
    public void showOverflow(Dialog dialog, View view, int hideMenu, String title, String url, final AdapterRecord adapterRecord, List<Record> recordList, int location) {

        if (dialog_overflow != null) {
            dialog_overflow.cancel();
        }

        View dialogView = View.inflate(context, R.layout.dialog_menu_overflow, null);
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        builder.setView(dialogView);
        dialog_overflow = builder.create();
        HelperUtils.setupCardView(HelperUtils.getActivity(context), dialogView, title, url, ninjaWebView, null, dialog_overflow, true);
        HelperUtils.setupDialog(context, dialog_overflow);
        FaviconHelper.setFavicon(context, dialogView, url, R.id.icon_start, R.drawable.icon_image_broken);
        dialog_overflow.show();

        String jsonReceived = getIntent().getStringExtra("SELECTED_DATA");
        List<MenuItem> selectedItemsList = new ArrayList<>();

        if (jsonReceived != null) {
            try {
                org.json.JSONArray jsonArray = new org.json.JSONArray(jsonReceived);
                for (int i = 0; i < jsonArray.length(); i++) {
                    org.json.JSONObject jsonObject = jsonArray.getJSONObject(i);
                    selectedItemsList.add(new MenuItem(
                            jsonObject.optString("title", ""),
                            jsonObject.optInt("iconResId", 0),
                            jsonObject.optBoolean("isSelected", true)
                    ));
                }
            } catch (org.json.JSONException e) {
                android.util.Log.e("Intent", "Fehler beim Entpacken der Intent-Daten", e);
                selectedItemsList = loadSelectedFromStorage();
            }
        } else {
            selectedItemsList = loadSelectedFromStorage();
        }

        RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerViewGrid);
        View scrollDividerTop = dialogView.findViewById(R.id.scrollDividerTop);
        View scrollDividerBottom = dialogView.findViewById(R.id.scrollDividerBottom);
        assert scrollDividerTop != null;
        assert scrollDividerBottom != null;
        HelperUtils.setupDialogDividers(recyclerView, scrollDividerTop, scrollDividerBottom);

        int orientation = getResources().getConfiguration().orientation;
        int spanCount = (orientation == Configuration.ORIENTATION_LANDSCAPE) ? 2 : 1;
        recyclerView.setLayoutManager(new GridLayoutManager(this, spanCount));

        for (MenuItem item : selectedItemsList) {
            // Nutzt jetzt die sprachsicheren XML-Ressourcen-Keys statt übersetzter Texte
            int iconRes = getIconByResourceKey(item.getTitle());
            if (iconRes != 0) {
                item.setIconResId(iconRes);
            }
        }

        @SuppressLint("NonConstantResourceId")
        AdapterMenu adapter = new AdapterMenu(selectedItemsList, item -> {
            String favURL = Objects.requireNonNull(sp.getString("favoriteURL", "https://codeberg.org"));
            RecordAction action = new RecordAction(context);
            dialog_overflow.cancel();
            int resId = item.getIconResId();

            if (resId == R.drawable.icon_fav) {
                ninjaWebView.loadUrl(favURL);
            } else if (resId == R.drawable.icon_tab_plus) {
                if (hideMenu == 2) { dialog.cancel(); }
                if (Objects.equals(url, ninjaWebView.getUrl())) {
                    addAlbum(HelperUtils.domain(url), favURL, true);
                } else {
                    addAlbum(HelperUtils.domain(url), url, true);
                }
            } else if (resId == R.drawable.icon_tab_background) {
                if (Objects.equals(url, ninjaWebView.getUrl())) {
                    addAlbum(HelperUtils.domain(url), favURL, false);
                } else {
                    addAlbum(HelperUtils.domain(url), url, false);
                }
            } else if (resId == R.drawable.icon_refresh) {
                ninjaWebView.reload();
            } else if (resId == R.drawable.icon_tab_remove) {
                removeAlbum(currentAlbumController);
                if (BrowserContainer.size() < 2) { hideOverview(); }
            } else if (resId == R.drawable.icon_close) {
                doubleTapsQuit();
            } else if (resId == R.drawable.icon_bookmark) {
                saveBookmark(title, url);
            } else if (resId == R.drawable.icon_file) {
                PrintManager printManager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                PrintDocumentAdapter printAdapter = ninjaWebView.createPrintDocumentAdapter(title);
                Objects.requireNonNull(printManager).print(title, printAdapter, new PrintAttributes.Builder().build());
                sp.edit().putBoolean("pdf_create", true).apply();
            } else if (resId == R.drawable.icon_menu_save) {
                NinjaDownloadListener.saveAs(activity, ninjaWebView, url, null, null);
            } else if (resId == R.drawable.icon_fav_plus) {
                sp.edit().putString("favoriteURL", url).apply();
                NinjaToast.show(this, R.string.app_done);
            } else if (resId == R.drawable.icon_share) {
                shareLink(title, url);
            } else if (resId == R.drawable.icon_post) {
                postLink(title + ": " + url, dialog_overflow);
            } else if (resId == R.drawable.icon_clipboard) {
                copyLink(url);
            } else if (resId == R.drawable.icon_share_open_with) {
                Intent shareIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                context.startActivity(Intent.createChooser(shareIntent, null));
            } else if (resId == R.drawable.icon_home) {
                HelperUtils.createShortcut(context, title, url);
            } else if (resId == R.drawable.icon_search_site) {
                searchOnSite();
            } else if (resId == R.drawable.icon_download) {
                startActivity(Intent.createChooser(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS), null));
            } else if (resId == R.drawable.icon_settings) {
                startActivity(new Intent(BrowserActivity.this, Settings_Activity.class));
            } else if (resId == R.drawable.icon_restart) {
                triggerRebirth(context);
            } else if (resId == R.drawable.icon_help) {
                BrowserUnit.intentURL(this, Uri.parse("https://codeberg.org/Home"));
            } else if (resId == R.drawable.icon_delete) {
                Snackbar snackbarSearch = Snackbar.make(view, R.string.hint_database, Snackbar.LENGTH_SHORT);
                HelperUtils.makeSnackbarRound(snackbarSearch);
                snackbarSearch.setAction(context.getString(R.string.app_ok), v -> {
                    action.open(true);
                    action.deleteURL(url, RecordUnit.TABLE_START);
                    action.deleteURL(url, RecordUnit.TABLE_BOOKMARK);
                    action.deleteURL(url, RecordUnit.TABLE_HISTORY);
                    action.close();
                    initSearch();
                    String getText = Objects.requireNonNull(search_input.getText()).toString();
                    search_input.setText("");
                    search_input.setText(getText);
                    search_input.setSelection(getText.length());
                });
                snackbarSearch.show();
            } else if (resId == R.drawable.icon_delete_alt) {
                Snackbar snackbarList = Snackbar.make(view, R.string.hint_database, Snackbar.LENGTH_SHORT);
                HelperUtils.makeSnackbarRound(snackbarList);
                snackbarList.setAction(context.getString(R.string.app_ok), v -> {
                    Record record = recordList.get(location);
                    action.open(true);
                    if (overViewTab.equals(getString(R.string.album_title_bookmarks))) action.deleteURL(record.getUrl(), RecordUnit.TABLE_BOOKMARK);
                    else if (overViewTab.equals(getString(R.string.album_title_history))) action.deleteURL(record.getUrl(), RecordUnit.TABLE_HISTORY);
                    action.close();
                    recordList.remove(location);
                    adapterRecord.notifyDataSetChanged();
                    updateOmniBox();
                    dialog_overflow.cancel();
                });
                snackbarList.show();
            } else if (resId == R.drawable.icon_edit) {
                setupEditSubMenu(title, url, recordList, location, action);
            }
        });

        recyclerView.setAdapter(adapter);

        if (hideMenu != 0) {
            removeItemByIcon(R.drawable.icon_fav, selectedItemsList, adapter);             // menu_openFav
            removeItemByIcon(R.drawable.icon_refresh, selectedItemsList, adapter);         // menu_reload
            removeItemByIcon(R.drawable.icon_restart, selectedItemsList, adapter);         // menu_restart
            removeItemByIcon(R.drawable.icon_close, selectedItemsList, adapter);           // menu_quit
            removeItemByIcon(R.drawable.icon_file, selectedItemsList, adapter);            // menu_save_pdf
            removeItemByIcon(R.drawable.icon_search_site, selectedItemsList, adapter);     // menu_other_searchSite
            removeItemByIcon(R.drawable.icon_settings, selectedItemsList, adapter);        // setting_label
            removeItemByIcon(R.drawable.icon_download, selectedItemsList, adapter);        // menu_download
            removeItemByIcon(R.drawable.icon_help, selectedItemsList, adapter);            // app_help
            removeItemByIcon(R.drawable.icon_tab_remove, selectedItemsList, adapter);      // menu_closeTab
        }

        // Spezifische Filterungen nach Icon-ID sortiert
        switch (hideMenu) {
            case 0: // Main menu
            case 1: // Long click
                removeItemByIcon(R.drawable.icon_delete, selectedItemsList, adapter);      // menu_delete
                removeItemByIcon(R.drawable.icon_delete_alt, selectedItemsList, adapter);  // menu_delete_entry
                removeItemByIcon(R.drawable.icon_edit, selectedItemsList, adapter);        // menu_edit
                break;
            case 2: // List search
                removeItemByIcon(R.drawable.icon_edit, selectedItemsList, adapter);        // menu_edit
                removeItemByIcon(R.drawable.icon_delete_alt, selectedItemsList, adapter);  // menu_delete_entry
                break;
            case 3: // Bookmark
                removeItemByIcon(R.drawable.icon_delete, selectedItemsList, adapter);      // menu_delete
                removeItemByIcon(R.drawable.icon_bookmark, selectedItemsList, adapter);    // menu_save_bookmark
                break;
            case 4: // History
                removeItemByIcon(R.drawable.icon_delete, selectedItemsList, adapter);      // menu_delete
                removeItemByIcon(R.drawable.icon_edit, selectedItemsList, adapter);        // menu_edit
                break;
        }

    }


    private void setupProfileCheckbox(CheckBox checkBox, String suffix, boolean defaultValue, String profile, String url, FloatingActionButton buttonProfile) {
        String finalKey = listStandard.isWhite(url) ? profile : NinjaWebView.getProfile();
        checkBox.setChecked(sp.getBoolean(finalKey + suffix, defaultValue));

        checkBox.setOnClickListener(v -> {
            if (!listStandard.isWhite(url) && "profileStandard".equals(NinjaWebView.getProfile())) {
                ninjaWebView.setProfileChanged();
                setProfileIcon(buttonProfile, url);
            }
            String currentKey = listStandard.isWhite(url) ? profile : NinjaWebView.getProfile();
            sp.edit().putBoolean(currentKey + suffix, checkBox.isChecked()).apply();
        });
    }

    public void showDialogFastToggle(String title, String url, FloatingActionButton floatingActionButton) {
        // 1. Frühzeitiger Abbruch bei ungültiger URL (Null-Safety)
        if (url == null) {
            NinjaToast.show(context, getString(R.string.app_error));
            return;
        }

        listStandard = new List_standard(context);
        ninjaWebView = (NinjaWebView) currentAlbumController;
        String profile = listStandard.isWhite(url) ? HelperUtils.domain(url) : sp.getString("profile", "profileStandard");
        boolean isWhite = listStandard.isWhite(url);

        // 2. Dialog initialisieren und anzeigen
        View dialogView = View.inflate(context, R.layout.dialog_fast_toggle, null);

        View scrollDividerTop = dialogView.findViewById(R.id.scrollDividerTop);
        View scrollDividerBottom = dialogView.findViewById(R.id.scrollDividerBottom);
        NestedScrollView scrollView = dialogView.findViewById(R.id.scrollView);
        assert scrollView != null;
        assert scrollDividerTop != null;
        assert scrollDividerBottom != null;
        HelperUtils.setupDialogDividers(scrollView, scrollDividerTop, scrollDividerBottom);

        MaterialAlertDialogBuilder builderFastToggle = new MaterialAlertDialogBuilder(context);
        builderFastToggle.setView(dialogView);
        AlertDialog dialogFastToggle = builderFastToggle.create();dialogFastToggle.setOnDismissListener(dialogInterface -> setProfileIcon(floatingActionButton, url));
        dialogFastToggle.show();

        // 3. UI-Elemente zuweisen & Basis-Sichtbarkeiten
        FloatingActionButton buttonProfile = dialogView.findViewById(R.id.buttonProfile);
        Button ib_save = dialogView.findViewById(R.id.ib_save);
        Button ib_delete = dialogView.findViewById(R.id.ib_delete);
        ImageView icon_standard = dialogView.findViewById(R.id.icon_standard);
        RelativeLayout checkbox_reset = dialogView.findViewById(R.id.checkbox_reset);

        HelperUtils.setupCardView(HelperUtils.getActivity(context), dialogView, title, url, ninjaWebView, null, dialogFastToggle, false);
        HelperUtils.setupDialog(context, dialogFastToggle);

        ib_save.setVisibility(isWhite ? GONE : VISIBLE);
        ib_delete.setVisibility(isWhite ? VISIBLE : GONE);

        // 4. Standard-Icon-Status ermitteln
        int iconRes = R.drawable.icon_close;
        if (sp.getBoolean("sp_standard_restart", true)) iconRes = R.drawable.icon_restart;
        else if (sp.getBoolean("sp_standard_always", true)) iconRes = R.drawable.icon_check;
        icon_standard.setImageResource(iconRes);

        // 5. Standard-Reset PopupMenü
        checkbox_reset.setOnClickListener(v -> {
            PopupMenu popupMenu = new PopupMenu(context, checkbox_reset);
            popupMenu.getMenuInflater().inflate(R.menu.menu_standard, popupMenu.getMenu());
            popupMenu.setOnMenuItemClickListener(menuItem -> {
                boolean always = false, restart = false;
                int res = R.drawable.icon_close;

                if (menuItem.getItemId() == R.id.menu_standardAlways) {
                    always = true;
                    res = R.drawable.icon_check;
                } else if (menuItem.getItemId() == R.id.menu_standardRestart) {
                    restart = true;
                    res = R.drawable.icon_restart;
                }

                sp.edit().putBoolean("sp_standard_always", always).putBoolean("sp_standard_restart", restart).apply();
                icon_standard.setImageResource(res);
                return true;
            });
            popupMenu.show();
        });

        // 6. Weiterleitungen & ScreenOn & Links
        dialogView.findViewById(R.id.item_checkBox).setOnClickListener(v ->
                new CustomRedirectsDialog().show(getSupportFragmentManager(), "redirect"));

        CheckBox checkbox_screenOn = dialogView.findViewById(R.id.checkbox_screenOn);
        checkbox_screenOn.setChecked(sp.getBoolean("sp_screenOn", false));
        checkbox_screenOn.setOnClickListener(v -> {
            sp.edit().putBoolean("sp_screenOn", checkbox_screenOn.isChecked()).apply();
            dialogFastToggle.cancel();
            triggerRebirth(context);
        });

        CheckBox checkbox_links = dialogView.findViewById(R.id.checkbox_links);
        checkbox_links.setChecked(sp.getBoolean("sp_tabBackground", false));
        checkbox_links.setOnClickListener(v -> sp.edit().putBoolean("sp_tabBackground", checkbox_links.isChecked()).apply());

        TextView titleViewSettings = dialogView.findViewById(R.id.titleViewSettings);
        titleViewSettings.setText(String.format("%s %s", context.getString(R.string.app_name), context.getString(R.string.setting_label)));

        // 7. Alle Profil-Checkboxen (Zuweisung & Initialisierung via Hilfsmethode)
        CheckBox checkbox_image = dialogView.findViewById(R.id.checkbox_image);
        CheckBox checkbox_adBlock = dialogView.findViewById(R.id.checkbox_adBlock);
        CheckBox checkbox_trackingURL = dialogView.findViewById(R.id.checkbox_trackingURL);
        CheckBox checkbox_fingerPrint = dialogView.findViewById(R.id.checkbox_fingerPrint);
        CheckBox checkbox_cookies = dialogView.findViewById(R.id.checkbox_cookies);
        CheckBox checkbox_cookiesThirdParty = dialogView.findViewById(R.id.checkbox_cookiesThirdParty);
        CheckBox checkbox_cookiesBanner = dialogView.findViewById(R.id.checkbox_cookiesBanner);
        CheckBox checkbox_java = dialogView.findViewById(R.id.checkbox_java);
        CheckBox checkbox_javaPopUp = dialogView.findViewById(R.id.checkbox_javaPopUp);
        CheckBox checkbox_history = dialogView.findViewById(R.id.checkbox_history);
        CheckBox checkbox_camera = dialogView.findViewById(R.id.checkbox_camera);
        CheckBox checkbox_mic = dialogView.findViewById(R.id.checkbox_mic);
        CheckBox checkbox_dom = dialogView.findViewById(R.id.checkbox_dom);
        CheckBox checkbox_desktop = dialogView.findViewById(R.id.checkbox_desktop);
        CheckBox checkbox_nightView = dialogView.findViewById(R.id.checkbox_nightView);
        CheckBox checkbox_saveData = dialogView.findViewById(R.id.checkbox_saveData);
        CheckBox checkbox_location = dialogView.findViewById(R.id.checkbox_location);

        setupProfileCheckbox(checkbox_image, "_images", false, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_java, "_javascript", false, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_javaPopUp, "_javascriptPopUp", false, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_cookies, "_cookies", false, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_cookiesThirdParty, "_cookiesThirdParty", false, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_location, "_location", false, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_mic, "_microphone", false, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_camera, "_camera", false, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_dom, "_dom", false, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_desktop, "_desktop", false, profile, url, buttonProfile);

        setupProfileCheckbox(checkbox_cookiesBanner, "_deny_cookie_banners", true, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_fingerPrint, "_fingerPrintProtection", true, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_adBlock, "_adBlock", true, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_trackingURL, "_trackingULS", true, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_saveData, "_saveData", true, profile, url, buttonProfile);
        setupProfileCheckbox(checkbox_history, "_saveHistory", true, profile, url, buttonProfile);
        setupProfileCheckbox(dialogView.findViewById(R.id.checkbox_drm), "_drm", true, profile, url, buttonProfile);

        // 8. Night Mode Layout Logik
        RelativeLayout layout_nightView = dialogView.findViewById(R.id.layout_nightView);
        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        layout_nightView.setVisibility((nightModeFlags == Configuration.UI_MODE_NIGHT_YES) && !sp.getString("sp_theme", "1").equals("2") ? VISIBLE : GONE);

        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            setupProfileCheckbox(checkbox_nightView, "_night", true, profile, url, buttonProfile);
        }

        // 9. Speicher-Button (ib_save)
        ib_save.setOnClickListener(v -> {
            String domain = HelperUtils.domain(url);
            listStandard.removeDomain(domain);
            listStandard.addDomain(domain);

            sp.edit()
                    .putBoolean(domain + "_saveData", checkbox_saveData.isChecked())
                    .putBoolean(domain + "_images", checkbox_image.isChecked())
                    .putBoolean(domain + "_adBlock", checkbox_adBlock.isChecked())
                    .putBoolean(domain + "_trackingULS", checkbox_trackingURL.isChecked())
                    .putBoolean(domain + "_location", checkbox_location.isChecked())
                    .putBoolean(domain + "_fingerPrintProtection", checkbox_fingerPrint.isChecked())
                    .putBoolean(domain + "_cookies", checkbox_cookies.isChecked())
                    .putBoolean(domain + "_cookiesThirdParty", checkbox_cookiesThirdParty.isChecked())
                    .putBoolean(domain + "_deny_cookie_banners", checkbox_cookiesBanner.isChecked())
                    .putBoolean(domain + "_javascript", checkbox_java.isChecked())
                    .putBoolean(domain + "_javascriptPopUp", checkbox_javaPopUp.isChecked())
                    .putBoolean(domain + "_saveHistory", checkbox_history.isChecked())
                    .putBoolean(domain + "_camera", checkbox_camera.isChecked())
                    .putBoolean(domain + "_microphone", checkbox_mic.isChecked())
                    .putBoolean(domain + "_dom", checkbox_dom.isChecked())
                    .putBoolean(domain + "_night", checkbox_nightView.isChecked())
                    .putBoolean(domain + "_desktop", checkbox_desktop.isChecked())
                    .apply();

            if (sp.getBoolean("sp_standard_always", true)) {
                sp.edit().putString("profile", "profileStandard").apply();
            }
            setProfileIcon(buttonProfile, url);
            dialogFastToggle.cancel();
            ninjaWebView.reload();
        });

        // 10. Löschen-Button (ib_delete)
        ib_delete.setOnClickListener(view -> {
            String domain = HelperUtils.domain(url);
            listStandard.removeDomain(domain);

            sp.edit()
                    .remove(domain + "_saveData").remove(domain + "_images").remove(domain + "_adBlock")
                    .remove(domain + "_trackingULS").remove(domain + "_location").remove(domain + "_fingerPrintProtection")
                    .remove(domain + "_cookies").remove(domain + "_cookiesThirdParty").remove(domain + "_deny_cookie_banners")
                    .remove(domain + "_javascript").remove(domain + "_javascriptPopUp").remove(domain + "_saveHistory")
                    .remove(domain + "_camera").remove(domain + "_microphone").remove(domain + "_dom")
                    .remove(domain + "_night").remove(domain + "_desktop")
                    .apply();

            if (sp.getBoolean("sp_standard_always", true)) {
                sp.edit().putString("profile", "profileStandard").apply();
            }
            setProfileIcon(buttonProfile, url);
            dialogFastToggle.cancel();
            ninjaWebView.reload();
        });

        // 11. Systemtasten (Reload, Settings, Help)
        dialogView.findViewById(R.id.ib_reload).setOnClickListener(view -> {
            if (ninjaWebView != null) { dialogFastToggle.cancel(); ninjaWebView.reload(); }
        });

        dialogView.findViewById(R.id.ib_settings).setOnClickListener(view -> {
            if (ninjaWebView != null) {
                dialogFastToggle.cancel();
                startActivity(new Intent(BrowserActivity.this, Settings_Activity.class));
            }
        });

        dialogView.findViewById(R.id.button_help).setOnClickListener(view -> {
            dialogFastToggle.cancel();
            BrowserUnit.intentURL(this, Uri.parse("https://codeberg.org"));
        });

        // 12. Tiramisu Benachrichtigungs-Berechtigung
        if (SDK_INT >= Build.VERSION_CODES.TIRAMISU && sp.getBoolean("sp_tabBackground", false)) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                HelperUtils.showCustomMaterialDialogWithTwoActions(
                        context,
                        R.drawable.icon_alert,
                        getString(R.string.dialog_backGround),
                        getString(R.string.app_permission),
                        "",

                        // Mehrzeilige Funktion für den positiven Button (OK)
                        () -> {
                            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1234567);
                            return true; // Schließt den Dialog nach dem Klick
                        },

                        () -> true // Schließt den Dialog einfach
                );

            }
        }

    }


    public void setProfileIcon (FloatingActionButton floatingActionButton, String url) {
        String profile = sp.getString("profile", "profileStandard");
        TypedValue typedValue = new TypedValue();
        Resources.Theme theme = context.getTheme();
        theme.resolveAttribute(androidx.appcompat.R.attr.colorError, typedValue, true);
        int color = typedValue.data;
        if (profile.equals("profileStandard")) {
            floatingActionButton.setImageResource(R.drawable.icon_profile_standard);
            fab_menu.setImageResource(R.drawable.icon_profile_standard);
        } else {
            floatingActionButton.setImageResource(R.drawable.icon_profile_changed);
            fab_menu.setImageResource(R.drawable.icon_profile_changed);
        }
        listStandard = new List_standard(context);
        if (listStandard.isWhite(url)) {
            floatingActionButton.getDrawable().mutate().setTint(color);
            fab_menu.getDrawable().mutate().setTint(color);
        }
    }

    private void showDialogFilter() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        View dialogView = View.inflate(context, R.layout.dialog_menu, null);
        builder.setTitle(R.string.setting_filter);
        builder.setIcon(R.drawable.icon_filter);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        dialog.show();
        HelperUtils.setupDialog(context, dialog);
        CardView cardView = dialogView.findViewById(R.id.item_CardViewItem);
        cardView.setVisibility(GONE);

        GridView menu_grid = dialogView.findViewById(R.id.menu_grid);
        final List<GridItem> gridList = new LinkedList<>();
        sp.edit().putString("showFilterDialogX", "true").apply();
        HelperUtils.addFilterItems(activity, gridList);

        int spacing = context.getResources().getDimensionPixelSize(R.dimen.spacing_small);
        AdapterGrid gridAdapter = new AdapterGrid(context, gridList);
        menu_grid.setNumColumns(2);
        menu_grid.setHorizontalSpacing(spacing);
        menu_grid.setVerticalSpacing(spacing);
        menu_grid.setAdapter(gridAdapter);

        if (menu_grid.getLayoutParams() instanceof ViewGroup.MarginLayoutParams p) {
            p.setMargins(56, 56, 56, 56);
            menu_grid.requestLayout();
        }

        gridAdapter.notifyDataSetChanged();
        menu_grid.setOnItemClickListener((parent, view, position, id) -> {
            filter = true;
            filterBy = gridList.get(position).data();
            dialog.cancel();
            bottom_navigation.setSelectedItemId(R.id.page_2);
        });
        dialog.setOnCancelListener(dialogInterface -> sp.edit().putString("showFilterDialogX", "false").apply());
    }

    // ==========================================
    // DIALOG: CUSTOM-SUCHE ANZEIGEN & ERSTELLEN
    // ==========================================
    private void showDialogCustomSearches(String url) {
        search_input.clearFocus();

        if (dialogOverview != null && dialogOverview.isShowing()) {
            dialogOverview.cancel();
        }
        // 1. Haupt-Dialog & View initialisieren
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        View dialogView = View.inflate(context, R.layout.custom_redirects_list, null);
        RecyclerView recyclerView = dialogView.findViewById(R.id.redirects_recycler);
        // Konfiguration: Liste startet von unten befüllt und nach unten gescrollt
        LinearLayoutManager layoutManager = new LinearLayoutManager(context);
        recyclerView.setLayoutManager(layoutManager);
        // 2. Custom-Redirects aus den SharedPreferences laden
        ArrayList<CustomItemsUtils.CustomItem> redirects = new ArrayList<>();
        try {
            redirects = CustomItemsUtils.getSearches(sp);
        } catch (JSONException e) {
            Log.e("Searches parsing", e.toString());
        }
        AdapterCustomList adapter = new AdapterCustomList(context, url, redirects, list -> {
            try {
                CustomItemsUtils.saveSearches(list);
            } catch (org.json.JSONException e) {
                android.util.Log.e("CustomSearches", "Fehler beim Speichern", e);
            }
        });
        recyclerView.setAdapter(adapter);
        // 3. Text in die TextView im Layout setzen (statt builder.setMessage)
        TextView messageTextView = dialogView.findViewById(R.id.dialog_message_text);
        messageTextView.setText(url);
        View spacer = dialogView.findViewById(R.id.spacer);
        if (spacer != null) {
            spacer.setVisibility(GONE);
        }
        // 5. Aktion: Neuen Custom-Suchanbieter hinzufügen (Positive Button)
        builder.setPositiveButton(R.string.create_new, (d, w) -> {
            MaterialAlertDialogBuilder builderAddCustom = new MaterialAlertDialogBuilder(context);
            View dialogViewAddCustom = View.inflate(context, R.layout.create_new_redirect, null);

            TextInputEditText source = dialogViewAddCustom.findViewById(R.id.source);
            TextInputEditText target = dialogViewAddCustom.findViewById(R.id.target);

            TextInputLayout sourceLayout = dialogViewAddCustom.findViewById(R.id.sourceLayout);
            TextInputLayout targetLayout = dialogViewAddCustom.findViewById(R.id.targetLayout);
            if (sourceLayout != null) sourceLayout.setHint(getString(R.string.dialog_title_hint));
            if (targetLayout != null) targetLayout.setHint(getString(R.string.dialog_URL_hint));

            builderAddCustom.setTitle(R.string.custom_searches_title);
            builderAddCustom.setIcon(R.drawable.icon_search);
            builderAddCustom.setView(dialogViewAddCustom);
            builderAddCustom.setNegativeButton(R.string.app_cancel, null);

            builderAddCustom.setPositiveButton(R.string.app_ok, (d2, w2) -> {


                String sourceText = Objects.requireNonNull(source.getText()).toString().trim();
                String targetText = Objects.requireNonNull(target.getText()).toString().trim();

                if (sourceText.isEmpty() || targetText.isEmpty()) return;
                // Element zum Adapter hinzufügen
                adapter.addRedirect(new CustomItemsUtils.CustomItem(sourceText, targetText));


                adapter.triggerSave();
            });

            AlertDialog dialogCustomSearchesNew = builderAddCustom.create();
            dialogCustomSearchesNew.show();
            HelperUtils.setupDialog(context, dialogCustomSearchesNew);
        });
        // 6. Aktion: Abbrechen (Negative Button)
        builder.setNegativeButton(R.string.app_cancel, (d, w) -> {
            if (dialogCustomSearches != null) dialogCustomSearches.cancel();
        });
        // Metadaten für den Hauptdialog festlegen
        builder.setTitle(R.string.custom_searches_title);
        builder.setIcon(R.drawable.icon_search);
        builder.setView(dialogView); // Setzt unser custom XML-Layout
        builder.setCancelable(false);
        // 7. Divider initialisieren (Korrekt aus dialogView ausgelesen)
        View scrollDividerBottom = dialogView.findViewById(R.id.scrollDividerBottom);
        View scrollDividerTop = dialogView.findViewById(R.id.scrollDividerTop);
        if (scrollDividerBottom != null && scrollDividerTop != null) {
            HelperUtils.setupDialogDividers(recyclerView, scrollDividerTop, scrollDividerBottom);
        }
        // 8. Haupt-Dialog fertigstellen, einblenden und konfigurieren
        dialogCustomSearches = builder.create();
        dialogCustomSearches.show();
        HelperUtils.setupDialog(context, dialogCustomSearches);
    }

    private void doubleTapsQuit() {
        if (!sp.getBoolean("sp_close_browser_confirm", true)) finishAndRemoveTask();
        else {
            Snackbar snackbar = Snackbar.make(ninjaWebView, R.string.toast_quit, Snackbar.LENGTH_SHORT);
            HelperUtils.makeSnackbarRound(snackbar);
            snackbar.setAction(context.getString(R.string.app_ok), (v -> finishAndRemoveTask()));
            snackbar.show();
        }
    }
    private void saveOpenedTabs() {
        ArrayList<String> openTabs = new ArrayList<>();
        for (int i = 0; i < BrowserContainer.size(); i++) {
            if (currentAlbumController == BrowserContainer.get(i))
                openTabs.add(0, ((NinjaWebView) (Objects.requireNonNull(BrowserContainer.get(i)))).getUrl());
            else openTabs.add(((NinjaWebView) (Objects.requireNonNull(BrowserContainer.get(i)))).getUrl()); }
        sp.edit().putString("openTabs", TextUtils.join("‚‗‚", openTabs)).apply();
    }
    private void setCustomFullscreen(boolean fullscreen) {
        Window window = getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, !fullscreen);
        WindowInsetsControllerCompat insetsController = WindowCompat.getInsetsController(window, window.getDecorView());
        if (fullscreen) {
            insetsController.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            insetsController.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            insetsController.show(WindowInsetsCompat.Type.systemBars());
        }
    }
    private void copyLink(String url) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("text", url);
        Objects.requireNonNull(clipboard).setPrimaryClip(clip);
        NinjaToast.show(this, getString(R.string.app_done));
    }

    public void shareLink(String title, String url) {

        hideOverview();
        List_standard listStandard = new List_standard(context);
        String profile = sp.getString("profile", "profileStandard");
        if (listStandard.isWhite(url)) profile = HelperUtils.domain(url);

        boolean removeTracking = sp.getBoolean(profile + "_trackingULS", true);

        if (removeTracking && url.contains("?") && url.contains("/")) {

            String lastIndex = url.substring(url.lastIndexOf("/"));
            String tracking = url.substring(url.lastIndexOf("?"));
            String urlClean = url.replace(tracking, "");
            String m = context.getString(R.string.dialog_tracking) + " \"" + tracking + "\"" + "?";
            if (m.length() > 150) {
                m = m.substring(0, 150) + " [...]?\"";
            }

            if (lastIndex.contains(tracking)) {

                GridItem item_01 = new GridItem(context.getString(R.string.app_ok), R.drawable.icon_check);
                GridItem item_02 = new GridItem( context.getString(R.string.app_no), R.drawable.icon_close);
                GridItem item_03 = new GridItem( context.getString(R.string.menu_edit), R.drawable.icon_edit);

                MaterialAlertDialogBuilder builderTrack = new MaterialAlertDialogBuilder(context);
                View dialogView = View.inflate(activity, R.layout.dialog_menu, null);
                builderTrack.setPositiveButton(context.getString(R.string.app_cancel), (dialog, which) -> dialog.cancel());
                builderTrack.setView(dialogView);
                AlertDialog dialogTrack = builderTrack.create();
                HelperUtils.setupDialog(context, dialogTrack);
                HelperUtils.setupCardView(activity, dialogView, title, url, ninjaWebView, m, dialogTrack, true);
                dialogTrack.show();

                GridView menu_grid = dialogView.findViewById(R.id.menu_grid);
                final List<GridItem> gridList = new LinkedList<>();
                gridList.add(gridList.size(), item_01);
                gridList.add(gridList.size(), item_02);
                gridList.add(gridList.size(), item_03);
                AdapterGrid gridAdapter = new AdapterGrid(context, gridList);
                menu_grid.setAdapter(gridAdapter);
                gridAdapter.notifyDataSetChanged();
                menu_grid.setOnItemClickListener((parent, view, position, id) -> {
                    switch (position) {

                        case 0:
                            dialogTrack.cancel();
                            Intent sharingIntentClean;
                            sharingIntentClean = new Intent(Intent.ACTION_SEND);
                            sharingIntentClean.setType("text/plain");
                            sharingIntentClean.putExtra(Intent.EXTRA_SUBJECT, title);
                            sharingIntentClean.putExtra(Intent.EXTRA_TEXT, urlClean);
                            context.startActivity(Intent.createChooser(sharingIntentClean, (context.getString(R.string.menu_share_link))));
                            break;
                        case 1:
                            dialogTrack.cancel();
                            Intent sharingIntent;
                            sharingIntent = new Intent(Intent.ACTION_SEND);
                            sharingIntent.setType("text/plain");
                            sharingIntent.putExtra(Intent.EXTRA_SUBJECT, title);
                            sharingIntent.putExtra(Intent.EXTRA_TEXT, url);
                            context.startActivity(Intent.createChooser(sharingIntent, (context.getString(R.string.menu_share_link))));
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
                            editBottomLayout.setHint(activity.getString(R.string.dialog_URL_hint));
                            editTopLayout.setVisibility(GONE);
                            EditText input = dialogEdit.findViewById(R.id.editBottom);
                            input.setText(url);
                            HelperUtils.showSoftKeyboard(input);

                            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
                            builder.setPositiveButton(activity.getString(R.string.app_ok), (dialog, which) -> {
                                dialog.dismiss();
                                String newValue = Objects.requireNonNull(input.getText()).toString();
                                Intent sharingIntentEdit;
                                sharingIntentEdit = new Intent(Intent.ACTION_SEND);
                                sharingIntentEdit.setType("text/plain");
                                sharingIntentEdit.putExtra(Intent.EXTRA_SUBJECT, title);
                                sharingIntentEdit.putExtra(Intent.EXTRA_TEXT, newValue);
                                context.startActivity(Intent.createChooser(sharingIntentEdit, (context.getString(R.string.menu_share_link))));
                            });
                            builder.setNegativeButton(activity.getString(R.string.app_cancel), (dialog1, which) -> dialog1.cancel());
                            builder.setView(dialogEdit);
                            Dialog dialog = builder.create();
                            HelperUtils.setupCardView(activity, dialogEdit, title, url, ninjaWebView, u, dialog, true);
                            HelperUtils.setupDialog(context, dialog);
                            dialog.show();
                            break;
                    }
                });
            }
        } else {
            Intent sharingIntent = new Intent(Intent.ACTION_SEND);
            sharingIntent.setType("text/plain");
            sharingIntent.putExtra(Intent.EXTRA_SUBJECT, title);
            sharingIntent.putExtra(Intent.EXTRA_TEXT, url);
            context.startActivity(Intent.createChooser(sharingIntent, (context.getString(R.string.menu_share_link))));
        }
    }

    private void postLink(String data, Dialog dialogParent) {
        String urlForPosting = sp.getString("urlForPosting", "");

        if (!urlForPosting.isEmpty()) {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("text", data);
            Objects.requireNonNull(clipboard).setPrimaryClip(clip);
            NinjaToast.show(this, getString(R.string.app_done));
            addAlbum("", urlForPosting, true);
        } else {
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
            View dialogViewSubMenu = View.inflate(context, R.layout.dialog_edit_text, null);
            TextInputLayout textInputLayout = dialogViewSubMenu.findViewById(R.id.textInputLayout);
            textInputLayout.setHint(activity.getString(R.string.dialog_URL_hint));

            builder.setView(dialogViewSubMenu);
            builder.setTitle(getString(R.string.dialog_postOnWebsite));
            builder.setMessage(getString(R.string.dialog_postOnWebsiteHint));
            builder.setIcon(R.drawable.icon_post);
            builder.setNegativeButton(R.string.app_cancel, null);
            builder.setPositiveButton(R.string.app_ok, ((dialogInterface2, i2) -> {
                EditText textInput = dialogViewSubMenu.findViewById(R.id.textInput);
                String shareTop = textInput.getText().toString().trim();
                sp.edit().putString("urlForPosting", shareTop).apply();
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("text", data);
                Objects.requireNonNull(clipboard).setPrimaryClip(clip);
                NinjaToast.show(this, getString(R.string.app_done));
                addAlbum("", shareTop, true);
                try {
                    dialogParent.cancel();
                } catch (Exception e) {
                    Log.i(TAG, "shouldOverrideUrlLoading Exception:" + e);
                }
            }));

            Dialog dialog = builder.create();
            dialog.show();
            HelperUtils.setupDialog(context, dialog);
        }
    }
    private void searchOnSite() {
        appBar.setVisibility(GONE);
        searchOnSiteLayout.setVisibility(VISIBLE);
        HelperUtils.showSoftKeyboard(searchOnSiteInput);
    }
    private void saveBookmark(String title, String url) {
        RecordAction action = new RecordAction(context);
        action.open(true);
        String message = context.getString(R.string.app_error) + ": " + context.getString(R.string.app_error_save);
        if (action.checkUrl(url, RecordUnit.TABLE_BOOKMARK))
            NinjaToast.show(this, message);
        else {
            action.addBookmark(new Record(title, url, 0, 0));
            NinjaToast.show(this, R.string.app_done); }
        action.close();
    }

    private void performGesture(String gesture, String url) {
        String gestureAction = Objects.requireNonNull(sp.getString(gesture, "0"));
        switch (gestureAction) {
            case "01":
                break;
            case "02":
                if (ninjaWebView.canGoForward()) {
                    ninjaWebView.stopLoading();
                    WebBackForwardList mWebBackForwardList = ninjaWebView.copyBackForwardList();
                    String historyUrl = mWebBackForwardList.getItemAtIndex(mWebBackForwardList.getCurrentIndex() + 1).getUrl();
                    ninjaWebView.initPreferences(historyUrl);
                    ninjaWebView.goForward();
                }
                else NinjaToast.show(this, R.string.toast_webview_forward);
                break;
            case "03":
                if (fullscreenHolder != null || customView != null || videoView != null) {
                    Log.v(TAG, "FOSS Browser in fullscreen mode");
                } else if (ninjaWebView.canGoBack()){
                    sp.edit().putBoolean("backPressed", true).apply();
                    ninjaWebView.goBack();
                } else removeAlbum(currentAlbumController);
                break;
            case "04":
                ninjaWebView.pageUp(true);
                break;
            case "05":
                ninjaWebView.pageDown(true);
                break;
            case "06":
                showAlbum(nextAlbumController(false));
                break;
            case "07":
                showAlbum(nextAlbumController(true));
                break;
            case "08":
                showOverview();
                break;
            case "09":
                addAlbum(getString(R.string.app_name), Objects.requireNonNull(sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki")), true);
                break;
            case "10":
                removeAlbum(currentAlbumController);
                break;
            case "11":
                overViewTab = getString(R.string.album_title_tab);
                setSelectedTab();
                showOverview();
                break;
            case "12":
                shareLink(ninjaWebView.getTitle(), Objects.requireNonNull(ninjaWebView.getUrl()));
                break;
            case "13":
                searchOnSite();
                break;
            case "14":
                saveBookmark(ninjaWebView.getTitle(), url);
                break;
            case "16":
                ninjaWebView.reload();
                break;
            case "17":
                ninjaWebView.loadUrl(Objects.requireNonNull(sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki")));
                break;
            case "18":
                bottom_navigation.setSelectedItemId(R.id.page_2);
                showOverview();
                showDialogFilter();
                break;
            case "19":
                showDialogFastToggle(ninjaWebView.getTitle(), ninjaWebView.getUrl(), fab_menu);
                break;
            case "22":
                sp.edit().putBoolean("sp_screenOn", !sp.getBoolean("sp_screenOn", false)).apply();
                triggerRebirth(context);
                break;
            case "24":
                copyLink(ninjaWebView.getUrl());
                break;
            case "25":
                Intent settings = new Intent(BrowserActivity.this, Settings_Activity.class);
                startActivity(settings);
                break;
            case "26":
                doubleTapsQuit();
                break;
            case "27":
                sp.edit().putString("profile", "profileStandard").apply();
                ninjaWebView.reload();
                break;
            case "29":
                startActivity(Intent.createChooser(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS), null));
                break;
            case "30":
                overViewTab = getString(R.string.album_title_bookmarks);
                setSelectedTab();
                showOverview();
                break;
            case "31":
                overViewTab = getString(R.string.album_title_history);
                setSelectedTab();
                showOverview();
                break;
            case "32":
                ninjaWebView.loadUrl(sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki"));
                break;
        }
    }

    private void closeTabConfirmation(final Runnable okAction) {
        if (!sp.getBoolean("sp_close_tab_confirm", false)) okAction.run();
        else {
            Snackbar snackbar = Snackbar.make(ninjaWebView, R.string.toast_quit_TAB, Snackbar.LENGTH_SHORT);
            HelperUtils.makeSnackbarRound(snackbar);
            snackbar.setAction(context.getString(R.string.app_ok), (v -> okAction.run()));
            snackbar.show();
        }
    }
    private File copyHtmlToCache(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            if (inputStream == null) return null;
            File cacheFile = new File(context.getCacheDir(), "temp_preview.html");
            FileOutputStream outputStream = new FileOutputStream(cacheFile);
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
            inputStream.close();
            outputStream.close();
            return cacheFile;
        } catch (Exception e) {
            String text = context.getString(R.string.app_error) + ": " + e;
            NinjaToast.show(context, text);
            return null;
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void dispatchIntent(Intent intent) {
        String action = intent.getAction();
        String url = intent.getStringExtra(Intent.EXTRA_TEXT);
        Uri dataUri = intent.getData();
        String mimeType = intent.getType();
        getIntent().setAction("");
        if ("".equals(action)) {
            Log.i(TAG, "resumed FOSS browser");
        } else if (filePathCallback != null) {
            filePathCallback = null;
        } else if (Intent.ACTION_VIEW.equals(action) && dataUri != null) {
            String fileName = null;
            if ("content".equals(dataUri.getScheme())) {
                try (Cursor cursor = getContentResolver().query(dataUri, null, null, null, null)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                        if (nameIndex != -1) {
                            fileName = cursor.getString(nameIndex);
                        }
                    }
                } catch (Exception e) {
                    NinjaToast.show(context, getString(R.string.app_error));
                }
            } else if ("file".equals(dataUri.getScheme())) {
                fileName = dataUri.getLastPathSegment();
            }
            if (fileName == null) {
                fileName = "Unbekannte_Datei.txt";
            }

            String extension = "";
            int lastDot = fileName.lastIndexOf('.');
            if (lastDot >= 0) {
                extension = fileName.substring(lastDot + 1).toLowerCase();
            }

            List<String> allowedExtensions = Arrays.asList(
                    "html", "txt", "xml", "json", "java", "md", "js", "css", "sh", "py", "org", "gpx"
            );

            if (!allowedExtensions.contains(extension)) {
                Toast.makeText(this, getString(R.string.dialog_supported), Toast.LENGTH_SHORT).show();
                return;
            }
            // 3. Fehlerfreie Pfad-Generierung für content:// und file://
            String filePath = dataUri.getPath();
            String displayPath = filePath != null ? filePath : dataUri.toString();
            // Korrektur: Wenn die URI bereits eine Content-URI ist, belassen wir sie so, statt "file://" davorzuklatschen
            String virtualFileUrl = "file".equals(dataUri.getScheme()) && filePath != null ? "file://" + filePath : dataUri.toString();
            String fileContent = readTextFromUri(this, dataUri);

            if (!fileContent.trim().isEmpty()) {
                if ("html".equals(extension) || (mimeType != null && mimeType.contains("html"))) {
                    File localHtmlFile = copyHtmlToCache(this, dataUri);
                    if (localHtmlFile != null && localHtmlFile.exists()) {
                        addAlbum(fileName, "file://" + localHtmlFile.getAbsolutePath(), true);
                        ninjaWebView.loadUrl("file://" + localHtmlFile.getAbsolutePath());
                    } else {
                        addAlbum(fileName, "about:blank" , true);
                        ninjaWebView.loadDataWithBaseURL(null, fileContent, "text/html", "UTF-8", null);
                    }
                } else {
                    // UNIVERSAL-METHODE für XML, JSON, TXT, JAVA, MD, etc.
                    String langClass = "language-txt";
                    String formattedContent = fileContent;
                    // NEU: Inhalts- und Endungserkennung basierend auf der extrahierten Extension
                    if ("xml".equals(extension) || fileContent.trim().startsWith("<")) {
                        langClass = "language-xml";
                    } else if ("json".equals(extension) || fileContent.trim().startsWith("{") || fileContent.trim().startsWith("[")) {
                        langClass = "language-json";
                        try {
                            if (fileContent.trim().startsWith("{")) {
                                org.json.JSONObject jsonObject = new org.json.JSONObject(fileContent);
                                formattedContent = jsonObject.toString(2);
                            } else if (fileContent.trim().startsWith("[")) {
                                org.json.JSONArray jsonArray = new org.json.JSONArray(fileContent);
                                formattedContent = jsonArray.toString(2);
                            }
                        } catch (Exception ignored) {
                            NinjaToast.show(context, getString(R.string.app_error));
                        }
                    } else if ("java".equals(extension)) {
                        langClass = "language-java";
                    } else if ("md".equals(extension)) {
                        langClass = "language-markdown";
                    } else if ("js".equals(extension)) {
                        langClass = "language-javascript";
                    } else if ("css".equals(extension)) {
                        langClass = "language-css";
                    } else if ("sh".equals(extension)) {
                        langClass = "language-bash";
                    } else if ("py".equals(extension)) {
                        langClass = "language-python";
                    }
                    // HTML-Sonderzeichen maskieren
                    String escapedContent = formattedContent.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
                    String htmlWrapper = "<html><head>"
                            + "<meta name='viewport' content='width=device-width, initial-scale=1.0'>"
                            + "<title>" + fileName + "</title>"
                            + "<style>"
                            + "  body { margin: 0; padding: 15px; background: #fafafa; font-family: sans-serif; color: #333; }"
                            + "  .file-info { background: #eaeaea; padding: 10px; border-radius: 5px; font-size: 12px; margin-bottom: 15px; border-left: 4px solid #007bb6; word-break: break-all; }"
                            + "  .file-info b { color: #111; }"
                            + "  pre, code { font-family: monospace !important; font-size: 13px !important; white-space: pre-wrap !important; word-wrap: break-word !important; }"
                            + "</style></head><body>"
                            + "<div class='file-info'>"
                            + "  <b>Datei:</b> " + fileName + "<br/>"
                            + "  <b>Pfad:</b> " + displayPath
                            + "</div>"
                            + "<pre class='" + langClass + "'><code class='" + langClass + "'>"
                            + escapedContent
                            + "</code></pre>"
                            + "</body></html>";

                    addAlbum(fileName, virtualFileUrl, true);
                    ninjaWebView.getSettings().setDefaultTextEncodingName("utf-8");
                    ninjaWebView.loadDataWithBaseURL(virtualFileUrl, htmlWrapper, "text/html", "UTF-8", null);
                }
            } else {
                sp.edit().putBoolean("show_overview", false).apply();
                getIntent().setAction("");
                addAlbum(null, Objects.requireNonNull(getIntent().getData()).toString(), true);
                BrowserUnit.openInBackground(activity, ninjaWebView);
            }
        } else if ("postLink".equals(action)) {
            sp.edit().putBoolean("show_overview", false).apply();
            if (BrowserContainer.size() < 1) {
                addAlbum(getString(R.string.app_name), sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki"), true);
            }
            postLink(url, null);
        } else if ("customSearches".equals(action)) {
            sp.edit().putBoolean("show_overview", false).apply();
            if (BrowserContainer.size() < 1) {
                addAlbum(getString(R.string.app_name), sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki"), true);
            }
            showDialogCustomSearches(url);
        } else if (intent.getAction() != null && intent.getAction().equals(Intent.ACTION_PROCESS_TEXT)) {
            sp.edit().putBoolean("show_overview", false).apply();
            CharSequence text = getIntent().getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
            assert text != null;
            url = text.toString();
            addAlbum(null, url, true);
        } else if (intent.getAction() != null && intent.getAction().equals(Intent.ACTION_WEB_SEARCH)) {
            sp.edit().putBoolean("show_overview", false).apply();
            url = Objects.requireNonNull(intent.getStringExtra(SearchManager.QUERY));
            addAlbum(null, url, true);
        } else if (url != null && Intent.ACTION_SEND.equals(action)) {
            sp.edit().putBoolean("show_overview", false).apply();
            addAlbum(null, url, true);
        } else if (BrowserContainer.size() < 1) {
            addAlbum(getString(R.string.app_name), sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki"), true);
        }
    }
    private String readTextFromUri(Context context, Uri uri) {
        StringBuilder stringBuilder = new StringBuilder();
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            if (inputStream != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                String line;
                while ((line = reader.readLine()) != null) {
                    stringBuilder.append(line).append("\n");
                }
                inputStream.close();
            }
        } catch (Exception ignored) {}
        return stringBuilder.toString();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setWebView(String title, final String url, final boolean foreground) {

        final int[] lastScrollY = {0};
        final Handler scrollHandler = new Handler(Looper.getMainLooper());
        LinearLayout appBarButtons = findViewById(R.id.appBar_buttons);

        final Runnable scrollRunnable = () -> {
            int currentScrollY = ninjaWebView.getScrollY();
            if (lastScrollY[0] > currentScrollY && !sp.getBoolean("hideToolbar", false)) {
                ObjectAnimator animAppBar = ObjectAnimator.ofFloat(appBar, View.TRANSLATION_Y, 0f);
                ObjectAnimator animButtons = ObjectAnimator.ofFloat(appBarButtons, View.TRANSLATION_Y, 0f);
                AnimatorSet animatorSet = new AnimatorSet();
                animatorSet.playTogether(animAppBar, animButtons);
                animatorSet.setDuration(250);
                animatorSet.start();
            } else if (lastScrollY[0] < currentScrollY) {
                ObjectAnimator animAppBar = ObjectAnimator.ofFloat(appBar, View.TRANSLATION_Y, 275f);
                animAppBar.setDuration(250);
                animAppBar.start();
            }
            lastScrollY[0] = currentScrollY;
        };

        ninjaWebView = new NinjaWebView(context);
        ninjaWebView.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            scrollHandler.removeCallbacks(scrollRunnable);
            lastScrollY[0] = oldScrollY;
            scrollHandler.postDelayed(scrollRunnable, 50);
        });

        ninjaWebView.setOnLongClickListener(v -> {
            WebView.HitTestResult result = ninjaWebView.getHitTestResult();
            int type = result.getType();
            String urlResult = result.getExtra();

            if (type == WebView.HitTestResult.IMAGE_TYPE) {
                String imageURL = result.getExtra();
                // Optimiertes JavaScript: Findet das Bild auch bei relativen Pfaden im HTML
                String script = "javascript:(function() {" +
                        "var allImgs = document.getElementsByTagName('img');" +
                        "var targetImg = null;" +
                        "var searchUrl = '" + imageURL + "';" +
                        "for (var i = 0; i < allImgs.length; i++) {" +
                        "   if (allImgs[i].src === searchUrl || searchUrl.endsWith(allImgs[i].getAttribute('src'))) {" +
                        "       targetImg = allImgs[i];" +
                        "       break;" +
                        "   }" +
                        "}" +
                        "if (!targetImg) return 'ERR_NOT_FOUND';" +
                        "if (!targetImg.hasAttribute('alt')) return 'ERR_NO_ALT_ATTR';" +
                        "if (targetImg.alt.trim() === '') return 'ERR_ALT_EMPTY';" +
                        "return targetImg.alt;" +
                        "})()";

                ninjaWebView.evaluateJavascript(script, value -> {
                    if (value != null) {
                        // 1. Äußere JSON-Anführungszeichen entfernen
                        value = value.replaceAll("^\"|\"$", "").trim();
                        // 2. Maskierte Anführungszeichen (\") zu normalen (") machen
                        value = value.replace("\\\"", "\"");
                        // 3. WICHTIG: Die Textzeichen \n durch einen echten System-Zeilenumbruch ersetzen
                        value = value.replace("\\n", "\n").replace("\\r", "\r");
                    }
                    final String finalValue = value;

                    runOnUiThread(() -> {
                        String textToShow;
                        assert finalValue != null;
                        textToShow = switch (finalValue) {
                            case "", "null", "ERR_NOT_FOUND" ->
                                    context.getString(R.string.app_error) + ": ERR_ALT_NOT_FOUND";
                            case "ERR_NO_ALT_ATTR" ->
                                    context.getString(R.string.app_error) + ": ERR_NO_ALT_ATTR";
                            case "ERR_ALT_EMPTY" ->
                                    context.getString(R.string.app_error) + ": ERR_ALT_EMPTY";
                            default -> finalValue.replace("\n", " ").replace("\r", " ");
                        };
                        WebsiteInfoDialog.show(activity, ninjaWebView, textToShow, HelperUtils.domain(urlResult), urlResult);
                    });
                });
                return true;
            }
            if (type == WebView.HitTestResult.SRC_ANCHOR_TYPE || type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) {

                showOverflow(null, null, 1, HelperUtils.domain(urlResult), urlResult, null, null, 0);
                return true;
            }
            return false;
        });

        HelperUtils.initAndLoadMenu(this);

        if (Objects.requireNonNull(sp.getString("saved_key_ok", "no")).equals("no")) {
            sp.edit().putString("saved_key_ok", "yes")
                    .putString("setting_gesture_tb_up", "04")
                    .putString("setting_gesture_tb_down", "05")
                    .putString("setting_gesture_tb_left", "03")
                    .putString("setting_gesture_tb_right", "02")
                    .putString("setting_gesture_nav_up", "16")
                    .putString("setting_gesture_nav_down", "10")
                    .putString("setting_gesture_nav_left", "07")
                    .putString("setting_gesture_nav_right", "06")
                    .putString("setting_gesture_tabButton", "19")
                    .putString("setting_gesture_overViewButton", "18")
                    .putBoolean("sp_autofill", true)
                    .apply();
            ninjaWebView.setProfileDefaultValues();

            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
            String m = getString(R.string.app_intro_a) + " " +getString(R.string.app_intro_b);
            builder.setTitle(R.string.app_name);
            builder.setMessage(m);
            builder.setIcon(R.drawable.icon_web);
            builder.setPositiveButton(R.string.app_ok, (dialog, whichButton) -> dialog.cancel());
            AlertDialog dialog = builder.create();
            dialog.show();
            HelperUtils.setupDialog(context, dialog);
        }

        ninjaWebView.setBrowserController(this);
        ninjaWebView.setAlbumTitle(title, url);

        if (url.isEmpty()) ninjaWebView.loadUrl("about:blank");
        else ninjaWebView.loadUrl(url);

        if (currentAlbumController != null) {
            ninjaWebView.setPredecessor(currentAlbumController);
            //save currentAlbumController and use when TAB is closed via Back button
            int index = BrowserContainer.indexOf(currentAlbumController) + 1;
            BrowserContainer.add(ninjaWebView, index);
        }
        else BrowserContainer.add(ninjaWebView);

        if (!foreground) ninjaWebView.deactivate();
        else {
            hideOverview();
            ninjaWebView.setBrowserController(this);
            ninjaWebView.activate();
            dialogOverview.cancel();
            showAlbum(ninjaWebView);
        }
        View albumView = ninjaWebView.getAlbumView();
        tab_container.addView(albumView, WRAP_CONTENT, WRAP_CONTENT);
        updateOmniBox();
    }

    private synchronized void addAlbum(String title, final String url, final boolean foreground) {
        setWebView(title, url, foreground);
    }

    private void triggerRebirth(Context context) {
        sp.edit().putInt("restart_changed", 0).apply();
        sp.edit().putBoolean("restoreOnRestart", true).apply();
        Snackbar snackbar = Snackbar.make(ninjaWebView, R.string.toast_restart, Snackbar.LENGTH_SHORT);
        HelperUtils.makeSnackbarRound(snackbar);
        snackbar.setAction(context.getString(R.string.app_ok), (v -> {
            PackageManager packageManager = context.getPackageManager();
            Intent intent = packageManager.getLaunchIntentForPackage(context.getPackageName());
            assert intent != null;
            ComponentName componentName = intent.getComponent();
            Intent mainIntent = Intent.makeRestartActivityTask(componentName);
            context.startActivity(mainIntent);
            System.exit(0);
        }));
        snackbar.show();
    }
}