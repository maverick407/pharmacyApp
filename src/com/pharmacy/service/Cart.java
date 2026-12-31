package com.pharmacy.service;

import com.pharmacy.exception.InvalidInputException;
import com.pharmacy.model.Medicine;
import java.util.HashMap;
import java.util.Map;

public class Cart {
    private final Map<Medicine, Integer> items = new HashMap<>();

    public void add(Medicine medicine, int quantity) {
        if (medicine == null || quantity <= 0) {
            throw new InvalidInputException("Choose a medicine and a quantity above 0.");
        }
        items.merge(medicine, quantity, Integer::sum);
    }

    public void remove(Medicine medicine) {
        items.remove(medicine);
    }

    public Map<Medicine, Integer> getItems() {
        return new HashMap<>(items);
    }

    /** The same cart as medicine ID and quantity, ready for SaleService. */
    public Map<Integer, Integer> quantitiesById() {
        Map<Integer, Integer> result = new HashMap<>();
        items.forEach((medicine, quantity) -> result.put(medicine.getMedicineId(), quantity));
        return result;
    }

    public void clear() {
        items.clear();
    }
}
