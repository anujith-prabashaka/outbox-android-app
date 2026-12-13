package com.anujith.outbox.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.InsetDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.appcompat.app.AlertDialog;

import com.anujith.outbox.R;
import com.google.android.material.button.MaterialButton;

/** One confirm dialog used for delete, discard and sign out (frames 15, 15b, 23, 27). */
public final class Dialogs {

    private Dialogs() {
    }

    public static void confirm(Activity activity, @DrawableRes int icon, String title, String message,
                               String confirmLabel, String cancelLabel, Runnable onConfirm) {
        View view = activity.getLayoutInflater().inflate(R.layout.dialog_confirm, null);
        ((ImageView) view.findViewById(R.id.dialogIcon)).setImageResource(icon);
        ((TextView) view.findViewById(R.id.dialogTitle)).setText(title);
        ((TextView) view.findViewById(R.id.dialogMessage)).setText(message);

        MaterialButton confirm = view.findViewById(R.id.dialogConfirm);
        MaterialButton cancel = view.findViewById(R.id.dialogCancel);
        confirm.setText(confirmLabel);
        if (cancelLabel != null) cancel.setText(cancelLabel);

        AlertDialog dialog = show(activity, view, true);
        cancel.setOnClickListener(v -> dialog.dismiss());
        confirm.setOnClickListener(v -> {
            dialog.dismiss();
            onConfirm.run();
        });
    }

    /** Shows any custom card (e.g. the upload progress, frame 19) in the same dialog style. */
    public static AlertDialog show(Activity activity, View view, boolean cancelable) {
        AlertDialog dialog = new AlertDialog.Builder(activity).setView(view).setCancelable(cancelable).create();
        if (dialog.getWindow() != null) {
            // transparent window so our own rounded card shows, with 24dp side margins
            int margin = Math.round(24 * activity.getResources().getDisplayMetrics().density);
            dialog.getWindow().setBackgroundDrawable(
                    new InsetDrawable(new ColorDrawable(Color.TRANSPARENT), margin));
        }
        dialog.show();
        return dialog;
    }

    public static void confirm(Activity activity, @DrawableRes int icon, String title, String message,
                               String confirmLabel, Runnable onConfirm) {
        confirm(activity, icon, title, message, confirmLabel, null, onConfirm);
    }
}
