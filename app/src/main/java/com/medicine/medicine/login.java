package com.medicine.medicine;

import android.content.Intent;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Objects;

public class login extends AppCompatActivity {
    public static String kar = "";
    public static int goz_ucn = 0;
    EditText e = null;
    ImageView i = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        i = findViewById(R.id.imageView5);
        e = findViewById(R.id.editTextTextPassword);

        if (savedInstanceState != null) {
            if (goz_ucn == 1) {
                e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                e.setHint("parolyňyz");
                i.setImageResource(R.drawable.goz_a);
                goz_ucn = 1;
            } else {
                e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                e.setHint("* * * * * * * * * * * *");
                i.setImageResource(R.drawable.goz_y);
                goz_ucn = 0;
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState, @NonNull PersistableBundle outPersistentState) {
        super.onSaveInstanceState(outState, outPersistentState);

        outState.putInt("goz_ucn", goz_ucn);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        finish();
    }

    public void acyl(View v) {
        if (Objects.equals(kar, "l")) {
            lukman();
        } else if (Objects.equals(kar, "d")) {
            derman();
        }
    }

    public void lukman() {
        startActivity(new Intent(login.this, ManActivity.class));
    }

    public void derman() {
        /*startActivity(new Intent(login.this, ManActivity.class));*/
    }

    public void goz(View v) {
        if (goz_ucn == 0) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            e.setHint("parolyňyz");
            i.setImageResource(R.drawable.goz_a);
            goz_ucn = 1;
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            e.setHint("* * * * * * * * * * * *");
            i.setImageResource(R.drawable.goz_y);
            goz_ucn = 0;
        }
        e.setSelection(e.getText().length());
    }
}