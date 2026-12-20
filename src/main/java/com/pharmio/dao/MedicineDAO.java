package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.Medicine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MedicineDAO {

    public List<Medicine> findAll() throws SQLException {
        List<Medicine> list = new ArrayList<>();
        String sql = """
                SELECT m.medicine_id, m.medicine_code, m.medicine_name, c.category_name,
                       m.brand, m.active_ingredient, m.unit, m.selling_price,
                       m.min_stock_level, m.description, m.prescription_required, m.status
                FROM Medicine m
                JOIN Category c ON m.category_id = c.category_id
                ORDER BY m.medicine_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Medicine(
                        String.valueOf(rs.getInt("medicine_id")),
                        rs.getString("medicine_code"),
                        rs.getString("medicine_name"),
                        rs.getString("category_name"),
                        rs.getString("brand") != null ? rs.getString("brand") : "",
                        rs.getString("active_ingredient") != null ? rs.getString("active_ingredient") : "",
                        rs.getString("unit"),
                        0,
                        rs.getDouble("selling_price"),
                        rs.getInt("min_stock_level"),
                        rs.getString("description") != null ? rs.getString("description") : "",
                        rs.getBoolean("prescription_required"),
                        rs.getBoolean("status") ? "Active" : "Inactive"
                ));
            }
        }
        return list;
    }

    public void updateSellingPrice(int medicineId, double sellingPrice) throws SQLException {
        String sql = "UPDATE Medicine SET selling_price = ? WHERE medicine_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, sellingPrice);
            ps.setInt(2, medicineId);
            ps.executeUpdate();
        }
    }

    public void updateStatus(int medicineId, boolean active) throws SQLException {
        String sql = "UPDATE Medicine SET status = ? WHERE medicine_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, medicineId);
            ps.executeUpdate();
        }
    }
}
