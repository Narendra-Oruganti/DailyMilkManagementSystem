package com.milkapp.util;

import org.junit.Test;
import static org.junit.Assert.*;

public class PasswordUtilTest {
    private static final String LEGACY_HASH = "d73b2d330e30d7e5a173688de4ab5fd821a176a95ba2a6936d6e82d5dc8d8bd5";

    @Test public void verifiesLegacySha256Hash() {
        assertTrue(PasswordUtil.matches("legacy-test", LEGACY_HASH));
        assertFalse(PasswordUtil.matches("wrong-value", LEGACY_HASH));
        assertTrue(PasswordUtil.needsRehash(LEGACY_HASH));
    }

    @Test public void hashesAndVerifiesWithBcrypt() {
        String hash = PasswordUtil.hash("a-strong-test-password");
        assertTrue(hash.startsWith("$2a$"));
        assertFalse(PasswordUtil.needsRehash(hash));
        assertTrue(PasswordUtil.matches("a-strong-test-password", hash));
        assertFalse(PasswordUtil.matches("wrong-password", hash));
    }

    @Test public void rejectsNullAndEmptyValues() {
        assertFalse(PasswordUtil.matches(null, LEGACY_HASH));
        assertFalse(PasswordUtil.matches("legacy-test", null));
        assertFalse(PasswordUtil.matches("legacy-test", ""));
    }
}
