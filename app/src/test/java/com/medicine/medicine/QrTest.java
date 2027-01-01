package com.medicine.medicine;

import static org.junit.Assert.assertEquals;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;

import org.junit.Test;

public class QrTest {
    @Test
    public void aScannerReadsTheAddressBack() throws Exception {
        String address = PatientAddress.generate();
        BitMatrix code = Qr.encode(address);
        int[] pixels = new int[code.getWidth() * code.getHeight()];
        for (int y = 0; y < code.getHeight(); y++) {
            for (int x = 0; x < code.getWidth(); x++) {
                pixels[y * code.getWidth() + x] = code.get(x, y) ? 0xFF000000 : 0xFFFFFFFF;
            }
        }
        String read = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(
                new RGBLuminanceSource(code.getWidth(), code.getHeight(), pixels)))).getText();
        assertEquals(address, PatientAddress.normalize(read));
    }
}
