package com.medicine.medicine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** One line of a prescription. */
final class Medicine {
    static final int MAX_NOTE = 200;

    final String name;
    final int quantity;
    /** Position in the saved prescription; -1 while it is still being written. */
    final int index;
    /** How to take it, in the doctor's words; may be empty. */
    final String note;

    Medicine(String name, int quantity) {
        this(name, quantity, "");
    }

    Medicine(String name, int quantity, String note) {
        this(name, quantity, -1, note);
    }

    Medicine(String name, int quantity, int index) {
        this(name, quantity, index, "");
    }

    Medicine(String name, int quantity, int index, String note) {
        this.name = name;
        this.quantity = quantity;
        this.index = index;
        this.note = note;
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
                        Object note = ((Map<?, ?>) item).get("note");
                        result.add(new Medicine((String) name, ((Number) quantity).intValue(), i,
                                note instanceof String ? (String) note : ""));
                    }
                }
            }
        }
        return result;
    }
}
