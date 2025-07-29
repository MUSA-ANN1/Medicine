package com.medicine.medicine;

import android.content.Context;
// import android.graphics.Color; // No longer needed if using color resource for text
import android.graphics.Typeface; // For loading custom font
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat; // For loading font
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class HomeFragment extends Fragment {
    private View rootView;
    LinearLayout myLinearLayout = null;
    public static TextView beyleki = null;
    public static ArrayList<String> client = new ArrayList<>(Arrays.asList("Maksat Maksatow", "Aman Amanow", "John Wick", "TheRock Rocklyyew", "John Nick", "Kel Kelbabayew", "Magtymguly Pyragy", "Elon Musk", "John Cena"));

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_home, container, false);
        myLinearLayout = rootView.findViewById(R.id.myLinearLayout);
        CardView c = rootView.findViewById(R.id.goshmak_card);
        EditText e = rootView.findViewById(R.id.editText);

        beyleki = rootView.findViewById(R.id.beylekiler);

        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ManActivity.bottomNavigationView.setSelectedItemId(R.id.add0);
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.flFragment, new AddFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });

        e.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (String.valueOf(e.getText()).isEmpty() || String.valueOf(e.getText()) == null) {
                    populateClientList(client);
                    beyleki.setVisibility(View.VISIBLE);
                } else {
                    String e_t = s.toString();
                    ArrayList<String> client_a = findMatchingClients(e_t, client);
                    if (client_a.isEmpty() && !e_t.isEmpty()) {
                        beyleki.setVisibility(View.INVISIBLE);
                        populateClientList(client_a);
                    } else {
                        populateClientList(client_a);
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        return rootView;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        populateClientList(client);
    }

    public void populateClientList(ArrayList<String> client) {
        if (myLinearLayout == null || getContext() == null) {
            return;
        }

        myLinearLayout.removeAllViews();
        Context context = getContext();

        Typeface framdTypeface = null;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            framdTypeface = getResources().getFont(R.font.framd);
        } else {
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


    public static ArrayList<String> findMatchingClients(String e, ArrayList<String> client) {
        if (e == null || e.isEmpty()) {
            return new ArrayList<>();
        }

        ArrayList<String> answer = new ArrayList<>();

        for (String ady : client) {
            if (ady == null || ady.isEmpty()) {
                continue;
            }

            String e_l = e.toLowerCase();
            String ady_l = ady.toLowerCase();



            int s = 0;

            for (int i = 0; i < e.length(); i++) {
                if (i < ady_l.length()) {
                    if (e_l.charAt(i) == ady_l.charAt(i)) s++;
                }
            }

            if (s == e.length()) {
                answer.add(ady);
            }
        }

        return answer;
    }
}