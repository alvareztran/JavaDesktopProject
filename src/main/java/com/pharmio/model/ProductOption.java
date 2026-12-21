package com.pharmio.model;

/**
 * Lightweight product reference for Medicine or DietarySupplement selection in Warehouse screens.
 */
public class ProductOption {
    private final String productType; // "Medicine" or "DietarySupplement"
    private final int productId;
    private final String productCode;
    private final String productName;
    private final String categoryName;
    private final String unit;
    private final int minStockLevel;

    public ProductOption(String productType, int productId, String productCode,
                         String productName, String categoryName, String unit, int minStockLevel) {
        this.productType = productType;
        this.productId = productId;
        this.productCode = productCode;
        this.productName = productName;
        this.categoryName = categoryName;
        this.unit = unit;
        this.minStockLevel = minStockLevel;
    }

    public String getProductType() {
        return productType;
    }

    public int getProductId() {
        return productId;
    }

    public String getProductCode() {
        return productCode;
    }

    public String getProductName() {
        return productName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getUnit() {
        return unit;
    }

    public int getMinStockLevel() {
        return minStockLevel;
    }

    public String getDisplayText() {
        String tag = "Medicine".equals(productType) ? "MED" : "SUPP";
        return "[" + tag + "] " + productCode + " - " + productName + " (" + unit + ")";
    }

    @Override
    public String toString() {
        return getDisplayText();
    }
}
