package com.pharmio.model.sales;

import javafx.beans.property.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ViewModel for a ReturnReceipt row in Return Management.
 */
public class ReturnRecordView {
    private final int returnId;
    private final int invoiceId;
    private final StringProperty returnCode = new SimpleStringProperty();
    private final StringProperty invoiceCode = new SimpleStringProperty();
    private final ObjectProperty<LocalDateTime> returnDate = new SimpleObjectProperty<>();
    private final StringProperty customerName = new SimpleStringProperty();
    private final StringProperty staffName = new SimpleStringProperty();
    private final StringProperty returnReason = new SimpleStringProperty();
    private final ObjectProperty<BigDecimal> refundAmount = new SimpleObjectProperty<>();
    private final StringProperty refundMethod = new SimpleStringProperty();
    private final StringProperty status = new SimpleStringProperty();
    private final IntegerProperty totalReturnedItems = new SimpleIntegerProperty();

    public ReturnRecordView(
            int returnId,
            int invoiceId,
            String returnCode,
            String invoiceCode,
            LocalDateTime returnDate,
            String customerName,
            String staffName,
            String returnReason,
            BigDecimal refundAmount,
            String refundMethod,
            String status,
            int totalReturnedItems) {
        this.returnId = returnId;
        this.invoiceId = invoiceId;
        this.returnCode.set(returnCode);
        this.invoiceCode.set(invoiceCode);
        this.returnDate.set(returnDate);
        this.customerName.set(customerName != null && !customerName.isBlank() ? customerName : "Walk-in Customer");
        this.staffName.set(staffName != null ? staffName : "");
        this.returnReason.set(returnReason != null ? returnReason : "");
        this.refundAmount.set(refundAmount != null ? refundAmount : BigDecimal.ZERO);
        this.refundMethod.set(refundMethod != null ? refundMethod : "Cash");
        this.status.set(status != null ? status : "Pending");
        this.totalReturnedItems.set(totalReturnedItems);
    }

    public int getReturnId() {
        return returnId;
    }

    public int getInvoiceId() {
        return invoiceId;
    }

    public String getReturnCode() {
        return returnCode.get();
    }

    public StringProperty returnCodeProperty() {
        return returnCode;
    }

    public String getInvoiceCode() {
        return invoiceCode.get();
    }

    public StringProperty invoiceCodeProperty() {
        return invoiceCode;
    }

    public LocalDateTime getReturnDate() {
        return returnDate.get();
    }

    public ObjectProperty<LocalDateTime> returnDateProperty() {
        return returnDate;
    }

    public String getCustomerName() {
        return customerName.get();
    }

    public StringProperty customerNameProperty() {
        return customerName;
    }

    public String getStaffName() {
        return staffName.get();
    }

    public StringProperty staffNameProperty() {
        return staffName;
    }

    public String getReturnReason() {
        return returnReason.get();
    }

    public StringProperty returnReasonProperty() {
        return returnReason;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount.get();
    }

    public ObjectProperty<BigDecimal> refundAmountProperty() {
        return refundAmount;
    }

    public String getRefundMethod() {
        return refundMethod.get();
    }

    public StringProperty refundMethodProperty() {
        return refundMethod;
    }

    public String getStatus() {
        return status.get();
    }

    public StringProperty statusProperty() {
        return status;
    }

    public int getTotalReturnedItems() {
        return totalReturnedItems.get();
    }

    public IntegerProperty totalReturnedItemsProperty() {
        return totalReturnedItems;
    }
}
