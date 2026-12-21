package com.pharmio.controller;

import com.pharmio.dao.ReturnDAO;
import com.pharmio.dao.SalesDAO;
import com.pharmio.model.UserSession;
import com.pharmio.model.sales.InvoiceItemView;
import com.pharmio.model.sales.InvoiceSummary;
import com.pharmio.model.sales.ReturnItemView;
import com.pharmio.model.sales.ReturnRecordView;
import com.pharmio.util.PharmacistIcons;
import com.pharmio.util.SalesFormatUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Controller for Return Management (Quản lý hoàn trả thuốc).
 */
public class ReturnManagementController {

    private final ReturnDAO returnDAO = new ReturnDAO();
    private final SalesDAO salesDAO = new SalesDAO();

    private final ObservableList<ReturnRecordView> returnRecords = FXCollections.observableArrayList();
    private final ObservableList<ReturnItemView> returnItems = FXCollections.observableArrayList();

    @FXML private TextField searchField;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Button searchBtn;
    @FXML private Button createReturnBtn;
    @FXML private Label statsLabel;
    @FXML private Button approveBtn;
    @FXML private Button completeBtn;
    @FXML private Button rejectBtn;

    @FXML private TableView<ReturnRecordView> returnTable;
    @FXML private TableColumn<ReturnRecordView, String> codeCol;
    @FXML private TableColumn<ReturnRecordView, String> invoiceCodeCol;
    @FXML private TableColumn<ReturnRecordView, String> dateCol;
    @FXML private TableColumn<ReturnRecordView, String> customerCol;
    @FXML private TableColumn<ReturnRecordView, String> staffCol;
    @FXML private TableColumn<ReturnRecordView, Number> qtyCol;
    @FXML private TableColumn<ReturnRecordView, String> refundCol;
    @FXML private TableColumn<ReturnRecordView, String> methodCol;
    @FXML private TableColumn<ReturnRecordView, String> reasonCol;
    @FXML private TableColumn<ReturnRecordView, String> statusCol;

    @FXML private Label detailHeaderLabel;
    @FXML private TableView<ReturnItemView> returnItemTable;
    @FXML private TableColumn<ReturnItemView, String> itemCodeCol;
    @FXML private TableColumn<ReturnItemView, String> itemNameCol;
    @FXML private TableColumn<ReturnItemView, String> itemBatchCol;
    @FXML private TableColumn<ReturnItemView, Number> itemQtyCol;
    @FXML private TableColumn<ReturnItemView, String> itemPriceCol;
    @FXML private TableColumn<ReturnItemView, String> itemSubtotalCol;
    @FXML private TableColumn<ReturnItemView, String> itemConditionCol;

    @FXML
    public void initialize() {
        createReturnBtn.setGraphic(PharmacistIcons.create(PharmacistIcons.Icon.PLUS, 15, "#FFFFFF"));
        createReturnBtn.setGraphicTextGap(6);

        fromDatePicker.setValue(LocalDate.now().minusDays(30));
        toDatePicker.setValue(LocalDate.now());

        statusFilter.setItems(FXCollections.observableArrayList(
                "Tất cả trạng thái", "Chờ duyệt", "Đã duyệt", "Đã hoàn tiền", "Từ chối"
        ));
        statusFilter.setValue("Tất cả trạng thái");

        setupReturnTable();
        setupReturnItemTable();

        searchField.setOnAction(e -> handleSearch());
        statusFilter.valueProperty().addListener((obs, o, n) -> handleSearch());

        handleSearch();
    }

    private void setupReturnTable() {
        codeCol.setCellValueFactory(c -> c.getValue().returnCodeProperty());
        invoiceCodeCol.setCellValueFactory(c -> c.getValue().invoiceCodeProperty());
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatDateTime(c.getValue().getReturnDate())));
        customerCol.setCellValueFactory(c -> c.getValue().customerNameProperty());
        staffCol.setCellValueFactory(c -> c.getValue().staffNameProperty());
        qtyCol.setCellValueFactory(c -> c.getValue().totalReturnedItemsProperty());
        refundCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getRefundAmount())));
        methodCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.paymentMethodLabel(c.getValue().getRefundMethod())));
        reasonCol.setCellValueFactory(c -> c.getValue().returnReasonProperty());
        statusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(SalesFormatUtil.returnStatusLabel(item));
                String css = switch (item) {
                    case "Completed" -> "badge-success";
                    case "Approved" -> "badge-info";
                    case "Pending" -> "badge-warning";
                    default -> "badge-danger";
                };
                badge.getStyleClass().add(css);
                setGraphic(badge);
                setAlignment(Pos.CENTER);
            }
        });

        returnTable.setItems(returnRecords);
        returnTable.getSelectionModel().selectedItemProperty().addListener((obs, o, selected) -> onReturnSelected(selected));
    }

    private void setupReturnItemTable() {
        itemCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        itemNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        itemBatchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        itemQtyCol.setCellValueFactory(c -> c.getValue().quantityReturnedProperty());
        itemPriceCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getRefundUnitPrice())));
        itemSubtotalCol.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getLineRefundTotal())));
        itemConditionCol.setCellValueFactory(c -> c.getValue().itemConditionProperty());
        itemConditionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(SalesFormatUtil.itemConditionLabel(item));
                badge.getStyleClass().add("Restock".equals(item) ? "badge-info" : "badge-danger");
                setGraphic(badge);
                setAlignment(Pos.CENTER);
            }
        });
        returnItemTable.setItems(returnItems);
    }

    @FXML
    private void handleSearch() {
        try {
            List<ReturnRecordView> list = returnDAO.searchReturns(
                    searchField.getText(),
                    fromDatePicker.getValue(),
                    toDatePicker.getValue(),
                    mapStatusFilter()
            );
            returnRecords.setAll(list);
            BigDecimal totalRefund = list.stream()
                    .filter(r -> !"Rejected".equals(r.getStatus()))
                    .map(ReturnRecordView::getRefundAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statsLabel.setText(list.size() + " phiếu hoàn trả • Tổng tiền hoàn (không tính từ chối): "
                    + SalesFormatUtil.formatVnd(totalRefund));
            onReturnSelected(null);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi tải hoàn trả", e.getMessage());
        }
    }

    @FXML
    private void handleCreateReturn() {
        openCreateReturnDialogForInvoice(null);
    }

    public void openCreateReturnDialogForInvoice(InvoiceSummary preselectedInvoice) {
        List<InvoiceSummary> returnableInvoices;
        try {
            returnableInvoices = salesDAO.searchInvoices(null, null, null, "ALL", "ALL", false).stream()
                    .filter(inv -> !"FullyReturned".equals(inv.getStatus()))
                    .toList();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi tải danh sách hóa đơn", e.getMessage());
            return;
        }

        if (returnableInvoices.isEmpty()) {
            showAlert(Alert.AlertType.INFORMATION, "Không có hóa đơn khả dụng",
                    "Hiện chưa có hóa đơn nào có thể hoàn trả (tất cả đã hoàn trả hết hoặc chưa có hóa đơn bán).");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Lập phiếu hoàn trả thuốc");
        dialog.setHeaderText("Chọn hóa đơn, số lượng thuốc trả và tình trạng xử lý (Nhập lại kho / Tiêu hủy)");

        ComboBox<InvoiceSummary> invoiceCombo = new ComboBox<>(FXCollections.observableArrayList(returnableInvoices));
        invoiceCombo.setMaxWidth(Double.MAX_VALUE);

        ObservableList<InvoiceItemView> dialogItems = FXCollections.observableArrayList();
        Label totalRefundLbl = new Label("0 ₫");
        totalRefundLbl.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #EF4444;");

        Runnable recalcRefund = () -> {
            BigDecimal sum = BigDecimal.ZERO;
            for (InvoiceItemView it : dialogItems) {
                sum = sum.add(it.getRefundSubtotal());
            }
            totalRefundLbl.setText(SalesFormatUtil.formatVnd(sum));
        };

        TableView<InvoiceItemView> table = new TableView<>(dialogItems);
        table.setPrefWidth(760);
        table.setPrefHeight(240);

        TableColumn<InvoiceItemView, String> cName = new TableColumn<>("Tên thuốc");
        cName.setPrefWidth(190);
        cName.setCellValueFactory(c -> c.getValue().productNameProperty());

        TableColumn<InvoiceItemView, String> cBatch = new TableColumn<>("Số lô");
        cBatch.setPrefWidth(115);
        cBatch.setCellValueFactory(c -> c.getValue().batchNumberProperty());

        TableColumn<InvoiceItemView, Number> cBought = new TableColumn<>("Đã mua");
        cBought.setPrefWidth(65);
        cBought.setCellValueFactory(c -> c.getValue().quantityProperty());

        TableColumn<InvoiceItemView, Number> cRemain = new TableColumn<>("Còn trả được");
        cRemain.setPrefWidth(92);
        cRemain.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().getRemainingReturnableQty()));

        TableColumn<InvoiceItemView, String> cPrice = new TableColumn<>("Đơn giá");
        cPrice.setPrefWidth(95);
        cPrice.setCellValueFactory(c -> new SimpleStringProperty(SalesFormatUtil.formatVnd(c.getValue().getUnitPrice())));

        TableColumn<InvoiceItemView, Void> cReturnQty = new TableColumn<>("SL trả");
        cReturnQty.setPrefWidth(90);
        cReturnQty.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                InvoiceItemView rowItem = getTableView().getItems().get(getIndex());
                int max = rowItem.getRemainingReturnableQty();
                if (max <= 0) {
                    setGraphic(new Label("Đã trả hết"));
                    return;
                }
                Spinner<Integer> spinner = new Spinner<>(0, max, rowItem.getReturnQuantity());
                spinner.setPrefWidth(76);
                spinner.valueProperty().addListener((obs, o, n) -> {
                    rowItem.setReturnQuantity(n);
                    recalcRefund.run();
                });
                setGraphic(spinner);
            }
        });

        TableColumn<InvoiceItemView, Void> cCond = new TableColumn<>("Xử lý hàng");
        cCond.setPrefWidth(120);
        cCond.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                InvoiceItemView rowItem = getTableView().getItems().get(getIndex());
                ComboBox<String> cb = new ComboBox<>(FXCollections.observableArrayList("Nhập lại kho", "Tiêu hủy"));
                cb.setValue("Restock".equals(rowItem.getItemCondition()) ? "Nhập lại kho" : "Tiêu hủy");
                cb.setPrefWidth(112);
                cb.valueProperty().addListener((obs, o, n) ->
                        rowItem.setItemCondition("Nhập lại kho".equals(n) ? "Restock" : "Dispose"));
                setGraphic(cb);
            }
        });

        table.getColumns().setAll(cName, cBatch, cBought, cRemain, cPrice, cReturnQty, cCond);

        invoiceCombo.valueProperty().addListener((obs, o, inv) -> {
            if (inv == null) return;
            try {
                dialogItems.setAll(salesDAO.findInvoiceItems(inv.getInvoiceId()));
                recalcRefund.run();
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Lỗi tải chi tiết hóa đơn", e.getMessage());
            }
        });

        // Preselect target invoice or first available
        InvoiceSummary initial = returnableInvoices.getFirst();
        if (preselectedInvoice != null) {
            for (InvoiceSummary inv : returnableInvoices) {
                if (inv.getInvoiceId() == preselectedInvoice.getInvoiceId()) {
                    initial = inv;
                    break;
                }
            }
        }
        invoiceCombo.setValue(initial);

        TextField reasonField = new TextField();
        reasonField.setPromptText("Ví dụ: Khách dị ứng thuốc, đổi đơn bác sĩ, thuốc lỗi bao bì...");

        ComboBox<String> refundMethodCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Tiền mặt (Cash)", "Chuyển khoản QR (QRTransfer)", "Chuyển khoản NH (BankTransfer)"
        ));
        refundMethodCombo.setValue("Tiền mặt (Cash)");
        refundMethodCombo.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> processModeCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Hoàn tiền & cập nhật kho ngay (Completed)",
                "Tạo phiếu chờ quản lý duyệt (Pending)"
        ));
        processModeCombo.setValue("Hoàn tiền & cập nhật kho ngay (Completed)");
        processModeCombo.setMaxWidth(Double.MAX_VALUE);

        GridPane formGrid = new GridPane();
        formGrid.setHgap(10);
        formGrid.setVgap(10);
        formGrid.addRow(0, new Label("Hóa đơn gốc (*):"), invoiceCombo);
        formGrid.addRow(1, new Label("Lý do hoàn trả (*):"), reasonField);
        formGrid.addRow(2, new Label("PT hoàn tiền:"), refundMethodCombo);
        formGrid.addRow(3, new Label("Chế độ xử lý:"), processModeCombo);
        GridPane.setHgrow(invoiceCombo, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(reasonField, javafx.scene.layout.Priority.ALWAYS);

        HBox refundBar = new HBox(10, new Label("Tổng tiền hoàn lại dự kiến:"), new Region(), totalRefundLbl);
        HBox.setHgrow(refundBar.getChildren().get(1), javafx.scene.layout.Priority.ALWAYS);
        refundBar.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(12, formGrid, table, refundBar);
        content.setPadding(new Insets(12));
        dialog.getDialogPane().setContent(content);

        ButtonType confirmBtn = new ButtonType("Lưu phiếu hoàn trả", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirmBtn, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(bt -> {
            if (bt == confirmBtn) {
                InvoiceSummary inv = invoiceCombo.getValue();
                if (inv == null) return;
                if (reasonField.getText() == null || reasonField.getText().isBlank()) {
                    showAlert(Alert.AlertType.WARNING, "Thiếu lý do", "Vui lòng nhập lý do hoàn trả thuốc.");
                    return;
                }
                String refundMethodDb = refundMethodCombo.getValue().contains("Cash") ? "Cash"
                        : refundMethodCombo.getValue().contains("QRTransfer") ? "QRTransfer" : "BankTransfer";
                String initialStatus = processModeCombo.getValue().contains("Completed") ? "Completed" : "Pending";
                String username = UserSession.getInstance() != null ? UserSession.getInstance().getUsername() : "pharmacist01";

                try {
                    String retCode = returnDAO.createReturnReceipt(
                            inv.getInvoiceId(),
                            username,
                            reasonField.getText(),
                            refundMethodDb,
                            initialStatus,
                            dialogItems
                    );
                    showAlert(Alert.AlertType.INFORMATION, "Tạo phiếu hoàn trả thành công",
                            "Đã tạo phiếu hoàn trả " + retCode + " (" + SalesFormatUtil.returnStatusLabel(initialStatus) + ").");
                    handleSearch();
                } catch (SQLException e) {
                    showAlert(Alert.AlertType.ERROR, "Lỗi tạo phiếu hoàn trả", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleApproveReturn() {
        changeSelectedStatus("Approved", "Duyệt phiếu hoàn trả");
    }

    @FXML
    private void handleCompleteReturn() {
        changeSelectedStatus("Completed", "Xác nhận hoàn tiền & Nhập lại kho (nếu có)");
    }

    @FXML
    private void handleRejectReturn() {
        changeSelectedStatus("Rejected", "Từ chối phiếu hoàn trả");
    }

    private void changeSelectedStatus(String newStatus, String actionTitle) {
        ReturnRecordView selected = returnTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(actionTitle);
        confirm.setHeaderText("Phiếu " + selected.getReturnCode() + " (HĐ: " + selected.getInvoiceCode() + ")");
        confirm.setContentText("Bạn có chắc muốn chuyển trạng thái phiếu này sang '"
                + SalesFormatUtil.returnStatusLabel(newStatus) + "'?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            returnDAO.updateReturnStatus(selected.getReturnId(), newStatus);
            handleSearch();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi cập nhật trạng thái", e.getMessage());
        }
    }

    private void onReturnSelected(ReturnRecordView selected) {
        if (selected == null) {
            approveBtn.setDisable(true);
            completeBtn.setDisable(true);
            rejectBtn.setDisable(true);
            detailHeaderLabel.setText("Chi tiết sản phẩm hoàn trả");
            returnItems.clear();
            return;
        }
        boolean isPending = "Pending".equals(selected.getStatus());
        boolean isApproved = "Approved".equals(selected.getStatus());
        approveBtn.setDisable(!isPending);
        completeBtn.setDisable(!(isPending || isApproved));
        rejectBtn.setDisable(!(isPending || isApproved));

        detailHeaderLabel.setText("Chi tiết phiếu " + selected.getReturnCode()
                + " • HĐ " + selected.getInvoiceCode()
                + " • Hoàn: " + SalesFormatUtil.formatVnd(selected.getRefundAmount()));
        try {
            returnItems.setAll(returnDAO.findReturnItems(selected.getReturnId()));
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi tải chi tiết hoàn trả", e.getMessage());
        }
    }

    private String mapStatusFilter() {
        String val = statusFilter.getValue();
        if (val == null) return "ALL";
        return switch (val) {
            case "Chờ duyệt" -> "Pending";
            case "Đã duyệt" -> "Approved";
            case "Đã hoàn tiền" -> "Completed";
            case "Từ chối" -> "Rejected";
            default -> "ALL";
        };
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
