package com.medicine.medicine;

import android.content.Context;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.Transaction;

import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Who may work in the app, and the admins' counts. Must match firestore.rules. */
final class AdminStore {
    static final String PATIENTS = "patients";
    static final String PRESCRIPTIONS = "prescriptions";
    static final String GIVEN = "given";

    private AdminStore() {
    }

    private static FirebaseFirestore db() {
        return PrescriptionStore.db();
    }

    static CollectionReference requests() {
        return db().collection("requests");
    }

    static CollectionReference roles() {
        return db().collection("roles");
    }

    /** The signed-in account's own request, if it is waiting for an answer. */
    static DocumentReference ownRequest() {
        return requests().document(PrescriptionStore.uid());
    }

    /** Approved doctors. The rules only let an admin list accounts that are doctors. */
    static Query doctors() {
        return roles().whereEqualTo(Role.DOCTOR.field, true);
    }

    static Task<Void> request(String name) {
        Map<String, Object> data = new HashMap<>();
        data.put("role", Role.DOCTOR.field);
        data.put("name", name);
        data.put("email", FirebaseAuth.getInstance().getCurrentUser().getEmail());
        data.put("createdAt", FieldValue.serverTimestamp());
        DocumentReference ref = ownRequest();
        return db().runTransaction(transaction -> {
            transaction.set(ref, data);
            return null;
        });
    }

    /** Makes the account a doctor of the signed-in admin. */
    static Task<Void> approve(Staff staff) {
        Map<String, Object> data = new HashMap<>();
        data.put(Role.DOCTOR.field, true);
        data.put("name", staff.name);
        data.put("email", staff.email);
        data.put("adminId", PrescriptionStore.uid());
        DocumentReference request = requests().document(staff.uid);
        return db().runTransaction(transaction -> {
            // Another admin may have decided meanwhile.
            requireExists(transaction.get(request));
            transaction.set(roles().document(staff.uid), data, SetOptions.merge());
            transaction.delete(request);
            return null;
        });
    }

    static Task<Void> refuse(Staff staff) {
        DocumentReference request = requests().document(staff.uid);
        return db().runTransaction(transaction -> {
            transaction.delete(request);
            return null;
        });
    }

    static Task<Void> removeDoctor(Staff staff) {
        return db().runTransaction(transaction -> {
            transaction.update(roles().document(staff.uid), Role.DOCTOR.field, false);
            return null;
        });
    }

    /**
     * Creates a pharmacy or admin account that can sign in at once. If the email already has an
     * account with this same password, that account gets the role; this also finishes the job if
     * the connection broke off halfway.
     */
    static Task<Void> createAccount(Context context, Role role, String name, String email,
                                    String password) {
        // Creating an account signs it in, so a second Firebase connection is used for it.
        // On the normal one, the ultra admin would be signed out.
        FirebaseAuth auth = FirebaseAuth.getInstance(secondApp(context));
        return auth.createUserWithEmailAndPassword(email, password)
                .continueWithTask(task ->
                        task.getException() instanceof FirebaseAuthUserCollisionException
                                ? auth.signInWithEmailAndPassword(email, password) : task)
                .onSuccessTask(result -> {
                    Map<String, Object> data = new HashMap<>();
                    data.put(role.field, true);
                    data.put("name", name);
                    data.put("email", email);
                    return change(result.getUser().getUid(), role, true, data,
                            Collections.emptyList());
                })
                .addOnCompleteListener(task -> auth.signOut());
    }

    private static synchronized FirebaseApp secondApp(Context context) {
        String name = "accounts";
        for (FirebaseApp app : FirebaseApp.getApps(context)) {
            if (app.getName().equals(name)) {
                return app;
            }
        }
        return FirebaseApp.initializeApp(context.getApplicationContext(),
                FirebaseApp.getInstance().getOptions(), name);
    }

    /** Gives a pharmacy or admin their access back, or takes it away. Nothing is deleted. */
    static Task<Void> setAccess(Staff staff, Role role, boolean allowed) {
        Map<String, Object> data = new HashMap<>();
        data.put(role.field, allowed);
        if (role != Role.ADMIN || allowed) {
            return change(staff.uid, role, allowed, data, Collections.emptyList());
        }
        // Without this, nobody could manage the removed admin's doctors.
        return roles().whereEqualTo("adminId", staff.uid).get(Source.SERVER)
                .onSuccessTask(doctors ->
                        change(staff.uid, role, false, data, doctors.getDocuments()));
    }

    private static Task<Void> change(String uid, Role role, boolean allowed,
                                     Map<String, Object> data, List<DocumentSnapshot> release) {
        DocumentReference pharmacy = db().collection("pharmacies").document(uid);
        return db().runTransaction(transaction -> {
            // Hides a removed pharmacy's products from searches.
            boolean hasProfile = role == Role.PHARMACY && transaction.get(pharmacy).exists();
            transaction.set(roles().document(uid), data, SetOptions.merge());
            if (hasProfile) {
                transaction.update(pharmacy, "closed", !allowed);
            }
            for (DocumentSnapshot doctor : release) {
                transaction.update(doctor.getReference(), "adminId", FieldValue.delete());
            }
            return null;
        });
    }

    /** Lets another account link to the address. Fails with NOT_FOUND if none was linked. */
    static Task<Void> unlink(String address) {
        DocumentReference link = db().collection("links").document(address);
        return db().runTransaction(transaction -> {
            requireExists(transaction.get(link));
            transaction.delete(link);
            return null;
        });
    }

    private static void requireExists(DocumentSnapshot document) throws FirebaseFirestoreException {
        if (!document.exists()) {
            throw new FirebaseFirestoreException("Missing",
                    FirebaseFirestoreException.Code.NOT_FOUND);
        }
    }

    private static CollectionReference events(String type) {
        return db().collection("stats").document(type).collection("events");
    }

    /** Records that something happened, without saying which patient it was about. */
    static void count(Transaction transaction, String type) {
        Map<String, Object> data = new HashMap<>();
        data.put("uid", PrescriptionStore.uid());
        data.put("at", FieldValue.serverTimestamp());
        transaction.set(events(type).document(), data);
    }

    static Task<Long> total(String type) {
        return size(events(type));
    }

    static Task<Long> lastMonth(String type) {
        return size(events(type).whereGreaterThan("at", new Timestamp(
                new Date(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)))));
    }

    static Task<Long> by(Staff staff, String type) {
        return size(events(type).whereEqualTo("uid", staff.uid));
    }

    private static Task<Long> size(Query query) {
        return query.count().get(AggregateSource.SERVER)
                .onSuccessTask(result -> Tasks.forResult(result.getCount()));
    }
}
