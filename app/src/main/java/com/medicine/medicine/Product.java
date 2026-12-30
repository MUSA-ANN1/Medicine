package com.medicine.medicine;

import java.util.Locale;

/** A medicine sold by one pharmacy. Prices are whole teňňe (1 TMT = 100), so nothing is rounded. */
final class Product {
    static final int MAX_NAME = 100;
    static final int MAX_QUANTITY = 1_000_000;
    static final long MAX_PRICE = 100_000_000;

    /** Firestore document ID; null until the product is saved. */
    final String id;
    final String name;
    final long priceTenge;
    final int quantity;

    Product(String id, String name, long priceTenge, int quantity) {
        this.id = id;
        this.name = name;
        this.priceTenge = priceTenge;
        this.quantity = quantity;
    }

    /** Reads "50", "50.5" or "50,50" as teňňe. Returns -1 if it is not a valid price above zero. */
    static long parsePrice(String input) {
        String text = input == null ? "" : input.trim().replace(',', '.');
        if (!text.matches("[0-9]{1,7}(\\.[0-9]{1,2})?")) {
            return -1;
        }
        String[] parts = text.split("\\.");
        long tenge = Long.parseLong(parts[0]) * 100;
        if (parts.length == 2) {
            tenge += Long.parseLong(parts[1].length() == 1 ? parts[1] + "0" : parts[1]);
        }
        return tenge > 0 && tenge <= MAX_PRICE ? tenge : -1;
    }

    /** Reads a stock count; 0 means sold out. Returns -1 if it is not valid. */
    static int parseQuantity(String input) {
        String text = input == null ? "" : input.trim();
        if (!text.matches("[0-9]{1,7}")) {
            return -1;
        }
        int quantity = Integer.parseInt(text);
        return quantity <= MAX_QUANTITY ? quantity : -1;
    }

    /** "50" or "50.05", in a form that parsePrice reads back. */
    static String formatPrice(long tenge) {
        return tenge % 100 == 0
                ? String.valueOf(tenge / 100)
                : String.format(Locale.ROOT, "%d.%02d", tenge / 100, tenge % 100);
    }

    boolean matches(String search) {
        return name.toLowerCase(Locale.ROOT).contains(search.trim().toLowerCase(Locale.ROOT));
    }
}
