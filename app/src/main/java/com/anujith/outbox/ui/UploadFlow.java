package com.anujith.outbox.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.anujith.outbox.R;
import com.anujith.outbox.data.Message;
import com.anujith.outbox.data.MessageDao;
import com.anujith.outbox.upload.BlogPrefs;
import com.anujith.outbox.upload.BloggerAuth;
import com.anujith.outbox.upload.BloggerClient;
import com.anujith.outbox.upload.UploadManager;
import com.anujith.outbox.util.AppExecutors;
import com.anujith.outbox.util.NetworkUtil;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * All the upload screens in one place:
 * 18 upload sheet, 18b not connected, 18c offline, 25 choose blog,
 * 19 progress, 20 success snackbar, 24 failure dialog.
 * Create it in onCreate - BloggerAuth registers an activity result launcher.
 */
public class UploadFlow {

    public interface Listener {
        void onUploadFinished();
    }

    private final BaseActivity activity;
    private final Listener listener;
    private final BloggerAuth auth;
    private final UploadManager manager;
    private final MessageDao dao;

    public UploadFlow(BaseActivity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
        this.auth = new BloggerAuth(activity);
        this.manager = new UploadManager(activity);
        this.dao = new MessageDao(activity);
    }

    private BlogPrefs prefs() {
        return new BlogPrefs(activity, activity.session.getUserId());
    }

    // ---- 18 / 18b / 18c ----

    public void start(Collection<Long> ids) {
        List<Message> messages = dao.getByIds(activity.session.getUserId(), ids);
        if (messages.isEmpty()) return;

        BottomSheetDialog sheet = new BottomSheetDialog(activity);
        sheet.setContentView(R.layout.sheet_upload);
        View banner = sheet.findViewById(R.id.offlineBanner);
        TextView title = sheet.findViewById(R.id.uploadTitle);
        TextView sub = sheet.findViewById(R.id.uploadSub);
        TextView status = sheet.findViewById(R.id.blogStatus);
        View radio = sheet.findViewById(R.id.blogRadio);
        View required = sheet.findViewById(R.id.blogRequired);
        MaterialButton button = sheet.findViewById(R.id.uploadButton);
        TextView note = sheet.findViewById(R.id.uploadNote);

        BlogPrefs prefs = prefs();
        boolean online = NetworkUtil.isOnline(activity);
        String count = activity.getResources().getQuantityString(R.plurals.upload_title, messages.size(), messages.size());

        if (!prefs.isConnected()) {
            // 18b: link a Blogger account first
            title.setText(R.string.connect_title);
            sub.setText(R.string.connect_sub);
            status.setText(R.string.not_connected);
            radio.setVisibility(View.GONE);
            required.setVisibility(View.VISIBLE);
            button.setText(R.string.connect_blogger);
            button.setIconResource(R.drawable.ic_globe);
            note.setText(R.string.connect_note);
            button.setEnabled(online);
            banner.setVisibility(online ? View.GONE : View.VISIBLE);
            button.setOnClickListener(v -> {
                sheet.dismiss();
                connect(() -> start(ids));
            });
        } else {
            title.setText(count);
            status.setText(activity.getString(R.string.blog_connected, prefs.displayUrl()));
            button.setText(R.string.upload_now);
            button.setIconResource(R.drawable.ic_upload);
            if (online) {
                sub.setText(R.string.upload_sub);
                note.setText(R.string.upload_note_ready);
            } else {
                // 18c: nothing can go out right now
                banner.setVisibility(View.VISIBLE);
                sub.setText(R.string.offline_upload_sub);
                note.setText(R.string.offline_note);
                button.setEnabled(false);
            }
            button.setOnClickListener(v -> {
                sheet.dismiss();
                upload(messages);
            });
        }
        sheet.show();
    }

    // ---- connect + 25 choose blog ----

    /** Google sign-in, then pick which blog to post to. */
    public void connect(Runnable onConnected) {
        auth.getToken(new BloggerAuth.Callback() {
            @Override
            public void onToken(String token) {
                AppExecutors.IO.execute(() -> {
                    try {
                        List<BloggerClient.Blog> blogs = new BloggerClient(token).listBlogs();
                        activity.runOnUiThread(() -> onBlogsLoaded(blogs, onConnected));
                    } catch (IOException e) {
                        activity.runOnUiThread(() -> activity.snack(UploadManager.explain(e)));
                    }
                });
            }

            @Override
            public void onError(String message) {
                activity.snack(message);
            }
        });
    }

    private void onBlogsLoaded(List<BloggerClient.Blog> blogs, Runnable onConnected) {
        if (blogs.isEmpty()) {
            activity.snack(R.string.snack_no_blog);
            return;
        }
        if (blogs.size() == 1) {
            saveBlog(blogs.get(0), onConnected);
            return;
        }

        BottomSheetDialog sheet = new BottomSheetDialog(activity);
        sheet.setContentView(R.layout.sheet_choose_blog);
        RadioGroup group = sheet.findViewById(R.id.blogGroup);
        for (int i = 0; i < blogs.size(); i++) {
            BloggerClient.Blog blog = blogs.get(i);
            RadioButton rb = new RadioButton(activity);
            rb.setId(View.generateViewId());
            rb.setTag(i);
            rb.setText(blog.name + "\n" + blog.url.replaceFirst("^https?://", ""));
            rb.setTextColor(activity.getColor(R.color.paper));
            rb.setPadding(16, 24, 16, 24);
            group.addView(rb);
            if (i == 0) rb.setChecked(true);
        }
        sheet.findViewById(R.id.useBlogButton).setOnClickListener(v -> {
            View checked = group.findViewById(group.getCheckedRadioButtonId());
            int index = checked == null ? 0 : (int) checked.getTag();
            sheet.dismiss();
            saveBlog(blogs.get(index), onConnected);
        });
        sheet.show();
    }

    private void saveBlog(BloggerClient.Blog blog, Runnable onConnected) {
        prefs().save(blog);
        activity.snack(R.string.snack_blogger_connected);
        if (onConnected != null) onConnected.run();
    }

    // ---- 19 progress ----

    private void upload(List<Message> messages) {
        auth.getToken(new BloggerAuth.Callback() {
            @Override
            public void onToken(String token) {
                runUpload(token, messages);
            }

            @Override
            public void onError(String message) {
                activity.snack(message);
            }
        });
    }

    private void runUpload(String token, List<Message> messages) {
        View view = activity.getLayoutInflater().inflate(R.layout.dialog_uploading, null);
        TextView progressText = view.findViewById(R.id.progressText);
        LinearProgressIndicator bar = view.findViewById(R.id.progressBar);
        TextView stop = view.findViewById(R.id.stopButton);
        AlertDialog dialog = Dialogs.show(activity, view, false);

        stop.setOnClickListener(v -> {
            manager.stop();
            stop.setEnabled(false);
            stop.setAlpha(0.4f);
        });

        manager.upload(token, prefs().getBlogId(), messages, new UploadManager.Listener() {
            @Override
            public void onProgress(int current, int total) {
                progressText.setText(activity.getString(R.string.uploading_progress, current, total));
                bar.setIndeterminate(false);
                bar.setMax(total);
                bar.setProgressCompat(current - 1, true);
            }

            @Override
            public void onFinished(int uploaded, List<Message> failed, String error, String lastUrl) {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                dialog.dismiss();
                listener.onUploadFinished();
                showResult(uploaded, messages.size(), failed, error, lastUrl);
            }
        });
    }

    // ---- 20 success / 24 failure ----

    private void showResult(int uploaded, int total, List<Message> failed, String error, String lastUrl) {
        if (failed.isEmpty()) {
            String text = activity.getResources().getQuantityString(R.plurals.snack_uploaded, uploaded, uploaded);
            // one message: open that post; several: open the blog
            String url = uploaded == 1 && lastUrl != null ? lastUrl : prefs().getBlogUrl();
            Snackbar.make(activity.rootView(), text, Snackbar.LENGTH_LONG)
                    .setAction(R.string.view, v -> openUrl(url))
                    .show();
            return;
        }
        if (error == null) {
            // user pressed "Stop after this one"
            activity.snack(activity.getString(R.string.snack_stopped, uploaded, failed.size()));
            return;
        }
        String body = failed.size() == 1
                ? activity.getString(R.string.failed_one, failed.get(0).displayTitle(), error)
                : activity.getString(R.string.failed_many, failed.size(), error);
        List<Message> retry = new ArrayList<>(failed);
        Dialogs.confirm(activity, R.drawable.ic_alert,
                activity.getString(R.string.failed_title, uploaded, total), body,
                activity.getString(R.string.retry), activity.getString(R.string.close),
                () -> upload(retry));
    }

    private void openUrl(String url) {
        if (url == null || url.isEmpty()) return;
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            activity.snack(url);
        }
    }
}
