package com.pharmio.controller;

import com.pharmio.model.RestockReportView;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.LinkedHashMap;
import java.util.Map;

/** Products that are out of stock or below the minimum level. */
public class ReportRestockController {

    private final BatchImportService service = new BatchImportService();
    private final ObservableList<RestockReportView> master = FXCollections.observableArrayList();
    private FilteredList<RestockReportView> filtered;

    @FXML private Label kpiOut;
    @FXML private Label kpiLow;
    @FXML private Label kpiShortage;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> supplierFilter;
    @FXML private ComboBox<String> shortageFilter;
    @FXML private PieChart levelChart;
    @FXML private Label levelEmpty;
    @FXML private BarChart<String, Number> groupChart;
    @FXML private Label groupEmpty;
    @FXML private TableView<RestockReportView> restockTable;
    @FXML private TableColumn<RestockReportView, String> codeCol;
    @FXML private TableColumn<RestockReportView, String> nameCol;
    @FXML private TableColumn<RestockReportView, String> categoryCol;
    @FXML private TableColumn<RestockReportView, Number> stockCol;
    @FXML private TableColumn<RestockReportView, Number> minCol;
    @FXML private TableColumn<RestockReportView, Number> shortageCol;
    @FXML private TableColumn<RestockReportView, String> supplierCol;
    @FXML private TableColumn<RestockReportView, String> statusCol;

    @FXML
    public void initialize() {
        ReportCharts.tilt(groupChart);
        shortageFilter.setItems(FXCollections.observableArrayList(
                "All shortage levels", "Out of stock (0)", "Below minimum"));
        shortageFilter.setValue("All shortage levels");
        supplierFilter.setItems(FXCollections.observableArrayList("All suppliers"));
        supplierFilter.setValue("All suppliers");
        codeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        nameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        categoryCol.setCellValueFactory(c -> c.getValue().categoryNameProperty());
        stockCol.setCellValueFactory(c -> c.getValue().validStockProperty());
        minCol.setCellValueFactory(c -> c.getValue().minStockLevelProperty());
        shortageCol.setCellValueFactory(c -> c.getValue().shortageProperty());
        supplierCol.setCellValueFactory(c -> c.getValue().preferredSupplierProperty());
        statusCol.setCellValueFactory(c -> c.getValue().stockStatusProperty());
        filtered = new FilteredList<>(master, row -> true);
        restockTable.setItems(filtered);
        categoryFilter.valueProperty().addListener((obs, old, value) -> applyFilter());
        supplierFilter.valueProperty().addListener((obs, old, value) -> applyFilter());
        shortageFilter.valueProperty().addListener((obs, old, value) -> applyFilter());
        try {
            var categories = FXCollections.observableArrayList("All Categories");
            categories.addAll(service.getAllCategoryNames());
            categoryFilter.setItems(categories);
            categoryFilter.setValue("All Categories");
        } catch (Exception e) {
            showError(e.getMessage());
        }
        handleRefresh();
    }

    @FXML
    private void handleRefresh() {
        try {
            master.setAll(service.getRestockReport());
            String selected = supplierFilter.getValue();
            var suppliers = FXCollections.observableArrayList("All suppliers");
            master.stream()
                    .map(RestockReportView::getPreferredSupplier)
                    .filter(name -> name != null && !name.isBlank())
                    .distinct()
                    .sorted()
                    .forEach(suppliers::add);
            supplierFilter.setItems(suppliers);
            supplierFilter.setValue(selected != null && suppliers.contains(selected) ? selected : "All suppliers");
        } catch (Exception e) {
            showError(e.getMessage());
        }
        applyFilter();
    }

    private void applyFilter() {
        if (filtered == null) {
            return;
        }
        String category = categoryFilter.getValue();
        String supplier = supplierFilter.getValue();
        String shortage = shortageFilter.getValue();
        filtered.setPredicate(row -> {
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
        render();
    }

    private void render() {
        int out = 0;
        int low = 0;
        int units = 0;
        Map<String, Integer> byGroup = new LinkedHashMap<>();
        for (RestockReportView row : filtered) {
            if (row.getValidStock() <= 0) {
                out++;
            } else {
                low++;
            }
            units += row.getShortage();
            String group = row.getCategoryName() == null || row.getCategoryName().isBlank()
                    ? "Uncategorized" : row.getCategoryName();
            byGroup.merge(group, row.getShortage(), Integer::sum);
        }
        kpiOut.setText(String.valueOf(out));
        kpiLow.setText(String.valueOf(low));
        kpiShortage.setText(String.valueOf(units));
        Map<String, Integer> levels = new LinkedHashMap<>();
        levels.put("Out of stock (0)", out);
        levels.put("Below minimum", low);
        ReportCharts.pie(levelChart, levelEmpty, levels);
        ReportCharts.bar(groupChart, groupEmpty, "Units short", ReportCharts.topByValue(byGroup, 8));
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Restock Report");
        alert.setHeaderText("Could not load the report");
        alert.showAndWait();
    }
}
