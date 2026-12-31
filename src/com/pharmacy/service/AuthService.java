package com.pharmacy.service;

import com.pharmacy.dao.AuditLogDAO;
import com.pharmacy.dao.UserDAO;
import com.pharmacy.exception.AuthenticationException;
import com.pharmacy.exception.InvalidInputException;
import com.pharmacy.exception.UnauthorizedAccessException;
import com.pharmacy.model.Permission;
import com.pharmacy.model.Role;
import com.pharmacy.model.User;
import com.pharmacy.util.PasswordHasher;
import java.util.List;
import java.util.Objects;

/**
 * Authentication, role-based access control and account administration.
 * Create one instance at start-up and share it: it holds the logged-in user.
 * Callers should wipe password arrays after use.
 */
public class AuthService {
    static final int MIN_PASSWORD_LENGTH = 8;
    private static final String LOGIN_FAILED = "Invalid credentials or inactive account.";

    /** Checked for unknown usernames, so response time does not reveal which accounts exist. */
    private static final String DUMMY_HASH = PasswordHasher.hash("no-such-user".toCharArray());

    private final UserDAO users;
    private final AuditLogDAO auditLog;
    private Integer currentUserId;

    public AuthService(UserDAO users, AuditLogDAO auditLog) {
        this.users = Objects.requireNonNull(users);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    public User login(String username, char[] password) {
        currentUserId = null;
        if (username == null || username.isBlank() || password == null || password.length == 0) {
            throw new InvalidInputException("Username and password are required.");
        }
        String name = username.strip();
        User user = users.findByUsername(name).orElse(null);
        boolean passwordOk = PasswordHasher.matches(password, user == null ? DUMMY_HASH : user.getPasswordHash());
        if (user == null || !passwordOk || !user.isActive()) {
            String shown = name.length() > 50 ? name.substring(0, 50) : name;
            auditLog.insert(user == null ? null : user.getUserId(), "FAILED_LOGIN", "Username: " + shown);
            throw new AuthenticationException(LOGIN_FAILED);
        }
        auditLog.insert(user.getUserId(), "LOGIN", "Role: " + user.getRole());
        currentUserId = user.getUserId();
        return user;
    }

    public void logout() {
        if (currentUserId != null) {
            Integer userId = currentUserId;
            currentUserId = null;
            auditLog.insert(userId, "LOGOUT", null);
        }
    }

    /**
     * The RBAC check for every service method. Reloads the account so that a deactivation
     * takes effect immediately, and returns the current user.
     */
    public User require(Permission permission) {
        User user = requireLogin();
        if (!user.hasPermission(permission)) {
            throw new UnauthorizedAccessException("Access denied for role: " + user.getRole());
        }
        return user;
    }

    public User requireLogin() {
        if (currentUserId != null) {
            User user = users.findById(currentUserId).orElse(null);
            if (user != null && user.isActive()) {
                return user;
            }
        }
        throw new UnauthorizedAccessException("Please log in.");
    }

    public void changePassword(char[] oldPassword, char[] newPassword) {
        User user = requireLogin();
        if (oldPassword == null || !PasswordHasher.matches(oldPassword, user.getPasswordHash())) {
            throw new AuthenticationException("Current password is incorrect.");
        }
        users.updatePasswordHash(user.getUserId(), hashNew(newPassword));
        auditLog.insert(user.getUserId(), "PASSWORD_CHANGED", null);
    }

    public void resetPassword(int targetUserId, char[] newPassword) {
        User admin = require(Permission.MANAGE_STAFF);
        requireExisting(targetUserId);
        users.updatePasswordHash(targetUserId, hashNew(newPassword));
        auditLog.insert(admin.getUserId(), "PASSWORD_RESET", "User ID: " + targetUserId);
    }

    public void deactivate(int targetUserId) {
        User admin = require(Permission.MANAGE_STAFF);
        if (admin.getUserId() == targetUserId) {
            throw new InvalidInputException("You cannot deactivate your own account.");
        }
        requireExisting(targetUserId);
        users.deactivate(targetUserId);
        auditLog.insert(admin.getUserId(), "USER_DEACTIVATED", "User ID: " + targetUserId);
    }

    public int createStaff(Role role, String fullName, String username, char[] password,
                           String email, String phone) {
        User admin = require(Permission.MANAGE_STAFF);
        User staff = User.of(role, 0, fullName, username, hashNew(password), email, phone, null, true);
        int id = users.insert(staff);
        auditLog.insert(admin.getUserId(), "USER_CREATED", "User ID: " + id);
        return id;
    }

    public List<User> listStaff() {
        require(Permission.MANAGE_STAFF);
        return users.findAll();
    }

    /** Edits a staff account. Admins cannot change their own role, so one administrator always remains. */
    public void updateStaff(int targetUserId, Role role, String fullName, String email, String phone) {
        User admin = require(Permission.MANAGE_STAFF);
        User current = requireExisting(targetUserId);
        if (admin.getUserId() == targetUserId && role != current.getRole()) {
            throw new InvalidInputException("You cannot change your own role.");
        }
        users.update(User.of(role, targetUserId, fullName, current.getUsername(), current.getPasswordHash(),
                email, phone, current.getCreatedDate(), current.isActive()));
        auditLog.insert(admin.getUserId(), "USER_UPDATED", "User ID: " + targetUserId + ", role: " + role);
    }

    private User requireExisting(int userId) {
        return users.findById(userId)
                .orElseThrow(() -> new InvalidInputException("No user with ID " + userId + "."));
    }

    private static String hashNew(char[] password) {
        if (password == null || password.length < MIN_PASSWORD_LENGTH) {
            throw new InvalidInputException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        return PasswordHasher.hash(password);
    }
}
