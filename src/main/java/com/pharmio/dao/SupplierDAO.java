package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.Supplier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SupplierDAO {

    public List<Supplier> findAll() throws SQLException {
        List<Supplier> list = new ArrayList<>();
        String sql = """
                SELECT supplier_id, supplier_name, contact_person, phone, email, address, status
                FROM Supplier
                ORDER BY supplier_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Supplier(
                        String.valueOf(rs.getInt("supplier_id")),
                        rs.getString("supplier_name"),
                        rs.getString("contact_person") != null ? rs.getString("contact_person") : "",
                        rs.getString("phone"),
                        rs.getString("email") != null ? rs.getString("email") : "",
                        rs.getString("address") != null ? rs.getString("address") : "",
                        rs.getBoolean("status") ? "Active" : "Inactive",
                        List.of()
                ));
            }
        }
        return list;
    }

    public void updateStatus(int supplierId, boolean active) throws SQLException {
        String sql = "UPDATE Supplier SET status = ?, updated_at = SYSDATETIME() WHERE supplier_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, supplierId);
            ps.executeUpdate();
        }
    }
}
