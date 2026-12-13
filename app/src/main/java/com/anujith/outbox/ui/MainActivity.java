package com.anujith.outbox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.anujith.outbox.R;
import com.anujith.outbox.data.Message;
import com.anujith.outbox.data.MessageDao;
import com.anujith.outbox.media.ImageStore;
import com.anujith.outbox.media.ShareHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;
import java.util.Set;

/**
 * Message list (05, 06) with long-press multi-select (14),
 * group delete (15), group upload (18-20) and the overflow menu (05b).
 */
public class MainActivity extends BaseActivity implements MessageAdapter.Listener {

    private MessageDao messageDao;
    private MessageAdapter adapter;
    private long userId;

    private View normalBar, selectBar, emptyView, selectActions, shareHint, searchButton;
    private TextView countsText, selectedCount, uploadLabel, deleteLabel;
    private View shareSelected;
    private MaterialButton selectAllButton;
    private FloatingActionButton fab;
    private OnBackPressedCallback exitSelection;
    private UploadFlow uploadFlow;

    // compose / detail / account screens send back a snackbar text when they close
    private final ActivityResultLauncher<Intent> screenLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> showSnackFrom(result.getData()));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSignIn()) return;
        setContentView(R.layout.activity_main);
        messageDao = new MessageDao(this);
        userId = session.getUserId();
        uploadFlow = new UploadFlow(this, () -> {
            setSelecting(false);
            loadMessages();
        });

        normalBar = findViewById(R.id.normalBar);
        selectBar = findViewById(R.id.selectBar);
        emptyView = findViewById(R.id.emptyView);
        selectActions = findViewById(R.id.selectActions);
        shareHint = findViewById(R.id.shareHint);
        searchButton = findViewById(R.id.searchButton);
        countsText = findViewById(R.id.countsText);
        selectedCount = findViewById(R.id.selectedCount);
        uploadLabel = findViewById(R.id.uploadSelectedLabel);
        deleteLabel = findViewById(R.id.deleteSelectedLabel);
        shareSelected = findViewById(R.id.shareSelected);
        selectAllButton = findViewById(R.id.selectAllButton);
        fab = findViewById(R.id.fab);

        RecyclerView list = findViewById(R.id.messageList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MessageAdapter(this);
        list.setAdapter(adapter);

        fab.setOnClickListener(v -> openCompose());
        findViewById(R.id.emptyWriteButton).setOnClickListener(v -> openCompose());
        searchButton.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        findViewById(R.id.moreButton).setOnClickListener(this::showOverflow);

        findViewById(R.id.closeSelectButton).setOnClickListener(v -> setSelecting(false));
        selectAllButton.setOnClickListener(v -> {
            boolean allSelected = adapter.getSelected().size() == adapter.getItemCount();
            adapter.selectAll(!allSelected);
            updateSelectionUi();
        });
        findViewById(R.id.deleteSelected).setOnClickListener(v -> confirmDeleteSelected());
        findViewById(R.id.uploadSelected).setOnClickListener(v -> uploadFlow.start(adapter.getSelected()));
        shareSelected.setOnClickListener(v -> shareSelected());

        exitSelection = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                setSelecting(false);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, exitSelection);

        showSnackFrom(getIntent());
        getIntent().removeExtra(EXTRA_SNACK);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session.isSignedIn()) loadMessages();
    }

    private void loadMessages() {
        List<Message> messages = messageDao.getAll(userId);
        adapter.setItems(messages);

        boolean empty = messages.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        countsText.setVisibility(empty ? View.GONE : View.VISIBLE);
        searchButton.setEnabled(!empty);
        searchButton.setAlpha(empty ? 0.4f : 1f);
        if (empty && adapter.isSelectionMode()) setSelecting(false);

        int outbox = messageDao.countByStatus(userId, Message.STATUS_OUTBOX);
        int published = messages.size() - outbox;
        countsText.setText(outbox == 0
                ? getString(R.string.all_published, published)
                : getString(R.string.counts, outbox, published));
        updateSelectionUi();
    }

    private void openCompose() {
        screenLauncher.launch(new Intent(this, ComposeActivity.class));
    }

    // ---- list callbacks ----

    @Override
    public void onMessageClick(Message message) {
        if (adapter.isSelectionMode()) {
            adapter.toggle(message.id);
            updateSelectionUi();
        } else {
            Intent intent = new Intent(this, DetailActivity.class);
            intent.putExtra(DetailActivity.EXTRA_ID, message.id);
            screenLauncher.launch(intent);
        }
    }

    @Override
    public void onMessageLongClick(Message message) {
        if (!adapter.isSelectionMode()) setSelecting(true);
        adapter.toggle(message.id);
        updateSelectionUi();
    }

    // ---- multi-select ----

    private void setSelecting(boolean on) {
        adapter.setSelectionMode(on);
        exitSelection.setEnabled(on);
        updateSelectionUi();
    }

    private void updateSelectionUi() {
        boolean on = adapter.isSelectionMode();
        int count = adapter.getSelected().size();

        normalBar.setVisibility(on ? View.GONE : View.VISIBLE);
        selectBar.setVisibility(on ? View.VISIBLE : View.GONE);
        selectActions.setVisibility(on ? View.VISIBLE : View.GONE);
        if (on) {
            fab.hide();
        } else if (adapter.getItemCount() > 0) {
            fab.show();
        } else {
            fab.hide();
        }

        if (on) {
            countsText.setText(R.string.tap_to_select);
            selectedCount.setText(getString(R.string.selected_count, count));
            selectAllButton.setText(count == adapter.getItemCount() ? R.string.select_none : R.string.select_all);
            uploadLabel.setText(getString(R.string.action_upload_n, count));
            deleteLabel.setText(getString(R.string.action_delete_n, count));

            // share only works on a single message
            boolean canShare = count == 1;
            shareSelected.setEnabled(canShare);
            shareSelected.setAlpha(canShare ? 1f : 0.4f);
            shareHint.setVisibility(count > 1 ? View.VISIBLE : View.GONE);
            findViewById(R.id.deleteSelected).setEnabled(count > 0);
            findViewById(R.id.uploadSelected).setEnabled(count > 0);
        } else {
            shareHint.setVisibility(View.GONE);
        }
    }

    private void confirmDeleteSelected() {
        Set<Long> ids = adapter.getSelected();
        if (ids.isEmpty()) return;
        int n = ids.size();
        String title = n == 1 ? getString(R.string.delete_one_title) : getString(R.string.delete_many_title, n);
        String body = n == 1 ? getString(R.string.delete_one_body) : getString(R.string.delete_many_body);
        Dialogs.confirm(this, R.drawable.ic_delete, title, body, getString(R.string.delete), () -> {
            // get the photo paths first, then remove the rows and the files
            List<Message> doomed = messageDao.getByIds(userId, ids);
            int deleted = messageDao.deleteMany(userId, ids);
            for (Message m : doomed) ImageStore.delete(m.imagePath);
            setSelecting(false);
            loadMessages();
            snack(getResources().getQuantityString(R.plurals.snack_deleted_many, deleted, deleted));
        });
    }

    private void shareSelected() {
        Set<Long> ids = adapter.getSelected();
        if (ids.size() != 1) return;
        Message m = adapter.findById(ids.iterator().next());
        if (m != null && !ShareHelper.share(this, m)) snack(R.string.no_share_app);
    }

    // ---- overflow menu ----

    private void showOverflow(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.inflate(R.menu.main_overflow);
        menu.getMenu().findItem(R.id.menu_select).setVisible(adapter.getItemCount() > 0);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_select) {
                setSelecting(true);
            } else if (id == R.id.menu_account) {
                screenLauncher.launch(new Intent(this, AccountActivity.class));
            } else if (id == R.id.menu_sign_out) {
                AccountActivity.confirmSignOut(this, session);
            }
            return true;
        });
        menu.show();
    }
}
