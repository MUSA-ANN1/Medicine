package com.medicine.medicine;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Date;

public class AddFragment extends Fragment {

    @SuppressLint({"MissingInflatedId", "LocalSuppress"})
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add, container, false);

        CardView cardViewa = view.findViewById(R.id.cardView_A);
        CheckBox checkBoxa = view.findViewById(R.id.checkBox_A);
        CardView cardViewe = view.findViewById(R.id.cardView_E);
        CheckBox checkBoxe = view.findViewById(R.id.checkBox_E);

        TextInputEditText ady = view.findViewById(R.id.ady);
        TextInputEditText familiya = view.findViewById(R.id.familiya);
        TextInputEditText ata_ady = view.findViewById(R.id.ata_ady);
        TextInputEditText doglan = view.findViewById(R.id.doglan);
        TextInputEditText yer = view.findViewById(R.id.yer);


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
            String err = "Maglumatlary dolduryň!";
                                                   /***************************/
            String[] place = PatientForm.splitPlace(yer.getText().toString());
            String birthDate = PatientForm.toIsoDate(doglan.getText().toString(), new Date());
            boolean incomplete = ady.getText().toString().trim().isEmpty()
                    || familiya.getText().toString().trim().isEmpty()
                    || place == null
                    || (!checkBoxa.isChecked() && !checkBoxe.isChecked());
            if (incomplete) {
                Toast.makeText(getContext(), err, Toast.LENGTH_SHORT).show();
            } else if (birthDate == null) {
                Toast.makeText(getContext(), "Doglan senesi nädogry! (gg.aa.ýýýý)", Toast.LENGTH_SHORT).show();
            } else {
                /******************************************************/
                String afa = ady.getText().toString().trim() + " "
                        + familiya.getText().toString().trim() + " "
                        + ata_ady.getText().toString().trim();

                DermanFragment.ady = afa.trim();
                DermanFragment.doglan = birthDate;
                DermanFragment.welayat = place[0];
                DermanFragment.saher = place[1];

                if (checkBoxa.isChecked()) {
                    DermanFragment.jyns = "A";
                } else if (checkBoxe.isChecked()) {
                    DermanFragment.jyns = "E";
                }

                Motion.push(requireActivity().getSupportFragmentManager().beginTransaction())
                        .replace(R.id.flFragment, new DermanFragment())
                        .addToBackStack(null)
                        .commit();
            }

        });

        return view;
    }

}