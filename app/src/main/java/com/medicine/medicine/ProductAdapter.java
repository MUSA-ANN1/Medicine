package com.medicine.medicine;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.Row> {
    interface Listener {
        void onEdit(Product product);

        void onDelete(Product product);
    }

    private final Listener listener;
    private List<Product> products = new ArrayList<>();

    ProductAdapter(Listener listener) {
        this.listener = listener;
    }

    void show(List<Product> products) {
        this.products = products;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Row(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Row row, int position) {
        Product product = products.get(position);
        boolean soldOut = product.quantity == 0;
        row.name.setText(product.name);
        row.details.setText(Product.formatPrice(product.priceTenge) + " TMT  •  "
                + (soldOut ? "Ýok" : "Sany: " + product.quantity));
        row.details.setTextColor(ContextCompat.getColor(row.itemView.getContext(),
                soldOut ? R.color.main_red : R.color.main_blue));
        row.edit.setOnClickListener(v -> listener.onEdit(product));
        row.delete.setOnClickListener(v -> listener.onDelete(product));
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    static class Row extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView details;
        final View edit;
        final View delete;

        Row(View view) {
            super(view);
            name = view.findViewById(R.id.product_name);
            details = view.findViewById(R.id.product_details);
            edit = view.findViewById(R.id.product_edit);
            delete = view.findViewById(R.id.product_delete);
        }
    }
}
