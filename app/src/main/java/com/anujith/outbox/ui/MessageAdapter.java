package com.anujith.outbox.ui;

import android.graphics.Bitmap;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.BackgroundColorSpan;
import android.text.style.UnderlineSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.anujith.outbox.R;
import com.anujith.outbox.data.Message;
import com.anujith.outbox.media.ImageStore;
import com.anujith.outbox.util.TextUtil;
import com.anujith.outbox.util.TimeUtil;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * RecyclerView adapter for message cards.
 * Used by the main list (with multi-select) and the search screen (with highlighting).
 */
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.Holder> {

    public interface Listener {
        void onMessageClick(Message message);

        void onMessageLongClick(Message message);
    }

    private final List<Message> items = new ArrayList<>();
    private final Set<Long> selected = new LinkedHashSet<>();
    private final Listener listener;
    private boolean selectionMode;
    private String highlight;

    public MessageAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Message> messages) {
        items.clear();
        items.addAll(messages);
        // drop selections for messages that no longer exist
        Set<Long> ids = new LinkedHashSet<>();
        for (Message m : messages) ids.add(m.id);
        selected.retainAll(ids);
        notifyDataSetChanged();
    }

    public void setHighlight(String query) {
        highlight = query == null || query.trim().isEmpty() ? null : query.trim();
    }

    // ---- selection ----

    public void setSelectionMode(boolean on) {
        selectionMode = on;
        if (!on) selected.clear();
        notifyDataSetChanged();
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public void toggle(long id) {
        if (!selected.remove(id)) selected.add(id);
        notifyDataSetChanged();
    }

    public void selectAll(boolean all) {
        selected.clear();
        if (all) {
            for (Message m : items) selected.add(m.id);
        }
        notifyDataSetChanged();
    }

    public Set<Long> getSelected() {
        return new LinkedHashSet<>(selected);
    }

    public Message findById(long id) {
        for (Message m : items) {
            if (m.id == id) return m;
        }
        return null;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Message m = items.get(position);
        boolean isChecked = selected.contains(m.id);

        h.title.setText(highlighted(m.displayTitle(), h));
        String excerpt = highlight == null ? TextUtil.oneLine(m.body) : TextUtil.snippet(m.body, highlight, 28);
        h.excerpt.setText(highlighted(excerpt, h));
        h.excerpt.setVisibility(selectionMode || excerpt.isEmpty() ? View.GONE : View.VISIBLE);

        boolean published = m.isPublished();
        h.stripe.setBackgroundResource(published ? R.drawable.stripe_published : R.drawable.stripe_outbox);
        h.status.setText(published ? R.string.status_published : R.string.status_outbox);
        h.status.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                published ? R.color.seal_hi : R.color.brass));
        long when = published && m.publishedAt != null ? m.publishedAt : m.updatedAt;
        h.time.setText("·  " + TimeUtil.relative(when));

        // thumbnail (hidden while selecting, like frame 14)
        if (m.hasImage() && !selectionMode) {
            int px = (int) (60 * h.itemView.getResources().getDisplayMetrics().density);
            Bitmap thumb = ImageStore.thumbnail(m.imagePath, px * 2);
            h.thumb.setImageBitmap(thumb);
            h.thumb.setVisibility(thumb == null ? View.GONE : View.VISIBLE);
        } else {
            h.thumb.setVisibility(View.GONE);
        }

        h.check.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
        h.check.setBackgroundResource(isChecked ? R.drawable.bg_check_on : R.drawable.bg_check_off);
        h.check.setImageResource(isChecked ? R.drawable.ic_check : 0);
        h.itemView.setBackgroundResource(isChecked ? R.drawable.bg_card_selected : R.drawable.bg_card);

        h.itemView.setOnClickListener(v -> listener.onMessageClick(m));
        h.itemView.setOnLongClickListener(v -> {
            listener.onMessageLongClick(m);
            return true;
        });
    }

    /** Marks every match of the search text inside the given string. */
    private CharSequence highlighted(String text, Holder h) {
        if (highlight == null || text.isEmpty()) return text;
        SpannableString span = new SpannableString(text);
        String lower = text.toLowerCase(Locale.ROOT);
        String q = highlight.toLowerCase(Locale.ROOT);
        int color = ContextCompat.getColor(h.itemView.getContext(), R.color.highlight);
        int from = lower.indexOf(q);
        while (from >= 0) {
            span.setSpan(new BackgroundColorSpan(color), from, from + q.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            span.setSpan(new UnderlineSpan(), from, from + q.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            from = lower.indexOf(q, from + q.length());
        }
        return span;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final View stripe;
        final ImageView check, thumb;
        final TextView title, excerpt, status, time;

        Holder(View v) {
            super(v);
            stripe = v.findViewById(R.id.stripe);
            check = v.findViewById(R.id.check);
            thumb = v.findViewById(R.id.thumb);
            title = v.findViewById(R.id.title);
            excerpt = v.findViewById(R.id.excerpt);
            status = v.findViewById(R.id.status);
            time = v.findViewById(R.id.time);
        }
    }
}
