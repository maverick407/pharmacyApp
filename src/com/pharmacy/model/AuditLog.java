package com.pharmacy.model;

import java.time.LocalDateTime;

public class AuditLog {
    private int logId;
    private int userId;
    private String action;
    private String details;
    private LocalDateTime logDatetime;

    public int getLogId() {
        return logId;
    }

    public void setLogId(int logId) {
        this.logId = logId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public LocalDateTime getLogDatetime() {
        return logDatetime;
    }

    public void setLogDatetime(LocalDateTime logDatetime) {
        this.logDatetime = logDatetime;
    }
}
