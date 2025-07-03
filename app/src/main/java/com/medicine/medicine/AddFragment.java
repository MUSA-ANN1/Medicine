package com.medicine.medicine;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

public class AddFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add, container, false);

        CardView cardViewa = view.findViewById(R.id.cardView_A);
        CheckBox checkBoxa = view.findViewById(R.id.checkBox_A);
        CardView cardViewe = view.findViewById(R.id.cardView_E);
        CheckBox checkBoxe = view.findViewById(R.id.checkBox_E);



        cardViewa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                if (!checkBoxa.isChecked() && checkBoxe.isChecked()) {
                    checkBoxa.setChecked(!checkBoxa.isChecked());
                    checkBoxe.setChecked(!checkBoxe.isChecked());
                } else {
                    checkBoxe.setChecked(!checkBoxe.isChecked());
                    checkBoxa.setChecked(!checkBoxa.isChecked());
                }
            }
        });

        cardViewe.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                if (!checkBoxe.isChecked() && checkBoxa.isChecked()) {
                    checkBoxe.setChecked(!checkBoxe.isChecked());
                    checkBoxa.setChecked(!checkBoxa.isChecked());
                } else {
                    checkBoxa.setChecked(!checkBoxa.isChecked());
                    checkBoxe.setChecked(!checkBoxe.isChecked());
                }
            }
        });

        checkBoxe.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                if (checkBoxe.isChecked() && !checkBoxa.isChecked() ) {
                    checkBoxe.setChecked(!checkBoxe.isChecked());
                } else {
                    checkBoxa.setChecked(!checkBoxa.isChecked());
                }
            }
        });

        checkBoxa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                if (checkBoxa.isChecked() && !checkBoxe.isChecked() ) {
                    checkBoxa.setChecked(!checkBoxa.isChecked());
                } else {
                    checkBoxe.setChecked(!checkBoxe.isChecked());
                }
            }
        });

        MaterialButton button = view.findViewById(R.id.button_d);
        button.setOnClickListener(v -> {
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.flFragment, new DermanFragment())
                    .addToBackStack(null)
                    .commit();
        });

        return view;
    }

}