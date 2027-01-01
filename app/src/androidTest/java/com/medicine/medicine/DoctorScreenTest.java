package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;

/** Walks through the doctor's patient page without signing in, so nothing reaches Firebase. */
@RunWith(AndroidJUnit4.class)
public class DoctorScreenTest {
    private static final String ADDRESS = "MD-2345-6789-F";

    @Test
    public void opensPatientByAddressAndPrescribesForThem() {
        try (ActivityScenario<ManActivity> scenario = ActivityScenario.launch(ManActivity.class)) {
            scenario.onActivity(activity -> {
                FragmentManager manager = activity.getSupportFragmentManager();
                HomeFragment home = new HomeFragment();
                manager.beginTransaction().replace(R.id.flFragment, home).commitNow();

                AlertDialog dialog = home.askAddress();
                EditText input = dialog.findViewById(R.id.input_address);
                input.setText("MD-2345-6789-G");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertNotNull("typo in address", input.getError());
                assertTrue(dialog.isShowing());
                input.setText("md 2345 6789 f");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                manager.executePendingTransactions();
                PatientFragment page = (PatientFragment) current(manager);
                assertEquals(ADDRESS, text(page, R.id.patient_address));
                assertFalse(page.requireView().findViewById(R.id.patient_prescribe).isEnabled());

                page.showPatient(new Patient(ADDRESS, "Test Patient", "2010-10-05", "A B", "male"));
                page.showHistory(Collections.singletonList(new Prescription("p", new Date(),
                        Arrays.asList(new Medicine("One", 1, 0), new Medicine("Two", 2, 1)))),
                        Collections.singletonMap("p_1", new Given("Pharmacy", null)));
                ViewGroup rows = page.requireView().findViewById(R.id.prescription_medicines);
                assertEquals(2, rows.getChildCount());
                assertEquals(View.GONE, rows.getChildAt(0)
                        .findViewById(R.id.medicine_given).getVisibility());
                assertEquals(View.VISIBLE, rows.getChildAt(1)
                        .findViewById(R.id.medicine_given).getVisibility());

                page.requireView().findViewById(R.id.patient_prescribe).performClick();
                manager.executePendingTransactions();
                DermanFragment form = (DermanFragment) current(manager);
                assertEquals(ADDRESS, text(form, R.id.editText6));

                form.openPatient();
                manager.executePendingTransactions();
                assertTrue(current(manager) instanceof PatientFragment);
            });
        }
    }

    @Test
    public void newPatientFormIsGoneAfterSaving() {
        try (ActivityScenario<ManActivity> scenario = ActivityScenario.launch(ManActivity.class)) {
            scenario.onActivity(activity -> {
                FragmentManager manager = activity.getSupportFragmentManager();
                DermanFragment form = new DermanFragment();
                manager.beginTransaction().replace(R.id.flFragment, form)
                        .addToBackStack(null).commit();
                manager.executePendingTransactions();
                form.openPatient();
                manager.executePendingTransactions();
                assertTrue(current(manager) instanceof PatientFragment);
                manager.popBackStackImmediate();
                assertTrue("Back must not reopen the form", current(manager) instanceof HomeFragment);
            });
        }
    }

    @Test
    public void tableShowsRealPricesAndTotal() {
        try (ActivityScenario<ManActivity> scenario = ActivityScenario.launch(ManActivity.class)) {
            scenario.onActivity(activity -> {
                FragmentManager manager = activity.getSupportFragmentManager();
                DermanFragment form = DermanFragment.forPatient(ADDRESS);
                manager.beginTransaction().replace(R.id.flFragment, form).commitNow();
                DermanFragment.Line known = new DermanFragment.Line(new Medicine("One", 2));
                known.offer = new Offer(new Product("1", "One", 1550, 9), "Pharmacy", "", "");
                form.lines.add(known);
                form.showLines();
                assertEquals("Jemi bahasy: 31 TMT", text(form, R.id.total_price));
                form.lines.add(new DermanFragment.Line(new Medicine("Two", 1)));
                form.showLines();
                assertEquals("Jemi bahasy: 31+ TMT", text(form, R.id.total_price));
            });
        }
    }

    @Test
    public void profileSignsOutAndShowsNoButtonsThatDoNothing() {
        try (ActivityScenario<ManActivity> scenario = ActivityScenario.launch(ManActivity.class)) {
            scenario.onActivity(activity -> {
                FragmentManager manager = activity.getSupportFragmentManager();
                manager.executePendingTransactions();
                Fragment home = current(manager);
                assertEquals(View.GONE, home.requireView().findViewById(R.id.filter_card).getVisibility());
                ProfileFragment profile = new ProfileFragment();
                manager.beginTransaction().replace(R.id.flFragment, profile).commitNow();
                View page = profile.requireView();
                assertEquals(View.GONE, page.findViewById(R.id.language_card).getVisibility());
                assertEquals(View.GONE, page.findViewById(R.id.delete_account_card).getVisibility());
                page.findViewById(R.id.sign_out).performClick();
                assertTrue(activity.isFinishing());
            });
        }
    }

    @Test
    public void nextDoctorGetsAFreshPatientList() {
        Fragment[] homes = new Fragment[2];
        for (int i = 0; i < 2; i++) {
            int visit = i;
            try (ActivityScenario<ManActivity> scenario = ActivityScenario.launch(ManActivity.class)) {
                scenario.onActivity(activity -> {
                    activity.getSupportFragmentManager().executePendingTransactions();
                    homes[visit] = current(activity.getSupportFragmentManager());
                });
            }
        }
        assertNotSame(homes[0], homes[1]);
    }

    private static Fragment current(FragmentManager manager) {
        return manager.findFragmentById(R.id.flFragment);
    }

    private static String text(Fragment fragment, int id) {
        return ((TextView) fragment.requireView().findViewById(id)).getText().toString();
    }
}
