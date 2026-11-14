package de.baumann.browser.view;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.preference.PreferenceManager;

import com.google.android.material.color.MaterialColors;

import java.util.List;
import de.baumann.browser.R;

public class AdapterGrid extends BaseAdapter {
    private final List<GridItem> list;
    private final Context context;
    private final SharedPreferences sp; // OPTIMIERUNG: Nur einmal instanziieren

    public AdapterGrid(Context context, List<GridItem> list) {
        this.context = context;
        this.list = list;
        this.sp = PreferenceManager.getDefaultSharedPreferences(context);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Holder holder;
        View view = convertView;

        // 1. RECYCLING: View & Holder nur erstellen, wenn nötig
        if (view == null) {
            view = LayoutInflater.from(context).inflate(R.layout.item_overflow, parent, false);
            holder = new Holder();
            holder.title = view.findViewById(R.id.gridTitle);
            holder.iconMenu = view.findViewById(R.id.gridIcon);
            view.setTag(holder);
        } else {
            holder = (Holder) view.getTag();
        }

        // 2. DATEN-BINDUNG: Muss AUSSERHALB des if-Blocks stehen, damit Scrollen funktioniert!
        GridItem item = list.get(position);
        String text = item.title();
        holder.title.setText(text);

        try {
            holder.iconMenu.setImageResource(item.data());
        } catch (Exception e) {
            Log.e("FOSS Browser", "Icon-Error: " + e);
        }

        // 3. FARB-LOGIK (Gekürzt & Performant)
        if ("true".equals(sp.getString("showFilterDialogX", "false"))) {

            // In deinem Konstruktor hinzufügen:
            for (int i = 1; i < FILTER_COLOR_RES_IDS.length; i++) {
                int rawColor = ResourcesCompat.getColor(context.getResources(), FILTER_COLOR_RES_IDS[i], context.getTheme());
                resolvedFilterColors[i] = MaterialColors.harmonizeWithPrimary(context, rawColor);
            }


            // CardView behält immer die Standard-Hintergrundfarbe aus dem Theme
            TypedValue cardBgColor = new TypedValue();
            context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorSurfaceContainerHigh, cardBgColor, true);
            holder.iconMenu.setVisibility(View.GONE);
            // Index für icon_01 bis icon_11 ermitteln
            int filterIndex = 0;
            if (text.equals(sp.getString("icon_01", context.getString(R.string.color_red)))) filterIndex = 1;
            else if (text.equals(sp.getString("icon_02", context.getString(R.string.color_pink)))) filterIndex = 2;
            else if (text.equals(sp.getString("icon_03", context.getString(R.string.color_purple)))) filterIndex = 3;
            else if (text.equals(sp.getString("icon_04", context.getString(R.string.color_blue)))) filterIndex = 4;
            else if (text.equals(sp.getString("icon_05", context.getString(R.string.color_teal)))) filterIndex = 5;
            else if (text.equals(sp.getString("icon_06", context.getString(R.string.color_green)))) filterIndex = 6;
            else if (text.equals(sp.getString("icon_07", context.getString(R.string.color_lime)))) filterIndex = 7;
            else if (text.equals(sp.getString("icon_08", context.getString(R.string.color_yellow)))) filterIndex = 8;
            else if (text.equals(sp.getString("icon_09", context.getString(R.string.color_orange)))) filterIndex = 9;
            else if (text.equals(sp.getString("icon_10", context.getString(R.string.color_brown)))) filterIndex = 10;
            else if (text.equals(sp.getString("icon_11", context.getString(R.string.color_grey)))) filterIndex = 11;
            // Harmonisiertes Icon einfärben oder ausblenden
            if (filterIndex != 0) {
                holder.iconMenu.clearColorFilter();
                Drawable drawable = ContextCompat.getDrawable(context, R.drawable.circle_filter);
                if (drawable != null) {
                    drawable = drawable.mutate();
                    if (drawable instanceof LayerDrawable) {
                        Drawable fillLayer = ((LayerDrawable) drawable).findDrawableByLayerId(R.id.filter_fill);
                        if (fillLayer != null) {
                            DrawableCompat.setTint(fillLayer, resolvedFilterColors[filterIndex]);
                        }
                    }
                    holder.iconMenu.setImageDrawable(drawable);
                }
                holder.iconMenu.setVisibility(View.VISIBLE);
            } else {
                holder.iconMenu.setVisibility(View.GONE);
            }
        } else {
            holder.iconMenu.setVisibility(View.VISIBLE);
        }
        return view;
    }

    private static final int[] FILTER_COLOR_RES_IDS = {
            0, // Index 0 ungenutzt
            R.color.red, R.color.pink, R.color.purple, R.color.blue,
            R.color.teal, R.color.green, R.color.lime, R.color.yellow,
            R.color.orange, R.color.brown, R.color.grey
    };
    private final int[] resolvedFilterColors = new int[FILTER_COLOR_RES_IDS.length];


    @Override
    public int getCount() { return list.size(); }
    @Override
    public Object getItem(int pos) { return list.get(pos); }
    @Override
    public long getItemId(int pos) { return pos; }

    private static class Holder {
        TextView title;
        ImageView iconMenu;
    }
}
