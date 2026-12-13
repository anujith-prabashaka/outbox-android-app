package com.anujith.outbox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.anujith.outbox.R;
import com.anujith.outbox.data.User;
import com.anujith.outbox.data.UserDao;
import com.anujith.outbox.util.AppExecutors;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Sign in (02). Checks the email and password against the local users table. */
public class SignInActivity extends BaseActivity {

    private TextInputLayout emailLayout, passwordLayout;
    private TextInputEditText emailInput, passwordInput;
    private MaterialButton signInButton;
    private UserDao userDao;

    // reset password screen sends back a snackbar message when it finishes
    private final ActivityResultLauncher<Intent> resetLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> showSnackFrom(result.getData()));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_in);
        userDao = new UserDao(this);

        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        signInButton = findViewById(R.id.signInButton);

        signInButton.setOnClickListener(v -> attemptSignIn());
        passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptSignIn();
                return true;
            }
            return false;
        });
        findViewById(R.id.forgotButton).setOnClickListener(v ->
                resetLauncher.launch(new Intent(this, ResetPasswordActivity.class)));
        findViewById(R.id.createAccountButton).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptSignIn() {
        String email = text(emailInput);
        String password = text(passwordInput);
        emailLayout.setError(null);
        passwordLayout.setError(null);

        if (email.isEmpty()) {
            emailLayout.setError(getString(R.string.err_email));
            return;
        }
        if (password.isEmpty()) {
            passwordLayout.setError(getString(R.string.err_login));
            return;
        }

        hideKeyboard();
        signInButton.setEnabled(false);
        // hashing takes a moment, so do it off the main thread
        AppExecutors.IO.execute(() -> {
            User user = userDao.login(email, password);
            runOnUiThread(() -> {
                signInButton.setEnabled(true);
                if (user == null) {
                    passwordLayout.setError(getString(R.string.err_login));
                    return;
                }
                session.signIn(user.id);
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            });
        });
    }

    static String text(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }
}
