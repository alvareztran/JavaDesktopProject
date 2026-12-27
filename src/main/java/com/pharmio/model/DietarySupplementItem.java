package com.pharmio.model;

import javafx.beans.property.*;

/**
 * UI ViewModel representing a Dietary Supplement for Admin Management.
 */
public class DietarySupplementItem {
    private final StringProperty supplementId = new SimpleStringProperty();
    private final StringProperty supplementCode = new SimpleStringProperty();
    private final StringProperty supplementName = new SimpleStringProperty();
    private final StringProperty category = new SimpleStringProperty();
    private final StringProperty brand = new SimpleStringProperty();
    private final StringProperty unit = new SimpleStringProperty();
    private final DoubleProperty importPrice = new SimpleDoubleProperty();
    private final DoubleProperty sellingPrice = new SimpleDoubleProperty();
    private final IntegerProperty minStockLevel = new SimpleIntegerProperty();
    private final IntegerProperty stockQty = new SimpleIntegerProperty();
    private final StringProperty healthBenefits = new SimpleStringProperty();
    private final StringProperty targetUsers = new SimpleStringProperty();
    private final StringProperty recommendedDosage = new SimpleStringProperty();
    private final StringProperty usageWarnings = new SimpleStringProperty();
    private final StringProperty approvalStatus = new SimpleStringProperty();
    private final StringProperty status = new SimpleStringProperty();

    public DietarySupplementItem(
            String supplementId,
            String supplementCode,
            String supplementName,
            String category,
            String brand,
            String unit,
            double importPrice,
            double sellingPrice,
            int minStockLevel,
            int stockQty,
            String healthBenefits,
            String targetUsers,
            String recommendedDosage,
            String usageWarnings,
            String approvalStatus,
            String status) {
        this.supplementId.set(supplementId);
        this.supplementCode.set(supplementCode);
        this.supplementName.set(supplementName);
        this.category.set(category);
        this.brand.set(brand != null ? brand : "");
        this.unit.set(unit != null ? unit : "");
        this.importPrice.set(importPrice);
        this.sellingPrice.set(sellingPrice);
        this.minStockLevel.set(minStockLevel);
        this.stockQty.set(stockQty);
        this.healthBenefits.set(healthBenefits != null ? healthBenefits : "");
        this.targetUsers.set(targetUsers != null ? targetUsers : "");
        this.recommendedDosage.set(recommendedDosage != null ? recommendedDosage : "");
        this.usageWarnings.set(usageWarnings != null ? usageWarnings : "");
        this.approvalStatus.set(approvalStatus != null ? approvalStatus : "Pending");
        this.status.set(status != null ? status : "Active");
    }

    public String getSupplementId() { return supplementId.get(); }
    public StringProperty supplementIdProperty() { return supplementId; }

    public String getSupplementCode() { return supplementCode.get(); }
    public StringProperty supplementCodeProperty() { return supplementCode; }

    public String getSupplementName() { return supplementName.get(); }
    public StringProperty supplementNameProperty() { return supplementName; }

    public String getCategory() { return category.get(); }
    public StringProperty categoryProperty() { return category; }

    public String getBrand() { return brand.get(); }
    public StringProperty brandProperty() { return brand; }

    public String getUnit() { return unit.get(); }
    public StringProperty unitProperty() { return unit; }

    public double getImportPrice() { return importPrice.get(); }
    public DoubleProperty importPriceProperty() { return importPrice; }

    public double getSellingPrice() { return sellingPrice.get(); }
    public void setSellingPrice(double v) { sellingPrice.set(v); }
    public DoubleProperty sellingPriceProperty() { return sellingPrice; }

    public int getMinStockLevel() { return minStockLevel.get(); }
    public IntegerProperty minStockLevelProperty() { return minStockLevel; }

    public int getStockQty() { return stockQty.get(); }
    public IntegerProperty stockQtyProperty() { return stockQty; }

    public String getHealthBenefits() { return healthBenefits.get(); }
    public StringProperty healthBenefitsProperty() { return healthBenefits; }

    public String getTargetUsers() { return targetUsers.get(); }
    public StringProperty targetUsersProperty() { return targetUsers; }

    public String getRecommendedDosage() { return recommendedDosage.get(); }
    public StringProperty recommendedDosageProperty() { return recommendedDosage; }

    public String getUsageWarnings() { return usageWarnings.get(); }
    public StringProperty usageWarningsProperty() { return usageWarnings; }

    public String getApprovalStatus() { return approvalStatus.get(); }
    public void setApprovalStatus(String v) { approvalStatus.set(v); }
    public StringProperty approvalStatusProperty() { return approvalStatus; }

    public String getStatus() { return status.get(); }
    public void setStatus(String v) { status.set(v); }
    public StringProperty statusProperty() { return status; }
}
