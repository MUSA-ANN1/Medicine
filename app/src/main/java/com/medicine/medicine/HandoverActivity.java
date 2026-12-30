package com.medicine.medicine;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.MetadataChanges;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What a pharmacy still has to give a patient. Opened after the patient's PIN was entered; the
 * server then lets this pharmacy read the name and the unfinished prescriptions for an hour.
 */
public class HandoverActivity extends AppCompatActivity {
    private static final String TAG = "HandoverActivity";
    private static final String EXTRA_ADDRESS = "address";
    /** The hour is over, or the prescription was finished by another pharmacy. */
    private static final String NO_ACCESS = "Rugsat gutardy. PIN-i täzeden ýazyň.";

    /** IDs of records being saved, so that a second tap does nothing. */
    final Set<String> saving = new HashSet<>();
    /** Null until loaded; nothing can be given before that. */
    private List<Prescription> prescriptions;
    private boolean patientFound;
    private String address;

    static Intent intent(Context context, String address) {
        return new Intent(context, HandoverActivity.class).putExtra(EXTRA_ADDRESS, address);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        address = getIntent().getStringExtra(EXTRA_ADDRESS);
        if (address == null) {
            finish();
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_handover);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        ((TextView) findViewById(R.id.handover_address)).setText(address);
        findViewById(R.id.handover_close).setOnClickListener(v -> finish());
        showMessage("Ýüklenýär...");
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (isFinishing() || FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }
        // The listeners stop by themselves when the screen is no longer visible.
        PrescriptionStore.card(address).addSnapshotListener(this, MetadataChanges.INCLUDE,
                (document, error) -> {
                    if (error != null) {
                        loadFailed(error);
                    } else if (document != null && document.exists()) {
                        showPatient(document.getString("fullName"));
                    } else if (document != null && !document.getMetadata().isFromCache()) {
                        patientFound = false;
                        showName("Hassa tapylmady!");
                        showMessage("Salgyny barlaň");
                    }
                });
        PrescriptionStore.activePrescriptions(address).addSnapshotListener(this,
                MetadataChanges.INCLUDE,
                (result, error) -> {
                    if (error != null) {
                        loadFailed(error);
                    } else if (result != null
                            && !(result.isEmpty() && result.getMetadata().isFromCache())) {
                        List<Prescription> loaded = Prescription.fromAll(result);
                        Prescription.sortNewestFirst(loaded);
                        show(loaded);
                    }
                });
    }

    void showPatient(String name) {
        patientFound = true;
        showName(name);
        show(prescriptions);
    }

    private void showName(String name) {
        ((TextView) findViewById(R.id.handover_name)).setText(name);
    }

    void show(List<Prescription> prescriptions) {
        this.prescriptions = prescriptions;
        if (!patientFound || prescriptions == null) {
            return;
        }
        list().removeAllViews();
        for (Prescription prescription : prescriptions) {
            addPrescription(prescription);
        }
        if (list().getChildCount() == 0) {
            showMessage("Berilmeli derman ýok");
        } else {
            Motion.riseOnce(list());
        }
    }

    private void addPrescription(Prescription prescription) {
        View card = getLayoutInflater().inflate(R.layout.item_prescription, list(), false);
        ((TextView) card.findViewById(R.id.prescription_date)).setText(prescription.date());
        LinearLayout rows = card.findViewById(R.id.prescription_medicines);
        for (Medicine medicine : prescription.medicines) {
            View row = getLayoutInflater().inflate(R.layout.item_give, rows, false);
            ((TextView) row.findViewById(R.id.give_name)).setText(medicine.label());
            TextView status = row.findViewById(R.id.give_status);
            TextView button = row.findViewById(R.id.give_button);
            String id = prescription.givenId(medicine);
            if (prescription.givenItems.contains(medicine.index)) {
                status.setText("Berildi");
                status.setVisibility(View.VISIBLE);
                button.setVisibility(View.GONE);
            } else {
                if (saving.contains(id)) {
                    button.setText("Garaşyň...");
                    button.setEnabled(false);
                    button.setAlpha(0.4f);
                }
                button.setOnClickListener(v -> confirm(prescription, medicine));
            }
            rows.addView(row);
        }
        list().addView(card);
    }

    AlertDialog confirm(Prescription prescription, Medicine medicine) {
        return new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle(medicine.label())
                .setMessage("Derman hassa berildimi? Muny soň yzyna alyp bolmaýar.")
                .setPositiveButton("Berildi", (dialog, which) -> give(prescription, medicine))
                .setNegativeButton("Goýbolsun", null)
                .show();
    }

    private void give(Prescription prescription, Medicine medicine) {
        String id = prescription.givenId(medicine);
        if (!saving.add(id)) {
            return;
        }
        show(prescriptions);
        PrescriptionStore.give(address, prescription.id, medicine.index)
                .addOnCompleteListener(this, task -> {
                    saving.remove(id);
                    report(task);
                    show(prescriptions);
                });
    }

    private void report(Task<Void> task) {
        if (task.isSuccessful()) {
            Motion.succeeded(list());
            message("Ýatda saklandy");
            return;
        }
        Log.w(TAG, "Could not save", task.getException());
        Exception error = task.getException();
        if (PrescriptionStore.isDenied(error)) {
            message(NO_ACCESS);
            return;
        }
        boolean taken = error instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) error).getCode()
                == FirebaseFirestoreException.Code.ALREADY_EXISTS;
        message(taken ? "Bu derman eýýäm berlipdir!" : "Ýatda saklanmady, täzeden synanyşyň!");
    }

    private LinearLayout list() {
        return findViewById(R.id.handover_list);
    }

    private void showMessage(String text) {
        list().removeAllViews();
        TextView view = (TextView) getLayoutInflater()
                .inflate(R.layout.item_message, list(), false);
        view.setText(text);
        list().addView(view);
    }

    private void loadFailed(Exception error) {
        Log.w(TAG, "Could not load", error);
        patientFound = false;
        showMessage(PrescriptionStore.isDenied(error) ? NO_ACCESS : "Maglumat ýüklenmedi!");
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
