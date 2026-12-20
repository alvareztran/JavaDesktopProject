package com.pharmio.controller;

import com.pharmio.util.LucideIcon;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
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
    private Label sampleBadgeLbl;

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
    private BarChart<String, Number> categoryBarChart;
    @FXML
    private BarChart<String, Number> supplierBarChart;
    @FXML
    private LineChart<String, Number> customerLineChart;
    @FXML
    private PieChart rolePieChart;

    @FXML
    public void initialize() {
        fromDatePicker.setValue(LocalDate.now().minusMonths(3));
        toDatePicker.setValue(LocalDate.now());
        categoryFilter.setItems(FXCollections.observableArrayList(
                "All Categories", "Pain Relief", "Antibiotics", "Cardiovascular", "Vitamins & Minerals"));
        categoryFilter.setValue("All Categories");

        setupIcons();
        loadSampleCharts();
    }

    private void setupIcons() {
        applyFilterBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.FILTER, 16, "#FFFFFF"));
        applyFilterBtn.setGraphicTextGap(8);
        sampleBadgeLbl.setGraphic(LucideIcon.create(LucideIcon.Icon.DATABASE, 14, "#2563EB"));
        sampleBadgeLbl.setGraphicTextGap(6);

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
        XYChart.Series<String, Number> catSeries = new XYChart.Series<>();
        catSeries.getData().add(new XYChart.Data<>("Pain Relief", 12));
        catSeries.getData().add(new XYChart.Data<>("Antibiotics", 8));
        catSeries.getData().add(new XYChart.Data<>("Cardiovascular", 6));
        catSeries.getData().add(new XYChart.Data<>("Vitamins", 15));
        catSeries.getData().add(new XYChart.Data<>("Digestive", 9));
        categoryBarChart.getData().setAll(catSeries);

        XYChart.Series<String, Number> supSeries = new XYChart.Series<>();
        supSeries.getData().add(new XYChart.Data<>("DHG Pharma", 18));
        supSeries.getData().add(new XYChart.Data<>("Imexpharm", 12));
        supSeries.getData().add(new XYChart.Data<>("Sanofi", 9));
        supSeries.getData().add(new XYChart.Data<>("Stada", 7));
        supplierBarChart.getData().setAll(supSeries);

        XYChart.Series<String, Number> cusSeries = new XYChart.Series<>();
        cusSeries.getData().add(new XYChart.Data<>("Jan", 28));
        cusSeries.getData().add(new XYChart.Data<>("Feb", 42));
        cusSeries.getData().add(new XYChart.Data<>("Mar", 55));
        cusSeries.getData().add(new XYChart.Data<>("Apr", 61));
        customerLineChart.getData().setAll(cusSeries);

        rolePieChart.setData(FXCollections.observableArrayList(
                new PieChart.Data("Pharmacist (3)", 3),
                new PieChart.Data("Admin (1)", 1),
                new PieChart.Data("Warehouse (1)", 1),
                new PieChart.Data("Manager (1)", 1)));
    }
}
