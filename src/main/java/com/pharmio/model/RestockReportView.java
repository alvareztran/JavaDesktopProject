package com.pharmio.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * UI ViewModel for the Restocking Report (low-stock and out-of-stock products).
 */
public class RestockReportView {
    private final StringProperty productType = new SimpleStringProperty();
    private final IntegerProperty productId = new SimpleIntegerProperty();
    private final StringProperty productCode = new SimpleStringProperty();
    private final StringProperty productName = new SimpleStringProperty();
    private final StringProperty categoryName = new SimpleStringProperty();
    private final StringProperty unit = new SimpleStringProperty();
    private final IntegerProperty validStock = new SimpleIntegerProperty();
    private final IntegerProperty minStockLevel = new SimpleIntegerProperty();
    private final IntegerProperty shortage = new SimpleIntegerProperty();
    private final StringProperty preferredSupplier = new SimpleStringProperty();
    private final StringProperty stockStatus = new SimpleStringProperty();

    public RestockReportView(String productType, int productId, String productCode,
                             String productName, String categoryName, String unit,
                             int validStock, int minStockLevel, String preferredSupplier) {
        this.productType.set(productType);
        this.productId.set(productId);
        this.productCode.set(productCode);
        this.productName.set(productName);
        this.categoryName.set(categoryName);
        this.unit.set(unit);
        this.validStock.set(validStock);
        this.minStockLevel.set(minStockLevel);
        this.shortage.set(Math.max(0, minStockLevel - validStock));
        this.preferredSupplier.set(preferredSupplier != null && !preferredSupplier.isBlank() ? preferredSupplier : "N/A");
        this.stockStatus.set(validStock <= 0 ? "OutOfStock" : "LowStock");
    }

    public String getProductType() { return productType.get(); }
    public StringProperty productTypeProperty() { return productType; }

    public int getProductId() { return productId.get(); }
    public IntegerProperty productIdProperty() { return productId; }

    public String getProductCode() { return productCode.get(); }
    public StringProperty productCodeProperty() { return productCode; }

    public String getProductName() { return productName.get(); }
    public StringProperty productNameProperty() { return productName; }

    public String getCategoryName() { return categoryName.get(); }
    public StringProperty categoryNameProperty() { return categoryName; }

    public String getUnit() { return unit.get(); }
    public StringProperty unitProperty() { return unit; }

    public int getValidStock() { return validStock.get(); }
    public IntegerProperty validStockProperty() { return validStock; }

    public int getMinStockLevel() { return minStockLevel.get(); }
    public IntegerProperty minStockLevelProperty() { return minStockLevel; }

    public int getShortage() { return shortage.get(); }
    public IntegerProperty shortageProperty() { return shortage; }

    public String getPreferredSupplier() { return preferredSupplier.get(); }
    public StringProperty preferredSupplierProperty() { return preferredSupplier; }

    public String getStockStatus() { return stockStatus.get(); }
    public StringProperty stockStatusProperty() { return stockStatus; }
}
