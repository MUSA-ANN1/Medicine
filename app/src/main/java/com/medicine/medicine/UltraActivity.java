package com.medicine.medicine;

import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.MetadataChanges;

import java.util.ArrayList;
import java.util.List;

/** The ultra admin creates, removes and restores pharmacies and admins. Admins manage doctors. */
public class UltraActivity extends AppCompatActivity {
    private static final String TAG = "UltraActivity";

    interface OnAccount {
        void save(String name, String email, String password, AlertDialog dialog);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // White status bar icons, because it is dark behind them.
        EdgeToEdge.enable(this, SystemBarStyle.dark(0), SystemBarStyle.light(0, 0x66000000));
        setContentView(R.layout.activity_ultra);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            // The blue header reaches behind the status bar.
            View header = findViewById(R.id.ultra_header);
            header.setPadding(header.getPaddingLeft(),
                    bars.top + getResources().getDimensionPixelSize(R.dimen.ultra_header_top),
                    header.getPaddingRight(), header.getPaddingBottom());
            return insets;
        });
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        ((TextView) findViewById(R.id.ultra_email)).setText(user == null ? "" : user.getEmail());
        findViewById(R.id.ultra_add_pharmacy).setOnClickListener(v -> addAccount(Role.PHARMACY));
        findViewById(R.id.ultra_add_admin).setOnClickListener(v -> addAccount(Role.ADMIN));
        findViewById(R.id.ultra_password).setOnClickListener(v -> Passwords.change(this));
        findViewById(R.id.ultra_sign_out).setOnClickListener(v -> {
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
        AdminStore.roles().addSnapshotListener(this, MetadataChanges.INCLUDE, (result, error) -> {
            if (error != null) {
                Log.w(TAG, "Could not load", error);
                message("Maglumat ýüklenmedi!");
            } else if (result != null
                    && !(result.isEmpty() && result.getMetadata().isFromCache())) {
                List<Staff> staff = new ArrayList<>();
                for (DocumentSnapshot document : result) {
                    staff.add(Staff.fromRole(document));
                }
                show(staff);
            }
        });
        StaffViews.loadCounts(this);
    }

    void show(List<Staff> staff) {
        setNumber(R.id.ultra_pharmacies, staff, Role.PHARMACY);
        setNumber(R.id.ultra_admins, staff, Role.ADMIN);
        setNumber(R.id.ultra_doctors, staff, Role.DOCTOR);

        LinearLayout list = findViewById(R.id.ultra_list);
        list.removeAllViews();
        for (Role role : new Role[]{Role.PHARMACY, Role.ADMIN}) {
            StaffViews.addHeading(list, role == Role.PHARMACY ? "Dermanhanalar" : "Administratorlar");
            for (Staff person : StaffViews.sorted(staff)) {
                if (person.has(role)) {
                    StaffViews.addRow(list, person, "", v -> askAccess(person, role,
                            role == Role.ADMIN ? doctorsOf(person, staff) : -1));
                }
            }
            for (Staff person : StaffViews.sorted(staff)) {
                if (person.lost(role)) {
                    StaffViews.addRow(list, person, "Ýapyk", v -> askAccess(person, role, -1));
                }
            }
        }
    }

    private void setNumber(int id, List<Staff> staff, Role role) {
        int number = 0;
        for (Staff person : staff) {
            if (person.has(role)) {
                number++;
            }
        }
        ((TextView) findViewById(id)).setText(String.valueOf(number));
    }

    private static int doctorsOf(Staff admin, List<Staff> staff) {
        int number = 0;
        for (Staff person : staff) {
            if (person.has(Role.DOCTOR) && person.adminId.equals(admin.uid)) {
                number++;
            }
        }
        return number;
    }

    /** Offers to take the role away, or to give it back. Pass -1 to leave out the doctors. */
    AlertDialog askAccess(Staff person, Role role, int doctors) {
        boolean allowed = person.has(role);
        String text = role.title + "\n" + person.email;
        if (doctors >= 0) {
            text += "\nLukmanlary: " + doctors;
        }
        if (allowed) {
            text += "\n\nRugsady aýyrsaňyz, girip bilmez. Maglumatlar pozulmaýar."
                    + (role == Role.PHARMACY ? " Dermanlary gözlegde görünmez."
                    : " Lukmanlaryny beýleki administratorlar dolandyryp biler.");
        }
        return new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle(person.title())
                .setMessage(text)
                .setPositiveButton("Ýap", null)
                .setNegativeButton(allowed ? "Rugsady aýyr" : "Rugsady gaýtar", (dialog, which) ->
                        AdminStore.setAccess(person, role, !allowed)
                                .addOnCompleteListener(this, task -> report(task,
                                        allowed ? "Rugsat aýryldy" : "Rugsat gaýtaryldy")))
                .show();
    }

    private void addAccount(Role role) {
        accountForm(role, (name, email, password, dialog) -> {
            View button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            button.setEnabled(false);
            AdminStore.createAccount(this, role, name, email, password)
                    .addOnCompleteListener(this, task -> {
                        button.setEnabled(true);
                        report(task, "Hasap döredildi");
                        if (task.isSuccessful()) {
                            dialog.dismiss();
                        }
                    });
        });
    }

    /** Stays open until the caller dismisses it. */
    AlertDialog accountForm(Role role, OnAccount listener) {
        View form = getLayoutInflater().inflate(R.layout.dialog_account, null);
        EditText name = form.findViewById(R.id.account_name);
        EditText email = form.findViewById(R.id.account_email);
        EditText password = form.findViewById(R.id.account_password);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle(role == Role.PHARMACY ? "Täze dermanhana" : "Täze administrator")
                        .setView(form)
                        .setPositiveButton("Döret", null)
                        .setNegativeButton("Goýbolsun", null)
                        .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nameText = name.getText().toString().trim();
            String emailText = email.getText().toString().trim();
            String passwordText = password.getText().toString();
            boolean emailOk = Patterns.EMAIL_ADDRESS.matcher(emailText).matches();
            boolean passwordOk = passwordText.length() >= 6;
            name.setError(nameText.isEmpty() ? "Adyny ýazyň" : null);
            email.setError(emailOk ? null : "Email nädogry");
            password.setError(passwordOk ? null : "Azyndan 6 belgi");
            if (!nameText.isEmpty() && emailOk && passwordOk) {
                listener.save(nameText, emailText, passwordText, dialog);
            }
        });
        return dialog;
    }

    private void report(Task<Void> task, String success) {
        if (task.isSuccessful()) {
            message(success);
            return;
        }
        Log.w(TAG, "Could not save", task.getException());
        // The email was taken, and signing in to it with this password did not work either.
        message(task.getException() instanceof FirebaseAuthInvalidCredentialsException
                ? "Bu email eýýäm başga parol bilen ulanylýar!"
                : "Ýatda saklanmady, täzeden synanyşyň!");
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
