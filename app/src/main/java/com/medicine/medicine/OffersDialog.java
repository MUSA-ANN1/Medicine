package com.medicine.medicine;

import android.app.Activity;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Shows which pharmacies have a medicine and at what price. */
final class OffersDialog {
    private OffersDialog() {
    }

    /** onRemove is offered as a "Poz" button; pass null to leave it out. */
    static void show(Activity activity, String medicine, Runnable onRemove) {
        MaterialAlertDialogBuilder builder =
                new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle(medicine)
                        .setMessage("Gözlenýär...")
                        .setPositiveButton("Ýap", null);
        if (onRemove != null) {
            builder.setNegativeButton("Poz", (d, which) -> onRemove.run());
        }
        AlertDialog dialog = builder.show();
        PharmacyStore.find(medicine).addOnCompleteListener(activity, task -> {
            if (!task.isSuccessful()) {
                Log.w("OffersDialog", "Could not search", task.getException());
                dialog.setMessage("Maglumat ýüklenmedi!");
            } else if (task.getResult().isEmpty()) {
                dialog.setMessage("Bu derman dermanhanalarda tapylmady.");
            } else {
                dialog.setMessage(Offer.describe(task.getResult()));
            }
        });
    }
}
