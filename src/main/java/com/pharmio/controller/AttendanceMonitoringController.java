package com.pharmio.controller;

import com.pharmio.service.AttendanceService;
import com.pharmio.service.ScheduleService;
import com.pharmio.dao.ScheduleDAO;
import com.pharmio.model.AttendanceRecord;
import com.pharmio.util.FxUtil;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDate;

public class AttendanceMonitoringController {

    @FXML private DatePicker fromPicker, toPicker;
    @FXML private TextField noteField;
    @FXML private ListView<ScheduleDAO.Employee> staffList;
    @FXML private TableView<AttendanceRecord> table;

    private final AttendanceService service = new AttendanceService();

    @FXML
    public void initialize() {
        FxUtil.attendanceColumns(table);
        fromPicker.setValue(LocalDate.now().minusDays(7));
        toPicker.setValue(LocalDate.now());
        table.getSelectionModel().selectedItemProperty().addListener((o, a, r) ->
                noteField.setText(r == null || r.notes() == null ? "" : r.notes()));
        // A null entry stands for "All staff"
        staffList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ScheduleDAO.Employee staff, boolean empty) {
                super.updateItem(staff, empty);
                setText(empty ? null : staff == null ? "All staff" : staff.name() + "\n" + staff.role());
            }
        });
        staffList.getItems().add(null);
        FxUtil.run(() -> staffList.getItems().addAll(new ScheduleService().employees()));
        staffList.getSelectionModel().selectFirst();
        staffList.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> load());
        load();
    }

    @FXML
    private void load() {
        if (fromPicker.getValue() == null || toPicker.getValue() == null) return;
        ScheduleDAO.Employee staff = staffList.getSelectionModel().getSelectedItem();
        FxUtil.run(() -> table.getItems().setAll(service.find(fromPicker.getValue(), toPicker.getValue(),
                staff == null ? null : staff.id())));
    }

    /** Shows the day of a session picked in the report and selects it. */
    public void focus(AttendanceRecord target) {
        fromPicker.setValue(target.workDate());
        toPicker.setValue(target.workDate());
        staffList.getSelectionModel().selectFirst();
        load();
        table.getItems().stream().filter(r -> r.scheduleId() == target.scheduleId()).findFirst().ifPresent(r -> {
            table.getSelectionModel().select(r);
            table.scrollTo(r);
            javafx.application.Platform.runLater(noteField::requestFocus);
        });
    }

    @FXML
    private void handleSaveNote() {
        AttendanceRecord r = table.getSelectionModel().getSelectedItem();
        if (r == null) {
            FxUtil.info("Select a row first.");
            return;
        }
        FxUtil.run(() -> {
            service.saveNote(r.scheduleId(), noteField.getText());
            load();
            FxUtil.info("Saved. The staff member can see this note.");
        });
    }
}
