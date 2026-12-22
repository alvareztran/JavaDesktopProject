package com.pharmio.model.sales;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Aggregated metrics and chart datasets for the Revenue & Orders Report screen.
 */
public class SalesReportSummary {
    public record DailyStat(String dateLabel, int orderCount, BigDecimal grossRevenue, BigDecimal refundAmount, BigDecimal netRevenue) {
    }

    public record TopProductStat(String productCode, String productName, String unit, int quantitySold, BigDecimal revenue) {
    }

    private final BigDecimal grossRevenue;
    private final BigDecimal totalRefunds;
    private final BigDecimal netRevenue;
    private final int totalOrders;
    private final int rxOrders;
    private final int returnedOrders;
    private final BigDecimal averageOrderValue;
    private final List<DailyStat> dailyStats;
    private final Map<String, BigDecimal> revenueByPaymentMethod;
    private final List<TopProductStat> topProducts;

    public SalesReportSummary(
            BigDecimal grossRevenue,
            BigDecimal totalRefunds,
            BigDecimal netRevenue,
            int totalOrders,
            int rxOrders,
            int returnedOrders,
            BigDecimal averageOrderValue,
            List<DailyStat> dailyStats,
            Map<String, BigDecimal> revenueByPaymentMethod,
            List<TopProductStat> topProducts) {
        this.grossRevenue = grossRevenue;
        this.totalRefunds = totalRefunds;
        this.netRevenue = netRevenue;
        this.totalOrders = totalOrders;
        this.rxOrders = rxOrders;
        this.returnedOrders = returnedOrders;
        this.averageOrderValue = averageOrderValue;
        this.dailyStats = dailyStats;
        this.revenueByPaymentMethod = revenueByPaymentMethod;
        this.topProducts = topProducts;
    }

    public BigDecimal getGrossRevenue() {
        return grossRevenue;
    }

    public BigDecimal getTotalRefunds() {
        return totalRefunds;
    }

    public BigDecimal getNetRevenue() {
        return netRevenue;
    }

    public int getTotalOrders() {
        return totalOrders;
    }

    public int getRxOrders() {
        return rxOrders;
    }

    public int getReturnedOrders() {
        return returnedOrders;
    }

    public BigDecimal getAverageOrderValue() {
        return averageOrderValue;
    }

    public List<DailyStat> getDailyStats() {
        return dailyStats;
    }

    public Map<String, BigDecimal> getRevenueByPaymentMethod() {
        return revenueByPaymentMethod;
    }

    public List<TopProductStat> getTopProducts() {
        return topProducts;
    }
}
