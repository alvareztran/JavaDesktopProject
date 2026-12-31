package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for the 3 Statistics & Reports pages.
 */
public class ReportsDAO {

    public record CategoryProductStat(String categoryName, String productType, int medicineCount, int supplementCount, int totalCount) {}
    public record SupplierProductStat(int supplierId, String supplierName, int medicineCount, int supplementCount, int totalCount) {}
    public record SuppliedProductItem(String productName, String productType) {}
    public record CustomerPeriodStat(String periodLabel, int newCustomers) {}
    public record ShiftRevenueStat(String workDate, String shiftName, String shiftTime, String staffName,
                                   int orderCount, double subtotal, double discountAmount, double totalRevenue) {}
    public record SalesRevenueSummary(int totalOrders, double totalRevenue, double totalDiscount, double avgOrderValue) {}
    public record SalesRevenuePeriodStat(String periodLabel, int orderCount, double subtotal, double discountAmount, double totalRevenue) {}

    public List<CategoryProductStat> getProductsByCategory(String dbProductTypeFilter) throws SQLException {
        List<CategoryProductStat> list = new ArrayList<>();
        String sql = """
                SELECT c.category_name,
                       c.product_type,
                       (SELECT COUNT(*) FROM Medicine m WHERE m.category_id = c.category_id) AS med_cnt,
                       (SELECT COUNT(*) FROM DietarySupplement d WHERE d.category_id = c.category_id) AS sup_cnt
                FROM Category c
                WHERE (? IS NULL OR c.product_type = ?)
                ORDER BY c.product_type, (
                    (SELECT COUNT(*) FROM Medicine m WHERE m.category_id = c.category_id)
                    + (SELECT COUNT(*) FROM DietarySupplement d WHERE d.category_id = c.category_id)
                ) DESC, c.category_name
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dbProductTypeFilter);
            ps.setString(2, dbProductTypeFilter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int med = rs.getInt("med_cnt");
                    int sup = rs.getInt("sup_cnt");
                    list.add(new CategoryProductStat(
                            rs.getString("category_name"),
                            rs.getString("product_type"),
                            med,
                            sup,
                            med + sup));
                }
            }
        }
        return list;
    }

    public List<SupplierProductStat> getProductsBySupplier() throws SQLException {
        List<SupplierProductStat> list = new ArrayList<>();
        String sql = """
                SELECT s.supplier_id,
                       s.supplier_name,
                       COUNT(DISTINCT b.medicine_id) AS med_cnt,
                       COUNT(DISTINCT b.supplement_id) AS sup_cnt
                FROM Supplier s
                LEFT JOIN ImportReceipt ir ON s.supplier_id = ir.supplier_id
                LEFT JOIN ImportDetail id ON ir.import_id = id.import_id
                LEFT JOIN Batch b ON id.batch_id = b.batch_id
                GROUP BY s.supplier_id, s.supplier_name
                ORDER BY (COUNT(DISTINCT b.medicine_id) + COUNT(DISTINCT b.supplement_id)) DESC, s.supplier_name
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int med = rs.getInt("med_cnt");
                int sup = rs.getInt("sup_cnt");
                list.add(new SupplierProductStat(
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        med,
                        sup,
                        med + sup));
            }
        }
        return list;
    }

    public List<SuppliedProductItem> getProductsForSupplier(int supplierId) throws SQLException {
        List<SuppliedProductItem> list = new ArrayList<>();
        String sql = """
                SELECT DISTINCT
                       COALESCE(m.medicine_name, d.supplement_name) AS product_name,
                       CASE WHEN b.medicine_id IS NOT NULL THEN 'Medicine' ELSE 'DietarySupplement' END AS product_type
                FROM ImportReceipt ir
                JOIN ImportDetail id ON ir.import_id = id.import_id
                JOIN Batch b ON id.batch_id = b.batch_id
                LEFT JOIN Medicine m ON b.medicine_id = m.medicine_id
                LEFT JOIN DietarySupplement d ON b.supplement_id = d.supplement_id
                WHERE ir.supplier_id = ?
                ORDER BY product_type, product_name
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new SuppliedProductItem(rs.getString("product_name"), rs.getString("product_type")));
                }
            }
        }
        return list;
    }

    public List<CustomerPeriodStat> getNewCustomersOverTime(LocalDate from, LocalDate to, String grouping) throws SQLException {
        String groupExpr = switch (grouping) {
            case "Daily" -> "CONVERT(VARCHAR(10), created_at, 23)";
            case "Weekly" -> "CAST(YEAR(created_at) AS VARCHAR(4)) + '-W' + RIGHT('0' + CAST(DATEPART(ISO_WEEK, created_at) AS VARCHAR(2)), 2)";
            case "Yearly" -> "CAST(YEAR(created_at) AS VARCHAR(4))";
            default -> "FORMAT(created_at, 'yyyy-MM')";
        };
        String sql = "SELECT " + groupExpr + " AS period_label, COUNT(*) AS cnt "
                + "FROM Customer "
                + "WHERE CAST(created_at AS DATE) BETWEEN ? AND ? "
                + "GROUP BY " + groupExpr + " "
                + "ORDER BY period_label ASC";
        List<CustomerPeriodStat> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, from.toString());
            ps.setString(2, to.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new CustomerPeriodStat(rs.getString("period_label"), rs.getInt("cnt")));
                }
            }
        }
        return list;
    }

    public SalesRevenueSummary getSalesRevenueSummary(LocalDate from, LocalDate to) throws SQLException {
        return getSalesRevenueSummary(from, to, null);
    }

    public SalesRevenueSummary getSalesRevenueSummary(LocalDate from, LocalDate to, Integer staffId) throws SQLException {
        String sql = """
                SELECT COUNT(*) AS total_orders,
                       COALESCE(SUM(i.total_amount), 0) AS total_rev,
                       COALESCE(SUM(i.discount_amount), 0) AS total_disc,
                       COALESCE(AVG(i.total_amount), 0) AS avg_val
                FROM Invoice i
                LEFT JOIN WorkSchedule ws ON ws.schedule_id = i.schedule_id
                WHERE CAST(i.invoice_date AS DATE) BETWEEN ? AND ?
                  AND (? IS NULL OR ws.employee_id = ?)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, from.toString());
            ps.setString(2, to.toString());
            setStaffFilter(ps, 3, staffId);
            setStaffFilter(ps, 4, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new SalesRevenueSummary(
                            rs.getInt("total_orders"),
                            rs.getDouble("total_rev"),
                            rs.getDouble("total_disc"),
                            rs.getDouble("avg_val"));
                }
            }
        }
        return new SalesRevenueSummary(0, 0, 0, 0);
    }

    public List<SalesRevenuePeriodStat> getSalesAndRevenueOverTime(LocalDate from, LocalDate to, String grouping) throws SQLException {
        return getSalesAndRevenueOverTime(from, to, grouping, null);
    }

    public List<SalesRevenuePeriodStat> getSalesAndRevenueOverTime(LocalDate from, LocalDate to, String grouping, Integer staffId) throws SQLException {
        String groupExpr = switch (grouping) {
            case "Daily" -> "CONVERT(VARCHAR(10), invoice_date, 23)";
            case "Weekly" -> "CAST(YEAR(invoice_date) AS VARCHAR(4)) + '-W' + RIGHT('0' + CAST(DATEPART(ISO_WEEK, invoice_date) AS VARCHAR(2)), 2)";
            case "Yearly" -> "CAST(YEAR(invoice_date) AS VARCHAR(4))";
            default -> "FORMAT(invoice_date, 'yyyy-MM')";
        };
        String sql = "SELECT " + groupExpr + " AS period_label, "
                + "COUNT(*) AS order_cnt, "
                + "COALESCE(SUM(subtotal), 0) AS sub_amt, "
                + "COALESCE(SUM(discount_amount), 0) AS disc_amt, "
                + "COALESCE(SUM(total_amount), 0) AS rev_amt "
                + "FROM Invoice i LEFT JOIN WorkSchedule ws ON ws.schedule_id = i.schedule_id "
                + "WHERE CAST(i.invoice_date AS DATE) BETWEEN ? AND ? "
                + "AND (? IS NULL OR ws.employee_id = ?) "
                + "GROUP BY " + groupExpr + " "
                + "ORDER BY period_label ASC";
        List<SalesRevenuePeriodStat> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, from.toString());
            ps.setString(2, to.toString());
            setStaffFilter(ps, 3, staffId);
            setStaffFilter(ps, 4, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new SalesRevenuePeriodStat(
                            rs.getString("period_label"),
                            rs.getInt("order_cnt"),
                            rs.getDouble("sub_amt"),
                            rs.getDouble("disc_amt"),
                            rs.getDouble("rev_amt")));
                }
            }
        }
        return list;
    }

    public List<ShiftRevenueStat> getRevenueByWorkShift(LocalDate from, LocalDate to) throws SQLException {
        return getRevenueByWorkShift(from, to, null);
    }

    public List<ShiftRevenueStat> getRevenueByWorkShift(LocalDate from, LocalDate to, Integer staffId) throws SQLException {
        String sql = """
                SELECT ws.work_date,
                       s.shift_name,
                       CONVERT(VARCHAR(5), s.start_time, 108) + ' - ' + CONVERT(VARCHAR(5), s.end_time, 108) AS shift_time,
                       st.full_name,
                       COUNT(*) AS order_cnt,
                       SUM(i.subtotal) AS sub_amt,
                       SUM(i.discount_amount) AS disc_amt,
                       SUM(i.total_amount) AS rev_amt
                FROM Invoice i
                JOIN WorkSchedule ws ON ws.schedule_id = i.schedule_id
                JOIN WorkShift s ON s.shift_id = ws.shift_id
                JOIN Employee st ON st.employee_id = ws.employee_id
                WHERE CAST(i.invoice_date AS DATE) BETWEEN ? AND ?
                  AND (? IS NULL OR ws.employee_id = ?)
                GROUP BY ws.work_date, s.shift_id, s.shift_name, s.start_time, s.end_time, st.employee_id, st.full_name
                ORDER BY ws.work_date DESC, s.start_time, st.full_name
                """;
        List<ShiftRevenueStat> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, from.toString());
            ps.setString(2, to.toString());
            setStaffFilter(ps, 3, staffId);
            setStaffFilter(ps, 4, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ShiftRevenueStat(
                            rs.getString("work_date"),
                            rs.getString("shift_name"),
                            rs.getString("shift_time"),
                            rs.getString("full_name"),
                            rs.getInt("order_cnt"),
                            rs.getDouble("sub_amt"),
                            rs.getDouble("disc_amt"),
                            rs.getDouble("rev_amt")));
                }
            }
        }
        return list;
    }

    private void setStaffFilter(PreparedStatement ps, int index, Integer staffId) throws SQLException {
        if (staffId == null) ps.setNull(index, Types.INTEGER);
        else ps.setInt(index, staffId);
    }
}
