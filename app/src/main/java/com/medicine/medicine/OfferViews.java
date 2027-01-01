package com.medicine.medicine;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

/** One row for a pharmacy, with buttons that call it and show it on a map. */
final class OfferViews {
    private OfferViews() {
    }

    /** A medicine at a pharmacy, or only the pharmacy if the offer has no product. */
    static void add(ViewGroup list, Offer offer) {
        if (offer.product == null) {
            add(list, offer, offer.pharmacy, "", offer.place);
            return;
        }
        add(list, offer, offer.product.name,
                Product.formatPrice(offer.product.priceTenge) + " TMT  •  Sany: "
                        + offer.product.quantity,
                offer.pharmacy + ", " + offer.place);
    }

    /** What a whole prescription costs at a pharmacy, and what it does not have. */
    static void add(ViewGroup list, Basket basket, int medicines) {
        String price = Product.formatPrice(basket.totalTenge) + " TMT  •  "
                + (basket.missing.isEmpty() ? "Hemmesi bar"
                : basket.found + "/" + medicines + " derman bar");
        String place = basket.pharmacy.place + (basket.missing.isEmpty() ? ""
                : "\nÝok: " + android.text.TextUtils.join(", ", basket.missing));
        add(list, basket.pharmacy, basket.pharmacy.pharmacy, price, place);
    }

    private static void add(ViewGroup list, Offer pharmacy, String title, String price,
                            String place) {
        View row = LayoutInflater.from(list.getContext())
                .inflate(R.layout.item_offer, list, false);
        ((TextView) row.findViewById(R.id.offer_title)).setText(title);
        TextView priceView = row.findViewById(R.id.offer_price);
        priceView.setText(price);
        priceView.setVisibility(price.isEmpty() ? View.GONE : View.VISIBLE);
        ((TextView) row.findViewById(R.id.offer_place)).setText(place);
        View call = row.findViewById(R.id.offer_call);
        call.setVisibility(pharmacy.phone.trim().isEmpty() ? View.GONE : View.VISIBLE);
        // Only opens the phone app with the number; the person starts the call.
        call.setOnClickListener(v -> open(v.getContext(), new Intent(Intent.ACTION_DIAL,
                Uri.fromParts("tel", pharmacy.phone.trim(), null))));
        row.findViewById(R.id.offer_map).setOnClickListener(v -> open(v.getContext(),
                new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="
                        + Uri.encode(pharmacy.pharmacy + ", " + pharmacy.place)))));
        list.addView(row);
    }

    private static void open(Context context, Intent intent) {
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, "Bu telefonda degişli programma ýok", Toast.LENGTH_LONG).show();
        }
    }
}
