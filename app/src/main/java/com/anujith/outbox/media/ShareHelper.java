package com.anujith.outbox.media;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;

import com.anujith.outbox.R;
import com.anujith.outbox.data.Message;

/**
 * Shares one message (text + photo) through the standard Android share sheet.
 * Gmail, WhatsApp etc. receive the title as subject and the photo as an attachment.
 */
public final class ShareHelper {

    private ShareHelper() {
    }

    /** Returns false if no app on the phone can handle the share. */
    public static boolean share(Activity activity, Message message) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.putExtra(Intent.EXTRA_SUBJECT, message.displayTitle());
        send.putExtra(Intent.EXTRA_TEXT, message.displayTitle() + "\n\n" + message.body);

        if (message.hasImage()) {
            Uri uri = ImageStore.shareUri(activity, message.imagePath);
            send.setType("image/jpeg");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            // ClipData lets the share sheet show a preview of the photo
            send.setClipData(ClipData.newRawUri(message.displayTitle(), uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            send.setType("text/plain");
        }

        try {
            activity.startActivity(Intent.createChooser(send, activity.getString(R.string.share_chooser)));
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }
}
