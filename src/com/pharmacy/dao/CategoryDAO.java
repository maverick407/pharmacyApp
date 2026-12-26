package com.pharmacy.dao;

import com.pharmacy.exception.PharmacyException;
import com.pharmacy.model.Category;
import com.pharmacy.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CategoryDAO {

    public void insert(Category c) {
        execute("INSERT INTO category (category_name, description, is_active) VALUES (?, ?, ?)",
                c.getCategoryName(), c.getDescription(), c.isActive());
    }

    public void update(Category c) {
        execute("UPDATE category SET category_name = ?, description = ? WHERE category_id = ?",
                c.getCategoryName(), c.getDescription(), c.getCategoryId());
    }

    public void setActive(int id, boolean active) {
        execute("UPDATE category SET is_active = ? WHERE category_id = ?", active, id);
    }

    public List<Category> findActive() {
        String sql = "SELECT category_id, category_name, description FROM category WHERE is_active = TRUE";
        List<Category> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
            return list;
        } catch (SQLException e) {
            throw new PharmacyException("Could not load categories", e);
        }
    }

    private void execute(String sql, Object... values) {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setObject(i + 1, values[i]);
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PharmacyException("Could not save category", e);
        }
    }
}
