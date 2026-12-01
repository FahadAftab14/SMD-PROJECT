package com.pennytrack.app.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.pennytrack.app.model.Transaction;

public class MainPagerAdapter extends FragmentStateAdapter {
    public MainPagerAdapter(@NonNull FragmentActivity a) {
        super(a);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0: return new HomeFragment();
            case 1: return TransactionsFragment.newInstance(Transaction.CREDIT);
            case 2: return TransactionsFragment.newInstance(Transaction.DEBIT);
            case 3: return new BudgetFragment();
            default: return new ReportsFragment();
        }
    }

    @Override
    public int getItemCount() {
        return 5;
    }
}
