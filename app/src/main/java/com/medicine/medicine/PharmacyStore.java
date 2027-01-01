package com.medicine.medicine;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads and writes a pharmacy's profile and products. Field names must match firestore.rules.
 * Writes use transactions because those fail when offline, instead of looking saved and then
 * getting lost.
 */
final class PharmacyStore {
    private PharmacyStore() {
    }

    private static FirebaseFirestore db() {
        return PrescriptionStore.db();
    }

    private static String uid() {
        return PrescriptionStore.uid();
    }

    /** The signed-in pharmacy's own profile. */
    static DocumentReference profile() {
        return db().collection("pharmacies").document(uid());
    }

    static Task<Void> saveProfile(String name, String place, String phone) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("place", place);
        data.put("phone", phone);
        data.put("updatedAt", FieldValue.serverTimestamp());
        DocumentReference ref = profile();
        return db().runTransaction(transaction -> {
            transaction.set(ref, data);
            return null;
        });
    }

    /** The signed-in pharmacy's own products. */
    static Query products() {
        return db().collection("products").whereEqualTo("pharmacyId", uid());
    }

    static DocumentReference product(String id) {
        return db().collection("products").document(id);
    }

    static Product toProduct(DocumentSnapshot document) {
        Long price = document.getLong("priceTenge");
        Long quantity = document.getLong("quantity");
        String name = document.getString("name");
        return new Product(document.getId(), name == null ? "" : name,
                price == null ? 0 : price, quantity == null ? 0 : quantity.intValue());
    }

    /** Adds the product, or changes it if it already has an ID. */
    static Task<Void> saveProduct(Product product) {
        Map<String, Object> data = new HashMap<>();
        data.put("pharmacyId", uid());
        data.put("name", product.name);
        data.put("nameLower", product.name.toLowerCase(Locale.ROOT));
        data.put("priceTenge", product.priceTenge);
        data.put("quantity", product.quantity);
        data.put("updatedAt", FieldValue.serverTimestamp());

        DocumentReference ref = product.id == null
                ? db().collection("products").document()
                : db().collection("products").document(product.id);
        return db().runTransaction(transaction -> {
            if (product.id == null) {
                transaction.set(ref, data);
            } else {
                // Fails if the product was deleted meanwhile, rather than bringing it back.
                transaction.update(ref, data);
            }
            return null;
        });
    }

    /** Names of medicines that pharmacies sell, for suggestions while a doctor types. */
    static Task<List<String>> names() {
        return db().collection("products").orderBy("nameLower").limit(500).get(Source.SERVER)
                .onSuccessTask(result -> {
                    Map<String, String> names = new LinkedHashMap<>();
                    for (DocumentSnapshot document : result) {
                        String name = document.getString("name");
                        if (name != null) {
                            names.put(name.trim().toLowerCase(Locale.ROOT), name.trim());
                        }
                    }
                    return Tasks.forResult(new ArrayList<>(names.values()));
                });
    }

    /** Every pharmacy that is open to patients, by name. The offers have no product. */
    static Task<List<Offer>> all() {
        return db().collection("pharmacies").orderBy("name").limit(200).get(Source.SERVER)
                .onSuccessTask(result -> {
                    List<Offer> pharmacies = new ArrayList<>();
                    for (DocumentSnapshot pharmacy : result) {
                        if (!Boolean.TRUE.equals(pharmacy.get("closed"))) {
                            pharmacies.add(new Offer(null, text(pharmacy, "name"),
                                    text(pharmacy, "place"), text(pharmacy, "phone")));
                        }
                    }
                    return Tasks.forResult(pharmacies);
                });
    }

    /** Pharmacies that have a medicine in stock, cheapest first. */
    static Task<List<Offer>> find(String medicine) {
        String word = Offer.searchWord(medicine);
        return db().collection("products").orderBy("nameLower")
                .startAt(word).endAt(word + "\uf8ff").limit(100).get(Source.SERVER)
                .onSuccessTask(result -> {
                    Map<String, Task<DocumentSnapshot>> pharmacies = new HashMap<>();
                    for (DocumentSnapshot document : result) {
                        String id = document.getString("pharmacyId");
                        if (id != null && !pharmacies.containsKey(id)) {
                            pharmacies.put(id, db().collection("pharmacies").document(id)
                                    .get(Source.SERVER));
                        }
                    }
                    return Tasks.whenAll(pharmacies.values()).onSuccessTask(done -> {
                        List<Offer> offers = new ArrayList<>();
                        for (DocumentSnapshot document : result) {
                            Task<DocumentSnapshot> loaded =
                                    pharmacies.get(document.getString("pharmacyId"));
                            if (loaded != null && loaded.getResult().exists()) {
                                DocumentSnapshot pharmacy = loaded.getResult();
                                if (Boolean.TRUE.equals(pharmacy.get("closed"))) {
                                    continue;
                                }
                                offers.add(new Offer(toProduct(document), text(pharmacy, "name"),
                                        text(pharmacy, "place"), text(pharmacy, "phone")));
                            }
                        }
                        return Tasks.forResult(Offer.inStock(offers));
                    });
                });
    }

    private static String text(DocumentSnapshot document, String field) {
        String value = document.getString(field);
        return value == null ? "" : value;
    }

    static Task<Void> deleteProduct(String id) {
        DocumentReference ref = db().collection("products").document(id);
        return db().runTransaction(transaction -> {
            transaction.delete(ref);
            return null;
        });
    }
}
