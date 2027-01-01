package com.medicine.medicine;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Reminders of this phone. They are kept only here and removed when the account logs out. */
final class Reminders {
    private static final String LIST = "list";
    private static final String LAST = "last";
    private static final String CHANNEL = "reminders";
    /** After a restart of the phone, older ones are not worth showing any more. */
    private static final long LATE_MS = 60 * 60 * 1000;

    private Reminders() {
    }

    private static SharedPreferences saved(Context context) {
        return context.getSharedPreferences("reminders", Context.MODE_PRIVATE);
    }

    static List<Reminder> all(Context context) {
        List<Reminder> reminders = new ArrayList<>();
        try {
            JSONArray list = new JSONArray(saved(context).getString(LIST, "[]"));
            for (int i = 0; i < list.length(); i++) {
                JSONObject item = list.getJSONObject(i);
                JSONArray times = item.getJSONArray("minutes");
                int[] minutes = new int[times.length()];
                for (int j = 0; j < minutes.length; j++) {
                    minutes[j] = times.getInt(j);
                }
                Reminder reminder = new Reminder(item.getString("medicine"),
                        item.getString("note"), minutes, item.getLong("until"));
                if (reminder.until > System.currentTimeMillis()) {
                    reminders.add(reminder);
                }
            }
        } catch (JSONException e) {
            Log.w("Reminders", "Could not read the reminders", e);
        }
        return reminders;
    }

    static Reminder of(Context context, String medicine) {
        for (Reminder reminder : all(context)) {
            if (reminder.medicine.equalsIgnoreCase(medicine)) {
                return reminder;
            }
        }
        return null;
    }

    /** Replaces an earlier reminder for the same medicine. */
    static void save(Context context, Reminder reminder) {
        List<Reminder> reminders = without(context, reminder.medicine);
        reminders.add(reminder);
        write(context, reminders);
    }

    static void remove(Context context, String medicine) {
        write(context, without(context, medicine));
    }

    static void clear(Context context) {
        write(context, new ArrayList<>());
        NotificationManagerCompat.from(context).cancelAll();
    }

    private static List<Reminder> without(Context context, String medicine) {
        List<Reminder> reminders = all(context);
        for (int i = reminders.size() - 1; i >= 0; i--) {
            if (reminders.get(i).medicine.equalsIgnoreCase(medicine)) {
                reminders.remove(i);
            }
        }
        return reminders;
    }

    private static void write(Context context, List<Reminder> reminders) {
        JSONArray list = new JSONArray();
        try {
            for (Reminder reminder : reminders) {
                JSONArray minutes = new JSONArray();
                for (int minute : reminder.minutes) {
                    minutes.put(minute);
                }
                list.put(new JSONObject().put("medicine", reminder.medicine)
                        .put("note", reminder.note).put("minutes", minutes)
                        .put("until", reminder.until));
            }
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        saved(context).edit().putString(LIST, list.toString())
                .putLong(LAST, System.currentTimeMillis()).apply();
        schedule(context);
    }

    /**
     * Wakes the app for the next time only; each wake-up plans the following one. The phone may
     * move it by some minutes to save power, which needs no extra permission.
     */
    static void schedule(Context context) {
        long next = -1;
        long now = System.currentTimeMillis();
        for (Reminder reminder : all(context)) {
            long at = reminder.next(now);
            if (at != -1 && (next == -1 || at < next)) {
                next = at;
            }
        }
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent wake = PendingIntent.getBroadcast(context, 0,
                new Intent(context, ReminderReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (next == -1) {
            alarms.cancel(wake);
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, wake);
        }
    }

    /** Shows everything that became due since the last time. */
    static void showDue(Context context) {
        long now = System.currentTimeMillis();
        long last = Math.max(saved(context).getLong(LAST, 0), now - LATE_MS);
        for (Reminder reminder : all(context)) {
            if (reminder.isDue(last, now)) {
                show(context, reminder);
            }
        }
        saved(context).edit().putLong(LAST, now).apply();
    }

    static void show(Context context, Reminder reminder) {
        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(CHANNEL,
                    "Derman ýatlatmalary", NotificationManager.IMPORTANCE_HIGH));
        }
        PendingIntent open = PendingIntent.getActivity(context, 0,
                context.getPackageManager().getLaunchIntentForPackage(context.getPackageName()),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String title = "Derman içmegiň wagty";
        // A locked screen does not show which medicine it is.
        android.app.Notification hidden = builder(context, title, open).build();
        try {
            manager.notify(reminder.medicine.toLowerCase(java.util.Locale.ROOT), 1,
                    builder(context, title, open)
                            .setContentText(reminder.medicine + (reminder.note.isEmpty() ? ""
                                    : " — " + reminder.note))
                            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                            .setPublicVersion(hidden)
                            .build());
        } catch (SecurityException e) {
            Log.w("Reminders", "Notifications are not allowed", e);
        }
    }

    private static NotificationCompat.Builder builder(Context context, String title,
                                                      PendingIntent open) {
        return new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.bell)
                .setColor(context.getColor(R.color.main_blue))
                .setContentTitle(title)
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER);
    }
}
