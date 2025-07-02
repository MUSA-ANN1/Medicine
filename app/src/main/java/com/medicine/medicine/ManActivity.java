package com.medicine.medicine;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ManActivity extends AppCompatActivity {
    public static Fragment homeFragment = new HomeFragment();
    public static Fragment addFragment = new AddFragment();
    public static Fragment bookFragment = new BookFragment();
    public static Fragment profileFragment = new ProfileFragment();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_man);

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);

        setCurrentFragment(homeFragment);

        bottomNavigationView.setOnNavigationItemSelectedListener(item -> {
            if (item.getItemId() == R.id.home0) {setCurrentFragment(homeFragment);}
            else if (item.getItemId() == R.id.add0) {setCurrentFragment(addFragment);}
            else if (item.getItemId() == R.id.book0) {setCurrentFragment(bookFragment);}
            else if (item.getItemId() == R.id.profile0) {setCurrentFragment(profileFragment);}

            return true;
        });
    }

    public void setCurrentFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.flFragment, fragment)
                .commit();
    }
}