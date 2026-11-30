package com.pennytrack.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** One database file per Firebase user so each user's records stay private. */
public class DbHelper extends SQLiteOpenHelper {

    public DbHelper(Context c, String uid) {
        super(c, "pennytrack_" + uid.replaceAll("[^A-Za-z0-9_]", "_") + ".db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE transactions (id TEXT PRIMARY KEY, type TEXT NOT NULL, amount REAL NOT NULL, "
                + "account TEXT, category TEXT NOT NULL, description TEXT, date INTEGER NOT NULL, createdAt INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE categories (id TEXT PRIMARY KEY, name TEXT NOT NULL, icon TEXT, "
                + "type TEXT NOT NULL, budget REAL DEFAULT 0)");
        db.execSQL("CREATE TABLE budgets (id TEXT PRIMARY KEY, category TEXT NOT NULL, amount REAL NOT NULL, "
                + "month INTEGER NOT NULL, year INTEGER NOT NULL, UNIQUE(category, month, year))");
        db.execSQL("CREATE TABLE notifications (id TEXT PRIMARY KEY, title TEXT, message TEXT, type TEXT, "
                + "createdAt INTEGER, isRead INTEGER DEFAULT 0, deleted INTEGER DEFAULT 0)");

        seed(db, "cat_e_groceries", "Groceries", "cart", "EXPENSE");
        seed(db, "cat_e_food", "Food", "food", "EXPENSE");
        seed(db, "cat_e_transport", "Transport", "car", "EXPENSE");
        seed(db, "cat_e_shopping", "Shopping", "bag", "EXPENSE");
        seed(db, "cat_e_education", "Education", "school", "EXPENSE");
        seed(db, "cat_e_entertainment", "Entertainment", "movie", "EXPENSE");
        seed(db, "cat_e_utilities", "Utilities", "bolt", "EXPENSE");
        seed(db, "cat_i_salary", "Salary", "work", "INCOME");
        seed(db, "cat_i_freelance", "Freelance", "laptop", "INCOME");
        seed(db, "cat_i_gift", "Gift", "gift", "INCOME");
        seed(db, "cat_i_dividend", "Dividend", "trending", "INCOME");
    }

    private void seed(SQLiteDatabase db, String id, String name, String icon, String type) {
        ContentValues v = new ContentValues();
        v.put("id", id);
        v.put("name", name);
        v.put("icon", icon);
        v.put("type", type);
        v.put("budget", 0);
        db.insert("categories", null, v);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        // version 1 only
    }
}
