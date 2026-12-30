package com.medicine.medicine;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Locale;

final class Patient {
    final String address;
    final String fullName;
    /** yyyy-MM-dd */
    final String birthDate;
    final String place;
    final String gender;

    Patient(String address, String fullName, String birthDate, String place, String gender) {
        this.address = address;
        this.fullName = fullName;
        this.birthDate = birthDate;
        this.place = place;
        this.gender = gender;
    }

    static Patient from(DocumentSnapshot document) {
        return new Patient(document.getId(), text(document, "fullName"),
                text(document, "birthDate"),
                (text(document, "province") + " " + text(document, "city")).trim(),
                text(document, "gender"));
    }

    private static String text(DocumentSnapshot document, String field) {
        Object value = document.get(field);
        return value instanceof String ? (String) value : "";
    }

    /** For example "05.10.2010  •  Erkek  •  Balkan Balkanabat". */
    String details() {
        String[] date = birthDate.split("-");
        String born = date.length == 3 ? date[2] + "." + date[1] + "." + date[0] : birthDate;
        return born + "  •  " + ("female".equals(gender) ? "Aýal" : "Erkek") + "  •  " + place;
    }

    String initial() {
        return fullName.isEmpty() ? "?"
                : new String(Character.toChars(fullName.codePointAt(0))).toUpperCase(Locale.ROOT);
    }

    /** Matches part of the name, or of the address with or without its dashes. */
    boolean matches(String search) {
        String wanted = search.trim().toLowerCase(Locale.ROOT);
        String code = wanted.replaceAll("[\\s-]", "");
        return fullName.toLowerCase(Locale.ROOT).contains(wanted)
                || (!code.isEmpty() && address.replace("-", "").toLowerCase(Locale.ROOT)
                .contains(code));
    }
}
