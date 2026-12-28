package com.milkapp.filter;

import org.junit.Test;
import static org.junit.Assert.*;

public class AuthFilterTest {
    @Test public void restrictRoleSpecificPages() {
        assertTrue(AuthFilter.canAccess("/admin/dashboard", "ADMIN"));
        assertFalse(AuthFilter.canAccess("/admin/customers", "CUSTOMER"));
        assertTrue(AuthFilter.canAccess("/customer/history", "CUSTOMER"));
        assertFalse(AuthFilter.canAccess("/customer/history", "ADMIN"));
    }

    @Test public void restrictSharedAndUnknownRoutes() {
        assertTrue(AuthFilter.canAccess("/account/password", "ADMIN"));
        assertTrue(AuthFilter.canAccess("/account/password", "CUSTOMER"));
        assertFalse(AuthFilter.canAccess("/account/password", "OTHER"));
        assertFalse(AuthFilter.canAccess("/admin", "ADMIN"));
        assertFalse(AuthFilter.canAccess(null, "CUSTOMER"));
    }
}
