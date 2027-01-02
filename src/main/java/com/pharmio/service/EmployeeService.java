package com.pharmio.service;

import com.pharmio.dao.EmployeeDAO;
import com.pharmio.dao.EmployeeDAO.Employee;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;
import java.util.List;

/**
 * Business rules for staff management: managers only handle Pharmacist and
 * WarehouseStaff.
 */
public class EmployeeService {

    public static final List<String> ROLES = List.of("Admin", "Manager", "Pharmacist", "WarehouseStaff");
    private static final int MIN_PASSWORD = 6;

    private final EmployeeDAO dao = new EmployeeDAO();

    public List<Employee> findAll() throws SQLException {
        return dao.findAll();
    }

    public void create(Employee e, String password) throws SQLException {
        validate(e);
        requirePassword(password);
        dao.create(e, hash(password), jobTitle(e.role()));
    }

    public void update(Employee e) throws SQLException {
        validate(e);
        dao.update(e, jobTitle(e.role()));
    }

    public void setActive(Employee e, boolean active) throws SQLException {
        requireRole(e.role());
        dao.setActive(e, active);
    }

    public void resetPassword(Employee e, String password) throws SQLException {
        requireRole(e.role());
        requirePassword(password);
        dao.resetPassword(e, hash(password));
    }

    void validate(Employee e) {
        requireRole(e.role());
        if (isBlank(e.fullName()) || e.dateHired() == null || isBlank(e.username()) || e.phone() == null
                || !e.phone().matches("0\\d{9}")) {
            throw new IllegalArgumentException("Fill in all * fields. Phone must be 10 digits starting with 0.");
        }
    }

    private static void requirePassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new IllegalArgumentException("Password must be at least 6 characters.");
        }
    }

    private static void requireRole(String role) {
        if (role == null || !ROLES.contains(role)) {
            throw new IllegalArgumentException("Only Pharmacist and Warehouse Staff accounts can be managed.");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String jobTitle(String role) {
        return switch (role) {
            case "Admin" -> "Admin";
            case "Manager" -> "Manager";
            case "Pharmacist" -> "Pharmacist";
            case "WarehouseStaff" -> "Warehouse Staff";
            default -> role;
        };
    }

    private static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }
}
