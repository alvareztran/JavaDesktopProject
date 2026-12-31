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
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Controller for Sales & Order Reports with inline numeric data labels, totals, and tooltips on all charts.
 */
public class SalesReportController {

    private final SalesReportDAO reportDAO = new SalesReportDAO();
    private final DecimalFormat axisNumFormat = new DecimalFormat("#,##0", new DecimalFormatSymbols(Locale.US));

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

    @FXML private Label revenueChartTotalLbl;
    @FXML private Label ordersChartTotalLbl;
    @FXML private Label paymentChartTotalLbl;

    @FXML private BarChart<String, Number> revenueBarChart;
    @FXML private NumberAxis revenueYAxis;
    @FXML private LineChart<String, Number> ordersLineChart;
    @FXML private NumberAxis ordersYAxis;
    @FXML private PieChart paymentPieChart;
    @FXML private VBox paymentLegendBox;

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
                "All Payment Methods", "Cash", "QR Transfer", "Bank Card"
        ));
        paymentFilter.setValue("All Payment Methods");

        setupAxes();
        setupIcons();
        setupTables();
        loadReportData();
    }

    private void setupAxes() {
        revenueYAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                return value == null ? "" : axisNumFormat.format(value.longValue());
            }

            @Override
            public Number fromString(String s) {
                return Long.parseLong(s.replace(",", ""));
            }
        });

        ordersYAxis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                if (value == null) return "";
                double v = value.doubleValue();
                return v == Math.floor(v) ? String.valueOf((int) v) : "";
            }

            @Override
            public Number fromString(String s) {
                return Integer.parseInt(s);
            }
        });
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
        if (fromDatePicker.getValue() != null && toDatePicker.getValue() != null
                && fromDatePicker.getValue().isAfter(toDatePicker.getValue())) {
            Alert warn = new Alert(Alert.AlertType.WARNING,
                    "'From' date must be earlier than or equal to 'To' date.", ButtonType.OK);
            warn.setTitle("Invalid Date Range");
            warn.setHeaderText(null);
            warn.showAndWait();
            return;
        }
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

            // Chart header summary badges
            revenueChartTotalLbl.setText("Total: " + SalesFormatUtil.formatVnd(report.getNetRevenue()));
            ordersChartTotalLbl.setText("Total: " + report.getTotalOrders() + " order(s)");
            BigDecimal paymentTotal = report.getRevenueByPaymentMethod().values().stream()
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            paymentChartTotalLbl.setText("Total: " + SalesFormatUtil.formatVnd(paymentTotal));

            // Configure Y-axis headroom so inline value labels above bars/points never clip
            List<DailyStat> stats = report.getDailyStats();
            configureRevenueYAxis(stats);
            configureOrdersYAxis(stats);

            // Revenue BarChart & Orders LineChart with inline labels + hover tooltips
            XYChart.Series<String, Number> revSeries = new XYChart.Series<>();
            revSeries.setName("Net Revenue");
            XYChart.Series<String, Number> ordSeries = new XYChart.Series<>();
            ordSeries.setName("Orders");

            for (DailyStat stat : stats) {
                XYChart.Data<String, Number> revPoint = new XYChart.Data<>(stat.dateLabel(), stat.netRevenue());
                revPoint.nodeProperty().addListener((obs, oldNode, newNode) -> {
                    if (newNode != null) {
                        attachBarValueLabel(newNode, SalesFormatUtil.formatVnd(stat.netRevenue()));
                        Tooltip.install(newNode, new Tooltip(
                                "Date: " + stat.dateLabel() + "\n"
                                        + "Net Revenue: " + SalesFormatUtil.formatVnd(stat.netRevenue()) + "\n"
                                        + "Gross Revenue: " + SalesFormatUtil.formatVnd(stat.grossRevenue()) + "\n"
                                        + "Refunds: " + SalesFormatUtil.formatVnd(stat.refundAmount()) + "\n"
                                        + "Orders: " + stat.orderCount()
                        ));
                    }
                });
                revSeries.getData().add(revPoint);

                XYChart.Data<String, Number> ordPoint = new XYChart.Data<>(stat.dateLabel(), stat.orderCount());
                ordPoint.nodeProperty().addListener((obs, oldNode, newNode) -> {
                    if (newNode != null) {
                        String ordLabel = stat.orderCount() == 1 ? "1 order" : stat.orderCount() + " orders";
                        attachLinePointLabel(newNode, ordLabel);
                        Tooltip.install(newNode, new Tooltip(
                                "Date: " + stat.dateLabel() + "\n"
                                        + "Orders: " + stat.orderCount() + "\n"
                                        + "Net Revenue: " + SalesFormatUtil.formatVnd(stat.netRevenue())
                        ));
                    }
                });
                ordSeries.getData().add(ordPoint);
            }
            revenueBarChart.getData().setAll(revSeries);
            ordersLineChart.getData().setAll(ordSeries);

            // Payment method PieChart + crisp custom legend with exact VND amounts and percentages
            var pieData = FXCollections.<PieChart.Data>observableArrayList();
            paymentLegendBox.getChildren().clear();
            String[] sliceColors = {"#2563EB", "#22A06B", "#F59E0B", "#8B5CF6", "#EF4444"};
            double totalPayVal = paymentTotal.doubleValue();
            int colorIdx = 0;
            for (var entry : report.getRevenueByPaymentMethod().entrySet()) {
                String method = entry.getKey();
                BigDecimal rev = entry.getValue();
                double revVal = rev.doubleValue();
                double pct = totalPayVal > 0 ? (revVal * 100.0 / totalPayVal) : 0.0;
                String methodLabel = SalesFormatUtil.paymentMethodLabel(method);
                String sliceColor = sliceColors[colorIdx % sliceColors.length];
                colorIdx++;

                PieChart.Data slice = new PieChart.Data(methodLabel, revVal);
                slice.nodeProperty().addListener((obs, oldNode, newNode) -> {
                    if (newNode != null) {
                        newNode.setStyle("-fx-pie-color: " + sliceColor + ";");
                        Tooltip.install(newNode, new Tooltip(
                                methodLabel + "\n"
                                        + "Revenue: " + SalesFormatUtil.formatVnd(rev) + "\n"
                                        + String.format(Locale.US, "Share: %.1f%%", pct)
                        ));
                    }
                });
                pieData.add(slice);

                HBox legendRow = new HBox(8);
                legendRow.setAlignment(Pos.CENTER_LEFT);
                Circle dot = new Circle(5, Color.web(sliceColor));
                Label nameLbl = new Label(methodLabel);
                nameLbl.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #334155;");
                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);
                Label valLbl = new Label(String.format(Locale.US, "%s  (%.1f%%)", SalesFormatUtil.formatVnd(rev), pct));
                valLbl.setStyle("-fx-font-size: 12.5px; -fx-font-weight: bold; -fx-text-fill: #1E3A8A;");
                legendRow.getChildren().addAll(dot, nameLbl, sp, valLbl);
                paymentLegendBox.getChildren().add(legendRow);
            }
            if (pieData.isEmpty()) {
                Label emptyLbl = new Label("No payment data in selected period.");
                emptyLbl.getStyleClass().add("text-secondary");
                paymentLegendBox.getChildren().add(emptyLbl);
            }
            paymentPieChart.setData(pieData);

            // Tables
            topProductsTable.setItems(FXCollections.observableArrayList(report.getTopProducts()));
            dailyTable.setItems(FXCollections.observableArrayList(stats));
        } catch (SQLException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Report Load Error");
            alert.setHeaderText(null);
            alert.setContentText("Failed to load revenue & order statistics:\n" + e.getMessage());
            alert.showAndWait();
        }
    }

    private void configureRevenueYAxis(List<DailyStat> stats) {
        double max = stats.stream().mapToDouble(s -> s.netRevenue().doubleValue()).max().orElse(0);
        double min = stats.stream().mapToDouble(s -> s.netRevenue().doubleValue()).min().orElse(0);
        if (max <= 0 && min >= 0) {
            revenueYAxis.setAutoRanging(true);
            return;
        }
        double upper = niceUpperBound(Math.max(max, 10000) * 1.25);
        double lower = min < 0 ? -niceUpperBound(Math.abs(min) * 1.2) : 0;
        revenueYAxis.setAutoRanging(false);
        revenueYAxis.setLowerBound(lower);
        revenueYAxis.setUpperBound(upper);
        revenueYAxis.setTickUnit(Math.max(1, (upper - lower) / 5.0));
    }

    private void configureOrdersYAxis(List<DailyStat> stats) {
        int maxOrders = stats.stream().mapToInt(DailyStat::orderCount).max().orElse(0);
        if (maxOrders <= 0) {
            ordersYAxis.setAutoRanging(true);
            return;
        }
        int upper = Math.max(4, (int) Math.ceil(maxOrders * 1.35));
        int tickUnit = Math.max(1, (int) Math.ceil(upper / 5.0));
        ordersYAxis.setAutoRanging(false);
        ordersYAxis.setLowerBound(0);
        ordersYAxis.setUpperBound(tickUnit * 5);
        ordersYAxis.setTickUnit(tickUnit);
    }

    private double niceUpperBound(double rawMax) {
        if (rawMax <= 0) return 10000;
        double exp = Math.pow(10, Math.floor(Math.log10(rawMax)));
        double frac = rawMax / exp;
        double niceFrac;
        if (frac <= 1.5) niceFrac = 1.5;
        else if (frac <= 2.0) niceFrac = 2.0;
        else if (frac <= 2.5) niceFrac = 2.5;
        else if (frac <= 5.0) niceFrac = 5.0;
        else niceFrac = 10.0;
        return niceFrac * exp;
    }

    private void attachBarValueLabel(Node barNode, String text) {
        if (!(barNode instanceof StackPane bar)) return;
        Label lbl = new Label(text);
        lbl.setMouseTransparent(true);
        lbl.setStyle(
                "-fx-font-size: 11px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #1E3A8A;"
                        + "-fx-background-color: rgba(255, 255, 255, 0.92);"
                        + "-fx-border-color: #BFDBFE;"
                        + "-fx-border-radius: 4;"
                        + "-fx-background-radius: 4;"
                        + "-fx-padding: 1 5 1 5;"
        );
        Group holder = new Group(lbl);
        holder.setManaged(false);
        bar.getChildren().add(holder);

        Runnable position = () -> {
            lbl.applyCss();
            lbl.autosize();
            double bw = bar.getBoundsInLocal().getWidth();
            double lw = lbl.getWidth();
            double lh = lbl.getHeight();
            holder.setLayoutX((bw - lw) / 2.0);
            holder.setLayoutY(-lh - 4);
        };
        bar.boundsInLocalProperty().addListener((obs, o, n) -> position.run());
        position.run();
    }

    private void attachLinePointLabel(Node pointNode, String text) {
        if (!(pointNode instanceof StackPane point)) return;
        Label lbl = new Label(text);
        lbl.setMouseTransparent(true);
        lbl.setStyle(
                "-fx-font-size: 10.5px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-text-fill: #0F172A;"
                        + "-fx-background-color: rgba(255, 255, 255, 0.94);"
                        + "-fx-border-color: #CBD5E1;"
                        + "-fx-border-radius: 4;"
                        + "-fx-background-radius: 4;"
                        + "-fx-padding: 1 5 1 5;"
        );
        Group holder = new Group(lbl);
        holder.setManaged(false);
        point.getChildren().add(holder);

        Runnable position = () -> {
            lbl.applyCss();
            lbl.autosize();
            double pw = point.getBoundsInLocal().getWidth();
            double lw = lbl.getWidth();
            double lh = lbl.getHeight();
            holder.setLayoutX((pw - lw) / 2.0);
            holder.setLayoutY(-lh - 6);
        };
        point.boundsInLocalProperty().addListener((obs, o, n) -> position.run());
        position.run();
    }

    private String mapPaymentFilter() {
        String val = paymentFilter.getValue();
        if (val == null) return "ALL";
        return switch (val) {
            case "Cash" -> "Cash";
            case "QR Transfer" -> "QRTransfer";
            case "Bank Card" -> "Card";
            default -> "ALL";
        };
    }
}
