package com.medicine.medicine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;

/** Checks the pharmacy forms and list without signing in, so nothing is sent to Firebase. */
@RunWith(AndroidJUnit4.class)
public class PharmacyScreenTest {
    @Test
    public void productFormStopsBadInputAndKeepsTheIdWhenEditing() {
        try (ActivityScenario<UserActivity> scenario = ActivityScenario.launch(UserActivity.class)) {
            scenario.onActivity(activity -> {
                Product[] saved = new Product[1];
                AlertDialog dialog = PharmacyDialogs.product(activity,
                        new Product("id1", "Old", 5005, 3), (product, d) -> saved[0] = product);
                EditText price = dialog.findViewById(R.id.input_price);
                assertEquals("50.05", price.getText().toString());

                price.setText("0");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertNull(saved[0]);
                assertNotNull(price.getError());
                assertTrue(dialog.isShowing());

                price.setText("12,5");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("id1", saved[0].id);
                assertEquals(1250, saved[0].priceTenge);
                assertEquals(3, saved[0].quantity);
                dialog.dismiss();
            });
        }
    }

    @Test
    public void profileFormNeedsNameAndPlace() {
        try (ActivityScenario<UserActivity> scenario = ActivityScenario.launch(UserActivity.class)) {
            scenario.onActivity(activity -> {
                String[] saved = new String[1];
                AlertDialog dialog = PharmacyDialogs.profile(activity, null, null, null,
                        (name, place, phone, d) -> saved[0] = name + "|" + place + "|" + phone);
                ((EditText) dialog.findViewById(R.id.input_name)).setText("Test");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertNull(saved[0]);
                ((EditText) dialog.findViewById(R.id.input_place)).setText("Street 1");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
                assertEquals("Test|Street 1|", saved[0]);
                dialog.dismiss();
            });
        }
    }

    @Test
    public void listShowsPriceStockAndButtons() {
        try (ActivityScenario<UserActivity> scenario = ActivityScenario.launch(UserActivity.class)) {
            scenario.onActivity(activity -> {
                assertNotNull(View.inflate(activity, R.layout.activity_pharmacy, null));
                String[] clicked = new String[1];
                ProductAdapter adapter = new ProductAdapter(new ProductAdapter.Listener() {
                    @Override
                    public void onEdit(Product product) {
                        clicked[0] = "edit " + product.id;
                    }

                    @Override
                    public void onDelete(Product product) {
                        clicked[0] = "delete " + product.id;
                    }
                });
                adapter.show(Arrays.asList(new Product("a", "One", 5000, 7),
                        new Product("b", "Two", 150, 0)));
                ProductAdapter.Row row = adapter.onCreateViewHolder(new FrameLayout(activity), 0);
                adapter.onBindViewHolder(row, 0);
                assertEquals("50 TMT  •  Sany: 7", text(row.details));
                row.edit.performClick();
                assertEquals("edit a", clicked[0]);
                adapter.onBindViewHolder(row, 1);
                assertEquals("1.50 TMT  •  Ýok", text(row.details));
                row.delete.performClick();
                assertEquals("delete b", clicked[0]);
            });
        }
    }

    private static String text(TextView view) {
        return view.getText().toString();
    }
}
