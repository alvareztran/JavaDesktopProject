package com.pharmio.model.entity;

import java.math.BigDecimal;

public class ReturnDetail {
    private int returnDetailId;
    private int returnId;
    private int invoiceDetailId;
    private int quantityReturned;
    private BigDecimal refundUnitPrice;
    private String itemCondition;

    public ReturnDetail() {
    }

    public int getReturnDetailId() {
        return returnDetailId;
    }

    public void setReturnDetailId(int returnDetailId) {
        this.returnDetailId = returnDetailId;
    }

    public int getReturnId() {
        return returnId;
    }

    public void setReturnId(int returnId) {
        this.returnId = returnId;
    }

    public int getInvoiceDetailId() {
        return invoiceDetailId;
    }

    public void setInvoiceDetailId(int invoiceDetailId) {
        this.invoiceDetailId = invoiceDetailId;
    }

    public int getQuantityReturned() {
        return quantityReturned;
    }

    public void setQuantityReturned(int quantityReturned) {
        this.quantityReturned = quantityReturned;
    }

    public BigDecimal getRefundUnitPrice() {
        return refundUnitPrice;
    }

    public void setRefundUnitPrice(BigDecimal refundUnitPrice) {
        this.refundUnitPrice = refundUnitPrice;
    }

    public String getItemCondition() {
        return itemCondition;
    }

    public void setItemCondition(String itemCondition) {
        this.itemCondition = itemCondition;
    }
}
