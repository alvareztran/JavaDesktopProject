package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.UserAccount;
import org.mindrot.jbcrypt.BCrypt;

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
                SELECT a.account_id, a.username, a.password_hash, s.full_name, a.role, s.email, s.phone, a.status
                FROM Account a
                JOIN Employees s ON a.employee_id = s.employee_id
                WHERE a.username = ? AND a.status = 1
                """;
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    boolean matches = storedHash != null && (storedHash.startsWith("$2")
                            ? BCrypt.checkpw(password, storedHash)
                            : password.equals(storedHash));
                    if (matches) {
                        return Optional.of(mapRow(rs));
                    }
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
                JOIN Employees s ON a.employee_id = s.employee_id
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

    public void insert(int staffId, String username, String password, String role, boolean active) throws SQLException {
        String sql = "INSERT INTO Account (employee_id, username, password_hash, role, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, staffId);
            ps.setString(2, username);
            ps.setString(3, BCrypt.hashpw(password, BCrypt.gensalt()));
            ps.setString(4, role);
            ps.setBoolean(5, active);
            ps.executeUpdate();
        }
    }

    public void update(int accountId, String role, boolean active) throws SQLException {
        String sql = "UPDATE Account SET role = ?, status = ? WHERE account_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            ps.setBoolean(2, active);
            ps.setInt(3, accountId);
            ps.executeUpdate();
        }
    }

    public void resetPassword(int accountId, String newPassword) throws SQLException {
        String sql = "UPDATE Account SET password_hash = ? WHERE account_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, BCrypt.hashpw(newPassword, BCrypt.gensalt()));
            ps.setInt(2, accountId);
            ps.executeUpdate();
        }
    }

    public Optional<Integer> findStaffIdByUsername(String username) throws SQLException {
        String sql = "SELECT employee_id FROM Account WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getInt("employee_id"));
                }
            }
        }
        return Optional.empty();
    }

    private UserAccount mapRow(ResultSet rs) throws SQLException {
        return new UserAccount(
                String.valueOf(rs.getInt("account_id")),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getString("role"),
                rs.getString("email") != null ? rs.getString("email") : "",
                rs.getString("phone"),
                rs.getBoolean("status") ? "Active" : "Inactive");
    }
}
