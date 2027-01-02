package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.sales.InvoiceItemView;
import com.pharmio.model.sales.ReturnItemView;
import com.pharmio.model.sales.ReturnRecordView;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC DAO for Return Management (ReturnReceipt, ReturnDetail, stock restocking, and Invoice status updates).
 */
public class ReturnDAO {

    private static final DateTimeFormatter CODE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public List<ReturnRecordView> searchReturns(String keyword, LocalDate fromDate, LocalDate toDate, String statusFilter)
            throws SQLException {
        List<ReturnRecordView> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT r.return_id, r.invoice_id, r.return_code, i.invoice_code, r.return_date,
                       c.full_name AS customer_name, s.full_name AS staff_name,
                       r.return_reason, r.refund_amount, r.refund_method, r.status,
                       ISNULL(dt.total_qty, 0) AS total_items
                FROM ReturnReceipt r
                JOIN Invoice i ON r.invoice_id = i.invoice_id
                LEFT JOIN Customer c ON i.customer_id = c.customer_id
                JOIN Employee s ON r.employee_id = s.employee_id
                LEFT JOIN (
                    SELECT return_id, SUM(quantity_returned) AS total_qty
                    FROM ReturnDetail
                    GROUP BY return_id
                ) dt ON r.return_id = dt.return_id
                WHERE 1 = 1
                """);

        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (r.return_code LIKE ? OR i.invoice_code LIKE ? OR ISNULL(c.full_name, N'Walk-in Customer') LIKE ? OR r.return_reason LIKE ?)");
            String kw = "%" + keyword.trim() + "%";
            for (int k = 0; k < 4; k++) params.add(kw);
        }
        if (fromDate != null) {
            sql.append(" AND CAST(r.return_date AS DATE) >= ?");
            params.add(java.sql.Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sql.append(" AND CAST(r.return_date AS DATE) <= ?");
            params.add(java.sql.Date.valueOf(toDate));
        }
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equals(statusFilter)) {
            sql.append(" AND r.status = ?");
            params.add(statusFilter);
        }
        sql.append(" ORDER BY r.return_date DESC, r.return_id DESC");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("return_date");
                    list.add(new ReturnRecordView(
                            rs.getInt("return_id"),
                            rs.getInt("invoice_id"),
                            rs.getString("return_code"),
                            rs.getString("invoice_code"),
                            ts != null ? ts.toLocalDateTime() : LocalDateTime.now(),
                            rs.getString("customer_name"),
                            rs.getString("staff_name"),
                            rs.getString("return_reason"),
                            rs.getBigDecimal("refund_amount"),
                            rs.getString("refund_method"),
                            rs.getString("status"),
                            rs.getInt("total_items")
                    ));
                }
            }
        }
        return list;
    }

    public List<ReturnItemView> findReturnItems(int returnId) throws SQLException {
        List<ReturnItemView> list = new ArrayList<>();
        String sql = """
                SELECT COALESCE(m.medicine_code, ds.supplement_code) AS product_code,
                       COALESCE(m.medicine_name, ds.supplement_name) AS product_name,
                       b.batch_number,
                       rd.quantity_returned,
                       rd.refund_unit_price,
                       rd.item_condition
                FROM ReturnDetail rd
                JOIN InvoiceDetail id ON rd.invoice_detail_id = id.invoice_detail_id
                JOIN Batch b ON id.batch_id = b.batch_id
                LEFT JOIN Medicine m ON b.medicine_id = m.medicine_id
                LEFT JOIN DietarySupplement ds ON b.supplement_id = ds.supplement_id
                WHERE rd.return_id = ?
                ORDER BY rd.return_detail_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, returnId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new ReturnItemView(
                            rs.getString("product_code"),
                            rs.getString("product_name"),
                            rs.getString("batch_number"),
                            rs.getInt("quantity_returned"),
                            rs.getBigDecimal("refund_unit_price"),
                            rs.getString("item_condition")
                    ));
                }
            }
        }
        return list;
    }

    public boolean hasActiveReturnReceipt(int invoiceId) throws SQLException {
        String sql = "SELECT TOP 1 1 FROM ReturnReceipt WHERE invoice_id = ? AND status <> 'Rejected'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public BigDecimal findAlreadyRefundedAmount(int invoiceId) throws SQLException {
        String sql = "SELECT ISNULL(SUM(refund_amount), 0) FROM ReturnReceipt WHERE invoice_id = ? AND status <> 'Rejected'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    /**
     * Creates a ReturnReceipt + ReturnDetail rows atomically with server-side return eligibility enforcement.
     * When initialStatus is "Completed", restocks items marked "Restock" into Batch immediately.
     * Always recalculates Invoice.status (PartiallyReturned / FullyReturned).
     */
    public String createReturnReceipt(
            int invoiceId,
            String username,
            String returnReason,
            String refundMethod,
            String initialStatus,
            List<InvoiceItemView> itemsToReturn) throws SQLException {

        List<InvoiceItemView> selected = itemsToReturn.stream()
                .filter(i -> i.getReturnQuantity() > 0)
                .toList();
        if (selected.isEmpty()) {
            throw new SQLException("Please select at least 1 product with return quantity > 0.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Server-side UC10 Return Eligibility Check
                BigDecimal invoiceTotal;
                String paymentStatus;
                String invoiceStatus;
                LocalDate invoiceDate;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT total_amount, payment_status, status, invoice_date FROM Invoice WHERE invoice_id = ?")) {
                    ps.setInt(1, invoiceId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Original invoice #" + invoiceId + " does not exist.");
                        }
                        invoiceTotal = rs.getBigDecimal("total_amount");
                        paymentStatus = rs.getString("payment_status");
                        invoiceStatus = rs.getString("status");
                        Timestamp ts = rs.getTimestamp("invoice_date");
                        invoiceDate = ts != null ? ts.toLocalDateTime().toLocalDate() : LocalDate.now();
                    }
                }

                if ("FullyReturned".equalsIgnoreCase(invoiceStatus)
                        || "PartiallyReturned".equalsIgnoreCase(invoiceStatus)) {
                    throw new SQLException("This invoice has already been returned (status: " + invoiceStatus
                            + "). Each invoice can only be returned once.");
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM ReturnReceipt WHERE invoice_id = ? AND status <> 'Rejected'")) {
                    ps.setInt(1, invoiceId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new SQLException("This invoice already has a return receipt. Each invoice can only be returned once.");
                        }
                    }
                }
                if (!"Paid".equalsIgnoreCase(paymentStatus)) {
                    throw new SQLException("Only Paid invoices are eligible for return (current payment status: " + paymentStatus + ").");
                }
                long daysSince = ChronoUnit.DAYS.between(invoiceDate, LocalDate.now());
                if (daysSince > com.pharmio.service.ReturnEligibilityService.RETURN_WINDOW_DAYS) {
                    throw new SQLException("Invoice exceeds the " + com.pharmio.service.ReturnEligibilityService.RETURN_WINDOW_DAYS
                            + "-day return window (" + daysSince + " days since purchase).");
                }

                BigDecimal alreadyRefunded = BigDecimal.ZERO;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT ISNULL(SUM(refund_amount), 0) FROM ReturnReceipt WHERE invoice_id = ? AND status <> 'Rejected'")) {
                    ps.setInt(1, invoiceId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) alreadyRefunded = rs.getBigDecimal(1);
                    }
                }
                BigDecimal maxRefundable = invoiceTotal.subtract(alreadyRefunded).max(BigDecimal.ZERO);

                int staffId = resolveStaffId(conn, username);
                String returnCode = generateReturnCode(conn);

                BigDecimal totalRefund = BigDecimal.ZERO;
                for (InvoiceItemView item : selected) {
                    if (item.getReturnQuantity() > item.getRemainingReturnableQty()) {
                        throw new SQLException("Return quantity for '" + item.getProductName()
                                + "' exceeds remaining returnable quantity (" + item.getRemainingReturnableQty() + ").");
                    }
                    if (item.isBatchExpired() && "Restock".equalsIgnoreCase(item.getItemCondition())) {
                        throw new SQLException("Batch '" + item.getBatchNumber()
                                + "' has expired and cannot be restocked. Please choose 'Dispose'.");
                    }
                    totalRefund = totalRefund.add(item.getRefundSubtotal());
                }
                if (totalRefund.compareTo(maxRefundable) > 0) {
                    totalRefund = maxRefundable;
                }
                totalRefund = totalRefund.setScale(2, RoundingMode.HALF_UP);

                String insReceipt = """
                        INSERT INTO ReturnReceipt (invoice_id, employee_id, return_code, return_reason, refund_amount, refund_method, status)
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """;
                int returnId;
                try (PreparedStatement ps = conn.prepareStatement(insReceipt, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, invoiceId);
                    ps.setInt(2, staffId);
                    ps.setString(3, returnCode);
                    ps.setString(4, returnReason.trim());
                    ps.setBigDecimal(5, totalRefund);
                    ps.setString(6, refundMethod);
                    ps.setString(7, initialStatus);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        returnId = keys.getInt(1);
                    }
                }

                String insDetail = """
                        INSERT INTO ReturnDetail (return_id, invoice_detail_id, quantity_returned, refund_unit_price, item_condition)
                        VALUES (?, ?, ?, ?, ?)
                        """;
                try (PreparedStatement ps = conn.prepareStatement(insDetail)) {
                    for (InvoiceItemView item : selected) {
                        ps.setInt(1, returnId);
                        ps.setInt(2, item.getInvoiceDetailId());
                        ps.setInt(3, item.getReturnQuantity());
                        ps.setBigDecimal(4, item.getUnitPrice());
                        ps.setString(5, item.getItemCondition());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                if ("Completed".equals(initialStatus)) {
                    restockBatchForReturn(conn, returnId);
                }

                recalculateInvoiceStatus(conn, invoiceId);
                conn.commit();
                return returnCode;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Transitions a ReturnReceipt's status (Pending -> Approved/Completed/Rejected, Approved -> Completed/Rejected).
     * Automatically restocks eligible batches once when transitioning to Completed, and syncs Invoice.status.
     */
    public void updateReturnStatus(int returnId, String newStatus) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String currentStatus;
                int invoiceId;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT status, invoice_id FROM ReturnReceipt WHERE return_id = ?")) {
                    ps.setInt(1, returnId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Return receipt #" + returnId + " not found.");
                        }
                        currentStatus = rs.getString("status");
                        invoiceId = rs.getInt("invoice_id");
                    }
                }

                if (currentStatus.equals(newStatus)) {
                    conn.rollback();
                    return;
                }
                if ("Completed".equals(currentStatus) || "Rejected".equals(currentStatus)) {
                    throw new SQLException("Return receipt is already in a final state (" + currentStatus + ") and cannot be modified.");
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE ReturnReceipt SET status = ? WHERE return_id = ?")) {
                    ps.setString(1, newStatus);
                    ps.setInt(2, returnId);
                    ps.executeUpdate();
                }

                if ("Completed".equals(newStatus)) {
                    restockBatchForReturn(conn, returnId);
                }

                recalculateInvoiceStatus(conn, invoiceId);
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private void restockBatchForReturn(Connection conn, int returnId) throws SQLException {
        String sql = """
                SELECT id.batch_id, rd.quantity_returned
                FROM ReturnDetail rd
                JOIN InvoiceDetail id ON rd.invoice_detail_id = id.invoice_detail_id
                WHERE rd.return_id = ? AND rd.item_condition = 'Restock'
                """;
        String updateBatch = """
                UPDATE Batch
                SET quantity_in_stock = quantity_in_stock + ?,
                    batch_status = CASE
                        WHEN batch_status = 'OutOfStock' AND expiry_date > DATEADD(day, 90, CAST(GETDATE() AS DATE)) THEN N'Valid'
                        WHEN batch_status = 'OutOfStock' AND expiry_date > CAST(GETDATE() AS DATE) THEN N'NearExpiry'
                        ELSE batch_status
                    END
                WHERE batch_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql);
             PreparedStatement upd = conn.prepareStatement(updateBatch)) {
            ps.setInt(1, returnId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    upd.setInt(1, rs.getInt("quantity_returned"));
                    upd.setInt(2, rs.getInt("batch_id"));
                    upd.executeUpdate();
                }
            }
        }
    }

    private void recalculateInvoiceStatus(Connection conn, int invoiceId) throws SQLException {
        String sql = """
                SELECT
                    ISNULL((SELECT SUM(quantity) FROM InvoiceDetail WHERE invoice_id = ?), 0) AS bought_qty,
                    ISNULL((
                        SELECT SUM(rd.quantity_returned)
                        FROM ReturnDetail rd
                        JOIN ReturnReceipt rr ON rd.return_id = rr.return_id
                        WHERE rr.invoice_id = ? AND rr.status <> 'Rejected'
                    ), 0) AS returned_qty
                """;
        int bought = 0;
        int returned = 0;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            ps.setInt(2, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    bought = rs.getInt("bought_qty");
                    returned = rs.getInt("returned_qty");
                }
            }
        }
        String nextStatus;
        if (returned <= 0) {
            nextStatus = "Completed";
        } else if (returned >= bought) {
            nextStatus = "FullyReturned";
        } else {
            nextStatus = "PartiallyReturned";
        }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE Invoice SET status = ? WHERE invoice_id = ?")) {
            ps.setString(1, nextStatus);
            ps.setInt(2, invoiceId);
            ps.executeUpdate();
        }
    }

    private int resolveStaffId(Connection conn, String username) throws SQLException {
        if (username != null && !username.isBlank()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT employee_id FROM Account WHERE username = ?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt("employee_id");
                }
            }
        }
                try (PreparedStatement ps = conn.prepareStatement("SELECT TOP 1 employee_id FROM Employee ORDER BY employee_id");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt("employee_id");
        }
        throw new SQLException("Unable to determine staff member processing the return.");
    }

    private String generateReturnCode(Connection conn) throws SQLException {
        String datePart = LocalDate.now().format(CODE_DATE_FMT);
        String pattern = "RET-" + datePart + "-%";
        int seq = 1;
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM ReturnReceipt WHERE return_code LIKE ?")) {
            ps.setString(1, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) seq = rs.getInt(1) + 1;
            }
        }
        return String.format("RET-%s-%04d", datePart, seq);
    }
}
