package com.pharmacy.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

/** SQL for returns. Every method joins the caller's transaction. */
public interface ReturnDAO {
    record SoldItem(int saleId, int batchId, int quantity, BigDecimal unitPrice,
            BigDecimal subtotal, BigDecimal total) { }

    record Pending(int saleId, int saleItemId, int quantity, int batchId, String status) { }

    SoldItem lockSoldItem(Connection con, int saleItemId) throws SQLException;

    int quantityAlreadyReturned(Connection con, int saleItemId) throws SQLException;

    int insert(Connection con, int saleId, int saleItemId, int quantity, String reason,
            int requestedBy, BigDecimal refund) throws SQLException;

    Pending lockReturn(Connection con, int returnId) throws SQLException;

    void decide(Connection con, int returnId, String status, int userId, boolean restocked) throws SQLException;

    boolean restock(Connection con, int batchId, int quantity) throws SQLException;

    void updateSaleStatus(Connection con, int saleId) throws SQLException;
}
