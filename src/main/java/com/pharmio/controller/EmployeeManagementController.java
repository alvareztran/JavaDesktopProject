package com.pharmio.controller;

import com.pharmio.dao.EmployeeDAO;
import com.pharmio.dao.EmployeeDAO.Employee;
import com.pharmio.util.FxUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;

public class EmployeeManagementController {

    @FXML private TextField searchField;
    @FXML private TableView<Employee> table;

    private final EmployeeDAO dao = new EmployeeDAO();
    private final ObservableList<Employee> data = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        FxUtil.column(table, "Code", Employee::code);
        FxUtil.column(table, "Full Name", Employee::fullName);
        FxUtil.column(table, "Username", Employee::username);
        FxUtil.column(table, "Role", Employee::role);
        FxUtil.column(table, "Phone", Employee::phone);
        FxUtil.column(table, "Email", Employee::email);
        FxUtil.column(table, "Hired", e -> e.dateHired() == null ? "" : FxUtil.DATE.format(e.dateHired()));
        FxUtil.column(table, "Status", e -> e.active() ? "Active" : "Inactive");
        colorStatusColumn();
        FilteredList<Employee> filtered = new FilteredList<>(data);
        searchField.textProperty().addListener((o, a, text) -> filtered.setPredicate(e ->
                (e.fullName() + " " + e.username()).toLowerCase().contains(text.trim().toLowerCase())));
        table.setItems(filtered);
        load();
    }

    /** Same status colors as the User Accounts page. */
    @SuppressWarnings("unchecked")
    private void colorStatusColumn() {
        TableColumn<Employee, String> status =
                (TableColumn<Employee, String>) table.getColumns().get(table.getColumns().size() - 1);
        status.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setStyle(empty || item == null ? ""
                        : "-fx-text-fill: " + ("Active".equals(item) ? "#22A06B" : "#EF4444")
                                + "; -fx-font-weight: bold;");
            }
        });
    }

    private void load() {
        FxUtil.run(() -> data.setAll(dao.findAll()));
    }

    private Employee selected() {
        Employee e = table.getSelectionModel().getSelectedItem();
        if (e == null) FxUtil.info("Please select a staff member.");
        return e;
    }

    @FXML
    private void handleCreate() {
        showForm(null);
    }

    @FXML
    private void handleUpdate() {
        Employee e = selected();
        if (e != null) showForm(e);
    }

    private void showForm(Employee old) {
        boolean edit = old != null;
        TextField name = new TextField(edit ? old.fullName() : "");
        ComboBox<String> gender = new ComboBox<>(FXCollections.observableArrayList("Male", "Female", "Other"));
        gender.setValue(edit ? old.gender() : null);
        DatePicker dob = new DatePicker(edit ? old.dob() : null);
        TextField phone = new TextField(edit ? old.phone() : "");
        TextField email = new TextField(edit ? old.email() : "");
        TextField address = new TextField(edit ? old.address() : "");
        DatePicker hired = new DatePicker(edit ? old.dateHired() : LocalDate.now());
        ComboBox<String> role = new ComboBox<>(FXCollections.observableArrayList(EmployeeDAO.ROLES));
        role.setValue(edit ? old.role() : "Pharmacist");
        TextField username = new TextField(edit ? old.username() : "");
        username.setDisable(edit);
        PasswordField password = new PasswordField();

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        String[] labels = {"Full name *", "Gender", "Date of birth", "Phone *", "Email", "Address",
                "Date hired *", "Role *", "Username *", "Password * (min 6)"};
        Control[] fields = {name, gender, dob, phone, email, address, hired, role, username, password};
        for (int i = 0; i < (edit ? 9 : 10); i++) {
            grid.addRow(i, new Label(labels[i]), fields[i]);
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(edit ? "Update Staff" : "Create Staff");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        // Keep the dialog open when input is invalid or saving fails
        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (name.getText().isBlank() || hired.getValue() == null || username.getText().isBlank()
                        || !phone.getText().trim().matches("0\\d{9}")) {
                    throw new IllegalArgumentException("Fill in all * fields. Phone must be 10 digits starting with 0.");
                }
                if (!edit && password.getText().length() < 6) {
                    throw new IllegalArgumentException("Password must be at least 6 characters.");
                }
                Employee e = new Employee(edit ? old.accountId() : 0, edit ? old.staffId() : 0,
                        edit ? old.code() : null, username.getText().trim(), name.getText().trim(),
                        role.getValue(), gender.getValue(), dob.getValue(), phone.getText().trim(),
                        blankToNull(email.getText()), blankToNull(address.getText()), hired.getValue(), true);
                if (edit) dao.update(e);
                else dao.create(e, password.getText());
            } catch (Exception ex) {
                FxUtil.error(ex.getMessage());
                event.consume();
            }
        });
        dialog.showAndWait();
        load();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    @FXML
    private void handleReset() {
        Employee e = selected();
        if (e == null) return;
        TextInputDialog dialog = new TextInputDialog();
        dialog.setHeaderText("New password for " + e.username() + " (at least 6 characters)");
        dialog.showAndWait().ifPresent(pwd -> FxUtil.run(() -> {
            if (pwd.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
            dao.resetPassword(e, pwd);
            FxUtil.info("Password updated.");
        }));
    }

    @FXML
    private void handleToggle() {
        Employee e = selected();
        if (e != null && FxUtil.confirm((e.active() ? "Deactivate " : "Activate ") + e.fullName() + "?")) {
            FxUtil.run(() -> dao.setActive(e, !e.active()));
            load();
        }
    }
}
