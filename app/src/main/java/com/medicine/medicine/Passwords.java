package com.medicine.medicine;

import android.app.Activity;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;

/** Changing a password, and asking for an email to replace a forgotten one. */
final class Passwords {
    private static final String TAG = "Passwords";
    private static final int MIN_LENGTH = 6;

    private Passwords() {
    }

    /** Asks for the old password too, so that an unlocked phone is not enough to take an account. */
    static AlertDialog change(Activity activity) {
        View form = activity.getLayoutInflater().inflate(R.layout.dialog_change_password, null);
        EditText old = form.findViewById(R.id.password_old);
        EditText first = form.findViewById(R.id.password_new);
        EditText second = form.findViewById(R.id.password_repeat);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle("Paroly üýtgetmek")
                        .setView(form)
                        .setPositiveButton("Üýtget", null)
                        .setNegativeButton("Goýbolsun", null)
                        .show();
        View button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        button.setOnClickListener(v -> {
            String oldText = old.getText().toString();
            String newText = first.getText().toString();
            boolean longEnough = newText.length() >= MIN_LENGTH;
            boolean repeated = newText.equals(second.getText().toString());
            old.setError(oldText.isEmpty() ? "Köne paroly ýazyň" : null);
            first.setError(longEnough ? null : "Azyndan 6 belgi");
            second.setError(repeated ? null : "Parollar gabat gelenok");
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (oldText.isEmpty() || !longEnough || !repeated || user == null) {
                return;
            }
            button.setEnabled(false);
            user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), oldText))
                    .onSuccessTask(result -> user.updatePassword(newText))
                    .addOnCompleteListener(activity, task -> {
                        button.setEnabled(true);
                        Exception error = task.getException();
                        if (task.isSuccessful()) {
                            dialog.dismiss();
                            message(activity, "Parol üýtgedildi");
                        } else if (error instanceof FirebaseAuthWeakPasswordException) {
                            // A kind of invalid credentials, so it has to be checked first.
                            first.setError("Has güýçli parol ýazyň");
                        } else if (error instanceof FirebaseAuthInvalidCredentialsException) {
                            old.setError("Köne parol nädogry");
                        } else {
                            failed(activity, error);
                        }
                    });
        });
        return dialog;
    }

    static AlertDialog forgot(Activity activity, String typedEmail) {
        View form = activity.getLayoutInflater().inflate(R.layout.dialog_email, null);
        EditText input = form.findViewById(R.id.input_email);
        input.setText(typedEmail);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle("Paroly unutdym")
                        .setMessage("Emailiňizi ýazyň. Täze parol goýmak üçin hat ibereris.")
                        .setView(form)
                        .setPositiveButton("Iber", null)
                        .setNegativeButton("Goýbolsun", null)
                        .show();
        View button = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        button.setOnClickListener(v -> {
            String email = input.getText().toString().trim();
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                input.setError("Email nädogry");
                return;
            }
            button.setEnabled(false);
            FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                    .addOnCompleteListener(activity, task -> {
                        button.setEnabled(true);
                        Exception error = task.getException();
                        if (error instanceof FirebaseNetworkException
                                || error instanceof FirebaseTooManyRequestsException) {
                            failed(activity, error);
                            return;
                        }
                        if (error != null) {
                            Log.w(TAG, "Reset email not sent", error);
                        }
                        // The same answer for an unknown email, so that nobody can test which exist.
                        dialog.dismiss();
                        message(activity, "Bu email bilen hasap bar bolsa, hat iberildi. "
                                + "Spam bukjasyny hem barlaň.");
                    });
        });
        return dialog;
    }

    private static void failed(Activity activity, Exception error) {
        Log.w(TAG, "Failed", error);
        message(activity, error instanceof FirebaseTooManyRequestsException
                ? "Gaty köp synanyşyk. Biraz garaşyň."
                : "Birikip bolmady, täzeden synanyşyň!");
    }

    private static void message(Activity activity, String text) {
        Toast.makeText(activity, text, Toast.LENGTH_LONG).show();
    }
}
