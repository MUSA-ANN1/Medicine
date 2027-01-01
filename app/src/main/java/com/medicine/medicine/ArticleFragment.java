package com.medicine.medicine;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/** One of the texts in values/books.xml. */
public class ArticleFragment extends Fragment {
    private static final String ARG_BOOK = "book";

    public ArticleFragment() {
        super(R.layout.fragment_article);
    }

    static ArticleFragment of(int book) {
        Bundle args = new Bundle();
        args.putInt(ARG_BOOK, book);
        ArticleFragment fragment = new ArticleFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        int book = requireArguments().getInt(ARG_BOOK);
        ((TextView) view.findViewById(R.id.article_title)).setText(
                getResources().getStringArray(R.array.book_titles)[book]);
        ((TextView) view.findViewById(R.id.article_text)).setText(
                getResources().getStringArray(R.array.book_texts)[book]);
    }
}
