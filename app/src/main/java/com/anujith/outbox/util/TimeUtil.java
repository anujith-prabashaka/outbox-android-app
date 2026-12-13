package com.anujith.outbox.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Formats timestamps the way the design shows them ("2 MIN AGO", "12 AUG"). */
public final class TimeUtil {

    private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_MONTH_YEAR = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("dd MMM yyyy · HH:mm", Locale.ENGLISH);

    private TimeUtil() {
    }

    /** Short label for list cards. */
    public static String relative(long thenMillis, long nowMillis, ZoneId zone) {
        long minutes = (nowMillis - thenMillis) / 60_000;
        if (minutes < 1) return "JUST NOW";
        if (minutes < 60) return minutes + " MIN AGO";

        ZonedDateTime then = Instant.ofEpochMilli(thenMillis).atZone(zone);
        LocalDate today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate();
        long days = ChronoUnit.DAYS.between(then.toLocalDate(), today);

        if (days == 0) return (minutes / 60) + " H AGO";
        if (days == 1) return "YESTERDAY";
        if (then.getYear() == today.getYear()) return then.format(DAY_MONTH).toUpperCase(Locale.ENGLISH);
        return then.format(DAY_MONTH_YEAR).toUpperCase(Locale.ENGLISH);
    }

    public static String relative(long thenMillis) {
        return relative(thenMillis, System.currentTimeMillis(), ZoneId.systemDefault());
    }

    /** "13 AUG 2026 · 09:12" for the detail screen. */
    public static String full(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                .format(FULL).toUpperCase(Locale.ENGLISH);
    }

    /** "12 AUG" for the edit screen footer. */
    public static String shortDate(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                .format(DAY_MONTH).toUpperCase(Locale.ENGLISH);
    }
}
