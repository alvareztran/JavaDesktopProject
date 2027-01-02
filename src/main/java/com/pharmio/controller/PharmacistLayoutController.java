package com.pharmio.controller;

import com.pharmio.model.UserSession;
import com.pharmio.model.sales.InvoiceSummary;
import com.pharmio.util.LucideIcon;
import com.pharmio.util.PharmacistIcons;
import com.pharmio.util.SceneNavigator;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.List;

/**
 * Main layout shell for Pharmacist following the exact White & Blue theme of Admin.
 */
public class PharmacistLayoutController {

    private static PharmacistLayoutController activeInstance;

    @FXML private Label pageTitleLabel;
    @FXML private Label pageSubtitleLabel;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private StackPane contentArea;
    @FXML private VBox sidebar;
    @FXML private Button toggleSidebarBtn;

    @FXML private Button navSalesPos;
    @FXML private Button navSalesHistory;
    @FXML private Button navReturns;
    @FXML private Button navSalesReport;
    @FXML private Button navCustomers;
    @FXML private Button logoutBtn;

    private List<Button> navButtons;
    private boolean sidebarHidden;

    @FXML
    public void initialize() {
        activeInstance = this;
        navButtons = List.of(navSalesPos, navSalesHistory, navReturns, navSalesReport, navCustomers);

        UserSession session = UserSession.getInstance();
        if (session != null) {
            userNameLabel.setText(session.getFullName());
            userRoleLabel.setText(session.getRole());
        }

        if (logoutBtn != null) {
            logoutBtn.setGraphic(LucideIcon.create(LucideIcon.Icon.LOG_OUT, 18, "#EF4444"));
            logoutBtn.setGraphicTextGap(8);
        }

        showSalesPos();
    }

    public static PharmacistLayoutController getActiveInstance() {
        return activeInstance;
    }

    @FXML
    public void showSalesPos() {
        setActiveNav(
                navSalesPos,
                "Point of Sale (POS)",
                "Search medicines, manage cart, prescription dispensing, drug safety checks & invoicing"
        );
        loadView("/fxml/sales_pos.fxml");
    }

    @FXML
    public void showSalesHistory() {
        setActiveNav(
                navSalesHistory,
                "Sales History",
                "Look up invoices, inspect dispensed items & prescriptions, export receipts, or initiate returns"
        );
        loadView("/fxml/sales_history.fxml");
    }

    @FXML
    public void showReturns() {
        setActiveNav(
                navReturns,
                "Returns Management",
                "Process medication returns from invoices, manage restock/disposal & refunds"
        );
        loadView("/fxml/return_management.fxml");
    }

    @FXML
    public void showSalesReport() {
        setActiveNav(
                navSalesReport,
                "Sales & Order Reports",
                "Track gross revenue, refunds, net revenue, order volume & top-selling products"
        );
        loadView("/fxml/sales_report.fxml");
    }

    @FXML
    public void showCustomers() {
        setActiveNav(
                navCustomers,
                "Customer Information Management",
                "View, create, update, and manage customer profiles"
        );
        loadView("/fxml/customer_management.fxml");
    }

    /**
     * Cross-view navigation helper: opens Returns Management and immediately opens the return dialog for an invoice.
     */
    public void openReturnForInvoice(InvoiceSummary invoice) {
        setActiveNav(
                navReturns,
                "Returns Management",
                "Process medication returns from invoices, manage restock/disposal & refunds"
        );
        Object controller = loadView("/fxml/return_management.fxml");
        if (controller instanceof ReturnManagementController returnController && invoice != null) {
            returnController.openCreateReturnDialogForInvoice(invoice);
        }
    }

    @FXML
    private void handleLogout() {
        activeInstance = null;
        UserSession.clear();
        SceneNavigator.navigatePreservingWindow("/fxml/login.fxml", "Pharmio - Sign In");
    }

    @FXML
    private void toggleSidebar() {
        sidebarHidden = !sidebarHidden;
        sidebar.setVisible(!sidebarHidden);
        sidebar.setManaged(!sidebarHidden);
        toggleSidebarBtn.setText(sidebarHidden ? "☰" : "×");
        toggleSidebarBtn.setAccessibleText(sidebarHidden ? "Show navigation" : "Hide navigation");
    }

    private Object loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Node view = loader.load();
            contentArea.getChildren().setAll(view);
            return loader.getController();
        } catch (IOException e) {
            showPlaceholder("Error Loading View", "Could not load " + fxmlPath + ": " + e.getMessage());
            return null;
        }
    }

    private void setActiveNav(Button activeBtn, String pageTitle, String subtitle) {
        pageTitleLabel.setText(pageTitle);
        if (pageSubtitleLabel != null) {
            pageSubtitleLabel.setText(subtitle);
        }
        for (Button btn : navButtons) {
            boolean isActive = btn == activeBtn;
            btn.getStyleClass().removeAll("nav-button", "nav-button-active");
            btn.getStyleClass().add(isActive ? "nav-button-active" : "nav-button");
            btn.setGraphic(PharmacistIcons.create(getIconForNav(btn), 20, isActive ? "#2563EB" : "#475569"));
            btn.setGraphicTextGap(10);
        }
    }

    private PharmacistIcons.Icon getIconForNav(Button btn) {
        if (btn == navSalesPos) return PharmacistIcons.Icon.SHOPPING_CART;
        if (btn == navSalesHistory) return PharmacistIcons.Icon.RECEIPT;
        if (btn == navReturns) return PharmacistIcons.Icon.ROTATE_CCW;
        return PharmacistIcons.Icon.TRENDING_UP;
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
