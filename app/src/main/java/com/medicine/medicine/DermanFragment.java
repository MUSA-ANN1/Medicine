package com.medicine.medicine;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Writes a prescription, for a patient just entered in AddFragment or for an existing one. */
public class DermanFragment extends Fragment {
    // Details of the new patient, set by AddFragment.
    public static String ady;
    public static String doglan;
    public static String welayat;
    public static String saher;
    public static String jyns;

    private static final String ARG_ADDRESS = "address";
    private static final String STATE_ADDRESS = "address";
    private static final int MAX_MEDICINES = 50;
    private static final int ROW_DP = 40;
    /** Column widths of the table, the same as its heading in fragment_derman.xml. */
    private static final float[] COLUMNS = {1.3f, 0.55f, 1.2f, 1.2f};

    /** A medicine being prescribed, with the cheapest pharmacy found for it so far. */
    static final class Line {
        final Medicine medicine;
        boolean searched;
        Offer offer;

        Line(Medicine medicine) {
            this.medicine = medicine;
        }
    }

    final List<Line> lines = new ArrayList<>();

    private String address;
    private boolean saved;
    /** The new patient's PIN, once saved. */
    private String pin;

    static DermanFragment forPatient(String address) {
        Bundle args = new Bundle();
        args.putString(ARG_ADDRESS, address);
        DermanFragment fragment = new DermanFragment();
        fragment.setArguments(args);
        return fragment;
    }

    private boolean isExistingPatient() {
        return getArguments() != null && getArguments().containsKey(ARG_ADDRESS);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isExistingPatient()) {
            address = requireArguments().getString(ARG_ADDRESS);
            return;
        }
        // Keep the same address when the screen is recreated, e.g. on rotation.
        address = savedInstanceState == null ? null : savedInstanceState.getString(STATE_ADDRESS);
        if (address == null) {
            address = PatientAddress.generate();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_ADDRESS, address);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_derman, container, false);

        TextView kod = view.findViewById(R.id.editText6);
        kod.setText(address);

        AutoCompleteTextView name = view.findViewById(R.id.editText3);
        EditText note = view.findViewById(R.id.medicine_note);
        view.findViewById(R.id.show_names).setOnClickListener(v -> name.showDropDown());
        suggestNames(name);
        EditText counter = view.findViewById(R.id.counter);
        counter.setOnFocusChangeListener((v, hasFocus) -> {
            if (counter.getText().toString().isEmpty()) {
                counter.setText("1");
            }
        });
        view.findViewById(R.id.plus_b).setOnClickListener(v ->
                counter.setText(String.valueOf(Math.min(9999, count(counter) + 1))));
        view.findViewById(R.id.minus_m).setOnClickListener(v ->
                counter.setText(String.valueOf(Math.max(1, count(counter) - 1))));

        view.findViewById(R.id.ok_d).setOnClickListener(v -> {
            String derman = name.getText().toString().trim();
            int san = count(counter);
            if (derman.isEmpty() || derman.length() > Product.MAX_NAME || san < 1) {
                message("Dermanyň adyny we sanyny ýazyň!");
            } else if (lines.size() >= MAX_MEDICINES) {
                message("Iň köp " + MAX_MEDICINES + " derman!");
            } else {
                name.setText("");
                counter.setText("1");
                add(new Line(new Medicine(derman, san, note.getText().toString().trim())));
                note.setText("");
            }
        });

        Button confirm = view.findViewById(R.id.button);
        confirm.setOnClickListener(v -> {
            if (lines.isEmpty()) {
                message("Ilki derman goşuň!");
            } else {
                save(confirm, kod);
            }
        });
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        showLines();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (saved) {
            // The save finished while the app was in the background.
            requireView().post(this::openPatient);
        }
    }

    /** Offers what pharmacies sell; any other name can still be typed. */
    private void suggestNames(AutoCompleteTextView name) {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }
        PharmacyStore.names().addOnSuccessListener(requireActivity(), names ->
                name.setAdapter(new ArrayAdapter<>(name.getContext(), R.layout.item_name, names)));
    }

    /** The number typed, or 0 if it is not a whole number from 1 to 9999. */
    private static int count(EditText counter) {
        String text = counter.getText().toString();
        return text.matches("[1-9][0-9]{0,3}") ? Integer.parseInt(text) : 0;
    }

    private void add(Line line) {
        lines.add(line);
        showLines();
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return;
        }
        PharmacyStore.find(line.medicine.name).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                line.searched = true;
                line.offer = Offer.cheapest(task.getResult(), line.medicine.name,
                        line.medicine.quantity);
            } else {
                Log.w("DermanFragment", "Could not search pharmacies", task.getException());
            }
            if (getView() != null) {
                showLines();
            }
        });
    }

    @SuppressLint("SetTextI18n")
    void showLines() {
        TableLayout table = requireView().findViewById(R.id.derman_table);
        table.removeViews(1, table.getChildCount() - 1);
        long total = 0;
        boolean complete = true;
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            String unknown = line.searched ? "Ýok" : "-";
            TableRow row = new TableRow(requireContext());
            row.setBackgroundResource(i % 2 == 0 ? R.color.back_fragment : R.color.box_fragment);
            addCell(row, line.medicine.name);
            addCell(row, String.valueOf(line.medicine.quantity));
            addCell(row, line.offer == null ? unknown : line.offer.pharmacy);
            addCell(row, line.offer == null ? unknown
                    : Product.formatPrice(line.offer.product.priceTenge) + " TMT");
            row.setOnClickListener(v -> OffersDialog.show(requireActivity(), line.medicine,
                    () -> {
                        lines.remove(line);
                        if (getView() != null) {
                            showLines();
                        }
                    }));
            table.addView(row);
            if (!line.medicine.note.isEmpty()) {
                table.addView(noteRow(line.medicine.note, i));
            }
            if (line.offer == null) {
                complete = false;
            } else {
                total += line.offer.product.priceTenge * line.medicine.quantity;
            }
        }
        // "+" means the price of at least one medicine is not known.
        ((TextView) requireView().findViewById(R.id.total_price)).setText("Jemi bahasy: "
                + (total == 0 ? "" : Product.formatPrice(total) + (complete ? "" : "+") + " TMT"));
    }

    /** Not a TableRow, so it is as wide as the table. */
    private TextView noteRow(String note, int line) {
        TextView view = new TextView(requireContext());
        view.setText(note);
        view.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_soft));
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        view.setPadding(dp(12), 0, dp(12), dp(8));
        view.setBackgroundResource(line % 2 == 0 ? R.color.back_fragment : R.color.box_fragment);
        return view;
    }

    private void addCell(TableRow row, String text) {
        TextView cell = new TextView(requireContext());
        cell.setLayoutParams(new TableRow.LayoutParams(0, dp(ROW_DP),
                COLUMNS[row.getChildCount()]));
        cell.setText(text);
        cell.setTextColor(ContextCompat.getColor(requireContext(), R.color.main_blue));
        cell.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(dp(3), 0, dp(3), 0);
        cell.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.lexend_semibold));
        cell.setSingleLine(true);
        cell.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(cell);
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics());
    }

    private void save(Button button, TextView kod) {
        List<Medicine> medicines = new ArrayList<>();
        for (Line line : lines) {
            medicines.add(line.medicine);
        }
        Task<Void> saving;
        String newPin = isExistingPatient() ? null : Pin.generate();
        if (isExistingPatient()) {
            saving = PrescriptionStore.addPrescription(address, medicines);
        } else {
            Map<String, Object> patient = new HashMap<>();
            patient.put("fullName", ady);
            patient.put("birthDate", doglan);
            patient.put("province", welayat);
            patient.put("city", saher);
            patient.put("gender", "A".equals(jyns) ? "female" : "male");
            saving = PrescriptionStore.saveNewPatient(address, patient, newPin, medicines);
        }

        button.setEnabled(false);
        saving.addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                saved = true;
                pin = newPin;
                if (isAdded() && !isStateSaved()) {
                    message("Ýatda saklandy: " + address);
                    openPatient();
                }
                return;
            }
            Exception error = task.getException();
            Log.w("DermanFragment", "Could not save the prescription", error);
            if (!isAdded()) {
                return;
            }
            button.setEnabled(true);
            if (!isExistingPatient() && error instanceof FirebaseFirestoreException
                    && ((FirebaseFirestoreException) error).getCode()
                    == FirebaseFirestoreException.Code.ALREADY_EXISTS) {
                address = PatientAddress.generate();
                kod.setText(address);
            }
            message("Ýatda saklanmady, täzeden synanyşyň!");
        });
    }

    /** Leaves this form so that Back cannot return to it and save the same thing twice. */
    void openPatient() {
        if (!isAdded() || isStateSaved()) {
            return;
        }
        FragmentManager manager = getParentFragmentManager();
        if (isExistingPatient()) {
            manager.popBackStack();
            return;
        }
        if (pin != null) {
            Pin.show(requireContext(), address, pin);
        }
        manager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        ManActivity.bottomNavigationView.setSelectedItemId(R.id.home0);
        manager.beginTransaction()
                .replace(R.id.flFragment, PatientFragment.of(address))
                .addToBackStack(null)
                .commit();
    }

    private void message(String text) {
        Toast.makeText(requireContext(), text, Toast.LENGTH_LONG).show();
    }
}
