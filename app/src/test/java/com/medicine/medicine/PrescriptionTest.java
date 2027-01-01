package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PrescriptionTest {
    @Test
    public void medicinesKeepTheirPositionWhenABadOneIsSkipped() {
        Map<String, Object> good = new HashMap<>();
        good.put("name", "One");
        good.put("quantity", 2L);
        List<Medicine> medicines = Medicine.fromItems(Arrays.asList("bad", good));
        assertEquals(1, medicines.size());
        assertEquals("p_1", new Prescription("p", null, medicines).givenId(medicines.get(0)));
    }

    @Test
    public void waitsUntilEveryMedicineIsGiven() {
        Prescription prescription = new Prescription("p", null,
                Arrays.asList(new Medicine("One", 1, 0), new Medicine("Two", 1, 1)));
        Map<String, Given> given = new HashMap<>();
        assertTrue(prescription.isWaiting(given));
        given.put("p_0", new Given("Pharmacy", null));
        given.put("other_1", new Given("Pharmacy", null));
        assertTrue(prescription.isWaiting(given));
        given.put("p_1", new Given("Pharmacy", null));
        assertFalse(prescription.isWaiting(given));
        assertFalse(new Prescription("p", null, Collections.emptyList()).isWaiting(given));
    }

    @Test
    public void describesWhoGaveIt() {
        assertEquals("Berildi: Pharmacy", new Given("Pharmacy", null).describe());
        assertTrue(new Given("Pharmacy", new Date()).describe().endsWith(", Pharmacy"));
    }

    private static Prescription by(String doctor, boolean cancelled, Integer... given) {
        return new Prescription("p", null, Collections.singletonList(new Medicine("One", 1, 0)),
                Arrays.asList(given), doctor, "Name", cancelled);
    }

    @Test
    public void onlyItsDoctorCancelsAndOnlyBeforeAnythingIsGiven() {
        Map<String, Given> given = new HashMap<>();
        assertTrue(by("me", false).canCancel("me", given));
        assertFalse(by("other", false).canCancel("me", given));
        assertFalse(by("me", true).canCancel("me", given));
        assertFalse(by("me", false, 0).canCancel("me", given));
        given.put("p_0", new Given("Pharmacy", null));
        assertFalse(by("me", false).canCancel("me", given));
    }

    @Test
    public void aCancelledOneIsNotWaitingAndSaysSo() {
        assertFalse(by("me", true).isWaiting(new HashMap<>()));
        assertEquals("  •  Lukman: Name  •  Ýatyryldy", by("me", true).heading());
    }

    @Test
    public void readsTheNoteAndItsAbsence() {
        Map<String, Object> item = new HashMap<>();
        item.put("name", "One");
        item.put("quantity", 1L);
        assertEquals("", Medicine.fromItems(Collections.singletonList(item)).get(0).note);
        item.put("note", "günde 3 gezek");
        assertEquals("günde 3 gezek",
                Medicine.fromItems(Collections.singletonList(item)).get(0).note);
    }
}
