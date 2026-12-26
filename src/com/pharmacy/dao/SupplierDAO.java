package com.pharmacy.dao;

import com.pharmacy.exception.PharmacyException;
import com.pharmacy.model.Supplier;
import com.pharmacy.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SupplierDAO {

    public void insert(Supplier s) {
        execute("INSERT INTO supplier (supplier_name, contact_person, phone, email, address, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?)",
                s.getSupplierName(), s.getContactPerson(), s.getPhone(), s.getEmail(),
                s.getAddress(), s.isActive());
    }

    public void update(Supplier s) {
        execute("UPDATE supplier SET supplier_name = ?, contact_person = ?, phone = ?, email = ?, "
                + "address = ? WHERE supplier_id = ?",
                s.getSupplierName(), s.getContactPerson(), s.getPhone(), s.getEmail(),
                s.getAddress(), s.getSupplierId());
    }

    public void setActive(int id, boolean active) {
        execute("UPDATE supplier SET is_active = ? WHERE supplier_id = ?", active, id);
    }

    public List<Supplier> searchByName(String keyword) {
        String sql = "SELECT * FROM supplier WHERE supplier_name LIKE ? ORDER BY supplier_name";
        List<Supplier> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword.trim() + "%");
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Supplier s = new Supplier(rs.getInt("supplier_id"), rs.getString("supplier_name"),
                            rs.getString("contact_person"), rs.getString("phone"),
                            rs.getString("email"), rs.getString("address"));
                    s.setActive(rs.getBoolean("is_active"));
                    list.add(s);
                }
            }
            return list;
        } catch (SQLException e) {
            throw new PharmacyException("Could not load suppliers", e);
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
            throw new PharmacyException("Could not save supplier", e);
        }
    }
}
