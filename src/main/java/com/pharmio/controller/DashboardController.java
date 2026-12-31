package com.pharmio.controller;

import com.pharmio.dao.DashboardDAO;
import com.pharmio.service.DashboardService;
import com.pharmio.util.LucideIcon;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Controller for the operational overview Dashboard (3-layer: Controller ->
 * Service -> DAO).
 */
public class DashboardController {

    @FXML
    private StackPane iconMedicines;
    @FXML
    private StackPane iconSupplements;
    @FXML
    private StackPane iconCustomers;
    @FXML
    private StackPane iconInvoices;
    @FXML
    private StackPane iconRevenue;
    @FXML
    private StackPane iconLowStock;

    @FXML
    private Label totalMedicinesLbl;
    @FXML
    private Label totalSupplementsLbl;
    @FXML
    private Label totalCustomersLbl;
    @FXML
    private Label todayInvoicesLbl;
    @FXML
    private Label todayRevenueLbl;
    @FXML
    private Label lowStockLbl;

    @FXML
    private LineChart<String, Number> revenueLineChart;
    @FXML
    private Label revenueEmptyLbl;
    @FXML
    private BarChart<String, Number> salesBarChart;
    @FXML
    private NumberAxis salesYAxis;
    @FXML
    private Label salesEmptyLbl;

    @FXML
    private VBox alertsContainer;
    @FXML
    private VBox activitiesContainer;

    private final DashboardService dashboardService = new DashboardService();
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);
    private Runnable onNavigateToAlerts;

    public void setOnNavigateToAlerts(Runnable onNavigateToAlerts) {
        this.onNavigateToAlerts = onNavigateToAlerts;
    }

    @FXML
    public void initialize() {
        salesYAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number object) {
                double val = object.doubleValue();
                return val == Math.floor(val) ? String.valueOf((int) val) : "";
            }

            @Override
            public Number fromString(String string) {
                return Integer.parseInt(string);
            }
        });

        setupIcons();
        loadOverviewData();
    }

    private void setupIcons() {
        iconMedicines.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.PILL, 22, "#2563EB"));
        iconSupplements.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.LEAF, 22, "#2563EB"));
        iconCustomers.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.USER_ROUND_CHECK, 22, "#1E293B"));
        iconInvoices.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.RECEIPT, 22, "#2563EB"));
        iconRevenue.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.DOLLAR_SIGN, 22, "#16A34A"));
        iconLowStock.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.ALERT_TRIANGLE, 22, "#F59E0B"));
    }

    private void loadOverviewData() {
        try {
            DashboardService.DashboardSummary summary = dashboardService.loadOperationalOverview();

            totalMedicinesLbl.setText(String.valueOf(summary.totalMedicines()));
            totalSupplementsLbl.setText(String.valueOf(summary.totalSupplements()));
            totalCustomersLbl.setText(String.valueOf(summary.totalCustomers()));
            todayInvoicesLbl.setText(String.valueOf(summary.todayInvoices()));
            todayRevenueLbl.setText(currencyFormat.format((long) summary.todayRevenue()) + " đ");
            lowStockLbl.setText(String.valueOf(summary.lowStockProducts()));

            populateCharts(summary);
            populateAlerts(summary);
            populateActivities(summary);
        } catch (Exception e) {
            alertsContainer.getChildren().setAll(createEmptyLabel("Unable to load inventory alerts."));
            activitiesContainer.getChildren().setAll(createEmptyLabel("Unable to load recent activities."));
        }
    }

    private void populateCharts(DashboardService.DashboardSummary summary) {
        var days = summary.last7Days();
        boolean hasData = !days.isEmpty();

        revenueLineChart.setVisible(hasData);
        revenueLineChart.setManaged(hasData);
        revenueEmptyLbl.setVisible(!hasData);
        revenueEmptyLbl.setManaged(!hasData);

        salesBarChart.setVisible(hasData);
        salesBarChart.setManaged(hasData);
        salesEmptyLbl.setVisible(!hasData);
        salesEmptyLbl.setManaged(!hasData);

        if (hasData) {
            XYChart.Series<String, Number> revSeries = new XYChart.Series<>();
            XYChart.Series<String, Number> salesSeries = new XYChart.Series<>();
            for (DashboardDAO.DailyOverview d : days) {
                XYChart.Data<String, Number> revData = new XYChart.Data<>(d.dayLabel(), d.revenue());
                revSeries.getData().add(revData);

                XYChart.Data<String, Number> salesData = new XYChart.Data<>(d.dayLabel(), d.invoiceCount());
                salesSeries.getData().add(salesData);
            }
            revenueLineChart.getData().setAll(revSeries);
            com.pharmio.util.ChartLabelHelper.attachInlineLineLabels(revSeries);
            salesBarChart.getData().setAll(salesSeries);
            com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(salesSeries);
            com.pharmio.util.ChartLabelHelper.attachInlineLineLabels(revSeries);
            com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(salesSeries);

            for (XYChart.Data<String, Number> data : revSeries.getData()) {
                if (data.getNode() != null) {
                    Tooltip.install(data.getNode(),
                            new Tooltip(data.getXValue() + ": " + currencyFormat.format(data.getYValue().longValue())
                                    + " đ"));
                }
            }
            for (XYChart.Data<String, Number> data : salesSeries.getData()) {
                if (data.getNode() != null) {
                    Tooltip.install(data.getNode(),
                            new Tooltip(data.getXValue() + ": " + data.getYValue().intValue() + " invoice(s)"));
                }
            }
        }
    }

    private void populateAlerts(DashboardService.DashboardSummary summary) {
        alertsContainer.getChildren().clear();
        if (summary.alerts().isEmpty()) {
            alertsContainer.getChildren()
                    .add(createEmptyLabel("All inventory levels and expiration dates look healthy."));
            return;
        }
        int limit = Math.min(6, summary.alerts().size());
        for (int i = 0; i < limit; i++) {
            DashboardDAO.InventoryAlert alert = summary.alerts().get(i);
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("alert-row-clickable");
            row.setOnMouseClicked(e -> handleOpenAlerts());

            Label badge = new Label(alert.alertType());
            badge.getStyleClass().add("DANGER".equals(alert.severity()) ? "badge-danger" : "badge-warning");

            VBox textCol = new VBox(2);
            HBox.setHgrow(textCol, Priority.ALWAYS);
            Label nameLbl = new Label(alert.productName());
            nameLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B; -fx-font-size: 13px;");
            Label detailLbl = new Label(alert.detail());
            detailLbl.getStyleClass().add("text-secondary");
            textCol.getChildren().addAll(nameLbl, detailLbl);

            row.getChildren().addAll(badge, textCol);
            alertsContainer.getChildren().add(row);
        }
    }

    private void populateActivities(DashboardService.DashboardSummary summary) {
        activitiesContainer.getChildren().clear();
        if (summary.recentActivities().isEmpty()) {
            activitiesContainer.getChildren().add(createEmptyLabel("No recent operational activities recorded yet."));
            return;
        }
        for (DashboardDAO.RecentActivity act : summary.recentActivities()) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("alert-row");

            VBox textCol = new VBox(2);
            HBox.setHgrow(textCol, Priority.ALWAYS);
            Label descLbl = new Label(act.description());
            descLbl.setStyle("-fx-text-fill: #1E293B; -fx-font-size: 13px;");
            Label metaLbl = new Label(act.actorName());
            metaLbl.getStyleClass().add("text-secondary");
            textCol.getChildren().addAll(descLbl, metaLbl);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.SOMETIMES);
            Label timeLbl = new Label(act.timestamp());
            timeLbl.getStyleClass().add("text-secondary");

            row.getChildren().addAll(textCol, timeLbl);
            activitiesContainer.getChildren().add(row);
        }
    }

    private Label createEmptyLabel(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("text-secondary");
        lbl.setStyle("-fx-padding: 16 0;");
        return lbl;
    }

    @FXML
    private void handleOpenAlerts() {
        if (onNavigateToAlerts != null) {
            onNavigateToAlerts.run();
        }
    }
}
