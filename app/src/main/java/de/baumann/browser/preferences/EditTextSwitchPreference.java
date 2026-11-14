package de.baumann.browser.preferences;

import de.baumann.browser.R;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.preference.EditTextPreference;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceViewHolder;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.color.MaterialColors;

public class EditTextSwitchPreference extends EditTextPreference {
    private String switchKey;
    private boolean defaultValue;
    private final boolean hasXmlIcon;

    private static final int[] FILTER_COLORS = {
            R.color.red, R.color.pink, R.color.purple, R.color.blue, R.color.teal,
            R.color.green, R.color.lime, R.color.yellow, R.color.orange, R.color.brown, R.color.grey
    };

    public EditTextSwitchPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setWidgetLayoutResource(R.layout.preference_checkbox_widget);
        hasXmlIcon = (getIcon() != null);

        if (attrs != null) {
            try (TypedArray a = context.getTheme().obtainStyledAttributes(attrs, R.styleable.EditTextSwitchPreference, 0, 0)) {
                switchKey = a.getString(R.styleable.EditTextSwitchPreference_editTextSwitchKey);
                defaultValue = a.getBoolean(R.styleable.EditTextSwitchPreference_editTextSwitchKeyDefaultValue, false);
            }
        }

        if (!hasXmlIcon) {
            boolean isFilter = isFilterPreference();
            if (isFilter) {
                setIcon(R.drawable.circle_filter);
            }
            setIconSpaceReserved(isFilter);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        Context ctx = getContext();

        setupCheckBox(holder, ctx);
        setupClickListeners(holder);
        setupIcon(holder, ctx);
    }

    private void setupCheckBox(PreferenceViewHolder holder, Context ctx) {
        MaterialCheckBox box = (MaterialCheckBox) holder.findViewById(R.id.custom_checkbox_widget);
        if (box == null || switchKey == null) return;

        SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(ctx);
        box.setOnCheckedChangeListener(null);
        box.setChecked(sp.getBoolean(switchKey, defaultValue));
        box.setFocusable(true);
        box.setClickable(true);
        box.setEnabled(true);
        box.setOnCheckedChangeListener((b, checked) -> sp.edit().putBoolean(switchKey, checked).apply());
    }

    private void setupClickListeners(PreferenceViewHolder holder) {
        View.OnClickListener openDialog = v -> super.onClick();
        View title = holder.findViewById(android.R.id.title);
        View summary = holder.findViewById(android.R.id.summary);

        if (title != null) title.setOnClickListener(openDialog);
        if (summary != null) summary.setOnClickListener(openDialog);

        holder.itemView.setOnClickListener(null);
        holder.itemView.setClickable(false);
    }

    private void setupIcon(PreferenceViewHolder holder, Context ctx) {
        ImageView iconView = (ImageView) holder.findViewById(android.R.id.icon);
        View iconFrame = holder.findViewById(android.R.id.icon_frame);
        if (iconView == null) return;

        if (hasXmlIcon) {
            int defaultTint = MaterialColors.getColor(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant, 0);
            ImageViewCompat.setImageTintList(iconView, defaultTint != 0 ? ColorStateList.valueOf(defaultTint) : null);
            setIconVisibility(iconView, iconFrame, true);
            return;
        }

        int filterColor = resolveFilterColor(ctx);
        if (filterColor != 0) {
            iconView.setImageResource(R.drawable.circle_filter);
            ImageViewCompat.setImageTintList(iconView, ColorStateList.valueOf(filterColor));
            setIconVisibility(iconView, iconFrame, true);
        } else {
            iconView.setImageDrawable(null);
            ImageViewCompat.setImageTintList(iconView, null);
            setIconVisibility(iconView, iconFrame, false);
        }
    }

    private void setIconVisibility(ImageView iconView, View iconFrame, boolean visible) {
        int visibility = visible ? View.VISIBLE : View.GONE;
        iconView.setVisibility(visibility);
        if (iconFrame != null) {
            iconFrame.setVisibility(visibility);
        }
    }

    private boolean isFilterPreference() {
        return switchKey != null && switchKey.startsWith("filter_");
    }

    private int resolveFilterColor(Context ctx) {
        if (!isFilterPreference()) return 0;

        try {
            int num = Integer.parseInt(switchKey.substring(7));
            if (num >= 1 && num <= 11) {
                return ContextCompat.getColor(ctx, FILTER_COLORS[num - 1]);
            } else if (num == 12) {
                return MaterialColors.getColor(ctx, com.google.android.material.R.attr.colorSecondaryContainer, 0);
            }
        } catch (NumberFormatException ignored) {
        }
        return 0;
    }

    @Override
    public void onClick() {
        // Blockiert den automatischen Zeilen-Klick von AndroidX
    }
}
