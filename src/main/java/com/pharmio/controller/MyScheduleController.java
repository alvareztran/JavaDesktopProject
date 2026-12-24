package com.pharmio.controller;

import com.pharmio.dao.AttendanceDAO;
import com.pharmio.dao.ScheduleDAO;
import com.pharmio.model.AttendanceRecord;
import com.pharmio.model.UserSession;
import com.pharmio.util.FxUtil;
import com.pharmio.util.ScheduleGrid;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;

/** Personal schedule and attendance history of the signed-in staff member. */
public class MyScheduleController {

    @FXML private Label monthLabel;
    @FXML private VBox weeksBox;
    @FXML private DatePicker fromPicker, toPicker;
    @FXML private TableView<AttendanceRecord> historyTable;

    private final AttendanceDAO dao = new AttendanceDAO();
    private final UserSession session = UserSession.getInstance();
    private List<ScheduleDAO.Shift> shifts = List.of();
    private YearMonth shown = YearMonth.now();

    @FXML
    public void initialize() {
        FxUtil.run(() -> shifts = new ScheduleDAO().shifts());
        FxUtil.column(historyTable, "Date", r -> FxUtil.DATE.format(r.workDate()));
        FxUtil.column(historyTable, "Shift", AttendanceRecord::shiftTime);
        FxUtil.column(historyTable, "Check-in", AttendanceRecord::checkInText);
        FxUtil.column(historyTable, "Check-out", AttendanceRecord::checkOutText);
        FxUtil.column(historyTable, "Worked", AttendanceRecord::workedText);
        FxUtil.column(historyTable, "Status", AttendanceRecord::resultText);
        FxUtil.column(historyTable, "Manager note", AttendanceRecord::notes);
        historyTable.setPlaceholder(new Label("No attendance history in this period."));
        fromPicker.setValue(LocalDate.now().minusMonths(3));
        toPicker.setValue(LocalDate.now());
        render();
        loadHistory();
    }

    private void render() {
        monthLabel.setText(ScheduleGrid.MONTH.format(shown) + " - My Schedule");
        FxUtil.run(() -> {
            List<LocalDate> weeks = ScheduleGrid.weeks(shown);
            List<AttendanceRecord> records = dao
                    .find(weeks.get(0), weeks.get(weeks.size() - 1).plusDays(6), session.getStaffId())
                    .stream().filter(r -> !"CANCELLED".equals(r.sessionStatus())).toList();
            weeksBox.getChildren().clear();
            for (int i = 0; i < weeks.size(); i++) {
                LocalDate monday = weeks.get(i);
                // Weeks without any assigned shift are hidden
                boolean assigned = records.stream().anyMatch(r ->
                        !r.workDate().isBefore(monday) && !r.workDate().isAfter(monday.plusDays(6)));
                if (assigned) {
                    weeksBox.getChildren().add(ScheduleGrid.week(ScheduleGrid.weekTitle(i + 1, monday),
                            monday, shifts, (date, shift) -> cell(records, date, shift)));
                }
            }
            if (weeksBox.getChildren().isEmpty()) {
                Label empty = new Label("No shifts assigned this month.");
                empty.getStyleClass().add("text-secondary");
                weeksBox.getChildren().add(empty);
            }
        });
    }

    private Node cell(List<AttendanceRecord> records, LocalDate date, ScheduleDAO.Shift shift) {
        AttendanceRecord r = records.stream()
                .filter(x -> x.workDate().equals(date) && x.shiftName().equals(shift.name()))
                .findFirst().orElse(null);
        if (r == null) return null;
        VBox box = new VBox(4);
        box.setAlignment(Pos.CENTER);
        String status = r.sessionStatus();
        if ("OPEN".equals(status) && !r.dayPassed()) {
            Button checkOut = button("Check-out", "btn-danger-outline", this::handleCheckOut);
            checkOut.setStyle("-fx-text-fill: #DC2626; -fx-border-color: #DC2626; -fx-font-weight: bold;");
            box.getChildren().add(checkOut);
        } else if ("SCHEDULED".equals(status) && date.equals(LocalDate.now())) {
            box.getChildren().add(button("Check-in", "btn-success", () -> {
                if (!FxUtil.confirm("Do you want to check in to " + r.shiftTime() + "?")) return;
                FxUtil.run(() -> dao.checkIn(r.scheduleId(), session.getStaffId(), session.getUsername()));
                refresh();
            }));
        } else {
            String style = switch (r.resultText()) {
                case "Completed" -> "badge-success";
                case "Assigned" -> "badge-info";
                case "Absent", "Missing check-out" -> "badge-danger";
                default -> "badge-warning";
            };
            Label badge = new Label(r.resultText());
            badge.getStyleClass().add(style);
            badge.setWrapText(true);
            box.getChildren().add(badge);
        }
        Hyperlink details = new Hyperlink("Details");
        details.setOnAction(e -> FxUtil.info(FxUtil.DATE.format(r.workDate()) + " - " + r.shiftTime()
                + "\nStatus: " + r.resultText()
                + "\nCheck-in: " + r.checkInText() + "\nCheck-out: " + r.checkOutText()
                + "\nWorked: " + r.workedText()
                + "\nManager note: " + (r.notes() == null ? "" : r.notes())));
        box.getChildren().add(details);
        return box;
    }

    private Button button(String text, String style, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add(style);
        b.setOnAction(e -> action.run());
        return b;
    }

    private void refresh() {
        render();
        loadHistory();
    }

    private void handleCheckOut() {
        if (!FxUtil.confirm("Do you want to check out now?\nYou cannot check in to this shift again.")) return;
        FxUtil.run(() -> dao.checkOut(session.getStaffId(), session.getUsername()));
        refresh();
    }

    @FXML
    private void loadHistory() {
        if (fromPicker.getValue() == null || toPicker.getValue() == null) return;
        FxUtil.run(() -> historyTable.getItems().setAll(
                dao.find(fromPicker.getValue(), toPicker.getValue(), session.getStaffId()).stream()
                        .filter(r -> r.checkIn() != null || "ABSENT".equals(r.sessionStatus()))
                        .sorted(Comparator.comparing(AttendanceRecord::workDate).reversed())
                        .toList()));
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
