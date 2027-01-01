package com.medicine.medicine;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;


public class HomeFragment extends PatientListFragment {
    @Override
    int layout() {
        return R.layout.fragment_home;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.goshmak_card).setOnClickListener(v -> {
            ManActivity.bottomNavigationView.setSelectedItemId(R.id.add0);
            Motion.push(requireActivity().getSupportFragmentManager().beginTransaction())
                    .replace(R.id.flFragment, new AddFragment())
                    .addToBackStack(null)
                    .commit();
        });
        view.findViewById(R.id.open_address_card).setOnClickListener(v -> askAddress());
    }

    @Override
    public void onStart() {
        super.onStart();
        PrescriptionStore.showOwnName(this, R.id.textView6, "Salam, %s!");
    }

    /** Opens any patient, including another doctor's, but only if the whole address is known. */
    AlertDialog askAddress() {
        return AddressDialog.show(requireActivity(), this::openPatient);
    }
}
