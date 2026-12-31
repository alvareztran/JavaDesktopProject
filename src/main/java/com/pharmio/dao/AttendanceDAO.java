package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.AttendanceRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AttendanceDAO {

    /** Grace period in minutes before a check-in counts as late. */
    private static final int LATE_GRACE_MINUTES = 10;

    /** A null staffId returns all staff. */
    public List<AttendanceRecord> find(LocalDate from, LocalDate to, Integer staffId) throws SQLException {
        String sql = """
                WITH activity AS (
                    SELECT employee_id, 'Pharmacist' AS role, invoice_date AS done_at FROM Invoice
                    UNION ALL
                    SELECT employee_id, 'WarehouseStaff', import_date FROM ImportReceipt WHERE status <> 'Cancelled'
                    UNION ALL
                    SELECT employee_id, 'WarehouseStaff', stocktake_date FROM Stocktake WHERE status <> 'Cancelled'
                )
                SELECT ws.schedule_id, ws.employee_id, s.employee_code, s.full_name, a.role,
                       sh.shift_name, sh.start_time, sh.end_time, ws.work_date, ws.schedule_status,
                       ws.check_in_time, ws.check_out_time, ws.attendance_status, ws.notes,
                       CASE WHEN EXISTS (SELECT 1 FROM activity x WHERE x.employee_id = ws.employee_id
                                 AND x.role = a.role AND x.done_at BETWEEN t.starts AND t.ends)
                            THEN 1 ELSE 0 END,
                       CASE WHEN EXISTS (SELECT 1 FROM activity x WHERE x.employee_id = ws.employee_id
                                 AND x.role = a.role AND CAST(x.done_at AS DATE) = ws.work_date)
                            THEN 1 ELSE 0 END
                FROM WorkSchedule ws
                JOIN Employees s ON s.employee_id = ws.employee_id
                JOIN WorkShift sh ON sh.shift_id = ws.shift_id
                CROSS APPLY (SELECT TOP 1 role FROM Account
                             WHERE employee_id = s.employee_id AND role IN ('Pharmacist', 'WarehouseStaff')
                             ORDER BY status DESC, account_id) a
                CROSS APPLY (SELECT
                     DATEADD(SECOND, DATEDIFF(SECOND, CAST('00:00' AS TIME), sh.start_time), CAST(ws.work_date AS DATETIME2)) AS starts,
                     DATEADD(SECOND, DATEDIFF(SECOND, CAST('00:00' AS TIME), sh.end_time), CAST(ws.work_date AS DATETIME2)) AS ends) t
                WHERE ws.work_date BETWEEN ? AND ?
                """ + (staffId == null ? "" : " AND ws.employee_id = ?")
                + " ORDER BY ws.work_date, sh.start_time, s.full_name";
        List<AttendanceRecord> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, from);
            ps.setObject(2, to);
            if (staffId != null) ps.setInt(3, staffId);
            try (ResultSet r = ps.executeQuery()) {
                while (r.next()) {
                    list.add(new AttendanceRecord(r.getInt(1), r.getInt(2), r.getString(3), r.getString(4),
                            r.getString(5), r.getString(6),
                            r.getObject(7, LocalTime.class), r.getObject(8, LocalTime.class),
                            r.getObject(9, LocalDate.class), r.getString(10),
                            r.getObject(11, LocalDateTime.class), r.getObject(12, LocalDateTime.class),
                            r.getString(13), r.getString(14), r.getBoolean(15), r.getBoolean(16)));
                }
            }
        }
        return list;
    }

    public void checkIn(int scheduleId, int staffId, String username) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                requireActive(c, staffId, username);
                if (count(c, """
                        SELECT COUNT(*) FROM WorkSchedule WITH (UPDLOCK, HOLDLOCK)
                        WHERE employee_id = ? AND check_in_time IS NOT NULL AND check_out_time IS NULL
                          AND work_date = CAST(SYSDATETIME() AS DATE)
                          AND schedule_status <> 'Cancelled'""", staffId) > 0) {
                    throw new SQLException("You still have a session that is not checked out.");
                }
                String sql = """
                        UPDATE ws SET check_in_time = SYSDATETIME(), schedule_status = 'Confirmed',
                               attendance_status = CASE WHEN DATEDIFF(MINUTE, sh.start_time, CAST(SYSDATETIME() AS TIME)) > ?
                                                        THEN 'Late' ELSE 'OnTime' END
                        FROM WorkSchedule ws JOIN WorkShift sh ON sh.shift_id = ws.shift_id
                        WHERE ws.schedule_id = ? AND ws.employee_id = ? AND ws.check_in_time IS NULL
                          AND ws.schedule_status <> 'Cancelled'
                          AND ws.work_date = CAST(SYSDATETIME() AS DATE)
                          AND CAST(SYSDATETIME() AS TIME) <= sh.end_time""";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, LATE_GRACE_MINUTES);
                    ps.setInt(2, scheduleId);
                    ps.setInt(3, staffId);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("You can only check in to a shift assigned to you today, before it ends.");
                    }
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void checkOut(int staffId, String username) throws SQLException {
        String sql = """
                UPDATE ws SET check_out_time = SYSDATETIME(),
                       attendance_status = CASE WHEN ws.attendance_status = 'OnTime'
                            AND SYSDATETIME() < DATEADD(SECOND, DATEDIFF(SECOND, CAST('00:00' AS TIME), sh.end_time),
                                                        CAST(ws.work_date AS DATETIME2))
                            THEN 'EarlyLeave' ELSE ws.attendance_status END
                FROM WorkSchedule ws JOIN WorkShift sh ON sh.shift_id = ws.shift_id
                WHERE ws.employee_id = ? AND ws.check_in_time IS NOT NULL AND ws.check_out_time IS NULL
                  AND ws.work_date = CAST(SYSDATETIME() AS DATE)
                  AND ws.schedule_status <> 'Cancelled'""";
        try (Connection c = DatabaseConnection.getConnection()) {
            requireActive(c, staffId, username);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, staffId);
                if (ps.executeUpdate() == 0) throw new SQLException("There is no open session.");
            }
        }
    }

    public void saveNote(int scheduleId, String note) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE WorkSchedule SET notes = ? WHERE schedule_id = ?")) {
            ps.setString(1, note);
            ps.setInt(2, scheduleId);
            ps.executeUpdate();
        }
    }

    private void requireActive(Connection c, int staffId, String username) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM Employees s JOIN Account a ON a.employee_id = s.employee_id
                WHERE s.employee_id = ? AND a.username = ? AND s.status = 1 AND a.status = 1
                  AND a.role IN ('Pharmacist', 'WarehouseStaff')""";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, staffId);
            ps.setString(2, username);
            try (ResultSet r = ps.executeQuery()) {
                r.next();
                if (r.getInt(1) == 0) throw new SQLException("This account or staff member is not active.");
            }
        }
    }

    private int count(Connection c, String sql, int id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet r = ps.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }
}
