package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Instrumentation;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.View;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.FileInputStream;
import java.io.IOException;

/** Opens the login sheet from the first page and swipes it, without signing in. */
@RunWith(AndroidJUnit4.class)
public class LoginSheetTest {
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private login sheet;

    @Test
    public void slidesUpStaysOnASmallPullAndClosesOnASwipe() throws IOException {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            View[] page = new View[1];
            scenario.onActivity(activity -> page[0] = activity.findViewById(R.id.main));
            Instrumentation.ActivityMonitor monitor =
                    instrumentation.addMonitor(login.class.getName(), null, false);
            scenario.onActivity(activity -> activity.findViewById(R.id.main_doctor).performClick());
            sheet = (login) monitor.waitForActivityWithTimeout(5000);
            SheetLayout layout = sheet.findViewById(R.id.main);
            waitUntil("open", () -> layout.isShown(0.999f));
            assertTrue("first page moves back", page[0].getScaleX() < 0.94f);

            int[] at = new int[2];
            sheet.findViewById(R.id.textView2).getLocationOnScreen(at);
            swipe(at[1], at[1] + 120, 600);
            waitUntil("back up after a small pull", () -> layout.isShown(0.999f));
            assertTrue(!sheet.isFinishing());

            swipe(at[1], at[1] + 1100, 250);
            waitUntil("closed", () -> sheet.isFinishing());
            waitUntil("first page is back", () -> page[0].getScaleX() > 0.999f);
            assertEquals(Lifecycle.State.RESUMED, resumed(scenario));
        }
    }

    @After
    public void close() {
        login.kar = "";
        if (sheet != null && !sheet.isFinishing()) {
            instrumentation.runOnMainSync(sheet::finish);
        }
    }

    private Lifecycle.State resumed(ActivityScenario<MainActivity> scenario) {
        waitUntil("resumed", () -> scenario.getState() == Lifecycle.State.RESUMED);
        return scenario.getState();
    }

    private void swipe(int from, int to, int milliseconds) throws IOException {
        ParcelFileDescriptor output = instrumentation.getUiAutomation().executeShellCommand(
                "input swipe 540 " + from + " 540 " + to + " " + milliseconds);
        try (FileInputStream stream = new ParcelFileDescriptor.AutoCloseInputStream(output)) {
            while (stream.read() >= 0) {
                // Wait until the swipe has finished.
            }
        }
    }

    interface Check {
        boolean isTrue();
    }

    private static void waitUntil(String what, Check check) {
        for (int i = 0; i < 100; i++) {
            if (check.isTrue()) {
                return;
            }
            SystemClock.sleep(50);
        }
        throw new AssertionError("Timed out: " + what);
    }
}
