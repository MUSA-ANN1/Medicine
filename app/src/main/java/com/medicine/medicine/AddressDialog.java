package com.medicine.medicine;

import androidx.activity.ComponentActivity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Asks for a patient's address and stays open until it has no typos. */
final class AddressDialog {
    interface OnAddress {
        void open(String address);
    }

    interface OnAddressAndPin {
        /** The dialog stays open until the listener closes it. */
        void open(String address, String pin, AlertDialog dialog);
    }

    private AddressDialog() {
    }

    static AlertDialog show(ComponentActivity context, OnAddress listener) {
        View form = LayoutInflater.from(context).inflate(R.layout.dialog_address, null);
        EditText input = form.findViewById(R.id.input_address);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle("Hassanyň salgysy")
                        .setView(form)
                        .setPositiveButton("Aç", null)
                        .setNegativeButton("Goýbolsun", null)
                        .show();
        form.findViewById(R.id.scan).setOnClickListener(v -> Qr.scanInto(context, input));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String address = PatientAddress.normalize(input.getText().toString());
            if (address == null) {
                input.setError("Salgy nädogry");
            } else {
                dialog.dismiss();
                listener.open(address);
            }
        });
        return dialog;
    }

    static AlertDialog showWithPin(ComponentActivity context, OnAddressAndPin listener) {
        View form = LayoutInflater.from(context).inflate(R.layout.dialog_address_pin, null);
        EditText addressInput = form.findViewById(R.id.input_address);
        EditText pinInput = form.findViewById(R.id.input_pin);
        AlertDialog dialog =
                new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle("Hassanyň salgysy we PIN-i")
                        .setView(form)
                        .setPositiveButton("Aç", null)
                        .setNegativeButton("Goýbolsun", null)
                        .show();
        form.findViewById(R.id.scan).setOnClickListener(v -> Qr.scanInto(context, addressInput));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String address = PatientAddress.normalize(addressInput.getText().toString());
            String pin = pinInput.getText().toString();
            boolean pinOk = Pin.isValid(pin);
            addressInput.setError(address == null ? "Salgy nädogry" : null);
            pinInput.setError(pinOk ? null : "PIN 6 san bolmaly");
            if (address != null && pinOk) {
                listener.open(address, pin, dialog);
            }
        });
        return dialog;
    }
}
