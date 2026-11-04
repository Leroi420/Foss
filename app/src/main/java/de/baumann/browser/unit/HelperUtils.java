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

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.inputmethod.InputMethodManager;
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
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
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
import de.baumann.browser.view.GridItem;
import de.baumann.browser.view.MenuItem;
import de.baumann.browser.view.NinjaToast;
import de.baumann.browser.view.NinjaWebView;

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

        int[] colorResIds = {
                R.string.color_red, R.string.color_pink, R.string.color_purple, R.string.color_blue,
                R.string.color_teal, R.string.color_green, R.string.color_lime, R.string.color_yellow,
                R.string.color_orange, R.string.color_brown, R.string.color_grey, R.string.setting_theme_system
        };

        for (int i = 1; i <= 12; i++) {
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

        if (iconIndex >= 1 && iconIndex <= 11) {
            ib_icon.setCardBackgroundColor(ContextCompat.getColor(context, colors[iconIndex]));
        } else if (iconIndex == 0) {
            TypedValue typedValue = new TypedValue();
            context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorSecondaryContainer, typedValue, true);
            ib_icon.setCardBackgroundColor(typedValue.data);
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

    public static void setHighlightedText(@NonNull Context context, @NonNull TextView tv, @NonNull String textToHighlight, @Nullable String url) {
        if (textToHighlight.isEmpty()) return;

        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setSingleLine(true);

        String text = tv.getText().toString();
        SpannableString wordToSpan = new SpannableString(text);
        boolean isWhite = false;

        // OPTIMIERUNG: Nur prüfen, wenn überhaupt eine URL übergeben wurde
        if (url != null) {
            try {
                isWhite = new List_standard(context).isWhite(url);
            } catch (Exception e) {
                android.util.Log.e("HelperUtils", "Error loading lists: " + e);
            }
        }

        int attr = (url == null || isWhite) ? androidx.appcompat.R.attr.colorError : com.google.android.material.R.attr.colorOnSurface;
        int color = resolveThemeColor(context, attr);

        String lowerText = text.toLowerCase(Locale.ROOT);
        String lowerSearch = textToHighlight.toLowerCase(Locale.ROOT);
        int len = lowerSearch.length();

        // Schleife läuft nur, wenn der Text auch wirklich existiert
        if (len > 0) {
            int index = lowerText.indexOf(lowerSearch);
            while (index != -1) {
                wordToSpan.setSpan(new ForegroundColorSpan(color), index, index + len, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                index = lowerText.indexOf(lowerSearch, index + len);
            }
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
            list.add(new MenuItem(context.getString(R.string.menu_openFav), R.drawable.icon_fav, true));
            list.add(new MenuItem(context.getString(R.string.menu_fav), R.drawable.icon_fav_plus, true));
            list.add(new MenuItem(context.getString(R.string.main_menu_new_tabOpen), R.drawable.icon_tab_plus, true));
            list.add(new MenuItem(context.getString(R.string.main_menu_new_tab), R.drawable.icon_tab_background, true));
            list.add(new MenuItem(context.getString(R.string.menu_closeTab), R.drawable.icon_tab_remove, true));
            list.add(new MenuItem(context.getString(R.string.menu_other_searchSite), R.drawable.icon_search_site, true));
            list.add(new MenuItem(context.getString(R.string.menu_reload), R.drawable.icon_refresh, true));
            list.add(new MenuItem(context.getString(R.string.menu_share_link), R.drawable.icon_share, true));
            list.add(new MenuItem(context.getString(R.string.menu_shareClipboard), R.drawable.icon_clipboard, true));
            list.add(new MenuItem(context.getString(R.string.dialog_postOnWebsite), R.drawable.icon_post, true));
            list.add(new MenuItem(context.getString(R.string.menu_save_bookmark), R.drawable.icon_bookmark, true));
            list.add(new MenuItem(context.getString(R.string.menu_save_pdf), R.drawable.icon_file, true));
            list.add(new MenuItem(context.getString(R.string.menu_save_as), R.drawable.icon_menu_save, true));
            list.add(new MenuItem(context.getString(R.string.menu_shareOpenWith), R.drawable.icon_share_open_with, true));
            list.add(new MenuItem(context.getString(R.string.menu_sc), R.drawable.icon_home, true));
            list.add(new MenuItem(context.getString(R.string.menu_download), R.drawable.icon_download, true));
            list.add(new MenuItem(context.getString(R.string.setting_label), R.drawable.icon_settings, true));
            list.add(new MenuItem(context.getString(R.string.menu_restart), R.drawable.icon_restart, true));
            list.add(new MenuItem(context.getString(R.string.menu_quit), R.drawable.icon_close, true));
            list.add(new MenuItem(context.getString(R.string.menu_edit), R.drawable.icon_edit, true));
            list.add(new MenuItem(context.getString(R.string.menu_delete), R.drawable.icon_delete, true));
            list.add(new MenuItem(context.getString(R.string.menu_delete_entry), R.drawable.icon_delete_alt, true));
            list.add(new MenuItem(context.getString(R.string.app_help), R.drawable.icon_help, true));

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
    public static void showCustomSnackbarWithTwoActions(
            Context context, View parentView, View anchorView, String title, String text, String link,
            int firstIconResId, BooleanSupplier firstActionListener,
            int secondIconResId, BooleanSupplier secondActionListener) {

        SpannableStringBuilder snackbarText = new SpannableStringBuilder();
        if (title != null && !title.isEmpty()) {
            snackbarText.append(title).setSpan(new StyleSpan(Typeface.BOLD), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (!TextUtils.isEmpty(text)) {
            if (!snackbarText.toString().isEmpty()) {
                snackbarText.append("\n\n");
            }
            snackbarText.append(text);
        }

        int currentNightMode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        int backgroundColor = (currentNightMode == Configuration.UI_MODE_NIGHT_YES) ? Color.parseColor("#E0E0E0") : Color.parseColor("#323232");
        ColorStateList contentColor = ColorStateList.valueOf((currentNightMode == Configuration.UI_MODE_NIGHT_YES) ? Color.BLACK : Color.WHITE);

        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorPrimaryInverse, typedValue, true);
        int inversePrimaryColor = typedValue.data;

        @SuppressLint("InflateParams") View customView = LayoutInflater.from(context).inflate(R.layout.custom_snackbar, null);
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(backgroundColor);
        shape.setCornerRadius(60f);
        customView.setBackground(shape);

        TextView textView = customView.findViewById(R.id.custom_snackbar_text);
        TextView urlTextView = customView.findViewById(R.id.custom_snackbar_url);
        NestedScrollView scrollView = customView.findViewById(R.id.snackbar_scrollview);

        Snackbar snackbar = Snackbar.make(parentView, "", Snackbar.LENGTH_INDEFINITE);
        if (anchorView != null) snackbar.setAnchorView(anchorView);

        ViewGroup layout = (ViewGroup) snackbar.getView();
        layout.removeAllViews();
        layout.setPadding(0, 0, 0, 0);
        layout.setBackgroundColor(Color.TRANSPARENT);

        if (textView != null) {
            textView.setText(snackbarText);
            textView.setTextColor(contentColor.getDefaultColor());
            textView.setTextIsSelectable(true);
        }

        if (urlTextView != null) {
            if (link != null && !link.isEmpty()) {
                urlTextView.setVisibility(View.VISIBLE);
                urlTextView.setText(link);
                urlTextView.setTextColor(inversePrimaryColor);

                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) urlTextView.getLayoutParams();
                if (params != null) {
                    params.topMargin = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 16, context.getResources().getDisplayMetrics());
                    urlTextView.setLayoutParams(params);
                }

                if (!link.startsWith("data:") && !link.startsWith("blob:")) {
                    urlTextView.setClickable(true);
                    urlTextView.setFocusable(true);
                    context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, typedValue, true);
                    urlTextView.setBackgroundResource(typedValue.resourceId);

                    urlTextView.setOnClickListener(v -> {
                        BrowserController browserController = NinjaWebView.getBrowserController();
                        if (browserController != null) {
                            browserController.hideOverflow();
                            browserController.showOverflow(null, urlTextView, 1, title, link, null, null, 0);
                        }
                        snackbar.dismiss();
                    });
                }
            } else {
                urlTextView.setVisibility(View.GONE);
            }
        }

        if (scrollView != null && textView != null) {
            scrollView.post(() -> {
                int maxPx = (parentView.getHeight() * 2) / 3;
                if (scrollView.getHeight() > maxPx) {
                    scrollView.getLayoutParams().height = maxPx;
                    scrollView.requestLayout();
                }
            });
        }

        MaterialButton firstButton = customView.findViewById(R.id.custom_btn_one);
        if (firstButton != null && firstIconResId != 0) {
            firstButton.setIconResource(firstIconResId);
            firstButton.setIconTint(contentColor);
            if (firstActionListener != null) {
                firstButton.setOnClickListener(v -> { if (firstActionListener.getAsBoolean()) snackbar.dismiss(); });
            }
        }

        MaterialButton secondButton = customView.findViewById(R.id.custom_btn_two);
        if (secondButton != null && secondIconResId != 0) {
            secondButton.setIconResource(secondIconResId);
            secondButton.setIconTint(contentColor);
            if (secondActionListener != null) {
                secondButton.setOnClickListener(v -> { if (secondActionListener.getAsBoolean()) snackbar.dismiss(); });
            }
        }

        layout.addView(customView, 0);
        snackbar.show();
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

    public static void setupCardView(Activity activity, View rootLayout, String title, String url, String u, Dialog dialog, boolean show) {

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
            textGroup.setOnClickListener(v -> showCustomSnackbarWithTwoActions(
                    activity, rootLayout, null, title, "", url,
                    R.drawable.icon_share, () -> {
                        NinjaWebView.getBrowserController().shareLink(HelperUtils.domain(url), url);
                        return true;
                    },
                    R.drawable.icon_close, () -> true
            ));
        }

        if (buttonProfile != null && onlyURL != null) {
            NinjaWebView.getBrowserController().setProfileIcon(buttonProfile, onlyURL);
        }
        FaviconHelper.setFavicon(activity, rootLayout, onlyURL, R.id.icon_start, R.drawable.icon_image_broken);

        if (buttonProfile != null && url != null) {
            buttonProfile.setOnClickListener(v -> {
                if (show) {
                    NinjaWebView.getBrowserController().showDialogFastToggle(HelperUtils.domain(url), url, buttonProfile);
                } else {
                    NinjaToast.show(activity, "\uD83D\uDC31 It is how it is.");
                }
            });

            buttonProfile.setOnLongClickListener(v -> {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
                preferences.edit().putString("profile", "profileStandard").apply();
                NinjaWebView.getBrowserController().setProfileIcon(buttonProfile, url);
                NinjaWebView.getBrowserController().reloadWebview();
                if (!show) {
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
}
