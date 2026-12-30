package com.medicine.medicine;

import android.animation.ValueAnimator;
import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;

import java.util.Random;

/** Shows an example of a patient address, whose characters roll into place one after another. */
public class AddressView extends AppCompatTextView {
    private static final String ADDRESS = "MD-2345-6789-F";
    /** The part that is the same in every address. */
    private static final int FIXED = 3;

    private final Random random = new Random();
    private ValueAnimator roll;

    public AddressView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        setText(ADDRESS);
    }

    void roll() {
        if (!Motion.isOn(getContext())) {
            return;
        }
        if (roll != null) {
            roll.cancel();
        }
        roll = ValueAnimator.ofInt(FIXED, ADDRESS.length());
        roll.setDuration(1100);
        roll.setStartDelay(250);
        roll.addUpdateListener(animation -> setText(rolled((int) animation.getAnimatedValue())));
        setText(rolled(FIXED));
        roll.start();
    }

    private String rolled(int settled) {
        StringBuilder text = new StringBuilder(ADDRESS.substring(0, settled));
        for (int i = settled; i < ADDRESS.length(); i++) {
            text.append(ADDRESS.charAt(i) == '-' ? '-' : PatientAddress.ALPHABET.charAt(
                    random.nextInt(PatientAddress.ALPHABET.length())));
        }
        return text.toString();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (roll != null) {
            roll.cancel();
        }
    }
}
