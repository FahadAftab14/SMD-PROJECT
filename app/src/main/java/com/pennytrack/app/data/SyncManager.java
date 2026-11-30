package com.pennytrack.app.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.pennytrack.app.model.AppNotification;
import com.pennytrack.app.model.Budget;
import com.pennytrack.app.model.Category;
import com.pennytrack.app.model.Transaction;
import com.pennytrack.app.util.Prefs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/** Mirrors every SQLite table into Firebase Realtime Database under users/{uid}. */
public class SyncManager {
    private static final String TAG = "PennySync";

    public interface Callback {
        void done(boolean ok);
    }

    private final String uid;

    public SyncManager(String uid) {
        this.uid = uid;
    }

    private boolean enabled() {
        return !"guest".equals(uid);
    }

    private DatabaseReference root() {
        return FirebaseDatabase.getInstance().getReference("users").child(uid);
    }

    public void put(String node, String id, Map<String, Object> data) {
        if (!enabled()) return;
        try {
            root().child(node).child(id).setValue(data)
                    .addOnFailureListener(e -> Log.w(TAG, "put failed: " + node, e));
        } catch (Exception e) {
            Log.w(TAG, "put error", e);
        }
    }

    public void remove(String node, String id) {
        if (!enabled()) return;
        try {
            root().child(node).child(id).removeValue()
                    .addOnFailureListener(e -> Log.w(TAG, "remove failed: " + node, e));
        } catch (Exception e) {
            Log.w(TAG, "remove error", e);
        }
    }

    public void pushProfile(String name, String gender, String age, String account, String email) {
        if (!enabled()) return;
        try {
            Map<String, Object> p = new HashMap<>();
            p.put("name", name);
            p.put("gender", gender);
            p.put("age", age);
            p.put("account", account);
            p.put("email", email);
            root().child("profile").setValue(p);
        } catch (Exception e) {
            Log.w(TAG, "profile error", e);
        }
    }

    /**
     * Downloads the user's cloud data and replaces the local database with it.
     * If the cloud has no data yet, the local data is uploaded instead.
     * The callback fires once (also on timeout); late data is still applied.
     */
    public void pull(final Context ctx, final Repo repo, final Callback cb) {
        final AtomicBoolean fired = new AtomicBoolean(false);
        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable timeout = () -> {
            if (fired.compareAndSet(false, true)) cb.done(false);
        };
        if (!enabled()) {
            timeout.run();
            return;
        }
        h.postDelayed(timeout, 8000);
        try {
            root().addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot s) {
                    try {
                        if (!s.hasChild("categories")) {
                            repo.pushAllToCloud();
                        } else {
                            List<Transaction> tx = new ArrayList<>();
                            for (DataSnapshot c : s.child("transactions").getChildren())
                                tx.add(Transaction.fromSnapshot(c));
                            List<Category> cats = new ArrayList<>();
                            for (DataSnapshot c : s.child("categories").getChildren())
                                cats.add(Category.fromSnapshot(c));
                            List<Budget> bs = new ArrayList<>();
                            for (DataSnapshot c : s.child("budgets").getChildren())
                                bs.add(Budget.fromSnapshot(c));
                            List<AppNotification> ns = new ArrayList<>();
                            for (DataSnapshot c : s.child("notifications").getChildren())
                                ns.add(AppNotification.fromSnapshot(c));
                            DataSnapshot p = s.child("profile");
                            if (p.exists()) {
                                Prefs.saveProfile(ctx, uid, str(p, "name"), str(p, "gender"),
                                        str(p, "age"), str(p, "account"), str(p, "email"));
                            }
                            repo.replaceAll(tx, cats, bs, ns);
                        }
                    } catch (Exception e) {
                        Log.w(TAG, "pull parse error", e);
                    }
                    h.removeCallbacks(timeout);
                    if (fired.compareAndSet(false, true)) cb.done(true);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.w(TAG, "pull cancelled: " + error.getMessage());
                    h.removeCallbacks(timeout);
                    if (fired.compareAndSet(false, true)) cb.done(false);
                }
            });
        } catch (Exception e) {
            Log.w(TAG, "pull error", e);
            h.removeCallbacks(timeout);
            if (fired.compareAndSet(false, true)) cb.done(false);
        }
    }

    private static String str(DataSnapshot s, String k) {
        String v = s.child(k).getValue(String.class);
        return v == null ? "" : v;
    }
}
