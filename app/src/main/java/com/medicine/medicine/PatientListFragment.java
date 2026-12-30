package com.medicine.medicine;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The signed-in doctor's own patients, with a search box. Tapping one opens their page. */
abstract class PatientListFragment extends Fragment {
    private final List<Patient> patients = new ArrayList<>();
    private String status = "Ýüklenýär...";
    private LinearLayout list;
    private EditText search;
    private ListenerRegistration updates;

    /** Must contain editText (search) and myLinearLayout (list). */
    @LayoutRes
    abstract int layout();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(layout(), container, false);
        list = view.findViewById(R.id.myLinearLayout);
        search = view.findViewById(R.id.editText);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                showPatients();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        return view;
    }

    @Override
    public void onStart() {
        super.onStart();
        showPatients();
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }
        updates = PrescriptionStore.ownPatients().addSnapshotListener(
                MetadataChanges.INCLUDE, (result, error) -> {
                    if (error != null) {
                        Log.w("PatientListFragment", "Could not load patients", error);
                        status = "Maglumat ýüklenmedi!";
                    } else if (result != null
                            && !(result.isEmpty() && result.getMetadata().isFromCache())) {
                        patients.clear();
                        for (DocumentSnapshot document : result) {
                            patients.add(Patient.from(document));
                        }
                        Collections.sort(patients,
                                (a, b) -> a.fullName.compareToIgnoreCase(b.fullName));
                        status = "Entek hassa ýok";
                    }
                    if (getView() != null) {
                        showPatients();
                    }
                });
    }

    @Override
    public void onStop() {
        super.onStop();
        if (updates != null) {
            updates.remove();
            updates = null;
        }
    }

    private void showPatients() {
        list.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(list.getContext());
        for (Patient patient : patients) {
            if (patient.matches(search.getText().toString())) {
                View row = inflater.inflate(R.layout.item_patient, list, false);
                ((TextView) row.findViewById(R.id.patient_name)).setText(patient.fullName);
                ((TextView) row.findViewById(R.id.patient_initial)).setText(patient.initial());
                ((TextView) row.findViewById(R.id.patient_address)).setText(patient.address);
                row.setOnClickListener(v -> openPatient(patient.address));
                list.addView(row);
            }
        }
        if (list.getChildCount() == 0) {
            TextView empty = (TextView) inflater.inflate(R.layout.item_message, list, false);
            empty.setText(patients.isEmpty() ? status : "Hassa tapylmady!");
            list.addView(empty);
        } else if (!patients.isEmpty()) {
            Motion.riseOnce(list);
        }
    }

    void openPatient(String address) {
        Motion.push(getParentFragmentManager().beginTransaction())
                .replace(R.id.flFragment, PatientFragment.of(address))
                .addToBackStack(null)
                .commit();
    }
}
