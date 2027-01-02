package com.pharmio.util;

import com.pharmio.model.AttendanceRecord;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.format.DateTimeFormatter;
import java.util.function.Function;

/** Shared helpers for the staff and attendance pages. */
public final class FxUtil {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public interface Task { void run() throws Exception; }

    private FxUtil() { }

    public static <T> void column(TableView<T> table, String title, Function<T, Object> value) {
        TableColumn<T, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> {
            Object v = value.apply(c.getValue());
            return new SimpleStringProperty(v == null ? "" : v.toString());
        });
        table.getColumns().add(col);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    public static void attendanceColumns(TableView<AttendanceRecord> t) {
        column(t, "Date", r -> DATE.format(r.workDate()));
        column(t, "Employee", AttendanceRecord::fullName);
        column(t, "Role", AttendanceRecord::role);
        column(t, "Shift", AttendanceRecord::shiftTime);
        column(t, "Check-in", AttendanceRecord::checkInText);
        column(t, "Check-out", AttendanceRecord::checkOutText);
        column(t, "Worked", AttendanceRecord::workedText);
        column(t, "Session", AttendanceRecord::sessionStatus);
        orangeWhenNeedsCheck(t, t.getColumns().size() - 1);
        column(t, "Attendance", AttendanceRecord::attendanceStatus);
        column(t, "Note", AttendanceRecord::notes);
    }

    /** Colored text for "forgot attendance" and for absences that still have work recorded that day. */
    @SuppressWarnings("unchecked")
    public static void orangeWhenNeedsCheck(TableView<AttendanceRecord> t, int index) {
        TableColumn<AttendanceRecord, String> column = (TableColumn<AttendanceRecord, String>) t.getColumns().get(index);
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                AttendanceRecord r = empty || getTableRow() == null ? null : getTableRow().getItem();
                setStyle(r != null && r.needsCheck() ? "-fx-text-fill: " + r.checkColor() + "; -fx-font-weight: bold;" : "");
            }
        });
    }

    public static void run(Task task) {
        try {
            task.run();
        } catch (Exception e) {
            error(friendlyError(e));
        }
    }

    public static String friendlyError(Throwable ex) {
        if (ex == null) {
            return "An unexpected error occurred.";
        }
        if (ex instanceof java.sql.SQLException sqlEx) {
            int code = sqlEx.getErrorCode();
            String msg = sqlEx.getMessage() == null ? "" : sqlEx.getMessage().toLowerCase();
            if (code == 2627 || code == 2601 || msg.contains("unique") || msg.contains("duplicate")) {
                if (msg.contains("phone")) return "Phone number already exists. Please enter a different phone number.";
                if (msg.contains("email")) return "Email already exists. Please enter a different email.";
                if (msg.contains("username")) return "Username already exists. Please choose another username.";
                if (msg.contains("code")) return "Code already exists. Please enter a different code.";
                return "This record already exists (duplicate value). Please check your input.";
            }
            if (code == 547 || msg.contains("foreign key") || msg.contains("reference constraint")) {
                return "Cannot complete this action because this record is referenced by other data.";
            }
            if (msg.contains("check constraint")) {
                return "Invalid data value. Please check your input and try again.";
            }
            return "A database error occurred. Please check your input and try again.";
        }
        String msg = ex.getMessage();
        return (msg == null || msg.isBlank()) ? "An unexpected error occurred." : msg;
    }

    public static void info(String message) { alert(Alert.AlertType.INFORMATION, message); }
    public static void error(String message) { alert(Alert.AlertType.ERROR, message); }

    public static boolean confirm(String message) {
        return new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO)
                .showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private static void alert(Alert.AlertType type, String message) {
        Alert a = new Alert(type, message, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
