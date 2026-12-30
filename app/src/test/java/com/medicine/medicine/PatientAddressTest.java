package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class PatientAddressTest {
    // Values 0..7 with weights 1..8 sum to 168; 168 % 31 = 13, which is 'F'.
    private static final String KNOWN = "MD-2345-6789-F";

    @Test
    public void knownAddressIsValid() {
        assertEquals(KNOWN, PatientAddress.normalize(KNOWN));
    }

    @Test
    public void generatedAddressesAreValidAndDoNotRepeat() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 10000; i++) {
            String address = PatientAddress.generate();
            assertTrue(address, address.matches(
                    "MD-[2-9A-HJKMNP-Z]{4}-[2-9A-HJKMNP-Z]{4}-[2-9A-HJKMNP-Z]"));
            assertEquals(address, PatientAddress.normalize(address));
            assertTrue("repeated " + address, seen.add(address));
        }
    }

    @Test
    public void acceptsLooseTyping() {
        assertEquals(KNOWN, PatientAddress.normalize(" md 2345 6789 f "));
        assertEquals(KNOWN, PatientAddress.normalize("23456789F"));
    }

    @Test
    public void bodyMayStartWithPrefixLetters() {
        // M=18, D=11, rest 0: 18 + 2*11 = 40; 40 % 31 = 9, which is 'B'.
        assertEquals("MD-MD22-2222-B", PatientAddress.normalize("MD222222B"));
        assertEquals("MD-MD22-2222-B", PatientAddress.normalize("MD-MD22-2222-B"));
    }

    @Test
    public void detectsEverySingleCharacterTypo() {
        String code = "23456789F";
        for (int i = 0; i < code.length(); i++) {
            for (char c : PatientAddress.ALPHABET.toCharArray()) {
                if (c != code.charAt(i)) {
                    String typo = code.substring(0, i) + c + code.substring(i + 1);
                    assertFalse(typo, PatientAddress.isValid(typo));
                }
            }
        }
    }

    @Test
    public void detectsEverySwapOfTwoCharacters() {
        String code = "23456789F";
        for (int i = 0; i < code.length(); i++) {
            for (int j = i + 1; j < code.length(); j++) {
                char[] swapped = code.toCharArray();
                swapped[i] = code.charAt(j);
                swapped[j] = code.charAt(i);
                assertFalse(new String(swapped), PatientAddress.isValid(new String(swapped)));
            }
        }
    }

    @Test
    public void rejectsBadInput() {
        assertNull(PatientAddress.normalize(null));
        assertNull(PatientAddress.normalize(""));
        assertNull(PatientAddress.normalize("MD-2345-678"));
        assertNull(PatientAddress.normalize("MD-2345-6780-F"));
        assertNull(PatientAddress.normalize(KNOWN + "2"));
    }
}
