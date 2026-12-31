package com.pharmio.controller;

import com.pharmio.service.EmployeeService;
import com.pharmio.dao.EmployeeDAO.Employee;
import com.pharmio.util.FxUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;

import java.time.LocalDate;

public class EmployeeManagementController {

    @FXML
    private TextField searchField;
    @FXML
    private TableView<Employee> table;
    @FXML
    private Pagination pagination;

    private final EmployeeService service = new EmployeeService();
    private final ObservableList<Employee> data = FXCollections.observableArrayList();
    private FilteredList<Employee> filtered;
    private static final int PAGE_SIZE = 10;

    @FXML
    public void initialize() {
        FxUtil.column(table, "Code", Employee::code);
        FxUtil.column(table, "Full Name", Employee::fullName);
        FxUtil.column(table, "Role", Employee::role);
        FxUtil.column(table, "Phone", Employee::phone);
        FxUtil.column(table, "Email", Employee::email);
        FxUtil.column(table, "Hired", e -> e.dateHired() == null ? "" : FxUtil.DATE.format(e.dateHired()));
        FxUtil.column(table, "Status", e -> e.active() ? "Active" : "Inactive");
        colorStatusColumn();
        filtered = new FilteredList<>(data);
        searchField.textProperty().addListener((o, a, text) -> filtered.setPredicate(
                e -> (e.fullName() + " " + e.username()).toLowerCase().contains(text.trim().toLowerCase())));
        filtered.addListener((javafx.collections.ListChangeListener<Employee>) change -> refreshPagination());
        pagination.setPageFactory(this::createPage);
        refreshPagination();
        load();
    }

    private Region createPage(int pageIndex) {
        int from = pageIndex * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, filtered.size());
        table.setItems(FXCollections.observableArrayList(
                from < to ? filtered.subList(from, to) : java.util.List.of()));
        // The table is already placed in the FXML layout. Pagination only controls
        // the active page; returning the table here would render a second table
        // inside Pagination and overlap the original header.
        return new Region();
    }

    private void refreshPagination() {
        if (pagination == null || filtered == null) return;
        int pages = Math.max(1, (int) Math.ceil(filtered.size() / (double) PAGE_SIZE));
        int current = Math.min(pagination.getCurrentPageIndex(), pages - 1);
        pagination.setPageCount(pages);
        pagination.setCurrentPageIndex(current);
        createPage(current);
    }

    /** Same status colors as the User Accounts page. */
    @SuppressWarnings("unchecked")
    private void colorStatusColumn() {
        TableColumn<Employee, String> status = (TableColumn<Employee, String>) table.getColumns()
                .get(table.getColumns().size() - 1);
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
        FxUtil.run(() -> data.setAll(service.findAll()));
    }

    private Employee selected() {
        Employee e = table.getSelectionModel().getSelectedItem();
        if (e == null)
            FxUtil.info("Please select a staff member.");
        return e;
    }

    @FXML
    private void handleCreate() {
        showForm(null);
    }

    @FXML
    private void handleUpdate() {
        Employee e = selected();
        if (e != null)
            showForm(e);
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
        ComboBox<String> role = new ComboBox<>(FXCollections.observableArrayList(EmployeeService.ROLES));
        role.setValue(edit ? old.role() : "Pharmacist");
        TextField username = new TextField(edit ? old.username() : "");
        username.setDisable(edit);
        PasswordField password = new PasswordField();

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        String[] labels = { "Full name *", "Gender", "Date of birth", "Phone *", "Email", "Address",
                "Date hired *", "Role *", "Username *", "Password * (min 6)" };
        Control[] fields = { name, gender, dob, phone, email, address, hired, role, username, password };
        for (int i = 0; i < (edit ? 9 : 10); i++) {
            grid.addRow(i, new Label(labels[i]), fields[i]);
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(edit ? "Update Employee" : "Create Employee");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        // Keep the dialog open when input is invalid or saving fails
        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(ActionEvent.ACTION, event -> {
            try {
                Employee e = new Employee(edit ? old.accountId() : 0, edit ? old.staffId() : 0,
                        edit ? old.code() : null, blankToNull(username.getText()), blankToNull(name.getText()),
                        role.getValue(), gender.getValue(), dob.getValue(), blankToNull(phone.getText()),
                        blankToNull(email.getText()), blankToNull(address.getText()), hired.getValue(), true);
                if (edit)
                    service.update(e);
                else
                    service.create(e, password.getText());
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
        if (e == null)
            return;
        TextInputDialog dialog = new TextInputDialog();
        dialog.setHeaderText("New password for " + e.username() + " (at least 6 characters)");
        dialog.showAndWait().ifPresent(pwd -> FxUtil.run(() -> {
            service.resetPassword(e, pwd);
            FxUtil.info("Password updated.");
        }));
    }

    @FXML
    private void handleToggle() {
        Employee e = selected();
        if (e != null && FxUtil.confirm((e.active() ? "Deactivate " : "Activate ") + e.fullName() + "?")) {
            FxUtil.run(() -> service.setActive(e, !e.active()));
            load();
        }
    }
}
