package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Test;

public class RoleTest {
    @Test
    public void startScreenButtonsAskForTheRightRole() {
        assertEquals(Role.DOCTOR, Role.forLogin("l", false));
        assertEquals(Role.ADMIN, Role.forLogin("l", true));
        assertEquals(Role.PHARMACY, Role.forLogin("d", false));
        assertEquals(Role.USER, Role.forLogin("u", false));
    }

    @Test
    public void adminTickOnlyCountsOnTheDoctorLogin() {
        assertEquals(Role.PHARMACY, Role.forLogin("d", true));
        assertEquals(Role.USER, Role.forLogin("u", true));
    }

    @Test
    public void everyRoleExceptUserNeedsApproval() {
        for (Role role : Role.values()) {
            if (role != Role.USER) {
                assertNotNull(role.name(), role.field);
            }
        }
    }
}
