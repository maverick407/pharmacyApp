package com.pharmacy.dao;

import com.pharmacy.model.User;
import java.util.List;
import java.util.Optional;

public interface UserDAO {
    Optional<User> findByUsername(String username);

    Optional<User> findById(int userId);

    List<User> findAll();

    /** Returns the generated user id. */
    int insert(User user);

    /** Updates name, role, email and phone. The username never changes. */
    void update(User user);

    void updatePasswordHash(int userId, String passwordHash);

    /** Soft delete: rows are never removed. */
    void deactivate(int userId);
}
