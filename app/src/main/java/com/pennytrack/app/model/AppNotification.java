package com.pennytrack.app.model;

import com.google.firebase.database.DataSnapshot;

import java.util.HashMap;
import java.util.Map;

public class AppNotification {
    public String id;
    public String title;
    public String message;
    public String type; // ALERT, WARNING, REMINDER, INSIGHT
    public long createdAt;
    public boolean read;
    public boolean deleted;

    public Map<String, Object> toMap() {
        Map<String, Object> m = new HashMap<>();
        m.put("title", title);
        m.put("message", message);
        m.put("type", type);
        m.put("createdAt", createdAt);
        m.put("read", read);
        m.put("deleted", deleted);
        return m;
    }

    public static AppNotification fromSnapshot(DataSnapshot s) {
        AppNotification n = new AppNotification();
        n.id = s.getKey();
        n.title = Snap.str(s, "title");
        n.message = Snap.str(s, "message");
        n.type = Snap.str(s, "type");
        n.createdAt = Snap.lng(s, "createdAt");
        n.read = Snap.bool(s, "read");
        n.deleted = Snap.bool(s, "deleted");
        return n;
    }
}
