package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;

/** Checks the admins' screens without signing in, so nothing is sent to Firebase. */
@RunWith(AndroidJUnit4.class)
public class AdminScreenTest {
    private static final Staff WAITING =
            new Staff("w", "Waiting", "w@example.com", "", Collections.emptyMap());
    private static final Staff DOCTOR = new Staff("d", "Doctor", "d@example.com", "a",
            Collections.singletonMap(Role.DOCTOR, true));
    private static final Staff ADMIN = new Staff("a", "Admin", "a@example.com", "",
            Collections.singletonMap(Role.ADMIN, true));
    private static final Staff PHARMACY = new Staff("p", "Pharmacy", "p@example.com", "",
            Collections.singletonMap(Role.PHARMACY, true));
    private static final Staff CLOSED = new Staff("c", "Closed", "c@example.com", "",
            Collections.singletonMap(Role.PHARMACY, false));

    @Test
    public void adminSeesRequestsAndDoctorsOnly() {
        try (ActivityScenario<AdminActivity> scenario = ActivityScenario.launch(AdminActivity.class)) {
            scenario.onActivity(activity -> {
                activity.show(Collections.singletonList(WAITING), Collections.singletonList(DOCTOR));
                ViewGroup list = activity.findViewById(R.id.admin_list);
                assertEquals(4, list.getChildCount());
                assertEquals("Arzalar (1)", ((TextView) list.getChildAt(0)).getText().toString());
                assertEquals("Waiting", name(list, 1));
                assertEquals("Lukmanlarym (1)", ((TextView) list.getChildAt(2)).getText().toString());
                assertEquals("Doctor", name(list, 3));

                for (AlertDialog dialog : new AlertDialog[]{activity.askAboutRequest(WAITING),
                        activity.doctorDialog(DOCTOR), activity.confirmRemove(DOCTOR),
                        activity.confirmUnlink("MD-2345-6789-F")}) {
                    assertTrue(dialog.isShowing());
                    dialog.dismiss();
                }
            });
        }
    }

    @Test
    public void ultraAdminSeesPharmaciesAndAdminsButNoDoctors() {
        try (ActivityScenario<UltraActivity> scenario = ActivityScenario.launch(UltraActivity.class)) {
            scenario.onActivity(activity -> {
                activity.show(Arrays.asList(CLOSED, DOCTOR, ADMIN, PHARMACY));
                ViewGroup list = activity.findViewById(R.id.ultra_list);
                assertEquals(5, list.getChildCount());
                assertEquals("Pharmacy", name(list, 1));
                assertEquals("Closed", name(list, 2));
                assertEquals("Admin", name(list, 4));
                for (int id : new int[]{R.id.ultra_pharmacies, R.id.ultra_admins, R.id.ultra_doctors}) {
                    assertEquals("1", ((TextView) activity.findViewById(id)).getText().toString());
                }
                AlertDialog remove = activity.askAccess(ADMIN, Role.ADMIN, 1);
                assertEquals("Rugsady aýyr",
                        remove.getButton(AlertDialog.BUTTON_NEGATIVE).getText().toString());
                remove.dismiss();
                AlertDialog restore = activity.askAccess(CLOSED, Role.PHARMACY, -1);
                assertEquals("Rugsady gaýtar",
                        restore.getButton(AlertDialog.BUTTON_NEGATIVE).getText().toString());
                restore.dismiss();
            });
        }
    }

    @Test
    public void newAccountFormStopsBadInput() {
        try (ActivityScenario<UltraActivity> scenario = ActivityScenario.launch(UltraActivity.class)) {
            scenario.onActivity(activity -> {
                String[] saved = new String[1];
                AlertDialog dialog = activity.accountForm(Role.PHARMACY,
                        (name, email, password, d) -> saved[0] = name + "|" + email + "|" + password);
                EditText email = dialog.findViewById(R.id.account_email);
                EditText password = dialog.findViewById(R.id.account_password);
                ((EditText) dialog.findViewById(R.id.account_name)).setText("New");
                email.setText("new");
                password.setText("12345");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertNull(saved[0]);
                assertNotNull(email.getError());
                assertNotNull(password.getError());
                email.setText("new@example.com");
                password.setText("made-up");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("New|new@example.com|made-up", saved[0]);
                dialog.dismiss();
            });
        }
    }

    @Test
    public void requestNeedsAName() {
        try (ActivityScenario<login> scenario = ActivityScenario.launch(login.class)) {
            scenario.onActivity(activity -> {
                String[] sent = new String[1];
                AlertDialog dialog = activity.askName(name -> sent[0] = name);
                EditText input = dialog.findViewById(R.id.input_full_name);
                input.setText("  ");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertNull(sent[0]);
                assertNotNull(input.getError());
                input.setText(" Test Name ");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("Test Name", sent[0]);
            });
        }
    }

    private static String name(ViewGroup list, int index) {
        return ((TextView) list.getChildAt(index).findViewById(R.id.staff_name)).getText().toString();
    }
}
