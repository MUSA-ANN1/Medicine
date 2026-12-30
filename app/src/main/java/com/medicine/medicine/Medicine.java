package com.medicine.medicine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** One line of a prescription. */
final class Medicine {
    final String name;
    final int quantity;
    /** Position in the saved prescription; -1 while it is still being written. */
    final int index;

    Medicine(String name, int quantity) {
        this(name, quantity, -1);
    }

    Medicine(String name, int quantity, int index) {
        this.name = name;
        this.quantity = quantity;
        this.index = index;
    }

    String label() {
        return name + "  × " + quantity;
    }

    /** Reads the "items" field of a prescription, skipping anything that is not a medicine. */
    static List<Medicine> fromItems(Object items) {
        List<Medicine> result = new ArrayList<>();
        if (items instanceof List) {
            List<?> list = (List<?>) items;
            for (int i = 0; i < list.size(); i++) {
                Object item = list.get(i);
                if (item instanceof Map) {
                    Object name = ((Map<?, ?>) item).get("name");
                    Object quantity = ((Map<?, ?>) item).get("quantity");
                    if (name instanceof String && quantity instanceof Number) {
                        result.add(new Medicine((String) name, ((Number) quantity).intValue(), i));
                    }
                }
            }
        }
        return result;
    }
}
