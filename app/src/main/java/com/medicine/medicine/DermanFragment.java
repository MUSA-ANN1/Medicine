package com.medicine.medicine;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

import java.util.Date;

public class DermanFragment extends Fragment {
    public static String ady;
    public static String doglan;
    public static String welayat;
    public static String saher;
    public static String jyns;

    private String[][] medicineData = {
            {"Analgin", "2", "N1,2,3", "40 TMT"},
            {"Ukol", "1", "N1,2", "100 TMT"},
            {"Parasetamol", "5", "N3", "15 TMT"}
    };

    @SuppressLint({"MissingInflatedId", "LocalSuppress"})
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_derman, container, false);

        TextView kod = view.findViewById(R.id.editText6);

        kod.setText(id(ady, doglan, welayat, saher));

        EditText et = view.findViewById(R.id.counter);
        MaterialButton plus = view.findViewById(R.id.plus_b);
        MaterialButton minus = view.findViewById(R.id.minus_m);

        plus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                et.setText(String.valueOf(Integer.parseInt(et.getText().toString()) + 1));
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

        TableLayout table = view.findViewById(R.id.derman_table);
        TableRow headerRow = (TableRow) table.getChildAt(0);

        final int[] columnWidths = new int[headerRow.getChildCount()];
        headerRow.post(new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < headerRow.getChildCount(); i++) {
                    View headerCell = headerRow.getChildAt(i);
                    columnWidths[i] = headerCell.getWidth();
                }

                addDataRows(table, columnWidths);
            }
        });

        return view;
    }

    private void addDataRows(TableLayout table, int[] columnWidths) {
        for (int i = 0; i < medicineData.length; i++) {
            TableRow row = new TableRow(getContext());
            row.setLayoutParams(new TableLayout.LayoutParams(
                    TableLayout.LayoutParams.MATCH_PARENT,
                    TableLayout.LayoutParams.WRAP_CONTENT));

            // Alternate row colors
            int backgroundRes = i % 2 == 0 ? R.color.back_fragment : R.color.box_fragment;
            row.setBackgroundResource(backgroundRes);

            for (int j = 0; j < medicineData[i].length; j++) {
                TextView textView = new TextView(getContext());

                // Set EXACT same width as header column
                TableRow.LayoutParams params = new TableRow.LayoutParams(
                        columnWidths[j],
                        (int) TypedValue.applyDimension(
                                TypedValue.COMPLEX_UNIT_DIP,
                                25,
                                getResources().getDisplayMetrics()));

                textView.setLayoutParams(params);
                textView.setText(medicineData[i][j]);
                textView.setTextColor(ContextCompat.getColor(getContext(), R.color.main_blue));
                textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
                textView.setGravity(Gravity.CENTER);
                textView.setTypeface(ResourcesCompat.getFont(getContext(), R.font.framd));
                textView.setSingleLine(true);
                textView.setEllipsize(TextUtils.TruncateAt.END);

                row.addView(textView);
            }
            table.addView(row);
        }
    }

    public static String id(String ady, String doglan, String welayat, String saher) {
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