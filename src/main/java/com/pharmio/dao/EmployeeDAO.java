package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** SQL for Pharmacist and WarehouseStaff accounts; business rules are in EmployeeService. */
public class EmployeeDAO {

    public record Employee(int accountId, int staffId, String code, String username, String fullName,
            String role, String gender, LocalDate dob, String phone, String email, String address,
            LocalDate dateHired, boolean active) { }

    public List<Employee> findAll() throws SQLException {
        List<Employee> list = new ArrayList<>();
        String sql = """
                SELECT COALESCE(a.account_id, 0), s.employee_id, s.employee_code, COALESCE(a.username, ''), s.full_name,
                       COALESCE(a.role, s.job_title), s.gender, s.dob, s.phone, s.email, s.address, s.date_hired,
                       CASE WHEN s.status = 1 AND (a.account_id IS NULL OR a.status = 1) THEN 1 ELSE 0 END
                FROM Employees s LEFT JOIN Account a ON s.employee_id = a.employee_id
                ORDER BY s.employee_code""";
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

    public void create(Employee e, String passwordHash, String jobTitle) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                String code;
                try (PreparedStatement ps = c.prepareStatement("""
                             SELECT ISNULL(MAX(TRY_CAST(SUBSTRING(employee_code, 5, 10) AS INT)), 0) + 1
                             FROM Employees WITH (UPDLOCK, HOLDLOCK) WHERE employee_code LIKE 'STF-%'""");
                     ResultSet r = ps.executeQuery()) {
                    r.next();
                    code = String.format("STF-%03d", r.getInt(1));
                }
                int staffId;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO Employees (employee_code, full_name, gender, dob, phone, email, address, job_title, date_hired) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                    Object[] v = {code, e.fullName(), e.gender(), e.dob(), e.phone(), e.email(), e.address(),
                            jobTitle, e.dateHired()};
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
                run(c, "INSERT INTO Account (employee_id, username, password_hash, role) VALUES (?, ?, ?, ?)",
                        staffId, e.username(), passwordHash, e.role());
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void update(Employee e, String jobTitle) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (isShared(c, e.staffId())) {
                    throw new SQLException("This account shares a profile with an Admin or Manager. "
                            + "Its details cannot be edited here.");
                }
                if (run(c, "UPDATE Account SET role = ? WHERE account_id = ?",
                        e.role(), e.accountId()) == 0) {
                    throw new SQLException("You are not allowed to edit this account.");
                }
                run(c, "UPDATE Employees SET full_name = ?, gender = ?, dob = ?, phone = ?, email = ?, address = ?, "
                        + "job_title = ?, date_hired = ? WHERE employee_id = ?", e.fullName(), e.gender(), e.dob(),
                        e.phone(), e.email(), e.address(), jobTitle, e.dateHired(), e.staffId());
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void setActive(Employee e, boolean active) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                run(c, "UPDATE Account SET status = ? WHERE account_id = ?", active, e.accountId());
                if (!isShared(c, e.staffId())) {
                    run(c, "UPDATE Employees SET status = ? WHERE employee_id = ?", active, e.staffId());
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public void resetPassword(Employee e, String passwordHash) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            run(c, "UPDATE Account SET password_hash = ? WHERE account_id = ?",
                    passwordHash, e.accountId());
        }
    }

    private boolean isShared(Connection c, int staffId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT 1 FROM Account WHERE employee_id = ? AND role IN ('Admin', 'Manager')")) {
            ps.setInt(1, staffId);
            try (ResultSet r = ps.executeQuery()) {
                return r.next();
            }
        }
    }

    private int run(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) if (args[i] == null) ps.setNull(i + 1, java.sql.Types.NVARCHAR);
                else ps.setObject(i + 1, args[i]);
            return ps.executeUpdate();
        }
    }
}
