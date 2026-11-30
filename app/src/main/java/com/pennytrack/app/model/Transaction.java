package com.pennytrack.app.model;

import com.google.firebase.database.DataSnapshot;

import java.util.HashMap;
import java.util.Map;

public class Transaction {
    public static final String DEBIT = "DEBIT";
    public static final String CREDIT = "CREDIT";

    public String id;
    public String type;
    public double amount;
    public String account;
    public String category;
    public String description;
    public long date;
    public long createdAt;

    public boolean isDebit() {
        return DEBIT.equals(type);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("type", type);
        m.put("amount", amount);
        m.put("account", account == null ? "" : account);
        m.put("category", category);
        m.put("description", description == null ? "" : description);
        m.put("date", date);
        m.put("createdAt", createdAt);
        return m;
    }

    public static Transaction fromSnapshot(DataSnapshot s) {
        Transaction t = new Transaction();
        t.id = s.getKey();
        t.type = Snap.str(s, "type");
        t.amount = Snap.dbl(s, "amount");
        t.account = Snap.str(s, "account");
        t.category = Snap.str(s, "category");
        t.description = Snap.str(s, "description");
        t.date = Snap.lng(s, "date");
        t.createdAt = Snap.lng(s, "createdAt");
        return t;
    }
}
