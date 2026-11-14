/*
    This file is part of the browser WebApp.

    browser WebApp is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    browser WebApp is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with the browser webview app.

    If not, see <http://www.gnu.org/licenses/>.
 */

package de.baumann.browser.unit;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.style.ForegroundColorSpan;
import android.text.util.Linkify;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.widget.AbsListView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.PreferenceManager;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.baumann.browser.R;
import de.baumann.browser.activity.BrowserActivity;
import de.baumann.browser.activity.Settings_Menu;
import de.baumann.browser.browser.List_standard;
import de.baumann.browser.database.FaviconHelper;
import de.baumann.browser.view.CatToast;
import de.baumann.browser.view.GridItem;
import de.baumann.browser.view.MenuItem;
import de.baumann.browser.view.NinjaWebView;
import de.baumann.browser.view.WebsiteInfoDialog;

public class HelperUtils {
    private static SharedPreferences sp;

    // Hilfsmethode, um SharedPreferences sicher ohne Memory-Leaks zu holen
    private static SharedPreferences getSp(Context context) {
        if (sp == null && context != null) {
            sp = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
        }
        return sp;
    }

    public static void createShortcut(Context context, String title, String url) {
        if (context == null || url == null) return;

        Icon icon = null;
        try (FaviconHelper faviconHelper = new FaviconHelper(context)) {
            Bitmap favicon = faviconHelper.getFavicon(url);
            if (favicon != null && !favicon.isRecycled()) {
                icon = Icon.createWithBitmap(favicon);
            }
        } catch (Exception e) {
            android.util.Log.e("FOSS Browser", "Shortcut-Icon Fehler: " + e.getMessage());
        }

        // Zentraler Fallback, falls das Favicon nicht geladen werden konnte
        if (icon == null) {
            int appIconResId = context.getApplicationInfo().icon;
            icon = Icon.createWithResource(context, appIconResId != 0 ? appIconResId : android.R.drawable.sym_def_app_icon);
        }

        ShortcutManager shortcutManager = context.getSystemService(ShortcutManager.class);
        if (shortcutManager != null && shortcutManager.isRequestPinShortcutSupported()) {
            Intent shortcutIntent = new Intent(context, BrowserActivity.class)
                    .setAction(Intent.ACTION_VIEW)
                    .setData(Uri.parse(url));

            ShortcutInfo pinShortcutInfo = new ShortcutInfo.Builder(context, url)
                    .setShortLabel(title)
                    .setLongLabel(title)
                    .setIcon(icon)
                    .setIntent(shortcutIntent)
                    .build();

            shortcutManager.requestPinShortcut(pinShortcutInfo, null);
        }
    }

    public static String domain(String url) {
        if (url == null) return "";

        String trimmedUrl = url.trim().toLowerCase();
        if (trimmedUrl.isEmpty()) return "";
        // Regex für ein reines Domain-Format (z. B. xy.de, www.xy.de, ://domain.com)
        // Erlaubt optionale Subdomains, verlangt aber eine Endung (2-12 Zeichen) und KEINE Pfade (/)
        Pattern domainPattern = Pattern.compile("^(?:www\\.)?([a-zA-Z0-9.-]+\\.[a-zA-Z]{2,12})$");
        Matcher matcher = domainPattern.matcher(trimmedUrl);
        // Wenn es dem Domain-Format entspricht, direkt die Domain (ohne www.) zurückgeben
        if (matcher.matches()) {
            return matcher.group(1); // group(1) enthält die Domain bereits OHNE "www."
        }
        // --- Ab hier läuft der normale Code für komplexe URLs (z.B. mit http:// oder /pfad) ---
        if (!trimmedUrl.contains("://") && !trimmedUrl.startsWith("//")) {
            trimmedUrl = "https://" + trimmedUrl;
        }
        try {
            android.net.Uri uri = android.net.Uri.parse(trimmedUrl);
            String host = uri.getHost();
            return host != null ? host.replace("www.", "").trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

    public static void initTheme(Activity context) {
        if (context == null) return;
        SharedPreferences preferences = getSp(context);
        if (preferences.getBoolean("useDynamicColor", false)) {
            switch (Objects.requireNonNull(preferences.getString("sp_theme", "1"))) {
                case "2" -> context.setTheme(R.style.AppTheme_wallpaper_day);
                case "3" -> context.setTheme(R.style.AppTheme_wallpaper_night);
                default -> context.setTheme(R.style.AppTheme_wallpaper);
            }
        } else {
            context.setTheme(R.style.AppTheme);
        }
    }

    public static void addFilterItems(Activity activity, List<GridItem> gridList) {
        if (activity == null || gridList == null) return;
        SharedPreferences preferences = getSp(activity);

        // R.string.setting_theme_system wurde hier entfernt (jetzt 11 Elemente)
        int[] colorResIds = {
                R.string.color_red, R.string.color_pink, R.string.color_purple, R.string.color_blue,
                R.string.color_teal, R.string.color_green, R.string.color_lime, R.string.color_yellow,
                R.string.color_orange, R.string.color_brown, R.string.color_grey
        };

        // Die Schleife läuft jetzt nur noch bis 11 (i <= 11)
        for (int i = 1; i <= 11; i++) {
            String suffix = String.format(java.util.Locale.US, "%02d", i);
            if (preferences.getBoolean("filter_" + suffix, true)) {
                String defaultColorName = activity.getString(colorResIds[i - 1]);
                String title = preferences.getString("icon_" + suffix, defaultColorName);
                gridList.add(new GridItem(title, 12 - i));
            }
        }
    }

    public static void setFilterIcons(Context context, MaterialCardView ib_icon, long newIcon) {
        if (context == null || ib_icon == null) return;
        int iconIndex = (int) (newIcon & 15);

        int[] colors = {
                0, R.color.grey, R.color.brown, R.color.orange, R.color.yellow,
                R.color.lime, R.color.green, R.color.teal, R.color.blue,
                R.color.purple, R.color.pink, R.color.red
        };

        if (iconIndex >= 1 && iconIndex < colors.length) {
            int rawColor = ContextCompat.getColor(context, colors[iconIndex]);
            int harmonizedColor = com.google.android.material.color.MaterialColors.harmonizeWithPrimary(context, rawColor);
            ib_icon.setCardBackgroundColor(harmonizedColor);
        } else if (iconIndex == 0) {
            int defaultColor = com.google.android.material.color.MaterialColors.getColor(ib_icon, com.google.android.material.R.attr.colorSurfaceContainerHighest);
            int harmonizedColor = com.google.android.material.color.MaterialColors.harmonizeWithPrimary(context, defaultColor);
            ib_icon.setCardBackgroundColor(harmonizedColor);
        }
    }

    public static void showSoftKeyboard(EditText editText) {
        if (editText == null) return;
        editText.requestFocus();
        editText.postDelayed(() -> {
            Context context = editText.getContext();
            if (context instanceof Activity activity) {
                WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
                controller.show(WindowInsetsCompat.Type.ime());
            } else {
                InputMethodManager imm = context.getSystemService(InputMethodManager.class);
                if (imm != null) {
                    imm.showSoftInput(editText, 0);
                }
            }
            editText.selectAll();
        }, 200);
    }

    public static void setupDialog(Context context, Dialog dialog) {
        TypedValue tv = new TypedValue();
        context.getTheme().resolveAttribute(androidx.appcompat.R.attr.colorError, tv, true);
        ImageView iv = dialog.findViewById(android.R.id.icon);
        if (iv != null) iv.setColorFilter(tv.data, PorterDuff.Mode.SRC_IN);
        if (dialog.getWindow() != null) dialog.getWindow().setGravity(Gravity.BOTTOM);
    }

    public static void setHighlightedText(@NonNull Context context, @NonNull TextView tv, @NonNull String textToHighlight) {
        setHighlightedText(context, tv, textToHighlight, null);
    }

    public static void setHighlightedText(@NonNull Context context, @NonNull TextView tv, @NonNull String textToHighlight, @Nullable String url) {
        // 1. Immer zuerst setzen, damit auch recycelte Views ohne Treffer sauber abgeschnitten werden
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);

        if (textToHighlight.isEmpty()) return;

        String text = tv.getText().toString();
        String lowerText = text.toLowerCase(Locale.ROOT);
        String lowerSearch = textToHighlight.toLowerCase(Locale.ROOT);

        int index = lowerText.indexOf(lowerSearch);
        if (index == -1) return; // Jetzt darf hier gefahrlos abgebrochen werden

        boolean isWhite = false;
        if (url != null) {
            try {
                isWhite = new List_standard(context).isWhite(url);
            } catch (Exception e) {
                Log.e("HelperUtils", "Error loading lists", e);
            }
        }

        int attr = (url == null || isWhite) ? androidx.appcompat.R.attr.colorError : com.google.android.material.R.attr.colorOnSurface;
        int color = resolveThemeColor(context, attr);

        SpannableString wordToSpan = new SpannableString(text);
        int len = lowerSearch.length();

        while (index != -1) {
            wordToSpan.setSpan(new ForegroundColorSpan(color), index, index + len, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            index = lowerText.indexOf(lowerSearch, index + len);
        }

        tv.setText(wordToSpan, TextView.BufferType.SPANNABLE);
    }


    private static int resolveThemeColor(Context context, int attributeResId) {
        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(attributeResId, typedValue, true);
        return typedValue.data;
    }

    public static void initAndLoadMenu(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(Settings_Menu.PREF_NAME, Context.MODE_PRIVATE);
        String jsonString = sharedPreferences.getString(Settings_Menu.KEY_LIST, null);
        List<MenuItem> list = new ArrayList<>();

        if (jsonString != null) {
            try {
                org.json.JSONArray jsonArray = new org.json.JSONArray(jsonString);
                for (int i = 0; i < jsonArray.length(); i++) {
                    org.json.JSONObject jsonObject = jsonArray.getJSONObject(i);
                    list.add(new MenuItem(
                            jsonObject.optString("title", ""),
                            jsonObject.optInt("iconResId", 0),
                            jsonObject.optBoolean("isSelected", true)
                    ));
                }
            } catch (org.json.JSONException e) {
                android.util.Log.e("SettingsMenu", "Fehler beim Initialisieren der Liste", e);
                list.clear();
            }
        }

        if (list.isEmpty()) {
            // SPRACHSICHER: Wir speichern die festen XML-String-Keys statt den übersetzten Texten!
            list.add(new MenuItem("menu_openFav", R.drawable.icon_fav, true));
            list.add(new MenuItem("menu_fav", R.drawable.icon_fav_plus, true));
            list.add(new MenuItem("main_menu_new_tabOpen", R.drawable.icon_tab_plus, true));
            list.add(new MenuItem("main_menu_new_tab", R.drawable.icon_tab_background, true));
            list.add(new MenuItem("menu_closeTab", R.drawable.icon_tab_remove, true));
            list.add(new MenuItem("menu_other_searchSite", R.drawable.icon_search_site, true));
            list.add(new MenuItem("menu_reload", R.drawable.icon_refresh, true));
            list.add(new MenuItem("menu_share_link", R.drawable.icon_share, true));
            list.add(new MenuItem("menu_shareClipboard", R.drawable.icon_clipboard, true));
            list.add(new MenuItem("dialog_postOnWebsite", R.drawable.icon_post, true));
            list.add(new MenuItem("menu_save_bookmark", R.drawable.icon_bookmark, true));
            list.add(new MenuItem("menu_save_pdf", R.drawable.icon_file, true));
            list.add(new MenuItem("menu_save_as", R.drawable.icon_menu_save, true));
            list.add(new MenuItem("menu_shareOpenWith", R.drawable.icon_share_open_with, true));
            list.add(new MenuItem("menu_sc", R.drawable.icon_home, true));
            list.add(new MenuItem("menu_download", R.drawable.icon_download, true));
            list.add(new MenuItem("setting_label", R.drawable.icon_settings, true));
            list.add(new MenuItem("menu_restart", R.drawable.icon_restart, true));
            list.add(new MenuItem("menu_quit", R.drawable.icon_close, true));
            list.add(new MenuItem("menu_edit", R.drawable.icon_edit, true));
            list.add(new MenuItem("menu_delete", R.drawable.icon_delete, true));
            list.add(new MenuItem("menu_delete_entry", R.drawable.icon_delete_alt, true));
            list.add(new MenuItem("app_help", R.drawable.icon_help, true));

            try {
                org.json.JSONArray jsonArray = new org.json.JSONArray();
                for (MenuItem item : list) {
                    org.json.JSONObject jsonObject = new org.json.JSONObject();
                    jsonObject.put("title", item.getTitle());
                    jsonObject.put("iconResId", item.getIconResId());
                    jsonObject.put("isSelected", item.isSelected());
                    jsonArray.put(jsonObject);
                }
                sharedPreferences.edit().putString(Settings_Menu.KEY_LIST, jsonArray.toString()).apply();
            } catch (org.json.JSONException e) {
                android.util.Log.e("SettingsMenu", "Fehler beim Speichern der Defaults", e);
            }
        }
    }

    public static void showCustomMaterialDialogWithTwoActions(
            Context context, int dialogIconResId, String title, String text, String link,
            BooleanSupplier positiveActionListener, BooleanSupplier negativeActionListener) {

        // 1. Text und Link für die Nachricht zusammenbauen
        StringBuilder dialogMessage = new StringBuilder();
        if (!TextUtils.isEmpty(text)) {
            dialogMessage.append(text);
        }
        if (!TextUtils.isEmpty(link)) {
            if (!android.text.TextUtils.isEmpty(dialogMessage)) {
                dialogMessage.append("\n\n");
            }
            dialogMessage.append(link);
        }

        // 2. Dialog mit Titel und dem Standard-Icon aufbauen
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(dialogMessage.toString())
                .setCancelable(true);

        // Setzt das normale Icon aus deinem drawable-Ordner, falls übergeben (ungleich 0)
        if (dialogIconResId != 0) {
            builder.setIcon(dialogIconResId);
        }

        // 3. Positiver Button (OK)
        if (positiveActionListener != null) {
            builder.setPositiveButton(android.R.string.ok, (dialog, which) -> {
                if (positiveActionListener.getAsBoolean()) {
                    dialog.dismiss();
                }
            });
        }

        // 4. Negativer Button (Abbrechen)
        if (negativeActionListener != null) {
            builder.setNegativeButton(android.R.string.cancel, (dialog, which) -> {
                if (negativeActionListener.getAsBoolean()) {
                    dialog.dismiss();
                }
            });
        }

        // 5. Dialog anzeigen
        androidx.appcompat.app.AlertDialog dialog = builder.show();
        HelperUtils.setupDialog(context, dialog);

        // 6. Links im Text automatisch klickbar machen
        TextView messageTextView = dialog.findViewById(android.R.id.message);
        if (messageTextView != null) {
            Linkify.addLinks(messageTextView, Linkify.WEB_URLS | Linkify.EMAIL_ADDRESSES);
            messageTextView.setMovementMethod(LinkMovementMethod.getInstance());
        }
    }

    public static void makeSnackbarRound(Snackbar snackbar) {
        View snackbarView = snackbar.getView();
        TextView textView = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
        if (textView != null) textView.setMaxLines(30);

        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.RECTANGLE);
        background.setCornerRadius(60f);

        if (snackbarView.getBackground() instanceof ColorDrawable colorDrawable) {
            background.setColor(colorDrawable.getColor());
        } else {
            background.setColor(Color.parseColor("#323232"));
        }

        snackbarView.setBackground(background);
        snackbar.setTextMaxLines(100);
    }

    public static void setupCardView(Activity activity, View rootLayout, String title, String url, WebView webView, String u, Dialog dialog, boolean show) {

        LinearLayout textGroup = rootLayout.findViewById(R.id.textGroup);
        TextView overflowURL = rootLayout.findViewById(R.id.overflowURL);
        TextView overflowMessage = rootLayout.findViewById(R.id.overflowMessage);
        TextView menuTitle = rootLayout.findViewById(R.id.overflowTitle);
        FloatingActionButton buttonProfile = rootLayout.findViewById(R.id.buttonProfile);

        String onlyURL = (url != null && url.contains("http")) ? url.substring(url.indexOf("http")) : url;

        if (overflowURL != null) overflowURL.setText(onlyURL);
        if (overflowMessage != null) {
            if (u != null) overflowMessage.setText(u);
            else overflowMessage.setVisibility(View.GONE);
        }
        if (menuTitle != null) menuTitle.setText(title);

        if (overflowURL != null && url != null) {
            HelperUtils.setHighlightedText(activity, overflowURL, HelperUtils.domain(url), url);
        }

        if (textGroup != null && url != null) {
            textGroup.setOnClickListener(view -> WebsiteInfoDialog.show(activity, webView, null, title, url));
        }

        if (buttonProfile != null && onlyURL != null) {
            NinjaWebView.getBrowserController().setProfileIcon(buttonProfile, onlyURL);
        }
        FaviconHelper.setFavicon(activity, rootLayout, onlyURL, R.id.icon_start);

        if (buttonProfile != null && url != null) {
            buttonProfile.setOnClickListener(v -> {
                if (show) {
                    NinjaWebView.getBrowserController().showDialogFastToggle(HelperUtils.domain(url), url, buttonProfile);
                } else {
                    CatToast.show(activity, "It is how it is.", 4);
                }
            });

            buttonProfile.setOnLongClickListener(v -> {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
                preferences.edit().putString("profile", "profileStandard").apply();
                NinjaWebView.getBrowserController().setProfileIcon(buttonProfile, url);
                boolean isWhite = new List_standard(activity).isWhite(url);
                if (!isWhite) {
                    NinjaWebView.getBrowserController().reloadWebview();
                }
                if (dialog != null) {
                    dialog.cancel();
                }
                return true;
            });
        }
    }

    public static void setupDialogDividers(@NonNull final View scrollView, final View topDivider, final View bottomDivider) {

        // --- 1. RECYCLERVIEW ---
        if (scrollView instanceof RecyclerView) {
            ((RecyclerView) scrollView).addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    super.onScrolled(recyclerView, dx, dy);
                    if (recyclerView.getVisibility() != View.VISIBLE) return;
                    toggleDivider(topDivider, recyclerView.canScrollVertically(-1));
                    toggleDivider(bottomDivider, recyclerView.canScrollVertically(1));
                }
            });

            // --- 2. NESTEDSCROLLVIEW ---
        } else if (scrollView instanceof NestedScrollView) {
            ((NestedScrollView) scrollView).setOnScrollChangeListener(
                    (NestedScrollView.OnScrollChangeListener) (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
                        if (v.getVisibility() != View.VISIBLE) return;
                        toggleDivider(topDivider, v.canScrollVertically(-1));
                        toggleDivider(bottomDivider, v.canScrollVertically(1));
                    });

            // --- 3. LISTVIEW & GRIDVIEW (AbsListView) ---
        } else if (scrollView instanceof ListView || scrollView instanceof GridView) {
            ((AbsListView) scrollView).setOnScrollListener(new AbsListView.OnScrollListener() {
                @Override
                public void onScrollStateChanged(AbsListView view, int scrollState) {}

                @Override
                public void onScroll(AbsListView view, int firstVisibleItem, int visibleItemCount, int totalItemCount) {
                    if (view.getVisibility() != View.VISIBLE) return;
                    if (totalItemCount == 0) {
                        toggleDivider(topDivider, false);
                        toggleDivider(bottomDivider, false);
                        return;
                    }

                    // Oben prüfen
                    boolean canScrollUp = false;
                    if (firstVisibleItem > 0) {
                        canScrollUp = true;
                    } else {
                        View firstChild = view.getChildAt(0);
                        if (firstChild != null) {
                            canScrollUp = firstChild.getTop() < 0;
                        }
                    }

                    // Unten prüfen
                    boolean lastItemVisible = (firstVisibleItem + visibleItemCount) >= totalItemCount;
                    boolean canScrollDown = true;
                    if (lastItemVisible) {
                        View lastChild = view.getChildAt(view.getChildCount() - 1);
                        if (lastChild != null) {
                            canScrollDown = lastChild.getBottom() > view.getHeight();
                        } else {
                            canScrollDown = false;
                        }
                    }

                    toggleDivider(topDivider, canScrollUp);
                    toggleDivider(bottomDivider, canScrollDown);
                }
            });

            // --- 4. FRAMELAYOUT / CONTAINER (z.B. für Einstellungs-Fragmente) ---
        } else if (scrollView instanceof ViewGroup) {
            final RecyclerView internalRecyclerView = findRecyclerView((ViewGroup) scrollView);

            if (internalRecyclerView != null) {
                internalRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
                    @Override
                    public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                        super.onScrolled(recyclerView, dx, dy);
                        if (recyclerView.getVisibility() != View.VISIBLE) return;
                        toggleDivider(topDivider, recyclerView.canScrollVertically(-1));
                        toggleDivider(bottomDivider, recyclerView.canScrollVertically(1));
                    }
                });
            } else {
                scrollView.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    @Override
                    public void onLayoutChange(View v, int l, int t, int r, int b, int oL, int oT, int oR, int oB) {
                        RecyclerView rv = findRecyclerView((ViewGroup) scrollView);
                        if (rv != null) {
                            scrollView.removeOnLayoutChangeListener(this);
                            setupDialogDividers(rv, topDivider, bottomDivider);
                        }
                    }
                });
            }
        }

        // Initiale Prüfung direkt nach dem Layout-Aufbau (jetzt korrigiert für verschachtelte Views)
        scrollView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                scrollView.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                if (scrollView.getVisibility() != View.VISIBLE) return;

                // Hier suchen wir die echte scrollbare View für den Initialisierungs-Check
                View actualScrollView = scrollView;
                if (scrollView instanceof ViewGroup && !(scrollView instanceof RecyclerView || scrollView instanceof ListView || scrollView instanceof GridView || scrollView instanceof NestedScrollView)) {
                    RecyclerView rv = findRecyclerView((ViewGroup) scrollView);
                    if (rv != null) {
                        actualScrollView = rv;
                    }
                }

                toggleDivider(topDivider, actualScrollView.canScrollVertically(-1));
                toggleDivider(bottomDivider, actualScrollView.canScrollVertically(1));
            }
        });
    }

    private static RecyclerView findRecyclerView(ViewGroup viewGroup) {
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View child = viewGroup.getChildAt(i);
            if (child instanceof RecyclerView) {
                return (RecyclerView) child;
            } else if (child instanceof ViewGroup) {
                RecyclerView rv = findRecyclerView((ViewGroup) child);
                if (rv != null) return rv;
            }
        }
        return null;
    }

    private static void toggleDivider(final View divider, boolean show) {
        // Wenn 'null' übergeben wurde, machen wir einfach gar nichts
        if (divider == null) {
            return;
        }

        if (show) {
            if (divider.getVisibility() != View.VISIBLE) {
                divider.setVisibility(View.VISIBLE);
                divider.setAlpha(0f);
                divider.animate().alpha(1f).setDuration(140).start();
            }
        } else {
            if (divider.getVisibility() == View.VISIBLE) {
                divider.animate().alpha(0f).setDuration(140).withEndAction(() -> divider.setVisibility(View.INVISIBLE)).start();
            }
        }
    }

    public static Activity getActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity activity) return activity;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    public static void setupGridRecyclerView(Context context, View dialogView, RecyclerView.Adapter<?> adapter) {
        final RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerViewGrid);
        if (recyclerView == null) return;

        final View scrollDividerTop = dialogView.findViewById(R.id.scrollDividerTop);
        final View scrollDividerBottom = dialogView.findViewById(R.id.scrollDividerBottom);
        if (scrollDividerTop != null && scrollDividerBottom != null) {
            setupDialogDividers(recyclerView, scrollDividerTop, scrollDividerBottom);
        }

        final int orientation = context.getResources().getConfiguration().orientation;
        final int spanCount = (orientation == Configuration.ORIENTATION_LANDSCAPE) ? 2 : 1;
        recyclerView.setLayoutManager(new GridLayoutManager(context, spanCount));

        final int topSpacing = context.getResources().getDimensionPixelSize(R.dimen.spacing_medium);
        recyclerView.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                                       @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                int position = parent.getChildAdapterPosition(view);
                if (position != RecyclerView.NO_POSITION && position < spanCount) {
                    outRect.top = topSpacing;
                }
            }
        });
        recyclerView.setAdapter(adapter);
    }

}
