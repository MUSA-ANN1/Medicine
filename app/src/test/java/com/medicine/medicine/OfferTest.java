package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OfferTest {
    private static Offer offer(String name, long price, int quantity, String pharmacy) {
        return new Offer(new Product(name, name, price, quantity), pharmacy, "Place", "");
    }

    private final List<Offer> offers = Arrays.asList(
            offer("Aspirin 500 mg", 900, 5, "Dear"),
            offer("Aspirin 100 mg", 300, 2, "Cheap"),
            offer("Aspirinex", 100, 9, "Other medicine"),
            offer("Aspirin 500 mg", 200, 0, "Sold out"));

    @Test
    public void listsOnlyStockCheapestFirst() {
        List<Offer> shown = Offer.inStock(offers);
        assertEquals(3, shown.size());
        assertEquals("Other medicine", shown.get(0).pharmacy);
        assertEquals("Dear", shown.get(2).pharmacy);
    }

    @Test
    public void cheapestMustBeTheSameMedicineWithEnoughStock() {
        assertEquals("Cheap", Offer.cheapest(offers, " aspirin ", 1).pharmacy);
        assertEquals("Dear", Offer.cheapest(offers, "Aspirin", 3).pharmacy);
        assertEquals("Dear", Offer.cheapest(offers, "ASPIRIN 500 MG", 1).pharmacy);
        assertNull(Offer.cheapest(offers, "Aspirin", 6));
        assertNull(Offer.cheapest(offers, "Aspir", 1));
        assertNull(Offer.cheapest(offers, "Aspirin 1000 mg", 1));
    }

    @Test
    public void searchesByFirstWord() {
        assertEquals("aspirin", Offer.searchWord("  Aspirin 500 mg "));
    }

    @Test
    public void describesPharmacyAndHidesMissingPhone() {
        assertEquals("Aspirin — 3 TMT\nA, Place\nSany: 2",
                Offer.describe(Collections.singletonList(offer("Aspirin", 300, 2, "A"))));
    }

    @Test
    public void readsPrescriptionItemsAndSkipsBrokenOnes() {
        Map<String, Object> good = new HashMap<>();
        good.put("name", "Aspirin");
        good.put("quantity", 2L);
        List<Medicine> read = Medicine.fromItems(
                Arrays.asList(good, "text", new HashMap<String, Object>()));
        assertEquals(1, read.size());
        assertEquals(2, read.get(0).quantity);
        assertEquals(0, Medicine.fromItems(null).size());
    }
}
