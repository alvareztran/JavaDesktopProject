package com.pharmio.controller;

import com.pharmio.dao.ReportsDAO;
import com.pharmio.service.ReportsService;
import com.pharmio.util.LucideIcon;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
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
import javafx.util.StringConverter;

import java.time.LocalDate;

/**
 * Report 3: New Customers Over Time (Controller -> ReportsService -> ReportsDAO).
 */
public class ReportNewCustomersController {

    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private ComboBox<String> groupingCombo;
    @FXML private Button applyBtn;
    @FXML private Label totalNewCustomersLbl;

    @FXML private LineChart<String, Number> customerLineChart;
    @FXML private NumberAxis countYAxis;
    @FXML private Label emptyChartLbl;

    @FXML private TableView<ReportsDAO.CustomerPeriodStat> customerPeriodTable;
    @FXML private TableColumn<ReportsDAO.CustomerPeriodStat, String> periodCol;
    @FXML private TableColumn<ReportsDAO.CustomerPeriodStat, Number> countCol;

    private final ReportsService reportsService = new ReportsService();

    @FXML
    public void initialize() {
        applyBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.FILTER, 15, "#FFFFFF"));
        applyBtn.setGraphicTextGap(6);

        fromDatePicker.setValue(LocalDate.now().minusMonths(3));
        toDatePicker.setValue(LocalDate.now());
        groupingCombo.setItems(FXCollections.observableArrayList("Daily", "Weekly", "Monthly", "Yearly"));
        groupingCombo.setValue("Monthly");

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

        periodCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().periodLabel()));
        countCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().newCustomers()));

        handleApplyFilter();
    }

    @FXML
    private void handleApplyFilter() {
        LocalDate from = fromDatePicker.getValue();
        LocalDate to = toDatePicker.getValue();
        String grouping = groupingCombo.getValue() != null ? groupingCombo.getValue() : "Monthly";

        try {
            ReportsService.CustomerReportResult result = reportsService.getNewCustomersOverTime(from, to, grouping);
            totalNewCustomersLbl.setText(String.valueOf(result.totalNewCustomers()));
            customerPeriodTable.setItems(FXCollections.observableArrayList(result.periods()));

            boolean hasData = !result.periods().isEmpty();
            customerLineChart.setVisible(hasData);
            customerLineChart.setManaged(hasData);
            emptyChartLbl.setVisible(!hasData);
            emptyChartLbl.setManaged(!hasData);

            if (hasData) {
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                for (ReportsDAO.CustomerPeriodStat p : result.periods()) {
                    series.getData().add(new XYChart.Data<>(p.periodLabel(), p.newCustomers()));
                }
                customerLineChart.getData().setAll(series);
                com.pharmio.util.ChartLabelHelper.attachInlineLineLabels(series);
            }
        } catch (IllegalArgumentException e) {
            Alert warn = new Alert(Alert.AlertType.WARNING, e.getMessage(), ButtonType.OK);
            warn.setHeaderText("Invalid Date Range");
            warn.showAndWait();
        } catch (Exception e) {
            new Alert(Alert.AlertType.ERROR, "Failed to load customer report: " + e.getMessage(), ButtonType.OK).showAndWait();
        }
    }

    @FXML
    private void handleClearFilter() {
        fromDatePicker.setValue(LocalDate.now().minusMonths(3));
        toDatePicker.setValue(LocalDate.now());
        groupingCombo.setValue("Monthly");
        handleApplyFilter();
    }
}
