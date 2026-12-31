package com.pharmacy.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** SQL needed to sell medicines. Every method joins the caller's transaction. */
public interface SaleDAO {
    record Product(String name, BigDecimal price, boolean needsPrescription, boolean active) { }

    record Batch(int batchId, int quantity) { }

    record Rx(int customerId, String status) { }

    Product findProduct(Connection con, int medicineId) throws SQLException;

    Rx lockPrescription(Connection con, int prescriptionId) throws SQLException;

    int prescribedQuantity(Connection con, int prescriptionId, int medicineId) throws SQLException;

    List<Batch> lockBatches(Connection con, int medicineId, LocalDate today) throws SQLException;

    void takeFromBatch(Connection con, Batch batch, int quantity) throws SQLException;

    int insertSale(Connection con, int cashierId, Integer customerId, Integer prescriptionId,
            BigDecimal subtotal, BigDecimal discount, BigDecimal total, String paymentMethod) throws SQLException;

    void insertItem(Connection con, int saleId, int medicineId, int batchId, int quantity,
            BigDecimal unitPrice) throws SQLException;

    void markDispensed(Connection con, int prescriptionId) throws SQLException;
}
