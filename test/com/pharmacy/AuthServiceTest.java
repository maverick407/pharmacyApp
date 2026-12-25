package com.pharmacy;

import static org.junit.Assert.*;

import com.pharmacy.dao.UserDAO;
import com.pharmacy.exception.*;
import com.pharmacy.model.*;
import com.pharmacy.service.AuthService;
import com.pharmacy.util.PasswordHasher;
import java.util.*;
import org.junit.Before;
import org.junit.Test;

public class AuthServiceTest {
    private final Map<Integer, User> store = new HashMap<>();
    private final List<String> log = new ArrayList<>();
    private AuthService auth;

    @Before
    public void setUp() {
        put(1, Role.ADMINISTRATOR, "admin", "Admin@123", true);
        put(2, Role.CASHIER, "cashier", "Cashier@123", true);
        auth = new AuthService(new FakeUsers(), (id, action, details) -> log.add(action));
    }

    @Test
    public void hashesAreSaltedAndVerifiable() {
        String first = PasswordHasher.hash("secret123".toCharArray());
        String second = PasswordHasher.hash("secret123".toCharArray());
        assertNotEquals(first, second);
        assertTrue(first.length() <= 128);
        assertTrue(PasswordHasher.matches("secret123".toCharArray(), first));
        assertFalse(PasswordHasher.matches("secret124".toCharArray(), first));
        assertFalse(PasswordHasher.matches("secret123".toCharArray(), "not-a-hash"));
    }

    @Test
    public void loginAndLogoutAreAudited() {
        assertTrue(auth.login(" admin ", "Admin@123".toCharArray()) instanceof Administrator);
        auth.logout();
        assertEquals(List.of("LOGIN", "LOGOUT"), log);
        assertThrows(UnauthorizedAccessException.class, auth::requireLogin);
    }

    @Test
    public void badCredentialsAreRejected() {
        assertThrows(AuthenticationException.class, () -> auth.login("admin", "wrong".toCharArray()));
        assertThrows(AuthenticationException.class, () -> auth.login("ghost", "wrong".toCharArray()));
        assertEquals(List.of("FAILED_LOGIN", "FAILED_LOGIN"), log);
    }

    @Test
    public void cashierCannotManageStaff() {
        auth.login("cashier", "Cashier@123".toCharArray());
        assertThrows(UnauthorizedAccessException.class, () -> auth.deactivate(1));
    }

    @Test
    public void deactivatedUserLosesAccess() {
        auth.login("cashier", "Cashier@123".toCharArray());
        put(2, Role.CASHIER, "cashier", "Cashier@123", false);
        assertThrows(UnauthorizedAccessException.class, () -> auth.require(Permission.PROCESS_SALE));
        assertThrows(AuthenticationException.class, () -> auth.login("cashier", "Cashier@123".toCharArray()));
    }

    @Test
    public void adminCannotDeactivateSelfOrSetShortPassword() {
        auth.login("admin", "Admin@123".toCharArray());
        assertThrows(InvalidInputException.class, () -> auth.deactivate(1));
        assertThrows(InvalidInputException.class, () -> auth.resetPassword(2, "short".toCharArray()));
    }

    @Test
    public void onlyCashiersProcessSales() {
        for (Role role : Role.values()) {
            User user = User.of(role, 9, "Test User", "test", "x", null, null, null, true);
            assertEquals(role == Role.CASHIER, user.hasPermission(Permission.PROCESS_SALE));
        }
    }

    @Test
    public void adminCanEditAndListStaff() {
        auth.login("admin", "Admin@123".toCharArray());
        auth.updateStaff(2, Role.PHARMACIST, "New Name", "new@pharmacy.test", null);
        assertTrue(store.get(2) instanceof Pharmacist);
        assertEquals("cashier", store.get(2).getUsername());
        assertEquals(2, auth.listStaff().size());
        assertThrows(InvalidInputException.class,
                () -> auth.updateStaff(1, Role.CASHIER, "Test User", null, null));
    }

    @Test
    public void cashierCannotEditOrListStaff() {
        auth.login("cashier", "Cashier@123".toCharArray());
        assertThrows(UnauthorizedAccessException.class, auth::listStaff);
        assertThrows(UnauthorizedAccessException.class,
                () -> auth.updateStaff(2, Role.ADMINISTRATOR, "Test User", null, null));
    }

    private void put(int id, Role role, String name, String password, boolean active) {
        store.put(id, User.of(role, id, "Test User", name,
                PasswordHasher.hash(password.toCharArray()), null, null, null, active));
    }

    private class FakeUsers implements UserDAO {
        public Optional<User> findByUsername(String name) {
            return store.values().stream().filter(u -> u.getUsername().equals(name)).findFirst();
        }
        public Optional<User> findById(int id) { return Optional.ofNullable(store.get(id)); }
        public List<User> findAll() { return List.copyOf(store.values()); }
        public int insert(User user) { throw new UnsupportedOperationException(); }
        public void update(User user) { store.put(user.getUserId(), user); }
        public void updatePasswordHash(int id, String hash) { throw new UnsupportedOperationException(); }
        public void deactivate(int id) { throw new UnsupportedOperationException(); }
    }
}