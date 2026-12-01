package com.pennytrack.app.ui;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.FragmentTransactionsBinding;
import com.pennytrack.app.model.Category;
import com.pennytrack.app.model.Transaction;
import com.pennytrack.app.util.Fmt;
import com.pennytrack.app.util.Icons;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** Shared screen for Debit (Expenses) and Credit (Income). */
public class TransactionsFragment extends Fragment {
    private static final String ARG_TYPE = "type";

    public static TransactionsFragment newInstance(String type) {
        Bundle a = new Bundle();
        a.putString(ARG_TYPE, type);
        TransactionsFragment f = new TransactionsFragment();
        f.setArguments(a);
        return f;
    }

    private FragmentTransactionsBinding b;
    private Repo repo;
    private String type;
    private boolean debit;
    private TransactionAdapter adapter;

    // filter / sort state
    private String query = "";
    private String filterCategory = null;
    private int filterYear = 0, filterMonth = 0;
    private long filterDate = -1;
    private int sortMode = 0; // 0 newest, 1 high->low, 2 low->high

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        b = FragmentTransactionsBinding.inflate(inflater, container, false);
        repo = Repo.get(requireContext());
        type = requireArguments().getString(ARG_TYPE);
        debit = Transaction.DEBIT.equals(type);

        b.tvTitle.setText(debit ? "Expenses" : "Income");
        b.tvSubtitle.setText(debit ? "Know where your money goes." : "Track money coming in.");
        b.tvSummaryLabel.setText(debit ? "TOTAL SPENT THIS MONTH" : "TOTAL INCOME THIS MONTH");
        b.tvSummaryAmount.setTextColor(requireContext().getColor(debit ? R.color.red : R.color.green));
        b.btnAdd.setText(debit ? "Add expense" : "Add income");
        b.etSearch.setHint(debit ? "Search description or category" : "Search description or category");
        b.layoutProgress.setVisibility(debit ? View.VISIBLE : View.GONE);

        adapter = new TransactionAdapter(t -> TransactionActions.show(requireActivity(), t, false));
        b.rvTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvTransactions.setAdapter(adapter);

        b.btnAdd.setOnClickListener(v -> TransactionDialog.show(requireActivity(), type, null));
        b.etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void afterTextChanged(Editable e) {
                query = e.toString();
                refresh();
            }
        });
        b.btnFilter.setOnClickListener(v -> showFilterMenu());
        b.chipAll.setOnClickListener(v -> clearAll());
        b.chipSort.setOnClickListener(v -> cycleSort());
        b.chipCategory.setOnClickListener(v -> pickCategory());
        b.chipMonth.setOnClickListener(v -> pickMonth());
        b.chipDate.setOnClickListener(v -> pickDate());

        repo.changes.observe(getViewLifecycleOwner(), v -> refresh());
        return b.getRoot();
    }

    // ------------------------------------------------------------ filter actions
    private void showFilterMenu() {
        String[] items = {"Filter by category", "Filter by month", "Filter by date", "Change sort order",
                "Clear all filters"};
        new MaterialAlertDialogBuilder(requireContext()).setTitle("Filter & sort").setItems(items, (d, i) -> {
            switch (i) {
                case 0: pickCategory(); break;
                case 1: pickMonth(); break;
                case 2: pickDate(); break;
                case 3: cycleSort(); break;
                default: clearAll();
            }
        }).show();
    }

    private void clearAll() {
        filterCategory = null;
        filterYear = 0;
        filterMonth = 0;
        filterDate = -1;
        sortMode = 0;
        if (b.etSearch.getText().length() > 0) b.etSearch.setText("");
        refresh();
    }

    private void cycleSort() {
        sortMode = (sortMode + 1) % 3;
        refresh();
    }

    private void pickCategory() {
        List<Category> cats = repo.getCategories(debit ? "EXPENSE" : "INCOME");
        final String[] items = new String[cats.size() + 1];
        items[0] = "All categories";
        for (int i = 0; i < cats.size(); i++) items[i + 1] = cats.get(i).name;
        new MaterialAlertDialogBuilder(requireContext()).setTitle("Filter by category")
                .setItems(items, (d, i) -> {
                    filterCategory = i == 0 ? null : items[i];
                    refresh();
                }).show();
    }

    private void pickMonth() {
        Calendar c = Calendar.getInstance();
        int y = filterYear != 0 ? filterYear : c.get(Calendar.YEAR);
        int m = filterMonth != 0 ? filterMonth : c.get(Calendar.MONTH) + 1;
        MonthYearPicker.show(requireContext(), y, m, true, (yy, mm) -> {
            filterYear = yy;
            filterMonth = mm;
            refresh();
        });
    }

    private void pickDate() {
        Calendar c = Calendar.getInstance();
        if (filterDate >= 0) c.setTimeInMillis(filterDate);
        DatePickerDialog dp = new DatePickerDialog(requireContext(), (view, y, m, d) -> {
            Calendar n = Calendar.getInstance();
            n.clear();
            n.set(y, m, d);
            filterDate = n.getTimeInMillis();
            refresh();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dp.setButton(DialogInterface.BUTTON_NEUTRAL, "Clear", (d, w) -> {
            filterDate = -1;
            refresh();
        });
        dp.show();
    }

    // ------------------------------------------------------------ rendering
    private void refresh() {
        if (b == null) return;
        Calendar now = Calendar.getInstance();
        int y = now.get(Calendar.YEAR), m = now.get(Calendar.MONTH) + 1;
        long from = Fmt.monthStart(y, m), to = Fmt.monthEnd(y, m);

        List<Transaction> all = repo.getTransactions(type);
        double monthTotal = repo.sum(type, from, to);
        b.tvSummaryAmount.setText(Fmt.money(monthTotal));

        if (debit) {
            double budget = repo.totalBudget(y, m);
            double remaining = budget - monthTotal;
            b.tvStatLeftLabel.setText("Monthly Budget");
            b.tvStatLeft.setText(budget > 0 ? Fmt.money(budget) : "Not set");
            int leftPct = budget > 0 ? (int) Math.round(Math.max(0, remaining) / budget * 100) : 0;
            b.tvStatRightLabel.setText(budget > 0 ? "Remaining (" + leftPct + "% left)" : "Remaining");
            b.tvStatRight.setText(budget > 0 ? Fmt.money(remaining) : "-");
            b.tvStatRight.setTextColor(requireContext().getColor(remaining < 0 ? R.color.red : R.color.green));
            int util = budget > 0 ? (int) Math.round(monthTotal / budget * 100) : 0;
            Icons.progress(b.progressBudget, util, util >= 85);
            b.tvUtilized.setText(util + "% utilized");
            b.tvTarget.setText("Target: < 85%");
        } else {
            int count = 0;
            for (Transaction t : all) if (t.date >= from && t.date < to) count++;
            b.tvStatLeftLabel.setText("Entries this month");
            b.tvStatLeft.setText(String.valueOf(count));
            b.tvStatRightLabel.setText("Average entry");
            b.tvStatRight.setText(Fmt.money(count > 0 ? monthTotal / count : 0));
            b.tvStatRight.setTextColor(requireContext().getColor(R.color.green));
        }

        // search + filters
        String q = query.trim().toLowerCase();
        List<Transaction> out = new ArrayList<>();
        double filteredTotal = 0;
        for (Transaction t : all) {
            if (!q.isEmpty()) {
                String desc = t.description == null ? "" : t.description.toLowerCase();
                if (!desc.contains(q) && !t.category.toLowerCase().contains(q)) continue;
            }
            if (filterCategory != null && !filterCategory.equals(t.category)) continue;
            if (filterYear != 0 && (Fmt.yearOf(t.date) != filterYear || Fmt.monthOf(t.date) != filterMonth)) continue;
            if (filterDate >= 0 && Fmt.startOfDay(t.date) != Fmt.startOfDay(filterDate)) continue;
            out.add(t);
            filteredTotal += t.amount;
        }
        if (sortMode == 1) Collections.sort(out, (a, c) -> Double.compare(c.amount, a.amount));
        else if (sortMode == 2) Collections.sort(out, (a, c) -> Double.compare(a.amount, c.amount));

        adapter.submit(out, sortMode == 0, repo.iconMap());
        b.tvEmpty.setVisibility(out.isEmpty() ? View.VISIBLE : View.GONE);
        b.tvFilteredLabel.setText("Filtered total (" + out.size() + (out.size() == 1 ? " transaction)" : " transactions)"));
        b.tvFilteredTotal.setText(Fmt.money(filteredTotal));
        b.tvFilteredTotal.setTextColor(requireContext().getColor(debit ? R.color.red : R.color.green));
        updateChips();
    }

    private void chip(TextView v, String text, boolean active) {
        v.setText(text);
        v.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip);
    }

    private void updateChips() {
        boolean noFilter = filterCategory == null && filterYear == 0 && filterDate < 0 && sortMode == 0
                && query.trim().isEmpty();
        chip(b.chipAll, "All", noFilter);
        String sort = sortMode == 0 ? "Newest first" : sortMode == 1 ? "High to Low \u2193" : "Low to High \u2191";
        chip(b.chipSort, sort, sortMode != 0);
        chip(b.chipCategory, filterCategory == null ? "Categories \u25BE" : filterCategory, filterCategory != null);
        chip(b.chipMonth, filterYear == 0 ? "Month \u25BE" : Fmt.monthShort(filterMonth) + " " + filterYear, filterYear != 0);
        chip(b.chipDate, filterDate < 0 ? "Date \u25BE" : Fmt.shortDate(filterDate), filterDate >= 0);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
