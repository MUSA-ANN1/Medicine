package com.medicine.medicine;

import android.content.Context;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.security.SecureRandom;
import java.util.Locale;

/** The six-digit code that a patient gives a pharmacy together with their address. */
final class Pin {
    private static final SecureRandom RANDOM = new SecureRandom();

    private Pin() {
    }

    /** Always random, because people choose codes that are easy to guess. */
    static String generate() {
        return String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
    }

    static boolean isValid(String pin) {
        return pin.matches("[0-9]{6}");
    }

    /** The only time a PIN is ever shown, so it does not close by a tap beside it. */
    static AlertDialog show(Context context, String address, String pin) {
        return new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle("PIN: " + pin)
                .setMessage("Salgy: " + address + "\n\nHassa salgysyny we PIN-ini ýazyp alsyn. "
                        + "PIN täzeden görkezilmeýär; unudylsa, täzesi alynýar.")
                .setView(Qr.view(context, address))
                .setPositiveButton("Ýazyldy", null)
                .setCancelable(false)
                .show();
    }
}
