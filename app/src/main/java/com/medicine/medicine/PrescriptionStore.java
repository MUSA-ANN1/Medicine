package com.medicine.medicine;

import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.MemoryCacheSettings;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.Transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads and writes Firestore. The field names here must match firestore.rules. */
final class PrescriptionStore {
    private static FirebaseFirestore db;

    private PrescriptionStore() {
    }

    static synchronized FirebaseFirestore db() {
        if (db == null) {
            db = FirebaseFirestore.getInstance();
            // Do not leave patient data in a cache file on the phone.
            db.setFirestoreSettings(new FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                    .build());
        }
        return db;
    }

    /** The role the account gets when it asks for this one; null if it is not allowed. */
    static Task<Role> grantedRole(String uid, Role asked) {
        if (asked.field == null) {
            return Tasks.forResult(asked);
        }
        return db().collection("roles").document(uid).get(Source.SERVER)
                .onSuccessTask(document -> {
                    if (asked == Role.ADMIN
                            && Boolean.TRUE.equals(document.get(Role.ULTRA.field))) {
                        return Tasks.forResult(Role.ULTRA);
                    }
                    return Tasks.forResult(
                            Boolean.TRUE.equals(document.get(asked.field)) ? asked : null);
                });
    }

    /** The signed-in account's own record in roles; missing if it was never approved. */
    static DocumentReference ownRole() {
        return db().collection("roles").document(uid());
    }

    /** Puts the name the account was approved with into a text view; leaves it alone if unknown. */
    static void showOwnName(Fragment fragment, int viewId, String format) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }
        ownRole().get().addOnSuccessListener(fragment.requireActivity(), role -> {
            String name = role.getString("name");
            if (fragment.getView() != null && name != null && !name.isEmpty()) {
                ((TextView) fragment.getView().findViewById(viewId))
                        .setText(String.format(format, name));
            }
        });
    }

    static DocumentReference patient(String address) {
        return db().collection("patients").document(address);
    }

    /** Patients registered by the signed-in doctor. */
    static Query ownPatients() {
        return db().collection("patients").whereEqualTo("doctorId", uid());
    }

    /** Everything prescribed to a patient by any doctor, newest first. */
    static Query prescriptions(String address) {
        return patient(address).collection("prescriptions")
                .orderBy("createdAt", Query.Direction.DESCENDING);
    }

    /** The patient's name, which is all that a pharmacy may see of them. */
    static DocumentReference card(String address) {
        return db().collection("cards").document(address);
    }

    /**
     * Prescriptions with something left to give. The rules let a pharmacy read only these. Not
     * sorted, because that would need an extra index.
     */
    static Query activePrescriptions(String address) {
        return patient(address).collection("prescriptions").whereEqualTo("status", "active");
    }

    /** Replaces the patient's PIN; the old one stops working at once. */
    static Task<Void> savePin(String address, String fullName, String pin) {
        return db().runTransaction(transaction -> {
            setPin(transaction, address, fullName, pin);
            return null;
        });
    }

    private static void setPin(Transaction transaction, String address, Object fullName,
                               String pin) {
        Map<String, Object> data = new HashMap<>();
        data.put("pin", pin);
        data.put("setAt", FieldValue.serverTimestamp());
        transaction.set(db().collection("pins").document(address), data);
        transaction.set(card(address), Collections.singletonMap("fullName", fullName));
    }

    /**
     * Opens a patient to the signed-in pharmacy for an hour. Fails with PERMISSION_DENIED if the
     * address or PIN is wrong, and with RESOURCE_EXHAUSTED after too many wrong ones.
     */
    static Task<Void> openWithPin(String address, String pin) {
        DocumentReference guess = guess(address, uid());
        DocumentReference access = db().collection("access").document(address)
                .collection("pharmacies").document(uid());
        return countGuess(guess, pin).onSuccessTask(counted -> db().runTransaction(transaction -> {
            transaction.set(access,
                    Collections.singletonMap("at", FieldValue.serverTimestamp()));
            transaction.delete(guess);
            return null;
        }));
    }

    private static DocumentReference guess(String address, String who) {
        return db().collection("tries").document(address).collection("by").document(who);
    }

    /**
     * Saves a PIN for the server to check. The count cannot be read, so this first tries to start
     * a new one, which is refused while an old one is running, and then to add to the old one,
     * which is refused after five.
     */
    private static Task<Void> countGuess(DocumentReference guess, String pin) {
        return saveGuess(guess, pin, 1)
                .continueWithTask(task -> isDenied(task.getException())
                        ? saveGuess(guess, pin, FieldValue.increment(1)) : task)
                .continueWithTask(task -> isDenied(task.getException())
                        ? Tasks.forException(new FirebaseFirestoreException("Too many guesses",
                        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED)) : task);
    }

    private static Task<Void> saveGuess(DocumentReference guess, String pin, Object count) {
        Map<String, Object> data = new HashMap<>();
        data.put("uid", uid());
        data.put("pin", pin);
        data.put("at", FieldValue.serverTimestamp());
        data.put("count", count);
        return db().runTransaction(transaction -> {
            transaction.set(guess, data, SetOptions.merge());
            return null;
        });
    }

    static boolean isDenied(Exception error) {
        return hasCode(error, FirebaseFirestoreException.Code.PERMISSION_DENIED);
    }

    private static boolean hasCode(Exception error, FirebaseFirestoreException.Code code) {
        return error instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) error).getCode() == code;
    }

    /** What to tell the user after openWithPin or link failed. */
    static String pinError(Exception error, String wrong) {
        if (hasCode(error, FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED)) {
            return "Gaty köp synanyşyk! Bir sagatdan täzeden synanyşyň.";
        }
        return isDenied(error) ? wrong : "Birikip bolmady, täzeden synanyşyň!";
    }

    /**
     * Saves a new patient, their PIN and their first prescription together, or none of them. Fails with
     * ALREADY_EXISTS if the address is taken, which is what guarantees unique addresses.
     */
    static Task<Void> saveNewPatient(String address, Map<String, Object> patient,
                                     String pin, List<Medicine> medicines) {
        Map<String, Object> patientData = new HashMap<>(patient);
        patientData.put("doctorId", uid());
        patientData.put("createdAt", FieldValue.serverTimestamp());
        Map<String, Object> prescription = prescriptionData(medicines);

        DocumentReference patientRef = patient(address);
        DocumentReference prescriptionRef = patientRef.collection("prescriptions").document();
        return db().runTransaction(transaction -> {
            if (transaction.get(patientRef).exists()) {
                throw new FirebaseFirestoreException("Address is taken",
                        FirebaseFirestoreException.Code.ALREADY_EXISTS);
            }
            addDoctorName(transaction, prescription);
            transaction.set(patientRef, patientData);
            setPin(transaction, address, patient.get("fullName"), pin);
            transaction.set(prescriptionRef, prescription);
            AdminStore.count(transaction, AdminStore.PATIENTS);
            AdminStore.count(transaction, AdminStore.PRESCRIPTIONS);
            return null;
        });
    }

    /** Adds a prescription for an existing patient. Fails when offline instead of queueing. */
    static Task<Void> addPrescription(String address, List<Medicine> medicines) {
        Map<String, Object> prescription = prescriptionData(medicines);
        DocumentReference ref = patient(address).collection("prescriptions").document();
        return db().runTransaction(transaction -> {
            addDoctorName(transaction, prescription);
            transaction.set(ref, prescription);
            AdminStore.count(transaction, AdminStore.PRESCRIPTIONS);
            return null;
        });
    }

    /** The name the doctor was approved with, so that patients see who wrote the prescription. */
    private static void addDoctorName(Transaction transaction, Map<String, Object> prescription)
            throws FirebaseFirestoreException {
        String name = transaction.get(ownRole()).getString("name");
        if (name != null && !name.isEmpty()) {
            prescription.put("doctorName", name);
        }
    }

    /** Takes back an own prescription. The server refuses it once something was given. */
    static Task<Void> cancel(String address, String prescriptionId) {
        DocumentReference ref =
                patient(address).collection("prescriptions").document(prescriptionId);
        return db().runTransaction(transaction -> {
            transaction.update(ref, "status", Prescription.CANCELLED);
            return null;
        });
    }

    /** The link between the signed-in account and a patient; the document ID is the address. */
    static Query ownLinks() {
        return db().collection("links").whereEqualTo("uid", uid());
    }

    /**
     * Links the signed-in account to a patient. The server refuses it (PERMISSION_DENIED) if the
     * address is unknown, the PIN or birth date is wrong or another account is already linked, and
     * with RESOURCE_EXHAUSTED after too many wrong PINs.
     */
    static Task<Void> link(String address, String pin, String birthDate) {
        Map<String, Object> data = new HashMap<>();
        data.put("uid", uid());
        data.put("birthDate", birthDate);
        data.put("linkedAt", FieldValue.serverTimestamp());
        DocumentReference ref = db().collection("links").document(address);
        DocumentReference guess = guess(address, "link");
        return countGuess(guess, pin).onSuccessTask(counted -> db().runTransaction(transaction -> {
            transaction.set(ref, data);
            transaction.delete(guess);
            return null;
        }));
    }

    /** Records of medicines already handed to the patient, by any pharmacy. */
    static Query given(String address) {
        return patient(address).collection("given");
    }

    /**
     * Records that the signed-in pharmacy handed over one medicine. Fails with ALREADY_EXISTS if
     * any pharmacy has given it before, even if both press the button at the same moment. The
     * prescription itself also lists what was given, because pharmacies cannot read the records.
     * If a product is named, the quantity is taken from the pharmacy's stock in the same step.
     */
    static Task<Void> give(String address, String prescriptionId, Medicine medicine,
                           String productId) {
        int item = medicine.index;
        DocumentReference ref = patient(address).collection("given")
                .document(Prescription.givenId(prescriptionId, item));
        DocumentReference prescriptionRef =
                patient(address).collection("prescriptions").document(prescriptionId);
        DocumentReference pharmacyRef = PharmacyStore.profile();
        Map<String, Object> data = new HashMap<>();
        data.put("prescriptionId", prescriptionId);
        data.put("item", item);
        data.put("pharmacyId", uid());
        data.put("givenAt", FieldValue.serverTimestamp());
        return db().runTransaction(transaction -> {
            DocumentSnapshot prescription = transaction.get(prescriptionRef);
            List<Integer> given = Prescription.givenItems(prescription);
            if (given.contains(item)) {
                throw new FirebaseFirestoreException("Already given",
                        FirebaseFirestoreException.Code.ALREADY_EXISTS);
            }
            given.add(item);
            boolean finished = given.size() == ((List<?>) prescription.get("items")).size();
            data.put("pharmacyName", transaction.get(pharmacyRef).getString("name"));
            // Read here, because another sale may have changed the stock meanwhile.
            DocumentSnapshot product = productId == null ? null
                    : transaction.get(PharmacyStore.product(productId));
            if (product != null && product.exists()) {
                transaction.update(product.getReference(),
                        "quantity", PharmacyStore.toProduct(product).quantityAfter(medicine.quantity),
                        "updatedAt", FieldValue.serverTimestamp());
            }
            transaction.set(ref, data);
            transaction.update(prescriptionRef, "givenItems", given,
                    "status", finished ? "done" : "active");
            AdminStore.count(transaction, AdminStore.GIVEN);
            return null;
        });
    }

    private static Map<String, Object> prescriptionData(List<Medicine> medicines) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (Medicine medicine : medicines) {
            Map<String, Object> item = new HashMap<>();
            item.put("name", medicine.name);
            item.put("quantity", medicine.quantity);
            if (!medicine.note.isEmpty()) {
                item.put("note", medicine.note);
            }
            items.add(item);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("doctorId", uid());
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("status", "active");
        data.put("items", items);
        return data;
    }

    static String uid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            throw new IllegalStateException("Not signed in");
        }
        return user.getUid();
    }
}
