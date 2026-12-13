package com.anujith.outbox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import com.anujith.outbox.R;
import com.anujith.outbox.auth.PasswordUtil;
import com.anujith.outbox.data.User;
import com.anujith.outbox.data.UserDao;
import com.anujith.outbox.util.AppExecutors;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Change password from the Account screen (26). */
public class ChangePasswordActivity extends BaseActivity {

    private TextInputLayout currentLayout, passwordLayout, confirmLayout;
    private TextInputEditText currentInput, passwordInput, confirmInput;
    private MaterialButton saveButton;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSignIn()) return;
        setContentView(R.layout.activity_change_password);
        userDao = new UserDao(this);

        ((TextView) findViewById(R.id.barTitle)).setText(R.string.change_password);
        findViewById(R.id.barBack).setOnClickListener(v -> finish());

        currentLayout = findViewById(R.id.currentLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        confirmLayout = findViewById(R.id.confirmLayout);
        currentInput = findViewById(R.id.currentInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmInput = findViewById(R.id.confirmInput);
        saveButton = findViewById(R.id.saveButton);
        saveButton.setOnClickListener(v -> save());
    }

    private void save() {
        String current = SignInActivity.text(currentInput);
        String password = SignInActivity.text(passwordInput);
        String confirm = SignInActivity.text(confirmInput);

        currentLayout.setError(null);
        passwordLayout.setError(null);
        confirmLayout.setError(null);

        boolean ok = true;
        if (!PasswordUtil.isStrongEnough(password)) {
            passwordLayout.setError(getString(R.string.err_password_rule));
            ok = false;
        }
        if (!confirm.equals(password)) {
            confirmLayout.setError(getString(R.string.err_password_match));
            ok = false;
        }
        if (!ok) return;

        hideKeyboard();
        saveButton.setEnabled(false);
        long userId = session.getUserId();
        AppExecutors.IO.execute(() -> {
            User user = userDao.findById(userId);
            boolean correct = user != null && PasswordUtil.verify(current, user.salt, user.passwordHash);
            if (correct) userDao.updatePassword(userId, password);
            runOnUiThread(() -> {
                saveButton.setEnabled(true);
                if (!correct) {
                    currentLayout.setError(getString(R.string.err_current_password));
                    return;
                }
                setResult(RESULT_OK, new Intent().putExtra(EXTRA_SNACK, getString(R.string.snack_password_changed)));
                finish();
            });
        });
    }
}
