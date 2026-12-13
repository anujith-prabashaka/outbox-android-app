package com.anujith.outbox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import com.anujith.outbox.R;
import com.anujith.outbox.auth.PasswordUtil;
import com.anujith.outbox.data.User;
import com.anujith.outbox.data.UserDao;
import com.anujith.outbox.util.AppExecutors;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Reset password without email (04 and 04b).
 * The user proves who they are with the security answer saved at registration.
 */
public class ResetPasswordActivity extends BaseActivity {

    private View step1, step2;
    private TextView stepLabel, questionText;
    private TextInputLayout emailLayout, answerLayout, passwordLayout, confirmLayout;
    private TextInputEditText emailInput, answerInput, passwordInput, confirmInput;
    private MaterialButton resetButton;

    private UserDao userDao;
    private User user;
    private OnBackPressedCallback backToStep1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset);
        userDao = new UserDao(this);

        ((TextView) findViewById(R.id.barTitle)).setText(R.string.reset_password);
        findViewById(R.id.barBack).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        step1 = findViewById(R.id.step1);
        step2 = findViewById(R.id.step2);
        stepLabel = findViewById(R.id.stepLabel);
        questionText = findViewById(R.id.questionText);
        emailLayout = findViewById(R.id.emailLayout);
        answerLayout = findViewById(R.id.answerLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        confirmLayout = findViewById(R.id.confirmLayout);
        emailInput = findViewById(R.id.emailInput);
        answerInput = findViewById(R.id.answerInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmInput = findViewById(R.id.confirmInput);
        resetButton = findViewById(R.id.resetButton);

        findViewById(R.id.continueButton).setOnClickListener(v -> findAccount());
        resetButton.setOnClickListener(v -> resetPassword());

        backToStep1 = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                showStep(1);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backToStep1);
    }

    private void findAccount() {
        emailLayout.setError(null);
        user = userDao.findByEmail(SignInActivity.text(emailInput));
        if (user == null) {
            emailLayout.setError(getString(R.string.err_no_account));
            return;
        }
        questionText.setText(user.securityQuestion);
        hideKeyboard();
        showStep(2);
    }

    private void resetPassword() {
        String answer = SignInActivity.text(answerInput);
        String password = SignInActivity.text(passwordInput);
        String confirm = SignInActivity.text(confirmInput);

        answerLayout.setError(null);
        passwordLayout.setError(null);
        confirmLayout.setError(null);

        boolean ok = true;
        if (answer.isEmpty()) {
            answerLayout.setError(getString(R.string.err_answer));
            ok = false;
        }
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
        resetButton.setEnabled(false);
        AppExecutors.IO.execute(() -> {
            boolean correct = userDao.checkAnswer(user, answer);
            if (correct) userDao.updatePassword(user.id, password);
            runOnUiThread(() -> {
                resetButton.setEnabled(true);
                if (!correct) {
                    answerLayout.setError(getString(R.string.err_answer_wrong));
                    return;
                }
                Intent result = new Intent().putExtra(EXTRA_SNACK, getString(R.string.snack_password_reset));
                setResult(RESULT_OK, result);
                finish();
            });
        });
    }

    private void showStep(int step) {
        boolean first = step == 1;
        step1.setVisibility(first ? View.VISIBLE : View.GONE);
        step2.setVisibility(first ? View.GONE : View.VISIBLE);
        stepLabel.setText(first ? R.string.step_1 : R.string.step_2);
        backToStep1.setEnabled(!first);
    }
}
