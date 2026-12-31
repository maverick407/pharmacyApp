package com.pharmacy.model;

import com.pharmacy.exception.InvalidInputException;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/** A staff account. Behaviour that needs the database lives in the service layer. */
public abstract class User {
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9]{9,15}");

    private final int userId;
    private final String username;
    private final String passwordHash;
    private final LocalDateTime createdDate;
    private final boolean active;
    private String fullName;
    private String email;
    private String phone;

    protected User(int userId, String fullName, String username, String passwordHash,
                   String email, String phone, LocalDateTime createdDate, boolean active) {
        this.userId = userId;
        this.username = requireText(username, "Username", 50);
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.createdDate = createdDate;
        this.active = active;
        setFullName(fullName);
        setEmail(email);
        setPhone(phone);
    }

    /** Creates the subclass that matches the role. */
    public static User of(Role role, int userId, String fullName, String username, String passwordHash,
                          String email, String phone, LocalDateTime createdDate, boolean active) {
        return switch (role) {
            case ADMINISTRATOR -> new Administrator(
                    userId, fullName, username, passwordHash, email, phone, createdDate, active);
            case PHARMACIST -> new Pharmacist(
                    userId, fullName, username, passwordHash, email, phone, createdDate, active);
            case CASHIER -> new Cashier(
                    userId, fullName, username, passwordHash, email, phone, createdDate, active);
        };
    }

    public abstract Role getRole();

    public abstract Set<Permission> getPermissions();

    public final boolean hasPermission(Permission permission) {
        return getPermissions().contains(permission);
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public LocalDateTime getCreatedDate() { return createdDate; }
    public boolean isActive() { return active; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }

    public final void setFullName(String fullName) {
        this.fullName = requireText(fullName, "Full name", 100);
    }

    public final void setEmail(String email) {
        this.email = optional(email, EMAIL, "email address", 100);
    }

    public final void setPhone(String phone) {
        this.phone = optional(phone, PHONE, "phone number", 20);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof User user && userId != 0 && userId == user.userId;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(userId);
    }

    /** Subclasses override this with a role label. Never include the password hash. */
    @Override
    public String toString() {
        return fullName + " (" + username + ")";
    }

    private static String requireText(String value, String field, int max) {
        if (value == null || value.isBlank() || value.strip().length() > max) {
            throw new InvalidInputException(field + " is required (at most " + max + " characters).");
        }
        return value.strip();
    }

    private static String optional(String value, Pattern pattern, String field, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.length() > max || !pattern.matcher(trimmed).matches()) {
            throw new InvalidInputException("Invalid " + field + ".");
        }
        return trimmed;
    }
}
