package com.pharmio.controller;

import com.pharmio.model.BatchAlertView;
import com.pharmio.model.ImportDetailView;
import com.pharmio.model.ImportReceiptView;
import com.pharmio.model.ImportRowItem;
import com.pharmio.model.ProductOption;
import com.pharmio.model.RestockReportView;
import com.pharmio.model.Supplier;
import com.pharmio.model.UserSession;
import com.pharmio.service.BatchImportService;
import com.pharmio.util.LucideIcon;
import com.pharmio.util.SearchableComboBox;
import com.pharmio.util.TablePaginationHelper;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.File;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for Batch Import & Inventory Management (UC11):
 * - Create Import Receipt (Manual Entry & Apache POI Excel Import)
 * - View Import Receipts & Inventory Reports
 * - Monitor Stock & Expiration Alerts + Restocking Report
 */
public class BatchImportController {

    private static final DecimalFormat MONEY_FMT = new DecimalFormat("#,##0");

    private final BatchImportService service = new BatchImportService();

    // Tabs
    @FXML private TabPane mainTabPane;
    @FXML private Tab createTab;
    @FXML private Tab historyTab;
    @FXML private Tab alertsTab;
    @FXML private Tab allBatchesTab;
    @FXML private TextField batchSearchField;
    @FXML private ComboBox<String> batchStatusFilter;
    @FXML private DatePicker batchExpiryFrom;
    @FXML private DatePicker batchExpiryTo;
    @FXML private TableView<BatchAlertView> allBatchesTable;
    @FXML private TableColumn<BatchAlertView, Number> bIdCol;
    @FXML private TableColumn<BatchAlertView, String> bNumberCol;
    @FXML private TableColumn<BatchAlertView, String> bProductCol;
    @FXML private TableColumn<BatchAlertView, String> bTypeCol;
    @FXML private TableColumn<BatchAlertView, String> bMfgCol;
    @FXML private TableColumn<BatchAlertView, String> bExpCol;
    @FXML private TableColumn<BatchAlertView, Number> bQtyCol;
    @FXML private TableColumn<BatchAlertView, String> bStatusCol;
    @FXML private Pagination batchPagination;

    private final ObservableList<BatchAlertView> allBatchesMaster = FXCollections.observableArrayList();
    private FilteredList<BatchAlertView> allBatchesFiltered;

    // Tab 1: Create Import Receipt
    @FXML private Label importSourceBadge;
    @FXML private Button downloadTemplateBtn;
    @FXML private Button importExcelBtn;
    @FXML private TextField importCodeField;
    @FXML private ComboBox<Supplier> supplierCombo;
    @FXML private DatePicker importDatePicker;
    @FXML private TextField staffField;
    @FXML private TextField notesField;

    @FXML private Label lineErrorLabel;
    @FXML private ComboBox<ProductOption> productCombo;
    @FXML private TextField batchNumberField;
    @FXML private DatePicker mfgDatePicker;
    @FXML private DatePicker expiryDatePicker;
    @FXML private TextField quantityField;
    @FXML private TextField unitPriceField;

    @FXML private TableView<ImportRowItem> stagingTable;
    @FXML private TableColumn<ImportRowItem, String> stTypeCol;
    @FXML private TableColumn<ImportRowItem, String> stCodeCol;
    @FXML private TableColumn<ImportRowItem, String> stNameCol;
    @FXML private TableColumn<ImportRowItem, String> stBatchCol;
    @FXML private TableColumn<ImportRowItem, String> stMfgCol;
    @FXML private TableColumn<ImportRowItem, String> stExpCol;
    @FXML private TableColumn<ImportRowItem, Number> stQtyCol;
    @FXML private TableColumn<ImportRowItem, String> stPriceCol;
    @FXML private TableColumn<ImportRowItem, String> stTotalCol;
    @FXML private TableColumn<ImportRowItem, String> stStatusCol;
    @FXML private TableColumn<ImportRowItem, ImportRowItem> stActionCol;

    @FXML private Label stagingSummaryLabel;
    @FXML private Label stagingErrorCountLabel;
    @FXML private Button saveReceiptBtn;

    // Tab 2: Import Receipts & Reports
    @FXML private Label kpiReceiptCount;
    @FXML private Label kpiUnitsImported;
    @FXML private Label kpiImportValue;
    @FXML private Label kpiCurrentStock;
    @FXML private TextField histSearchField;
    @FXML private ComboBox<Supplier> histSupplierFilter;
    @FXML private DatePicker histFromDate;
    @FXML private DatePicker histToDate;
    @FXML private ComboBox<String> histCategoryFilter;
    @FXML private TextField histProductNameField;
    @FXML private TextField histProductCodeField;
    @FXML private TableView<ImportReceiptView> receiptTable;
    @FXML private TableColumn<ImportReceiptView, String> rcCodeCol;
    @FXML private TableColumn<ImportReceiptView, String> rcDateCol;
    @FXML private TableColumn<ImportReceiptView, String> rcSupplierCol;
    @FXML private TableColumn<ImportReceiptView, String> rcStaffCol;
    @FXML private TableColumn<ImportReceiptView, String> rcSourceCol;
    @FXML private TableColumn<ImportReceiptView, Number> rcLinesCol;
    @FXML private TableColumn<ImportReceiptView, Number> rcUnitsCol;
    @FXML private TableColumn<ImportReceiptView, String> rcTotalCol;
    @FXML private TableColumn<ImportReceiptView, String> rcStatusCol;
    @FXML private Pagination receiptPagination;
    @FXML private Label selectedReceiptLabel;

    @FXML private TableView<ImportDetailView> receiptDetailTable;
    @FXML private TableColumn<ImportDetailView, String> rdCodeCol;
    @FXML private TableColumn<ImportDetailView, String> rdNameCol;
    @FXML private TableColumn<ImportDetailView, String> rdCategoryCol;
    @FXML private TableColumn<ImportDetailView, String> rdBatchCol;
    @FXML private TableColumn<ImportDetailView, String> rdMfgCol;
    @FXML private TableColumn<ImportDetailView, String> rdExpCol;
    @FXML private TableColumn<ImportDetailView, Number> rdQtyCol;
    @FXML private TableColumn<ImportDetailView, Number> rdStockCol;
    @FXML private TableColumn<ImportDetailView, String> rdPriceCol;
    @FXML private TableColumn<ImportDetailView, String> rdLineTotalCol;
    @FXML private TableColumn<ImportDetailView, String> rdStatusCol;

    // Tab 3: Stock & Expiration Alerts
    @FXML private Label kpiExpired;
    @FXML private Label kpiNearExpiry;
    @FXML private Label kpiOutOfStock;
    @FXML private Label kpiLowStock;
    @FXML private TextField alertSearchField;
    @FXML private ComboBox<String> alertCategoryFilter;
    @FXML private ComboBox<String> alertLevelFilter;
    @FXML private TextField nearExpiryDaysField;
    @FXML private Button refreshAlertsBtn;

    @FXML private TableView<BatchAlertView> alertTable;
    @FXML private TableColumn<BatchAlertView, String> alCodeCol;
    @FXML private TableColumn<BatchAlertView, String> alNameCol;
    @FXML private TableColumn<BatchAlertView, String> alCategoryCol;
    @FXML private TableColumn<BatchAlertView, String> alBatchCol;
    @FXML private TableColumn<BatchAlertView, String> alExpCol;
    @FXML private TableColumn<BatchAlertView, Number> alDaysCol;
    @FXML private TableColumn<BatchAlertView, Number> alStockCol;
    @FXML private TableColumn<BatchAlertView, Number> alMinCol;
    @FXML private TableColumn<BatchAlertView, String> alStatusCol;
    @FXML private TableColumn<BatchAlertView, String> alAlertCol;

    @FXML private ComboBox<String> rsCategoryFilter;
    @FXML private ComboBox<String> rsSupplierFilter;
    @FXML private ComboBox<String> rsShortageFilter;
    @FXML private TableView<RestockReportView> restockTable;
    @FXML private TableColumn<RestockReportView, String> rsTypeCol;
    @FXML private TableColumn<RestockReportView, String> rsCodeCol;
    @FXML private TableColumn<RestockReportView, String> rsNameCol;
    @FXML private TableColumn<RestockReportView, String> rsCategoryCol;
    @FXML private TableColumn<RestockReportView, String> rsUnitCol;
    @FXML private TableColumn<RestockReportView, Number> rsValidStockCol;
    @FXML private TableColumn<RestockReportView, Number> rsMinStockCol;
    @FXML private TableColumn<RestockReportView, Number> rsShortageCol;
    @FXML private TableColumn<RestockReportView, String> rsSupplierCol;
    @FXML private TableColumn<RestockReportView, String> rsStatusCol;

    private final ObservableList<ProductOption> productOptions = FXCollections.observableArrayList();
    private final ObservableList<Supplier> activeSuppliers = FXCollections.observableArrayList();
    private final ObservableList<ImportRowItem> stagingRows = FXCollections.observableArrayList();
    private final ObservableList<ImportReceiptView> receiptMaster = FXCollections.observableArrayList();
    private FilteredList<ImportReceiptView> receiptFiltered;
    private final ObservableList<BatchAlertView> alertMaster = FXCollections.observableArrayList();
    private FilteredList<BatchAlertView> alertFiltered;
    private final ObservableList<RestockReportView> restockMaster = FXCollections.observableArrayList();
    private FilteredList<RestockReportView> restockFiltered;

    private String currentImportSource = "ManualEntry";

    @FXML
    public void initialize() {
        setupIcons();
        setupCreateTab();
        setupHistoryTab();
        setupAlertsTab();
        setupAllBatchesTab();
        loadReferenceData();
        loadHistoryData();
        loadAlertsData(false);

        mainTabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == historyTab) {
                loadHistoryData();
            } else if (newTab == alertsTab) {
                loadAlertsData(false);
            }
        });
    }

    /**
     * Allows MainLayoutController to open directly on the Stock & Expiration Alerts tab.
     */
    private void setupAllBatchesTab() {
        batchStatusFilter.setItems(FXCollections.observableArrayList("All Status", "Valid", "NearExpiry", "Expired", "OutOfStock"));
        batchStatusFilter.setValue("All Status");

        bIdCol.setCellValueFactory(c -> c.getValue().batchIdProperty());
        bNumberCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        bProductCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        bTypeCol.setCellValueFactory(c -> c.getValue().productTypeProperty());
        bMfgCol.setCellValueFactory(c -> c.getValue().mfgDateStrProperty());
        bExpCol.setCellValueFactory(c -> c.getValue().expiryDateStrProperty());
        bQtyCol.setCellValueFactory(c -> c.getValue().quantityInStockProperty());
        bStatusCol.setCellValueFactory(c -> c.getValue().batchStatusProperty());

        allBatchesFiltered = new FilteredList<>(allBatchesMaster, p -> true);
        TablePaginationHelper.bind(allBatchesTable, batchPagination, allBatchesFiltered, TablePaginationHelper.DEFAULT_PAGE_SIZE);

        batchSearchField.textProperty().addListener((obs, o, n) -> applyBatchFilters());
        batchStatusFilter.valueProperty().addListener((obs, o, n) -> applyBatchFilters());
        batchExpiryFrom.valueProperty().addListener((obs, o, n) -> applyBatchFilters());
        batchExpiryTo.valueProperty().addListener((obs, o, n) -> applyBatchFilters());
        handleRefreshAllBatches();
    }

    private void applyBatchFilters() {
        String q = batchSearchField.getText() == null ? "" : batchSearchField.getText().trim().toLowerCase();
        String st = batchStatusFilter.getValue();
        LocalDate expiryFrom = batchExpiryFrom.getValue();
        LocalDate expiryTo = batchExpiryTo.getValue();
        allBatchesFiltered.setPredicate(b -> {
            boolean matchQ = q.isEmpty()
                    || b.getBatchNumber().toLowerCase().contains(q)
                    || b.getProductName().toLowerCase().contains(q);
            boolean matchSt = st == null || "All Status".equals(st) || b.getBatchStatus().equals(st);
            LocalDate expiry = b.getExpiryDate();
            boolean matchFrom = expiryFrom == null || (expiry != null && !expiry.isBefore(expiryFrom));
            boolean matchTo = expiryTo == null || (expiry != null && !expiry.isAfter(expiryTo));
            return matchQ && matchSt && matchFrom && matchTo;
        });
    }

    @FXML
    private void handleRefreshAllBatches() {
        try {
            allBatchesMaster.setAll(service.getBatchAlerts(30));
        } catch (Exception ignored) {
        }
        applyBatchFilters();
    }

    public void selectAlertsTab() {
        mainTabPane.getSelectionModel().select(alertsTab);
    }

    private void setupIcons() {
        downloadTemplateBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.DOWNLOAD, 15, "#334155"));
        downloadTemplateBtn.setGraphicTextGap(6);
        importExcelBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.FILE_SPREADSHEET, 15, "#15803D"));
        importExcelBtn.setGraphicTextGap(6);
        refreshAlertsBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.REFRESH, 15, "#FFFFFF"));
        refreshAlertsBtn.setGraphicTextGap(6);
    }

    private void setupCreateTab() {
        importDatePicker.setValue(LocalDate.now());
        mfgDatePicker.setValue(LocalDate.now().minusMonths(1));
        expiryDatePicker.setValue(LocalDate.now().plusYears(1));

        UserSession session = UserSession.getInstance();
        staffField.setText(session != null ? session.getFullName() : "Unknown");

        supplierCombo.setItems(activeSuppliers);
        supplierCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Supplier s) {
                return s == null ? "" : s.getSupplierName();
            }

            @Override
            public Supplier fromString(String string) {
                return activeSuppliers.stream()
                        .filter(s -> s.getSupplierName().equals(string))
                        .findFirst().orElse(null);
            }
        });

        SearchableComboBox.makeSearchable(productCombo, productOptions, ProductOption::getDisplayText);

        stTypeCol.setCellValueFactory(c -> new SimpleStringProperty(
                "Medicine".equals(c.getValue().getProductType()) ? "Medicine" : "Supplement"));
        stCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        stNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        stBatchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        stMfgCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getMfgDate() != null ? c.getValue().getMfgDate().toString() : ""));
        stExpCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getExpiryDate() != null ? c.getValue().getExpiryDate().toString() : ""));
        stQtyCol.setCellValueFactory(c -> c.getValue().quantityProperty());
        stPriceCol.setCellValueFactory(c -> new SimpleStringProperty(MONEY_FMT.format(c.getValue().getUnitPrice())));
        stTotalCol.setCellValueFactory(c -> new SimpleStringProperty(MONEY_FMT.format(c.getValue().getLineTotal())));
        stStatusCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isValid() ? "Valid" : c.getValue().getValidationError()));

        stStatusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("");
                } else if ("Valid".equals(item)) {
                    Label badge = new Label("Valid");
                    badge.getStyleClass().add("badge-success");
                    setText(null);
                    setGraphic(badge);
                } else {
                    setGraphic(null);
                    setText(item);
                    setStyle("-fx-text-fill: #B91C1C; -fx-font-weight: bold; -fx-font-size: 12px;");
                }
            }
        });

        stActionCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        stActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button removeBtn = new Button("Remove");
            {
                removeBtn.getStyleClass().add("btn-danger-outline");
                removeBtn.setStyle("-fx-padding: 2px 8px; -fx-pref-height: 26px; -fx-font-size: 11px;");
                removeBtn.setOnAction(e -> {
                    ImportRowItem item = getItem();
                    if (item != null) {
                        stagingRows.remove(item);
                        updateStagingSummary();
                    }
                });
            }

            @Override
            protected void updateItem(ImportRowItem item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : removeBtn);
            }
        });

        stagingTable.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(ImportRowItem item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("table-row-error");
                if (!empty && item != null && !item.isValid()) {
                    getStyleClass().add("table-row-error");
                }
            }
        });

        stagingTable.setItems(stagingRows);
    }

    private void setupHistoryTab() {
        rcCodeCol.setCellValueFactory(c -> c.getValue().importCodeProperty());
        rcDateCol.setCellValueFactory(c -> c.getValue().importDateProperty());
        rcSupplierCol.setCellValueFactory(c -> c.getValue().supplierNameProperty());
        rcStaffCol.setCellValueFactory(c -> c.getValue().staffNameProperty());
        rcSourceCol.setCellValueFactory(c -> c.getValue().importSourceProperty());
        rcLinesCol.setCellValueFactory(c -> c.getValue().itemCountProperty());
        rcUnitsCol.setCellValueFactory(c -> c.getValue().totalUnitsProperty());
        rcTotalCol.setCellValueFactory(c -> new SimpleStringProperty(MONEY_FMT.format(c.getValue().getTotalAmount())));
        rcStatusCol.setCellValueFactory(c -> c.getValue().statusProperty());

        rcSourceCol.setCellFactory(col -> badgeCell(val -> "ExcelImport".equals(val) ? "badge-info" : "badge-neutral"));
        rcStatusCol.setCellFactory(col -> badgeCell(val -> switch (val) {
            case "Completed" -> "badge-success";
            case "Cancelled" -> "badge-danger";
            default -> "badge-warning";
        }));

        receiptFiltered = new FilteredList<>(receiptMaster, p -> true);
        TablePaginationHelper.bind(receiptTable, receiptPagination, receiptFiltered, 8);

        receiptTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) ->
                showReceiptDetails(newSel));

        rdCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        rdNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        rdCategoryCol.setCellValueFactory(c -> c.getValue().categoryNameProperty());
        rdBatchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        rdMfgCol.setCellValueFactory(c -> c.getValue().mfgDateProperty());
        rdExpCol.setCellValueFactory(c -> c.getValue().expiryDateProperty());
        rdQtyCol.setCellValueFactory(c -> c.getValue().quantityImportedProperty());
        rdStockCol.setCellValueFactory(c -> c.getValue().currentStockProperty());
        rdPriceCol.setCellValueFactory(c -> new SimpleStringProperty(MONEY_FMT.format(c.getValue().getUnitPrice())));
        rdLineTotalCol.setCellValueFactory(c -> new SimpleStringProperty(MONEY_FMT.format(c.getValue().getLineTotal())));
        rdStatusCol.setCellValueFactory(c -> c.getValue().batchStatusProperty());
        rdStatusCol.setCellFactory(col -> badgeCell(this::batchStatusBadgeClass));

        histSupplierFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(Supplier s) {
                return s == null ? "All Suppliers" : s.getSupplierName();
            }

            @Override
            public Supplier fromString(String string) {
                return null;
            }
        });
    }

    private void setupAlertsTab() {
        alertLevelFilter.setItems(FXCollections.observableArrayList(
                "All Batches", "Alerts Only", "Expired", "NearExpiry", "OutOfStock", "LowStock", "OK"
        ));
        alertLevelFilter.setValue("Alerts Only");
        rsShortageFilter.setItems(FXCollections.observableArrayList(
                "All shortage levels", "Out of stock (0)", "Below minimum"
        ));
        rsShortageFilter.setValue("All shortage levels");
        rsSupplierFilter.setItems(FXCollections.observableArrayList("All suppliers"));
        rsSupplierFilter.setValue("All suppliers");

        alertSearchField.textProperty().addListener((obs, o, n) -> applyAlertFilters());
        alertCategoryFilter.valueProperty().addListener((obs, o, n) -> applyAlertFilters());
        alertLevelFilter.valueProperty().addListener((obs, o, n) -> applyAlertFilters());

        alCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        alNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        alCategoryCol.setCellValueFactory(c -> c.getValue().categoryNameProperty());
        alBatchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        alExpCol.setCellValueFactory(c -> c.getValue().expiryDateStrProperty());
        alDaysCol.setCellValueFactory(c -> c.getValue().daysToExpiryProperty());
        alStockCol.setCellValueFactory(c -> c.getValue().quantityInStockProperty());
        alMinCol.setCellValueFactory(c -> c.getValue().minStockLevelProperty());
        alStatusCol.setCellValueFactory(c -> c.getValue().batchStatusProperty());
        alAlertCol.setCellValueFactory(c -> c.getValue().alertLevelProperty());

        alStatusCol.setCellFactory(col -> badgeCell(this::batchStatusBadgeClass));
        alAlertCol.setCellFactory(col -> badgeCell(val -> switch (val) {
            case "Expired", "OutOfStock" -> "badge-danger";
            case "NearExpiry", "LowStock" -> "badge-warning";
            default -> "badge-success";
        }));

        alertFiltered = new FilteredList<>(alertMaster, p -> true);
        alertTable.setItems(alertFiltered);

        rsTypeCol.setCellValueFactory(c -> new SimpleStringProperty(
                "Medicine".equals(c.getValue().getProductType()) ? "Medicine" : "Supplement"));
        rsCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        rsNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        rsCategoryCol.setCellValueFactory(c -> c.getValue().categoryNameProperty());
        rsUnitCol.setCellValueFactory(c -> c.getValue().unitProperty());
        rsValidStockCol.setCellValueFactory(c -> c.getValue().validStockProperty());
        rsMinStockCol.setCellValueFactory(c -> c.getValue().minStockLevelProperty());
        rsShortageCol.setCellValueFactory(c -> c.getValue().shortageProperty());
        rsSupplierCol.setCellValueFactory(c -> c.getValue().preferredSupplierProperty());
        rsStatusCol.setCellValueFactory(c -> c.getValue().stockStatusProperty());
        rsStatusCol.setCellFactory(col -> badgeCell(val -> "OutOfStock".equals(val) ? "badge-danger" : "badge-warning"));
        restockFiltered = new FilteredList<>(restockMaster, p -> true);
        restockTable.setItems(restockFiltered);
        rsCategoryFilter.valueProperty().addListener((obs, o, n) -> applyRestockFilters());
        rsSupplierFilter.valueProperty().addListener((obs, o, n) -> applyRestockFilters());
        rsShortageFilter.valueProperty().addListener((obs, o, n) -> applyRestockFilters());
    }

    private void loadReferenceData() {
        try {
            productOptions.setAll(service.getActiveProducts());
            List<Supplier> suppliers = service.getActiveSuppliers();
            activeSuppliers.setAll(suppliers);
            if (!suppliers.isEmpty() && supplierCombo.getValue() == null) {
                supplierCombo.setValue(suppliers.get(0));
            }

            ObservableList<Supplier> histSup = FXCollections.observableArrayList();
            histSup.add(null);
            histSup.addAll(suppliers);
            histSupplierFilter.setItems(histSup);
            histSupplierFilter.setValue(null);

            ObservableList<String> categories = FXCollections.observableArrayList("All Categories");
            categories.addAll(service.getAllCategoryNames());
            alertCategoryFilter.setItems(categories);
            alertCategoryFilter.setValue("All Categories");
            histCategoryFilter.setItems(FXCollections.observableArrayList(categories));
            histCategoryFilter.setValue("All Categories");
            rsCategoryFilter.setItems(FXCollections.observableArrayList(categories));
            rsCategoryFilter.setValue("All Categories");

            importCodeField.setText(service.generateNextImportCode());
        } catch (Exception e) {
            showError("Failed to load reference data: " + e.getMessage());
        }
    }

    @FXML
    private void handleAddBatchRow() {
        hideLineError();
        ProductOption product = productCombo.getSelectionModel().getSelectedItem();
        if (product == null) {
            product = productCombo.getValue();
        }
        String batchNo = batchNumberField.getText() == null ? "" : batchNumberField.getText().trim();
        LocalDate mfg = mfgDatePicker.getValue();
        LocalDate exp = expiryDatePicker.getValue();

        int qty;
        double unitPrice;
        try {
            qty = Integer.parseInt(quantityField.getText().trim());
        } catch (Exception e) {
            showLineError("Quantity must be a valid positive integer.");
            return;
        }
        try {
            unitPrice = Double.parseDouble(unitPriceField.getText().trim().replace(",", ""));
        } catch (Exception e) {
            showLineError("Unit price must be a valid positive number.");
            return;
        }

        String err = service.validateRow(product, batchNo, mfg, exp, qty, unitPrice);
        if (!err.isBlank()) {
            showLineError(err);
            return;
        }

        stagingRows.add(new ImportRowItem(
                product.getProductType(), product.getProductId(), product.getProductCode(),
                product.getProductName(), product.getUnit(), batchNo, mfg, exp, qty, unitPrice, "", 0
        ));

        batchNumberField.clear();
        quantityField.clear();
        unitPriceField.clear();
        updateStagingSummary();
    }

    @FXML
    private void handleDownloadTemplate() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Batch Import Excel Template");
        chooser.setInitialFileName("pharmio_batch_import_template.xlsx");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Workbook (*.xlsx)", "*.xlsx"));
        File file = chooser.showSaveDialog(mainTabPane.getScene().getWindow());
        if (file == null) return;

        try {
            service.writeImportTemplate(file);
            showInfo("Template Saved", "Excel template created at:\n" + file.getAbsolutePath());
        } catch (Exception e) {
            showError("Failed to create Excel template: " + e.getMessage());
        }
    }

    @FXML
    private void handleImportExcel() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Batch Import Excel File");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Workbook (*.xlsx)", "*.xlsx"));
        File file = chooser.showOpenDialog(mainTabPane.getScene().getWindow());
        if (file == null) return;

        try {
            BatchImportService.ExcelImportResult result = service.parseExcelFile(file);
            stagingRows.setAll(result.rows());
            setImportSource("ExcelImport");
            updateStagingSummary();

            if (result.hasErrors()) {
                Alert errAlert = new Alert(Alert.AlertType.WARNING);
                errAlert.setTitle("Excel Validation Errors");
                errAlert.setHeaderText("Found " + result.errors().size()
                        + " validation issue(s) in " + file.getName() + ".");
                TextArea area = new TextArea(String.join("\n", result.errors()));
                area.setEditable(false);
                area.setWrapText(true);
                area.setPrefSize(560, 220);
                errAlert.getDialogPane().setExpandableContent(area);
                errAlert.getDialogPane().setExpanded(true);
                errAlert.setContentText("Invalid rows are highlighted in red. Remove or fix them in Excel and re-upload before saving.");
                errAlert.showAndWait();
            } else {
                showInfo("Excel Loaded", "Successfully loaded " + result.rows().size()
                        + " valid batch row(s) from " + file.getName()
                        + ". Please review and select a supplier, then click Save Import Receipt.");
            }
        } catch (Exception e) {
            showError("Failed to parse Excel file: " + e.getMessage());
        }
    }

    @FXML
    private void handleClearStaging() {
        stagingRows.clear();
        setImportSource("ManualEntry");
        hideLineError();
        updateStagingSummary();
    }

    @FXML
    private void handleSaveReceipt() {
        hideLineError();
        Supplier supplier = supplierCombo.getValue();
        UserSession session = UserSession.getInstance();
        int staffId = session != null ? session.getStaffId() : 0;

        try {
            int nearDays = parseNearExpiryDays();
            String savedCode = service.saveImportReceipt(
                    supplier, staffId, importCodeField.getText(),
                    importDatePicker.getValue(), currentImportSource,
                    notesField.getText(), stagingRows, nearDays
            );
            double total = stagingRows.stream().mapToDouble(ImportRowItem::getLineTotal).sum();
            int count = stagingRows.size();

            showInfo("Import Receipt Saved",
                    "Receipt " + savedCode + " saved successfully!\n"
                            + "Batches processed: " + count + "\n"
                            + "Total amount: " + MONEY_FMT.format(total) + " VNĐ\n"
                            + "Batch inventory has been updated.");

            stagingRows.clear();
            notesField.clear();
            setImportSource("ManualEntry");
            importCodeField.setText(service.generateNextImportCode());
            updateStagingSummary();
            loadHistoryData();
            loadAlertsData(false);
        } catch (IllegalArgumentException e) {
            showWarning("Validation Error", e.getMessage());
        } catch (Exception e) {
            showError("Failed to save import receipt: " + e.getMessage());
        }
    }

    @FXML
    private void handleSearchHistory() {
        loadHistoryData();
    }

    @FXML
    private void handleClearHistoryFilters() {
        histSearchField.clear();
        histSupplierFilter.setValue(null);
        histFromDate.setValue(null);
        histToDate.setValue(null);
        histCategoryFilter.setValue("All Categories");
        histProductNameField.clear();
        histProductCodeField.clear();
        loadHistoryData();
    }

    private void showReceiptDetails(ImportReceiptView receipt) {
        if (receipt == null) {
            selectedReceiptLabel.setText("Select an import receipt above to inspect batch details.");
            receiptDetailTable.setItems(FXCollections.observableArrayList());
            return;
        }
        try {
            List<ImportDetailView> details = service.getImportDetails(receipt.getImportId()).stream()
                    .filter(this::matchesImportLineFilter)
                    .toList();
            selectedReceiptLabel.setText("Receipt Details: " + receipt.getImportCode()
                    + " — " + receipt.getSupplierName()
                    + (receipt.getNotes().isBlank() ? "" : " (" + receipt.getNotes() + ")")
                    + " — " + details.size() + " matching line(s)");
            receiptDetailTable.setItems(FXCollections.observableArrayList(details));
        } catch (Exception e) {
            showError("Failed to load receipt details: " + e.getMessage());
        }
    }

    private boolean matchesImportLineFilter(ImportDetailView line) {
        String category = histCategoryFilter.getValue();
        String name = textOf(histProductNameField);
        String code = textOf(histProductCodeField);
        boolean matchCategory = category == null || category.isBlank() || "All Categories".equals(category)
                || category.equals(line.getCategoryName());
        boolean matchName = name.isEmpty() || containsIgnoreCase(line.getProductName(), name);
        boolean matchCode = code.isEmpty() || containsIgnoreCase(line.getProductCode(), code);
        return matchCategory && matchName && matchCode;
    }

    private static String textOf(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    private static boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase().contains(query.toLowerCase());
    }

    private void loadHistoryData() {
        try {
            Supplier sup = histSupplierFilter.getValue();
            Integer supId = sup != null ? Integer.parseInt(sup.getSupplierId()) : null;
            List<ImportReceiptView> list = service.getImportReceipts(
                    histFromDate.getValue(), histToDate.getValue(), supId, histSearchField.getText(),
                    histCategoryFilter.getValue(), textOf(histProductNameField), textOf(histProductCodeField)
            );
            receiptMaster.setAll(list);
            showReceiptDetails(receiptTable.getSelectionModel().getSelectedItem());

            int totalUnits = list.stream().mapToInt(ImportReceiptView::getTotalUnits).sum();
            double totalVal = list.stream().mapToDouble(ImportReceiptView::getTotalAmount).sum();
            kpiReceiptCount.setText(String.valueOf(list.size()));
            kpiUnitsImported.setText(MONEY_FMT.format(totalUnits));
            kpiImportValue.setText(MONEY_FMT.format(totalVal));
            kpiCurrentStock.setText(MONEY_FMT.format(service.getTotalCurrentStock()));
        } catch (Exception e) {
            showError("Failed to load import receipts: " + e.getMessage());
        }
    }

    @FXML
    private void handleRefreshAlerts() {
        loadAlertsData(true);
    }

    private void loadAlertsData(boolean syncDb) {
        try {
            int nearDays = parseNearExpiryDays();
            if (syncDb) {
                service.syncBatchStatuses(nearDays);
            }
            List<BatchAlertView> batches = service.getBatchAlerts(nearDays);
            List<RestockReportView> restocks = service.getRestockReport();

            alertMaster.setAll(batches);
            restockMaster.setAll(restocks);
            refreshRestockSuppliers(restocks);

            long expiredCnt = batches.stream().filter(b -> "Expired".equals(b.getBatchStatus())).count();
            long nearCnt = batches.stream().filter(b -> "NearExpiry".equals(b.getBatchStatus())).count();
            long outCnt = restocks.stream().filter(r -> "OutOfStock".equals(r.getStockStatus())).count();
            long lowCnt = restocks.stream().filter(r -> "LowStock".equals(r.getStockStatus())).count();

            kpiExpired.setText(String.valueOf(expiredCnt));
            kpiNearExpiry.setText(String.valueOf(nearCnt));
            kpiOutOfStock.setText(String.valueOf(outCnt));
            kpiLowStock.setText(String.valueOf(lowCnt));

            applyAlertFilters();
            applyRestockFilters();
        } catch (Exception e) {
            showError("Failed to load stock alerts: " + e.getMessage());
        }
    }

    private void refreshRestockSuppliers(List<RestockReportView> restocks) {
        String selected = rsSupplierFilter.getValue();
        List<String> suppliers = restocks.stream()
                .map(RestockReportView::getPreferredSupplier)
                .filter(name -> name != null && !name.isBlank())
                .distinct()
                .sorted()
                .toList();
        ObservableList<String> items = FXCollections.observableArrayList("All suppliers");
        items.addAll(suppliers);
        rsSupplierFilter.setItems(items);
        rsSupplierFilter.setValue(selected != null && items.contains(selected) ? selected : "All suppliers");
    }

    private void applyRestockFilters() {
        if (restockFiltered == null) {
            return;
        }
        String category = rsCategoryFilter.getValue();
        String supplier = rsSupplierFilter.getValue();
        String shortage = rsShortageFilter.getValue();
        restockFiltered.setPredicate(row -> {
            boolean matchCategory = category == null || category.isBlank() || "All Categories".equals(category)
                    || category.equals(row.getCategoryName());
            boolean matchSupplier = supplier == null || supplier.isBlank() || "All suppliers".equals(supplier)
                    || supplier.equals(row.getPreferredSupplier());
            boolean outOfStock = row.getValidStock() <= 0;
            boolean belowMinimum = row.getValidStock() > 0 && row.getValidStock() <= row.getMinStockLevel();
            boolean matchShortage = shortage == null || "All shortage levels".equals(shortage)
                    || ("Out of stock (0)".equals(shortage) && outOfStock)
                    || ("Below minimum".equals(shortage) && belowMinimum);
            return matchCategory && matchSupplier && matchShortage;
        });
    }

    private void applyAlertFilters() {
        String q = alertSearchField.getText() == null ? "" : alertSearchField.getText().trim().toLowerCase();
        String cat = alertCategoryFilter.getValue();
        String lvl = alertLevelFilter.getValue();

        alertFiltered.setPredicate(b -> {
            boolean matchQuery = q.isEmpty()
                    || b.getProductCode().toLowerCase().contains(q)
                    || b.getProductName().toLowerCase().contains(q)
                    || b.getBatchNumber().toLowerCase().contains(q);
            boolean matchCat = cat == null || "All Categories".equals(cat) || b.getCategoryName().equals(cat);
            boolean matchLevel = lvl == null || "All Batches".equals(lvl)
                    || ("Alerts Only".equals(lvl) && !"OK".equals(b.getAlertLevel()))
                    || b.getAlertLevel().equals(lvl)
                    || b.getBatchStatus().equals(lvl);
            return matchQuery && matchCat && matchLevel;
        });
    }

    private void setImportSource(String source) {
        this.currentImportSource = source;
        importSourceBadge.setText(source);
        importSourceBadge.getStyleClass().removeAll("badge-info", "badge-success");
        importSourceBadge.getStyleClass().add("ExcelImport".equals(source) ? "badge-success" : "badge-info");
    }

    private void updateStagingSummary() {
        int lines = stagingRows.size();
        int totalUnits = stagingRows.stream().mapToInt(ImportRowItem::getQuantity).sum();
        double totalAmt = stagingRows.stream().mapToDouble(ImportRowItem::getLineTotal).sum();
        long invalidCnt = stagingRows.stream().filter(r -> !r.isValid()).count();

        stagingSummaryLabel.setText(String.format("Lines: %d  |  Total Units: %s  |  Total Amount: %s VNĐ",
                lines, MONEY_FMT.format(totalUnits), MONEY_FMT.format(totalAmt)));

        if (invalidCnt > 0) {
            stagingErrorCountLabel.setText(invalidCnt + " invalid row(s) — fix or remove before saving");
            stagingErrorCountLabel.setVisible(true);
            stagingErrorCountLabel.setManaged(true);
        } else {
            stagingErrorCountLabel.setVisible(false);
            stagingErrorCountLabel.setManaged(false);
        }
    }

    private int parseNearExpiryDays() {
        try {
            int val = Integer.parseInt(nearExpiryDaysField.getText().trim());
            return Math.max(1, val);
        } catch (Exception e) {
            nearExpiryDaysField.setText(String.valueOf(BatchImportService.DEFAULT_NEAR_EXPIRY_DAYS));
            return BatchImportService.DEFAULT_NEAR_EXPIRY_DAYS;
        }
    }

    private void showLineError(String msg) {
        lineErrorLabel.setText(msg);
        lineErrorLabel.setVisible(true);
        lineErrorLabel.setManaged(true);
    }

    private void hideLineError() {
        lineErrorLabel.setVisible(false);
        lineErrorLabel.setManaged(false);
    }

    private String batchStatusBadgeClass(String status) {
        return switch (status) {
            case "Valid" -> "badge-success";
            case "NearExpiry" -> "badge-warning";
            case "Expired", "OutOfStock" -> "badge-danger";
            default -> "badge-neutral";
        };
    }

    private <T> TableCell<T, String> badgeCell(java.util.function.Function<String, String> styleMapper) {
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
        a.setTitle("Batch Import");
        a.setHeaderText(header);
        a.showAndWait();
    }

    private void showWarning(String header, String content) {
        Alert a = new Alert(Alert.AlertType.WARNING, content);
        a.setTitle("Batch Import");
        a.setHeaderText(header);
        a.showAndWait();
    }

    private void showError(String content) {
        Alert a = new Alert(Alert.AlertType.ERROR, content);
        a.setTitle("Batch Import Error");
        a.setHeaderText("Operation Failed");
        a.showAndWait();
    }
}
