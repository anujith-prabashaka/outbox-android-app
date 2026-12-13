package com.anujith.outbox.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.os.BundleCompat;

import com.anujith.outbox.R;
import com.anujith.outbox.data.Message;
import com.anujith.outbox.data.MessageDao;
import com.anujith.outbox.media.ImageStore;
import com.anujith.outbox.util.AppExecutors;
import com.anujith.outbox.util.TextUtil;
import com.anujith.outbox.util.TimeUtil;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * Write a new message (07, 08) or edit an existing one (11).
 * Works fully offline; the message is saved to SQLite with status OUTBOX.
 */
public class ComposeActivity extends BaseActivity {

    public static final String EXTRA_ID = "message_id";
    private static final String STATE_IMAGE = "image_path";
    private static final String STATE_SOURCE = "image_source";
    private static final String STATE_CAMERA = "camera_uri";

    private EditText titleInput, bodyInput;
    private TextView saveButton, wordCount, footerNote, attachmentName, attachmentMeta;
    private View attachment;
    private ImageView attachmentThumb;

    private MessageDao messageDao;
    private Message original;          // null when writing a new message
    private String imagePath, imageSource;
    private String originalImagePath;

    // camera app writes the photo into this uri
    private Uri cameraUri;

    private final ActivityResultLauncher<Uri> takePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), saved -> {
                if (Boolean.TRUE.equals(saved) && cameraUri != null) {
                    importImage(cameraUri, Message.SOURCE_CAMERA);
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) importImage(uri, Message.SOURCE_GALLERY);
            });

    // image viewer (16b) tells us whether to replace or remove the photo
    private final ActivityResultLauncher<Intent> viewer = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getData() == null) return;
                String action = result.getData().getStringExtra(ImageViewerActivity.EXTRA_ACTION);
                if (ImageViewerActivity.ACTION_REMOVE.equals(action)) removeImage();
                else if (ImageViewerActivity.ACTION_REPLACE.equals(action)) showPhotoSheet();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSignIn()) return;
        setContentView(R.layout.activity_compose);
        messageDao = new MessageDao(this);

        titleInput = findViewById(R.id.titleInput);
        bodyInput = findViewById(R.id.bodyInput);
        saveButton = findViewById(R.id.saveButton);
        wordCount = findViewById(R.id.wordCount);
        footerNote = findViewById(R.id.footerNote);
        attachment = findViewById(R.id.attachment);
        attachmentThumb = findViewById(R.id.attachmentThumb);
        attachmentName = findViewById(R.id.attachmentName);
        attachmentMeta = findViewById(R.id.attachmentMeta);

        // the title wraps but should never contain a line break
        titleInput.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(120),
                (source, start, end, dest, dstart, dend) -> {
                    String s = source.subSequence(start, end).toString();
                    return s.contains("\n") ? s.replace("\n", " ") : null;
                }
        });

        long id = getIntent().getLongExtra(EXTRA_ID, -1);
        if (id > 0) loadForEdit(id);

        if (savedInstanceState != null) {
            imagePath = savedInstanceState.getString(STATE_IMAGE);
            imageSource = savedInstanceState.getString(STATE_SOURCE);
            // some phones recreate this screen while the camera is open
            cameraUri = BundleCompat.getParcelable(savedInstanceState, STATE_CAMERA, Uri.class);
        }
        showAttachment();

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                refreshState();
            }
        };
        titleInput.addTextChangedListener(watcher);
        bodyInput.addTextChangedListener(watcher);

        findViewById(R.id.closeButton).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        saveButton.setOnClickListener(v -> save());
        findViewById(R.id.addPhotoButton).setOnClickListener(v -> showPhotoSheet());
        findViewById(R.id.replacePhotoButton).setOnClickListener(v -> showPhotoSheet());
        findViewById(R.id.removePhotoButton).setOnClickListener(v -> removeImage());
        attachmentThumb.setOnClickListener(v -> openViewer());

        // ask before throwing away unsaved text (frame 23)
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (hasChanges()) confirmDiscard();
                else finish();
            }
        });

        refreshState();
        if (original == null) titleInput.requestFocus();
    }

    private void loadForEdit(long id) {
        original = messageDao.get(id, session.getUserId());
        if (original == null) {
            finish();
            return;
        }
        ((TextView) findViewById(R.id.screenTitle)).setText(R.string.edit_message);
        saveButton.setText(R.string.update);
        titleInput.setText(original.title);
        bodyInput.setText(original.body);
        imagePath = original.imagePath;
        imageSource = original.imageSource;
        originalImagePath = original.imagePath;

        footerNote.setVisibility(View.VISIBLE);
        if (original.isPublished() && original.publishedAt != null) {
            footerNote.setText(getString(R.string.footer_published, TimeUtil.shortDate(original.publishedAt)));
        } else {
            footerNote.setText(getString(R.string.footer_outbox, TimeUtil.shortDate(original.updatedAt)));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_IMAGE, imagePath);
        outState.putString(STATE_SOURCE, imageSource);
        outState.putParcelable(STATE_CAMERA, cameraUri);
    }

    // ---- photo ----

    private void showPhotoSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        sheet.setContentView(R.layout.sheet_photo_source);
        sheet.findViewById(R.id.takePhotoRow).setOnClickListener(v -> {
            sheet.dismiss();
            openCamera();
        });
        sheet.findViewById(R.id.galleryRow).setOnClickListener(v -> {
            sheet.dismiss();
            pickImage.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });
        sheet.findViewById(R.id.cancelRow).setOnClickListener(v -> sheet.dismiss());
        sheet.show();
    }

    private void openCamera() {
        try {
            cameraUri = ImageStore.newCameraUri(this);
            takePicture.launch(cameraUri);
        } catch (IOException | ActivityNotFoundException e) {
            snack(R.string.snack_no_camera);
        }
    }

    /** Copies the picked/captured photo into app storage on a background thread. */
    private void importImage(Uri uri, String source) {
        AppExecutors.IO.execute(() -> {
            try {
                File file = ImageStore.saveFromUri(this, uri);
                if (Message.SOURCE_CAMERA.equals(source)) ImageStore.clearCameraTemp(this);
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    dropUnsavedImage();
                    imagePath = file.getAbsolutePath();
                    imageSource = source;
                    showAttachment();
                    refreshState();
                });
            } catch (IOException | SecurityException e) {
                runOnUiThread(() -> snack(R.string.snack_bad_image));
            }
        });
    }

    private void removeImage() {
        dropUnsavedImage();
        imagePath = null;
        imageSource = null;
        showAttachment();
        refreshState();
    }

    // deletes a photo picked in this session that was never saved to the database
    private void dropUnsavedImage() {
        if (imagePath != null && !imagePath.equals(originalImagePath)) {
            ImageStore.delete(imagePath);
        }
    }

    private void showAttachment() {
        if (imagePath == null) {
            attachment.setVisibility(View.GONE);
            return;
        }
        File file = new File(imagePath);
        attachment.setVisibility(View.VISIBLE);
        attachmentThumb.setImageBitmap(ImageStore.load(imagePath, 200));
        attachmentName.setText(file.getName());
        String source = getString(Message.SOURCE_CAMERA.equals(imageSource)
                ? R.string.source_camera : R.string.source_gallery);
        attachmentMeta.setText(source.toUpperCase(Locale.ENGLISH) + " · " + ImageStore.readableSize(file.length()));
    }

    private void openViewer() {
        if (imagePath == null) return;
        Intent intent = new Intent(this, ImageViewerActivity.class);
        intent.putExtra(ImageViewerActivity.EXTRA_PATH, imagePath);
        intent.putExtra(ImageViewerActivity.EXTRA_SOURCE, imageSource);
        intent.putExtra(ImageViewerActivity.EXTRA_EDIT_MODE, true);
        viewer.launch(intent);
    }

    // ---- save / discard ----

    private String title() {
        return titleInput.getText().toString().trim();
    }

    private String body() {
        return bodyInput.getText().toString().trim();
    }

    private boolean hasContent() {
        return !title().isEmpty() || !body().isEmpty();
    }

    private boolean hasChanges() {
        if (original == null) return hasContent() || imagePath != null;
        return !title().equals(original.title)
                || !body().equals(original.body)
                || !same(imagePath, originalImagePath);
    }

    private static boolean same(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    private void refreshState() {
        saveButton.setEnabled(hasContent() && hasChanges());
        int words = TextUtil.wordCount(bodyInput.getText().toString());
        wordCount.setText(words == 1 ? getString(R.string.word_count_one) : getString(R.string.word_count, words));
    }

    private void save() {
        if (!hasContent()) return;
        long userId = session.getUserId();
        String snackText;

        if (original == null) {
            Message m = new Message();
            m.userId = userId;
            m.title = title();
            m.body = body();
            m.imagePath = imagePath;
            m.imageSource = imageSource;
            messageDao.insert(m);
            snackText = getString(R.string.snack_saved);
        } else {
            boolean wasPublished = original.isPublished();
            // the old photo was replaced or removed, so its file is no longer needed
            if (originalImagePath != null && !originalImagePath.equals(imagePath)) {
                ImageStore.delete(originalImagePath);
            }
            original.title = title();
            original.body = body();
            original.imagePath = imagePath;
            original.imageSource = imageSource;
            messageDao.update(original);
            snackText = getString(wasPublished ? R.string.snack_moved_to_outbox : R.string.snack_changes_saved);
        }

        setResult(RESULT_OK, new Intent().putExtra(EXTRA_SNACK, snackText));
        finish();
    }

    private void confirmDiscard() {
        boolean isNew = original == null;
        Dialogs.confirm(this, R.drawable.ic_alert,
                getString(isNew ? R.string.discard_title : R.string.discard_changes_title),
                getString(isNew ? R.string.discard_body_new : R.string.discard_body_edit),
                getString(R.string.discard), getString(R.string.keep_editing), () -> {
                    dropUnsavedImage();
                    imagePath = originalImagePath;
                    finish();
                });
    }
}
