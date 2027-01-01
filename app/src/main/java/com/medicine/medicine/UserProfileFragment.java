package com.medicine.medicine;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** The patient's settings. */
public class UserProfileFragment extends Fragment {
    public UserProfileFragment() {
        super(R.layout.fragment_user_profile);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ViewGroup rows = view.findViewById(R.id.profile_rows);
        Rows.add(rows, R.drawable.bell, "Ýatlatmalar", R.color.main_blue,
                () -> ReminderDialog.showAll(requireActivity()));
        Rows.add(rows, R.drawable.kitap, "Kitaplar", R.color.main_blue,
                () -> startActivity(new Intent(requireContext(), Kitap.class)));
        Rows.add(rows, R.drawable.lock, "Paroly üýtgetmek", R.color.main_blue,
                () -> Passwords.change(requireActivity()));
        Rows.add(rows, R.drawable.about_us_l, "Biz barada", R.color.main_blue,
                () -> Motion.push(getParentFragmentManager().beginTransaction())
                        .replace(getId(), new About_usFragment()).addToBackStack(null).commit());
        Rows.add(rows, R.drawable.log_out, "Hasapdan çyk", R.color.main_red,
                () -> Session.signOut(requireActivity()));
    }
}
