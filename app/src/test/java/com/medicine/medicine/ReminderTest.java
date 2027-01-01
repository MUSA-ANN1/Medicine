package com.medicine.medicine;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;

public class ReminderTest {
    private static long at(int day, int hour, int minute) {
        Calendar time = Calendar.getInstance();
        time.clear();
        time.set(2026, Calendar.DECEMBER, day, hour, minute);
        return time.getTimeInMillis();
    }

    private static Reminder twoDays() {
        return new Reminder("One", "", new int[]{20 * 60, 8 * 60},
                Reminder.endAfter(at(30, 10, 0), 2));
    }

    @Test
    public void findsTheNextTimeUntilTheDaysAreOver() {
        Reminder reminder = twoDays();
        assertEquals(at(30, 20, 0), reminder.next(at(30, 10, 0)));
        assertEquals("over midnight", at(31, 8, 0), reminder.next(at(30, 20, 0)));
        assertEquals(at(31, 20, 0), reminder.next(at(31, 8, 0)));
        assertEquals("after the last day", -1, reminder.next(at(31, 20, 0)));
    }

    @Test
    public void isDueOnceEvenIfThePhoneIsLate() {
        Reminder reminder = twoDays();
        assertTrue(reminder.isDue(at(30, 19, 0), at(30, 20, 9)));
        assertFalse(reminder.isDue(at(30, 20, 9), at(30, 20, 30)));
        assertFalse(reminder.isDue(at(30, 10, 0), at(30, 19, 59)));
    }

    @Test
    public void readsHowOftenFromTheNote() {
        assertEquals(3, Reminder.perDay("Günde 3 gezek, naharadan soň"));
        assertEquals(2, Reminder.perDay("2 gezek"));
        assertEquals(1, Reminder.perDay("naharadan soň"));
        assertEquals("more than the form offers", 1, Reminder.perDay("günde 12 gezek"));
        assertEquals(1, Reminder.perDay("5 gün, 0 gezek"));
        assertEquals(4, Reminder.usualTimes(4).length);
    }

    @Test
    public void sortsAndWritesTimes() {
        assertArrayEquals(new int[]{480, 1200}, twoDays().minutes);
        assertEquals("08:00, 20:00", twoDays().times());
    }
}
