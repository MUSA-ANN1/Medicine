package com.medicine.medicine;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.text.InputType;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Objects;

public class login extends AppCompatActivity {
    public static String kar = "";
    CheckBox c = null;

    @SuppressLint({"MissingInflatedId", "LocalSuppress"})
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

        c = findViewById(R.id.checkBox);


        if (Objects.equals(kar, "d")) {
            c.setVisibility(View.INVISIBLE);
        }

        int gok = ContextCompat.getColor(this, R.color.main_blue);
        int seri = ContextCompat.getColor(this, R.color.text_grey);

        TextInputEditText editText = findViewById(R.id.passEditText);
        TextInputLayout text = findViewById(R.id.TextInputLayout);

        editText.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    text.setStartIconTintList(ColorStateList.valueOf(gok));
                } else {
                    text.setStartIconTintList(ColorStateList.valueOf(seri));
                }

            }
        });

        TextInputEditText editText1 = findViewById(R.id.emailEditText);
        TextInputLayout text1 = findViewById(R.id.TextInputLayout2);

        editText1.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (hasFocus) {
                    text1.setStartIconTintList(ColorStateList.valueOf(gok));
                } else {
                    text1.setStartIconTintList(ColorStateList.valueOf(seri));
                }

            }
        });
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

}