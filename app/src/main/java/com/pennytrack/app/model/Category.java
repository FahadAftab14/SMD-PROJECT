package com.pennytrack.app.model;

import com.google.firebase.database.DataSnapshot;

import java.util.HashMap;
import java.util.Map;

public class Category {
    public static final String EXPENSE = "EXPENSE";
    public static final String INCOME = "INCOME";

    public String id;
    public String name;
    public String icon;
    public String type;
    public double budget;

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("icon", icon);
        m.put("type", type);
        m.put("budget", budget);
        return m;
    }

    public static Category fromSnapshot(DataSnapshot s) {
        Category c = new Category();
        c.id = s.getKey();
        c.name = Snap.str(s, "name");
        c.icon = Snap.str(s, "icon");
        c.type = Snap.str(s, "type");
        c.budget = Snap.dbl(s, "budget");
        return c;
    }
}
