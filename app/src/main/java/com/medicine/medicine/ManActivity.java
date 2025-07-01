package com.medicine.medicine;

import android.annotation.SuppressLint;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ManActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_man);

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);

        Fragment homeFragment = new HomeFragment();
        Fragment addFragment = new AddFragment();
        Fragment bookFragment = new BookFragment();
        Fragment profileFragment = new ProfileFragment();

        setCurrentFragment(homeFragment);

        bottomNavigationView.setOnNavigationItemSelectedListener(item -> {
            if (item.getItemId() == R.id.home0) {setCurrentFragment(homeFragment);}
            else if (item.getItemId() == R.id.add0) {setCurrentFragment(addFragment);}
            else if (item.getItemId() == R.id.book0) {setCurrentFragment(bookFragment);}
            else if (item.getItemId() == R.id.profile0) {setCurrentFragment(profileFragment);}

            return true;
        });
    }

    private void setCurrentFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.flFragment, fragment)
                .commit();
    }
}