package com.anujith.outbox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.anujith.outbox.R;
import com.anujith.outbox.data.Message;
import com.anujith.outbox.data.MessageDao;

import java.util.List;

/**
 * Search (12, 13). Runs as you type and looks in both the title and the body.
 * An empty search shows every message.
 */
public class SearchActivity extends BaseActivity implements MessageAdapter.Listener {

    private MessageDao messageDao;
    private MessageAdapter adapter;
    private EditText searchInput;
    private TextView resultLabel, clearToSeeAll, noMatchTitle;
    private View clearButton, noMatchView;
    private NestedScrollView resultsScroll;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSignIn()) return;
        setContentView(R.layout.activity_search);
        messageDao = new MessageDao(this);

        searchInput = findViewById(R.id.searchInput);
        resultLabel = findViewById(R.id.resultLabel);
        clearToSeeAll = findViewById(R.id.clearToSeeAll);
        noMatchTitle = findViewById(R.id.noMatchTitle);
        clearButton = findViewById(R.id.clearButton);
        noMatchView = findViewById(R.id.noMatchView);
        resultsScroll = findViewById(R.id.resultsScroll);

        RecyclerView list = findViewById(R.id.resultList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MessageAdapter(this);
        list.setAdapter(adapter);

        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        clearButton.setOnClickListener(v -> searchInput.setText(""));
        clearToSeeAll.setOnClickListener(v -> searchInput.setText(""));
        findViewById(R.id.clearSearchButton).setOnClickListener(v -> searchInput.setText(""));

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                runSearch();
            }
        });
        searchInput.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // results may have changed after opening a message
        if (messageDao != null) runSearch();
    }

    private void runSearch() {
        String query = searchInput.getText().toString().trim();
        long userId = session.getUserId();
        int total = messageDao.countAll(userId);
        clearButton.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);

        List<Message> results = query.isEmpty() ? messageDao.getAll(userId) : messageDao.search(userId, query);
        adapter.setHighlight(query);
        adapter.setItems(results);

        boolean noMatch = !query.isEmpty() && results.isEmpty();
        noMatchView.setVisibility(noMatch ? View.VISIBLE : View.GONE);
        resultsScroll.setVisibility(noMatch ? View.GONE : View.VISIBLE);

        if (query.isEmpty()) {
            resultLabel.setText(getString(R.string.all_messages, total));
            clearToSeeAll.setVisibility(View.GONE);
        } else if (noMatch) {
            resultLabel.setText(R.string.no_matches);
            noMatchTitle.setText(getString(R.string.nothing_matched, query));
        } else {
            resultLabel.setText(results.size() == 1
                    ? getString(R.string.one_match) : getString(R.string.matches, results.size()));
            clearToSeeAll.setText(getString(R.string.clear_to_see_all, total));
            clearToSeeAll.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onMessageClick(Message message) {
        Intent intent = new Intent(this, DetailActivity.class);
        intent.putExtra(DetailActivity.EXTRA_ID, message.id);
        startActivity(intent);
    }

    @Override
    public void onMessageLongClick(Message message) {
        onMessageClick(message);
    }
}
