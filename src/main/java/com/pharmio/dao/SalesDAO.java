package com.pharmio.dao;

import com.pharmio.config.DatabaseConnection;
import com.pharmio.model.sales.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * JDBC DAO for Pharmacist POS sales, product/stock lookup, prescriptions, and invoice history.
 */
public class SalesDAO {

    private static final DateTimeFormatter CODE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    public List<SellableProduct> findSellableProducts() throws SQLException {
        List<SellableProduct> list = new ArrayList<>();

        String medSql = """
                SELECT m.medicine_id, m.medicine_code, m.medicine_name, c.category_name,
                       m.brand, m.active_ingredient, m.unit, m.selling_price,
                       m.prescription_required, m.contraindications, m.drug_interactions, m.description,
                       ISNULL(b.total_stock, 0) AS total_stock,
                       b.nearest_expiry,
                       b.nearest_status
                FROM Medicine m
                JOIN Category c ON m.category_id = c.category_id
                LEFT JOIN (
                    SELECT medicine_id,
                           SUM(quantity_in_stock) AS total_stock,
                           MIN(expiry_date) AS nearest_expiry,
                           MIN(CASE WHEN batch_status = 'NearExpiry' THEN 'NearExpiry' ELSE 'Valid' END) AS nearest_status
                    FROM Batch
                    WHERE medicine_id IS NOT NULL
                      AND quantity_in_stock > 0
                      AND batch_status IN ('Valid', 'NearExpiry')
                      AND expiry_date > CAST(GETDATE() AS DATE)
                    GROUP BY medicine_id
                ) b ON m.medicine_id = b.medicine_id
                WHERE m.status = 1
                ORDER BY m.medicine_name
                """;

        String suppSql = """
                SELECT s.supplement_id, s.supplement_code, s.supplement_name, c.category_name,
                       s.brand, s.unit, s.selling_price, s.usage_warnings, s.health_benefits,
                       ISNULL(b.total_stock, 0) AS total_stock,
                       b.nearest_expiry,
                       b.nearest_status
                FROM DietarySupplement s
                JOIN Category c ON s.category_id = c.category_id
                LEFT JOIN (
                    SELECT supplement_id,
                           SUM(quantity_in_stock) AS total_stock,
                           MIN(expiry_date) AS nearest_expiry,
                           MIN(CASE WHEN batch_status = 'NearExpiry' THEN 'NearExpiry' ELSE 'Valid' END) AS nearest_status
                    FROM Batch
                    WHERE supplement_id IS NOT NULL
                      AND quantity_in_stock > 0
                      AND batch_status IN ('Valid', 'NearExpiry')
                      AND expiry_date > CAST(GETDATE() AS DATE)
                    GROUP BY supplement_id
                ) b ON s.supplement_id = b.supplement_id
                WHERE s.status = 1 AND s.approval_status = 'Approved'
                ORDER BY s.supplement_name
                """;

        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(medSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.sql.Date expSql = rs.getDate("nearest_expiry");
                    list.add(new SellableProduct(
                            rs.getInt("medicine_id"),
                            "Medicine",
                            rs.getString("medicine_code"),
                            rs.getString("medicine_name"),
                            rs.getString("category_name"),
                            rs.getString("brand"),
                            rs.getString("active_ingredient"),
                            rs.getString("unit"),
                            rs.getBigDecimal("selling_price"),
                            rs.getInt("total_stock"),
                            rs.getBoolean("prescription_required"),
                            rs.getString("contraindications"),
                            rs.getString("drug_interactions"),
                            "",
                            rs.getString("description"),
                            expSql != null ? expSql.toLocalDate() : null,
                            rs.getString("nearest_status")
                    ));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(suppSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.sql.Date expSql = rs.getDate("nearest_expiry");
                    list.add(new SellableProduct(
                            rs.getInt("supplement_id"),
                            "DietarySupplement",
                            rs.getString("supplement_code"),
                            rs.getString("supplement_name"),
                            rs.getString("category_name"),
                            rs.getString("brand"),
                            "Dietary Supplement",
                            rs.getString("unit"),
                            rs.getBigDecimal("selling_price"),
                            rs.getInt("total_stock"),
                            false,
                            "",
                            "",
                            rs.getString("usage_warnings"),
                            rs.getString("health_benefits"),
                            expSql != null ? expSql.toLocalDate() : null,
                            rs.getString("nearest_status")
                    ));
                }
            }
        }
        return list;
    }

    public List<SalesCustomerInfo> findAllCustomersWithSafetyInfo() throws SQLException {
        List<SalesCustomerInfo> list = new ArrayList<>();
        list.add(SalesCustomerInfo.walkInCustomer());
        String sql = """
                SELECT customer_id, full_name, phone, allergies, medical_history
                FROM Customer
                ORDER BY full_name
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new SalesCustomerInfo(
                        rs.getInt("customer_id"),
                        rs.getString("full_name"),
                        rs.getString("phone"),
                        rs.getString("allergies"),
                        rs.getString("medical_history")
                ));
            }
        }
        return list;
    }

    public List<PromotionOption> findActivePromotions() throws SQLException {
        List<PromotionOption> list = new ArrayList<>();
        list.add(PromotionOption.none());
        String sql = """
                SELECT promotion_id, promotion_code, program_name, discount_type,
                       discount_value, max_discount_amount, min_invoice_amount
                FROM Promotion
                WHERE status = 1
                  AND SYSDATETIME() BETWEEN start_date AND end_date
                ORDER BY promotion_code
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new PromotionOption(
                        rs.getInt("promotion_id"),
                        rs.getString("promotion_code"),
                        rs.getString("program_name"),
                        rs.getString("discount_type"),
                        rs.getBigDecimal("discount_value"),
                        rs.getBigDecimal("max_discount_amount"),
                        rs.getBigDecimal("min_invoice_amount")
                ));
            }
        }
        return list;
    }

    public int resolveStaffIdByUsername(String username) throws SQLException {
        String sql = "SELECT employee_id FROM Account WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("employee_id");
                }
            }
        }
        // Fallback: first active staff record
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT TOP 1 employee_id FROM Employees ORDER BY employee_id");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt("employee_id");
            }
        }
        throw new SQLException("No staff record found in the Staff table.");
    }

    /**
     * Completes a checkout transaction atomically:
     * - Resolves/creates WorkSchedule for the staff member
     * - Optionally saves Prescription + PrescriptionDetail
     * - Inserts Invoice + FEFO-allocated InvoiceDetail + InvoicePrescription
     * - Deducts stock in Batch (marking OutOfStock if quantity reaches 0)
     */
    public InvoiceSummary completeSale(
            String username,
            SalesCustomerInfo customer,
            List<SalesCartItem> cartItems,
            PromotionOption promotion,
            String paymentMethod,
            String transactionCode,
            BigDecimal cashReceived,
            boolean prescriptionMode,
            PrescriptionFormData prescriptionForm) throws SQLException {

        if (cartItems == null || cartItems.isEmpty()) {
            throw new SQLException("Shopping cart is empty.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int staffId = resolveStaffIdInConnection(conn, username);
                int scheduleId = resolveOrCreateScheduleId(conn, staffId);

                BigDecimal subtotal = BigDecimal.ZERO;
                for (SalesCartItem item : cartItems) {
                    subtotal = subtotal.add(item.getLineTotal());
                }
                subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);

                BigDecimal discountAmount = promotion != null
                        ? promotion.calculateDiscount(subtotal)
                        : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                BigDecimal totalAmount = subtotal.subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);

                Integer customerId = (customer != null && !customer.isWalkIn()) ? customer.getCustomerId() : null;
                Integer promotionId = (promotion != null && promotion.getPromotionId() != null
                        && discountAmount.compareTo(BigDecimal.ZERO) > 0)
                        ? promotion.getPromotionId() : null;

                // 1. Optional Prescription insert
                Integer prescriptionId = null;
                Map<Integer, Integer> medicineToPrescriptionDetailId = new HashMap<>();
                if (prescriptionMode && prescriptionForm != null && prescriptionForm.isComplete()) {
                    prescriptionId = insertPrescription(conn, customerId, prescriptionForm);
                    for (SalesCartItem item : cartItems) {
                        if (item.getProduct().isMedicine()) {
                            int pdId = insertPrescriptionDetail(conn, prescriptionId, item);
                            medicineToPrescriptionDetailId.put(item.getProduct().getProductId(), pdId);
                        }
                    }
                }

                // 2. Insert Invoice (store cashReceived in transaction_code as "CASH:<amount>" for Cash payments without altering db.sql)
                String storedTxCode = transactionCode;
                if ("Cash".equalsIgnoreCase(paymentMethod)) {
                    BigDecimal paid = (cashReceived != null && cashReceived.compareTo(BigDecimal.ZERO) > 0)
                            ? cashReceived.setScale(0, RoundingMode.HALF_UP)
                            : totalAmount.setScale(0, RoundingMode.HALF_UP);
                    storedTxCode = "CASH:" + paid.toPlainString();
                }

                String invoiceCode = generateUniqueCode(conn, "Invoice", "invoice_code", "INV");
                int invoiceId = insertInvoice(
                        conn, customerId, staffId, scheduleId, promotionId,
                        invoiceCode, subtotal, discountAmount, totalAmount,
                        paymentMethod, storedTxCode
                );

                // 3. Allocate stock via FEFO and insert InvoiceDetail rows
                for (SalesCartItem item : cartItems) {
                    int remaining = item.getQuantity();
                    SellableProduct p = item.getProduct();
                    List<BatchSlot> batches = findAvailableBatchesFEFO(conn, p.isMedicine(), p.getProductId());
                    int totalAvailable = batches.stream().mapToInt(b -> b.qty).sum();
                    if (totalAvailable < remaining) {
                        throw new SQLException("Insufficient stock for '" + p.getName() + "' (available: "
                                + totalAvailable + ", requested: " + remaining + ").");
                    }

                    Integer rxDetailId = p.isMedicine()
                            ? medicineToPrescriptionDetailId.get(p.getProductId())
                            : null;

                    for (BatchSlot batch : batches) {
                        if (remaining <= 0) break;
                        int take = Math.min(remaining, batch.qty);
                        deductBatchStock(conn, batch.batchId, take);
                        insertInvoiceDetail(conn, invoiceId, batch.batchId, rxDetailId, take, p.getSellingPrice());
                        remaining -= take;
                    }
                }

                // 4. Link InvoicePrescription if prescription exists
                if (prescriptionId != null) {
                    String linkSql = "INSERT INTO InvoicePrescription (invoice_id, prescription_id) VALUES (?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(linkSql)) {
                        ps.setInt(1, invoiceId);
                        ps.setInt(2, prescriptionId);
                        ps.executeUpdate();
                    }
                }

                conn.commit();
                return findInvoiceById(invoiceId)
                        .orElseThrow(() -> new SQLException("Created invoice " + invoiceCode + " but failed to reload it."));
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<InvoiceSummary> searchInvoices(
            String keyword,
            LocalDate fromDate,
            LocalDate toDate,
            String paymentMethodFilter,
            String statusFilter,
            boolean prescriptionOnly) throws SQLException {

        List<InvoiceSummary> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
                SELECT i.invoice_id, i.invoice_code, i.invoice_date, i.customer_id,
                       c.full_name AS customer_name, c.phone AS customer_phone,
                       s.full_name AS staff_name,
                       i.subtotal, i.discount_amount, i.total_amount,
                       i.payment_method, i.transaction_code, i.payment_status, i.status,
                       p.prescription_code, p.doctor_name, p.clinic_name, p.diagnosis
                FROM Invoice i
                LEFT JOIN Customer c ON i.customer_id = c.customer_id
                JOIN Employees s ON i.employee_id = s.employee_id
                OUTER APPLY (
                    SELECT TOP 1 pr.prescription_code, pr.doctor_name, pr.clinic_name, pr.diagnosis
                    FROM InvoicePrescription ip
                    JOIN Prescription pr ON ip.prescription_id = pr.prescription_id
                    WHERE ip.invoice_id = i.invoice_id
                ) p
                WHERE 1 = 1
                """);

        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("""
                     AND (i.invoice_code LIKE ? OR ISNULL(c.full_name, N'Walk-in Customer') LIKE ?
                          OR ISNULL(c.phone, '') LIKE ? OR ISNULL(p.prescription_code, '') LIKE ?
                          OR ISNULL(p.doctor_name, '') LIKE ?)
                    """);
            String kw = "%" + keyword.trim() + "%";
            for (int k = 0; k < 5; k++) params.add(kw);
        }
        if (fromDate != null) {
            sql.append(" AND CAST(i.invoice_date AS DATE) >= ?");
            params.add(java.sql.Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sql.append(" AND CAST(i.invoice_date AS DATE) <= ?");
            params.add(java.sql.Date.valueOf(toDate));
        }
        if (paymentMethodFilter != null && !paymentMethodFilter.isBlank() && !"ALL".equals(paymentMethodFilter)) {
            sql.append(" AND i.payment_method = ?");
            params.add(paymentMethodFilter);
        }
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equals(statusFilter)) {
            sql.append(" AND i.status = ?");
            params.add(statusFilter);
        }
        if (prescriptionOnly) {
            sql.append(" AND p.prescription_code IS NOT NULL");
        }
        sql.append(" ORDER BY i.invoice_date DESC, i.invoice_id DESC");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapInvoiceSummary(rs));
                }
            }
        }
        return list;
    }

    public Optional<InvoiceSummary> findInvoiceById(int invoiceId) throws SQLException {
        String sql = """
                SELECT i.invoice_id, i.invoice_code, i.invoice_date, i.customer_id,
                       c.full_name AS customer_name, c.phone AS customer_phone,
                       s.full_name AS staff_name,
                       i.subtotal, i.discount_amount, i.total_amount,
                       i.payment_method, i.transaction_code, i.payment_status, i.status,
                       p.prescription_code, p.doctor_name, p.clinic_name, p.diagnosis
                FROM Invoice i
                LEFT JOIN Customer c ON i.customer_id = c.customer_id
                JOIN Employees s ON i.employee_id = s.employee_id
                OUTER APPLY (
                    SELECT TOP 1 pr.prescription_code, pr.doctor_name, pr.clinic_name, pr.diagnosis
                    FROM InvoicePrescription ip
                    JOIN Prescription pr ON ip.prescription_id = pr.prescription_id
                    WHERE ip.invoice_id = i.invoice_id
                ) p
                WHERE i.invoice_id = ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapInvoiceSummary(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<InvoiceItemView> findInvoiceItems(int invoiceId) throws SQLException {
        List<InvoiceItemView> list = new ArrayList<>();
        String sql = """
                SELECT d.invoice_detail_id, d.batch_id,
                       COALESCE(m.medicine_code, ds.supplement_code) AS product_code,
                       COALESCE(m.medicine_name, ds.supplement_name) AS product_name,
                       COALESCE(m.unit, ds.unit) AS unit,
                       b.batch_number,
                       b.expiry_date,
                       d.quantity,
                       ISNULL(ret.returned_qty, 0) AS already_returned,
                       d.unit_price, d.discount_amount, d.line_total,
                       pd.dosage
                FROM InvoiceDetail d
                JOIN Batch b ON d.batch_id = b.batch_id
                LEFT JOIN Medicine m ON b.medicine_id = m.medicine_id
                LEFT JOIN DietarySupplement ds ON b.supplement_id = ds.supplement_id
                LEFT JOIN PrescriptionDetail pd ON d.prescription_detail_id = pd.prescription_detail_id
                LEFT JOIN (
                    SELECT rd.invoice_detail_id, SUM(rd.quantity_returned) AS returned_qty
                    FROM ReturnDetail rd
                    JOIN ReturnReceipt rr ON rd.return_id = rr.return_id
                    WHERE rr.status <> 'Rejected'
                    GROUP BY rd.invoice_detail_id
                ) ret ON d.invoice_detail_id = ret.invoice_detail_id
                WHERE d.invoice_id = ?
                ORDER BY d.invoice_detail_id
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.sql.Date expSql = rs.getDate("expiry_date");
                    list.add(new InvoiceItemView(
                            rs.getInt("invoice_detail_id"),
                            rs.getInt("batch_id"),
                            rs.getString("product_code"),
                            rs.getString("product_name"),
                            rs.getString("unit"),
                            rs.getString("batch_number"),
                            expSql != null ? expSql.toLocalDate() : null,
                            rs.getInt("quantity"),
                            rs.getInt("already_returned"),
                            rs.getBigDecimal("unit_price"),
                            rs.getBigDecimal("discount_amount"),
                            rs.getBigDecimal("line_total"),
                            rs.getString("dosage")
                    ));
                }
            }
        }
        return list;
    }

    public String suggestPrescriptionCode() {
        return "RX-" + LocalDate.now().format(CODE_DATE_FMT) + "-" + String.format("%04d", new Random().nextInt(9000) + 1000);
    }

    // --- Internal transactional helpers ---

    private record BatchSlot(int batchId, int qty) {
    }

    private int resolveStaffIdInConnection(Connection conn, String username) throws SQLException {
        if (username != null && !username.isBlank()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT employee_id FROM Account WHERE username = ?")) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt("employee_id");
                }
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT TOP 1 employee_id FROM Employees ORDER BY employee_id");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt("employee_id");
        }
        throw new SQLException("Unable to determine sales staff member.");
    }

    private int resolveOrCreateScheduleId(Connection conn, int staffId) throws SQLException {
        String todaySql = """
                SELECT TOP 1 schedule_id
                FROM WorkSchedule
                WHERE employee_id = ? AND work_date = CAST(GETDATE() AS DATE)
                ORDER BY schedule_id DESC
                """;
        try (PreparedStatement ps = conn.prepareStatement(todaySql)) {
            ps.setInt(1, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("schedule_id");
            }
        }

        String latestSql = """
                SELECT TOP 1 schedule_id
                FROM WorkSchedule
                WHERE employee_id = ?
                ORDER BY work_date DESC, schedule_id DESC
                """;
        try (PreparedStatement ps = conn.prepareStatement(latestSql)) {
            ps.setInt(1, staffId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("schedule_id");
            }
        }

        // Create a shift if WorkShift table is empty
        int shiftId;
        try (PreparedStatement ps = conn.prepareStatement("SELECT TOP 1 shift_id FROM WorkShift ORDER BY shift_id");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                shiftId = rs.getInt("shift_id");
            } else {
                String insShift = "INSERT INTO WorkShift (shift_name, start_time, end_time, description) VALUES (N'Default Shift', '07:00:00', '19:00:00', N'Auto-created shift')";
                try (PreparedStatement ins = conn.prepareStatement(insShift, Statement.RETURN_GENERATED_KEYS)) {
                    ins.executeUpdate();
                    try (ResultSet keys = ins.getGeneratedKeys()) {
                        keys.next();
                        shiftId = keys.getInt(1);
                    }
                }
            }
        }

        String insSched = """
                INSERT INTO WorkSchedule (employee_id, shift_id, work_date, schedule_status, attendance_status)
                VALUES (?, ?, CAST(GETDATE() AS DATE), N'Confirmed', N'OnTime')
                """;
        try (PreparedStatement ps = conn.prepareStatement(insSched, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, staffId);
            ps.setInt(2, shiftId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private int insertPrescription(Connection conn, Integer customerId, PrescriptionFormData form) throws SQLException {
        String code = form.getPrescriptionCode().trim();
        // Ensure uniqueness if the same code already exists
        try (PreparedStatement check = conn.prepareStatement("SELECT COUNT(*) FROM Prescription WHERE prescription_code = ?")) {
            check.setString(1, code);
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    code = code + "-" + (System.currentTimeMillis() % 1000);
                }
            }
        }

        String sql = """
                INSERT INTO Prescription (prescription_code, customer_id, doctor_name, clinic_name, diagnosis, prescription_date, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            if (customerId != null) ps.setInt(2, customerId);
            else ps.setNull(2, Types.INTEGER);
            ps.setString(3, form.getDoctorName().trim());
            ps.setString(4, emptyToNull(form.getClinicName()));
            ps.setString(5, emptyToNull(form.getDiagnosis()));
            ps.setDate(6, java.sql.Date.valueOf(form.getPrescriptionDate()));
            ps.setString(7, emptyToNull(form.getNotes()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private int insertPrescriptionDetail(Connection conn, int prescriptionId, SalesCartItem item) throws SQLException {
        String sql = """
                INSERT INTO PrescriptionDetail (prescription_id, medicine_id, prescribed_quantity, dosage, usage_instruction, duration)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, prescriptionId);
            ps.setInt(2, item.getProduct().getProductId());
            ps.setInt(3, item.getQuantity());
            ps.setString(4, item.getDosage() == null || item.getDosage().isBlank() ? "As directed by physician" : item.getDosage().trim());
            ps.setString(5, emptyToNull(item.getUsageInstruction()));
            ps.setString(6, emptyToNull(item.getDuration()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private int insertInvoice(
            Connection conn,
            Integer customerId,
            int staffId,
            int scheduleId,
            Integer promotionId,
            String invoiceCode,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            String paymentMethod,
            String transactionCode) throws SQLException {
        String sql = """
                INSERT INTO Invoice (customer_id, employee_id, schedule_id, promotion_id, invoice_code,
                                     subtotal, discount_amount, total_amount, payment_method, transaction_code,
                                     payment_status, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, N'Paid', N'Completed')
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (customerId != null) ps.setInt(1, customerId);
            else ps.setNull(1, Types.INTEGER);
            ps.setInt(2, staffId);
            ps.setInt(3, scheduleId);
            if (promotionId != null) ps.setInt(4, promotionId);
            else ps.setNull(4, Types.INTEGER);
            ps.setString(5, invoiceCode);
            ps.setBigDecimal(6, subtotal);
            ps.setBigDecimal(7, discountAmount);
            ps.setBigDecimal(8, totalAmount);
            ps.setString(9, paymentMethod);
            ps.setString(10, emptyToNull(transactionCode));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private List<BatchSlot> findAvailableBatchesFEFO(Connection conn, boolean isMedicine, int productId) throws SQLException {
        String col = isMedicine ? "medicine_id" : "supplement_id";
        String sql = "SELECT batch_id, quantity_in_stock FROM Batch WHERE " + col + " = ? "
                + "AND quantity_in_stock > 0 AND batch_status IN ('Valid', 'NearExpiry') "
                + "AND expiry_date > CAST(GETDATE() AS DATE) ORDER BY expiry_date ASC, batch_id ASC";
        List<BatchSlot> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new BatchSlot(rs.getInt("batch_id"), rs.getInt("quantity_in_stock")));
                }
            }
        }
        return list;
    }

    private void deductBatchStock(Connection conn, int batchId, int takeQty) throws SQLException {
        String sql = """
                UPDATE Batch
                SET quantity_in_stock = quantity_in_stock - ?,
                    batch_status = CASE WHEN quantity_in_stock - ? <= 0 THEN N'OutOfStock' ELSE batch_status END
                WHERE batch_id = ? AND quantity_in_stock >= ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, takeQty);
            ps.setInt(2, takeQty);
            ps.setInt(3, batchId);
            ps.setInt(4, takeQty);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new SQLException("Stock for batch #" + batchId + " has changed. Please refresh and try again.");
            }
        }
    }

    private void insertInvoiceDetail(
            Connection conn,
            int invoiceId,
            int batchId,
            Integer prescriptionDetailId,
            int quantity,
            BigDecimal unitPrice) throws SQLException {
        String sql = """
                INSERT INTO InvoiceDetail (invoice_id, batch_id, prescription_detail_id, quantity, unit_price, discount_amount)
                VALUES (?, ?, ?, ?, ?, 0)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            ps.setInt(2, batchId);
            if (prescriptionDetailId != null) ps.setInt(3, prescriptionDetailId);
            else ps.setNull(3, Types.INTEGER);
            ps.setInt(4, quantity);
            ps.setBigDecimal(5, unitPrice);
            ps.executeUpdate();
        }
    }

    private String generateUniqueCode(Connection conn, String table, String column, String prefix) throws SQLException {
        String datePart = LocalDate.now().format(CODE_DATE_FMT);
        String pattern = prefix + "-" + datePart + "-%";
        String sql = "SELECT COUNT(*) FROM " + table + " WHERE " + column + " LIKE ?";
        int seq = 1;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    seq = rs.getInt(1) + 1;
                }
            }
        }
        for (int attempt = 0; attempt < 50; attempt++) {
            String candidate = String.format("%s-%s-%04d", prefix, datePart, seq + attempt);
            try (PreparedStatement check = conn.prepareStatement("SELECT COUNT(*) FROM " + table + " WHERE " + column + " = ?")) {
                check.setString(1, candidate);
                try (ResultSet rs = check.executeQuery()) {
                    if (rs.next() && rs.getInt(1) == 0) {
                        return candidate;
                    }
                }
            }
        }
        return prefix + "-" + datePart + "-" + (System.currentTimeMillis() % 100000);
    }

    private InvoiceSummary mapInvoiceSummary(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("invoice_date");
        LocalDateTime dt = ts != null ? ts.toLocalDateTime() : LocalDateTime.now();
        int custIdVal = rs.getInt("customer_id");
        Integer customerId = rs.wasNull() ? null : custIdVal;
        BigDecimal totalAmount = rs.getBigDecimal("total_amount");
        String payMethod = rs.getString("payment_method");
        String rawTxCode = rs.getString("transaction_code");
        BigDecimal cashReceived = totalAmount;
        String displayTxCode = rawTxCode;
        if (rawTxCode != null && rawTxCode.startsWith("CASH:")) {
            try {
                cashReceived = new BigDecimal(rawTxCode.substring(5).trim());
            } catch (NumberFormatException ignored) {
                cashReceived = totalAmount;
            }
            displayTxCode = "";
        }
        return new InvoiceSummary(
                rs.getInt("invoice_id"),
                rs.getString("invoice_code"),
                dt,
                customerId,
                rs.getString("customer_name"),
                rs.getString("customer_phone"),
                rs.getString("staff_name"),
                rs.getBigDecimal("subtotal"),
                rs.getBigDecimal("discount_amount"),
                totalAmount,
                cashReceived,
                payMethod,
                displayTxCode,
                rs.getString("payment_status"),
                rs.getString("status"),
                rs.getString("prescription_code"),
                rs.getString("doctor_name"),
                rs.getString("clinic_name"),
                rs.getString("diagnosis")
        );
    }

    private String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
