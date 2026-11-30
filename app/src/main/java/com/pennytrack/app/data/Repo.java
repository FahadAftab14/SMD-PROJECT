package com.pennytrack.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.lifecycle.MutableLiveData;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.pennytrack.app.model.AppNotification;
import com.pennytrack.app.model.Budget;
import com.pennytrack.app.model.Category;
import com.pennytrack.app.model.Transaction;
import com.pennytrack.app.util.Fmt;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Single access point for all data. Every write goes to SQLite, is mirrored to Firebase and
 * finally bumps {@link #changes} so every screen refreshes itself.
 */
public class Repo {
    private static Repo instance;
    private static String instanceUid;

    public final String uid;
    public final SyncManager sync;
    public final MutableLiveData<Integer> changes = new MutableLiveData<>(0);
    private final DbHelper helper;
    private final SQLiteDatabase db;
    private int counter = 0;

    private Repo(Context ctx, String uid) {
        this.uid = uid;
        this.helper = new DbHelper(ctx, uid);
        this.db = helper.getWritableDatabase();
        this.sync = new SyncManager(uid);
    }

    public static synchronized Repo get(Context c) {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        String uid = u != null ? u.getUid() : "guest";
        if (instance == null || !uid.equals(instanceUid)) {
            if (instance != null) instance.helper.close();
            instance = new Repo(c.getApplicationContext(), uid);
            instanceUid = uid;
        }
        return instance;
    }

    public static synchronized void reset() {
        if (instance != null) instance.helper.close();
        instance = null;
        instanceUid = null;
    }

    private void notifyChanged() {
        evaluateNotifications();
        changes.postValue(++counter);
    }

    /** Re-checks budgets and spending and creates any new notifications. */
    public void refreshNotifications() {
        notifyChanged();
    }

    // ------------------------------------------------------------------ transactions
    private Transaction readTx(Cursor c) {
        Transaction t = new Transaction();
        t.id = c.getString(c.getColumnIndexOrThrow("id"));
        t.type = c.getString(c.getColumnIndexOrThrow("type"));
        t.amount = c.getDouble(c.getColumnIndexOrThrow("amount"));
        t.account = c.getString(c.getColumnIndexOrThrow("account"));
        t.category = c.getString(c.getColumnIndexOrThrow("category"));
        t.description = c.getString(c.getColumnIndexOrThrow("description"));
        t.date = c.getLong(c.getColumnIndexOrThrow("date"));
        t.createdAt = c.getLong(c.getColumnIndexOrThrow("createdAt"));
        return t;
    }

    /** type = DEBIT / CREDIT, or null for both. Newest first. */
    public List<Transaction> getTransactions(String type) {
        List<Transaction> out = new ArrayList<>();
        Cursor c = type == null
                ? db.rawQuery("SELECT * FROM transactions ORDER BY date DESC, createdAt DESC", null)
                : db.rawQuery("SELECT * FROM transactions WHERE type=? ORDER BY date DESC, createdAt DESC",
                new String[]{type});
        while (c.moveToNext()) out.add(readTx(c));
        c.close();
        return out;
    }

    private ContentValues txValues(Transaction t) {
        ContentValues v = new ContentValues();
        v.put("id", t.id);
        v.put("type", t.type);
        v.put("amount", t.amount);
        v.put("account", t.account);
        v.put("category", t.category);
        v.put("description", t.description);
        v.put("date", t.date);
        v.put("createdAt", t.createdAt);
        return v;
    }

    public void saveTransaction(Transaction t) {
        db.insertWithOnConflict("transactions", null, txValues(t), SQLiteDatabase.CONFLICT_REPLACE);
        sync.put("transactions", t.id, t.toMap());
        notifyChanged();
    }

    public void deleteTransaction(String id) {
        db.delete("transactions", "id=?", new String[]{id});
        sync.remove("transactions", id);
        notifyChanged();
    }

    private double scalar(String sql, String[] args) {
        Cursor c = db.rawQuery(sql, args);
        double v = 0;
        if (c.moveToFirst()) v = c.getDouble(0);
        c.close();
        return v;
    }

    /** Sum of a transaction type with date in [from, to). */
    public double sum(String type, long from, long to) {
        return scalar("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE type=? AND date>=? AND date<?",
                new String[]{type, String.valueOf(from), String.valueOf(to)});
    }

    /** Total available balance: all income minus all expenses. */
    public double balance() {
        return scalar("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE type='CREDIT'", null)
                - scalar("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE type='DEBIT'", null);
    }

    public Map<String, Double> expenseByCategory(int y, int m) {
        Map<String, Double> out = new LinkedHashMap<>();
        Cursor c = db.rawQuery("SELECT category, SUM(amount) s FROM transactions WHERE type='DEBIT' "
                        + "AND date>=? AND date<? GROUP BY category ORDER BY s DESC",
                new String[]{String.valueOf(Fmt.monthStart(y, m)), String.valueOf(Fmt.monthEnd(y, m))});
        while (c.moveToNext()) out.put(c.getString(0), c.getDouble(1));
        c.close();
        return out;
    }

    public double spentInCategory(String category, int y, int m, String excludeId) {
        String sql = "SELECT COALESCE(SUM(amount),0) FROM transactions WHERE type='DEBIT' AND category=? "
                + "AND date>=? AND date<?";
        List<String> args = new ArrayList<>();
        args.add(category);
        args.add(String.valueOf(Fmt.monthStart(y, m)));
        args.add(String.valueOf(Fmt.monthEnd(y, m)));
        if (excludeId != null) {
            sql += " AND id<>?";
            args.add(excludeId);
        }
        return scalar(sql, args.toArray(new String[0]));
    }

    // ------------------------------------------------------------------ categories
    private Category readCat(Cursor c) {
        Category x = new Category();
        x.id = c.getString(c.getColumnIndexOrThrow("id"));
        x.name = c.getString(c.getColumnIndexOrThrow("name"));
        x.icon = c.getString(c.getColumnIndexOrThrow("icon"));
        x.type = c.getString(c.getColumnIndexOrThrow("type"));
        x.budget = c.getDouble(c.getColumnIndexOrThrow("budget"));
        return x;
    }

    public List<Category> getCategories(String type) {
        List<Category> out = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT * FROM categories WHERE type=? ORDER BY name COLLATE NOCASE",
                new String[]{type});
        while (c.moveToNext()) out.add(readCat(c));
        c.close();
        return out;
    }

    public boolean categoryExists(String name, String type) {
        Cursor c = db.rawQuery("SELECT 1 FROM categories WHERE type=? AND LOWER(name)=LOWER(?)",
                new String[]{type, name});
        boolean e = c.moveToFirst();
        c.close();
        return e;
    }

    public Map<String, String> iconMap() {
        Map<String, String> m = new HashMap<>();
        Cursor c = db.rawQuery("SELECT * FROM categories", null);
        while (c.moveToNext()) {
            Category x = readCat(c);
            m.put(x.type + "|" + x.name, x.icon);
        }
        c.close();
        return m;
    }

    public Category addCategory(String name, String icon, String type, double budget) {
        Category c = new Category();
        c.id = "cat_" + UUID.randomUUID().toString();
        c.name = name;
        c.icon = icon;
        c.type = type;
        c.budget = budget;
        ContentValues v = new ContentValues();
        v.put("id", c.id);
        v.put("name", c.name);
        v.put("icon", c.icon);
        v.put("type", c.type);
        v.put("budget", c.budget);
        db.insert("categories", null, v);
        sync.put("categories", c.id, c.toMap());
        if (Category.EXPENSE.equals(type) && budget > 0) {
            Calendar now = Calendar.getInstance();
            Budget b = new Budget();
            b.category = name;
            b.amount = budget;
            b.year = now.get(Calendar.YEAR);
            b.month = now.get(Calendar.MONTH) + 1;
            b.id = budgetId(name, b.year, b.month);
            putBudget(b);
        }
        notifyChanged();
        return c;
    }

    // ------------------------------------------------------------------ budgets
    public static String key(String s) {
        return s.replaceAll("[^A-Za-z0-9]", "_");
    }

    public static String budgetId(String category, int y, int m) {
        return "b_" + y + "_" + m + "_" + key(category);
    }

    private Budget readBudget(Cursor c) {
        Budget b = new Budget();
        b.id = c.getString(c.getColumnIndexOrThrow("id"));
        b.category = c.getString(c.getColumnIndexOrThrow("category"));
        b.amount = c.getDouble(c.getColumnIndexOrThrow("amount"));
        b.month = c.getInt(c.getColumnIndexOrThrow("month"));
        b.year = c.getInt(c.getColumnIndexOrThrow("year"));
        return b;
    }

    public List<Budget> getBudgets(int y, int m) {
        List<Budget> out = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT * FROM budgets WHERE year=? AND month=? ORDER BY category COLLATE NOCASE",
                new String[]{String.valueOf(y), String.valueOf(m)});
        while (c.moveToNext()) out.add(readBudget(c));
        c.close();
        return out;
    }

    public Budget getBudget(String category, int y, int m) {
        Cursor c = db.rawQuery("SELECT * FROM budgets WHERE category=? AND year=? AND month=?",
                new String[]{category, String.valueOf(y), String.valueOf(m)});
        Budget b = c.moveToFirst() ? readBudget(c) : null;
        c.close();
        return b;
    }

    public boolean budgetExists(String category, int y, int m) {
        return getBudget(category, y, m) != null;
    }

    public double totalBudget(int y, int m) {
        return scalar("SELECT COALESCE(SUM(amount),0) FROM budgets WHERE year=? AND month=?",
                new String[]{String.valueOf(y), String.valueOf(m)});
    }

    private void putBudget(Budget b) {
        if (b.id == null) b.id = budgetId(b.category, b.year, b.month);
        ContentValues v = new ContentValues();
        v.put("id", b.id);
        v.put("category", b.category);
        v.put("amount", b.amount);
        v.put("month", b.month);
        v.put("year", b.year);
        db.insertWithOnConflict("budgets", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        sync.put("budgets", b.id, b.toMap());
    }

    public void saveBudget(Budget b) {
        putBudget(b);
        notifyChanged();
    }

    public void deleteBudget(String id) {
        db.delete("budgets", "id=?", new String[]{id});
        sync.remove("budgets", id);
        notifyChanged();
    }

    // ------------------------------------------------------------------ notifications
    private AppNotification readNotif(Cursor c) {
        AppNotification n = new AppNotification();
        n.id = c.getString(c.getColumnIndexOrThrow("id"));
        n.title = c.getString(c.getColumnIndexOrThrow("title"));
        n.message = c.getString(c.getColumnIndexOrThrow("message"));
        n.type = c.getString(c.getColumnIndexOrThrow("type"));
        n.createdAt = c.getLong(c.getColumnIndexOrThrow("createdAt"));
        n.read = c.getInt(c.getColumnIndexOrThrow("isRead")) == 1;
        n.deleted = c.getInt(c.getColumnIndexOrThrow("deleted")) == 1;
        return n;
    }

    public List<AppNotification> getNotifications() {
        List<AppNotification> out = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT * FROM notifications WHERE deleted=0 ORDER BY createdAt DESC", null);
        while (c.moveToNext()) out.add(readNotif(c));
        c.close();
        return out;
    }

    public int unreadCount() {
        return (int) scalar("SELECT COUNT(*) FROM notifications WHERE deleted=0 AND isRead=0", null);
    }

    private void putNotif(AppNotification n) {
        ContentValues v = new ContentValues();
        v.put("id", n.id);
        v.put("title", n.title);
        v.put("message", n.message);
        v.put("type", n.type);
        v.put("createdAt", n.createdAt);
        v.put("isRead", n.read ? 1 : 0);
        v.put("deleted", n.deleted ? 1 : 0);
        db.insertWithOnConflict("notifications", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        sync.put("notifications", n.id, n.toMap());
    }

    public void markRead(AppNotification n) {
        n.read = true;
        putNotif(n);
        changes.postValue(++counter);
    }

    public void markAllRead() {
        for (AppNotification n : getNotifications()) {
            if (!n.read) {
                n.read = true;
                putNotif(n);
            }
        }
        changes.postValue(++counter);
    }

    /** Soft delete so the same alert is not generated again. */
    public void deleteNotification(AppNotification n) {
        n.deleted = true;
        putNotif(n);
        changes.postValue(++counter);
    }

    private void addNotification(String id, String title, String message, String type) {
        ContentValues v = new ContentValues();
        v.put("id", id);
        v.put("title", title);
        v.put("message", message);
        v.put("type", type);
        long now = System.currentTimeMillis();
        v.put("createdAt", now);
        v.put("isRead", 0);
        v.put("deleted", 0);
        long r = db.insertWithOnConflict("notifications", null, v, SQLiteDatabase.CONFLICT_IGNORE);
        if (r != -1) {
            AppNotification n = new AppNotification();
            n.id = id;
            n.title = title;
            n.message = message;
            n.type = type;
            n.createdAt = now;
            sync.put("notifications", id, n.toMap());
        }
    }

    private void evaluateNotifications() {
        try {
            Calendar now = Calendar.getInstance();
            int y = now.get(Calendar.YEAR);
            int m = now.get(Calendar.MONTH) + 1;
            String suffix = y + "_" + m;

            List<Budget> budgets = getBudgets(y, m);
            if (budgets.isEmpty()) {
                addNotification("remind_" + suffix, "Set your monthly budget",
                        "You have not set any category budgets for " + Fmt.monthYear(y, m)
                                + ". Set limits to stay in control of your spending.", "REMINDER");
            }
            for (Budget b : budgets) {
                if (b.amount <= 0) continue;
                double spent = spentInCategory(b.category, y, m, null);
                double pct = spent / b.amount * 100;
                String k = key(b.category) + "_" + suffix;
                if (pct >= 100) {
                    addNotification("exceed_" + k, "Budget exceeded: " + b.category,
                            "You have spent " + Fmt.money(spent) + " against a " + Fmt.money(b.amount)
                                    + " budget (" + Math.round(pct) + "%).", "ALERT");
                } else if (pct >= 80) {
                    addNotification("warn_" + k, "Nearing budget: " + b.category,
                            "You have used " + Math.round(pct) + "% of your " + b.category + " budget ("
                                    + Fmt.money(spent) + " of " + Fmt.money(b.amount) + ").", "WARNING");
                }
            }

            int py = m == 1 ? y - 1 : y;
            int pm = m == 1 ? 12 : m - 1;
            Map<String, Double> cur = expenseByCategory(y, m);
            Map<String, Double> prev = expenseByCategory(py, pm);
            for (Map.Entry<String, Double> e : cur.entrySet()) {
                Double p = prev.get(e.getKey());
                if (p == null || p <= 0) continue;
                double inc = (e.getValue() - p) / p * 100;
                if (inc >= 30) {
                    addNotification("insight_" + key(e.getKey()) + "_" + suffix,
                            "Spending up on " + e.getKey(),
                            e.getKey() + " spending is up " + Math.round(inc) + "% compared with "
                                    + Fmt.monthName(pm) + " (" + Fmt.money(e.getValue()) + " vs "
                                    + Fmt.money(p) + ").", "INSIGHT");
                }
            }
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------ sync helpers
    public void pushAllToCloud() {
        for (Transaction t : getTransactions(null)) sync.put("transactions", t.id, t.toMap());
        for (Category c : getCategories("EXPENSE")) sync.put("categories", c.id, c.toMap());
        for (Category c : getCategories("INCOME")) sync.put("categories", c.id, c.toMap());
        Cursor c = db.rawQuery("SELECT * FROM budgets", null);
        while (c.moveToNext()) {
            Budget b = readBudget(c);
            sync.put("budgets", b.id, b.toMap());
        }
        c.close();
        Cursor n = db.rawQuery("SELECT * FROM notifications", null);
        while (n.moveToNext()) {
            AppNotification x = readNotif(n);
            sync.put("notifications", x.id, x.toMap());
        }
        n.close();
    }

    public void replaceAll(List<Transaction> tx, List<Category> cats, List<Budget> budgets,
                           List<AppNotification> notifs) {
        db.beginTransaction();
        try {
            db.delete("transactions", null, null);
            db.delete("categories", null, null);
            db.delete("budgets", null, null);
            db.delete("notifications", null, null);
            for (Transaction t : tx)
                db.insertWithOnConflict("transactions", null, txValues(t), SQLiteDatabase.CONFLICT_REPLACE);
            for (Category c : cats) {
                ContentValues v = new ContentValues();
                v.put("id", c.id);
                v.put("name", c.name);
                v.put("icon", c.icon);
                v.put("type", c.type);
                v.put("budget", c.budget);
                db.insertWithOnConflict("categories", null, v, SQLiteDatabase.CONFLICT_REPLACE);
            }
            for (Budget b : budgets) {
                ContentValues v = new ContentValues();
                v.put("id", b.id);
                v.put("category", b.category);
                v.put("amount", b.amount);
                v.put("month", b.month);
                v.put("year", b.year);
                db.insertWithOnConflict("budgets", null, v, SQLiteDatabase.CONFLICT_REPLACE);
            }
            for (AppNotification n : notifs) {
                ContentValues v = new ContentValues();
                v.put("id", n.id);
                v.put("title", n.title);
                v.put("message", n.message);
                v.put("type", n.type);
                v.put("createdAt", n.createdAt);
                v.put("isRead", n.read ? 1 : 0);
                v.put("deleted", n.deleted ? 1 : 0);
                db.insertWithOnConflict("notifications", null, v, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        notifyChanged();
    }
}
