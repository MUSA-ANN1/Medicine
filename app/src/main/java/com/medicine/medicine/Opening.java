package com.medicine.medicine;

import android.app.Activity;
import android.os.Build;
import android.window.SplashScreenView;

import androidx.annotation.RequiresApi;

import java.time.Duration;
import java.time.Instant;

/** Android's opening screen, with the logo that builds itself. */
@RequiresApi(Build.VERSION_CODES.S)
final class Opening {
    private static final int FADE_MS = 200;
    /** The page is never held back longer than the logo's movement. */
    private static final long LONGEST_WAIT_MS = 1000;

    private Opening() {
    }

    /** Lets the logo finish, then fades to the page. Android itself would cut the logo short. */
    static void finishLogoThen(Activity activity, Runnable showPage) {
        activity.getSplashScreen().setOnExitAnimationListener(view ->
                view.postDelayed(() -> {
                    showPage.run();
                    view.animate().alpha(0).setDuration(FADE_MS).setInterpolator(Motion.EASE_OUT)
                            .withEndAction(view::remove);
                }, remaining(view)));
    }

    private static long remaining(SplashScreenView view) {
        Instant start = view.getIconAnimationStart();
        Duration length = view.getIconAnimationDuration();
        if (start == null || length == null || !Motion.isOn(view.getContext())) {
            return 0;
        }
        long left = Duration.between(Instant.now(), start.plus(length)).toMillis();
        return Math.max(0, Math.min(LONGEST_WAIT_MS, left));
    }
}
