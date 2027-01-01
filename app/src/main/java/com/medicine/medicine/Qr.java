package com.medicine.medicine;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.util.Log;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A patient's address as a QR code, so that nobody has to type it at a counter. It never holds the
 * PIN: a photo of the code alone must not open a prescription.
 */
final class Qr {
    private static final int SIZE = 600;

    private Qr() {
    }

    static BitMatrix encode(String address) throws WriterException {
        return new QRCodeWriter().encode(address, BarcodeFormat.QR_CODE, SIZE, SIZE,
                Collections.singletonMap(EncodeHintType.MARGIN, 2));
    }

    /** Black on white whatever the app looks like, because scanners need the contrast. */
    static ImageView view(Context context, String address) {
        ImageView view = new ImageView(context);
        view.setAdjustViewBounds(true);
        view.setContentDescription("QR: " + address);
        int padding = (int) (24 * context.getResources().getDisplayMetrics().density);
        view.setPadding(padding, padding / 2, padding, 0);
        try {
            BitMatrix code = encode(address);
            int[] pixels = new int[SIZE * SIZE];
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    pixels[y * SIZE + x] = code.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }
            view.setImageBitmap(Bitmap.createBitmap(pixels, SIZE, SIZE, Bitmap.Config.RGB_565));
        } catch (WriterException e) {
            Log.w("Qr", "Could not draw the code", e);
        }
        return view;
    }

    static AlertDialog show(Context context, String address) {
        return new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_Medicine_Dialog)
                .setTitle(address)
                .setMessage("Dermanhanada şu kody görkeziň we PIN belgiňizi aýdyň.")
                .setView(view(context, address))
                .setPositiveButton("Ýap", null)
                .show();
    }

    /** Asks for the camera the first time. The scanner reads the code on the phone itself. */
    static void scanInto(ComponentActivity activity, EditText input) {
        List<ActivityResultLauncher<ScanOptions>> scanner = new ArrayList<>();
        scanner.add(activity.getActivityResultRegistry().register("scan", new ScanContract(),
                result -> {
                    scanner.get(0).unregister();
                    if (result.getContents() == null) {
                        return;
                    }
                    String address = PatientAddress.normalize(result.getContents());
                    if (address == null) {
                        message(activity, "Bu eSaglyk kody däl!");
                    } else {
                        input.setError(null);
                        input.setText(address);
                    }
                }));
        scanner.get(0).launch(new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("QR kody çarçuwa getiriň")
                .setBeepEnabled(false)
                .setOrientationLocked(true));
    }

    private static void message(Activity activity, String text) {
        Toast.makeText(activity, text, Toast.LENGTH_LONG).show();
    }
}
