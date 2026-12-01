package com.pennytrack.app.ui;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.DialogCategoryBinding;
import com.pennytrack.app.util.Icons;

import java.util.function.Consumer;

public final class CategoryDialog {
    private CategoryDialog() {}

    /** catType = "EXPENSE" or "INCOME". Calls onCreated with the new category name. */
    public static void show(final Activity act, final String catType, final Consumer<String> onCreated) {
        final Repo repo = Repo.get(act);
        final DialogCategoryBinding vb = DialogCategoryBinding.inflate(LayoutInflater.from(act));
        vb.spIcon.setAdapter(Icons.adapter(act));
        if ("INCOME".equals(catType)) vb.etCatBudget.setHint("Monthly target (optional)");

        final AlertDialog d = new MaterialAlertDialogBuilder(act).setView(vb.getRoot())
                .setPositiveButton("Create", null).setNegativeButton("Cancel", null).create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = vb.etCatName.getText().toString().trim();
            if (name.isEmpty()) {
                error(vb, "Category name cannot be empty");
                return;
            }
            if (repo.categoryExists(name, catType)) {
                error(vb, "A category with this name already exists");
                return;
            }
            double budget = 0;
            String bs = vb.etCatBudget.getText().toString().trim();
            if (!bs.isEmpty()) {
                try {
                    budget = Double.parseDouble(bs);
                } catch (Exception e) {
                    error(vb, "Enter a valid budget amount");
                    return;
                }
                if (budget < 0) {
                    error(vb, "Budget cannot be negative");
                    return;
                }
            }
            String icon = Icons.KEYS[vb.spIcon.getSelectedItemPosition()];
            repo.addCategory(name, icon, catType, budget);
            d.dismiss();
            onCreated.accept(name);
        });
    }

    private static void error(DialogCategoryBinding vb, String msg) {
        vb.tvCatError.setText(msg);
        vb.tvCatError.setVisibility(View.VISIBLE);
    }
}
