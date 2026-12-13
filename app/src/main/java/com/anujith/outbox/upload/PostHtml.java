package com.anujith.outbox.upload;

/** Turns a plain-text message into the HTML that Blogger stores as the post body. */
public final class PostHtml {

    private PostHtml() {
    }

    /**
     * @param imageBase64 JPEG bytes as base64, or null when the message has no photo
     */
    public static String build(String title, String body, String imageBase64) {
        StringBuilder html = new StringBuilder();
        if (imageBase64 != null) {
            html.append("<p><img src=\"data:image/jpeg;base64,").append(imageBase64)
                    .append("\" alt=\"").append(escape(title))
                    .append("\" style=\"max-width:100%;height:auto;\" /></p>\n");
        }
        // blank lines start a new paragraph, single line breaks stay as <br>
        for (String para : body.trim().split("\\n\\s*\\n")) {
            if (para.trim().isEmpty()) continue;
            html.append("<p>").append(escape(para.trim()).replace("\n", "<br />")).append("</p>\n");
        }
        html.append("<p><small>Posted from Outbox</small></p>");
        return html.toString();
    }

    /** Stops message text from being read as HTML tags. */
    public static String escape(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
