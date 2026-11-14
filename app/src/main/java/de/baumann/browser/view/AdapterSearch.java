package de.baumann.browser.view;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

import de.baumann.browser.R;
import de.baumann.browser.database.Record;
import de.baumann.browser.unit.FaviconLoader;
import de.baumann.browser.unit.HelperUtils;

public class AdapterSearch extends BaseAdapter implements Filterable {
    private final Context context;
    private final int layoutResId;
    private final List<CompleteItem> originalList = new ArrayList<>();
    private final CompleteFilter filter = new CompleteFilter();
    private final FaviconLoader faviconLoader;
    private final int cardBackgroundColor;
    private List<CompleteItem> resultList = new ArrayList<>();
    private String currentSearchQuery = "";

    public AdapterSearch(Context context, int layoutResId, List<Record> recordList) {
        this.context = context;
        this.layoutResId = layoutResId;
        this.faviconLoader = new FaviconLoader(context);

        TypedValue tv = new TypedValue();
        context.getTheme().resolveAttribute(com.google.android.material.R.attr.colorSurfaceContainerHighest, tv, true);
        this.cardBackgroundColor = tv.data;

        if (recordList != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd", Locale.getDefault());
            HashSet<CompleteItem> uniqueItems = new HashSet<>();

            for (Record r : recordList) {
                if (r.getTitle() != null && !r.getTitle().trim().isEmpty()
                        && r.getUrl() != null && !r.getUrl().trim().isEmpty()) {
                    uniqueItems.add(new CompleteItem(r.getTitle(), r.getUrl(), r.getTime(), sdf));
                }
            }
            originalList.addAll(uniqueItems);
        }
    }

    @Override public int getCount() { return resultList.size(); }
    @Override public Object getItem(int position) { return resultList.get(position); }
    @Override public long getItemId(int position) { return position; }
    @Override public Filter getFilter() { return filter; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Holder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(layoutResId, parent, false);
            holder = new Holder(convertView, cardBackgroundColor);
            convertView.setTag(holder);
        } else {
            holder = (Holder) convertView.getTag();
        }

        CompleteItem item = resultList.get(position);
        holder.titleView.setText(item.title);
        holder.urlView.setText(item.hasTime() ? item.formattedTime + ": " + item.url : item.url);

        faviconLoader.load(item.url, holder.favicon);

        if (!currentSearchQuery.isEmpty()) {
            HelperUtils.setHighlightedText(context, holder.titleView, currentSearchQuery);
            HelperUtils.setHighlightedText(context, holder.urlView, currentSearchQuery);
        }

        return convertView;
    }

    private static class Holder {
        final ImageView favicon;
        final TextView titleView, urlView;

        Holder(View view, int cardBackgroundColor) {
            favicon = view.findViewById(R.id.icon_start);
            titleView = view.findViewById(R.id.titleView);
            urlView = view.findViewById(R.id.dateView);
            MaterialCardView albumCardView = view.findViewById(R.id.item_CardViewItem);
            albumCardView.setCardBackgroundColor(cardBackgroundColor);
        }
    }

    private record SearchMatch(CompleteItem item, int index) { }

    private class CompleteFilter extends Filter {
        @Override
        protected FilterResults performFiltering(CharSequence prefix) {
            FilterResults results = new FilterResults();
            if (TextUtils.isEmpty(prefix)) {
                results.values = new ArrayList<CompleteItem>();
                return results;
            }

            String query = prefix.toString().toLowerCase(Locale.ROOT);
            List<SearchMatch> matches = new ArrayList<>();

            for (CompleteItem item : originalList) {
                int bestIndex = Integer.MAX_VALUE;
                int tIdx = item.lowerTitle.indexOf(query);
                int uIdx = item.lowerUrl.indexOf(query);
                int dIdx = item.formattedTime.indexOf(query);

                if (tIdx != -1) bestIndex = tIdx;
                if (uIdx != -1) bestIndex = Math.min(bestIndex, uIdx);
                if (dIdx != -1) bestIndex = Math.min(bestIndex, dIdx);

                if (bestIndex != Integer.MAX_VALUE) {
                    matches.add(new SearchMatch(item, bestIndex));
                }
            }

            matches.sort(Comparator.comparingInt((SearchMatch m) -> m.index).reversed());

            List<CompleteItem> workList = new ArrayList<>(matches.size());
            for (SearchMatch match : matches) {
                workList.add(match.item);
            }

            results.values = workList;
            results.count = workList.size();
            return results;
        }

        @SuppressWarnings("unchecked")
        @Override
        protected void publishResults(CharSequence constraint, FilterResults results) {
            currentSearchQuery = (constraint != null) ? constraint.toString() : "";
            resultList = (results != null && results.count > 0) ? (List<CompleteItem>) results.values : new ArrayList<>();
            if (resultList.isEmpty()) notifyDataSetInvalidated();
            else notifyDataSetChanged();
        }
    }

    public static class CompleteItem {
        private final String title, url, formattedTime, lowerTitle, lowerUrl;

        public String getTitle() { return title; }
        public String getUrl() { return url; }
        public boolean hasTime() { return !formattedTime.isEmpty(); }

        private CompleteItem(String title, String url, long time, SimpleDateFormat sdf) {
            this.title = title;
            this.url = url;
            this.lowerTitle = title.toLowerCase(Locale.ROOT);
            this.lowerUrl = url.toLowerCase(Locale.ROOT);
            this.formattedTime = (time > 1) ? sdf.format(time) : "";
        }

        @Override
        public boolean equals(Object o) {
            return (o instanceof CompleteItem item) && item.title.equals(title) && item.url.equals(url);
        }

        @Override
        public int hashCode() {
            return title.hashCode() ^ url.hashCode();
        }
    }
}
