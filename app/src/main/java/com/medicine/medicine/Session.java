package com.medicine.medicine;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

/**
 * Keeps an account logged in. Firebase itself remembers the login, never the password; this adds
 * which screen the account was using, because one account can have several roles.
 */
final class Session {
    private static final String ROLE = "role";
    private static final String UID = "uid";

    private Session() {
    }

    private static SharedPreferences saved(Context context) {
        return context.getSharedPreferences("session", Context.MODE_PRIVATE);
    }

    static void save(Context context, Role role) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            saved(context).edit().putString(UID, user.getUid()).putString(ROLE, role.name())
                    .apply();
        }
    }

    /** What the logged-in account was using, or null if someone has to log in first. */
    static Role role(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? null : roleOf(user.getUid(), saved(context).getString(UID, null),
                saved(context).getString(ROLE, null));
    }

    static Role roleOf(String uid, String savedUid, String savedRole) {
        if (!uid.equals(savedUid)) {
            return null;
        }
        for (Role role : Role.values()) {
            if (role.name().equals(savedRole)) {
                return role;
            }
        }
        return null;
    }

    static Class<? extends Activity> screen(Role role) {
        switch (role) {
            case DOCTOR:
                return ManActivity.class;
            case PHARMACY:
                return PharmacyActivity.class;
            case ADMIN:
                return AdminActivity.class;
            case ULTRA:
                return UltraActivity.class;
            default:
                return UserActivity.class;
        }
    }

    /** Leaves nothing behind the screen, so that Back closes the app instead of showing the login. */
    static void open(Activity activity, Role role) {
        activity.startActivity(new Intent(activity, screen(role))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    static void signOut(Activity activity) {
        FirebaseAuth.getInstance().signOut();
        saved(activity).edit().clear().apply();
        // They name medicines, which the next person on this phone must not see.
        Reminders.clear(activity);
        activity.startActivity(new Intent(activity, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
    }

    /**
     * Logs out if the account was closed or lost this role since the last time. Without internet
     * nothing happens; the server refuses such an account anyway.
     */
    static void check(Activity activity) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        Role role = role(activity);
        if (user == null || role == null) {
            return;
        }
        user.reload().onSuccessTask(done -> PrescriptionStore.grantedRole(user.getUid(), role))
                .addOnCompleteListener(activity, task -> {
                    boolean closed = task.getException() instanceof FirebaseAuthInvalidUserException;
                    boolean refused = task.isSuccessful() && task.getResult() == null;
                    if (closed || refused) {
                        Toast.makeText(activity, "Rugsadyňyz ýok. Täzeden giriň.",
                                Toast.LENGTH_LONG).show();
                        signOut(activity);
                    } else if (!task.isSuccessful()) {
                        Log.w("Session", "Could not check the account", task.getException());
                    }
                });
    }
}
