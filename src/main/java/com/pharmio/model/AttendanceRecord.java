package com.pharmio.model;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** One WorkSchedule row: both the planned shift and its attendance session. */
public record AttendanceRecord(int scheduleId, int staffId, String staffCode, String fullName, String role,
        String shiftName, LocalTime start, LocalTime end, LocalDate workDate, String scheduleStatus,
        LocalDateTime checkIn, LocalDateTime checkOut, String attendanceStatus, String notes,
        boolean workedInShift, boolean workedThatDay) {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    public String sessionStatus() {
        if ("Cancelled".equals(scheduleStatus)) return "CANCELLED";
        if (checkIn == null) {
            if (!shiftEnded()) return "SCHEDULED";
            // Invoices or warehouse documents made during the shift: the staff member forgot to check in
            return workedInShift ? "NOT_RECORDED" : "ABSENT";
        }
        return checkOut == null ? "OPEN" : "COMPLETED";
    }

    /** Text color when needsCheck(): yellow for Absent, orange for Forgot attendance. */
    public String checkColor() {
        return "ABSENT".equals(sessionStatus()) ? "#CA8A04" : "#EA580C";
    }

    /** Highlighted: there is evidence of work, so the manager should check this session. */
    public boolean needsCheck() {
        String session = sessionStatus();
        return "NOT_RECORDED".equals(session) || "ABSENT".equals(session) && workedThatDay;
    }

    public boolean shiftEnded() {
        return LocalDateTime.now().isAfter(workDate.atTime(end));
    }

    public boolean dayPassed() {
        return workDate.isBefore(LocalDate.now());
    }

    /** Problems with this session; empty when everything is fine. */
    public List<String> issues() {
        List<String> list = new ArrayList<>();
        String session = sessionStatus();
        if ("CANCELLED".equals(session) || "SCHEDULED".equals(session)) return list;
        if ("ABSENT".equals(session)) return List.of("Absent");
        if ("NOT_RECORDED".equals(session)) return List.of("Forgot attendance");
        if ("Late".equals(attendanceStatus)) list.add("Late");
        if ("COMPLETED".equals(session) && checkOut.isBefore(workDate.atTime(end))) list.add("Early leave");
        if ("OPEN".equals(session) && dayPassed()) list.add("Missing check-out");
        return list;
    }

    public String resultText() {
        if (!issues().isEmpty()) return String.join(", ", issues());
        return switch (sessionStatus()) {
            case "COMPLETED" -> "Completed";
            case "OPEN" -> "Checked in";
            case "CANCELLED" -> "Cancelled";
            default -> "Assigned";
        };
    }

    public long workedMinutes() {
        return "COMPLETED".equals(sessionStatus()) ? Duration.between(checkIn, checkOut).toMinutes() : 0;
    }

    public String shiftTime() { return shiftName + " (" + start + " - " + end + ")"; }
    public String checkInText() { return checkIn == null ? "" : TIME.format(checkIn); }
    public String checkOutText() { return checkOut == null ? "" : TIME.format(checkOut); }
    public String workedText() {
        long m = workedMinutes();
        return m == 0 ? "" : (m / 60) + "h " + (m % 60) + "m";
    }
}
