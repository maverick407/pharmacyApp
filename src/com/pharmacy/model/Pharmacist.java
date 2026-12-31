package com.pharmacy.model;

import java.time.LocalDateTime;
import java.util.Set;

public class Pharmacist extends User {
    private static final Set<Permission> PERMISSIONS = Set.of(
            Permission.MANAGE_PURCHASE_ORDERS, Permission.RECEIVE_STOCK, Permission.VIEW_STOCK_ALERTS,
            Permission.WRITE_OFF_STOCK, Permission.MANAGE_CUSTOMERS, Permission.REGISTER_PRESCRIPTION,
            Permission.VERIFY_PRESCRIPTION, Permission.APPROVE_RETURN,
            Permission.VIEW_STOCK_REPORTS);

    public Pharmacist(int userId, String fullName, String username, String passwordHash,
            String email, String phone, LocalDateTime createdDate, boolean active) {
        super(userId, fullName, username, passwordHash, email, phone, createdDate, active);
    }

    @Override
    public Role getRole() {
        return Role.PHARMACIST;
    }

    @Override
    public Set<Permission> getPermissions() {
        return PERMISSIONS;
    }

    @Override
    public String toString() {
        return "Pharmacist: " + super.toString();
    }
}
