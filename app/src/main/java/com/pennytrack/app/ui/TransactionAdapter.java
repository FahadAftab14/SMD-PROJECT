package com.pennytrack.app.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.pennytrack.app.R;
import com.pennytrack.app.databinding.ItemDateHeaderBinding;
import com.pennytrack.app.databinding.ItemTransactionBinding;
import com.pennytrack.app.model.Transaction;
import com.pennytrack.app.util.Fmt;
import com.pennytrack.app.util.Icons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public interface OnClick {
        void onClick(Transaction t);
    }

    private static final int HEADER = 0, ITEM = 1;

    private static class Row {
        boolean header;
        String label;
        String total;
        Transaction tx;
    }

    private final List<Row> rows = new ArrayList<>();
    private Map<String, String> icons = new HashMap<>();
    private final OnClick listener;

    public TransactionAdapter(OnClick listener) {
        this.listener = listener;
    }

    /** grouped = insert a header (with day total) before each new day. */
    public void submit(List<Transaction> list, boolean grouped, Map<String, String> iconMap) {
        icons = iconMap;
        rows.clear();
        long cur = -1;
        Row header = null;
        double sum = 0;
        for (Transaction t : list) {
            if (grouped) {
                long d = Fmt.startOfDay(t.date);
                if (d != cur) {
                    cur = d;
                    sum = 0;
                    header = new Row();
                    header.header = true;
                    header.label = Fmt.headerLabel(t.date);
                    rows.add(header);
                }
                sum += t.amount;
                header.total = Fmt.signed(t.isDebit(), sum);
            }
            Row r = new Row();
            r.tx = t;
            rows.add(r);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).header ? HEADER : ITEM;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == HEADER) {
            return new HeaderVH(ItemDateHeaderBinding.inflate(inf, parent, false));
        }
        return new ItemVH(ItemTransactionBinding.inflate(inf, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row r = rows.get(position);
        if (holder instanceof HeaderVH) {
            HeaderVH h = (HeaderVH) holder;
            h.b.tvHeader.setText(r.label);
            h.b.tvHeaderTotal.setText(r.total);
            return;
        }
        final Transaction t = r.tx;
        ItemVH h = (ItemVH) holder;
        String title = t.description != null && !t.description.trim().isEmpty() ? t.description : t.category;
        h.b.tvTitle.setText(title);
        h.b.tvSubtitle.setText(t.category + " \u2022 " + Fmt.dayLabel(t.date));
        String key = icons.get((t.isDebit() ? "EXPENSE" : "INCOME") + "|" + t.category);
        h.b.ivIcon.setImageResource(Icons.res(key));
        h.b.tvAmount.setText(Fmt.signed(t.isDebit(), t.amount));
        h.b.tvAmount.setTextColor(ContextCompat.getColor(h.b.getRoot().getContext(),
                t.isDebit() ? R.color.red : R.color.green));
        h.b.getRoot().setOnClickListener(v -> listener.onClick(t));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class HeaderVH extends RecyclerView.ViewHolder {
        final ItemDateHeaderBinding b;
        HeaderVH(ItemDateHeaderBinding b) { super(b.getRoot()); this.b = b; }
    }

    static class ItemVH extends RecyclerView.ViewHolder {
        final ItemTransactionBinding b;
        ItemVH(ItemTransactionBinding b) { super(b.getRoot()); this.b = b; }
    }
}
