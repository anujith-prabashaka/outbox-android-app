package com.anujith.outbox.util;

import java.util.Locale;

/** Small text helpers used by the list, search and compose screens. */
public final class TextUtil {

    private TextUtil() {
    }

    public static int wordCount(String text) {
        if (text == null) return 0;
        String trimmed = text.trim();
        if (trimmed.isEmpty()) return 0;
        return trimmed.split("\\s+").length;
    }

    /** Text with all line breaks turned into single spaces (for card excerpts). */
    public static String oneLine(String text) {
        return text == null ? "" : text.trim().replaceAll("\\s+", " ");
    }

    /**
     * Returns the part of the body around the first match, so the search
     * result shows why it matched. Adds "…" when the start is cut off.
     */
    public static String snippet(String body, String query, int charsBefore) {
        String flat = oneLine(body);
        if (query == null || query.trim().isEmpty()) return flat;

        int index = flat.toLowerCase(Locale.ROOT).indexOf(query.trim().toLowerCase(Locale.ROOT));
        if (index <= charsBefore) return flat;

        int start = flat.lastIndexOf(' ', index - charsBefore);
        start = start < 0 ? index - charsBefore : start + 1;
        return "…" + flat.substring(start);
    }

    /** Escapes % and _ so they are matched literally inside a LIKE query. */
    public static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public static boolean isBlank(String text) {
        return text == null || text.trim().isEmpty();
    }
}
