package com.anujith.outbox.data;

import static com.anujith.outbox.data.DbHelper.*;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.anujith.outbox.util.TextUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * All SQL for the messages table.
 * Every query is scoped by user_id so one account never sees another's messages.
 */
public class MessageDao {

    private static final String ORDER = M_UPDATED + " DESC";

    private final DbHelper helper;

    public MessageDao(Context context) {
        helper = DbHelper.get(context);
    }

    public long insert(Message m) {
        long now = System.currentTimeMillis();
        m.createdAt = now;
        m.updatedAt = now;
        m.id = helper.getWritableDatabase().insertOrThrow(T_MESSAGES, null, toValues(m));
        return m.id;
    }

    /** Saves edits. Editing a published message moves it back to the outbox. */
    public void update(Message m) {
        m.updatedAt = System.currentTimeMillis();
        m.status = Message.STATUS_OUTBOX;
        helper.getWritableDatabase().update(T_MESSAGES, toValues(m),
                M_ID + " = ? AND " + M_USER + " = ?", args(m.id, m.userId));
    }

    /** Called after a successful Blogger upload. */
    public void markPublished(long id, long userId, String postId, String url) {
        ContentValues v = new ContentValues();
        v.put(M_STATUS, Message.STATUS_PUBLISHED);
        v.put(M_REMOTE_ID, postId);
        v.put(M_REMOTE_URL, url);
        v.put(M_PUBLISHED, System.currentTimeMillis());
        helper.getWritableDatabase().update(T_MESSAGES, v,
                M_ID + " = ? AND " + M_USER + " = ?", args(id, userId));
    }

    public Message get(long id, long userId) {
        List<Message> list = query(M_ID + " = ? AND " + M_USER + " = ?", args(id, userId));
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Message> getAll(long userId) {
        return query(M_USER + " = ?", args(userId));
    }

    public List<Message> getByIds(long userId, Collection<Long> ids) {
        if (ids.isEmpty()) return new ArrayList<>();
        return query(M_USER + " = ? AND " + M_ID + " IN (" + placeholders(ids.size()) + ")",
                withUser(userId, ids));
    }

    /** Case-insensitive search in title OR body. */
    public List<Message> search(long userId, String text) {
        String pattern = "%" + TextUtil.escapeLike(text.trim()) + "%";
        return query(M_USER + " = ? AND (" + M_TITLE + " LIKE ? ESCAPE '\\' OR "
                + M_BODY + " LIKE ? ESCAPE '\\')", new String[]{String.valueOf(userId), pattern, pattern});
    }

    public int delete(long id, long userId) {
        return helper.getWritableDatabase().delete(T_MESSAGES,
                M_ID + " = ? AND " + M_USER + " = ?", args(id, userId));
    }

    /** Deletes a group of messages in one transaction. */
    public int deleteMany(long userId, Collection<Long> ids) {
        if (ids.isEmpty()) return 0;
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            int count = db.delete(T_MESSAGES,
                    M_USER + " = ? AND " + M_ID + " IN (" + placeholders(ids.size()) + ")",
                    withUser(userId, ids));
            db.setTransactionSuccessful();
            return count;
        } finally {
            db.endTransaction();
        }
    }

    public int countByStatus(long userId, String status) {
        return (int) DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), T_MESSAGES,
                M_USER + " = ? AND " + M_STATUS + " = ?", new String[]{String.valueOf(userId), status});
    }

    public int countAll(long userId) {
        return (int) DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), T_MESSAGES,
                M_USER + " = ?", args(userId));
    }

    public int countWithImages(long userId) {
        return (int) DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), T_MESSAGES,
                M_USER + " = ? AND " + M_IMAGE + " IS NOT NULL", args(userId));
    }

    // ---- helpers ----

    private List<Message> query(String where, String[] whereArgs) {
        List<Message> list = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().query(T_MESSAGES, null, where, whereArgs,
                null, null, ORDER)) {
            while (c.moveToNext()) {
                list.add(fromCursor(c));
            }
        }
        return list;
    }

    private static Message fromCursor(Cursor c) {
        Message m = new Message();
        m.id = c.getLong(c.getColumnIndexOrThrow(M_ID));
        m.userId = c.getLong(c.getColumnIndexOrThrow(M_USER));
        m.title = c.getString(c.getColumnIndexOrThrow(M_TITLE));
        m.body = c.getString(c.getColumnIndexOrThrow(M_BODY));
        m.imagePath = c.getString(c.getColumnIndexOrThrow(M_IMAGE));
        m.imageSource = c.getString(c.getColumnIndexOrThrow(M_IMAGE_SOURCE));
        m.status = c.getString(c.getColumnIndexOrThrow(M_STATUS));
        m.remotePostId = c.getString(c.getColumnIndexOrThrow(M_REMOTE_ID));
        m.remoteUrl = c.getString(c.getColumnIndexOrThrow(M_REMOTE_URL));
        m.createdAt = c.getLong(c.getColumnIndexOrThrow(M_CREATED));
        m.updatedAt = c.getLong(c.getColumnIndexOrThrow(M_UPDATED));
        int published = c.getColumnIndexOrThrow(M_PUBLISHED);
        m.publishedAt = c.isNull(published) ? null : c.getLong(published);
        return m;
    }

    private static ContentValues toValues(Message m) {
        ContentValues v = new ContentValues();
        v.put(M_USER, m.userId);
        v.put(M_TITLE, m.title == null ? "" : m.title.trim());
        v.put(M_BODY, m.body == null ? "" : m.body.trim());
        v.put(M_IMAGE, m.imagePath);
        v.put(M_IMAGE_SOURCE, m.imageSource);
        v.put(M_STATUS, m.status);
        v.put(M_CREATED, m.createdAt);
        v.put(M_UPDATED, m.updatedAt);
        return v;
    }

    private static String[] args(long... values) {
        String[] out = new String[values.length];
        for (int i = 0; i < values.length; i++) out[i] = String.valueOf(values[i]);
        return out;
    }

    private static String[] withUser(long userId, Collection<Long> ids) {
        String[] out = new String[ids.size() + 1];
        out[0] = String.valueOf(userId);
        int i = 1;
        for (Long id : ids) out[i++] = String.valueOf(id);
        return out;
    }

    private static String placeholders(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) sb.append(i == 0 ? "?" : ",?");
        return sb.toString();
    }
}
