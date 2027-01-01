package com.medicine.medicine;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** When to take one medicine: at the same times every day, for some days. */
final class Reminder {
    static final int MAX_PER_DAY = 4;
    private static final Pattern PER_DAY = Pattern.compile("([0-9]+)\\s*gezek");

    final String medicine;
    final String note;
    /** Minutes after midnight, in order. */
    final int[] minutes;
    /** Nothing is due from this moment on. */
    final long until;

    Reminder(String medicine, String note, int[] minutes, long until) {
        this.medicine = medicine;
        this.note = note;
        this.minutes = minutes.clone();
        Arrays.sort(this.minutes);
        this.until = until;
    }

    /** Midnight after the given number of days, today included. */
    static long endAfter(long now, int days) {
        Calendar end = midnight(now);
        end.add(Calendar.DAY_OF_MONTH, days);
        return end.getTimeInMillis();
    }

    /** The first time after this moment, or -1 if the days are over. */
    long next(long after) {
        // Two days, because today's times may all have passed.
        for (int day = 0; day < 2; day++) {
            for (int minute : minutes) {
                Calendar time = midnight(after);
                time.add(Calendar.DAY_OF_MONTH, day);
                time.set(Calendar.HOUR_OF_DAY, minute / 60);
                time.set(Calendar.MINUTE, minute % 60);
                long at = time.getTimeInMillis();
                if (at > after && at < until) {
                    return at;
                }
            }
        }
        return -1;
    }

    /** True if one of its times lies after "from" and not after "to". */
    boolean isDue(long from, long to) {
        long next = next(from);
        return next != -1 && next <= to;
    }

    private static Calendar midnight(long now) {
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(now);
        day.set(Calendar.HOUR_OF_DAY, 0);
        day.set(Calendar.MINUTE, 0);
        day.set(Calendar.SECOND, 0);
        day.set(Calendar.MILLISECOND, 0);
        return day;
    }

    /** Usual times to begin with; each can be changed. */
    static int[] usualTimes(int perDay) {
        switch (perDay) {
            case 1:
                return new int[]{8 * 60};
            case 2:
                return new int[]{8 * 60, 20 * 60};
            case 3:
                return new int[]{8 * 60, 14 * 60, 20 * 60};
            default:
                return new int[]{8 * 60, 12 * 60, 16 * 60, 20 * 60};
        }
    }

    /** Reads "günde 3 gezek" from the doctor's note; 1 if it says nothing that fits. */
    static int perDay(String note) {
        Matcher matcher = PER_DAY.matcher(note.toLowerCase(Locale.ROOT));
        if (matcher.find() && matcher.group(1).length() == 1) {
            int times = Integer.parseInt(matcher.group(1));
            if (times >= 1 && times <= MAX_PER_DAY) {
                return times;
            }
        }
        return 1;
    }

    static String time(int minute) {
        return String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60);
    }

    String times() {
        StringBuilder text = new StringBuilder();
        for (int minute : minutes) {
            text.append(text.length() == 0 ? "" : ", ").append(time(minute));
        }
        return text.toString();
    }
}
