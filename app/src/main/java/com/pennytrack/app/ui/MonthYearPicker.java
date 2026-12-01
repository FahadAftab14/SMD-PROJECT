package com.pennytrack.app.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.ArrayAdapter;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.databinding.DialogMonthYearBinding;
import com.pennytrack.app.util.Fmt;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public final class MonthYearPicker {
    private MonthYearPicker() {}

    public interface Callback {
        /** year == 0 means "cleared". */
        void onPicked(int year, int month);
    }

    public static void show(Context ctx, int year, int month, boolean allowClear, final Callback cb) {
        final DialogMonthYearBinding vb = DialogMonthYearBinding.inflate(LayoutInflater.from(ctx));
        List<String> months = new ArrayList<>();
        for (int m = 1; m <= 12; m++) months.add(Fmt.monthName(m));
        ArrayAdapter<String> ma = new ArrayAdapter<>(ctx, R.layout.spinner_item, months);
        ma.setDropDownViewResource(R.layout.spinner_item);
        vb.spMonth.setAdapter(ma);
        vb.spMonth.setSelection(month - 1);

        int base = Calendar.getInstance().get(Calendar.YEAR);
        final int start = Math.min(base - 5, year);
        int end = Math.max(base + 5, year);
        List<String> years = new ArrayList<>();
        for (int y = start; y <= end; y++) years.add(String.valueOf(y));
        ArrayAdapter<String> ya = new ArrayAdapter<>(ctx, R.layout.spinner_item, years);
        ya.setDropDownViewResource(R.layout.spinner_item);
        vb.spYear.setAdapter(ya);
        vb.spYear.setSelection(year - start);

        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(ctx)
                .setTitle("Select month")
                .setView(vb.getRoot())
                .setPositiveButton("Select", (d, w) ->
                        cb.onPicked(start + vb.spYear.getSelectedItemPosition(),
                                vb.spMonth.getSelectedItemPosition() + 1))
                .setNegativeButton("Cancel", null);
        if (allowClear) b.setNeutralButton("Clear", (d, w) -> cb.onPicked(0, 0));
        b.show();
    }
}
