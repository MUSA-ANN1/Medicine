package com.medicine.medicine;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** Short texts about the app and about using medicines safely, from values/books.xml. */
public class BookFragment extends Fragment {
    public BookFragment() {
        super(R.layout.fragment_book);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ViewGroup rows = view.findViewById(R.id.book_rows);
        String[] titles = getResources().getStringArray(R.array.book_titles);
        for (int i = 0; i < titles.length; i++) {
            int book = i;
            Rows.add(rows, R.drawable.kitap, titles[i], R.color.main_green_dark,
                    () -> Motion.push(getParentFragmentManager().beginTransaction())
                            .replace(getId(), ArticleFragment.of(book)).addToBackStack(null)
                            .commit());
        }
    }
}
