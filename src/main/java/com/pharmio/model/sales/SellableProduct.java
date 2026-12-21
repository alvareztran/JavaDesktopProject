package com.pharmio.model.sales;

import javafx.beans.property.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * ViewModel representing a sellable product (Medicine or DietarySupplement)
 * aggregated with its available FEFO stock from Batch.
 */
public class SellableProduct {
    private final int productId;
    private final String productType; // "Medicine" or "DietarySupplement"
    private final StringProperty code = new SimpleStringProperty();
    private final StringProperty name = new SimpleStringProperty();
    private final StringProperty categoryName = new SimpleStringProperty();
    private final StringProperty brand = new SimpleStringProperty();
    private final StringProperty activeIngredient = new SimpleStringProperty();
    private final StringProperty unit = new SimpleStringProperty();
    private final ObjectProperty<BigDecimal> sellingPrice = new SimpleObjectProperty<>();
    private final IntegerProperty stockQuantity = new SimpleIntegerProperty();
    private final BooleanProperty prescriptionRequired = new SimpleBooleanProperty();
    private final String contraindications;
    private final String drugInteractions;
    private final String usageWarnings;
    private final String description;
    private final LocalDate nearestExpiryDate;
    private final String nearestBatchStatus;

    public SellableProduct(
            int productId,
            String productType,
            String code,
            String name,
            String categoryName,
            String brand,
            String activeIngredient,
            String unit,
            BigDecimal sellingPrice,
            int stockQuantity,
            boolean prescriptionRequired,
            String contraindications,
            String drugInteractions,
            String usageWarnings,
            String description,
            LocalDate nearestExpiryDate,
            String nearestBatchStatus) {
        this.productId = productId;
        this.productType = productType;
        this.code.set(code);
        this.name.set(name);
        this.categoryName.set(categoryName);
        this.brand.set(brand != null ? brand : "");
        this.activeIngredient.set(activeIngredient != null ? activeIngredient : "");
        this.unit.set(unit != null ? unit : "");
        this.sellingPrice.set(sellingPrice != null ? sellingPrice : BigDecimal.ZERO);
        this.stockQuantity.set(stockQuantity);
        this.prescriptionRequired.set(prescriptionRequired);
        this.contraindications = contraindications != null ? contraindications : "";
        this.drugInteractions = drugInteractions != null ? drugInteractions : "";
        this.usageWarnings = usageWarnings != null ? usageWarnings : "";
        this.description = description != null ? description : "";
        this.nearestExpiryDate = nearestExpiryDate;
        this.nearestBatchStatus = nearestBatchStatus != null ? nearestBatchStatus : "Valid";
    }

    public int getProductId() {
        return productId;
    }

    public String getProductType() {
        return productType;
    }

    public boolean isMedicine() {
        return "Medicine".equals(productType);
    }

    public String getCode() {
        return code.get();
    }

    public StringProperty codeProperty() {
        return code;
    }

    public String getName() {
        return name.get();
    }

    public StringProperty nameProperty() {
        return name;
    }

    public String getCategoryName() {
        return categoryName.get();
    }

    public StringProperty categoryNameProperty() {
        return categoryName;
    }

    public String getBrand() {
        return brand.get();
    }

    public StringProperty brandProperty() {
        return brand;
    }

    public String getActiveIngredient() {
        return activeIngredient.get();
    }

    public StringProperty activeIngredientProperty() {
        return activeIngredient;
    }

    public String getUnit() {
        return unit.get();
    }

    public StringProperty unitProperty() {
        return unit;
    }

    public BigDecimal getSellingPrice() {
        return sellingPrice.get();
    }

    public ObjectProperty<BigDecimal> sellingPriceProperty() {
        return sellingPrice;
    }

    public int getStockQuantity() {
        return stockQuantity.get();
    }

    public IntegerProperty stockQuantityProperty() {
        return stockQuantity;
    }

    public boolean isPrescriptionRequired() {
        return prescriptionRequired.get();
    }

    public BooleanProperty prescriptionRequiredProperty() {
        return prescriptionRequired;
    }

    public String getContraindications() {
        return contraindications;
    }

    public String getDrugInteractions() {
        return drugInteractions;
    }

    public String getUsageWarnings() {
        return usageWarnings;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getNearestExpiryDate() {
        return nearestExpiryDate;
    }

    public String getNearestBatchStatus() {
        return nearestBatchStatus;
    }

    public String getUniqueKey() {
        return productType + ":" + productId;
    }
}
