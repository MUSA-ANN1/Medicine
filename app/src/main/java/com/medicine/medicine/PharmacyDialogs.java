package com.medicine.medicine;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Forms used by the pharmacy screen. They stay open until the caller dismisses them. */
final class PharmacyDialogs {
    interface OnProduct {
        void save(Product product, AlertDialog dialog);
    }

    interface OnProfile {
        void save(String name, String place, String phone, AlertDialog dialog);
    }

    private PharmacyDialogs() {
    }

    /** Pass null to add a new product. */
    static AlertDialog product(Context context, Product old, OnProduct listener) {
        View form = LayoutInflater.from(context).inflate(R.layout.dialog_product, null);
        EditText name = form.findViewById(R.id.input_name);
        EditText price = form.findViewById(R.id.input_price);
        EditText quantity = form.findViewById(R.id.input_quantity);
        if (old != null) {
            name.setText(old.name);
            price.setText(Product.formatPrice(old.priceTenge));
            quantity.setText(String.valueOf(old.quantity));
        }

        AlertDialog dialog = show(context, old == null ? "Täze derman" : "Dermany üýtgetmek", form);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nameText = text(name);
            long priceTenge = Product.parsePrice(text(price));
            int count = Product.parseQuantity(text(quantity));
            name.setError(nameText.isEmpty() ? "Adyny ýazyň" : null);
            price.setError(priceTenge < 0 ? "Bahasy nädogry" : null);
            quantity.setError(count < 0 ? "Sany nädogry" : null);
            if (!nameText.isEmpty() && priceTenge >= 0 && count >= 0) {
                listener.save(new Product(old == null ? null : old.id, nameText, priceTenge, count),
                        dialog);
            }
        });
        return dialog;
    }

    static AlertDialog profile(Context context, String oldName, String oldPlace, String oldPhone,
                               OnProfile listener) {
        View form = LayoutInflater.from(context).inflate(R.layout.dialog_pharmacy, null);
        EditText name = form.findViewById(R.id.input_name);
        EditText place = form.findViewById(R.id.input_place);
        EditText phone = form.findViewById(R.id.input_phone);
        name.setText(oldName);
        place.setText(oldPlace);
        phone.setText(oldPhone);

        AlertDialog dialog = show(context, "Dermanhana barada", form);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String nameText = text(name);
            String placeText = text(place);
            name.setError(nameText.isEmpty() ? "Adyny ýazyň" : null);
            place.setError(placeText.isEmpty() ? "Salgysyny ýazyň" : null);
            if (!nameText.isEmpty() && !placeText.isEmpty()) {
                listener.save(nameText, placeText, text(phone), dialog);
            }
        });
        return dialog;
    }

    private static AlertDialog show(Context context, String title, View form) {
        // The save button gets its listener after show(), so bad input does not close the form.
        return new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle(title)
                .setView(form)
                .setPositiveButton("Ýatda sakla", null)
                .setNegativeButton("Goýbolsun", null)
                .show();
    }

    private static String text(EditText input) {
        return input.getText().toString().trim();
    }
}
