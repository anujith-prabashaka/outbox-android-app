package com.anujith.outbox.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.anujith.outbox.R;

/** Splash screen (01). Opens the list if signed in, otherwise sign in. */
public class SplashActivity extends BaseActivity {

    private static final long DELAY_MS = 1200;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        handler.postDelayed(this::openNext, DELAY_MS);
    }

    private void openNext() {
        Class<?> next = session.isSignedIn() ? MainActivity.class : SignInActivity.class;
        startActivity(new Intent(this, next));
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
