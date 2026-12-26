package com.pharmacy.service;

import java.util.ArrayList;
import java.util.List;
import com.pharmacy.model.Medicine;

public class MedicineService implements Searchable<Medicine> {

    private final List<Medicine> medicines = new ArrayList<>();

    public void addMedicine(Medicine medicine) {
        if (findByCode(medicine.getMedicineCode()) != null) {
            throw new IllegalArgumentException("Medicine code already exists.");
        }
        medicines.add(medicine);
    }

    public Medicine findByCode(String code) {
        for (Medicine m : medicines) {
            if (m.getMedicineCode().equalsIgnoreCase(code)) {
                return m;
            }
        }
        return null;
    }

    @Override
    public List<Medicine> search(String keyword) {
        return searchMedicine(keyword);
    }

    public List<Medicine> searchMedicine(String keyword) {
        return searchMedicine(keyword, null, false);
    }

    public List<Medicine> searchMedicine(String keyword, Integer categoryId, boolean rxOnly) {
        String q = keyword.trim().toLowerCase();
        List<Medicine> result = new ArrayList<>();
        for (Medicine m : medicines) {
            String generic = m.getGenericName() == null ? "" : m.getGenericName();
            boolean textMatch = m.getBrandName().toLowerCase().contains(q)
                    || generic.toLowerCase().contains(q)
                    || m.getMedicineCode().toLowerCase().contains(q);
            boolean categoryMatch = categoryId == null || m.getCategoryId() == categoryId;
            boolean rxMatch = !rxOnly || m.isRequiresPrescription();
            if (textMatch && categoryMatch && rxMatch) {
                result.add(m);
            }
        }
        return result;
    }
}
