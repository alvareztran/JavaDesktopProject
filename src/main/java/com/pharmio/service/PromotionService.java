package com.pharmio.service;

import com.pharmio.dao.PromotionDAO;
import com.pharmio.model.PromotionView;
import com.pharmio.model.entity.Promotion;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Business logic and validation for Promotional Campaigns (UC15).
 * Enforces BR-09, BR-20, and Promotion table constraints in database/db.sql.
 */
public class PromotionService {

    public static final String TYPE_PERCENTAGE = "Percentage";
    public static final String TYPE_FIXED = "FixedAmount";
    public static final List<String> DISCOUNT_TYPES = List.of(TYPE_PERCENTAGE, TYPE_FIXED);

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final PromotionDAO dao;

    public PromotionService() {
        this.dao = new PromotionDAO();
    }

    public List<PromotionView> getAllPromotions() throws SQLException {
        return dao.findAll();
    }

    public int getInvoiceUsageCount(int promotionId) throws SQLException {
        return dao.countInvoiceUsage(promotionId);
    }

    /**
     * Validates a promotion campaign before insert/update.
     * Returns an empty string if valid, otherwise a clear error message.
     */
    public String validate(Promotion promo, boolean isEdit) throws SQLException {
        String code = promo.getPromotionCode() == null ? "" : promo.getPromotionCode().trim();
        String name = promo.getProgramName() == null ? "" : promo.getProgramName().trim();
        String desc = promo.getDescription() == null ? "" : promo.getDescription().trim();
        String type = promo.getDiscountType();
        BigDecimal value = promo.getDiscountValue();
        BigDecimal maxCap = promo.getMaxDiscountAmount();
        BigDecimal minInvoice = promo.getMinInvoiceAmount();
        LocalDateTime start = promo.getStartDate();
        LocalDateTime end = promo.getEndDate();

        if (code.isEmpty()) {
            return "Promotion code is required.";
        }
        if (code.length() > 30) {
            return "Promotion code must not exceed 30 characters.";
        }
        if (!code.matches("[A-Za-z0-9_-]+")) {
            return "Promotion code may only contain letters, numbers, '-' and '_'.";
        }
        if (name.isEmpty()) {
            return "Campaign name is required.";
        }
        if (name.length() > 150) {
            return "Campaign name must not exceed 150 characters.";
        }
        if (desc.length() > 255) {
            return "Description must not exceed 255 characters.";
        }
        if (!TYPE_PERCENTAGE.equals(type) && !TYPE_FIXED.equals(type)) {
            return "Discount type must be Percentage or FixedAmount.";
        }
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            return "Discount value must be greater than 0.";
        }
        if (TYPE_PERCENTAGE.equals(type) && value.compareTo(HUNDRED) > 0) {
            return "Percentage discount cannot exceed 100%.";
        }
        if (TYPE_PERCENTAGE.equals(type) && maxCap != null && maxCap.compareTo(BigDecimal.ZERO) <= 0) {
            return "Maximum discount cap must be greater than 0 (or leave blank for no cap).";
        }
        if (minInvoice == null || minInvoice.compareTo(BigDecimal.ZERO) < 0) {
            return "Minimum invoice amount cannot be negative.";
        }
        if (start == null || end == null) {
            return "Both start date and end date are required.";
        }
        if (!end.isAfter(start)) {
            return "End date & time must be after start date & time.";
        }

        Integer excludeId = isEdit ? promo.getPromotionId() : null;
        if (dao.existsByCode(code, excludeId)) {
            return "Promotion code '" + code.toUpperCase() + "' already exists. Please use a unique code.";
        }
        return "";
    }

    public void createPromotion(Promotion promo) throws SQLException {
        normalizeForSave(promo);
        String err = validate(promo, false);
        if (!err.isEmpty()) {
            throw new IllegalArgumentException(err);
        }
        dao.insert(promo);
    }

    public void updatePromotion(Promotion promo) throws SQLException {
        normalizeForSave(promo);
        String err = validate(promo, true);
        if (!err.isEmpty()) {
            throw new IllegalArgumentException(err);
        }
        dao.update(promo);
    }

    public void setPromotionStatus(int promotionId, boolean active) throws SQLException {
        dao.updateStatus(promotionId, active);
    }

    /**
     * Deletes a promotion only if it is not referenced by any Invoice (BR-20).
     */
    public void deletePromotion(PromotionView promo) throws SQLException {
        if (promo == null) {
            throw new IllegalArgumentException("Please select a promotional campaign to delete.");
        }
        int usage = dao.countInvoiceUsage(promo.getPromotionId());
        if (usage > 0) {
            throw new IllegalStateException(
                    "Campaign \"" + promo.getProgramName() + "\" (" + promo.getPromotionCode()
                            + ") is already used in " + usage + " invoice(s) and cannot be deleted.\n\n"
                            + "Recommendation: Deactivate the campaign instead.");
        }
        dao.delete(promo.getPromotionId());
    }

    private void normalizeForSave(Promotion promo) {
        if (promo.getPromotionCode() != null) {
            promo.setPromotionCode(promo.getPromotionCode().trim().toUpperCase());
        }
        if (TYPE_FIXED.equals(promo.getDiscountType())) {
            promo.setMaxDiscountAmount(null);
        }
    }
}
