package com.pharmio.controller;

import com.pharmio.dao.AttendanceDAO;
import com.pharmio.dao.ScheduleDAO;
import com.pharmio.model.AttendanceRecord;
import com.pharmio.model.UserSession;
import com.pharmio.util.AttendanceNav;
import com.pharmio.util.FxUtil;
import com.pharmio.util.ScheduleGrid;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ScheduleManagementController {

    @FXML private Label monthLabel;
    @FXML private VBox weeksBox;
    @FXML private ComboBox<String> monthBox, weekBox, dayBox;
    @FXML private ComboBox<ScheduleDAO.Shift> shiftBox;
    @FXML private ComboBox<ScheduleDAO.Employee> employeeBox;
    @FXML private TextField noteField;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE dd/MM", Locale.ENGLISH);

    private final ScheduleDAO dao = new ScheduleDAO();
    private final List<YearMonth> months = new ArrayList<>();
    private final List<LocalDate> weekStarts = new ArrayList<>();
    private final List<LocalDate> dayDates = new ArrayList<>();
    private List<ScheduleDAO.Shift> shifts = List.of();
    private List<ScheduleDAO.Employee> staff = List.of();
    private YearMonth shown = YearMonth.now();

    @FXML
    public void initialize() {
        FxUtil.run(() -> {
            shifts = dao.shifts();
            staff = dao.employees();
        });
        shiftBox.getItems().setAll(shifts);
        employeeBox.getItems().setAll(staff);

        // Only the current and future months can be scheduled
        for (int i = 0; i < 12; i++) {
            months.add(YearMonth.now().plusMonths(i));
            monthBox.getItems().add(ScheduleGrid.MONTH.format(months.get(i)));
        }
        monthBox.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> fillWeeks());
        weekBox.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> fillDays());
        monthBox.getSelectionModel().selectFirst();
        render();
    }

    private void fillWeeks() {
        weekStarts.clear();
        weekBox.getItems().setAll("Whole month");
        List<LocalDate> all = ScheduleGrid.weeks(months.get(monthBox.getSelectionModel().getSelectedIndex()));
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).plusDays(6).isBefore(LocalDate.now())) continue;
            weekStarts.add(all.get(i));
            weekBox.getItems().add(ScheduleGrid.weekTitle(i + 1, all.get(i)));
        }
        weekBox.getSelectionModel().select(weekStarts.isEmpty() ? 0 : 1);
    }

    private void fillDays() {
        int week = weekBox.getSelectionModel().getSelectedIndex();
        dayDates.clear();
        dayBox.getItems().setAll("Whole week");
        dayBox.setDisable(week <= 0);
        if (week > 0) {
            for (int d = 0; d < 7; d++) {
                LocalDate date = weekStarts.get(week - 1).plusDays(d);
                if (date.isBefore(LocalDate.now())) continue;
                dayDates.add(date);
                dayBox.getItems().add(DAY.format(date));
            }
        }
        dayBox.getSelectionModel().selectFirst();
    }

    private void render() {
        monthLabel.setText(ScheduleGrid.MONTH.format(shown) + " - Work Schedules");
        FxUtil.run(() -> {
            List<LocalDate> weeks = ScheduleGrid.weeks(shown);
            List<AttendanceRecord> records = new AttendanceDAO()
                    .find(weeks.get(0), weeks.get(weeks.size() - 1).plusDays(6), null);
            weeksBox.getChildren().clear();
            for (int i = 0; i < weeks.size(); i++) {
                weeksBox.getChildren().add(ScheduleGrid.week(ScheduleGrid.weekTitle(i + 1, weeks.get(i)),
                        weeks.get(i), shifts, (date, shift) -> cell(records, date, shift)));
            }
        });
    }

    private Node cell(List<AttendanceRecord> records, LocalDate date, ScheduleDAO.Shift shift) {
        VBox box = new VBox(4);
        box.setAlignment(javafx.geometry.Pos.CENTER);
        for (AttendanceRecord r : records) {
            if (!r.workDate().equals(date) || !r.shiftName().equals(shift.name())
                    || "CANCELLED".equals(r.sessionStatus())) continue;
            Button name = new Button(r.fullName());
            name.getStyleClass().add("btn-secondary");
            name.setMaxWidth(Double.MAX_VALUE);
            name.setTooltip(new Tooltip(r.role() + " - " + r.resultText()));
            name.setOnAction(e -> editCell(r, shift));
            box.getChildren().add(name);
            if (finished(date, shift) || r.checkIn() != null) box.getChildren().add(status(r));
        }
        if (box.getChildren().isEmpty() && !finished(date, shift)) {
            Button add = new Button("+");
            add.setStyle("-fx-background-color: transparent; -fx-text-fill: #94A3B8; -fx-cursor: hand;");
            add.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            add.setMinHeight(50);
            add.setOnAction(e -> addStaff(date, shift));
            box.getChildren().add(add);
        }
        return box;
    }

    /** Result of a worked or past session: green tick when fine, red "!" when something is wrong. */
    private Label status(AttendanceRecord r) {
        boolean problem = !r.issues().isEmpty();
        boolean done = "COMPLETED".equals(r.sessionStatus());
        String mark = problem ? "! " : done ? "\u2714 " : "";
        String color = problem ? "#DC2626" : done ? "#16A34A" : "#1E40AF";
        Label label = new Label(mark + r.resultText());
        label.setWrapText(true);
        label.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");
        return label;
    }

    private boolean finished(LocalDate date, ScheduleDAO.Shift shift) {
        return date.isBefore(LocalDate.now())
                || date.equals(LocalDate.now()) && LocalTime.now().isAfter(shift.end());
    }

    private ScheduleDAO.Employee chooseStaff(String header, int excludedId) {
        List<ScheduleDAO.Employee> options = staff.stream().filter(s -> s.id() != excludedId).toList();
        if (options.isEmpty()) {
            FxUtil.info("No active staff available.");
            return null;
        }
        ChoiceDialog<ScheduleDAO.Employee> dialog = new ChoiceDialog<>(options.get(0), options);
        dialog.setTitle("Staff List");
        dialog.setHeaderText(header);
        dialog.setContentText("Staff:");
        return dialog.showAndWait().orElse(null);
    }

    private String describe(ScheduleDAO.Shift shift, LocalDate date) {
        return shift.name() + " on " + FxUtil.DATE.format(date);
    }

    private void addStaff(LocalDate date, ScheduleDAO.Shift shift) {
        ScheduleDAO.Employee chosen = chooseStaff("Add staff to " + describe(shift, date), -1);
        if (chosen != null && FxUtil.confirm("Add " + chosen.name() + " to " + describe(shift, date) + "?")) {
            save(List.of(date), shift, chosen.id(), false, null);
        }
    }

    private void editCell(AttendanceRecord r, ScheduleDAO.Shift shift) {
        if (finished(r.workDate(), shift) || r.checkIn() != null) {
            if (FxUtil.confirm(r.fullName() + "\n" + describe(shift, r.workDate()) + "\nStatus: " + r.resultText()
                    + "\n\nGo to the attendance details of this shift?")) {
                AttendanceNav.openAttendance(r);
            }
            return;
        }
        ButtonType change = new ButtonType("Change staff");
        ButtonType remove = new ButtonType("Remove staff");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "", change, remove, ButtonType.CANCEL);
        alert.setHeaderText(r.fullName() + " - " + describe(shift, r.workDate()));
        ButtonType answer = alert.showAndWait().orElse(ButtonType.CANCEL);
        if (answer == change) {
            ScheduleDAO.Employee chosen = chooseStaff("Replace " + r.fullName(), r.staffId());
            if (chosen != null && FxUtil.confirm("Replace " + r.fullName() + " with " + chosen.name() + "?")) {
                save(List.of(r.workDate()), shift, chosen.id(), true, null);
            }
        } else if (answer == remove && FxUtil.confirm("Remove " + r.fullName() + " from this shift?")) {
            FxUtil.run(() -> dao.cancel(r.scheduleId(), "Removed by manager",
                    UserSession.getInstance().getStaffId()));
            render();
        }
    }

    @FXML
    private void handleCreate() {
        ScheduleDAO.Shift shift = shiftBox.getValue();
        ScheduleDAO.Employee employee = employeeBox.getValue();
        if (shift == null || employee == null) {
            FxUtil.info("Select a shift and a staff member.");
            return;
        }
        String note = noteField.getText() == null || noteField.getText().isBlank() ? null : noteField.getText().trim();
        if (note != null && note.length() > 255) {
            FxUtil.info("Note can be at most 255 characters.");
            return;
        }
        YearMonth month = months.get(monthBox.getSelectionModel().getSelectedIndex());
        int week = weekBox.getSelectionModel().getSelectedIndex();
        int day = dayBox.getSelectionModel().getSelectedIndex();
        List<LocalDate> dates = new ArrayList<>();
        if (week > 0 && day > 0) {
            dates.add(dayDates.get(day - 1));
        } else {
            for (LocalDate monday : week > 0 ? List.of(weekStarts.get(week - 1)) : weekStarts) {
                for (int d = 0; d < 7; d++) dates.add(monday.plusDays(d));
            }
        }
        dates.removeIf(date -> finished(date, shift));
        if (dates.isEmpty()) {
            FxUtil.info("There are no upcoming dates in this selection.");
            return;
        }
        FxUtil.run(() -> {
            List<String> conflicts = dao.conflicts(dates, shift.id(), employee.id());
            boolean replace = false;
            if (!conflicts.isEmpty()) {
                ButtonType yes = new ButtonType("Replace", ButtonBar.ButtonData.YES);
                ButtonType empty = new ButtonType("Fill empty only", ButtonBar.ButtonData.OTHER);
                Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "", yes, empty, ButtonType.CANCEL);
                alert.setHeaderText("Some shifts are already assigned.\nReplace with " + employee.name() + "?");
                TextArea list = new TextArea(String.join("\n", conflicts));
                list.setEditable(false);
                list.setPrefRowCount(Math.min(conflicts.size() + 1, 10));
                alert.getDialogPane().setContent(list);
                ButtonType answer = alert.showAndWait().orElse(ButtonType.CANCEL);
                if (answer == ButtonType.CANCEL) return;
                replace = answer == yes;
            } else if (!FxUtil.confirm("Add " + employee.name() + " to " + dates.size() + " shift(s)?")) {
                return;
            }
            shown = month;
            save(dates, shift, employee.id(), replace, note);
        });
    }

    private void save(List<LocalDate> dates, ScheduleDAO.Shift shift, int staffId, boolean replace, String note) {
        FxUtil.run(() -> {
            var result = dao.assign(dates, shift, staffId, replace, note, UserSession.getInstance().getStaffId());
            FxUtil.info("Saved " + result.saved() + " shift(s)."
                    + (result.skipped().isEmpty() ? "" : "\nSkipped:\n" + String.join("\n", result.skipped())));
        });
        render();
    }

    @FXML
    private void previousMonth() {
        shown = shown.minusMonths(1);
        render();
    }

    @FXML
    private void nextMonth() {
        shown = shown.plusMonths(1);
        render();
    }
}
