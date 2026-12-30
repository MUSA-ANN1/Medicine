package com.medicine.medicine;

import android.os.Bundle;
import android.util.Log;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

/** An admin approves and removes their own doctors, and sees how much the app is used. */
public class AdminActivity extends AppCompatActivity {
    private static final String TAG = "AdminActivity";

    /** Both are null until loaded. */
    private List<Staff> requests;
    private List<Staff> doctors;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        findViewById(R.id.admin_unlink).setOnClickListener(v ->
                AddressDialog.show(this, this::confirmUnlink));
        findViewById(R.id.admin_password).setOnClickListener(v -> Passwords.change(this));
        findViewById(R.id.admin_sign_out).setOnClickListener(v -> {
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
        // The listeners stop by themselves when the screen is no longer visible.
        AdminStore.requests().addSnapshotListener(this, MetadataChanges.INCLUDE, (result, error) -> {
            if (isLoaded(result, error)) {
                List<Staff> loaded = new ArrayList<>();
                for (DocumentSnapshot document : result) {
                    loaded.add(Staff.fromRequest(document));
                }
                show(loaded, doctors);
            }
        });
        AdminStore.doctors().addSnapshotListener(this, MetadataChanges.INCLUDE, (result, error) -> {
            if (isLoaded(result, error)) {
                List<Staff> loaded = new ArrayList<>();
                for (DocumentSnapshot document : result) {
                    Staff doctor = Staff.fromRole(document);
                    if (doctor.isManagedBy(PrescriptionStore.uid())) {
                        loaded.add(doctor);
                    }
                }
                show(requests, loaded);
            }
        });
        StaffViews.loadCounts(this);
    }

    private boolean isLoaded(QuerySnapshot result, Exception error) {
        if (error != null) {
            Log.w(TAG, "Could not load", error);
            message("Maglumat ýüklenmedi!");
            return false;
        }
        return result != null && !(result.isEmpty() && result.getMetadata().isFromCache());
    }

    void show(List<Staff> requests, List<Staff> doctors) {
        this.requests = requests;
        this.doctors = doctors;
        if (requests == null || doctors == null) {
            return;
        }
        LinearLayout list = findViewById(R.id.admin_list);
        list.removeAllViews();
        StaffViews.addHeading(list, "Arzalar (" + requests.size() + ")");
        for (Staff person : StaffViews.sorted(requests)) {
            StaffViews.addRow(list, person, "Täze", v -> askAboutRequest(person));
        }
        StaffViews.addHeading(list, "Lukmanlarym (" + doctors.size() + ")");
        for (Staff person : StaffViews.sorted(doctors)) {
            StaffViews.addRow(list, person, "", v -> showDoctor(person));
        }
    }

    AlertDialog askAboutRequest(Staff person) {
        return new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle(person.title())
                .setMessage(person.email
                        + "\n\nTassyklamazdan öň bu adamyň kimdigini barlaň.")
                .setPositiveButton("Tassykla", (dialog, which) ->
                        report(AdminStore.approve(person), "Tassyklandy"))
                .setNegativeButton("Ret et", (dialog, which) ->
                        report(AdminStore.refuse(person), "Ret edildi"))
                .setNeutralButton("Ýap", null)
                .show();
    }

    private void showDoctor(Staff person) {
        AlertDialog dialog = doctorDialog(person);
        Task<Long> patients = AdminStore.by(person, AdminStore.PATIENTS);
        Task<Long> prescriptions = AdminStore.by(person, AdminStore.PRESCRIPTIONS);
        Tasks.whenAll(patients, prescriptions).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                dialog.setMessage(person.email + "\n\nHasaba alan hassalary: "
                        + patients.getResult() + "\nÝazan reseptleri: "
                        + prescriptions.getResult());
            } else {
                Log.w(TAG, "Could not count", task.getException());
                dialog.setMessage(person.email + "\n\nMaglumat ýüklenmedi!");
            }
        });
    }

    AlertDialog doctorDialog(Staff person) {
        return new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle(person.title())
                .setMessage(person.email + "\n\nÝüklenýär...")
                .setPositiveButton("Ýap", null)
                .setNegativeButton("Rugsady aýyr", (dialog, which) -> confirmRemove(person))
                .show();
    }

    AlertDialog confirmRemove(Staff person) {
        return new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle("Rugsady aýyrmak")
                .setMessage(person.title()
                        + " indi lukman hökmünde girip bilmez. Maglumatlar pozulmaýar.")
                .setPositiveButton("Aýyr", (dialog, which) ->
                        report(AdminStore.removeDoctor(person), "Rugsat aýryldy"))
                .setNegativeButton("Goýbolsun", null)
                .show();
    }

    AlertDialog confirmUnlink(String address) {
        return new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle(address)
                .setMessage("Bu salga baglanan hasap aýrylar. Soň hassa täzeden baglanyp biler.")
                .setPositiveButton("Aýyr", (dialog, which) ->
                        report(AdminStore.unlink(address), "Hasap aýryldy"))
                .setNegativeButton("Goýbolsun", null)
                .show();
    }

    private void report(Task<Void> saving, String success) {
        saving.addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                message(success);
                return;
            }
            Log.w(TAG, "Could not save", task.getException());
            Exception error = task.getException();
            boolean missing = error instanceof FirebaseFirestoreException
                    && ((FirebaseFirestoreException) error).getCode()
                    == FirebaseFirestoreException.Code.NOT_FOUND;
            message(missing ? "Tapylmady!" : "Ýatda saklanmady, täzeden synanyşyň!");
        });
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
