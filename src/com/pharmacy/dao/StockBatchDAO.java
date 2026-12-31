package com.pharmacy.dao;

import com.pharmacy.model.StockBatch;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StockBatchDAO {
    void insert(Connection con, StockBatch batch) throws SQLException;

    /** Saves quantity_remaining and status. */
    void update(Connection con, StockBatch batch) throws SQLException;

    Optional<StockBatch> findForUpdate(Connection con, int batchId) throws SQLException;

    /** Usable batches of one medicine, earliest expiry first (FEFO), locked. */
    List<StockBatch> findSellableForUpdate(Connection con, int medicineId, LocalDate today)
            throws SQLException;

    int sellableQuantity(int medicineId, LocalDate today);

    List<StockBatch> findExpiringBetween(LocalDate from, LocalDate to);

    /** Expired batches that still have stock to write off. */
    List<StockBatch> findExpired(LocalDate today);

    int markExpired(LocalDate today);
}