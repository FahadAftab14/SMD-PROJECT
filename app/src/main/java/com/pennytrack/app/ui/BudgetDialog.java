package com.pennytrack.app.ui;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.DialogBudgetBinding;
import com.pennytrack.app.model.Budget;
import com.pennytrack.app.model.Category;
import com.pennytrack.app.util.Fmt;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public final class BudgetDialog {
    private BudgetDialog() {}

    /** editing == null creates a new budget. Only expense categories can have budgets. */
    public static void show(final Activity act, final Budget editing, int defYear, int defMonth) {
        final Repo repo = Repo.get(act);
        final DialogBudgetBinding vb = DialogBudgetBinding.inflate(LayoutInflater.from(act));
        vb.tvBudgetTitle.setText(editing == null ? "Set new budget" : "Edit budget");

        final List<String> names = new ArrayList<>();
        for (Category c : repo.getCategories("EXPENSE")) names.add(c.name);
        ArrayAdapter<String> ca = new ArrayAdapter<>(act, R.layout.spinner_item, names);
        ca.setDropDownViewResource(R.layout.spinner_item);
        vb.spCategory.setAdapter(ca);

        List<String> months = new ArrayList<>();
        for (int m = 1; m <= 12; m++) months.add(Fmt.monthName(m));
        ArrayAdapter<String> ma = new ArrayAdapter<>(act, R.layout.spinner_item, months);
        ma.setDropDownViewResource(R.layout.spinner_item);
        vb.spMonth.setAdapter(ma);

        int base = Calendar.getInstance().get(Calendar.YEAR);
        final int startYear = Math.min(base - 2, defYear);
        int endYear = Math.max(base + 3, defYear);
        List<String> years = new ArrayList<>();
        for (int y = startYear; y <= endYear; y++) years.add(String.valueOf(y));
        ArrayAdapter<String> ya = new ArrayAdapter<>(act, R.layout.spinner_item, years);
        ya.setDropDownViewResource(R.layout.spinner_item);
        vb.spYear.setAdapter(ya);

        int y = editing != null ? editing.year : defYear;
        int m = editing != null ? editing.month : defMonth;
        vb.spMonth.setSelection(m - 1);
        vb.spYear.setSelection(y - startYear);
        if (editing != null) {
            int idx = names.indexOf(editing.category);
            vb.spCategory.setSelection(Math.max(idx, 0));
            vb.etBudgetAmount.setText(editing.amount == Math.rint(editing.amount)
                    ? String.valueOf((long) editing.amount) : String.valueOf(editing.amount));
            vb.spCategory.setEnabled(false);
            vb.spMonth.setEnabled(false);
            vb.spYear.setEnabled(false);
        }

        final AlertDialog d = new MaterialAlertDialogBuilder(act).setView(vb.getRoot())
                .setPositiveButton("Save", null).setNegativeButton("Cancel", null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (names.isEmpty()) {
                error(vb, "No expense categories available");
                return;
            }
            double amount;
            try {
                amount = Double.parseDouble(vb.etBudgetAmount.getText().toString().trim());
            } catch (Exception e) {
                error(vb, "Enter a valid budget amount");
                return;
            }
            if (amount <= 0) {
                error(vb, "Budget must be greater than 0");
                return;
            }
            String cat = names.get(vb.spCategory.getSelectedItemPosition());
            int yy = startYear + vb.spYear.getSelectedItemPosition();
            int mm = vb.spMonth.getSelectedItemPosition() + 1;

            if (editing == null && repo.budgetExists(cat, yy, mm)) {
                error(vb, cat + " already has a budget for " + Fmt.monthYear(yy, mm)
                        + ". Tap it in the list to edit it instead.");
                return;
            }
            Budget b = new Budget();
            b.category = cat;
            b.year = yy;
            b.month = mm;
            b.amount = amount;
            b.id = editing != null ? editing.id : Repo.budgetId(cat, yy, mm);
            repo.saveBudget(b);
            d.dismiss();
        });
    }

    private static void error(DialogBudgetBinding vb, String msg) {
        vb.tvBudgetError.setText(msg);
        vb.tvBudgetError.setVisibility(View.VISIBLE);
    }
}
