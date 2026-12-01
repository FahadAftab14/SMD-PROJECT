package com.pennytrack.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.pennytrack.app.R;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.FragmentHomeBinding;
import com.pennytrack.app.model.Transaction;
import com.pennytrack.app.util.Fmt;
import com.pennytrack.app.util.Icons;
import com.pennytrack.app.util.Prefs;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding b;
    private Repo repo;
    private TransactionAdapter adapter;
    private boolean showAll = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        b = FragmentHomeBinding.inflate(inflater, container, false);
        repo = Repo.get(requireContext());

        adapter = new TransactionAdapter(t -> TransactionActions.show(requireActivity(), t, true));
        b.rvRecent.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvRecent.setAdapter(adapter);

        // quick actions: tap the cards to jump to the Income / Expenses screens
        b.cardIncome.setOnClickListener(v -> ((MainActivity) requireActivity()).goTo(1));
        b.cardExpense.setOnClickListener(v -> ((MainActivity) requireActivity()).goTo(2));
        b.btnBell.setOnClickListener(v -> startActivity(new Intent(requireContext(), NotificationsActivity.class)));
        b.btnLogout.setOnClickListener(v -> confirmLogout());
        b.tvSeeAll.setOnClickListener(v -> {
            showAll = !showAll;
            refresh();
        });

        repo.changes.observe(getViewLifecycleOwner(), v -> refresh());
        return b.getRoot();
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext()).setTitle("Log out?")
                .setMessage("Your data is saved to the cloud and will be here when you log back in.")
                .setPositiveButton("Log out", (d, w) -> {
                    FirebaseAuth.getInstance().signOut();
                    Repo.reset();
                    Intent i = new Intent(requireContext(), LoginActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void refresh() {
        if (b == null) return;
        b.tvName.setText(Prefs.name(requireContext()));

        Calendar c = Calendar.getInstance();
        int y = c.get(Calendar.YEAR), m = c.get(Calendar.MONTH) + 1;
        long from = Fmt.monthStart(y, m), to = Fmt.monthEnd(y, m);

        double income = repo.sum(Transaction.CREDIT, from, to);
        double expense = repo.sum(Transaction.DEBIT, from, to);
        double balance = repo.balance();
        double budget = repo.totalBudget(y, m);
        double net = income - expense;
        double opening = balance - net;

        b.tvBalance.setText(Fmt.num(balance));
        int up = requireContext().getColor(R.color.green);
        int down = requireContext().getColor(R.color.red);
        b.tvBalanceChange.setTextColor(net >= 0 ? up : down);
        String amt = (net >= 0 ? "+" : "-") + Fmt.money(Math.abs(net));
        if (opening > 0) {
            b.tvBalanceChange.setText(String.format(Locale.US, "%s%.1f%% this month (%s)",
                    net >= 0 ? "+" : "-", Math.abs(net / opening * 100), amt));
        } else {
            b.tvBalanceChange.setText(amt + " this month");
        }

        b.tvIncome.setText(Fmt.money(income));
        b.tvExpense.setText(Fmt.money(expense));

        double remaining = budget - expense;
        b.tvSpent.setText(Fmt.money(expense));
        b.tvBudget.setText(budget > 0 ? Fmt.money(budget) : "Not set");
        b.tvRemaining.setText(budget > 0 ? Fmt.money(remaining) : "-");
        b.tvRemaining.setTextColor(remaining < 0 ? down : up);
        int pct = budget > 0 ? (int) Math.round(expense / budget * 100) : 0;
        b.tvSpendPct.setText(budget > 0 ? pct + "%" : "No budget");
        Icons.progress(b.progressSpend, pct, pct >= 85);

        b.viewBellDot.setVisibility(repo.unreadCount() > 0 ? View.VISIBLE : View.GONE);

        List<Transaction> all = repo.getTransactions(null);
        List<Transaction> shown = showAll || all.size() <= 5 ? all : all.subList(0, 5);
        adapter.submit(shown, false, repo.iconMap());
        b.tvEmptyRecent.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
        b.tvSeeAll.setVisibility(all.size() > 5 ? View.VISIBLE : View.GONE);
        b.tvSeeAll.setText(showAll ? "Show less" : "See all");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}