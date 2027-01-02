package com.pharmio.service;

import com.pharmio.dao.ScheduleDAO;
import com.pharmio.dao.ScheduleDAO.Employee;
import com.pharmio.dao.ScheduleDAO.Result;
import com.pharmio.dao.ScheduleDAO.Shift;
import com.pharmio.model.AttendanceRecord;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Business rules for work schedules. */
public class ScheduleService {

    private static final int MAX_NOTE = 255;

    private final ScheduleDAO dao = new ScheduleDAO();

    public List<Employee> employees() throws SQLException {
        return dao.employees();
    }

    public List<Shift> shifts() throws SQLException {
        return dao.shifts();
    }

    public List<String> conflicts(List<LocalDate> dates, Shift shift, int staffId) throws SQLException {
        return dao.conflicts(dates, shift.id(), staffId);
    }

    public Result assign(List<LocalDate> dates, Shift shift, int staffId, boolean replace, String note)
            throws SQLException {
        return dao.assign(dates, shift, staffId, replace, note);
    }

    public void remove(int scheduleId) throws SQLException {
        dao.cancel(scheduleId, "Removed by manager");
    }

    /**
     * Dates to schedule: the chosen day, or every day of the given weeks. Finished
     * shifts are left out.
     * A null day means the whole of the listed weeks.
     */
    public List<LocalDate> buildDates(List<LocalDate> mondays, LocalDate day, Shift shift) {
        List<LocalDate> dates = new ArrayList<>();
        if (day != null) {
            dates.add(day);
        } else {
            for (LocalDate monday : mondays) {
                for (int d = 0; d < 7; d++)
                    dates.add(monday.plusDays(d));
            }
        }
        dates.removeIf(date -> isFinished(date, shift));
        return dates;
    }

    public boolean isFinished(LocalDate date, Shift shift) {
        return LocalDateTime.now().isAfter(date.atTime(shift.end()));
    }

    /**
     * A shift can be changed or removed only before it ends and before check-in.
     */
    public boolean canEdit(AttendanceRecord r, Shift shift) {
        return !isFinished(r.workDate(), shift) && r.checkIn() == null;
    }

    public List<Employee> availableStaff(List<Employee> staff, int excludedId) {
        return staff.stream().filter(s -> s.id() != excludedId).toList();
    }

    /** Trims the note; blank becomes null. */
    public String validateNote(String note) {
        if (note == null || note.isBlank())
            return null;
        String value = note.trim();
        if (value.length() > MAX_NOTE)
            throw new IllegalArgumentException("Note can be at most 255 characters.");
        return value;
    }
}
