package com.pharmio.controller;

import com.pharmio.dao.ReturnDAO;
import com.pharmio.dao.SalesDAO;
import com.pharmio.model.UserSession;
import com.pharmio.model.sales.InvoiceItemView;
import com.pharmio.model.sales.InvoiceSummary;
import com.pharmio.model.sales.ReturnItemView;
import com.pharmio.model.sales.ReturnRecordView;
import com.pharmio.service.ReturnEligibilityService;
import com.pharmio.service.ReturnEligibilityService.CheckStatus;
import com.pharmio.service.ReturnEligibilityService.EligibilityCheck;
import com.pharmio.service.ReturnEligibilityService.EligibilityResult;
import com.pharmio.util.PharmacistIcons;
import com.pharmio.util.SalesFormatUtil;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Controller for Returns Management with UC10 Check Return Eligibility verification.
 */
public class ReturnManagementController {

    private final ReturnDAO returnDAO = new ReturnDAO();
    private final SalesDAO salesDAO = new SalesDAO();
    private final ReturnEligibilityService eligibilityService = new ReturnEligibilityService();

    private final ObservableList<ReturnRecordView> returnRecords = FXCollections.observableArrayList();
    private final ObservableList<ReturnItemView> returnItems = FXCollections.observableArrayList();

    @FXML private TextField quickInvoiceSearchField;
    @FXML private Button findInvoiceReturnBtn;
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
        findInvoiceReturnBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.SEARCH, 15, "#FFFFFF"));
        findInvoiceReturnBtn.setGraphicTextGap(6);
        createReturnBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.PLUS, 15, "#1E293B"));
        createReturnBtn.setGraphicTextGap(6);
        quickInvoiceSearchField.setOnAction(e -> handleFindInvoiceForReturn());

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
        if (fromDatePicker.getValue() != null && toDatePicker.getValue() != null
                && fromDatePicker.getValue().isAfter(toDatePicker.getValue())) {
            showAlert(Alert.AlertType.WARNING, "Invalid Date Range",
                    "'From' date must be earlier than or equal to 'To' date.");
            return;
        }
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
    private void handleFindInvoiceForReturn() {
        String kw = quickInvoiceSearchField.getText() == null ? "" : quickInvoiceSearchField.getText().trim();
        if (kw.isEmpty()) {
            openCreateReturnDialogForInvoice(null, null);
            return;
        }
        try {
            List<InvoiceSummary> matches = salesDAO.searchInvoices(kw, null, null, "ALL", "ALL", false);
            if (matches.isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Invoice Not Found",
                        "No sales invoice found matching '" + kw + "'. Please verify the invoice code, customer name, or phone number.");
                quickInvoiceSearchField.requestFocus();
                return;
            }
            InvoiceSummary exactMatch = matches.stream()
                    .filter(inv -> inv.getInvoiceCode().equalsIgnoreCase(kw))
                    .findFirst()
                    .orElse(matches.size() == 1 ? matches.getFirst() : null);
            openCreateReturnDialogForInvoice(exactMatch, kw);
            quickInvoiceSearchField.clear();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Invoice Lookup Error", e.getMessage());
        }
    }

    @FXML
    private void handleCreateReturn() {
        openCreateReturnDialogForInvoice(null, null);
    }

    public void openCreateReturnDialogForInvoice(InvoiceSummary preselectedInvoice) {
        openCreateReturnDialogForInvoice(preselectedInvoice, null);
    }

    private void openCreateReturnDialogForInvoice(InvoiceSummary preselectedInvoice, String initialSearchKeyword) {
        List<InvoiceSummary> allInvoices;
        try {
            allInvoices = salesDAO.searchInvoices(null, null, null, "ALL", "ALL", false);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Error Loading Invoices", e.getMessage());
            return;
        }

        if (allInvoices.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "No Invoices Found",
                    "There are currently no sales invoices in the system.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Create Return Receipt — Check Return Eligibility");
        dialog.setHeaderText("Look up the original invoice, verify return eligibility, and select returned items");

        // Apply Pharmio CSS so banners and badges render cleanly inside the dialog
        URL themeCss = getClass().getResource("/css/theme.css");
        if (themeCss != null) dialog.getDialogPane().getStylesheets().add(themeCss.toExternalForm());
        URL pharmCss = getClass().getResource("/css/pharmacist.css");
        if (pharmCss != null) dialog.getDialogPane().getStylesheets().add(pharmCss.toExternalForm());

        // 1. Invoice Lookup & Eligibility Check Controls
        TextField invoiceSearchField = new TextField();
        invoiceSearchField.setPromptText("Search by invoice code, customer name, or phone...");
        HBox.setHgrow(invoiceSearchField, Priority.ALWAYS);

        Label matchCountLbl = new Label(allInvoices.size() + " invoice(s)");
        matchCountLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B; -fx-font-weight: bold;");

        HBox lookupRow = new HBox(8, invoiceSearchField, matchCountLbl);
        lookupRow.setAlignment(Pos.CENTER_LEFT);

        ObservableList<InvoiceSummary> filteredInvoiceList = FXCollections.observableArrayList(allInvoices);
        ComboBox<InvoiceSummary> invoiceCombo = new ComboBox<>(filteredInvoiceList);
        invoiceCombo.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(invoiceCombo, Priority.ALWAYS);
        invoiceCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(InvoiceSummary item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getInvoiceCode() + " — " + item.getCustomerName()
                            + (item.getCustomerPhone().isBlank() ? "" : " (" + item.getCustomerPhone() + ")")
                            + " • " + SalesFormatUtil.formatVnd(item.getTotalAmount())
                            + " [" + SalesFormatUtil.invoiceStatusLabel(item.getStatus()) + "]");
                }
            }
        });
        invoiceCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(InvoiceSummary item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("-- Select an invoice to check eligibility --");
                    setStyle("-fx-text-fill: #64748B;");
                } else {
                    setText(item.getInvoiceCode() + " — " + item.getCustomerName()
                            + " (" + SalesFormatUtil.formatVnd(item.getTotalAmount())
                            + " • " + SalesFormatUtil.invoiceStatusLabel(item.getStatus()) + ")");
                    setStyle("");
                }
            }
        });

        Button checkEligibilityBtn = new Button("Check Eligibility");
        checkEligibilityBtn.getStyleClass().add("btn-secondary");
        checkEligibilityBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.SHIELD_CHECK, 15, "#2563EB"));
        checkEligibilityBtn.setGraphicTextGap(6);

        HBox invoiceSelectRow = new HBox(8, invoiceCombo, checkEligibilityBtn);
        invoiceSelectRow.setAlignment(Pos.CENTER_LEFT);

        // 2. Invoice Info Strip + Return Eligibility Check Panel
        Label invoiceMetaLbl = new Label("Step 1: Search and select an original invoice above, then click 'Check Eligibility'.");
        invoiceMetaLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");

        VBox eligibilityBox = new VBox(5);
        eligibilityBox.getStyleClass().add("safety-banner-ok");
        Label eligibilityTitleLbl = new Label("Return Eligibility Check");
        eligibilityTitleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        VBox eligibilityChecksBox = new VBox(3);
        eligibilityBox.getChildren().addAll(eligibilityTitleLbl, eligibilityChecksBox);

        // 3. Line Items Table + Totals
        ObservableList<InvoiceItemView> dialogItems = FXCollections.observableArrayList();
        AtomicReference<BigDecimal> alreadyRefundedRef = new AtomicReference<>(BigDecimal.ZERO);
        AtomicBoolean hasExistingReturnRef = new AtomicBoolean(false);
        AtomicReference<EligibilityResult> latestEligibilityRef = new AtomicReference<>();
        AtomicBoolean eligibilityCheckedRef = new AtomicBoolean(false);

        Label totalRefundLbl = new Label("0 VND");
        totalRefundLbl.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #EF4444;");
        Label capNoteLbl = new Label("");
        capNoteLbl.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #B45309;");

        ButtonType confirmBtn = new ButtonType("Save Return Receipt", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmBtn, ButtonType.CANCEL);
        Button saveButtonNode = (Button) dialog.getDialogPane().lookupButton(confirmBtn);
        saveButtonNode.getStyleClass().add("btn-primary");

        Runnable runEligibilityAndTotals = () -> {
            InvoiceSummary inv = invoiceCombo.getValue();
            EligibilityResult result = eligibilityService.evaluate(
                    inv, dialogItems, alreadyRefundedRef.get(), hasExistingReturnRef.get());
            latestEligibilityRef.set(result);

            if (inv != null) {
                invoiceMetaLbl.setText("Purchased: " + SalesFormatUtil.formatDateTime(inv.getInvoiceDate())
                        + "  •  Payment: " + SalesFormatUtil.paymentMethodLabel(inv.getPaymentMethod()) + " (" + inv.getPaymentStatus() + ")"
                        + "  •  Paid Total: " + SalesFormatUtil.formatVnd(inv.getTotalAmount())
                        + "  •  Already Refunded: " + SalesFormatUtil.formatVnd(alreadyRefundedRef.get())
                        + "  •  Max Refundable: " + SalesFormatUtil.formatVnd(result.maxRefundableAmount()));
            }

            // Update visual Eligibility banner
            eligibilityBox.setStyle("");
            eligibilityBox.getStyleClass().removeAll("safety-banner-ok", "safety-banner-warning", "safety-banner-danger");
            boolean hasFail = result.checks().stream().anyMatch(c -> c.status() == CheckStatus.FAIL);
            boolean hasWarn = result.checks().stream().anyMatch(c -> c.status() == CheckStatus.WARN);
            if (!result.invoiceEligible() || hasFail) {
                eligibilityBox.getStyleClass().add("safety-banner-danger");
                eligibilityTitleLbl.setText("RETURN ELIGIBILITY CHECK: NOT ELIGIBLE");
                eligibilityTitleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #B91C1C;");
            } else if (hasWarn) {
                eligibilityBox.getStyleClass().add("safety-banner-warning");
                eligibilityTitleLbl.setText("RETURN ELIGIBILITY CHECK: ELIGIBLE (WITH WARNINGS)");
                eligibilityTitleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #B45309;");
            } else {
                eligibilityBox.getStyleClass().add("safety-banner-ok");
                eligibilityTitleLbl.setText("RETURN ELIGIBILITY CHECK: ELIGIBLE FOR RETURN");
                eligibilityTitleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #15803D;");
            }

            eligibilityChecksBox.getChildren().clear();
            for (EligibilityCheck chk : result.checks()) {
                String prefix = switch (chk.status()) {
                    case PASS -> "✓ ";
                    case WARN -> "! ";
                    case FAIL -> "✗ ";
                };
                String color = switch (chk.status()) {
                    case PASS -> "#15803D";
                    case WARN -> "#B45309";
                    case FAIL -> "#B91C1C";
                };
                Label line = new Label(prefix + chk.rule() + ": " + chk.detail());
                line.setWrapText(true);
                line.setStyle("-fx-font-size: 12px; -fx-text-fill: " + color + ";");
                eligibilityChecksBox.getChildren().add(line);
            }

            totalRefundLbl.setText(SalesFormatUtil.formatVnd(result.finalRefundAmount()));
            capNoteLbl.setText(result.refundCapped()
                    ? "(Capped to remaining paid balance after original discount)" : "");
            saveButtonNode.setDisable(!result.invoiceEligible());
        };

        TableView<InvoiceItemView> table = new TableView<>(dialogItems);
        table.setPrefWidth(800);
        table.setPrefHeight(210);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Select an invoice and click 'Check Eligibility' to load returnable products."));

        TableColumn<InvoiceItemView, String> cName = new TableColumn<>("Medicine / Product");
        cName.setPrefWidth(185);
        cName.setCellValueFactory(c -> c.getValue().productNameProperty());

        TableColumn<InvoiceItemView, String> cBatch = new TableColumn<>("Batch / Expiry");
        cBatch.setPrefWidth(140);
        cBatch.setCellValueFactory(c -> {
            InvoiceItemView it = c.getValue();
            String exp = it.getBatchExpiryDate() != null ? SalesFormatUtil.formatDate(it.getBatchExpiryDate()) : "—";
            return new SimpleStringProperty(it.getBatchNumber() + (it.isBatchExpired() ? " [EXPIRED]" : " (" + exp + ")"));
        });
        cBatch.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle(item.contains("[EXPIRED]") ? "-fx-text-fill: #B91C1C; -fx-font-weight: bold;" : "");
                }
            }
        });

        TableColumn<InvoiceItemView, Number> cBought = new TableColumn<>("Sold");
        cBought.setPrefWidth(55);
        cBought.setCellValueFactory(c -> c.getValue().quantityProperty());

        TableColumn<InvoiceItemView, Number> cRemain = new TableColumn<>("Returnable");
        cRemain.setPrefWidth(82);
        cRemain.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getRemainingReturnableQty()));

        TableColumn<InvoiceItemView, String> cPrice = new TableColumn<>("Unit Price");
        cPrice.setPrefWidth(100);
        cPrice.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getUnitPrice())));

        TableColumn<InvoiceItemView, Void> cReturnQty = new TableColumn<>("Return Qty");
        cReturnQty.setPrefWidth(88);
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
                EligibilityResult cur = latestEligibilityRef.get();
                if (max <= 0) {
                    setGraphic(new Label("Returned"));
                    return;
                }
                Spinner<Integer> spinner = new Spinner<>(0, max, rowItem.getReturnQuantity());
                spinner.setPrefWidth(76);
                spinner.setDisable(cur != null && !cur.invoiceEligible());
                spinner.valueProperty().addListener((obs, o, n) -> {
                    rowItem.setReturnQuantity(n);
                    runEligibilityAndTotals.run();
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
                cb.valueProperty().addListener((obs, o, n) -> {
                    rowItem.setItemCondition("Restock".equals(n) ? "Restock" : "Dispose");
                    runEligibilityAndTotals.run();
                });
                setGraphic(cb);
            }
        });

        table.getColumns().setAll(cName, cBatch, cBought, cRemain, cPrice, cReturnQty, cCond);

        Runnable resetEligibilityPending = () -> {
            InvoiceSummary inv = invoiceCombo.getValue();
            dialogItems.clear();
            alreadyRefundedRef.set(BigDecimal.ZERO);
            hasExistingReturnRef.set(false);
            latestEligibilityRef.set(null);
            eligibilityCheckedRef.set(false);
            totalRefundLbl.setText("0 VND");
            capNoteLbl.setText("");
            saveButtonNode.setDisable(true);
            eligibilityBox.getStyleClass().removeAll("safety-banner-ok", "safety-banner-warning", "safety-banner-danger");
            eligibilityChecksBox.getChildren().clear();

            if (inv == null) {
                invoiceMetaLbl.setText("Step 1: Search and select an original invoice above, then click 'Check Eligibility'.");
                eligibilityBox.setStyle("-fx-background-color: #F8FAFC; -fx-border-color: #CBD5E1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 12;");
                eligibilityTitleLbl.setText("RETURN ELIGIBILITY CHECK: SELECT AN INVOICE");
                eligibilityTitleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #334155;");
                Label hint = new Label("Search for a sales invoice, select it in 'Original Invoice (*)', then click 'Check Eligibility' to verify return conditions.");
                hint.setWrapText(true);
                hint.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
                eligibilityChecksBox.getChildren().add(hint);
                table.setPlaceholder(new Label("Select an invoice and click 'Check Eligibility' to load returnable products."));
                checkEligibilityBtn.setDisable(true);
                checkEligibilityBtn.getStyleClass().removeAll("btn-primary", "btn-secondary");
                checkEligibilityBtn.getStyleClass().add("btn-secondary");
                checkEligibilityBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.SHIELD_CHECK, 15, "#2563EB"));
            } else {
                invoiceMetaLbl.setText("Selected: " + inv.getInvoiceCode()
                        + "  •  Purchased: " + SalesFormatUtil.formatDateTime(inv.getInvoiceDate())
                        + "  •  Payment: " + SalesFormatUtil.paymentMethodLabel(inv.getPaymentMethod()) + " (" + inv.getPaymentStatus() + ")"
                        + "  •  Paid Total: " + SalesFormatUtil.formatVnd(inv.getTotalAmount())
                        + "  •  Status: " + SalesFormatUtil.invoiceStatusLabel(inv.getStatus()));
                eligibilityBox.setStyle("-fx-background-color: #EFF6FF; -fx-border-color: #93C5FD; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10 12;");
                eligibilityTitleLbl.setText("RETURN ELIGIBILITY CHECK: READY TO VERIFY");
                eligibilityTitleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1D4ED8;");
                Label hint = new Label("Click 'Check Eligibility' to verify return window, payment status, remaining returnable quantities, and batch expiry for " + inv.getInvoiceCode() + ".");
                hint.setWrapText(true);
                hint.setStyle("-fx-font-size: 12px; -fx-text-fill: #1E40AF;");
                eligibilityChecksBox.getChildren().add(hint);
                table.setPlaceholder(new Label("Click 'Check Eligibility' to verify " + inv.getInvoiceCode() + " and load returnable products."));
                checkEligibilityBtn.setDisable(false);
                checkEligibilityBtn.getStyleClass().removeAll("btn-primary", "btn-secondary");
                checkEligibilityBtn.getStyleClass().add("btn-primary");
                checkEligibilityBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.SHIELD_CHECK, 15, "#FFFFFF"));
            }
        };

        Runnable performEligibilityCheck = () -> {
            InvoiceSummary inv = invoiceCombo.getValue();
            if (inv == null) {
                showAlert(Alert.AlertType.WARNING, "No Invoice Selected",
                        "Please search and select an invoice first before checking return eligibility.");
                return;
            }
            try {
                alreadyRefundedRef.set(returnDAO.findAlreadyRefundedAmount(inv.getInvoiceId()));
                hasExistingReturnRef.set(returnDAO.hasActiveReturnReceipt(inv.getInvoiceId()));
                dialogItems.setAll(salesDAO.findInvoiceItems(inv.getInvoiceId()));
                eligibilityCheckedRef.set(true);
                runEligibilityAndTotals.run();
                table.refresh();
                checkEligibilityBtn.getStyleClass().removeAll("btn-primary", "btn-secondary");
                checkEligibilityBtn.getStyleClass().add("btn-secondary");
                checkEligibilityBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.SHIELD_CHECK, 15, "#2563EB"));
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Error Loading Invoice Items", e.getMessage());
            }
        };

        invoiceCombo.valueProperty().addListener((obs, o, inv) -> resetEligibilityPending.run());
        checkEligibilityBtn.setOnAction(e -> performEligibilityCheck.run());

        invoiceSearchField.textProperty().addListener((obs, o, kw) -> {
            String q = kw == null ? "" : kw.trim().toLowerCase(Locale.ROOT);
            List<InvoiceSummary> matched = allInvoices.stream()
                    .filter(inv -> q.isEmpty()
                            || inv.getInvoiceCode().toLowerCase(Locale.ROOT).contains(q)
                            || inv.getCustomerName().toLowerCase(Locale.ROOT).contains(q)
                            || inv.getCustomerPhone().toLowerCase(Locale.ROOT).contains(q))
                    .toList();
            filteredInvoiceList.setAll(matched);
            matchCountLbl.setText(matched.size() + (q.isEmpty() ? " invoice(s)" : " match(es)"));
            InvoiceSummary current = invoiceCombo.getValue();
            if (current != null && !matched.contains(current)) {
                invoiceCombo.setValue(null);
            }
        });

        if (initialSearchKeyword != null && !initialSearchKeyword.isBlank()) {
            invoiceSearchField.setText(initialSearchKeyword);
        }

        if (preselectedInvoice != null) {
            InvoiceSummary target = allInvoices.stream()
                    .filter(inv -> inv.getInvoiceId() == preselectedInvoice.getInvoiceId())
                    .findFirst()
                    .orElse(null);
            invoiceCombo.setValue(target);
            if (target != null) {
                performEligibilityCheck.run();
            } else {
                resetEligibilityPending.run();
            }
        } else {
            invoiceCombo.setValue(null);
            resetEligibilityPending.run();
            dialog.setOnShown(e -> Platform.runLater(invoiceSearchField::requestFocus));
        }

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
        formGrid.setVgap(8);
        formGrid.addRow(0, new Label("Lookup Invoice:"), lookupRow);
        formGrid.addRow(1, new Label("Original Invoice (*):"), invoiceSelectRow);
        formGrid.addRow(2, new Label("Return Reason (*):"), reasonField);
        formGrid.addRow(3, new Label("Refund Method:"), refundMethodCombo);
        formGrid.addRow(4, new Label("Processing Mode:"), processModeCombo);
        GridPane.setHgrow(lookupRow, Priority.ALWAYS);
        GridPane.setHgrow(invoiceSelectRow, Priority.ALWAYS);
        GridPane.setHgrow(reasonField, Priority.ALWAYS);

        Region refundSpacer = new Region();
        HBox.setHgrow(refundSpacer, Priority.ALWAYS);
        HBox refundBar = new HBox(10, new Label("Refund Amount:"), capNoteLbl, refundSpacer, totalRefundLbl);
        refundBar.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(10, formGrid, invoiceMetaLbl, eligibilityBox, table, refundBar);
        content.setPadding(new Insets(12));
        content.setPrefWidth(820);
        dialog.getDialogPane().setContent(content);

        // Validate on Save button without closing dialog on errors
        saveButtonNode.addEventFilter(ActionEvent.ACTION, event -> {
            InvoiceSummary inv = invoiceCombo.getValue();
            EligibilityResult result = latestEligibilityRef.get();
            if (inv == null || !eligibilityCheckedRef.get() || result == null) {
                showAlert(Alert.AlertType.WARNING, "Eligibility Check Required",
                        "Please select an invoice and click 'Check Eligibility' first before creating a return.");
                event.consume();
                return;
            }
            if (!result.invoiceEligible()) {
                showAlert(Alert.AlertType.ERROR, "Not Eligible for Return",
                        "This invoice failed Return Eligibility verification and cannot be returned.");
                event.consume();
                return;
            }
            if (!result.selectionValid()) {
                boolean hasExpiredRestock = result.checks().stream()
                        .anyMatch(c -> c.status() == CheckStatus.FAIL && c.rule().contains("Expired Batch"));
                showAlert(Alert.AlertType.WARNING, "Invalid Return Selection",
                        hasExpiredRestock
                                ? "One or more selected items belong to an expired batch and cannot be Restocked. Switch their disposition to 'Dispose'."
                                : "Please set Return Qty > 0 for at least one eligible product.");
                event.consume();
                return;
            }
            if (reasonField.getText() == null || reasonField.getText().isBlank()) {
                showAlert(Alert.AlertType.WARNING, "Missing Return Reason", "Please enter a reason for this return.");
                reasonField.requestFocus();
                event.consume();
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
                        "Return receipt " + retCode + " created successfully ("
                                + SalesFormatUtil.returnStatusLabel(initialStatus)
                                + " • Refund: " + SalesFormatUtil.formatVnd(result.finalRefundAmount()) + ").");
                handleSearch();
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Return Creation Error", e.getMessage());
                event.consume();
            }
        });

        dialog.showAndWait();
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
