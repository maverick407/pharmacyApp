package com.pharmacy.dao;

import com.pharmacy.exception.DataAccessException;
import com.pharmacy.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class JdbcAuditLogDAO implements AuditLogDAO {

    @Override
    public void insert(Integer userId, String action, String details) {
        try (Connection connection = DBConnection.getConnection()) {
            insert(connection, userId, action, details);
        } catch (SQLException e) {
            throw new DataAccessException("Could not write the audit log", e);
        }
    }

    /** Joins the caller's transaction (e.g. a sale). Does not close or commit the connection. */
    public void insert(Connection connection, Integer userId, String action, String details)
            throws SQLException {
        String sql = "INSERT INTO audit_log (user_id, action, details) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, userId);
            statement.setString(2, action);
            statement.setString(3, details);
            statement.executeUpdate();
        }
    }
}
