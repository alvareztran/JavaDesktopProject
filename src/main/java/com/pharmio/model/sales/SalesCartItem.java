package com.pharmio.model.sales;

import javafx.beans.property.*;

import java.math.BigDecimal;

/**
 * ViewModel for an item inside the POS shopping cart.
 */
public class SalesCartItem {
    private final SellableProduct product;
    private final IntegerProperty quantity = new SimpleIntegerProperty(1);
    private final StringProperty dosage = new SimpleStringProperty("Uống 1 viên/lần, 2 lần/ngày");
    private final StringProperty usageInstruction = new SimpleStringProperty("Uống sau ăn");
    private final StringProperty duration = new SimpleStringProperty("5 ngày");

    public SalesCartItem(SellableProduct product, int initialQuantity) {
        this.product = product;
        this.quantity.set(Math.max(1, initialQuantity));
    }

    public SellableProduct getProduct() {
        return product;
    }

    public String getProductCode() {
        return product.getCode();
    }

    public String getProductName() {
        return product.getName();
    }

    public String getUnit() {
        return product.getUnit();
    }

    public BigDecimal getUnitPrice() {
        return product.getSellingPrice();
    }

    public int getQuantity() {
        return quantity.get();
    }

    public void setQuantity(int qty) {
        this.quantity.set(qty);
    }

    public IntegerProperty quantityProperty() {
        return quantity;
    }

    public BigDecimal getLineTotal() {
        return product.getSellingPrice().multiply(BigDecimal.valueOf(quantity.get()));
    }

    public String getDosage() {
        return dosage.get();
    }

    public void setDosage(String dosage) {
        this.dosage.set(dosage);
    }

    public StringProperty dosageProperty() {
        return dosage;
    }

    public String getUsageInstruction() {
        return usageInstruction.get();
    }

    public void setUsageInstruction(String usageInstruction) {
        this.usageInstruction.set(usageInstruction);
    }

    public StringProperty usageInstructionProperty() {
        return usageInstruction;
    }

    public String getDuration() {
        return duration.get();
    }

    public void setDuration(String duration) {
        this.duration.set(duration);
    }

    public StringProperty durationProperty() {
        return duration;
    }
}
