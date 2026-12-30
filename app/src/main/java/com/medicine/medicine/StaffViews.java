package com.medicine.medicine;

import android.app.Activity;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Parts shared by the admin's and the ultra admin's screens. */
final class StaffViews {
    private StaffViews() {
    }

    static List<Staff> sorted(List<Staff> people) {
        List<Staff> result = new ArrayList<>(people);
        Collections.sort(result, (a, b) -> a.title().compareToIgnoreCase(b.title()));
        return result;
    }

    static void addHeading(LinearLayout list, String title) {
        TextView heading = (TextView) LayoutInflater.from(list.getContext())
                .inflate(R.layout.item_heading, list, false);
        heading.setText(title);
        list.addView(heading);
    }

    static void addRow(LinearLayout list, Staff person, String note, View.OnClickListener onClick) {
        View row = LayoutInflater.from(list.getContext()).inflate(R.layout.item_staff, list, false);
        ((TextView) row.findViewById(R.id.staff_name)).setText(person.title());
        ((TextView) row.findViewById(R.id.staff_email)).setText(person.email);
        ((TextView) row.findViewById(R.id.staff_role)).setText(note + " ›");
        row.findViewById(R.id.staff_row).setOnClickListener(onClick);
        list.addView(row);
    }

    /** Fills view_counts.xml. */
    static void loadCounts(Activity activity) {
        loadCount(activity, R.id.count_patients, "Hassalar", AdminStore.PATIENTS);
        loadCount(activity, R.id.count_prescriptions, "Ýazylan reseptler",
                AdminStore.PRESCRIPTIONS);
        loadCount(activity, R.id.count_given, "Berlen dermanlar", AdminStore.GIVEN);
    }

    private static void loadCount(Activity activity, int id, String title, String type) {
        TextView view = activity.findViewById(id);
        Task<Long> total = AdminStore.total(type);
        Task<Long> month = AdminStore.lastMonth(type);
        Tasks.whenAll(total, month).addOnCompleteListener(activity, task -> {
            if (task.isSuccessful()) {
                view.setText(title + ": " + total.getResult()
                        + "  (soňky 30 günde: " + month.getResult() + ")");
            } else {
                Log.w("StaffViews", "Could not count " + type, task.getException());
                view.setText(title + ": ?");
            }
        });
    }
}
