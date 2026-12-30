package com.medicine.medicine;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Checks for the values a doctor types into the patient form. */
final class PatientForm {
    private static final int MAX_AGE = 120;

    private PatientForm() {
    }

    /** Converts dd.MM.yyyy to yyyy-MM-dd. Returns null for an impossible, future or too old date. */
    static String toIsoDate(String input, Date today) {
        if (input == null || !input.trim().matches("[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}")) {
            return null;
        }
        SimpleDateFormat typed = new SimpleDateFormat("dd.MM.yyyy", Locale.ROOT);
        typed.setLenient(false);
        try {
            Date date = typed.parse(input.trim());
            Calendar oldest = Calendar.getInstance();
            oldest.setTime(today);
            // One extra day, because "today" also has a time of day.
            oldest.add(Calendar.YEAR, -MAX_AGE);
            oldest.add(Calendar.DAY_OF_MONTH, -1);
            if (date == null || date.after(today) || date.before(oldest.getTime())) {
                return null;
            }
            return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(date);
        } catch (ParseException e) {
            return null;
        }
    }

    /** Splits "province city" into two parts; the city may have several words. */
    static String[] splitPlace(String input) {
        String[] parts = input == null ? new String[0] : input.trim().split("\\s+", 2);
        return parts.length == 2 ? parts : null;
    }
}
