package com.pharmacy.dao;

import com.pharmacy.exception.DataAccessException;
import com.pharmacy.exception.InvalidInputException;
import com.pharmacy.model.Role;
import com.pharmacy.model.User;
import com.pharmacy.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcUserDAO implements UserDAO {
    private static final String SELECT = "SELECT user_id, full_name, username, password_hash, role, "
            + "email, phone, created_date, is_active FROM users";

    @Override
    public Optional<User> findByUsername(String username) {
        return query(SELECT + " WHERE username = ?", username).stream().findFirst();
    }

    @Override
    public Optional<User> findById(int userId) {
        return query(SELECT + " WHERE user_id = ?", userId).stream().findFirst();
    }

    @Override
    public List<User> findAll() {
        return query(SELECT + " ORDER BY username");
    }

    @Override
    public int insert(User user) {
        String sql = "INSERT INTO users (full_name, username, password_hash, role, email, phone) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, user.getFullName(), user.getUsername(), user.getPasswordHash(),
                    user.getRole().name(), user.getEmail(), user.getPhone());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No id generated");
                }
                return keys.getInt(1);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new InvalidInputException("That username is already taken.");
        } catch (SQLException e) {
            throw new DataAccessException("Could not create the user", e);
        }
    }

    @Override
    public void update(User user) {
        update("UPDATE users SET full_name = ?, role = ?, email = ?, phone = ? WHERE user_id = ?",
                user.getFullName(), user.getRole().name(), user.getEmail(), user.getPhone(), user.getUserId());
    }

    @Override
    public void updatePasswordHash(int userId, String passwordHash) {
        update("UPDATE users SET password_hash = ? WHERE user_id = ?", passwordHash, userId);
    }

    @Override
    public void deactivate(int userId) {
        update("UPDATE users SET is_active = FALSE WHERE user_id = ?", userId);
    }

    private List<User> query(String sql, Object... parameters) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            try (ResultSet rows = statement.executeQuery()) {
                List<User> users = new ArrayList<>();
                while (rows.next()) {
                    users.add(map(rows));
                }
                return users;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read users", e);
        }
    }

    private void update(String sql, Object... parameters) {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, parameters);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the user", e);
        }
    }

    private static void bind(PreparedStatement statement, Object... parameters) throws SQLException {
        for (int i = 0; i < parameters.length; i++) {
            statement.setObject(i + 1, parameters[i]);
        }
    }

    private static User map(ResultSet row) throws SQLException {
        return User.of(Role.valueOf(row.getString("role")), row.getInt("user_id"),
                row.getString("full_name"), row.getString("username"), row.getString("password_hash"),
                row.getString("email"), row.getString("phone"),
                row.getTimestamp("created_date").toLocalDateTime(), row.getBoolean("is_active"));
    }
}
