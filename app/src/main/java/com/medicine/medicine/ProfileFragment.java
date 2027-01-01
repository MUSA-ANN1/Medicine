package com.medicine.medicine;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class ProfileFragment extends Fragment {

    @SuppressLint({"MissingInflatedId", "LocalSuppress"})
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_profile, container, false);

        v.findViewById(R.id.change_password).setOnClickListener(
                view -> Passwords.change(requireActivity()));

        v.findViewById(R.id.sign_out).setOnClickListener(
                view -> Session.signOut(requireActivity()));

        LinearLayout l_about = v.findViewById(R.id.about_us);

        l_about.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Motion.push(requireActivity().getSupportFragmentManager().beginTransaction())
                        .replace(R.id.flFragment, new About_usFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });

        LinearLayout l_history = v.findViewById(R.id.history);

        l_history.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Motion.push(requireActivity().getSupportFragmentManager().beginTransaction())
                        .replace(R.id.flFragment, new HistoryFragment())
                        .addToBackStack(null)
                        .commit();
            }
        });

        return v;
    }

    @Override
    public void onStart() {
        super.onStart();
        PrescriptionStore.showOwnName(this, R.id.profile_name, "%s");
    }
}