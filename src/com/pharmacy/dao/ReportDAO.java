package com.pharmacy.dao;

import java.util.List;

public interface ReportDAO {
    /** Runs a SELECT. The first row returned holds the column names. */
    List<String[]> query(String sql, Object... values);
}
