package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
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
import java.util.Date;

/** Checks the patient's screens without signing in, so nothing is sent to Firebase. */
@RunWith(AndroidJUnit4.class)
public class UserScreenTest {
    @Test
    public void onlyDoctorsAndPatientsCanSignUpAndThePasswordIsAskedTwice() {
        for (String kar : new String[]{"l", "d", "u"}) {
            login.kar = kar;
            try (ActivityScenario<login> scenario = ActivityScenario.launch(login.class)) {
                scenario.onActivity(activity -> {
                    View signUp = activity.findViewById(R.id.sign_up);
                    assertEquals(kar, "d".equals(kar) ? View.GONE : View.VISIBLE,
                            signUp.getVisibility());
                    if ("l".equals(kar)) {
                        activity.c.setChecked(true);
                        assertEquals("admin", View.GONE, signUp.getVisibility());
                    }
                    boolean[] matched = new boolean[1];
                    AlertDialog dialog = activity.repeatPassword("made-up", () -> matched[0] = true);
                    EditText input = dialog.findViewById(R.id.input_password);
                    input.setText("made-op");
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                    assertFalse(matched[0]);
                    assertNotNull(input.getError());
                    input.setText("made-up");
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                    assertTrue(matched[0]);
                });
            } finally {
                login.kar = "";
            }
        }
    }

    @Test
    public void linkFormStopsBadInput() {
        try (ActivityScenario<UserActivity> scenario = ActivityScenario.launch(UserActivity.class)) {
            scenario.onActivity(activity -> {
                activity.showForm();
                EditText address = activity.findViewById(R.id.link_address);
                EditText birthDate = activity.findViewById(R.id.link_birth_date);
                address.setText("MD-2345-6789-G");
                EditText pin = activity.findViewById(R.id.link_pin);
                pin.setText("12345");
                birthDate.setText("31.02.2010");
                activity.findViewById(R.id.link_button).performClick();
                assertNotNull(address.getError());
                assertNotNull(pin.getError());
                assertNotNull(birthDate.getError());
            });
        }
    }

    @Test
    public void patientSeesWhatIsNeededThenHistoryAndCannotPrescribe() {
        try (ActivityScenario<UserActivity> scenario = ActivityScenario.launch(UserActivity.class)) {
            scenario.onActivity(activity -> {
                activity.showPatient("MD-2345-6789-F");
                PatientFragment page = (PatientFragment) activity.getSupportFragmentManager()
                        .findFragmentById(R.id.flFragment);
                page.showPatient(new Patient("MD-2345-6789-F", "Test Patient", "2010-10-05",
                        "A B", "male"));
                assertEquals(View.GONE, page.requireView()
                        .findViewById(R.id.patient_prescribe).getVisibility());
                page.showHistory(Arrays.asList(
                        new Prescription("done", new Date(),
                                Collections.singletonList(new Medicine("One", 1, 0))),
                        new Prescription("open", new Date(),
                                Collections.singletonList(new Medicine("Two", 1, 0)))),
                        Collections.singletonMap("done_0", new Given("Pharmacy", new Date())));
                ViewGroup list = page.requireView().findViewById(R.id.patient_history);
                assertEquals(4, list.getChildCount());
                assertEquals("Almaly dermanlar", text(list.getChildAt(0)));
                assertEquals("Two  × 1", text(list.getChildAt(1).findViewById(R.id.medicine_name)));
                assertEquals("Taryh", text(list.getChildAt(2)));
                assertEquals("One  × 1", text(list.getChildAt(3).findViewById(R.id.medicine_name)));
            });
        }
    }

    private static String text(View view) {
        return ((TextView) view).getText().toString();
    }
}
