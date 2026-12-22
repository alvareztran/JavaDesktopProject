package com.pharmio.service;

import com.pharmio.model.sales.PrescriptionFormData;
import com.pharmio.model.sales.SafetyAlert;
import com.pharmio.model.sales.SafetyAlert.Severity;
import com.pharmio.model.sales.SalesCartItem;
import com.pharmio.model.sales.SalesCustomerInfo;
import com.pharmio.model.sales.SellableProduct;
import com.pharmio.util.SalesFormatUtil;

import java.time.LocalDate;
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
            new String[]{"warfarin", "aspirin", "Tăng nguy cơ xuất huyết tiêu hóa và chảy máu nặng."},
            new String[]{"warfarin", "ibuprofen", "Tăng nguy cơ xuất huyết khi phối hợp NSAID với thuốc chống đông."},
            new String[]{"warfarin", "amoxicillin", "Amoxicillin có thể làm tăng chỉ số INR khi dùng chung Warfarin."},
            new String[]{"aspirin", "ibuprofen", "Ibuprofen làm giảm tác dụng bảo vệ tim mạch của Aspirin và tăng loét dạ dày."},
            new String[]{"omeprazole", "clopidogrel", "Omeprazole làm giảm hiệu lực chống kết tập tiểu cầu của Clopidogrel."},
            new String[]{"amlodipine", "simvastatin", "Amlodipine làm tăng nồng độ Simvastatin, tăng nguy cơ tiêu cơ vân."},
            new String[]{"paracetamol", "warfarin", "Dùng Paracetamol liều cao kéo dài có thể tăng tác dụng chống đông của Warfarin."}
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
                        "Thuốc kê đơn (Rx)",
                        "Chưa nhập đơn bác sĩ cho: " + String.join(", ", rxMedicines),
                        "Thuốc kê đơn (Rx) khuyến nghị gắn thông tin đơn bác sĩ (Mã đơn + Tên bác sĩ). "
                                + "Nếu bán lẻ không kèm đơn, dược sĩ cần xác nhận khi thanh toán."
                ));
            } else {
                alerts.add(new SafetyAlert(
                        Severity.INFO,
                        "Đơn thuốc bác sĩ (Rx)",
                        "Đã xác thực đơn bác sĩ: " + prescription.getPrescriptionCode(),
                        "Bác sĩ kê đơn: " + prescription.getDoctorName()
                                + (prescription.getClinicName() != null && !prescription.getClinicName().isBlank()
                                ? " (" + prescription.getClinicName() + ")" : "")
                ));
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
                            "Cảnh báo dị ứng",
                            "Nguy cơ dị ứng thuốc: " + p.getName(),
                            "Khách hàng " + customer.getFullName() + " có tiền sử dị ứng với '"
                                    + customer.getAllergies() + "'. Thuốc '" + p.getName()
                                    + "' (" + p.getActiveIngredient() + ") thuộc nhóm có nguy cơ gây phản ứng dị ứng!"
                    ));
                }
            }

            // 2b. Medical history vs Contraindications / clinical precautions
            String contraNorm = normalize(p.getContraindications() + " " + p.getUsageWarnings());
            for (String condition : historyTokens) {
                if (!contraNorm.isBlank() && contraNorm.contains(condition)) {
                    alerts.add(new SafetyAlert(
                            Severity.DANGER,
                            "Chống chỉ định",
                            "Chống chỉ định với bệnh nền: " + p.getName(),
                            "Khách hàng có tiền sử '" + customer.getMedicalHistory()
                                    + "' trùng với chống chỉ định của thuốc: " + p.getContraindications()
                    ));
                } else if ((condition.contains("gastritis") || condition.contains("dạ dày") || condition.contains("loét"))
                        && (searchableDrugText.contains("aspirin") || searchableDrugText.contains("ibuprofen") || searchableDrugText.contains("diclofenac"))) {
                    alerts.add(new SafetyAlert(
                            Severity.WARNING,
                            "Thận trọng bệnh nền",
                            "Thận trọng dạ dày khi dùng " + p.getName(),
                            "Khách hàng có tiền sử '" + customer.getMedicalHistory()
                                    + "'. Nhóm NSAID/Aspirin có thể kích ứng niêm mạc dạ dày."
                    ));
                } else if ((condition.contains("hypertension") || condition.contains("huyết áp"))
                        && (searchableDrugText.contains("ibuprofen") || searchableDrugText.contains("pseudoephedrine") || searchableDrugText.contains("diclofenac"))) {
                    alerts.add(new SafetyAlert(
                            Severity.WARNING,
                            "Thận trọng bệnh nền",
                            "Thận trọng tăng huyết áp với " + p.getName(),
                            "Khách hàng có tiền sử '" + customer.getMedicalHistory()
                                    + "'. Cần theo dõi huyết áp khi sử dụng thuốc này."
                    ));
                }
            }

            // 2c. Surface DB contraindications/warnings if present
            if (!p.getContraindications().isBlank()) {
                alerts.add(new SafetyAlert(
                        Severity.WARNING,
                        "Chống chỉ định (NSX)",
                        "Lưu ý chống chỉ định: " + p.getName(),
                        p.getContraindications()
                ));
            }
            if (!p.getUsageWarnings().isBlank()) {
                alerts.add(new SafetyAlert(
                        Severity.INFO,
                        "Cảnh báo sử dụng",
                        "Khuyến cáo dùng: " + p.getName(),
                        p.getUsageWarnings()
                ));
            }

            // 2d. Stock & expiry checks
            if (item.getQuantity() > p.getStockQuantity()) {
                alerts.add(new SafetyAlert(
                        Severity.DANGER,
                        "Tồn kho không đủ",
                        "Vượt quá tồn kho khả dụng: " + p.getName(),
                        "Yêu cầu " + item.getQuantity() + " " + p.getUnit()
                                + " nhưng tồn kho khả dụng chỉ còn " + p.getStockQuantity() + "."
                ));
            }
            if (p.getNearestExpiryDate() != null) {
                LocalDate threshold = LocalDate.now().plusDays(90);
                if (!p.getNearestExpiryDate().isAfter(LocalDate.now())) {
                    alerts.add(new SafetyAlert(
                            Severity.DANGER,
                            "Hạn sử dụng",
                            "Lô thuốc đã hết hạn: " + p.getName(),
                            "Lô gần nhất có hạn dùng " + SalesFormatUtil.formatDate(p.getNearestExpiryDate())
                                    + ". Không được phép xuất bán!"
                    ));
                } else if ("NearExpiry".equalsIgnoreCase(p.getNearestBatchStatus())
                        || !p.getNearestExpiryDate().isAfter(threshold)) {
                    alerts.add(new SafetyAlert(
                            Severity.WARNING,
                            "Lô cận hạn dùng",
                            "Lô xuất bán cận hạn: " + p.getName(),
                            "Lô FEFO gần nhất hết hạn ngày " + SalesFormatUtil.formatDate(p.getNearestExpiryDate())
                                    + ". Dược sĩ cần kiểm tra thời gian sử dụng với khách."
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
                            "Trùng hoạt chất",
                            "Trùng hoạt chất giữa " + p1.getName() + " & " + p2.getName(),
                            "Cả hai sản phẩm đều chứa hoạt chất '" + p1.getActiveIngredient()
                                    + "'. Nguy cơ quá liều nếu dùng đồng thời!"
                    ));
                }

                // DB drug_interactions cross-check
                if ((!inter1.isBlank() && !ing2.isBlank() && inter1.contains(ing2))
                        || (!inter2.isBlank() && !ing1.isBlank() && inter2.contains(ing1))) {
                    alerts.add(new SafetyAlert(
                            Severity.DANGER,
                            "Tương tác thuốc",
                            "Phát hiện tương tác thuốc: " + p1.getName() + " + " + p2.getName(),
                            "Dữ liệu dược lý cảnh báo tương tác giữa hai thuốc này. "
                                    + (!p1.getDrugInteractions().isBlank() ? p1.getDrugInteractions() : p2.getDrugInteractions())
                    ));
                }

                // Known clinical pairs
                for (String[] pair : KNOWN_INTERACTION_PAIRS) {
                    if ((text1.contains(pair[0]) && text2.contains(pair[1]))
                            || (text1.contains(pair[1]) && text2.contains(pair[0]))) {
                        alerts.add(new SafetyAlert(
                                Severity.DANGER,
                                "Tương tác thuốc",
                                "Tương tác lâm sàng: " + p1.getName() + " + " + p2.getName(),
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
        // Strip dosage numbers like "500mg", "10mg", "hcl"
        norm = norm.replaceAll("\\b\\d+(\\.\\d+)?\\s*(mg|mcg|g|ml|iu|%)\\b", "").trim();
        norm = norm.replaceAll("\\s+", " ");
        return norm;
    }
}
