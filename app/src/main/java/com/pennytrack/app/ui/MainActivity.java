package com.pennytrack.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.pennytrack.app.R;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding b;

    private static final String[] TITLES = {"Home", "Income", "Expenses", "Budgets", "Reports"};
    private static final int[] ICONS = {R.drawable.ic_home, R.drawable.ic_income, R.drawable.ic_card,
            R.drawable.ic_pie, R.drawable.ic_bar};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.pager.setAdapter(new MainPagerAdapter(this));
        b.pager.setOffscreenPageLimit(4); // keep all screens alive so they refresh live
        new TabLayoutMediator(b.tabLayout, b.pager, (tab, pos) -> {
            tab.setText(TITLES[pos]);
            tab.setIcon(ICONS[pos]);
        }).attach();

        Repo.get(this).refreshNotifications();
    }

    /** Used by the Home quick actions. 1 = Income, 2 = Expenses. */
    public void goTo(int index) {
        b.pager.setCurrentItem(index, true);
    }
}
