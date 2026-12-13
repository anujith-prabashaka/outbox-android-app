package com.anujith.outbox.auth;

import android.content.Context;
import android.content.SharedPreferences;

/** Remembers who is signed in. Only the user id is stored, never the password. */
public class SessionManager {

    private static final String PREFS = "session";
    private static final String KEY_USER_ID = "user_id";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void signIn(long userId) {
        prefs.edit().putLong(KEY_USER_ID, userId).apply();
    }

    public void signOut() {
        prefs.edit().clear().apply();
    }

    public boolean isSignedIn() {
        return getUserId() > 0;
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1);
    }
}
