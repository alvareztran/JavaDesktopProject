package com.pharmio.controller;

import com.pharmio.dao.SalesDAO;
import com.pharmio.model.sales.InvoiceItemView;
import com.pharmio.model.sales.InvoiceSummary;
import com.pharmio.service.InvoiceExportService;
import com.pharmio.util.PharmacistIcons;
import com.pharmio.util.SalesFormatUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.File;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for Sales History lookup, invoice detail inspection, visual invoice re-export, and quick return creation.
 */
public class SalesHistoryController {

    private final SalesDAO salesDAO = new SalesDAO();
    private final InvoiceExportService exportService = new InvoiceExportService();

    private final ObservableList<InvoiceSummary> invoices = FXCollections.observableArrayList();
    private final ObservableList<InvoiceItemView> selectedItems = FXCollections.observableArrayList();

    @FXML private TextField searchField;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private ComboBox<String> paymentFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private CheckBox rxOnlyCheck;
    @FXML private Button searchBtn;
    @FXML private Label summaryStatsLabel;
    @FXML private Label selectionHintLabel;
    @FXML private Button exportInvoiceBtn;
    @FXML private Button createReturnBtn;

    @FXML private TableView<InvoiceSummary> invoiceTable;
    @FXML private TableColumn<InvoiceSummary, String> codeCol;
    @FXML private TableColumn<InvoiceSummary, String> dateCol;
    @FXML private TableColumn<InvoiceSummary, String> customerCol;
    @FXML private TableColumn<InvoiceSummary, String> staffCol;
    @FXML private TableColumn<InvoiceSummary, String> rxCol;
    @FXML private TableColumn<InvoiceSummary, String> paymentCol;
    @FXML private TableColumn<InvoiceSummary, String> totalCol;
    @FXML private TableColumn<InvoiceSummary, String> cashReceivedCol;
    @FXML private TableColumn<InvoiceSummary, String> changeCol;
    @FXML private TableColumn<InvoiceSummary, String> statusCol;

    @FXML private Label detailHeaderLabel;
    @FXML private Label rxDetailBadgeLabel;
    @FXML private TableView<InvoiceItemView> itemTable;
    @FXML private TableColumn<InvoiceItemView, String> itemCodeCol;
    @FXML private TableColumn<InvoiceItemView, String> itemNameCol;
    @FXML private TableColumn<InvoiceItemView, String> itemBatchCol;
    @FXML private TableColumn<InvoiceItemView, String> itemUnitCol;
    @FXML private TableColumn<InvoiceItemView, Number> itemQtyCol;
    @FXML private TableColumn<InvoiceItemView, Number> itemReturnedCol;
    @FXML private TableColumn<InvoiceItemView, String> itemPriceCol;
    @FXML private TableColumn<InvoiceItemView, String> itemTotalCol;
    @FXML private TableColumn<InvoiceItemView, String> itemDosageCol;

    @FXML
    public void initialize() {
        searchBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.SEARCH, 15, "#FFFFFF"));
        searchBtn.setGraphicTextGap(6);
        exportInvoiceBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.PRINTER, 15, "#1E293B"));
        exportInvoiceBtn.setGraphicTextGap(6);
        createReturnBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.ROTATE_CCW, 15, "#EF4444"));
        createReturnBtn.setGraphicTextGap(6);

        fromDatePicker.setValue(LocalDate.now().minusDays(30));
        toDatePicker.setValue(LocalDate.now());

        paymentFilter.setItems(FXCollections.observableArrayList(
                "All Payment Methods", "Cash", "QR Transfer", "Bank Card"
        ));
        paymentFilter.setValue("All Payment Methods");

        statusFilter.setItems(FXCollections.observableArrayList(
                "All Statuses", "Completed", "Partially Returned", "Fully Returned"
        ));
        statusFilter.setValue("All Statuses");

        setupInvoiceTable();
        setupItemTable();

        searchField.setOnAction(e -> handleSearch());
        paymentFilter.valueProperty().addListener((obs, o, n) -> handleSearch());
        statusFilter.valueProperty().addListener((obs, o, n) -> handleSearch());
        rxOnlyCheck.selectedProperty().addListener((obs, o, n) -> handleSearch());

        handleSearch();
    }

    private void setupInvoiceTable() {
        codeCol.setCellValueFactory(c -> c.getValue().invoiceCodeProperty());
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatDateTime(c.getValue().getInvoiceDate())));
        customerCol.setCellValueFactory(c -> {
            InvoiceSummary inv = c.getValue();
            String text = inv.getCustomerName()
                    + (inv.getCustomerPhone().isBlank() ? "" : " (" + inv.getCustomerPhone() + ")");
            return new SimpleStringProperty(text);
        });
        staffCol.setCellValueFactory(c -> c.getValue().staffNameProperty());
        rxCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().hasPrescription() ? c.getValue().getPrescriptionCode() : "—"
        ));
        paymentCol.setCellValueFactory(c -> new SimpleStringProperty(
                SalesFormatUtil.paymentMethodLabel(c.getValue().getPaymentMethod())
        ));
        totalCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getTotalAmount())));
        cashReceivedCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getCashReceived())));
        changeCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getChangeAmount())));
        statusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(SalesFormatUtil.invoiceStatusLabel(item));
                String css = switch (item) {
                    case "Completed" -> "badge-success";
                    case "PartiallyReturned" -> "badge-warning";
                    default -> "badge-danger";
                };
                badge.getStyleClass().add(css);
                setGraphic(badge);
                setAlignment(Pos.CENTER);
            }
        });

        invoiceTable.setItems(invoices);
        invoiceTable.getSelectionModel().selectedItemProperty().addListener((obs, o, selected) -> onInvoiceSelected(selected));
    }

    private void setupItemTable() {
        itemCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        itemNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        itemBatchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        itemUnitCol.setCellValueFactory(c -> c.getValue().unitProperty());
        itemQtyCol.setCellValueFactory(c -> c.getValue().quantityProperty());
        itemReturnedCol.setCellValueFactory(c -> c.getValue().alreadyReturnedQtyProperty());
        itemPriceCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getUnitPrice())));
        itemTotalCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getLineTotal())));
        itemDosageCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDosage().isBlank() ? "—" : c.getValue().getDosage()
        ));
        itemTable.setItems(selectedItems);
    }

    @FXML
    private void handleSearch() {
        if (fromDatePicker.getValue() != null && toDatePicker.getValue() != null
                && fromDatePicker.getValue().isAfter(toDatePicker.getValue())) {
            showAlert(Alert.AlertType.WARNING, "Invalid Date Range",
                    "'From' date must be earlier than or equal to 'To' date.");
            return;
        }
        try {
            List<InvoiceSummary> result = salesDAO.searchInvoices(
                    searchField.getText(),
                    fromDatePicker.getValue(),
                    toDatePicker.getValue(),
                    mapPaymentFilter(),
                    mapStatusFilter(),
                    rxOnlyCheck.isSelected()
            );
            invoices.setAll(result);
            BigDecimal sum = result.stream()
                    .map(InvoiceSummary::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            summaryStatsLabel.setText(result.size() + " invoice(s) • Total: " + SalesFormatUtil.formatVnd(sum));
            selectedItems.clear();
            onInvoiceSelected(null);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Search Error", "Failed to load sales history:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleResetFilter() {
        searchField.clear();
        fromDatePicker.setValue(LocalDate.now().minusDays(30));
        toDatePicker.setValue(LocalDate.now());
        paymentFilter.setValue("All Payment Methods");
        statusFilter.setValue("All Statuses");
        rxOnlyCheck.setSelected(false);
        handleSearch();
    }

    private void onInvoiceSelected(InvoiceSummary selected) {
        if (selected == null) {
            exportInvoiceBtn.setDisable(true);
            createReturnBtn.setDisable(true);
            detailHeaderLabel.setText("Invoice Line Items");
            rxDetailBadgeLabel.setVisible(false);
            rxDetailBadgeLabel.setManaged(false);
            selectedItems.clear();
            return;
        }

        exportInvoiceBtn.setDisable(false);
        boolean alreadyReturned = !"Completed".equalsIgnoreCase(selected.getStatus());
        createReturnBtn.setDisable(alreadyReturned);
        createReturnBtn.setTooltip(alreadyReturned
                ? new Tooltip("This invoice has already been returned. Each invoice can only be returned once.")
                : new Tooltip("Create a 1-time return receipt for this invoice"));
        detailHeaderLabel.setText("Invoice " + selected.getInvoiceCode()
                + " — " + selected.getCustomerName()
                + " | Total: " + SalesFormatUtil.formatVnd(selected.getTotalAmount())
                + " | Received: " + SalesFormatUtil.formatVnd(selected.getCashReceived())
                + " | Change: " + SalesFormatUtil.formatVnd(selected.getChangeAmount()));

        if (selected.hasPrescription()) {
            rxDetailBadgeLabel.setText("Rx: " + selected.getPrescriptionCode() + " • Dr. " + selected.getDoctorName());
            rxDetailBadgeLabel.setVisible(true);
            rxDetailBadgeLabel.setManaged(true);
        } else {
            rxDetailBadgeLabel.setVisible(false);
            rxDetailBadgeLabel.setManaged(false);
        }

        try {
            selectedItems.setAll(salesDAO.findInvoiceItems(selected.getInvoiceId()));
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Invoice Detail Error", e.getMessage());
        }
    }

    @FXML
    private void handleExportInvoice() {
        InvoiceSummary selected = invoiceTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        javafx.stage.Window owner = invoiceTable.getScene() != null ? invoiceTable.getScene().getWindow() : null;
        exportService.showInvoiceDialog(
                owner,
                selected,
                selectedItems,
                selected.getCashReceived(),
                "Invoice " + selected.getInvoiceCode() + " — Preview, Print & Export"
        );
    }

    @FXML
    private void handleCreateReturn() {
        InvoiceSummary selected = invoiceTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        PharmacistLayoutController layout = PharmacistLayoutController.getActiveInstance();
        if (layout != null) {
            layout.openReturnForInvoice(selected);
        }
    }

    private String mapPaymentFilter() {
        String val = paymentFilter.getValue();
        if (val == null) return "ALL";
        return switch (val) {
            case "Cash" -> "Cash";
            case "QR Transfer" -> "QRTransfer";
            case "Bank Card" -> "Card";
            default -> "ALL";
        };
    }

    private String mapStatusFilter() {
        String val = statusFilter.getValue();
        if (val == null) return "ALL";
        return switch (val) {
            case "Completed" -> "Completed";
            case "Partially Returned" -> "PartiallyReturned";
            case "Fully Returned" -> "FullyReturned";
            default -> "ALL";
        };
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
