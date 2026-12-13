package com.anujith.outbox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.core.content.ContextCompat;

import com.anujith.outbox.R;
import com.anujith.outbox.auth.PasswordUtil;
import com.anujith.outbox.data.UserDao;
import com.anujith.outbox.util.AppExecutors;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Create account in two steps (03 and 03b).
 * Step 1: name, email, password. Step 2: security question for offline password reset.
 */
public class RegisterActivity extends BaseActivity {

    private View step1, step2, signInRow;
    private TextView stepLabel, questionText, questionError;
    private TextInputLayout nameLayout, emailLayout, passwordLayout, confirmLayout, answerLayout;
    private TextInputEditText nameInput, emailInput, passwordInput, confirmInput, answerInput;
    private MaterialButton createButton;

    private UserDao userDao;
    private String chosenQuestion;
    private OnBackPressedCallback backToStep1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        userDao = new UserDao(this);

        ((TextView) findViewById(R.id.barTitle)).setText(R.string.create_account);
        findViewById(R.id.barBack).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        step1 = findViewById(R.id.step1);
        step2 = findViewById(R.id.step2);
        signInRow = findViewById(R.id.signInRow);
        stepLabel = findViewById(R.id.stepLabel);
        questionText = findViewById(R.id.questionText);
        questionError = findViewById(R.id.questionError);
        nameLayout = findViewById(R.id.nameLayout);
        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        confirmLayout = findViewById(R.id.confirmLayout);
        answerLayout = findViewById(R.id.answerLayout);
        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmInput = findViewById(R.id.confirmInput);
        answerInput = findViewById(R.id.answerInput);
        createButton = findViewById(R.id.createButton);

        findViewById(R.id.nextButton).setOnClickListener(v -> goToStep2());
        findViewById(R.id.questionRow).setOnClickListener(v -> pickQuestion());
        findViewById(R.id.signInButton).setOnClickListener(v -> finish());
        createButton.setOnClickListener(v -> createAccount());

        // back on step 2 returns to step 1 instead of closing the screen
        backToStep1 = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                showStep(1);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backToStep1);
    }

    private void goToStep2() {
        String name = SignInActivity.text(nameInput);
        String email = SignInActivity.text(emailInput);
        String password = SignInActivity.text(passwordInput);
        String confirm = SignInActivity.text(confirmInput);

        nameLayout.setError(null);
        emailLayout.setError(null);
        passwordLayout.setError(null);
        confirmLayout.setError(null);

        boolean ok = true;
        if (name.isEmpty()) {
            nameLayout.setError(getString(R.string.err_name));
            ok = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.err_email));
            ok = false;
        } else if (userDao.emailExists(email)) {
            emailLayout.setError(getString(R.string.err_email_taken));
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
        if (ok) {
            hideKeyboard();
            showStep(2);
        }
    }

    private void pickQuestion() {
        String[] questions = getResources().getStringArray(R.array.security_questions);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.choose_question)
                .setItems(questions, (dialog, which) -> {
                    chosenQuestion = questions[which];
                    questionText.setText(chosenQuestion);
                    questionText.setTextColor(ContextCompat.getColor(this, R.color.paper));
                    questionError.setVisibility(View.GONE);
                })
                .show();
    }

    private void createAccount() {
        String answer = SignInActivity.text(answerInput);
        answerLayout.setError(null);

        boolean ok = true;
        if (chosenQuestion == null) {
            questionError.setVisibility(View.VISIBLE);
            ok = false;
        }
        if (answer.isEmpty()) {
            answerLayout.setError(getString(R.string.err_answer));
            ok = false;
        }
        if (!ok) return;

        String name = SignInActivity.text(nameInput);
        String email = SignInActivity.text(emailInput);
        String password = SignInActivity.text(passwordInput);

        hideKeyboard();
        createButton.setEnabled(false);
        AppExecutors.IO.execute(() -> {
            long userId = userDao.register(name, email, password, chosenQuestion, answer);
            runOnUiThread(() -> {
                session.signIn(userId);
                Intent intent = new Intent(this, MainActivity.class);
                intent.putExtra(EXTRA_SNACK, getString(R.string.snack_account_created));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            });
        });
    }

    private void showStep(int step) {
        boolean first = step == 1;
        step1.setVisibility(first ? View.VISIBLE : View.GONE);
        step2.setVisibility(first ? View.GONE : View.VISIBLE);
        signInRow.setVisibility(first ? View.VISIBLE : View.GONE);
        stepLabel.setText(first ? R.string.step_1 : R.string.step_2);
        backToStep1.setEnabled(!first);
    }
}
