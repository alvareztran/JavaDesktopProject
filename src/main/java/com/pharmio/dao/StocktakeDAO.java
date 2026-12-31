package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.StocktakeDetailView;
import com.pharmio.model.StocktakeRowItem;
import com.pharmio.model.StocktakeSessionView;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * JDBC DAO for Stocktake sessions, StocktakeDetail lines, Inventory Reconciliation, and History Reports.
 */
public class StocktakeDAO {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public String generateNextStocktakeCode() throws SQLException {
        int year = LocalDate.now().getYear();
        String prefix = "STK-" + year + "-";
        String sql = "SELECT COUNT(*) FROM Stocktake WHERE stocktake_code LIKE ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                int next = (rs.next() ? rs.getInt(1) : 0) + 1;
                return String.format("%s%03d", prefix, next);
            }
        }
    }

    /**
     * Atomically creates a Stocktake session (status='InProgress') and its StocktakeDetail rows.
     */
    public String createStocktake(int staffId, String stocktakeCode, LocalDateTime stocktakeDate,
                                  String notes, List<StocktakeRowItem> rows) throws SQLException {
        String insertHeaderSql = """
                INSERT INTO Stocktake (employee_id, stocktake_code, stocktake_date, status, notes)
                VALUES (?, ?, ?, 'InProgress', ?)
                """;
        String insertDetailSql = """
                INSERT INTO StocktakeDetail (stocktake_id, batch_id, system_qty, physical_qty, adjustment_reason, image_url)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String actualCode = (stocktakeCode == null || stocktakeCode.isBlank())
                        ? generateUniqueCodeInTx(conn)
                        : stocktakeCode;

                int stocktakeId;
                try (PreparedStatement ps = conn.prepareStatement(insertHeaderSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, staffId);
                    ps.setString(2, actualCode);
                    ps.setTimestamp(3, Timestamp.valueOf(stocktakeDate != null ? stocktakeDate : LocalDateTime.now()));
                    if (notes == null || notes.isBlank()) {
                        ps.setNull(4, Types.NVARCHAR);
                    } else {
                        ps.setString(4, notes.trim());
                    }
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve generated stocktake_id.");
                        }
                        stocktakeId = keys.getInt(1);
                    }
                }

                try (PreparedStatement ps = conn.prepareStatement(insertDetailSql)) {
                    for (StocktakeRowItem row : rows) {
                        ps.setInt(1, stocktakeId);
                        ps.setInt(2, row.getBatchId());
                        ps.setInt(3, row.getSystemQty());
                        ps.setInt(4, row.getPhysicalQty());
                        String reason = row.getAdjustmentReason();
                        if (reason == null || reason.isBlank()) {
                            ps.setNull(5, Types.NVARCHAR);
                        } else {
                            ps.setString(5, reason.trim());
                        }
                        String img = row.getImageUrl();
                        if (img == null || img.isBlank()) {
                            ps.setNull(6, Types.NVARCHAR);
                        } else {
                            ps.setString(6, img.trim());
                        }
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                conn.commit();
                return actualCode;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private String generateUniqueCodeInTx(Connection conn) throws SQLException {
        int year = LocalDate.now().getYear();
        String prefix = "STK-" + year + "-";
        int seq = 1;
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM Stocktake WHERE stocktake_code LIKE ?")) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    seq = rs.getInt(1) + 1;
                }
            }
        }
        String checkSql = "SELECT COUNT(*) FROM Stocktake WHERE stocktake_code = ?";
        while (true) {
            String candidate = String.format("%s%03d", prefix, seq);
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setString(1, candidate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || rs.getInt(1) == 0) {
                        return candidate;
                    }
                }
            }
            seq++;
        }
    }

    public List<StocktakeSessionView> findStocktakeSessions(String statusFilter, LocalDate fromDate,
                                                            LocalDate toDate, String searchQuery) throws SQLException {
        return findStocktakeSessions(statusFilter, fromDate, toDate, searchQuery, null);
    }

    public List<StocktakeSessionView> findStocktakeSessions(String statusFilter, LocalDate fromDate,
                                                            LocalDate toDate, String searchQuery,
                                                            String adjustmentReason) throws SQLException {
        List<StocktakeSessionView> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT st.stocktake_id, st.stocktake_code, st.stocktake_date, st.employee_id,
                       sf.full_name AS staff_name, st.status, st.notes,
                       COUNT(d.stocktake_detail_id) AS total_batches,
                       SUM(CASE WHEN d.discrepancy_qty <> 0 THEN 1 ELSE 0 END) AS discrepancy_lines,
                       ISNULL(SUM(d.discrepancy_qty), 0) AS net_variance
                FROM Stocktake st
                JOIN Employees sf ON st.employee_id = sf.employee_id
                LEFT JOIN StocktakeDetail d ON st.stocktake_id = d.stocktake_id
                WHERE 1 = 1
                """);

        List<Object> params = new ArrayList<>();
        if (statusFilter != null && !statusFilter.isBlank() && !"All".equalsIgnoreCase(statusFilter)) {
            sql.append(" AND st.status = ?");
            params.add(statusFilter);
        }
        if (fromDate != null) {
            sql.append(" AND CAST(st.stocktake_date AS DATE) >= ?");
            params.add(Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sql.append(" AND CAST(st.stocktake_date AS DATE) <= ?");
            params.add(Date.valueOf(toDate));
        }
        if (searchQuery != null && !searchQuery.isBlank()) {
            String like = "%" + searchQuery.trim() + "%";
            sql.append("""
                     AND (
                        st.stocktake_code LIKE ?
                        OR sf.full_name LIKE ?
                        OR ISNULL(st.notes, '') LIKE ?
                        OR EXISTS (
                            SELECT 1 FROM StocktakeDetail d2
                            JOIN Batch b2 ON d2.batch_id = b2.batch_id
                            LEFT JOIN Medicine m2 ON b2.medicine_id = m2.medicine_id
                            LEFT JOIN DietarySupplement ds2 ON b2.supplement_id = ds2.supplement_id
                            WHERE d2.stocktake_id = st.stocktake_id
                              AND (b2.batch_number LIKE ? OR m2.medicine_name LIKE ? OR m2.medicine_code LIKE ?
                                   OR ds2.supplement_name LIKE ? OR ds2.supplement_code LIKE ?)
                        )
                     )
                    """);
            for (int i = 0; i < 8; i++) {
                params.add(like);
            }
        }
        if (adjustmentReason != null && !adjustmentReason.isBlank()) {
            sql.append("""
                     AND EXISTS (
                        SELECT 1 FROM StocktakeDetail dr
                        WHERE dr.stocktake_id = st.stocktake_id
                          AND dr.adjustment_reason = ?
                     )
                    """);
            params.add(adjustmentReason);
        }
        sql.append("""
                GROUP BY st.stocktake_id, st.stocktake_code, st.stocktake_date, st.employee_id,
                         sf.full_name, st.status, st.notes
                ORDER BY st.stocktake_date DESC, st.stocktake_id DESC
                """);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("stocktake_date");
                    String dateStr = ts != null ? ts.toLocalDateTime().format(DT_FMT) : "";
                    list.add(new StocktakeSessionView(
                            rs.getInt("stocktake_id"),
                            rs.getString("stocktake_code"),
                            dateStr,
                            rs.getInt("employee_id"),
                            rs.getString("staff_name"),
                            rs.getString("status"),
                            rs.getString("notes"),
                            rs.getInt("total_batches"),
                            rs.getInt("discrepancy_lines"),
                            rs.getInt("net_variance")
                    ));
                }
            }
        }
        return list;
    }

    public List<StocktakeDetailView> findStocktakeDetails(int stocktakeId) throws SQLException {
        List<StocktakeDetailView> list = new ArrayList<>();
        String sql = """
                SELECT d.stocktake_detail_id, d.stocktake_id, d.batch_id,
                       CASE WHEN b.medicine_id IS NOT NULL THEN 'Medicine' ELSE 'DietarySupplement' END AS product_type,
                       COALESCE(m.medicine_code, ds.supplement_code) AS product_code,
                       COALESCE(m.medicine_name, ds.supplement_name) AS product_name,
                       COALESCE(m.unit, ds.unit) AS unit,
                       b.batch_number, b.expiry_date,
                       d.system_qty, d.physical_qty, d.discrepancy_qty,
                       d.adjustment_reason, d.image_url
                FROM StocktakeDetail d
                JOIN Batch b ON d.batch_id = b.batch_id
                LEFT JOIN Medicine m ON b.medicine_id = m.medicine_id
                LEFT JOIN DietarySupplement ds ON b.supplement_id = ds.supplement_id
                WHERE d.stocktake_id = ?
                ORDER BY d.stocktake_detail_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stocktakeId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date exp = rs.getDate("expiry_date");
                    list.add(new StocktakeDetailView(
                            rs.getInt("stocktake_detail_id"),
                            rs.getInt("stocktake_id"),
                            rs.getInt("batch_id"),
                            rs.getString("product_type"),
                            rs.getString("product_code"),
                            rs.getString("product_name"),
                            rs.getString("unit"),
                            rs.getString("batch_number"),
                            exp != null ? exp.toLocalDate().toString() : "",
                            rs.getInt("system_qty"),
                            rs.getInt("physical_qty"),
                            rs.getInt("discrepancy_qty"),
                            rs.getString("adjustment_reason"),
                            rs.getString("image_url")
                    ));
                }
            }
        }
        return list;
    }

    /**
     * Counts discrepancy lines by adjustment reason for the stocktake sessions currently on screen.
     */
    public Map<String, Integer> countAdjustmentReasons(List<Integer> stocktakeIds, String adjustmentReason) throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (stocktakeIds == null || stocktakeIds.isEmpty()) {
            return counts;
        }
        String placeholders = stocktakeIds.stream().map(id -> "?").collect(Collectors.joining(","));
        StringBuilder sql = new StringBuilder("""
                SELECT ISNULL(NULLIF(LTRIM(RTRIM(d.adjustment_reason)), ''), 'None') AS reason,
                       COUNT(*) AS line_count
                FROM StocktakeDetail d
                WHERE d.discrepancy_qty <> 0
                  AND d.stocktake_id IN (
                """);
        sql.append(placeholders).append(")");
        List<Object> params = new ArrayList<>(stocktakeIds);
        if (adjustmentReason != null && !adjustmentReason.isBlank()) {
            sql.append(" AND d.adjustment_reason = ?");
            params.add(adjustmentReason);
        }
        sql.append(" GROUP BY ISNULL(NULLIF(LTRIM(RTRIM(d.adjustment_reason)), ''), 'None')");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    counts.put(rs.getString("reason"), rs.getInt("line_count"));
                }
            }
        }
        return counts;
    }

    /**
     * Reconciles an InProgress stocktake session atomically:
     * updates Batch.quantity_in_stock = physical_qty and batch_status, then sets Stocktake.status = 'Reconciled'.
     */
    public int reconcileStocktake(int stocktakeId, int nearExpiryDays) throws SQLException {
        String checkStatusSql = "SELECT status FROM Stocktake WHERE stocktake_id = ?";
        String selectDetailsSql = """
                SELECT d.batch_id, d.physical_qty, b.expiry_date
                FROM StocktakeDetail d
                JOIN Batch b ON d.batch_id = b.batch_id
                WHERE d.stocktake_id = ?
                """;
        String updateBatchSql = "UPDATE Batch SET quantity_in_stock = ?, batch_status = ? WHERE batch_id = ?";
        String updateStocktakeSql = "UPDATE Stocktake SET status = 'Reconciled' WHERE stocktake_id = ? AND status = 'InProgress'";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(checkStatusSql)) {
                    ps.setInt(1, stocktakeId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Stocktake session not found.");
                        }
                        String status = rs.getString("status");
                        if (!"InProgress".equals(status)) {
                            throw new SQLException("Only 'InProgress' stocktake sessions can be reconciled. Current status: " + status);
                        }
                    }
                }

                int updatedCount = 0;
                try (PreparedStatement sel = conn.prepareStatement(selectDetailsSql);
                     PreparedStatement upd = conn.prepareStatement(updateBatchSql)) {
                    sel.setInt(1, stocktakeId);
                    try (ResultSet rs = sel.executeQuery()) {
                        while (rs.next()) {
                            int batchId = rs.getInt("batch_id");
                            int physicalQty = rs.getInt("physical_qty");
                            Date expSql = rs.getDate("expiry_date");
                            LocalDate exp = expSql != null ? expSql.toLocalDate() : null;
                            String newBatchStatus = BatchImportDAO.computeBatchStatus(physicalQty, exp, nearExpiryDays);

                            upd.setInt(1, physicalQty);
                            upd.setString(2, newBatchStatus);
                            upd.setInt(3, batchId);
                            upd.addBatch();
                            updatedCount++;
                        }
                    }
                    upd.executeBatch();
                }

                try (PreparedStatement ps = conn.prepareStatement(updateStocktakeSql)) {
                    ps.setInt(1, stocktakeId);
                    int affected = ps.executeUpdate();
                    if (affected == 0) {
                        throw new SQLException("Stocktake session could not be reconciled (status may have changed).");
                    }
                }

                conn.commit();
                return updatedCount;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void cancelStocktake(int stocktakeId) throws SQLException {
        String sql = "UPDATE Stocktake SET status = 'Cancelled' WHERE stocktake_id = ? AND status = 'InProgress'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stocktakeId);
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Only 'InProgress' stocktake sessions can be cancelled.");
            }
        }
    }
}
