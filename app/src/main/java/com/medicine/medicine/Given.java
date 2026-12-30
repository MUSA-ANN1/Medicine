package com.medicine.medicine;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Which pharmacy handed over a medicine, and when. */
final class Given {
    final String pharmacyName;
    final Date givenAt;

    Given(String pharmacyName, Date givenAt) {
        this.pharmacyName = pharmacyName;
        this.givenAt = givenAt;
    }

    /** Records by ID, see Prescription.givenId. */
    static Map<String, Given> fromAll(QuerySnapshot result) {
        Map<String, Given> given = new HashMap<>();
        for (DocumentSnapshot document : result) {
            given.put(document.getId(), new Given(document.getString("pharmacyName"),
                    document.getDate("givenAt")));
        }
        return given;
    }

    /** For example "Berildi: 23.12.2026, Pharmacy". */
    String describe() {
        String date = givenAt == null ? ""
                : new SimpleDateFormat("dd.MM.yyyy", Locale.ROOT).format(givenAt) + ", ";
        return "Berildi: " + date + (pharmacyName == null ? "" : pharmacyName);
    }
}
