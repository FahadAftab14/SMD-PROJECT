package com.pennytrack.app.model;

import com.google.firebase.database.DataSnapshot;

/** Small helpers to read typed values out of a Firebase snapshot. */
public final class Snap {
    private Snap() {}

    public static String str(DataSnapshot s, String k) {
        String v = s.child(k).getValue(String.class);
        return v == null ? "" : v;
    }

    public static double dbl(DataSnapshot s, String k) {
        Double v = s.child(k).getValue(Double.class);
        return v == null ? 0 : v;
    }

    public static long lng(DataSnapshot s, String k) {
        Long v = s.child(k).getValue(Long.class);
        return v == null ? 0 : v;
    }

    public static boolean bool(DataSnapshot s, String k) {
        Boolean v = s.child(k).getValue(Boolean.class);
        return v != null && v;
    }
}
