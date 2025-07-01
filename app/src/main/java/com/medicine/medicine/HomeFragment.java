package com.medicine.medicine;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

public class HomeFragment extends Fragment {
    private View rootView;
    LinearLayout myLinearLayout = null;
    String [] client = {"Maksat Maksatow", "Aman Amanow", "John Wick", "TheRock Rocklyyew", "John Nick", "Kel Kelbabayew"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_home, container, false);

        myLinearLayout = rootView.findViewById(R.id.myLinearLayout);

        return rootView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        populateClientList();
    }

    public void populateClientList() {
        if (myLinearLayout == null || getContext() == null) {
            return;
        }

        myLinearLayout.removeAllViews();

        Context context = getContext();

        for (String clientName : client) {
            CardView cardView = new CardView(context);

            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dpToPx(65)
            );
            cardParams.setMargins(dpToPx(7), 0, dpToPx(7), dpToPx(7));
            cardView.setLayoutParams(cardParams);

            cardView.setCardBackgroundColor(ContextCompat.getColor(context, R.color.box_fragment));
            cardView.setRadius(dpToPx(12));

            TextView textView = new TextView(context);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
            );
            textView.setLayoutParams(textParams);
            textView.setText(clientName);
            textView.setTextSize(16);
            textView.setTextColor(Color.BLACK);
            textView.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            textView.setPadding(dpToPx(16), 0, dpToPx(16), 0);

            ImageView edit = new ImageView(context);
            edit.setImageResource(R.drawable.edit);

            ImageView remove = new ImageView(context);
            remove.setImageResource(R.drawable.delete);

            cardView.addView(textView);
            cardView.addView(edit);
            cardView.addView(remove);


            myLinearLayout.addView(cardView);
        }
    }

    int dpToPx(int dp) {
        if (getContext() == null) {
            return 0;
        }
        float density = getContext().getResources().getDisplayMetrics().density;
        return Math.round((float) dp * density);
    }
}