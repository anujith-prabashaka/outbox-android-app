package com.anujith.outbox;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.anujith.outbox.auth.PasswordUtil;

import org.junit.Test;

public class PasswordUtilTest {

    @Test
    public void correctPasswordVerifies() {
        String salt = PasswordUtil.newSalt();
        String hash = PasswordUtil.hash("monsoon2026", salt);
        assertTrue(PasswordUtil.verify("monsoon2026", salt, hash));
    }

    @Test
    public void wrongPasswordFails() {
        String salt = PasswordUtil.newSalt();
        String hash = PasswordUtil.hash("monsoon2026", salt);
        assertFalse(PasswordUtil.verify("Monsoon2026", salt, hash));
    }

    @Test
    public void samePasswordGivesDifferentHashWithNewSalt() {
        String a = PasswordUtil.hash("monsoon2026", PasswordUtil.newSalt());
        String b = PasswordUtil.hash("monsoon2026", PasswordUtil.newSalt());
        assertNotEquals(a, b);
    }

    @Test
    public void passwordRule() {
        assertFalse(PasswordUtil.isStrongEnough("short1"));
        assertFalse(PasswordUtil.isStrongEnough("longbutnonumber"));
        assertTrue(PasswordUtil.isStrongEnough("longer1234"));
    }

    @Test
    public void answersIgnoreCaseAndSpaces() {
        assertEquals("ananda college", PasswordUtil.normaliseAnswer("  Ananda   COLLEGE "));
    }
}
