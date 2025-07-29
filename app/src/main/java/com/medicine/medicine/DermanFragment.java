package com.medicine.medicine;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Date;

public class DermanFragment extends Fragment {
    public static String ady;
    public static String doglan;
    public static String welayat;
    public static String saher;
    public static String jyns;

    @SuppressLint({"MissingInflatedId", "LocalSuppress"})
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_derman, container, false);

        TextView kod = view.findViewById(R.id.editText6);

        kod.setText(id(ady, doglan, welayat, saher));

        EditText et = view.findViewById(R.id.counter);
        Button plus = view.findViewById(R.id.plus_b);
        Button minus = view.findViewById(R.id.minus_m);

        plus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String p = String.valueOf(Integer.parseInt(et.getText().toString())+1);
                et.setText(p);
            }
        });

        minus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Integer.parseInt(et.getText().toString()) >= 2) {
                    String m = String.valueOf(Integer.parseInt(et.getText().toString())-1);
                    et.setText(m);
                }
            }
        });

        return view;
    }

    public static String id(String ady, String doglan, String welayat, String saher) {
        /*String ady = "Musa Annagulyyew Tuwakowic";
        String doglan = "05.10.2010";
        String welayat = "Balkan";
        String saher = "Balkanabat";*/

        String[] AFA = ady.split(" ");
        String[] yas = doglan.split("\\.");

        Date date = new Date();
        String yasy = String.valueOf(date.getYear() + 1900 - Integer.parseInt(yas[2]));

        String jyns = jynslar(AFA[1]);

        String full = String.valueOf(AFA[0].charAt(0))
                + String.valueOf(AFA[1].charAt(0))
                + String.valueOf(AFA[2].charAt(0))
                + yas[0] + yas[1] + yasy + jyns
                + welayat.charAt(0) + saher.charAt(0);

        return full;
    }

    public static String jynslar(String surname) {
        String lowerCaseSurname = surname.trim().toLowerCase();
        String ahyrky = "";

        if (jyns != "") {
            ahyrky = jyns;
        } else if (jyns == "") {
            if (lowerCaseSurname.endsWith("owa") ||
                    lowerCaseSurname.endsWith("ewa") ||
                    lowerCaseSurname.endsWith("ina") ||
                    lowerCaseSurname.endsWith("aýa") ||
                    lowerCaseSurname.endsWith("skaýa")) {
                ahyrky = "A";
            }

            if (lowerCaseSurname.endsWith("ow") ||
                    lowerCaseSurname.endsWith("ew") ||
                    lowerCaseSurname.endsWith("in") ||
                    lowerCaseSurname.endsWith("ý") ||
                    lowerCaseSurname.endsWith("oý") ||
                    lowerCaseSurname.endsWith("sky") ||
                    lowerCaseSurname.endsWith("skiý")) {
                ahyrky = "E";
            } else {
                ahyrky = "~";
            }
        }

        return ahyrky;
    }
}