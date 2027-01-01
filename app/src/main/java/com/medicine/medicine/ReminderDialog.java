package com.medicine.medicine;

import android.Manifest;
import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.concurrent.TimeUnit;

/** Sets, changes or removes the reminder for one medicine. */
final class ReminderDialog {
    private static final int MAX_DAYS = 365;

    private ReminderDialog() {
    }

    static AlertDialog show(Activity activity, Medicine medicine) {
        Reminder old = Reminders.of(activity, medicine.name);
        View form = activity.getLayoutInflater().inflate(R.layout.dialog_reminder, null);
        // Holds the times being edited, because the buttons below replace the whole array.
        int[][] minutes = {old != null ? old.minutes.clone()
                : Reminder.usualTimes(Reminder.perDay(medicine.note))};
        LinearLayout times = form.findViewById(R.id.reminder_times);
        MaterialButtonToggleGroup count = form.findViewById(R.id.reminder_count);
        for (int i = 1; i <= Reminder.MAX_PER_DAY; i++) {
            int perDay = i;
            MaterialButton button = button(activity, String.valueOf(i));
            button.setId(View.generateViewId());
            count.addView(button, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            if (perDay == minutes[0].length) {
                count.check(button.getId());
            }
            button.setOnClickListener(v -> {
                if (minutes[0].length != perDay) {
                    minutes[0] = Reminder.usualTimes(perDay);
                    showTimes(activity, times, minutes[0]);
                }
            });
        }
        showTimes(activity, times, minutes[0]);
        EditText days = form.findViewById(R.id.reminder_days);
        if (old != null) {
            days.setText(String.valueOf(Math.max(1, (int) Math.ceil(
                    (old.until - System.currentTimeMillis())
                            / (double) TimeUnit.DAYS.toMillis(1)))));
        }

        MaterialAlertDialogBuilder builder =
                new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle(medicine.name)
                        .setView(form)
                        .setPositiveButton("Goý", null)
                        .setNegativeButton("Goýbolsun", null);
        if (!medicine.note.isEmpty()) {
            builder.setMessage(medicine.note);
        }
        if (old != null) {
            builder.setNeutralButton("Aýyr", (dialog, which) -> {
                Reminders.remove(activity, medicine.name);
                message(activity, "Ýatlatma aýryldy");
            });
        }
        AlertDialog dialog = builder.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String typed = days.getText().toString();
            int wanted = typed.isEmpty() ? 0 : Integer.parseInt(typed);
            if (wanted < 1 || wanted > MAX_DAYS) {
                days.setError("1–" + MAX_DAYS);
                return;
            }
            Reminders.save(activity, new Reminder(medicine.name, medicine.note, minutes[0],
                    Reminder.endAfter(System.currentTimeMillis(), wanted)));
            dialog.dismiss();
            allowNotifications(activity);
        });
        return dialog;
    }

    /** Every reminder on this phone; tapping one changes it. */
    static void showAll(Activity activity) {
        List<Reminder> reminders = Reminders.all(activity);
        MaterialAlertDialogBuilder builder =
                new MaterialAlertDialogBuilder(activity, R.style.ThemeOverlay_Medicine_Dialog)
                        .setTitle("Ýatlatmalar")
                        .setPositiveButton("Ýap", null);
        if (reminders.isEmpty()) {
            builder.setMessage("Entek ýatlatma ýok. Dermanyň ýanyndaky jaňjagaza basyp goýuň.");
        } else {
            String[] names = new String[reminders.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = reminders.get(i).medicine + "\n" + reminders.get(i).times();
            }
            builder.setItems(names, (dialog, which) -> {
                Reminder chosen = reminders.get(which);
                show(activity, new Medicine(chosen.medicine, 1, chosen.note));
            });
        }
        builder.show();
    }

    private static void showTimes(Activity activity, LinearLayout row, int[] minutes) {
        row.removeAllViews();
        for (int i = 0; i < minutes.length; i++) {
            int position = i;
            MaterialButton button = button(activity, Reminder.time(minutes[i]));
            button.setOnClickListener(v -> new TimePickerDialog(activity, (picker, hour, minute) -> {
                minutes[position] = hour * 60 + minute;
                button.setText(Reminder.time(minutes[position]));
            }, minutes[position] / 60, minutes[position] % 60, true).show());
            row.addView(button, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
    }

    private static MaterialButton button(Activity activity, String text) {
        MaterialButton button = new MaterialButton(activity, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
        button.setText(text);
        button.setPadding(0, button.getPaddingTop(), 0, button.getPaddingBottom());
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setTextColor(ContextCompat.getColor(activity, R.color.main_blue));
        return button;
    }

    private static void allowNotifications(Activity activity) {
        if (NotificationManagerCompat.from(activity).areNotificationsEnabled()) {
            message(activity, "Ýatlatma goýuldy");
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(activity,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            message(activity, "Ýatlatma goýuldy. Bildirişlere rugsat beriň.");
            ActivityCompat.requestPermissions(activity,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 0);
        } else {
            message(activity, "Telefonyň sazlamalarynda eSaglyk bildirişlerine rugsat beriň.");
        }
    }

    private static void message(Activity activity, String text) {
        Toast.makeText(activity, text, Toast.LENGTH_LONG).show();
    }
}
