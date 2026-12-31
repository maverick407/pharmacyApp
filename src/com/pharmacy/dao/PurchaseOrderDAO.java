package com.pharmacy.dao;

import com.pharmacy.model.PurchaseOrder;
import com.pharmacy.model.PurchaseOrderStatus;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface PurchaseOrderDAO {
    int insert(Connection con, PurchaseOrder order) throws SQLException;

    /** Locks the order row until the transaction ends. */
    Optional<PurchaseOrder> findForUpdate(Connection con, int poId) throws SQLException;

    void updateStatus(Connection con, int poId, PurchaseOrderStatus status) throws SQLException;

    List<PurchaseOrder> findAll();
}