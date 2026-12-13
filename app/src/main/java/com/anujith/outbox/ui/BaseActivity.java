package com.anujith.outbox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.anujith.outbox.auth.SessionManager;
import com.google.android.material.snackbar.Snackbar;

/**
 * Shared setup for every screen: edge-to-edge drawing, padding for the
 * status/navigation bars and keyboard, and a quick snackbar helper.
 */
public abstract class BaseActivity extends AppCompatActivity {

    public static final String EXTRA_SNACK = "snack";

    protected SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        super.onCreate(savedInstanceState);
        session = new SessionManager(this);
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(layoutResID);
        View root = ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        final int l = root.getPaddingLeft(), t = root.getPaddingTop(),
                r = root.getPaddingRight(), b = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(l + bars.left, t + bars.top, r + bars.right, b + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    protected View rootView() {
        return ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
    }

    protected Snackbar snack(String text) {
        Snackbar bar = Snackbar.make(rootView(), text, Snackbar.LENGTH_LONG);
        bar.show();
        return bar;
    }

    protected Snackbar snack(@StringRes int text) {
        return snack(getString(text));
    }

    /** Shows a snackbar message passed back from another screen, if there is one. */
    protected void showSnackFrom(Intent data) {
        if (data != null && data.hasExtra(EXTRA_SNACK)) {
            snack(data.getStringExtra(EXTRA_SNACK));
        }
    }

    protected void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    /** Sends the user back to sign in if the session is gone. */
    protected boolean requireSignIn() {
        if (session.isSignedIn()) return true;
        Intent intent = new Intent(this, SignInActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
        return false;
    }
}
