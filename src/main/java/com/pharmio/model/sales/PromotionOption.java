package com.pharmio.model.sales;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Active promotion option for POS checkout.
 */
public class PromotionOption {
    private final Integer promotionId;
    private final String promotionCode;
    private final String programName;
    private final String discountType; // "Percentage" or "FixedAmount"
    private final BigDecimal discountValue;
    private final BigDecimal maxDiscountAmount;
    private final BigDecimal minInvoiceAmount;

    public PromotionOption(
            Integer promotionId,
            String promotionCode,
            String programName,
            String discountType,
            BigDecimal discountValue,
            BigDecimal maxDiscountAmount,
            BigDecimal minInvoiceAmount) {
        this.promotionId = promotionId;
        this.promotionCode = promotionCode;
        this.programName = programName;
        this.discountType = discountType;
        this.discountValue = discountValue != null ? discountValue : BigDecimal.ZERO;
        this.maxDiscountAmount = maxDiscountAmount;
        this.minInvoiceAmount = minInvoiceAmount != null ? minInvoiceAmount : BigDecimal.ZERO;
    }

    public static PromotionOption none() {
        return new PromotionOption(null, "", "Không áp dụng khuyến mãi", "FixedAmount", BigDecimal.ZERO, null, BigDecimal.ZERO);
    }

    public Integer getPromotionId() {
        return promotionId;
    }

    public String getPromotionCode() {
        return promotionCode;
    }

    public String getProgramName() {
        return programName;
    }

    public BigDecimal getMinInvoiceAmount() {
        return minInvoiceAmount;
    }

    public BigDecimal calculateDiscount(BigDecimal subtotal) {
        if (promotionId == null || subtotal == null || subtotal.compareTo(minInvoiceAmount) < 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal discount;
        if ("Percentage".equalsIgnoreCase(discountType)) {
            discount = subtotal.multiply(discountValue)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (maxDiscountAmount != null && discount.compareTo(maxDiscountAmount) > 0) {
                discount = maxDiscountAmount;
            }
        } else {
            discount = discountValue;
        }
        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }
        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public String toString() {
        if (promotionId == null) {
            return programName;
        }
        String desc = "Percentage".equalsIgnoreCase(discountType)
                ? discountValue.stripTrailingZeros().toPlainString() + "%"
                : String.format("%,.0f ₫", discountValue);
        return promotionCode + " — " + programName + " (-" + desc + ")";
    }
}
