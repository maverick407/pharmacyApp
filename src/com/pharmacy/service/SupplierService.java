package com.pharmacy.service;

import java.util.ArrayList;
import java.util.List;
import com.pharmacy.model.Supplier;

public class SupplierService implements Searchable<Supplier> {

    private final List<Supplier> suppliers = new ArrayList<>();

    public void add(Supplier supplier) {
        for (Supplier s : suppliers) {
            if (s.getSupplierName().equalsIgnoreCase(supplier.getSupplierName())) {
                throw new IllegalArgumentException("Supplier name already exists.");
            }
        }
        suppliers.add(supplier);
    }

    @Override
    public List<Supplier> search(String keyword) {
        return searchByName(keyword);
    }

    public List<Supplier> searchByName(String keyword) {
        String q = keyword.trim().toLowerCase();
        List<Supplier> result = new ArrayList<>();
        for (Supplier s : suppliers) {
            if (s.getSupplierName().toLowerCase().contains(q)) {
                result.add(s);
            }
        }
        return result;
    }

    public void setActive(int supplierId, boolean active) {
        for (Supplier s : suppliers) {
            if (s.getSupplierId() == supplierId) {
                s.setActive(active);
            }
        }
    }
}
