package com.pharmio.service;

import com.pharmio.dao.DashboardDAO;

import java.sql.SQLException;
import java.util.List;

/**
 * Service layer for the operational overview Dashboard.
 */
public class DashboardService {

    private final DashboardDAO dashboardDAO = new DashboardDAO();

    public record DashboardSummary(
            int totalMedicines,
            int totalSupplements,
            int totalCustomers,
            int todayInvoices,
            double todayRevenue,
            int lowStockProducts,
            List<DashboardDAO.DailyOverview> last7Days,
            List<DashboardDAO.InventoryAlert> alerts,
            List<DashboardDAO.RecentActivity> recentActivities
    ) {}

    public DashboardSummary loadOperationalOverview() throws SQLException {
        return new DashboardSummary(
                dashboardDAO.countTable("Medicine"),
                dashboardDAO.countTable("DietarySupplement"),
                dashboardDAO.countTable("Customer"),
                dashboardDAO.getTodayInvoiceCount(),
                dashboardDAO.getTodayRevenue(),
                dashboardDAO.getLowStockProductCount(),
                dashboardDAO.getLast7DaysOverview(),
                dashboardDAO.getInventoryAlerts(),
                dashboardDAO.getRecentActivities()
        );
    }
}
