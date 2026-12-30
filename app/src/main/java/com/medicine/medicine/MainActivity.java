package com.medicine.medicine;

import android.content.Intent;
import android.graphics.Outline;
import android.graphics.drawable.Animatable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.lang.ref.WeakReference;

public class MainActivity extends AppCompatActivity {
    private static final float BEHIND_SCALE = 0.07f;
    private static final int BEHIND_RADIUS_DP = 28;

    /** The first page while it exists, so that it can move back behind the login sheet. */
    private static WeakReference<View> page = new WeakReference<>(null);
    private static float radius;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // White icons, because the top of the page is blue.
        EdgeToEdge.enable(this, SystemBarStyle.dark(0), SystemBarStyle.light(0, 0x66000000));
        setContentView(R.layout.activity_main);
        View main = findViewById(R.id.main);
        page = new WeakReference<>(main);
        main.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        main.setClipToOutline(true);
        View hero = findViewById(R.id.main_hero);
        int top = hero.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(main, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            hero.setPadding(hero.getPaddingLeft(), top + bars.top, hero.getPaddingRight(),
                    hero.getPaddingBottom());
            return insets;
        });
        if (savedInstanceState == null) {
            enter();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // The page has already moved in behind the opening screen, so it does it again.
                Opening.finishLogoThen(this, this::enter);
            } else if (Motion.isOn(this)) {
                buildLogo();
            }
        }
    }

    private void enter() {
        Motion.rise(findViewById(R.id.main_title), findViewById(R.id.main_slip),
                findViewById(R.id.main_question), findViewById(R.id.main_doctor),
                findViewById(R.id.main_pharmacy), findViewById(R.id.main_user),
                findViewById(R.id.main_books));
        ((AddressView) findViewById(R.id.main_address)).roll();
    }

    /** Older phones have no opening screen, so the logo at the top builds itself instead. */
    void buildLogo() {
        ImageView logo = findViewById(R.id.main_logo);
        logo.setImageResource(R.drawable.logo_white_build);
        ((Animatable) logo.getDrawable()).start();
    }

    /** Moves the first page back as the sheet comes up: 0 is in place, 1 is fully behind. */
    static void showBehind(float progress) {
        View view = page.get();
        if (view == null) {
            return;
        }
        radius = Motion.dp(view, BEHIND_RADIUS_DP) * progress;
        view.setScaleX(1 - BEHIND_SCALE * progress);
        view.setScaleY(1 - BEHIND_SCALE * progress);
        view.invalidateOutline();
    }

    private void openLogin(String kar) {
        login.kar = kar;
        startActivity(new Intent(this, login.class));
        // The sheet brings its own movement.
        overridePendingTransition(0, 0);
    }

    public void lukman(View view) {
        openLogin("l");
    }

    public void derman(View view) {
        openLogin("d");
    }

    public void ulanyjy(View view) {
        openLogin("u");
    }

    public void kitap(View view) {
        startActivity(new Intent(MainActivity.this, Kitap.class));
    }
}
