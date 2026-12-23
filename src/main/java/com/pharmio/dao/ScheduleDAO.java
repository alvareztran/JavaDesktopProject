package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ScheduleDAO {

    public record Employee(int id, String code, String name, String role) {
        @Override public String toString() { return code + " - " + name + " (" + role + ")"; }
    }

    public record Shift(int id, String name, LocalTime start, LocalTime end) {
        @Override public String toString() { return name + " (" + start + " - " + end + ")"; }
    }

    public record Result(int saved, List<String> skipped) { }

    private record Row(int id, int staffId, boolean cancelled, boolean locked) { }

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public List<Employee> employees() throws SQLException {
        List<Employee> list = new ArrayList<>();
        String sql = """
                SELECT DISTINCT s.staff_id, s.staff_code, s.full_name, a.role
                FROM Staff s JOIN Account a ON a.staff_id = s.staff_id
                WHERE s.status = 1 AND a.status = 1 AND a.role IN ('Pharmacist', 'WarehouseStaff')
                ORDER BY s.full_name""";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet r = ps.executeQuery()) {
            while (r.next()) list.add(new Employee(r.getInt(1), r.getString(2), r.getString(3), r.getString(4)));
        }
        return list;
    }

    public List<Shift> shifts() throws SQLException {
        List<Shift> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT shift_id, shift_name, start_time, end_time FROM WorkShift ORDER BY start_time");
             ResultSet r = ps.executeQuery()) {
            while (r.next()) {
                list.add(new Shift(r.getInt(1), r.getString(2),
                        r.getObject(3, LocalTime.class), r.getObject(4, LocalTime.class)));
            }
        }
        return list;
    }

    /** Shifts already held by someone else, so the manager can confirm. */
    public List<String> conflicts(List<LocalDate> dates, int shiftId, int staffId) throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = """
                SELECT s.full_name FROM WorkSchedule ws JOIN Staff s ON s.staff_id = ws.staff_id
                WHERE ws.work_date = ? AND ws.shift_id = ? AND ws.staff_id <> ?
                  AND ws.schedule_status <> 'Cancelled'""";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (LocalDate date : dates) {
                ps.setObject(1, date);
                ps.setInt(2, shiftId);
                ps.setInt(3, staffId);
                try (ResultSet r = ps.executeQuery()) {
                    while (r.next()) list.add(DATE.format(date) + ": " + r.getString(1));
                }
            }
        }
        return list;
    }

    /** Saves all dates in one transaction. replace is true only after confirmation. */
    public Result assign(List<LocalDate> dates, Shift shift, int staffId, boolean replace,
            String note, int managerId) throws SQLException {
        int saved = 0;
        List<String> skipped = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                for (LocalDate date : dates) {
                    String reason = assignOne(c, date, shift, staffId, replace, note, managerId);
                    if (reason == null) saved++;
                    else skipped.add(DATE.format(date) + ": " + reason);
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
        return new Result(saved, skipped);
    }

    private String assignOne(Connection c, LocalDate date, Shift shift, int staffId, boolean replace,
            String note, int managerId) throws SQLException {
        // One person cannot hold two overlapping shifts
        String overlap = """
                SELECT 1 FROM WorkSchedule ws JOIN WorkShift sh ON sh.shift_id = ws.shift_id
                WHERE ws.staff_id = ? AND ws.work_date = ? AND ws.shift_id <> ?
                  AND ws.schedule_status <> 'Cancelled' AND sh.start_time < CAST(? AS TIME) AND sh.end_time > CAST(? AS TIME)""";
        try (PreparedStatement ps = c.prepareStatement(overlap)) {
            ps.setInt(1, staffId);
            ps.setObject(2, date);
            ps.setInt(3, shift.id());
            ps.setObject(4, shift.end());
            ps.setObject(5, shift.start());
            try (ResultSet r = ps.executeQuery()) {
                if (r.next()) return "this staff member already has an overlapping shift";
            }
        }

        Row own = null;
        List<Row> others = new ArrayList<>();
        String sql = """
                SELECT ws.schedule_id, ws.staff_id, ws.schedule_status,
                       CASE WHEN ws.check_in_time IS NOT NULL
                              OR EXISTS (SELECT 1 FROM Invoice i WHERE i.schedule_id = ws.schedule_id)
                            THEN 1 ELSE 0 END
                FROM WorkSchedule ws WITH (UPDLOCK, HOLDLOCK)
                WHERE ws.work_date = ? AND ws.shift_id = ?""";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, date);
            ps.setInt(2, shift.id());
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    Row row = new Row(r.getInt(1), r.getInt(2), "Cancelled".equals(r.getString(3)), r.getBoolean(4));
                    if (row.staffId() == staffId) own = row;
                    else if (!row.cancelled()) others.add(row);
                }
            }
        }
        if (own != null && !own.cancelled()) return "this staff member is already on this shift";
        if (!others.isEmpty() && !replace) return "shift already taken, kept unchanged";
        if (others.stream().anyMatch(Row::locked)) return "the current session has attendance or invoices and cannot be replaced";

        if (own != null) { // reactivate the cancelled row (UNIQUE constraint)
            run(c, "UPDATE WorkSchedule SET schedule_status = 'Planned', notes = ?, updated_by = ?, "
                    + "updated_at = SYSDATETIME() WHERE schedule_id = ?", note, managerId, own.id());
        } else if (!others.isEmpty()) { // replace: move the row to the new staff member
            run(c, "UPDATE WorkSchedule SET staff_id = ?, notes = ?, updated_by = ?, updated_at = SYSDATETIME() "
                    + "WHERE schedule_id = ?", staffId, note, managerId, others.remove(0).id());
        } else {
            run(c, "INSERT INTO WorkSchedule (staff_id, shift_id, work_date, notes, updated_by, updated_at) "
                    + "VALUES (?, ?, ?, ?, ?, SYSDATETIME())", staffId, shift.id(), date, note, managerId);
        }
        for (Row old : others) {
            run(c, "UPDATE WorkSchedule SET schedule_status = 'Cancelled', updated_by = ?, "
                    + "updated_at = SYSDATETIME() WHERE schedule_id = ?", managerId, old.id());
        }
        return null;
    }

    public void cancel(int scheduleId, String reason, int managerId) throws SQLException {
        String sql = """
                UPDATE WorkSchedule SET schedule_status = 'Cancelled', notes = ?, updated_by = ?, updated_at = SYSDATETIME()
                WHERE schedule_id = ? AND check_in_time IS NULL
                  AND NOT EXISTS (SELECT 1 FROM Invoice i WHERE i.schedule_id = WorkSchedule.schedule_id)""";
        try (Connection c = DatabaseConnection.getConnection()) {
            if (run(c, sql, reason, managerId, scheduleId) == 0) {
                throw new SQLException("This shift has attendance or invoices and cannot be removed.");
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
