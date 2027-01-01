package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;

/** The patient's tabs, reminders and books, without signing in. */
@RunWith(AndroidJUnit4.class)
public class PatientTabsTest {
    private final Context context = ApplicationProvider.getApplicationContext();

    @After
    public void removeReminders() {
        Reminders.clear(context);
    }

    @Test
    public void tabsOpenAndBackReturnsToTheFirst() {
        try (ActivityScenario<UserActivity> scenario = ActivityScenario.launch(UserActivity.class)) {
            scenario.onActivity(activity -> {
                View other = activity.findViewById(R.id.user_other);
                activity.showForm();
                activity.showTab(R.id.tab_pharmacies);
                assertEquals(View.VISIBLE, other.getVisibility());
                PharmaciesFragment pharmacies = (PharmaciesFragment) activity
                        .getSupportFragmentManager().findFragmentById(R.id.user_other);
                pharmacies.show(Arrays.asList(
                        new Offer(null, "A", "Street 1", "+99312000000"),
                        new Offer(new Product("p", "One", 1250, 3), "B", "Street 2", "")), "");
                ViewGroup rows = activity.findViewById(R.id.pharmacy_rows);
                assertEquals(View.VISIBLE, rows.getChildAt(0).findViewById(R.id.offer_call)
                        .getVisibility());
                assertEquals("no phone, no button", View.GONE,
                        rows.getChildAt(1).findViewById(R.id.offer_call).getVisibility());
                assertEquals("12.50 TMT  •  Sany: 3", ((TextView) rows.getChildAt(1)
                        .findViewById(R.id.offer_price)).getText().toString());

                activity.showTab(R.id.tab_profile);
                assertEquals(5, ((ViewGroup) activity.findViewById(R.id.profile_rows))
                        .getChildCount());
                activity.getOnBackPressedDispatcher().onBackPressed();
                assertEquals(View.GONE, other.getVisibility());
                assertTrue(!activity.isFinishing());
                assertEquals("the form is still there", View.VISIBLE,
                        activity.findViewById(R.id.link_form).getVisibility());
            });
        }
    }

    @Test
    public void reminderIsKeptChangedAndRemovedOnLogOut() {
        try (ActivityScenario<UserActivity> scenario = ActivityScenario.launch(UserActivity.class)) {
            scenario.onActivity(activity -> {
                Medicine medicine = new Medicine("One", 1, "günde 3 gezek");
                AlertDialog dialog = ReminderDialog.show(activity, medicine);
                EditText days = dialog.findViewById(R.id.reminder_days);
                days.setText("0");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertNotNull(days.getError());
                assertNull(Reminders.of(activity, "One"));
                days.setText("5");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("08:00, 14:00, 20:00", Reminders.of(activity, "one").times());

                AlertDialog again = ReminderDialog.show(activity, medicine);
                assertEquals("5", ((EditText) again.findViewById(R.id.reminder_days))
                        .getText().toString());
                again.dismiss();
                Reminders.show(activity, Reminders.of(activity, "One"));
                Session.signOut(activity);
                assertTrue(Reminders.all(activity).isEmpty());
            });
        }
    }

    @Test
    public void everyBookHasATextAndOpens() {
        int texts = context.getResources().getStringArray(R.array.book_texts).length;
        try (ActivityScenario<Kitap> scenario = ActivityScenario.launch(Kitap.class)) {
            scenario.onActivity(activity -> {
                activity.getSupportFragmentManager().executePendingTransactions();
                ViewGroup rows = activity.findViewById(R.id.book_rows);
                assertEquals(texts, rows.getChildCount());
                rows.getChildAt(texts - 1).performClick();
                activity.getSupportFragmentManager().executePendingTransactions();
                assertTrue(((TextView) activity.findViewById(R.id.article_text)).length() > 100);
            });
        }
    }

    @Test
    public void saysWhenThereIsNoInternet() throws InterruptedException {
        App app = (App) context;
        try (ActivityScenario<Kitap> scenario = ActivityScenario.launch(Kitap.class)) {
            scenario.onActivity(activity -> app.setOnline(false));
            Thread.sleep(2500);
            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.offline_notice)
                        .getVisibility());
                app.setOnline(true);
            });
            Thread.sleep(500);
            scenario.onActivity(activity -> assertEquals(View.GONE,
                    activity.findViewById(R.id.offline_notice).getVisibility()));
        }
    }
}
