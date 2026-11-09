package de.baumann.browser.activity;

import static android.content.ContentValues.TAG;
import static android.os.Build.VERSION.SDK_INT;
import static android.os.Build.VERSION_CODES.TIRAMISU;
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
    private AlbumController currentAlbumController;
    private String overViewTab;

    private long newIcon;
    private long filterBy;
    private boolean filter;

    @SuppressLint("StaticFieldLeak")
    private static Context context;

    @SuppressLint("StaticFieldLeak")
    private static NinjaWebView ninjaWebView;

    public static Context getAppContext() {
        return BrowserActivity.context;
    }

    // ==========================================
    // BERECHTIGUNGEN (PERMISSIONS)
    // ==========================================
    private PermissionCallback activeCallback;

    private final ActivityResultLauncher<String> locationLauncher = this.registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), isGranted -> this.handleSystemResult(isGranted, "Standort"));

    private final ActivityResultLauncher<String> cameraLauncher = this.registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), isGranted -> this.handleSystemResult(isGranted, "Kamera"));

    private final ActivityResultLauncher<String> microphoneLauncher = this.registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), isGranted -> this.handleSystemResult(isGranted, "Mikrofon"));

    // Universelle Hilfsmethode, um den Code der 3 Einzelmethoden drastisch zu verkürzen
    private void checkAndRequestPermission(final String profileKey, final PermissionUtils.PermissionType type, final ActivityResultLauncher<String> launcher, final PermissionCallback callback) {
        if (this.sp.getBoolean(NinjaWebView.getProfile() + profileKey, false)) {
            if (PermissionUtils.hasPermission(this, type)) {
                callback.onPermissionResult(true);
            } else {
                activeCallback = callback;
                launcher.launch(PermissionUtils.getManifestString(type));
            }
        }
    }

    public void requestLocationPermission(final PermissionCallback callback) {
        this.checkAndRequestPermission("_location", PermissionUtils.PermissionType.LOCATION, this.locationLauncher, callback);
    }

    public void requestCameraPermission(final PermissionCallback callback) {
        this.checkAndRequestPermission("_camera", PermissionUtils.PermissionType.CAMERA, this.cameraLauncher, callback);
    }

    public void requestMicrophonePermission(final PermissionCallback callback) {
        this.checkAndRequestPermission("_microphone", PermissionUtils.PermissionType.MICROPHONE, this.microphoneLauncher, callback);
    }

    private void handleSystemResult(final boolean isGranted, final String name) {
        if (null != activeCallback) {
            this.activeCallback.onPermissionResult(isGranted);
            this.activeCallback = null;
        }
        if (!isGranted) {
            Toast.makeText(this, name + ": " + this.getString(R.string.app_permission), Toast.LENGTH_SHORT).show();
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

    private final ActivityResultLauncher<Intent> fileChooserLauncher = this.registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (null == mFilePathCallback) return;
                Uri[] results = null;
                if (Activity.RESULT_OK == result.getResultCode() && null != cameraPhotoUri) {
                    if (null != currentPhotoFile && this.currentPhotoFile.exists() && 0 < currentPhotoFile.length()) {
                        results = new Uri[]{this.cameraPhotoUri};
                    }
                }
                if (null == results && Activity.RESULT_OK == result.getResultCode() && null != result.getData()) {
                    Intent data = result.getData();
                    if (null != data.getData()) {
                        results = new Uri[]{data.getData()};
                    } else if (null != data.getClipData()) {
                        int count = data.getClipData().getItemCount();
                        results = new Uri[count];
                        for (int i = 0; i < count; i++) {
                            results[i] = data.getClipData().getItemAt(i).getUri();
                        }
                    }
                }
                this.mFilePathCallback.onReceiveValue(null != results ? results : new Uri[0]);
                this.mFilePathCallback = null;
                this.currentPhotoFile = null;
            }
    );

    // ==========================================
    // EIGENE HILFSKLASSEN & METHODEN
    // ==========================================
    private AlbumController nextAlbumController(final boolean next) {
        if (1 >= BrowserContainer.size()) return this.currentAlbumController;
        final List<AlbumController> list = BrowserContainer.list();
        int index = list.indexOf(this.currentAlbumController);
        if (next) {
            index = (index + 1) % list.size();
        } else {
            index = (0 > index - 1) ? list.size() - 1 : index - 1;
        }
        return list.get(index);
    }

    private class VideoCompletionListener implements MediaPlayer.OnCompletionListener, MediaPlayer.OnErrorListener {
        @Override
        public boolean onError(final MediaPlayer mp, final int what, final int extra) {
            return false;
        }
        @Override
        public void onCompletion(final MediaPlayer mp) {
            BrowserActivity.this.onHideCustomView();
        }
    }

    @Override
    public void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Basis-Initialisierungen & Themes
        this.activity = this;
        BrowserActivity.context = this;
        this.sp = PreferenceManager.getDefaultSharedPreferences(BrowserActivity.context);

        new BannerBlock(BrowserActivity.context);
        new AdBlock(BrowserActivity.context);
        HelperUtils.initTheme(this.activity);

        // 2. SharedPreferences Konfiguration & Flags
        if (this.sp.getBoolean("sp_screenOn", false)) {
            this.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        // Zuerst prüfen, ob das Profil zurückgesetzt werden muss
        if (this.sp.getBoolean("sp_standard_restart", false)) {
            this.sp.edit().putString("profile", "profileStandard").apply();
        }

        // Standard-Werte für diesen App-Start setzen
        this.sp.edit()
                .putInt("restart_changed", 0)
                .putBoolean("pdf_create", false)
                .putString("openBackground_dialog", "show")
                .apply();

        // Start-Tab festlegen
        switch (this.sp.getString("start_tab", "3")) {
            case "4" -> this.overViewTab = this.getString(R.string.album_title_history);
            case "5" -> this.overViewTab = this.getString(R.string.album_title_tab);
            default  -> this.overViewTab = this.getString(R.string.album_title_bookmarks);
        }

        // 3. UI-Layout & Kantenloses Design (Edge-to-Edge)
        EdgeToEdge.enable(this);
        this.setContentView(R.layout.activity_main);
        this.contentFrame = this.findViewById(R.id.main_content);

        final WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(this.getWindow(), this.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        this.findViewById(R.id.main).setBackgroundColor(ContextCompat.getColor(BrowserActivity.context, com.google.android.material.R.color.design_default_color_on_secondary));

        ViewCompat.setOnApplyWindowInsetsListener(this.findViewById(R.id.main), (v, insets) -> {
            final Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            final int keyboardHeight = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            final boolean isKeyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            final int paddingBottom = isKeyboardVisible ? keyboardHeight : systemBars.bottom;
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, paddingBottom);
            return insets;
        });

        // 4. Launcher & Dialoge initialisieren
        this.requestCameraPermissionLauncher = this.registerForActivityResult(new ActivityResultContracts.RequestPermission(), this::startCustomFileChooser);

        // Dialog: Übersicht
        final MaterialAlertDialogBuilder builderOverview = new MaterialAlertDialogBuilder(BrowserActivity.context);
        final View dialogViewOverview = View.inflate(BrowserActivity.context, R.layout.dialog_overview, null);
        builderOverview.setView(dialogViewOverview);
        this.dialogOverview = builderOverview.create();
        this.bottom_navigation = dialogViewOverview.findViewById(R.id.bottom_navigation);
        this.tab_container = dialogViewOverview.findViewById(R.id.listTabs);
        HelperUtils.setupDialog(BrowserActivity.context, this.dialogOverview);
        this.dialogOverview.show();

        // Dialog: Suche
        final MaterialAlertDialogBuilder builderSearch = new MaterialAlertDialogBuilder(BrowserActivity.context);
        this.dialogViewSearch = View.inflate(BrowserActivity.context, R.layout.dialog_search, null);
        builderSearch.setView(this.dialogViewSearch);
        this.dialogSearch = builderSearch.create();
        HelperUtils.setupDialog(BrowserActivity.context, this.dialogSearch);
        this.dialogSearch.show();

        // 5. Download Receiver (Hier ist dein stabiler Snackbar-Code!)
        final BroadcastReceiver downloadReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(final Context context, final Intent intent) {
                final String text = context.getString(R.string.app_done) + ". " + context.getString(R.string.menu_download) + "?";
                NinjaToast.show(context, text);
            }
        };

        final int flag = TIRAMISU <= Build.VERSION.SDK_INT ? Context.RECEIVER_EXPORTED : 0;
        this.registerReceiver(downloadReceiver, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), flag);

        // 6. Komponenten-Inits
        this.initOmniBox();
        this.initSearchOnSite();
        this.initOverview();
        this.hideSearch();

        // 7. Tabs aus den SharedPreferences wiederherstellen
        if (this.sp.getBoolean("sp_restoreTabs", false) || this.sp.getBoolean("sp_reloadTabs", false) || this.sp.getBoolean("restoreOnRestart", false)) {
            final String saveDefaultProfile = this.sp.getString("profile", "profileStandard");
            final String savedTabs = this.sp.getString("openTabs", "");

            if (!savedTabs.isEmpty()) {
                final ArrayList<String> openTabs = new ArrayList<>(Arrays.asList(TextUtils.split(savedTabs, "‚‗‚")));
                for (int counter = 0; counter < openTabs.size(); counter++) {
                    this.addAlbum(this.getString(R.string.app_name), openTabs.get(counter), 1 > BrowserContainer.size());
                }
            }
            this.sp.edit()
                    .putString("profile", saveDefaultProfile)
                    .putBoolean("restoreOnRestart", false)
                    .apply();
        }

        // 8. Zurück-Taste (OnBackPressed) Handler für moderne Geräte
        this.getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Ruft deine exakte Logik auf modernen Geräten auf
                BrowserActivity.this.executeBackPressLogic();
            }
        });
    }

    // Hier lebt exakt deine Logik, zentral an einem Ort
    private void executeBackPressLogic() {
        if (null != fullscreenHolder || null != customView || null != videoView) {
            Log.v(TAG, "FOSS Browser in fullscreen mode");
        } else if (VISIBLE == searchOnSiteLayout.getVisibility()) {
            this.searchOnSiteInput.setText("");
            this.searchOnSiteLayout.setVisibility(GONE);
            this.appBar.setVisibility(VISIBLE);
        } else if (BrowserActivity.ninjaWebView.canGoBack()) {
            this.sp.edit().putBoolean("backPressed", true).apply();
            BrowserActivity.ninjaWebView.goBack();
        } else {
            this.removeAlbum(this.currentAlbumController);
        }
    }

    // Der universelle Fallback für alle Android-Versionen (inklusive Android 15),
    // falls der Dispatcher das Event mal nicht abfängt (z. B. durch WebView-Fokus)
    @SuppressLint("GestureBackNavigation")
    @Override
    public boolean dispatchKeyEvent(final android.view.KeyEvent event) {
        if (KeyEvent.KEYCODE_BACK == event.getKeyCode()) {
            if (KeyEvent.ACTION_UP == event.getAction()) {
                // Führe die Browser-Logik aus
                this.executeBackPressLogic();
                return true; // Dem System sagen: Event erfolgreich verarbeitet!
            }
            // Mitzählen/Konsumieren des DOWN-Events, damit das System nicht doppelt feuert
            return true;
        }
        // Bei allen anderen Tasten arbeitet das System ganz normal weiter
        return super.dispatchKeyEvent(event);
    }



    @Override
    protected void onNewIntent(final Intent intent) {
        super.onNewIntent(intent);
        this.setIntent(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (1 == sp.getInt("restart_changed", 1)) {
            this.triggerRebirth(BrowserActivity.context);
        }
        if (this.sp.getBoolean("pdf_create", false)) {
            this.sp.edit().putBoolean("pdf_create", false).apply();
            final String text = this.getString(R.string.app_done) + ". " + this.getString(R.string.menu_download) +"?";
            NinjaToast.show(BrowserActivity.context, text);
        }
        final Intent intent = this.getIntent();
        if (null != intent && null != intent.getAction() && !intent.getAction().isEmpty()) {
            this.dispatchIntent(intent);
            intent.setAction("");
            intent.setData(null);
        }
    }

    @Override
    public void onDestroy() {
        DeleteUtils.checkAndExecuteAutoDelete(this.getApplicationContext());
        final NotificationManager notificationManager = (NotificationManager) this.getApplicationContext().getSystemService(NOTIFICATION_SERVICE);
        notificationManager.cancel(1);
        BrowserContainer.clear();
        if (!this.sp.getBoolean("sp_reloadTabs", false) || 1 == sp.getInt("restart_changed", 1)) {
            this.sp.edit().putString("openTabs", "").apply();
        }
        super.onDestroy();
    }

    @Override
    public boolean onKeyDown(final int keyCode, final KeyEvent event) {
        if (KeyEvent.KEYCODE_MENU == keyCode) {
            this.showOverflow(null, null, 0, BrowserActivity.ninjaWebView.getTitle(), BrowserActivity.ninjaWebView.getUrl(), null, null, 0);
        }
        return false;
    }

    @Override
    public synchronized void showAlbum(final AlbumController controller) {
        if (null == controller) return;

        // 1. Tab-Status umschalten
        if (null != currentAlbumController) this.currentAlbumController.deactivate();
        this.currentAlbumController = controller;
        this.currentAlbumController.activate();

        final View av = (View) controller;
        if (null != av.getBackground()) {
            this.contentFrame.setBackground(av.getBackground());
        }
        if (null != av.getParent()) {
            ((ViewGroup) av.getParent()).removeView(av);
        }

        // 2. Ansicht mit weicher Überblendung austauschen (falls mehrere Tabs offen sind)
        if (this.contentFrame.isLaidOut() && 0 < contentFrame.getChildCount() && 1 < BrowserContainer.size()) {
            final View oldView = this.contentFrame.getChildAt(0);
            oldView.animate()
                    .alpha(0f)
                    .setDuration(250)
                    .withEndAction(() -> this.contentFrame.removeView(oldView))
                    .start();

            av.setAlpha(0f);
            this.contentFrame.addView(av);
            av.animate().alpha(1f).setDuration(250).start();
        } else {
            // Sofortiger Austausch ohne Animation
            this.contentFrame.removeAllViews();
            this.contentFrame.addView(av);
            av.setAlpha(1f);
        }

        // 3. Adresszeile aktualisieren
        try {
            this.updateOmniBox(); } catch (final Exception ignored) {}
    }

    @Override
    public synchronized void removeAlbum(AlbumController controller) {
        // Fall A: Es ist nur noch ein einziger Tab offen
        if (1 >= BrowserContainer.size()) {
            if (!this.sp.getBoolean("sp_reopenLastTab", false)) {
                this.doubleTapsQuit();
            } else {
                final String favoriteUrl = this.sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki");
                BrowserActivity.ninjaWebView.loadUrl(Objects.requireNonNull(favoriteUrl));
            }
            this.updateOmniBox();
            return;
        }

        // Fall B: Mehrere Tabs sind offen -> Bestätigungs-Dialog abwarten
        this.closeTabConfirmation(() -> {
            // Ermitteln, welcher Tab als nächstes in den Fokus rückt
            final AlbumController predecessor = (controller == this.currentAlbumController)
                    ? ((NinjaWebView) controller).getPredecessor()
                    : this.currentAlbumController;

            this.tab_container.removeView(controller.getAlbumView());
            int index = BrowserContainer.indexOf(controller);
            BrowserContainer.remove(controller);

            // Vorgänger-Tab reaktivieren, falls er noch im Speicher existiert
            if (null != predecessor && -1 != BrowserContainer.indexOf(predecessor)) {
                this.showAlbum(predecessor);
            } else {
                // Fallback: Den mathematisch nächsten Tab fokussieren
                if (index >= BrowserContainer.size()) index = BrowserContainer.size() - 1;
                this.showAlbum(BrowserContainer.get(index));
            }
        });

        this.updateOmniBox();
    }

    @Override
    public synchronized void updateProgress(final int progress) {
        assert null != progressBar;
        if (BrowserActivity.ninjaWebView.isForeground()) {
            if (100 > progress) {
                this.progressBar.setVisibility(VISIBLE);
                this.progressBar.setProgressCompat(progress, true);
            } else {
                this.updateOmniBox();
            }
        }
    }

    @Override
    public void showFileChooser(final ValueCallback<Uri[]> filePathCallback) {
        if (null != mFilePathCallback) {
            this.mFilePathCallback.onReceiveValue(null);
        }
        this.mFilePathCallback = filePathCallback;
        this.checkPermissionAndProceed();
    }
    private void checkPermissionAndProceed() {
        if (PermissionUtils.hasPermission(this, PermissionUtils.PermissionType.CAMERA)) {
            this.startCustomFileChooser(true);
        } else {
            final String cameraPermission = PermissionUtils.getManifestString(PermissionUtils.PermissionType.CAMERA);
            this.requestCameraPermissionLauncher.launch(cameraPermission);
        }
    }
    private void startCustomFileChooser(final boolean includeCamera) {
        final Intent pickIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pickIntent.addCategory(Intent.CATEGORY_OPENABLE);
        pickIntent.setType("*/*");

        final String[] mimeTypes = {"image/*", "video/*", "*/*"};
        pickIntent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
        pickIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);

        final Intent chooserIntent;
        if (includeCamera) {
            final Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            this.setupCameraUri();
            if (null != cameraPhotoUri) {
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, this.cameraPhotoUri);
                chooserIntent = Intent.createChooser(pickIntent, null);
                chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{takePictureIntent});
            } else {
                chooserIntent = Intent.createChooser(pickIntent, null);
            }
        } else {
            android.widget.Toast.makeText(this, "abgelehnt.", android.widget.Toast.LENGTH_LONG).show();
            chooserIntent = Intent.createChooser(pickIntent, null);
        }
        this.fileChooserLauncher.launch(chooserIntent);
    }
    private void setupCameraUri() {
        try {
            this.currentPhotoFile = this.createImageFile();
            this.cameraPhotoUri = FileProvider.getUriForFile(this, "de.baumann.browser.fileprovider", this.currentPhotoFile);
        } catch (final IOException e) {
            Log.e("Upload", "Fehler beim Erstellen der Kamera-Datei", e);
            this.currentPhotoFile = null;
            this.cameraPhotoUri = null;
        }
    }
    private File createImageFile() throws IOException {
        final String imageFileName = "JPEG_" + System.currentTimeMillis() + "_";
        final File storageDir = this.getCacheDir();
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }
    @Override
    public void onShowCustomView(final View view, final WebChromeClient.CustomViewCallback callback) {
        if (null == view) return;
        if (null != customView && null != callback) {
            callback.onCustomViewHidden();
            return;
        }
        this.customView = view;
        this.fullscreenHolder = new FrameLayout(BrowserActivity.context);
        this.fullscreenHolder.addView(
                this.customView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                ));
        final FrameLayout decorView = (FrameLayout) this.getWindow().getDecorView();
        decorView.addView(
                this.fullscreenHolder,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                ));
        this.customView.setKeepScreenOn(true);
        ((View) this.currentAlbumController).setVisibility(GONE);
        this.setCustomFullscreen(true);

        if (view instanceof FrameLayout) {
            if (((FrameLayout) view).getFocusedChild() instanceof VideoView) {
                this.videoView = (VideoView) ((FrameLayout) view).getFocusedChild();
                this.videoView.setOnErrorListener(new VideoCompletionListener());
                this.videoView.setOnCompletionListener(new VideoCompletionListener());
            }
        }
    }

    @Override
    public void onHideCustomView() {
        final FrameLayout decorView = (FrameLayout) this.getWindow().getDecorView();
        decorView.removeView(this.fullscreenHolder);
        this.customView.setKeepScreenOn(false);
        ((View) this.currentAlbumController).setVisibility(VISIBLE);
        this.setCustomFullscreen(false);
        this.fullscreenHolder = null;
        this.customView = null;
        if (null != videoView) {
            this.videoView.setOnErrorListener(null);
            this.videoView.setOnCompletionListener(null);
            this.videoView = null; }
        this.contentFrame.requestFocus();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void initOverview() {
        this.listView = this.dialogOverview.findViewById(R.id.list_overView);

        final AtomicInteger intPage = new AtomicInteger();
        // 1. Theme-Farben für Badges auslesen
        final TypedValue typedValue = new TypedValue();
        BrowserActivity.context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorPrimaryInverse, typedValue, true);
        final int color = typedValue.data;
        final TypedValue typedValue2 = new TypedValue();
        BrowserActivity.context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorOnSurface, typedValue2, true);
        final int color2 = typedValue2.data;
        // 2. Tab-Badge konfigurieren
        final var pageZeroBadge = this.bottom_navigation.getOrCreateBadge(R.id.page_0);
        pageZeroBadge.setBackgroundColor(color);
        pageZeroBadge.setBadgeTextColor(color2);
        pageZeroBadge.setHorizontalOffset(0);
        pageZeroBadge.setVerticalOffset(0);

        if (1 < BrowserContainer.size()) {
            pageZeroBadge.setNumber(BrowserContainer.size());
        }
        // 3. Navigation-Listener für die Übersicht festlegen
        this.bottom_navigation.setOnItemSelectedListener(menuItem -> {

            final View scrollDividerBottom = this.dialogOverview.findViewById(R.id.scrollDividerBottom);
            final View scrollDividerTop = this.dialogOverview.findViewById(R.id.scrollDividerTop);
            final NestedScrollView scrollViewTabs = this.dialogOverview.findViewById(R.id.scrollViewTabs);
            assert null != scrollDividerBottom;
            assert null != scrollDividerTop;
            assert null != scrollViewTabs;
            HelperUtils.setupDialogDividers(this.listView, scrollDividerTop, scrollDividerBottom);

            final int itemId = menuItem.getItemId();

            // REITER A: Offene Tabs (Page 0)
            if (itemId == R.id.page_0) {
                this.fab_overview.setImageResource(R.drawable.icon_tab);
                this.overViewTab = this.getString(R.string.album_title_tab);
                intPage.set(R.id.page_0);
                this.listView.setVisibility(GONE);
                this.tab_container.setVisibility(VISIBLE);
                scrollDividerTop.setVisibility(GONE);
                scrollDividerBottom.setVisibility(GONE);
            }
            // REITER B: Lesezeichen (Page 2)
            else if (itemId == R.id.page_2) {
                final RecordAction action = new RecordAction(BrowserActivity.context);
                try {
                    action.open(true);
                    final boolean isBookmarked = action.checkUrl(BrowserActivity.ninjaWebView.getUrl(), RecordUnit.TABLE_BOOKMARK);
                    this.fab_overview.setImageResource(isBookmarked ? R.drawable.icon_bookmark_added : R.drawable.icon_bookmark);
                } catch (final Exception e) {
                    Log.e(TAG, "Bookmark action error: " + e);
                } finally {
                    action.close();
                }
                this.overViewTab = this.getString(R.string.album_title_bookmarks);
                intPage.set(R.id.page_2);
                this.listView.setVisibility(VISIBLE);
                this.tab_container.setVisibility(GONE);

                action.open(false);
                final List<Record> bookmarkList = action.listBookmark(this.activity, this.filter, this.filterBy);
                action.close();

                this.adapter = new AdapterRecord(BrowserActivity.context, bookmarkList);
                this.listView.setAdapter(this.adapter);
                this.adapter.notifyDataSetChanged();
                this.filter = false;
                this.listView.setOnItemClickListener((parent, view, position, id) -> {
                    BrowserActivity.ninjaWebView.loadUrl(bookmarkList.get(position).getUrl());
                    this.hideOverview();
                });

                this.listView.setOnItemLongClickListener((parent, view, position, id) -> {
                    this.showOverflow(this.dialogOverview, this.listView, 3, bookmarkList.get(position).getTitle(), bookmarkList.get(position).getUrl(), this.adapter, bookmarkList, position); // Korrigiert: getUrl() statt getURL()
                    return true;
                });

            }
            // REITER C: Verlauf / Chronik (Page 3)
            else if (itemId == R.id.page_3) {
                this.fab_overview.setImageResource(R.drawable.icon_history);
                this.overViewTab = this.getString(R.string.album_title_history);
                intPage.set(R.id.page_3);
                this.listView.setVisibility(VISIBLE);
                this.tab_container.setVisibility(GONE);

                final RecordAction action = new RecordAction(BrowserActivity.context);
                action.open(false);
                final List<Record> historyList = action.listHistory(BrowserActivity.context);
                action.close();
                //noinspection NullableProblems
                this.adapter = new AdapterRecord(BrowserActivity.context, historyList) {
                    @Override
                    public View getView(final int position, final View convertView, @NonNull final ViewGroup parent) {
                        final View v = super.getView(position, convertView, parent);
                        v.findViewById(R.id.dateView).setVisibility(VISIBLE);
                        return v;
                    }
                };
                this.listView.setAdapter(this.adapter);
                this.adapter.notifyDataSetChanged();
                this.listView.setOnItemClickListener((parent, view, position, id) -> {
                    BrowserActivity.ninjaWebView.loadUrl(historyList.get(position).getUrl());
                    this.hideOverview();
                });
                this.listView.setOnItemLongClickListener((parent, view, position, id) -> {
                    this.showOverflow(this.dialogOverview, this.listView, 4, historyList.get(position).getTitle(), historyList.get(position).getUrl(), this.adapter, historyList, position);
                    return true;
                });
            }
            // REITER D: Optionen-Menü (Page 4)
            else if (itemId == R.id.page_4) {
                final PopupMenu popup = new PopupMenu(this, this.bottom_navigation.findViewById(R.id.page_2));
                popup.setForceShowIcon(true);
                popup.setOnDismissListener(menu -> this.setSelectedTab());

                final int currentSelected = this.bottom_navigation.getSelectedItemId();
                if (currentSelected == R.id.page_0) popup.inflate(R.menu.menu_help);
                else if (currentSelected == R.id.page_2) popup.inflate(R.menu.menu_list_bookmark);
                else if (currentSelected == R.id.page_3) popup.inflate(R.menu.menu_list_history);

                popup.setOnMenuItemClickListener(item -> {
                    final int id = item.getItemId();

                    if (id == R.id.menu_delete) {
                        final Snackbar snackbarBottom = Snackbar.make(this.bottom_navigation, R.string.hint_database, Snackbar.LENGTH_SHORT);
                        HelperUtils.makeSnackbarRound(snackbarBottom);
                        snackbarBottom.setAction(BrowserActivity.context.getString(R.string.app_ok), v -> {
                            if (this.overViewTab.equals(this.getString(R.string.album_title_bookmarks))) {
                                BrowserUnit.clearBookmark(BrowserActivity.context);
                                this.bottom_navigation.setSelectedItemId(R.id.page_2);
                            } else if (this.overViewTab.equals(this.getString(R.string.album_title_history))) {
                                BrowserUnit.clearHistory(BrowserActivity.context);
                                this.bottom_navigation.setSelectedItemId(R.id.page_3);
                            }
                        });
                        snackbarBottom.show();
                    } else if (id == R.id.menu_sortName) {
                        this.sp.edit().putString("sort_bookmark", "title").putBoolean("sort_bookmarkDomain", false).apply();
                        this.bottom_navigation.setSelectedItemId(R.id.page_2);
                    } else if (id == R.id.menu_sortIcon) {
                        this.sp.edit().putString("sort_bookmark", "time").putBoolean("sort_bookmarkDomain", false).apply();
                        this.bottom_navigation.setSelectedItemId(R.id.page_2);
                    } else if (id == R.id.menu_sortDate) {
                        this.sp.edit().putBoolean("sort_historyDomain", false).apply();
                        this.bottom_navigation.setSelectedItemId(R.id.page_3);
                    } else if (id == R.id.menu_sortDomain) {
                        if (this.overViewTab.equals(this.getString(R.string.album_title_bookmarks))) {
                            this.sp.edit().putBoolean("sort_bookmarkDomain", true).apply();
                            this.bottom_navigation.setSelectedItemId(R.id.page_2);
                        } else if (this.overViewTab.equals(this.getString(R.string.album_title_history))) {
                            this.sp.edit().putBoolean("sort_historyDomain", true).apply();
                            this.bottom_navigation.setSelectedItemId(R.id.page_3);
                        }
                    } else if (id == R.id.menu_filter) {
                        this.showDialogFilter();
                    } else if (id == R.id.menu_help) {
                        final Uri webpage = Uri.parse("https://codeberg.org");
                        BrowserUnit.intentURL(this, webpage);
                    }
                    return true;
                });
                popup.show();
            }
            return true;
        });
        // 4. Long-Click-Geste für das Lesezeichen-Icon konfigurieren
        final View pageTwoView = this.bottom_navigation.findViewById(R.id.page_2);
        if (null != pageTwoView) {
            pageTwoView.setOnLongClickListener(v -> {
                this.showDialogFilter();
                return true;
            });
        }
        this.setSelectedTab();
    }

    // ==========================================
    // OMNIBOX ANIMATIONS-HILFSMETHODE
    // ==========================================
    private void animateAppBar(final View appBar, final View buttons, final float translationY) {
        final ObjectAnimator animAppBar = ObjectAnimator.ofFloat(appBar, View.TRANSLATION_Y, translationY);
        final ObjectAnimator animButtons = ObjectAnimator.ofFloat(buttons, View.TRANSLATION_Y, translationY);
        final AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(animAppBar, animButtons);
        animatorSet.setDuration(250);
        animatorSet.start();
    }

    // ==========================================
    // OMNIBOX INITIALISIERUNG (TEIL 1 & 2)
    // ==========================================
    @SuppressLint({"ClickableViewAccessibility", "UnsafeOptInUsageError"})
    private void initOmniBox() {
        this.appBar = this.findViewById(R.id.appBar);
        this.appBar_title = this.findViewById(R.id.appBar_title);
        this.contentView = this.findViewById(android.R.id.content);
        this.appBar_buttons = this.findViewById(R.id.appBar_buttons);
        final FloatingActionButton fab_showAppBar = this.findViewById(R.id.fab_showAppBar);

        fab_showAppBar.setOnClickListener(v1 -> {
            this.sp.edit().putBoolean("hideToolbar", false).apply();
            this.appBar.setVisibility(VISIBLE);
            this.animateAppBar(this.appBar, this.appBar_buttons, 0f);
            this.animateAppBar(this.searchOnSiteLayout, this.appBar_buttons, 0f);
        });

        fab_showAppBar.setOnLongClickListener(v -> {
            fab_showAppBar.setEnabled(false);
            fab_showAppBar.animate()
                    .alpha(0f).scaleX(0f).scaleY(0f)
                    .setDuration(250)
                    .withEndAction(() -> {
                        fab_showAppBar.setVisibility(INVISIBLE);

                        final Runnable fadeInAction = () -> {
                            fab_showAppBar.setVisibility(VISIBLE);
                            fab_showAppBar.animate()
                                    .alpha(1f).scaleX(1f).scaleY(1f)
                                    .setDuration(250)
                                    .withEndAction(() -> fab_showAppBar.setEnabled(true))
                                    .start();
                        };

                        fab_showAppBar.postDelayed(fadeInAction, 5000);
                        fab_showAppBar.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                            @Override
                            public void onViewAttachedToWindow(@NonNull final View v) {}
                            @Override
                            public void onViewDetachedFromWindow(@NonNull final View v) {
                                fab_showAppBar.removeCallbacks(fadeInAction);
                                fab_showAppBar.removeOnAttachStateChangeListener(this);
                            }
                        });
                    })
                    .start();
            return true;
        });

        this.appBar.setOnClickListener(view -> {
            this.initSearch();
            this.sp.edit().putString("sp_search_customSearches", "").apply();
            this.search_input.setText(BrowserActivity.ninjaWebView.getUrl());
            this.dialogSearch.show();
            HelperUtils.showSoftKeyboard(this.search_input);
        });

        this.appBar.setOnLongClickListener(v -> {
            this.sp.edit().putBoolean("hideToolbar", true).apply();
            this.animateAppBar(this.appBar, this.appBar_buttons, 275f);
            this.animateAppBar(this.searchOnSiteLayout, this.appBar_buttons, 275f);
            return true;
        });

        this.fab_menu = this.findViewById(R.id.fab_menu);
        this.fab_menu.setOnClickListener(view -> this.showOverflow(null, null, 0, BrowserActivity.ninjaWebView.getTitle(), BrowserActivity.ninjaWebView.getUrl(), null, null, 0));
        this.fab_menu.setOnLongClickListener(view -> {
            this.performGesture("setting_gesture_tabButton", BrowserActivity.ninjaWebView.getUrl());
            return true;
        });

        this.fab_overview = this.findViewById(R.id.fab_overview);
        this.fab_overview.setOnClickListener(v -> this.showOverview());
        this.fab_overview.setOnLongClickListener(v -> {
            this.performGesture("setting_gesture_overViewButton", BrowserActivity.ninjaWebView.getUrl());
            return true;
        });

        this.list_search = this.dialogViewSearch.findViewById(R.id.list_search);
        this.progressBar = this.findViewById(R.id.menu_progress_bar);
        this.badgeDrawable = BadgeDrawable.create(BrowserActivity.context);

        final TypedValue typedValue = new TypedValue();
        BrowserActivity.context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorPrimaryInverse, typedValue, true);
        this.badgeDrawable.setBackgroundColor(typedValue.data);
        BrowserActivity.context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorOnSurface, typedValue, true);
        this.badgeDrawable.setBadgeTextColor(typedValue.data);
        this.badgeDrawable.setHorizontalOffsetWithText(56);
        this.badgeDrawable.setVerticalOffset(56);

        this.fab_overview.setOnTouchListener(new SwipeTouchListener(BrowserActivity.context) {
            public void onSwipeTop() {
                BrowserActivity.this.performGesture("setting_gesture_tb_up", BrowserActivity.ninjaWebView.getUrl());
                BrowserActivity.this.hideOverview(); }
            public void onSwipeBottom() {
                BrowserActivity.this.performGesture("setting_gesture_tb_down", BrowserActivity.ninjaWebView.getUrl());
                BrowserActivity.this.hideOverview(); }
            public void onSwipeRight() {
                BrowserActivity.this.performGesture("setting_gesture_tb_right", BrowserActivity.ninjaWebView.getUrl());
                BrowserActivity.this.hideOverview(); }
            public void onSwipeLeft() {
                BrowserActivity.this.performGesture("setting_gesture_tb_left", BrowserActivity.ninjaWebView.getUrl());
                BrowserActivity.this.hideOverview(); }
        });

        this.fab_menu.setOnTouchListener(new SwipeTouchListener(BrowserActivity.context) {
            public void onSwipeTop() {
                BrowserActivity.this.performGesture("setting_gesture_nav_up", BrowserActivity.ninjaWebView.getUrl());
                BrowserActivity.this.hideOverflow(); }
            public void onSwipeBottom() {
                BrowserActivity.this.performGesture("setting_gesture_nav_down", BrowserActivity.ninjaWebView.getUrl());
                BrowserActivity.this.hideOverflow(); }
            public void onSwipeRight() {
                BrowserActivity.this.performGesture("setting_gesture_nav_right", BrowserActivity.ninjaWebView.getUrl());
                BrowserActivity.this.hideOverflow(); }
            public void onSwipeLeft() {
                BrowserActivity.this.performGesture("setting_gesture_nav_left", BrowserActivity.ninjaWebView.getUrl());
                BrowserActivity.this.hideOverflow(); }
        });

        final TextInputLayout search_textField = this.dialogViewSearch.findViewById(R.id.search_textField);
        search_textField.setStartIconOnClickListener(v -> {
            if (Objects.requireNonNull(this.search_input.getText()).toString().isEmpty()) {
                this.hideSearch();
            } else {
                this.search_input.setText("");
            }
        });

        search_textField.setEndIconOnLongClickListener(v -> {
            final String query = Objects.requireNonNull(this.search_input.getText()).toString().trim();
            if (!query.isEmpty() && !query.equals(BrowserActivity.ninjaWebView.getUrl())) {
                this.showDialogCustomSearches(query);
            } else {
                NinjaToast.show(this, R.string.toast_input_empty);
            }
            return false;
        });

        search_textField.setEndIconOnClickListener(v -> this.handleFinalSearch(Objects.requireNonNull(this.search_input.getText()).toString().trim()));

        this.search_input = this.dialogViewSearch.findViewById(R.id.search_input);
        this.search_input.setOnEditorActionListener((v, actionId, event) -> {
            this.handleFinalSearch(Objects.requireNonNull(this.search_input.getText()).toString().trim());
            return true;
        });

        BrowserActivity.context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorOnSurface, typedValue, true);
        final ColorStateList colorActive = ColorStateList.valueOf(typedValue.data);
        final ColorStateList colorInactive = ColorStateList.valueOf(Color.GRAY);

        this.search_input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(final CharSequence s, final int start, final int count, final int after) {}

            @Override
            public void onTextChanged(final CharSequence s, final int start, final int before, final int count) {
                if (null == s) return;
                final ColorStateList tint = (!TextUtils.isEmpty(s)) ? colorActive : colorInactive;
                search_textField.setStartIconTintList(tint);
                search_textField.setEndIconTintList(tint);
                BrowserActivity.this.adapterSearch.getFilter().filter(s);
                BrowserActivity.this.sp.edit().putString("searchInput", s.toString()).apply();
            }

            @Override
            public void afterTextChanged(final Editable s) {}
        });
    }

    // ==========================================
    // FINALE SUCHABFRAGE AUSFÜHREN
    // ==========================================
    private void handleFinalSearch(final String query) {
        if (!query.isEmpty() && !query.equals(BrowserActivity.ninjaWebView.getUrl())) {
            this.hideSearch();
            BrowserActivity.ninjaWebView.loadUrl(query);
        } else {
            NinjaToast.show(this, R.string.toast_input_empty);
        }
    }

    @SuppressLint("UnsafeOptInUsageError")
    public void updateOmniBox() {
        // 1. Sicheres Casting und Early Return
        if (!(this.currentAlbumController instanceof NinjaWebView)) return;
        BrowserActivity.ninjaWebView = (NinjaWebView) this.currentAlbumController;

        final String url = BrowserActivity.ninjaWebView.getUrl();
        BrowserActivity.ninjaWebView.initPreferences(url);
        this.saveOpenedTabs();

        // 2. String-Vergleich umdrehen, um NPEs zu vermeiden
        if (this.getString(R.string.album_title_bookmarks).equals(this.overViewTab)) {
            // OPTIMIERUNGSHINWEIS: Dieser Block sollte idealerweise in einen Hintergrund-Thread (z.B. Executor oder Coroutine) ausgelagert werden.
            final RecordAction action = new RecordAction(BrowserActivity.context);
            try {
                action.open(true);
                final boolean isBookmarked = action.checkUrl(url, RecordUnit.TABLE_BOOKMARK);
                this.fab_overview.setImageResource(isBookmarked ? R.drawable.icon_bookmark_added : R.drawable.icon_bookmark);
            } catch (final Exception e) {
                Log.e("BrowserActivity", "Bookmark-Check Error: " + e.getMessage());
            } finally {
                action.close();
            }
        }

        this.searchOnSiteLayout.setVisibility(GONE);
        this.appBar.setVisibility(VISIBLE);
        this.searchOnSiteInput.setText("");

        // 3. View-Referenzen einmalig außerhalb der Bedingung holen
        final int tabCount = BrowserContainer.size();
        final boolean showBadge = 1 < tabCount;
        this.badgeDrawable.setVisible(showBadge);
        if (showBadge) {
            this.badgeDrawable.setNumber(tabCount);
        }
        BadgeUtils.attachBadgeDrawable(this.badgeDrawable, this.fab_overview);
        this.bottom_navigation.getOrCreateBadge(R.id.page_0).setNumber(tabCount);

        // 4. Strukturierter Null-Check für URL und Sichtbarkeit
        if (null != url && BrowserActivity.ninjaWebView.isForeground()) {
            this.setProfileIcon(this.fab_menu, url);
            final String title = BrowserActivity.ninjaWebView.getTitle();
            this.appBar_title.setText(TextUtils.isEmpty(title) ? HelperUtils.domain(url) : title);
            final TextView overflowURL = this.findViewById(R.id.appbar_URL);
            if (null != overflowURL) {
                overflowURL.setText(url);
                HelperUtils.setHighlightedText(BrowserActivity.context, overflowURL, HelperUtils.domain(url), url);
            }
            Handler handler = new Handler(Looper.getMainLooper());
            handler.postDelayed(() -> {
                FaviconHelper.setFavicon(BrowserActivity.context, this.contentView, url, R.id.icon_start, R.drawable.icon_image_broken);
                this.progressBar.setVisibility(GONE);
            }, 250); // Hier endet das postDelayed mit der Zeitangabe
        }
    }

    public void reloadWebview () {
        BrowserActivity.ninjaWebView.reload();
    }

    private void initSearchOnSite () {
        this.searchOnSiteLayout = this.findViewById(R.id.searchOnSiteLayout);
        this.searchOnSiteInput = this.findViewById(R.id.searchOnSite_input);

        final Button searchOnSite_buttonHide = this.findViewById(R.id.searchOnSite_buttonHide);
        searchOnSite_buttonHide.setOnClickListener(v -> {
            this.sp.edit().putBoolean("hideToolbar", true).apply();
            this.animateAppBar(this.appBar, this.appBar_buttons, 275f);
            this.animateAppBar(this.searchOnSiteLayout, this.appBar_buttons, 275f);
        });
        final Button searchOnSite_buttonClose = this.findViewById(R.id.searchOnSite_buttonClose);
        final TextInputLayout searchOnSite_textField  = this.findViewById(R.id.searchOnSite_textField);
        assert null != searchOnSite_textField;
        searchOnSite_buttonClose.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(this.searchOnSiteInput.getText())) this.searchOnSiteInput.setText("");
            else {
                final InputMethodManager imm = (InputMethodManager) this.getSystemService(INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(this.searchOnSiteInput.getWindowToken(), 0);
                this.searchOnSiteLayout.setVisibility(GONE);
                this.appBar.setVisibility(VISIBLE);
            }
        });
        searchOnSite_textField.setStartIconOnClickListener(v -> ((NinjaWebView) this.currentAlbumController).findNext(false));
        searchOnSite_textField.setEndIconOnClickListener(v -> ((NinjaWebView) this.currentAlbumController).findNext(true));
        this.searchOnSiteInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(final CharSequence s, final int start, final int count, final int after) { }
            @Override
            public void onTextChanged(final CharSequence s, final int start, final int before, final int count) { }
            @Override
            public void afterTextChanged(final Editable s) { if (null != currentAlbumController) ((NinjaWebView) BrowserActivity.this.currentAlbumController).findAllAsync(s.toString()); }
        });
    }
    public void initSearch() {

        final View scrollDividerBottom = this.dialogViewSearch.findViewById(R.id.scrollDividerBottom);
        final View scrollDividerTop = this.dialogViewSearch.findViewById(R.id.scrollDividerTop);
        assert null != scrollDividerBottom;
        assert null != scrollDividerTop;
        HelperUtils.setupDialogDividers(this.list_search, scrollDividerTop, scrollDividerBottom);

        final RecordAction action = new RecordAction(this);
        final List<Record> list = action.listEntries(this.activity);
        this.adapterSearch = new AdapterSearch(this, R.layout.item_list, list);

        // 1. ListView so konfigurieren, dass sie am Boden klebt
        this.list_search.setStackFromBottom(true);
        this.list_search.setTranscriptMode(ListView.TRANSCRIPT_MODE_ALWAYS_SCROLL);

        this.list_search.setAdapter(this.adapterSearch);
        this.list_search.setTextFilterEnabled(true);

        // 2. Klick-Listener optimiert (Daten direkt aus dem Adapter lesen)
        this.list_search.setOnItemClickListener((parent, view, position, id) -> {
            this.hideSearch();
            final AdapterSearch.CompleteItem item = (AdapterSearch.CompleteItem) this.adapterSearch.getItem(position);
            BrowserActivity.ninjaWebView.loadUrl(item.getUrl()); // Nutzt die URL direkt aus dem Objekt statt aus der View
        });

        this.list_search.setOnItemLongClickListener((adapterView, view, position, id) -> {
            final AdapterSearch.CompleteItem item = (AdapterSearch.CompleteItem) this.adapterSearch.getItem(position);
            this.showOverflow(this.dialogSearch, this.list_search, 2, item.getTitle(), item.getUrl(), null, null, 0);
            return true;
        });
    }
    
    private void showOverview() {
        this.initOverview();
        this.dialogOverview.show();
    }

    public void hideSearch() {
        this.dialogSearch.cancel();
        try {
            this.dialogCustomSearches.cancel();} catch (final Exception e) {Log.i(TAG, "dialogCustomSearches:" + e);}
    }

    public void hideOverview() {
        this.dialogOverview.cancel();
    }

    private void setSelectedTab() {
        if (this.overViewTab.equals(this.getString(R.string.album_title_tab))) this.bottom_navigation.setSelectedItemId(R.id.page_0);
        else if (this.overViewTab.equals(this.getString(R.string.album_title_bookmarks)))
            this.bottom_navigation.setSelectedItemId(R.id.page_2);
        else if (this.overViewTab.equals(this.getString(R.string.album_title_history))) this.bottom_navigation.setSelectedItemId(R.id.page_3);
    }

    public void hideOverflow () {
        try {
            this.dialog_overflow.cancel();} catch (final Exception e) {Log.i(TAG, "Overflow already closed:" + e);}
    }
    private List<MenuItem> loadSelectedFromStorage() {
        final SharedPreferences prefs = this.getSharedPreferences(Settings_Menu.PREF_NAME, MODE_PRIVATE);
        final String jsonString = prefs.getString(Settings_Menu.KEY_LIST, null);
        final List<MenuItem> selected = new ArrayList<>();

        if (null != jsonString) {
            try {
                final org.json.JSONArray jsonArray = new org.json.JSONArray(jsonString);
                for (int i = 0; i < jsonArray.length(); i++) {
                    final org.json.JSONObject jsonObject = jsonArray.getJSONObject(i);
                    if (jsonObject.optBoolean("isSelected", true)) {

                        // SPRACHSICHER: Wir holen uns die ID und den Titel direkt
                        final String title = jsonObject.optString("title", "");
                        int iconResId = jsonObject.optInt("iconResId", 0);

                        // Falls beim ersten Laden das Icon im JSON noch 0 ist,
                        // mappen wir es einmalig sicher über den Ressourcen-String-Key statt dem übersetzten Text.
                        if (0 == iconResId) {
                            iconResId = this.getIconByResourceKey(title);
                        }

                        selected.add(new MenuItem(title, iconResId, true));
                    }
                }
            } catch (final org.json.JSONException e) {
                android.util.Log.e("Storage", "Fehler beim Laden der Selektionen", e);
            }
        }
        return selected;
    }

    public void removeItemByIcon(final int targetIconResId, final List<MenuItem> selectedItemsList, final AdapterMenu adapter) {
        int indexToRemove = -1;
        // 1. Position des Elements anhand der Icon-ID im aktuellen Grid finden
        for (int i = 0; i < selectedItemsList.size(); i++) {
            if (selectedItemsList.get(i).getIconResId() == targetIconResId) {
                indexToRemove = i;
                break;
            }
        }
        // Wenn das Element im aktuellen Grid existiert
        if (-1 != indexToRemove) {
            // 2. Aus der Liste für die Anzeige entfernen
            selectedItemsList.remove(indexToRemove);
            // 3. Den Adapter über das Entfernen informieren (zeigt eine schöne Animation)
            if (null != adapter) {
                adapter.notifyItemRemoved(indexToRemove);
            }
        }
    }

    /**
     * Ersetzt dein altes getIconForTitle.
     * Falls du Einträge initial mappen musst, übergibst du hier am besten
     * den unübersetzbaren XML-Namen (z.B. "menu_openFav") statt dem übersetzten Text!
     */
    private int getIconByResourceKey(final String resourceKey) {
        if (null == resourceKey) return 0;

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

    private void setupEditSubMenu(final String title, final String url, final List<Record> recordList, final int location, final RecordAction action) {
        final MaterialAlertDialogBuilder builderSubMenuEdit = new MaterialAlertDialogBuilder(BrowserActivity.context);
        final View dialogViewSubMenu = View.inflate(BrowserActivity.context, R.layout.dialog_edit, null);

        final TextInputLayout editBottomLayout = dialogViewSubMenu.findViewById(R.id.editBottomLayout);
        final TextInputLayout editTopLayout = dialogViewSubMenu.findViewById(R.id.editTopLayout);
        editBottomLayout.setHint(this.activity.getString(R.string.dialog_URL_hint));
        editTopLayout.setHint(this.activity.getString(R.string.dialog_title_hint));

        final EditText editTop = dialogViewSubMenu.findViewById(R.id.editTop);
        final EditText editBottom = dialogViewSubMenu.findViewById(R.id.editBottom);
        editTop.setText(title);
        editBottom.setText(url);

        final MaterialCardView ib_icon = dialogViewSubMenu.findViewById(R.id.editIcon);
        final boolean isBookmark = this.overViewTab.equals(this.getString(R.string.album_title_bookmarks));
        ib_icon.setVisibility(isBookmark ? VISIBLE : GONE);

        ib_icon.setOnClickListener(v -> {
            final MaterialAlertDialogBuilder builderFilter = new MaterialAlertDialogBuilder(BrowserActivity.context);
            final View dialogViewFilter = View.inflate(BrowserActivity.context, R.layout.dialog_menu, null);
            builderFilter.setView(dialogViewFilter);
            builderFilter.setTitle(R.string.setting_filter).setIcon(R.drawable.icon_filter);

            final AlertDialog dialogFilter = builderFilter.create();
            dialogFilter.show();
            HelperUtils.setupDialog(BrowserActivity.context, dialogFilter);
            dialogViewFilter.findViewById(R.id.item_CardViewItem).setVisibility(GONE);

            final GridView menuEditFilter = dialogViewFilter.findViewById(R.id.menu_grid);
            List<GridItem> menuEditFilterList = new LinkedList<>();
            this.sp.edit().putString("showFilterDialogX", "true").apply();
            HelperUtils.addFilterItems(this.activity, menuEditFilterList);

            final int spacing = BrowserActivity.context.getResources().getDimensionPixelSize(R.dimen.spacing_small);
            final AdapterGrid menuEditFilterAdapter = new AdapterGrid(BrowserActivity.context, menuEditFilterList);
            menuEditFilter.setNumColumns(2);
            menuEditFilter.setHorizontalSpacing(spacing);
            menuEditFilter.setVerticalSpacing(spacing);
            menuEditFilter.setAdapter(menuEditFilterAdapter);

            menuEditFilter.setOnItemClickListener((parent, view2, position, id) -> {
                this.newIcon = menuEditFilterList.get(position).data();
                HelperUtils.setFilterIcons(BrowserActivity.context, ib_icon, this.newIcon);
                dialogFilter.cancel();
            });

            final int spacing_large = BrowserActivity.context.getResources().getDimensionPixelSize(R.dimen.spacing_large);
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    WRAP_CONTENT,
                    WRAP_CONTENT
            );
            params.setMargins(spacing_large, spacing_large, spacing_large, spacing_large);
            menuEditFilter.setLayoutParams(params);
            dialogFilter.setOnCancelListener(dialogInterface -> this.sp.edit().putString("showFilterDialogX", "false").apply());
        });

        this.newIcon = recordList.get(location).getIconColor();
        HelperUtils.setFilterIcons(BrowserActivity.context, ib_icon, this.newIcon);

        builderSubMenuEdit.setPositiveButton(this.activity.getString(R.string.app_ok), (dialog2, which) -> {
            action.open(true);
            action.deleteURL(url, RecordUnit.TABLE_BOOKMARK);
            action.deleteURL(editBottom.getText().toString(), RecordUnit.TABLE_BOOKMARK);
            action.addBookmark(new Record(editTop.getText().toString(), editBottom.getText().toString(), 0, this.newIcon));
            this.updateOmniBox();
            NinjaToast.show(this.activity, R.string.app_done);
            action.close();
            this.bottom_navigation.setSelectedItemId(R.id.page_2);
            dialog2.cancel();
        });

        builderSubMenuEdit.setNegativeButton(this.activity.getString(R.string.app_cancel), (dialog1, which) -> dialog1.cancel());
        builderSubMenuEdit.setView(dialogViewSubMenu);
        final Dialog dialogSubMenuEdit = builderSubMenuEdit.create();
        HelperUtils.setupCardView(this.activity, dialogViewSubMenu, title, url, BrowserActivity.ninjaWebView, null, dialogSubMenuEdit, true);
        HelperUtils.setupDialog(BrowserActivity.context, dialogSubMenuEdit);
        dialogSubMenuEdit.show();
    }

    @SuppressLint("ClickableViewAccessibility")
    public void showOverflow(final Dialog dialog, final View view, final int hideMenu, final String title, final String url, AdapterRecord adapterRecord, final List<Record> recordList, final int location) {

        if (null != dialog_overflow) {
            this.dialog_overflow.cancel();
        }

        final View dialogView = View.inflate(BrowserActivity.context, R.layout.dialog_menu_overflow, null);
        final MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(BrowserActivity.context);
        builder.setView(dialogView);
        this.dialog_overflow = builder.create();
        HelperUtils.setupCardView(HelperUtils.getActivity(BrowserActivity.context), dialogView, title, url, BrowserActivity.ninjaWebView, null, this.dialog_overflow, true);
        HelperUtils.setupDialog(BrowserActivity.context, this.dialog_overflow);
        FaviconHelper.setFavicon(BrowserActivity.context, dialogView, url, R.id.icon_start, R.drawable.icon_image_broken);
        this.dialog_overflow.show();

        final String jsonReceived = this.getIntent().getStringExtra("SELECTED_DATA");
        List<MenuItem> selectedItemsList = new ArrayList<>();

        if (null != jsonReceived) {
            try {
                final org.json.JSONArray jsonArray = new org.json.JSONArray(jsonReceived);
                for (int i = 0; i < jsonArray.length(); i++) {
                    final org.json.JSONObject jsonObject = jsonArray.getJSONObject(i);
                    selectedItemsList.add(new MenuItem(
                            jsonObject.optString("title", ""),
                            jsonObject.optInt("iconResId", 0),
                            jsonObject.optBoolean("isSelected", true)
                    ));
                }
            } catch (final org.json.JSONException e) {
                android.util.Log.e("Intent", "Fehler beim Entpacken der Intent-Daten", e);
                selectedItemsList = this.loadSelectedFromStorage();
            }
        } else {
            selectedItemsList = this.loadSelectedFromStorage();
        }

        final RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerViewGrid);
        final View scrollDividerTop = dialogView.findViewById(R.id.scrollDividerTop);
        final View scrollDividerBottom = dialogView.findViewById(R.id.scrollDividerBottom);
        assert null != scrollDividerTop;
        assert null != scrollDividerBottom;
        HelperUtils.setupDialogDividers(recyclerView, scrollDividerTop, scrollDividerBottom);

        final int orientation = this.getResources().getConfiguration().orientation;
        final int spanCount = (Configuration.ORIENTATION_LANDSCAPE == orientation) ? 2 : 1;
        recyclerView.setLayoutManager(new GridLayoutManager(this, spanCount));

        for (final MenuItem item : selectedItemsList) {
            // Nutzt jetzt die sprachsicheren XML-Ressourcen-Keys statt übersetzter Texte
            final int iconRes = this.getIconByResourceKey(item.getTitle());
            if (0 != iconRes) {
                item.setIconResId(iconRes);
            }
        }

        @SuppressLint("NonConstantResourceId") final AdapterMenu adapter = new AdapterMenu(selectedItemsList, item -> {
            final String favURL = Objects.requireNonNull(this.sp.getString("favoriteURL", "https://codeberg.org"));
            final RecordAction action = new RecordAction(BrowserActivity.context);
            this.dialog_overflow.cancel();
            final int resId = item.getIconResId();

            if (resId == R.drawable.icon_fav) {
                BrowserActivity.ninjaWebView.loadUrl(favURL);
            } else if (resId == R.drawable.icon_tab_plus) {
                if (2 == hideMenu) { dialog.cancel(); }
                if (Objects.equals(url, BrowserActivity.ninjaWebView.getUrl())) {
                    this.addAlbum(HelperUtils.domain(url), favURL, true);
                } else {
                    this.addAlbum(HelperUtils.domain(url), url, true);
                }
            } else if (resId == R.drawable.icon_tab_background) {
                if (Objects.equals(url, BrowserActivity.ninjaWebView.getUrl())) {
                    this.addAlbum(HelperUtils.domain(url), favURL, false);
                } else {
                    this.addAlbum(HelperUtils.domain(url), url, false);
                }
            } else if (resId == R.drawable.icon_refresh) {
                BrowserActivity.ninjaWebView.reload();
            } else if (resId == R.drawable.icon_tab_remove) {
                this.removeAlbum(this.currentAlbumController);
                if (2 > BrowserContainer.size()) {
                    this.hideOverview(); }
            } else if (resId == R.drawable.icon_close) {
                this.doubleTapsQuit();
            } else if (resId == R.drawable.icon_bookmark) {
                this.saveBookmark(title, url);
            } else if (resId == R.drawable.icon_file) {
                final PrintManager printManager = (PrintManager) this.getSystemService(PRINT_SERVICE);
                final PrintDocumentAdapter printAdapter = BrowserActivity.ninjaWebView.createPrintDocumentAdapter(title);
                Objects.requireNonNull(printManager).print(title, printAdapter, new PrintAttributes.Builder().build());
                this.sp.edit().putBoolean("pdf_create", true).apply();
            } else if (resId == R.drawable.icon_menu_save) {
                NinjaDownloadListener.saveAs(this.activity, BrowserActivity.ninjaWebView, url, null, null);
            } else if (resId == R.drawable.icon_fav_plus) {
                this.sp.edit().putString("favoriteURL", url).apply();
                NinjaToast.show(this, R.string.app_done);
            } else if (resId == R.drawable.icon_share) {
                this.shareLink(title, url);
            } else if (resId == R.drawable.icon_post) {
                this.postLink(title + ": " + url, this.dialog_overflow);
            } else if (resId == R.drawable.icon_clipboard) {
                this.copyLink(url);
            } else if (resId == R.drawable.icon_share_open_with) {
                final Intent shareIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                BrowserActivity.context.startActivity(Intent.createChooser(shareIntent, null));
            } else if (resId == R.drawable.icon_home) {
                HelperUtils.createShortcut(BrowserActivity.context, title, url);
            } else if (resId == R.drawable.icon_search_site) {
                this.searchOnSite();
            } else if (resId == R.drawable.icon_download) {
                this.startActivity(Intent.createChooser(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS), null));
            } else if (resId == R.drawable.icon_settings) {
                this.startActivity(new Intent(this, Settings_Activity.class));
            } else if (resId == R.drawable.icon_restart) {
                this.triggerRebirth(BrowserActivity.context);
            } else if (resId == R.drawable.icon_help) {
                BrowserUnit.intentURL(this, Uri.parse("https://codeberg.org/Home"));
            } else if (resId == R.drawable.icon_delete) {
                final Snackbar snackbarSearch = Snackbar.make(view, R.string.hint_database, Snackbar.LENGTH_SHORT);
                HelperUtils.makeSnackbarRound(snackbarSearch);
                snackbarSearch.setAction(BrowserActivity.context.getString(R.string.app_ok), v -> {
                    action.open(true);
                    action.deleteURL(url, RecordUnit.TABLE_START);
                    action.deleteURL(url, RecordUnit.TABLE_BOOKMARK);
                    action.deleteURL(url, RecordUnit.TABLE_HISTORY);
                    action.close();
                    this.initSearch();
                    final String getText = Objects.requireNonNull(this.search_input.getText()).toString();
                    this.search_input.setText("");
                    this.search_input.setText(getText);
                    this.search_input.setSelection(getText.length());
                });
                snackbarSearch.show();
            } else if (resId == R.drawable.icon_delete_alt) {
                final Snackbar snackbarList = Snackbar.make(view, R.string.hint_database, Snackbar.LENGTH_SHORT);
                HelperUtils.makeSnackbarRound(snackbarList);
                snackbarList.setAction(BrowserActivity.context.getString(R.string.app_ok), v -> {
                    final Record record = recordList.get(location);
                    action.open(true);
                    if (this.overViewTab.equals(this.getString(R.string.album_title_bookmarks))) action.deleteURL(record.getUrl(), RecordUnit.TABLE_BOOKMARK);
                    else if (this.overViewTab.equals(this.getString(R.string.album_title_history))) action.deleteURL(record.getUrl(), RecordUnit.TABLE_HISTORY);
                    action.close();
                    recordList.remove(location);
                    adapterRecord.notifyDataSetChanged();
                    this.updateOmniBox();
                    this.dialog_overflow.cancel();
                });
                snackbarList.show();
            } else if (resId == R.drawable.icon_edit) {
                this.setupEditSubMenu(title, url, recordList, location, action);
            }
        });

        recyclerView.setAdapter(adapter);

        if (0 != hideMenu) {
            this.removeItemByIcon(R.drawable.icon_fav, selectedItemsList, adapter);             // menu_openFav
            this.removeItemByIcon(R.drawable.icon_refresh, selectedItemsList, adapter);         // menu_reload
            this.removeItemByIcon(R.drawable.icon_restart, selectedItemsList, adapter);         // menu_restart
            this.removeItemByIcon(R.drawable.icon_close, selectedItemsList, adapter);           // menu_quit
            this.removeItemByIcon(R.drawable.icon_file, selectedItemsList, adapter);            // menu_save_pdf
            this.removeItemByIcon(R.drawable.icon_search_site, selectedItemsList, adapter);     // menu_other_searchSite
            this.removeItemByIcon(R.drawable.icon_settings, selectedItemsList, adapter);        // setting_label
            this.removeItemByIcon(R.drawable.icon_download, selectedItemsList, adapter);        // menu_download
            this.removeItemByIcon(R.drawable.icon_help, selectedItemsList, adapter);            // app_help
            this.removeItemByIcon(R.drawable.icon_tab_remove, selectedItemsList, adapter);      // menu_closeTab
        }

        // Spezifische Filterungen nach Icon-ID sortiert
        switch (hideMenu) {
            case 0: // Main menu
            case 1: // Long click
                this.removeItemByIcon(R.drawable.icon_delete, selectedItemsList, adapter);      // menu_delete
                this.removeItemByIcon(R.drawable.icon_delete_alt, selectedItemsList, adapter);  // menu_delete_entry
                this.removeItemByIcon(R.drawable.icon_edit, selectedItemsList, adapter);        // menu_edit
                break;
            case 2: // List search
                this.removeItemByIcon(R.drawable.icon_edit, selectedItemsList, adapter);        // menu_edit
                this.removeItemByIcon(R.drawable.icon_delete_alt, selectedItemsList, adapter);  // menu_delete_entry
                break;
            case 3: // Bookmark
                this.removeItemByIcon(R.drawable.icon_delete, selectedItemsList, adapter);      // menu_delete
                this.removeItemByIcon(R.drawable.icon_bookmark, selectedItemsList, adapter);    // menu_save_bookmark
                break;
            case 4: // History
                this.removeItemByIcon(R.drawable.icon_delete, selectedItemsList, adapter);      // menu_delete
                this.removeItemByIcon(R.drawable.icon_edit, selectedItemsList, adapter);        // menu_edit
                break;
        }

    }


    private void setupProfileCheckbox(final CheckBox checkBox, final String suffix, final boolean defaultValue, final String profile, final String url, final FloatingActionButton buttonProfile) {
        final String finalKey = this.listStandard.isWhite(url) ? profile : NinjaWebView.getProfile();
        checkBox.setChecked(this.sp.getBoolean(finalKey + suffix, defaultValue));

        checkBox.setOnClickListener(v -> {
            if (!this.listStandard.isWhite(url) && "profileStandard".equals(NinjaWebView.getProfile())) {
                BrowserActivity.ninjaWebView.setProfileChanged();
                this.setProfileIcon(buttonProfile, url);
            }
            final String currentKey = this.listStandard.isWhite(url) ? profile : NinjaWebView.getProfile();
            this.sp.edit().putBoolean(currentKey + suffix, checkBox.isChecked()).apply();
        });
    }

    public void showDialogFastToggle(final String title, final String url, final FloatingActionButton floatingActionButton) {
        // 1. Frühzeitiger Abbruch bei ungültiger URL (Null-Safety)
        if (null == url) {
            NinjaToast.show(BrowserActivity.context, this.getString(R.string.app_error));
            return;
        }

        this.listStandard = new List_standard(BrowserActivity.context);
        BrowserActivity.ninjaWebView = (NinjaWebView) this.currentAlbumController;
        final String profile = this.listStandard.isWhite(url) ? HelperUtils.domain(url) : this.sp.getString("profile", "profileStandard");
        final boolean isWhite = this.listStandard.isWhite(url);

        // 2. Dialog initialisieren und anzeigen
        final View dialogView = View.inflate(BrowserActivity.context, R.layout.dialog_fast_toggle, null);

        final View scrollDividerTop = dialogView.findViewById(R.id.scrollDividerTop);
        final View scrollDividerBottom = dialogView.findViewById(R.id.scrollDividerBottom);
        final NestedScrollView scrollView = dialogView.findViewById(R.id.scrollView);
        assert null != scrollView;
        assert null != scrollDividerTop;
        assert null != scrollDividerBottom;
        HelperUtils.setupDialogDividers(scrollView, scrollDividerTop, scrollDividerBottom);

        final MaterialAlertDialogBuilder builderFastToggle = new MaterialAlertDialogBuilder(BrowserActivity.context);
        builderFastToggle.setView(dialogView);
        final AlertDialog dialogFastToggle = builderFastToggle.create();dialogFastToggle.setOnDismissListener(dialogInterface -> this.setProfileIcon(floatingActionButton, url));
        dialogFastToggle.show();

        // 3. UI-Elemente zuweisen & Basis-Sichtbarkeiten
        final FloatingActionButton buttonProfile = dialogView.findViewById(R.id.buttonProfile);
        final Button ib_save = dialogView.findViewById(R.id.ib_save);
        final Button ib_delete = dialogView.findViewById(R.id.ib_delete);
        final ImageView icon_standard = dialogView.findViewById(R.id.icon_standard);
        final RelativeLayout checkbox_reset = dialogView.findViewById(R.id.checkbox_reset);

        HelperUtils.setupCardView(HelperUtils.getActivity(BrowserActivity.context), dialogView, title, url, BrowserActivity.ninjaWebView, null, dialogFastToggle, false);
        HelperUtils.setupDialog(BrowserActivity.context, dialogFastToggle);

        ib_save.setVisibility(isWhite ? GONE : VISIBLE);
        ib_delete.setVisibility(isWhite ? VISIBLE : GONE);

        // 4. Standard-Icon-Status ermitteln
        int iconRes = R.drawable.icon_close;
        if (this.sp.getBoolean("sp_standard_restart", true)) iconRes = R.drawable.icon_restart;
        else if (this.sp.getBoolean("sp_standard_always", true)) iconRes = R.drawable.icon_check;
        icon_standard.setImageResource(iconRes);

        // 5. Standard-Reset PopupMenü
        checkbox_reset.setOnClickListener(v -> {
            final PopupMenu popupMenu = new PopupMenu(BrowserActivity.context, checkbox_reset);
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

                this.sp.edit().putBoolean("sp_standard_always", always).putBoolean("sp_standard_restart", restart).apply();
                icon_standard.setImageResource(res);
                return true;
            });
            popupMenu.show();
        });

        // 6. Weiterleitungen & ScreenOn & Links
        dialogView.findViewById(R.id.item_checkBox).setOnClickListener(v ->
                new CustomRedirectsDialog().show(this.getSupportFragmentManager(), "redirect"));

        final CheckBox checkbox_screenOn = dialogView.findViewById(R.id.checkbox_screenOn);
        checkbox_screenOn.setChecked(this.sp.getBoolean("sp_screenOn", false));
        checkbox_screenOn.setOnClickListener(v -> {
            this.sp.edit().putBoolean("sp_screenOn", checkbox_screenOn.isChecked()).apply();
            dialogFastToggle.cancel();
            this.triggerRebirth(BrowserActivity.context);
        });

        final CheckBox checkbox_links = dialogView.findViewById(R.id.checkbox_links);
        checkbox_links.setChecked(this.sp.getBoolean("sp_tabBackground", false));
        checkbox_links.setOnClickListener(v -> this.sp.edit().putBoolean("sp_tabBackground", checkbox_links.isChecked()).apply());

        final TextView titleViewSettings = dialogView.findViewById(R.id.titleViewSettings);
        titleViewSettings.setText(String.format("%s %s", BrowserActivity.context.getString(R.string.app_name), BrowserActivity.context.getString(R.string.setting_label)));

        // 7. Alle Profil-Checkboxen (Zuweisung & Initialisierung via Hilfsmethode)
        final CheckBox checkbox_image = dialogView.findViewById(R.id.checkbox_image);
        final CheckBox checkbox_adBlock = dialogView.findViewById(R.id.checkbox_adBlock);
        final CheckBox checkbox_trackingURL = dialogView.findViewById(R.id.checkbox_trackingURL);
        final CheckBox checkbox_fingerPrint = dialogView.findViewById(R.id.checkbox_fingerPrint);
        final CheckBox checkbox_cookies = dialogView.findViewById(R.id.checkbox_cookies);
        final CheckBox checkbox_cookiesThirdParty = dialogView.findViewById(R.id.checkbox_cookiesThirdParty);
        final CheckBox checkbox_cookiesBanner = dialogView.findViewById(R.id.checkbox_cookiesBanner);
        final CheckBox checkbox_java = dialogView.findViewById(R.id.checkbox_java);
        final CheckBox checkbox_javaPopUp = dialogView.findViewById(R.id.checkbox_javaPopUp);
        final CheckBox checkbox_history = dialogView.findViewById(R.id.checkbox_history);
        final CheckBox checkbox_camera = dialogView.findViewById(R.id.checkbox_camera);
        final CheckBox checkbox_mic = dialogView.findViewById(R.id.checkbox_mic);
        final CheckBox checkbox_dom = dialogView.findViewById(R.id.checkbox_dom);
        final CheckBox checkbox_desktop = dialogView.findViewById(R.id.checkbox_desktop);
        final CheckBox checkbox_nightView = dialogView.findViewById(R.id.checkbox_nightView);
        final CheckBox checkbox_saveData = dialogView.findViewById(R.id.checkbox_saveData);
        final CheckBox checkbox_location = dialogView.findViewById(R.id.checkbox_location);

        this.setupProfileCheckbox(checkbox_image, "_images", false, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_java, "_javascript", false, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_javaPopUp, "_javascriptPopUp", false, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_cookies, "_cookies", false, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_cookiesThirdParty, "_cookiesThirdParty", false, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_location, "_location", false, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_mic, "_microphone", false, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_camera, "_camera", false, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_dom, "_dom", false, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_desktop, "_desktop", false, profile, url, buttonProfile);

        this.setupProfileCheckbox(checkbox_cookiesBanner, "_deny_cookie_banners", true, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_fingerPrint, "_fingerPrintProtection", true, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_adBlock, "_adBlock", true, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_trackingURL, "_trackingULS", true, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_saveData, "_saveData", true, profile, url, buttonProfile);
        this.setupProfileCheckbox(checkbox_history, "_saveHistory", true, profile, url, buttonProfile);
        this.setupProfileCheckbox(dialogView.findViewById(R.id.checkbox_drm), "_drm", true, profile, url, buttonProfile);

        // 8. Night Mode Layout Logik
        final RelativeLayout layout_nightView = dialogView.findViewById(R.id.layout_nightView);
        final int nightModeFlags = this.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        layout_nightView.setVisibility((Configuration.UI_MODE_NIGHT_YES == nightModeFlags) && !"2".equals(sp.getString("sp_theme", "1")) ? VISIBLE : GONE);

        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            this.setupProfileCheckbox(checkbox_nightView, "_night", true, profile, url, buttonProfile);
        }

        // 9. Speicher-Button (ib_save)
        ib_save.setOnClickListener(v -> {
            final String domain = HelperUtils.domain(url);
            this.listStandard.removeDomain(domain);
            this.listStandard.addDomain(domain);

            this.sp.edit()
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

            if (this.sp.getBoolean("sp_standard_always", true)) {
                this.sp.edit().putString("profile", "profileStandard").apply();
            }
            this.setProfileIcon(buttonProfile, url);
            dialogFastToggle.cancel();
            BrowserActivity.ninjaWebView.reload();
        });

        // 10. Löschen-Button (ib_delete)
        ib_delete.setOnClickListener(view -> {
            final String domain = HelperUtils.domain(url);
            this.listStandard.removeDomain(domain);

            this.sp.edit()
                    .remove(domain + "_saveData").remove(domain + "_images").remove(domain + "_adBlock")
                    .remove(domain + "_trackingULS").remove(domain + "_location").remove(domain + "_fingerPrintProtection")
                    .remove(domain + "_cookies").remove(domain + "_cookiesThirdParty").remove(domain + "_deny_cookie_banners")
                    .remove(domain + "_javascript").remove(domain + "_javascriptPopUp").remove(domain + "_saveHistory")
                    .remove(domain + "_camera").remove(domain + "_microphone").remove(domain + "_dom")
                    .remove(domain + "_night").remove(domain + "_desktop")
                    .apply();

            if (this.sp.getBoolean("sp_standard_always", true)) {
                this.sp.edit().putString("profile", "profileStandard").apply();
            }
            this.setProfileIcon(buttonProfile, url);
            dialogFastToggle.cancel();
            BrowserActivity.ninjaWebView.reload();
        });

        // 11. Systemtasten (Reload, Settings, Help)
        dialogView.findViewById(R.id.ib_reload).setOnClickListener(view -> {
            if (null != ninjaWebView) { dialogFastToggle.cancel();
                BrowserActivity.ninjaWebView.reload(); }
        });

        dialogView.findViewById(R.id.ib_settings).setOnClickListener(view -> {
            if (null != ninjaWebView) {
                dialogFastToggle.cancel();
                this.startActivity(new Intent(this, Settings_Activity.class));
            }
        });

        dialogView.findViewById(R.id.button_help).setOnClickListener(view -> {
            dialogFastToggle.cancel();
            BrowserUnit.intentURL(this, Uri.parse("https://codeberg.org"));
        });

        // 12. Tiramisu Benachrichtigungs-Berechtigung
        if (TIRAMISU <= SDK_INT && this.sp.getBoolean("sp_tabBackground", false)) {
            if (PackageManager.PERMISSION_GRANTED != checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)) {
                HelperUtils.showCustomMaterialDialogWithTwoActions(
                        BrowserActivity.context,
                        R.drawable.icon_alert,
                        this.getString(R.string.dialog_backGround),
                        this.getString(R.string.app_permission),
                        "",

                        // Mehrzeilige Funktion für den positiven Button (OK)
                        () -> {
                            this.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1234567);
                            return true; // Schließt den Dialog nach dem Klick
                        },

                        () -> true // Schließt den Dialog einfach
                );

            }
        }

    }


    public void setProfileIcon (final FloatingActionButton floatingActionButton, final String url) {
        final String profile = this.sp.getString("profile", "profileStandard");
        final TypedValue typedValue = new TypedValue();
        final Resources.Theme theme = BrowserActivity.context.getTheme();
        theme.resolveAttribute(androidx.appcompat.R.attr.colorError, typedValue, true);
        final int color = typedValue.data;
        if ("profileStandard".equals(profile)) {
            floatingActionButton.setImageResource(R.drawable.icon_profile_standard);
            this.fab_menu.setImageResource(R.drawable.icon_profile_standard);
        } else {
            floatingActionButton.setImageResource(R.drawable.icon_profile_changed);
            this.fab_menu.setImageResource(R.drawable.icon_profile_changed);
        }
        this.listStandard = new List_standard(BrowserActivity.context);
        if (this.listStandard.isWhite(url)) {
            floatingActionButton.getDrawable().mutate().setTint(color);
            this.fab_menu.getDrawable().mutate().setTint(color);
        }
    }

    private void showDialogFilter() {
        final MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(BrowserActivity.context);
        final View dialogView = View.inflate(BrowserActivity.context, R.layout.dialog_menu, null);
        builder.setTitle(R.string.setting_filter);
        builder.setIcon(R.drawable.icon_filter);
        builder.setView(dialogView);
        final AlertDialog dialog = builder.create();
        dialog.show();
        HelperUtils.setupDialog(BrowserActivity.context, dialog);
        final CardView cardView = dialogView.findViewById(R.id.item_CardViewItem);
        cardView.setVisibility(GONE);

        final GridView menu_grid = dialogView.findViewById(R.id.menu_grid);
        List<GridItem> gridList = new LinkedList<>();
        this.sp.edit().putString("showFilterDialogX", "true").apply();
        HelperUtils.addFilterItems(this.activity, gridList);

        final int spacing = BrowserActivity.context.getResources().getDimensionPixelSize(R.dimen.spacing_small);
        final AdapterGrid gridAdapter = new AdapterGrid(BrowserActivity.context, gridList);
        menu_grid.setNumColumns(2);
        menu_grid.setHorizontalSpacing(spacing);
        menu_grid.setVerticalSpacing(spacing);
        menu_grid.setAdapter(gridAdapter);

        if (menu_grid.getLayoutParams() instanceof final ViewGroup.MarginLayoutParams p) {
            p.setMargins(56, 56, 56, 56);
            menu_grid.requestLayout();
        }

        gridAdapter.notifyDataSetChanged();
        menu_grid.setOnItemClickListener((parent, view, position, id) -> {
            this.filter = true;
            this.filterBy = gridList.get(position).data();
            dialog.cancel();
            this.bottom_navigation.setSelectedItemId(R.id.page_2);
        });
        dialog.setOnCancelListener(dialogInterface -> this.sp.edit().putString("showFilterDialogX", "false").apply());
    }

    // ==========================================
    // DIALOG: CUSTOM-SUCHE ANZEIGEN & ERSTELLEN
    // ==========================================
    private void showDialogCustomSearches(final String url) {
        this.search_input.clearFocus();

        if (null != dialogOverview && this.dialogOverview.isShowing()) {
            this.dialogOverview.cancel();
        }
        // 1. Haupt-Dialog & View initialisieren
        final MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(BrowserActivity.context);
        final View dialogView = View.inflate(BrowserActivity.context, R.layout.custom_redirects_list, null);
        final RecyclerView recyclerView = dialogView.findViewById(R.id.redirects_recycler);
        // Konfiguration: Liste startet von unten befüllt und nach unten gescrollt
        final LinearLayoutManager layoutManager = new LinearLayoutManager(BrowserActivity.context);
        recyclerView.setLayoutManager(layoutManager);
        // 2. Custom-Redirects aus den SharedPreferences laden
        ArrayList<CustomItemsUtils.CustomItem> redirects = new ArrayList<>();
        try {
            redirects = CustomItemsUtils.getSearches(this.sp);
        } catch (final JSONException e) {
            Log.e("Searches parsing", e.toString());
        }
        final AdapterCustomList adapter = new AdapterCustomList(BrowserActivity.context, url, redirects, list -> {
            try {
                CustomItemsUtils.saveSearches(list);
            } catch (final org.json.JSONException e) {
                android.util.Log.e("CustomSearches", "Fehler beim Speichern", e);
            }
        });
        recyclerView.setAdapter(adapter);
        // 3. Text in die TextView im Layout setzen (statt builder.setMessage)
        final TextView messageTextView = dialogView.findViewById(R.id.dialog_message_text);
        messageTextView.setText(url);
        final View spacer = dialogView.findViewById(R.id.spacer);
        if (null != spacer) {
            spacer.setVisibility(GONE);
        }
        // 5. Aktion: Neuen Custom-Suchanbieter hinzufügen (Positive Button)
        builder.setPositiveButton(R.string.create_new, (d, w) -> {
            final MaterialAlertDialogBuilder builderAddCustom = new MaterialAlertDialogBuilder(BrowserActivity.context);
            final View dialogViewAddCustom = View.inflate(BrowserActivity.context, R.layout.create_new_redirect, null);

            final TextInputEditText source = dialogViewAddCustom.findViewById(R.id.source);
            final TextInputEditText target = dialogViewAddCustom.findViewById(R.id.target);

            final TextInputLayout sourceLayout = dialogViewAddCustom.findViewById(R.id.sourceLayout);
            final TextInputLayout targetLayout = dialogViewAddCustom.findViewById(R.id.targetLayout);
            if (null != sourceLayout) sourceLayout.setHint(this.getString(R.string.dialog_title_hint));
            if (null != targetLayout) targetLayout.setHint(this.getString(R.string.dialog_URL_hint));

            builderAddCustom.setTitle(R.string.custom_searches_title);
            builderAddCustom.setIcon(R.drawable.icon_search);
            builderAddCustom.setView(dialogViewAddCustom);
            builderAddCustom.setNegativeButton(R.string.app_cancel, null);

            builderAddCustom.setPositiveButton(R.string.app_ok, (d2, w2) -> {


                final String sourceText = Objects.requireNonNull(source.getText()).toString().trim();
                final String targetText = Objects.requireNonNull(target.getText()).toString().trim();

                if (sourceText.isEmpty() || targetText.isEmpty()) return;
                // Element zum Adapter hinzufügen
                adapter.addRedirect(new CustomItemsUtils.CustomItem(sourceText, targetText));


                adapter.triggerSave();
            });

            final AlertDialog dialogCustomSearchesNew = builderAddCustom.create();
            dialogCustomSearchesNew.show();
            HelperUtils.setupDialog(BrowserActivity.context, dialogCustomSearchesNew);
        });
        // 6. Aktion: Abbrechen (Negative Button)
        builder.setNegativeButton(R.string.app_cancel, (d, w) -> {
            if (null != dialogCustomSearches) this.dialogCustomSearches.cancel();
        });
        // Metadaten für den Hauptdialog festlegen
        builder.setTitle(R.string.custom_searches_title);
        builder.setIcon(R.drawable.icon_search);
        builder.setView(dialogView); // Setzt unser custom XML-Layout
        builder.setCancelable(false);
        // 7. Divider initialisieren (Korrekt aus dialogView ausgelesen)
        final View scrollDividerBottom = dialogView.findViewById(R.id.scrollDividerBottom);
        final View scrollDividerTop = dialogView.findViewById(R.id.scrollDividerTop);
        if (null != scrollDividerBottom && null != scrollDividerTop) {
            HelperUtils.setupDialogDividers(recyclerView, scrollDividerTop, scrollDividerBottom);
        }
        // 8. Haupt-Dialog fertigstellen, einblenden und konfigurieren
        this.dialogCustomSearches = builder.create();
        this.dialogCustomSearches.show();
        HelperUtils.setupDialog(BrowserActivity.context, this.dialogCustomSearches);
    }

    private void doubleTapsQuit() {
        if (!this.sp.getBoolean("sp_close_browser_confirm", true)) this.finishAndRemoveTask();
        else {
            final Snackbar snackbar = Snackbar.make(BrowserActivity.ninjaWebView, R.string.toast_quit, Snackbar.LENGTH_SHORT);
            HelperUtils.makeSnackbarRound(snackbar);
            snackbar.setAction(BrowserActivity.context.getString(R.string.app_ok), (v -> this.finishAndRemoveTask()));
            snackbar.show();
        }
    }
    private void saveOpenedTabs() {
        final ArrayList<String> openTabs = new ArrayList<>();
        for (int i = 0; i < BrowserContainer.size(); i++) {
            if (this.currentAlbumController == BrowserContainer.get(i))
                openTabs.add(0, ((NinjaWebView) (Objects.requireNonNull(BrowserContainer.get(i)))).getUrl());
            else openTabs.add(((NinjaWebView) (Objects.requireNonNull(BrowserContainer.get(i)))).getUrl()); }
        this.sp.edit().putString("openTabs", TextUtils.join("‚‗‚", openTabs)).apply();
    }
    private void setCustomFullscreen(final boolean fullscreen) {
        final Window window = this.getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, !fullscreen);
        final WindowInsetsControllerCompat insetsController = WindowCompat.getInsetsController(window, window.getDecorView());
        if (fullscreen) {
            insetsController.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            insetsController.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            insetsController.show(WindowInsetsCompat.Type.systemBars());
        }
    }
    private void copyLink(final String url) {
        final ClipboardManager clipboard = (ClipboardManager) this.getSystemService(CLIPBOARD_SERVICE);
        final ClipData clip = ClipData.newPlainText("text", url);
        Objects.requireNonNull(clipboard).setPrimaryClip(clip);
        NinjaToast.show(this, this.getString(R.string.app_done));
    }

    public void shareLink(final String title, final String url) {

        this.hideOverview();
        final List_standard listStandard = new List_standard(BrowserActivity.context);
        String profile = this.sp.getString("profile", "profileStandard");
        if (listStandard.isWhite(url)) profile = HelperUtils.domain(url);

        final boolean removeTracking = this.sp.getBoolean(profile + "_trackingULS", true);

        if (removeTracking && url.contains("?") && url.contains("/")) {

            final String lastIndex = url.substring(url.lastIndexOf("/"));
            final String tracking = url.substring(url.lastIndexOf("?"));
            final String urlClean = url.replace(tracking, "");
            String m = BrowserActivity.context.getString(R.string.dialog_tracking) + " \"" + tracking + "\"" + "?";
            if (150 < m.length()) {
                m = m.substring(0, 150) + " [...]?\"";
            }

            if (lastIndex.contains(tracking)) {

                final GridItem item_01 = new GridItem(BrowserActivity.context.getString(R.string.app_ok), R.drawable.icon_check);
                final GridItem item_02 = new GridItem(BrowserActivity.context.getString(R.string.app_no), R.drawable.icon_close);
                final GridItem item_03 = new GridItem(BrowserActivity.context.getString(R.string.menu_edit), R.drawable.icon_edit);

                final MaterialAlertDialogBuilder builderTrack = new MaterialAlertDialogBuilder(BrowserActivity.context);
                final View dialogView = View.inflate(this.activity, R.layout.dialog_menu, null);
                builderTrack.setPositiveButton(BrowserActivity.context.getString(R.string.app_cancel), (dialog, which) -> dialog.cancel());
                builderTrack.setView(dialogView);
                final AlertDialog dialogTrack = builderTrack.create();
                HelperUtils.setupDialog(BrowserActivity.context, dialogTrack);
                HelperUtils.setupCardView(this.activity, dialogView, title, url, BrowserActivity.ninjaWebView, m, dialogTrack, true);
                dialogTrack.show();

                final GridView menu_grid = dialogView.findViewById(R.id.menu_grid);
                List<GridItem> gridList = new LinkedList<>();
                gridList.add(gridList.size(), item_01);
                gridList.add(gridList.size(), item_02);
                gridList.add(gridList.size(), item_03);
                final AdapterGrid gridAdapter = new AdapterGrid(BrowserActivity.context, gridList);
                menu_grid.setAdapter(gridAdapter);
                gridAdapter.notifyDataSetChanged();
                menu_grid.setOnItemClickListener((parent, view, position, id) -> {
                    switch (position) {

                        case 0:
                            dialogTrack.cancel();
                            final Intent sharingIntentClean;
                            sharingIntentClean = new Intent(Intent.ACTION_SEND);
                            sharingIntentClean.setType("text/plain");
                            sharingIntentClean.putExtra(Intent.EXTRA_SUBJECT, title);
                            sharingIntentClean.putExtra(Intent.EXTRA_TEXT, urlClean);
                            BrowserActivity.context.startActivity(Intent.createChooser(sharingIntentClean, (BrowserActivity.context.getString(R.string.menu_share_link))));
                            break;
                        case 1:
                            dialogTrack.cancel();
                            final Intent sharingIntent;
                            sharingIntent = new Intent(Intent.ACTION_SEND);
                            sharingIntent.setType("text/plain");
                            sharingIntent.putExtra(Intent.EXTRA_SUBJECT, title);
                            sharingIntent.putExtra(Intent.EXTRA_TEXT, url);
                            BrowserActivity.context.startActivity(Intent.createChooser(sharingIntent, (BrowserActivity.context.getString(R.string.menu_share_link))));
                            break;
                        case 2:
                            dialogTrack.cancel();
                            final View dialogEdit = View.inflate(BrowserActivity.context, R.layout.dialog_edit, null);

                            String u = BrowserActivity.context.getString(R.string.dialog_tracking) + " \"" + tracking + "\"" + "?";

                            if (150 < u.length()) {
                                u = u.substring(0, 150) + " [...]?\"";
                            }

                            final TextInputLayout editBottomLayout = dialogEdit.findViewById(R.id.editBottomLayout);
                            final TextInputLayout editTopLayout = dialogEdit.findViewById(R.id.editTopLayout);
                            editBottomLayout.setHint(this.activity.getString(R.string.dialog_URL_hint));
                            editTopLayout.setVisibility(GONE);
                            final EditText input = dialogEdit.findViewById(R.id.editBottom);
                            input.setText(url);
                            HelperUtils.showSoftKeyboard(input);

                            final MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(BrowserActivity.context);
                            builder.setPositiveButton(this.activity.getString(R.string.app_ok), (dialog, which) -> {
                                dialog.dismiss();
                                final String newValue = Objects.requireNonNull(input.getText()).toString();
                                final Intent sharingIntentEdit;
                                sharingIntentEdit = new Intent(Intent.ACTION_SEND);
                                sharingIntentEdit.setType("text/plain");
                                sharingIntentEdit.putExtra(Intent.EXTRA_SUBJECT, title);
                                sharingIntentEdit.putExtra(Intent.EXTRA_TEXT, newValue);
                                BrowserActivity.context.startActivity(Intent.createChooser(sharingIntentEdit, (BrowserActivity.context.getString(R.string.menu_share_link))));
                            });
                            builder.setNegativeButton(this.activity.getString(R.string.app_cancel), (dialog1, which) -> dialog1.cancel());
                            builder.setView(dialogEdit);
                            final Dialog dialog = builder.create();
                            HelperUtils.setupCardView(this.activity, dialogEdit, title, url, BrowserActivity.ninjaWebView, u, dialog, true);
                            HelperUtils.setupDialog(BrowserActivity.context, dialog);
                            dialog.show();
                            break;
                    }
                });
            }
        } else {
            final Intent sharingIntent = new Intent(Intent.ACTION_SEND);
            sharingIntent.setType("text/plain");
            sharingIntent.putExtra(Intent.EXTRA_SUBJECT, title);
            sharingIntent.putExtra(Intent.EXTRA_TEXT, url);
            BrowserActivity.context.startActivity(Intent.createChooser(sharingIntent, (BrowserActivity.context.getString(R.string.menu_share_link))));
        }
    }

    private void postLink(final String data, final Dialog dialogParent) {
        final String urlForPosting = this.sp.getString("urlForPosting", "");

        if (!urlForPosting.isEmpty()) {
            final ClipboardManager clipboard = (ClipboardManager) this.getSystemService(CLIPBOARD_SERVICE);
            final ClipData clip = ClipData.newPlainText("text", data);
            Objects.requireNonNull(clipboard).setPrimaryClip(clip);
            NinjaToast.show(this, this.getString(R.string.app_done));
            this.addAlbum("", urlForPosting, true);
        } else {
            final MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(BrowserActivity.context);
            final View dialogViewSubMenu = View.inflate(BrowserActivity.context, R.layout.dialog_edit_text, null);
            final TextInputLayout textInputLayout = dialogViewSubMenu.findViewById(R.id.textInputLayout);
            textInputLayout.setHint(this.activity.getString(R.string.dialog_URL_hint));

            builder.setView(dialogViewSubMenu);
            builder.setTitle(this.getString(R.string.dialog_postOnWebsite));
            builder.setMessage(this.getString(R.string.dialog_postOnWebsiteHint));
            builder.setIcon(R.drawable.icon_post);
            builder.setNegativeButton(R.string.app_cancel, null);
            builder.setPositiveButton(R.string.app_ok, ((dialogInterface2, i2) -> {
                final EditText textInput = dialogViewSubMenu.findViewById(R.id.textInput);
                final String shareTop = textInput.getText().toString().trim();
                this.sp.edit().putString("urlForPosting", shareTop).apply();
                final ClipboardManager clipboard = (ClipboardManager) this.getSystemService(CLIPBOARD_SERVICE);
                final ClipData clip = ClipData.newPlainText("text", data);
                Objects.requireNonNull(clipboard).setPrimaryClip(clip);
                NinjaToast.show(this, this.getString(R.string.app_done));
                this.addAlbum("", shareTop, true);
                try {
                    dialogParent.cancel();
                } catch (final Exception e) {
                    Log.i(TAG, "shouldOverrideUrlLoading Exception:" + e);
                }
            }));

            final Dialog dialog = builder.create();
            dialog.show();
            HelperUtils.setupDialog(BrowserActivity.context, dialog);
        }
    }
    private void searchOnSite() {
        this.appBar.setVisibility(GONE);
        this.searchOnSiteLayout.setVisibility(VISIBLE);
        HelperUtils.showSoftKeyboard(this.searchOnSiteInput);
    }
    private void saveBookmark(final String title, final String url) {
        final RecordAction action = new RecordAction(BrowserActivity.context);
        action.open(true);
        final String message = BrowserActivity.context.getString(R.string.app_error) + ": " + BrowserActivity.context.getString(R.string.app_error_save);
        if (action.checkUrl(url, RecordUnit.TABLE_BOOKMARK))
            NinjaToast.show(this, message);
        else {
            action.addBookmark(new Record(title, url, 0, 0));
            NinjaToast.show(this, R.string.app_done); }
        action.close();
    }

    private void performGesture(final String gesture, final String url) {
        final String gestureAction = Objects.requireNonNull(this.sp.getString(gesture, "0"));
        switch (gestureAction) {
            case "01":
                break;
            case "02":
                if (BrowserActivity.ninjaWebView.canGoForward()) {
                    BrowserActivity.ninjaWebView.stopLoading();
                    final WebBackForwardList mWebBackForwardList = BrowserActivity.ninjaWebView.copyBackForwardList();
                    final String historyUrl = mWebBackForwardList.getItemAtIndex(mWebBackForwardList.getCurrentIndex() + 1).getUrl();
                    BrowserActivity.ninjaWebView.initPreferences(historyUrl);
                    BrowserActivity.ninjaWebView.goForward();
                }
                else NinjaToast.show(this, R.string.toast_webview_forward);
                break;
            case "03":
                if (null != fullscreenHolder || null != customView || null != videoView) {
                    Log.v(TAG, "FOSS Browser in fullscreen mode");
                } else if (BrowserActivity.ninjaWebView.canGoBack()){
                    this.sp.edit().putBoolean("backPressed", true).apply();
                    BrowserActivity.ninjaWebView.goBack();
                } else this.removeAlbum(this.currentAlbumController);
                break;
            case "04":
                BrowserActivity.ninjaWebView.pageUp(true);
                break;
            case "05":
                BrowserActivity.ninjaWebView.pageDown(true);
                break;
            case "06":
                this.showAlbum(this.nextAlbumController(false));
                break;
            case "07":
                this.showAlbum(this.nextAlbumController(true));
                break;
            case "08":
                this.showOverview();
                break;
            case "09":
                this.addAlbum(this.getString(R.string.app_name), Objects.requireNonNull(this.sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki")), true);
                break;
            case "10":
                this.removeAlbum(this.currentAlbumController);
                break;
            case "11":
                this.overViewTab = this.getString(R.string.album_title_tab);
                this.setSelectedTab();
                this.showOverview();
                break;
            case "12":
                this.shareLink(BrowserActivity.ninjaWebView.getTitle(), Objects.requireNonNull(BrowserActivity.ninjaWebView.getUrl()));
                break;
            case "13":
                this.searchOnSite();
                break;
            case "14":
                this.saveBookmark(BrowserActivity.ninjaWebView.getTitle(), url);
                break;
            case "16":
                BrowserActivity.ninjaWebView.reload();
                break;
            case "17":
                BrowserActivity.ninjaWebView.loadUrl(Objects.requireNonNull(this.sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki")));
                break;
            case "18":
                this.bottom_navigation.setSelectedItemId(R.id.page_2);
                this.showOverview();
                this.showDialogFilter();
                break;
            case "19":
                this.showDialogFastToggle(BrowserActivity.ninjaWebView.getTitle(), BrowserActivity.ninjaWebView.getUrl(), this.fab_menu);
                break;
            case "22":
                this.sp.edit().putBoolean("sp_screenOn", !this.sp.getBoolean("sp_screenOn", false)).apply();
                this.triggerRebirth(BrowserActivity.context);
                break;
            case "24":
                this.copyLink(BrowserActivity.ninjaWebView.getUrl());
                break;
            case "25":
                final Intent settings = new Intent(this, Settings_Activity.class);
                this.startActivity(settings);
                break;
            case "26":
                this.doubleTapsQuit();
                break;
            case "27":
                this.sp.edit().putString("profile", "profileStandard").apply();
                BrowserActivity.ninjaWebView.reload();
                break;
            case "29":
                this.startActivity(Intent.createChooser(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS), null));
                break;
            case "30":
                this.overViewTab = this.getString(R.string.album_title_bookmarks);
                this.setSelectedTab();
                this.showOverview();
                break;
            case "31":
                this.overViewTab = this.getString(R.string.album_title_history);
                this.setSelectedTab();
                this.showOverview();
                break;
            case "32":
                BrowserActivity.ninjaWebView.loadUrl(this.sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki"));
                break;
        }
    }

    private void closeTabConfirmation(Runnable okAction) {
        if (!this.sp.getBoolean("sp_close_tab_confirm", false)) okAction.run();
        else {
            final Snackbar snackbar = Snackbar.make(BrowserActivity.ninjaWebView, R.string.toast_quit_TAB, Snackbar.LENGTH_SHORT);
            HelperUtils.makeSnackbarRound(snackbar);
            snackbar.setAction(BrowserActivity.context.getString(R.string.app_ok), (v -> okAction.run()));
            snackbar.show();
        }
    }
    private File copyHtmlToCache(final Context context, final Uri uri) {
        try {
            final InputStream inputStream = context.getContentResolver().openInputStream(uri);
            if (null == inputStream) return null;
            final File cacheFile = new File(context.getCacheDir(), "temp_preview.html");
            final FileOutputStream outputStream = new FileOutputStream(cacheFile);
            final byte[] buffer = new byte[4096];
            int bytesRead;
            while (-1 != (bytesRead = inputStream.read(buffer))) {
                outputStream.write(buffer, 0, bytesRead);
            }
            inputStream.close();
            outputStream.close();
            return cacheFile;
        } catch (final Exception e) {
            final String text = context.getString(R.string.app_error) + ": " + e;
            NinjaToast.show(context, text);
            return null;
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void dispatchIntent(final Intent intent) {
        final String action = intent.getAction();
        String url = intent.getStringExtra(Intent.EXTRA_TEXT);
        final Uri dataUri = intent.getData();
        final String mimeType = intent.getType();
        this.getIntent().setAction("");
        if ("".equals(action)) {
            Log.i(TAG, "resumed FOSS browser");
        } else if (null != filePathCallback) {
            this.filePathCallback = null;
        } else if (Intent.ACTION_VIEW.equals(action) && null != dataUri) {
            String fileName = null;
            if ("content".equals(dataUri.getScheme())) {
                try (final Cursor cursor = this.getContentResolver().query(dataUri, null, null, null, null)) {
                    if (null != cursor && cursor.moveToFirst()) {
                        final int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                        if (-1 != nameIndex) {
                            fileName = cursor.getString(nameIndex);
                        }
                    }
                } catch (final Exception e) {
                    NinjaToast.show(BrowserActivity.context, this.getString(R.string.app_error));
                }
            } else if ("file".equals(dataUri.getScheme())) {
                fileName = dataUri.getLastPathSegment();
            }
            if (null == fileName) {
                fileName = "Unbekannte_Datei.txt";
            }

            String extension = "";
            final int lastDot = fileName.lastIndexOf('.');
            if (0 <= lastDot) {
                extension = fileName.substring(lastDot + 1).toLowerCase();
            }

            final List<String> allowedExtensions = Arrays.asList(
                    "html", "txt", "xml", "json", "java", "md", "js", "css", "sh", "py", "org", "gpx"
            );

            if (!allowedExtensions.contains(extension)) {
                Toast.makeText(this, this.getString(R.string.dialog_supported), Toast.LENGTH_SHORT).show();
                return;
            }
            // 3. Fehlerfreie Pfad-Generierung für content:// und file://
            final String filePath = dataUri.getPath();
            final String displayPath = null != filePath ? filePath : dataUri.toString();
            // Korrektur: Wenn die URI bereits eine Content-URI ist, belassen wir sie so, statt "file://" davorzuklatschen
            final String virtualFileUrl = "file".equals(dataUri.getScheme()) && null != filePath ? "file://" + filePath : dataUri.toString();
            final String fileContent = this.readTextFromUri(this, dataUri);

            if (!fileContent.trim().isEmpty()) {
                if ("html".equals(extension) || (null != mimeType && mimeType.contains("html"))) {
                    final File localHtmlFile = this.copyHtmlToCache(this, dataUri);
                    if (null != localHtmlFile && localHtmlFile.exists()) {
                        this.addAlbum(fileName, "file://" + localHtmlFile.getAbsolutePath(), true);
                        BrowserActivity.ninjaWebView.loadUrl("file://" + localHtmlFile.getAbsolutePath());
                    } else {
                        this.addAlbum(fileName, "about:blank" , true);
                        BrowserActivity.ninjaWebView.loadDataWithBaseURL(null, fileContent, "text/html", "UTF-8", null);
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
                                final org.json.JSONObject jsonObject = new org.json.JSONObject(fileContent);
                                formattedContent = jsonObject.toString(2);
                            } else if (fileContent.trim().startsWith("[")) {
                                final org.json.JSONArray jsonArray = new org.json.JSONArray(fileContent);
                                formattedContent = jsonArray.toString(2);
                            }
                        } catch (final Exception ignored) {
                            NinjaToast.show(BrowserActivity.context, this.getString(R.string.app_error));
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
                    final String escapedContent = formattedContent.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
                    final String htmlWrapper = "<html><head>"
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

                    this.addAlbum(fileName, virtualFileUrl, true);
                    BrowserActivity.ninjaWebView.getSettings().setDefaultTextEncodingName("utf-8");
                    BrowserActivity.ninjaWebView.loadDataWithBaseURL(virtualFileUrl, htmlWrapper, "text/html", "UTF-8", null);
                }
            } else {
                this.getIntent().setAction("");
                this.addAlbum(null, Objects.requireNonNull(this.getIntent().getData()).toString(), true);
                BrowserUnit.openInBackground(this.activity, BrowserActivity.ninjaWebView);
            }
        } else if ("postLink".equals(action)) {
            if (1 > BrowserContainer.size()) {
                this.addAlbum(this.getString(R.string.app_name), this.sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki"), true);
            }
            this.postLink(url, null);
        } else if ("customSearches".equals(action)) {
            if (1 > BrowserContainer.size()) {
                this.addAlbum(this.getString(R.string.app_name), this.sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki"), true);
            }
            this.showDialogCustomSearches(url);
        } else if (null != intent.getAction() && intent.getAction().equals(Intent.ACTION_PROCESS_TEXT)) {
            final CharSequence text = this.getIntent().getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
            assert null != text;
            url = text.toString();
            this.addAlbum(null, url, true);
        } else if (null != intent.getAction() && intent.getAction().equals(Intent.ACTION_WEB_SEARCH)) {
            url = Objects.requireNonNull(intent.getStringExtra(SearchManager.QUERY));
            this.addAlbum(null, url, true);
        } else if (null != url && Intent.ACTION_SEND.equals(action)) {
            this.addAlbum(null, url, true);
        } else if (1 > BrowserContainer.size()) {
            this.addAlbum(this.getString(R.string.app_name), this.sp.getString("favoriteURL", "https://codeberg.org/Gaukler_Faun/FOSS_Browser/wiki"), true);
        }

        if (this.sp.getBoolean("start_overview", false)) this.showOverview();
    }

    private String readTextFromUri(final Context context, final Uri uri) {
        final StringBuilder stringBuilder = new StringBuilder();
        try {
            final InputStream inputStream = context.getContentResolver().openInputStream(uri);
            if (null != inputStream) {
                final BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                String line;
                while (null != (line = reader.readLine())) {
                    stringBuilder.append(line).append("\n");
                }
                inputStream.close();
            }
        } catch (final Exception ignored) {}
        return stringBuilder.toString();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setWebView(final String title, String url, boolean foreground) {

        int[] lastScrollY = {0};
        Handler scrollHandler = new Handler(Looper.getMainLooper());
        final LinearLayout appBarButtons = this.findViewById(R.id.appBar_buttons);

        Runnable scrollRunnable = () -> {
            final int currentScrollY = BrowserActivity.ninjaWebView.getScrollY();
            if (lastScrollY[0] > currentScrollY && !this.sp.getBoolean("hideToolbar", false)) {
                final ObjectAnimator animAppBar = ObjectAnimator.ofFloat(this.appBar, View.TRANSLATION_Y, 0f);
                final ObjectAnimator animButtons = ObjectAnimator.ofFloat(appBarButtons, View.TRANSLATION_Y, 0f);
                final AnimatorSet animatorSet = new AnimatorSet();
                animatorSet.playTogether(animAppBar, animButtons);
                animatorSet.setDuration(250);
                animatorSet.start();
            } else if (lastScrollY[0] < currentScrollY) {
                final ObjectAnimator animAppBar = ObjectAnimator.ofFloat(this.appBar, View.TRANSLATION_Y, 275f);
                animAppBar.setDuration(250);
                animAppBar.start();
            }
            lastScrollY[0] = currentScrollY;
        };

        BrowserActivity.ninjaWebView = new NinjaWebView(BrowserActivity.context);
        BrowserActivity.ninjaWebView.setOnScrollChangeListener((v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            scrollHandler.removeCallbacks(scrollRunnable);
            lastScrollY[0] = oldScrollY;
            scrollHandler.postDelayed(scrollRunnable, 50);
        });

        BrowserActivity.ninjaWebView.setOnLongClickListener(v -> {
            final WebView.HitTestResult result = BrowserActivity.ninjaWebView.getHitTestResult();
            final int type = result.getType();
            final String urlResult = result.getExtra();

            if (WebView.HitTestResult.IMAGE_TYPE == type) {
                final String imageURL = result.getExtra();
                // Optimiertes JavaScript: Findet das Bild auch bei relativen Pfaden im HTML
                final String script = "javascript:(function() {" +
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

                BrowserActivity.ninjaWebView.evaluateJavascript(script, value -> {
                    if (null != value) {
                        // 1. Äußere JSON-Anführungszeichen entfernen
                        value = value.replaceAll("^\"|\"$", "").trim();
                        // 2. Maskierte Anführungszeichen (\") zu normalen (") machen
                        value = value.replace("\\\"", "\"");
                        // 3. WICHTIG: Die Textzeichen \n durch einen echten System-Zeilenumbruch ersetzen
                        value = value.replace("\\n", "\n").replace("\\r", "\r");
                    }
                    String finalValue = value;

                    this.runOnUiThread(() -> {
                        final String textToShow;
                        assert null != finalValue;
                        textToShow = switch (finalValue) {
                            case "", "null", "ERR_NOT_FOUND" -> BrowserActivity.context.getString(R.string.app_error) + ": ERR_ALT_NOT_FOUND";
                            case "ERR_NO_ALT_ATTR" -> BrowserActivity.context.getString(R.string.app_error) + ": ERR_NO_ALT_ATTR";
                            case "ERR_ALT_EMPTY" -> BrowserActivity.context.getString(R.string.app_error) + ": ERR_ALT_EMPTY";
                            default -> finalValue.replace("\n", " ").replace("\r", " ");
                        };
                        WebsiteInfoDialog.show(this.activity, BrowserActivity.ninjaWebView, textToShow, HelperUtils.domain(urlResult), urlResult);
                    });
                });
                return true;
            }
            if (WebView.HitTestResult.SRC_ANCHOR_TYPE == type || WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE == type) {

                this.showOverflow(null, null, 1, HelperUtils.domain(urlResult), urlResult, null, null, 0);
                return true;
            }
            return false;
        });

        HelperUtils.initAndLoadMenu(this);

        if ("no".equals(Objects.requireNonNull(sp.getString("saved_key_ok", "no")))) {
            this.sp.edit().putString("saved_key_ok", "yes")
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
            BrowserActivity.ninjaWebView.setProfileDefaultValues();

            final MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(BrowserActivity.context);
            final String m = this.getString(R.string.app_intro_a) + " " + this.getString(R.string.app_intro_b);
            builder.setTitle(R.string.app_name);
            builder.setMessage(m);
            builder.setIcon(R.drawable.icon_web);
            builder.setPositiveButton(R.string.app_ok, (dialog, whichButton) -> dialog.cancel());
            final AlertDialog dialog = builder.create();
            dialog.show();
            HelperUtils.setupDialog(BrowserActivity.context, dialog);
        }

        BrowserActivity.ninjaWebView.setBrowserController(this);
        BrowserActivity.ninjaWebView.setAlbumTitle(title, url);

        if (url.isEmpty()) BrowserActivity.ninjaWebView.loadUrl("about:blank");
        else BrowserActivity.ninjaWebView.loadUrl(url);

        if (null != currentAlbumController) {
            BrowserActivity.ninjaWebView.setPredecessor(this.currentAlbumController);
            //save currentAlbumController and use when TAB is closed via Back button
            final int index = BrowserContainer.indexOf(this.currentAlbumController) + 1;
            BrowserContainer.add(BrowserActivity.ninjaWebView, index);
        }
        else BrowserContainer.add(BrowserActivity.ninjaWebView);

        if (!foreground) BrowserActivity.ninjaWebView.deactivate();
        else {
            this.hideOverview();
            BrowserActivity.ninjaWebView.setBrowserController(this);
            BrowserActivity.ninjaWebView.activate();
            this.dialogOverview.cancel();
            this.showAlbum(BrowserActivity.ninjaWebView);
        }
        final View albumView = BrowserActivity.ninjaWebView.getAlbumView();
        this.tab_container.addView(albumView, WRAP_CONTENT, WRAP_CONTENT);
        this.updateOmniBox();
    }

    private synchronized void addAlbum(final String title, String url, boolean foreground) {
        this.setWebView(title, url, foreground);
    }

    private void triggerRebirth(final Context context) {
        this.sp.edit().putInt("restart_changed", 0).apply();
        this.sp.edit().putBoolean("restoreOnRestart", true).apply();
        final Snackbar snackbar = Snackbar.make(BrowserActivity.ninjaWebView, R.string.toast_restart, Snackbar.LENGTH_SHORT);
        HelperUtils.makeSnackbarRound(snackbar);
        snackbar.setAction(context.getString(R.string.app_ok), (v -> {
            final PackageManager packageManager = context.getPackageManager();
            final Intent intent = packageManager.getLaunchIntentForPackage(context.getPackageName());
            assert null != intent;
            final ComponentName componentName = intent.getComponent();
            final Intent mainIntent = Intent.makeRestartActivityTask(componentName);
            context.startActivity(mainIntent);
            System.exit(0);
        }));
        snackbar.show();
    }
}