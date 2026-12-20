package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CategoryDAO {

    public List<Category> findAll() throws SQLException {
        List<Category> list = new ArrayList<>();
        String sql = """
                SELECT c.category_id, c.category_name, c.product_type, c.description,
                       CONVERT(VARCHAR(10), c.created_at, 23) AS created_date,
                       (SELECT COUNT(*) FROM Medicine m WHERE m.category_id = c.category_id)
                       + (SELECT COUNT(*) FROM DietarySupplement d WHERE d.category_id = c.category_id) AS product_count
                FROM Category c
                ORDER BY c.category_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(
                        String.valueOf(rs.getInt("category_id")),
                        rs.getString("category_name"),
                        rs.getString("product_type"),
                        rs.getString("description") != null ? rs.getString("description") : "",
                        rs.getString("created_date"),
                        rs.getInt("product_count")
                ));
            }
        }
        return list;
    }

    public void insert(String name, String productType, String description) throws SQLException {
        String sql = "INSERT INTO Category (category_name, product_type, description) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, productType);
            ps.setString(3, description);
            ps.executeUpdate();
        }
    }

    public void update(int categoryId, String name, String productType, String description) throws SQLException {
        String sql = "UPDATE Category SET category_name = ?, product_type = ?, description = ?, updated_at = SYSDATETIME() WHERE category_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, productType);
            ps.setString(3, description);
            ps.setInt(4, categoryId);
            ps.executeUpdate();
        }
    }

    public void delete(int categoryId) throws SQLException {
        String sql = "DELETE FROM Category WHERE category_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            ps.executeUpdate();
        }
    }
}
