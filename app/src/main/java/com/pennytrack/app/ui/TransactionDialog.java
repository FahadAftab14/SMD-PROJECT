package com.pennytrack.app.ui;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.DialogTransactionBinding;
import com.pennytrack.app.model.Budget;
import com.pennytrack.app.model.Category;
import com.pennytrack.app.model.Transaction;
import com.pennytrack.app.util.Dialogs;
import com.pennytrack.app.util.Fmt;
import com.pennytrack.app.util.Icons;
import com.pennytrack.app.util.Prefs;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.UUID;

/** Add / edit form for both expenses (DEBIT) and income (CREDIT), shown as an AlertDialog. */
public final class TransactionDialog {
    private final Activity act;
    private final Repo repo;
    private final boolean debit;
    private final String catType;
    private final Transaction editing;
    private final DialogTransactionBinding vb;
    private final List<String> names = new ArrayList<>();
    private long date;
    private int lastPos = 0;
    private AlertDialog dialog;

    public static void show(Activity act, String type, Transaction editing) {
        new TransactionDialog(act, type, editing).open();
    }

    private TransactionDialog(Activity act, String type, Transaction editing) {
        this.act = act;
        this.repo = Repo.get(act);
        this.debit = Transaction.DEBIT.equals(type);
        this.catType = debit ? "EXPENSE" : "INCOME";
        this.editing = editing;
        this.vb = DialogTransactionBinding.inflate(LayoutInflater.from(act));
        this.date = editing != null ? editing.date : Fmt.startOfDay(System.currentTimeMillis());
    }

    private void open() {
        vb.tvDialogTitle.setText(editing != null ? "Edit Transaction" : debit ? "New Expense" : "New Income");
        vb.tvAccount.setText(editing != null && editing.account != null && !editing.account.isEmpty()
                ? editing.account : Prefs.account(act));
        vb.tvDate.setText(Fmt.fullDate(date));
        if (editing != null) {
            vb.etAmount.setText(editing.amount == Math.rint(editing.amount)
                    ? String.valueOf((long) editing.amount) : String.valueOf(editing.amount));
            vb.etNote.setText(editing.description);
        }

        vb.spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                if (pos == names.size() + 1) { // "Create new category"
                    vb.spCategory.setSelection(lastPos);
                    CategoryDialog.show(act, catType, created -> loadCategories(created));
                    return;
                }
                lastPos = pos;
                vb.tvCategoryError.setVisibility(View.GONE);
                refreshBudgetCard();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        loadCategories(editing != null ? editing.category : null);

        vb.rowDate.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(date);
            new DatePickerDialog(act, (view, y, m, d) -> {
                Calendar n = Calendar.getInstance();
                n.clear();
                n.set(y, m, d);
                date = n.getTimeInMillis();
                vb.tvDate.setText(Fmt.fullDate(date));
                refreshBudgetCard();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });

        dialog = new MaterialAlertDialogBuilder(act).setView(vb.getRoot())
                .setPositiveButton("Save Transaction", null)
                .setNegativeButton("Cancel", null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> onSave());
    }

    private void loadCategories(String select) {
        names.clear();
        for (Category c : repo.getCategories(catType)) names.add(c.name);
        List<String> labels = new ArrayList<>();
        labels.add("Select category");
        labels.addAll(names);
        labels.add("+  Create new category");
        ArrayAdapter<String> ad = new ArrayAdapter<>(act, R.layout.spinner_item, labels);
        ad.setDropDownViewResource(R.layout.spinner_item);
        vb.spCategory.setAdapter(ad);
        int idx = select == null ? 0 : names.indexOf(select) + 1;
        lastPos = idx;
        vb.spCategory.setSelection(idx);
    }

    private void refreshBudgetCard() {
        int pos = vb.spCategory.getSelectedItemPosition();
        if (!debit || pos < 1 || pos > names.size()) {
            vb.cardBudget.setVisibility(View.GONE);
            return;
        }
        String cat = names.get(pos - 1);
        int y = Fmt.yearOf(date), m = Fmt.monthOf(date);
        Budget b = repo.getBudget(cat, y, m);
        double spent = repo.spentInCategory(cat, y, m, editing != null ? editing.id : null);
        vb.cardBudget.setVisibility(View.VISIBLE);
        vb.tvBudgetLabel.setText("Monthly " + cat + " Budget (" + Fmt.monthShort(m) + ")");
        if (b == null || b.amount <= 0) {
            vb.tvBudgetValue.setText("Not set");
            Icons.progress(vb.progressBudget, 0, false);
            vb.tvBudgetPct.setText("");
            vb.tvBudgetRemaining.setText("");
            return;
        }
        int pct = (int) Math.round(spent / b.amount * 100);
        vb.tvBudgetValue.setText(Fmt.money(spent) + " / " + Fmt.num(b.amount));
        Icons.progress(vb.progressBudget, pct, pct >= 80);
        vb.tvBudgetPct.setText(pct + "% utilized");
        vb.tvBudgetRemaining.setText(spent > b.amount ? Fmt.money(spent - b.amount) + " over"
                : Fmt.money(b.amount - spent) + " remaining");
    }

    private void onSave() {
        double amount;
        try {
            amount = Double.parseDouble(vb.etAmount.getText().toString().trim());
        } catch (Exception e) {
            amount = Double.NaN;
        }
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            vb.tvAmountError.setText("Enter an amount greater than 0");
            vb.tvAmountError.setVisibility(View.VISIBLE);
            return;
        }
        vb.tvAmountError.setVisibility(View.GONE);

        int pos = vb.spCategory.getSelectedItemPosition();
        if (pos < 1 || pos > names.size()) {
            vb.tvCategoryError.setVisibility(View.VISIBLE);
            return;
        }
        String cat = names.get(pos - 1);

        Transaction t = new Transaction();
        t.id = editing != null ? editing.id : UUID.randomUUID().toString();
        t.createdAt = editing != null ? editing.createdAt : System.currentTimeMillis();
        t.type = debit ? Transaction.DEBIT : Transaction.CREDIT;
        t.amount = amount;
        t.account = vb.tvAccount.getText().toString();
        t.category = cat;
        t.description = vb.etNote.getText().toString().trim();
        t.date = date;

        if (debit) {
            int y = Fmt.yearOf(date), m = Fmt.monthOf(date);
            Budget b = repo.getBudget(cat, y, m);
            if (b != null && b.amount > 0) {
                double prev = repo.spentInCategory(cat, y, m, t.id);
                double after = prev + amount;
                if (after > b.amount) {
                    showWarning(t, b, prev, after);
                    return;
                }
            }
        }
        commit(t);
    }

    private void showWarning(final Transaction t, final Budget b, double prev, final double after) {
        String msg = "Category: " + t.category + " (" + Fmt.monthYear(b.year, b.month) + ")\n\n"
                + "Budget: " + Fmt.money(b.amount) + "\n"
                + "Previous spending: " + Fmt.money(prev) + "\n"
                + "Resulting spending: " + Fmt.money(after) + "\n"
                + "Over by: " + Fmt.money(after - b.amount);
        new MaterialAlertDialogBuilder(act).setTitle("Budget exceeded").setMessage(msg)
                .setPositiveButton("Change Budget", (d, w) -> changeBudget(t, b, after))
                .setNeutralButton("Proceed Anyway", (d, w) -> commit(t))
                .setNegativeButton("Cancel", (d, w) -> dialog.dismiss())
                .show();
    }

    private void changeBudget(final Transaction t, final Budget b, double after) {
        Dialogs.promptNumber(act, "Change budget",
                t.category + " budget for " + Fmt.monthYear(b.year, b.month),
                String.valueOf((long) Math.ceil(after)), value -> {
                    if (value <= b.amount) return "Enter an amount greater than the current budget";
                    b.amount = value;
                    repo.saveBudget(b);
                    commit(t);
                    return null;
                });
    }

    private void commit(Transaction t) {
        repo.saveTransaction(t);
        Toast.makeText(act, editing != null ? "Transaction updated" : "Transaction saved", Toast.LENGTH_SHORT).show();
        dialog.dismiss();
    }
}
