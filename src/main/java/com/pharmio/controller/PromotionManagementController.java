package com.pharmio.controller;

import com.pharmio.model.PromotionView;
import com.pharmio.model.entity.Promotion;
import com.pharmio.service.PromotionService;
import com.pharmio.util.TablePaginationHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Controller for Manage Promotional Campaigns (UC15 — Manager):
 * - Create New Campaign (supports Percentage with optional max discount cap, or FixedAmount)
 * - Update Campaign
 * - Activate / Deactivate Campaign (with confirmation prompt)
 * - Delete Campaign (blocks deletion if used in any Invoice, per BR-20)
 */
public class PromotionManagementController {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final PromotionService service = new PromotionService();

    // KPI Cards
    @FXML private Label kpiTotal;
    @FXML private Label kpiRunning;
    @FXML private Label kpiScheduled;
    @FXML private Label kpiUsed;

    // Toolbar & Filters
    @FXML private TextField searchField;
    @FXML private ComboBox<String> typeFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Button createBtn;

    // Action Bar
    @FXML private Label selectionHintLabel;
    @FXML private Button detailsBtn;
    @FXML private Button updateBtn;
    @FXML private Button toggleStatusBtn;
    @FXML private Button deleteBtn;

    // Table
    @FXML private TableView<PromotionView> promotionTable;
    @FXML private Pagination pagination;
    @FXML private TableColumn<PromotionView, String> codeCol;
    @FXML private TableColumn<PromotionView, String> nameCol;
    @FXML private TableColumn<PromotionView, String> typeCol;
    @FXML private TableColumn<PromotionView, String> discountCol;
    @FXML private TableColumn<PromotionView, String> maxCapCol;
    @FXML private TableColumn<PromotionView, String> minInvoiceCol;
    @FXML private TableColumn<PromotionView, String> startCol;
    @FXML private TableColumn<PromotionView, String> endCol;
    @FXML private TableColumn<PromotionView, Number> usedCol;
    @FXML private TableColumn<PromotionView, String> statusCol;
    @FXML private TableColumn<PromotionView, String> validityCol;

    private final ObservableList<PromotionView> masterData = FXCollections.observableArrayList();
    private FilteredList<PromotionView> filteredData;

    @FXML
    public void initialize() {
        setupFilters();
        setupTable();
        setupSelectionListener();
        loadData();
    }

    private void setupFilters() {
        typeFilter.setItems(FXCollections.observableArrayList("All Types", "Percentage", "FixedAmount"));
        typeFilter.setValue("All Types");

        statusFilter.setItems(FXCollections.observableArrayList(
                "All Status", "Active", "Inactive", "Running", "Scheduled", "Expired"
        ));
        statusFilter.setValue("All Status");

        searchField.textProperty().addListener((obs, o, n) -> applyFilters());
        typeFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
    }

    private void setupTable() {
        codeCol.setCellValueFactory(c -> c.getValue().promotionCodeProperty());
        nameCol.setCellValueFactory(c -> c.getValue().programNameProperty());
        typeCol.setCellValueFactory(c -> c.getValue().discountTypeProperty());
        discountCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFormattedDiscount()));
        maxCapCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFormattedMaxCap()));
        minInvoiceCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFormattedMinInvoice()));
        startCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStartDateFormatted()));
        endCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEndDateFormatted()));
        usedCol.setCellValueFactory(c -> c.getValue().usageCountProperty());
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatusText()));
        validityCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getValidityState()));

        typeCol.setCellFactory(col -> badgeCell(val -> "Percentage".equals(val) ? "badge-info" : "badge-neutral"));
        statusCol.setCellFactory(col -> badgeCell(val -> "Active".equals(val) ? "badge-success" : "badge-danger"));
        validityCol.setCellFactory(col -> badgeCell(val -> switch (val) {
            case "Running" -> "badge-success";
            case "Scheduled" -> "badge-warning";
            case "Expired" -> "badge-danger";
            default -> "badge-neutral";
        }));

        filteredData = new FilteredList<>(masterData, p -> true);
        TablePaginationHelper.bind(promotionTable, pagination, filteredData, TablePaginationHelper.DEFAULT_PAGE_SIZE);
    }

    private void setupSelectionListener() {
        promotionTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean has = newSel != null;
            detailsBtn.setDisable(!has);
            updateBtn.setDisable(!has);
            toggleStatusBtn.setDisable(!has);
            deleteBtn.setDisable(!has);

            if (has) {
                String usageText = newSel.getUsageCount() > 0
                        ? " • Used in " + newSel.getUsageCount() + " invoice(s)"
                        : " • Not yet used";
                selectionHintLabel.setText("Selected: " + newSel.getProgramName()
                        + " (" + newSel.getPromotionCode() + ")" + usageText);
                toggleStatusBtn.setText(newSel.isActive() ? "Deactivate" : "Activate");
                toggleStatusBtn.getStyleClass().removeAll("btn-danger-outline", "btn-success");
                toggleStatusBtn.getStyleClass().add(newSel.isActive() ? "btn-danger-outline" : "btn-success");
            } else {
                selectionHintLabel.setText("Select a promotional campaign to update, activate/deactivate, or delete.");
                toggleStatusBtn.setText("Deactivate");
                toggleStatusBtn.getStyleClass().removeAll("btn-danger-outline", "btn-success");
                toggleStatusBtn.getStyleClass().add("btn-danger-outline");
            }
        });
    }

    private void loadData() {
        try {
            List<PromotionView> list = service.getAllPromotions();
            masterData.setAll(list);
            updateKpis(list);
            applyFilters();
        } catch (Exception e) {
            showError("Failed to load promotional campaigns: " + e.getMessage());
        }
    }

    private void updateKpis(List<PromotionView> list) {
        long running = list.stream().filter(p -> "Running".equals(p.getValidityState())).count();
        long scheduled = list.stream().filter(p -> "Scheduled".equals(p.getValidityState())).count();
        long used = list.stream().filter(p -> p.getUsageCount() > 0).count();

        kpiTotal.setText(String.valueOf(list.size()));
        kpiRunning.setText(String.valueOf(running));
        kpiScheduled.setText(String.valueOf(scheduled));
        kpiUsed.setText(String.valueOf(used));
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String type = typeFilter.getValue();
        String status = statusFilter.getValue();

        filteredData.setPredicate(p -> {
            boolean matchesQuery = query.isEmpty()
                    || p.getPromotionCode().toLowerCase().contains(query)
                    || p.getProgramName().toLowerCase().contains(query)
                    || p.getDescription().toLowerCase().contains(query);
            boolean matchesType = type == null || "All Types".equals(type) || p.getDiscountType().equals(type);
            boolean matchesStatus = status == null || "All Status".equals(status)
                    || p.getStatusText().equals(status)
                    || p.getValidityState().equals(status);
            return matchesQuery && matchesType && matchesStatus;
        });
    }

    @FXML
    private void handleClearFilters() {
        searchField.clear();
        typeFilter.setValue("All Types");
        statusFilter.setValue("All Status");
    }

    @FXML
    private void handleCreateCampaign() {
        showCampaignFormDialog(null);
    }

    @FXML
    private void handleUpdateCampaign() {
        PromotionView selected = promotionTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            showCampaignFormDialog(selected);
        }
    }

    @FXML
    private void handleViewDetails() {
        PromotionView p = promotionTable.getSelectionModel().getSelectedItem();
        if (p == null) return;

        Alert details = new Alert(Alert.AlertType.INFORMATION);
        details.setTitle("Campaign Details");
        details.setHeaderText(p.getProgramName() + " (" + p.getPromotionCode() + ")");
        details.setContentText(
                "Discount Type: " + p.getDiscountType() + "\n"
                        + "Discount Value: " + p.getFormattedDiscount() + "\n"
                        + "Max Discount Cap: " + p.getFormattedMaxCap() + "\n"
                        + "Minimum Invoice Amount: " + p.getFormattedMinInvoice() + "\n"
                        + "Valid From: " + p.getStartDateFormatted() + "\n"
                        + "Valid Until: " + p.getEndDateFormatted() + "\n"
                        + "Status: " + p.getStatusText() + " (" + p.getValidityState() + ")\n"
                        + "Invoices Using Campaign: " + p.getUsageCount() + "\n\n"
                        + "Description:\n" + (p.getDescription().isBlank() ? "(No description)" : p.getDescription())
        );
        details.showAndWait();
    }

    @FXML
    private void handleToggleStatus() {
        PromotionView p = promotionTable.getSelectionModel().getSelectedItem();
        if (p == null) return;

        boolean nextActive = !p.isActive();
        String actionWord = nextActive ? "Activate" : "Deactivate";
        String note = nextActive
                ? "The campaign will be eligible at POS during its valid date range."
                : "POS will reject this promotion code until it is reactivated.";

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                actionWord + " campaign \"" + p.getProgramName() + "\" (" + p.getPromotionCode() + ")?\n\n" + note,
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Status Change");
        confirm.setHeaderText(actionWord + " Promotional Campaign");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    service.setPromotionStatus(p.getPromotionId(), nextActive);
                    loadData();
                    showInfo("Status Updated",
                            "Campaign \"" + p.getPromotionCode() + "\" is now " + (nextActive ? "Active." : "Inactive."));
                } catch (Exception e) {
                    showError("Failed to update campaign status: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleDeleteCampaign() {
        PromotionView p = promotionTable.getSelectionModel().getSelectedItem();
        if (p == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete promotional campaign \"" + p.getProgramName() + "\" (" + p.getPromotionCode() + ")?\n"
                        + "This action cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Deletion");
        confirm.setHeaderText("Delete Promotional Campaign");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    service.deletePromotion(p);
                    loadData();
                    showInfo("Campaign Deleted",
                            "Promotional campaign \"" + p.getPromotionCode() + "\" was deleted successfully.");
                } catch (IllegalStateException e) {
                    Alert warn = new Alert(Alert.AlertType.WARNING, e.getMessage(), ButtonType.OK);
                    warn.setTitle("Cannot Delete Campaign");
                    warn.setHeaderText("Campaign Is Used in Invoices");
                    warn.showAndWait();
                } catch (Exception e) {
                    showError("Failed to delete campaign: " + e.getMessage());
                }
            }
        });
    }

    private void showCampaignFormDialog(PromotionView existing) {
        boolean isEdit = existing != null;

        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Update Promotional Campaign" : "Create Promotional Campaign");
        dialog.setHeaderText(isEdit
                ? "Edit campaign: " + existing.getPromotionCode()
                : "Enter promotional campaign details");

        ButtonType saveBtnType = new ButtonType(isEdit ? "Save Changes" : "Save Campaign", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        VBox wrapper = new VBox(12);
        wrapper.setPadding(new Insets(16, 20, 10, 20));
        wrapper.setPrefWidth(540);

        Label errorLabel = new Label();
        errorLabel.getStyleClass().add("text-error");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        ColumnConstraints c0 = new ColumnConstraints();
        c0.setPercentWidth(34);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(66);
        grid.getColumnConstraints().addAll(c0, c1);

        TextField codeField = new TextField(isEdit ? existing.getPromotionCode() : "");
        codeField.setPromptText("e.g. SUMMER10, TET2027");

        TextField nameField = new TextField(isEdit ? existing.getProgramName() : "");
        nameField.setPromptText("e.g. Summer Health Discount");

        TextArea descArea = new TextArea(isEdit ? existing.getDescription() : "");
        descArea.setPromptText("Optional campaign notes (max 255 characters)");
        descArea.setPrefRowCount(2);
        descArea.setWrapText(true);

        ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList(PromotionService.DISCOUNT_TYPES));
        typeBox.setMaxWidth(Double.MAX_VALUE);
        typeBox.setValue(isEdit ? existing.getDiscountType() : PromotionService.TYPE_PERCENTAGE);

        Label valueLabel = new Label("Discount Value (%) *");
        TextField valueField = new TextField(isEdit
                ? existing.getDiscountValue().stripTrailingZeros().toPlainString()
                : "");
        valueField.setPromptText("e.g. 10");

        Label maxCapLabel = new Label("Max Discount Cap (VNĐ)");
        TextField maxCapField = new TextField(isEdit && existing.getMaxDiscountAmount() != null
                ? existing.getMaxDiscountAmount().stripTrailingZeros().toPlainString()
                : "");
        maxCapField.setPromptText("Optional cap (for Percentage only)");

        TextField minInvoiceField = new TextField(isEdit
                ? existing.getMinInvoiceAmount().stripTrailingZeros().toPlainString()
                : "0");
        minInvoiceField.setPromptText("0");

        DatePicker startDatePicker = new DatePicker(isEdit && existing.getStartDate() != null
                ? existing.getStartDate().toLocalDate()
                : LocalDate.now());
        TextField startTimeField = new TextField(isEdit && existing.getStartDate() != null
                ? existing.getStartDate().toLocalTime().format(TIME_FMT)
                : "00:00");
        startTimeField.setPrefWidth(80);
        startTimeField.setPromptText("HH:mm");
        HBox startBox = new HBox(8, startDatePicker, startTimeField);
        HBox.setHgrow(startDatePicker, Priority.ALWAYS);
        startDatePicker.setMaxWidth(Double.MAX_VALUE);

        DatePicker endDatePicker = new DatePicker(isEdit && existing.getEndDate() != null
                ? existing.getEndDate().toLocalDate()
                : LocalDate.now().plusDays(30));
        TextField endTimeField = new TextField(isEdit && existing.getEndDate() != null
                ? existing.getEndDate().toLocalTime().format(TIME_FMT)
                : "23:59");
        endTimeField.setPrefWidth(80);
        endTimeField.setPromptText("HH:mm");
        HBox endBox = new HBox(8, endDatePicker, endTimeField);
        HBox.setHgrow(endDatePicker, Priority.ALWAYS);
        endDatePicker.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> statusBox = new ComboBox<>(FXCollections.observableArrayList("Active", "Inactive"));
        statusBox.setMaxWidth(Double.MAX_VALUE);
        statusBox.setValue(isEdit ? existing.getStatusText() : "Active");

        // UC15 branch: Discount type == Percentage? Enable max discount cap; otherwise disable & clear
        Runnable syncDiscountTypeUI = () -> {
            boolean isPct = PromotionService.TYPE_PERCENTAGE.equals(typeBox.getValue());
            valueLabel.setText(isPct ? "Discount Value (%) *" : "Discount Value (VNĐ) *");
            valueField.setPromptText(isPct ? "1 - 100" : "e.g. 20000");
            maxCapField.setDisable(!isPct);
            maxCapLabel.setDisable(!isPct);
            if (!isPct) {
                maxCapField.clear();
            }
        };
        typeBox.valueProperty().addListener((obs, o, n) -> syncDiscountTypeUI.run());
        syncDiscountTypeUI.run();

        int row = 0;
        grid.add(new Label("Promotion Code *"), 0, row);
        grid.add(codeField, 1, row++);
        grid.add(new Label("Campaign Name *"), 0, row);
        grid.add(nameField, 1, row++);
        grid.add(new Label("Discount Type *"), 0, row);
        grid.add(typeBox, 1, row++);
        grid.add(valueLabel, 0, row);
        grid.add(valueField, 1, row++);
        grid.add(maxCapLabel, 0, row);
        grid.add(maxCapField, 1, row++);
        grid.add(new Label("Min Invoice (VNĐ) *"), 0, row);
        grid.add(minInvoiceField, 1, row++);
        grid.add(new Label("Start Date & Time *"), 0, row);
        grid.add(startBox, 1, row++);
        grid.add(new Label("End Date & Time *"), 0, row);
        grid.add(endBox, 1, row++);
        grid.add(new Label("Status *"), 0, row);
        grid.add(statusBox, 1, row++);
        grid.add(new Label("Description"), 0, row);
        grid.add(descArea, 1, row);

        wrapper.getChildren().addAll(grid, errorLabel);
        dialog.getDialogPane().setContent(wrapper);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveBtnType);
        saveButton.getStyleClass().add("btn-primary");
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
            try {
                Promotion promo = new Promotion();
                if (isEdit) {
                    promo.setPromotionId(existing.getPromotionId());
                }
                promo.setPromotionCode(codeField.getText());
                promo.setProgramName(nameField.getText());
                promo.setDescription(descArea.getText());
                promo.setDiscountType(typeBox.getValue());
                promo.setDiscountValue(parseDecimal(valueField.getText(), "Discount value"));

                String capText = maxCapField.getText() == null ? "" : maxCapField.getText().trim();
                if (PromotionService.TYPE_PERCENTAGE.equals(typeBox.getValue()) && !capText.isEmpty()) {
                    promo.setMaxDiscountAmount(parseDecimal(capText, "Max discount cap"));
                } else {
                    promo.setMaxDiscountAmount(null);
                }

                String minText = minInvoiceField.getText() == null ? "" : minInvoiceField.getText().trim();
                promo.setMinInvoiceAmount(minText.isEmpty()
                        ? BigDecimal.ZERO
                        : parseDecimal(minText, "Minimum invoice amount"));

                LocalDate startDate = startDatePicker.getValue();
                LocalDate endDate = endDatePicker.getValue();
                if (startDate == null || endDate == null) {
                    throw new IllegalArgumentException("Both start date and end date are required.");
                }
                LocalTime startTime = parseTime(startTimeField.getText(), "Start time");
                LocalTime endTime = parseTime(endTimeField.getText(), "End time");
                promo.setStartDate(LocalDateTime.of(startDate, startTime));
                promo.setEndDate(LocalDateTime.of(endDate, endTime));
                promo.setStatus("Active".equals(statusBox.getValue()));

                if (isEdit) {
                    service.updatePromotion(promo);
                } else {
                    service.createPromotion(promo);
                }
            } catch (IllegalArgumentException ex) {
                showInlineError(errorLabel, ex.getMessage());
                event.consume();
            } catch (Exception ex) {
                showInlineError(errorLabel, "Database error: " + ex.getMessage());
                event.consume();
            }
        });

        dialog.setResultConverter(btn -> btn == saveBtnType);
        Optional<Boolean> result = dialog.showAndWait();
        if (result.isPresent() && result.get()) {
            loadData();
            showInfo(isEdit ? "Campaign Updated" : "Campaign Created",
                    isEdit
                            ? "Promotional campaign updated successfully."
                            : "New promotional campaign created successfully.");
        }
    }

    private BigDecimal parseDecimal(String raw, String fieldName) {
        String cleaned = raw == null ? "" : raw.trim().replace(",", "");
        if (cleaned.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid number.");
        }
    }

    private LocalTime parseTime(String raw, String fieldName) {
        String cleaned = raw == null ? "" : raw.trim();
        if (cleaned.isEmpty()) {
            return LocalTime.MIDNIGHT;
        }
        try {
            return LocalTime.parse(cleaned, TIME_FMT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(fieldName + " must use HH:mm format (e.g. 08:30 or 23:59).");
        }
    }

    private void showInlineError(Label label, String msg) {
        label.setText(msg);
        label.setVisible(true);
        label.setManaged(true);
    }

    private <T> TableCell<T, String> badgeCell(Function<String, String> styleMapper) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isBlank()) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label badge = new Label(item);
                    badge.getStyleClass().add(styleMapper.apply(item));
                    setText(null);
                    setGraphic(badge);
                }
            }
        };
    }

    private void showInfo(String header, String content) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, content);
        a.setTitle("Promotional Campaigns");
        a.setHeaderText(header);
        a.showAndWait();
    }

    private void showError(String content) {
        Alert a = new Alert(Alert.AlertType.ERROR, content);
        a.setTitle("Promotional Campaigns Error");
        a.setHeaderText("Operation Failed");
        a.showAndWait();
    }
}
