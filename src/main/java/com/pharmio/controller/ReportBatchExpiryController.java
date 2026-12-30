package com.pharmio.controller;

import com.pharmio.model.BatchAlertView;
import com.pharmio.service.BatchImportService;
import com.pharmio.util.ReportCharts;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Inventory report grouped by batch status and expiry window. */
public class ReportBatchExpiryController {

    private final BatchImportService service = new BatchImportService();
    private final ObservableList<BatchAlertView> master = FXCollections.observableArrayList();
    private FilteredList<BatchAlertView> filtered;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private DatePicker expiryFrom;
    @FXML private DatePicker expiryTo;
    @FXML private PieChart statusChart;
    @FXML private Label statusEmpty;
    @FXML private BarChart<String, Number> expiryChart;
    @FXML private Label expiryEmpty;
    @FXML private TableView<BatchAlertView> batchTable;
    @FXML private TableColumn<BatchAlertView, String> numberCol;
    @FXML private TableColumn<BatchAlertView, String> productCol;
    @FXML private TableColumn<BatchAlertView, String> codeCol;
    @FXML private TableColumn<BatchAlertView, String> expiryCol;
    @FXML private TableColumn<BatchAlertView, Number> qtyCol;
    @FXML private TableColumn<BatchAlertView, String> statusCol;

    @FXML
    public void initialize() {
        ReportCharts.tilt(expiryChart);
        statusFilter.setItems(FXCollections.observableArrayList(
                "All Status", "Valid", "NearExpiry", "Expired", "OutOfStock"));
        statusFilter.setValue("All Status");
        numberCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        productCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        codeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        expiryCol.setCellValueFactory(c -> c.getValue().expiryDateStrProperty());
        qtyCol.setCellValueFactory(c -> c.getValue().quantityInStockProperty());
        statusCol.setCellValueFactory(c -> c.getValue().batchStatusProperty());
        filtered = new FilteredList<>(master, row -> true);
        batchTable.setItems(filtered);
        searchField.textProperty().addListener((obs, old, value) -> applyFilter());
        statusFilter.valueProperty().addListener((obs, old, value) -> applyFilter());
        expiryFrom.valueProperty().addListener((obs, old, value) -> applyFilter());
        expiryTo.valueProperty().addListener((obs, old, value) -> applyFilter());
        handleRefresh();
    }

    @FXML
    private void handleRefresh() {
        try {
            master.setAll(service.getBatchAlerts(BatchImportService.DEFAULT_NEAR_EXPIRY_DAYS));
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage());
            alert.setTitle("Batch & Expiry Report");
            alert.setHeaderText("Could not load batches");
            alert.showAndWait();
        }
        applyFilter();
    }

    private void applyFilter() {
        if (filtered == null) {
            return;
        }
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String status = statusFilter.getValue();
        LocalDate from = expiryFrom.getValue();
        LocalDate to = expiryTo.getValue();
        filtered.setPredicate(batch -> {
            boolean matchQuery = query.isEmpty()
                    || batch.getBatchNumber().toLowerCase().contains(query)
                    || batch.getProductName().toLowerCase().contains(query);
            boolean matchStatus = status == null || "All Status".equals(status) || status.equals(batch.getBatchStatus());
            LocalDate expiry = batch.getExpiryDate();
            boolean matchFrom = from == null || (expiry != null && !expiry.isBefore(from));
            boolean matchTo = to == null || (expiry != null && !expiry.isAfter(to));
            return matchQuery && matchStatus && matchFrom && matchTo;
        });
        renderCharts();
    }

    private void renderCharts() {
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        for (String status : List.of("Valid", "NearExpiry", "Expired", "OutOfStock")) {
            byStatus.put(status, 0);
        }
        Map<String, Integer> unitsByWindow = new LinkedHashMap<>();
        Map<String, Integer> batchesByWindow = new LinkedHashMap<>();
        for (String window : List.of("Expired", "0–30 days", "31–90 days", "91–180 days", "Over 180 days", "No expiry")) {
            unitsByWindow.put(window, 0);
            batchesByWindow.put(window, 0);
        }
        for (BatchAlertView batch : filtered) {
            String status = batch.getBatchStatus() == null || batch.getBatchStatus().isBlank()
                    ? "Unknown" : batch.getBatchStatus();
            byStatus.merge(status, 1, Integer::sum);
            String window = expiryWindow(batch);
            unitsByWindow.merge(window, batch.getQuantityInStock(), Integer::sum);
            batchesByWindow.merge(window, 1, Integer::sum);
        }
        boolean hasUnits = unitsByWindow.values().stream().anyMatch(qty -> qty > 0);
        ReportCharts.pie(statusChart, statusEmpty, byStatus);
        ReportCharts.bar(expiryChart, expiryEmpty, hasUnits ? "Units in stock" : "Batches",
                hasUnits ? unitsByWindow : batchesByWindow);
    }

    private static String expiryWindow(BatchAlertView batch) {
        if (batch.getExpiryDate() == null) {
            return "No expiry";
        }
        long days = batch.getDaysToExpiry();
        if (days < 0) {
            return "Expired";
        }
        if (days <= 30) {
            return "0–30 days";
        }
        if (days <= 90) {
            return "31–90 days";
        }
        if (days <= 180) {
            return "91–180 days";
        }
        return "Over 180 days";
    }
}
