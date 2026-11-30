package com.pennytrack.app.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public final class Prefs {
    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("pennytrack_prefs", Context.MODE_PRIVATE);
    }

    private static String uid() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        return u == null ? "guest" : u.getUid();
    }

    public static void saveProfile(Context c, String uid, String name, String gender,
                                   String age, String account, String email) {
        sp(c).edit()
                .putString(uid + "_name", name)
                .putString(uid + "_gender", gender)
                .putString(uid + "_age", age)
                .putString(uid + "_account", account)
                .putString(uid + "_email", email)
                .apply();
    }

    public static String account(Context c) {
        String a = sp(c).getString(uid() + "_account", "");
        return a == null || a.isEmpty() ? "Main Account" : a;
    }

    public static String name(Context c) {
        String n = sp(c).getString(uid() + "_name", "");
        return n == null || n.trim().isEmpty() ? "Fahad and Dureesha" : n.trim();
    }
}