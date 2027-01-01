package com.medicine.medicine;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * A patient's details and everything any doctor has prescribed them, newest first. Patients see
 * the same page without the button, with the medicines they still need on top.
 */
public class PatientFragment extends Fragment {
    private static final String ARG_ADDRESS = "address";
    private static final String ARG_OWN = "own";

    private final List<ListenerRegistration> updates = new ArrayList<>();
    private String fullName;
    /** Null until loaded. */
    private List<Prescription> prescriptions;
    private Map<String, Given> given = Collections.emptyMap();

    static PatientFragment of(String address) {
        Bundle args = new Bundle();
        args.putString(ARG_ADDRESS, address);
        PatientFragment fragment = new PatientFragment();
        fragment.setArguments(args);
        return fragment;
    }

    /** The page as the patient sees it. */
    static PatientFragment own(String address) {
        PatientFragment fragment = of(address);
        fragment.requireArguments().putBoolean(ARG_OWN, true);
        return fragment;
    }

    private boolean isOwn() {
        return requireArguments().getBoolean(ARG_OWN);
    }

    private String address() {
        return requireArguments().getString(ARG_ADDRESS);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_patient, container, false);
        ((TextView) view.findViewById(R.id.patient_address)).setText(address());
        view.findViewById(R.id.patient_prescribe).setVisibility(isOwn() ? View.GONE : View.VISIBLE);
        view.findViewById(R.id.patient_prescribe).setOnClickListener(v ->
                Motion.push(getParentFragmentManager().beginTransaction())
                        .replace(R.id.flFragment, DermanFragment.forPatient(address()))
                        .addToBackStack(null)
                        .commit());
        view.findViewById(R.id.patient_new_pin).setOnClickListener(v -> confirmNewPin());
        view.findViewById(R.id.patient_qr).setOnClickListener(v ->
                Qr.show(requireContext(), address()));
        view.findViewById(R.id.patient_compare).setOnClickListener(v ->
                OffersDialog.compare(requireActivity(), waiting()));
        view.findViewById(R.id.patient_new_pin).setEnabled(false);
        return view;
    }

    private void confirmNewPin() {
        new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle("Täze PIN")
                .setMessage("Täze PIN döredilsinmi? Köne PIN mundan soň işlemez.")
                .setPositiveButton("Döret", (dialog, which) -> newPin())
                .setNegativeButton("Goýbolsun", null)
                .show();
    }

    AlertDialog confirmCancel(Prescription prescription) {
        return new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle("Resepti ýatyrmak")
                .setMessage("Dermanhanalar bu resept boýunça derman berip bilmez. "
                        + "Muny yzyna alyp bolmaýar.")
                .setPositiveButton("Ýatyr", (dialog, which) -> cancel(prescription))
                .setNegativeButton("Goýbolsun", null)
                .show();
    }

    private void cancel(Prescription prescription) {
        PrescriptionStore.cancel(address(), prescription.id).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Log.w("PatientFragment", "Could not cancel", task.getException());
            }
            if (getContext() != null) {
                Toast.makeText(requireContext(), task.isSuccessful() ? "Resept ýatyryldy"
                        : PrescriptionStore.isDenied(task.getException())
                        ? "Bolmady: derman eýýäm berlen bolmagy mümkin."
                        : "Ýatda saklanmady, täzeden synanyşyň!", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void newPin() {
        View button = requireView().findViewById(R.id.patient_new_pin);
        button.setEnabled(false);
        String pin = Pin.generate();
        PrescriptionStore.savePin(address(), fullName, pin).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Log.w("PatientFragment", "Could not save the PIN", task.getException());
            }
            if (getView() == null) {
                return;
            }
            button.setEnabled(true);
            if (task.isSuccessful()) {
                Pin.show(requireContext(), address(), pin);
            } else {
                Toast.makeText(requireContext(), "Ýatda saklanmady, täzeden synanyşyň!",
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }
        updates.add(PrescriptionStore.patient(address()).addSnapshotListener(
                MetadataChanges.INCLUDE, (document, error) -> {
                    if (getView() == null) {
                        return;
                    }
                    if (error != null) {
                        Log.w("PatientFragment", "Could not load the patient", error);
                        showNoPatient("Maglumat ýüklenmedi!");
                    } else if (document != null && document.exists()) {
                        showPatient(Patient.from(document));
                    } else if (document != null && !document.getMetadata().isFromCache()) {
                        showNoPatient("Hassa tapylmady!");
                    }
                }));
        updates.add(PrescriptionStore.prescriptions(address()).addSnapshotListener(
                MetadataChanges.INCLUDE, (result, error) -> {
                    if (getView() == null) {
                        return;
                    }
                    if (error != null) {
                        Log.w("PatientFragment", "Could not load the history", error);
                        showMessage("Maglumat ýüklenmedi!");
                    } else if (result != null
                            && !(result.isEmpty() && result.getMetadata().isFromCache())) {
                        showHistory(Prescription.fromAll(result), given);
                    }
                }));
        updates.add(PrescriptionStore.given(address()).addSnapshotListener((result, error) -> {
            if (getView() == null) {
                return;
            }
            if (error != null) {
                Log.w("PatientFragment", "Could not load what was given", error);
                Toast.makeText(requireContext(), "Berlen dermanlar ýüklenmedi!",
                        Toast.LENGTH_SHORT).show();
            } else if (result != null) {
                showHistory(prescriptions, Given.fromAll(result));
            }
        }));
    }

    @Override
    public void onStop() {
        super.onStop();
        for (ListenerRegistration update : updates) {
            update.remove();
        }
        updates.clear();
    }

    private LinearLayout history() {
        return requireView().findViewById(R.id.patient_history);
    }

    void showPatient(Patient patient) {
        fullName = patient.fullName;
        ((TextView) requireView().findViewById(R.id.patient_name)).setText(patient.fullName);
        ((TextView) requireView().findViewById(R.id.patient_details)).setText(patient.details());
        setCanPrescribe(true);
    }

    private void showNoPatient(String message) {
        ((TextView) requireView().findViewById(R.id.patient_name)).setText(message);
        setCanPrescribe(false);
    }

    private void setCanPrescribe(boolean can) {
        View button = requireView().findViewById(R.id.patient_prescribe);
        button.setEnabled(can);
        button.setAlpha(can ? 1 : 0.4f);
        requireView().findViewById(R.id.patient_new_pin).setEnabled(can);
    }

    private void showMessage(String message) {
        history().removeAllViews();
        TextView text = (TextView) getLayoutInflater()
                .inflate(R.layout.item_message, history(), false);
        text.setText(message);
        history().addView(text);
    }

    /** Prescriptions are null while they are still loading. */
    void showHistory(List<Prescription> prescriptions, Map<String, Given> given) {
        this.prescriptions = prescriptions;
        this.given = given;
        if (prescriptions == null) {
            return;
        }
        requireView().findViewById(R.id.patient_compare).setVisibility(
                waiting().isEmpty() ? View.GONE : View.VISIBLE);
        if (prescriptions.isEmpty()) {
            showMessage("Entek derman ýazylmady");
            return;
        }
        history().removeAllViews();
        if (!isOwn()) {
            for (Prescription prescription : prescriptions) {
                addPrescription(prescription);
            }
            Motion.riseOnce(history());
            return;
        }
        addSection("Almaly dermanlar", true);
        addSection("Taryh", false);
        Motion.riseOnce(history());
    }

    /** Every medicine that no pharmacy has given yet. */
    private List<Medicine> waiting() {
        List<Medicine> waiting = new ArrayList<>();
        for (Prescription prescription : prescriptions) {
            for (Medicine medicine : prescription.medicines) {
                if (!prescription.cancelled
                        && !given.containsKey(prescription.givenId(medicine))) {
                    waiting.add(medicine);
                }
            }
        }
        return waiting;
    }

    private void addSection(String title, boolean waiting) {
        boolean first = true;
        for (Prescription prescription : prescriptions) {
            if (prescription.isWaiting(given) == waiting) {
                if (first) {
                    TextView heading = (TextView) getLayoutInflater()
                            .inflate(R.layout.item_heading, history(), false);
                    heading.setText(title);
                    history().addView(heading);
                    first = false;
                }
                addPrescription(prescription);
            }
        }
    }

    private void addPrescription(Prescription prescription) {
        View card = getLayoutInflater().inflate(R.layout.item_prescription, history(), false);
        ((TextView) card.findViewById(R.id.prescription_date)).setText(prescription.heading());
        LinearLayout rows = card.findViewById(R.id.prescription_medicines);
        for (Medicine medicine : prescription.medicines) {
            View row = getLayoutInflater().inflate(R.layout.item_medicine, rows, false);
            ((TextView) row.findViewById(R.id.medicine_name)).setText(medicine.label());
            Given record = given.get(prescription.givenId(medicine));
            if (record != null) {
                TextView status = row.findViewById(R.id.medicine_given);
                status.setText(record.describe());
                status.setVisibility(View.VISIBLE);
            }
            TextView note = row.findViewById(R.id.medicine_note_text);
            note.setText(medicine.note);
            note.setVisibility(medicine.note.isEmpty() ? View.GONE : View.VISIBLE);
            row.setOnClickListener(v -> OffersDialog.show(requireActivity(), medicine, null));
            // Reminders are for the person who takes the medicine, on their own phone.
            View remind = row.findViewById(R.id.medicine_remind);
            remind.setVisibility(isOwn() && !prescription.cancelled ? View.VISIBLE : View.GONE);
            remind.setOnClickListener(v -> ReminderDialog.show(requireActivity(), medicine));
            rows.addView(row);
        }
        View cancel = card.findViewById(R.id.prescription_cancel);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        cancel.setVisibility(!isOwn() && user != null && prescription.canCancel(user.getUid(), given)
                ? View.VISIBLE : View.GONE);
        cancel.setOnClickListener(v -> confirmCancel(prescription));
        card.setAlpha(prescription.cancelled ? 0.6f : 1);
        history().addView(card);
    }
}
