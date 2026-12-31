package com.pharmio.controller;

import com.pharmio.dao.ReportsDAO;
import com.pharmio.service.ReportsService;
import com.pharmio.util.LucideIcon;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.util.StringConverter;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Report 2: Products by Supplier (Controller -> ReportsService -> ReportsDAO).
 */
public class ReportProductsBySupplierController {

    @FXML private ComboBox<String> productTypeFilter;
    @FXML private Button applyBtn;
    @FXML private Button inspectBtn;
    @FXML private BarChart<String, Number> supplierBarChart;
    @FXML private CategoryAxis supplierXAxis;
    @FXML private NumberAxis countYAxis;
    @FXML private Label emptyChartLbl;

    @FXML private TableView<ReportsDAO.SupplierProductStat> supplierTable;
    @FXML private TableColumn<ReportsDAO.SupplierProductStat, String> supplierCol;
    @FXML private TableColumn<ReportsDAO.SupplierProductStat, Number> medCountCol;
    @FXML private TableColumn<ReportsDAO.SupplierProductStat, Number> supCountCol;
    @FXML private TableColumn<ReportsDAO.SupplierProductStat, Number> totalCol;

    private final ReportsService reportsService = new ReportsService();

    @FXML
    public void initialize() {
        applyBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.FILTER, 15, "#FFFFFF"));
        applyBtn.setGraphicTextGap(6);

        productTypeFilter.setItems(FXCollections.observableArrayList(
                "All Products", "Medicines", "Dietary Supplements"));
        productTypeFilter.setValue("All Products");

        supplierXAxis.setTickLabelRotation(-45);
        supplierXAxis.setTickLabelGap(4);
        supplierXAxis.tickLabelRotationProperty().addListener((obs, o, n) -> {
            if (n.doubleValue() != -45.0) {
                javafx.application.Platform.runLater(() -> supplierXAxis.setTickLabelRotation(-45));
                com.pharmio.util.ChartLabelHelper.forceTickRotation(supplierXAxis, -45);
            }
        });

        supplierXAxis.setTickLabelRotation(-45);
        supplierXAxis.setTickLabelGap(8);
        supplierBarChart.setCategoryGap(18);
        supplierBarChart.setBarGap(6);
        countYAxis.setAutoRanging(false);
        countYAxis.setLowerBound(0);
        countYAxis.setUpperBound(2);
        countYAxis.setTickUnit(1);

        countYAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number object) {
                double v = object.doubleValue();
                return v == Math.floor(v) ? String.valueOf((int) v) : "";
            }

            @Override
            public Number fromString(String s) {
                return Integer.parseInt(s);
            }
        });

        supplierCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().supplierName()));
        medCountCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().medicineCount()));
        supCountCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().supplementCount()));
        totalCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().totalCount()));

        supplierTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) ->
                inspectBtn.setDisable(n == null));

        handleApplyFilter();
    }

    @FXML
    private void handleApplyFilter() {
        String selected = productTypeFilter.getValue() != null ? productTypeFilter.getValue() : "All Products";
        try {
            List<ReportsDAO.SupplierProductStat> rows = reportsService.getProductsBySupplier(selected);
            supplierTable.setItems(FXCollections.observableArrayList(rows));

            boolean hasData = !rows.isEmpty();
            supplierBarChart.setVisible(hasData);
            supplierBarChart.setManaged(hasData);
            emptyChartLbl.setVisible(!hasData);
            emptyChartLbl.setManaged(!hasData);

            if (hasData) {
                XYChart.Series<String, Number> medSeries = new XYChart.Series<>();
                medSeries.setName("Medicines");
                XYChart.Series<String, Number> supSeries = new XYChart.Series<>();
                supSeries.setName("Dietary Supplements");

                for (ReportsDAO.SupplierProductStat r : rows) {
                    String chartName = shortenSupplierName(r.supplierName());
                    medSeries.getData().add(new XYChart.Data<>(chartName, r.medicineCount()));
                    supSeries.getData().add(new XYChart.Data<>(chartName, r.supplementCount()));
                }

                int maxCount = rows.stream().mapToInt(r -> Math.max(r.medicineCount(), r.supplementCount())).max().orElse(0);
                countYAxis.setUpperBound(Math.max(2, maxCount + Math.max(1, (int) Math.ceil(maxCount * 0.3))));
                supplierXAxis.setTickLabelRotation(-45);
                javafx.application.Platform.runLater(() -> supplierXAxis.setTickLabelRotation(-45));
                com.pharmio.util.ChartLabelHelper.forceTickRotation(supplierXAxis, -45);

                if ("Medicines".equals(selected)) {
                    supplierBarChart.getData().setAll(medSeries);
                    com.pharmio.util.ChartLabelHelper.attachBarLabels(medSeries);
                    com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(medSeries);
                } else if ("Dietary Supplements".equals(selected)) {
                    supplierBarChart.getData().setAll(supSeries);
                    com.pharmio.util.ChartLabelHelper.attachBarLabels(supSeries);
                    com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(supSeries);
                } else {
                    supplierBarChart.getData().setAll(medSeries, supSeries);
                    com.pharmio.util.ChartLabelHelper.attachBarLabels(medSeries);
                    com.pharmio.util.ChartLabelHelper.attachBarLabels(supSeries);
                    com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(medSeries);
                    com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(supSeries);
                }
            }
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Failed to load supplier report: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    private String shortenSupplierName(String name) {
        if (name == null || name.length() <= 18) return name;
        return name.substring(0, 17).trim() + "…";
    }

    @FXML
    private void handleClearFilter() {
        productTypeFilter.setValue("All Products");
        handleApplyFilter();
    }

    @FXML
    private void handleInspectProducts() {
        ReportsDAO.SupplierProductStat selected = supplierTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        try {
            var items = reportsService.getProductsForSupplier(selected.supplierId());
            String content = items.isEmpty()
                    ? "No products recorded in import receipts for this supplier yet."
                    : items.stream()
                            .map(i -> "• " + i.productName() + " (" + i.productType() + ")")
                            .collect(Collectors.joining("\n"));
            Alert info = new Alert(Alert.AlertType.INFORMATION, content, ButtonType.OK);
            info.setTitle("Supplied Products");
            info.setHeaderText("Products supplied by " + selected.supplierName());
            info.showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Failed to load supplied products: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }
}
