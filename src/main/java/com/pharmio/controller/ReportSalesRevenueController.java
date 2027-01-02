package com.pharmio.controller;

import com.pharmio.dao.ReportsDAO;
import com.pharmio.service.ReportsService;
import com.pharmio.service.ScheduleService;
import com.pharmio.util.LucideIcon;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.util.StringConverter;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Report 4: Orders & Revenue Statistics (Controller -> ReportsService -> ReportsDAO).
 */
public class ReportSalesRevenueController {

    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private ComboBox<String> employeeCombo;
    @FXML private ComboBox<String> groupingCombo;
    @FXML private Button applyBtn;

    @FXML private Label totalOrdersLbl;
    @FXML private Label totalRevenueLbl;
    @FXML private Label avgOrderLbl;
    @FXML private Label totalDiscountLbl;

    @FXML private LineChart<String, Number> revenueLineChart;
    @FXML private Label revenueEmptyLbl;
    @FXML private BarChart<String, Number> ordersBarChart;
    @FXML private NumberAxis ordersYAxis;
    @FXML private Label ordersEmptyLbl;

    @FXML private TableView<ReportsDAO.SalesRevenuePeriodStat> salesTable;
    @FXML private TableColumn<ReportsDAO.SalesRevenuePeriodStat, String> periodCol;
    @FXML private TableColumn<ReportsDAO.SalesRevenuePeriodStat, Number> ordersCol;
    @FXML private TableColumn<ReportsDAO.SalesRevenuePeriodStat, String> subtotalCol;
    @FXML private TableColumn<ReportsDAO.SalesRevenuePeriodStat, String> discountCol;
    @FXML private TableColumn<ReportsDAO.SalesRevenuePeriodStat, String> revenueCol;

    @FXML private BarChart<String, Number> shiftBarChart;
    @FXML private Label shiftEmptyLbl;
    @FXML private TableView<ReportsDAO.ShiftRevenueStat> shiftTable;
    @FXML private TableColumn<ReportsDAO.ShiftRevenueStat, String> shiftDateCol;
    @FXML private TableColumn<ReportsDAO.ShiftRevenueStat, String> shiftShiftCol;
    @FXML private TableColumn<ReportsDAO.ShiftRevenueStat, String> shiftTimeCol;
    @FXML private TableColumn<ReportsDAO.ShiftRevenueStat, String> shiftStaffCol;
    @FXML private TableColumn<ReportsDAO.ShiftRevenueStat, Number> shiftOrdersCol;
    @FXML private TableColumn<ReportsDAO.ShiftRevenueStat, String> shiftSubtotalCol;
    @FXML private TableColumn<ReportsDAO.ShiftRevenueStat, String> shiftDiscountCol;
    @FXML private TableColumn<ReportsDAO.ShiftRevenueStat, String> shiftRevenueCol;

    private final ReportsService reportsService = new ReportsService();
    private final ScheduleService scheduleService = new ScheduleService();
    private final Map<String, Integer> employeeIdsByLabel = new HashMap<>();
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    @FXML
    public void initialize() {
        applyBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.FILTER, 15, "#FFFFFF"));
        applyBtn.setGraphicTextGap(6);

        fromDatePicker.setValue(LocalDate.now().minusMonths(3));
        toDatePicker.setValue(LocalDate.now());
        loadEmployees();
        groupingCombo.setItems(FXCollections.observableArrayList("Daily", "Weekly", "Monthly", "Yearly"));
        groupingCombo.setValue("Monthly");

        ordersYAxis.setTickLabelFormatter(new StringConverter<>() {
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

        periodCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().periodLabel()));
        ordersCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().orderCount()));
        subtotalCol.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().subtotal())));
        discountCol.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().discountAmount())));
        revenueCol.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().totalRevenue())));

        shiftDateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().workDate()));
        shiftShiftCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().shiftName()));
        shiftTimeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().shiftTime()));
        shiftStaffCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().staffName()));
        shiftSubtotalCol.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().subtotal())));
        shiftDiscountCol.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().discountAmount())));
        shiftRevenueCol.setCellValueFactory(c -> new SimpleStringProperty(formatVnd(c.getValue().totalRevenue())));
        shiftOrdersCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().orderCount()));

        handleApplyFilter();
    }

    private void loadEmployees() {
        employeeIdsByLabel.clear();
        employeeCombo.getItems().setAll("All Employees");
        employeeCombo.setValue("All Employees");
        try {
            scheduleService.employees().forEach(employee -> {
                String label = employee.code() + " - " + employee.name();
                employeeIdsByLabel.put(label, employee.id());
                employeeCombo.getItems().add(label);
            });
        } catch (Exception e) {
            new Alert(Alert.AlertType.WARNING, "Unable to load staff filter: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    @FXML
    private void handleApplyFilter() {
        LocalDate from = fromDatePicker.getValue();
        LocalDate to = toDatePicker.getValue();
        String grouping = groupingCombo.getValue() != null ? groupingCombo.getValue() : "Monthly";
        Integer staffId = employeeIdsByLabel.get(employeeCombo.getValue());

        try {
            ReportsService.SalesRevenueReportResult result = reportsService.getSalesAndRevenueOverTime(from, to, grouping, staffId);
            ReportsDAO.SalesRevenueSummary s = result.summary();
            totalOrdersLbl.setText(String.valueOf(s.totalOrders()));
            totalRevenueLbl.setText(formatVnd(s.totalRevenue()));
            avgOrderLbl.setText(formatVnd(s.avgOrderValue()));
            totalDiscountLbl.setText(formatVnd(s.totalDiscount()));

            showShiftStats(result.shifts());

            var periods = result.periods();
            salesTable.setItems(FXCollections.observableArrayList(periods));

            boolean hasData = !periods.isEmpty();
            revenueLineChart.setVisible(hasData);
            revenueLineChart.setManaged(hasData);
            revenueEmptyLbl.setVisible(!hasData);
            revenueEmptyLbl.setManaged(!hasData);

            ordersBarChart.setVisible(hasData);
            ordersBarChart.setManaged(hasData);
            ordersEmptyLbl.setVisible(!hasData);
            ordersEmptyLbl.setManaged(!hasData);

            revenueLineChart.getData().clear();
            ordersBarChart.getData().clear();
            if (hasData) {
                XYChart.Series<String, Number> revSeries = new XYChart.Series<>();
                XYChart.Series<String, Number> ordSeries = new XYChart.Series<>();
                for (ReportsDAO.SalesRevenuePeriodStat p : periods) {
                    revSeries.getData().add(new XYChart.Data<>(p.periodLabel(), p.totalRevenue()));
                    ordSeries.getData().add(new XYChart.Data<>(p.periodLabel(), p.orderCount()));
                }
                revenueLineChart.getData().setAll(revSeries);
                com.pharmio.util.ChartLabelHelper.attachInlineLineLabels(revSeries);
                ordersBarChart.getData().setAll(ordSeries);
                com.pharmio.util.ChartLabelHelper.attachBarLabels(ordSeries);
                com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(ordSeries);

                for (XYChart.Data<String, Number> d : revSeries.getData()) {
                    if (d.getNode() != null) {
                        Tooltip.install(d.getNode(), new Tooltip(d.getXValue() + ": " + formatVnd(d.getYValue().doubleValue())));
                    }
                }
                for (XYChart.Data<String, Number> d : ordSeries.getData()) {
                    if (d.getNode() != null) {
                        Tooltip.install(d.getNode(), new Tooltip(d.getXValue() + ": " + d.getYValue().intValue() + " order(s)"));
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            Alert warn = new Alert(Alert.AlertType.WARNING, e.getMessage(), ButtonType.OK);
            warn.setHeaderText("Invalid Date Range");
            warn.showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Failed to load sales & revenue report: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    @FXML
    private void handleClearFilter() {
        fromDatePicker.setValue(LocalDate.now().minusMonths(3));
        toDatePicker.setValue(LocalDate.now());
        employeeCombo.setValue("All Employees");
        groupingCombo.setValue("Monthly");
        handleApplyFilter();
    }

    private void showShiftStats(List<ReportsDAO.ShiftRevenueStat> shifts) {
        shiftTable.setItems(FXCollections.observableArrayList(shifts));

        boolean hasData = !shifts.isEmpty();
        shiftBarChart.setVisible(hasData);
        shiftBarChart.setManaged(hasData);
        shiftEmptyLbl.setVisible(!hasData);
        shiftEmptyLbl.setManaged(!hasData);

        // Total revenue per shift, ordered by shift start time
        Map<String, Double> totals = new TreeMap<>();
        for (ReportsDAO.ShiftRevenueStat s : shifts) {
            totals.merge(s.shiftTime() + "|" + s.shiftName(), s.totalRevenue(), Double::sum);
        }
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        totals.forEach((key, revenue) ->
                series.getData().add(new XYChart.Data<>(key.substring(key.indexOf('|') + 1), revenue)));
        shiftBarChart.getData().setAll(List.of(series));
        com.pharmio.util.ChartLabelHelper.attachInlineBarLabels(series);

        for (XYChart.Data<String, Number> d : series.getData()) {
            if (d.getNode() != null) {
                Tooltip.install(d.getNode(), new Tooltip(d.getXValue() + ": " + formatVnd(d.getYValue().doubleValue())));
            }
        }
    }

    private String formatVnd(double amount) {
        return currencyFormat.format((long) amount) + " đ";
    }
}
