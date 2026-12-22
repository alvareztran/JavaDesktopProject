package com.pharmio.model.sales;

import javafx.beans.property.*;

import java.math.BigDecimal;

/**
 * ViewModel for a ReturnDetail line item.
 */
public class ReturnItemView {
    private final StringProperty productCode = new SimpleStringProperty();
    private final StringProperty productName = new SimpleStringProperty();
    private final StringProperty batchNumber = new SimpleStringProperty();
    private final IntegerProperty quantityReturned = new SimpleIntegerProperty();
    private final ObjectProperty<BigDecimal> refundUnitPrice = new SimpleObjectProperty<>();
    private final StringProperty itemCondition = new SimpleStringProperty();

    public ReturnItemView(String productCode, String productName, String batchNumber,
                          int quantityReturned, BigDecimal refundUnitPrice, String itemCondition) {
        this.productCode.set(productCode);
        this.productName.set(productName);
        this.batchNumber.set(batchNumber);
        this.quantityReturned.set(quantityReturned);
        this.refundUnitPrice.set(refundUnitPrice != null ? refundUnitPrice : BigDecimal.ZERO);
        this.itemCondition.set(itemCondition);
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

    public String getBatchNumber() {
        return batchNumber.get();
    }

    public StringProperty batchNumberProperty() {
        return batchNumber;
    }

    public int getQuantityReturned() {
        return quantityReturned.get();
    }

    public IntegerProperty quantityReturnedProperty() {
        return quantityReturned;
    }

    public BigDecimal getRefundUnitPrice() {
        return refundUnitPrice.get();
    }

    public ObjectProperty<BigDecimal> refundUnitPriceProperty() {
        return refundUnitPrice;
    }

    public BigDecimal getLineRefundTotal() {
        return refundUnitPrice.get().multiply(BigDecimal.valueOf(quantityReturned.get()));
    }

    public String getItemCondition() {
        return itemCondition.get();
    }

    public StringProperty itemConditionProperty() {
        return itemCondition;
    }
}
