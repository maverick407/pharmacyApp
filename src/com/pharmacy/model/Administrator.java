package com.pharmacy.model;

import java.time.LocalDateTime;
import java.util.Set;

public class Administrator extends User {
    private static final Set<Permission> PERMISSIONS = Set.of(
            Permission.MANAGE_STAFF, Permission.MANAGE_CATALOGUE, Permission.MANAGE_SUPPLIERS,
            Permission.VIEW_AUDIT_LOG, Permission.VIEW_STOCK_ALERTS, Permission.VIEW_ALL_REPORTS);

    public Administrator(int userId, String fullName, String username, String passwordHash,
            String email, String phone, LocalDateTime createdDate, boolean active) {
        super(userId, fullName, username, passwordHash, email, phone, createdDate, active);
    }

    @Override
    public Role getRole() {
        return Role.ADMINISTRATOR;
    }

    @Override
    public Set<Permission> getPermissions() {
        return PERMISSIONS;
    }

    @Override
    public String toString() {
        return "Administrator: " + super.toString();
    }
}
