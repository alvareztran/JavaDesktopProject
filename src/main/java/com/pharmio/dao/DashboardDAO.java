package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DashboardDAO {

    public record DailyOverview(String dayLabel, double revenue, int invoiceCount) {}
    public record InventoryAlert(String alertType, String productName, String detail, String severity) {}
    public record RecentActivity(String description, String actorName, String timestamp) {}

    public int countTable(String tableName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public Map<String, Integer> getMedicinesByCategory() throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = """
                SELECT c.category_name, COUNT(m.medicine_id) AS cnt
                FROM Category c
                LEFT JOIN Medicine m ON c.category_id = m.category_id
                GROUP BY c.category_name
                ORDER BY cnt DESC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("category_name"), rs.getInt("cnt"));
            }
        }
        return map;
    }

    public Map<String, Integer> getAccountsByRole() throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = "SELECT role, COUNT(*) AS cnt FROM Account GROUP BY role";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("role"), rs.getInt("cnt"));
            }
        }
        return map;
    }

    public int[] getActiveInactiveProducts() throws SQLException {
        String sql = """
                SELECT
                    (SELECT COUNT(*) FROM Medicine WHERE status = 1) + (SELECT COUNT(*) FROM DietarySupplement WHERE status = 1) AS active_cnt,
                    (SELECT COUNT(*) FROM Medicine WHERE status = 0) + (SELECT COUNT(*) FROM DietarySupplement WHERE status = 0) AS inactive_cnt
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new int[]{rs.getInt("active_cnt"), rs.getInt("inactive_cnt")};
            }
        }
        return new int[]{0, 0};
    }

    public Map<String, Integer> getProductsBySupplier() throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = """
                SELECT s.supplier_name, COALESCE(SUM(id.quantity_imported), 0) AS cnt
                FROM Supplier s
                LEFT JOIN ImportReceipt ir ON s.supplier_id = ir.supplier_id
                LEFT JOIN ImportDetail id ON ir.import_id = id.import_id
                GROUP BY s.supplier_name
                ORDER BY cnt DESC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("supplier_name"), rs.getInt("cnt"));
            }
        }
        return map;
    }

    public Map<String, Integer> getCustomerRegistrationsByMonth() throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = """
                SELECT FORMAT(created_at, 'yyyy-MM') AS reg_month, COUNT(*) AS cnt
                FROM Customer
                GROUP BY FORMAT(created_at, 'yyyy-MM')
                ORDER BY reg_month
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("reg_month"), rs.getInt("cnt"));
            }
        }
        return map;
    }

    public int getTodayInvoiceCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM Invoice WHERE CAST(invoice_date AS DATE) = CAST(SYSDATETIME() AS DATE)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public double getTodayRevenue() throws SQLException {
        String sql = """
                SELECT
                    COALESCE((SELECT SUM(total_amount) FROM Invoice WHERE CAST(invoice_date AS DATE) = CAST(SYSDATETIME() AS DATE)), 0)
                    - COALESCE((SELECT SUM(refund_amount) FROM ReturnReceipt WHERE status <> 'Rejected' AND CAST(return_date AS DATE) = CAST(SYSDATETIME() AS DATE)), 0)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    public int getLowStockProductCount() throws SQLException {
        String sql = """
                SELECT (
                    SELECT COUNT(*) FROM Medicine m
                    WHERE m.status = 1 AND m.min_stock_level > 0
                      AND COALESCE((SELECT SUM(b.quantity_in_stock) FROM Batch b WHERE b.medicine_id = m.medicine_id), 0) < m.min_stock_level
                ) + (
                    SELECT COUNT(*) FROM DietarySupplement d
                    WHERE d.status = 1 AND d.min_stock_level > 0
                      AND COALESCE((SELECT SUM(b.quantity_in_stock) FROM Batch b WHERE b.supplement_id = d.supplement_id), 0) < d.min_stock_level
                ) AS low_cnt
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt("low_cnt") : 0;
        }
    }

    public List<DailyOverview> getLast7DaysOverview() throws SQLException {
        List<DailyOverview> list = new ArrayList<>();
        String sql = """
                SELECT CONVERT(VARCHAR(5), invoice_date, 101) AS day_lbl,
                       COALESCE(SUM(total_amount), 0) AS rev,
                       COUNT(*) AS inv_cnt,
                       CAST(invoice_date AS DATE) AS dt
                FROM Invoice
                WHERE invoice_date >= DATEADD(DAY, -6, CAST(SYSDATETIME() AS DATE))
                GROUP BY CAST(invoice_date AS DATE), CONVERT(VARCHAR(5), invoice_date, 101)
                ORDER BY dt ASC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new DailyOverview(rs.getString("day_lbl"), rs.getDouble("rev"), rs.getInt("inv_cnt")));
            }
        }
        return list;
    }

    public List<InventoryAlert> getInventoryAlerts() throws SQLException {
        List<InventoryAlert> alerts = new ArrayList<>();
        String lowStockSql = """
                SELECT m.medicine_name AS prod_name,
                       COALESCE(SUM(b.quantity_in_stock), 0) AS qty,
                       m.min_stock_level AS min_lvl
                FROM Medicine m
                LEFT JOIN Batch b ON m.medicine_id = b.medicine_id
                WHERE m.status = 1 AND m.min_stock_level > 0
                GROUP BY m.medicine_id, m.medicine_name, m.min_stock_level
                HAVING COALESCE(SUM(b.quantity_in_stock), 0) < m.min_stock_level
                """;
        String expirySql = """
                SELECT TOP 8
                       COALESCE(m.medicine_name, d.supplement_name) AS prod_name,
                       b.batch_number,
                       CONVERT(VARCHAR(10), b.expiry_date, 23) AS exp_date,
                       b.quantity_in_stock,
                       CASE WHEN b.expiry_date < CAST(SYSDATETIME() AS DATE) OR b.batch_status = 'Expired'
                            THEN 'Expired' ELSE 'Near Expiry' END AS alert_type
                FROM Batch b
                LEFT JOIN Medicine m ON b.medicine_id = m.medicine_id
                LEFT JOIN DietarySupplement d ON b.supplement_id = d.supplement_id
                WHERE b.quantity_in_stock > 0
                  AND (b.batch_status IN ('Expired', 'NearExpiry')
                       OR b.expiry_date <= DATEADD(DAY, 30, CAST(SYSDATETIME() AS DATE)))
                ORDER BY b.expiry_date ASC
                """;
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(lowStockSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    alerts.add(new InventoryAlert(
                            "Low Stock",
                            rs.getString("prod_name"),
                            "Stock: " + rs.getInt("qty") + " (Min: " + rs.getInt("min_lvl") + ")",
                            "WARNING"));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(expirySql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String type = rs.getString("alert_type");
                    alerts.add(new InventoryAlert(
                            type,
                            rs.getString("prod_name"),
                            "Batch " + rs.getString("batch_number") + " â€¢ Exp: " + rs.getString("exp_date"),
                            "Expired".equals(type) ? "DANGER" : "WARNING"));
                }
            }
        }
        return alerts;
    }

    public List<RecentActivity> getRecentActivities() throws SQLException {
        List<RecentActivity> list = new ArrayList<>();
        String sql = """
                SELECT TOP 8 desc_text, actor_name, CONVERT(VARCHAR(16), act_time, 120) AS time_str
                FROM (
                    SELECT 'Invoice ' + i.invoice_code + ' (' + CAST(CAST(i.total_amount AS BIGINT) AS VARCHAR) + ' d)' AS desc_text,
                           s.full_name AS actor_name,
                           i.invoice_date AS act_time
                    FROM Invoice i
                    JOIN Employees s ON i.employee_id = s.employee_id
                    UNION ALL
                    SELECT 'Return ' + r.return_code + ' (' + r.status + ', -' + CAST(CAST(r.refund_amount AS BIGINT) AS VARCHAR) + ' d)' AS desc_text,
                           s.full_name AS actor_name,
                           r.return_date AS act_time
                    FROM ReturnReceipt r
                    JOIN Employees s ON r.employee_id = s.employee_id
                    UNION ALL
                    SELECT 'Import Receipt ' + ir.import_code + ' (' + ir.status + ')' AS desc_text,
                           s.full_name AS actor_name,
                           ir.import_date AS act_time
                    FROM ImportReceipt ir
                    JOIN Employees s ON ir.employee_id = s.employee_id
                    UNION ALL
                    SELECT 'Account created: ' + a.username + ' (' + a.role + ')' AS desc_text,
                           s.full_name AS actor_name,
                           a.created_at AS act_time
                    FROM Account a
                    JOIN Employees s ON a.employee_id = s.employee_id
                ) AS combined
                ORDER BY act_time DESC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new RecentActivity(
                        rs.getString("desc_text"),
                        rs.getString("actor_name"),
                        rs.getString("time_str")));
            }
        }
        return list;
    }
}
