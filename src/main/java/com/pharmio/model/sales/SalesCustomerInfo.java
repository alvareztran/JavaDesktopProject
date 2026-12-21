package com.pharmio.model.sales;

/**
 * Customer summary including allergy and medical history fields required for Drug Safety Checking.
 */
public class SalesCustomerInfo {
    private final Integer customerId;
    private final String fullName;
    private final String phone;
    private final String allergies;
    private final String medicalHistory;

    public SalesCustomerInfo(Integer customerId, String fullName, String phone, String allergies, String medicalHistory) {
        this.customerId = customerId;
        this.fullName = fullName;
        this.phone = phone != null ? phone : "";
        this.allergies = allergies != null ? allergies : "";
        this.medicalHistory = medicalHistory != null ? medicalHistory : "";
    }

    public static SalesCustomerInfo walkInCustomer() {
        return new SalesCustomerInfo(null, "Khách lẻ (Vãng lai)", "", "Không có", "Không có");
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public boolean isWalkIn() {
        return customerId == null;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getAllergies() {
        return allergies;
    }

    public String getMedicalHistory() {
        return medicalHistory;
    }

    @Override
    public String toString() {
        if (customerId == null) {
            return fullName;
        }
        return fullName + " — " + phone;
    }
}
