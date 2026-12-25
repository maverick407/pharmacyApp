package com.pharmacy.dao;

public interface AuditLogDAO {
    /** userId is null when the actor is unknown, e.g. a failed login. */
    void insert(Integer userId, String action, String details);
}
