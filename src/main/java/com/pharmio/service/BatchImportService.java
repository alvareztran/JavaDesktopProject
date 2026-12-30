package com.pharmio.service;

import com.pharmio.dao.BatchImportDAO;
import com.pharmio.model.BatchAlertView;
import com.pharmio.model.ImportDetailView;
import com.pharmio.model.ImportReceiptView;
import com.pharmio.model.ImportRowItem;
import com.pharmio.model.ProductOption;
import com.pharmio.model.RestockReportView;
import com.pharmio.model.Supplier;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Business logic, validation, and Apache POI Excel import/export for Batch Import & Inventory (UC11).
 */
public class BatchImportService {

    public static final int DEFAULT_NEAR_EXPIRY_DAYS = 30;

    private static final DateTimeFormatter[] DATE_FORMATS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy")
    };

    private final BatchImportDAO dao;

    public BatchImportService() {
        this.dao = new BatchImportDAO();
    }

    public record ExcelImportResult(List<ImportRowItem> rows, List<String> errors) {
        public boolean hasErrors() {
            return !errors.isEmpty();
        }
    }

    public List<ProductOption> getActiveProducts() throws SQLException {
        return dao.findActiveProducts();
    }

    public List<Supplier> getActiveSuppliers() throws SQLException {
        return dao.findActiveSuppliers();
    }

    public List<String> getAllCategoryNames() throws SQLException {
        return dao.findAllCategoryNames();
    }

    public String generateNextImportCode() throws SQLException {
        return dao.generateNextImportCode();
    }

    public List<ImportReceiptView> getImportReceipts(LocalDate fromDate, LocalDate toDate,
                                                     Integer supplierId, String search) throws SQLException {
        return getImportReceipts(fromDate, toDate, supplierId, search, null, null, null);
    }

    public List<ImportReceiptView> getImportReceipts(LocalDate fromDate, LocalDate toDate,
                                                     Integer supplierId, String search,
                                                     String categoryName, String productName,
                                                     String productCode) throws SQLException {
        return dao.findImportReceipts(fromDate, toDate, supplierId, search, categoryName, productName, productCode);
    }

    public List<ImportDetailView> getImportDetails(int importId) throws SQLException {
        return dao.findImportDetails(importId);
    }

    public List<BatchAlertView> getBatchAlerts(int nearExpiryDays) throws SQLException {
        return dao.findAllBatchesWithAlerts(Math.max(1, nearExpiryDays));
    }

    public void syncBatchStatuses(int nearExpiryDays) throws SQLException {
        dao.syncAllBatchStatuses(Math.max(1, nearExpiryDays));
    }

    public List<RestockReportView> getRestockReport() throws SQLException {
        return dao.findRestockReport();
    }

    public int getTotalCurrentStock() throws SQLException {
        return dao.getTotalCurrentStock();
    }

    /**
     * Validates a single batch line item according to BR-13.
     */
    public String validateRow(ProductOption product, String batchNumber,
                              LocalDate mfgDate, LocalDate expiryDate,
                              int quantity, double unitPrice) {
        List<String> errs = new ArrayList<>();
        LocalDate today = LocalDate.now();

        if (product == null) {
            errs.add("Product not found or inactive");
        }
        if (batchNumber == null || batchNumber.isBlank()) {
            errs.add("Batch number is required");
        }
        if (mfgDate == null) {
            errs.add("Mfg date is required");
        }
        if (expiryDate == null) {
            errs.add("Expiry date is required");
        }
        if (mfgDate != null && expiryDate != null && !expiryDate.isAfter(mfgDate)) {
            errs.add("Expiry date must be after Mfg date");
        }
        if (expiryDate != null && !expiryDate.isAfter(today)) {
            errs.add("Expiry date must be in the future");
        }
        if (quantity <= 0) {
            errs.add("Quantity must be > 0");
        }
        if (unitPrice <= 0) {
            errs.add("Unit price must be > 0");
        }
        return String.join("; ", errs);
    }

    /**
     * Validates receipt header & rows and commits them in a single transaction.
     */
    public String saveImportReceipt(Supplier supplier, int staffId, String importCode,
                                    LocalDate importDate, String importSource, String notes,
                                    List<ImportRowItem> rows, int nearExpiryDays) throws SQLException {
        if (supplier == null) {
            throw new IllegalArgumentException("Please select an active supplier.");
        }
        int supplierId = Integer.parseInt(supplier.getSupplierId());
        if (!dao.isSupplierActive(supplierId)) {
            throw new IllegalArgumentException("Selected supplier is inactive and cannot be used for imports.");
        }
        if (staffId <= 0) {
            throw new IllegalArgumentException("Unable to determine the logged-in staff account. Please sign in again.");
        }
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("Please add at least one batch row before saving.");
        }

        List<String> invalidRows = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            ImportRowItem r = rows.get(i);
            if (!r.isValid()) {
                invalidRows.add("Row " + (i + 1) + " (" + r.getProductCode() + "): " + r.getValidationError());
            }
        }
        if (!invalidRows.isEmpty()) {
            throw new IllegalArgumentException("Cannot save import receipt because some rows are invalid:\n- "
                    + String.join("\n- ", invalidRows));
        }

        LocalDateTime receiptDateTime = (importDate != null ? importDate : LocalDate.now())
                .atTime(LocalDateTime.now().toLocalTime().withNano(0));
        String source = "ExcelImport".equals(importSource) ? "ExcelImport" : "ManualEntry";

        return dao.saveImportReceipt(supplierId, staffId, importCode, receiptDateTime, source, notes, rows, nearExpiryDays);
    }

    /**
     * Parses an .xlsx file via Apache POI and validates each row against active products in the database.
     * Expected columns (row 0 = header):
     *   0: ProductType (Medicine | DietarySupplement)
     *   1: ProductCode (e.g. PARA500)
     *   2: BatchNumber
     *   3: MfgDate (yyyy-MM-dd or dd/MM/yyyy or Excel Date)
     *   4: ExpiryDate (yyyy-MM-dd or dd/MM/yyyy or Excel Date)
     *   5: Quantity (> 0)
     *   6: UnitPrice (> 0)
     */
    public ExcelImportResult parseExcelFile(File file) throws IOException, SQLException {
        List<ProductOption> products = dao.findActiveProducts();
        Map<String, ProductOption> productByCode = new HashMap<>();
        for (ProductOption p : products) {
            productByCode.put(p.getProductCode().trim().toUpperCase(), p);
        }

        List<ImportRowItem> rows = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getLastRowNum() < 1) {
                errors.add("The Excel file has no data rows.");
                return new ExcelImportResult(rows, errors);
            }

            for (int rIdx = 1; rIdx <= sheet.getLastRowNum(); rIdx++) {
                Row row = sheet.getRow(rIdx);
                if (row == null || isRowBlank(row, formatter)) {
                    continue;
                }
                int displayRow = rIdx + 1;
                List<String> rowErrors = new ArrayList<>();

                String typeText = getCellText(row.getCell(0), formatter).trim();
                String codeText = getCellText(row.getCell(1), formatter).trim();
                String batchNumber = getCellText(row.getCell(2), formatter).trim();
                LocalDate mfgDate = parseExcelDate(row.getCell(3), formatter, "MfgDate", rowErrors);
                LocalDate expiryDate = parseExcelDate(row.getCell(4), formatter, "ExpiryDate", rowErrors);
                int qty = parseExcelInt(row.getCell(5), formatter, "Quantity", rowErrors);
                double unitPrice = parseExcelDouble(row.getCell(6), formatter, "UnitPrice", rowErrors);

                ProductOption matched = codeText.isEmpty() ? null : productByCode.get(codeText.toUpperCase());
                if (matched == null) {
                    rowErrors.add("Unknown/inactive ProductCode '" + codeText + "'");
                } else if (!typeText.isEmpty() && !matched.getProductType().equalsIgnoreCase(typeText)
                        && !(typeText.equalsIgnoreCase("Supplement") && matched.getProductType().equals("DietarySupplement"))) {
                    rowErrors.add("ProductType mismatch (expected '" + matched.getProductType() + "')");
                }

                String ruleError = validateRow(matched, batchNumber, mfgDate, expiryDate, qty, unitPrice);
                if (!ruleError.isBlank()) {
                    for (String part : ruleError.split(";\\s*")) {
                        if (!rowErrors.contains(part) && !(matched == null && part.startsWith("Product not found"))) {
                            rowErrors.add(part);
                        }
                    }
                }

                String combinedError = String.join("; ", rowErrors);
                if (!combinedError.isBlank()) {
                    errors.add("Row " + displayRow + ": " + combinedError);
                }

                rows.add(new ImportRowItem(
                        matched != null ? matched.getProductType() : typeText,
                        matched != null ? matched.getProductId() : 0,
                        matched != null ? matched.getProductCode() : codeText,
                        matched != null ? matched.getProductName() : "(Unknown Product)",
                        matched != null ? matched.getUnit() : "",
                        batchNumber,
                        mfgDate,
                        expiryDate,
                        Math.max(0, qty),
                        Math.max(0.0, unitPrice),
                        combinedError,
                        displayRow
                ));
            }
        }

        if (rows.isEmpty() && errors.isEmpty()) {
            errors.add("No valid data rows found in the first worksheet.");
        }
        return new ExcelImportResult(rows, errors);
    }

    /**
     * Generates a ready-to-use .xlsx template using Apache POI for Batch Import.
     */
    public void writeImportTemplate(File targetFile) throws IOException {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("BatchImport");

            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.ROYAL_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            String[] headers = {
                    "ProductType", "ProductCode", "BatchNumber",
                    "MfgDate", "ExpiryDate", "Quantity", "UnitPrice"
            };
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Sample valid row (dates relative to today so it remains valid)
            LocalDate mfg = LocalDate.now().minusMonths(1);
            LocalDate exp = LocalDate.now().plusYears(2);
            Row sample = sheet.createRow(1);
            sample.createCell(0).setCellValue("Medicine");
            sample.createCell(1).setCellValue("PARA500");
            sample.createCell(2).setCellValue("BATCH-PARA-NEW");
            sample.createCell(3).setCellValue(mfg.toString());
            sample.createCell(4).setCellValue(exp.toString());
            sample.createCell(5).setCellValue(50);
            sample.createCell(6).setCellValue(18500);

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // Instructions sheet
            Sheet info = wb.createSheet("Instructions");
            String[] lines = {
                    "PHARMIO - Batch Import Excel Template",
                    "ProductType: 'Medicine' or 'DietarySupplement'",
                    "ProductCode: Must match an active Medicine/Supplement code in Pharmio (e.g. PARA500, AMOX500, VITC1000)",
                    "BatchNumber: Unique batch/lot number per product (importing an existing batch adds to its stock)",
                    "MfgDate / ExpiryDate: Format yyyy-MM-dd or dd/MM/yyyy (ExpiryDate must be > MfgDate and > today)",
                    "Quantity: Positive integer (> 0)",
                    "UnitPrice: Positive number (> 0)"
            };
            for (int i = 0; i < lines.length; i++) {
                info.createRow(i).createCell(0).setCellValue(lines[i]);
            }
            info.autoSizeColumn(0);

            try (FileOutputStream fos = new FileOutputStream(targetFile)) {
                wb.write(fos);
            }
        }
    }

    private boolean isRowBlank(Row row, DataFormatter formatter) {
        for (int c = 0; c < 7; c++) {
            if (!getCellText(row.getCell(c), formatter).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String getCellText(Cell cell, DataFormatter formatter) {
        if (cell == null) return "";
        return formatter.formatCellValue(cell).trim();
    }

    private LocalDate parseExcelDate(Cell cell, DataFormatter formatter, String fieldName, List<String> errors) {
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }
        String text = formatter.formatCellValue(cell).trim();
        if (text.isEmpty()) {
            return null;
        }
        for (DateTimeFormatter fmt : DATE_FORMATS) {
            try {
                return LocalDate.parse(text, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        errors.add("Invalid " + fieldName + " '" + text + "' (use yyyy-MM-dd)");
        return null;
    }

    private int parseExcelInt(Cell cell, DataFormatter formatter, String fieldName, List<String> errors) {
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            errors.add(fieldName + " is required");
            return 0;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            double val = cell.getNumericCellValue();
            if (val != Math.rint(val)) {
                errors.add(fieldName + " must be an integer");
                return 0;
            }
            return (int) val;
        }
        String text = formatter.formatCellValue(cell).trim().replace(",", "");
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            errors.add("Invalid " + fieldName + " '" + text + "'");
            return 0;
        }
    }

    private double parseExcelDouble(Cell cell, DataFormatter formatter, String fieldName, List<String> errors) {
        if (cell == null || cell.getCellType() == CellType.BLANK) {
            errors.add(fieldName + " is required");
            return 0;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return cell.getNumericCellValue();
        }
        String text = formatter.formatCellValue(cell).trim().replace(",", "");
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            errors.add("Invalid " + fieldName + " '" + text + "'");
            return 0;
        }
    }
}
