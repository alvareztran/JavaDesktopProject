package com.pharmio.controller;

import com.pharmio.dao.ReturnDAO;
import com.pharmio.dao.SalesDAO;
import com.pharmio.model.UserSession;
import com.pharmio.model.sales.InvoiceItemView;
import com.pharmio.model.sales.InvoiceSummary;
import com.pharmio.model.sales.ReturnItemView;
import com.pharmio.model.sales.ReturnRecordView;
import com.pharmio.util.PharmacistIcons;
import com.pharmio.util.SalesFormatUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for Returns Management.
 */
public class ReturnManagementController {

    private final ReturnDAO returnDAO = new ReturnDAO();
    private final SalesDAO salesDAO = new SalesDAO();

    private final ObservableList<ReturnRecordView> returnRecords = FXCollections.observableArrayList();
    private final ObservableList<ReturnItemView> returnItems = FXCollections.observableArrayList();

    @FXML private TextField searchField;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Button searchBtn;
    @FXML private Button createReturnBtn;
    @FXML private Label statsLabel;
    @FXML private Button approveBtn;
    @FXML private Button completeBtn;
    @FXML private Button rejectBtn;

    @FXML private TableView<ReturnRecordView> returnTable;
    @FXML private TableColumn<ReturnRecordView, String> codeCol;
    @FXML private TableColumn<ReturnRecordView, String> invoiceCodeCol;
    @FXML private TableColumn<ReturnRecordView, String> dateCol;
    @FXML private TableColumn<ReturnRecordView, String> customerCol;
    @FXML private TableColumn<ReturnRecordView, String> staffCol;
    @FXML private TableColumn<ReturnRecordView, Number> qtyCol;
    @FXML private TableColumn<ReturnRecordView, String> refundCol;
    @FXML private TableColumn<ReturnRecordView, String> methodCol;
    @FXML private TableColumn<ReturnRecordView, String> reasonCol;
    @FXML private TableColumn<ReturnRecordView, String> statusCol;

    @FXML private Label detailHeaderLabel;
    @FXML private TableView<ReturnItemView> returnItemTable;
    @FXML private TableColumn<ReturnItemView, String> itemCodeCol;
    @FXML private TableColumn<ReturnItemView, String> itemNameCol;
    @FXML private TableColumn<ReturnItemView, String> itemBatchCol;
    @FXML private TableColumn<ReturnItemView, Number> itemQtyCol;
    @FXML private TableColumn<ReturnItemView, String> itemPriceCol;
    @FXML private TableColumn<ReturnItemView, String> itemSubtotalCol;
    @FXML private TableColumn<ReturnItemView, String> itemConditionCol;

    @FXML
    public void initialize() {
        createReturnBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.PLUS, 15, "#FFFFFF"));
        createReturnBtn.setGraphicTextGap(6);

        fromDatePicker.setValue(LocalDate.now().minusDays(30));
        toDatePicker.setValue(LocalDate.now());

        statusFilter.setItems(FXCollections.observableArrayList(
                "All Statuses", "Pending", "Approved", "Completed", "Rejected"
        ));
        statusFilter.setValue("All Statuses");

        setupReturnTable();
        setupReturnItemTable();

        searchField.setOnAction(e -> handleSearch());
        statusFilter.valueProperty().addListener((obs, o, n) -> handleSearch());

        handleSearch();
    }

    private void setupReturnTable() {
        codeCol.setCellValueFactory(c -> c.getValue().returnCodeProperty());
        invoiceCodeCol.setCellValueFactory(c -> c.getValue().invoiceCodeProperty());
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatDateTime(c.getValue().getReturnDate())));
        customerCol.setCellValueFactory(c -> c.getValue().customerNameProperty());
        staffCol.setCellValueFactory(c -> c.getValue().staffNameProperty());
        qtyCol.setCellValueFactory(c -> c.getValue().totalReturnedItemsProperty());
        refundCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getRefundAmount())));
        methodCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.paymentMethodLabel(c.getValue().getRefundMethod())));
        reasonCol.setCellValueFactory(c -> c.getValue().returnReasonProperty());
        statusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(SalesFormatUtil.returnStatusLabel(item));
                String css = switch (item) {
                    case "Completed" -> "badge-success";
                    case "Approved" -> "badge-info";
                    case "Pending" -> "badge-warning";
                    default -> "badge-danger";
                };
                badge.getStyleClass().add(css);
                setGraphic(badge);
                setAlignment(Pos.CENTER);
            }
        });

        returnTable.setItems(returnRecords);
        returnTable.getSelectionModel().selectedItemProperty().addListener((obs, o, selected) -> onReturnSelected(selected));
    }

    private void setupReturnItemTable() {
        itemCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        itemNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        itemBatchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        itemQtyCol.setCellValueFactory(c -> c.getValue().quantityReturnedProperty());
        itemPriceCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getRefundUnitPrice())));
        itemSubtotalCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getLineRefundTotal())));
        itemConditionCol.setCellValueFactory(c -> c.getValue().itemConditionProperty());
        itemConditionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(SalesFormatUtil.itemConditionLabel(item));
                badge.getStyleClass().add("Restock".equals(item) ? "badge-info" : "badge-danger");
                setGraphic(badge);
                setAlignment(Pos.CENTER);
            }
        });
        returnItemTable.setItems(returnItems);
    }

    @FXML
    private void handleSearch() {
        try {
            List<ReturnRecordView> list = returnDAO.searchReturns(
                    searchField.getText(),
                    fromDatePicker.getValue(),
                    toDatePicker.getValue(),
                    mapStatusFilter()
            );
            returnRecords.setAll(list);
            BigDecimal totalRefund = list.stream()
                    .filter(r -> !"Rejected".equals(r.getStatus()))
                    .map(ReturnRecordView::getRefundAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statsLabel.setText(list.size() + " return(s) • Total Refunded (excl. rejected): "
                    + SalesFormatUtil.formatVnd(totalRefund));
            onReturnSelected(null);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Load Error", e.getMessage());
        }
    }

    @FXML
    private void handleCreateReturn() {
        openCreateReturnDialogForInvoice(null);
    }

    public void openCreateReturnDialogForInvoice(InvoiceSummary preselectedInvoice) {
        List<InvoiceSummary> returnableInvoices;
        try {
            returnableInvoices = salesDAO.searchInvoices(null, null, null, "ALL", "ALL", false).stream()
                    .filter(inv -> !"FullyReturned".equals(inv.getStatus()))
                    .toList();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Error Loading Invoices", e.getMessage());
            return;
        }

        if (returnableInvoices.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "No Eligible Invoices",
                    "There are currently no invoices eligible for return (all are fully returned or none exist).");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create Return Receipt");
        dialog.setHeaderText("Select an invoice, specify returned quantities, and choose item disposition (Restock / Dispose)");

        ComboBox<InvoiceSummary> invoiceCombo = new ComboBox<>(FXCollections.observableArrayList(returnableInvoices));
        invoiceCombo.setMaxWidth(Double.MAX_VALUE);

        ObservableList<InvoiceItemView> dialogItems = FXCollections.observableArrayList();
        Label totalRefundLbl = new Label("0 VND");
        totalRefundLbl.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #EF4444;");

        Runnable recalcRefund = () -> {
            BigDecimal sum = BigDecimal.ZERO;
            for (InvoiceItemView it : dialogItems) {
                sum = sum.add(it.getRefundSubtotal());
            }
            totalRefundLbl.setText(SalesFormatUtil.formatVnd(sum));
        };

        TableView<InvoiceItemView> table = new TableView<>(dialogItems);
        table.setPrefWidth(760);
        table.setPrefHeight(240);

        TableColumn<InvoiceItemView, String> cName = new TableColumn<>("Medicine / Product");
        cName.setPrefWidth(190);
        cName.setCellValueFactory(c -> c.getValue().productNameProperty());

        TableColumn<InvoiceItemView, String> cBatch = new TableColumn<>("Batch No.");
        cBatch.setPrefWidth(115);
        cBatch.setCellValueFactory(c -> c.getValue().batchNumberProperty());

        TableColumn<InvoiceItemView, Number> cBought = new TableColumn<>("Sold");
        cBought.setPrefWidth(60);
        cBought.setCellValueFactory(c -> c.getValue().quantityProperty());

        TableColumn<InvoiceItemView, Number> cRemain = new TableColumn<>("Returnable");
        cRemain.setPrefWidth(88);
        cRemain.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getRemainingReturnableQty()));

        TableColumn<InvoiceItemView, String> cPrice = new TableColumn<>("Unit Price");
        cPrice.setPrefWidth(100);
        cPrice.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getUnitPrice())));

        TableColumn<InvoiceItemView, Void> cReturnQty = new TableColumn<>("Return Qty");
        cReturnQty.setPrefWidth(90);
        cReturnQty.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                InvoiceItemView rowItem = getTableView().getItems().get(getIndex());
                int max = rowItem.getRemainingReturnableQty();
                if (max <= 0) {
                    setGraphic(new Label("Returned"));
                    return;
                }
                Spinner<Integer> spinner = new Spinner<>(0, max, rowItem.getReturnQuantity());
                spinner.setPrefWidth(76);
                spinner.valueProperty().addListener((obs, o, n) -> {
                    rowItem.setReturnQuantity(n);
                    recalcRefund.run();
                });
                setGraphic(spinner);
            }
        });

        TableColumn<InvoiceItemView, Void> cCond = new TableColumn<>("Disposition");
        cCond.setPrefWidth(115);
        cCond.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                InvoiceItemView rowItem = getTableView().getItems().get(getIndex());
                ComboBox<String> cb = new ComboBox<>(FXCollections.observableArrayList("Restock", "Dispose"));
                cb.setValue("Restock".equals(rowItem.getItemCondition()) ? "Restock" : "Dispose");
                cb.setPrefWidth(106);
                cb.valueProperty().addListener((obs, o, n) ->
                        rowItem.setItemCondition("Restock".equals(n) ? "Restock" : "Dispose"));
                setGraphic(cb);
            }
        });

        table.getColumns().setAll(cName, cBatch, cBought, cRemain, cPrice, cReturnQty, cCond);

        invoiceCombo.valueProperty().addListener((obs, o, inv) -> {
            if (inv == null) return;
            try {
                dialogItems.setAll(salesDAO.findInvoiceItems(inv.getInvoiceId()));
                recalcRefund.run();
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Error Loading Invoice Items", e.getMessage());
            }
        });

        InvoiceSummary initial = returnableInvoices.getFirst();
        if (preselectedInvoice != null) {
            for (InvoiceSummary inv : returnableInvoices) {
                if (inv.getInvoiceId() == preselectedInvoice.getInvoiceId()) {
                    initial = inv;
                    break;
                }
            }
        }
        invoiceCombo.setValue(initial);

        TextField reasonField = new TextField();
        reasonField.setPromptText("e.g. Adverse reaction, prescription change, damaged packaging...");

        ComboBox<String> refundMethodCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Cash", "QR Transfer (QRTransfer)", "Bank Transfer (BankTransfer)"
        ));
        refundMethodCombo.setValue("Cash");
        refundMethodCombo.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> processModeCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Complete Refund & Update Stock Immediately (Completed)",
                "Submit for Manager Approval (Pending)"
        ));
        processModeCombo.setValue("Complete Refund & Update Stock Immediately (Completed)");
        processModeCombo.setMaxWidth(Double.MAX_VALUE);

        GridPane formGrid = new GridPane();
        formGrid.setHgap(10);
        formGrid.setVgap(10);
        formGrid.addRow(0, new Label("Original Invoice (*):"), invoiceCombo);
        formGrid.addRow(1, new Label("Return Reason (*):"), reasonField);
        formGrid.addRow(2, new Label("Refund Method:"), refundMethodCombo);
        formGrid.addRow(3, new Label("Processing Mode:"), processModeCombo);
        GridPane.setHgrow(invoiceCombo, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(reasonField, javafx.scene.layout.Priority.ALWAYS);

        HBox refundBar = new HBox(10, new Label("Estimated Total Refund:"), new Region(), totalRefundLbl);
        HBox.setHgrow(refundBar.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);
        refundBar.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(12, formGrid, table, refundBar);
        content.setPadding(new Insets(12));
        dialog.getDialogPane().setContent(content);

        ButtonType confirmBtn = new ButtonType("Save Return Receipt", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmBtn, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(bt -> {
            if (bt == confirmBtn) {
                InvoiceSummary inv = invoiceCombo.getValue();
                if (inv == null) return;
                if (reasonField.getText() == null || reasonField.getText().isBlank()) {
                    showAlert(Alert.AlertType.WARNING, "Missing Reason", "Please enter a return reason.");
                    return;
                }
                String refundMethodDb = refundMethodCombo.getValue().contains("Cash") ? "Cash"
                        : refundMethodCombo.getValue().contains("QRTransfer") ? "QRTransfer" : "BankTransfer";
                String initialStatus = processModeCombo.getValue().contains("Completed") ? "Completed" : "Pending";
                String username = UserSession.getInstance() != null ? UserSession.getInstance().getUsername() : "pharmacist01";

                try {
                    String retCode = returnDAO.createReturnReceipt(
                            inv.getInvoiceId(),
                            username,
                            reasonField.getText(),
                            refundMethodDb,
                            initialStatus,
                            dialogItems
                    );
                    showAlert(Alert.AlertType.INFORMATION, "Return Receipt Created",
                            "Return receipt " + retCode + " created successfully (" + SalesFormatUtil.returnStatusLabel(initialStatus) + ").");
                    handleSearch();
                } catch (SQLException e) {
                    showAlert(Alert.AlertType.ERROR, "Return Creation Error", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleApproveReturn() {
        changeSelectedStatus("Approved", "Approve Return Receipt");
    }

    @FXML
    private void handleCompleteReturn() {
        changeSelectedStatus("Completed", "Complete Refund & Restock");
    }

    @FXML
    private void handleRejectReturn() {
        changeSelectedStatus("Rejected", "Reject Return Receipt");
    }

    private void changeSelectedStatus(String newStatus, String actionTitle) {
        ReturnRecordView selected = returnTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(actionTitle);
        confirm.setHeaderText("Receipt " + selected.getReturnCode() + " (Invoice: " + selected.getInvoiceCode() + ")");
        confirm.setContentText("Are you sure you want to change this return receipt's status to '"
                + SalesFormatUtil.returnStatusLabel(newStatus) + "'?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            returnDAO.updateReturnStatus(selected.getReturnId(), newStatus);
            handleSearch();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Status Update Error", e.getMessage());
        }
    }

    private void onReturnSelected(ReturnRecordView selected) {
        if (selected == null) {
            approveBtn.setDisable(true);
            completeBtn.setDisable(true);
            rejectBtn.setDisable(true);
            detailHeaderLabel.setText("Returned Items Detail");
            returnItems.clear();
            return;
        }
        boolean isPending = "Pending".equals(selected.getStatus());
        boolean isApproved = "Approved".equals(selected.getStatus());
        approveBtn.setDisable(!isPending);
        completeBtn.setDisable(!(isPending || isApproved));
        rejectBtn.setDisable(!(isPending || isApproved));

        detailHeaderLabel.setText("Receipt " + selected.getReturnCode()
                + " • Invoice " + selected.getInvoiceCode()
                + " • Refund: " + SalesFormatUtil.formatVnd(selected.getRefundAmount()));
        try {
            returnItems.setAll(returnDAO.findReturnItems(selected.getReturnId()));
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Error Loading Return Items", e.getMessage());
        }
    }

    private String mapStatusFilter() {
        String val = statusFilter.getValue();
        if (val == null) return "ALL";
        return switch (val) {
            case "Pending" -> "Pending";
            case "Approved" -> "Approved";
            case "Completed" -> "Completed";
            case "Rejected" -> "Rejected";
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
