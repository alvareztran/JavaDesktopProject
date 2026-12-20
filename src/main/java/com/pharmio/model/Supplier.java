package com.pharmio.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.util.List;

/**
 * UI-stage model representing a Supplier for Supplier Management.
 */
public class Supplier {
    private final StringProperty supplierId = new SimpleStringProperty();
    private final StringProperty supplierName = new SimpleStringProperty();
    private final StringProperty contactPerson = new SimpleStringProperty();
    private final StringProperty phoneNumber = new SimpleStringProperty();
    private final StringProperty email = new SimpleStringProperty();
    private final StringProperty address = new SimpleStringProperty();
    private final StringProperty status = new SimpleStringProperty();
    private final List<String> suppliedProducts;

    public Supplier(String supplierId, String supplierName, String contactPerson, String phoneNumber,
            String email, String address, String status, List<String> suppliedProducts) {
        this.supplierId.set(supplierId);
        this.supplierName.set(supplierName);
        this.contactPerson.set(contactPerson);
        this.phoneNumber.set(phoneNumber);
        this.email.set(email);
        this.address.set(address);
        this.status.set(status);
        this.suppliedProducts = suppliedProducts;
    }

    public String getSupplierId() {
        return supplierId.get();
    }

    public void setSupplierId(String v) {
        supplierId.set(v);
    }

    public StringProperty supplierIdProperty() {
        return supplierId;
    }

    public String getSupplierName() {
        return supplierName.get();
    }

    public void setSupplierName(String v) {
        supplierName.set(v);
    }

    public StringProperty supplierNameProperty() {
        return supplierName;
    }

    public String getContactPerson() {
        return contactPerson.get();
    }

    public void setContactPerson(String v) {
        contactPerson.set(v);
    }

    public StringProperty contactPersonProperty() {
        return contactPerson;
    }

    public String getPhoneNumber() {
        return phoneNumber.get();
    }

    public void setPhoneNumber(String v) {
        phoneNumber.set(v);
    }

    public StringProperty phoneNumberProperty() {
        return phoneNumber;
    }

    public String getEmail() {
        return email.get();
    }

    public void setEmail(String v) {
        email.set(v);
    }

    public StringProperty emailProperty() {
        return email;
    }

    public String getAddress() {
        return address.get();
    }

    public void setAddress(String v) {
        address.set(v);
    }

    public StringProperty addressProperty() {
        return address;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String v) {
        status.set(v);
    }

    public StringProperty statusProperty() {
        return status;
    }

    public List<String> getSuppliedProducts() {
        return suppliedProducts;
    }
}
