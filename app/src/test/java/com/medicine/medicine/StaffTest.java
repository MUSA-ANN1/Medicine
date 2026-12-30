package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;

public class StaffTest {
    private static Staff staff(String uid, String name, String email, String adminId) {
        return new Staff(uid, name, email, adminId, Collections.singletonMap(Role.PHARMACY, false));
    }

    @Test
    public void titleFallsBackToEmailThenId() {
        assertEquals("Name", staff("abcdefgh", "Name", "a@example.com", "").title());
        assertEquals("a@example.com", staff("abcdefgh", "", "a@example.com", "").title());
        assertEquals("Adsyz (abcdef)", staff("abcdefgh", "", "", "").title());
        assertEquals("Adsyz (ab)", staff("ab", "", "", "").title());
    }

    @Test
    public void adminsOnlyManageTheirOwnAndUnassignedDoctors() {
        assertTrue(staff("d", "", "", "admin1").isManagedBy("admin1"));
        assertFalse(staff("d", "", "", "admin1").isManagedBy("admin2"));
        assertTrue(staff("d", "", "", "").isManagedBy("admin2"));
    }

    @Test
    public void aLostRoleIsNotTheSameAsNeverHavingIt() {
        Staff person = staff("p", "", "", "");
        assertFalse(person.has(Role.PHARMACY));
        assertTrue(person.lost(Role.PHARMACY));
        assertFalse(person.has(Role.ADMIN));
        assertFalse(person.lost(Role.ADMIN));
    }
}
