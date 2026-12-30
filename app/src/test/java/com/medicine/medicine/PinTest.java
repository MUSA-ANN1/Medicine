package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PinTest {
    @Test
    public void generatedPinsAreValidAndDiffer() {
        Set<String> pins = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String pin = Pin.generate();
            assertTrue(pin, Pin.isValid(pin));
            pins.add(pin);
        }
        assertTrue(pins.size() > 950);
    }

    @Test
    public void onlySixDigitsAreValid() {
        assertTrue(Pin.isValid("000123"));
        for (String bad : new String[]{"", "12345", "1234567", "12345a", "12 456"}) {
            assertFalse(bad, Pin.isValid(bad));
        }
    }

    @Test
    public void newestPrescriptionComesFirst() {
        List<Prescription> list = Arrays.asList(
                new Prescription("old", new Date(1), Collections.emptyList()),
                new Prescription("new", new Date(2), Collections.emptyList()));
        Prescription.sortNewestFirst(list);
        assertEquals("new", list.get(0).id);
    }
}
