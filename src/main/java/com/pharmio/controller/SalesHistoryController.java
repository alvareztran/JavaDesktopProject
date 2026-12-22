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
import javafx.scene.layout.VBox;

import java.io.File;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for Sales History lookup, invoice detail inspection, invoice re-export, and quick return creation.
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
                "Tất cả PT thanh toán", "Tiền mặt", "Chuyển khoản QR", "Thẻ ngân hàng"
        ));
        paymentFilter.setValue("Tất cả PT thanh toán");

        statusFilter.setItems(FXCollections.observableArrayList(
                "Tất cả trạng thái", "Hoàn tất", "Trả một phần", "Đã hoàn trả hết"
        ));
        statusFilter.setValue("Tất cả trạng thái");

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
            summaryStatsLabel.setText(result.size() + " hóa đơn • Tổng: " + SalesFormatUtil.formatVnd(sum));
            selectedItems.clear();
            onInvoiceSelected(null);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi tra cứu", "Không thể tải lịch sử bán hàng:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleResetFilter() {
        searchField.clear();
        fromDatePicker.setValue(LocalDate.now().minusDays(30));
        toDatePicker.setValue(LocalDate.now());
        paymentFilter.setValue("Tất cả PT thanh toán");
        statusFilter.setValue("Tất cả trạng thái");
        rxOnlyCheck.setSelected(false);
        handleSearch();
    }

    private void onInvoiceSelected(InvoiceSummary selected) {
        if (selected == null) {
            exportInvoiceBtn.setDisable(true);
            createReturnBtn.setDisable(true);
            detailHeaderLabel.setText("Chi tiết hóa đơn");
            rxDetailBadgeLabel.setVisible(false);
            rxDetailBadgeLabel.setManaged(false);
            selectedItems.clear();
            return;
        }

        exportInvoiceBtn.setDisable(false);
        createReturnBtn.setDisable("FullyReturned".equals(selected.getStatus()));
        detailHeaderLabel.setText("Chi tiết HĐ " + selected.getInvoiceCode()
                + " — " + selected.getCustomerName()
                + " | Tổng: " + SalesFormatUtil.formatVnd(selected.getTotalAmount())
                + " | Khách đưa: " + SalesFormatUtil.formatVnd(selected.getCashReceived())
                + " | Tiền thối: " + SalesFormatUtil.formatVnd(selected.getChangeAmount()));

        if (selected.hasPrescription()) {
            rxDetailBadgeLabel.setText("Đơn Rx: " + selected.getPrescriptionCode() + " • BS. " + selected.getDoctorName());
            rxDetailBadgeLabel.setVisible(true);
            rxDetailBadgeLabel.setManaged(true);
        } else {
            rxDetailBadgeLabel.setVisible(false);
            rxDetailBadgeLabel.setManaged(false);
        }

        try {
            selectedItems.setAll(salesDAO.findInvoiceItems(selected.getInvoiceId()));
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi chi tiết hóa đơn", e.getMessage());
        }
    }

    @FXML
    private void handleExportInvoice() {
        InvoiceSummary selected = invoiceTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        String receiptText = exportService.buildReceiptText(selected, selectedItems, selected.getCashReceived());
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Hóa đơn " + selected.getInvoiceCode());
        dialog.setHeaderText("Xem trước & Xuất lại hóa đơn " + selected.getInvoiceCode());

        TextArea preview = new TextArea(receiptText);
        preview.setEditable(false);
        preview.getStyleClass().add("invoice-preview-area");
        preview.setPrefWidth(620);
        preview.setPrefHeight(420);

        Button saveBtn = new Button("Lưu file (.html / .txt)");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            try {
                File saved = exportService.saveInvoiceToFile(dialog.getDialogPane().getScene().getWindow(), selected, selectedItems, selected.getCashReceived());
                if (saved != null) {
                    showAlert(Alert.AlertType.INFORMATION, "Đã xuất hóa đơn", "Đã lưu tại:\n" + saved.getAbsolutePath());
                }
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Lỗi xuất file", ex.getMessage());
            }
        });

        Button printBtn = new Button("In hóa đơn");
        printBtn.getStyleClass().add("btn-secondary");
        printBtn.setOnAction(e -> exportService.printReceiptText(dialog.getDialogPane().getScene().getWindow(), receiptText));

        HBox bar = new HBox(10, saveBtn, printBtn);
        bar.setAlignment(Pos.CENTER_RIGHT);

        VBox content = new VBox(12, preview, bar);
        content.setPadding(new Insets(12));
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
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
            case "Tiền mặt" -> "Cash";
            case "Chuyển khoản QR" -> "QRTransfer";
            case "Thẻ ngân hàng" -> "Card";
            default -> "ALL";
        };
    }

    private String mapStatusFilter() {
        String val = statusFilter.getValue();
        if (val == null) return "ALL";
        return switch (val) {
            case "Hoàn tất" -> "Completed";
            case "Trả một phần" -> "PartiallyReturned";
            case "Đã hoàn trả hết" -> "FullyReturned";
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
