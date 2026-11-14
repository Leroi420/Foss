package de.baumann.browser.view;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

import de.baumann.browser.R;
import de.baumann.browser.database.Record;
import de.baumann.browser.unit.FaviconLoader;
import de.baumann.browser.unit.HelperUtils;

public class AdapterRecord extends ArrayAdapter<Record> {
    private final Context context;
    private final List<Record> list;
    private final SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd", Locale.getDefault());
    private final FaviconLoader faviconLoader;
    private static final int[] COLOR_RES_IDS = {
            0, R.color.grey, R.color.brown, R.color.orange, R.color.yellow,
            R.color.lime, R.color.green, R.color.teal, R.color.blue,
            R.color.purple, R.color.pink, R.color.red
    };
    private final int[] resolvedColors = new int[COLOR_RES_IDS.length];

    public AdapterRecord(Context context, List<Record> list) {
        super(context, R.layout.item_list, list);
        this.context = context;
        this.list = list;
        this.faviconLoader = new FaviconLoader(context);

        TypedValue tv = new TypedValue();
        context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorSurfaceContainerHighest, tv, true);

        for (int i = 1; i < COLOR_RES_IDS.length; i++) {
            int rawColor = ResourcesCompat.getColor(context.getResources(), COLOR_RES_IDS[i], null);
            resolvedColors[i] = MaterialColors.harmonizeWithPrimary(context, rawColor);
        }
    }

    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        Holder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_list, parent, false);
            holder = new Holder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (Holder) convertView.getTag();
        }

        Record record = list.get(position);
        String url = record.getUrl();
        long time = record.getTime();

        holder.title.setText(record.getTitle());

        if (time > 1) {
            String timeString = sdf.format(time);
            String m = timeString + ": " + url;
            holder.time.setText(m);
            HelperUtils.setHighlightedText(context, holder.time, timeString, timeString);
        } else {
            holder.time.setText(url);
            HelperUtils.setHighlightedText(context, holder.time, HelperUtils.domain(url), url);
        }

        // Einheitlicher Karten-Hintergrund
        //holder.cardView.setCardBackgroundColor(defaultSurfaceColor);

        // Farbiger Kreis mit Outlined-Rahmen rechts (icon_end)
        int filter = (int) record.getIconColor();
        if (filter >= 1 && filter < resolvedColors.length) {
            holder.iconEnd.clearColorFilter();
            android.graphics.drawable.Drawable drawable =
                    androidx.core.content.ContextCompat.getDrawable(context, R.drawable.circle_filter);

            if (drawable != null) {
                drawable = drawable.mutate();
                if (drawable instanceof android.graphics.drawable.LayerDrawable) {
                    android.graphics.drawable.Drawable fillLayer =
                            ((android.graphics.drawable.LayerDrawable) drawable).findDrawableByLayerId(R.id.filter_fill);
                    if (fillLayer != null) {
                        androidx.core.graphics.drawable.DrawableCompat.setTint(fillLayer, resolvedColors[filter]);
                    }
                }
                holder.iconEnd.setImageDrawable(drawable);
            }
            holder.iconEnd.setVisibility(View.VISIBLE);
        } else {
            holder.iconEnd.clearColorFilter();
            holder.iconEnd.setVisibility(View.GONE);
        }


        faviconLoader.load(url, holder.favicon);
        return convertView;
    }

    private static class Holder {
        final TextView title, time;
        final ImageView favicon;
        final ImageView iconEnd;
        final MaterialCardView cardView;

        Holder(View view) {
            title = view.findViewById(R.id.titleView);
            time = view.findViewById(R.id.dateView);
            favicon = view.findViewById(R.id.icon_start);
            iconEnd = view.findViewById(R.id.icon_end);
            cardView = view.findViewById(R.id.item_CardViewItem);
        }
    }
}
