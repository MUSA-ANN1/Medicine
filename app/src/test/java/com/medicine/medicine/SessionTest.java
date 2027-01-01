package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class SessionTest {
    @Test
    public void continuesOnlyForTheSameAccount() {
        assertEquals(Role.PHARMACY, Session.roleOf("a", "a", "PHARMACY"));
        assertNull("another account", Session.roleOf("b", "a", "PHARMACY"));
        assertNull("logged in before this was saved", Session.roleOf("a", null, null));
        assertNull("unknown role", Session.roleOf("a", "a", "NURSE"));
    }

    @Test
    public void everyRoleHasItsOwnScreen() {
        assertEquals(ManActivity.class, Session.screen(Role.DOCTOR));
        assertEquals(PharmacyActivity.class, Session.screen(Role.PHARMACY));
        assertEquals(AdminActivity.class, Session.screen(Role.ADMIN));
        assertEquals(UltraActivity.class, Session.screen(Role.ULTRA));
        assertEquals(UserActivity.class, Session.screen(Role.USER));
    }
}
