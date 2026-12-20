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
}
