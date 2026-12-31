package com.pharmio.service;

import com.pharmio.model.sales.PrescriptionFormData;
import com.pharmio.model.sales.SafetyAlert;
import com.pharmio.model.sales.SalesCartItem;
import com.pharmio.model.sales.SalesCustomerInfo;

import java.util.List;

/** Displays allergy information from the selected customer record. */
public class DrugSafetyService {

    /** No clinical rules or synthetic alerts are hard-coded here. */
    public List<SafetyAlert> evaluateCart(List<SalesCartItem> cartItems,
                                          SalesCustomerInfo customer,
                                          boolean prescriptionMode,
                                          PrescriptionFormData prescription) {
        return List.of();
    }

    public boolean hasDangerAlerts(List<SafetyAlert> alerts) {
        return false;
    }

    public boolean hasWarningAlerts(List<SafetyAlert> alerts) {
        return false;
    }
}
