package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Checks the password and PIN forms without signing in, so nothing is sent to Firebase. */
@RunWith(AndroidJUnit4.class)
public class PasswordScreenTest {
    @Test
    public void newPasswordMustBeLongEnoughAndRepeated() {
        try (ActivityScenario<UserActivity> scenario = ActivityScenario.launch(UserActivity.class)) {
            scenario.onActivity(activity -> {
                AlertDialog dialog = Passwords.change(activity);
                EditText old = dialog.findViewById(R.id.password_old);
                EditText first = dialog.findViewById(R.id.password_new);
                EditText second = dialog.findViewById(R.id.password_repeat);
                first.setText("short");
                second.setText("other");
                press(dialog);
                assertNotNull(old.getError());
                assertNotNull(first.getError());
                assertNotNull(second.getError());
                old.setText("made-up");
                first.setText("made-up-2");
                second.setText("made-up-2");
                press(dialog);
                assertNull(old.getError());
                assertNull(first.getError());
                assertNull(second.getError());
                dialog.dismiss();
            });
        }
    }

    @Test
    public void forgottenPasswordTakesTheTypedEmailAndStopsABadOne() {
        try (ActivityScenario<login> scenario = ActivityScenario.launch(login.class)) {
            scenario.onActivity(activity -> {
                AlertDialog dialog = Passwords.forgot(activity, "not-an-email");
                EditText email = dialog.findViewById(R.id.input_email);
                assertEquals("not-an-email", email.getText().toString());
                press(dialog);
                assertNotNull(email.getError());
                assertTrue(dialog.isShowing());
                dialog.dismiss();
            });
        }
    }

    @Test
    public void pharmacyNeedsAnAddressAndAPin() {
        try (ActivityScenario<UserActivity> scenario = ActivityScenario.launch(UserActivity.class)) {
            scenario.onActivity(activity -> {
                String[] opened = new String[1];
                AlertDialog dialog = AddressDialog.showWithPin(activity,
                        (address, pin, open) -> opened[0] = address + " " + pin);
                EditText address = dialog.findViewById(R.id.input_address);
                EditText pin = dialog.findViewById(R.id.input_pin);
                address.setText("md 2345 6789 f");
                pin.setText("12345");
                press(dialog);
                assertNull(opened[0]);
                assertNotNull(pin.getError());
                pin.setText("012345");
                press(dialog);
                assertEquals("MD-2345-6789-F 012345", opened[0]);
                dialog.dismiss();
            });
        }
    }

    private static void press(AlertDialog dialog) {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    }
}
