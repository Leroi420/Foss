package de.baumann.browser.fragment;

import static android.content.ContentValues.TAG;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;

import androidx.preference.EditTextPreference;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceManager;

import java.util.Objects;
import de.baumann.browser.R;
import de.baumann.browser.activity.*;
import de.baumann.browser.browser.AdBlock;
import de.baumann.browser.preferences.BasePreferenceFragment;

public class Fragment_settings extends BasePreferenceFragment implements SharedPreferences.OnSharedPreferenceChangeListener {

    private Preference sp_ad_block;
    private SharedPreferences sp;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.preference_setting, rootKey);
        Context context = requireContext();
        sp = PreferenceManager.getDefaultSharedPreferences(context);

        initSummary(getPreferenceScreen());

        // Initialisiert das Icon direkt beim Laden des Fragments
        updateStartTabIcon("start_tab", sp);
        sp_ad_block = findPreference("ab_hosts");
        if (sp_ad_block != null) sp_ad_block.setSummary(AdBlock.getHostsDate(context));

        setClick("settings_profile", Settings_Profile.class);
        setClick("settings_menu", Settings_Menu.class);
        setClick("settings_filter", Settings_Filter.class);
        setClick("settings_data", Settings_Backup.class);
        setClick("settings_gesture", Settings_Gesture.class);
        setClick("settings_clear", Settings_Clear.class);
        setClick("edit_standard", Settings_ProfileList.class);
    }

    private void setClick(String key, Class<?> cls) {
        Preference p = findPreference(key);
        if (p != null) p.setOnPreferenceClickListener(pref -> {
            startActivity(new Intent(getActivity(), cls));
            return false;
        });
    }

    private void initSummary(Preference p) {
        if (p instanceof PreferenceGroup pGrp) {
            for (int i = 0; i < pGrp.getPreferenceCount(); i++) {
                initSummary(pGrp.getPreference(i));
            }
        } else {
            try { updatePrefSummary(p); }
            catch (Exception e) { Log.i(TAG, "Settings:" + e); }
        }
    }

    private void updatePrefSummary(Preference p) {
        if (p == null) return;

        if (p instanceof EditTextPreference) {
            p.setSummaryProvider(pref -> {
                String text = ((EditTextPreference) pref).getText();
                if ("urlForPosting".equals(pref.getKey()) && (text == null || text.trim().isEmpty())) {
                    return getString(R.string.dialog_postOnWebsiteHint);
                }
                return (text == null || text.trim().isEmpty()) ? getString(R.string.toast_input_empty) : text;
            });
        }

        if (p instanceof ListPreference listPref) {
            if (p.getSummaryProvider() == null) p.setSummary(listPref.getEntry());
            if (sp_ad_block != null) sp_ad_block.setSummary(AdBlock.getHostsDate(requireContext()));
        }

        ListPreference theme = findPreference("sp_theme");
        if (theme != null) theme.setEnabled(sp.getBoolean("useDynamicColor", false));

        ListPreference sp_search_engine = findPreference("sp_search_engine");
        if (sp_search_engine != null) {
            sp_search_engine.setEnabled(!sp.getBoolean("searchEngineSwitch", false));
        }
    }

    // Neue, wiederverwendbare Hilfsmethode für das Icon-Update
    private void updateStartTabIcon(String key, SharedPreferences sharedPreferences) {
        if (!"start_tab".equals(key)) return;

        Preference myPref = findPreference(key);
        if (myPref != null) {
            String value = sharedPreferences.getString(key, "3");
            switch (value) {
                case "4" -> myPref.setIcon(R.drawable.icon_history);
                case "5" -> myPref.setIcon(R.drawable.icon_tab);
                default -> myPref.setIcon(R.drawable.icon_bookmark); // Deckt "3" und Fallbacks ab
            }
        }
    }

    @Override
    public void onSharedPreferenceChanged(final SharedPreferences sharedPreferences, String key) {
        if (key == null) return;

        updatePrefSummary(findPreference(key));
        updateStartTabIcon(key, sharedPreferences);

        // Schutz vor NullPointerExceptions durch Umdrehen der equals-Abfrage
        if ("sp_theme".equals(key) || "useDynamicColor".equals(key)) {
            sp.edit().putInt("restart_changed", 1).apply();
        }

        if ("searchEngineSwitch".equals(key)) {
            ListPreference searchPref = findPreference("sp_search_engine");
            if (searchPref != null) {
                searchPref.setEnabled(!sharedPreferences.getBoolean(key, false));
            }
        }
        // NEU: Wenn sich die AdBlock-Quelle ändert, laden wir die Liste sofort im Hintergrund neu
        if ("ab_hosts".equals(key)) {
            Context context = getActivity();
            if (context != null) {
                // Instanziiert die Klasse und erzwingt den Download von der neuen URL
                new AdBlock(context).triggerHostsDownload(context);
            }
        }
    }
    
    @Override
    public void onResume() {
        super.onResume();
        Objects.requireNonNull(getPreferenceScreen().getSharedPreferences()).registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onPause() {
        super.onPause();
        Objects.requireNonNull(getPreferenceScreen().getSharedPreferences()).unregisterOnSharedPreferenceChangeListener(this);
    }
}