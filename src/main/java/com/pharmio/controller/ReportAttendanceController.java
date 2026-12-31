package com.pharmio.controller;

import com.pharmio.service.AttendanceService;
import com.pharmio.service.ScheduleService;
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

    private final AttendanceService service = new AttendanceService();
    private Map<String, String> roleByStaff = Map.of();

    @FXML
    public void initialize() {
        fromPicker.setValue(LocalDate.now().withDayOfMonth(1));
        toPicker.setValue(LocalDate.now());
        fill(roleBox, ALL_ROLES, List.of("Pharmacist", "WarehouseStaff"));
        fill(issueBox, ALL_ISSUES, List.of("Completed", "Late", "Early leave", "Forgot attendance", "Absent",
                "Missing check-out", "Cancelled"));
        FxUtil.run(() -> {
            fill(shiftBox, ALL_SHIFTS, new ScheduleService().shifts().stream().map(ScheduleDAO.Shift::name).toList());
            List<ScheduleDAO.Employee> staff = new ScheduleService().employees();
            fill(employeeBox, ALL_STAFF, staff.stream().map(e -> AttendanceService.staffKey(e.code(), e.name())).toList());
            roleByStaff = staff.stream().collect(Collectors.toMap(
                    e -> AttendanceService.staffKey(e.code(), e.name()), ScheduleDAO.Employee::role, (a, b) -> a));
        });
        FxUtil.column(issueTable, "Date", r -> FxUtil.DATE.format(r.workDate()));
        FxUtil.column(issueTable, "Employee", AttendanceRecord::fullName);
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
                AttendanceRecord row = empty || getTableRow() == null ? null : getTableRow().getItem();
                if (row != null && row.needsCheck()) color = row.checkColor();
                setStyle(empty || item == null ? "" : "-fx-text-fill: " + color + "; -fx-font-weight: bold;");
            }
        });
    }

    private void fill(ComboBox<String> box, String all, List<String> values) {
        box.getItems().setAll(all);
        box.getItems().addAll(values);
        box.setValue(all);
    }

    private String chosen(ComboBox<String> box, String all) {
        return all.equals(box.getValue()) ? null : box.getValue();
    }

    @FXML
    private void load() {
        FxUtil.run(() -> {
            AttendanceService.Report report = service.report(fromPicker.getValue(), toPicker.getValue(),
                    new AttendanceService.Filter(chosen(employeeBox, ALL_STAFF), chosen(roleBox, ALL_ROLES),
                            chosen(shiftBox, ALL_SHIFTS), chosen(issueBox, ALL_ISSUES)));
            statsPane.getChildren().setAll(
                    card("Completed sessions", report.completed(), "kpi-value-success"),
                    card("Completed well", report.completedWell(), "kpi-value-success"),
                    card("Total hours", String.format("%.1f", report.minutes() / 60.0), "kpi-value-primary"),
                    card("Total minutes", report.minutes(), "kpi-value-primary"),
                    card("Days attended", report.daysAttended(), "kpi-value"),
                    card("Open sessions", report.open(), "kpi-value"),
                    card("Cancelled", report.cancelled(), "kpi-value"),
                    card("Late", report.late(), "kpi-value-warning"),
                    card("Early leave", report.earlyLeave(), "kpi-value-warning"),
                    card("Forgot attendance", report.forgot(), "kpi-value-warning"),
                    card("Absent", report.absent(), "kpi-value-danger"),
                    card("Missing check-out", report.missingCheckOut(), "kpi-value-danger"));
            issueTable.getItems().setAll(report.rows());
        });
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
