package com.anujith.outbox.upload;

import android.app.Activity;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Scope;

import java.util.Collections;

/**
 * Gets a Google OAuth 2.0 access token with the Blogger scope.
 * Uses Google Play services' AuthorizationClient, which shows the account
 * picker and consent screen the first time and is silent after that.
 * Must be created in onCreate (it registers an activity result launcher).
 */
public class BloggerAuth {

    public interface Callback {
        void onToken(String accessToken);

        void onError(String message);
    }

    private static final Scope BLOGGER_SCOPE = new Scope("https://www.googleapis.com/auth/blogger");

    private final ComponentActivity activity;
    private final ActivityResultLauncher<IntentSenderRequest> consentLauncher;
    private Callback pending;

    public BloggerAuth(ComponentActivity activity) {
        this.activity = activity;
        consentLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.StartIntentSenderForResult(), result -> {
                    Callback cb = pending;
                    pending = null;
                    if (cb == null) return;
                    if (result.getResultCode() != Activity.RESULT_OK) {
                        cb.onError("Google sign-in was cancelled.");
                        return;
                    }
                    try {
                        AuthorizationResult auth = Identity.getAuthorizationClient(activity)
                                .getAuthorizationResultFromIntent(result.getData());
                        deliver(auth, cb);
                    } catch (ApiException e) {
                        cb.onError(explain(e));
                    }
                });
    }

    public void getToken(Callback callback) {
        pending = callback;
        AuthorizationRequest request = AuthorizationRequest.builder()
                .setRequestedScopes(Collections.singletonList(BLOGGER_SCOPE))
                .build();

        Identity.getAuthorizationClient(activity)
                .authorize(request)
                .addOnSuccessListener(auth -> {
                    if (auth.hasResolution() && auth.getPendingIntent() != null) {
                        // first time: show the account picker + consent screen
                        consentLauncher.launch(new IntentSenderRequest.Builder(
                                auth.getPendingIntent().getIntentSender()).build());
                    } else {
                        pending = null;
                        deliver(auth, callback);
                    }
                })
                .addOnFailureListener(e -> {
                    pending = null;
                    callback.onError(e instanceof ApiException ? explain((ApiException) e) : e.getMessage());
                });
    }

    private static void deliver(AuthorizationResult auth, Callback cb) {
        String token = auth.getAccessToken();
        if (token == null) cb.onError("Google did not return an access token.");
        else cb.onToken(token);
    }

    // turns the common setup mistakes into readable messages
    private static String explain(ApiException e) {
        if (e.getStatusCode() == CommonStatusCodes.DEVELOPER_ERROR) {
            return "Google setup error: check the package name and SHA-1 in the Android OAuth client.";
        }
        if (e.getStatusCode() == CommonStatusCodes.NETWORK_ERROR) {
            return "No connection to Google.";
        }
        return "Google sign-in failed (code " + e.getStatusCode() + ").";
    }
}
