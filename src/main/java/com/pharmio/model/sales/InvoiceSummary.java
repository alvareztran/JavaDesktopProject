package com.pharmio.model.sales;

import javafx.beans.property.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ViewModel for an invoice row in Sales History and Return invoice picker.
 */
public class InvoiceSummary {
    private final int invoiceId;
    private final StringProperty invoiceCode = new SimpleStringProperty();
    private final ObjectProperty<LocalDateTime> invoiceDate = new SimpleObjectProperty<>();
    private final Integer customerId;
    private final StringProperty customerName = new SimpleStringProperty();
    private final StringProperty customerPhone = new SimpleStringProperty();
    private final StringProperty staffName = new SimpleStringProperty();
    private final ObjectProperty<BigDecimal> subtotal = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> discountAmount = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> totalAmount = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> cashReceived = new SimpleObjectProperty<>();
    private final ObjectProperty<BigDecimal> changeAmount = new SimpleObjectProperty<>();
    private final StringProperty paymentMethod = new SimpleStringProperty();
    private final StringProperty transactionCode = new SimpleStringProperty();
    private final StringProperty paymentStatus = new SimpleStringProperty();
    private final StringProperty status = new SimpleStringProperty();
    private final StringProperty prescriptionCode = new SimpleStringProperty();
    private final StringProperty doctorName = new SimpleStringProperty();
    private final StringProperty clinicName = new SimpleStringProperty();
    private final StringProperty diagnosis = new SimpleStringProperty();

    public InvoiceSummary(
            int invoiceId,
            String invoiceCode,
            LocalDateTime invoiceDate,
            Integer customerId,
            String customerName,
            String customerPhone,
            String staffName,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            BigDecimal cashReceived,
            String paymentMethod,
            String transactionCode,
            String paymentStatus,
            String status,
            String prescriptionCode,
            String doctorName,
            String clinicName,
            String diagnosis) {
        this.invoiceId = invoiceId;
        this.invoiceCode.set(invoiceCode);
        this.invoiceDate.set(invoiceDate);
        this.customerId = customerId;
        this.customerName.set(customerName != null && !customerName.isBlank() ? customerName : "Walk-in Customer");
        this.customerPhone.set(customerPhone != null ? customerPhone : "");
        this.staffName.set(staffName != null ? staffName : "");
        this.subtotal.set(subtotal != null ? subtotal : BigDecimal.ZERO);
        this.discountAmount.set(discountAmount != null ? discountAmount : BigDecimal.ZERO);
        this.totalAmount.set(totalAmount != null ? totalAmount : BigDecimal.ZERO);
        BigDecimal paid = cashReceived != null ? cashReceived : this.totalAmount.get();
        this.cashReceived.set(paid);
        BigDecimal change = paid.subtract(this.totalAmount.get());
        this.changeAmount.set(change.compareTo(BigDecimal.ZERO) > 0 ? change : BigDecimal.ZERO);
        this.paymentMethod.set(paymentMethod != null ? paymentMethod : "Cash");
        this.transactionCode.set(transactionCode != null ? transactionCode : "");
        this.paymentStatus.set(paymentStatus != null ? paymentStatus : "Paid");
        this.status.set(status != null ? status : "Completed");
        this.prescriptionCode.set(prescriptionCode != null ? prescriptionCode : "");
        this.doctorName.set(doctorName != null ? doctorName : "");
        this.clinicName.set(clinicName != null ? clinicName : "");
        this.diagnosis.set(diagnosis != null ? diagnosis : "");
    }

    public int getInvoiceId() {
        return invoiceId;
    }

    public String getInvoiceCode() {
        return invoiceCode.get();
    }

    public StringProperty invoiceCodeProperty() {
        return invoiceCode;
    }

    public LocalDateTime getInvoiceDate() {
        return invoiceDate.get();
    }

    public ObjectProperty<LocalDateTime> invoiceDateProperty() {
        return invoiceDate;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName.get();
    }

    public StringProperty customerNameProperty() {
        return customerName;
    }

    public String getCustomerPhone() {
        return customerPhone.get();
    }

    public StringProperty customerPhoneProperty() {
        return customerPhone;
    }

    public String getStaffName() {
        return staffName.get();
    }

    public StringProperty staffNameProperty() {
        return staffName;
    }

    public BigDecimal getSubtotal() {
        return subtotal.get();
    }

    public ObjectProperty<BigDecimal> subtotalProperty() {
        return subtotal;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount.get();
    }

    public ObjectProperty<BigDecimal> discountAmountProperty() {
        return discountAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount.get();
    }

    public ObjectProperty<BigDecimal> totalAmountProperty() {
        return totalAmount;
    }

    public BigDecimal getCashReceived() {
        return cashReceived.get();
    }

    public ObjectProperty<BigDecimal> cashReceivedProperty() {
        return cashReceived;
    }

    public BigDecimal getChangeAmount() {
        return changeAmount.get();
    }

    public ObjectProperty<BigDecimal> changeAmountProperty() {
        return changeAmount;
    }

    public String getPaymentMethod() {
        return paymentMethod.get();
    }

    public StringProperty paymentMethodProperty() {
        return paymentMethod;
    }

    public String getTransactionCode() {
        return transactionCode.get();
    }

    public StringProperty transactionCodeProperty() {
        return transactionCode;
    }

    public String getPaymentStatus() {
        return paymentStatus.get();
    }

    public StringProperty paymentStatusProperty() {
        return paymentStatus;
    }

    public String getStatus() {
        return status.get();
    }

    public StringProperty statusProperty() {
        return status;
    }

    public String getPrescriptionCode() {
        return prescriptionCode.get();
    }

    public StringProperty prescriptionCodeProperty() {
        return prescriptionCode;
    }

    public boolean hasPrescription() {
        return prescriptionCode.get() != null && !prescriptionCode.get().isBlank();
    }

    public String getDoctorName() {
        return doctorName.get();
    }

    public String getClinicName() {
        return clinicName.get();
    }

    public String getDiagnosis() {
        return diagnosis.get();
    }

    @Override
    public String toString() {
        return invoiceCode.get() + " — " + customerName.get() + " (" + String.format("%,.0f VND", totalAmount.get()) + ")";
    }
}
