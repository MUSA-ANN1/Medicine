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
    static final String CANCELLED = "cancelled";

    final String id;
    final Date createdAt;
    final List<Medicine> medicines;
    /** Positions already handed over. Missing for what was given before PINs were added. */
    final List<Integer> givenItems;
    final String doctorId;
    /** Empty for prescriptions from before names were saved. */
    final String doctorName;
    /** The doctor took it back, so nothing on it may be given. */
    final boolean cancelled;

    Prescription(String id, Date createdAt, List<Medicine> medicines) {
        this(id, createdAt, medicines, Collections.emptyList());
    }

    Prescription(String id, Date createdAt, List<Medicine> medicines, List<Integer> givenItems) {
        this(id, createdAt, medicines, givenItems, "", "", false);
    }

    Prescription(String id, Date createdAt, List<Medicine> medicines, List<Integer> givenItems,
                 String doctorId, String doctorName, boolean cancelled) {
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.cancelled = cancelled;
        this.givenItems = givenItems;
        this.id = id;
        this.createdAt = createdAt;
        this.medicines = medicines;
    }

    static List<Prescription> fromAll(QuerySnapshot result) {
        List<Prescription> prescriptions = new ArrayList<>();
        for (DocumentSnapshot document : result) {
            prescriptions.add(new Prescription(document.getId(), document.getDate("createdAt"),
                    Medicine.fromItems(document.get("items")), givenItems(document),
                    text(document, "doctorId"), text(document, "doctorName"),
                    CANCELLED.equals(document.get("status"))));
        }
        return prescriptions;
    }

    private static String text(DocumentSnapshot document, String field) {
        Object value = document.get(field);
        return value instanceof String ? (String) value : "";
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
        if (cancelled) {
            return false;
        }
        for (Medicine medicine : medicines) {
            if (!given.containsKey(givenId(medicine))) {
                return true;
            }
        }
        return false;
    }

    /** Only its own doctor, and only while no pharmacy has given anything from it. */
    boolean canCancel(String uid, Map<String, Given> given) {
        if (cancelled || !doctorId.equals(uid) || !givenItems.isEmpty()) {
            return false;
        }
        for (Medicine medicine : medicines) {
            if (given.containsKey(givenId(medicine))) {
                return false;
            }
        }
        return true;
    }

    /** For example "23.12.2026  14:05  •  Lukman: Name  •  Ýatyryldy". */
    String heading() {
        return date() + (doctorName.isEmpty() ? "" : "  •  Lukman: " + doctorName)
                + (cancelled ? "  •  Ýatyryldy" : "");
    }

    String date() {
        return createdAt == null ? ""
                : new SimpleDateFormat("dd.MM.yyyy  HH:mm", Locale.ROOT).format(createdAt);
    }
}
