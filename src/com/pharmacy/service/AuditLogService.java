package com.pharmacy.service;

import com.pharmacy.dao.AuditLogDAO;
import com.pharmacy.model.User;

/** Records what the logged-in user did. */
public class AuditLogService {
    private final AuthService auth;
    private final AuditLogDAO auditLog;

    public AuditLogService(AuthService auth, AuditLogDAO auditLog) {
        this.auth = auth;
        this.auditLog = auditLog;
    }

    public void log(String action, String details) {
        User user = auth.requireLogin();
        String shortAction = action.length() > 100 ? action.substring(0, 100) : action;
        auditLog.insert(user.getUserId(), shortAction, details);
    }
}
