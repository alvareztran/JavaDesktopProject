package com.pharmio.model;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * UI ViewModel for displaying Promotion campaigns in TableView and binding form dialogs.
 */
public class PromotionView {
    private static final DecimalFormat MONEY_FMT = new DecimalFormat("#,##0");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final IntegerProperty promotionId = new SimpleIntegerProperty();
    private final StringProperty promotionCode = new SimpleStringProperty();
    private final StringProperty programName = new SimpleStringProperty();
    private final StringProperty description = new SimpleStringProperty("");
    private final StringProperty discountType = new SimpleStringProperty();
    private final ObjectProperty<BigDecimal> discountValue = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> maxDiscountAmount = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> minInvoiceAmount = new SimpleObjectProperty<>();
    private final ObjectProperty<LocalDateTime> startDate = new SimpleObjectProperty<>();
    private final ObjectProperty<LocalDateTime> endDate = new SimpleObjectProperty<>();
    private final BooleanProperty active = new SimpleBooleanProperty();
    private final IntegerProperty usageCount = new SimpleIntegerProperty();

    public PromotionView(int promotionId, String promotionCode, String programName, String description,
                         String discountType, BigDecimal discountValue, BigDecimal maxDiscountAmount,
                         BigDecimal minInvoiceAmount, LocalDateTime startDate, LocalDateTime endDate,
                         boolean active, int usageCount) {
        this.promotionId.set(promotionId);
        this.promotionCode.set(promotionCode != null ? promotionCode : "");
        this.programName.set(programName != null ? programName : "");
        this.description.set(description != null ? description : "");
        this.discountType.set(discountType != null ? discountType : "FixedAmount");
        this.discountValue.set(discountValue != null ? discountValue : BigDecimal.ZERO);
        this.maxDiscountAmount.set(maxDiscountAmount);
        this.minInvoiceAmount.set(minInvoiceAmount != null ? minInvoiceAmount : BigDecimal.ZERO);
        this.startDate.set(startDate);
        this.endDate.set(endDate);
        this.active.set(active);
        this.usageCount.set(usageCount);
    }

    public String getFormattedDiscount() {
        BigDecimal val = discountValue.get();
        if (val == null) return "0";
        if ("Percentage".equals(discountType.get())) {
            return val.stripTrailingZeros().toPlainString() + "%";
        }
        return MONEY_FMT.format(val) + " VNĐ";
    }

    public String getFormattedMaxCap() {
        BigDecimal cap = maxDiscountAmount.get();
        if (cap == null || !"Percentage".equals(discountType.get())) {
            return "—";
        }
        return MONEY_FMT.format(cap) + " VNĐ";
    }

    public String getFormattedMinInvoice() {
        BigDecimal min = minInvoiceAmount.get();
        return (min == null ? "0" : MONEY_FMT.format(min)) + " VNĐ";
    }

    public String getStartDateFormatted() {
        return startDate.get() != null ? startDate.get().format(DT_FMT) : "";
    }

    public String getEndDateFormatted() {
        return endDate.get() != null ? endDate.get().format(DT_FMT) : "";
    }

    public String getStatusText() {
        return active.get() ? "Active" : "Inactive";
    }

    /**
     * Computes live schedule status: Inactive, Scheduled, Expired, or Running.
     */
    public String getValidityState() {
        if (!active.get()) {
            return "Inactive";
        }
        LocalDateTime now = LocalDateTime.now();
        if (startDate.get() != null && now.isBefore(startDate.get())) {
            return "Scheduled";
        }
        if (endDate.get() != null && now.isAfter(endDate.get())) {
            return "Expired";
        }
        return "Running";
    }

    public int getPromotionId() { return promotionId.get(); }
    public IntegerProperty promotionIdProperty() { return promotionId; }

    public String getPromotionCode() { return promotionCode.get(); }
    public StringProperty promotionCodeProperty() { return promotionCode; }

    public String getProgramName() { return programName.get(); }
    public StringProperty programNameProperty() { return programName; }

    public String getDescription() { return description.get(); }
    public StringProperty descriptionProperty() { return description; }

    public String getDiscountType() { return discountType.get(); }
    public StringProperty discountTypeProperty() { return discountType; }

    public BigDecimal getDiscountValue() { return discountValue.get(); }
    public ObjectProperty<BigDecimal> discountValueProperty() { return discountValue; }

    public BigDecimal getMaxDiscountAmount() { return maxDiscountAmount.get(); }
    public ObjectProperty<BigDecimal> maxDiscountAmountProperty() { return maxDiscountAmount; }

    public BigDecimal getMinInvoiceAmount() { return minInvoiceAmount.get(); }
    public ObjectProperty<BigDecimal> minInvoiceAmountProperty() { return minInvoiceAmount; }

    public LocalDateTime getStartDate() { return startDate.get(); }
    public ObjectProperty<LocalDateTime> startDateProperty() { return startDate; }

    public LocalDateTime getEndDate() { return endDate.get(); }
    public ObjectProperty<LocalDateTime> endDateProperty() { return endDate; }

    public boolean isActive() { return active.get(); }
    public void setActive(boolean value) { this.active.set(value); }
    public BooleanProperty activeProperty() { return active; }

    public int getUsageCount() { return usageCount.get(); }
    public IntegerProperty usageCountProperty() { return usageCount; }
}
