package com.pennytrack.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.pennytrack.app.R;
import com.pennytrack.app.databinding.ItemBudgetBinding;
import com.pennytrack.app.model.Budget;
import com.pennytrack.app.util.Fmt;
import com.pennytrack.app.util.Icons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.VH> {
    public interface OnClick {
        void onClick(Budget b);
    }

    public static class BudgetRow {
        public Budget budget;
        public double spent;
    }

    private final List<BudgetRow> rows = new ArrayList<>();
    private Map<String, String> icons = new HashMap<>();
    private final OnClick listener;

    public BudgetAdapter(OnClick l) {
        listener = l;
    }

    public void submit(List<BudgetRow> list, Map<String, String> iconMap) {
        rows.clear();
        rows.addAll(list);
        icons = iconMap;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemBudgetBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final BudgetRow r = rows.get(position);
        Budget bd = r.budget;
        int pct = bd.amount > 0 ? (int) Math.round(r.spent / bd.amount * 100) : 0;
        boolean over = r.spent > bd.amount;
        int red = ContextCompat.getColor(h.b.getRoot().getContext(), R.color.red);
        int green = ContextCompat.getColor(h.b.getRoot().getContext(), R.color.green);

        h.b.tvName.setText(bd.category);
        h.b.ivIcon.setImageResource(Icons.res(icons.get("EXPENSE|" + bd.category)));
        h.b.tvSpent.setText("Spent: " + Fmt.money(r.spent) + " / " + Fmt.money(bd.amount));
        if (over) {
            h.b.tvRemaining.setText("+" + Fmt.money(r.spent - bd.amount));
            h.b.tvRemaining.setTextColor(red);
            h.b.tvRemainingLabel.setText("over limit");
            h.b.tvRemainingLabel.setTextColor(red);
        } else {
            h.b.tvRemaining.setText(Fmt.money(bd.amount - r.spent));
            h.b.tvRemaining.setTextColor(ContextCompat.getColor(h.b.getRoot().getContext(), R.color.text_primary));
            h.b.tvRemainingLabel.setText("remaining");
            h.b.tvRemainingLabel.setTextColor(green);
        }
        h.b.tvBadge.setVisibility(pct >= 80 && !over ? View.VISIBLE : View.GONE);
        Icons.progress(h.b.progress, pct, pct >= 80);
        h.b.tvPct.setText(pct + "%");
        h.b.getRoot().setOnClickListener(v -> listener.onClick(r.budget));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemBudgetBinding b;
        VH(ItemBudgetBinding b) { super(b.getRoot()); this.b = b; }
    }
}
