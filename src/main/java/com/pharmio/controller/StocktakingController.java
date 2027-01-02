package com.pharmio.controller;

import com.pharmio.model.BatchAlertView;
import com.pharmio.model.StocktakeDetailView;
import com.pharmio.model.StocktakeRowItem;
import com.pharmio.model.StocktakeSessionView;
import com.pharmio.model.UserSession;
import com.pharmio.service.BatchImportService;
import com.pharmio.service.StocktakeService;
import com.pharmio.util.SearchableComboBox;
import com.pharmio.util.TablePaginationHelper;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Controller for Perform Stocktaking (UC12):
 * - Perform Stocktaking (batch count, live discrepancy calculation, reason & evidence image_url)
 * - Reconcile Inventory (confirm & update Batch stock/status atomically)
 * - View Stocktake History & Reports
 */
public class StocktakingController {

    private final StocktakeService service = new StocktakeService();

    // Tabs
    @FXML private TabPane mainTabPane;
    @FXML private Tab performTab;
    @FXML private Tab reconcileTab;
    @FXML private Tab historyTab;

    // Tab 1: Perform Stocktaking
    @FXML private TextField stocktakeCodeField;
    @FXML private DatePicker stocktakeDatePicker;
    @FXML private TextField staffField;
    @FXML private TextField notesField;
    @FXML private ComboBox<BatchAlertView> batchPickerCombo;

    @FXML private TableView<StocktakeRowItem> countingTable;
    @FXML private TableColumn<StocktakeRowItem, String> ctCodeCol;
    @FXML private TableColumn<StocktakeRowItem, String> ctNameCol;
    @FXML private TableColumn<StocktakeRowItem, String> ctBatchCol;
    @FXML private TableColumn<StocktakeRowItem, String> ctExpCol;
    @FXML private TableColumn<StocktakeRowItem, Number> ctSysCol;
    @FXML private TableColumn<StocktakeRowItem, StocktakeRowItem> ctPhysCol;
    @FXML private TableColumn<StocktakeRowItem, Number> ctDiffCol;
    @FXML private TableColumn<StocktakeRowItem, StocktakeRowItem> ctReasonCol;
    @FXML private TableColumn<StocktakeRowItem, StocktakeRowItem> ctImageCol;
    @FXML private TableColumn<StocktakeRowItem, StocktakeRowItem> ctRemoveCol;
    @FXML private Label countSummaryLabel;

    // Tab 2: Reconcile Inventory
    @FXML private Button reconcileBtn;
    @FXML private Button cancelSessionBtn;
    @FXML private TableView<StocktakeSessionView> inProgressTable;
    @FXML private TableColumn<StocktakeSessionView, String> ipCodeCol;
    @FXML private TableColumn<StocktakeSessionView, String> ipDateCol;
    @FXML private TableColumn<StocktakeSessionView, String> ipStaffCol;
    @FXML private TableColumn<StocktakeSessionView, Number> ipBatchesCol;
    @FXML private TableColumn<StocktakeSessionView, Number> ipDiffLinesCol;
    @FXML private TableColumn<StocktakeSessionView, Number> ipVarianceCol;
    @FXML private TableColumn<StocktakeSessionView, String> ipStatusCol;
    @FXML private TableColumn<StocktakeSessionView, String> ipNotesCol;
    @FXML private Label reconcileDetailLabel;

    @FXML private TableView<StocktakeDetailView> reconcileDetailTable;
    @FXML private TableColumn<StocktakeDetailView, String> rdCodeCol;
    @FXML private TableColumn<StocktakeDetailView, String> rdNameCol;
    @FXML private TableColumn<StocktakeDetailView, String> rdBatchCol;
    @FXML private TableColumn<StocktakeDetailView, String> rdExpCol;
    @FXML private TableColumn<StocktakeDetailView, Number> rdSysCol;
    @FXML private TableColumn<StocktakeDetailView, Number> rdPhysCol;
    @FXML private TableColumn<StocktakeDetailView, Number> rdDiffCol;
    @FXML private TableColumn<StocktakeDetailView, String> rdReasonCol;
    @FXML private TableColumn<StocktakeDetailView, StocktakeDetailView> rdEvidenceCol;

    // Tab 3: History & Reports
    @FXML private Label kpiTotalSessions;
    @FXML private Label kpiReconciledSessions;
    @FXML private Label kpiDiscrepancyLines;
    @FXML private Label kpiNetVariance;
    @FXML private TextField histSearchField;
    @FXML private ComboBox<String> histStatusFilter;
    @FXML private DatePicker histFromDate;
    @FXML private DatePicker histToDate;
    @FXML private ComboBox<String> histReasonFilter;
    @FXML private CheckBox discrepanciesOnlyCheck;

    @FXML private TableView<StocktakeSessionView> historyTable;
    @FXML private TableColumn<StocktakeSessionView, String> hsCodeCol;
    @FXML private TableColumn<StocktakeSessionView, String> hsDateCol;
    @FXML private TableColumn<StocktakeSessionView, String> hsStaffCol;
    @FXML private TableColumn<StocktakeSessionView, Number> hsBatchesCol;
    @FXML private TableColumn<StocktakeSessionView, Number> hsDiffLinesCol;
    @FXML private TableColumn<StocktakeSessionView, Number> hsVarianceCol;
    @FXML private TableColumn<StocktakeSessionView, String> hsStatusCol;
    @FXML private TableColumn<StocktakeSessionView, String> hsNotesCol;
    @FXML private Pagination historyPagination;
    @FXML private Label historyDetailLabel;

    @FXML private TableView<StocktakeDetailView> historyDetailTable;
    @FXML private TableColumn<StocktakeDetailView, String> hdCodeCol;
    @FXML private TableColumn<StocktakeDetailView, String> hdNameCol;
    @FXML private TableColumn<StocktakeDetailView, String> hdBatchCol;
    @FXML private TableColumn<StocktakeDetailView, String> hdExpCol;
    @FXML private TableColumn<StocktakeDetailView, Number> hdSysCol;
    @FXML private TableColumn<StocktakeDetailView, Number> hdPhysCol;
    @FXML private TableColumn<StocktakeDetailView, Number> hdDiffCol;
    @FXML private TableColumn<StocktakeDetailView, String> hdReasonCol;
    @FXML private TableColumn<StocktakeDetailView, StocktakeDetailView> hdEvidenceCol;

    private final ObservableList<BatchAlertView> availableBatches = FXCollections.observableArrayList();
    private final ObservableList<StocktakeRowItem> countingRows = FXCollections.observableArrayList();
    private final ObservableList<StocktakeSessionView> inProgressMaster = FXCollections.observableArrayList();
    private final ObservableList<StocktakeSessionView> historyMaster = FXCollections.observableArrayList();
    private FilteredList<StocktakeSessionView> historyFiltered;

    @FXML
    public void initialize() {
        setupPerformTab();
        setupReconcileTab();
        setupHistoryTab();
        loadPerformData();
        loadInProgressData();
        loadHistoryData();

        mainTabPane.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n == performTab) {
                loadPerformData();
            } else if (n == reconcileTab) {
                loadInProgressData();
            } else if (n == historyTab) {
                loadHistoryData();
            }
        });
    }

    private void setupPerformTab() {
        stocktakeDatePicker.setValue(LocalDate.now());
        UserSession session = UserSession.getInstance();
        staffField.setText(session != null ? session.getFullName() : "Unknown");

        SearchableComboBox.makeSearchable(batchPickerCombo, availableBatches, BatchAlertView::getDisplayText);

        ctCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        ctNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        ctBatchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        ctExpCol.setCellValueFactory(c -> c.getValue().expiryDateStrProperty());
        ctSysCol.setCellValueFactory(c -> c.getValue().systemQtyProperty());
        ctDiffCol.setCellValueFactory(c -> c.getValue().discrepancyQtyProperty());
        ctDiffCol.setCellFactory(col -> discrepancyCell());

        // Editable Physical Qty column
        ctPhysCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        ctPhysCol.setCellFactory(col -> new TableCell<>() {
            private final TextField field = new TextField();
            private StocktakeRowItem currentItem;

            {
                field.setPrefHeight(28);
                field.setStyle("-fx-padding: 2px 6px; -fx-pref-height: 28px; -fx-font-size: 13px;");
                field.textProperty().addListener((obs, oldText, newText) -> {
                    if (currentItem == null) return;
                    if (newText == null || newText.isBlank()) {
                        return;
                    }
                    try {
                        int val = Integer.parseInt(newText.trim());
                        if (val >= 0 && val != currentItem.getPhysicalQty()) {
                            currentItem.setPhysicalQty(val);
                            updateCountSummary();
                        }
                        field.setStyle("-fx-padding: 2px 6px; -fx-pref-height: 28px; -fx-font-size: 13px;");
                    } catch (NumberFormatException ex) {
                        field.setStyle("-fx-padding: 2px 6px; -fx-pref-height: 28px; -fx-font-size: 13px; -fx-border-color: #EF4444;");
                    }
                });
                field.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
                    if (!isFocused && currentItem != null) {
                        field.setText(String.valueOf(currentItem.getPhysicalQty()));
                        field.setStyle("-fx-padding: 2px 6px; -fx-pref-height: 28px; -fx-font-size: 13px;");
                    }
                });
            }

            @Override
            protected void updateItem(StocktakeRowItem item, boolean empty) {
                super.updateItem(item, empty);
                currentItem = null;
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    field.setText(String.valueOf(item.getPhysicalQty()));
                    currentItem = item;
                    setGraphic(field);
                }
            }
        });

        // Adjustment Reason ComboBox (enabled when discrepancy != 0)
        ctReasonCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        ctReasonCol.setCellFactory(col -> new TableCell<>() {
            private final ComboBox<String> combo = new ComboBox<>(
                    FXCollections.observableArrayList(StocktakeService.ADJUSTMENT_REASONS));
            private StocktakeRowItem currentItem;

            {
                combo.setPromptText("Select reason...");
                combo.setMaxWidth(Double.MAX_VALUE);
                combo.setStyle("-fx-padding: 0 4px; -fx-pref-height: 28px; -fx-font-size: 12px;");
                combo.valueProperty().addListener((obs, oldVal, newVal) -> {
                    if (currentItem != null) {
                        currentItem.setAdjustmentReason(newVal == null ? "" : newVal);
                    }
                });
            }

            @Override
            protected void updateItem(StocktakeRowItem item, boolean empty) {
                super.updateItem(item, empty);
                currentItem = null;
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    combo.disableProperty().unbind();
                    combo.setValue(item.getAdjustmentReason().isBlank() ? null : item.getAdjustmentReason());
                    combo.disableProperty().bind(item.discrepancyQtyProperty().isEqualTo(0));
                    currentItem = item;
                    setGraphic(combo);
                }
            }
        });

        // Evidence image_url + Browse button
        ctImageCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        ctImageCol.setCellFactory(col -> new TableCell<>() {
            private final TextField urlField = new TextField();
            private final Button browseBtn = new Button("...");
            private final HBox box = new HBox(4, urlField, browseBtn);
            private StocktakeRowItem currentItem;

            {
                box.setAlignment(Pos.CENTER_LEFT);
                urlField.setPromptText("URL or file...");
                urlField.setStyle("-fx-padding: 2px 6px; -fx-pref-height: 28px; -fx-font-size: 12px;");
                HBox.setHgrow(urlField, Priority.ALWAYS);
                browseBtn.getStyleClass().add("btn-secondary");
                browseBtn.setStyle("-fx-padding: 2px 8px; -fx-pref-height: 28px; -fx-font-size: 12px;");
                urlField.textProperty().addListener((obs, o, n) -> {
                    if (currentItem != null) {
                        currentItem.setImageUrl(n == null ? "" : n.trim());
                    }
                });
                browseBtn.setOnAction(e -> {
                    if (currentItem == null) return;
                    FileChooser chooser = new FileChooser();
                    chooser.setTitle("Select Evidence Image");
                    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                            "Image Files", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.bmp"));
                    File f = chooser.showOpenDialog(countingTable.getScene().getWindow());
                    if (f != null) {
                        String path = f.getAbsolutePath();
                        urlField.setText(path);
                        currentItem.setImageUrl(path);
                    }
                });
            }

            @Override
            protected void updateItem(StocktakeRowItem item, boolean empty) {
                super.updateItem(item, empty);
                currentItem = null;
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    urlField.setText(item.getImageUrl());
                    currentItem = item;
                    setGraphic(box);
                }
            }
        });

        ctRemoveCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        ctRemoveCol.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Remove");
            {
                btn.getStyleClass().add("btn-danger-outline");
                btn.setStyle("-fx-padding: 2px 8px; -fx-pref-height: 26px; -fx-font-size: 11px;");
                btn.setOnAction(e -> {
                    StocktakeRowItem item = getItem();
                    if (item != null) {
                        countingRows.remove(item);
                        updateCountSummary();
                    }
                });
            }

            @Override
            protected void updateItem(StocktakeRowItem item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : btn);
            }
        });

        countingTable.setItems(countingRows);
    }

    private void setupReconcileTab() {
        ipCodeCol.setCellValueFactory(c -> c.getValue().stocktakeCodeProperty());
        ipDateCol.setCellValueFactory(c -> c.getValue().stocktakeDateProperty());
        ipStaffCol.setCellValueFactory(c -> c.getValue().staffNameProperty());
        ipBatchesCol.setCellValueFactory(c -> c.getValue().totalBatchesProperty());
        ipDiffLinesCol.setCellValueFactory(c -> c.getValue().discrepancyLinesProperty());
        ipVarianceCol.setCellValueFactory(c -> c.getValue().netVarianceProperty());
        ipVarianceCol.setCellFactory(col -> discrepancyCell());
        ipStatusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        ipStatusCol.setCellFactory(col -> statusBadgeCell());
        ipNotesCol.setCellValueFactory(c -> c.getValue().notesProperty());
        inProgressTable.setItems(inProgressMaster);

        inProgressTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            boolean has = newSel != null && "InProgress".equals(newSel.getStatus());
            reconcileBtn.setDisable(!has);
            cancelSessionBtn.setDisable(!has);
            if (newSel == null) {
                reconcileDetailLabel.setText("Select an in-progress stocktake above to review counted quantities and discrepancies before reconciling.");
                reconcileDetailTable.setItems(FXCollections.observableArrayList());
            } else {
                reconcileDetailLabel.setText("Details for " + newSel.getStocktakeCode()
                        + " — " + newSel.getTotalBatches() + " batch(es), "
                        + newSel.getDiscrepancyLines() + " discrepancy line(s)");
                try {
                    reconcileDetailTable.setItems(FXCollections.observableArrayList(
                            service.getSessionDetails(newSel.getStocktakeId())));
                } catch (Exception e) {
                    showError("Failed to load stocktake details: " + e.getMessage());
                }
            }
        });

        bindDetailColumns(rdCodeCol, rdNameCol, rdBatchCol, rdExpCol, rdSysCol, rdPhysCol, rdDiffCol, rdReasonCol, rdEvidenceCol);
    }

    private void setupHistoryTab() {
        histStatusFilter.setItems(FXCollections.observableArrayList("All", "InProgress", "Reconciled", "Cancelled"));
        histStatusFilter.setValue("All");
        histReasonFilter.setItems(FXCollections.observableArrayList(
                "All reasons", "Damaged / Broken", "Expired", "Loss", "Count discrepancy"
        ));
        histReasonFilter.setValue("All reasons");
        discrepanciesOnlyCheck.selectedProperty().addListener((obs, o, n) -> applyHistoryFilters());

        hsCodeCol.setCellValueFactory(c -> c.getValue().stocktakeCodeProperty());
        hsDateCol.setCellValueFactory(c -> c.getValue().stocktakeDateProperty());
        hsStaffCol.setCellValueFactory(c -> c.getValue().staffNameProperty());
        hsBatchesCol.setCellValueFactory(c -> c.getValue().totalBatchesProperty());
        hsDiffLinesCol.setCellValueFactory(c -> c.getValue().discrepancyLinesProperty());
        hsVarianceCol.setCellValueFactory(c -> c.getValue().netVarianceProperty());
        hsVarianceCol.setCellFactory(col -> discrepancyCell());
        hsStatusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        hsStatusCol.setCellFactory(col -> statusBadgeCell());
        hsNotesCol.setCellValueFactory(c -> c.getValue().notesProperty());

        historyFiltered = new FilteredList<>(historyMaster, p -> true);
        TablePaginationHelper.bind(historyTable, historyPagination, historyFiltered, 8);

        historyTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel == null) {
                historyDetailLabel.setText("Select a stocktake session above to inspect comparison results and discrepancies.");
                historyDetailTable.setItems(FXCollections.observableArrayList());
            } else {
                historyDetailLabel.setText("Comparison Results: " + newSel.getStocktakeCode()
                        + " (" + newSel.getStatus() + ") — Staff: " + newSel.getStaffName());
                try {
                    historyDetailTable.setItems(FXCollections.observableArrayList(
                            detailsForReport(newSel.getStocktakeId())));
                } catch (Exception e) {
                    showError("Failed to load stocktake details: " + e.getMessage());
                }
            }
        });

        bindDetailColumns(hdCodeCol, hdNameCol, hdBatchCol, hdExpCol, hdSysCol, hdPhysCol, hdDiffCol, hdReasonCol, hdEvidenceCol);
    }

    private void bindDetailColumns(TableColumn<StocktakeDetailView, String> codeCol,
                                   TableColumn<StocktakeDetailView, String> nameCol,
                                   TableColumn<StocktakeDetailView, String> batchCol,
                                   TableColumn<StocktakeDetailView, String> expCol,
                                   TableColumn<StocktakeDetailView, Number> sysCol,
                                   TableColumn<StocktakeDetailView, Number> physCol,
                                   TableColumn<StocktakeDetailView, Number> diffCol,
                                   TableColumn<StocktakeDetailView, String> reasonCol,
                                   TableColumn<StocktakeDetailView, StocktakeDetailView> evCol) {
        codeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        nameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        batchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        expCol.setCellValueFactory(c -> c.getValue().expiryDateProperty());
        sysCol.setCellValueFactory(c -> c.getValue().systemQtyProperty());
        physCol.setCellValueFactory(c -> c.getValue().physicalQtyProperty());
        diffCol.setCellValueFactory(c -> c.getValue().discrepancyQtyProperty());
        diffCol.setCellFactory(col -> discrepancyCell());
        reasonCol.setCellValueFactory(c -> c.getValue().adjustmentReasonProperty());

        evCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        evCol.setCellFactory(col -> new TableCell<>() {
            private final Button viewBtn = new Button("View Evidence");
            {
                viewBtn.getStyleClass().add("btn-secondary");
                viewBtn.setStyle("-fx-padding: 2px 8px; -fx-pref-height: 26px; -fx-font-size: 11px;");
                viewBtn.setOnAction(e -> {
                    StocktakeDetailView item = getItem();
                    if (item != null && !item.getImageUrl().isBlank()) {
                        showEvidenceDialog(item);
                    }
                });
            }

            @Override
            protected void updateItem(StocktakeDetailView item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.getImageUrl().isBlank()) {
                    setGraphic(null);
                    setText(empty || item == null ? null : "—");
                } else {
                    setText(null);
                    setGraphic(viewBtn);
                }
            }
        });
    }

    private void loadPerformData() {
        try {
            availableBatches.setAll(service.getAvailableBatches(BatchImportService.DEFAULT_NEAR_EXPIRY_DAYS));
            stocktakeCodeField.setText(service.generateNextStocktakeCode());
        } catch (Exception e) {
            showError("Failed to load batches: " + e.getMessage());
        }
    }

    private void loadInProgressData() {
        try {
            List<StocktakeSessionView> list = service.getSessions("InProgress", null, null, null);
            inProgressMaster.setAll(list);
            reconcileBtn.setDisable(true);
            cancelSessionBtn.setDisable(true);
        } catch (Exception e) {
            showError("Failed to load in-progress stocktakes: " + e.getMessage());
        }
    }

    private void loadHistoryData() {
        try {
            String status = histStatusFilter.getValue();
            List<StocktakeSessionView> list = service.getSessions(
                    status, histFromDate.getValue(), histToDate.getValue(), histSearchField.getText(),
                    selectedAdjustmentReason()
            );
            historyMaster.setAll(list);
            applyHistoryFilters();
            StocktakeSessionView selected = historyTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                historyDetailTable.setItems(FXCollections.observableArrayList());
            } else {
                historyDetailTable.setItems(FXCollections.observableArrayList(detailsForReport(selected.getStocktakeId())));
            }

            long reconciled = list.stream().filter(s -> "Reconciled".equals(s.getStatus())).count();
            int discLines = list.stream().mapToInt(StocktakeSessionView::getDiscrepancyLines).sum();
            int netVar = list.stream().mapToInt(StocktakeSessionView::getNetVariance).sum();

            kpiTotalSessions.setText(String.valueOf(list.size()));
            kpiReconciledSessions.setText(String.valueOf(reconciled));
            kpiDiscrepancyLines.setText(String.valueOf(discLines));
            kpiNetVariance.setText((netVar > 0 ? "+" : "") + netVar);
        } catch (Exception e) {
            showError("Failed to load stocktake history: " + e.getMessage());
        }
    }

    private void applyHistoryFilters() {
        boolean onlyDisc = discrepanciesOnlyCheck.isSelected();
        historyFiltered.setPredicate(s -> !onlyDisc || s.getDiscrepancyLines() > 0);
    }

    private String selectedAdjustmentReason() {
        String label = histReasonFilter.getValue();
        if (label == null || "All reasons".equals(label)) {
            return null;
        }
        return switch (label) {
            case "Damaged / Broken" -> "Damaged";
            case "Expired" -> "Expired";
            case "Loss" -> "Loss";
            case "Count discrepancy" -> "CountError";
            default -> null;
        };
    }

    private List<StocktakeDetailView> detailsForReport(int stocktakeId) throws Exception {
        String reason = selectedAdjustmentReason();
        return service.getSessionDetails(stocktakeId).stream()
                .filter(line -> reason == null || reason.equals(line.getAdjustmentReason()))
                .toList();
    }

    @FXML
    private void handleAddBatch() {
        BatchAlertView selected = batchPickerCombo.getSelectionModel().getSelectedItem();
        if (selected == null) {
            selected = batchPickerCombo.getValue();
        }
        if (selected == null) {
            showWarning("Select Batch", "Please select a batch from the dropdown first.");
            return;
        }
        int batchId = selected.getBatchId();
        boolean exists = countingRows.stream().anyMatch(r -> r.getBatchId() == batchId);
        if (exists) {
            showWarning("Duplicate Batch", "Batch " + selected.getBatchNumber() + " is already in the counting table.");
            return;
        }
        countingRows.add(new StocktakeRowItem(selected));
        updateCountSummary();
    }

    @FXML
    private void handleLoadAllBatches() {
        int added = 0;
        for (BatchAlertView batch : availableBatches) {
            boolean exists = countingRows.stream().anyMatch(r -> r.getBatchId() == batch.getBatchId());
            if (!exists) {
                countingRows.add(new StocktakeRowItem(batch));
                added++;
            }
        }
        updateCountSummary();
        if (added == 0) {
            showInfo("Batches Loaded", "All available batches are already listed in the table.");
        }
    }

    @FXML
    private void handleClearCounting() {
        countingRows.clear();
        updateCountSummary();
    }

    @FXML
    private void handleSaveStocktake() {
        UserSession session = UserSession.getInstance();
        int staffId = session != null ? session.getStaffId() : 0;

        try {
            // Inform if discrepancies have no evidence image attached (Open Question #5 in PHARMIO.md)
            long missingEvidence = countingRows.stream()
                    .filter(r -> r.getDiscrepancyQty() != 0 && r.getImageUrl().isBlank())
                    .count();
            if (missingEvidence > 0) {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                        missingEvidence + " discrepancy line(s) do not have an evidence image attached.\n"
                                + "Do you want to continue saving as InProgress?",
                        ButtonType.YES, ButtonType.NO);
                confirm.setTitle("Evidence Image Recommended");
                confirm.setHeaderText("Missing Evidence Image");
                Optional<ButtonType> res = confirm.showAndWait();
                if (res.isEmpty() || res.get() != ButtonType.YES) {
                    return;
                }
            }

            String code = service.saveStocktake(
                    staffId, stocktakeCodeField.getText(), stocktakeDatePicker.getValue(),
                    notesField.getText(), countingRows
            );

            long disc = countingRows.stream().filter(r -> r.getDiscrepancyQty() != 0).count();
            showInfo("Stocktake Saved",
                    "Stocktake session " + code + " has been saved as InProgress.\n"
                            + "Batches counted: " + countingRows.size() + "\n"
                            + "Discrepancies recorded: " + disc + "\n\n"
                            + "Go to the 'Reconcile Inventory' tab to confirm and apply stock adjustments.");

            countingRows.clear();
            notesField.clear();
            updateCountSummary();
            loadPerformData();
            loadInProgressData();
            loadHistoryData();
        } catch (IllegalArgumentException e) {
            showWarning("Validation Error", e.getMessage());
        } catch (Exception e) {
            showError("Failed to save stocktake: " + e.getMessage());
        }
    }

    @FXML
    private void handleRefreshReconcile() {
        loadInProgressData();
    }

    @FXML
    private void handleReconcileSession() {
        StocktakeSessionView session = inProgressTable.getSelectionModel().getSelectedItem();
        if (session == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Reconcile stocktake session " + session.getStocktakeCode() + "?\n\n"
                        + "This will update Batch.quantity_in_stock to the counted physical quantities for "
                        + session.getTotalBatches() + " batch(es) (net variance: "
                        + (session.getNetVariance() > 0 ? "+" : "") + session.getNetVariance() + " units)\n"
                        + "and recalculate each batch's status (Valid / NearExpiry / Expired / OutOfStock).\n\n"
                        + "This action cannot be undone.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Inventory Reconciliation");
        confirm.setHeaderText("Reconcile " + session.getStocktakeCode());

        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    int updated = service.reconcileSession(session, BatchImportService.DEFAULT_NEAR_EXPIRY_DAYS);
                    showInfo("Reconciliation Complete",
                            "Stocktake " + session.getStocktakeCode() + " is now Reconciled.\n"
                                    + updated + " batch record(s) have been updated in inventory.");
                    loadInProgressData();
                    loadHistoryData();
                    loadPerformData();
                } catch (IllegalArgumentException e) {
                    showWarning("Cannot Reconcile", e.getMessage());
                } catch (Exception e) {
                    showError("Failed to reconcile stocktake: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleCancelSession() {
        StocktakeSessionView session = inProgressTable.getSelectionModel().getSelectedItem();
        if (session == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Cancel stocktake session " + session.getStocktakeCode() + "?\n"
                        + "No batch quantities will be modified.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Cancellation");
        confirm.setHeaderText("Cancel Stocktake Session");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                try {
                    service.cancelSession(session);
                    showInfo("Session Cancelled", "Stocktake " + session.getStocktakeCode() + " was marked as Cancelled.");
                    loadInProgressData();
                    loadHistoryData();
                } catch (Exception e) {
                    showError("Failed to cancel session: " + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void handleSearchHistory() {
        loadHistoryData();
    }

    @FXML
    private void handleClearHistoryFilters() {
        histSearchField.clear();
        histStatusFilter.setValue("All");
        histFromDate.setValue(null);
        histToDate.setValue(null);
        histReasonFilter.setValue("All reasons");
        discrepanciesOnlyCheck.setSelected(false);
        loadHistoryData();
    }

    private void updateCountSummary() {
        int total = countingRows.size();
        long matched = countingRows.stream().filter(r -> r.getDiscrepancyQty() == 0).count();
        long shortages = countingRows.stream().filter(r -> r.getDiscrepancyQty() < 0).count();
        long surpluses = countingRows.stream().filter(r -> r.getDiscrepancyQty() > 0).count();
        int netVar = countingRows.stream().mapToInt(StocktakeRowItem::getDiscrepancyQty).sum();

        countSummaryLabel.setText(String.format(
                "Batches: %d  |  Matched: %d  |  Shortages: %d  |  Surpluses: %d  |  Net Variance: %s%d",
                total, matched, shortages, surpluses, netVar > 0 ? "+" : "", netVar
        ));
    }

    private void showEvidenceDialog(StocktakeDetailView item) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Evidence Image");
        String reason = item.getAdjustmentReason();
        dialog.setHeaderText("Batch " + item.getBatchNumber() + " — Reason: "
                + (reason == null || reason.isBlank() ? "—" : reason));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.setResizable(true);
        if (countingTable != null && countingTable.getScene() != null) {
            dialog.initOwner(countingTable.getScene().getWindow());
        }

        VBox content = new VBox(12);
        content.setPadding(new Insets(8, 4, 4, 4));
        content.setPrefWidth(560);

        String url = item.getImageUrl() == null ? "" : item.getImageUrl().trim();
        Label pathLbl = new Label(url);
        pathLbl.setWrapText(true);
        pathLbl.setMaxWidth(540);
        pathLbl.getStyleClass().add("text-secondary");
        content.getChildren().add(pathLbl);

        File f = new File(url);
        boolean isLocalFile = f.isFile();
        boolean isRemoteUrl = url.startsWith("http://") || url.startsWith("https://") || url.startsWith("file:/");

        if (!isLocalFile && !isRemoteUrl) {
            Label err = new Label("Unable to preview image directly. Please verify the path/URL above.");
            err.setWrapText(true);
            err.getStyleClass().add("text-error");
            content.getChildren().add(err);
        } else {
            try {
                String imgUri = isLocalFile ? f.toURI().toString() : url;
                // Load local files synchronously so the dialog sizes to the full image before showing.
                Image image = new Image(imgUri, 540, 420, true, true, !isLocalFile);

                StackPane imageContainer = new StackPane();
                imageContainer.setAlignment(Pos.CENTER);

                if (image.isError()) {
                    Label err = new Label("Unable to preview image directly. Please verify the path/URL above.");
                    err.setWrapText(true);
                    err.getStyleClass().add("text-error");
                    imageContainer.getChildren().add(err);
                } else {
                    ImageView iv = new ImageView(image);
                    iv.setPreserveRatio(true);
                    imageContainer.getChildren().add(iv);

                    Runnable resizeDialog = () -> Platform.runLater(() -> {
                        if (dialog.getDialogPane().getScene() != null
                                && dialog.getDialogPane().getScene().getWindow() != null) {
                            dialog.getDialogPane().getScene().getWindow().sizeToScene();
                        }
                    });

                    if (!isLocalFile) {
                        Label loadingLbl = new Label("Loading image...");
                        loadingLbl.getStyleClass().add("text-secondary");
                        imageContainer.getChildren().add(loadingLbl);

                        image.progressProperty().addListener((obs, oldVal, newVal) -> {
                            if (newVal.doubleValue() >= 1.0) {
                                imageContainer.getChildren().remove(loadingLbl);
                                resizeDialog.run();
                            }
                        });
                        image.errorProperty().addListener((obs, oldVal, newVal) -> {
                            if (Boolean.TRUE.equals(newVal)) {
                                Label err = new Label("Unable to preview image directly. Please verify the path/URL above.");
                                err.setWrapText(true);
                                err.getStyleClass().add("text-error");
                                imageContainer.getChildren().setAll(err);
                                resizeDialog.run();
                            }
                        });
                    }
                    dialog.setOnShown(e -> resizeDialog.run());
                }

                content.getChildren().add(imageContainer);
            } catch (Exception e) {
                Label err = new Label("Unable to preview image directly. Please verify the path/URL above.");
                err.setWrapText(true);
                err.getStyleClass().add("text-error");
                content.getChildren().add(err);
            }
        }

        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private <T> TableCell<T, Number> discrepancyCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    int val = item.intValue();
                    Label lbl = new Label((val > 0 ? "+" : "") + val);
                    if (val == 0) {
                        lbl.getStyleClass().add("badge-success");
                    } else if (val < 0) {
                        lbl.getStyleClass().add("badge-danger");
                    } else {
                        lbl.getStyleClass().add("badge-warning");
                    }
                    setText(null);
                    setGraphic(lbl);
                }
            }
        };
    }

    private <T> TableCell<T, String> statusBadgeCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label lbl = new Label(item);
                    lbl.getStyleClass().add(switch (item) {
                        case "Reconciled" -> "badge-success";
                        case "InProgress" -> "badge-info";
                        case "Cancelled" -> "badge-danger";
                        default -> "badge-neutral";
                    });
                    setText(null);
                    setGraphic(lbl);
                }
            }
        };
    }

    private void showInfo(String header, String content) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, content);
        a.setTitle("Stocktaking");
        a.setHeaderText(header);
        a.showAndWait();
    }

    private void showWarning(String header, String content) {
        Alert a = new Alert(Alert.AlertType.WARNING, content);
        a.setTitle("Stocktaking");
        a.setHeaderText(header);
        a.showAndWait();
    }

    private void showError(String content) {
        Alert a = new Alert(Alert.AlertType.ERROR, content);
        a.setTitle("Stocktaking Error");
        a.setHeaderText("Operation Failed");
        a.showAndWait();
    }
}
