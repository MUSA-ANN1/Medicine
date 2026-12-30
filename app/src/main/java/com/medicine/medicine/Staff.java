package com.medicine.medicine;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** An account that works in the app, or a doctor asking to. */
final class Staff {
    final String uid;
    final String name;
    final String email;
    /** The admin who approved this doctor; empty if none. */
    final String adminId;
    /** True for a role the account has, false for one that was taken away. */
    private final Map<Role, Boolean> roles;

    Staff(String uid, String name, String email, String adminId, Map<Role, Boolean> roles) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.adminId = adminId;
        this.roles = roles;
    }

    static Staff fromRole(DocumentSnapshot document) {
        Map<Role, Boolean> roles = new EnumMap<>(Role.class);
        for (Role role : Role.values()) {
            if (role.field != null && document.get(role.field) instanceof Boolean) {
                roles.put(role, document.getBoolean(role.field));
            }
        }
        return new Staff(document.getId(), text(document, "name"), text(document, "email"),
                text(document, "adminId"), roles);
    }

    static Staff fromRequest(DocumentSnapshot document) {
        return new Staff(document.getId(), text(document, "name"), text(document, "email"), "",
                Collections.emptyMap());
    }

    private static String text(DocumentSnapshot document, String field) {
        Object value = document.get(field);
        return value instanceof String ? (String) value : "";
    }

    boolean has(Role role) {
        return Boolean.TRUE.equals(roles.get(role));
    }

    boolean lost(Role role) {
        return Boolean.FALSE.equals(roles.get(role));
    }

    /** Doctors without an admin can be managed by any admin. */
    boolean isManagedBy(String admin) {
        return adminId.isEmpty() || adminId.equals(admin);
    }

    /** Accounts approved in the console have no name, so fall back to something recognisable. */
    String title() {
        if (!name.isEmpty()) {
            return name;
        }
        return email.isEmpty() ? "Adsyz (" + uid.substring(0, Math.min(6, uid.length())) + ")" : email;
    }
}
