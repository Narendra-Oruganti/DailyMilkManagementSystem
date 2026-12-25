package com.milkapp.util;

import org.mindrot.jbcrypt.BCrypt;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Password hashing with transparent migration from legacy SHA-256 hashes. */
public final class PasswordUtil {
    private static final int BCRYPT_COST = 12;

    private PasswordUtil() { }

    public static String hash(String plain) {
        if (plain == null || plain.isEmpty()) {
            throw new IllegalArgumentException("Password must not be empty");
        }
        return BCrypt.hashpw(plain, BCrypt.gensalt(BCRYPT_COST));
    }

    /**
     * Verifies either a BCrypt hash or the application's legacy SHA-256 hash.
     * Legacy hashes are accepted only so existing accounts can migrate at login.
     */
    public static boolean matches(String plain, String storedHash) {
        if (plain == null || storedHash == null || storedHash.isEmpty()) return false;
        if (storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$") || storedHash.startsWith("$2y$")) {
            try { return BCrypt.checkpw(plain, storedHash); }
            catch (IllegalArgumentException ex) { return false; }
        }
        return constantTimeEquals(sha256(plain), storedHash.toLowerCase());
    }

    public static boolean needsRehash(String storedHash) {
        return storedHash == null || !(storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$") || storedHash.startsWith("$2y$"));
    }

    private static String sha256(String plain) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(plain.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) sb.append(String.format("%02x", b & 0xff));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    private static boolean constantTimeEquals(String left, String right) {
        return MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }
}
