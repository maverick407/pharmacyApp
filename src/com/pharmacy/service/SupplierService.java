package com.pharmacy.service;

import com.pharmacy.dao.SupplierDAO;
import com.pharmacy.exception.InvalidInputException;
import com.pharmacy.exception.UnauthorizedAccessException;
import com.pharmacy.model.Permission;
import com.pharmacy.model.Supplier;
import com.pharmacy.model.User;
import java.util.List;

public class SupplierService implements Searchable<Supplier> {

    private final SupplierDAO dao = new SupplierDAO();
    private final AuthService auth;

    public SupplierService(AuthService auth) {
        this.auth = auth;
    }

    public void add(Supplier supplier) {
        auth.require(Permission.MANAGE_SUPPLIERS);
        checkDuplicate(supplier);
        dao.insert(supplier);
    }

    public void update(Supplier supplier) {
        auth.require(Permission.MANAGE_SUPPLIERS);
        checkDuplicate(supplier);
        dao.update(supplier);
    }

    public void setActive(int supplierId, boolean active) {
        auth.require(Permission.MANAGE_SUPPLIERS);
        dao.setActive(supplierId, active);
    }

    @Override
    public List<Supplier> search(String keyword) {
        return searchByName(keyword);
    }

    public List<Supplier> searchByName(String keyword) {
        User user = auth.requireLogin();
        if (!user.hasPermission(Permission.MANAGE_SUPPLIERS)
                && !user.hasPermission(Permission.MANAGE_PURCHASE_ORDERS)) {
            throw new UnauthorizedAccessException("Access denied for role: " + user.getRole());
        }
        return dao.searchByName(keyword);
    }

    private void checkDuplicate(Supplier supplier) {
        for (Supplier s : dao.searchByName(supplier.getSupplierName())) {
            if (s.getSupplierId() != supplier.getSupplierId()
                    && s.getSupplierName().equalsIgnoreCase(supplier.getSupplierName())) {
                throw new InvalidInputException("Supplier name already exists.");
            }
        }
    }
}
