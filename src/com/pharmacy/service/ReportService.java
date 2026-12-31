package com.pharmacy.service;

import com.pharmacy.dao.ReportDAO;
import com.pharmacy.dao.ReportQueries;
import com.pharmacy.exception.UnauthorizedAccessException;
import com.pharmacy.model.Permission;
import com.pharmacy.model.User;
import java.time.LocalDate;
import java.time.YearMonth;

/** Each method gives a Reportable: call generateReport() on it to get the rows. */
public class ReportService {
    private final AuthService auth;
    private final ReportDAO reports;

    public ReportService(AuthService auth, ReportDAO reports) {
        this.auth = auth;
        this.reports = reports;
    }

    public Reportable dailySales(LocalDate day) {
        return sales(day, day.plusDays(1));
    }

    public Reportable monthlySales(YearMonth month) {
        return sales(month.atDay(1), month.plusMonths(1).atDay(1));
    }

    /** Admins see all sales. Cashiers see only their own. */
    private Reportable sales(LocalDate from, LocalDate to) {
        return () -> {
            User user = auth.requireLogin();
            if (user.hasPermission(Permission.VIEW_ALL_REPORTS)) {
                return reports.query(ReportQueries.SALES + " ORDER BY s.sale_id", from, to);
            }
            auth.require(Permission.VIEW_OWN_SALES_REPORT);
            return reports.query(ReportQueries.SALES + " AND s.cashier_id = ? ORDER BY s.sale_id",
                    from, to, user.getUserId());
        };
    }

    public Reportable topSelling() {
        return () -> {
            auth.require(Permission.VIEW_ALL_REPORTS);
            return reports.query(ReportQueries.TOP_SELLING);
        };
    }

    public Reportable lowStock() {
        return stockReport(() -> reports.query(ReportQueries.LOW_STOCK, LocalDate.now()));
    }

    public Reportable expiringSoon() {
        return stockReport(() -> reports.query(ReportQueries.EXPIRING, LocalDate.now().plusDays(60)));
    }

    public Reportable purchaseOrders() {
        return stockReport(() -> reports.query(ReportQueries.PURCHASE_ORDERS));
    }

    public Reportable prescriptions() {
        return stockReport(() -> reports.query(ReportQueries.PRESCRIPTIONS));
    }

    private Reportable stockReport(Reportable report) {
        return () -> {
            User user = auth.requireLogin();
            if (!user.hasPermission(Permission.VIEW_ALL_REPORTS)
                    && !user.hasPermission(Permission.VIEW_STOCK_REPORTS)) {
                throw new UnauthorizedAccessException("Access denied for role: " + user.getRole());
            }
            return report.generateReport();
        };
    }
}
