package com.pharmacy.service;

import com.pharmacy.dao.JdbcAuditLogDAO;
import com.pharmacy.dao.SaleDAO;
import com.pharmacy.exception.DataAccessException;
import com.pharmacy.exception.InsufficientStockException;
import com.pharmacy.exception.InvalidInputException;
import com.pharmacy.exception.PharmacyException;
import com.pharmacy.model.Permission;
import com.pharmacy.model.Sale;
import com.pharmacy.model.User;
import com.pharmacy.util.DBConnection;
import com.pharmacy.util.ReceiptWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Sells medicines in one transaction: everything is saved, or nothing is. */
public class SaleService {
    /** receipt is null if the sale was saved but the receipt file could not be written. */
    public record SaleResult(Sale sale, Path receipt) { }

    private final AuthService auth;
    private final SaleDAO sales;
    private final JdbcAuditLogDAO auditLog;

    public SaleService(AuthService auth, SaleDAO sales, JdbcAuditLogDAO auditLog) {
        this.auth = auth;
        this.sales = sales;
        this.auditLog = auditLog;
    }

    /** Sells what is in the cart. */
    public SaleResult completeSale(Cart cart, Integer customerId, Integer prescriptionId,
            double discountAmount, String paymentMethod) {
        return completeSale(cart.quantitiesById(), customerId, prescriptionId, discountAmount, paymentMethod);
    }

    /** cart maps medicine ID to quantity. customerId and prescriptionId may be null. */
    public SaleResult completeSale(Map<Integer, Integer> cart, Integer customerId, Integer prescriptionId,
            double discountAmount, String paymentMethod) {
        User cashier = auth.require(Permission.PROCESS_SALE);
        if (cart == null || cart.isEmpty()) {
            throw new InvalidInputException("The cart is empty.");
        }
        if (!"CASH".equals(paymentMethod) && !"CARD".equals(paymentMethod)) {
            throw new InvalidInputException("Payment method must be CASH or CARD.");
        }
        BigDecimal discount = BigDecimal.valueOf(discountAmount).setScale(2, RoundingMode.HALF_UP);
        if (discount.signum() < 0) {
            throw new InvalidInputException("Discount cannot be negative.");
        }

        Sale sale = new Sale();
        List<String> receiptLines = new ArrayList<>();
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                BigDecimal subtotal = BigDecimal.ZERO;
                Map<Integer, SaleDAO.Product> products = new TreeMap<>();
                SaleDAO.Rx rx = null;

                // Step 1: check every medicine
                for (Map.Entry<Integer, Integer> line : new TreeMap<>(cart).entrySet()) {
                    int medicineId = line.getKey();
                    int quantity = line.getValue();
                    SaleDAO.Product product = sales.findProduct(con, medicineId);
                    if (product == null || !product.active() || quantity <= 0) {
                        throw new InvalidInputException("Unknown or inactive medicine, or invalid quantity.");
                    }
                    if (product.needsPrescription()) {
                        if (prescriptionId == null) {
                            throw new InvalidInputException("A verified prescription is required for " + product.name());
                        }
                        rx = sales.lockPrescription(con, prescriptionId);
                        if (rx == null || !"VERIFIED".equals(rx.status())) {
                            throw new InvalidInputException("The prescription is not verified.");
                        }
                        if (quantity > sales.prescribedQuantity(con, prescriptionId, medicineId)) {
                            throw new InvalidInputException("More than prescribed: " + product.name());
                        }
                    }
                    products.put(medicineId, product);
                    BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(quantity));
                    subtotal = subtotal.add(lineTotal);
                    receiptLines.add(product.name() + " x " + quantity + " = Rs. " + lineTotal);
                }
                if (discount.compareTo(subtotal) > 0) {
                    throw new InvalidInputException("Discount cannot be more than the subtotal.");
                }
                BigDecimal total = subtotal.subtract(discount);
                Integer usedPrescription = rx == null ? null : prescriptionId;
                Integer buyer = rx == null ? customerId : Integer.valueOf(rx.customerId());

                // Step 2: save the sale
                int saleId = sales.insertSale(con, cashier.getUserId(), buyer, usedPrescription,
                        subtotal, discount, total, paymentMethod);

                // Step 3: take stock, earliest expiry first
                for (Map.Entry<Integer, SaleDAO.Product> entry : products.entrySet()) {
                    int needed = cart.get(entry.getKey());
                    for (SaleDAO.Batch batch : sales.lockBatches(con, entry.getKey(), LocalDate.now())) {
                        int take = Math.min(needed, batch.quantity());
                        if (take == 0) {
                            break;
                        }
                        sales.takeFromBatch(con, batch, take);
                        sales.insertItem(con, saleId, entry.getKey(), batch.batchId(), take, entry.getValue().price());
                        needed -= take;
                    }
                    if (needed > 0) {
                        throw new InsufficientStockException("Not enough stock for " + entry.getValue().name());
                    }
                }
                if (usedPrescription != null) {
                    sales.markDispensed(con, usedPrescription);
                }
                auditLog.insert(con, cashier.getUserId(), "SALE_COMPLETED", "Sale ID: " + saleId);
                con.commit();

                sale.setSaleId(saleId);
                sale.setCashierId(cashier.getUserId());
                sale.setCustomerId(buyer);
                sale.setPrescriptionId(usedPrescription);
                sale.setSaleDatetime(LocalDateTime.now());
                sale.setSubtotal(subtotal.doubleValue());
                sale.setDiscount(discount.doubleValue());
                sale.setTotal(total.doubleValue());
                sale.setPaymentMethod(paymentMethod);
                sale.setStatus("COMPLETED");
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Sale failed", e);
        }

        try {
            return new SaleResult(sale, ReceiptWriter.write(sale, cashier.getFullName(), receiptLines));
        } catch (PharmacyException e) {
            return new SaleResult(sale, null);
        }
    }
}
