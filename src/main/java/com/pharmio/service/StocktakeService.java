package com.pharmio.service;

import com.pharmio.dao.BatchImportDAO;
import com.pharmio.dao.StocktakeDAO;
import com.pharmio.model.BatchAlertView;
import com.pharmio.model.StocktakeDetailView;
import com.pharmio.model.StocktakeRowItem;
import com.pharmio.model.StocktakeSessionView;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Business logic and validation for Stocktaking & Inventory Reconciliation (UC12).
 */
public class StocktakeService {

    public static final List<String> ADJUSTMENT_REASONS = List.of(
            "Damaged", "Expired", "Loss", "CountError", "Other"
    );
    private static final Set<String> VALID_REASONS = Set.copyOf(ADJUSTMENT_REASONS);

    private final StocktakeDAO stocktakeDAO;
    private final BatchImportDAO batchDAO;

    public StocktakeService() {
        this.stocktakeDAO = new StocktakeDAO();
        this.batchDAO = new BatchImportDAO();
    }

    public String generateNextStocktakeCode() throws SQLException {
        return stocktakeDAO.generateNextStocktakeCode();
    }

    public List<BatchAlertView> getAvailableBatches(int nearExpiryDays) throws SQLException {
        return batchDAO.findAllBatchesWithAlerts(Math.max(1, nearExpiryDays));
    }

    public List<StocktakeSessionView> getSessions(String statusFilter, LocalDate fromDate,
                                                  LocalDate toDate, String searchQuery) throws SQLException {
        return getSessions(statusFilter, fromDate, toDate, searchQuery, null);
    }

    public List<StocktakeSessionView> getSessions(String statusFilter, LocalDate fromDate,
                                                  LocalDate toDate, String searchQuery,
                                                  String adjustmentReason) throws SQLException {
        return stocktakeDAO.findStocktakeSessions(statusFilter, fromDate, toDate, searchQuery, adjustmentReason);
    }

    public List<StocktakeDetailView> getSessionDetails(int stocktakeId) throws SQLException {
        return stocktakeDAO.findStocktakeDetails(stocktakeId);
    }

    public Map<String, Integer> countAdjustmentReasons(List<Integer> stocktakeIds, String adjustmentReason) throws SQLException {
        return stocktakeDAO.countAdjustmentReasons(stocktakeIds, adjustmentReason);
    }

    /**
     * Validates all counted lines according to BR-16 and persists a new InProgress stocktake session.
     */
    public String saveStocktake(int staffId, String stocktakeCode, LocalDate date,
                                String notes, List<StocktakeRowItem> rows) throws SQLException {
        if (staffId <= 0) {
            throw new IllegalArgumentException("Unable to determine the logged-in staff account. Please sign in again.");
        }
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("Please select at least one batch to count.");
        }

        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            StocktakeRowItem row = rows.get(i);
            String label = "Row " + (i + 1) + " (" + row.getBatchNumber() + ")";
            if (row.getPhysicalQty() < 0) {
                errors.add(label + ": Physical quantity cannot be negative.");
            }
            int diff = row.getPhysicalQty() - row.getSystemQty();
            if (diff != 0) {
                String reason = row.getAdjustmentReason();
                if (reason == null || reason.isBlank() || !VALID_REASONS.contains(reason)) {
                    errors.add(label + ": Adjustment reason is required when discrepancy (" + diff + ") is detected.");
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("Validation failed:\n- " + String.join("\n- ", errors));
        }

        LocalDateTime sessionDateTime = (date != null ? date : LocalDate.now())
                .atTime(LocalDateTime.now().toLocalTime().withNano(0));
        return stocktakeDAO.createStocktake(staffId, stocktakeCode, sessionDateTime, notes, rows);
    }

    /**
     * Reconciles an InProgress stocktake session (BR-17).
     */
    public int reconcileSession(StocktakeSessionView session, int nearExpiryDays) throws SQLException {
        if (session == null) {
            throw new IllegalArgumentException("Please select a stocktake session to reconcile.");
        }
        if (!"InProgress".equals(session.getStatus())) {
            throw new IllegalArgumentException("This stocktake session is already '" + session.getStatus()
                    + "' and cannot be reconciled again.");
        }
        return stocktakeDAO.reconcileStocktake(session.getStocktakeId(), Math.max(1, nearExpiryDays));
    }

    public void cancelSession(StocktakeSessionView session) throws SQLException {
        if (session == null) {
            throw new IllegalArgumentException("Please select a stocktake session to cancel.");
        }
        if (!"InProgress".equals(session.getStatus())) {
            throw new IllegalArgumentException("Only 'InProgress' sessions can be cancelled.");
        }
        stocktakeDAO.cancelStocktake(session.getStocktakeId());
    }
}
