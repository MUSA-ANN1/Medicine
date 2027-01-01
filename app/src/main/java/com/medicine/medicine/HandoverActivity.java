package com.medicine.medicine;

import java.util.ArrayList;
import com.google.firebase.firestore.DocumentSnapshot;
import androidx.core.content.ContextCompat;
import android.widget.RadioGroup;
import android.widget.RadioButton;
import android.content.res.ColorStateList;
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
    /** The pharmacy's own stock, from which a given medicine is taken. */
    List<Product> products = new ArrayList<>();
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
        PharmacyStore.products().addSnapshotListener(this, (result, error) -> {
            if (error != null) {
                // Medicines can still be given; only the stock is not offered.
                Log.w(TAG, "Could not load the stock", error);
            } else if (result != null) {
                products = new ArrayList<>();
                for (DocumentSnapshot product : result) {
                    products.add(PharmacyStore.toProduct(product));
                }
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
        ((TextView) card.findViewById(R.id.prescription_date)).setText(prescription.heading());
        LinearLayout rows = card.findViewById(R.id.prescription_medicines);
        for (Medicine medicine : prescription.medicines) {
            View row = getLayoutInflater().inflate(R.layout.item_give, rows, false);
            ((TextView) row.findViewById(R.id.give_name)).setText(medicine.label());
            TextView note = row.findViewById(R.id.give_note);
            note.setText(medicine.note);
            note.setVisibility(medicine.note.isEmpty() ? View.GONE : View.VISIBLE);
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
        MaterialAlertDialogBuilder builder =
                new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle(medicine.label())
                        .setMessage("Derman hassa berildimi? Muny soň yzyna alyp bolmaýar.")
                        .setNegativeButton("Goýbolsun", null);
        List<Product> matching = matching(medicine);
        if (matching.isEmpty()) {
            return builder.setPositiveButton("Berildi",
                    (dialog, which) -> give(prescription, medicine, null)).show();
        }
        View form = getLayoutInflater().inflate(R.layout.dialog_give, null);
        RadioGroup choices = form.findViewById(R.id.give_products);
        for (Product product : matching) {
            addChoice(choices, product.name + "  (" + product.quantity + " → "
                    + product.quantityAfter(medicine.quantity) + ")");
        }
        addChoice(choices, "Ätiýaçdan aýyrma");
        choices.check(choices.getChildAt(0).getId());
        return builder.setView(form).setPositiveButton("Berildi", (dialog, which) -> {
            int chosen = choices.indexOfChild(
                    choices.findViewById(choices.getCheckedRadioButtonId()));
            give(prescription, medicine,
                    chosen < matching.size() ? matching.get(chosen).id : null);
        }).show();
    }

    private void addChoice(RadioGroup choices, String text) {
        RadioButton choice = new RadioButton(this);
        choice.setId(View.generateViewId());
        choice.setText(text);
        choice.setTextColor(ContextCompat.getColor(this, R.color.ink));
        choice.setButtonTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.main_blue)));
        choice.setTextSize(16);
        choice.setMinHeight((int) Motion.dp(choices, 48));
        choices.addView(choice);
    }

    /** The pharmacy's own products that are this medicine, with enough in stock. */
    private List<Product> matching(Medicine medicine) {
        List<Product> matching = new ArrayList<>();
        for (Product product : products) {
            if (product.quantity >= medicine.quantity && product.isMedicine(medicine.name)) {
                matching.add(product);
            }
        }
        return matching;
    }

    private void give(Prescription prescription, Medicine medicine, String productId) {
        String id = prescription.givenId(medicine);
        if (!saving.add(id)) {
            return;
        }
        show(prescriptions);
        PrescriptionStore.give(address, prescription.id, medicine, productId)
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
