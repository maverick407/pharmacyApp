package com.pharmacy.service;

import com.pharmacy.dao.JdbcAuditLogDAO;
import com.pharmacy.dao.ReturnDAO;
import com.pharmacy.exception.DataAccessException;
import com.pharmacy.exception.InvalidInputException;
import com.pharmacy.model.Permission;
import com.pharmacy.model.User;
import com.pharmacy.util.DBConnection;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;

/** A cashier requests a return; a pharmacist approves or rejects it. */
public class ReturnService {
    private interface Work {
        int run(Connection con) throws SQLException;
    }

    private final AuthService auth;
    private final ReturnDAO returns;
    private final JdbcAuditLogDAO auditLog;

    public ReturnService(AuthService auth, ReturnDAO returns, JdbcAuditLogDAO auditLog) {
        this.auth = auth;
        this.returns = returns;
        this.auditLog = auditLog;
    }

    /** Returns the new return ID. */
    public int requestReturn(int saleItemId, int quantity, String reason) {
        User user = auth.require(Permission.REQUEST_RETURN);
        if (quantity <= 0 || reason == null || reason.isBlank()) {
            throw new InvalidInputException("Enter a quantity above 0 and a reason.");
        }
        return inTransaction(con -> {
            ReturnDAO.SoldItem item = returns.lockSoldItem(con, saleItemId);
            if (item == null) {
                throw new InvalidInputException("That sale item does not exist.");
            }
            if (quantity > item.quantity() - returns.quantityAlreadyReturned(con, saleItemId)) {
                throw new InvalidInputException("That is more than can still be returned.");
            }
            // The refund is reduced by the same share as the discount on the sale.
            BigDecimal refund = item.subtotal().signum() == 0 ? BigDecimal.ZERO
                    : item.unitPrice().multiply(BigDecimal.valueOf(quantity)).multiply(item.total())
                            .divide(item.subtotal(), 2, RoundingMode.DOWN);
            int id = returns.insert(con, item.saleId(), saleItemId, quantity, reason.strip(), user.getUserId(), refund);
            auditLog.insert(con, user.getUserId(), "RETURN_REQUESTED", "Return ID: " + id);
            return id;
        });
    }

    public void approve(int returnId, boolean resellable) {
        decide(returnId, true, resellable);
    }

    public void reject(int returnId) {
        decide(returnId, false, false);
    }

    private void decide(int returnId, boolean approved, boolean resellable) {
        User user = auth.require(Permission.APPROVE_RETURN);
        inTransaction(con -> {
            ReturnDAO.Pending pending = returns.lockReturn(con, returnId);
            if (pending == null || !"PENDING".equals(pending.status())) {
                throw new InvalidInputException("Only a pending return can be approved or rejected.");
            }
            boolean restocked = approved && resellable && returns.restock(con, pending.batchId(), pending.quantity());
            String status = approved ? "APPROVED" : "REJECTED";
            returns.decide(con, returnId, status, user.getUserId(), restocked);
            if (approved) {
                returns.updateSaleStatus(con, pending.saleId());
            }
            auditLog.insert(con, user.getUserId(), "RETURN_" + status, "Return ID: " + returnId);
            return returnId;
        });
    }

    private int inTransaction(Work work) {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int result = work.run(con);
                con.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("The return could not be saved", e);
        }
    }
}
