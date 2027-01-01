package com.medicine.medicine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What a whole prescription would cost at one pharmacy. */
final class Basket {
    /** Where it is; has no product. */
    final Offer pharmacy;
    final List<String> missing = new ArrayList<>();
    long totalTenge;
    int found;

    private Basket(Offer pharmacy) {
        this.pharmacy = pharmacy;
    }

    /**
     * One basket per pharmacy that has at least one of the medicines. Those with the most
     * medicines come first, and of those the cheapest.
     *
     * @param offers what was found for each medicine, in the same order as the medicines
     */
    static List<Basket> compare(List<Medicine> medicines, List<List<Offer>> offers) {
        Map<String, Offer> pharmacies = new LinkedHashMap<>();
        for (List<Offer> found : offers) {
            for (Offer offer : found) {
                pharmacies.put(offer.pharmacyKey(), offer);
            }
        }
        List<Basket> baskets = new ArrayList<>();
        for (Map.Entry<String, Offer> entry : pharmacies.entrySet()) {
            Offer place = entry.getValue();
            Basket basket =
                    new Basket(new Offer(null, place.pharmacy, place.place, place.phone));
            for (int i = 0; i < medicines.size(); i++) {
                Medicine medicine = medicines.get(i);
                List<Offer> here = new ArrayList<>();
                for (Offer offer : offers.get(i)) {
                    if (offer.pharmacyKey().equals(entry.getKey())) {
                        here.add(offer);
                    }
                }
                Offer best = Offer.cheapest(here, medicine.name, medicine.quantity);
                if (best == null) {
                    basket.missing.add(medicine.name);
                } else {
                    basket.found++;
                    basket.totalTenge += best.product.priceTenge * medicine.quantity;
                }
            }
            if (basket.found > 0) {
                baskets.add(basket);
            }
        }
        Collections.sort(baskets, (a, b) -> a.found != b.found
                ? Integer.compare(b.found, a.found) : Long.compare(a.totalTenge, b.totalTenge));
        return baskets;
    }
}
