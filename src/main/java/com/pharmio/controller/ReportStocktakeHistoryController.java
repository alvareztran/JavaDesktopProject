package com.pharmio.controller;

import com.pharmio.model.StocktakeDetailView;
import com.pharmio.model.StocktakeSessionView;
import com.pharmio.service.StocktakeService;
import com.pharmio.util.ReportCharts;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Stocktake history and adjustment-reason report for warehouse staff. */
public class ReportStocktakeHistoryController {

    private final StocktakeService service = new StocktakeService();

    @FXML private Label kpiSessions;
    @FXML private Label kpiDiscrepancies;
    @FXML private Label kpiVariance;
    @FXML private DatePicker fromDate;
    @FXML private DatePicker toDate;
    @FXML private ComboBox<String> reasonFilter;
    @FXML private BarChart<String, Number> dateChart;
    @FXML private Label dateEmpty;
    @FXML private PieChart reasonChart;
    @FXML private Label reasonEmpty;
    @FXML private TableView<StocktakeSessionView> sessionTable;
    @FXML private TableColumn<StocktakeSessionView, String> codeCol;
    @FXML private TableColumn<StocktakeSessionView, String> dateCol;
    @FXML private TableColumn<StocktakeSessionView, String> staffCol;
    @FXML private TableColumn<StocktakeSessionView, Number> linesCol;
    @FXML private TableColumn<StocktakeSessionView, Number> varianceCol;
    @FXML private TableColumn<StocktakeSessionView, String> statusCol;
    @FXML private Label detailLabel;
    @FXML private TableView<StocktakeDetailView> detailTable;
    @FXML private TableColumn<StocktakeDetailView, String> lineCodeCol;
    @FXML private TableColumn<StocktakeDetailView, String> lineNameCol;
    @FXML private TableColumn<StocktakeDetailView, String> lineBatchCol;
    @FXML private TableColumn<StocktakeDetailView, Number> lineDiffCol;
    @FXML private TableColumn<StocktakeDetailView, String> lineReasonCol;

    @FXML
    public void initialize() {
        ReportCharts.tilt(dateChart);
        reasonFilter.setItems(FXCollections.observableArrayList(
                "All reasons", "Damaged / Broken", "Expired", "Loss", "Count discrepancy"));
        reasonFilter.setValue("All reasons");
        codeCol.setCellValueFactory(c -> c.getValue().stocktakeCodeProperty());
        dateCol.setCellValueFactory(c -> c.getValue().stocktakeDateProperty());
        staffCol.setCellValueFactory(c -> c.getValue().staffNameProperty());
        linesCol.setCellValueFactory(c -> c.getValue().discrepancyLinesProperty());
        varianceCol.setCellValueFactory(c -> c.getValue().netVarianceProperty());
        statusCol.setCellValueFactory(c -> c.getValue().statusProperty());
        lineCodeCol.setCellValueFactory(c -> c.getValue().productCodeProperty());
        lineNameCol.setCellValueFactory(c -> c.getValue().productNameProperty());
        lineBatchCol.setCellValueFactory(c -> c.getValue().batchNumberProperty());
        lineDiffCol.setCellValueFactory(c -> c.getValue().discrepancyQtyProperty());
        lineReasonCol.setCellValueFactory(c -> c.getValue().adjustmentReasonProperty());
        sessionTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> showDetails(selected));
        load();
    }

    @FXML
    private void handleApply() {
        load();
    }

    @FXML
    private void handleClear() {
        fromDate.setValue(null);
        toDate.setValue(null);
        reasonFilter.setValue("All reasons");
        load();
    }

    private void load() {
        try {
            List<StocktakeSessionView> sessions = service.getSessions(
                    "All", fromDate.getValue(), toDate.getValue(), null, selectedReason());
            sessionTable.setItems(FXCollections.observableArrayList(sessions));
            int lines = sessions.stream().mapToInt(StocktakeSessionView::getDiscrepancyLines).sum();
            int variance = sessions.stream().mapToInt(StocktakeSessionView::getNetVariance).sum();
            kpiSessions.setText(String.valueOf(sessions.size()));
            kpiDiscrepancies.setText(String.valueOf(lines));
            kpiVariance.setText((variance > 0 ? "+" : "") + variance);
            renderCharts(sessions);
            detailTable.getItems().clear();
            detailLabel.setText("Select a stocktake to see adjustment lines.");
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private void renderCharts(List<StocktakeSessionView> sessions) {
        Map<String, Integer> linesByDate = new TreeMap<>();
        List<Integer> ids = new ArrayList<>();
        for (StocktakeSessionView session : sessions) {
            ids.add(session.getStocktakeId());
            if (session.getDiscrepancyLines() <= 0) {
                continue;
            }
            String day = session.getStocktakeDate();
            day = day != null && day.length() >= 10 ? day.substring(0, 10) : "Unknown";
            linesByDate.merge(day, session.getDiscrepancyLines(), Integer::sum);
        }
        ReportCharts.bar(dateChart, dateEmpty, "Discrepancy lines", ReportCharts.lastEntries(linesByDate, 12));

        Map<String, Integer> byReason = new LinkedHashMap<>();
        for (String reason : List.of("Damaged / Broken", "Expired", "Loss", "Count discrepancy", "Other")) {
            byReason.put(reason, 0);
        }
        try {
            service.countAdjustmentReasons(ids, selectedReason()).forEach((reason, count) ->
                    byReason.merge(reasonLabel(reason), count, Integer::sum));
            ReportCharts.pie(reasonChart, reasonEmpty, byReason);
        } catch (Exception e) {
            reasonChart.getData().clear();
            reasonChart.setVisible(false);
            reasonChart.setManaged(false);
            reasonEmpty.setText("Could not load adjustment reasons.");
            reasonEmpty.setVisible(true);
            reasonEmpty.setManaged(true);
        }
    }

    private void showDetails(StocktakeSessionView session) {
        if (session == null) {
            detailLabel.setText("Select a stocktake to see adjustment lines.");
            detailTable.getItems().clear();
            return;
        }
        try {
            String reason = selectedReason();
            List<StocktakeDetailView> lines = service.getSessionDetails(session.getStocktakeId()).stream()
                    .filter(line -> reason == null || reason.equals(line.getAdjustmentReason()))
                    .toList();
            detailLabel.setText(session.getStocktakeCode() + " — " + lines.size() + " line(s)");
            detailTable.setItems(FXCollections.observableArrayList(lines));
        } catch (Exception e) {
            showError(e.getMessage());
        }
    }

    private String selectedReason() {
        String label = reasonFilter.getValue();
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

    private static String reasonLabel(String reason) {
        if (reason == null || reason.isBlank() || "None".equals(reason)) {
            return "Unspecified";
        }
        return switch (reason) {
            case "Damaged" -> "Damaged / Broken";
            case "CountError" -> "Count discrepancy";
            default -> reason;
        };
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setTitle("Stocktake Report");
        alert.setHeaderText("Could not load the report");
        alert.showAndWait();
    }
}
