package com.anujith.outbox.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.anujith.outbox.R;
import com.anujith.outbox.data.Message;
import com.anujith.outbox.data.MessageDao;
import com.anujith.outbox.media.ImageStore;
import com.anujith.outbox.media.ShareHelper;
import com.anujith.outbox.util.TimeUtil;

import java.util.Collections;

/**
 * Reading view for one message.
 * Published (10): Share / Edit / Open online / Delete.
 * Outbox (10b):   Share / Edit / Upload / Delete.
 */
public class DetailActivity extends BaseActivity {

    public static final String EXTRA_ID = "message_id";

    private MessageDao messageDao;
    private Message message;
    private long messageId;
    private UploadFlow uploadFlow;

    private View heroBox, topSpace;
    private ImageView heroImage, uploadIcon;
    private TextView title, body, metaLine, metaLink, uploadLabel;

    private final ActivityResultLauncher<Intent> editLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> showSnackFrom(result.getData()));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSignIn()) return;
        setContentView(R.layout.activity_detail);
        messageDao = new MessageDao(this);
        messageId = getIntent().getLongExtra(EXTRA_ID, -1);
        uploadFlow = new UploadFlow(this, this::bind);

        heroBox = findViewById(R.id.heroBox);
        topSpace = findViewById(R.id.topSpace);
        heroImage = findViewById(R.id.heroImage);
        uploadIcon = findViewById(R.id.uploadIcon);
        title = findViewById(R.id.title);
        body = findViewById(R.id.body);
        metaLine = findViewById(R.id.metaLine);
        metaLink = findViewById(R.id.metaLink);
        uploadLabel = findViewById(R.id.uploadLabel);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.shareAction).setOnClickListener(v -> {
            if (!ShareHelper.share(this, message)) snack(R.string.no_share_app);
        });
        findViewById(R.id.editAction).setOnClickListener(v -> {
            Intent intent = new Intent(this, ComposeActivity.class);
            intent.putExtra(ComposeActivity.EXTRA_ID, message.id);
            editLauncher.launch(intent);
        });
        findViewById(R.id.uploadAction).setOnClickListener(v -> {
            if (message.isPublished()) openOnline();
            else uploadFlow.start(Collections.singletonList(message.id));
        });
        findViewById(R.id.deleteAction).setOnClickListener(v -> confirmDelete());
        heroImage.setOnClickListener(v -> openViewer());
        metaLink.setOnClickListener(v -> {
            if (message.isPublished()) openOnline();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (messageDao != null) bind();
    }

    private void bind() {
        message = messageDao.get(messageId, session.getUserId());
        if (message == null) {
            finish();
            return;
        }

        title.setText(message.displayTitle());
        body.setText(message.body);

        // hero photo at the top, or just space for the back button
        if (message.hasImage()) {
            int width = getResources().getDisplayMetrics().widthPixels;
            heroImage.setImageBitmap(ImageStore.load(message.imagePath, width));
            heroBox.setVisibility(View.VISIBLE);
            topSpace.setVisibility(View.GONE);
        } else {
            heroBox.setVisibility(View.GONE);
            topSpace.setVisibility(View.VISIBLE);
        }

        if (message.isPublished()) {
            long when = message.publishedAt != null ? message.publishedAt : message.updatedAt;
            metaLine.setText(getString(R.string.meta_published, TimeUtil.full(when)));
            metaLink.setText(R.string.view_on_blogger);
            metaLink.setTextColor(ContextCompat.getColor(this, R.color.brass));
            uploadIcon.setImageResource(R.drawable.ic_open);
            tint(uploadIcon, R.color.paper_dim);
            uploadLabel.setText(R.string.open_online);
            uploadLabel.setTextColor(ContextCompat.getColor(this, R.color.paper_dim));
        } else {
            metaLine.setText(getString(R.string.meta_saved, TimeUtil.shortDate(message.updatedAt)));
            // edited after publishing: the old version is still online
            metaLink.setText(message.remotePostId != null ? R.string.changes_not_uploaded : R.string.not_uploaded);
            metaLink.setTextColor(ContextCompat.getColor(this, R.color.paper_mute));
            uploadIcon.setImageResource(R.drawable.ic_upload);
            tint(uploadIcon, R.color.seal_hi);
            uploadLabel.setText(R.string.upload);
            uploadLabel.setTextColor(ContextCompat.getColor(this, R.color.seal_hi));
        }
    }

    private void tint(ImageView icon, int colorRes) {
        ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(ContextCompat.getColor(this, colorRes)));
    }

    private void openOnline() {
        if (message.remoteUrl == null) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(message.remoteUrl)));
        } catch (ActivityNotFoundException e) {
            snack(message.remoteUrl);
        }
    }

    private void openViewer() {
        Intent intent = new Intent(this, ImageViewerActivity.class);
        intent.putExtra(ImageViewerActivity.EXTRA_PATH, message.imagePath);
        intent.putExtra(ImageViewerActivity.EXTRA_SOURCE, message.imageSource);
        intent.putExtra(ImageViewerActivity.EXTRA_MESSAGE_ID, message.id);
        startActivity(intent);
    }

    private void confirmDelete() {
        Dialogs.confirm(this, R.drawable.ic_delete,
                getString(R.string.delete_one_title), getString(R.string.delete_one_body),
                getString(R.string.delete), () -> {
                    messageDao.delete(message.id, session.getUserId());
                    ImageStore.delete(message.imagePath);
                    setResult(RESULT_OK, new Intent().putExtra(EXTRA_SNACK, getString(R.string.snack_deleted_one)));
                    finish();
                });
    }
}
