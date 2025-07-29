package com.medicine.medicine;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    public void lukman(View view) {
        login.kar = "l";

        startActivity(new Intent(MainActivity.this, login.class));
    }

    public void derman(View view) {
        login.kar = "d";

        startActivity(new Intent(MainActivity.this, login.class));
    }

    public void kitap(View view) {
        startActivity(new Intent(MainActivity.this, Kitap.class));
    }



    /********************************/
    public static boolean developer_b;
    int san = 0;
    int a = 0;

    public void developer_mode(View v) {
        san++;
        if (san == 4) {
            if (a == 0) {
                developer_b = true;

                Toast.makeText(MainActivity.this, "You're in developer mode", Toast.LENGTH_SHORT).show();
                a++;
            } else {
                developer_b = false;

                Toast.makeText(MainActivity.this, "You're NOT in developer mode", Toast.LENGTH_SHORT).show();
                a--;
            }
            san = 0;
        }
    }
}