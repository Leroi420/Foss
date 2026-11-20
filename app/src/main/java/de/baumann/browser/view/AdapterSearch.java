package de.baumann.browser.view;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;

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

public class AdapterSearch extends RecyclerView.Adapter<AdapterSearch.SearchViewHolder> implements Filterable {

    public interface OnSearchItemClickListener {
        void onItemClick(CompleteItem item, int position);
        void onItemLongClick(View anchorView, CompleteItem item, int position);
    }

    private final Context context;
    private final int layoutResId;
    private final List<CompleteItem> originalList = new ArrayList<>();
    private final List<CompleteItem> resultList = new ArrayList<>();
    private final CompleteFilter filter = new CompleteFilter();
    private final FaviconLoader faviconLoader;
    private final int cardBackgroundColor;
    private final OnSearchItemClickListener listener;
    private String currentSearchQuery = "";

    public AdapterSearch(Context context, int layoutResId, List<Record> recordList, OnSearchItemClickListener listener) {
        this.context = context;
        this.layoutResId = layoutResId;
        this.listener = listener;
        this.faviconLoader = new FaviconLoader(context);
        this.cardBackgroundColor = MaterialColors.getColor(
                context, com.google.android.material.R.attr.colorSurfaceContainerHighest, 0);

        if (recordList != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy.MM.dd", Locale.getDefault());
            HashSet<CompleteItem> uniqueItems = new HashSet<>();

            for (Record r : recordList) {
                if (!TextUtils.isEmpty(r.getTitle()) && !r.getTitle().trim().isEmpty()
                        && !TextUtils.isEmpty(r.getUrl()) && !r.getUrl().trim().isEmpty()) {
                    uniqueItems.add(new CompleteItem(r.getTitle(), r.getUrl(), r.getTime(), sdf));
                }
            }
            originalList.addAll(uniqueItems);
        }
    }

    @NonNull
    @Override
    public SearchViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(layoutResId, parent, false);
        return new SearchViewHolder(view, cardBackgroundColor);
    }

    @Override
    public void onBindViewHolder(@NonNull SearchViewHolder holder, int position) {
        CompleteItem item = resultList.get(position);
        holder.titleView.setText(item.title);
        holder.urlView.setText(item.hasTime() ? item.formattedTime + ": " + item.url : item.url);

        faviconLoader.load(item.url, holder.favicon);

        if (!currentSearchQuery.isEmpty()) {
            HelperUtils.setHighlightedText(context, holder.titleView, currentSearchQuery);
            HelperUtils.setHighlightedText(context, holder.urlView, currentSearchQuery);
        }

        holder.albumCardView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && listener != null) {
                listener.onItemClick(resultList.get(pos), pos);
            }
        });

        holder.albumCardView.setOnLongClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION && listener != null) {
                listener.onItemLongClick(holder.albumCardView, resultList.get(pos), pos);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return resultList.size();
    }

    @Override
    public Filter getFilter() {
        return filter;
    }

    public static class SearchViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView albumCardView;
        final ImageView favicon;
        final TextView titleView;
        final TextView urlView;

        SearchViewHolder(@NonNull View view, int cardBackgroundColor) {
            super(view);
            albumCardView = view.findViewById(R.id.item_CardViewItem);
            favicon = view.findViewById(R.id.icon_start);
            titleView = view.findViewById(R.id.titleView);
            urlView = view.findViewById(R.id.dateView);
            albumCardView.setCardBackgroundColor(cardBackgroundColor);
        }
    }

    private record SearchMatch(CompleteItem item, int index) {}

    private class CompleteFilter extends Filter {
        @Override
        protected FilterResults performFiltering(CharSequence prefix) {
            FilterResults results = new FilterResults();
            if (TextUtils.isEmpty(prefix)) {
                results.values = List.of();
                results.count = 0;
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

            matches.sort(Comparator.comparingInt(SearchMatch::index).reversed());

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
            resultList.clear();
            if (results != null && results.values instanceof List<?> list) {
                resultList.addAll((List<CompleteItem>) list);
            }
            notifyDataSetChanged();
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
    public void removeItemByUrl(String url) {
        if (TextUtils.isEmpty(url)) return;

        // 1. Alle Einträge mit dieser URL aus der Gesamtliste entfernen
        originalList.removeIf(item -> url.equals(item.getUrl()));

        // 2. Aus der angezeigten Liste entfernen und die Animation auslösen
        // (Rückwärts iterieren, damit sich Indizes beim Löschen nicht verschieben)
        for (int i = resultList.size() - 1; i >= 0; i--) {
            if (url.equals(resultList.get(i).getUrl())) {
                resultList.remove(i);
                notifyItemRemoved(i);
            }
        }
    }
}
