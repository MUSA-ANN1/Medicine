package com.medicine.medicine;

import android.content.Context;
// import android.graphics.Color; // No longer needed if using color resource for text
import android.graphics.Typeface; // For loading custom font
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat; // For loading font
import androidx.fragment.app.Fragment;

public class HomeFragment extends Fragment {
    private View rootView;
    LinearLayout myLinearLayout = null;
    String[] client = {"Maksat Maksatow", "Aman Amanow", "John Wick", "TheRock Rocklyyew", "John Nick", "Kel Kelbabayew"};

    int icon1ResourceId = R.drawable.ic_launcher_foreground; // Replace with your actual icon
    int icon2ResourceId = R.drawable.ic_launcher_foreground; // Replace with your actual icon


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

        // Load the font once outside the loop for efficiency
        Typeface framdTypeface = null;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            // For API 26+
            framdTypeface = getResources().getFont(R.font.framd);
        } else {
            // For older APIs
            framdTypeface = ResourcesCompat.getFont(context, R.font.framd);
        }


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

            LinearLayout cardContentLayout = new LinearLayout(context);
            cardContentLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT));
            cardContentLayout.setOrientation(LinearLayout.HORIZONTAL);
            cardContentLayout.setGravity(Gravity.CENTER_VERTICAL);
            cardContentLayout.setPadding(dpToPx(16), 0, dpToPx(16), 0);

            TextView textView = new TextView(context);
            LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1.0f
            );
            textView.setLayoutParams(textParams);
            textView.setText(clientName);
            textView.setTextSize(16);

            textView.setTextColor(ContextCompat.getColor(context, R.color.main_blue));

            if (framdTypeface != null) {
                textView.setTypeface(framdTypeface, Typeface.BOLD); // Apply custom font AND bold
            } else {
                textView.setTypeface(null, Typeface.BOLD);
            }


            LinearLayout iconsLayout = new LinearLayout(context);
            LinearLayout.LayoutParams iconsLayoutParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            iconsLayout.setLayoutParams(iconsLayoutParams);
            iconsLayout.setOrientation(LinearLayout.HORIZONTAL);
            iconsLayout.setGravity(Gravity.CENTER_VERTICAL);

            ImageView imageView1 = new ImageView(context);
            LinearLayout.LayoutParams imageParams1 = new LinearLayout.LayoutParams(
                    dpToPx(20),
                    dpToPx(20)
            );
            imageView1.setLayoutParams(imageParams1);
            imageView1.setImageResource(R.drawable.edit);

            ImageView imageView2 = new ImageView(context);
            LinearLayout.LayoutParams imageParams2 = new LinearLayout.LayoutParams(
                    dpToPx(20),
                    dpToPx(20)
            );
            imageParams2.setMarginStart(dpToPx(12));
            imageView2.setLayoutParams(imageParams2);
            imageView2.setImageResource(R.drawable.delete);

            iconsLayout.addView(imageView1);
            iconsLayout.addView(imageView2);

            cardContentLayout.addView(textView);
            cardContentLayout.addView(iconsLayout);

            cardView.addView(cardContentLayout);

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