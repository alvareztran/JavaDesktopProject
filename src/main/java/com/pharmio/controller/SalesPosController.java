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
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.File;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

/**
 * Controller for Pharmacist POS Sales:
 * Product search -> Cart -> Prescription (Rx) & Drug Safety Check -> Payment -> Invoice Export.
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
                c.getValue().isPrescriptionRequired() ? "Rx" : (c.getValue().isMedicine() ? "OTC" : "TPCN")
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
            private final Button addBtn = new Button("+ Thêm");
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
                    addBtn.setText(outOfStock ? "Hết hàng" : "+ Thêm");
                    addBtn.setTooltip(outOfStock
                            ? new Tooltip("Chưa có lô tồn kho. Cần Nhân viên kho nhập lô (Batch Import) trước khi bán.")
                            : new Tooltip("Thêm vào giỏ hàng"));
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
                        showAlert(Alert.AlertType.WARNING, "Số lượng tối thiểu",
                                "Số lượng thuốc trong giỏ hàng ít nhất phải là 1.\n"
                                        + "Nếu muốn bỏ '" + item.getProductName()
                                        + "' khỏi giỏ, vui lòng bấm nút xóa (thùng rác) ở cuối dòng.");
                    }
                });
                plusBtn.setOnAction(e -> {
                    SalesCartItem item = getTableView().getItems().get(getIndex());
                    if (item.getQuantity() < item.getProduct().getStockQuantity()) {
                        item.setQuantity(item.getQuantity() + 1);
                        refreshCartSummary();
                    } else {
                        showAlert(Alert.AlertType.WARNING, "Vượt tồn kho",
                                "Sản phẩm '" + item.getProductName() + "' chỉ còn tối đa "
                                        + item.getProduct().getStockQuantity() + " " + item.getUnit() + ".");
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
                delBtn.setTooltip(new Tooltip("Xóa thuốc này khỏi giỏ hàng"));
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
                "Tất cả loại sản phẩm",
                "Thuốc kê đơn (Rx)",
                "Thuốc không kê đơn (OTC)",
                "Thực phẩm chức năng"
        ));
        typeFilter.setValue("Tất cả loại sản phẩm");

        paymentMethodCombo.setItems(FXCollections.observableArrayList(
                "Tiền mặt (Cash)",
                "Chuyển khoản QR (QRTransfer)",
                "Thẻ ngân hàng (Card)"
        ));
        paymentMethodCombo.setValue("Tiền mặt (Cash)");
        paymentMethodCombo.valueProperty().addListener((obs, o, n) -> updatePaymentExtraUI());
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
            cats.add("Tất cả danh mục");
            for (SellableProduct p : products) {
                cats.add(p.getCategoryName());
            }
            categoryFilter.setItems(FXCollections.observableArrayList(cats));
            categoryFilter.setValue("Tất cả danh mục");

            List<SalesCustomerInfo> customers = salesDAO.findAllCustomersWithSafetyInfo();
            customerCombo.setItems(FXCollections.observableArrayList(customers));
            customerCombo.setValue(customers.getFirst());

            List<PromotionOption> promos = salesDAO.findActivePromotions();
            promotionCombo.setItems(FXCollections.observableArrayList(promos));
            promotionCombo.setValue(promos.getFirst());

            applyProductFilter();
            refreshCartSummary();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi kết nối dữ liệu",
                    "Không thể tải danh mục thuốc / khách hàng từ SQL Server:\n" + e.getMessage());
        }
    }

    @FXML
    private void handleRefreshProducts() {
        try {
            masterProducts.setAll(salesDAO.findSellableProducts());
            applyProductFilter();
            runDrugSafetyCheck();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi làm mới", e.getMessage());
        }
    }

    @FXML
    private void handleGenerateRxCode() {
        rxCodeField.setText(salesDAO.suggestPrescriptionCode());
    }

    @FXML
    private void handleClearCart() {
        cartItems.clear();
        refreshCartSummary();
    }

    @FXML
    private void handleEditDosage() {
        SalesCartItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Liều dùng theo đơn bác sĩ");
        dialog.setHeaderText("Cập nhật hướng dẫn dùng cho: " + selected.getProductName());

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField dosageField = new TextField(selected.getDosage());
        dosageField.setPrefWidth(280);
        TextField usageField = new TextField(selected.getUsageInstruction());
        TextField durationField = new TextField(selected.getDuration());

        grid.addRow(0, new Label("Liều dùng (*):"), dosageField);
        grid.addRow(1, new Label("Hướng dẫn sử dụng:"), usageField);
        grid.addRow(2, new Label("Thời gian dùng:"), durationField);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.OK) {
                selected.setDosage(dosageField.getText());
                selected.setUsageInstruction(usageField.getText());
                selected.setDuration(durationField.getText());
            }
        });
    }

    @FXML
    private void handleShowSafetyDetails() {
        runDrugSafetyCheck();
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Kết quả Kiểm tra An toàn Thuốc");
        dialog.setHeaderText("Đánh giá tương tác, dị ứng, chống chỉ định & đơn thuốc bác sĩ");

        VBox content = new VBox(10);
        content.setPadding(new Insets(14));
        content.setPrefWidth(580);

        if (cartItems.isEmpty()) {
            content.getChildren().add(new Label("Chưa có thuốc nào trong giỏ hàng để kiểm tra."));
        } else if (latestSafetyAlerts.isEmpty()) {
            VBox okCard = new VBox(4);
            okCard.getStyleClass().add("safety-banner-ok");
            Label l1 = new Label("An toàn để xuất bán");
            l1.setStyle("-fx-font-weight: bold; -fx-text-fill: #15803D;");
            Label l2 = new Label("Không phát hiện xung đột dị ứng, bệnh nền, tương tác thuốc hay thiếu đơn kê Rx.");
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
            showAlert(Alert.AlertType.WARNING, "Giỏ hàng trống", "Vui lòng chọn ít nhất một thuốc trước khi thanh toán.");
            return;
        }

        // Run comprehensive drug safety check before payment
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
            rxPrompt.setTitle("Giỏ hàng có thuốc kê đơn (Rx)");
            rxPrompt.setHeaderText("Thuốc kê đơn (Rx): " + String.join(", ", rxNames));
            rxPrompt.setContentText("Thuốc này thuộc danh mục kê đơn (Rx) nên chưa có thông tin bác sĩ.\n\n"
                    + "• Chọn 'Nhập đơn bác sĩ' để bổ sung Mã đơn & Tên bác sĩ.\n"
                    + "• Chọn 'Bán lẻ không kèm đơn' để thanh toán ngay cho khách vãng lai.");
            ButtonType enterRxBtn = new ButtonType("Nhập đơn bác sĩ", ButtonBar.ButtonData.CANCEL_CLOSE);
            ButtonType retailWithoutRxBtn = new ButtonType("Bán lẻ không kèm đơn", ButtonBar.ButtonData.OK_DONE);
            rxPrompt.getButtonTypes().setAll(enterRxBtn, retailWithoutRxBtn);
            if (rxPrompt.showAndWait().orElse(enterRxBtn) != retailWithoutRxBtn) {
                prescriptionModeCheck.setSelected(true);
                rxDoctorField.requestFocus();
                return;
            }
        } else if (prescriptionModeCheck.isSelected() && !rxData.isComplete()) {
            // User checked prescription mode for OTC items but left doctor blank -> proceed without saving empty prescription
            savePrescription = false;
        }

        // Block hard stock violations
        for (SalesCartItem item : cartItems) {
            if (item.getQuantity() > item.getProduct().getStockQuantity()) {
                showAlert(Alert.AlertType.ERROR, "Không đủ tồn kho",
                        "Thuốc '" + item.getProductName() + "' vượt quá số lượng tồn kho khả dụng ("
                                + item.getProduct().getStockQuantity() + ").");
                return;
            }
        }

        // Clinical danger alerts require explicit Pharmacist confirmation
        List<SafetyAlert> clinicalDangers = latestSafetyAlerts.stream()
                .filter(a -> a.getSeverity() == Severity.DANGER)
                .toList();
        if (!clinicalDangers.isEmpty()) {
            StringBuilder msg = new StringBuilder("Phát hiện cảnh báo an toàn thuốc NGHIÊM TRỌNG:\n\n");
            for (SafetyAlert a : clinicalDangers) {
                msg.append("• [").append(a.getCategory()).append("] ").append(a.getTitle()).append("\n  ")
                        .append(a.getDetail()).append("\n\n");
            }
            msg.append("Bạn có chắc chắn đã tư vấn lại với bác sĩ/khách hàng và xác nhận vẫn xuất thuốc?");

            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Xác nhận cảnh báo an toàn thuốc");
            confirm.setHeaderText("Cảnh báo dị ứng / tương tác / chống chỉ định!");
            confirm.setContentText(msg.toString());
            ButtonType overrideBtn = new ButtonType("Dược sĩ xác nhận xuất thuốc", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelBtn = new ButtonType("Hủy để kiểm tra lại", ButtonBar.ButtonData.CANCEL_CLOSE);
            confirm.getButtonTypes().setAll(overrideBtn, cancelBtn);
            if (confirm.showAndWait().orElse(cancelBtn) != overrideBtn) {
                return;
            }
        }

        // Validate cash received if Cash method
        String payMethodDb = resolvePaymentMethodDb();
        BigDecimal total = calculateTotalAmount();
        BigDecimal cashReceived = null;
        String txCode = null;
        if ("Cash".equals(payMethodDb)) {
            String rawCash = paymentExtraField.getText() == null ? "" : paymentExtraField.getText().replaceAll("[^0-9]", "");
            if (!rawCash.isBlank()) {
                cashReceived = new BigDecimal(rawCash);
                if (cashReceived.compareTo(total) < 0) {
                    showAlert(Alert.AlertType.WARNING, "Tiền khách đưa chưa đủ",
                            "Tổng thanh toán là " + SalesFormatUtil.formatVnd(total)
                                    + ", khách đưa " + SalesFormatUtil.formatVnd(cashReceived) + ".");
                    return;
                }
            } else {
                cashReceived = total;
            }
        } else {
            txCode = paymentExtraField.getText() != null ? paymentExtraField.getText().trim() : "";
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

            // Reset POS state and reload stock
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
            showAlert(Alert.AlertType.ERROR, "Lỗi thanh toán", "Không thể hoàn tất hóa đơn:\n" + e.getMessage());
        }
    }

    private void showInvoicePreviewDialog(InvoiceSummary invoice, List<InvoiceItemView> items, BigDecimal cashReceived) {
        String receiptText = exportService.buildReceiptText(invoice, items, cashReceived);

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Xuất hóa đơn - " + invoice.getInvoiceCode());
        dialog.setHeaderText("Thanh toán thành công! Mã hóa đơn: " + invoice.getInvoiceCode());

        TextArea preview = new TextArea(receiptText);
        preview.setEditable(false);
        preview.getStyleClass().add("invoice-preview-area");
        preview.setPrefWidth(620);
        preview.setPrefHeight(430);

        Button exportBtn = new Button("Lưu file hóa đơn (.html / .txt)");
        exportBtn.getStyleClass().add("btn-primary");
        exportBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.FILE_TEXT, 16, "#FFFFFF"));
        exportBtn.setGraphicTextGap(6);
        exportBtn.setOnAction(e -> {
            try {
                File saved = exportService.saveInvoiceToFile(dialog.getDialogPane().getScene().getWindow(), invoice, items, cashReceived);
                if (saved != null) {
                    showAlert(Alert.AlertType.INFORMATION, "Đã xuất hóa đơn", "Đã lưu hóa đơn tại:\n" + saved.getAbsolutePath());
                }
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Lỗi xuất file", ex.getMessage());
            }
        });

        Button printBtn = new Button("In hóa đơn");
        printBtn.getStyleClass().add("btn-secondary");
        printBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.PRINTER, 16, "#1E293B"));
        printBtn.setGraphicTextGap(6);
        printBtn.setOnAction(e -> {
            boolean printed = exportService.printReceiptText(dialog.getDialogPane().getScene().getWindow(), receiptText);
            if (printed) {
                showAlert(Alert.AlertType.INFORMATION, "In hóa đơn", "Đã gửi lệnh in hóa đơn thành công.");
            }
        });

        HBox actions = new HBox(10, exportBtn, printBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(12, preview, actions);
        root.setPadding(new Insets(12));
        dialog.getDialogPane().setContent(root);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    private void addProductToCart(SellableProduct p) {
        if (p == null || p.getStockQuantity() <= 0) {
            showAlert(Alert.AlertType.WARNING, "Hết hàng", "Sản phẩm này hiện không còn tồn kho khả dụng.");
            return;
        }
        for (SalesCartItem existing : cartItems) {
            if (existing.getProduct().getUniqueKey().equals(p.getUniqueKey())) {
                if (existing.getQuantity() >= p.getStockQuantity()) {
                    showAlert(Alert.AlertType.WARNING, "Vượt tồn kho",
                            "Đã đạt số lượng tồn tối đa (" + p.getStockQuantity() + ") cho " + p.getName());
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
            if (cat != null && !"Tất cả danh mục".equals(cat) && !cat.equals(p.getCategoryName())) return false;
            if ("Thuốc kê đơn (Rx)".equals(type) && !p.isPrescriptionRequired()) return false;
            if ("Thuốc không kê đơn (OTC)".equals(type) && (!p.isMedicine() || p.isPrescriptionRequired())) return false;
            if ("Thực phẩm chức năng".equals(type) && p.isMedicine()) return false;
            if (!kw.isBlank()) {
                return p.getName().toLowerCase(Locale.ROOT).contains(kw)
                        || p.getCode().toLowerCase(Locale.ROOT).contains(kw)
                        || p.getActiveIngredient().toLowerCase(Locale.ROOT).contains(kw)
                        || p.getBrand().toLowerCase(Locale.ROOT).contains(kw);
            }
            return true;
        });
        productCountLabel.setText(filteredProducts.size() + " sản phẩm");
    }

    private void updateSelectedProductInfo(SellableProduct p) {
        if (p == null) {
            selectedProductTitle.setText("Chọn một thuốc để xem nhanh thông tin hoạt chất, hạn dùng & cảnh báo");
            selectedProductInfo.setText("Nhấn đúp vào dòng thuốc hoặc bấm nút '+ Thêm' để đưa vào giỏ hàng.");
            return;
        }
        selectedProductTitle.setText(p.getCode() + " — " + p.getName() + " (" + p.getBrand() + ")");
        StringBuilder info = new StringBuilder();
        info.append("Hoạt chất: ").append(p.getActiveIngredient().isBlank() ? "—" : p.getActiveIngredient());
        if (p.getStockQuantity() <= 0) {
            info.append("  •  Trạng thái kho: Chưa có lô tồn kho (cần Nhân viên kho nhập lô ở Batch Import mới bán được)");
        } else {
            info.append("  •  Hạn lô gần nhất (FEFO): ").append(SalesFormatUtil.formatDate(p.getNearestExpiryDate()));
        }
        if (!p.getContraindications().isBlank()) {
            info.append("\nChống chỉ định: ").append(p.getContraindications());
        }
        if (!p.getDrugInteractions().isBlank()) {
            info.append("\nTương tác thuốc: ").append(p.getDrugInteractions());
        }
        selectedProductInfo.setText(info.toString());
    }

    private void updateCustomerClinicalStrip(SalesCustomerInfo cust) {
        if (cust == null || cust.isWalkIn()) {
            customerPhoneLabel.setText("");
            allergyInfoLabel.setText("Dị ứng: Không rõ (Khách lẻ)");
            allergyInfoLabel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
            historyInfoLabel.setText("Bệnh nền: Không rõ");
            historyInfoLabel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
            return;
        }
        customerPhoneLabel.setText("SĐT: " + cust.getPhone());
        boolean hasAllergy = !cust.getAllergies().isBlank()
                && !cust.getAllergies().equalsIgnoreCase("None")
                && !cust.getAllergies().equalsIgnoreCase("Không có");
        allergyInfoLabel.setText("Dị ứng: " + (cust.getAllergies().isBlank() ? "Không có" : cust.getAllergies()));
        allergyInfoLabel.setStyle(hasAllergy
                ? "-fx-text-fill: #B91C1C; -fx-font-weight: bold; -fx-font-size: 12px;"
                : "-fx-text-fill: #15803D; -fx-font-size: 12px;");

        boolean hasHistory = !cust.getMedicalHistory().isBlank()
                && !cust.getMedicalHistory().equalsIgnoreCase("None")
                && !cust.getMedicalHistory().equalsIgnoreCase("Không có");
        historyInfoLabel.setText("Bệnh nền: " + (cust.getMedicalHistory().isBlank() ? "Không có" : cust.getMedicalHistory()));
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
        cartHeaderLabel.setText("Giỏ hàng (" + cartItems.size() + " loại • " + totalUnits + " SP)");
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
            safetyStatusLabel.setText("Kiểm tra an toàn thuốc: Chưa có thuốc trong giỏ");
            safetyStatusLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #15803D;");
            safetySummaryLabel.setText("Hệ thống tự động kiểm tra dị ứng, bệnh nền, tương tác thuốc, trùng hoạt chất & đơn Rx.");
            return;
        }

        long dangerCount = latestSafetyAlerts.stream().filter(a -> a.getSeverity() == Severity.DANGER).count();
        long warnCount = latestSafetyAlerts.stream().filter(a -> a.getSeverity() == Severity.WARNING).count();

        if (dangerCount > 0) {
            safetyBannerBox.getStyleClass().add("safety-banner-danger");
            safetyStatusLabel.setText("CẢNH BÁO NGUY HIỂM (" + dangerCount + " lỗi an toàn)");
            safetyStatusLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #B91C1C;");
            safetySummaryLabel.setText(latestSafetyAlerts.getFirst().getTitle() + " — Nhấn 'Chi tiết' để xem đầy đủ.");
        } else if (warnCount > 0) {
            safetyBannerBox.getStyleClass().add("safety-banner-warning");
            safetyStatusLabel.setText("Cần lưu ý lâm sàng (" + warnCount + " cảnh báo)");
            safetyStatusLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #B45309;");
            safetySummaryLabel.setText(latestSafetyAlerts.getFirst().getTitle());
        } else {
            safetyBannerBox.getStyleClass().add("safety-banner-ok");
            safetyStatusLabel.setText("An toàn thuốc: Đạt chuẩn xuất bán");
            safetyStatusLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #15803D;");
            safetySummaryLabel.setText("Không phát hiện dị ứng, chống chỉ định hay tương tác thuốc bất lợi.");
        }
    }

    private void updatePaymentExtraUI() {
        String method = resolvePaymentMethodDb();
        if ("Cash".equals(method)) {
            paymentExtraLabel.setText("Khách đưa (₫):");
            paymentExtraField.setPromptText("Nhập tiền khách đưa (để trống = đúng tổng)");
            changeRow.setVisible(true);
            changeRow.setManaged(true);
        } else {
            paymentExtraLabel.setText("Mã giao dịch:");
            paymentExtraField.setPromptText("Nhập mã tham chiếu QR / POS thẻ...");
            changeRow.setVisible(false);
            changeRow.setManaged(false);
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
        discountLabel.setText("-" + SalesFormatUtil.formatVnd(discount));
        totalAmountLabel.setText(SalesFormatUtil.formatVnd(total));

        if ("Cash".equals(resolvePaymentMethodDb())) {
            String raw = paymentExtraField.getText() == null ? "" : paymentExtraField.getText().replaceAll("[^0-9]", "");
            if (raw.isBlank()) {
                changeAmountLabel.setText("0 ₫");
            } else {
                BigDecimal given = new BigDecimal(raw);
                BigDecimal change = given.subtract(total);
                changeAmountLabel.setText(change.compareTo(BigDecimal.ZERO) >= 0
                        ? SalesFormatUtil.formatVnd(change)
                        : "Thiếu " + SalesFormatUtil.formatVnd(change.abs()));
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
