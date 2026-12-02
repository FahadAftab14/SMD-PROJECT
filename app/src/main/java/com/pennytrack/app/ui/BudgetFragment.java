package com.pennytrack.app.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.FragmentBudgetBinding;
import com.pennytrack.app.model.Budget;
import com.pennytrack.app.model.Transaction;
import com.pennytrack.app.util.Fmt;
import com.pennytrack.app.util.Icons;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class BudgetFragment extends Fragment {
    private FragmentBudgetBinding b;
    private Repo repo;
    private BudgetAdapter adapter;
    private int year, month;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        b = FragmentBudgetBinding.inflate(inflater, container, false);
        repo = Repo.get(requireContext());
        Calendar c = Calendar.getInstance();
        year = c.get(Calendar.YEAR);
        month = c.get(Calendar.MONTH) + 1;

        adapter = new BudgetAdapter(this::showOptions);
        b.rvBudgets.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvBudgets.setAdapter(adapter);

        b.btnPrev.setOnClickListener(v -> shift(-1));
        b.btnNext.setOnClickListener(v -> shift(1));
        b.monthSelector.setOnClickListener(v ->
                MonthYearPicker.show(requireContext(), year, month, false, (y, m) -> {
                    year = y;
                    month = m;
                    refresh();
                }));
        b.btnAddBudget.setOnClickListener(v -> BudgetDialog.show(requireActivity(), null, year, month));

        repo.changes.observe(getViewLifecycleOwner(), v -> refresh());
        return b.getRoot();
    }

    private void shift(int delta) {
        month += delta;
        if (month == 0) { month = 12; year--; }
        if (month == 13) { month = 1; year++; }
        refresh();
    }

    private void showOptions(final Budget bd) {
        final String[] opts = {"Edit", "Delete"};
        new MaterialAlertDialogBuilder(requireContext()).setTitle(bd.category + " budget")
                .setItems(opts, (d, i) -> {
                    if (i == 0) {
                        BudgetDialog.show(requireActivity(), bd, year, month);
                    } else {
                        new MaterialAlertDialogBuilder(requireContext()).setTitle("Delete budget?")
                                .setMessage("Remove the " + bd.category + " budget for " + Fmt.monthYear(bd.year, bd.month)
                                        + "? Your transactions are not affected.")
                                .setPositiveButton("Delete", (dd, w) -> repo.deleteBudget(bd.id))
                                .setNegativeButton("Cancel", null).show();
                    }
                }).show();
    }

    private void refresh() {
        if (b == null) return;
        b.tvMonth.setText(Fmt.monthYear(year, month));
        List<Budget> budgets = repo.getBudgets(year, month);
        double total = repo.totalBudget(year, month);
        double spent = repo.sum(Transaction.DEBIT, Fmt.monthStart(year, month), Fmt.monthEnd(year, month));
        double remaining = total - spent;

        b.tvAllocated.setText(Fmt.money(total));
        b.tvTotalSpent.setText(Fmt.money(spent));
        b.tvTotalRemaining.setText(Fmt.money(remaining));
        b.tvTotalRemaining.setTextColor(requireContext().getColor(remaining < 0 ? R.color.red : R.color.green));
        int pct = total > 0 ? (int) Math.round(spent / total * 100) : 0;
        b.tvOverallPct.setText(total > 0 ? pct + "%" : "No budget");
        b.tvOverallPct.setTextColor(requireContext().getColor(pct >= 80 ? R.color.red : R.color.green));
        Icons.progress(b.progressOverall, pct, pct >= 80);

        List<BudgetAdapter.BudgetRow> rows = new ArrayList<>();
        for (Budget bd : budgets) {
            BudgetAdapter.BudgetRow r = new BudgetAdapter.BudgetRow();
            r.budget = bd;
            r.spent = repo.spentInCategory(bd.category, year, month, null);
            rows.add(r);
        }
        adapter.submit(rows, repo.iconMap());
        b.tvCount.setText(budgets.size() + (budgets.size() == 1 ? " Category" : " Categories"));
        b.tvEmpty.setVisibility(budgets.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
