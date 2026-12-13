package com.anujith.outbox.upload;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.anujith.outbox.data.Message;
import com.anujith.outbox.data.MessageDao;
import com.anujith.outbox.media.ImageStore;
import com.anujith.outbox.util.AppExecutors;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Uploads messages to Blogger one by one on a background thread.
 * Each success is written straight back to SQLite (status PUBLISHED),
 * so a failure half way never loses what was already sent.
 */
public class UploadManager {

    public interface Listener {
        void onProgress(int current, int total);

        void onFinished(int uploaded, List<Message> failed, String error, String lastUrl);
    }

    private static final int IMAGE_SIDE = 1000;
    private static final int IMAGE_QUALITY = 75;

    private final Context context;
    private final MessageDao dao;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicBoolean stopRequested = new AtomicBoolean(false);

    public UploadManager(Context context) {
        this.context = context.getApplicationContext();
        this.dao = new MessageDao(context);
    }

    /** "Stop after this one" - lets the current request finish, skips the rest. */
    public void stop() {
        stopRequested.set(true);
    }

    public void upload(String token, String blogId, List<Message> messages, Listener listener) {
        stopRequested.set(false);
        AppExecutors.IO.execute(() -> {
            BloggerClient client = new BloggerClient(token);
            List<Message> failed = new ArrayList<>();
            String error = null;
            String lastUrl = null;
            int uploaded = 0;

            for (int i = 0; i < messages.size(); i++) {
                Message m = messages.get(i);
                if (stopRequested.get()) {
                    failed.add(m);
                    continue;
                }
                final int current = i + 1;
                main.post(() -> listener.onProgress(current, messages.size()));
                try {
                    BloggerClient.Post post = send(client, blogId, m);
                    dao.markPublished(m.id, m.userId, post.id, post.url);
                    lastUrl = post.url;
                    uploaded++;
                } catch (IOException e) {
                    failed.add(m);
                    error = explain(e);
                }
            }

            final int done = uploaded;
            final String err = error;
            final String url = lastUrl;
            main.post(() -> listener.onFinished(done, failed, err, url));
        });
    }

    private BloggerClient.Post send(BloggerClient client, String blogId, Message m) throws IOException {
        String image = m.hasImage() ? ImageStore.encodeForUpload(m.imagePath, IMAGE_SIDE, IMAGE_QUALITY) : null;
        String html = PostHtml.build(m.displayTitle(), m.body, image);

        if (m.remotePostId != null) {
            try {
                // uploaded before and then edited: update the same post
                return client.updatePost(blogId, m.remotePostId, m.displayTitle(), html);
            } catch (BloggerClient.BloggerException e) {
                if (e.code != 404) throw e;
                // post was deleted on Blogger, so publish it again as new
            }
        }
        return client.insertPost(blogId, m.displayTitle(), html);
    }

    public static String explain(IOException e) {
        if (e instanceof UnknownHostException || e instanceof SocketTimeoutException) {
            return "no connection";
        }
        if (e instanceof BloggerClient.BloggerException) {
            int code = ((BloggerClient.BloggerException) e).code;
            if (code == 401) return "Google sign-in expired, try again";
            if (code == 403) return "Blogger refused the request (" + e.getMessage() + ")";
            if (code == 413) return "the photo is too large for Blogger";
            return "Blogger error " + code + ": " + e.getMessage();
        }
        return e.getMessage() == null ? "upload failed" : e.getMessage();
    }
}
