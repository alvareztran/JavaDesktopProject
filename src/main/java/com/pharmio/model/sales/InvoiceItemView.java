package com.pharmio.model.sales;

import javafx.beans.property.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * ViewModel for an invoice line item (used in Invoice Details, Invoice Export, and Return creation).
 */
public class InvoiceItemView {
    private final int invoiceDetailId;
    private final int batchId;
    private final StringProperty productCode = new SimpleStringProperty();
    private final StringProperty productName = new SimpleStringProperty();
    private final StringProperty unit = new SimpleStringProperty();
    private final StringProperty batchNumber = new SimpleStringProperty();
    private final LocalDate batchExpiryDate;
    private final IntegerProperty quantity = new SimpleIntegerProperty();
    private final IntegerProperty alreadyReturnedQty = new SimpleIntegerProperty();
    private final ObjectProperty<BigDecimal> unitPrice = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> discountAmount = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> lineTotal = new SimpleObjectProperty<>();
    private final StringProperty dosage = new SimpleStringProperty();

    // Return editor helper properties
    private final IntegerProperty returnQuantity = new SimpleIntegerProperty(0);
    private final StringProperty itemCondition = new SimpleStringProperty("Restock");

    public InvoiceItemView(
            int invoiceDetailId,
            int batchId,
            String productCode,
            String productName,
            String unit,
            String batchNumber,
            int quantity,
            int alreadyReturnedQty,
            BigDecimal unitPrice,
            BigDecimal discountAmount,
            BigDecimal lineTotal,
            String dosage) {
        this(invoiceDetailId, batchId, productCode, productName, unit, batchNumber, null,
                quantity, alreadyReturnedQty, unitPrice, discountAmount, lineTotal, dosage);
    }

    public InvoiceItemView(
            int invoiceDetailId,
            int batchId,
            String productCode,
            String productName,
            String unit,
            String batchNumber,
            LocalDate batchExpiryDate,
            int quantity,
            int alreadyReturnedQty,
            BigDecimal unitPrice,
            BigDecimal discountAmount,
            BigDecimal lineTotal,
            String dosage) {
        this.invoiceDetailId = invoiceDetailId;
        this.batchId = batchId;
        this.productCode.set(productCode);
        this.productName.set(productName);
        this.unit.set(unit);
        this.batchNumber.set(batchNumber);
        this.batchExpiryDate = batchExpiryDate;
        this.quantity.set(quantity);
        this.alreadyReturnedQty.set(alreadyReturnedQty);
        this.unitPrice.set(unitPrice != null ? unitPrice : BigDecimal.ZERO);
        this.discountAmount.set(discountAmount != null ? discountAmount : BigDecimal.ZERO);
        this.lineTotal.set(lineTotal != null ? lineTotal : BigDecimal.ZERO);
        this.dosage.set(dosage != null ? dosage : "");
        if (isBatchExpired()) {
            this.itemCondition.set("Dispose");
        }
    }

    public int getInvoiceDetailId() {
        return invoiceDetailId;
    }

    public int getBatchId() {
        return batchId;
    }

    public String getProductCode() {
        return productCode.get();
    }

    public StringProperty productCodeProperty() {
        return productCode;
    }

    public String getProductName() {
        return productName.get();
    }

    public StringProperty productNameProperty() {
        return productName;
    }

    public String getUnit() {
        return unit.get();
    }

    public StringProperty unitProperty() {
        return unit;
    }

    public String getBatchNumber() {
        return batchNumber.get();
    }

    public StringProperty batchNumberProperty() {
        return batchNumber;
    }

    public LocalDate getBatchExpiryDate() {
        return batchExpiryDate;
    }

    public boolean isBatchExpired() {
        return batchExpiryDate != null && !batchExpiryDate.isAfter(LocalDate.now());
    }

    public int getQuantity() {
        return quantity.get();
    }

    public IntegerProperty quantityProperty() {
        return quantity;
    }

    public int getAlreadyReturnedQty() {
        return alreadyReturnedQty.get();
    }

    public IntegerProperty alreadyReturnedQtyProperty() {
        return alreadyReturnedQty;
    }

    public int getRemainingReturnableQty() {
        return Math.max(0, quantity.get() - alreadyReturnedQty.get());
    }

    public BigDecimal getUnitPrice() {
        return unitPrice.get();
    }

    public ObjectProperty<BigDecimal> unitPriceProperty() {
        return unitPrice;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount.get();
    }

    public ObjectProperty<BigDecimal> discountAmountProperty() {
        return discountAmount;
    }

    public BigDecimal getLineTotal() {
        return lineTotal.get();
    }

    public ObjectProperty<BigDecimal> lineTotalProperty() {
        return lineTotal;
    }

    public String getDosage() {
        return dosage.get();
    }

    public StringProperty dosageProperty() {
        return dosage;
    }

    public int getReturnQuantity() {
        return returnQuantity.get();
    }

    public void setReturnQuantity(int qty) {
        this.returnQuantity.set(Math.max(0, Math.min(qty, getRemainingReturnableQty())));
    }

    public IntegerProperty returnQuantityProperty() {
        return returnQuantity;
    }

    public String getItemCondition() {
        return itemCondition.get();
    }

    public void setItemCondition(String condition) {
        this.itemCondition.set(condition);
    }

    public StringProperty itemConditionProperty() {
        return itemCondition;
    }

    public BigDecimal getRefundSubtotal() {
        return unitPrice.get().multiply(BigDecimal.valueOf(returnQuantity.get()));
    }
}
