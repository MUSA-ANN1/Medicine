package com.medicine.medicine;

/** What an account can be used as. One account may have several roles. */
enum Role {
    DOCTOR("doctor", "Lukman"),
    PHARMACY("pharmacy", "Dermanhana"),
    ADMIN("admin", "Administrator"),
    /** Controls pharmacies and admins. Signs in as an administrator, but gets another screen. */
    ULTRA("ultra", "Owner"),
    /** Any signed-in account; needs no approval. */
    USER(null, "Ulanyjy");

    /** Field name in roles/{uid}, also used in firestore.rules. Null if no approval is needed. */
    final String field;
    final String title;

    Role(String field, String title) {
        this.field = field;
        this.title = title;
    }

    /** The role being asked for, from the button pressed on the start screen. */
    static Role forLogin(String kar, boolean adminChecked) {
        switch (kar) {
            case "l":
                return adminChecked ? ADMIN : DOCTOR;
            case "d":
                return PHARMACY;
            default:
                return USER;
        }
    }
}
