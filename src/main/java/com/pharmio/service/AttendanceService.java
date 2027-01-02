package com.pharmio.service;

import com.pharmio.dao.AttendanceDAO;
import com.pharmio.model.AttendanceRecord;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Business rules for attendance, history and the attendance report. */
public class AttendanceService {

    private static final int MAX_NOTE = 255;

    /** A null filter value means "all". */
    public record Filter(String staff, String role, String shift, String result) {
    }

    public record Report(long completed, long completedWell, long minutes, long daysAttended, long open,
            long cancelled, long late, long earlyLeave, long absent, long forgot, long missingCheckOut,
            List<AttendanceRecord> rows) {
    }

    private final AttendanceDAO dao = new AttendanceDAO();

    public List<AttendanceRecord> find(LocalDate from, LocalDate to, Integer staffId) throws SQLException {
        return dao.find(from, to, staffId);
    }

    public void checkIn(int scheduleId, int staffId, String username) throws SQLException {
        dao.checkIn(scheduleId, staffId, username);
    }

    public void checkOut(int staffId, String username) throws SQLException {
        dao.checkOut(staffId, username);
    }

    public void saveNote(int scheduleId, String note) throws SQLException {
        String value = note == null ? "" : note.trim();
        if (value.length() > MAX_NOTE)
            throw new IllegalArgumentException("Note can be at most 255 characters.");
        dao.saveNote(scheduleId, value);
    }

    /** Personal calendar: cancelled shifts are hidden. */
    public List<AttendanceRecord> mySchedule(LocalDate from, LocalDate to, int staffId) throws SQLException {
        return dao.find(from, to, staffId).stream()
                .filter(r -> !"CANCELLED".equals(r.sessionStatus()))
                .toList();
    }

    /** Attended, absent and forgotten sessions, newest first. */
    public List<AttendanceRecord> history(LocalDate from, LocalDate to, int staffId) throws SQLException {
        return dao.find(from, to, staffId).stream()
                .filter(r -> r.checkIn() != null || "ABSENT".equals(r.sessionStatus())
                        || "NOT_RECORDED".equals(r.sessionStatus()))
                .sorted(Comparator.comparing(AttendanceRecord::workDate).reversed())
                .toList();
    }

    public Report report(LocalDate from, LocalDate to, Filter filter) throws SQLException {
        requireRange(from, to);
        return summarize(dao.find(from, to, null), filter);
    }

    public void requireRange(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException("Invalid date range.");
        }
    }

    public static String staffKey(String code, String name) {
        return code + " - " + name;
    }

    Report summarize(List<AttendanceRecord> all, Filter f) {
        List<AttendanceRecord> rows = all.stream()
                .filter(r -> matches(f.staff(), staffKey(r.staffCode(), r.fullName())))
                .filter(r -> matches(f.role(), r.role()))
                .filter(r -> matches(f.shift(), r.shiftName()))
                .toList();
        // Worked time is only shown for one selected staff member
        long minutes = f.staff() == null ? 0 : rows.stream().mapToLong(AttendanceRecord::workedMinutes).sum();
        // Upcoming shifts that have not been attended yet are left out of the table
        List<AttendanceRecord> table = rows.stream()
                .filter(r -> !"SCHEDULED".equals(r.sessionStatus()))
                .filter(r -> f.result() == null || r.issues().contains(f.result()) || r.resultText().equals(f.result()))
                .toList();
        return new Report(
                count(rows, "COMPLETED"),
                rows.stream().filter(r -> "Completed".equals(r.resultText())).count(),
                minutes,
                rows.stream().filter(r -> r.checkIn() != null)
                        .map(r -> r.staffId() + "|" + r.workDate()).distinct().count(),
                count(rows, "OPEN"), count(rows, "CANCELLED"),
                issues(rows, "Late"), issues(rows, "Early leave"), issues(rows, "Absent"),
                issues(rows, "Forgot attendance"), issues(rows, "Missing check-out"),
                table);
    }

    private static boolean matches(String wanted, String value) {
        return wanted == null || wanted.equals(value);
    }

    private static long count(List<AttendanceRecord> rows, String session) {
        return rows.stream().filter(r -> session.equals(r.sessionStatus())).count();
    }

    private static long issues(List<AttendanceRecord> rows, String issue) {
        return rows.stream().filter(r -> r.issues().contains(issue)).count();
    }
}
