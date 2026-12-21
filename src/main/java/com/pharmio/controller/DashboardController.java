package com.pharmio.controller;

import com.pharmio.dao.DashboardDAO;
import com.pharmio.util.LucideIcon;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.util.StringConverter;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

import java.time.LocalDate;

/**
 * Controller for Dashboard and Reports (UI-first stage with clearly identified
 * sample data).
 */
public class DashboardController {

    @FXML
    private DatePicker fromDatePicker;
    @FXML
    private DatePicker toDatePicker;
    @FXML
    private ComboBox<String> categoryFilter;
    @FXML
    private Button applyFilterBtn;

    @FXML
    private StackPane iconMedicines;
    @FXML
    private StackPane iconSupplements;
    @FXML
    private StackPane iconActive;
    @FXML
    private StackPane iconSuppliers;
    @FXML
    private StackPane iconCustomers;
    @FXML
    private StackPane iconAccounts;

    @FXML
    private Label totalMedicinesLbl;
    @FXML
    private Label totalSupplementsLbl;
    @FXML
    private Label activeInactiveLbl;
    @FXML
    private Label totalSuppliersLbl;
    @FXML
    private Label totalCustomersLbl;
    @FXML
    private Label totalAccountsLbl;

    @FXML
    private BarChart<Number, String> categoryBarChart;
    @FXML
    private NumberAxis categoryXAxis;
    @FXML
    private BarChart<String, Number> supplierBarChart;
    @FXML
    private Label supplierEmptyLbl;
    @FXML
    private LineChart<String, Number> customerLineChart;
    @FXML
    private Label customerEmptyLbl;
    @FXML
    private PieChart rolePieChart;

    @FXML
    public void initialize() {
        fromDatePicker.setValue(LocalDate.now().minusMonths(3));
        toDatePicker.setValue(LocalDate.now());
        var categories = FXCollections.observableArrayList(
                "All Categories", "Pain Relief", "Antibiotics", "Cardiovascular", "Vitamins & Minerals");
        com.pharmio.util.SearchableComboBox.makeSearchable(categoryFilter, categories, s -> s);
        categoryFilter.setValue("All Categories");

        categoryXAxis.setTickLabelFormatter(new StringConverter<>() {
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
        loadSampleCharts();
    }

    private void setupIcons() {
        applyFilterBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.FILTER, 16, "#FFFFFF"));
        applyFilterBtn.setGraphicTextGap(8);

        iconMedicines.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.PILL, 28, "#2563EB"));
        iconSupplements.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.LEAF, 28, "#2563EB"));
        iconActive.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.CHECK_CIRCLE, 28, "#2563EB"));
        iconSuppliers.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.TRUCK, 28, "#2563EB"));
        iconCustomers.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.USER_ROUND_CHECK, 28, "#2563EB"));
        iconAccounts.getChildren().setAll(LucideIcon.create(LucideIcon.Icon.USERS, 28, "#2563EB"));
    }

    @FXML
    private void handleApplyFilter() {
        // UI-only stage: refresh sample charts to demonstrate filter interaction
        loadSampleCharts();
    }

    private void loadSampleCharts() {
        try {
            DashboardDAO dao = new DashboardDAO();
            totalMedicinesLbl.setText(String.valueOf(dao.countTable("Medicine")));
            totalSupplementsLbl.setText(String.valueOf(dao.countTable("DietarySupplement")));
            totalSuppliersLbl.setText(String.valueOf(dao.countTable("Supplier")));
            totalCustomersLbl.setText(String.valueOf(dao.countTable("Customer")));
            totalAccountsLbl.setText(String.valueOf(dao.countTable("Account")));
            int[] activeInactive = dao.getActiveInactiveProducts();
            activeInactiveLbl.setText(activeInactive[0] + " / " + activeInactive[1]);

            XYChart.Series<Number, String> catSeries = new XYChart.Series<>();
            dao.getMedicinesByCategory().forEach((k, v) -> catSeries.getData().add(new XYChart.Data<>(v, k)));
            categoryBarChart.getData().setAll(catSeries);

            var supMap = dao.getProductsBySupplier();
            if (!supMap.isEmpty()) {
                XYChart.Series<String, Number> supSeries = new XYChart.Series<>();
                supMap.forEach((k, v) -> supSeries.getData().add(new XYChart.Data<>(k, v)));
                supplierBarChart.getData().setAll(supSeries);
                supplierBarChart.setVisible(true);
                supplierBarChart.setManaged(true);
                supplierEmptyLbl.setVisible(false);
                supplierEmptyLbl.setManaged(false);
            }

            var cusMap = dao.getCustomerRegistrationsByMonth();
            if (!cusMap.isEmpty()) {
                XYChart.Series<String, Number> cusSeries = new XYChart.Series<>();
                cusMap.forEach((k, v) -> cusSeries.getData().add(new XYChart.Data<>(k, v)));
                customerLineChart.getData().setAll(cusSeries);
                customerLineChart.setVisible(true);
                customerLineChart.setManaged(true);
                customerEmptyLbl.setVisible(false);
                customerEmptyLbl.setManaged(false);
            }

            var roleData = FXCollections.<PieChart.Data>observableArrayList();
            dao.getAccountsByRole().forEach((k, v) -> roleData.add(new PieChart.Data(k + " (" + v + ")", v)));
            rolePieChart.getData().setAll(roleData);
        } catch (Exception ignored) {
        }
    }
}
