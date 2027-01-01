package com.medicine.medicine;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Called at the time of a reminder, and after a restart, which forgets all planned times. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Reminders.showDue(context);
        Reminders.schedule(context);
    }
}
