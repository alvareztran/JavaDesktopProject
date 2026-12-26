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
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');
        VND_FORMAT = new DecimalFormat("#,##0", symbols);
    }

    private SalesFormatUtil() {
    }

    public static String formatVnd(BigDecimal amount) {
        if (amount == null) {
            return "0 VND";
        }
        return VND_FORMAT.format(amount) + " VND";
    }

    public static String formatDateTime(LocalDateTime dt) {
        return dt == null ? "—" : dt.format(DATE_TIME_FMT);
    }

    public static String formatDate(LocalDate d) {
        return d == null ? "—" : d.format(DATE_FMT);
    }

    public static String paymentMethodLabel(String dbValue) {
        if (dbValue == null) return "Cash";
        return switch (dbValue) {
            case "Cash" -> "Cash";
            case "QRTransfer" -> "QR Transfer";
            case "Card" -> "Bank Card";
            case "BankTransfer" -> "Bank Transfer";
            default -> dbValue;
        };
    }

    public static String invoiceStatusLabel(String dbStatus) {
        if (dbStatus == null) return "";
        return switch (dbStatus) {
            case "Completed" -> "Completed";
            case "PartiallyReturned" -> "Partially Returned";
            case "FullyReturned" -> "Fully Returned";
            default -> dbStatus;
        };
    }

    public static String returnStatusLabel(String dbStatus) {
        if (dbStatus == null) return "";
        return switch (dbStatus) {
            case "Pending" -> "Pending";
            case "Approved" -> "Approved";
            case "Completed" -> "Completed";
            case "Rejected" -> "Rejected";
            default -> dbStatus;
        };
    }

    public static String itemConditionLabel(String dbCondition) {
        if (dbCondition == null) return "";
        return switch (dbCondition) {
            case "Restock" -> "Restock";
            case "Dispose" -> "Dispose";
            default -> dbCondition;
        };
    }
}
