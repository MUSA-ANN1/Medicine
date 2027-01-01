package com.medicine.medicine;

import android.app.Activity;
import android.app.Application;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

/** Tells people on every screen when there is no internet, instead of leaving them waiting. */
public class App extends Application implements Application.ActivityLifecycleCallbacks {
    /** Changing from Wi-Fi to mobile data is offline for a moment, which nobody needs to see. */
    private static final int WAIT_MS = 1500;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable show = this::showNotice;
    private Activity current;
    private boolean online = true;

    @Override
    public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(this);
        ConnectivityManager manager = getSystemService(ConnectivityManager.class);
        setOnline(manager.getActiveNetwork() != null);
        manager.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                main.post(() -> setOnline(true));
            }

            @Override
            public void onLost(@NonNull Network network) {
                main.post(() -> setOnline(false));
            }
        });
    }

    void setOnline(boolean online) {
        this.online = online;
        main.removeCallbacks(show);
        main.postDelayed(show, online ? 0 : WAIT_MS);
    }

    private void showNotice() {
        if (current == null) {
            return;
        }
        FrameLayout content = current.findViewById(android.R.id.content);
        View notice = content.findViewById(R.id.offline_notice);
        if (notice == null && !online) {
            notice = notice(content);
            content.addView(notice);
        }
        if (notice != null) {
            notice.setVisibility(online ? View.GONE : View.VISIBLE);
        }
    }

    private View notice(FrameLayout content) {
        TextView view = new TextView(content.getContext());
        view.setId(R.id.offline_notice);
        view.setText("Internet ýok");
        view.setTextColor(ContextCompat.getColor(this, R.color.white));
        view.setTextSize(14);
        view.setBackgroundResource(R.drawable.offline);
        view.setPadding(Motion.dp(content, 16), Motion.dp(content, 6), Motion.dp(content, 16),
                Motion.dp(content, 6));
        view.setElevation(Motion.dp(content, 6));
        view.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        place.topMargin = Motion.dp(content, 40);
        view.setLayoutParams(place);
        return view;
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        current = activity;
        showNotice();
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
        if (current == activity) {
            current = null;
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle state) {
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle state) {
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
    }
}
