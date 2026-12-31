package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.BatchAlertView;
import com.pharmio.model.ImportDetailView;
import com.pharmio.model.ImportReceiptView;
import com.pharmio.model.ImportRowItem;
import com.pharmio.model.ProductOption;
import com.pharmio.model.RestockReportView;
import com.pharmio.model.Supplier;

import java.math.BigDecimal;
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
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC DAO for Batch Import Receipts, Inventory Queries, Expiration Alerts, and Restocking Reports.
 */
public class BatchImportDAO {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Computes standard Pharmio batch status matching CK_Batch_Status in database/db.sql.
     */
    public static String computeBatchStatus(int quantityInStock, LocalDate expiryDate, int nearExpiryDays) {
        if (quantityInStock <= 0) {
            return "OutOfStock";
        }
        LocalDate today = LocalDate.now();
        if (expiryDate != null && !expiryDate.isAfter(today)) {
            return "Expired";
        }
        if (expiryDate != null && !expiryDate.isAfter(today.plusDays(nearExpiryDays))) {
            return "NearExpiry";
        }
        return "Valid";
    }

    public List<ProductOption> findActiveProducts() throws SQLException {
        List<ProductOption> products = new ArrayList<>();
        String sql = """
                SELECT 'Medicine' AS product_type, m.medicine_id AS product_id, m.medicine_code AS product_code,
                       m.medicine_name AS product_name, c.category_name, m.unit, m.min_stock_level
                FROM Medicine m
                JOIN Category c ON m.category_id = c.category_id
                WHERE m.status = 1
                UNION ALL
                SELECT 'DietarySupplement' AS product_type, d.supplement_id AS product_id, d.supplement_code AS product_code,
                       d.supplement_name AS product_name, c.category_name, d.unit, d.min_stock_level
                FROM DietarySupplement d
                JOIN Category c ON d.category_id = c.category_id
                WHERE d.status = 1
                ORDER BY product_type DESC, product_code ASC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                products.add(new ProductOption(
                        rs.getString("product_type"),
                        rs.getInt("product_id"),
                        rs.getString("product_code"),
                        rs.getString("product_name"),
                        rs.getString("category_name"),
                        rs.getString("unit"),
                        rs.getInt("min_stock_level")
                ));
            }
        }
        return products;
    }

    public List<Supplier> findActiveSuppliers() throws SQLException {
        List<Supplier> list = new ArrayList<>();
        String sql = """
                SELECT supplier_id, supplier_name, contact_person, phone, email, address, status
                FROM Supplier
                WHERE status = 1
                ORDER BY supplier_name
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Supplier(
                        String.valueOf(rs.getInt("supplier_id")),
                        rs.getString("supplier_name"),
                        rs.getString("contact_person") != null ? rs.getString("contact_person") : "",
                        rs.getString("phone"),
                        rs.getString("email") != null ? rs.getString("email") : "",
                        rs.getString("address") != null ? rs.getString("address") : "",
                        "Active",
                        List.of()
                ));
            }
        }
        return list;
    }

    public List<String> findAllCategoryNames() throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT category_name FROM Category ORDER BY category_name";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("category_name"));
            }
        }
        return list;
    }

    public String generateNextImportCode() throws SQLException {
        int year = LocalDate.now().getYear();
        String prefix = "IMP-" + year + "-";
        String sql = "SELECT COUNT(*) FROM ImportReceipt WHERE import_code LIKE ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                int next = (rs.next() ? rs.getInt(1) : 0) + 1;
                return String.format("%s%03d", prefix, next);
            }
        }
    }

    public boolean isSupplierActive(int supplierId) throws SQLException {
        String sql = "SELECT status FROM Supplier WHERE supplier_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean("status");
            }
        }
    }

    /**
     * Atomically creates ImportReceipt, upserts Batch rows, and creates ImportDetail lines.
     */
    public String saveImportReceipt(int supplierId, int staffId, String importCode,
                                    LocalDateTime importDate, String importSource, String notes,
                                    List<ImportRowItem> rows, int nearExpiryDays) throws SQLException {
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (ImportRowItem row : rows) {
            totalAmount = totalAmount.add(row.getLineTotalDecimal());
        }

        String insertReceiptSql = """
                INSERT INTO ImportReceipt (supplier_id, employee_id, import_code, import_date, total_amount, import_source, notes, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'Completed')
                """;
        String findBatchMedSql = "SELECT batch_id, quantity_in_stock, expiry_date FROM Batch WHERE medicine_id = ? AND batch_number = ?";
        String findBatchSuppSql = "SELECT batch_id, quantity_in_stock, expiry_date FROM Batch WHERE supplement_id = ? AND batch_number = ?";
        String insertBatchSql = """
                INSERT INTO Batch (medicine_id, supplement_id, batch_number, mfg_date, expiry_date, quantity_in_stock, batch_status)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        String updateBatchSql = """
                UPDATE Batch
                SET quantity_in_stock = ?, mfg_date = ?, expiry_date = ?, batch_status = ?
                WHERE batch_id = ?
                """;
        String insertDetailSql = """
                INSERT INTO ImportDetail (import_id, batch_id, quantity_imported, unit_price)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Ensure unique import code in case of concurrent insert
                String actualCode = importCode;
                if (actualCode == null || actualCode.isBlank()) {
                    actualCode = generateUniqueCodeInTx(conn);
                }

                int importId;
                try (PreparedStatement ps = conn.prepareStatement(insertReceiptSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, supplierId);
                    ps.setInt(2, staffId);
                    ps.setString(3, actualCode);
                    ps.setTimestamp(4, Timestamp.valueOf(importDate != null ? importDate : LocalDateTime.now()));
                    ps.setBigDecimal(5, totalAmount);
                    ps.setString(6, importSource);
                    if (notes == null || notes.isBlank()) {
                        ps.setNull(7, Types.NVARCHAR);
                    } else {
                        ps.setString(7, notes.trim());
                    }
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve generated import_id.");
                        }
                        importId = keys.getInt(1);
                    }
                }

                for (ImportRowItem row : rows) {
                    boolean isMed = "Medicine".equals(row.getProductType());
                    Integer existingBatchId = null;
                    int existingQty = 0;

                    try (PreparedStatement ps = conn.prepareStatement(isMed ? findBatchMedSql : findBatchSuppSql)) {
                        ps.setInt(1, row.getProductId());
                        ps.setString(2, row.getBatchNumber().trim());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                existingBatchId = rs.getInt("batch_id");
                                existingQty = rs.getInt("quantity_in_stock");
                            }
                        }
                    }

                    int batchId;
                    if (existingBatchId != null) {
                        int newQty = existingQty + row.getQuantity();
                        String newStatus = computeBatchStatus(newQty, row.getExpiryDate(), nearExpiryDays);
                        try (PreparedStatement ps = conn.prepareStatement(updateBatchSql)) {
                            ps.setInt(1, newQty);
                            ps.setDate(2, Date.valueOf(row.getMfgDate()));
                            ps.setDate(3, Date.valueOf(row.getExpiryDate()));
                            ps.setString(4, newStatus);
                            ps.setInt(5, existingBatchId);
                            ps.executeUpdate();
                        }
                        batchId = existingBatchId;
                    } else {
                        String status = computeBatchStatus(row.getQuantity(), row.getExpiryDate(), nearExpiryDays);
                        try (PreparedStatement ps = conn.prepareStatement(insertBatchSql, Statement.RETURN_GENERATED_KEYS)) {
                            if (isMed) {
                                ps.setInt(1, row.getProductId());
                                ps.setNull(2, Types.INTEGER);
                            } else {
                                ps.setNull(1, Types.INTEGER);
                                ps.setInt(2, row.getProductId());
                            }
                            ps.setString(3, row.getBatchNumber().trim());
                            ps.setDate(4, Date.valueOf(row.getMfgDate()));
                            ps.setDate(5, Date.valueOf(row.getExpiryDate()));
                            ps.setInt(6, row.getQuantity());
                            ps.setString(7, status);
                            ps.executeUpdate();
                            try (ResultSet keys = ps.getGeneratedKeys()) {
                                if (!keys.next()) {
                                    throw new SQLException("Failed to retrieve generated batch_id.");
                                }
                                batchId = keys.getInt(1);
                            }
                        }
                    }

                    try (PreparedStatement ps = conn.prepareStatement(insertDetailSql)) {
                        ps.setInt(1, importId);
                        ps.setInt(2, batchId);
                        ps.setInt(3, row.getQuantity());
                        ps.setBigDecimal(4, BigDecimal.valueOf(row.getUnitPrice()));
                        ps.executeUpdate();
                    }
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
        String prefix = "IMP-" + year + "-";
        int seq = 1;
        String countSql = "SELECT COUNT(*) FROM ImportReceipt WHERE import_code LIKE ?";
        try (PreparedStatement ps = conn.prepareStatement(countSql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    seq = rs.getInt(1) + 1;
                }
            }
        }
        String checkSql = "SELECT COUNT(*) FROM ImportReceipt WHERE import_code = ?";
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

    public List<ImportReceiptView> findImportReceipts(LocalDate fromDate, LocalDate toDate,
                                                      Integer supplierId, String searchQuery) throws SQLException {
        return findImportReceipts(fromDate, toDate, supplierId, searchQuery, null, null, null);
    }

    public List<ImportReceiptView> findImportReceipts(LocalDate fromDate, LocalDate toDate,
                                                      Integer supplierId, String searchQuery,
                                                      String categoryName, String productName,
                                                      String productCode) throws SQLException {
        List<ImportReceiptView> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT r.import_id, r.import_code, r.import_date, r.supplier_id, sup.supplier_name,
                       st.full_name AS staff_name, r.import_source, r.total_amount, r.status, r.notes,
                       COUNT(d.import_detail_id) AS item_count,
                       ISNULL(SUM(d.quantity_imported), 0) AS total_units
                FROM ImportReceipt r
                JOIN Supplier sup ON r.supplier_id = sup.supplier_id
                JOIN Employees st ON r.employee_id = st.employee_id
                LEFT JOIN ImportDetail d ON r.import_id = d.import_id
                WHERE 1 = 1
                """);

        List<Object> params = new ArrayList<>();
        if (fromDate != null) {
            sql.append(" AND CAST(r.import_date AS DATE) >= ?");
            params.add(Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sql.append(" AND CAST(r.import_date AS DATE) <= ?");
            params.add(Date.valueOf(toDate));
        }
        if (supplierId != null && supplierId > 0) {
            sql.append(" AND r.supplier_id = ?");
            params.add(supplierId);
        }
        if (searchQuery != null && !searchQuery.isBlank()) {
            String like = "%" + searchQuery.trim() + "%";
            sql.append("""
                     AND (
                        r.import_code LIKE ?
                        OR sup.supplier_name LIKE ?
                        OR st.full_name LIKE ?
                        OR EXISTS (
                            SELECT 1 FROM ImportDetail d2
                            JOIN Batch b2 ON d2.batch_id = b2.batch_id
                            LEFT JOIN Medicine m2 ON b2.medicine_id = m2.medicine_id
                            LEFT JOIN DietarySupplement ds2 ON b2.supplement_id = ds2.supplement_id
                            WHERE d2.import_id = r.import_id
                              AND (b2.batch_number LIKE ? OR m2.medicine_name LIKE ? OR m2.medicine_code LIKE ?
                                   OR ds2.supplement_name LIKE ? OR ds2.supplement_code LIKE ?)
                        )
                     )
                    """);
            for (int i = 0; i < 8; i++) {
                params.add(like);
            }
        }
        boolean filterCategory = categoryName != null && !categoryName.isBlank()
                && !"All Categories".equalsIgnoreCase(categoryName);
        boolean filterName = productName != null && !productName.isBlank();
        boolean filterCode = productCode != null && !productCode.isBlank();
        if (filterCategory || filterName || filterCode) {
            sql.append("""
                     AND EXISTS (
                        SELECT 1 FROM ImportDetail dx
                        JOIN Batch bx ON dx.batch_id = bx.batch_id
                        LEFT JOIN Medicine mx ON bx.medicine_id = mx.medicine_id
                        LEFT JOIN DietarySupplement dsx ON bx.supplement_id = dsx.supplement_id
                        JOIN Category cx ON cx.category_id = COALESCE(mx.category_id, dsx.category_id)
                        WHERE dx.import_id = r.import_id
                    """);
            if (filterCategory) {
                sql.append(" AND cx.category_name = ?");
                params.add(categoryName.trim());
            }
            if (filterName) {
                sql.append(" AND COALESCE(mx.medicine_name, dsx.supplement_name) LIKE ?");
                params.add("%" + productName.trim() + "%");
            }
            if (filterCode) {
                sql.append(" AND COALESCE(mx.medicine_code, dsx.supplement_code) LIKE ?");
                params.add("%" + productCode.trim() + "%");
            }
            sql.append(")");
        }
        sql.append("""
                GROUP BY r.import_id, r.import_code, r.import_date, r.supplier_id, sup.supplier_name,
                         st.full_name, r.import_source, r.total_amount, r.status, r.notes
                ORDER BY r.import_date DESC, r.import_id DESC
                """);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("import_date");
                    String dateStr = ts != null ? ts.toLocalDateTime().format(DT_FMT) : "";
                    list.add(new ImportReceiptView(
                            rs.getInt("import_id"),
                            rs.getString("import_code"),
                            dateStr,
                            rs.getInt("supplier_id"),
                            rs.getString("supplier_name"),
                            rs.getString("staff_name"),
                            rs.getString("import_source"),
                            rs.getDouble("total_amount"),
                            rs.getString("status"),
                            rs.getString("notes"),
                            rs.getInt("item_count"),
                            rs.getInt("total_units")
                    ));
                }
            }
        }
        return list;
    }

    public List<ImportDetailView> findImportDetails(int importId) throws SQLException {
        List<ImportDetailView> list = new ArrayList<>();
        String sql = """
                SELECT d.import_detail_id, d.import_id, d.batch_id,
                       CASE WHEN b.medicine_id IS NOT NULL THEN 'Medicine' ELSE 'DietarySupplement' END AS product_type,
                       COALESCE(m.medicine_code, ds.supplement_code) AS product_code,
                       COALESCE(m.medicine_name, ds.supplement_name) AS product_name,
                       c.category_name,
                       COALESCE(m.unit, ds.unit) AS unit,
                       b.batch_number, b.mfg_date, b.expiry_date,
                       d.quantity_imported, d.unit_price, d.line_total,
                       b.quantity_in_stock, b.batch_status
                FROM ImportDetail d
                JOIN Batch b ON d.batch_id = b.batch_id
                LEFT JOIN Medicine m ON b.medicine_id = m.medicine_id
                LEFT JOIN DietarySupplement ds ON b.supplement_id = ds.supplement_id
                JOIN Category c ON c.category_id = COALESCE(m.category_id, ds.category_id)
                WHERE d.import_id = ?
                ORDER BY d.import_detail_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, importId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date mfg = rs.getDate("mfg_date");
                    Date exp = rs.getDate("expiry_date");
                    list.add(new ImportDetailView(
                            rs.getInt("import_detail_id"),
                            rs.getInt("import_id"),
                            rs.getInt("batch_id"),
                            rs.getString("product_type"),
                            rs.getString("product_code"),
                            rs.getString("product_name"),
                            rs.getString("category_name"),
                            rs.getString("unit"),
                            rs.getString("batch_number"),
                            mfg != null ? mfg.toLocalDate().toString() : "",
                            exp != null ? exp.toLocalDate().toString() : "",
                            rs.getInt("quantity_imported"),
                            rs.getDouble("unit_price"),
                            rs.getDouble("line_total"),
                            rs.getInt("quantity_in_stock"),
                            rs.getString("batch_status")
                    ));
                }
            }
        }
        return list;
    }

    public List<BatchAlertView> findAllBatchesWithAlerts(int nearExpiryDays) throws SQLException {
        List<BatchAlertView> list = new ArrayList<>();
        String sql = """
                SELECT b.batch_id,
                       CASE WHEN b.medicine_id IS NOT NULL THEN 'Medicine' ELSE 'DietarySupplement' END AS product_type,
                       COALESCE(b.medicine_id, b.supplement_id) AS product_id,
                       COALESCE(m.medicine_code, ds.supplement_code) AS product_code,
                       COALESCE(m.medicine_name, ds.supplement_name) AS product_name,
                       c.category_name,
                       COALESCE(m.unit, ds.unit) AS unit,
                       b.batch_number, b.mfg_date, b.expiry_date,
                       b.quantity_in_stock,
                       COALESCE(m.min_stock_level, ds.min_stock_level) AS min_stock_level,
                       b.batch_status
                FROM Batch b
                LEFT JOIN Medicine m ON b.medicine_id = m.medicine_id
                LEFT JOIN DietarySupplement ds ON b.supplement_id = ds.supplement_id
                JOIN Category c ON c.category_id = COALESCE(m.category_id, ds.category_id)
                ORDER BY b.expiry_date ASC, b.quantity_in_stock ASC
                """;
        LocalDate today = LocalDate.now();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date mfgSql = rs.getDate("mfg_date");
                Date expSql = rs.getDate("expiry_date");
                LocalDate mfg = mfgSql != null ? mfgSql.toLocalDate() : null;
                LocalDate exp = expSql != null ? expSql.toLocalDate() : null;
                int qty = rs.getInt("quantity_in_stock");
                int minStock = rs.getInt("min_stock_level");
                long daysLeft = exp != null ? ChronoUnit.DAYS.between(today, exp) : 0;
                String computedStatus = computeBatchStatus(qty, exp, nearExpiryDays);

                String alertLevel;
                if (qty <= 0) {
                    alertLevel = "OutOfStock";
                } else if (exp != null && !exp.isAfter(today)) {
                    alertLevel = "Expired";
                } else if (exp != null && !exp.isAfter(today.plusDays(nearExpiryDays))) {
                    alertLevel = "NearExpiry";
                } else if (qty <= minStock) {
                    alertLevel = "LowStock";
                } else {
                    alertLevel = "OK";
                }

                list.add(new BatchAlertView(
                        rs.getInt("batch_id"),
                        rs.getString("product_type"),
                        rs.getInt("product_id"),
                        rs.getString("product_code"),
                        rs.getString("product_name"),
                        rs.getString("category_name"),
                        rs.getString("unit"),
                        rs.getString("batch_number"),
                        mfg, exp, qty, minStock, computedStatus, daysLeft, alertLevel
                ));
            }
        }
        return list;
    }

    /**
     * Synchronizes Batch.batch_status in SQL Server with current date and configurable near-expiry threshold.
     */
    public void syncAllBatchStatuses(int nearExpiryDays) throws SQLException {
        String selectSql = "SELECT batch_id, quantity_in_stock, expiry_date, batch_status FROM Batch";
        String updateSql = "UPDATE Batch SET batch_status = ? WHERE batch_id = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement sel = conn.prepareStatement(selectSql);
                 ResultSet rs = sel.executeQuery();
                 PreparedStatement upd = conn.prepareStatement(updateSql)) {
                while (rs.next()) {
                    int batchId = rs.getInt("batch_id");
                    int qty = rs.getInt("quantity_in_stock");
                    Date expSql = rs.getDate("expiry_date");
                    String currentStatus = rs.getString("batch_status");
                    String newStatus = computeBatchStatus(qty, expSql != null ? expSql.toLocalDate() : null, nearExpiryDays);
                    if (!newStatus.equals(currentStatus)) {
                        upd.setString(1, newStatus);
                        upd.setInt(2, batchId);
                        upd.addBatch();
                    }
                }
                upd.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /**
     * Returns products whose total valid (non-expired) stock is less than or equal to min_stock_level.
     */
    public List<RestockReportView> findRestockReport() throws SQLException {
        List<RestockReportView> list = new ArrayList<>();
        String sql = """
                SELECT * FROM (
                    SELECT 'Medicine' AS product_type, m.medicine_id AS product_id, m.medicine_code AS product_code,
                           m.medicine_name AS product_name, c.category_name, m.unit, m.min_stock_level,
                           ISNULL((
                               SELECT SUM(b.quantity_in_stock)
                               FROM Batch b
                               WHERE b.medicine_id = m.medicine_id
                                 AND b.expiry_date > CAST(GETDATE() AS DATE)
                                 AND b.quantity_in_stock > 0
                           ), 0) AS valid_stock,
                           (
                               SELECT TOP 1 s.supplier_name
                               FROM ImportDetail id
                               JOIN ImportReceipt ir ON id.import_id = ir.import_id
                               JOIN Batch b ON id.batch_id = b.batch_id
                               JOIN Supplier s ON ir.supplier_id = s.supplier_id
                               WHERE b.medicine_id = m.medicine_id
                               ORDER BY ir.import_date DESC
                           ) AS preferred_supplier
                    FROM Medicine m
                    JOIN Category c ON m.category_id = c.category_id
                    WHERE m.status = 1
                    UNION ALL
                    SELECT 'DietarySupplement' AS product_type, d.supplement_id AS product_id, d.supplement_code AS product_code,
                           d.supplement_name AS product_name, c.category_name, d.unit, d.min_stock_level,
                           ISNULL((
                               SELECT SUM(b.quantity_in_stock)
                               FROM Batch b
                               WHERE b.supplement_id = d.supplement_id
                                 AND b.expiry_date > CAST(GETDATE() AS DATE)
                                 AND b.quantity_in_stock > 0
                           ), 0) AS valid_stock,
                           (
                               SELECT TOP 1 s.supplier_name
                               FROM ImportDetail id
                               JOIN ImportReceipt ir ON id.import_id = ir.import_id
                               JOIN Batch b ON id.batch_id = b.batch_id
                               JOIN Supplier s ON ir.supplier_id = s.supplier_id
                               WHERE b.supplement_id = d.supplement_id
                               ORDER BY ir.import_date DESC
                           ) AS preferred_supplier
                    FROM DietarySupplement d
                    JOIN Category c ON d.category_id = c.category_id
                    WHERE d.status = 1
                ) p
                WHERE p.valid_stock <= p.min_stock_level
                ORDER BY p.valid_stock ASC, (p.min_stock_level - p.valid_stock) DESC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new RestockReportView(
                        rs.getString("product_type"),
                        rs.getInt("product_id"),
                        rs.getString("product_code"),
                        rs.getString("product_name"),
                        rs.getString("category_name"),
                        rs.getString("unit"),
                        rs.getInt("valid_stock"),
                        rs.getInt("min_stock_level"),
                        rs.getString("preferred_supplier")
                ));
            }
        }
        return list;
    }

    public int getTotalCurrentStock() throws SQLException {
        String sql = "SELECT ISNULL(SUM(quantity_in_stock), 0) FROM Batch WHERE expiry_date > CAST(GETDATE() AS DATE)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
