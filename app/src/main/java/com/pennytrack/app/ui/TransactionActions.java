package com.pennytrack.app.ui;

import android.app.Activity;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.model.Transaction;
import com.pennytrack.app.util.Fmt;

/** The View / Edit / Delete menu shown when a transaction row is tapped. */
public final class TransactionActions {
    private TransactionActions() {}

    public static void show(final Activity act, final Transaction t, boolean withView) {
        final String[] opts = withView ? new String[]{"View", "Edit", "Delete"} : new String[]{"Edit", "Delete"};
        String title = t.description != null && !t.description.trim().isEmpty() ? t.description : t.category;
        new MaterialAlertDialogBuilder(act).setTitle(title).setItems(opts, (d, which) -> {
            String o = opts[which];
            if (o.equals("View")) view(act, t);
            else if (o.equals("Edit")) TransactionDialog.show(act, t.type, t);
            else confirmDelete(act, t);
        }).show();
    }

    private static void view(Activity act, Transaction t) {
        String msg = "Type: " + (t.isDebit() ? "Expense (debit)" : "Income (credit)") + "\n"
                + "Amount: " + Fmt.signed(t.isDebit(), t.amount) + "\n"
                + "Category: " + t.category + "\n"
                + "Account: " + (t.account == null || t.account.isEmpty() ? "-" : t.account) + "\n"
                + "Date: " + Fmt.fullDate(t.date) + "\n"
                + "Description: " + (t.description == null || t.description.isEmpty() ? "-" : t.description);
        new MaterialAlertDialogBuilder(act).setTitle("Transaction details").setMessage(msg)
                .setPositiveButton("Close", null).show();
    }

    private static void confirmDelete(final Activity act, final Transaction t) {
        new MaterialAlertDialogBuilder(act).setTitle("Delete transaction?")
                .setMessage("This will remove " + Fmt.money(t.amount) + " from your records.")
                .setPositiveButton("Delete", (d, w) -> {
                    Repo.get(act).deleteTransaction(t.id);
                    Toast.makeText(act, "Transaction deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null).show();
    }
}
