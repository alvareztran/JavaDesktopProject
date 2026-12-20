package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.UserAccount;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AccountDAO {

    public Optional<UserAccount> authenticate(String username, String password) throws SQLException {
        String sql = """
                SELECT a.account_id, a.username, s.full_name, a.role, s.email, s.phone, a.status
                FROM Account a
                JOIN Staff s ON a.staff_id = s.staff_id
                WHERE a.username = ? AND a.password_hash = ? AND a.status = 1
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<UserAccount> findAll() throws SQLException {
        List<UserAccount> list = new ArrayList<>();
        String sql = """
                SELECT a.account_id, a.username, s.full_name, a.role, s.email, s.phone, a.status
                FROM Account a
                JOIN Staff s ON a.staff_id = s.staff_id
                ORDER BY a.account_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public void updateStatus(int accountId, boolean active) throws SQLException {
        String sql = "UPDATE Account SET status = ? WHERE account_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        }
    }

    private UserAccount mapRow(ResultSet rs) throws SQLException {
        return new UserAccount(
                String.valueOf(rs.getInt("account_id")),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getString("role"),
                rs.getString("email") != null ? rs.getString("email") : "",
                rs.getString("phone"),
                rs.getBoolean("status") ? "Active" : "Inactive"
        );
    }
}
