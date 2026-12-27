package com.pharmacy.service;

import com.pharmacy.dao.SupplierDAO;
import com.pharmacy.model.Supplier;
import java.util.List;

public class SupplierService implements Searchable<Supplier> {

    private final SupplierDAO dao = new SupplierDAO();

    public void add(Supplier supplier) {
        checkDuplicate(supplier);
        dao.insert(supplier);
    }

    public void update(Supplier supplier) {
        checkDuplicate(supplier);
        dao.update(supplier);
    }

    public void setActive(int supplierId, boolean active) {
        dao.setActive(supplierId, active);
    }

    @Override
    public List<Supplier> search(String keyword) {
        return searchByName(keyword);
    }

    public List<Supplier> searchByName(String keyword) {
        return dao.searchByName(keyword);
    }

    private void checkDuplicate(Supplier supplier) {
        for (Supplier s : dao.searchByName(supplier.getSupplierName())) {
            if (s.getSupplierId() != supplier.getSupplierId()
                    && s.getSupplierName().equalsIgnoreCase(supplier.getSupplierName())) {
                throw new com.pharmacy.exception.InvalidInputException("Supplier name already exists.");
            }
        }
    }
}
