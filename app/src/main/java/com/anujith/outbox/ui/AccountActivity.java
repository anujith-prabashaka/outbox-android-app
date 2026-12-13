package com.anujith.outbox.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.anujith.outbox.R;
import com.anujith.outbox.auth.SessionManager;
import com.anujith.outbox.data.DbHelper;
import com.anujith.outbox.data.MessageDao;
import com.anujith.outbox.data.User;
import com.anujith.outbox.data.UserDao;
import com.anujith.outbox.media.ImageStore;
import com.anujith.outbox.upload.BlogPrefs;

import java.util.Locale;

/** Account (21): profile, Blogger link, local storage, change password, sign out. */
public class AccountActivity extends BaseActivity {

    private UploadFlow uploadFlow;

    private final ActivityResultLauncher<Intent> passwordLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> showSnackFrom(result.getData()));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSignIn()) return;
        setContentView(R.layout.activity_account);

        ((TextView) findViewById(R.id.barTitle)).setText(R.string.account);
        findViewById(R.id.barBack).setOnClickListener(v -> finish());

        User user = new UserDao(this).findById(session.getUserId());
        if (user == null) {
            session.signOut();
            requireSignIn();
            return;
        }
        ((TextView) findViewById(R.id.avatar)).setText(user.name.substring(0, 1).toUpperCase(Locale.ROOT));
        ((TextView) findViewById(R.id.nameText)).setText(user.name);
        ((TextView) findViewById(R.id.emailText)).setText(user.email);

        uploadFlow = new UploadFlow(this, () -> {
        });
        findViewById(R.id.bloggerRow).setOnClickListener(v -> onBloggerRow());
        findViewById(R.id.changePasswordRow).setOnClickListener(v ->
                passwordLauncher.launch(new Intent(this, ChangePasswordActivity.class)));
        findViewById(R.id.signOutRow).setOnClickListener(v -> confirmSignOut(this, session));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!session.isSignedIn()) return;
        MessageDao dao = new MessageDao(this);
        long userId = session.getUserId();
        String size = ImageStore.readableSize(ImageStore.storageUsed(this, DbHelper.DB_NAME));
        ((TextView) findViewById(R.id.storageText)).setText(getString(R.string.storage_line,
                dao.countAll(userId), dao.countWithImages(userId), size));
        showBlogger();
    }

    // 21 when linked, 21b when not
    private void showBlogger() {
        BlogPrefs prefs = new BlogPrefs(this, session.getUserId());
        TextView status = findViewById(R.id.bloggerStatus);
        TextView action = findViewById(R.id.bloggerAction);
        if (prefs.isConnected()) {
            status.setText(getString(R.string.blog_connected, prefs.displayUrl()));
            action.setText(R.string.unlink);
            action.setTextColor(ContextCompat.getColor(this, R.color.seal_hi));
        } else {
            status.setText(R.string.not_connected);
            action.setText(R.string.connect);
            action.setTextColor(ContextCompat.getColor(this, R.color.brass));
        }
    }

    private void onBloggerRow() {
        BlogPrefs prefs = new BlogPrefs(this, session.getUserId());
        if (!prefs.isConnected()) {
            uploadFlow.connect(this::showBlogger);
            return;
        }
        Dialogs.confirm(this, R.drawable.ic_globe, getString(R.string.unlink_title),
                getString(R.string.unlink_body), getString(R.string.unlink), () -> {
                    prefs.unlink();
                    showBlogger();
                    snack(R.string.snack_blogger_unlinked);
                });
    }

    /** Sign-out confirm (27), also used from the list's overflow menu. */
    static void confirmSignOut(Activity activity, SessionManager session) {
        Dialogs.confirm(activity, R.drawable.ic_logout,
                activity.getString(R.string.sign_out_title), activity.getString(R.string.sign_out_body),
                activity.getString(R.string.menu_sign_out), () -> {
                    session.signOut();
                    Intent intent = new Intent(activity, SignInActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    activity.startActivity(intent);
                });
    }
}
