package com.pennytrack.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.ActivityNotificationsBinding;
import com.pennytrack.app.model.AppNotification;

import java.util.List;

public class NotificationsActivity extends AppCompatActivity {
    private ActivityNotificationsBinding b;
    private Repo repo;
    private NotificationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        repo = Repo.get(this);

        adapter = new NotificationAdapter(new NotificationAdapter.Listener() {
            @Override public void onRead(AppNotification n) { repo.markRead(n); }
            @Override public void onDelete(AppNotification n) { repo.deleteNotification(n); }
        });
        b.rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        b.rvNotifications.setAdapter(adapter);
        b.btnBack.setOnClickListener(v -> finish());
        b.btnMarkAll.setOnClickListener(v -> repo.markAllRead());

        repo.changes.observe(this, v -> refresh());
    }

    private void refresh() {
        List<AppNotification> list = repo.getNotifications();
        adapter.submit(list);
        b.tvEmptyNotif.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
