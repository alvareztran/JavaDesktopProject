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

/**
 * Report 1: Products by Category (Controller -> ReportsService -> ReportsDAO).
 */
public class ReportProductsByCategoryController {

    @FXML private ComboBox<String> productTypeFilter;
    @FXML private Button applyBtn;
    @FXML private Label summaryLbl;
    @FXML private BarChart<String, Number> categoryBarChart;
    @FXML private CategoryAxis categoryXAxis;
    @FXML private NumberAxis countYAxis;
    @FXML private Label emptyChartLbl;

    @FXML private TableView<ReportsDAO.CategoryProductStat> categoryTable;
    @FXML private TableColumn<ReportsDAO.CategoryProductStat, String> categoryCol;
    @FXML private TableColumn<ReportsDAO.CategoryProductStat, String> typeCol;
    @FXML private TableColumn<ReportsDAO.CategoryProductStat, Number> countCol;

    private final ReportsService reportsService = new ReportsService();

    @FXML
    public void initialize() {
        applyBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.FILTER, 15, "#FFFFFF"));
        applyBtn.setGraphicTextGap(6);

        productTypeFilter.setItems(FXCollections.observableArrayList(
                "All Products", "Medicines", "Dietary Supplements"));
        productTypeFilter.setValue("All Products");

        categoryXAxis.setTickLabelRotation(-45);
        categoryXAxis.setTickLabelGap(8);
        categoryXAxis.tickLabelRotationProperty().addListener((obs, o, n) -> {
            if (n.doubleValue() != -45.0) {
                javafx.application.Platform.runLater(() -> categoryXAxis.setTickLabelRotation(-45));
                com.pharmio.util.ChartLabelHelper.forceTickRotation(categoryXAxis, -45);
            }
        });
        categoryBarChart.setAnimated(false);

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

        categoryCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().categoryName()));
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().productType()));
        countCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().totalCount()));

        handleApplyFilter();
    }

    @FXML
    private void handleApplyFilter() {
        String selected = productTypeFilter.getValue() != null ? productTypeFilter.getValue() : "All Products";
        try {
            List<ReportsDAO.CategoryProductStat> rows = reportsService.getProductsByCategory(selected);
            categoryTable.setItems(FXCollections.observableArrayList(rows));

            int totalProducts = rows.stream().mapToInt(ReportsDAO.CategoryProductStat::totalCount).sum();
            summaryLbl.setText("Categories: " + rows.size() + "  •  Total Products: " + totalProducts);

            boolean hasData = !rows.isEmpty();
            categoryBarChart.setVisible(hasData);
            categoryBarChart.setManaged(hasData);
            emptyChartLbl.setVisible(!hasData);
            emptyChartLbl.setManaged(!hasData);

            if (hasData) {
                XYChart.Series<String, Number> medSeries = new XYChart.Series<>();
                medSeries.setName("Medicines");
                XYChart.Series<String, Number> supSeries = new XYChart.Series<>();
                supSeries.setName("Dietary Supplements");

                for (ReportsDAO.CategoryProductStat r : rows) {
                    medSeries.getData().add(new XYChart.Data<>(r.categoryName(), r.medicineCount()));
                    supSeries.getData().add(new XYChart.Data<>(r.categoryName(), r.supplementCount()));
                }

                int maxCount = rows.stream()
                        .mapToInt(r -> Math.max(r.medicineCount(), r.supplementCount()))
                        .max().orElse(0);
                countYAxis.setAutoRanging(false);
                countYAxis.setLowerBound(0);
                countYAxis.setUpperBound(Math.max(2, maxCount + Math.max(1, (int) Math.ceil(maxCount * 0.3))));
                countYAxis.setTickUnit(Math.max(1, Math.ceil(countYAxis.getUpperBound() / 5.0)));
                categoryXAxis.setTickLabelRotation(-45);
                javafx.application.Platform.runLater(() -> categoryXAxis.setTickLabelRotation(-45));
                com.pharmio.util.ChartLabelHelper.forceTickRotation(categoryXAxis, -45);

                if ("Medicines".equals(selected)) {
                    categoryBarChart.getData().setAll(medSeries);
                    com.pharmio.util.ChartLabelHelper.attachBarLabels(medSeries);
                    com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(medSeries);
                } else if ("Dietary Supplements".equals(selected)) {
                    categoryBarChart.getData().setAll(supSeries);
                    com.pharmio.util.ChartLabelHelper.attachBarLabels(supSeries);
                    com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(supSeries);
                } else {
                    categoryBarChart.getData().setAll(medSeries, supSeries);
                    com.pharmio.util.ChartLabelHelper.attachBarLabels(medSeries);
                    com.pharmio.util.ChartLabelHelper.attachBarLabels(supSeries);
                    com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(medSeries);
                    com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(supSeries);
                }
            }
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Failed to load category report: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    @FXML
    private void handleClearFilter() {
        productTypeFilter.setValue("All Products");
        handleApplyFilter();
    }
}
