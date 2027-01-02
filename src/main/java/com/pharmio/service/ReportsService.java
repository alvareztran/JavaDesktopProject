package com.pharmio.service;

import com.pharmio.dao.ReportsDAO;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Service layer for Statistics & Reports (handles validation, filtering rules,
 * and aggregation).
 */
public class ReportsService {

    private final ReportsDAO reportsDAO = new ReportsDAO();

    public record CustomerReportResult(int totalNewCustomers, List<ReportsDAO.CustomerPeriodStat> periods) {
    }

    public record SalesRevenueReportResult(ReportsDAO.SalesRevenueSummary summary,
            List<ReportsDAO.SalesRevenuePeriodStat> periods,
            List<ReportsDAO.ShiftRevenueStat> shifts) {
    }

    public List<ReportsDAO.CategoryProductStat> getProductsByCategory(String uiProductTypeFilter) throws SQLException {
        String dbFilter = switch (uiProductTypeFilter) {
            case "Medicines" -> "Medicine";
            case "Dietary Supplements" -> "DietarySupplement";
            default -> null;
        };
        return reportsDAO.getProductsByCategory(dbFilter);
    }

    public List<ReportsDAO.SupplierProductStat> getProductsBySupplier(String uiProductTypeFilter) throws SQLException {
        List<ReportsDAO.SupplierProductStat> raw = reportsDAO.getProductsBySupplier();
        if ("Medicines".equals(uiProductTypeFilter)) {
            return raw.stream()
                    .map(s -> new ReportsDAO.SupplierProductStat(s.supplierId(), s.supplierName(), s.medicineCount(), 0,
                            s.medicineCount()))
                    .toList();
        }
        if ("Dietary Supplements".equals(uiProductTypeFilter)) {
            return raw.stream()
                    .map(s -> new ReportsDAO.SupplierProductStat(s.supplierId(), s.supplierName(), 0,
                            s.supplementCount(), s.supplementCount()))
                    .toList();
        }
        return raw;
    }

    public List<ReportsDAO.SuppliedProductItem> getProductsForSupplier(int supplierId) throws SQLException {
        return reportsDAO.getProductsForSupplier(supplierId);
    }

    public CustomerReportResult getNewCustomersOverTime(LocalDate from, LocalDate to, String grouping)
            throws SQLException {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Both From Date and To Date are required.");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("From Date cannot be later than To Date.");
        }
        List<ReportsDAO.CustomerPeriodStat> periods = reportsDAO.getNewCustomersOverTime(from, to, grouping);
        int total = periods.stream().mapToInt(ReportsDAO.CustomerPeriodStat::newCustomers).sum();
        return new CustomerReportResult(total, periods);
    }

    public SalesRevenueReportResult getSalesAndRevenueOverTime(LocalDate from, LocalDate to, String grouping)
            throws SQLException {
        return getSalesAndRevenueOverTime(from, to, grouping, null);
    }

    public SalesRevenueReportResult getSalesAndRevenueOverTime(LocalDate from, LocalDate to, String grouping,
            Integer staffId) throws SQLException {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Both From Date and To Date are required.");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("From Date cannot be later than To Date.");
        }
        var summary = reportsDAO.getSalesRevenueSummary(from, to, staffId);
        var periods = reportsDAO.getSalesAndRevenueOverTime(from, to, grouping, staffId);
        var shifts = reportsDAO.getRevenueByWorkShift(from, to, staffId);
        return new SalesRevenueReportResult(summary, periods, shifts);
    }
}
