package com.pharmio.controller;

import com.pharmio.model.UserSession;
import com.pharmio.util.LucideIcon;
import com.pharmio.util.SceneNavigator;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Controller for the Main Application Layout (Sidebar, Top Bar, and Content
 * Area).
 */
public class MainLayoutController {

    @FXML
    private Label pageTitleLabel;
    @FXML
    private Label userNameLabel;
    @FXML
    private Label userRoleLabel;
    @FXML
    private StackPane contentArea;
    @FXML
    private VBox sidebar;
    @FXML
    private Button toggleSidebarBtn;

    @FXML
    private Button navDashboard;
    @FXML
    private Button navUsers;
    @FXML
    private Button navEmployees;
    @FXML
    private Button navMedicines;
    @FXML
    private Button navSupplements;
    @FXML
    private Button navCategories;
    @FXML
    private Button navSuppliers;
    @FXML
    private Button navBatchImports;
    @FXML
    private Button navStockAlerts;
    @FXML
    private Button navStocktaking;
    @FXML
    private Button navCustomers;
    @FXML
    private Button navPromotions;
    @FXML
    private Button navSchedules;
    @FXML
    private Button navAttendance;

    @FXML
    private Button navReportsToggle;
    @FXML
    private VBox reportsSubMenu;
    @FXML
    private Button navReportCategory;
    @FXML
    private Button navReportSupplier;
    @FXML
    private Button navReportCustomers;
    @FXML
    private Button navReportSalesRevenue;
    @FXML
    private Button navWhImportStock;
    @FXML
    private Button navWhBatchExpiry;
    @FXML
    private Button navWhStocktake;
    @FXML
    private Button navWhRestock;

    @FXML
    private Button logoutBtn;

    private List<Button> navButtons;
    private List<Button> subNavButtons;
    private boolean sidebarHidden;

    @FXML
    public void initialize() {
        navButtons = List.of(navDashboard, navUsers, navEmployees, navMedicines, navSupplements, navCategories, navSuppliers,
                navBatchImports, navStockAlerts, navStocktaking, navCustomers, navPromotions,
                navSchedules, navAttendance, navReportsToggle);
        subNavButtons = List.of(navReportCategory, navReportSupplier, navReportCustomers, navReportSalesRevenue,
                navWhImportStock, navWhBatchExpiry, navWhStocktake, navWhRestock);

        UserSession session = UserSession.getInstance();
        String role = "Admin";
        if (session != null) {
            userNameLabel.setText(session.getFullName());
            role = session.getRole();
            userRoleLabel.setText(role);
        }

        if (logoutBtn != null) {
            logoutBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.LOG_OUT, 18, "#EF4444"));
            logoutBtn.setGraphicTextGap(8);
        }

        applyRolePermissions(role);
        com.pharmio.util.AttendanceNav.install(role, navDashboard, navReportsToggle, reportsSubMenu,
                pageTitleLabel, contentArea, title -> setActiveNav(null, title));
    }

    private void applyRolePermissions(String role) {
        boolean isAdmin = "Admin".equalsIgnoreCase(role);
        boolean isManager = "Manager".equalsIgnoreCase(role);
        boolean isPharmacist = "Pharmacist".equalsIgnoreCase(role);
        boolean isWarehouse = "WarehouseStaff".equalsIgnoreCase(role) || "Warehouse Staff".equalsIgnoreCase(role);

        setNavVisible(navDashboard, isAdmin || isManager);
        boolean showAdminReports = isAdmin || isManager;
        setNavVisible(navReportsToggle, showAdminReports || isWarehouse);
        setNavVisible(navReportCategory, showAdminReports);
        setNavVisible(navReportSupplier, showAdminReports);
        setNavVisible(navReportCustomers, showAdminReports);
        setNavVisible(navReportSalesRevenue, showAdminReports);
        setNavVisible(navWhImportStock, isWarehouse);
        setNavVisible(navWhBatchExpiry, isWarehouse);
        setNavVisible(navWhStocktake, isWarehouse);
        setNavVisible(navWhRestock, isWarehouse);
        setNavVisible(navUsers, isAdmin);
        setNavVisible(navEmployees, isAdmin);
        setNavVisible(navMedicines, isAdmin || isPharmacist);
        setNavVisible(navSupplements, isAdmin || isPharmacist);
        setNavVisible(navCategories, isAdmin);
        setNavVisible(navSuppliers, isAdmin || isWarehouse);
        setNavVisible(navBatchImports, isWarehouse);
        setNavVisible(navStockAlerts, isWarehouse);
        setNavVisible(navStocktaking, isWarehouse);
        setNavVisible(navCustomers, isAdmin || isPharmacist);
        setNavVisible(navPromotions, isAdmin || isManager);
        setNavVisible(navSchedules, isManager);
        setNavVisible(navAttendance, isManager);

        if (isAdmin || isManager) {
            showDashboard();
        } else if (isPharmacist) {
            showMedicines();
        } else if (isWarehouse) {
            showBatchImports();
        } else {
            showDashboard();
        }
    }

    private void setNavVisible(Button btn, boolean visible) {
        if (btn != null) {
            btn.setVisible(visible);
            btn.setManaged(visible);
        }
    }

    @FXML
    private void toggleSidebar() {
        sidebarHidden = !sidebarHidden;
        sidebar.setVisible(!sidebarHidden);
        sidebar.setManaged(!sidebarHidden);
        toggleSidebarBtn.setText(sidebarHidden ? "☰" : "×");
        toggleSidebarBtn.setAccessibleText(sidebarHidden ? "Show navigation" : "Hide navigation");
    }

    @FXML
    private void showDashboard() {
        setActiveNav(navDashboard, "Dashboard");
        try {
            String fxmlPath = "/fxml/dashboard.fxml";
            if (com.pharmio.util.DevHotReloader.isDevMode()) {
                com.pharmio.util.DevHotReloader.registerSubView(fxmlPath, this::showDashboard);
            }
            java.net.URL url = SceneNavigator.resolveResource(fxmlPath);
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(url);
            javafx.scene.Node view = loader.load();
            DashboardController ctrl = loader.getController();
            ctrl.setOnNavigateToAlerts(this::showStockAlerts);
            contentArea.getChildren().setAll(view);
        } catch (java.io.IOException e) {
            showPlaceholder("Error Loading View", "Could not load /fxml/dashboard.fxml: " + e.getMessage());
        }
    }

    @FXML
    private void toggleReportsMenu() {
        boolean show = !reportsSubMenu.isVisible();
        reportsSubMenu.setVisible(show);
        reportsSubMenu.setManaged(show);
        navReportsToggle.setText(show ? "Statistics & Reports  ▴" : "Statistics & Reports  ▾");
    }

    @FXML
    private void showProductsByCategory() {
        setActiveSubNav(navReportCategory, "Products by Category");
        loadView("/fxml/report_products_by_category.fxml");
    }

    @FXML
    private void showProductsBySupplier() {
        setActiveSubNav(navReportSupplier, "Products by Supplier");
        loadView("/fxml/report_products_by_supplier.fxml");
    }

    @FXML
    private void showNewCustomersOverTime() {
        setActiveSubNav(navReportCustomers, "New Customers Over Time");
        loadView("/fxml/report_new_customers.fxml");
    }

    @FXML
    private void showSalesAndRevenue() {
        setActiveSubNav(navReportSalesRevenue, "Orders & Revenue");
        loadView("/fxml/report_sales_revenue.fxml");
    }

    @FXML
    private void showImportStockReport() {
        setActiveSubNav(navWhImportStock, "Import & Stock");
        loadView("/fxml/report_import_stock.fxml");
    }

    @FXML
    private void showBatchExpiryReport() {
        setActiveSubNav(navWhBatchExpiry, "Batches & Expiry");
        loadView("/fxml/report_batch_expiry.fxml");
    }

    @FXML
    private void showStocktakeReport() {
        setActiveSubNav(navWhStocktake, "Adjustments & Stocktake");
        loadView("/fxml/report_stocktake_history.fxml");
    }

    @FXML
    private void showRestockReport() {
        setActiveSubNav(navWhRestock, "Restock Needed");
        loadView("/fxml/report_restock.fxml");
    }

    @FXML
    private void showUsers() {
        setActiveNav(navUsers, "User Account Management");
        loadView("/fxml/user_management.fxml");
    }

    @FXML
    private void showEmployees() {
        setActiveNav(navEmployees, "Employees Management");
        loadView("/fxml/employee_management.fxml");
    }

    @FXML
    private void showMedicines() {
        setActiveNav(navMedicines, "Medicine Management");
        loadView("/fxml/medicine_management.fxml");
    }

    @FXML
    private void showSupplements() {
        setActiveNav(navSupplements, "Dietary Supplement Management");
        loadView("/fxml/supplement_management.fxml");
    }

    @FXML
    private void showCategories() {
        setActiveNav(navCategories, "Medicine Category Management");
        loadView("/fxml/category_management.fxml");
    }

    @FXML
    private void showSuppliers() {
        setActiveNav(navSuppliers, "Supplier Management");
        loadView("/fxml/supplier_management.fxml");
    }

    @FXML
    private void showBatchImports() {
        setActiveNav(navBatchImports, "Import Medicines by Batch");
        loadView("/fxml/batch_import.fxml");
    }

    @FXML
    private void showStockAlerts() {
        setActiveNav(navStockAlerts, "Stock & Expiration Alerts");
        try {
            String fxmlPath = "/fxml/batch_import.fxml";
            if (com.pharmio.util.DevHotReloader.isDevMode()) {
                com.pharmio.util.DevHotReloader.registerSubView(fxmlPath, this::showStockAlerts);
            }
            java.net.URL url = SceneNavigator.resolveResource(fxmlPath);
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(url);
            javafx.scene.Node view = loader.load();
            BatchImportController ctrl = loader.getController();
            ctrl.selectAlertsTab();
            contentArea.getChildren().setAll(view);
        } catch (java.io.IOException e) {
            showPlaceholder("Error Loading View", "Could not load /fxml/batch_import.fxml: " + e.getMessage());
        }
    }

    @FXML
    private void showStocktaking() {
        setActiveNav(navStocktaking, "Perform Stocktaking");
        loadView("/fxml/stocktaking.fxml");
    }

    @FXML
    private void showCustomers() {
        setActiveNav(navCustomers, "Customer Information Management");
        loadView("/fxml/customer_management.fxml");
    }

    @FXML
    private void showPromotions() {
        setActiveNav(navPromotions, "Manage Promotional Campaigns");
        loadView("/fxml/promotion_management.fxml");
    }

    @FXML
    private void showSchedules() {
        setActiveNav(navSchedules, "Work Schedule Management");
        loadView("/fxml/schedule_management.fxml");
    }

    @FXML
    private void showAttendance() {
        setActiveNav(navAttendance, "Attendance Monitoring");
        loadView("/fxml/attendance_monitoring.fxml");
    }

    private void loadView(String fxmlPath) {
        try {
            if (com.pharmio.util.DevHotReloader.isDevMode()) {
                com.pharmio.util.DevHotReloader.registerSubView(fxmlPath, () -> loadView(fxmlPath));
            }
            java.net.URL url = SceneNavigator.resolveResource(fxmlPath);
            javafx.scene.Node view = javafx.fxml.FXMLLoader.load(url);
            contentArea.getChildren().setAll(view);
        } catch (java.io.IOException e) {
            showPlaceholder("Error Loading View", "Could not load " + fxmlPath + ": " + e.getMessage());
        }
    }

    @FXML
    private void handleLogout() {
        UserSession.clear();
        SceneNavigator.navigatePreservingWindow("/fxml/login.fxml", "Pharmio - Sign In");
    }

    private void setActiveNav(Button activeBtn, String pageTitle) {
        pageTitleLabel.setText(pageTitle);
        for (Button btn : navButtons) {
            if (btn == null)
                continue;
            boolean isActive = btn == activeBtn;
            btn.getStyleClass().removeAll("nav-button", "nav-button-active");
            btn.getStyleClass().add(isActive ? "nav-button-active" : "nav-button");
            btn.setGraphic(LucideIcon.create(getIconForNav(btn), 18, isActive ? "#1E40AF" : "#DBEAFE"));
            btn.setGraphicTextGap(10);
        }
        for (Button sub : subNavButtons) {
            if (sub == null)
                continue;
            sub.getStyleClass().removeAll("nav-sub-button", "nav-sub-button-active");
            sub.getStyleClass().add("nav-sub-button");
        }
    }

    private void setActiveSubNav(Button activeSubBtn, String pageTitle) {
        setActiveNav(null, pageTitle);
        for (Button sub : subNavButtons) {
            if (sub == null)
                continue;
            boolean isActive = sub == activeSubBtn;
            sub.getStyleClass().removeAll("nav-sub-button", "nav-sub-button-active");
            sub.getStyleClass().add(isActive ? "nav-sub-button-active" : "nav-sub-button");
        }
    }

    private LucideIcon.Icon getIconForNav(Button btn) {
        if (btn == navDashboard)
            return LucideIcon.Icon.LAYOUT_DASHBOARD;
        if (btn == navUsers)
            return LucideIcon.Icon.USERS;
        if (btn == navEmployees)
            return LucideIcon.Icon.USER_CHECK;
        if (btn == navMedicines)
            return LucideIcon.Icon.PILL;
        if (btn == navSupplements)
            return LucideIcon.Icon.LEAF;
        if (btn == navCategories)
            return LucideIcon.Icon.GRID;
        if (btn == navSuppliers)
            return LucideIcon.Icon.TRUCK;
        if (btn == navBatchImports)
            return LucideIcon.Icon.DATABASE;
        if (btn == navStockAlerts)
            return LucideIcon.Icon.FILTER;
        if (btn == navStocktaking)
            return LucideIcon.Icon.CHECK_CIRCLE;
        if (btn == navReportsToggle)
            return LucideIcon.Icon.BAR_CHART;
        if (btn == navPromotions)
            return LucideIcon.Icon.TAG;
        if (btn == navSchedules)
            return LucideIcon.Icon.CLOCK;
        if (btn == navAttendance)
            return LucideIcon.Icon.CLIPBOARD_CHECK;
        return LucideIcon.Icon.USER_ROUND_CHECK;
    }

    private void showPlaceholder(String title, String description) {
        VBox card = new VBox(12);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(40));
        card.setMaxWidth(640);
        card.setMaxHeight(260);

        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("section-title");

        Label descLbl = new Label(description);
        descLbl.getStyleClass().add("text-secondary");
        descLbl.setWrapText(true);
        descLbl.setStyle("-fx-text-alignment: center;");

        card.getChildren().addAll(titleLbl, descLbl);
        contentArea.getChildren().setAll(card);
    }
}
