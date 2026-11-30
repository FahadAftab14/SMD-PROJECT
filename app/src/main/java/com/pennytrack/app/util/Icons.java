package com.pennytrack.app.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.pennytrack.app.R;

public final class Icons {
    private Icons() {}

    public static final String[] KEYS = {"cart", "food", "car", "bag", "movie", "school", "bolt",
            "work", "laptop", "gift", "trending", "heart", "flight", "home", "more"};
    public static final String[] LABELS = {"Cart", "Food", "Transport", "Shopping", "Entertainment",
            "Education", "Utilities", "Work", "Laptop", "Gift", "Investment", "Health", "Travel",
            "Home", "Other"};

    public static int res(String key) {
        if (key == null) return R.drawable.ic_more;
        switch (key) {
            case "cart": return R.drawable.ic_cart;
            case "food": return R.drawable.ic_food;
            case "car": return R.drawable.ic_car;
            case "bag": return R.drawable.ic_bag;
            case "movie": return R.drawable.ic_movie;
            case "school": return R.drawable.ic_school;
            case "bolt": return R.drawable.ic_bolt;
            case "work": return R.drawable.ic_work;
            case "laptop": return R.drawable.ic_laptop;
            case "gift": return R.drawable.ic_gift;
            case "trending": return R.drawable.ic_income;
            case "heart": return R.drawable.ic_heart;
            case "flight": return R.drawable.ic_flight;
            case "home": return R.drawable.ic_home;
            default: return R.drawable.ic_more;
        }
    }

    public static BaseAdapter adapter(final Context ctx) {
        return new BaseAdapter() {
            @Override public int getCount() { return KEYS.length; }
            @Override public Object getItem(int i) { return KEYS[i]; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup p) { return row(ctx, i, v, p); }
            @Override public View getDropDownView(int i, View v, ViewGroup p) { return row(ctx, i, v, p); }
        };
    }

    private static View row(Context ctx, int i, View v, ViewGroup parent) {
        if (v == null) {
            v = LayoutInflater.from(ctx).inflate(R.layout.item_icon_option, parent, false);
        }
        ((ImageView) v.findViewById(R.id.ivIcon)).setImageResource(res(KEYS[i]));
        ((TextView) v.findViewById(R.id.tvLabel)).setText(LABELS[i]);
        return v;
    }

    /** Sets a progress bar value and swaps its colour when it is in warning state. */
    public static void progress(ProgressBar pb, int pct, boolean warn) {
        pb.setProgressDrawable(ContextCompat.getDrawable(pb.getContext(),
                warn ? R.drawable.progress_red : R.drawable.progress_green));
        pb.setMax(100);
        pb.setProgress(Math.max(0, Math.min(100, pct)));
    }
}
