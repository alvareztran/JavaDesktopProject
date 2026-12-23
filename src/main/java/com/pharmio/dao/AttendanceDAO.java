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
    private static final int LATE_GRACE_MINUTES = 5;

    /** A null staffId returns all staff. */
    public List<AttendanceRecord> find(LocalDate from, LocalDate to, Integer staffId) throws SQLException {
        String sql = """
                SELECT ws.schedule_id, ws.staff_id, s.staff_code, s.full_name, a.role,
                       sh.shift_name, sh.start_time, sh.end_time, ws.work_date, ws.schedule_status,
                       ws.check_in_time, ws.check_out_time, ws.attendance_status, ws.notes
                FROM WorkSchedule ws
                JOIN Staff s ON s.staff_id = ws.staff_id
                JOIN WorkShift sh ON sh.shift_id = ws.shift_id
                CROSS APPLY (SELECT TOP 1 role FROM Account
                             WHERE staff_id = s.staff_id AND role IN ('Pharmacist', 'WarehouseStaff')
                             ORDER BY status DESC, account_id) a
                WHERE ws.work_date BETWEEN ? AND ?
                """ + (staffId == null ? "" : " AND ws.staff_id = ?")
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
                            r.getString(13), r.getString(14)));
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
                        WHERE staff_id = ? AND check_in_time IS NOT NULL AND check_out_time IS NULL
                          AND work_date = CAST(SYSDATETIME() AS DATE)
                          AND schedule_status <> 'Cancelled'""", staffId) > 0) {
                    throw new SQLException("You still have a session that is not checked out.");
                }
                String sql = """
                        UPDATE ws SET check_in_time = SYSDATETIME(), schedule_status = 'Confirmed',
                               attendance_status = CASE WHEN CAST(SYSDATETIME() AS TIME) > DATEADD(MINUTE, ?, sh.start_time)
                                                        THEN 'Late' ELSE 'OnTime' END,
                               updated_by = ?, updated_at = SYSDATETIME()
                        FROM WorkSchedule ws JOIN WorkShift sh ON sh.shift_id = ws.shift_id
                        WHERE ws.schedule_id = ? AND ws.staff_id = ? AND ws.check_in_time IS NULL
                          AND ws.schedule_status <> 'Cancelled'
                          AND ws.work_date = CAST(SYSDATETIME() AS DATE)""";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, LATE_GRACE_MINUTES);
                    ps.setInt(2, staffId);
                    ps.setInt(3, scheduleId);
                    ps.setInt(4, staffId);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("You can only check in to a shift assigned to you today.");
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
                            THEN 'EarlyLeave' ELSE ws.attendance_status END,
                       updated_by = ?, updated_at = SYSDATETIME()
                FROM WorkSchedule ws JOIN WorkShift sh ON sh.shift_id = ws.shift_id
                WHERE ws.staff_id = ? AND ws.check_in_time IS NOT NULL AND ws.check_out_time IS NULL
                  AND ws.work_date = CAST(SYSDATETIME() AS DATE)
                  AND ws.schedule_status <> 'Cancelled'""";
        try (Connection c = DatabaseConnection.getConnection()) {
            requireActive(c, staffId, username);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, staffId);
                ps.setInt(2, staffId);
                if (ps.executeUpdate() == 0) throw new SQLException("There is no open session.");
            }
        }
    }

    public void saveNote(int scheduleId, String note, int managerId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE WorkSchedule SET notes = ?, updated_by = ?, updated_at = SYSDATETIME() WHERE schedule_id = ?")) {
            ps.setString(1, note);
            ps.setInt(2, managerId);
            ps.setInt(3, scheduleId);
            ps.executeUpdate();
        }
    }

    private void requireActive(Connection c, int staffId, String username) throws SQLException {
        String sql = """
                SELECT COUNT(*) FROM Staff s JOIN Account a ON a.staff_id = s.staff_id
                WHERE s.staff_id = ? AND a.username = ? AND s.status = 1 AND a.status = 1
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
