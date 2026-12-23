package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Managers can only work with Pharmacist and WarehouseStaff accounts. */
public class EmployeeDAO {

    public static final List<String> ROLES = List.of("Pharmacist", "WarehouseStaff");

    public record Employee(int accountId, int staffId, String code, String username, String fullName,
            String role, String gender, LocalDate dob, String phone, String email, String address,
            LocalDate dateHired, boolean active) { }

    public List<Employee> findAll() throws SQLException {
        List<Employee> list = new ArrayList<>();
        String sql = """
                SELECT a.account_id, s.staff_id, s.staff_code, a.username, s.full_name, a.role, s.gender,
                       s.dob, s.phone, s.email, s.address, s.date_hired,
                       CASE WHEN a.status = 1 AND s.status = 1 THEN 1 ELSE 0 END
                FROM Account a JOIN Staff s ON s.staff_id = a.staff_id
                WHERE a.role IN ('Pharmacist', 'WarehouseStaff')
                ORDER BY s.staff_code""";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet r = ps.executeQuery()) {
            while (r.next()) {
                list.add(new Employee(r.getInt(1), r.getInt(2), r.getString(3), r.getString(4), r.getString(5),
                        r.getString(6), r.getString(7), r.getObject(8, LocalDate.class), r.getString(9),
                        r.getString(10), r.getString(11), r.getObject(12, LocalDate.class), r.getBoolean(13)));
            }
        }
        return list;
    }

    public void create(Employee e, String password) throws SQLException {
        requireRole(e.role());
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                String code;
                try (PreparedStatement ps = c.prepareStatement("""
                             SELECT ISNULL(MAX(TRY_CAST(SUBSTRING(staff_code, 5, 10) AS INT)), 0) + 1
                             FROM Staff WITH (UPDLOCK, HOLDLOCK) WHERE staff_code LIKE 'STF-%'""");
                     ResultSet r = ps.executeQuery()) {
                    r.next();
                    code = String.format("STF-%03d", r.getInt(1));
                }
                int staffId;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO Staff (staff_code, full_name, gender, dob, phone, email, address, job_title, date_hired) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                    Object[] v = {code, e.fullName(), e.gender(), e.dob(), e.phone(), e.email(), e.address(),
                            jobTitle(e.role()), e.dateHired()};
                    for (int i = 0; i < v.length; i++) {
                        if (v[i] == null) ps.setNull(i + 1, java.sql.Types.NVARCHAR);
                        else ps.setObject(i + 1, v[i]);
                    }
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        staffId = keys.getInt(1);
                    }
                }
                run(c, "INSERT INTO Account (staff_id, username, password_hash, role) VALUES (?, ?, ?, ?)",
                        staffId, e.username(), BCrypt.hashpw(password, BCrypt.gensalt()), e.role());
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void update(Employee e) throws SQLException {
        requireRole(e.role());
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (isShared(c, e.staffId())) {
                    throw new SQLException("This account shares a profile with an Admin or Manager. "
                            + "Its details cannot be edited here.");
                }
                if (run(c, "UPDATE Account SET role = ? WHERE account_id = ? AND role IN ('Pharmacist', 'WarehouseStaff')",
                        e.role(), e.accountId()) == 0) {
                    throw new SQLException("You are not allowed to edit this account.");
                }
                run(c, "UPDATE Staff SET full_name = ?, gender = ?, dob = ?, phone = ?, email = ?, address = ?, "
                        + "job_title = ?, date_hired = ? WHERE staff_id = ?", e.fullName(), e.gender(), e.dob(),
                        e.phone(), e.email(), e.address(), jobTitle(e.role()), e.dateHired(), e.staffId());
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void setActive(Employee e, boolean active) throws SQLException {
        requireRole(e.role());
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                run(c, "UPDATE Account SET status = ? WHERE account_id = ?", active, e.accountId());
                if (!isShared(c, e.staffId())) {
                    run(c, "UPDATE Staff SET status = ? WHERE staff_id = ?", active, e.staffId());
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void resetPassword(Employee e, String password) throws SQLException {
        requireRole(e.role());
        try (Connection c = DatabaseConnection.getConnection()) {
            run(c, "UPDATE Account SET password_hash = ? WHERE account_id = ? AND role IN ('Pharmacist', 'WarehouseStaff')",
                    BCrypt.hashpw(password, BCrypt.gensalt()), e.accountId());
        }
    }

    private boolean isShared(Connection c, int staffId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM Account WHERE staff_id = ? AND role IN ('Admin', 'Manager')")) {
            ps.setInt(1, staffId);
            try (ResultSet r = ps.executeQuery()) {
                return r.next();
            }
        }
    }

    private static String jobTitle(String role) {
        return "Pharmacist".equals(role) ? "Pharmacist" : "Warehouse Staff";
    }

    private static void requireRole(String role) throws SQLException {
        if (!ROLES.contains(role)) throw new SQLException("Only Pharmacist and Warehouse Staff accounts can be managed.");
    }

    private int run(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) if (args[i] == null) ps.setNull(i + 1, java.sql.Types.NVARCHAR);
                else ps.setObject(i + 1, args[i]);
            return ps.executeUpdate();
        }
    }
}
