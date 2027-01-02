package com.pharmio.controller;

import com.pharmio.dao.SalesDAO;
import com.pharmio.model.UserSession;
import com.pharmio.model.sales.*;
import com.pharmio.model.sales.SafetyAlert.Severity;
import com.pharmio.service.DrugSafetyService;
import com.pharmio.service.InvoiceExportService;
import com.pharmio.util.PharmacistIcons;
import com.pharmio.util.SalesFormatUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.File;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

/**
 * Controller for Pharmacist POS Sales:
 * Product search -> Cart -> Prescription (Rx) & Drug Safety Check -> Payment -> Visual Invoice Export.
 */
public class SalesPosController {

    private final SalesDAO salesDAO = new SalesDAO();
    private final DrugSafetyService safetyService = new DrugSafetyService();
    private final InvoiceExportService exportService = new InvoiceExportService();

    private final ObservableList<SellableProduct> masterProducts = FXCollections.observableArrayList();
    private FilteredList<SellableProduct> filteredProducts;
    private final ObservableList<SalesCartItem> cartItems = FXCollections.observableArrayList();
    private List<SafetyAlert> latestSafetyAlerts = List.of();

    // Left catalog controls
    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> typeFilter;
    @FXML private CheckBox inStockOnlyCheck;
    @FXML private Label productCountLabel;
    @FXML private Button refreshProductsBtn;
    @FXML private TableView<SellableProduct> productTable;
    @FXML private TableColumn<SellableProduct, String> prodCodeCol;
    @FXML private TableColumn<SellableProduct, String> prodNameCol;
    @FXML private TableColumn<SellableProduct, String> prodUnitCol;
    @FXML private TableColumn<SellableProduct, String> prodPriceCol;
    @FXML private TableColumn<SellableProduct, Number> prodStockCol;
    @FXML private TableColumn<SellableProduct, String> prodRxCol;
    @FXML private TableColumn<SellableProduct, Void> prodActionCol;
    @FXML private Label selectedProductTitle;
    @FXML private Label selectedProductInfo;

    // Customer & Rx controls
    @FXML private ComboBox<SalesCustomerInfo> customerCombo;
    @FXML private Label customerPhoneLabel;
    @FXML private Label allergyInfoLabel;
    @FXML private Label historyInfoLabel;
    @FXML private CheckBox prescriptionModeCheck;
    @FXML private Button genRxCodeBtn;
    @FXML private GridPane prescriptionFormGrid;
    @FXML private TextField rxCodeField;
    @FXML private DatePicker rxDatePicker;
    @FXML private TextField rxDoctorField;
    @FXML private TextField rxClinicField;
    @FXML private TextField rxDiagnosisField;
    @FXML private TextField rxNotesField;

    // Safety banner
    @FXML private VBox safetyBannerBox;
    @FXML private Label safetyStatusLabel;
    @FXML private Label safetySummaryLabel;
    @FXML private Button safetyDetailsBtn;

    // Cart
    @FXML private Label cartHeaderLabel;
    @FXML private Button editDosageBtn;
    @FXML private TableView<SalesCartItem> cartTable;
    @FXML private TableColumn<SalesCartItem, String> cartNameCol;
    @FXML private TableColumn<SalesCartItem, Void> cartQtyCol;
    @FXML private TableColumn<SalesCartItem, String> cartTotalCol;
    @FXML private TableColumn<SalesCartItem, Void> cartRemoveCol;

    // Payment & totals
    @FXML private ComboBox<PromotionOption> promotionCombo;
    @FXML private ComboBox<String> paymentMethodCombo;
    @FXML private Label paymentExtraLabel;
    @FXML private TextField paymentExtraField;
    @FXML private Label subtotalLabel;
    @FXML private Label discountLabel;
    @FXML private Label totalAmountLabel;
    @FXML private HBox changeRow;
    @FXML private Label changeAmountLabel;
    @FXML private Button checkoutBtn;

    @FXML
    public void initialize() {
        setupIcons();
        setupCatalogTable();
        setupCartTable();
        setupFiltersAndListeners();
        loadInitialData();
    }

    private void setupIcons() {
        checkoutBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.RECEIPT, 18, "#FFFFFF"));
        checkoutBtn.setGraphicTextGap(8);
        safetyDetailsBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.STETHOSCOPE, 15, "#2563EB"));
        safetyDetailsBtn.setGraphicTextGap(4);
    }

    private void setupCatalogTable() {
        prodCodeCol.setCellValueFactory(c -> c.getValue().codeProperty());
        prodNameCol.setCellValueFactory(c -> {
            SellableProduct p = c.getValue();
            String label = p.getName();
            if (!p.getActiveIngredient().isBlank()) {
                label += "\n" + p.getActiveIngredient();
            }
            return new SimpleStringProperty(label);
        });
        prodUnitCol.setCellValueFactory(c -> c.getValue().unitProperty());
        prodPriceCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getSellingPrice())));
        prodStockCol.setCellValueFactory(c -> c.getValue().stockQuantityProperty());
        prodStockCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                    return;
                }
                int qty = item.intValue();
                setText(String.valueOf(qty));
                if (qty <= 0) {
                    setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold; -fx-alignment: CENTER;");
                } else if (qty <= 10) {
                    setStyle("-fx-text-fill: #D97706; -fx-font-weight: bold; -fx-alignment: CENTER;");
                } else {
                    setStyle("-fx-text-fill: #15803D; -fx-font-weight: bold; -fx-alignment: CENTER;");
                }
            }
        });

        prodRxCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isPrescriptionRequired() ? "Rx" : (c.getValue().isMedicine() ? "OTC" : "SUP")
        ));
        prodRxCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(item);
                badge.getStyleClass().add("Rx".equals(item) ? "badge-rx" : "badge-otc");
                setGraphic(badge);
                setAlignment(Pos.CENTER);
            }
        });

        prodActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button addBtn = new Button("+ Add");
            {
                addBtn.getStyleClass().add("btn-primary");
                addBtn.setStyle("-fx-padding: 4px 10px; -fx-font-size: 12px;");
                addBtn.setOnAction(e -> {
                    SellableProduct p = getTableView().getItems().get(getIndex());
                    addProductToCart(p);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    SellableProduct p = getTableView().getItems().get(getIndex());
                    boolean outOfStock = p.getStockQuantity() <= 0;
                    addBtn.setDisable(outOfStock);
                    addBtn.setText(outOfStock ? "No Stock" : "+ Add");
                    addBtn.setTooltip(outOfStock
                            ? new Tooltip("No batch stock available. Import a batch in Warehouse Batch Imports first.")
                            : new Tooltip("Add to shopping cart"));
                    setGraphic(addBtn);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        productTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, p) -> updateSelectedProductInfo(p));
        productTable.setRowFactory(tv -> {
            TableRow<SellableProduct> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    addProductToCart(row.getItem());
                }
            });
            return row;
        });
    }

    private void setupCartTable() {
        cartNameCol.setCellValueFactory(c -> {
            SalesCartItem item = c.getValue();
            String text = item.getProductName() + (item.getProduct().isPrescriptionRequired() ? " [Rx]" : "");
            return new SimpleStringProperty(text);
        });

        cartQtyCol.setCellFactory(col -> new TableCell<>() {
            private final Button minusBtn = new Button("-");
            private final Label qtyLabel = new Label();
            private final Button plusBtn = new Button("+");
            private final HBox box = new HBox(4, minusBtn, qtyLabel, plusBtn);
            {
                box.setAlignment(Pos.CENTER);
                minusBtn.getStyleClass().add("btn-secondary");
                minusBtn.setStyle("-fx-padding: 2px 7px; -fx-font-size: 12px;");
                plusBtn.getStyleClass().add("btn-secondary");
                plusBtn.setStyle("-fx-padding: 2px 7px; -fx-font-size: 12px;");
                qtyLabel.setMinWidth(24);
                qtyLabel.setAlignment(Pos.CENTER);
                minusBtn.setOnAction(e -> {
                    SalesCartItem item = getTableView().getItems().get(getIndex());
                    if (item.getQuantity() > 1) {
                        item.setQuantity(item.getQuantity() - 1);
                        refreshCartSummary();
                    } else {
                        showAlert(Alert.AlertType.WARNING, "Minimum Quantity",
                                "Item quantity in cart must be at least 1.\n"
                                        + "To remove '" + item.getProductName()
                                        + "' from the cart, please click the delete (trash) button at the end of the row.");
                    }
                });
                plusBtn.setOnAction(e -> {
                    SalesCartItem item = getTableView().getItems().get(getIndex());
                    if (item.getQuantity() < item.getProduct().getStockQuantity()) {
                        item.setQuantity(item.getQuantity() + 1);
                        refreshCartSummary();
                    } else {
                        showAlert(Alert.AlertType.WARNING, "Exceeds Available Stock",
                                "Only " + item.getProduct().getStockQuantity() + " " + item.getUnit()
                                        + " available in stock for '" + item.getProductName() + "'.");
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    SalesCartItem cartItem = getTableView().getItems().get(getIndex());
                    qtyLabel.setText(String.valueOf(cartItem.getQuantity()));
                    setGraphic(box);
                }
            }
        });

        cartTotalCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getLineTotal())));

        cartRemoveCol.setCellFactory(col -> new TableCell<>() {
            private final Button delBtn = new Button();
            {
                delBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.TRASH, 14, "#EF4444"));
                delBtn.getStyleClass().add("btn-icon");
                delBtn.setTooltip(new Tooltip("Remove item from cart"));
                delBtn.setOnAction(e -> cartItems.remove(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : delBtn);
                setAlignment(Pos.CENTER);
            }
        });

        cartTable.setItems(cartItems);
        cartItems.addListener((ListChangeListener<SalesCartItem>) c -> refreshCartSummary());
        cartTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) ->
                editDosageBtn.setDisable(n == null || !n.getProduct().isMedicine()));
    }

    private void setupFiltersAndListeners() {
        typeFilter.setItems(FXCollections.observableArrayList(
                "All Product Types",
                "Prescription Drugs (Rx)",
                "Over-the-Counter (OTC)",
                "Dietary Supplements"
        ));
        typeFilter.setValue("All Product Types");

        paymentMethodCombo.setItems(FXCollections.observableArrayList(
                "Cash",
                "QR Transfer (QRTransfer)",
                "Bank Card (Card)"
        ));
        paymentMethodCombo.setValue("Cash");
        paymentMethodCombo.valueProperty().addListener((obs, o, n) -> updatePaymentExtraUI());
        applyCashInputFormatter();
        paymentExtraField.textProperty().addListener((obs, o, n) -> updateTotals());
        promotionCombo.valueProperty().addListener((obs, o, n) -> updateTotals());

        rxDatePicker.setValue(LocalDate.now());
        prescriptionModeCheck.selectedProperty().addListener((obs, oldVal, selected) -> {
            prescriptionFormGrid.setVisible(selected);
            prescriptionFormGrid.setManaged(selected);
            genRxCodeBtn.setVisible(selected);
            genRxCodeBtn.setManaged(selected);
            if (selected && (rxCodeField.getText() == null || rxCodeField.getText().isBlank())) {
                rxCodeField.setText(salesDAO.suggestPrescriptionCode());
            }
            runDrugSafetyCheck();
        });

        rxCodeField.textProperty().addListener((obs, o, n) -> runDrugSafetyCheck());
        rxDoctorField.textProperty().addListener((obs, o, n) -> runDrugSafetyCheck());
        rxDatePicker.valueProperty().addListener((obs, o, n) -> runDrugSafetyCheck());

        customerCombo.valueProperty().addListener((obs, o, cust) -> {
            updateCustomerClinicalStrip(cust);
            runDrugSafetyCheck();
        });

        filteredProducts = new FilteredList<>(masterProducts, p -> true);
        productTable.setItems(filteredProducts);

        Runnable applyFilter = this::applyProductFilter;
        searchField.textProperty().addListener((obs, o, n) -> applyFilter.run());
        categoryFilter.valueProperty().addListener((obs, o, n) -> applyFilter.run());
        typeFilter.valueProperty().addListener((obs, o, n) -> applyFilter.run());
        inStockOnlyCheck.selectedProperty().addListener((obs, o, n) -> applyFilter.run());
    }

    private void loadInitialData() {
        try {
            List<SellableProduct> products = salesDAO.findSellableProducts();
            masterProducts.setAll(products);

            Set<String> cats = new LinkedHashSet<>();
            cats.add("All Categories");
            for (SellableProduct p : products) {
                cats.add(p.getCategoryName());
            }
            categoryFilter.setItems(FXCollections.observableArrayList(cats));
            categoryFilter.setValue("All Categories");

            List<SalesCustomerInfo> customers = salesDAO.findAllCustomersWithSafetyInfo();
            customerCombo.setItems(FXCollections.observableArrayList(customers));
            customerCombo.setValue(customers.getFirst());

            List<PromotionOption> promos = salesDAO.findActivePromotions();
            promotionCombo.setItems(FXCollections.observableArrayList(promos));
            promotionCombo.setValue(promos.getFirst());

            applyProductFilter();
            refreshCartSummary();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Connection Error",
                    "Failed to load product catalog and customers from SQL Server:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleRefreshProducts() {
        try {
            masterProducts.setAll(salesDAO.findSellableProducts());
            applyProductFilter();
            runDrugSafetyCheck();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Refresh Error", e.getMessage());
        }
    }

    @FXML
    private void handleGenerateRxCode() {
        rxCodeField.setText(salesDAO.suggestPrescriptionCode());
    }

    @FXML
    private void handleClearCart() {
        if (cartItems.isEmpty()) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to remove all " + cartItems.size() + " item(s) from the shopping cart?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Clear Shopping Cart");
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            cartItems.clear();
            refreshCartSummary();
        }
    }

    @FXML
    private void handleEditDosage() {
        SalesCartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Prescription Dosage Instructions");
        dialog.setHeaderText("Update dosage & usage for: " + selected.getProductName());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField dosageField = new TextField(selected.getDosage());
        dosageField.setPrefWidth(280);
        TextField usageField = new TextField(selected.getUsageInstruction());
        TextField durationField = new TextField(selected.getDuration());

        grid.addRow(0, new Label("Dosage (*):"), dosageField);
        grid.addRow(1, new Label("Usage Instruction:"), usageField);
        grid.addRow(2, new Label("Duration:"), durationField);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.addEventFilter(ActionEvent.ACTION, event -> {
            if (dosageField.getText() == null || dosageField.getText().isBlank()) {
                showAlert(Alert.AlertType.WARNING, "Missing Dosage", "Dosage instruction (*) cannot be empty.");
                dosageField.requestFocus();
                event.consume();
                return;
            }
            selected.setDosage(dosageField.getText().trim());
            selected.setUsageInstruction(usageField.getText() == null ? "" : usageField.getText().trim());
            selected.setDuration(durationField.getText() == null ? "" : durationField.getText().trim());
        });

        dialog.showAndWait();
    }

    @FXML
    private void handleShowSafetyDetails() {
        runDrugSafetyCheck();
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Drug Safety Assessment");
        dialog.setHeaderText("Customer allergy information");

        VBox content = new VBox(10);
        content.setPadding(new Insets(14));
        content.setPrefWidth(580);

        if (cartItems.isEmpty()) {
            content.getChildren().add(new Label("No items in cart to evaluate."));
        } else if (latestSafetyAlerts.isEmpty()) {
            VBox okCard = new VBox(4);
            okCard.getStyleClass().add("safety-banner-ok");
            Label l1 = new Label("Recorded Allergy Information");
            l1.setStyle("-fx-font-weight: bold; -fx-text-fill: #15803D;");
            SalesCustomerInfo customer = customerCombo.getValue();
            Label l2 = new Label(customer == null || customer.getAllergies().isBlank()
                    ? "No allergies recorded for this customer."
                    : "Allergies: " + customer.getAllergies());
            l2.setWrapText(true);
            okCard.getChildren().addAll(l1, l2);
            content.getChildren().add(okCard);
        } else {
            for (SafetyAlert alert : latestSafetyAlerts) {
                VBox box = new VBox(4);
                String styleClass = switch (alert.getSeverity()) {
                    case DANGER -> "safety-banner-danger";
                    case WARNING -> "safety-banner-warning";
                    case INFO -> "safety-banner-ok";
                };
                String colorHex = switch (alert.getSeverity()) {
                    case DANGER -> "#B91C1C";
                    case WARNING -> "#B45309";
                    case INFO -> "#1D4ED8";
                };
                box.getStyleClass().add(styleClass);
                Label title = new Label("[" + alert.getCategory() + "] " + alert.getTitle());
                title.setStyle("-fx-font-weight: bold; -fx-text-fill: " + colorHex + ";");
                Label detail = new Label(alert.getDetail());
                detail.setWrapText(true);
                detail.setStyle("-fx-font-size: 13px; -fx-text-fill: #1E293B;");
                box.getChildren().addAll(title, detail);
                content.getChildren().add(box);
            }
        }

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setPrefHeight(360);
        dialog.getDialogPane().setContent(sp);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    @FXML
    private void handleCheckout() {
        if (cartItems.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Empty Cart", "Please add at least one product before checking out.");
            return;
        }

        runDrugSafetyCheck();

        boolean hasRxInCart = cartItems.stream().anyMatch(i -> i.getProduct().isPrescriptionRequired());
        PrescriptionFormData rxData = buildPrescriptionFormData();
        boolean savePrescription = prescriptionModeCheck.isSelected() && rxData.isComplete();

        if (hasRxInCart && !savePrescription) {
            List<String> rxNames = cartItems.stream()
                    .filter(i -> i.getProduct().isPrescriptionRequired())
                    .map(SalesCartItem::getProductName)
                    .toList();
            Alert rxPrompt = new Alert(Alert.AlertType.CONFIRMATION);
            rxPrompt.setTitle("Prescription Medication in Cart (Rx)");
            rxPrompt.setHeaderText("Prescription Drugs (Rx): " + String.join(", ", rxNames));
            rxPrompt.setContentText("Your cart contains prescription-only medication without attached doctor details.\n\n"
                    + "• Choose 'Enter Prescription' to fill in Prescription Code & Doctor Name.\n"
                    + "• Choose 'Proceed Without Rx' to dispense directly for a walk-in sale.");
            ButtonType enterRxBtn = new ButtonType("Enter Prescription", ButtonBar.ButtonData.CANCEL_CLOSE);
            ButtonType retailWithoutRxBtn = new ButtonType("Proceed Without Rx", ButtonBar.ButtonData.OK_DONE);
            rxPrompt.getButtonTypes().setAll(enterRxBtn, retailWithoutRxBtn);
            if (rxPrompt.showAndWait().orElse(enterRxBtn) != retailWithoutRxBtn) {
                prescriptionModeCheck.setSelected(true);
                rxDoctorField.requestFocus();
                return;
            }
        } else if (prescriptionModeCheck.isSelected() && !rxData.isComplete()) {
            savePrescription = false;
        }

        if (savePrescription && rxData.getPrescriptionDate() != null && rxData.getPrescriptionDate().isAfter(LocalDate.now())) {
            showAlert(Alert.AlertType.ERROR, "Invalid Prescription Date",
                    "Prescription date cannot be in the future (" + SalesFormatUtil.formatDate(rxData.getPrescriptionDate()) + ").");
            rxDatePicker.requestFocus();
            return;
        }

        for (SalesCartItem item : cartItems) {
            if (item.getQuantity() > item.getProduct().getStockQuantity()) {
                showAlert(Alert.AlertType.ERROR, "Insufficient Stock",
                        "'" + item.getProductName() + "' exceeds available stock ("
                                + item.getProduct().getStockQuantity() + ").");
                return;
            }
        }

        List<SafetyAlert> clinicalDangers = latestSafetyAlerts.stream()
                .filter(a -> a.getSeverity() == Severity.DANGER)
                .toList();
        if (!clinicalDangers.isEmpty()) {
            StringBuilder msg = new StringBuilder("CRITICAL drug safety alerts detected:\n\n");
            for (SafetyAlert a : clinicalDangers) {
                msg.append("• [").append(a.getCategory()).append("] ").append(a.getTitle()).append("\n  ")
                        .append(a.getDetail()).append("\n\n");
            }
            msg.append("Have you verified with the prescribing doctor/patient and confirm dispensing?");

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Drug Safety Override Confirmation");
            confirm.setHeaderText("Critical Allergy / Interaction / Contraindication Warning!");
            confirm.setContentText(msg.toString());
            ButtonType overrideBtn = new ButtonType("Pharmacist Confirms Dispensing", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelBtn = new ButtonType("Cancel & Review", ButtonBar.ButtonData.CANCEL_CLOSE);
            confirm.getButtonTypes().setAll(overrideBtn, cancelBtn);
            if (confirm.showAndWait().orElse(cancelBtn) != overrideBtn) {
                return;
            }
        }

        String payMethodDb = resolvePaymentMethodDb();
        BigDecimal total = calculateTotalAmount();
        BigDecimal cashReceived = null;
        String txCode = null;
        if ("Cash".equals(payMethodDb)) {
            String rawCash = paymentExtraField.getText() == null ? "" : paymentExtraField.getText().replaceAll("[^0-9]", "");
            if (rawCash.isBlank()) {
                showAlert(Alert.AlertType.WARNING, "Cash Received Required",
                        "Please enter the cash amount received from the customer before completing payment.\n"
                                + "Total amount due: " + SalesFormatUtil.formatVnd(total) + ".");
                paymentExtraField.requestFocus();
                return;
            }
            cashReceived = new BigDecimal(rawCash);
            if (cashReceived.compareTo(total) < 0) {
                showAlert(Alert.AlertType.WARNING, "Insufficient Cash Received",
                        "Total amount due is " + SalesFormatUtil.formatVnd(total)
                                + ", but customer provided " + SalesFormatUtil.formatVnd(cashReceived) + ".");
                paymentExtraField.requestFocus();
                return;
            }
            BigDecimal change = cashReceived.subtract(total);
            if (change.compareTo(new BigDecimal("5000000")) > 0) {
                Alert confirmLargeCash = new Alert(Alert.AlertType.CONFIRMATION);
                confirmLargeCash.setTitle("Confirm Large Cash Amount");
                confirmLargeCash.setHeaderText("Unusually high cash received detected");
                confirmLargeCash.setContentText("Total Due: " + SalesFormatUtil.formatVnd(total)
                        + "\nCash Received: " + SalesFormatUtil.formatVnd(cashReceived)
                        + "\nChange Returned: " + SalesFormatUtil.formatVnd(change)
                        + "\n\nPlease double-check for extra zeros before issuing the invoice.");
                ButtonType confirmBtn = new ButtonType("Confirm Amount", ButtonBar.ButtonData.OK_DONE);
                ButtonType reenterBtn = new ButtonType("Re-enter Cash", ButtonBar.ButtonData.CANCEL_CLOSE);
                confirmLargeCash.getButtonTypes().setAll(confirmBtn, reenterBtn);
                if (confirmLargeCash.showAndWait().orElse(reenterBtn) != confirmBtn) {
                    paymentExtraField.requestFocus();
                    paymentExtraField.selectAll();
                    return;
                }
            }
        } else {
            txCode = paymentExtraField.getText() != null ? paymentExtraField.getText().trim() : "";
            if (txCode.isBlank()) {
                showAlert(Alert.AlertType.WARNING, "Missing Transaction Reference",
                        "Please enter the " + SalesFormatUtil.paymentMethodLabel(payMethodDb)
                                + " transaction reference code before completing payment.");
                paymentExtraField.requestFocus();
                return;
            }
        }

        try {
            String username = UserSession.getInstance() != null ? UserSession.getInstance().getUsername() : "pharmacist01";
            InvoiceSummary created = salesDAO.completeSale(
                    username,
                    customerCombo.getValue(),
                    new ArrayList<>(cartItems),
                    promotionCombo.getValue(),
                    payMethodDb,
                    txCode,
                    cashReceived,
                    savePrescription,
                    rxData
            );
            List<InvoiceItemView> items = salesDAO.findInvoiceItems(created.getInvoiceId());
            showInvoicePreviewDialog(created, items, cashReceived);

            cartItems.clear();
            prescriptionModeCheck.setSelected(false);
            rxCodeField.clear();
            rxDoctorField.clear();
            rxClinicField.clear();
            rxDiagnosisField.clear();
            rxNotesField.clear();
            paymentExtraField.clear();
            if (!promotionCombo.getItems().isEmpty()) {
                promotionCombo.setValue(promotionCombo.getItems().getFirst());
            }
            handleRefreshProducts();
            refreshCartSummary();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Checkout Error", "Could not complete invoice:\n" + e.getMessage());
        }
    }

    private void showInvoicePreviewDialog(InvoiceSummary invoice, List<InvoiceItemView> items, BigDecimal cashReceived) {
        javafx.stage.Window owner = checkoutBtn.getScene() != null ? checkoutBtn.getScene().getWindow() : null;
        exportService.showInvoiceDialog(
                owner,
                invoice,
                items,
                cashReceived,
                "Payment Successful! Invoice " + invoice.getInvoiceCode() + " has been issued."
        );
    }

    private void addProductToCart(SellableProduct p) {
        if (p == null || p.getStockQuantity() <= 0) {
            showAlert(Alert.AlertType.WARNING, "Out of Stock", "This product currently has no available batch stock.");
            return;
        }
        for (SalesCartItem existing : cartItems) {
            if (existing.getProduct().getUniqueKey().equals(p.getUniqueKey())) {
                if (existing.getQuantity() >= p.getStockQuantity()) {
                    showAlert(Alert.AlertType.WARNING, "Stock Limit Reached",
                            "Maximum available stock (" + p.getStockQuantity() + ") reached for " + p.getName());
                    return;
                }
                existing.setQuantity(existing.getQuantity() + 1);
                refreshCartSummary();
                return;
            }
        }
        cartItems.add(new SalesCartItem(p, 1));
        refreshCartSummary();
    }

    private void applyProductFilter() {
        String kw = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String cat = categoryFilter.getValue();
        String type = typeFilter.getValue();
        boolean inStockOnly = inStockOnlyCheck.isSelected();

        filteredProducts.setPredicate(p -> {
            if (inStockOnly && p.getStockQuantity() <= 0) return false;
            if (cat != null && !"All Categories".equals(cat) && !cat.equals(p.getCategoryName())) return false;
            if ("Prescription Drugs (Rx)".equals(type) && !p.isPrescriptionRequired()) return false;
            if ("Over-the-Counter (OTC)".equals(type) && (!p.isMedicine() || p.isPrescriptionRequired())) return false;
            if ("Dietary Supplements".equals(type) && p.isMedicine()) return false;
            if (!kw.isBlank()) {
                return p.getName().toLowerCase(Locale.ROOT).contains(kw)
                        || p.getCode().toLowerCase(Locale.ROOT).contains(kw)
                        || p.getActiveIngredient().toLowerCase(Locale.ROOT).contains(kw)
                        || p.getBrand().toLowerCase(Locale.ROOT).contains(kw);
            }
            return true;
        });
        productCountLabel.setText(filteredProducts.size() + " product(s)");
    }

    private void updateSelectedProductInfo(SellableProduct p) {
        if (p == null) {
            selectedProductTitle.setText("Select a medicine to view active ingredients, expiry date & clinical warnings");
            selectedProductInfo.setText("Double-click a product row or click '+ Add' to add it to the cart.");
            return;
        }
        selectedProductTitle.setText(p.getCode() + " — " + p.getName() + (p.getBrand().isBlank() ? "" : " (" + p.getBrand() + ")"));
        StringBuilder info = new StringBuilder();
        info.append("Active Ingredient: ").append(p.getActiveIngredient().isBlank() ? "—" : p.getActiveIngredient());
        if (p.getStockQuantity() <= 0) {
            info.append("  •  Stock Status: Out of Stock (Import a batch via Warehouse Batch Imports to enable sales)");
        } else {
            info.append("  •  Nearest Expiry (FEFO): ").append(SalesFormatUtil.formatDate(p.getNearestExpiryDate()));
        }
        if (!p.getContraindications().isBlank()) {
            info.append("\nContraindications: ").append(p.getContraindications());
        }
        if (!p.getDrugInteractions().isBlank()) {
            info.append("\nDrug Interactions: ").append(p.getDrugInteractions());
        }
        selectedProductInfo.setText(info.toString());
    }

    private void updateCustomerClinicalStrip(SalesCustomerInfo cust) {
        if (cust == null || cust.isWalkIn()) {
            customerPhoneLabel.setText("");
            allergyInfoLabel.setText("Allergies: Unknown (Walk-in)");
            allergyInfoLabel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
            historyInfoLabel.setText("Medical History: Unknown");
            historyInfoLabel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
            return;
        }
        customerPhoneLabel.setText("Phone: " + cust.getPhone());
        boolean hasAllergy = !cust.getAllergies().isBlank()
                && !cust.getAllergies().equalsIgnoreCase("None")
                && !cust.getAllergies().equalsIgnoreCase("Không có");
        allergyInfoLabel.setText("Allergies: " + (cust.getAllergies().isBlank() ? "None" : cust.getAllergies()));
        allergyInfoLabel.setStyle(hasAllergy
                ? "-fx-text-fill: #B91C1C; -fx-font-weight: bold; -fx-font-size: 12px;"
                : "-fx-text-fill: #15803D; -fx-font-size: 12px;");

        boolean hasHistory = !cust.getMedicalHistory().isBlank()
                && !cust.getMedicalHistory().equalsIgnoreCase("None")
                && !cust.getMedicalHistory().equalsIgnoreCase("Không có");
        historyInfoLabel.setText("Medical History: " + (cust.getMedicalHistory().isBlank() ? "None" : cust.getMedicalHistory()));
        historyInfoLabel.setStyle(hasHistory
                ? "-fx-text-fill: #B45309; -fx-font-weight: bold; -fx-font-size: 12px;"
                : "-fx-text-fill: #64748B; -fx-font-size: 12px;");
    }

    private void refreshCartSummary() {
        cartTable.refresh();
        boolean hasRxInCart = cartItems.stream().anyMatch(i -> i.getProduct().isPrescriptionRequired());
        if (!hasRxInCart && prescriptionModeCheck.isSelected()
                && (rxDoctorField.getText() == null || rxDoctorField.getText().isBlank())) {
            prescriptionModeCheck.setSelected(false);
        }
        int totalUnits = cartItems.stream().mapToInt(SalesCartItem::getQuantity).sum();
        cartHeaderLabel.setText("Shopping Cart (" + cartItems.size() + " items • " + totalUnits + " units)");
        updateTotals();
        runDrugSafetyCheck();
    }

    private void runDrugSafetyCheck() {
        latestSafetyAlerts = safetyService.evaluateCart(
                cartItems,
                customerCombo.getValue(),
                prescriptionModeCheck.isSelected(),
                buildPrescriptionFormData()
        );

        safetyBannerBox.getStyleClass().removeAll("safety-banner-ok", "safety-banner-warning", "safety-banner-danger");
        if (cartItems.isEmpty()) {
            safetyBannerBox.getStyleClass().add("safety-banner-ok");
            safetyStatusLabel.setText("Drug Safety Check: Cart is empty");
            safetyStatusLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #15803D;");
            safetySummaryLabel.setText("Select a customer to view their recorded allergy information.");
            return;
        }

        long dangerCount = latestSafetyAlerts.stream().filter(a -> a.getSeverity() == Severity.DANGER).count();
        long warnCount = latestSafetyAlerts.stream().filter(a -> a.getSeverity() == Severity.WARNING).count();

        if (dangerCount > 0) {
            safetyBannerBox.getStyleClass().add("safety-banner-danger");
            safetyStatusLabel.setText("CRITICAL SAFETY ALERT (" + dangerCount + " danger)");
            safetyStatusLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #B91C1C;");
            safetySummaryLabel.setText(latestSafetyAlerts.getFirst().getTitle() + " — Click 'Details' to inspect.");
        } else if (warnCount > 0) {
            safetyBannerBox.getStyleClass().add("safety-banner-warning");
            safetyStatusLabel.setText("Clinical Precaution (" + warnCount + " warning)");
            safetyStatusLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #B45309;");
            safetySummaryLabel.setText(latestSafetyAlerts.getFirst().getTitle());
        } else {
            safetyBannerBox.getStyleClass().add("safety-banner-ok");
            safetyStatusLabel.setText("Customer Allergy Information");
            safetyStatusLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #15803D;");
            SalesCustomerInfo customer = customerCombo.getValue();
            safetySummaryLabel.setText(customer == null || customer.getAllergies().isBlank()
                    ? "Allergies: None recorded"
                    : "Allergies: " + customer.getAllergies());
        }
    }

    private void applyCashInputFormatter() {
        paymentExtraField.setTextFormatter(new TextFormatter<>(change -> {
            String next = change.getControlNewText();
            return next.matches("\\d{0,12}") ? change : null;
        }));
    }

    private void updatePaymentExtraUI() {
        String method = resolvePaymentMethodDb();
        if ("Cash".equals(method)) {
            paymentExtraLabel.setText("Cash Received (*):");
            paymentExtraField.setPromptText("Enter cash received from customer (VND)...");
            changeRow.setVisible(true);
            changeRow.setManaged(true);
            applyCashInputFormatter();
        } else {
            paymentExtraLabel.setText("Transaction Ref (*):");
            paymentExtraField.setPromptText("Enter required QR / Card transaction code...");
            changeRow.setVisible(false);
            changeRow.setManaged(false);
            paymentExtraField.setTextFormatter(null);
        }
        paymentExtraField.clear();
        updateTotals();
    }

    private void updateTotals() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (SalesCartItem item : cartItems) {
            subtotal = subtotal.add(item.getLineTotal());
        }
        PromotionOption promo = promotionCombo.getValue();
        BigDecimal discount = promo != null ? promo.calculateDiscount(subtotal) : BigDecimal.ZERO;
        BigDecimal total = subtotal.subtract(discount);

        subtotalLabel.setText(SalesFormatUtil.formatVnd(subtotal));
        if (promo != null && promo.getPromotionId() != null
                && subtotal.compareTo(BigDecimal.ZERO) > 0
                && subtotal.compareTo(promo.getMinInvoiceAmount()) < 0) {
            BigDecimal needed = promo.getMinInvoiceAmount().subtract(subtotal);
            discountLabel.setText("0 VND (Add " + SalesFormatUtil.formatVnd(needed) + " for promo)");
            discountLabel.setStyle("-fx-text-fill: #D97706; -fx-font-size: 12px;");
        } else {
            discountLabel.setText("-" + SalesFormatUtil.formatVnd(discount));
            discountLabel.setStyle("");
        }
        totalAmountLabel.setText(SalesFormatUtil.formatVnd(total));

        if ("Cash".equals(resolvePaymentMethodDb())) {
            String raw = paymentExtraField.getText() == null ? "" : paymentExtraField.getText().replaceAll("[^0-9]", "");
            if (raw.isBlank()) {
                if (total.compareTo(BigDecimal.ZERO) > 0) {
                    changeAmountLabel.setText("Enter cash received");
                    changeAmountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #B45309;");
                } else {
                    changeAmountLabel.setText("0 VND");
                    changeAmountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #22A06B;");
                }
            } else {
                BigDecimal given = new BigDecimal(raw);
                BigDecimal change = given.subtract(total);
                if (change.compareTo(BigDecimal.ZERO) >= 0) {
                    changeAmountLabel.setText(SalesFormatUtil.formatVnd(change));
                    changeAmountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #22A06B;");
                } else {
                    changeAmountLabel.setText("Short " + SalesFormatUtil.formatVnd(change.abs()));
                    changeAmountLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #EF4444;");
                }
            }
        }
    }

    private BigDecimal calculateTotalAmount() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (SalesCartItem item : cartItems) {
            subtotal = subtotal.add(item.getLineTotal());
        }
        PromotionOption promo = promotionCombo.getValue();
        BigDecimal discount = promo != null ? promo.calculateDiscount(subtotal) : BigDecimal.ZERO;
        return subtotal.subtract(discount);
    }

    private String resolvePaymentMethodDb() {
        String val = paymentMethodCombo.getValue();
        if (val == null || val.contains("Cash")) return "Cash";
        if (val.contains("QRTransfer")) return "QRTransfer";
        return "Card";
    }

    private PrescriptionFormData buildPrescriptionFormData() {
        return new PrescriptionFormData(
                rxCodeField.getText(),
                rxDoctorField.getText(),
                rxClinicField.getText(),
                rxDiagnosisField.getText(),
                rxDatePicker.getValue(),
                rxNotesField.getText()
        );
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
