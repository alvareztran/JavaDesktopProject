package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    public List<Customer> findAll() throws SQLException {
        List<Customer> list = new ArrayList<>();
        String sql = """
                SELECT customer_id, full_name, gender,
                       CONVERT(VARCHAR(10), dob, 23) AS dob_str,
                       phone, address,
                       CONVERT(VARCHAR(10), created_at, 23) AS created_str
                FROM Customer
                ORDER BY customer_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Customer(
                        String.valueOf(rs.getInt("customer_id")),
                        rs.getString("full_name"),
                        rs.getString("gender") != null ? rs.getString("gender") : "",
                        rs.getString("dob_str") != null ? rs.getString("dob_str") : "",
                        rs.getString("phone"),
                        "",
                        rs.getString("address") != null ? rs.getString("address") : "",
                        rs.getString("created_str"),
                        List.of()
                ));
            }
        }
        return list;
    }

    public void insert(String fullName, String gender, String dob, String phone, String address) throws SQLException {
        insert(fullName, gender, dob, phone, address, null, null);
    }

    public void insert(String fullName, String gender, String dob, String phone, String address,
                       String allergies, String medicalHistory) throws SQLException {
        String sql = "INSERT INTO Customer (full_name, gender, dob, phone, address, allergies, medical_history) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, emptyToNull(gender));
            if (dob == null || dob.isBlank()) {
                ps.setNull(3, java.sql.Types.DATE);
            } else {
                ps.setDate(3, java.sql.Date.valueOf(dob.trim()));
            }
            ps.setString(4, phone);
            ps.setString(5, emptyToNull(address));
            ps.setString(6, emptyToNull(allergies));
            ps.setString(7, emptyToNull(medicalHistory));
            ps.executeUpdate();
        }
    }

    public void update(int customerId, String fullName, String gender, String dob, String phone, String address) throws SQLException {
        update(customerId, fullName, gender, dob, phone, address, null, null);
    }

    public void update(int customerId, String fullName, String gender, String dob, String phone, String address,
                       String allergies, String medicalHistory) throws SQLException {
        String sql = "UPDATE Customer SET full_name = ?, gender = ?, dob = ?, phone = ?, address = ?, allergies = ?, medical_history = ? WHERE customer_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, emptyToNull(gender));
            if (dob == null || dob.isBlank()) {
                ps.setNull(3, java.sql.Types.DATE);
            } else {
                ps.setDate(3, java.sql.Date.valueOf(dob.trim()));
            }
            ps.setString(4, phone);
            ps.setString(5, emptyToNull(address));
            ps.setString(6, emptyToNull(allergies));
            ps.setString(7, emptyToNull(medicalHistory));
            ps.setInt(8, customerId);
            ps.executeUpdate();
        }
    }

    public String[] findClinicalInfo(int customerId) throws SQLException {
        String sql = "SELECT allergies, medical_history FROM Customer WHERE customer_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[]{
                            rs.getString("allergies") != null ? rs.getString("allergies") : "",
                            rs.getString("medical_history") != null ? rs.getString("medical_history") : ""
                    };
                }
            }
        }
        return new String[]{"", ""};
    }

    public List<String> findPurchaseHistory(int customerId) throws SQLException {
        List<String> history = new ArrayList<>();
        String sql = """
                SELECT i.invoice_code,
                       CONVERT(VARCHAR(16), i.invoice_date, 120) AS inv_date,
                       i.total_amount,
                       i.status,
                       ISNULL(SUM(d.quantity), 0) AS total_items
                FROM Invoice i
                LEFT JOIN InvoiceDetail d ON i.invoice_id = d.invoice_id
                WHERE i.customer_id = ?
                GROUP BY i.invoice_id, i.invoice_code, i.invoice_date, i.total_amount, i.status
                ORDER BY i.invoice_date DESC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.add(String.format("%s | %s | %d items | %,.0f VND | %s",
                            rs.getString("invoice_code"),
                            rs.getString("inv_date"),
                            rs.getInt("total_items"),
                            rs.getDouble("total_amount"),
                            rs.getString("status")));
                }
            }
        }
        return history;
    }

    private String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    public boolean hasReferences(int customerId) throws SQLException {
        String sql = """
                SELECT
                    (SELECT COUNT(*) FROM Invoice WHERE customer_id = ?)
                    + (SELECT COUNT(*) FROM Prescription WHERE customer_id = ?) AS ref_cnt
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setInt(2, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("ref_cnt") > 0;
            }
        }
    }

    public void delete(int customerId) throws SQLException {
        String sql = "DELETE FROM Customer WHERE customer_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.executeUpdate();
        }
    }
}
