package com.medicine.medicine;

import java.security.SecureRandom;
import java.util.Locale;

/**
 * Permanent, anonymous patient address in the form MD-XXXX-XXXX-C.
 *
 * The eight X characters are random and C is a check character, so the address reveals
 * nothing about the patient and typing mistakes are detected. Uniqueness is only very likely
 * here; the server must confirm it when the patient is saved.
 */
public final class PatientAddress {
    /** No 0/O or 1/I/L. The size (31) is prime, which the check character relies on. */
    static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";

    private static final String PREFIX = "MD";
    private static final int BODY_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PatientAddress() {
    }

    public static String generate() {
        StringBuilder body = new StringBuilder(BODY_LENGTH);
        for (int i = 0; i < BODY_LENGTH; i++) {
            body.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return format(body.toString());
    }

    /**
     * Turns typed input into the standard form. Lower case, spaces, missing dashes and a
     * missing prefix are accepted. Returns null if the address is not valid.
     */
    public static String normalize(String input) {
        if (input == null) {
            return null;
        }
        String code = input.toUpperCase(Locale.ROOT).replaceAll("[\\s-]", "");
        // M and D are also valid address characters, so only strip them from a full-length code.
        if (code.length() == PREFIX.length() + BODY_LENGTH + 1 && code.startsWith(PREFIX)) {
            code = code.substring(PREFIX.length());
        }
        if (code.length() != BODY_LENGTH + 1) {
            return null;
        }
        for (int i = 0; i < code.length(); i++) {
            if (ALPHABET.indexOf(code.charAt(i)) < 0) {
                return null;
            }
        }
        String body = code.substring(0, BODY_LENGTH);
        return checkCharacter(body) == code.charAt(BODY_LENGTH) ? format(body) : null;
    }

    public static boolean isValid(String input) {
        return normalize(input) != null;
    }

    private static String format(String body) {
        return PREFIX + "-" + body.substring(0, 4) + "-" + body.substring(4)
                + "-" + checkCharacter(body);
    }

    /** Weighted sum modulo 31; a different weight per position is what catches swaps. */
    private static char checkCharacter(String body) {
        int sum = 0;
        for (int i = 0; i < body.length(); i++) {
            sum += (i + 1) * ALPHABET.indexOf(body.charAt(i));
        }
        return ALPHABET.charAt(sum % ALPHABET.length());
    }
}
