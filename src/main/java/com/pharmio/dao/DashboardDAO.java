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
}
