package com.pharmio.service;

import com.pharmio.model.sales.PrescriptionFormData;
import com.pharmio.model.sales.SafetyAlert;
import com.pharmio.model.sales.SafetyAlert.Severity;
import com.pharmio.model.sales.SalesCartItem;
import com.pharmio.model.sales.SalesCustomerInfo;
import com.pharmio.model.sales.SellableProduct;
import com.pharmio.util.SalesFormatUtil;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Clinical & dispensing safety engine for the Pharmacist POS module.
 * Checks customer allergies, medical history contraindications, drug-drug interactions,
 * duplicate active ingredients, prescription requirements, and batch expiry / stock limits.
 */
public class DrugSafetyService {

    private static final Map<String, List<String>> ALLERGY_CROSS_REACTIVITY = Map.of(
            "penicillin", List.of("penicillin", "amoxicillin", "ampicillin", "augmentin", "cloxacillin", "amox"),
            "aspirin", List.of("aspirin", "ibuprofen", "diclofenac", "naproxen", "meloxicam", "ketoprofen", "nsaid"),
            "nsaid", List.of("aspirin", "ibuprofen", "diclofenac", "naproxen", "meloxicam", "celecoxib"),
            "sulfa", List.of("sulfamethoxazole", "sulfonamide", "cotrimoxazole", "bactrim"),
            "cephalosporin", List.of("cephalexin", "cefuroxime", "cefixime", "ceftriaxone", "cefaclor"),
            "paracetamol", List.of("paracetamol", "acetaminophen", "panadol", "efferalgan", "hapacol")
    );

    private static final List<String[]> KNOWN_INTERACTION_PAIRS = List.of(
            new String[]{"warfarin", "aspirin", "Increased risk of gastrointestinal bleeding and severe hemorrhage."},
            new String[]{"warfarin", "ibuprofen", "Increased bleeding risk when combining NSAIDs with anticoagulants."},
            new String[]{"warfarin", "amoxicillin", "Amoxicillin may elevate INR levels when taken with Warfarin."},
            new String[]{"aspirin", "ibuprofen", "Ibuprofen may reduce Aspirin's cardioprotective effect and increase gastric ulcer risk."},
            new String[]{"omeprazole", "clopidogrel", "Omeprazole reduces the antiplatelet efficacy of Clopidogrel."},
            new String[]{"amlodipine", "simvastatin", "Amlodipine increases Simvastatin levels, elevating myopathy/rhabdomyolysis risk."},
            new String[]{"paracetamol", "warfarin", "Prolonged high-dose Paracetamol may enhance the anticoagulant effect of Warfarin."}
    );

    public List<SafetyAlert> evaluateCart(
            List<SalesCartItem> cartItems,
            SalesCustomerInfo customer,
            boolean prescriptionMode,
            PrescriptionFormData prescription) {

        List<SafetyAlert> alerts = new ArrayList<>();
        if (cartItems == null || cartItems.isEmpty()) {
            return alerts;
        }

        // 1. Prescription requirement check
        List<String> rxMedicines = new ArrayList<>();
        for (SalesCartItem item : cartItems) {
            if (item.getProduct().isPrescriptionRequired()) {
                rxMedicines.add(item.getProductName());
            }
        }
        if (!rxMedicines.isEmpty()) {
            if (!prescriptionMode || prescription == null || !prescription.isComplete()) {
                alerts.add(new SafetyAlert(
                        Severity.WARNING,
                        "Prescription Drug (Rx)",
                        "Missing doctor prescription for: " + String.join(", ", rxMedicines),
                        "Prescription-only medicines require doctor prescription details (Prescription Code & Doctor Name). "
                                + "Pharmacist confirmation is required if dispensing over the counter."
                ));
            } else {
                LocalDate rxDate = prescription.getPrescriptionDate();
                if (rxDate != null && rxDate.isAfter(LocalDate.now())) {
                    alerts.add(new SafetyAlert(
                            Severity.DANGER,
                            "Invalid Prescription Date",
                            "Prescription date is in the future (" + SalesFormatUtil.formatDate(rxDate) + ")",
                            "Prescription date cannot be later than today (" + SalesFormatUtil.formatDate(LocalDate.now()) + ")."
                    ));
                } else {
                    if (rxDate != null && ChronoUnit.DAYS.between(rxDate, LocalDate.now()) > 5) {
                        long age = ChronoUnit.DAYS.between(rxDate, LocalDate.now());
                        alerts.add(new SafetyAlert(
                                Severity.WARNING,
                                "Expired Prescription (>5 Days)",
                                "Prescription dated " + SalesFormatUtil.formatDate(rxDate) + " (" + age + " days ago)",
                                "Standard outpatient prescriptions are valid for 5 days. Please verify validity with the customer/doctor."
                        ));
                    }
                    alerts.add(new SafetyAlert(
                            Severity.INFO,
                            "Prescription Verified (Rx)",
                            "Doctor prescription attached: " + prescription.getPrescriptionCode(),
                            "Prescribing Doctor: " + prescription.getDoctorName()
                                    + (prescription.getClinicName() != null && !prescription.getClinicName().isBlank()
                                    ? " (" + prescription.getClinicName() + ")" : "")
                    ));
                }
            }
        }

        // 2. Customer allergy & medical history check
        List<String> allergyTokens = parseClinicalTokens(customer != null ? customer.getAllergies() : null);
        List<String> historyTokens = parseClinicalTokens(customer != null ? customer.getMedicalHistory() : null);

        for (SalesCartItem item : cartItems) {
            SellableProduct p = item.getProduct();
            String searchableDrugText = normalize(
                    p.getName() + " " + p.getActiveIngredient() + " " + p.getDescription() + " " + p.getCategoryName()
            );

            // 2a. Allergies
            for (String allergy : allergyTokens) {
                boolean matched = searchableDrugText.contains(allergy);
                if (!matched) {
                    for (Map.Entry<String, List<String>> entry : ALLERGY_CROSS_REACTIVITY.entrySet()) {
                        if (allergy.contains(entry.getKey())) {
                            for (String member : entry.getValue()) {
                                if (searchableDrugText.contains(member)) {
                                    matched = true;
                                    break;
                                }
                            }
                        }
                        if (matched) break;
                    }
                }
                if (matched) {
                    alerts.add(new SafetyAlert(
                            Severity.DANGER,
                            "Allergy Alert",
                            "Potential allergic reaction: " + p.getName(),
                            "Customer " + customer.getFullName() + " has a recorded allergy to '"
                                    + customer.getAllergies() + "'. '" + p.getName()
                                    + "' (" + p.getActiveIngredient() + ") may trigger a severe allergic reaction!"
                    ));
                }
            }

            // 2b. Medical history vs Contraindications / clinical precautions
            String contraNorm = normalize(p.getContraindications() + " " + p.getUsageWarnings());
            for (String condition : historyTokens) {
                if (!contraNorm.isBlank() && contraNorm.contains(condition)) {
                    alerts.add(new SafetyAlert(
                            Severity.DANGER,
                            "Contraindication",
                            "Contraindicated with medical history: " + p.getName(),
                            "Customer medical history ('" + customer.getMedicalHistory()
                                    + "') conflicts with drug contraindications: " + p.getContraindications()
                    ));
                } else if ((condition.contains("gastritis") || condition.contains("ulcer") || condition.contains("dạ dày"))
                        && (searchableDrugText.contains("aspirin") || searchableDrugText.contains("ibuprofen") || searchableDrugText.contains("diclofenac"))) {
                    alerts.add(new SafetyAlert(
                            Severity.WARNING,
                            "Medical Precaution",
                            "Gastric precaution for " + p.getName(),
                            "Customer has a history of '" + customer.getMedicalHistory()
                                    + "'. NSAIDs/Aspirin may irritate the gastric mucosa."
                    ));
                } else if ((condition.contains("hypertension") || condition.contains("blood pressure") || condition.contains("huyết áp"))
                        && (searchableDrugText.contains("ibuprofen") || searchableDrugText.contains("pseudoephedrine") || searchableDrugText.contains("diclofenac"))) {
                    alerts.add(new SafetyAlert(
                            Severity.WARNING,
                            "Medical Precaution",
                            "Hypertension precaution for " + p.getName(),
                            "Customer has a history of '" + customer.getMedicalHistory()
                                    + "'. Monitor blood pressure closely when using this medication."
                    ));
                }
            }

            // 2c. Surface DB contraindications/warnings if present
            if (!p.getContraindications().isBlank()) {
                alerts.add(new SafetyAlert(
                        Severity.WARNING,
                        "Contraindications",
                        "Clinical contraindications: " + p.getName(),
                        p.getContraindications()
                ));
            }
            if (!p.getUsageWarnings().isBlank()) {
                alerts.add(new SafetyAlert(
                        Severity.INFO,
                        "Usage Warning",
                        "Usage advisory: " + p.getName(),
                        p.getUsageWarnings()
                ));
            }

            // 2d. Stock & expiry checks
            if (item.getQuantity() > p.getStockQuantity()) {
                alerts.add(new SafetyAlert(
                        Severity.DANGER,
                        "Insufficient Stock",
                        "Exceeds available stock: " + p.getName(),
                        "Requested " + item.getQuantity() + " " + p.getUnit()
                                + " but only " + p.getStockQuantity() + " available in stock."
                ));
            }
            if (p.getNearestExpiryDate() != null) {
                LocalDate threshold = LocalDate.now().plusDays(90);
                if (!p.getNearestExpiryDate().isAfter(LocalDate.now())) {
                    alerts.add(new SafetyAlert(
                            Severity.DANGER,
                            "Expired Batch",
                            "Batch has expired: " + p.getName(),
                            "Nearest batch expired on " + SalesFormatUtil.formatDate(p.getNearestExpiryDate())
                                    + ". Dispensing is strictly prohibited!"
                    ));
                } else if ("NearExpiry".equalsIgnoreCase(p.getNearestBatchStatus())
                        || !p.getNearestExpiryDate().isAfter(threshold)) {
                    alerts.add(new SafetyAlert(
                            Severity.WARNING,
                            "Near-Expiry Batch",
                            "FEFO batch is nearing expiry: " + p.getName(),
                            "Nearest FEFO batch expires on " + SalesFormatUtil.formatDate(p.getNearestExpiryDate())
                                    + ". Please advise the customer regarding the usage period."
                    ));
                }
            }
        }

        // 3. Pairwise drug-drug interactions & duplicate active ingredient check
        for (int i = 0; i < cartItems.size(); i++) {
            SellableProduct p1 = cartItems.get(i).getProduct();
            String ing1 = normalizeIngredientBase(p1.getActiveIngredient());
            String text1 = normalize(p1.getName() + " " + p1.getActiveIngredient());
            String inter1 = normalize(p1.getDrugInteractions());

            for (int j = i + 1; j < cartItems.size(); j++) {
                SellableProduct p2 = cartItems.get(j).getProduct();
                String ing2 = normalizeIngredientBase(p2.getActiveIngredient());
                String text2 = normalize(p2.getName() + " " + p2.getActiveIngredient());
                String inter2 = normalize(p2.getDrugInteractions());

                // Duplicate active ingredient
                if (!ing1.isBlank() && ing1.equals(ing2)) {
                    alerts.add(new SafetyAlert(
                            Severity.DANGER,
                            "Duplicate Ingredient",
                            "Duplicate active ingredient: " + p1.getName() + " & " + p2.getName(),
                            "Both products contain '" + p1.getActiveIngredient()
                                    + "'. Concurrent use increases overdose risk!"
                    ));
                }

                // DB drug_interactions cross-check
                if ((!inter1.isBlank() && !ing2.isBlank() && inter1.contains(ing2))
                        || (!inter2.isBlank() && !ing1.isBlank() && inter2.contains(ing1))) {
                    alerts.add(new SafetyAlert(
                            Severity.DANGER,
                            "Drug Interaction",
                            "Interaction detected: " + p1.getName() + " + " + p2.getName(),
                            "Pharmacological interaction warning between these medications. "
                                    + (!p1.getDrugInteractions().isBlank() ? p1.getDrugInteractions() : p2.getDrugInteractions())
                    ));
                }

                // Known clinical pairs
                for (String[] pair : KNOWN_INTERACTION_PAIRS) {
                    if ((text1.contains(pair[0]) && text2.contains(pair[1]))
                            || (text1.contains(pair[1]) && text2.contains(pair[0]))) {
                        alerts.add(new SafetyAlert(
                                Severity.DANGER,
                                "Drug Interaction",
                                "Clinical interaction: " + p1.getName() + " + " + p2.getName(),
                                pair[2]
                        ));
                    }
                }
            }
        }

        // Sort DANGER first, then WARNING, then INFO
        alerts.sort(Comparator.comparingInt(a -> a.getSeverity().ordinal()));
        return alerts;
    }

    public boolean hasDangerAlerts(List<SafetyAlert> alerts) {
        return alerts.stream().anyMatch(a -> a.getSeverity() == Severity.DANGER);
    }

    public boolean hasWarningAlerts(List<SafetyAlert> alerts) {
        return alerts.stream().anyMatch(a -> a.getSeverity() == Severity.WARNING);
    }

    private List<String> parseClinicalTokens(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<String> tokens = new ArrayList<>();
        for (String part : raw.split("[,;/|]+")) {
            String t = normalize(part);
            if (!t.isBlank()
                    && !t.equals("none")
                    && !t.equals("no")
                    && !t.equals("khong")
                    && !t.equals("không")
                    && !t.equals("không có")
                    && !t.equals("khong co")
                    && !t.equals("n/a")
                    && !t.equals("-")) {
                tokens.add(t);
            }
        }
        return tokens;
    }

    private String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeIngredientBase(String ingredient) {
        if (ingredient == null || ingredient.isBlank()) {
            return "";
        }
        String norm = normalize(ingredient);
        norm = norm.replaceAll("\\b\\d+(\\.\\d+)?\\s*(mg|mcg|g|ml|iu|%)\\b", "").trim();
        norm = norm.replaceAll("\\s+", " ");
        return norm;
    }
}
