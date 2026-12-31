package com.pharmio.controller;

import com.pharmio.model.ImportDetailView;
import com.pharmio.model.ImportReceiptView;
import com.pharmio.service.BatchImportService;
import com.pharmio.util.ReportCharts;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.text.DecimalFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Import and on-hand stock report for warehouse staff. */
public class ReportImportStockController {

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0");
    private final BatchImportService service = new BatchImportService();

    @FXML private Label kpiReceiptCount;
    @FXML private Label kpiUnitsImported;
    @FXML private Label kpiImportValue;
    @FXML private Label kpiCurrentStock;
    @FXML private DatePicker fromDate;
    @FXML private DatePicker toDate;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private TextField productNameField;
    @FXML private TextField productCodeField;
    @FXML private BarChart<String, Number> unitsChart;
    @FXML private Label unitsEmpty;
    @FXML private BarChart<String, Number> valueChart;
    @FXML private Label valueEmpty;
    @FXML private TableView<ImportReceiptView> receiptTable;
    @FXML private TableColumn<ImportReceiptView, String> codeCol;
    @FXML private TableColumn<ImportReceiptView, String> dateCol;
    @FXML private TableColumn<ImportReceiptView, String> supplierCol;
    @FXML private TableColumn<ImportReceiptView, Number> unitsCol;
    @FXML private TableColumn<ImportReceiptView, String> totalCol;
    @FXML private TableColumn<ImportReceiptView, String> statusCol;
    @FXML private Label detailLabel;
    @FXML private TableView<ImportDetailView> detailTable;
    @FXML private TableColumn<ImportDetailView, String> lineCodeCol;
    @FXML private TableColumn<ImportDetailView, String> lineNameCol;
    @FXML private TableColumn<ImportDetailView, String> lineCategoryCol;
    @FXML private TableColumn<ImportDetailView, String> lineBatchCol;
    @FXML private TableColumn<ImportDetailView, Number> lineQtyCol;
    @FXML private TableColumn<ImportDetailView, Number> lineStockCol;

    @FXML
    public void initialize() {
        ReportCharts.tilt(unitsChart);
        ReportCharts.tilt(valueChart);
        codeCol.setCellValueFactory(c -> c.getValue().importCodeProperty());
        dateCol.setCellValueFactory(c -> c.getValue().importDateProperty());
        supplierCol.setCellValueFactory(c -> c.getValue().supplierNameProperty());
        unitsCol.setCellValueFactory(c -> c.getValue().totalUnitsProperty());
        totalCol.setCellValueFactory(c -> new SimpleStringProperty(MONEY.format(c.getValue().getTotalAmount())));
        statusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        lineCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        lineNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        lineCategoryCol.setCellValueFactory(c -> c.getValue().categoryNameProperty());
        lineBatchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        lineQtyCol.setCellValueFactory(c -> c.getValue().quantityImportedProperty());
        lineStockCol.setCellValueFactory(c -> c.getValue().currentStockProperty());
        receiptTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> showDetails(selected));

        try {
            var categories = FXCollections.observableArrayList("All Categories");
            categories.addAll(service.getAllCategoryNames());
            categoryFilter.setItems(categories);
            categoryFilter.setValue("All Categories");
        } catch (Exception e) {
            showError(e.getMessage());
        }
        load();
    }

    @FXML
    private void handleApply() {
        load();
    }

    @FXML
    private void handleClear() {
        fromDate.setValue(null);
        toDate.setValue(null);
        categoryFilter.setValue("All Categories");
        productNameField.clear();
        productCodeField.clear();
        load();
    }

    private void load() {
        try {
            List<ImportReceiptView> receipts = service.getImportReceipts(
                    fromDate.getValue(), toDate.getValue(), null, null,
                    categoryFilter.getValue(), text(productNameField), text(productCodeField));
            receiptTable.setItems(FXCollections.observableArrayList(receipts));
            int units = receipts.stream().mapToInt(ImportReceiptView::getTotalUnits).sum();
            double value = receipts.stream().mapToDouble(ImportReceiptView::getTotalAmount).sum();
            kpiReceiptCount.setText(String.valueOf(receipts.size()));
            kpiUnitsImported.setText(MONEY.format(units));
            kpiImportValue.setText(MONEY.format(value));
            kpiCurrentStock.setText(MONEY.format(service.getTotalCurrentStock()));
            renderCharts(receipts);
            if (receiptTable.getSelectionModel().getSelectedItem() == null) {
                detailTable.getItems().clear();
                detailLabel.setText("Select an import receipt to inspect its lines.");
            }
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void renderCharts(List<ImportReceiptView> receipts) {
        Map<String, Integer> unitsByDate = new TreeMap<>();
        Map<String, Double> valueBySupplier = new LinkedHashMap<>();
        for (ImportReceiptView receipt : receipts) {
            String day = receipt.getImportDate();
            day = day != null && day.length() >= 10 ? day.substring(0, 10) : "Unknown";
            unitsByDate.merge(day, receipt.getTotalUnits(), Integer::sum);
            String supplier = receipt.getSupplierName() == null || receipt.getSupplierName().isBlank()
                    ? "Unknown" : receipt.getSupplierName();
            valueBySupplier.merge(supplier, receipt.getTotalAmount(), Double::sum);
        }
        ReportCharts.bar(unitsChart, unitsEmpty, "Units", ReportCharts.lastEntries(unitsByDate, 12));
        ReportCharts.bar(valueChart, valueEmpty, "Value (VNĐ)", ReportCharts.topByValue(valueBySupplier, 8));
    }

    private void showDetails(ImportReceiptView receipt) {
        if (receipt == null) {
            detailLabel.setText("Select an import receipt to inspect its lines.");
            detailTable.getItems().clear();
            return;
        }
        try {
            List<ImportDetailView> lines = service.getImportDetails(receipt.getImportId()).stream()
                    .filter(this::matchesLine)
                    .toList();
            detailLabel.setText(receipt.getImportCode() + " — " + lines.size() + " matching line(s)");
            detailTable.setItems(FXCollections.observableArrayList(lines));
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private boolean matchesLine(ImportDetailView line) {
        String category = categoryFilter.getValue();
        String name = text(productNameField);
        String code = text(productCodeField);
        boolean matchCategory = category == null || category.isBlank() || "All Categories".equals(category)
                || category.equals(line.getCategoryName());
        boolean matchName = name.isEmpty() || contains(line.getProductName(), name);
        boolean matchCode = code.isEmpty() || contains(line.getProductCode(), code);
        return matchCategory && matchName && matchCode;
    }

    private static String text(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase().contains(query.toLowerCase());
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Import & Stock Report");
        alert.setHeaderText("Could not load the report");
        alert.showAndWait();
    }
}
