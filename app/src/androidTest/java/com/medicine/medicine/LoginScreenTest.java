package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.widget.EditText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Checks the login screen without signing in. */
@RunWith(AndroidJUnit4.class)
public class LoginScreenTest {
    @Test
    public void passwordIsClearedOnceSignedIn() {
        try (ActivityScenario<login> scenario = ActivityScenario.launch(login.class)) {
            scenario.onActivity(activity -> {
                EditText email = activity.findViewById(R.id.emailEditText);
                EditText password = activity.findViewById(R.id.passEditText);
                email.setText("test@example.com");
                assertFalse(activity.findViewById(R.id.login_confirm).isEnabled());
                password.setText("made-up");
                assertTrue(activity.findViewById(R.id.login_confirm).isEnabled());
                activity.open(Role.USER);
                assertEquals("", password.getText().toString());
                assertEquals("test@example.com", email.getText().toString());
            });
        }
    }
}
