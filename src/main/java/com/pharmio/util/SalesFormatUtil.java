package com.pharmio.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatting helpers for currency, dates, and localized display labels in the Pharmacist module.
 */
public final class SalesFormatUtil {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormat VND_FORMAT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.of("vi", "VN"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        VND_FORMAT = new DecimalFormat("#,##0", symbols);
    }

    private SalesFormatUtil() {
    }

    public static String formatVnd(BigDecimal amount) {
        if (amount == null) {
            return "0 ₫";
        }
        return VND_FORMAT.format(amount) + " ₫";
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt == null ? "—" : dt.format(DATE_TIME_FMT);
    }

    public static String formatDate(LocalDate d) {
        return d == null ? "—" : d.format(DATE_FMT);
    }

    public static String paymentMethodLabel(String dbValue) {
        if (dbValue == null) return "Tiền mặt";
        return switch (dbValue) {
            case "Cash" -> "Tiền mặt";
            case "QRTransfer" -> "Chuyển khoản QR";
            case "Card" -> "Thẻ ngân hàng";
            case "BankTransfer" -> "Chuyển khoản NH";
            default -> dbValue;
        };
    }

    public static String invoiceStatusLabel(String dbStatus) {
        if (dbStatus == null) return "";
        return switch (dbStatus) {
            case "Completed" -> "Hoàn tất";
            case "PartiallyReturned" -> "Trả một phần";
            case "FullyReturned" -> "Đã hoàn trả hết";
            default -> dbStatus;
        };
    }

    public static String returnStatusLabel(String dbStatus) {
        if (dbStatus == null) return "";
        return switch (dbStatus) {
            case "Pending" -> "Chờ duyệt";
            case "Approved" -> "Đã duyệt";
            case "Completed" -> "Đã hoàn tiền";
            case "Rejected" -> "Từ chối";
            default -> dbStatus;
        };
    }

    public static String itemConditionLabel(String dbCondition) {
        if (dbCondition == null) return "";
        return switch (dbCondition) {
            case "Restock" -> "Nhập lại kho";
            case "Dispose" -> "Tiêu hủy";
            default -> dbCondition;
        };
    }
}
