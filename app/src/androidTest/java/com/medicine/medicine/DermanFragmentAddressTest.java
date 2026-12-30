package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class DermanFragmentAddressTest {
    @Test
    public void showsValidAddressAndKeepsItWhenRecreated() {
        try (ActivityScenario<ManActivity> scenario = ActivityScenario.launch(ManActivity.class)) {
            scenario.onActivity(activity -> {
                FragmentManager manager = activity.getSupportFragmentManager();
                DermanFragment first = new DermanFragment();
                show(manager, first);
                String address = shownAddress(first);
                assertTrue(address, PatientAddress.isValid(address));

                Fragment.SavedState state = manager.saveFragmentInstanceState(first);
                DermanFragment restored = new DermanFragment();
                restored.setInitialSavedState(state);
                show(manager, restored);
                assertEquals(address, shownAddress(restored));

                DermanFragment nextPatient = new DermanFragment();
                show(manager, nextPatient);
                assertNotEquals(address, shownAddress(nextPatient));
            });
        }
    }

    private static void show(FragmentManager manager, Fragment fragment) {
        manager.beginTransaction().replace(R.id.flFragment, fragment).commitNow();
    }

    private static String shownAddress(Fragment fragment) {
        TextView view = fragment.requireView().findViewById(R.id.editText6);
        return view.getText().toString();
    }
}
