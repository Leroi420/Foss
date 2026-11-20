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
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.LinearLayout;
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
import de.baumann.browser.browser.BrowserController;
import de.baumann.browser.browser.List_standard;
import de.baumann.browser.database.FaviconHelper;
import de.baumann.browser.view.CatToast;
import de.baumann.browser.view.MenuItem;
import de.baumann.browser.view.MenuItemOverflow;
import de.baumann.browser.view.NinjaWebView;
import de.baumann.browser.view.DialogWebsiteInfo;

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

    public static void addFilterItems(Activity activity, List<MenuItem> itemList) {
        if (activity == null || itemList == null) return;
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
                itemList.add(new MenuItem(title, 12 - i));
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
        List<MenuItemOverflow> list = new ArrayList<>();

        if (jsonString != null) {
            try {
                org.json.JSONArray jsonArray = new org.json.JSONArray(jsonString);
                for (int i = 0; i < jsonArray.length(); i++) {
                    org.json.JSONObject jsonObject = jsonArray.getJSONObject(i);
                    list.add(new MenuItemOverflow(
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
            list.add(new MenuItemOverflow("menu_openFav", R.drawable.icon_fav, true));
            list.add(new MenuItemOverflow("menu_fav", R.drawable.icon_fav_plus, true));
            list.add(new MenuItemOverflow("main_menu_new_tabOpen", R.drawable.icon_tab_plus, true));
            list.add(new MenuItemOverflow("main_menu_new_tab", R.drawable.icon_tab_background, true));
            list.add(new MenuItemOverflow("menu_closeTab", R.drawable.icon_tab_remove, true));
            list.add(new MenuItemOverflow("menu_other_searchSite", R.drawable.icon_search_site, true));
            list.add(new MenuItemOverflow("menu_reload", R.drawable.icon_refresh, true));
            list.add(new MenuItemOverflow("menu_share_link", R.drawable.icon_share, true));
            list.add(new MenuItemOverflow("menu_shareClipboard", R.drawable.icon_clipboard, true));
            list.add(new MenuItemOverflow("dialog_postOnWebsite", R.drawable.icon_post, true));
            list.add(new MenuItemOverflow("menu_save_bookmark", R.drawable.icon_bookmark, true));
            list.add(new MenuItemOverflow("menu_save_pdf", R.drawable.icon_file, true));
            list.add(new MenuItemOverflow("menu_save_as", R.drawable.icon_menu_save, true));
            list.add(new MenuItemOverflow("menu_shareOpenWith", R.drawable.icon_share_open_with, true));
            list.add(new MenuItemOverflow("menu_sc", R.drawable.icon_home, true));
            list.add(new MenuItemOverflow("menu_download", R.drawable.icon_download, true));
            list.add(new MenuItemOverflow("setting_label", R.drawable.icon_settings, true));
            list.add(new MenuItemOverflow("menu_restart", R.drawable.icon_restart, true));
            list.add(new MenuItemOverflow("menu_quit", R.drawable.icon_close, true));
            list.add(new MenuItemOverflow("menu_edit", R.drawable.icon_edit, true));
            list.add(new MenuItemOverflow("menu_delete", R.drawable.icon_delete, true));
            list.add(new MenuItemOverflow("menu_delete_entry", R.drawable.icon_delete_alt, true));
            list.add(new MenuItemOverflow("app_help", R.drawable.icon_help, true));

            try {
                org.json.JSONArray jsonArray = new org.json.JSONArray();
                for (MenuItemOverflow item : list) {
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
        Objects.requireNonNull(dialog.getWindow()).setGravity(Gravity.BOTTOM);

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
        if (activity == null || rootLayout == null) return;

        final LinearLayout textGroup = rootLayout.findViewById(R.id.textGroup);
        final TextView overflowURL = rootLayout.findViewById(R.id.overflowURL);
        final TextView overflowMessage = rootLayout.findViewById(R.id.overflowMessage);
        final TextView menuTitle = rootLayout.findViewById(R.id.overflowTitle);
        final FloatingActionButton buttonProfile = rootLayout.findViewById(R.id.buttonProfile);

        // 1. URL bereinigen & Domain einmalig extrahieren
        int httpIndex = (url != null) ? url.indexOf("http") : -1;
        final String onlyURL = (httpIndex >= 0) ? url.substring(httpIndex) : url;
        final String domain = (onlyURL != null && !onlyURL.isEmpty()) ? HelperUtils.domain(onlyURL) : "";

        // 2. Texte und Favicons setzen
        if (menuTitle != null) {
            menuTitle.setText(title != null ? title : "");
        }

        if (overflowMessage != null) {
            if (u != null && !u.isEmpty()) {
                overflowMessage.setText(u);
                overflowMessage.setVisibility(View.VISIBLE);
            } else {
                overflowMessage.setVisibility(View.GONE);
            }
        }

        if (overflowURL != null) {
            overflowURL.setText(onlyURL != null ? onlyURL : "");
            if (!domain.isEmpty()) {
                HelperUtils.setHighlightedText(activity, overflowURL, domain, onlyURL);
            }
        }

        FaviconHelper.setFavicon(activity, rootLayout, onlyURL, R.id.icon_start);

        // 3. Klick-Aktionen auf den Textbereich und den Profil-Button
        if (textGroup != null && url != null) {
            textGroup.setOnClickListener(view -> {
                dismissDialog(dialog);
                DialogWebsiteInfo.show(activity, webView, null, title, url);
            });
        }

        final BrowserController controller = NinjaWebView.getBrowserController();
        if (buttonProfile != null && controller != null && onlyURL != null) {
            controller.setProfileIcon(buttonProfile, onlyURL);

            buttonProfile.setOnClickListener(v -> {
                if (show) {
                    controller.showDialogFastToggle(domain, onlyURL, buttonProfile);
                    dismissDialog(dialog);
                } else {
                    CatToast.show(activity, "It is how it is.", 4);
                }
            });

            buttonProfile.setOnLongClickListener(v -> {
                PreferenceManager.getDefaultSharedPreferences(activity)
                        .edit()
                        .putString("profile", "profileStandard")
                        .apply();
                controller.setProfileIcon(buttonProfile, onlyURL);
                if (!new List_standard(activity).isWhite(onlyURL)) {
                    controller.reloadWebview();
                }
                dismissDialog(dialog);
                return true;
            });
        }
    }

    private static void dismissDialog(Dialog dialog) {
        if (dialog != null && dialog.isShowing()) dialog.dismiss();
    }

    public static void setupDialogDividers(@NonNull final View targetView, final View topDivider, final View bottomDivider) {
        if (targetView instanceof RecyclerView rv) {
            bindScrollableView(rv, topDivider, bottomDivider);
        } else if (targetView instanceof NestedScrollView nsv) {
            bindScrollableView(nsv, topDivider, bottomDivider);
        } else if (targetView instanceof ViewGroup container) {
            View scrollable = findScrollableView(container);
            if (scrollable != null) {
                bindScrollableView(scrollable, topDivider, bottomDivider);
            } else {
                container.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                    @Override
                    public void onLayoutChange(View v, int l, int t, int r, int b, int oL, int oT, int oR, int oB) {
                        View found = findScrollableView(container);
                        if (found != null) {
                            container.removeOnLayoutChangeListener(this);
                            bindScrollableView(found, topDivider, bottomDivider);
                        }
                    }
                });
            }
        }
    }

    private static void bindScrollableView(@NonNull View scrollable, View topDivider, View bottomDivider) {
        if (scrollable instanceof RecyclerView rv) {
            rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                    updateDividers(recyclerView, topDivider, bottomDivider);
                }
            });
        } else if (scrollable instanceof NestedScrollView nsv) {
            nsv.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, x, y, oldX, oldY) ->
                    updateDividers(v, topDivider, bottomDivider));
        }

        // Initiale Prüfung & automatische Aktualisierung bei Größen-/Inhaltsänderungen
        scrollable.addOnLayoutChangeListener((v, l, t, r, b, oL, oT, oR, oB) ->
                updateDividers(scrollable, topDivider, bottomDivider));
    }

    private static void updateDividers(@NonNull View scrollable, View topDivider, View bottomDivider) {
        if (scrollable.getVisibility() != View.VISIBLE) return;
        toggleDivider(topDivider, scrollable.canScrollVertically(-1));
        toggleDivider(bottomDivider, scrollable.canScrollVertically(1));
    }

    private static View findScrollableView(ViewGroup viewGroup) {
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View child = viewGroup.getChildAt(i);
            if (child instanceof RecyclerView || child instanceof NestedScrollView) {
                return child;
            }
            if (child instanceof ViewGroup vg) {
                View found = findScrollableView(vg);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void toggleDivider(final View divider, boolean show) {
        if (divider == null) return;

        boolean isShown = Boolean.TRUE.equals(divider.getTag());
        int targetVisibility = show ? View.VISIBLE : View.INVISIBLE;
        if (isShown == show && divider.getVisibility() == targetVisibility) return;

        divider.setTag(show);
        divider.animate().cancel();

        if (show) {
            if (divider.getVisibility() != View.VISIBLE) {
                divider.setAlpha(0f);
                divider.setVisibility(View.VISIBLE);
            }
            divider.animate().alpha(1f).setDuration(140).withEndAction(null).start();
        } else if (divider.getVisibility() == View.VISIBLE) {
            divider.animate()
                    .alpha(0f)
                    .setDuration(140)
                    .withEndAction(() -> divider.setVisibility(View.INVISIBLE))
                    .start();
        }
    }

    public static Activity getActivity(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity activity) return activity;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }

    public static void setupRecylerView (Context context, View dialogView, RecyclerView.Adapter<?> adapter) {
        final RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerView);
        if (recyclerView == null) return;

        final View scrollDividerTop = dialogView.findViewById(R.id.scrollDividerTop);
        final View scrollDividerBottom = dialogView.findViewById(R.id.scrollDividerBottom);
        if (scrollDividerTop != null && scrollDividerBottom != null) {
            setupDialogDividers(recyclerView, scrollDividerTop, scrollDividerBottom);
        }

        final int orientation = context.getResources().getConfiguration().orientation;
        final int spanCount = (orientation == Configuration.ORIENTATION_LANDSCAPE) ? 2 : 1;
        final int topSpacing = context.getResources().getDimensionPixelSize(R.dimen.spacing_medium);
        recyclerView.setLayoutManager(new GridLayoutManager(context, spanCount));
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

    public static void attachFastScroller(@NonNull RecyclerView rv) {
        rv.setVerticalScrollBarEnabled(false);

        final float density = rv.getResources().getDisplayMetrics().density;
        final int thumbWidth = (int) (6 * density);
        final int thumbHeight = (int) (48 * density);
        final int touchWidth = (int) (28 * density);
        final int marginEnd = (int) (3 * density);

        final int colorIdle = 0xFF757575;
        final int colorActive = com.google.android.material.color.MaterialColors.getColor(
                rv, com.google.android.material.R.attr.colorSecondaryContainer, 0xFF6750A4);

        final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        final boolean[] isDragging = {false};
        final float[] alpha = {0f};

        final android.animation.ValueAnimator fadeAnim = android.animation.ValueAnimator.ofFloat(0f, 1f);
        fadeAnim.setDuration(180);
        fadeAnim.addUpdateListener(anim -> {
            alpha[0] = (float) anim.getAnimatedValue();
            rv.invalidate();
        });

        final Runnable hideRunnable = () -> {
            fadeAnim.setFloatValues(alpha[0], 0f);
            fadeAnim.start();
        };

        rv.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void onDrawOver(@NonNull android.graphics.Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                if (alpha[0] <= 0f && !isDragging[0]) return;
                int range = parent.computeVerticalScrollRange();
                int extent = parent.computeVerticalScrollExtent();
                if (range <= extent) return;

                int offset = parent.computeVerticalScrollOffset();
                float ratio = (float) offset / (range - extent);
                float top = ratio * (parent.getHeight() - thumbHeight);
                float left = parent.getWidth() - thumbWidth - marginEnd;

                paint.setColor(isDragging[0] ? colorActive : colorIdle);
                paint.setAlpha(isDragging[0] ? 240 : (int) (160 * alpha[0]));
                c.drawRoundRect(left, top, left + thumbWidth, top + thumbHeight, thumbWidth / 2f, thumbWidth / 2f, paint);
            }
        });

        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy != 0) {
                    rv.removeCallbacks(hideRunnable);
                    if (alpha[0] < 1f && !fadeAnim.isRunning()) {
                        fadeAnim.setFloatValues(alpha[0], 1f);
                        fadeAnim.start();
                    }
                    rv.postDelayed(hideRunnable, 1200);
                }
            }
        });

        rv.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView r, @NonNull android.view.MotionEvent e) {
                if (e.getAction() == android.view.MotionEvent.ACTION_DOWN
                        && e.getX() >= r.getWidth() - touchWidth
                        && r.computeVerticalScrollRange() > r.computeVerticalScrollExtent()) {
                    isDragging[0] = true;
                    fadeAnim.cancel();
                    alpha[0] = 1f;
                    r.removeCallbacks(hideRunnable);
                    r.invalidate();
                    return true;
                }
                return false;
            }

            @Override
            public void onTouchEvent(@NonNull RecyclerView r, @NonNull android.view.MotionEvent e) {
                if (!isDragging[0]) return;
                if (e.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                    int range = r.computeVerticalScrollRange();
                    int extent = r.computeVerticalScrollExtent();
                    int maxOffset = range - extent;
                    if (maxOffset > 0) {
                        float ratio = Math.max(0f, Math.min(1f, (e.getY() - thumbHeight / 2f) / (r.getHeight() - thumbHeight)));
                        int targetOffset = (int) (ratio * maxOffset);
                        int currentOffset = r.computeVerticalScrollOffset();
                        r.scrollBy(0, targetOffset - currentOffset);
                    }
                } else if (e.getAction() == android.view.MotionEvent.ACTION_UP || e.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    isDragging[0] = false;
                    r.postDelayed(hideRunnable, 1200);
                    r.invalidate();
                }
            }
        });
    }


}
