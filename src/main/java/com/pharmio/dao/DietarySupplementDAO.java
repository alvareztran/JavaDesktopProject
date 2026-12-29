package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.DietarySupplementItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC DAO for Dietary Supplement Management, synchronized with Category, Batch, and ImportDetail.
 */
public class DietarySupplementDAO {

    public List<DietarySupplementItem> findAll() throws SQLException {
        List<DietarySupplementItem> list = new ArrayList<>();
        String sql = """
                SELECT s.supplement_id, s.supplement_code, s.supplement_name, c.category_name,
                       s.brand, s.unit, s.selling_price, s.min_stock_level,
                       s.health_benefits, s.target_users, s.recommended_dosage, s.usage_warnings,
                       s.approval_status, s.status,
                       ISNULL(imp.latest_import_price, 0) AS latest_import_price,
                       COALESCE((SELECT SUM(b.quantity_in_stock) FROM Batch b WHERE b.supplement_id = s.supplement_id), 0) AS stock_qty
                FROM DietarySupplement s
                JOIN Category c ON s.category_id = c.category_id
                OUTER APPLY (
                    SELECT TOP 1 d.unit_price AS latest_import_price
                    FROM ImportDetail d
                    JOIN ImportReceipt r ON d.import_id = r.import_id
                    JOIN Batch b ON d.batch_id = b.batch_id
                    WHERE b.supplement_id = s.supplement_id
                    ORDER BY r.import_date DESC, d.import_detail_id DESC
                ) imp
                ORDER BY s.supplement_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new DietarySupplementItem(
                        String.valueOf(rs.getInt("supplement_id")),
                        rs.getString("supplement_code"),
                        rs.getString("supplement_name"),
                        rs.getString("category_name"),
                        rs.getString("brand"),
                        rs.getString("unit"),
                        rs.getDouble("latest_import_price"),
                        rs.getDouble("selling_price"),
                        rs.getInt("min_stock_level"),
                        rs.getInt("stock_qty"),
                        rs.getString("health_benefits"),
                        rs.getString("target_users"),
                        rs.getString("recommended_dosage"),
                        rs.getString("usage_warnings"),
                        rs.getString("approval_status"),
                        rs.getBoolean("status") ? "Active" : "Inactive"
                ));
            }
        }
        return list;
    }

    public void insert(int categoryId, String code, String name, String brand, String unit,
                       double sellingPrice, int minStockLevel, String healthBenefits,
                       String targetUsers, String recommendedDosage, String usageWarnings,
                       String approvalStatus) throws SQLException {
        String sql = """
                INSERT INTO DietarySupplement (
                    category_id, supplement_code, supplement_name, brand, unit,
                    selling_price, min_stock_level, health_benefits, target_users,
                    recommended_dosage, usage_warnings, approval_status, status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setString(2, code.trim());
            ps.setString(3, name.trim());
            ps.setString(4, emptyToNull(brand));
            ps.setString(5, unit.trim());
            ps.setDouble(6, sellingPrice);
            ps.setInt(7, minStockLevel);
            ps.setString(8, healthBenefits.trim());
            ps.setString(9, targetUsers.trim());
            ps.setString(10, recommendedDosage.trim());
            ps.setString(11, emptyToNull(usageWarnings));
            ps.setString(12, approvalStatus != null ? approvalStatus : "Pending");
            ps.executeUpdate();
        }
    }

    public void update(int supplementId, int categoryId, String code, String name, String brand, String unit,
                       double sellingPrice, int minStockLevel, String healthBenefits,
                       String targetUsers, String recommendedDosage, String usageWarnings,
                       String approvalStatus) throws SQLException {
        String sql = """
                UPDATE DietarySupplement
                SET category_id = ?, supplement_code = ?, supplement_name = ?, brand = ?, unit = ?,
                    selling_price = ?, min_stock_level = ?, health_benefits = ?, target_users = ?,
                    recommended_dosage = ?, usage_warnings = ?, approval_status = ?
                WHERE supplement_id = ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.setString(2, code.trim());
            ps.setString(3, name.trim());
            ps.setString(4, emptyToNull(brand));
            ps.setString(5, unit.trim());
            ps.setDouble(6, sellingPrice);
            ps.setInt(7, minStockLevel);
            ps.setString(8, healthBenefits.trim());
            ps.setString(9, targetUsers.trim());
            ps.setString(10, recommendedDosage.trim());
            ps.setString(11, emptyToNull(usageWarnings));
            ps.setString(12, approvalStatus != null ? approvalStatus : "Pending");
            ps.setInt(13, supplementId);
            ps.executeUpdate();
        }
    }

    public void updateSellingPrice(int supplementId, double sellingPrice) throws SQLException {
        String sql = "UPDATE DietarySupplement SET selling_price = ? WHERE supplement_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, sellingPrice);
            ps.setInt(2, supplementId);
            ps.executeUpdate();
        }
    }

    public void updateApprovalStatus(int supplementId, String approvalStatus) throws SQLException {
        String sql = "UPDATE DietarySupplement SET approval_status = ? WHERE supplement_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, approvalStatus);
            ps.setInt(2, supplementId);
            ps.executeUpdate();
        }
    }

    public void updateStatus(int supplementId, boolean active) throws SQLException {
        String sql = "UPDATE DietarySupplement SET status = ? WHERE supplement_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, supplementId);
            ps.executeUpdate();
        }
    }

    public boolean hasReferences(int supplementId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Batch WHERE supplement_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, supplementId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void delete(int supplementId) throws SQLException {
        String sql = "DELETE FROM DietarySupplement WHERE supplement_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, supplementId);
            ps.executeUpdate();
        }
    }

    private String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
