package com.medicine.medicine;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

/** A list of rows that each open something. */
final class Rows {
    private Rows() {
    }

    static void add(ViewGroup list, @DrawableRes int icon, String text, @ColorRes int color,
                    Runnable onClick) {
        View row = LayoutInflater.from(list.getContext()).inflate(R.layout.item_row, list, false);
        int tint = ContextCompat.getColor(list.getContext(), color);
        ImageView image = row.findViewById(R.id.row_icon);
        image.setImageResource(icon);
        image.setImageTintList(ColorStateList.valueOf(tint));
        TextView title = row.findViewById(R.id.row_text);
        title.setText(text);
        title.setTextColor(tint);
        row.setOnClickListener(v -> onClick.run());
        list.addView(row);
    }
}
