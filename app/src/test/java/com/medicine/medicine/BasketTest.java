package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class BasketTest {
    private static Offer offer(String pharmacy, String medicine, long price, int quantity) {
        return new Offer(new Product(null, medicine, price, quantity), pharmacy, "Place", "");
    }

    private static final List<Medicine> WANTED =
            Arrays.asList(new Medicine("One", 2), new Medicine("Two", 1));

    @Test
    public void mostMedicinesFirstThenCheapest() {
        List<Basket> baskets = Basket.compare(WANTED, Arrays.asList(
                Arrays.asList(offer("Cheap but half", "One", 1, 9), offer("Dear", "One", 500, 9),
                        offer("Fair", "One", 300, 9)),
                Arrays.asList(offer("Dear", "Two", 100, 9), offer("Fair", "Two", 200, 9))));
        assertEquals("Fair", baskets.get(0).pharmacy.pharmacy);
        assertEquals(800, baskets.get(0).totalTenge);
        assertTrue(baskets.get(0).missing.isEmpty());
        assertEquals("Dear", baskets.get(1).pharmacy.pharmacy);
        assertEquals("Cheap but half", baskets.get(2).pharmacy.pharmacy);
        assertEquals(Collections.singletonList("Two"), baskets.get(2).missing);
    }

    @Test
    public void takesTheCheapestFormAndNeedsEnoughStock() {
        List<Basket> baskets = Basket.compare(WANTED, Arrays.asList(
                Arrays.asList(offer("A", "One 500 mg", 400, 9), offer("A", "One 100 mg", 300, 9),
                        offer("B", "One", 1, 1)),
                Collections.emptyList()));
        assertEquals("B has too few, so it is left out", 1, baskets.size());
        assertEquals(600, baskets.get(0).totalTenge);
    }

    @Test
    public void pharmaciesWithTheSameNameStayApart() {
        Offer there = new Offer(new Product(null, "One", 100, 9), "A", "Elsewhere", "");
        assertEquals(2, Basket.compare(Collections.singletonList(new Medicine("One", 1)),
                Collections.singletonList(Arrays.asList(offer("A", "One", 100, 9), there))).size());
    }
}
