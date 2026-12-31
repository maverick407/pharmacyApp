package com.pharmacy.dao;

import com.pharmacy.exception.DataAccessException;
import com.pharmacy.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcReportDAO implements ReportDAO {

    @Override
    public List<String[]> query(String sql, Object... values) {
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setObject(i + 1, values[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                int columns = rs.getMetaData().getColumnCount();
                List<String[]> rows = new ArrayList<>();
                String[] header = new String[columns];
                for (int i = 0; i < columns; i++) {
                    header[i] = rs.getMetaData().getColumnLabel(i + 1);
                }
                rows.add(header);
                while (rs.next()) {
                    String[] row = new String[columns];
                    for (int i = 0; i < columns; i++) {
                        row[i] = rs.getString(i + 1);
                    }
                    rows.add(row);
                }
                return rows;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load the report", e);
        }
    }
}
