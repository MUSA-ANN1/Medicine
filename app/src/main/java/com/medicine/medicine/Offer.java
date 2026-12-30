package com.medicine.medicine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** A medicine in stock at a particular pharmacy. */
final class Offer {
    final Product product;
    final String pharmacy;
    final String place;
    final String phone;

    Offer(Product product, String pharmacy, String place, String phone) {
        this.product = product;
        this.pharmacy = pharmacy;
        this.place = place;
        this.phone = phone;
    }

    /** What to look pharmacies up by: the first word, so every strength and form is found. */
    static String searchWord(String medicine) {
        return medicine.trim().toLowerCase(Locale.ROOT).split("\\s+")[0];
    }

    /** Offers that are in stock, cheapest first. */
    static List<Offer> inStock(List<Offer> offers) {
        List<Offer> result = new ArrayList<>();
        for (Offer offer : offers) {
            if (offer.product.quantity > 0) {
                result.add(offer);
            }
        }
        Collections.sort(result,
                (a, b) -> Long.compare(a.product.priceTenge, b.product.priceTenge));
        return result;
    }

    /**
     * The cheapest offer that really is this medicine and has enough of it, or null. "Aspirin"
     * matches "Aspirin 500 mg", but "Aspirin 100" does not.
     */
    static Offer cheapest(List<Offer> offers, String medicine, int quantity) {
        String wanted = medicine.trim().toLowerCase(Locale.ROOT);
        for (Offer offer : inStock(offers)) {
            String name = offer.product.name.toLowerCase(Locale.ROOT);
            if (offer.product.quantity >= quantity
                    && (name.equals(wanted) || name.startsWith(wanted + " "))) {
                return offer;
            }
        }
        return null;
    }

    static String describe(List<Offer> offers) {
        StringBuilder text = new StringBuilder();
        for (Offer offer : offers) {
            if (text.length() > 0) {
                text.append("\n\n");
            }
            text.append(offer.product.name).append(" — ")
                    .append(Product.formatPrice(offer.product.priceTenge)).append(" TMT\n")
                    .append(offer.pharmacy).append(", ").append(offer.place);
            if (!offer.phone.isEmpty()) {
                text.append("\nTel: ").append(offer.phone);
            }
            text.append("\nSany: ").append(offer.product.quantity);
        }
        return text.toString();
    }
}
