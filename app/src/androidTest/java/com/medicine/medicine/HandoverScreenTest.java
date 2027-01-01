package com.medicine.medicine;

import android.widget.RadioGroup;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/** Checks the handover screen without signing in, so nothing is sent to Firebase. */
@RunWith(AndroidJUnit4.class)
public class HandoverScreenTest {
    private static List<Prescription> prescriptions(Integer... given) {
        return Collections.singletonList(new Prescription("new", new Date(), Arrays.asList(
                new Medicine("One", 1, 0), new Medicine("Two", 2, 1)), Arrays.asList(given)));
    }

    @Test
    public void offersOnlyWhatWasNotGiven() {
        try (ActivityScenario<HandoverActivity> scenario = ActivityScenario.launch(
                HandoverActivity.intent(ApplicationProvider.getApplicationContext(),
                        "MD-2345-6789-F"))) {
            scenario.onActivity(activity -> {
                ViewGroup list = activity.findViewById(R.id.handover_list);
                activity.showPatient("Test Patient");
                assertTrue("nothing before it loads", list.getChildAt(0) instanceof TextView);

                activity.show(prescriptions(1));
                assertEquals(1, list.getChildCount());
                ViewGroup rows = list.findViewById(R.id.prescription_medicines);
                assertEquals(View.VISIBLE,
                        rows.getChildAt(0).findViewById(R.id.give_button).getVisibility());
                assertEquals(View.GONE,
                        rows.getChildAt(1).findViewById(R.id.give_button).getVisibility());

                activity.saving.add("new_0");
                activity.show(prescriptions(1));
                TextView saving = list.findViewById(R.id.give_button);
                assertEquals("Garaşyň...", saving.getText().toString());
                assertFalse(saving.isEnabled());
                activity.saving.clear();
                activity.show(prescriptions(1));
                TextView again = list.findViewById(R.id.give_button);
                assertEquals("Bermek", again.getText().toString());
                assertTrue(again.isEnabled());

                Prescription prescription = prescriptions(1).get(0);
                AlertDialog dialog = activity.confirm(prescription, prescription.medicines.get(0));
                assertTrue(dialog.isShowing());
                dialog.dismiss();
                assertNull("no stock to choose from", dialog.findViewById(R.id.give_products));

                activity.products = Arrays.asList(new Product("a", "One 500 mg", 100, 7),
                        new Product("b", "One", 100, 0), new Product("c", "Oneness", 100, 7));
                dialog = activity.confirm(prescription, prescription.medicines.get(0));
                RadioGroup choices = dialog.findViewById(R.id.give_products);
                assertEquals("one that fits, or none", 2, choices.getChildCount());
                assertEquals("One 500 mg  (7 → 6)",
                        ((TextView) choices.getChildAt(0)).getText().toString());
                dialog.dismiss();

                activity.show(Collections.emptyList());
                assertEquals("Berilmeli derman ýok",
                        ((TextView) list.getChildAt(0)).getText().toString());
            });
        }
    }
}
