package com.pharmio.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.util.List;

/**
 * UI-stage model representing a Customer for Customer Information Management.
 */
public class Customer {
    private final StringProperty customerId = new SimpleStringProperty();
    private final StringProperty fullName = new SimpleStringProperty();
    private final StringProperty gender = new SimpleStringProperty();
    private final StringProperty dateOfBirth = new SimpleStringProperty();
    private final StringProperty phoneNumber = new SimpleStringProperty();
    private final StringProperty email = new SimpleStringProperty();
    private final StringProperty address = new SimpleStringProperty();
    private final StringProperty createdDate = new SimpleStringProperty();
    private final List<String> purchaseHistory;

    public Customer(String customerId, String fullName, String gender, String dateOfBirth,
            String phoneNumber, String email, String address, String createdDate,
            List<String> purchaseHistory) {
        this.customerId.set(customerId);
        this.fullName.set(fullName);
        this.gender.set(gender);
        this.dateOfBirth.set(dateOfBirth);
        this.phoneNumber.set(phoneNumber);
        this.email.set(email);
        this.address.set(address);
        this.createdDate.set(createdDate);
        this.purchaseHistory = purchaseHistory;
    }

    public String getCustomerId() {
        return customerId.get();
    }

    public void setCustomerId(String v) {
        customerId.set(v);
    }

    public StringProperty customerIdProperty() {
        return customerId;
    }

    public String getFullName() {
        return fullName.get();
    }

    public void setFullName(String v) {
        fullName.set(v);
    }

    public StringProperty fullNameProperty() {
        return fullName;
    }

    public String getGender() {
        return gender.get();
    }

    public void setGender(String v) {
        gender.set(v);
    }

    public StringProperty genderProperty() {
        return gender;
    }

    public String getDateOfBirth() {
        return dateOfBirth.get();
    }

    public void setDateOfBirth(String v) {
        dateOfBirth.set(v);
    }

    public StringProperty dateOfBirthProperty() {
        return dateOfBirth;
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

    public String getCreatedDate() {
        return createdDate.get();
    }

    public void setCreatedDate(String v) {
        createdDate.set(v);
    }

    public StringProperty createdDateProperty() {
        return createdDate;
    }

    public List<String> getPurchaseHistory() {
        return purchaseHistory;
    }
}
