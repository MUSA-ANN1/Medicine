package com.medicine.medicine;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.MetadataChanges;

import java.util.Date;

/** A patient's own screen: links the account once, then shows their medicines and history. */
public class UserActivity extends AppCompatActivity {
    private static final String TAG = "UserActivity";

    private BottomNavigationView tabs;
    private boolean linked;
    private final OnBackPressedCallback back = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                getSupportFragmentManager().popBackStack();
            } else {
                tabs.setSelectedItemId(R.id.tab_medicines);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_user);
        Session.check(this);
        tabs = findViewById(R.id.user_tabs);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            boolean typing = insets.isVisible(WindowInsetsCompat.Type.ime());
            // The top is left to the content, whose header reaches behind the status bar.
            v.setPadding(bars.left, 0, bars.right,
                    typing ? insets.getInsets(WindowInsetsCompat.Type.ime()).bottom : 0);
            // Leaves the room above the keyboard to the form.
            tabs.setVisibility(typing ? View.GONE : View.VISIBLE);
            tabs.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });
        findViewById(R.id.link_button).setOnClickListener(v -> link());
        findViewById(R.id.link_scan).setOnClickListener(v ->
                Qr.scanInto(this, findViewById(R.id.link_address)));
        tabs.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        getOnBackPressedDispatcher().addCallback(this, back);
        if (savedInstanceState != null) {
            showTab(tabs.getSelectedItemId());
        }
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

    /** The first tab stays as it is below the others. */
    void showTab(int tab) {
        FragmentManager manager = getSupportFragmentManager();
        manager.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        boolean home = tab == R.id.tab_medicines;
        back.setEnabled(!home);
        findViewById(R.id.user_other).setVisibility(home ? View.GONE : View.VISIBLE);
        Fragment shown = manager.findFragmentById(R.id.user_other);
        if (home) {
            if (shown != null) {
                manager.beginTransaction().remove(shown).commitNow();
            }
        } else {
            manager.beginTransaction().setCustomAnimations(R.anim.tab_in, 0)
                    .replace(R.id.user_other, tab == R.id.tab_profile
                            ? new UserProfileFragment() : new PharmaciesFragment())
                    .commitNow();
        }
        updateStatusBar();
    }

    /** The link form is the only page without a blue header behind the status bar. */
    private void updateStatusBar() {
        boolean header = linked || back.isEnabled();
        WindowCompat.getInsetsController(getWindow(), findViewById(R.id.main))
                .setAppearanceLightStatusBars(!header);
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
        linked = true;
        updateStatusBar();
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
