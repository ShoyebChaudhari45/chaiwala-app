package com.example.chaiwalaapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.models.Entry;
import com.example.chaiwalaapp.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EntryAdapter extends RecyclerView.Adapter<EntryAdapter.EntryViewHolder> {

    private List<Entry> entries = new ArrayList<>();
    private OnEntryClickListener listener;

    public interface OnEntryClickListener {
        void onEntryClick(Entry entry);
    }

    public EntryAdapter() {}

    public EntryAdapter(OnEntryClickListener listener) {
        this.listener = listener;
    }

    public void setEntries(List<Entry> entries) {
        this.entries = entries != null ? entries : new ArrayList<>();
        notifyDataSetChanged();
    }

    public List<Entry> getEntries() {
        return entries;
    }

    @NonNull
    @Override
    public EntryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_entry, parent, false);
        return new EntryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EntryViewHolder holder, int position) {
        Entry entry = entries.get(position);
        holder.bind(entry);
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    class EntryViewHolder extends RecyclerView.ViewHolder {
        TextView tvDay, tvMonth, tvChai, tvCoffee, tvTotal, tvNotes, tvBy;

        EntryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tvEntryDay);
            tvMonth = itemView.findViewById(R.id.tvEntryMonth);
            tvChai = itemView.findViewById(R.id.tvEntryChai);
            tvCoffee = itemView.findViewById(R.id.tvEntryCoffee);
            tvTotal = itemView.findViewById(R.id.tvEntryTotal);
            tvNotes = itemView.findViewById(R.id.tvEntryNotes);
            tvBy = itemView.findViewById(R.id.tvEntryBy);

            itemView.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (listener != null && pos != RecyclerView.NO_POSITION) {
                    listener.onEntryClick(entries.get(pos));
                }
            });
        }

        void bind(Entry entry) {
            tvDay.setText(DateUtils.getDayOfDate(entry.getDate()));
            tvMonth.setText(DateUtils.getMonthShortOfDate(entry.getDate()));
            tvChai.setText("🍵 " + entry.getChaiCount());
            tvCoffee.setText("☕ " + entry.getCoffeeCount());
            tvTotal.setText(String.format(Locale.getDefault(), "₹%.0f", entry.getTotalAmount()));

            if (entry.getNotes() != null && !entry.getNotes().isEmpty()) {
                tvNotes.setText(entry.getNotes());
                tvNotes.setVisibility(View.VISIBLE);
            } else {
                tvNotes.setVisibility(View.GONE);
            }

            if (entry.getCreatedByName() != null && !entry.getCreatedByName().isEmpty()) {
                tvBy.setText("by " + entry.getCreatedByName());
                tvBy.setVisibility(View.VISIBLE);
            } else {
                tvBy.setVisibility(View.GONE);
            }
        }
    }
}
