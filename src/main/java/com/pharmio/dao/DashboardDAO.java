package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class DashboardDAO {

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
}
