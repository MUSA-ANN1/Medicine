package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PatientTest {
    private final Patient patient = new Patient("MD-2345-6789-F", "Test Patient", "2010-10-05",
            "Balkan Balkanabat", "male");

    @Test
    public void showsDetails() {
        assertEquals("05.10.2010  •  Erkek  •  Balkan Balkanabat", patient.details());
    }

    @Test
    public void searchesNameAndAddress() {
        for (String found : new String[]{"", "pati", "TEST", "2345-67", "md234567"}) {
            assertTrue(found, patient.matches(found));
        }
        for (String missing : new String[]{"aspirin", "9999", "-x"}) {
            assertFalse(missing, patient.matches(missing));
        }
    }
}
