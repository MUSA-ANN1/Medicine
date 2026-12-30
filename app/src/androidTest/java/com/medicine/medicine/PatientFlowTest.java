package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.widget.CheckBox;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Walks through the doctor's screens without signing in, so nothing is sent to Firebase. */
@RunWith(AndroidJUnit4.class)
public class PatientFlowTest {
    @Test
    public void badFormDataIsStoppedAndGoodDataContinues() {
        try (ActivityScenario<ManActivity> scenario = ActivityScenario.launch(ManActivity.class)) {
            scenario.onActivity(activity -> {
                FragmentManager manager = activity.getSupportFragmentManager();
                AddFragment form = new AddFragment();
                manager.beginTransaction().replace(R.id.flFragment, form).commitNow();
                type(form, R.id.ady, "Test");
                type(form, R.id.familiya, "Patient");
                type(form, R.id.doglan, "31.02.2020");
                type(form, R.id.yer, "Balkan");
                ((CheckBox) form.requireView().findViewById(R.id.checkBox_A)).setChecked(true);

                submit(form, manager);
                assertTrue("one-word place", current(manager) instanceof AddFragment);
                type(form, R.id.yer, "Balkan Balkanabat");
                submit(form, manager);
                assertTrue("impossible date", current(manager) instanceof AddFragment);
                type(form, R.id.doglan, "05.10.2010");
                submit(form, manager);
                assertTrue("valid form", current(manager) instanceof DermanFragment);
                assertEquals("2010-10-05", DermanFragment.doglan);
                assertEquals("Balkanabat", DermanFragment.saher);

                DermanFragment prescription = (DermanFragment) current(manager);
                click(prescription, R.id.button, manager);
                assertTrue("no medicine", current(manager) instanceof DermanFragment);
                click(prescription, R.id.ok_d, manager);
                assertTrue("blank medicine", prescription.lines.isEmpty());
                type(prescription, R.id.editText3, "Test medicine");
                click(prescription, R.id.ok_d, manager);
                assertEquals(1, prescription.lines.size());
            });
        }
    }

    private static void type(Fragment fragment, int id, String text) {
        ((TextView) fragment.requireView().findViewById(id)).setText(text);
    }

    private static void submit(Fragment form, FragmentManager manager) {
        click(form, R.id.button_d, manager);
    }

    private static void click(Fragment fragment, int id, FragmentManager manager) {
        fragment.requireView().findViewById(id).performClick();
        manager.executePendingTransactions();
    }

    private static Fragment current(FragmentManager manager) {
        return manager.findFragmentById(R.id.flFragment);
    }
}
