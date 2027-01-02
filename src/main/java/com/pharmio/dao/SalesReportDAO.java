package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.sales.SalesReportSummary;
import com.pharmio.model.sales.SalesReportSummary.DailyStat;
import com.pharmio.model.sales.SalesReportSummary.TopProductStat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC DAO for Revenue & Order Statistics in the Pharmacist module.
 */
public class SalesReportDAO {

    public Integer resolveEmployeeId(String username) throws SQLException {
        if (username == null || username.isBlank()) return null;
        String sql = "SELECT employee_id FROM Account WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("employee_id") : null;
            }
        }
    }

    public SalesReportSummary loadReport(LocalDate fromDate, LocalDate toDate, String paymentMethodFilter) throws SQLException {
        return loadReport(fromDate, toDate, paymentMethodFilter, null);
    }

    public SalesReportSummary loadReport(
            LocalDate fromDate,
            LocalDate toDate,
            String paymentMethodFilter,
            Integer employeeId) throws SQLException {
        LocalDate from = fromDate != null ? fromDate : LocalDate.now().minusDays(30);
        LocalDate to = toDate != null ? toDate : LocalDate.now();
        boolean filterPayment = paymentMethodFilter != null && !paymentMethodFilter.isBlank() && !"ALL".equals(paymentMethodFilter);
        boolean filterEmployee = employeeId != null && employeeId > 0;
        String extraFilter = (filterPayment ? " AND i.payment_method = ?" : "")
                + (filterEmployee ? " AND i.employee_id = ?" : "");

        BigDecimal grossRevenue = BigDecimal.ZERO;
        BigDecimal totalRefunds = BigDecimal.ZERO;
        int totalOrders = 0;
        int rxOrders = 0;
        int returnedOrders = 0;

        Map<String, DailyAccum> dailyMap = new LinkedHashMap<>();
        Map<String, BigDecimal> paymentMap = new LinkedHashMap<>();
        List<TopProductStat> topProducts = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // 1. Order & gross revenue KPIs (per employee when employeeId is provided)
            String kpiSql = """
                    SELECT COUNT(*) AS total_orders,
                           ISNULL(SUM(i.total_amount), 0) AS gross_revenue,
                           ISNULL(SUM(CASE WHEN ip.invoice_id IS NOT NULL THEN 1 ELSE 0 END), 0) AS rx_orders,
                           ISNULL(SUM(CASE WHEN i.status IN ('PartiallyReturned', 'FullyReturned') THEN 1 ELSE 0 END), 0) AS returned_orders
                    FROM Invoice i
                    LEFT JOIN (SELECT DISTINCT invoice_id FROM InvoicePrescription) ip ON i.invoice_id = ip.invoice_id
                    WHERE CAST(i.invoice_date AS DATE) BETWEEN ? AND ?
                    """ + extraFilter;
            try (PreparedStatement ps = conn.prepareStatement(kpiSql)) {
                bindCommonParams(ps, from, to, filterPayment, paymentMethodFilter, filterEmployee, employeeId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalOrders = rs.getInt("total_orders");
                        grossRevenue = rs.getBigDecimal("gross_revenue");
                        rxOrders = rs.getInt("rx_orders");
                        returnedOrders = rs.getInt("returned_orders");
                    }
                }
            }

            // 2. Total refunds (non-rejected returns linked to the employee's invoices in period)
            String refundSql = """
                    SELECT ISNULL(SUM(r.refund_amount), 0) AS total_refunds
                    FROM ReturnReceipt r
                    JOIN Invoice i ON r.invoice_id = i.invoice_id
                    WHERE r.status <> 'Rejected'
                      AND CAST(r.return_date AS DATE) BETWEEN ? AND ?
                    """ + extraFilter;
            try (PreparedStatement ps = conn.prepareStatement(refundSql)) {
                bindCommonParams(ps, from, to, filterPayment, paymentMethodFilter, filterEmployee, employeeId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalRefunds = rs.getBigDecimal("total_refunds");
                    }
                }
            }

            // 3. Daily revenue & order count
            String dailySalesSql = """
                    SELECT CONVERT(VARCHAR(10), i.invoice_date, 23) AS day_str,
                           COUNT(*) AS order_cnt,
                           ISNULL(SUM(i.total_amount), 0) AS gross_rev
                    FROM Invoice i
                    WHERE CAST(i.invoice_date AS DATE) BETWEEN ? AND ?
                    """ + extraFilter + """
                    GROUP BY CONVERT(VARCHAR(10), i.invoice_date, 23)
                    ORDER BY day_str ASC
                    """;
            try (PreparedStatement ps = conn.prepareStatement(dailySalesSql)) {
                bindCommonParams(ps, from, to, filterPayment, paymentMethodFilter, filterEmployee, employeeId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String day = rs.getString("day_str");
                        DailyAccum acc = dailyMap.computeIfAbsent(day, k -> new DailyAccum());
                        acc.orders = rs.getInt("order_cnt");
                        acc.gross = rs.getBigDecimal("gross_rev");
                    }
                }
            }

            // 4. Daily refunds
            String dailyRefundSql = """
                    SELECT CONVERT(VARCHAR(10), r.return_date, 23) AS day_str,
                           ISNULL(SUM(r.refund_amount), 0) AS ref_amt
                    FROM ReturnReceipt r
                    JOIN Invoice i ON r.invoice_id = i.invoice_id
                    WHERE r.status <> 'Rejected'
                      AND CAST(r.return_date AS DATE) BETWEEN ? AND ?
                    """ + extraFilter + """
                    GROUP BY CONVERT(VARCHAR(10), r.return_date, 23)
                    ORDER BY day_str ASC
                    """;
            try (PreparedStatement ps = conn.prepareStatement(dailyRefundSql)) {
                bindCommonParams(ps, from, to, filterPayment, paymentMethodFilter, filterEmployee, employeeId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String day = rs.getString("day_str");
                        DailyAccum acc = dailyMap.computeIfAbsent(day, k -> new DailyAccum());
                        acc.refund = rs.getBigDecimal("ref_amt");
                    }
                }
            }

            // 5. Revenue by payment method
            String paySql = """
                    SELECT ISNULL(i.payment_method, N'Cash') AS pay_method,
                           ISNULL(SUM(i.total_amount), 0) AS rev
                    FROM Invoice i
                    WHERE CAST(i.invoice_date AS DATE) BETWEEN ? AND ?
                    """ + extraFilter + """
                    GROUP BY ISNULL(i.payment_method, N'Cash')
                    ORDER BY rev DESC
                    """;
            try (PreparedStatement ps = conn.prepareStatement(paySql)) {
                bindCommonParams(ps, from, to, filterPayment, paymentMethodFilter, filterEmployee, employeeId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        paymentMap.put(rs.getString("pay_method"), rs.getBigDecimal("rev"));
                    }
                }
            }

            // 6. Top selling products
            String topSql = """
                    SELECT TOP 10
                           COALESCE(m.medicine_code, ds.supplement_code) AS prod_code,
                           COALESCE(m.medicine_name, ds.supplement_name) AS prod_name,
                           COALESCE(m.unit, ds.unit) AS unit,
                           SUM(d.quantity) AS qty_sold,
                           SUM(d.line_total) AS prod_rev
                    FROM InvoiceDetail d
                    JOIN Invoice i ON d.invoice_id = i.invoice_id
                    JOIN Batch b ON d.batch_id = b.batch_id
                    LEFT JOIN Medicine m ON b.medicine_id = m.medicine_id
                    LEFT JOIN DietarySupplement ds ON b.supplement_id = ds.supplement_id
                    WHERE CAST(i.invoice_date AS DATE) BETWEEN ? AND ?
                    """ + extraFilter + """
                    GROUP BY COALESCE(m.medicine_code, ds.supplement_code),
                             COALESCE(m.medicine_name, ds.supplement_name),
                             COALESCE(m.unit, ds.unit)
                    ORDER BY prod_rev DESC, qty_sold DESC
                    """;
            try (PreparedStatement ps = conn.prepareStatement(topSql)) {
                bindCommonParams(ps, from, to, filterPayment, paymentMethodFilter, filterEmployee, employeeId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        topProducts.add(new TopProductStat(
                                rs.getString("prod_code"),
                                rs.getString("prod_name"),
                                rs.getString("unit"),
                                rs.getInt("qty_sold"),
                                rs.getBigDecimal("prod_rev")
                        ));
                    }
                }
            }
        }

        List<DailyStat> dailyStats = new ArrayList<>();
        dailyMap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> {
                    DailyAccum acc = e.getValue();
                    BigDecimal net = acc.gross.subtract(acc.refund);
                    dailyStats.add(new DailyStat(e.getKey(), acc.orders, acc.gross, acc.refund, net));
                });

        BigDecimal netRevenue = grossRevenue.subtract(totalRefunds);
        BigDecimal avgOrder = totalOrders > 0
                ? grossRevenue.divide(BigDecimal.valueOf(totalOrders), 0, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return new SalesReportSummary(
                grossRevenue,
                totalRefunds,
                netRevenue,
                totalOrders,
                rxOrders,
                returnedOrders,
                avgOrder,
                dailyStats,
                paymentMap,
                topProducts
        );
    }

    private void bindCommonParams(
            PreparedStatement ps,
            LocalDate from,
            LocalDate to,
            boolean filterPayment,
            String paymentMethodFilter,
            boolean filterEmployee,
            Integer employeeId) throws SQLException {
        int idx = 1;
        ps.setDate(idx++, Date.valueOf(from));
        ps.setDate(idx++, Date.valueOf(to));
        if (filterPayment) {
            ps.setString(idx++, paymentMethodFilter);
        }
        if (filterEmployee) {
            ps.setInt(idx, employeeId);
        }
    }

    private static class DailyAccum {
        int orders = 0;
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal refund = BigDecimal.ZERO;
    }
}
