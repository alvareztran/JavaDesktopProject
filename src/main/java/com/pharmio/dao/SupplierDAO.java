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

    public void insert(String name, String contactPerson, String phone, String email, String address, boolean active) throws SQLException {
        String sql = "INSERT INTO Supplier (supplier_name, contact_person, phone, email, address, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, contactPerson);
            ps.setString(3, phone);
            ps.setString(4, email);
            ps.setString(5, address);
            ps.setBoolean(6, active);
            ps.executeUpdate();
        }
    }

    public void update(int supplierId, String name, String contactPerson, String phone, String email, String address, boolean active) throws SQLException {
        String sql = "UPDATE Supplier SET supplier_name = ?, contact_person = ?, phone = ?, email = ?, address = ?, status = ?, updated_at = SYSDATETIME() WHERE supplier_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, contactPerson);
            ps.setString(3, phone);
            ps.setString(4, email);
            ps.setString(5, address);
            ps.setBoolean(6, active);
            ps.setInt(7, supplierId);
            ps.executeUpdate();
        }
    }

    public boolean hasImportReceipts(int supplierId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM ImportReceipt WHERE supplier_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public List<String> findSuppliedProducts(int supplierId) throws SQLException {
        List<String> products = new ArrayList<>();
        String sql = """
                SELECT DISTINCT
                       COALESCE(m.medicine_name, ds.supplement_name) AS product_name,
                       SUM(d.quantity_imported) AS total_imported
                FROM ImportReceipt r
                JOIN ImportDetail d ON r.import_id = d.import_id
                JOIN Batch b ON d.batch_id = b.batch_id
                LEFT JOIN Medicine m ON b.medicine_id = m.medicine_id
                LEFT JOIN DietarySupplement ds ON b.supplement_id = ds.supplement_id
                WHERE r.supplier_id = ?
                GROUP BY COALESCE(m.medicine_name, ds.supplement_name)
                ORDER BY product_name
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(rs.getString("product_name") + " (" + rs.getInt("total_imported") + " units)");
                }
            }
        }
        return products;
    }

    public void delete(int supplierId) throws SQLException {
        String sql = "DELETE FROM Supplier WHERE supplier_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            ps.executeUpdate();
        }
    }
}
