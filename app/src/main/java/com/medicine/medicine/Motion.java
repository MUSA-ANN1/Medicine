package com.medicine.medicine;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import androidx.fragment.app.FragmentTransaction;

/** The app's movements, so that every screen moves the same way. */
final class Motion {
    static final Interpolator EASE_OUT = new PathInterpolator(0.23f, 1, 0.32f, 1);
    private static final int ENTER_MS = 280;
    private static final int STAGGER_MS = 45;
    /** Later rows share the last delay, so a long list does not keep anyone waiting. */
    private static final int MAX_STAGGERED = 8;
    private static final int RISE_DP = 14;

    private Motion() {
    }

    /** False if the phone's "Remove animations" setting is on. */
    static boolean isOn(Context context) {
        return Settings.Global.getFloat(context.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1) > 0;
    }

    /** Views fade in and rise, one after another. */
    static void rise(View... views) {
        for (int i = 0; i < views.length; i++) {
            View view = views[i];
            if (!isOn(view.getContext())) {
                return;
            }
            view.setAlpha(0);
            view.setTranslationY(dp(view, RISE_DP));
            view.animate().alpha(1).translationY(0).setDuration(ENTER_MS)
                    .setStartDelay((long) STAGGER_MS * Math.min(i, MAX_STAGGERED))
                    .setInterpolator(EASE_OUT);
        }
    }

    /** Raises a list's rows the first time it has any; later changes to the list do not move. */
    static void riseOnce(ViewGroup list) {
        if (list.getTag(R.id.motion_shown) != null) {
            return;
        }
        list.setTag(R.id.motion_shown, true);
        View[] rows = new View[list.getChildCount()];
        for (int i = 0; i < rows.length; i++) {
            rows[i] = list.getChildAt(i);
        }
        rise(rows);
    }

    /** For something refused: a short shake and a buzz. */
    static void shake(View view) {
        int far = dp(view, 6);
        ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0, -far, far, -far, far, -far / 2f, 0)
                .setDuration(300).start();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.REJECT);
        }
    }

    static void succeeded(View view) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM);
        }
    }

    /** A page that opens from another one comes in from the right and leaves the same way. */
    static FragmentTransaction push(FragmentTransaction transaction) {
        return transaction.setCustomAnimations(R.anim.push_in, R.anim.push_out,
                R.anim.pop_in, R.anim.pop_out);
    }

    static int dp(View view, float value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}
