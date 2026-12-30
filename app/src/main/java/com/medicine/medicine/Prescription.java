package com.medicine.medicine;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Medicines prescribed together. */
final class Prescription {
    final String id;
    final Date createdAt;
    final List<Medicine> medicines;
    /** Positions already handed over. Missing for what was given before PINs were added. */
    final List<Integer> givenItems;

    Prescription(String id, Date createdAt, List<Medicine> medicines) {
        this(id, createdAt, medicines, Collections.emptyList());
    }

    Prescription(String id, Date createdAt, List<Medicine> medicines, List<Integer> givenItems) {
        this.givenItems = givenItems;
        this.id = id;
        this.createdAt = createdAt;
        this.medicines = medicines;
    }

    static List<Prescription> fromAll(QuerySnapshot result) {
        List<Prescription> prescriptions = new ArrayList<>();
        for (DocumentSnapshot document : result) {
            prescriptions.add(new Prescription(document.getId(), document.getDate("createdAt"),
                    Medicine.fromItems(document.get("items")), givenItems(document)));
        }
        return prescriptions;
    }

    static List<Integer> givenItems(DocumentSnapshot document) {
        List<Integer> result = new ArrayList<>();
        Object saved = document.get("givenItems");
        if (saved instanceof List) {
            for (Object item : (List<?>) saved) {
                result.add(((Number) item).intValue());
            }
        }
        return result;
    }

    static void sortNewestFirst(List<Prescription> prescriptions) {
        Collections.sort(prescriptions, (a, b) -> b.createdAt.compareTo(a.createdAt));
    }

    /** ID of the record that a medicine was handed over. Must match firestore.rules. */
    static String givenId(String prescriptionId, int item) {
        return prescriptionId + "_" + item;
    }

    String givenId(Medicine medicine) {
        return givenId(id, medicine.index);
    }

    /** True if at least one medicine has not been handed over yet. */
    boolean isWaiting(Map<String, Given> given) {
        for (Medicine medicine : medicines) {
            if (!given.containsKey(givenId(medicine))) {
                return true;
            }
        }
        return false;
    }

    String date() {
        return createdAt == null ? ""
                : new SimpleDateFormat("dd.MM.yyyy  HH:mm", Locale.ROOT).format(createdAt);
    }
}
