package com.medicine.medicine;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.MetadataChanges;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A pharmacy's own products: add, edit, delete and search. Also opens a patient by address. */
public class PharmacyActivity extends AppCompatActivity implements ProductAdapter.Listener {
    private static final String TAG = "PharmacyActivity";

    private final List<Product> products = new ArrayList<>();
    private final ProductAdapter adapter = new ProductAdapter(this);

    private DocumentSnapshot profile;
    private boolean productsLoaded;
    private AlertDialog profileDialog;
    private EditText search;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pharmacy);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        empty = findViewById(R.id.pharmacy_empty);
        RecyclerView list = findViewById(R.id.pharmacy_products);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        search = findViewById(R.id.pharmacy_search);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                showProducts();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        findViewById(R.id.pharmacy_edit).setOnClickListener(v -> editProfile());
        findViewById(R.id.pharmacy_add).setOnClickListener(v -> {
            if (profile == null) {
                message("Garaşyň...");
            } else if (!profile.exists()) {
                editProfile();
            } else {
                editProduct(null);
            }
        });
        findViewById(R.id.pharmacy_give).setOnClickListener(v -> {
            if (profile == null) {
                message("Garaşyň...");
            } else if (!profile.exists()) {
                // The record of a handover carries the pharmacy's name.
                editProfile();
            } else {
                AddressDialog.showWithPin(this, (address, pin, dialog) ->
                        openPatient(address, pin, dialog));
            }
        });
        findViewById(R.id.pharmacy_password).setOnClickListener(v -> Passwords.change(this));
        findViewById(R.id.pharmacy_sign_out).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            finish();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (isFinishing()) {
            return;
        }
        // Both listeners stop by themselves when the screen is no longer visible.
        // INCLUDE also reports "the server confirmed it is empty", which changes no documents.
        PharmacyStore.profile().addSnapshotListener(this, MetadataChanges.INCLUDE, (document, error) -> {
            if (error != null) {
                loadFailed(error);
                return;
            }
            // Before the server has answered, a missing profile only means "not loaded yet".
            if (document == null || (!document.exists() && document.getMetadata().isFromCache())) {
                return;
            }
            boolean first = profile == null;
            profile = document;
            ((TextView) findViewById(R.id.pharmacy_name)).setText(
                    document.exists() ? document.getString("name") : "Dermanhana");
            ((TextView) findViewById(R.id.pharmacy_place)).setText(
                    document.exists() ? document.getString("place") : "");
            if (first && !document.exists()) {
                editProfile();
            }
        });
        PharmacyStore.products().addSnapshotListener(this, MetadataChanges.INCLUDE, (result, error) -> {
            if (error != null) {
                loadFailed(error);
                return;
            }
            if (result == null || (result.isEmpty() && result.getMetadata().isFromCache())) {
                return;
            }
            productsLoaded = true;
            products.clear();
            for (DocumentSnapshot document : result) {
                products.add(PharmacyStore.toProduct(document));
            }
            Collections.sort(products, (a, b) -> a.name.compareToIgnoreCase(b.name));
            showProducts();
        });
    }

    /** The server only opens the patient to this pharmacy if the PIN is right. */
    private void openPatient(String address, String pin, AlertDialog dialog) {
        View button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        button.setEnabled(false);
        PrescriptionStore.openWithPin(address, pin).addOnCompleteListener(this, task -> {
            button.setEnabled(true);
            if (task.isSuccessful()) {
                dialog.dismiss();
                startActivity(HandoverActivity.intent(this, address));
                return;
            }
            Log.w(TAG, "Could not open the patient", task.getException());
            message(PrescriptionStore.pinError(task.getException(), "Salgy ýa-da PIN nädogry!"));
        });
    }

    private void showProducts() {
        List<Product> shown = new ArrayList<>();
        for (Product product : products) {
            if (product.matches(search.getText().toString())) {
                shown.add(product);
            }
        }
        adapter.show(shown);
        empty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        if (productsLoaded) {
            empty.setText(products.isEmpty() ? "Entek derman ýok" : "Tapylmady");
        }
    }

    private void editProfile() {
        if (profile == null) {
            message("Garaşyň...");
            return;
        }
        if (profileDialog != null && profileDialog.isShowing()) {
            return;
        }
        profileDialog = PharmacyDialogs.profile(this, profile.getString("name"),
                profile.getString("place"), profile.getString("phone"),
                (name, place, phone, dialog) ->
                        finishSaving(PharmacyStore.saveProfile(name, place, phone), dialog));
    }

    private void editProduct(Product product) {
        PharmacyDialogs.product(this, product, (changed, dialog) ->
                finishSaving(PharmacyStore.saveProduct(changed), dialog));
    }

    @Override
    public void onEdit(Product product) {
        editProduct(product);
    }

    @Override
    public void onDelete(Product product) {
        new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle("Pozmak")
                .setMessage("\"" + product.name + "\" pozulsynmy?")
                .setPositiveButton("Poz", (dialog, which) ->
                        PharmacyStore.deleteProduct(product.id).addOnCompleteListener(this, task ->
                                report(task, "Pozuldy", "Pozulmady, täzeden synanyşyň!")))
                .setNegativeButton("Goýbolsun", null)
                .show();
    }

    /** Closes the form only once the server has accepted the change. */
    private void finishSaving(Task<Void> saving, AlertDialog dialog) {
        View button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        button.setEnabled(false);
        saving.addOnCompleteListener(this, task -> {
            button.setEnabled(true);
            report(task, "Ýatda saklandy", "Ýatda saklanmady, täzeden synanyşyň!");
            if (task.isSuccessful()) {
                dialog.dismiss();
            }
        });
    }

    private void report(Task<Void> task, String success, String failure) {
        if (!task.isSuccessful()) {
            Log.w(TAG, failure, task.getException());
        }
        message(task.isSuccessful() ? success : failure);
    }

    private void loadFailed(Exception error) {
        Log.w(TAG, "Could not load", error);
        message("Maglumat ýüklenmedi!");
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
