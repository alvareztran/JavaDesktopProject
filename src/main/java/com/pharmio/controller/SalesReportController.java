package com.pharmio.controller;

import com.pharmio.dao.SalesReportDAO;
import com.pharmio.model.sales.SalesReportSummary;
import com.pharmio.model.sales.SalesReportSummary.DailyStat;
import com.pharmio.model.sales.SalesReportSummary.TopProductStat;
import com.pharmio.util.LucideIcon;
import com.pharmio.util.PharmacistIcons;
import com.pharmio.util.SalesFormatUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for Revenue & Order Statistics Report (Báo cáo & Thống kê Doanh thu, Đơn hàng).
 */
public class SalesReportController {

    private final SalesReportDAO reportDAO = new SalesReportDAO();

    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private ComboBox<String> paymentFilter;
    @FXML private Button applyFilterBtn;
    @FXML private Label liveBadgeLbl;

    @FXML private Button chipToday;
    @FXML private Button chip7Days;
    @FXML private Button chip30Days;
    @FXML private Button chipThisMonth;

    @FXML private StackPane iconNetRev;
    @FXML private StackPane iconGrossRev;
    @FXML private StackPane iconRefund;
    @FXML private StackPane iconOrders;
    @FXML private StackPane iconRxOrders;
    @FXML private StackPane iconAvgOrder;

    @FXML private Label netRevenueLbl;
    @FXML private Label grossRevenueLbl;
    @FXML private Label totalRefundLbl;
    @FXML private Label totalOrdersLbl;
    @FXML private Label rxReturnedLbl;
    @FXML private Label avgOrderLbl;

    @FXML private BarChart<String, Number> revenueBarChart;
    @FXML private LineChart<String, Number> ordersLineChart;
    @FXML private PieChart paymentPieChart;

    @FXML private TableView<TopProductStat> topProductsTable;
    @FXML private TableColumn<TopProductStat, String> topCodeCol;
    @FXML private TableColumn<TopProductStat, String> topNameCol;
    @FXML private TableColumn<TopProductStat, String> topUnitCol;
    @FXML private TableColumn<TopProductStat, Number> topQtyCol;
    @FXML private TableColumn<TopProductStat, String> topRevCol;

    @FXML private TableView<DailyStat> dailyTable;
    @FXML private TableColumn<DailyStat, String> dayDateCol;
    @FXML private TableColumn<DailyStat, Number> dayOrdersCol;
    @FXML private TableColumn<DailyStat, String> dayGrossCol;
    @FXML private TableColumn<DailyStat, String> dayRefundCol;
    @FXML private TableColumn<DailyStat, String> dayNetCol;

    private List<Button> quickChips;

    @FXML
    public void initialize() {
        quickChips = List.of(chipToday, chip7Days, chip30Days, chipThisMonth);

        fromDatePicker.setValue(LocalDate.now().minusDays(30));
        toDatePicker.setValue(LocalDate.now());

        paymentFilter.setItems(FXCollections.observableArrayList(
                "Tất cả PT thanh toán", "Tiền mặt", "Chuyển khoản QR", "Thẻ ngân hàng"
        ));
        paymentFilter.setValue("Tất cả PT thanh toán");

        setupIcons();
        setupTables();
        loadReportData();
    }

    private void setupIcons() {
        applyFilterBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.FILTER, 15, "#FFFFFF"));
        applyFilterBtn.setGraphicTextGap(6);
        liveBadgeLbl.setGraphic(LucideIcon.create(LucideIcon.Icon.DATABASE, 14, "#2563EB"));
        liveBadgeLbl.setGraphicTextGap(6);

        iconNetRev.getChildren().setAll(PharmacistIcons.create(PharmacistIcons.Icon.TRENDING_UP, 26, "#2563EB"));
        iconGrossRev.getChildren().setAll(PharmacistIcons.create(PharmacistIcons.Icon.WALLET, 26, "#15803D"));
        iconRefund.getChildren().setAll(PharmacistIcons.create(PharmacistIcons.Icon.ROTATE_CCW, 26, "#EF4444"));
        iconOrders.getChildren().setAll(PharmacistIcons.create(PharmacistIcons.Icon.RECEIPT, 26, "#2563EB"));
        iconRxOrders.getChildren().setAll(PharmacistIcons.create(PharmacistIcons.Icon.STETHOSCOPE, 26, "#B45309"));
        iconAvgOrder.getChildren().setAll(PharmacistIcons.create(PharmacistIcons.Icon.PERCENT, 26, "#2563EB"));
    }

    private void setupTables() {
        topCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().productCode()));
        topNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().productName()));
        topUnitCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().unit()));
        topQtyCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().quantitySold()));
        topRevCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().revenue())));

        dayDateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().dateLabel()));
        dayOrdersCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().orderCount()));
        dayGrossCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().grossRevenue())));
        dayRefundCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().refundAmount())));
        dayNetCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().netRevenue())));
    }

    @FXML
    private void handleApplyFilter() {
        loadReportData();
    }

    @FXML
    private void handleQuickToday() {
        setQuickRange(chipToday, LocalDate.now(), LocalDate.now());
    }

    @FXML
    private void handleQuick7Days() {
        setQuickRange(chip7Days, LocalDate.now().minusDays(6), LocalDate.now());
    }

    @FXML
    private void handleQuick30Days() {
        setQuickRange(chip30Days, LocalDate.now().minusDays(29), LocalDate.now());
    }

    @FXML
    private void handleQuickThisMonth() {
        LocalDate now = LocalDate.now();
        setQuickRange(chipThisMonth, now.withDayOfMonth(1), now);
    }

    private void setQuickRange(Button activeChip, LocalDate from, LocalDate to) {
        for (Button chip : quickChips) {
            chip.getStyleClass().removeAll("btn-chip", "btn-chip-active");
            chip.getStyleClass().add(chip == activeChip ? "btn-chip-active" : "btn-chip");
        }
        fromDatePicker.setValue(from);
        toDatePicker.setValue(to);
        loadReportData();
    }

    private void loadReportData() {
        try {
            SalesReportSummary report = reportDAO.loadReport(
                    fromDatePicker.getValue(),
                    toDatePicker.getValue(),
                    mapPaymentFilter()
            );

            // KPI cards
            netRevenueLbl.setText(SalesFormatUtil.formatVnd(report.getNetRevenue()));
            grossRevenueLbl.setText(SalesFormatUtil.formatVnd(report.getGrossRevenue()));
            totalRefundLbl.setText(SalesFormatUtil.formatVnd(report.getTotalRefunds()));
            totalOrdersLbl.setText(String.valueOf(report.getTotalOrders()));
            rxReturnedLbl.setText(report.getRxOrders() + " / " + report.getReturnedOrders());
            avgOrderLbl.setText(SalesFormatUtil.formatVnd(report.getAverageOrderValue()));

            // Revenue BarChart
            XYChart.Series<String, Number> revSeries = new XYChart.Series<>();
            revSeries.setName("Doanh thu thuần");
            XYChart.Series<String, Number> ordSeries = new XYChart.Series<>();
            ordSeries.setName("Số đơn hàng");

            for (DailyStat stat : report.getDailyStats()) {
                revSeries.getData().add(new XYChart.Data<>(stat.dateLabel(), stat.netRevenue()));
                ordSeries.getData().add(new XYChart.Data<>(stat.dateLabel(), stat.orderCount()));
            }
            revenueBarChart.getData().setAll(revSeries);
            ordersLineChart.getData().setAll(ordSeries);

            // Payment method PieChart
            var pieData = FXCollections.<PieChart.Data>observableArrayList();
            report.getRevenueByPaymentMethod().forEach((method, rev) -> {
                String label = SalesFormatUtil.paymentMethodLabel(method) + " (" + SalesFormatUtil.formatVnd(rev) + ")";
                pieData.add(new PieChart.Data(label, rev.doubleValue()));
            });
            paymentPieChart.setData(pieData);

            // Tables
            topProductsTable.setItems(FXCollections.observableArrayList(report.getTopProducts()));
            dailyTable.setItems(FXCollections.observableArrayList(report.getDailyStats()));
        } catch (SQLException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Lỗi tải báo cáo");
            alert.setHeaderText(null);
            alert.setContentText("Không thể tải báo cáo doanh thu & đơn hàng:\n" + e.getMessage());
            alert.showAndWait();
        }
    }

    private String mapPaymentFilter() {
        String val = paymentFilter.getValue();
        if (val == null) return "ALL";
        return switch (val) {
            case "Tiền mặt" -> "Cash";
            case "Chuyển khoản QR" -> "QRTransfer";
            case "Thẻ ngân hàng" -> "Card";
            default -> "ALL";
        };
    }
}
