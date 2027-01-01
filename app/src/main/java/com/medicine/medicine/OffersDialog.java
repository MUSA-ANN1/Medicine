package com.medicine.medicine;

import android.app.Activity;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.app.AlertDialog;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/** Shows which pharmacies have a medicine, or a whole prescription, and at what price. */
final class OffersDialog {
    private OffersDialog() {
    }

    /** onRemove is offered as a "Poz" button; pass null to leave it out. */
    static void show(Activity activity, Medicine medicine, Runnable onRemove) {
        View content = View.inflate(activity, R.layout.dialog_list, null);
        AlertDialog dialog = open(activity, medicine.name, content, onRemove);
        String note = medicine.note.isEmpty() ? "" : medicine.note + "\n\n";
        dialog.setMessage(note + "Gözlenýär...");
        PharmacyStore.find(medicine.name).addOnCompleteListener(activity, task -> {
            if (!task.isSuccessful()) {
                failed(dialog, task.getException());
            } else if (task.getResult().isEmpty()) {
                dialog.setMessage(note + "Bu derman dermanhanalarda tapylmady.");
            } else {
                dialog.setMessage(note + "Dermanhanalar, iň arzany ýokarda:");
                for (Offer offer : task.getResult()) {
                    OfferViews.add(rows(content), offer);
                }
            }
        });
    }

    /** Compares pharmacies for everything that is still needed. */
    static void compare(Activity activity, List<Medicine> medicines) {
        View content = View.inflate(activity, R.layout.dialog_list, null);
        AlertDialog dialog = open(activity, "Dermanhanalary deňeşdirmek", content, null);
        dialog.setMessage("Gözlenýär...");
        List<Task<List<Offer>>> searches = new ArrayList<>();
        for (Medicine medicine : medicines) {
            searches.add(PharmacyStore.find(medicine.name));
        }
        Tasks.whenAll(searches).addOnCompleteListener(activity, task -> {
            if (!task.isSuccessful()) {
                failed(dialog, task.getException());
                return;
            }
            List<List<Offer>> offers = new ArrayList<>();
            for (Task<List<Offer>> search : searches) {
                offers.add(search.getResult());
            }
            showBaskets(dialog, rows(content), Basket.compare(medicines, offers),
                    medicines.size());
        });
    }

    static void showBaskets(AlertDialog dialog, ViewGroup rows, List<Basket> baskets,
                            int medicines) {
        dialog.setMessage(baskets.isEmpty()
                ? "Bu dermanlar hiç bir dermanhanada tapylmady."
                : medicines + " dermanyň jemi bahasy, iň amatlysy ýokarda:");
        for (Basket basket : baskets) {
            OfferViews.add(rows, basket, medicines);
        }
    }

    private static ViewGroup rows(View content) {
        return content.findViewById(R.id.dialog_rows);
    }

    private static AlertDialog open(Activity activity, String title, View content,
                                    Runnable onRemove) {
        MaterialAlertDialogBuilder builder =
                new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle(title)
                        .setMessage("")
                        .setView(content)
                        .setPositiveButton("Ýap", null);
        if (onRemove != null) {
            builder.setNegativeButton("Poz", (d, which) -> onRemove.run());
        }
        return builder.show();
    }

    private static void failed(AlertDialog dialog, Exception error) {
        Log.w("OffersDialog", "Could not search", error);
        dialog.setMessage("Maglumat ýüklenmedi!");
    }
}
