package com.pennytrack.app.ui;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pennytrack.app.R;
import com.pennytrack.app.databinding.ItemNotificationBinding;
import com.pennytrack.app.model.AppNotification;

import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {
    public interface Listener {
        void onRead(AppNotification n);
        void onDelete(AppNotification n);
    }

    private final List<AppNotification> items = new ArrayList<>();
    private final Listener listener;

    public NotificationAdapter(Listener l) {
        listener = l;
    }

    public void submit(List<AppNotification> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemNotificationBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final AppNotification n = items.get(position);
        h.b.tvNotifTitle.setText(n.title);
        h.b.tvNotifTitle.setTypeface(null, n.read ? android.graphics.Typeface.NORMAL : android.graphics.Typeface.BOLD);
        h.b.tvNotifMessage.setText(n.message);
        h.b.tvNotifTime.setText(DateUtils.getRelativeTimeSpanString(n.createdAt, System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS));
        h.b.viewUnread.setVisibility(n.read ? View.GONE : View.VISIBLE);
        h.b.btnRead.setVisibility(n.read ? View.GONE : View.VISIBLE);

        int icon;
        int tint;
        if ("ALERT".equals(n.type)) { icon = R.drawable.ic_warning; tint = R.color.red; }
        else if ("WARNING".equals(n.type)) { icon = R.drawable.ic_warning; tint = R.color.green_soft; }
        else if ("INSIGHT".equals(n.type)) { icon = R.drawable.ic_income; tint = R.color.green; }
        else { icon = R.drawable.ic_bell; tint = R.color.text_primary; }
        h.b.ivType.setImageResource(icon);
        h.b.ivType.setColorFilter(h.b.getRoot().getContext().getColor(tint));

        h.b.btnRead.setOnClickListener(v -> listener.onRead(n));
        h.b.btnDelete.setOnClickListener(v -> listener.onDelete(n));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemNotificationBinding b;
        VH(ItemNotificationBinding b) { super(b.getRoot()); this.b = b; }
    }
}
