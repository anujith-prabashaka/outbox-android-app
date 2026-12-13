package com.anujith.outbox.data;

/** One blog message, as stored in the messages table. */
public class Message {

    public static final String STATUS_OUTBOX = "OUTBOX";
    public static final String STATUS_PUBLISHED = "PUBLISHED";

    public static final String SOURCE_CAMERA = "CAMERA";
    public static final String SOURCE_GALLERY = "GALLERY";

    public long id;
    public long userId;
    public String title = "";
    public String body = "";
    public String imagePath;
    public String imageSource;
    public String status = STATUS_OUTBOX;
    public String remotePostId;
    public String remoteUrl;
    public long createdAt;
    public long updatedAt;
    public Long publishedAt;

    public boolean isPublished() {
        return STATUS_PUBLISHED.equals(status);
    }

    public boolean hasImage() {
        return imagePath != null && !imagePath.isEmpty();
    }

    /** Title to show on screens; falls back to the start of the body. */
    public String displayTitle() {
        if (title != null && !title.trim().isEmpty()) return title.trim();
        String flat = body == null ? "" : body.trim().replaceAll("\\s+", " ");
        return flat.length() > 40 ? flat.substring(0, 40) + "…" : flat;
    }
}
