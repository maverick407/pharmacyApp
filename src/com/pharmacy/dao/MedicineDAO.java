package com.pharmacy.dao;

import com.pharmacy.exception.PharmacyException;
import com.pharmacy.model.*;
import com.pharmacy.util.DBConnection;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MedicineDAO {
    private static final String COLUMNS = "category_id, medicine_code, brand_name, generic_name, "
            + "strength, manufacturer, unit_price, reorder_level, requires_prescription, is_active, "
            + "form, mg_per_tablet, coating_type, volume_ml, concentration, dosage_ml, route";

    public void insert(Medicine m) {
        String sql = "INSERT INTO medicine (" + COLUMNS + ") "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        execute(sql, values(m));
    }

    public void update(Medicine m) {
        String sql = "UPDATE medicine SET " + COLUMNS.replace(", ", " = ?, ")
                + " = ? WHERE medicine_id = ?";
        Object[] old = values(m);
        Object[] all = java.util.Arrays.copyOf(old, old.length + 1);
        all[old.length] = m.getMedicineId();
        execute(sql, all);
    }

    public void setActive(int id, boolean active) {
        execute("UPDATE medicine SET is_active = ? WHERE medicine_id = ?", active, id);
    }

    public List<Medicine> search(String keyword) {
        String like = "%" + keyword.trim() + "%";
        return query("SELECT * FROM medicine WHERE brand_name LIKE ? OR generic_name LIKE ? "
                + "OR medicine_code LIKE ?", like, like, like);
    }

    public List<Medicine> findLowStock() {
        return query("SELECT m.* FROM medicine m WHERE m.is_active = TRUE AND m.reorder_level >= "
                + "(SELECT COALESCE(SUM(b.quantity_remaining), 0) FROM stock_batch b "
                + "WHERE b.medicine_id = m.medicine_id AND b.status = 'ACTIVE' "
                + "AND b.expiry_date >= CURRENT_DATE)");
    }

    private Object[] values(Medicine m) {
        Integer mg = null, volume = null;
        String coating = null, concentration = null, route = null;
        BigDecimal dosage = null;
        if (m instanceof Tablet) {
            mg = ((Tablet) m).getMgPerTablet();
            coating = ((Tablet) m).getCoatingType();
        } else if (m instanceof Syrup) {
            volume = ((Syrup) m).getVolumeMl();
            concentration = ((Syrup) m).getConcentration();
        } else if (m instanceof Injection) {
            dosage = ((Injection) m).getDosageMl();
            route = ((Injection) m).getRoute();
        }
        return new Object[]{m.getCategoryId(), m.getMedicineCode(), m.getBrandName(),
            m.getGenericName(), m.getStrength(), m.getManufacturer(), m.getUnitPrice(),
            m.getReorderLevel(), m.isRequiresPrescription(), m.isActive(),
            m.getForm().toUpperCase(), mg, coating, volume, concentration, dosage, route};
    }

    private Medicine map(ResultSet rs) throws SQLException {
        int id = rs.getInt("medicine_id");
        String code = rs.getString("medicine_code");
        String brand = rs.getString("brand_name");
        int category = rs.getInt("category_id");
        BigDecimal price = rs.getBigDecimal("unit_price");
        String form = rs.getString("form").toUpperCase();
        Medicine m;
        if (form.equals("TABLET")) {
            Tablet t = new Tablet(id, code, brand, category, price);
            t.setMgPerTablet(rs.getInt("mg_per_tablet"));
            t.setCoatingType(rs.getString("coating_type"));
            m = t;
        } else if (form.equals("SYRUP")) {
            Syrup s = new Syrup(id, code, brand, category, price);
            s.setVolumeMl(rs.getInt("volume_ml"));
            s.setConcentration(rs.getString("concentration"));
            m = s;
        } else if (form.equals("INJECTION")) {
            Injection i = new Injection(id, code, brand, category, price);
            i.setDosageMl(rs.getBigDecimal("dosage_ml"));
            i.setRoute(rs.getString("route"));
            m = i;
        } else {
            m = new GeneralMedicine(id, code, brand, category, price, form);
        }
        m.setGenericName(rs.getString("generic_name"));
        m.setStrength(rs.getString("strength"));
        m.setManufacturer(rs.getString("manufacturer"));
        m.setReorderLevel(rs.getInt("reorder_level"));
        m.setRequiresPrescription(rs.getBoolean("requires_prescription"));
        m.setActive(rs.getBoolean("is_active"));
        return m;
    }

    private List<Medicine> query(String sql, Object... values) {
        List<Medicine> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setObject(i + 1, values[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new PharmacyException("Could not load medicines", e);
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
            throw new PharmacyException("Could not save medicine", e);
        }
    }
}
