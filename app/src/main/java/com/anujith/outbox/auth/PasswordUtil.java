package com.anujith.outbox.auth;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Password hashing with PBKDF2 + a random salt.
 * Passwords and security answers are never saved as plain text.
 */
public final class PasswordUtil {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 100_000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_BYTES = 16;

    private PasswordUtil() {
    }

    public static String newSalt() {
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hash(String secret, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(secret.toCharArray(),
                    Base64.getDecoder().decode(salt), ITERATIONS, KEY_LENGTH);
            byte[] key = SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(key);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Hashing not available", e);
        }
    }

    public static boolean verify(String secret, String salt, String expectedHash) {
        byte[] actual = Base64.getDecoder().decode(hash(secret, salt));
        byte[] expected = Base64.getDecoder().decode(expectedHash);
        // constant-time compare
        return MessageDigest.isEqual(actual, expected);
    }

    /** At least 8 characters with at least one number. */
    public static boolean isStrongEnough(String password) {
        if (password == null || password.length() < 8) return false;
        for (char c : password.toCharArray()) {
            if (Character.isDigit(c)) return true;
        }
        return false;
    }

    /** Answers are compared case-insensitively and ignore extra spaces. */
    public static String normaliseAnswer(String answer) {
        return answer.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
