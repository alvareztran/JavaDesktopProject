package com.pharmio.controller;

import com.pharmio.dao.AttendanceDAO;
import com.pharmio.dao.ScheduleDAO;
import com.pharmio.model.AttendanceRecord;
import com.pharmio.util.AttendanceNav;
import com.pharmio.util.FxUtil;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ReportAttendanceController {

    @FXML private DatePicker fromPicker, toPicker;
    @FXML private ComboBox<String> employeeBox, roleBox, shiftBox, issueBox;
    @FXML private FlowPane statsPane;
    @FXML private TableView<AttendanceRecord> issueTable;

    private static final String ALL_STAFF = "All staff", ALL_ROLES = "All roles",
            ALL_SHIFTS = "All shifts", ALL_ISSUES = "All results";

    private Map<String, String> roleByStaff = Map.of();

    @FXML
    public void initialize() {
        fromPicker.setValue(LocalDate.now().withDayOfMonth(1));
        toPicker.setValue(LocalDate.now());
        fill(roleBox, ALL_ROLES, List.of("Pharmacist", "WarehouseStaff"));
        fill(issueBox, ALL_ISSUES, List.of("Completed", "Late", "Early leave", "Absent", "Missing check-out", "Cancelled"));
        FxUtil.run(() -> {
            fill(shiftBox, ALL_SHIFTS, new ScheduleDAO().shifts().stream().map(ScheduleDAO.Shift::name).toList());
            List<ScheduleDAO.Employee> staff = new ScheduleDAO().employees();
            fill(employeeBox, ALL_STAFF, staff.stream().map(e -> e.code() + " - " + e.name()).toList());
            roleByStaff = staff.stream().collect(Collectors.toMap(
                    e -> e.code() + " - " + e.name(), ScheduleDAO.Employee::role, (a, b) -> a));
        });
        FxUtil.column(issueTable, "Date", r -> FxUtil.DATE.format(r.workDate()));
        FxUtil.column(issueTable, "Staff", AttendanceRecord::fullName);
        FxUtil.column(issueTable, "Role", AttendanceRecord::role);
        FxUtil.column(issueTable, "Shift", AttendanceRecord::shiftTime);
        FxUtil.column(issueTable, "Check-in", AttendanceRecord::checkInText);
        FxUtil.column(issueTable, "Check-out", AttendanceRecord::checkOutText);
        FxUtil.column(issueTable, "Result", AttendanceRecord::resultText);
        colorResultColumn();
        FxUtil.column(issueTable, "Note", AttendanceRecord::notes);
        issueTable.setPlaceholder(new Label("No attendance sessions in this period."));
        issueTable.setRowFactory(t -> {
            TableRow<AttendanceRecord> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (!row.isEmpty() && FxUtil.confirm("Add a note to this attendance session of "
                        + row.getItem().fullName() + "?")) {
                    AttendanceNav.openAttendance(row.getItem());
                }
            });
            return row;
        });
        // Picking a staff member selects and locks that member's role
        employeeBox.valueProperty().addListener((o, a, staff) -> {
            roleBox.setValue(roleByStaff.getOrDefault(staff, ALL_ROLES));
            roleBox.setDisable(roleByStaff.containsKey(staff));
            load();
        });
        load();
    }

    /** Green for a good session, red for a problem. */
    @SuppressWarnings("unchecked")
    private void colorResultColumn() {
        TableColumn<AttendanceRecord, String> result = (TableColumn<AttendanceRecord, String>)
                issueTable.getColumns().get(issueTable.getColumns().size() - 1);
        result.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                String color = "Completed".equals(item) ? "#16A34A"
                        : "Cancelled".equals(item) || "Checked in".equals(item) ? "#64748B" : "#DC2626";
                setStyle(empty || item == null ? "" : "-fx-text-fill: " + color + "; -fx-font-weight: bold;");
            }
        });
    }

    private void fill(ComboBox<String> box, String all, List<String> values) {
        box.getItems().setAll(all);
        box.getItems().addAll(values);
        box.setValue(all);
    }

    private boolean matches(ComboBox<String> box, String all, String value) {
        return box.getValue() == null || all.equals(box.getValue()) || box.getValue().equals(value);
    }

    @FXML
    private void load() {
        if (fromPicker.getValue() == null || toPicker.getValue() == null
                || fromPicker.getValue().isAfter(toPicker.getValue())) {
            FxUtil.info("Invalid date range.");
            return;
        }
        FxUtil.run(() -> {
            List<AttendanceRecord> rows = new AttendanceDAO()
                    .find(fromPicker.getValue(), toPicker.getValue(), null).stream()
                    .filter(r -> matches(employeeBox, ALL_STAFF, r.staffCode() + " - " + r.fullName()))
                    .filter(r -> matches(roleBox, ALL_ROLES, r.role()))
                    .filter(r -> matches(shiftBox, ALL_SHIFTS, r.shiftName()))
                    .toList();
            // Worked time is only shown for one selected staff member
            long minutes = ALL_STAFF.equals(employeeBox.getValue()) ? 0
                    : rows.stream().mapToLong(AttendanceRecord::workedMinutes).sum();
            statsPane.getChildren().setAll(
                    card("Completed sessions", count(rows, "COMPLETED"), "kpi-value-success"),
                    card("Completed well", rows.stream().filter(r -> "Completed".equals(r.resultText())).count(),
                            "kpi-value-success"),
                    card("Total hours", String.format("%.1f", minutes / 60.0), "kpi-value-primary"),
                    card("Total minutes", minutes, "kpi-value-primary"),
                    card("Days attended", rows.stream().filter(r -> r.checkIn() != null)
                            .map(r -> r.staffId() + "|" + r.workDate()).distinct().count(), "kpi-value"),
                    card("Open sessions", count(rows, "OPEN"), "kpi-value"),
                    card("Cancelled", count(rows, "CANCELLED"), "kpi-value"),
                    card("Late", issues(rows, "Late"), "kpi-value-warning"),
                    card("Early leave", issues(rows, "Early leave"), "kpi-value-warning"),
                    card("Absent", issues(rows, "Absent"), "kpi-value-danger"),
                    card("Missing check-out", issues(rows, "Missing check-out"), "kpi-value-danger"));
            // Upcoming shifts that have not been attended yet are left out
            issueTable.getItems().setAll(rows.stream().filter(r -> !"SCHEDULED".equals(r.sessionStatus()))
                    .filter(r -> ALL_ISSUES.equals(issueBox.getValue()) || r.issues().contains(issueBox.getValue())
                            || r.resultText().equals(issueBox.getValue()))
                    .toList());
        });
    }

    private long count(List<AttendanceRecord> rows, String session) {
        return rows.stream().filter(r -> session.equals(r.sessionStatus())).count();
    }

    private long issues(List<AttendanceRecord> rows, String issue) {
        return rows.stream().filter(r -> r.issues().contains(issue)).count();
    }

    private VBox card(String title, Object value, String style) {
        Label number = new Label(String.valueOf(value));
        number.getStyleClass().add(style);
        Label caption = new Label(title);
        caption.getStyleClass().add("text-secondary");
        VBox box = new VBox(4, caption, number);
        box.getStyleClass().add("card");
        box.setStyle("-fx-padding: 12 18;");
        box.setMinWidth(170);
        return box;
    }
}
