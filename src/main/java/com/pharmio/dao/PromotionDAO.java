package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.PromotionView;
import com.pharmio.model.entity.Promotion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC DAO for Promotional Campaigns (UC15).
 */
public class PromotionDAO {

    public List<PromotionView> findAll() throws SQLException {
        List<PromotionView> list = new ArrayList<>();
        String sql = """
                SELECT p.promotion_id, p.promotion_code, p.program_name, p.description,
                       p.discount_type, p.discount_value, p.max_discount_amount,
                       p.min_invoice_amount, p.start_date, p.end_date, p.status,
                       ISNULL(inv.usage_count, 0) AS usage_count
                FROM Promotion p
                LEFT JOIN (
                    SELECT promotion_id, COUNT(*) AS usage_count
                    FROM Invoice
                    WHERE promotion_id IS NOT NULL
                    GROUP BY promotion_id
                ) inv ON p.promotion_id = inv.promotion_id
                ORDER BY p.status DESC, p.start_date DESC, p.promotion_id DESC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Timestamp startTs = rs.getTimestamp("start_date");
                Timestamp endTs = rs.getTimestamp("end_date");
                list.add(new PromotionView(
                        rs.getInt("promotion_id"),
                        rs.getString("promotion_code"),
                        rs.getString("program_name"),
                        rs.getString("description"),
                        rs.getString("discount_type"),
                        rs.getBigDecimal("discount_value"),
                        rs.getBigDecimal("max_discount_amount"),
                        rs.getBigDecimal("min_invoice_amount"),
                        startTs != null ? startTs.toLocalDateTime() : null,
                        endTs != null ? endTs.toLocalDateTime() : null,
                        rs.getBoolean("status"),
                        rs.getInt("usage_count")
                ));
            }
        }
        return list;
    }

    public boolean existsByCode(String promotionCode, Integer excludePromotionId) throws SQLException {
        String sql = excludePromotionId == null
                ? "SELECT COUNT(*) FROM Promotion WHERE LOWER(promotion_code) = LOWER(?)"
                : "SELECT COUNT(*) FROM Promotion WHERE LOWER(promotion_code) = LOWER(?) AND promotion_id <> ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, promotionCode.trim());
            if (excludePromotionId != null) {
                ps.setInt(2, excludePromotionId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public int countInvoiceUsage(int promotionId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Invoice WHERE promotion_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, promotionId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public void insert(Promotion promo) throws SQLException {
        String sql = """
                INSERT INTO Promotion (
                    promotion_code, program_name, description, discount_type, discount_value,
                    max_discount_amount, min_invoice_amount, start_date, end_date, status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindPromotionParams(ps, promo);
            ps.executeUpdate();
        }
    }

    public void update(Promotion promo) throws SQLException {
        String sql = """
                UPDATE Promotion
                SET promotion_code = ?, program_name = ?, description = ?, discount_type = ?,
                    discount_value = ?, max_discount_amount = ?, min_invoice_amount = ?,
                    start_date = ?, end_date = ?, status = ?
                WHERE promotion_id = ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindPromotionParams(ps, promo);
            ps.setInt(11, promo.getPromotionId());
            ps.executeUpdate();
        }
    }

    public void updateStatus(int promotionId, boolean active) throws SQLException {
        String sql = "UPDATE Promotion SET status = ? WHERE promotion_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, promotionId);
            ps.executeUpdate();
        }
    }

    public void delete(int promotionId) throws SQLException {
        String sql = "DELETE FROM Promotion WHERE promotion_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, promotionId);
            ps.executeUpdate();
        }
    }

    private void bindPromotionParams(PreparedStatement ps, Promotion promo) throws SQLException {
        ps.setString(1, promo.getPromotionCode().trim().toUpperCase());
        ps.setString(2, promo.getProgramName().trim());
        if (promo.getDescription() == null || promo.getDescription().isBlank()) {
            ps.setNull(3, Types.NVARCHAR);
        } else {
            ps.setString(3, promo.getDescription().trim());
        }
        ps.setString(4, promo.getDiscountType());
        ps.setBigDecimal(5, promo.getDiscountValue());
        if ("Percentage".equals(promo.getDiscountType()) && promo.getMaxDiscountAmount() != null) {
            ps.setBigDecimal(6, promo.getMaxDiscountAmount());
        } else {
            ps.setNull(6, Types.DECIMAL);
        }
        ps.setBigDecimal(7, promo.getMinInvoiceAmount());
        ps.setTimestamp(8, Timestamp.valueOf(promo.getStartDate()));
        ps.setTimestamp(9, Timestamp.valueOf(promo.getEndDate()));
        ps.setBoolean(10, promo.isStatus());
    }
}
