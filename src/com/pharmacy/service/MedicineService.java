package com.pharmacy.service;

import com.pharmacy.dao.MedicineDAO;
import com.pharmacy.model.Medicine;
import java.util.ArrayList;
import java.util.List;

public class MedicineService implements Searchable<Medicine> {

    private final MedicineDAO dao = new MedicineDAO();

    public void addMedicine(Medicine medicine) {
        validate(medicine);
        dao.insert(medicine);
    }

    public void updateMedicine(Medicine medicine) {
        validate(medicine);
        dao.update(medicine);
    }

    public void setActive(int medicineId, boolean active) {
        dao.setActive(medicineId, active);
    }

    public Medicine findByCode(String code) {
        for (Medicine m : dao.search(code)) {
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
        return dao.search(keyword);
    }

    public List<Medicine> searchMedicine(String keyword, Integer categoryId, boolean rxOnly) {
        List<Medicine> result = new ArrayList<>();
        for (Medicine m : dao.search(keyword)) {
            boolean categoryMatch = categoryId == null || m.getCategoryId() == categoryId;
            boolean rxMatch = !rxOnly || m.isRequiresPrescription();
            if (categoryMatch && rxMatch) {
                result.add(m);
            }
        }
        return result;
    }

    public List<Medicine> getLowStockMedicines() {
        return dao.findLowStock();
    }

    private void validate(Medicine medicine) {
        if (medicine.getGenericName() == null || medicine.getGenericName().trim().isEmpty()) {
            throw new com.pharmacy.exception.InvalidInputException("Generic name is required.");
        }
        Medicine existing = findByCode(medicine.getMedicineCode());
        if (existing != null && existing.getMedicineId() != medicine.getMedicineId()) {
            throw new com.pharmacy.exception.InvalidInputException("Medicine code already exists.");
        }
    }
}
