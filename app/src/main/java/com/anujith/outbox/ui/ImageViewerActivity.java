package com.anujith.outbox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.anujith.outbox.R;
import com.anujith.outbox.data.Message;
import com.anujith.outbox.data.MessageDao;
import com.anujith.outbox.media.ImageStore;
import com.anujith.outbox.media.ShareHelper;

import java.io.File;
import java.util.Locale;

/**
 * Full-screen photo.
 * Read-only from the detail screen (16), or with Replace / Remove from compose (16b).
 */
public class ImageViewerActivity extends BaseActivity {

    public static final String EXTRA_PATH = "path";
    public static final String EXTRA_SOURCE = "source";
    public static final String EXTRA_EDIT_MODE = "edit_mode";
    public static final String EXTRA_MESSAGE_ID = "message_id";

    public static final String EXTRA_ACTION = "action";
    public static final String ACTION_REPLACE = "replace";
    public static final String ACTION_REMOVE = "remove";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_viewer);

        String path = getIntent().getStringExtra(EXTRA_PATH);
        String source = getIntent().getStringExtra(EXTRA_SOURCE);
        boolean editMode = getIntent().getBooleanExtra(EXTRA_EDIT_MODE, false);
        long messageId = getIntent().getLongExtra(EXTRA_MESSAGE_ID, -1);

        if (path == null) {
            finish();
            return;
        }

        ImageView image = findViewById(R.id.fullImage);
        int width = getResources().getDisplayMetrics().widthPixels;
        image.setImageBitmap(ImageStore.load(path, width * 2));

        String label = new File(path).getName().toUpperCase(Locale.ENGLISH);
        if (source != null) label += " · " + source;
        ((TextView) findViewById(R.id.imageLabel)).setText(label);

        findViewById(R.id.closeButton).setOnClickListener(v -> finish());

        View share = findViewById(R.id.shareButton);
        if (editMode || messageId <= 0) {
            share.setVisibility(View.GONE);
        } else {
            share.setOnClickListener(v -> {
                Message m = new MessageDao(this).get(messageId, session.getUserId());
                if (m != null && !ShareHelper.share(this, m)) snack(R.string.no_share_app);
            });
        }

        View editBar = findViewById(R.id.editBar);
        editBar.setVisibility(editMode ? View.VISIBLE : View.GONE);
        findViewById(R.id.replaceButton).setOnClickListener(v -> finishWith(ACTION_REPLACE));
        findViewById(R.id.removeButton).setOnClickListener(v -> finishWith(ACTION_REMOVE));
    }

    private void finishWith(String action) {
        setResult(RESULT_OK, new Intent().putExtra(EXTRA_ACTION, action));
        finish();
    }
}
