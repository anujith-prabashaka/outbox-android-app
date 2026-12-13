package com.anujith.outbox;

import static org.junit.Assert.assertEquals;

import com.anujith.outbox.util.TimeUtil;

import org.junit.Test;

import java.time.ZoneId;
import java.time.ZonedDateTime;

public class TimeUtilTest {

    private static final ZoneId COLOMBO = ZoneId.of("Asia/Colombo");
    private static final long NOW = ZonedDateTime.of(2026, 8, 14, 10, 0, 0, 0, COLOMBO).toInstant().toEpochMilli();

    @Test
    public void justNowAndMinutes() {
        assertEquals("JUST NOW", TimeUtil.relative(NOW - 20_000, NOW, COLOMBO));
        assertEquals("2 MIN AGO", TimeUtil.relative(NOW - 2 * 60_000, NOW, COLOMBO));
    }

    @Test
    public void yesterday() {
        long then = ZonedDateTime.of(2026, 8, 13, 9, 12, 0, 0, COLOMBO).toInstant().toEpochMilli();
        assertEquals("YESTERDAY", TimeUtil.relative(then, NOW, COLOMBO));
    }

    @Test
    public void olderDatesShowDayAndMonth() {
        long then = ZonedDateTime.of(2026, 8, 4, 18, 0, 0, 0, COLOMBO).toInstant().toEpochMilli();
        assertEquals("04 AUG", TimeUtil.relative(then, NOW, COLOMBO));
    }
}
