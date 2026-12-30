package com.medicine.medicine;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Date;
import java.util.GregorianCalendar;

public class PatientFormTest {
    private static final Date TODAY = new GregorianCalendar(2026, 11, 22).getTime();

    @Test
    public void convertsRealDates() {
        assertEquals("2010-10-05", PatientForm.toIsoDate(" 05.10.2010 ", TODAY));
        assertEquals("2024-02-29", PatientForm.toIsoDate("29.02.2024", TODAY));
        assertEquals("2026-12-22", PatientForm.toIsoDate("22.12.2026", TODAY));
        assertEquals("1906-12-22", PatientForm.toIsoDate("22.12.1906", TODAY));
    }

    @Test
    public void rejectsImpossibleFutureAndMalformedDates() {
        for (String bad : new String[]{null, "", "31.02.2020", "29.02.2023", "23.12.2026",
                "5.10.2010", "2010-10-05", "05.10.10", "01.01.0101", "20.12.1906"}) {
            assertNull(bad, PatientForm.toIsoDate(bad, TODAY));
        }
    }

    @Test
    public void splitsPlaceAndRejectsOneWord() {
        assertArrayEquals(new String[]{"Balkan", "Balkanabat"},
                PatientForm.splitPlace("  Balkan   Balkanabat "));
        assertArrayEquals(new String[]{"Mary", "Two Words"},
                PatientForm.splitPlace("Mary Two Words"));
        assertNull(PatientForm.splitPlace("Balkan"));
        assertNull(PatientForm.splitPlace(" "));
        assertNull(PatientForm.splitPlace(null));
    }
}
