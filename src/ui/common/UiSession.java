package ui.common;

/**
 * The logged-in user as the UI sees it.
 *
 * INTEGRATION NOTE: once BE Dev 1 merges model.User (abstract) and AuthService,
 * build this from the returned User object, e.g.
 * <pre>new UiSession(user.getUserId(), user.getFullName(), user.getUsername(), UiSession.Role.valueOf(user.getRole()))</pre>
 * Hiding buttons by role is only for convenience; the real permission check
 * stays in the service layer (UnauthorizedAccessException).
 * Owner: FE Dev 1.
 */
public class UiSession {

    public enum Role { ADMIN, PHARMACIST, CASHIER }

    private final int userId;
    private final String fullName;
    private final String username;
    private final Role role;

    public UiSession(int userId, String fullName, String username, Role role) {
        this.userId = userId;
        this.fullName = fullName;
        this.username = username;
        this.role = role;
    }

    public int getUserId()      { return userId; }
    public String getFullName() { return fullName; }
    public String getUsername() { return username; }
    public Role getRole()       { return role; }

    public boolean isAdmin()      { return role == Role.ADMIN; }
    public boolean isPharmacist() { return role == Role.PHARMACIST; }
    public boolean isCashier()    { return role == Role.CASHIER; }

    public String roleLabel() {
        switch (role) {
            case ADMIN: return "Administrator";
            case PHARMACIST: return "Pharmacist";
            default: return "Cashier";
        }
    }
}
