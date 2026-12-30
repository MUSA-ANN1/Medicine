package com.medicine.medicine;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.MetadataChanges;

import java.util.Date;

/** A patient's own screen: links the account once, then shows their medicines and history. */
public class UserActivity extends AppCompatActivity {
    private static final String TAG = "UserActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_user);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            // The top is left to the content, whose header reaches behind the status bar.
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });
        findViewById(R.id.link_button).setOnClickListener(v -> link());
        findViewById(R.id.user_password).setOnClickListener(v -> Passwords.change(this));
        findViewById(R.id.user_sign_out).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            finish();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }
        // Stops by itself when the screen is no longer visible.
        PrescriptionStore.ownLinks().addSnapshotListener(this, MetadataChanges.INCLUDE,
                (result, error) -> {
                    if (error != null) {
                        Log.w(TAG, "Could not load the link", error);
                        showStatus("Maglumat ýüklenmedi!");
                    } else if (result != null && !result.isEmpty()) {
                        showPatient(result.getDocuments().get(0).getId());
                    } else if (result != null && !result.getMetadata().isFromCache()) {
                        showForm();
                    }
                });
    }

    private void showStatus(String text) {
        TextView status = findViewById(R.id.user_status);
        status.setText(text);
        status.setVisibility(View.VISIBLE);
    }

    void showForm() {
        findViewById(R.id.user_status).setVisibility(View.GONE);
        findViewById(R.id.link_form).setVisibility(View.VISIBLE);
    }

    void showPatient(String address) {
        findViewById(R.id.user_status).setVisibility(View.GONE);
        findViewById(R.id.link_form).setVisibility(View.GONE);
        // This page has a blue header behind the status bar.
        WindowCompat.getInsetsController(getWindow(), findViewById(R.id.main))
                .setAppearanceLightStatusBars(false);
        if (getSupportFragmentManager().findFragmentById(R.id.flFragment) == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.flFragment, PatientFragment.own(address))
                    .commitNow();
        }
    }

    private void link() {
        EditText addressInput = findViewById(R.id.link_address);
        EditText pinInput = findViewById(R.id.link_pin);
        EditText birthInput = findViewById(R.id.link_birth_date);
        String address = PatientAddress.normalize(addressInput.getText().toString());
        String pin = pinInput.getText().toString();
        boolean pinOk = Pin.isValid(pin);
        String birthDate = PatientForm.toIsoDate(birthInput.getText().toString(), new Date());
        addressInput.setError(address == null ? "Salgy nädogry" : null);
        pinInput.setError(pinOk ? null : "PIN 6 san bolmaly");
        birthInput.setError(birthDate == null ? "Mysal: 05.10.2010" : null);
        if (address == null || !pinOk || birthDate == null) {
            return;
        }
        View button = findViewById(R.id.link_button);
        button.setEnabled(false);
        // When it succeeds, the listener above opens the patient's page.
        PrescriptionStore.link(address, pin, birthDate).addOnCompleteListener(this, task -> {
            button.setEnabled(true);
            if (task.isSuccessful()) {
                return;
            }
            Log.w(TAG, "Could not link", task.getException());
            // The reasons are not told apart, so that nobody can test which addresses exist.
            Toast.makeText(this, PrescriptionStore.pinError(task.getException(),
                    "Salgy, PIN ýa-da doglan güni nädogry, ýa-da bu salgy başga hasaba baglanan!"),
                    Toast.LENGTH_LONG).show();
        });
    }
}
