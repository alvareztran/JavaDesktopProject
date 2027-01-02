package com.pharmio.service;

import com.pharmio.model.sales.InvoiceItemView;
import com.pharmio.model.sales.InvoiceSummary;
import com.pharmio.util.SalesFormatUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Evaluates UC10 Return Eligibility rules for a selected invoice and requested
 * return items: -
 * Invoice status must not be FullyReturned - Invoice payment_status must be
 * Paid - Purchase date
 * must be within the pharmacy return window (7 days) - Remaining returnable
 * quantity must be > 0 -
 * Expired batches cannot be marked for Restock (must use Dispose) - Refund
 * amount is capped to the
 * remaining paid amount (accounting for invoice discounts)
 */
public class ReturnEligibilityService {

    public static final int RETURN_WINDOW_DAYS = 7;

    public enum CheckStatus {
        PASS,
        WARN,
        FAIL
    }

    public record EligibilityCheck(CheckStatus status, String rule, String detail) {
    }

    public record EligibilityResult(
            boolean invoiceEligible,
            boolean selectionValid,
            long daysSincePurchase,
            BigDecimal maxRefundableAmount,
            BigDecimal rawSelectedRefund,
            BigDecimal finalRefundAmount,
            boolean refundCapped,
            List<EligibilityCheck> checks) {

        public boolean canSubmit() {
            return invoiceEligible && selectionValid;
        }
    }

    public EligibilityResult evaluate(
            InvoiceSummary invoice, List<InvoiceItemView> items, BigDecimal alreadyRefundedAmount) {
        return evaluate(invoice, items, alreadyRefundedAmount, false);
    }

    public EligibilityResult evaluate(
            InvoiceSummary invoice,
            List<InvoiceItemView> items,
            BigDecimal alreadyRefundedAmount,
            boolean hasExistingReturn) {

        List<EligibilityCheck> checks = new ArrayList<>();
        if (invoice == null) {
            checks.add(new EligibilityCheck(CheckStatus.FAIL, "Invoice", "No invoice selected."));
            return new EligibilityResult(
                    false, false, 0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, checks);
        }

        boolean invoiceEligible = true;
        BigDecimal refundedSoFar = alreadyRefundedAmount != null ? alreadyRefundedAmount : BigDecimal.ZERO;
        BigDecimal maxRefundable = invoice
                .getTotalAmount()
                .subtract(refundedSoFar)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        // 1. Single-Return Policy & Invoice Status Check (each invoice can only be returned once)
        boolean alreadyReturned = hasExistingReturn
                || "FullyReturned".equalsIgnoreCase(invoice.getStatus())
                || "PartiallyReturned".equalsIgnoreCase(invoice.getStatus())
                || refundedSoFar.compareTo(BigDecimal.ZERO) > 0;
        if (alreadyReturned) {
            invoiceEligible = false;
            checks.add(
                    new EligibilityCheck(
                            CheckStatus.FAIL,
                            "Single-Return Policy",
                            "This invoice has already been returned (status: "
                                    + SalesFormatUtil.invoiceStatusLabel(invoice.getStatus())
                                    + "). Each invoice can only be returned once."));
        } else {
            checks.add(
                    new EligibilityCheck(
                            CheckStatus.PASS,
                            "Single-Return Policy",
                            "No prior return found (status: "
                                    + SalesFormatUtil.invoiceStatusLabel(invoice.getStatus())
                                    + ") — eligible for 1-time return."));
        }

        // 2. Payment Status Check
        if (!"Paid".equalsIgnoreCase(invoice.getPaymentStatus())) {
            invoiceEligible = false;
            checks.add(
                    new EligibilityCheck(
                            CheckStatus.FAIL,
                            "Payment Status",
                            "Invoice payment status is '"
                                    + invoice.getPaymentStatus()
                                    + "' — only Paid invoices are eligible for refund."));
        } else {
            checks.add(
                    new EligibilityCheck(
                            CheckStatus.PASS,
                            "Payment Status",
                            "Invoice is Paid ("
                                    + SalesFormatUtil.paymentMethodLabel(invoice.getPaymentMethod())
                                    + ")."));
        }

        // 3. Return Time Window Check (7 days)
        LocalDate purchaseDate = invoice.getInvoiceDate() != null ? invoice.getInvoiceDate().toLocalDate()
                : LocalDate.now();
        long daysSince = Math.max(0, ChronoUnit.DAYS.between(purchaseDate, LocalDate.now()));
        if (daysSince > RETURN_WINDOW_DAYS) {
            invoiceEligible = false;
            checks.add(
                    new EligibilityCheck(
                            CheckStatus.FAIL,
                            "Return Window (" + RETURN_WINDOW_DAYS + " Days)",
                            "Purchased on "
                                    + SalesFormatUtil.formatDate(purchaseDate)
                                    + " ("
                                    + daysSince
                                    + " days ago) — exceeds the "
                                    + RETURN_WINDOW_DAYS
                                    + "-day return policy."));
        } else {
            long daysLeft = RETURN_WINDOW_DAYS - daysSince;
            checks.add(
                    new EligibilityCheck(
                            CheckStatus.PASS,
                            "Return Window (" + RETURN_WINDOW_DAYS + " Days)",
                            "Purchased "
                                    + daysSince
                                    + " day(s) ago — within policy ("
                                    + daysLeft
                                    + " day(s) remaining)."));
        }

        // 4. Remaining Returnable Quantity Check
        int totalRemainingQty = items == null
                ? 0
                : items.stream().mapToInt(InvoiceItemView::getRemainingReturnableQty).sum();
        if (totalRemainingQty <= 0) {
            invoiceEligible = false;
            checks.add(
                    new EligibilityCheck(
                            CheckStatus.FAIL,
                            "Returnable Quantity",
                            "All items on this invoice have already been returned."));
        } else {
            checks.add(
                    new EligibilityCheck(
                            CheckStatus.PASS,
                            "Returnable Quantity",
                            totalRemainingQty + " item unit(s) remaining eligible for return."));
        }

        // 5. Line-item Selection & Batch Expiry / Restock Check
        boolean selectionValid = true;
        int selectedUnits = 0;
        BigDecimal rawRefund = BigDecimal.ZERO;
        if (items != null) {
            for (InvoiceItemView item : items) {
                if (item.getReturnQuantity() <= 0)
                    continue;
                selectedUnits += item.getReturnQuantity();
                rawRefund = rawRefund.add(item.getRefundSubtotal());

                if (item.getReturnQuantity() > item.getRemainingReturnableQty()) {
                    selectionValid = false;
                    checks.add(
                            new EligibilityCheck(
                                    CheckStatus.FAIL,
                                    "Quantity Limit",
                                    item.getProductName()
                                            + " exceeds remaining returnable quantity ("
                                            + item.getRemainingReturnableQty()
                                            + ")."));
                }

                if (item.isBatchExpired()) {
                    if ("Restock".equalsIgnoreCase(item.getItemCondition())) {
                        selectionValid = false;
                        checks.add(
                                new EligibilityCheck(
                                        CheckStatus.FAIL,
                                        "Expired Batch Restock Blocked",
                                        item.getProductName()
                                                + " (Batch "
                                                + item.getBatchNumber()
                                                + ", exp. "
                                                + SalesFormatUtil.formatDate(item.getBatchExpiryDate())
                                                + ") is expired and cannot be Restocked — switch disposition to"
                                                + " 'Dispose'."));
                    } else {
                        checks.add(
                                new EligibilityCheck(
                                        CheckStatus.WARN,
                                        "Expired Batch Disposal",
                                        item.getProductName()
                                                + " (Batch "
                                                + item.getBatchNumber()
                                                + ") is expired and properly marked for 'Dispose' (will not return to"
                                                + " stock)."));
                    }
                }
            }
        }

        if (selectedUnits <= 0) {
            selectionValid = false;
        }

        // 6. Refund Cap Check (for discounted invoices)
        rawRefund = rawRefund.setScale(2, RoundingMode.HALF_UP);
        boolean capped = false;
        BigDecimal finalRefund = rawRefund;
        if (rawRefund.compareTo(maxRefundable) > 0) {
            capped = true;
            finalRefund = maxRefundable;
            checks.add(
                    new EligibilityCheck(
                            CheckStatus.WARN,
                            "Discount Refund Cap",
                            "Raw item total ("
                                    + SalesFormatUtil.formatVnd(rawRefund)
                                    + ") exceeds remaining paid balance ("
                                    + SalesFormatUtil.formatVnd(maxRefundable)
                                    + ") due to original invoice discount — refund capped to "
                                    + SalesFormatUtil.formatVnd(finalRefund)
                                    + "."));
        }

        return new EligibilityResult(
                invoiceEligible,
                selectionValid,
                daysSince,
                maxRefundable,
                rawRefund,
                finalRefund,
                capped,
                checks);
    }
}
