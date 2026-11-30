package com.pennytrack.app.model;

import com.google.firebase.database.DataSnapshot;

import java.util.HashMap;
import java.util.Map;

public class Budget {
    public String id;
    public String category;
    public double amount;
    public int month; // 1-12
    public int year;

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("category", category);
        m.put("amount", amount);
        m.put("month", month);
        m.put("year", year);
        return m;
    }

    public static Budget fromSnapshot(DataSnapshot s) {
        Budget b = new Budget();
        b.id = s.getKey();
        b.category = Snap.str(s, "category");
        b.amount = Snap.dbl(s, "amount");
        b.month = (int) Snap.lng(s, "month");
        b.year = (int) Snap.lng(s, "year");
        return b;
    }
}
