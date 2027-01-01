package com.medicine.medicine;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;

import java.util.List;

/** Every pharmacy, or those that have the medicine someone searches for. */
public class PharmaciesFragment extends Fragment {
    /** The newest search; answers to older ones are ignored. */
    private Task<List<Offer>> search;

    public PharmaciesFragment() {
        super(R.layout.fragment_pharmacies);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        EditText input = view.findViewById(R.id.find_medicine);
        input.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) {
                return false;
            }
            ViewCompat.getWindowInsetsController(v).hide(WindowInsetsCompat.Type.ime());
            load(input.getText().toString().trim());
            return true;
        });
        load("");
    }

    private void load(String medicine) {
        showMessage("Ýüklenýär...");
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }
        Task<List<Offer>> started = medicine.isEmpty()
                ? PharmacyStore.all() : PharmacyStore.find(medicine);
        search = started;
        started.addOnCompleteListener(requireActivity(), task -> {
            if (getView() == null || search != started) {
                return;
            }
            if (!task.isSuccessful()) {
                Log.w("PharmaciesFragment", "Could not load", task.getException());
                showMessage("Maglumat ýüklenmedi!");
            } else {
                show(task.getResult(), medicine.isEmpty()
                        ? "Entek dermanhana ýok" : "Bu derman dermanhanalarda tapylmady.");
            }
        });
    }

    void show(List<Offer> offers, String none) {
        if (offers.isEmpty()) {
            showMessage(none);
            return;
        }
        rows().removeAllViews();
        for (Offer offer : offers) {
            OfferViews.add(rows(), offer);
            View row = rows().getChildAt(rows().getChildCount() - 1);
            row.setBackgroundResource(R.drawable.slip);
            ViewGroup.MarginLayoutParams margins =
                    (ViewGroup.MarginLayoutParams) row.getLayoutParams();
            margins.topMargin = Motion.dp(row, 6);
            margins.bottomMargin = Motion.dp(row, 6);
        }
        Motion.riseOnce(rows());
    }

    private void showMessage(String text) {
        rows().removeAllViews();
        TextView message = (TextView) getLayoutInflater()
                .inflate(R.layout.item_message, rows(), false);
        message.setText(text);
        rows().addView(message);
    }

    private ViewGroup rows() {
        return requireView().findViewById(R.id.pharmacy_rows);
    }
}
